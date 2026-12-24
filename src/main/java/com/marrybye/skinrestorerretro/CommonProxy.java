package com.marrybye.skinrestorerretro;

import java.io.File;
import java.net.Proxy;

import net.minecraft.server.MinecraftServer;

import com.marrybye.skinrestorerretro.common.ServerSkins;
import com.marrybye.skinrestorerretro.common.SkinLookup;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

public class CommonProxy {

    public void preInit(FMLPreInitializationEvent event) {
        Config.synchronizeConfiguration(event.getSuggestedConfigurationFile());
        File gameDir = event.getModConfigurationDirectory()
            .getParentFile();
        SkinLookup.init(new File(gameDir, "cache/skinrestorerretro/profiles.json"));
        FMLCommonHandler.instance()
            .bus()
            .register(new ServerSkins());
    }

    public void serverStopped() {
        ServerSkins.clear();
    }

    /** The proxy the game was started with. */
    public Proxy networkProxy() {
        MinecraftServer server = MinecraftServer.getServer();
        return server == null ? Proxy.NO_PROXY : server.getServerProxy();
    }
}
