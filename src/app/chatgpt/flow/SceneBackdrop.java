package app.chatgpt.flow;

import android.graphics.Canvas;
import android.graphics.RenderNode;
import android.os.Build;
import android.view.View;
import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Records the live in-window backdrop (FlowRenderer + non-chrome Scaffold/Screen body LayoutNodes)
 * into a shared GPU RenderNode once per VSync frame while enforcing strict disjointness between
 * recorded branches and consumer branches so HWUI RenderNode cycles are mathematically impossible.
 */
final class SceneBackdrop {
    private final FlowModule module;
    private final Field layout;
    private final Field layoutOwner;
    private final Field modifiers;
    private final Field wrapperCanvas;
    private final Method parent;
    private final Method position;
    private final Method nodeCoordinator;
    private final Method fold;
    private final Method getChildren;
    private final Method drawLayoutNode;
    private final Object composeCanvas;
    private final Object inspectChrome;

    private RenderNode sceneNode;
    private final Set<Object> everRecordedBranches = Collections.newSetFromMap(new WeakHashMap<>());
    private final Set<Object> everConsumedNodes = Collections.newSetFromMap(new WeakHashMap<>());
    private final Set<Object> consumerBranches = Collections.newSetFromMap(new WeakHashMap<>());
    private WeakReference<Object> scaffoldDrawRef = new WeakReference<>(null);
    private WeakReference<Object> scaffoldLayoutRef = new WeakReference<>(null);
    private WeakReference<View> scaffoldViewRef = new WeakReference<>(null);
    private WeakReference<Object> lastContainerRef = new WeakReference<>(null);
    private WeakReference<Object> cachedBranchContainerRef = new WeakReference<>(null);
    private int cachedBranchChildCount = -1;
    private int cachedTrackedCount = -1;
    private int cachedConsumerCount = -1;
    private Set<Object> cachedChromeBranches = Collections.emptySet();
    private boolean recording;
    private boolean sceneValid;
    private boolean lastHadBody;
    private int sceneW;
    private int sceneH;
    private float lastBodyOffsetX;
    private float lastBodyOffsetY;
    private int lastBase;
    private long lastDrawingTime = Long.MIN_VALUE;
    private long lastFrameTime = Long.MIN_VALUE;
    private Field tagField;

    SceneBackdrop(FlowModule module, ClassLoader loader, ComposeSymbols symbols, Field layout, Field layoutOwner,
                  Field modifiers, Method parent, Method position, Method nodeCoordinator, Method fold) throws Exception {
        this.module = module;
        this.layout = layout;
        this.layoutOwner = layoutOwner;
        this.modifiers = modifiers;
        this.parent = parent;
        this.position = position;
        this.nodeCoordinator = nodeCoordinator;
        this.fold = fold;

        Class<?> layoutNodeClass = symbols.type("androidx.compose.ui.node.LayoutNode");
        Class<?> wrapperClass = symbols.type("ol2");
        Class<?> canvasInterface = symbols.type("wjf");
        Class<?> graphicsLayerClass = symbols.type("ec60");
        Class<?> function2 = symbols.type("kotlin.jvm.functions.Function2");

        Constructor<?> ctor = wrapperClass.getDeclaredConstructor();
        ctor.setAccessible(true);
        composeCanvas = ctor.newInstance();
        wrapperCanvas = wrapperClass.getDeclaredField("a");
        wrapperCanvas.setAccessible(true);

        Method childrenMethod = null;
        try {
            childrenMethod = layoutNodeClass.getDeclaredMethod("getChildren$ui");
        } catch (NoSuchMethodException ignored) {
            try {
                childrenMethod = layoutNodeClass.getDeclaredMethod("getChildren$androidx_compose_ui_ui");
            } catch (NoSuchMethodException ignored2) {
                for (Method m : layoutNodeClass.getDeclaredMethods()) {
                    if (m.getParameterTypes().length == 0 && List.class.isAssignableFrom(m.getReturnType())
                            && m.getName().startsWith("getChildren$")) {
                        childrenMethod = m;
                        break;
                    }
                }
            }
        }
        if (childrenMethod != null) childrenMethod.setAccessible(true);
        getChildren = childrenMethod;

        Method drawMethod = null;
        for (Method m : layoutNodeClass.getDeclaredMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (m.getReturnType() == void.class && p.length == 2
                    && p[0] == canvasInterface && p[1] == graphicsLayerClass) {
                drawMethod = m;
                break;
            }
        }
        if (drawMethod != null) drawMethod.setAccessible(true);
        drawLayoutNode = drawMethod;

        inspectChrome = Proxy.newProxyInstance(loader, new Class<?>[]{function2}, (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                if ("equals".equals(method.getName())) return proxy == args[0];
                if ("hashCode".equals(method.getName())) return System.identityHashCode(proxy);
                return "FlowSceneChromeInspector";
            }
            if (Boolean.TRUE.equals(args[0])) return true;
            Object element = args[1];
            if (element == null || !element.getClass().getName().equals(
                    "io.sentry.compose.SentryModifier$SentryTagModifierNodeElement")) return false;
            if (tagField == null) {
                tagField = element.getClass().getDeclaredField("tag");
                tagField.setAccessible(true);
            }
            String tag = (String) tagField.get(element);
            if (tag == null) return false;
            if (tag.endsWith("SettingsScreen") || tag.endsWith("SettingsContent") || tag.equals("YouScreen")) {
                return false;
            }
            int kind = GlassPolicy.kind(tag);
            if (kind != GlassPolicy.NONE) return true;
            return tag.contains("TopBar") || tag.contains("BottomArea") || tag.contains("BottomBar")
                    || tag.equals("CodexRemoteHomeHostSelector")
                    || tag.equals("Composer") || tag.contains("NavigationBar")
                    || tag.equals("MainTabBar") || tag.equals("MainTabBarContent")
                    || (tag.startsWith("Sidebar")
                            && !tag.equals("SidebarLayout")
                            && !tag.equals("SidebarContentWithTabBar")
                            && !tag.equals("SidebarContentWithEffects"))
                    || tag.contains("SearchBar");
        });
    }

    boolean isRecording() {
        return recording;
    }

    void bindScaffold(Object scaffoldDrawNode) {
        if (scaffoldDrawNode == null) return;
        try {
            Object coordinator = nodeCoordinator.invoke(null, scaffoldDrawNode, 4);
            Object ln = layout.get(coordinator);
            Object owner = ln == null ? null : layoutOwner.get(ln);
            if (scaffoldDrawNode != scaffoldDrawRef.get() || ln != scaffoldLayoutRef.get()) {
                scaffoldDrawRef = new WeakReference<>(scaffoldDrawNode);
                scaffoldLayoutRef = new WeakReference<>(ln);
                invalidateBranchCache();
                discardSceneNode(true);
            }
            if (owner instanceof View && owner != scaffoldViewRef.get()) {
                scaffoldViewRef = new WeakReference<>((View) owner);
                discardSceneNode(true);
            }
        } catch (Throwable ignored) {
        }
    }

    void invalidateFrame() {
        sceneValid = false;
    }

    private void invalidateBranchCache() {
        cachedBranchContainerRef = new WeakReference<>(null);
        cachedChromeBranches = Collections.emptySet();
        cachedBranchChildCount = -1;
        cachedTrackedCount = -1;
        cachedConsumerCount = -1;
    }

    private void discardSceneNode(boolean severDisplayList) {
        sceneValid = false;
        lastHadBody = false;
        everRecordedBranches.clear();
        if (severDisplayList && Build.VERSION.SDK_INT >= 29 && sceneNode != null) {
            sceneNode.discardDisplayList();
        }
        sceneNode = null;
    }

    void clear() {
        discardSceneNode(true);
        everConsumedNodes.clear();
        consumerBranches.clear();
        invalidateBranchCache();
        scaffoldDrawRef = new WeakReference<>(null);
        scaffoldLayoutRef = new WeakReference<>(null);
        scaffoldViewRef = new WeakReference<>(null);
        lastContainerRef = new WeakReference<>(null);
    }

    boolean recordInto(Canvas target, Object controlCoordinator, int liquidRole, boolean includeBody,
                       FlowRenderer flow, float viewportW, float viewportH,
                       float originX, float originY, int base, boolean flowEnabled,
                       int speed, int strength, long frameTime,
                       List<WeakReference<Object>> trackedNodes,
                       WindowBackdrop windowBackdrop, Runnable onAsyncCapture) {
        if (Build.VERSION.SDK_INT < 33 || flow == null || viewportW <= 0 || viewportH <= 0) return false;
        int w = Math.round(viewportW);
        int h = Math.round(viewportH);
        if (w <= 0 || h <= 0) return false;

        // Full-height Sidebar drawers exclude underlying prompt/chat text so foreground history titles never clash.
        if (!includeBody) {
            flow.drawAt(target, viewportW, viewportH, base, base, flowEnabled, speed, strength, frameTime);
            return true;
        }

        Object controlLn = null;
        Object controlOwner = null;
        try {
            if (controlCoordinator != null) {
                controlLn = layout.get(controlCoordinator);
                if (controlLn != null) controlOwner = layoutOwner.get(controlLn);
            }
        } catch (Throwable ignored) {
        }

        Object scaffoldDraw = scaffoldDrawRef.get();
        boolean scaffoldAttached = scaffoldDraw != null && module.glassNodeAttached(scaffoldDraw);
        Object scaffoldLn = scaffoldAttached ? scaffoldLayoutRef.get() : null;
        View mainView = scaffoldViewRef.get();
        if (mainView == null && controlOwner instanceof View && !isPopupView((View) controlOwner)) {
            mainView = (View) controlOwner;
            scaffoldViewRef = new WeakReference<>(mainView);
        }

        if (controlOwner instanceof View && ((mainView != null && controlOwner != mainView) || isPopupView((View) controlOwner))) {
            if (windowBackdrop != null) {
                return windowBackdrop.drawInto(target, module.glassWindow(), originX, originY,
                        flow, viewportW, viewportH, base, flowEnabled, speed, strength, frameTime, onAsyncCapture);
            }
            flow.drawAt(target, viewportW, viewportH, base, base, flowEnabled, speed, strength, frameTime);
            return false;
        }

        if (controlLn == null || !(controlOwner instanceof View) || getChildren == null || drawLayoutNode == null) {
            flow.drawAt(target, viewportW, viewportH, base, base, flowEnabled, speed, strength, frameTime);
            return false;
        }
        View hostView = (View) controlOwner;

        Object container = null;
        try {
            if (scaffoldLn != null && isAncestor(scaffoldLn, controlLn)) {
                container = resolveSlotContainer(scaffoldLn, controlLn);
            } else if (scaffoldLn != null
                    && (liquidRole == GlassPolicy.TAB_BAR || liquidRole == GlassPolicy.SELECTED_TAB)
                    && !isAncestor(controlLn, scaffoldLn)) {
                // Floating 4-tab bottom dock overlay sibling above the active Flow scaffold.
                container = resolveSlotContainer(scaffoldLn, null);
            }
        } catch (Throwable ignored) {
        }

        if (container == null || controlLn == container) {
            flow.drawAt(target, viewportW, viewportH, base, base, flowEnabled, speed, strength, frameTime);
            return true;
        }

        List<?> children;
        Object ownBranch;
        try {
            if (isAncestor(controlLn, container)) {
                flow.drawAt(target, viewportW, viewportH, base, base, flowEnabled, speed, strength, frameTime);
                return true;
            }
            children = (List<?>) getChildren.invoke(container);
            if (children == null || children.isEmpty()) {
                flow.drawAt(target, viewportW, viewportH, base, base, flowEnabled, speed, strength, frameTime);
                return true;
            }
            ownBranch = directChildUnder(container, controlLn);
            if (ownBranch == null && isAncestor(container, controlLn)) {
                flow.drawAt(target, viewportW, viewportH, base, base, flowEnabled, speed, strength, frameTime);
                return true;
            }
        } catch (Throwable error) {
            flow.drawAt(target, viewportW, viewportH, base, base, flowEnabled, speed, strength, frameTime);
            return true;
        }

        if (lastContainerRef.get() != container) {
            discardSceneNode(true);
            consumerBranches.clear();
            invalidateBranchCache();
            lastContainerRef = new WeakReference<>(container);
        }

        // Hard cycle guard: if this control (or any ancestor up to root) sits inside a subtree
        // that was already recorded into the active sceneNode, sever sceneNode immediately and
        // render pure Flow so HWUI RenderNode::prepareTreeImpl can never enter a cycle.
        if (hasAncestorIn(controlLn, everRecordedBranches)) {
            discardSceneNode(true);
            if (ownBranch != null && consumerBranches.add(ownBranch)) {
                invalidateBranchCache();
            }
            flow.drawAt(target, viewportW, viewportH, base, base, flowEnabled, speed, strength, frameTime);
            return true;
        }

        Set<Object> chromeSet;
        try {
            chromeSet = obtainChromeBranches(container, trackedNodes, children);
        } catch (Throwable error) {
            chromeSet = Collections.emptySet();
        }

        if (ownBranch != null) {
            int otherBodyCount = 0;
            for (int i = 0, n = children.size(); i < n; i++) {
                Object child = children.get(i);
                if (child != null && child != ownBranch
                        && !consumerBranches.contains(child) && !chromeSet.contains(child)
                        && !containsConsumedDescendant(child)) {
                    otherBodyCount++;
                }
            }
            if (otherBodyCount == 0) {
                // Inline pill/chip inside the sole body branch itself: draw FlowRenderer directly
                // so the body branch never references sceneNode while top/bottom chrome still refract body.
                flow.drawAt(target, viewportW, viewportH, base, base, flowEnabled, speed, strength, frameTime);
                return true;
            }
            if (consumerBranches.add(ownBranch)) {
                invalidateBranchCache();
            }
            if (everRecordedBranches.contains(ownBranch)) {
                // Sever any prior sceneNode DisplayList that recorded ownBranch before allocating a fresh node.
                discardSceneNode(true);
            }
        }

        // Also ensure no previously recorded branch has since joined consumerBranches.
        for (Object cBranch : consumerBranches) {
            if (everRecordedBranches.contains(cBranch)) {
                discardSceneNode(true);
                break;
            }
        }

        float bodyOffsetX = 0f, bodyOffsetY = 0f;
        if (position != null && scaffoldDraw != null && scaffoldLn != null
                && (container == scaffoldLn || isAncestorSafe(scaffoldLn, container))) {
            try {
                Object sc = nodeCoordinator.invoke(null, scaffoldDraw, 4);
                if (sc != null) {
                    long pos = (Long) position.invoke(sc, 0L);
                    float px = Float.intBitsToFloat((int) (pos >>> 32));
                    float py = Float.intBitsToFloat((int) pos);
                    if (Float.isFinite(px)) bodyOffsetX = px;
                    if (Float.isFinite(py)) bodyOffsetY = py;
                }
            } catch (Throwable ignored) {
            }
        }

        long drawingTime = hostView.getDrawingTime();
        if (sceneNode != null && sceneValid
                && sceneW == w && sceneH == h && lastBase == base
                && Math.abs(lastBodyOffsetX - bodyOffsetX) < 0.5f
                && Math.abs(lastBodyOffsetY - bodyOffsetY) < 0.5f
                && lastDrawingTime == drawingTime && lastFrameTime == frameTime) {
            flow.drawAt(target, viewportW, viewportH, base, base, flowEnabled, speed, strength, frameTime);
            if (lastHadBody) {
                everConsumedNodes.add(controlLn);
                target.drawRenderNode(sceneNode);
            }
            return lastHadBody;
        }

        if (sceneNode == null) {
            sceneNode = new RenderNode("FlowLiveScene");
            sceneNode.setClipToBounds(true);
        }
        sceneNode.setPosition(0, 0, w, h);

        boolean drewBody = false;
        recording = true;
        Canvas rec = sceneNode.beginRecording(w, h);
        try {
            flow.drawAt(rec, viewportW, viewportH, base, base, flowEnabled, speed, strength, frameTime);
            Object previousCanvas = wrapperCanvas.get(composeCanvas);
            wrapperCanvas.set(composeCanvas, rec);
            int offsetSave = -1;
            if (bodyOffsetX != 0f || bodyOffsetY != 0f) {
                offsetSave = rec.save();
                rec.translate(bodyOffsetX, bodyOffsetY);
            }
            try {
                for (int i = 0, n = children.size(); i < n; i++) {
                    Object child = children.get(i);
                    if (child == null || child == ownBranch
                            || consumerBranches.contains(child) || chromeSet.contains(child)
                            || containsConsumedDescendant(child)) {
                        continue;
                    }
                    everRecordedBranches.add(child);
                    drawLayoutNode.invoke(child, composeCanvas, null);
                    drewBody = true;
                }
            } finally {
                if (offsetSave >= 0) rec.restoreToCount(offsetSave);
                wrapperCanvas.set(composeCanvas, previousCanvas);
            }
        } catch (Throwable ignored) {
        } finally {
            sceneNode.endRecording();
            recording = false;
        }

        sceneW = w;
        sceneH = h;
        lastBodyOffsetX = bodyOffsetX;
        lastBodyOffsetY = bodyOffsetY;
        lastBase = base;
        lastDrawingTime = drawingTime;
        lastFrameTime = frameTime;
        lastHadBody = drewBody;
        sceneValid = true;
        flow.drawAt(target, viewportW, viewportH, base, base, flowEnabled, speed, strength, frameTime);
        if (drewBody) {
            everConsumedNodes.add(controlLn);
            target.drawRenderNode(sceneNode);
        }
        return drewBody;
    }

    private Set<Object> obtainChromeBranches(Object container, List<WeakReference<Object>> trackedNodes,
                                             List<?> children) throws Exception {
        int count = children.size();
        int trackedCount = trackedNodes == null ? 0 : trackedNodes.size();
        int consumerCount = consumerBranches.size();
        if (cachedBranchContainerRef.get() == container
                && cachedBranchChildCount == count
                && cachedTrackedCount == trackedCount
                && cachedConsumerCount == consumerCount) {
            return cachedChromeBranches;
        }
        Set<Object> excluded = new HashSet<>(consumerBranches);
        if (trackedNodes != null) {
            for (int i = 0; i < trackedCount; i++) {
                Object tracked = trackedNodes.get(i).get();
                if (tracked == null) continue;
                try {
                    Object coord = nodeCoordinator.invoke(null, tracked, 4);
                    Object ln = coord == null ? null : layout.get(coord);
                    if (ln != null && ln != container) {
                        Object branch = directChildUnder(container, ln);
                        if (branch != null) excluded.add(branch);
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        // Only classify a branch as pure chrome if it contains chrome tags AND is not the sole remaining child.
        for (int i = 0; i < count; i++) {
            Object child = children.get(i);
            if (child != null && !excluded.contains(child) && hasChromeTag(child, 6)) {
                excluded.add(child);
            }
        }
        if (excluded.size() >= count && count > 1) {
            // Safety: if body branch happened to hold an inline pill tag, keep non-consumer body branches eligible.
            excluded.clear();
            excluded.addAll(consumerBranches);
            for (int i = 0; i < count; i++) {
                Object child = children.get(i);
                if (child != null && !excluded.contains(child) && hasChromeTag(child, 2)) {
                    excluded.add(child);
                }
            }
        }
        cachedBranchContainerRef = new WeakReference<>(container);
        cachedBranchChildCount = count;
        cachedTrackedCount = trackedCount;
        cachedConsumerCount = consumerCount;
        cachedChromeBranches = excluded;
        return excluded;
    }

    private boolean isPopupView(View view) {
        View cursor = view;
        for (int i = 0; i < 12 && cursor != null; i++) {
            String name = cursor.getClass().getName().toLowerCase(java.util.Locale.ROOT);
            if (name.contains("popuplayout") || name.contains("popupdecorview") || name.contains("dialoglayout")) {
                return true;
            }
            Object p = cursor.getParent();
            cursor = p instanceof View ? (View) p : null;
        }
        return false;
    }

    private Object resolveSlotContainer(Object root, Object controlLn) throws Exception {
        Object container = root;
        for (int step = 0; step < 3 && container != null; step++) {
            List<?> children = (List<?>) getChildren.invoke(container);
            if (children == null || children.size() != 1) break;
            Object single = children.get(0);
            if (single == null || (controlLn != null && !isAncestor(single, controlLn))) break;
            container = single;
        }
        return container;
    }

    private Object resolveFallbackContainer(Object controlLn) throws Exception {
        Object best = null;
        Object childBranch = controlLn;
        Object cursor = parent.invoke(controlLn);
        for (int depth = 0; depth < 14 && cursor != null; depth++) {
            Object nextParent = parent.invoke(cursor);
            List<?> children = (List<?>) getChildren.invoke(cursor);
            if (children != null && children.size() >= 2 && children.size() <= 8) {
                for (int i = 0, n = children.size(); i < n; i++) {
                    Object sibling = children.get(i);
                    if (sibling != null && sibling != childBranch && !hasChromeTag(sibling, 1)) {
                        best = cursor;
                        break;
                    }
                }
            }
            if (nextParent == null) break;
            childBranch = cursor;
            cursor = nextParent;
        }
        return best;
    }

    private boolean hasChromeTag(Object ln, int depth) throws Exception {
        if (ln == null) return false;
        Object chain = modifiers.get(ln);
        if (chain != null && Boolean.TRUE.equals(fold.invoke(chain, Boolean.FALSE, inspectChrome))) {
            return true;
        }
        if (depth <= 0) return false;
        List<?> children = (List<?>) getChildren.invoke(ln);
        if (children == null) return false;
        for (int i = 0, n = Math.min(children.size(), 10); i < n; i++) {
            if (hasChromeTag(children.get(i), depth - 1)) return true;
        }
        return false;
    }

    private boolean hasAncestorIn(Object node, Set<Object> targets) {
        if (node == null || targets.isEmpty()) return false;
        try {
            Object cursor = node;
            for (int depth = 0; depth < 256 && cursor != null; depth++) {
                if (targets.contains(cursor)) return true;
                cursor = parent.invoke(cursor);
            }
        } catch (Throwable ignored) {
            return true;
        }
        return false;
    }

    private boolean containsConsumedDescendant(Object candidateChild) {
        if (candidateChild == null || everConsumedNodes.isEmpty()) return false;
        for (Object consumed : everConsumedNodes) {
            if (consumed != null && isAncestorSafe(candidateChild, consumed)) {
                return true;
            }
        }
        return false;
    }

    private Object directChildUnder(Object container, Object descendant) throws Exception {
        Object cursor = descendant;
        for (int depth = 0; depth < 256 && cursor != null; depth++) {
            Object p = parent.invoke(cursor);
            if (p == container) return cursor;
            cursor = p;
        }
        return null;
    }

    private boolean isAncestorSafe(Object candidateAncestor, Object node) {
        try {
            return isAncestor(candidateAncestor, node);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private boolean isAncestor(Object candidateAncestor, Object node) throws Exception {
        Object cursor = node;
        for (int depth = 0; depth < 256 && cursor != null; depth++) {
            if (cursor == candidateAncestor) return true;
            cursor = parent.invoke(cursor);
        }
        return false;
    }
}
