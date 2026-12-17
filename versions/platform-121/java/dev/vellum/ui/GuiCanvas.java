package dev.vellum.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** {@link Canvas} on top of the game's GUI renderer. */
public final class GuiCanvas implements Canvas {

    private final GuiGraphics graphics;
    private final Minecraft client;

    public GuiCanvas(GuiGraphics graphics, Minecraft client) {
        this.graphics = graphics;
        this.client = client;
    }

    @Override
    public int width() {
        return graphics.guiWidth();
    }

    @Override
    public int height() {
        return graphics.guiHeight();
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
        graphics.fill(Math.round(x1), Math.round(y1), Math.round(x2), Math.round(y2), argb);
    }

    @Override
    public void gradient(float x1, float y1, float x2, float y2, int top, int bottom) {
        graphics.fillGradient(Math.round(x1), Math.round(y1), Math.round(x2), Math.round(y2), top, bottom);
    }

    @Override
    public void texture(Tex tex, float x, float y, float w, float h, int tint) {
        if (w < 1 || h < 1) {
            return;
        }
        setTint(tint);
        graphics.blit(location(tex.id()), Math.round(x), Math.round(y), 0f, 0f,
                Math.max(1, Math.round(w)), Math.max(1, Math.round(h)), tex.w(), tex.h());
        resetTint();
    }

    @Override
    public void region(Tex tex, float x, float y, float w, float h, float u, float v,
                       float regionW, float regionH, int tint) {
        if (w < 1 || h < 1) {
            return;
        }
        setTint(tint);
        graphics.blit(location(tex.id()), Math.round(x), Math.round(y),
                Math.max(1, Math.round(w)), Math.max(1, Math.round(h)), u, v,
                Math.round(regionW), Math.round(regionH), tex.w(), tex.h());
        resetTint();
    }

    private void setTint(int argb) {
        float a = ((argb >>> 24) & 0xFF) / 255f;
        float r = ((argb >>> 16) & 0xFF) / 255f;
        float g = ((argb >>> 8) & 0xFF) / 255f;
        float b = (argb & 0xFF) / 255f;
        graphics.setColor(r, g, b, a);
    }

    private void resetTint() {
        graphics.setColor(1f, 1f, 1f, 1f);
    }

    private static ResourceLocation location(String id) {
        ResourceLocation parsed = ResourceLocation.tryParse(id);
        return parsed == null ? ResourceLocation.fromNamespaceAndPath("minecraft", "missingno") : parsed;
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
        graphics.renderItem(stack, 0, 0);
        pop();
    }

    private static final java.util.Map<String, ItemStack> STACKS = new java.util.HashMap<>();

    /** Cached, shared, never modified: building a stack per cell per frame is pure churn. */
    public static ItemStack stack(String itemId) {
        ItemStack cached = STACKS.get(itemId);
        if (cached != null) {
            return cached;
        }
        ResourceLocation id = ResourceLocation.tryParse(itemId);
        ItemStack stack = ItemStack.EMPTY;
        if (id != null) {
            Item item = BuiltInRegistries.ITEM.get(id);
            if (item != null && item != net.minecraft.world.item.Items.AIR) {
                stack = new ItemStack(item);
            }
        }
        STACKS.put(itemId, stack);
        return stack;
    }

    private void placeholder(float x, float y, float size) {
        fill(x, y, x + size, y + size, 0x22000000);
        text("?", x + size / 2f, y + size * 0.78f, size * 0.72f, Theme.INK_FAINT, Theme.STYLE_DISPLAY, 0f);
    }

    /** Raw vanilla text; only used by the fallback path. */
    public void rawText(Font font, String text, int x, int y, int color) {
        graphics.drawString(font, text, x, y, color, false);
    }

    /** Raw vanilla text scaled to the requested size; only used by the fallback path. */
    @Override
    public void rawText(String text, float x, float baseline, float size, int color) {
        Font font = client.font;
        if (font == null || text == null || text.isEmpty()) {
            return;
        }
        float scale = size / 9f;
        push();
        translate(x, baseline - 7f * scale);
        scale(scale, scale);
        graphics.drawString(font, text, 0, 0, color, false);
        pop();
    }

    @Override
    public void push() {
        graphics.pose().pushPose();
    }

    @Override
    public void pop() {
        graphics.pose().popPose();
    }

    @Override
    public void translate(float x, float y) {
        graphics.pose().translate(x, y, 0f);
    }

    @Override
    public void scale(float sx, float sy) {
        graphics.pose().scale(sx, sy, 1f);
    }

    @Override
    public void scissor(float x, float y, float w, float h) {
        graphics.enableScissor(Math.round(x), Math.round(y), Math.round(x + w), Math.round(y + h));
    }

    @Override
    public void resetScissor() {
        graphics.disableScissor();
    }
}
