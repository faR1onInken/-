package com.efemacro;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class SwapConfig {
    public static final int MIN_MS = 20;
    public static final int MAX_MS = 200;
    public static int delayMs = 50;

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("efemacro.properties");
    }

    public static int clamp(int v) {
        return Math.max(MIN_MS, Math.min(MAX_MS, v));
    }

    public static void load() {
        Path p = file();
        if (!Files.exists(p)) { save(); return; }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(p)) {
            props.load(in);
            delayMs = clamp(Integer.parseInt(props.getProperty("delay_ms", "50").trim()));
        } catch (IOException | NumberFormatException ignored) { }
    }

    public static void save() {
        Properties props = new Properties();
        props.setProperty("delay_ms", String.valueOf(delayMs));
        try (OutputStream out = Files.newOutputStream(file())) {
            props.store(out, "Delay between steps in ms (20-200)");
        } catch (IOException ignored) { }
    }
}
