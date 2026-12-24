package com.marrybye.skinrestorerretro.mixins;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.management.ServerConfigurationManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.marrybye.skinrestorerretro.common.ServerSkins;
import com.mojang.authlib.GameProfile;

@Mixin(ServerConfigurationManager.class)
public class MixinServerConfigurationManager {

    @Inject(method = "createPlayerForUser", at = @At("RETURN"))
    private void skinrestorerretro$findSkin(GameProfile profile, CallbackInfoReturnable<EntityPlayerMP> cir) {
        ServerSkins.onPlayerCreated(cir.getReturnValue());
    }
}
