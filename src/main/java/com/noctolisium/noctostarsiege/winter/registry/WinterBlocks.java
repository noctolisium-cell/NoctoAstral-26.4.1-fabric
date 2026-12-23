package com.noctolisium.noctostarsiege.winter.registry;

import java.util.function.Function;
import com.noctolisium.noctostarsiege.winter.WinterModule;
import com.noctolisium.noctostarsiege.winter.block.FestiveLanternBlock;
import com.noctolisium.noctostarsiege.winter.block.FestiveSnowmanBlock;
import com.noctolisium.noctostarsiege.winter.block.GiftBoxBlock;
import com.noctolisium.noctostarsiege.winter.block.HologramProjectorBlock;
import com.noctolisium.noctostarsiege.winter.block.WallDecorBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;

public final class WinterBlocks {
    public static final Block HOLOGRAM_PROJECTOR = registerBlock(
        "hologram_projector", HologramProjectorBlock::new, Properties.of().strength(2.0F).lightLevel(s -> 12).noOcclusion()
    );
    public static final Block FESTIVE_SNOWMAN = registerBlock("festive_snowman", FestiveSnowmanBlock::new, Properties.of().strength(0.6F).noOcclusion());
    public static final Block GIFT_BOX = registerBlock("gift_box", GiftBoxBlock::new, Properties.of().strength(0.8F).noOcclusion());
    public static final Block FESTIVE_GARLAND = registerBlock(
        "festive_garland", WallDecorBlock::new, Properties.of().strength(0.2F).lightLevel(s -> 10).noCollision().noOcclusion()
    );
    public static final Block FESTIVE_LANTERN = registerBlock(
        "festive_lantern", FestiveLanternBlock::new, Properties.of().strength(1.5F).lightLevel(s -> 15).noOcclusion()
    );
    public static final Block HOLIDAY_WREATH = registerBlock("holiday_wreath", WallDecorBlock::new, Properties.of().strength(0.3F).noCollision().noOcclusion());

    private static Block registerBlock(String name, Function<Properties, Block> factory, Properties props) {
        ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, WinterModule.id(name));
        Block block = factory.apply(props.setId(blockKey));
        Registry.register(BuiltInRegistries.BLOCK, blockKey, block);
        ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, WinterModule.id(name));
        BlockItem blockItem = new BlockItem(block, new net.minecraft.world.item.Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
        Registry.register(BuiltInRegistries.ITEM, itemKey, blockItem);
        return block;
    }

    public static void register() {
    }
}
