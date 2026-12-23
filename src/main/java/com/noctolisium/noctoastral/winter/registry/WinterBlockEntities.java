package com.noctolisium.noctoastral.winter.registry;

import com.noctolisium.noctoastral.winter.WinterModule;
import com.noctolisium.noctoastral.winter.block.entity.FestiveSnowmanBlockEntity;
import com.noctolisium.noctoastral.winter.block.entity.GiftBoxBlockEntity;
import com.noctolisium.noctoastral.winter.block.entity.HologramProjectorBlockEntity;
import com.noctolisium.noctoastral.winter.block.entity.WinterDecorBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class WinterBlockEntities {
    public static final BlockEntityType<FestiveSnowmanBlockEntity> FESTIVE_SNOWMAN = (BlockEntityType<FestiveSnowmanBlockEntity>)Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE,
        WinterModule.id("festive_snowman"),
        FabricBlockEntityTypeBuilder.create(FestiveSnowmanBlockEntity::new, new Block[]{WinterBlocks.FESTIVE_SNOWMAN}).build()
    );
    public static final BlockEntityType<HologramProjectorBlockEntity> HOLOGRAM_PROJECTOR = (BlockEntityType<HologramProjectorBlockEntity>)Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE,
        WinterModule.id("hologram_projector"),
        FabricBlockEntityTypeBuilder.create(HologramProjectorBlockEntity::new, new Block[]{WinterBlocks.HOLOGRAM_PROJECTOR}).build()
    );
    public static final BlockEntityType<GiftBoxBlockEntity> GIFT_BOX = (BlockEntityType<GiftBoxBlockEntity>)Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE,
        WinterModule.id("gift_box"),
        FabricBlockEntityTypeBuilder.create(GiftBoxBlockEntity::new, new Block[]{WinterBlocks.GIFT_BOX}).build()
    );
    public static final BlockEntityType<WinterDecorBlockEntity> WINTER_DECOR = (BlockEntityType<WinterDecorBlockEntity>)Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE,
        WinterModule.id("winter_decor"),
        FabricBlockEntityTypeBuilder.create(WinterDecorBlockEntity::new, new Block[]{WinterBlocks.FESTIVE_GARLAND, WinterBlocks.FESTIVE_LANTERN, WinterBlocks.HOLIDAY_WREATH}).build()
    );

    public static void register() {
    }
}
