package com.noctolisium.noctostarsiege.elaya.client;

import com.noctolisium.noctostarsiege.elaya.ElayaModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.RandomSource;

/**
 * Нативная анимированная спрайтовая частица ElayaPlus для MC 26.4.1 (Vulkan + OpenGL).
 */
public class ElayaSpriteParticle extends SingleQuadParticle {
    private static final int FRAME_COUNT = 8;
    private final TextureAtlasSprite[] frames;

    protected ElayaSpriteParticle(ClientLevel level, double x, double y, double z,
                                  double xd, double yd, double zd,
                                  TextureAtlasSprite[] frames,
                                  float r, float g, float b, float size, int life) {
        super(level, x, y, z, xd, yd, zd, frames[0]);
        this.frames = frames;
        this.rCol = r;
        this.gCol = g;
        this.bCol = b;
        this.lifetime = life;
        this.quadSize = size;
        this.gravity = 0.0f;
        this.hasPhysics = false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.removed && this.frames.length > 0) {
            int idx = Math.min(this.frames.length - 1, (this.age * this.frames.length) / Math.max(1, this.lifetime));
            this.setSprite(this.frames[idx]);
        }
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    public static final class Provider implements ParticleProvider<SimpleParticleType> {
        private final String spritePrefix;
        private final float r;
        private final float g;
        private final float b;
        private final float size;
        private final int baseLife;

        public Provider(String particleName) {
            switch (particleName) {
                case "flame_ember_orbit" -> {
                    this.spritePrefix = "arilo_ember";
                    this.r = 1.0f;
                    this.g = 0.62f;
                    this.b = 0.17f;
                    this.size = 0.24f;
                    this.baseLife = 14;
                }
                case "solar_arc" -> {
                    this.spritePrefix = "crimson_slash";
                    this.r = 1.0f;
                    this.g = 0.35f;
                    this.b = 0.14f;
                    this.size = 0.28f;
                    this.baseLife = 12;
                }
                case "supernova_ring" -> {
                    this.spritePrefix = "celestial_ring";
                    this.r = 0.95f;
                    this.g = 0.24f;
                    this.b = 0.16f;
                    this.size = 0.44f;
                    this.baseLife = 18;
                }
                default -> {
                    this.spritePrefix = particleName;
                    this.r = 1.0f;
                    this.g = 1.0f;
                    this.b = 1.0f;
                    this.size = 0.22f;
                    this.baseLife = 16;
                }
            }
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                       double x, double y, double z,
                                       double xd, double yd, double zd,
                                       RandomSource random) {
            TextureAtlas atlas = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.PARTICLES);
            TextureAtlasSprite[] frames = new TextureAtlasSprite[FRAME_COUNT];
            for (int i = 0; i < FRAME_COUNT; i++) {
                frames[i] = atlas.getSprite(ElayaModule.id(this.spritePrefix + "_" + i));
            }
            return new ElayaSpriteParticle(level, x, y, z, xd, yd, zd, frames,
                    this.r, this.g, this.b, this.size, this.baseLife + random.nextInt(8));
        }
    }
}
