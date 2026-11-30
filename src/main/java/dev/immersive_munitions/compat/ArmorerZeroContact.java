package dev.immersive_munitions.compat;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.network.message.ServerMessageSyncGunPack;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.manager.CommonDataManager;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import dev.immersive_munitions.Config;
import dev.immersive_munitions.ImmersiveMunitions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Gives Zero Contact stats to ammo it doesn't know, and makes the Immersive Armorer gun pack work with Zero Contact
 * (all optional; nothing happens without Zero Contact). Listed in assets/immersive_munitions/zerocontact_ammo.tsv:
 * <ul>
 * <li>TaCZ's calibers missing from Zero Contact's own table (5.45x39, .300 BLK, 7.92x57, 40mm) get stats (config
 * zerocontact.default_round_stats), so its armour reacts to their default rounds too. The bullets get Zero Contact's
 * standard bullet, like the calibers in its table; the 40mm keeps TaCZ's M320 grenade, explosion and all.</li>
 * <li>Guns whose ammo has a standard equivalent fire that instead (config use_zerocontact_ammo): the assault rifle takes
 * TaCZ's 7.62x51 (.308) in place of the pack's AP Ammo, so Zero Contact's .308 variants fit it. Its gun data is changed
 * in memory on the server, and in the data TaCZ sends to players, just before TaCZ sends it. The pack itself isn't
 * touched (its licence forbids changed copies). Our parts for the replaced ammo are hidden, like without the pack.</li>
 * <li>The pack's other ammo gets Zero Contact stats (config zerocontact_stats): Zero Contact only applies its armour
 * model to calibers it knows, so these are registered with it, built from a gun's own bullet (its speed, gravity,
 * explosion and ignition) plus our penetration class, flesh damage and armour damage.</li>
 * </ul>
 * Zero Contact is reached by reflection (it's not a build dependency), TaCZ's internals by reflection where private;
 * any failure is logged and leaves things as they were.
 */
@EventBusSubscriber(modid = ImmersiveMunitions.MODID)
public final class ArmorerZeroContact {
    /**
     * One row of the table: the ammo, what its guns fire instead (by gun, "*" for all; empty to keep it), the gun it
     * takes its bullet from (null for Zero Contact's standard bullet), and its stats.
     */
    public record Ammo(ResourceLocation ammoId, Map<String, ResourceLocation> instead, ResourceLocation gun,
                       int penetration, float flesh, float armor) {
        /** Whether it's the Immersive Armorer's ammo (otherwise a TaCZ caliber Zero Contact has no stats for). */
        public boolean armorer() {
            return ArmorerCompat.NAMESPACE.equals(ammoId.getNamespace());
        }

        /** What a gun (by its data id's path, without "_data") fires instead of this, or null. */
        public ResourceLocation insteadFor(String gunName) {
            ResourceLocation to = instead.get(gunName);
            return to != null ? to : instead.get("*");
        }
    }

    // "tacz:308" for every gun, or "revolver=tacz:357mag,pistol_9mm=tacz:45acp" per gun, or "-"
    private static Map<String, ResourceLocation> parseInstead(String field) {
        if (field.equals("-")) return Map.of();
        Map<String, ResourceLocation> out = new HashMap<>();
        for (String part : field.split(",")) {
            int eq = part.indexOf('=');
            if (eq < 0) out.put("*", ResourceLocation.parse(part.trim()));
            else out.put(part.substring(0, eq).trim(), ResourceLocation.parse(part.substring(eq + 1).trim()));
        }
        return Map.copyOf(out);
    }

    public static final List<Ammo> AMMO = load();

    private static List<Ammo> load() {
        String path = "/assets/" + ImmersiveMunitions.MODID + "/zerocontact_ammo.tsv";
        List<Ammo> out = new ArrayList<>();
        try (InputStream in = ArmorerZeroContact.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("missing " + path);
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = reader.readLine()) != null; ) {
                if (line.isBlank() || line.startsWith("#")) continue;
                String[] f = line.split("\t");
                // a bare gun name is the Immersive Armorer's
                ResourceLocation gun = f[2].equals("-") ? null
                        : f[2].contains(":") ? ResourceLocation.parse(f[2]) : ResourceLocation.fromNamespaceAndPath(ArmorerCompat.NAMESPACE, f[2]);
                out.add(new Ammo(ResourceLocation.parse(f[0]), parseInstead(f[1]), gun,
                        Integer.parseInt(f[3]), Float.parseFloat(f[4]), Float.parseFloat(f[5])));
            }
        } catch (Exception e) {
            throw new IllegalStateException("Couldn't read " + path, e);
        }
        return Collections.unmodifiableList(out);
    }

    /** Whether the pack's guns fire standard ammo where there is one (both mods installed and the option on). */
    public static boolean replacing() {
        return ZeroContactCompat.enabled() && Config.ARMORER_USE_ZERO_CONTACT_AMMO.get();
    }

    /** The pack's ammo ids its guns no longer fire (empty unless {@link #replacing}). */
    public static Set<String> replacedAmmo() {
        Set<String> out = new HashSet<>();
        if (replacing()) for (Ammo a : AMMO) if (a.armorer() && !a.instead().isEmpty()) out.add(a.ammoId().getPath());
        return out;
    }

    private static CommonAssetsManager applied;

    // Before TaCZ's own handler sends its data: by then every pack is loaded. Runs on each sync, but only changes
    // anything once per data load (TaCZ makes a new CommonAssetsManager on each)
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        CommonAssetsManager manager = CommonAssetsManager.getInstance();
        if (manager == null || manager == applied || !ZeroContactCompat.enabled()) return;
        applied = manager;
        boolean armorer = ArmorerCompat.packLoaded(false);
        if (armorer && Config.ARMORER_USE_ZERO_CONTACT_AMMO.get()) replaceAmmo(manager);
        registerStats(armorer && Config.ARMORER_ZERO_CONTACT_STATS.get(), Config.ZERO_CONTACT_DEFAULT_STATS.get());
    }

    // ---- Standard ammo for the pack's guns ----

    private static void replaceAmmo(CommonAssetsManager manager) {
        Map<ResourceLocation, Ammo> byId = new HashMap<>();
        for (Ammo a : AMMO) if (a.armorer() && !a.instead().isEmpty()) byId.put(a.ammoId(), a);
        try {
            Field gunDataField = CommonAssetsManager.class.getDeclaredField("gunData");
            gunDataField.setAccessible(true);
            CommonDataManager<?> gunData = (CommonDataManager<?>) gunDataField.get(manager);
            Field ammoField = GunData.class.getDeclaredField("ammoId");
            ammoField.setAccessible(true);

            Map<ResourceLocation, String> cache = new HashMap<>(gunData.getNetworkCache());
            int changed = 0;
            for (Map.Entry<ResourceLocation, ?> entry : gunData.getAllData().entrySet()) {
                if (!(entry.getValue() instanceof GunData data) || data.getAmmoId() == null) continue;
                Ammo ammo = byId.get(data.getAmmoId());
                if (ammo == null) continue;
                String gunName = entry.getKey().getPath().replaceFirst("_data$", "");
                ResourceLocation to = ammo.insteadFor(gunName);
                if (to == null) {
                    ImmersiveMunitions.LOGGER.warn("{} fires {}, but zerocontact_ammo.tsv names no replacement for it", entry.getKey(), data.getAmmoId());
                    continue;
                }
                ImmersiveMunitions.LOGGER.info("{} now fires {} in place of {} (Zero Contact installed)", entry.getKey(), to, data.getAmmoId());
                ammoField.set(data, to);
                String json = cache.get(entry.getKey());
                if (json != null) {
                    JsonObject object = JsonParser.parseString(json).getAsJsonObject();
                    object.addProperty("ammo", to.toString());
                    cache.put(entry.getKey(), object.toString());
                }
                changed++;
            }
            if (changed == 0) return;

            Field cacheField = CommonDataManager.class.getDeclaredField("networkCache");
            cacheField.setAccessible(true);
            cacheField.set(gunData, Map.copyOf(cache));
            // TaCZ builds its sync messages once after loading; rebuild them so players get the change
            Field messages = CommonAssetsManager.class.getDeclaredField("networkSyncMessages");
            messages.setAccessible(true);
            messages.set(manager, ServerMessageSyncGunPack.createMessages(manager.getNetworkCache()));
        } catch (ReflectiveOperationException | RuntimeException e) {
            ImmersiveMunitions.LOGGER.warn("Couldn't switch the Immersive Armorer's guns to standard ammo", e);
        }
    }

    // ---- Zero Contact stats for ammo it doesn't know ----

    // Zero Contact's key for a caliber's default round (its CaliberHelper.DEFAULT)
    private static final String DEFAULT_VARIANT = "tacz:ammo";

    /** Registers stats for the Immersive Armorer's ammo (armorer) and for the TaCZ calibers Zero Contact leaves out (tacz). */
    private static void registerStats(boolean armorer, boolean tacz) {
        if (!armorer && !tacz) return;
        Set<String> replaced = replacedAmmo();
        List<String> done = new ArrayList<>();
        try {
            Class<?> caliberClass = Class.forName("net.zerocontact.caliber.CaliberHelper$Caliber");
            Method createDefault = caliberClass.getMethod("createDefaultCaliberFromStack", String.class, ItemStack.class);
            Constructor<?> standard = caliberClass.getConstructor(String.class, int.class, float.class, int.class, float.class, float.class);
            Class<?> registry = Class.forName("net.zerocontact.caliber.registry.CaliberRegistry");
            Method register = registry.getMethod("register", caliberClass);
            Method get = registry.getMethod("get", String.class, String.class);
            RecordComponent[] components = caliberClass.getRecordComponents();
            Class<?>[] types = new Class<?>[components.length];
            for (int i = 0; i < components.length; i++) types[i] = components[i].getType();
            Constructor<?> constructor = caliberClass.getDeclaredConstructor(types);

            for (Ammo a : AMMO) {
                if (a.armorer() ? !armorer || replaced.contains(a.ammoId().getPath()) : !tacz) continue;
                String id = a.ammoId().toString();
                Object caliber;
                if (a.gun() == null) {
                    // TaCZ's calibers: Zero Contact's standard bullet, as it gives the calibers in its own table. If a
                    // Zero Contact update adds this one, its own stats win
                    if (((java.util.Optional<?>) get.invoke(null, id, DEFAULT_VARIANT)).isPresent()) continue;
                    caliber = standard.newInstance(id, 1, 1f, a.penetration(), a.flesh(), a.armor());
                } else {
                    // Zero Contact's own default for ammo it doesn't know: the gun's bullet (its speed, gravity,
                    // explosion and ignition), with no armour stats; ours replace those
                    ItemStack gun = GunItemBuilder.create().setId(a.gun()).build();
                    Object base = createDefault.invoke(null, id, gun);
                    Object[] values = new Object[components.length];
                    for (int i = 0; i < components.length; i++) {
                        values[i] = switch (components[i].getName()) {
                            case "penetrationClass" -> a.penetration();
                            case "fleshDamage" -> a.flesh();
                            case "armorDamage" -> a.armor();
                            case "baseDamageFactor" -> 1f;
                            default -> components[i].getAccessor().invoke(base);
                        };
                    }
                    caliber = constructor.newInstance(values);
                }
                register.invoke(null, caliber);
                done.add(id);
            }
            ImmersiveMunitions.LOGGER.info("Gave {} calibers Zero Contact stats: {}", done.size(), done);
        } catch (ReflectiveOperationException | RuntimeException e) {
            ImmersiveMunitions.LOGGER.warn("Couldn't give ammo Zero Contact stats", e);
        }
    }

    /** Takes the pack's replaced ammo (AP Ammo, .454 Casull) out of TaCZ's ammo tab, which lists every loaded ammo. */
    @EventBusSubscriber(modid = ImmersiveMunitions.MODID, bus = EventBusSubscriber.Bus.MOD)
    public static final class CreativeTab {
        private static final ResourceKey<CreativeModeTab> TACZ_AMMO_TAB =
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, ResourceLocation.fromNamespaceAndPath("tacz", "ammo"));

        @SubscribeEvent
        public static void onBuildTab(BuildCreativeModeTabContentsEvent event) {
            if (!event.getTabKey().equals(TACZ_AMMO_TAB) || replacedAmmo().isEmpty()) return;
            List<ItemStack> hidden = new ArrayList<>();
            for (ItemStack stack : event.getParentEntries()) if (ArmorerCompat.isReplacedStack(stack)) hidden.add(stack);
            for (ItemStack stack : event.getSearchEntries())
                if (ArmorerCompat.isReplacedStack(stack) && hidden.stream().noneMatch(h -> ItemStack.isSameItemSameComponents(h, stack))) hidden.add(stack);
            for (ItemStack stack : hidden) event.remove(stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        }
    }

    private ArmorerZeroContact() {}
}
