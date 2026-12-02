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
 * Brazalete de Salario Imperial (Etapa IV - El Palacio Nacional):
 * Emite un Decreto de Bienestar Grupal que cura y blinda a todo el escuadrón cercano
 * mientras aplica daño mágico y Debilidad a los enemigos próximos.
 */
public class SalarioImperialBraceletItem extends Item {

    public static final int MAX_DAMAGE = 120;
    private static final double SQUAD_RADIUS = 8.0D;
    private static final float SQUAD_HEAL = 8.0F; // 4 corazones al portador y aliados cercanos
    private static final float ENEMY_DAMAGE = 16.0F;
    private static final DustParticleEffect JADE_DUST = new DustParticleEffect(0x24A86B, 1.25F);
    private static final DustParticleEffect CYAN_SHARD_DUST = new DustParticleEffect(0x22D3EE, 1.10F);

    public SalarioImperialBraceletItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (BraceletHelper.isOnBraceletCooldown(user)) {
            return ActionResult.FAIL;
        }
        ItemStack stack = user.getStackInHand(hand);

        if (!world.isClient() && world instanceof ServerWorld serverWorld) {
            List<LivingEntity> squad = BraceletHelper.findFriendlySquadInArea(serverWorld, user, SQUAD_RADIUS);
            for (LivingEntity ally : squad) {
                ally.heal(SQUAD_HEAL);
                ally.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 12 * 20, 1, false, true, true));
                ally.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 8 * 20, 0, false, true, true));
                serverWorld.spawnParticles(
                        ParticleTypes.HAPPY_VILLAGER,
                        ally.getX(), ally.getBodyY(0.65D), ally.getZ(),
                        8, 0.35D, 0.40D, 0.35D, 0.02D
                );
            }

            List<LivingEntity> enemies = BraceletHelper.findEnemyTargetsInArea(serverWorld, user, 3.25D, 2.2D);
            for (LivingEntity enemy : enemies) {
                enemy.damage(serverWorld, serverWorld.getDamageSources().indirectMagic(user, user), ENEMY_DAMAGE);
                enemy.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, 7 * 20, 0));
                double dx = enemy.getX() - user.getX();
                double dz = enemy.getZ() - user.getZ();
                double len = Math.sqrt(dx * dx + dz * dz);
                if (len > 1.0E-4D) {
                    enemy.takeKnockback(0.95D, -(dx / len), -(dz / len));
                }
                serverWorld.spawnParticles(
                        CYAN_SHARD_DUST,
                        enemy.getX(), enemy.getBodyY(0.55D), enemy.getZ(),
                        10, 0.28D, 0.35D, 0.28D, 0.03D
                );
            }

            spawnImperialAura(serverWorld, user);
            BraceletHelper.applySharedCooldown(user);
            stack.damage(1, user, LivingEntity.getSlotForHand(hand));

            serverWorld.playSound(
                    null,
                    user.getX(), user.getY(), user.getZ(),
                    SoundEvents.BLOCK_BEACON_POWER_SELECT,
                    SoundCategory.PLAYERS,
                    0.95F,
                    1.15F
            );
            serverWorld.playSound(
                    null,
                    user.getX(), user.getY(), user.getZ(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                    SoundCategory.PLAYERS,
                    0.85F,
                    1.30F
            );
        }

        return ActionResult.SUCCESS;
    }

    private static void spawnImperialAura(ServerWorld world, PlayerEntity user) {
        double y = user.getY() + 0.50D;
        for (int i = 0; i < 28; i++) {
            double angle = (Math.PI * 2.0D * i) / 28.0D;
            double rx = user.getX() + Math.cos(angle) * 3.25D;
            double rz = user.getZ() + Math.sin(angle) * 3.25D;
            world.spawnParticles(JADE_DUST, rx, y, rz, 1, 0.06D, 0.12D, 0.06D, 0.01D);
            if (i % 2 == 0) {
                world.spawnParticles(CYAN_SHARD_DUST, rx, y + 0.35D, rz, 1, 0.05D, 0.10D, 0.05D, 0.01D);
            }
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.salario_imperial_bracelet.desc").formatted(Formatting.GREEN));
    }
}
