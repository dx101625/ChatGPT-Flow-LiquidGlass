package app.chatgpt.flow;

/**
 * Global 4D Liquid Glass optical parameters:
 * transparency, edge refraction, 7-band chromatic dispersion, and specular rim highlight.
 */
public final class ComposerOptics {
    public static final String TRANSPARENCY_KEY = "composer_transparency";
    public static final String REFRACTION_KEY = "composer_refraction";
    public static final String DISPERSION_KEY = "glass_dispersion";
    public static final String HIGHLIGHT_KEY = "glass_highlight";

    public static final int DEFAULT_TRANSPARENCY = 96;
    public static final int DEFAULT_REFRACTION = 78;
    public static final int DEFAULT_DISPERSION = 68;
    public static final int DEFAULT_HIGHLIGHT = 76;

    private static final float CLEAR_AT = .90f;
    static final int CLEAR_TINT = 6;
    static final ComposerOptics DEFAULT = new ComposerOptics(
            DEFAULT_TRANSPARENCY, DEFAULT_REFRACTION, DEFAULT_DISPERSION, DEFAULT_HIGHLIGHT);

    private final float transparency;
    private final float refraction;
    private final float dispersion;
    private final float highlight;

    public ComposerOptics(int transparency, int refraction) {
        this(transparency, refraction, DEFAULT_DISPERSION, DEFAULT_HIGHLIGHT);
    }

    public ComposerOptics(int transparency, int refraction, int dispersion, int highlight) {
        this.transparency = Palette.clamp(transparency, 0, 100) / 100f;
        this.refraction = Palette.clamp(refraction, 0, 100) / 100f;
        this.dispersion = Palette.clamp(dispersion, 0, 100) / 100f;
        this.highlight = Palette.clamp(highlight, 0, 100) / 100f;
    }

    public float centerOpacity(boolean dark) {
        float coverage = Math.max(0f, 1f - transparency / CLEAR_AT);
        return (dark ? .64f : .58f) * coverage;
    }

    public float tintScale(boolean dark) {
        if (transparency >= CLEAR_AT) return 0f;
        float coverage = Math.max(0f, 1f - transparency / CLEAR_AT);
        return (dark ? .56f : .42f) * coverage;
    }

    public float edgeGain() {
        return refraction;
    }

    public float refractionScale() {
        return refraction / (DEFAULT_REFRACTION / 100f);
    }

    public float dispersionScale() {
        return dispersion / (DEFAULT_DISPERSION / 100f);
    }

    public float highlightScale() {
        return highlight / (DEFAULT_HIGHLIGHT / 100f);
    }

    public float panelOpacityScale() {
        return 0.85f + (1f - transparency) * 1.35f;
    }
}
