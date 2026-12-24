package com.noctolisium.noctoastral.blocks;

import com.noctolisium.noctoastral.cosmetic.vfx.WinterAchievementTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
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
 * Новогодний носок (Модуль 09): настенный, без коллизии, тайный подарок + триггер достижения «Тайный Санта».
 */
public class ChristmasStockingBlock extends BaseEntityBlock {
    public enum StockingColor implements StringRepresentable {
        RED("red"), BLUE("blue"), GREEN("green");
        private final String name;
        StockingColor(String name) { this.name = name; }
        @Override public String getSerializedName() { return name; }
    }

    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");
    public static final EnumProperty<StockingColor> COLOR = EnumProperty.create("color", StockingColor.class);

    private static final VoxelShape SHAPE = Block.box(4.0, 2.0, 4.0, 12.0, 14.0, 12.0);

    public ChristmasStockingBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(FILLED, false)
                .setValue(COLOR, StockingColor.RED));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FILLED, COLOR);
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
        return new ChristmasStockingBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide() && placer instanceof Player p && level.getBlockEntity(pos) instanceof ChristmasStockingBlockEntity be) {
            be.setOwnerUuid(p.getUUID().toString());
        }
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof ChristmasStockingBlockEntity be) {
            ItemStack gift = be.takeStoredItem();
            if (!gift.isEmpty()) {
                popResource(level, pos, gift);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof ChristmasStockingBlockEntity be)) return InteractionResult.PASS;

        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);

        // Перекраска красителем
        if (held.is(Items.DYE.red()) || held.is(Items.DYE.blue()) || held.is(Items.DYE.green())) {
            StockingColor target = held.is(Items.DYE.blue()) ? StockingColor.BLUE
                    : (held.is(Items.DYE.green()) ? StockingColor.GREEN : StockingColor.RED);
            level.setBlock(pos, state.setValue(COLOR, target), 3);
            if (!player.isCreative()) held.shrink(1);
            return InteractionResult.SUCCESS;
        }

        if (be.getStoredItem().isEmpty()) {
            if (held.isEmpty()) {
                player.sendSystemMessage(Component.literal("§7Носок пуст — возьмите предмет в руку, чтобы положить тайный подарок."));
                return InteractionResult.SUCCESS;
            }
            be.triggerAnim("main", "jingle");
            be.setStoredItem(held.copy(), player.getGameProfile().name());
            if (!player.isCreative()) {
                player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            }
            level.setBlock(pos, state.setValue(FILLED, true), 3);
            level.playSound(null, pos, SoundEvents.BUNDLE_INSERT, SoundSource.BLOCKS, 0.8f, 1.15f);
            player.sendSystemMessage(Component.literal("§a✦ Вы тайно положили подарок в носок!"));
            if (player instanceof ServerPlayer sp && !player.getUUID().toString().equals(be.getOwnerUuid())) {
                WinterAchievementTracker.onSecretGiftGiven(sp);
            }
            return InteractionResult.SUCCESS;
        } else {
            boolean isOwner = be.getOwnerUuid().isEmpty() || be.getOwnerUuid().equals(player.getUUID().toString());
            if (!isOwner && !player.isShiftKeyDown()) {
                player.sendSystemMessage(Component.literal("§eВ носке уже лежит чей-то подарок. (Shift+ПКМ чтобы забрать)"));
                return InteractionResult.SUCCESS;
            }
            be.triggerAnim("main", "jingle");
            String sender = be.getSenderName();
            ItemStack gift = be.takeStoredItem();
            if (!player.getInventory().add(gift)) {
                player.drop(gift, false, Prediction.SERVER_ONLY);
            }
            level.setBlock(pos, state.setValue(FILLED, false), 3);
            level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.6f, 1.35f);
            player.sendSystemMessage(Component.literal("§6✦ В носке оказался подарок от §e"
                    + (sender.isEmpty() ? "Тайного Санты" : sender) + "§6!"));
            return InteractionResult.SUCCESS;
        }
    }
}
