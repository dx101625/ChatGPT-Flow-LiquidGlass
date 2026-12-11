package app.chatgpt.flow;

import android.graphics.RectF;
import android.os.SystemClock;
import android.view.MotionEvent;

/**
 * Tracks iOS 26-style press-and-drag Liquid Glass droplet interaction on ChatGPT's floating MainTabBar,
 * plus automatic pill vertical calibration from Loov0's native animated indicator.
 */
final class TabBarDragState {
    private static final long SETTLE_MS = 240L;
    private static final long SWITCH_GLOW_MS = 280L;

    private final boolean variableWidthPill;
    final RectF dockScreenBounds = new RectF();
    private boolean hasDockBounds;
    private float calibratedPillCenterY = Float.NaN;
    private float calibratedPillHeight = Float.NaN;
    private float calibratedPillWidth = Float.NaN;

    private float lastNativePillX = Float.NaN;
    private float nativeVelocityTilt;
    private long nativeMovedAt;

    private boolean pressed;
    private boolean dragging;
    private boolean consumedCurrentGesture;
    private boolean synthesizing;
    private float downX;
    private float downY;
    private float dragX;
    private float rawTapX = Float.NaN;
    private float smoothX = Float.NaN;
    private float smoothWidth = Float.NaN;
    private float dragTilt;
    private long pressedAt;
    private long releasedAt;
    private float lastReleaseX = Float.NaN;
    private float lastReleaseWidth = Float.NaN;

    TabBarDragState() {
        this(false);
    }

    TabBarDragState(boolean variableWidthPill) {
        this.variableWidthPill = variableWidthPill;
    }

    void updateDockBounds(float screenLeft, float screenTop, float screenRight, float screenBottom) {
        dockScreenBounds.set(screenLeft, screenTop, screenRight, screenBottom);
        hasDockBounds = screenRight > screenLeft && screenBottom > screenTop;
    }

    void observeNativePill(float screenCenterX, float screenCenterY, float width, float height,
                           float density, long now) {
        if (Float.isFinite(screenCenterY) && height > 18f * density && height < 80f * density) {
            calibratedPillCenterY = screenCenterY;
            calibratedPillHeight = height;
        }
        float maxPillW = variableWidthPill ? 420f * density : 180f * density;
        if (width > 28f * density && width < maxPillW) {
            calibratedPillWidth = width;
        }
        if (!Float.isNaN(lastNativePillX)) {
            float delta = screenCenterX - lastNativePillX;
            if (Math.abs(delta) > 0.75f) {
                nativeVelocityTilt = Math.max(-1f, Math.min(1f, delta / (Math.max(1f, density) * 4.5f)));
                nativeMovedAt = now;
            }
        }
        lastNativePillX = screenCenterX;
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

    /**
     * Returns:
     * 0 = pass event through normally
     * 1 = cancel native press (just transitioned from press into horizontal drag)
     * 2 = consume event (active horizontal drag over tab bar)
     * 3 = finish drag and synthesize tap at getPendingTapX/Y()
     */
    int observeTouch(MotionEvent event, float density, long now) {
        if (synthesizing || !hasDockBounds || event == null) return 0;
        int action = event.getActionMasked();
        float rx = event.getRawX();
        float ry = event.getRawY();
        float slop = Math.max(8f * density, 16f);

        if (action == MotionEvent.ACTION_DOWN) {
            consumedCurrentGesture = false;
            dragging = false;
            float padY = 8f * density;
            if (rx >= dockScreenBounds.left - 8f * density && rx <= dockScreenBounds.right + 8f * density
                    && ry >= dockScreenBounds.top - padY && ry <= dockScreenBounds.bottom + padY) {
                pressed = true;
                pressedAt = now;
                downX = rx;
                downY = ry;
                rawTapX = clampTapX(rx, density);
                dragX = clampTrackX(rx, density);
                if (Float.isNaN(smoothX)) smoothX = !Float.isNaN(lastNativePillX) ? lastNativePillX : dragX;
                if (Float.isNaN(smoothWidth) && !Float.isNaN(calibratedPillWidth)) smoothWidth = calibratedPillWidth;
                dragTilt = 0f;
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
                if (Math.abs(dx) > slop && Math.abs(dx) >= Math.abs(dy) * 0.85f) {
                    dragging = true;
                    consumedCurrentGesture = true;
                    updateDragTarget(rx, density);
                    return 1;
                }
                if (Math.abs(dy) > slop * 1.4f) {
                    // Vertical scroll started near the dock: release dock press cleanly.
                    pressed = false;
                    releasedAt = now;
                    return 0;
                }
                return 0;
            }
            updateDragTarget(rx, density);
            return 2;
        }

        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            boolean wasDragging = dragging;
            if (wasDragging) {
                updateDragTarget(rx, density);
                lastReleaseX = !Float.isNaN(smoothX) ? smoothX : dragX;
                lastReleaseWidth = !Float.isNaN(smoothWidth) ? smoothWidth : calibratedPillWidth;
            }
            pressed = false;
            dragging = false;
            releasedAt = now;
            if (wasDragging && action == MotionEvent.ACTION_UP) {
                consumedCurrentGesture = false;
                float minSwitchDist = variableWidthPill
                        ? 18f * density
                        : (!Float.isNaN(calibratedPillWidth) ? calibratedPillWidth * 0.52f : 36f * density);
                float endRefX = variableWidthPill && !Float.isNaN(rawTapX) ? rawTapX : dragX;
                if (Math.abs(endRefX - downX) >= minSwitchDist) {
                    return 3;
                }
                return 2;
            }
            boolean consume = consumedCurrentGesture;
            consumedCurrentGesture = false;
            return consume ? 2 : 0;
        }
        return consumedCurrentGesture ? 2 : 0;
    }

    private void updateDragTarget(float rawX, float density) {
        rawTapX = clampTapX(rawX, density);
        float clamped = clampTrackX(rawX, density);
        float prev = Float.isNaN(smoothX) ? clamped : smoothX;
        float delta = clamped - prev;
        dragX = clamped;
        smoothX = prev + delta * 0.48f;
        dragTilt = Math.max(-1f, Math.min(1f, delta / (Math.max(1f, density) * 5.5f)));
    }

    private float clampTapX(float rawX, float density) {
        float edgePad = 12f * density;
        float minX = dockScreenBounds.left + edgePad;
        float maxX = dockScreenBounds.right - edgePad;
        if (maxX <= minX) return dockScreenBounds.centerX();
        return Math.max(minX, Math.min(maxX, rawX));
    }

    private float dragVisualWidth(float nativeWidth, float density) {
        if (!variableWidthPill) return nativeWidth;
        return Math.max(68f * density, Math.min(118f * density, nativeWidth));
    }

    private float clampTrackX(float rawX, float density) {
        float baseW = !Float.isNaN(calibratedPillWidth) ? calibratedPillWidth : 64f * density;
        float halfPill = (variableWidthPill ? dragVisualWidth(baseW, density) : baseW) * 0.5f;
        float margin = variableWidthPill
                ? Math.max(halfPill + 6f * density, 24f * density)
                : Math.max(halfPill + 4f * density, 26f * density);
        float minX = dockScreenBounds.left + margin;
        float maxX = dockScreenBounds.right - margin;
        if (maxX <= minX) return dockScreenBounds.centerX();
        return Math.max(minX, Math.min(maxX, rawX));
    }

    float pendingTapX() {
        if (variableWidthPill && !Float.isNaN(rawTapX)) return rawTapX;
        return !Float.isNaN(lastReleaseX) ? lastReleaseX : dockScreenBounds.centerX();
    }

    float pendingTapY() {
        if (hasCalibratedPill()) return calibratedPillCenterY;
        return dockScreenBounds.centerY();
    }

    /** Returns 0..1 morph amount for turning the inner selected indicator into a magnified Liquid Glass droplet. */
    float liquidMorph(long now) {
        float dragMorph = 0f;
        if (pressed || dragging) {
            float t = Math.min(1f, Math.max(0f, (now - pressedAt) / 110f));
            dragMorph = dragging ? 1f : (0.72f * t + 0.28f);
        } else if (releasedAt > 0L) {
            long elapsed = now - releasedAt;
            if (elapsed >= 0L && elapsed < SETTLE_MS) {
                float u = 1f - elapsed / (float) SETTLE_MS;
                dragMorph = u * u;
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
        return liquidMorph(now) > 0.01f;
    }

    float currentDropletScreenX(float fallbackNativeCenterX, long now) {
        if (dragging) {
            if (Float.isNaN(smoothX)) smoothX = dragX;
            else smoothX += (dragX - smoothX) * 0.35f;
            return smoothX;
        }
        if (!Float.isNaN(lastReleaseX) && releasedAt > 0L && (now - releasedAt) < SETTLE_MS) {
            float t = Math.min(1f, Math.max(0f, (now - releasedAt) / (float) SETTLE_MS));
            // Smoothly spring from release X toward the new native tab pill center X.
            float ease = 1f - (1f - t) * (1f - t) * (1f - t);
            return lastReleaseX + (fallbackNativeCenterX - lastReleaseX) * ease;
        }
        smoothX = fallbackNativeCenterX;
        return fallbackNativeCenterX;
    }

    float currentDropletWidth(float fallbackNativeWidth, float density, long now) {
        if (!variableWidthPill) return fallbackNativeWidth;
        if (dragging) {
            float targetW = dragVisualWidth(fallbackNativeWidth, density);
            if (Float.isNaN(smoothWidth)) smoothWidth = fallbackNativeWidth;
            else smoothWidth += (targetW - smoothWidth) * 0.30f;
            return smoothWidth;
        }
        if (!Float.isNaN(lastReleaseWidth) && releasedAt > 0L && (now - releasedAt) < SETTLE_MS) {
            float t = Math.min(1f, Math.max(0f, (now - releasedAt) / (float) SETTLE_MS));
            float ease = 1f - (1f - t) * (1f - t) * (1f - t);
            return lastReleaseWidth + (fallbackNativeWidth - lastReleaseWidth) * ease;
        }
        smoothWidth = fallbackNativeWidth;
        return fallbackNativeWidth;
    }

    float currentTilt(long now) {
        if (dragging) return dragTilt;
        if (nativeMovedAt > 0L && (now - nativeMovedAt) < SWITCH_GLOW_MS) {
            float u = 1f - (now - nativeMovedAt) / (float) SWITCH_GLOW_MS;
            return nativeVelocityTilt * u;
        }
        return 0f;
    }

    void reset() {
        pressed = false;
        dragging = false;
        consumedCurrentGesture = false;
        synthesizing = false;
        releasedAt = 0L;
        nativeMovedAt = 0L;
        smoothX = Float.NaN;
        smoothWidth = Float.NaN;
        rawTapX = Float.NaN;
        lastReleaseX = Float.NaN;
        lastReleaseWidth = Float.NaN;
        lastNativePillX = Float.NaN;
        dragTilt = 0f;
        nativeVelocityTilt = 0f;
    }
}
