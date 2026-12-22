package app.chatgpt.flow;

import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.RenderNode;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Real-time GPU RenderNode + AGSL optical lens renderer for Apple-style Liquid Glass,
 * supporting per-corner radii, power-save fast dispersion, and uniform dirty-checking.
 */
final class LiquidGlassRenderer {
    interface BackdropRecorder {
        /** Records the live scene underneath [left, top, right, bottom] in backdrop coordinates. */
        boolean record(Canvas canvas, float left, float top, float right, float bottom);
    }

    interface CacheValidator {
        /**
         * Returns a non-zero epoch when the backdrop is unchanged and an existing GPU compositing layer
         * can be reused directly without re-recording or re-running AGSL/blur; returns 0 when a fresh
         * record is needed. After recording, returns the fresh non-zero epoch (or 0 if uncacheable).
         */
        long currentEpoch();
    }

    static final class OpticsParams {
        float radius;
        boolean hasCustomRadii;
        float rTL, rTR, rBR, rBL;
        float bevel;
        float refractAmount;
        float dispersion;
        float blurPx;
        float density;
        boolean dark;
        boolean powerSave;
        int tint;
        float pressure;
        float tilt;
        float tiltY;
        float focus;
        float focusY;
        float materialOpacity;
        float rimStrength;
        float innerShadow;

        void setUniformRadius(float r) {
            radius = r;
            hasCustomRadii = false;
            rTL = rTR = rBR = rBL = r;
        }

        void setRadii(float tl, float tr, float br, float bl) {
            hasCustomRadii = true;
            rTL = tl;
            rTR = tr;
            rBR = br;
            rBL = bl;
            radius = Math.max(Math.max(tl, tr), Math.max(br, bl));
        }
    }

    private static final String SOURCE = String.join("\n",
            "uniform shader content;",
            "uniform float4 bounds, sampleBounds, cornerRadii;",
            "uniform float bevel, refractAmount, dispersion, density, dark, fastMode;",
            "uniform float pressure, tilt, tiltY, focus, focusY, materialOpacity, liveBackdrop, rimStrength, innerShadow;",
            "layout(color) uniform half4 tint;",
            BackdropLens.SOURCE,
            "half4 main(float2 coord) {",
            "    float2 local = coord - bounds.xy;",
            "    float2 halfSize = bounds.zw;",
            "    float rCorner = radiusAt(local, cornerRadii);",
            "    float sd = sdRoundedRect(local, halfSize, rCorner);",
            "    float cov = clamp(0.5 - sd / 1.15, 0.0, 1.0);",
            "    if (cov <= 0.002) {",
            "        return half4(0.0);",
            "    }",
            "    float depth = max(0.0, -sd);",
            "    float posPress = max(0.0, pressure);",
            "    if (liveBackdrop < 0.5 && depth >= bevel && materialOpacity <= 0.001 && abs(pressure) <= 0.005) {",
            "        return half4(0.0);",
            "    }",
            "    float dDp = depth / max(density, 0.5);",
            "    if (depth >= bevel && dDp >= 20.0 && abs(pressure) <= 0.005) {",
            "        half4 sampled = content.eval(clamp(coord, sampleBounds.xy, sampleBounds.zw));",
            "        half3 fallbackRgb = dark > 0.5 ? half3(0.11, 0.12, 0.15) : half3(0.96, 0.97, 0.99);",
            "        half3 color = sampled.a < half(0.99) ? mix(fallbackRgb, sampled.rgb / max(sampled.a, half(0.001)), sampled.a) : sampled.rgb;",
            "        color = mix(color, tint.rgb, tint.a);",
            "        half outA = liveBackdrop > 0.5 ? half(cov) : half(cov * materialOpacity);",
            "        return half4(color * outA, outA);",
            "    }",
            "    float depthEffect = 0.22 + 0.14 * clamp(pressure, -0.2, 1.0);",
            "    float2 normal = refractionNormal(local, halfSize, rCorner, density * 2.0, depthEffect);",
            "    float wall = depth < bevel ? circleMap(clamp(1.0 - depth / max(bevel, 1.0), 0.0, 1.0)) : 0.0;",
            "    float bend = wall * refractAmount * max(0.55, 1.0 + 0.44 * pressure);",
            "    float2 offset = -normal * bend;",
            "    offset += float2(tilt, tiltY) * (bend * (0.28 + 0.32 * posPress));",
            "    float2 normPos = local / max(halfSize, float2(1.0));",
            "    if (abs(pressure) > 0.005) {",
            "        float2 focusPt = float2(focus * halfSize.x, focusY * halfSize.y);",
            "        float2 toTouch = local - focusPt;",
            "        float sigma = max(halfSize.x, halfSize.y);",
            "        float mag = pressure * 0.13 * exp(-dot(toTouch, toTouch) / max(1.0, sigma * sigma * 0.42));",
            "        offset -= toTouch * mag;",
            "    }",
            "    float cornerTwist = normPos.x * normPos.y + 0.35 * (tilt * normPos.y - tiltY * normPos.x);",
            "    float dispScale = dispersion * (0.42 + 0.58 * min(1.0, abs(cornerTwist))) * (1.0 + 0.30 * posPress);",
            "    float2 tangent = float2(-normal.y, normal.x);",
            "    float2 dispVec = offset * dispScale + tangent * (bend * dispersion * 0.28 * cornerTwist);",
            "    half4 sampled = sampleDispersed(coord + offset, dispVec, sampleBounds.xy, sampleBounds.zw, fastMode);",
            "    half3 fallbackRgb = dark > 0.5 ? half3(0.11, 0.12, 0.15) : half3(0.96, 0.97, 0.99);",
            "    half3 color = sampled.a < half(0.99) ? mix(fallbackRgb, sampled.rgb / max(sampled.a, half(0.001)), sampled.a) : sampled.rgb;",
            "    if (fastMode < 0.5 && wall > 0.001) {",
            "        float3 rgbF = float3(color);",
            "        float lum = dot(rgbF, float3(0.2126, 0.7152, 0.0722));",
            "        float sat = max(rgbF.r, max(rgbF.g, rgbF.b)) - min(rgbF.r, min(rgbF.g, rgbF.b));",
            "        float boost = wall * 0.18 * (1.0 - sat) * (1.0 - smoothstep(0.82, 1.0, lum));",
            "        color = clamp(mix(half3(half(lum)), color, half(1.0 + boost)), half3(0.0), half3(1.0));",
            "    }",
            "    color = mix(color, tint.rgb, tint.a);",
            "    if (innerShadow > 0.001) {",
            "        float topMeniscus = exp(-dDp / 4.4) * (0.24 + 0.76 * max(-normal.y, 0.0)) * innerShadow;",
            "        half3 shadowTint = dark > 0.5 ? half3(0.55, 0.58, 0.66) : half3(0.83, 0.86, 0.92);",
            "        color = mix(color, color * shadowTint, half(clamp(topMeniscus, 0.0, 0.22)));",
            "    }",
            "    float tiltMag = min(1.0, length(float2(tilt, tiltY)));",
            "    float sweepAngle = -2.21 + tilt * 2.65 + tiltY * 1.55;",
            "    float2 lightDir = float2(cos(sweepAngle), sin(sweepAngle));",
            "    float facing = dot(normal, lightDir);",
            "    float lobeFront = pow(max(facing, 0.0), 2.2);",
            "    float lobeBack = pow(max(-facing, 0.0), 3.1) * 0.72;",
            "    float rimLine = 1.0 - smoothstep(0.12, 1.45, dDp);",
            "    float rimGlow = exp(-dDp / 3.2) * (0.14 + 0.12 * tiltMag);",
            "    float caustic = max(normal.y, 0.0) * exp(-dDp / 3.8) * 0.075;",
            "    float distToFocus = length(normPos - float2(focus, focusY));",
            "    float hotspot = (1.0 - smoothstep(0.05, 0.65, distToFocus)) * posPress * exp(-dDp / 5.2) * 0.22;",
            "    float spec = rimStrength * (rimLine * (0.22 + (0.70 + 0.35 * tiltMag) * lobeFront + 0.52 * lobeBack)",
            "               + rimGlow * (lobeFront + 0.45 * lobeBack) + caustic) + hotspot;",
            "    if (tiltMag > 0.04 && dark < 0.5) {",
            "        float sweepContrast = rimLine * pow(max(-facing, 0.0), 1.8) * tiltMag * 0.30 * rimStrength;",
            "        float sweepGlint = rimGlow * lobeFront * tiltMag * 0.22 * rimStrength;",
            "        color = mix(color, color * half3(0.70, 0.77, 0.94), half(clamp(sweepContrast, 0.0, 0.32)));",
            "        color = mix(color, half3(0.86, 0.94, 1.0), half(clamp(sweepGlint, 0.0, 0.26)));",
            "    }",
            "    color = clamp(color + half3(half(clamp(spec, 0.0, 0.92))), half3(0.0), half3(1.0));",
            "    if (liveBackdrop > 0.5) {",
            "        half a = half(cov);",
            "        return half4(color * a, a);",
            "    }",
            "    float edgeAlpha = clamp(wall * 0.94 + rimLine * 0.72, 0.0, 1.0);",
            "    half outAlpha = half(cov * mix(materialOpacity, 1.0, edgeAlpha));",
            "    return half4(color * outAlpha, outAlpha);",
            "}");

    private static final ThreadLocal<RuntimeShader> SHARED_SHADER = new ThreadLocal<>();

    private static RuntimeShader sharedShader() {
        RuntimeShader s = SHARED_SHADER.get();
        if (s == null) {
            s = new RuntimeShader(SOURCE);
            SHARED_SHADER.set(s);
        }
        return s;
    }

    private static final class LensSurface {
        final RenderNode contentNode = new RenderNode("FlowLiquidLens");
        final RenderNode layerNode = new RenderNode("FlowLiquidLayer");

        boolean initialized;
        float bx, by, bw, bh;
        float sl, st, sr, sb;
        float cTL, cTR, cBR, cBL;
        float bevel, refract, dispersion, blurPx, density;
        boolean dark, liveBackdrop, powerSave;
        int tint;
        float pressure, tilt, tiltY, focus, focusY, opacity, rim, inner;
        int lastPadL, lastPadT, lastPadW, lastPadH;
        float lastRectLeft, lastRectTop;
        long lastCacheEpoch;
        boolean compositingLayer;

        LensSurface() {
            contentNode.setClipToBounds(true);
            layerNode.setClipToBounds(true);
        }

        void setCompositingCached(boolean enable) {
            if (compositingLayer != enable) {
                compositingLayer = enable;
                layerNode.setUseCompositingLayer(enable, null);
            }
        }

        boolean needsEffectUpdate(float nbx, float nby, float nbw, float nbh,
                                  float nsl, float nst, float nsr, float nsb,
                                  float tl, float tr, float br, float bl,
                                  OpticsParams p, boolean nLive) {
            return !initialized
                    || diff(bx, nbx) || diff(by, nby) || diff(bw, nbw) || diff(bh, nbh)
                    || diff(sl, nsl) || diff(st, nst) || diff(sr, nsr) || diff(sb, nsb)
                    || diff(cTL, tl) || diff(cTR, tr) || diff(cBR, br) || diff(cBL, bl)
                    || diff(bevel, p.bevel)
                    || diff(refract, p.refractAmount) || diff(dispersion, p.dispersion)
                    || diff(blurPx, p.blurPx) || diff(density, p.density)
                    || dark != p.dark || liveBackdrop != nLive || powerSave != p.powerSave
                    || tint != p.tint
                    || diff(pressure, p.pressure) || diff(tilt, p.tilt) || diff(tiltY, p.tiltY)
                    || diff(focus, p.focus) || diff(focusY, p.focusY)
                    || diff(opacity, p.materialOpacity) || diff(rim, p.rimStrength)
                    || diff(inner, p.innerShadow);
        }

        void applyEffect(float nbx, float nby, float nbw, float nbh,
                         float nsl, float nst, float nsr, float nsb,
                         float tl, float tr, float br, float bl,
                         OpticsParams p, boolean nLive) {
            bx = nbx; by = nby; bw = nbw; bh = nbh;
            sl = nsl; st = nst; sr = nsr; sb = nsb;
            cTL = tl; cTR = tr; cBR = br; cBL = bl;
            bevel = p.bevel; refract = p.refractAmount;
            dispersion = p.dispersion; blurPx = p.blurPx; density = p.density;
            dark = p.dark; liveBackdrop = nLive; powerSave = p.powerSave; tint = p.tint;
            pressure = p.pressure; tilt = p.tilt; tiltY = p.tiltY;
            focus = p.focus; focusY = p.focusY;
            opacity = p.materialOpacity; rim = p.rimStrength; inner = p.innerShadow;
            initialized = true;

            RuntimeShader shader = sharedShader();
            shader.setFloatUniform("bounds", nbx, nby, nbw, nbh);
            shader.setFloatUniform("sampleBounds", nsl, nst, nsr, nsb);
            shader.setFloatUniform("cornerRadii", tl, tr, br, bl);
            shader.setFloatUniform("bevel", Math.max(1f, p.bevel));
            shader.setFloatUniform("refractAmount", Math.max(0f, p.refractAmount));
            shader.setFloatUniform("dispersion", Math.max(0f, p.dispersion));
            shader.setFloatUniform("density", Math.max(0.5f, p.density));
            shader.setFloatUniform("dark", p.dark ? 1f : 0f);
            shader.setFloatUniform("fastMode", p.powerSave ? 1f : 0f);
            shader.setFloatUniform("pressure", p.pressure);
            shader.setFloatUniform("tilt", p.tilt);
            shader.setFloatUniform("tiltY", p.tiltY);
            shader.setFloatUniform("focus", p.focus);
            shader.setFloatUniform("focusY", p.focusY);
            shader.setFloatUniform("materialOpacity", p.materialOpacity);
            shader.setFloatUniform("liveBackdrop", nLive ? 1f : 0f);
            shader.setFloatUniform("rimStrength", p.rimStrength);
            shader.setFloatUniform("innerShadow", p.innerShadow);
            shader.setColorUniform("tint", p.tint);

            RenderEffect lensEffect = RenderEffect.createRuntimeShaderEffect(shader, "content");
            if (p.blurPx > 0.5f) {
                RenderEffect blurEffect = RenderEffect.createBlurEffect(
                        p.blurPx, p.blurPx, Shader.TileMode.CLAMP);
                lensEffect = RenderEffect.createChainEffect(lensEffect, blurEffect);
            }
            contentNode.setRenderEffect(lensEffect);
        }

        private static boolean diff(float a, float b) {
            return Math.abs(a - b) > 0.002f;
        }

        void release() {
            initialized = false;
            lastCacheEpoch = 0L;
            setCompositingCached(false);
            contentNode.discardDisplayList();
            layerNode.discardDisplayList();
        }
    }

    private final Map<Object, LensSurface> surfaces = new WeakHashMap<>();
    private final LensSurface defaultSurface = new LensSurface();

    LiquidGlassRenderer() {
        // Compile the shared AGSL RuntimeShader once up front so tab switches & new controls cost 0ms.
        sharedShader();
    }

    boolean draw(Canvas canvas, Object surfaceKey, RectF rect, float viewportWidth, float viewportHeight,
                 OpticsParams params, BackdropRecorder recorder, Path outline) {
        return draw(canvas, surfaceKey, rect, viewportWidth, viewportHeight, params, recorder, outline, 0L);
    }

    boolean draw(Canvas canvas, Object surfaceKey, RectF rect, float viewportWidth, float viewportHeight,
                 OpticsParams params, BackdropRecorder recorder, Path outline, long cacheEpoch) {
        return draw(canvas, surfaceKey, rect, viewportWidth, viewportHeight, params, recorder, outline, cacheEpoch, Float.NaN, null);
    }

    boolean draw(Canvas canvas, Object surfaceKey, RectF rect, float viewportWidth, float viewportHeight,
                 OpticsParams params, BackdropRecorder recorder, Path outline, long cacheEpoch, float stripMinLeft) {
        return draw(canvas, surfaceKey, rect, viewportWidth, viewportHeight, params, recorder, outline, cacheEpoch, stripMinLeft, null);
    }

    boolean draw(Canvas canvas, Object surfaceKey, RectF rect, float viewportWidth, float viewportHeight,
                 OpticsParams params, BackdropRecorder recorder, Path outline, long cacheEpoch,
                 float stripMinLeft, CacheValidator cacheValidator) {
        if (!canvas.isHardwareAccelerated() || rect.isEmpty() || recorder == null) return false;
        if (viewportWidth > 0f && viewportHeight > 0f
                && (rect.right <= 1f || rect.left >= viewportWidth - 1f
                        || rect.bottom <= 1f || rect.top >= viewportHeight - 1f)) {
            return true;
        }
        float halfWidth = rect.width() * 0.5f;
        float halfHeight = rect.height() * 0.5f;
        if (halfWidth < 1f || halfHeight < 1f) return false;

        float maxCorner = Math.min(halfWidth, halfHeight);
        float tl, tr, br, bl;
        if (params.hasCustomRadii) {
            tl = Math.min(Math.max(0f, params.rTL), maxCorner);
            tr = Math.min(Math.max(0f, params.rTR), maxCorner);
            br = Math.min(Math.max(0f, params.rBR), maxCorner);
            bl = Math.min(Math.max(0f, params.rBL), maxCorner);
        } else {
            float c = Math.min(Math.max(0f, params.radius), maxCorner);
            tl = tr = br = bl = c;
        }

        float margin;
        if (params.powerSave) {
            margin = (float) Math.ceil(Math.max(
                    Math.min(Math.max(params.bevel, params.refractAmount) * 0.9f, 18f * params.density) + params.blurPx * 1.4f,
                    12f * params.density));
        } else {
            margin = (float) Math.ceil(Math.max(
                    Math.max(params.bevel, params.refractAmount) * 1.25f + params.blurPx * 2f,
                    22f * params.density));
        }
        float effectiveLeft = !Float.isNaN(stripMinLeft) && stripMinLeft > rect.left ? stripMinLeft : rect.left;
        int padL = (int) Math.floor(effectiveLeft - margin);
        int padT = (int) Math.floor(rect.top - margin);
        int padR = (int) Math.ceil(rect.right + margin);
        int padB = (int) Math.ceil(rect.bottom + margin);
        int padW = padR - padL;
        int padH = padB - padT;
        if (padW <= 2 || padH <= 2 || padW > 4096 || padH > 4096) return false;

        float safeMinX = Math.max(1f, -padL + 1f);
        float safeMinY = Math.max(1f, -padT + 1f);
        float safeMaxX = Math.min(padW - 1f, viewportWidth - padL - 1f);
        float safeMaxY = Math.min(padH - 1f, viewportHeight - padT - 1f);
        if (safeMaxX <= safeMinX) {
            safeMinX = 1f;
            safeMaxX = padW - 1f;
        }
        if (safeMaxY <= safeMinY) {
            safeMinY = 1f;
            safeMaxY = padH - 1f;
        }

        float nbx = rect.centerX() - padL;
        float nby = rect.centerY() - padT;
        LensSurface surface = obtainSurface(surfaceKey);
        long preEpoch = cacheValidator != null ? cacheValidator.currentEpoch() : cacheEpoch;

        // Fast GPU DisplayList + compositing-layer reuse:
        // - For pure-Flow surfaces (cacheValidator == null), allow smooth sub-pixel translation reuse during scroll.
        // - For stationary live-scene surfaces (TAB_BAR, TopBar BUTTON/PILL with cacheValidator != null),
        //   reuse the cached blurred/refracted GPU layer whenever SceneBackdrop hasn't re-recorded (<0.5px move).
        if (preEpoch != 0L && surface != defaultSurface && surface.initialized
                && surface.lastCacheEpoch == preEpoch
                && Math.abs(surface.lastPadW - padW) <= 1 && Math.abs(surface.lastPadH - padH) <= 1
                && surface.contentNode.hasDisplayList() && surface.layerNode.hasDisplayList()) {
            float fdx = rect.left - surface.lastRectLeft;
            float fdy = rect.top - surface.lastRectTop;
            float maxShift;
            if (cacheValidator != null) {
                maxShift = 0.5f;
            } else {
                int stagger = (System.identityHashCode(surfaceKey) & 31);
                maxShift = params.powerSave ? (72f + stagger) : (24f + (stagger * 0.5f));
            }
            if (Math.abs(fdx) <= maxShift && Math.abs(fdy) <= maxShift
                    && !surface.needsEffectUpdate(surface.bx, surface.by, halfWidth, halfHeight,
                            surface.sl, surface.st, surface.sr, surface.sb,
                            tl, tr, br, bl, params, surface.liveBackdrop)) {
                drawLayerNode(canvas, surface.layerNode, outline, fdx, fdy);
                return true;
            }
        }

        surface.contentNode.setPosition(0, 0, padW, padH);
        boolean liveBackdrop;
        Canvas rec = surface.contentNode.beginRecording(padW, padH);
        try {
            rec.clipRect(0, 0, padW, padH);
            rec.drawColor(params.dark ? 0xff1c1e26 : 0xfff5f7fb);
            rec.translate(-padL, -padT);
            liveBackdrop = recorder.record(rec, padL, padT, padR, padB);
        } finally {
            surface.contentNode.endRecording();
        }

        if (surface == defaultSurface || surface.needsEffectUpdate(
                nbx, nby, halfWidth, halfHeight, safeMinX, safeMinY, safeMaxX, safeMaxY,
                tl, tr, br, bl, params, liveBackdrop)) {
            surface.applyEffect(nbx, nby, halfWidth, halfHeight,
                    safeMinX, safeMinY, safeMaxX, safeMaxY, tl, tr, br, bl, params, liveBackdrop);
        }

        long postEpoch = cacheValidator != null ? cacheValidator.currentEpoch() : cacheEpoch;
        boolean allowLayerCache = postEpoch != 0L && surface != defaultSurface
                && (long) padW * (long) padH <= 900_000L;
        surface.setCompositingCached(allowLayerCache);
        surface.layerNode.setPosition(padL, padT, padR, padB);
        Canvas layerCanvas = surface.layerNode.beginRecording(padW, padH);
        try {
            layerCanvas.drawRenderNode(surface.contentNode);
        } finally {
            surface.layerNode.endRecording();
        }
        surface.lastPadL = padL;
        surface.lastPadT = padT;
        surface.lastPadW = padW;
        surface.lastPadH = padH;
        surface.lastRectLeft = rect.left;
        surface.lastRectTop = rect.top;
        surface.lastCacheEpoch = postEpoch;

        drawLayerNode(canvas, surface.layerNode, outline, 0f, 0f);
        return true;
    }

    private static void drawLayerNode(Canvas canvas, RenderNode layerNode, Path outline, float dx, float dy) {
        if (outline != null || dx != 0f || dy != 0f) {
            int save = canvas.save();
            try {
                if (outline != null) canvas.clipPath(outline);
                if (dx != 0f || dy != 0f) canvas.translate(dx, dy);
                canvas.drawRenderNode(layerNode);
            } finally {
                canvas.restoreToCount(save);
            }
        } else {
            canvas.drawRenderNode(layerNode);
        }
    }

    private LensSurface obtainSurface(Object key) {
        if (key == null) return defaultSurface;
        LensSurface surface = surfaces.get(key);
        if (surface == null) {
            surface = new LensSurface();
            surfaces.put(key, surface);
        }
        return surface;
    }

    void reset() {
        for (LensSurface surface : surfaces.values()) {
            if (surface != null) surface.release();
        }
        defaultSurface.release();
    }
}
