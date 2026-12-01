import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/*
 * Draws the Blueprint Binder screen's background (textures/gui/blueprint_book.png, 512x512): pale drafting vellum with a
 * faint grey grid every 8 pixels, 192x400 at (0,0). The screen's height follows the number of blueprint groups, so
 * client/BlueprintBookScreen tiles it down in whole grid cells; the frame, the ruler, slots, rules and text are drawn by
 * the screen.
 *
 *   java art/gui/BookGui.java [output png]       (from the repo root)
 *
 * The region must match BlueprintBookScreen's constants.
 */
public class BookGui {
    static final int[] VELLUM = {0xdedbd0, 0xe6e3d9, 0xeceae1};
    static final int GRID = 0xd2cfc3;

    static int hash(int x, int y) { int h = x * 374761393 + y * 668265263; h = (h ^ (h >>> 13)) * 1274126177; return (h ^ (h >>> 16)) & 0x7fffffff; }

    public static void main(String[] args) throws Exception {
        String outPath = args.length > 0 ? args[0] : "src/main/resources/assets/immersive_munitions/textures/gui/blueprint_book.png";
        BufferedImage out = new BufferedImage(512, 512, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 400; y++) for (int x = 0; x < 192; x++) {
            int h = hash(x, y) % 13, c = h < 2 ? VELLUM[0] : h == 12 ? VELLUM[2] : VELLUM[1];
            if (x % 8 == 0 || y % 8 == 0) c = GRID;
            out.setRGB(x, y, 0xff000000 | c);
        }
        ImageIO.write(out, "png", new File(outPath));
        System.out.println("wrote " + outPath);
    }
}
