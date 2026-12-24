package com.noctolisium.noctoastral.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Кружка горячего какао (Модуль 09):
 * - До 3 кружек на блок (cups = 1..3), по 3 глотка в каждой (sips = 1..3)
 * - Глоток: +2 голода, +2.0 насыщения, мгновенно снимает обморожение, даёт эффект Согревания на 60 сек
 */
public class HotCocoaMugBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    public static final IntegerProperty CUPS = IntegerProperty.create("cups", 1, 3);
    public static final IntegerProperty SIPS = IntegerProperty.create("sips", 1, 3);

    private static final VoxelShape SHAPE = Block.box(4.0, 0.0, 4.0, 12.0, 6.0, 12.0);

    public HotCocoaMugBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(CUPS, 1)
                .setValue(SIPS, 3));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CUPS, SIPS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        int cups = state.getValue(CUPS);

        // Добавление ещё одной кружки на стол
        if (held.is(this.asItem()) && cups < 3) {
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(CUPS, cups + 1).setValue(SIPS, 3), 3);
                if (!player.isCreative()) held.shrink(1);
                level.playSound(null, pos, SoundEvents.BUNDLE_INSERT, SoundSource.BLOCKS, 0.7f, 1.3f);
            }
            return InteractionResult.SUCCESS;
        }

        // Глоток горячего какао
        if (!level.isClientSide()) {
            SimpleDecorBlockEntity.playAction(level, pos);
            player.getFoodData().eat(2, 2.0f);
            player.setTicksFrozen(0);
            player.addEffect(new MobEffectInstance(ModStatusEffects.WARMTH, 20 * 60, 0));
            level.playSound(null, pos, SoundEvents.GENERIC_DRINK.value(), SoundSource.PLAYERS, 0.8f, 1.05f);

            int sips = state.getValue(SIPS) - 1;
            if (sips > 0) {
                level.setBlock(pos, state.setValue(SIPS, sips), 3);
            } else if (cups > 1) {
                level.setBlock(pos, state.setValue(CUPS, cups - 1).setValue(SIPS, 3), 3);
            } else {
                level.removeBlock(pos, false);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rng) {
        if (rng.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    pos.getX() + 0.5 + (rng.nextDouble() - 0.5) * 0.2,
                    pos.getY() + 0.42,
                    pos.getZ() + 0.5 + (rng.nextDouble() - 0.5) * 0.2,
                    0.0, 0.015, 0.0);
        }
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SimpleDecorBlockEntity(pos, state);
    }
}
