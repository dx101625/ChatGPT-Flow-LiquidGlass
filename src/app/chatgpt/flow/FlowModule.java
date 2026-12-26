package app.chatgpt.flow;

import android.app.Activity;
import android.app.Application;
import android.animation.ValueAnimator;
import android.os.Bundle;
import android.content.Context;
import android.content.res.Configuration;
import android.database.ContentObserver;
import android.database.Cursor;
import android.graphics.Canvas;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Choreographer;
import android.view.View;
import android.view.MotionEvent;
import android.view.ViewTreeObserver;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface;

/** Adapter for supported builds of com.openai.chatgpt. */
public final class FlowModule extends XposedModule {
    private static final String TAG = "ChatGPTFlow";
    private static final String CHAT_TAG = "ConversationScreenContentScaffold";
    private static final String LOCAL_MIRROR_PREFS = "chatgpt_flow_local_mirror";
    private final AtomicBoolean installed = new AtomicBoolean();
    private final java.util.Set<String> errorsLogged = java.util.Collections.synchronizedSet(new java.util.HashSet<>());
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<Node> nodes = new ArrayList<>();
    static final String HIGH_REFRESH_KEY = "high_refresh_rate";
    static final String PERFORMANCE_MODE_KEY = "performance_mode";
    private final RenderSession renderSession=new RenderSession();
    private final GlassPress glassPress = new GlassPress();
    private final TabBarDragState tabBarDrag = new TabBarDragState();
    private final TabBarDragState hostSelectorDrag = new TabBarDragState(true);
    private final GravityTilt gravityTilt = new GravityTilt();
    private long animationTime=SystemClock.uptimeMillis();
    private long lastFlowFrameMs;
    private long scrollWatchUntil;
    private int installedChatBuild;
    private boolean scheduled, observerRegistered, lifecycleRegistered, localMirrorLoaded, versionOk = true;
    private volatile boolean enabled = true;
    private volatile boolean frostedEnabled = true;
    private volatile boolean liquidGlassEnabled = true;
    private volatile boolean footerFrosted = true;
    private volatile boolean performanceMode = true;
    private volatile boolean highRefreshRate = false;
    private volatile boolean sensorTiltEnabled = false;
    private volatile String bgMode = Palette.BG_MODE_FLOW;
    private volatile String flowTheme = Palette.THEME_AURORA;
    private volatile int wallpaperBlur = Palette.DEFAULT_WALLPAPER_BLUR;
    private volatile int wallpaperVeil = Palette.DEFAULT_WALLPAPER_VEIL;
    private volatile long wallpaperVersion = 0L;
    private volatile boolean bubbleGlassEnabled = true;
    private volatile boolean codeBlockGlassEnabled = true;
    private volatile boolean aiThinkingRimEnabled = true;
    private volatile boolean typingEffectsEnabled = true;
    private volatile android.graphics.Bitmap cachedWallpaper;
    private long loadedWallpaperVersion = -1L;
    private int loadedWallpaperBlur = -1;
    private final AtomicBoolean wallpaperLoading = new AtomicBoolean();
    private long aiStartedAt;
    private long aiActiveUntil;
    private volatile int glassBlur=22,glassTint=38;
    private volatile ComposerOptics composerOptics = ComposerOptics.DEFAULT;
    private GlassHooks glass;
    private volatile boolean imeCompat;
    private boolean imeVisible, imeUpdateScheduled;
    private int lastImeBottom = -1;
    private int latestChatBase = 0xff212121;
    private final ImeWindowCompat imeWindow = new ImeWindowCompat();
    private WeakReference<View> observedDecor = new WeakReference<>(null);
    private ViewTreeObserver.OnGlobalLayoutListener imeListener;
    private volatile int speed = 55, strength = 70;
    private WeakReference<Activity> activity = new WeakReference<>(null);
    private ComposeSymbols symbols;
    private DrawBehindAdapter drawBehind;
    private Method fold, invalidate, themeColors;
    private Object foldCallback, unit;
    private Class<?> function1;
    private Field scopeDraw, scopeNode, drawParams, paramsCanvas, paramsSize, themeGroup, themeBackground;
    private Field nodeOwner, nodeAttached;
    private final java.util.Map<Class<?>, Field> canvasFields = new java.util.HashMap<>();
    private final java.util.Map<Class<?>, Field> tagFields = new java.util.HashMap<>();
    private final java.util.Map<Object, DrawCallback> callbacks = new java.util.WeakHashMap<>();
    private final FlowRenderer dotFlowRenderer = new FlowRenderer();

    private static final class Node {
        final WeakReference<Object> ref;
        long drawn;
        Node(Object node, long now) { ref = new WeakReference<>(node); drawn = now; }
    }

    @Override public void onPackageReady(XposedModuleInterface.PackageReadyParam param) {
        if (!"com.openai.chatgpt".equals(param.getPackageName()) || !installed.compareAndSet(false, true)) return;
        try {
            ClassLoader loader = param.getClassLoader();
            symbols = ComposeSymbols.select(loader);
            Class<?> modifier = symbols.type("g5i0");
            function1 = symbols.type("kotlin.jvm.functions.Function1");
            Class<?> function2 = symbols.type("kotlin.jvm.functions.Function2");
            fold = symbols.hasAlias("g5i0", "a")
                    ? symbols.method("g5i0", "a", Object.class, function2)
                    : modifier.getMethod("a", Object.class, function2);
            fold.setAccessible(true);
            scopeDraw = symbols.field("pib0", "a"); scopeNode = symbols.field("pib0", "b");
            drawParams = symbols.field("akf", "a");
            paramsCanvas = symbols.field("yjf", "c"); paramsSize = symbols.field("yjf", "d");
            if (symbols.hasAlias("f5i0", "") || !symbols.isAutoDiscovered()) {
                try {
                    nodeOwner = symbols.field("f5i0", "a");
                    nodeAttached = symbols.field("f5i0", "n");
                } catch (ReflectiveOperationException ignored) {}
            }
            if (!symbols.isAutoDiscovered()) {
                unit = symbols.type("k771").getField("a").get(null);
                drawBehind = DrawBehindAdapter.resolve(symbols, modifier, function1);
                invalidate = symbols.method("bl7", "F", symbols.type("b600"));
                invalidate.setAccessible(true);
                themeColors = symbols.method("x3t0", "c", symbols.type("a1q"));
                themeColors.setAccessible(true);
                themeGroup = accessible(themeColors.getReturnType(), "c");
                themeBackground = accessible(themeGroup.getType(), "g");
                foldCallback = Proxy.newProxyInstance(loader, new Class<?>[]{function2}, (proxy, method, args) -> {
                    if (method.getDeclaringClass() == Object.class) return objectMethod(proxy, method, args);
                    return Boolean.TRUE.equals(args[0]) || hasChatTag(args[1]);
                });
                Method scaffold = null;
                String scaffoldName = symbols.methodName("isv0", "a");
                for (Method m : symbols.methodOwner("isv0", "a").getDeclaredMethods()) {
                    Class<?>[] p = m.getParameterTypes();
                    if (m.getName().equals(scaffoldName) && p.length == 13 && p[0] == modifier && p[5] == long.class) scaffold = m;
                }
                if (scaffold == null) throw new NoSuchMethodException("Conversation scaffold");
                scaffold.setAccessible(true);
                hook(scaffold).intercept(chain -> {
                    Object[] args = null;
                    try { args = adaptScaffold(chain); }
                    catch (Throwable error) { logOnce("Cannot attach conversation background", error); }
                    return args == null ? chain.proceed() : chain.proceed(args);
                });
                // Prevent an already compiled conversation or BaseScaffold caller from bypassing the hooked scaffold.
                String callerName = symbols.methodName("mut", "f");
                for (Method m : symbols.methodOwner("mut", "f").getDeclaredMethods()) {
                    if (m.getName().equals(callerName)) deoptimize(m);
                }
                if (symbols.hasAlias("base_scaffold", "b")) {
                    String baseScaffoldName = symbols.methodName("base_scaffold", "b");
                    for (Method m : symbols.methodOwner("base_scaffold", "b").getDeclaredMethods()) {
                        if (m.getName().equals(baseScaffoldName)) deoptimize(m);
                    }
                }
                installImeScrimHooks(modifier);
            }
            try { glass=new GlassHooks(this,loader,symbols); }
            catch(Throwable error) { logOnce("Glass adapter unavailable",error); }
            Method resume = Activity.class.getDeclaredMethod("onResume");
            hook(resume).intercept(chain -> {
                Object result = chain.proceed();
                if (isMainActivity(chain.getThisObject())) onResume((Activity)chain.getThisObject());
                return result;
            });
            Method pause = Activity.class.getDeclaredMethod("onPause");
            hook(pause).intercept(chain -> {
                if (isMainActivity(chain.getThisObject()) && chain.getThisObject()==activity.get()) {
                    pauseRendering();
                }
                return chain.proceed();
            });
            hook(Activity.class.getDeclaredMethod("onDestroy")).intercept(chain -> {
                if (isMainActivity(chain.getThisObject())) destroyRendering((Activity)chain.getThisObject());
                return chain.proceed();
            });
            installLifecycleRecovery(loader);
            gravityTilt.setCallback(() -> {
                if (renderSession.isResumed() && liquidGlassConfigured()) schedule();
            });
            installGlassTouch();
            log(4, TAG, "ChatGPT Flow Liquid Glass initialized (" + (symbols.isAutoDiscovered() ? "auto-discovery fallback" : "build " + symbols.build) + ", API 102).");
        } catch (Throwable error) {
            log(6, TAG, "Unsupported ChatGPT build or missing Compose adapter", error);
        }
    }

    private void installGlassTouch() {
        try {
            hook(Activity.class.getMethod("dispatchTouchEvent", MotionEvent.class)).intercept(chain -> {
                if (chain.getThisObject() == activity.get()) {
                    long now = SystemClock.uptimeMillis();
                    MotionEvent event = (MotionEvent) chain.getArg(0);
                    if (typingEffectsEnabled && glass != null) {
                        int act = event.getActionMasked();
                        if (act == MotionEvent.ACTION_DOWN || act == MotionEvent.ACTION_MOVE || act == MotionEvent.ACTION_UP) {
                            glass.noteTypingTouch(now);
                        }
                    }
                    if (liquidGlassConfigured()) {
                    if (ValueAnimator.areAnimatorsEnabled()) {
                        glassPress.observe(event, now);
                    }
                    TabBarDragState activeDrag = tabBarDrag;
                    int dragResult = tabBarDrag.observeTouch(event, glassDensity(), now);
                    if (dragResult == 0 && (hostSelectorDrag.isPressedOrDragging()
                            || (glass != null && glass.hostSelectorInteractive()))) {
                        activeDrag = hostSelectorDrag;
                        dragResult = hostSelectorDrag.observeTouch(event, glassDensity(), now);
                    }
                    if (dragResult == 1) {
                        MotionEvent cancel = MotionEvent.obtain(event);
                        cancel.setAction(MotionEvent.ACTION_CANCEL);
                        try {
                            chain.proceed(new Object[]{cancel});
                        } finally {
                            cancel.recycle();
                        }
                        schedule();
                        return Boolean.TRUE;
                    }
                    if (dragResult == 2) {
                        schedule();
                        return Boolean.TRUE;
                    }
                    if (dragResult == 3) {
                        final Activity targetActivity = (Activity) chain.getThisObject();
                        final float tapRawX = activeDrag.pendingTapX();
                        final float tapRawY = activeDrag.pendingTapY();
                        schedule();
                        handler.post(() -> synthesizeTabTap(targetActivity, tapRawX, tapRawY));
                        return Boolean.TRUE;
                    }
                    int action = event.getActionMasked();
                    boolean needsWatch = glass != null && glass.hasLiveSceneNodes();
                    if (needsWatch && (action == MotionEvent.ACTION_MOVE || action == MotionEvent.ACTION_UP)) {
                        scrollWatchUntil = Math.max(scrollWatchUntil, now + 220);
                    }
                    if (needsWatch || glassPress.animating(now) || tabBarDrag.animating(now)
                            || hostSelectorDrag.animating(now)) {
                        schedule();
                    }
                    }
                }
                return chain.proceed();
            });
        } catch (ReflectiveOperationException | RuntimeException error) {
            logOnce("Liquid glass touch observation unavailable", error);
        }
    }

    private void synthesizeTabTap(Activity target, float rawX, float rawY) {
        if (target == null || target.isFinishing() || target.isDestroyed()) return;
        View decor = target.getWindow() == null ? null : target.getWindow().getDecorView();
        if (decor == null) return;
        int[] loc = {0, 0};
        decor.getLocationOnScreen(loc);
        float wx = rawX - loc[0];
        float wy = rawY - loc[1];
        long t = SystemClock.uptimeMillis();
        MotionEvent down = MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, wx, wy, 0);
        MotionEvent up = MotionEvent.obtain(t, t + 16L, MotionEvent.ACTION_UP, wx, wy, 0);
        tabBarDrag.setSynthesizing(true);
        hostSelectorDrag.setSynthesizing(true);
        try {
            target.dispatchTouchEvent(down);
            target.dispatchTouchEvent(up);
        } catch (Throwable ignored) {
        } finally {
            tabBarDrag.setSynthesizing(false);
            hostSelectorDrag.setSynthesizing(false);
            down.recycle();
            up.recycle();
        }
        schedule();
    }

    private void installLifecycleRecovery(ClassLoader loader) {
        try {
            Class<?> main=Class.forName("com.openai.chatgpt.MainActivity",false,loader);
            Method create=main.getDeclaredMethod("onCreate",Bundle.class);
            create.setAccessible(true);
            hook(create).intercept(chain->{
                Object result=chain.proceed();
                registerLifecycle((Activity)chain.getThisObject());
                return result;
            });
            Class<?> owner=main; Method focus=null;
            while(owner!=null && focus==null){
                try{focus=owner.getDeclaredMethod("onWindowFocusChanged",boolean.class);}
                catch(NoSuchMethodException missing){owner=owner.getSuperclass();}
            }
            if(focus!=null){
                focus.setAccessible(true);
                hook(focus).intercept(chain->{
                    Object result=chain.proceed();
                    if(isMainActivity(chain.getThisObject()) && Boolean.TRUE.equals(chain.getArg(0))
                            && renderSession.isResumed()) recoverForeground(true);
                    return result;
                });
            }
        } catch(Throwable error){logOnce("Cannot install foreground recovery",error);}
    }

    private void registerLifecycle(Activity a) {
        if(lifecycleRegistered)return;
        a.getApplication().registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks(){
            public void onActivityCreated(Activity activity,Bundle state){}
            public void onActivityStarted(Activity activity){}
            public void onActivityResumed(Activity activity){if(isMainActivity(activity))onResume(activity);}
            public void onActivityPaused(Activity a){if(isMainActivity(a) && activity.get()==a)pauseRendering();}
            public void onActivityStopped(Activity activity){}
            public void onActivitySaveInstanceState(Activity activity,Bundle state){}
            public void onActivityDestroyed(Activity activity){if(isMainActivity(activity))destroyRendering(activity);}
        });
        lifecycleRegistered=true;
    }

    private void pauseRendering(){
        glassPress.reset();
        tabBarDrag.reset();
        hostSelectorDrag.reset();
        gravityTilt.stop();
        scrollWatchUntil = 0;
        aiActiveUntil = 0L;
        aiStartedAt = 0L;
        renderSession.pause();
        if (scheduled) {
            scheduled = false;
            try { Choreographer.getInstance().removeFrameCallback(vsync); }
            catch (RuntimeException ignored) {}
        }
        imeWindow.restore();
        if(glass!=null)glass.clearComposerBackdrop();
    }

    private void destroyRendering(Activity a){
        if(activity.get()!=a)return;
        pauseRendering();detachImeObserver();nodes.clear();activity.clear();renderSession.destroy();
        if(glass!=null)glass.destroyed();
    }

    private void recoverForeground(boolean resetResources){
        if(!renderSession.isResumed())return;
        if(glass!=null && resetResources)glass.foreground();
        long ticket=renderSession.newRefresh();
        for(int delay:new int[]{0,40,140,350})handler.postDelayed(()->{
            if(!renderSession.current(ticket))return;
            Activity a=activity.get();if(a==null)return;
            redraw();
            if(glass!=null)glass.changed();
            a.getWindow().getDecorView().invalidate();
            requestImeUpdate();schedule();
        },delay);
    }

    private void installImeScrimHooks(Class<?> modifier) {
        if (symbols.build >= 2634224 && !symbols.hasAlias("qod1", "f")) return;
        try {
            Class<?> composer = symbols.type("a1q");
            boolean sharedGradient = symbols.usesSharedGradient();
            Method overlay = sharedGradient
                    ? symbols.method("qod1", "f", float.class, int.class, composer, modifier)
                    : symbols.method("qod1", "f", modifier, float.class, composer, int.class, int.class);
            overlay.setAccessible(true);
            hook(overlay).intercept(chain -> {
                if (!imeCompatActive()) return chain.proceed();
                Object[] args = chain.getArgs().toArray();
                if (sharedGradient) {
                    args[0] = 0f;
                    args[1] = ((Integer)args[1] & ~14) | 4;
                } else {
                    args[1] = 0f;
                    args[3] = ((Integer)args[3] & ~112) | 32;
                    args[4] = (Integer)args[4] & ~2;
                }
                return chain.proceed(args);
            });
            Class<?> function0 = symbols.type("kotlin.jvm.functions.Function0");
            Class<?> bottomSheet = symbols.type("xwa");
            Method peek = sharedGradient
                    ? bottomSheet.getDeclaredMethod("i", long.class, boolean.class, boolean.class,
                            function0, modifier, composer, int.class)
                    : bottomSheet.getDeclaredMethod("i", int.class, long.class,
                            composer, function0, boolean.class, boolean.class);
            peek.setAccessible(true);
            hook(peek).intercept(chain -> {
                if (!imeCompatActive()) return chain.proceed();
                Object[] args = chain.getArgs().toArray();
                args[sharedGradient ? 0 : 1] = 0L;
                int flags = sharedGradient ? 6 : 0;
                args[flags] = ((Integer)args[flags] & ~14) | 4;
                return chain.proceed(args);
            });
            String overlayCaller = symbols.methodName("qod1", "d");
            for (Method m : symbols.methodOwner("qod1", "d").getDeclaredMethods()) {
                if (m.getName().equals(overlayCaller)) deoptimize(m);
            }
            for (Method m : bottomSheet.getDeclaredMethods()) if (m.getName().equals("h")) deoptimize(m);
            if (sharedGradient) {
                String[] callers = symbols.build == ComposeSymbols.BUILD_WITH_SHARED_GRADIENT
                        ? new String[]{"ewj0", "tu6", "p4b"} : new String[]{"ewj0", "p4b"};
                for (String owner : callers) {
                    for (Method m : symbols.type(owner).getDeclaredMethods()) {
                        if (m.getName().equals("invoke")) deoptimize(m);
                    }
                }
            }
            log(4, TAG, "Optional IME OverlayScrim and PeekHeightScrim hooks installed.");
        } catch (Throwable error) { logOnce("Optional IME scrim adapter unavailable", error); }
    }

    private boolean chatAttached() {
        try {
            for (Node n : nodes) {
                Object node = n.ref.get();
                if (node != null && nodeAttached.getBoolean(nodeOwner.get(node))) return true;
            }
        } catch (Throwable error) { logOnce("Cannot inspect chat draw node", error); }
        return false;
    }

    private boolean imeCompatActive() {
        Activity a = activity.get();
        return imeCompat && enabled && versionOk && renderSession.isResumed() && imeVisible
                && a != null && a.hasWindowFocus() && chatAttached();
    }

    private void observeIme(Activity a) {
        View decor = a.getWindow().getDecorView();
        if (observedDecor.get() != decor) {
            detachImeObserver();
            observedDecor = new WeakReference<>(decor);
            imeListener = () -> {
                View view = observedDecor.get();
                if (view == null) return;
                boolean visible = ImeWindowCompat.isImeVisible(view);
                int bottom = ImeWindowCompat.imeBottom(view);
                if (imeVisible != visible || lastImeBottom != bottom) {
                    imeVisible = visible;
                    lastImeBottom = bottom;
                    redraw();
                    if (glass != null) glass.changed();
                    if (liquidGlassConfigured()) {
                        scrollWatchUntil = Math.max(scrollWatchUntil, SystemClock.uptimeMillis() + 260);
                        schedule();
                    }
                }
                requestImeUpdate();
            };
            decor.getViewTreeObserver().addOnGlobalLayoutListener(imeListener);
        }
        imeVisible = ImeWindowCompat.isImeVisible(decor);
        lastImeBottom = ImeWindowCompat.imeBottom(decor);
        requestImeUpdate();
    }

    private void detachImeObserver() {
        View view = observedDecor.get();
        if (view != null && imeListener != null && view.getViewTreeObserver().isAlive())
            view.getViewTreeObserver().removeOnGlobalLayoutListener(imeListener);
        observedDecor.clear(); imeListener = null;
        imeWindow.restore();
    }

    private void requestImeUpdate() {
        if (imeUpdateScheduled) return;
        imeUpdateScheduled = true;
        handler.post(() -> {
            imeUpdateScheduled = false;
            try {
                Activity a = activity.get();
                imeWindow.update(a == null ? null : a.getWindow(), imeCompatActive(), latestChatBase, speed, strength);
            } catch (Throwable error) { logOnce("Cannot extend IME backing background", error); }
        });
    }

    private Object[] adaptScaffold(io.github.libxposed.api.XposedInterface.Chain chain) throws Throwable {
        if (!versionOk || !Boolean.TRUE.equals(fold.invoke(chain.getArg(0), Boolean.FALSE, foldCallback))) return null;
        int defaults = (Integer) chain.getArg(12);
        long color = (Long) chain.getArg(5);
        // BaseScaffold (Lq0a;.b) forwards Color.Unspecified (16L, color-space bits == 16) with defaults == 0
        // whenever containerColor is defaulted; accept it alongside defaults & 32 and explicit sRGB.
        boolean useDefaultColor = (defaults & 32) != 0 || color == 16L;
        if (!useDefaultColor && (color & 63L) != 0) return null;
        Object original = chain.getArg(0);
        DrawCallback callback = callbacks.get(original);
        if (callback == null) {
            callback = new DrawCallback(original.getClass().getClassLoader());
            callbacks.put(original, callback);
        }
        callback.background = useDefaultColor ? 0 : (int) (color >>> 32);
        if (!useDefaultColor && (callback.background >>> 24) == 255) callback.base = callback.background;
        else {
            Object theme = themeColors.invoke(null, chain.getArg(10));
            long packed = themeBackground.getLong(themeGroup.get(theme));
            callback.base = (int) (packed >>> 32);
            if (useDefaultColor) callback.background = callback.base;
        }
        Object[] args = chain.getArgs().toArray();
        args[0] = appendDrawBehind(original, callback.proxy);
        args[5] = 0L;
        args[11] = ((Integer) args[11] & ~196608) | 131072;
        args[12] = defaults & ~32;
        return args;
    }

    private static Field accessible(Class<?> c, String name) throws Exception {
        Field f = c.getDeclaredField(name); f.setAccessible(true); return f;
    }
    private static boolean isMainActivity(Object obj) {
        return obj != null && obj.getClass().getName().equals("com.openai.chatgpt.MainActivity");
    }
    private boolean hasChatTag(Object element) throws Exception {
        if (!element.getClass().getName().equals("io.sentry.compose.SentryModifier$SentryTagModifierNodeElement")) return false;
        Field f = tagFields.get(element.getClass());
        if (f == null) {
            for (Field candidate : element.getClass().getDeclaredFields()) {
                if (candidate.getType() == String.class && !java.lang.reflect.Modifier.isStatic(candidate.getModifiers())) {
                    candidate.setAccessible(true); f = candidate; break;
                }
            }
            if (f == null) return false;
            tagFields.put(element.getClass(), f);
        }
        Object tag = f.get(element);
        return isFlowScreenTag(tag);
    }
    static boolean isFlowScreenTag(Object tag) {
        return CHAT_TAG.equals(tag)
                || "CodexRemoteHomeScaffoldContent".equals(tag)
                || "CodexRemoteOpenedThreadSurface".equals(tag)
                || "CodexRemotePromptComposerContent".equals(tag)
                || "CodexOnlyScreen".equals(tag)
                || "YouScreen".equals(tag)
                || "ExploreScreen".equals(tag)
                || "DiscoveryHubScreen".equals(tag)
                || "SkybridgeLauncherScreen".equals(tag)
                || "SpacesScaffold".equals(tag)
                || "SpacesHomeContent".equals(tag)
                || "SpacesHomeScreen".equals(tag)
                || "LibraryBrowserScreen".equals(tag)
                || "LibraryBrowserContent".equals(tag)
                || "ImagesTabScreen".equals(tag)
                || "ImagesTabContent".equals(tag)
                || "DiscoverScreen".equals(tag)
                || "MainScreenContent".equals(tag)
                || "ProjectListScreenContent".equals(tag)
                || "ProjectListScreen".equals(tag)
                || "PluginsDirectoryRootScaffold".equals(tag)
                || "PluginsDirectoryScreen".equals(tag)
                || "PluginsDirectoryHomeScreen".equals(tag)
                || "AppsDirectoryScreen".equals(tag)
                || "PersonalPluginListScreen".equals(tag)
                || "SkillsDirectoryHomeScreen".equals(tag)
                || "SitesHomeContent".equals(tag)
                || "SitesHomeScreen".equals(tag)
                || "RedesignedScheduledAutomationsContent".equals(tag)
                || "LegacyScheduledAutomationsContent".equals(tag)
                || "ScheduledAutomationsScreen".equals(tag)
                || "DotsCustomizeContent".equals(tag)
                || "DotsCustomizeScreen".equals(tag)
                || "MemoryCustomInstructionsScreenContent".equals(tag)
                || "DotsBrainContent".equals(tag)
                || "DotsScheduledContent".equals(tag)
                || "CalpicoRoomAppShell".equals(tag)
                || "CalpicoAppSidebarContainer".equals(tag)
                || "CalpicoRoomScreen".equals(tag)
                || "CalpicoRoomScreenContent".equals(tag)
                || "CalpicoConnectedRoom".equals(tag)
                || "BrainRoomBackdrop".equals(tag)
                || "DotsBehaviorContent".equals(tag)
                || "DotsComputerScreenContent".equals(tag)
                || "DotsConnectionsContent".equals(tag)
                || "DotsDevicesContent".equals(tag)
                || "DotsLocationContent".equals(tag)
                || "DotActivityDetailContent".equals(tag)
                || "AllChatsScreenContent".equals(tag);
    }
    void drawFlowSurface(Canvas canvas, float width, float height, int backgroundColor, Object node) {
        if (canvas == null || width <= 0f || height <= 0f) return;
        int baseColor = (backgroundColor >>> 24) == 255 ? backgroundColor : latestChatBase;
        long time = animationTime;
        dotFlowRenderer.drawAt(canvas, width, height, baseColor, backgroundColor, enabled && versionOk, speed, strength, time);
        latestChatBase = baseColor;
        trackNode(node);
        if (glass != null) glass.backdrop(dotFlowRenderer, width, height, baseColor, node, time);
        if (imeCompat && imeVisible && !imeWindow.isActive()) requestImeUpdate();
    }
    private static Object objectMethod(Object proxy, Method method, Object[] args) {
        if (method.getName().equals("equals")) return proxy == args[0];
        if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
        return "ChatGPTFlowCallback";
    }
    private final class DrawCallback {
        final FlowRenderer renderer = new FlowRenderer();
        final Object proxy;
        int background = 0xff212121;
        int base = 0xff212121;
        DrawCallback(ClassLoader loader) {
            proxy = Proxy.newProxyInstance(loader, new Class<?>[]{function1}, (self, method, args) -> {
                if (method.getDeclaringClass() == Object.class) return objectMethod(self, method, args);
                try {
                    Object scope = args[0];
                    Object params = drawParams.get(scopeDraw.get(scope));
                    Object wrapper = paramsCanvas.get(params);
                    Field nativeField = canvasFields.get(wrapper.getClass());
                    if (nativeField == null) {
                        for (Field f : wrapper.getClass().getDeclaredFields()) {
                            if (Canvas.class.isAssignableFrom(f.getType())) { f.setAccessible(true); nativeField = f; break; }
                        }
                        if (nativeField == null) throw new IllegalStateException("Missing native canvas");
                        canvasFields.put(wrapper.getClass(), nativeField);
                    }
                    Canvas canvas = (Canvas)nativeField.get(wrapper);
                    long size = paramsSize.getLong(params);
                    float width = Float.intBitsToFloat((int)(size >>> 32));
                    float height = Float.intBitsToFloat((int)size);
                    long time=animationTime;
                    renderer.drawAt(canvas, width, height, base, background, enabled && versionOk, speed, strength,time);
                    latestChatBase = base;
                    trackNode(scopeNode.get(scope));
                    if(glass!=null)glass.backdrop(renderer,width,height,base,scopeNode.get(scope),time);
                    if (imeCompat && imeVisible && !imeWindow.isActive()) requestImeUpdate();
                } catch (Throwable error) { logOnce("Cannot draw conversation flow", error); }
                return unit;
            });
        }
    }
    private void trackNode(Object node) {
        if (node == null) return;
        long now = SystemClock.uptimeMillis();
        boolean found = false;
        for (Node n : nodes) if (n.ref.get() == node) { n.drawn = now; found = true; break; }
        if (!found) nodes.add(new Node(node, now));
        schedule();
    }
    private void schedule() {
        long now = SystemClock.uptimeMillis();
        boolean staticWallpaper = FlowRenderer.isGlobalStaticWallpaperActive();
        boolean aiRim = aiRimAnimating(now);
        boolean typingBurst = typingEffectsBurstAnimating(now);
        boolean typingBreath = !typingBurst && typingEffectsAnimating(now);
        boolean interactive = liquidGlassConfigured()
                && (glassPress.animating(now) || tabBarDrag.animating(now) || hostSelectorDrag.animating(now)
                        || now < scrollWatchUntil || gravityTilt.animating(now));
        boolean fullRate = highRefreshRate && ((enabled && strength > 0 && !staticWallpaper) || liquidGlassConfigured())
                || (interactive && !performanceMode)
                || typingBurst;
        boolean pacedInteractive = (interactive && performanceMode && !highRefreshRate)
                || ((aiRim || typingBreath) && !fullRate);
        boolean slowFlow = enabled && strength > 0 && !performanceMode && !staticWallpaper;
        if (renderSession.isResumed() && versionOk && !scheduled
                && (fullRate || pacedInteractive || slowFlow)
                && (!nodes.isEmpty() || typingBurst || typingBreath || (glassFrameActive() && glass != null && glass.hasActiveSurfaces()))) {
            scheduled = true;
            try {
                Choreographer.getInstance().postFrameCallback(vsync);
            } catch (RuntimeException error) {
                scheduled = false;
            }
        }
    }
    private final Choreographer.FrameCallback vsync = new Choreographer.FrameCallback() {
        @Override public void doFrame(long frameTimeNanos) {
            scheduled = false;
            if (!renderSession.isResumed() || !versionOk) return;
            long now = SystemClock.uptimeMillis();
            boolean staticWallpaper = FlowRenderer.isGlobalStaticWallpaperActive();
            boolean aiRim = aiRimAnimating(now);
            boolean typingBurst = typingEffectsBurstAnimating(now);
            boolean typingBreath = !typingBurst && typingEffectsAnimating(now);
            boolean interactive = liquidGlassConfigured()
                    && (glassPress.animating(now) || tabBarDrag.animating(now) || hostSelectorDrag.animating(now)
                            || now < scrollWatchUntil || gravityTilt.animating(now));
            boolean flowFullRate = highRefreshRate && ((enabled && strength > 0 && !staticWallpaper) || liquidGlassConfigured())
                    || (interactive && !performanceMode);
            boolean fullRate = flowFullRate || typingBurst;
            boolean pacedInteractive = (interactive && performanceMode && !highRefreshRate)
                    || ((aiRim || typingBreath) && !fullRate);
            boolean slowFlow = enabled && strength > 0 && !performanceMode && !staticWallpaper;
            long minIntervalMs = fullRate ? 0L : pacedInteractive ? 30L : 60L;
            if (minIntervalMs > 0L && (pacedInteractive || slowFlow) && now - lastFlowFrameMs < minIntervalMs) {
                schedule();
                return;
            }
            boolean scrollMoved = glass != null && liquidGlassConfigured() && glass.pollScrollMotion();
            if (scrollMoved) {
                scrollWatchUntil = Math.max(scrollWatchUntil, now + 220);
                interactive = true;
                pacedInteractive = performanceMode && !highRefreshRate;
                flowFullRate = flowFullRate || !performanceMode;
                fullRate = flowFullRate || typingBurst;
            }
            if (!fullRate && !pacedInteractive && !slowFlow) {
                return;
            }
            animationTime = now;
            lastFlowFrameMs = now;
            boolean flowMoved = !staticWallpaper && (slowFlow || (flowFullRate && enabled && strength > 0));
            if (flowMoved) {
                redraw();
            }
            if (glass != null && (glassFrameActive() || typingBurst || typingBreath)) glass.frame(animationTime, flowMoved, scrollMoved);
            if (imeWindow.isActive()) {
                if (!imeCompatActive()) requestImeUpdate();
                else if (flowMoved) imeWindow.redraw(latestChatBase, speed, strength);
            }
            if (fullRate || pacedInteractive || slowFlow) {
                schedule();
            }
        }
    };
    private void redraw() {
        if (invalidate == null) return;
        long now = SystemClock.uptimeMillis();
        Iterator<Node> iterator = nodes.iterator();
        while (iterator.hasNext()) {
            Node n = iterator.next(); Object node = n.ref.get();
            if (node == null || !glassNodeAttached(node)) { iterator.remove(); continue; }
            try { invalidate.invoke(null, node); }
            catch (Throwable error) { iterator.remove(); logOnce("Cannot invalidate flow node", error); }
        }
    }
    private void onResume(Activity a) {
        activity = new WeakReference<>(a); renderSession.resume(a);
        animationTime=SystemClock.uptimeMillis();
        try {
            int actual = a.getPackageManager().getPackageInfo("com.openai.chatgpt", 0).versionCode;
            installedChatBuild = actual;
            // Relaxed compatibility: allow exact verified builds, structurally matching isomorphic hotfixes,
            // and runtime auto-discovered builds (with circuit-breaker safety).
            versionOk = symbols != null;
            if (symbols != null && !symbols.isAutoDiscovered() && actual != symbols.build) {
                log(4, TAG, "ChatGPT build " + actual + " matched isomorphic Compose mapping " + symbols.build + "; running in relaxed mode");
            }
            Context context = a.getApplicationContext();
            readSettings(context);
            updateGravitySensor(context);
            if (!observerRegistered) {
                context.getContentResolver().registerContentObserver(SettingsProvider.URI, false, new ContentObserver(handler) {
                    @Override public void onChange(boolean selfChange) {
                        readSettings(context);
                        updateGravitySensor(context);
                        if (renderSession.isResumed()) {
                            redraw(); schedule(); requestImeUpdate();
                            if(glass!=null)glass.changed();
                        }
                    }
                });
                observerRegistered = true;
            }
        } catch (Throwable error) { logOnce("Using default visual preferences", error); }
        // A paused Compose render node may keep its display list without drawing again.
        // Revive the retained nodes before expiry so returning to the app restarts the flow.
        long now = SystemClock.uptimeMillis();
        for (Node node : nodes) node.drawn = now;
        observeIme(a);
        recoverForeground(true);
        redraw(); schedule();
    }
    private void updateGravitySensor(Context context) {
        gravityTilt.update(context, renderSession.isResumed() && sensorTiltEnabled && liquidGlassConfigured());
    }

    private void readSettings(Context context) {
        if (!localMirrorLoaded) {
            localMirrorLoaded = true;
            loadLocalSettingsMirror(context);
        }
        Cursor cursor = null;
        boolean remoteSynced = false;
        try {
            android.net.Uri queryUri = SettingsProvider.URI;
            if (installedChatBuild > 0 && symbols != null) {
                String compatMode = symbols.isAutoDiscovered() ? "auto"
                        : (installedChatBuild == symbols.build ? "exact" : "isomorphic");
                queryUri = SettingsProvider.URI.buildUpon()
                        .appendQueryParameter("hook_build", Integer.toString(installedChatBuild))
                        .appendQueryParameter("matched_build", Integer.toString(symbols.build))
                        .appendQueryParameter("compat_mode", compatMode)
                        .build();
            }
            cursor = context.getContentResolver().query(queryUri, null, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                enabled = cursor.getInt(0) != 0;
                speed = Palette.clamp(cursor.getInt(1), 1, 100);
                strength = Palette.clamp(cursor.getInt(2), 0, 100);
                int compat = cursor.getColumnIndex("ime_compat");
                imeCompat = compat >= 0 && cursor.getInt(compat) != 0;
                int g=cursor.getColumnIndex("glass_enabled");
                frostedEnabled=g<0 || cursor.getInt(g)!=0;
                int liquid=cursor.getColumnIndex("liquid_glass");
                liquidGlassEnabled=liquid<0 || cursor.getInt(liquid)!=0;
                int blur=cursor.getColumnIndex("glass_blur");
                glassBlur=blur<0?22:Palette.clamp(cursor.getInt(blur),0,60);
                int tint=cursor.getColumnIndex("glass_tint");
                glassTint=tint<0?38:Palette.clamp(cursor.getInt(tint),0,100);
                int transparency=cursor.getColumnIndex(ComposerOptics.TRANSPARENCY_KEY);
                int refraction=cursor.getColumnIndex(ComposerOptics.REFRACTION_KEY);
                int dispersion=cursor.getColumnIndex(ComposerOptics.DISPERSION_KEY);
                int highlight=cursor.getColumnIndex(ComposerOptics.HIGHLIGHT_KEY);
                int tVal = transparency<0?ComposerOptics.DEFAULT_TRANSPARENCY:Palette.clamp(cursor.getInt(transparency),0,100);
                int rVal = refraction<0?ComposerOptics.DEFAULT_REFRACTION:Palette.clamp(cursor.getInt(refraction),0,100);
                int dVal = dispersion<0?ComposerOptics.DEFAULT_DISPERSION:Palette.clamp(cursor.getInt(dispersion),0,100);
                int hVal = highlight<0?ComposerOptics.DEFAULT_HIGHLIGHT:Palette.clamp(cursor.getInt(highlight),0,100);
                composerOptics=new ComposerOptics(tVal, rVal, dVal, hVal);
                int footer=cursor.getColumnIndex("footer_frosted");
                footerFrosted=footer<0 || cursor.getInt(footer)!=0;
                int highRefresh=cursor.getColumnIndex(HIGH_REFRESH_KEY);
                highRefreshRate=highRefresh>=0 && cursor.getInt(highRefresh)!=0;
                int perf=cursor.getColumnIndex(PERFORMANCE_MODE_KEY);
                performanceMode=!highRefreshRate && (perf<0 || cursor.getInt(perf)!=0);
                int sensor=cursor.getColumnIndex(GravityTilt.PREF_KEY);
                sensorTiltEnabled=sensor>=0 && cursor.getInt(sensor)!=0;
                int modeCol=cursor.getColumnIndex(Palette.BG_MODE_KEY);
                bgMode=modeCol<0?Palette.BG_MODE_FLOW:Palette.normalizeBgMode(cursor.getString(modeCol));
                int themeCol=cursor.getColumnIndex(Palette.FLOW_THEME_KEY);
                flowTheme=themeCol<0?Palette.THEME_AURORA:Palette.normalizeTheme(cursor.getString(themeCol));
                int wBlurCol=cursor.getColumnIndex(Palette.WALLPAPER_BLUR_KEY);
                wallpaperBlur=wBlurCol<0?Palette.DEFAULT_WALLPAPER_BLUR:Palette.clamp(cursor.getInt(wBlurCol),0,25);
                int wVeilCol=cursor.getColumnIndex(Palette.WALLPAPER_VEIL_KEY);
                wallpaperVeil=wVeilCol<0?Palette.DEFAULT_WALLPAPER_VEIL:Palette.clamp(cursor.getInt(wVeilCol),0,70);
                int wVerCol=cursor.getColumnIndex(Palette.WALLPAPER_VERSION_KEY);
                wallpaperVersion=wVerCol<0?0L:cursor.getLong(wVerCol);
                int bubbleCol=cursor.getColumnIndex(SettingsProvider.BUBBLE_GLASS_KEY);
                bubbleGlassEnabled=bubbleCol<0 || cursor.getInt(bubbleCol)!=0;
                int codeCol=cursor.getColumnIndex(SettingsProvider.CODE_BLOCK_GLASS_KEY);
                codeBlockGlassEnabled=codeCol<0 || cursor.getInt(codeCol)!=0;
                int rimCol=cursor.getColumnIndex(SettingsProvider.AI_THINKING_RIM_KEY);
                aiThinkingRimEnabled=rimCol<0 || cursor.getInt(rimCol)!=0;
                int typingCol=cursor.getColumnIndex(SettingsProvider.TYPING_EFFECTS_KEY);
                typingEffectsEnabled=typingCol<0 || cursor.getInt(typingCol)!=0;
                remoteSynced = true;
                saveLocalSettingsMirror(context, tVal, rVal, dVal, hVal);
            }
        } catch (Throwable error) { logOnce("Settings provider unavailable; using cached preferences", error); }
        finally { if (cursor != null) cursor.close(); }

        if (!liquidGlassEnabled) {
            glassPress.reset();
            tabBarDrag.reset();
            hostSelectorDrag.reset();
            gravityTilt.stop();
        }
        if (!typingEffectsEnabled && glass != null) {
            glass.resetTypingEffects();
        }
        if (!aiThinkingRimEnabled) {
            aiActiveUntil = 0L;
            aiStartedAt = 0L;
        }
        syncBackgroundVisuals(context, remoteSynced);
    }

    private void loadLocalSettingsMirror(Context context) {
        if (context == null) return;
        try {
            android.content.SharedPreferences m = context.getSharedPreferences(LOCAL_MIRROR_PREFS, Context.MODE_PRIVATE);
            if (!m.getBoolean("has_snapshot", false)) return;
            enabled = m.getBoolean("enabled", true);
            speed = Palette.clamp(m.getInt("speed", 55), 1, 100);
            strength = Palette.clamp(m.getInt("strength", 70), 0, 100);
            imeCompat = m.getBoolean("ime_compat", false);
            frostedEnabled = m.getBoolean("glass_enabled", true);
            liquidGlassEnabled = m.getBoolean("liquid_glass", true);
            glassBlur = Palette.clamp(m.getInt("glass_blur", 22), 0, 60);
            glassTint = Palette.clamp(m.getInt("glass_tint", 38), 0, 100);
            composerOptics = new ComposerOptics(
                    Palette.clamp(m.getInt(ComposerOptics.TRANSPARENCY_KEY, ComposerOptics.DEFAULT_TRANSPARENCY), 0, 100),
                    Palette.clamp(m.getInt(ComposerOptics.REFRACTION_KEY, ComposerOptics.DEFAULT_REFRACTION), 0, 100),
                    Palette.clamp(m.getInt(ComposerOptics.DISPERSION_KEY, ComposerOptics.DEFAULT_DISPERSION), 0, 100),
                    Palette.clamp(m.getInt(ComposerOptics.HIGHLIGHT_KEY, ComposerOptics.DEFAULT_HIGHLIGHT), 0, 100));
            footerFrosted = m.getBoolean("footer_frosted", true);
            highRefreshRate = m.getBoolean(HIGH_REFRESH_KEY, false);
            performanceMode = !highRefreshRate && m.getBoolean(PERFORMANCE_MODE_KEY, true);
            sensorTiltEnabled = m.getBoolean(GravityTilt.PREF_KEY, false);
            bgMode = Palette.normalizeBgMode(m.getString(Palette.BG_MODE_KEY, Palette.BG_MODE_FLOW));
            flowTheme = Palette.normalizeTheme(m.getString(Palette.FLOW_THEME_KEY, Palette.THEME_AURORA));
            wallpaperBlur = Palette.clamp(m.getInt(Palette.WALLPAPER_BLUR_KEY, Palette.DEFAULT_WALLPAPER_BLUR), 0, 25);
            wallpaperVeil = Palette.clamp(m.getInt(Palette.WALLPAPER_VEIL_KEY, Palette.DEFAULT_WALLPAPER_VEIL), 0, 70);
            wallpaperVersion = m.getLong(Palette.WALLPAPER_VERSION_KEY, 0L);
            bubbleGlassEnabled = m.getBoolean(SettingsProvider.BUBBLE_GLASS_KEY, true);
            codeBlockGlassEnabled = m.getBoolean(SettingsProvider.CODE_BLOCK_GLASS_KEY, true);
            aiThinkingRimEnabled = m.getBoolean(SettingsProvider.AI_THINKING_RIM_KEY, true);
            typingEffectsEnabled = m.getBoolean(SettingsProvider.TYPING_EFFECTS_KEY, true);
        } catch (Throwable ignored) {
        }
    }

    private void saveLocalSettingsMirror(Context context, int tVal, int rVal, int dVal, int hVal) {
        if (context == null) return;
        try {
            context.getSharedPreferences(LOCAL_MIRROR_PREFS, Context.MODE_PRIVATE).edit()
                    .putBoolean("has_snapshot", true)
                    .putBoolean("enabled", enabled)
                    .putInt("speed", speed)
                    .putInt("strength", strength)
                    .putBoolean("ime_compat", imeCompat)
                    .putBoolean("glass_enabled", frostedEnabled)
                    .putBoolean("liquid_glass", liquidGlassEnabled)
                    .putInt("glass_blur", glassBlur)
                    .putInt("glass_tint", glassTint)
                    .putInt(ComposerOptics.TRANSPARENCY_KEY, tVal)
                    .putInt(ComposerOptics.REFRACTION_KEY, rVal)
                    .putInt(ComposerOptics.DISPERSION_KEY, dVal)
                    .putInt(ComposerOptics.HIGHLIGHT_KEY, hVal)
                    .putBoolean("footer_frosted", footerFrosted)
                    .putBoolean(HIGH_REFRESH_KEY, highRefreshRate)
                    .putBoolean(PERFORMANCE_MODE_KEY, performanceMode)
                    .putBoolean(GravityTilt.PREF_KEY, sensorTiltEnabled)
                    .putString(Palette.BG_MODE_KEY, bgMode)
                    .putString(Palette.FLOW_THEME_KEY, flowTheme)
                    .putInt(Palette.WALLPAPER_BLUR_KEY, wallpaperBlur)
                    .putInt(Palette.WALLPAPER_VEIL_KEY, wallpaperVeil)
                    .putLong(Palette.WALLPAPER_VERSION_KEY, wallpaperVersion)
                    .putBoolean(SettingsProvider.BUBBLE_GLASS_KEY, bubbleGlassEnabled)
                    .putBoolean(SettingsProvider.CODE_BLOCK_GLASS_KEY, codeBlockGlassEnabled)
                    .putBoolean(SettingsProvider.AI_THINKING_RIM_KEY, aiThinkingRimEnabled)
                    .putBoolean(SettingsProvider.TYPING_EFFECTS_KEY, typingEffectsEnabled)
                    .apply();
        } catch (Throwable ignored) {
        }
    }

    private void syncBackgroundVisuals(Context context, boolean remoteSynced) {
        int[] accents = Palette.BG_MODE_MATERIAL_YOU.equals(bgMode) ? Palette.readSystemAccents(context) : null;
        if (!Palette.BG_MODE_WALLPAPER.equals(bgMode) || wallpaperVersion <= 0L) {
            cachedWallpaper = null;
            loadedWallpaperVersion = -1L;
            loadedWallpaperBlur = -1;
            FlowRenderer.configureGlobalStyle(bgMode, flowTheme, accents, null, wallpaperVeil);
            if (remoteSynced && wallpaperVersion <= 0L) {
                WallpaperStore.clearHostCache(context);
            }
            return;
        }
        FlowRenderer.configureGlobalStyle(bgMode, flowTheme, null, cachedWallpaper, wallpaperVeil);
        if (loadedWallpaperVersion == wallpaperVersion && loadedWallpaperBlur == wallpaperBlur && cachedWallpaper != null) {
            return;
        }
        if (!wallpaperLoading.compareAndSet(false, true)) return;
        final long targetVersion = wallpaperVersion;
        final int targetBlur = wallpaperBlur;
        final Context appContext = context.getApplicationContext();
        new Thread(() -> {
            WallpaperStore.HostLoadResult result = null;
            try {
                result = WallpaperStore.loadHostPrepared(appContext, targetVersion, targetBlur);
            } finally {
                wallpaperLoading.set(false);
            }
            final WallpaperStore.HostLoadResult loaded = result;
            handler.post(() -> {
                if (Palette.BG_MODE_WALLPAPER.equals(bgMode) && wallpaperVersion == targetVersion && wallpaperBlur == targetBlur) {
                    if (loaded != null && loaded.bitmap != null) {
                        cachedWallpaper = loaded.bitmap;
                        loadedWallpaperVersion = loaded.syncedExact ? targetVersion : loaded.resolvedVersion;
                        loadedWallpaperBlur = targetBlur;
                        FlowRenderer.configureGlobalStyle(bgMode, flowTheme, null, loaded.bitmap, wallpaperVeil);
                        if (renderSession.isResumed()) {
                            redraw();
                            if (glass != null) glass.changed();
                            schedule();
                        }
                    }
                } else if (Palette.BG_MODE_WALLPAPER.equals(bgMode)
                        && (wallpaperVersion != targetVersion || wallpaperBlur != targetBlur)) {
                    syncBackgroundVisuals(appContext, remoteSynced);
                }
            });
        }, "flow-wallpaper-loader").start();
    }
    private void logOnce(String message, Throwable error) {
        if (errorsLogged.add(message)) log(6, TAG, message, error);
    }

    void glassHook(Method method,io.github.libxposed.api.XposedInterface.Hooker callback) { hook(method).intercept(callback); }
    Object appendDrawBehind(Object original, Object callback) throws ReflectiveOperationException {
        return drawBehind.append(original, callback);
    }
    void glassDeopt(Method method) { deoptimize(method); }
    void glassError(String message,Throwable error) { logOnce(message,error); }
    boolean flowVisualsEnabled() { return enabled && versionOk; }
    boolean frostedConfigured() { return renderSession.visualsAllowed(enabled,frostedEnabled,versionOk); }
    boolean liquidGlassConfigured() {
        return android.os.Build.VERSION.SDK_INT >= 33
                && renderSession.featureAllowed(liquidGlassEnabled,versionOk);
    }
    boolean glassConfigured() { return frostedConfigured() || liquidGlassConfigured(); }
    GlassPress glassPress() { return glassPress; }
    TabBarDragState tabBarDrag() { return tabBarDrag; }
    TabBarDragState hostSelectorDrag() { return hostSelectorDrag; }
    GravityTilt gravityTilt() { return gravityTilt; }
    boolean performanceMode() { return performanceMode; }
    boolean bubbleGlassEnabled() { return bubbleGlassEnabled; }
    boolean codeBlockGlassEnabled() { return codeBlockGlassEnabled; }
    boolean aiThinkingRimEnabled() { return aiThinkingRimEnabled; }
    boolean typingEffectsEnabled() { return renderSession.featureAllowed(typingEffectsEnabled, versionOk); }
    boolean typingEffectsBurstAnimating(long now) {
        return typingEffectsEnabled() && glass != null && glass.typingBurstAnimating(now);
    }
    boolean typingEffectsAnimating(long now) {
        return typingEffectsEnabled() && glass != null && glass.typingAnimating(now);
    }
    void noteAiActivity(long now) {
        if (!aiThinkingRimEnabled || !liquidGlassConfigured()) return;
        if (aiRimAlpha(now) <= 0.005f) {
            aiStartedAt = now;
        }
        aiActiveUntil = Math.max(aiActiveUntil, now + 750L);
        schedule();
    }
    float aiRimAlpha(long now) {
        if (!aiThinkingRimEnabled || aiActiveUntil <= 0L) return 0f;
        if (now < aiActiveUntil) {
            float fadeIn = aiStartedAt > 0L ? Math.min(1f, Math.max(0f, (now - aiStartedAt) / 260f)) : 1f;
            return fadeIn * (2f - fadeIn);
        }
        long elapsed = now - aiActiveUntil;
        if (elapsed >= 420L) {
            aiActiveUntil = 0L;
            aiStartedAt = 0L;
            return 0f;
        }
        float u = 1f - elapsed / 420f;
        return u * u;
    }
    boolean aiRimAnimating(long now) {
        return aiThinkingRimEnabled && liquidGlassConfigured()
                && glass != null && glass.composerAttached() && aiRimAlpha(now) > 0.005f;
    }
    boolean isActiveDrag() {
        return tabBarDrag.isDragging() || hostSelectorDrag.isDragging();
    }
    void postMain(Runnable task) {
        if (task != null) handler.post(task);
    }
    boolean isAutoDiscoveredBuild() { return symbols != null && symbols.isAutoDiscovered(); }
    boolean footerFrostedConfigured(){return renderSession.visualsAllowed(enabled,footerFrosted,versionOk);}
    boolean glassFrameActive(){return glassConfigured() || footerFrostedConfigured();}
    boolean glassCollecting() {
        return renderSession.featureAllowed(enabled || frostedEnabled || liquidGlassEnabled || footerFrosted || typingEffectsEnabled, versionOk);
    }
    boolean glassBottomScrimActive(){return glassCollecting() && chatAttached();}
    boolean glassSceneActive() {
        Activity a=activity.get();
        return glassConfigured() && a!=null && chatAttached();
    }
    boolean glassNodeAttached(Object node){
        if (node == null) return false;
        if (nodeOwner == null || nodeAttached == null) return true;
        try{return nodeAttached.getBoolean(nodeOwner.get(node));}
        catch(Throwable ignored){return false;}
    }
    void glassWake(){schedule();}
    android.view.Window glassWindow() {
        Activity current = activity.get();
        return current == null ? null : current.getWindow();
    }
    int glassSpeed() { return speed; }
    int glassStrength() { return strength; }
    int glassBlur() { return glassBlur; }
    int glassTint() { return glassTint; }
    ComposerOptics composerOptics() { return composerOptics; }
    int glassTheme(Object composer)throws Exception{
        Object theme=themeColors.invoke(null,composer);
        return (int)(themeBackground.getLong(themeGroup.get(theme))>>>32);
    }
    float glassDensity() { Activity a=activity.get();return a==null?1:a.getResources().getDisplayMetrics().density; }
}
