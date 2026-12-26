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
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** Module settings, diagnostics, floating Liquid Glass bottom bar, and interactive optical sandbox. */
public final class MainActivity extends Activity {
    private static final long TAB_DURATION = 320;
    private static final int REQUEST_PICK_WALLPAPER = 0x4101;
    private static final String VERSION = "2.0.1-1226";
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
    private ComposerOptics composerOptics;
    private final GravityTilt previewGravity = new GravityTilt();
    private android.graphics.Bitmap previewWallpaper;
    private android.graphics.Bitmap brandIconBitmap;
    private boolean brandIconLoaded;
    private long previewWallpaperVersion = -1L;
    private int previewWallpaperBlur = -1;
    private final AtomicBoolean previewWallpaperLoading = new AtomicBoolean();
    private Preview preview;
    private WallpaperThumb wallpaperThumb;
    private int appearanceTab = 0;
    private boolean dark;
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

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        int theme = getResources().getIdentifier(dark ? "Theme.Material.NoActionBar" : "Theme.Material.Light.NoActionBar", "style", "android");
        if (theme != 0) setTheme(theme);
        prefs = getSharedPreferences(SettingsProvider.PREFS, 0);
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

        String[] titles = {"概览", "外观", "关于"}, icons = {"home", "sliders", "info"};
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
        for (int i = 0; i < 3; i++) {
            navItems[i].setSelected(i == page);
            navItems[i].setContentDescription(new String[]{"概览", "外观", "关于"}[i] + (i == page ? "，当前页面" : ""));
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
        TextView version = label("v" + VERSION, 11, accent, true);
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

    private void overview(LinearLayout parent) {
        heading(parent, "流光背景", "让每一次对话，都有自己的色彩。", true);

        // Interactive Preview Sandbox: top segmented capsule + draggable simulated messages + bottom composer.
        FrameLayout hero = new FrameLayout(this);
        preview = new Preview();
        preview.setContentDescription("交互式液态玻璃预览沙盒");
        hero.addView(preview, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout overlay = column();
        overlay.setPadding(dp(18), dp(16), dp(18), dp(18));

        // Top simulated modern ChatGPT 1.2026 chrome (left menu + right voice circle, no obsolete Chat/Work switch)
        LinearLayout topChrome = row();
        topChrome.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout leftBtn = new FrameLayout(this);
        Icon menuGlyph = new Icon("menu", text);
        leftBtn.addView(menuGlyph, new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        preview.topLeftBtn = leftBtn;
        topChrome.addView(leftBtn, new LinearLayout.LayoutParams(dp(38), dp(38)));

        topChrome.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));

        FrameLayout rightBtn = new FrameLayout(this);
        Icon voiceGlyph = new Icon("wave", text);
        rightBtn.addView(voiceGlyph, new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        rightBtn.setContentDescription("体验 AI 思考呼吸光边");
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
        Icon plus = new Icon("plus", text);
        composer.addView(plus, new LinearLayout.LayoutParams(dp(18), dp(18)));
        TextView prompt = label("询问 ChatGPT", 13, dark ? 0xffd0d4e0 : 0xff6f7588, false);
        LinearLayout.LayoutParams promptLp = new LinearLayout.LayoutParams(0, -2, 1);
        promptLp.leftMargin = dp(12);
        prompt.setOnClickListener(v -> {
            if (preview != null) preview.triggerTypingDemo();
        });
        preview.composerPrompt = prompt;
        composer.addView(prompt, promptLp);
        Icon wave = new Icon("wave", accent);
        wave.setContentDescription("体验 AI 思考呼吸光边");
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
            Icon ic = new Icon(dockIcons[i], i == 0 ? text : muted);
            dockIconViews[i] = ic;
            slot.addView(ic, new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
            slot.setOnClickListener(v -> preview.selectDockTab(tabIdx, dockIconViews));
            mockDock.addView(slot, new LinearLayout.LayoutParams(0, dp(34), 1));
        }
        preview.mockDockView = mockDock;
        overlay.addView(mockDock, new LinearLayout.LayoutParams(-1, dp(44)));

        hero.addView(overlay, new FrameLayout.LayoutParams(-1, -2));
        overlay.measure(
                View.MeasureSpec.makeMeasureSpec(Math.min(getResources().getDisplayMetrics().widthPixels, dp(620)) - dp(24), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        parent.addView(hero, new LinearLayout.LayoutParams(-1, Math.max(dp(304), overlay.getMeasuredHeight())));
        space(parent, 8);
        TextView sandboxTip = label("上下拖动体验折射 · 点输入框试能量光标/粒子 · 点声波试呼吸光边", 11, muted, false);
        sandboxTip.setGravity(Gravity.CENTER);
        parent.addView(sandboxTip, new LinearLayout.LayoutParams(-1, -2));
        space(parent, 12);

        LinearLayout master = card(parent);
        toggle(master, "flow", BADGE_BLUE, "启用流光背景", "关闭后使用原生纯白／深色背景，液态玻璃仍独立生效", "enabled", true);
        space(parent, 12);

        restartButton = actionWithIcon(parent, "refresh", "重启 ChatGPT", this::restartChatGPT);
        updateRestartButton();
        space(parent, 8);
        TextView hint = label("有 Root 时自动强行停止并重开；无 Root 时自动跳转系统应用详情页辅助停止。", 11, muted, false);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(dp(8), 0, dp(8), 0);
        parent.addView(hint);

        section(parent, "运行诊断", "智能版本校验与自动兼容");
        LinearLayout diag = card(parent);
        hookStatusValue = statusRow(diag, "lsposed", BADGE_BLUE, "注入状态", "检测中…");
        dividerInset(diag);
        versionStatusValue = statusRow(diag, "chatgpt", BADGE_OPENAI, "版本兼容", "检测中…");
        refreshDiagnostics();

        section(parent, "当前配置速览", "点击直达调节");
        String bgModeNow = Palette.normalizeBgMode(prefs.getString(Palette.BG_MODE_KEY, Palette.BG_MODE_FLOW));
        String bgText = Palette.BG_MODE_WALLPAPER.equals(bgModeNow)
                ? (WallpaperStore.hasWallpaper(this) ? "静态壁纸" : "待选壁纸")
                : (Palette.BG_MODE_MATERIAL_YOU.equals(bgModeNow) ? "动态取色"
                        : Palette.themeLabel(prefs.getString(Palette.FLOW_THEME_KEY, Palette.THEME_AURORA)));
        String bgIcon = Palette.BG_MODE_WALLPAPER.equals(bgModeNow) ? "image"
                : (Palette.BG_MODE_MATERIAL_YOU.equals(bgModeNow) ? "droplet" : "palette");
        int bgColor = Palette.BG_MODE_WALLPAPER.equals(bgModeNow) ? BADGE_PINK
                : (Palette.BG_MODE_MATERIAL_YOU.equals(bgModeNow) ? BADGE_CYAN : BADGE_PURPLE);
        LinearLayout stats = row();
        stat(stats, "背景风格", bgText, bgIcon, bgColor, true, () -> openAppearanceTab(0));
        stats.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
        stat(stats, "面板透明", prefs.getInt(ComposerOptics.TRANSPARENCY_KEY, ComposerOptics.DEFAULT_TRANSPARENCY) + "%",
                "opacity", BADGE_BLUE, false, () -> openAppearanceTab(1));
        stats.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
        stat(stats, "彩虹色散", prefs.getInt(ComposerOptics.DISPERSION_KEY, ComposerOptics.DEFAULT_DISPERSION) + "%",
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
            versionStatusValue.setText("未安装 ChatGPT");
            versionStatusValue.setTextColor(warnColor);
            hookStatusValue.setText("等待安装目标应用");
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
            versionStatusValue.setText(installedName + " (" + installedCode + ") · 已验证完整适配");
            versionStatusValue.setTextColor(okColor);
        } else if (activeHandshake && "isomorphic".equals(compatMode) && matchedBuild > 0) {
            versionStatusValue.setText(installedName + " (" + installedCode + ") · 符号一致自动放行");
            versionStatusValue.setTextColor(okColor);
        } else if (activeHandshake && "auto".equals(compatMode)) {
            versionStatusValue.setText(installedName + " (" + installedCode + ") · 自动兼容兜底");
            versionStatusValue.setTextColor(accent);
        } else {
            versionStatusValue.setText(installedName + " (" + installedCode + ") · 未收录（将自动兼容）");
            versionStatusValue.setTextColor(warnColor);
        }

        if (activeHandshake) {
            if ("auto".equals(compatMode)) {
                hookStatusValue.setText("已激活 · 自动兼容模式（待完整适配）");
                hookStatusValue.setTextColor(accent);
            } else if ("isomorphic".equals(compatMode)) {
                hookStatusValue.setText("已激活 · 复用 " + matchedBuild + " 映射");
                hookStatusValue.setTextColor(okColor);
            } else {
                hookStatusValue.setText("已激活 · 握手正常");
                hookStatusValue.setTextColor(okColor);
            }
        } else {
            hookStatusValue.setText("待连接（重启 ChatGPT 后刷新）");
            hookStatusValue.setTextColor(muted);
        }
    }

    private void appearance(LinearLayout parent) {
        heading(parent, "外观", "背景风格、液态玻璃光学与高级偏好。", false);

        // Miuix Segmented Control sub-navigation rail
        LinearLayout subRail = row();
        subRail.setGravity(Gravity.CENTER_VERTICAL);
        subRail.setPadding(dp(4), dp(4), dp(4), dp(4));
        subRail.setBackground(round(dark ? 0xff1c1c1e : 0xffebebef, 14));
        appearanceTabPill(subRail, "palette", "背景", 0);
        subRail.addView(new View(this), new LinearLayout.LayoutParams(dp(4), 1));
        appearanceTabPill(subRail, "glass", "玻璃", 1);
        subRail.addView(new View(this), new LinearLayout.LayoutParams(dp(4), 1));
        appearanceTabPill(subRail, "bolt", "高级", 2);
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
        boolean hasWall = WallpaperStore.hasWallpaper(this);

        sectionLabel(parent, "背景模式", "palette");
        LinearLayout modeRow = row();
        modePill(modeRow, "palette", BADGE_PURPLE, "精选流光", Palette.BG_MODE_FLOW.equals(bgMode), () -> selectBgMode(Palette.BG_MODE_FLOW));
        modeRow.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
        modePill(modeRow, "droplet", BADGE_CYAN, "Material You", Palette.BG_MODE_MATERIAL_YOU.equals(bgMode), () -> selectBgMode(Palette.BG_MODE_MATERIAL_YOU));
        modeRow.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
        modePill(modeRow, "image", BADGE_PINK, "自定义壁纸", Palette.BG_MODE_WALLPAPER.equals(bgMode), () -> selectBgMode(Palette.BG_MODE_WALLPAPER));
        parent.addView(modeRow);
        space(parent, 16);

        if (Palette.BG_MODE_FLOW.equals(bgMode)) {
            sectionLabel(parent, "流光配色方案（深浅双主题自适应）", "spark");
            LinearLayout themeGrid = column();
            for (int r = 0; r < 2; r++) {
                LinearLayout tr = row();
                for (int c = 0; c < 3; c++) {
                    int idx = r * 3 + c;
                    if (c > 0) tr.addView(new View(this), new LinearLayout.LayoutParams(dp(8), 1));
                    String tid = Palette.THEME_IDS[idx];
                    themeSwatchCard(tr, tid, Palette.themeLabel(tid), tid.equals(flowTheme));
                }
                themeGrid.addView(tr);
                if (r == 0) space(themeGrid, 8);
            }
            parent.addView(themeGrid);
            space(parent, 18);

            sectionLabel(parent, "动态流光调节", "flow");
            LinearLayout flow = card(parent);
            slider(flow, "speed", BADGE_BLUE, "流动速度", "speed", 55, 1, 100, "");
            description(flow, "调节流光移动节奏，数值越大变化越快。");
            divider(flow);
            slider(flow, "droplet", BADGE_PINK, "色彩强度", "strength", 70, 0, 100, "%");
            description(flow, "设为 0% 可呈现极简原生纯色背景 + 液态玻璃。");
        } else if (Palette.BG_MODE_MATERIAL_YOU.equals(bgMode)) {
            sectionLabel(parent, "系统动态取色", "droplet");
            LinearLayout myCard = card(parent);
            LinearLayout myHead = row();
            myHead.setGravity(Gravity.CENTER_VERTICAL);
            myHead.setPadding(dp(18), dp(18), dp(18), dp(14));
            myHead.addView(colorBadge("droplet", BADGE_CYAN, 36, 10), new LinearLayout.LayoutParams(dp(36), dp(36)));
            LinearLayout myCopy = column();
            LinearLayout.LayoutParams mcLp = new LinearLayout.LayoutParams(0, -2, 1);
            mcLp.leftMargin = dp(12);
            mcLp.rightMargin = dp(8);
            myCopy.addView(label("Android 12+ 动态色板", 14, text, true));
            space(myCopy, 4);
            int[] sysAccents = Palette.readSystemAccents(this);
            myCopy.addView(label(sysAccents != null
                    ? "已同步系统壁纸主色，深浅色自动保底文字对比度"
                    : "当前系统不支持动态取色，自动回退极光蓝粉", 11, muted, false));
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
            slider(myCard, "speed", BADGE_BLUE, "流动速度", "speed", 55, 1, 100, "");
            divider(myCard);
            slider(myCard, "droplet", BADGE_PINK, "色彩强度", "strength", 70, 0, 100, "%");
        } else {
            sectionLabel(parent, "静态壁纸设置（0fps 零耗电）", "image");
            LinearLayout wallCard = card(parent);
            LinearLayout wallHead = column();
            wallHead.setPadding(dp(18), dp(18), dp(18), dp(14));
            if (hasWall) {
                wallpaperThumb = new WallpaperThumb();
                wallHead.addView(wallpaperThumb, new LinearLayout.LayoutParams(-1, dp(124)));
                space(wallHead, 12);
            }
            LinearLayout wallInfo = row();
            wallInfo.setGravity(Gravity.CENTER_VERTICAL);
            wallInfo.addView(colorBadge("image", BADGE_PINK, 36, 10), new LinearLayout.LayoutParams(dp(36), dp(36)));
            LinearLayout wallCopy = column();
            LinearLayout.LayoutParams wcLp = new LinearLayout.LayoutParams(0, -2, 1);
            wcLp.leftMargin = dp(12);
            wallCopy.addView(label(hasWall ? "自定义壁纸已启用" : "纯静态自定义壁纸", 14, text, true));
            space(wallCopy, 3);
            wallCopy.addView(label(hasWall
                    ? "零存储权限 · 自动暂停流光动画，所有玻璃实时折射此图"
                    : "无需存储权限，点击下方从系统相册挑选图片", 11, hasWall ? okColor : muted, false));
            wallInfo.addView(wallCopy, wcLp);
            wallHead.addView(wallInfo);
            space(wallHead, 14);
            LinearLayout wallActions = row();
            wallActions.addView(iconButton("image", hasWall ? "更换壁纸" : "选择壁纸图片",
                    0xffffffff, accent, accentPressed, this::launchWallpaperPicker),
                    new LinearLayout.LayoutParams(0, -2, 1));
            if (hasWall) {
                wallActions.addView(new View(this), new LinearLayout.LayoutParams(dp(10), 1));
                wallActions.addView(iconButton("trash", "清除壁纸",
                        0xffffffff, dangerColor, 0xffc82333, this::clearCustomWallpaper),
                        new LinearLayout.LayoutParams(0, -2, 1));
            }
            wallHead.addView(wallActions);
            wallCard.addView(wallHead);
            divider(wallCard);
            slider(wallCard, "blur", BADGE_CYAN, "壁纸柔焦模糊", Palette.WALLPAPER_BLUR_KEY, Palette.DEFAULT_WALLPAPER_BLUR, 0, 25, " dp");
            description(wallCard, "松手后一次性后台预模糊缓存，绘制期零高斯模糊开销。");
            divider(wallCard);
            slider(wallCard, "contrast", BADGE_SLATE, "阅读遮罩浓度", Palette.WALLPAPER_VEIL_KEY, Palette.DEFAULT_WALLPAPER_VEIL, 0, 70, "%");
            description(wallCard, "浅色叠加柔白纱、深色自动柔和加重黑纱，保护暗黑文字清晰度。");
        }
    }

    private void appearanceGlassTab(LinearLayout parent) {
        boolean liquidOn = Build.VERSION.SDK_INT >= 33
                && prefs.getBoolean(SettingsProvider.LIQUID_GLASS_PREF, true);

        if (Build.VERSION.SDK_INT >= 33 && liquidOn) {
            sectionLabel(parent, "一键光学预设", "spark");
            int curT = prefs.getInt(ComposerOptics.TRANSPARENCY_KEY, ComposerOptics.DEFAULT_TRANSPARENCY);
            int curR = prefs.getInt(ComposerOptics.REFRACTION_KEY, ComposerOptics.DEFAULT_REFRACTION);
            int curD = prefs.getInt(ComposerOptics.DISPERSION_KEY, ComposerOptics.DEFAULT_DISPERSION);
            LinearLayout presetGrid = column();
            LinearLayout row1 = row();
            presetChip(row1, "diamond", BADGE_BLUE, "苹果标准", "96% 透明 · 标准棱镜",
                    curT == 96 && curR == 78 && curD == 68,
                    () -> applyOpticalPreset(96, 78, 68, 76, "已应用「苹果标准」预设"));
            row1.addView(new View(this), new LinearLayout.LayoutParams(dp(10), 1));
            presetChip(row1, "crystal", BADGE_CYAN, "纯净无色散", "98% 透明 · 0% 彩虹边",
                    curT == 98 && curR == 74 && curD == 0,
                    () -> applyOpticalPreset(98, 74, 0, 68, "已应用「纯净无色散」预设"));
            presetGrid.addView(row1);
            space(presetGrid, 10);
            LinearLayout row2 = row();
            presetChip(row2, "prism", BADGE_PURPLE, "高折光棱镜", "强凸透镜 · 绚丽色散",
                    curT == 96 && curR == 96 && curD == 95,
                    () -> applyOpticalPreset(96, 96, 95, 92, "已应用「高折光棱镜」预设"));
            row2.addView(new View(this), new LinearLayout.LayoutParams(dp(10), 1));
            presetChip(row2, "mist", BADGE_AMBER, "微透柔光", "72% 透明 · 柔和衬字",
                    curT == 72 && curR == 58 && curD == 32,
                    () -> applyOpticalPreset(72, 58, 32, 70, "已应用「微透柔光」预设"));
            presetGrid.addView(row2);
            parent.addView(presetGrid);
            space(parent, 20);

            sectionLabel(parent, "对话区玻璃与输入动效", "bubble");
            LinearLayout chatEffects = card(parent);
            toggle(chatEffects, "bubble", BADGE_PURPLE, "用户消息气泡液态玻璃",
                    "纯背景液态玻璃，保留原色气泡质感且 120Hz 滑动流畅",
                    SettingsProvider.BUBBLE_GLASS_KEY, true);
            dividerInset(chatEffects);
            toggle(chatEffects, "code", BADGE_CYAN, "Markdown 代码块液态玻璃",
                    "柔和通透玻璃容器，兼顾流光/壁纸透感与代码语法清晰度",
                    SettingsProvider.CODE_BLOCK_GLASS_KEY, true);
            dividerInset(chatEffects);
            toggle(chatEffects, "ai_rim", BADGE_AMBER, "AI 生成时输入框呼吸光边",
                    "仅在思考或流式回复时泛起彩光呼吸边，结束后回归 0fps",
                    SettingsProvider.AI_THINKING_RIM_KEY, true);
            dividerInset(chatEffects);
            toggle(chatEffects, "spark", BADGE_BLUE, "输入框能量动效",
                    "果冻文字、删除粒子与清透亮蓝能量光标，静止后自动归 0fps",
                    SettingsProvider.TYPING_EFFECTS_KEY, true);
            space(parent, 16);

            sectionLabel(parent, "核心光学微调", "lens");
            LinearLayout optics = card(parent);
            slider(optics, "opacity", BADGE_BLUE, "面板与输入框透明度", ComposerOptics.TRANSPARENCY_KEY,
                    ComposerOptics.DEFAULT_TRANSPARENCY, 0, 100, "%");
            description(optics, "90% 起输入框完全零雾化，清透呈现底层画面。");
            divider(optics);
            slider(optics, "lens", BADGE_CYAN, "全局边缘折射强度", ComposerOptics.REFRACTION_KEY,
                    ComposerOptics.DEFAULT_REFRACTION, 0, 100, "%");
            description(optics, "控制输入框、按钮、底栏与弹窗边缘凸透镜弯曲幅度。");
            divider(optics);
            slider(optics, "rainbow", BADGE_PURPLE, "彩虹光谱色散强度", ComposerOptics.DISPERSION_KEY,
                    ComposerOptics.DEFAULT_DISPERSION, 0, 100, "%");
            description(optics, "七波段棱镜色散；设为 0% 获得纯净无彩虹水晶。");
        } else if (Build.VERSION.SDK_INT >= 33) {
            sectionLabel(parent, "液态玻璃状态", "glass");
            LinearLayout notice = card(parent);
            toggle(notice, "glass", BADGE_BLUE, "启用液态玻璃引擎",
                    "当前已关闭；开启后即可使用实时折射、光学预设与对话区玻璃",
                    SettingsProvider.LIQUID_GLASS_PREF, true);
        } else {
            sectionLabel(parent, "Android 12L 磨砂兼容", "shade");
            LinearLayout legacy = card(parent);
            toggle(legacy, "shade", BADGE_SLATE, "高斯磨砂材质", "为侧栏与弹窗提供磨砂模糊效果", "glass_enabled", true);
            divider(legacy);
            slider(legacy, "blur", BADGE_CYAN, "磨砂模糊半径", "glass_blur", 22, 0, 60, " dp");
            divider(legacy);
            slider(legacy, "contrast", BADGE_BLUE, "磨砂底色浓度", "glass_tint", 38, 0, 100, "%");
        }
    }

    private void appearanceAdvancedTab(LinearLayout parent) {
        sectionLabel(parent, "性能与总开关", "bolt");
        LinearLayout perf = card(parent);
        toggle(perf, "bolt", BADGE_GREEN, "动态节能模式",
                "静止 0fps 休眠、GPU 静态缓存与按需刷新；关闭则保持流光持续流动",
                FlowModule.PERFORMANCE_MODE_KEY, true);
        if (Build.VERSION.SDK_INT >= 33) {
            dividerInset(perf);
            toggle(perf, "glass", BADGE_BLUE, "液态玻璃总开关",
                    "关闭后仅保留背景效果，按钮与输入框恢复 ChatGPT 原生材质",
                    SettingsProvider.LIQUID_GLASS_PREF, true);
        }
        space(parent, 16);

        sectionLabel(parent, "配置管理", "export_clip");
        LinearLayout backupCard = card(parent);
        LinearLayout backupBody = column();
        backupBody.setPadding(dp(16), dp(16), dp(16), dp(16));
        LinearLayout backupRow = row();
        backupRow.addView(iconButton("export_clip", "导出配置",
                0xffffffff, accent, accentPressed, this::exportConfigToClipboard),
                new LinearLayout.LayoutParams(0, -2, 1));
        backupRow.addView(new View(this), new LinearLayout.LayoutParams(dp(10), 1));
        backupRow.addView(iconButton("import_clip", "导入配置",
                text, subtle, surfacePressed, this::importConfigFromClipboard),
                new LinearLayout.LayoutParams(0, -2, 1));
        backupBody.addView(backupRow);
        space(backupBody, 10);
        backupBody.addView(iconButton("refresh", "恢复默认设置",
                dangerColor, subtle, surfacePressed, this::confirmResetDefaults),
                new LinearLayout.LayoutParams(-1, -2));
        space(backupBody, 10);
        backupBody.addView(label("通过系统剪贴板导出/导入 JSON 参数，无需任何存储权限。", 11, muted, false));
        backupCard.addView(backupBody);
    }

    private void confirmResetDefaults() {
        LinearLayout body = column();
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView msg = label("将主题、光学参数及全部开关重置为出厂推荐值，并清除已导入的自定义壁纸。", 14, muted, false);
        msg.setGravity(Gravity.CENTER);
        msg.setPadding(dp(4), dp(2), dp(4), dp(4));
        body.addView(msg, new LinearLayout.LayoutParams(-1, -2));

        showMiuixDialog("恢复默认设置", body, "取消", "恢复默认", true, this::resetAllDefaults);
    }

    private void resetAllDefaults() {
        WallpaperStore.clearWallpaper(this);
        previewWallpaper = null;
        previewWallpaperVersion = -1L;
        previewWallpaperBlur = -1;
        prefs.edit()
                .putBoolean("enabled", true)
                .putInt("speed", 55)
                .putInt("strength", 70)
                .putBoolean("ime_compat", false)
                .putBoolean("glass_enabled", false)
                .putBoolean("footer_frosted", true)
                .putBoolean(SettingsProvider.LIQUID_GLASS_PREF, true)
                .putInt("glass_blur", 22)
                .putInt("glass_tint", ComposerOptics.CLEAR_TINT)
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
        Toast.makeText(this, "已恢复出厂推荐配置", Toast.LENGTH_SHORT).show();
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

    private void launchWallpaperPicker() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            startActivityForResult(intent, REQUEST_PICK_WALLPAPER);
        } catch (ActivityNotFoundException | SecurityException error) {
            Toast.makeText(this, "未找到可用的系统图库选择器", Toast.LENGTH_SHORT).show();
        }
    }

    private void clearCustomWallpaper() {
        WallpaperStore.clearWallpaper(this);
        previewWallpaper = null;
        previewWallpaperVersion = -1L;
        previewWallpaperBlur = -1;
        prefs.edit().putLong(Palette.WALLPAPER_VERSION_KEY, 0L).apply();
        syncPreviewBackgroundStyle();
        getContentResolver().notifyChange(SettingsProvider.URI, null);
        reloadAppearancePage();
        Toast.makeText(this, "已清除自定义壁纸", Toast.LENGTH_SHORT).show();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_PICK_WALLPAPER || resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        final Uri uri = data.getData();
        Toast.makeText(this, "正在处理壁纸…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            boolean saved = WallpaperStore.saveFromUri(getApplicationContext(), uri);
            runOnUiThread(() -> {
                if (!saved) {
                    Toast.makeText(this, "读取所选图片失败，请换一张图片重试", Toast.LENGTH_LONG).show();
                    return;
                }
                long nextVer = System.currentTimeMillis();
                prefs.edit()
                        .putString(Palette.BG_MODE_KEY, Palette.BG_MODE_WALLPAPER)
                        .putLong(Palette.WALLPAPER_VERSION_KEY, nextVer)
                        .apply();
                previewWallpaperVersion = -1L;
                syncPreviewBackgroundStyle();
                getContentResolver().notifyChange(SettingsProvider.URI, null);
                reloadAppearancePage();
                Toast.makeText(this, "壁纸已应用（静态 0fps 模式）", Toast.LENGTH_SHORT).show();
            });
        }, "wallpaper-import").start();
    }

    private void syncPreviewBackgroundStyle() {
        String bgMode = Palette.normalizeBgMode(prefs.getString(Palette.BG_MODE_KEY, Palette.BG_MODE_FLOW));
        String flowTheme = Palette.normalizeTheme(prefs.getString(Palette.FLOW_THEME_KEY, Palette.THEME_AURORA));
        int wallBlur = Palette.clamp(prefs.getInt(Palette.WALLPAPER_BLUR_KEY, Palette.DEFAULT_WALLPAPER_BLUR), 0, 25);
        int wallVeil = Palette.clamp(prefs.getInt(Palette.WALLPAPER_VEIL_KEY, Palette.DEFAULT_WALLPAPER_VEIL), 0, 70);
        long wallVer = WallpaperStore.hasWallpaper(this) ? prefs.getLong(Palette.WALLPAPER_VERSION_KEY, 0L) : 0L;
        int[] accents = Palette.BG_MODE_MATERIAL_YOU.equals(bgMode) ? Palette.readSystemAccents(this) : null;
        if (!Palette.BG_MODE_WALLPAPER.equals(bgMode) || wallVer <= 0L) {
            previewWallpaper = null;
            previewWallpaperVersion = -1L;
            previewWallpaperBlur = -1;
            FlowRenderer.configureGlobalStyle(bgMode, flowTheme, accents, null, wallVeil);
            if (preview != null) preview.invalidate();
            if (wallpaperThumb != null) wallpaperThumb.invalidate();
            return;
        }
        FlowRenderer.configureGlobalStyle(bgMode, flowTheme, null, previewWallpaper, wallVeil);
        if (previewWallpaper != null && previewWallpaperVersion == wallVer && previewWallpaperBlur == wallBlur) {
            if (preview != null) preview.invalidate();
            if (wallpaperThumb != null) wallpaperThumb.invalidate();
            return;
        }
        if (!previewWallpaperLoading.compareAndSet(false, true)) return;
        final long targetVer = wallVer;
        final int targetBlur = wallBlur;
        new Thread(() -> {
            android.graphics.Bitmap loaded = null;
            try {
                loaded = WallpaperStore.loadLocalPrepared(getApplicationContext(), targetBlur);
            } finally {
                previewWallpaperLoading.set(false);
            }
            final android.graphics.Bitmap prepared = loaded;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                previewWallpaper = prepared;
                previewWallpaperVersion = targetVer;
                previewWallpaperBlur = targetBlur;
                syncPreviewBackgroundStyle();
            });
        }, "preview-wallpaper-load").start();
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
                .putBoolean("glass_enabled", false)
                .putInt("glass_tint", ComposerOptics.CLEAR_TINT)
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

    private void exportConfigToClipboard() {
        String json = ConfigBackup.exportPreferences(prefs);
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null) {
            Toast.makeText(this, "无法访问系统剪贴板", Toast.LENGTH_SHORT).show();
            return;
        }
        cm.setPrimaryClip(ClipData.newPlainText("ChatGPT-Flow-LiquidGlass", json));
        Toast.makeText(this, "已将当前 JSON 配置复制到剪贴板", Toast.LENGTH_SHORT).show();
    }

    private void importConfigFromClipboard() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip() || cm.getPrimaryClip() == null
                || cm.getPrimaryClip().getItemCount() == 0) {
            Toast.makeText(this, "剪贴板为空，请先复制配置 JSON", Toast.LENGTH_SHORT).show();
            return;
        }
        CharSequence raw = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
        if (raw == null || !ConfigBackup.importPreferences(prefs, raw.toString())) {
            Toast.makeText(this, "剪贴板内容不是有效的模块配置 JSON", Toast.LENGTH_LONG).show();
            return;
        }
        readComposerOptics();
        syncPreviewBackgroundStyle();
        syncPreviewSensor();
        getContentResolver().notifyChange(SettingsProvider.URI, null);
        reloadAppearancePage();
        Toast.makeText(this, "已从剪贴板导入并应用配置", Toast.LENGTH_SHORT).show();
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
        TextView topTitle = label("关于", 16, text, true);
        topTitle.setGravity(Gravity.CENTER);
        hero.addView(topTitle);
        space(hero, 22);

        HeroAppIcon heroIcon = new HeroAppIcon(20);
        hero.addView(heroIcon, new LinearLayout.LayoutParams(dp(74), dp(74)));
        space(hero, 14);

        TextView appTitle = label("ChatGPT 流光 · 液态玻璃", 22, text, true);
        appTitle.setGravity(Gravity.CENTER);
        hero.addView(appTitle);
        space(hero, 6);

        TextView verLine = label("版本 " + VERSION, 13, muted, false);
        verLine.setGravity(Gravity.CENTER);
        hero.addView(verLine);
        space(hero, 4);

        TextView slogan = label("让每一次对话，都有自己的色彩。", 13, muted, false);
        slogan.setGravity(Gravity.CENTER);
        hero.addView(slogan);
        parent.addView(hero, new LinearLayout.LayoutParams(-1, -2));

        section(parent, "关于模块", null);
        LinearLayout aboutCard = card(parent);
        TextView intro = label("为 ChatGPT 带来 120Hz 原生 VSync 调度、苹果式无雾化液态玻璃折射、多套流光与静态壁纸，以及 AI 思考呼吸光边。", 13, text, false);
        intro.setPadding(dp(16), dp(16), dp(16), dp(15));
        aboutCard.addView(intro);
        divider(aboutCard);
        brandLinkRow(aboutCard, "github", dark ? 0xfff2f2f7 : 0xff181717, "GitHub",
                "dx101625/ChatGPT-Flow-LiquidGlass",
                "https://github.com/dx101625/ChatGPT-Flow-LiquidGlass");

        section(parent, "帮助与反馈", null);
        LinearLayout helpCard = card(parent);
        actionLinkRow(helpCard, "book", BADGE_BLUE, "使用帮助", "三步上手、作用域设置与重启说明", this::showUsageHelpDialog);
        dividerInset(helpCard);
        linkRow(helpCard, "bug", BADGE_AMBER, "反馈问题与适配", "提交 Bug 报告或新版本 ChatGPT 适配请求",
                "https://github.com/dx101625/ChatGPT-Flow-LiquidGlass/issues");

        section(parent, "版本信息", null);
        LinearLayout versions = card(parent);
        info(versions, "chatgpt", BADGE_OPENAI, "适配 ChatGPT", "1.2026.307 – 1.2026.356");
        dividerInset(versions);
        info(versions, "cpu", BADGE_SLATE, "构建版本", "2630709 – 2635606（含自动兼容）");
        dividerInset(versions);
        info(versions, "lsposed", BADGE_BLUE, "框架接口", "LSPosed API 102");
        space(parent, 20);
        TextView footer = label("ChatGPT Flow · Liquid Glass", 11, muted, false);
        footer.setGravity(Gravity.CENTER);
        parent.addView(footer);
    }

    private void showUsageHelpDialog() {
        LinearLayout body = column();
        LinearLayout stepsBox = column();
        stepsBox.setBackground(round(dark ? 0xff2c2c2e : 0xfff5f6fa, 18));
        dialogStep(stepsBox, "01", BADGE_BLUE, "启用模块", "在 LSPosed 管理器中启用「ChatGPT 流光 · 液态玻璃」");
        dividerInset(stepsBox);
        dialogStep(stepsBox, "02", BADGE_PURPLE, "勾选作用域", "在作用域列表中仅需勾选「ChatGPT」");
        dividerInset(stepsBox);
        dialogStep(stepsBox, "03", BADGE_GREEN, "重启应用生效", "回到「概览」点击「重启 ChatGPT」，有 Root 自动强停重开，无 Root 跳转应用详情页辅助停止");
        body.addView(stepsBox, new LinearLayout.LayoutParams(-1, -2));

        showMiuixDialog("使用帮助", body, null, "我知道了", false, null);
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
            caption.setText(prefs.getBoolean(key, fallback) ? "流光背景已开启 · 后台自动暂停" : "流光已关闭 · 液态玻璃仍独立生效");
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
        bar.setContentDescription(title + "，" + value + unit);
        bar.setListener(new SliderListener() {
            @Override public void onValueChanged(int next, boolean fromUser) {
                valueLabel.setText(next + unit);
                bar.setContentDescription(title + "，" + next + unit);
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
            effectLabel.setText((Boolean) value ? "流光背景已开启 · 后台自动暂停" : "流光已关闭 · 液态玻璃仍独立生效");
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
        restartButton.setText(busy ? "正在重启 ChatGPT…" : "重启 ChatGPT");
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
            Toast.makeText(this, "未在当前 Android 用户中找到 ChatGPT", Toast.LENGTH_LONG).show();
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
                        Toast.makeText(context, "已停止 ChatGPT，系统未能重新打开它", Toast.LENGTH_LONG).show();
                    }
                    return;
                }
                if (result == ChatGptRestart.Result.NO_ROOT || result == ChatGptRestart.Result.DENIED) {
                    openChatGptAppDetails(context);
                    Toast.makeText(context, "未获 Root 授权，已打开应用详情页，请点击「强行停止」后重开 ChatGPT", Toast.LENGTH_LONG).show();
                    return;
                }
                String message;
                switch (result) {
                    case STOP_FAILED: message = "Root 已授权，系统未能强行停止 ChatGPT"; break;
                    case TIMED_OUT: message = "等待 Root 授权或停止 ChatGPT 超时"; break;
                    default: message = "重启 ChatGPT 已中断";
                }
                Toast.makeText(context, message, Toast.LENGTH_LONG).show();
            });
        }, "chatgpt-restart").start();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        if (scroll != null && page >= 0) offsets[page] = scroll.getScrollY();
        out.putInt("page", page);
        out.putInt("appearance_tab", appearanceTab);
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
            Toast.makeText(this, "未找到可用的浏览器打开链接", Toast.LENGTH_SHORT).show();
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
        private View composer, topLeftBtn, topRightBtn, mockDockView;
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
            for (int i = 0; i < dockIcons.length; i++) {
                dockIcons[i].color(i == target ? text : muted);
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

        @Override protected void onDraw(Canvas canvas) {
            int save = canvas.save();
            bounds.set(0, 0, getWidth(), getHeight());
            clip.reset();
            clip.addRoundRect(bounds, dp(20), dp(20), Path.Direction.CW);
            canvas.clipPath(clip);

            boolean on = prefs.getBoolean("enabled", true);
            int strength = prefs.getInt("strength", 70);
            int base = dark ? 0xff1b1d24 : 0xfff8f9fc;
            int speed = prefs.getInt("speed", 55);
            float density = getResources().getDisplayMetrics().density;
            int blurDp = prefs.getInt("glass_blur", 22);
            int tintPct = prefs.getInt("glass_tint", 38);
            boolean frosted = prefs.getBoolean("glass_enabled", false);
            boolean highFps = prefs.getBoolean(FlowModule.HIGH_REFRESH_KEY, false);
            boolean powerSave = !highFps && prefs.getBoolean(FlowModule.PERFORMANCE_MODE_KEY, true);
            boolean liquid = Build.VERSION.SDK_INT >= 33
                    && prefs.getBoolean(SettingsProvider.LIQUID_GLASS_PREF, true);
            long time = SystemClock.uptimeMillis();

            drawPreviewBackdrop(canvas, on, base, speed, strength, time, density, blurDp, tintPct, frosted, powerSave, liquid);

            LiquidGlassRenderer.BackdropRecorder recorder = (rec, left, top, right, bottom) -> {
                drawPreviewBackdrop(rec, on, base, speed, strength, time, density, blurDp, tintPct, frosted, powerSave, liquid);
                return true;
            };

            float sx = previewGravity.tiltX();
            float sy = previewGravity.tiltY();

            // 1. Top circular buttons & mode switch capsule
            if (liquid || (on && frosted)) {
                if (topLeftBtn != null && topLeftBtn.getWidth() > 0) {
                    viewRectInPreview(topLeftBtn, btnBounds);
                    float r = btnBounds.height() * 0.5f;
                    material.draw(canvas, "prevLeftBtn", btnBounds, r, r, 0, 0, renderer, getWidth(), getHeight(),
                            base, base, speed, strength, time, density, blurDp, tintPct, false, null, null,
                            liquid ? GlassPolicy.BUTTON : GlassPolicy.NONE, 0, sx, sy, 0, 0, composerOptics, frosted, powerSave, recorder);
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
                        composerFallback.setColor(dark ? 0x26ffffff : 0x52ffffff);
                        canvas.drawRoundRect(tabBounds, sr, sr, composerFallback);
                    }
                }
            }

            // 2. Bottom composer lens with live 2D spring press
            if (composer != null && composer.getWidth() > 0 && composer.getHeight() > 0) {
                viewRectInPreview(composer, composerBounds);
                float radius = composerBounds.height() * 0.5f;
                int[] loc = new int[2];
                getLocationOnScreen(loc);
                float screenL = loc[0] + composerBounds.left;
                float screenT = loc[1] + composerBounds.top;
                boolean hit = sandboxPress.hits(screenL, screenT, composerBounds.width(), composerBounds.height());
                float p = hit ? sandboxPress.amount(time) : 0f;
                float tx = hit ? Math.max(-1f, Math.min(1f, sx + sandboxPress.tilt(density))) : sx;
                float ty = hit ? Math.max(-1f, Math.min(1f, sy + sandboxPress.tiltY(density))) : sy;
                float fx = hit ? sandboxPress.focus(screenL, composerBounds.width()) : 0f;
                float fy = hit ? sandboxPress.focusY(screenT, composerBounds.height()) : 0f;
                if ((!on && !liquid) || !material.draw(canvas, "previewComposer", composerBounds, radius, radius, 0, 0,
                        renderer, getWidth(), getHeight(), base, base, speed, strength, time,
                        density, blurDp, tintPct, false, null, null, liquid ? GlassPolicy.INPUT : GlassPolicy.NONE,
                        p, tx, ty, fx, fy, composerOptics, frosted, powerSave, recorder)) {
                    composerFallback.setColor(dark ? 0xff34343a : 0xfff6f6f6);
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
                    demoRimOuter.setAlpha(Palette.clamp(Math.round(255f * fade * pulse * (dark ? 0.36f : 0.30f)), 0, 255));
                    demoRimInner.setShader(demoRimShader);
                    demoRimInner.setStrokeWidth(Math.max(1.6f * density, 2f));
                    demoRimInner.setAlpha(Palette.clamp(Math.round(255f * fade * pulse * (dark ? 0.92f : 0.86f)), 0, 255));
                    canvas.drawRoundRect(composerBounds, radius, radius, demoRimOuter);
                    canvas.drawRoundRect(composerBounds, radius, radius, demoRimInner);
                }

                // Live Typing FX demo (Energy Cursor + Jelly Text + Delete Burst Particles) inside sandbox composer
                if (prefs.getBoolean(SettingsProvider.TYPING_EFFECTS_KEY, true) && typingDemoStart > 0L) {
                    long elapsed = time - typingDemoStart;
                    final String[] frames = {"", "液", "液态", "液态玻", "液态玻璃", "液态玻", "液态"};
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
                            demoTyping.observeCursor(caretX, cTop, cBot, density, dark, time);
                        } else {
                            demoTyping.observeCursor(caretX, cTop, cBot, density, dark, time);
                        }
                        final String drawStr = curText;
                        Runnable drawDemoText = () -> {
                            previewTextPaint.setColor(text);
                            canvas.drawText(drawStr, textStartX, textBaselineY, previewTextPaint);
                        };
                        if (!demoTyping.drawJellyLayout(canvas, identityMatrix, density, time, drawDemoText)) {
                            drawDemoText.run();
                        }
                        demoTyping.drawOverlay(canvas, identityMatrix, density, dark, time);
                    } else if (demoTyping.needsFrame(time)) {
                        if (composerPrompt != null) composerPrompt.setAlpha(0f);
                        previewTextPaint.setColor(text);
                        canvas.drawText(frames[frames.length - 1], textStartX, textBaselineY, previewTextPaint);
                        demoTyping.drawOverlay(canvas, identityMatrix, density, dark, time);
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

        private void drawPreviewBackdrop(Canvas c, boolean on, int base, int speed, int strength, long time,
                                         float density, int blurDp, int tintPct, boolean frosted, boolean powerSave, boolean liquid) {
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
            float bubbleTop = dp(64) + yShift;
            float bubbleH = dp(34);
            float bubbleW = Math.min(w - padX * 2f - dp(36), dp(176));
            bubbleBounds.set(w - padX - bubbleW, bubbleTop, w - padX, bubbleTop + bubbleH);
            float bubbleR = dp(17);
            if (!bubbleGlass || !material.draw(c, "prevBubble", bubbleBounds, bubbleR, bubbleR, 0, 0,
                    renderer, getWidth(), getHeight(), base, dark ? 0xff2b2f3c : 0xffeef0f5, speed, strength, time,
                    density, blurDp, tintPct, false, null, null, GlassPolicy.USER_BUBBLE,
                    0, 0, 0, 0, 0, composerOptics, frosted, powerSave, pureBgRecorder)) {
                samplePaint.setColor(dark ? 0xff2c2f3a : 0xffeaecef);
                c.drawRoundRect(bubbleBounds, bubbleR, bubbleR, samplePaint);
            }
            previewTextPaint.setTextSize(dp(12));
            previewTextPaint.setColor(text);
            c.drawText("用液态玻璃写一段代码", bubbleBounds.left + dp(13), bubbleBounds.centerY() + dp(4), previewTextPaint);

            // 2. Simulated left-aligned Markdown Code Block card (live linked to code_block_glass_enabled)
            float codeTop = bubbleBounds.bottom + dp(10);
            float codeH = dp(72);
            float codeW = Math.min(w - padX * 2f, dp(268));
            codeBounds.set(padX, codeTop, padX + codeW, codeTop + codeH);
            float codeR = dp(16);
            if (!codeGlass || !material.draw(c, "prevCode", codeBounds, codeR, codeR, 0, 0,
                    renderer, getWidth(), getHeight(), base, dark ? 0xff1e2230 : 0xfff3f5fa, speed, strength, time,
                    density, blurDp, tintPct, false, null, null, GlassPolicy.CODE_BLOCK,
                    0, 0, 0, 0, 0, composerOptics, frosted, powerSave, pureBgRecorder)) {
                samplePaint.setColor(dark ? 0xff222530 : 0xfff1f3f8);
                c.drawRoundRect(codeBounds, codeR, codeR, samplePaint);
            }
            previewTextPaint.setTextSize(dp(10));
            previewTextPaint.setColor(muted);
            c.drawText("kotlin  ·  复制代码", codeBounds.left + dp(12), codeBounds.top + dp(17), previewTextPaint);
            samplePaint.setColor(dark ? 0x22ffffff : 0x16000000);
            c.drawRect(codeBounds.left + dp(10), codeBounds.top + dp(23), codeBounds.right - dp(10), codeBounds.top + dp(24), samplePaint);

            previewCodePaint.setTextSize(dp(11));
            previewCodePaint.setColor(dark ? 0xff93c5fd : 0xff2563eb);
            c.drawText("val glass = LiquidGlass(", codeBounds.left + dp(12), codeBounds.top + dp(42), previewCodePaint);
            previewCodePaint.setColor(dark ? 0xffd8b4fe : 0xff7c3aed);
            String optLine = "  opacity=" + prefs.getInt(ComposerOptics.TRANSPARENCY_KEY, ComposerOptics.DEFAULT_TRANSPARENCY)
                    + "%, disp=" + prefs.getInt(ComposerOptics.DISPERSION_KEY, ComposerOptics.DEFAULT_DISPERSION) + "%)";
            c.drawText(optLine, codeBounds.left + dp(12), codeBounds.top + dp(59), previewCodePaint);
        }

        @Override public void onWindowFocusChanged(boolean focused) {
            super.onWindowFocusChanged(focused);
            if (focused) invalidate();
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
            int base = dark ? 0xff1b1d24 : 0xfff8f9fc;
            thumbRenderer.drawAt(canvas, w, h, base, base, true, 55, 70, SystemClock.uptimeMillis());
            textPaint.setColor(dark ? 0xfff2f3f7 : 0xff1b1d24);
            textPaint.setTextSize(dp(13));
            canvas.drawText("壁纸与遮罩清晰度实时预览", w * 0.5f, h * 0.5f + dp(5), textPaint);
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
        private final String kind;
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
