package app.chatgpt.flow;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;

public final class SidebarAndWallpaperCacheTest {
    private static void ok(boolean cond, String label) {
        if (!cond) throw new AssertionError(label);
    }

    private static byte[] encodeImage(String format, int rgb) throws IOException {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) img.setRGB(x, y, rgb);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ok(ImageIO.write(img, format, out), "Encode " + format + " fixture");
        return out.toByteArray();
    }

    public static void main(String[] args) throws Exception {
        // 1. Issue #3: Sidebar drawer opacity must stay >= 0.96 across all user transparency settings in both themes
        for (int transparency = 0; transparency <= 100; transparency += 5) {
            float panelScale = new ComposerOptics(transparency, 78).panelOpacityScale();
            float lightOp = GlassRenderer.sidebarMaterialOpacity(false, panelScale);
            float darkOp = GlassRenderer.sidebarMaterialOpacity(true, panelScale);
            int lightTint = GlassRenderer.sidebarTintAlpha(false, panelScale);
            int darkTint = GlassRenderer.sidebarTintAlpha(true, panelScale);
            ok(lightOp >= 0.96f && lightOp <= 0.99f, "Light sidebar opacity prevents chat text bleed at transparency=" + transparency);
            ok(darkOp >= 0.97f && darkOp <= 0.99f, "Dark sidebar opacity prevents chat text bleed at transparency=" + transparency);
            ok(lightTint >= 144 && lightTint <= 216, "Light sidebar veil stays legible and luminous at transparency=" + transparency);
            ok(darkTint >= 138 && darkTint <= 212, "Dark sidebar veil stays legible and luminous at transparency=" + transparency);
        }

        // 1b. Issue #3 root cause regression: closed/sliding sidebar & its child pills recorded off-screen
        //     must project into valid on-screen viewport coordinates instead of getting culled to a blank GraphicsLayer.
        float sidebarSampleX = GlassRenderer.sampleOffsetX(0f, 1050f, -1050f, 1272f, true);
        ok(Math.abs(sidebarSampleX - 0f) < 0.01f, "Closed sidebar drawer projects to x=0 for full Flow/Wallpaper recording");
        float slidingSidebarX = GlassRenderer.sampleOffsetX(0f, 1050f, -420f, 1272f, true);
        ok(Math.abs(slidingSidebarX - 0f) < 0.01f, "Mid-swipe sidebar drawer keeps coherent x=0 sampling");
        float closedPillX = GlassRenderer.sampleOffsetX(24f, 400f, -1050f, 1272f, false);
        ok(24f + closedPillX >= 0f && 24f + closedPillX + 400f <= 1272f,
                "Selected conversation pill inside closed sidebar projects inside viewport, got " + (24f + closedPillX));
        float onScreenX = GlassRenderer.sampleOffsetX(0f, 300f, 120f, 1272f, false);
        ok(Math.abs(onScreenX - 120f) < 0.01f, "On-screen controls preserve exact screen coordinates");
        float partialScrollY = GlassRenderer.sampleOffsetY(0f, 300f, -120f, 2800f);
        ok(Math.abs(partialScrollY - (-120f)) < 0.01f, "Partially visible scrolled cards preserve exact Y alignment");
        float offScreenSheetY = GlassRenderer.sampleOffsetY(0f, 900f, 2800f, 2800f);
        ok(offScreenSheetY >= 0f && offScreenSheetY + 900f <= 2800f,
                "Off-screen bottom sheet projects inside viewport before sliding up");

        // 1c. Issue #6 regression: clip(RoundedCornerShape) + drawRect user bubbles & code blocks
        //     must never fall back to 0dp rectangular corner radii (which clips off all 4 corner highlights).
        LiquidGlassRenderer.OpticsParams radiiParams = new LiquidGlassRenderer.OpticsParams();
        float d = 3.0f;
        // Exact GraphicsLayer Outline customRadii takes highest priority (including asymmetric 4-corner radii)
        GlassRenderer.resolveCornerRadii(radiiParams, new float[]{66f, 66f, 18f, 66f},
                false, false, 0f, 0f, 144f, d, false, false, false, false, false, false, true, false);
        ok(radiiParams.rTL == 66f && radiiParams.rTR == 66f && radiiParams.rBR == 18f && radiiParams.rBL == 66f,
                "Extracted GraphicsLayer clip radii must take priority over fallback");
        // Single-line short bubble drawRect fallback clamps to shortSide * 0.5
        GlassRenderer.resolveCornerRadii(radiiParams, null,
                false, false, 0f, 0f, 40f * d, d, false, false, false, false, false, false, true, false);
        ok(Math.abs(radiiParams.rTL - 20f * d) < 0.01f && radiiParams.rTL == radiiParams.rBR,
                "Single-line drawRect user bubble falls back to capsule half-height");
        // Multi-line tall bubble drawRect fallback stays ~21dp instead of 0dp or oversized oval
        GlassRenderer.resolveCornerRadii(radiiParams, null,
                false, false, 0f, 0f, 92f * d, d, false, false, false, false, false, false, true, false);
        ok(Math.abs(radiiParams.rTL - 21f * d) < 0.01f,
                "Multi-line drawRect user bubble falls back to 21dp rounded corners");
        // Code block drawRect fallback uses 16dp rounded corners
        GlassRenderer.resolveCornerRadii(radiiParams, null,
                false, false, 0f, 0f, 120f * d, d, false, false, false, false, false, false, false, true);
        ok(Math.abs(radiiParams.rTL - 16f * d) < 0.01f,
                "Code block drawRect falls back to 16dp rounded corners");
        // Explicit drawRoundRect rx/ry still takes precedence over bubble fallback
        GlassRenderer.resolveCornerRadii(radiiParams, null,
                true, false, 18f * d, 18f * d, 92f * d, d, false, false, false, false, false, false, true, false);
        ok(Math.abs(radiiParams.rTL - 18f * d) < 0.01f,
                "Explicit drawRoundRect radius takes precedence over fallback");
        // Plain rectangular panel without clip outline stays 0dp
        GlassRenderer.resolveCornerRadii(radiiParams, null,
                false, false, 0f, 0f, 200f * d, d, false, false, false, false, false, false, false, false);
        ok(radiiParams.rTL == 0f && radiiParams.rTR == 0f && radiiParams.rBR == 0f && radiiParams.rBL == 0f,
                "Unrounded rectangular panel without clip outline stays 0dp");

        // 1d. Chromatic accent user bubbles scale with transparency while keeping readable contrast,
        //     and static wallpapers tighten scroll cache reuse to avoid visible texture drag/snap.
        float clearScale = new ComposerOptics(96, 78).panelOpacityScale();
        float solidScale = new ComposerOptics(20, 78).panelOpacityScale();
        float clearChromaOp = GlassRenderer.chromaticBubbleMaterialOpacity(true, clearScale);
        float solidChromaOp = GlassRenderer.chromaticBubbleMaterialOpacity(true, solidScale);
        int clearChromaTint = GlassRenderer.chromaticBubbleTintAlpha(true, clearScale);
        int solidChromaTint = GlassRenderer.chromaticBubbleTintAlpha(true, solidScale);
        ok(clearChromaOp >= 0.48f && clearChromaOp < 0.60f && solidChromaOp > clearChromaOp && solidChromaOp <= 0.76f,
                "Chromatic user bubble opacity responds to transparency setting while staying legible");
        ok(clearChromaTint >= 104 && clearChromaTint < 130 && solidChromaTint > clearChromaTint && solidChromaTint <= 184,
                "Chromatic user bubble tint alpha responds to transparency setting");
        ok(GlassRenderer.cacheReuseMaxShift(true, false, true, 7) <= 0.5f,
                "Live-scene validator keeps tight 0.5px cache threshold");
        ok(GlassRenderer.cacheReuseMaxShift(false, true, true, 7) <= 4.0f
                && GlassRenderer.cacheReuseMaxShift(false, true, false, 7) <= 2.0f,
                "Static wallpaper tightens pure-backdrop scroll reuse to prevent texture drag");
        ok(GlassRenderer.cacheReuseMaxShift(false, false, true, 7) >= 72.0f,
                "Smooth Flow gradient retains power-save scroll reuse window");

        byte[] jpegA = encodeImage("jpeg", 0x3366ff);
        byte[] jpegB = encodeImage("jpeg", 0xcc2222);
        byte[] pngA = encodeImage("png", 0x22aa66);

        // 2. Issue #4 + review regressions: decode validation, atomic metadata switch, concurrency, legacy format
        File tmpDir = Files.createTempDirectory("flow-wallpaper-cache-test-").toFile();
        try {
            ok(WallpaperStore.readHostCachedVersion(tmpDir) == 0L, "Empty cache reports version 0");

            ok(WallpaperStore.writeHostCacheFromStream(tmpDir, new ByteArrayInputStream(jpegA), 1001L),
                    "Valid JPEG stream caches atomically");
            ok(WallpaperStore.readHostCachedVersion(tmpDir) == 1001L, "Cached version matches written version");
            File cachedA = WallpaperStore.hostCacheFile(tmpDir);
            ok(cachedA.isFile() && Arrays.equals(Files.readAllBytes(cachedA.toPath()), jpegA),
                    "Cached JPEG bytes match input");

            // Corrupt, empty, and truncated streams must NOT overwrite an existing good wallpaper cache
            byte[] invalidBytes = "not-an-image-at-all-1234567890".getBytes(StandardCharsets.UTF_8);
            byte[] truncatedJpeg = Arrays.copyOf(jpegB, 32);
            byte[] truncatedPng = Arrays.copyOf(pngA, 28);
            ok(!WallpaperStore.writeHostCacheFromStream(tmpDir, new ByteArrayInputStream(invalidBytes), 1002L),
                    "Invalid stream rejected");
            ok(!WallpaperStore.writeHostCacheFromStream(tmpDir, new ByteArrayInputStream(new byte[0]), 1002L),
                    "Empty stream rejected");
            ok(!WallpaperStore.writeHostCacheFromStream(tmpDir, new ByteArrayInputStream(truncatedJpeg), 1002L),
                    "Truncated 32-byte JPEG rejected by structure/decode check");
            ok(!WallpaperStore.writeHostCacheFromStream(tmpDir, new ByteArrayInputStream(truncatedPng), 1002L),
                    "Truncated PNG rejected by structure/decode check");
            ok(WallpaperStore.readHostCachedVersion(tmpDir) == 1001L,
                    "Failed sync preserves previous valid cached version");
            ok(Arrays.equals(Files.readAllBytes(WallpaperStore.hostCacheFile(tmpDir).toPath()), jpegA),
                    "Failed sync preserves previous valid cached image bytes");

            // Metadata write failure must leave existing version and image paired cleanly
            Path blockedMeta = tmpDir.toPath().resolve(WallpaperStore.HOST_CACHE_META_NAME + ".tmp");
            Files.createDirectory(blockedMeta);
            try {
                ok(!WallpaperStore.writeHostCacheFromStream(tmpDir, new ByteArrayInputStream(jpegB), 1002L),
                        "Write returns false when metadata cannot be persisted");
                ok(WallpaperStore.readHostCachedVersion(tmpDir) == 1001L,
                        "Metadata write failure retains old version");
                ok(Arrays.equals(Files.readAllBytes(WallpaperStore.hostCacheFile(tmpDir).toPath()), jpegA),
                        "Metadata write failure retains old image bytes");
            } finally {
                Files.deleteIfExists(blockedMeta);
            }

            // Valid PNG update atomically advances version and removes previous versioned image
            ok(WallpaperStore.writeHostCacheFromStream(tmpDir, new ByteArrayInputStream(pngA), 2002L),
                    "Valid PNG update replaces cache");
            ok(WallpaperStore.readHostCachedVersion(tmpDir) == 2002L, "Updated version persists");
            ok(Arrays.equals(Files.readAllBytes(WallpaperStore.hostCacheFile(tmpDir).toPath()), pngA),
                    "Updated image bytes match PNG");
            ok(!cachedA.exists(), "Old versioned image file cleaned up after atomic switch");

            // Concurrent clear during in-flight write must prevent stale writer from committing
            final CountDownLatch reading = new CountDownLatch(1);
            final CountDownLatch resume = new CountDownLatch(1);
            InputStream slowStream = new FilterInputStream(new ByteArrayInputStream(jpegB)) {
                @Override public int read(byte[] buf, int off, int len) throws IOException {
                    reading.countDown();
                    try {
                        resume.await(3, TimeUnit.SECONDS);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new IOException(e);
                    }
                    return super.read(buf, off, len);
                }
            };
            FutureTask<Boolean> writerTask = new FutureTask<>(
                    () -> WallpaperStore.writeHostCacheFromStream(tmpDir, slowStream, 3003L));
            Thread writer = new Thread(writerTask, "test-wallpaper-writer");
            writer.start();
            try {
                ok(reading.await(5, TimeUnit.SECONDS), "Concurrent writer started reading");
                WallpaperStore.clearHostCache(tmpDir);
            } finally {
                resume.countDown();
            }
            ok(!writerTask.get(5, TimeUnit.SECONDS), "Stale writer aborts after concurrent clear");
            ok(WallpaperStore.readHostCachedVersion(tmpDir) == 0L, "Cache version stays 0 after clear-during-load");
            ok(!WallpaperStore.hostCacheFile(tmpDir).exists(), "Cache file remains absent after clear-during-load");

            // Legacy v2.0.1 single-line version metadata remains readable
            Files.write(new File(tmpDir, WallpaperStore.HOST_CACHE_FILE_NAME).toPath(), jpegA);
            Files.write(WallpaperStore.hostMetaFile(tmpDir).toPath(), "4004\n".getBytes(StandardCharsets.UTF_8));
            ok(WallpaperStore.readHostCachedVersion(tmpDir) == 4004L, "Legacy single-line .ver format remains readable");
            ok(Arrays.equals(Files.readAllBytes(WallpaperStore.hostCacheFile(tmpDir).toPath()), jpegA),
                    "Legacy cached image file remains readable");

            // Dual light/dark wallpaper slots remain strictly isolated in the same host directory
            ok(WallpaperStore.writeHostCacheFromStream(tmpDir, new ByteArrayInputStream(jpegA), 5001L, false),
                    "Light slot writes cleanly");
            ok(WallpaperStore.writeHostCacheFromStream(tmpDir, new ByteArrayInputStream(pngA), 6002L, true),
                    "Dark slot writes cleanly");
            ok(WallpaperStore.readHostCachedVersion(tmpDir, false) == 5001L, "Light slot version preserved");
            ok(WallpaperStore.readHostCachedVersion(tmpDir, true) == 6002L, "Dark slot version preserved");
            ok(Arrays.equals(Files.readAllBytes(WallpaperStore.hostCacheFile(tmpDir, false).toPath()), jpegA),
                    "Light slot bytes isolated from dark slot");
            ok(Arrays.equals(Files.readAllBytes(WallpaperStore.hostCacheFile(tmpDir, true).toPath()), pngA),
                    "Dark slot bytes isolated from light slot");
            WallpaperStore.clearHostCache(tmpDir, false);
            ok(WallpaperStore.readHostCachedVersion(tmpDir, false) == 0L, "Clearing light slot resets light version");
            ok(WallpaperStore.readHostCachedVersion(tmpDir, true) == 6002L, "Clearing light slot preserves dark slot");
            ok(Arrays.equals(Files.readAllBytes(WallpaperStore.hostCacheFile(tmpDir, true).toPath()), pngA),
                    "Clearing light slot preserves dark image bytes");
            WallpaperStore.clearHostCache(tmpDir, true);
            ok(WallpaperStore.readHostCachedVersion(tmpDir, true) == 0L, "Clearing dark slot resets dark version");

            // Explicit clear removes both image and version metadata
            WallpaperStore.clearHostCache(tmpDir);
            ok(WallpaperStore.readHostCachedVersion(tmpDir) == 0L, "Clear resets cached version to 0");
            ok(!WallpaperStore.hostCacheFile(tmpDir).exists(), "Clear removes cached wallpaper file");
        } finally {
            WallpaperStore.clearHostCache(tmpDir, false);
            WallpaperStore.clearHostCache(tmpDir, true);
            Files.deleteIfExists(tmpDir.toPath());
        }

        // 3. Sanitized diagnostics report formatting
        String diag = DiagnosticsReport.format(
                "2.0.1-1226", "OnePlus", "PLR110", "16", 36,
                "1.2026.356", 2635606L, true, true, "exact", 2635606,
                Palette.BG_MODE_WALLPAPER, Palette.THEME_AURORA, true, true, 6, 24,
                true, true, false, true, true, true, true, true,
                96, 78, 68, 76, 55, 70);
        ok(diag.contains("1.2026.356 (2635606)") && diag.contains("light_wall=true, dark_wall=true")
                && diag.contains("mode=exact") && diag.contains("optics=96/78/68/76"),
                "Diagnostics report contains sanitized technical fields");

        System.out.println("PASS: sidebar high-coverage readability, dual-slot atomic wallpaper cache, and diagnostics report");
    }
}
