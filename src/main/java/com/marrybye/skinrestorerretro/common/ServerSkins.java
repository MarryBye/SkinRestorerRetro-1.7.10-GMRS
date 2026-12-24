package com.marrybye.skinrestorerretro.common;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import net.minecraft.entity.EntityTrackerEntry;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S13PacketDestroyEntities;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.ForgeEventFactory;

import com.marrybye.skinrestorerretro.Config;
import com.marrybye.skinrestorerretro.SkinRestorerRetro;
import com.marrybye.skinrestorerretro.mixins.AccessorEntityTracker;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Gives players the signed skin that an online-mode server would have received from Mojang. The game itself then sends
 * it to everyone, so clients do not need this mod.
 */
public final class ServerSkins {

    private static final Queue<Runnable> SERVER_TASKS = new ConcurrentLinkedQueue<>();

    /** Called when a login is accepted, seconds before the player appears in the world. */
    public static void onPlayerCreated(EntityPlayerMP player) {
        GameProfile profile = player.getGameProfile();
        if (Config.serverLookup && !profile.getProperties()
            .containsKey(SkinProfile.TEXTURES)) {
            SkinLookup.request(
                profile.getName(),
                profile.getId(),
                textures -> SERVER_TASKS.add(() -> apply(player, textures)));
        }
    }

    public static void clear() {
        SERVER_TASKS.clear();
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            for (Runnable task; (task = SERVER_TASKS.poll()) != null;) {
                task.run();
            }
        }
    }

    private static void apply(EntityPlayerMP player, Property textures) {
        player.getGameProfile()
            .getProperties()
            .replaceValues(SkinProfile.TEXTURES, Collections.singleton(textures));
        SkinRestorerRetro.debug("Gave {} their skin", player.getCommandSenderName());
        // The entity is a new one if the player has died in the meantime.
        respawnForWatchers(player.playerNetServerHandler == null ? player : player.playerNetServerHandler.playerEntity);
    }

    /** Players who already see this player know the old profile. Only a new spawn packet can replace it. */
    private static void respawnForWatchers(EntityPlayerMP player) {
        if (!(player.worldObj instanceof WorldServer)) {
            return;
        }
        AccessorEntityTracker tracker = (AccessorEntityTracker) ((WorldServer) player.worldObj).getEntityTracker();
        EntityTrackerEntry entry = (EntityTrackerEntry) tracker.getTrackedEntityIDs()
            .lookup(player.getEntityId());
        if (entry == null || entry.myEntity != player) {
            return;
        }
        for (EntityPlayerMP watcher : new ArrayList<>(entry.trackingPlayers)) {
            watcher.playerNetServerHandler.sendPacket(new S13PacketDestroyEntities(player.getEntityId()));
            entry.trackingPlayers.remove(watcher);
            ForgeEventFactory.onStopEntityTracking(player, watcher);
            entry.tryStartWachingThis(watcher);
        }
    }
}
