package dev.vellum.ui;

import dev.vellum.VellumSounds;
import dev.vellum.catalog.Catalog;
import dev.vellum.data.DiscoveryStore;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;

/**
 * The book screen for Minecraft 1.9.4-1.12.2. All behaviour lives in {@link BookController};
 * this class only translates the legacy input callbacks and hands over a canvas.
 */
public final class BookScreen extends Screen {

    private static final int LWJGL_ESCAPE = 1;
    private static final int LWJGL_BACK = 14;
    private static final int LWJGL_TAB = 15;
    private static final int LWJGL_RETURN = 28;
    private static final int LWJGL_V = 47;
    private static final int LWJGL_SLASH = 53;
    private static final int LWJGL_SPACE = 57;
    private static final int LWJGL_NUMPADENTER = 156;
    private static final int LWJGL_UP = 200;
    private static final int LWJGL_LEFT = 203;
    private static final int LWJGL_RIGHT = 205;
    private static final int LWJGL_DOWN = 208;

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
            MinecraftClient client = MinecraftClient.getInstance();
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
        super();
        this.controller = new BookController(Catalog.model(), DiscoveryStore.get(), host);
    }

    @Override
    public void init() {
        controller.resize(width, height);
    }

    @Override
    public boolean shouldPauseGame() {
        return true;
    }

    @Override
    public void render(int mouseX, int mouseY, float partialTick) {
        controller.render(new GuiCanvas(client), mouseX, mouseY);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (controller.click(mouseX, mouseY, button)) {
            return;
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    private static int translateKey(int keyCode) {
        switch (keyCode) {
            case LWJGL_ESCAPE:
                return Keys.ESCAPE;
            case LWJGL_BACK:
                return Keys.BACKSPACE;
            case LWJGL_TAB:
                return Keys.TAB;
            case LWJGL_RETURN:
                return Keys.ENTER;
            case LWJGL_NUMPADENTER:
                return Keys.KP_ENTER;
            case LWJGL_V:
                return Keys.V;
            case LWJGL_SLASH:
                return Keys.SLASH;
            case LWJGL_SPACE:
                return Keys.SPACE;
            case LWJGL_UP:
                return Keys.UP;
            case LWJGL_DOWN:
                return Keys.DOWN;
            case LWJGL_LEFT:
                return Keys.LEFT;
            case LWJGL_RIGHT:
                return Keys.RIGHT;
            default:
                return -1;
        }
    }

    @Override
    protected void keyPressed(char typedChar, int keyCode) {
        int key = translateKey(keyCode);
        if (key != -1 && controller.key(key)) {
            return;
        }
        if (typedChar >= 32 && typedChar != 127) {
            boolean allowed = typedChar != 167;
            if (controller.charTyped(String.valueOf(typedChar), allowed)) {
                return;
            }
        }
        super.keyPressed(typedChar, keyCode);
    }

    @Override
    public void removed() {
        DiscoveryStore.get().flushBlocking();
        super.removed();
    }
}
