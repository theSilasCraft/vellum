import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/**
 * Draws every GUI texture Vellum needs: parchment, leather cover, wax seal, gold foil,
 * vignette, glow, a filigree divider and a shadow. All art is generated
 * offline from deterministic noise so the mod ships no third-party images.
 *
 * <p>Run from vellum/: {@code java tools/Textures.java}</p>
 */
public final class Textures {

    private static final Path OUT = Path.of("src/main/resources/assets/vellum/textures/gui");
    private static final double TAU = Math.PI * 2;

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        Files.createDirectories(OUT);

        parchment();
        cover();
        seal();
        foil();
        vignette();
        glow();
        ornament();
        shadow();
        System.out.println("all textures written to " + OUT.toAbsolutePath());
    }

    // ------------------------------------------------------------------ parchment

    private static void parchment() throws IOException {
        int s = 512;
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(11);
        float[][] fine = noise(s, 64, 11);
        float[][] mid = noise(s, 8, 12);
        float[][] broad = noise(s, 4, 13);
        for (int y = 0; y < s; y++) {
            for (int x = 0; x < s; x++) {
                double m = (fine[y][x] - 0.5) * 10 + (mid[y][x] - 0.5) * 16 + (broad[y][x] - 0.5) * 12;
                int r = clamp((int) (239 + m));
                int g = clamp((int) (225 + m * 0.95));
                int b = clamp((int) (194 + m * 0.8));
                img.setRGB(x, y, 0xFF000000 | (r << 16) | (g << 8) | b);
            }
        }

        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // Fibres: short strands, drawn nine times so the tile stays seamless.
        for (int i = 0; i < 900; i++) {
            int x = random.nextInt(s);
            int y = random.nextInt(s);
            int len = 3 + random.nextInt(18);
            boolean along = random.nextBoolean();
            int alpha = 8 + random.nextInt(14);
            g.setColor(new Color(150, 124, 84, alpha));
            g.setStroke(new BasicStroke(0.7f + random.nextFloat() * 0.6f));
            for (int ox = -s; ox <= s; ox += s) {
                for (int oy = -s; oy <= s; oy += s) {
                    if (along) {
                        g.drawLine(x + ox, y + oy, x + ox + len, y + oy + random.nextInt(2) - 1);
                    } else {
                        g.drawLine(x + ox, y + oy, x + ox + random.nextInt(2) - 1, y + oy + len);
                    }
                }
            }
        }
        // Tea stains: soft radial blooms.
        for (int i = 0; i < 7; i++) {
            float cx = 40 + random.nextFloat() * (s - 80);
            float cy = 40 + random.nextFloat() * (s - 80);
            float radius = 18 + random.nextFloat() * 46;
            float alpha = 0.05f + random.nextFloat() * 0.06f;
            for (int ox = -s; ox <= s; ox += s) {
                for (int oy = -s; oy <= s; oy += s) {
                    RadialGradientPaint paint = new RadialGradientPaint(
                            new Point((int) (cx + ox), (int) (cy + oy)), radius,
                            new float[]{0f, 0.62f, 1f},
                            new Color[]{new Color(150, 108, 52, (int) (255 * alpha)),
                                    new Color(150, 108, 52, (int) (255 * alpha * 0.55f)),
                                    new Color(150, 108, 52, 0)});
                    g.setPaint(paint);
                    g.fill(new Ellipse2D.Float(cx + ox - radius, cy + oy - radius, radius * 2, radius * 2));
                }
            }
        }
        g.dispose();
        write(img, "parchment.png");
    }

    // ------------------------------------------------------------------ cover

    private static void cover() throws IOException {
        int w = 512;
        int h = 704;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(21);
        float[][] grain = noise(w, 32, 22);
        float[][] broad = noise(w, 4, 23);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double g = (grain[y % w][x] - 0.5) * 14 + (broad[y % w][x] - 0.5) * 20;
                double spine = x < 40 ? -12 * (1 - x / 40.0) : 0;
                int r = clamp((int) (74 + g + spine));
                int gg = clamp((int) (34 + g * 0.7 + spine));
                int b = clamp((int) (29 + g * 0.6 + spine));
                img.setRGB(x, y, 0xFF000000 | (r << 16) | (gg << 8) | b);
            }
        }

        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // Leather pores.
        for (int i = 0; i < 2600; i++) {
            int x = random.nextInt(w);
            int y = random.nextInt(h);
            g.setColor(new Color(random.nextBoolean() ? 20 : 140, 60, 48,
                    8 + random.nextInt(10)));
            g.fillOval(x, y, 1 + random.nextInt(3), 1 + random.nextInt(2));
        }

        // Spine band and its gold rules.
        g.setPaint(new GradientPaint(0, 0, new Color(26, 10, 9, 190), 40, 0, new Color(26, 10, 9, 0)));
        g.fillRect(0, 0, 40, h);
        g.setColor(new Color(200, 162, 74, 120));
        for (int x : new int[]{11, 19, 27}) {
            g.setStroke(new BasicStroke(1.2f));
            g.drawLine(x, 34, x, h - 34);
        }

        // Double tooled border with a shadow line under it.
        drawTooledBorder(g, 14, new Color(12, 5, 4, 120), 2.5f);
        g.setColor(new Color(200, 162, 74, 205));
        g.setStroke(new BasicStroke(2f));
        g.draw(new RoundRectangle2D.Float(14, 14, w - 29, h - 29, 8, 8));
        g.setColor(new Color(200, 162, 74, 150));
        g.setStroke(new BasicStroke(1f));
        g.draw(new RoundRectangle2D.Float(22, 22, w - 45, h - 45, 5, 5));

        // Corner fleurons.
        for (int cx : new int[]{36, w - 36}) {
            for (int cy : new int[]{36, h - 36}) {
                fleuron(g, cx, cy);
            }
        }

        // Vignette.
        RadialGradientPaint vignette = new RadialGradientPaint(
                new Point(w / 2, h / 2), Math.max(w, h) * 0.7f,
                new float[]{0.45f, 1f},
                new Color[]{new Color(0, 0, 0, 0), new Color(0, 0, 0, 120)});
        g.setPaint(vignette);
        g.fillRect(0, 0, w, h);
        // Warm key light from the top-left.
        g.setPaint(new GradientPaint(0, 0, new Color(255, 226, 190, 26), w * 0.55f, h * 0.5f,
                new Color(255, 226, 190, 0)));
        g.fillRect(0, 0, w, h);
        g.dispose();
        write(img, "cover.png");
    }

    private static void drawTooledBorder(Graphics2D g, int inset, Color color, float width) {
        g.setColor(color);
        g.setStroke(new BasicStroke(width));
        g.draw(new RoundRectangle2D.Float(inset + 3, inset + 3, 512 - inset * 2 - 6, 704 - inset * 2 - 6, 8, 8));
    }

    private static void fleuron(Graphics2D g, int cx, int cy) {
        Graphics2D c = (Graphics2D) g.create();
        c.translate(cx, cy);
        c.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        c.setColor(new Color(200, 162, 74, 190));
        c.setStroke(new BasicStroke(1.4f));
        Path2D p = new Path2D.Float();
        p.moveTo(0, -9);
        p.lineTo(4, -4);
        p.lineTo(9, 0);
        p.lineTo(4, 4);
        p.lineTo(0, 9);
        p.lineTo(-4, 4);
        p.lineTo(-9, 0);
        p.lineTo(-4, -4);
        p.closePath();
        c.draw(p);
        c.draw(new Ellipse2D.Float(-2.4f, -2.4f, 4.8f, 4.8f));
        c.dispose();
    }

    // ------------------------------------------------------------------ seal

    private static void seal() throws Exception {
        int s = 256;
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Random random = new Random(31);
        double[] phase = new double[6];
        for (int i = 0; i < phase.length; i++) {
            phase[i] = random.nextDouble() * TAU;
        }
        Path2D blob = new Path2D.Float();
        for (int i = 0; i <= 360; i += 4) {
            double a = Math.toRadians(i);
            double r = 86 + 5 * Math.sin(a * 3 + phase[0]) + 3.4 * Math.sin(a * 5 + phase[1])
                    + 2.2 * Math.sin(a * 9 + phase[2]);
            double x = 128 + Math.cos(a) * r;
            double y = 128 + Math.sin(a) * r;
            if (i == 0) blob.moveTo(x, y); else blob.lineTo(x, y);
        }
        blob.closePath();

        // Drips at the rim.
        Area wax = new Area(blob);
        for (int i = 0; i < 5; i++) {
            double a = random.nextDouble() * TAU;
            double d = 78 + random.nextDouble() * 14;
            double rr = 7 + random.nextDouble() * 9;
            wax.add(new Area(new Ellipse2D.Double(128 + Math.cos(a) * d - rr, 128 + Math.sin(a) * d - rr,
                    rr * 2, rr * 2.4)));
        }

        g.setPaint(new RadialGradientPaint(new Point(104, 96), 150,
                new float[]{0f, 0.55f, 1f},
                new Color[]{new Color(180, 58, 48), new Color(132, 30, 28), new Color(86, 18, 18)}));
        g.fill(wax);
        g.setColor(new Color(200, 162, 74, 210));
        g.setStroke(new BasicStroke(3f));
        g.draw(wax);

        // Embossed V: dark inner shadow, light top-left lip, warm fill.
        Font cinzel = Font.createFont(Font.TRUETYPE_FONT, Path.of("tools/src/Cinzel-Black.ttf").toFile())
                .deriveFont(118f);
        g.setFont(cinzel);
        FontMetrics fm = g.getFontMetrics();
        String v = "V";
        int tw = fm.stringWidth(v);
        int tx = 128 - tw / 2;
        int ty = 128 + (fm.getAscent() - fm.getDescent()) / 2 - 6;
        Shape oldClip = g.getClip();
        g.setClip(wax);
        g.setColor(new Color(58, 12, 12, 170));
        g.drawString(v, tx + 3, ty + 4);
        g.setColor(new Color(232, 168, 140, 120));
        g.drawString(v, tx - 1, ty - 2);
        g.setPaint(new LinearGradientPaint(0, ty - fm.getAscent(), 0, ty + fm.getDescent(),
                new float[]{0f, 0.5f, 1f},
                new Color[]{new Color(246, 224, 196), new Color(222, 186, 150), new Color(176, 134, 104)}));
        g.drawString(v, tx, ty);
        g.setClip(oldClip);

        // Rim light.
        g.setColor(new Color(255, 226, 200, 70));
        g.setStroke(new BasicStroke(1.4f));
        g.draw(new Ellipse2D.Float(52, 44, 152, 150));
        g.dispose();
        write(img, "seal.png");
    }

    // ------------------------------------------------------------------ foil

    private static void foil() throws IOException {
        int s = 512;
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        float[][] fine = noise(s, 128, 51);
        float[][] mid = noise(s, 16, 52);
        for (int y = 0; y < s; y++) {
            for (int x = 0; x < s; x++) {
                double sheen = 0.5 + 0.5 * Math.sin(TAU * (x + y) / s * 3);
                double n = (fine[y][x] - 0.5) * 34 + (mid[y][x] - 0.5) * 26;
                int r = clamp((int) (198 + n + sheen * 34));
                int gg = clamp((int) (160 + n + sheen * 28));
                int b = clamp((int) (74 + n * 0.8 + sheen * 18));
                img.setRGB(x, y, 0xFF000000 | (r << 16) | (gg << 8) | b);
            }
        }
        for (int i = 0; i < 420; i++) {
            Random random = new Random(100 + i);
            int x = random.nextInt(s);
            int y = random.nextInt(s);
            img.setRGB(x, y, 0xFFF8E6B8);
        }
        write(img, "foil.png");
    }

    // ------------------------------------------------------------------ overlays

    private static void vignette() throws IOException {
        int s = 256;
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        double half = s / 2.0;
        for (int y = 0; y < s; y++) {
            for (int x = 0; x < s; x++) {
                double dx = (x - half) / half;
                double dy = (y - half) / half;
                double r = Math.min(1.25, Math.sqrt(dx * dx + dy * dy) / 1.3);
                double a = smoothstep(0.32, 1.0, r);
                img.setRGB(x, y, ((int) (a * 235) << 24));
            }
        }
        write(img, "vignette.png");
    }

    private static void glow() throws IOException {
        int s = 256;
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        double half = s / 2.0;
        for (int y = 0; y < s; y++) {
            for (int x = 0; x < s; x++) {
                double dx = (x - half) / half;
                double dy = (y - half) / half;
                double r = Math.min(1.0, Math.sqrt(dx * dx + dy * dy));
                int a = (int) (Math.pow(1.0 - r, 2.6) * 255);
                img.setRGB(x, y, (a << 24) | 0x00FFFFFF);
            }
        }
        write(img, "glow.png");
    }

    private static void ornament() throws IOException {
        int w = 256;
        int h = 96;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        Path2D p = new Path2D.Float();
        p.moveTo(128, 26);
        p.lineTo(140, 48);
        p.lineTo(128, 70);
        p.lineTo(116, 48);
        p.closePath();
        for (int dir : new int[]{-1, 1}) {
            Path2D curl = new Path2D.Float();
            int startX = 128 + dir * 16;
            curl.moveTo(startX, 48);
            curl.curveTo(startX + dir * 18, 26, startX + dir * 42, 26, startX + dir * 50, 44);
            curl.curveTo(startX + dir * 56, 58, startX + dir * 40, 66, startX + dir * 32, 54);
            curl.lineTo(startX + dir * 26, 48);
            p.append(curl, false);
        }
        g.setColor(new Color(90, 62, 20, 150));
        g.setStroke(new BasicStroke(3.4f));
        g.draw(p);
        g.setColor(new Color(200, 162, 74, 235));
        g.setStroke(new BasicStroke(1.8f));
        g.draw(p);
        g.setColor(new Color(240, 214, 150, 220));
        g.setStroke(new BasicStroke(0.9f));
        g.draw(new Ellipse2D.Float(124, 44, 8, 8));
        g.dispose();
        write(img, "ornament.png");
    }

    private static void shadow() throws IOException {
        int s = 128;
        BufferedImage img = new BufferedImage(s, s, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0, 0, 0, 150));
        g.fill(new RoundRectangle2D.Float(2, 2, s - 5, s - 5, 22, 22));
        g.dispose();
        write(blur(img, 7), "shadow.png");
    }

    // ------------------------------------------------------------------ helpers

    private static void write(BufferedImage img, String name) throws IOException {
        Path path = OUT.resolve(name);
        ImageIO.write(img, "png", path.toFile());
        System.out.println("texture " + name + " " + img.getWidth() + "x" + img.getHeight()
                + " " + Files.size(path) + " bytes");
    }

    /** Seamless multi-octave value noise, each octave wrapping on the tile. */
    private static float[][] noise(int size, int cells, long seed) {
        Random random = new Random(seed);
        float[][] out = new float[size][size];
        int octaves = 3;
        double total = 0;
        for (int o = 0; o < octaves; o++) {
            int c = Math.min(cells << o, size);
            float[] lattice = new float[(c + 1) * (c + 1)];
            for (int i = 0; i < c * c; i++) {
                lattice[i] = random.nextFloat();
            }
            // Wrap the last row/column so interpolation stays seamless.
            for (int i = 0; i <= c; i++) {
                lattice[i * (c + 1) + c] = lattice[i * (c + 1)];
                lattice[c * (c + 1) + i] = lattice[i];
            }
            double amp = 1.0 / (1 << o);
            total += amp;
            for (int y = 0; y < size; y++) {
                double fy = y / (double) size * c;
                int y0 = (int) fy;
                double ty = smoothstep01(fy - y0);
                for (int x = 0; x < size; x++) {
                    double fx = x / (double) size * c;
                    int x0 = (int) fx;
                    double tx = smoothstep01(fx - x0);
                    float a = lattice[y0 * (c + 1) + x0];
                    float b = lattice[y0 * (c + 1) + x0 + 1];
                    float cc = lattice[(y0 + 1) * (c + 1) + x0];
                    float d = lattice[(y0 + 1) * (c + 1) + x0 + 1];
                    float top = (float) (a + (b - a) * tx);
                    float bot = (float) (cc + (d - cc) * tx);
                    out[y][x] += (float) ((top + (bot - top) * ty) * amp);
                }
            }
        }
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                out[y][x] /= (float) total;
            }
        }
        return out;
    }

    private static BufferedImage blur(BufferedImage src, int radius) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                long a = 0;
                int count = 0;
                for (int dy = -radius; dy <= radius; dy++) {
                    for (int dx = -radius; dx <= radius; dx++) {
                        int px = Math.max(0, Math.min(w - 1, x + dx));
                        int py = Math.max(0, Math.min(h - 1, y + dy));
                        a += (src.getRGB(px, py) >>> 24) & 0xFF;
                        count++;
                    }
                }
                out.setRGB(x, y, (int) (a / count) << 24);
            }
        }
        return out;
    }

    private static double smoothstep01(double t) {
        return t * t * (3 - 2 * t);
    }

    private static double smoothstep(double e0, double e1, double x) {
        double t = Math.max(0, Math.min(1, (x - e0) / (e1 - e0)));
        return t * t * (3 - 2 * t);
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }
}
