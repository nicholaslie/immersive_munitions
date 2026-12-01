package dev.immersive_munitions.book;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Where everything sits on the Blueprint Binder's screen, shared by the menu (its first slot positions) and the screen.
 * A leather-bound book: the index sheet at the top (the title, then each group's heading and its slots in rows of 9),
 * a stitched band, then the inventory sheet with the player's inventory where the Ammunition Assembler has it.
 * <p>
 * The index is a list of lines (a heading, or a row of slots). If it's taller than the space it's given, it shows as
 * many whole lines as fit from a first line, with a scrollbar beside it, and the book is wider to make room.
 */
public final class BookLayout {
    public static final int WIDTH = 176, LEFT = 8, SHEET = 5, FIRST_HEADER = 20, HEADER = 12, ROW = 18, GROUP_GAP = 4;
    public static final int BAND = 8, INVENTORY_HEIGHT = 95, SCROLL_EXTRA = 14, BAR_X = 173, BAR_WIDTH = 8;
    private static final int HIDDEN = -10000;

    /** A heading (group set, slots empty) or a row of slots (first..first+count-1). */
    public record Line(String group, int first, int count, int height) {
        boolean header() {
            return group != null;
        }
    }

    /** A heading as placed on screen. */
    public record Header(String group, int y) {}

    private final int types;
    private final List<Line> lines = new ArrayList<>();
    private final int view;            // the index's visible height, from FIRST_HEADER
    private final boolean scrolls;
    private final int maxFirst;        // the last first line that still fills the view

    /** @param maxView the most height the index may take, below the title (Integer.MAX_VALUE: all of it) */
    public static BookLayout of(BookIndex index, int maxView) {
        return new BookLayout(index, maxView);
    }

    private BookLayout(BookIndex index, int maxView) {
        types = index.types().size();
        List<String> groups = index.groups();
        for (int i = 0; i < types; ) {
            String group = groups.get(i);
            int end = i;
            while (end < types && groups.get(end).equals(group)) end++;
            lines.add(new Line(group, i, 0, HEADER));
            for (int k = i; k < end; k += 9) {
                boolean last = k + 9 >= end;
                lines.add(new Line(null, k, Math.min(9, end - k), ROW + (last ? GROUP_GAP : 0)));
            }
            i = end;
        }
        int total = lines.stream().mapToInt(Line::height).sum();
        scrolls = total > Math.max(maxView, ROW + HEADER);
        view = scrolls ? Math.max(maxView, ROW + HEADER) : Math.max(total, 10);
        int first = lines.size(), h = 0;
        while (first > 0 && h + lines.get(first - 1).height() <= view) h += lines.get(--first).height();
        maxFirst = scrolls ? first : 0;
    }

    public int width() {
        return WIDTH + (scrolls ? SCROLL_EXTRA : 0);
    }

    public int height() {
        return inventoryTop() + INVENTORY_HEIGHT;
    }

    public boolean scrolls() {
        return scrolls;
    }

    public int lineCount() {
        return lines.size();
    }

    public int maxFirst() {
        return maxFirst;
    }

    public int clampFirst(int first) {
        return Math.max(0, Math.min(maxFirst, first));
    }

    /** The index sheet runs from SHEET down to here; the stitched band below it, then the inventory sheet. */
    public int indexBottom() {
        return FIRST_HEADER + view;
    }

    public int inventoryTop() {
        return indexBottom() + BAND;
    }

    /** The player's inventory: 3 rows, then the hotbar 4 lower, as on the Ammunition Assembler; centred in the book. */
    public int inventoryLeft() {
        return (width() - 162) / 2 + 1;
    }

    public int inventorySlotsTop() {
        return inventoryTop() + 12;
    }

    /** The scrollbar's track, inside the index sheet at its right: top y and height. */
    public int barTop() {
        return FIRST_HEADER - 2;
    }

    public int barHeight() {
        return view;
    }

    /** Lays the index out from line {@code first}: each type's slot position (HIDDEN if out of view), and headings. */
    public Placement place(int first) {
        int[] xs = new int[types], ys = new int[types];
        Arrays.fill(xs, HIDDEN);
        Arrays.fill(ys, HIDDEN);
        List<Header> headers = new ArrayList<>();
        int y = FIRST_HEADER, bottom = FIRST_HEADER + view;
        for (int i = clampFirst(first); i < lines.size(); i++) {
            Line line = lines.get(i);
            int drawn = line.header() ? HEADER : ROW;      // a row's gap below may run past the view
            if (y + drawn > bottom) break;
            if (line.header()) headers.add(new Header(line.group(), y));
            else for (int k = 0; k < line.count(); k++) {
                xs[line.first() + k] = LEFT + k * 18;
                ys[line.first() + k] = y;
            }
            y += line.height();
        }
        return new Placement(xs, ys, headers);
    }

    public record Placement(int[] slotX, int[] slotY, List<Header> headers) {
        public boolean visible(int i) {
            return slotX[i] != HIDDEN;
        }
    }
}
