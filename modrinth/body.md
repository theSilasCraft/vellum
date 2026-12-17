# Vellum

**A field guide to everything you have ever held.**

Vellum is a client-side Fabric mod for **Minecraft 1.21.11**. Inventories change, worlds reset, and items get lost in chests. Vellum remembers. The first time an item enters your inventory, it writes a page for it in a leather-bound field guide: its name, rarity, chapter, the date you first held it, and how many times you have seen it since.

The ledger is permanent and per-item. It lives in your config folder, not in the world save, so starting a new world never erases what you have collected.

## Features

- **An open book UI** — a leather cover that swings open onto two parchment pages, with a gilt spine, embossed wax seal, silk bookmark and smooth page transitions.
- **Ten chapters** — Ores & Metals, Stone & Earth, Wood & Craft, Flora, Fauna & Provisions, Arcana, The Nether, The End, Relics & Rarities, and Curios & Oddities. Modded items are included and sorted into chapters by name and material.
- **A real discovery record** — every item id is recorded once, with its first-seen date and sighting count.
- **Wax-seal HUD receipt** — new entries arrive as a small sealed receipt that drops onto the HUD with a foil sweep and a synthesized seal press. Several discoveries in one pick-up merge into one card.
- **Search, bookmarks and chapter progress** — find any recorded item by name, bookmark favourites and see completion per chapter.
- **Custom type and art** — hand-baked Inter and Cinzel Black glyph atlases, parchment, leather, foil and wax textures, and eight synthesized sounds, all bundled in the jar.
- **Client-side only** — Vellum only reads your own inventory and item registry. It does not change gameplay, send data or need server support.

## Controls

| Key / command | Action |
| --- | --- |
| `V` | Open the guide (rebindable in Controls → Vellum) |
| `/vellum` | Open the guide |
| `/vellum progress` | Show ledger progress |
| `/vellum reset` | Clear the local ledger |
| `/vellum toast on\|off` | Toggle discovery receipts |
| `/vellum sound on\|off` | Toggle sounds |

## Requirements

- **Minecraft:** 1.21.11
- **Loader:** Fabric Loader 0.19.5 or newer
- **Dependency:** Fabric API 0.141.7+1.21.11 (or a compatible 1.21.11 build)
- **Java:** 21 or newer

## Install

1. Install Fabric Loader for Minecraft 1.21.11.
2. Put Fabric API in your `mods/` folder.
3. Put `vellum-1.0.0.jar` in your `mods/` folder.
4. Launch the game and press `V`.

Vellum stores its data in `config/vellum/discoveries.json` and `config/vellum/config.json`.

## Status

This is the first release, version **1.0.0**. The jar builds cleanly and passes 39 headless tests covering layout, chapters, search, save data and item classification. Live in-game rendering, key conflicts, sound balance and live-server play have not been verified yet. Gallery images are rendered by the mod's own UI code outside the game.

## License

MIT. Bundled fonts Inter and Cinzel are licensed under the SIL Open Font License 1.1. All textures and sounds were made for this mod.
