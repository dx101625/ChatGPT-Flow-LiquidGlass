package app.chatgpt.flow;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Binder;
import android.os.ParcelFileDescriptor;
import java.io.File;
import java.io.FileNotFoundException;

/** Public, read-only visual preferences, cross-process wallpaper stream, and hook heartbeat diagnostics. */
public final class SettingsProvider extends ContentProvider {
    public static final Uri URI = Uri.parse("content://io.github.dx101625.chatgptflow.liquidglass.settings/config");
    public static final String PREFS = "appearance";
    public static final String DIAG_PREFS = "diagnostics";
    static final String LIQUID_GLASS_PREF = "liquid_glass_independent";
    static final String BUBBLE_GLASS_KEY = "bubble_glass_enabled";
    static final String CODE_BLOCK_GLASS_KEY = "code_block_glass_enabled";
    static final String AI_THINKING_RIM_KEY = "ai_thinking_rim_enabled";
    static final String TYPING_EFFECTS_KEY = "typing_effects_enabled";
    private static final String CLEAR_UPGRADE_PREF = "apple_liquid_clear_v1";

    static synchronized void ensureClearDefaults(SharedPreferences prefs) {
        if (prefs.getBoolean(CLEAR_UPGRADE_PREF, false)) return;
        SharedPreferences.Editor editor = prefs.edit().putBoolean(CLEAR_UPGRADE_PREF, true);
        if (!prefs.contains(LIQUID_GLASS_PREF)) {
            editor.putBoolean(LIQUID_GLASS_PREF, true);
        }
        int savedTransparency = prefs.getInt(ComposerOptics.TRANSPARENCY_KEY, -1);
        if (savedTransparency < 0 || savedTransparency == 92) {
            editor.putInt(ComposerOptics.TRANSPARENCY_KEY, ComposerOptics.DEFAULT_TRANSPARENCY);
        }
        int savedRefraction = prefs.getInt(ComposerOptics.REFRACTION_KEY, -1);
        if (savedRefraction < 0 || savedRefraction == 72) {
            editor.putInt(ComposerOptics.REFRACTION_KEY, ComposerOptics.DEFAULT_REFRACTION);
        }
        editor.apply();
    }

    static synchronized boolean liquidGlassEnabled(SharedPreferences prefs) {
        ensureClearDefaults(prefs);
        if (!prefs.contains(LIQUID_GLASS_PREF)) {
            boolean previous = prefs.getBoolean("glass_enabled", GlassPolicy.DEFAULT_FROSTED) && prefs.getBoolean("liquid_glass", true);
            prefs.edit().putBoolean(LIQUID_GLASS_PREF, previous).apply();
            return previous;
        }
        return prefs.getBoolean(LIQUID_GLASS_PREF, true);
    }

    @Override public boolean onCreate() { return true; }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
        if (uri == null || !URI.getAuthority().equals(uri.getAuthority()) || !URI.getPath().equals(uri.getPath())) {
            throw new IllegalArgumentException("Unknown URI");
        }
        Context context = getContext();
        recordHookHeartbeatIfAuthentic(context, uri);
        SharedPreferences p = context.getSharedPreferences(PREFS, 0);
        ensureClearDefaults(p);
        MatrixCursor c = new MatrixCursor(new String[]{
                "enabled", "speed", "strength", "ime_compat",
                "glass_enabled", "glass_blur", "glass_tint", "footer_frosted", "liquid_glass",
                ComposerOptics.TRANSPARENCY_KEY, ComposerOptics.REFRACTION_KEY,
                ComposerOptics.DISPERSION_KEY, ComposerOptics.HIGHLIGHT_KEY,
                FlowModule.HIGH_REFRESH_KEY, GravityTilt.PREF_KEY, FlowModule.PERFORMANCE_MODE_KEY,
                Palette.BG_MODE_KEY, Palette.FLOW_THEME_KEY,
                Palette.WALLPAPER_BLUR_KEY, Palette.WALLPAPER_VEIL_KEY,
                Palette.WALLPAPER_VERSION_KEY, Palette.WALLPAPER_DARK_VERSION_KEY,
                BUBBLE_GLASS_KEY, CODE_BLOCK_GLASS_KEY, AI_THINKING_RIM_KEY, TYPING_EFFECTS_KEY
        });
        c.addRow(new Object[]{
                p.getBoolean("enabled", true) ? 1 : 0,
                Palette.clamp(p.getInt("speed", 55), 1, 100),
                Palette.clamp(p.getInt("strength", 70), 0, 100),
                p.getBoolean("ime_compat", false) ? 1 : 0,
                p.getBoolean("glass_enabled", GlassPolicy.DEFAULT_FROSTED) ? 1 : 0,
                Palette.clamp(p.getInt("glass_blur", GlassPolicy.DEFAULT_BLUR_DP), 0, 60),
                Palette.clamp(p.getInt("glass_tint", GlassPolicy.DEFAULT_TINT), 0, 100),
                p.getBoolean("footer_frosted", true) ? 1 : 0,
                liquidGlassEnabled(p) ? 1 : 0,
                Palette.clamp(p.getInt(ComposerOptics.TRANSPARENCY_KEY, ComposerOptics.DEFAULT_TRANSPARENCY), 0, 100),
                Palette.clamp(p.getInt(ComposerOptics.REFRACTION_KEY, ComposerOptics.DEFAULT_REFRACTION), 0, 100),
                Palette.clamp(p.getInt(ComposerOptics.DISPERSION_KEY, ComposerOptics.DEFAULT_DISPERSION), 0, 100),
                Palette.clamp(p.getInt(ComposerOptics.HIGHLIGHT_KEY, ComposerOptics.DEFAULT_HIGHLIGHT), 0, 100),
                p.getBoolean(FlowModule.HIGH_REFRESH_KEY, false) ? 1 : 0,
                p.getBoolean(GravityTilt.PREF_KEY, false) ? 1 : 0,
                p.getBoolean(FlowModule.PERFORMANCE_MODE_KEY, true) ? 1 : 0,
                Palette.normalizeBgMode(p.getString(Palette.BG_MODE_KEY, Palette.BG_MODE_FLOW)),
                Palette.normalizeTheme(p.getString(Palette.FLOW_THEME_KEY, Palette.THEME_AURORA)),
                Palette.clamp(p.getInt(Palette.WALLPAPER_BLUR_KEY, Palette.DEFAULT_WALLPAPER_BLUR), 0, 25),
                Palette.clamp(p.getInt(Palette.WALLPAPER_VEIL_KEY, Palette.DEFAULT_WALLPAPER_VEIL), 0, 70),
                WallpaperStore.hasWallpaper(context, false) ? p.getLong(Palette.WALLPAPER_VERSION_KEY, 0L) : 0L,
                WallpaperStore.hasWallpaper(context, true) ? p.getLong(Palette.WALLPAPER_DARK_VERSION_KEY, 0L) : 0L,
                p.getBoolean(BUBBLE_GLASS_KEY, true) ? 1 : 0,
                p.getBoolean(CODE_BLOCK_GLASS_KEY, true) ? 1 : 0,
                p.getBoolean(AI_THINKING_RIM_KEY, true) ? 1 : 0,
                p.getBoolean(TYPING_EFFECTS_KEY, true) ? 1 : 0
        });
        c.setNotificationUri(context.getContentResolver(), URI);
        return c;
    }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (uri == null || !URI.getAuthority().equals(uri.getAuthority())) {
            throw new FileNotFoundException("Unknown wallpaper URI");
        }
        String path = uri.getPath();
        boolean darkSlot;
        if ("/wallpaper".equals(path)) {
            darkSlot = false;
        } else if ("/wallpaper_dark".equals(path)) {
            darkSlot = true;
        } else {
            throw new FileNotFoundException("Unknown wallpaper URI");
        }
        if (!"r".equals(mode)) {
            throw new SecurityException("Read-only wallpaper stream");
        }
        Context context = getContext();
        if (context == null || !isAuthorizedWallpaperCaller(context)) {
            throw new SecurityException("Unauthorized wallpaper caller");
        }
        File file = WallpaperStore.wallpaperFile(context, darkSlot);
        if (!file.isFile() || file.length() <= 0L) {
            throw new FileNotFoundException("No custom wallpaper configured");
        }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    private boolean isAuthorizedWallpaperCaller(Context context) {
        int callingUid = Binder.getCallingUid();
        if (callingUid == android.os.Process.myUid()) return true;
        try {
            String[] pkgs = context.getPackageManager().getPackagesForUid(callingUid);
            if (pkgs != null) {
                for (String pkg : pkgs) {
                    if ("com.openai.chatgpt".equals(pkg)) return true;
                }
            }
        } catch (RuntimeException ignored) {
        }
        return false;
    }

    private void recordHookHeartbeatIfAuthentic(Context context, Uri uri) {
        String hookBuildStr = uri.getQueryParameter("hook_build");
        if (hookBuildStr == null || context == null) return;
        try {
            int callingUid = Binder.getCallingUid();
            String[] pkgs = context.getPackageManager().getPackagesForUid(callingUid);
            boolean fromChatGpt = false;
            if (pkgs != null) {
                for (String pkg : pkgs) {
                    if ("com.openai.chatgpt".equals(pkg)) {
                        fromChatGpt = true;
                        break;
                    }
                }
            }
            if (!fromChatGpt) return;
            int hookBuild = Integer.parseInt(hookBuildStr);
            String matchedStr = uri.getQueryParameter("matched_build");
            int matchedBuild = matchedStr == null ? 0 : Integer.parseInt(matchedStr);
            String compatMode = uri.getQueryParameter("compat_mode");
            if (compatMode == null || compatMode.isEmpty()) {
                compatMode = matchedBuild == hookBuild && matchedBuild > 0 ? "exact" : (matchedBuild > 0 ? "isomorphic" : "auto");
            }
            context.getSharedPreferences(DIAG_PREFS, 0).edit()
                    .putInt("hook_build", hookBuild)
                    .putInt("matched_build", matchedBuild)
                    .putString("compat_mode", compatMode)
                    .putLong("hook_time", System.currentTimeMillis())
                    .apply();
        } catch (RuntimeException ignored) {
        }
    }

    @Override public String getType(Uri uri) {
        if (uri != null && ("/wallpaper".equals(uri.getPath()) || "/wallpaper_dark".equals(uri.getPath()))) {
            return "image/jpeg";
        }
        return "vnd.android.cursor.item/vnd.chatgpt.flow.config";
    }
    @Override public Uri insert(Uri u, ContentValues v) { throw new UnsupportedOperationException("Read only"); }
    @Override public int delete(Uri u, String s, String[] a) { throw new UnsupportedOperationException("Read only"); }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { throw new UnsupportedOperationException("Read only"); }
}
