package pruebano1.modid.client;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleFactory;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.util.math.MathHelper;

/**
 * Partícula animada de estrella crómica para los destellos y tajos de la Espada de Astralita Crómica.
 * Transiciona suavemente entre blanco estelar, cian celestial y violeta cósmico.
 */
public class AstralitaStarParticle extends SpriteBillboardParticle {

    private final SpriteProvider spriteProvider;
    private final float spinSpeed;

    protected AstralitaStarParticle(
            ClientWorld world,
            double x,
            double y,
            double z,
            double velocityX,
            double velocityY,
            double velocityZ,
            SpriteProvider spriteProvider
    ) {
        super(world, x, y, z, velocityX, velocityY, velocityZ);
        this.spriteProvider = spriteProvider;
        this.velocityMultiplier = 0.90F;
        this.gravityStrength = -0.008F;
        this.velocityX = velocityX;
        this.velocityY = velocityY;
        this.velocityZ = velocityZ;
        this.scale = 0.085F + (this.random.nextFloat() * 0.055F);
        this.maxAge = 16 + this.random.nextInt(10);
        this.angle = this.random.nextFloat() * MathHelper.TAU;
        this.prevAngle = this.angle;
        this.spinSpeed = (this.random.nextBoolean() ? 1.0F : -1.0F) * (0.11F + this.random.nextFloat() * 0.09F);
        this.setColor(0.88F, 0.98F, 1.0F);
        this.setSpriteForAge(spriteProvider);
    }

    @Override
    public void tick() {
        this.prevAngle = this.angle;
        this.angle += this.spinSpeed;
        super.tick();
        this.setSpriteForAge(this.spriteProvider);

        float t = MathHelper.clamp((float) this.age / (float) Math.max(1, this.maxAge), 0.0F, 1.0F);
        if (t < 0.50F) {
            float u = t * 2.0F;
            this.setColor(
                    MathHelper.lerp(u, 0.88F, 0.35F),
                    MathHelper.lerp(u, 0.98F, 0.76F),
                    MathHelper.lerp(u, 1.00F, 0.95F)
            );
        } else {
            float u = (t - 0.50F) * 2.0F;
            this.setColor(
                    MathHelper.lerp(u, 0.35F, 0.66F),
                    MathHelper.lerp(u, 0.76F, 0.44F),
                    MathHelper.lerp(u, 0.95F, 0.96F)
            );
        }
        if (t > 0.65F) {
            this.alpha = MathHelper.clamp(1.0F - ((t - 0.65F) / 0.35F), 0.0F, 1.0F);
        }
    }

    @Override
    public ParticleTextureSheet getType() {
        return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public int getBrightness(float tint) {
        return 15728880;
    }

    public static class Factory implements ParticleFactory<SimpleParticleType> {
        private final SpriteProvider spriteProvider;

        public Factory(SpriteProvider spriteProvider) {
            this.spriteProvider = spriteProvider;
        }

        @Override
        public Particle createParticle(
                SimpleParticleType type,
                ClientWorld world,
                double x,
                double y,
                double z,
                double velocityX,
                double velocityY,
                double velocityZ
        ) {
            return new AstralitaStarParticle(world, x, y, z, velocityX, velocityY, velocityZ, this.spriteProvider);
        }
    }
}
