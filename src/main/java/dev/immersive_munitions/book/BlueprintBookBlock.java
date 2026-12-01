package dev.immersive_munitions.book;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Blueprint Binder set down on a block: a binder lying flat, facing the player who placed it. Right-click opens its
 * 27 blueprint slots; while anyone has them open it lies open (OPEN), and closes when the last one leaves. Its
 * blueprints live in the block entity, and go back into the item when it's broken (loot table copies the container).
 */
public class BlueprintBookBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<BlueprintBookBlock> CODEC = simpleCodec(BlueprintBookBlock::new);
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    // The models are drawn at 15.5/17 of their design size about the block's centre, so the open binder (covers either
    // side of a spine as wide as the closed binder is thick) is 15.5 wide and sits within its block. Closed: the boards
    // and spine (its plate standing a little proud), kept symmetric about the centre so it fits either way the spine
    // faces, 3.7 high with the brass. Open: the boards, pages and spine lying flat, 15.5 wide, 1.9 high
    private static final VoxelShape CLOSED_NS = box(3.75, 0, 3.3, 12.25, 3.75, 12.7), CLOSED_EW = box(3.3, 0, 3.75, 12.7, 3.75, 12.25);
    private static final VoxelShape OPEN_NS = box(0.25, 0, 3.3, 15.75, 1.9, 12.7), OPEN_EW = box(3.3, 0, 0.25, 12.7, 1.9, 15.75);

    public BlueprintBookBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean ns = state.getValue(FACING).getAxis() == Direction.Axis.Z;
        return state.getValue(OPEN) ? (ns ? OPEN_NS : OPEN_EW) : (ns ? CLOSED_NS : CLOSED_EW);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof BlueprintBookBlockEntity book) {
            // sneaking (with an empty hand; holding anything, sneaking uses the item instead) opens or closes the book
            if (player.isSecondaryUseActive()) book.toggleOpen();
            else player.openMenu(book, buf -> BookIndex.of(level, book.contents()).write(buf));
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof BlueprintBookBlockEntity book) book.recheckOpen();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BlueprintBookBlockEntity(pos, state);
    }
}
