package net.spectre.client.module.impl.render.ore;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/** Donor single-worker/revision/cache lifecycle extracted for CPU tests. All public state methods are owner-thread only. */
public final class PredictionQueue<T> implements AutoCloseable {
    public interface Generator<T> extends AutoCloseable {
        List<T> predict(int chunkX,int chunkZ) throws Exception;
        default boolean shouldRecycle(){return false;}
        @Override void close() throws Exception;
    }
    @FunctionalInterface public interface Factory<T> { Generator<T> open(long seed) throws Exception; }
    private record Result<T>(long revision,long chunk,List<T> markers) { }
    private final Thread owner=Thread.currentThread();
    private final Factory<T> factory;
    private final ExecutorService worker=Executors.newSingleThreadExecutor(Thread.ofPlatform().name("Nova ore prediction").daemon(true).factory());
    private final AtomicLong revision=new AtomicLong();
    private final AtomicBoolean cleanupQueued=new AtomicBoolean();
    private final AtomicReference<Throwable> cleanupError=new AtomicReference<>();
    private final CompletableFuture<Void> shutdown=new CompletableFuture<>();
    private final LinkedHashMap<Long,List<T>> cache=new LinkedHashMap<>();
    private final int maxChunks,maxMarkers;
    private CompletableFuture<Result<T>> pending;
    private long pendingRevision;
    private int cachedMarkers;
    private Throwable failure;
    private boolean closed;
    // Only the worker accesses these fields. Never close a generation world from the render/client thread.
    private Generator<T> generator;
    private long generatorSeed;

    public PredictionQueue(Factory<T> factory){this(factory,512,250_000);}
    public PredictionQueue(Factory<T> factory,int maxChunks,int maxMarkers) {
        this.factory=java.util.Objects.requireNonNull(factory);
        if(maxChunks<1||maxMarkers<1)throw new IllegalArgumentException("Positive cache bounds required");
        this.maxChunks=maxChunks;this.maxMarkers=maxMarkers;
    }
    public boolean request(long seed,ChunkPlan.Chunk chunk) {
        checkOwner();
        if(closed||failure!=null||pending!=null||cache.containsKey(chunk.key()))return false;
        long token=revision.get();pendingRevision=token;
        pending=CompletableFuture.supplyAsync(()->generate(token,seed,chunk),worker);
        return true;
    }
    private Result<T> generate(long token,long seed,ChunkPlan.Chunk chunk) {
        try {
            if(token!=revision.get())return null;
            if(generator!=null&&(generatorSeed!=seed||generator.shouldRecycle()))releaseGenerator();
            if(generator==null){generator=factory.open(seed);generatorSeed=seed;}
            if(token!=revision.get())return null;
            var result=generator.predict(chunk.x(),chunk.z());
            if(result.size()>maxMarkers)throw new IllegalStateException("Prediction chunk exceeds marker budget");
            return new Result<>(token,chunk.key(),List.copyOf(result));
        }catch(Exception error){throw new java.util.concurrent.CompletionException(error);}
        finally{if(token!=revision.get())releaseGenerator();}
    }
    public void poll() {
        checkOwner();
        if(pending!=null&&pending.isDone()) {
            try {
                var result=pending.join();
                if(!closed&&result!=null&&result.revision()==revision.get()) {
                    var old=cache.put(result.chunk(),result.markers());
                    cachedMarkers+=result.markers().size()-(old==null?0:old.size());
                    while(cache.size()>maxChunks||cachedMarkers>maxMarkers) {
                        var first=cache.entrySet().iterator();cachedMarkers-=first.next().getValue().size();first.remove();
                    }
                }
            }catch(RuntimeException error){if(pendingRevision==revision.get()){failure=error;queueCleanup();}}
            finally{pending=null;}
        }
        var error=cleanupError.getAndSet(null);if(error!=null&&!closed)failure=error;
    }
    public void reset() {
        checkOwner();if(closed)return;
        revision.incrementAndGet();cache.clear();cachedMarkers=0;failure=null;cleanupError.set(null);queueCleanup();
    }
    private void queueCleanup() {
        if(cleanupQueued.compareAndSet(false,true))worker.execute(()->{try{releaseGenerator();}finally{cleanupQueued.set(false);}});
    }
    private void releaseGenerator() {
        var old=generator;generator=null;
        if(old!=null)try{old.close();}catch(Exception error){cleanupError.compareAndSet(null,error);}
    }
    public Map<Long,List<T>> snapshot(){checkOwner();return Map.copyOf(cache);}
    public Set<Long> cachedChunks(){checkOwner();return Set.copyOf(cache.keySet());}
    public int cachedMarkers(){checkOwner();return cachedMarkers;}
    public boolean busy(){checkOwner();return pending!=null;}
    public Throwable failure(){checkOwner();return failure;}
    public CompletionStage<Void> pendingCompletion(){checkOwner();return pending==null?CompletableFuture.completedFuture(null):pending.thenApply(result->(Void)null).minimalCompletionStage();}
    public CompletionStage<Void> whenClosed(){return shutdown.minimalCompletionStage();}
    @Override public void close() {
        checkOwner();if(closed)return;
        revision.incrementAndGet();cache.clear();cachedMarkers=0;closed=true;
        worker.execute(()->{try{releaseGenerator();}finally{shutdown.complete(null);}});worker.shutdown();
    }
    private void checkOwner(){if(Thread.currentThread()!=owner)throw new IllegalStateException("Prediction queue state belongs to the client thread");}
}
