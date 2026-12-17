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

/** {@link Canvas} on top of the 1.14 immediate-mode GUI renderer. */
public final class GuiCanvas extends DrawableHelper implements Canvas {

    private static final Map<String, ItemStack> STACKS = new HashMap<String, ItemStack>();

    private final MinecraftClient client;

    public GuiCanvas(MinecraftClient client) {
        this.client = client;
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        GlStateManager.enableTexture();
        GlStateManager.color4f(1f, 1f, 1f, 1f);
    }

    @Override
    public int width() {
        return client.window.getScaledWidth();
    }

    @Override
    public int height() {
        return client.window.getScaledHeight();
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
        GlStateManager.color4f(1f, 1f, 1f, 1f);
        DrawableHelper.fill(Math.round(x1), Math.round(y1), Math.round(x2), Math.round(y2), argb);
    }

    @Override
    public void gradient(float x1, float y1, float x2, float y2, int top, int bottom) {
        if (x1 > x2) {
            float swap = x1;
            x1 = x2;
            x2 = swap;
        }
        if (y1 > y2) {
            float swap = y1;
            y1 = y2;
            y2 = swap;
        }
        if (x2 - x1 < 0.5f || y2 - y1 < 0.5f) {
            return;
        }
        GlStateManager.color4f(1f, 1f, 1f, 1f);
        fillGradient(Math.round(x1), Math.round(y1), Math.round(x2), Math.round(y2), top, bottom);
    }

    private void tint(int argb) {
        float a = ((argb >>> 24) & 0xFF) / 255f;
        float r = ((argb >>> 16) & 0xFF) / 255f;
        float g = ((argb >>> 8) & 0xFF) / 255f;
        float b = (argb & 0xFF) / 255f;
        GlStateManager.color4f(r, g, b, a);
    }

    @Override
    public void texture(Tex tex, float x, float y, float w, float h, int tint) {
        if (w < 1 || h < 1) {
            return;
        }
        client.getTextureManager().bindTexture(new Identifier(tex.id()));
        GlStateManager.enableTexture();
        tint(tint);
        DrawableHelper.blit(Math.round(x), Math.round(y), Math.max(1, Math.round(w)), Math.max(1, Math.round(h)),
                0f, 0f, tex.w(), tex.h(), tex.w(), tex.h());
        GlStateManager.color4f(1f, 1f, 1f, 1f);
    }

    @Override
    public void region(Tex tex, float x, float y, float w, float h, float u, float v,
                       float regionW, float regionH, int tint) {
        if (w < 1 || h < 1) {
            return;
        }
        client.getTextureManager().bindTexture(new Identifier(tex.id()));
        GlStateManager.enableTexture();
        tint(tint);
        DrawableHelper.blit(Math.round(x), Math.round(y), Math.max(1, Math.round(w)), Math.max(1, Math.round(h)),
                u, v, Math.round(regionW), Math.round(regionH), tex.w(), tex.h());
        GlStateManager.color4f(1f, 1f, 1f, 1f);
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
        client.getItemRenderer().renderGuiItem(stack, 0, 0);
        pop();
    }

    /** Cached, shared, never modified: building a stack per cell per frame is pure churn. */
    public static ItemStack stack(String itemId) {
        ItemStack cached = STACKS.get(itemId);
        if (cached != null) {
            return cached;
        }
        Identifier id;
        try {
            id = new Identifier(itemId);
        } catch (RuntimeException e) {
            id = null;
        }
        ItemStack stack = ItemStack.EMPTY;
        if (id != null) {
            Item item = Registry.ITEM.get(id);
            if (item != null && item != Items.AIR) {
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

    /** Raw vanilla text scaled to the requested size; only used by the fallback path. */
    @Override
    public void rawText(String text, float x, float baseline, float size, int color) {
        TextRenderer font = client.textRenderer;
        if (font == null || text == null || text.isEmpty()) {
            return;
        }
        float scale = size / 9f;
        push();
        translate(x, baseline - 7f * scale);
        scale(scale, scale);
        font.draw(text, 0f, 0f, color);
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
        GlStateManager.translatef(x, y, 0f);
    }

    @Override
    public void scale(float sx, float sy) {
        GlStateManager.scalef(sx, sy, 1f);
    }

    @Override
    public void scissor(float x, float y, float w, float h) {
        double sf = client.window.getScaleFactor();
        if (sf <= 0.0) {
            sf = 1.0;
        }
        int fbHeight = client.window.getFramebufferHeight();
        int sx = (int) Math.floor(x * sf);
        int sw = (int) Math.ceil(w * sf);
        int sh = (int) Math.ceil(h * sf);
        int sy = fbHeight - (int) Math.ceil((y + h) * sf);
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(Math.max(0, sx), Math.max(0, sy), Math.max(0, sw), Math.max(0, sh));
    }

    @Override
    public void resetScissor() {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }
}
