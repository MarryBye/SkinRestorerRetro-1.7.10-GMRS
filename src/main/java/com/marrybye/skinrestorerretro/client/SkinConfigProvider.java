package com.marrybye.skinrestorerretro.client;

import java.util.function.Consumer;
import java.util.function.Supplier;

import com.marrybye.mbui.api.MbConfigCategory;
import com.marrybye.mbui.api.MbConfigScreenBuilder;
import com.marrybye.mbui.api.MbConfigScreenProvider;
import com.marrybye.mbui.ui.UiIcons;
import com.marrybye.skinrestorerretro.Config;
import com.marrybye.skinrestorerretro.SkinRestorerRetro;

public class SkinConfigProvider implements MbConfigScreenProvider {

    private static final String PREFIX = "config.skinrestorerretro.";

    @Override
    public String getModId() {
        return SkinRestorerRetro.MODID;
    }

    @Override
    public String getTitleKey() {
        return PREFIX + "title";
    }

    @Override
    public void build(MbConfigScreenBuilder builder) {
        MbConfigCategory layers = builder.category("layers", PREFIX + "category.layers", UiIcons.LAYERS);
        bool(builder, layers, "modernModel", () -> Config.modernModel, value -> Config.modernModel = value, true);
        bool(builder, layers, "hat", () -> Config.hat, value -> Config.hat = value, true);
        bool(builder, layers, "jacket", () -> Config.jacket, value -> Config.jacket = value, true);
        bool(builder, layers, "rightSleeve", () -> Config.rightSleeve, value -> Config.rightSleeve = value, true);
        bool(builder, layers, "leftSleeve", () -> Config.leftSleeve, value -> Config.leftSleeve = value, true);
        bool(builder, layers, "rightPants", () -> Config.rightPants, value -> Config.rightPants = value, true);
        bool(builder, layers, "leftPants", () -> Config.leftPants, value -> Config.leftPants = value, true);

        MbConfigCategory general = builder.category("general", PREFIX + "category.general", UiIcons.SEARCH);
        bool(builder, general, "clientLookup", () -> Config.clientLookup, value -> Config.clientLookup = value, true);
        bool(builder, general, "serverLookup", () -> Config.serverLookup, value -> Config.serverLookup = value, true);
        builder.integer(
            general,
            PREFIX + "cacheMinutes",
            PREFIX + "cacheMinutes.tooltip",
            () -> Config.cacheMinutes,
            value -> Config.cacheMinutes = value,
            Config.CACHE_MINUTES_DEFAULT,
            Config.CACHE_MINUTES_MIN,
            Config.CACHE_MINUTES_MAX);
        bool(builder, general, "debugLogging", () -> Config.debugLogging, value -> Config.debugLogging = value, false);

        builder.onSave(Config::save);
    }

    private static void bool(MbConfigScreenBuilder builder, MbConfigCategory category, String key,
        Supplier<Boolean> getter, Consumer<Boolean> setter, boolean defaultValue) {
        builder.bool(category, PREFIX + key, PREFIX + key + ".tooltip", getter, setter, defaultValue);
    }
}
