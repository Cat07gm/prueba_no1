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
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import pruebano1.modid.ModItem;
import pruebano1.modid.entity.ActiveBossTracker;
import pruebano1.modid.entity.AmloAllyEntity;
import pruebano1.modid.entity.CajeroOxxoEntity;
import pruebano1.modid.entity.ChapitoEntity;
import pruebano1.modid.entity.CharlieKirkAllyEntity;
import pruebano1.modid.entity.ChurrumaisEntity;
import pruebano1.modid.entity.PibbleEntity;
import pruebano1.modid.entity.RoqueEntity;
import pruebano1.modid.entity.TonyCasinoNpcEntity;
import pruebano1.modid.entity.ValiiUwuEntity;
import pruebano1.modid.entity.WhiteHousePrisonerEntity;
import pruebano1.modid.entity.ZioxEntity;
import pruebano1.modid.world.DrafteaCasinoManager;
import pruebano1.modid.world.LobbyTowerManager;

import java.util.List;

/** Gestión de estado y lógica compartida de todos los brazaletes por etapa. */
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
                    new ItemStack(ModItem.REFINED_SCARLET_BRACELET),
                    new ItemStack(ModItem.SALARIO_IMPERIAL_BRACELET),
                    new ItemStack(ModItem.ANORITA_BRACELET),
                    new ItemStack(ModItem.ASTRALITA_CROMICA_BRACELET)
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
        return findEnemyTargetsInArea(world, user, AREA_5X5_HALF_EXTENT, 2.0D);
    }

    public static List<LivingEntity> findEnemyTargetsInArea(
            ServerWorld world,
            PlayerEntity user,
            double horizHalfExtent,
            double vertHalfExtent
    ) {
        Box area = user.getBoundingBox().expand(horizHalfExtent, vertHalfExtent, horizHalfExtent);
        return world.getEntitiesByClass(
                LivingEntity.class,
                area,
                candidate -> isValidEnemyTarget(world, user, candidate)
        );
    }

    public static List<LivingEntity> findFriendlySquadInArea(
            ServerWorld world,
            PlayerEntity user,
            double radius
    ) {
        Box area = user.getBoundingBox().expand(radius, 3.5D, radius);
        return world.getEntitiesByClass(
                LivingEntity.class,
                area,
                candidate -> candidate.isAlive() && !candidate.isSpectator() && isFriendlySquadEntity(candidate)
        );
    }

    public static boolean isFriendlySquadEntity(Entity entity) {
        if (entity instanceof PlayerEntity
                || entity instanceof ValiiUwuEntity
                || entity instanceof RoqueEntity
                || entity instanceof ZioxEntity
                || entity instanceof CharlieKirkAllyEntity
                || entity instanceof AmloAllyEntity
                || entity instanceof ChurrumaisEntity
                || entity instanceof PibbleEntity) {
            return true;
        }
        return entity instanceof TameableEntity tameable && tameable.isTamed();
    }

    public static boolean isProtectedNpc(Entity entity) {
        return isFriendlySquadEntity(entity)
                || entity instanceof TonyCasinoNpcEntity
                || entity instanceof CajeroOxxoEntity
                || entity instanceof ChapitoEntity
                || entity instanceof WhiteHousePrisonerEntity
                || entity instanceof MerchantEntity
                || entity instanceof AllayEntity
                || entity instanceof ArmorStandEntity;
    }

    public static boolean isValidEnemyTarget(ServerWorld world, PlayerEntity user, Entity candidate) {
        if (!(candidate instanceof LivingEntity living) || !living.isAlive() || living == user || living.isInvulnerable()) {
            return false;
        }
        if (isProtectedNpc(living)) {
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
