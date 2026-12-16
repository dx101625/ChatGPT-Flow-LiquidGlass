package app.chatgpt.flow;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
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
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** Module settings, diagnostics, floating Liquid Glass bottom bar, and interactive optical sandbox. */
public final class MainActivity extends Activity {
    private static final long TAB_DURATION = 320;
    private static final String VERSION = "1.0.34-lg.1";
    private static final AtomicBoolean RESTARTING = new AtomicBoolean();
    private static final List<String> CONTROL_IDS = Arrays.asList(
            "enabled", "speed", "strength", "glass_enabled", "glass_blur", "glass_tint",
            "footer_frosted", "ime_compat", SettingsProvider.LIQUID_GLASS_PREF,
            ComposerOptics.TRANSPARENCY_KEY, ComposerOptics.REFRACTION_KEY,
            ComposerOptics.DISPERSION_KEY, ComposerOptics.HIGHLIGHT_KEY,
            FlowModule.PERFORMANCE_MODE_KEY, FlowModule.HIGH_REFRESH_KEY, GravityTilt.PREF_KEY
    );
    private static WeakReference<MainActivity> activeSettings = new WeakReference<>(null);

    private SharedPreferences prefs;
    private ComposerOptics composerOptics;
    private final GravityTilt previewGravity = new GravityTilt();
    private Preview preview;
    private boolean dark;
    private int text, muted, background, surface, subtle, accent, accentSoft, line, okColor, warnColor;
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

        text = dark ? 0xfff2f3f7 : 0xff1b1d24;
        muted = dark ? 0xffa4a9b8 : 0xff596070;
        background = dark ? 0xff101114 : 0xfff4f6fa;
        surface = dark ? 0xff1d1f25 : 0xffffffff;
        subtle = dark ? 0xff282b34 : 0xfff1f3f8;
        accent = dark ? 0xff62a8ff : 0xff1658e0;
        accentSoft = dark ? 0xff2b354b : 0xffeaf0ff;
        line = dark ? 0xff2b2e37 : 0xfff0f1f5;
        okColor = dark ? 0xff4ade80 : 0xff15803d;
        warnColor = dark ? 0xfffbbf24 : 0xffb45309;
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
        content.setPadding(dp(22), dp(20), dp(22), dp(112));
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

    private void heading(LinearLayout parent, String title, String subtitle) {
        LinearLayout brand = row();
        brand.setGravity(Gravity.CENTER_VERTICAL);
        TextView word = label("CHATGPT  /  FLOW", 11, muted, true);
        brand.addView(word, new LinearLayout.LayoutParams(0, -2, 1));
        TextView version = label("v" + VERSION, 11, accent, true);
        version.setPadding(dp(10), dp(5), dp(10), dp(5));
        version.setBackground(round(accentSoft, 12));
        brand.addView(version);
        parent.addView(brand);
        space(parent, 16);
        parent.addView(label(title, 32, text, true));
        space(parent, 6);
        parent.addView(label(subtitle, 13, muted, false));
        space(parent, 24);
    }

    private void overview(LinearLayout parent) {
        heading(parent, "流光背景", "让每一次对话，都有自己的色彩。");

        // Interactive Preview Sandbox: top segmented capsule + draggable simulated messages + bottom composer.
        FrameLayout hero = new FrameLayout(this);
        preview = new Preview();
        preview.setContentDescription("交互式液态玻璃预览沙盒");
        hero.addView(preview, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout overlay = column();
        overlay.setPadding(dp(18), dp(16), dp(18), dp(18));

        // Top simulated ChatGPT chrome inside sandbox
        LinearLayout topChrome = row();
        topChrome.setGravity(Gravity.CENTER_VERTICAL);
        FrameLayout leftBtn = new FrameLayout(this);
        Icon menuGlyph = new Icon("menu", text);
        leftBtn.addView(menuGlyph, new FrameLayout.LayoutParams(dp(18), dp(18), Gravity.CENTER));
        preview.topLeftBtn = leftBtn;
        topChrome.addView(leftBtn, new LinearLayout.LayoutParams(dp(38), dp(38)));

        View spacerL = new View(this);
        topChrome.addView(spacerL, new LinearLayout.LayoutParams(0, 1, 1));

        LinearLayout modePill = row();
        modePill.setGravity(Gravity.CENTER_VERTICAL);
        modePill.setPadding(dp(4), dp(3), dp(4), dp(3));
        TextView tabChat = label("聊天", 12, text, true);
        tabChat.setGravity(Gravity.CENTER);
        tabChat.setPadding(dp(16), dp(7), dp(16), dp(7));
        TextView tabWork = label("工作", 12, muted, true);
        tabWork.setGravity(Gravity.CENTER);
        tabWork.setPadding(dp(16), dp(7), dp(16), dp(7));
        modePill.addView(tabChat);
        modePill.addView(tabWork);
        modePill.setOnClickListener(v -> preview.toggleModeTab(tabChat, tabWork));
        preview.modeTrackView = modePill;
        preview.tabChatView = tabChat;
        preview.tabWorkView = tabWork;
        topChrome.addView(modePill, new LinearLayout.LayoutParams(-2, dp(38)));

        View spacerR = new View(this);
        topChrome.addView(spacerR, new LinearLayout.LayoutParams(0, 1, 1));

        FrameLayout rightBtn = new FrameLayout(this);
        Icon sparkGlyph = new Icon("spark", text);
        rightBtn.addView(sparkGlyph, new FrameLayout.LayoutParams(dp(17), dp(17), Gravity.CENTER));
        preview.topRightBtn = rightBtn;
        topChrome.addView(rightBtn, new LinearLayout.LayoutParams(dp(38), dp(38)));

        overlay.addView(topChrome, new LinearLayout.LayoutParams(-1, -2));
        space(overlay, 18);

        TextView tag = label("INTERACTIVE SANDBOX  ·  手指上下拖动背景体验实时折射", 10, dark ? 0xffb6c7ff : 0xff3b59b8, true);
        overlay.addView(tag);
        space(overlay, 6);
        overlay.addView(label("清透液态玻璃", 23, text, true));
        space(overlay, 3);
        overlay.addView(label("点击上方「聊天｜工作」或按住下方输入栏可体验弹性水滴", 11, dark ? 0xffc5c6d5 : 0xff5e647a, false));
        space(overlay, 22);

        LinearLayout composer = row();
        composer.setGravity(Gravity.CENTER_VERTICAL);
        composer.setPadding(dp(14), dp(12), dp(14), dp(12));
        preview.composer = composer;
        Icon plus = new Icon("plus", text);
        composer.addView(plus, new LinearLayout.LayoutParams(dp(19), dp(19)));
        TextView prompt = label("询问 ChatGPT", 13, dark ? 0xffd0d4e0 : 0xff6f7588, false);
        LinearLayout.LayoutParams promptLp = new LinearLayout.LayoutParams(0, -2, 1);
        promptLp.leftMargin = dp(12);
        composer.addView(prompt, promptLp);
        Icon wave = new Icon("wave", accent);
        composer.addView(wave, new LinearLayout.LayoutParams(dp(22), dp(22)));
        overlay.addView(composer, new LinearLayout.LayoutParams(-1, -2));

        hero.addView(overlay, new FrameLayout.LayoutParams(-1, -2));
        overlay.measure(
                View.MeasureSpec.makeMeasureSpec(Math.min(getResources().getDisplayMetrics().widthPixels, dp(620)) - dp(44), View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        parent.addView(hero, new LinearLayout.LayoutParams(-1, Math.max(dp(236), overlay.getMeasuredHeight())));
        space(parent, 18);

        LinearLayout master = card(parent);
        toggle(master, "flow", "启用流光背景", "关闭后使用原生纯白／深色背景，液态玻璃仍独立生效", "enabled", true);
        space(parent, 16);

        restartButton = action(parent, "重启 ChatGPT", this::restartChatGPT);
        updateRestartButton();
        space(parent, 10);
        TextView hint = label("有 Root 时自动强行停止并重开；无 Root 时自动跳转系统应用详情页辅助停止。", 11, muted, false);
        hint.setGravity(Gravity.CENTER);
        parent.addView(hint);

        section(parent, "运行诊断", "严格白名单安全保护");
        LinearLayout diag = card(parent);
        hookStatusValue = statusRow(diag, "LSPosed 注入状态", "检测中…");
        divider(diag);
        versionStatusValue = statusRow(diag, "ChatGPT 版本兼容", "检测中…");
        refreshDiagnostics();

        section(parent, "当前光学参数", "四维全局联动");
        LinearLayout stats = row();
        stat(stats, "面板透明度", prefs.getInt(ComposerOptics.TRANSPARENCY_KEY, ComposerOptics.DEFAULT_TRANSPARENCY) + "%", "glass");
        View gap = new View(this);
        stats.addView(gap, new LinearLayout.LayoutParams(dp(12), 1));
        stat(stats, "彩虹色散", prefs.getInt(ComposerOptics.DISPERSION_KEY, ComposerOptics.DEFAULT_DISPERSION) + "%", "spark");
        parent.addView(stats);
    }

    private TextView statusRow(LinearLayout parent, String name, String initial) {
        LinearLayout row = row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(20), dp(16), dp(20), dp(16));
        row.addView(label(name, 13, text, true), new LinearLayout.LayoutParams(0, -2, 1));
        TextView value = label(initial, 12, muted, true);
        value.setGravity(Gravity.END);
        row.addView(value);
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
        if (supported) {
            versionStatusValue.setText(installedName + " (" + installedCode + ") · 已验证支持");
            versionStatusValue.setTextColor(okColor);
        } else {
            versionStatusValue.setText(installedName + " (" + installedCode + ") · 未收录已停用");
            versionStatusValue.setTextColor(warnColor);
        }

        SharedPreferences diag = getSharedPreferences(SettingsProvider.DIAG_PREFS, 0);
        int hookBuild = diag.getInt("hook_build", -1);
        int matchedBuild = diag.getInt("matched_build", -1);
        long hookTime = diag.getLong("hook_time", 0L);
        if (hookTime > 0 && hookBuild == installedCode) {
            if (hookBuild == matchedBuild && supported) {
                hookStatusValue.setText("已激活 · 握手正常");
                hookStatusValue.setTextColor(okColor);
            } else {
                hookStatusValue.setText("已注入 · 白名单拦截保护中");
                hookStatusValue.setTextColor(warnColor);
            }
        } else {
            hookStatusValue.setText("待连接（重启 ChatGPT 后刷新）");
            hookStatusValue.setTextColor(muted);
        }
    }

    private void appearance(LinearLayout parent) {
        heading(parent, "外观", "四维光学、120Hz 调度与动态追光，由你决定。");

        if (Build.VERSION.SDK_INT >= 33) {
            sectionLabel(parent, "一键光学预设", "spark");
            LinearLayout presetGrid = column();
            LinearLayout row1 = row();
            presetChip(row1, "苹果标准", "96% 透明 · 标准棱镜", () -> applyOpticalPreset(96, 78, 68, 76, "已应用「苹果标准」预设"));
            View g1 = new View(this);
            row1.addView(g1, new LinearLayout.LayoutParams(dp(10), 1));
            presetChip(row1, "纯净无色散", "98% 透明 · 0% 彩虹边", () -> applyOpticalPreset(98, 74, 0, 68, "已应用「纯净无色散」预设"));
            presetGrid.addView(row1);
            space(presetGrid, 10);
            LinearLayout row2 = row();
            presetChip(row2, "高折光棱镜", "强凸透镜 · 绚丽色散", () -> applyOpticalPreset(96, 96, 95, 92, "已应用「高折光棱镜」预设"));
            View g2 = new View(this);
            row2.addView(g2, new LinearLayout.LayoutParams(dp(10), 1));
            presetChip(row2, "微透柔光", "72% 透明 · 柔和衬字", () -> applyOpticalPreset(72, 58, 32, 70, "已应用「微透柔光」预设"));
            presetGrid.addView(row2);
            parent.addView(presetGrid);
            space(parent, 24);

            sectionLabel(parent, "四维全局液态玻璃光学", "glass");
            LinearLayout optics = card(parent);
            slider(optics, "面板与输入框透明度", ComposerOptics.TRANSPARENCY_KEY,
                    ComposerOptics.DEFAULT_TRANSPARENCY, 0, 100, "%");
            description(optics, "联动输入框、侧栏与弹窗通透度。90% 起输入框完全零雾化透出实时聊天内容。");
            divider(optics);
            slider(optics, "全局边缘折射强度", ComposerOptics.REFRACTION_KEY,
                    ComposerOptics.DEFAULT_REFRACTION, 0, 100, "%");
            description(optics, "统一控制输入框、顶栏胶囊、圆形按钮、侧栏与弹窗拉弯底层画面的幅度。");
            divider(optics);
            slider(optics, "彩虹光谱色散强度", ComposerOptics.DISPERSION_KEY,
                    ComposerOptics.DEFAULT_DISPERSION, 0, 100, "%");
            description(optics, "七波段光谱棱镜强度。设为 0% 可完全关闭彩虹色散边，获得极简纯净水晶。");
            divider(optics);
            slider(optics, "镜面边缘高光强度", ComposerOptics.HIGHLIGHT_KEY,
                    ComposerOptics.DEFAULT_HIGHLIGHT, 0, 100, "%");
            description(optics, "控制玻璃外圈双瓣镜面亮线与焦散反光的锐利亮度。");
            space(parent, 24);
        }

        sectionLabel(parent, "性能、帧率与物理追光", "speed");
        LinearLayout perf = card(parent);
        performanceModePicker(perf);
        if (Build.VERSION.SDK_INT >= 33) {
            divider(perf);
            toggle(perf, "spark", "手机倾斜重力动态追光",
                    "手动开启后，歪斜手机可见 360° 环绕边缘高光与折射摆动，平放与后台零耗电",
                    GravityTilt.PREF_KEY, false);
        }
        space(parent, 24);

        sectionLabel(parent, "流光背景", "flow");
        LinearLayout flow = card(parent);
        slider(flow, "流动速度", "speed", 55, 1, 100, "");
        description(flow, "调节渐变移动的快慢，数值越大，颜色流动越快。");
        divider(flow);
        slider(flow, "色彩强度", "strength", 70, 0, 100, "%");
        description(flow, "调节流光的鲜艳程度。设为 0% 或关闭流光开关均可使用纯原生背景 + 液态玻璃。");
        space(parent, 24);

        boolean liquidOn = Build.VERSION.SDK_INT >= 33
                && prefs.getBoolean(SettingsProvider.LIQUID_GLASS_PREF, true);
        sectionLabel(parent, liquidOn ? "材质开关" : "材质开关与磨砂回退", "glass");
        LinearLayout glass = card(parent);
        if (Build.VERSION.SDK_INT >= 33) {
            toggle(glass, "glass", "液态玻璃",
                    liquidOn
                            ? "全场景实时折射已开启；关闭后可切换并调节传统磨砂回退参数"
                            : "已关闭液态玻璃，下方已展开传统磨砂材质与滚动边缘模糊参数",
                    SettingsProvider.LIQUID_GLASS_PREF, true);
        }
        if (!liquidOn) {
            if (Build.VERSION.SDK_INT >= 33) divider(glass);
            toggle(glass, "glass", "传统磨砂材质（回退）", "关闭液态玻璃时，为侧栏与弹窗提供传统高斯模糊磨砂", "glass_enabled", false);
            divider(glass);
            slider(glass, "传统磨砂模糊半径", "glass_blur", 22, 0, 60, " dp");
            description(glass, "调节传统磨砂的高斯模糊半径。");
            divider(glass);
            slider(glass, "传统磨砂底色浓度", "glass_tint", 38, 0, 100, "%");
            description(glass, "调节传统磨砂混入的底色浓度。");
        }
        space(parent, 24);

        sectionLabel(parent, liquidOn ? "键盘兼容" : "边缘与键盘", liquidOn ? "keyboard" : "shade");
        LinearLayout edges = card(parent);
        if (!liquidOn) {
            toggle(edges, "shade", "原阴影区域磨砂", "传统磨砂模式下将顶底栏滚动黑渐变替换为柔化磨砂", "footer_frosted", true);
            divider(edges);
        }
        toggle(edges, "keyboard", "移除键盘黑色遮罩", "实验功能：将流光延展到键盘下方，启用后收起并重开键盘", "ime_compat", false);
        space(parent, 24);

        sectionLabel(parent, "配置备份与分享（剪贴板 JSON）", "info");
        LinearLayout backupRow = row();
        TextView exportBtn = secondaryAction(backupRow, "导出配置到剪贴板", this::exportConfigToClipboard);
        LinearLayout.LayoutParams expLp = new LinearLayout.LayoutParams(0, -2, 1);
        backupRow.updateViewLayout(exportBtn, expLp);
        View gap = new View(this);
        backupRow.addView(gap, new LinearLayout.LayoutParams(dp(10), 1));
        TextView importBtn = secondaryAction(backupRow, "从剪贴板导入", this::importConfigFromClipboard);
        LinearLayout.LayoutParams impLp = new LinearLayout.LayoutParams(0, -2, 1);
        backupRow.updateViewLayout(importBtn, impLp);
        parent.addView(backupRow);
        note(parent, "无需存储权限，可直接复制 JSON 参数备份或分享给他人一键导入。");
    }

    private void performanceModePicker(LinearLayout parent) {
        LinearLayout box = column();
        box.setPadding(dp(20), dp(18), dp(20), dp(16));
        LinearLayout header = row();
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(label("性能与帧率模式", 15, text, true), new LinearLayout.LayoutParams(0, -2, 1));
        TextView badge = label("", 11, accent, true);
        badge.setPadding(dp(9), dp(4), dp(9), dp(4));
        badge.setBackground(round(accentSoft, 10));
        header.addView(badge);
        box.addView(header);
        space(box, 12);

        LinearLayout track = row();
        track.setPadding(dp(4), dp(4), dp(4), dp(4));
        track.setBackground(round(subtle, 16));
        final String[] titles = {"省电优先", "原画自适应", "始终 120Hz"};
        final String[] badges = {"0fps 休眠", "7 波段原画", "全程满帧"};
        final String[] descs = {
                "推荐：保持清透液态质感，静止阅读 0fps 休眠不发烫、滑动 60fps、3 通道轻量色散。",
                "均衡：静止 16fps 缓慢流光、滑动交互 120Hz、完整 7 波段光谱色散与色彩增强。",
                "极致流畅：全程 120Hz 满帧渲染＋完整 7 波段光谱色散（高刷新率功耗相对较高）。"
        };
        final TextView[] options = new TextView[3];
        final TextView caption = label("", 11, muted, false);

        int initialMode = prefs.getBoolean(FlowModule.HIGH_REFRESH_KEY, false) ? 2
                : (prefs.getBoolean(FlowModule.PERFORMANCE_MODE_KEY, true) ? 0 : 1);

        final Runnable[] refreshRef = new Runnable[1];
        final int[] selected = {initialMode};
        refreshRef[0] = () -> {
            int cur = selected[0];
            badge.setText(badges[cur]);
            caption.setText(descs[cur]);
            for (int i = 0; i < 3; i++) {
                boolean active = i == cur;
                options[i].setTextColor(active ? 0xffffffff : muted);
                options[i].setBackground(active ? round(accent, 12) : null);
            }
        };

        for (int i = 0; i < 3; i++) {
            final int mode = i;
            TextView opt = label(titles[i], 12, muted, true);
            opt.setGravity(Gravity.CENTER);
            opt.setPadding(dp(6), dp(10), dp(6), dp(10));
            opt.setFocusable(true);
            opt.setOnClickListener(v -> {
                if (selected[0] == mode) return;
                selected[0] = mode;
                prefs.edit()
                        .putBoolean(FlowModule.PERFORMANCE_MODE_KEY, mode == 0)
                        .putBoolean(FlowModule.HIGH_REFRESH_KEY, mode == 2)
                        .apply();
                getContentResolver().notifyChange(SettingsProvider.URI, null);
                refreshRef[0].run();
                if (preview != null) preview.invalidate();
                if (liquidNav != null) liquidNav.invalidate();
            });
            options[i] = opt;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            if (i > 0) lp.leftMargin = dp(4);
            track.addView(opt, lp);
        }
        box.addView(track, new LinearLayout.LayoutParams(-1, -2));
        space(box, 10);
        box.addView(caption);
        refreshRef[0].run();
        parent.addView(box, new LinearLayout.LayoutParams(-1, -2));
    }

    private void presetChip(LinearLayout row, String title, String subtitle, Runnable onClick) {
        LinearLayout chip = column();
        chip.setPadding(dp(16), dp(14), dp(16), dp(14));
        chip.setBackground(buttonBackground(surface, accentSoft, 20));
        chip.addView(label(title, 14, text, true));
        space(chip, 4);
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
        heading(parent, "关于", "简单设置，让聊天焕然一新。");
        LinearLayout identity = card(parent);
        identity.setPadding(dp(23), dp(24), dp(23), dp(24));
        LinearLayout titleRow = row();
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        Icon mark = new Icon("flow", accent);
        mark.setPadding(dp(11), dp(11), dp(11), dp(11));
        mark.setBackground(round(accentSoft, 17));
        titleRow.addView(mark, new LinearLayout.LayoutParams(dp(52), dp(52)));
        LinearLayout names = column();
        LinearLayout.LayoutParams namesLp = new LinearLayout.LayoutParams(0, -2, 1);
        namesLp.leftMargin = dp(15);
        names.addView(label("ChatGPT 流光 · 液态玻璃", 18, text, true));
        space(names, 5);
        names.addView(label("FLOW  ·  " + VERSION, 11, muted, true));
        titleRow.addView(names, namesLp);
        identity.addView(titleRow);
        space(identity, 18);
        identity.addView(label("120Hz 原生 VSync 自适应调度、苹果式无雾化光学折射、七波段光谱色散与 2D 弹性水滴交互。", 13, muted, false));
        section(parent, "开始使用", "只需三步");
        LinearLayout guide = card(parent);
        step(guide, "01", "启用模块", "在 LSPosed 中启用「ChatGPT 流光 · 液态玻璃」");
        divider(guide);
        step(guide, "02", "选择作用域", "勾选「ChatGPT」");
        divider(guide);
        step(guide, "03", "重新打开应用", "在概览点击「重启 ChatGPT」，首次使用可允许 Root 或跳转详情页强行停止");
        section(parent, "版本信息", null);
        LinearLayout versions = card(parent);
        info(versions, "模块版本", VERSION);
        divider(versions);
        info(versions, "适配 ChatGPT", "1.2026.307 / 1.2026.314 / 1.2026.321 / 1.2026.328 / 1.2026.335 / 1.2026.342");
        divider(versions);
        info(versions, "构建版本", "2630709 / 2630717 / 2630718 / 2631421 / 2631424 / 2631428 / 2631431 / 2631432 / 2632100 / 2632116 / 2632128 / 2632129 / 2632815 / 2633521 / 2634224");
        divider(versions);
        info(versions, "框架接口", "LSPosed API 102");
        space(parent, 22);
        TextView footer = label("FLOW WITH YOUR CONVERSATION", 10, muted, true);
        footer.setGravity(Gravity.CENTER);
        parent.addView(footer);
    }

    private void stat(LinearLayout row, String title, String value, String icon) {
        LinearLayout box = column();
        box.setPadding(dp(18), dp(17), dp(18), dp(16));
        box.setBackground(round(surface, 24));
        Icon glyph = new Icon(icon, accent);
        box.addView(glyph, new LinearLayout.LayoutParams(dp(21), dp(21)));
        space(box, 13);
        box.addView(label(value, 28, text, true));
        space(box, 3);
        box.addView(label(title, 12, muted, false));
        row.addView(box, new LinearLayout.LayoutParams(0, -2, 1));
    }

    private void toggle(LinearLayout parent, String icon, String title, String subtitle, String key, boolean fallback) {
        LinearLayout row = row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(18), dp(17), dp(14), dp(17));
        row.setMinimumHeight(dp(82));
        Icon glyph = new Icon(icon, accent);
        glyph.setPadding(dp(8), dp(8), dp(8), dp(8));
        glyph.setBackground(round(accentSoft, 13));
        row.addView(glyph, new LinearLayout.LayoutParams(dp(38), dp(38)));
        LinearLayout copy = column();
        LinearLayout.LayoutParams copyLp = new LinearLayout.LayoutParams(0, -2, 1);
        copyLp.leftMargin = dp(13);
        copyLp.rightMargin = dp(10);
        copy.addView(label(title, 15, text, true));
        space(copy, 5);
        TextView caption = label(subtitle, 11, muted, false);
        copy.addView(caption);
        if (key.equals("enabled")) {
            effectLabel = caption;
            caption.setText(prefs.getBoolean(key, fallback) ? "流光背景已开启 · 后台自动暂停" : "流光已关闭 · 液态玻璃仍独立生效");
        }
        row.addView(copy, copyLp);
        Switch control = new Switch(this);
        control.setId(id(key));
        control.setTextOn("");
        control.setTextOff("");
        control.setContentDescription(title);
        control.setSwitchMinWidth(dp(54));
        control.setSwitchPadding(0);
        control.setPadding(0, 0, 0, 0);
        GradientDrawable thumb = round(0xffffffff, 20);
        thumb.setSize(dp(24), dp(24));
        control.setThumbDrawable(new InsetDrawable(thumb, dp(3)));
        StateListDrawable track = new StateListDrawable();
        GradientDrawable on = round(0xff2962f6, 18), off = round(dark ? 0xff484c58 : 0xffdfe2ea, 18);
        on.setSize(dp(54), dp(30));
        off.setSize(dp(54), dp(30));
        track.addState(new int[]{android.R.attr.state_checked}, on);
        track.addState(new int[]{}, off);
        control.setTrackDrawable(track);
        try {
            Switch.class.getMethod("setSplitTrack", boolean.class).invoke(control, false);
        } catch (ReflectiveOperationException ignored) {}
        control.setChecked(prefs.getBoolean(key, fallback));
        control.setOnCheckedChangeListener((button, checked) -> save(key, checked));
        row.addView(control, new LinearLayout.LayoutParams(dp(56), dp(48)));
        row.setOnClickListener(v -> control.toggle());
        parent.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    private void slider(LinearLayout parent, String title, String key, int fallback, int minimum, int maximum, String unit) {
        LinearLayout box = column();
        box.setPadding(dp(20), dp(18), dp(20), dp(10));
        LinearLayout labels = row();
        labels.setGravity(Gravity.CENTER_VERTICAL);
        labels.addView(label(title, 14, text, true), new LinearLayout.LayoutParams(0, -2, 1));
        int value = Palette.clamp(prefs.getInt(key, fallback), minimum, maximum);
        TextView valueLabel = label(value + unit, 12, accent, true);
        valueLabel.setGravity(Gravity.CENTER);
        valueLabel.setMinWidth(dp(48));
        valueLabel.setPadding(dp(10), dp(5), dp(10), dp(5));
        valueLabel.setBackground(round(accentSoft, 10));
        labels.addView(valueLabel);
        box.addView(labels);
        SeekBar bar = new SeekBar(this);
        bar.setId(id(key));
        bar.setMax(maximum - minimum);
        bar.setPadding(dp(6), dp(8), dp(6), dp(8));
        android.graphics.drawable.Drawable rail = new SliderRail(dark ? 0xff393d48 : 0xffe9ecf4), fill = new SliderRail(accent);
        LayerDrawable progress = new LayerDrawable(new android.graphics.drawable.Drawable[]{rail, new ClipDrawable(fill, Gravity.LEFT, ClipDrawable.HORIZONTAL)});
        progress.setId(0, android.R.id.background);
        progress.setId(1, android.R.id.progress);
        bar.setProgressDrawable(progress);
        GradientDrawable thumb = round(accent, 12);
        thumb.setSize(dp(20), dp(20));
        bar.setThumb(thumb);
        bar.setThumbOffset(dp(10));
        bar.setProgress(value - minimum);
        bar.setContentDescription(title + "，" + value + unit);
        box.addView(bar, new LinearLayout.LayoutParams(-1, dp(44)));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seek, int progress, boolean fromUser) {
                int next = progress + minimum;
                valueLabel.setText(next + unit);
                seek.setContentDescription(title + "，" + next + unit);
                if (fromUser) save(key, next);
            }
            @Override public void onStartTrackingTouch(SeekBar seek) {}
            @Override public void onStopTrackingTouch(SeekBar seek) {}
        });
        parent.addView(box, new LinearLayout.LayoutParams(-1, -2));
    }

    private void save(String key, Object value) {
        SharedPreferences.Editor edit = prefs.edit();
        if (value instanceof Boolean) edit.putBoolean(key, (Boolean) value);
        else edit.putInt(key, (Integer) value);
        edit.apply();
        if (key.equals(ComposerOptics.TRANSPARENCY_KEY) || key.equals(ComposerOptics.REFRACTION_KEY)
                || key.equals(ComposerOptics.DISPERSION_KEY) || key.equals(ComposerOptics.HIGHLIGHT_KEY)) {
            readComposerOptics();
        }
        if (key.equals(GravityTilt.PREF_KEY) || key.equals(SettingsProvider.LIQUID_GLASS_PREF)) {
            syncPreviewSensor();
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
        restartButton.setEnabled(!busy);
        restartButton.setAlpha(busy ? .62f : 1f);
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
        out.putIntArray("offsets", offsets);
        super.onSaveInstanceState(out);
    }

    private void step(LinearLayout parent, String number, String title, String subtitle) {
        LinearLayout row = row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(20), dp(18), dp(20), dp(18));
        TextView n = label(number, 13, accent, true);
        n.setGravity(Gravity.CENTER);
        n.setBackground(round(accentSoft, 12));
        row.addView(n, new LinearLayout.LayoutParams(dp(35), dp(35)));
        LinearLayout copy = column();
        copy.addView(label(title, 14, text, true));
        space(copy, 5);
        copy.addView(label(subtitle, 12, muted, false));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        lp.leftMargin = dp(14);
        row.addView(copy, lp);
        parent.addView(row);
    }

    private void info(LinearLayout parent, String name, String value) {
        LinearLayout row = row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(20), dp(18), dp(20), dp(18));
        row.addView(label(name, 13, text, false), new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(label(value, 12, muted, false));
        parent.addView(row);
    }

    private void section(LinearLayout parent, String title, String subtitle) {
        space(parent, 26);
        LinearLayout row = row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(label(title, 18, text, true), new LinearLayout.LayoutParams(0, -2, 1));
        if (subtitle != null) row.addView(label(subtitle, 11, muted, false));
        parent.addView(row);
        space(parent, 13);
    }

    private void sectionLabel(LinearLayout parent, String title, String icon) {
        LinearLayout row = row();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(3), 0, 0, 0);
        row.addView(new Icon(icon, muted), new LinearLayout.LayoutParams(dp(16), dp(16)));
        TextView label = label(title, 12, muted, true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = dp(7);
        row.addView(label, lp);
        parent.addView(row);
        space(parent, 12);
    }

    private void note(LinearLayout parent, String value) {
        TextView note = label(value, 11, muted, false);
        note.setPadding(dp(6), dp(11), dp(6), dp(24));
        parent.addView(note);
    }

    private void description(LinearLayout parent, String value) {
        TextView note = label(value, 12, muted, false);
        note.setPadding(dp(20), 0, dp(20), dp(18));
        parent.addView(note);
    }

    private LinearLayout card(LinearLayout parent) {
        LinearLayout card = column();
        card.setBackground(round(surface, 24));
        parent.addView(card, new LinearLayout.LayoutParams(-1, -2));
        return card;
    }

    private void divider(LinearLayout parent) {
        View v = new View(this);
        v.setBackgroundColor(line);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(1));
        lp.leftMargin = dp(20);
        lp.rightMargin = dp(20);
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

    private TextView action(LinearLayout parent, String title, Runnable click) {
        TextView button = label(title, 15, 0xffffffff, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(20), dp(17), dp(20), dp(17));
        button.setBackground(buttonBackground(0xff2962f6, 0xff1b4ed8, 22));
        button.setOnClickListener(v -> click.run());
        button.setFocusable(true);
        parent.addView(button, new LinearLayout.LayoutParams(-1, -2));
        return button;
    }

    private TextView secondaryAction(LinearLayout parent, String title, Runnable click) {
        TextView button = label(title, 13, accent, true);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(14), dp(15), dp(14), dp(15));
        button.setBackground(buttonBackground(surface, accentSoft, 20));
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
        private final Path clip = new Path();
        private final RectF bounds = new RectF();
        private final RectF composerBounds = new RectF();
        private final RectF trackBounds = new RectF();
        private final RectF tabBounds = new RectF();
        private final RectF btnBounds = new RectF();
        private final RectF sampleChip = new RectF();
        private final Paint composerFallback = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint samplePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private View composer, topLeftBtn, topRightBtn, modeTrackView, tabChatView, tabWorkView;
        private int selectedTab = 0;
        private float tabProgress = 0f;
        private float tabPulse = 0f;
        private ValueAnimator tabAnim;
        private float scrollOffsetY = 0f;
        private float lastTouchY;

        Preview() { super(MainActivity.this); }

        void toggleModeTab(TextView chatLabel, TextView workLabel) {
            selectedTab = 1 - selectedTab;
            chatLabel.setTextColor(selectedTab == 0 ? text : muted);
            workLabel.setTextColor(selectedTab == 1 ? text : muted);
            if (tabAnim != null) tabAnim.cancel();
            final float start = tabProgress;
            final float end = selectedTab;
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
                tabPulse = (float) Math.sin(f * Math.PI) * 0.75f;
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
            clip.addRoundRect(bounds, dp(28), dp(28), Path.Direction.CW);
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

            drawPreviewBackdrop(canvas, on, base, speed, strength, time);

            LiquidGlassRenderer.BackdropRecorder recorder = (rec, left, top, right, bottom) -> {
                drawPreviewBackdrop(rec, on, base, speed, strength, time);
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
                if (modeTrackView != null && modeTrackView.getWidth() > 0 && tabChatView != null && tabWorkView != null) {
                    viewRectInPreview(modeTrackView, trackBounds);
                    float tr = trackBounds.height() * 0.5f;
                    material.draw(canvas, "prevTrack", trackBounds, tr, tr, 0, 0, renderer, getWidth(), getHeight(),
                            base, base, speed, strength, time, density, blurDp, tintPct, false, null, null,
                            liquid ? GlassPolicy.MODE_TRACK : GlassPolicy.NONE, 0, sx, sy, 0, 0, composerOptics, frosted, powerSave, recorder);
                    float halfW = (trackBounds.width() - dp(8)) * 0.5f;
                    float left = trackBounds.left + dp(4) + tabProgress * halfW;
                    tabBounds.set(left, trackBounds.top + dp(3), left + halfW, trackBounds.bottom - dp(3));
                    float sr = tabBounds.height() * 0.5f;
                    material.draw(canvas, "prevSelector", tabBounds, sr, sr, 0, 0, renderer, getWidth(), getHeight(),
                            base, base, speed, strength, time, density, blurDp, tintPct, true, null, null,
                            liquid ? GlassPolicy.SELECTED_TAB : GlassPolicy.NONE, tabPulse, sx, sy, 0, 0, composerOptics, frosted, powerSave, recorder);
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
            }
            canvas.restoreToCount(save);

            boolean activeAnim = sandboxPress.animating(time) || (tabAnim != null && tabAnim.isRunning());
            if (hasWindowFocus() && getVisibility() == VISIBLE && (activeAnim || (on && strength > 0 && (!powerSave || highFps)))) {
                if (activeAnim || highFps) postInvalidateOnAnimation();
                else postInvalidateDelayed(60);
            }
        }

        private void drawPreviewBackdrop(Canvas c, boolean on, int base, int speed, int strength, long time) {
            renderer.drawAt(c, getWidth(), getHeight(), base, base, on, speed, strength, time);
            // Draw crisp simulated message cards & colorful pills that slide with scrollOffsetY
            // across both the top capsule and bottom composer so refraction & 7-band dispersion are vivid.
            float w = getWidth();
            float yShift = scrollOffsetY;
            samplePaint.setColor(dark ? 0x663b82f6 : 0x522563eb);
            sampleChip.set(dp(26), dp(36) + yShift, dp(164), dp(58) + yShift);
            c.drawRoundRect(sampleChip, dp(11), dp(11), samplePaint);

            samplePaint.setColor(dark ? 0x58ec4899 : 0x45db2777);
            sampleChip.set(w - dp(158), dp(42) + yShift, w - dp(28), dp(64) + yShift);
            c.drawRoundRect(sampleChip, dp(11), dp(11), samplePaint);

            if (composer != null && composer.getTop() > 0) {
                float cy = composer.getTop() + dp(6) + yShift;
                samplePaint.setColor(dark ? 0x682563eb : 0x552563eb);
                sampleChip.set(dp(34), cy - dp(12), dp(172), cy + dp(10));
                c.drawRoundRect(sampleChip, dp(11), dp(11), samplePaint);

                samplePaint.setColor(dark ? 0x5ca855f7 : 0x488b5cf6);
                sampleChip.set(w - dp(164), cy - dp(6), w - dp(32), cy + dp(16));
                c.drawRoundRect(sampleChip, dp(11), dp(11), samplePaint);

                samplePaint.setColor(dark ? 0x5010b981 : 0x42059669);
                sampleChip.set(w * 0.30f, cy + dp(24), w * 0.72f, cy + dp(44));
                c.drawRoundRect(sampleChip, dp(10), dp(10), samplePaint);
            }
        }

        @Override public void onWindowFocusChanged(boolean focused) {
            super.onWindowFocusChanged(focused);
            if (focused) invalidate();
        }
    }

    private final class SliderRail extends android.graphics.drawable.Drawable {
        private final Paint paint = new Paint(3);
        SliderRail(int color) { paint.setColor(color); }
        @Override public void draw(Canvas canvas) {
            android.graphics.Rect b = getBounds();
            float y = b.exactCenterY();
            canvas.drawRoundRect(new RectF(b.left, y - dp(2), b.right, y + dp(2)), dp(2), dp(2), paint);
        }
        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); invalidateSelf(); }
        @Override public void setColorFilter(android.graphics.ColorFilter filter) { paint.setColorFilter(filter); invalidateSelf(); }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
        @Override public int getIntrinsicHeight() { return dp(4); }
    }

    /** Small monochrome line icons, drawn at any density without a font dependency. */
    private final class Icon extends View {
        private final String kind;
        private final Paint paint = new Paint(3);
        private final Path path = new Path();

        Icon(String kind, int color) {
            super(MainActivity.this);
            this.kind = kind;
            paint.setColor(color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.8f);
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
            } else {
                path.moveTo(9, 6); path.lineTo(15, 12); path.lineTo(9, 18); canvas.drawPath(path, paint);
            }
            canvas.restoreToCount(saved);
        }
    }
}
