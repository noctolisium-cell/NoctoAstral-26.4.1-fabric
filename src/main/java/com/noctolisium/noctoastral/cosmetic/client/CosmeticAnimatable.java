package com.noctolisium.noctoastral.cosmetic.client;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager.ControllerRegistrar;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.util.GeckoLibUtil;
import com.noctolisium.noctoastral.cosmetic.model.CosmeticDefinition;
import net.minecraft.resources.Identifier;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Кэшируемый GeckoLib 5.6 GeoAnimatable для конкретного косметического слота на конкретном игроке.
 */
public final class CosmeticAnimatable implements GeoAnimatable {
    public enum MotionState {
        IDLE("idle"),
        WALK("walk"),
        SPRINT("sprint"),
        SNEAK("sneak"),
        JUMP("jump");

        private final String key;

        MotionState(String key) {
            this.key = key;
        }

        public String key() {
            return key;
        }
    }

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Map<String, RawAnimation> animationCache = new ConcurrentHashMap<>();

    private volatile CosmeticDefinition definition;
    private volatile MotionState motionState = MotionState.IDLE;

    public CosmeticAnimatable(CosmeticDefinition definition) {
        this.definition = definition;
    }

    public CosmeticDefinition getDefinition() {
        return definition;
    }

    public void updateState(CosmeticDefinition def, MotionState state) {
        this.definition = def;
        this.motionState = state != null ? state : MotionState.IDLE;
    }

    public Identifier getAnimationResource() {
        CosmeticDefinition def = this.definition;
        if (def != null && def.model() != null && def.model().animation() != null) {
            return def.model().animation();
        }
        return null;
    }

    @Override
    public void registerControllers(ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>("cosmetic_main", 4, state -> {
            CosmeticDefinition def = this.definition;
            if (def == null || def.model() == null || def.model().animation() == null) {
                return PlayState.STOP;
            }
            Map<String, String> states = def.model().animationStates();
            String animName = states.get(this.motionState.key());
            if (animName == null || animName.isBlank()) {
                animName = states.get("idle");
            }
            if (animName == null || animName.isBlank()) {
                animName = "animation." + def.id().getPath() + ".idle";
            }
            RawAnimation raw = animationCache.computeIfAbsent(animName, name -> RawAnimation.begin().thenLoop(name));
            return state.setAndContinue(raw);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
