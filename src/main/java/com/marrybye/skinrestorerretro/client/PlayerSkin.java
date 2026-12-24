package com.marrybye.skinrestorerretro.client;

import net.minecraft.util.ResourceLocation;

/** A loaded skin. */
public final class PlayerSkin {

    /** 64x64 texture for the player model. */
    public final ResourceLocation modern;
    /** Bits of {@link SkinImage} for the second layer parts that have something to show. */
    public final int layers;
    public final boolean slim;
    public final boolean translucent;

    PlayerSkin(ResourceLocation modern, SkinImage image, boolean slim) {
        this.modern = modern;
        this.layers = image.layers;
        this.slim = slim;
        this.translucent = image.translucent;
    }
}
