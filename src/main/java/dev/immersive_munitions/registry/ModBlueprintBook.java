package dev.immersive_munitions.registry;

import dev.immersive_munitions.ImmersiveMunitions;
import dev.immersive_munitions.book.BlueprintBookBlock;
import dev.immersive_munitions.book.BookContents;
import dev.immersive_munitions.book.BlueprintBookBlockEntity;
import dev.immersive_munitions.book.BlueprintBookItem;
import dev.immersive_munitions.book.BlueprintBookMenu;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Blueprint Binder: its block (placed), item, block entity and menu. */
public final class ModBlueprintBook {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, ImmersiveMunitions.MODID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, ImmersiveMunitions.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ImmersiveMunitions.MODID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ImmersiveMunitions.MODID);

    public static final DeferredHolder<Block, BlueprintBookBlock> BLOCK = BLOCKS.register("blueprint_book",
            () -> new BlueprintBookBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(0.5f)
                    .sound(SoundType.WOOD).noOcclusion().pushReaction(PushReaction.DESTROY)));
    public static final DeferredHolder<Item, BlueprintBookItem> ITEM = ITEMS.register("blueprint_book",
            () -> new BlueprintBookItem(BLOCK.get(), new Item.Properties().stacksTo(1)));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BlueprintBookBlockEntity>> BLOCK_ENTITY =
            BLOCK_ENTITIES.register("blueprint_book", () -> BlockEntityType.Builder.of(BlueprintBookBlockEntity::new, BLOCK.get()).build(null));
    public static final DeferredHolder<MenuType<?>, MenuType<BlueprintBookMenu>> MENU = MENUS.register("blueprint_book",
            () -> IMenuTypeExtension.create(BlueprintBookMenu::fromNetwork));

    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ImmersiveMunitions.MODID);
    /**
     * Set on a held book while its screen is open, so everyone sees it open in the reader's hand (its item model's
     * "reading" property). Synced to clients but never saved, so a book can't be left open by a crash.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> READING =
            COMPONENTS.registerComponentType("reading", builder -> builder.networkSynchronized(ByteBufCodecs.BOOL));
    /** A book's blueprints, one per blueprint type, saved with the item and copied to and from the placed book. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BookContents>> CONTENTS =
            COMPONENTS.registerComponentType("blueprints", builder -> builder.persistent(BookContents.CODEC).networkSynchronized(BookContents.STREAM_CODEC));

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
    }

    private ModBlueprintBook() {}
}
