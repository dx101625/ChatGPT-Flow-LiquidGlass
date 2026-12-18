package app.chatgpt.flow;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Binder;

/** Public, read-only visual preferences and verified ChatGPT hook heartbeat diagnostics. */
public final class SettingsProvider extends ContentProvider {
    public static final Uri URI = Uri.parse("content://io.github.dx101625.chatgptflow.liquidglass.settings/config");
    public static final String PREFS = "appearance";
    public static final String DIAG_PREFS = "diagnostics";
    static final String LIQUID_GLASS_PREF = "liquid_glass_independent";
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
            boolean previous = prefs.getBoolean("glass_enabled", true) && prefs.getBoolean("liquid_glass", true);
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
                FlowModule.HIGH_REFRESH_KEY, GravityTilt.PREF_KEY, FlowModule.PERFORMANCE_MODE_KEY
        });
        c.addRow(new Object[]{
                p.getBoolean("enabled", true) ? 1 : 0,
                Palette.clamp(p.getInt("speed", 55), 1, 100),
                Palette.clamp(p.getInt("strength", 70), 0, 100),
                p.getBoolean("ime_compat", false) ? 1 : 0,
                p.getBoolean("glass_enabled", true) ? 1 : 0,
                Palette.clamp(p.getInt("glass_blur", 22), 0, 60),
                Palette.clamp(p.getInt("glass_tint", 38), 0, 100),
                p.getBoolean("footer_frosted", true) ? 1 : 0,
                liquidGlassEnabled(p) ? 1 : 0,
                Palette.clamp(p.getInt(ComposerOptics.TRANSPARENCY_KEY, ComposerOptics.DEFAULT_TRANSPARENCY), 0, 100),
                Palette.clamp(p.getInt(ComposerOptics.REFRACTION_KEY, ComposerOptics.DEFAULT_REFRACTION), 0, 100),
                Palette.clamp(p.getInt(ComposerOptics.DISPERSION_KEY, ComposerOptics.DEFAULT_DISPERSION), 0, 100),
                Palette.clamp(p.getInt(ComposerOptics.HIGHLIGHT_KEY, ComposerOptics.DEFAULT_HIGHLIGHT), 0, 100),
                p.getBoolean(FlowModule.HIGH_REFRESH_KEY, false) ? 1 : 0,
                p.getBoolean(GravityTilt.PREF_KEY, false) ? 1 : 0,
                p.getBoolean(FlowModule.PERFORMANCE_MODE_KEY, true) ? 1 : 0
        });
        c.setNotificationUri(context.getContentResolver(), URI);
        return c;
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

    @Override public String getType(Uri uri) { return "vnd.android.cursor.item/vnd.chatgpt.flow.config"; }
    @Override public Uri insert(Uri u, ContentValues v) { throw new UnsupportedOperationException("Read only"); }
    @Override public int delete(Uri u, String s, String[] a) { throw new UnsupportedOperationException("Read only"); }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { throw new UnsupportedOperationException("Read only"); }
}
