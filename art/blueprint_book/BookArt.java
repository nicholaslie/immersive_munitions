import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Draws the Blueprint Binder's textures, as a leather-bound ledger with brass corners and blueprint pages. The leather and
 * brass are pixel art at 2 texture pixels per model pixel, enlarged HI (16) times without smoothing; the blueprints, page
 * edges and spine plate are drawn finely at that resolution (512x512 textures, uv 0..16 as usual).
 *   textures/block/blueprint_book_cover.png    the board (uv 0..7 x 0..10) with a blueprint panel in its recess (texels
 *                                              x 2-11, y 2-17), brass triangles at the fore-edge corners; its edges at uv
 *                                              rows 10..10.5 (head and tail) and 10.5..11 (fore-edge, 10 long); the
 *                                              raised corner cap's art at uv [8,0,9.5,1.5]
 *   textures/block/blueprint_book_spine.png    the spine: its back, top and ends, raised brass bands, the title plate at
 *                                              uv [0,8,9,10.2]
 *   textures/block/blueprint_book_pages.png    the page edges, one fine line per sheet (256x256)
 *   textures/block/blueprint_book_spread.png   the open pages, left 13x19 texels at (0,0), right at (14,0), the gutter
 *                                              between them
 *   textures/block/blueprint_book_fold.png     the end of the open book's fold, uv [0,0,16,8]
 * The models (models/block/blueprint_book_{closed,open}.json) are written by hand to match. Blues are IE's blueprint
 * item's own range.
 *
 *     java art/blueprint_book/BookArt.java                          write the mod's textures
 *     java art/blueprint_book/BookArt.java hires <dir>              the same textures, with page-edge variants, to a folder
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

    // the Blueprint Binder screen's cover cloth (option D)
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
        // the board's edge, in its own row below the board (uv rows 10..10.5) so the brass corners keep the board's last
        // row; brass at both ends, the corner caps folding over the edge
        for (int x = 0; x < CW; x++) px(im, x, CH, LEATHER[1]);
        px(im, 0, CH, BRASS[2]); px(im, CW - 1, CH, BRASS[1]);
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

    // ---- high resolution (HI texture pixels per texel): the blueprint cover and the open pages, drawn as a draughtsman would ----
    static final int HI = 16;

    /** Each pixel as a k x k block (the leather and brass stay pixel art). */
    static BufferedImage upscale(BufferedImage im, int k) {
        BufferedImage o = img(im.getWidth() * k, im.getHeight() * k);
        for (int y = 0; y < o.getHeight(); y++) for (int x = 0; x < o.getWidth(); x++) o.setRGB(x, y, im.getRGB(x / k, y / k));
        return o;
    }

    /** A drafting grid over x0..x0+w-1, y0..y0+h-1: fine lines every texel, heavier every 4, a light border. */
    static void grid(BufferedImage im, int x0, int y0, int w, int h) {
        int minor = Math.max(1, HI / 16), major = Math.max(2, HI / 8);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int c = BLUE[3];
            if (x % (4 * HI) < major || y % (4 * HI) < major) c = PALE;
            else if (x % HI < minor || y % HI < minor) c = INK;
            if (x < major || y < major || w - 1 - x < major || h - 1 - y < major) c = PALE;
            px(im, x0 + x, y0 + y, c);
        }
    }

    /**
     * The cover: leather boards with brass corners and a blueprint panel filling most of it (texels x 2-11, y 2-17). The model
     * sets the panel into a real recess (the board's frame stands a quarter pixel above it), so no tooled lines are painted.
     */
    static BufferedImage coverHi() { return coverHi("exploded"); }

    /** The cover with a drawing on its blueprint panel: "assembler", "exploded", or null for the bare grid. */
    static BufferedImage coverHi(String drawing) {
        BufferedImage im = img(32, 32);
        leather(im, 0, 0, CW - 1, CH - 1);
        // the board's edges: uv rows 10..10.5 for the head and tail (brass only at the fore-edge end, u 6.5..7) and rows
        // 10.5..11, 10 wide, for the fore-edge itself (brass at both ends). Only the outer corners are capped, as on a real binding:
        // the corners at the spine sit in the joint and never wear.
        for (int x = 0; x < CW; x++) px(im, x, CH, LEATHER[1]);
        for (int x = 0; x < 20; x++) px(im, x, CH + 1, LEATHER[1]);   // the fore-edge runs the board's full 10 pixels, uv [0,10.5,10,11]
        // the caps fold over the board's edges as one piece, so the edges carry brass as far as the triangles' legs (3 texels)
        hline(im, CW - 3, CW - 1, CH, BRASS[2]); hline(im, 0, 2, CH + 1, BRASS[2]); hline(im, 17, 19, CH + 1, BRASS[2]);
        BufferedImage hi = upscale(im, HI);
        grid(hi, 2 * HI, 2 * HI, 10 * HI, 16 * HI);
        if ("assembler".equals(drawing)) coverAssembler(hi, 2 * HI, 2 * HI);
        if ("exploded".equals(drawing)) coverExploded(hi, 2 * HI, 2 * HI);
        int L = 3 * HI;                                             // the corner caps' legs: 3 texels (1.5 model pixels)
        triangle(hi, CW * HI, 0, -1, 1, L, false); triangle(hi, CW * HI, CH * HI, -1, -1, L, false);   // the fore-edge corners (u = 7)
        triangle(hi, 8 * 32, 0, 1, 1, L, true);                     // the raised cap's own art, uv [8,0,9.5,1.5], clear off the brass
        return hi;
    }

    // ---- the cover's blueprint: the panel is 160x256 texture pixels, read with the spine on the left, the head at the top ----

    static void text(java.awt.Graphics2D g, String s, double x, double y, int size, boolean bold, int c) {
        g.setColor(col(c)); g.setFont(new java.awt.Font(java.awt.Font.MONOSPACED, bold ? java.awt.Font.BOLD : java.awt.Font.PLAIN, size));
        g.drawString(s, (float) x, (float) y);
    }

    /** A numbered balloon at (x, y) with a leader line to (tx, ty) ending in a dot, as on an assembly drawing. */
    static void balloon(java.awt.Graphics2D g, double x, double y, int n, double tx, double ty) {
        stroke(g, PALE, 1.1f); line(g, x - 6, y, tx, ty);
        g.setColor(col(PALE)); g.fill(new java.awt.geom.Ellipse2D.Double(tx - 1.8, ty - 1.8, 3.6, 3.6));
        g.setColor(col(BLUE[3])); g.fill(new java.awt.geom.Ellipse2D.Double(x - 6, y - 6, 12, 12));
        stroke(g, WHITE, 1.4f); g.draw(new java.awt.geom.Ellipse2D.Double(x - 6, y - 6, 12, 12));
        g.setFont(new java.awt.Font(java.awt.Font.MONOSPACED, java.awt.Font.BOLD, 9));
        java.awt.FontMetrics fm = g.getFontMetrics(); String s = String.valueOf(n);
        g.setColor(col(WHITE)); g.drawString(s, (float) (x - fm.stringWidth(s) / 2.0), (float) (y + 3.2));
    }

    /** A title block across the panel's foot: the drawing's name, its number and scale. */
    static void titleBlock(java.awt.Graphics2D g, double x, double y, double w, String title, String sub, String no, String scale) {
        g.setColor(col(BLUE[2])); g.fill(new java.awt.geom.Rectangle2D.Double(x, y, w, 34));
        stroke(g, WHITE, 1.6f); g.draw(new java.awt.geom.Rectangle2D.Double(x, y, w, 34));
        stroke(g, PALE, 1f); line(g, x, y + 21, x + w, y + 21); line(g, x + w - 34, y + 21, x + w - 34, y + 34);
        text(g, title, x + 4, y + 10, 9, true, WHITE);
        text(g, sub, x + 4, y + 18.5, 8, false, PALE);
        text(g, no, x + 4, y + 31, 8, false, PALE); text(g, scale, x + w - 30, y + 31, 8, false, PALE);
    }

    /**
     * 1: the Ammunition Assembler's general arrangement, in plan: its 2x3-block frame, the belt down its middle with
     * casings riding it, the powder hopper and the projectile feeder over the belt, in and out, numbered stations, the
     * frame's dimensions, a detail of a casing filling under the hopper, and the title block.
     */
    static void coverAssembler(BufferedImage im, int ox, int oy) {
        java.awt.Graphics2D g = pen(im);
        g.translate(ox, oy);
        double fx0 = 24, fx1 = 94, fy0 = 26, fy1 = 131, cx = (fx0 + fx1) / 2;   // the frame: 2 blocks by 3, 35 pixels a block
        // the belt: its bed, rollers across it, casings riding it (the last two loaded)
        g.setColor(col(BLUE[2])); g.fill(new java.awt.geom.Rectangle2D.Double(cx - 10, fy0, 20, fy1 - fy0));
        stroke(g, INK, 1f); for (double y = fy0 + 4; y < fy1; y += 6) line(g, cx - 10, y, cx + 10, y);
        stroke(g, WHITE, 1.4f); line(g, cx - 10, fy0, cx - 10, fy1); line(g, cx + 10, fy0, cx + 10, fy1);
        double[] cas = {38, 60, 84, 106, 122};
        for (int i = 0; i < cas.length; i++) {
            g.setColor(col(BLUE[4])); g.fill(new java.awt.geom.Ellipse2D.Double(cx - 4.5, cas[i] - 4.5, 9, 9));
            stroke(g, WHITE, 1.3f); g.draw(new java.awt.geom.Ellipse2D.Double(cx - 4.5, cas[i] - 4.5, 9, 9));
            if (i >= 3) { g.setColor(col(WHITE)); g.fill(new java.awt.geom.Ellipse2D.Double(cx - 2, cas[i] - 2, 4, 4)); }
        }
        // the frame and its block modules
        stroke(g, WHITE, 2.2f); g.draw(new java.awt.geom.Rectangle2D.Double(fx0, fy0, fx1 - fx0, fy1 - fy0));
        dashed(g, PALE, 1f, 4, 3); line(g, fx0, fy0 + 35, fx1, fy0 + 35); line(g, fx0, fy0 + 70, fx1, fy0 + 70); line(g, cx, fy0, cx, fy0 + 2);
        // the powder hopper over the belt: a funnel seen from above
        double hy = 60;
        stroke(g, WHITE, 1.6f); g.draw(new java.awt.geom.Rectangle2D.Double(cx - 15, hy - 12, 30, 24));
        stroke(g, PALE, 1.1f); line(g, cx - 15, hy - 12, cx - 4, hy - 3); line(g, cx + 15, hy - 12, cx + 4, hy - 3); line(g, cx - 15, hy + 12, cx - 4, hy + 3); line(g, cx + 15, hy + 12, cx + 4, hy + 3);
        g.draw(new java.awt.geom.Rectangle2D.Double(cx - 4, hy - 3, 8, 6));
        // the projectile feeder at the belt's side: a magazine of bullets pushing in
        double py = 106;
        stroke(g, WHITE, 1.6f); g.draw(new java.awt.geom.Rectangle2D.Double(cx + 12, py - 9, 22, 18));
        for (int i = 0; i < 3; i++) { stroke(g, PALE, 1.1f); g.draw(new java.awt.geom.Ellipse2D.Double(cx + 15 + i * 6, py - 2.5, 5, 5)); }
        stroke(g, WHITE, 1.3f); line(g, cx + 12, py, cx + 6, py); line(g, cx + 6, py, cx + 9, py - 2.5); line(g, cx + 6, py, cx + 9, py + 2.5);
        // in at the head, out at the foot
        stroke(g, WHITE, 1.6f); line(g, cx, fy0 - 14, cx, fy0 - 2); line(g, cx, fy0 - 2, cx - 3, fy0 - 6); line(g, cx, fy0 - 2, cx + 3, fy0 - 6);
        line(g, cx, fy1 + 2, cx, fy1 + 13); line(g, cx, fy1 + 13, cx - 3, fy1 + 9); line(g, cx, fy1 + 13, cx + 3, fy1 + 9);
        text(g, "IN", cx + 5, fy0 - 7, 8, true, PALE); text(g, "OUT", cx + 5, fy1 + 12, 8, true, PALE);
        // dimensions: the frame's length and width, in blocks
        dim(g, fx0 - 12, fy0, fx0 - 12, fy1, "3", true);
        stroke(g, PALE, 1f); line(g, fx0 - 16, fy0, fx0 - 2, fy0); line(g, fx0 - 16, fy1, fx0 - 2, fy1);
        dim(g, fx0, fy1 + 22, fx1, fy1 + 22, "2", false);
        line(g, fx0, fy1 + 2, fx0, fy1 + 26); line(g, fx1, fy1 + 2, fx1, fy1 + 26);
        // the stations, numbered: casing in, powder, projectile, round out
        balloon(g, 128, 38, 1, cx + 4.5, 38);
        balloon(g, 128, 60, 2, cx + 15, 60);
        balloon(g, 128, 106, 3, cx + 34, 106);
        balloon(g, 128, 126, 4, cx + 4.5, 123);
        // detail A: a casing filling under the hopper, enlarged, called out on the plan
        stroke(g, PALE, 1f); g.draw(new java.awt.geom.Ellipse2D.Double(cx - 21, hy - 18, 42, 36));
        text(g, "A", cx - 27, hy - 14, 8, true, WHITE);
        double ax = 52, ay = 183, ar = 26;
        g.setColor(col(BLUE[2])); g.fill(new java.awt.geom.Ellipse2D.Double(ax - ar, ay - ar, 2 * ar, 2 * ar));
        java.awt.Shape clip = g.getClip(); g.clip(new java.awt.geom.Ellipse2D.Double(ax - ar, ay - ar, 2 * ar, 2 * ar));
        stroke(g, WHITE, 1.6f);   // the hopper's spout above, the casing below, grains falling between
        line(g, ax - 14, ay - 30, ax - 4, ay - 14); line(g, ax + 14, ay - 30, ax + 4, ay - 14); line(g, ax - 4, ay - 14, ax - 4, ay - 10); line(g, ax + 4, ay - 14, ax + 4, ay - 10);
        g.draw(new java.awt.geom.Path2D.Double(new java.awt.geom.Rectangle2D.Double(ax - 7, ay - 2, 14, 32)));
        line(g, ax - 7, ay - 2, ax - 5, ay - 6); line(g, ax + 7, ay - 2, ax + 5, ay - 6);   // shoulder to mouth
        g.setColor(col(PALE)); java.util.Random rnd = new java.util.Random(5);
        for (int i = 0; i < 26; i++) g.fill(new java.awt.geom.Ellipse2D.Double(ax - 3 + rnd.nextDouble() * 6, ay - 10 + rnd.nextDouble() * 9, 1.6, 1.6));
        for (int i = 0; i < 40; i++) g.fill(new java.awt.geom.Ellipse2D.Double(ax - 6 + rnd.nextDouble() * 12, ay + 14 + rnd.nextDouble() * 15, 1.6, 1.6));
        stroke(g, INK, 1f); line(g, ax - 30, ay + 31, ax + 30, ay + 31);   // the belt under it
        g.setClip(clip);
        stroke(g, WHITE, 1.6f); g.draw(new java.awt.geom.Ellipse2D.Double(ax - ar, ay - ar, 2 * ar, 2 * ar));
        text(g, "DETAIL A", ax + ar + 6, ay - 6, 8, true, WHITE); text(g, "FILLING", ax + ar + 6, ay + 4, 8, false, PALE); text(g, "SCALE 4:1", ax + ar + 6, ay + 13, 7, false, PALE);
        titleBlock(g, 6, 216, 148, "AMMUNITION ASSEMBLER", "GENERAL ARRANGEMENT", "IM-AA-001", "1:16");
        g.dispose();
    }

    /**
     * 2: an exploded 5.56x45 cartridge down a centre line (projectile, propellant charge, case, primer), each part
     * numbered, with its parts list and the title block.
     */
    static void coverExploded(BufferedImage im, int ox, int oy) {
        java.awt.Graphics2D g = pen(im);
        g.translate(ox, oy);
        double cx = 46, k = 2.0;
        dashed(g, PALE, 1f, 8, 3, 2, 3); line(g, cx, 10, cx, 210);   // the centre line
        // 1: the projectile, tip up: ogive, bearing surface with its cannelure, boat tail
        double br = 2.85 * k, tail = 2.0, bear = 7.4, len = 19.0, Ln = len - tail - bear, rho = (br / k * br / k + Ln * Ln) / (2 * br / k), tip = 18;
        java.awt.geom.Path2D.Double b = new java.awt.geom.Path2D.Double();
        b.moveTo(cx, tip);
        for (int i = 24; i >= 0; i--) { double t = i / 24.0, r = Math.max(0, Math.sqrt(Math.max(rho * rho - Ln * Ln * t * t, 0)) + br / k - rho) * k; b.lineTo(cx + r, tip + (1 - t) * Ln * k); }
        double yb = tip + Ln * k;
        b.lineTo(cx + br, yb + bear * k); b.lineTo(cx + 2.2 * k, yb + (bear + tail) * k); b.lineTo(cx - 2.2 * k, yb + (bear + tail) * k); b.lineTo(cx - br, yb + bear * k); b.lineTo(cx - br, yb);
        for (int i = 0; i <= 24; i++) { double t = i / 24.0, r = Math.max(0, Math.sqrt(Math.max(rho * rho - Ln * Ln * t * t, 0)) + br / k - rho) * k; b.lineTo(cx - r, tip + (1 - t) * Ln * k); }
        b.closePath();
        g.setColor(col(BLUE[4])); g.fill(b); stroke(g, WHITE, 1.7f); g.draw(b);
        stroke(g, WHITE, 1f); line(g, cx - br, yb + 4.6 * k, cx + br, yb + 4.6 * k); line(g, cx - br, yb + 5.2 * k, cx + br, yb + 5.2 * k);
        double pEnd = tip + len * k;
        // 2: the propellant charge, as the powder's own shape (the case's inside), stippled, outlined dashed
        double c0 = pEnd + 10, c1 = c0 + 28;
        g.setColor(col(BLUE[2])); g.fill(new java.awt.geom.Rectangle2D.Double(cx - 8, c0, 16, c1 - c0));
        g.setColor(col(PALE)); java.util.Random rnd = new java.util.Random(9);
        for (int i = 0; i < 70; i++) g.fill(new java.awt.geom.Ellipse2D.Double(cx - 7 + rnd.nextDouble() * 13, c0 + 1 + rnd.nextDouble() * (c1 - c0 - 3), 1.6, 1.6));
        dashed(g, WHITE, 1.3f, 3, 2); g.draw(new java.awt.geom.Rectangle2D.Double(cx - 8, c0, 16, c1 - c0));
        // 3: the case, mouth up: neck, shoulder, body, extractor groove, rim
        double m0 = c1 + 10, base = m0 + 44.7 * k;
        double[][] p = profile556();
        java.awt.geom.Path2D.Double cs = new java.awt.geom.Path2D.Double();
        int last = 0; for (int i = 0; i < p.length; i++) if (p[i][0] <= 44.7 + 1e-9 && (i == 0 || p[i][0] >= p[i - 1][0])) last = i; else break;
        cs.moveTo(cx - p[0][1] * k, base - p[0][0] * k);
        for (int i = 0; i <= last; i++) cs.lineTo(cx - p[i][1] * k, base - p[i][0] * k);
        for (int i = last; i >= 0; i--) cs.lineTo(cx + p[i][1] * k, base - p[i][0] * k);
        cs.closePath();
        g.setColor(col(BLUE[4])); g.fill(cs); stroke(g, WHITE, 1.7f); g.draw(cs);
        stroke(g, WHITE, 1f); line(g, cx - 4.8 * k, base - 1.3 * k, cx + 4.8 * k, base - 1.3 * k);
        dashed(g, PALE, 1f, 3, 2); g.draw(new java.awt.geom.Rectangle2D.Double(cx - 2.7 * k, base - 3 * k, 5.4 * k, 3 * k));   // the primer pocket, hidden
        // 4: the primer, below, its cup and anvil
        double q0 = base + 9;
        g.setColor(col(BLUE[4])); g.fill(new java.awt.geom.Rectangle2D.Double(cx - 2.7 * k, q0, 5.4 * k, 3 * k));
        stroke(g, WHITE, 1.5f); g.draw(new java.awt.geom.Rectangle2D.Double(cx - 2.7 * k, q0, 5.4 * k, 3 * k));
        stroke(g, PALE, 1f); line(g, cx - 2, q0 + 1, cx, q0 + 3.5); line(g, cx + 2, q0 + 1, cx, q0 + 3.5);
        // assembly arrows between the parts
        stroke(g, PALE, 1.1f);
        for (double[] a : new double[][]{{pEnd + 2, c0 - 2}, {c1 + 2, m0 - 2}, {q0 - 2, base + 2}}) {
            double dx = cx + 18; line(g, dx, a[0], dx, a[1]);
            double tipY = a[1], dir = a[1] > a[0] ? -1 : 1; line(g, dx, tipY, dx - 2.5, tipY + 3.5 * dir); line(g, dx, tipY, dx + 2.5, tipY + 3.5 * dir);
        }
        // the parts, numbered
        balloon(g, 104, 34, 1, cx + br, 34);
        balloon(g, 104, (c0 + c1) / 2, 2, cx + 8, (c0 + c1) / 2);
        balloon(g, 104, m0 + 50, 3, cx + 4.6 * k, m0 + 50);
        balloon(g, 104, q0 + 3, 4, cx + 2.7 * k, q0 + 3);
        // the parts list, up the right of the sheet
        double lx = 116;
        text(g, "PROJECTILE", lx, 37, 7, true, WHITE); text(g, "CU / PB", lx, 45, 7, false, PALE);
        text(g, "CHARGE", lx, (c0 + c1) / 2 + 3, 7, true, WHITE); text(g, "POWDER", lx, (c0 + c1) / 2 + 11, 7, false, PALE);
        text(g, "CASE", lx, m0 + 53, 7, true, WHITE); text(g, "BRASS", lx, m0 + 61, 7, false, PALE);
        text(g, "PRIMER", lx, q0 + 6, 7, true, WHITE); text(g, "SMALL", lx, q0 + 14, 7, false, PALE);
        titleBlock(g, 6, 216, 148, "CARTRIDGE 5.56x45", "EXPLODED ASSEMBLY", "IM-556-002", "2:1");
        g.dispose();
    }

    /**
     * A brass corner cap: a right triangle with its right angle at (x0, y0), its legs L pixels along +sx and +sy, one brass throughout, antialiased into the leather (or, with clear, into transparency).
     */
    static void triangle(BufferedImage im, int x0, int y0, int sx, int sy, int L, boolean clear) {
        int ss = 4;
        for (int j = 0; j < L; j++) for (int i = 0; i < L; i++) {
            int in = 0;
            for (int b = 0; b < ss; b++) for (int a = 0; a < ss; a++) {
                double d = i + (a + 0.5) / ss + j + (b + 0.5) / ss;
                if (d < L) in++;
            }
            int X = sx > 0 ? x0 + i : x0 - 1 - i, Y = sy > 0 ? y0 + j : y0 - 1 - j;
            double cov = in / (double) (ss * ss);
            int brass = BRASS[3];   // one brass, no bevel line: on a cap this thin a darker edge reads as a seam
            if (clear) { im.setRGB(X, Y, cov >= 0.5 ? 0xff000000 | brass : 0); continue; }
            if (cov == 0) continue;
            int under = im.getRGB(X, Y);
            int r = (int) ((brass >> 16 & 255) * cov + (under >> 16 & 255) * (1 - cov)), g = (int) ((brass >> 8 & 255) * cov + (under >> 8 & 255) * (1 - cov)), bl = (int) ((brass & 255) * cov + (under & 255) * (1 - cov));
            im.setRGB(X, Y, 0xff000000 | r << 16 | g << 8 | bl);
        }
    }

    /**
     * The spine at HI pixels per texel (512x512): the 32x32 spine enlarged, and the brass title plate across its bands at
     * uv [0,8,9,10.2] (9 model pixels along the spine, 2.2 high): heavy, bevelled, a rivet in each corner, BLUEPRINTS engraved.
     */
    static BufferedImage spinePlated() {
        BufferedImage im = upscale(spineHi(), HI);
        int x0 = 0, y0 = 8 * 32, w = 9 * 32, h = (int) Math.round(2.2 * 32), e = 5;   // e: the bevel
        rect(im, x0, y0, x0 + w - 1, y0 + h - 1, BRASS[2]);
        rect(im, x0, y0, x0 + w - 1, y0 + e - 1, BRASS[3]); rect(im, x0, y0, x0 + e - 1, y0 + h - 1, BRASS[3]);         // lit edges
        rect(im, x0, y0 + h - e, x0 + w - 1, y0 + h - 1, BRASS[1]); rect(im, x0 + w - e, y0, x0 + w - 1, y0 + h - 1, BRASS[1]);
        java.awt.Graphics2D g = pen(im);
        for (int c = 0; c < 4; c++) {                                                                                       // a rivet in each corner
            double cx = c % 2 == 0 ? x0 + 17 : x0 + w - 18, cy = c < 2 ? y0 + 17 : y0 + h - 18;
            g.setColor(col(BRASS[0])); g.fill(new java.awt.geom.Ellipse2D.Double(cx - 6, cy - 4.5, 14, 14));            // its shadow
            g.setColor(col(BRASS[3])); g.fill(new java.awt.geom.Ellipse2D.Double(cx - 7, cy - 7, 14, 14));
            g.setColor(col(BRASS[4])); g.fill(new java.awt.geom.Ellipse2D.Double(cx - 5, cy - 5, 6, 6));                 // its highlight
        }
        g.setFont(new java.awt.Font(java.awt.Font.SERIF, java.awt.Font.BOLD, 23));
        java.awt.FontMetrics fm = g.getFontMetrics();
        String t = "B L U E P R I N T S";
        float tx = (float) (x0 + (w - fm.stringWidth(t)) / 2.0), ty = (float) (y0 + h / 2.0 + fm.getAscent() * 0.36);
        g.setColor(col(BRASS[3])); g.drawString(t, tx + 1, ty + 1);                                                       // engraved: lit lower edge
        g.setColor(col(BRASS[0])); g.drawString(t, tx, ty);
        g.dispose();
        return im;
    }

    /**
     * The spine (32x32, 2 texture pixels per model pixel), darker than the boards, with gilt raised bands:
     *   uv [0,0,10.5,4]     its back (the west face: u along the book's length, v down its height)
     *   uv [11,0,12.5,10.5] its top and bottom (u across, v along)
     *   uv [13,0,14.5,4]    its ends
     *   uv [13,5,13.5,5.5]  gilt, for the raised bands
     *   uv [15,0,16,4]      the headband at the ends of the open book's gutter (red and cream silk)
     */
    static final int[] BANDS = {3, 8, 12, 17};   // the raised bands, in back pixels along the length (z = 2.75 + px / 2)
    static BufferedImage spineHi() {
        BufferedImage im = img(32, 32);
        int[] dark = {0x1a0f07, 0x24150b, 0x2e1b0d};
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) { int h = hash(x + 40, y) % 11; px(im, x, y, h < 2 ? dark[0] : h == 10 ? dark[2] : dark[1]); }
        for (int b : BANDS) {
            vline(im, b, 0, 7, BRASS[3]);                            // gilt across the back at each band
            hline(im, 22, 24, b, BRASS[3]);                          // and over its top, one brass throughout
        }
        rect(im, 26, 5 * 2, 27, 5 * 2 + 1, BRASS[3]);                // gilt swatch for the bands (uv 13..13.5, 5..5.5)
        for (int y = 0; y < 8; y++) for (int x = 30; x < 32; x++) px(im, x, y, y % 2 == 0 ? 0x8c2a22 : 0xd9c9a3);   // headband
        return im;
    }

    /** Page edges at HI pixels per texture pixel (256x256): one fine line per sheet. style: blue, cream or gilt. */
    static BufferedImage pagesHi(String style) {
        BufferedImage im = img(16 * HI, 16 * HI);
        int[] c = style.equals("cream") ? new int[]{0xcfc7b1, 0xe6dfcb, 0xf3eedf, 0xb6ad95}
                : style.equals("gilt") ? new int[]{0xa8823a, 0xd2ad5c, 0xe9cc82, 0x8a6a2c}
                : new int[]{BLUE[2], BLUE[4], BLUE[5], BLUE[1]};
        java.util.Random rnd = new java.util.Random(11);
        int y = 0;
        while (y < im.getHeight()) {
            int sheet = 2 + rnd.nextInt(2), tone = rnd.nextInt(5) == 0 ? c[1] : c[2];
            for (int j = 0; j < sheet && y < im.getHeight(); j++, y++)
                for (int x = 0; x < im.getWidth(); x++) px(im, x, y, j == sheet - 1 ? c[0] : tone);
            if (rnd.nextInt(7) == 0 && y < im.getHeight()) { for (int x = 0; x < im.getWidth(); x++) px(im, x, y, c[3]); y++; }   // a signature's gap
        }
        return im;
    }

    /**
     * The end of the open book's fold, its own texture so the curved sheets are as fine as the flat stacks beside it: uv
     * [0,0,16,8] spans model x 6..10 and y 2 down to 0.5. The sheets follow the pages' curve down into the spine from both
     * sides, closing up toward it; clear above the curve. Drawn 4x4 supersampled from the page edges' own lines.
     */
    static BufferedImage foldHi(String style) {
        BufferedImage pages = pagesHi(style), im = img(512, 512);
        int ss = 4;
        for (int py = 0; py < 256; py++) for (int pxl = 0; pxl < 512; pxl++) {
            double r = 0, g = 0, b = 0, a = 0;
            for (int j = 0; j < ss; j++) for (int i = 0; i < ss; i++) {
                double x = 6 + (pxl + (i + 0.5) / ss) / 512 * 4, my = 2 - (py + (j + 0.5) / ss) / 256 * 1.5, s = foldRound(x);
                if (my > s) continue;
                double row = 6 + (s - my) / (s - 0.5) * 1.5;   // the side faces show rows 6..7.5 from the top of the pages down
                int c = pages.getRGB(0, Math.min(pages.getHeight() - 1, (int) (row * HI)));
                r += c >> 16 & 255; g += c >> 8 & 255; b += c & 255; a++;
            }
            if (a > 0) im.setRGB(pxl, py, (int) Math.round(a / (ss * ss) * 255) << 24 | (int) (r / a) << 16 | (int) (g / a) << 8 | (int) (b / a));
        }
        return im;
    }

    /**
     * The pages' surface for the fold's painted end: foldTop with the V at the spine rounded (a circle tangent to both 45
     * degree sides), so the sheets come together in a curve the way they bend into a real binding.
     */
    static double foldRound(double x) {
        double r = 0.35, d = x - 8, cy = foldTop(8) + r * Math.sqrt(2);
        if (Math.abs(d) < r * Math.sqrt(0.5)) return cy - Math.sqrt(r * r - d * d);
        return foldTop(x);
    }

    /** The open pages' surface across the fold, x 6..10 (the spine's width): 22.5 degrees down from each stack for 1.2,
     * then 45 for 0.8 into the spine. */
    static double foldTop(double x) {
        double t = Math.abs(x - 8);
        return t >= 0.8 ? 2 - (2 - t) * Math.tan(Math.toRadians(22.5)) : 2 - 1.2 * Math.tan(Math.toRadians(22.5)) - (0.8 - t);
    }

    static java.awt.Graphics2D pen(BufferedImage im) {
        java.awt.Graphics2D g = im.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(java.awt.RenderingHints.KEY_STROKE_CONTROL, java.awt.RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g;
    }
    static java.awt.Color col(int c) { return new java.awt.Color(c); }
    static void stroke(java.awt.Graphics2D g, int c, float w) { g.setColor(col(c)); g.setStroke(new java.awt.BasicStroke(w, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND)); }
    static void dashed(java.awt.Graphics2D g, int c, float w, float... dash) { g.setColor(col(c)); g.setStroke(new java.awt.BasicStroke(w, java.awt.BasicStroke.CAP_BUTT, java.awt.BasicStroke.JOIN_ROUND, 1, dash, 0)); }
    static void line(java.awt.Graphics2D g, double x0, double y0, double x1, double y1) { g.draw(new java.awt.geom.Line2D.Double(x0, y0, x1, y1)); }

    /** A dimension line from (x0,y0) to (x1,y1) with arrowheads and extension ticks, its label beside the middle. */
    static void dim(java.awt.Graphics2D g, double x0, double y0, double x1, double y1, String label, boolean vertical) {
        stroke(g, PALE, 1.5f);
        line(g, x0, y0, x1, y1);
        double a = Math.atan2(y1 - y0, x1 - x0), s = 7;
        for (int e = 0; e < 2; e++) {
            double px = e == 0 ? x0 : x1, py = e == 0 ? y0 : y1, d = e == 0 ? a : a + Math.PI;
            java.awt.geom.Path2D.Double p = new java.awt.geom.Path2D.Double();
            p.moveTo(px, py); p.lineTo(px + s * Math.cos(d + 0.35), py + s * Math.sin(d + 0.35)); p.lineTo(px + s * Math.cos(d - 0.35), py + s * Math.sin(d - 0.35)); p.closePath();
            g.fill(p);
            double nx = -Math.sin(a) * 6, ny = Math.cos(a) * 6;
            line(g, px - nx, py - ny, px + nx, py + ny);
        }
        g.setColor(col(WHITE)); g.setFont(new java.awt.Font(java.awt.Font.MONOSPACED, java.awt.Font.BOLD, 13));
        java.awt.FontMetrics fm = g.getFontMetrics();
        double mx = (x0 + x1) / 2, my = (y0 + y1) / 2;
        if (label.isEmpty()) return;
        // the figure breaks the line, centred on it, as on a drawing
        java.awt.geom.AffineTransform t = g.getTransform();
        g.translate(mx, my);
        if (vertical) g.rotate(-Math.PI / 2);
        double w = fm.stringWidth(label), asc = fm.getAscent() * 0.78;
        g.setColor(col(BLUE[3])); g.fill(new java.awt.geom.Rectangle2D.Double(-w / 2 - 3, -asc / 2 - 2, w + 6, asc + 4));
        g.setColor(col(WHITE)); g.drawString(label, (float) (-w / 2), (float) (asc / 2));
        g.setTransform(t);
    }

    /** The 5.56x45 round's half-profile, (y from the base, radius) in mm: rim, extractor groove, body, shoulder, neck, bullet. */
    static double[][] profile556() {
        java.util.List<double[]> p = new java.util.ArrayList<>();
        p.add(new double[]{0, 4.3}); p.add(new double[]{0.3, 4.8}); p.add(new double[]{1.3, 4.8}); p.add(new double[]{1.3, 4.3});
        p.add(new double[]{2.3, 4.3}); p.add(new double[]{2.9, 4.75}); p.add(new double[]{36.5, 4.5}); p.add(new double[]{39.6, 3.2});
        p.add(new double[]{44.7, 3.2});
        double R = 2.85, y0 = 44.7, L = 57.4 - y0, yc = y0 + L * 0.3, Ln = 57.4 - yc, rho = (R * R + Ln * Ln) / (2 * R);
        p.add(new double[]{y0, R}); p.add(new double[]{yc, R});
        for (int i = 1; i <= 24; i++) { double t = i / 24.0; p.add(new double[]{yc + Ln * t, Math.max(0, Math.sqrt(Math.max(rho * rho - Ln * Ln * t * t, 0)) + R - rho)}); }
        return p.toArray(new double[0][]);
    }

    /** One page's sheet: the grid and a margin rule (each drawing brings its own title block). */
    static void sheet(BufferedImage im, java.awt.Graphics2D g, int ox) {
        grid(im, ox, 0, PW * HI, PH * HI);
        int m = HI;   // margin
        stroke(g, WHITE, 2f);
        g.draw(new java.awt.geom.Rectangle2D.Double(ox + m, m, PW * HI - 2 * m, PH * HI - 2 * m));
    }

    /**
     * The open pages, in the order the work happens: on the left the Metal Press forming a casing, on the right the
     * Ammunition Assembler's general arrangement; each drawing is 160x256, set inside the page's margin. Between them the gutter, folding into the binding.
     */
    static BufferedImage spreadHi() {
        BufferedImage im = img(32 * HI, 32 * HI);
        java.awt.Graphics2D g = pen(im);
        int L = 0, R = 14 * HI;
        sheet(im, g, L);
        sheet(im, g, R);
        g.dispose();
        drawingPress(im, L + 24, 26);        // read in the order they happen: casings pressed, then assembled into rounds
        coverAssembler(im, R + 24, 26);
        // the gutter (texel column 13, uv 6.5..7): the pages folding into the binding, darker toward the fold, stitched
        for (int y = 0; y < PH * HI; y++) for (int x = 0; x < HI; x++) {
            double d = Math.abs(x - (HI - 1) / 2.0) / (HI / 2.0);
            px(im, PW * HI + x, y, d < 0.25 ? BLUE[0] : d < 0.6 ? BLUE[1] : BLUE[2]);
        }
        for (int y = 10; y < PH * HI - 10; y += 22) rect(im, PW * HI + HI / 2 - 1, y, PW * HI + HI / 2, y + 11, PALE);   // the thread
        return im;
    }

    /**
     * Casings being pressed: IE's Metal Press in section (B-B), its frame, the hydraulic cylinder, ram and punch drawing a
     * brass cup down into the casing mould, the mould hatched as cut metal, the belt beneath; below, the casing's stages
     * from blank to formed case; the title block.
     */
    static void drawingPress(BufferedImage im, int ox, int oy) {
        java.awt.Graphics2D g = pen(im);
        g.translate(ox, oy);
        double cx = 80;
        // the frame: two columns and the crosshead, the bed below
        stroke(g, WHITE, 2f);
        g.draw(new java.awt.geom.Rectangle2D.Double(18, 12, 12, 134)); g.draw(new java.awt.geom.Rectangle2D.Double(130, 12, 12, 134));
        g.setColor(col(BLUE[4])); g.fill(new java.awt.geom.Rectangle2D.Double(18, 12, 124, 18));
        stroke(g, WHITE, 2f); g.draw(new java.awt.geom.Rectangle2D.Double(18, 12, 124, 18));
        g.setColor(col(BLUE[4])); g.fill(new java.awt.geom.Rectangle2D.Double(12, 138, 136, 10));
        stroke(g, WHITE, 2f); g.draw(new java.awt.geom.Rectangle2D.Double(12, 138, 136, 10));
        // the hydraulic cylinder hanging from the crosshead, its piston rod, the ram and the punch
        g.setColor(col(BLUE[2])); g.fill(new java.awt.geom.Rectangle2D.Double(cx - 18, 30, 36, 30));
        stroke(g, WHITE, 1.8f); g.draw(new java.awt.geom.Rectangle2D.Double(cx - 18, 30, 36, 30));
        stroke(g, PALE, 1f); for (double y = 36; y < 58; y += 5) line(g, cx - 18, y, cx - 14, y);   // its fluid lines
        text(g, "HYD", cx - 11, 49, 8, true, PALE);
        stroke(g, WHITE, 1.8f); g.draw(new java.awt.geom.Rectangle2D.Double(cx - 5, 60, 10, 14));
        g.setColor(col(BLUE[4])); g.fill(new java.awt.geom.Rectangle2D.Double(cx - 22, 74, 44, 10));
        stroke(g, WHITE, 1.8f); g.draw(new java.awt.geom.Rectangle2D.Double(cx - 22, 74, 44, 10));
        java.awt.geom.Path2D.Double punch = new java.awt.geom.Path2D.Double();
        punch.moveTo(cx - 6, 84); punch.lineTo(cx - 6, 112); punch.quadTo(cx - 6, 116, cx, 116); punch.quadTo(cx + 6, 116, cx + 6, 112); punch.lineTo(cx + 6, 84); punch.closePath();
        g.setColor(col(BLUE[4])); g.fill(punch); stroke(g, WHITE, 1.6f); g.draw(punch);
        // the stroke: an arrow down beside the ram
        stroke(g, WHITE, 1.4f); line(g, cx + 32, 66, cx + 32, 96); line(g, cx + 32, 96, cx + 29, 91); line(g, cx + 32, 96, cx + 35, 91);
        text(g, "STROKE", cx + 36, 84, 7, true, PALE);
        // the mould, in section: hatched, its cavity the casing's shape, the brass cup being drawn down into it
        double m0 = 98, m1 = 138, mx0 = cx - 34, mx1 = cx + 34;
        java.awt.geom.Path2D.Double cavity = new java.awt.geom.Path2D.Double();
        cavity.moveTo(cx - 9, m0); cavity.lineTo(cx - 9, m1 - 4); cavity.lineTo(cx + 9, m1 - 4); cavity.lineTo(cx + 9, m0); cavity.closePath();
        java.awt.geom.Area metal = new java.awt.geom.Area(new java.awt.geom.Rectangle2D.Double(mx0, m0, mx1 - mx0, m1 - m0));
        metal.subtract(new java.awt.geom.Area(cavity));
        g.setColor(col(BLUE[2])); g.fill(metal);
        java.awt.Shape clip = g.getClip(); g.clip(metal);
        stroke(g, PALE, 1f); for (double d = -60; d < 120; d += 6) line(g, mx0 + d, m1, mx0 + d + 40, m0);   // section hatching
        g.setClip(clip);
        stroke(g, WHITE, 1.8f); g.draw(metal);
        java.awt.geom.Path2D.Double cup = new java.awt.geom.Path2D.Double();   // the brass, drawn into a deep cup round the punch
        cup.moveTo(cx - 9, m0 - 2); cup.lineTo(cx - 9, 118); cup.quadTo(cx - 9, 122, cx, 122); cup.quadTo(cx + 9, 122, cx + 9, 118); cup.lineTo(cx + 9, m0 - 2);
        cup.lineTo(cx + 6.5, m0 - 2); cup.lineTo(cx + 6.5, 116); cup.quadTo(cx, 119.5, cx - 6.5, 116); cup.lineTo(cx - 6.5, m0 - 2); cup.closePath();
        g.setColor(col(WHITE)); g.fill(cup);
        text(g, "B-B", mx1 + 4, m1 - 3, 8, true, WHITE);
        stroke(g, PALE, 1f); line(g, mx0 - 10, (m0 + m1) / 2, mx0 - 2, (m0 + m1) / 2); line(g, mx1 + 2, (m0 + m1) / 2 - 10, mx1 + 10, (m0 + m1) / 2 - 10);
        stroke(g, PALE, 1f); line(g, mx0 + 6, m0 + 6, 40, m0 - 12); text(g, "MOULD", 34, m0 - 15, 7, true, PALE);
        dashed(g, PALE, 1f, 8, 3, 2, 3); line(g, cx, 22, cx, 154);   // the centre line
        // the belt under the bed
        stroke(g, INK, 1f); line(g, 12, 154, 148, 154); for (double x = 16; x < 148; x += 8) g.draw(new java.awt.geom.Ellipse2D.Double(x - 2, 154, 4, 4));
        // the stages, blank to formed case, with arrows between
        double sy = 196; String[] names = {"BLANK", "CUP", "DRAW", "FORM"};
        for (int i = 0; i < 4; i++) {
            double sx = 22 + i * 38;
            g.setColor(col(BLUE[4]));
            java.awt.geom.Path2D.Double s = new java.awt.geom.Path2D.Double();
            if (i == 0) s.append(new java.awt.geom.Rectangle2D.Double(sx - 9, sy - 3, 18, 3), false);
            else if (i == 1) { s.moveTo(sx - 8, sy - 12); s.lineTo(sx - 8, sy); s.lineTo(sx + 8, sy); s.lineTo(sx + 8, sy - 12); }
            else if (i == 2) { s.moveTo(sx - 5, sy - 26); s.lineTo(sx - 5, sy); s.lineTo(sx + 5, sy); s.lineTo(sx + 5, sy - 26); }
            else { s.moveTo(sx - 2.5, sy - 30); s.lineTo(sx - 2.5, sy - 24); s.lineTo(sx - 4.5, sy - 20); s.lineTo(sx - 4.5, sy - 2); s.lineTo(sx - 4, sy - 2); s.lineTo(sx - 4, sy - 1); s.lineTo(sx - 5, sy - 1); s.lineTo(sx - 5, sy);
                   s.lineTo(sx + 5, sy); s.lineTo(sx + 5, sy - 1); s.lineTo(sx + 4, sy - 1); s.lineTo(sx + 4, sy - 2); s.lineTo(sx + 4.5, sy - 2); s.lineTo(sx + 4.5, sy - 20); s.lineTo(sx + 2.5, sy - 24); s.lineTo(sx + 2.5, sy - 30); }
            if (i == 0) { g.fill(s); stroke(g, WHITE, 1.4f); g.draw(s); } else { stroke(g, WHITE, 1.5f); g.draw(s); }
            text(g, names[i], sx - names[i].length() * 2.1, sy + 10, 7, true, PALE);
            if (i < 3) { stroke(g, PALE, 1.1f); line(g, sx + 12, sy - 8, sx + 25, sy - 8); line(g, sx + 25, sy - 8, sx + 22, sy - 10.5); line(g, sx + 25, sy - 8, sx + 22, sy - 5.5); }
        }
        text(g, "STAGES", 6, 168, 8, true, WHITE);
        titleBlock(g, 6, 216, 148, "METAL PRESS", "CASING MOULD, SECTION", "IM-MP-003", "1:4");
        g.dispose();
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
        if (a.length > 0 && a[0].equals("hires")) {      // hires <dir>: the high-resolution cover and spread, for previews
            File d = new File(a[1]); d.mkdirs();
            ImageIO.write(coverHi(), "png", new File(d, "cover.png"));
            ImageIO.write(coverHi("assembler"), "png", new File(d, "cover_assembler.png"));
            ImageIO.write(coverHi("exploded"), "png", new File(d, "cover_exploded.png"));
            ImageIO.write(spreadHi(), "png", new File(d, "spread.png"));
            ImageIO.write(spinePlated(), "png", new File(d, "spine.png"));
            ImageIO.write(foldHi("cream"), "png", new File(d, "fold.png"));
            for (String st : new String[]{"blue", "cream", "gilt"}) ImageIO.write(pagesHi(st), "png", new File(d, "pages_" + st + ".png"));
            ImageIO.write(pagesD(), "png", new File(d, "pages_now.png"));
            return;
        }
        if (a.length > 0 && a[0].equals("textures")) {   // textures <dir>: the leather covers (E), spine and blue page edges, for 3D previews
            File d = new File(a[1]); d.mkdirs();
            for (int i = 0; i < 3; i++) ImageIO.write(coverE(i), "png", new File(d, "cover" + i + ".png"));
            ImageIO.write(spineE(), "png", new File(d, "spine.png"));
            ImageIO.write(pagesD(), "png", new File(d, "pages.png"));
            ImageIO.write(spread(), "png", new File(d, "spread.png"));
            return;
        }
        // the book as shipped: leather boards with brass corners and a recessed blueprint panel, a dark spine with raised
        // brass bands and a riveted title plate, cream page edges, detailed blueprint pages and the fold between them. The
        // inventory icon is the 3D model, so there is no item texture.
        ImageIO.write(coverHi(), "png", new File(OUT + "block/blueprint_book_cover.png"));
        ImageIO.write(spinePlated(), "png", new File(OUT + "block/blueprint_book_spine.png"));
        ImageIO.write(pagesHi("cream"), "png", new File(OUT + "block/blueprint_book_pages.png"));
        ImageIO.write(spreadHi(), "png", new File(OUT + "block/blueprint_book_spread.png"));
        ImageIO.write(foldHi("cream"), "png", new File(OUT + "block/blueprint_book_fold.png"));
        System.out.println("wrote the Blueprint Binder textures");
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
