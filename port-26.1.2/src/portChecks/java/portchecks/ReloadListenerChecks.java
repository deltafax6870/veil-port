package portchecks;

import foundry.veil.api.util.CompositeReloadListener;
import foundry.veil.port.ReloadListeners;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public final class ReloadListenerChecks {
    private static int checks;
    private static synchronized void check(boolean condition,String message) {checks++;if(!condition)throw new AssertionError(message);}
    private static void await(CompletableFuture<?> future) throws Exception {future.get(5,TimeUnit.SECONDS);}
    private static void fails(CompletableFuture<?> future,String expected) throws Exception {
        Throwable failure=future.handle((value,error)->error).get(5,TimeUnit.SECONDS);
        check(failure!=null,"Failed listener must complete exceptionally rather than hang");
        while(failure.getCause()!=null)failure=failure.getCause();
        check(expected.equals(failure.getMessage()),"The original reload failure must propagate");
    }
    public static void main(String[] args) throws Exception {
        ExecutorService workers=Executors.newFixedThreadPool(4);
        Executor direct=Runnable::run;
        try {
            var key=new PreparableReloadListener.StateKey<String>();
            AtomicInteger sharedCalls=new AtomicInteger(),applied=new AtomicInteger();
            PreparableReloadListener stateful=new PreparableReloadListener() {
                @Override public void prepareSharedState(SharedState shared) {shared.set(key,"shared");sharedCalls.incrementAndGet();}
                @Override public CompletableFuture<Void> reload(SharedState shared,Executor prepare,PreparationBarrier barrier,Executor apply) {
                    check("shared".equals(shared.get(key)),"Composite must prepare child shared state before reloading");
                    check(shared.resourceManager()==ResourceManager.Empty.INSTANCE,"Children must receive the original resource manager");
                    return CompletableFuture.supplyAsync(()->1,prepare).thenCompose(barrier::wait).thenAcceptAsync(value->applied.incrementAndGet(),apply);
                }
            };
            await(ReloadListeners.reload(CompositeReloadListener.of(stateful,stateful),ResourceManager.Empty.INSTANCE,workers,workers));
            check(sharedCalls.get()==2 && applied.get()==2,"Repeated listener instances must each pass the barrier and apply");
            check(CompositeReloadListener.of(stateful)==stateful,"Single-listener composition must preserve the original listener");
            AtomicInteger emptyBarrier=new AtomicInteger();
            PreparableReloadListener.PreparationBarrier emptyGate=new PreparableReloadListener.PreparationBarrier() {
                @Override public <T> CompletableFuture<T> wait(T value) {emptyBarrier.incrementAndGet();return CompletableFuture.completedFuture(value);}
            };
            await(CompositeReloadListener.of().reload(new PreparableReloadListener.SharedState(ResourceManager.Empty.INSTANCE),direct,emptyGate,direct));
            check(emptyBarrier.get()==1,"An empty composition must still reach Minecraft's outer barrier");
            for(int iteration=0;iteration<40;iteration++) {
                CompletableFuture<Integer> first=new CompletableFuture<>(),second=new CompletableFuture<>();
                CompletableFuture<Void> release=new CompletableFuture<>(),entered=new CompletableFuture<>();
                AtomicInteger count=new AtomicInteger(),outerCalls=new AtomicInteger();
                PreparableReloadListener a=(shared,prepare,barrier,apply)->first.thenComposeAsync(barrier::wait,prepare).thenAcceptAsync(value->count.incrementAndGet(),apply);
                PreparableReloadListener b=(shared,prepare,barrier,apply)->second.thenComposeAsync(barrier::wait,prepare).thenAcceptAsync(value->count.incrementAndGet(),apply);
                PreparableReloadListener.PreparationBarrier gate=new PreparableReloadListener.PreparationBarrier() {
                    @Override public <T> CompletableFuture<T> wait(T value) {outerCalls.incrementAndGet();entered.complete(null);return release.thenApply(ignored->value);}
                };
                var result=CompositeReloadListener.of(a,b).reload(new PreparableReloadListener.SharedState(ResourceManager.Empty.INSTANCE),workers,gate,workers);
                first.complete(1);
                check(count.get()==0 && outerCalls.get()==0,"One prepared child must not release the composite barrier");
                second.complete(2);await(entered);
                check(count.get()==0 && !result.isDone(),"All child applications must wait for the outer barrier");
                release.complete(null);await(result);
                check(count.get()==2 && outerCalls.get()==1,"Concurrent preparations must enter the parent barrier once and apply both children");
            }
            PreparableReloadListener waiting=(shared,prepare,barrier,apply)->barrier.wait("first").thenAccept(value->{});
            PreparableReloadListener rejected=(shared,prepare,barrier,apply)->CompletableFuture.failedFuture(new IllegalStateException("prepare failed"));
            fails(ReloadListeners.reload(CompositeReloadListener.of(waiting,rejected),ResourceManager.Empty.INSTANCE,workers,workers),"prepare failed");
            CompletableFuture<String> unfinishedPreparation=new CompletableFuture<>();
            PreparableReloadListener neverPrepared=(shared,prepare,barrier,apply)->unfinishedPreparation.thenCompose(barrier::wait).thenAccept(value->{});
            fails(ReloadListeners.reload(CompositeReloadListener.of(neverPrepared,rejected),ResourceManager.Empty.INSTANCE,workers,workers),"prepare failed");
            unfinishedPreparation.complete("cleanup");
            PreparableReloadListener thrown=(shared,prepare,barrier,apply)->{throw new IllegalArgumentException("synchronous failure");};
            fails(ReloadListeners.reload(CompositeReloadListener.of(waiting,thrown),ResourceManager.Empty.INSTANCE,workers,workers),"synchronous failure");
            PreparableReloadListener.PreparationBarrier failedGate=new PreparableReloadListener.PreparationBarrier() {
                @Override public <T> CompletableFuture<T> wait(T value) {return CompletableFuture.failedFuture(new IllegalStateException("outer failed"));}
            };
            fails(CompositeReloadListener.of(waiting,waiting).reload(new PreparableReloadListener.SharedState(ResourceManager.Empty.INSTANCE),workers,failedGate,workers),"outer failed");
            PreparableReloadListener doubleWait=(shared,prepare,barrier,apply)->CompletableFuture.allOf(barrier.wait("first"),barrier.wait("second"));
            await(ReloadListeners.reload(CompositeReloadListener.of(doubleWait,waiting),ResourceManager.Empty.INSTANCE,workers,workers));
            check(true,"Repeated child barrier calls must not decrement the composite count twice");
            System.out.println(checks+" native reload lifecycle and concurrency checks passed");
        } finally {workers.shutdownNow();}
    }
}
