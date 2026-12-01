package com.iingstd.photoprint;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.function.IntConsumer;

final class PrintSendProgress extends FilterInputStream {
    private final long length;
    private final IntConsumer onProgress;
    private long transferred;
    private int buffered;
    private int displayed;

    PrintSendProgress(InputStream input, long length, IntConsumer onProgress) {
        super(input);
        this.length = length;
        this.onProgress = onProgress;
    }

    @Override
    public int read(byte[] buffer, int offset, int count) throws IOException {
        // The USB sender requests more data only after sending the entire previous buffer.
        transferred += buffered;
        int percent = (int) (100.0 * transferred / length);
        if (percent > displayed) {
            displayed = percent;
            onProgress.accept(percent);
        }
        int read = super.read(buffer, offset, count);
        buffered = Math.max(0, read);
        return read;
    }
}
