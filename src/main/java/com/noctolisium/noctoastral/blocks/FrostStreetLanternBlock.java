package com.noctolisium.noctoastral.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Уличный морозный фонарь 1x3 (Модуль 09):
 * - part = LOWER | MIDDLE | UPPER, свет 15 на UPPER
 * - fire_type = WARM_GOLD | ICE_BLUE (переключается льдом/снежком и огнивом/факелом/углём)
 */
public class FrostStreetLanternBlock extends Block implements EntityBlock {
    public enum Part implements StringRepresentable {
        LOWER("lower"), MIDDLE("middle"), UPPER("upper");
        private final String name;
        Part(String name) { this.name = name; }
        @Override public String getSerializedName() { return name; }
    }

    public enum FireType implements StringRepresentable {
        WARM_GOLD("warm_gold"), ICE_BLUE("ice_blue");
        private final String name;
        FireType(String name) { this.name = name; }
        @Override public String getSerializedName() { return name; }
    }

    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    public static final EnumProperty<FireType> FIRE_TYPE = EnumProperty.create("fire_type", FireType.class);

    // Точные хитбоксы под 3-блоковую модель v8 (Y = 0..46.8):
    // нижний постамент + узкий столб + верхний фонарь с крышей и шпилем
    private static final VoxelShape LOWER_SHAPE = Shapes.or(
            Block.box(3.5, 0.0, 3.5, 12.5, 6.5, 12.5),
            Block.box(5.0, 6.5, 5.0, 11.0, 10.5, 11.0),
            Block.box(6.5, 10.5, 6.5, 9.5, 16.0, 9.5)
    );
    private static final VoxelShape MIDDLE_SHAPE = Shapes.or(
            Block.box(6.5, 0.0, 6.5, 9.5, 16.0, 9.5),
            Block.box(5.25, 3.5, 5.25, 10.75, 9.0, 10.75),
            Block.box(5.5, 12.0, 5.5, 10.5, 16.0, 10.5)
    );
    private static final VoxelShape UPPER_SHAPE = Shapes.or(
            Block.box(4.0, 0.0, 4.0, 12.0, 10.5, 12.0),
            Block.box(3.0, 10.5, 3.0, 13.0, 13.0, 13.0),
            Block.box(6.5, 13.0, 6.5, 9.5, 15.0, 9.5)
    );

    public FrostStreetLanternBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PART, Part.LOWER)
                .setValue(FIRE_TYPE, FireType.ICE_BLUE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, FIRE_TYPE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(PART)) {
            case LOWER -> LOWER_SHAPE;
            case MIDDLE -> MIDDLE_SHAPE;
            case UPPER -> UPPER_SHAPE;
        };
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        Level level = ctx.getLevel();
        if (pos.getY() >= level.getMaxY() - 2) return null;
        if (!level.getBlockState(pos.above()).canBeReplaced(ctx) || !level.getBlockState(pos.above(2)).canBeReplaced(ctx)) {
            return null;
        }
        return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(PART, Part.MIDDLE), 3);
        level.setBlock(pos.above(2), state.setValue(PART, Part.UPPER), 3);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) {
            BlockPos base = switch (state.getValue(PART)) {
                case LOWER -> pos;
                case MIDDLE -> pos.below();
                case UPPER -> pos.below(2);
            };
            for (int dy = 0; dy <= 2; dy++) {
                BlockPos p = base.above(dy);
                if (!p.equals(pos) && level.getBlockState(p).is(this)) {
                    level.removeBlock(p, false);
                }
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        FireType target = null;
        if (stack.is(Items.ICE) || stack.is(Items.PACKED_ICE) || stack.is(Items.BLUE_ICE) || stack.is(Items.SNOWBALL)) {
            target = FireType.ICE_BLUE;
        } else if (stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.TORCH) || stack.is(Items.COAL) || stack.is(Items.CHARCOAL)) {
            target = FireType.WARM_GOLD;
        }
        if (target == null) return InteractionResult.TRY_WITH_EMPTY_HAND;

        if (!level.isClientSide()) {
            BlockPos base = switch (state.getValue(PART)) {
                case LOWER -> pos;
                case MIDDLE -> pos.below();
                case UPPER -> pos.below(2);
            };
            for (int dy = 0; dy <= 2; dy++) {
                BlockPos p = base.above(dy);
                BlockState s = level.getBlockState(p);
                if (s.is(this)) {
                    level.setBlock(p, s.setValue(FIRE_TYPE, target), 3);
                }
            }
            SimpleDecorBlockEntity.playAction(level, base);
            level.playSound(null, base.above(2),
                    target == FireType.ICE_BLUE ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.FIRECHARGE_USE,
                    SoundSource.BLOCKS, 0.7f, 1.2f);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rng) {
        if (state.getValue(PART) != Part.UPPER) return;
        if (rng.nextInt(3) == 0) {
            double x = pos.getX() + 0.5 + (rng.nextDouble() - 0.5) * 0.4;
            double y = pos.getY() + 0.65;
            double z = pos.getZ() + 0.5 + (rng.nextDouble() - 0.5) * 0.4;
            level.addParticle(state.getValue(FIRE_TYPE) == FireType.ICE_BLUE ? ParticleTypes.SNOWFLAKE : ParticleTypes.SMALL_FLAME,
                    x, y, z, 0.0, 0.015, 0.0);
        }
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PART) == Part.LOWER ? new SimpleDecorBlockEntity(pos, state) : null;
    }
}
