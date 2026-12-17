# Vellum

**A field guide to everything you have ever held.**

Vellum is a client-side mod for **Minecraft 1.9.4 through 1.21.11** on Fabric and Legacy Fabric. Inventories change, worlds reset, and items get lost in chests. Vellum remembers. The first time an item enters your inventory, it writes a page for it in a leather-bound field guide: its name, rarity, chapter, the date you first held it, and how many times you have seen it since.

The ledger is permanent and per-item. It lives in your config folder, not in the world save, so starting a new world never erases what you have collected.

## Supported versions

Vellum ships one jar per Minecraft version, for every release above 1.8 that has a usable Fabric variant: **48 versions** in total. Pick the file for your exact Minecraft version on the Versions tab.

| Loader | Minecraft versions | Required API mod |
| --- | --- | --- |
| Legacy Fabric | 1.9.4, 1.10.2, 1.11.2, 1.12.2 | Legacy Fabric API 1.13.5+&lt;mc&gt; |
| Legacy Fabric | 1.13.2 | None |
| Fabric | 1.14, 1.14.1, 1.14.2, 1.14.3, 1.14.4, 1.15, 1.15.1, 1.15.2, 1.16, 1.16.1, 1.16.2, 1.16.3, 1.16.4, 1.16.5, 1.17, 1.17.1, 1.18, 1.18.1, 1.18.2, 1.19, 1.19.1, 1.19.2, 1.19.3, 1.19.4, 1.20, 1.20.1, 1.20.2, 1.20.3, 1.20.4, 1.20.5, 1.20.6, 1.21, 1.21.1, 1.21.2, 1.21.3, 1.21.4, 1.21.5, 1.21.6, 1.21.7, 1.21.8, 1.21.9, 1.21.10, 1.21.11 | Fabric API |

## Features

- **An open book UI** — a leather cover that swings open onto two parchment pages, with a gilt spine, embossed wax seal, silk bookmark and smooth page transitions.
- **Ten chapters** — Ores & Metals, Stone & Earth, Wood & Craft, Flora, Fauna & Provisions, Arcana, The Nether, The End, Relics & Rarities, and Curios & Oddities. Modded items are included and sorted into chapters by name and material.
- **A real discovery record** — every item id is recorded once, with its first-seen date and sighting count.
- **Wax-seal HUD receipt** — new entries arrive as a small sealed receipt that drops onto the HUD with a foil sweep and a synthesized seal press. Several discoveries in one pick-up merge into one card.
- **Search, bookmarks and chapter progress** — find any recorded item by name, bookmark favourites and see completion per chapter.
- **Custom type and art** — hand-baked Inter and Cinzel Black glyph atlases, parchment, leather, foil and wax textures, and eight synthesized sounds, all bundled in the jar.
- **Client-side only** — Vellum only reads your own inventory and item registry. It does not change gameplay, send data or need server support.

## Controls

| Key / command | Action | Availability |
| --- | --- | --- |
| `V` | Open the guide | All versions; rebindable in Controls → Vellum except 1.13.2, where `V` is fixed |
| `/vellum` | Open the guide | Minecraft 1.19–1.21.11 |
| `/vellum progress` | Show ledger progress | Minecraft 1.19–1.21.11 |
| `/vellum reset` | Clear the local ledger | Minecraft 1.19–1.21.11 |
| `/vellum toast on\|off` | Toggle discovery receipts | Minecraft 1.19–1.21.11 |
| `/vellum sound on\|off` | Toggle sounds | Minecraft 1.19–1.21.11 |

Older versions do not have `/vellum` commands because the Fabric API builds for those versions do not provide the client command API. The book, ledger, search, bookmarks and receipts are implemented on all versions.

## Requirements

- **Fabric (1.14–1.21.11):** Fabric Loader 0.16.0 or newer (1.21.11 requires 0.19.5 or newer) and Fabric API for your exact Minecraft version.
- **Legacy Fabric (1.9.4–1.13.2):** Legacy Fabric Loader 0.16.0 or newer. Install Legacy Fabric API 1.13.5+&lt;mc&gt; for 1.9.4–1.12.2; 1.13.2 has no API mod dependency.
- **Java:** 8 for Minecraft 1.9.4–1.16.5; 16 for 1.17–1.17.1; 17 for 1.18–1.20.4; 21 for 1.20.5–1.21.11.
- **Side:** client only.

## Install

1. Install Fabric Loader (or Legacy Fabric Loader for 1.9.4–1.13.2) for your exact Minecraft version.
2. Put the API mod in `mods/` if your version needs one (see the table above).
3. Put the Vellum jar for your Minecraft version in `mods/`.
4. Launch the game and press `V`.

Vellum stores its data in `config/vellum/discoveries.json` and `config/vellum/config.json`. The ledger is shared across your worlds for that game installation.

## Status

This is version **1.0.0**, the first release. It includes 48 jars covering every Fabric-supported Minecraft release above 1.8. Each jar compiles against its exact Minecraft version and passes automated metadata checks: mod id, version, client entrypoint, Java class level, assets, licences and mixin configuration where used. The shared ledger, layout and save logic pass 39 headless tests.

Live in-game rendering, key conflicts, sound balance, mixin/event hooks at runtime and live-server play have **not** been verified on any version: there is no Minecraft account or display in the build environment. Older versions use small mixins for HUD/tick hooks, and 1.13.2 (which has no Legacy Fabric API) uses mixins for HUD, tick, key handling and saving. Gallery images are rendered by the mod's own UI code outside the game.

## License

MIT. Bundled fonts Inter and Cinzel are licensed under the SIL Open Font License 1.1. All textures and sounds were made for this mod.
