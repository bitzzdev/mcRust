package dev.bitzz.pacing.mixin;

import dev.bitzz.pacing.LoopStats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugEntryFps;
import net.minecraft.client.gui.components.debug.DebugScreenDisplayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DebugEntryFps.class)
public abstract class DebugEntryFpsMixin {
    @Inject(method = "display", at = @At("TAIL"))
    private void mcRust$showLoopRate(DebugScreenDisplayer output, Level level, LevelChunk clientChunk,
                                    LevelChunk serverChunk, CallbackInfo ci) {
        int fps = ((LoopStats) Minecraft.getInstance()).mcRust$loopFps();
        if (fps > 0) output.addPriorityLine(fps + " loop FPS (mcRust)");
    }
}
