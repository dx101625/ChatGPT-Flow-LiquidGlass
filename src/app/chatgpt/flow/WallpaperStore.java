package app.chatgpt.flow;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Zero-permission static wallpaper persistence, cross-process read via SettingsProvider#openFile,
 * host-side offline mirror caching (survives module background kill on Chinese ROMs),
 * and one-shot pre-blurring so runtime drawing costs zero Gaussian blur overhead.
 */
final class WallpaperStore {
    static final String FILE_NAME = "custom_wallpaper.jpg";
    static final String HOST_CACHE_FILE_NAME = "flow_cached_wallpaper.jpg";
    static final String HOST_CACHE_META_NAME = "flow_cached_wallpaper.ver";
    private static final String WALLPAPER_URI_STRING =
            "content://io.github.dx101625.chatgptflow.liquidglass.settings/wallpaper";
    private static final int MAX_SAVE_EDGE = 2400;
    private static final int MAX_DECODE_EDGE = 1600;
    private static final long MAX_HOST_CACHE_BYTES = 24L * 1024L * 1024L;

    static Uri wallpaperUri() {
        return Uri.parse(WALLPAPER_URI_STRING);
    }

    static final class HostLoadResult {
        final Bitmap bitmap;
        final long resolvedVersion;
        final boolean syncedExact;

        HostLoadResult(Bitmap bitmap, long resolvedVersion, boolean syncedExact) {
            this.bitmap = bitmap;
            this.resolvedVersion = resolvedVersion;
            this.syncedExact = syncedExact;
        }
    }

    private WallpaperStore() {}

    static File wallpaperFile(Context context) {
        return new File(context.getFilesDir(), FILE_NAME);
    }

    static boolean hasWallpaper(Context context) {
        if (context == null) return false;
        File f = wallpaperFile(context);
        return f.isFile() && f.length() > 0L;
    }

    static boolean clearWallpaper(Context context) {
        if (context == null) return false;
        File f = wallpaperFile(context);
        return !f.exists() || f.delete();
    }

    /** Copies and downscales a user-picked image into module private storage without storage permissions. */
    static boolean saveFromUri(Context context, Uri sourceUri) {
        if (context == null || sourceUri == null) return false;
        Bitmap decoded = null;
        Bitmap scaled = null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = context.getContentResolver().openInputStream(sourceUri)) {
                if (in == null) return false;
                BitmapFactory.decodeStream(in, null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false;

            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, MAX_SAVE_EDGE);
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            try (InputStream in = context.getContentResolver().openInputStream(sourceUri)) {
                if (in == null) return false;
                decoded = BitmapFactory.decodeStream(in, null, opts);
            }
            if (decoded == null) return false;

            int exifOrientation = readExifOrientation(context, sourceUri);
            Bitmap oriented = applyExifOrientation(decoded, exifOrientation);
            if (oriented != decoded) {
                decoded.recycle();
                decoded = oriented;
            }

            int w = decoded.getWidth();
            int h = decoded.getHeight();
            int longest = Math.max(w, h);
            Bitmap toSave = decoded;
            if (longest > MAX_SAVE_EDGE) {
                float scale = MAX_SAVE_EDGE / (float) longest;
                scaled = Bitmap.createScaledBitmap(
                        decoded, Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)), true);
                toSave = scaled;
            }

            File target = wallpaperFile(context);
            File temp = new File(context.getFilesDir(), FILE_NAME + ".tmp");
            try (FileOutputStream out = new FileOutputStream(temp)) {
                if (!toSave.compress(Bitmap.CompressFormat.JPEG, 92, out)) {
                    temp.delete();
                    return false;
                }
                out.flush();
            }
            if (target.exists()) target.delete();
            return temp.renameTo(target);
        } catch (Throwable ignored) {
            return false;
        } finally {
            if (scaled != null && scaled != decoded) scaled.recycle();
            if (decoded != null) decoded.recycle();
        }
    }

    /** Loads and pre-blurs the custom wallpaper from the local module file (used in MainActivity preview). */
    static Bitmap loadLocalPrepared(Context context, int blurDp) {
        if (context == null) return null;
        return loadFromFilePrepared(wallpaperFile(context), blurDp);
    }

    /** Loads and pre-blurs any local JPEG/PNG wallpaper file. */
    static Bitmap loadFromFilePrepared(File file, int blurDp) {
        if (file == null || !file.isFile() || file.length() <= 0L) return null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, MAX_DECODE_EDGE);
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            Bitmap bmp = BitmapFactory.decodeFile(file.getAbsolutePath(), opts);
            return prepareBlurred(bmp, blurDp);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Host-private persistent storage directory (survives cache trims and excludes cloud backup). */
    static File hostStorageDir(Context context) {
        if (context == null) return null;
        try {
            File noBackup = context.getNoBackupFilesDir();
            if (noBackup != null) return noBackup;
        } catch (Throwable ignored) {
        }
        return context.getFilesDir();
    }

    static File hostCacheFile(File dir) {
        return dir == null ? null : new File(dir, HOST_CACHE_FILE_NAME);
    }

    static File hostMetaFile(File dir) {
        return dir == null ? null : new File(dir, HOST_CACHE_META_NAME);
    }

    static long readHostCachedVersion(File dir) {
        if (dir == null) return 0L;
        File img = hostCacheFile(dir);
        File meta = hostMetaFile(dir);
        if (img == null || meta == null || !img.isFile() || img.length() <= 0L || !meta.isFile()) {
            return 0L;
        }
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(meta), StandardCharsets.UTF_8))) {
            String line = br.readLine();
            if (line == null) return 0L;
            long parsed = Long.parseLong(line.trim());
            return parsed > 0L ? parsed : 0L;
        } catch (Throwable ignored) {
            return 0L;
        }
    }

    static void clearHostCache(Context context) {
        clearHostCache(hostStorageDir(context));
    }

    static void clearHostCache(File dir) {
        if (dir == null) return;
        try {
            File img = hostCacheFile(dir);
            if (img != null && img.exists()) img.delete();
        } catch (Throwable ignored) {
        }
        try {
            File meta = hostMetaFile(dir);
            if (meta != null && meta.exists()) meta.delete();
        } catch (Throwable ignored) {
        }
    }

    /**
     * Atomically writes a streamed wallpaper copy and its version marker into the host's private directory.
     * Existing good cache is never clobbered if the stream is empty, truncated, or invalid.
     */
    static boolean writeHostCacheFromStream(File dir, InputStream source, long targetVersion) {
        if (dir == null || source == null || targetVersion <= 0L) return false;
        if (!dir.exists() && !dir.mkdirs()) return false;
        File imgTarget = hostCacheFile(dir);
        File imgTemp = new File(dir, HOST_CACHE_FILE_NAME + ".tmp");
        File metaTarget = hostMetaFile(dir);
        File metaTemp = new File(dir, HOST_CACHE_META_NAME + ".tmp");
        try {
            long total = 0L;
            byte[] header = new byte[12];
            int headerLen = 0;
            byte[] buf = new byte[8192];
            try (FileOutputStream out = new FileOutputStream(imgTemp)) {
                int n;
                while ((n = source.read(buf)) >= 0) {
                    if (n == 0) continue;
                    if (headerLen < header.length) {
                        int take = Math.min(n, header.length - headerLen);
                        System.arraycopy(buf, 0, header, headerLen, take);
                        headerLen += take;
                    }
                    total += n;
                    if (total > MAX_HOST_CACHE_BYTES) {
                        imgTemp.delete();
                        return false;
                    }
                    out.write(buf, 0, n);
                }
                out.flush();
            }
            if (total <= 16L || !hasImageSignature(header, headerLen)) {
                imgTemp.delete();
                return false;
            }
            if (imgTarget.exists()) imgTarget.delete();
            if (!imgTemp.renameTo(imgTarget)) {
                imgTemp.delete();
                return false;
            }
            try (FileOutputStream metaOut = new FileOutputStream(metaTemp)) {
                metaOut.write((Long.toString(targetVersion) + "\n").getBytes(StandardCharsets.UTF_8));
                metaOut.flush();
            }
            if (metaTarget.exists()) metaTarget.delete();
            if (!metaTemp.renameTo(metaTarget)) {
                metaTemp.delete();
                return false;
            }
            return true;
        } catch (Throwable ignored) {
            imgTemp.delete();
            metaTemp.delete();
            return false;
        }
    }

    private static boolean hasImageSignature(byte[] h, int len) {
        if (len < 4) return false;
        // JPEG: FF D8 FF
        if ((h[0] & 0xff) == 0xff && (h[1] & 0xff) == 0xd8 && (h[2] & 0xff) == 0xff) return true;
        // PNG: 89 50 4E 47
        if ((h[0] & 0xff) == 0x89 && h[1] == 0x50 && h[2] == 0x4e && h[3] == 0x47) return true;
        // WEBP: RIFF....WEBP
        return len >= 12 && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P';
    }

    /** Single-IPC sync from module SettingsProvider into host-private cache (uses openInputStream to avoid fdsan double-close). */
    static boolean syncRemoteToHostCache(Context context, long targetVersion) {
        if (context == null || targetVersion <= 0L) return false;
        File dir = hostStorageDir(context);
        if (dir == null) return false;
        try (InputStream in = context.getContentResolver().openInputStream(wallpaperUri())) {
            if (in == null) return false;
            return writeHostCacheFromStream(dir, in, targetVersion);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Offline-first wallpaper loader for ChatGPT host process:
     * 1. Zero-IPC hit if host private mirror already matches targetVersion (immune to module background kill).
     * 2. Single-IPC sync to host mirror when missing or version changed.
     * 3. Graceful fallback to existing host mirror if module provider cannot be woken by ROM restrictions.
     */
    static HostLoadResult loadHostPrepared(Context context, long targetVersion, int blurDp) {
        if (context == null) return new HostLoadResult(null, 0L, false);
        File dir = hostStorageDir(context);
        File cacheFile = hostCacheFile(dir);
        long cachedVer = readHostCachedVersion(dir);

        if (targetVersion > 0L && cachedVer == targetVersion && cacheFile != null && cacheFile.isFile() && cacheFile.length() > 0L) {
            Bitmap cached = loadFromFilePrepared(cacheFile, blurDp);
            if (cached != null) {
                return new HostLoadResult(cached, targetVersion, true);
            }
        }

        if (targetVersion > 0L && syncRemoteToHostCache(context, targetVersion)) {
            Bitmap fresh = loadFromFilePrepared(cacheFile, blurDp);
            if (fresh != null) {
                return new HostLoadResult(fresh, targetVersion, true);
            }
        }

        if (cacheFile != null && cacheFile.isFile() && cacheFile.length() > 0L) {
            Bitmap fallback = loadFromFilePrepared(cacheFile, blurDp);
            if (fallback != null) {
                return new HostLoadResult(fallback, cachedVer, false);
            }
        }

        Bitmap direct = loadRemotePrepared(context, blurDp);
        return new HostLoadResult(direct, direct != null ? targetVersion : 0L, direct != null);
    }

    /** Direct cross-process load fallback via SettingsProvider#openFile. */
    static Bitmap loadRemotePrepared(Context context, int blurDp) {
        if (context == null) return null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (ParcelFileDescriptor pfd = context.getContentResolver().openFileDescriptor(wallpaperUri(), "r")) {
                if (pfd == null) return null;
                BitmapFactory.decodeFileDescriptor(pfd.getFileDescriptor(), null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, MAX_DECODE_EDGE);
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            Bitmap bmp;
            try (ParcelFileDescriptor pfd = context.getContentResolver().openFileDescriptor(wallpaperUri(), "r")) {
                if (pfd == null) return null;
                bmp = BitmapFactory.decodeFileDescriptor(pfd.getFileDescriptor(), null, opts);
            }
            return prepareBlurred(bmp, blurDp);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static int computeSampleSize(int width, int height, int maxEdge) {
        int sample = 1;
        int longest = Math.max(width, height);
        while ((longest / (sample * 2)) >= maxEdge) {
            sample *= 2;
        }
        return sample;
    }

    private static int readExifOrientation(Context context, Uri uri) {
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) return ExifInterface.ORIENTATION_NORMAL;
            return new ExifInterface(in).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        } catch (Throwable ignored) {
            return ExifInterface.ORIENTATION_NORMAL;
        }
    }

    private static Bitmap applyExifOrientation(Bitmap src, int orientation) {
        Matrix m = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_ROTATE_90: m.postRotate(90f); break;
            case ExifInterface.ORIENTATION_ROTATE_180: m.postRotate(180f); break;
            case ExifInterface.ORIENTATION_ROTATE_270: m.postRotate(270f); break;
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: m.postScale(-1f, 1f); break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL: m.postScale(1f, -1f); break;
            case ExifInterface.ORIENTATION_TRANSPOSE: m.postRotate(90f); m.postScale(-1f, 1f); break;
            case ExifInterface.ORIENTATION_TRANSVERSE: m.postRotate(270f); m.postScale(-1f, 1f); break;
            default: return src;
        }
        try {
            Bitmap rotated = Bitmap.createBitmap(src, 0, 0, src.getWidth(), src.getHeight(), m, true);
            return rotated != null ? rotated : src;
        } catch (Throwable ignored) {
            return src;
        }
    }

    /**
     * One-shot fast separable 3-pass box blur on a downscaled copy (approximates smooth Gaussian blur
     * without requiring a GL/Vulkan context on background loader threads).
     */
    private static Bitmap prepareBlurred(Bitmap source, int blurDp) {
        if (source == null) return null;
        int clampedBlur = Palette.clamp(blurDp, 0, 25);
        if (clampedBlur <= 0) return source;
        try {
            int sw = source.getWidth();
            int sh = source.getHeight();
            int scaleDiv = clampedBlur >= 10 ? 4 : 3;
            int bw = Math.max(16, sw / scaleDiv);
            int bh = Math.max(16, sh / scaleDiv);
            Bitmap small = Bitmap.createScaledBitmap(source, bw, bh, true);
            if (small != source) source.recycle();
            Bitmap mutable = small.isMutable() && small.getConfig() == Bitmap.Config.ARGB_8888
                    ? small : small.copy(Bitmap.Config.ARGB_8888, true);
            if (mutable != small) small.recycle();
            if (mutable == null) return null;
            int radius = Math.max(1, Math.min(36, Math.round(clampedBlur * (scaleDiv == 4 ? 1.0f : 1.15f))));
            boxBlur3Pass(mutable, radius);
            return mutable;
        } catch (Throwable ignored) {
            return source;
        }
    }

    private static void boxBlur3Pass(Bitmap bitmap, int radius) {
        int w = bitmap.getWidth();
        int h = bitmap.getHeight();
        int[] src = new int[w * h];
        int[] tmp = new int[w * h];
        bitmap.getPixels(src, 0, w, 0, 0, w, h);
        for (int pass = 0; pass < 3; pass++) {
            boxBlurHorizontal(src, tmp, w, h, radius);
            boxBlurVertical(tmp, src, w, h, radius);
        }
        bitmap.setPixels(src, 0, w, 0, 0, w, h);
    }

    private static void boxBlurHorizontal(int[] in, int[] out, int w, int h, int r) {
        int div = r * 2 + 1;
        for (int y = 0; y < h; y++) {
            int row = y * w;
            int sr = 0, sg = 0, sb = 0;
            for (int i = -r; i <= r; i++) {
                int c = in[row + Math.max(0, Math.min(w - 1, i))];
                sr += (c >>> 16) & 255;
                sg += (c >>> 8) & 255;
                sb += c & 255;
            }
            for (int x = 0; x < w; x++) {
                out[row + x] = 0xff000000 | ((sr / div) << 16) | ((sg / div) << 8) | (sb / div);
                int addIdx = Math.min(w - 1, x + r + 1);
                int remIdx = Math.max(0, x - r);
                int cAdd = in[row + addIdx];
                int cRem = in[row + remIdx];
                sr += ((cAdd >>> 16) & 255) - ((cRem >>> 16) & 255);
                sg += ((cAdd >>> 8) & 255) - ((cRem >>> 8) & 255);
                sb += (cAdd & 255) - (cRem & 255);
            }
        }
    }

    private static void boxBlurVertical(int[] in, int[] out, int w, int h, int r) {
        int div = r * 2 + 1;
        for (int x = 0; x < w; x++) {
            int sr = 0, sg = 0, sb = 0;
            for (int i = -r; i <= r; i++) {
                int c = in[Math.max(0, Math.min(h - 1, i)) * w + x];
                sr += (c >>> 16) & 255;
                sg += (c >>> 8) & 255;
                sb += c & 255;
            }
            for (int y = 0; y < h; y++) {
                out[y * w + x] = 0xff000000 | ((sr / div) << 16) | ((sg / div) << 8) | (sb / div);
                int addY = Math.min(h - 1, y + r + 1);
                int remY = Math.max(0, y - r);
                int cAdd = in[addY * w + x];
                int cRem = in[remY * w + x];
                sr += ((cAdd >>> 16) & 255) - ((cRem >>> 16) & 255);
                sg += ((cAdd >>> 8) & 255) - ((cRem >>> 8) & 255);
                sb += (cAdd & 255) - (cRem & 255);
            }
        }
    }
}
