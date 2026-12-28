package app.chatgpt.flow;

import android.view.MotionEvent;

/**
 * iOS 26-style time-stepped spring-physics drag & slot-snapping state machine for ChatGPT's
 * floating bottom tab dock (MainTabBar) and variable-width top pill rows (CodexRemoteHomeHostSelector,
 * PillTabRow, PagerPillTabRow, PagerTabRow, SiteTrafficAnalyticsRangeSelector).
 *
 * Key guarantees:
 * - True dt sub-stepped spring integration (120Hz crisp 1:1 follow, zero framerate-dependent lag).
 * - Velocity-driven horizontal liquid stretch & optical tilt, plus soft rubber-band resistance at edges.
 * - Real child-slot bounds tracking so compact dragging glides smoothly across unequal-width tabs
 *   and releasing snaps elastically to the exact target slot center and true slot width (never missing gaps).
 * - Requires dragging into a different slot to switch (no accidental quick-flick switches).
 */
final class TabBarDragState {
    private static final int MAX_SLOTS = 8;
    private static final long MAX_SETTLE_MS = 420L;
    private static final long SWITCH_GLOW_MS = 280L;
    private static final long PRESS_RAMP_MS = 95L;

    private final boolean variableWidthPill;
    private float dockLeft, dockTop, dockRight, dockBottom;
    private boolean hasDockBounds;
    private float calibratedPillCenterY = Float.NaN;
    private float calibratedPillHeight = Float.NaN;
    private float calibratedPillWidth = Float.NaN;

    // Measured real option slots (screen X coordinates, sorted left-to-right)
    private final float[] slotLefts = new float[MAX_SLOTS];
    private final float[] slotRights = new float[MAX_SLOTS];
    private int slotCount;

    // Native pill motion tracking (for tap-triggered switches)
    private float lastNativePillX = Float.NaN;
    private float nativeVelocityTilt;
    private long nativeMovedAt;

    // Active touch/drag state
    private boolean pressed;
    private boolean dragging;
    private boolean consumedCurrentGesture;
    private boolean synthesizing;
    private float downX;
    private float downY;
    private int startSlot = -1;
    private int hoveredSlot = -1;
    private float targetX = Float.NaN;
    private float targetW = Float.NaN;
    private float pendingTapXVal = Float.NaN;
    private long pressedAt;
    private long releasedAt;
    private boolean settling;

    // Spring-damper physical state (screen pixels)
    private float curX = Float.NaN;
    private float velX;
    private float curW = Float.NaN;
    private float velW;
    private long lastStepAt;
    private float lastDensity = 3f;

    // One-shot haptic event flags consumed by FlowModule on the UI thread
    private boolean pendingCrossHaptic;
    private boolean pendingConfirmHaptic;

    TabBarDragState() {
        this(false);
    }

    TabBarDragState(boolean variableWidthPill) {
        this.variableWidthPill = variableWidthPill;
    }

    void updateDockBounds(float screenLeft, float screenTop, float screenRight, float screenBottom) {
        dockLeft = screenLeft;
        dockTop = screenTop;
        dockRight = screenRight;
        dockBottom = screenBottom;
        hasDockBounds = screenRight > screenLeft && screenBottom > screenTop;
    }

    /** Record measured screen-space horizontal bounds of each option/tab inside the row. */
    void updateSlots(float[] lefts, float[] rights, int count) {
        if (lefts == null || rights == null || count < 2) {
            return;
        }
        int n = Math.min(count, MAX_SLOTS);
        int valid = 0;
        for (int i = 0; i < n; i++) {
            float l = lefts[i];
            float r = rights[i];
            if (!Float.isFinite(l) || !Float.isFinite(r) || r <= l + 4f) continue;
            slotLefts[valid] = l;
            slotRights[valid] = r;
            valid++;
        }
        if (valid < 2) return;
        // Insertion sort left-to-right (n <= 8)
        for (int i = 1; i < valid; i++) {
            float l = slotLefts[i];
            float r = slotRights[i];
            int j = i - 1;
            while (j >= 0 && slotLefts[j] > l) {
                slotLefts[j + 1] = slotLefts[j];
                slotRights[j + 1] = slotRights[j];
                j--;
            }
            slotLefts[j + 1] = l;
            slotRights[j + 1] = r;
        }
        slotCount = valid;
    }

    void observeNativePill(float screenCenterX, float screenCenterY, float width, float height,
                           float density, long now) {
        float d = Math.max(1f, density);
        lastDensity = d;
        if (Float.isFinite(screenCenterY) && height > 18f * d && height < 80f * d) {
            calibratedPillCenterY = screenCenterY;
            calibratedPillHeight = height;
        }
        float maxPillW = variableWidthPill ? 460f * d : 180f * d;
        if (width > 24f * d && width < maxPillW) {
            calibratedPillWidth = width;
        }
        if (!Float.isNaN(lastNativePillX)) {
            float delta = screenCenterX - lastNativePillX;
            if (Math.abs(delta) > 0.75f) {
                nativeVelocityTilt = Math.max(-1f, Math.min(1f, delta / (d * 4.5f)));
                nativeMovedAt = now;
            }
        }
        lastNativePillX = screenCenterX;
        // Once Compose's native pill snaps onto the newly selected slot during settle, lock target to it
        if (settling && !dragging && Float.isFinite(screenCenterX)) {
            targetX = screenCenterX;
            if (width > 24f * d && width < maxPillW) targetW = width;
        }
    }

    boolean hasCalibratedPill() {
        return !Float.isNaN(calibratedPillCenterY) && !Float.isNaN(calibratedPillHeight);
    }

    float pillCenterY() {
        return calibratedPillCenterY;
    }

    float pillHeight() {
        return calibratedPillHeight;
    }

    boolean isSynthesizing() {
        return synthesizing;
    }

    void setSynthesizing(boolean value) {
        synthesizing = value;
    }

    boolean consumeCrossHaptic() {
        if (!pendingCrossHaptic) return false;
        pendingCrossHaptic = false;
        return true;
    }

    boolean consumeConfirmHaptic() {
        if (!pendingConfirmHaptic) return false;
        pendingConfirmHaptic = false;
        return true;
    }

    /**
     * Observe Android MotionEvent on the activity window.
     * Returns:
     * 0 = pass event through normally
     * 1 = cancel native press (just transitioned from press into horizontal drag)
     * 2 = consume event (active horizontal drag or cancelled-back release)
     * 3 = finish drag and synthesize tap at pendingTapX()/pendingTapY()
     */
    int observeTouch(MotionEvent event, float density, long now) {
        if (event == null) return 0;
        return observePointer(event.getActionMasked(), event.getRawX(), event.getRawY(), density, now);
    }

    /** Pure-Java pointer state machine (also directly exercised by JVM unit tests). */
    int observePointer(int action, float rx, float ry, float density, long now) {
        if (synthesizing || !hasDockBounds) return 0;
        float d = Math.max(1f, density);
        lastDensity = d;
        float slop = Math.max(6f * d, 12f);

        if (action == MotionEvent.ACTION_DOWN) {
            consumedCurrentGesture = false;
            dragging = false;
            float padX = 10f * d;
            float padY = 14f * d;
            if (rx >= dockLeft - padX && rx <= dockRight + padX
                    && ry >= dockTop - padY && ry <= dockBottom + padY) {
                pressed = true;
                settling = false;
                pressedAt = now;
                downX = rx;
                downY = ry;
                startSlot = resolveSlotAt(rx, d);
                hoveredSlot = startSlot;
                float initX = !Float.isNaN(lastNativePillX) ? lastNativePillX : slotCenterOrClamp(startSlot, rx, d);
                float initW = !Float.isNaN(calibratedPillWidth) ? calibratedPillWidth : fallbackPillWidth(d);
                curX = initX;
                targetX = initX;
                velX = 0f;
                curW = initW;
                targetW = initW;
                velW = 0f;
                lastStepAt = now;
            } else {
                pressed = false;
            }
            return 0;
        }

        if (!pressed) return 0;

        if (action == MotionEvent.ACTION_MOVE) {
            float dx = rx - downX;
            float dy = ry - downY;
            if (!dragging) {
                if (Math.abs(dx) >= slop && Math.abs(dx) >= Math.abs(dy) * 0.72f) {
                    dragging = true;
                    consumedCurrentGesture = true;
                    // Align droplet start cleanly with the pressed slot/native pill and smoothly chase finger
                    lastStepAt = now;
                    updateDragTarget(rx, d, now);
                    return 1;
                }
                if (Math.abs(dy) > 14f * d && Math.abs(dy) > Math.abs(dx) * 1.35f) {
                    // Clear vertical scroll intent: release cleanly to host ScrollView/LazyColumn
                    pressed = false;
                    releasedAt = now;
                    settling = false;
                    return 0;
                }
                return 0;
            }
            updateDragTarget(rx, d, now);
            return 2;
        }

        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            boolean wasDragging = dragging;
            if (wasDragging) {
                updateDragTarget(rx, d, now);
            }
            pressed = false;
            dragging = false;
            releasedAt = now;
            lastStepAt = now;

            if (wasDragging && action == MotionEvent.ACTION_UP) {
                consumedCurrentGesture = false;
                int finalSlot = resolveSlotAt(clampToDock(rx), d);
                if (finalSlot >= 0) hoveredSlot = finalSlot;
                // Strictly require landing inside a different target slot (no accidental flick switches).
                boolean switchTab = hoveredSlot >= 0 && startSlot >= 0 && hoveredSlot != startSlot;
                if (switchTab) {
                    float snapX = slotCenterOrClamp(hoveredSlot, rx, d);
                    float snapW = slotWidthOrFallback(hoveredSlot, d);
                    pendingTapXVal = snapX;
                    targetX = snapX;
                    targetW = snapW;
                    settling = true;
                    pendingConfirmHaptic = true;
                    return 3;
                }
                // Cancelled back to origin slot: bounce elastically back to the active native pill.
                targetX = !Float.isNaN(lastNativePillX) ? lastNativePillX : slotCenterOrClamp(startSlot, downX, d);
                targetW = !Float.isNaN(calibratedPillWidth) ? calibratedPillWidth : slotWidthOrFallback(startSlot, d);
                settling = true;
                return 2;
            }
            boolean consume = consumedCurrentGesture;
            consumedCurrentGesture = false;
            if (wasDragging) {
                targetX = !Float.isNaN(lastNativePillX) ? lastNativePillX : curX;
                targetW = !Float.isNaN(calibratedPillWidth) ? calibratedPillWidth : curW;
                settling = true;
            }
            return consume ? 2 : 0;
        }
        return consumedCurrentGesture ? 2 : 0;
    }

    private void updateDragTarget(float rawX, float d, long now) {
        step(now);
        float minX = trackMinX(d);
        float maxX = trackMaxX(d);
        float rubberLimit = 22f * d;
        float desiredX;
        if (rawX < minX) {
            desiredX = minX - rubberBand(minX - rawX, rubberLimit);
        } else if (rawX > maxX) {
            desiredX = maxX + rubberBand(rawX - maxX, rubberLimit);
        } else {
            desiredX = rawX;
        }
        targetX = desiredX;
        targetW = compactDragWidth(d);

        int nextSlot = resolveSlotAt(clampToDock(rawX), d);
        if (nextSlot >= 0 && nextSlot != hoveredSlot) {
            if (hoveredSlot >= 0) {
                pendingCrossHaptic = true;
            }
            hoveredSlot = nextSlot;
        }
    }

    private void step(long now) {
        if (lastStepAt <= 0L) {
            lastStepAt = now;
            return;
        }
        float dt = (now - lastStepAt) / 1000f;
        lastStepAt = now;
        if (dt <= 0f) return;
        if (dt > 0.040f) dt = 0.040f;

        if (!Float.isNaN(targetX) && !Float.isNaN(curX)) {
            // While dragging: razor-sharp 1:1 follow with micro-inertia (zeta ~ 0.98).
            // While settling after release: authentic iOS 26 elastic spring snap (zeta ~ 0.74).
            float kX = dragging ? 2800f : 460f;
            float cX = dragging ? 104f : 32f;
            float kW = dragging ? 560f : 440f;
            float cW = dragging ? 42f : 34f;
            float maxSub = dragging ? 0.005f : 0.006f;
            int subSteps = dt > maxSub ? (int) Math.ceil(dt / maxSub) : 1;
            float subDt = dt / subSteps;
            for (int i = 0; i < subSteps; i++) {
                float ax = (targetX - curX) * kX - velX * cX;
                velX += ax * subDt;
                curX += velX * subDt;

                if (!Float.isNaN(targetW) && !Float.isNaN(curW)) {
                    float aw = (targetW - curW) * kW - velW * cW;
                    velW += aw * subDt;
                    curW += velW * subDt;
                }
            }
            if (!dragging && settling) {
                boolean posDone = Math.abs(targetX - curX) < 0.35f && Math.abs(velX) < 2.5f;
                boolean widthDone = Float.isNaN(targetW) || Float.isNaN(curW)
                        || (Math.abs(targetW - curW) < 0.5f && Math.abs(velW) < 4f);
                if (posDone && widthDone) {
                    curX = targetX;
                    velX = 0f;
                    if (!Float.isNaN(targetW)) curW = targetW;
                    velW = 0f;
                    settling = false;
                }
            }
        }
    }

    private static float rubberBand(float overshoot, float limit) {
        if (overshoot <= 0f || limit <= 0f) return 0f;
        return limit * (1f - 1f / (1f + overshoot / limit));
    }

    private float clampToDock(float rawX) {
        if (!hasDockBounds) return rawX;
        return Math.max(dockLeft, Math.min(dockRight, rawX));
    }

    private float fallbackPillWidth(float d) {
        if (!hasDockBounds) return 68f * d;
        float dockW = dockRight - dockLeft;
        return variableWidthPill ? Math.min(96f * d, dockW * 0.32f) : Math.max(54f * d, dockW * 0.24f);
    }

    private float compactDragWidth(float d) {
        float baseW = !Float.isNaN(calibratedPillWidth) ? calibratedPillWidth : fallbackPillWidth(d);
        if (!variableWidthPill) {
            return baseW;
        }
        // Keep top-bar shuttle compact and agile while gliding across unequal-width options.
        return Math.max(62f * d, Math.min(104f * d, baseW));
    }

    private float trackMinX(float d) {
        if (slotCount >= 2) {
            return (slotLefts[0] + slotRights[0]) * 0.5f;
        }
        float halfW = compactDragWidth(d) * 0.5f;
        float minX = dockLeft + Math.max(halfW + 4f * d, 24f * d);
        return Math.min(minX, (dockLeft + dockRight) * 0.5f);
    }

    private float trackMaxX(float d) {
        if (slotCount >= 2) {
            return (slotLefts[slotCount - 1] + slotRights[slotCount - 1]) * 0.5f;
        }
        float halfW = compactDragWidth(d) * 0.5f;
        float maxX = dockRight - Math.max(halfW + 4f * d, 24f * d);
        return Math.max(maxX, (dockLeft + dockRight) * 0.5f);
    }

    private int fallbackSlotCount(float d) {
        if (!hasDockBounds) return 0;
        float dockW = dockRight - dockLeft;
        float unitW = !Float.isNaN(calibratedPillWidth) && calibratedPillWidth > 24f * d
                ? calibratedPillWidth : fallbackPillWidth(d);
        int est = Math.round(dockW / Math.max(24f * d, unitW));
        return Math.max(2, Math.min(6, est));
    }

    int resolveSlotAt(float rawX, float d) {
        if (slotCount >= 2) {
            // Direct hit inside a measured slot
            for (int i = 0; i < slotCount; i++) {
                if (rawX >= slotLefts[i] && rawX <= slotRights[i]) return i;
            }
            // In gap or edge: pick nearest slot by horizontal midpoint boundary
            for (int i = 0; i < slotCount - 1; i++) {
                float boundary = (slotRights[i] + slotLefts[i + 1]) * 0.5f;
                if (rawX < boundary) return i;
            }
            return slotCount - 1;
        }
        if (!hasDockBounds) return -1;
        int n = fallbackSlotCount(d);
        if (n < 2) return -1;
        float frac = (rawX - dockLeft) / Math.max(1f, dockRight - dockLeft);
        int idx = (int) Math.floor(frac * n);
        return Math.max(0, Math.min(n - 1, idx));
    }

    private float slotCenterOrClamp(int slot, float fallbackX, float d) {
        if (slot >= 0 && slot < slotCount) {
            return (slotLefts[slot] + slotRights[slot]) * 0.5f;
        }
        if (hasDockBounds && slot >= 0) {
            int n = fallbackSlotCount(d);
            if (n >= 2 && slot < n) {
                float cellW = (dockRight - dockLeft) / n;
                return dockLeft + cellW * (slot + 0.5f);
            }
        }
        return clampToDock(fallbackX);
    }

    private float slotWidthOrFallback(int slot, float d) {
        if (slot >= 0 && slot < slotCount) {
            return Math.max(36f * d, slotRights[slot] - slotLefts[slot]);
        }
        if (!Float.isNaN(calibratedPillWidth)) return calibratedPillWidth;
        if (hasDockBounds) {
            int n = fallbackSlotCount(d);
            if (n >= 2) return Math.max(40f * d, (dockRight - dockLeft) / n - 6f * d);
        }
        return fallbackPillWidth(d);
    }

    float pendingTapX() {
        return !Float.isNaN(pendingTapXVal) ? pendingTapXVal : (dockLeft + dockRight) * 0.5f;
    }

    float pendingTapY() {
        if (hasCalibratedPill()) return calibratedPillCenterY;
        return (dockTop + dockBottom) * 0.5f;
    }

    /** Returns 0..1 morph amount for turning the selected indicator into a magnified Liquid Glass droplet. */
    float liquidMorph(long now) {
        float dragMorph = 0f;
        if (pressed || dragging) {
            float t = Math.min(1f, Math.max(0f, (now - pressedAt) / (float) PRESS_RAMP_MS));
            // Smooth ease-out rise into full magnified lens
            float ease = 1f - (1f - t) * (1f - t);
            dragMorph = dragging ? 1f : (0.35f + 0.65f * ease);
        } else if (releasedAt > 0L) {
            long elapsed = now - releasedAt;
            if (elapsed >= 0L && elapsed < MAX_SETTLE_MS) {
                if (settling) {
                    float u = 1f - elapsed / (float) MAX_SETTLE_MS;
                    dragMorph = Math.max(0.18f, u * u);
                } else {
                    float u = 1f - Math.min(1f, elapsed / 180f);
                    dragMorph = u * u;
                }
            } else {
                settling = false;
            }
        }
        float switchMorph = 0f;
        if (nativeMovedAt > 0L) {
            long elapsed = now - nativeMovedAt;
            if (elapsed >= 0L && elapsed < SWITCH_GLOW_MS) {
                float u = 1f - elapsed / (float) SWITCH_GLOW_MS;
                switchMorph = u * u;
            }
        }
        return Math.max(dragMorph, switchMorph);
    }

    boolean isDragging() {
        return dragging;
    }

    boolean isPressedOrDragging() {
        return pressed || dragging;
    }

    boolean animating(long now) {
        return dragging || settling || liquidMorph(now) > 0.01f;
    }

    float currentDropletScreenX(float fallbackNativeCenterX, long now) {
        if (dragging || settling) {
            step(now);
            if (!Float.isNaN(curX)) return curX;
        }
        curX = fallbackNativeCenterX;
        targetX = fallbackNativeCenterX;
        velX = 0f;
        return fallbackNativeCenterX;
    }

    float currentDropletWidth(float fallbackNativeWidth, float density, long now) {
        if (dragging || settling) {
            step(now);
            if (!Float.isNaN(curW)) {
                float speedNorm = velocityStretchNorm(density);
                return curW * (1f + 0.14f * speedNorm);
            }
        }
        curW = fallbackNativeWidth;
        targetW = fallbackNativeWidth;
        velW = 0f;
        return fallbackNativeWidth;
    }

    /** Volume-preserving vertical scale factor during high-speed horizontal glide (1.0 at rest, down to ~0.945). */
    float currentVerticalSquash(float density) {
        if (!dragging && !settling) return 1f;
        return 1f - 0.055f * velocityStretchNorm(density);
    }

    private float velocityStretchNorm(float density) {
        float d = Math.max(1f, density);
        return Math.max(0f, Math.min(1f, Math.abs(velX) / (900f * d)));
    }

    float currentTilt(long now) {
        if (dragging || settling) {
            step(now);
            float d = Math.max(1f, lastDensity);
            return Math.max(-1f, Math.min(1f, velX / (650f * d)));
        }
        if (nativeMovedAt > 0L && (now - nativeMovedAt) < SWITCH_GLOW_MS) {
            float u = 1f - (now - nativeMovedAt) / (float) SWITCH_GLOW_MS;
            return nativeVelocityTilt * u;
        }
        return 0f;
    }

    int hoveredSlot() { return hoveredSlot; }
    int slotCount() { return slotCount; }

    void reset() {
        pressed = false;
        dragging = false;
        settling = false;
        consumedCurrentGesture = false;
        synthesizing = false;
        startSlot = -1;
        hoveredSlot = -1;
        slotCount = 0;
        releasedAt = 0L;
        nativeMovedAt = 0L;
        lastStepAt = 0L;
        curX = Float.NaN;
        targetX = Float.NaN;
        velX = 0f;
        curW = Float.NaN;
        targetW = Float.NaN;
        velW = 0f;
        pendingTapXVal = Float.NaN;
        lastNativePillX = Float.NaN;
        nativeVelocityTilt = 0f;
        pendingCrossHaptic = false;
        pendingConfirmHaptic = false;
    }
}
