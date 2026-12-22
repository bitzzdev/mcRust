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
import java.util.Properties;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.*;

public final class RenderOptions implements ClientModInitializer {
    private static final Path DIRECTORY = FabricLoader.getInstance().getConfigDir().resolve("mcrust");
    private static final Path FILE = DIRECTORY.resolve("client.properties");
    private static int limit;
    private static int shadowDistance = 16;
    private static boolean culling = true;

    public static boolean culling() {
        return culling;
    }

    public static int shadowDistance() {
        return shadowDistance;
    }

    public static int limit() {
        return limit;
    }

    @Override
    public void onInitializeClient() {
        try {
            if (Files.exists(FILE)) {
                Properties values = new Properties();
                try (var reader = Files.newBufferedReader(FILE)) {
                    values.load(reader);
                }
                int parsedLimit = parse(values.getProperty("renderFps", "auto"));
                int parsedDistance = parseShadowDistance(values.getProperty("shadowDistance", "16"));
                limit = parsedLimit;
                shadowDistance = parsedDistance;
                culling = Boolean.parseBoolean(values.getProperty("nativeCulling", "true"));
            } else {
                Path legacy = DIRECTORY.resolve("renderfps.txt");
                if (Files.exists(legacy)) limit = parse(Files.readString(legacy).trim());
            }
        } catch (IOException | IllegalArgumentException e) {
            LoggerFactory.getLogger("mcrust").warn("Could not load mcRust client settings", e);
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
        saveSettings(value, Integer.toString(shadowDistance), culling);
    }

    private static int parseShadowDistance(String value) {
        int blocks = Integer.parseInt(value);
        if (blocks < 4 || blocks > 16) throw new IllegalArgumentException("Shadow distance must be 4–16 blocks.");
        return blocks;
    }

    static void saveSettings(String value, String distance, boolean useCulling) throws IOException {
        int parsed = parse(value);
        int blocks = parseShadowDistance(distance);
        Properties values = new Properties();
        values.setProperty("renderFps", value);
        values.setProperty("shadowDistance", Integer.toString(blocks));
        values.setProperty("nativeCulling", Boolean.toString(useCulling));
        Files.createDirectories(DIRECTORY);
        Path temporary = Files.createTempFile(DIRECTORY, "client", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(temporary)) {
                values.store(writer, "mcRust client settings");
            }
            Files.move(temporary, FILE, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
        limit = parsed;
        shadowDistance = blocks;
        culling = useCulling;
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
