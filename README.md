# Vellum

A client-side Minecraft Fabric mod for **Minecraft 1.21.11**: a collector's field guide that
writes every item you ever hold into a parchment ledger, and keeps it forever.

![The open ledger](docs/PREVIEWS/02-spread.png)

Vellum is one mod and one jar: `dist/vellum-1.0.0.jar`. This build targets Minecraft 1.21.11
only; older game versions are not included.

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
  `/vellum sound on|off`.
- **Keybind** `V` (rebindable, category "Vellum").
- **Data in the game's config folder** (vellum/discoveries.json, created on first run), written
  atomically on a background thread. Settings live beside it in vellum/config.json.

## Screens

| Cover | Search | Detail |
| --- | --- | --- |
| ![cover](docs/PREVIEWS/01-cover.png) | ![search](docs/PREVIEWS/05-search.png) | ![detail](docs/PREVIEWS/03-detail.png) |

All previews are rendered by `tools/Preview.java`, which runs the real `BookView` through an AWT
canvas with the shipped atlases, textures and item icons from the 1.21.11 client jar. The seventh
render, `docs/PREVIEWS/07-small-window.png`, shows the 320x180 floor: a compact header, ten
clickable chapters and a card that keeps every line inside its border.

## Build

The wrapper is Gradle 9.9.4. The root project builds the one 1.21.11 mod jar; the jar targets
Java 21 and the build uses JDK 25.

```bash
cd vellum
JAVA_HOME=/path/to/jdk-25 ./gradlew build
sh tools/collect-dist.sh
```

The build runs the 39-test suite. The collector requires exactly one jar and checks its
`fabric.mod.json` identity, Minecraft range, Java floor, loader floor, Fabric API dependency,
client entrypoint, class-file Java level, assets and licences. The jar lands at
`dist/vellum-1.0.0.jar`; the same jar is also at `build/libs/vellum-1.0.0.jar`.

The guide always draws at 480x270 virtual units and is scaled to fit the window, so the layout
and text fit are the same at 1280x720 and 3440x1440, at any GUI scale.

## Install

1. Install Fabric Loader 0.19.5 or newer for Minecraft 1.21.11.
2. Install Fabric API 0.141.7+1.21.11.
3. Drop `vellum-1.0.0.jar` in `mods/`.
4. Press `V` in game.

Client-side only; it does not change gameplay. Live-server behavior was not tested.

## Verification

Every shipped jar is compile-, test- and metadata-verified. In-game rendering and live-server
behavior were not tested: there is no Minecraft account or display here. The 39 automated tests
are headless and cover the shared book logic, layout, data and classifier.

## Modrinth

The release listing lives in `modrinth/`: page text, icon, gallery captions and the version
metadata. `tools/publish-modrinth.py` creates the draft listing, uploads the jar and gallery, and
submits it for Modrinth review. See `modrinth/README.md`.

Modrinth listing: <https://modrinth.com/mod/vellum-field-guide>. Current release: version 1.0.0
for Minecraft 1.21.11.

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
