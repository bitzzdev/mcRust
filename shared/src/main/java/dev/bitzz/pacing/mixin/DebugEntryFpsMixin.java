package dev.bitzz.pacing.mixin;

import dev.bitzz.pacing.LoopStats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugEntryFps;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(DebugEntryFps.class)
public abstract class DebugEntryFpsMixin {
    @ModifyArg(method = "display", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/debug/DebugScreenDisplayer;addPriorityLine(Ljava/lang/String;)V"))
    private String mcRust$showLoopRate(String renderedFps) {
        int loopFps = ((LoopStats) Minecraft.getInstance()).mcRust$loopFps();
        if (loopFps == 0) return renderedFps;
        return loopFps + " loop FPS | " + renderedFps.replaceFirst(" fps", " rendered FPS");
    }
}
