package com.noctolisium.noctostarsiege.winter.block;

import com.noctolisium.noctostarsiege.winter.block.entity.FestiveSnowmanBlockEntity;
import com.noctolisium.noctostarsiege.winter.network.WinterNetworking;
import com.noctolisium.noctostarsiege.winter.registry.WinterParticles;
import com.noctolisium.noctostarsiege.winter.registry.WinterSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class FestiveSnowmanBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 24.0, 13.0);
    private static final VoxelShape COLLISION_SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 16.0, 13.0);

    public FestiveSnowmanBlock(Properties properties) {
        super(properties);
        this.registerDefaultState((BlockState)((BlockState)this.stateDefinition.any()).setValue(FACING, Direction.NORTH));
    }

    protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
        builder.add(new Property[]{FACING});
    }

    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return (BlockState)this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    protected BlockState rotate(BlockState state, Rotation rotation) {
        return (BlockState)state.setValue(FACING, rotation.rotate((Direction)state.getValue(FACING)));
    }

    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation((Direction)state.getValue(FACING)));
    }

    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION_SHAPE;
    }

    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FestiveSnowmanBlockEntity(pos, state);
    }

    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide()
            && level instanceof ServerLevel serverLevel
            && player instanceof ServerPlayer serverPlayer
            && level.getBlockEntity(pos) instanceof FestiveSnowmanBlockEntity snowman) {
            snowman.playWaveAnimation();
            serverLevel.playSound(null, pos, WinterSounds.WINTER_FROST_CHIME, SoundSource.BLOCKS, 0.65F, 1.15F);
            serverLevel.sendParticles(WinterParticles.WINTER_SNOWFLAKE, pos.getX() + 0.5, pos.getY() + 1.25, pos.getZ() + 0.5, 12, 0.32, 0.35, 0.32, 0.03);
            if (!player.isShiftKeyDown()) {
                WinterNetworking.sendOpenBlockGui(serverPlayer, "snowman", pos, snowman.getScarfStyle(), snowman.getHatStyle(), "", "");
            }
        }

        return InteractionResult.SUCCESS;
    }
}
