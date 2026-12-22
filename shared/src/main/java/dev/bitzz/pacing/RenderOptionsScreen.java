package dev.bitzz.pacing;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;

final class RenderOptionsScreen extends Screen {
    private final Screen parent;
    private EditBox renderLimit;
    private String draft = RenderOptions.configuredValue();
    private Component error;

    RenderOptionsScreen(Screen parent) {
        super(Component.literal("mcRust Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int center = width / 2;
        int top = height / 2 - 54;
        renderLimit = addRenderableWidget(new EditBox(font, center - 100, top + 34, 200, 20,
                Component.literal("Render FPS limit")));
        renderLimit.setValue(draft);
        renderLimit.setResponder(value -> {
            draft = value;
            error = null;
        });
        addRenderableWidget(Button.builder(Component.literal("Save"), button -> save())
                .bounds(center - 100, top + 68, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), button -> onClose())
                .bounds(center + 4, top + 68, 96, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        int top = height / 2 - 54;
        graphics.centeredText(font, title, width / 2, top, -1);
        graphics.centeredText(font, "Render FPS limit (auto, off, or 1–1000)", width / 2, top + 20, -1);
        graphics.centeredText(font, "Requires Unlimited FPS and VSync off.", width / 2, top + 98, -1);
        if (error != null) graphics.centeredText(font, error, width / 2, top + 112, 0xffff5555);
    }

    private void save() {
        try {
            RenderOptions.setLimit(draft.trim());
            onClose();
        } catch (IllegalArgumentException e) {
            error = Component.literal("Enter auto, off, or a number from 1 to 1000.");
        } catch (IOException e) {
            error = Component.literal("Could not save the mcRust configuration.");
        }
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
