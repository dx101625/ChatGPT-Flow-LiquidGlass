package app.chatgpt.flow;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure-Java JSON serializer and validator for exporting and importing visual settings
 * via the system clipboard without requiring storage permissions or Android JSON stubs.
 */
public final class ConfigBackup {
    public static final String FORMAT_ID = "chatgpt-flow-liquidglass";
    public static final int SCHEMA_VERSION = 2;

    private static final String[] BOOL_KEYS = {
            "enabled", "glass_enabled", SettingsProvider.LIQUID_GLASS_PREF,
            "footer_frosted", "ime_compat", FlowModule.PERFORMANCE_MODE_KEY,
            FlowModule.HIGH_REFRESH_KEY, GravityTilt.PREF_KEY,
            SettingsProvider.BUBBLE_GLASS_KEY, SettingsProvider.CODE_BLOCK_GLASS_KEY,
            SettingsProvider.AI_THINKING_RIM_KEY, SettingsProvider.TYPING_EFFECTS_KEY
    };
    private static final boolean[] BOOL_DEFAULTS = {
            true, GlassPolicy.DEFAULT_FROSTED, true, true, false, true, false, false,
            true, true, true, true
    };

    private static final String[] INT_KEYS = {
            "speed", "strength", "glass_blur", "glass_tint",
            ComposerOptics.TRANSPARENCY_KEY, ComposerOptics.REFRACTION_KEY,
            ComposerOptics.DISPERSION_KEY, ComposerOptics.HIGHLIGHT_KEY,
            Palette.WALLPAPER_BLUR_KEY, Palette.WALLPAPER_VEIL_KEY
    };
    private static final int[] INT_DEFAULTS = {
            55, 70, GlassPolicy.DEFAULT_BLUR_DP, GlassPolicy.DEFAULT_TINT,
            ComposerOptics.DEFAULT_TRANSPARENCY, ComposerOptics.DEFAULT_REFRACTION,
            ComposerOptics.DEFAULT_DISPERSION, ComposerOptics.DEFAULT_HIGHLIGHT,
            Palette.DEFAULT_WALLPAPER_BLUR, Palette.DEFAULT_WALLPAPER_VEIL
    };
    private static final int[] INT_MIN = {1, 0, 0, 0, 0, 0, 0, 0, 0, 0};
    private static final int[] INT_MAX = {100, 100, 60, 100, 100, 100, 100, 100, 25, 70};

    private static final String[] STRING_KEYS = {
            Palette.BG_MODE_KEY, Palette.FLOW_THEME_KEY
    };
    private static final String[] STRING_DEFAULTS = {
            Palette.BG_MODE_FLOW, Palette.THEME_AURORA
    };

    private static final Pattern ENTRY_PATTERN = Pattern.compile(
            "\"([a-zA-Z0-9_]+)\"\\s*:\\s*(true|false|-?\\d+|\"[^\"]*\")");

    private ConfigBackup() {}

    public static String serialize(Map<String, Object> values) {
        StringBuilder sb = new StringBuilder(384);
        sb.append("{\n");
        sb.append("  \"format\": \"").append(FORMAT_ID).append("\",\n");
        sb.append("  \"schema\": ").append(SCHEMA_VERSION);
        for (int i = 0; i < BOOL_KEYS.length; i++) {
            String key = BOOL_KEYS[i];
            Object v = values == null ? null : values.get(key);
            boolean b = v instanceof Boolean ? (Boolean) v : BOOL_DEFAULTS[i];
            sb.append(",\n  \"").append(key).append("\": ").append(b);
        }
        for (int i = 0; i < INT_KEYS.length; i++) {
            String key = INT_KEYS[i];
            Object v = values == null ? null : values.get(key);
            int n = v instanceof Number ? ((Number) v).intValue() : INT_DEFAULTS[i];
            n = Palette.clamp(n, INT_MIN[i], INT_MAX[i]);
            sb.append(",\n  \"").append(key).append("\": ").append(n);
        }
        for (int i = 0; i < STRING_KEYS.length; i++) {
            String key = STRING_KEYS[i];
            Object v = values == null ? null : values.get(key);
            String s = v instanceof String ? normalizeString(key, (String) v) : STRING_DEFAULTS[i];
            sb.append(",\n  \"").append(key).append("\": \"").append(s).append("\"");
        }
        sb.append("\n}");
        return sb.toString();
    }

    private static String normalizeString(String key, String raw) {
        if (Palette.BG_MODE_KEY.equals(key)) return Palette.normalizeBgMode(raw);
        if (Palette.FLOW_THEME_KEY.equals(key)) return Palette.normalizeTheme(raw);
        return raw == null ? "" : raw;
    }

    /**
     * Parses and clamps known settings from a JSON payload.
     * Returns null if the input is not a valid configuration object or contains zero recognized keys.
     */
    public static Map<String, Object> parse(String json) {
        if (json == null) return null;
        String trimmed = json.trim();
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) return null;

        Map<String, String> raw = new LinkedHashMap<>();
        Matcher matcher = ENTRY_PATTERN.matcher(trimmed);
        while (matcher.find()) {
            raw.put(matcher.group(1), matcher.group(2));
        }
        if (raw.containsKey("format") && !("\"" + FORMAT_ID + "\"").equals(raw.get("format"))) {
            return null;
        }

        Map<String, Object> parsed = new LinkedHashMap<>();
        for (int i = 0; i < BOOL_KEYS.length; i++) {
            String key = BOOL_KEYS[i];
            String token = raw.get(key);
            if ("true".equals(token) || "false".equals(token)) {
                parsed.put(key, Boolean.parseBoolean(token));
            }
        }
        for (int i = 0; i < INT_KEYS.length; i++) {
            String key = INT_KEYS[i];
            String token = raw.get(key);
            if (token != null && !token.startsWith("\"") && !"true".equals(token) && !"false".equals(token)) {
                try {
                    int value = Integer.parseInt(token);
                    parsed.put(key, Palette.clamp(value, INT_MIN[i], INT_MAX[i]));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        for (int i = 0; i < STRING_KEYS.length; i++) {
            String key = STRING_KEYS[i];
            String token = raw.get(key);
            if (token != null && token.length() >= 2 && token.startsWith("\"") && token.endsWith("\"")) {
                String unquoted = token.substring(1, token.length() - 1);
                parsed.put(key, normalizeString(key, unquoted));
            }
        }
        return parsed.isEmpty() ? null : parsed;
    }

    static String exportPreferences(android.content.SharedPreferences prefs) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < BOOL_KEYS.length; i++) {
            map.put(BOOL_KEYS[i], prefs.getBoolean(BOOL_KEYS[i], BOOL_DEFAULTS[i]));
        }
        for (int i = 0; i < INT_KEYS.length; i++) {
            map.put(INT_KEYS[i], prefs.getInt(INT_KEYS[i], INT_DEFAULTS[i]));
        }
        for (int i = 0; i < STRING_KEYS.length; i++) {
            map.put(STRING_KEYS[i], prefs.getString(STRING_KEYS[i], STRING_DEFAULTS[i]));
        }
        return serialize(map);
    }

    static boolean importPreferences(android.content.SharedPreferences prefs, String json) {
        Map<String, Object> parsed = parse(json);
        if (parsed == null) return false;
        android.content.SharedPreferences.Editor editor = prefs.edit();
        for (Map.Entry<String, Object> entry : parsed.entrySet()) {
            Object val = entry.getValue();
            if (val instanceof Boolean) editor.putBoolean(entry.getKey(), (Boolean) val);
            else if (val instanceof Integer) editor.putInt(entry.getKey(), (Integer) val);
            else if (val instanceof String) editor.putString(entry.getKey(), (String) val);
        }
        editor.apply();
        return true;
    }
}
