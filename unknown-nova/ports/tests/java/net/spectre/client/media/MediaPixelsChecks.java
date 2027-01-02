package net.spectre.client.media;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Random;

/** CPU conversion/bounds contracts; does not certify GPU submission or native Chromium. */
public final class MediaPixelsChecks {
    private static int checks;
    private static void equal(int expected, int actual, String message) {
        checks++;
        if (expected != actual) throw new AssertionError(message + ": " + expected + " != " + actual);
    }
    private static void reject(Runnable action, String message) {
        checks++;
        try { action.run(); } catch (IllegalArgumentException expected) { return; }
        throw new AssertionError(message);
    }
    public static void main(String[] args) {
        equal(4, MediaPixels.byteSize(1,1), "one pixel");
        equal(1920*1080*4, MediaPixels.byteSize(1920,1080), "maximum bounded frame");
        for (int[] dimensions : new int[][]{{0,1},{1,0},{-1,1},{1921,1},{1,1081},{Integer.MAX_VALUE,Integer.MAX_VALUE}})
            reject(() -> MediaPixels.byteSize(dimensions[0],dimensions[1]), "invalid dimensions");
        Random random = new Random(0x4e6f7661L);
        for (boolean direct : new boolean[]{false,true}) {
            ByteBuffer src = direct ? ByteBuffer.allocateDirect(1040) : ByteBuffer.allocate(1040);
            ByteBuffer dst = direct ? ByteBuffer.allocateDirect(1040) : ByteBuffer.allocate(1040);
            byte[] bytes = new byte[1024]; random.nextBytes(bytes);
            src.position(7); src.put(bytes).limit(1031).position(7);
            dst.position(3).limit(1027);
            dst.put(2, (byte)93); dst.put(1026, (byte)47);
            MediaPixels.bgraToRgba(src.asReadOnlyBuffer(),dst,256,1);
            for (int p = 0; p < 256; p++) {
                int s = p*4, d = 3+p*4;
                equal(Byte.toUnsignedInt(bytes[s+2]), Byte.toUnsignedInt(dst.get(d)), "red");
                equal(Byte.toUnsignedInt(bytes[s+1]), Byte.toUnsignedInt(dst.get(d+1)), "green");
                equal(Byte.toUnsignedInt(bytes[s]), Byte.toUnsignedInt(dst.get(d+2)), "blue");
                equal(Byte.toUnsignedInt(bytes[s+3]), Byte.toUnsignedInt(dst.get(d+3)), "alpha");
            }
            equal(7,src.position(),"source position"); equal(1031,src.limit(),"source limit");
            equal(3,dst.position(),"destination position"); equal(1027,dst.limit(),"destination limit");
            equal(93,Byte.toUnsignedInt(dst.get(2)),"prefix not overwritten");
            if (src.order() != ByteOrder.BIG_ENDIAN || dst.order() != ByteOrder.BIG_ENDIAN)
                throw new AssertionError("caller byte order changed");
        }
        ByteBuffer shortSource=ByteBuffer.allocate(20).limit(3);
        ByteBuffer output=ByteBuffer.allocate(4); output.put(0,(byte)61);
        reject(() -> MediaPixels.bgraToRgba(shortSource,output,1,1),"use remaining, not capacity");
        equal(61,output.get(0),"rejected source cannot change destination");
        reject(() -> MediaPixels.bgraToRgba(ByteBuffer.allocate(4),ByteBuffer.allocate(3),1,1),"short destination");
        reject(() -> MediaPixels.bgraToRgba(ByteBuffer.allocate(4),output.asReadOnlyBuffer(),1,1),"read-only destination");
        ByteBuffer parent=ByteBuffer.wrap(new byte[]{99,1,2,3,4,88}); parent.position(1).limit(5);
        ByteBuffer sliced=ByteBuffer.allocate(4);
        MediaPixels.bgraToRgba(parent.slice(),sliced,1,1);
        equal(3,sliced.get(0),"slice red"); equal(2,sliced.get(1),"slice green");
        equal(1,sliced.get(2),"slice blue"); equal(4,sliced.get(3),"slice alpha");
        System.out.println("NOVA_MEDIA_PIXEL_CHECKS_PASS="+checks+"; native_gpu_browser_accepted=false");
    }
}
