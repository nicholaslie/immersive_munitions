import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/*
 * Draws the pieces of the Blueprint Book's screen (textures/gui/blueprint_book.png, 512x512). The screen's height
 * follows the number of blueprint groups, so client/BlueprintBookScreen assembles it from these: the leather cover,
 * the two blueprint sheets (their grid continues every 6px, so they can be drawn any height up to the piece's),
 * and a brass corner. Edges, slots, stitching and text are drawn by the screen.
 *
 *   java art/gui/BookGui.java [output png]       (from the repo root)
 *
 * The regions must match BlueprintBookScreen's constants.
 */
public class BookGui {
    // leather (as the book's cover: BookArt's LEATHER), the index sheet, the darker inventory sheet, brass
    static final int[] LEATHER = {0x472c17, 0x56361d, 0x654026};
    static final int SHEET = 0x2d5caa, SHEET_GRID = 0x3263b3, INV = 0x24497f, INV_GRID = 0x2a5290;
    static final int[] BRASS = {0x5e4318, 0x8c6a2c, 0xb48d42, 0xd9b765};

    // regions: leather 176x400 at 0,0; index sheet 166x300 at 176,0; inventory sheet 166x90 at 342,0; corner 7x7 at 342,100
    static int hash(int x, int y) { int h = x * 374761393 + y * 668265263; h = (h ^ (h >>> 13)) * 1274126177; return (h ^ (h >>> 16)) & 0x7fffffff; }

    public static void main(String[] args) throws Exception {
        String outPath = args.length > 0 ? args[0] : "src/main/resources/assets/immersive_munitions/textures/gui/blueprint_book.png";
        BufferedImage out = new BufferedImage(512, 512, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 400; y++) for (int x = 0; x < 176; x++) {
            int h = hash(x, y) % 13;
            out.setRGB(x, y, 0xff000000 | (h < 2 ? LEATHER[0] : h == 12 ? LEATHER[2] : LEATHER[1]));
        }
        for (int y = 0; y < 300; y++) for (int x = 0; x < 166; x++)
            out.setRGB(176 + x, y, 0xff000000 | (x % 6 == 0 || y % 6 == 0 ? SHEET_GRID : SHEET));
        for (int y = 0; y < 90; y++) for (int x = 0; x < 166; x++)
            out.setRGB(342 + x, y, 0xff000000 | (x % 6 == 0 || y % 6 == 0 ? INV_GRID : INV));
        for (int y = 0; y < 7; y++) for (int x = 0; x < 7; x++) {
            int c = x == 0 || y == 0 ? BRASS[3] : x == 6 || y == 6 ? BRASS[1] : x == 3 && y == 3 ? BRASS[0] : BRASS[2];
            out.setRGB(342 + x, 100 + y, 0xff000000 | c);
        }
        ImageIO.write(out, "png", new File(outPath));
        System.out.println("wrote " + outPath);
    }
}
