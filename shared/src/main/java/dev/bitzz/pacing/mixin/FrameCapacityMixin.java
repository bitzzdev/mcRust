package dev.bitzz.pacing.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.systems.TimerQuery;
import dev.bitzz.pacing.FrameCapacity;
import dev.bitzz.pacing.FrameCapacityView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntryList;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class FrameCapacityMixin implements FrameCapacityView {
    @Unique private final FrameCapacity mcRust$capacity = new FrameCapacity();
    @Unique private boolean mcRust$measuring;
    @Unique private boolean mcRust$gpuQueryPending;
    @Unique private long mcRust$cpuStart;

    @WrapOperation(method = "renderFrame", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/debug/DebugScreenEntryList;isCurrentlyEnabled(Lnet/minecraft/resources/ResourceKey;)Z"))
    private boolean mcRust$requestGpuTiming(DebugScreenEntryList entries, ResourceKey<?> entry,
                                            Operation<Boolean> original) {
        Minecraft client = (Minecraft) (Object) this;
        mcRust$measuring = client.level != null && client.gui.screen() == null
                && client.gui.overlay() == null && client.getWindow().isFocused()
                && entries.isCurrentlyEnabled(DebugScreenEntries.FPS);
        if (!mcRust$measuring) {
            mcRust$capacity.reset();
            mcRust$gpuQueryPending = false;
        }
        return original.call(entries, entry) || mcRust$measuring;
    }

    @WrapOperation(method = "renderFrame", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/TimerQuery;getStatus()Lcom/mojang/blaze3d/systems/TimerQuery$Status;"))
    private TimerQuery.Status mcRust$readGpuTiming(TimerQuery query, Operation<TimerQuery.Status> original) {
        TimerQuery.Status status = original.call(query);
        if (status == TimerQuery.Status.NOT_RECORDING && mcRust$measuring && mcRust$gpuQueryPending) {
            mcRust$capacity.sampleGpu(query.get(), System.nanoTime());
            mcRust$gpuQueryPending = false;
        }
        return status;
    }

    @Inject(method = "renderFrame", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/systems/TimerQuery;beginProfile()V"))
    private void mcRust$markGpuQuery(boolean tick, CallbackInfo ci) {
        mcRust$gpuQueryPending = mcRust$measuring;
    }

    @Inject(method = "renderFrame", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Minecraft;pauseIfInactive()V"))
    private void mcRust$startCpuTiming(boolean tick, CallbackInfo ci) {
        if (mcRust$measuring) mcRust$cpuStart = System.nanoTime();
    }

    @Inject(method = "renderFrame", at = @At(value = "INVOKE",
            target = "Lcom/mojang/renderpearl/api/device/GpuSurface;present()V"))
    private void mcRust$finishCpuTiming(boolean tick, CallbackInfo ci) {
        if (mcRust$measuring) {
            long now = System.nanoTime();
            mcRust$capacity.sampleCpu(now - mcRust$cpuStart, now);
        }
    }

    @Override
    public int mcRust$estimatedFrameCapacity() {
        return mcRust$measuring ? mcRust$capacity.estimate(System.nanoTime()) : 0;
    }
}
