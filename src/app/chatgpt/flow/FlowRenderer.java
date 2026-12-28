package app.chatgpt.flow;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.RenderNode;
import android.graphics.Shader;
import android.os.Build;
import android.os.SystemClock;
import android.util.Log;

public final class FlowRenderer {
    private static final float[] FALLOFF = {0f, .48f, .78f, 1f};
    private static final long PROCESS_START = SystemClock.uptimeMillis();
    private static LiquidGlassRenderer sharedLiquid;
    private static boolean sharedLiquidUnavailable;

    /** Process-wide visual configuration shared across all FlowRenderer instances in the target app. */
    private static volatile String globalBgMode = Palette.BG_MODE_FLOW;
    private static volatile String globalFlowTheme = Palette.THEME_AURORA;
    private static volatile int[] globalMaterialAccents;
    private static volatile Bitmap globalWallpaperLight;
    private static volatile Bitmap globalWallpaperDark;
    private static volatile int globalWallpaperVeil = Palette.DEFAULT_WALLPAPER_VEIL;
    private static volatile long globalStyleVersion = 1L;

    static void configureGlobalStyle(String bgMode, String flowTheme, int[] materialAccents,
                                     Bitmap wallpaper, int wallpaperVeil) {
        configureGlobalStyle(bgMode, flowTheme, materialAccents, wallpaper, null, wallpaperVeil);
    }

    static void configureGlobalStyle(String bgMode, String flowTheme, int[] materialAccents,
                                     Bitmap lightWallpaper, Bitmap darkWallpaper, int wallpaperVeil) {
        String normMode = Palette.normalizeBgMode(bgMode);
        String normTheme = Palette.normalizeTheme(flowTheme);
        int normVeil = Palette.clamp(wallpaperVeil, 0, 70);
        if (normMode.equals(globalBgMode)
                && normTheme.equals(globalFlowTheme)
                && normVeil == globalWallpaperVeil
                && globalWallpaperLight == lightWallpaper
                && globalWallpaperDark == darkWallpaper
                && java.util.Arrays.equals(globalMaterialAccents, materialAccents)) {
            return;
        }
        globalBgMode = normMode;
        globalFlowTheme = normTheme;
        globalMaterialAccents = materialAccents;
        globalWallpaperLight = lightWallpaper;
        globalWallpaperDark = darkWallpaper;
        globalWallpaperVeil = normVeil;
        globalStyleVersion++;
    }

    private static boolean validBitmap(Bitmap bmp) {
        return bmp != null && !bmp.isRecycled();
    }

    private static Bitmap activeWallpaperFor(boolean darkBase) {
        if (darkBase) {
            Bitmap d = globalWallpaperDark;
            if (validBitmap(d)) return d;
            Bitmap l = globalWallpaperLight;
            return validBitmap(l) ? l : null;
        }
        Bitmap l = globalWallpaperLight;
        if (validBitmap(l)) return l;
        Bitmap d = globalWallpaperDark;
        return validBitmap(d) ? d : null;
    }

    static boolean isGlobalStaticWallpaperActive() {
        return Palette.BG_MODE_WALLPAPER.equals(globalBgMode)
                && (validBitmap(globalWallpaperLight) || validBitmap(globalWallpaperDark));
    }

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
    private final Matrix translation = new Matrix();
    private final Matrix cropMatrix = new Matrix();
    private final Glow[] glows = {
        new Glow(.25f, .16f, .38f, .16f, .56f, .83f, .1f),
        new Glow(.81f, .38f, .37f, .24f, .50f, 1.07f, .3f),
        new Glow(.57f, .76f, .42f, .24f, .58f, 1.24f, .55f),
        new Glow(.10f, .90f, .37f, .17f, .51f, 1.49f, .76f)
    };
    private LinearGradient background;
    private BackdropBlur blur;
    private boolean blurUnavailable;
    private RenderNode sceneCache;
    private boolean sceneCacheDirty = true;
    private long backdropEpoch = 1L;
    private float width, height;
    private int base, strength = -1;
    private long phaseTime = Long.MIN_VALUE;
    private int phaseSpeed;
    private long appliedStyleVersion = -1L;
    private Bitmap cropBitmapRef;
    private float cropW, cropH;

    public void draw(Canvas canvas, float w, float h, int base, boolean enabled,
                     int speed, int intensity) {
        draw(canvas, w, h, base, base, enabled, speed, intensity);
    }

    public void draw(Canvas canvas, float w, float h, int base, int original, boolean enabled,
                     int speed, int intensity) {
        drawAt(canvas, w, h, base, original, enabled, speed, intensity, SystemClock.uptimeMillis());
    }

    public void drawAt(Canvas canvas, float w, float h, int base, int original, boolean enabled,
                       int speed, int intensity, long time) {
        if (w <= 0 || h <= 0) return;
        boolean staticWall = enabled && isGlobalStaticWallpaperActive();
        if (!enabled || (!staticWall && intensity == 0)) {
            fill(canvas, 0, 0, w, h, original);
            return;
        }
        prepare(w, h, base, intensity, time, speed, staticWall);
        if (Build.VERSION.SDK_INT >= 29 && canvas.isHardwareAccelerated()) {
            int iw = Math.max(1, Math.round(w));
            int ih = Math.max(1, Math.round(h));
            if (sceneCache == null) {
                sceneCache = new RenderNode("FlowGradientCache");
                sceneCache.setClipToBounds(true);
                sceneCacheDirty = true;
            }
            if (sceneCacheDirty || !sceneCache.hasDisplayList()) {
                sceneCache.setPosition(0, 0, iw, ih);
                Canvas rec = sceneCache.beginRecording(iw, ih);
                try {
                    drawScene(rec, 0, 0, w, h);
                } finally {
                    sceneCache.endRecording();
                }
                sceneCacheDirty = false;
            }
            canvas.drawRenderNode(sceneCache);
            return;
        }
        drawScene(canvas, 0, 0, w, h);
    }

    void drawClipped(Canvas canvas, float left, float top, float right, float bottom,
                     float w, float h, int base, int original, boolean enabled,
                     int speed, int intensity, long time) {
        if (w <= 0 || h <= 0 || right <= left || bottom <= top) return;
        boolean staticWall = enabled && isGlobalStaticWallpaperActive();
        if (!enabled || (!staticWall && intensity == 0)) {
            fill(canvas, left, top, right, bottom, original);
            return;
        }
        prepare(w, h, base, intensity, time, speed, staticWall);
        drawScene(canvas, left, top, right, bottom);
    }

    // The canvas is already clipped to the surface and translated to backdrop coordinates.
    void drawGlass(Canvas canvas, RectF bounds, float w, float h, int base, int intensity,
                   long time, int speed, float radius) {
        boolean staticWall = isGlobalStaticWallpaperActive();
        if (!staticWall && intensity == 0) {
            fill(canvas, bounds.left, bounds.top, bounds.right, bounds.bottom, base);
            return;
        }
        prepare(w, h, base, intensity, time, speed, staticWall);
        if (radius > 0 && !blurUnavailable && canvas.isHardwareAccelerated()) {
            try {
                if (blur == null) blur = new BackdropBlur();
                blur.draw(canvas, this, w, h, radius, bounds);
                return;
            } catch (ReflectiveOperationException | LinkageError | RuntimeException error) {
                blurUnavailable = true;
                blur = null;
            }
        }
        drawScene(canvas, bounds.left, bounds.top, bounds.right, bounds.bottom);
    }

    long backdropEpoch() {
        return backdropEpoch ^ (globalStyleVersion << 11);
    }

    boolean drawLiquid(Canvas canvas, Object surfaceKey, RectF bounds, float w, float h, int base, int intensity,
                       long time, int speed, LiquidGlassRenderer.OpticsParams params,
                       LiquidGlassRenderer.BackdropRecorder recorder, Path outline) {
        return drawLiquid(canvas, surfaceKey, bounds, w, h, base, intensity, time, speed, params, recorder, outline, 0L);
    }

    boolean drawLiquid(Canvas canvas, Object surfaceKey, RectF bounds, float w, float h, int base, int intensity,
                       long time, int speed, LiquidGlassRenderer.OpticsParams params,
                       LiquidGlassRenderer.BackdropRecorder recorder, Path outline, long cacheEpoch) {
        return drawLiquid(canvas, surfaceKey, bounds, w, h, base, intensity, time, speed,
                params, recorder, outline, cacheEpoch, Float.NaN);
    }

    boolean drawLiquid(Canvas canvas, Object surfaceKey, RectF bounds, float w, float h, int base, int intensity,
                       long time, int speed, LiquidGlassRenderer.OpticsParams params,
                       LiquidGlassRenderer.BackdropRecorder recorder, Path outline, long cacheEpoch, float stripMinLeft) {
        return drawLiquid(canvas, surfaceKey, bounds, w, h, base, intensity, time, speed,
                params, recorder, outline, cacheEpoch, stripMinLeft, null);
    }

    boolean drawLiquid(Canvas canvas, Object surfaceKey, RectF bounds, float w, float h, int base, int intensity,
                       long time, int speed, LiquidGlassRenderer.OpticsParams params,
                       LiquidGlassRenderer.BackdropRecorder recorder, Path outline, long cacheEpoch,
                       float stripMinLeft, LiquidGlassRenderer.CacheValidator cacheValidator) {
        if (Build.VERSION.SDK_INT < 33 || sharedLiquidUnavailable) return false;
        try {
            boolean staticWall = isGlobalStaticWallpaperActive();
            if (staticWall || intensity > 0) prepare(w, h, base, intensity, time, speed, staticWall);
            boolean firstDraw = sharedLiquid == null;
            if (firstDraw) sharedLiquid = new LiquidGlassRenderer();
            LiquidGlassRenderer.BackdropRecorder actualRecorder = recorder != null ? recorder
                    : (rec, left, top, right, bottom) -> {
                        drawClipped(rec, left, top, right, bottom, w, h, base, base, staticWall || intensity > 0, speed, intensity, time);
                        return true;
                    };
            long flowMix = (backdropEpoch() * 31L) ^ ((staticWall || intensity > 0) ? 1L : 2L) ^ ((long) base << 17);
            long effectiveEpoch = cacheEpoch > 0L ? (cacheEpoch ^ flowMix) : 0L;
            LiquidGlassRenderer.CacheValidator mixedValidator = cacheValidator == null ? null : () -> {
                long e = cacheValidator.currentEpoch();
                return e == 0L ? 0L : (e ^ flowMix);
            };
            if (!sharedLiquid.draw(canvas, surfaceKey, bounds, w, h, params, actualRecorder, outline,
                    effectiveEpoch, stripMinLeft, mixedValidator)) {
                return false;
            }
            if (firstDraw) Log.i("FlowLiquidGlass", "Apple clear liquid glass lens rendered");
            return true;
        } catch (LinkageError | RuntimeException error) {
            sharedLiquidUnavailable = true;
            sharedLiquid = null;
            Log.w("FlowLiquidGlass", "Liquid glass unavailable, using frosted material", error);
            return false;
        }
    }

    void resetLiquid() {
        if (sharedLiquid != null) sharedLiquid.reset();
        sceneCache = null;
        sceneCacheDirty = true;
        backdropEpoch++;
    }

    void drawScene(Canvas canvas, float left, float top, float right, float bottom) {
        boolean darkBase = Palette.isDark(base);
        Bitmap bmp = Palette.BG_MODE_WALLPAPER.equals(globalBgMode) ? activeWallpaperFor(darkBase) : null;
        if (bmp != null) {
            boolean dedicatedDark = darkBase && validBitmap(globalWallpaperDark);
            drawWallpaperScene(canvas, bmp, darkBase, dedicatedDark, left, top, right, bottom);
            return;
        }
        paint.setColor(0xffffffff);
        paint.setShader(background);
        canvas.drawRect(left, top, right, bottom, paint);
        for (Glow glow : glows) {
            if (glow.x + glow.radius < left || glow.x - glow.radius > right
                    || glow.y + glow.radius < top || glow.y - glow.radius > bottom) continue;
            paint.setShader(glow.shader);
            canvas.drawCircle(glow.x, glow.y, glow.radius, paint);
        }
    }

    private void drawWallpaperScene(Canvas canvas, Bitmap bmp, boolean darkBase, boolean dedicatedDark,
                                    float left, float top, float right, float bottom) {
        if (cropBitmapRef != bmp || cropW != width || cropH != height) {
            cropBitmapRef = bmp;
            cropW = width;
            cropH = height;
            float bw = Math.max(1f, bmp.getWidth());
            float bh = Math.max(1f, bmp.getHeight());
            float scale = Math.max(width / bw, height / bh);
            float dx = (width - bw * scale) * 0.5f;
            float dy = (height - bh * scale) * 0.5f;
            cropMatrix.setScale(scale, scale);
            cropMatrix.postTranslate(dx, dy);
        }
        int saved = canvas.save();
        try {
            canvas.clipRect(left, top, right, bottom);
            canvas.drawBitmap(bmp, cropMatrix, bitmapPaint);
            int veil = globalWallpaperVeil;
            if (veil > 0) {
                int effectiveVeil = darkBase ? Math.min(82, veil + (dedicatedDark ? 4 : 12)) : veil;
                int alpha = Math.round(255f * (effectiveVeil / 100f));
                int veilRgb = darkBase ? 0x000a0c10 : 0x00ffffff;
                paint.setShader(null);
                paint.setColor((alpha << 24) | veilRgb);
                canvas.drawRect(left, top, right, bottom, paint);
            }
        } finally {
            canvas.restoreToCount(saved);
        }
    }

    private void fill(Canvas canvas, float left, float top, float right, float bottom, int color) {
        paint.setShader(null);
        paint.setColor(color);
        canvas.drawRect(left, top, right, bottom, paint);
    }

    private void prepare(float w, float h, int base, int intensity, long time, int speed, boolean staticWall) {
        long styleVer = globalStyleVersion;
        if (staticWall) {
            if (width != w || height != h || this.base != base || appliedStyleVersion != styleVer) {
                if (width != w || height != h) blur = null;
                width = w;
                height = h;
                this.base = base;
                appliedStyleVersion = styleVer;
                sceneCacheDirty = true;
                backdropEpoch++;
                if (blur != null) blur.invalidate();
            }
            return;
        }
        if (background == null || width != w || height != h || this.base != base
                || strength != intensity || appliedStyleVersion != styleVer) {
            if (width != w || height != h) blur = null;
            width = w;
            height = h;
            this.base = base;
            strength = intensity;
            appliedStyleVersion = styleVer;
            boolean materialYou = Palette.BG_MODE_MATERIAL_YOU.equals(globalBgMode);
            int[] baseStops = materialYou
                    ? Palette.materialYouBase(base, intensity, globalMaterialAccents)
                    : Palette.meshBase(base, intensity, globalFlowTheme);
            int[] glowColors = materialYou
                    ? Palette.materialYouGlows(base, intensity, globalMaterialAccents)
                    : Palette.meshGlows(base, intensity, globalFlowTheme);
            background = new LinearGradient(0, 0, w * .34f, h, baseStops, null, Shader.TileMode.CLAMP);
            float extent = Math.max(w, h);
            for (int i = 0; i < glows.length; i++) glows[i].updateShader(extent, glowColors[i]);
            phaseTime = Long.MIN_VALUE;
            sceneCacheDirty = true;
            backdropEpoch++;
        }
        if (phaseTime == time && phaseSpeed == speed) return;
        long duration = Palette.durationMs(speed);
        for (Glow glow : glows) glow.move(w, h, time - PROCESS_START, duration, translation);
        phaseTime = time;
        phaseSpeed = speed;
        sceneCacheDirty = true;
        backdropEpoch++;
        if (blur != null) blur.invalidate();
    }

    private static final class Glow {
        private final float centerX, centerY, travelX, travelY, size, period, offset;
        private float x, y, radius;
        private RadialGradient shader;

        Glow(float centerX, float centerY, float travelX, float travelY, float size,
             float period, float offset) {
            this.centerX = centerX;
            this.centerY = centerY;
            this.travelX = travelX;
            this.travelY = travelY;
            this.size = size;
            this.period = period;
            this.offset = offset;
        }

        void updateShader(float extent, int color) {
            radius = extent * size;
            int rgb = color & 0xffffff;
            int alpha = color >>> 24;
            shader = new RadialGradient(0, 0, radius, new int[]{
                    color, (Math.round(alpha * .51f) << 24) | rgb,
                    (Math.round(alpha * .12f) << 24) | rgb, rgb
            }, FALLOFF, Shader.TileMode.CLAMP);
        }

        void move(float width, float height, long elapsed, long duration, Matrix translation) {
            long cycle = Math.round(duration * period);
            double angle = (Math.floorMod(elapsed, cycle) / (double) cycle + offset) * 2 * Math.PI;
            x = width * (centerX + travelX * (float) Math.sin(angle));
            y = height * (centerY + travelY * (float) Math.cos(angle));
            translation.setTranslate(x, y);
            shader.setLocalMatrix(translation);
        }
    }
}
