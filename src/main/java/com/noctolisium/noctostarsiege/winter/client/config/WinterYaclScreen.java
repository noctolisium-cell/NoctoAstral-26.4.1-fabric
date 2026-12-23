package com.noctolisium.noctostarsiege.winter.client.config;

import dev.isxander.yacl3.api.ConfigCategory;
import dev.isxander.yacl3.api.Option;
import dev.isxander.yacl3.api.OptionDescription;
import dev.isxander.yacl3.api.OptionGroup;
import dev.isxander.yacl3.api.YetAnotherConfigLib;
import dev.isxander.yacl3.api.controller.FloatSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.IntegerSliderControllerBuilder;
import dev.isxander.yacl3.api.controller.TickBoxControllerBuilder;
import com.noctolisium.noctostarsiege.winter.client.WinterModuleClient;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class WinterYaclScreen {
    public static Screen create(Screen parent) {
        return YetAnotherConfigLib.createBuilder()
            .title(Component.literal("❄ ElayaPlus Winter — Настройки (YACL)"))
            .category(
                ConfigCategory.createBuilder()
                    .name(Component.literal("Атмосфера и Небо"))
                    .group(
                        OptionGroup.createBuilder()
                            .name(Component.literal("Снег и Звёздное Небо"))
                            .option(
                                Option.<Integer>createBuilder()
                                    .name(Component.literal("Плотность лёгкого снегопада"))
                                    .description(
                                        OptionDescription.of(
                                            Component.literal("Количество снежинок в ясную погоду (0 — выкл, 4 — стандарт, 8 — густой).")
                                        )
                                    )
                                    .binding(4, () -> WinterClientConfig.ambientSnowDensity, v -> WinterClientConfig.ambientSnowDensity = v)
                                    .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(0, 8).step(1))
                                    .build()
                            )
                            .option(
                                Option.<Integer>createBuilder()
                                    .name(Component.literal("Яркость Северного Сияния"))
                                    .description(
                                        OptionDescription.of(
                                            Component.literal("Интенсивность ночных дуг сияния в небе (совместимо с Sodium и Iris).")
                                        )
                                    )
                                    .binding(2, () -> WinterClientConfig.auroraIntensity, v -> WinterClientConfig.auroraIntensity = v)
                                    .controller(opt -> IntegerSliderControllerBuilder.create(opt).range(1, 5).step(1))
                                    .build()
                            )
                            .option(
                                Option.<Boolean>createBuilder()
                                    .name(Component.literal("Падающие звёзды ночью"))
                                    .description(
                                        OptionDescription.of(
                                            Component.literal("Одиночные метеоры в обычные ночи и звездопад во время события.")
                                        )
                                    )
                                    .binding(true, () -> WinterClientConfig.shootingStars, v -> WinterClientConfig.shootingStars = v)
                                    .controller(TickBoxControllerBuilder::create)
                                    .build()
                            )
                            .build()
                    )
                    .group(
                        OptionGroup.createBuilder()
                            .name(Component.literal("Эффекты игрока и Звук"))
                            .option(
                                Option.<Boolean>createBuilder().name(Component.literal("Морозное дыхание")).binding(true, () -> WinterClientConfig.frostBreath, v -> {
                                    WinterClientConfig.frostBreath = v;
                                    WinterModuleClient.clientFrostBreath = v;
                                }).controller(TickBoxControllerBuilder::create).build()
                            )
                            .option(
                                Option.<Boolean>createBuilder()
                                    .name(Component.literal("Морозный иней по краям экрана в метель"))
                                    .binding(true, () -> WinterClientConfig.frostVignette, v -> {
                                        WinterClientConfig.frostVignette = v;
                                        WinterModuleClient.clientFrostVignette = v;
                                    })
                                    .controller(TickBoxControllerBuilder::create)
                                    .build()
                            )
                            .option(
                                Option.<Float>createBuilder()
                                    .name(Component.literal("Громкость зимних звуков"))
                                    .binding(0.7F, () -> WinterClientConfig.winterSoundVolume, v -> WinterClientConfig.winterSoundVolume = v)
                                    .controller(opt -> FloatSliderControllerBuilder.create(opt).range(0.0F, 1.0F).step(0.05F))
                                    .build()
                            )
                            .build()
                    )
                    .build()
            )
            .save(WinterClientConfig::save)
            .build()
            .generateScreen(parent);
    }
}
