package dev.immersive_munitions.registry;

import dev.immersive_munitions.ImmersiveMunitions;
import dev.immersive_munitions.book.BlueprintBookBlock;
import dev.immersive_munitions.book.BlueprintBookBlockEntity;
import dev.immersive_munitions.book.BlueprintBookItem;
import dev.immersive_munitions.book.BlueprintBookMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The Blueprint Binder: its block (placed), item, block entity and menu. */
public final class ModBlueprintBook {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ImmersiveMunitions.MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ImmersiveMunitions.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ImmersiveMunitions.MODID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, ImmersiveMunitions.MODID);

    public static final RegistryObject<BlueprintBookBlock> BLOCK = BLOCKS.register("blueprint_book",
            () -> new BlueprintBookBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(0.5f)
                    .sound(SoundType.WOOD).noOcclusion().pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<BlueprintBookItem> ITEM = ITEMS.register("blueprint_book",
            () -> new BlueprintBookItem(BLOCK.get(), new Item.Properties().stacksTo(1)));
    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<BlueprintBookBlockEntity>> BLOCK_ENTITY = BLOCK_ENTITIES.register("blueprint_book",
            () -> BlockEntityType.Builder.of(BlueprintBookBlockEntity::new, BLOCK.get()).build(null));
    public static final RegistryObject<MenuType<BlueprintBookMenu>> MENU = MENUS.register("blueprint_book",
            () -> IForgeMenuType.create(BlueprintBookMenu::fromNetwork));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
    }

    private ModBlueprintBook() {}
}
