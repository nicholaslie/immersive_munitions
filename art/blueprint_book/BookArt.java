import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Draws the Blueprint Book's textures at 2 texture pixels per model pixel (32x32, mapped 1:1 onto the model, no
 * stretching), as a leather-bound book with brass corners and blueprint-blue pages.
 *   textures/block/blueprint_book_cover.png    the cover, 14x20 at the top left (a 7x10 board), its edges below it
 *   textures/block/blueprint_book_spine.png    the leather spine with two raised bands (16x16, 1 pixel per model pixel)
 *   textures/block/blueprint_book_pages.png    the page edges (16x16)
 *   textures/block/blueprint_book_spread.png   the open pages, left 13x19 at (0,0), right at (14,0) (6.5x9.5 each)
 * Blues are IE's blueprint item's own range.
 *
 *     java art/blueprint_book/BookArt.java                          write the mod's textures
 *     java art/blueprint_book/BookArt.java preview <out.png>        a sheet of the three covers and the pages
 */
public class BookArt {
    static final String OUT = "src/main/resources/assets/immersive_munitions/textures/";
    static final int[] BLUE = {0x1a3a6e, 0x1f4684, 0x2655a1, 0x2d5caa, 0x3263b3, 0x3a69b6, 0x4a78bf};
    static final int[] STEEL = {0x3a3d42, 0x5b6068, 0x80868f, 0xa7adb5, 0xc9ced4};
    static final int[] PAPER = {0xb9b3a3, 0xd6d0bf, 0xebe6d6, 0xf7f3e8};
    static final int[] WOOD = {0x2f2114, 0x4a3420, 0x664a2e, 0x7f5d39, 0x96714a};   // IE treated wood's browns
    static final int WHITE = 0xe4edf8, PALE = 0x9fbbe2, INK = 0x8fb0de;
    static final int CW = 14, CH = 20;          // cover board, in texture pixels
    static final int PW = 13, PH = 19;          // a page

    static BufferedImage img(int w, int h) { return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB); }
    static void px(BufferedImage im, int x, int y, int c) { if (x >= 0 && y >= 0 && x < im.getWidth() && y < im.getHeight()) im.setRGB(x, y, 0xff000000 | c); }
    static void rect(BufferedImage im, int x0, int y0, int x1, int y1, int c) { for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) px(im, x, y, c); }
    static void hline(BufferedImage im, int x0, int x1, int y, int c) { for (int x = x0; x <= x1; x++) px(im, x, y, c); }
    static void vline(BufferedImage im, int x, int y0, int y1, int c) { for (int y = y0; y <= y1; y++) px(im, x, y, c); }

    /** Blue bookcloth: a fine diagonal weave. */
    static void cloth(BufferedImage im, int x0, int y0, int x1, int y1) {
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++)
            px(im, x, y, (x + y) % 4 == 0 ? BLUE[2] : (x * 5 + y * 3) % 7 == 0 ? BLUE[4] : BLUE[3]);
    }

    /** Steel corner caps on a board, lit from the top left. */
    static void corners(BufferedImage im) {
        for (int y = 0; y < 3; y++) for (int x = 0; x < 3 - y; x++) {
            px(im, x, y, STEEL[3]); px(im, CW - 1 - x, y, STEEL[2]);
            px(im, x, CH - 1 - y, STEEL[2]); px(im, CW - 1 - x, CH - 1 - y, STEEL[1]);
        }
    }

    /** A small cartridge in outline, tip up, centred on cx, from y0 (tip) to y1 (base). */
    static void cartridge(BufferedImage im, int cx, int y0, int y1, int c) {
        px(im, cx, y0, c); px(im, cx - 1, y0 + 1, c); px(im, cx + 1, y0 + 1, c);
        vline(im, cx - 1, y0 + 2, y0 + 3, c); vline(im, cx + 1, y0 + 2, y0 + 3, c);   // bullet
        hline(im, cx - 2, cx + 2, y0 + 4, c);                                          // case mouth
        vline(im, cx - 2, y0 + 4, y1, c); vline(im, cx + 2, y0 + 4, y1, c);
        hline(im, cx - 2, cx + 2, y1, c); hline(im, cx - 3, cx + 3, y1 + 1, c);        // rim
    }

    // ---- covers (14x20 boards) ----

    /** A: blue cloth, steel corners, a white drafting frame with a cartridge and a title block. */
    static BufferedImage coverA() {
        BufferedImage im = img(32, 32);
        cloth(im, 0, 0, CW - 1, CH - 1);
        rect(im, 2, 2, 11, 2, WHITE); rect(im, 2, 17, 11, 17, WHITE); vline(im, 2, 2, 17, WHITE); vline(im, 11, 2, 17, WHITE);
        cartridge(im, 6, 4, 11, WHITE);
        hline(im, 3, 10, 14, PALE); hline(im, 6, 10, 15, PALE); vline(im, 6, 14, 16, PALE);   // title block
        corners(im);
        return edges(im, BLUE);
    }

    /** B: blue cloth, a riveted steel nameplate, a white gear below. */
    static BufferedImage coverB() {
        BufferedImage im = img(32, 32);
        cloth(im, 0, 0, CW - 1, CH - 1);
        rect(im, 2, 3, 11, 8, STEEL[2]); hline(im, 2, 11, 3, STEEL[3]); hline(im, 2, 11, 8, STEEL[1]); vline(im, 11, 3, 8, STEEL[1]);
        px(im, 3, 4, STEEL[4]); px(im, 10, 4, STEEL[4]); px(im, 3, 7, STEEL[4]); px(im, 10, 7, STEEL[4]);   // rivets
        hline(im, 5, 8, 5, STEEL[0]); hline(im, 4, 9, 6, STEEL[1]);                                       // stamped lettering
        int cx = 7, cy = 13;
        for (int y = 9; y <= 17; y++) for (int x = 2; x <= 12; x++) {
            double d = Math.hypot(x - cx + 0.5, y - cy + 0.5);
            if (d >= 2.0 && d < 3.1) px(im, x, y, WHITE);
        }
        int[][] teeth = {{6, 9}, {7, 9}, {6, 16}, {7, 16}, {2, 12}, {2, 13}, {11, 12}, {11, 13}, {3, 10}, {10, 10}, {3, 15}, {10, 15}};
        for (int[] t : teeth) px(im, t[0], t[1], WHITE);
        corners(im);
        return edges(im, BLUE);
    }

    /** C: treated-wood boards with a blueprint-blue panel set in, a white grid, steel corners. */
    static BufferedImage coverC() {
        BufferedImage im = img(32, 32);
        for (int y = 0; y < CH; y++) for (int x = 0; x < CW; x++)
            px(im, x, y, WOOD[(y % 5 == 0) ? 1 : (x + y * 3) % 7 == 0 ? 3 : 2]);
        rect(im, 2, 2, 11, 17, BLUE[3]);
        for (int y = 2; y <= 17; y++) for (int x = 2; x <= 11; x++) if ((x - 2) % 3 == 0 || (y - 2) % 3 == 0) px(im, x, y, BLUE[4]);
        hline(im, 2, 11, 2, BLUE[1]); vline(im, 2, 2, 17, BLUE[1]); hline(im, 2, 11, 17, BLUE[5]); vline(im, 11, 2, 17, BLUE[5]);
        cartridge(im, 6, 5, 12, WHITE);
        corners(im);
        return edges(im, WOOD);
    }

    // the Blueprint Book screen's cover cloth (option D)
    static final int[] NAVY = {0x12213b, 0x1a2d4f, 0x1f355b, 0x223a63, 0x2a4673, 0x3a5a8f};

    /** D: navy bookcloth as on the book's screen with steel corners; style 1 adds a small pale cartridge. */
    static BufferedImage coverD(int style) {
        BufferedImage im = img(32, 32);
        for (int y = 0; y < CH; y++) for (int x = 0; x < CW; x++)
            px(im, x, y, (x + y) % 2 == 0 ? NAVY[3] : NAVY[2]);
        if (style == 1) cartridge(im, 6, 6, 13, PALE);   // 1: a small cartridge stamped in pale ink; 0: plain cloth
        corners(im);
        return edges(im, NAVY);
    }

    // ---- the leather binding (option E): brown leather, brass corners, blueprint-blue pages ----
    static final int[] LEATHER = {0x24150b, 0x34200f, 0x472c17, 0x56361d, 0x654026, 0x7a4f31};
    static final int[] BRASS = {0x5e4318, 0x8c6a2c, 0xb48d42, 0xd9b765, 0xf0d78f};

    static int hash(int x, int y) { int h = x * 374761393 + y * 668265263; h = (h ^ (h >>> 13)) * 1274126177; return (h ^ (h >>> 16)) & 0x7fffffff; }

    /** Leather grain: a mottled brown, darker pits and the odd lighter fleck. */
    static void leather(BufferedImage im, int x0, int y0, int x1, int y1) {
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
            int h = hash(x, y) % 13;
            px(im, x, y, h < 2 ? LEATHER[2] : h == 12 ? LEATHER[4] : LEATHER[3]);
        }
    }

    /** Brass corner caps, lit from the top left. */
    static void brassCorners(BufferedImage im) {
        for (int y = 0; y < 3; y++) for (int x = 0; x < 3 - y; x++) {
            px(im, x, y, BRASS[3]); px(im, CW - 1 - x, y, BRASS[2]);
            px(im, x, CH - 1 - y, BRASS[2]); px(im, CW - 1 - x, CH - 1 - y, BRASS[1]);
        }
        px(im, 0, 0, BRASS[4]);
    }

    /** A 1-pixel ruled frame, its top and left edges lit and bottom and right shaded (tooled into the leather). */
    static void frame(BufferedImage im, int x0, int y0, int x1, int y1, int lit, int shade) {
        hline(im, x0, x1, y0, lit); vline(im, x0, y0, y1, lit);
        hline(im, x0 + 1, x1, y1, shade); vline(im, x1, y0 + 1, y1, shade);
    }

    /** A riveted brass nameplate, x0..x1, y0..y1, with a stamped title line. */
    static void plate(BufferedImage im, int x0, int y0, int x1, int y1) {
        rect(im, x0, y0, x1, y1, BRASS[2]);
        hline(im, x0, x1, y0, BRASS[3]); vline(im, x0, y0, y1, BRASS[3]);
        hline(im, x0 + 1, x1, y1, BRASS[1]); vline(im, x1, y0 + 1, y1, BRASS[1]);
        hline(im, x0 + 2, x1 - 2, (y0 + y1) / 2, BRASS[0]);                // the title, stamped in
        hline(im, x0 + 3, x1 - 3, (y0 + y1) / 2 + 1, BRASS[1]);
        hline(im, x0 + 1, x1 + 1, y1 + 1, LEATHER[2]); px(im, x1 + 1, y1, LEATHER[2]);   // its shadow on the leather
    }

    /**
     * E: leather boards. style 0: a gilt (brass) ruled frame with a small lozenge; 1: a blind-tooled frame and a brass
     * nameplate; 2: a gilt frame and the nameplate.
     */
    static BufferedImage coverE(int style) {
        BufferedImage im = img(32, 32);
        leather(im, 0, 0, CW - 1, CH - 1);
        if (style == 1) frame(im, 2, 2, CW - 3, CH - 3, LEATHER[1], LEATHER[5]);
        else frame(im, 2, 2, CW - 3, CH - 3, BRASS[3], BRASS[1]);
        if (style == 0) {
            hline(im, 6, 7, 8, BRASS[3]); hline(im, 5, 8, 9, BRASS[3]); hline(im, 5, 8, 10, BRASS[2]); hline(im, 6, 7, 11, BRASS[1]);
            px(im, 6, 9, BRASS[4]);
        } else plate(im, 4, 5, 9, 8);
        brassCorners(im);
        for (int x = 0; x < CW; x++) px(im, x, CH - 1, LEATHER[1]);         // the board's edge (uv rows 9.5..10)
        return im;
    }

    /** The leather spine: raised bands across it at a fifth and four fifths of its length. */
    static BufferedImage spineE() {
        BufferedImage im = img(16, 16);
        leather(im, 0, 0, 15, 15);
        for (int i = 0; i < 16; i++) {
            px(im, 2, i, LEATHER[5]); px(im, 3, i, LEATHER[1]); px(im, 7, i, LEATHER[5]); px(im, 8, i, LEATHER[1]);   // on its sides (u = length)
        }
        px(im, 0, 2, LEATHER[5]); px(im, 0, 3, LEATHER[1]); px(im, 0, 7, LEATHER[5]); px(im, 0, 8, LEATHER[1]);       // and its top (v = length)
        return im;
    }

    /** Page edges for D: a stack of blueprint sheets, blueprint blue. */
    static BufferedImage pagesD() {
        BufferedImage im = img(16, 16);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) px(im, x, y, y % 2 == 0 ? BLUE[3] : BLUE[2]);
        for (int x = 0; x < 16; x += 5) for (int y = 0; y < 16; y++) if ((x + y) % 4 == 0) px(im, x, y, BLUE[1]);
        return im;
    }

    /** The board's edges, from the bottom rows of its 14x20: the models take them from uv rows 9.5..10. */
    static BufferedImage edges(BufferedImage im, int[] ramp) {
        for (int x = 0; x < CW; x++) { px(im, x, CH - 1, ramp[1]); }
        return im;
    }

    static BufferedImage pages() {
        BufferedImage im = img(16, 16);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) px(im, x, y, PAPER[y % 2 == 0 ? 2 : 1]);
        for (int x = 0; x < 16; x += 5) for (int y = 0; y < 16; y++) if ((x + y) % 4 == 0) px(im, x, y, PAPER[0]);
        return im;
    }

    // ---- the open pages (each 13x19) ----

    static void page(BufferedImage im, int ox) {
        for (int y = 0; y < PH; y++) for (int x = 0; x < PW; x++)
            px(im, ox + x, y, (x % 3 == 1 || y % 3 == 1) ? BLUE[4] : BLUE[3]);   // drafting grid
        hline(im, ox + 1, ox + PW - 2, 1, PALE); hline(im, ox + 1, ox + PW - 2, PH - 2, PALE);   // margin
        vline(im, ox + 1, 1, PH - 2, PALE); vline(im, ox + PW - 2, 1, PH - 2, PALE);
        rect(im, ox + PW - 7, PH - 5, ox + PW - 2, PH - 2, BLUE[2]);                              // title block
        hline(im, ox + PW - 7, ox + PW - 2, PH - 5, PALE); vline(im, ox + PW - 7, PH - 5, PH - 2, PALE);
        hline(im, ox + PW - 6, ox + PW - 3, PH - 4, INK); hline(im, ox + PW - 6, ox + PW - 4, PH - 3, INK);
    }

    static BufferedImage spread() {
        BufferedImage im = img(32, 32);
        page(im, 0);
        page(im, 14);
        // left page: a cartridge, side view, with its centre line and a height dimension
        cartridge(im, 5, 3, 11, WHITE);
        for (int y = 3; y <= 12; y += 2) px(im, 5, y, PALE);
        vline(im, 9, 3, 12, INK); px(im, 8, 3, INK); px(im, 10, 3, INK); px(im, 8, 12, INK); px(im, 10, 12, INK);
        // right page: the case head in section (rim, case, primer) with a width dimension
        int cx = 14 + 6, cy = 7;
        for (int y = 2; y <= 13; y++) for (int x = 14 + 1; x < 14 + PW - 1; x++) {
            double d = Math.hypot(x - cx, y - cy);
            if (d >= 3.6 && d < 4.4) px(im, x, y, WHITE);
            else if (d >= 1.6 && d < 2.3) px(im, x, y, PALE);
        }
        px(im, cx, cy, WHITE);
        hline(im, cx - 4, cx + 4, 13, INK); px(im, cx - 4, 12, INK); px(im, cx + 4, 12, INK);
        return im;
    }

    /** The inventory icon (16x16): the closed binder seen from above, pages at the right and bottom. */
    static BufferedImage icon(BufferedImage cover) {
        // drawn for 16x16 rather than shrunk from the cover: treated-wood board, blue panel, a cartridge, steel spine
        BufferedImage im = img(16, 16);
        rect(im, 3, 3, 14, 14, PAPER[2]); hline(im, 3, 14, 14, PAPER[0]); vline(im, 14, 3, 14, PAPER[0]);   // pages
        for (int y = 4; y < 14; y += 2) px(im, 13, y, PAPER[1]);
        for (int y = 1; y <= 13; y++) for (int x = 2; x <= 12; x++) px(im, x, y, WOOD[y % 4 == 0 ? 1 : (x + y) % 5 == 0 ? 3 : 2]);
        rect(im, 4, 3, 10, 11, BLUE[3]); hline(im, 4, 10, 3, BLUE[1]); vline(im, 4, 3, 11, BLUE[1]);
        hline(im, 4, 10, 11, BLUE[5]); vline(im, 10, 3, 11, BLUE[5]);
        px(im, 7, 4, WHITE); px(im, 6, 5, WHITE); px(im, 7, 5, WHITE); px(im, 8, 5, WHITE);   // the bullet
        rect(im, 6, 6, 8, 9, WHITE); hline(im, 5, 9, 10, WHITE);                              // the case and rim
        px(im, 2, 1, STEEL[3]); px(im, 12, 1, STEEL[2]); px(im, 2, 13, STEEL[2]); px(im, 12, 13, STEEL[1]);
        vline(im, 0, 1, 13, STEEL[1]); vline(im, 1, 1, 13, STEEL[2]);                         // steel spine
        hline(im, 0, 12, 0, WOOD[0]); hline(im, 0, 12, 14, WOOD[0]); vline(im, 13, 1, 13, WOOD[0]);
        hline(im, 2, 15, 15, 0x6f6a5d); vline(im, 15, 2, 15, 0x6f6a5d);
        return im;
    }

    public static void main(String[] a) throws Exception {
        if (a.length > 0 && a[0].equals("preview")) { preview(a[1]); return; }
        if (a.length > 0 && a[0].equals("textures")) {   // textures <dir>: the leather covers (E), spine and blue page edges, for 3D previews
            File d = new File(a[1]); d.mkdirs();
            for (int i = 0; i < 3; i++) ImageIO.write(coverE(i), "png", new File(d, "cover" + i + ".png"));
            ImageIO.write(spineE(), "png", new File(d, "spine.png"));
            ImageIO.write(pagesD(), "png", new File(d, "pages.png"));
            ImageIO.write(spread(), "png", new File(d, "spread.png"));
            return;
        }
        // the book as shipped: leather boards with a tooled frame and a brass nameplate (E2), a leather spine, blueprint
        // pages. The inventory icon is the 3D model, so there is no item texture.
        ImageIO.write(coverE(1), "png", new File(OUT + "block/blueprint_book_cover.png"));
        ImageIO.write(spineE(), "png", new File(OUT + "block/blueprint_book_spine.png"));
        ImageIO.write(pagesD(), "png", new File(OUT + "block/blueprint_book_pages.png"));
        ImageIO.write(spread(), "png", new File(OUT + "block/blueprint_book_spread.png"));
        System.out.println("wrote the Blueprint Book textures");
    }

    /** The covers as they sit on the closed book, and the open spread, at 8x (each model pixel 16 screen pixels). */
    static void preview(String out) throws Exception {
        int s = 12, pad = 40;
        BufferedImage[] covers = {coverA(), coverB(), coverC()};
        BufferedImage spread = spread();
        int w = pad + 3 * (CW * s + pad) + (2 * PW + 2) * s + pad, h = CH * s + 2 * pad + 60;
        BufferedImage sheet = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = sheet.createGraphics();
        g.setColor(new java.awt.Color(0x2b2b2b)); g.fillRect(0, 0, w, h);
        g.setColor(java.awt.Color.WHITE); g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 18));
        String[] names = {"A  drafting frame", "B  nameplate and gear", "C  treated wood"};
        for (int i = 0; i < 3; i++) {
            int x0 = pad + i * (CW * s + pad);
            g.setColor(java.awt.Color.WHITE); g.drawString(names[i], x0, pad + 20 + CH * s + 26);
            for (int y = 0; y < CH; y++) for (int x = 0; x < CW; x++) { g.setColor(new java.awt.Color(covers[i].getRGB(x, y), true)); g.fillRect(x0 + x * s, pad + 20 + y * s, s, s); }
        }
        int x0 = pad + 3 * (CW * s + pad);
        g.setColor(java.awt.Color.WHITE); g.drawString("open pages", x0, pad + 20 + CH * s + 26);
        for (int y = 0; y < PH; y++) for (int x = 0; x < 2 * PW + 2; x++) {
            int c = spread.getRGB(x, y);
            if ((c >>> 24) == 0) continue;
            g.setColor(new java.awt.Color(c, true)); g.fillRect(x0 + x * s, pad + 20 + y * s, s, s);
        }
        ImageIO.write(sheet, "png", new File(out));
    }
}
