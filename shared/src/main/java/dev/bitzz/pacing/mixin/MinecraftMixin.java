package dev.bitzz.pacing.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.platform.VideoMode;
import dev.bitzz.pacing.FramePacer;
import dev.bitzz.pacing.LoopStats;
import dev.bitzz.pacing.RenderOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin implements LoopStats {
    @Unique private final FramePacer mcRust$pacer = new FramePacer();
    @Unique private long mcRust$lastProbe;
    @Unique private boolean mcRust$probed;
    @Unique private float mcRust$hz;

    @WrapWithCondition(method = "runTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/Minecraft;renderFrame(Z)V"))
    private boolean mcRust$renderIfDue(Minecraft client, boolean tick) {
        var window = client.getWindow();
        if (RenderOptions.limit() < 0 || !tick || client.level == null || client.isPaused() || client.gui.screen() != null
                || client.gui.overlay() != null || !window.isFocused() || window.isIconified()
                || client.options.enableVsync().get()
                || client.getFramerateLimitTracker().getFramerateLimit() < Options.UNLIMITED_FRAMERATE_CUTOFF) {
            mcRust$pacer.reset();
            mcRust$probed = false;
            return true;
        }
        long now = System.nanoTime();
        if (!mcRust$probed || now - mcRust$lastProbe >= 1_000_000_000L) {
            VideoMode mode = window.getActiveVideoMode();
            mcRust$hz = mode == null ? -1 : mode.getRefreshRate();
            mcRust$lastProbe = now;
            mcRust$probed = true;
        }
        return mcRust$pacer.shouldRender(now, FramePacer.target(mcRust$hz, RenderOptions.limit()));
    }

    @Override
    public int mcRust$loopFps() {
        return mcRust$pacer.loopFps();
    }
}
