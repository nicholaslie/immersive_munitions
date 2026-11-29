import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

/*
 * Stamps the caliber label (a black bar, 32x9 on 64px art and 64x18 on 128px art, text colored by category) onto
 * the inventory icons in art/sprites/icons/ and writes the results into the mod and the bundled TaCZ icon pack, plus
 * art/labels/preview.png. Labels only show in inventories: the mod also gets the plain matched sprites
 * (art/sprites/casings, bullets, rounds), which items use everywhere else (dropped, held, on the assembler's belt).
 * It writes the casing, projectile and mold item models for that too.
 *
 *   java art/labels/Labels.java        (from the repo root)
 *
 * Only overwrites textures that already exist in the mod, so calibers we don't ship (6x43) stay out.
 * The RPG rocket has no item of its own, so it only goes into the icon pack.
 */
public class Labels {
    static final int LW = 32, LH = 9;

    // 4x7 pixel font. M and W are 5 wide, x and - are 3, the dot is 1.
    static final Map<Character, String[]> FONT = new HashMap<>();
    static void g(char c, String... rows) { FONT.put(c, rows); }
    static {
        g('0', ".##.", "#..#", "#..#", "#..#", "#..#", "#..#", ".##.");
        g('1', "..#.", ".##.", "..#.", "..#.", "..#.", "..#.", ".###");
        g('2', ".##.", "#..#", "...#", "..#.", ".#..", "#...", "####");
        g('3', "###.", "...#", "...#", ".##.", "...#", "...#", "###.");
        g('4', "#..#", "#..#", "#..#", "####", "...#", "...#", "...#");
        g('5', "####", "#...", "###.", "...#", "...#", "#..#", ".##.");
        g('6', ".##.", "#...", "#...", "###.", "#..#", "#..#", ".##.");
        g('7', "####", "...#", "..#.", "..#.", ".#..", ".#..", ".#..");
        g('8', ".##.", "#..#", "#..#", ".##.", "#..#", "#..#", ".##.");
        g('9', ".##.", "#..#", "#..#", ".###", "...#", "...#", ".##.");
        g('.', ".", ".", ".", ".", ".", ".", "#");
        g('-', "...", "...", "...", "###", "...", "...", "...");
        g('x', "...", "...", "#.#", "#.#", ".#.", "#.#", "#.#");
        g('M', "#...#", "##.##", "#.#.#", "#.#.#", "#...#", "#...#", "#...#");
        g('W', "#...#", "#...#", "#...#", "#.#.#", "#.#.#", "##.##", "#...#");
        g('R', "###.", "#..#", "#..#", "###.", "#.#.", "#..#", "#..#");
        g('B', "###.", "#..#", "#..#", "###.", "#..#", "#..#", "###.");
        g('L', "#...", "#...", "#...", "#...", "#...", "#...", "####");
        g('K', "#..#", "#..#", "#.#.", "##..", "#.#.", "#..#", "#..#");
        g('A', ".##.", "#..#", "#..#", "####", "#..#", "#..#", "#..#");
        g('C', ".###", "#...", "#...", "#...", "#...", "#...", ".###");
        g('P', "###.", "#..#", "#..#", "###.", "#...", "#...", "#...");
        g('E', "####", "#...", "#...", "###.", "#...", "#...", "####");
        g('G', ".###", "#...", "#...", "#.##", "#..#", "#..#", ".###");
        g('I', "###", ".#.", ".#.", ".#.", ".#.", ".#.", "###");
        g('O', ".##.", "#..#", "#..#", "#..#", "#..#", "#..#", ".##.");
        g('D', "###.", "#..#", "#..#", "#..#", "#..#", "#..#", "###.");
        g('U', "#..#", "#..#", "#..#", "#..#", "#..#", "#..#", ".##.");
        g('S', ".###", "#...", "#...", ".##.", "...#", "...#", "###.");
        g('T', "###", ".#.", ".#.", ".#.", ".#.", ".#.", ".#.");
        g('H', "#..#", "#..#", "#..#", "####", "#..#", "#..#", "#..#");
        g('N', "#..#", "##.#", "##.#", "#.##", "#.##", "#..#", "#..#");
        g('F', "####", "#...", "#...", "###.", "#...", "#...", "#...");
        g('J', "...#", "...#", "...#", "...#", "...#", "#..#", ".##.");
        g('V', "#..#", "#..#", "#..#", "#..#", "#..#", ".##.", ".##.");
        g('X', "#..#", "#..#", ".##.", ".##.", ".##.", "#..#", "#..#");
    }
    static int textWidth(String s) {
        int w = 0;
        for (char c : s.toCharArray()) {
            String[] gl = FONT.get(c);
            if (gl == null) throw new IllegalArgumentException("No glyph for '" + c + "' in " + s + " (add it to FONT)");
            w += gl[0].length() + 1;
        }
        return w - 1;
    }

    // ammo id (its path), label text, category (picks the text color and the mold shape), and the gun pack's
    // namespace: TaCZ's default pack, or the Immersive Armorer pack (whose files are always written, see main)
    record Cal(String id, String text, String cat, String ns) {
        Cal(String id, String text, String cat) { this(id, text, cat, "tacz"); }
        boolean armorer() { return ns.equals("immersive_armorer"); }
    }
    static final List<Cal> CALS = List.of(
        new Cal("9mm", "9MM", "pistol"), new Cal("22wmr", ".22WMR", "pistol"), new Cal("357mag", ".357", "pistol"),
        new Cal("45acp", ".45ACP", "pistol"), new Cal("500mag", ".500", "pistol"), new Cal("50ae", ".50AE", "pistol"),
        new Cal("762x25", "7.62x25", "pistol"), new Cal("46x30", "4.6x30", "smg"), new Cal("57x28", "5.7x28", "smg"),
        new Cal("300blk", "300BLK", "rifle"), new Cal("308", ".308", "rifle"), new Cal("545x39", "5.45x39", "rifle"),
        new Cal("556x45", "5.56x45", "rifle"), new Cal("58x42", "5.8x42", "rifle"), new Cal("68x51fury", "6.8x51", "rifle"),
        new Cal("6x43", "6x43", "rifle"), new Cal("762x39", "7.62x39", "rifle"), new Cal("30_06", "30-06", "sniper"),
        new Cal("338", ".338", "sniper"), new Cal("45_70", "45-70", "sniper"), new Cal("50bmg", ".50BMG", "sniper"),
        new Cal("762x54", "7.62x54", "sniper"), new Cal("792x57", "7.92x57", "sniper"), new Cal("12g", "12GA", "shotgun"),
        new Cal("40mm", "40MM", "rpg"), new Cal("rpg_rocket", "RPG-7", "rpg"),
        new Cal("454_casul", ".454", "pistol", "immersive_armorer"), new Cal("ap_ammo", "AP", "rifle", "immersive_armorer"),
        new Cal("20mm", "20MM", "sniper", "immersive_armorer"),
        // its other ammo: icons only (made by art/sprites/source/build_sets.py), no casing or mold
        new Cal("cut_steel_rod", "ROD", "energy", "immersive_armorer"), new Cal("burst_capacitor", "BURST", "energy", "immersive_armorer"),
        new Cal("stream_capacitor", "STREAM", "energy", "immersive_armorer"), new Cal("high_power_capacitor", "POWER", "energy", "immersive_armorer"),
        new Cal("chemical", "CHEM", "chemical", "immersive_armorer"));

    static final Map<String, Integer> CAT_TEXT = Map.of(
        "pistol", 0x8fd35e, "smg", 0x6cb2f0, "rifle", 0xf2a446, "sniper", 0xf06a5c,
        "shotgun", 0xc58cf0, "rpg", 0xb8c86e, "energy", 0x5fd4e6, "chemical", 0xf0d34a);
    static final int BACKGROUND = 0x000000;

    static int A(int rgb) { return 0xff000000 | rgb; }

    static BufferedImage label(Cal c) {
        BufferedImage im = new BufferedImage(LW, LH, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < LH; y++) for (int x = 0; x < LW; x++) im.setRGB(x, y, A(BACKGROUND));
        String s = c.text();
        int areaL = 1, areaR = LW - 2, w = textWidth(s);
        if (w > areaR - areaL + 1) throw new IllegalArgumentException("Label text too wide: " + s + " (" + w + "px, max " + (areaR - areaL + 1) + ")");
        int rgb = A(CAT_TEXT.get(c.cat()));
        int cx = areaL + (areaR - areaL + 1 - w) / 2;
        for (char ch : s.toCharArray()) {
            String[] gl = FONT.get(ch);
            for (int r = 0; r < gl.length; r++) for (int k = 0; k < gl[r].length(); k++)
                if (gl[r].charAt(k) == '#') im.setRGB(cx + k, 1 + r, rgb);
            cx += gl[0].length() + 1;
        }
        return im;
    }
    // Ammo icons must show their whole outline: none of their pixels may sit under the label (molds are exempt).
    // Counts them and reports any, so main() can fail
    static final List<String> OVERLAPS = new ArrayList<>();
    static void checkClear(BufferedImage icon, Cal c, String what) {
        int k = Math.max(1, icon.getWidth() / 64), n = 0;
        for (int y = 0; y < LH * k; y++) for (int x = 0; x < LW * k; x++) if ((icon.getRGB(x, y) >>> 24) != 0) n++;
        if (n > 0) OVERLAPS.add(c.id() + " " + what + ": " + n + " px under the label");
    }

    // The label in the top-left corner, scaled with the sprite: 32x9 on 64px art, 64x18 on 128px art
    static BufferedImage stamp(BufferedImage sprite, Cal c) {
        int size = sprite.getWidth(), k = Math.max(1, size / 64);
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics(); g.drawImage(sprite, 0, 0, null); g.dispose();
        BufferedImage lab = label(c);
        for (int y = 0; y < LH * k; y++) for (int x = 0; x < LW * k; x++) out.setRGB(x, y, lab.getRGB(x / k, y / k));
        return out;
    }


    static final String TEX = "src/main/resources/assets/immersive_munitions/textures/item/";
    static final String MODELS = "src/main/resources/assets/immersive_munitions/models/item/";
    static final String PACK = "src/main/resources/resourcepacks/immersive_munitions_ammo/assets/";
    static final String VARIANTS = "src/main/resources/assets/immersive_munitions/zerocontact_variants.tsv";
    static String slot(Cal c) { return PACK + c.ns() + "/textures/ammo/slot/" + c.id() + ".png"; }

    static BufferedImage read(String p) throws Exception { return ImageIO.read(new File(p)); }

    // The inventory icon for a sprite (art/sprites/icons/<folder>/), drawn to fill the slot; the matched sprite
    // when there's no separate icon (the Armorer's other ammo, the rocket)
    static BufferedImage icon(String folder, String name) throws Exception {
        File f = new File("art/sprites/icons/" + folder + "/" + name + ".png");
        return f.exists() ? ImageIO.read(f) : read("art/sprites/" + folder + "/" + name + ".png");
    }

    /*
     * One of our items that shows its label only in inventories: the item model uses the plain sprite
     * (textures/.../unlabeled/), and models/item/labeled/ holds the labeled one, which
     * client/LabeledItemModels swaps in for GUI rendering. Skipped if the mod has no such item.
     * With screen, it also writes the icon without its label (textures/.../icon/) and models/item/screen/, which the
     * Ammunition Assembler's front screens draw, so every projectile shows there at the same size.
     */
    static BufferedImage item(Cal c, String itemPrefix, String texDir, String texPrefix, BufferedImage plain,
                              BufferedImage icon, boolean screen) throws Exception {
        BufferedImage labeled = stamp(icon, c);
        String item = itemPrefix + c.id(), tex = texPrefix + c.id();
        if (c.ns().equals("tacz") && !new File(MODELS + item + ".json").exists()) return labeled;
        write(labeled, TEX + texDir + tex + ".png", false);
        write(plain, TEX + texDir + "unlabeled/" + tex + ".png", false);
        writeModel(MODELS + item + ".json", texDir + "unlabeled/" + tex);
        writeModel(MODELS + "labeled/" + item + ".json", texDir + tex);
        if (screen) {
            write(icon, TEX + texDir + "icon/" + tex + ".png", false);
            writeModel(MODELS + "screen/" + item + ".json", texDir + "icon/" + tex);
        }
        return labeled;
    }

    static void writeModel(String path, String texture) throws Exception {
        File f = new File(path);
        f.getParentFile().mkdirs();
        java.nio.file.Files.writeString(f.toPath(), "{\n  \"parent\": \"minecraft:item/generated\",\n  \"textures\": {\n"
                + "    \"layer0\": \"immersive_munitions:item/" + texture + "\"\n  }\n}\n");
        written++;
    }
    static int written = 0;
    static void write(BufferedImage im, String p, boolean onlyIfExists) throws Exception {
        File f = new File(p);
        if (onlyIfExists && !f.exists()) return;
        f.getParentFile().mkdirs();
        ImageIO.write(im, "png", f);
        written++;
    }

    public static void main(String[] args) throws Exception {
        if (!new File("art/labels").isDirectory()) throw new IllegalStateException("Run this from the repo root.");
        List<BufferedImage[]> previewRows = new ArrayList<>();
        for (Cal c : CALS) {
            BufferedImage plainRound = read("art/sprites/rounds/round_" + c.id() + ".png");
            BufferedImage roundIcon = icon("rounds", "round_" + c.id());
            checkClear(roundIcon, c, "round");
            BufferedImage round = stamp(roundIcon, c);
            // the Immersive Armorer's rod, cells and chemical are icons only; the RPG-7 has a booster tube and rocket
            // (its casing and projectile) but, made on the Engineer's Workbench, no mold
            boolean rocket = c.cat().equals("energy") || c.cat().equals("chemical");
            boolean noMold = c.id().equals("rpg_rocket");
            // TaCZ draws the inventory icon from the icon pack (labeled); our flat world model uses the plain round
            write(plainRound, TEX + "ammo/loaded_round_reference/round_" + c.id() + ".png", !rocket && !c.armorer());
            write(round, slot(c), !rocket && !c.armorer());
            BufferedImage casing = null, bullet = null, mold = null;
            if (!rocket) {
                BufferedImage casingIcon = icon("casings", "casing_" + c.id()), bulletIcon = icon("bullets", "bullet_" + c.id());
                checkClear(casingIcon, c, "casing");
                checkClear(bulletIcon, c, "projectile");
                casing = item(c, "empty_casing_", "ammo/empty_casings/", "casing_",
                        read("art/sprites/casings/casing_" + c.id() + ".png"), casingIcon, false);
                bullet = item(c, "projectile_", "ammo/projectiles/", "bullet_",
                        read("art/sprites/bullets/bullet_" + c.id() + ".png"), bulletIcon, true);
                if (!noMold) {
                    BufferedImage moldArt = read("art/molds/categories/mold_" + c.cat() + ".png");
                    mold = item(c, "mold_casing_", "molds/", "mold_casing_", moldArt, moldArt, false);
                }
            }
            previewRows.add(new BufferedImage[]{round, casing, bullet, mold});
        }
        // Zero Contact's ammo variants (zerocontact_variants.tsv): the variant's code as its label, in its caliber's
        // colour. Our projectile item, like a caliber's; and for the variant's own item (zerocontact:<variant>) the plain
        // round (models/item/zerocontact/) and the labeled icon (models/item/zerocontact/labeled/), which
        // client/ZeroContactModels swaps in while our icon pack is on
        Map<String, String> catOf = new HashMap<>();
        for (Cal c : CALS) catOf.put(c.id(), c.cat());
        for (String line : java.nio.file.Files.readAllLines(new File(VARIANTS).toPath())) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] f = line.split("\t");
            Cal c = new Cal(f[0], f[2], catOf.get(f[1]), "zerocontact");
            BufferedImage bulletIcon = icon("bullets", "bullet_" + c.id()), roundIcon = icon("rounds", "round_" + c.id());
            checkClear(bulletIcon, c, "projectile");
            checkClear(roundIcon, c, "round");
            BufferedImage bullet = item(c, "projectile_", "ammo/projectiles/", "bullet_",
                    read("art/sprites/bullets/bullet_" + c.id() + ".png"), bulletIcon, true);
            BufferedImage round = stamp(roundIcon, c);
            write(read("art/sprites/rounds/round_" + c.id() + ".png"), TEX + "ammo/zerocontact/round_" + c.id() + ".png", false);
            write(round, TEX + "ammo/zerocontact/labeled/round_" + c.id() + ".png", false);
            writeModel(MODELS + "zerocontact/" + c.id() + ".json", "ammo/zerocontact/round_" + c.id());
            writeModel(MODELS + "zerocontact/labeled/" + c.id() + ".json", "ammo/zerocontact/labeled/round_" + c.id());
            previewRows.add(new BufferedImage[]{round, null, bullet, null});
        }
        // plain items with no caliber label (the empty fuel canister): their icon, and a model for it
        File[] plainItems = new File("art/sprites/icons/items").listFiles((d, name) -> name.endsWith(".png"));
        if (plainItems != null) for (File f : plainItems) {
            String name = f.getName().replace(".png", "");
            write(ImageIO.read(f), TEX + "ammo/" + name + ".png", false);
            writeModel(MODELS + name + ".json", "ammo/" + name);
        }
        System.out.println("wrote " + written + " files");
        preview(previewRows, new File("art/labels/preview.png"));
        if (!OVERLAPS.isEmpty()) {
            OVERLAPS.forEach(o -> System.out.println("LABEL OVERLAP " + o));
            throw new IllegalStateException(OVERLAPS.size() + " ammo icons have pixels under their label (see above)");
        }
    }

    // The grey squares only exist in the preview; the textures are transparent.
    static void preview(List<BufferedImage[]> rows, File out) throws Exception {
        int lk = 6, lcols = 5, lcell = LW * lk + 14, lrows = (CALS.size() + lcols - 1) / lcols;
        int k = 2, cell = 64 * k + 8, cols = 9, groups = (rows.size() + cols - 1) / cols;
        int W = Math.max(16 + cols * cell, 16 + lcols * lcell);
        int labelsH = 50 + lrows * (LH * lk + 12);
        int H = labelsH + 40 + groups * (4 * cell + 24);
        BufferedImage s = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = s.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setColor(new Color(0x34343a)); g.fillRect(0, 0, W, H);
        g.setColor(Color.WHITE); g.setFont(new Font("SansSerif", Font.BOLD, 20));
        g.drawString("Caliber labels, " + LW + "x" + LH + " (6x)", 16, 32);
        for (int i = 0; i < CALS.size(); i++)
            g.drawImage(label(CALS.get(i)), 16 + (i % lcols) * lcell, 48 + (i / lcols) * (LH * lk + 12), LW * lk, LH * lk, null);
        g.drawString("On the textures: round / casing / bullet / mold (2x, grey backdrop added for viewing)", 16, labelsH + 24);
        for (int i = 0; i < rows.size(); i++) {
            int gx = 16 + (i % cols) * cell, gy = labelsH + 40 + (i / cols) * (4 * cell + 24);
            for (int r = 0; r < 4; r++) {
                BufferedImage im = rows.get(i)[r];
                if (im == null) continue;
                g.setColor(new Color(0x8b8b8b)); g.fillRect(gx, gy + r * cell, 64 * k, 64 * k);
                g.drawImage(im, gx, gy + r * cell, 64 * k, 64 * k, null);
            }
        }
        g.dispose();
        ImageIO.write(s, "png", out);
        System.out.println("preview: " + out);
    }
}
