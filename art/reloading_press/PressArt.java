import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/*
 * Draws the Reloading Press: its textures and its block models, one per moving part, so the renderer can animate them.
 *
 *   java art/reloading_press/PressArt.java        (from the repo root; needs IE's source in reference/)
 *
 * Writes into src/main/resources/assets/immersive_munitions/:
 *   textures/block/reloading_press/   steel, iron, copper, black (copies of IE's sheet metal), steel_dark, steel_mid
 *                                     (IE's sheet steel, darkened), cardboard, label, glass, powder
 *   models/block/reloading_press.json          the still parts: base, casting, pillars, crown, lever mount, two boxes
 *   models/block/reloading_press_turret.json   the turret and its four dies (turns about TURRET_X/Z)
 *   models/block/reloading_press_glass.json    the powder hopper's glass (translucent, turns with the turret)
 *   models/block/reloading_press_powder.json   the gunpowder in it, full (scaled down from its floor by the renderer)
 *   models/block/reloading_press_ram.json      the ram and shell plate (rises into the die)
 *   models/block/reloading_press_lever.json    the lever, level (turned about its pivot)
 *   models/item/reloading_press.json           everything together, the lever raised, for the item
 * Positions here must match client/ReloadingPressRenderer and press/ReloadingPressBlock.
 *
 * Model elements may only turn in steps of 22.5 degrees, so round parts are octagons: two crossed boxes and the same
 * pair turned 45 degrees. Faces take Minecraft's automatic UVs, from each element's position.
 */
public class PressArt {
    static final String OUT = "src/main/resources/assets/immersive_munitions/";
    static final String IE = "reference/ImmersiveEngineering-1.21.1/src/main/resources/assets/immersiveengineering/textures/block/";

    // textures: key -> resource name
    static final Map<String, String> TEX = new LinkedHashMap<>();
    static {
        TEX.put("wood", "immersiveengineering:block/wooden_decoration/treated_wood_horizontal");
        // our own copies of IE's sheet metal (textures()), so the press looks the same whatever re-skins IE's blocks
        TEX.put("steel", "immersive_munitions:block/reloading_press/steel");
        TEX.put("iron", "immersive_munitions:block/reloading_press/iron");
        TEX.put("copper", "immersive_munitions:block/reloading_press/copper");
        TEX.put("black", "immersive_munitions:block/reloading_press/black");
        TEX.put("brass", "immersive_munitions:block/brass_block");
        TEX.put("dark", "immersive_munitions:block/reloading_press/steel_dark");
        TEX.put("mid", "immersive_munitions:block/reloading_press/steel_mid");
        TEX.put("card", "immersive_munitions:block/reloading_press/cardboard");
        TEX.put("label", "immersive_munitions:block/reloading_press/label");
        TEX.put("glass", "immersive_munitions:block/reloading_press/glass");
        TEX.put("powder", "immersive_munitions:block/reloading_press/powder");
    }

    // the layout, in model pixels (the block faces south: its front is +z)
    static final double TURRET_X = 8, TURRET_Z = 6, STATION = 3;    // turret centre; dies sit STATION from it
    static final double RAM_X = 8, RAM_Z = 9;                        // the ram is under the front station
    static final double LEVER_PIVOT_Y = 7.5, LEVER_PIVOT_Z = 6;      // the lever turns about x at this point

    record Rot(String axis, double angle, double ox, double oy, double oz) {}
    // faces: which faces to write (null: all six)
    record El(double[] from, double[] to, String tex, Rot rot, List<String> faces) {
        El(double[] from, double[] to, String tex, Rot rot) { this(from, to, tex, rot, null); }
    }

    static List<El> part = new ArrayList<>();

    static void box(double x0, double y0, double z0, double x1, double y1, double z1, String tex) {
        part.add(new El(new double[]{x0, y0, z0}, new double[]{x1, y1, z1}, tex, null));
    }

    static void box(double x0, double y0, double z0, double x1, double y1, double z1, String tex, Rot rot) {
        part.add(new El(new double[]{x0, y0, z0}, new double[]{x1, y1, z1}, tex, rot));
    }

    /** An octagonal prism centred on (cx, cz), apothem r. */
    static void cyl(double cx, double cz, double r, double y0, double y1, String tex) {
        double a = r * 0.4142;
        Rot turn = new Rot("y", 45, cx, y0, cz);
        box(cx - r, y0, cz - a, cx + r, y1, cz + a, tex);
        box(cx - a, y0, cz - r, cx + a, y1, cz + r, tex);
        // the turned pair sits a hair inside the straight pair's top and bottom: coplanar faces with different texture
        // layouts would flicker against each other
        double e = 0.01;
        box(cx - r, y0 + e, cz - a, cx + r, y1 - e, cz + a, tex, turn);
        box(cx - a, y0 + e, cz - r, cx + a, y1 - e, cz + r, tex, turn);
    }

    // ---- the parts ----

    static void still() {
        box(0.5, 0, 0.5, 15.5, 2, 15.5, "wood");                     // treated-wood base, as tall as a brewing stand's
        box(2.5, 2, 3, 13.5, 4, 11.5, "mid");                         // cast base
        box(3.5, 4, 6.5, 5.5, 13, 10.5, "dark");                      // pillars, either side of the ram
        box(10.5, 4, 6.5, 12.5, 13, 10.5, "dark");
        box(3, 13, 3, 13, 14.5, 11, "dark");                          // crown, carrying the turret
        box(12.5, 6.5, 5, 13.5, 8.5, 7, "steel");                     // the lever's mount, on the right pillar
        cardBox(1.2, 6.4);                                            // casings, front left
        cardBox(9.6, 14.8);                                           // projectiles, front right
    }

    // a cardboard box on the base's front, its lid's lip, and the label the renderer draws on
    static void cardBox(double x0, double x1) {
        double z0 = 12.3, z1 = 15.6, top = 5.4;
        box(x0, 2, z0, x1, top, z1, "card");
        box(x0 - 0.1, top - 0.5, z0 - 0.1, x1 + 0.1, top + 0.2, z1 + 0.1, "card");
        box(x0 + 0.35, 2.35, z1, x1 - 0.35, top - 0.7, z1 + 0.05, "label");
    }

    // the turret at rest: sizing die at the front (over the ram), powder measure left, seating die back, crimp die right
    static void turret() {
        cyl(TURRET_X, TURRET_Z, 4.5, 14.5, 16, "mid");
        cyl(TURRET_X, TURRET_Z + STATION, 0.9, 16, 18.5, "steel");        // size and prime
        cyl(TURRET_X - STATION, TURRET_Z, 1.1, 16, 18.5, "copper");       // powder measure
        cyl(TURRET_X - STATION, TURRET_Z, 2.1, 18.5, 19, "dark");         // its hopper's foot
        cyl(TURRET_X - STATION, TURRET_Z, 2.3, 23, 23.6, "dark");         // and lid
        cyl(TURRET_X, TURRET_Z - STATION, 0.9, 16, 17.5, "brass");        // seat the bullet
        cyl(TURRET_X, TURRET_Z - STATION, 1.2, 17.5, 18, "brass");        // its lock ring
        cyl(TURRET_X + STATION, TURRET_Z, 0.9, 16, 18, "steel");          // crimp
    }

    /**
     * The hopper's glass: a hollow octagonal tube of eight thin walls, each with an outside and an inside face (no
     * tops). Through clear glass a solid octagon's overlapping boxes would show their walls crossing inside.
     */
    static void glass() {
        double cx = TURRET_X - STATION, cz = TURRET_Z, r = 2.0, a = r * 0.4142, t = 0.05, y0 = 19, y1 = 23;
        for (int turned = 0; turned < 2; turned++) {
            Rot rot = turned == 0 ? null : new Rot("y", 45, cx, y0, cz);
            List<String> ns = List.of("north", "south"), ew = List.of("east", "west");
            part.add(new El(new double[]{cx - a, y0, cz - r}, new double[]{cx + a, y1, cz - r + t}, "glass", rot, ns));
            part.add(new El(new double[]{cx - a, y0, cz + r - t}, new double[]{cx + a, y1, cz + r}, "glass", rot, ns));
            part.add(new El(new double[]{cx - r, y0, cz - a}, new double[]{cx - r + t, y1, cz + a}, "glass", rot, ew));
            part.add(new El(new double[]{cx + r - t, y0, cz - a}, new double[]{cx + r, y1, cz + a}, "glass", rot, ew));
        }
    }

    static void powder() {
        cyl(TURRET_X - STATION, TURRET_Z, 1.8, 19, 22.9, "powder");
    }

    static void ram() {
        cyl(RAM_X, RAM_Z, 1.3, 4, 8.5, "iron");
        cyl(RAM_X, RAM_Z, 2.0, 8.5, 9.5, "steel");                        // shell plate
    }

    static void lever(double angle) {
        Rot r = angle == 0 ? null : new Rot("x", angle, 13, LEVER_PIVOT_Y, LEVER_PIVOT_Z);
        box(12.6, 7, 6, 13.6, 8, 17, "steel", r);
        box(12.1, 6.5, 15.5, 14.1, 8.5, 18, "black", r);
    }

    // ---- JSON ----

    static String num(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(Math.round(v * 10000) / 10000.0);
    }

    static String json(List<El> els, boolean translucent, String display) {
        StringBuilder s = new StringBuilder("{\n");
        s.append("  \"parent\": \"minecraft:block/block\",\n");
        if (translucent) s.append("  \"render_type\": \"minecraft:translucent\",\n");
        if (display != null) s.append(display);
        s.append("  \"textures\": {\n");
        List<String> used = new ArrayList<>();
        for (El e : els) if (!used.contains(e.tex())) used.add(e.tex());
        s.append("    \"particle\": \"").append(TEX.get("dark")).append("\"");
        for (String t : used) s.append(",\n    \"").append(t).append("\": \"").append(TEX.get(t)).append("\"");
        s.append("\n  },\n  \"elements\": [\n");
        for (int i = 0; i < els.size(); i++) {
            El e = els.get(i);
            s.append("    {\"from\": [").append(num(e.from()[0])).append(", ").append(num(e.from()[1])).append(", ").append(num(e.from()[2]))
                    .append("], \"to\": [").append(num(e.to()[0])).append(", ").append(num(e.to()[1])).append(", ").append(num(e.to()[2])).append("],");
            if (e.rot() != null) s.append(" \"rotation\": {\"angle\": ").append(num(e.rot().angle())).append(", \"axis\": \"").append(e.rot().axis())
                    .append("\", \"origin\": [").append(num(e.rot().ox())).append(", ").append(num(e.rot().oy())).append(", ").append(num(e.rot().oz())).append("]},");
            s.append("\n      \"faces\": {");
            String[] faces = {"north", "east", "south", "west", "up", "down"};
            boolean first = true;
            for (int f = 0; f < 6; f++) {
                if (e.faces() != null && !e.faces().contains(faces[f])) continue;
                double[] uv = uv(faces[f], e.from(), e.to());
                s.append(first ? "" : ", ");
                first = false;
                s.append("\"").append(faces[f]).append("\": {\"uv\": [").append(num(uv[0])).append(", ").append(num(uv[1]))
                        .append(", ").append(num(uv[2])).append(", ").append(num(uv[3])).append("], \"texture\": \"#").append(e.tex()).append("\"}");
            }
            s.append("}}").append(i < els.size() - 1 ? "," : "").append("\n");
        }
        return s.append("  ]\n}\n").toString();
    }

    /**
     * A face's UVs: Minecraft's automatic ones (from the element's position), moved back into the texture. Parts above
     * the block or past its edge would otherwise read outside 0..16, which on the block atlas is the neighbouring texture.
     */
    static double[] uv(String face, double[] from, double[] to) {
        double x0 = from[0], y0 = from[1], z0 = from[2], x1 = to[0], y1 = to[1], z1 = to[2];
        double[] uv = switch (face) {
            case "up" -> new double[]{x0, z0, x1, z1};
            case "down" -> new double[]{x0, 16 - z1, x1, 16 - z0};
            case "north" -> new double[]{16 - x1, 16 - y1, 16 - x0, 16 - y0};
            case "south" -> new double[]{x0, 16 - y1, x1, 16 - y0};
            case "west" -> new double[]{z0, 16 - y1, z1, 16 - y0};
            default -> new double[]{16 - z1, 16 - y1, 16 - z0, 16 - y0};   // east
        };
        return new double[]{fit(uv[0], uv[2])[0], fit(uv[1], uv[3])[0], fit(uv[0], uv[2])[1], fit(uv[1], uv[3])[1]};
    }

    // a span shifted by whole textures into 0..16 (or, if it crosses an edge, to start at 0)
    static double[] fit(double a, double b) {
        double shift = Math.floor(Math.min(a, b) / 16) * 16;
        a -= shift; b -= shift;
        if (Math.max(a, b) > 16) { double m = Math.min(a, b); a -= m; b -= m; }
        return new double[]{Math.round(a * 1000) / 1000.0, Math.round(b * 1000) / 1000.0};
    }

    static void write(String name, List<El> els, boolean translucent) throws Exception {
        Files.writeString(Path.of(OUT + "models/block/" + name + ".json"), json(els, translucent, null));
    }

    static List<El> build(Runnable r) {
        part = new ArrayList<>();
        r.run();
        return part;
    }

    // ---- textures ----

    static BufferedImage read(String path) throws Exception { return ImageIO.read(new File(path)); }

    static BufferedImage darken(BufferedImage src, double k) {
        BufferedImage o = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < src.getHeight(); y++) for (int x = 0; x < src.getWidth(); x++) {
            int c = src.getRGB(x, y);
            o.setRGB(x, y, (c & 0xff000000) | (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k));
        }
        return o;
    }

    static BufferedImage tile(int a, int b, int c, int seed) {
        BufferedImage im = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(seed);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int n = r.nextInt(11);
            im.setRGB(x, y, n == 0 ? a : n == 5 ? c : b);
        }
        return im;
    }

    static void textures() throws Exception {
        File dir = new File(OUT + "textures/block/reloading_press");
        dir.mkdirs();
        BufferedImage steel = read(IE + "metal/sheetmetal_steel.png");
        ImageIO.write(darken(steel, 0.55), "png", new File(dir, "steel_dark.png"));
        ImageIO.write(darken(steel, 0.8), "png", new File(dir, "steel_mid.png"));
        ImageIO.write(darken(steel, 1), "png", new File(dir, "steel.png"));   // as full-colour images (IE's are grey or indexed)
        for (String metal : new String[]{"iron", "copper", "black"})
            ImageIO.write(darken(read(IE + "metal/sheetmetal_" + metal + ".png"), 1), "png", new File(dir, metal + ".png"));
        ImageIO.write(tile(0xffa98552, 0xffbb965f, 0xffc9a46c, 3), "png", new File(dir, "cardboard.png"));
        ImageIO.write(tile(0xff2a2a2a, 0xff383838, 0xff4a4a4a, 5), "png", new File(dir, "powder.png"));
        // the label: cream card with a brown printed border (the renderer draws the part and its count on it)
        BufferedImage label = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) label.setRGB(x, y, x == 0 || y == 0 || x == 15 || y == 15 ? 0xff6b4e2e : 0xffefe4c8);
        ImageIO.write(label, "png", new File(dir, "label.png"));
        // glass: pale and mostly clear, lighter at the edges
        BufferedImage glass = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) glass.setRGB(x, y, x == 0 || x == 15 ? 0x90f4fbff : x == 3 ? 0x70ffffff : 0x40cfe4ee);
        ImageIO.write(glass, "png", new File(dir, "glass.png"));
    }

    public static void main(String[] args) throws Exception {
        textures();
        write("reloading_press", build(PressArt::still), false);
        write("reloading_press_turret", build(PressArt::turret), false);
        write("reloading_press_glass", build(PressArt::glass), true);
        write("reloading_press_powder", build(PressArt::powder), false);
        write("reloading_press_ram", build(PressArt::ram), false);
        write("reloading_press_lever", build(() -> lever(0)), false);
        // the item: everything, the lever raised (-45, the steepest a model element can turn)
        List<El> all = build(() -> { still(); turret(); ram(); lever(-45); glass(); });
        String display = """
                  "display": {
                    "gui": {"rotation": [30, 225, 0], "translation": [0, -2.5, 0], "scale": [0.5, 0.5, 0.5]},
                    "ground": {"translation": [0, 3, 0], "scale": [0.25, 0.25, 0.25]},
                    "fixed": {"scale": [0.5, 0.5, 0.5]},
                    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.375, 0.375, 0.375]},
                    "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.4, 0.4, 0.4]},
                    "firstperson_lefthand": {"rotation": [0, 225, 0], "scale": [0.4, 0.4, 0.4]}
                  },
                """;
        Files.writeString(Path.of(OUT + "models/item/reloading_press.json"), json(all, true, display));
        System.out.println("wrote the Reloading Press textures and models");
    }
}
