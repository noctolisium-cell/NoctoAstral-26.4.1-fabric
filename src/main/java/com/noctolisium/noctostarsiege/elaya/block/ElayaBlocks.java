package com.noctolisium.noctostarsiege.elaya.block;

import com.noctolisium.noctostarsiege.elaya.ElayaModule;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class ElayaBlocks {
    public static Block ARILO_ALTAR;
    public static Block SPARK_PEDESTAL;
    public static Block ARILO_RUNE_STONE;

    private ElayaBlocks() {
    }

    public static void init() {
        ARILO_ALTAR = register("arilo_altar", BlockBehaviour.Properties.of().strength(4.0f).lightLevel(s -> 10));
        SPARK_PEDESTAL = register("spark_pedestal", BlockBehaviour.Properties.of().strength(3.0f).lightLevel(s -> 7));
        ARILO_RUNE_STONE = register("arilo_rune_stone", BlockBehaviour.Properties.of().strength(3.5f).lightLevel(s -> 5));
    }

    private static Block register(String name, BlockBehaviour.Properties props) {
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, ElayaModule.id(name));
        Block block = Registry.register(BuiltInRegistries.BLOCK, blockKey, new Block(props.setId(blockKey)));
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, ElayaModule.id(name));
        Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().setId(itemKey)));
        return block;
    }
}
