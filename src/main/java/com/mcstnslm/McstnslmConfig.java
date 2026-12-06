package com.mcstnslm;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class McstnslmConfig {
    private static final Path CONFIG_PATH =
            FabricLoader.getInstance().getConfigDir().resolve("mcstnslm.properties");

    public boolean enabled = true;
    public int ticksBeforeSwap = 2;
    public int ticksBeforeMaceHit = 2;
    public int ticksBeforeSwapBack = 2;
    public boolean requireActiveShieldBlock = true;
    public double fallThresholdBlocks = 9.0;

    public static McstnslmConfig load() {
        McstnslmConfig config = new McstnslmConfig();
        if (Files.exists(CONFIG_PATH)) {
            Properties props = new Properties();
            try (InputStream in = Files.newInputStream(CONFIG_PATH)) {
                props.load(in);
                config.enabled = Boolean.parseBoolean(props.getProperty("enabled", "true"));
                config.ticksBeforeSwap = Math.max(1, Integer.parseInt(props.getProperty("ticksBeforeSwap", "2")));
                config.ticksBeforeMaceHit = Math.max(1, Integer.parseInt(props.getProperty("ticksBeforeMaceHit", "2")));
                config.ticksBeforeSwapBack = Math.max(1, Integer.parseInt(props.getProperty("ticksBeforeSwapBack", "2")));
                config.requireActiveShieldBlock = Boolean.parseBoolean(props.getProperty("requireActiveShieldBlock", "true"));
                config.fallThresholdBlocks = Double.parseDouble(props.getProperty("fallThresholdBlocks", "9.0"));
            } catch (IOException | NumberFormatException ignored) {
                config.save();
            }
        } else {
            config.save();
        }
        return config;
    }

    public void save() {
        Properties props = new Properties();
        props.setProperty("enabled", Boolean.toString(enabled));
        props.setProperty("ticksBeforeSwap", Integer.toString(ticksBeforeSwap));
        props.setProperty("ticksBeforeMaceHit", Integer.toString(ticksBeforeMaceHit));
        props.setProperty("ticksBeforeSwapBack", Integer.toString(ticksBeforeSwapBack));
        props.setProperty("requireActiveShieldBlock", Boolean.toString(requireActiveShieldBlock));
        props.setProperty("fallThresholdBlocks", Double.toString(fallThresholdBlocks));
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (OutputStream out = Files.newOutputStream(CONFIG_PATH)) {
                props.store(out, "mcstnslm configuration");
            }
        } catch (IOException ignored) {
        }
    }
}
