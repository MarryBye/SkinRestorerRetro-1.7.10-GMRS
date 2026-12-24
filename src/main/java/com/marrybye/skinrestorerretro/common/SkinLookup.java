package com.marrybye.skinrestorerretro.common;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import com.marrybye.skinrestorerretro.Config;
import com.marrybye.skinrestorerretro.SkinRestorerRetro;
import com.mojang.authlib.properties.Property;

/**
 * Finds the skin of a player by name. Known profiles are answered at once from memory or disk, and checked again in the
 * background when they are old. Simultaneous requests for one name share a single lookup.
 */
public final class SkinLookup {

    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
    private static final String NAME_URL = "https://api.minecraftservices.com/minecraft/profile/lookup/name/";
    private static final String NAME_FALLBACK_URL = "https://api.mojang.com/users/profiles/minecraft/";
    private static final String SESSION_URL = "https://sessionserver.mojang.com/session/minecraft/profile/";
    private static final long KEEP_MS = TimeUnit.DAYS.toMillis(60);
    private static final int MAX_NAME_LENGTH = 16;

    private static final Map<String, SkinProfile> KNOWN = new ConcurrentHashMap<>();
    /** Waiting callbacks by name. Guarded by itself. */
    private static final Map<String, List<Consumer<Property>>> RUNNING = new HashMap<>();
    private static final Object FILE_LOCK = new Object();
    private static File cacheFile;

    private SkinLookup() {}

    public static void init(File file) {
        cacheFile = file;
        if (!file.isFile()) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            Map<String, SkinProfile> stored = new Gson()
                .fromJson(reader, new TypeToken<Map<String, SkinProfile>>() {}.getType());
            long oldest = System.currentTimeMillis() - KEEP_MS;
            if (stored != null) {
                stored.forEach((name, profile) -> {
                    if (profile != null && profile.checkedAt > oldest) {
                        KNOWN.put(name, profile);
                    }
                });
            }
        } catch (IOException | RuntimeException e) {
            SkinRestorerRetro.LOG.warn("The skin cache is unreadable and will be rebuilt: {}", e.toString());
        }
    }

    /**
     * Calls back with the signed textures of the player, never on the calling thread. It calls a second time when a
     * known skin turned out to have changed, and does not call at all when the name has no account.
     *
     * @param id the id of the player, used directly when it belongs to an account; may be null
     */
    public static void request(String name, UUID id, Consumer<Property> callback) {
        if (name == null || name.length() > MAX_NAME_LENGTH
            || !VALID_NAME.matcher(name)
                .matches()) {
            return;
        }
        String key = name.toLowerCase(Locale.ROOT);
        SkinProfile known = KNOWN.get(key);
        boolean fresh = known != null
            && System.currentTimeMillis() - known.checkedAt < TimeUnit.MINUTES.toMillis(Config.cacheMinutes);
        if (known != null && known.exists()) {
            Workers.submit("Applying the skin of " + name, () -> callback.accept(known.toProperty()), () -> {});
        }
        if (fresh) {
            return;
        }
        synchronized (RUNNING) {
            List<Consumer<Property>> waiting = RUNNING.get(key);
            if (waiting != null) {
                waiting.add(callback);
                return;
            }
            waiting = new ArrayList<>();
            waiting.add(callback);
            RUNNING.put(key, waiting);
        }
        Workers.submit("Looking up the skin of " + name, () -> {
            SkinProfile found = fetch(name, id);
            KNOWN.put(key, found);
            List<Consumer<Property>> waiting = finish(key);
            save();
            SkinRestorerRetro.debug("Looked up {}: {}", name, found.exists() ? "found" : "no account");
            if (found.exists() && !found.sameTextures(known)) {
                waiting.forEach(waiter -> waiter.accept(found.toProperty()));
            }
        }, () -> finish(key));
    }

    private static List<Consumer<Property>> finish(String key) {
        synchronized (RUNNING) {
            List<Consumer<Property>> waiting = RUNNING.remove(key);
            return waiting == null ? new ArrayList<>() : waiting;
        }
    }

    private static SkinProfile fetch(String name, UUID id) throws IOException {
        long now = System.currentTimeMillis();
        // Ids of Mojang accounts are random (version 4), ids of offline players are hashes of the name (version 3).
        if (id != null && id.version() == 4) {
            JsonObject session = getJson(sessionUrl(id.toString()));
            if (session != null && name.equalsIgnoreCase(
                session.get("name")
                    .getAsString())) {
                SkinProfile profile = SkinProfile.fromSession(session, now);
                if (profile != null) {
                    return profile;
                }
            }
        }
        JsonObject account;
        try {
            account = getJson(NAME_URL + name);
        } catch (IOException e) {
            account = getJson(NAME_FALLBACK_URL + name);
        }
        JsonObject session = account == null ? null
            : getJson(
                sessionUrl(
                    account.get("id")
                        .getAsString()));
        SkinProfile profile = session == null ? null : SkinProfile.fromSession(session, now);
        return profile == null ? new SkinProfile(null, null, now) : profile;
    }

    private static String sessionUrl(String id) {
        return SESSION_URL + id.replace("-", "") + "?unsigned=false";
    }

    private static JsonObject getJson(String url) throws IOException {
        byte[] body = Http.get(url);
        if (body == null) {
            return null;
        }
        try {
            return new JsonParser().parse(new String(body, StandardCharsets.UTF_8))
                .getAsJsonObject();
        } catch (RuntimeException e) {
            throw new IOException("Unexpected answer from " + url, e);
        }
    }

    private static void save() {
        synchronized (FILE_LOCK) {
            if (cacheFile == null) {
                return;
            }
            try {
                Path target = cacheFile.toPath();
                Files.createDirectories(target.getParent());
                Path temporary = target.resolveSibling(cacheFile.getName() + ".tmp");
                try (Writer writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                    new Gson().toJson(new HashMap<>(KNOWN), writer);
                }
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                SkinRestorerRetro.LOG.warn("Could not save the skin cache: {}", e.toString());
            }
        }
    }
}
