import app.chatgpt.flow.ComposerOptics;
import app.chatgpt.flow.ConfigBackup;
import app.chatgpt.flow.Palette;
import java.util.HashMap;
import java.util.Map;

class ConfigBackupTest {
    static void ok(boolean cond, String label) {
        if (!cond) throw new AssertionError(label);
    }

    public static void main(String[] args) {
        Map<String, Object> defaults = ConfigBackup.parse(ConfigBackup.serialize(null));
        ok(Boolean.TRUE.equals(defaults.get("glass_enabled")), "Default 12L frost is enabled");
        ok(Integer.valueOf(22).equals(defaults.get("glass_blur")), "Default blur is 22dp");
        ok(Integer.valueOf(38).equals(defaults.get("glass_tint")), "Default tint is 38 percent");
        Map<String, Object> input = new HashMap<>();
        input.put("enabled", false);
        input.put("liquid_glass_independent", true);
        input.put("performance_mode", false);
        input.put("high_refresh_rate", true);
        input.put("sensor_tilt", true);
        input.put("bubble_glass_enabled", false);
        input.put("code_block_glass_enabled", true);
        input.put("ai_thinking_rim_enabled", false);
        input.put("speed", 80);
        input.put("strength", 45);
        input.put("glass_enabled", false);
        input.put("glass_tint", 6);
        input.put("glass_blur", 95); // clamped to 60
        input.put(Palette.WALLPAPER_BLUR_KEY, 40); // clamped to 25
        input.put(Palette.WALLPAPER_VEIL_KEY, 95); // clamped to 70
        input.put(Palette.BG_MODE_KEY, Palette.BG_MODE_MATERIAL_YOU);
        input.put(Palette.FLOW_THEME_KEY, Palette.THEME_NEBULA);
        input.put(ComposerOptics.TRANSPARENCY_KEY, 98);
        input.put(ComposerOptics.REFRACTION_KEY, 74);
        input.put(ComposerOptics.DISPERSION_KEY, 0);
        input.put(ComposerOptics.HIGHLIGHT_KEY, 88);

        String json = ConfigBackup.serialize(input);
        Map<String, Object> parsed = ConfigBackup.parse(json);
        ok(parsed != null, "Serialized JSON parses cleanly");
        ok(Boolean.FALSE.equals(parsed.get("enabled")), "Preserves decoupled flow off state");
        ok(Boolean.TRUE.equals(parsed.get("liquid_glass_independent")), "Preserves independent liquid glass state");
        ok(Boolean.FALSE.equals(parsed.get("performance_mode")), "Preserves performance_mode toggle");
        ok(Boolean.TRUE.equals(parsed.get("high_refresh_rate")), "Preserves 120Hz toggle");
        ok(Boolean.TRUE.equals(parsed.get("sensor_tilt")), "Preserves sensor tilt toggle");
        ok(Boolean.FALSE.equals(parsed.get("bubble_glass_enabled")), "Preserves bubble glass toggle");
        ok(Boolean.TRUE.equals(parsed.get("code_block_glass_enabled")), "Preserves code block glass toggle");
        ok(Boolean.FALSE.equals(parsed.get("ai_thinking_rim_enabled")), "Preserves AI rim toggle");
        ok(Boolean.FALSE.equals(parsed.get("glass_enabled")) && Integer.valueOf(6).equals(parsed.get("glass_tint")),
                "Older saved frost choices survive export and import");
        ok(Integer.valueOf(60).equals(parsed.get("glass_blur")), "Clamps out-of-range blur radius");
        ok(Integer.valueOf(25).equals(parsed.get(Palette.WALLPAPER_BLUR_KEY)), "Clamps wallpaper blur");
        ok(Integer.valueOf(70).equals(parsed.get(Palette.WALLPAPER_VEIL_KEY)), "Clamps wallpaper veil");
        ok(Palette.BG_MODE_MATERIAL_YOU.equals(parsed.get(Palette.BG_MODE_KEY)), "Preserves bg_mode");
        ok(Palette.THEME_NEBULA.equals(parsed.get(Palette.FLOW_THEME_KEY)), "Preserves flow_theme");
        ok(Integer.valueOf(0).equals(parsed.get(ComposerOptics.DISPERSION_KEY)), "Preserves zero dispersion preset");
        ok(Integer.valueOf(88).equals(parsed.get(ComposerOptics.HIGHLIGHT_KEY)), "Preserves highlight strength");

        Map<String, Object> partial = ConfigBackup.parse("{\"composer_transparency\": 96, \"speed\": -10, \"flow_theme\": \"bogus\"}");
        ok(partial != null && Integer.valueOf(1).equals(partial.get("speed")) && Palette.THEME_AURORA.equals(partial.get(Palette.FLOW_THEME_KEY)), "Clamps negative speed and invalid theme in partial JSON");
        ok(ConfigBackup.parse("not json") == null, "Rejects plain text clipboard");
        ok(ConfigBackup.parse("{\"format\": \"other-app\", \"speed\": 50}") == null, "Rejects foreign format JSON");
        ok(ConfigBackup.parse("{\"unrelated\": 123}") == null, "Rejects JSON with zero known keys");
        System.out.println("PASS: JSON config backup round-trip, range clamping and malformed input rejection");
    }
}
