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
 * Draws the Turret Press: its textures and its block models, one per moving part, so the renderer can animate them.
 * A turret press after the real thing: a red enamel frame on a treated-wood base; the turret with four dies (each locked
 * by a hex nut) and a rotor powder measure under the hopper; the ram with its shell holder, driven by a toggle linkage
 * from a lever on the right side (a short arm behind the pivot, two links up to a pin low on the ram).
 *
 *   java art/reloading_press/PressArt.java        (from the repo root; needs IE's source in reference/)
 *
 * Writes into src/main/resources/assets/immersive_munitions/:
 *   textures/block/reloading_press/   steel, iron, copper, black (copies of IE's sheet metal), steel_dark, steel_mid
 *                                     (IE's sheet steel, darkened), red_enamel, maker_plate, glass, powder
 *   models/block/reloading_press.json          the still parts: base, casting, pillars, crown, maker's plate, the
 *                                              lever's lugs (in line with the pillars) and pivot shaft
 *   models/block/reloading_press_turret.json   the turret, its dies and the powder measure (turns about TURRET_X/Z)
 *   models/block/reloading_press_measure_handle.json   the measure's rotor handle, level (swung about MEASURE_PIVOT)
 *   models/block/reloading_press_glass.json    the powder hopper's glass (translucent, turns with the turret)
 *   models/block/reloading_press_powder.json   the gunpowder in it, full (scaled down from its floor by the renderer)
 *   models/block/reloading_press_ram.json      the ram, its head, the shell holder and the ram's pin (rises)
 *   models/block/reloading_press_lever.json    the lever, level (turned about its pivot): handle, ball, short arm, pin
 *   models/block/reloading_press_link.json     one pair of links, from the origin along +z (placed and turned by the
 *                                              renderer between the short arm's pin and the ram's)
 *   models/item/reloading_press.json           the press together, the lever raised, for the item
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
        TEX.put("dark", "immersive_munitions:block/reloading_press/steel_dark");
        TEX.put("mid", "immersive_munitions:block/reloading_press/steel_mid");
        TEX.put("polished", "immersive_munitions:block/reloading_press/polished_steel");   // smooth, for the dies, nuts, measure and ram
        TEX.put("red", "immersive_munitions:block/reloading_press/red_enamel");
        TEX.put("plate", "immersive_munitions:block/reloading_press/maker_plate");
        TEX.put("alu", "immersiveengineering:block/metal/sheetmetal_aluminum");
        TEX.put("glass", "immersive_munitions:block/reloading_press/glass");
        TEX.put("powder", "immersive_munitions:block/reloading_press/powder");
    }

    // the layout, in model pixels (the block faces south: its front is +z)
    static final double TURRET_X = 8, TURRET_Z = 6, STATION = 3;    // turret centre; dies sit STATION from it
    static final double RAM_X = 8, RAM_Z = 9;                        // the ram is under the front station
    static final double HOLE = 1.1;                                  // half the width of the hole through the crown under it
    // the toggle linkage: the lever turns about x at (PIVOT_Y, PIVOT_Z); its short arm reaches ARM behind the pivot to a
    // pin, two links LINK long run from that pin to the ram's pin at RAM_PIN_Y (at rest). The handle is HAND_UP degrees
    // above level at rest, HAND_DOWN pulled; LINK makes the ram sit at rest exactly when the handle is up.
    static final double PIVOT_Y = 5.5, PIVOT_Z = 12, ARM = 2, RAM_PIN_Y = 5, HAND_UP = 40, HAND_DOWN = -5;
    static final double LINK = Math.hypot(PIVOT_Z - ARM * Math.cos(Math.toRadians(HAND_UP)) - RAM_Z,
            PIVOT_Y - ARM * Math.sin(Math.toRadians(HAND_UP)) - RAM_PIN_Y);
    static final double HANDLE_X0 = 14.15, HANDLE_X1 = 14.95, HANDLE_LEN = 7;   // the handle, outside the right pillar
    static final double MEASURE_X = TURRET_X - STATION, MEASURE_Y = 17.95;      // the rotor's axis (along x)
    static final double ROTOR_X0 = 2.7;                                          // its housing's outer end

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

    /** An octagonal prism lying along x from x0 to x1, centred on (cy, cz), apothem r. */
    static void cylX(double x0, double x1, double cy, double cz, double r, String tex) {
        double a = r * 0.4142, e = 0.01;
        Rot turn = new Rot("x", 45, (x0 + x1) / 2, cy, cz);
        box(x0, cy - r, cz - a, x1, cy + r, cz + a, tex);
        box(x0, cy - a, cz - r, x1, cy + a, cz + r, tex);
        box(x0 + e, cy - r, cz - a, x1 - e, cy + r, cz + a, tex, turn);
        box(x0 + e, cy - a, cz - r, x1 - e, cy + a, cz + r, tex, turn);
    }

    // ---- the parts ----

    static void still() {
        box(0.5, 0, 0.5, 15.5, 2, 15.5, "wood");                     // treated-wood base, as tall as a brewing stand's
        box(2.5, 2, 3, 13.5, 4, 11.5, "mid");                         // cast base
        box(3.5, 4, 6.5, 5.5, 13, 10.5, "red");                       // pillars, either side of the ram
        box(10.5, 4, 6.5, 12.5, 13, 10.5, "red");
        // the crown, carrying the turret, with a hole under the working station for the ram to push the case up into the die
        box(3, 13, 3, 13, 14.5, RAM_Z - HOLE, "red");
        box(3, 13, RAM_Z + HOLE, 13, 14.5, 11, "red");
        box(3, 13, RAM_Z - HOLE, RAM_X - HOLE, 14.5, RAM_Z + HOLE, "red");
        box(RAM_X + HOLE, 13, RAM_Z - HOLE, 13, 14.5, RAM_Z + HOLE, "red");
        // the maker's plate on its front: the lettering on its face; its edges take the plain rolled edge of the texture (mapped
        // by position, they showed slivers of the lettering)
        part.add(new El(new double[]{4.5, 13.15, 11}, new double[]{11.5, 14.35, 11.06}, "plate", null, List.of("south")));
        part.add(new El(new double[]{4.5, 13.15, 11}, new double[]{11.5, 14.35, 11.06}, "plate", null, List.of("up", "down", "east", "west")));
        // the lever's pivot: two lugs cast with the base, in line with the pillars below them (standing on the bench,
        // running back into the casting), each on a foot bolted to the wood; the shaft runs through both to the lever
        for (double x : new double[]{4.1, 11.1}) {
            box(x, 2, 10.5, x + 0.8, 6.4, 12.8, "red");
            box(x - 0.35, 2, 10.5, x + 1.15, 2.6, 13.5, "red");                      // its foot
            box(x + 0.2, 2.6, 12.95, x + 0.6, 2.8, 13.35, "dark");                   // and bolt
        }
        box(3.9, PIVOT_Y - 0.35, PIVOT_Z - 0.35, 14.9, PIVOT_Y + 0.35, PIVOT_Z + 0.35, "dark");
    }

    // the turret at rest: sizing die at the front (over the ram), powder measure left, seating die back, crimp die right
    static void turret() {
        cyl(TURRET_X, TURRET_Z, 4.5, 14.5, 16, "mid");
        cyl(TURRET_X, TURRET_Z + STATION, 0.9, 16, 18.5, "polished");        // size and prime
        cyl(TURRET_X, TURRET_Z - STATION, 0.9, 16, 17.5, "polished");     // seat the bullet (steel, as every die)
        cyl(TURRET_X, TURRET_Z - STATION, 1.2, 17.5, 18, "steel");        // its lock ring
        cyl(TURRET_X, TURRET_Z - STATION, 0.35, 18, 18.9, "polished");       // its seating stem
        cyl(TURRET_X, TURRET_Z - STATION, 0.75, 18.9, 19.4, "black");     // and knob
        cyl(TURRET_X + STATION, TURRET_Z, 0.9, 16, 18, "polished");          // crimp
        for (double[] d : new double[][]{{TURRET_X, TURRET_Z + STATION}, {TURRET_X, TURRET_Z - STATION}, {TURRET_X + STATION, TURRET_Z}, {MEASURE_X, TURRET_Z}})
            cyl(d[0], d[1], 1.25, 16, 16.6, "polished");                     // a hex locknut on each
        // each die's mouth on the turret's underside, seen up through the crown's hole: its rim, and the bore the case goes into
        for (double[] d : new double[][]{{TURRET_X, TURRET_Z + STATION}, {TURRET_X, TURRET_Z - STATION}, {TURRET_X + STATION, TURRET_Z}, {MEASURE_X, TURRET_Z}}) {
            cyl(d[0], d[1], 0.95, 14.47, 14.5, "polished");
            cyl(d[0], d[1], 0.55, 14.46, 14.47, "black");
        }
        // the powder measure: a powder-through die, a drop tube, the round cast body under the hopper, its rotor
        // housing across it and the rotor's end cap on the outside (the handle is its own part)
        cyl(MEASURE_X, TURRET_Z, 0.95, 16, 17, "polished");
        cyl(MEASURE_X, TURRET_Z, 0.45, 17, 17.4, "polished");
        cyl(MEASURE_X, TURRET_Z, 1.05, 17.4, 18.5, "dark");
        cylX(ROTOR_X0, 6.6, MEASURE_Y, TURRET_Z, 0.62, "dark");
        cylX(ROTOR_X0 - 0.4, ROTOR_X0, MEASURE_Y, TURRET_Z, 0.5, "polished");
        cyl(MEASURE_X, TURRET_Z, 2.1, 18.5, 19, "dark");                  // the hopper's foot
        cyl(MEASURE_X, TURRET_Z, 2.3, 23, 23.6, "dark");                  // and lid
    }

    // the measure's handle, level, pointing back from the rotor's end (the renderer swings it up about MEASURE_Y)
    static void measureHandle(double angle) {
        Rot r = angle == 0 ? null : new Rot("x", angle, ROTOR_X0 - 0.2, MEASURE_Y, TURRET_Z);
        double hx = ROTOR_X0 - 0.2;
        box(hx - 0.15, MEASURE_Y - 0.15, TURRET_Z - 1.6, hx + 0.15, MEASURE_Y + 0.15, TURRET_Z, "polished", r);
        part.add(new El(new double[]{hx - 0.28, MEASURE_Y - 0.25, TURRET_Z - 2.03}, new double[]{hx + 0.28, MEASURE_Y + 0.25, TURRET_Z - 1.47}, "black", r));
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

    // the ram at rest: its body, its head, the shell holder the case stands in, and its pin low down for the links
    static void ram() {
        cyl(RAM_X, RAM_Z, 1.3, 4, 7.4, "polished");
        cyl(RAM_X, RAM_Z, 1.9, 7.4, 8, "polished");
        cyl(RAM_X, RAM_Z, 0.9, 8, 8.8, "polished");   // the shell holder: hardened steel, gripping the case rim
        box(6.2, RAM_PIN_Y - 0.25, RAM_Z - 0.25, 9.8, RAM_PIN_Y + 0.25, RAM_Z + 0.25, "dark");
    }

    // the lever, level, about its pivot: the handle forward outside the right pillar with its ball, the boss on the
    // shaft, and the short arm back under the ram with the links' pin at its end
    static void lever(double angle) {
        Rot r = angle == 0 ? null : new Rot("x", angle, 8, PIVOT_Y, PIVOT_Z);
        double y = PIVOT_Y, z = PIVOT_Z, hm = (HANDLE_X0 + HANDLE_X1) / 2;
        box(HANDLE_X0, y - 0.4, z, HANDLE_X1, y + 0.4, z + HANDLE_LEN, "steel", r);
        box(hm - 0.7, y - 0.6, z - 0.7, hm + 0.7, y + 0.6, z + 0.7, "steel", r);                 // boss
        box(hm - 0.8, y - 0.75, z + HANDLE_LEN + 0.1, hm + 0.8, y + 0.75, z + HANDLE_LEN + 1.1, "black", r);   // ball
        box(7.55, y - 0.45, z - ARM, 8.45, y + 0.45, z, "steel", r);                              // short arm
        box(6.2, y - 0.25, z - ARM - 0.25, 9.8, y + 0.25, z - ARM + 0.25, "dark", r);            // its pin
    }

    // a pair of links, either side of the ram, from the origin along +z (the renderer moves and turns them)
    static void link() {
        box(6.4, -0.3, 0, 6.8, 0.3, LINK, "steel");
        box(9.2, -0.3, 0, 9.6, 0.3, LINK, "steel");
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
                // the maker's plate shows its whole texture on its face (the lettering is drawn to its shape)
                double[] uv = !e.tex().equals("plate") ? uv(faces[f], e.from(), e.to())
                        : faces[f].equals("south") ? new double[]{0, 0, 16, 16}             // the whole plate on its face
                        : faces[f].equals("down") ? new double[]{1, 15.4, 15, 15.8}         // its edges: the plain shaded
                        : new double[]{1, 0.2, 15, 0.6};                                    // or lit rolled edge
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

    /**
     * The maker's plate on the crown (512x96, drawn finely like the Blueprint Binder): stamped brushed aluminium, the
     * lettering and a border standing up in bare metal from a black-painted field, a rolled edge and two rivets.
     */
    static BufferedImage makerPlate() {
        int w = 512, h = 96, base = 0xc4c9ce, light = 0xeef1f4, dark = 0x6f757c;
        BufferedImage im = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {   // brushed: fine horizontal grain
            int row = grain(7, y / 2) % 9 - 4;
            for (int x = 0; x < w; x++) {
                int d = row + (grain(x / 24, y) % 5 == 0 ? -3 : 0);
                im.setRGB(x, y, 0xff000000 | ((base >> 16 & 255) + d) << 16 | ((base >> 8 & 255) + d) << 8 | ((base & 255) + d));
            }
        }
        java.awt.Graphics2D g = im.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new java.awt.Color(light)); g.fillRect(0, 0, w, 5); g.fillRect(0, 0, 5, h);           // the rolled edge
        g.setColor(new java.awt.Color(dark)); g.fillRect(0, h - 5, w, 5); g.fillRect(w - 5, 0, 5, h);
        g.setColor(new java.awt.Color(0x1c1d1f)); g.fillRoundRect(16, 14, w - 32, h - 28, 10, 10);       // the painted field
        g.setStroke(new java.awt.BasicStroke(3f)); g.setColor(new java.awt.Color(light)); g.drawRoundRect(16, 14, w - 32, h - 28, 10, 10);
        for (int sx : new int[]{34, w - 34}) {   // rivets
            g.setColor(new java.awt.Color(dark)); g.fillOval(sx - 10, h / 2 - 9, 20, 20);
            g.setColor(new java.awt.Color(0xd8dce0)); g.fillOval(sx - 9, h / 2 - 9, 16, 16);
            g.setColor(new java.awt.Color(light)); g.fillOval(sx - 6, h / 2 - 7, 6, 6);
        }
        String[][] lines = {{"IMMERSIVE  MUNITIONS", "30"}, {"No. 4  TURRET  PRESS", "18"}};
        int[] ys = {46, 74};
        for (int i = 0; i < 2; i++) {
            g.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, Integer.parseInt(lines[i][1])));
            java.awt.FontMetrics fm = g.getFontMetrics();
            int x = (w - fm.stringWidth(lines[i][0])) / 2;
            // raised bare metal: a shadow below, lit along the top
            g.setColor(new java.awt.Color(0x0c0c0d)); g.drawString(lines[i][0], x + 1, ys[i] + 2);
            g.setColor(new java.awt.Color(light)); g.drawString(lines[i][0], x, ys[i] - 1);
            g.setColor(new java.awt.Color(base)); g.drawString(lines[i][0], x, ys[i]);
        }
        g.dispose();
        return im;
    }

    static int grain(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return (h ^ (h >>> 16)) & 0x7fffffff;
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
        ImageIO.write(tile(0xff2a2a2a, 0xff383838, 0xff4a4a4a, 5), "png", new File(dir, "powder.png"));
        // red enamel over cast iron: the deep red of IE's Engineer's Workbench clamp, faintly mottled
        ImageIO.write(tile(0xff441414, 0xff4d1616, 0xff531818, 7), "png", new File(dir, "red_enamel.png"));
        ImageIO.write(makerPlate(), "png", new File(dir, "maker_plate.png"));
        // polished steel: smooth turned metal, soft bands of light, none of sheet metal's rivets and seams
        BufferedImage pol = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        int[] band = {0x8e959d, 0x979ea6, 0xa3aab2, 0xadb4bb, 0xb5bcc3, 0xadb4bb, 0xa3aab2, 0x9aa1a9, 0x939aa2, 0x9aa1a9, 0xa6adb4, 0xb1b8bf, 0xa9b0b7, 0x9fa6ae, 0x959ca4, 0x8e959d};
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) pol.setRGB(x, y, 0xff000000 | band[x]);
        ImageIO.write(pol, "png", new File(dir, "polished_steel.png"));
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
        write("reloading_press_link", build(PressArt::link), false);
        write("reloading_press_measure_handle", build(() -> measureHandle(0)), false);
        // the item: the press together, the lever raised (-45, the steepest a model element can turn) and the measure's
        // handle up (45); the links are left out, since no allowed turn lines them up
        List<El> all = build(() -> { still(); turret(); ram(); lever(-45); measureHandle(45); glass(); });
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
        System.out.println("wrote the Turret Press textures and models");
    }
}
