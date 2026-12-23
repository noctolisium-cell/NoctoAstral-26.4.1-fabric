package com.noctolisium.noctoastral.blocks;

import com.noctolisium.noctoastral.core.NoctoAstralMod;
import com.noctolisium.noctoastral.crate.CrateMonumentBlockEntity;
import com.noctolisium.noctoastral.tree.ChristmasTreeBlockEntity;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Регистрация всех BlockEntity для модулей 06, 08 и 09.
 */
public final class ModBlockEntities {
    public static final BlockEntityType<CrateMonumentBlockEntity> CRATE_MONUMENT = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "crate_monument"),
            FabricBlockEntityTypeBuilder.create(CrateMonumentBlockEntity::new,
                    new Block[]{ModBlocks.WINTER_CRATE_MONUMENT, ModBlocks.BASE_CRATE_MONUMENT}).build()
    );

    public static final BlockEntityType<ChristmasTreeBlockEntity> CHRISTMAS_TREE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "christmas_tree"),
            FabricBlockEntityTypeBuilder.create(ChristmasTreeBlockEntity::new,
                    new Block[]{ModBlocks.CUSTOM_CHRISTMAS_TREE}).build()
    );

    public static final BlockEntityType<ChristmasStockingBlockEntity> CHRISTMAS_STOCKING = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "christmas_stocking"),
            FabricBlockEntityTypeBuilder.create(ChristmasStockingBlockEntity::new,
                    new Block[]{ModBlocks.CHRISTMAS_STOCKING}).build()
    );

    public static final BlockEntityType<WinterMusicBoxBlockEntity> WINTER_MUSIC_BOX = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "winter_music_box"),
            FabricBlockEntityTypeBuilder.create(WinterMusicBoxBlockEntity::new,
                    new Block[]{ModBlocks.WINTER_MUSIC_BOX}).build()
    );

    public static final BlockEntityType<IcePedestalBlockEntity> ICE_PEDESTAL = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "ice_pedestal"),
            FabricBlockEntityTypeBuilder.create(IcePedestalBlockEntity::new,
                    new Block[]{ModBlocks.ICE_PEDESTAL}).build()
    );

    public static final BlockEntityType<SimpleDecorBlockEntity> SIMPLE_DECOR = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "simple_decor"),
            FabricBlockEntityTypeBuilder.create(SimpleDecorBlockEntity::new,
                    new Block[]{
                            ModBlocks.FROST_STREET_LANTERN,
                            ModBlocks.HOT_COCOA_MUG,
                            ModBlocks.SNOW_GLOBE,
                            ModBlocks.TANGERINE_PLATE,
                            ModBlocks.ICICLE_FRINGE,
                            ModBlocks.FESTIVE_CARPET_RED_GOLD,
                            ModBlocks.FESTIVE_CARPET_BLUE_SILVER,
                            ModBlocks.FESTIVE_CARPET_PINE
                    }).build()
    );

    private ModBlockEntities() {}

    public static void register() {
        // Триггерит статическую инициализацию
    }
}
