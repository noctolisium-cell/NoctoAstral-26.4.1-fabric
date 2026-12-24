package com.noctolisium.noctoastral.winter.block;

import com.noctolisium.noctoastral.winter.block.entity.WinterDecorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class FestiveLanternBlock extends Block implements EntityBlock {
    private static final VoxelShape SHAPE = Block.box(5.0, 0.0, 5.0, 11.0, 10.0, 11.0);

    public FestiveLanternBlock(Properties properties) {
        super(properties);
    }

    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected net.minecraft.world.InteractionResult useWithoutItem(
        BlockState state,
        net.minecraft.world.level.Level level,
        BlockPos pos,
        net.minecraft.world.entity.player.Player player,
        net.minecraft.world.phys.BlockHitResult hit
    ) {
        WinterDecorBlockEntity.playChime(level, pos);
        return net.minecraft.world.InteractionResult.SUCCESS;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WinterDecorBlockEntity(pos, state);
    }
}
