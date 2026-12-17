package dev.vellum.ui;

import dev.vellum.ui.model.BookModel;
import dev.vellum.ui.model.ChapterView;
import dev.vellum.ui.model.EntryView;
import dev.vellum.ui.model.Ledger;

import java.util.List;

/**
 * Paints the field guide. Only {@link Canvas} calls, so the same code renders in game and in the
 * offline preview tool.
 */
public final class BookView {


    private BookView() {
    }

    public static void render(Canvas c, BookLayout l, BookModel model, Ledger ledger, BookUiState s) {
        backdrop(c, l);
        c.texture(Tex.SHADOW, l.book.x - 12, l.book.y + 8, l.book.w + 24, l.book.h + 18, 0xC0080604);
        if (s.open > 0.30f) {
            spread(c, l, model, ledger, s);
        }
        if (s.open < 0.999f) {
            cover(c, l, s, model, ledger);
        }
        footer(c, l, model, s);
    }

    // ------------------------------------------------------------------ backdrop

    private static void backdrop(Canvas c, BookLayout l) {
        c.fill(0, 0, l.width, l.height, 0xE6100B08);
        c.texture(Tex.VIGNETTE, 0, 0, l.width, l.height, 0xFFFFFFFF);
        float radius = l.book.h * 1.25f;
        c.texture(Tex.GLOW, l.book.cx() - radius, l.book.cy() - radius * 0.8f, radius * 2, radius * 1.6f, 0x1AC9A227);
    }

    // ------------------------------------------------------------------ cover

    private static void cover(Canvas c, BookLayout l, BookUiState s, BookModel model, Ledger ledger) {
        float open = Ease.inOutCubic(s.open);
        Rect cover = new Rect(l.book.x - 6, l.book.y - 6, l.book.w + 12, l.book.h + 12);
        c.texture(Tex.SHADOW, cover.x - 14, cover.y + 6, cover.w + 28, cover.h + 22, 0xE0080604);

        c.push();
        c.translate(cover.x, 0);
        c.scale(Math.max(0.02f, 1f - open), 1f);
        c.translate(-cover.x, 0);

        c.texture(Tex.COVER, cover.x, cover.y, cover.w, cover.h, 0xFFFFFFFF);
        goldFrame(c, cover.inset(9), 0x99C9A227, 1f);
        goldFrame(c, cover.inset(13), 0x55C9A227, 1f);

        ribbon(c, cover.x + cover.w * 0.705f, cover.y + cover.h * 0.58f,
                Math.max(6f, cover.w * 0.022f), cover.h * 0.36f);

        float seal = Math.max(38f, cover.w * 0.22f);
        c.texture(Tex.SEAL, cover.x + cover.w * 0.235f, cover.y + cover.h * 0.665f, seal, seal, 0xFFFFFFFF);

        float titleSize = Math.max(16f, Math.min(34f, cover.w * 0.088f));
        c.textCenter("VELLUM", cover.cx(), cover.y + cover.h * 0.30f, titleSize, Theme.GOLD_BRIGHT,
                Theme.STYLE_DISPLAY, 2f);
        c.textCenter("A FIELD GUIDE TO EVERYTHING", cover.cx(), cover.y + cover.h * 0.345f,
                Math.max(5.4f, titleSize * 0.19f), 0xCCD9C08A, Theme.STYLE_MEDIUM, 1.4f);
        c.texture(Tex.ORNAMENT, cover.cx() - cover.w * 0.16f, cover.y + cover.h * 0.362f,
                cover.w * 0.32f, Math.max(12f, cover.w * 0.09f), 0xBBD9BC72);

        c.textCenter("VOLUME I  -  " + model.found(ledger) + " OF " + model.total() + " ENTRIES", cover.cx(),
                cover.y + cover.h * 0.55f, Math.max(5.2f, titleSize * 0.19f), 0x99C9A227,
                Theme.STYLE_TITLE, 1.2f);

        c.pop();
    }

    // ------------------------------------------------------------------ spread

    private static void spread(Canvas c, BookLayout l, BookModel model, Ledger ledger, BookUiState s) {
        float reveal = Ease.outCubic((s.open - 0.25f) / 0.55f);
        if (reveal <= 0.001f) {
            return;
        }
        c.push();
        c.translate(l.book.cx(), l.book.cy());
        float grow = 0.94f + reveal * 0.06f;
        c.scale(grow, grow);
        c.translate(-l.book.cx(), -l.book.cy());

        page(c, l.leftPage, true);
        page(c, l.rightPage, false);

        // Gutter and stitching.
        float spineW = Math.max(2f, l.book.w * 0.007f);
        c.fill(l.book.cx() - spineW / 2, l.book.y + 5, l.book.cx() + spineW / 2, l.book.bottom() - 5, 0x262A1C0E);
        c.fill(l.book.cx() - spineW * 0.12f, l.book.y + 9, l.book.cx() + spineW * 0.12f, l.book.bottom() - 9, 0x1A000000);

        if (s.turn > 0.002f) {
            swipe(c, l, s);
        }

        leftPage(c, l, model, ledger, s);
        rightPage(c, l, model, ledger, s);

        if (s.selectedId != null) {
            detail(c, l, model, ledger, s);
        }
        c.pop();
    }

    private static void page(Canvas c, Rect r, boolean left) {
        c.texture(Tex.PARCHMENT, r.x, r.y, r.w, r.h, 0xFFFFFFFF);
        c.gradient(r.x, r.y, r.right(), r.y + 7, 0x2AFFFFFF, 0x00FFFFFF);
        c.gradient(r.x, r.bottom() - 12, r.right(), r.bottom(), 0x00000000, 0x2E3A2A16);
        c.fill(r.x, r.bottom() - 1, r.right(), r.bottom(), 0x33A8865A);
        c.fill(r.x, r.y, r.right(), r.y + 0.8f, 0x55FFFFFF);
        if (left) {
            shade(c, r.right() - 12, r.y, 12, r.h, 0x332A1C0E, true);
        } else {
            shade(c, r.x, r.y, 12, r.h, 0x332A1C0E, false);
        }
    }

    /** Horizontal falloff made of soft strips (the GUI gradient is vertical only). */
    private static void shade(Canvas c, float x, float y, float w, float h, int argb, boolean fadeRight) {
        int steps = 10;
        int baseAlpha = (argb >>> 24) & 0xFF;
        int rgb = argb & 0x00FFFFFF;
        for (int i = 0; i < steps; i++) {
            float t = i / (float) steps;
            int alpha = Math.round(baseAlpha * (1 - t) * (1 - t));
            float stripX = fadeRight ? x + w * t : x + w * (1 - t) - w / steps;
            c.fill(stripX, y, stripX + w / steps + 0.6f, y + h, (alpha << 24) | rgb);
        }
    }

    private static void swipe(Canvas c, BookLayout l, BookUiState s) {
        float progress = 1f - s.turn;
        float w = l.rightPage.w * progress;
        float x = l.rightPage.right() - w;
        c.fill(x, l.rightPage.y, l.rightPage.right(), l.rightPage.bottom(), 0x55F3E7CB);
        shade(c, x, l.rightPage.y, 16, l.rightPage.h, 0x4A2A1C0E, false);
    }

    // ------------------------------------------------------------------ left page

    private static void leftPage(Canvas c, BookLayout l, BookModel model, Ledger ledger, BookUiState s) {
        Rect page = l.leftPage;
        if (page.h < 190f) {
            c.textCenter("VELLUM", page.cx(), page.y + 18f, 11f, Theme.INK, Theme.STYLE_DISPLAY, 1.1f);
            rule(c, page.x + page.w * 0.16f, page.right() - page.w * 0.16f, page.y + 23f, 0x99C9A227);
        } else {
            c.texture(Tex.ORNAMENT, page.cx() - 34, page.y + 6, 68, 26, 0xFFFFFFFF);
            c.textCenter("VELLUM", page.cx(), page.y + page.h * 0.175f, 15f, Theme.INK, Theme.STYLE_DISPLAY, 1.1f);
            c.textCenter("A FIELD GUIDE TO EVERYTHING", page.cx(), page.y + page.h * 0.205f, 4.8f,
                    Theme.INK_SOFT, Theme.STYLE_MEDIUM, 0.9f);
            rule(c, page.x + page.w * 0.16f, page.right() - page.w * 0.16f, page.y + page.h * 0.225f, 0x99C9A227);
        }

        chapterList(c, l, model, ledger, s);

        int found = model.found(ledger);
        int total = Math.max(1, model.total());
        float footY = Math.max(page.bottom() - 30f, l.chapterList.bottom() + 6f);
        c.text("RECORDED", page.x + 12f, footY, 4.8f, Theme.INK_FAINT, Theme.STYLE_TITLE, 1.2f);
        c.text(String.valueOf(found), page.x + 12f, footY + 15f, 14f, Theme.INK, Theme.STYLE_DISPLAY, 0f);
        c.text("/ " + total, page.x + 16f + c.textWidth(String.valueOf(found), 14f, Theme.STYLE_DISPLAY, 0f),
                footY + 15f, 6.4f, Theme.INK_FAINT, Theme.STYLE_MEDIUM, 0f);

        Rect bar = new Rect(page.x + 12f, footY + 19f, page.w - 24f, 2.6f);
        c.fill(bar.x, bar.y, bar.right(), bar.bottom(), 0x338B7657);
        float ratio = found / (float) total;
        c.fill(bar.x, bar.y, bar.x + bar.w * ratio, bar.bottom(), Theme.GOLD);
        c.texture(Tex.SEAL, bar.x + bar.w * ratio - 3f, bar.y - 2.7f, 8f, 8f, 0xFFFFFFFF);
        c.textRight("CHAPTER " + model.chapter(s.chapter).roman(), page.right() - 16f, footY + 15f, 5.9f,
                Theme.INK_SOFT, Theme.STYLE_TITLE, 0.5f);
    }

    private static void chapterList(Canvas c, BookLayout l, BookModel model, Ledger ledger, BookUiState s) {
        c.push();
        c.scissor(l.chapterList.x - 6, l.chapterList.y - 3, l.chapterList.w + 12, l.chapterList.h + 3);
        float rowH = l.chapterRowHeight();
        for (int i = 0; i < model.size(); i++) {
            ChapterView chapter = model.chapter(i);
            Rect row = l.chapterRow(i, 0);
            if (row.bottom() < l.chapterList.y || row.y > l.chapterList.bottom()) {
                continue;
            }
            boolean active = i == s.chapter;
            int found = chapter.found(ledger);
            if (active) {
                c.fill(row.x - 6, row.y - 1, row.right() + 6, row.bottom() + 1, 0x1E2B2118);
                c.fill(row.x - 6, row.y - 1, row.x - 4, row.bottom() + 1, Theme.GOLD);
            }
            float baseline = row.y + rowH * 0.68f;
            float titleSize = Math.min(7.3f, rowH * 0.82f);
            float romanSize = Math.min(6f, rowH * 0.70f);
            float countSize = Math.min(5.7f, rowH * 0.66f);
            c.text(chapter.roman(), row.x, baseline, romanSize, active ? Theme.GOLD : Theme.GOLD_DIM,
                    Theme.STYLE_TITLE, 0f);
            c.text(chapter.title(), row.x + 16f, baseline, titleSize, active ? Theme.INK : Theme.INK_SOFT,
                    active ? Theme.STYLE_TITLE : Theme.STYLE_MEDIUM, 0.1f);
            String count = found + "/" + chapter.total();
            c.textRight(count, row.right() - 7f, baseline, countSize,
                    found == chapter.total() && chapter.total() > 0 ? Theme.GOLD : Theme.INK_FAINT,
                    Theme.STYLE_MEDIUM, 0f);
            float ratio = chapter.total() == 0 ? 0 : found / (float) chapter.total();
            c.fill(row.x + 15f, row.bottom() - 0.4f, row.x + 15f + (row.w - 34f) * ratio, row.bottom() - 0.4f,
                    0x66C9A227);
        }
        c.resetScissor();
        c.pop();
    }

    // ------------------------------------------------------------------ right page

    private static void rightPage(Canvas c, BookLayout l, BookModel model, Ledger ledger, BookUiState s) {
        Rect page = l.rightPage;
        ChapterView chapter = model.chapter(s.chapter);
        List<EntryView> entries = s.filtered() ? model.search(s.search) : chapter.entries();

        float headY = page.y + page.h * 0.115f;
        c.text(s.filtered() ? "SEARCH" : "CHAPTER " + chapter.roman(), page.x + 14f, headY, 5.8f, Theme.GOLD,
                Theme.STYLE_TITLE, 0.9f);
        c.text(s.filtered() ? "the whole ledger" : chapter.title(), page.x + 14f, headY + 14.5f, 12f,
                Theme.INK, Theme.STYLE_TITLE, 0.2f);
        c.text(s.filtered() ? entries.size() + " matches" : chapter.subtitle(), page.x + 14f, headY + 23.5f,
                5.9f, Theme.INK_SOFT, Theme.STYLE_MEDIUM, 0.25f);
        rule(c, page.x + 14f, page.right() - 14f, headY + 29f, 0x66A8865A);

        int found = 0;
        for (EntryView entry : entries) {
            if (ledger.isRecorded(entry.id())) {
                found++;
            }
        }
        String counter = found + " / " + entries.size();
        c.textRight(counter, page.right() - 14f, headY + 14.5f, 6.6f, Theme.INK_FAINT, Theme.STYLE_MEDIUM, 0f);

        if (entries.isEmpty()) {
            c.text("Nothing here. Yet.", page.cx(), page.cy(), 7f, Theme.INK_FAINT, Theme.STYLE_MEDIUM, 0.2f);
        }

        float usedHeight = l.rows() * (l.cell() + BookLayout.GRID_GAP) - BookLayout.GRID_GAP;
        c.push();
        c.scissor(l.grid.x - 2, l.grid.y - 2, l.grid.w + 4, usedHeight + 2);
        float step = l.cell() + BookLayout.GRID_GAP;
        int first = Math.max(0, (int) (s.scroll / step) * l.columns());
        for (int i = first; i < entries.size(); i++) {
            Rect rect = l.cellRect(i, s.scroll);
            if (rect.y > l.grid.bottom() + 2) {
                break;
            }
            if (rect.bottom() < l.grid.y - 2 || rect.bottom() > l.grid.y + usedHeight + 0.5f) {
                continue;
            }
            entryCell(c, rect, entries.get(i), ledger, s);
        }
        c.resetScissor();
        c.pop();

        scrollbar(c, l, entries.size(), s);
        searchField(c, l, s);

    }

    private static void entryCell(Canvas c, Rect rect, EntryView entry, Ledger ledger, BookUiState s) {
        boolean recorded = ledger.isRecorded(entry.id());
        boolean hovered = entry.id().equals(s.hoverId);
        boolean selected = entry.id().equals(s.selectedId);
        float lift = hovered ? -1f : 0f;

        c.fill(rect.x, rect.y + lift, rect.right(), rect.bottom() + lift, recorded ? 0x16000000 : 0x24000000);
        if (recorded) {
            float icon = rect.w * 0.76f;
            c.item(entry.id(), rect.x + (rect.w - icon) / 2f, rect.y + (rect.h - icon) / 2f + lift, icon);
        } else {
            c.textCenter("?", rect.cx(), rect.y + rect.h * 0.72f + lift, rect.w * 0.52f, 0x7A8B7657,
                    Theme.STYLE_DISPLAY, 0f);
        }
        if (hovered || selected) {
            border(c, rect.x, rect.y + lift, rect.w, rect.h, selected ? Theme.GOLD : 0x99C9A227);
        }
        if (ledger.isBookmarked(entry.id())) {
            float rw = Math.max(3f, rect.w * 0.15f);
            c.fill(rect.right() - rw - 1.5f, rect.y + lift, rect.right() - 1.5f, rect.y + lift + rect.h * 0.42f,
                    Theme.SEAL);
            c.fill(rect.right() - rw - 1.5f, rect.y + lift + rect.h * 0.42f, rect.right() - 1.5f,
                    rect.y + lift + rect.h * 0.50f, Theme.SEAL_DEEP);
        }
        if (entry.tier() > 0) {
            c.fill(rect.x + 0.5f, rect.bottom() + lift - 2f, rect.x + rect.w * 0.32f,
                    rect.bottom() + lift - 1f, Theme.rarity(entry.tier()));
        }
    }

    private static void scrollbar(Canvas c, BookLayout l, int count, BookUiState s) {
        float max = l.maxScroll(count);
        if (max <= 0.5f) {
            return;
        }
        float x = l.grid.right() + 4f;
        c.fill(x, l.grid.y, x + 1.4f, l.grid.bottom(), 0x22000000);
        float thumb = Math.max(10f, l.grid.h * (l.grid.h / (l.grid.h + max)));
        float t = Ease.clamp01(s.scroll / max);
        float y = l.grid.y + (l.grid.h - thumb) * t;
        c.fill(x, y, x + 1.4f, y + thumb, Theme.GOLD_DIM);
    }

    private static void searchField(Canvas c, BookLayout l, BookUiState s) {
        Rect search = l.search;
        c.fill(search.x, search.y, search.right(), search.bottom(), 0x22000000);
        c.fill(search.x, search.bottom() - 1, search.right(), search.bottom(), 0x33A8865A);
        lens(c, search.x + 5f, search.cy() - 2.5f);
        String value = s.search.isEmpty() ? "Search the ledger" : s.search;
        int color = s.search.isEmpty() ? 0xAA6E5A3E : Theme.INK;
        c.text(value, search.x + 14f, search.y + search.h * 0.74f, 6.9f, color, Theme.STYLE_BODY, 0.1f);
        if (s.searchFocused && ((int) (s.time * 2f) & 1) == 0) {
            float caret = search.x + 14f + c.textWidth(s.search, 6.9f, Theme.STYLE_BODY, 0.1f) + 1f;
            c.fill(caret, search.y + 4f, caret + 0.8f, search.bottom() - 4f, Theme.INK);
        }
        if (s.search.isEmpty() && !s.searchFocused) {
            c.text("/", search.right() - 9f, search.y + search.h * 0.74f, 6.4f, 0x778B7657,
                    Theme.STYLE_MEDIUM, 0f);
        }
    }

    // ------------------------------------------------------------------ detail

    private static void detail(Canvas c, BookLayout l, BookModel model, Ledger ledger, BookUiState s) {
        float in = Ease.outCubic(s.detail);
        Rect page = l.rightPage;
        c.fill(page.x, page.y, page.right(), page.bottom(), 0x2A2B2118);
        c.push();
        c.translate(0, (1 - in) * 8f);

        Rect card = page.inset(9);
        c.texture(Tex.PARCHMENT, card.x, card.y, card.w, card.h, 0xFFFFFFFF);
        c.fill(card.x, card.y, card.right(), card.y + 1, 0x33A8865A);
        border(c, card.x, card.y, card.w, card.h, 0x66A8865A);

        EntryView entry = find(model, s.selectedId);
        if (entry == null) {
            c.pop();
            return;
        }
        ChapterView chapter = model.chapter(entry.chapter());
        boolean recorded = ledger.isRecorded(entry.id());

        DetailMetrics m = DetailMetrics.compute(card,
                (text, size) -> c.textWidth(text, size, Theme.STYLE_TITLE, 0.1f),
                entry.name(), Theme.rarityName(entry.tier()),
                chapter.roman() + " - " + chapter.title(), recorded);

        c.text("< BACK", card.x + 9f, m.backBaseline, 5.4f, Theme.INK_SOFT, Theme.STYLE_TITLE, 0.8f);
        c.texture(Tex.SEAL, m.closeSeal.x, m.closeSeal.y, m.closeSeal.w, m.closeSeal.h, 0xBBFFFFFF);

        c.fill(m.icon.x, m.icon.y, m.icon.right(), m.icon.bottom(), recorded ? 0x1E000000 : 0x30000000);
        border(c, m.icon.x, m.icon.y, m.icon.w, m.icon.h, 0x55A8865A);
        if (recorded) {
            c.item(entry.id(), m.icon.x + 3f, m.icon.y + 3f, m.icon.w - 6f);
        } else {
            c.textCenter("?", m.icon.cx(), m.icon.bottom() - 7f, m.icon.w * 0.58f, 0x668B7657,
                    Theme.STYLE_DISPLAY, 0f);
        }

        for (int i = 0; i < m.nameLines.length; i++) {
            c.text(m.nameLines[i], m.nameX, m.nameBaseline + i * m.nameStep, m.nameSize, Theme.INK,
                    Theme.STYLE_TITLE, 0.1f);
        }
        chip(c, m.chipX, m.chipY, m.chipW, Theme.rarityName(entry.tier()), Theme.rarity(entry.tier()), entry.tier());
        if (m.showChapter) {
            c.text(chapter.roman() + " - " + chapter.title(), m.chapterX, m.chapterBaseline, 6.2f,
                    Theme.INK_SOFT, Theme.STYLE_MEDIUM, 0.1f);
        }

        float y = m.statsTop;
        if (recorded) {
            if (m.statCount > 0) {
                stat(c, m.statsX, m.statValueX, y, y + m.statValueDrop, m.statValueSize,
                        "RECORDED", stamp(ledger.firstSeen(entry.id())));
            }
            if (m.statCount > 1) {
                y += m.statsStep;
                int seen = Math.max(1, ledger.seen(entry.id()));
                stat(c, m.statsX, m.statValueX, y, y + m.statValueDrop, m.statValueSize,
                        "SIGHTINGS", seen + (seen == 1 ? " time" : " times"));
            }
            if (m.statCount > 2) {
                y += m.statsStep;
                stat(c, m.statsX, m.statValueX, y, y + m.statValueDrop, m.statValueSize,
                        "STACK", String.valueOf(entry.maxStack()));
            }
        } else {
            c.text("NOT YET RECORDED", m.statsX, y, m.compact ? 5.6f : 6.2f, Theme.SEAL,
                    Theme.STYLE_TITLE, 1.1f);
            if (m.statCount > 1) {
                y += m.statsStep + 1f;
                String[] lines = DetailMetrics.wrap(
                        (text, size) -> c.textWidth(text, size, Theme.STYLE_BODY, 0.1f),
                        "Hold this item once and the ledger writes a page for it forever.",
                        5.9f, card.w - 18f);
                for (String line : lines) {
                    if (y > m.button.y - 6f) {
                        break;
                    }
                    c.text(line, m.statsX, y, 5.9f, Theme.INK_SOFT, Theme.STYLE_BODY, 0.1f);
                    y += 8f;
                }
            }
            if (!m.compact) {
                c.textCenter("?", card.cx(), card.cy() + 26f, 56f, 0x0E2B2118, Theme.STYLE_DISPLAY, 0f);
            }
        }

        if (m.showNote && recorded) {
            c.text("Held once is enough. The ledger keeps it.", m.statsX, m.noteTop + 5f, 5.8f,
                    Theme.INK_FAINT, Theme.STYLE_BODY, 0.15f);
        }

        if (m.showProgress) {
            float chapterRatio = chapter.total() == 0 ? 0f : chapter.found(ledger) / (float) chapter.total();
            c.text("CHAPTER " + chapter.roman(), card.x + 9f, m.progress.y - 5f, 4.9f, Theme.INK_FAINT,
                    Theme.STYLE_TITLE, 1f);
            c.textRight(chapter.found(ledger) + " / " + chapter.total(), card.right() - 9f,
                    m.progress.y - 5f, 5.4f, Theme.INK_SOFT, Theme.STYLE_MEDIUM, 0f);
            c.fill(m.progress.x, m.progress.y, m.progress.right(), m.progress.bottom(), 0x338B7657);
            c.fill(m.progress.x, m.progress.y, m.progress.x + m.progress.w * chapterRatio,
                    m.progress.bottom(), Theme.GOLD);
        }

        boolean marked = ledger.isBookmarked(entry.id());
        c.fill(m.button.x, m.button.y, m.button.right(), m.button.bottom(), marked ? 0x2E94312A : 0x1A2B2118);
        border(c, m.button.x, m.button.y, m.button.w, m.button.h, marked ? Theme.SEAL : 0x66A8865A);
        c.textCenter(marked ? "MARKED" : "MARK THIS PAGE", m.button.cx(), m.button.y + m.button.h * 0.70f,
                6.2f, marked ? Theme.SEAL : Theme.INK, Theme.STYLE_TITLE, 1.1f);
        c.pop();
    }

    private static EntryView find(BookModel model, String id) {
        if (id == null) {
            return null;
        }
        for (ChapterView chapter : model.chapters()) {
            for (EntryView entry : chapter.entries()) {
                if (entry.id().equals(id)) {
                    return entry;
                }
            }
        }
        return null;
    }

    private static void stat(Canvas c, float x, float valueX, float labelY, float valueY,
                             float valueSize, String label, String value) {
        c.text(label, x, labelY, 5.6f, Theme.INK_FAINT, Theme.STYLE_TITLE, 1f);
        c.text(value, valueX, valueY, valueSize, Theme.INK, Theme.STYLE_MEDIUM, 0.1f);
    }

    private static void chip(Canvas c, float x, float y, float w, String text, int color, int tier) {
        c.fill(x, y, x + w, y + DetailMetrics.CHIP_H, Theme.alpha(color, 0.22f));
        border(c, x, y, w, DetailMetrics.CHIP_H, Theme.alpha(color, 0.85f));
        if (tier > 0) {
            c.texture(Tex.FOIL, x, y, w, DetailMetrics.CHIP_H, Theme.alpha(color, 0.35f));
        }
        c.text(text, x + 4f, y + 7.2f, DetailMetrics.CHIP_TEXT_SIZE, color, Theme.STYLE_TITLE,
                DetailMetrics.CHIP_TRACKING);
    }

    /** A silk bookmark with a cut V at the bottom, drawn in steps so the notch stays crisp. */
    private static void ribbon(Canvas c, float x, float y, float w, float h) {
        int notch = Math.max(2, Math.round(w * 0.55f));
        c.fill(x, y, x + w, y + h - notch, 0xFF8E2B22);
        c.fill(x + w * 0.15f, y, x + w * 0.35f, y + h - notch, 0x33FFE2D2);
        c.fill(x, y, x + 0.7f, y + h - notch, 0x66C9A227);
        c.fill(x + w - 0.7f, y, x + w, y + h - notch, 0x66C9A227);
        int steps = notch;
        for (int i = 0; i < steps; i++) {
            float t = i / (float) steps;
            float inset = (w / 2f) * t;
            float yy = y + h - notch + i;
            c.fill(x + inset, yy, x + w - inset, yy + 1, 0xFF7C241D);
        }
    }

    private static void lens(Canvas c, float x, float y) {
        c.fill(x + 1.2f, y, x + 3.8f, y + 0.7f, Theme.INK_FAINT);
        c.fill(x + 1.2f, y + 4.3f, x + 3.8f, y + 5f, Theme.INK_FAINT);
        c.fill(x, y + 1.2f, x + 0.7f, y + 3.8f, Theme.INK_FAINT);
        c.fill(x + 4.3f, y + 1.2f, x + 5f, y + 3.8f, Theme.INK_FAINT);
        c.fill(x + 0.7f, y + 0.7f, x + 1.4f, y + 1.4f, Theme.INK_FAINT);
        c.fill(x + 3.6f, y + 0.7f, x + 4.3f, y + 1.4f, Theme.INK_FAINT);
        c.fill(x + 0.7f, y + 3.6f, x + 1.4f, y + 4.3f, Theme.INK_FAINT);
        c.fill(x + 3.6f, y + 3.6f, x + 4.3f, y + 4.3f, Theme.INK_FAINT);
        c.fill(x + 4.2f, y + 4.2f, x + 7f, y + 5.2f, Theme.INK_FAINT);
    }

    private static void footer(Canvas c, BookLayout l, BookModel model, BookUiState s) {
        EntryView hovered = s.hoverId == null ? null : find(model, s.hoverId);
        if (hovered != null) {
            c.textCenter(hovered.name(), l.width / 2f, l.footerTextBaseline(), 6.6f, 0xCCE8DCC0,
                    Theme.STYLE_MEDIUM, 0.2f);
            return;
        }
        if (!l.showsHint()) {
            return;
        }
        String hint = s.open < 0.999f
                ? "V closes   -   CLICK or ENTER opens the cover"
                : "V closes   -   LEFT / RIGHT chapters   -   UP / DOWN scroll   -   / search";
        c.textCenter(hint, l.width / 2f, l.footer.y + 6f, 5.5f, 0x77E8DCC0, Theme.STYLE_MEDIUM, 0.8f);
    }

    // ------------------------------------------------------------------ primitives

    private static void rule(Canvas c, float x1, float x2, float y, int color) {
        c.fill(x1, y, x2, y, color);
        c.fill(x1 + (x2 - x1) * 0.42f, y + 1.2f, x1 + (x2 - x1) * 0.58f, y + 1.2f, Theme.alpha(color, 0.5f));
    }

    private static void border(Canvas c, float x, float y, float w, float h, int color) {
        c.fill(x, y, x + w, y + 1, color);
        c.fill(x, y + h - 1, x + w, y + h, color);
        c.fill(x, y, x + 1, y + h, color);
        c.fill(x + w - 1, y, x + w, y + h, color);
    }

    private static void goldFrame(Canvas c, Rect r, int color, float weight) {
        c.fill(r.x, r.y, r.right(), r.y + weight, color);
        c.fill(r.x, r.bottom() - weight, r.right(), r.bottom(), color);
        c.fill(r.x, r.y, r.x + weight, r.bottom(), color);
        c.fill(r.right() - weight, r.y, r.right(), r.bottom(), color);
    }

    private static String stamp(long epochMillis) {
        if (epochMillis <= 0) {
            return "unknown";
        }
        java.time.LocalDate date = java.time.Instant.ofEpochMilli(epochMillis)
                .atZone(java.time.ZoneId.systemDefault()).toLocalDate();
        String month = date.getMonth().getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ROOT);
        return date.getDayOfMonth() + " " + month + " " + date.getYear();
    }
}
