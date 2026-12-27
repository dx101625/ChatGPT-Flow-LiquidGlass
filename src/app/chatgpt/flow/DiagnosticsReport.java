package app.chatgpt.flow;

/** Builds sanitized, privacy-free technical diagnostics text for GitHub issue troubleshooting. */
public final class DiagnosticsReport {
    private DiagnosticsReport() {}

    public static String format(
            String moduleVersion,
            String manufacturer,
            String model,
            String androidRelease,
            int sdkInt,
            String chatVersionName,
            long chatVersionCode,
            boolean exactSupported,
            boolean hookActive,
            String compatMode,
            int matchedBuild,
            String bgMode,
            String flowTheme,
            boolean hasLightWall,
            boolean hasDarkWall,
            int wallBlur,
            int wallVeil,
            boolean flowEnabled,
            boolean liquidEnabled,
            boolean frostedEnabled,
            boolean powerSave,
            boolean bubbleGlass,
            boolean codeGlass,
            boolean aiRim,
            boolean typingFx,
            int transparency,
            int refraction,
            int dispersion,
            int highlight,
            int speed,
            int strength) {
        StringBuilder sb = new StringBuilder(420);
        sb.append("### ChatGPT Flow · Liquid Glass Diagnostics\n");
        sb.append("- Module: ").append(safe(moduleVersion)).append(" (libxposed API 102)\n");
        sb.append("- Device: ").append(safe(manufacturer)).append(' ').append(safe(model))
                .append(" (Android ").append(safe(androidRelease)).append(" / API ").append(sdkInt).append(")\n");
        if (chatVersionCode > 0) {
            sb.append("- ChatGPT: ").append(safe(chatVersionName)).append(" (").append(chatVersionCode)
                    .append(") | verified=").append(exactSupported).append('\n');
        } else {
            sb.append("- ChatGPT: not installed\n");
        }
        sb.append("- Hook: active=").append(hookActive)
                .append(", mode=").append(hookActive ? safe(compatMode) : "none")
                .append(", matched_build=").append(matchedBuild > 0 ? matchedBuild : 0).append('\n');
        sb.append("- Backdrop: mode=").append(Palette.normalizeBgMode(bgMode))
                .append(", theme=").append(Palette.normalizeTheme(flowTheme))
                .append(", light_wall=").append(hasLightWall)
                .append(", dark_wall=").append(hasDarkWall)
                .append(", wall_blur=").append(wallBlur).append("dp")
                .append(", wall_veil=").append(wallVeil).append("%\n");
        sb.append("- Glass: liquid=").append(liquidEnabled)
                .append(", frosted=").append(frostedEnabled)
                .append(", optics=").append(transparency).append('/').append(refraction)
                .append('/').append(dispersion).append('/').append(highlight)
                .append(", bubble=").append(bubbleGlass)
                .append(", code=").append(codeGlass)
                .append(", ai_rim=").append(aiRim)
                .append(", typing=").append(typingFx).append('\n');
        sb.append("- Motion: flow=").append(flowEnabled)
                .append(", power_save=").append(powerSave)
                .append(", speed=").append(speed)
                .append(", strength=").append(strength).append('%');
        return sb.toString();
    }

    private static String safe(String s) {
        if (s == null) return "unknown";
        String trimmed = s.trim();
        return trimmed.isEmpty() ? "unknown" : trimmed;
    }
}
