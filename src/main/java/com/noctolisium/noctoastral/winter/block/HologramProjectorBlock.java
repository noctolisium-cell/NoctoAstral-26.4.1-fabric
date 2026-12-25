package com.noctolisium.noctoastral.winter.block;

import com.noctolisium.noctoastral.winter.block.entity.HologramProjectorBlockEntity;
import com.noctolisium.noctoastral.winter.item.YearShardItem;
import com.noctolisium.noctoastral.winter.network.WinterNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class HologramProjectorBlock extends BaseEntityBlock {
    public static final BooleanProperty HANGING = BlockStateProperties.HANGING;
    private static final VoxelShape SHAPE_FLOOR = Block.box(2.0, 0.0, 2.0, 14.0, 14.0, 14.0);
    private static final VoxelShape SHAPE_CEILING = Block.box(2.0, 2.0, 2.0, 14.0, 16.0, 14.0);

    public HologramProjectorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(HANGING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HANGING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        boolean hanging = ctx.getClickedFace() == Direction.DOWN;
        return this.defaultBlockState().setValue(HANGING, hanging);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HANGING) ? SHAPE_CEILING : SHAPE_FLOOR;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HologramProjectorBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        boolean holdingShard = stack.getItem() instanceof YearShardItem shard
                && shard.getElement() != YearShardItem.Element.CONSTELLATION;
        if (!player.isShiftKeyDown() && !holdingShard) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide()
            && level instanceof ServerLevel serverLevel
            && player instanceof ServerPlayer sp
            && level.getBlockEntity(pos) instanceof HologramProjectorBlockEntity hp) {
            if (hp.tryForgeConstellation(serverLevel, sp)) {
                sp.sendSystemMessage(Component.translatable("message.elayaplus_winter.constellation_forged"));
            } else {
                sp.sendSystemMessage(Component.translatable("message.elayaplus_winter.constellation_missing_shards"));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide()
            && level instanceof ServerLevel serverLevel
            && player instanceof ServerPlayer sp
            && level.getBlockEntity(pos) instanceof HologramProjectorBlockEntity hp) {
            if (sp.isShiftKeyDown()) {
                if (hp.tryForgeConstellation(serverLevel, sp)) {
                    sp.sendSystemMessage(Component.translatable("message.elayaplus_winter.constellation_forged"));
                } else {
                    sp.sendSystemMessage(Component.translatable("message.elayaplus_winter.constellation_missing_shards"));
                }

                return InteractionResult.SUCCESS;
            }

            hp.playPulseAnimation();
            WinterNetworking.sendOpenBlockGui(sp, "hologram", pos, hp.getColorIndex(), 0, hp.getHologramText(), "");
        }

        return InteractionResult.SUCCESS;
    }
}
