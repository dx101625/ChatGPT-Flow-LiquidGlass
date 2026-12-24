package app.chatgpt.flow;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * Zero-permission static wallpaper persistence, cross-process read via SettingsProvider#openFile,
 * and one-shot pre-blurring so runtime drawing costs zero Gaussian blur overhead.
 */
final class WallpaperStore {
    static final String FILE_NAME = "custom_wallpaper.jpg";
    static final Uri WALLPAPER_URI = Uri.parse(
            "content://io.github.dx101625.chatgptflow.liquidglass.settings/wallpaper");
    private static final int MAX_SAVE_EDGE = 2400;
    private static final int MAX_DECODE_EDGE = 1600;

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
        File file = wallpaperFile(context);
        if (!file.isFile() || file.length() <= 0L) return null;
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

    /** Loads and pre-blurs the custom wallpaper cross-process via SettingsProvider#openFile (used in ChatGPT). */
    static Bitmap loadRemotePrepared(Context context, int blurDp) {
        if (context == null) return null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (ParcelFileDescriptor pfd = context.getContentResolver().openFileDescriptor(WALLPAPER_URI, "r")) {
                if (pfd == null) return null;
                BitmapFactory.decodeFileDescriptor(pfd.getFileDescriptor(), null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, MAX_DECODE_EDGE);
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            Bitmap bmp;
            try (ParcelFileDescriptor pfd = context.getContentResolver().openFileDescriptor(WALLPAPER_URI, "r")) {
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
