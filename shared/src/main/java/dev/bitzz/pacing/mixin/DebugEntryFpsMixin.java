package dev.bitzz.pacing.mixin;

import dev.bitzz.pacing.FrameCapacityView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugEntryFps;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(DebugEntryFps.class)
public abstract class DebugEntryFpsMixin {
    @ModifyArg(method = "display", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/debug/DebugScreenDisplayer;addPriorityLine(Ljava/lang/String;)V"))
    private String mcRust$showCapacity(String renderedFps) {
        int capacity = ((FrameCapacityView) Minecraft.getInstance()).mcRust$estimatedFrameCapacity();
        String estimate = capacity == 0 ? "capacity unavailable" : "~" + capacity + " FPS capacity";
        return renderedFps.replaceFirst(" fps", " rendered FPS") + " | " + estimate;
    }
}
