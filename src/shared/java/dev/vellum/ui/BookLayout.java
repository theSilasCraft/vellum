package dev.vellum.ui;

/** Geometry for the open book. Pure math: unit tested at several window sizes. */
public final class BookLayout {

    public static final float GRID_GAP = 3f;

    public final int width;
    public final int height;
    public final Rect book;
    public final Rect leftPage;
    public final Rect rightPage;
    public final Rect chapterList;
    public final Rect grid;
    public final Rect search;
    public final Rect footer;

    public BookLayout(int width, int height) {
        this.width = width;
        this.height = height;

        float bookH = Math.min(height - 20f, Math.min(430f, Math.max(210f, height * 0.88f)));
        float bookW = bookH * 1.47f;
        if (bookW > width - 26f) {
            bookW = Math.max(140f, width - 26f);
            bookH = bookW / 1.47f;
        }
        float bx = Math.round((width - bookW) / 2f);
        float by = Math.round((height - bookH) / 2f) - 1f;
        this.book = new Rect(bx, by, bookW, bookH);

        float pad = Math.max(7f, Math.min(15f, bookH * 0.043f));
        Rect inner = book.inset(pad);
        float gutter = Math.max(5f, bookW * 0.014f);
        float pageW = (inner.w - gutter) / 2f;
        this.leftPage = new Rect(inner.x, inner.y, pageW, inner.h);
        this.rightPage = new Rect(inner.x + pageW + gutter, inner.y, pageW, inner.h);

        float side = Math.max(9f, Math.min(18f, pageW * 0.085f));
        float header = leftPage.h < 190f ? 28f : Math.min(inner.h * 0.34f, 96f);
        this.chapterList = new Rect(leftPage.x + side, leftPage.y + header,
                leftPage.w - side * 2f, Math.max(30f, leftPage.h * 0.47f));

        float gridTop = rightPage.y + Math.min(inner.h * 0.29f, 78f);
        this.grid = new Rect(rightPage.x + side, gridTop, rightPage.w - side * 2f,
                Math.max(20f, rightPage.bottom() - gridTop - 36f));
        this.search = new Rect(grid.x, rightPage.bottom() - 30f, grid.w, 17f);
        this.footer = new Rect(0, book.bottom() + 7f, width, 12f);
    }

    /** True only when the hint line fits below the book; at 320x180 and 360x200 it does not. */
    public boolean showsHint() {
        return footer.y + 8f <= height;
    }

    /** Baseline for the hover name: below the book when the hint fits, inside it when it does not. */
    public float footerTextBaseline() {
        return showsHint() ? footer.y + 6f : book.bottom() - 4f;
    }

    /** Always divides the list into ten rows, so every chapter stays reachable on small windows. */
    public float chapterRowHeight() {
        return Math.max(6f, Math.min(16f, chapterList.h / 10f));
    }

    public Rect chapterRow(int index, float scroll) {
        float rowH = chapterRowHeight();
        return new Rect(chapterList.x, chapterList.y + index * rowH - scroll, chapterList.w, rowH - 0.6f);
    }

    public int chapterRowAt(double mouseX, double mouseY, float scroll) {
        if (!chapterList.contains(mouseX, mouseY)) {
            return -1;
        }
        float rowH = chapterRowHeight();
        int index = (int) Math.floor((mouseY - chapterList.y + scroll) / rowH);
        if (index < 0 || index > 9) {
            return -1;
        }
        Rect row = chapterRow(index, scroll);
        return row.contains(mouseX, mouseY) ? index : -1;
    }

    public int columns() {
        return Math.max(3, Math.min(12, Math.round(grid.w / 27f)));
    }

    public float cell() {
        int columns = columns();
        return Math.max(11f, (grid.w - (columns - 1) * GRID_GAP) / columns);
    }

    public int rows() {
        float cell = cell();
        return Math.max(1, (int) Math.floor((grid.h + GRID_GAP) / (cell + GRID_GAP)));
    }

    public int pageSize() {
        return columns() * rows();
    }

    public Rect cellRect(int index, float scroll) {
        float cell = cell();
        int columns = columns();
        int col = index % columns;
        int row = index / columns;
        return new Rect(grid.x + col * (cell + GRID_GAP),
                grid.y + row * (cell + GRID_GAP) - scroll, cell, cell);
    }

    public int cellAt(double mouseX, double mouseY, float scroll) {
        if (!grid.contains(mouseX, mouseY)) {
            return -1;
        }
        float cell = cell();
        int columns = columns();
        int col = (int) Math.floor((mouseX - grid.x) / (cell + GRID_GAP));
        int row = (int) Math.floor((mouseY - grid.y + scroll) / (cell + GRID_GAP));
        if (col < 0 || col >= columns || row < 0) {
            return -1;
        }
        int index = row * columns + col;
        return cellRect(index, scroll).contains(mouseX, mouseY) ? index : -1;
    }

    public float maxScroll(int itemCount) {
        int rows = rows();
        int totalRows = (itemCount + columns() - 1) / columns();
        return Math.max(0, (totalRows - rows) * (cell() + GRID_GAP));
    }
}
