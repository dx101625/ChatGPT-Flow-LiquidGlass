package app.chatgpt.flow;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Path;
import android.view.View;
import android.view.ViewParent;
import android.widget.PopupWindow;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.ColorDrawable;
import android.os.SystemClock;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;

/** Adapter for the supported ChatGPT drawing bridges. */
final class GlassHooks {
    private static final int ROLE_MASK = 0xff;
    private static final int ATTACHMENT_HOST = 1 << 8;
    private static final int POPUP_CARD = 1 << 9;
    private static final int COMPOSER_HOST = 1 << 10;
    private static final int SIDEBAR_HOST = 1 << 11;
    private static final int SETTINGS_HOST = 1 << 12;
    private static final int TAB_BAR_HOST = 1 << 13;
    private static final int TAB_BAR_CONTENT = 1 << 14;
    private static final int CODEX_TOP_BAR = 1 << 15;
    private static final int CODEX_HOME_HOST = 1 << 16;
    private static final int CODEX_HOST_SELECTOR = 1 << 17;
    private static final int SIMPLE_DOT_HOST = 1 << 18;
    private static final int IMAGES_TAB_HOST = 1 << 19;
    private static final int DOT_ROOM_HOST = 1 << 20;
    private static final int SEARCH_BAR_HOST = 1 << 21;
    private static final int AI_THINKING_HOST = 1 << 22;
    private static final int AI_STREAMING_TEXT_HOST = 1 << 23;
    private static final int WAVEFORM_HOST = 1 << 24;
    private final FlowModule module;
    private final ClassLoader loader;
    private final ComposeSymbols symbols;
    private final ThreadLocal<Context> current=new ThreadLocal<>();
    private final ThreadLocal<Boolean> buildingModeRow=new ThreadLocal<>();
    private final ThreadLocal<Boolean> buildingConversationFooter=new ThreadLocal<>();
    private final ThreadLocal<Boolean> buildingTopBar=new ThreadLocal<>();
    private final ThreadLocal<Boolean> buildingSettingsHeader=new ThreadLocal<>();
    private final ThreadLocal<Boolean> buildingSettingsSearch=new ThreadLocal<>();
    private final ThreadLocal<Integer> buildingSidebarEdge=new ThreadLocal<>();
    private final ThreadLocal<Boolean> buildingPopupMenuItem=new ThreadLocal<>();
    private final FooterGradientRegistry footerGradients=new FooterGradientRegistry();
    private final FooterGradientRegistry topGradients=new FooterGradientRegistry();
    private final FooterGradientRegistry settingsGradients=new FooterGradientRegistry();
    private final FooterGradientRegistry sidebarGradients=new FooterGradientRegistry();
    private static final class CachedKind {
        final Object chain;
        final int kind;
        final boolean sidebar;
        final boolean inSettings;
        final boolean inTabBar;
        final boolean inTabBarContent;
        final boolean inCodexTopBar;
        final boolean inCodexHome;
        final boolean inCodexHostSelector;
        final boolean inSimpleDot;
        final boolean inImagesTab;
        final boolean inDotRoom;
        final boolean inSearchBar;
        final boolean inAiThinking;
        final boolean inAiStreamingText;
        final boolean inWaveform;
        final boolean inPopupCard;
        CachedKind(Object chain, int kind, boolean sidebar, boolean inSettings,
                   boolean inTabBar, boolean inTabBarContent, boolean inCodexTopBar,
                   boolean inCodexHome, boolean inCodexHostSelector,
                   boolean inSimpleDot, boolean inImagesTab, boolean inDotRoom, boolean inSearchBar,
                   boolean inAiThinking, boolean inAiStreamingText, boolean inWaveform, boolean inPopupCard) {
            this.chain = chain;
            this.kind = kind;
            this.sidebar = sidebar;
            this.inSettings = inSettings;
            this.inTabBar = inTabBar;
            this.inTabBarContent = inTabBarContent;
            this.inCodexTopBar = inCodexTopBar;
            this.inCodexHome = inCodexHome;
            this.inCodexHostSelector = inCodexHostSelector;
            this.inSimpleDot = inSimpleDot;
            this.inImagesTab = inImagesTab;
            this.inDotRoom = inDotRoom;
            this.inSearchBar = inSearchBar;
            this.inAiThinking = inAiThinking;
            this.inAiStreamingText = inAiStreamingText;
            this.inWaveform = inWaveform;
            this.inPopupCard = inPopupCard;
        }
    }
    private static final class CachedRadii {
        final Object chain;
        final float w, h;
        final float[] radii;
        CachedRadii(Object chain, float w, float h, float[] radii) {
            this.chain = chain;
            this.w = w;
            this.h = h;
            this.radii = radii;
        }
    }
    private static final class CachedTabBarPill {
        final Object chain;
        final boolean hasPill;
        CachedTabBarPill(Object chain, boolean hasPill) {
            this.chain = chain;
            this.hasPill = hasPill;
        }
    }
    private static final class CachedShadow {
        final Object chain;
        final int w, h;
        final boolean clear;
        CachedShadow(Object chain, int w, int h, boolean clear) {
            this.chain = chain; this.w = w; this.h = h; this.clear = clear;
        }
    }
    private final Map<Object,FooterFrostedRenderer> footerMaterials=new WeakHashMap<>();
    private final Map<Object,CachedKind> kinds=new WeakHashMap<>();
    private final Map<Object,CachedShadow> shadowDecisions=new WeakHashMap<>();
    private final Map<Object,CachedRadii> pathRadiiCache=new WeakHashMap<>();
    private final Map<Object,CachedTabBarPill> tabBarPillCache=new WeakHashMap<>();
    private final GlassRenderer controlMaterial=new GlassRenderer();
    private final SceneBackdrop sceneBackdrop;
    private final WindowBackdrop windowBackdrop=new WindowBackdrop();
    private final Map<Object,float[]> composerLenses=new WeakHashMap<>();
    private final Map<Object,float[]> panelLenses=new WeakHashMap<>();
    private final android.graphics.Region pathRegion = new android.graphics.Region();
    private final android.graphics.Region clipRegion = new android.graphics.Region();
    private final float[] tempRadii = new float[4];
    private final float[] tempClipRadii = new float[4];
    private final android.graphics.Rect tempOutlineRect = new android.graphics.Rect();
    private final RectF tempOutlinePathRect = new RectF();
    private Field graphicsLayerOutlineField;
    private Field[] graphicsLayerPathFields;
    private Field androidPathNativeField;
    private Field coordinatorOwnedLayerField;
    private Field layerOwnerGraphicsLayerField;
    private Field[] coordinatorGraphicsLayerFields;
    private Field[] coordinatorLinkFields;
    private Class<?> graphicsLayerType;
    private Class<?> layerOwnerType;
    private final RectF tempDrawRect = new RectF();
    private final RectF tempPathRect = new RectF();
    private final RectF tempDropletRect = new RectF();
    private final int[] tempScreen = new int[2];
    private final float[] tempPos = new float[2];
    private final Context tempShadowScope = new Context();
    private final ArrayList<WeakReference<Object>> scrollStates=new ArrayList<>();
    private Method scrollStart, scrollEnd;
    private float lastScrollSignature = Float.NaN;
    private boolean pendingScrollMoved;
    private final Map<Object,long[]> composerShadowColors=new WeakHashMap<>();
    private Method ambientShadow, spotShadow;
    private boolean loggedComposerShadow;
    private final Map<Object,Object> tagCallbacks=new WeakHashMap<>();
    private final Map<Object,Boolean> liveSceneNodes=new WeakHashMap<>();
    private final ArrayList<WeakReference<Object>> live=new ArrayList<>();
    private final Field nativeCanvas,nativePaint,layout,layoutOwner,modifiers,scopeDraw,scopeNode,drawParams,paramsCanvas,paramsSize;
    private final Method parent,position,nodeCoordinator,fold,invalidate,paintBlendMode;
    private final Method layoutChildren,layoutOuterCoordinator,coordinatorSize;
    private final Object inspectTags,inspectChatRoot,inspectBottomScrim,inspectSettingsScope,inspectTabBarPill,inspectSpacer,unit;
    private final Class<?> function1,function2,tabBarPillElementClass;
    private final boolean autoMode;
    private final Paint restingPillFill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint restingPillStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF restingPillInset = new RectF();
    private final float[] tempSidebarBounds = new float[2];
    private final float[] tempSlotLefts = new float[8];
    private final float[] tempSlotRights = new float[8];
    private WeakReference<Object> tabSlotCacheNodeRef = new WeakReference<>(null);
    private float tabSlotCacheX = Float.NaN, tabSlotCacheW = Float.NaN;
    private WeakReference<Object> hostSlotCacheNodeRef = new WeakReference<>(null);
    private float hostSlotCacheX = Float.NaN, hostSlotCacheW = Float.NaN;
    private Object selectedConversationCallback;
    private Field tagField;
    private FlowRenderer backdrop;
    private float viewportWidth,viewportHeight,originX,originY;
    private int base=0xff212121;
    private long frameTime;
    private float selectorX = Float.NaN, selectorTilt;
    private long selectorMovedAt;
    private WeakReference<Object> hostSelectorNodeRef = new WeakReference<>(null);
    private WeakReference<Object> tabBarPillNodeRef = new WeakReference<>(null);
    private WeakReference<Object> composerNodeRef = new WeakReference<>(null);
    private WeakReference<Object> pressedNodeRef = new WeakReference<>(null);
    private final RectF lastComposerScreenBounds = new RectF();
    private WeakReference<Object> sidebarNodeRef = new WeakReference<>(null);
    private WeakReference<Object> sidebarCoordRef = new WeakReference<>(null);
    private WeakReference<View> backdropViewRef = new WeakReference<>(null);
    private final ComposerTypingEffects typingEffects = new ComposerTypingEffects();
    private WeakReference<Object> typingTextNodeRef = new WeakReference<>(null);
    private WeakReference<Object> typingOverlayNodeRef = new WeakReference<>(null);
    private WeakReference<Object> typingOverlayCoordRef = new WeakReference<>(null);
    private final ThreadLocal<Integer> typingDrawDepth = new ThreadLocal<>();
    private final ThreadLocal<Boolean> jellyReentering = new ThreadLocal<>();
    private final android.graphics.Matrix tempCursorMatrix = new android.graphics.Matrix();
    private final android.graphics.Matrix tempEntryInvMatrix = new android.graphics.Matrix();
    private final android.graphics.Matrix tempOverlayCurMatrix = new android.graphics.Matrix();
    private final android.graphics.Matrix tempOverlayInvMatrix = new android.graphics.Matrix();
    private final android.graphics.Matrix tempJellyNodeToLayout = new android.graphics.Matrix();
    private final android.graphics.Matrix tempJellyCurMatrix = new android.graphics.Matrix();
    private final android.graphics.Matrix tempJellyCurInv = new android.graphics.Matrix();
    private final android.graphics.Matrix[] typingEntryMatrixPool = new android.graphics.Matrix[8];
    private final float[] tempCursorPts = new float[4];
    private final float[] tempScrollOrigin = new float[2];
    private boolean layoutScrollTracked;
    private float lastLayoutScrollX, lastLayoutScrollY;
    private boolean textSignatureTracked;
    private boolean layoutDrewSinceLastCursor;
    private int lastTextLen;
    private int lastTextHash;
    private int lastTextEditDelta;
    private long lastTextEditSeq;
    private long lastCursorConsumedTextEditSeq;
    private float lastCursorNodeWidth;
    private float lastCursorNodeHeight;
    private boolean cursorNodeMetricsTracked;
    private final Map<Object, Boolean> nonTextCursorNodes = new WeakHashMap<>();
    private final Map<Object, Float> streamingTextHeights = new WeakHashMap<>();
    private final Paint aiRimOuterPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint aiRimInnerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final android.graphics.Matrix aiRimMatrix = new android.graphics.Matrix();
    private final RectF aiRimRect = new RectF();
    private android.graphics.SweepGradient aiRimShader;
    private float aiRimCenterX = Float.NaN, aiRimCenterY = Float.NaN;
    private static final int[] AI_RIM_COLORS = {
            0xff4da6ff, 0xff8b5cf6, 0xffec4899, 0xffff8a4c, 0xff22d3ee, 0xff4da6ff
    };
    private static final float[] AI_RIM_STOPS = {0f, 0.22f, 0.46f, 0.68f, 0.86f, 1f};
    private boolean liveRefreshPending;
    private final Runnable liveRefreshTask = () -> {
        liveRefreshPending = false;
        invalidateNodes(false);
    };
    private float sidebarSurfaceWidth;
    private final Map<PopupWindow,NativePopup> popups=new WeakHashMap<>();

    private static final class NativePopup {
        final WeakReference<PopupWindow> window;
        final WeakReference<View> content;
        final Drawable original;
        PopupGlassDrawable material;
        Drawable rootOriginal,clearMarker;
        int left,top,right,bottom;
        boolean rootCleared;
        boolean applied;
        NativePopup(PopupWindow w){window=new WeakReference<>(w);content=new WeakReference<>(w.getContentView());original=w.getBackground();}
    }

    private static final class Context {
        Object node,coordinator,graphicsLayer;
        float width,height,x,y;
        int kind=-1;
        boolean sidebar;
        boolean inSettings;
        boolean inTabBar;
        boolean inTabBarContent;
        boolean inCodexTopBar;
        boolean inCodexHome;
        boolean inCodexHostSelector;
        boolean inSimpleDot;
        boolean inImagesTab;
        boolean inDotRoom;
        boolean inSearchBar;
        boolean inAiThinking;
        boolean inAiStreamingText;
        boolean inWaveform;
        boolean inPopupCard;
        Context previous;
        RectF injected;
        RectF composerPainted;
        android.graphics.Matrix typingEntryMatrix;
        boolean cursorCapturedInDraw;
        int typingDotCount;
        int typingCursorHitCount;
    }
    GlassHooks(FlowModule module,ClassLoader loader,ComposeSymbols symbols) throws Exception {
        this.module=module;this.loader=loader;this.symbols=symbols;
        this.autoMode=symbols.isAutoDiscovered();
        Class<?> modifier=symbols.type("g5i0");
        Class<?> bridge=symbols.type("pib0");
        Class<?> wrapper=symbols.type("ol2");
        Class<?> paint=symbols.type("ew2");
        Class<?> coordinator=symbols.type("qwj0");
        Class<?> layoutNode=symbols.type("androidx.compose.ui.node.LayoutNode");
        function1=symbols.type("kotlin.jvm.functions.Function1");
        function2=symbols.type("kotlin.jvm.functions.Function2");
        unit=autoMode?null:symbols.type("k771").getField("a").get(null);
        nativeCanvas=symbols.field("ol2","a");
        Class<?> paintImpl=symbols.hasAlias("ew2_impl","")?symbols.type("ew2_impl"):paint;
        nativePaint=field(paintImpl,symbols.hasAlias("ew2.a","")?symbols.field("ew2","a").getName():"a");
        paintBlendMode=Paint.class.getMethod("getBlendMode");
        layout=symbols.field("qwj0","u"); modifiers=symbols.field("androidx.compose.ui.node.LayoutNode","N1");
        layoutOwner=symbols.field("androidx.compose.ui.node.LayoutNode","o");
        parent=symbols.hasAlias("androidx.compose.ui.node.LayoutNode","F")
                ?symbols.method("androidx.compose.ui.node.LayoutNode","F")
                :layoutNode.getDeclaredMethod("F");
        parent.setAccessible(true);
        Method posMethod=null;
        if(!autoMode || symbols.hasAlias("qwj0","R")){
            try{posMethod=symbols.method("qwj0","R",long.class);posMethod.setAccessible(true);}
            catch(ReflectiveOperationException ignored){}
        }
        position=posMethod;
        Method ncMethod=null;
        if(!autoMode){
            ncMethod=symbols.method("kha0","a0",symbols.type("y6x"),int.class);
            ncMethod.setAccessible(true);
        }
        nodeCoordinator=ncMethod;
        fold=symbols.hasAlias("g5i0","a")
                ?symbols.method("g5i0","a",Object.class,function2)
                :modifier.getMethod("a",Object.class,function2);
        fold.setAccessible(true);
        Method invMethod=null;
        if(!autoMode){
            invMethod=symbols.method("bl7","F",symbols.type("b600"));
            invMethod.setAccessible(true);
        }
        invalidate=invMethod;
        Method lcMethod=null, locMethod=null, csMethod=null;
        try{
            lcMethod=layoutNode.getDeclaredMethod("getChildren$androidx_compose_ui_ui");
            lcMethod.setAccessible(true);
        }catch(ReflectiveOperationException ignored){}
        try{
            locMethod=layoutNode.getDeclaredMethod("getOuterCoordinator$androidx_compose_ui_ui");
            locMethod.setAccessible(true);
        }catch(ReflectiveOperationException ignored){}
        try{
            csMethod=coordinator.getDeclaredMethod("e");
            csMethod.setAccessible(true);
        }catch(ReflectiveOperationException ignored){}
        layoutChildren=lcMethod;
        layoutOuterCoordinator=locMethod;
        coordinatorSize=csMethod;
        inspectSpacer=Proxy.newProxyInstance(loader,new Class<?>[]{function2},(proxy,method,args)->{
            if(method.getDeclaringClass()==Object.class)return objectMethod(proxy,method,args);
            if(Boolean.TRUE.equals(args[0]))return true;
            Object element=args[1];
            if(!element.getClass().getName().equals("io.sentry.compose.SentryModifier$SentryTagModifierNodeElement"))return false;
            if(tagField==null)tagField=field(element.getClass(),"tag");
            return "Spacer".equals(tagField.get(element));
        });
        scopeDraw=symbols.field("pib0","a");scopeNode=symbols.field("pib0","b");
        drawParams=symbols.field("akf","a");paramsSize=symbols.field("yjf","d");
        paramsCanvas=symbols.field("yjf","c");
        inspectTags=Proxy.newProxyInstance(loader,new Class<?>[]{function2},(proxy,method,args)->{
            if(method.getDeclaringClass()==Object.class)return objectMethod(proxy,method,args);
            int result=(Integer)args[0];Object element=args[1];
            if(element.getClass().getName().equals("io.sentry.compose.SentryModifier$SentryTagModifierNodeElement")){
                if(tagField==null)tagField=field(element.getClass(),"tag");
                String tag = (String) tagField.get(element);
                int flags = result & ~ROLE_MASK;
                if ("ComposerCameraMenuImpl".equals(tag)) flags |= ATTACHMENT_HOST;
                if ("PopupMenuCard".equals(tag)) flags |= POPUP_CARD;
                if ("Composer".equals(tag)) flags |= COMPOSER_HOST;
                if ("FlowSidebarMaterialSurface".equals(tag) || "ConversationSidebar".equals(tag)
                        || "ConversationSidebarContent".equals(tag)
                        || "ModalDrawerSheet".equals(tag) || "DrawerSheet".equals(tag)
                        || "DrawerContent".equals(tag) || "DrawerSurface".equals(tag)
                        || (tag != null && tag.startsWith("Sidebar")
                                && !tag.equals("SidebarLayout")
                                && !tag.equals("SidebarContentWithTabBar")
                                && !tag.equals("SidebarContentWithEffects"))) {
                    flags |= SIDEBAR_HOST;
                }
                if ("MainTabBarHost".equals(tag)) {
                    flags |= TAB_BAR_HOST;
                }
                if ("MainTabBar".equals(tag) || "MainTabBarContent".equals(tag) || "MainTabBarLayout".equals(tag)) {
                    flags |= TAB_BAR_HOST | TAB_BAR_CONTENT;
                }
                if (tag != null && (tag.endsWith("TopBar") || tag.endsWith("TopAppBar")
                        || tag.endsWith("TopBarContent")
                        || "CodexRemoteFloatingTopChrome".equals(tag) || "CodexRemoteTopChromeLayout".equals(tag)
                        || "ExploreBar".equals(tag)
                        || "SpacesHeader".equals(tag) || "LibraryAllHeader".equals(tag))) {
                    flags |= CODEX_TOP_BAR;
                }
                if ("CodexRemoteHomeScaffold".equals(tag) || "CodexRemoteHomeScaffoldContent".equals(tag)
                        || "CodexRemoteOverviewContent".equals(tag) || "CodexRemotePageStackContent".equals(tag)
                        || "CodexRemoteThreadListSurface".equals(tag)
                        || "RemoteNativeHome".equals(tag) || "CodexHomeRouteScreen".equals(tag)
                        || "CodexRemoteProjectThreadsScreen".equals(tag)) {
                    flags |= CODEX_HOME_HOST;
                }
                if (GlassPolicy.slidingPillRowTag(tag)) {
                    flags |= CODEX_HOST_SELECTOR;
                }
                if ("SimpleDotSurface".equals(tag) || "SimpleDotConversation".equals(tag)
                        || "SimpleDotAssistantLayout".equals(tag)) {
                    flags |= SIMPLE_DOT_HOST | DOT_ROOM_HOST;
                }
                if ("SimpleDotControl".equals(tag) || "DotAssistantThreadHeaderContent".equals(tag)
                        || "DotAssistantAvatarContent".equals(tag) || "DotAssistantStageContent".equals(tag)) {
                    flags |= DOT_ROOM_HOST;
                }
                if ("ImagesTabScreen".equals(tag) || "ImagesTabContent".equals(tag)) {
                    flags |= IMAGES_TAB_HOST;
                }
                if ("CalpicoAppSidebarContainer".equals(tag)
                        || "CalpicoRoomAppShell".equals(tag)
                        || "CalpicoRoomScreen".equals(tag)
                        || "CalpicoRoomScreenContent".equals(tag)
                        || "CalpicoConversationPane".equals(tag)
                        || "CalpicoConnectedRoom".equals(tag)
                        || "BrainRoomBackdrop".equals(tag)) {
                    flags |= IMAGES_TAB_HOST | DOT_ROOM_HOST;
                }
                if (GlassPolicy.settingsTag(tag) || GlassPolicy.exploreSubpageTag(tag)) {
                    flags |= SETTINGS_HOST;
                }
                if (GlassPolicy.searchBarTag(tag)) {
                    flags |= SEARCH_BAR_HOST;
                }
                if (GlassPolicy.aiThinkingTag(tag)) {
                    flags |= AI_THINKING_HOST;
                }
                if (GlassPolicy.aiStreamingTextTag(tag)) {
                    flags |= AI_STREAMING_TEXT_HOST;
                }
                if (GlassPolicy.waveformTag(tag)) {
                    flags |= WAVEFORM_HOST;
                }
                result = flags | GlassPolicy.combine(result & ROLE_MASK, GlassPolicy.kind(tag));
            }
            return result;
        });
        Class<?> pillElement = null;
        if (symbols.hasAlias("tabbar_pill_elem", "")) {
            try { pillElement = symbols.type("tabbar_pill_elem"); }
            catch (ClassNotFoundException ignored) {}
        }
        tabBarPillElementClass = pillElement;
        inspectTabBarPill = pillElement == null ? null : Proxy.newProxyInstance(loader, new Class<?>[]{function2}, (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) return objectMethod(proxy, method, args);
            return Boolean.TRUE.equals(args[0]) || (args[1] != null && args[1].getClass() == tabBarPillElementClass);
        });
        restingPillFill.setStyle(Paint.Style.FILL);
        restingPillStroke.setStyle(Paint.Style.STROKE);
        aiRimOuterPaint.setStyle(Paint.Style.STROKE);
        aiRimOuterPaint.setStrokeCap(Paint.Cap.ROUND);
        aiRimOuterPaint.setStrokeJoin(Paint.Join.ROUND);
        aiRimInnerPaint.setStyle(Paint.Style.STROKE);
        aiRimInnerPaint.setStrokeCap(Paint.Cap.ROUND);
        aiRimInnerPaint.setStrokeJoin(Paint.Join.ROUND);
        inspectChatRoot=Proxy.newProxyInstance(loader,new Class<?>[]{function2},(proxy,method,args)->{
            if(method.getDeclaringClass()==Object.class)return objectMethod(proxy,method,args);
            if(Boolean.TRUE.equals(args[0]))return true;
            Object element=args[1];
            if(!element.getClass().getName().equals("io.sentry.compose.SentryModifier$SentryTagModifierNodeElement"))return false;
            if(tagField==null)tagField=field(element.getClass(),"tag");
            return FlowModule.isFlowScreenTag(tagField.get(element));
        });
        inspectBottomScrim=Proxy.newProxyInstance(loader,new Class<?>[]{function2},(proxy,method,args)->{
            if(method.getDeclaringClass()==Object.class)return objectMethod(proxy,method,args);
            if(Boolean.TRUE.equals(args[0]))return true;
            Object element=args[1];
            if(!element.getClass().getName().equals("io.sentry.compose.SentryModifier$SentryTagModifierNodeElement"))return false;
            if(tagField==null)tagField=field(element.getClass(),"tag");
            return "OrbitNavigationBarScrim".equals(tagField.get(element))
                    || "DotsNavigationBarScrim".equals(tagField.get(element));
        });
        inspectSettingsScope=Proxy.newProxyInstance(loader,new Class<?>[]{function2},(proxy,method,args)->{
            if(method.getDeclaringClass()==Object.class)return objectMethod(proxy,method,args);
            if(Boolean.TRUE.equals(args[0]))return true;
            Object element=args[1];
            if(!element.getClass().getName().equals("io.sentry.compose.SentryModifier$SentryTagModifierNodeElement"))return false;
            if(tagField==null)tagField=field(element.getClass(),"tag");
            return GlassPolicy.settingsTag((String)tagField.get(element));
        });
        SceneBackdrop createdScene = null;
        if (!autoMode) {
            try {
                createdScene = new SceneBackdrop(module, loader, symbols, layout, layoutOwner, modifiers, parent, position, nodeCoordinator, fold);
                createdScene.setOnSceneSevered(this::scheduleLiveSceneRefresh);
                createdScene.setOnDeferredInvalidate(node -> module.postMain(() -> {
                    if (invalidate == null || node == null || !module.glassNodeAttached(node)) return;
                    try { invalidate.invoke(null, node); }
                    catch (Throwable ignored) {}
                }));
            } catch (Throwable error) {
                module.glassError("Cannot initialize live scene backdrop", error);
            }
        }
        sceneBackdrop = createdScene;

        Method draw=symbols.method("pib0","b",symbols.type("wjf"),long.class,coordinator,
                symbols.type("b600"),symbols.type("ec60"));draw.setAccessible(true);
        module.glassHook(draw,chain->{
            if(!module.glassCollecting())return chain.proceed();
            Context c=new Context();c.previous=current.get();c.node=chain.getArg(3);c.coordinator=chain.getArg(2);c.graphicsLayer=chain.getArg(4);
            long size=(Long)chain.getArg(1);c.width=hi(size);c.height=lo(size);
            current.set(c);
            boolean typingActive = module.typingEffectsEnabled() && (sceneBackdrop == null || !sceneBackdrop.isRecording());
            boolean pushedTypingDepth = false;
            try{
                if(module.aiThinkingRimEnabled() && module.liquidGlassConfigured()
                        && (sceneBackdrop==null || !sceneBackdrop.isRecording())){
                    try{
                        kind(c);
                        if(c.inAiThinking){
                            module.noteAiActivity(SystemClock.uptimeMillis());
                        }else if(c.inAiStreamingText && c.node!=null && c.height>8f){
                            Float prevH=streamingTextHeights.get(c.node);
                            if(prevH!=null && c.height>prevH+1.5f){
                                module.noteAiActivity(SystemClock.uptimeMillis());
                            }
                            if(prevH==null || Math.abs(c.height-prevH)>0.5f){
                                streamingTextHeights.put(c.node,c.height);
                            }
                        }
                    }catch(Throwable ignored){}
                }
                if (typingActive && isTypingDrawContext(c)) {
                    Integer depth = typingDrawDepth.get();
                    int nextDepth = depth == null ? 1 : depth + 1;
                    typingDrawDepth.set(nextDepth);
                    pushedTypingDepth = true;
                    try {
                        Canvas entryCanvas = (Canvas) nativeCanvas.get(chain.getArg(0));
                        if (entryCanvas != null) {
                            android.graphics.Matrix m = acquireTypingEntryMatrix(nextDepth - 1);
                            entryCanvas.getMatrix(m);
                            c.typingEntryMatrix = m;
                        }
                    } catch (Throwable ignored) {}
                } else if (typingActive && c.inWaveform && typingOverlayNodeRef.get() != null) {
                    // Switched into dictation waveform mode: clear any previous text caret immediately.
                    resetTypingEffects();
                }
                Object res = chain.proceed();
                if (typingActive && c.node != null && !c.inWaveform && isTypingOverlayContext(c)) {
                    float density = module.glassDensity();
                    if (!c.cursorCapturedInDraw && cursorNodeMetricsTracked
                            && (Math.abs(c.width - lastCursorNodeWidth) > 12f * density
                                || Math.abs(c.height - lastCursorNodeHeight) > 8f * density)) {
                        // Composer collapsed/resized (e.g. IME dismissing to resting single-line state)
                        // while native cursor stopped drawing: retire immediately with zero stale offset.
                        resetTypingEffects();
                    } else {
                        long now = SystemClock.uptimeMillis();
                        if (typingEffects.needsFrame(now)) {
                            try {
                                Canvas targetCanvas = (Canvas) nativeCanvas.get(chain.getArg(0));
                                if (targetCanvas != null) {
                                    targetCanvas.getMatrix(tempOverlayCurMatrix);
                                    if (c.typingEntryMatrix != null && tempOverlayCurMatrix.invert(tempOverlayInvMatrix)) {
                                        // Map nodeLocal -> targetCanvasLocal = inv(curMatrix) * entryMatrix
                                        tempOverlayInvMatrix.preConcat(c.typingEntryMatrix);
                                    } else {
                                        tempOverlayInvMatrix.reset();
                                    }
                                    int clipSave = targetCanvas.save();
                                    try {
                                        float pad = 6f * density;
                                        tempCursorPts[0] = -pad;
                                        tempCursorPts[1] = -pad;
                                        tempCursorPts[2] = c.width + pad;
                                        tempCursorPts[3] = c.height + pad;
                                        tempOverlayInvMatrix.mapPoints(tempCursorPts);
                                        targetCanvas.clipRect(
                                                Math.min(tempCursorPts[0], tempCursorPts[2]),
                                                Math.min(tempCursorPts[1], tempCursorPts[3]),
                                                Math.max(tempCursorPts[0], tempCursorPts[2]),
                                                Math.max(tempCursorPts[1], tempCursorPts[3]));
                                        typingEffects.drawOverlay(targetCanvas, tempOverlayInvMatrix,
                                                density, Palette.isDark(base), now);
                                    } finally {
                                        targetCanvas.restoreToCount(clipSave);
                                    }
                                }
                            } catch (Throwable ignored) {}
                        }
                    }
                }
                return res;
            }finally{
                if (pushedTypingDepth) {
                    Integer depth = typingDrawDepth.get();
                    if (depth == null || depth <= 1) typingDrawDepth.remove();
                    else typingDrawDepth.set(depth - 1);
                }
                if(c.previous==null)current.remove();else current.set(c.previous);
            }
        });
        installTypingCursorLineHook(wrapper, paint);
        installJellyTextHook();
        Method round=symbols.method("ol2","e",float.class,float.class,float.class,float.class,float.class,float.class,paint);
        Method circle=symbols.method("ol2","b",float.class,long.class,paint);
        // Rectangle, circle and round-rectangle fills; vector paths are intentionally retained.
        Method rectangle=symbols.method("ol2","s",float.class,float.class,float.class,float.class,paint);
        for(Method m:new Method[]{round,circle,rectangle}){
            m.setAccessible(true);
            module.glassHook(m,chain->{
                boolean handled=false;
                try{
                    Context c=current.get();
                    boolean recording = sceneBackdrop!=null && sceneBackdrop.isRecording();
                    boolean notRecording = !recording;
                    boolean glassActive = c!=null && module.glassConfigured() && notRecording;
                    boolean flowActive = c!=null && module.flowVisualsEnabled() && notRecording;
                    if(recording && c!=null && module.glassConfigured()){
                        Object paintObject = m.equals(circle) ? chain.getArg(2) : chain.getArg(m.equals(round) ? 6 : 4);
                        Paint p = (Paint) nativePaint.get(paintObject);
                        if (p != null && p.getStyle() == Paint.Style.FILL && p.getShader() == null && p.getColorFilter() == null) {
                            int kind = kind(c);
                            if (kind != GlassPolicy.NONE && kind != GlassPolicy.EXCLUDE && kind != GlassPolicy.PLAIN_BUTTON) {
                                // Never let SceneBackdrop.recordInto permanently bake a native #FFFFFF fill into
                                // a dirty control GraphicsLayer: defer an immediate invalidation after recording.
                                sceneBackdrop.noteDeferredInvalidation(c.node);
                                track(c.node);
                            }
                        }
                    }else if(glassActive || flowActive || (notRecording && c!=null && module.typingEffectsEnabled())){
                        Object paintObject = m.equals(circle) ? chain.getArg(2) : chain.getArg(m.equals(round) ? 6 : 4);
                        Paint p = (Paint) nativePaint.get(paintObject);
                        if (p == null || p.getStyle() != Paint.Style.FILL) return chain.proceed();
                        RectF rect = tempDrawRect;
                        float rx, ry;
                        if(m.equals(circle)){
                            float radius=(Float)chain.getArg(0);long center=(Long)chain.getArg(1);
                            float cx=hi(center), cy=lo(center);
                            rect.set(cx-radius,cy-radius,cx+radius,cy+radius);
                            rx=ry=radius;
                        }else{
                            rect.set((Float)chain.getArg(0),(Float)chain.getArg(1),(Float)chain.getArg(2),(Float)chain.getArg(3));
                            rx=m.equals(round)?(Float)chain.getArg(4):0;
                            ry=m.equals(round)?(Float)chain.getArg(5):0;
                        }
                        int kind=kind(c);
                        float density=module.glassDensity();
                        if(notRecording && module.typingEffectsEnabled() && isTypingDrawContext(c) && c.width >= 48f * density){
                            // Track small dots / short bars drawn in this node: dictation waveforms paint a row of
                            // many dots/bars on one Canvas, whereas a text cursor Modifier draws a single isolated line.
                            boolean smallDotOrStub = (m.equals(circle) && rect.width() <= 12f * density)
                                    || ((m.equals(rectangle) || m.equals(round))
                                        && rect.width() <= 6f * density && rect.height() < 10f * density);
                            if (smallDotOrStub) {
                                noteTypingNonCursorPrimitive(c);
                            } else if ((m.equals(rectangle) || m.equals(round))
                                    && rect.width() >= 0.5f * density && rect.width() <= 5.0f * density
                                    && rect.height() >= 10f * density && rect.height() <= 52f * density
                                    && rect.height() >= rect.width() * 3.0f) {
                                Canvas targetCanvas=(Canvas)nativeCanvas.get(chain.getThisObject());
                                if(captureTypingCursor(c, targetCanvas, rect.centerX(), rect.top, rect.bottom, density)){
                                    handled=true;
                                }
                            }
                        }
                        if(!handled && flowActive && (m.equals(rectangle) || m.equals(round))
                                && !c.sidebar && !GlassPolicy.isMenu(kind) && kind!=GlassPolicy.INPUT
                                && isFullScreenNeutralBacking(c,rect,p,density)){
                            if(autoMode && m.equals(rectangle) && isInFlowScreen(c)){
                                // Runtime auto-discovery fallback: draw live Flow directly on unseen builds'
                                // full-screen neutral Scaffold / screen backing rects without obfuscated Scaffold hooks.
                                Canvas targetCanvas=(Canvas)nativeCanvas.get(chain.getThisObject());
                                track(c.node);
                                module.drawFlowSurface(targetCanvas,Math.max(c.width,rect.right),Math.max(c.height,rect.bottom),p.getColor(),c.node);
                                handled=true;
                            }else if(c.inCodexHome || c.inImagesTab){
                                // Suppress inner neutral opaque full-screen backing so BaseScaffold Flow shines through.
                                track(c.node);
                                handled=true;
                            }else if(c.inSimpleDot && m.equals(rectangle)){
                                // Defensive fallback if SimpleDotSurface paints a full-screen rect instead of path.
                                Canvas targetCanvas=(Canvas)nativeCanvas.get(chain.getThisObject());
                                track(c.node);
                                module.drawFlowSurface(targetCanvas,Math.max(c.width,rect.right),Math.max(c.height,rect.bottom),p.getColor(),c.node);
                                handled=true;
                            }
                        }
                        if(!handled && glassActive){
                        if(m.equals(rectangle) && c.inTabBarContent){
                            if(rect.width()>=c.width*0.85f && rect.height()<=160f*density
                                    && ((p.getStyle()==Paint.Style.FILL && p.getShader()!=null) || isSolidFill(p))){
                                // Suppress MainTabBar's 20dp top white fade and solid white backing;
                                // the floating 4-tab Apple soft Liquid Glass dock capsule is drawn via MainTabBarContent drawBehind.
                                track(c.node);
                                handled=true;
                            }
                        }else if(m.equals(rectangle) && !c.inTabBarContent
                                && !c.sidebar && !GlassPolicy.isMenu(kind)
                                && rect.width()>=c.width*0.85f
                                && rect.height()<=240f*density
                                && ((p.getStyle()==Paint.Style.FILL && p.getShader()!=null
                                        && (viewportWidth<=0f || rect.width()>=viewportWidth*0.88f))
                                    || (kind!=GlassPolicy.SETTINGS_CARD && isNeutralSolidFill(p)
                                        && (viewportWidth<=0f || rect.width()>=viewportWidth*0.96f
                                            || ((c.inTabBar || c.inImagesTab) && kind!=GlassPolicy.INPUT && kind!=GlassPolicy.PILL
                                                && rect.width()>=viewportWidth*0.88f && rect.height()<=130f*density))))){
                            // Suppress full-width bottom navigation-bar & expanded-composer fade/backing strips
                            // (including the ~50dp vertical #FCFCFC gradient behind 2-row expanded composers after IME closes).
                            locate(c);
                            float minTopRatio = (p.getShader() != null) ? 0.65f : 0.72f;
                            if(viewportHeight>0f && c.y+rect.top>=viewportHeight*minTopRatio){
                                track(c.node);
                                handled=true;
                            }
                        }else if(m.equals(round) && c.inTabBarContent && isSolidFill(p)
                                && rect.width()>=36f*density && rect.width()<=160f*density
                                && rect.height()>=24f*density && rect.height()<=72f*density
                                && rx>=8f*density){
                            // MainTabBar animated selected pill (Loov0 / Ltmu0):
                            // Always render with the unified 4D AGSL Liquid Glass lens (cached at 0fps when resting,
                            // seamlessly magnifying & stretching into a 120Hz droplet when dragging or switching)
                            // so there is zero white-pill visual discontinuity between resting and sliding states.
                            track(c.node);
                            tabBarPillNodeRef = new WeakReference<>(c.node);
                            ensureBackdrop(c);
                            locate(c);
                            long now=SystemClock.uptimeMillis();
                            TabBarDragState tabDrag=module.tabBarDrag();
                            float nativeScreenCx=originX+c.x+rect.centerX();
                            float nativeScreenCy=originY+c.y+rect.centerY();
                            tabDrag.observeNativePill(nativeScreenCx,nativeScreenCy,rect.width(),rect.height(),density,now);
                            if(module.liquidGlassConfigured() && ready(GlassPolicy.SELECTED_TAB)){
                                float morph=tabDrag.liquidMorph(now);
                                RectF targetRect=rect;
                                float targetRx=Math.min(rx,rect.height()*0.5f), targetRy=targetRx;
                                if(morph>0.02f){
                                    float dropletScreenCx=tabDrag.currentDropletScreenX(nativeScreenCx,now);
                                    float dropletW=tabDrag.currentDropletWidth(rect.width(),density,now);
                                    float vSquash=tabDrag.currentVerticalSquash(density);
                                    float localCx=dropletScreenCx-originX-c.x;
                                    float localCy=rect.centerY();
                                    float halfW=dropletW*0.5f*(1f+0.13f*morph);
                                    float halfH=rect.height()*0.5f*(1f+0.11f*morph)*vSquash;
                                    tempDropletRect.set(localCx-halfW,localCy-halfH,localCx+halfW,localCy+halfH);
                                    targetRect=tempDropletRect;
                                    targetRx=halfH;
                                    targetRy=halfH;
                                }
                                int prevKind=c.kind;
                                c.kind=GlassPolicy.SELECTED_TAB;
                                try{
                                    handled=drawSurface(c,(Canvas)nativeCanvas.get(chain.getThisObject()),targetRect,targetRx,targetRy,p.getColor(),true);
                                }finally{
                                    c.kind=prevKind;
                                }
                            }else if(module.liquidGlassConfigured()){
                                Canvas targetCanvas=(Canvas)nativeCanvas.get(chain.getThisObject());
                                drawRestingTabPill(targetCanvas,rect,Math.min(rx,rect.height()*0.5f),density,Palette.isDark(base));
                                handled=true;
                            }
                        }
                        if(!handled && (m.equals(rectangle) || (m.equals(round) && rx<=2f*density && ry<=2f*density))
                                && isCodexTopBarBackdrop(c,rect,p,density)){
                            // Suppress opaque top-bar header backdrops (Codex / ConversationEditingTopBar / etc.)
                            // so Flow spans seamlessly from y=0. Must stay outside the MainTabBarHost else-if chain
                            // because MainTabBarHost wraps the whole screen and its <=120dp branch would otherwise
                            // shadow top bars such as the 116dp ConversationEditingTopBar.
                            track(c.node);
                            handled=true;
                        }
                        if(!handled && m.equals(round) && c.inCodexHostSelector && isSolidFill(p)
                                && rect.width()>=34f*density && rect.width()<=Math.max(360f*density,c.width*0.96f)
                                && rect.height()>=24f*density && rect.height()<=60f*density
                                && rx>=10f*density){
                            // Sliding pill tab row indicator (CodexRemoteHomeHostSelector / PillTabRow /
                            // PagerPillTabRow / SiteTrafficAnalyticsRangeSelector): render as a crystal
                            // Liquid Glass capsule with synchronized horizontal drag-to-select droplet.
                            int color=p.getColor();
                            int a=color>>>24;
                            int r=(color>>>16)&255,g=(color>>>8)&255,b=color&255;
                            boolean dark=Palette.isDark(base);
                            boolean isIconTint=a>=180 && ((!dark && r<40 && g<40 && b<40) || (dark && r>220 && g>220 && b>220));
                            if(a>=24 && !isIconTint){
                                track(c.node);
                                ensureBackdrop(c);
                                locate(c);
                                long now=SystemClock.uptimeMillis();
                                TabBarDragState hostDrag=module.hostSelectorDrag();
                                if(hostSelectorNodeRef.get()!=c.node){
                                    hostDrag.reset();
                                    hostSelectorNodeRef=new WeakReference<>(c.node);
                                    hostSlotCacheNodeRef.clear();
                                    hostSlotCacheX=Float.NaN;
                                    hostSlotCacheW=Float.NaN;
                                }
                                float dockLeft=originX+c.x;
                                float dockRight=dockLeft+c.width;
                                if(viewportWidth>0f){
                                    dockLeft=Math.max(originX,dockLeft);
                                    dockRight=Math.min(originX+viewportWidth,dockRight);
                                }
                                hostDrag.updateDockBounds(dockLeft,originY+c.y,dockRight,originY+c.y+c.height);
                                syncRowSlots(c.coordinator,originX+c.x,c.width,c.height,density,hostDrag,true);
                                float nativeScreenCx=originX+c.x+rect.centerX();
                                float nativeScreenCy=originY+c.y+rect.centerY();
                                hostDrag.observeNativePill(nativeScreenCx,nativeScreenCy,rect.width(),rect.height(),density,now);
                                if(ready(GlassPolicy.SELECTED_TAB)){
                                    float morph=hostDrag.liquidMorph(now);
                                    RectF targetRect=rect;
                                    float targetRx=rx,targetRy=ry;
                                    if(morph>0.02f && module.liquidGlassConfigured()){
                                        float dropletScreenCx=hostDrag.currentDropletScreenX(nativeScreenCx,now);
                                        float dropletW=hostDrag.currentDropletWidth(rect.width(),density,now);
                                        float vSquash=hostDrag.currentVerticalSquash(density);
                                        float localCx=dropletScreenCx-originX-c.x;
                                        float localCy=rect.centerY();
                                        float halfW=dropletW*0.5f*(1f+0.09f*morph);
                                        float halfH=rect.height()*0.5f*(1f+0.11f*morph)*vSquash;
                                        float maxHalfH=Math.max(rect.height()*0.5f,c.height*0.5f-1.5f*density);
                                        if(halfH>maxHalfH)halfH=maxHalfH;
                                        // Allow soft rubber-band overshoot at the ends while keeping the capsule inside safe bounds.
                                        float overshootAllow=hostDrag.isDragging()?10f*density:2f*density;
                                        if(c.width>12f*density){
                                            if(halfW*2f>c.width-4f*density)halfW=(c.width-4f*density)*0.5f;
                                            if(localCx-halfW<-overshootAllow)localCx=-overshootAllow+halfW;
                                            if(localCx+halfW>c.width+overshootAllow)localCx=c.width+overshootAllow-halfW;
                                        }
                                        tempDropletRect.set(localCx-halfW,localCy-halfH,localCx+halfW,localCy+halfH);
                                        targetRect=tempDropletRect;
                                        targetRx=halfH;
                                        targetRy=halfH;
                                    }
                                    int prevKind=c.kind;
                                    c.kind=GlassPolicy.SELECTED_TAB;
                                    try{
                                        handled=drawSurface(c,(Canvas)nativeCanvas.get(chain.getThisObject()),targetRect,targetRx,targetRy,color,true);
                                    }finally{
                                        c.kind=prevKind;
                                    }
                                }
                            }
                        }
                        if(!handled && !c.inTabBarContent && isSolidFill(p)){
                            int effectiveKind=kind;
                            if((effectiveKind==GlassPolicy.USER_BUBBLE && !module.bubbleGlassEnabled())
                                    || (effectiveKind==GlassPolicy.CODE_BLOCK && !module.codeBlockGlassEnabled())){
                                effectiveKind=GlassPolicy.NONE;
                            }
                            if(effectiveKind==GlassPolicy.NONE && (c.inCodexTopBar || c.inCodexHome)
                                    && (m.equals(round) || m.equals(circle))
                                    && (p.getColor()>>>24)>=220
                                    && rect.height()>=38f*density && rect.height()<=64f*density
                                    && rx>=14f*density){
                                locate(c);
                                if(c.y+rect.top<=96f*density)effectiveKind=GlassPolicy.BUTTON;
                            }
                            if(effectiveKind==GlassPolicy.SETTINGS_CARD && m.equals(rectangle)
                                    && ((viewportWidth>0f && rect.width()>=viewportWidth*0.96f) || rect.height()>260f*density)){
                                // Never paint full-bleed screen/list container wrappers as SETTINGS_CARD.
                                effectiveKind=GlassPolicy.NONE;
                            }
                            if(GlassPolicy.eligible(effectiveKind,rect.width(),rect.height(),c.width,c.height,density,p.getColor(),Palette.isDark(base))){
                                track(c.node);
                                ensureBackdrop(c);
                                if(ready(effectiveKind)){
                                    locate(c);
                                    int color=p.getColor();
                                    int r=(color>>>16)&255,g=(color>>>8)&255,b=color&255;
                                    boolean colored=Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b))>65;
                                    if(!colored && alreadyInjected(c,rect))handled=true;
                                    else{
                                        int prevKind=c.kind;
                                        c.kind=effectiveKind;
                                        try{
                                            handled=drawSurface(c,(Canvas)nativeCanvas.get(chain.getThisObject()),rect,rx,ry,p.getColor(),false);
                                        }finally{
                                            c.kind=prevKind;
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }
                }catch(Throwable error){module.glassError("Cannot draw glass control fill",error);}
                return handled?null:chain.proceed();
            });
        }
        initLayerClipIntrospection(coordinator);
        if(autoMode){
            if(symbols.hasAlias("ol2","o") && symbols.hasAlias("sw2","")){
                try{installPanelPathHook(wrapper,paint);}
                catch(Throwable error){module.glassError("Auto-mode path hook skipped",error);}
            }
            installClearComposerShadows(bridge,coordinator);
            installPopupHooks();
            return;
        }
        Method sentry=symbols.method("io.sentry.compose.e","a",modifier,String.class);
        sentry.setAccessible(true);
        module.glassHook(sentry,chain->{
            Object original=chain.proceed();String tag=(String)chain.getArg(1);
            if(!GlassPolicy.inject(tag))return original;
            Object callback=tagCallbacks.get(original);
            if(callback==null){
            callback=Proxy.newProxyInstance(loader,new Class<?>[]{function1},(proxy,method,args)->{
                if(method.getDeclaringClass()==Object.class)return objectMethod(proxy,method,args);
                try{
                    Object scope=args[0],node=scopeNode.get(scope);
                    Context c=current.get();
                    boolean adaptiveLayout="MainTabBarLayout".equals(tag);
                    if(adaptiveLayout && !hasTabBarPillModifier(c))return unit;
                    track(node);
                    if(module.glassConfigured() && GlassPolicy.inject(tag)){
                        if(c!=null)ensureBackdrop(c);
                        if(c!=null && ("MainTabBarContent".equals(tag) || adaptiveLayout)){
                            Object params=drawParams.get(scopeDraw.get(scope));long size=paramsSize.getLong(params);
                            float w=hi(size),h=lo(size),d=module.glassDensity();
                            float minWidth=adaptiveLayout?120f*d:180f*d;
                            if(ready(GlassPolicy.TAB_BAR) && w>=minWidth && h>=36f*d && h<=160f*d){
                                locate(c);
                                TabBarDragState tabDrag=module.tabBarDrag();
                                float dockH;
                                float dockTop;
                                if(tabDrag.hasCalibratedPill()){
                                    // Equal 3dp cushion above and below the native animated tab pill.
                                    dockH=Math.max(44f*d,Math.min(54f*d,tabDrag.pillHeight()+6f*d));
                                    dockTop=(tabDrag.pillCenterY()-originY-c.y)-dockH*0.5f;
                                }else if(adaptiveLayout){
                                    dockH=Math.max(44f*d,Math.min(54f*d,h));
                                    dockTop=(h-dockH)*0.5f;
                                }else{
                                    // Before first pill report on legacy builds: MainTabBarContent starts near the 42dp pill top.
                                    dockH=Math.min(Math.max(46f*d,h-14f*d),50f*d);
                                    dockTop=h>60f*d?-3f*d:(h-dockH)*0.5f;
                                }
                                RectF dockRect;
                                if(adaptiveLayout){
                                    // MainTabBarLayout's inner Row (with Lumu0) already has the exact adaptive width
                                    // for 3, 4, or 5 tabs inside its 24dp outer horizontal padding; add a crisp 4dp cushion.
                                    float padX=4f*d;
                                    dockRect=new RectF(-padX,dockTop,w+padX,dockTop+dockH);
                                }else{
                                    // Match composer pill horizontal inset (~4.9% / 19dp) on full-width legacy MainTabBarContent.
                                    float insetX=Math.max(16f*d,Math.min(w*0.049f,22f*d));
                                    dockRect=new RectF(insetX,dockTop,w-insetX,dockTop+dockH);
                                }
                                tabDrag.updateDockBounds(originX+c.x+dockRect.left,originY+c.y+dockRect.top,
                                        originX+c.x+dockRect.right,originY+c.y+dockRect.bottom);
                                syncRowSlots(c.coordinator,originX+c.x,w,h,d,tabDrag,false);
                                float dockRadius=dockH*0.5f;
                                Canvas canvas=canvas(scope);
                                int prevKind=c.kind;
                                c.kind=GlassPolicy.TAB_BAR;
                                try{
                                    if(!alreadyInjected(c,dockRect) && drawSurface(c,canvas,dockRect,dockRadius,dockRadius,
                                            Palette.isDark(base)?0xff1c1e26:0xffffffff,false))
                                        c.injected=new RectF(c.x+dockRect.left,c.y+dockRect.top,c.x+dockRect.right,c.y+dockRect.bottom);
                                }finally{
                                    c.kind=prevKind;
                                }
                            }
                        }else if(c!=null && ready(kind(c)) && kind(c)!=GlassPolicy.VOICE){
                            Object params=drawParams.get(scopeDraw.get(scope));long size=paramsSize.getLong(params);
                            float w=hi(size),h=lo(size),d=module.glassDensity();
                            if(GlassPolicy.sidebarSurface(w,h,d)){
                                sidebarNodeRef=new WeakReference<>(node);
                                sidebarCoordRef=new WeakReference<>(c.coordinator);
                                sidebarSurfaceWidth=w;
                                locate(c);RectF rect=new RectF(0,0,w,h);
                                Canvas canvas=canvas(scope);
                                if(!alreadyInjected(c,rect) && drawSurface(c,canvas,rect,0,0,Palette.isDark(base)?0xff212121:0xffffffff,false))
                                    c.injected=new RectF(c.x+rect.left,c.y+rect.top,c.x+rect.right,c.y+rect.bottom);
                            }
                        }
                    }
                }catch(Throwable error){module.glassError("Cannot draw glass composer button",error);}
                return unit;
            });
            tagCallbacks.put(original,callback);
            }
            try{return module.appendDrawBehind(original,callback);}
            catch(Throwable error){module.glassError("Cannot attach glass composer button",error);return original;}
        });
        // Keep hot Compose draw traversal loops (CanvasDrawScope, drawContent, performDraw) JIT-compiled:
        // AndroidCanvas (ol2) is interface-dispatched and pib0#b is directly hooked, so deoptimizing these
        // hottest render-loop methods into the ART interpreter only wastes 30-50% UI-thread CPU per frame.
        String[][] legacyTagCallers={
                {"nje","d"},{"z9q","invoke"},{"a181","H"},{"sz2","l"},
                {"kff0","c"},{"yau","d"},{"aq00","h"},{"fy91","f"},
                {"nt51","invoke"},{"ot51","invoke"},{"pt51","invoke"},{"h3w0","a"},
                {"xa01","e"},{"xa01","f"},{"tzt","invoke"},
                {"t0u","a"},{"t0u","b"},{"t0u","c"},{"t0u","h"},{"t0u","l"},
                {"au00","W0"},{"nbf1","c"},{"kfi0","a"},{"nei0","a"},{"umt0","m"},{"umt0","n"},
                {"nst","invoke"},{"bl7","q"},{"bu00","create"},{"bu00","update"},
                {"dt51","invoke"},{"lqf0","J"},{"ppe","invoke"},{"grf1","e"},{"nqe1","a"},
                {"vof1","b"},{"p5y0","invoke"},{"r5y0","invoke"}};
        String[][] tagCallers=symbols.usesSharedGradient()
                ? new String[][]{
                    {"kfi0","a"},{"nei0","a"},{"aq00","h"},{"fy91","f"},{"xa01","f"},{"t0u","a"},
                    {"t0u","b"},{"t0u","c"},{"t0u","i"},{"t0u","l"},{"au00","W0"},
                    {"nst","invoke"},{"dt51","invoke"},{"lqf0","J"},{"grf1","e"},{"nbf1","c"},
                    {"nqe1","a"},{"vof1","b"},{"p5y0","invoke"},{"r5y0","invoke"},
                    {"g780","invoke"},{"yz6","invoke"},{"m60","I"},{"wnd0","invoke"},{"v0v","invoke"}}
                : legacyTagCallers;
        boolean updatedSymbols = symbols.usesSharedGradient()
                && symbols.build != ComposeSymbols.BUILD_WITH_SHARED_GRADIENT;
        for(String[] caller:tagCallers){
            if (updatedSymbols && !symbols.hasAlias(caller[0], caller[1])) continue;
            try{
                String name=symbols.methodName(caller[0],caller[1]);
                for(Method m:symbols.methodOwner(caller[0],caller[1]).getDeclaredMethods())
                    if(m.getName().equals(name))module.glassDeopt(m);
            }catch(ClassNotFoundException ignored){
                // Deoptimization is an aid for the tag hooks, not required to install them.
            }
        }
        if (symbols.uses328Signatures()) {
            try {
                String tabBarMethod = symbols.methodName("cim0", "d");
                for (Method m : symbols.methodOwner("cim0", "d").getDeclaredMethods()) {
                    if (tabBarMethod.equals(m.getName())) module.glassDeopt(m);
                }
            } catch (ClassNotFoundException ignored) {
            }
        }
        installExactSurfaceHooks(modifier,sentry);
        installSidebarSelectedConversationHook(modifier);
        installPopupMenuContrastHook();
        installPanelPathHook(wrapper,paint);
        installFooterGradientOwnership(modifier,function2);
        installComposerFadeHook(bridge);
        installClearComposerShadows(bridge,coordinator);
        installPopupHooks();
    }

    /** Draw a luminous pure-Flow Liquid Glass capsule behind the selected sidebar conversation row, sized to its actual title/content width. */
    private void installSidebarSelectedConversationHook(Class<?> modifier) {
        if (!symbols.hasAlias("sidebar_sel", "g")) return;
        try {
            Class<?> owner = symbols.methodOwner("sidebar_sel", "g");
            String methodName = symbols.methodName("sidebar_sel", "g");
            Class<?> composerClass = symbols.type("a1q");
            Method target = null;
            for (Method m : owner.getDeclaredMethods()) {
                if (!m.getName().equals(methodName) || m.getReturnType() != modifier) continue;
                Class<?>[] p = m.getParameterTypes();
                if ((p.length == 3 && p[0] == modifier && p[1] == boolean.class && p[2] == composerClass)
                        || (p.length == 2 && p[0] == modifier && p[1] == boolean.class)) {
                    target = m;
                    break;
                }
            }
            if (target == null) return;
            target.setAccessible(true);
            Class<?> nativeDrawElem = null;
            Method modThen = null;
            try {
                nativeDrawElem = symbols.type("o500");
                modThen = modifier.getMethod(symbols.methodName("g5i0", "C"), modifier);
                modThen.setAccessible(true);
            } catch (ReflectiveOperationException ignored) {}
            final Class<?> drawBehindElementClass = nativeDrawElem;
            final Method modifierThen = modThen;
            final Object collectModElements = Proxy.newProxyInstance(loader, new Class<?>[]{function2}, (proxy, method, args) -> {
                if (method.getDeclaringClass() == Object.class) return objectMethod(proxy, method, args);
                @SuppressWarnings("unchecked")
                ArrayList<Object> list = (ArrayList<Object>) args[0];
                list.add(args[1]);
                return list;
            });
            selectedConversationCallback = Proxy.newProxyInstance(loader, new Class<?>[]{function1}, (proxy, method, args) -> {
                if (method.getDeclaringClass() == Object.class) return objectMethod(proxy, method, args);
                try {
                    if (module.glassConfigured() && (sceneBackdrop == null || !sceneBackdrop.isRecording())) {
                        Object scope = args[0];
                        Object node = scopeNode.get(scope);
                        Context c = current.get();
                        if (c != null) {
                            Object params = drawParams.get(scopeDraw.get(scope));
                            long size = paramsSize.getLong(params);
                            float w = hi(size), h = lo(size), d = module.glassDensity();
                            if (w >= 64f * d && h >= 32f * d && h <= 96f * d) {
                                track(node);
                                ensureBackdrop(c);
                                if (ready(GlassPolicy.SETTINGS_CARD)) {
                                    locate(c);
                                    float insetX = Math.min(8f * d, w * 0.03f);
                                    float insetY = 2f * d;
                                    float pillLeft = insetX;
                                    float pillRight = w - insetX;
                                    Object rowNode = c.coordinator == null ? null : layout.get(c.coordinator);
                                    if (rowNode != null) {
                                        tempSidebarBounds[0] = Float.POSITIVE_INFINITY;
                                        tempSidebarBounds[1] = Float.NEGATIVE_INFINITY;
                                        measureSidebarContentRange(rowNode, originX + c.x, w, h, d, 0, tempSidebarBounds);
                                        if (tempSidebarBounds[0] < tempSidebarBounds[1]) {
                                            float padX = 18f * d;
                                            float pillH = Math.max(24f * d, h - insetY * 2f);
                                            float minPillW = Math.min(w - insetX * 2f, Math.max(pillH * 1.25f, 52f * d));
                                            pillLeft = Math.max(insetX, tempSidebarBounds[0] - padX);
                                            pillRight = Math.min(w - insetX, tempSidebarBounds[1] + padX);
                                            if (pillRight - pillLeft < minPillW) {
                                                pillRight = Math.min(w - insetX, pillLeft + minPillW);
                                                if (pillRight - pillLeft < minPillW) {
                                                    pillLeft = Math.max(insetX, pillRight - minPillW);
                                                }
                                            }
                                        }
                                    }
                                    RectF pill = new RectF(pillLeft, insetY, pillRight, h - insetY);
                                    float radius = pill.height() * 0.5f;
                                    Canvas targetCanvas = canvas(scope);
                                    boolean dark = Palette.isDark(base);
                                    int prevKind = c.kind;
                                    c.kind = GlassPolicy.SETTINGS_CARD;
                                    try {
                                        if (drawSurface(c, targetCanvas, pill, radius, radius,
                                                dark ? 0xff2b3040 : 0xffffffff, false)) {
                                            // Crisp subtle specular & edge whisper so the active conversation stands out cleanly.
                                            restingPillStroke.setStrokeWidth(Math.max(0.8f * d, 1f));
                                            restingPillStroke.setColor(dark ? 0x3CFFFFFF : 0xB8FFFFFF);
                                            targetCanvas.drawRoundRect(pill, radius, radius, restingPillStroke);
                                            if (!dark) {
                                                restingPillStroke.setStrokeWidth(Math.max(0.55f * d, 0.8f));
                                                restingPillStroke.setColor(0x18000000);
                                                targetCanvas.drawRoundRect(pill, radius, radius, restingPillStroke);
                                            }
                                        }
                                    } finally {
                                        c.kind = prevKind;
                                    }
                                }
                            }
                        }
                    }
                } catch (Throwable error) {
                    module.glassError("Cannot draw selected sidebar conversation glass", error);
                }
                return unit;
            });
            module.glassHook(target, chain -> {
                Object inputMod = chain.getArg(0);
                Object result = chain.proceed();
                if (!Boolean.TRUE.equals(chain.getArg(1)) || !module.glassConfigured()) return result;
                try {
                    Object baseMod = result;
                    if (inputMod != null && result != null && drawBehindElementClass != null && modifierThen != null) {
                        ArrayList<Object> inputElems = new ArrayList<>(4);
                        fold.invoke(inputMod, inputElems, collectModElements);
                        ArrayList<Object> resultElems = new ArrayList<>(6);
                        fold.invoke(result, resultElems, collectModElements);
                        Object rebuilt = inputMod;
                        for (int i = 0; i < resultElems.size(); i++) {
                            Object el = resultElems.get(i);
                            boolean existed = false;
                            for (int j = 0; j < inputElems.size(); j++) {
                                if (inputElems.get(j) == el) { existed = true; break; }
                            }
                            if (existed) continue;
                            // Strip ChatGPT's native 260dp drawBehind (Lcv61) or permanent solid BackgroundElement
                            // so no oversized grey tail sticks out behind our title-fitted Liquid Glass capsule.
                            if (el.getClass() == drawBehindElementClass
                                    || el.getClass().getName().endsWith("BackgroundElement")) {
                                continue;
                            }
                            rebuilt = modifierThen.invoke(rebuilt, el);
                        }
                        baseMod = rebuilt;
                    }
                    return module.appendDrawBehind(baseMod, selectedConversationCallback);
                } catch (Throwable error) {
                    module.glassError("Cannot attach selected sidebar conversation glass", error);
                    return result;
                }
            });
            if (symbols.hasAlias("sidebar_sel_caller", "e")) {
                try {
                    String callerName = symbols.methodName("sidebar_sel_caller", "e");
                    for (Method m : symbols.methodOwner("sidebar_sel_caller", "e").getDeclaredMethods()) {
                        if (callerName.equals(m.getName())) module.glassDeopt(m);
                    }
                } catch (ClassNotFoundException ignored) {}
            }
        } catch (Throwable error) {
            module.glassError("Cannot install sidebar selected conversation hook", error);
        }
    }

    /** Restore high-contrast primary ink on enabled PopupMenuItem entries in ChatGPT 1.2026.363+. */
    private void installPopupMenuContrastHook() {
        if (!symbols.hasAlias("popup_menu_item", "f") || !symbols.hasAlias("popup_menu_alpha", "B0")) return;
        try {
            String itemMethodName = symbols.methodName("popup_menu_item", "f");
            Method itemTarget = null;
            for (Method m : symbols.methodOwner("popup_menu_item", "f").getDeclaredMethods()) {
                if (m.getName().equals(itemMethodName) && m.getParameterTypes().length >= 16) {
                    itemTarget = m;
                    break;
                }
            }
            Method alphaTarget = symbols.method("popup_menu_alpha", "B0", long.class, boolean.class);
            if (itemTarget == null || alphaTarget == null) return;
            itemTarget.setAccessible(true);
            alphaTarget.setAccessible(true);
            module.glassHook(itemTarget, chain -> {
                if (!module.flowVisualsEnabled() && !module.glassConfigured()) return chain.proceed();
                Boolean previous = buildingPopupMenuItem.get();
                buildingPopupMenuItem.set(Boolean.TRUE);
                try {
                    return chain.proceed();
                } finally {
                    if (previous == null) buildingPopupMenuItem.remove();
                    else buildingPopupMenuItem.set(previous);
                }
            });
            module.glassDeopt(itemTarget);
            module.glassHook(alphaTarget, chain -> {
                if (!Boolean.TRUE.equals(buildingPopupMenuItem.get())) return chain.proceed();
                long packed = (Long) chain.getArg(0);
                long upgraded = GlassPolicy.popupMenuItemColor(packed);
                if (upgraded == packed) return chain.proceed();
                Object[] args = chain.getArgs().toArray();
                args[0] = upgraded;
                return chain.proceed(args);
            });
        } catch (Throwable error) {
            module.glassError("Cannot install popup menu contrast hook", error);
        }
    }

    /**
     * Collects real screen-space horizontal bounds of each tab/option slot in a horizontal Compose Row
     * (bottom MainTabBar dock or unequal-width top PillTabRow / CodexRemoteHomeHostSelector), cached by
     * LayoutNode + geometry so 120Hz dragging incurs zero reflection work.
     */
    private void syncRowSlots(Object coord, float rowScreenX, float rowW, float rowH,
                              float density, TabBarDragState drag, boolean hostRow) {
        if (coord == null || drag == null || layoutChildren == null
                || layoutOuterCoordinator == null || coordinatorSize == null) {
            return;
        }
        try {
            Object ln = layout.get(coord);
            if (ln == null) return;
            if (hostRow) {
                if (hostSlotCacheNodeRef.get() == ln
                        && Math.abs(hostSlotCacheX - rowScreenX) < 1f
                        && Math.abs(hostSlotCacheW - rowW) < 1f
                        && drag.slotCount() >= 2) {
                    return;
                }
            } else {
                if (tabSlotCacheNodeRef.get() == ln
                        && Math.abs(tabSlotCacheX - rowScreenX) < 1f
                        && Math.abs(tabSlotCacheW - rowW) < 1f
                        && drag.slotCount() >= 2) {
                    return;
                }
            }
            int count = extractRowSlotBounds(ln, rowW, rowH, density, 0);
            if (count < 2 && hostRow) {
                Object parentLn = parent.invoke(ln);
                if (parentLn != null) {
                    count = extractRowSlotBounds(parentLn, rowW, rowH, density, 0);
                }
            }
            if (count >= 2) {
                drag.updateSlots(tempSlotLefts, tempSlotRights, count);
                if (hostRow) {
                    hostSlotCacheNodeRef = new WeakReference<>(ln);
                    hostSlotCacheX = rowScreenX;
                    hostSlotCacheW = rowW;
                } else {
                    tabSlotCacheNodeRef = new WeakReference<>(ln);
                    tabSlotCacheX = rowScreenX;
                    tabSlotCacheW = rowW;
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private int extractRowSlotBounds(Object container, float rowW, float rowH, float density, int depth) throws Exception {
        if (container == null || depth > 3) return 0;
        Object raw = layoutChildren.invoke(container);
        if (!(raw instanceof java.util.List<?>)) return 0;
        java.util.List<?> children = (java.util.List<?>) raw;
        if (children.isEmpty()) return 0;
        if (children.size() == 1) {
            return extractRowSlotBounds(children.get(0), rowW, rowH, density, depth + 1);
        }
        int found = 0;
        float minW = 24f * density;
        float maxW = Math.max(rowW * 0.90f, 360f * density);
        float minH = 18f * density;
        float maxH = rowH + 20f * density;
        int limit = Math.min(children.size(), 12);
        for (int i = 0; i < limit && found < tempSlotLefts.length; i++) {
            Object child = children.get(i);
            if (child == null) continue;
            Object mods = modifiers.get(child);
            if (mods != null && inspectSpacer != null
                    && Boolean.TRUE.equals(fold.invoke(mods, Boolean.FALSE, inspectSpacer))) {
                continue;
            }
            Object cCoord = layoutOuterCoordinator.invoke(child);
            if (cCoord == null) continue;
            long packed = (Long) coordinatorSize.invoke(cCoord);
            int cw = (int) (packed >>> 32);
            int ch = (int) packed;
            if (cw < minW || cw > maxW || ch < minH || ch > maxH) continue;
            float[] pos = screenPosition(cCoord);
            float l = pos[0];
            float r = l + cw;
            // Skip duplicate/overlapping indicator nodes that share nearly identical horizontal bounds
            boolean duplicate = false;
            for (int j = 0; j < found; j++) {
                float overlap = Math.min(r, tempSlotRights[j]) - Math.max(l, tempSlotLefts[j]);
                if (overlap > Math.min(cw, tempSlotRights[j] - tempSlotLefts[j]) * 0.65f) {
                    duplicate = true;
                    break;
                }
            }
            if (duplicate) continue;
            tempSlotLefts[found] = l;
            tempSlotRights[found] = r;
            found++;
        }
        if (found >= 2) return found;
        // Handle Box(background, Row(tabs...)) wrappers where one child is the real horizontal tab Row
        for (int i = 0; i < limit; i++) {
            int sub = extractRowSlotBounds(children.get(i), rowW, rowH, density, depth + 1);
            if (sub >= 2) return sub;
        }
        return 0;
    }

    /** Recursively collects horizontal [minLeft, maxRight] of visible non-Spacer leaf nodes inside a sidebar row. */
    private void measureSidebarContentRange(Object node, float rowScreenX, float rowW, float rowH,
                                            float density, int depth, float[] outRange) {
        if (node == null || depth > 8 || layoutChildren == null
                || layoutOuterCoordinator == null || coordinatorSize == null) {
            return;
        }
        try {
            Object mods = modifiers.get(node);
            if (mods != null && inspectSpacer != null
                    && Boolean.TRUE.equals(fold.invoke(mods, Boolean.FALSE, inspectSpacer))) {
                return;
            }
            Object rawChildren = layoutChildren.invoke(node);
            if (rawChildren instanceof java.util.List<?> && !((java.util.List<?>) rawChildren).isEmpty()) {
                java.util.List<?> children = (java.util.List<?>) rawChildren;
                int limit = Math.min(children.size(), 16);
                for (int i = 0; i < limit; i++) {
                    measureSidebarContentRange(children.get(i), rowScreenX, rowW, rowH, density, depth + 1, outRange);
                }
                return;
            }
            Object coord = layoutOuterCoordinator.invoke(node);
            if (coord == null) return;
            long packed = (Long) coordinatorSize.invoke(coord);
            int cw = (int) (packed >>> 32);
            int ch = (int) packed;
            if (cw <= 0 || ch <= 0 || ch > rowH + 4f * density) return;
            float[] pos = screenPosition(coord);
            float localLeft = pos[0] - rowScreenX;
            float localRight = localLeft + cw;
            if (localRight <= 0f || localLeft >= rowW) return;
            localLeft = Math.max(0f, localLeft);
            localRight = Math.min(rowW, localRight);
            if (localLeft < outRange[0]) outRange[0] = localLeft;
            if (localRight > outRange[1]) outRange[1] = localRight;
        } catch (Throwable ignored) {
        }
    }

    private void installFooterGradientOwnership(Class<?> modifier,Class<?> function2)throws Exception{
        Class<?> gradientElement=symbols.type("bu00");
        Object collect=Proxy.newProxyInstance(loader,new Class<?>[]{function2},(proxy,method,args)->{
            if(method.getDeclaringClass()==Object.class)return objectMethod(proxy,method,args);
            Object element=args[1];
            if(element.getClass()==gradientElement)footerGradients.rememberElement(element);
            return args[0];
        });
        Object collectSettings=Proxy.newProxyInstance(loader,new Class<?>[]{function2},(proxy,method,args)->{
            if(method.getDeclaringClass()==Object.class)return objectMethod(proxy,method,args);
            Object element=args[1];
            if(element.getClass()==gradientElement)settingsGradients.rememberElement(element);
            return args[0];
        });
        Object collectSidebar=Proxy.newProxyInstance(loader,new Class<?>[]{function2},(proxy,method,args)->{
            if(method.getDeclaringClass()==Object.class)return objectMethod(proxy,method,args);
            Object element=args[1];
            if(element.getClass()==gradientElement)sidebarGradients.rememberElement(element);
            return args[0];
        });
        Object collectTop=Proxy.newProxyInstance(loader,new Class<?>[]{function2},(proxy,method,args)->{
            if(method.getDeclaringClass()==Object.class)return objectMethod(proxy,method,args);
            Object element=args[1];
            if(element.getClass()==gradientElement)topGradients.rememberElement(element);
            return args[0];
        });
        if(symbols.usesSharedGradient()){
            installSharedGradientOwnership(modifier,collect,collectTop,collectSettings,collectSidebar);
        }else{
            installLegacyGradientOwnership(modifier,collect,collectTop,collectSettings,collectSidebar);
        }
        Method create=symbols.method("bu00","create");create.setAccessible(true);
        module.glassHook(create,chain->{
            Object node=chain.proceed();footerGradients.bind(chain.getThisObject(),node);
            topGradients.bind(chain.getThisObject(),node);settingsGradients.bind(chain.getThisObject(),node);sidebarGradients.bind(chain.getThisObject(),node);return node;
        });
        Method update=symbols.method("bu00","update",symbols.type("f5i0"));update.setAccessible(true);
        module.glassHook(update,chain->{
            Object result=chain.proceed();footerGradients.bind(chain.getThisObject(),chain.getArg(0));
            topGradients.bind(chain.getThisObject(),chain.getArg(0));settingsGradients.bind(chain.getThisObject(),chain.getArg(0));sidebarGradients.bind(chain.getThisObject(),chain.getArg(0));return result;
        });
    }

    private void installLegacyGradientOwnership(Class<?> modifier,Object collect,Object collectTop,
                                                Object collectSettings,Object collectSidebar)throws Exception{
        // The sidebar footer wrapper builds J(2,8,...) outside its SidebarFooter children.
        // Scope the exact construction rather than treating every MENU/Scrim as an edge.
        Method sidebarFooter=symbols.method("tzt","invoke",Object.class,Object.class);
        sidebarFooter.setAccessible(true);
        module.glassHook(sidebarFooter,chain->{
            Integer previous=buildingSidebarEdge.get();buildingSidebarEdge.set(2);
            try{return chain.proceed();}
            finally{if(previous==null)buildingSidebarEdge.remove();else buildingSidebarEdge.set(previous);}
        });
        Method sidebarHeader=symbols.method("t0u","l",symbols.type("yd01"),
                symbols.type("tpb0"),function1,symbols.type("ijn0"),symbols.type("j3c1"),
                modifier,symbols.type("a1q"),int.class);
        sidebarHeader.setAccessible(true);
        module.glassHook(sidebarHeader,chain->{
            Integer previous=buildingSidebarEdge.get();buildingSidebarEdge.set(1);
            try{return chain.proceed();}
            finally{if(previous==null)buildingSidebarEdge.remove();else buildingSidebarEdge.set(previous);}
        });
        // nst creates the wrapper around mut.a (the composer). Its scroll gradient is a
        // sibling of the input layout, so input tags and IME visibility cannot identify it.
        Method footer=symbols.method("nst","invoke",Object.class,Object.class);
        footer.setAccessible(true);
        module.glassHook(footer,chain->{
            Boolean previous=buildingConversationFooter.get();buildingConversationFooter.set(true);
            try{return chain.proceed();}
            finally{if(previous==null)buildingConversationFooter.remove();else buildingConversationFooter.set(previous);}
        });
        Method gradient=symbols.method("bl7","q",int.class,int.class,long.class,
                symbols.type("a1q"),modifier,symbols.type("vox0"),boolean.class);
        gradient.setAccessible(true);
        module.glassHook(gradient,chain->{
            Object result=chain.proceed();
            if(Boolean.TRUE.equals(buildingConversationFooter.get())
                    && Integer.valueOf(6).equals(chain.getArg(0)) && Integer.valueOf(0).equals(chain.getArg(1)))
                fold.invoke(result,0,collect);
            if(Boolean.TRUE.equals(buildingSettingsSearch.get()) && Integer.valueOf(4).equals(chain.getArg(1))){
                fold.invoke(result,0,collectSettings);
                try{base=module.glassTheme(chain.getArg(3));}catch(Throwable error){module.glassError("Cannot read settings search theme",error);}
            }
            return result;
        });
        Method settingsSearch=symbols.method("grf1","e",symbols.type("x6z0"),
                symbols.type("vox0"),function1,symbols.type("kotlin.jvm.functions.Function0"),
                modifier,symbols.type("a1q"),int.class);
        settingsSearch.setAccessible(true);
        module.glassHook(settingsSearch,chain->{
            Boolean previous=buildingSettingsSearch.get();buildingSettingsSearch.set(true);
            try{return chain.proceed();}
            finally{if(previous==null)buildingSettingsSearch.remove();else buildingSettingsSearch.set(previous);}
        });
        Method settingsHeader=symbols.method("ppe","invoke",Object.class,Object.class,Object.class,Object.class);
        settingsHeader.setAccessible(true);
        module.glassHook(settingsHeader,chain->{
            Boolean previous=buildingSettingsHeader.get();buildingSettingsHeader.set(true);
            try{return chain.proceed();}
            finally{if(previous==null)buildingSettingsHeader.remove();else buildingSettingsHeader.set(previous);}
        });
        Method topBar=symbols.method("dt51","invoke",Object.class,Object.class);
        topBar.setAccessible(true);
        module.glassHook(topBar,chain->{
            Boolean previous=buildingTopBar.get();buildingTopBar.set(true);
            try{return chain.proceed();}
            finally{if(previous==null)buildingTopBar.remove();else buildingTopBar.set(previous);}
        });
        Method topGradient=symbols.method("lqf0","J",int.class,int.class,long.class,
                symbols.type("a1q"),modifier,symbols.type("vox0"),boolean.class);
        topGradient.setAccessible(true);
        module.glassHook(topGradient,chain->{
            Object result=chain.proceed();
            if(Boolean.TRUE.equals(buildingTopBar.get())
                    && Integer.valueOf(1).equals(chain.getArg(0)) && Integer.valueOf(0).equals(chain.getArg(1)))
                fold.invoke(result,0,collectTop);
            Integer sidebarEdge=buildingSidebarEdge.get();
            if(sidebarEdge!=null && sidebarEdge.equals(chain.getArg(0))
                    && Integer.valueOf(sidebarEdge==2?8:0).equals(chain.getArg(1))){
                fold.invoke(result,0,collectSidebar);
                try{base=module.glassTheme(chain.getArg(3));}catch(Throwable error){module.glassError("Cannot read sidebar edge theme",error);}
            }
            if(Boolean.TRUE.equals(buildingSettingsHeader.get()) && Integer.valueOf(1).equals(chain.getArg(0))){
                fold.invoke(result,0,collectSettings);
                try{base=module.glassTheme(chain.getArg(3));}catch(Throwable error){module.glassError("Cannot read settings header theme",error);}
            }
            return result;
        });
    }

    private void installSharedGradientOwnership(Class<?> modifier,Object collect,Object collectTop,
                                                Object collectSettings,Object collectSidebar)throws Exception{
        Class<?> composer=symbols.type("a1q");
        Class<?> scroll=symbols.type("vox0");
        Class<?> function0=symbols.type("kotlin.jvm.functions.Function0");
        scope(symbols.method("nst","invoke",Object.class,Object.class),buildingConversationFooter,true);
        scope(symbols.method("dt51","invoke",Object.class,Object.class),buildingTopBar,true);
        Method sidebarHeader = symbols.uses321Signatures()
                ? symbols.method("t0u","l",symbols.type("yd01"),symbols.type("tpb0"),function1,
                        symbols.type("ijn0"),symbols.type("j3c1"),modifier,modifier,composer,int.class)
                : symbols.method("t0u","l",symbols.type("yd01"),symbols.type("tpb0"),function1,
                        symbols.type("ijn0"),symbols.type("j3c1"),modifier,composer,int.class);
        scope(sidebarHeader,buildingSidebarEdge,1);
        scope(symbols.method("v0v","invoke",Object.class,Object.class),buildingSidebarEdge,2);
        Class<?> settingsScroll = symbols.hasAlias("vox0_impl", "") ? symbols.type("vox0_impl") : scroll;
        Method settingsSearch = symbols.uses321Signatures()
                ? symbols.method("grf1","e",symbols.type("x6z0"),symbols.type("xx91"),settingsScroll,
                        symbols.type("zsa0"),symbols.type("om50"),function1,function0,modifier,composer,int.class)
                : symbols.method("grf1","e",symbols.type("x6z0"),settingsScroll,symbols.type("zsa0"),
                        symbols.type("om50"),function1,function0,modifier,composer,int.class);
        scope(settingsSearch,buildingSettingsSearch,true);
        scope(symbols.method("wnd0","invoke",Object.class,Object.class),buildingSettingsSearch,true);
        if (symbols.uses328Signatures()) {
            // 328 moved the YouScreen header into a Function2 and its root into a
            // static composable; the old Function4/Function5 wrappers no longer own it.
            scope(symbols.method("g780","invoke",Object.class,Object.class),buildingSettingsHeader,true);
            scope(symbols.method("yz6","invoke",modifier,composer,int.class),buildingSettingsHeader,true);
        } else {
            scope(symbols.method("g780","invoke",Object.class,Object.class,Object.class,Object.class),buildingSettingsHeader,true);
            if (symbols.build == 2631428 || symbols.build == 2631431 || symbols.build == 2631432 || symbols.uses321Signatures()) {
                scope(symbols.method("yz6","invoke",Object.class,Object.class,Object.class,Object.class,
                        Object.class),buildingSettingsHeader,true);
            } else {
                scope(symbols.method("yz6","invoke",Object.class,Object.class,Object.class,Object.class),
                        buildingSettingsHeader,true);
            }
        }
        Class<?> edgeType = symbols.hasAlias("edge_enum", "") ? symbols.type("edge_enum") : int.class;
        Method gradient=symbols.method("lqf0","J",modifier,scroll,edgeType,long.class,boolean.class,composer,int.class);
        gradient.setAccessible(true);
        module.glassHook(gradient,chain->{
            Object result=chain.proceed();
            Object edgeArg=chain.getArg(2);
            int edge=edgeArg instanceof Enum<?> ? ((Enum<?>)edgeArg).ordinal()+1 : (Integer)edgeArg;
            Object collector=null;
            if(edge==2 && Boolean.TRUE.equals(buildingConversationFooter.get()))collector=collect;
            else if(edge==1 && Boolean.TRUE.equals(buildingTopBar.get()))collector=collectTop;
            else if(Integer.valueOf(edge).equals(buildingSidebarEdge.get()))collector=collectSidebar;
            else if(Boolean.TRUE.equals(buildingSettingsSearch.get()) || Boolean.TRUE.equals(buildingSettingsHeader.get()))
                collector=collectSettings;
            if(collector!=null){
                try{
                    fold.invoke(result,0,collector);
                    if(collector==collectSidebar || collector==collectSettings)base=module.glassTheme(chain.getArg(5));
                }catch(Throwable error){module.glassError("Cannot track shared edge material",error);}
            }
            return result;
        });
        Method bottom=symbols.method("c1c0","o",modifier,scroll,long.class,boolean.class,boolean.class,
                composer,int.class,int.class);
        module.glassDeopt(bottom);
    }

    private <T> void scope(Method method,ThreadLocal<T> state,T value){
        method.setAccessible(true);
        module.glassHook(method,chain->{
            T previous=state.get();
            state.set(value);
            try{return chain.proceed();}
            finally{if(previous==null)state.remove();else state.set(previous);}
        });
    }

    /** Target the sidebar's own content modifier, including its independent shaped background. */
    private void installExactSurfaceHooks(Class<?> modifier,Method sentry)throws Exception{
        Method sidebar=null;
        boolean sharedGradient=symbols.usesSharedGradient();
        int modifierIndex=sharedGradient?10:8;
        int composerIndex=modifierIndex+1;
        int flagsIndex=sharedGradient?13:10;
        for(Method m:symbols.methodOwner("t0u","c").getDeclaredMethods()){
            Class<?>[] p=m.getParameterTypes();
            if(m.getName().equals(symbols.methodName("t0u","c")) && p.length==flagsIndex+1 && p[modifierIndex]==modifier)sidebar=m;
        }
        if(sidebar==null)throw new NoSuchMethodException("Sidebar content background");
        sidebar.setAccessible(true);
        module.glassHook(sidebar,chain->{
            try{base=module.glassTheme(chain.getArg(composerIndex));}catch(Throwable error){module.glassError("Cannot read sidebar theme",error);}
            Object[] args=chain.getArgs().toArray();
            args[modifierIndex]=sentry.invoke(null,args[modifierIndex],"FlowSidebarMaterialSurface");
            int shift=sharedGradient?0:24;
            args[flagsIndex]=((Integer)args[flagsIndex]&~(7<<shift))|(4<<shift);
            return chain.proceed(args);
        });
        // Style the actual animated indicator created inside p5y0, preserving its Animatable
        // offset and animated width. A static background on the selected tab causes a jump.
        Method row=symbols.method("p5y0","invoke",Object.class,Object.class,Object.class);
        row.setAccessible(true);
        module.glassHook(row,chain->{
            Boolean previous=buildingModeRow.get();buildingModeRow.set(true);
            try{return chain.proceed();}
            finally{if(previous==null)buildingModeRow.remove();else buildingModeRow.set(previous);}
        });
        Class<?> composerImplType = symbols.type("p550");
        boolean reorderedIndicator = symbols.uses321Signatures() && !symbols.uses328Signatures();
        Method indicator;
        try {
            indicator = reorderedIndicator
                    ? symbols.method("vb6","z",modifier,modifier,composerImplType,int.class,boolean.class)
                    : symbols.method("vb6","z",int.class,composerImplType,modifier,modifier,boolean.class);
        } catch (NoSuchMethodException swapped) {
            reorderedIndicator = !reorderedIndicator;
            indicator = reorderedIndicator
                    ? symbols.method("vb6","z",modifier,modifier,composerImplType,int.class,boolean.class)
                    : symbols.method("vb6","z",int.class,composerImplType,modifier,modifier,boolean.class);
        }
        final int rowModifier = reorderedIndicator ? 0 : 2;
        final int selectionModifier = reorderedIndicator ? 1 : 3;
        final int composerArgument = reorderedIndicator ? 2 : 1;
        indicator.setAccessible(true);
        module.glassHook(indicator,chain->{
            if(!Boolean.TRUE.equals(buildingModeRow.get()))return chain.proceed();
            int role=((Integer)fold.invoke(chain.getArg(rowModifier),0,inspectTags)) & ROLE_MASK;
            if(role!=GlassPolicy.MODE_TRACK && role!=GlassPolicy.SWITCH)return chain.proceed();
            try{base=module.glassTheme(chain.getArg(composerArgument));}catch(Throwable error){module.glassError("Cannot read mode indicator theme",error);}
            Object[] args=chain.getArgs().toArray();
            args[selectionModifier]=sentry.invoke(null,args[selectionModifier],"FlowModeSelectionIndicator");
            kinds.clear();
            return chain.proceed(args);
        });
    }

    private void installComposerFadeHook(Class<?> bridge)throws Exception{
        Method content=bridge.getDeclaredMethod("a");content.setAccessible(true);
        Class<?> fadeType=symbols.type("au00");
        Method fade=symbols.method("au00","W0",bridge);fade.setAccessible(true);
        Field direction=field(fadeType,"o"),extended=field(fadeType,"q");
        Method metrics=symbols.method("au00","w1");metrics.setAccessible(true);
        Class<?> metricType=symbols.type("vox0");
        Method reverse=metricType.getMethod("a"),startDistance=metricType.getMethod("c"),endDistance=metricType.getMethod("d");
        reverse.setAccessible(true);startDistance.setAccessible(true);endDistance.setAccessible(true);
        scrollStart = startDistance;
        scrollEnd = endDistance;
        module.glassHook(fade,chain->{
            Context c=current.get();
            Object node=chain.getThisObject();boolean footer=footerGradients.owns(node),topOwner=topGradients.owns(node);
            boolean settings=settingsGradients.owns(node) || c!=null && inSettingsScope(c);
            boolean sidebar=sidebarGradients.owns(node);
            boolean top=topOwner && (settings || module.glassBottomScrimActive());
            if(footer || topOwner || settings || sidebar){
                try{rememberScrollState(metrics.invoke(node));}catch(Throwable ignored){}
            }
            if(module.glassCollecting() && (footer || top || settings || sidebar || c!=null && isChatBoundaryFade(c))){
                boolean drawFrostedEdge = module.footerFrostedConfigured()
                        && !module.liquidGlassConfigured()
                        && (sceneBackdrop == null || !sceneBackdrop.isRecording());
                if((footer || top || settings || sidebar) && drawFrostedEdge){
                    track(node);
                    if(c!=null)track(c.node);
                    try{
                        Object scope=chain.getArg(0);
                        if(c==null || c.node!=node){
                            c=new Context();c.node=node;c.coordinator=nodeCoordinator.invoke(null,node,4);
                        }
                        Object params=drawParams.get(scopeDraw.get(scope));long size=paramsSize.getLong(params);
                        int edge=direction.getType()==int.class
                                ? direction.getInt(node)
                                : ((Enum<?>)direction.get(node)).ordinal()+1;
                        Object scroll=metrics.invoke(node);
                        boolean reversed=(Boolean)reverse.invoke(scroll);
                        float distance=((Number)((edge==1)!=reversed?startDistance:endDistance).invoke(scroll)).floatValue();
                        FooterFrostedGeometry geometry=FooterFrostedGeometry.create(lo(size),module.glassDensity(),edge,extended.getBoolean(node),distance);
                        if(geometry!=null && geometry.alpha>0){
                            ensureBackdrop(c);locate(c);
                            FooterFrostedRenderer material=footerMaterials.get(node);
                            if(material==null){material=new FooterFrostedRenderer();footerMaterials.put(node,material);}
                            material.draw(canvas(scope),geometry,hi(size),c.x,c.y,backdrop,viewportWidth,viewportHeight,base,
                                    module.glassSpeed(),module.glassStrength(),frameTime,module.glassDensity(),module.glassBlur(),module.glassTint());
                        }
                    }catch(Throwable error){module.glassError("Cannot draw frosted scroll edge region",error);}
                } else if ((footer || top || settings || sidebar) && module.liquidGlassConfigured()
                        && sceneBackdrop != null && !sceneBackdrop.isRecording()) {
                    sceneBackdrop.invalidateFrame();
                    if (detectScrollMotion()) {
                        module.noteProgrammaticScroll(SystemClock.uptimeMillis());
                    }
                }
                // This node adds an elevatedContentGradient outside its content bounds.
                // Scrolling changes the gradient's alpha even while the IME is hidden.
                // Keep foreground content above the optional glass; never restore the black gradient.
                content.invoke(chain.getArg(0));return null;
            }
            return chain.proceed();
        });
    }

    private void rememberScrollState(Object scroll) {
        if (scroll == null) return;
        for (int i = scrollStates.size() - 1; i >= 0; i--) {
            Object existing = scrollStates.get(i).get();
            if (existing == null) scrollStates.remove(i);
            else if (existing == scroll) return;
        }
        scrollStates.add(new WeakReference<>(scroll));
    }

    private boolean detectScrollMotion() {
        if (scrollStart == null || scrollEnd == null || scrollStates.isEmpty()) return false;
        float sum = 0f;
        boolean any = false;
        for (int i = scrollStates.size() - 1; i >= 0; i--) {
            Object scroll = scrollStates.get(i).get();
            if (scroll == null) {
                scrollStates.remove(i);
                continue;
            }
            try {
                float s = ((Number) scrollStart.invoke(scroll)).floatValue();
                float e = ((Number) scrollEnd.invoke(scroll)).floatValue();
                if (Float.isFinite(s)) sum += s;
                if (Float.isFinite(e)) sum += e * 0.37f;
                any = true;
            } catch (Throwable ignored) {
            }
        }
        if (!any) return false;
        boolean moved = !Float.isNaN(lastScrollSignature) && Math.abs(sum - lastScrollSignature) > 0.25f;
        lastScrollSignature = sum;
        if (moved) {
            pendingScrollMoved = true;
            if (sceneBackdrop != null) sceneBackdrop.invalidateFrame();
            windowBackdrop.invalidate();
        }
        return moved;
    }

    boolean pollScrollMotion() {
        boolean moved = detectScrollMotion() || pendingScrollMoved;
        pendingScrollMoved = false;
        return moved;
    }

    private void installClearComposerShadows(Class<?> bridge,Class<?> coordinator) {
        try {
            Class<?> dropShadowPainter = Class.forName("androidx.compose.ui.graphics.shadow.DropShadowPainter", false, loader);
            for (Method m : dropShadowPainter.getDeclaredMethods()) {
                Class<?>[] params = m.getParameterTypes();
                if (m.getReturnType() == void.class && params.length == 1 && params[0].isAssignableFrom(bridge)) {
                    m.setAccessible(true);
                    module.glassHook(m, chain -> {
                        if (isClearComposerShadowScope(chain.getArg(0))) {
                            logComposerShadow();
                            return null;
                        }
                        return chain.proceed();
                    });
                    module.glassDeopt(m);
                    break;
                }
            }
        } catch (ClassNotFoundException ignored) {
            // Older Compose runtimes predate DropShadowPainter.
        } catch (RuntimeException error) {
            module.glassError("Cannot attach DropShadowPainter hook", error);
        }

        if (autoMode || !symbols.uses328Signatures()) return;
        try {
            Method content = bridge.getDeclaredMethod("a");
            content.setAccessible(true);
            for (String shadowOwner : new String[]{"bf71", "h0u"}) {
                try {
                    Method shadow = symbols.method(shadowOwner, "W0", bridge);
                    shadow.setAccessible(true);
                    module.glassHook(shadow, chain -> {
                        if (isClearComposerShadowScope(chain.getArg(0))) {
                            logComposerShadow();
                            content.invoke(chain.getArg(0));
                            return null;
                        }
                        return chain.proceed();
                    });
                    module.glassDeopt(shadow);
                } catch (ReflectiveOperationException ignored) {
                }
            }
            // Shadow-only renderers with a separate draw of the surface content.
            // 328..342 & 349.21 take (bridge, float); 349.19 swapped parameter order to (float, bridge).
            // 349+ split the shadow painter interface into two concrete implementations (ob60 + ob60_alt).
            for (String painterKey : new String[]{"ob60", "ob60_alt"}) {
                if ("ob60_alt".equals(painterKey) && !symbols.hasAlias("ob60_alt", "")) continue;
                try {
                    Class<?> painterClass = symbols.type(painterKey);
                    Method painter;
                    int scopeArg;
                    try {
                        painter = painterClass.getDeclaredMethod("b", bridge, float.class);
                        scopeArg = 0;
                    } catch (NoSuchMethodException swapped) {
                        painter = painterClass.getDeclaredMethod("b", float.class, bridge);
                        scopeArg = 1;
                    }
                    if (java.lang.reflect.Modifier.isAbstract(painter.getModifiers())) continue;
                    final int painterScopeArg = scopeArg;
                    painter.setAccessible(true);
                    module.glassHook(painter, chain -> {
                        if (!isClearComposerShadowScope(chain.getArg(painterScopeArg))) return chain.proceed();
                        logComposerShadow();
                        return null;
                    });
                    module.glassDeopt(painter);
                } catch (ReflectiveOperationException ignored) {
                }
            }
        } catch (ReflectiveOperationException | RuntimeException error) {
            module.glassError("Cannot attach composer shadow painters",error);
        }

        try {
            Class<?> graphicsLayer = symbols.type("ec60");
            Class<?> backing = symbols.type("dgc0");
            Class<?> layerOwner = symbols.type("egc0");
            Field ownedLayer = symbols.field("qwj0","W1");
            Field layer = field(layerOwner,"a");
            Field backend = field(graphicsLayer,"a");
            Method size = coordinator.getDeclaredMethod("e");
            Method elevation = backing.getMethod("O");
            Method getAmbient = backing.getMethod(symbols.methodName("dgc0","m"));
            Method getSpot = backing.getMethod(symbols.methodName("dgc0","o"));
            ambientShadow = backing.getMethod(symbols.methodName("dgc0","p"),long.class);
            spotShadow = backing.getMethod(symbols.methodName("dgc0","t"),long.class);
            elevation.setAccessible(true);
            size.setAccessible(true);
            getAmbient.setAccessible(true);
            getSpot.setAccessible(true);
            ambientShadow.setAccessible(true);
            spotShadow.setAccessible(true);
            Method draw = symbols.method("qwj0","a1",symbols.type("wjf"),graphicsLayer);
            draw.setAccessible(true);
            module.glassHook(draw,chain->{
                try {
                    if (clearComposerShadows()) {
                        Object coordinates = chain.getThisObject();
                        Object owned = ownedLayer.get(coordinates);
                        if (owned != null && layerOwner.isInstance(owned)) {
                            Object target = backend.get(layer.get(owned));
                            if (((Number)elevation.invoke(target)).floatValue() > 0f) {
                                long packed = (Long)size.invoke(coordinates);
                                Context scope = tempShadowScope;
                                scope.coordinator=coordinates;
                                scope.kind=-1;
                                scope.width=(int)(packed>>>32);
                                scope.height=(int)packed;
                                if (ownsComposerShadow(scope)) {
                                    long ambient=(Long)getAmbient.invoke(target), spot=(Long)getSpot.invoke(target);
                                    if (ambient!=0 || spot!=0) {
                                        long[] colors=composerShadowColors.get(target);
                                        if (colors==null) {
                                            colors=new long[]{ambient,spot};
                                            composerShadowColors.put(target,colors);
                                        } else {
                                            if (ambient!=0) colors[0]=ambient;
                                            if (spot!=0) colors[1]=spot;
                                        }
                                        // The elevation and outline still determine stacking and clipping.
                                        ambientShadow.invoke(target,0L);
                                        spotShadow.invoke(target,0L);
                                        logComposerShadow();
                                    }
                                } else {
                                    long[] colors=composerShadowColors.remove(target);
                                    if (colors!=null) {
                                        ambientShadow.invoke(target,colors[0]);
                                        spotShadow.invoke(target,colors[1]);
                                    }
                                }
                            }
                        }
                    }
                } catch (Exception error) {
                    module.glassError("Cannot update composer layer shadow",error);
                }
                return chain.proceed();
            });
        } catch (ReflectiveOperationException | RuntimeException error) {
            module.glassError("Cannot attach composer layer shadow",error);
        }
    }

    private void logComposerShadow() {
        if (!loggedComposerShadow) {
            loggedComposerShadow=true;
            android.util.Log.i("FlowLiquidGlass","Native composer shadow suppressed");
        }
    }

    private boolean clearComposerShadows() {
        return module.liquidGlassConfigured();
    }

    private boolean isClearComposerShadowScope(Object scope) {
        if (!clearComposerShadows()) return false;
        try {
            Context c=current.get();
            Object node=scopeNode.get(scope);
            if (node==null) return false;
            if (c==null || c.node!=node) {
                if (nodeCoordinator == null) return false;
                c=new Context();
                c.node=node;
                c.coordinator=nodeCoordinator.invoke(null,node,4);
                Object params=drawParams.get(scopeDraw.get(scope));
                long size=paramsSize.getLong(params);
                c.width=hi(size);c.height=lo(size);
            }
            if (c.coordinator==null || !ownsComposerShadow(c)) return false;
            track(node);
            return true;
        } catch (Exception error) {
            module.glassError("Cannot read clear composer shadow scope",error);
            return false;
        }
    }

    private boolean ownsComposerShadow(Context scope)throws Exception{
        Object ln = scope.coordinator == null ? null : layout.get(scope.coordinator);
        int iw = Math.round(scope.width), ih = Math.round(scope.height);
        Object chain = ln == null ? null : modifiers.get(ln);
        if (ln != null) {
            CachedShadow cached = shadowDecisions.get(ln);
            if (cached != null && cached.chain == chain && cached.w == iw && cached.h == ih) {
                return cached.clear;
            }
        }
        float density = module.glassDensity();
        int role = kind(scope);
        boolean result = false;
        if (role == GlassPolicy.INPUT) {
            result = module.composerOptics().centerOpacity(false) == 0f
                    && GlassPolicy.composerShadowSurface(scope.width, scope.height, density);
        } else if (role == GlassPolicy.PILL || role == GlassPolicy.BUTTON || role == GlassPolicy.SWITCH
                || role == GlassPolicy.SELECTED_TAB || role == GlassPolicy.COMPOSER_MENU
                || role == GlassPolicy.MENU || role == GlassPolicy.SETTINGS_CARD) {
            result = GlassPolicy.liquidShadowSurface(role, scope.width, scope.height, density);
        } else if (role == GlassPolicy.NONE
                && module.composerOptics().centerOpacity(false) == 0f
                && GlassPolicy.composerShadowSurface(scope.width, scope.height, density)) {
            Object cursor = ln;
            for (int depth = 0; depth < 14 && cursor != null; depth++) {
                Object cm = modifiers.get(cursor);
                if (cm != null && (((Integer) fold.invoke(cm, 0, inspectTags)) & COMPOSER_HOST) != 0) {
                    result = true;
                    break;
                }
                cursor = parent.invoke(cursor);
            }
        }
        if (!result && (scope.inCodexTopBar || scope.inCodexHome || (scope.inSettings && !scope.sidebar))
                && scope.height >= 48f * density && scope.height <= 240f * density
                && (viewportWidth <= 0f || scope.width >= viewportWidth * 0.85f)) {
            locate(scope);
            if (scope.y <= 40f * density) result = true;
        }
        if (ln != null) shadowDecisions.put(ln, new CachedShadow(chain, iw, ih, result));
        return result;
    }

    private void restoreComposerShadowColors() {
        if (composerShadowColors.isEmpty()) return;
        for (Map.Entry<Object,long[]> entry : composerShadowColors.entrySet()) {
            try {
                ambientShadow.invoke(entry.getKey(),entry.getValue()[0]);
                spotShadow.invoke(entry.getKey(),entry.getValue()[1]);
            } catch (ReflectiveOperationException | RuntimeException error) {
                module.glassError("Cannot restore composer layer shadow",error);
            }
        }
        composerShadowColors.clear();
    }

    private boolean inSettingsScope(Context c)throws Exception{
        Object cursor=layout.get(c.coordinator);
        for(int i=0;i<32 && cursor!=null;i++){
            if(Boolean.TRUE.equals(fold.invoke(modifiers.get(cursor),false,inspectSettingsScope)))return true;
            cursor=parent.invoke(cursor);
        }
        return false;
    }

    private boolean isChatBoundaryFade(Context c)throws Exception{
        int role=kind(c);
        // OrbitNavigationBarScrim lives outside the conversation scaffold and deliberately
        // has EXCLUDE role. Match only this bottom gradient, not arbitrary Scrim-tagged UI.
        if(role==GlassPolicy.EXCLUDE && module.glassBottomScrimActive()){
            Object cursor=layout.get(c.coordinator);
            for(int i=0;i<32 && cursor!=null;i++){
                if(Boolean.TRUE.equals(fold.invoke(modifiers.get(cursor),false,inspectBottomScrim)))return true;
                cursor=parent.invoke(cursor);
            }
        }
        boolean chatRoot=false;
        if(role!=GlassPolicy.INPUT && !GlassPolicy.isMenu(role) && role!=GlassPolicy.EXCLUDE && role!=GlassPolicy.PLAIN_BUTTON){
            Object cursor=layout.get(c.coordinator);
            for(int i=0;i<32 && cursor!=null;i++){
                if(Boolean.TRUE.equals(fold.invoke(modifiers.get(cursor),false,inspectChatRoot))){chatRoot=true;break;}
                cursor=parent.invoke(cursor);
            }
        }
        return GlassPolicy.suppressBoundaryFade(role,chatRoot);
    }

    private void installPanelPathHook(Class<?> wrapper,Class<?> paint)throws Exception{
        Class<?> pathType=symbols.type("sw2");
        Field nativePath=symbols.field("sw2","a");
        Method draw=symbols.method("ol2","o",pathType,paint);
        draw.setAccessible(true);
        module.glassHook(draw,chain->{
            boolean handled=false;
            try{
                Context c=current.get();
                boolean recording = sceneBackdrop!=null && sceneBackdrop.isRecording();
                boolean notRecording = !recording;
                boolean glassActive = c!=null && module.glassConfigured() && notRecording;
                boolean flowActive = c!=null && module.flowVisualsEnabled() && notRecording;
                if(!glassActive && !flowActive && !(recording && c!=null && module.glassConfigured())) return chain.proceed();
                Paint p=(Paint)nativePaint.get(chain.getArg(1));
                // Fast-reject stroke/colorFilter icons; allow gradient shader only for bottom fade scrims.
                if(p==null || p.getStyle()!=Paint.Style.FILL || p.getColorFilter()!=null) {
                    return chain.proceed();
                }
                if(p.getShader()!=null){
                    if(notRecording && glassActive){
                        Path sp=(Path)nativePath.get(chain.getArg(0));
                        if(sp!=null && !sp.isInverseFillType()){
                            int sRole=kind(c);
                            if(!c.sidebar && !GlassPolicy.isMenu(sRole) && sRole!=GlassPolicy.SETTINGS_CARD && !c.inTabBarContent){
                                RectF sRect=tempPathRect;
                                sp.computeBounds(sRect,true);
                                float d=module.glassDensity();
                                if(sRect.width()>=c.width*0.85f && (viewportWidth<=0f || sRect.width()>=viewportWidth*0.88f)
                                        && sRect.height()<=240f*d){
                                    locate(c);
                                    if(viewportHeight>0f && c.y+sRect.top>=viewportHeight*0.65f){
                                        track(c.node);
                                        return null;
                                    }
                                }
                            }
                        }
                    }
                    return chain.proceed();
                }
                if(recording){
                    int role=kind(c);
                    if(role!=GlassPolicy.NONE && role!=GlassPolicy.EXCLUDE && role!=GlassPolicy.PLAIN_BUTTON){
                        sceneBackdrop.noteDeferredInvalidation(c.node);
                        track(c.node);
                    }
                    return chain.proceed();
                }
                Path path=(Path)nativePath.get(chain.getArg(0));
                if(path==null || path.isInverseFillType()) return chain.proceed();
                int role=kind(c);
                RectF rect=tempPathRect;
                boolean boundsComputed=false;
                if(flowActive && c.inSimpleDot && !c.sidebar && !GlassPolicy.isMenu(role)){
                    if(isSolidFill(p)){
                        path.computeBounds(rect,true); boundsComputed=true;
                        float density=module.glassDensity();
                        int color=p.getColor();
                        int r=(color>>>16)&255,g=(color>>>8)&255,b=color&255;
                        if((color>>>24)>=220 && Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b))<=42
                                && rect.width()>=c.width*0.88f && rect.height()>=c.height*0.65f
                                && rect.width()>=260f*density && rect.height()>=360f*density
                                && (viewportWidth<=0f || rect.width()>=viewportWidth*0.85f)
                                && (viewportHeight<=0f || rect.height()>=viewportHeight*0.55f)){
                            Canvas targetCanvas=(Canvas)nativeCanvas.get(chain.getThisObject());
                            track(c.node);
                            int saved=targetCanvas.save();
                            try{
                                targetCanvas.clipPath(path);
                                module.drawFlowSurface(targetCanvas,Math.max(c.width,rect.right),Math.max(c.height,rect.bottom),color,c.node);
                            }finally{
                                targetCanvas.restoreToCount(saved);
                            }
                            handled=true;
                        }
                    }
                }
                if(!handled && flowActive && (c.inCodexHome || c.inImagesTab)
                        && !c.sidebar && !GlassPolicy.isMenu(role) && role!=GlassPolicy.INPUT){
                    if(!boundsComputed){path.computeBounds(rect,true); boundsComputed=true;}
                    if(isFullScreenNeutralBacking(c,rect,p,module.glassDensity())){
                        track(c.node);
                        handled=true;
                    }
                }
                if(!handled && glassActive && (c.inCodexTopBar || c.inCodexHome || (c.inSettings && !c.sidebar && !GlassPolicy.isMenu(role)))){
                    if(!boundsComputed){path.computeBounds(rect,true); boundsComputed=true;}
                    if(isCodexTopBarBackdrop(c,rect,p,module.glassDensity())){
                        track(c.node);
                        handled=true;
                    }
                }
                if(!handled && glassActive && (GlassPolicy.isMenu(role) || role==GlassPolicy.SETTINGS_CARD
                        || (role==GlassPolicy.USER_BUBBLE && module.bubbleGlassEnabled())
                        || (role==GlassPolicy.CODE_BLOCK && module.codeBlockGlassEnabled())
                        || role==GlassPolicy.INPUT || role==GlassPolicy.PILL
                        || role==GlassPolicy.MODE_TRACK || role==GlassPolicy.SELECTED_TAB)){
                    if(!boundsComputed){path.computeBounds(rect,true);}
                    float density=module.glassDensity();
                    // Handle resized composer outlines as well as drawer panels; keep icon and text paths intact.
                    if(isSolidFill(p) && path.isConvex()
                            && GlassPolicy.panelPathEligible(role,rect.width(),rect.height(),c.width,c.height,density,p.getColor(),Palette.isDark(base))){
                        track(c.node);ensureBackdrop(c);
                        if(ready(role)){
                            locate(c);
                            handled=drawSurface(c,(Canvas)nativeCanvas.get(chain.getThisObject()),rect,0,0,p.getColor(),false,path);
                        }
                    }
                }
            }catch(Throwable error){module.glassError("Cannot draw shaped sidebar material",error);}
            return handled?null:chain.proceed();
        });
    }

    private void drawRestingTabPill(Canvas canvas, RectF rect, float radius, float density, boolean dark) {
        if (canvas == null || rect.width() <= 0f || rect.height() <= 0f) return;
        float r = Math.min(radius, Math.min(rect.width(), rect.height()) * 0.5f);
        // Subtle luminous translucent glass fill: lets Flow & liquid glass shine through while marking active tab.
        restingPillFill.setColor(dark ? 0x26FFFFFF : 0x44FFFFFF);
        canvas.drawRoundRect(rect, r, r, restingPillFill);
        // Delicate inner top sheen highlight.
        float inset = Math.max(0.75f * density, 1f);
        restingPillInset.set(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset);
        float innerR = Math.max(0f, r - inset);
        restingPillFill.setColor(dark ? 0x12FFFFFF : 0x28FFFFFF);
        canvas.drawRoundRect(restingPillInset, innerR, innerR, restingPillFill);
        // Crisp glass specular hairline rim.
        restingPillStroke.setStrokeWidth(Math.max(0.85f * density, 1f));
        restingPillStroke.setColor(dark ? 0x4CFFFFFF : 0xA8FFFFFF);
        canvas.drawRoundRect(restingPillInset, innerR, innerR, restingPillStroke);
        if (!dark) {
            // Very soft outer contrast whisper on light backgrounds so the capsule edge stays legible.
            restingPillStroke.setStrokeWidth(Math.max(0.5f * density, 0.75f));
            restingPillStroke.setColor(0x16000000);
            canvas.drawRoundRect(rect, r, r, restingPillStroke);
        }
    }

    private boolean isInFlowScreen(Context c)throws Exception{
        Object cursor=layout.get(c.coordinator);
        for(int i=0;i<24 && cursor!=null;i++){
            if(Boolean.TRUE.equals(fold.invoke(modifiers.get(cursor),false,inspectChatRoot)))return true;
            cursor=parent.invoke(cursor);
        }
        return false;
    }

    private boolean isNeutralSolidFill(Paint p)throws Exception{
        if(!isSolidFill(p))return false;
        int color=p.getColor();
        int r=(color>>>16)&255,g=(color>>>8)&255,b=color&255;
        return (color>>>24)>=180 && Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b))<=42;
    }

    private boolean isFullScreenNeutralBacking(Context c,RectF rect,Paint p,float density)throws Exception{
        if(!isSolidFill(p))return false;
        if(rect.width()<c.width*0.85f || rect.height()<c.height*0.65f)return false;
        if(rect.width()<260f*density || rect.height()<360f*density)return false;
        if(viewportWidth>0f && rect.width()<viewportWidth*0.88f)return false;
        if(viewportHeight>0f && rect.height()<viewportHeight*0.65f)return false;
        int color=p.getColor();
        int r=(color>>>16)&255,g=(color>>>8)&255,b=color&255;
        return (color>>>24)>=220 && Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b))<=42;
    }

    private boolean hasTabBarPillModifier(Context c)throws Exception{
        if(inspectTabBarPill==null)return true;
        if(c==null || c.coordinator==null)return false;
        Object node=layout.get(c.coordinator);
        if(node==null)return false;
        Object chain=modifiers.get(node);
        CachedTabBarPill cached=tabBarPillCache.get(node);
        if(cached!=null && cached.chain==chain)return cached.hasPill;
        boolean hasPill=Boolean.TRUE.equals(fold.invoke(chain,Boolean.FALSE,inspectTabBarPill));
        tabBarPillCache.put(node,new CachedTabBarPill(chain,hasPill));
        return hasPill;
    }

    private boolean isCodexTopBarBackdrop(Context c,RectF rect,Paint p,float density)throws Exception{
        if(!c.inCodexTopBar && !c.inCodexHome && !(c.inSettings && !c.sidebar))return false;
        if(rect.width()<c.width*0.85f || (viewportWidth>0f && rect.width()<viewportWidth*0.85f))return false;
        if(rect.height()<48f*density || rect.height()>240f*density)return false;
        boolean hasGradient = p.getStyle()==Paint.Style.FILL && p.getShader()!=null && p.getColorFilter()==null;
        if(!hasGradient){
            if(!isSolidFill(p))return false;
            int color=p.getColor();
            int a=color>>>24;
            int minAlpha=(c.inCodexTopBar || (c.inSettings && !c.sidebar)) ? 20 : 180;
            if(a<minAlpha)return false;
            int r=(color>>>16)&255,g=(color>>>8)&255,b=color&255;
            if(Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b))>42)return false;
            boolean dark=Palette.isDark(base);
            if(a>=180 && ((!dark && Math.min(r,Math.min(g,b))<165) || (dark && Math.max(r,Math.max(g,b))>95)))return false;
        }
        locate(c);
        return c.y+rect.top<=40f*density;
    }

    private boolean isSolidFill(Paint paint)throws Exception{
        if(paint.getStyle()!=Paint.Style.FILL || paint.getShader()!=null || paint.getColorFilter()!=null)return false;
        // Blend passes can erase, mask or reveal content even when their paint color looks like a background.
        if(paint.getXfermode()==null)return true;
        if(android.os.Build.VERSION.SDK_INT>=29){
            return paint.getBlendMode()==android.graphics.BlendMode.SRC_OVER;
        }
        Object mode=paintBlendMode.invoke(paint);
        return mode instanceof Enum<?> && ((Enum<?>)mode).name().equals("SRC_OVER");
    }

    private static Field field(Class<?> type,String name)throws NoSuchFieldException{Field f=type.getDeclaredField(name);f.setAccessible(true);return f;}
    private static Object objectMethod(Object proxy,Method method,Object[] args){
        if(method.getName().equals("equals"))return proxy==args[0];
        if(method.getName().equals("hashCode"))return System.identityHashCode(proxy);
        return "ChatGPTFlowGlass";
    }
    private static float hi(long packed){return Float.intBitsToFloat((int)(packed>>>32));}
    private static float lo(long packed){return Float.intBitsToFloat((int)packed);}
    private Canvas canvas(Object scope)throws Exception{
        Object params=drawParams.get(scopeDraw.get(scope));
        return (Canvas)nativeCanvas.get(paramsCanvas.get(params));
    }
    private int kind(Context c)throws Exception{
        if(c.kind>=0)return c.kind;
        Object node=layout.get(c.coordinator);
        Object currentChain=modifiers.get(node);
        CachedKind cached=kinds.get(node);
        if(cached!=null && cached.chain==currentChain){
            c.kind=cached.kind;c.sidebar=cached.sidebar;c.inSettings=cached.inSettings;
            c.inTabBar=cached.inTabBar;c.inTabBarContent=cached.inTabBarContent;
            c.inCodexTopBar=cached.inCodexTopBar;c.inCodexHome=cached.inCodexHome;
            c.inCodexHostSelector=cached.inCodexHostSelector;
            c.inSimpleDot=cached.inSimpleDot;c.inImagesTab=cached.inImagesTab;c.inDotRoom=cached.inDotRoom;
            c.inSearchBar=cached.inSearchBar;
            c.inAiThinking=cached.inAiThinking;c.inAiStreamingText=cached.inAiStreamingText;
            c.inWaveform=cached.inWaveform;c.inPopupCard=cached.inPopupCard;
            return cached.kind;
        }
        Object cursor=node;int kind=GlassPolicy.NONE, ancestry=0;
        for(int i=0;i<18 && cursor!=null;i++){
            Object nodeMods=modifiers.get(cursor);
            if(nodeMods!=null){
                int classified=(Integer)fold.invoke(nodeMods,0,inspectTags);
                int local = classified & ROLE_MASK;
                ancestry |= classified & ~ROLE_MASK;
                if(local==GlassPolicy.EXCLUDE){kind=local;break;}
                // Child controls and a resized composer keep their own role instead of inheriting a broad ancestor role.
                kind=GlassPolicy.inherit(kind,local);
            }
            cursor=parent.invoke(cursor);
        }
        if(kind==GlassPolicy.NONE && popupOwner(node))kind=GlassPolicy.MENU;
        if(kind==GlassPolicy.MENU && (ancestry & (ATTACHMENT_HOST | POPUP_CARD)) == (ATTACHMENT_HOST | POPUP_CARD)){
            kind=GlassPolicy.COMPOSER_MENU;
        }
        boolean isSidebar = (ancestry & SIDEBAR_HOST) != 0;
        boolean inSettings = kind == GlassPolicy.SETTINGS_CARD || (ancestry & SETTINGS_HOST) != 0;
        boolean inTabBar = (ancestry & TAB_BAR_HOST) != 0;
        boolean inTabBarContent = (ancestry & TAB_BAR_CONTENT) != 0;
        boolean inCodexTopBar = (ancestry & CODEX_TOP_BAR) != 0;
        boolean inCodexHome = (ancestry & CODEX_HOME_HOST) != 0;
        boolean inCodexHostSelector = (ancestry & CODEX_HOST_SELECTOR) != 0;
        boolean inSimpleDot = (ancestry & SIMPLE_DOT_HOST) != 0;
        boolean inImagesTab = (ancestry & IMAGES_TAB_HOST) != 0;
        boolean inDotRoom = (ancestry & DOT_ROOM_HOST) != 0;
        boolean inSearchBar = (ancestry & SEARCH_BAR_HOST) != 0;
        boolean inAiThinking = (ancestry & AI_THINKING_HOST) != 0;
        boolean inAiStreamingText = (ancestry & AI_STREAMING_TEXT_HOST) != 0;
        boolean inWaveform = (ancestry & WAVEFORM_HOST) != 0;
        boolean inPopupCard = (ancestry & POPUP_CARD) != 0;
        kinds.put(node,new CachedKind(currentChain,kind,isSidebar,inSettings,inTabBar,inTabBarContent,inCodexTopBar,inCodexHome,inCodexHostSelector,inSimpleDot,inImagesTab,inDotRoom,inSearchBar,inAiThinking,inAiStreamingText,inWaveform,inPopupCard));
        c.kind=kind;c.sidebar=isSidebar;c.inSettings=inSettings;c.inTabBar=inTabBar;c.inTabBarContent=inTabBarContent;c.inCodexTopBar=inCodexTopBar;c.inCodexHome=inCodexHome;c.inCodexHostSelector=inCodexHostSelector;c.inSimpleDot=inSimpleDot;c.inImagesTab=inImagesTab;c.inDotRoom=inDotRoom;c.inSearchBar=inSearchBar;c.inAiThinking=inAiThinking;c.inAiStreamingText=inAiStreamingText;c.inWaveform=inWaveform;c.inPopupCard=inPopupCard;
        return kind;
    }
    private float[] screenPosition(Object coordinator)throws Exception{
        Object owner=layoutOwner.get(layout.get(coordinator));
        float sx, sy;
        if(owner != null && owner == backdropViewRef.get()){
            sx = originX; sy = originY;
        } else {
            tempScreen[0]=0; tempScreen[1]=0;
            if(owner instanceof View)((View)owner).getLocationOnScreen(tempScreen);
            sx = tempScreen[0]; sy = tempScreen[1];
        }
        if(position==null){
            tempPos[0]=sx; tempPos[1]=sy;
            return tempPos;
        }
        long p=(Long)position.invoke(coordinator,0L);
        tempPos[0]=hi(p)+sx;
        tempPos[1]=lo(p)+sy;
        return tempPos;
    }
    private void locate(Context c)throws Exception{float[] p=screenPosition(c.coordinator);c.x=p[0]-originX;c.y=p[1]-originY;}
    private boolean popupOwner(Object node)throws Exception{
        Object owner=layoutOwner.get(node);
        if(!(owner instanceof View))return false;
        View cursor=(View)owner;
        float minMenuSize = 72f * module.glassDensity();
        for(int i=0;i<14 && cursor!=null;i++){
            String name=cursor.getClass().getName().toLowerCase(java.util.Locale.ROOT);
            if(name.contains("popuplayout") || name.contains("popupdecorview") || name.contains("dialoglayout")){
                // Ignore tiny Compose CursorHandle / SelectionHandle popups so dragging the teardrop never enters MENU paths.
                int vw = cursor.getWidth(), vh = cursor.getHeight();
                if (vw > 0 && vh > 0 && vw < minMenuSize && vh < minMenuSize) return false;
                return true;
            }
            for(NativePopup popup:popups.values())if(popup.content.get()==cursor)return true;
            ViewParent parent=cursor.getParent();cursor=parent instanceof View?(View)parent:null;
        }
        return false;
    }
    private boolean alreadyInjected(Context c,RectF r){
        for(Context p=c.previous;p!=null;p=p.previous){
            RectF a=p.injected;
            if(a!=null && Math.abs(a.left-c.x-r.left)<2 && Math.abs(a.top-c.y-r.top)<2
                    && Math.abs(a.width()-r.width())<2 && Math.abs(a.height()-r.height())<2)return true;
        }
        return false;
    }
    private boolean drawSurface(Context c,Canvas canvas,RectF rect,float rx,float ry,int color,boolean selected)throws Exception{
        return drawSurface(c,canvas,rect,rx,ry,color,selected,null);
    }
    private boolean drawSurface(Context c,Canvas canvas,RectF rect,float rx,float ry,int color,boolean selected,Path outline)throws Exception{
        float density=module.glassDensity();
        int liquidRole = module.liquidGlassConfigured() ? c.kind : GlassPolicy.NONE;
        // Skip unrounded rectangular wrapper boxes inside PILL scopes (e.g. outer bar tray around SettingsSearchBar).
        if (liquidRole == GlassPolicy.PILL && outline == null && rx <= 0f && ry <= 0f) return false;
        boolean composer = GlassPolicy.composerLens(liquidRole,rect.width(),rect.height(),density);
        boolean menuPanel = (GlassPolicy.isMenu(liquidRole) || liquidRole == GlassPolicy.SETTINGS_CARD
                || liquidRole == GlassPolicy.CODE_BLOCK)
                && rect.width() >= 120f * density && rect.height() >= 72f * density;
        Context composerOwner = c;
        ComposerOptics optics = module.composerOptics();
        Object currentLayoutNode = c.coordinator == null ? null : layout.get(c.coordinator);
        if (composer) {
            boolean clearCenter = optics.centerOpacity(Palette.isDark(base)) == 0f;
            // Compose may paint the same backing in sibling draw modifiers or nested child RenderNodes
            // (e.g. ElevatedContent + ComposerWithEyebrow). Deduplicate both within and across layers.
            for (Context layer = c; layer != null; layer = layer.previous) {
                if (layer != c && kind(layer) != GlassPolicy.INPUT) break;
                composerOwner = layer;
                RectF old = layer.composerPainted;
                if (old != null && GlassPolicy.duplicateComposerBacking(color,clearCenter)
                        && GlassPolicy.sameComposerSurface(c.x+rect.left,c.y+rect.top,c.x+rect.right,c.y+rect.bottom,
                        old.left,old.top,old.right,old.bottom,density)) return true;
            }
            if (currentLayoutNode != null && GlassPolicy.duplicateComposerBacking(color, clearCenter)) {
                Object anc = parent.invoke(currentLayoutNode);
                for (int depth = 0; depth < 10 && anc != null; depth++) {
                    float[] ancSize = composerLenses.get(anc);
                    if (ancSize != null && Math.abs(rect.width() - ancSize[0]) < 14f * density
                            && Math.abs(rect.height() - ancSize[1]) < 14f * density) {
                        return true;
                    }
                    anc = parent.invoke(anc);
                }
            }
            if (!GlassPolicy.composerBackground(rect.width(),rect.height(),c.width,c.height,density,color)) return false;
        } else if (menuPanel && currentLayoutNode != null && GlassPolicy.duplicateComposerBacking(color, true)) {
            // Prevent BottomSheet / AlertDialog / PopupMenuCard / LibraryFileCard inner Surface + preview boxes
            // from stacking a second opaque/frosted backing inside an already-glassified card.
            Object anc = parent.invoke(currentLayoutNode);
            for (int depth = 0; depth < 8 && anc != null; depth++) {
                float[] ancSize = panelLenses.get(anc);
                if (ancSize != null && Math.abs(rect.width() - ancSize[0]) < 14f * density
                        && (Math.abs(rect.height() - ancSize[1]) < 14f * density
                            || ((liquidRole == GlassPolicy.SETTINGS_CARD || liquidRole == GlassPolicy.CODE_BLOCK)
                                && rect.height() <= ancSize[1] + 14f * density))) {
                    return true;
                }
                anc = parent.invoke(anc);
            }
        }
        GlassPress touch = module.glassPress();
        GravityTilt gravity = module.gravityTilt();
        float screenLeft = originX + c.x + rect.left;
        float screenTop = originY + c.y + rect.top;
        long time = SystemClock.uptimeMillis();
        // Never warp/re-rasterize the text composer on taps so placing or dragging the cursor stays 120Hz.
        boolean pressed = liquidRole != GlassPolicy.NONE && liquidRole != GlassPolicy.TAB_BAR
                && liquidRole != GlassPolicy.INPUT
                && touch.hits(screenLeft, screenTop, rect.width(), rect.height(), time);
        if (pressed && c.node != null && pressedNodeRef.get() != c.node) {
            pressedNodeRef = new WeakReference<>(c.node);
        }
        float press = pressed ? touch.amount(time) : 0f;
        float tilt = gravity.tiltX();
        float tiltY = gravity.tiltY();
        if (pressed) {
            tilt = Math.max(-1f, Math.min(1f, tilt + touch.tilt(density)));
            tiltY = Math.max(-1f, Math.min(1f, tiltY + touch.tiltY(density)));
        }
        boolean selectedTab = selected || GlassPolicy.selected(c.kind,rect.width(),rect.height(),density,color,Palette.isDark(base));
        if (liquidRole == GlassPolicy.SELECTED_TAB && selectedTab) {
            if (c.inTabBarContent) {
                TabBarDragState tabDrag = module.tabBarDrag();
                float morph = tabDrag.liquidMorph(time);
                if (morph > press) press = morph;
                tilt = Math.max(-1f, Math.min(1f, tilt + tabDrag.currentTilt(time)));
            } else if (c.inCodexHostSelector) {
                TabBarDragState hostDrag = module.hostSelectorDrag();
                float morph = hostDrag.liquidMorph(time);
                if (morph > press) press = morph;
                tilt = Math.max(-1f, Math.min(1f, tilt + hostDrag.currentTilt(time)));
            } else {
                float x = c.x + rect.centerX();
                float delta = x - selectorX;
                if (Math.abs(delta) > .6f) {
                    selectorTilt = Math.max(-1, Math.min(1, delta / (density * 4)));
                    selectorMovedAt = time;
                }
                selectorX = x;
                float motion = Math.max(0, 1 - (time - selectorMovedAt) / 180f);
                if (motion > press) {
                    press = motion;
                    tilt = Math.max(-1f, Math.min(1f, tilt + selectorTilt));
                }
            }
        }
        boolean sidebarDrawer = c.sidebar && GlassPolicy.sidebarSurface(rect.width(), rect.height(), density);
        LiquidGlassRenderer.BackdropRecorder recorder = null;
        if (liquidRole != GlassPolicy.NONE && canvas.isHardwareAccelerated()) {
            final Object coord = c.coordinator;
            final int roleForBackdrop = liquidRole;
            boolean inSettings = c.inSettings || liquidRole == GlassPolicy.SETTINGS_CARD;
            float shortSide = Math.min(rect.width(), rect.height());
            boolean compactMenuControl = GlassPolicy.isMenu(liquidRole) && shortSide <= 96f * density;
            final boolean pureFlowPopupCard = c.inPopupCard || liquidRole == GlassPolicy.COMPOSER_MENU;
            // Pure FlowRenderer/Wallpaper backdrop (no body / no WindowBackdrop) for:
            // 1. Composer input pill (prevents chat text from bleeding behind typed text on resume / IME / scroll)
            // 2. Actual full-height Sidebar drawers (tagged SIDEBAR_HOST, never floating + menus)
            // 3. Settings grouped cards & Settings top-bar buttons (eliminates 1s closing Sidebar dark scrim flash)
            // 4. Compact action buttons inside BottomSheets/Dialogs & PopupMenuCard / composer attachment popups
            //    (prevents composer input or bottom tab bar from bleeding/ghosting through popup menu items)
            // 5. Dot/Calpico room top-bar buttons & name pill, plus bottom search bars (搜索插件/搜索项目/搜索任务/搜索设置)
            //    so scrolled list text never refracts behind search placeholders or icons.
            final boolean includeBody = !autoMode && GlassPolicy.includeSceneBody(
                    liquidRole, sidebarDrawer, inSettings, compactMenuControl || pureFlowPopupCard,
                    c.inDotRoom || c.inSearchBar || c.sidebar);
            if (c.node != null) {
                if (includeBody) liveSceneNodes.put(c.node, Boolean.TRUE);
                else liveSceneNodes.remove(c.node);
            }
            final Object targetNode = c.node;
            recorder = (rec, left, top, right, bottom) -> {
                if (sceneBackdrop != null) {
                    return sceneBackdrop.recordInto(rec, left, top, right, bottom, coord, roleForBackdrop, includeBody, backdrop,
                            viewportWidth, viewportHeight, originX, originY, base,
                            module.flowVisualsEnabled(), module.glassSpeed(), module.glassStrength(),
                            frameTime, live, windowBackdrop, includeBody ? captureInvalidation(targetNode) : null);
                }
                backdrop.drawClipped(rec, left, top, right, bottom, viewportWidth, viewportHeight, base, base,
                        module.flowVisualsEnabled(), module.glassSpeed(), module.glassStrength(), frameTime);
                return sidebarDrawer || pureFlowPopupCard;
            };
        }
        float[] customRadii = null;
        if (outline != null && liquidRole != GlassPolicy.NONE) {
            customRadii = obtainPathRadii(currentLayoutNode, outline, rect);
        } else if (outline == null && rx <= 0f && ry <= 0f && liquidRole != GlassPolicy.NONE) {
            customRadii = extractLayerClipRadii(c, rect, density);
        }
        float focusX = pressed ? touch.focus(screenLeft, rect.width()) : 0f;
        float focusY = pressed ? touch.focusY(screenTop, rect.height()) : 0f;
        boolean liveSceneSurface = c.node != null && Boolean.TRUE.equals(liveSceneNodes.get(c.node));
        boolean activeMotion = pressed || (liquidRole == GlassPolicy.SELECTED_TAB && (press > 0.01f || Math.abs(tilt) > 0.01f));
        long cacheEpoch = (liquidRole != GlassPolicy.NONE && !activeMotion && c.node != null && !liveSceneSurface)
                ? 1L : 0L;
        LiquidGlassRenderer.CacheValidator liveValidator = null;
        if (liveSceneSurface && sceneBackdrop != null && !activeMotion
                && (liquidRole == GlassPolicy.TAB_BAR || liquidRole == GlassPolicy.SELECTED_TAB
                        || liquidRole == GlassPolicy.BUTTON || liquidRole == GlassPolicy.PILL
                        || liquidRole == GlassPolicy.SWITCH || liquidRole == GlassPolicy.VOICE)) {
            final Object coordForCache = c.coordinator;
            liveValidator = () -> sceneBackdrop.liveCacheEpoch(coordForCache, viewportWidth, viewportHeight, base, frameTime);
        }
        boolean drawn = controlMaterial.draw(canvas,c.node,rect,rx,ry,c.x,c.y,backdrop,viewportWidth,viewportHeight,base,color,
                module.glassSpeed(),module.glassStrength(),frameTime,density,module.glassBlur(),module.glassTint(),selectedTab,
                outline,customRadii,liquidRole,sidebarDrawer,press,tilt,tiltY,focusX,focusY,
                optics,module.frostedConfigured(),module.performanceMode(),recorder,cacheEpoch,liveValidator);
        if (drawn && currentLayoutNode != null) {
            if (composer) {
                composerNodeRef = new WeakReference<>(c.node);
                lastComposerScreenBounds.set(screenLeft, screenTop, screenLeft + rect.width(), screenTop + rect.height());
                c.composerPainted = new RectF(rect);
                c.composerPainted.offset(c.x, c.y);
                composerOwner.composerPainted = c.composerPainted;
                composerLenses.put(currentLayoutNode, new float[]{rect.width(), rect.height()});
                if (module.aiThinkingRimEnabled()) {
                    float rimAlpha = module.aiRimAlpha(time);
                    if (rimAlpha > 0.005f) {
                        drawAiThinkingRim(canvas, rect, rx, ry, outline, density, time, rimAlpha, Palette.isDark(base));
                    }
                }
            } else if (menuPanel) {
                panelLenses.put(currentLayoutNode, new float[]{rect.width(), rect.height()});
            }
        }
        return drawn;
    }

    private void drawAiThinkingRim(Canvas canvas, RectF rect, float rx, float ry, Path outline,
                                   float density, long time, float rimAlpha, boolean dark) {
        if (canvas == null || rect.width() <= 4f || rect.height() <= 4f) return;
        float cx = rect.centerX();
        float cy = rect.centerY();
        if (aiRimShader == null || Math.abs(cx - aiRimCenterX) > 2f || Math.abs(cy - aiRimCenterY) > 2f) {
            aiRimCenterX = cx;
            aiRimCenterY = cy;
            aiRimShader = new android.graphics.SweepGradient(cx, cy, AI_RIM_COLORS, AI_RIM_STOPS);
        }
        float angle = ((time % 2600L) / 2600f) * 360f;
        aiRimMatrix.setRotate(angle, cx, cy);
        aiRimShader.setLocalMatrix(aiRimMatrix);

        float pulse = 0.78f + 0.22f * (float) Math.sin(time * 0.0042);
        int outerA = Palette.clamp(Math.round(255f * rimAlpha * pulse * (dark ? 0.36f : 0.30f)), 0, 255);
        int innerA = Palette.clamp(Math.round(255f * rimAlpha * pulse * (dark ? 0.92f : 0.86f)), 0, 255);

        aiRimOuterPaint.setShader(aiRimShader);
        aiRimOuterPaint.setAlpha(outerA);
        aiRimOuterPaint.setStrokeWidth(Math.max(3.5f * density, 4.5f));

        aiRimInnerPaint.setShader(aiRimShader);
        aiRimInnerPaint.setAlpha(innerA);
        aiRimInnerPaint.setStrokeWidth(Math.max(1.6f * density, 2f));

        if (outline != null) {
            canvas.drawPath(outline, aiRimOuterPaint);
            canvas.drawPath(outline, aiRimInnerPaint);
            return;
        }
        float fallbackR = Math.min(Math.min(rect.width(), rect.height()) * 0.5f, 26f * density);
        float radius = (rx > 0f && ry > 0f) ? Math.min(rx, ry) : fallbackR;
        float inset = Math.max(0.8f * density, 1f);
        aiRimRect.set(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset);
        float innerR = Math.max(0f, radius - inset);
        canvas.drawRoundRect(aiRimRect, innerR, innerR, aiRimOuterPaint);
        canvas.drawRoundRect(aiRimRect, innerR, innerR, aiRimInnerPaint);
    }
    private void initLayerClipIntrospection(Class<?> coordinator) {
        try {
            Class<?> glClass = symbols.type("ec60");
            graphicsLayerType = glClass;
            Class<?> pathWrapperClass = null;
            if (symbols.hasAlias("sw2", "")) {
                try {
                    pathWrapperClass = symbols.type("sw2");
                    for (Field f : pathWrapperClass.getDeclaredFields()) {
                        if (!java.lang.reflect.Modifier.isStatic(f.getModifiers()) && f.getType() == Path.class) {
                            f.setAccessible(true);
                            androidPathNativeField = f;
                            break;
                        }
                    }
                } catch (Throwable ignored) {}
            }
            ArrayList<Field> pathFields = new ArrayList<>();
            for (Field f : glClass.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                if (f.getType() == android.graphics.Outline.class) {
                    f.setAccessible(true);
                    graphicsLayerOutlineField = f;
                } else if (pathWrapperClass != null && f.getType() == pathWrapperClass) {
                    f.setAccessible(true);
                    pathFields.add(f);
                }
            }
            if (!pathFields.isEmpty()) {
                graphicsLayerPathFields = pathFields.toArray(new Field[0]);
            }
            if (symbols.hasAlias("qwj0", "W1")) {
                try {
                    coordinatorOwnedLayerField = symbols.field("qwj0", "W1");
                } catch (Throwable ignored) {}
            }
            if (symbols.hasAlias("egc0", "")) {
                try {
                    Class<?> ownerClass = symbols.type("egc0");
                    layerOwnerType = ownerClass;
                    for (Field f : ownerClass.getDeclaredFields()) {
                        if (!java.lang.reflect.Modifier.isStatic(f.getModifiers()) && f.getType() == glClass) {
                            f.setAccessible(true);
                            layerOwnerGraphicsLayerField = f;
                            break;
                        }
                    }
                } catch (Throwable ignored) {}
            }
            ArrayList<Field> coordGlFields = new ArrayList<>();
            ArrayList<Field> coordLinks = new ArrayList<>();
            for (Field f : coordinator.getDeclaredFields()) {
                if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                if (f.getType() == glClass) {
                    f.setAccessible(true);
                    coordGlFields.add(f);
                } else if (f.getType() == coordinator) {
                    f.setAccessible(true);
                    coordLinks.add(f);
                }
            }
            if (!coordGlFields.isEmpty()) {
                coordinatorGraphicsLayerFields = coordGlFields.toArray(new Field[0]);
            }
            if (!coordLinks.isEmpty()) {
                coordinatorLinkFields = coordLinks.toArray(new Field[0]);
            }
        } catch (Throwable ignored) {}
    }

    /**
     * Extract exact corner radii from Compose's enclosing GraphicsLayer clip Outline when a surface
     * is painted via clip(RoundedCornerShape) + drawRect (rx=ry=0, outline=null), such as MessageBubble.
     */
    private float[] extractLayerClipRadii(Context c, RectF rect, float density) {
        if (graphicsLayerOutlineField == null || c == null || rect.isEmpty()) return null;
        float matchTol = 8f * density;
        float maxGrow = 24f * density;
        int depth = 0;
        for (Context layerCtx = c; layerCtx != null && depth < 4; layerCtx = layerCtx.previous, depth++) {
            if (layerCtx.width > 0f && layerCtx.height > 0f) {
                if (layerCtx.width > rect.width() + maxGrow || layerCtx.height > rect.height() + maxGrow) break;
                if (Math.abs(layerCtx.width - rect.width()) > matchTol
                        || Math.abs(layerCtx.height - rect.height()) > matchTol) {
                    continue;
                }
            }
            float[] radii = readGraphicsLayerRadii(layerCtx.graphicsLayer, layerCtx.node, rect, matchTol);
            if (radii != null) return radii;
            Object coord = layerCtx.coordinator;
            if (coord != null) {
                radii = readCoordinatorLayerRadii(coord, layerCtx.node, rect, matchTol);
                if (radii != null) return radii;
                if (coordinatorLinkFields != null) {
                    try {
                        Object ownerLayout = layout.get(coord);
                        for (Field link : coordinatorLinkFields) {
                            Object adj = link.get(coord);
                            for (int hop = 0; hop < 3 && adj != null && adj != coord; hop++) {
                                if (ownerLayout != null && layout.get(adj) != ownerLayout) break;
                                radii = readCoordinatorLayerRadii(adj, layerCtx.node, rect, matchTol);
                                if (radii != null) return radii;
                                adj = link.get(adj);
                            }
                        }
                    } catch (Throwable ignored) {}
                }
            }
        }
        return null;
    }

    private float[] readCoordinatorLayerRadii(Object coord, Object layoutNode, RectF rect, float matchTol) {
        if (coord == null) return null;
        if (coordinatorOwnedLayerField != null && layerOwnerGraphicsLayerField != null) {
            try {
                Object owned = coordinatorOwnedLayerField.get(coord);
                if (owned != null && (layerOwnerType == null || layerOwnerType.isInstance(owned))) {
                    float[] radii = readGraphicsLayerRadii(layerOwnerGraphicsLayerField.get(owned), layoutNode, rect, matchTol);
                    if (radii != null) return radii;
                }
            } catch (Throwable ignored) {}
        }
        if (coordinatorGraphicsLayerFields != null) {
            for (Field f : coordinatorGraphicsLayerFields) {
                try {
                    float[] radii = readGraphicsLayerRadii(f.get(coord), layoutNode, rect, matchTol);
                    if (radii != null) return radii;
                } catch (Throwable ignored) {}
            }
        }
        return null;
    }

    private float[] readGraphicsLayerRadii(Object gl, Object layoutNode, RectF rect, float matchTol) {
        if (gl == null || graphicsLayerOutlineField == null) return null;
        if (graphicsLayerType != null && !graphicsLayerType.isInstance(gl)) return null;
        try {
            android.graphics.Outline out = (android.graphics.Outline) graphicsLayerOutlineField.get(gl);
            if (out == null || out.isEmpty()) return null;
            float r = out.getRadius();
            if (r > 0.5f) {
                if (out.getRect(tempOutlineRect)
                        && Math.abs(tempOutlineRect.width() - rect.width()) <= matchTol
                        && Math.abs(tempOutlineRect.height() - rect.height()) <= matchTol) {
                    float clamped = Math.min(r, Math.min(rect.width(), rect.height()) * 0.5f);
                    tempClipRadii[0] = clamped;
                    tempClipRadii[1] = clamped;
                    tempClipRadii[2] = clamped;
                    tempClipRadii[3] = clamped;
                    return tempClipRadii;
                }
                return null;
            }
            // Asymmetric 4-corner RoundedCornerShape uses Outline.MODE_PATH (getRadius() < 0).
            if (r < 0f && graphicsLayerPathFields != null && androidPathNativeField != null) {
                for (Field pf : graphicsLayerPathFields) {
                    Object wrapper = pf.get(gl);
                    if (wrapper == null) continue;
                    Path p = (Path) androidPathNativeField.get(wrapper);
                    if (p == null || p.isInverseFillType()) continue;
                    p.computeBounds(tempOutlinePathRect, true);
                    if (tempOutlinePathRect.width() >= 4f && tempOutlinePathRect.height() >= 4f
                            && Math.abs(tempOutlinePathRect.width() - rect.width()) <= matchTol
                            && Math.abs(tempOutlinePathRect.height() - rect.height()) <= matchTol) {
                        return obtainPathRadii(layoutNode, p, tempOutlinePathRect);
                    }
                }
            }
        } catch (Throwable ignored) {}
        return null;
    }

    private float[] obtainPathRadii(Object layoutNode, Path path, RectF bounds) {
        if (layoutNode != null) {
            try {
                Object chain = modifiers.get(layoutNode);
                float w = bounds.width(), h = bounds.height();
                CachedRadii cached = pathRadiiCache.get(layoutNode);
                if (cached != null && cached.chain == chain
                        && Math.abs(cached.w - w) < 0.5f && Math.abs(cached.h - h) < 0.5f) {
                    return cached.radii;
                }
                float[] computed = new float[4];
                extractPathRadii(path, bounds, computed);
                pathRadiiCache.put(layoutNode, new CachedRadii(chain, w, h, computed));
                return computed;
            } catch (Throwable ignored) {
            }
        }
        extractPathRadii(path, bounds, tempRadii);
        return tempRadii;
    }

    private void extractPathRadii(Path path, RectF bounds, float[] out) {
        int l = (int) Math.floor(bounds.left);
        int t = (int) Math.floor(bounds.top);
        int r = (int) Math.ceil(bounds.right);
        int b = (int) Math.ceil(bounds.bottom);
        float maxR = Math.min(bounds.width(), bounds.height()) * 0.5f;
        if (maxR < 2f || r - l < 4 || b - t < 4) {
            out[0] = out[1] = out[2] = out[3] = 0f;
            return;
        }
        clipRegion.set(l, t, r, b);
        if (!pathRegion.setPath(path, clipRegion)) {
            out[0] = out[1] = out[2] = out[3] = maxR;
            return;
        }
        // Along a 45-degree corner diagonal, a circular corner of radius R enters the shape at d = R * (1 - sqrt(2)/2).
        float maxDiag = maxR * 0.30f;
        out[0] = probeCornerRadius(bounds.left, bounds.top, 1f, 1f, maxDiag, maxR);
        out[1] = probeCornerRadius(bounds.right, bounds.top, -1f, 1f, maxDiag, maxR);
        out[2] = probeCornerRadius(bounds.right, bounds.bottom, -1f, -1f, maxDiag, maxR);
        out[3] = probeCornerRadius(bounds.left, bounds.bottom, 1f, -1f, maxDiag, maxR);
    }

    private float probeCornerRadius(float cornerX, float cornerY, float dirX, float dirY, float maxDiag, float maxR) {
        int firstX = Math.round(cornerX + dirX * 1.5f);
        int firstY = Math.round(cornerY + dirY * 1.5f);
        if (pathRegion.contains(firstX, firstY)) return 0f;
        float lo = 0f, hi = maxDiag;
        for (int i = 0; i < 6; i++) {
            float mid = (lo + hi) * 0.5f;
            int px = Math.round(cornerX + dirX * mid);
            int py = Math.round(cornerY + dirY * mid);
            if (pathRegion.contains(px, py)) hi = mid;
            else lo = mid;
        }
        return Math.min(maxR, ((lo + hi) * 0.5f) * 3.4142136f);
    }

    private boolean ready(int kind){
        return backdrop!=null && viewportWidth>0 && viewportHeight>0
                && GlassPolicy.materialEnabled(kind, module.frostedConfigured(), module.liquidGlassConfigured());
    }
    // Work mode and a cold-start drawer may be drawn before a conversation scaffold exists.
    // Use the actual Compose owner and the composer's theme until the chat supplies its backdrop.
    private void ensureBackdrop(Context c)throws Exception{
        if(backdrop!=null && viewportWidth>0 && viewportHeight>0)return;
        Object owner=layoutOwner.get(layout.get(c.coordinator));
        if(!(owner instanceof View))return;
        View view=(View)owner;
        if(view.getWidth()<=0 || view.getHeight()<=0)return;
        int[] screen={0,0};view.getLocationOnScreen(screen);
        boolean night = (view.getResources().getConfiguration().uiMode
                & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        base = night ? 0xff212121 : 0xffffffff;
        backdrop=new FlowRenderer();viewportWidth=view.getWidth();viewportHeight=view.getHeight();
        backdropViewRef=new WeakReference<>(view);
        originX=screen[0];originY=screen[1];frameTime=SystemClock.uptimeMillis();
        module.glassWake();
    }
    private void track(Object node){
        if(node==null)return;
        for(WeakReference<Object> ref:live)if(ref.get()==node)return;
        live.add(new WeakReference<>(node));
        module.glassWake();
    }
    void backdrop(FlowRenderer renderer,float w,float h,int base,Object node,long time){
        this.backdrop=renderer;viewportWidth=w;viewportHeight=h;this.base=base;frameTime=time;
        if (sceneBackdrop != null) sceneBackdrop.bindScaffold(node);
        if (nodeCoordinator == null) return;
        try{
            Object coordinator=nodeCoordinator.invoke(null,node,4);
            Object owner=layoutOwner.get(layout.get(coordinator));
            if(owner instanceof View){
                View view=(View)owner;
                backdropViewRef=new WeakReference<>(view);
                tempScreen[0]=0; tempScreen[1]=0;
                view.getLocationOnScreen(tempScreen);
                originX=tempScreen[0];
                originY=tempScreen[1];
                if(view.getWidth()>viewportWidth)viewportWidth=view.getWidth();
                if(view.getHeight()>viewportHeight)viewportHeight=view.getHeight();
            }else{
                float[] p=screenPosition(coordinator);originX=p[0];originY=p[1];
            }
        }
        catch(Throwable error){module.glassError("Cannot locate glass backdrop",error);}
    }
    void invalidateAll(){
        invalidateNodes(true);
    }
    private void invalidateNodes(boolean includeStaticPureFlow){
        if(invalidate==null)return;
        Iterator<WeakReference<Object>> it=live.iterator();
        while(it.hasNext()){
            Object node=it.next().get();
            if(node==null || !module.glassNodeAttached(node)){it.remove();continue;}
            if(!includeStaticPureFlow && !Boolean.TRUE.equals(liveSceneNodes.get(node)))continue;
            try{invalidate.invoke(null,node);}catch(Throwable error){it.remove();}
        }
    }
    boolean hostSelectorInteractive(){
        Object node=hostSelectorNodeRef.get();
        if(node==null || !module.glassNodeAttached(node))return false;
        for(NativePopup popup:popups.values()){
            PopupWindow w=popup.window.get();
            if(w!=null && w.isShowing())return false;
        }
        Object sbNode=sidebarNodeRef.get();
        Object sbCoord=sidebarCoordRef.get();
        if(sbNode!=null && sbCoord!=null && module.glassNodeAttached(sbNode) && sidebarSurfaceWidth>0f){
            try{
                float[] pos=screenPosition(sbCoord);
                if(pos[0]+sidebarSurfaceWidth>24f)return false;
            }catch(Throwable ignored){}
        }
        return true;
    }
    boolean hasLiveSceneNodes() {
        for (Map.Entry<Object, Boolean> e : liveSceneNodes.entrySet()) {
            if (Boolean.TRUE.equals(e.getValue()) && module.glassNodeAttached(e.getKey())) return true;
        }
        return false;
    }
    boolean composerAttached() {
        Object node = composerNodeRef.get();
        return node != null && module.glassNodeAttached(node);
    }
    boolean isTouchInComposer(float rawX, float rawY) {
        if (lastComposerScreenBounds.isEmpty() || !composerAttached()) return false;
        float pad = 12f * module.glassDensity();
        return rawX >= lastComposerScreenBounds.left - pad && rawX <= lastComposerScreenBounds.right + pad
                && rawY >= lastComposerScreenBounds.top - pad && rawY <= lastComposerScreenBounds.bottom + pad;
    }
    boolean hasActiveSurfaces(){
        if(backdrop==null)return false;
        for(NativePopup popup:popups.values()){PopupWindow w=popup.window.get();if(w!=null && w.isShowing())return true;}
        for(WeakReference<Object> ref:live)if(module.glassNodeAttached(ref.get()))return true;
        return false;
    }
    void frame(long time){
        frame(time,true,true);
    }
    void frame(long time,boolean flowMoved){
        frame(time,flowMoved,true);
    }
    private void scheduleLiveSceneRefresh() {
        if (liveRefreshPending) return;
        liveRefreshPending = true;
        module.postMain(liveRefreshTask);
    }

    // Created only on a cache miss for a surface that can request an asynchronous capture.
    private Runnable captureInvalidation(Object node) {
        WeakReference<Object> ref = new WeakReference<>(node);
        return () -> invalidateSingleNode(ref);
    }

    private void invalidateSingleNode(WeakReference<Object> ref) {
        if (invalidate == null || ref == null) return;
        Object node = ref.get();
        if (node == null || !module.glassNodeAttached(node)) return;
        try { invalidate.invoke(null, node); }
        catch (Throwable ignored) {}
    }

    void frame(long time,boolean flowMoved,boolean scrollMoved){
        frameTime=time;
        boolean tabAnimating=module.tabBarDrag().animating(time) || module.hostSelectorDrag().animating(time);
        boolean pressAnimating=!tabAnimating && module.glassPress().animating(time);
        boolean fullInvalidation=flowMoved || !module.performanceMode();
        if(fullInvalidation || scrollMoved){
            if(sceneBackdrop!=null) {
                sceneBackdrop.invalidateFrame();
            }
            invalidateNodes(fullInvalidation);
        } else {
            if (pressAnimating) {
                // Pressing a button/pill never alters the chat body; avoid nuking SceneBackdrop
                // and invalidate only the pressed surface (or live interactive chrome before first hit).
                Object pressedNode = pressedNodeRef.get();
                if (pressedNode != null && module.glassNodeAttached(pressedNode)) {
                    invalidateSingleNode(pressedNodeRef);
                } else {
                    invalidateNodes(false);
                }
            }
            if (module.aiRimAnimating(time)) invalidateSingleNode(composerNodeRef);
        }
        // Always drive tab-bar / top-pill drag droplets at 120Hz directly on their pill nodes without
        // invalidating SceneBackdrop or unrelated screen controls (dragging a pill never scrolls chat body).
        if (module.tabBarDrag().animating(time)) invalidateSingleNode(tabBarPillNodeRef);
        if (module.hostSelectorDrag().animating(time)) invalidateSingleNode(hostSelectorNodeRef);
        // Always drive typing overlay & text nodes regardless of flowMoved / scrollMoved / pressAnimating / performanceMode
        // so tapping mid-text or dragging the cursor handle never stalls behind unrelated invalidation branches.
        if (module.typingEffectsEnabled() && typingEffects.needsFrame(time)) {
            Object overlayNode = typingOverlayNodeRef.get();
            Object textNode = typingTextNodeRef.get();
            if (overlayNode != null) invalidateSingleNode(typingOverlayNodeRef);
            if (textNode != null && textNode != overlayNode) invalidateSingleNode(typingTextNodeRef);
        }
        for(NativePopup popup:popups.values())if(popup.material!=null)popup.material.invalidateSelf();
    }
    void changed(){
        if (!clearComposerShadows()) restoreComposerShadowColors();
        composerLenses.clear();
        panelLenses.clear();
        if(!module.liquidGlassConfigured()) clearComposerBackdrop();
        else {
            if(sceneBackdrop!=null) sceneBackdrop.invalidateFrame();
            windowBackdrop.invalidate();
        }
        kinds.clear();shadowDecisions.clear();pathRadiiCache.clear();tabBarPillCache.clear();nonTextCursorNodes.clear();invalidateAll();
        for(NativePopup popup:popups.values())applyPopup(popup);
    }
    void noteTypingTouch(long now) {
        typingEffects.noteTouchInteraction(now);
    }

    void clearPressedNode() {
        invalidateSingleNode(pressedNodeRef);
        pressedNodeRef.clear();
    }

    private android.graphics.Matrix acquireTypingEntryMatrix(int slot) {
        if (slot >= 0 && slot < typingEntryMatrixPool.length) {
            android.graphics.Matrix m = typingEntryMatrixPool[slot];
            if (m == null) {
                m = new android.graphics.Matrix();
                typingEntryMatrixPool[slot] = m;
            }
            return m;
        }
        return new android.graphics.Matrix();
    }

    private Context findTypingAnchorContext(Context start) {
        Object overlayNode = typingOverlayNodeRef.get();
        if (overlayNode == null) return null;
        Object overlayCoord = typingOverlayCoordRef.get();
        Context nodeFallback = null;
        for (Context cur = start; cur != null; cur = cur.previous) {
            if (cur.node == overlayNode) {
                if (overlayCoord == null || cur.coordinator == overlayCoord) return cur;
                if (nodeFallback == null) nodeFallback = cur;
            }
        }
        return nodeFallback;
    }

    void resetTypingEffects() {
        Object oldOverlay = typingOverlayNodeRef.get();
        typingEffects.reset();
        layoutScrollTracked = false;
        textSignatureTracked = false;
        layoutDrewSinceLastCursor = false;
        cursorNodeMetricsTracked = false;
        lastTextLen = 0;
        lastTextHash = 0;
        lastTextEditDelta = 0;
        lastCursorConsumedTextEditSeq = lastTextEditSeq;
        typingTextNodeRef.clear();
        typingOverlayNodeRef.clear();
        typingOverlayCoordRef.clear();
        if (oldOverlay != null) invalidateNodeNowAndNextFrame(oldOverlay);
    }

    private void invalidateNodeNowAndNextFrame(Object node) {
        if (node == null || invalidate == null) return;
        WeakReference<Object> ref = new WeakReference<>(node);
        invalidateSingleNode(ref);
        module.postMain(() -> invalidateSingleNode(ref));
    }

    boolean typingBurstAnimating(long now) {
        return typingEffects.isBurstAnimating(now) && hasAttachedTypingNode();
    }

    boolean typingAnimating(long now) {
        return typingEffects.needsFrame(now) && hasAttachedTypingNode();
    }

    private boolean hasAttachedTypingNode() {
        Object ov = typingOverlayNodeRef.get();
        if (ov != null && module.glassNodeAttached(ov)) return true;
        Object tx = typingTextNodeRef.get();
        return tx != null && module.glassNodeAttached(tx);
    }

    private boolean isTypingDrawContext(Context c) {
        if (c == null) return false;
        try {
            int k = kind(c);
            if (c.inWaveform) return false;
            return k == GlassPolicy.INPUT || c.inSearchBar;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private void noteTypingNonCursorPrimitive(Context c) {
        if (c == null) return;
        c.typingDotCount++;
        if (c.typingDotCount >= 2 && c.node != null) {
            nonTextCursorNodes.put(c.node, Boolean.TRUE);
            if (typingOverlayNodeRef.get() == c.node) {
                resetTypingEffects();
            }
        }
    }

    private boolean isBlacklistedWaveformNode(Context c) {
        if (c == null) return true;
        if (c.inWaveform) return true;
        if (c.typingDotCount >= 2 || c.typingCursorHitCount >= 1) return true;
        return c.node != null && Boolean.TRUE.equals(nonTextCursorNodes.get(c.node));
    }

    private boolean isTypingOverlayContext(Context c) {
        if (c == null || c.node == null) return false;
        Object overlayNode = typingOverlayNodeRef.get();
        if (overlayNode == null || c.node != overlayNode) return false;
        Object overlayCoord = typingOverlayCoordRef.get();
        return overlayCoord == null || c.coordinator == overlayCoord;
    }

    private boolean captureTypingCursor(Context c, Canvas canvas, float localCx, float localTop, float localBottom, float density) {
        if (canvas == null || localBottom <= localTop) return false;
        if (isBlacklistedWaveformNode(c)) {
            if (c.node != null) nonTextCursorNodes.put(c.node, Boolean.TRUE);
            if (c.node != null && typingOverlayNodeRef.get() == c.node) {
                resetTypingEffects();
            }
            return false;
        }
        c.typingCursorHitCount++;
        float nodeCx = localCx;
        float nodeTop = localTop;
        float nodeBottom = localBottom;
        // Convert draw-call local coordinates into active text node's local space (strict inverse of drawOverlay)
        if (c.typingEntryMatrix != null && c.typingEntryMatrix.invert(tempEntryInvMatrix)) {
            canvas.getMatrix(tempCursorMatrix);
            tempCursorMatrix.postConcat(tempEntryInvMatrix);
            tempCursorPts[0] = localCx;
            tempCursorPts[1] = localTop;
            tempCursorPts[2] = localCx;
            tempCursorPts[3] = localBottom;
            tempCursorMatrix.mapPoints(tempCursorPts);
            nodeCx = (tempCursorPts[0] + tempCursorPts[2]) * 0.5f;
            nodeTop = Math.min(tempCursorPts[1], tempCursorPts[3]);
            nodeBottom = Math.max(tempCursorPts[1], tempCursorPts[3]);
        }
        if (nodeBottom - nodeTop < 6f * density) return false;
        Object prevOverlay = typingOverlayNodeRef.get();
        if (c.node != null && prevOverlay != null && prevOverlay != c.node) {
            // Switched to a different input field: reset physics so old node coordinates never mix
            typingEffects.reset();
            layoutScrollTracked = false;
            textSignatureTracked = false;
            layoutDrewSinceLastCursor = false;
            cursorNodeMetricsTracked = false;
            lastTextLen = 0;
            lastTextHash = 0;
            lastTextEditDelta = 0;
            lastCursorConsumedTextEditSeq = lastTextEditSeq;
            invalidateNodeNowAndNextFrame(prevOverlay);
        }
        long now = SystemClock.uptimeMillis();
        if (textSignatureTracked && !layoutDrewSinceLastCursor && lastTextLen > 0
                && nodeCx <= 2.5f * density && !typingEffects.isRecentlyTouched(now)) {
            // Compose may skip Layout.draw after deleting the final character to empty "";
            // reset signature so both the final delete burst and immediately retyping the same char work.
            lastTextEditDelta = -lastTextLen;
            lastTextLen = 0;
            lastTextHash = 0;
            lastTextEditSeq++;
        }
        layoutDrewSinceLastCursor = false;
        // Require verified Layout.draw text-signature tracking before firing typing/delete bursts so
        // non-text animated bars or empty placeholder focus switches can never emit fake particles.
        boolean textChanged = textSignatureTracked && (lastTextEditSeq != lastCursorConsumedTextEditSeq);
        int textDelta = textChanged ? lastTextEditDelta : 0;
        lastCursorConsumedTextEditSeq = lastTextEditSeq;
        typingEffects.observeCursor(nodeCx, nodeTop, nodeBottom, density, Palette.isDark(base), now,
                textChanged, textDelta);
        c.cursorCapturedInDraw = true;
        lastCursorNodeWidth = c.width;
        lastCursorNodeHeight = c.height;
        cursorNodeMetricsTracked = true;
        if (c.node != null) {
            typingTextNodeRef = new WeakReference<>(c.node);
            // Anchor directly on the active text node + coordinator so layout expansion never shifts or ghosts the caret
            typingOverlayNodeRef = new WeakReference<>(c.node);
            typingOverlayCoordRef = new WeakReference<>(c.coordinator);
        }
        module.glassWake();
        return true;
    }

    /** Hook AndroidCanvas.drawLine(long, long, Paint) by unique parameter signature across all Compose builds. */
    private void installTypingCursorLineHook(Class<?> wrapper, Class<?> paintClass) {
        try {
            Method drawLine = null;
            for (Method m : wrapper.getDeclaredMethods()) {
                if (m.getReturnType() != void.class) continue;
                Class<?>[] p = m.getParameterTypes();
                if (p.length == 3 && p[0] == long.class && p[1] == long.class && p[2] == paintClass) {
                    drawLine = m;
                    break;
                }
            }
            if (drawLine == null) return;
            drawLine.setAccessible(true);
            module.glassHook(drawLine, chain -> {
                try {
                    if (module.typingEffectsEnabled() && (sceneBackdrop == null || !sceneBackdrop.isRecording())) {
                        Context c = current.get();
                        if (c != null && isTypingDrawContext(c)) {
                            float density = module.glassDensity();
                            if (c.width >= 48f * density) {
                                long p1 = (Long) chain.getArg(0);
                                long p2 = (Long) chain.getArg(1);
                                float x1 = hi(p1), y1 = lo(p1), x2 = hi(p2), y2 = lo(p2);
                                float dx = Math.abs(x2 - x1);
                                float dy = Math.abs(y2 - y1);
                                if (dx <= 2.5f * density && dy < 10f * density) {
                                    noteTypingNonCursorPrimitive(c);
                                } else if (dx <= 2.5f * density && dy >= 10f * density && dy <= 52f * density) {
                                    Paint p = (Paint) nativePaint.get(chain.getArg(2));
                                    if (p != null && p.getStrokeWidth() <= 5.5f * density) {
                                        Canvas targetCanvas = (Canvas) nativeCanvas.get(chain.getThisObject());
                                        float top = Math.min(y1, y2);
                                        float bottom = Math.max(y1, y2);
                                        if (captureTypingCursor(c, targetCanvas, (x1 + x2) * 0.5f, top, bottom, density)) {
                                            return null;
                                        }
                                    }
                                }
                            }
                        }
                    }
                } catch (Throwable ignored) {}
                return chain.proceed();
            });
        } catch (Throwable error) {
            module.glassError("Cannot install typing cursor hook", error);
        }
    }

    /** Hook android.text.Layout.draw(Canvas) with a zero-allocation, anchor-scoped guard for Jelly Typing Text. */
    private void installJellyTextHook() {
        try {
            Method layoutDraw = android.text.Layout.class.getDeclaredMethod("draw", Canvas.class);
            layoutDraw.setAccessible(true);
            module.glassHook(layoutDraw, chain -> {
                if (!module.typingEffectsEnabled()) return chain.proceed();
                Integer depth = typingDrawDepth.get();
                if (depth == null || depth <= 0) return chain.proceed();
                if (Boolean.TRUE.equals(jellyReentering.get())) return chain.proceed();
                Canvas canvas = (Canvas) chain.getArg(0);
                android.text.Layout textLayout = (android.text.Layout) chain.getThisObject();
                Context c = current.get();
                if (canvas == null || textLayout == null || c == null) return chain.proceed();
                Context anchor = findTypingAnchorContext(c);
                if (anchor == null || anchor.typingEntryMatrix == null) return chain.proceed();

                long now = SystemClock.uptimeMillis();
                // Track text length & lightweight rolling hash (zero allocation) so pure caret moves
                // (tap mid-text, dragging PopupLayout teardrop handle, spacebar swipe) never trigger fake edits.
                CharSequence cs = textLayout.getText();
                if (cs != null) {
                    layoutDrewSinceLastCursor = true;
                    int len = cs.length();
                    int hash = hashCharSequence(cs, len);
                    if (!textSignatureTracked) {
                        textSignatureTracked = true;
                        lastTextLen = len;
                        lastTextHash = hash;
                        if (len > 0) {
                            lastTextEditDelta = len;
                            lastTextEditSeq++;
                        }
                    } else if (len != lastTextLen || hash != lastTextHash) {
                        lastTextEditDelta = len - lastTextLen;
                        lastTextLen = len;
                        lastTextHash = hash;
                        lastTextEditSeq++;
                    }
                }
                // Track internal multiline scroll delta (nodeLocal offset of Layout origin) without allocating objects.
                canvas.getMatrix(tempJellyCurMatrix);
                if (anchor.typingEntryMatrix.invert(tempEntryInvMatrix)) {
                    tempCursorMatrix.set(tempJellyCurMatrix);
                    tempCursorMatrix.postConcat(tempEntryInvMatrix);
                    tempScrollOrigin[0] = 0f;
                    tempScrollOrigin[1] = 0f;
                    tempCursorMatrix.mapPoints(tempScrollOrigin);
                    if (layoutScrollTracked) {
                        float scrollDx = tempScrollOrigin[0] - lastLayoutScrollX;
                        float scrollDy = tempScrollOrigin[1] - lastLayoutScrollY;
                        if (Math.abs(scrollDx) > 0.5f || Math.abs(scrollDy) > 0.5f) {
                            typingEffects.onInnerScroll(scrollDx, scrollDy);
                        }
                    }
                    lastLayoutScrollX = tempScrollOrigin[0];
                    lastLayoutScrollY = tempScrollOrigin[1];
                    layoutScrollTracked = true;
                }

                if (!typingEffects.hasActiveJelly(now)) return chain.proceed();
                // Map anchor nodeLocal -> Layout.draw local = inv(curMatrix) * entryMatrix
                if (!tempJellyCurMatrix.invert(tempJellyCurInv)) return chain.proceed();
                tempJellyNodeToLayout.set(anchor.typingEntryMatrix);
                tempJellyNodeToLayout.postConcat(tempJellyCurInv);

                jellyReentering.set(Boolean.TRUE);
                try {
                    boolean handled = typingEffects.drawJellyLayout(canvas, tempJellyNodeToLayout,
                            module.glassDensity(), now, () -> textLayout.draw(canvas));
                    if (handled) return null;
                } catch (Throwable ignored) {
                } finally {
                    jellyReentering.remove();
                }
                return chain.proceed();
            });
        } catch (Throwable error) {
            module.glassError("Jelly text hook unavailable; cursor & particles remain active", error);
        }
    }

    private static int hashCharSequence(CharSequence cs, int len) {
        int h = 0x811c9dc5 ^ len;
        if (len <= 512) {
            for (int i = 0; i < len; i++) {
                h = (h ^ cs.charAt(i)) * 0x01000193;
            }
        } else {
            int step = Math.max(1, len / 128);
            for (int i = 0; i < 64; i++) h = (h ^ cs.charAt(i)) * 0x01000193;
            for (int i = 64; i < len - 64; i += step) h = (h ^ cs.charAt(i)) * 0x01000193;
            for (int i = len - 64; i < len; i++) h = (h ^ cs.charAt(i)) * 0x01000193;
        }
        return h;
    }

    void foreground(){
        selectorX = Float.NaN;
        selectorMovedAt = 0;
        lastScrollSignature = Float.NaN;
        pendingScrollMoved = false;
        composerLenses.clear();
        panelLenses.clear();
        tabSlotCacheNodeRef.clear();
        hostSlotCacheNodeRef.clear();
        tabSlotCacheX = tabSlotCacheW = Float.NaN;
        hostSlotCacheX = hostSlotCacheW = Float.NaN;
        lastComposerScreenBounds.setEmpty();
        pressedNodeRef.clear();
        streamingTextHeights.clear();
        resetTypingEffects();
        if(sceneBackdrop!=null)sceneBackdrop.invalidateFrame();
        windowBackdrop.invalidate();
        if(backdrop!=null)backdrop.resetLiquid();
        kinds.clear();shadowDecisions.clear();pathRadiiCache.clear();tabBarPillCache.clear();footerMaterials.clear();
        for(NativePopup popup:popups.values())if(popup.material!=null)popup.material.reset();
        changed();
    }
    void destroyed(){
        restoreComposerShadowColors();
        clearComposerBackdrop();
        hostSelectorNodeRef.clear();
        tabBarPillNodeRef.clear();
        tabSlotCacheNodeRef.clear();
        hostSlotCacheNodeRef.clear();
        tabSlotCacheX = tabSlotCacheW = Float.NaN;
        hostSlotCacheX = hostSlotCacheW = Float.NaN;
        composerNodeRef.clear();
        pressedNodeRef.clear();
        lastComposerScreenBounds.setEmpty();
        sidebarNodeRef.clear();
        sidebarCoordRef.clear();
        resetTypingEffects();
        sidebarSurfaceWidth=0f;
        composerLenses.clear();
        panelLenses.clear();
        tabSlotCacheNodeRef.clear();
        hostSlotCacheNodeRef.clear();
        tabSlotCacheX = tabSlotCacheW = Float.NaN;
        hostSlotCacheX = hostSlotCacheW = Float.NaN;
        lastComposerScreenBounds.setEmpty();
        pressedNodeRef.clear();
        streamingTextHeights.clear();
        scrollStates.clear();
        footerGradients.clear();topGradients.clear();settingsGradients.clear();sidebarGradients.clear();footerMaterials.clear();
        for(NativePopup popup:popups.values())restorePopup(popup);
        popups.clear();kinds.clear();shadowDecisions.clear();pathRadiiCache.clear();tabBarPillCache.clear();liveSceneNodes.clear();live.clear();backdrop=null;backdropViewRef.clear();viewportWidth=viewportHeight=0;
    }
    void clearComposerBackdrop(){
        if(sceneBackdrop!=null)sceneBackdrop.clear();
        windowBackdrop.clear();
        if(backdrop!=null)backdrop.resetLiquid();
    }
    float density(){return module.glassDensity();}
    boolean menuReady(){return ready(GlassPolicy.MENU);}
    void popupError(Throwable error){module.glassError("Cannot draw native popup material",error);}
    boolean drawPopup(GlassRenderer renderer,Object surfaceKey,View content,Canvas canvas,RectF rect)throws Exception{
        int[] screen={0,0};content.getLocationOnScreen(screen);
        float density = module.glassDensity();
        float radius = 18 * density;
        int liquidRole = module.liquidGlassConfigured() ? GlassPolicy.MENU : GlassPolicy.NONE;
        LiquidGlassRenderer.BackdropRecorder recorder = null;
        if (liquidRole != GlassPolicy.NONE && canvas.isHardwareAccelerated()) {
            final WeakReference<View> viewRef = new WeakReference<>(content);
            Runnable onCaptured = () -> {
                View target = viewRef.get();
                if (target != null && target.isAttachedToWindow()) target.postInvalidate();
            };
            recorder = (rec, left, top, right, bottom) -> windowBackdrop.drawInto(
                    rec, module.glassWindow(), originX, originY, backdrop, viewportWidth, viewportHeight,
                    base, module.flowVisualsEnabled(), module.glassSpeed(), module.glassStrength(),
                    frameTime, onCaptured);
        }
        GravityTilt gravity = module.gravityTilt();
        return renderer.draw(canvas,surfaceKey,rect,radius,radius,screen[0]-originX,screen[1]-originY,
                backdrop,viewportWidth,viewportHeight,base,Palette.isDark(base)?0xff252530:0xffffffff,
                module.glassSpeed(),module.glassStrength(),frameTime,density,module.glassBlur(),module.glassTint(),
                false,null,null,liquidRole,0,gravity.tiltX(),gravity.tiltY(),0,0,
                module.composerOptics(),module.frostedConfigured(),module.performanceMode(),recorder);
    }
    private void installPopupHooks(){
        for(Method m:PopupWindow.class.getDeclaredMethods()){
            if(!m.getName().equals("showAtLocation") && !m.getName().equals("showAsDropDown"))continue;
            m.setAccessible(true);
            module.glassHook(m,chain->{
                try{
                    PopupWindow window=(PopupWindow)chain.getThisObject();
                    View content=window.getContentView();
                    // The system reserves transparent space for the overflow panel even while
                    // only one row is visible. Never give that entire window a glass backing.
                    if(content!=null && !GlassPolicy.isSelectionToolbar(
                            content.findViewWithTag("floating_toolbar")!=null,
                            window.getWindowLayoutType(),window.isClippingEnabled())){
                        NativePopup state=popups.get(window);
                        if(state==null || state.content.get()!=content){
                            state=new NativePopup(window);popups.put(window,state);
                        }
                        applyPopup(state);
                    }
                }catch(Throwable error){popupError(error);}
                Object result=chain.proceed();
                module.glassWake();return result;
            });
        }
        try{
            Method dismiss=PopupWindow.class.getDeclaredMethod("dismiss");
            module.glassHook(dismiss,chain->{
                Object result=chain.proceed();
                // A dismissed window may be reused for different content. Settings refreshes
                // must not reinstall its previous material between shows.
                NativePopup popup=popups.remove(chain.getThisObject());
                if(popup!=null)restorePopup(popup);
                return result;
            });
        }catch(NoSuchMethodException missing){module.glassError("Cannot observe popup dismissal",missing);}
    }
    private void applyPopup(NativePopup state){
        PopupWindow w=state.window.get();View content=state.content.get();
        if(w==null || content==null)return;
        if(!module.glassConfigured()){restorePopup(state);return;}
        Drawable root=content.getBackground();
        if(!state.rootCleared && root instanceof ColorDrawable && (((ColorDrawable)root).getColor()>>>24)>32){
            state.rootOriginal=root;
            state.left=content.getPaddingLeft();state.top=content.getPaddingTop();
            state.right=content.getPaddingRight();state.bottom=content.getPaddingBottom();
            state.clearMarker=new ColorDrawable(0);
            content.setBackground(state.clearMarker);
            content.setPadding(state.left,state.top,state.right,state.bottom);
            state.rootCleared=true;
        }
        if(state.material==null)state.material=new PopupGlassDrawable(this,content,state.original);
        state.material.rootFallback(state.rootOriginal);
        if(!state.applied){w.setBackgroundDrawable(state.material);state.applied=true;}
        state.material.invalidateSelf();
    }
    private void restorePopup(NativePopup state){
        PopupWindow w=state.window.get();
        if(w!=null && state.applied){w.setBackgroundDrawable(state.original);state.applied=false;}
        View content=state.content.get();
        if(state.rootCleared && content!=null && content.getBackground()==state.clearMarker){
            content.setBackground(state.rootOriginal);
            content.setPadding(state.left,state.top,state.right,state.bottom);
        }
        state.rootCleared=false;
        if(state.material!=null)state.material.invalidateSelf();
    }
}
