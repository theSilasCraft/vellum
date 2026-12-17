package dev.vellum.ui;

import dev.vellum.VellumSounds;
import dev.vellum.catalog.Catalog;
import dev.vellum.data.DiscoveryStore;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;

/**
 * The book screen for Minecraft 1.13.2. All behaviour lives in {@link BookController}; this class
 * only translates game events and hands over a canvas.
 */
public final class BookScreen extends Screen {

    private BookController controller;
    private double lastMouseX;
    private double lastMouseY;
    private boolean closing;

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
            closing = true;
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null) {
                client.setScreen(null);
            }
        }

        @Override
        public void play(BookController.Sfx sfx, float pitch, float volume) {
            if (sfx == BookController.Sfx.HOVER) {
                VellumSounds.play(VellumSounds.HOVER, pitch, volume);
            } else if (sfx == BookController.Sfx.OPEN) {
                VellumSounds.play(VellumSounds.BOOK_OPEN, pitch, volume);
            } else if (sfx == BookController.Sfx.CLOSE) {
                VellumSounds.play(VellumSounds.BOOK_CLOSE, pitch, volume);
            } else if (sfx == BookController.Sfx.PAGE_TURN) {
                VellumSounds.play(VellumSounds.PAGE_TURN, pitch, volume);
            } else if (sfx == BookController.Sfx.CLICK) {
                VellumSounds.play(VellumSounds.CLICK, pitch, volume);
            } else if (sfx == BookController.Sfx.BOOKMARK) {
                VellumSounds.play(VellumSounds.BOOKMARK, pitch, volume);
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
        super();
        this.controller = new BookController(Catalog.model(), DiscoveryStore.get(), host);
    }

    @Override
    protected void init() {
        if (controller == null) {
            controller = new BookController(Catalog.model(), DiscoveryStore.get(), host);
        }
        controller.resize(width, height);
    }

    @Override
    public boolean shouldPauseGame() {
        return true;
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || controller == null) {
            return;
        }
        controller.render(new GuiCanvas(client, width, height), mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (controller != null && controller.click(mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double amount) {
        if (controller != null && controller.scroll(lastMouseX, lastMouseY, amount)) {
            return true;
        }
        return super.mouseScrolled(amount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (controller != null && controller.key(keyCode)) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        boolean allowed = codePoint >= 32 && codePoint != 127;
        if (controller != null && controller.charTyped(String.valueOf(codePoint), allowed)) {
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public void removed() {
        if (!closing && controller != null) {
            DiscoveryStore.get().flushBlocking();
        }
        super.removed();
    }
}
