package dev.immersive_munitions.press;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * The Turret Press on its wooden base, its front toward the player who placed it. Right-click pulls the lever;
 * sneak-right-click (with an empty hand) opens its screen; each redstone pulse pulls the lever too.
 */
public class ReloadingPressBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<ReloadingPressBlock> CODEC = simpleCodec(ReloadingPressBlock::new);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    // the base, the press's body and the lever, facing south; turned for the other facings
    private static final VoxelShape SOUTH = Shapes.or(box(0.5, 0, 0.5, 15.5, 2, 15.5), box(2.5, 2, 3, 13.5, 16, 11.5),
            box(3.75, 2, 10.5, 12.25, 6.4, 13.5), box(13.8, 2, 11.2, 15.2, 11, 16));   // the lever's lugs on their feet, and its handle on the right
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    public ReloadingPressBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.computeIfAbsent(state.getValue(FACING), ReloadingPressBlock::turned);
    }

    // the south-facing shape turned to face another way
    private static VoxelShape turned(Direction facing) {
        int turns = switch (facing) { case WEST -> 1; case NORTH -> 2; case EAST -> 3; default -> 0; };
        VoxelShape shape = SOUTH;
        for (int i = 0; i < turns; i++) {
            VoxelShape[] out = {Shapes.empty()};
            shape.forAllBoxes((x0, y0, z0, x1, y1, z1) -> out[0] = Shapes.or(out[0], Shapes.box(1 - z1, y0, x0, 1 - z0, y1, x1)));
            shape = out[0];
        }
        return shape;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof ReloadingPressBlockEntity press) {
            if (player.isSecondaryUseActive()) player.openMenu(press);
            else press.pull();
        }
        return InteractionResult.CONSUME;
    }

    // each redstone pulse (off to on) pulls the lever once
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        boolean powered = level.hasNeighborSignal(pos);
        if (powered == state.getValue(POWERED)) return;
        level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
        if (powered && level.getBlockEntity(pos) instanceof ReloadingPressBlockEntity press) press.pull();
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ReloadingPressBlockEntity press) {
            for (int i = 0; i < ReloadingPressBlockEntity.SLOTS; i++)
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), press.items().getStackInSlot(i));
            // an unfinished round's parts come back out
            for (ItemStack part : press.workParts()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), part);
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ReloadingPressBlockEntity(pos, state);
    }
}
