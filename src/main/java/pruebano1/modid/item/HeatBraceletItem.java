package pruebano1.modid.item;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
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
import net.minecraft.world.World;

import java.util.List;

/**
 * Brazalete de Calor (Etapa 2):
 * Al hacer clic derecho:
 * - Prende fuego durante 6 segundos a todos los enemigos en un área 5x5 (sin afectar jugadores ni aliados).
 * - Otorga Resistencia al Fuego al portador durante 5 segundos.
 * - Comparte el cooldown de 25 segundos con el resto de brazaletes.
 */
public class HeatBraceletItem extends Item {

    private static final float ENEMY_BURN_SECONDS = 6.0F;
    private static final int FIRE_RESISTANCE_TICKS = 5 * 20;
    private static final DustParticleEffect HEAT_RING_DUST = new DustParticleEffect(0xFF6D00, 1.15F);

    public HeatBraceletItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (BraceletHelper.isOnBraceletCooldown(user)) {
            return ActionResult.FAIL;
        }
        ItemStack stack = user.getStackInHand(hand);

        if (!world.isClient() && world instanceof ServerWorld serverWorld) {
            user.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, FIRE_RESISTANCE_TICKS, 0));

            List<LivingEntity> targets = BraceletHelper.findEnemyTargetsIn5x5(serverWorld, user);
            for (LivingEntity target : targets) {
                target.setOnFireFor(ENEMY_BURN_SECONDS);
                serverWorld.spawnParticles(
                        ParticleTypes.FLAME,
                        target.getX(), target.getBodyY(0.5D), target.getZ(),
                        10, 0.30D, 0.45D, 0.30D, 0.04D
                );
            }

            spawnHeatWaveParticles(serverWorld, user);
            BraceletHelper.applySharedCooldown(user);
            stack.damage(1, user, LivingEntity.getSlotForHand(hand));

            serverWorld.playSound(
                    null,
                    user.getX(), user.getY(), user.getZ(),
                    SoundEvents.ITEM_FIRECHARGE_USE,
                    SoundCategory.PLAYERS,
                    0.95F,
                    1.05F
            );
            serverWorld.playSound(
                    null,
                    user.getX(), user.getY(), user.getZ(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                    SoundCategory.PLAYERS,
                    0.75F,
                    1.25F
            );
        }

        return ActionResult.SUCCESS;
    }

    private static void spawnHeatWaveParticles(ServerWorld world, PlayerEntity user) {
        double y = user.getY() + 0.45D;
        for (int i = 0; i < 24; i++) {
            double angle = (Math.PI * 2.0D * i) / 24.0D;
            double rx = user.getX() + Math.cos(angle) * BraceletHelper.AREA_5X5_HALF_EXTENT;
            double rz = user.getZ() + Math.sin(angle) * BraceletHelper.AREA_5X5_HALF_EXTENT;
            world.spawnParticles(ParticleTypes.FLAME, rx, y, rz, 1, 0.05D, 0.12D, 0.05D, 0.02D);
            world.spawnParticles(HEAT_RING_DUST, rx, y + 0.35D, rz, 1, 0.05D, 0.08D, 0.05D, 0.01D);
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.heat_bracelet.desc").formatted(Formatting.GOLD));
    }
}
