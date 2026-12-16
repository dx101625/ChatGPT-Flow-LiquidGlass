package app.chatgpt.flow;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.PixelCopy;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;

/**
 * Captures MainActivity's Window surface specifically for separate-window popups,
 * dropdown menus, model pickers, dialogs, and native PopupWindows using double-buffered
 * zero-copy PixelCopy swaps while clipping out the unpainted void behind an open IME keyboard.
 */
final class WindowBackdrop {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint mirrorPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Rect srcRect = new Rect();
    private final RectF dstRect = new RectF();
    private final int[] screen = new int[2];

    private Bitmap backBuffer;
    private Bitmap frontBuffer;
    private long capturedAt;
    private long nextRequestAt;
    private int lastImeBottom = -1;
    private int generation;
    private boolean pending;

    boolean drawInto(Canvas target, Window mainWindow, float originX, float originY,
                     FlowRenderer fallbackFlow, float viewportW, float viewportH,
                     int base, boolean flowEnabled, int speed, int strength, long frameTime,
                     Runnable onCaptured) {
        if (fallbackFlow != null && viewportW > 0 && viewportH > 0) {
            fallbackFlow.drawAt(target, viewportW, viewportH, base, base, flowEnabled, speed, strength, frameTime);
        }
        if (Build.VERSION.SDK_INT < 26 || mainWindow == null) return fallbackFlow != null;

        WindowManager.LayoutParams attrs = mainWindow.getAttributes();
        if (attrs != null && (attrs.flags & WindowManager.LayoutParams.FLAG_SECURE) != 0) {
            return fallbackFlow != null;
        }
        View decor = mainWindow.peekDecorView();
        if (decor == null || !decor.isAttachedToWindow() || decor.getWidth() < 64 || decor.getHeight() < 64) {
            return fallbackFlow != null;
        }

        int fullW = decor.getWidth();
        int fullH = decor.getHeight();
        int imeBottom = 0;
        if (Build.VERSION.SDK_INT >= 30) {
            WindowInsets insets = decor.getRootWindowInsets();
            if (insets != null) {
                imeBottom = Math.max(0, insets.getInsets(WindowInsets.Type.ime()).bottom);
            }
        }
        int visibleH = Math.max(64, Math.min(fullH, fullH - imeBottom));

        long now = SystemClock.uptimeMillis();
        boolean imeChanged = lastImeBottom >= 0 && lastImeBottom != imeBottom;
        lastImeBottom = imeBottom;
        if (Looper.myLooper() == handler.getLooper()
                && !pending && now >= nextRequestAt
                && (frontBuffer == null || imeChanged || now - capturedAt > 1500)) {
            requestCapture(mainWindow, fullW, fullH, now, onCaptured);
        }

        if (frontBuffer != null && !frontBuffer.isRecycled() && now - capturedAt < 8000) {
            decor.getLocationOnScreen(screen);
            float left = screen[0] - originX;
            float top = screen[1] - originY;
            int snapW = frontBuffer.getWidth();
            int snapVisibleH = Math.max(1, Math.min(frontBuffer.getHeight(),
                    Math.round(frontBuffer.getHeight() * (visibleH / (float) fullH))));

            srcRect.set(0, 0, snapW, snapVisibleH);
            dstRect.set(left, top, left + fullW, top + visibleH);
            target.drawBitmap(frontBuffer, srcRect, dstRect, paint);

            // When the IME keyboard is open, MainActivity's surface below visibleH is an unpainted dark void.
            // Mirror the clean visible chat surface softly across visibleH so popups spanning the keyboard
            // edge remain C0-continuous in brightness and color with zero dark seam.
            if (imeBottom > 0 && visibleH < fullH) {
                int save = target.save();
                try {
                    target.clipRect(left, top + visibleH, left + fullW, top + fullH);
                    target.scale(1f, -1f, left, top + visibleH);
                    mirrorPaint.setAlpha(185);
                    target.drawBitmap(frontBuffer, srcRect, dstRect, mirrorPaint);
                } finally {
                    target.restoreToCount(save);
                }
            }
            return true;
        }
        return fallbackFlow != null;
    }

    private void requestCapture(Window window, int decorW, int decorH, long now, Runnable onCaptured) {
        float scale = Math.min(1f, 540f / decorW);
        int w = Math.max(64, Math.round(decorW * scale));
        int h = Math.max(64, Math.round(decorH * scale));
        if (backBuffer == null || backBuffer.isRecycled()
                || backBuffer.getWidth() != w || backBuffer.getHeight() != h
                || backBuffer == frontBuffer) {
            backBuffer = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        }
        final Bitmap targetBuffer = backBuffer;
        final int requestGen = generation;
        pending = true;
        nextRequestAt = now + 260;
        try {
            PixelCopy.request(window, targetBuffer, status -> {
                pending = false;
                if (requestGen != generation) return;
                if (status != PixelCopy.SUCCESS) {
                    nextRequestAt = SystemClock.uptimeMillis() + 600;
                    return;
                }
                Bitmap previousFront = frontBuffer;
                frontBuffer = targetBuffer;
                backBuffer = previousFront;
                capturedAt = SystemClock.uptimeMillis();
                if (onCaptured != null) onCaptured.run();
            }, handler);
        } catch (IllegalArgumentException | IllegalStateException error) {
            pending = false;
            nextRequestAt = now + 600;
        }
    }

    void invalidate() {
        capturedAt = 0;
        if (!pending) nextRequestAt = 0;
    }

    void clear() {
        generation++;
        pending = false;
        capturedAt = 0;
        nextRequestAt = 0;
        lastImeBottom = -1;
        frontBuffer = null;
        backBuffer = null;
    }
}
