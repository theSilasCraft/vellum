import dev.vellum.ui.BookLayout;
import dev.vellum.ui.BookUiState;
import dev.vellum.ui.BookView;
import dev.vellum.ui.Canvas;
import dev.vellum.ui.Tex;
import dev.vellum.ui.Theme;
import dev.vellum.ui.model.BookModel;
import dev.vellum.ui.model.ChapterView;
import dev.vellum.ui.model.EntryView;
import dev.vellum.ui.model.Ledger;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;

/**
 * Offline renderer for the field guide. Draws the real {@link BookView} through an AWT canvas with
 * the shipped atlases and textures, so layout and type can be checked without launching the game.
 *
 * <p>Run from {@code vellum/} after a build: {@code java -cp build/classes/java/main
 * tools/Preview.java ~/.gradle/caches/fabric-loom/1.21.11/minecraft-client.jar}. The client jar is
 * optional; without it item icons are left blank.</p>
 */
public final class Preview {

    private static final Path ASSETS = Path.of("src/main/resources/assets/vellum");
    private static final Path OUT = Path.of("docs/PREVIEWS");
    private static final float SCALE = 3f;
    private static final int GUI_W = 480;
    private static final int GUI_H = 270;

    private static ZipFile minecraft;
    private static final Map<String, BufferedImage> ICONS = new HashMap<>();

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        Files.createDirectories(OUT);
        Path mcJar = args.length > 0 ? Path.of(args[0]) : null;
        if (mcJar != null && Files.exists(mcJar)) {
            minecraft = new ZipFile(mcJar.toFile());
        } else if (mcJar != null) {
            System.err.println("warning: Minecraft client jar not found: " + mcJar + " (item icons omitted)");
        }
        BookModel model = model();
        Ledger ledger = ledger();

        write("01-cover", model, ledger, state(s -> {
            s.open = 0f;
            s.time = 1.4f;
        }));
        write("02-spread", model, ledger, state(s -> {
            s.open = 1f;
            s.chapter = 0;
            s.time = 2.6f;
            s.hoverId = "minecraft:gold_ingot";
        }));
        write("03-detail", model, ledger, state(s -> {
            s.open = 1f;
            s.chapter = 0;
            s.selectedId = "minecraft:diamond";
            s.detail = 1f;
            s.time = 2.2f;
        }));
        write("04-detail-unrecorded", model, ledger, state(s -> {
            s.open = 1f;
            s.chapter = 5;
            s.selectedId = "minecraft:echo_shard";
            s.detail = 1f;
            s.time = 1.8f;
        }));
        write("05-search", model, ledger, state(s -> {
            s.open = 1f;
            s.chapter = 0;
            s.search = "di";
            s.searchFocused = true;
            s.time = 1.1f;
        }));
        write("06-chapter-arcana", model, ledger, state(s -> {
            s.open = 1f;
            s.chapter = 5;
            s.time = 3.1f;
            s.hoverId = "minecraft:amethyst_shard";
        }));
        write("07-small-window", 320, 180, 4f, model, ledger, state(s -> {
            s.open = 1f;
            s.chapter = 0;
            s.selectedId = "minecraft:diamond";
            s.detail = 1f;
            s.time = 2.2f;
        }));
        if (minecraft != null) {
            minecraft.close();
        }
        System.out.println("previews written to " + OUT.toAbsolutePath());
    }

    private static BookUiState state(java.util.function.Consumer<BookUiState> setup) {
        BookUiState state = new BookUiState();
        setup.accept(state);
        return state;
    }

    private static void write(String name, BookModel model, Ledger ledger, BookUiState state) throws Exception {
        write(name, GUI_W, GUI_H, SCALE, model, ledger, state);
    }

    private static void write(String name, int width, int height, float scale,
                              BookModel model, Ledger ledger, BookUiState state) throws Exception {
        BufferedImage image = new BufferedImage((int) (width * scale), (int) (height * scale),
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.scale(scale, scale);
        BookLayout layout = new BookLayout(width, height);
        BookView.render(new PreviewCanvas(graphics), layout, model, ledger, state);
        graphics.dispose();
        ImageIO.write(image, "png", OUT.resolve(name + ".png").toFile());
        System.out.println("wrote " + name + ".png");
    }

    // ------------------------------------------------------------------ preview data

    private static BookModel model() {
        List<ChapterView> chapters = new ArrayList<>();
        String[][] data = {
                {"I", "Ores & Metals", "what the deep gives", "minecraft:coal:Coal", "minecraft:raw_iron:Raw Iron",
                        "minecraft:iron_ingot:Iron Ingot", "minecraft:gold_ingot:Gold Ingot",
                        "minecraft:copper_ingot:Copper Ingot", "minecraft:raw_gold:Raw Gold",
                        "minecraft:redstone:Redstone", "minecraft:diamond:Diamond", "minecraft:emerald:Emerald",
                        "minecraft:lapis_lazuli:Lapis Lazuli", "minecraft:netherite_scrap:Netherite Scrap",
                        "minecraft:quartz:Nether Quartz", "minecraft:iron_nugget:Iron Nugget",
                        "minecraft:gold_nugget:Gold Nugget", "minecraft:amethyst_shard:Amethyst Shard",
                        "minecraft:raw_copper:Raw Copper", "minecraft:iron_ore:Iron Ore",
                        "minecraft:gold_ore:Gold Ore", "minecraft:diamond_ore:Diamond Ore",
                        "minecraft:emerald_ore:Emerald Ore", "minecraft:coal_ore:Coal Ore",
                        "minecraft:deepslate_iron_ore:Deepslate Iron Ore", "minecraft:ancient_debris:Ancient Debris"},
                {"II", "Stone & Earth", "the bones of the world", "minecraft:stone:Stone",
                        "minecraft:cobblestone:Cobblestone", "minecraft:deepslate:Deepslate",
                        "minecraft:granite:Granite", "minecraft:diorite:Diorite", "minecraft:andesite:Andesite",
                        "minecraft:tuff:Tuff", "minecraft:calcite:Calcite", "minecraft:dirt:Dirt",
                        "minecraft:grass_block:Grass Block", "minecraft:sand:Sand", "minecraft:gravel:Gravel",
                        "minecraft:clay:Clay", "minecraft:obsidian:Obsidian", "minecraft:glass:Glass",
                        "minecraft:terracotta:Terracotta", "minecraft:sandstone:Sandstone",
                        "minecraft:bricks:Bricks", "minecraft:stone_bricks:Stone Bricks",
                        "minecraft:mossy_cobblestone:Mossy Cobblestone", "minecraft:basalt:Basalt"},
                {"III", "Wood & Craft", "grown and shaped", "minecraft:oak_planks:Oak Planks",
                        "minecraft:oak_log:Oak Log", "minecraft:birch_log:Birch Log",
                        "minecraft:spruce_planks:Spruce Planks", "minecraft:stick:Stick",
                        "minecraft:crafting_table:Crafting Table", "minecraft:chest:Chest",
                        "minecraft:barrel:Barrel", "minecraft:ladder:Ladder", "minecraft:torch:Torch",
                        "minecraft:bookshelf:Bookshelf", "minecraft:lectern:Lectern",
                        "minecraft:scaffolding:Scaffolding", "minecraft:charcoal:Charcoal",
                        "minecraft:paper:Paper", "minecraft:campfire:Campfire"},
                {"IV", "Flora", "green and patient", "minecraft:wheat:Wheat",
                        "minecraft:wheat_seeds:Wheat Seeds", "minecraft:carrot:Carrot",
                        "minecraft:potato:Potato", "minecraft:beetroot:Beetroot",
                        "minecraft:sugar_cane:Sugar Cane", "minecraft:poppy:Poppy",
                        "minecraft:dandelion:Dandelion", "minecraft:oak_sapling:Oak Sapling",
                        "minecraft:oak_leaves:Oak Leaves", "minecraft:bamboo:Bamboo",
                        "minecraft:cactus:Cactus", "minecraft:kelp:Kelp", "minecraft:sea_pickle:Sea Pickle",
                        "minecraft:big_dripleaf:Big Dripleaf", "minecraft:glow_berries:Glow Berries",
                        "minecraft:sweet_berries:Sweet Berries", "minecraft:brown_mushroom:Brown Mushroom"},
                {"V", "Fauna & Provisions", "what walks and feeds", "minecraft:apple:Apple",
                        "minecraft:bread:Bread", "minecraft:cooked_beef:Steak",
                        "minecraft:porkchop:Porkchop", "minecraft:chicken:Chicken",
                        "minecraft:mutton:Mutton", "minecraft:cod:Cod", "minecraft:salmon:Salmon",
                        "minecraft:leather:Leather", "minecraft:feather:Feather",
                        "minecraft:white_wool:White Wool", "minecraft:bone:Bone",
                        "minecraft:egg:Egg", "minecraft:honey_bottle:Honey Bottle",
                        "minecraft:cake:Cake", "minecraft:cookie:Cookie"},
                {"VI", "Arcana", "light, glyphs and dust", "minecraft:book:Book",
                        "minecraft:enchanted_book:Enchanted Book", "minecraft:ender_pearl:Ender Pearl",
                        "minecraft:ender_eye:Eye of Ender", "minecraft:blaze_powder:Blaze Powder",
                        "minecraft:brewing_stand:Brewing Stand", "minecraft:glass_bottle:Glass Bottle",
                        "minecraft:experience_bottle:Bottle o' Enchanting", "minecraft:sculk:Sculk",
                        "minecraft:sculk_sensor:Sculk Sensor", "minecraft:echo_shard:Echo Shard",
                        "minecraft:glowstone_dust:Glowstone Dust", "minecraft:spyglass:Spyglass",
                        "minecraft:compass:Compass", "minecraft:clock:Clock"},
                {"VII", "The Nether", "heat and ash", "minecraft:netherrack:Netherrack",
                        "minecraft:blaze_rod:Blaze Rod", "minecraft:soul_sand:Soul Sand",
                        "minecraft:glowstone:Glowstone", "minecraft:magma_block:Magma Block",
                        "minecraft:crimson_planks:Crimson Planks", "minecraft:warped_stem:Warped Stem",
                        "minecraft:shroomlight:Shroomlight", "minecraft:gilded_blackstone:Gilded Blackstone"},
                {"VIII", "The End", "beyond the void", "minecraft:end_stone:End Stone",
                        "minecraft:purpur_block:Purpur Block", "minecraft:chorus_fruit:Chorus Fruit",
                        "minecraft:shulker_shell:Shulker Shell", "minecraft:dragon_breath:Dragon's Breath",
                        "minecraft:elytra:Elytra", "minecraft:end_crystal:End Crystal"},
                {"IX", "Relics & Rarities", "rare beyond reason", "minecraft:nether_star:Nether Star",
                        "minecraft:totem_of_undying:Totem of Undying", "minecraft:trident:Trident",
                        "minecraft:heart_of_the_sea:Heart of the Sea", "minecraft:dragon_egg:Dragon Egg",
                        "minecraft:beacon:Beacon", "minecraft:conduit:Conduit",
                        "minecraft:music_disc_cat:Music Disc", "minecraft:enchanted_golden_apple:Enchanted Golden Apple"},
                {"X", "Curios & Oddities", "everything else", "minecraft:bucket:Bucket",
                        "minecraft:water_bucket:Water Bucket", "minecraft:shears:Shears",
                        "minecraft:flint_and_steel:Flint and Steel", "minecraft:name_tag:Name Tag",
                        "minecraft:saddle:Saddle", "minecraft:lead:Lead", "minecraft:minecart:Minecart"}
        };
        int chapterIndex = 0;
        for (String[] row : data) {
            List<EntryView> entries = new ArrayList<>();
            for (int i = 3; i < row.length; i++) {
                String[] parts = row[i].split(":", 3);
                String id = parts[0] + ":" + parts[1];
                int tier = id.equals("minecraft:diamond") || id.equals("minecraft:emerald")
                        || id.equals("minecraft:nether_star") || id.equals("minecraft:elytra")
                        || id.equals("minecraft:enchanted_golden_apple") ? 2
                        : id.equals("minecraft:amethyst_shard") || id.equals("minecraft:echo_shard") ? 1 : 0;
                entries.add(new EntryView(id, parts[2], tier, chapterIndex, 64));
            }
            chapters.add(new ChapterView(chapterIndex, row[0], row[1], row[2], entries));
            chapterIndex++;
        }
        return new BookModel(chapters);
    }

    private static Ledger ledger() {
        Map<String, long[]> found = new LinkedHashMap<>();
        String[] ids = {
                "minecraft:coal", "minecraft:raw_iron", "minecraft:iron_ingot", "minecraft:gold_ingot",
                "minecraft:copper_ingot", "minecraft:redstone", "minecraft:diamond", "minecraft:emerald",
                "minecraft:lapis_lazuli", "minecraft:iron_nugget", "minecraft:amethyst_shard",
                "minecraft:stone", "minecraft:cobblestone", "minecraft:deepslate", "minecraft:granite",
                "minecraft:diorite", "minecraft:andesite", "minecraft:dirt", "minecraft:sand",
                "minecraft:gravel", "minecraft:clay", "minecraft:obsidian", "minecraft:glass",
                "minecraft:oak_planks", "minecraft:oak_log", "minecraft:birch_log", "minecraft:stick",
                "minecraft:crafting_table", "minecraft:chest", "minecraft:torch", "minecraft:paper",
                "minecraft:wheat", "minecraft:wheat_seeds", "minecraft:carrot", "minecraft:potato",
                "minecraft:poppy", "minecraft:dandelion", "minecraft:oak_sapling", "minecraft:oak_leaves",
                "minecraft:apple", "minecraft:bread", "minecraft:cooked_beef", "minecraft:leather",
                "minecraft:feather", "minecraft:white_wool", "minecraft:bone", "minecraft:book",
                "minecraft:ender_pearl", "minecraft:blaze_powder", "minecraft:glass_bottle",
                "minecraft:netherrack", "minecraft:soul_sand", "minecraft:glowstone",
                "minecraft:end_stone", "minecraft:chorus_fruit", "minecraft:nether_star",
                "minecraft:totem_of_undying", "minecraft:bucket", "minecraft:shears", "minecraft:saddle"
        };
        long base = 1_700_000_000_000L;
        for (int i = 0; i < ids.length; i++) {
            found.put(ids[i], new long[]{base + i * 86_400_000L, 1 + (i * 7) % 40});
        }
        found.put("minecraft:amethyst_shard", new long[]{base + 30L * 86_400_000L, 12});
        return new Ledger() {
            @Override
            public boolean isRecorded(String id) {
                return found.containsKey(id);
            }

            @Override
            public boolean isBookmarked(String id) {
                return id.equals("minecraft:diamond") || id.equals("minecraft:echo_shard")
                        || id.equals("minecraft:bread");
            }

            @Override
            public int seen(String id) {
                long[] v = found.get(id);
                return v == null ? 0 : (int) v[1];
            }

            @Override
            public long firstSeen(String id) {
                long[] v = found.get(id);
                return v == null ? 0L : v[0];
            }
        };
    }

    // ------------------------------------------------------------------ canvas

    private static final class PreviewCanvas implements Canvas {
        private final Graphics2D g;
        private final Deque<AffineTransform> stack = new ArrayDeque<>();
        private final Map<String, BufferedImage> textures = new HashMap<>();
        private final Map<String, Font> fonts = new HashMap<>();

        PreviewCanvas(Graphics2D g) {
            this.g = g;
        }

        @Override
        public int width() {
            return GUI_W;
        }

        @Override
        public int height() {
            return GUI_H;
        }

        @Override
        public void fill(float x1, float y1, float x2, float y2, int argb) {
            g.setColor(new Color(argb, true));
            g.fillRect(Math.round(x1), Math.round(y1), Math.round(x2 - x1), Math.round(y2 - y1));
        }

        @Override
        public void gradient(float x1, float y1, float x2, float y2, int top, int bottom) {
            java.awt.GradientPaint paint = new java.awt.GradientPaint(x1, y1, new Color(top, true),
                    x1, y2, new Color(bottom, true));
            g.setPaint(paint);
            g.fillRect(Math.round(x1), Math.round(y1), Math.round(x2 - x1), Math.round(y2 - y1));
        }

        @Override
        public void texture(Tex tex, float x, float y, float w, float h, int tint) {
            BufferedImage image = texture(tex.id());
            if (image == null) {
                return;
            }
            draw(image, x, y, w, h, tint, false);
        }

        @Override
        public void region(Tex tex, float x, float y, float w, float h, float u, float v,
                           float regionW, float regionH, int tint) {
            BufferedImage image = texture(tex.id());
            if (image == null) {
                return;
            }
            int su = Math.max(0, Math.round(u));
            int sv = Math.max(0, Math.round(v));
            int sw = Math.min(image.getWidth() - su, Math.round(regionW));
            int sh = Math.min(image.getHeight() - sv, Math.round(regionH));
            if (sw <= 0 || sh <= 0) {
                return;
            }
            draw(image.getSubimage(su, sv, sw, sh), x, y, w, h, tint, false);
        }

        private void draw(BufferedImage source, float x, float y, float w, float h, int tint, boolean crisp) {
            int dw = Math.max(1, Math.round(w));
            int dh = Math.max(1, Math.round(h));
            // Halve repeatedly before the final step: one bilinear pass at 6x drops thin strokes.
            BufferedImage current = source;
            if (!crisp) {
                while (current.getWidth() / 2 >= dw && current.getHeight() / 2 >= dh
                        && current.getWidth() > 2 && current.getHeight() > 2) {
                    BufferedImage half = new BufferedImage(current.getWidth() / 2, current.getHeight() / 2,
                            BufferedImage.TYPE_INT_ARGB);
                    Graphics2D hg = half.createGraphics();
                    hg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    hg.drawImage(current, 0, 0, half.getWidth(), half.getHeight(), null);
                    hg.dispose();
                    current = half;
                }
            }
            BufferedImage scaled = new BufferedImage(dw, dh, BufferedImage.TYPE_INT_ARGB);
            Graphics2D sg = scaled.createGraphics();
            sg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, crisp
                    ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
                    : RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            sg.drawImage(current, 0, 0, dw, dh, null);
            if ((tint & 0x00FFFFFF) != 0x00FFFFFF) {
                sg.setComposite(AlphaComposite.SrcIn);
                sg.setColor(new Color(tint & 0x00FFFFFF));
                sg.fillRect(0, 0, dw, dh);
            }
            sg.dispose();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, ((tint >>> 24) & 0xFF) / 255f));
            g.drawImage(scaled, Math.round(x), Math.round(y), null);
            g.setComposite(AlphaComposite.SrcOver);
        }

        @Override
        public void text(String text, float x, float baseline, float size, int color, int style, float tracking) {
            Font font = font(style);
            if (font == null || text == null) {
                return;
            }
            float scale = size / font.size;
            float pen = x;
            int cellPx = Math.max(1, Math.round(font.cell * scale));
            for (int i = 0; i < text.length(); i++) {
                char ch = text.charAt(i);
                Glyph glyph = font.glyphs.get(ch);
                if (glyph == null || ch == ' ') {
                    pen += font.advance(ch) * scale + tracking;
                    continue;
                }
                float gx = pen - font.pad * scale;
                float gy = baseline - (font.pad + font.ascent) * scale;
                float u = glyph.col * (float) font.cell;
                float v = glyph.row * (float) font.cell;
                region(new Tex("vellum:textures/font/" + font.name + ".png", font.atlas,
                                font.atlas), gx, gy, cellPx, cellPx, u, v, font.cell, font.cell, color);
                pen += font.advance(ch) * scale + tracking;
            }
        }

        @Override
        public float textWidth(String text, float size, int style, float tracking) {
            Font font = font(style);
            if (font == null || text == null) {
                return 0f;
            }
            float scale = size / font.size;
            float total = 0f;
            for (int i = 0; i < text.length(); i++) {
                total += font.advance(text.charAt(i)) * scale;
                if (i < text.length() - 1) {
                    total += tracking;
                }
            }
            return total;
        }

        @Override
        public void item(String itemId, float x, float y, float size) {
            BufferedImage icon = icon(itemId);
            if (icon == null) {
                fill(x, y, x + size, y + size, 0x22000000);
                return;
            }
            draw(icon, x, y, size, size, 0xFFFFFFFF, true);
        }

        @Override
        public void push() {
            stack.push(g.getTransform());
        }

        @Override
        public void pop() {
            if (!stack.isEmpty()) {
                g.setTransform(stack.pop());
            }
        }

        @Override
        public void translate(float x, float y) {
            g.translate(x, y);
        }

        @Override
        public void scale(float sx, float sy) {
            g.scale(sx, sy);
        }

        @Override
        public void scissor(float x, float y, float w, float h) {
            java.awt.Shape old = g.getClip();
            java.awt.Rectangle rect = new java.awt.Rectangle(Math.round(x), Math.round(y),
                    Math.round(w), Math.round(h));
            g.clip(old == null ? rect : old.getBounds().intersection(rect));
        }

        @Override
        public void resetScissor() {
            g.setClip(null);
        }

        private BufferedImage texture(String id) {
            return textures.computeIfAbsent(id, key -> {
                String path = key.substring(key.indexOf(':') + 1);
                try {
                    return ImageIO.read(ASSETS.resolve(path).toFile());
                } catch (Exception e) {
                    System.out.println("missing texture " + path);
                    return null;
                }
            });
        }

        private BufferedImage icon(String itemId) {
            return ICONS.computeIfAbsent(itemId, key -> {
                String path = key.substring(key.indexOf(':') + 1);
                String[] folders = {"item", "block"};
                for (String folder : folders) {
                    BufferedImage found = fromJar("assets/minecraft/textures/" + folder + "/" + path + ".png");
                    if (found != null) {
                        return found;
                    }
                }
                System.out.println("no icon for " + itemId);
                return null;
            });
        }

        private BufferedImage fromJar(String entry) {
            if (minecraft == null) {
                return null;
            }
            try (var stream = minecraft.getInputStream(minecraft.getEntry(entry))) {
                return ImageIO.read(stream);
            } catch (Exception e) {
                return null;
            }
        }

        private Font font(int style) {
            String name = switch (style) {
                case Theme.STYLE_DISPLAY -> "cinzel_black";
                case Theme.STYLE_TITLE -> "inter_semibold";
                case Theme.STYLE_MEDIUM -> "inter_medium";
                default -> "inter_regular";
            };
            return fonts.computeIfAbsent(name, this::loadFont);
        }

        private Font loadFont(String name) {
            try {
                Path json = ASSETS.resolve("font/" + name + ".json");
                String text = Files.readString(json, StandardCharsets.UTF_8);
                int atlas = intField(text, "atlasSize");
                int cell = intField(text, "cell");
                float size = floatField(text, "size");
                float ascent = floatField(text, "ascent");
                float descent = floatField(text, "descent");
                float pad = floatField(text, "pad");
                float digit = floatField(text, "digitAdvance");
                Map<Character, Glyph> glyphs = new HashMap<>();
                Matcher m = GLYPH.matcher(text);
                while (m.find()) {
                    String key = m.group(1).replace("\\\"", "\"").replace("\\\\", "\\");
                    if (key.isEmpty()) {
                        continue;
                    }
                    glyphs.put(key.charAt(0), new Glyph(Integer.parseInt(m.group(2)),
                            Integer.parseInt(m.group(3)), Float.parseFloat(m.group(4))));
                }
                BufferedImage sheet = ImageIO.read(ASSETS.resolve("textures/font/" + name + ".png").toFile());
                textures.put("vellum:textures/font/" + name + ".png", sheet);
                return new Font(name, atlas, cell, size, ascent, descent, pad, digit, glyphs);
            } catch (Exception e) {
                System.out.println("font load failed " + name + ": " + e);
                return null;
            }
        }

        private static int intField(String text, String key) {
            return Integer.parseInt(field(text, key));
        }

        private static float floatField(String text, String key) {
            return Float.parseFloat(field(text, key));
        }

        private static String field(String text, String key) {
            Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*(-?[0-9.]+)").matcher(text);
            if (!m.find()) {
                throw new IllegalStateException("missing " + key);
            }
            return m.group(1);
        }
    }

    private static final Pattern GLYPH = Pattern.compile(
            "\"((?:[^\"\\\\]|\\\\.)*)\"\\s*:\\s*\\{\\s*\"col\"\\s*:\\s*(-?\\d+)\\s*,\\s*\"row\"\\s*:\\s*(-?\\d+)\\s*,"
                    + "\\s*\"advance\"\\s*:\\s*(-?[0-9.]+)\\s*\\}");

    private record Glyph(int col, int row, float advance) {
    }

    private record Font(String name, int atlas, int cell, float size, float ascent, float descent, float pad,
                        float digit, Map<Character, Glyph> glyphs) {
        float advance(char c) {
            Glyph glyph = glyphs.get(c);
            if (glyph == null) {
                return size * 0.5f;
            }
            return dot(c) && digit > 0 ? digit : glyph.advance();
        }

        private static boolean dot(char c) {
            return c >= '0' && c <= '9';
        }
    }
}
