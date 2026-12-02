package pruebano1.modid.item;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

/**
 * Brazalete Sónico de Anorita (Etapa V - La Cisterna):
 * Crea un Vórtice Hidrostático Sónico frente al portador que atrae enemigos al centro,
 * desintegra proyectiles hostiles cercanos y restaura oxígeno + movilidad acuática.
 */
public class AnoritaBraceletItem extends Item {

    public static final int MAX_DAMAGE = 140;
    private static final double VORTEX_HALF_EXTENT = 3.75D;
    private static final float SONIC_DAMAGE = 20.0F;
    private static final DustParticleEffect MAGENTA_SONIC_DUST = new DustParticleEffect(0xE879F9, 1.30F);
    private static final DustParticleEffect SLATE_ABYSS_DUST = new DustParticleEffect(0x3B4262, 1.15F);

    public AnoritaBraceletItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (BraceletHelper.isOnBraceletCooldown(user)) {
            return ActionResult.FAIL;
        }
        ItemStack stack = user.getStackInHand(hand);

        if (!world.isClient() && world instanceof ServerWorld serverWorld) {
            user.setAir(user.getMaxAir());
            user.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING, 10 * 20, 0, false, true, true));
            user.addStatusEffect(new StatusEffectInstance(StatusEffects.DOLPHINS_GRACE, 8 * 20, 0, false, true, true));

            Vec3d look = user.getRotationVec(1.0F);
            Vec3d horizLook = new Vec3d(look.x, 0.0D, look.z);
            if (horizLook.lengthSquared() > 1.0E-4D) {
                horizLook = horizLook.normalize();
            } else {
                horizLook = new Vec3d(0.0D, 0.0D, 1.0D);
            }
            Vec3d vortexCenter = user.getPos().add(horizLook.multiply(2.4D));

            // Desintegrar proyectiles enemigos en vuelo alrededor del jugador
            Box projArea = user.getBoundingBox().expand(5.5D, 3.5D, 5.5D);
            List<ProjectileEntity> projectiles = serverWorld.getEntitiesByClass(
                    ProjectileEntity.class,
                    projArea,
                    proj -> isHostileProjectile(proj)
            );
            for (ProjectileEntity proj : projectiles) {
                serverWorld.spawnParticles(
                        ParticleTypes.BUBBLE_POP,
                        proj.getX(), proj.getY(), proj.getZ(),
                        8, 0.15D, 0.15D, 0.15D, 0.04D
                );
                proj.discard();
            }

            List<LivingEntity> enemies = BraceletHelper.findEnemyTargetsInArea(serverWorld, user, VORTEX_HALF_EXTENT, 2.5D);
            for (LivingEntity enemy : enemies) {
                enemy.damage(serverWorld, serverWorld.getDamageSources().sonicBoom(user), SONIC_DAMAGE);
                enemy.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 5 * 20, 1));
                Vec3d pull = vortexCenter.subtract(enemy.getPos());
                double dist = pull.horizontalLength();
                if (dist > 0.25D) {
                    Vec3d pullDir = new Vec3d(pull.x / dist, 0.0D, pull.z / dist);
                    double pullScale = Math.min(0.85D, 0.30D + dist * 0.14D);
                    enemy.addVelocity(pullDir.x * pullScale, 0.16D, pullDir.z * pullScale);
                    enemy.velocityModified = true;
                }
                serverWorld.spawnParticles(
                        MAGENTA_SONIC_DUST,
                        enemy.getX(), enemy.getBodyY(0.5D), enemy.getZ(),
                        10, 0.25D, 0.35D, 0.25D, 0.02D
                );
            }

            spawnVortexParticles(serverWorld, vortexCenter);
            BraceletHelper.applySharedCooldown(user);
            stack.damage(1, user, LivingEntity.getSlotForHand(hand));

            serverWorld.playSound(
                    null,
                    user.getX(), user.getY(), user.getZ(),
                    SoundEvents.ENTITY_WARDEN_SONIC_BOOM,
                    SoundCategory.PLAYERS,
                    0.55F,
                    1.35F
            );
            serverWorld.playSound(
                    null,
                    user.getX(), user.getY(), user.getZ(),
                    SoundEvents.BLOCK_CONDUIT_ACTIVATE,
                    SoundCategory.PLAYERS,
                    0.85F,
                    1.20F
            );
        }

        return ActionResult.SUCCESS;
    }

    private static boolean isHostileProjectile(ProjectileEntity proj) {
        if (proj == null || !proj.isAlive()) {
            return false;
        }
        Entity owner = proj.getOwner();
        if (owner == null) {
            return false;
        }
        return !BraceletHelper.isFriendlySquadEntity(owner);
    }

    private static void spawnVortexParticles(ServerWorld world, Vec3d center) {
        world.spawnParticles(ParticleTypes.SONIC_BOOM, center.x, center.y + 0.9D, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        for (int i = 0; i < 28; i++) {
            double angle = (Math.PI * 2.0D * i) / 28.0D;
            double rx = center.x + Math.cos(angle) * 2.6D;
            double rz = center.z + Math.sin(angle) * 2.6D;
            world.spawnParticles(MAGENTA_SONIC_DUST, rx, center.y + 0.45D, rz, 1, 0.05D, 0.12D, 0.05D, 0.01D);
            world.spawnParticles(SLATE_ABYSS_DUST, rx, center.y + 0.80D, rz, 1, 0.05D, 0.12D, 0.05D, 0.01D);
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.anorita_bracelet.desc").formatted(Formatting.LIGHT_PURPLE));
    }
}
