package com.noctolisium.noctostarsiege.crate;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Невидимый блок-делегат (7 ячеек мультиблока 2x2x2 сундука-монумента).
 * Хранит смещение (ox, oy, oz) до главного блока и перенаправляет ПКМ на него.
 */
public class CrateDelegateBlock extends Block {
    public static final IntegerProperty OX = IntegerProperty.create("ox", 0, 1);
    public static final IntegerProperty OY = IntegerProperty.create("oy", 0, 1);
    public static final IntegerProperty OZ = IntegerProperty.create("oz", 0, 1);

    public CrateDelegateBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(OX, 0).setValue(OY, 0).setValue(OZ, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OX, OY, OZ);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    public BlockPos getMasterPos(BlockPos selfPos, BlockState state) {
        return selfPos.offset(-state.getValue(OX), -state.getValue(OY), -state.getValue(OZ));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            BlockPos master = getMasterPos(pos, state);
            if (level.getBlockEntity(master) instanceof CrateMonumentBlockEntity be) {
                CrateNetworking.sendOpenGui(sp, master, be.getCrateType());
            }
        }
        return InteractionResult.SUCCESS;
    }
}
