package com.um.floodwatch.ui.report;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.net.Uri;
import androidx.exifinterface.media.ExifInterface;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

public final class LocalPhotoStorage {
    private static final int MAX_EDGE = 1600;
    private static final int MIN_EDGE = 640;
    private static final int MAX_OUTPUT_BYTES = 2 * 1024 * 1024;
    private final Context context;

    public LocalPhotoStorage(Context context) {
        this.context = context.getApplicationContext();
    }

    public File createCameraFile() throws IOException {
        File folder = new File(context.getCacheDir(), "incident-camera");
        if (!folder.exists() && !folder.mkdirs()) throw new IOException("Could not create camera cache");
        return File.createTempFile("incident-", ".jpg", folder);
    }

    public String store(Uri source, String uid, String reportId) throws IOException {
        ContentResolver resolver = context.getContentResolver();
        int orientation = readOrientation(resolver, source);
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream input = resolver.openInputStream(source)) {
            if (input == null) throw new IOException("Image is not readable");
            BitmapFactory.decodeStream(input, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0
                || (long) bounds.outWidth * bounds.outHeight > 100_000_000L) {
            throw new IOException("Selected file is not a supported image");
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, MAX_EDGE);
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap bitmap;
        try (InputStream input = resolver.openInputStream(source)) {
            if (input == null) throw new IOException("Image is not readable");
            bitmap = BitmapFactory.decodeStream(input, null, options);
        }
        if (bitmap == null) throw new IOException("Image decoder rejected the file");
        try {
            bitmap = applyOrientation(bitmap, orientation);
            byte[] jpeg = compressWithinLimit(bitmap);
            File folder = new File(new File(new File(context.getFilesDir(), "reports"), safe(uid)), safe(reportId));
            if (!folder.exists() && !folder.mkdirs()) throw new IOException("Could not prepare private photo storage");
            File output = new File(folder, "photo.jpg");
            try (FileOutputStream stream = new FileOutputStream(output)) {
                stream.write(jpeg);
                stream.flush();
            }
            return "reports/" + safe(uid) + "/" + safe(reportId) + "/photo.jpg";
        } finally {
            if (!bitmap.isRecycled()) bitmap.recycle();
        }
    }

    public File fileFor(String uid, String reportId) {
        return new File(new File(new File(new File(context.getFilesDir(), "reports"), safe(uid)), safe(reportId)), "photo.jpg");
    }

    public void delete(String uid, String reportId) {
        File file = fileFor(uid, reportId);
        if (file.exists()) file.delete();
    }

    private Bitmap applyOrientation(Bitmap source, int orientation) {
        Matrix matrix = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL: matrix.setScale(-1f, 1f); break;
            case ExifInterface.ORIENTATION_ROTATE_180: matrix.setRotate(180f); break;
            case ExifInterface.ORIENTATION_FLIP_VERTICAL: matrix.setScale(1f, -1f); break;
            case ExifInterface.ORIENTATION_TRANSPOSE: matrix.setRotate(90f); matrix.postScale(-1f, 1f); break;
            case ExifInterface.ORIENTATION_ROTATE_90: matrix.setRotate(90f); break;
            case ExifInterface.ORIENTATION_TRANSVERSE: matrix.setRotate(-90f); matrix.postScale(-1f, 1f); break;
            case ExifInterface.ORIENTATION_ROTATE_270: matrix.setRotate(-90f); break;
            default: return source;
        }
        Bitmap corrected = Bitmap.createBitmap(source, 0, 0, source.getWidth(), source.getHeight(), matrix, true);
        if (corrected != source) source.recycle();
        return corrected;
    }

    private int readOrientation(ContentResolver resolver, Uri uri) {
        try (InputStream input = resolver.openInputStream(uri)) {
            if (input == null) return ExifInterface.ORIENTATION_NORMAL;
            return new ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        } catch (IOException ignored) {
            return ExifInterface.ORIENTATION_NORMAL;
        }
    }

    private byte[] compressWithinLimit(Bitmap source) throws IOException {
        Bitmap working = source;
        boolean copied = false;
        try {
            int edge = Math.max(working.getWidth(), working.getHeight());
            while (true) {
                for (int quality = 82; quality >= 42; quality -= 10) {
                    ByteArrayOutputStream output = new ByteArrayOutputStream();
                    if (!working.compress(Bitmap.CompressFormat.JPEG, quality, output)) throw new IOException("Image compression failed");
                    if (output.size() <= MAX_OUTPUT_BYTES) return output.toByteArray();
                }
                if (edge <= MIN_EDGE) throw new IOException("Compressed photo is larger than the 2 MB upload limit");
                int nextEdge = Math.max(MIN_EDGE, Math.round(edge * 0.75f));
                float scale = (float) nextEdge / edge;
                Bitmap scaled = Bitmap.createScaledBitmap(working, Math.max(1, Math.round(working.getWidth() * scale)),
                    Math.max(1, Math.round(working.getHeight() * scale)), true);
                if (scaled != working) {
                    working.recycle();
                    working = scaled;
                    copied = true;
                }
                edge = nextEdge;
            }
        } finally {
            if (copied && !working.isRecycled()) working.recycle();
        }
    }

    private int sampleSize(int width, int height, int maxEdge) {
        int sample = 1;
        while (Math.max(width / sample, height / sample) > maxEdge && sample < 16) sample *= 2;
        return sample;
    }

    private String safe(String value) {
        if (value == null || !value.matches("[A-Za-z0-9_-]{1,128}")) throw new IllegalArgumentException("Invalid storage identifier");
        return value;
    }
}