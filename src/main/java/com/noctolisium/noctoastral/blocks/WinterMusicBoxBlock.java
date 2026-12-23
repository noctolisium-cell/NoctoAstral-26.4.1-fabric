package com.noctolisium.noctoastral.blocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Зимняя музыкальная шкатулка (Модуль 09):
 * - ПКМ вкл/выкл, Shift+ПКМ переключение мелодии
 * - При playing = true играет позиционные ноты и выпускает частицы NOTE
 */
public class WinterMusicBoxBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty PLAYING = BooleanProperty.create("playing");
    private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 9.0, 13.0);
    private static final float[] MELODY_PITCHES = { 1.0f, 1.18f, 1.33f, 1.5f, 1.18f, 1.0f };

    public WinterMusicBoxBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(PLAYING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PLAYING);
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
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WinterMusicBoxBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown() && level.getBlockEntity(pos) instanceof WinterMusicBoxBlockEntity be) {
            int next = be.nextTrack() + 1;
            player.sendSystemMessage(Component.literal("§b♪ Шкатулка: выбрана зимняя мелодия #" + next));
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.7f, 1.0f + next * 0.15f);
            return InteractionResult.SUCCESS;
        }
        boolean nextPlay = !state.getValue(PLAYING);
        level.setBlock(pos, state.setValue(PLAYING, nextPlay), 3);
        level.playSound(null, pos, nextPlay ? SoundEvents.NOTE_BLOCK_BELL.value() : SoundEvents.WOODEN_TRAPDOOR_CLOSE,
                SoundSource.BLOCKS, 0.7f, nextPlay ? 1.25f : 0.9f);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rng) {
        if (!state.getValue(PLAYING)) return;
        double color = (rng.nextInt(4) + 12) / 24.0;
        level.addParticle(ParticleTypes.NOTE, pos.getX() + 0.5, pos.getY() + 0.75, pos.getZ() + 0.5, color, 0.0, 0.0);
        if (rng.nextInt(2) == 0) {
            float pitch = MELODY_PITCHES[rng.nextInt(MELODY_PITCHES.length)];
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.4f, pitch, false);
        }
    }
}
