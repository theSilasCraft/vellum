package dev.vellum.ui;

import dev.vellum.VellumSounds;
import dev.vellum.catalog.Catalog;
import dev.vellum.data.DiscoveryStore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * The book screen for game versions with the 1.21.9 input events. All behaviour lives in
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
            VellumSounds.play(switch (sfx) {
                case HOVER -> VellumSounds.HOVER;
                case OPEN -> VellumSounds.BOOK_OPEN;
                case CLOSE -> VellumSounds.BOOK_CLOSE;
                case PAGE_TURN -> VellumSounds.PAGE_TURN;
                case CLICK -> VellumSounds.CLICK;
                case BOOKMARK -> VellumSounds.BOOKMARK;
            }, pitch, volume);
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
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (controller.click(event.x(), event.y(), event.button())) {
            return true;
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (controller.scroll(mouseX, mouseY, scrollY)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (controller.key(event.key())) {
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (controller.charTyped(event.codepointAsString(), event.isAllowedChatCharacter())) {
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public void onClose() {
        controller.close();
    }
}
