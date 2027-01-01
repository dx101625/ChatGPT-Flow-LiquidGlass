package app.chatgpt.flow;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class I18nTest {
    private static final Pattern SPECIFIER = Pattern.compile("%[sd]");

    private static void ok(boolean cond, String label) {
        if (!cond) throw new AssertionError(label);
    }

    private static List<String> specifiers(String s) {
        List<String> list = new ArrayList<>();
        Matcher m = SPECIFIER.matcher(s);
        while (m.find()) list.add(m.group());
        return list;
    }

    public static void main(String[] args) {
        Map<String, String> zh = I18n.zhTable();
        Map<String, String> en = I18n.enTable();
        Map<String, String> ru = I18n.ruTable();

        ok(!zh.isEmpty(), "Dictionary is non-empty");
        Set<String> keys = zh.keySet();
        ok(keys.equals(en.keySet()), "EN keys match ZH keys 100%");
        ok(keys.equals(ru.keySet()), "RU keys match ZH keys 100%");

        for (String key : keys) {
            String z = zh.get(key);
            String e = en.get(key);
            String r = ru.get(key);
            ok(z != null && !z.trim().isEmpty(), "ZH value non-empty for " + key);
            ok(e != null && !e.trim().isEmpty(), "EN value non-empty for " + key);
            ok(r != null && !r.trim().isEmpty(), "RU value non-empty for " + key);
            List<String> zs = specifiers(z);
            ok(zs.equals(specifiers(e)), "EN format specifiers match ZH for " + key);
            ok(zs.equals(specifiers(r)), "RU format specifiers match ZH for " + key);
        }

        // Locale resolution rules
        ok(I18n.LANG_ZH.equals(I18n.resolve(I18n.LANG_SYSTEM, Locale.SIMPLIFIED_CHINESE)), "System zh -> zh");
        ok(I18n.LANG_RU.equals(I18n.resolve(I18n.LANG_SYSTEM, new Locale("ru", "RU"))), "System ru_RU -> ru");
        ok(I18n.LANG_EN.equals(I18n.resolve(I18n.LANG_SYSTEM, Locale.US)), "System en_US -> en");
        ok(I18n.LANG_EN.equals(I18n.resolve(I18n.LANG_SYSTEM, Locale.JAPAN)), "Other locales fall back to en");
        ok(I18n.LANG_RU.equals(I18n.resolve(I18n.LANG_RU, Locale.SIMPLIFIED_CHINESE)), "Explicit ru override wins");
        ok(I18n.LANG_ZH.equals(I18n.resolve(I18n.LANG_ZH, new Locale("ru", "RU"))), "Explicit zh override wins");
        ok(I18n.LANG_EN.equals(I18n.resolve(I18n.LANG_EN, Locale.SIMPLIFIED_CHINESE)), "Explicit en override wins");

        // All 6 themes + formatted strings + typing demo frames across all 3 languages
        for (String lang : new String[]{I18n.LANG_ZH, I18n.LANG_EN, I18n.LANG_RU}) {
            for (String themeId : Palette.THEME_IDS) {
                String name = I18n.themeName(lang, themeId);
                ok(name != null && !name.isEmpty() && !name.startsWith("theme_"),
                        "Theme name resolved for " + lang + "/" + themeId);
            }
            String[] frames = I18n.typingDemoFrames(lang);
            ok(frames.length >= 5 && frames[0].isEmpty() && !frames[frames.length - 1].isEmpty(),
                    "Typing demo frames valid for " + lang);
            ok(!I18n.fmt(lang, "diag_ver_exact", "1.2026.356", 2635606L).isEmpty(), "Format diag_ver_exact");
            ok(!I18n.fmt(lang, "diag_hook_iso", 2635606).isEmpty(), "Format diag_hook_iso");
            ok(!I18n.fmt(lang, "about_ver_line", "2.1.5-0101").isEmpty(), "Format about_ver_line");
            ok(!I18n.fmt(lang, "toast_preset_applied", I18n.tr(lang, "preset_apple")).isEmpty(), "Format preset toast");
            ok(!I18n.fmt(lang, "sandbox_user_msg_new_year", 2027).isEmpty(), "Format sandbox_user_msg_new_year");
            ok(!I18n.fmt(lang, "egg_tap_more", 2).isEmpty(), "Format egg_tap_more");
            ok(!I18n.fmt(lang, "egg_title", 2027).isEmpty(), "Format egg_title");
        }

        // New Year week window boundary checks (Jan 1 - Jan 7 inclusive)
        ok(I18n.isNewYearWindow(1, 1), "Jan 1 inside New Year window");
        ok(I18n.isNewYearWindow(1, 7), "Jan 7 inside New Year window");
        ok(!I18n.isNewYearWindow(1, 8), "Jan 8 outside New Year window");
        ok(!I18n.isNewYearWindow(12, 31), "Dec 31 outside New Year window");
        ok(!I18n.isNewYearWindow(1, 0), "Invalid day 0 outside New Year window");

        System.out.println("PASS: trilingual I18n (" + keys.size() + " keys x 3 locales, placeholders, themes, and demo frames)");
    }
}
