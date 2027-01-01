package app.chatgpt.flow;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.RenderNode;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;

/** Module settings, diagnostics, floating Liquid Glass bottom bar, and interactive optical sandbox. */
public final class MainActivity extends Activity {
    private static final long TAB_DURATION = 320;
    private static final int REQUEST_PICK_WALLPAPER_LIGHT = 0x4101;
    private static final int REQUEST_PICK_WALLPAPER_DARK = 0x4102;
    private static final String VERSION_FALLBACK = "2.1.5-0101";
    private static final int EASTER_EGG_TAPS = 5;
    private static final long EASTER_EGG_TIMEOUT_MS = 1400L;
    private static final int[] FIREWORK_PALETTE = {
            0xffffd97d, 0xfffff2c2, 0xff7dd3fc, 0xffc4b5fd, 0xfff9a8d4, 0xff6ee7b7
    };
    private static final AtomicBoolean RESTARTING = new AtomicBoolean();
    private static final List<String> CONTROL_IDS = Arrays.asList(
            "enabled", "speed", "strength", "glass_enabled", "glass_blur", "glass_tint",
            "footer_frosted", "ime_compat", SettingsProvider.LIQUID_GLASS_PREF,
            ComposerOptics.TRANSPARENCY_KEY, ComposerOptics.REFRACTION_KEY,
            ComposerOptics.DISPERSION_KEY, ComposerOptics.HIGHLIGHT_KEY,
            FlowModule.PERFORMANCE_MODE_KEY, FlowModule.HIGH_REFRESH_KEY, GravityTilt.PREF_KEY,
            Palette.WALLPAPER_BLUR_KEY, Palette.WALLPAPER_VEIL_KEY,
            SettingsProvider.BUBBLE_GLASS_KEY, SettingsProvider.CODE_BLOCK_GLASS_KEY,
            SettingsProvider.AI_THINKING_RIM_KEY, SettingsProvider.TYPING_EFFECTS_KEY
    );
    private static WeakReference<MainActivity> activeSettings = new WeakReference<>(null);

    private SharedPreferences prefs;
    private String lang = I18n.LANG_ZH;
    private ComposerOptics composerOptics;
    private final GravityTilt previewGravity = new GravityTilt();
    private android.graphics.Bitmap previewWallpaperLight;
    private android.graphics.Bitmap previewWallpaperDark;
    private android.graphics.Bitmap brandIconBitmap;
    private boolean brandIconLoaded;
    private long previewWallpaperLightVersion = -1L;
    private int previewWallpaperLightBlur = -1;
    private long previewWallpaperDarkVersion = -1L;
    private int previewWallpaperDarkBlur = -1;
    private final AtomicBoolean previewWallpaperLightLoading = new AtomicBoolean();
    private final AtomicBoolean previewWallpaperDarkLoading = new AtomicBoolean();
    private Preview preview;
    private WallpaperThumb wallpaperThumb;
    private int appearanceTab = 0;
    private boolean dark;
    private boolean previewDark;
    private boolean wallpaperEditDark;
    private int text, muted, background, surface, surfacePressed, subtle, accent, accentPressed, accentSoft, line, okColor, warnColor, dangerColor;
    private static final int BADGE_BLUE = 0xff3482ff;
    private static final int BADGE_GREEN = 0xff22c55e;
    private static final int BADGE_OPENAI = 0xff10a37f;
    private static final int BADGE_PURPLE = 0xff7c5cff;
    private static final int BADGE_AMBER = 0xfff59e0b;
    private static final int BADGE_RED = 0xfff0444c;
    private static final int BADGE_CYAN = 0xff06b6d4;
    private static final int BADGE_PINK = 0xffec4899;
    private static final int BADGE_SLATE = 0xff7b8494;
    private FrameLayout pages;
    private ScrollView scroll;
    private ScrollView outgoingPage;
    private ValueAnimator pageAnimation, navAnimation, pressAnimation;
    private LiquidNavBar liquidNav;
    private View navIndicator;
    private LinearLayout navRow;
    private float indicatorIndex = 0f;
    private float dropletPress = 0f;
    private float dropletTilt = 0f;
    private TextView restartButton;
    private TextView hookStatusValue, versionStatusValue;
    private int page = -1;
    private final int[] offsets = new int[3];
    private final LinearLayout[] navItems = new LinearLayout[3];
    private final TextView[] navLabels = new TextView[3];
    private final Icon[] navIcons = new Icon[3];
    private TextView effectLabel;
    private Vibrator vibrator;
    private boolean vibratorResolved;
    private boolean primitiveTickSupported;
    private boolean primitiveClickSupported;
    private String cachedAppVersion;
    private boolean newYearWindow;
    private int currentYear = 2027;
    private int aboutEggTaps;
    private long aboutEggLastTapMs;
    private Toast aboutEggToast;

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        previewDark = dark;
        wallpaperEditDark = dark;
        int theme = getResources().getIdentifier(dark ? "Theme.Material.NoActionBar" : "Theme.Material.Light.NoActionBar", "style", "android");
        if (theme != 0) setTheme(theme);
        prefs = getSharedPreferences(SettingsProvider.PREFS, 0);
        Calendar nowCal = Calendar.getInstance();
        currentYear = Math.max(2027, nowCal.get(Calendar.YEAR));
        newYearWindow = I18n.isNewYearWindow(nowCal.get(Calendar.MONTH) + 1, nowCal.get(Calendar.DAY_OF_MONTH));
        lang = I18n.resolve(prefs.getString(I18n.PREF_KEY, I18n.LANG_SYSTEM), Locale.getDefault());
        PreferenceMigration.importOnce(this, prefs);
        SettingsProvider.ensureClearDefaults(prefs);
        SettingsProvider.liquidGlassEnabled(prefs);
        readComposerOptics();
        syncPreviewBackgroundStyle();

        // Miuix / HyperOS authentic Light & Dark color tokens
        text = dark ? 0xffe8e8ea : 0xff000000;
        muted = dark ? 0xff8e8e93 : 0xff7f8287;
        background = dark ? 0xff000000 : 0xfff7f7f7;
        surface = dark ? 0xff1c1c1e : 0xffffffff;
        surfacePressed = dark ? 0xff28282c : 0xfff0f0f5;
        subtle = dark ? 0xff2c2c2e : 0xffefeff4;
        accent = dark ? 0xff277af7 : 0xff3482ff;
        accentPressed = dark ? 0xff1f6be0 : 0xff2570eb;
        accentSoft = dark ? 0xff152642 : 0xffeaf2ff;
        line = dark ? 0xff2c2c2e : 0xffebebef;
        okColor = dark ? 0xff34d399 : 0xff16a34a;
        warnColor = dark ? 0xfffbbf24 : 0xffd97706;
        dangerColor = dark ? 0xfff87171 : 0xffe63946;
        systemBars();

        previewGravity.setCallback(() -> {
            if (preview != null) preview.invalidate();
            if (liquidNav != null) liquidNav.invalidate();
        });

        FrameLayout root = new FrameLayout(this);
        root.setClipChildren(false);
        root.setBackgroundColor(background);

        pages = new FrameLayout(this);
        root.addView(pages, new FrameLayout.LayoutParams(-1, -1));

        liquidNav = new LiquidNavBar(this);
        if (Build.VERSION.SDK_INT < 33) {
            liquidNav.setBackground(round(surface, 30));
            navIndicator = new View(this);
            navIndicator.setBackground(round(accentSoft, 24));
            liquidNav.addView(navIndicator, new FrameLayout.LayoutParams(0, dp(54)));
        }
        navRow = new LinearLayout(this);
        navRow.setGravity(Gravity.CENTER);
        navRow.setPadding(dp(10), dp(12), dp(10), dp(12));
        liquidNav.addView(navRow, new FrameLayout.LayoutParams(-1, -1));
        navRow.addOnLayoutChangeListener((view, l, t, r, b, ol, ot, or, ob) -> {
            if (page >= 0 && (r - l != or - ol || b - t != ob - ot)) updateNavigation(false);
        });
        FrameLayout.LayoutParams navLp = new FrameLayout.LayoutParams(
                dp(316), dp(78), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        navLp.bottomMargin = dp(10);
        root.addView(liquidNav, navLp);

        String[] titles = {t("nav_overview"), t("nav_appearance"), t("nav_about")}, icons = {"home", "sliders", "info"};
        for (int i = 0; i < 3; i++) {
            final int target = i;
            LinearLayout item = new LinearLayout(this);
            item.setGravity(Gravity.CENTER);
            item.setOrientation(LinearLayout.VERTICAL);
            Icon icon = new Icon(icons[i], muted);
            item.addView(icon, new LinearLayout.LayoutParams(dp(22), dp(22)));
            TextView label = label(titles[i], 11, muted, true);
            label.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams labelLp = new LinearLayout.LayoutParams(-2, -2);
            labelLp.topMargin = dp(3);
            item.addView(label, labelLp);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
            lp.leftMargin = dp(2);
            lp.rightMargin = dp(2);
            navRow.addView(item, lp);
            item.setContentDescription(titles[i]);
            item.setOnClickListener(v -> showPage(target));
            item.setFocusable(true);
            navItems[i] = item;
            navLabels[i] = label;
            navIcons[i] = icon;
        }
        setContentView(root);
        int initial = 0;
        if (saved != null) {
            initial = Palette.clamp(saved.getInt("page", 0), 0, 2);
            appearanceTab = Palette.clamp(saved.getInt("appearance_tab", 0), 0, 2);
            previewDark = saved.getBoolean("preview_dark", dark);
            wallpaperEditDark = saved.getBoolean("wallpaper_edit_dark", dark);
            int[] old = saved.getIntArray("offsets");
            if (old != null && old.length == 3) System.arraycopy(old, 0, offsets, 0, 3);
        }
        indicatorIndex = initial;
        showPage(initial);
    }

    private void systemBars() {
        try {
            getWindow().getClass().getMethod("setStatusBarColor", int.class).invoke(getWindow(), background);
            getWindow().getClass().getMethod("setNavigationBarColor", int.class).invoke(getWindow(), background);
            getWindow().getDecorView().setSystemUiVisibility(dark ? 0 : 0x2000 | 0x10);
            getWindow().getClass().getMethod("setNavigationBarContrastEnforced", boolean.class).invoke(getWindow(), false);
        } catch (ReflectiveOperationException ignored) {}
    }

    private void showPage(int next) {
        if (page == next) {
            animateIndicatorTo(next, false);
            return;
        }
        int previous = page;
        finishPageTransition();
        ScrollView old = scroll;
        if (old != null && previous >= 0) offsets[previous] = old.getScrollY();
        boolean animate = previous >= 0 && pages.getWidth() > 0 && animationsAllowed();
        page = next;
        preview = null;
        wallpaperThumb = null;
        effectLabel = null;
        restartButton = null;
        hookStatusValue = null;
        versionStatusValue = null;
        if (!animate) pages.removeAllViews();
        else ((PageScrollView) old).interactive = false;
        scroll = new PageScrollView();
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        scroll.setId(0x5100 + next);
        FrameLayout shell = new FrameLayout(this);
        LinearLayout content = column();
        content.setPadding(dp(12), dp(14), dp(12), dp(108));
        int width = Math.min(getResources().getDisplayMetrics().widthPixels, dp(620));
        shell.addView(content, new FrameLayout.LayoutParams(width, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        scroll.addView(shell, new ScrollView.LayoutParams(-1, -2));
        pages.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        if (next == 0) overview(content);
        else if (next == 1) appearance(content);
        else about(content);
        updateNavigation(animate);
        final ScrollView current = scroll;
        final int position = offsets[next];
        current.post(() -> {
            current.scrollTo(0, position);
            if (liquidNav != null) liquidNav.invalidate();
        });
        if (animate) animatePage(old, current, next > previous ? 1 : -1);
    }

    private boolean animationsAllowed() {
        try {
            return (Boolean) ValueAnimator.class.getMethod("areAnimatorsEnabled").invoke(null);
        } catch (ReflectiveOperationException ignored) {
            return true;
        }
    }

    private void animatePage(ScrollView old, ScrollView incoming, int direction) {
        outgoingPage = old;
        float distance = direction * pages.getWidth();
        incoming.setTranslationX(distance);
        incoming.setAlpha(0.75f);
        ValueAnimator animation = ValueAnimator.ofFloat(0, 1);
        pageAnimation = animation;
        animation.setDuration(TAB_DURATION);
        animation.setInterpolator(new DecelerateInterpolator(1.5f));
        animation.addUpdateListener(value -> {
            float fraction = (Float) value.getAnimatedValue();
            incoming.setTranslationX(distance * (1 - fraction));
            incoming.setAlpha(0.75f + 0.25f * fraction);
            old.setTranslationX(-distance * fraction);
            old.setAlpha(1 - 0.25f * fraction);
            if (liquidNav != null) liquidNav.invalidate();
        });
        animation.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator finished) {
                if (pageAnimation != animation) return;
                incoming.setTranslationX(0);
                incoming.setAlpha(1);
                pages.removeView(old);
                outgoingPage = null;
                pageAnimation = null;
                if (liquidNav != null) liquidNav.invalidate();
            }
        });
        animation.start();
    }

    private void finishPageTransition() {
        if (pageAnimation != null) {
            ValueAnimator animation = pageAnimation;
            pageAnimation = null;
            animation.removeAllListeners();
            animation.cancel();
        }
        if (outgoingPage != null) {
            pages.removeView(outgoingPage);
            outgoingPage = null;
        }
        if (scroll != null) {
            scroll.setTranslationX(0);
            scroll.setAlpha(1);
            ((PageScrollView) scroll).interactive = true;
        }
    }

    private void updateNavigation(boolean animate) {
        String[] navTitles = {t("nav_overview"), t("nav_appearance"), t("nav_about")};
        for (int i = 0; i < 3; i++) {
            navItems[i].setSelected(i == page);
            navItems[i].setContentDescription(navTitles[i] + (i == page ? t("nav_current_suffix") : ""));
        }
        if (Build.VERSION.SDK_INT >= 33) {
            for (int i = 0; i < 3; i++) {
                navLabels[i].setTextColor(muted);
                navIcons[i].color(muted);
            }
            animateIndicatorTo(page, animate);
            return;
        }
        if (navAnimation != null) {
            navAnimation.cancel();
            navAnimation = null;
        }
        View target = navItems[page];
        float fromX = navIndicator.getTranslationX(), toX = target.getLeft();
        if (target.getWidth() > 0) {
            ViewGroup.LayoutParams lp = navIndicator.getLayoutParams();
            if (lp.width != target.getWidth() || lp.height != target.getHeight()) {
                lp.width = target.getWidth();
                lp.height = target.getHeight();
                navIndicator.setLayoutParams(lp);
            }
            navIndicator.setTranslationY(target.getTop());
        }
        if (!animate || target.getWidth() == 0 || !animationsAllowed()) {
            navIndicator.setTranslationX(toX);
            for (int i = 0; i < 3; i++) {
                int color = i == page ? accent : muted;
                navLabels[i].setTextColor(color);
                navIcons[i].color(color);
            }
            return;
        }
        int[] from = new int[3], to = new int[3];
        for (int i = 0; i < 3; i++) {
            from[i] = navLabels[i].getCurrentTextColor();
            to[i] = i == page ? accent : muted;
        }
        ValueAnimator animation = ValueAnimator.ofFloat(0, 1);
        navAnimation = animation;
        animation.setDuration(TAB_DURATION);
        animation.setInterpolator(new DecelerateInterpolator(1.5f));
        animation.addUpdateListener(value -> {
            float fraction = (Float) value.getAnimatedValue();
            navIndicator.setTranslationX(fromX + (toX - fromX) * fraction);
            for (int i = 0; i < 3; i++) {
                int color = blendColor(from[i], to[i], fraction);
                navLabels[i].setTextColor(color);
                navIcons[i].color(color);
            }
        });
        animation.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator finished) {
                if (navAnimation == animation) navAnimation = null;
            }
        });
        animation.start();
    }

    private void animateIndicatorTo(float targetIndex, boolean pulsePress) {
        if (navAnimation != null) {
            navAnimation.cancel();
            navAnimation = null;
        }
        if (!animationsAllowed()) {
            indicatorIndex = targetIndex;
            dropletTilt = 0f;
            if (liquidNav != null) liquidNav.invalidate();
            return;
        }
        final float startIndex = indicatorIndex;
        final float delta = targetIndex - startIndex;
        if (Math.abs(delta) < 0.002f) {
            indicatorIndex = targetIndex;
            if (liquidNav != null) liquidNav.invalidate();
            return;
        }
        dropletTilt = Math.max(-1f, Math.min(1f, delta));
        ValueAnimator anim = ValueAnimator.ofFloat(0f, 1f);
        navAnimation = anim;
        anim.setDuration(TAB_DURATION);
        anim.setInterpolator(new DecelerateInterpolator(1.6f));
        anim.addUpdateListener(v -> {
            float f = (Float) v.getAnimatedValue();
            indicatorIndex = startIndex + delta * f;
            if (pulsePress) {
                float arc = (float) Math.sin(f * Math.PI);
                dropletPress = Math.max(dropletPress, arc * 0.65f);
            }
            dropletTilt = Math.max(-1f, Math.min(1f, delta * (1f - f)));
            if (liquidNav != null) liquidNav.invalidate();
        });
        anim.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                if (navAnimation == anim) {
                    navAnimation = null;
                    indicatorIndex = targetIndex;
                    dropletTilt = 0f;
                    if (pulsePress && dropletPress > 0f) animateDropletPress(0f);
                    if (liquidNav != null) liquidNav.invalidate();
                }
            }
        });
        anim.start();
    }

    private void animateDropletPress(float target) {
        if (pressAnimation != null) {
            pressAnimation.cancel();
            pressAnimation = null;
        }
        if (!animationsAllowed()) {
            dropletPress = target;
            if (liquidNav != null) liquidNav.invalidate();
            return;
        }
        final float start = dropletPress;
        if (Math.abs(target - start) < 0.005f) {
            dropletPress = target;
            return;
        }
        ValueAnimator anim = ValueAnimator.ofFloat(start, target);
        pressAnimation = anim;
        anim.setDuration(target > start ? 160 : 240);
        anim.setInterpolator(new DecelerateInterpolator(1.5f));
        anim.addUpdateListener(v -> {
            dropletPress = (Float) v.getAnimatedValue();
            if (liquidNav != null) liquidNav.invalidate();
        });
        anim.start();
    }

    private int blendColor(int from, int to, float fraction) {
        int result = 0xff000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            int a = (from >>> shift) & 255, b = (to >>> shift) & 255;
            result |= Math.round(a + (b - a) * fraction) << shift;
        }
        return result;
    }

    @Override protected void onPause() {
        previewGravity.stop();
        finishPageTransition();
        if (page >= 0) updateNavigation(false);
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        activeSettings = new WeakReference<>(this);
        syncPreviewSensor();
        updateRestartButton();
        refreshDiagnostics();
        if (liquidNav != null) liquidNav.invalidate();
    }

    private void syncPreviewSensor() {
        boolean wantSensor = Build.VERSION.SDK_INT >= 33
                && prefs.getBoolean(GravityTilt.PREF_KEY, false)
                && prefs.getBoolean(SettingsProvider.LIQUID_GLASS_PREF, true);
        previewGravity.update(this, wantSensor);
    }

    private final class PageScrollView extends ScrollView {
        boolean interactive = true;
        PageScrollView() { super(MainActivity.this); }
        @Override public boolean dispatchTouchEvent(MotionEvent event) {
            return !interactive || super.dispatchTouchEvent(event);
        }
        @Override protected void onScrollChanged(int l, int t, int oldl, int oldt) {
            super.onScrollChanged(l, t, oldl, oldt);
            if (liquidNav != null) liquidNav.invalidate();
        }
    }

    /**
     * Floating Apple iOS 26-style Liquid Glass bottom bar:
     * frosted pill rail + crystal-clear unblurred 7-band dispersive active droplet.
     */
    private final class LiquidNavBar extends FrameLayout {
        private LiquidGlassRenderer lensRenderer;
        private final LiquidGlassRenderer.OpticsParams railOptics = new LiquidGlassRenderer.OpticsParams();
        private final LiquidGlassRenderer.OpticsParams dropletOptics = new LiquidGlassRenderer.OpticsParams();
        private final RectF railRect = new RectF();
        private final RectF dropletRect = new RectF();
        private final RectF shadowRect = new RectF();
        private final Path dropletClip = new Path();
        private final Paint railPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean capturing;
        private boolean dragging;
        private float downX;
        private float lastX;

        LiquidNavBar(Context context) {
            super(context);
            setWillNotDraw(false);
            setClipChildren(false);
            setClipToPadding(false);
        }

        @Override public boolean onInterceptTouchEvent(MotionEvent ev) {
            if (Build.VERSION.SDK_INT < 33) return super.onInterceptTouchEvent(ev);
            int action = ev.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                downX = lastX = ev.getX();
                dragging = false;
                animateDropletPress(1f);
            } else if (action == MotionEvent.ACTION_MOVE) {
                if (Math.abs(ev.getX() - downX) > dp(7)) {
                    dragging = true;
                    return true;
                }
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                animateDropletPress(0f);
            }
            return super.onInterceptTouchEvent(ev);
        }

        @Override public boolean onTouchEvent(MotionEvent ev) {
            if (Build.VERSION.SDK_INT < 33) return super.onTouchEvent(ev);
            int action = ev.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                downX = lastX = ev.getX();
                dragging = false;
                animateDropletPress(1f);
                return true;
            } else if (action == MotionEvent.ACTION_MOVE) {
                float x = ev.getX();
                if (Math.abs(x - downX) > dp(6)) dragging = true;
                if (dragging && navRow.getWidth() > 0) {
                    if (navAnimation != null) {
                        navAnimation.cancel();
                        navAnimation = null;
                    }
                    float padL = navRow.getPaddingLeft();
                    float innerW = Math.max(1f, navRow.getWidth() - padL - navRow.getPaddingRight());
                    float tabW = innerW / 3f;
                    float pos = (x - padL) / tabW - 0.5f;
                    indicatorIndex = Math.max(0f, Math.min(2f, pos));
                    dropletTilt = Math.max(-1f, Math.min(1f, (x - lastX) / Math.max(1f, dp(5))));
                    lastX = x;
                    invalidate();
                }
                return true;
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                int target = Math.max(0, Math.min(2, Math.round(indicatorIndex)));
                if (!dragging) {
                    float padL = navRow.getPaddingLeft();
                    float innerW = Math.max(1f, navRow.getWidth() - padL - navRow.getPaddingRight());
                    target = Math.max(0, Math.min(2, (int) ((ev.getX() - padL) / (innerW / 3f))));
                    performClick();
                }
                dragging = false;
                dropletTilt = 0f;
                animateDropletPress(0f);
                showPage(target);
                return true;
            }
            return super.onTouchEvent(ev);
        }

        @Override public boolean performClick() {
            return super.performClick();
        }

        @Override protected void dispatchDraw(Canvas canvas) {
            if (capturing) return;
            if (Build.VERSION.SDK_INT < 33 || !canvas.isHardwareAccelerated() || getWidth() <= 0 || getHeight() <= 0) {
                super.dispatchDraw(canvas);
                return;
            }
            if (lensRenderer == null) lensRenderer = new LiquidGlassRenderer();
            float density = getResources().getDisplayMetrics().density;
            float w = getWidth();
            float h = getHeight();
            railRect.set(dp(4), dp(7), w - dp(4), h - dp(7));
            float railCorner = railRect.height() * 0.5f;
            float sensorX = previewGravity.tiltX();
            float sensorY = previewGravity.tiltY();
            float dispScale = composerOptics.dispersionScale();
            float rimScale = composerOptics.highlightScale();
            float refScale = composerOptics.refractionScale();
            boolean powerSave = !prefs.getBoolean(FlowModule.HIGH_REFRESH_KEY, false)
                    && prefs.getBoolean(FlowModule.PERFORMANCE_MODE_KEY, true);

            shadowPaint.setColor(dark ? 0x36000000 : 0x14162038);
            shadowRect.set(railRect.left + dp(2), railRect.top + dp(3), railRect.right - dp(2), railRect.bottom + dp(4));
            canvas.drawRoundRect(shadowRect, railCorner, railCorner, shadowPaint);

            railOptics.setUniformRadius(railCorner);
            railOptics.bevel = dp(14);
            railOptics.refractAmount = dp(12) * refScale;
            railOptics.dispersion = 0.20f * dispScale;
            railOptics.blurPx = dp(8);
            railOptics.density = density;
            railOptics.dark = dark;
            railOptics.powerSave = powerSave;
            railOptics.tint = dark ? 0xc21a1d26 : 0xd6fbfcff;
            railOptics.pressure = dropletPress * 0.25f;
            railOptics.tilt = Math.max(-1f, Math.min(1f, sensorX + dropletTilt * 0.4f));
            railOptics.tiltY = sensorY;
            railOptics.focus = (indicatorIndex - 1f);
            railOptics.focusY = 0f;
            railOptics.materialOpacity = dark ? 0.76f : 0.84f;
            railOptics.rimStrength = 0.78f * rimScale;
            railOptics.innerShadow = 0.50f;
            boolean railDrawn = lensRenderer.draw(canvas, "navRail", railRect, w, h, railOptics,
                    (rec, left, top, right, bottom) -> {
                        rec.drawColor(background);
                        drawPagesInto(rec);
                        return true;
                    }, null);
            if (!railDrawn) {
                railPaint.setColor(dark ? 0xe61d1f25 : 0xf2ffffff);
                canvas.drawRoundRect(railRect, railCorner, railCorner, railPaint);
            }

            for (int i = 0; i < 3; i++) {
                navLabels[i].setTextColor(muted);
                navIcons[i].color(muted);
            }
            super.dispatchDraw(canvas);

            float padL = navRow.getPaddingLeft();
            float innerW = Math.max(1f, w - padL - navRow.getPaddingRight());
            float tabW = innerW / 3f;
            float centerX = padL + (indicatorIndex + 0.5f) * tabW;
            float centerY = h * 0.5f;
            float dropW = tabW + dp(6) + dp(18) * dropletPress;
            float dropH = dp(54) + dp(16) * dropletPress;
            dropletRect.set(centerX - dropW * 0.5f, centerY - dropH * 0.5f,
                    centerX + dropW * 0.5f, centerY + dropH * 0.5f);
            float dropCorner = dropH * 0.5f;

            int shadowSave = canvas.save();
            try {
                dropletClip.rewind();
                dropletClip.addRoundRect(dropletRect, dropCorner, dropCorner, Path.Direction.CW);
                canvas.clipOutPath(dropletClip);
                shadowPaint.setColor(dark ? 0x38000000 : 0x1612203b);
                shadowRect.set(dropletRect.left, dropletRect.top + dp(2), dropletRect.right, dropletRect.bottom + dp(4));
                canvas.drawRoundRect(shadowRect, dropCorner, dropCorner, shadowPaint);
            } finally {
                canvas.restoreToCount(shadowSave);
            }

            dropletOptics.setUniformRadius(dropCorner);
            dropletOptics.bevel = Math.min(dropH * 0.45f, density * 16.5f);
            dropletOptics.refractAmount = density * (15.5f + 7.5f * dropletPress) * refScale;
            dropletOptics.dispersion = 0.46f * dispScale;
            dropletOptics.blurPx = 0f;
            dropletOptics.density = density;
            dropletOptics.dark = dark;
            dropletOptics.powerSave = powerSave;
            dropletOptics.tint = dark ? 0x09ffffff : 0x04000000;
            dropletOptics.pressure = 0.35f + 0.65f * dropletPress;
            dropletOptics.tilt = Math.max(-1f, Math.min(1f, sensorX + dropletTilt));
            dropletOptics.tiltY = sensorY;
            dropletOptics.focus = 0f;
            dropletOptics.focusY = 0f;
            dropletOptics.materialOpacity = 0f;
            dropletOptics.rimStrength = 1.18f * rimScale;
            dropletOptics.innerShadow = 1.06f;

            lensRenderer.draw(canvas, "navDroplet", dropletRect, w, h, dropletOptics,
                    (rec, left, top, right, bottom) -> {
                        rec.drawColor(background);
                        drawPagesInto(rec);
                        railPaint.setColor(dark ? 0xde1b1d25 : 0xf0fafcff);
                        rec.drawRoundRect(railRect, railCorner, railCorner, railPaint);
                        for (int i = 0; i < 3; i++) {
                            navLabels[i].setTextColor(accent);
                            navIcons[i].color(accent);
                        }
                        int s = rec.save();
                        float mag = 1.04f + 0.08f * dropletPress;
                        rec.scale(mag, mag, centerX, centerY);
                        super.dispatchDraw(rec);
                        rec.restoreToCount(s);
                        for (int i = 0; i < 3; i++) {
                            navLabels[i].setTextColor(muted);
                            navIcons[i].color(muted);
                        }
                        return true;
                    }, null);
        }

        private void drawPagesInto(Canvas rec) {
            if (pages == null) return;
            capturing = true;
            int save = rec.save();
            try {
                rec.translate(-getLeft(), -getTop());
                pages.draw(rec);
            } finally {
                rec.restoreToCount(save);
                capturing = false;
            }
        }
    }

    private void heading(LinearLayout parent, String title, String subtitle, boolean showBrandIcon) {
        LinearLayout header = column();
        header.setPadding(dp(10), dp(6), dp(10), 0);
        LinearLayout brand = row();
        brand.setGravity(Gravity.CENTER_VERTICAL);
        TextView word = label("CHATGPT  /  FLOW", 11, muted, true);
        brand.addView(word, new LinearLayout.LayoutParams(0, -2, 1));
        TextView version = label("v" + appVersion(), 11, accent, true);
        version.setPadding(dp(9), dp(4), dp(9), dp(4));
        version.setBackground(round(accentSoft, 10));
        brand.addView(version);
        header.addView(brand);
        space(header, 10);
        LinearLayout titleRow = row();
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout titleCopy = column();
        TextView titleView = label(title, 30, text, false);
        titleView.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        titleCopy.addView(titleView);
        space(titleCopy, 4);
        titleCopy.addView(label(subtitle, 13, muted, false));
        titleRow.addView(titleCopy, new LinearLayout.LayoutParams(0, -2, 1));
        if (showBrandIcon) {
            HeroAppIcon appIcon = new HeroAppIcon(14);
            LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(46), dp(46));
            iconLp.leftMargin = dp(12);
            titleRow.addView(appIcon, iconLp);
        }
        header.addView(titleRow, new LinearLayout.LayoutParams(-1, -2));
        parent.addView(header);
        space(parent, 16);
    }

    private String t(String key) {
        return I18n.tr(lang, key);
    }

    private String tf(String key, Object... args) {
        return I18n.fmt(lang, key, args);
    }

    private void overview(LinearLayout parent) {
        heading(parent, t("overview_title"), t("slogan"), true);

        // Interactive Preview Sandbox: top segmented capsule + draggable simulated messages + bottom composer.
        FrameLayout hero = new FrameLayout(this);
        preview = new Preview();
        preview.setContentDescription(t("sandbox_cd"));
        hero.addView(preview, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout overlay = column();
        overlay.setPadding(dp(18), dp(16), dp(18), dp(18));

        // Top simulated modern ChatGPT 1.2026 chrome (left menu + center light/dark preview pill + right voice circle)
        int pText = previewDark ? 0xffe8e8ea : 0xff000000;
        int pMuted = previewDark ? 0xff989ba6 : 0xff6f7588;
        LinearLayout topChrome = row();
        topChrome.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout leftBtn = new FrameLayout(this);
        Icon menuGlyph = new Icon("menu", pText);
        leftBtn.addView(menuGlyph, new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        preview.topLeftBtn = leftBtn;
        topChrome.addView(leftBtn, new LinearLayout.LayoutParams(dp(38), dp(38)));

        topChrome.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));

        LinearLayout themeTogglePill = row();
        themeTogglePill.setGravity(Gravity.CENTER);
        themeTogglePill.setPadding(dp(11), dp(7), dp(12), dp(7));
        Icon themeToggleIcon = new Icon(previewDark ? "moon" : "sun", previewDark ? 0xfffbbf24 : 0xfff59e0b, 1.9f);
        themeTogglePill.addView(themeToggleIcon, new LinearLayout.LayoutParams(dp(15), dp(15)));
        TextView themeToggleText = label(previewDark ? t("sandbox_preview_dark") : t("sandbox_preview_light"), 12, pText, true);
        LinearLayout.LayoutParams ttpLp = new LinearLayout.LayoutParams(-2, -2);
        ttpLp.leftMargin = dp(6);
        themeTogglePill.addView(themeToggleText, ttpLp);
        themeTogglePill.setContentDescription(t("sandbox_preview_toggle_cd"));
        preview.topThemeBtn = themeTogglePill;
        topChrome.addView(themeTogglePill, new LinearLayout.LayoutParams(-2, dp(34)));

        topChrome.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));

        FrameLayout rightBtn = new FrameLayout(this);
        Icon voiceGlyph = new Icon("wave", pText);
        rightBtn.addView(voiceGlyph, new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        rightBtn.setContentDescription(t("sandbox_ai_rim_cd"));
        rightBtn.setOnClickListener(v -> {
            if (preview != null) preview.triggerAiRimDemo();
        });
        preview.topRightBtn = rightBtn;
        topChrome.addView(rightBtn, new LinearLayout.LayoutParams(dp(38), dp(38)));

        overlay.addView(topChrome, new LinearLayout.LayoutParams(-1, -2));
        // Live draggable mini conversation viewport (drawn in Preview.onDraw: user bubble + code block)
        space(overlay, 134);

        LinearLayout composer = row();
        composer.setGravity(Gravity.CENTER_VERTICAL);
        composer.setPadding(dp(14), dp(11), dp(14), dp(11));
        preview.composer = composer;
        Icon plus = new Icon("plus", pText);
        composer.addView(plus, new LinearLayout.LayoutParams(dp(18), dp(18)));
        TextView prompt = label(t("sandbox_prompt"), 13, previewDark ? 0xffd0d4e0 : 0xff6f7588, false);
        LinearLayout.LayoutParams promptLp = new LinearLayout.LayoutParams(0, -2, 1);
        promptLp.leftMargin = dp(12);
        prompt.setOnClickListener(v -> {
            if (preview != null) preview.triggerTypingDemo();
        });
        preview.composerPrompt = prompt;
        composer.addView(prompt, promptLp);
        Icon wave = new Icon("wave", accent);
        wave.setContentDescription(t("sandbox_ai_rim_cd"));
        wave.setOnClickListener(v -> {
            if (preview != null) preview.triggerAiRimDemo();
        });
        composer.addView(wave, new LinearLayout.LayoutParams(dp(20), dp(20)));
        overlay.addView(composer, new LinearLayout.LayoutParams(-1, -2));
        space(overlay, 10);

        // Simulated 4-tab floating Liquid Glass bottom dock matching ChatGPT 1.2026.349
        LinearLayout mockDock = row();
        mockDock.setGravity(Gravity.CENTER_VERTICAL);
        mockDock.setPadding(dp(6), dp(5), dp(6), dp(5));
        String[] dockIcons = {"home", "bubble", "code", "grid4"};
        Icon[] dockIconViews = new Icon[4];
        for (int i = 0; i < 4; i++) {
            final int tabIdx = i;
            FrameLayout slot = new FrameLayout(this);
            Icon ic = new Icon(dockIcons[i], i == 0 ? pText : pMuted);
            dockIconViews[i] = ic;
            slot.addView(ic, new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
            slot.setOnClickListener(v -> preview.selectDockTab(tabIdx, dockIconViews));
            mockDock.addView(slot, new LinearLayout.LayoutParams(0, dp(34), 1));
        }
        preview.mockDockView = mockDock;
        themeTogglePill.setOnClickListener(v -> {
            vibrateTactile(v, false);
            previewDark = !previewDark;
            int nextText = previewDark ? 0xffe8e8ea : 0xff000000;
            int nextMuted = previewDark ? 0xff989ba6 : 0xff6f7588;
            menuGlyph.color(nextText);
            voiceGlyph.color(nextText);
            plus.color(nextText);
            prompt.setTextColor(previewDark ? 0xffd0d4e0 : 0xff6f7588);
            themeToggleText.setText(previewDark ? t("sandbox_preview_dark") : t("sandbox_preview_light"));
            themeToggleText.setTextColor(nextText);
            themeToggleIcon.setKind(previewDark ? "moon" : "sun", previewDark ? 0xfffbbf24 : 0xfff59e0b);
            for (int i = 0; i < dockIconViews.length; i++) {
                dockIconViews[i].color(i == preview.selectedTab ? nextText : nextMuted);
            }
            preview.invalidate();
        });
        overlay.addView(mockDock, new LinearLayout.LayoutParams(-1, dp(44)));

        hero.addView(overlay, new FrameLayout.LayoutParams(-1, -2));
        overlay.measure(
                View.MeasureSpec.makeMeasureSpec(Math.min(getResources().getDisplayMetrics().widthPixels, dp(620)) - dp(24), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        parent.addView(hero, new LinearLayout.LayoutParams(-1, Math.max(dp(304), overlay.getMeasuredHeight())));
        space(parent, 8);
        TextView sandboxTip = label(t("sandbox_tip"), 11, muted, false);
        sandboxTip.setGravity(Gravity.CENTER);
        parent.addView(sandboxTip, new LinearLayout.LayoutParams(-1, -2));
        space(parent, 12);

        LinearLayout master = card(parent);
        toggle(master, "flow", BADGE_BLUE, t("master_title"), t("master_sub_default"), "enabled", true);
        space(parent, 12);

        restartButton = actionWithIcon(parent, "refresh", t("restart_btn"), this::restartChatGPT);
        updateRestartButton();
        space(parent, 8);
        TextView hint = label(t("restart_hint"), 11, muted, false);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(dp(8), 0, dp(8), 0);
        parent.addView(hint);

        section(parent, t("diag_section"), t("diag_section_sub"));
        LinearLayout diag = card(parent);
        hookStatusValue = statusRow(diag, "lsposed", BADGE_BLUE, t("diag_hook_label"), t("diag_checking"));
        dividerInset(diag);
        versionStatusValue = statusRow(diag, "chatgpt", BADGE_OPENAI, t("diag_version_label"), t("diag_checking"));
        dividerInset(diag);
        actionLinkRow(diag, "export_clip", BADGE_SLATE, t("diag_copy_title"), t("diag_copy_sub"),
                this::copyDiagnosticsToClipboard);
        refreshDiagnostics();

        section(parent, t("stats_section"), t("stats_section_sub"));
        String bgModeNow = Palette.normalizeBgMode(prefs.getString(Palette.BG_MODE_KEY, Palette.BG_MODE_FLOW));
        boolean hasLightNow = WallpaperStore.hasWallpaper(this, false);
        boolean hasDarkNow = WallpaperStore.hasWallpaper(this, true);
        String bgText = Palette.BG_MODE_WALLPAPER.equals(bgModeNow)
                ? (hasLightNow && hasDarkNow ? t("stat_bg_dual_wallpaper")
                        : ((hasLightNow || hasDarkNow) ? t("stat_bg_wallpaper") : t("stat_bg_wallpaper_empty")))
                : (Palette.BG_MODE_MATERIAL_YOU.equals(bgModeNow) ? t("stat_bg_material_you")
                        : I18n.themeName(lang, prefs.getString(Palette.FLOW_THEME_KEY, Palette.THEME_AURORA)));
        String bgIcon = Palette.BG_MODE_WALLPAPER.equals(bgModeNow) ? "image"
                : (Palette.BG_MODE_MATERIAL_YOU.equals(bgModeNow) ? "droplet" : "palette");
        int bgColor = Palette.BG_MODE_WALLPAPER.equals(bgModeNow) ? BADGE_PINK
                : (Palette.BG_MODE_MATERIAL_YOU.equals(bgModeNow) ? BADGE_CYAN : BADGE_PURPLE);
        LinearLayout stats = row();
        stat(stats, t("stat_bg_style"), bgText, bgIcon, bgColor, true, () -> openAppearanceTab(0));
        stats.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
        stat(stats, t("stat_transparency"), prefs.getInt(ComposerOptics.TRANSPARENCY_KEY, ComposerOptics.DEFAULT_TRANSPARENCY) + "%",
                "opacity", BADGE_BLUE, false, () -> openAppearanceTab(1));
        stats.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
        stat(stats, t("stat_dispersion"), prefs.getInt(ComposerOptics.DISPERSION_KEY, ComposerOptics.DEFAULT_DISPERSION) + "%",
                "rainbow", BADGE_AMBER, false, () -> openAppearanceTab(1));
        parent.addView(stats);
    }

    private void openAppearanceTab(int subTab) {
        appearanceTab = Palette.clamp(subTab, 0, 2);
        offsets[1] = 0;
        if (page == 1) reloadAppearancePage();
        else showPage(1);
    }

    private TextView statusRow(LinearLayout parent, String icon, int badgeColor, String name, String initial) {
        LinearLayout row = row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(14), dp(16), dp(14));
        row.addView(colorBadge(icon, badgeColor, 34, 9), new LinearLayout.LayoutParams(dp(34), dp(34)));
        TextView title = label(name, 15, text, true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-2, -2);
        tlp.leftMargin = dp(12);
        row.addView(title, tlp);
        TextView value = label(initial, 12, muted, false);
        value.setGravity(Gravity.END);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0, -2, 1);
        vlp.leftMargin = dp(10);
        row.addView(value, vlp);
        parent.addView(row);
        return value;
    }

    private void refreshDiagnostics() {
        if (hookStatusValue == null || versionStatusValue == null) return;
        long installedCode = -1;
        String installedName = null;
        try {
            PackageInfo info = getPackageManager().getPackageInfo(ChatGptRestart.PACKAGE, 0);
            installedName = info.versionName;
            installedCode = info.getLongVersionCode();
        } catch (PackageManager.NameNotFoundException ignored) {
        }

        if (installedCode < 0) {
            versionStatusValue.setText(t("diag_not_installed"));
            versionStatusValue.setTextColor(warnColor);
            hookStatusValue.setText(t("diag_wait_install"));
            hookStatusValue.setTextColor(muted);
            return;
        }

        boolean supported = ComposeSymbols.isSupportedBuild(installedCode);
        SharedPreferences diag = getSharedPreferences(SettingsProvider.DIAG_PREFS, 0);
        int hookBuild = diag.getInt("hook_build", -1);
        int matchedBuild = diag.getInt("matched_build", -1);
        String compatMode = diag.getString("compat_mode", "");
        long hookTime = diag.getLong("hook_time", 0L);
        boolean activeHandshake = hookTime > 0 && hookBuild == installedCode;

        if (supported) {
            versionStatusValue.setText(tf("diag_ver_exact", installedName, installedCode));
            versionStatusValue.setTextColor(okColor);
        } else if (activeHandshake && "isomorphic".equals(compatMode) && matchedBuild > 0) {
            versionStatusValue.setText(tf("diag_ver_iso", installedName, installedCode));
            versionStatusValue.setTextColor(okColor);
        } else if (activeHandshake && "auto".equals(compatMode)) {
            versionStatusValue.setText(tf("diag_ver_auto", installedName, installedCode));
            versionStatusValue.setTextColor(accent);
        } else {
            versionStatusValue.setText(tf("diag_ver_unlisted", installedName, installedCode));
            versionStatusValue.setTextColor(warnColor);
        }

        if (activeHandshake) {
            if ("auto".equals(compatMode)) {
                hookStatusValue.setText(t("diag_hook_auto"));
                hookStatusValue.setTextColor(accent);
            } else if ("isomorphic".equals(compatMode)) {
                hookStatusValue.setText(tf("diag_hook_iso", matchedBuild));
                hookStatusValue.setTextColor(okColor);
            } else {
                hookStatusValue.setText(t("diag_hook_exact"));
                hookStatusValue.setTextColor(okColor);
            }
        } else {
            hookStatusValue.setText(t("diag_hook_wait"));
            hookStatusValue.setTextColor(muted);
        }
    }

    private void appearance(LinearLayout parent) {
        heading(parent, t("appearance_title"), t("appearance_subtitle"), false);

        // Miuix Segmented Control sub-navigation rail
        LinearLayout subRail = row();
        subRail.setGravity(Gravity.CENTER_VERTICAL);
        subRail.setPadding(dp(4), dp(4), dp(4), dp(4));
        subRail.setBackground(round(dark ? 0xff1c1c1e : 0xffebebef, 14));
        appearanceTabPill(subRail, "palette", t("tab_background"), 0);
        subRail.addView(new View(this), new LinearLayout.LayoutParams(dp(4), 1));
        appearanceTabPill(subRail, "glass", t("tab_glass"), 1);
        subRail.addView(new View(this), new LinearLayout.LayoutParams(dp(4), 1));
        appearanceTabPill(subRail, "bolt", t("tab_advanced"), 2);
        parent.addView(subRail, new LinearLayout.LayoutParams(-1, -2));
        space(parent, 16);

        if (appearanceTab == 0) {
            appearanceBackgroundTab(parent);
        } else if (appearanceTab == 1) {
            appearanceGlassTab(parent);
        } else {
            appearanceAdvancedTab(parent);
        }
    }

    private void appearanceTabPill(LinearLayout rail, String icon, String title, int tabIndex) {
        boolean selected = appearanceTab == tabIndex;
        LinearLayout pill = row();
        pill.setGravity(Gravity.CENTER);
        pill.setPadding(dp(10), dp(10), dp(10), dp(10));
        if (selected) {
            pill.setBackground(round(dark ? 0xff2f2f34 : 0xffffffff, 11));
            if (Build.VERSION.SDK_INT >= 21) pill.setElevation(dark ? 0f : dp(1));
        }
        pill.addView(new Icon(icon, selected ? accent : muted, 1.9f), new LinearLayout.LayoutParams(dp(16), dp(16)));
        TextView tv = label(title, 13, selected ? text : muted, selected);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = dp(6);
        pill.addView(tv, lp);
        pill.setFocusable(true);
        pill.setOnClickListener(v -> {
            if (appearanceTab == tabIndex) return;
            appearanceTab = tabIndex;
            offsets[1] = 0;
            reloadAppearancePage();
        });
        rail.addView(pill, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private void appearanceBackgroundTab(LinearLayout parent) {
        String bgMode = Palette.normalizeBgMode(prefs.getString(Palette.BG_MODE_KEY, Palette.BG_MODE_FLOW));
        String flowTheme = Palette.normalizeTheme(prefs.getString(Palette.FLOW_THEME_KEY, Palette.THEME_AURORA));
        boolean hasLightWall = WallpaperStore.hasWallpaper(this, false);
        boolean hasDarkWall = WallpaperStore.hasWallpaper(this, true);
        boolean hasSlotWall = wallpaperEditDark ? hasDarkWall : hasLightWall;
        boolean hasOtherWall = wallpaperEditDark ? hasLightWall : hasDarkWall;
        boolean hasAnyWall = hasLightWall || hasDarkWall;

        sectionLabel(parent, t("bg_mode_section"), "palette");
        LinearLayout modeRow = row();
        modePill(modeRow, "palette", BADGE_PURPLE, t("mode_flow"), Palette.BG_MODE_FLOW.equals(bgMode), () -> selectBgMode(Palette.BG_MODE_FLOW));
        modeRow.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
        modePill(modeRow, "droplet", BADGE_CYAN, t("mode_material_you"), Palette.BG_MODE_MATERIAL_YOU.equals(bgMode), () -> selectBgMode(Palette.BG_MODE_MATERIAL_YOU));
        modeRow.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
        modePill(modeRow, "image", BADGE_PINK, t("mode_wallpaper"), Palette.BG_MODE_WALLPAPER.equals(bgMode), () -> selectBgMode(Palette.BG_MODE_WALLPAPER));
        parent.addView(modeRow);
        space(parent, 16);

        if (Palette.BG_MODE_FLOW.equals(bgMode)) {
            sectionLabel(parent, t("flow_palette_section"), "spark");
            LinearLayout themeGrid = column();
            for (int r = 0; r < 2; r++) {
                LinearLayout tr = row();
                for (int c = 0; c < 3; c++) {
                    int idx = r * 3 + c;
                    if (c > 0) tr.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
                    String tid = Palette.THEME_IDS[idx];
                    themeSwatchCard(tr, tid, I18n.themeName(lang, tid), tid.equals(flowTheme));
                }
                themeGrid.addView(tr);
                if (r == 0) space(themeGrid, 8);
            }
            parent.addView(themeGrid);
            space(parent, 18);

            sectionLabel(parent, t("flow_motion_section"), "flow");
            LinearLayout flow = card(parent);
            slider(flow, "speed", BADGE_BLUE, t("slider_speed"), "speed", 55, 1, 100, "");
            description(flow, t("slider_speed_desc"));
            divider(flow);
            slider(flow, "droplet", BADGE_PINK, t("slider_strength"), "strength", 70, 0, 100, "%");
            description(flow, t("slider_strength_desc"));
        } else if (Palette.BG_MODE_MATERIAL_YOU.equals(bgMode)) {
            sectionLabel(parent, t("my_section"), "droplet");
            LinearLayout myCard = card(parent);
            LinearLayout myHead = row();
            myHead.setGravity(Gravity.CENTER_VERTICAL);
            myHead.setPadding(dp(18), dp(18), dp(18), dp(14));
            myHead.addView(colorBadge("droplet", BADGE_CYAN, 36, 10), new LinearLayout.LayoutParams(dp(36), dp(36)));
            LinearLayout myCopy = column();
            LinearLayout.LayoutParams mcLp = new LinearLayout.LayoutParams(0, -2, 1);
            mcLp.leftMargin = dp(12);
            mcLp.rightMargin = dp(8);
            myCopy.addView(label(t("my_title"), 14, text, true));
            space(myCopy, 4);
            int[] sysAccents = Palette.readSystemAccents(this);
            myCopy.addView(label(sysAccents != null ? t("my_desc_ok") : t("my_desc_fallback"), 11, muted, false));
            myHead.addView(myCopy, mcLp);
            if (sysAccents != null) {
                LinearLayout dots = row();
                dots.setGravity(Gravity.CENTER_VERTICAL);
                for (int i = 0; i < 3; i++) {
                    View dot = new View(this);
                    GradientDrawable d = round(sysAccents[i], 10);
                    d.setStroke(dp(1), dark ? 0x33ffffff : 0x22000000);
                    dot.setBackground(d);
                    LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(18), dp(18));
                    if (i > 0) dlp.leftMargin = dp(4);
                    dots.addView(dot, dlp);
                }
                myHead.addView(dots);
            }
            myCard.addView(myHead);
            divider(myCard);
            slider(myCard, "speed", BADGE_BLUE, t("slider_speed"), "speed", 55, 1, 100, "");
            divider(myCard);
            slider(myCard, "droplet", BADGE_PINK, t("slider_strength"), "strength", 70, 0, 100, "%");
        } else {
            sectionLabel(parent, t("wall_section"), "image");
            LinearLayout wallCard = card(parent);
            LinearLayout wallHead = column();
            wallHead.setPadding(dp(18), dp(16), dp(18), dp(14));

            // Light / Dark dual wallpaper slot selector
            LinearLayout slotRail = row();
            slotRail.setGravity(Gravity.CENTER_VERTICAL);
            slotRail.setPadding(dp(4), dp(4), dp(4), dp(4));
            slotRail.setBackground(round(dark ? 0xff2c2c2e : 0xffefeff4, 12));
            wallpaperSlotPill(slotRail, "sun", t("wall_slot_light"), !wallpaperEditDark, false);
            slotRail.addView(new View(this), new LinearLayout.LayoutParams(dp(4), 1));
            wallpaperSlotPill(slotRail, "moon", t("wall_slot_dark"), wallpaperEditDark, true);
            wallHead.addView(slotRail, new LinearLayout.LayoutParams(-1, -2));
            space(wallHead, 12);

            if (hasAnyWall) {
                wallpaperThumb = new WallpaperThumb();
                wallHead.addView(wallpaperThumb, new LinearLayout.LayoutParams(-1, dp(124)));
                space(wallHead, 12);
            }
            LinearLayout wallInfo = row();
            wallInfo.setGravity(Gravity.CENTER_VERTICAL);
            wallInfo.addView(colorBadge(wallpaperEditDark ? "moon" : "sun",
                    wallpaperEditDark ? BADGE_PURPLE : BADGE_PINK, 36, 10),
                    new LinearLayout.LayoutParams(dp(36), dp(36)));
            LinearLayout wallCopy = column();
            LinearLayout.LayoutParams wcLp = new LinearLayout.LayoutParams(0, -2, 1);
            wcLp.leftMargin = dp(12);
            String wallTitle = hasSlotWall ? t("wall_title_on")
                    : (hasOtherWall ? t("wall_title_reusing") : t("wall_title_off"));
            String wallDesc = hasSlotWall ? t("wall_desc_on")
                    : (hasOtherWall ? t("wall_desc_reusing") : t("wall_desc_off"));
            int wallDescColor = hasSlotWall ? okColor : (hasOtherWall ? accent : muted);
            wallCopy.addView(label(wallTitle, 14, text, true));
            space(wallCopy, 3);
            wallCopy.addView(label(wallDesc, 11, wallDescColor, false));
            wallInfo.addView(wallCopy, wcLp);
            wallHead.addView(wallInfo);
            space(wallHead, 14);
            LinearLayout wallActions = row();
            wallActions.addView(iconButton("image", hasSlotWall ? t("wall_btn_replace") : t("wall_btn_pick"),
                    0xffffffff, accent, accentPressed, () -> launchWallpaperPicker(wallpaperEditDark)),
                    new LinearLayout.LayoutParams(0, -2, 1));
            if (hasSlotWall) {
                wallActions.addView(new View(this), new LinearLayout.LayoutParams(dp(10), 1));
                wallActions.addView(iconButton("trash", t("wall_btn_clear"),
                        0xffffffff, dangerColor, 0xffc82333, () -> clearCustomWallpaper(wallpaperEditDark)),
                        new LinearLayout.LayoutParams(0, -2, 1));
            }
            wallHead.addView(wallActions);
            wallCard.addView(wallHead);
            divider(wallCard);
            slider(wallCard, "blur", BADGE_CYAN, t("wall_blur"), Palette.WALLPAPER_BLUR_KEY, Palette.DEFAULT_WALLPAPER_BLUR, 0, 25, " dp");
            description(wallCard, t("wall_blur_desc"));
            divider(wallCard);
            slider(wallCard, "contrast", BADGE_SLATE, t("wall_veil"), Palette.WALLPAPER_VEIL_KEY, Palette.DEFAULT_WALLPAPER_VEIL, 0, 70, "%");
            description(wallCard, t("wall_veil_desc"));
        }
    }

    private void appearanceGlassTab(LinearLayout parent) {
        boolean liquidOn = Build.VERSION.SDK_INT >= 33
                && prefs.getBoolean(SettingsProvider.LIQUID_GLASS_PREF, true);

        if (Build.VERSION.SDK_INT >= 33 && liquidOn) {
            sectionLabel(parent, t("preset_section"), "spark");
            int curT = prefs.getInt(ComposerOptics.TRANSPARENCY_KEY, ComposerOptics.DEFAULT_TRANSPARENCY);
            int curR = prefs.getInt(ComposerOptics.REFRACTION_KEY, ComposerOptics.DEFAULT_REFRACTION);
            int curD = prefs.getInt(ComposerOptics.DISPERSION_KEY, ComposerOptics.DEFAULT_DISPERSION);
            LinearLayout presetGrid = column();
            LinearLayout row1 = row();
            presetChip(row1, "diamond", BADGE_BLUE, t("preset_apple"), t("preset_apple_sub"),
                    curT == 96 && curR == 78 && curD == 68,
                    () -> applyOpticalPreset(96, 78, 68, 76, tf("toast_preset_applied", t("preset_apple"))));
            row1.addView(new View(this), new LinearLayout.LayoutParams(dp(10), 1));
            presetChip(row1, "crystal", BADGE_CYAN, t("preset_crystal"), t("preset_crystal_sub"),
                    curT == 98 && curR == 74 && curD == 0,
                    () -> applyOpticalPreset(98, 74, 0, 68, tf("toast_preset_applied", t("preset_crystal"))));
            presetGrid.addView(row1);
            space(presetGrid, 10);
            LinearLayout row2 = row();
            presetChip(row2, "prism", BADGE_PURPLE, t("preset_prism"), t("preset_prism_sub"),
                    curT == 96 && curR == 96 && curD == 95,
                    () -> applyOpticalPreset(96, 96, 95, 92, tf("toast_preset_applied", t("preset_prism"))));
            row2.addView(new View(this), new LinearLayout.LayoutParams(dp(10), 1));
            presetChip(row2, "mist", BADGE_AMBER, t("preset_mist"), t("preset_mist_sub"),
                    curT == 72 && curR == 58 && curD == 32,
                    () -> applyOpticalPreset(72, 58, 32, 70, tf("toast_preset_applied", t("preset_mist"))));
            presetGrid.addView(row2);
            parent.addView(presetGrid);
            space(parent, 20);

            sectionLabel(parent, t("chat_fx_section"), "bubble");
            LinearLayout chatEffects = card(parent);
            toggle(chatEffects, "bubble", BADGE_PURPLE, t("fx_bubble_title"),
                    t("fx_bubble_desc"),
                    SettingsProvider.BUBBLE_GLASS_KEY, true);
            dividerInset(chatEffects);
            toggle(chatEffects, "code", BADGE_CYAN, t("fx_code_title"),
                    t("fx_code_desc"),
                    SettingsProvider.CODE_BLOCK_GLASS_KEY, true);
            dividerInset(chatEffects);
            toggle(chatEffects, "ai_rim", BADGE_AMBER, t("fx_ai_rim_title"),
                    t("fx_ai_rim_desc"),
                    SettingsProvider.AI_THINKING_RIM_KEY, true);
            dividerInset(chatEffects);
            toggle(chatEffects, "spark", BADGE_BLUE, t("fx_typing_title"),
                    t("fx_typing_desc"),
                    SettingsProvider.TYPING_EFFECTS_KEY, true);
            space(parent, 16);

            sectionLabel(parent, t("optics_section"), "lens");
            LinearLayout optics = card(parent);
            slider(optics, "opacity", BADGE_BLUE, t("optics_opacity"), ComposerOptics.TRANSPARENCY_KEY,
                    ComposerOptics.DEFAULT_TRANSPARENCY, 0, 100, "%");
            description(optics, t("optics_opacity_desc"));
            divider(optics);
            slider(optics, "lens", BADGE_CYAN, t("optics_refraction"), ComposerOptics.REFRACTION_KEY,
                    ComposerOptics.DEFAULT_REFRACTION, 0, 100, "%");
            description(optics, t("optics_refraction_desc"));
            divider(optics);
            slider(optics, "rainbow", BADGE_PURPLE, t("optics_dispersion"), ComposerOptics.DISPERSION_KEY,
                    ComposerOptics.DEFAULT_DISPERSION, 0, 100, "%");
            description(optics, t("optics_dispersion_desc"));
        } else if (Build.VERSION.SDK_INT >= 33) {
            sectionLabel(parent, t("glass_off_section"), "glass");
            LinearLayout notice = card(parent);
            toggle(notice, "glass", BADGE_BLUE, t("glass_off_title"),
                    t("glass_off_desc"),
                    SettingsProvider.LIQUID_GLASS_PREF, true);
        } else {
            sectionLabel(parent, t("legacy_section"), "shade");
            LinearLayout legacy = card(parent);
            toggle(legacy, "shade", BADGE_SLATE, t("legacy_frost"), t("legacy_frost_desc"), "glass_enabled", GlassPolicy.DEFAULT_FROSTED);
            divider(legacy);
            slider(legacy, "blur", BADGE_CYAN, t("legacy_blur"), "glass_blur", GlassPolicy.DEFAULT_BLUR_DP, 0, 60, " dp");
            divider(legacy);
            slider(legacy, "contrast", BADGE_BLUE, t("legacy_tint"), "glass_tint", GlassPolicy.DEFAULT_TINT, 0, 100, "%");
        }
    }

    private void appearanceAdvancedTab(LinearLayout parent) {
        sectionLabel(parent, t("adv_perf_section"), "bolt");
        LinearLayout perf = card(parent);
        toggle(perf, "bolt", BADGE_GREEN, t("adv_power_title"),
                t("adv_power_desc"),
                FlowModule.PERFORMANCE_MODE_KEY, true);
        if (Build.VERSION.SDK_INT >= 33) {
            dividerInset(perf);
            toggle(perf, "glass", BADGE_BLUE, t("adv_liquid_title"),
                    t("adv_liquid_desc"),
                    SettingsProvider.LIQUID_GLASS_PREF, true);
        }
        space(parent, 16);

        sectionLabel(parent, t("adv_lang_section"), "globe");
        LinearLayout langCard = card(parent);
        String currentPref = I18n.normalizePreference(prefs.getString(I18n.PREF_KEY, I18n.LANG_SYSTEM));
        String currentLangLabel = I18n.languageOptionLabel(lang, currentPref);
        actionLinkRow(langCard, "globe", BADGE_CYAN, t("adv_lang_title"),
                currentLangLabel + " · " + t("adv_lang_desc"), this::showLanguagePickerDialog);
        space(parent, 16);

        sectionLabel(parent, t("adv_backup_section"), "export_clip");
        LinearLayout backupCard = card(parent);
        LinearLayout backupBody = column();
        backupBody.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout backupRow = row();
        backupRow.addView(iconButton("export_clip", t("btn_export"),
                0xffffffff, accent, accentPressed, this::exportConfigToClipboard),
                new LinearLayout.LayoutParams(0, -2, 1));
        backupRow.addView(new View(this), new LinearLayout.LayoutParams(dp(10), 1));
        backupRow.addView(iconButton("import_clip", t("btn_import"),
                text, subtle, surfacePressed, this::importConfigFromClipboard),
                new LinearLayout.LayoutParams(0, -2, 1));
        backupBody.addView(backupRow);
        space(backupBody, 10);
        backupBody.addView(iconButton("refresh", t("btn_reset"),
                dangerColor, subtle, surfacePressed, this::confirmResetDefaults),
                new LinearLayout.LayoutParams(-1, -2));
        space(backupBody, 10);
        backupBody.addView(label(t("backup_hint"), 11, muted, false));
        backupCard.addView(backupBody);
    }

    private void showLanguagePickerDialog() {
        String currentPref = I18n.normalizePreference(prefs.getString(I18n.PREF_KEY, I18n.LANG_SYSTEM));
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(true);

        FrameLayout wrapper = new FrameLayout(this);
        wrapper.setPadding(dp(12), dp(12), dp(12), dp(16));

        LinearLayout sheet = column();
        sheet.setPadding(dp(22), dp(22), dp(22), dp(20));
        sheet.setBackground(round(dark ? 0xff222225 : 0xffffffff, 28));

        TextView titleView = label(t("lang_dialog_title"), 19, text, true);
        titleView.setGravity(Gravity.CENTER);
        sheet.addView(titleView, new LinearLayout.LayoutParams(-1, -2));
        space(sheet, 16);

        LinearLayout listBox = column();
        listBox.setBackground(round(dark ? 0xff2c2c2e : 0xfff5f6fa, 18));
        for (int i = 0; i < I18n.LANGUAGE_OPTIONS.length; i++) {
            final String code = I18n.LANGUAGE_OPTIONS[i];
            boolean selected = code.equals(currentPref);
            if (i > 0) dividerInset(listBox);
            LinearLayout optRow = row();
            optRow.setGravity(Gravity.CENTER_VERTICAL);
            optRow.setPadding(dp(16), dp(15), dp(16), dp(15));
            optRow.setBackground(buttonBackground(0x00000000, surfacePressed, 14));
            TextView optLabel = label(I18n.languageOptionLabel(lang, code), 15, selected ? accent : text, selected);
            optRow.addView(optLabel, new LinearLayout.LayoutParams(0, -2, 1));
            if (selected) {
                TextView check = label("✓", 16, accent, true);
                optRow.addView(check);
            }
            optRow.setOnClickListener(v -> {
                vibrateTactile(v, true);
                dialog.dismiss();
                if (!code.equals(currentPref)) {
                    prefs.edit().putString(I18n.PREF_KEY, code).apply();
                    recreate();
                }
            });
            listBox.addView(optRow, new LinearLayout.LayoutParams(-1, -2));
        }
        sheet.addView(listBox, new LinearLayout.LayoutParams(-1, -2));
        space(sheet, 16);

        TextView cancelBtn = label(t("btn_cancel"), 15, text, true);
        cancelBtn.setGravity(Gravity.CENTER);
        cancelBtn.setPadding(dp(16), dp(14), dp(16), dp(14));
        cancelBtn.setBackground(buttonBackground(dark ? 0xff323236 : 0xffefeff4, surfacePressed, 16));
        cancelBtn.setOnClickListener(v -> {
            vibrateTactile(v, false);
            dialog.dismiss();
        });
        sheet.addView(cancelBtn, new LinearLayout.LayoutParams(-1, -2));

        int maxW = Math.min(getResources().getDisplayMetrics().widthPixels - dp(24), dp(520));
        wrapper.addView(sheet, new FrameLayout.LayoutParams(maxW, -2, Gravity.CENTER_HORIZONTAL));
        dialog.setContentView(wrapper);

        android.view.Window win = dialog.getWindow();
        if (win != null) {
            win.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0x00000000));
            win.setDimAmount(dark ? 0.56f : 0.36f);
            android.view.WindowManager.LayoutParams lp = win.getAttributes();
            lp.width = android.view.WindowManager.LayoutParams.MATCH_PARENT;
            lp.height = android.view.WindowManager.LayoutParams.WRAP_CONTENT;
            lp.gravity = Gravity.BOTTOM;
            win.setAttributes(lp);
        }
        if (animationsAllowed()) {
            sheet.setTranslationY(dp(44));
            sheet.setAlpha(0f);
            sheet.animate().translationY(0f).alpha(1f).setDuration(220)
                    .setInterpolator(new DecelerateInterpolator(1.6f)).start();
        }
        dialog.show();
    }

    private void confirmResetDefaults() {
        LinearLayout body = column();
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView msg = label(t("reset_dialog_msg"), 14, muted, false);
        msg.setGravity(Gravity.CENTER);
        msg.setPadding(dp(4), dp(2), dp(4), dp(4));
        body.addView(msg, new LinearLayout.LayoutParams(-1, -2));

        showMiuixDialog(t("btn_reset"), body, t("btn_cancel"), t("btn_confirm_reset"), true, this::resetAllDefaults);
    }

    private void wallpaperSlotPill(LinearLayout rail, String icon, String title, boolean selected, final boolean darkSlot) {
        LinearLayout pill = row();
        pill.setGravity(Gravity.CENTER);
        pill.setPadding(dp(10), dp(8), dp(10), dp(8));
        if (selected) {
            pill.setBackground(round(dark ? 0xff3a3a40 : 0xffffffff, 9));
            if (Build.VERSION.SDK_INT >= 21) pill.setElevation(dark ? 0f : dp(1));
        }
        pill.addView(new Icon(icon, selected ? accent : muted, 1.9f), new LinearLayout.LayoutParams(dp(15), dp(15)));
        TextView tv = label(title, 12, selected ? text : muted, selected);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = dp(6);
        pill.addView(tv, lp);
        pill.setFocusable(true);
        pill.setOnClickListener(v -> {
            if (wallpaperEditDark == darkSlot) return;
            vibrateTactile(v, false);
            wallpaperEditDark = darkSlot;
            reloadAppearancePage();
        });
        rail.addView(pill, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private void resetAllDefaults() {
        WallpaperStore.clearAllWallpapers(this);
        previewWallpaperLight = null;
        previewWallpaperDark = null;
        previewWallpaperLightVersion = -1L;
        previewWallpaperLightBlur = -1;
        previewWallpaperDarkVersion = -1L;
        previewWallpaperDarkBlur = -1;
        prefs.edit()
                .putBoolean("enabled", true)
                .putInt("speed", 55)
                .putInt("strength", 70)
                .putBoolean("ime_compat", false)
                .putBoolean("glass_enabled", GlassPolicy.DEFAULT_FROSTED)
                .putBoolean("footer_frosted", true)
                .putBoolean(SettingsProvider.LIQUID_GLASS_PREF, true)
                .putInt("glass_blur", GlassPolicy.DEFAULT_BLUR_DP)
                .putInt("glass_tint", GlassPolicy.DEFAULT_TINT)
                .putInt(ComposerOptics.TRANSPARENCY_KEY, ComposerOptics.DEFAULT_TRANSPARENCY)
                .putInt(ComposerOptics.REFRACTION_KEY, ComposerOptics.DEFAULT_REFRACTION)
                .putInt(ComposerOptics.DISPERSION_KEY, ComposerOptics.DEFAULT_DISPERSION)
                .putInt(ComposerOptics.HIGHLIGHT_KEY, ComposerOptics.DEFAULT_HIGHLIGHT)
                .putBoolean(FlowModule.PERFORMANCE_MODE_KEY, true)
                .putBoolean(FlowModule.HIGH_REFRESH_KEY, false)
                .putBoolean(GravityTilt.PREF_KEY, false)
                .putString(Palette.BG_MODE_KEY, Palette.BG_MODE_FLOW)
                .putString(Palette.FLOW_THEME_KEY, Palette.THEME_AURORA)
                .putInt(Palette.WALLPAPER_BLUR_KEY, Palette.DEFAULT_WALLPAPER_BLUR)
                .putInt(Palette.WALLPAPER_VEIL_KEY, Palette.DEFAULT_WALLPAPER_VEIL)
                .putLong(Palette.WALLPAPER_VERSION_KEY, 0L)
                .putLong(Palette.WALLPAPER_DARK_VERSION_KEY, 0L)
                .putBoolean(SettingsProvider.BUBBLE_GLASS_KEY, true)
                .putBoolean(SettingsProvider.CODE_BLOCK_GLASS_KEY, true)
                .putBoolean(SettingsProvider.AI_THINKING_RIM_KEY, true)
                .putBoolean(SettingsProvider.TYPING_EFFECTS_KEY, true)
                .apply();
        readComposerOptics();
        syncPreviewBackgroundStyle();
        syncPreviewSensor();
        getContentResolver().notifyChange(SettingsProvider.URI, null);
        reloadAppearancePage();
        Toast.makeText(this, t("toast_reset_done"), Toast.LENGTH_SHORT).show();
    }

    private void modePill(LinearLayout row, String icon, int badgeColor, String title, boolean selected, Runnable onClick) {
        LinearLayout btn = column();
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(8), dp(12), dp(8), dp(12));
        GradientDrawable bg = round(selected ? accentSoft : surface, 16);
        if (selected) bg.setStroke(dp(1) + 1, accent);
        btn.setBackground(bg);
        btn.addView(colorBadge(icon, selected ? badgeColor : (dark ? 0xff3a3a3f : 0xffa0a6b3), 34, 9),
                new LinearLayout.LayoutParams(dp(34), dp(34)));
        space(btn, 7);
        TextView tv = label(title, 12, selected ? accent : text, true);
        tv.setGravity(Gravity.CENTER);
        btn.addView(tv);
        btn.setOnClickListener(v -> onClick.run());
        btn.setFocusable(true);
        row.addView(btn, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private LinearLayout iconButton(String icon, String title, int fg, int normalBg, int pressedBg, Runnable onClick) {
        LinearLayout btn = row();
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(14), dp(13), dp(14), dp(13));
        btn.setBackground(buttonBackground(normalBg, pressedBg, 14));
        btn.addView(new Icon(icon, fg, 1.9f), new LinearLayout.LayoutParams(dp(17), dp(17)));
        TextView tv = label(title, 14, fg, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = dp(7);
        btn.addView(tv, lp);
        btn.setOnClickListener(v -> onClick.run());
        btn.setFocusable(true);
        return btn;
    }

    /** Vibrant solid-color squircle badge with crisp white foreground glyph (Miuix / HyperOS Settings style). */
    private Icon colorBadge(String kind, int bgColor, int sizeDp, int radiusDp) {
        Icon glyph = new Icon(kind, 0xffffffff, 2.05f);
        int pad = Math.max(6, Math.round(sizeDp * 0.22f));
        glyph.setPadding(dp(pad), dp(pad), dp(pad), dp(pad));
        glyph.setBackground(round(bgColor, radiusDp));
        return glyph;
    }

    private void themeSwatchCard(LinearLayout row, String themeId, String title, boolean selected) {
        LinearLayout card = column();
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(10), dp(12), dp(10), dp(12));
        GradientDrawable bg = round(selected ? accentSoft : surface, 16);
        if (selected) bg.setStroke(dp(1) + 1, accent);
        card.setBackground(bg);

        View orb = new View(this);
        GradientDrawable orbBg = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR, Palette.themeSwatch(themeId, dark));
        orbBg.setCornerRadius(dp(17));
        orbBg.setStroke(dp(1), dark ? 0x38ffffff : 0x1c000000);
        orb.setBackground(orbBg);
        card.addView(orb, new LinearLayout.LayoutParams(dp(34), dp(34)));
        space(card, 7);
        TextView name = label(title, 12, selected ? accent : text, true);
        name.setGravity(Gravity.CENTER);
        card.addView(name);
        card.setOnClickListener(v -> selectFlowTheme(themeId));
        card.setFocusable(true);
        row.addView(card, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private void selectBgMode(String mode) {
        String normalized = Palette.normalizeBgMode(mode);
        prefs.edit().putString(Palette.BG_MODE_KEY, normalized).apply();
        syncPreviewBackgroundStyle();
        getContentResolver().notifyChange(SettingsProvider.URI, null);
        reloadAppearancePage();
    }

    private void selectFlowTheme(String themeId) {
        String normalized = Palette.normalizeTheme(themeId);
        prefs.edit()
                .putString(Palette.BG_MODE_KEY, Palette.BG_MODE_FLOW)
                .putString(Palette.FLOW_THEME_KEY, normalized)
                .apply();
        syncPreviewBackgroundStyle();
        getContentResolver().notifyChange(SettingsProvider.URI, null);
        reloadAppearancePage();
    }

    private void launchWallpaperPicker(boolean darkSlot) {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            startActivityForResult(intent, darkSlot ? REQUEST_PICK_WALLPAPER_DARK : REQUEST_PICK_WALLPAPER_LIGHT);
        } catch (ActivityNotFoundException | SecurityException error) {
            Toast.makeText(this, t("toast_no_gallery"), Toast.LENGTH_SHORT).show();
        }
    }

    private void clearCustomWallpaper(boolean darkSlot) {
        WallpaperStore.clearWallpaper(this, darkSlot);
        if (darkSlot) {
            previewWallpaperDark = null;
            previewWallpaperDarkVersion = -1L;
            previewWallpaperDarkBlur = -1;
            prefs.edit().putLong(Palette.WALLPAPER_DARK_VERSION_KEY, 0L).apply();
        } else {
            previewWallpaperLight = null;
            previewWallpaperLightVersion = -1L;
            previewWallpaperLightBlur = -1;
            prefs.edit().putLong(Palette.WALLPAPER_VERSION_KEY, 0L).apply();
        }
        syncPreviewBackgroundStyle();
        getContentResolver().notifyChange(SettingsProvider.URI, null);
        reloadAppearancePage();
        Toast.makeText(this, t("toast_wall_cleared"), Toast.LENGTH_SHORT).show();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if ((requestCode != REQUEST_PICK_WALLPAPER_LIGHT && requestCode != REQUEST_PICK_WALLPAPER_DARK)
                || resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        final boolean darkSlot = requestCode == REQUEST_PICK_WALLPAPER_DARK;
        final Uri uri = data.getData();
        Toast.makeText(this, t("toast_wall_processing"), Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            boolean saved = WallpaperStore.saveFromUri(getApplicationContext(), uri, darkSlot);
            runOnUiThread(() -> {
                if (!saved) {
                    Toast.makeText(this, t("toast_wall_failed"), Toast.LENGTH_LONG).show();
                    return;
                }
                long nextVer = System.currentTimeMillis();
                prefs.edit()
                        .putString(Palette.BG_MODE_KEY, Palette.BG_MODE_WALLPAPER)
                        .putLong(darkSlot ? Palette.WALLPAPER_DARK_VERSION_KEY : Palette.WALLPAPER_VERSION_KEY, nextVer)
                        .apply();
                if (darkSlot) previewWallpaperDarkVersion = -1L;
                else previewWallpaperLightVersion = -1L;
                syncPreviewBackgroundStyle();
                getContentResolver().notifyChange(SettingsProvider.URI, null);
                reloadAppearancePage();
                Toast.makeText(this, t("toast_wall_applied"), Toast.LENGTH_SHORT).show();
            });
        }, "wallpaper-import").start();
    }

    private void syncPreviewBackgroundStyle() {
        String bgMode = Palette.normalizeBgMode(prefs.getString(Palette.BG_MODE_KEY, Palette.BG_MODE_FLOW));
        String flowTheme = Palette.normalizeTheme(prefs.getString(Palette.FLOW_THEME_KEY, Palette.THEME_AURORA));
        int wallBlur = Palette.clamp(prefs.getInt(Palette.WALLPAPER_BLUR_KEY, Palette.DEFAULT_WALLPAPER_BLUR), 0, 25);
        int wallVeil = Palette.clamp(prefs.getInt(Palette.WALLPAPER_VEIL_KEY, Palette.DEFAULT_WALLPAPER_VEIL), 0, 70);
        long lightVer = WallpaperStore.hasWallpaper(this, false) ? prefs.getLong(Palette.WALLPAPER_VERSION_KEY, 0L) : 0L;
        long darkVer = WallpaperStore.hasWallpaper(this, true) ? prefs.getLong(Palette.WALLPAPER_DARK_VERSION_KEY, 0L) : 0L;
        int[] accents = Palette.BG_MODE_MATERIAL_YOU.equals(bgMode) ? Palette.readSystemAccents(this) : null;
        if (!Palette.BG_MODE_WALLPAPER.equals(bgMode) || (lightVer <= 0L && darkVer <= 0L)) {
            previewWallpaperLight = null;
            previewWallpaperDark = null;
            previewWallpaperLightVersion = -1L;
            previewWallpaperLightBlur = -1;
            previewWallpaperDarkVersion = -1L;
            previewWallpaperDarkBlur = -1;
            FlowRenderer.configureGlobalStyle(bgMode, flowTheme, accents, null, null, wallVeil);
            if (preview != null) preview.invalidate();
            if (wallpaperThumb != null) wallpaperThumb.invalidate();
            return;
        }
        if (lightVer <= 0L) {
            previewWallpaperLight = null;
            previewWallpaperLightVersion = -1L;
            previewWallpaperLightBlur = -1;
        }
        if (darkVer <= 0L) {
            previewWallpaperDark = null;
            previewWallpaperDarkVersion = -1L;
            previewWallpaperDarkBlur = -1;
        }
        FlowRenderer.configureGlobalStyle(bgMode, flowTheme, null, previewWallpaperLight, previewWallpaperDark, wallVeil);
        if (preview != null) preview.invalidate();
        if (wallpaperThumb != null) wallpaperThumb.invalidate();
        if (lightVer > 0L) loadPreviewWallpaperSlot(false, lightVer, wallBlur);
        if (darkVer > 0L) loadPreviewWallpaperSlot(true, darkVer, wallBlur);
    }

    private void loadPreviewWallpaperSlot(final boolean darkSlot, final long targetVer, final int targetBlur) {
        android.graphics.Bitmap cur = darkSlot ? previewWallpaperDark : previewWallpaperLight;
        long curVer = darkSlot ? previewWallpaperDarkVersion : previewWallpaperLightVersion;
        int curBlur = darkSlot ? previewWallpaperDarkBlur : previewWallpaperLightBlur;
        if (cur != null && curVer == targetVer && curBlur == targetBlur) return;
        AtomicBoolean flag = darkSlot ? previewWallpaperDarkLoading : previewWallpaperLightLoading;
        if (!flag.compareAndSet(false, true)) return;
        new Thread(() -> {
            android.graphics.Bitmap loaded = null;
            try {
                loaded = WallpaperStore.loadLocalPrepared(getApplicationContext(), targetBlur, darkSlot);
            } finally {
                flag.set(false);
            }
            final android.graphics.Bitmap prepared = loaded;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (darkSlot) {
                    previewWallpaperDark = prepared;
                    previewWallpaperDarkVersion = targetVer;
                    previewWallpaperDarkBlur = targetBlur;
                } else {
                    previewWallpaperLight = prepared;
                    previewWallpaperLightVersion = targetVer;
                    previewWallpaperLightBlur = targetBlur;
                }
                syncPreviewBackgroundStyle();
            });
        }, darkSlot ? "preview-wallpaper-dark-load" : "preview-wallpaper-light-load").start();
    }

    private void presetChip(LinearLayout row, String icon, int badgeColor, String title, String subtitle,
                            boolean active, Runnable onClick) {
        LinearLayout chip = column();
        chip.setPadding(dp(14), dp(13), dp(14), dp(13));
        if (active) {
            GradientDrawable bg = round(accentSoft, 16);
            bg.setStroke(dp(1) + 1, accent);
            chip.setBackground(bg);
        } else {
            chip.setBackground(buttonBackground(surface, surfacePressed, 16));
        }
        LinearLayout head = row();
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(colorBadge(icon, badgeColor, 32, 9), new LinearLayout.LayoutParams(dp(32), dp(32)));
        TextView titleView = label(title, 14, active ? accent : text, true);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1);
        tlp.leftMargin = dp(10);
        head.addView(titleView, tlp);
        chip.addView(head);
        space(chip, 7);
        chip.addView(label(subtitle, 11, muted, false));
        chip.setOnClickListener(v -> onClick.run());
        chip.setFocusable(true);
        row.addView(chip, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private void applyOpticalPreset(int transparency, int refraction, int dispersion, int highlight, String message) {
        prefs.edit()
                .putBoolean(SettingsProvider.LIQUID_GLASS_PREF, true)
                .putInt(ComposerOptics.TRANSPARENCY_KEY, transparency)
                .putInt(ComposerOptics.REFRACTION_KEY, refraction)
                .putInt(ComposerOptics.DISPERSION_KEY, dispersion)
                .putInt(ComposerOptics.HIGHLIGHT_KEY, highlight)
                .apply();
        readComposerOptics();
        getContentResolver().notifyChange(SettingsProvider.URI, null);
        reloadAppearancePage();
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private boolean frostedControls(boolean backgroundOn, boolean liquid) {
        return backgroundOn && GlassPolicy.useFrostedControls(Build.VERSION.SDK_INT, liquid,
                prefs.getBoolean("glass_enabled", GlassPolicy.DEFAULT_FROSTED));
    }

    private void copyDiagnosticsToClipboard() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null) {
            Toast.makeText(this, t("toast_clip_unavailable"), Toast.LENGTH_SHORT).show();
            return;
        }
        long installedCode = -1L;
        String installedName = null;
        try {
            PackageInfo info = getPackageManager().getPackageInfo(ChatGptRestart.PACKAGE, 0);
            installedName = info.versionName;
            installedCode = info.getLongVersionCode();
        } catch (PackageManager.NameNotFoundException ignored) {
        }
        SharedPreferences diag = getSharedPreferences(SettingsProvider.DIAG_PREFS, 0);
        int hookBuild = diag.getInt("hook_build", -1);
        int matchedBuild = diag.getInt("matched_build", -1);
        String compatMode = diag.getString("compat_mode", "");
        long hookTime = diag.getLong("hook_time", 0L);
        boolean activeHandshake = hookTime > 0L && installedCode > 0L && hookBuild == installedCode;
        boolean backgroundOn = prefs.getBoolean("enabled", true);
        boolean liquid = Build.VERSION.SDK_INT >= 33 && prefs.getBoolean(SettingsProvider.LIQUID_GLASS_PREF, true);
        String report = DiagnosticsReport.format(
                appVersion(),
                Build.MANUFACTURER,
                Build.MODEL,
                Build.VERSION.RELEASE,
                Build.VERSION.SDK_INT,
                installedName,
                installedCode,
                installedCode > 0L && ComposeSymbols.isSupportedBuild(installedCode),
                activeHandshake,
                compatMode,
                matchedBuild,
                prefs.getString(Palette.BG_MODE_KEY, Palette.BG_MODE_FLOW),
                prefs.getString(Palette.FLOW_THEME_KEY, Palette.THEME_AURORA),
                WallpaperStore.hasWallpaper(this, false),
                WallpaperStore.hasWallpaper(this, true),
                prefs.getInt(Palette.WALLPAPER_BLUR_KEY, Palette.DEFAULT_WALLPAPER_BLUR),
                prefs.getInt(Palette.WALLPAPER_VEIL_KEY, Palette.DEFAULT_WALLPAPER_VEIL),
                backgroundOn,
                liquid,
                frostedControls(backgroundOn, liquid),
                prefs.getBoolean(FlowModule.PERFORMANCE_MODE_KEY, true),
                prefs.getBoolean(SettingsProvider.BUBBLE_GLASS_KEY, true),
                prefs.getBoolean(SettingsProvider.CODE_BLOCK_GLASS_KEY, true),
                prefs.getBoolean(SettingsProvider.AI_THINKING_RIM_KEY, true),
                prefs.getBoolean(SettingsProvider.TYPING_EFFECTS_KEY, true),
                prefs.getInt(ComposerOptics.TRANSPARENCY_KEY, ComposerOptics.DEFAULT_TRANSPARENCY),
                prefs.getInt(ComposerOptics.REFRACTION_KEY, ComposerOptics.DEFAULT_REFRACTION),
                prefs.getInt(ComposerOptics.DISPERSION_KEY, ComposerOptics.DEFAULT_DISPERSION),
                prefs.getInt(ComposerOptics.HIGHLIGHT_KEY, ComposerOptics.DEFAULT_HIGHLIGHT),
                prefs.getInt("speed", 55),
                prefs.getInt("strength", 70));
        cm.setPrimaryClip(ClipData.newPlainText("ChatGPT-Flow-Diagnostics", report));
        Toast.makeText(this, t("toast_diag_copied"), Toast.LENGTH_SHORT).show();
    }

    private void exportConfigToClipboard() {
        String json = ConfigBackup.exportPreferences(prefs);
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null) {
            Toast.makeText(this, t("toast_clip_unavailable"), Toast.LENGTH_SHORT).show();
            return;
        }
        cm.setPrimaryClip(ClipData.newPlainText("ChatGPT-Flow-LiquidGlass", json));
        Toast.makeText(this, t("toast_clip_exported"), Toast.LENGTH_SHORT).show();
    }

    private void importConfigFromClipboard() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip() || cm.getPrimaryClip() == null
                || cm.getPrimaryClip().getItemCount() == 0) {
            Toast.makeText(this, t("toast_clip_empty"), Toast.LENGTH_SHORT).show();
            return;
        }
        CharSequence raw = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
        if (raw == null || !ConfigBackup.importPreferences(prefs, raw.toString())) {
            Toast.makeText(this, t("toast_clip_invalid"), Toast.LENGTH_LONG).show();
            return;
        }
        readComposerOptics();
        syncPreviewBackgroundStyle();
        syncPreviewSensor();
        getContentResolver().notifyChange(SettingsProvider.URI, null);
        reloadAppearancePage();
        Toast.makeText(this, t("toast_clip_imported"), Toast.LENGTH_SHORT).show();
    }

    private void reloadAppearancePage() {
        if (scroll != null) offsets[1] = scroll.getScrollY();
        page = -1;
        showPage(1);
    }

    private void about(LinearLayout parent) {
        // Centered Miuix About Hero (inspired by HyperOS / Miuix native About pages)
        LinearLayout hero = column();
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(dp(16), dp(8), dp(16), dp(6));
        TextView topTitle = label(t("nav_about"), 16, text, true);
        topTitle.setGravity(Gravity.CENTER);
        hero.addView(topTitle);
        space(hero, 22);

        HeroAppIcon heroIcon = new HeroAppIcon(20);
        heroIcon.setClickable(true);
        heroIcon.setFocusable(true);
        heroIcon.setOnClickListener(v -> onAboutIconTapped(heroIcon));
        hero.addView(heroIcon, new LinearLayout.LayoutParams(dp(74), dp(74)));
        space(hero, 14);

        TextView appTitle = label(t("app_title"), 22, text, true);
        appTitle.setGravity(Gravity.CENTER);
        hero.addView(appTitle);
        space(hero, 6);

        TextView verLine = label(tf("about_ver_line", appVersion()), 13, muted, false);
        verLine.setGravity(Gravity.CENTER);
        hero.addView(verLine);
        space(hero, 4);

        TextView slogan = label(t("slogan"), 13, muted, false);
        slogan.setGravity(Gravity.CENTER);
        hero.addView(slogan);
        parent.addView(hero, new LinearLayout.LayoutParams(-1, -2));

        section(parent, t("about_section_module"), null);
        LinearLayout aboutCard = card(parent);
        TextView intro = label(t("about_intro"), 13, text, false);
        intro.setPadding(dp(16), dp(16), dp(16), dp(15));
        aboutCard.addView(intro);
        divider(aboutCard);
        brandLinkRow(aboutCard, "github", dark ? 0xfff2f2f7 : 0xff181717, "GitHub",
                "dx101625/ChatGPT-Flow-LiquidGlass",
                "https://github.com/dx101625/ChatGPT-Flow-LiquidGlass");

        section(parent, t("about_section_help"), null);
        LinearLayout helpCard = card(parent);
        actionLinkRow(helpCard, "book", BADGE_BLUE, t("about_usage_title"), t("about_usage_sub"), this::showUsageHelpDialog);
        dividerInset(helpCard);
        linkRow(helpCard, "bug", BADGE_AMBER, t("about_feedback_title"), t("about_feedback_sub"),
                "https://github.com/dx101625/ChatGPT-Flow-LiquidGlass/issues");

        section(parent, t("about_section_ver"), null);
        LinearLayout versions = card(parent);
        info(versions, "chatgpt", BADGE_OPENAI, t("about_info_chatgpt"), "1.2026.307 – 1.2026.363");
        dividerInset(versions);
        info(versions, "cpu", BADGE_SLATE, t("about_info_builds"), t("about_info_builds_val"));
        dividerInset(versions);
        info(versions, "lsposed", BADGE_BLUE, t("about_info_api"), "LSPosed API 102");
        space(parent, 20);
        TextView footer = label("ChatGPT Flow · Liquid Glass", 11, muted, false);
        footer.setGravity(Gravity.CENTER);
        parent.addView(footer);
    }

    private String appVersion() {
        if (cachedAppVersion != null) return cachedAppVersion;
        try {
            PackageInfo info = getPackageManager().getPackageInfo(getPackageName(), 0);
            if (info != null && info.versionName != null && !info.versionName.trim().isEmpty()) {
                cachedAppVersion = info.versionName.trim();
                return cachedAppVersion;
            }
        } catch (Throwable ignored) {
        }
        cachedAppVersion = VERSION_FALLBACK;
        return cachedAppVersion;
    }

    private void onAboutIconTapped(View iconView) {
        long now = SystemClock.uptimeMillis();
        if (now - aboutEggLastTapMs > EASTER_EGG_TIMEOUT_MS) {
            aboutEggTaps = 0;
        }
        aboutEggLastTapMs = now;
        aboutEggTaps++;
        if (animationsAllowed()) {
            iconView.animate().cancel();
            iconView.setScaleX(0.90f);
            iconView.setScaleY(0.90f);
            iconView.animate().scaleX(1f).scaleY(1f).setDuration(240)
                    .setInterpolator(new OvershootInterpolator(2.4f)).start();
        }
        if (aboutEggTaps >= EASTER_EGG_TAPS) {
            aboutEggTaps = 0;
            vibrateTactile(iconView, true);
            if (aboutEggToast != null) {
                aboutEggToast.cancel();
                aboutEggToast = null;
            }
            showNewYearEasterEggDialog();
            return;
        }
        vibrateTactile(iconView, false);
        int remaining = EASTER_EGG_TAPS - aboutEggTaps;
        if (remaining <= 2) {
            if (aboutEggToast != null) aboutEggToast.cancel();
            aboutEggToast = Toast.makeText(this, tf("egg_tap_more", remaining), Toast.LENGTH_SHORT);
            aboutEggToast.show();
        }
    }

    private void showNewYearEasterEggDialog() {
        LinearLayout body = column();
        body.setGravity(Gravity.CENTER_HORIZONTAL);

        NewYearFireworksView canvasView = new NewYearFireworksView(currentYear);
        body.addView(canvasView, new LinearLayout.LayoutParams(-1, dp(208)));
        space(body, 16);

        TextView wish = label(t("egg_wish_body"), 14, text, false);
        wish.setGravity(Gravity.CENTER);
        wish.setLineSpacing(dp(4), 1f);
        body.addView(wish, new LinearLayout.LayoutParams(-1, -2));
        space(body, 8);

        TextView hint = label(t("egg_tap_sky"), 11, muted, false);
        hint.setGravity(Gravity.CENTER);
        body.addView(hint, new LinearLayout.LayoutParams(-1, -2));

        showMiuixDialog(tf("egg_title", currentYear), body, null, t("egg_btn_close"), false, null);
    }

    private void showUsageHelpDialog() {
        LinearLayout body = column();
        LinearLayout stepsBox = column();
        stepsBox.setBackground(round(dark ? 0xff2c2c2e : 0xfff5f6fa, 18));
        dialogStep(stepsBox, "01", BADGE_BLUE, t("help_step1_title"), t("help_step1_desc"));
        dividerInset(stepsBox);
        dialogStep(stepsBox, "02", BADGE_PURPLE, t("help_step2_title"), t("help_step2_desc"));
        dividerInset(stepsBox);
        dialogStep(stepsBox, "03", BADGE_GREEN, t("help_step3_title"), t("help_step3_desc"));
        body.addView(stepsBox, new LinearLayout.LayoutParams(-1, -2));

        showMiuixDialog(t("about_usage_title"), body, null, t("btn_got_it"), false, null);
    }

    private void dialogStep(LinearLayout parent, String number, int badgeColor, String title, String subtitle) {
        LinearLayout row = row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(13), dp(14), dp(13));
        TextView n = label(number, 12, 0xffffffff, true);
        n.setGravity(Gravity.CENTER);
        n.setBackground(round(badgeColor, 9));
        row.addView(n, new LinearLayout.LayoutParams(dp(32), dp(32)));
        LinearLayout copy = column();
        copy.addView(label(title, 14, text, true));
        space(copy, 3);
        copy.addView(label(subtitle, 12, muted, false));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.leftMargin = dp(12);
        row.addView(copy, lp);
        parent.addView(row);
    }

    /** Authentic Miuix / HyperOS floating bottom-anchored 28dp SuperDialog. */
    private void showMiuixDialog(String title, View body, String cancelText, String confirmText,
                                 boolean destructive, Runnable onConfirm) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(true);

        FrameLayout wrapper = new FrameLayout(this);
        wrapper.setPadding(dp(12), dp(12), dp(12), dp(16));

        LinearLayout sheet = column();
        sheet.setPadding(dp(22), dp(22), dp(22), dp(20));
        sheet.setBackground(round(dark ? 0xff222225 : 0xffffffff, 28));

        TextView titleView = label(title, 19, text, true);
        titleView.setGravity(Gravity.CENTER);
        sheet.addView(titleView, new LinearLayout.LayoutParams(-1, -2));
        space(sheet, 16);

        sheet.addView(body, new LinearLayout.LayoutParams(-1, -2));
        space(sheet, 20);

        LinearLayout actions = row();
        if (cancelText != null) {
            TextView cancelBtn = label(cancelText, 15, text, true);
            cancelBtn.setGravity(Gravity.CENTER);
            cancelBtn.setPadding(dp(16), dp(14), dp(16), dp(14));
            cancelBtn.setBackground(buttonBackground(dark ? 0xff323236 : 0xffefeff4, surfacePressed, 16));
            cancelBtn.setOnClickListener(v -> {
                vibrateTactile(v, false);
                dialog.dismiss();
            });
            actions.addView(cancelBtn, new LinearLayout.LayoutParams(0, -2, 1));
            actions.addView(new View(this), new LinearLayout.LayoutParams(dp(10), 1));
        }
        int confirmBg = destructive ? dangerColor : accent;
        int confirmPressed = destructive ? 0xffc82333 : accentPressed;
        TextView confirmBtn = label(confirmText, 15, 0xffffffff, true);
        confirmBtn.setGravity(Gravity.CENTER);
        confirmBtn.setPadding(dp(16), dp(14), dp(16), dp(14));
        confirmBtn.setBackground(buttonBackground(confirmBg, confirmPressed, 16));
        confirmBtn.setOnClickListener(v -> {
            vibrateTactile(v, true);
            dialog.dismiss();
            if (onConfirm != null) onConfirm.run();
        });
        actions.addView(confirmBtn, new LinearLayout.LayoutParams(0, -2, 1));
        sheet.addView(actions, new LinearLayout.LayoutParams(-1, -2));

        int maxW = Math.min(getResources().getDisplayMetrics().widthPixels - dp(24), dp(520));
        wrapper.addView(sheet, new FrameLayout.LayoutParams(maxW, -2, Gravity.CENTER_HORIZONTAL));
        dialog.setContentView(wrapper);

        android.view.Window win = dialog.getWindow();
        if (win != null) {
            win.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0x00000000));
            win.setDimAmount(dark ? 0.56f : 0.36f);
            android.view.WindowManager.LayoutParams lp = win.getAttributes();
            lp.width = android.view.WindowManager.LayoutParams.MATCH_PARENT;
            lp.height = android.view.WindowManager.LayoutParams.WRAP_CONTENT;
            lp.gravity = Gravity.BOTTOM;
            win.setAttributes(lp);
        }
        if (animationsAllowed()) {
            sheet.setTranslationY(dp(44));
            sheet.setAlpha(0f);
            sheet.animate().translationY(0f).alpha(1f).setDuration(220)
                    .setInterpolator(new DecelerateInterpolator(1.6f)).start();
        }
        dialog.show();
    }

    private void actionLinkRow(LinearLayout parent, String icon, int badgeColor, String title, String subtitle, Runnable onClick) {
        LinearLayout row = row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(14), dp(16), dp(14));
        row.setBackground(buttonBackground(0x00000000, surfacePressed, 16));
        row.addView(colorBadge(icon, badgeColor, 34, 9), new LinearLayout.LayoutParams(dp(34), dp(34)));
        LinearLayout copy = column();
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1);
        clp.leftMargin = dp(12);
        copy.addView(label(title, 15, text, true));
        space(copy, 3);
        copy.addView(label(subtitle, 12, muted, false));
        row.addView(copy, clp);
        TextView arrow = label("›", 19, muted, false);
        arrow.setPadding(dp(10), 0, dp(2), 0);
        row.addView(arrow);
        row.setFocusable(true);
        row.setOnClickListener(v -> onClick.run());
        parent.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    /** Clean brand-mark list row (e.g. solid GitHub Octocat / Miuix blue hexagon) without a square wrapper. */
    private void brandLinkRow(LinearLayout parent, String iconKind, int iconColor, String title, String subtitle, String url) {
        LinearLayout row = row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(14), dp(16), dp(14));
        row.setBackground(buttonBackground(0x00000000, surfacePressed, 16));
        Icon mark = new Icon(iconKind, iconColor, 2.0f);
        mark.setPadding(dp(3), dp(3), dp(3), dp(3));
        row.addView(mark, new LinearLayout.LayoutParams(dp(34), dp(34)));
        LinearLayout copy = column();
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1);
        clp.leftMargin = dp(12);
        copy.addView(label(title, 15, text, true));
        space(copy, 3);
        copy.addView(label(subtitle, 12, muted, false));
        row.addView(copy, clp);
        TextView arrow = label("›", 19, muted, false);
        arrow.setPadding(dp(10), 0, dp(2), 0);
        row.addView(arrow);
        row.setFocusable(true);
        row.setOnClickListener(v -> openUrl(url));
        parent.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    private void stat(LinearLayout row, String title, String value, String icon, int badgeColor,
                      boolean compactText, Runnable onClick) {
        LinearLayout box = column();
        box.setPadding(dp(13), dp(13), dp(13), dp(13));
        box.setBackground(buttonBackground(surface, surfacePressed, 16));
        LinearLayout top = row();
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(colorBadge(icon, badgeColor, 30, 9), new LinearLayout.LayoutParams(dp(30), dp(30)));
        top.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        top.addView(label("›", 16, muted, false));
        box.addView(top, new LinearLayout.LayoutParams(-1, -2));
        space(box, 10);
        TextView val = label(value, compactText ? 15 : 21, text, true);
        val.setSingleLine(true);
        box.addView(val);
        space(box, 2);
        box.addView(label(title, 11, muted, false));
        box.setFocusable(true);
        box.setOnClickListener(v -> onClick.run());
        row.addView(box, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private void toggle(LinearLayout parent, String icon, int badgeColor, String title, String subtitle, String key, boolean fallback) {
        LinearLayout row = row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(14), dp(16), dp(14));
        row.setMinimumHeight(dp(68));
        row.setBackground(buttonBackground(0x00000000, surfacePressed, 16));
        row.addView(colorBadge(icon, badgeColor, 34, 9), new LinearLayout.LayoutParams(dp(34), dp(34)));
        LinearLayout copy = column();
        LinearLayout.LayoutParams copyLp = new LinearLayout.LayoutParams(0, -2, 1);
        copyLp.leftMargin = dp(12);
        copyLp.rightMargin = dp(12);
        copy.addView(label(title, 15, text, true));
        space(copy, 3);
        TextView caption = label(subtitle, 12, muted, false);
        copy.addView(caption);
        if (key.equals("enabled")) {
            effectLabel = caption;
            caption.setText(prefs.getBoolean(key, fallback) ? t("master_sub_on") : t("master_sub_off"));
        }
        row.addView(copy, copyLp);
        MiuixSwitch control = new MiuixSwitch();
        control.setId(id(key));
        control.setContentDescription(title);
        control.setChecked(prefs.getBoolean(key, fallback), false);
        control.setOnCheckedChangeListener(checked -> save(key, checked));
        row.addView(control, new LinearLayout.LayoutParams(dp(52), dp(30)));
        row.setOnClickListener(v -> control.toggle());
        parent.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    private void slider(LinearLayout parent, String icon, int badgeColor, String title, String key, int fallback, int minimum, int maximum, String unit) {
        LinearLayout box = column();
        box.setPadding(dp(16), dp(14), dp(16), dp(12));
        LinearLayout labels = row();
        labels.setGravity(Gravity.CENTER_VERTICAL);
        if (icon != null) {
            labels.addView(colorBadge(icon, badgeColor, 30, 8), new LinearLayout.LayoutParams(dp(30), dp(30)));
            TextView titleView = label(title, 15, text, true);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1);
            tlp.leftMargin = dp(10);
            labels.addView(titleView, tlp);
        } else {
            labels.addView(label(title, 15, text, true), new LinearLayout.LayoutParams(0, -2, 1));
        }
        int value = Palette.clamp(prefs.getInt(key, fallback), minimum, maximum);
        TextView valueLabel = label(value + unit, 13, accent, true);
        valueLabel.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        valueLabel.setMinWidth(dp(44));
        labels.addView(valueLabel);
        box.addView(labels);
        space(box, 10);

        final boolean commitOnRelease = Palette.WALLPAPER_BLUR_KEY.equals(key);
        MiuixSlider bar = new MiuixSlider(minimum, maximum, value, fallback);
        bar.setId(id(key));
        bar.setContentDescription(title + ": " + value + unit);
        bar.setListener(new SliderListener() {
            @Override public void onValueChanged(int next, boolean fromUser) {
                valueLabel.setText(next + unit);
                bar.setContentDescription(title + ": " + next + unit);
                if (fromUser && !commitOnRelease) save(key, next);
            }
            @Override public void onRelease(int finalValue) {
                if (commitOnRelease) save(key, finalValue);
            }
        });
        box.addView(bar, new LinearLayout.LayoutParams(-1, dp(36)));
        parent.addView(box, new LinearLayout.LayoutParams(-1, -2));
    }

    private void save(String key, Object value) {
        SharedPreferences.Editor edit = prefs.edit();
        if (value instanceof Boolean) edit.putBoolean(key, (Boolean) value);
        else edit.putInt(key, (Integer) value);
        if (key.equals(FlowModule.PERFORMANCE_MODE_KEY)) {
            edit.putBoolean(FlowModule.HIGH_REFRESH_KEY, false);
        }
        edit.apply();
        if (key.equals(ComposerOptics.TRANSPARENCY_KEY) || key.equals(ComposerOptics.REFRACTION_KEY)
                || key.equals(ComposerOptics.DISPERSION_KEY) || key.equals(ComposerOptics.HIGHLIGHT_KEY)) {
            readComposerOptics();
        }
        if (key.equals(GravityTilt.PREF_KEY) || key.equals(SettingsProvider.LIQUID_GLASS_PREF)) {
            syncPreviewSensor();
        }
        if (key.equals(Palette.WALLPAPER_BLUR_KEY) || key.equals(Palette.WALLPAPER_VEIL_KEY)) {
            syncPreviewBackgroundStyle();
        }
        getContentResolver().notifyChange(SettingsProvider.URI, null);
        if (preview != null) preview.invalidate();
        if (liquidNav != null) liquidNav.invalidate();
        if (effectLabel != null && key.equals("enabled")) {
            effectLabel.setText((Boolean) value ? t("master_sub_on") : t("master_sub_off"));
        }
        if (page == 1 && key.equals(SettingsProvider.LIQUID_GLASS_PREF)) {
            reloadAppearancePage();
        }
    }

    private void readComposerOptics() {
        composerOptics = new ComposerOptics(
                prefs.getInt(ComposerOptics.TRANSPARENCY_KEY, ComposerOptics.DEFAULT_TRANSPARENCY),
                prefs.getInt(ComposerOptics.REFRACTION_KEY, ComposerOptics.DEFAULT_REFRACTION),
                prefs.getInt(ComposerOptics.DISPERSION_KEY, ComposerOptics.DEFAULT_DISPERSION),
                prefs.getInt(ComposerOptics.HIGHLIGHT_KEY, ComposerOptics.DEFAULT_HIGHLIGHT));
    }

    private void updateRestartButton() {
        if (restartButton == null) return;
        boolean busy = RESTARTING.get();
        if (restartButton.getParent() instanceof View) {
            View container = (View) restartButton.getParent();
            container.setEnabled(!busy);
            container.setAlpha(busy ? .62f : 1f);
        }
        restartButton.setEnabled(!busy);
        restartButton.setText(busy ? t("restart_btn_busy") : t("restart_btn"));
    }

    private void openChatGptAppDetails(Context context) {
        try {
            Intent details = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", ChatGptRestart.PACKAGE, null));
            details.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(details);
        } catch (ActivityNotFoundException | SecurityException ignored) {
        }
    }

    private void restartChatGPT() {
        Intent intent = getPackageManager().getLaunchIntentForPackage(ChatGptRestart.PACKAGE);
        if (intent == null) {
            Toast.makeText(this, t("toast_chatgpt_missing"), Toast.LENGTH_LONG).show();
            return;
        }
        if (!RESTARTING.compareAndSet(false, true)) return;
        updateRestartButton();
        new Thread(() -> {
            ChatGptRestart.Result result = ChatGptRestart.forceStop(android.os.Process.myUid());
            runOnUiThread(() -> {
                RESTARTING.set(false);
                MainActivity settings = activeSettings.get();
                boolean open = settings != null && !settings.isFinishing() && !settings.isDestroyed();
                if (open) settings.updateRestartButton();
                Context context = open ? settings : getApplicationContext();
                if (result == ChatGptRestart.Result.STOPPED) {
                    try {
                        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    } catch (ActivityNotFoundException | SecurityException error) {
                        Toast.makeText(context, t("toast_relaunch_failed"), Toast.LENGTH_LONG).show();
                    }
                    return;
                }
                if (result == ChatGptRestart.Result.NO_ROOT || result == ChatGptRestart.Result.DENIED) {
                    openChatGptAppDetails(context);
                    Toast.makeText(context, t("toast_no_root"), Toast.LENGTH_LONG).show();
                    return;
                }
                String message;
                switch (result) {
                    case STOP_FAILED: message = t("toast_stop_failed"); break;
                    case TIMED_OUT: message = t("toast_stop_timeout"); break;
                    default: message = t("toast_restart_interrupted");
                }
                Toast.makeText(context, message, Toast.LENGTH_LONG).show();
            });
        }, "chatgpt-restart").start();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        if (scroll != null && page >= 0) offsets[page] = scroll.getScrollY();
        out.putInt("page", page);
        out.putInt("appearance_tab", appearanceTab);
        out.putBoolean("preview_dark", previewDark);
        out.putBoolean("wallpaper_edit_dark", wallpaperEditDark);
        out.putIntArray("offsets", offsets);
        super.onSaveInstanceState(out);
    }

    private void linkRow(LinearLayout parent, String icon, int badgeColor, String title, String subtitle, String url) {
        LinearLayout row = row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(14), dp(16), dp(14));
        row.setBackground(buttonBackground(0x00000000, surfacePressed, 16));
        row.addView(colorBadge(icon, badgeColor, 34, 9), new LinearLayout.LayoutParams(dp(34), dp(34)));
        LinearLayout copy = column();
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1);
        clp.leftMargin = dp(12);
        copy.addView(label(title, 15, text, true));
        space(copy, 3);
        copy.addView(label(subtitle, 12, muted, false));
        row.addView(copy, clp);
        TextView arrow = label("›", 19, muted, false);
        arrow.setPadding(dp(10), 0, dp(2), 0);
        row.addView(arrow);
        row.setFocusable(true);
        row.setOnClickListener(v -> openUrl(url));
        parent.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException | SecurityException error) {
            Toast.makeText(this, t("toast_no_browser"), Toast.LENGTH_SHORT).show();
        }
    }

    private void step(LinearLayout parent, String number, int badgeColor, String title, String subtitle) {
        LinearLayout row = row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(14), dp(16), dp(14));
        TextView n = label(number, 13, 0xffffffff, true);
        n.setGravity(Gravity.CENTER);
        n.setBackground(round(badgeColor, 9));
        row.addView(n, new LinearLayout.LayoutParams(dp(34), dp(34)));
        LinearLayout copy = column();
        copy.addView(label(title, 15, text, true));
        space(copy, 3);
        copy.addView(label(subtitle, 12, muted, false));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.leftMargin = dp(12);
        row.addView(copy, lp);
        parent.addView(row);
    }

    private void info(LinearLayout parent, String icon, int badgeColor, String name, String value) {
        LinearLayout row = row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(14), dp(16), dp(14));
        row.addView(colorBadge(icon, badgeColor, 34, 9), new LinearLayout.LayoutParams(dp(34), dp(34)));
        TextView nameView = label(name, 15, text, false);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-2, -2);
        nlp.leftMargin = dp(12);
        row.addView(nameView, nlp);
        TextView valView = label(value, 13, muted, false);
        valView.setGravity(Gravity.END);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(0, -2, 1);
        vlp.leftMargin = dp(10);
        row.addView(valView, vlp);
        parent.addView(row);
    }

    /** Miuix SmallTitle section header. */
    private void section(LinearLayout parent, String title, String subtitle) {
        space(parent, 18);
        LinearLayout row = row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), 0, dp(14), 0);
        row.addView(label(title, 13, muted, true), new LinearLayout.LayoutParams(0, -2, 1));
        if (subtitle != null) row.addView(label(subtitle, 11, muted, false));
        parent.addView(row);
        space(parent, 8);
    }

    private void sectionLabel(LinearLayout parent, String title, String icon) {
        LinearLayout row = row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), 0, dp(14), 0);
        row.addView(label(title, 13, muted, true), new LinearLayout.LayoutParams(-2, -2));
        parent.addView(row);
        space(parent, 8);
    }

    private void note(LinearLayout parent, String value) {
        TextView note = label(value, 11, muted, false);
        note.setPadding(dp(14), dp(8), dp(14), dp(18));
        parent.addView(note);
    }

    private void description(LinearLayout parent, String value) {
        TextView note = label(value, 12, muted, false);
        note.setPadding(dp(16), 0, dp(16), dp(14));
        parent.addView(note);
    }

    private LinearLayout card(LinearLayout parent) {
        LinearLayout card = column();
        card.setBackground(round(surface, 16));
        parent.addView(card, new LinearLayout.LayoutParams(-1, -2));
        return card;
    }

    private void divider(LinearLayout parent) {
        View v = new View(this);
        v.setBackgroundColor(line);
        int h = Math.max(1, Math.round(getResources().getDisplayMetrics().density * 0.65f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, h);
        lp.leftMargin = dp(16);
        lp.rightMargin = dp(16);
        parent.addView(v, lp);
    }

    /** Miuix list divider aligned to the text column after a 34dp icon badge. */
    private void dividerInset(LinearLayout parent) {
        View v = new View(this);
        v.setBackgroundColor(line);
        int h = Math.max(1, Math.round(getResources().getDisplayMetrics().density * 0.65f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, h);
        lp.leftMargin = dp(62);
        lp.rightMargin = dp(16);
        parent.addView(v, lp);
    }

    private TextView label(String value, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        v.setIncludeFontPadding(false);
        v.setLineSpacing(dp(3), 1);
        if (bold) v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return v;
    }

    private LinearLayout row() { LinearLayout v = new LinearLayout(this); v.setOrientation(LinearLayout.HORIZONTAL); return v; }
    private LinearLayout column() { LinearLayout v = new LinearLayout(this); v.setOrientation(LinearLayout.VERTICAL); return v; }
    private GradientDrawable round(int color, int radius) { GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d; }

    private TextView actionWithIcon(LinearLayout parent, String icon, String title, Runnable click) {
        LinearLayout btn = row();
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(20), dp(15), dp(20), dp(15));
        btn.setBackground(buttonBackground(accent, accentPressed, 16));
        btn.addView(new Icon(icon, 0xffffffff, 1.95f), new LinearLayout.LayoutParams(dp(18), dp(18)));
        TextView tv = label(title, 15, 0xffffffff, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = dp(8);
        btn.addView(tv, lp);
        btn.setOnClickListener(v -> click.run());
        btn.setFocusable(true);
        parent.addView(btn, new LinearLayout.LayoutParams(-1, -2));
        return tv;
    }

    private TextView action(LinearLayout parent, String title, Runnable click) {
        TextView button = label(title, 15, 0xffffffff, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(20), dp(15), dp(20), dp(15));
        button.setBackground(buttonBackground(accent, accentPressed, 16));
        button.setOnClickListener(v -> click.run());
        button.setFocusable(true);
        parent.addView(button, new LinearLayout.LayoutParams(-1, -2));
        return button;
    }

    private TextView secondaryAction(LinearLayout parent, String title, Runnable click) {
        TextView button = label(title, 14, text, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(14), dp(14), dp(14), dp(14));
        button.setBackground(buttonBackground(subtle, surfacePressed, 14));
        button.setOnClickListener(v -> click.run());
        button.setFocusable(true);
        parent.addView(button, new LinearLayout.LayoutParams(-1, -2));
        return button;
    }

    private StateListDrawable buttonBackground(int normal, int pressed, int radius) {
        StateListDrawable d = new StateListDrawable();
        d.addState(new int[]{android.R.attr.state_pressed}, round(pressed, radius));
        d.addState(new int[]{}, round(normal, radius));
        return d;
    }

    private void space(LinearLayout parent, int height) { parent.addView(new View(this), new LinearLayout.LayoutParams(1, dp(height))); }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private int id(String key) { return 0x5200 + CONTROL_IDS.indexOf(key); }

    /**
     * Interactive Liquid Glass preview sandbox:
     * supports dragging simulated conversation cards/chips beneath top & bottom glass controls,
     * 2D spring press on the composer, and animated switching on the top mode capsule.
     */
    private final class Preview extends View {
        private final FlowRenderer renderer = new FlowRenderer();
        private final GlassRenderer material = new GlassRenderer();
        private final GlassRenderer sampleMaterial = new GlassRenderer();
        private RenderNode previewScene;
        private final LiquidGlassRenderer.BackdropRecorder replayScene = (rec, left, top, right, bottom) -> {
            rec.drawRenderNode(previewScene);
            return true;
        };
        private final GlassPress sandboxPress = new GlassPress();
        private final ComposerTypingEffects demoTyping = new ComposerTypingEffects();
        private final android.graphics.Matrix identityMatrix = new android.graphics.Matrix();
        private final Path clip = new Path();
        private final RectF bounds = new RectF();
        private final RectF composerBounds = new RectF();
        private final RectF trackBounds = new RectF();
        private final RectF tabBounds = new RectF();
        private final RectF btnBounds = new RectF();
        private final RectF bubbleBounds = new RectF();
        private final RectF codeBounds = new RectF();
        private final Paint composerFallback = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint samplePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint previewTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint previewCodePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint demoRimOuter = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint demoRimInner = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final android.graphics.Matrix demoRimMatrix = new android.graphics.Matrix();
        private android.graphics.SweepGradient demoRimShader;
        private float demoRimCx = Float.NaN, demoRimCy = Float.NaN;
        private long aiRimDemoUntil;
        private long typingDemoStart;
        private int typingDemoStep = -1;
        private View composer, topLeftBtn, topThemeBtn, topRightBtn, mockDockView;
        private TextView composerPrompt;
        private int selectedTab = 0;
        private float tabProgress = 0f;
        private float tabPulse = 0f;
        private ValueAnimator tabAnim;
        private float scrollOffsetY = 0f;
        private float lastTouchY;

        Preview() {
            super(MainActivity.this);
            demoRimOuter.setStyle(Paint.Style.STROKE);
            demoRimInner.setStyle(Paint.Style.STROKE);
            previewTextPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            previewCodePaint.setTypeface(Typeface.MONOSPACE);
        }

        void triggerAiRimDemo() {
            aiRimDemoUntil = SystemClock.uptimeMillis() + 3600L;
            invalidate();
        }

        void triggerTypingDemo() {
            typingDemoStart = SystemClock.uptimeMillis();
            typingDemoStep = -1;
            demoTyping.reset();
            invalidate();
        }

        void selectDockTab(int target, Icon[] dockIcons) {
            if (target == selectedTab) return;
            selectedTab = target;
            int pText = previewDark ? 0xffe8e8ea : 0xff000000;
            int pMuted = previewDark ? 0xff989ba6 : 0xff6f7588;
            for (int i = 0; i < dockIcons.length; i++) {
                dockIcons[i].color(i == target ? pText : pMuted);
            }
            if (tabAnim != null) tabAnim.cancel();
            final float start = tabProgress;
            final float end = target;
            if (!animationsAllowed()) {
                tabProgress = end;
                invalidate();
                return;
            }
            tabAnim = ValueAnimator.ofFloat(0f, 1f);
            tabAnim.setDuration(280);
            tabAnim.setInterpolator(new DecelerateInterpolator(1.5f));
            tabAnim.addUpdateListener(v -> {
                float f = (Float) v.getAnimatedValue();
                tabProgress = start + (end - start) * f;
                tabPulse = (float) Math.sin(f * Math.PI) * 0.85f;
                invalidate();
            });
            tabAnim.start();
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            long now = SystemClock.uptimeMillis();
            sandboxPress.observe(event, now);
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                lastTouchY = event.getY();
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                invalidate();
                return true;
            } else if (action == MotionEvent.ACTION_MOVE) {
                float dy = event.getY() - lastTouchY;
                lastTouchY = event.getY();
                scrollOffsetY = Math.max(-dp(110), Math.min(dp(110), scrollOffsetY + dy));
                invalidate();
                return true;
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                invalidate();
                return true;
            }
            return super.onTouchEvent(event);
        }

        private void viewRectInPreview(View child, RectF out) {
            out.set(0, 0, child.getWidth(), child.getHeight());
            View cursor = child;
            while (cursor != null && cursor != getParent()) {
                out.offset(cursor.getLeft(), cursor.getTop());
                Object p = cursor.getParent();
                cursor = p instanceof View ? (View) p : null;
            }
        }

        @Override protected void onDetachedFromWindow() {
            if (previewScene != null) {
                previewScene.discardDisplayList();
                previewScene = null;
            }
            super.onDetachedFromWindow();
        }

        private boolean recordScene(boolean pDark, boolean on, int base, int speed, int strength,
                                    long time, float density, int blurDp, int tintPct, boolean frosted, boolean powerSave) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return false;
            try {
                if (previewScene == null) previewScene = new RenderNode("FlowPreviewScene");
                previewScene.setPosition(0, 0, w, h);
                Canvas rec = previewScene.beginRecording(w, h);
                try {
                    drawPreviewBackdrop(rec, pDark, on, base, speed, strength, time, density, blurDp, tintPct, frosted, powerSave, true);
                } finally {
                    previewScene.endRecording();
                }
                return true;
            } catch (RuntimeException | LinkageError unavailable) {
                previewScene = null;
                return false;
            }
        }

        @Override protected void onDraw(Canvas canvas) {
            int save = canvas.save();
            bounds.set(0, 0, getWidth(), getHeight());
            clip.reset();
            clip.addRoundRect(bounds, dp(20), dp(20), Path.Direction.CW);
            canvas.clipPath(clip);

            boolean pDark = previewDark;
            int pText = pDark ? 0xffe8e8ea : 0xff000000;
            boolean on = prefs.getBoolean("enabled", true);
            int strength = prefs.getInt("strength", 70);
            int base = pDark ? 0xff1b1d24 : 0xfff8f9fc;
            int speed = prefs.getInt("speed", 55);
            float density = getResources().getDisplayMetrics().density;
            int blurDp = prefs.getInt("glass_blur", GlassPolicy.DEFAULT_BLUR_DP);
            int tintPct = prefs.getInt("glass_tint", GlassPolicy.DEFAULT_TINT);
            boolean highFps = prefs.getBoolean(FlowModule.HIGH_REFRESH_KEY, false);
            boolean powerSave = !highFps && prefs.getBoolean(FlowModule.PERFORMANCE_MODE_KEY, true);
            boolean liquid = Build.VERSION.SDK_INT >= 33
                    && prefs.getBoolean(SettingsProvider.LIQUID_GLASS_PREF, true);
            boolean frosted = frostedControls(on, liquid);
            long time = SystemClock.uptimeMillis();

            // Share only this draw's scene. Each lens still samples it at its own position.
            LiquidGlassRenderer.BackdropRecorder recorder;
            if (liquid && canvas.isHardwareAccelerated()
                    && recordScene(pDark, on, base, speed, strength, time, density, blurDp, tintPct, frosted, powerSave)) {
                canvas.drawRenderNode(previewScene);
                recorder = replayScene;
            } else {
                drawPreviewBackdrop(canvas, pDark, on, base, speed, strength, time, density, blurDp, tintPct, frosted, powerSave, liquid);
                recorder = (rec, left, top, right, bottom) -> {
                    drawPreviewBackdrop(rec, pDark, on, base, speed, strength, time, density, blurDp, tintPct, frosted, powerSave, liquid);
                    return true;
                };
            }

            float sx = previewGravity.tiltX();
            float sy = previewGravity.tiltY();

            // 1. Top circular buttons, light/dark preview pill & bottom dock
            if (liquid || frosted) {
                if (topLeftBtn != null && topLeftBtn.getWidth() > 0) {
                    viewRectInPreview(topLeftBtn, btnBounds);
                    float r = btnBounds.height() * 0.5f;
                    material.draw(canvas, "prevLeftBtn", btnBounds, r, r, 0, 0, renderer, getWidth(), getHeight(),
                            base, base, speed, strength, time, density, blurDp, tintPct, false, null, null,
                            liquid ? GlassPolicy.BUTTON : GlassPolicy.NONE, 0, sx, sy, 0, 0, composerOptics, frosted, powerSave, recorder);
                }
                if (topThemeBtn != null && topThemeBtn.getWidth() > 0) {
                    viewRectInPreview(topThemeBtn, btnBounds);
                    float r = btnBounds.height() * 0.5f;
                    if (!material.draw(canvas, "prevThemePill", btnBounds, r, r, 0, 0, renderer, getWidth(), getHeight(),
                            base, base, speed, strength, time, density, blurDp, tintPct, false, null, null,
                            liquid ? GlassPolicy.PILL : GlassPolicy.NONE, 0, sx, sy, 0, 0, composerOptics, frosted, powerSave, recorder)) {
                        composerFallback.setColor(pDark ? 0x38ffffff : 0x66ffffff);
                        canvas.drawRoundRect(btnBounds, r, r, composerFallback);
                    }
                }
                if (topRightBtn != null && topRightBtn.getWidth() > 0) {
                    viewRectInPreview(topRightBtn, btnBounds);
                    float r = btnBounds.height() * 0.5f;
                    material.draw(canvas, "prevRightBtn", btnBounds, r, r, 0, 0, renderer, getWidth(), getHeight(),
                            base, base, speed, strength, time, density, blurDp, tintPct, false, null, null,
                            liquid ? GlassPolicy.BUTTON : GlassPolicy.NONE, 0, sx, sy, 0, 0, composerOptics, frosted, powerSave, recorder);
                }
                if (mockDockView != null && mockDockView.getWidth() > 0) {
                    viewRectInPreview(mockDockView, trackBounds);
                    float tr = trackBounds.height() * 0.5f;
                    material.draw(canvas, "prevDock", trackBounds, tr, tr, 0, 0, renderer, getWidth(), getHeight(),
                            base, base, speed, strength, time, density, blurDp, tintPct, false, null, null,
                            liquid ? GlassPolicy.TAB_BAR : GlassPolicy.NONE, 0, sx, sy, 0, 0, composerOptics, frosted, powerSave, recorder);
                    float slotW = (trackBounds.width() - dp(12)) * 0.25f;
                    float left = trackBounds.left + dp(6) + tabProgress * slotW;
                    tabBounds.set(left, trackBounds.top + dp(5), left + slotW, trackBounds.bottom - dp(5));
                    float sr = tabBounds.height() * 0.5f;
                    if (tabPulse > 0.04f && liquid) {
                        material.draw(canvas, "prevDockPill", tabBounds, sr, sr, 0, 0, renderer, getWidth(), getHeight(),
                                base, base, speed, strength, time, density, blurDp, tintPct, true, null, null,
                                GlassPolicy.SELECTED_TAB, tabPulse, sx, sy, 0, 0, composerOptics, frosted, powerSave, recorder);
                    } else {
                        composerFallback.setColor(pDark ? 0x26ffffff : 0x52ffffff);
                        canvas.drawRoundRect(tabBounds, sr, sr, composerFallback);
                    }
                }
            } else if (topThemeBtn != null && topThemeBtn.getWidth() > 0) {
                viewRectInPreview(topThemeBtn, btnBounds);
                float r = btnBounds.height() * 0.5f;
                composerFallback.setColor(pDark ? 0x38ffffff : 0x80ffffff);
                canvas.drawRoundRect(btnBounds, r, r, composerFallback);
            }

            // 2. Bottom composer lens with live 2D spring press
            if (composer != null && composer.getWidth() > 0 && composer.getHeight() > 0) {
                viewRectInPreview(composer, composerBounds);
                float radius = composerBounds.height() * 0.5f;
                int[] loc = new int[2];
                getLocationOnScreen(loc);
                float screenL = loc[0] + composerBounds.left;
                float screenT = loc[1] + composerBounds.top;
                boolean hit = sandboxPress.hits(screenL, screenT, composerBounds.width(), composerBounds.height(), time);
                float p = hit ? sandboxPress.amount(time) : 0f;
                float tx = hit ? Math.max(-1f, Math.min(1f, sx + sandboxPress.tilt(density))) : sx;
                float ty = hit ? Math.max(-1f, Math.min(1f, sy + sandboxPress.tiltY(density))) : sy;
                float fx = hit ? sandboxPress.focus(screenL, composerBounds.width()) : 0f;
                float fy = hit ? sandboxPress.focusY(screenT, composerBounds.height()) : 0f;
                if ((!frosted && !liquid) || !material.draw(canvas, "previewComposer", composerBounds, radius, radius, 0, 0,
                        renderer, getWidth(), getHeight(), base, base, speed, strength, time,
                        density, blurDp, tintPct, false, null, null, liquid ? GlassPolicy.INPUT : GlassPolicy.NONE,
                        p, tx, ty, fx, fy, composerOptics, frosted, powerSave, recorder)) {
                    composerFallback.setColor(pDark ? 0xff34343a : 0xfff6f6f6);
                    canvas.drawRoundRect(composerBounds, radius, radius, composerFallback);
                }
                if (liquid && prefs.getBoolean(SettingsProvider.AI_THINKING_RIM_KEY, true) && time < aiRimDemoUntil) {
                    float fade = Math.min(1f, (aiRimDemoUntil - time) / 420f);
                    float cx = composerBounds.centerX(), cy = composerBounds.centerY();
                    if (demoRimShader == null || Math.abs(cx - demoRimCx) > 2f || Math.abs(cy - demoRimCy) > 2f) {
                        demoRimCx = cx; demoRimCy = cy;
                        demoRimShader = new android.graphics.SweepGradient(cx, cy,
                                new int[]{0xff4da6ff, 0xff8b5cf6, 0xffec4899, 0xffff8a4c, 0xff22d3ee, 0xff4da6ff},
                                new float[]{0f, 0.22f, 0.46f, 0.68f, 0.86f, 1f});
                    }
                    demoRimMatrix.setRotate(((time % 2600L) / 2600f) * 360f, cx, cy);
                    demoRimShader.setLocalMatrix(demoRimMatrix);
                    float pulse = 0.78f + 0.22f * (float) Math.sin(time * 0.0042);
                    demoRimOuter.setShader(demoRimShader);
                    demoRimOuter.setStrokeWidth(Math.max(3.5f * density, 4.5f));
                    demoRimOuter.setAlpha(Palette.clamp(Math.round(255f * fade * pulse * (pDark ? 0.36f : 0.30f)), 0, 255));
                    demoRimInner.setShader(demoRimShader);
                    demoRimInner.setStrokeWidth(Math.max(1.6f * density, 2f));
                    demoRimInner.setAlpha(Palette.clamp(Math.round(255f * fade * pulse * (pDark ? 0.92f : 0.86f)), 0, 255));
                    canvas.drawRoundRect(composerBounds, radius, radius, demoRimOuter);
                    canvas.drawRoundRect(composerBounds, radius, radius, demoRimInner);
                }

                // Live Typing FX demo (Energy Cursor + Jelly Text + Delete Burst Particles) inside sandbox composer
                if (prefs.getBoolean(SettingsProvider.TYPING_EFFECTS_KEY, true) && typingDemoStart > 0L) {
                    long elapsed = time - typingDemoStart;
                    final String[] frames = I18n.typingDemoFrames(lang);
                    int stepIdx = elapsed < 2600L ? Math.min(frames.length - 1, (int) (elapsed / 320L)) : frames.length;
                    float textStartX = composerBounds.left + dp(44);
                    float textBaselineY = composerBounds.centerY() + 4.5f * density;
                    float cTop = composerBounds.centerY() - 9.5f * density;
                    float cBot = composerBounds.centerY() + 9.5f * density;
                    previewTextPaint.setTextSize(dp(13));
                    if (stepIdx < frames.length) {
                        if (composerPrompt != null) composerPrompt.setAlpha(0f);
                        String curText = frames[stepIdx];
                        float caretX = textStartX + previewTextPaint.measureText(curText);
                        if (stepIdx != typingDemoStep) {
                            typingDemoStep = stepIdx;
                            demoTyping.observeCursor(caretX, cTop, cBot, density, pDark, time);
                        } else {
                            demoTyping.observeCursor(caretX, cTop, cBot, density, pDark, time);
                        }
                        final String drawStr = curText;
                        Runnable drawDemoText = () -> {
                            previewTextPaint.setColor(pText);
                            canvas.drawText(drawStr, textStartX, textBaselineY, previewTextPaint);
                        };
                        if (!demoTyping.drawJellyLayout(canvas, identityMatrix, density, time, drawDemoText)) {
                            drawDemoText.run();
                        }
                        demoTyping.drawOverlay(canvas, identityMatrix, density, pDark, time);
                    } else if (demoTyping.needsFrame(time)) {
                        if (composerPrompt != null) composerPrompt.setAlpha(0f);
                        previewTextPaint.setColor(pText);
                        canvas.drawText(frames[frames.length - 1], textStartX, textBaselineY, previewTextPaint);
                        demoTyping.drawOverlay(canvas, identityMatrix, density, pDark, time);
                    } else {
                        typingDemoStart = 0L;
                        typingDemoStep = -1;
                        if (composerPrompt != null) composerPrompt.setAlpha(1f);
                    }
                } else if (composerPrompt != null && composerPrompt.getAlpha() < 1f) {
                    composerPrompt.setAlpha(1f);
                }
            }
            canvas.restoreToCount(save);

            boolean staticWall = FlowRenderer.isGlobalStaticWallpaperActive();
            boolean rimDemo = prefs.getBoolean(SettingsProvider.AI_THINKING_RIM_KEY, true) && time < aiRimDemoUntil;
            boolean typingDemo = prefs.getBoolean(SettingsProvider.TYPING_EFFECTS_KEY, true) && typingDemoStart > 0L;
            boolean activeAnim = sandboxPress.animating(time) || (tabAnim != null && tabAnim.isRunning()) || rimDemo || typingDemo;
            if (hasWindowFocus() && getVisibility() == VISIBLE && (activeAnim || (!staticWall && on && strength > 0 && (!powerSave || highFps)))) {
                if (activeAnim || highFps) postInvalidateOnAnimation();
                else postInvalidateDelayed(60);
            }
        }

        private void drawPreviewBackdrop(Canvas c, boolean pDark, boolean on, int base, int speed, int strength, long time,
                                         float density, int blurDp, int tintPct, boolean frosted, boolean powerSave, boolean liquid) {
            int pText = pDark ? 0xffe8e8ea : 0xff000000;
            int pMuted = pDark ? 0xff989ba6 : 0xff6f7588;
            renderer.drawAt(c, getWidth(), getHeight(), base, base, on, speed, strength, time);
            float w = getWidth();
            float yShift = scrollOffsetY;
            float padX = dp(18);
            boolean bubbleGlass = liquid && prefs.getBoolean(SettingsProvider.BUBBLE_GLASS_KEY, true);
            boolean codeGlass = liquid && prefs.getBoolean(SettingsProvider.CODE_BLOCK_GLASS_KEY, true);
            LiquidGlassRenderer.BackdropRecorder pureBgRecorder = (rec, left, top, right, bottom) -> {
                renderer.drawClipped(rec, left, top, right, bottom, getWidth(), getHeight(), base, base, on, speed, strength, time);
                return false;
            };

            // 1. Simulated right-aligned User Message Bubble (live linked to bubble_glass_enabled)
            String userMsg = newYearWindow ? tf("sandbox_user_msg_new_year", currentYear) : t("sandbox_user_msg");
            previewTextPaint.setTextSize(dp(12));
            float bubbleTop = dp(64) + yShift;
            float bubbleH = dp(34);
            float maxBubbleW = Math.max(dp(150), w - padX * 2f - dp(24));
            float bubbleW = Math.min(maxBubbleW, Math.max(dp(156), previewTextPaint.measureText(userMsg) + dp(26)));
            bubbleBounds.set(w - padX - bubbleW, bubbleTop, w - padX, bubbleTop + bubbleH);
            float bubbleR = dp(17);
            if (!bubbleGlass || !sampleMaterial.draw(c, "prevBubble", bubbleBounds, bubbleR, bubbleR, 0, 0,
                    renderer, getWidth(), getHeight(), base, pDark ? 0xff2b2f3c : 0xffeef0f5, speed, strength, time,
                    density, blurDp, tintPct, false, null, null, GlassPolicy.USER_BUBBLE,
                    0, 0, 0, 0, 0, composerOptics, frosted, powerSave, pureBgRecorder)) {
                samplePaint.setColor(pDark ? 0xff2c2f3a : 0xffeaecef);
                c.drawRoundRect(bubbleBounds, bubbleR, bubbleR, samplePaint);
            }
            previewTextPaint.setTextSize(dp(12));
            previewTextPaint.setColor(pText);
            c.drawText(userMsg, bubbleBounds.left + dp(13), bubbleBounds.centerY() + dp(4), previewTextPaint);

            // 2. Simulated left-aligned Markdown Code Block card (live linked to code_block_glass_enabled)
            float codeTop = bubbleBounds.bottom + dp(10);
            float codeH = dp(72);
            float codeW = Math.min(w - padX * 2f, dp(268));
            codeBounds.set(padX, codeTop, padX + codeW, codeTop + codeH);
            float codeR = dp(16);
            if (!codeGlass || !sampleMaterial.draw(c, "prevCode", codeBounds, codeR, codeR, 0, 0,
                    renderer, getWidth(), getHeight(), base, pDark ? 0xff1e2230 : 0xfff3f5fa, speed, strength, time,
                    density, blurDp, tintPct, false, null, null, GlassPolicy.CODE_BLOCK,
                    0, 0, 0, 0, 0, composerOptics, frosted, powerSave, pureBgRecorder)) {
                samplePaint.setColor(pDark ? 0xff222530 : 0xfff1f3f8);
                c.drawRoundRect(codeBounds, codeR, codeR, samplePaint);
            }
            previewTextPaint.setTextSize(dp(10));
            previewTextPaint.setColor(pMuted);
            c.drawText(t("sandbox_copy_code"), codeBounds.left + dp(12), codeBounds.top + dp(17), previewTextPaint);
            samplePaint.setColor(pDark ? 0x22ffffff : 0x16000000);
            c.drawRect(codeBounds.left + dp(10), codeBounds.top + dp(23), codeBounds.right - dp(10), codeBounds.top + dp(24), samplePaint);

            previewCodePaint.setTextSize(dp(11));
            previewCodePaint.setColor(pDark ? 0xff93c5fd : 0xff2563eb);
            c.drawText("val glass = LiquidGlass(", codeBounds.left + dp(12), codeBounds.top + dp(42), previewCodePaint);
            previewCodePaint.setColor(pDark ? 0xffd8b4fe : 0xff7c3aed);
            String optLine = "  clarity=" + prefs.getInt(ComposerOptics.TRANSPARENCY_KEY, ComposerOptics.DEFAULT_TRANSPARENCY)
                    + "%, disp=" + prefs.getInt(ComposerOptics.DISPERSION_KEY, ComposerOptics.DEFAULT_DISPERSION) + "%)";
            c.drawText(optLine, codeBounds.left + dp(12), codeBounds.top + dp(59), previewCodePaint);
        }

        @Override public void onWindowFocusChanged(boolean focused) {
            super.onWindowFocusChanged(focused);
            if (focused) invalidate();
        }
    }

    /** Interactive 120Hz Liquid-Flow New Year fireworks canvas for the About easter egg dialog. */
    private final class NewYearFireworksView extends View {
        private static final int MAX_PARTICLES = 160;
        private static final int MAX_RINGS = 6;
        private static final int STAR_COUNT = 22;

        private final int year;
        private final Random rng = new Random();
        private final Path clipPath = new Path();
        private final Path starPath = new Path();
        private final RectF bounds = new RectF();
        private final RectF pillRect = new RectF();

        private final Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint particlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pillFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pillStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint yearPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        private final float[] px = new float[MAX_PARTICLES];
        private final float[] py = new float[MAX_PARTICLES];
        private final float[] vx = new float[MAX_PARTICLES];
        private final float[] vy = new float[MAX_PARTICLES];
        private final float[] age = new float[MAX_PARTICLES];
        private final float[] life = new float[MAX_PARTICLES];
        private final float[] size = new float[MAX_PARTICLES];
        private final int[] pColor = new int[MAX_PARTICLES];
        private final int[] pShape = new int[MAX_PARTICLES];
        private int nextSlot;

        private final float[] rx = new float[MAX_RINGS];
        private final float[] ry = new float[MAX_RINGS];
        private final float[] rAge = new float[MAX_RINGS];
        private final int[] rColor = new int[MAX_RINGS];
        private int nextRing;

        private final float[] starX = new float[STAR_COUNT];
        private final float[] starY = new float[STAR_COUNT];
        private final float[] starPhase = new float[STAR_COUNT];
        private final float[] starSize = new float[STAR_COUNT];

        private android.graphics.LinearGradient skyGrad;
        private android.graphics.LinearGradient yearGrad;
        private android.graphics.RadialGradient auroraCyanGrad;
        private android.graphics.RadialGradient auroraRoseGrad;
        private int cachedW, cachedH;
        private long startMs;
        private long lastFrameMs;
        private long nextAutoBurstMs;
        private boolean introLeftFired, introRightFired, introCenterFired;
        private boolean running;

        NewYearFireworksView(int year) {
            super(MainActivity.this);
            this.year = year;
            setClickable(true);
            setFocusable(true);

            particlePaint.setStrokeCap(Paint.Cap.ROUND);
            ringPaint.setStyle(Paint.Style.STROKE);
            pillFillPaint.setStyle(Paint.Style.FILL);
            pillStrokePaint.setStyle(Paint.Style.STROKE);
            pillStrokePaint.setStrokeWidth(dp(1));
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(dp(1));
            borderPaint.setColor(0x30ffffff);

            yearPaint.setTextAlign(Paint.Align.CENTER);
            yearPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
            yearPaint.setTextSize(dp(32));
            yearPaint.setLetterSpacing(0.08f);

            subPaint.setTextAlign(Paint.Align.CENTER);
            subPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            subPaint.setTextSize(dp(10));
            subPaint.setLetterSpacing(0.18f);
            subPaint.setColor(0xccdde8ff);

            for (int i = 0; i < STAR_COUNT; i++) {
                starX[i] = 0.05f + rng.nextFloat() * 0.90f;
                starY[i] = 0.07f + rng.nextFloat() * 0.86f;
                starPhase[i] = rng.nextFloat() * 6.28318f;
                starSize[i] = 0.9f + rng.nextFloat() * 1.4f;
            }
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            long now = SystemClock.uptimeMillis();
            startMs = now;
            lastFrameMs = now;
            nextAutoBurstMs = now + 2200L;
            introLeftFired = false;
            introRightFired = false;
            introCenterFired = false;
            running = true;
            postInvalidateOnAnimation();
        }

        @Override protected void onDetachedFromWindow() {
            running = false;
            super.onDetachedFromWindow();
        }

        @Override public void onWindowFocusChanged(boolean focused) {
            super.onWindowFocusChanged(focused);
            if (focused && running && animationsAllowed()) {
                lastFrameMs = SystemClock.uptimeMillis();
                postInvalidateOnAnimation();
            }
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN && getWidth() > 0 && getHeight() > 0) {
                spawnBurst(event.getX(), event.getY(), 30);
                vibrateTactile(this, false);
                nextAutoBurstMs = SystemClock.uptimeMillis() + 2600L;
                invalidate();
                return true;
            }
            return super.onTouchEvent(event);
        }

        private void spawnBurst(float cx, float cy, int count) {
            float d = getResources().getDisplayMetrics().density;
            int primary = FIREWORK_PALETTE[rng.nextInt(FIREWORK_PALETTE.length)];
            int secondary = FIREWORK_PALETTE[rng.nextInt(FIREWORK_PALETTE.length)];
            if (secondary == primary) secondary = 0xfffff2c2;

            rx[nextRing] = cx;
            ry[nextRing] = cy;
            rAge[nextRing] = 0.001f;
            rColor[nextRing] = primary;
            nextRing = (nextRing + 1) % MAX_RINGS;

            for (int i = 0; i < count; i++) {
                int s = nextSlot;
                nextSlot = (nextSlot + 1) % MAX_PARTICLES;
                float angle = (float) ((Math.PI * 2.0 * i) / count + (rng.nextFloat() - 0.5f) * 0.28f);
                float speed = (36f + rng.nextFloat() * 112f) * d;
                px[s] = cx;
                py[s] = cy;
                vx[s] = (float) Math.cos(angle) * speed;
                vy[s] = (float) Math.sin(angle) * speed - 18f * d;
                age[s] = 0.001f;
                life[s] = 0.78f + rng.nextFloat() * 0.62f;
                size[s] = (1.6f + rng.nextFloat() * 2.4f) * d;
                pColor[s] = (i % 3 == 0) ? secondary : ((i % 5 == 0) ? 0xffffffff : primary);
                pShape[s] = (i % 5 == 0) ? 2 : ((i % 2 == 0) ? 1 : 0);
            }
        }

        @Override protected void onDraw(Canvas canvas) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float d = getResources().getDisplayMetrics().density;
            long now = SystemClock.uptimeMillis();
            boolean animated = animationsAllowed();

            if (w != cachedW || h != cachedH || skyGrad == null) {
                cachedW = w;
                cachedH = h;
                skyGrad = new android.graphics.LinearGradient(
                        0f, 0f, w, h,
                        new int[]{0xff0a1026, 0xff141c3d, 0xff1f163b},
                        new float[]{0f, 0.55f, 1f},
                        android.graphics.Shader.TileMode.CLAMP);
                bgPaint.setShader(skyGrad);
                yearGrad = new android.graphics.LinearGradient(
                        w * 0.34f, h * 0.38f, w * 0.66f, h * 0.62f,
                        new int[]{0xfffff7d6, 0xffffd77a, 0xffbde6ff},
                        new float[]{0f, 0.52f, 1f},
                        android.graphics.Shader.TileMode.CLAMP);
                yearPaint.setShader(yearGrad);
                auroraCyanGrad = new android.graphics.RadialGradient(
                        0f, 0f, w * 0.46f, 0x3838bdf8, 0x0038bdf8, android.graphics.Shader.TileMode.CLAMP);
                auroraRoseGrad = new android.graphics.RadialGradient(
                        0f, 0f, w * 0.48f, 0x34f472b6, 0x00f472b6, android.graphics.Shader.TileMode.CLAMP);
            }

            long elapsed = now - startMs;
            if (!introLeftFired) {
                introLeftFired = true;
                spawnBurst(w * 0.24f, h * 0.30f, 28);
            }
            if (animated && !introRightFired && elapsed >= 260L) {
                introRightFired = true;
                spawnBurst(w * 0.76f, h * 0.28f, 28);
            }
            if (animated && !introCenterFired && elapsed >= 560L) {
                introCenterFired = true;
                spawnBurst(w * 0.50f, h * 0.20f, 26);
            }
            if (animated && now >= nextAutoBurstMs) {
                nextAutoBurstMs = now + 2050L + rng.nextInt(550);
                float bx = (rng.nextBoolean() ? (0.14f + rng.nextFloat() * 0.22f) : (0.64f + rng.nextFloat() * 0.22f)) * w;
                float by = (0.18f + rng.nextFloat() * 0.44f) * h;
                spawnBurst(bx, by, 24);
            }

            float dt = animated ? Math.min(0.033f, Math.max(0.004f, (now - lastFrameMs) / 1000f)) : 0.22f;
            lastFrameMs = now;
            if (!animated && elapsed < 100L) {
                // Step once for static reduced-motion snapshot
                stepPhysics(dt, d);
                startMs = now - 500L;
            } else if (animated) {
                stepPhysics(dt, d);
            }

            int save = canvas.save();
            bounds.set(0f, 0f, w, h);
            clipPath.rewind();
            clipPath.addRoundRect(bounds, dp(20), dp(20), Path.Direction.CW);
            canvas.clipPath(clipPath);

            // 1. Deep night Liquid Flow sky + drifting aurora halos (zero per-frame allocations)
            canvas.drawRect(bounds, bgPaint);
            float t = (now - startMs) * 0.0006f;
            float ax1 = w * (0.25f + 0.14f * (float) Math.sin(t));
            float ay1 = h * (0.28f + 0.10f * (float) Math.cos(t * 0.8f));
            canvas.save();
            canvas.translate(ax1, ay1);
            glowPaint.setShader(auroraCyanGrad);
            canvas.drawCircle(0f, 0f, w * 0.46f, glowPaint);
            canvas.restore();

            float ax2 = w * (0.76f + 0.12f * (float) Math.cos(t * 0.9f));
            float ay2 = h * (0.74f + 0.10f * (float) Math.sin(t * 1.1f));
            canvas.save();
            canvas.translate(ax2, ay2);
            glowPaint.setShader(auroraRoseGrad);
            canvas.drawCircle(0f, 0f, w * 0.48f, glowPaint);
            canvas.restore();
            glowPaint.setShader(null);

            // 2. Subtle twinkling background stardust
            particlePaint.setStyle(Paint.Style.FILL);
            for (int i = 0; i < STAR_COUNT; i++) {
                float twinkle = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(t * 3.8f + starPhase[i]));
                particlePaint.setColor(0xffffffff);
                particlePaint.setAlpha(Math.round(115f * twinkle));
                canvas.drawCircle(starX[i] * w, starY[i] * h, starSize[i] * d * 0.6f, particlePaint);
            }

            // 3. Expanding burst shockwave rings
            for (int i = 0; i < MAX_RINGS; i++) {
                if (rAge[i] <= 0f || rAge[i] >= 0.65f) continue;
                float u = rAge[i] / 0.65f;
                float eased = 1f - (1f - u) * (1f - u);
                ringPaint.setColor(rColor[i]);
                ringPaint.setAlpha(Math.round((1f - u) * (1f - u) * 120f));
                ringPaint.setStrokeWidth(Math.max(1f, (1.8f - u) * d));
                canvas.drawCircle(rx[i], ry[i], (10f + eased * 54f) * d, ringPaint);
            }

            // 4. Fireworks particles (glow dots, comet tails, 4-point sparkles)
            for (int i = 0; i < MAX_PARTICLES; i++) {
                if (age[i] <= 0f || age[i] >= life[i]) continue;
                float u = age[i] / life[i];
                float fade = (1f - u);
                float alpha = fade * fade;
                int a255 = Math.max(0, Math.min(255, Math.round(alpha * 255f)));
                int col = pColor[i];

                if (pShape[i] == 1) {
                    particlePaint.setStyle(Paint.Style.STROKE);
                    particlePaint.setColor(col);
                    particlePaint.setStrokeWidth(Math.max(1.2f, size[i] * (0.42f + 0.58f * fade)));
                    particlePaint.setAlpha(a255);
                    float tailScale = 0.055f;
                    canvas.drawLine(px[i], py[i], px[i] - vx[i] * tailScale, py[i] - vy[i] * tailScale, particlePaint);
                } else if (pShape[i] == 2) {
                    float r = size[i] * (0.8f + 0.65f * fade);
                    particlePaint.setStyle(Paint.Style.FILL);
                    particlePaint.setColor(col);
                    particlePaint.setAlpha(a255);
                    starPath.rewind();
                    starPath.moveTo(px[i], py[i] - r);
                    starPath.lineTo(px[i] + r * 0.28f, py[i] - r * 0.28f);
                    starPath.lineTo(px[i] + r, py[i]);
                    starPath.lineTo(px[i] + r * 0.28f, py[i] + r * 0.28f);
                    starPath.lineTo(px[i], py[i] + r);
                    starPath.lineTo(px[i] - r * 0.28f, py[i] + r * 0.28f);
                    starPath.lineTo(px[i] - r, py[i]);
                    starPath.lineTo(px[i] - r * 0.28f, py[i] - r * 0.28f);
                    starPath.close();
                    canvas.drawPath(starPath, particlePaint);
                } else {
                    float r = size[i] * (0.45f + 0.55f * fade);
                    particlePaint.setStyle(Paint.Style.FILL);
                    particlePaint.setColor(col);
                    particlePaint.setAlpha(Math.round(a255 * 0.26f));
                    canvas.drawCircle(px[i], py[i], r * 2.1f, particlePaint);
                    particlePaint.setAlpha(a255);
                    canvas.drawCircle(px[i], py[i], r, particlePaint);
                }
            }

            // 5. Center frosted glass 2027 emblem pill
            float pillW = Math.min(w - dp(44), dp(178));
            float pillH = dp(76);
            float cx = w * 0.5f;
            float cy = h * 0.55f;
            pillRect.set(cx - pillW * 0.5f, cy - pillH * 0.5f, cx + pillW * 0.5f, cy + pillH * 0.5f);
            pillFillPaint.setColor(0x36141b36);
            canvas.drawRoundRect(pillRect, dp(22), dp(22), pillFillPaint);
            pillStrokePaint.setColor(0x48ffffff);
            canvas.drawRoundRect(pillRect, dp(22), dp(22), pillStrokePaint);

            canvas.drawText(String.valueOf(year), cx, cy + dp(4), yearPaint);
            canvas.drawText("LIQUID GLASS", cx, cy + dp(23), subPaint);

            // Outer glass bezel highlight
            canvas.drawRoundRect(bounds, dp(20), dp(20), borderPaint);
            canvas.restoreToCount(save);

            if (running && animated && hasWindowFocus() && getVisibility() == VISIBLE) {
                postInvalidateOnAnimation();
            }
        }

        private void stepPhysics(float dt, float d) {
            float drag = (float) Math.pow(0.24, dt);
            float gravity = 92f * d;
            for (int i = 0; i < MAX_PARTICLES; i++) {
                if (age[i] <= 0f || age[i] >= life[i]) continue;
                age[i] += dt;
                vx[i] *= drag;
                vy[i] = vy[i] * drag + gravity * dt;
                px[i] += vx[i] * dt;
                py[i] += vy[i] * dt;
            }
            for (int i = 0; i < MAX_RINGS; i++) {
                if (rAge[i] > 0f && rAge[i] < 0.65f) {
                    rAge[i] += dt;
                }
            }
        }
    }

    /** Live rounded thumbnail preview inside the Custom Wallpaper card showing blur + readability veil. */
    private final class WallpaperThumb extends View {
        private final FlowRenderer thumbRenderer = new FlowRenderer();
        private final Path clip = new Path();
        private final RectF rect = new RectF();
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint badgePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        WallpaperThumb() {
            super(MainActivity.this);
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        }

        @Override protected void onDraw(Canvas canvas) {
            int w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            int save = canvas.save();
            rect.set(0, 0, w, h);
            clip.rewind();
            clip.addRoundRect(rect, dp(16), dp(16), Path.Direction.CW);
            canvas.clipPath(clip);
            int base = wallpaperEditDark ? 0xff1b1d24 : 0xfff8f9fc;
            thumbRenderer.drawAt(canvas, w, h, base, base, true, 55, 70, SystemClock.uptimeMillis());
            textPaint.setColor(wallpaperEditDark ? 0xfff2f3f7 : 0xff1b1d24);
            textPaint.setTextSize(dp(13));
            canvas.drawText(t("wallpaper_preview_hint"), w * 0.5f, h * 0.5f + dp(5), textPaint);
            badgePaint.setStyle(Paint.Style.STROKE);
            badgePaint.setStrokeWidth(dp(1));
            badgePaint.setColor(dark ? 0x33ffffff : 0x22000000);
            canvas.drawRoundRect(rect, dp(16), dp(16), badgePaint);
            canvas.restoreToCount(save);
        }
    }

    private Vibrator resolveVibrator() {
        if (vibratorResolved) return vibrator;
        vibratorResolved = true;
        try {
            Vibrator v = null;
            if (Build.VERSION.SDK_INT >= 31) {
                VibratorManager vm = (VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                if (vm != null) v = vm.getDefaultVibrator();
            } else {
                v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            }
            if (v != null && v.hasVibrator()) {
                vibrator = v;
                if (Build.VERSION.SDK_INT >= 30) {
                    boolean[] caps = v.arePrimitivesSupported(
                            VibrationEffect.Composition.PRIMITIVE_TICK,
                            VibrationEffect.Composition.PRIMITIVE_CLICK);
                    if (caps != null && caps.length >= 2) {
                        primitiveTickSupported = caps[0];
                        primitiveClickSupported = caps[1];
                    }
                }
            }
        } catch (Throwable ignored) {
            vibrator = null;
        }
        return vibrator;
    }

    /** Crisp linear-motor haptic pulse: strong=false for slider ticks, strong=true for detents/edges/switches. */
    private void vibrateTactile(View source, boolean strong) {
        Vibrator v = resolveVibrator();
        if (v != null) {
            try {
                if (Build.VERSION.SDK_INT >= 30 && ((strong && primitiveClickSupported) || (!strong && primitiveTickSupported))) {
                    VibrationEffect effect = VibrationEffect.startComposition()
                            .addPrimitive(strong ? VibrationEffect.Composition.PRIMITIVE_CLICK
                                            : VibrationEffect.Composition.PRIMITIVE_TICK,
                                    strong ? 1.0f : 0.85f)
                            .compose();
                    v.vibrate(effect);
                    return;
                }
                if (Build.VERSION.SDK_INT >= 26) {
                    v.vibrate(VibrationEffect.createOneShot(strong ? 22L : 14L, strong ? 240 : 175));
                    return;
                }
            } catch (Throwable ignored) {
            }
        }
        if (source != null) {
            source.performHapticFeedback(
                    strong ? HapticFeedbackConstants.VIRTUAL_KEY : HapticFeedbackConstants.KEYBOARD_TAP,
                    HapticFeedbackConstants.FLAG_IGNORE_VIEW_SETTING);
        }
    }

    /** Pure-Java HyperOS / Miuix spring-animated pill switch with subtle press stretch. */
    private final class MiuixSwitch extends View {
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF trackRect = new RectF();
        private final RectF thumbRect = new RectF();
        private boolean checked;
        private boolean pressed;
        private float progress;
        private ValueAnimator anim;
        private SwitchListener listener;

        MiuixSwitch() {
            super(MainActivity.this);
            setClickable(true);
            setFocusable(true);
            setHapticFeedbackEnabled(true);
            thumbPaint.setColor(0xffffffff);
            shadowPaint.setColor(dark ? 0x38000000 : 0x22000000);
        }

        void setOnCheckedChangeListener(SwitchListener listener) {
            this.listener = listener;
        }

        void setChecked(boolean value, boolean animate) {
            if (checked == value && anim == null) {
                progress = value ? 1f : 0f;
                invalidate();
                return;
            }
            checked = value;
            if (anim != null) {
                anim.cancel();
                anim = null;
            }
            float target = value ? 1f : 0f;
            if (!animate || !animationsAllowed()) {
                progress = target;
                invalidate();
                return;
            }
            anim = ValueAnimator.ofFloat(progress, target);
            anim.setDuration(240);
            anim.setInterpolator(new OvershootInterpolator(0.9f));
            anim.addUpdateListener(v -> {
                progress = (Float) v.getAnimatedValue();
                invalidate();
            });
            anim.addListener(new AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(Animator a) {
                    if (anim == a) {
                        anim = null;
                        progress = checked ? 1f : 0f;
                        invalidate();
                    }
                }
            });
            anim.start();
        }

        void toggle() {
            setChecked(!checked, true);
            vibrateTactile(this, true);
            if (listener != null) listener.onCheckedChanged(checked);
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                pressed = true;
                invalidate();
                return true;
            } else if (action == MotionEvent.ACTION_UP) {
                boolean inside = event.getX() >= -dp(8) && event.getX() <= getWidth() + dp(8)
                        && event.getY() >= -dp(8) && event.getY() <= getHeight() + dp(8);
                pressed = false;
                if (inside) {
                    toggle();
                    performClick();
                } else {
                    invalidate();
                }
                return true;
            } else if (action == MotionEvent.ACTION_CANCEL) {
                pressed = false;
                invalidate();
                return true;
            }
            return super.onTouchEvent(event);
        }

        @Override public boolean performClick() {
            return super.performClick();
        }

        @Override protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float clamped = Math.max(0f, Math.min(1f, progress));
            int offTrack = dark ? 0xff3a3a3f : 0xffe2e2e7;
            trackPaint.setColor(blendColor(offTrack, accent, clamped));
            float r = h * 0.5f;
            trackRect.set(0f, 0f, w, h);
            canvas.drawRoundRect(trackRect, r, r, trackPaint);

            float pad = dp(3);
            float baseSize = h - pad * 2f;
            float stretch = pressed ? dp(4) : 0f;
            float thumbW = baseSize + stretch;
            float travel = Math.max(0f, w - pad * 2f - thumbW);
            float left = pad + travel * Math.max(-0.04f, Math.min(1.04f, progress));
            left = Math.max(pad, Math.min(w - pad - thumbW, left));
            float thumbR = baseSize * 0.5f;
            thumbRect.set(left, pad + dp(1), left + thumbW, pad + baseSize + dp(1));
            canvas.drawRoundRect(thumbRect, thumbR, thumbR, shadowPaint);
            thumbRect.set(left, pad, left + thumbW, pad + baseSize);
            canvas.drawRoundRect(thumbRect, thumbR, thumbR, thumbPaint);
        }
    }

    private interface SwitchListener {
        void onCheckedChanged(boolean checked);
    }

    private interface SliderListener {
        void onValueChanged(int value, boolean fromUser);
        void onRelease(int finalValue);
    }

    /** Pure-Java HyperOS / Miuix chunky capsule slider with continuous tactile step & detent haptics. */
    private final class MiuixSlider extends View {
        private static final int HAPTIC_SEGMENT_TICK = 26;
        private static final int HAPTIC_SEGMENT_FREQUENT_TICK = 27;

        private final int min;
        private final int max;
        private final int defaultValue;
        private final int hapticStep;
        private int value;
        private int lastHapticValue;
        private long lastHapticTime;
        private boolean dragging;
        private float downX, downY;
        private final int touchSlop;
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint capDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF trackRect = new RectF();
        private final RectF fillRect = new RectF();
        private final Path trackClip = new Path();
        private SliderListener listener;

        MiuixSlider(int min, int max, int initial, int defaultValue) {
            super(MainActivity.this);
            this.min = min;
            this.max = Math.max(min + 1, max);
            this.value = Palette.clamp(initial, this.min, this.max);
            this.defaultValue = Palette.clamp(defaultValue, this.min, this.max);
            this.hapticStep = (this.max - this.min) > 50 ? 2 : 1;
            this.lastHapticValue = this.value;
            this.touchSlop = ViewConfiguration.get(MainActivity.this).getScaledTouchSlop();
            setFocusable(true);
            setHapticFeedbackEnabled(true);
        }

        void setListener(SliderListener listener) {
            this.listener = listener;
        }

        private void emitHaptic(boolean strong) {
            vibrateTactile(this, strong);
            lastHapticTime = SystemClock.uptimeMillis();
        }

        private void updateFromX(float x, boolean tapJump) {
            float w = Math.max(1f, getWidth());
            float frac = Math.max(0f, Math.min(1f, x / w));
            int next = Palette.clamp(min + Math.round(frac * (max - min)), min, max);
            if (next != value) {
                int prev = value;
                value = next;
                boolean hitEdge = (next == min || next == max) && (prev != min && prev != max);
                boolean hitDefault = next == defaultValue && prev != defaultValue
                        && defaultValue != min && defaultValue != max;
                long now = SystemClock.uptimeMillis();
                if (hitEdge || hitDefault) {
                    lastHapticValue = next;
                    emitHaptic(true);
                } else if (tapJump || (Math.abs(next - lastHapticValue) >= hapticStep && now - lastHapticTime >= 22L)) {
                    lastHapticValue = next;
                    emitHaptic(false);
                }
                invalidate();
                if (listener != null) listener.onValueChanged(value, true);
            }
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                downX = event.getX();
                downY = event.getY();
                dragging = false;
                lastHapticValue = value;
                invalidate();
                return true;
            } else if (action == MotionEvent.ACTION_MOVE) {
                if (dragging) {
                    updateFromX(event.getX(), false);
                    return true;
                }
                float dx = Math.abs(event.getX() - downX);
                float dy = Math.abs(event.getY() - downY);
                if (dx > touchSlop * 0.5f && dx >= dy) {
                    dragging = true;
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    updateFromX(event.getX(), false);
                    return true;
                }
            } else if (action == MotionEvent.ACTION_UP) {
                if (dragging) {
                    dragging = false;
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                    invalidate();
                    if (listener != null) listener.onRelease(value);
                } else if (Math.abs(event.getX() - downX) <= touchSlop
                        && Math.abs(event.getY() - downY) <= touchSlop) {
                    updateFromX(event.getX(), true);
                    performClick();
                    if (listener != null) listener.onRelease(value);
                }
                return true;
            } else if (action == MotionEvent.ACTION_CANCEL) {
                if (dragging) {
                    dragging = false;
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                    invalidate();
                    if (listener != null) listener.onRelease(value);
                }
                return true;
            }
            return super.onTouchEvent(event);
        }

        @Override public boolean performClick() {
            return super.performClick();
        }

        @Override protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float pillH = Math.min(h, dp(dragging ? 28 : 26));
            float top = (h - pillH) * 0.5f;
            float r = pillH * 0.5f;
            trackRect.set(0f, top, w, top + pillH);
            trackPaint.setColor(dark ? 0xff2c2c2e : 0xffeaeaf0);
            canvas.drawRoundRect(trackRect, r, r, trackPaint);

            float frac = (value - min) / (float) (max - min);
            if (frac > 0f) {
                int saved = canvas.save();
                try {
                    trackClip.rewind();
                    trackClip.addRoundRect(trackRect, r, r, Path.Direction.CW);
                    canvas.clipPath(trackClip);
                    fillPaint.setColor(dragging ? accentPressed : accent);
                    float fillW = Math.max(pillH * 0.45f, w * frac);
                    fillRect.set(0f, top, fillW, top + pillH);
                    canvas.drawRoundRect(fillRect, r, r, fillPaint);
                    if (fillW >= pillH * 0.9f) {
                        capDotPaint.setColor(0x58ffffff);
                        float dotX = fillW - pillH * 0.42f;
                        float dotR = dp(2);
                        canvas.drawCircle(dotX, top + r, dotR, capDotPaint);
                    }
                } finally {
                    canvas.restoreToCount(saved);
                }
            }
        }
    }

    private android.graphics.Bitmap loadBrandIcon() {
        if (brandIconLoaded) return brandIconBitmap;
        brandIconLoaded = true;
        try {
            int resId = getResources().getIdentifier("ic_flow_brand", "mipmap", getPackageName());
            if (resId != 0) {
                brandIconBitmap = android.graphics.BitmapFactory.decodeResource(getResources(), resId);
            }
        } catch (Throwable ignored) {
            brandIconBitmap = null;
        }
        return brandIconBitmap;
    }

    /** Crisp rounded brand emblem showing the real app icon with subtle glass border. */
    private final class HeroAppIcon extends View {
        private final int cornerDp;
        private final Paint bmpPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
        private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fallbackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final Path clip = new Path();

        HeroAppIcon(int cornerDp) {
            super(MainActivity.this);
            this.cornerDp = cornerDp;
            rimPaint.setStyle(Paint.Style.STROKE);
            rimPaint.setColor(dark ? 0x28ffffff : 0x18000000);
            fallbackPaint.setColor(dark ? 0xff222226 : 0xfff8f9fc);
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        @Override protected void onDraw(Canvas canvas) {
            float w = getWidth(), h = getHeight();
            if (w <= 0 || h <= 0) return;
            float r = dp(cornerDp);
            rect.set(0f, 0f, w, h);
            int saved = canvas.save();
            clip.rewind();
            clip.addRoundRect(rect, r, r, Path.Direction.CW);
            canvas.clipPath(clip);
            android.graphics.Bitmap bmp = loadBrandIcon();
            if (bmp != null && !bmp.isRecycled()) {
                canvas.drawBitmap(bmp, null, rect, bmpPaint);
            } else {
                canvas.drawRoundRect(rect, r, r, fallbackPaint);
            }
            rimPaint.setStrokeWidth(Math.max(1.2f, dp(1)));
            rect.inset(rimPaint.getStrokeWidth() * 0.5f, rimPaint.getStrokeWidth() * 0.5f);
            canvas.drawRoundRect(rect, r, r, rimPaint);
            canvas.restoreToCount(saved);
        }
    }

    /** Small monochrome line icons, drawn at any density without a font dependency. */
    private final class Icon extends View {
        private String kind;
        private final Paint paint = new Paint(3);
        private final Path path = new Path();

        Icon(String kind, int color) {
            this(kind, color, 1.8f);
        }

        Icon(String kind, int color, float strokeWidth) {
            super(MainActivity.this);
            this.kind = kind;
            paint.setColor(color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(strokeWidth);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        void color(int color) { paint.setColor(color); invalidate(); }

        void setKind(String nextKind, int color) {
            this.kind = nextKind;
            paint.setColor(color);
            invalidate();
        }
        private void segment(Canvas c, float x, float y, float a, float b) { c.drawLine(x, y, a, b, paint); }

        @Override protected void onDraw(Canvas canvas) {
            int saved = canvas.save();
            float size = Math.min(getWidth() - getPaddingLeft() - getPaddingRight(), getHeight() - getPaddingTop() - getPaddingBottom());
            canvas.translate((getWidth() - size) / 2f, (getHeight() - size) / 2f);
            canvas.scale(size / 24f, size / 24f);
            path.reset();
            if (kind.equals("home")) {
                path.moveTo(3, 10); path.lineTo(12, 3); path.lineTo(21, 10); path.lineTo(21, 20);
                path.lineTo(15, 20); path.lineTo(15, 14); path.lineTo(9, 14); path.lineTo(9, 20); path.lineTo(3, 20);
                path.close(); canvas.drawPath(path, paint);
            } else if (kind.equals("sliders")) {
                segment(canvas, 5, 3, 5, 21); segment(canvas, 12, 3, 12, 21); segment(canvas, 19, 3, 19, 21);
                canvas.drawCircle(5, 8, 2.2f, paint); canvas.drawCircle(12, 16, 2.2f, paint); canvas.drawCircle(19, 9, 2.2f, paint);
            } else if (kind.equals("info")) {
                canvas.drawCircle(12, 12, 9, paint); segment(canvas, 12, 11, 12, 17); canvas.drawCircle(12, 7.5f, 0.5f, paint);
            } else if (kind.equals("plus")) {
                segment(canvas, 5, 12, 19, 12); segment(canvas, 12, 5, 12, 19);
            } else if (kind.equals("menu")) {
                segment(canvas, 4, 8, 20, 8); segment(canvas, 4, 15, 15, 15);
            } else if (kind.equals("wave")) {
                segment(canvas, 4, 10, 4, 14); segment(canvas, 8, 6, 8, 18); segment(canvas, 12, 3, 12, 21);
                segment(canvas, 16, 7, 16, 17); segment(canvas, 20, 10, 20, 14);
            } else if (kind.equals("flow")) {
                path.moveTo(2, 8); path.cubicTo(8, -1, 16, 17, 22, 8); canvas.drawPath(path, paint);
                path.reset(); path.moveTo(2, 16); path.cubicTo(8, 7, 16, 25, 22, 16); canvas.drawPath(path, paint);
            } else if (kind.equals("glass")) {
                canvas.drawRoundRect(new RectF(3, 3, 21, 21), 5, 5, paint);
                segment(canvas, 8, 15, 15, 8); segment(canvas, 12, 17, 17, 12);
            } else if (kind.equals("keyboard")) {
                canvas.drawRoundRect(new RectF(2, 5, 22, 19), 3, 3, paint);
                for (int r = 0; r < 2; r++) for (int col = 0; col < 4; col++) segment(canvas, 6 + col * 4, 9 + r * 4, 6.5f + col * 4, 9 + r * 4);
                segment(canvas, 8, 16, 16, 16);
            } else if (kind.equals("shade")) {
                canvas.drawRoundRect(new RectF(4, 3, 20, 21), 4, 4, paint);
                segment(canvas, 7, 8, 17, 8); segment(canvas, 8, 12, 16, 12); segment(canvas, 9, 16, 15, 16);
            } else if (kind.equals("speed")) {
                canvas.drawArc(new RectF(3, 4, 21, 22), 180, 180, false, paint);
                segment(canvas, 12, 13, 17, 8); segment(canvas, 3, 14, 3, 16); segment(canvas, 21, 14, 21, 16);
            } else if (kind.equals("spark")) {
                path.moveTo(12, 2); path.lineTo(15, 9); path.lineTo(22, 12); path.lineTo(15, 15);
                path.lineTo(12, 22); path.lineTo(9, 15); path.lineTo(2, 12); path.lineTo(9, 9);
                path.close(); canvas.drawPath(path, paint);
            } else if (kind.equals("palette")) {
                canvas.drawArc(new RectF(3, 3, 21, 21), 40, 300, false, paint);
                path.moveTo(18.5f, 16.5f); path.cubicTo(16, 15.5f, 15, 17, 15.5f, 19.2f);
                canvas.drawPath(path, paint);
                canvas.drawCircle(8.5f, 10f, 1.1f, paint);
                canvas.drawCircle(12f, 7.5f, 1.1f, paint);
                canvas.drawCircle(15.5f, 10f, 1.1f, paint);
                canvas.drawCircle(8.5f, 14.5f, 1.1f, paint);
            } else if (kind.equals("droplet")) {
                path.moveTo(12, 3); path.cubicTo(12, 3, 5.5f, 10.5f, 5.5f, 14.8f);
                path.cubicTo(5.5f, 18.4f, 8.4f, 21, 12, 21);
                path.cubicTo(15.6f, 21, 18.5f, 18.4f, 18.5f, 14.8f);
                path.cubicTo(18.5f, 10.5f, 12, 3, 12, 3); path.close();
                canvas.drawPath(path, paint);
            } else if (kind.equals("image")) {
                canvas.drawRoundRect(new RectF(3, 4, 21, 20), 3.5f, 3.5f, paint);
                canvas.drawCircle(8.5f, 9.5f, 1.5f, paint);
                path.moveTo(4.5f, 18); path.lineTo(10, 12.5f); path.lineTo(13.5f, 16);
                path.lineTo(16.5f, 13); path.lineTo(19.5f, 17.5f);
                canvas.drawPath(path, paint);
            } else if (kind.equals("trash")) {
                segment(canvas, 4, 6.5f, 20, 6.5f);
                segment(canvas, 9, 4, 15, 4);
                path.moveTo(6.5f, 6.5f); path.lineTo(7.5f, 20); path.lineTo(16.5f, 20); path.lineTo(17.5f, 6.5f);
                canvas.drawPath(path, paint);
                segment(canvas, 10, 10.5f, 10, 16.5f); segment(canvas, 14, 10.5f, 14, 16.5f);
            } else if (kind.equals("blur")) {
                canvas.drawCircle(12, 12, 8.5f, paint);
                canvas.drawCircle(12, 12, 4.5f, paint);
                canvas.drawCircle(12, 12, 1.2f, paint);
            } else if (kind.equals("contrast")) {
                canvas.drawCircle(12, 12, 8.5f, paint);
                segment(canvas, 12, 3.5f, 12, 20.5f);
                segment(canvas, 12, 8, 17, 8); segment(canvas, 12, 12, 18.5f, 12); segment(canvas, 12, 16, 17, 16);
            } else if (kind.equals("diamond")) {
                path.moveTo(6, 5); path.lineTo(18, 5); path.lineTo(21, 10);
                path.lineTo(12, 20); path.lineTo(3, 10); path.close();
                canvas.drawPath(path, paint);
                segment(canvas, 3, 10, 21, 10);
            } else if (kind.equals("crystal")) {
                path.moveTo(12, 2.5f); path.lineTo(19.5f, 7); path.lineTo(19.5f, 17);
                path.lineTo(12, 21.5f); path.lineTo(4.5f, 17); path.lineTo(4.5f, 7); path.close();
                canvas.drawPath(path, paint);
            } else if (kind.equals("prism")) {
                path.moveTo(12, 3.5f); path.lineTo(20.5f, 19.5f); path.lineTo(3.5f, 19.5f); path.close();
                canvas.drawPath(path, paint);
                segment(canvas, 12, 3.5f, 12, 19.5f);
            } else if (kind.equals("mist")) {
                path.moveTo(6, 15); path.cubicTo(3.5f, 15, 3, 11.5f, 5.5f, 10.5f);
                path.cubicTo(6.5f, 7, 11.5f, 6, 14, 8.5f);
                path.cubicTo(17.5f, 8, 20.5f, 10.5f, 19.5f, 14);
                path.cubicTo(19, 15, 17.5f, 15, 16, 15); path.lineTo(6, 15);
                canvas.drawPath(path, paint);
                segment(canvas, 5, 18.5f, 19, 18.5f);
            } else if (kind.equals("opacity")) {
                canvas.drawCircle(9.5f, 12, 5.8f, paint);
                canvas.drawCircle(14.5f, 12, 5.8f, paint);
            } else if (kind.equals("lens")) {
                canvas.drawCircle(12, 12, 8.5f, paint);
                path.moveTo(8, 8); path.cubicTo(10, 6.5f, 14, 6.5f, 16, 8);
                canvas.drawPath(path, paint);
                path.reset(); path.moveTo(8, 16); path.cubicTo(10, 17.5f, 14, 17.5f, 16, 16);
                canvas.drawPath(path, paint);
            } else if (kind.equals("rainbow")) {
                canvas.drawArc(new RectF(3, 7, 21, 25), 180, 180, false, paint);
                canvas.drawArc(new RectF(6.5f, 10.5f, 17.5f, 21.5f), 180, 180, false, paint);
                canvas.drawArc(new RectF(10, 14, 14, 18), 180, 180, false, paint);
            } else if (kind.equals("bubble")) {
                path.moveTo(4, 6.5f); path.cubicTo(4, 4.8f, 5.5f, 4, 7.5f, 4);
                path.lineTo(16.5f, 4); path.cubicTo(18.5f, 4, 20, 4.8f, 20, 6.5f);
                path.lineTo(20, 14.5f); path.cubicTo(20, 16.2f, 18.5f, 17, 16.5f, 17);
                path.lineTo(10, 17); path.lineTo(5.5f, 20.5f); path.lineTo(6, 17);
                path.cubicTo(4.8f, 16.7f, 4, 15.8f, 4, 14.5f); path.close();
                canvas.drawPath(path, paint);
            } else if (kind.equals("code")) {
                path.moveTo(8.5f, 7); path.lineTo(3.5f, 12); path.lineTo(8.5f, 17);
                canvas.drawPath(path, paint);
                path.reset(); path.moveTo(15.5f, 7); path.lineTo(20.5f, 12); path.lineTo(15.5f, 17);
                canvas.drawPath(path, paint);
                segment(canvas, 13.5f, 5.5f, 10.5f, 18.5f);
            } else if (kind.equals("ai_rim")) {
                canvas.drawRoundRect(new RectF(3, 6.5f, 21, 17.5f), 5.5f, 5.5f, paint);
                segment(canvas, 12, 9.2f, 12, 14.8f); segment(canvas, 9.2f, 12, 14.8f, 12);
            } else if (kind.equals("bolt")) {
                path.moveTo(13, 2.5f); path.lineTo(5.5f, 13); path.lineTo(11.5f, 13);
                path.lineTo(10.5f, 21.5f); path.lineTo(18.5f, 11); path.lineTo(12.5f, 11); path.close();
                canvas.drawPath(path, paint);
            } else if (kind.equals("gyro")) {
                canvas.drawCircle(12, 12, 8.5f, paint);
                canvas.drawOval(new RectF(3.5f, 8.5f, 20.5f, 15.5f), paint);
                canvas.drawCircle(12, 12, 1.5f, paint);
            } else if (kind.equals("export_clip")) {
                path.moveTo(5, 14); path.lineTo(5, 19.5f); path.lineTo(19, 19.5f); path.lineTo(19, 14);
                canvas.drawPath(path, paint);
                segment(canvas, 12, 14.5f, 12, 4.5f);
                path.reset(); path.moveTo(8, 8.5f); path.lineTo(12, 4.5f); path.lineTo(16, 8.5f);
                canvas.drawPath(path, paint);
            } else if (kind.equals("import_clip")) {
                path.moveTo(5, 14); path.lineTo(5, 19.5f); path.lineTo(19, 19.5f); path.lineTo(19, 14);
                canvas.drawPath(path, paint);
                segment(canvas, 12, 4.5f, 12, 14.5f);
                path.reset(); path.moveTo(8, 10.5f); path.lineTo(12, 14.5f); path.lineTo(16, 10.5f);
                canvas.drawPath(path, paint);
            } else if (kind.equals("shield")) {
                path.moveTo(12, 3); path.lineTo(19.5f, 6); path.lineTo(19.5f, 12);
                path.cubicTo(19.5f, 16.5f, 16, 19.5f, 12, 21);
                path.cubicTo(8, 19.5f, 4.5f, 16.5f, 4.5f, 12); path.lineTo(4.5f, 6); path.close();
                canvas.drawPath(path, paint);
            } else if (kind.equals("check_circle")) {
                canvas.drawCircle(12, 12, 8.5f, paint);
                path.moveTo(8, 12.2f); path.lineTo(10.8f, 15); path.lineTo(16.2f, 9.2f);
                canvas.drawPath(path, paint);
            } else if (kind.equals("refresh")) {
                canvas.drawArc(new RectF(4, 4, 20, 20), 30, 285, false, paint);
                path.moveTo(17.5f, 4.5f); path.lineTo(19.5f, 9.5f); path.lineTo(14.5f, 9.2f);
                canvas.drawPath(path, paint);
            } else if (kind.equals("bug")) {
                canvas.drawRoundRect(new RectF(7.5f, 7.5f, 16.5f, 19), 4.5f, 4.5f, paint);
                segment(canvas, 9.5f, 5, 14.5f, 5);
                segment(canvas, 4, 11, 7.5f, 11); segment(canvas, 16.5f, 11, 20, 11);
                segment(canvas, 4.5f, 15.5f, 7.5f, 15.5f); segment(canvas, 16.5f, 15.5f, 19.5f, 15.5f);
            } else if (kind.equals("heart")) {
                path.moveTo(12, 20);
                path.cubicTo(5, 15, 3.5f, 10.5f, 5.2f, 7.2f);
                path.cubicTo(6.8f, 4.2f, 10.4f, 4.5f, 12, 7.2f);
                path.cubicTo(13.6f, 4.5f, 17.2f, 4.2f, 18.8f, 7.2f);
                path.cubicTo(20.5f, 10.5f, 19, 15, 12, 20); path.close();
                canvas.drawPath(path, paint);
            } else if (kind.equals("tag")) {
                path.moveTo(4, 12); path.lineTo(12.5f, 3.5f); path.lineTo(20, 3.5f);
                path.lineTo(20, 11); path.lineTo(11.5f, 19.5f); path.close();
                canvas.drawPath(path, paint);
                canvas.drawCircle(16, 7.5f, 1.1f, paint);
            } else if (kind.equals("phone")) {
                canvas.drawRoundRect(new RectF(6.5f, 3, 17.5f, 21), 2.5f, 2.5f, paint);
                segment(canvas, 10.5f, 18, 13.5f, 18);
            } else if (kind.equals("cpu")) {
                canvas.drawRoundRect(new RectF(7, 7, 17, 17), 2, 2, paint);
                segment(canvas, 10, 3.5f, 10, 7); segment(canvas, 14, 3.5f, 14, 7);
                segment(canvas, 10, 17, 10, 20.5f); segment(canvas, 14, 17, 14, 20.5f);
                segment(canvas, 3.5f, 10, 7, 10); segment(canvas, 3.5f, 14, 7, 14);
                segment(canvas, 17, 10, 20.5f, 10); segment(canvas, 17, 14, 20.5f, 14);
            } else if (kind.equals("layers")) {
                path.moveTo(12, 4); path.lineTo(20.5f, 8.5f); path.lineTo(12, 13); path.lineTo(3.5f, 8.5f); path.close();
                canvas.drawPath(path, paint);
                path.reset(); path.moveTo(3.5f, 12.5f); path.lineTo(12, 17); path.lineTo(20.5f, 12.5f);
                canvas.drawPath(path, paint);
                path.reset(); path.moveTo(3.5f, 16.5f); path.lineTo(12, 21); path.lineTo(20.5f, 16.5f);
                canvas.drawPath(path, paint);
            } else if (kind.equals("grid4")) {
                canvas.drawRoundRect(new RectF(4, 4, 10.5f, 10.5f), 2.2f, 2.2f, paint);
                canvas.drawRoundRect(new RectF(13.5f, 4, 20, 10.5f), 2.2f, 2.2f, paint);
                canvas.drawRoundRect(new RectF(4, 13.5f, 10.5f, 20), 2.2f, 2.2f, paint);
                canvas.drawRoundRect(new RectF(13.5f, 13.5f, 20, 20), 2.2f, 2.2f, paint);
            } else if (kind.equals("github")) {
                Paint.Style prevStyle = paint.getStyle();
                paint.setStyle(Paint.Style.FILL);
                path.moveTo(12.000f, 2.000f);
                path.cubicTo(6.477f, 2.000f, 2.000f, 6.484f, 2.000f, 12.017f);
                path.cubicTo(2.000f, 16.442f, 4.865f, 20.197f, 8.839f, 21.521f);
                path.cubicTo(9.339f, 21.613f, 9.521f, 21.304f, 9.521f, 21.038f);
                path.cubicTo(9.521f, 20.801f, 9.513f, 20.170f, 9.508f, 19.335f);
                path.cubicTo(6.726f, 19.940f, 6.139f, 17.992f, 6.139f, 17.992f);
                path.cubicTo(5.685f, 16.834f, 5.029f, 16.526f, 5.029f, 16.526f);
                path.cubicTo(4.121f, 15.906f, 5.098f, 15.918f, 5.098f, 15.918f);
                path.cubicTo(6.101f, 15.988f, 6.628f, 16.950f, 6.628f, 16.950f);
                path.cubicTo(7.520f, 18.480f, 8.969f, 18.038f, 9.538f, 17.782f);
                path.cubicTo(9.630f, 17.135f, 9.888f, 16.694f, 10.174f, 16.444f);
                path.cubicTo(7.954f, 16.191f, 5.619f, 15.331f, 5.619f, 11.493f);
                path.cubicTo(5.619f, 10.400f, 6.009f, 9.505f, 6.648f, 8.805f);
                path.cubicTo(6.545f, 8.552f, 6.202f, 7.533f, 6.746f, 6.155f);
                path.cubicTo(6.746f, 6.155f, 7.586f, 5.885f, 9.496f, 7.181f);
                path.cubicTo(10.294f, 6.959f, 11.148f, 6.848f, 11.998f, 6.844f);
                path.cubicTo(12.848f, 6.848f, 13.703f, 6.959f, 14.502f, 7.181f);
                path.cubicTo(16.411f, 5.885f, 17.249f, 6.154f, 17.249f, 6.154f);
                path.cubicTo(17.795f, 7.533f, 17.451f, 8.552f, 17.349f, 8.805f);
                path.cubicTo(17.989f, 9.505f, 18.377f, 10.400f, 18.377f, 11.493f);
                path.cubicTo(18.377f, 15.341f, 16.038f, 16.188f, 13.811f, 16.436f);
                path.cubicTo(14.170f, 16.745f, 14.489f, 17.356f, 14.489f, 18.291f);
                path.cubicTo(14.489f, 19.629f, 14.477f, 20.710f, 14.477f, 21.038f);
                path.cubicTo(14.477f, 21.306f, 14.657f, 21.618f, 15.165f, 21.520f);
                path.cubicTo(19.138f, 20.193f, 22.000f, 16.440f, 22.000f, 12.017f);
                path.cubicTo(22.000f, 6.484f, 17.522f, 2.000f, 12.000f, 2.000f);
                path.close();
                canvas.drawPath(path, paint);
                paint.setStyle(prevStyle);
            } else if (kind.equals("chatgpt")) {
                // 6-fold OpenAI / ChatGPT blossom knot
                float prevW = paint.getStrokeWidth();
                paint.setStrokeWidth(1.65f);
                for (int i = 0; i < 6; i++) {
                    canvas.save();
                    canvas.rotate(i * 60f, 12f, 12f);
                    path.reset();
                    path.moveTo(12f, 9.2f);
                    path.lineTo(12f, 5.2f);
                    path.cubicTo(12f, 2.7f, 15.6f, 2.4f, 16.9f, 4.6f);
                    path.cubicTo(17.7f, 6.0f, 17.2f, 7.8f, 15.8f, 8.6f);
                    path.lineTo(14.4f, 9.4f);
                    canvas.drawPath(path, paint);
                    canvas.restore();
                }
                paint.setStrokeWidth(prevW);
            } else if (kind.equals("lsposed")) {
                // Module hexagon badge with inner core ring
                path.moveTo(12f, 2.6f);
                path.lineTo(19.9f, 7.2f);
                path.lineTo(19.9f, 16.8f);
                path.lineTo(12f, 21.4f);
                path.lineTo(4.1f, 16.8f);
                path.lineTo(4.1f, 7.2f);
                path.close();
                canvas.drawPath(path, paint);
                canvas.drawCircle(12f, 12f, 3.2f, paint);
            } else if (kind.equals("hex_blue")) {
                // Solid Miuix-style blue hexagon emblem with crisp inner white ring
                Paint.Style prevStyle = paint.getStyle();
                int prevColor = paint.getColor();
                paint.setStyle(Paint.Style.FILL);
                path.moveTo(12f, 2.2f);
                path.lineTo(20.4f, 7.1f);
                path.lineTo(20.4f, 16.9f);
                path.lineTo(12f, 21.8f);
                path.lineTo(3.6f, 16.9f);
                path.lineTo(3.6f, 7.1f);
                path.close();
                canvas.drawPath(path, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(0xffffffff);
                float prevW = paint.getStrokeWidth();
                paint.setStrokeWidth(2.1f);
                canvas.drawCircle(12f, 12f, 3.6f, paint);
                paint.setStrokeWidth(prevW);
                paint.setColor(prevColor);
                paint.setStyle(prevStyle);
            } else if (kind.equals("book")) {
                path.moveTo(4, 6);
                path.cubicTo(4, 4.8f, 6.2f, 4.5f, 8.5f, 4.8f);
                path.cubicTo(10.5f, 5.1f, 12, 6, 12, 7.2f);
                path.lineTo(12, 19.2f);
                path.cubicTo(12, 18.2f, 10.5f, 17.5f, 8.5f, 17.2f);
                path.cubicTo(6.2f, 16.9f, 4, 17.2f, 4, 18.2f);
                path.close();
                canvas.drawPath(path, paint);
                path.reset();
                path.moveTo(20, 6);
                path.cubicTo(20, 4.8f, 17.8f, 4.5f, 15.5f, 4.8f);
                path.cubicTo(13.5f, 5.1f, 12, 6, 12, 7.2f);
                path.lineTo(12, 19.2f);
                path.cubicTo(12, 18.2f, 13.5f, 17.5f, 15.5f, 17.2f);
                path.cubicTo(17.8f, 16.9f, 20, 17.2f, 20, 18.2f);
                path.close();
                canvas.drawPath(path, paint);
            } else if (kind.equals("sun")) {
                canvas.drawCircle(12f, 12f, 4.1f, paint);
                canvas.drawLine(12f, 3.2f, 12f, 5.4f, paint);
                canvas.drawLine(12f, 18.6f, 12f, 20.8f, paint);
                canvas.drawLine(3.2f, 12f, 5.4f, 12f, paint);
                canvas.drawLine(18.6f, 12f, 20.8f, 12f, paint);
                canvas.drawLine(5.8f, 5.8f, 7.3f, 7.3f, paint);
                canvas.drawLine(16.7f, 16.7f, 18.2f, 18.2f, paint);
                canvas.drawLine(18.2f, 5.8f, 16.7f, 7.3f, paint);
                canvas.drawLine(7.3f, 16.7f, 5.8f, 18.2f, paint);
            } else if (kind.equals("moon")) {
                path.moveTo(18.8f, 14.2f);
                path.cubicTo(16.6f, 15.1f, 13.8f, 14.5f, 12.1f, 12.6f);
                path.cubicTo(10.3f, 10.6f, 10.0f, 7.8f, 11.2f, 5.4f);
                path.cubicTo(7.4f, 5.8f, 4.7f, 9.2f, 5.1f, 13.1f);
                path.cubicTo(5.6f, 17.3f, 9.4f, 20.1f, 13.6f, 19.6f);
                path.cubicTo(16.1f, 19.3f, 18.1f, 17.5f, 18.8f, 14.2f);
                path.close();
                canvas.drawPath(path, paint);
            } else if (kind.equals("globe")) {
                canvas.drawCircle(12f, 12f, 8.5f, paint);
                canvas.drawLine(3.6f, 12f, 20.4f, 12f, paint);
                canvas.drawOval(new RectF(8.2f, 3.5f, 15.8f, 20.5f), paint);
            } else if (kind.equals("fork")) {
                canvas.drawCircle(7f, 6.2f, 2.1f, paint);
                canvas.drawCircle(17f, 6.2f, 2.1f, paint);
                canvas.drawCircle(12f, 17.8f, 2.1f, paint);
                path.moveTo(7f, 8.3f);
                path.cubicTo(7f, 12.2f, 12f, 11.8f, 12f, 15.7f);
                canvas.drawPath(path, paint);
                path.reset();
                path.moveTo(17f, 8.3f);
                path.cubicTo(17f, 12.2f, 12f, 11.8f, 12f, 15.7f);
                canvas.drawPath(path, paint);
            } else {
                path.moveTo(9, 6); path.lineTo(15, 12); path.lineTo(9, 18); canvas.drawPath(path, paint);
            }
            canvas.restoreToCount(saved);
        }
    }
}
