package pruebano1.modid.item;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.passive.AllayEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import pruebano1.modid.ModItem;
import pruebano1.modid.entity.ActiveBossTracker;
import pruebano1.modid.entity.PibbleEntity;
import pruebano1.modid.entity.TonyCasinoNpcEntity;
import pruebano1.modid.entity.ValiiUwuEntity;
import pruebano1.modid.world.DrafteaCasinoManager;
import pruebano1.modid.world.LobbyTowerManager;

import java.util.List;

/**
 * Utilidad compartida para todos los brazaletes del mod:
 * - Unifica el enfriamiento (25s compartido entre las 4 variantes) y usos (100).
 * - Filtra objetivos hostiles en un área 5x5 alrededor del portador excluyendo jugadores y aliados.
 */
public final class BraceletHelper {

    public static final int SHARED_COOLDOWN_SECONDS = 25;
    public static final int SHARED_COOLDOWN_TICKS = SHARED_COOLDOWN_SECONDS * 20;
    public static final int SHARED_MAX_DAMAGE = 100;
    public static final double AREA_5X5_HALF_EXTENT = 2.5D;

    private static volatile ItemStack[] cachedBraceletStacks;

    private BraceletHelper() {
    }

    private static ItemStack[] getBraceletStacks() {
        ItemStack[] cached = cachedBraceletStacks;
        if (cached == null) {
            cached = new ItemStack[]{
                    new ItemStack(ModItem.SCARLET_BRACELET),
                    new ItemStack(ModItem.GOLDEN_SCARLET_BRACELET),
                    new ItemStack(ModItem.HEAT_BRACELET),
                    new ItemStack(ModItem.REFINED_SCARLET_BRACELET)
            };
            cachedBraceletStacks = cached;
        }
        return cached;
    }

    public static boolean isOnBraceletCooldown(PlayerEntity user) {
        ItemCooldownManager manager = user.getItemCooldownManager();
        for (ItemStack stack : getBraceletStacks()) {
            if (manager.isCoolingDown(stack)) {
                return true;
            }
        }
        return false;
    }

    public static void applySharedCooldown(PlayerEntity user) {
        ItemCooldownManager manager = user.getItemCooldownManager();
        for (ItemStack stack : getBraceletStacks()) {
            manager.set(stack, SHARED_COOLDOWN_TICKS);
        }
    }

    public static List<LivingEntity> findEnemyTargetsIn5x5(ServerWorld world, PlayerEntity user) {
        Box area = user.getBoundingBox().expand(AREA_5X5_HALF_EXTENT, 2.0D, AREA_5X5_HALF_EXTENT);
        return world.getEntitiesByClass(
                LivingEntity.class,
                area,
                candidate -> isValidEnemyTarget(world, user, candidate)
        );
    }

    public static boolean isValidEnemyTarget(ServerWorld world, PlayerEntity user, Entity candidate) {
        if (!(candidate instanceof LivingEntity living) || !living.isAlive() || living == user || living.isInvulnerable()) {
            return false;
        }
        if (living instanceof PlayerEntity
                || living instanceof PibbleEntity
                || living instanceof ValiiUwuEntity
                || living instanceof TonyCasinoNpcEntity
                || living instanceof MerchantEntity
                || living instanceof AllayEntity
                || living instanceof ArmorStandEntity) {
            return false;
        }
        if (living instanceof TameableEntity tameable && tameable.isTamed()) {
            return false;
        }
        if (living instanceof AbstractHorseEntity horse && horse.isTame()) {
            return false;
        }
        if (living instanceof IronGolemEntity golem && golem.isPlayerCreated()) {
            return false;
        }
        if (LobbyTowerManager.isProtected(world, living.getBlockPos())
                || DrafteaCasinoManager.isInSafeZone(world, living.getBlockPos())
                || ActiveBossTracker.isPlayerProtectedByBossCinematic(world, living.getBlockPos())) {
            return false;
        }
        if (living instanceof Monster || living.getType().getSpawnGroup() == SpawnGroup.MONSTER) {
            return true;
        }
        if (living instanceof Angerable angerable && angerable.hasAngerTime()) {
            return true;
        }
        return living instanceof MobEntity mob && mob.getTarget() != null;
    }
}
