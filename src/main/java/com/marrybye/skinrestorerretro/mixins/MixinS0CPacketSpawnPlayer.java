package com.marrybye.skinrestorerretro.mixins;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.play.server.S0CPacketSpawnPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.authlib.GameProfile;

/**
 * The packet is written on a network thread and holds the live profile of the player. A skin that arrives at that
 * moment
 * would change the profile while it is being written, so the packet keeps a copy.
 */
@Mixin(S0CPacketSpawnPlayer.class)
public class MixinS0CPacketSpawnPlayer {

    @Shadow
    private GameProfile field_148955_b;

    @Inject(method = "<init>(Lnet/minecraft/entity/player/EntityPlayer;)V", at = @At("RETURN"))
    private void skinrestorerretro$copyProfile(EntityPlayer player, CallbackInfo ci) {
        GameProfile copy = new GameProfile(this.field_148955_b.getId(), this.field_148955_b.getName());
        copy.getProperties()
            .putAll(this.field_148955_b.getProperties());
        this.field_148955_b = copy;
    }
}
