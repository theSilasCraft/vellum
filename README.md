# Vellum

A client-side Minecraft mod for **Fabric and Legacy Fabric (Minecraft 1.9.4–1.21.11)**: a
collector's field guide that writes every item you ever hold into a parchment ledger, and keeps it
forever.

![The open ledger](docs/PREVIEWS/02-spread.png)

Vellum is one mod built as 48 jars: one for every release above 1.8 with a usable Fabric variant.
That is Legacy Fabric 1.9.4, 1.10.2, 1.11.2, 1.12.2 and 1.13.2, plus official Fabric 1.14 through
1.21.11 (43 releases). Every jar lives in `dist/` next to `dist/manifest.json`.

## The idea

Inventories change; the ledger does not. The first time an item enters your inventory, Vellum
records it: a page with the item's name, its rarity, the chapter it belongs to, the date it was
first held and how many times it has been seen since. Progress is permanent and per-item, so a
world reset never erases what you found.

## What it does

- **Ten chapters.** Every collectible item, modded ones included, lands in exactly one of: Ores &
  Metals, Stone & Earth, Wood & Craft, Flora, Fauna & Provisions, Arcana, The Nether, The End,
  Relics & Rarities, Curios & Oddities. Technical blocks (barrier, command blocks, light...) are
  left out so the progress counter is a goal you can actually finish.
- **An open book UI** with a leather cover that swings open, two parchment pages, a gilt spine,
  a wax seal, a silk bookmark and page animations.
- **Two hand-baked type atlases** (Inter at 88 px, Cinzel Black at 168 px, plus medium and
  semibold weights) instead of the blocky vanilla bitmap font, with tabular digits so counters
  never shift.
- **A wax-seal HUD receipt** when something new is recorded, with an elastic drop, a foil sweep
  and a synthesized seal press. Bursts collapse into one "N new entries" card.
- **Search, bookmarks and per-chapter progress**, plus hover names in the footer.
- **Client command** `/vellum` (open), `/vellum progress`, `/vellum reset`, `/vellum toast on|off`,
  `/vellum sound on|off` on Minecraft 1.19–1.21.11. Older versions do not have the client command
  API in their Fabric API builds.
- **Keybind** `V` on every version (rebindable, category "Vellum") except 1.13.2, which has no
  keybinding registry and uses a fixed `V` key.
- **Data in the game's config folder** (vellum/discoveries.json, created on first run), written
  atomically on a background thread. Settings live beside it in vellum/config.json.

## Supported versions

| Minecraft | Loader | Java | Required API |
| --- | --- | --- | --- |
| 1.9.4, 1.10.2, 1.11.2, 1.12.2 | Legacy Fabric | 8 | Legacy Fabric API 1.13.5+`<mc>` |
| 1.13.2 | Legacy Fabric | 8 | none |
| 1.14–1.14.4 | Fabric | 8 | Fabric API 0.28.5+1.14 |
| 1.15–1.15.2 | Fabric | 8 | Fabric API 0.28.5+1.15 |
| 1.16–1.16.5 | Fabric | 8 | Fabric API 0.42.0+1.16 |
| 1.17–1.17.1 | Fabric | 16 | Fabric API 0.46.1+1.17 |
| 1.18–1.18.2 | Fabric | 17 | Fabric API 0.46.6+1.18 (1.18.2: 0.77.0+1.18.2) |
| 1.19–1.19.4 | Fabric | 17 | Fabric API 0.58.0+1.19 through 0.87.2+1.19.4 |
| 1.20–1.20.4 | Fabric | 17 | Fabric API 0.83.0+1.20 through 0.97.3+1.20.4 |
| 1.20.5–1.21.1 | Fabric | 21 | Fabric API 0.97.8+1.20.5 through 0.116.19+1.21.1 |
| 1.21.2–1.21.11 | Fabric | 21 | Fabric API per version (see `docs/VERSIONS.md`) |

Every version jar declares Fabric Loader 0.16.0 or newer, except the 1.21.11 jar which declares
0.19.5 or newer. The full 48-row table with jar names, exact API versions and platform folders is
in [`docs/VERSIONS.md`](docs/VERSIONS.md).

## Screens

| Cover | Search | Detail |
| --- | --- | --- |
| ![cover](docs/PREVIEWS/01-cover.png) | ![search](docs/PREVIEWS/05-search.png) | ![detail](docs/PREVIEWS/03-detail.png) |

All previews are rendered by `tools/Preview.java`, which runs the real `BookView` through an AWT
canvas with the shipped atlases, textures and item icons from the 1.21.11 client jar. The seventh
render, `docs/PREVIEWS/07-small-window.png`, shows the 320x180 floor: a compact header, ten
clickable chapters and a card that keeps every line inside its border.

## Build

The wrapper is Gradle 9.9.4 and the build uses JDK 25. The root project builds the 1.21.11 jar and
runs the 39 shared tests. Each folder under `versions/mc-*` is a standalone Gradle build for one
Minecraft version, sharing `src/shared/java` and using a game-facing platform from
`versions/platform-*`.

```bash
cd vellum
JAVA_HOME=/path/to/jdk-25 ./gradlew build
for dir in versions/mc-*; do
    JAVA_HOME=/path/to/jdk-25 ./gradlew -p "$dir" build --console=plain
done
sh tools/collect-dist.sh
```

The version jars land in `versions/mc-<mc>/build/libs/vellum-1.0.0+<mc>.jar`; the root jar is the
1.21.11 build at `build/libs/vellum-1.0.0.jar`. `tools/collect-dist.sh` copies any available build
outputs into `dist/`, checks all 48 jars (metadata, exact Minecraft version, Java class level,
client entrypoint, assets, licences and mixin config where used) and writes `dist/manifest.json`.
The checked-in `dist/` jars are validated as-is when no build output is present.

Bytecode targets Java 8 for 1.9.4–1.16.5, Java 16 for 1.17–1.17.1, Java 17 for 1.18–1.20.4 and
Java 21 for 1.20.5–1.21.11. The guide always draws at 480x270 virtual units and is scaled to fit
the window, so the layout and text fit are the same at 1280x720 and 3440x1440, at any GUI scale.

## Install

**Fabric (1.14–1.21.11):**

1. Install Fabric Loader 0.16.0 or newer for your exact Minecraft version (1.21.11 needs 0.19.5+).
2. Install the Fabric API build for that Minecraft version.
3. Drop the matching jar from `dist/` in `mods/`: `vellum-1.0.0.jar` for 1.21.11, or
   `vellum-1.0.0+<mc>.jar` for every other version.
4. Press `V` in game.

**Legacy Fabric (1.9.4–1.13.2):**

1. Install Legacy Fabric Loader 0.16.0 or newer for your exact Minecraft version.
2. For 1.9.4–1.12.2, install Legacy Fabric API 1.13.5+`<mc>`. Minecraft 1.13.2 needs no API mod.
3. Drop `vellum-1.0.0+<mc>.jar` from `dist/` in `mods/`.
4. Press `V` in game.

Vellum is client-side only; it does not change gameplay. Live-server behavior was not tested.

## Verification

Every shipped jar compiles against its exact Minecraft version and is metadata-verified. The 39
automated tests in the root project are headless and cover the shared book logic, layout, data and
classifier. In-game rendering, input handling, mixin/event hooks at runtime, sound balance and
live-server behavior were **not** tested on any version: there is no Minecraft account or display
here. Still, some old-version platforms use small mixins for HUD and tick hooks, and 1.13.2 (no
Legacy Fabric API) uses mixins for HUD, tick, key handling and saving.

## Modrinth and GitHub

The listing metadata lives in `modrinth/`: page text, icon, gallery captions and one record per
version in `modrinth/versions.json`. `tools/publish-modrinth.py` creates or updates the listing,
uploads missing version jars and the gallery, and submits it for Modrinth review. See
`modrinth/README.md`.

- Modrinth: <https://modrinth.com/mod/vellum-field-guide>
- GitHub: <https://github.com/theSilasCraft/vellum>

## Regenerating assets

```bash
cd vellum
java tools/FontForge.java      # glyph atlases + metrics
java tools/Textures.java       # parchment, leather, wax, foil, vignette...
java tools/AudioForge.java     # 8 synthesized WAV stems
sh tools/build-audio.sh        # WAV -> OGG Vorbis (needs ffmpeg)
java -cp build/classes/java/main tools/Preview.java ~/.gradle/caches/fabric-loom/1.21.11/minecraft-client.jar
```

The font inputs live in `tools/src/`; generated preview classes and WAV stems go to `tools/out/`.
The fonts are Inter and Cinzel under the SIL Open Font License; see `LICENSE_OFL.txt` at the
repository root. The jar carries both `LICENSE_vellum` (MIT) and `LICENSE_OFL.txt`.
