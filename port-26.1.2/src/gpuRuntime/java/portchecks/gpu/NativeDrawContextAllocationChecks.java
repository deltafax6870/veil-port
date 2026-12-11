package portchecks.gpu;

import foundry.veil.port.NativeDrawContext;
import java.lang.management.ManagementFactory;

/** Allocation sample on a genuine render-pass context; no synthetic game classes. */
final class NativeDrawContextAllocationChecks {
    private static volatile long invocations;
    private static final Runnable ACTION = () -> invocations++;

    static void run(NativeDrawContext context) {
        var bean = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        if (!bean.isThreadAllocatedMemorySupported()) throw new AssertionError("Thread allocation accounting is required");
        bean.setThreadAllocatedMemoryEnabled(true);
        for (int i = 0; i < 5000; i++) context.withUniforms(ACTION);
        long thread = Thread.currentThread().threadId();
        long before = bean.getThreadAllocatedBytes(thread);
        for (int i = 0; i < 10000; i++) context.withUniforms(ACTION);
        long allocated = bean.getThreadAllocatedBytes(thread) - before;
        if (invocations != 15000) throw new AssertionError("Every bound action must run exactly once");
        try {
            context.uniforms().put("fixture", null);
            throw new AssertionError("Uniform bindings must remain read-only");
        } catch (UnsupportedOperationException expected) { }
        try {
            context.samplers().put("fixture", null);
            throw new AssertionError("Sampler bindings must remain read-only");
        } catch (UnsupportedOperationException expected) { }
        System.out.println("Veil draw context allocation sample: " + allocated + " bytes / 10000 scopes; " + allocated / 10000 + " bytes per scope");
    }
}
