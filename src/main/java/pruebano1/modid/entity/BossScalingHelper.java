package pruebano1.modid.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.world.DownedStateManager;

import java.util.List;

/**
 * Utilidad compartida para:
 * 1. Filtrar jugadores válidos en combate (ignorando jugadores caídos esperando reanimación).
 * 2. Escalar dinámicamente vida máxima, daño, defensa y recompensas de jefes/subjefes según cuántos MoMos
 *    haya en el área de pelea (+32% vida, +10% daño y +1 armadura hasta +4 por cada MoMo adicional al primero).
 */
public final class BossScalingHelper {

    private static final Identifier HEALTH_SCALE_ID = Identifier.of(Prueba_no1.MOD_ID, "momos_health_scale");
    private static final Identifier ATTACK_SCALE_ID = Identifier.of(Prueba_no1.MOD_ID, "momos_attack_scale");
    private static final Identifier ARMOR_SCALE_ID = Identifier.of(Prueba_no1.MOD_ID, "momos_armor_scale");

    public static final double HEALTH_BONUS_PER_EXTRA_PLAYER = 0.32D;
    public static final float DAMAGE_BONUS_PER_EXTRA_PLAYER = 0.10F;
    public static final double ARMOR_BONUS_PER_EXTRA_PLAYER = 1.0D;

    private BossScalingHelper() {
    }

    /**
     * Jugador apto para ser fijado como objetivo directo de jefes/mobs:
     * vivo, no espectador, no creativo y no caído en estado de arrastre.
     */
    public static boolean isValidCombatPlayer(@Nullable LivingEntity entity) {
        return entity instanceof PlayerEntity player
                && player.isAlive()
                && !player.isSpectator()
                && !player.isCreative()
                && !DownedStateManager.isDowned(player);
    }

    /** Predicado compatible con ActiveTargetGoal (TargetPredicate.EntityPredicate en Yarn 1.21.4). */
    public static boolean isValidCombatTarget(LivingEntity entity, ServerWorld world) {
        return isValidCombatPlayer(entity);
    }

    @Nullable
    public static ServerPlayerEntity findClosestValidPlayer(ServerWorld world, Entity boss, double range) {
        double maxDistSq = range * range;
        ServerPlayerEntity best = null;
        double bestDistSq = maxDistSq;
        for (ServerPlayerEntity p : world.getPlayers()) {
            if (!isValidCombatPlayer(p)) {
                continue;
            }
            double dSq = boss.squaredDistanceTo(p);
            if (dSq <= bestDistSq) {
                bestDistSq = dSq;
                best = p;
            }
        }
        return best;
    }

    /**
     * Cuenta participantes dentro de la arena (incluyendo recién caídos que aún están luchando por revivir
     * para evitar saltos bruscos de vida del jefe durante un rescate).
     */
    public static List<ServerPlayerEntity> collectArenaPlayers(ServerWorld world, Entity boss, double range) {
        double maxDistSq = range * range;
        return world.getPlayers(p ->
                p.isAlive()
                        && !p.isSpectator()
                        && !p.isCreative()
                        && boss.squaredDistanceTo(p) <= maxDistSq
        );
    }

    /**
     * Ajusta la vida máxima y daño base del jefe en función del número de jugadores activos en su arena.
     * Devuelve el número de jugadores adicionales (0 si hay 1 solo jugador, 1 si son 2, etc.).
     */
    public static int updateBossScaling(ServerWorld world, HostileEntity boss, double arenaRadius) {
        int participants = Math.max(1, collectArenaPlayers(world, boss, arenaRadius).size());
        int extraPlayers = participants - 1;

        EntityAttributeInstance maxHealthAttr = boss.getAttributeInstance(EntityAttributes.MAX_HEALTH);
        if (maxHealthAttr != null) {
            double desiredMultiplier = HEALTH_BONUS_PER_EXTRA_PLAYER * extraPlayers;
            EntityAttributeModifier existing = maxHealthAttr.getModifier(HEALTH_SCALE_ID);
            double currentMultiplier = existing != null ? existing.value() : 0.0D;

            if (Math.abs(currentMultiplier - desiredMultiplier) > 0.001D) {
                float oldMax = Math.max(1.0F, boss.getMaxHealth());
                float ratio = MathHelper.clamp(boss.getHealth() / oldMax, 0.0F, 1.0F);
                maxHealthAttr.removeModifier(HEALTH_SCALE_ID);
                if (desiredMultiplier > 0.0D) {
                    maxHealthAttr.addTemporaryModifier(new EntityAttributeModifier(
                            HEALTH_SCALE_ID,
                            desiredMultiplier,
                            EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE
                    ));
                }
                float newMax = boss.getMaxHealth();
                if (boss.isAlive()) {
                    boss.setHealth(MathHelper.clamp(ratio * newMax, 1.0F, newMax));
                }
            }
        }

        EntityAttributeInstance attackAttr = boss.getAttributeInstance(EntityAttributes.ATTACK_DAMAGE);
        if (attackAttr != null) {
            double desiredAtk = DAMAGE_BONUS_PER_EXTRA_PLAYER * extraPlayers;
            EntityAttributeModifier existing = attackAttr.getModifier(ATTACK_SCALE_ID);
            double currentAtk = existing != null ? existing.value() : 0.0D;
            if (Math.abs(currentAtk - desiredAtk) > 0.001D) {
                attackAttr.removeModifier(ATTACK_SCALE_ID);
                if (desiredAtk > 0.0D) {
                    attackAttr.addTemporaryModifier(new EntityAttributeModifier(
                            ATTACK_SCALE_ID,
                            desiredAtk,
                            EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE
                    ));
                }
            }
        }

        EntityAttributeInstance armorAttr = boss.getAttributeInstance(EntityAttributes.ARMOR);
        if (armorAttr != null && armorAttr.getBaseValue() > 0.0D) {
            double desiredArmor = Math.min(4.0D, ARMOR_BONUS_PER_EXTRA_PLAYER * extraPlayers);
            EntityAttributeModifier existing = armorAttr.getModifier(ARMOR_SCALE_ID);
            double currentArmor = existing != null ? existing.value() : 0.0D;
            if (Math.abs(currentArmor - desiredArmor) > 0.001D) {
                armorAttr.removeModifier(ARMOR_SCALE_ID);
                if (desiredArmor > 0.0D) {
                    armorAttr.addTemporaryModifier(new EntityAttributeModifier(
                            ARMOR_SCALE_ID,
                            desiredArmor,
                            EntityAttributeModifier.Operation.ADD_VALUE
                    ));
                }
            }
        }

        return extraPlayers;
    }

    public static float damageMultiplierForExtraPlayers(int extraPlayers) {
        return 1.0F + DAMAGE_BONUS_PER_EXTRA_PLAYER * Math.max(0, extraPlayers);
    }

    /**
     * Multiplicador total de daño para ataques especiales codificados manualmente:
     * incluye el escalado por jugadores conectados en arena y el bono de Fuerza si el jefe recibió un buff (ej. efecto "Je je").
     */
    public static float totalSpecialDamageMultiplier(LivingEntity boss, int extraPlayers) {
        float base = damageMultiplierForExtraPlayers(extraPlayers);
        if (boss != null && boss.hasStatusEffect(StatusEffects.STRENGTH)) {
            return base * 1.20F;
        }
        return base;
    }

    /** Comprueba si hay algún jefe o subjefe activo cerca de la posición del jugador. */
    public static boolean isNearActiveBoss(ServerWorld world, PlayerEntity player, double radius) {
        return ActiveBossTracker.isNearActiveBoss(world, player.getBlockPos(), radius);
    }
}
