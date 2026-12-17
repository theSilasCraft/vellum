package dev.vellum.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/** {@link Canvas} on top of the game's PoseStack GUI renderer for Minecraft 1.19.3. */
public final class GuiCanvas implements Canvas {

    private final PoseStack pose;
    private final Minecraft client;
    private final Deque<float[]> stack = new ArrayDeque<>();
    private float tx;
    private float ty;
    private float sx = 1f;
    private float sy = 1f;

    public GuiCanvas(PoseStack pose, Minecraft client) {
        this.pose = pose;
        this.client = client;
    }

    @Override
    public int width() {
        return client.getWindow().getGuiScaledWidth();
    }

    @Override
    public int height() {
        return client.getWindow().getGuiScaledHeight();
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
        GuiComponent.fill(pose, Math.round(x1), Math.round(y1), Math.round(x2), Math.round(y2), argb);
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
        float height = y2 - y1;
        if (x2 - x1 < 0.5f || height < 0.5f) {
            return;
        }
        int strips = Math.max(1, Math.min(24, Math.round(height)));
        for (int i = 0; i < strips; i++) {
            int color = lerpColor(top, bottom, (i + 0.5f) / strips);
            float ya = y1 + height * i / strips;
            float yb = y1 + height * (i + 1) / strips;
            GuiComponent.fill(pose, Math.round(x1), Math.round(ya), Math.round(x2), Math.round(yb), color);
        }
    }

    private static int lerpColor(int a, int b, float t) {
        int aa = channel(a, 24, b, t);
        int rr = channel(a, 16, b, t);
        int gg = channel(a, 8, b, t);
        int bb = channel(a, 0, b, t);
        return (aa << 24) | (rr << 16) | (gg << 8) | bb;
    }

    private static int channel(int a, int shift, int b, float t) {
        float from = (a >>> shift) & 0xFF;
        float to = (b >>> shift) & 0xFF;
        return Math.max(0, Math.min(255, Math.round(from + (to - from) * t)));
    }

    private static ResourceLocation location(String id) {
        ResourceLocation parsed = ResourceLocation.tryParse(id);
        return parsed == null ? new ResourceLocation("missingno") : parsed;
    }

    private void blit(ResourceLocation location, int x, int y, int w, int h, float u, float v,
                      int regionW, int regionH, int texW, int texH, int tint) {
        float a = ((tint >>> 24) & 0xFF) / 255f;
        float r = ((tint >>> 16) & 0xFF) / 255f;
        float g = ((tint >>> 8) & 0xFF) / 255f;
        float b = (tint & 0xFF) / 255f;
        RenderSystem.enableBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, location);
        RenderSystem.setShaderColor(r, g, b, a);
        GuiComponent.blit(pose, x, y, w, h, u, v, regionW, regionH, texW, texH);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    @Override
    public void texture(Tex tex, float x, float y, float w, float h, int tint) {
        if (w < 1 || h < 1) {
            return;
        }
        int width = Math.max(1, Math.round(w));
        int height = Math.max(1, Math.round(h));
        blit(location(tex.id()), Math.round(x), Math.round(y), width, height, 0f, 0f,
                tex.w(), tex.h(), tex.w(), tex.h(), tint);
    }

    @Override
    public void region(Tex tex, float x, float y, float w, float h, float u, float v,
                       float regionW, float regionH, int tint) {
        if (w < 1 || h < 1) {
            return;
        }
        blit(location(tex.id()), Math.round(x), Math.round(y),
                Math.max(1, Math.round(w)), Math.max(1, Math.round(h)), u, v,
                Math.max(1, Math.round(regionW)), Math.max(1, Math.round(regionH)),
                tex.w(), tex.h(), tint);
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
        PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.translate(tx, ty, 0f);
        modelView.scale(sx, sy, 1f);
        RenderSystem.applyModelViewMatrix();
        client.getItemRenderer().renderGuiItem(stack, 0, 0);
        modelView.popPose();
        RenderSystem.applyModelViewMatrix();
        pop();
    }

    private static final Map<String, ItemStack> STACKS = new HashMap<>();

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
        font.draw(pose, text, 0f, 0f, color);
        pop();
    }

    @Override
    public void push() {
        stack.push(new float[]{tx, ty, sx, sy});
        pose.pushPose();
    }

    @Override
    public void pop() {
        if (!stack.isEmpty()) {
            float[] saved = stack.pop();
            tx = saved[0];
            ty = saved[1];
            sx = saved[2];
            sy = saved[3];
        }
        pose.popPose();
    }

    @Override
    public void translate(float x, float y) {
        pose.translate(x, y, 0f);
        tx += sx * x;
        ty += sy * y;
    }

    @Override
    public void scale(float scaleX, float scaleY) {
        pose.scale(scaleX, scaleY, 1f);
        sx *= scaleX;
        sy *= scaleY;
    }

    @Override
    public void scissor(float x, float y, float w, float h) {
        double guiScale = client.getWindow().getGuiScale();
        int windowHeight = client.getWindow().getHeight();
        int px = (int) Math.round((tx + sx * x) * guiScale);
        int py = (int) Math.round(windowHeight - (ty + sy * (y + h)) * guiScale);
        int pw = Math.max(1, (int) Math.round(w * sx * guiScale));
        int ph = Math.max(1, (int) Math.round(h * sy * guiScale));
        RenderSystem.enableScissor(px, py, pw, ph);
    }

    @Override
    public void resetScissor() {
        RenderSystem.disableScissor();
    }
}
