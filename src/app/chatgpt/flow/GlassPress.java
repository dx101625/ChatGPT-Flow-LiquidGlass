package app.chatgpt.flow;

import android.view.MotionEvent;

/** 2D touch press, drag tilt, focus point, and damped spring rebound for Liquid Glass surfaces. */
final class GlassPress {
    private static final long PRESS_MS = 120;
    private static final long RELEASE_MS = 380;

    private float originX, originY, x, y, releasedAmount;
    private long pressedAt = -1;
    private long releasedAt = -1;
    private int pointerId = -1;

    void observe(MotionEvent event, long time) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pointerId = event.getPointerId(0);
                originX = x = event.getRawX();
                originY = y = event.getRawY();
                pressedAt = time;
                releasedAt = -1;
                break;
            case MotionEvent.ACTION_MOVE:
                if (pointerId != -1) {
                    int idx = event.findPointerIndex(pointerId);
                    if (idx == 0) {
                        x = event.getRawX();
                        y = event.getRawY();
                    } else if (idx > 0) {
                        x = event.getRawX() + (event.getX(idx) - event.getX(0));
                        y = event.getRawY() + (event.getY(idx) - event.getY(0));
                    }
                }
                break;
            case MotionEvent.ACTION_POINTER_UP:
                if (event.getPointerId(event.getActionIndex()) == pointerId) release(time);
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                release(time);
                break;
        }
    }

    private void release(long time) {
        if (pointerId == -1) return;
        releasedAmount = Math.max(0.25f, amount(time));
        releasedAt = time;
        pointerId = -1;
    }

    void reset() {
        pointerId = -1;
        pressedAt = releasedAt = -1;
    }

    boolean animating(long time) {
        return pressedAt >= 0 && (releasedAt < 0 ? time - pressedAt < PRESS_MS + 32 : time - releasedAt < RELEASE_MS);
    }

    boolean releaseFinished(long time) {
        return releasedAt >= 0 && time - releasedAt >= RELEASE_MS;
    }

    boolean hits(float left, float top, float width, float height, long time) {
        // A held finger still owns the surface after the press ramp stops animating.
        return pressedAt >= 0 && !releaseFinished(time) && originX >= left && originX <= left + width
                && originY >= top && originY <= top + height;
    }

    float amount(long time) {
        if (pressedAt < 0) return 0f;
        if (releasedAt < 0) {
            float remaining = 1f - Math.min(1f, (time - pressedAt) / (float) PRESS_MS);
            return 1f - remaining * remaining * remaining;
        }
        float fraction = Math.min(1f, (time - releasedAt) / (float) RELEASE_MS);
        if (fraction >= 1f) return 0f;
        // Under-damped liquid droplet spring rebound.
        return releasedAmount * (float) (Math.exp(-5.4 * fraction) * Math.cos(10.8 * fraction));
    }

    float tilt(float density) {
        return Math.max(-1f, Math.min(1f, (x - originX) / Math.max(1f, density * 38f)));
    }

    float tiltY(float density) {
        return Math.max(-1f, Math.min(1f, (y - originY) / Math.max(1f, density * 38f)));
    }

    float focus(float left, float width) {
        return width <= 0f ? 0f : Math.max(-1f, Math.min(1f, (x - left) * 2f / width - 1f));
    }

    float focusY(float top, float height) {
        return height <= 0f ? 0f : Math.max(-1f, Math.min(1f, (y - top) * 2f / height - 1f));
    }
}
