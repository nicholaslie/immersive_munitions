import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

/*
 * Draws the Reloading Press's GUI background (textures/gui/reloading_press.png) from the Ammunition Assembler's
 * (textures/gui/ammo_assembler.png, made by AssemblerGui.java): the same riveted steel panel and treated-wood inventory,
 * its slots and gauge cleared away, then the press's: casing and projectile slots, the gunpowder slot under a glass
 * hopper gauge, an arrow with the turret's four steps under it, and a large output slot. Past x 176 are the pieces the
 * screen draws over it: the arrow's brass fill, the gauge's gunpowder and a lit step.
 *
 *   java art/gui/PressGui.java        (from the repo root, after AssemblerGui.java)
 *
 * Positions must match press/ReloadingPressMenu and client/ReloadingPressScreen.
 */
public class PressGui {
    static final String GUI = "src/main/resources/assets/immersive_munitions/textures/gui/";
    // slots (top-left of the item), the gauge, the arrow and the four steps
    static final int CASING_X = 30, CASING_Y = 24, PROJECTILE_X = 30, PROJECTILE_Y = 50;
    static final int GUNPOWDER_X = 58, GUNPOWDER_Y = 50, OUTPUT_X = 128, OUTPUT_Y = 36;
    static final int GAUGE_X = 60, GAUGE_Y = 20, GAUGE_W = 12, GAUGE_H = 21;
    static final int ARROW_X = 86, ARROW_Y = 35, STEPS_Y = 51;
    // the pieces past the background, for the screen
    static final int FILL_U = 176, ARROW_FILL_V = 0, POWDER_V = 4, STEP_V = 30;

    static BufferedImage out, asm;

    static void px(int x, int y, int c) { out.setRGB(x, y, c); }
    static void fill(int x0, int y0, int x1, int y1, int c) { for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) px(x, y, c); }
    static void copy(int x, int y, int sx, int sy, int w, int h) {
        for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) { int c = asm.getRGB(sx + i, sy + j); if ((c >>> 24) > 0) px(x + i, y + j, c); }
    }

    // an IE slot frame with its blue input marker above, copied from the assembler's (its frame is at 55,33)
    static void inputSlot(int x, int y) { copy(x - 1, y - 6, 55, 28, 18, 24); }

    public static void main(String[] args) throws Exception {
        asm = ImageIO.read(new File(GUI + "ammo_assembler.png"));
        out = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
        copy(0, 0, 0, 0, 176, 168);
        // plain steel inside the panel's riveted border, the same fine noise as AssemblerGui's
        Random random = new Random(7);
        for (int y = 6; y < 73; y++) for (int x = 6; x < 170; x++) {
            int g = Math.max(0x56, Math.min(0x66, 0x5c + (int) Math.round(random.nextGaussian() * 2.2)));
            px(x, y, 0xff000000 | g << 16 | g << 8 | g);
        }
        inputSlot(CASING_X, CASING_Y);
        inputSlot(PROJECTILE_X, PROJECTILE_Y);
        inputSlot(GUNPOWDER_X, GUNPOWDER_Y);

        // the hopper gauge: dark frame, empty glass with a highlight and ticks, its neck down into the gunpowder slot
        fill(GAUGE_X - 1, GAUGE_Y - 1, GAUGE_X + GAUGE_W + 1, GAUGE_Y + GAUGE_H + 1, 0xff1e1e1e);
        fill(GAUGE_X, GAUGE_Y, GAUGE_X + GAUGE_W, GAUGE_Y + GAUGE_H, 0xff9fb8c4);
        fill(GAUGE_X + 1, GAUGE_Y, GAUGE_X + 3, GAUGE_Y + GAUGE_H, 0xffd6e6ee);
        for (int t = 1; t < 4; t++) fill(GAUGE_X + GAUGE_W - 3, GAUGE_Y + t * GAUGE_H / 4, GAUGE_X + GAUGE_W, GAUGE_Y + t * GAUGE_H / 4 + 1, 0xff1e1e1e);
        fill(GAUGE_X + 4, GAUGE_Y + GAUGE_H + 1, GAUGE_X + GAUGE_W - 4, GUNPOWDER_Y - 6, 0xff1e1e1e);

        // the arrow (dark), filled in brass by the screen as the round's steps are done
        fill(ARROW_X, ARROW_Y + 3, ARROW_X + 22, ARROW_Y + 7, 0xff2b2b2b);
        for (int i = 0; i < 6; i++) fill(ARROW_X + 22 + i, ARROW_Y + i, ARROW_X + 23 + i, ARROW_Y + 10 - i, 0xff2b2b2b);
        // the four steps, unlit
        for (int i = 0; i < 4; i++) {
            int x = ARROW_X - 2 + i * 8;
            fill(x, STEPS_Y, x + 7, STEPS_Y + 7, 0xff2b2b2b);
            fill(x + 1, STEPS_Y + 1, x + 6, STEPS_Y + 6, 0xff474747);
        }
        // the output: a large frame round an IE slot
        fill(OUTPUT_X - 5, OUTPUT_Y - 5, OUTPUT_X + 21, OUTPUT_Y + 21, 0xff2b2b2b);
        fill(OUTPUT_X - 4, OUTPUT_Y - 4, OUTPUT_X + 20, OUTPUT_Y + 20, 0xff8b8b8b);
        copy(OUTPUT_X - 1, OUTPUT_Y - 1, 55, 33, 18, 18);

        // pieces for the screen: the arrow's fill, the gauge's gunpowder (full height), a lit step
        fill(FILL_U, ARROW_FILL_V, FILL_U + 22, ARROW_FILL_V + 2, 0xffd9b765);
        for (int y = 0; y < GAUGE_H; y++) for (int x = 0; x < GAUGE_W; x++) px(FILL_U + x, POWDER_V + y, (x * 7 + y * 3) % 5 == 0 ? 0xff555555 : 0xff3b3b3b);
        fill(FILL_U, STEP_V, FILL_U + 7, STEP_V + 7, 0xffd9b765);
        fill(FILL_U + 1, STEP_V + 1, FILL_U + 6, STEP_V + 6, 0xffb48d42);

        ImageIO.write(out, "png", new File(GUI + "reloading_press.png"));
        System.out.println("wrote " + GUI + "reloading_press.png");
    }
}
