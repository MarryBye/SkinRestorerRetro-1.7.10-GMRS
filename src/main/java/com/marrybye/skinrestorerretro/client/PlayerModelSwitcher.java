package com.marrybye.skinrestorerretro.client;

import net.minecraft.client.model.ModelBiped;

/** Puts the parts for a skin into the model of a player renderer, and puts the original parts back afterwards. */
public final class PlayerModelSwitcher {

    private static final int VANILLA_TEXTURE_HEIGHT = 32;

    public final ModelBiped model;
    private final PlayerParts original;
    private final PlayerParts wide = PlayerParts.modern(false);
    private final PlayerParts slim = PlayerParts.modern(true);
    private PlayerSkin skin;

    public PlayerModelSwitcher(ModelBiped model) {
        this.model = model;
        this.original = PlayerParts.of(model);
    }

    /** False when another mod has put its own player model there. */
    public static boolean supports(ModelBiped model) {
        return model != null && model.getClass() == ModelBiped.class
            && model.bipedLeftArm.textureHeight == VANILLA_TEXTURE_HEIGHT;
    }

    /** The skin the model is set up for, or null for the original parts. */
    public PlayerSkin current() {
        return skin;
    }

    /** Null brings the original parts back. */
    public void show(PlayerSkin next) {
        if (skin == null) {
            if (next == null) {
                return;
            }
            original.capture(model);
        }
        skin = next;
        if (next == null) {
            original.applyTo(model);
        } else {
            PlayerParts parts = next.slim ? slim : wide;
            parts.prepare(next, original);
            parts.applyTo(model);
        }
    }
}
