package pruebano1.modid.world;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.Difficulty;
import net.minecraft.world.Heightmap;
import pruebano1.modid.ModConfig;
import pruebano1.modid.ModItem;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hace que los mobs básicos de las dungeons ya completadas aparezcan de forma natural
 * (y poco frecuente) por el Overworld, en zonas oscuras como los hostiles vanilla.
 * El límite de mobs vivos crece con el número de etapas superadas, pero siempre bajo.
 */
public final class DungeonMobWorldSpawnManager {

    public static final String WORLD_SPAWN_TAG = "pruebano1_dungeon_world_spawn";

    private static final int CHECK_INTERVAL_TICKS = 400;          // cada 20 s
    private static final long MIN_SPAWN_COOLDOWN_TICKS = 1200L;   // mínimo 60 s entre spawns
    private static final float BASE_SPAWN_CHANCE = 0.18F;         // +0.03 por etapa superada
    private static final int MAX_GLOBAL_CAP = 6;
    private static final int MAX_NEAR_PLAYER = 2;                 // en radio de 64 bloques
    private static final double NEAR_RADIUS_SQ = 64.0D * 64.0D;
    private static final double DESPAWN_FAR_SQ = 96.0D * 96.0D;
    private static final double DESPAWN_IDLE_SQ = 32.0D * 32.0D;
    private static final int IDLE_LIFETIME_TICKS = 6000;          // 5 min sin jugador cerca

    private static final Set<MobEntity> LOADED = ConcurrentHashMap.newKeySet();
    private static int tickCounter = 0;
    private static long nextAllowedSpawnTick = 0L;

    private DungeonMobWorldSpawnManager() {
    }

    /** Mobs básicos (sin jefes ni minijefes) de cada dungeon. */
    private static List<EntityType<? extends MobEntity>> basicMobsFor(DungeonStage stage) {
        return switch (stage) {
            case ISLA_PENSTEIN -> List.of(
                    ModEntities.YOSTIN_BIBER, ModEntities.VITOR_JUGO,
                    ModEntities.FER_OVILLA, ModEntities.VALENTINA_PRIETA);
            case CASA_JOSE_TORRES -> List.of(
                    ModEntities.GUSGRI, ModEntities.TIA_KARI,
                    ModEntities.CARLITA, ModEntities.GRUPO_FIRME);
            case CASA_BLANCA -> List.of(
                    ModEntities.WHITE_HOUSE_GUARD_PISTOL, ModEntities.WHITE_HOUSE_GUARD_RIFLE,
                    ModEntities.WHITE_HOUSE_GUARD_BAZOOKA);
            case PALACIO_NACIONAL -> List.of(
                    ModEntities.PALACIO_ABANDERADO, ModEntities.PALACIO_SERVIDOR_NACION,
                    ModEntities.PALACIO_VOCERO_MANANERA, ModEntities.PALACIO_GRANADERO);
            case CISTERNA -> List.of(
                    ModEntities.CISTERNA_HOODED_MOLOTOV, ModEntities.CISTERNA_HOODED_SIGN,
                    ModEntities.CISTERNA_HOODED_GAS, ModEntities.CISTERNA_HOODED_BLOATED,
                    ModEntities.FEMINISTA, ModEntities.NINA_FUTBOLISTA);
            case ANTI_LON_TERRY -> List.of();
        };
    }

    public static void clearServerCaches() {
        LOADED.clear();
        tickCounter = 0;
        nextAllowedSpawnTick = 0L;
    }

    public static void onEntityLoaded(Entity entity, ServerWorld world) {
        if (world != null && entity instanceof MobEntity mob && mob.getCommandTags().contains(WORLD_SPAWN_TAG)) {
            LOADED.add(mob);
        }
    }

    public static void onEntityUnloaded(Entity entity) {
        if (entity instanceof MobEntity mob) {
            LOADED.remove(mob);
        }
    }

    public static void tickServer(MinecraftServer server) {
        if (server == null) {
            return;
        }
        ModConfig cfg = ModConfig.get();
        tickCounter++;
        int interval = Math.max(20, cfg.dungeonWorldSpawnIntervalTicks);
        if (tickCounter < interval) {
            return;
        }
        tickCounter = 0;

        ServerWorld world = server.getOverworld();
        if (world == null) {
            return;
        }

        // Limpieza / despawn propio.
        int alive = 0;
        Iterator<MobEntity> it = LOADED.iterator();
        while (it.hasNext()) {
            MobEntity mob = it.next();
            if (!mob.isAlive() || mob.isRemoved()) {
                it.remove();
                continue;
            }
            ServerPlayerEntity nearest = (ServerPlayerEntity) mob.getWorld().getClosestPlayer(mob, -1.0D);
            double distSq = nearest == null ? Double.MAX_VALUE : nearest.squaredDistanceTo(mob);
            if (distSq > DESPAWN_FAR_SQ || (mob.age > IDLE_LIFETIME_TICKS && distSq > DESPAWN_IDLE_SQ)) {
                mob.discard();
                it.remove();
                continue;
            }
            alive++;
        }

        if (!cfg.dungeonWorldSpawnsEnabled || cfg.dungeonWorldMaxMobs <= 0
                || world.getDifficulty() == Difficulty.PEACEFUL || world.getPlayers().isEmpty()) {
            return;
        }
        DungeonProgressionState state = DungeonProgressionState.get(server);
        if (state == null) {
            return;
        }
        List<DungeonStage> unlocked = new ArrayList<>();
        for (DungeonStage stage : DungeonStage.values()) {
            if (state.isDungeonCompleted(stage) && !basicMobsFor(stage).isEmpty()) {
                unlocked.add(stage);
            }
        }
        if (unlocked.isEmpty()) {
            return;
        }

        boolean nocheReds = NocheRedsManager.isNocheRedsActive(world);
        int baseCap = Math.min(cfg.dungeonWorldMaxMobs, 2 + unlocked.size() * 2);
        int cap = nocheReds
                ? Math.min(48, Math.max(baseCap, Math.round(baseCap * cfg.dungeonWorldNocheRedsCapMultiplier)))
                : baseCap;
        if (alive >= cap) {
            return;
        }
        long now = world.getTime();
        if (now < nextAllowedSpawnTick) {
            return;
        }
        float chance = BASE_SPAWN_CHANCE + 0.03F * unlocked.size() + (nocheReds ? 0.25F : 0.0F);
        if (world.random.nextFloat() >= Math.min(0.95F, chance)) {
            return;
        }

        List<ServerPlayerEntity> candidates = new ArrayList<>();
        for (ServerPlayerEntity sp : world.getPlayers()) {
            if (!sp.isSpectator() && !sp.isCreative() && sp.isAlive()) {
                candidates.add(sp);
            }
        }
        if (candidates.isEmpty()) {
            return;
        }
        ServerPlayerEntity anchor = candidates.get(world.random.nextInt(candidates.size()));

        int maxNear = nocheReds ? (MAX_NEAR_PLAYER + 2) : MAX_NEAR_PLAYER;
        int nearAnchor = 0;
        for (MobEntity mob : LOADED) {
            if (mob.getWorld() == world && mob.squaredDistanceTo(anchor) < NEAR_RADIUS_SQ) {
                nearAnchor++;
            }
        }
        if (nearAnchor >= maxNear) {
            return;
        }

        BlockPos spawnPos = findDarkSpawnPos(world, anchor);
        if (spawnPos == null) {
            return;
        }

        int groupSize;
        if (nocheReds && cap - alive >= 3) {
            groupSize = 2 + world.random.nextInt(2); // patrulla mixta de 2-3 en Noche Reds
        } else {
            groupSize = (cap - alive >= 2 && world.random.nextFloat() < 0.25F) ? 2 : 1;
        }
        groupSize = Math.min(groupSize, cap - alive);

        boolean spawnedAny = false;
        DungeonStage fixedStage = unlocked.get(world.random.nextInt(unlocked.size()));
        for (int i = 0; i < groupSize; i++) {
            // En Noche Reds cada miembro de la patrulla puede ser de cualquier etapa desbloqueada
            DungeonStage memberStage = nocheReds ? unlocked.get(world.random.nextInt(unlocked.size())) : fixedStage;
            List<EntityType<? extends MobEntity>> pool = basicMobsFor(memberStage);
            if (pool.isEmpty()) {
                continue;
            }
            EntityType<? extends MobEntity> type = pool.get(world.random.nextInt(pool.size()));
            MobEntity mob = type.create(world, SpawnReason.NATURAL);
            if (mob == null) {
                continue;
            }
            double ox = i == 0 ? 0.0D : (world.random.nextDouble() - 0.5D) * 2.5D;
            double oz = i == 0 ? 0.0D : (world.random.nextDouble() - 0.5D) * 2.5D;
            mob.refreshPositionAndAngles(spawnPos.getX() + 0.5D + ox, spawnPos.getY(), spawnPos.getZ() + 0.5D + oz,
                    world.random.nextFloat() * 360.0F, 0.0F);
            if (!world.isSpaceEmpty(mob)) {
                continue;
            }
            mob.initialize(world, world.getLocalDifficulty(spawnPos), SpawnReason.NATURAL, null);
            mob.addCommandTag(WORLD_SPAWN_TAG);
            if (world.spawnEntity(mob)) {
                LOADED.add(mob);
                spawnedAny = true;
            }
        }
        if (spawnedAny) {
            long cooldown = nocheReds ? (MIN_SPAWN_COOLDOWN_TICKS / 2L) : MIN_SPAWN_COOLDOWN_TICKS;
            nextAllowedSpawnTick = now + cooldown;
        }
    }

    public static void onMobDeath(ServerWorld world, LivingEntity entity, DamageSource source) {
        if (world == null || !(entity instanceof MobEntity mob) || !mob.getCommandTags().contains(WORLD_SPAWN_TAG)) {
            return;
        }
        boolean killedByPlayer = source != null && (source.getAttacker() instanceof PlayerEntity
                || (source.getSource() instanceof ProjectileEntity proj && proj.getOwner() instanceof PlayerEntity));
        if (!killedByPlayer) {
            return;
        }
        boolean nocheReds = NocheRedsManager.isNocheRedsActive(world);
        float dropChance = ModConfig.get().dungeonWorldRareDropChance * (nocheReds ? 1.5F : 1.0F);
        if (world.random.nextFloat() >= Math.min(0.85F, dropChance)) {
            return;
        }
        Item rareDrop = pickThematicRareDrop(world, mob.getType());
        if (rareDrop != null) {
            mob.dropStack(world, new ItemStack(rareDrop, 1));
        }
    }

    private static Item pickThematicRareDrop(ServerWorld world, EntityType<?> type) {
        for (DungeonStage stage : DungeonStage.values()) {
            if (basicMobsFor(stage).contains(type)) {
                return switch (stage) {
                    case ISLA_PENSTEIN -> world.random.nextBoolean() ? ModItem.RAW_SCARLET : ModItem.TONY_COIN;
                    case CASA_JOSE_TORRES -> world.random.nextBoolean() ? ModItem.TONY_COIN : ModItem.HEAT_DIAMOND;
                    case CASA_BLANCA -> world.random.nextBoolean() ? ModItem.CREDENCIAL_DIPLOMATICA : ModItem.EXPEDIENTE_CIFRADO_MAZI;
                    case PALACIO_NACIONAL -> world.random.nextBoolean() ? ModItem.CREDENCIAL_DIPLOMATICA : ModItem.BOTIQUIN_TACTICO;
                    case CISTERNA -> world.random.nextBoolean() ? ModItem.HEAT_DIAMOND : ModItem.BOTIQUIN_TACTICO;
                    case ANTI_LON_TERRY -> ModItem.TONY_COIN;
                };
            }
        }
        return ModItem.TONY_COIN;
    }

    /** Busca una posición oscura (como los hostiles vanilla) entre 24 y 56 bloques del jugador. */
    private static BlockPos findDarkSpawnPos(ServerWorld world, ServerPlayerEntity anchor) {
        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = world.random.nextDouble() * Math.PI * 2.0D;
            double dist = 24.0D + world.random.nextDouble() * 32.0D;
            int x = MathHelper.floor(anchor.getX() + Math.cos(angle) * dist);
            int z = MathHelper.floor(anchor.getZ() + Math.sin(angle) * dist);
            if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                continue;
            }
            int top = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
            int y;
            // La mitad de intentos en superficie, la otra mitad en cuevas cerca del jugador.
            if (world.random.nextBoolean()) {
                y = top;
            } else {
                int minY = Math.max(world.getBottomY() + 1, MathHelper.floor(anchor.getY()) - 16);
                int maxY = Math.min(top, MathHelper.floor(anchor.getY()) + 16);
                if (maxY <= minY) {
                    continue;
                }
                y = minY + world.random.nextInt(maxY - minY + 1);
            }
            BlockPos pos = findFloor(world, x, y, z);
            if (pos == null) {
                continue;
            }
            if (anchor.squaredDistanceTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D) < 24.0D * 24.0D) {
                continue;
            }
            if (!HostileEntity.isSpawnDark(world, pos, world.random)) {
                continue;
            }
            return pos;
        }
        return null;
    }

    private static BlockPos findFloor(ServerWorld world, int x, int y, int z) {
        BlockPos.Mutable m = new BlockPos.Mutable(x, y, z);
        for (int i = 0; i < 10 && m.getY() > world.getBottomY() + 1; i++) {
            BlockState below = world.getBlockState(m.down());
            if (below.isSolidBlock(world, m.down())
                    && world.getBlockState(m).getCollisionShape(world, m).isEmpty()
                    && world.getBlockState(m.up()).getCollisionShape(world, m.up()).isEmpty()
                    && world.getFluidState(m).isEmpty()) {
                return m.toImmutable();
            }
            m.move(0, -1, 0);
        }
        return null;
    }
}
