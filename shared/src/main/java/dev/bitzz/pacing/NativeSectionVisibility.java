package dev.bitzz.pacing;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.util.BitSet;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.LoggerFactory;

/** One downcall per nontrivial section on Minecraft's chunk-building threads. */
public final class NativeSectionVisibility {
    private static final int WORDS = 64;
    private static final ThreadLocal<MemorySegment> INPUT = ThreadLocal.withInitial(
            () -> Arena.ofAuto().allocate(ValueLayout.JAVA_LONG, WORDS));
    private static final AtomicBoolean LOGGED = new AtomicBoolean();
    private static volatile MethodHandle resolve;

    private NativeSectionVisibility() {}

    public static void bind(Linker linker, SymbolLookup lookup) {
        if (Boolean.getBoolean("mcrust.disableNativeSectionVisibility")) return;
        resolve = lookup.find("mcrust_section_visibility")
                .map(symbol -> linker.downcallHandle(symbol,
                        FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS)))
                .orElse(null);
    }

    public static long resolve(BitSet opaque) {
        MethodHandle handle = resolve;
        if (handle == null || opaque.length() > WORDS * Long.SIZE) return -1;

        long[] words = opaque.toLongArray();
        MemorySegment input = INPUT.get();
        MemorySegment.copy(words, 0, input, ValueLayout.JAVA_LONG, 0, words.length);
        input.asSlice((long) words.length * Long.BYTES).fill((byte) 0);
        try {
            long mask = (long) handle.invokeExact(input);
            if (mask >= 0 && LOGGED.compareAndSet(false, true)) {
                LoggerFactory.getLogger("mcRust").info("Resolved a chunk section visibility graph in Rust");
            }
            return mask;
        } catch (Throwable error) {
            resolve = null;
            LoggerFactory.getLogger("mcRust").warn("Native section visibility unavailable, falling back to Minecraft", error);
            return -1;
        }
    }
}
