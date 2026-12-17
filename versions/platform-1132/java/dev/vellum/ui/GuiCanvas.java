package dev.vellum.ui;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.registry.Registry;
import org.lwjgl.opengl.GL11;

import java.util.HashMap;
import java.util.Map;

/** {@link Canvas} on top of the 1.13.2 immediate-mode GUI renderer. */
public final class GuiCanvas extends DrawableHelper implements Canvas {

    private final MinecraftClient client;
    private final int width;
    private final int height;

    public GuiCanvas(MinecraftClient client, int width, int height) {
        this.client = client;
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
    }

    /** Canvas sized to the scaled HUD window, for the discovery toast. */
    public GuiCanvas(MinecraftClient client) {
        this(client, client.field_19944.method_18321(), client.field_19944.method_18322());
    }

    @Override
    public int width() {
        return width;
    }

    @Override
    public int height() {
        return height;
    }

    @Override
    public void fill(float x1, float y1, float x2, float y2, int argb) {
        float ax = Math.min(x1, x2);
        float ay = Math.min(y1, y2);
        float bx = Math.max(x1, x2);
        float by = Math.max(y1, y2);
        if (bx - ax < 0.5f || by - ay < 0.5f) {
            return;
        }
        DrawableHelper.fill(Math.round(ax), Math.round(ay), Math.round(bx), Math.round(by), argb);
    }

    @Override
    public void gradient(float x1, float y1, float x2, float y2, int top, int bottom) {
        float ax = Math.min(x1, x2);
        float ay = Math.min(y1, y2);
        float bx = Math.max(x1, x2);
        float by = Math.max(y1, y2);
        if (bx - ax < 0.5f || by - ay < 0.5f) {
            return;
        }
        fillGradient(Math.round(ax), Math.round(ay), Math.round(bx), Math.round(by), top, bottom);
    }

    @Override
    public void texture(Tex tex, float x, float y, float w, float h, int tint) {
        if (w < 1f || h < 1f) {
            return;
        }
        int ww = Math.max(1, Math.round(w));
        int hh = Math.max(1, Math.round(h));
        blit(tex, Math.round(x), Math.round(y), 0f, 0f, ww, hh, tex.w(), tex.h(), tint);
    }

    @Override
    public void region(Tex tex, float x, float y, float w, float h, float u, float v,
                       float regionW, float regionH, int tint) {
        if (w < 1f || h < 1f) {
            return;
        }
        int ww = Math.max(1, Math.round(w));
        int hh = Math.max(1, Math.round(h));
        blit(tex, Math.round(x), Math.round(y), u, v, Math.max(1, Math.round(regionW)),
                Math.max(1, Math.round(regionH)), ww, hh, tint);
    }

    private void blit(Tex tex, int x, int y, float u, float v, int regionW, int regionH,
                      int drawW, int drawH, int tint) {
        client.getTextureManager().bindTexture(new Identifier(tex.id()));
        GlStateManager.enableTexture();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        applyTint(tint);
        DrawableHelper.drawTexture(x, y, u, v, regionW, regionH, drawW, drawH, tex.w(), tex.h());
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static void applyTint(int argb) {
        float a = ((argb >>> 24) & 0xFF) / 255f;
        float r = ((argb >>> 16) & 0xFF) / 255f;
        float g = ((argb >>> 8) & 0xFF) / 255f;
        float b = (argb & 0xFF) / 255f;
        GlStateManager.color(r, g, b, a);
    }

    @Override
    public void text(String text, float x, float baseline, float size, int color, int style, float tracking) {
        if (text == null || text.isEmpty()) {
            return;
        }
        if (Fonts.ready()) {
            TextPainter.draw(this, style, text, x, baseline, size, color, tracking);
        } else {
            TextPainter.fallback(this, text, x, baseline, size, color);
        }
    }

    @Override
    public float textWidth(String text, float size, int style, float tracking) {
        if (text == null || text.isEmpty()) {
            return 0f;
        }
        return Fonts.ready() ? TextPainter.width(style, text, size, tracking)
                : TextPainter.fallbackWidth(text, size);
    }

    @Override
    public void item(String itemId, float x, float y, float size) {
        ItemStack stack = stack(itemId);
        if (stack.isEmpty()) {
            placeholder(x, y, size);
            return;
        }
        float scale = size / 16f;
        push();
        translate(x, y);
        scale(scale, scale);
        try {
            client.getHeldItemRenderer().method_19376(stack, 0, 0);
        } catch (Throwable t) {
            pop();
            placeholder(x, y, size);
            return;
        }
        pop();
    }

    private static final Map<String, ItemStack> STACKS = new HashMap<String, ItemStack>();

    /** Cached, shared, never modified: building a stack per cell per frame is pure churn. */
    public static ItemStack stack(String itemId) {
        ItemStack cached = STACKS.get(itemId);
        if (cached != null) {
            return cached;
        }
        ItemStack stack = ItemStack.EMPTY;
        try {
            Identifier id = Identifier.fromString(itemId);
            Item item = Registry.ITEM.getByIdentifier(id);
            if (item != null && item != Items.AIR) {
                stack = new ItemStack(item);
            }
        } catch (Throwable ignored) {
            stack = ItemStack.EMPTY;
        }
        STACKS.put(itemId, stack);
        return stack;
    }

    private void placeholder(float x, float y, float size) {
        fill(x, y, x + size, y + size, 0x22000000);
        text("?", x + size / 2f, y + size * 0.78f, size * 0.72f, Theme.INK_FAINT, Theme.STYLE_DISPLAY, 0f);
    }

    /** Raw vanilla text scaled to the requested size; only used by the fallback path. */
    @Override
    public void rawText(String text, float x, float baseline, float size, int color) {
        if (client == null) {
            return;
        }
        TextRenderer font = client.textRenderer;
        if (font == null || text == null || text.isEmpty()) {
            return;
        }
        float scale = size / 9f;
        push();
        translate(x, baseline - 7f * scale);
        scale(scale, scale);
        font.drawWithShadow(text, 0f, 0f, color);
        pop();
    }

    @Override
    public void push() {
        GlStateManager.pushMatrix();
    }

    @Override
    public void pop() {
        GlStateManager.popMatrix();
    }

    @Override
    public void translate(float x, float y) {
        GlStateManager.translate(x, y, 0f);
    }

    @Override
    public void scale(float sx, float sy) {
        GlStateManager.scale(sx, sy, 1f);
    }

    @Override
    public void scissor(float x, float y, float w, float h) {
        int[] viewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        int vw = viewport[2] > 0 ? viewport[2] : width;
        int vh = viewport[3] > 0 ? viewport[3] : height;
        float sx = vw / (float) width;
        float sy = vh / (float) height;
        int gx = Math.round(x * sx);
        int gy = Math.round(vh - (y + h) * sy);
        int gw = Math.max(1, Math.round(w * sx));
        int gh = Math.max(1, Math.round(h * sy));
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(gx, gy, gw, gh);
    }

    @Override
    public void resetScissor() {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }
}
