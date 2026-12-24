package com.noctolisium.noctoastral.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Светящаяся бахрома-сосульки (Модуль 09): свет 10, noCollision, стыковка connect_left / connect_right.
 */
public class IcicleFringeBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty CONNECT_LEFT = BooleanProperty.create("connect_left");
    public static final BooleanProperty CONNECT_RIGHT = BooleanProperty.create("connect_right");
    private static final VoxelShape NORTH_SHAPE = Block.box(0.0, 4.0, 11.0, 16.0, 16.0, 16.0);
    private static final VoxelShape SOUTH_SHAPE = Block.box(0.0, 4.0, 0.0, 16.0, 16.0, 5.0);
    private static final VoxelShape EAST_SHAPE = Block.box(0.0, 4.0, 0.0, 5.0, 16.0, 16.0);
    private static final VoxelShape WEST_SHAPE = Block.box(11.0, 4.0, 0.0, 16.0, 16.0, 16.0);

    public IcicleFringeBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(CONNECT_LEFT, false)
                .setValue(CONNECT_RIGHT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CONNECT_LEFT, CONNECT_RIGHT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction clicked = ctx.getClickedFace();
        Direction facing = clicked.getAxis().isHorizontal() ? clicked : ctx.getHorizontalDirection().getOpposite();
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        boolean left = level.getBlockState(pos.relative(facing.getCounterClockWise())).is(this);
        boolean right = level.getBlockState(pos.relative(facing.getClockWise())).is(this);
        return this.defaultBlockState()
                .setValue(FACING, facing)
                .setValue(CONNECT_LEFT, left)
                .setValue(CONNECT_RIGHT, right);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH_SHAPE;
            case EAST -> EAST_SHAPE;
            case WEST -> WEST_SHAPE;
            default -> NORTH_SHAPE;
        };
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected net.minecraft.world.InteractionResult useWithoutItem(
        BlockState state,
        Level level,
        BlockPos pos,
        net.minecraft.world.entity.player.Player player,
        net.minecraft.world.phys.BlockHitResult hit
    ) {
        SimpleDecorBlockEntity.playAction(level, pos);
        return net.minecraft.world.InteractionResult.SUCCESS;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SimpleDecorBlockEntity(pos, state);
    }
}
