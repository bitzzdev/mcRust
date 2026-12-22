package dev.bitzz.pacing;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;

public final class RenderOptionsScreen extends Screen {
    private final Screen parent;
    private boolean culling = RenderOptions.culling();
    private String shadowDistance = Integer.toString(RenderOptions.shadowDistance());
    private String draft = RenderOptions.configuredValue();
    private Component error;

    public RenderOptionsScreen(Screen parent) {
        super(Component.literal("mcRust Settings"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int center = width / 2;
        int top = height / 2 - 92;
        EditBox renderLimit = addRenderableWidget(new EditBox(font, center - 100, top + 34, 200, 20,
                Component.literal("Render FPS limit")));
        renderLimit.setValue(draft);
        renderLimit.setResponder(value -> {
            draft = value;
            error = null;
        });
        EditBox shadow = addRenderableWidget(new EditBox(font, center - 100, top + 72, 200, 20,
                Component.literal("Entity shadow distance")));
        shadow.setValue(shadowDistance);
        shadow.setResponder(value -> {
            shadowDistance = value;
            error = null;
        });
        addRenderableWidget(Button.builder(cullingLabel(), button -> {
            culling = !culling;
            button.setMessage(cullingLabel());
        }).bounds(center - 100, top + 98, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Save"), button -> save())
                .bounds(center - 100, top + 124, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), button -> onClose())
                .bounds(center + 4, top + 124, 96, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        int top = height / 2 - 92;
        graphics.centeredText(font, title, width / 2, top, -1);
        graphics.centeredText(font, "Render FPS limit (auto, off, or 1–1000)", width / 2, top + 20, -1);
        graphics.centeredText(font, "Entity shadow distance (4–16 blocks)", width / 2, top + 58, -1);
        graphics.centeredText(font, "Requires Unlimited FPS and VSync off.", width / 2, top + 150, -1);
        if (error != null) graphics.centeredText(font, error, width / 2, top + 164, 0xffff5555);
    }

    private Component cullingLabel() {
        return Component.literal("Rust entity culling: " + (culling ? "On" : "Off"));
    }

    private void save() {
        try {
            RenderOptions.saveSettings(draft.trim(), shadowDistance.trim(), culling);
            onClose();
        } catch (IllegalArgumentException e) {
            error = Component.literal("Check FPS (auto/off/1–1000) and distance (4–16).");
        } catch (IOException e) {
            error = Component.literal("Could not save the mcRust configuration.");
        }
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
