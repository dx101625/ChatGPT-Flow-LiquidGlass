package app.chatgpt.flow;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.Log;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Map;

/**
 * Pure-reflection runtime discovery for unseen obfuscated ChatGPT builds.
 * Anchors exclusively on unobfuscated AndroidX Compose & Sentry public classes
 * (AndroidComposeView, LayoutNode, NodeCoordinator, SentryTagModifierNodeElement)
 * and uses an isolated probe Canvas to identify AndroidCanvas draw methods deterministically.
 */
final class ComposeAutoDiscovery {
    private static final String TAG = "ChatGPTFlow";

    private ComposeAutoDiscovery() {}

    static Map<String, String> discover(ClassLoader loader) {
        try {
            Map<String, String> map = new HashMap<>();

            Class<?> acv = Class.forName("androidx.compose.ui.platform.AndroidComposeView", false, loader);
            Class<?> layoutNode;
            try {
                layoutNode = Class.forName("androidx.compose.ui.node.LayoutNode", false, loader);
            } catch (ClassNotFoundException obfuscated) {
                layoutNode = acv.getDeclaredMethod("getRoot").getReturnType();
            }
            map.put("androidx.compose.ui.node.LayoutNode", layoutNode.getName());
            Class<?> ownerClass = Class.forName("androidx.compose.ui.node.Owner", false, loader);
            Class<?> function2 = Class.forName("kotlin.jvm.functions.Function2", false, loader);

            // 1. AndroidComposeView#getSharedDrawScope() -> LayoutNodeDrawScope (pib0)
            Method sharedDrawScope = acv.getDeclaredMethod("getSharedDrawScope");
            Class<?> drawScope = sharedDrawScope.getReturnType();
            map.put("pib0", drawScope.getName());

            // 2. LayoutNodeDrawScope#draw(Canvas, long, NodeCoordinator, DrawModifierNode, GraphicsLayer)
            Method bridgeDraw = null;
            for (Method m : drawScope.getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (m.getReturnType() == void.class && p.length == 5
                        && p[0].isInterface() && p[1] == long.class && !p[2].isPrimitive()
                        && p[3].isInterface() && !p[4].isPrimitive()) {
                    bridgeDraw = m;
                    break;
                }
            }
            if (bridgeDraw == null) return null;
            Class<?>[] bp = bridgeDraw.getParameterTypes();
            Class<?> canvasIface = bp[0];
            Class<?> coordinator = bp[2];
            Class<?> drawModNode = bp[3];
            Class<?> graphicsLayer = bp[4];
            map.put("pib0#b", drawScope.getName() + "#" + bridgeDraw.getName());
            map.put("wjf", canvasIface.getName());
            map.put("qwj0", coordinator.getName());
            map.put("b600", drawModNode.getName());
            map.put("ec60", graphicsLayer.getName());

            // 3. LayoutNodeDrawScope fields -> CanvasDrawScope (akf) & DrawParams (yjf)
            Field scopeDrawField = null, scopeNodeField = null;
            for (Field f : drawScope.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                if (f.getType() == drawModNode) scopeNodeField = f;
                else if (!f.getType().isPrimitive() && !f.getType().isInterface()) scopeDrawField = f;
            }
            if (scopeDrawField == null || scopeNodeField == null) return null;
            Class<?> canvasDrawScope = scopeDrawField.getType();
            map.put("pib0.a", scopeDrawField.getName());
            map.put("pib0.b", scopeNodeField.getName());
            map.put("akf", canvasDrawScope.getName());

            Field drawParamsField = null;
            Class<?> drawParamsClass = null;
            Field paramsCanvasField = null, paramsSizeField = null;
            for (Field f : canvasDrawScope.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers()) || f.getType().isPrimitive()) continue;
                Class<?> cand = f.getType();
                Field cField = null, sField = null;
                for (Field df : cand.getDeclaredFields()) {
                    if (Modifier.isStatic(df.getModifiers())) continue;
                    if (df.getType() == canvasIface) cField = df;
                    else if (df.getType() == long.class) sField = df;
                }
                if (cField != null && sField != null) {
                    drawParamsField = f;
                    drawParamsClass = cand;
                    paramsCanvasField = cField;
                    paramsSizeField = sField;
                    break;
                }
            }
            if (drawParamsField == null) return null;
            map.put("akf.a", drawParamsField.getName());
            map.put("yjf", drawParamsClass.getName());
            map.put("yjf.c", paramsCanvasField.getName());
            map.put("yjf.d", paramsSizeField.getName());

            // 4. AndroidComposeView -> (1..3 hops via delegate / CanvasHolder) -> AndroidCanvas (ol2)
            Class<?> androidCanvas = findAndroidCanvas(acv, canvasIface);
            Field nativeCanvasField = androidCanvas == null ? null : findFieldOfType(androidCanvas, Canvas.class);
            if (androidCanvas == null || nativeCanvasField == null) return null;
            map.put("ol2", androidCanvas.getName());
            map.put("ol2.a", nativeCanvasField.getName());

            // 5. Probe AndroidCanvas draw methods deterministically via isolated Canvas subclass
            if (!probeCanvasMethods(androidCanvas, nativeCanvasField, canvasDrawScope, map)) return null;

            // 6. LayoutNode -> Modifier (g5i0), modifiers field (N1), owner field (o), parent method (F)
            Field ownerField = null;
            Field modifiersField = null;
            Class<?> modifierIface = null;
            Method thenMethod = null;
            Method foldMethod = null;
            for (Field f : layoutNode.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                if (ownerClass.isAssignableFrom(f.getType())) {
                    ownerField = f;
                } else if (f.getType().isInterface()) {
                    Class<?> iface = f.getType();
                    Method candThen = null, candFold = null;
                    for (Method m : iface.getMethods()) {
                        Class<?>[] p = m.getParameterTypes();
                        if (p.length == 1 && p[0] == iface && m.getReturnType() == iface) candThen = m;
                        if (p.length == 2 && p[0] == Object.class && p[1] == function2 && m.getReturnType() == Object.class) candFold = m;
                    }
                    if (candThen != null && candFold != null && modifiersField == null) {
                        // In Compose LayoutNode, active `modifier` is always declared before nullable `pendingModifier`.
                        modifiersField = f;
                        modifierIface = iface;
                        thenMethod = candThen;
                        foldMethod = candFold;
                    }
                }
            }
            Method parentMethod = null;
            for (Method m : layoutNode.getDeclaredMethods()) {
                if (!Modifier.isStatic(m.getModifiers()) && m.getParameterTypes().length == 0
                        && m.getReturnType() == layoutNode) {
                    parentMethod = m;
                    break;
                }
            }
            if (ownerField == null || modifiersField == null || parentMethod == null) return null;
            map.put("g5i0", modifierIface.getName());
            map.put("g5i0#C", modifierIface.getName() + "#" + thenMethod.getName());
            map.put("g5i0#a", modifierIface.getName() + "#" + foldMethod.getName());
            map.put("androidx.compose.ui.node.LayoutNode.o", ownerField.getName());
            map.put("androidx.compose.ui.node.LayoutNode.N1", modifiersField.getName());
            map.put("androidx.compose.ui.node.LayoutNode#F", layoutNode.getName() + "#" + parentMethod.getName());

            // 7. NodeCoordinator -> layoutNode field (u) & position field
            Field coordLayoutField = null;
            for (Field f : coordinator.getDeclaredFields()) {
                if (!Modifier.isStatic(f.getModifiers()) && f.getType() == layoutNode) {
                    coordLayoutField = f;
                    break;
                }
            }
            if (coordLayoutField == null) return null;
            map.put("qwj0.u", coordLayoutField.getName());

            // Locate localToRoot(long)->long if available, else fallback handles wrappedBy walk.
            for (Method m : coordinator.getDeclaredMethods()) {
                Class<?>[] p = m.getParameterTypes();
                if (!Modifier.isStatic(m.getModifiers()) && p.length == 1 && p[0] == long.class
                        && m.getReturnType() == long.class && (m.getName().equals("U") || m.getName().equals("S")
                        || m.getName().equals("T") || m.getName().equals("Q") || m.getName().equals("R")
                        || m.getName().equals("P") || m.getName().equals("V"))) {
                    map.put("qwj0#R", coordinator.getName() + "#" + m.getName());
                    break;
                }
            }

            // 8. SentryTagModifierNodeElement -> Modifier.Node (f5i0)
            try {
                Class<?> sentryElem = Class.forName("io.sentry.compose.SentryModifier$SentryTagModifierNodeElement", false, loader);
                Class<?> modNode = null;
                try {
                    Method create = sentryElem.getDeclaredMethod("create");
                    modNode = create.getReturnType().getSuperclass();
                } catch (NoSuchMethodException obfuscated) {
                    for (Method m : sentryElem.getDeclaredMethods()) {
                        if (Modifier.isStatic(m.getModifiers()) || m.getParameterTypes().length != 0) continue;
                        Class<?> ret = m.getReturnType();
                        if (ret.isPrimitive() || ret == Object.class || ret == String.class) continue;
                        Class<?> cand = looksLikeModifierNode(ret) ? ret : ret.getSuperclass();
                        if (looksLikeModifierNode(cand)) {
                            modNode = cand;
                            break;
                        }
                    }
                }
                if (modNode != null && modNode != Object.class) {
                    map.put("f5i0", modNode.getName());
                    for (Field f : modNode.getDeclaredFields()) {
                        if (Modifier.isStatic(f.getModifiers())) continue;
                        if (f.getType() == modNode && !map.containsKey("f5i0.a")) {
                            map.put("f5i0.a", f.getName());
                        }
                        if (f.getType() == boolean.class) {
                            // isAttached is the final boolean flag on Modifier.Node (typically 'n').
                            map.put("f5i0.n", f.getName());
                        }
                    }
                }
            } catch (ReflectiveOperationException ignored) {
            }

            Log.i(TAG, "Auto-discovered core Compose symbols for unseen ChatGPT build: ol2=" + androidCanvas.getName()
                    + ", pib0=" + drawScope.getName() + ", g5i0=" + modifierIface.getName());
            return map;
        } catch (Throwable error) {
            Log.w(TAG, "Runtime Compose auto-discovery failed cleanly", error);
            return null;
        }
    }

    private static boolean looksLikeModifierNode(Class<?> cls) {
        if (cls == null || cls == Object.class || cls.isInterface() || cls.isPrimitive()) return false;
        int selfFields = 0;
        int boolFields = 0;
        for (Field f : cls.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers())) continue;
            if (f.getType() == cls) selfFields++;
            else if (f.getType() == boolean.class) boolFields++;
        }
        return selfFields >= 2 && boolFields >= 4;
    }

    private static boolean probeCanvasMethods(Class<?> androidCanvas, Field nativeCanvasField,
                                              Class<?> canvasDrawScope, Map<String, String> map) throws Exception {
        Method circleMethod = null;
        Method pathMethod = null;
        Class<?> paintIface = null;
        Class<?> pathIface = null;

        for (Method m : androidCanvas.getDeclaredMethods()) {
            if (Modifier.isStatic(m.getModifiers()) || m.getReturnType() != void.class) continue;
            Class<?>[] p = m.getParameterTypes();
            if (p.length == 3 && p[0] == float.class && p[1] == long.class && !p[2].isPrimitive()) {
                circleMethod = m;
                paintIface = p[2];
                break;
            }
        }
        if (circleMethod == null || paintIface == null) return false;

        for (Method m : androidCanvas.getDeclaredMethods()) {
            if (Modifier.isStatic(m.getModifiers()) || m.getReturnType() != void.class) continue;
            Class<?>[] p = m.getParameterTypes();
            if (p.length == 2 && p[1] == paintIface && !p[0].isPrimitive()
                    && p[0] != long.class && !p[0].getName().startsWith("java.")) {
                // Distinguish drawPath(Path, Paint) from drawVertices/drawImage by checking for android.graphics.Path field.
                if (hasFieldOfType(p[0], Path.class) || p[0].isInterface()) {
                    if (hasFieldOfType(p[0], Path.class)) {
                        pathMethod = m;
                        pathIface = p[0];
                        break;
                    }
                }
            }
        }

        // Find concrete Paint wrapper class holding android.graphics.Paint
        Class<?> paintImpl = findConcretePaint(canvasDrawScope, paintIface);
        Field nativePaintField = paintImpl == null ? null : findFieldOfType(paintImpl, Paint.class);
        if (paintImpl == null || nativePaintField == null) return false;

        map.put("ol2#b", androidCanvas.getName() + "#" + circleMethod.getName());
        map.put("ew2", paintIface.getName());
        map.put("ew2_impl", paintImpl.getName());
        map.put("ew2.a", nativePaintField.getName());

        if (pathMethod != null && pathIface != null) {
            Field nativePathField = findFieldOfType(pathIface, Path.class);
            if (nativePathField != null) {
                map.put("ol2#o", androidCanvas.getName() + "#" + pathMethod.getName());
                map.put("sw2", pathIface.getName());
                map.put("sw2.a", nativePathField.getName());
            }
        }

        // Probe drawRoundRect (6 floats + Paint) and drawRect (4 floats + Paint) using a stub Canvas
        Constructor<?> canvasCtor = androidCanvas.getDeclaredConstructor();
        canvasCtor.setAccessible(true);
        Object wrapper = canvasCtor.newInstance();
        nativeCanvasField.setAccessible(true);

        Object dummyPaint = instantiateWithPaint(paintImpl, nativePaintField);
        if (dummyPaint == null) return false;

        ProbeCanvas probe = new ProbeCanvas();
        nativeCanvasField.set(wrapper, probe);

        Method roundRectMethod = null;
        Method rectMethod = null;
        for (Method m : androidCanvas.getDeclaredMethods()) {
            if (Modifier.isStatic(m.getModifiers()) || m.getReturnType() != void.class) continue;
            Class<?>[] p = m.getParameterTypes();
            if (p.length == 7 && p[0] == float.class && p[1] == float.class && p[2] == float.class
                    && p[3] == float.class && p[4] == float.class && p[5] == float.class && p[6] == paintIface) {
                probe.reset();
                m.setAccessible(true);
                try {
                    m.invoke(wrapper, 0f, 0f, 10f, 10f, 2f, 2f, dummyPaint);
                    if (probe.roundRectCalled) roundRectMethod = m;
                } catch (Throwable ignored) {
                }
            } else if (p.length == 5 && p[0] == float.class && p[1] == float.class && p[2] == float.class
                    && p[3] == float.class && p[4] == paintIface) {
                probe.reset();
                m.setAccessible(true);
                try {
                    m.invoke(wrapper, 0f, 0f, 10f, 10f, dummyPaint);
                    if (probe.rectCalled) rectMethod = m;
                } catch (Throwable ignored) {
                }
            }
        }
        if (roundRectMethod == null || rectMethod == null) return false;
        map.put("ol2#e", androidCanvas.getName() + "#" + roundRectMethod.getName());
        map.put("ol2#s", androidCanvas.getName() + "#" + rectMethod.getName());
        return true;
    }

    private static Class<?> findAndroidCanvas(Class<?> root, Class<?> canvasIface) {
        java.util.ArrayDeque<Class<?>> queue = new java.util.ArrayDeque<>();
        java.util.ArrayDeque<Integer> depths = new java.util.ArrayDeque<>();
        java.util.HashSet<Class<?>> visited = new java.util.HashSet<>();
        queue.add(root);
        depths.add(0);
        visited.add(root);
        while (!queue.isEmpty() && visited.size() < 256) {
            Class<?> cur = queue.poll();
            int depth = depths.poll();
            if (depth >= 3) continue;
            Field[] fields;
            try {
                fields = cur.getDeclaredFields();
            } catch (Throwable ignored) {
                continue;
            }
            for (Field f : fields) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                Class<?> t = f.getType();
                if (t.isPrimitive() || t.isArray()) continue;
                String name = t.getName();
                if (name.startsWith("java.") || name.startsWith("android.") || name.startsWith("kotlin.")) continue;
                if (!t.isInterface() && canvasIface.isAssignableFrom(t) && hasFieldOfType(t, Canvas.class)) {
                    return t;
                }
                if (!t.isInterface() && visited.add(t)) {
                    queue.add(t);
                    depths.add(depth + 1);
                }
            }
        }
        return null;
    }

    private static Class<?> findConcretePaint(Class<?> canvasDrawScope, Class<?> paintType) {
        if (!paintType.isInterface() && hasFieldOfType(paintType, Paint.class)) return paintType;
        if (canvasDrawScope != null) {
            for (Field f : canvasDrawScope.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                Class<?> t = f.getType();
                if (!t.isInterface() && paintType.isAssignableFrom(t) && hasFieldOfType(t, Paint.class)) return t;
            }
        }
        return null;
    }

    private static Object instantiateWithPaint(Class<?> paintImpl, Field nativePaintField) {
        try {
            for (Constructor<?> c : paintImpl.getDeclaredConstructors()) {
                c.setAccessible(true);
                Class<?>[] p = c.getParameterTypes();
                if (p.length == 0) {
                    Object inst = c.newInstance();
                    nativePaintField.setAccessible(true);
                    if (nativePaintField.get(inst) == null) nativePaintField.set(inst, new Paint());
                    return inst;
                }
                if (p.length == 1 && p[0] == Paint.class) {
                    return c.newInstance(new Paint());
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static boolean hasFieldOfType(Class<?> owner, Class<?> fieldType) {
        return findFieldOfType(owner, fieldType) != null;
    }

    private static Field findFieldOfType(Class<?> owner, Class<?> fieldType) {
        if (owner == null || owner.isPrimitive() || owner.isInterface()) return null;
        for (Field f : owner.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers()) && f.getType() == fieldType) return f;
        }
        return null;
    }

    private static final class ProbeCanvas extends Canvas {
        boolean rectCalled;
        boolean roundRectCalled;

        void reset() {
            rectCalled = false;
            roundRectCalled = false;
        }

        @Override public void drawRect(float left, float top, float right, float bottom, Paint paint) {
            rectCalled = true;
        }

        @Override public void drawRoundRect(float left, float top, float right, float bottom,
                                            float rx, float ry, Paint paint) {
            roundRectCalled = true;
        }
    }
}
