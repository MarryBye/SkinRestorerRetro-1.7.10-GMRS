package com.marrybye.skinrestorerretro.client;

import java.lang.reflect.Method;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.common.MinecraftForge;

import com.marrybye.skinrestorerretro.SkinRestorerRetro;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Hides the cape of a player with an elytra, as 26.4 does (CapeLayer). Et Futurum Requiem draws the wings with the
 * cape texture, but leaves the cape itself in place.
 */
public final class ElytraCape {

    private static final String ELYTRA_MOD = "etfuturum";
    private static final String ELYTRA_CLASS = "ganymedes01.etfuturum.items.equipment.ItemArmorElytra";

    /** Finds the elytra in the armor slot or among the baubles. */
    private Method getElytra;

    private ElytraCape(Method getElytra) {
        this.getElytra = getElytra;
    }

    public static void register() {
        if (!Loader.isModLoaded(ELYTRA_MOD)) {
            return;
        }
        try {
            Method method = Class.forName(ELYTRA_CLASS)
                .getMethod("getElytra", EntityLivingBase.class);
            MinecraftForge.EVENT_BUS.register(new ElytraCape(method));
        } catch (ReflectiveOperationException | LinkageError e) {
            SkinRestorerRetro.LOG.warn("This version of Et Futurum Requiem has no known elytra", e);
        }
    }

    @SubscribeEvent
    public void onRenderSpecials(RenderPlayerEvent.Specials.Pre event) {
        if (event.renderCape && ModernPose.isActive() && wearsElytra(event.entityPlayer)) {
            event.renderCape = false;
        }
    }

    private boolean wearsElytra(EntityPlayer player) {
        if (this.getElytra == null) {
            return false;
        }
        try {
            return this.getElytra.invoke(null, player) != null;
        } catch (ReflectiveOperationException e) {
            this.getElytra = null;
            SkinRestorerRetro.LOG.warn("Cannot look for an elytra", e);
            return false;
        }
    }
}
