package dev.bitzz.pacing.mixin;

import dev.bitzz.pacing.RenderOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
abstract class EntityShadowMixin {
    @Inject(method = "extractShadow", at = @At("HEAD"), cancellable = true)
    private void mcRust$limitShadowDistance(EntityRenderState state, Minecraft client, Level level, CallbackInfo ci) {
        int distance = RenderOptions.shadowDistance();
        if (distance < 16 && state.distanceToCameraSq >= distance * distance) {
            state.shadowPieces.clear();
            state.shadowRadius = 0;
            ci.cancel();
        }
    }
}
