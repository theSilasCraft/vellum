# Vellum — design notes

## Why a ledger

The brief was "cool-looking UIs" for 1.21.11. A UI needs content that belongs to the player and
grows. A recipe browser is the obvious choice, but **1.21.11 does not sync full recipe data to
clients** (only recipe displays, and server-defined ones at that), so a recipe UI would be
unreliable on servers. A discovery ledger has no such dependency: it only needs the item registry
and the contents of the player's own inventory. It also gives the UI a reason to be a book.

## The object

A vellum is the fine parchment a scribe writes a final copy onto. The mod is a book that keeps
the final copy of everything you have touched: a leather-bound field guide with wax seals, gold
tooling, ribbons and page numbers. Ten chapters, fixed order, one entry per item id.

Chapter assignment is pure text rules (`catalog/Classifier`):

1. explicit relic list and rarity-gated smithing templates → *Relics & Rarities*
2. Nether/End subject words beat material words (`ancient_debris` is Nether, not ore)
3. then material rules (ores, ingots, planks, flora, fauna, stone...)
4. everything unmatched, including modded items, lands in *Curios & Oddities*

The classifier is unit tested, because a mistake there would be visible and wrong.

## Architecture

The shared book logic lives in `src/shared/java` and is game-free and Java-8 compatible. Each
Minecraft version family has a game-facing platform under `versions/platform-*` that supplies the
canvas, screen, font loading, sounds, HUD hooks, command registration and bootstrap; everything
else is shared. The root project builds 1.21.11 from `src/shared/java` and
`versions/platform-12111/java`. Every other version is a standalone build in `versions/mc-<mc>/`
that applies `gradle/version-project.gradle` and points at its platform through `platform_dir`.

There are 21 platform folders because the game API changes between releases: Yarn versus Mojang
mappings, immediate-mode GL versus MatrixStack versus PoseStack versus GuiGraphics, and different
input callbacks. Legacy Fabric 1.9.4–1.12.2 uses Legacy Fabric API; 1.13.2 has no API mod and uses
mixins for HUD, tick, key handling and saving. A few older platforms use small mixins for HUD or
tick hooks. `docs/VERSIONS.md` has the full 48-version table.

```
Vellum (ClientModInitializer)
├── command/       /vellum ... (1.19+ client command API)
├── data/          DiscoveryStore (JSON, atomic background writes) + pure codec
├── catalog/       Chapter, Classifier, Catalog (registry → BookModel)
└── ui/
    ├── model/     BookModel, ChapterView, EntryView, Ledger  (no game types)
    ├── Canvas     drawing surface interface
    ├── GuiCanvas  GuiGraphics implementation, item rendering, glyph text
    ├── BookView   all painting: cover, pages, chapters, grid, detail, footer
    ├── BookLayout pure geometry, tested at six window sizes
    ├── BookScreen Screen: input, animation, hit testing
    ├── Toast      HUD receipt
    └── Theme/Ease/Tex/Fonts/GlyphFont/TextPainter
```

`BookView` only talks to `Canvas`, never to the game's graphics class. That is what makes the AWT
preview possible: the same painting code, the same layout, the same atlases, checked outside the
game. On 1.21.11 the canvas sits on `GuiGraphics` and draws through the version's standard GUI
pipeline.

## Rendering

- Everything is 2D quads and glyph blits through the version's standard GUI pipeline
  (`RenderPipelines.GUI_TEXTURED` on 1.21.11; `GuiGraphics`, PoseStack/GuiComponent, MatrixStack
  or immediate-mode GL helpers on older versions). No shaders, no custom pipelines, no
  framebuffers. That keeps it compatible with Sodium/Iris-era render stacks.
- The book is proportioned from the window: `bookH = clamp(0.88h, 210, 430)`, width 1.47×, pages
  split around a 1.4% gutter. Layout was tuned at 320×180 up to 1146×480 GUI units.
- Depth comes from stacked translucent fills (shadow, gutter falloff made of ten strips, page top
  highlight), because `fillGradient` is vertical only.
- The cover opens by squashing horizontally around the spine while the spread grows from 94% to
  100% behind it; a light paper swipe masks chapter changes. All easing is exponential approach,
  so animations are frame-rate independent.
- No texture is loaded by hand: `Identifier`s go to the game's texture manager, so resource
  reloads, pack overrides and GUI scale are handled for free.

## Type

The vanilla bitmap font is 8 px and shows every letter as a block at 4× GUI scale, so Vellum ships
its own atlases:

| atlas | bake | cell | atlas | use |
| --- | --- | --- | --- | --- |
| inter_regular | 88 px | 128 | 1536² | body |
| inter_medium | 88 px | 128 | 1536² | subtitles, counters |
| inter_semibold | 88 px | 128 | 1536² | headings, names |
| cinzel_black | 168 px | 256 | 2048² | titles, numerals |

The bake has a hard rule: `ascent + descent + 2 × pad ≤ cell`. The first Cinzel bake (240 px in a
256 cell) broke it, glyphs bled into the neighbouring cells and the preview caught it immediately.
`FontForge` now shrinks the size until it fits and fails the build otherwise.

Digits use a fixed tabular advance so counters like `60 / 142` and `11 / 23` do not jitter.

## Sound

Eight sounds, synthesized from oscillators and filtered noise (no samples):
page turn, book open, book close, discovery chime, wax seal press, hover tick, click, bookmark
slide. Averages are short (60 ms to 1 s) and quiet; anything triggered on hover is capped at low
volume.

## Persistence

The game config folder holds vellum/discoveries.json:

```json
{ "version": 1,
  "entries": { "minecraft:diamond": { "first": 1700000000000, "seen": 7 } },
  "bookmarks": ["minecraft:diamond"] }
```

A snapshot is serialized on the caller thread and written in order on one daemon thread, then
swapped in atomically. A blocking flush queues its snapshot behind earlier writes, so the newest
state always lands last. Each write uses its own temp file and a lock, so an interrupted flush
cannot collide with the write already in flight. A corrupt file reads as an empty ledger, never a
crash. A scan that finds
nothing new marks nothing dirty, so the disk stays quiet while the player stands still.

## Verification

- `./gradlew test` — the shared suite runs in the root project: 39 tests covering layout at six
  resolutions including 320x180 and 360x200, chapter hit testing, detail-card and chip
  containment, the footer hint and hover guards, scrolling bounds, the classifier, the survival
  filter, the JSON codec, search and chapter counts, scan tracking, the store's write loop, flush
  ordering and interrupted-flush behaviour, and the production save path.
- `./gradlew build` — compiles and remaps the root 1.21.11 jar against Mojang mappings. It targets
  Java 21 and uses Fabric Loader 0.19.5 or newer and Fabric API 0.141.7+1.21.11. The other 47
  version builds run the same shared sources with their own platform (`./gradlew -p
  versions/mc-<mc> build`), from Legacy Fabric 1.9.4 through Fabric 1.21.10.
- `tools/Preview.java` — seven rendered states checked by eye: cover, spread, detail (recorded and
  not), search, a later chapter, and the 320x180 small window.
- `tools/collect-dist.sh` verifies all 48 jars in `dist/` and writes `dist/manifest.json`,
  including mod identity, exact Minecraft version, client entrypoint, class-file Java level,
  loader floor, API dependency, assets, licences and mixin configuration where used.
- The catalog hides technical and creative-only items (spawn eggs, barriers, command blocks,
  vaults, infested blocks), so 100% is reachable in survival.
- Not verified on any version: actual in-game rendering, input handling, mixin/event hooks at
  runtime, keybind conflicts, sound levels in a real mix, and behaviour against a live server.
  Those need a Minecraft account and a display, which this environment does not have.
