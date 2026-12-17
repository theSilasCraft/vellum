package dev.vellum.ui;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.GL11;

import java.util.HashMap;
import java.util.Map;

/** {@link Canvas} on top of the 1.9-1.12 GUI renderer (immediate mode, no MatrixStack). */
public final class GuiCanvas implements Canvas {

    private final MinecraftClient client;

    public GuiCanvas(MinecraftClient client) {
        this.client = client;
    }

    @Override
    public int width() {
        return client.width;
    }

    @Override
    public int height() {
        return client.height;
    }

    @Override
    public void fill(float x1, float y1, float x2, float y2, int argb) {
        if (x2 < x1) {
            float swap = x1;
            x1 = x2;
            x2 = swap;
        }
        if (y2 < y1) {
            float swap = y1;
            y1 = y2;
            y2 = swap;
        }
        if (x2 - x1 < 0.5f || y2 - y1 < 0.5f) {
            return;
        }
        DrawableHelper.fill(Math.round(x1), Math.round(y1), Math.round(x2), Math.round(y2), argb);
    }

    @Override
    public void gradient(float x1, float y1, float x2, float y2, int top, int bottom) {
        if (x2 < x1) {
            float swap = x1;
            x1 = x2;
            x2 = swap;
        }
        if (y2 < y1) {
            float swap = y1;
            y1 = y2;
            y2 = swap;
        }
        if (x2 - x1 < 0.5f || y2 - y1 < 0.5f) {
            return;
        }
        float ta = ((top >>> 24) & 0xFF) / 255f;
        float tr = ((top >> 16) & 0xFF) / 255f;
        float tg = ((top >> 8) & 0xFF) / 255f;
        float tb = (top & 0xFF) / 255f;
        float ba = ((bottom >>> 24) & 0xFF) / 255f;
        float br = ((bottom >> 16) & 0xFF) / 255f;
        float bg = ((bottom >> 8) & 0xFF) / 255f;
        float bb = (bottom & 0xFF) / 255f;

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        GlStateManager.enableBlend();
        GlStateManager.disableAlphaTest();
        GlStateManager.disableTexture();
        GlStateManager.blendFunc(770, 771);
        buffer.begin(7, VertexFormats.POSITION_COLOR);
        buffer.vertex(x1, y1, 0.0D).color(tr, tg, tb, ta).next();
        buffer.vertex(x1, y2, 0.0D).color(br, bg, bb, ba).next();
        buffer.vertex(x2, y2, 0.0D).color(br, bg, bb, ba).next();
        buffer.vertex(x2, y1, 0.0D).color(tr, tg, tb, ta).next();
        tessellator.draw();
        GlStateManager.enableTexture();
        GlStateManager.enableAlphaTest();
        GlStateManager.disableBlend();
    }

    @Override
    public void texture(Tex tex, float x, float y, float w, float h, int tint) {
        region(tex, x, y, w, h, 0f, 0f, tex.w(), tex.h(), tint);
    }

    @Override
    public void region(Tex tex, float x, float y, float w, float h, float u, float v,
                       float regionW, float regionH, int tint) {
        if (w < 1f || h < 1f) {
            return;
        }
        client.getTextureManager().bindTexture(new Identifier(tex.id()));
        float a = ((tint >>> 24) & 0xFF) / 255f;
        float r = ((tint >> 16) & 0xFF) / 255f;
        float g = ((tint >> 8) & 0xFF) / 255f;
        float b = (tint & 0xFF) / 255f;
        float tw = Math.max(1f, (float) tex.w());
        float th = Math.max(1f, (float) tex.h());
        float u1 = u / tw;
        float v1 = v / th;
        float u2 = (u + regionW) / tw;
        float v2 = (v + regionH) / th;

        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(r, g, b, a);
        buffer.begin(7, VertexFormats.POSITION_TEXTURE);
        buffer.vertex(x, y, 0.0D).texture(u1, v1).next();
        buffer.vertex(x, y + h, 0.0D).texture(u1, v2).next();
        buffer.vertex(x + w, y + h, 0.0D).texture(u2, v2).next();
        buffer.vertex(x + w, y, 0.0D).texture(u2, v1).next();
        tessellator.draw();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.disableBlend();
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
        client.getItemRenderer().method_12455(stack, 0, 0);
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
            Identifier id = new Identifier(itemId);
            Item item = Item.REGISTRY.get(id);
            if (item != null && item != Items.AIR) {
                stack = new ItemStack(item);
            }
        } catch (RuntimeException e) {
            stack = ItemStack.EMPTY;
        }
        STACKS.put(itemId, stack);
        return stack;
    }

    private void placeholder(float x, float y, float size) {
        fill(x, y, x + size, y + size, 0x22000000);
        text("?", x + size / 2f, y + size * 0.78f, size * 0.72f, Theme.INK_FAINT, Theme.STYLE_DISPLAY, 0f);
    }

    /** Raw vanilla text, used only by the fallback path. */
    @Override
    public void rawText(String text, float x, float baseline, float size, int color) {
        if (client.textRenderer == null || text == null || text.isEmpty()) {
            return;
        }
        float scale = size / 9f;
        push();
        translate(x, baseline - 7f * scale);
        scale(scale, scale);
        client.textRenderer.draw(text, 0f, 0f, color, false);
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
        int fbW = Math.max(1, Display.getWidth());
        int fbH = Math.max(1, Display.getHeight());
        float sx = fbW / (float) Math.max(1, client.width);
        float sy = fbH / (float) Math.max(1, client.height);
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(Math.round(x * sx), Math.round(fbH - (y + h) * sy),
                Math.max(0, Math.round(w * sx)), Math.max(0, Math.round(h * sy)));
    }

    @Override
    public void resetScissor() {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }
}
