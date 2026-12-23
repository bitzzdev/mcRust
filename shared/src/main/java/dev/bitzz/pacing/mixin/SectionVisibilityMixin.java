package dev.bitzz.pacing.mixin;

import dev.bitzz.pacing.NativeSectionVisibility;
import java.util.BitSet;
import net.minecraft.client.renderer.chunk.VisGraph;
import net.minecraft.client.renderer.chunk.VisibilitySet;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(VisGraph.class)
abstract class SectionVisibilityMixin {
    @Unique private static final Direction[] mcRust$faces = {
            Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST
    };
    @Shadow @Final private BitSet bitSet;
    @Shadow private int empty;

    @Inject(method = "resolve", at = @At("HEAD"), cancellable = true)
    private void mcRust$resolveNative(CallbackInfoReturnable<VisibilitySet> info) {
        if (empty == 0 || 4096 - empty < 256) return;
        long mask = NativeSectionVisibility.resolve(bitSet);
        if (mask < 0) return;

        VisibilitySet result = new VisibilitySet();
        if (mask == (1L << 36) - 1) {
            result.setAll(true);
        } else {
            for (int row = 0; row < 6; row++) {
                for (int col = 0; col <= row; col++) {
                    if ((mask & (1L << (row * 6 + col))) != 0) {
                        result.set(mcRust$faces[col], mcRust$faces[row], true);
                    }
                }
            }
        }
        info.setReturnValue(result);
    }
}
