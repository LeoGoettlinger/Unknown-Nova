package net.spectre.client.media;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** CEF's BGRA pixels -> the public GPU API's RGBA8. No GL-specific texture access. */
public final class MediaPixels {
    private MediaPixels() {}
    public static int byteSize(int width, int height) {
        if (width < 1 || height < 1 || width > 1920 || height > 1080)
            throw new IllegalArgumentException("Media frame dimensions exceed the upload bound");
        return Math.multiplyExact(Math.multiplyExact(width, height), 4);
    }
    /** Preserves source/destination positions, limits and byte order, including sliced/direct buffers. */
    public static void bgraToRgba(ByteBuffer source, ByteBuffer destination, int width, int height) {
        int size = byteSize(width, height);
        if (source.remaining() < size || destination.remaining() < size)
            throw new IllegalArgumentException("Incomplete media pixel buffer");
        if (destination.isReadOnly()) throw new IllegalArgumentException("Media destination is read-only");
        var src = source.duplicate().order(ByteOrder.LITTLE_ENDIAN);
        var dst = destination.duplicate().order(ByteOrder.LITTLE_ENDIAN);
        for (int offset = 0; offset < size; offset += 4) {
            int bgra = src.getInt(source.position() + offset);
            int rgba = (bgra & 0xff00ff00) | ((bgra >>> 16) & 0xff) | ((bgra & 0xff) << 16);
            dst.putInt(destination.position() + offset, rgba);
        }
    }
}
