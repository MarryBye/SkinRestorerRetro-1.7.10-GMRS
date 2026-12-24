package com.marrybye.skinrestorerretro;

import java.net.Proxy;

import net.minecraft.client.Minecraft;

import com.marrybye.mbui.api.MbUiRegistry;
import com.marrybye.skinrestorerretro.client.SkinConfigProvider;

import cpw.mods.fml.common.event.FMLPreInitializationEvent;

public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        MbUiRegistry.register(new SkinConfigProvider());
    }

    @Override
    public Proxy networkProxy() {
        return Minecraft.getMinecraft()
            .getProxy();
    }
}
