package dev.vellum.ui;

import dev.vellum.VellumConfig;
import dev.vellum.VellumSounds;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * The wax-seal receipt that drops in when the ledger records something new. One at a time, with a
 * summary when a whole stack of first sightings arrives at once. Drawing needs only a
 * {@link Canvas}, so every game version shows the same card.
 */
public final class Toast {

    private static final Deque<Entry> QUEUE = new ArrayDeque<>();
    private static Entry current;
    private static float age;
    private static float gap;

    private static final float DROP = 0.42f;
    private static final float HOLD = 3.6f;
    private static final float RISE = 0.38f;

    private Toast() {
    }

    public static final class Entry {
        private final String itemId;
        private final String title;
        private final String subtitle;
        private final int tier;
        private final boolean summary;

        public Entry(String itemId, String title, String subtitle, int tier, boolean summary) {
            this.itemId = itemId;
            this.title = title;
            this.subtitle = subtitle;
            this.tier = tier;
            this.summary = summary;
        }

        public String itemId() {
            return itemId;
        }

        public String title() {
            return title;
        }

        public String subtitle() {
            return subtitle;
        }

        public int tier() {
            return tier;
        }

        public boolean summary() {
            return summary;
        }
    }

    public static void push(String itemId, String name, String chapter, int tier) {
        if (!VellumConfig.get().toastEnabled) {
            return;
        }
        if (QUEUE.size() >= 6) {
            summary(QUEUE.size() + 1);
            return;
        }
        QUEUE.addLast(new Entry(itemId, name, chapter, tier, false));
    }

    public static void summary(int count) {
        if (!VellumConfig.get().toastEnabled || count <= 0) {
            return;
        }
        QUEUE.clear();
        if (current != null && !current.summary()) {
            current = null;
        }
        QUEUE.addLast(new Entry(null, count + " new entries", "the ledger grows", 2, true));
    }

    public static void clear() {
        QUEUE.clear();
        current = null;
        age = 0f;
    }

    public static boolean visible() {
        return current != null;
    }

    /** One tick. The game passes whether another screen is open, so the toast waits its turn. */
    public static void tick(boolean otherScreenOpen) {
        if (otherScreenOpen) {
            return;
        }
        float step = 1f / 20f;
        if (current == null) {
            gap -= step;
            if (gap <= 0f && !QUEUE.isEmpty()) {
                current = QUEUE.pollFirst();
                age = 0f;
                VellumSounds.play(VellumSounds.SEAL, 1f, 0.5f);
            }
            return;
        }
        age += step;
        if (age > DROP + HOLD + RISE) {
            current = null;
            gap = 0.18f;
        }
    }

    public static void render(Canvas canvas) {
        if (current == null || canvas == null) {
            return;
        }
        int width = canvas.width();
        float cardW = Math.min(232f, width - 24f);
        float cardH = 44f;

        float in = Ease.outBack(age / DROP);
        float out = Ease.inOutCubic((age - DROP - HOLD) / RISE);
        float y = -cardH - 8f + (cardH + 20f) * in - (cardH + 22f) * out;
        float alpha = 1f - out * 0.85f;
        float x = Math.round((width - cardW) / 2f);

        canvas.push();
        canvas.translate(x, y);
        canvas.scale(0.96f + 0.04f * Ease.clamp01(age / DROP), 0.96f + 0.04f * Ease.clamp01(age / DROP));

        canvas.texture(Tex.SHADOW, -10, 4, cardW + 20, cardH + 16, 0xCC080604);
        canvas.texture(Tex.PARCHMENT, 0, 0, cardW, cardH, Theme.alpha(0xFFFFFFFF, alpha));
        canvas.fill(0, 0, cardW, cardH, Theme.alpha(0x14000000, alpha));
        canvas.fill(0, 0, cardW, 1, Theme.alpha(0x66C9A227, alpha));
        canvas.fill(0, cardH - 1, cardW, cardH, Theme.alpha(0x33A8865A, alpha));

        // Wax seal on the left, carrying the item.
        float seal = 30f;
        canvas.texture(Tex.SEAL, 7, 7, seal, seal, Theme.alpha(0xFFFFFFFF, alpha));
        if (current.summary()) {
            canvas.text("+", 7 + seal / 2f, 7 + seal * 0.72f, 15f, Theme.alpha(0xFFFFE9C8, alpha),
                    Theme.STYLE_DISPLAY, 0f);
        } else {
            canvas.item(current.itemId(), 7 + seal * 0.18f, 7 + seal * 0.18f, seal * 0.64f);
        }

        float textX = 7 + seal + 9f;
        canvas.text("NEW ENTRY", textX, 12f, 4.6f, Theme.alpha(0xFF9A7B45, alpha), Theme.STYLE_TITLE, 1.4f);
        String title = current.title();
        if (canvas.textWidth(title, 8.4f, Theme.STYLE_TITLE, 0.1f) > cardW - textX - 26f) {
            while (title.length() > 3 && canvas.textWidth(title + "...", 8.4f, Theme.STYLE_TITLE, 0.1f)
                    > cardW - textX - 26f) {
                title = title.substring(0, title.length() - 1);
            }
            title = title + "...";
        }
        canvas.text(title, textX, 24f, 8.4f, Theme.alpha(Theme.INK, alpha), Theme.STYLE_TITLE, 0.1f);
        canvas.text(current.subtitle().toUpperCase(java.util.Locale.ROOT), textX, 34f, 4.6f,
                Theme.alpha(0x995C4A34, alpha), Theme.STYLE_MEDIUM, 0.9f);

        // Rarity thread on the right edge plus a one-shot foil shimmer.
        if (current.tier() > 0) {
            canvas.fill(cardW - 2.5f, 4, cardW - 0.5f, cardH - 4, Theme.alpha(Theme.rarity(current.tier()), alpha));
        }
        float sweep = Ease.clamp01(age / (DROP + 1.1f));
        if (sweep > 0.001f && sweep < 0.999f) {
            float sx = -40f + (cardW + 40f) * sweep;
            canvas.push();
            canvas.scissor(0, 0, cardW, cardH);
            canvas.texture(Tex.FOIL, sx, 0, 34f, cardH, Theme.alpha(0x55FFFFFF, alpha * (1f - sweep) * 2f));
            canvas.resetScissor();
            canvas.pop();
        }
        canvas.pop();
    }
}
