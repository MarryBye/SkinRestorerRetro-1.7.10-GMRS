package com.marrybye.skinrestorerretro;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStoppedEvent;

@Mod(
    modid = SkinRestorerRetro.MODID,
    version = Tags.VERSION,
    name = SkinRestorerRetro.NAME,
    guiFactory = "com.marrybye.skinrestorerretro.client.SkinGuiFactory",
    acceptedMinecraftVersions = "[1.7.10]",
    acceptableRemoteVersions = "*",
    dependencies = "required-after:mbui@[2.1.0,);required-after:unimixins")
public class SkinRestorerRetro {

    public static final String MODID = "skinrestorerretro";
    public static final String NAME = "SkinRestorerRetro";
    public static final Logger LOG = LogManager.getLogger(MODID);

    @SidedProxy(
        clientSide = "com.marrybye.skinrestorerretro.ClientProxy",
        serverSide = "com.marrybye.skinrestorerretro.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        proxy.serverStopped();
    }

    /** Writes diagnostic messages only when debug logging is enabled in the config. */
    public static void debug(String message, Object... args) {
        if (Config.debugLogging) {
            LOG.info("[debug] " + message, args);
        }
    }
}
