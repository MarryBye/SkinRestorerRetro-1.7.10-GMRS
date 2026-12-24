package com.marrybye.skinrestorerretro;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

public final class Config {

    private static final String GENERAL = Configuration.CATEGORY_GENERAL;
    private static final String LAYERS = "layers";

    public static final int CACHE_MINUTES_DEFAULT = 60;
    public static final int CACHE_MINUTES_MIN = 5;
    public static final int CACHE_MINUTES_MAX = 10080;

    private static Configuration configuration;

    /** The client looks up skins the server did not send. */
    public static volatile boolean clientLookup = true;
    /** The server looks up skins and sends them to every client. */
    public static volatile boolean serverLookup = true;
    /** How long a looked up profile is used before it is checked again. */
    public static volatile int cacheMinutes = CACHE_MINUTES_DEFAULT;
    public static volatile boolean debugLogging = false;

    /** 64x64 model with the second layer and slim arms. When false, players use the vanilla 1.7.10 model. */
    public static boolean modernModel = true;
    public static boolean hat = true;
    public static boolean jacket = true;
    public static boolean rightSleeve = true;
    public static boolean leftSleeve = true;
    public static boolean rightPants = true;
    public static boolean leftPants = true;

    private Config() {}

    public static void synchronizeConfiguration(File configFile) {
        configuration = new Configuration(configFile);
        sync(false);
        if (configuration.hasChanged()) {
            configuration.save();
        }
    }

    public static void save() {
        if (configuration != null) {
            sync(true);
            configuration.save();
        }
    }

    /** Reads every option from the file, or writes the current values to it. */
    private static void sync(boolean write) {
        clientLookup = bool(write, GENERAL, "clientLookup", clientLookup, "Look up skins the server did not send.");
        serverLookup = bool(
            write,
            GENERAL,
            "serverLookup",
            serverLookup,
            "On a server or a LAN host: look up skins and send them to every client, with or without this mod.");
        cacheMinutes = integer(
            write,
            GENERAL,
            "cacheMinutes",
            cacheMinutes,
            CACHE_MINUTES_DEFAULT,
            CACHE_MINUTES_MIN,
            CACHE_MINUTES_MAX,
            "Minutes before a known skin is checked for changes again.");
        debugLogging = bool(write, GENERAL, "debugLogging", debugLogging, "Write diagnostic messages to the log.");
        modernModel = bool(
            write,
            LAYERS,
            "modernModel",
            modernModel,
            "64x64 skins with the second layer and slim arms. Off = vanilla 1.7.10 model.");
        hat = bool(write, LAYERS, "hat", hat, "Show the head layer.");
        jacket = bool(write, LAYERS, "jacket", jacket, "Show the body layer.");
        rightSleeve = bool(write, LAYERS, "rightSleeve", rightSleeve, "Show the right arm layer.");
        leftSleeve = bool(write, LAYERS, "leftSleeve", leftSleeve, "Show the left arm layer.");
        rightPants = bool(write, LAYERS, "rightPants", rightPants, "Show the right leg layer.");
        leftPants = bool(write, LAYERS, "leftPants", leftPants, "Show the left leg layer.");
    }

    /** Every boolean option is on by default except debug logging. */
    private static boolean bool(boolean write, String category, String key, boolean value, String description) {
        boolean defaultValue = !"debugLogging".equals(key);
        if (write) {
            configuration.get(category, key, defaultValue, description)
                .set(value);
            return value;
        }
        return configuration.getBoolean(key, category, defaultValue, description);
    }

    private static int integer(boolean write, String category, String key, int value, int defaultValue, int min,
        int max, String description) {
        if (write) {
            configuration.get(category, key, defaultValue, description)
                .set(value);
            return value;
        }
        return configuration.getInt(key, category, defaultValue, min, max, description);
    }
}
