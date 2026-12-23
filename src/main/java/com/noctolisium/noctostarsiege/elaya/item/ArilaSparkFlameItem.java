package com.noctolisium.noctostarsiege.elaya.item;

import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.util.GeckoLibUtil;
import com.noctolisium.noctostarsiege.core.ModComponents;
import com.noctolisium.noctostarsiege.elaya.component.ElayaPlayerComponent;
import com.noctolisium.noctostarsiege.elaya.entity.ElayaParticles;
import com.noctolisium.noctostarsiege.elaya.sound.ElayaSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Искра Арилы: Пламя (Arila Spark: Flame) — эндгейм-реликвия ближнего боя (GeckoLib 5.6 + CCA 8.2.0).
 * - ЛКМ: гибридный удар (+2.5 маг. урона), цепной перескок до 2 врагов, стаки Жара (0..5; +2 по горящей цели).
 * - ПКМ (КД 8с / 7с с синергией Искр): Огненный рывок вперёд с поджогом и ослаблением.
 * - Shift+ПКМ (КД 28с): Сверхновая — сжигает все стаки Жара (+15% урона/стак, усиление на 5 стаках).
 * - Бонус при <35% ХП на всех активках.
 */
public class ArilaSparkFlameItem extends Item implements GeoItem {
    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_CHARGE = RawAnimation.begin().thenPlay("charge");
    private static final RawAnimation ANIM_HIT = RawAnimation.begin().thenPlay("hit");
    private static final RawAnimation ANIM_CAST = RawAnimation.begin().thenPlay("cast");

    private static final int DASH_COOLDOWN_TICKS = 160;     // 8 сек
    private static final int DASH_SYNERGY_REDUCTION = 20;   // -1 сек при наличии другой Искры Арилы
    private static final int NOVA_COOLDOWN_TICKS = 560;     // 28 сек

    public static Supplier<GeoRenderProvider> clientRendererFactory = null;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private static final ThreadLocal<Boolean> IN_CHAIN = ThreadLocal.withInitial(() -> false);

    public ArilaSparkFlameItem(Properties properties) {
        super(properties);
        GeoItem.registerSyncedAnimatable(this);
    }

    @Override
    public Component getName(ItemStack stack) {
        return ElayaTooltips.customName("arila_spark_flame");
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }

        ElayaPlayerComponent state = ModComponents.ELAYA_PLAYER_STATE.get(sp);
        if (sp.isShiftKeyDown()) {
            if (state.getFlameNovaCd() > 0) {
                sendCooldownActionBar(sp, "message.elayaplus.arila_spark_flame.cd_nova", state.getFlameNovaCd(), state);
                serverLevel.playSound(null, sp.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.4f, 0.6f);
                return InteractionResult.FAIL;
            }
            if (state.getFlameHeatStacks() <= 0) {
                sp.sendOverlayMessage(Component.translatable("message.elayaplus.arila_spark_flame.no_heat").withStyle(ChatFormatting.RED));
                serverLevel.playSound(null, sp.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.5f, 1.3f);
                return InteractionResult.FAIL;
            }
            castSupernova(serverLevel, sp, stack, state);
            return InteractionResult.SUCCESS;
        } else {
            if (state.getFlameDashCd() > 0) {
                sendCooldownActionBar(sp, "message.elayaplus.arila_spark_flame.cd_dash", state.getFlameDashCd(), state);
                serverLevel.playSound(null, sp.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.4f, 0.6f);
                return InteractionResult.FAIL;
            }
            castFlameDash(serverLevel, sp, stack, state);
            return InteractionResult.SUCCESS;
        }
    }

    /**
     * Вызывается из LivingEntityCleaveMixin при попадании ЛКМ этим артефактом.
     */
    public void onFlameHit(ServerLevel level, ServerPlayer attacker, LivingEntity target, ItemStack stack) {
        if (IN_CHAIN.get() || !isValidTarget(attacker, target)) {
            return;
        }

        ElayaPlayerComponent state = ModComponents.ELAYA_PLAYER_STATE.get(attacker);
        boolean wasBurning = target.isOnFire();
        int gain = wasBurning ? 2 : 1;
        state.addFlameHeat(gain);
        int stacks = state.getFlameHeatStacks();

        long animId = GeoItem.getOrAssignId(stack, level);
        this.triggerAnim(attacker, animId, "main", stacks >= ElayaPlayerComponent.MAX_FLAME_HEAT ? "charge" : "hit");

        boolean lowHp = isLowHealth(attacker);
        float bonusMult = lowHp ? 1.25f : 1.0f;
        float magicDamage = 2.5f * bonusMult;

        IN_CHAIN.set(true);
        try {
            target.hurtServer(level, level.damageSources().magic(), magicDamage);
            target.igniteForSeconds(wasBurning ? 4.0f : 2.5f);

            // Цепной перескок до 2 ближайших врагов
            double chainRadius = 4.5 + (hasOtherAriloSpark(attacker) ? 1.0 : 0.0);
            float chainDamage = (2.0f + 0.5f * stacks) * bonusMult;
            AABB box = target.getBoundingBox().inflate(chainRadius);
            List<LivingEntity> candidates = level.getEntitiesOfClass(LivingEntity.class, box,
                    e -> e != target && isValidTarget(attacker, e));
            candidates.sort(Comparator.comparingDouble(e -> e.distanceToSqr(target)));

            Vec3 from = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
            int jumps = Math.min(2, candidates.size());
            for (int i = 0; i < jumps; i++) {
                LivingEntity next = candidates.get(i);
                next.hurtServer(level, level.damageSources().magic(), chainDamage);
                next.igniteForSeconds(2.0f);
                spawnArcLine(level, from, next.position().add(0.0, next.getBbHeight() * 0.5, 0.0));
                from = next.position().add(0.0, next.getBbHeight() * 0.5, 0.0);
            }
        } finally {
            IN_CHAIN.set(false);
        }

        if (ElayaParticles.SOLAR_ARC != null) {
            level.sendParticles(ElayaParticles.SOLAR_ARC, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(),
                    6, 0.35, 0.35, 0.35, 0.04);
        }
        level.playSound(null, target.blockPosition(), ElayaSounds.SPARK_FLAME_HIT, SoundSource.PLAYERS, 0.85f, 1.05f + stacks * 0.05f);
        sendStatusActionBar(attacker, state);
    }

    private void castFlameDash(ServerLevel level, ServerPlayer player, ItemStack stack, ElayaPlayerComponent state) {
        boolean lowHp = isLowHealth(player);
        boolean sparkSynergy = hasOtherAriloSpark(player);

        int cd = Math.max(40, DASH_COOLDOWN_TICKS - (sparkSynergy ? DASH_SYNERGY_REDUCTION : 0));
        state.setFlameDashCd(cd);

        long animId = GeoItem.getOrAssignId(stack, level);
        this.triggerAnim(player, animId, "main", "cast");

        double dashDist = lowHp ? 11.0 : 9.0;
        Vec3 look = player.getLookAngle().normalize();
        Vec3 start = player.position().add(0.0, 1.0, 0.0);

        // Импульс рывка
        Vec3 velocity = new Vec3(look.x * (lowHp ? 1.85 : 1.55), Math.max(0.25, look.y * 0.65 + 0.25), look.z * (lowHp ? 1.85 : 1.55));
        player.setDeltaMovement(velocity);
        player.needsSync = true;
        player.fallDistance = 0.0f;

        player.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 1, false, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 40, lowHp ? 1 : 0, false, true, true));

        // Коридор урона вдоль траектории рывка
        Set<LivingEntity> hitSet = new HashSet<>();
        int steps = 10;
        IN_CHAIN.set(true);
        try {
            for (int i = 1; i <= steps; i++) {
                double dist = (dashDist * i) / steps;
                Vec3 point = start.add(look.scale(dist));
                if (ElayaParticles.SOLAR_ARC != null) {
                    level.sendParticles(ElayaParticles.SOLAR_ARC, point.x, point.y, point.z, 3, 0.35, 0.35, 0.35, 0.03);
                }
                level.sendParticles(ParticleTypes.FLAME, point.x, point.y, point.z, 3, 0.3, 0.25, 0.3, 0.02);

                AABB box = new AABB(point.x - 1.8, point.y - 1.5, point.z - 1.8, point.x + 1.8, point.y + 1.8, point.z + 1.8);
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> isValidTarget(player, e))) {
                    if (hitSet.add(target)) {
                        target.hurtServer(level, level.damageSources().playerAttack(player), 3.0f);
                        target.hurtServer(level, level.damageSources().magic(), 2.0f);
                        target.igniteForSeconds(4.0f);
                        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 0, false, true, true));
                    }
                }
            }
        } finally {
            IN_CHAIN.set(false);
        }

        if (!hitSet.isEmpty()) {
            state.addFlameHeat(Math.min(2, hitSet.size()));
        }

        level.playSound(null, player.blockPosition(), ElayaSounds.SPARK_FLAME_DASH, SoundSource.PLAYERS, 1.0f, lowHp ? 1.15f : 1.0f);
        sendStatusActionBar(player, state);
    }

    private void castSupernova(ServerLevel level, ServerPlayer player, ItemStack stack, ElayaPlayerComponent state) {
        int stacks = state.consumeAllFlameHeat();
        if (stacks <= 0) {
            return;
        }

        // Небольшая плата: 2 сытости или 2 ХП (не может убить владельца)
        if (!player.getAbilities().instabuild) {
            if (player.getFoodData().getFoodLevel() >= 4) {
                player.getFoodData().setFoodLevel(player.getFoodData().getFoodLevel() - 2);
            } else if (player.getHealth() > 4.0f) {
                player.setHealth(Math.max(2.0f, player.getHealth() - 2.0f));
            }
        }

        state.setFlameNovaCd(NOVA_COOLDOWN_TICKS);

        long animId = GeoItem.getOrAssignId(stack, level);
        this.triggerAnim(player, animId, "main", "cast");

        boolean lowHp = isLowHealth(player);
        boolean maxStacks = stacks >= ElayaPlayerComponent.MAX_FLAME_HEAT;
        double radius = 5.5 + 0.5 * stacks + (lowHp ? 1.5 : 0.0);
        float mult = (1.0f + 0.15f * stacks) * (lowHp ? 1.25f : 1.0f);
        float totalDamage = 8.0f * mult;
        float physPart = totalDamage * 0.5f;
        float magicPart = totalDamage * 0.5f;

        Vec3 center = player.position().add(0.0, 1.0, 0.0);
        AABB box = player.getBoundingBox().inflate(radius);
        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class, box,
                e -> isValidTarget(player, e) && e.distanceToSqr(player) <= radius * radius);

        IN_CHAIN.set(true);
        try {
            for (LivingEntity target : victims) {
                target.hurtServer(level, level.damageSources().playerAttack(player), physPart);
                target.hurtServer(level, level.damageSources().magic(), magicPart);
                target.igniteForSeconds(maxStacks ? 8.0f : (3.0f + stacks));
                target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1, false, true, true));

                // На 5 стаках: усиленная вспышка + отбрасывание от центра
                if (maxStacks) {
                    target.hurtServer(level, level.damageSources().magic(), 4.0f);
                    Vec3 knock = target.position().subtract(player.position());
                    double len = Math.max(0.2, knock.horizontalDistance());
                    target.push((knock.x / len) * 0.9, 0.35, (knock.z / len) * 0.9);
                }
            }

            // На 5 стаках: цепной отскок искр на врагов в +3 блоках от края сферы
            if (maxStacks) {
                double outerRadius = radius + 3.0;
                AABB outerBox = player.getBoundingBox().inflate(outerRadius);
                List<LivingEntity> outer = level.getEntitiesOfClass(LivingEntity.class, outerBox,
                        e -> isValidTarget(player, e)
                                && e.distanceToSqr(player) > radius * radius
                                && e.distanceToSqr(player) <= outerRadius * outerRadius);
                for (LivingEntity extra : outer) {
                    extra.hurtServer(level, level.damageSources().magic(), 4.0f * (lowHp ? 1.25f : 1.0f));
                    extra.igniteForSeconds(5.0f);
                    spawnArcLine(level, center, extra.position().add(0.0, extra.getBbHeight() * 0.5, 0.0));
                }
            }
        } finally {
            IN_CHAIN.set(false);
        }

        // Визуал расширяющегося кольца Сверхновой
        int ringPoints = 28;
        for (int i = 0; i < ringPoints; i++) {
            double a = (Math.PI * 2.0 * i) / ringPoints;
            double px = center.x + Math.cos(a) * (radius * 0.75);
            double pz = center.z + Math.sin(a) * (radius * 0.75);
            if (ElayaParticles.SUPERNOVA_RING != null) {
                level.sendParticles(ElayaParticles.SUPERNOVA_RING, px, center.y, pz, 1, 0.1, 0.1, 0.1, 0.02);
            }
            if (ElayaParticles.FLAME_EMBER_ORBIT != null) {
                level.sendParticles(ElayaParticles.FLAME_EMBER_ORBIT, px, center.y + 0.3, pz, 2, 0.25, 0.3, 0.25, 0.06);
            }
        }
        level.sendParticles(ParticleTypes.FLAME, center.x, center.y, center.z, 45, radius * 0.35, 0.8, radius * 0.35, 0.12);
        level.playSound(null, player.blockPosition(), ElayaSounds.SPARK_FLAME_SUPERNOVA, SoundSource.PLAYERS, 1.2f, maxStacks ? 0.9f : 1.05f);
        sendStatusActionBar(player, state);
    }

    private static void spawnArcLine(ServerLevel level, Vec3 from, Vec3 to) {
        if (ElayaParticles.SOLAR_ARC == null) return;
        int steps = 6;
        for (int i = 1; i <= steps; i++) {
            double t = (double) i / steps;
            double x = from.x + (to.x - from.x) * t;
            double y = from.y + (to.y - from.y) * t;
            double z = from.z + (to.z - from.z) * t;
            level.sendParticles(ElayaParticles.SOLAR_ARC, x, y, z, 1, 0.04, 0.04, 0.04, 0.0);
        }
    }

    private static boolean isValidTarget(ServerPlayer owner, LivingEntity target) {
        return target != owner
                && target.isAlive()
                && !target.isSpectator()
                && !target.isAlliedTo(owner);
    }

    private static boolean isLowHealth(ServerPlayer player) {
        return player.getHealth() < player.getMaxHealth() * 0.35f;
    }

    private static boolean hasOtherAriloSpark(ServerPlayer player) {
        Item echo = ElayaItems.ARTIFACTS.get("arilo_spark_echo");
        Item storm = ElayaItems.ARTIFACTS.get("arilo_spark_storm");
        Item tide = ElayaItems.ARTIFACTS.get("arilo_spark_tide");
        ItemStack off = player.getOffhandItem();
        if (isAnySpark(off, echo, storm, tide)) return true;
        for (int i = 0; i < 9; i++) {
            if (isAnySpark(player.getInventory().getItem(i), echo, storm, tide)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isAnySpark(ItemStack stack, Item echo, Item storm, Item tide) {
        if (stack.isEmpty()) return false;
        Item it = stack.getItem();
        return (echo != null && it == echo)
                || (storm != null && it == storm)
                || (tide != null && it == tide);
    }

    private static void sendStatusActionBar(ServerPlayer player, ElayaPlayerComponent state) {
        int stacks = state.getFlameHeatStacks();
        StringBuilder dots = new StringBuilder();
        for (int i = 0; i < ElayaPlayerComponent.MAX_FLAME_HEAT; i++) {
            dots.append(i < stacks ? "●" : "○");
        }
        String dashText = state.getFlameDashCd() > 0
                ? String.format(Locale.ROOT, "%.1fс", state.getFlameDashCd() / 20.0)
                : "✓";
        String novaText = state.getFlameNovaCd() > 0
                ? String.format(Locale.ROOT, "%.1fс", state.getFlameNovaCd() / 20.0)
                : "✓";
        player.sendOverlayMessage(
                Component.translatable("message.elayaplus.arila_spark_flame.hud", dots.toString(), stacks, dashText, novaText)
                        .withStyle(stacks >= ElayaPlayerComponent.MAX_FLAME_HEAT ? ChatFormatting.GOLD : ChatFormatting.YELLOW)
        );
    }

    private static void sendCooldownActionBar(ServerPlayer player, String key, int cdTicks, ElayaPlayerComponent state) {
        String sec = String.format(Locale.ROOT, "%.1f", cdTicks / 20.0);
        player.sendOverlayMessage(
                Component.translatable(key, sec, state.getFlameHeatStacks()).withStyle(ChatFormatting.RED)
        );
    }

    public static void appendTooltip(ItemStack stack, Consumer<Component> out) {
        // Полный HEX-лор рендерится нативно через DataComponents.LORE (в стиле ElayaPlus 1.2.3).
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("main", state -> state.setAndContinue(ANIM_IDLE))
                .triggerableAnim("charge", ANIM_CHARGE)
                .triggerableAnim("hit", ANIM_HIT)
                .triggerableAnim("cast", ANIM_CAST));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
        if (clientRendererFactory != null) {
            consumer.accept(clientRendererFactory.get());
        }
    }
}
