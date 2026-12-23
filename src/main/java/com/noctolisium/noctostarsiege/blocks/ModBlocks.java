package com.noctolisium.noctostarsiege.blocks;

import com.noctolisium.noctostarsiege.core.NoctoStarSiegeMod;
import com.noctolisium.noctostarsiege.crate.CrateDelegateBlock;
import com.noctolisium.noctostarsiege.crate.CrateMonumentBlock;
import com.noctolisium.noctostarsiege.tree.CustomizableChristmasTreeBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

import java.util.function.Function;

/**
 * Регистрация всех новых блоков NoctoStarSiege 2.8.0 (Модули 06, 08, 09).
 */
public final class ModBlocks {
    // Модуль 06: Сундуки-монументы 2x2x2 + делегат
    public static final Block WINTER_CRATE_MONUMENT = registerBlock(
            "winter_crate_monument",
            p -> new CrateMonumentBlock(p, "winter_2026"),
            Properties.of().strength(4.0F, 1200.0F).lightLevel(s -> 12).noOcclusion(),
            true
    );
    public static final Block BASE_CRATE_MONUMENT = registerBlock(
            "base_crate_monument",
            p -> new CrateMonumentBlock(p, "base"),
            Properties.of().strength(4.0F, 1200.0F).lightLevel(s -> 10).noOcclusion(),
            true
    );
    public static final Block CRATE_DELEGATE = registerBlock(
            "crate_delegate",
            CrateDelegateBlock::new,
            Properties.of().strength(-1.0F, 3600000.0F).noOcclusion().noLootTable(),
            false
    );

    // Модуль 08: Наряжаемая ёлка 1x2
    public static final Block CUSTOM_CHRISTMAS_TREE = registerBlock(
            "custom_christmas_tree",
            CustomizableChristmasTreeBlock::new,
            Properties.of().strength(1.2F).lightLevel(s -> s.getValue(CustomizableChristmasTreeBlock.LIT) ? 13 : 0).noOcclusion(),
            true
    );

    // Модуль 09: 9 интерактивных и декоративных блоков
    public static final Block FROST_STREET_LANTERN = registerBlock(
            "frost_street_lantern",
            FrostStreetLanternBlock::new,
            Properties.of().strength(2.5F).lightLevel(s -> s.getValue(FrostStreetLanternBlock.PART) == FrostStreetLanternBlock.Part.UPPER ? 15 : 0).noOcclusion(),
            true
    );
    public static final Block CHRISTMAS_STOCKING = registerBlock(
            "christmas_stocking",
            ChristmasStockingBlock::new,
            Properties.of().strength(0.4F).noCollision().noOcclusion(),
            true
    );
    public static final Block WINTER_MUSIC_BOX = registerBlock(
            "winter_music_box",
            WinterMusicBoxBlock::new,
            Properties.of().strength(1.5F).noOcclusion(),
            true
    );
    public static final Block ICE_PEDESTAL = registerBlock(
            "ice_pedestal",
            IcePedestalBlock::new,
            Properties.of().strength(2.0F).lightLevel(s -> 7).noOcclusion(),
            true
    );
    public static final Block HOT_COCOA_MUG = registerBlock(
            "hot_cocoa_mug",
            HotCocoaMugBlock::new,
            Properties.of().strength(0.3F).noOcclusion(),
            true
    );
    public static final Block SNOW_GLOBE = registerBlock(
            "snow_globe",
            SnowGlobeBlock::new,
            Properties.of().strength(0.5F).lightLevel(s -> 4).noOcclusion(),
            true
    );
    public static final Block TANGERINE_PLATE = registerBlock(
            "tangerine_plate",
            TangerinePlateBlock::new,
            Properties.of().strength(0.3F).noOcclusion(),
            true
    );
    public static final Block ICICLE_FRINGE = registerBlock(
            "icicle_fringe",
            IcicleFringeBlock::new,
            Properties.of().strength(0.2F).lightLevel(s -> 10).noCollision().noOcclusion(),
            true
    );
    public static final Block FESTIVE_CARPET_RED_GOLD = registerBlock(
            "festive_carpet_red_gold",
            FestiveCarpetBlock::new,
            Properties.of().strength(0.2F).noOcclusion(),
            true
    );
    public static final Block FESTIVE_CARPET_BLUE_SILVER = registerBlock(
            "festive_carpet_blue_silver",
            FestiveCarpetBlock::new,
            Properties.of().strength(0.2F).noOcclusion(),
            true
    );
    public static final Block FESTIVE_CARPET_PINE = registerBlock(
            "festive_carpet_pine",
            FestiveCarpetBlock::new,
            Properties.of().strength(0.2F).noOcclusion(),
            true
    );

    // Ручной дробитель
    public static final Block HAND_CRUSHER = registerBlock(
            "hand_crusher",
            com.noctolisium.noctostarsiege.crusher.HandCrusherBlock::new,
            Properties.of().strength(3.5F, 6.0F).requiresCorrectToolForDrops(),
            true
    );

    private ModBlocks() {}

    private static Block registerBlock(String name, Function<Properties, Block> factory, Properties props, boolean withItem) {
        Identifier id = Identifier.fromNamespaceAndPath(NoctoStarSiegeMod.I, name);
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, id);
        Block block = factory.apply(props.setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, blockKey, block);
        if (withItem) {
            ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, id);
            BlockItem blockItem = new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
            Registry.register(BuiltInRegistries.ITEM, itemKey, blockItem);
        }
        return block;
    }

    public static void register() {
        // Триггерит статическую инициализацию
    }
}
