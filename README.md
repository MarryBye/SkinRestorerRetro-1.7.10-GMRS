# SkinRestorerRetro

Modern player skins for Minecraft 1.7.10, in singleplayer, over LAN and on servers, including servers with `online-mode=false`.

## Skins for everyone

A server with `online-mode=false` never receives skins from Mojang, so players see only their own. SkinRestorerRetro finds the skin of each player by name and hands it to everyone.

- **On a server or LAN host** it adds the signed skin to the player, and the game sends it to all clients. They see it even without this mod, in the vanilla 1.7.10 form.
- **On a client** it finds skins that the server did not send. This also covers singleplayer and servers without the mod.

Logins never wait for a skin. A skin that arrives late appears without rejoining. Found skins are kept on disk, shown at once the next time, and checked for changes in the background.

Only names of existing Minecraft accounts have a skin. To find it, the mod sends the player name to the Mojang API.

## Modern player model

With the mod on the client, players look as in current Minecraft versions:

- 64x64 skins with the second layer on the head, body, arms and legs;
- separate textures for the left arm and left leg;
- slim arms, also in first person and with held items;
- half-transparent pixels in the second layer;
- old 64x32 skins, and larger skins with the same proportions;
- capes attached to the back in every pose, and hidden under an Et Futurum Requiem elytra;
- the modern pose for standing, crouching and riding, which armor follows. With Oceans And Caves installed, crouching is left to that mod.

Layers without visible pixels are not drawn. Other mods still get the 64x32 texture they expect from the game.

Each layer, the model and the skin lookup have an option in the configuration screen.

## Requirements

SkinRestorerRetro runs on Minecraft 1.7.10 with Forge 10.13.4.1614. Every entry below is mandatory.

| Dependency | Minimum version | Manual download |
| --- | --- | --- |
| Minecraft Forge | 10.13.4.1614 | [Forge 1.7.10 downloads](https://files.minecraftforge.net/net/minecraftforge/forge/index_1.7.10.html) |
| UniMixins | 0.3.2 | [GitHub releases](https://github.com/LegacyModdingMC/UniMixins/releases) |
| MBUI | 2.1.0 | [GitHub releases](https://github.com/MarryBye/MBUI-1.7.10-GMRS/releases) |

UniMixins provides Mixin. MBUI provides the in-game configuration screen.

## Other skin mods

Only one mod can draw the player model. Turn the others off:

- remove Ears and SkinPort;
- set `enablePlayerSkinOverlay=false` in Et Futurum Requiem;
- set `mc18SkinSupport=false` in FoamFix.

If another mod has replaced the player model, SkinRestorerRetro writes a warning to the log, keeps finding skins and leaves the drawing to that mod.

## Installation

### From a release

1. Download `SkinRestorerRetro-<version>-1.7.10-GMRS.jar` from [Releases](https://github.com/MarryBye/SkinRestorerRetro-1.7.10-GMRS/releases). The plain jar is the playable one. The `-dev` and `-sources` jars are not playable.
2. Put it in the `mods/` folder of the server, the client, or both. The two sides do not need the same version.
3. Add every dependency from the table above to the same `mods/` folder. Install the dependencies listed on the MBUI release page as well.
4. Start the game with Forge 1.7.10.

### From source

1. Install JDK 25. The build pins it in `.java-version` and `gradle/gradle-daemon-jvm.properties`.
2. Build the mod:

   ```bash
   ./gradlew build
   ```

3. The playable jar is written to `build/libs/` as `SkinRestorerRetro-<version>-1.7.10-GMRS.jar`. Gradle resolves the dependencies from `dependencies.gradle`. Do not place dependency jars in `libs/`.
4. `./gradlew runClient` starts a development client with the dependencies on the classpath.

## License

MIT. See [LICENSE](LICENSE).
