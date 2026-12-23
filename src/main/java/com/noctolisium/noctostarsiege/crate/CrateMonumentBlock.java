package com.noctolisium.noctostarsiege.crate;

import com.noctolisium.noctostarsiege.blocks.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Главный блок мультиблока 2x2x2 сундука-монумента (Модуль 06).
 * При установке размещает 7 невидимых блоков-делегатов; при разрушении очищает их.
 */
public class CrateMonumentBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    private final String defaultCrateType;

    public CrateMonumentBlock(Properties properties, String defaultCrateType) {
        super(properties);
        this.defaultCrateType = defaultCrateType;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public String getDefaultCrateType() {
        return defaultCrateType;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CrateMonumentBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide()) return;
        for (int dx = 0; dx <= 1; dx++) {
            for (int dy = 0; dy <= 1; dy++) {
                for (int dz = 0; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    BlockPos dp = pos.offset(dx, dy, dz);
                    if (level.getBlockState(dp).canBeReplaced()) {
                        level.setBlock(dp, ModBlocks.CRATE_DELEGATE.defaultBlockState()
                                .setValue(CrateDelegateBlock.OX, dx)
                                .setValue(CrateDelegateBlock.OY, dy)
                                .setValue(CrateDelegateBlock.OZ, dz), 3);
                    }
                }
            }
        }
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) {
            for (int dx = 0; dx <= 1; dx++) {
                for (int dy = 0; dy <= 1; dy++) {
                    for (int dz = 0; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        BlockPos dp = pos.offset(dx, dy, dz);
                        if (level.getBlockState(dp).is(ModBlocks.CRATE_DELEGATE)) {
                            level.removeBlock(dp, false);
                        }
                    }
                }
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            String type = defaultCrateType;
            if (level.getBlockEntity(pos) instanceof CrateMonumentBlockEntity be) {
                type = be.getCrateType();
            }
            CrateNetworking.sendOpenGui(sp, pos, type);
        }
        return InteractionResult.SUCCESS;
    }
}
