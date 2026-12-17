package dev.vellum.ui;

import dev.vellum.VellumSounds;
import dev.vellum.catalog.Catalog;
import dev.vellum.data.DiscoveryStore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * The book screen for Minecraft 1.20.2-1.21.1. All behaviour lives in
 * {@link BookController}; this class only translates game events and hands over a canvas.
 */
public final class BookScreen extends Screen {

    private final BookController controller;
    private final BookController.Host host = new BookController.Host() {
        @Override
        public int width() {
            return BookScreen.this.width;
        }

        @Override
        public int height() {
            return BookScreen.this.height;
        }

        @Override
        public void closeScreen() {
            Minecraft client = Minecraft.getInstance();
            if (client != null) {
                client.setScreen(null);
            }
        }

        @Override
        public void play(BookController.Sfx sfx, float pitch, float volume) {
            switch (sfx) {
                case HOVER:
                    VellumSounds.play(VellumSounds.HOVER, pitch, volume);
                    break;
                case OPEN:
                    VellumSounds.play(VellumSounds.BOOK_OPEN, pitch, volume);
                    break;
                case CLOSE:
                    VellumSounds.play(VellumSounds.BOOK_CLOSE, pitch, volume);
                    break;
                case PAGE_TURN:
                    VellumSounds.play(VellumSounds.PAGE_TURN, pitch, volume);
                    break;
                case CLICK:
                    VellumSounds.play(VellumSounds.CLICK, pitch, volume);
                    break;
                case BOOKMARK:
                    VellumSounds.play(VellumSounds.BOOKMARK, pitch, volume);
                    break;
                default:
                    break;
            }
        }

        @Override
        public void toggleBookmark(String id) {
            DiscoveryStore.get().toggleBookmark(id);
        }

        @Override
        public void flush() {
            DiscoveryStore.get().flushBlocking();
        }
    };

    public BookScreen() {
        super(Component.literal("Vellum"));
        this.controller = new BookController(Catalog.model(), DiscoveryStore.get(), host);
    }

    @Override
    protected void init() {
        controller.resize(width, height);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        controller.render(new GuiCanvas(graphics, minecraft), mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (controller.click(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (controller.scroll(mouseX, mouseY, scrollY)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (controller.key(keyCode)) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        boolean allowed = codePoint >= 32 && codePoint != 127;
        if (controller.charTyped(String.valueOf(codePoint), allowed)) {
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public void onClose() {
        controller.close();
    }
}
