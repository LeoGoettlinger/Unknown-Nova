package net.spectre.client.security;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow;

/** A bounded, fully consumed HTTP body so HttpRequest.timeout covers the body, not only headers. */
public final class LimitedBody implements HttpResponse.BodySubscriber<byte[]> {
    private final int maximum;
    private final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
    private final CompletableFuture<byte[]> result = new CompletableFuture<>();
    private Flow.Subscription subscription;
    public LimitedBody(int maximum) {
        if (maximum < 0 || maximum > LocalFiles.MAX_BYTES) throw new IllegalArgumentException("Invalid response limit");
        this.maximum = maximum;
    }
    public CompletionStage<byte[]> getBody() { return result; }
    public void onSubscribe(Flow.Subscription value) {
        if (subscription != null) { value.cancel(); return; }
        subscription = value;
        value.request(1);
    }
    public void onNext(List<ByteBuffer> buffers) {
        if (result.isDone()) return;
        for (ByteBuffer buffer : buffers) {
            if (buffer.remaining() > maximum - bytes.size()) {
                subscription.cancel();
                result.completeExceptionally(new IOException("Authentication reply is too large"));
                return;
            }
            byte[] chunk = new byte[buffer.remaining()];
            buffer.get(chunk);
            bytes.writeBytes(chunk);
        }
        subscription.request(1);
    }
    public void onError(Throwable failure) { result.completeExceptionally(failure); }
    public void onComplete() { result.complete(bytes.toByteArray()); }
}
