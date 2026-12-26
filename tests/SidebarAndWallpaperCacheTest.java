package app.chatgpt.flow;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.file.Files;

public final class SidebarAndWallpaperCacheTest {
    private static void ok(boolean cond, String label) {
        if (!cond) throw new AssertionError(label);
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

        // 2. Issue #4: Host-side wallpaper mirror cache write, version tracking, corruption guard, and cleanup
        File tmpDir = Files.createTempDirectory("flow-wallpaper-cache-test-").toFile();
        try {
            ok(WallpaperStore.readHostCachedVersion(tmpDir) == 0L, "Empty cache reports version 0");

            byte[] validJpeg = new byte[64];
            validJpeg[0] = (byte) 0xff;
            validJpeg[1] = (byte) 0xd8;
            validJpeg[2] = (byte) 0xff;
            validJpeg[3] = (byte) 0xe0;
            for (int i = 4; i < validJpeg.length; i++) validJpeg[i] = (byte) (i & 0x7f);

            ok(WallpaperStore.writeHostCacheFromStream(tmpDir, new ByteArrayInputStream(validJpeg), 1001L),
                    "Valid JPEG stream caches atomically");
            ok(WallpaperStore.readHostCachedVersion(tmpDir) == 1001L, "Cached version matches written version");
            ok(WallpaperStore.hostCacheFile(tmpDir).length() == validJpeg.length, "Cached file size matches input");

            // Corrupt/empty streams must NOT overwrite an existing good wallpaper cache
            byte[] invalidBytes = "not-an-image-at-all-1234567890".getBytes("UTF-8");
            ok(!WallpaperStore.writeHostCacheFromStream(tmpDir, new ByteArrayInputStream(invalidBytes), 1002L),
                    "Invalid stream rejected");
            ok(!WallpaperStore.writeHostCacheFromStream(tmpDir, new ByteArrayInputStream(new byte[0]), 1002L),
                    "Empty stream rejected");
            ok(WallpaperStore.readHostCachedVersion(tmpDir) == 1001L,
                    "Failed sync preserves previous valid cached version");
            ok(WallpaperStore.hostCacheFile(tmpDir).length() == validJpeg.length,
                    "Failed sync preserves previous valid cached file");

            // Valid PNG update atomically advances version
            byte[] validPng = new byte[48];
            validPng[0] = (byte) 0x89;
            validPng[1] = 0x50;
            validPng[2] = 0x4e;
            validPng[3] = 0x47;
            ok(WallpaperStore.writeHostCacheFromStream(tmpDir, new ByteArrayInputStream(validPng), 2002L),
                    "Valid PNG update replaces cache");
            ok(WallpaperStore.readHostCachedVersion(tmpDir) == 2002L, "Updated version persists");

            // Explicit clear removes both image and version metadata
            WallpaperStore.clearHostCache(tmpDir);
            ok(WallpaperStore.readHostCachedVersion(tmpDir) == 0L, "Clear resets cached version to 0");
            ok(!WallpaperStore.hostCacheFile(tmpDir).exists(), "Clear removes cached wallpaper file");
        } finally {
            WallpaperStore.clearHostCache(tmpDir);
            tmpDir.delete();
        }

        System.out.println("PASS: sidebar high-coverage readability and host offline wallpaper mirror cache");
    }
}
