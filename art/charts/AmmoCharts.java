import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;

/*
 * Draws the recipe charts for the mod's gallery from the recipes themselves (after gradlew runData):
 *   art/charts/recipes_ammo.png          casings (metal press) and projectiles (workbench) for TaCZ's and the
 *                                        Immersive Armorer's calibers, one row per caliber class
 *   art/charts/recipes_zerocontact.png   the Zero Contact variants' projectiles, by caliber
 *
 *   java art/charts/AmmoCharts.java      (from the repo root; needs IE's source in reference/ and a dev build, for
 *                                        Minecraft's font and its gunpowder, glowstone, blaze powder and paper icons)
 *
 * Minecraft's and IE's art is read where it lies, only to draw these pictures; none of it is copied into the repo.
 */
public class AmmoCharts {
    static final Path ROOT = Path.of("");
    static final Path DATA = Path.of("src/generated/resources/data/immersive_munitions/recipe");
    static final Path ASSETS = Path.of("src/main/resources/assets/immersive_munitions");
    static final Path IE_ITEMS = Path.of("reference/ImmersiveEngineering-1.21.1/src/main/resources/assets/immersiveengineering/textures/item");
    static final String MC_JAR = "build/moddev/artifacts/neoforge-21.1.233-client-extra-aka-minecraft-resources.jar";
    static final Set<String> ARMORER = Set.of("454_casul", "ap_ammo", "20mm");

    // the Blueprint Binder's palette
    static final Color BG = new Color(0x1f3f74), GRID = new Color(0x26498a), PANEL = new Color(0x183461), EDGE = new Color(0x9fbbe2);
    static final int WHITE = 0xe4edf8, PALE = 0x9fbbe2, GOLD = 0xd9b765, DIM = 0x7f9cc8;

    static Map<String, String> lang = new HashMap<>();
    static ZipFile mc;
    static BufferedImage font;
    static int[] widths = new int[256];
    static BufferedImage canvas;
    static Graphics2D g;

    // ---- data ----

    record Input(String id, int count) {}
    record Recipe(List<Input> inputs, String result, int count) {}

    /** A Metal Press or blueprint recipe (datagen's JSON): its inputs (a tag or item, and a count) and result. */
    @SuppressWarnings("unchecked")
    static Recipe recipe(Path file) throws Exception {
        Map<String, Object> r = (Map<String, Object>) new Json(Files.readString(file)).value();
        List<Object> raw = r.containsKey("inputs") ? (List<Object>) r.get("inputs") : List.of(r.get("input"));
        List<Input> inputs = new ArrayList<>();
        for (Object o : raw) {
            Map<String, Object> in = (Map<String, Object>) o;
            // a sized input, {"basePredicate": {...}, "count": 2}, or a plain one
            Map<String, Object> ing = in.containsKey("basePredicate") ? (Map<String, Object>) in.get("basePredicate") : in;
            String id = (String) (ing.containsKey("tag") ? ing.get("tag") : ing.get("item"));
            inputs.add(new Input(id, count(in)));
        }
        Map<String, Object> result = (Map<String, Object>) r.get("result");
        if (result == null) throw new IllegalStateException("no result in " + file);
        return new Recipe(inputs, (String) result.get("id"), count(result));
    }

    static int count(Map<String, Object> m) {
        return m.containsKey("count") ? ((Number) m.get("count")).intValue() : 1;
    }

    /** Just enough JSON for datagen's recipes: objects, arrays, strings, numbers, true/false/null. */
    static final class Json {
        private final String s;
        private int i;

        Json(String s) { this.s = s; }

        Object value() {
            space();
            char c = s.charAt(i);
            if (c == '{') {
                Map<String, Object> m = new LinkedHashMap<>();
                i++;
                if (next() == '}') { i++; return m; }
                do { space(); String k = string(); space(); i++; m.put(k, value()); } while (comma());
                i++;
                return m;
            }
            if (c == '[') {
                List<Object> l = new ArrayList<>();
                i++;
                if (next() == ']') { i++; return l; }
                do l.add(value()); while (comma());
                i++;
                return l;
            }
            if (c == '"') return string();
            int start = i;
            while (i < s.length() && ",}] \n\r\t".indexOf(s.charAt(i)) < 0) i++;
            String word = s.substring(start, i);
            return switch (word) {
                case "true" -> true;
                case "false" -> false;
                case "null" -> null;
                default -> Double.parseDouble(word);
            };
        }

        private String string() {
            StringBuilder b = new StringBuilder();
            i++;
            while (s.charAt(i) != '"') {
                char c = s.charAt(i++);
                if (c == '\\') {
                    char e = s.charAt(i++);
                    if (e == 'u') { b.append((char) Integer.parseInt(s.substring(i, i + 4), 16)); i += 4; }
                    else b.append(switch (e) { case 'n' -> '\n'; case 't' -> '\t'; default -> e; });
                } else b.append(c);
            }
            i++;
            return b.toString();
        }

        private boolean comma() {
            if (next() == ',') { i++; return true; }
            return false;
        }

        private char next() { space(); return s.charAt(i); }

        private void space() { while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++; }
    }

    static String caliberName(String c) {
        String n = lang.getOrDefault("item.immersive_munitions.empty_casing_" + c, c);
        return n.replaceFirst("^Empty ", "").replaceFirst(" Casing$", "").replace("\\u00d7", "x").replace("×", "x");   // the multiplication sign, escaped or not: not in the font
    }

    // ---- icons ----

    static final Map<String, String[]> INGREDIENTS = new LinkedHashMap<>();
    static {
        // id -> {name, texture source}; "mc:" from Minecraft's jar, "ie:" from IE's source, "im:" from this mod
        INGREDIENTS.put("c:ingots/brass", new String[]{"Brass Ingot", "im:textures/item/brass_ingot.png"});
        INGREDIENTS.put("c:ingots/aluminum", new String[]{"Aluminium Ingot", "ie:metal_ingot_aluminum.png"});
        INGREDIENTS.put("c:plates/copper", new String[]{"Copper Plate", "ie:metal_plate_copper.png"});
        INGREDIENTS.put("c:plates/steel", new String[]{"Steel Plate", "ie:metal_plate_steel.png"});
        INGREDIENTS.put("c:plates/aluminum", new String[]{"Aluminium Plate", "ie:metal_plate_aluminum.png"});
        INGREDIENTS.put("c:plates/brass", new String[]{"Brass Plate", "im:textures/item/brass_plate.png"});
        INGREDIENTS.put("c:wires/lead", new String[]{"Lead Wire", "ie:material_wire_lead.png"});
        INGREDIENTS.put("c:wires/steel", new String[]{"Steel Wire", "ie:material_wire_steel.png"});
        INGREDIENTS.put("c:rods/steel", new String[]{"Steel Rod", "ie:material_stick_steel.png"});
        INGREDIENTS.put("c:nuggets/steel", new String[]{"Steel Nugget", "ie:metal_nugget_steel.png"});
        INGREDIENTS.put("c:nuggets/lead", new String[]{"Lead Nugget", "ie:metal_nugget_lead.png"});
        INGREDIENTS.put("c:dusts/coal_coke", new String[]{"Coke Dust", "ie:material_dust_coke.png"});
        INGREDIENTS.put("c:dusts/sulfur", new String[]{"Sulfur Dust", "ie:material_dust_sulfur.png"});
        INGREDIENTS.put("c:dusts/aluminum", new String[]{"Aluminium Dust", "ie:metal_dust_aluminum.png"});
        INGREDIENTS.put("c:dusts/glowstone", new String[]{"Glowstone Dust", "mc:glowstone_dust.png"});
        INGREDIENTS.put("c:gunpowders", new String[]{"Gunpowder", "mc:gunpowder.png"});
        INGREDIENTS.put("minecraft:blaze_powder", new String[]{"Blaze Powder", "mc:blaze_powder.png"});
        INGREDIENTS.put("c:paper", new String[]{"Paper", "mc:paper.png"});
        INGREDIENTS.put("immersiveengineering:component_iron", new String[]{"Iron Mech. Component", "ie:material_component_iron.png"});
    }

    static final Map<String, BufferedImage> icons = new HashMap<>();

    static BufferedImage icon(String id) throws Exception {
        if (icons.containsKey(id)) return icons.get(id);
        BufferedImage src;
        if (id.startsWith("immersive_munitions:")) {
            // our items: the texture their (plain) item model names
            String model = Files.readString(ASSETS.resolve("models/item/" + id.substring(20) + ".json"));
            Matcher m = Pattern.compile("\"layer0\": \"immersive_munitions:([^\"]+)\"").matcher(model);
            if (!m.find()) throw new IllegalStateException("no layer0 for " + id);
            src = ImageIO.read(ASSETS.resolve("textures/" + m.group(1) + ".png").toFile());
        } else {
            String[] ing = INGREDIENTS.get(id);
            if (ing == null) throw new IllegalStateException("no icon for " + id);
            String t = ing[1];
            if (t.startsWith("mc:")) try (InputStream in = mc.getInputStream(mc.getEntry("assets/minecraft/textures/item/" + t.substring(3)))) { src = ImageIO.read(in); }
            else if (t.startsWith("ie:")) src = ImageIO.read(IE_ITEMS.resolve(t.substring(3)).toFile());
            else src = ImageIO.read(ASSETS.resolve(t.substring(3)).toFile());
        }
        BufferedImage out = id.startsWith("immersive_munitions:") ? fitted(src, 32) : scaled(src, 32);
        icons.put(id, out);
        return out;
    }

    /** Our 128px sprites: cropped to what's drawn, then fitted into size x size, centred, smoothly. */
    static BufferedImage fitted(BufferedImage src, int size) {
        int x0 = src.getWidth(), y0 = src.getHeight(), x1 = -1, y1 = -1;
        for (int y = 0; y < src.getHeight(); y++) for (int x = 0; x < src.getWidth(); x++)
            if ((src.getRGB(x, y) >>> 24) > 16) { x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x); y1 = Math.max(y1, y); }
        BufferedImage crop = src.getSubimage(x0, y0, x1 - x0 + 1, y1 - y0 + 1);
        double k = (double) size / Math.max(crop.getWidth(), crop.getHeight());
        int w = Math.max(1, (int) Math.round(crop.getWidth() * k)), h = Math.max(1, (int) Math.round(crop.getHeight() * k));
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D o = out.createGraphics();
        o.drawImage(crop.getScaledInstance(w, h, Image.SCALE_AREA_AVERAGING), (size - w) / 2, (size - h) / 2, null);
        o.dispose();
        return out;
    }

    /** An item texture at size x size: pixel art doubled crisply, our 128px sprites shrunk smoothly. */
    static BufferedImage scaled(BufferedImage src, int size) {
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D o = out.createGraphics();
        if (src.getWidth() <= size) {
            o.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            o.drawImage(src, 0, 0, size, size, null);
        } else {
            Image smooth = src.getScaledInstance(size, size, Image.SCALE_AREA_AVERAGING);
            o.drawImage(smooth, 0, 0, null);
        }
        o.dispose();
        return out;
    }

    static String ingredientName(String id) {
        String[] ing = INGREDIENTS.get(id);
        return ing != null ? ing[0] : id;
    }

    // ---- drawing: Minecraft's font at 2x ----

    static void measure() {
        for (int c = 0; c < 256; c++) {
            int cx = (c % 16) * 8, cy = (c / 16) * 8, w = 0;
            for (int x = 7; x >= 0 && w == 0; x--)
                for (int y = 0; y < 8; y++) if ((font.getRGB(cx + x, cy + y) >>> 24) > 0) { w = x + 1; break; }
            widths[c] = c == ' ' ? 4 : w + 1;
        }
    }

    static int width(String s, int scale) {
        int w = 0;
        for (char c : s.toCharArray()) w += widths[c & 255];
        return w * scale;
    }

    static void text(String s, int x, int y, int color, int scale) {
        int shadow = ((color >> 16 & 255) / 4) << 16 | ((color >> 8 & 255) / 4) << 8 | (color & 255) / 4;
        glyphs(s, x + scale, y + scale, shadow, scale);
        glyphs(s, x, y, color, scale);
    }

    static void glyphs(String s, int x, int y, int color, int scale) {
        g.setColor(new Color(color));
        for (char ch : s.toCharArray()) {
            int c = ch & 255, cx = (c % 16) * 8, cy = (c / 16) * 8;
            for (int yy = 0; yy < 8; yy++) for (int xx = 0; xx < 8; xx++)
                if ((font.getRGB(cx + xx, cy + yy) >>> 24) > 0) g.fillRect(x + xx * scale, y + yy * scale, scale, scale);
            x += widths[c] * scale;
        }
    }

    static void background(int w, int h) {
        canvas = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        g = canvas.createGraphics();
        g.setColor(BG);
        g.fillRect(0, 0, w, h);
        g.setColor(GRID);
        for (int x = 0; x < w; x += 24) g.fillRect(x, 0, 1, h);
        for (int y = 0; y < h; y += 24) g.fillRect(0, y, w, 1);
        g.setColor(EDGE);
        g.drawRect(8, 8, w - 17, h - 17);
        g.drawRect(11, 11, w - 23, h - 23);
    }

    static void panel(int x, int y, int w, int h) {
        g.setColor(PANEL);
        g.fillRect(x, y, w, h);
        g.setColor(EDGE);
        g.drawRect(x, y, w - 1, h - 1);
    }

    /** An item in a slot with its count at the bottom right; returns the width used. */
    static int item(String id, int count, int x, int y) throws Exception {
        g.setColor(new Color(0x0f2346));
        g.fillRect(x, y, 36, 36);
        g.setColor(EDGE);
        g.drawRect(x, y, 35, 35);
        g.drawImage(icon(id), x + 2, y + 2, null);
        if (count > 1) {
            String n = String.valueOf(count);
            text(n, x + 36 - width(n, 2) - 1, y + 36 - 16, WHITE, 2);
        }
        return 40;
    }

    static int arrow(int x, int y) {
        g.setColor(new Color(GOLD));
        g.fillRect(x + 4, y + 16, 22, 4);
        for (int i = 0; i < 8; i++) g.fillRect(x + 26 + i, y + 10 + i, 1, 16 - 2 * i);
        return 40;
    }

    /** A recipe: inputs, an arrow, the result; returns the x after it. */
    static int recipe(Recipe r, int x, int y) throws Exception {
        for (Input in : r.inputs()) x += item(in.id(), in.count(), x, y);
        x += arrow(x, y);
        x += item(r.result(), r.count(), x, y);
        return x;
    }

    /** The inputs written out under a recipe, "2 Copper Plate, 2 Lead Wire". */
    static String words(Recipe r) {
        List<String> parts = new ArrayList<>();
        for (Input in : r.inputs()) parts.add(in.count() + " " + ingredientName(in.id()));
        return String.join(", ", parts);
    }

    // ---- chart 1: TaCZ and Immersive Armorer calibers ----

    record Row(List<String> calibers, Recipe press, Recipe projectile) {}

    static void ammoChart(File out) throws Exception {
        // calibers in the projectile blueprints' order, grouped where their press and workbench recipes are the same
        List<String> order = new ArrayList<>();
        Matcher m = Pattern.compile("List\\.of\\((\"[^)]*)\\)").matcher(Files.readString(Path.of("src/main/java/dev/immersive_munitions/datagen/ModRecipeProvider.java")).split("GUN_TYPES = ")[1].split(";")[0]);
        while (m.find()) for (String c : m.group(1).split(",")) order.add(c.trim().replace("\"", ""));
        Map<String, Row> rows = new LinkedHashMap<>();
        for (String c : order) {
            Recipe press = recipe(DATA.resolve("metal_press/casing_" + c + ".json"));
            Recipe proj = recipe(DATA.resolve("blueprint/projectile_" + c + ".json"));
            String key = press.inputs() + "|" + press.count() + "|" + proj.inputs() + "|" + proj.count();
            rows.computeIfAbsent(key, k -> new Row(new ArrayList<>(), press, proj)).calibers().add(c);
        }
        Recipe booster = recipe(DATA.resolve("blueprint/empty_casing_rpg_rocket.json"));
        Recipe rocket = recipe(DATA.resolve("blueprint/projectile_rpg_rocket.json"));

        int w = 1640, rowH = 112, top = 170;
        int h = top + (rows.size() + 1) * (rowH + 10) + 120;
        background(w, h);
        text("Immersive Munitions: casings and projectiles", 40, 36, WHITE, 4);
        text("Casings: Metal Press with the caliber's mold, 1 ingot each.   Projectiles: Engineer's Workbench with the", 40, 88, PALE, 2);
        text("Pistol, Rifle or Heavy Projectiles blueprint.   One press cycle and one workbench craft give the same number.", 40, 110, PALE, 2);
        int cx = 40, px = 760, wx = 1060;
        text("CALIBERS", cx, top - 30, GOLD, 2);
        text("CASINGS  (Metal Press)", px, top - 30, GOLD, 2);
        text("PROJECTILES  (Engineer's Workbench)", wx, top - 30, GOLD, 2);

        int y = top;
        for (Row row : rows.values()) {
            panel(28, y, w - 56, rowH);
            // the calibers: their projectiles' icons, then their names wrapped to the column
            int ix = cx;
            for (String c : row.calibers()) {
                g.drawImage(icon("immersive_munitions:projectile_" + c), ix, y + 8, null);
                ix += 30;
            }
            List<String> names = new ArrayList<>();
            for (String c : row.calibers()) names.add(caliberName(c) + (ARMORER.contains(c) ? " (IA)" : ""));
            wrap(String.join(",  ", names), cx, y + 46, px - cx - 40, WHITE);
            // the press, and the workbench
            recipe(row.press(), px, y + 14);
            text(row.press().count() + " per ingot", px, y + 58, DIM, 2);
            recipe(row.projectile(), wx, y + 14);
            wrap(words(row.projectile()), wx, y + 58, w - 40 - wx, DIM);
            y += rowH + 10;
        }
        // the RPG-7: both parts from the Heavy Projectiles blueprint
        panel(28, y, w - 56, rowH);
        g.drawImage(icon("immersive_munitions:projectile_rpg_rocket"), cx, y + 8, null);
        text("RPG-7 rocket", cx, y + 48, WHITE, 2);
        text("both parts at the workbench", cx, y + 70, DIM, 2);
        recipe(booster, px, y + 14);
        wrap(words(booster), px, y + 58, wx - px - 20, DIM);
        recipe(rocket, wx, y + 14);
        wrap(words(rocket), wx, y + 58, w - 40 - wx, DIM);
        y += rowH + 10;

        text("Ammunition Assembler: 1 casing + 1 projectile + 1 gunpowder = 1 round.   (IA) = Immersive Armorer gun pack.", 40, y + 18, PALE, 2);
        text("40mm casings are pressed from aluminium.   The Turret Press makes rounds from the same three parts, by hand.", 40, y + 42, PALE, 2);
        ImageIO.write(canvas, "png", out);
    }

    /** Writes text in lines no wider than maxW. */
    static void wrap(String s, int x, int y, int maxW, int color) {
        StringBuilder line = new StringBuilder();
        for (String word : s.split(" ")) {
            String next = line.isEmpty() ? word : line + " " + word;
            if (width(next, 2) > maxW && !line.isEmpty()) {
                text(line.toString(), x, y, color, 2);
                y += 20;
                line = new StringBuilder(word);
            } else line = new StringBuilder(next);
        }
        if (!line.isEmpty()) text(line.toString(), x, y, color, 2);
    }

    // ---- chart 2: Zero Contact variants ----

    record Variant(String id, String caliber, String name) {}

    static void zeroContactChart(File out) throws Exception {
        List<Variant> variants = new ArrayList<>();
        for (String line : Files.readAllLines(ASSETS.resolve("zerocontact_variants.tsv"))) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] f = line.split("\t");
            variants.add(new Variant(f[0], f[1], f[5]));
        }
        Map<String, List<Variant>> byCaliber = new LinkedHashMap<>();
        for (Variant v : variants) byCaliber.computeIfAbsent(v.caliber(), k -> new ArrayList<>()).add(v);

        // two columns of caliber sections, balanced by row count
        int colW = 800, rowH = 46, headH = 56, gap = 14, top = 150;
        List<List<String>> cols = List.of(new ArrayList<>(), new ArrayList<>());
        int total = variants.size() + byCaliber.size() * 2, acc = 0;
        for (String c : byCaliber.keySet()) {
            (acc < total / 2 ? cols.get(0) : cols.get(1)).add(c);
            acc += byCaliber.get(c).size() + 2;
        }
        int h = top;
        for (List<String> col : cols) {
            int ch = top;
            for (String c : col) ch += headH + byCaliber.get(c).size() * rowH + gap;
            h = Math.max(h, ch);
        }
        // a key to the ingredients' icons, under the columns
        Set<String> used = new LinkedHashSet<>();
        for (Variant v : variants) for (Input in : recipe(DATA.resolve("blueprint/zerocontact/projectile_" + v.id() + ".json")).inputs()) used.add(in.id());
        int keyCols = 4, keyRows = (used.size() + keyCols - 1) / keyCols, keyTop = h + 10;
        h = keyTop + 30 + keyRows * 42;
        int w = 40 + 2 * colW + 40;
        h += 90;
        background(w, h);
        text("Zero Contact ammunition variants: projectiles", 40, 36, WHITE, 4);
        text("Engineer's Workbench, on six Zero Contact blueprints by caliber. Each variant uses its caliber's casing,", 40, 86, PALE, 2);
        text("and makes as many per craft as the caliber's casings from one ingot. Assembled like any round.", 40, 108, PALE, 2);

        for (int ci = 0; ci < 2; ci++) {
            int x = 40 + ci * colW, y = top;
            for (String c : cols.get(ci)) {
                List<Variant> vs = byCaliber.get(c);
                panel(x - 12, y, colW - 24, headH + vs.size() * rowH);
                g.drawImage(icon("immersive_munitions:empty_casing_" + c), x, y + 10, null);
                Recipe first = recipe(DATA.resolve("blueprint/zerocontact/projectile_" + vs.get(0).id() + ".json"));
                text(caliberName(c), x + 44, y + 12, GOLD, 3);
                text(first.count() + " per craft", x + 44 + width(caliberName(c), 3) + 16, y + 20, DIM, 2);
                int ry = y + headH;
                for (Variant v : vs) {
                    Recipe r = recipe(DATA.resolve("blueprint/zerocontact/projectile_" + v.id() + ".json"));
                    g.drawImage(icon("immersive_munitions:projectile_" + v.id()), x, ry + 4, null);
                    text(v.name(), x + 40, ry + 12, WHITE, 2);
                    int ix = x + 360;
                    for (Input in : r.inputs()) ix += item(in.id(), in.count(), ix, ry + 2) + 2;
                    ry += rowH;
                }
                y += headH + vs.size() * rowH + gap;
            }
        }
        text("INGREDIENTS", 40, keyTop, GOLD, 2);
        int k = 0;
        for (String id : used) {
            int kx = 40 + (k % keyCols) * 400, ky = keyTop + 28 + (k / keyCols) * 42;
            item(id, 1, kx, ky);
            text(ingredientName(id), kx + 46, ky + 10, WHITE, 2);
            k++;
        }
        text("Tip colours follow one code: green steel tip, black steel core, blue hardened rod, violet carbide, orange incendiary,", 40, h - 70, PALE, 2);
        text("red ring tracer, white ring subsonic.   Zero Contact's own Workbench recipes for this ammo are removed.", 40, h - 48, PALE, 2);
        ImageIO.write(canvas, "png", out);
    }

    public static void main(String[] args) throws Exception {
        for (String line : Files.readAllLines(ASSETS.resolve("lang/en_us.json"))) {
            Matcher m = Pattern.compile("^\\s*\"([^\"]+)\": \"(.*)\",?$").matcher(line);
            if (m.matches()) lang.put(m.group(1), m.group(2));
        }
        mc = new ZipFile(MC_JAR);
        try (InputStream in = mc.getInputStream(mc.getEntry("assets/minecraft/textures/font/ascii.png"))) { font = ImageIO.read(in); }
        measure();
        File dir = new File("art/charts");
        ammoChart(new File(dir, "recipes_ammo.png"));
        zeroContactChart(new File(dir, "recipes_zerocontact.png"));
        System.out.println("wrote art/charts/recipes_ammo.png and recipes_zerocontact.png");
    }
}
