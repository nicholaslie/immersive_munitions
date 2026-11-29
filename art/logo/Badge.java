import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Draws the mod logo: Immersive Farming's badge frame (MIT, see NOTICE.md) with our 5.56x45mm round lying corner
 * to corner in the panel.
 *
 *     java art/logo/Badge.java        (from the repo root)
 *
 * The frame is frame_immersive_farming.png, Immersive Farming's 32x32 icon with its hoe removed, scaled 5x to
 * 160x160 so the round keeps the ammo sprites' detail. The round is art/logo/round_45.png, rendered at 45 degrees
 * by round45.py (rerun that first if the 5.56 art changes); it's placed pixel for pixel in the middle of the panel,
 * with a one-pixel shadow down and to the right.
 *
 * Writes src/main/resources/icon.png (160x160, the in-game logo) and art/logo.png (640x640, for CurseForge).
 */
public class Badge {
    static final int K = 5, N = 32 * K;
    static final int PANEL_SHADOW = 0x99938a;

    public static void main(String[] args) throws Exception {
        BufferedImage frame = ImageIO.read(new File("art/logo/frame_immersive_farming.png"));
        BufferedImage round = ImageIO.read(new File("art/logo/round_45.png"));

        BufferedImage logo = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
        boolean[][] panel = new boolean[N][N];
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int c = frame.getRGB(x / K, y / K);
            logo.setRGB(x, y, c);
            int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255, luma = (r * 3 + g * 6 + b) / 10;
            int fx = x / K, fy = y / K;   // the beige panel, not the orange trim
            panel[x][y] = fx >= 7 && fx <= 24 && fy >= 7 && fy <= 24 && luma > 140 && !(r > 190 && b < 130);
        }

        int x0 = (N - round.getWidth()) / 2, y0 = (N - round.getHeight()) / 2;
        boolean[][] on = new boolean[N][N];
        for (int y = 0; y < round.getHeight(); y++) for (int x = 0; x < round.getWidth(); x++)
            if ((round.getRGB(x, y) >>> 24) >= 128) {
                if (!panel[x0 + x][y0 + y]) throw new IllegalStateException("the round leaves the panel; lower SCALE in round45.py");
                on[x0 + x][y0 + y] = true;
            }
        for (int y = 1; y < N; y++) for (int x = 1; x < N; x++)
            if (!on[x][y] && on[x - 1][y - 1] && panel[x][y]) logo.setRGB(x, y, 0xff000000 | PANEL_SHADOW);
        for (int y = 0; y < round.getHeight(); y++) for (int x = 0; x < round.getWidth(); x++)
            if (on[x0 + x][y0 + y]) logo.setRGB(x0 + x, y0 + y, round.getRGB(x, y) | 0xff000000);

        ImageIO.write(logo, "png", new File("src/main/resources/icon.png"));
        int s = 4;
        BufferedImage big = new BufferedImage(N * s, N * s, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < N * s; y++) for (int x = 0; x < N * s; x++) big.setRGB(x, y, logo.getRGB(x / s, y / s));
        ImageIO.write(big, "png", new File("art/logo.png"));
        System.out.println("wrote src/main/resources/icon.png (" + N + "x" + N + ") and art/logo.png (" + N * s + "x" + N * s + ")");
    }
}
