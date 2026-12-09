import app.chatgpt.flow.ComposerOptics;
import app.chatgpt.flow.ConfigBackup;
import java.util.HashMap;
import java.util.Map;

class ConfigBackupTest {
    static void ok(boolean cond, String label) {
        if (!cond) throw new AssertionError(label);
    }

    public static void main(String[] args) {
        Map<String, Object> input = new HashMap<>();
        input.put("enabled", false);
        input.put("liquid_glass_independent", true);
        input.put("performance_mode", false);
        input.put("high_refresh_rate", true);
        input.put("sensor_tilt", true);
        input.put("speed", 80);
        input.put("strength", 45);
        input.put("glass_blur", 95); // clamped to 60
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
        ok(Integer.valueOf(60).equals(parsed.get("glass_blur")), "Clamps out-of-range blur radius");
        ok(Integer.valueOf(0).equals(parsed.get(ComposerOptics.DISPERSION_KEY)), "Preserves zero dispersion preset");
        ok(Integer.valueOf(88).equals(parsed.get(ComposerOptics.HIGHLIGHT_KEY)), "Preserves highlight strength");

        Map<String, Object> partial = ConfigBackup.parse("{\"composer_transparency\": 96, \"speed\": -10}");
        ok(partial != null && Integer.valueOf(1).equals(partial.get("speed")), "Clamps negative speed in partial JSON");
        ok(ConfigBackup.parse("not json") == null, "Rejects plain text clipboard");
        ok(ConfigBackup.parse("{\"format\": \"other-app\", \"speed\": 50}") == null, "Rejects foreign format JSON");
        ok(ConfigBackup.parse("{\"unrelated\": 123}") == null, "Rejects JSON with zero known keys");
        System.out.println("PASS: JSON config backup round-trip, range clamping and malformed input rejection");
    }
}
