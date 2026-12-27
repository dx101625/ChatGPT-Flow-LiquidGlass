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
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Zero-permission static wallpaper persistence, cross-process read via SettingsProvider#openFile,
 * host-side offline mirror caching (survives module background kill on Chinese ROMs),
 * and one-shot pre-blurring so runtime drawing costs zero Gaussian blur overhead.
 */
final class WallpaperStore {
    static final String FILE_NAME = "custom_wallpaper.jpg";
    static final String FILE_NAME_DARK = "custom_wallpaper_dark.jpg";
    static final String HOST_CACHE_FILE_NAME = "flow_cached_wallpaper.jpg";
    static final String HOST_CACHE_FILE_NAME_DARK = "flow_cached_wallpaper_dark.jpg";
    static final String HOST_CACHE_META_NAME = "flow_cached_wallpaper.ver";
    static final String HOST_CACHE_META_NAME_DARK = "flow_cached_wallpaper_dark.ver";
    private static final String HOST_CACHE_PREFIX = "flow_cached_wallpaper";
    private static final String HOST_CACHE_PREFIX_DARK = "flow_cached_wallpaper_dark";
    private static final String HOST_CACHE_VERSION_PREFIX = "flow_cached_wallpaper_v";
    private static final String HOST_CACHE_VERSION_PREFIX_DARK = "flow_cached_wallpaper_dark_v";
    private static final String HOST_CACHE_TEMP_PREFIX = "flow_cached_wallpaper_tmp_";
    private static final String HOST_CACHE_TEMP_PREFIX_DARK = "flow_cached_wallpaper_dark_tmp_";
    private static final String WALLPAPER_URI_STRING =
            "content://io.github.dx101625.chatgptflow.liquidglass.settings/wallpaper";
    private static final String WALLPAPER_DARK_URI_STRING =
            "content://io.github.dx101625.chatgptflow.liquidglass.settings/wallpaper_dark";
    private static final int MAX_SAVE_EDGE = 2400;
    private static final int MAX_DECODE_EDGE = 1600;
    private static final int VERIFY_DECODE_EDGE = 256;
    private static final long MAX_HOST_CACHE_BYTES = 24L * 1024L * 1024L;
    private static final AtomicLong TEMP_FILE_SEQ = new AtomicLong();
    private static final ConcurrentHashMap<String, DirCacheState> DIR_STATES = new ConcurrentHashMap<>();

    private static final class DirCacheState {
        final Object lock = new Object();
        long epoch;
    }

    private static final class HostCacheEntry {
        final long version;
        final File file;

        HostCacheEntry(long version, File file) {
            this.version = version;
            this.file = file;
        }
    }

    static Uri wallpaperUri() {
        return wallpaperUri(false);
    }

    static Uri wallpaperUri(boolean dark) {
        return Uri.parse(dark ? WALLPAPER_DARK_URI_STRING : WALLPAPER_URI_STRING);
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
        return wallpaperFile(context, false);
    }

    static File wallpaperFile(Context context, boolean dark) {
        return new File(context.getFilesDir(), dark ? FILE_NAME_DARK : FILE_NAME);
    }

    static boolean hasWallpaper(Context context) {
        return hasWallpaper(context, false);
    }

    static boolean hasWallpaper(Context context, boolean dark) {
        if (context == null) return false;
        File f = wallpaperFile(context, dark);
        return f.isFile() && f.length() > 0L;
    }

    static boolean hasAnyWallpaper(Context context) {
        return hasWallpaper(context, false) || hasWallpaper(context, true);
    }

    static boolean clearWallpaper(Context context) {
        return clearWallpaper(context, false);
    }

    static boolean clearWallpaper(Context context, boolean dark) {
        if (context == null) return false;
        File f = wallpaperFile(context, dark);
        return !f.exists() || f.delete();
    }

    static void clearAllWallpapers(Context context) {
        clearWallpaper(context, false);
        clearWallpaper(context, true);
    }

    /** Copies and downscales a user-picked image into module private storage without storage permissions. */
    static boolean saveFromUri(Context context, Uri sourceUri) {
        return saveFromUri(context, sourceUri, false);
    }

    static boolean saveFromUri(Context context, Uri sourceUri, boolean dark) {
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

            File target = wallpaperFile(context, dark);
            File temp = new File(context.getFilesDir(), (dark ? FILE_NAME_DARK : FILE_NAME) + ".tmp");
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
        return loadLocalPrepared(context, blurDp, false);
    }

    static Bitmap loadLocalPrepared(Context context, int blurDp, boolean dark) {
        if (context == null) return null;
        return loadFromFilePrepared(wallpaperFile(context, dark), blurDp);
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

    private static DirCacheState dirState(File dir, boolean dark) {
        String key;
        try {
            key = dir.getCanonicalPath();
        } catch (Throwable ignored) {
            key = dir.getAbsolutePath();
        }
        key = key + (dark ? "#dark" : "#light");
        DirCacheState existing = DIR_STATES.get(key);
        if (existing != null) return existing;
        DirCacheState created = new DirCacheState();
        DirCacheState prev = DIR_STATES.putIfAbsent(key, created);
        return prev != null ? prev : created;
    }

    private static boolean belongsToSlot(String name, boolean dark) {
        if (name == null || name.isEmpty()) return false;
        if (dark) return name.startsWith(HOST_CACHE_PREFIX_DARK);
        return name.startsWith(HOST_CACHE_PREFIX) && !name.startsWith(HOST_CACHE_PREFIX_DARK);
    }

    private static HostCacheEntry readHostCacheEntry(File dir, boolean dark) {
        if (dir == null) return null;
        File meta = hostMetaFile(dir, dark);
        if (meta == null || !meta.isFile()) return null;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(meta), StandardCharsets.UTF_8))) {
            String verLine = br.readLine();
            if (verLine == null) return null;
            long parsed = Long.parseLong(verLine.trim());
            if (parsed <= 0L) return null;
            String nameLine = br.readLine();
            File img;
            if (nameLine != null && !nameLine.trim().isEmpty()) {
                String safeName = nameLine.trim();
                if (!isSafeCacheFileName(safeName, dark)) return null;
                img = new File(dir, safeName);
            } else {
                // Backward compatibility with legacy v2.0.1 single-line version metadata.
                img = new File(dir, dark ? HOST_CACHE_FILE_NAME_DARK : HOST_CACHE_FILE_NAME);
            }
            if (!img.isFile() || img.length() <= 0L) return null;
            return new HostCacheEntry(parsed, img);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean isSafeCacheFileName(String name, boolean dark) {
        return belongsToSlot(name, dark)
                && name.indexOf('/') < 0
                && name.indexOf('\\') < 0
                && !name.contains("..");
    }

    static File hostCacheFile(File dir) {
        return hostCacheFile(dir, false);
    }

    static File hostCacheFile(File dir, boolean dark) {
        if (dir == null) return null;
        DirCacheState state = dirState(dir, dark);
        synchronized (state.lock) {
            HostCacheEntry entry = readHostCacheEntry(dir, dark);
            if (entry != null) return entry.file;
        }
        return new File(dir, dark ? HOST_CACHE_FILE_NAME_DARK : HOST_CACHE_FILE_NAME);
    }

    static File hostMetaFile(File dir) {
        return hostMetaFile(dir, false);
    }

    static File hostMetaFile(File dir, boolean dark) {
        return dir == null ? null : new File(dir, dark ? HOST_CACHE_META_NAME_DARK : HOST_CACHE_META_NAME);
    }

    static long readHostCachedVersion(File dir) {
        return readHostCachedVersion(dir, false);
    }

    static long readHostCachedVersion(File dir, boolean dark) {
        if (dir == null) return 0L;
        DirCacheState state = dirState(dir, dark);
        synchronized (state.lock) {
            HostCacheEntry entry = readHostCacheEntry(dir, dark);
            return entry != null ? entry.version : 0L;
        }
    }

    /** Memory-only generation bump so in-flight host cache writes abort before touching disk. */
    static void invalidateHostCacheEpoch(Context context) {
        invalidateHostCacheEpoch(context, false);
    }

    static void invalidateHostCacheEpoch(Context context, boolean dark) {
        invalidateHostCacheEpoch(hostStorageDir(context), dark);
    }

    static void invalidateHostCacheEpoch(File dir) {
        invalidateHostCacheEpoch(dir, false);
    }

    static void invalidateHostCacheEpoch(File dir, boolean dark) {
        if (dir == null) return;
        DirCacheState state = dirState(dir, dark);
        synchronized (state.lock) {
            state.epoch++;
        }
    }

    static void clearHostCache(Context context) {
        clearHostCache(context, false);
    }

    static void clearHostCache(Context context, boolean dark) {
        clearHostCache(hostStorageDir(context), dark);
    }

    static void clearHostCache(File dir) {
        clearHostCache(dir, false);
    }

    static void clearHostCache(File dir, boolean dark) {
        if (dir == null) return;
        DirCacheState state = dirState(dir, dark);
        synchronized (state.lock) {
            state.epoch++;
            try {
                File meta = hostMetaFile(dir, dark);
                if (meta != null && meta.isFile()) meta.delete();
            } catch (Throwable ignored) {
            }
            try {
                File[] files = dir.listFiles();
                if (files != null) {
                    for (File f : files) {
                        if (f != null && f.isFile() && belongsToSlot(f.getName(), dark)) {
                            f.delete();
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
    }

    /**
     * Atomically writes a validated wallpaper stream into a versioned file and switches the version index.
     * Existing good cache is never clobbered if the stream is corrupt/truncated, if metadata persistence fails,
     * or if a concurrent clear/newer commit invalidated this write's epoch.
     */
    static boolean writeHostCacheFromStream(File dir, InputStream source, long targetVersion) {
        return writeHostCacheFromStream(dir, source, targetVersion, false);
    }

    static boolean writeHostCacheFromStream(File dir, InputStream source, long targetVersion, boolean dark) {
        if (dir == null || source == null || targetVersion <= 0L) return false;
        if (!dir.exists() && !dir.mkdirs()) return false;
        DirCacheState state = dirState(dir, dark);
        final long startEpoch;
        synchronized (state.lock) {
            startEpoch = state.epoch;
        }
        long seq = TEMP_FILE_SEQ.incrementAndGet();
        File imgTemp = new File(dir, (dark ? HOST_CACHE_TEMP_PREFIX_DARK : HOST_CACHE_TEMP_PREFIX) + seq + ".tmp");
        File versionedFile = new File(dir, (dark ? HOST_CACHE_VERSION_PREFIX_DARK : HOST_CACHE_VERSION_PREFIX) + targetVersion + "_" + seq + ".jpg");
        File metaTarget = hostMetaFile(dir, dark);
        File metaTemp = new File(dir, (dark ? HOST_CACHE_META_NAME_DARK : HOST_CACHE_META_NAME) + ".tmp");
        boolean committed = false;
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
                        return false;
                    }
                    out.write(buf, 0, n);
                }
                out.flush();
                try {
                    out.getFD().sync();
                } catch (Throwable ignored) {
                }
            }
            if (total <= 16L || !hasImageSignature(header, headerLen)) {
                return false;
            }
            if (!verifyImageFile(imgTemp, header, headerLen)) {
                return false;
            }
            synchronized (state.lock) {
                if (state.epoch != startEpoch) {
                    return false;
                }
                if (!moveReplacing(imgTemp, versionedFile)) {
                    return false;
                }
                try (FileOutputStream metaOut = new FileOutputStream(metaTemp)) {
                    String payload = Long.toString(targetVersion) + "\n" + versionedFile.getName() + "\n";
                    metaOut.write(payload.getBytes(StandardCharsets.UTF_8));
                    metaOut.flush();
                    try {
                        metaOut.getFD().sync();
                    } catch (Throwable ignored) {
                    }
                }
                if (!moveReplacing(metaTemp, metaTarget)) {
                    return false;
                }
                state.epoch++;
                committed = true;
                cleanupObsoleteHostFilesLocked(dir, versionedFile.getName(), dark);
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        } finally {
            if (imgTemp.isFile()) imgTemp.delete();
            if (metaTemp.isFile()) metaTemp.delete();
            if (!committed && versionedFile.isFile()) versionedFile.delete();
        }
    }

    private static void cleanupObsoleteHostFilesLocked(File dir, String keepImageName, boolean dark) {
        try {
            File[] files = dir.listFiles();
            if (files == null) return;
            String metaName = dark ? HOST_CACHE_META_NAME_DARK : HOST_CACHE_META_NAME;
            for (File f : files) {
                if (f == null || !f.isFile()) continue;
                String name = f.getName();
                if (!belongsToSlot(name, dark)) continue;
                if (name.equals(metaName) || name.equals(keepImageName)) continue;
                if (name.endsWith(".tmp")) continue;
                f.delete();
            }
        } catch (Throwable ignored) {
        }
    }

    private static boolean moveReplacing(File src, File dst) {
        try {
            Files.move(src.toPath(), dst.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            return true;
        } catch (Throwable ignored) {
        }
        try {
            Files.move(src.toPath(), dst.toPath(), StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (Throwable ignored) {
        }
        if (dst.exists() && !dst.delete()) return false;
        return src.renameTo(dst);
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

    /** Verifies both container structure (catches truncated streams) and actual pixel decoding. */
    private static boolean verifyImageFile(File file, byte[] header, int headerLen) {
        if (file == null || !file.isFile() || file.length() <= 16L) return false;
        if ((header[0] & 0xff) == 0xff && (header[1] & 0xff) == 0xd8 && (header[2] & 0xff) == 0xff) {
            if (!verifyJpegStructure(file)) return false;
        } else if ((header[0] & 0xff) == 0x89 && header[1] == 0x50 && header[2] == 0x4e && header[3] == 0x47) {
            if (!verifyPngStructure(file)) return false;
        } else if (headerLen >= 12 && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F') {
            if (!verifyWebpStructure(file)) return false;
        } else {
            return false;
        }
        int androidRes = tryAndroidDecode(file);
        if (androidRes >= 0) return androidRes > 0;
        return verifyDesktopImageIo(file);
    }

    private static boolean verifyJpegStructure(File file) {
        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            long len = raf.length();
            if (len < 32L || raf.readUnsignedByte() != 0xff || raf.readUnsignedByte() != 0xd8) return false;
            boolean seenSof = false;
            boolean seenSos = false;
            long pos = 2L;
            while (pos < len) {
                raf.seek(pos);
                int b = raf.read();
                if (b != 0xff) return false;
                int marker = raf.read();
                while (marker == 0xff) marker = raf.read();
                if (marker < 0) return false;
                pos = raf.getFilePointer();
                if (marker == 0xd9) return false; // EOI before SOS
                if (marker == 0x01 || (marker >= 0xd0 && marker <= 0xd8)) continue;
                if (pos + 2L > len) return false;
                int segLen = raf.readUnsignedShort();
                if (segLen < 2 || pos + segLen > len) return false;
                if ((marker >= 0xc0 && marker <= 0xc3) || (marker >= 0xc5 && marker <= 0xc7)
                        || (marker >= 0xc9 && marker <= 0xcb) || (marker >= 0xcd && marker <= 0xcf)) {
                    if (segLen < 8) return false;
                    raf.readUnsignedByte(); // precision
                    int height = raf.readUnsignedShort();
                    int width = raf.readUnsignedShort();
                    if (width <= 0 || height <= 0) return false;
                    seenSof = true;
                } else if (marker == 0xda) {
                    seenSos = true;
                    pos += segLen;
                    break;
                }
                pos += segLen;
            }
            if (!seenSof || !seenSos || pos >= len) return false;
            // Confirm an EOI (FF D9) marker terminates the entropy-coded stream.
            raf.seek(pos);
            byte[] buf = new byte[8192];
            int prev = -1;
            int n;
            while ((n = raf.read(buf)) > 0) {
                for (int i = 0; i < n; i++) {
                    int cur = buf[i] & 0xff;
                    if (prev == 0xff && cur == 0xd9) return true;
                    prev = cur;
                }
            }
            return false;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean verifyPngStructure(File file) {
        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            long len = raf.length();
            if (len < 33L) return false;
            byte[] sig = new byte[8];
            raf.readFully(sig);
            if ((sig[0] & 0xff) != 0x89 || sig[1] != 'P' || sig[2] != 'N' || sig[3] != 'G'
                    || sig[4] != 0x0d || sig[5] != 0x0a || sig[6] != 0x1a || sig[7] != 0x0a) {
                return false;
            }
            boolean seenIhdr = false;
            boolean seenIdat = false;
            long pos = 8L;
            while (pos + 12L <= len) {
                raf.seek(pos);
                int chunkLen = raf.readInt();
                if (chunkLen < 0 || pos + 12L + chunkLen > len) return false;
                int type = raf.readInt();
                if (type == 0x49484452) { // IHDR
                    if (chunkLen != 13) return false;
                    int width = raf.readInt();
                    int height = raf.readInt();
                    if (width <= 0 || height <= 0) return false;
                    seenIhdr = true;
                } else if (type == 0x49444154) { // IDAT
                    seenIdat = true;
                } else if (type == 0x49454e44) { // IEND
                    return seenIhdr && seenIdat && chunkLen == 0;
                }
                pos += 12L + chunkLen;
            }
            return false;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean verifyWebpStructure(File file) {
        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            long len = raf.length();
            if (len < 20L) return false;
            byte[] h = new byte[12];
            raf.readFully(h);
            if (h[0] != 'R' || h[1] != 'I' || h[2] != 'F' || h[3] != 'F'
                    || h[8] != 'W' || h[9] != 'E' || h[10] != 'B' || h[11] != 'P') {
                return false;
            }
            long riffSize = ((long) (h[4] & 0xff))
                    | (((long) (h[5] & 0xff)) << 8)
                    | (((long) (h[6] & 0xff)) << 16)
                    | (((long) (h[7] & 0xff)) << 24);
            return riffSize >= 12L && riffSize + 8L <= len;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static int tryAndroidDecode(File file) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return 0;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, VERIFY_DECODE_EDGE);
            opts.inPreferredConfig = Bitmap.Config.RGB_565;
            Bitmap bmp = BitmapFactory.decodeFile(file.getAbsolutePath(), opts);
            if (bmp == null) return 0;
            boolean valid = bmp.getWidth() > 0 && bmp.getHeight() > 0;
            bmp.recycle();
            return valid ? 1 : 0;
        } catch (LinkageError ignored) {
            return -1;
        } catch (RuntimeException ex) {
            String msg = ex.getMessage();
            if (msg != null && msg.contains("Stub")) return -1;
            return 0;
        }
    }

    private static boolean verifyDesktopImageIo(File file) {
        try {
            Class<?> imageIo = Class.forName("javax.imageio.ImageIO");
            Object img = imageIo.getMethod("read", File.class).invoke(null, file);
            if (img == null) return false;
            int w = (Integer) img.getClass().getMethod("getWidth").invoke(img);
            int h = (Integer) img.getClass().getMethod("getHeight").invoke(img);
            return w > 0 && h > 0;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Single-IPC sync from module SettingsProvider into host-private cache (uses openInputStream to avoid fdsan double-close). */
    static boolean syncRemoteToHostCache(Context context, long targetVersion) {
        return syncRemoteToHostCache(context, targetVersion, false);
    }

    static boolean syncRemoteToHostCache(Context context, long targetVersion, boolean dark) {
        if (context == null || targetVersion <= 0L) return false;
        File dir = hostStorageDir(context);
        if (dir == null) return false;
        try (InputStream in = context.getContentResolver().openInputStream(wallpaperUri(dark))) {
            if (in == null) return false;
            return writeHostCacheFromStream(dir, in, targetVersion, dark);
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
        return loadHostPrepared(context, targetVersion, blurDp, false);
    }

    static HostLoadResult loadHostPrepared(Context context, long targetVersion, int blurDp, boolean dark) {
        if (context == null) return new HostLoadResult(null, 0L, false);
        File dir = hostStorageDir(context);
        HostCacheEntry existing = null;
        if (dir != null) {
            DirCacheState state = dirState(dir, dark);
            synchronized (state.lock) {
                existing = readHostCacheEntry(dir, dark);
            }
        }

        if (targetVersion > 0L && existing != null && existing.version == targetVersion) {
            Bitmap cached = loadFromFilePrepared(existing.file, blurDp);
            if (cached != null) {
                return new HostLoadResult(cached, targetVersion, true);
            }
        }

        if (targetVersion > 0L && syncRemoteToHostCache(context, targetVersion, dark)) {
            HostCacheEntry freshEntry = null;
            if (dir != null) {
                DirCacheState state = dirState(dir, dark);
                synchronized (state.lock) {
                    freshEntry = readHostCacheEntry(dir, dark);
                }
            }
            if (freshEntry != null) {
                Bitmap fresh = loadFromFilePrepared(freshEntry.file, blurDp);
                if (fresh != null) {
                    return new HostLoadResult(fresh, freshEntry.version, freshEntry.version == targetVersion);
                }
            }
        }

        if (existing != null) {
            Bitmap fallback = loadFromFilePrepared(existing.file, blurDp);
            if (fallback != null) {
                return new HostLoadResult(fallback, existing.version, false);
            }
        }

        Bitmap direct = loadRemotePrepared(context, blurDp, dark);
        return new HostLoadResult(direct, direct != null ? targetVersion : 0L, direct != null);
    }

    /** Direct cross-process load fallback via SettingsProvider#openFile. */
    static Bitmap loadRemotePrepared(Context context, int blurDp) {
        return loadRemotePrepared(context, blurDp, false);
    }

    static Bitmap loadRemotePrepared(Context context, int blurDp, boolean dark) {
        if (context == null) return null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (ParcelFileDescriptor pfd = context.getContentResolver().openFileDescriptor(wallpaperUri(dark), "r")) {
                if (pfd == null) return null;
                BitmapFactory.decodeFileDescriptor(pfd.getFileDescriptor(), null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, MAX_DECODE_EDGE);
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            Bitmap bmp;
            try (ParcelFileDescriptor pfd = context.getContentResolver().openFileDescriptor(wallpaperUri(dark), "r")) {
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
