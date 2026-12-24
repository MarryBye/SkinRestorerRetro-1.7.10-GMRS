package com.marrybye.skinrestorerretro.common;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.properties.Property;

/** The signed "textures" property of an account, or the knowledge that there is no such account. */
public final class SkinProfile {

    public static final String TEXTURES = "textures";

    /** Null when no account has this name. */
    final String value;
    final String signature;
    /** Milliseconds since the epoch. */
    final long checkedAt;

    SkinProfile(String value, String signature, long checkedAt) {
        this.value = value;
        this.signature = signature;
        this.checkedAt = checkedAt;
    }

    boolean exists() {
        return value != null && signature != null;
    }

    Property toProperty() {
        return new Property(TEXTURES, value, signature);
    }

    /** The value carries a timestamp and changes with every request, so only the textures themselves are compared. */
    boolean sameTextures(SkinProfile other) {
        return other != null && exists() == other.exists()
            && (!exists() || texturesOf(value).equals(texturesOf(other.value)));
    }

    static String texturesOf(String value) {
        try {
            String json = new String(
                Base64.getMimeDecoder()
                    .decode(value),
                StandardCharsets.UTF_8);
            JsonElement textures = new JsonParser().parse(json)
                .getAsJsonObject()
                .get(TEXTURES);
            return textures == null ? "" : textures.toString();
        } catch (RuntimeException e) {
            return value;
        }
    }

    /** Reads an answer of the Mojang session server. Returns null when it has no signed textures. */
    static SkinProfile fromSession(JsonObject session, long now) {
        if (!session.has("properties")) {
            return null;
        }
        for (JsonElement element : session.getAsJsonArray("properties")) {
            JsonObject property = element.getAsJsonObject();
            if (TEXTURES.equals(
                property.get("name")
                    .getAsString())
                && property.has("signature")) {
                return new SkinProfile(
                    property.get("value")
                        .getAsString(),
                    property.get("signature")
                        .getAsString(),
                    now);
            }
        }
        return null;
    }
}
