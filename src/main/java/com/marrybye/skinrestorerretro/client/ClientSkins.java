package com.marrybye.skinrestorerretro.client;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.SkinManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;

import com.google.common.collect.Iterables;
import com.marrybye.skinrestorerretro.Config;
import com.marrybye.skinrestorerretro.SkinRestorerRetro;
import com.marrybye.skinrestorerretro.common.Http;
import com.marrybye.skinrestorerretro.common.SkinLookup;
import com.marrybye.skinrestorerretro.common.SkinProfile;
import com.marrybye.skinrestorerretro.common.Workers;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.InsecureTextureException;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import com.mojang.authlib.minecraft.MinecraftProfileTexture.Type;
import com.mojang.authlib.minecraft.MinecraftSessionService;
import com.mojang.authlib.properties.Property;

/** Finds, downloads and registers the skins of players. Files and network are never touched on the game thread. */
public final class ClientSkins {

    private static final Pattern HASH = Pattern.compile("[A-Za-z0-9_-]{3,128}");
    private static final int REMEMBERED_PLAYERS = 512;

    /**
     * Loaded skins by the 64x32 texture that {@link AbstractClientPlayer#getLocationSkin()} returns. Other mods get the
     * layout they expect from there, and a location set by another mod is simply not in this map. Game thread only.
     */
    private static final Map<ResourceLocation, PlayerSkin> LOADED = new HashMap<>();

    /** Last textures of a player, so that a respawned or returning player has the skin at once. Game thread only. */
    private static final Map<String, Map<Type, ResourceLocation>> REMEMBERED = new LinkedHashMap<String, Map<Type, ResourceLocation>>(
        64,
        0.75F,
        true) {

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Map<Type, ResourceLocation>> eldest) {
            return size() > REMEMBERED_PLAYERS;
        }
    };

    private static Boolean ownRenderer;

    private ClientSkins() {}

    /** The modern skin to draw this player with, or null to leave the player to the game. */
    public static PlayerSkin skinOf(AbstractClientPlayer player) {
        return Config.modernModel ? LOADED.get(player.getLocationSkin()) : null;
    }

    /** False when another mod draws players in its own way. That mod then gets the skins and does the rest. */
    public static boolean ownsRenderer() {
        if (ownRenderer == null) {
            Render render = (Render) RenderManager.instance.entityRenderMap.get(EntityPlayer.class);
            ownRenderer = render != null && render.getClass() == RenderPlayer.class
                && PlayerModelSwitcher.supports(((RenderPlayer) render).modelBipedMain);
            if (!ownRenderer) {
                SkinRestorerRetro.LOG.warn(
                    "Another mod has replaced the player model ({}). SkinRestorerRetro will only find skins and will not"
                        + " draw them. Remove Ears, and turn off enablePlayerSkinOverlay in Et Futurum Requiem and"
                        + " mc18SkinSupport in FoamFix, to use the player model of SkinRestorerRetro.",
                    render == null ? "none"
                        : render.getClass()
                            .getName());
            }
        }
        return ownRenderer;
    }

    /** Replaces {@code SkinManager#func_152790_a}. Called on the game thread for every new player entity. */
    public static void load(SkinManager manager, MinecraftSessionService service, File cacheDir, GameProfile profile,
        SkinManager.SkinAvailableCallback callback, boolean requireSecure) {
        ownsRenderer();
        Property sent = Iterables.getFirst(
            profile.getProperties()
                .get(SkinProfile.TEXTURES),
            null);
        String key = sent != null ? sent.getValue()
            : "name:" + String.valueOf(profile.getName())
                .toLowerCase(Locale.ROOT);
        Request request = new Request(manager, cacheDir, key, callback);

        Map<Type, ResourceLocation> remembered = REMEMBERED.get(key);
        if (remembered != null) {
            remembered.forEach(request::deliver);
            if (sent != null && remembered.containsKey(Type.SKIN)) {
                return;
            }
        }
        Workers.submit(
            "Loading the skin of " + profile.getName(),
            () -> find(service, profile, requireSecure, request),
            () -> {});
    }

    private static void find(MinecraftSessionService service, GameProfile profile, boolean requireSecure,
        Request request) {
        Map<Type, MinecraftProfileTexture> textures = read(service, profile, requireSecure);
        if (textures.isEmpty() && isOwnAccount(profile)) {
            // A copy, because the service also writes into the profile it is given.
            GameProfile account = service
                .fillProfileProperties(new GameProfile(profile.getId(), profile.getName()), false);
            // Some launchers make up an id, which can belong to someone else.
            if (profile.getName()
                .equalsIgnoreCase(account.getName())) {
                textures = read(service, account, false);
            }
        }
        if (!textures.isEmpty()) {
            request.textures(textures);
        } else if (Config.clientLookup) {
            SkinLookup.request(profile.getName(), profile.getId(), property -> {
                GameProfile found = new GameProfile(profile.getId(), profile.getName());
                found.getProperties()
                    .put(SkinProfile.TEXTURES, property);
                request.textures(read(service, found, false));
            });
        }
    }

    private static Map<Type, MinecraftProfileTexture> read(MinecraftSessionService service, GameProfile profile,
        boolean requireSecure) {
        try {
            return service.getTextures(profile, requireSecure);
        } catch (InsecureTextureException e) {
            SkinRestorerRetro.debug("Ignored the unsigned skin of {}", profile.getName());
            return Collections.emptyMap();
        }
    }

    /** Asks the session service of the launcher only for real accounts; offline ids are unknown there. */
    private static boolean isOwnAccount(GameProfile profile) {
        UUID own = Minecraft.getMinecraft()
            .getSession()
            .func_148256_e()
            .getId();
        return own != null && own.version() != 3 && own.equals(profile.getId());
    }

    /** One player entity that waits for its textures. */
    private static final class Request {

        private final SkinManager manager;
        private final File cacheDir;
        private final String key;
        private final SkinManager.SkinAvailableCallback callback;

        Request(SkinManager manager, File cacheDir, String key, SkinManager.SkinAvailableCallback callback) {
            this.manager = manager;
            this.cacheDir = cacheDir;
            this.key = key;
            this.callback = callback;
        }

        void textures(Map<Type, MinecraftProfileTexture> textures) {
            MinecraftProfileTexture skin = textures.get(Type.SKIN);
            MinecraftProfileTexture cape = textures.get(Type.CAPE);
            if (cape != null) {
                onGameThread(() -> manager.func_152789_a(cape, Type.CAPE, this::finish));
            }
            if (skin == null) {
                return;
            }
            if (!ownsRenderer()) {
                onGameThread(() -> manager.func_152789_a(skin, Type.SKIN, callback));
                return;
            }
            Workers.submit("Downloading a skin", () -> loadSkin(skin), () -> {});
        }

        private void loadSkin(MinecraftProfileTexture texture) throws IOException {
            String hash = texture.getHash();
            if (!HASH.matcher(hash)
                .matches()) {
                throw new IOException("Unexpected skin address " + texture.getUrl());
            }
            boolean slim = "slim".equals(texture.getMetadata("model"));
            String path = hash.toLowerCase(Locale.ROOT) + (slim ? "/slim" : "/wide");
            ResourceLocation legacy = new ResourceLocation(SkinRestorerRetro.MODID, "skins/legacy/" + path);
            ResourceLocation modern = new ResourceLocation(SkinRestorerRetro.MODID, "skins/modern/" + path);
            SkinImage image = new SkinImage(readImage(texture.getUrl(), hash));
            onGameThread(() -> {
                if (!LOADED.containsKey(legacy)) {
                    TextureManager textures = Minecraft.getMinecraft()
                        .getTextureManager();
                    textures.loadTexture(legacy, new DynamicTexture(image.legacy));
                    textures.loadTexture(modern, new DynamicTexture(image.modern));
                    LOADED.put(legacy, new PlayerSkin(modern, image, slim));
                }
                finish(Type.SKIN, legacy);
            });
        }

        /** Uses the same files as the game, so a skin that was downloaded once is never downloaded again. */
        private BufferedImage readImage(String url, String hash) throws IOException {
            Path file = new File(new File(cacheDir, hash.substring(0, 2)), hash).toPath();
            if (Files.isRegularFile(file)) {
                BufferedImage cached = decode(Files.readAllBytes(file));
                if (cached != null) {
                    return cached;
                }
            }
            byte[] bytes = Http
                .get(url.replaceFirst("^http://textures\\.minecraft\\.net/", "https://textures.minecraft.net/"));
            BufferedImage image = bytes == null ? null : decode(bytes);
            if (image == null) {
                throw new IOException("No image at " + url);
            }
            Files.createDirectories(file.getParent());
            Path temporary = Files.createTempFile(file.getParent(), "skin", ".tmp");
            Files.write(temporary, bytes);
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            return image;
        }

        private static BufferedImage decode(byte[] bytes) {
            try {
                return ImageIO.read(new ByteArrayInputStream(bytes));
            } catch (IOException e) {
                return null;
            }
        }

        private void finish(Type type, ResourceLocation location) {
            REMEMBERED.computeIfAbsent(key, ignored -> new HashMap<>())
                .put(type, location);
            deliver(type, location);
        }

        void deliver(Type type, ResourceLocation location) {
            if (callback != null) {
                callback.func_152121_a(type, location);
            }
        }

        private static void onGameThread(Runnable task) {
            Minecraft.getMinecraft()
                .func_152344_a(task);
        }
    }
}
