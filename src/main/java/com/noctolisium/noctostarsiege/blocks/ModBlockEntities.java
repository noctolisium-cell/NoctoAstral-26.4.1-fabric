package com.noctolisium.noctostarsiege.blocks;

import com.noctolisium.noctostarsiege.core.NoctoStarSiegeMod;
import com.noctolisium.noctostarsiege.crate.CrateMonumentBlockEntity;
import com.noctolisium.noctostarsiege.tree.ChristmasTreeBlockEntity;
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
            Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "crate_monument"),
            FabricBlockEntityTypeBuilder.create(CrateMonumentBlockEntity::new,
                    new Block[]{ModBlocks.WINTER_CRATE_MONUMENT, ModBlocks.BASE_CRATE_MONUMENT}).build()
    );

    public static final BlockEntityType<ChristmasTreeBlockEntity> CHRISTMAS_TREE = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "christmas_tree"),
            FabricBlockEntityTypeBuilder.create(ChristmasTreeBlockEntity::new,
                    new Block[]{ModBlocks.CUSTOM_CHRISTMAS_TREE}).build()
    );

    public static final BlockEntityType<ChristmasStockingBlockEntity> CHRISTMAS_STOCKING = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "christmas_stocking"),
            FabricBlockEntityTypeBuilder.create(ChristmasStockingBlockEntity::new,
                    new Block[]{ModBlocks.CHRISTMAS_STOCKING}).build()
    );

    public static final BlockEntityType<WinterMusicBoxBlockEntity> WINTER_MUSIC_BOX = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "winter_music_box"),
            FabricBlockEntityTypeBuilder.create(WinterMusicBoxBlockEntity::new,
                    new Block[]{ModBlocks.WINTER_MUSIC_BOX}).build()
    );

    public static final BlockEntityType<IcePedestalBlockEntity> ICE_PEDESTAL = Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, "ice_pedestal"),
            FabricBlockEntityTypeBuilder.create(IcePedestalBlockEntity::new,
                    new Block[]{ModBlocks.ICE_PEDESTAL}).build()
    );

    private ModBlockEntities() {}

    public static void register() {
        // Триггерит статическую инициализацию
    }
}
