package net.spectre.client.module.impl.render.ore;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Synthetic generation adapters only: never starts Minecraft world generation, a server or networking. */
class PredictionQueueTest {
    private static final ChunkPlan.Chunk FIRST=new ChunkPlan.Chunk(0,0),SECOND=new ChunkPlan.Chunk(1,0);
    private static void collect(PredictionQueue<?> queue)throws Exception {
        queue.pendingCompletion().handle((value,error)->null).toCompletableFuture().get(5,TimeUnit.SECONDS);queue.poll();
    }
    private static void stop(PredictionQueue<?> queue)throws Exception {queue.close();queue.whenClosed().toCompletableFuture().get(5,TimeUnit.SECONDS);}
    private static class Fake implements PredictionQueue.Generator<String> {
        final Thread created=Thread.currentThread();int requests,closes;Thread closedBy;
        @Override public List<String> predict(int x,int z){assertSame(created,Thread.currentThread());requests++;return List.of(x+":"+z);}
        @Override public void close(){assertSame(created,Thread.currentThread());closes++;closedBy=Thread.currentThread();}
    }
    @Test void constructionDoesNotOpenAGenerationWorld()throws Exception {
        var opens=new AtomicInteger();var queue=new PredictionQueue<String>(seed->{opens.incrementAndGet();return new Fake();});
        assertEquals(0,opens.get());assertFalse(queue.busy());stop(queue);assertEquals(0,opens.get());
    }
    @Test void oneWorkerOwnsOpenPredictAndClose()throws Exception {
        var ref=new AtomicReference<Fake>();var queue=new PredictionQueue<String>(seed->{var fake=new Fake();ref.set(fake);return fake;});
        try{assertTrue(queue.request(42,FIRST));collect(queue);assertTrue(queue.request(42,SECOND));collect(queue);assertNotSame(Thread.currentThread(),ref.get().created);assertEquals(2,ref.get().requests);}
        finally{stop(queue);}
        assertEquals(1,ref.get().closes);assertSame(ref.get().created,ref.get().closedBy);
    }
    @Test void atMostOnePredictionIsPendingAndCachedChunksAreNotRepeated()throws Exception {
        var entered=new CountDownLatch(1);var release=new CountDownLatch(1);
        var queue=new PredictionQueue<String>(seed->new Fake(){@Override public List<String> predict(int x,int z){entered.countDown();try{assertTrue(release.await(5,TimeUnit.SECONDS));}catch(InterruptedException e){throw new AssertionError(e);}return super.predict(x,z);}});
        try{assertTrue(queue.request(1,FIRST));assertTrue(entered.await(5,TimeUnit.SECONDS));assertFalse(queue.request(1,SECOND));release.countDown();collect(queue);assertFalse(queue.request(1,FIRST));assertEquals(1,queue.snapshot().size());}
        finally{release.countDown();stop(queue);}
    }
    @Test void resetDiscardsAnInFlightRevisionAndReopensForTheNewSeed()throws Exception {
        var entered=new CountDownLatch(1);var release=new CountDownLatch(1);var seeds=new java.util.concurrent.CopyOnWriteArrayList<Long>();var closed=new AtomicInteger();
        var queue=new PredictionQueue<String>(seed->{seeds.add(seed);return new Fake(){@Override public List<String> predict(int x,int z){if(seed==1){entered.countDown();try{assertTrue(release.await(5,TimeUnit.SECONDS));}catch(InterruptedException e){throw new AssertionError(e);}}return super.predict(x,z);}@Override public void close(){super.close();closed.incrementAndGet();}};});
        try{queue.request(1,FIRST);assertTrue(entered.await(5,TimeUnit.SECONDS));queue.reset();release.countDown();collect(queue);assertTrue(queue.snapshot().isEmpty());assertNull(queue.failure());queue.request(2,FIRST);collect(queue);assertEquals(List.of(1L,2L),seeds);assertEquals(List.of("0:0"),queue.snapshot().get(FIRST.key()));}
        finally{release.countDown();stop(queue);}
        assertEquals(2,closed.get());
    }
    @Test void currentFailureStopsSchedulingUntilExplicitReset()throws Exception {
        var calls=new AtomicInteger();var queue=new PredictionQueue<String>(seed->{if(calls.getAndIncrement()==0)throw new java.io.IOException("Synthetic failure");return new Fake();});
        try{queue.request(7,FIRST);collect(queue);assertNotNull(queue.failure());assertFalse(queue.request(7,SECOND));assertTrue(queue.snapshot().isEmpty());queue.reset();assertTrue(queue.request(7,FIRST));collect(queue);assertNull(queue.failure());assertEquals(1,queue.snapshot().size());}
        finally{stop(queue);}
    }
    @Test void staleFailureDoesNotPoisonTheNewRevision()throws Exception {
        var entered=new CountDownLatch(1);var release=new CountDownLatch(1);
        var queue=new PredictionQueue<String>(seed->new Fake(){@Override public List<String> predict(int x,int z){entered.countDown();try{assertTrue(release.await(5,TimeUnit.SECONDS));}catch(InterruptedException e){throw new AssertionError(e);}throw new IllegalStateException("Stale synthetic failure");}});
        try{queue.request(1,FIRST);assertTrue(entered.await(5,TimeUnit.SECONDS));queue.reset();release.countDown();collect(queue);assertNull(queue.failure());assertTrue(queue.snapshot().isEmpty());}
        finally{release.countDown();stop(queue);}
    }
    @Test void cacheIsBoundedByChunkCountAndMarkerCount()throws Exception {
        var queue=new PredictionQueue<String>(seed->new Fake(),2,2);
        try{for(int x=0;x<4;x++){queue.request(1,new ChunkPlan.Chunk(x,0));collect(queue);}assertEquals(2,queue.cachedChunks().size());assertEquals(2,queue.cachedMarkers());assertFalse(queue.cachedChunks().contains(FIRST.key()));}
        finally{stop(queue);}
    }
    @Test void markerBudgetEvictsBeforeTheChunkBudgetIsReached()throws Exception {
        var queue=new PredictionQueue<String>(seed->new Fake(){@Override public List<String> predict(int x,int z){return List.of("a","b");}},5,3);
        try{queue.request(1,FIRST);collect(queue);queue.request(1,SECOND);collect(queue);assertEquals(1,queue.cachedChunks().size());assertEquals(2,queue.cachedMarkers());assertFalse(queue.cachedChunks().contains(FIRST.key()));}
        finally{stop(queue);}
    }
    @Test void oversizedSingleChunkFailsInsteadOfSilentlyTruncatingOrGrowingCache()throws Exception {
        var queue=new PredictionQueue<String>(seed->new Fake(){@Override public List<String> predict(int x,int z){return List.of("a","b","c");}},3,2);
        try{queue.request(1,FIRST);collect(queue);assertNotNull(queue.failure());assertTrue(queue.snapshot().isEmpty());}
        finally{stop(queue);}
    }
    @Test void publishedCacheAndMarkerListsCannotBeMutatedByCallersOrBackend()throws Exception {
        var data=new ArrayList<>(List.of("original"));var queue=new PredictionQueue<String>(seed->new Fake(){@Override public List<String> predict(int x,int z){return data;}});
        try{queue.request(1,FIRST);collect(queue);data.set(0,"changed");assertEquals("original",queue.snapshot().get(FIRST.key()).getFirst());assertThrows(UnsupportedOperationException.class,()->queue.snapshot().clear());assertThrows(UnsupportedOperationException.class,()->queue.snapshot().get(FIRST.key()).clear());}
        finally{stop(queue);}
    }
    @Test void recyclingClosesTheOldBackendOnItsWorker()throws Exception {
        var instances=new java.util.concurrent.CopyOnWriteArrayList<Fake>();var queue=new PredictionQueue<String>(seed->{var fake=new Fake(){@Override public boolean shouldRecycle(){return requests>=1;}};instances.add(fake);return fake;});
        try{queue.request(1,FIRST);collect(queue);queue.request(1,SECOND);collect(queue);assertEquals(2,instances.size());assertEquals(1,instances.getFirst().closes);}
        finally{stop(queue);}
        assertEquals(1,instances.getLast().closes);
    }
    @Test void closeDuringGenerationIsNonBlockingDropsResultAndEventuallyReleases()throws Exception {
        var entered=new CountDownLatch(1);var release=new CountDownLatch(1);var closed=new AtomicInteger();
        var queue=new PredictionQueue<String>(seed->new Fake(){@Override public List<String> predict(int x,int z){entered.countDown();try{assertTrue(release.await(5,TimeUnit.SECONDS));}catch(InterruptedException e){throw new AssertionError(e);}return List.of("stale");}@Override public void close(){super.close();closed.incrementAndGet();}});
        try{queue.request(1,FIRST);assertTrue(entered.await(5,TimeUnit.SECONDS));queue.close();assertFalse(queue.request(1,SECOND));assertTrue(queue.snapshot().isEmpty());release.countDown();queue.whenClosed().toCompletableFuture().get(5,TimeUnit.SECONDS);queue.poll();assertTrue(queue.snapshot().isEmpty());assertEquals(1,closed.get());queue.close();}
        finally{release.countDown();stop(queue);}
    }
    @Test void stateMethodsRejectForeignThreads()throws Exception {
        var queue=new PredictionQueue<String>(seed->new Fake());var result=new AtomicReference<Throwable>();
        try{Thread thread=new Thread(()->{try{queue.snapshot();}catch(Throwable error){result.set(error);}});thread.start();thread.join(5000);assertFalse(thread.isAlive());assertInstanceOf(IllegalStateException.class,result.get());}
        finally{stop(queue);}
    }
}
