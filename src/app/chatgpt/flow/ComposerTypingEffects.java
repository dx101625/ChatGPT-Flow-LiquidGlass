package app.chatgpt.flow;

import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * Pure-Java physics and Canvas renderer for ChatGPT Compose composer typing effects:
 * 1. Energy Cursor: spring-damped smooth gliding, velocity-stretched cyan-blue trail, soft breathing glow.
 * 2. Delete Burst Particles: luminous sky-blue & ice-cyan particles bursting at deleted character bounds.
 * 3. Jelly Typing Text: squash-and-stretch bouncy entrance with composing-overlap dedup and zero ghosting.
 */
final class ComposerTypingEffects {
    private static final int MAX_PARTICLES = 44;
    private static final int MAX_JELLY = 3;
    private static final long JELLY_DURATION_MS = 220L;
    private static final long JELLY_MERGE_WINDOW_MS = 55L;
    private static final long CURSOR_IDLE_HOLD_MS = 1100L;
    private static final long CURSOR_FADE_OUT_MS = 220L;
    private static final long TOUCH_SUPPRESS_MS = 180L;

    // Curated luminous sky-blue & ice-cyan energy palette (matching clear native-inspired tone)
    private static final int[] LIGHT_PARTICLE_COLORS = {
            0xff0066ff, 0xff0ea5e9, 0xff06b6d4, 0xff3b82f6, 0xff38bdf8
    };
    private static final int[] DARK_PARTICLE_COLORS = {
            0xff3b82f6, 0xff38bdf8, 0xff67e8f9, 0xff93c5fd, 0xffffffff
    };

    static final class Particle {
        boolean active;
        float x, y, vx, vy;
        float radius;
        float angle, spin;
        long bornAt;
        long lifeMs;
        int color;
        boolean diamond;
    }

    static final class JellySpan {
        boolean active;
        float left, top, right, bottom;
        long bornAt;
        long durationMs;

        float progress(long now) {
            if (!active || durationMs <= 0L) return 1f;
            float t = (now - bornAt) / (float) durationMs;
            return t < 0f ? 0f : (t > 1f ? 1f : t);
        }

        float bounce(long now) {
            float t = progress(now);
            if (t >= 1f) return 0f;
            return (float) (Math.exp(-5.4 * t) * Math.sin(t * Math.PI * 2.2));
        }

        float scaleX(long now) {
            return 1f - 0.10f * bounce(now);
        }

        float scaleY(long now) {
            return 1f + 0.30f * bounce(now);
        }

        float offsetY(long now, float density) {
            float b = bounce(now);
            return b > 0f ? -4.5f * density * b : 0f;
        }
    }

    private final Particle[] particles = new Particle[MAX_PARTICLES];
    private final JellySpan[] jellySpans = new JellySpan[MAX_JELLY];
    private int rngState = 0x51a7c3d9;

    // Cursor physics state (in unified canvas/root coordinates)
    private boolean initialized;
    private float targetX, targetTop, targetBottom;
    private float curX, curTop, curBottom;
    private float velX, velTop, velBottom;
    private long lastCursorSeenAt;
    private long lastMovedAt;
    private long lastStepAt;
    private long lastTouchAt;
    private long lastCaretNavAt;
    private boolean fastCaretGlide;
    private float lastDensity = 3f;

    // Reusable drawing primitives (lazily created on first Android Canvas draw so JVM unit tests stay stub-free)
    private Paint glowPaint;
    private Paint corePaint;
    private Paint trailPaint;
    private Paint particlePaint;
    private Paint jellyGlowPaint;
    private RectF tempRect;
    private Path diamondPath;
    private final float[] mapPts = new float[4];

    ComposerTypingEffects() {
        for (int i = 0; i < MAX_PARTICLES; i++) particles[i] = new Particle();
        for (int i = 0; i < MAX_JELLY; i++) jellySpans[i] = new JellySpan();
    }

    private void ensurePaints() {
        if (glowPaint != null) return;
        glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        corePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        trailPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        particlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        jellyGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        tempRect = new RectF();
        diamondPath = new Path();
        glowPaint.setStyle(Paint.Style.FILL);
        corePaint.setStyle(Paint.Style.FILL);
        trailPaint.setStyle(Paint.Style.FILL);
        particlePaint.setStyle(Paint.Style.FILL);
        jellyGlowPaint.setStyle(Paint.Style.FILL);
    }

    void reset() {
        initialized = false;
        velX = velTop = velBottom = 0f;
        lastCursorSeenAt = 0L;
        lastMovedAt = 0L;
        lastStepAt = 0L;
        lastCaretNavAt = 0L;
        fastCaretGlide = false;
        for (Particle p : particles) p.active = false;
        for (JellySpan s : jellySpans) s.active = false;
    }

    /** Record user touch interaction inside input so tapping to move caret doesn't fake typing/deleting. */
    void noteTouchInteraction(long now) {
        lastTouchAt = now;
    }

    boolean isRecentlyTouched(long now) {
        return (now - lastTouchAt) <= TOUCH_SUPPRESS_MS;
    }

    /**
     * Synchronizes active cursor and particle coordinates when a multiline composer scrolls internally,
     * and clears stale jelly spans so scrolling never clips out unrelated lines.
     */
    void onInnerScroll(float dx, float dy) {
        if (!Float.isFinite(dx) || !Float.isFinite(dy)) return;
        if (Math.abs(dx) < 0.5f && Math.abs(dy) < 0.5f) return;
        if (initialized) {
            curX += dx;
            targetX += dx;
            curTop += dy;
            targetTop += dy;
            curBottom += dy;
            targetBottom += dy;
        }
        for (Particle p : particles) {
            if (p.active) {
                p.x += dx;
                p.y += dy;
            }
        }
        clearAllJelly();
    }

    void clearAllJelly() {
        for (JellySpan s : jellySpans) s.active = false;
    }

    /**
     * Observe native cursor position in active text-node local coordinates.
     * Detects typing (rightward step -> jelly span), line wraps (clean snap without diagonal slash),
     * and deletion (leftward step -> particle burst).
     */
    void observeCursor(float x, float top, float bottom, float density, boolean dark, long now) {
        observeCursor(x, top, bottom, density, dark, now, true, 0);
    }

    /**
     * Observe native cursor position with optional text-edit metadata from Layout.draw.
     * When {@code textChanged} is false (pure caret tap, cursor handle drag, or spacebar cursor swipe),
     * typing/delete effects are suppressed and caret motion uses crisp low-latency tracking.
     */
    void observeCursor(float x, float top, float bottom, float density, boolean dark, long now,
                       boolean textChanged, int textDelta) {
        if (!Float.isFinite(x) || !Float.isFinite(top) || !Float.isFinite(bottom) || bottom <= top) return;
        float d = Math.max(1f, density);
        lastDensity = d;
        float lineH = Math.max(10f * d, bottom - top);
        boolean freshSession = !initialized || (now - lastCursorSeenAt) > (CURSOR_IDLE_HOLD_MS + CURSOR_FADE_OUT_MS);

        if (freshSession) {
            initialized = true;
            curX = targetX = x;
            curTop = targetTop = top;
            curBottom = targetBottom = bottom;
            velX = velTop = velBottom = 0f;
            fastCaretGlide = false;
            clearAllJelly();
            lastCursorSeenAt = now;
            lastMovedAt = now;
            lastStepAt = now;
            return;
        }

        float prevX = targetX;
        float prevTop = targetTop;
        float prevBottom = targetBottom;
        float dx = x - prevX;
        float dy = top - prevTop;
        boolean moved = Math.abs(dx) > 0.75f || Math.abs(dy) > 0.75f || Math.abs(bottom - prevBottom) > 0.75f;
        boolean recentlyTouched = (now - lastTouchAt) <= TOUCH_SUPPRESS_MS;
        boolean pureCaretNav = !textChanged || recentlyTouched;

        // If cursor teleported far (e.g. message sent/cleared, IME resized, or multi-line jump),
        // snap cleanly and drop stale jelly boxes so nothing clips unrelated text.
        if (Math.abs(dy) > lineH * 2.2f || Math.abs(dx) > 190f * d) {
            curX = targetX = x;
            curTop = targetTop = top;
            curBottom = targetBottom = bottom;
            velX = velTop = velBottom = 0f;
            fastCaretGlide = false;
            clearAllJelly();
            lastCursorSeenAt = now;
            lastMovedAt = now;
            lastStepAt = now;
            return;
        }

        boolean sameLine = Math.abs(dy) <= lineH * 0.55f;
        boolean wrappedForward = !sameLine && dy > lineH * 0.45f && dy <= lineH * 1.85f && x < prevX - 16f * d;
        boolean wrappedBackward = !sameLine && dy < -lineH * 0.45f && dy >= -lineH * 1.85f && prevX < x - 16f * d;

        if (!pureCaretNav && (now - lastCursorSeenAt) <= 1800L) {
            if (sameLine && dx <= -3.5f * d && dx >= -72f * d && textDelta <= 0) {
                // Backspace deletion on same line: burst energy particles across deleted character box
                spawnDeleteBurst(x, top, prevX, bottom, d, dark, now);
                clearJellyRightOf(x - 2f * d);
            } else if (wrappedBackward && textDelta <= 0) {
                // Wrapped line deletion back to previous line's end
                spawnDeleteBurst(Math.max(0f, prevX - 14f * d), prevTop, prevX + 2f * d, prevBottom, d, dark, now);
                clearAllJelly();
            } else if (sameLine && dx >= 3.5f * d && dx <= 72f * d && textDelta >= 0) {
                // Character / short word typed: trigger bouncy jelly text span
                spawnJellySpan(prevX, top, x, bottom, d, now);
            } else if (wrappedForward) {
                // Forward wrap to next line: drop old-line jelly to prevent mis-clipped lines on wrap/scroll
                clearAllJelly();
            }
        } else if (moved && pureCaretNav) {
            clearAllJelly();
        }

        boolean continuousHandleDrag = moved && !textChanged && lastCaretNavAt > 0L && (now - lastCaretNavAt) <= 160L;
        if (moved && pureCaretNav) {
            lastCaretNavAt = now;
        } else if (moved && textChanged) {
            lastCaretNavAt = 0L;
        }

        // On line wrap, continuous handle dragging, or large backward jump (e.g. clearing long text),
        // snap immediately so the energy cursor stays glued to the handle and never slashes diagonally.
        if (wrappedForward || wrappedBackward || continuousHandleDrag || (sameLine && dx < -72f * d)) {
            curX = targetX = x;
            curTop = targetTop = top;
            curBottom = targetBottom = bottom;
            velX = velTop = velBottom = 0f;
            fastCaretGlide = false;
            if (sameLine && dx < -72f * d) clearAllJelly();
            lastMovedAt = now;
            lastStepAt = now;
        } else if (moved) {
            if (!isCursorMoving()) {
                // Avoid a stale dt spike on the very first frame after resting.
                lastStepAt = now;
            }
            fastCaretGlide = pureCaretNav;
            targetX = x;
            targetTop = top;
            targetBottom = bottom;
            lastMovedAt = now;
        }
        lastCursorSeenAt = now;
    }

    private void spawnJellySpan(float left, float top, float right, float bottom, float d, long now) {
        float padX = 1.5f * d;
        float padY = 1.8f * d;
        float l = Math.min(left, right) - padX;
        float r = Math.max(left, right) + padX;
        float t = top - padY;
        float b = bottom + padY;

        // Composing-state & fast-burst anti-ghosting dedup:
        // merge overlapping or immediately adjacent rapid spans on the same row to keep Layout passes minimal.
        JellySpan slot = null;
        long oldestTime = Long.MAX_VALUE;
        JellySpan oldest = jellySpans[0];
        for (JellySpan s : jellySpans) {
            if (s.active && (now - s.bornAt) >= s.durationMs) {
                s.active = false;
            }
            if (s.active) {
                boolean sameRow = Math.abs((s.top + s.bottom) - (t + b)) < (b - t) * 0.9f;
                boolean overlaps = s.left <= r && s.right >= l;
                boolean rapidAdjacent = sameRow && (now - s.bornAt) <= JELLY_MERGE_WINDOW_MS
                        && l >= s.left - 4f * d && l <= s.right + 4f * d
                        && (r - Math.min(s.left, l)) <= 64f * d;
                if (sameRow && (overlaps || rapidAdjacent)) {
                    slot = s;
                    if (rapidAdjacent && !overlaps) {
                        l = Math.min(s.left, l);
                        r = Math.max(s.right, r);
                    }
                    break;
                }
                if (s.bornAt < oldestTime) {
                    oldestTime = s.bornAt;
                    oldest = s;
                }
            } else if (slot == null) {
                slot = s;
            }
        }
        if (slot == null) slot = oldest;
        slot.active = true;
        slot.left = l;
        slot.top = t;
        slot.right = r;
        slot.bottom = b;
        slot.bornAt = now;
        slot.durationMs = JELLY_DURATION_MS;
    }

    private void clearJellyRightOf(float x) {
        for (JellySpan s : jellySpans) {
            if (s.active && s.right >= x) {
                s.active = false;
            }
        }
    }

    private void spawnDeleteBurst(float left, float top, float right, float bottom, float d, boolean dark, long now) {
        float l = Math.min(left, right);
        float r = Math.max(left, right);
        float spanW = Math.max(8f * d, r - l);
        float spanH = Math.max(12f * d, bottom - top);
        int count = Math.min(14, Math.max(10, Math.round(spanW / (2.2f * d)) + 8));
        int[] palette = dark ? DARK_PARTICLE_COLORS : LIGHT_PARTICLE_COLORS;

        for (int i = 0; i < count; i++) {
            Particle p = allocateParticle(now);
            float fx = nextFloat();
            float fy = 0.12f + 0.76f * nextFloat();
            p.active = true;
            p.x = l + fx * spanW;
            p.y = top + fy * spanH;

            // Radial pop with subtle upward-right luminous drift
            float angle = (float) (nextFloat() * Math.PI * 2.0);
            float speed = (54f + 108f * nextFloat()) * d;
            p.vx = (float) Math.cos(angle) * speed + 20f * d;
            p.vy = (float) Math.sin(angle) * speed - 30f * d;
            p.radius = (1.75f + 2.15f * nextFloat()) * d;
            p.angle = nextFloat() * 360f;
            p.spin = (nextFloat() - 0.5f) * 340f;
            p.bornAt = now;
            p.lifeMs = 360L + (long) (nextFloat() * 160f);
            p.color = palette[Math.abs(nextInt()) % palette.length];
            p.diamond = (i % 3 == 0);
        }
    }

    private Particle allocateParticle(long now) {
        Particle oldest = particles[0];
        long oldestBorn = Long.MAX_VALUE;
        for (Particle p : particles) {
            if (!p.active || (now - p.bornAt) >= p.lifeMs) {
                p.active = false;
                return p;
            }
            if (p.bornAt < oldestBorn) {
                oldestBorn = p.bornAt;
                oldest = p;
            }
        }
        return oldest;
    }

    /** Advance cursor spring & particles to {@code now}. */
    void step(long now) {
        if (lastStepAt <= 0L) {
            lastStepAt = now;
            return;
        }
        float dt = (now - lastStepAt) / 1000f;
        lastStepAt = now;
        if (dt <= 0f) return;
        if (dt > 0.040f) dt = 0.040f;

        if (initialized) {
            // Sub-stepped spring-damper integration stays unconditionally stable even across 30-40ms frame spikes.
            // Pure caret repositioning uses a crisper critically-damped spring so tapping mid-text feels instant.
            float stiffness = fastCaretGlide ? 2400f : 580f;
            float damping = fastCaretGlide ? 96f : 42f;
            float maxSubStep = fastCaretGlide ? 0.005f : 0.012f;
            int subSteps = dt > maxSubStep ? (int) Math.ceil(dt / maxSubStep) : 1;
            float subDt = dt / subSteps;
            for (int i = 0; i < subSteps; i++) {
                float ax = (targetX - curX) * stiffness - velX * damping;
                velX += ax * subDt;
                curX += velX * subDt;

                float at = (targetTop - curTop) * stiffness - velTop * damping;
                velTop += at * subDt;
                curTop += velTop * subDt;

                float ab = (targetBottom - curBottom) * stiffness - velBottom * damping;
                velBottom += ab * subDt;
                curBottom += velBottom * subDt;
            }
            if (Math.abs(targetX - curX) < 0.25f && Math.abs(velX) < 1.5f) {
                curX = targetX;
                velX = 0f;
            }
            if (Math.abs(targetTop - curTop) < 0.25f && Math.abs(velTop) < 1.5f) {
                curTop = targetTop;
                velTop = 0f;
            }
            if (Math.abs(targetBottom - curBottom) < 0.25f && Math.abs(velBottom) < 1.5f) {
                curBottom = targetBottom;
                velBottom = 0f;
            }
            if (!isCursorMoving()) {
                fastCaretGlide = false;
            }
        }

        float drag = (float) Math.pow(0.915, dt * 60.0);
        float gravity = 92f * lastDensity;
        for (Particle p : particles) {
            if (!p.active) continue;
            if ((now - p.bornAt) >= p.lifeMs) {
                p.active = false;
                continue;
            }
            p.vx *= drag;
            p.vy = p.vy * drag + gravity * dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.angle += p.spin * dt;
        }

        for (JellySpan s : jellySpans) {
            if (s.active && (now - s.bornAt) >= s.durationMs) {
                s.active = false;
            }
        }
    }

    boolean hasActiveJelly(long now) {
        for (JellySpan s : jellySpans) {
            if (s.active && (now - s.bornAt) < s.durationMs) return true;
        }
        return false;
    }

    boolean hasActiveParticles(long now) {
        for (Particle p : particles) {
            if (p.active && (now - p.bornAt) < p.lifeMs) return true;
        }
        return false;
    }

    boolean isCursorMoving() {
        if (!initialized) return false;
        return Math.abs(targetX - curX) > 0.35f || Math.abs(velX) > 3f
                || Math.abs(targetTop - curTop) > 0.35f || Math.abs(targetBottom - curBottom) > 0.35f;
    }

    float cursorVisibility(long now) {
        if (!initialized || lastCursorSeenAt <= 0L) return 0f;
        long idle = now - lastCursorSeenAt;
        if (idle <= CURSOR_IDLE_HOLD_MS) return 1f;
        long fade = idle - CURSOR_IDLE_HOLD_MS;
        if (fade >= CURSOR_FADE_OUT_MS) return 0f;
        float u = 1f - fade / (float) CURSOR_FADE_OUT_MS;
        return u * u;
    }

    /** True when high-rate animation (spring glide / particle burst / jelly bounce) needs 60-120fps frames. */
    boolean isBurstAnimating(long now) {
        return hasActiveParticles(now) || hasActiveJelly(now) || (cursorVisibility(now) > 0.01f && isCursorMoving());
    }

    /** True when any visual effect (including gentle resting cursor breathing) needs periodic frames. */
    boolean needsFrame(long now) {
        return isBurstAnimating(now) || cursorVisibility(now) > 0.01f;
    }

    /**
     * Draw Jelly Text using exact complementary clipping around newly typed character bounds:
     * pass 1 draws the full text with active jelly boxes clipped out (zero double-draw ghosting);
     * pass 2 redraws each active jelly box with squash-and-stretch spring transform.
     */
    boolean drawJellyLayout(Canvas canvas, Matrix invMatrix, float density, long now, Runnable drawOriginal) {
        if (canvas == null || invMatrix == null || drawOriginal == null || !hasActiveJelly(now)) {
            return false;
        }
        ensurePaints();
        int activeCount = 0;
        for (JellySpan s : jellySpans) {
            if (s.active && (now - s.bornAt) < s.durationMs) activeCount++;
        }
        if (activeCount == 0) return false;

        // Pass 1: draw stable text with active jelly rectangles cleanly carved out
        int baseSave = canvas.save();
        try {
            for (JellySpan s : jellySpans) {
                if (!s.active || (now - s.bornAt) >= s.durationMs) continue;
                mapRect(invMatrix, s.left, s.top, s.right, s.bottom, tempRect);
                canvas.clipOutRect(tempRect);
            }
            drawOriginal.run();
        } finally {
            canvas.restoreToCount(baseSave);
        }

        // Pass 2: draw each newly typed span with elastic squash-and-stretch transform
        for (JellySpan s : jellySpans) {
            if (!s.active || (now - s.bornAt) >= s.durationMs) continue;
            mapRect(invMatrix, s.left, s.top, s.right, s.bottom, tempRect);
            float sx = s.scaleX(now);
            float sy = s.scaleY(now);
            float dy = s.offsetY(now, density);
            float px = tempRect.centerX();
            float py = tempRect.bottom;
            int spanSave = canvas.save();
            try {
                canvas.translate(0f, dy);
                canvas.scale(sx, sy, px, py);
                canvas.clipRect(tempRect);
                drawOriginal.run();
            } finally {
                canvas.restoreToCount(spanSave);
            }
        }
        return true;
    }

    /** Draw luminous jelly shimmer, bursting delete particles, and energy cursor into the target Canvas. */
    void drawOverlay(Canvas canvas, Matrix invMatrix, float density, boolean dark, long now) {
        if (canvas == null || invMatrix == null) return;
        ensurePaints();
        step(now);
        float d = Math.max(1f, density);

        // 1. Soft ice-cyan jelly shimmer behind/around newly typed character
        for (JellySpan s : jellySpans) {
            if (!s.active) continue;
            float t = s.progress(now);
            if (t >= 0.72f) continue;
            float alpha = (1f - t / 0.72f);
            alpha = alpha * alpha * (dark ? 0.24f : 0.18f);
            mapRect(invMatrix, s.left, s.top, s.right, s.bottom, tempRect);
            float dy = s.offsetY(now, d);
            tempRect.offset(0f, dy * 0.5f);
            jellyGlowPaint.setColor(withAlpha(dark ? 0x0067e8f9 : 0x0038bdf8, alpha));
            float r = Math.min(tempRect.width(), tempRect.height()) * 0.35f;
            canvas.drawRoundRect(tempRect, r, r, jellyGlowPaint);
        }

        // 2. Luminous delete burst particles
        for (Particle p : particles) {
            if (!p.active) continue;
            float t = (now - p.bornAt) / (float) Math.max(1L, p.lifeMs);
            if (t >= 1f) {
                p.active = false;
                continue;
            }
            float fade = 1f - t;
            float alpha = fade * fade;
            float scale = 0.35f + 0.65f * (float) Math.sqrt(fade);
            mapPts[0] = p.x;
            mapPts[1] = p.y;
            invMatrix.mapPoints(mapPts, 0, mapPts, 0, 1);
            float px = mapPts[0];
            float py = mapPts[1];
            float rad = p.radius * scale;

            // Soft outer halo
            particlePaint.setColor(withAlpha(p.color, alpha * (dark ? 0.34f : 0.26f)));
            canvas.drawCircle(px, py, rad * 2.15f, particlePaint);

            // Crisp luminous core
            particlePaint.setColor(withAlpha(p.color, alpha * 0.95f));
            if (p.diamond) {
                int s = canvas.save();
                canvas.translate(px, py);
                canvas.rotate(p.angle);
                diamondPath.rewind();
                float r2 = rad * 1.25f;
                diamondPath.moveTo(0f, -r2);
                diamondPath.lineTo(r2 * 0.68f, 0f);
                diamondPath.lineTo(0f, r2);
                diamondPath.lineTo(-r2 * 0.68f, 0f);
                diamondPath.close();
                canvas.drawPath(diamondPath, particlePaint);
                canvas.restoreToCount(s);
            } else {
                canvas.drawCircle(px, py, rad, particlePaint);
            }
        }

        // 3. Energy Cursor (spring glide + velocity energy trail + dual glow + crisp bright core)
        float vis = cursorVisibility(now);
        if (vis <= 0.01f) return;

        mapPts[0] = curX;
        mapPts[1] = curTop;
        mapPts[2] = curX;
        mapPts[3] = curBottom;
        invMatrix.mapPoints(mapPts);
        float cx = mapPts[0];
        float top = mapPts[1];
        float bottom = mapPts[3];
        if (bottom <= top) return;

        // Smooth breathing only when resting; full bright intensity while typing/gliding
        float breath = 1f;
        long sinceMove = now - lastMovedAt;
        if (sinceMove > 340L && !isCursorMoving()) {
            float phase = ((sinceMove - 340L) % 1080L) / 1080f;
            breath = 0.40f + 0.60f * (0.5f + 0.5f * (float) Math.cos(phase * Math.PI * 2.0));
        }
        float masterAlpha = vis * breath;

        float coreW = 2.25f * d;
        float coreR = coreW * 0.5f;
        int outerRgb = dark ? 0x0067e8f9 : 0x0038bdf8;
        int midRgb = dark ? 0x0038bdf8 : 0x001677ff;
        int coreRgb = dark ? 0x0058b0ff : 0x001677ff;

        // Velocity-stretched energy comet trail while gliding rapidly
        float absVel = Math.abs(velX);
        if (absVel > 24f * d) {
            float trailLen = Math.min(24f * d, absVel * 0.042f);
            float dir = velX > 0f ? -1f : 1f; // trail stretches behind movement direction
            float trailAlpha = Math.min(1f, (absVel - 24f * d) / (120f * d)) * vis;
            for (int seg = 1; seg <= 3; seg++) {
                float frac = seg / 3f;
                float segAlpha = trailAlpha * (1f - frac * 0.72f) * (dark ? 0.36f : 0.28f);
                float xEnd = cx + dir * trailLen * frac;
                float l = Math.min(cx, xEnd);
                float r = Math.max(cx, xEnd);
                float vInset = (bottom - top) * 0.08f * frac;
                trailPaint.setColor(withAlpha(outerRgb, segAlpha));
                tempRect.set(l, top + vInset, r, bottom - vInset);
                canvas.drawRoundRect(tempRect, coreR * 1.4f, coreR * 1.4f, trailPaint);
            }
        }

        // Outer soft cyan aura
        glowPaint.setColor(withAlpha(outerRgb, masterAlpha * (dark ? 0.24f : 0.18f)));
        tempRect.set(cx - coreW * 2.25f, top - 2.2f * d, cx + coreW * 2.25f, bottom + 2.2f * d);
        canvas.drawRoundRect(tempRect, coreW * 2.25f, coreW * 2.25f, glowPaint);

        // Mid luminous blue bloom
        glowPaint.setColor(withAlpha(midRgb, masterAlpha * (dark ? 0.48f : 0.36f)));
        tempRect.set(cx - coreW * 1.15f, top - 0.8f * d, cx + coreW * 1.15f, bottom + 0.8f * d);
        canvas.drawRoundRect(tempRect, coreW * 1.15f, coreW * 1.15f, glowPaint);

        // Crisp sky-blue energy core
        corePaint.setColor(withAlpha(coreRgb, masterAlpha));
        tempRect.set(cx - coreW * 0.5f, top, cx + coreW * 0.5f, bottom);
        canvas.drawRoundRect(tempRect, coreR, coreR, corePaint);

        // Subtle luminous white filament at the very center of the energy bar
        corePaint.setColor(withAlpha(0x00ffffff, masterAlpha * (dark ? 0.72f : 0.55f)));
        float innerHalf = Math.max(0.5f, coreW * 0.20f);
        tempRect.set(cx - innerHalf, top + 1.2f * d, cx + innerHalf, bottom - 1.2f * d);
        canvas.drawRoundRect(tempRect, innerHalf, innerHalf, corePaint);
    }

    // Accessors for unit tests
    float currentCursorX() { return curX; }
    float currentCursorTop() { return curTop; }
    float targetCursorX() { return targetX; }
    float targetCursorTop() { return targetTop; }
    int activeParticleCount(long now) {
        int c = 0;
        for (Particle p : particles) if (p.active && (now - p.bornAt) < p.lifeMs) c++;
        return c;
    }
    int activeJellyCount(long now) {
        int c = 0;
        for (JellySpan s : jellySpans) if (s.active && (now - s.bornAt) < s.durationMs) c++;
        return c;
    }

    private void mapRect(Matrix inv, float l, float t, float r, float b, RectF out) {
        mapPts[0] = l;
        mapPts[1] = t;
        mapPts[2] = r;
        mapPts[3] = b;
        inv.mapPoints(mapPts);
        out.set(Math.min(mapPts[0], mapPts[2]), Math.min(mapPts[1], mapPts[3]),
                Math.max(mapPts[0], mapPts[2]), Math.max(mapPts[1], mapPts[3]));
    }

    private static int withAlpha(int rgb, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255f)));
        return (a << 24) | (rgb & 0x00ffffff);
    }

    private int nextInt() {
        int x = rngState;
        x ^= (x << 13);
        x ^= (x >>> 17);
        x ^= (x << 5);
        rngState = x;
        return x;
    }

    private float nextFloat() {
        return (nextInt() & 0x00ffffff) / (float) 0x01000000;
    }
}
