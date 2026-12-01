package com.iingstd.photoprint;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ImageDecoder;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.FileOutputStream;
import java.util.List;

final class EscprPrinter {
    private static final int RENDER_ROWS = 192;
    private static final int ENCODE_ROWS = 24;
    private static final float PIXELS_PER_MM = 360f / 25.4f;

    record Options(int paper, int media, int quality, boolean monochrome,
                   boolean landscape, int copies, String pages, int layout, int rotation,
                   boolean object, float widthMm, float heightMm) {}

    private static native int open(String path, int paper, int media, int quality, boolean mono);
    private static native int width();
    private static native int height();
    private static native int startPage(int remaining);
    private static native int rows(int[] pixels, int count);
    private static native int endPage(int remaining);
    private static native int finish();
    private static native void close();

    interface PdfSelectionListener {
        void onSelection(int total, int[] selected);
    }

    static synchronized void encode(Context context, File spool, List<Uri> files,
                                    String mime, Options options, PdfSelectionListener listener) throws IOException {
        System.loadLibrary("iing_escpr");
        check(open(spool.getPath(), options.paper(), options.media(), options.quality(),
                options.monochrome()), "pengaturan");
        try {
            Bitmap band = Bitmap.createBitmap(width(), RENDER_ROWS, Bitmap.Config.ARGB_8888);
            int[] pixels = new int[band.getWidth() * ENCODE_ROWS];
            try {
                if ("application/pdf".equals(mime)) {
                    renderPdf(context, files.get(0), options, band, pixels, listener);
                } else {
                    renderPhotos(context, files, options, band, pixels);
                }
            } finally {
                band.recycle();
            }
            check(finish(), "menutup pekerjaan");
            if (spool.length() == 0) throw new IOException("Spool ESC/P-R kosong");
        } finally {
            close();
        }
    }

    private static void renderPdf(Context context, Uri uri, Options options,
                                  Bitmap band, int[] pixels, PdfSelectionListener listener) throws IOException {
        File source = File.createTempFile("epson-source-", ".pdf", context.getCacheDir());
        try {
            // A document provider may return a pipe; PdfRenderer requires a seekable descriptor.
            try (InputStream in = context.getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(source)) {
                if (in == null) throw new IOException("PDF tidak bisa dibuka");
                byte[] buffer = new byte[64 * 1024];
                int count;
                while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
            }
            ParcelFileDescriptor descriptor =
                    ParcelFileDescriptor.open(source, ParcelFileDescriptor.MODE_READ_ONLY);
            PdfRenderer opened;
            try {
                opened = new PdfRenderer(descriptor);
            } catch (IOException | RuntimeException failure) {
                descriptor.close();
                throw failure;
            }
            try (PdfRenderer pdf = opened) {
                int total = pdf.getPageCount();
                int[] pages = Ipp.parsePages(options.pages(), total);
                int remaining = Math.multiplyExact(pages.length, options.copies());
                listener.onSelection(total, pages);
                for (int copy = 0; copy < options.copies(); copy++) {
                    for (int number : pages) {
                        try (PdfRenderer.Page page = pdf.openPage(number - 1)) {
                            RectF area = contentArea(options.landscape());
                            float scale = Math.min(area.width() / page.getWidth(),
                                    area.height() / page.getHeight());
                            Matrix full = new Matrix();
                            full.setScale(scale, scale);
                            full.postTranslate(area.centerX() - scale * page.getWidth() / 2,
                                    area.centerY() - scale * page.getHeight() / 2);
                            orient(full, options.landscape());
                            writePage(remaining--, band, pixels, (canvas, top, count) -> {
                                Matrix transform = new Matrix(full);
                                transform.postTranslate(0, -top);
                                page.render(band, new android.graphics.Rect(0, 0, band.getWidth(), count),
                                        transform, PdfRenderer.Page.RENDER_MODE_FOR_PRINT);
                            });
                        }
                    }
                }
            }
        } finally {
            source.delete();
        }
    }

    private static void renderPhotos(Context context, List<Uri> files, Options options,
                                     Bitmap band, int[] pixels) throws IOException {
        Bitmap[] images = new Bitmap[files.size()];
        RectF[] bounds = new RectF[files.size()];
        RectF area = contentArea(options.landscape());
        try {
            RectF[] cells = files.size() > 1 ? MainActivity.inlineCells(
                    (area.right + area.left) / PIXELS_PER_MM + 6,
                    (area.bottom + area.top) / PIXELS_PER_MM + 6,
                    options.widthMm(), options.heightMm(), files.size()) : null;
            for (int i = 0; i < images.length; i++) {
                int maxEdge = files.size() > 1
                        ? Math.max(1, Math.min(2000, Math.round(
                                Math.max(options.widthMm(), options.heightMm()) * PIXELS_PER_MM)))
                        : 4200;
                final int pixelBudget = 12_000_000 / files.size();
                Bitmap raw = ImageDecoder.decodeBitmap(
                        ImageDecoder.createSource(context.getContentResolver(), files.get(i)),
                        (decoder, info, source) -> {
                            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                            int w = info.getSize().getWidth(), h = info.getSize().getHeight();
                            float scale = Math.min(1f, Math.min((float) maxEdge / Math.max(w, h),
                                    (float) Math.sqrt(pixelBudget / ((double) w * h))));
                            decoder.setTargetColorSpace(android.graphics.ColorSpace.get(
                                    android.graphics.ColorSpace.Named.SRGB));
                            decoder.setTargetSize(Math.max(1, Math.round(w * scale)),
                                    Math.max(1, Math.round(h * scale)));
                        });
                images[i] = raw;
                images[i] = MainActivity.editBitmap(raw, options.rotation(), 0, 50, 50);
                if (images[i] != raw) raw.recycle();
                boolean fill = options.layout() == 2 && !options.object();
                RectF box = area;
                if (cells != null) {
                    RectF cell = cells[i];
                    float edge = 3 * PIXELS_PER_MM;
                    box = new RectF(cell.left * PIXELS_PER_MM - edge, cell.top * PIXELS_PER_MM - edge,
                            cell.right * PIXELS_PER_MM - edge, cell.bottom * PIXELS_PER_MM - edge);
                    fill = false;
                } else if (options.widthMm() > 0) {
                    float w = options.widthMm() * PIXELS_PER_MM, h = options.heightMm() * PIXELS_PER_MM;
                    float x = options.object() ? area.left : area.centerX() - w / 2;
                    float y = options.object() || options.paper() == 3 ? area.top : area.centerY() - h / 2;
                    box = new RectF(x, y, x + w, y + h);
                }
                bounds[i] = place(images[i], box, fill, options.paper() == 3 && !fill);
            }
            Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
            Matrix transform = new Matrix();
            orient(transform, options.landscape());
            for (int remaining = options.copies(); remaining > 0; remaining--) {
                writePage(remaining, band, pixels, (canvas, top, count) -> {
                    canvas.save();
                    canvas.translate(0, -top);
                    canvas.concat(transform);
                    canvas.clipRect(area);
                    for (int i = 0; i < images.length; i++) {
                        canvas.drawBitmap(images[i], null, bounds[i], paint);
                    }
                    canvas.restore();
                });
            }
        } finally {
            for (Bitmap image : images) if (image != null) image.recycle();
        }
    }

    private static RectF contentArea(boolean landscape) {
        int w = landscape ? height() : width();
        int h = landscape ? width() : height();
        float inset = 2 * PIXELS_PER_MM; // Additional to the driver’s approximate 3 mm margins.
        return new RectF(inset, inset, w - inset, h - inset);
    }

    private static void orient(Matrix matrix, boolean landscape) {
        if (landscape) {
            matrix.postRotate(90);
            matrix.postTranslate(width(), 0);
        }
    }

    private static RectF place(Bitmap bitmap, RectF box, boolean fill, boolean topAlign) {
        float xScale = box.width() / bitmap.getWidth(), yScale = box.height() / bitmap.getHeight();
        float scale = fill ? Math.max(xScale, yScale) : Math.min(xScale, yScale);
        float w = bitmap.getWidth() * scale, h = bitmap.getHeight() * scale;
        float left = box.centerX() - w / 2;
        float top = topAlign ? box.top : box.centerY() - h / 2;
        return new RectF(left, top, left + w, top + h);
    }

    private interface BandRenderer {
        void render(Canvas canvas, int top, int count);
    }

    private static void writePage(int remaining, Bitmap band, int[] pixels, BandRenderer render)
            throws IOException {
        check(startPage(Math.min(remaining, 255)), "memulai halaman");
        Canvas canvas = new Canvas(band);
        for (int top = 0; top < height(); top += RENDER_ROWS) {
            int count = Math.min(RENDER_ROWS, height() - top);
            band.eraseColor(Color.WHITE);
            render.render(canvas, top, count);
            for (int y = 0; y < count; y += ENCODE_ROWS) {
                int lines = Math.min(ENCODE_ROWS, count - y);
                band.getPixels(pixels, 0, band.getWidth(), 0, y, band.getWidth(), lines);
                check(rows(pixels, lines), "enkode raster");
            }
        }
        check(endPage(Math.min(remaining - 1, 254)), "menutup halaman");
    }

    private static void check(int status, String stage) throws IOException {
        if (status != 0) throw new IOException("ESC/P-R " + stage + " (" + status + ")");
    }
}
