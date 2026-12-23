package com.noctolisium.noctostarsiege.winter.registry;

import java.util.function.Function;
import com.noctolisium.noctostarsiege.winter.WinterModule;
import com.noctolisium.noctostarsiege.winter.item.SkyLanternItem;
import com.noctolisium.noctostarsiege.winter.item.YearShardItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;

public final class WinterItems {
    public static final Item YEAR_SHARD_FLAME = reg(
        "year_shard_flame", p -> new YearShardItem(YearShardItem.Element.FLAME, p), new Properties().stacksTo(16).rarity(Rarity.RARE)
    );
    public static final Item YEAR_SHARD_TIDE = reg(
        "year_shard_tide", p -> new YearShardItem(YearShardItem.Element.TIDE, p), new Properties().stacksTo(16).rarity(Rarity.RARE)
    );
    public static final Item YEAR_SHARD_ECHO = reg(
        "year_shard_echo", p -> new YearShardItem(YearShardItem.Element.ECHO, p), new Properties().stacksTo(16).rarity(Rarity.RARE)
    );
    public static final Item YEAR_SHARD_STORM = reg(
        "year_shard_storm", p -> new YearShardItem(YearShardItem.Element.STORM, p), new Properties().stacksTo(16).rarity(Rarity.RARE)
    );
    public static final Item YEAR_SHARD_CONSTELLATION = reg(
        "year_shard_constellation", p -> new YearShardItem(YearShardItem.Element.CONSTELLATION, p), new Properties().stacksTo(1).rarity(Rarity.EPIC)
    );
    public static final Item SKY_LANTERN = reg("sky_lantern", SkyLanternItem::new, new Properties().stacksTo(16).rarity(Rarity.UNCOMMON));

    private static Item reg(String name, Function<Properties, Item> factory, Properties props) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, WinterModule.id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(props.setId(key)));
    }

    public static void register() {
    }
}
