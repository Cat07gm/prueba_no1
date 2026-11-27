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
 * Partícula floral suave (pétalos rosas o flores blancas) que flota alrededor de Valii Uwu.
 */
public class ValiiFloralParticle extends SpriteBillboardParticle {

    private final float spinSpeed;
    private final double driftPhase;

    protected ValiiFloralParticle(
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
        this.velocityMultiplier = 0.94F;
        this.gravityStrength = 0.016F;
        this.velocityX = velocityX;
        this.velocityY = velocityY;
        this.velocityZ = velocityZ;
        this.scale = 0.045F + (this.random.nextFloat() * 0.025F);
        this.maxAge = 34 + this.random.nextInt(18);
        this.angle = this.random.nextFloat() * MathHelper.TAU;
        this.prevAngle = this.angle;
        this.spinSpeed = (this.random.nextBoolean() ? 1.0F : -1.0F) * (0.04F + this.random.nextFloat() * 0.05F);
        this.driftPhase = this.random.nextDouble() * MathHelper.TAU;
        this.setSpriteForAge(spriteProvider);
    }

    @Override
    public void tick() {
        this.prevAngle = this.angle;
        this.angle += this.spinSpeed;
        double wave = (this.age * 0.16D) + this.driftPhase;
        this.velocityX += Math.cos(wave) * 0.0014D;
        this.velocityZ += Math.sin(wave) * 0.0014D;

        super.tick();

        float lifeProgress = (float) this.age / (float) Math.max(1, this.maxAge);
        if (lifeProgress > 0.70F) {
            float fade = 1.0F - ((lifeProgress - 0.70F) / 0.30F);
            this.alpha = MathHelper.clamp(fade, 0.0F, 1.0F);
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
            return new ValiiFloralParticle(world, x, y, z, velocityX, velocityY, velocityZ, this.spriteProvider);
        }
    }
}
