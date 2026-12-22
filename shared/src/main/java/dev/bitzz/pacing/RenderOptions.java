package dev.bitzz.pacing;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.*;

public final class RenderOptions implements ClientModInitializer {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("mcrust/renderfps.txt");
    private static int limit;

    public static int limit() {
        return limit;
    }

    @Override
    public void onInitializeClient() {
        try {
            if (Files.exists(FILE)) limit = parse(Files.readString(FILE).trim());
        } catch (IOException | IllegalArgumentException e) {
            LoggerFactory.getLogger("mcrust").warn("Invalid render limit, using monitor refresh", e);
        }
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) ->
            dispatcher.register(literal("mcrust").then(literal("renderfps")
                .executes(c -> report(c.getSource()))
                .then(literal("auto").executes(c -> save(c.getSource(), "auto")))
                .then(literal("off").executes(c -> save(c.getSource(), "off")))
                .then(argument("fps", IntegerArgumentType.integer(1, 1000))
                    .executes(c -> save(c.getSource(), Integer.toString(IntegerArgumentType.getInteger(c, "fps"))))))));
    }

    private static int parse(String value) {
        if (value.equals("auto")) return 0;
        if (value.equals("off")) return -1;
        int fps = Integer.parseInt(value);
        if (fps < 1 || fps > 1000) throw new IllegalArgumentException(value);
        return fps;
    }

    private static int save(FabricClientCommandSource source, String value) {
        try {
            setLimit(value);
            return report(source);
        } catch (IOException e) {
            source.sendError(Component.literal("Could not save " + FILE));
            return 0;
        }
    }

    static void setLimit(String value) throws IOException {
        int parsed = parse(value);
        Files.createDirectories(FILE.getParent());
        Files.writeString(FILE, value);
        limit = parsed;
    }

    static String configuredValue() {
        return limit < 0 ? "off" : limit == 0 ? "auto" : Integer.toString(limit);
    }

    private static int report(FabricClientCommandSource source) {
        String mode = limit < 0 ? "off" : limit == 0 ? "monitor refresh" : limit + " FPS maximum";
        source.sendFeedback(Component.literal("mcRust render limit = " + mode
            + ". Requires Unlimited FPS and VSync off."));
        return 1;
    }
}
