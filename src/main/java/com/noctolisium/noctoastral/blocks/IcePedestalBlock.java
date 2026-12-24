package com.noctolisium.noctoastral.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Ледяной пьедестал (Модуль 09): свет 7, ПКМ ставит/забирает 1 предмет.
 */
public class IcePedestalBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Block.box(1.5, 0.0, 1.5, 14.5, 14.0, 14.5);

    public IcePedestalBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new IcePedestalBlockEntity(pos, state);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof IcePedestalBlockEntity be) {
            ItemStack item = be.getDisplayedItem();
            if (!item.isEmpty()) {
                popResource(level, pos, item.copy());
                be.setDisplayedItem(ItemStack.EMPTY);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, net.minecraft.core.Direction direction) {
        if (level.getBlockEntity(pos) instanceof IcePedestalBlockEntity be && !be.getDisplayedItem().isEmpty()) {
            return 15;
        }
        return 0;
    }

    @Override
    protected InteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hit
    ) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (stack.isEmpty()) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof IcePedestalBlockEntity be)) return InteractionResult.PASS;

        ItemStack current = be.getDisplayedItem();
        if (current.isEmpty()) {
            // Положить 1 предмет на пустой пьедестал
            be.setDisplayedItem(stack);
            be.playShimmer();
            if (!player.isCreative()) stack.shrink(1);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7f, 1.25f);
            return InteractionResult.SUCCESS;
        }

        if (ItemStack.isSameItemSameComponents(current, stack)) {
            // Клик тем же предметом — забрать с пьедестала
            ItemStack taken = current.copy();
            be.setDisplayedItem(ItemStack.EMPTY);
            be.playShimmer();
            if (!player.isCreative() && !player.getInventory().add(taken)) {
                player.drop(taken, false, Prediction.SERVER_ONLY);
            }
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6f, 1.1f);
            return InteractionResult.SUCCESS;
        }

        // Свап: забираем старый и сразу ставим новый предмет из руки
        ItemStack oldItem = current.copy();
        be.setDisplayedItem(stack);
        be.playShimmer();
        if (!player.isCreative()) {
            stack.shrink(1);
            if (!player.getInventory().add(oldItem)) {
                player.drop(oldItem, false, Prediction.SERVER_ONLY);
            }
        }
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7f, 1.35f);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof IcePedestalBlockEntity be)) return InteractionResult.PASS;

        ItemStack current = be.getDisplayedItem();
        if (current.isEmpty()) {
            be.playShimmer();
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.45f, 1.45f);
            return InteractionResult.SUCCESS;
        } else {
            ItemStack taken = current.copy();
            be.setDisplayedItem(ItemStack.EMPTY);
            be.playShimmer();
            if (player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()) {
                player.setItemInHand(InteractionHand.MAIN_HAND, taken);
            } else if (!player.getInventory().add(taken)) {
                player.drop(taken, false, Prediction.SERVER_ONLY);
            }
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6f, 1.1f);
            return InteractionResult.SUCCESS;
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rng) {
        if (rng.nextInt(4) == 0) {
            boolean hasItem = level.getBlockEntity(pos) instanceof IcePedestalBlockEntity be && !be.getDisplayedItem().isEmpty();
            level.addParticle(hasItem ? ParticleTypes.END_ROD : ParticleTypes.SNOWFLAKE,
                    pos.getX() + 0.5 + (rng.nextDouble() - 0.5) * 0.45,
                    pos.getY() + (hasItem ? 1.15 : 0.9),
                    pos.getZ() + 0.5 + (rng.nextDouble() - 0.5) * 0.45,
                    0.0, 0.018, 0.0);
        }
    }
}
