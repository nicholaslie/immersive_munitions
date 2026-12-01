package dev.immersive_munitions.registry;

import dev.immersive_munitions.ImmersiveMunitions;
import dev.immersive_munitions.press.ReloadingPressBlock;
import dev.immersive_munitions.press.ReloadingPressBlockEntity;
import dev.immersive_munitions.press.ReloadingPressMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Reloading Press: its block, item, block entity and menu. */
public final class ModReloadingPress {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, ImmersiveMunitions.MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, ImmersiveMunitions.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ImmersiveMunitions.MODID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ImmersiveMunitions.MODID);

    public static final DeferredHolder<Block, ReloadingPressBlock> BLOCK = BLOCKS.register("reloading_press",
            () -> new ReloadingPressBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f, 6.0f)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));
    public static final DeferredHolder<Item, BlockItem> ITEM = ITEMS.register("reloading_press",
            () -> new BlockItem(BLOCK.get(), new Item.Properties()));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ReloadingPressBlockEntity>> BLOCK_ENTITY =
            BLOCK_ENTITIES.register("reloading_press", () -> BlockEntityType.Builder.of(ReloadingPressBlockEntity::new, BLOCK.get()).build(null));
    public static final DeferredHolder<MenuType<?>, MenuType<ReloadingPressMenu>> MENU = MENUS.register("reloading_press",
            () -> IMenuTypeExtension.create(ReloadingPressMenu::fromNetwork));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
    }

    private ModReloadingPress() {}
}
