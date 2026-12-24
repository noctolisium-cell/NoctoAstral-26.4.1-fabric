package com.noctolisium.noctoastral.client;

import com.noctolisium.noctoastral.client.renderer.ScorpionRenderer;
import com.noctolisium.noctoastral.core.NoctoAstralMod;
import com.noctolisium.noctoastral.cosmetic.client.CosmeticModuleClient;
import com.noctolisium.noctoastral.elaya.client.ElayaModuleClient;
import com.noctolisium.noctoastral.winter.client.WinterModuleClient;
import com.noctolisium.noctoastral.entity.ModEntities;
import com.noctolisium.noctoastral.item.EternitysBaneItem;
import com.noctolisium.noctoastral.item.ModItems;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.CreeperRenderer;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.state.CreeperRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class NoctoAstralClient implements ClientModInitializer {
    private static final Identifier NETHER_CREEPER_TEX = Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "textures/entity/t0.png");
    private static final Identifier END_CREEPER_TEX = Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "textures/entity/t1.png");
    private static final Identifier ICE_CREEPER_TEX = Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "textures/entity/t2.png");
    private static final Identifier SULFUR_CREEPER_TEX = Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "textures/entity/t3.png");
    private static final Identifier DESERT_SCORPION_TEX = Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "textures/entity/scorpion_desert.png");
    private static final Identifier RED_DESERT_SCORPION_TEX = Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "textures/entity/scorpion_red_desert.png");
    private static final Identifier SOUL_SCORPION_TEX = Identifier.fromNamespaceAndPath(NoctoAstralMod.I, "textures/entity/scorpion_soul.png");

    @Override
    public void onInitializeClient() {
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.NETHER_CREEPER, ctx -> new CreeperRenderer(ctx) {
            @Override
            public Identifier getTextureLocation(CreeperRenderState state) {
                return NETHER_CREEPER_TEX;
            }
        });

        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.END_CREEPER, ctx -> new CreeperRenderer(ctx) {
            @Override
            public Identifier getTextureLocation(CreeperRenderState state) {
                return END_CREEPER_TEX;
            }
        });

        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.ICE_CREEPER, ctx -> new CreeperRenderer(ctx) {
            @Override
            public Identifier getTextureLocation(CreeperRenderState state) {
                return ICE_CREEPER_TEX;
            }
        });

        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.SULFUR_CREEPER, ctx -> new CreeperRenderer(ctx) {
            @Override
            public Identifier getTextureLocation(CreeperRenderState state) {
                return SULFUR_CREEPER_TEX;
            }
        });

        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.DESERT_SCORPION, ctx -> new ScorpionRenderer(ctx, DESERT_SCORPION_TEX));
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.RED_DESERT_SCORPION, ctx -> new ScorpionRenderer(ctx, RED_DESERT_SCORPION_TEX));
        EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, ModEntities.SOUL_SCORPION, ctx -> new ScorpionRenderer(ctx, SOUL_SCORPION_TEX));

        // Экран ручного дробителя
        if (BuiltInClientRegistries.MENU_SCREEN instanceof net.minecraft.core.WritableRegistry<net.minecraft.client.gui.screens.MenuScreens.ScreenConstructor<?, ?>> writableMenuScreens) {
            net.minecraft.client.gui.screens.MenuScreens.register(
                    writableMenuScreens,
                    com.noctolisium.noctoastral.crusher.HandCrusherMenu.TYPE,
                    com.noctolisium.noctoastral.crusher.client.HandCrusherScreen::new
            );
        }

        // Локальная динамическая снежная буря Фонаря первородного льда
        StormWeatherClient.register();

        // Отдельная ветка ElayaPlus (клиент)
        ElayaModuleClient.init();
        // Отдельная ветка ElayaPlus: Winter (клиент)
        WinterModuleClient.init();
        // Ядро 3D-косметики и гардероба (клиент)
        CosmeticModuleClient.init();
        // Отдельная экспериментальная ветка Atum 2 (клиент)
        com.noctolisium.noctoastral.atum.client.AtumClient.init();

        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            if (stack.getItem() instanceof EternitysBaneItem) {
                EternitysBaneItem.appendTooltip(stack, lines::add);
            } else if (stack.getItem() instanceof com.noctolisium.noctoastral.elaya.item.ElayaArtifactItem artifact) {
                artifact.appendTooltip(stack, lines::add);
            } else if (stack.is(ModItems.BLACK_IRON_LANTERN)) {
                lines.add(Component.translatable("tooltip.noctostarsiege.black_iron_lantern.empty").withStyle(ChatFormatting.GRAY));
            } else if (stack.is(ModItems.STORM_BLACK_IRON_LANTERN)) {
                lines.add(Component.translatable("tooltip.noctostarsiege.black_iron_lantern.infused").withStyle(ChatFormatting.AQUA));
            } else if (stack.is(ModItems.HEART_OF_THE_STORM)) {
                lines.add(Component.translatable("tooltip.noctostarsiege.heart_of_the_storm.hint").withStyle(ChatFormatting.DARK_AQUA));
            } else if (stack.is(com.noctolisium.noctoastral.blocks.ModBlocks.HAND_CRUSHER.asItem())) {
                lines.add(Component.translatable("tooltip.noctostarsiege.hand_crusher").withStyle(ChatFormatting.GRAY));
            }
        });
    }
}
