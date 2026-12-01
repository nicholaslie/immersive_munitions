package dev.immersive_munitions.registry;

import dev.immersive_munitions.ImmersiveMunitions;
import dev.immersive_munitions.press.ReloadingPressBlock;
import dev.immersive_munitions.press.ReloadingPressBlockEntity;
import dev.immersive_munitions.press.ReloadingPressMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The Turret Press: its block, item, block entity and menu. */
public final class ModReloadingPress {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ImmersiveMunitions.MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ImmersiveMunitions.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ImmersiveMunitions.MODID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, ImmersiveMunitions.MODID);

    public static final RegistryObject<ReloadingPressBlock> BLOCK = BLOCKS.register("reloading_press",
            () -> new ReloadingPressBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f, 6.0f)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<BlockItem> ITEM = ITEMS.register("reloading_press",
            () -> new BlockItem(BLOCK.get(), new Item.Properties()));
    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<ReloadingPressBlockEntity>> BLOCK_ENTITY =
            BLOCK_ENTITIES.register("reloading_press", () -> BlockEntityType.Builder.of(ReloadingPressBlockEntity::new, BLOCK.get()).build(null));
    public static final RegistryObject<MenuType<ReloadingPressMenu>> MENU = MENUS.register("reloading_press",
            () -> IForgeMenuType.create(ReloadingPressMenu::fromNetwork));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
    }

    private ModReloadingPress() {}
}
