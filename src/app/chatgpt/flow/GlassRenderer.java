package app.chatgpt.flow;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/** Clips the shared backdrop and applies 4D Apple-style clear/regular Liquid Glass or frosted fallback. */
final class GlassRenderer {
    private static Constructor<?> edgeConstructor;
    private static Method position, begin, end, drawNode, clipBounds;
    private Object fadeNode;
    private final Paint tint = new Paint(3);
    private final Path path = new Path();
    private final RectF shape = new RectF();
    private final LiquidGlassRenderer.OpticsParams opticsParams = new LiquidGlassRenderer.OpticsParams();

    private Object createFadeNode() throws Exception {
        if (edgeConstructor == null) {
            Class<?> renderNodeClass = Class.forName("android.graphics.RenderNode");
            position = renderNodeClass.getMethod("setPosition", int.class, int.class, int.class, int.class);
            begin = renderNodeClass.getMethod("beginRecording", int.class, int.class);
            end = renderNodeClass.getMethod("endRecording");
            clipBounds = renderNodeClass.getMethod("setClipToBounds", boolean.class);
            drawNode = Canvas.class.getMethod("drawRenderNode", renderNodeClass);
            edgeConstructor = renderNodeClass.getConstructor(String.class);
        }
        Object node = edgeConstructor.newInstance("ChatGPTFlowEdgeFade");
        clipBounds.invoke(node, true);
        return node;
    }

    /** High-coverage opacity for the pure-Flow/Wallpaper sidebar drawer so underlying chat text never bleeds through. */
    static float sidebarMaterialOpacity(boolean dark, float panelScale) {
        float floor = dark ? 0.97f : 0.96f;
        float scaled = floor + Math.max(0f, panelScale - 0.85f) * 0.04f;
        return Math.min(0.99f, Math.max(floor, scaled));
    }

    /** Balanced glass veil alpha for the sidebar drawer: crisp list readability while keeping Flow/Wallpaper luminous. */
    static int sidebarTintAlpha(boolean dark, float panelScale) {
        float clampedScale = Math.max(0.88f, Math.min(1.45f, panelScale));
        int base = dark ? 156 : 164;
        return Palette.clamp(Math.round(base * clampedScale), dark ? 138 : 144, dark ? 212 : 216);
    }

    /**
     * Projects off-screen Compose GraphicsLayer surfaces (such as a closed sidebar drawer or its child pills
     * recorded at translationX = -drawerWidth before sliding in) into valid on-screen viewport coordinates so
     * FlowRenderer / custom wallpaper sampling never produces a blank or out-of-bounds cached DisplayList.
     */
    static float chromaticBubbleMaterialOpacity(boolean dark, float panelScale) {
        return Math.max(0.48f, Math.min(0.76f, (dark ? 0.56f : 0.58f) * Math.max(0.85f, panelScale)));
    }

    static int chromaticBubbleTintAlpha(boolean dark, float panelScale) {
        return Palette.clamp(Math.round((dark ? 124 : 132) * Math.max(0.85f, panelScale)), 104, 184);
    }

    /**
     * Maximum scroll translation (px) allowed before re-recording a cached GPU lens layer.
     * Smooth Flow gradients tolerate larger staggered reuse during scroll, whereas static custom
     * wallpapers contain crisp imagery that must re-sample tightly to prevent texture drag/snap.
     */
    static float cacheReuseMaxShift(boolean hasValidator, boolean staticWallpaper, boolean powerSave, int surfaceHash) {
        if (hasValidator) return 0.5f;
        if (staticWallpaper) return powerSave ? 3.5f : 1.5f;
        int stagger = (surfaceHash & 31);
        return powerSave ? (72f + stagger) : (24f + (stagger * 0.5f));
    }

    static void resolveCornerRadii(LiquidGlassRenderer.OpticsParams p, float[] customRadii,
                                   boolean rounded, boolean hasOutline, float rx, float ry,
                                   float shortSide, float density, boolean sidebarPanel,
                                   boolean selector, boolean modeTrack, boolean pill, boolean control,
                                   boolean composer, boolean userBubble, boolean codeBlock) {
        if (customRadii != null && customRadii.length == 4) {
            p.setRadii(customRadii[0], customRadii[1], customRadii[2], customRadii[3]);
        } else if (rounded && !hasOutline) {
            p.setUniformRadius(Math.min(rx, ry));
        } else if (sidebarPanel) {
            p.setRadii(0f, density * 24f, density * 24f, 0f);
        } else if (selector || modeTrack || pill || control) {
            p.setUniformRadius(Math.min(shortSide * 0.5f, density * 28f));
        } else if (composer) {
            // Composer drawRect sits inside Compose's native rounded-rect clip layer.
            p.setUniformRadius(Math.min(shortSide * 0.5f, density * 26f));
        } else if (userBubble) {
            // MessageBubble uses clip(RoundedCornerShape) + drawRect; fall back to ChatGPT's ~21dp bubble corner radius.
            p.setUniformRadius(Math.min(shortSide * 0.5f, density * 21f));
        } else if (codeBlock) {
            // CodeBlock uses clip(RoundedCornerShape) + drawRect; fall back to ~16dp container corner radius.
            p.setUniformRadius(Math.min(shortSide * 0.5f, density * 16f));
        } else {
            // Pure unrounded drawRect on panels stays rectangular (0dp) so borders never mismatch.
            p.setUniformRadius(0f);
        }
    }

    static float sampleOffsetX(float rectLeft, float rectWidth, float nodeX, float viewportWidth, boolean sidebarDrawer) {
        if (viewportWidth <= 0f || rectWidth <= 0f) return nodeX;
        float screenLeft = rectLeft + nodeX;
        float screenRight = screenLeft + rectWidth;
        if (sidebarDrawer && screenLeft < 0f) {
            return -rectLeft;
        }
        if (screenRight <= 1f) {
            float shift = Math.min(viewportWidth, Math.max(rectWidth, viewportWidth * 0.84f));
            float maxLeft = Math.max(0f, viewportWidth - rectWidth);
            float clamped = Math.max(0f, Math.min(maxLeft, screenLeft + shift));
            return clamped - rectLeft;
        }
        if (screenLeft >= viewportWidth - 1f) {
            float maxLeft = Math.max(0f, viewportWidth - rectWidth);
            return maxLeft - rectLeft;
        }
        return nodeX;
    }

    static float sampleOffsetY(float rectTop, float rectHeight, float nodeY, float viewportHeight) {
        if (viewportHeight <= 0f || rectHeight <= 0f) return nodeY;
        float screenTop = rectTop + nodeY;
        float screenBottom = screenTop + rectHeight;
        if (screenBottom <= 1f) {
            return -rectTop;
        }
        if (screenTop >= viewportHeight - 1f) {
            float maxTop = Math.max(0f, viewportHeight - rectHeight);
            return maxTop - rectTop;
        }
        return nodeY;
    }

    boolean drawFaded(Canvas canvas, RectF bounds, Paint mask, float nodeX, float nodeY,
                      FlowRenderer backdrop, float viewportWidth, float viewportHeight, int base,
                      int speed, int strength, long frameTime, float density, int blurDp, int opacity) throws Exception {
        if (!canvas.isHardwareAccelerated() || bounds.isEmpty() || backdrop == null) return false;
        if (fadeNode == null) fadeNode = createFadeNode();
        int left = (int) Math.floor(bounds.left), top = (int) Math.floor(bounds.top);
        int right = (int) Math.ceil(bounds.right), bottom = (int) Math.ceil(bounds.bottom);
        position.invoke(fadeNode, left, top, right, bottom);
        Canvas recording = (Canvas) begin.invoke(fadeNode, right - left, bottom - top);
        try {
            recording.translate(-left, -top);
            int save = recording.saveLayer(bounds, null, 31);
            try {
                if (!draw(recording, bounds, 0, 0, nodeX, nodeY, backdrop, viewportWidth, viewportHeight, base,
                        Palette.isDark(base) ? 0xff212121 : 0xffffffff, speed, strength, frameTime, density, blurDp, opacity, false)) return false;
                recording.drawRect(bounds, mask);
            } finally {
                recording.restoreToCount(save);
            }
        } finally {
            end.invoke(fadeNode);
        }
        drawNode.invoke(canvas, fadeNode);
        return true;
    }

    boolean draw(Canvas canvas, RectF rect, float rx, float ry, float nodeX, float nodeY,
                 FlowRenderer backdrop, float viewportWidth, float viewportHeight, int base,
                 int sourceColor, int speed, int strength, long frameTime, float density,
                 int blurDp, int opacity, boolean selected) {
        return draw(canvas, null, rect, rx, ry, nodeX, nodeY, backdrop, viewportWidth, viewportHeight, base, sourceColor, speed, strength,
                frameTime, density, blurDp, opacity, selected, null, null, GlassPolicy.NONE, 0, 0, 0, 0, 0, ComposerOptics.DEFAULT, true, false, null);
    }

    boolean draw(Canvas canvas, Object surfaceKey, RectF rect, float rx, float ry, float nodeX, float nodeY,
                 FlowRenderer backdrop, float viewportWidth, float viewportHeight, int base,
                 int sourceColor, int speed, int strength, long frameTime, float density,
                 int blurDp, int opacity, boolean selected, Path outline, int liquidRole,
                 float pressure, float tilt, float tiltY, float focus, float focusY,
                 ComposerOptics optics, boolean frosted, LiquidGlassRenderer.BackdropRecorder recorder) {
        return draw(canvas, surfaceKey, rect, rx, ry, nodeX, nodeY, backdrop, viewportWidth, viewportHeight,
                base, sourceColor, speed, strength, frameTime, density, blurDp, opacity, selected,
                outline, null, liquidRole, pressure, tilt, tiltY, focus, focusY, optics, frosted, false, recorder);
    }

    boolean draw(Canvas canvas, Object surfaceKey, RectF rect, float rx, float ry, float nodeX, float nodeY,
                 FlowRenderer backdrop, float viewportWidth, float viewportHeight, int base,
                 int sourceColor, int speed, int strength, long frameTime, float density,
                 int blurDp, int opacity, boolean selected, Path outline, float[] customRadii, int liquidRole,
                 float pressure, float tilt, float tiltY, float focus, float focusY,
                 ComposerOptics optics, boolean frosted, boolean powerSave,
                 LiquidGlassRenderer.BackdropRecorder recorder) {
        return draw(canvas, surfaceKey, rect, rx, ry, nodeX, nodeY, backdrop, viewportWidth, viewportHeight,
                base, sourceColor, speed, strength, frameTime, density, blurDp, opacity, selected,
                outline, customRadii, liquidRole, false, pressure, tilt, tiltY, focus, focusY,
                optics, frosted, powerSave, recorder);
    }

    boolean draw(Canvas canvas, Object surfaceKey, RectF rect, float rx, float ry, float nodeX, float nodeY,
                 FlowRenderer backdrop, float viewportWidth, float viewportHeight, int base,
                 int sourceColor, int speed, int strength, long frameTime, float density,
                 int blurDp, int opacity, boolean selected, Path outline, float[] customRadii, int liquidRole,
                 boolean sidebarDrawer, float pressure, float tilt, float tiltY, float focus, float focusY,
                 ComposerOptics optics, boolean frosted, boolean powerSave,
                 LiquidGlassRenderer.BackdropRecorder recorder) {
        return draw(canvas, surfaceKey, rect, rx, ry, nodeX, nodeY, backdrop, viewportWidth, viewportHeight,
                base, sourceColor, speed, strength, frameTime, density, blurDp, opacity, selected, outline,
                customRadii, liquidRole, sidebarDrawer, pressure, tilt, tiltY, focus, focusY, optics, frosted,
                powerSave, recorder, 0L);
    }

    boolean draw(Canvas canvas, Object surfaceKey, RectF rect, float rx, float ry, float nodeX, float nodeY,
                 FlowRenderer backdrop, float viewportWidth, float viewportHeight, int base,
                 int sourceColor, int speed, int strength, long frameTime, float density,
                 int blurDp, int opacity, boolean selected, Path outline, float[] customRadii, int liquidRole,
                 boolean sidebarDrawer, float pressure, float tilt, float tiltY, float focus, float focusY,
                 ComposerOptics optics, boolean frosted, boolean powerSave,
                 LiquidGlassRenderer.BackdropRecorder recorder, long cacheEpoch) {
        return draw(canvas, surfaceKey, rect, rx, ry, nodeX, nodeY, backdrop, viewportWidth, viewportHeight,
                base, sourceColor, speed, strength, frameTime, density, blurDp, opacity, selected, outline,
                customRadii, liquidRole, sidebarDrawer, pressure, tilt, tiltY, focus, focusY, optics, frosted,
                powerSave, recorder, cacheEpoch, null);
    }

    boolean draw(Canvas canvas, Object surfaceKey, RectF rect, float rx, float ry, float nodeX, float nodeY,
                 FlowRenderer backdrop, float viewportWidth, float viewportHeight, int base,
                 int sourceColor, int speed, int strength, long frameTime, float density,
                 int blurDp, int opacity, boolean selected, Path outline, float[] customRadii, int liquidRole,
                 boolean sidebarDrawer, float pressure, float tilt, float tiltY, float focus, float focusY,
                 ComposerOptics optics, boolean frosted, boolean powerSave,
                 LiquidGlassRenderer.BackdropRecorder recorder, long cacheEpoch,
                 LiquidGlassRenderer.CacheValidator cacheValidator) {
        if (!canvas.isHardwareAccelerated() || rect.isEmpty() || backdrop == null
                || viewportWidth <= 0 || viewportHeight <= 0) return false;
        float radius = Math.max(0, blurDp * density);
        boolean dark = Palette.isDark(base);
        int r = (sourceColor >>> 16) & 255, g = (sourceColor >>> 8) & 255, b = sourceColor & 255;
        boolean chromatic = Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) > 65;
        int alpha;
        int tintColor;
        if (chromatic) {
            tintColor = sourceColor & 0x00ffffff;
            alpha = dark ? 205 : 220;
        } else {
            tintColor = dark ? 0x001c2030 : 0x00ffffff;
            float f = Palette.clamp(opacity, 0, 100) / 100f;
            alpha = Math.round((dark ? .32f : .62f) * f * 255);
            if (selected) {
                alpha = dark ? 240 : 248;
                tintColor = dark ? 0x004b3a70 : 0x00dccaff;
            }
        }

        float sampleX = sampleOffsetX(rect.left, rect.width(), nodeX, viewportWidth, sidebarDrawer);
        float sampleY = sampleOffsetY(rect.top, rect.height(), nodeY, viewportHeight);
        shape.set(rect);
        shape.offset(sampleX, sampleY);
        boolean rounded = outline != null || rx > 0 || ry > 0;
        if (outline != null) {
            outline.offset(sampleX, sampleY, path);
        }

        int save = canvas.save();
        try {
            canvas.translate(-sampleX, -sampleY);
            boolean modeTrack = GlassPolicy.modeTrack(liquidRole, shape.width(), shape.height(), density);
            boolean composer = GlassPolicy.composerLens(liquidRole, shape.width(), shape.height(), density);
            boolean pill = GlassPolicy.pillLens(liquidRole, shape.width(), shape.height(), density);
            boolean control = liquidRole == GlassPolicy.BUTTON || liquidRole == GlassPolicy.SWITCH
                    || liquidRole == GlassPolicy.VOICE;
            boolean menu = GlassPolicy.isMenu(liquidRole);
            boolean settingsCard = liquidRole == GlassPolicy.SETTINGS_CARD;
            boolean userBubble = liquidRole == GlassPolicy.USER_BUBBLE;
            boolean codeBlock = liquidRole == GlassPolicy.CODE_BLOCK;
            boolean tabBar = liquidRole == GlassPolicy.TAB_BAR;
            boolean selector = selected && liquidRole == GlassPolicy.SELECTED_TAB;
            boolean sidebarPanel = menu && sidebarDrawer;
            boolean tallDrawerSheet = menu && !sidebarPanel
                    && viewportHeight > 0f && shape.height() >= viewportHeight * 0.72f
                    && shape.width() >= 180f * density;
            boolean fullWidthSheet = menu && !sidebarPanel
                    && (tallDrawerSheet || (shape.width() >= viewportWidth * 0.88f && shape.height() >= 220f * density));

            if (composer || pill || menu || settingsCard || userBubble || codeBlock || tabBar || selector || modeTrack || control) {
                float shortSide = Math.min(shape.width(), shape.height());
                LiquidGlassRenderer.OpticsParams p = opticsParams;
                resolveCornerRadii(p, customRadii, rounded, outline != null, rx, ry, shortSide, density,
                        sidebarPanel, selector, modeTrack, pill, control, composer, userBubble, codeBlock);

                float refScale = optics.refractionScale();
                float dispScale = optics.dispersionScale();
                float rimScale = optics.highlightScale();
                float panelScale = optics.panelOpacityScale();

                p.density = density;
                p.dark = dark;
                p.powerSave = powerSave;
                p.pressure = pressure;
                p.tilt = tilt;
                p.tiltY = tiltY;
                p.focus = focus;
                p.focusY = focusY;

                if (composer) {
                    float gain = optics.edgeGain();
                    float centerOpacity = optics.centerOpacity(dark);
                    float tintMix = optics.tintScale(dark);
                    p.bevel = Math.max(density * 2f, Math.min(density * (10f + 16f * gain), shortSide * 0.46f));
                    p.refractAmount = density * 28f * gain;
                    p.dispersion = 0.39f * dispScale;
                    p.blurPx = centerOpacity > 0.02f ? Math.min(radius * 0.45f, density * 10f * centerOpacity) : 0f;
                    p.materialOpacity = centerOpacity;
                    if (centerOpacity <= 0.001f) {
                        p.tint = dark ? 0x07ffffff : 0x05000000;
                    } else {
                        int composerTintAlpha = Palette.clamp(Math.round(alpha * tintMix + centerOpacity * 120f), 0, 210);
                        p.tint = (composerTintAlpha << 24) | (dark ? 0x001a1d28 : 0x00ffffff);
                    }
                    p.rimStrength = 1.02f * rimScale;
                    p.innerShadow = dark ? 1.15f : 0.92f;
                } else if (pill) {
                    p.bevel = Math.min(shortSide * 0.45f, density * (8f + 7f * refScale));
                    p.refractAmount = density * 16.5f * refScale;
                    p.dispersion = 0.40f * dispScale;
                    p.blurPx = 0f;
                    p.materialOpacity = 0f;
                    p.tint = chromatic ? ((0x78 << 24) | tintColor) : (dark ? 0x0affffff : 0x05000000);
                    p.rimStrength = 1.08f * rimScale;
                    p.innerShadow = dark ? 1.08f : 0.92f;
                } else if (selector) {
                    // Unified 4D Liquid Glass for both resting active tab and dragging droplet:
                    // At rest (pressure=0), keep a luminous raised crystal sheen so the active tab is unmistakably
                    // legible in both light & dark modes without looking like a flat white slab; as the finger
                    // presses & drags (pressure->1), smoothly liquefy into an ultra-clear refractive water droplet.
                    float dragClear = Math.max(0f, Math.min(1f, pressure));
                    float restOp = dark ? 0.28f : 0.26f;
                    int restTintA = dark ? 0x2c : 0x38;
                    int dragTintA = dark ? 0x0e : 0x08;
                    int mixTintA = Math.round(restTintA + (dragTintA - restTintA) * dragClear);
                    p.bevel = Math.min(shortSide * 0.45f, density * (9f + 7f * refScale));
                    p.refractAmount = density * (17.5f + 2.5f * dragClear) * refScale;
                    p.dispersion = (0.40f + 0.06f * dragClear) * dispScale;
                    p.blurPx = 0f;
                    p.materialOpacity = restOp * (1f - dragClear * 0.92f);
                    p.tint = (mixTintA << 24) | 0x00ffffff;
                    p.rimStrength = (1.18f + 0.06f * dragClear) * rimScale;
                    p.innerShadow = dark ? 1.08f : 1.12f;
                } else if (modeTrack) {
                    p.bevel = Math.min(shortSide * 0.35f, density * 11f);
                    p.refractAmount = density * 10f * refScale;
                    p.dispersion = 0.22f * dispScale;
                    p.blurPx = density * 3f;
                    p.materialOpacity = dark ? 0.15f : 0.18f;
                    p.tint = dark ? 0x20161924 : 0x2af8f9fd;
                    p.rimStrength = 0.76f * rimScale;
                    p.innerShadow = 0.62f;
                } else if (tabBar) {
                    // Floating 4-tab bottom dock: Apple soft Liquid Glass with micro-lens blur + light sheen so
                    // scrolling text softly melts underneath without clashing with the 4 navigation icons.
                    float baseOp = Math.min(0.46f, (dark ? 0.20f : 0.16f) * Math.max(0.90f, panelScale));
                    int tintA = Palette.clamp(Math.round((dark ? 48 : 44) * Math.max(0.90f, panelScale)), 20, 148);
                    p.bevel = Math.min(shortSide * 0.42f, density * (9f + 6.5f * refScale));
                    p.refractAmount = density * 17.5f * refScale;
                    p.dispersion = 0.40f * dispScale;
                    p.blurPx = density * (powerSave ? 3.2f : 4.2f);
                    p.materialOpacity = baseOp;
                    p.tint = (tintA << 24) | (dark ? 0x00161a26 : 0x00fafcff);
                    p.rimStrength = 1.12f * rimScale;
                    p.innerShadow = dark ? 1.05f : 0.90f;
                } else if (userBubble) {
                    // User message bubbles over pure Flow/Wallpaper: preserve chromatic Dots blue bubbles,
                    // give neutral bubbles a crisp luminous veil for 120Hz smooth scrolling & text contrast.
                    p.bevel = Math.min(shortSide * 0.40f, density * (8.5f + 5.5f * refScale));
                    p.refractAmount = density * 14.5f * refScale;
                    p.dispersion = 0.30f * dispScale;
                    p.blurPx = 0f;
                    if (chromatic) {
                        p.materialOpacity = chromaticBubbleMaterialOpacity(dark, panelScale);
                        int chromaAlpha = chromaticBubbleTintAlpha(dark, panelScale);
                        p.tint = (chromaAlpha << 24) | tintColor;
                    } else {
                        float baseOp = Math.min(0.68f, (dark ? 0.42f : 0.48f) * Math.max(0.88f, panelScale));
                        int tintA = Palette.clamp(Math.round((dark ? 108 : 128) * Math.max(0.88f, panelScale)), 72, 184);
                        p.materialOpacity = baseOp;
                        p.tint = (tintA << 24) | (dark ? 0x001c202c : 0x00ffffff);
                    }
                    p.rimStrength = 1.02f * rimScale;
                    p.innerShadow = 0.76f;
                } else if (codeBlock) {
                    // Markdown code blocks over pure Flow/Wallpaper: legible frosted-sheen glass without blur cost.
                    float baseOp = Math.min(0.76f, (dark ? 0.56f : 0.54f) * Math.max(0.90f, panelScale));
                    int tintA = Palette.clamp(Math.round((dark ? 142 : 144) * Math.max(0.90f, panelScale)), 96, 198);
                    p.bevel = Math.min(shortSide * 0.32f, density * (8f + 5f * refScale));
                    p.refractAmount = density * 12f * refScale;
                    p.dispersion = 0.24f * dispScale;
                    p.blurPx = 0f;
                    p.materialOpacity = baseOp;
                    p.tint = (tintA << 24) | (dark ? 0x00161924 : 0x00fafcff);
                    p.rimStrength = 0.94f * rimScale;
                    p.innerShadow = 0.70f;
                } else if (settingsCard) {
                    // Settings grouped rows: flush per-corner radii over pure FlowRenderer with bright soft optical sheen.
                    float baseOp = Math.min(0.68f, (dark ? 0.36f : 0.44f) * Math.max(0.85f, panelScale));
                    int tintA = Palette.clamp(Math.round((dark ? 96 : 122) * Math.max(0.85f, panelScale)), 64, 178);
                    p.bevel = Math.min(shortSide * 0.34f, density * (8f + 5f * refScale));
                    p.refractAmount = density * 14f * refScale;
                    p.dispersion = 0.28f * dispScale;
                    p.blurPx = 0f;
                    p.materialOpacity = baseOp;
                    p.tint = (tintA << 24) | (dark ? 0x001a1e2a : 0x00ffffff);
                    p.rimStrength = 0.96f * rimScale;
                    p.innerShadow = 0.72f;
                } else if (menu) {
                    if (shortSide <= 96f * density) {
                        // Compact buttons inside BottomSheets/Dialogs/Sidebar (e.g. Reset/Done):
                        // luminous pure-Flow glass so button labels never clash with underlying chat or composer.
                        p.bevel = Math.min(shortSide * 0.42f, density * (8f + 6f * refScale));
                        p.refractAmount = density * 15f * refScale;
                        p.dispersion = 0.36f * dispScale;
                        p.blurPx = 0f;
                        p.materialOpacity = chromatic ? 0.72f : Math.min(0.72f, (dark ? 0.42f : 0.54f) * Math.max(0.88f, panelScale));
                        int tintA = Palette.clamp(Math.round((dark ? 112 : 146) * Math.max(0.88f, panelScale)), 84, 195);
                        p.tint = chromatic ? ((0xb4 << 24) | tintColor) : ((tintA << 24) | (dark ? 0x001f2432 : 0x00ffffff));
                        p.rimStrength = 1.04f * rimScale;
                        p.innerShadow = 0.80f;
                    } else if (sidebarPanel) {
                        // Actual Sidebar drawer over pure smooth FlowRenderer/Wallpaper: keep 0dp blur to avoid
                        // 2.4M-px multi-pass Gaussian blur jank during slide-in, and raise materialOpacity >= 0.96
                        // so underlying chat conversation text never bleeds through or overlaps sidebar titles.
                        float baseOp = sidebarMaterialOpacity(dark, panelScale);
                        int tintA = sidebarTintAlpha(dark, panelScale);
                        p.bevel = Math.min(shortSide * 0.24f, density * (11f + 8f * refScale));
                        p.refractAmount = density * 18f * refScale;
                        p.dispersion = 0.36f * dispScale;
                        p.blurPx = 0f;
                        p.materialOpacity = baseOp;
                        p.tint = (tintA << 24) | (dark ? 0x00151821 : 0x00fafcff);
                        p.rimStrength = 1.06f * rimScale;
                        p.innerShadow = 0.85f;
                    } else if (fullWidthSheet) {
                        // Full-width BottomSheets & untagged tall drawer panels: stronger frosted veil + blur melts
                        // underlying conversation text cleanly in both light and dark modes.
                        float baseOp = tallDrawerSheet
                                ? sidebarMaterialOpacity(dark, panelScale)
                                : Math.min(0.90f, (dark ? 0.74f : 0.78f) * Math.max(0.88f, panelScale));
                        int tintA = tallDrawerSheet
                                ? Palette.clamp(Math.round((dark ? 196 : 208) * Math.max(0.88f, panelScale)), 176, 232)
                                : Palette.clamp(Math.round((dark ? 170 : 186) * Math.max(0.88f, panelScale)), 126, 226);
                        p.bevel = Math.min(shortSide * 0.24f, density * (11f + 8f * refScale));
                        p.refractAmount = density * 18f * refScale;
                        p.dispersion = 0.36f * dispScale;
                        p.blurPx = density * (tallDrawerSheet ? (powerSave ? 14f : 18f) : (powerSave ? 10f : 14f));
                        p.materialOpacity = baseOp;
                        p.tint = (tintA << 24) | (dark ? 0x00151821 : 0x00fafcff);
                        p.rimStrength = 1.06f * rimScale;
                        p.innerShadow = 0.85f;
                    } else {
                        // Floating + attachment menu, PopupMenuCard, long-press context menu, ModelPicker & PopupWindow:
                        // Apple Regular Liquid Glass with smooth frosted lens blur + soft veil so underlying chat text
                        // melts into glowing color without clashing against menu labels.
                        float scale = Math.max(0.92f, panelScale);
                        float baseOp = Math.min(0.64f, (dark ? 0.36f : 0.34f) * scale);
                        int tintA = Palette.clamp(Math.round((dark ? 112 : 124) * scale), 76, 178);
                        p.bevel = Math.min(shortSide * 0.34f, density * (10f + 8f * refScale));
                        p.refractAmount = density * 19.5f * refScale;
                        p.dispersion = 0.42f * dispScale;
                        p.blurPx = density * (powerSave ? 6.5f : 8.5f);
                        p.materialOpacity = baseOp;
                        p.tint = (tintA << 24) | (dark ? 0x00161924 : 0x00fafcff);
                        p.rimStrength = 1.12f * rimScale;
                        p.innerShadow = 0.96f;
                    }
                } else if (chromatic) {
                    p.bevel = Math.min(shortSide * 0.42f, density * 14f);
                    p.refractAmount = density * 16f * refScale;
                    p.dispersion = 0.34f * dispScale;
                    p.blurPx = 0f;
                    p.materialOpacity = 0.62f;
                    p.tint = (0x9e << 24) | tintColor;
                    p.rimStrength = 1.08f * rimScale;
                    p.innerShadow = 0.85f;
                } else {
                    p.bevel = Math.min(shortSide * 0.45f, density * (8.5f + 6.5f * refScale));
                    p.refractAmount = density * 17.5f * refScale;
                    p.dispersion = 0.42f * dispScale;
                    p.blurPx = 0f;
                    p.materialOpacity = 0f;
                    p.tint = dark ? 0x0affffff : 0x06ffffff;
                    p.rimStrength = 1.10f * rimScale;
                    p.innerShadow = 1.0f;
                }

                Path clipOutline = outline != null ? path : null;
                if (backdrop.drawLiquid(canvas, surfaceKey, shape, viewportWidth, viewportHeight, base,
                        strength, frameTime, speed, p, recorder, clipOutline, cacheEpoch, Float.NaN, cacheValidator)) {
                    return true;
                }
            }

            // Liquid lenses use shader radii. Only the fallback paths need a rounded clip.
            if (!modeTrack && !frosted) return false;
            if (rounded && outline == null) {
                path.rewind();
                path.addRoundRect(shape, rx, ry, Path.Direction.CW);
            }
            if (modeTrack) {
                int trackAlpha = 26 + Math.round(Palette.clamp(opacity, 0, 100) * .22f);
                tint.setColor((trackAlpha << 24) | (dark ? 0x00181b2b : 0x00ffffff));
                if (rounded) canvas.drawPath(path, tint);
                else canvas.drawRect(shape, tint);
                return true;
            }
            if (rounded) canvas.clipPath(path);
            else canvas.clipRect(shape);
            backdrop.drawGlass(canvas, shape, viewportWidth, viewportHeight, base, strength, frameTime, speed, radius);
            if (alpha > 0) {
                tint.setColor((alpha << 24) | tintColor);
                canvas.drawRect(shape, tint);
            }
        } finally {
            canvas.restoreToCount(save);
        }
        return true;
    }
}
