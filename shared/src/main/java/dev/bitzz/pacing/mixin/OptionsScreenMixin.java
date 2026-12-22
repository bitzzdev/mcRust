package dev.bitzz.pacing.mixin;

import dev.bitzz.pacing.RenderOptionsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(OptionsScreen.class)
abstract class OptionsScreenMixin {
    @ModifyArg(method = "init", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/layouts/HeaderAndFooterLayout;addToContents(Lnet/minecraft/client/gui/layouts/LayoutElement;)Lnet/minecraft/client/gui/layouts/LayoutElement;"))
    private LayoutElement mcRust$addSettings(LayoutElement optionsGrid) {
        OptionsScreen parent = (OptionsScreen) (Object) this;
        LinearLayout contents = LinearLayout.vertical().spacing(4);
        contents.addChild(optionsGrid);
        contents.addChild(Button.builder(Component.literal("mcRust Settings..."),
                button -> Minecraft.getInstance().gui.setScreen(new RenderOptionsScreen(parent))).width(150).build(),
                settings -> settings.alignHorizontallyCenter());
        return contents;
    }
}
