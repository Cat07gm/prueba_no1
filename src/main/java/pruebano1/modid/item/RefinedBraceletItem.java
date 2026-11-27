package pruebano1.modid.item;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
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
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

/**
 * Brazalete Refinado (Etapa 3, forjado en Mesa de Herrería):
 * Al hacer clic derecho:
 * - Empuja hacia atrás e inflige 15 de daño instantáneo a todos los enemigos en un área 5x5,
 *   excluyendo jugadores y aliados, sin aplicar efectos adicionales.
 * - Comparte el cooldown de 25 segundos con el resto de brazaletes.
 */
public class RefinedBraceletItem extends Item {

    private static final float INSTANT_DAMAGE = 15.0F;
    private static final double KNOCKBACK_STRENGTH = 1.55D;
    private static final DustParticleEffect SCARLET_DUST = new DustParticleEffect(0xEF233C, 1.2F);
    private static final DustParticleEffect DARK_REFINED_DUST = new DustParticleEffect(0x3B3136, 1.0F);

    public RefinedBraceletItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (BraceletHelper.isOnBraceletCooldown(user)) {
            return ActionResult.FAIL;
        }
        ItemStack stack = user.getStackInHand(hand);

        if (!world.isClient() && world instanceof ServerWorld serverWorld) {
            Vec3d look = user.getRotationVec(1.0F);
            List<LivingEntity> targets = BraceletHelper.findEnemyTargetsIn5x5(serverWorld, user);
            for (LivingEntity target : targets) {
                double dx = target.getX() - user.getX();
                double dz = target.getZ() - user.getZ();
                double horizLen = Math.sqrt(dx * dx + dz * dz);
                double nx;
                double nz;
                if (horizLen > 1.0E-4D) {
                    nx = dx / horizLen;
                    nz = dz / horizLen;
                } else {
                    double lookLen = Math.sqrt(look.x * look.x + look.z * look.z);
                    nx = lookLen > 1.0E-4D ? (look.x / lookLen) : 0.0D;
                    nz = lookLen > 1.0E-4D ? (look.z / lookLen) : 1.0D;
                }

                target.damage(serverWorld, serverWorld.getDamageSources().indirectMagic(user, user), INSTANT_DAMAGE);
                target.takeKnockback(KNOCKBACK_STRENGTH, -nx, -nz);
                target.addVelocity(nx * 0.42D, 0.20D, nz * 0.42D);
                target.velocityModified = true;

                serverWorld.spawnParticles(
                        ParticleTypes.CRIT,
                        target.getX(), target.getBodyY(0.55D), target.getZ(),
                        12, 0.30D, 0.40D, 0.30D, 0.10D
                );
            }

            spawnShockwaveParticles(serverWorld, user);
            BraceletHelper.applySharedCooldown(user);
            stack.damage(1, user, LivingEntity.getSlotForHand(hand));

            serverWorld.playSound(
                    null,
                    user.getX(), user.getY(), user.getZ(),
                    SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK,
                    SoundCategory.PLAYERS,
                    1.0F,
                    0.90F
            );
            serverWorld.playSound(
                    null,
                    user.getX(), user.getY(), user.getZ(),
                    SoundEvents.BLOCK_ANVIL_LAND,
                    SoundCategory.PLAYERS,
                    0.45F,
                    1.55F
            );
        }

        return ActionResult.SUCCESS;
    }

    private static void spawnShockwaveParticles(ServerWorld world, PlayerEntity user) {
        double y = user.getY() + 0.55D;
        for (int i = 0; i < 24; i++) {
            double angle = (Math.PI * 2.0D * i) / 24.0D;
            double rx = user.getX() + Math.cos(angle) * BraceletHelper.AREA_5X5_HALF_EXTENT;
            double rz = user.getZ() + Math.sin(angle) * BraceletHelper.AREA_5X5_HALF_EXTENT;
            world.spawnParticles(SCARLET_DUST, rx, y, rz, 1, 0.06D, 0.10D, 0.06D, 0.02D);
            world.spawnParticles(DARK_REFINED_DUST, rx, y + 0.25D, rz, 1, 0.06D, 0.10D, 0.06D, 0.02D);
        }
        world.spawnParticles(ParticleTypes.SWEEP_ATTACK, user.getX(), user.getBodyY(0.5D), user.getZ(), 2, 0.6D, 0.1D, 0.6D, 0.0D);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.refined_scarlet_bracelet.desc").formatted(Formatting.DARK_RED));
    }
}
