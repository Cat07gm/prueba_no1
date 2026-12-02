package pruebano1.modid.world;

import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.MapColorComponent;
import net.minecraft.component.type.MapIdComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.item.FilledMapItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.map.MapDecorationTypes;
import net.minecraft.item.map.MapState;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.structure.StructureStart;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.gen.structure.Structure;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.ModSounds;
import pruebano1.modid.entity.AmloAllyEntity;
import pruebano1.modid.entity.CharlieKirkAllyEntity;
import pruebano1.modid.entity.ChapitoEntity;
import pruebano1.modid.entity.ChurrumaisEntity;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.entity.NpcCompanionMotor;
import pruebano1.modid.entity.PibbleEntity;
import pruebano1.modid.entity.RoqueEntity;
import pruebano1.modid.entity.TonyFase3Entity;
import pruebano1.modid.entity.ValiiUwuEntity;
import pruebano1.modid.entity.WhiteHousePrisonerEntity;
import pruebano1.modid.entity.ZioxEntity;
import pruebano1.modid.network.CompanionActionPayload;
import pruebano1.modid.world.StoryProgressionState.StoryStep;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/** Gestión de estado y lógica del sistema. */
public final class StoryNpcManager {

    private static final Box WHOLE_WORLD_SEARCH = new Box(
            -30_000_000.0D, -2048.0D, -30_000_000.0D,
            30_000_000.0D, 2048.0D, 30_000_000.0D
    );

    private static final Set<Entity> LOADED_STORY_NPCS = ConcurrentHashMap.newKeySet();
    private static int tickCounter = 0;
    private static int churrumaisVillageScanCooldown = 0;
    private static final CompanionFollowTrack CHARLIE_TRACK = new CompanionFollowTrack();
    private static final CompanionFollowTrack AMLO_TRACK = new CompanionFollowTrack();

    private static final class CompanionFollowTrack {
        @Nullable
        RegistryKey<World> lastWorldKey = null;
        int lastCx = 0;
        int lastCz = 0;
        @Nullable
        UUID followedUuid = null;
        @Nullable
        ServerWorld forcedWorld = null;
        int forcedCx = 0;
        int forcedCz = 0;
        int recoveryAttempts = 0;

        void recordLoaded(PathAwareEntity entity, @Nullable UUID followedUuid) {
            this.lastWorldKey = entity.getWorld().getRegistryKey();
            this.lastCx = entity.getChunkPos().x;
            this.lastCz = entity.getChunkPos().z;
            this.followedUuid = followedUuid;
        }

        void releaseForced() {
            if (this.forcedWorld != null) {
                this.forcedWorld.setChunkForced(this.forcedCx, this.forcedCz, false);
                this.forcedWorld = null;
            }
            this.recoveryAttempts = 0;
        }

        void reset() {
            releaseForced();
            this.lastWorldKey = null;
            this.lastCx = 0;
            this.lastCz = 0;
            this.followedUuid = null;
        }
    }

    private StoryNpcManager() {
    }

    public static void clearServerCaches() {
        tickCounter = 0;
        churrumaisVillageScanCooldown = 0;
        LOADED_STORY_NPCS.clear();
        CHARLIE_TRACK.reset();
        AMLO_TRACK.reset();
        NpcCompanionMotor.clearServerCaches();
    }

    private static boolean isTrackedStoryNpc(Entity entity) {
        return entity instanceof RoqueEntity
                || entity instanceof ZioxEntity
                || entity instanceof ChurrumaisEntity
                || entity instanceof CharlieKirkAllyEntity
                || entity instanceof AmloAllyEntity
                || entity instanceof ChapitoEntity
                || (entity instanceof WhiteHousePrisonerEntity prisoner
                && prisoner.getKind() == WhiteHousePrisonerEntity.Kind.PI_DIDI);
    }

    private static boolean isTrackedStoryNpcClass(Class<?> clazz) {
        return clazz == RoqueEntity.class
                || clazz == ZioxEntity.class
                || clazz == ChurrumaisEntity.class
                || clazz == CharlieKirkAllyEntity.class
                || clazz == AmloAllyEntity.class
                || clazz == ChapitoEntity.class
                || clazz == WhiteHousePrisonerEntity.class;
    }

    public static void onEntityLoaded(Entity entity, ServerWorld world) {
        if (world == null || world.isClient() || entity == null) {
            return;
        }
        if (isTrackedStoryNpc(entity)) {
            LOADED_STORY_NPCS.add(entity);
            MinecraftServer server = world.getServer();
            if (server != null) {
                server.execute(() -> enforceUniqueFollowableOnLoad(server, entity));
            }
        }
    }

    public static void onEntityUnloaded(Entity entity) {
        if (entity != null) {
            LOADED_STORY_NPCS.remove(entity);
        }
    }

    private static <T extends Entity> void enforceUniqueEntityInstance(
            MinecraftServer server,
            T loaded,
            Class<T> clazz,
            Predicate<T> filter,
            boolean alreadySpawned,
            @Nullable UUID canonicalUuid,
            boolean pendingRespawn,
            Consumer<UUID> adoptCanonical,
            Consumer<T> markUniqueFlag
    ) {
        if (alreadySpawned && canonicalUuid != null && !pendingRespawn) {
            if (!loaded.getUuid().equals(canonicalUuid)) {
                NpcCompanionMotor.releaseTrack(loaded.getUuid());
                loaded.discard();
            } else {
                markUniqueFlag.accept(loaded);
                discardOtherLoadedOfClass(server, clazz, canonicalUuid, filter);
            }
            return;
        }
        if (pendingRespawn) {
            if (canonicalUuid == null || !loaded.getUuid().equals(canonicalUuid)) {
                NpcCompanionMotor.releaseTrack(loaded.getUuid());
                loaded.discard();
            } else {
                markUniqueFlag.accept(loaded);
            }
            return;
        }
        markUniqueFlag.accept(loaded);
        adoptCanonical.accept(loaded.getUuid());
        discardOtherLoadedOfClass(server, clazz, loaded.getUuid(), filter);
    }

    private static void enforceUniqueFollowableOnLoad(MinecraftServer server, Entity loaded) {
        if (server == null || loaded == null || !loaded.isAlive() || loaded.isRemoved()) {
            return;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null) {
            return;
        }

        if (loaded instanceof RoqueEntity roque) {
            enforceUniqueEntityInstance(
                    server, roque, RoqueEntity.class, e -> true,
                    story.isRoqueSpawned(), story.getRoqueUuid(), story.isRoquePendingRespawn(),
                    story::setRoqueLocation, e -> e.setUniqueLobbyNpc(true)
            );
        } else if (loaded instanceof ZioxEntity ziox) {
            if (story.isZioxDead()) {
                NpcCompanionMotor.releaseTrack(ziox.getUuid());
                ziox.discard();
                return;
            }
            enforceUniqueEntityInstance(
                    server, ziox, ZioxEntity.class, e -> true,
                    story.isZioxSpawned(), story.getZioxUuid(), story.isZioxPendingRespawn(),
                    story::setZioxUuid, e -> e.setUniqueStoryNpc(true)
            );
        } else if (loaded instanceof ChurrumaisEntity dog) {
            enforceUniqueEntityInstance(
                    server, dog, ChurrumaisEntity.class, e -> true,
                    story.isChurrumaisSpawned(), story.getChurrumaisUuid(), story.isChurrumaisPendingRespawn(),
                    story::setChurrumaisUuid, e -> e.setUniqueWorldDog(true)
            );
        } else if (loaded instanceof CharlieKirkAllyEntity charlie) {
            enforceUniqueEntityInstance(
                    server, charlie, CharlieKirkAllyEntity.class, e -> true,
                    story.isCharlieUnlocked(), story.getCharlieUuid(), story.isCharliePendingRespawn(),
                    story::unlockCharlie, e -> e.setUniqueWorldCompanion(true)
            );
        } else if (loaded instanceof AmloAllyEntity amlo) {
            enforceUniqueEntityInstance(
                    server, amlo, AmloAllyEntity.class, e -> true,
                    story.isAmloUnlocked(), story.getAmloUuid(), story.isAmloPendingRespawn(),
                    story::unlockAmlo, e -> e.setUniqueWorldCompanion(true)
            );
        } else if (loaded instanceof ChapitoEntity chapito) {
            enforceUniqueEntityInstance(
                    server, chapito, ChapitoEntity.class, e -> true,
                    story.isChapitoSpawned(), story.getChapitoUuid(), story.isChapitoPendingRespawn(),
                    story::setChapitoUuid, e -> {}
            );
        } else if (loaded instanceof WhiteHousePrisonerEntity piDidi
                && piDidi.getKind() == WhiteHousePrisonerEntity.Kind.PI_DIDI) {
            enforceUniqueEntityInstance(
                    server, piDidi, WhiteHousePrisonerEntity.class,
                    e -> e.getKind() == WhiteHousePrisonerEntity.Kind.PI_DIDI,
                    story.isPiDidiSpawned(), story.getPiDidiUuid(), story.isPiDidiPendingRespawn(),
                    story::setPiDidiUuid, e -> {}
            );
        }
    }

    private static <T extends Entity> void discardOtherLoadedOfClass(
            MinecraftServer server,
            Class<T> clazz,
            @Nullable UUID keepUuid
    ) {
        discardOtherLoadedOfClass(server, clazz, keepUuid, e -> true);
    }

    private static <T extends Entity> void discardOtherLoadedOfClass(
            MinecraftServer server,
            Class<T> clazz,
            @Nullable UUID keepUuid,
            Predicate<T> filter
    ) {
        if (server == null) {
            return;
        }
        Iterator<Entity> it = LOADED_STORY_NPCS.iterator();
        while (it.hasNext()) {
            Entity raw = it.next();
            if (raw.isRemoved()) {
                it.remove();
                continue;
            }
            if (!(raw.getWorld() instanceof ServerWorld sw) || sw.getServer() != server) {
                continue;
            }
            if (!clazz.isInstance(raw)) {
                continue;
            }
            T typed = clazz.cast(raw);
            if (!filter.test(typed)) {
                continue;
            }
            if (keepUuid == null || !typed.getUuid().equals(keepUuid)) {
                NpcCompanionMotor.releaseTrack(typed.getUuid());
                typed.discard();
                it.remove();
            }
        }
    }

    private static <T extends Entity> void deduplicateLoadedClass(
            MinecraftServer server,
            Class<T> clazz,
            Predicate<T> filter,
            Predicate<T> preferUnique,
            @Nullable UUID canonicalUuid,
            boolean pendingRespawn,
            Consumer<UUID> adoptCanonical,
            Consumer<T> markUniqueFlag
    ) {
        if (canonicalUuid != null && !pendingRespawn) {
            T canonicalLoaded = findLoaded(server, canonicalUuid, clazz);
            if (canonicalLoaded != null) {
                markUniqueFlag.accept(canonicalLoaded);
            }
            discardOtherLoadedOfClass(server, clazz, canonicalUuid, filter);
            return;
        }
        if (pendingRespawn) {
            return;
        }
        T preferred = findUniqueInLoadedWorlds(server, clazz, e -> filter.test(e) && preferUnique.test(e));
        if (preferred == null) {
            preferred = findUniqueInLoadedWorlds(server, clazz, filter);
        }
        if (preferred != null) {
            markUniqueFlag.accept(preferred);
            adoptCanonical.accept(preferred.getUuid());
            discardOtherLoadedOfClass(server, clazz, preferred.getUuid(), filter);
        }
    }

    private static void deduplicateLoadedFollowableNpcs(MinecraftServer server, StoryProgressionState story) {
        deduplicateLoadedClass(
                server, RoqueEntity.class, e -> true, RoqueEntity::isUniqueLobbyNpc,
                story.getRoqueUuid(), story.isRoquePendingRespawn(),
                story::setRoqueLocation, e -> e.setUniqueLobbyNpc(true)
        );
        if (story.isZioxDead()) {
            discardOtherLoadedOfClass(server, ZioxEntity.class, null);
        } else {
            deduplicateLoadedClass(
                    server, ZioxEntity.class, e -> true, ZioxEntity::isUniqueStoryNpc,
                    story.getZioxUuid(), story.isZioxPendingRespawn(),
                    story::setZioxUuid, e -> e.setUniqueStoryNpc(true)
            );
        }
        deduplicateLoadedClass(
                server, ChurrumaisEntity.class, e -> true, ChurrumaisEntity::isUniqueWorldDog,
                story.getChurrumaisUuid(), story.isChurrumaisPendingRespawn(),
                story::setChurrumaisUuid, e -> e.setUniqueWorldDog(true)
        );
        deduplicateLoadedClass(
                server, CharlieKirkAllyEntity.class, e -> true, CharlieKirkAllyEntity::isUniqueWorldCompanion,
                story.getCharlieUuid(), story.isCharliePendingRespawn(),
                story::unlockCharlie, e -> e.setUniqueWorldCompanion(true)
        );
        deduplicateLoadedClass(
                server, AmloAllyEntity.class, e -> true, AmloAllyEntity::isUniqueWorldCompanion,
                story.getAmloUuid(), story.isAmloPendingRespawn(),
                story::unlockAmlo, e -> e.setUniqueWorldCompanion(true)
        );
        deduplicateLoadedClass(
                server, ChapitoEntity.class, e -> true, e -> true,
                story.getChapitoUuid(), story.isChapitoPendingRespawn(),
                story::setChapitoUuid, e -> {}
        );
        deduplicateLoadedClass(
                server, WhiteHousePrisonerEntity.class,
                e -> e.getKind() == WhiteHousePrisonerEntity.Kind.PI_DIDI, e -> true,
                story.getPiDidiUuid(), story.isPiDidiPendingRespawn(),
                story::setPiDidiUuid, e -> {}
        );
    }

    public static void tick(MinecraftServer server) {
        if (server == null || server.getOverworld() == null) {
            return;
        }
        tickCounter++;
        if (tickCounter < 20) {
            return;
        }
        tickCounter = 0;

        ServerWorld overworld = server.getOverworld();
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null) {
            return;
        }

        deduplicateLoadedFollowableNpcs(server, story);
        ensureLobbyNpcsOnPlace(overworld);

        if (story.isChurrumaisPendingRespawn()) {
            if (story.isChurrumaisReturned()) {
                prepareChurrumaisAtDrafteaForAdmin(overworld, story);
            } else if (story.hasChurrumaisVillageTarget()) {
                trySpawnChurrumaisAtLockedVillage(overworld, story);
            }
        } else if (!story.isChurrumaisSpawned() && !story.isChurrumaisReturned()) {
            if (story.hasChurrumaisVillageTarget()) {
                trySpawnChurrumaisAtLockedVillage(overworld, story);
            } else {
                churrumaisVillageScanCooldown++;
                if (churrumaisVillageScanCooldown >= 5) {
                    churrumaisVillageScanCooldown = 0;
                    trySpawnUniqueChurrumaisNearPlayers(overworld, story);
                }
            }
        } else if (!story.isChurrumaisReturned() && story.getCurrentStep() == StoryStep.RETURN_CHURRUMAIS_TONY) {
            ensureChurrumaisLoadedNearLeader(server, story);
        }

        if (story.isChapitoPendingRespawn() || story.isPiDidiPendingRespawn()) {
            CasaBlancaWorldState cbState = CasaBlancaWorldState.get(overworld);
            if (cbState.arePrisonsSpawned()) {
                WhiteHousePrisonManager.ensurePrisonsSpawned(overworld);
            }
        }

        if (story.isZioxPendingRespawn()
                && story.isZioxRescued()
                && !story.isZioxDead()
                && !StoryDialogueManager.isZioxRescueTeleportPending()) {
            respawnZioxInLobby(overworld, story);
        }
        if (story.isCharliePendingRespawn() && story.isCharlieUnlocked()) {
            respawnCharlieInLobby(overworld, story);
        }
        if (story.isAmloPendingRespawn() && story.isAmloUnlocked()) {
            respawnAmloInLobby(overworld, story);
        }

        tickCompanionFollowRecovery(
                server,
                story.getCharlieUuid(),
                story.isCharlieUnlocked(),
                story.isCharliePendingRespawn(),
                CharlieKirkAllyEntity.class,
                CHARLIE_TRACK,
                CharlieKirkAllyEntity::getMode,
                CharlieKirkAllyEntity::getFollowedUuid
        );
        tickCompanionFollowRecovery(
                server,
                story.getAmloUuid(),
                story.isAmloUnlocked(),
                story.isAmloPendingRespawn(),
                AmloAllyEntity.class,
                AMLO_TRACK,
                AmloAllyEntity::getMode,
                AmloAllyEntity::getFollowedUuid
        );
        NpcCompanionMotor.tickServerFollowRecovery(server);
    }

    private static <T extends PathAwareEntity> void tickCompanionFollowRecovery(
            MinecraftServer server,
            @Nullable UUID companionUuid,
            boolean unlocked,
            boolean pendingRespawn,
            Class<T> clazz,
            CompanionFollowTrack track,
            Function<T, Integer> modeGetter,
            Function<T, @Nullable UUID> followGetter
    ) {
        if (!unlocked || pendingRespawn || companionUuid == null) {
            track.releaseForced();
            track.followedUuid = null;
            return;
        }

        T loaded = findLoaded(server, companionUuid, clazz);
        if (loaded != null) {
            track.releaseForced();
            UUID followId = modeGetter.apply(loaded) == ValiiUwuEntity.MODE_FOLLOW
                    ? followGetter.apply(loaded)
                    : null;
            if (followId != null) {
                track.recordLoaded(loaded, followId);
                ServerPlayerEntity target = server.getPlayerManager().getPlayer(followId);
                if (target != null && target.isAlive() && !target.isSpectator()) {
                    ServerWorld targetWorld = target.getServerWorld();
                    if (targetWorld != loaded.getWorld() || loaded.squaredDistanceTo(target) > 36.0D * 36.0D) {
                        BlockPos safe = CharlieKirkAllyEntity.findSafeSpotNear(targetWorld, target.getBlockPos());
                        Vec3d dest = safe != null
                                ? new Vec3d(safe.getX() + 0.5D, safe.getY(), safe.getZ() + 0.5D)
                                : target.getPos();
                        loaded.getNavigation().stop();
                        loaded.teleport(targetWorld, dest.x, dest.y, dest.z, Set.of(), target.getYaw(), 0.0F, false);
                        loaded.setVelocity(Vec3d.ZERO);
                        track.recordLoaded(loaded, followId);
                    }
                }
            } else {
                track.followedUuid = null;
            }
            return;
        }

        if (track.followedUuid != null && track.lastWorldKey != null) {
            ServerPlayerEntity target = server.getPlayerManager().getPlayer(track.followedUuid);
            if (target == null || !target.isAlive() || target.isSpectator()) {
                track.releaseForced();
                return;
            }
            if (track.forcedWorld == null) {
                ServerWorld oldWorld = server.getWorld(track.lastWorldKey);
                if (oldWorld != null) {
                    oldWorld.setChunkForced(track.lastCx, track.lastCz, true);
                    oldWorld.getChunk(track.lastCx, track.lastCz);
                    track.forcedWorld = oldWorld;
                    track.forcedCx = track.lastCx;
                    track.forcedCz = track.lastCz;
                    track.recoveryAttempts = 0;
                }
            } else {
                track.recoveryAttempts++;
                if (track.recoveryAttempts >= 5) {
                    track.releaseForced();
                    track.followedUuid = null;
                }
            }
        }
    }

    public static void ensureLobbyNpcsOnPlace(ServerWorld overworld) {
        MinecraftServer server = overworld.getServer();
        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(server);
        if (anchor == null || LobbyTowerManager.isDisabled(server)) {
            return;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null) {
            return;
        }

        RoqueEntity existingRoque = story.getRoqueUuid() != null ? findLoaded(server, story.getRoqueUuid(), RoqueEntity.class) : null;
        if (existingRoque == null && (!story.isRoqueSpawned() || story.getRoqueUuid() == null || story.isRoquePendingRespawn())) {
            existingRoque = findUniqueInLoadedWorlds(server, RoqueEntity.class, RoqueEntity::isUniqueLobbyNpc);
            if (existingRoque == null) {
                existingRoque = findUniqueInLoadedWorlds(server, RoqueEntity.class, e -> true);
            }
        }
        if (existingRoque == null) {
            if (!story.isRoqueSpawned() || story.getRoqueUuid() == null || story.isRoquePendingRespawn()) {
                Vec3d safeRoquePos = anchor.resolveSafeRoofPos(overworld, anchor.roqueHomePos());
                BlockPos bpos = BlockPos.ofFloored(safeRoquePos);
                overworld.getChunk(bpos.getX() >> 4, bpos.getZ() >> 4);
                discardOtherLoadedOfClass(server, RoqueEntity.class, null);
                RoqueEntity roque = ModEntities.ROQUE.create(overworld, SpawnReason.STRUCTURE);
                if (roque != null) {
                    roque.anchorAt(safeRoquePos, yawTowardSpawn(safeRoquePos, anchor), true);
                    if (overworld.spawnEntity(roque)) {
                        story.setRoqueLocation(roque.getUuid());
                    }
                }
            }
        } else {
            if (!existingRoque.getUuid().equals(story.getRoqueUuid()) || !story.isRoqueSpawned() || story.isRoquePendingRespawn()) {
                story.setRoqueLocation(existingRoque.getUuid());
            }
            existingRoque.setUniqueLobbyNpc(true);
            discardOtherLoadedOfClass(server, RoqueEntity.class, existingRoque.getUuid());
            Vec3d roqueHomeAnchor = anchor.roqueHomePos();
            if (existingRoque.getWorld() == overworld
                    && !existingRoque.getMotor().isActiveOverride()
                    && overworld.isChunkLoaded(MathHelper.floor(roqueHomeAnchor.x) >> 4, MathHelper.floor(roqueHomeAnchor.z) >> 4)) {
                Vec3d safeRoquePos = anchor.resolveSafeRoofPos(overworld, roqueHomeAnchor);
                Vec3d curHome = existingRoque.getHomePos();
                boolean unsafeHome = curHome == null
                        || curHome.squaredDistanceTo(safeRoquePos) > 1.0D
                        || !anchor.isSafeRoofStandingSpot(overworld, BlockPos.ofFloored(curHome), true);
                if (unsafeHome) {
                    existingRoque.anchorAt(safeRoquePos, yawTowardSpawn(safeRoquePos, anchor), true);
                }
            }
        }

        if (story.isZioxRescued()
                && !story.isZioxDead()
                && !StoryDialogueManager.isZioxRescueTeleportPending()
                && story.getCurrentStep().ordinal() < StoryStep.ZONA_ANTI_FINALE.ordinal()) {
            ZioxEntity ziox = story.getZioxUuid() != null ? findLoaded(server, story.getZioxUuid(), ZioxEntity.class) : null;
            if (ziox == null && story.isZioxPendingRespawn()) {
                respawnZioxInLobby(overworld, story);
            } else if (ziox != null && ziox.getWorld() == overworld
                    && ziox.getMode() == ZioxEntity.MODE_LOBBY_HOME
                    && !ziox.getMotor().isActiveOverride()) {
                Vec3d zioxHomeAnchor = anchor.zioxHomePos();
                if (overworld.isChunkLoaded(MathHelper.floor(zioxHomeAnchor.x) >> 4, MathHelper.floor(zioxHomeAnchor.z) >> 4)) {
                    Vec3d curZioxHome = ziox.getHomePos();
                    Vec3d safeZioxPos = anchor.resolveSafeRoofPos(overworld, zioxHomeAnchor);
                    boolean unsafeZiox = curZioxHome == null
                            || curZioxHome.squaredDistanceTo(safeZioxPos) > 1.0D
                            || !anchor.isSafeRoofStandingSpot(overworld, BlockPos.ofFloored(curZioxHome), true);
                    if (unsafeZiox) {
                        ziox.anchorAt(safeZioxPos, yawTowardSpawn(safeZioxPos, anchor), ZioxEntity.MODE_LOBBY_HOME, true);
                    }
                }
            }
        }

        if (story.isCharlieUnlocked() && story.isCharliePendingRespawn()) {
            respawnCharlieInLobby(overworld, story);
        }
        if (story.isAmloUnlocked() && story.isAmloPendingRespawn()) {
            respawnAmloInLobby(overworld, story);
        }
        if ((story.isCharlieUnlocked()
                && story.getCurrentStep() != StoryStep.RECRUIT_CHARLIE_KIRK
                && "charlie_kirk_ally".equals(story.getCurrentStep().getExpectedNpcKey()))
                || (story.isAmloUnlocked()
                && story.getCurrentStep() != StoryStep.RECRUIT_AMLO_POST_CLAUDIA
                && "amlo_ally".equals(story.getCurrentStep().getExpectedNpcKey()))) {
            bringIdleRecruitedAlliesToLobby(overworld.getServer());
        }
    }

    public static void ensureLobbyAndUnlockedAlliesForAdmin(ServerWorld overworld, StoryProgressionState story) {
        MinecraftServer server = overworld.getServer();
        ensureLobbyNpcsOnPlace(overworld);
        if (server == null || story == null) {
            return;
        }

        boolean shouldHaveZioxInLobby = story.isZioxRescued()
                && !story.isZioxDead()
                && story.getCurrentStep().ordinal() < StoryStep.ZONA_ANTI_FINALE.ordinal();
        LivingEntity loadedZiox = findNpcByKey(server, "ziox");
        if (shouldHaveZioxInLobby) {
            if (loadedZiox == null) {
                respawnZioxInLobby(overworld, story);
            }
        } else if (loadedZiox != null && story.getCurrentStep().ordinal() <= StoryStep.DEFEAT_JEFRI_PENSTEIN.ordinal()) {
            loadedZiox.discard();
        }

        LivingEntity loadedCharlie = findNpcByKey(server, "charlie_kirk_ally");
        if (story.isCharlieUnlocked()) {
            if (loadedCharlie == null) {
                respawnCharlieInLobby(overworld, story);
            }
        } else if (loadedCharlie != null) {
            loadedCharlie.discard();
        }

        LivingEntity loadedAmlo = findNpcByKey(server, "amlo_ally");
        if (story.isAmloUnlocked()) {
            if (loadedAmlo == null) {
                respawnAmloInLobby(overworld, story);
            }
        } else if (loadedAmlo != null) {
            loadedAmlo.discard();
        }

        if (story.getCurrentStep().ordinal() <= StoryStep.TALK_GUARDIA_TONY_QUEST.ordinal()) {
            LivingEntity dog = findNpcByKey(server, "churrumais");
            if (dog != null) {
                dog.discard();
            }
        }
    }

    @Nullable
    public static BlockPos prepareChurrumaisVillageForAdmin(
            ServerWorld overworld,
            BlockPos origin,
            StoryProgressionState story
    ) {
        MinecraftServer server = overworld.getServer();
        BlockPos target = ensureChurrumaisVillageTarget(overworld, origin, story);
        if (target == null) {
            return null;
        }
        BlockPos spawnPos = findOpenVillagePlazaSpot(overworld, target);
        ChurrumaisEntity dog = (ChurrumaisEntity) findNpcByKey(server, "churrumais");
        if (dog == null || !dog.isAlive()) {
            discardOtherLoadedOfClass(server, ChurrumaisEntity.class, null);
            dog = ModEntities.CHURRUMAIS.create(overworld, SpawnReason.STRUCTURE);
            if (dog != null) {
                dog.anchorAt(
                        new Vec3d(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D),
                        0.0F,
                        ChurrumaisEntity.MODE_VILLAGE_WAIT,
                        true
                );
                dog.setCustomName(Text.literal("Churrumais").formatted(Formatting.GOLD));
                dog.setCustomNameVisible(true);
                if (overworld.spawnEntity(dog)) {
                    story.setChurrumaisSpawned(dog.getUuid(), spawnPos.getX(), spawnPos.getY(), spawnPos.getZ());
                }
            }
        } else {
            if (dog.getWorld() != overworld || dog.squaredDistanceTo(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D) > 25.0D) {
                dog.teleport(overworld, spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D, Set.of(), 0.0F, 0.0F, false);
            }
            dog.anchorAt(
                    new Vec3d(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D),
                    0.0F,
                    ChurrumaisEntity.MODE_VILLAGE_WAIT,
                    true
            );
            story.setChurrumaisSpawned(dog.getUuid(), spawnPos.getX(), spawnPos.getY(), spawnPos.getZ());
        }
        return spawnPos;
    }

    public static BlockPos prepareChurrumaisAtDrafteaForAdmin(
            ServerWorld overworld,
            StoryProgressionState story
    ) {
        MinecraftServer server = overworld.getServer();
        LivingEntity tony = findNpcByKey(server, "guardia_tony");
        BlockPos destPos;
        if (tony != null && tony.isAlive() && tony.getWorld() == overworld) {
            destPos = tony.getBlockPos();
        } else {
            DrafteaCasinoManager.CasinoAnchor casino = DrafteaCasinoManager.getAnchor(server);
            destPos = casino != null ? casino.entranceTpPos() : overworld.getSpawnPos();
        }
        overworld.getChunk(destPos.getX() >> 4, destPos.getZ() >> 4);
        BlockPos dogSpot = findSafeSurfacePos(overworld, destPos.getX() + 2, destPos.getZ() + 1);
        ChurrumaisEntity dog = (ChurrumaisEntity) findNpcByKey(server, "churrumais");
        if (dog == null || !dog.isAlive()) {
            discardOtherLoadedOfClass(server, ChurrumaisEntity.class, null);
            dog = ModEntities.CHURRUMAIS.create(overworld, SpawnReason.STRUCTURE);
            if (dog != null) {
                dog.anchorAt(
                        new Vec3d(dogSpot.getX() + 0.5D, dogSpot.getY(), dogSpot.getZ() + 0.5D),
                        0.0F,
                        ChurrumaisEntity.MODE_VILLAGE_WAIT,
                        true
                );
                dog.setCustomName(Text.literal("Churrumais").formatted(Formatting.GOLD));
                dog.setCustomNameVisible(true);
                if (overworld.spawnEntity(dog)) {
                    story.setChurrumaisSpawned(dog.getUuid(), dogSpot.getX(), dogSpot.getY(), dogSpot.getZ());
                }
            }
        } else {
            dog.teleport(overworld, dogSpot.getX() + 0.5D, dogSpot.getY(), dogSpot.getZ() + 0.5D, Set.of(), 0.0F, 0.0F, false);
            dog.anchorAt(
                    new Vec3d(dogSpot.getX() + 0.5D, dogSpot.getY(), dogSpot.getZ() + 0.5D),
                    0.0F,
                    ChurrumaisEntity.MODE_VILLAGE_WAIT,
                    true
            );
        }
        return destPos;
    }

    public static void discardAllSpawnedStoryCompanions(@Nullable MinecraftServer server) {
        if (server == null) {
            return;
        }
        CHARLIE_TRACK.reset();
        AMLO_TRACK.reset();
        Iterator<Entity> it = LOADED_STORY_NPCS.iterator();
        while (it.hasNext()) {
            Entity e = it.next();
            if (e.isRemoved()) {
                it.remove();
                continue;
            }
            if (!(e.getWorld() instanceof ServerWorld sw) || sw.getServer() != server) {
                continue;
            }
            if (e instanceof ChurrumaisEntity
                    || e instanceof ZioxEntity
                    || e instanceof CharlieKirkAllyEntity
                    || e instanceof AmloAllyEntity) {
                NpcCompanionMotor.releaseTrack(e.getUuid());
                e.discard();
                it.remove();
            }
        }
    }

    public static void onGuardiaTonyAssignChurrumaisQuest(MinecraftServer server, Entity tonyNpc) {
        if (server == null || server.getOverworld() == null) {
            return;
        }
        ServerWorld overworld = server.getOverworld();
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null) {
            return;
        }
        BlockPos origin = (tonyNpc != null && tonyNpc.getWorld() == overworld)
                ? tonyNpc.getBlockPos()
                : overworld.getSpawnPos();
        BlockPos targetPos = ensureChurrumaisVillageTarget(overworld, origin, story);
        if (targetPos == null) {
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                if (!p.isSpectator()) {
                    p.sendMessage(
                            Text.literal("No se pudo localizar ninguna aldea cercana todavía; explora un poco y vuelve a hablar con Guardia Tony.")
                                    .formatted(Formatting.YELLOW),
                            false
                    );
                }
            }
            return;
        }

        ItemStack mapTemplate = createOrGetChurrumaisVillageMap(overworld, targetPos, story);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (p.isSpectator()) {
                continue;
            }
            if (!hasChurrumaisMapInInventory(p)) {
                giveOrDrop(p, mapTemplate.copy());
            }
            p.sendMessage(
                    Text.literal("Guardia Tony les dio a cada uno el mapa exacto de la aldea de Churrumais (X "
                                    + targetPos.getX() + ", Z " + targetPos.getZ() + ").")
                            .formatted(Formatting.GOLD),
                    false
            );
        }

        if (!story.isChurrumaisSpawned() && !story.isChurrumaisReturned()) {
            trySpawnChurrumaisAtLockedVillage(overworld, story);
        }
    }

    public static void ensurePlayerHasChurrumaisMap(MinecraftServer server, ServerPlayerEntity player, BlockPos fallbackOrigin) {
        if (server == null || server.getOverworld() == null || player == null || hasChurrumaisMapInInventory(player)) {
            return;
        }
        ServerWorld overworld = server.getOverworld();
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null) {
            return;
        }
        BlockPos origin = player.getServerWorld() == overworld ? player.getBlockPos() : fallbackOrigin;
        BlockPos targetPos = ensureChurrumaisVillageTarget(overworld, origin, story);
        if (targetPos == null) {
            return;
        }
        ItemStack mapStack = createOrGetChurrumaisVillageMap(overworld, targetPos, story);
        giveOrDrop(player, mapStack.copy());
        player.sendMessage(
                Text.literal("Guardia Tony te volvió a dar el mapa exacto de la aldea de Churrumais (X "
                                + targetPos.getX() + ", Z " + targetPos.getZ() + ").")
                        .formatted(Formatting.GOLD),
                false
        );
    }

    private static boolean hasChurrumaisMapInInventory(ServerPlayerEntity player) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack st = player.getInventory().getStack(i);
            if ((st.isOf(Items.FILLED_MAP) || st.isOf(Items.MAP)) && st.contains(DataComponentTypes.CUSTOM_DATA)) {
                NbtComponent custom = st.get(DataComponentTypes.CUSTOM_DATA);
                if (custom != null && custom.copyNbt().getBoolean("ChurrumaisVillageMap")) {
                    return true;
                }
            }
        }
        return false;
    }

    @Nullable
    private static BlockPos ensureChurrumaisVillageTarget(ServerWorld overworld, BlockPos originPos, StoryProgressionState story) {
        if (story.hasChurrumaisVillageTarget()) {
            return story.getChurrumaisVillagePos();
        }
        BlockPos located = overworld.locateStructure(StructureTags.VILLAGE, originPos, 100, false);
        if (located == null) {
            located = overworld.locateStructure(StructureTags.VILLAGE, overworld.getSpawnPos(), 200, false);
        }
        if (located == null) {
            return null;
        }
        story.setChurrumaisVillageTarget(located.getX(), 64, located.getZ());
        return story.getChurrumaisVillagePos();
    }

    private static ItemStack createOrGetChurrumaisVillageMap(ServerWorld overworld, BlockPos targetPos, StoryProgressionState story) {
        ItemStack mapStack;
        int cachedId = story.getChurrumaisMapId();
        if (cachedId >= 0 && overworld.getMapState(new MapIdComponent(cachedId)) != null) {
            mapStack = new ItemStack(Items.FILLED_MAP);
            mapStack.set(DataComponentTypes.MAP_ID, new MapIdComponent(cachedId));
        } else {
            mapStack = FilledMapItem.createMap(overworld, targetPos.getX(), targetPos.getZ(), (byte) 2, true, true);
            FilledMapItem.fillExplorationMap(overworld, mapStack);
            MapIdComponent created = mapStack.get(DataComponentTypes.MAP_ID);
            if (created != null) {
                story.setChurrumaisMapId(created.id());
            }
        }
        MapState.addDecorationsNbt(mapStack, targetPos, "+", MapDecorationTypes.RED_X);
        mapStack.set(DataComponentTypes.MAP_COLOR, new MapColorComponent(0xC87D28));
        mapStack.set(DataComponentTypes.ITEM_NAME, Text.literal("Mapa: Aldea de Churrumais").formatted(Formatting.GOLD));
        mapStack.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                Text.literal("Ubicación exacta de la aldea donde anda Churrumais").formatted(Formatting.YELLOW),
                Text.literal("Coordenadas: X " + targetPos.getX() + ", Z " + targetPos.getZ()).formatted(Formatting.AQUA)
        )));
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, mapStack, nbt -> nbt.putBoolean("ChurrumaisVillageMap", true));
        return mapStack;
    }

    private static void trySpawnChurrumaisAtLockedVillage(ServerWorld overworld, StoryProgressionState story) {
        MinecraftServer server = overworld.getServer();
        ChurrumaisEntity alreadyLoaded = story.getChurrumaisUuid() != null
                ? findLoaded(server, story.getChurrumaisUuid(), ChurrumaisEntity.class)
                : findUniqueInLoadedWorlds(server, ChurrumaisEntity.class, Entity::isAlive);
        if (alreadyLoaded != null) {
            alreadyLoaded.setUniqueWorldDog(true);
            alreadyLoaded.setCustomName(Text.literal("Churrumais").formatted(Formatting.GOLD));
            alreadyLoaded.setCustomNameVisible(true);
            story.setChurrumaisSpawned(alreadyLoaded.getUuid(), alreadyLoaded.getBlockX(), alreadyLoaded.getBlockY(), alreadyLoaded.getBlockZ());
            discardOtherLoadedOfClass(server, ChurrumaisEntity.class, alreadyLoaded.getUuid());
            return;
        }
        if (story.isChurrumaisSpawned() && story.getChurrumaisUuid() != null && !story.isChurrumaisPendingRespawn()) {
            return;
        }

        BlockPos target = story.getChurrumaisVillagePos();
        boolean playerNearby = false;
        for (ServerPlayerEntity p : overworld.getPlayers()) {
            if (p.isSpectator()) {
                continue;
            }
            double dx = p.getX() - (target.getX() + 0.5D);
            double dz = p.getZ() - (target.getZ() + 0.5D);
            if (dx * dx + dz * dz <= 112.0D * 112.0D) {
                playerNearby = true;
                break;
            }
        }
        if (!playerNearby) {
            return;
        }

        BlockPos spawnPos = findOpenVillagePlazaSpot(overworld, target);
        discardOtherLoadedOfClass(server, ChurrumaisEntity.class, null);
        ChurrumaisEntity dog = ModEntities.CHURRUMAIS.create(overworld, SpawnReason.STRUCTURE);
        if (dog != null) {
            dog.anchorAt(
                    new Vec3d(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D),
                    overworld.random.nextFloat() * 360.0F,
                    ChurrumaisEntity.MODE_VILLAGE_WAIT,
                    true
            );
            dog.setCustomName(Text.literal("Churrumais").formatted(Formatting.GOLD));
            dog.setCustomNameVisible(true);
            if (overworld.spawnEntity(dog)) {
                story.setChurrumaisSpawned(dog.getUuid(), spawnPos.getX(), spawnPos.getY(), spawnPos.getZ());
            }
        }
    }

    private static void trySpawnUniqueChurrumaisNearPlayers(ServerWorld overworld, StoryProgressionState story) {
        MinecraftServer server = overworld.getServer();
        ChurrumaisEntity alreadyLoaded = story.getChurrumaisUuid() != null
                ? findLoaded(server, story.getChurrumaisUuid(), ChurrumaisEntity.class)
                : findUniqueInLoadedWorlds(server, ChurrumaisEntity.class, Entity::isAlive);
        if (alreadyLoaded != null) {
            alreadyLoaded.setUniqueWorldDog(true);
            alreadyLoaded.setCustomName(Text.literal("Churrumais").formatted(Formatting.GOLD));
            alreadyLoaded.setCustomNameVisible(true);
            story.setChurrumaisSpawned(alreadyLoaded.getUuid(), alreadyLoaded.getBlockX(), alreadyLoaded.getBlockY(), alreadyLoaded.getBlockZ());
            discardOtherLoadedOfClass(server, ChurrumaisEntity.class, alreadyLoaded.getUuid());
            return;
        }
        if (story.isChurrumaisSpawned() && story.getChurrumaisUuid() != null && !story.isChurrumaisPendingRespawn()) {
            return;
        }

        Registry<Structure> structureRegistry = overworld.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE);
        for (ServerPlayerEntity player : overworld.getPlayers()) {
            if (player.isSpectator()) {
                continue;
            }
            ChunkPos playerCp = player.getChunkPos();
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    int cx = playerCp.x + dx;
                    int cz = playerCp.z + dz;
                    if (overworld.getChunkManager().getWorldChunk(cx, cz) == null) {
                        continue;
                    }
                    Chunk chunk = overworld.getChunk(cx, cz);
                    Map<Structure, LongSet> refs = chunk.getStructureReferences();
                    if (refs == null || refs.isEmpty()) {
                        continue;
                    }
                    for (Map.Entry<Structure, LongSet> entry : refs.entrySet()) {
                        RegistryEntry<Structure> regEntry = structureRegistry.getEntry(entry.getKey());
                        if (!regEntry.isIn(StructureTags.VILLAGE)) {
                            continue;
                        }
                        LongSet starts = entry.getValue();
                        if (starts == null || starts.isEmpty()) {
                            continue;
                        }
                        LongIterator it = starts.iterator();
                        while (it.hasNext()) {
                            long packedStart = it.nextLong();
                            ChunkPos scp = new ChunkPos(packedStart);
                            Chunk startChunk = overworld.getChunk(scp.x, scp.z, ChunkStatus.STRUCTURE_STARTS, false);
                            if (startChunk == null) {
                                continue;
                            }
                            StructureStart start = startChunk.getStructureStart(entry.getKey());
                            if (start == null || !start.hasChildren()) {
                                continue;
                            }
                            BlockBox bb = start.getBoundingBox();
                            BlockPos center = bb.getCenter();
                            double distX = player.getX() - (center.getX() + 0.5D);
                            double distZ = player.getZ() - (center.getZ() + 0.5D);
                            if (distX * distX + distZ * distZ > 112.0D * 112.0D) {
                                continue;
                            }
                            BlockPos spawnPos = findOpenVillagePlazaSpot(overworld, center);
                            discardOtherLoadedOfClass(server, ChurrumaisEntity.class, null);
                            ChurrumaisEntity dog = ModEntities.CHURRUMAIS.create(overworld, SpawnReason.STRUCTURE);
                            if (dog != null) {
                                dog.anchorAt(
                                        new Vec3d(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D),
                                        overworld.random.nextFloat() * 360.0F,
                                        ChurrumaisEntity.MODE_VILLAGE_WAIT,
                                        true
                                );
                                dog.setCustomName(Text.literal("Churrumais").formatted(Formatting.GOLD));
                                dog.setCustomNameVisible(true);
                                if (overworld.spawnEntity(dog)) {
                                    story.setChurrumaisSpawned(dog.getUuid(), spawnPos.getX(), spawnPos.getY(), spawnPos.getZ());
                                    return;
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static BlockPos findOpenVillagePlazaSpot(ServerWorld world, BlockPos villageCenter) {
        int baseCx = villageCenter.getX() >> 4;
        int baseCz = villageCenter.getZ() >> 4;
        for (int cx = baseCx - 1; cx <= baseCx + 1; cx++) {
            for (int cz = baseCz - 1; cz <= baseCz + 1; cz++) {
                world.getChunk(cx, cz);
            }
        }

        BlockPos bestLandmark = null;
        int bestPriority = 0;
        double bestDistSq = Double.MAX_VALUE;
        for (int ox = -28; ox <= 28; ox++) {
            for (int oz = -28; oz <= 28; oz++) {
                int wx = villageCenter.getX() + ox;
                int wz = villageCenter.getZ() + oz;
                int topY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, wx, wz);
                for (int y = topY - 6; y <= topY + 6; y++) {
                    BlockPos p = new BlockPos(wx, y, wz);
                    BlockState st = world.getBlockState(p);
                    int prio = 0;
                    if (st.isOf(ModBlocks.PRIME_MINISTER_CARTOGRAPHY_TABLE)) {
                        prio = 3;
                    } else if (st.isOf(Blocks.BELL)) {
                        prio = 2;
                    } else {
                        Identifier blockId = Registries.BLOCK.getId(st.getBlock());
                        if (blockId != null && blockId.getPath().contains("waystone")) {
                            prio = 2;
                        }
                    }
                    if (prio > 0) {
                        double dSq = ox * ox + oz * oz;
                        if (prio > bestPriority || (prio == bestPriority && dSq < bestDistSq)) {
                            bestPriority = prio;
                            bestDistSq = dSq;
                            bestLandmark = p;
                        }
                    }
                }
            }
        }

        if (bestLandmark != null) {
            for (int r = 1; r <= 5; r++) {
                for (int ox = -r; ox <= r; ox++) {
                    for (int oz = -r; oz <= r; oz++) {
                        if (Math.max(Math.abs(ox), Math.abs(oz)) != r) {
                            continue;
                        }
                        int sx = bestLandmark.getX() + ox;
                        int sz = bestLandmark.getZ() + oz;
                        int sy = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, sx, sz);
                        BlockPos candidate = new BlockPos(sx, sy, sz);
                        if (isOpenGroundSpot(world, candidate)) {
                            return candidate;
                        }
                        for (int dy = -2; dy <= 2; dy++) {
                            BlockPos alt = bestLandmark.add(ox, dy, oz);
                            if (isOpenGroundSpot(world, alt)) {
                                return alt;
                            }
                        }
                    }
                }
            }
        }

        for (int r = 0; r <= 24; r += 2) {
            for (int ox = -r; ox <= r; ox += 2) {
                for (int oz = -r; oz <= r; oz += 2) {
                    if (r > 0 && Math.max(Math.abs(ox), Math.abs(oz)) != r) {
                        continue;
                    }
                    int sx = villageCenter.getX() + ox;
                    int sz = villageCenter.getZ() + oz;
                    world.getChunk(sx >> 4, sz >> 4);
                    int sy = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, sx, sz);
                    BlockPos candidate = new BlockPos(sx, sy, sz);
                    if (isOpenGroundSpot(world, candidate)) {
                        return candidate;
                    }
                }
            }
        }

        return findSafeSurfacePos(world, villageCenter.getX(), villageCenter.getZ());
    }

    private static boolean isOpenGroundSpot(ServerWorld world, BlockPos pos) {
        BlockState below = world.getBlockState(pos.down());
        if (!below.isSolidBlock(world, pos.down())
                || below.isIn(BlockTags.LEAVES)
                || !below.getFluidState().isEmpty()) {
            return false;
        }
        BlockState at = world.getBlockState(pos);
        BlockState above = world.getBlockState(pos.up());
        return at.getCollisionShape(world, pos).isEmpty()
                && above.getCollisionShape(world, pos.up()).isEmpty()
                && at.getFluidState().isEmpty()
                && above.getFluidState().isEmpty()
                && world.isSkyVisible(pos);
    }

    private static BlockPos findSafeSurfacePos(ServerWorld world, int x, int z) {
        for (int r = 0; r <= 12; r += 3) {
            for (int ox = -r; ox <= r; ox += 3) {
                for (int oz = -r; oz <= r; oz += 3) {
                    int sx = x + ox;
                    int sz = z + oz;
                    world.getChunk(sx >> 4, sz >> 4);
                    int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, sx, sz);
                    BlockPos pos = new BlockPos(sx, y, sz);
                    if (world.getBlockState(pos.down()).isSolidBlock(world, pos.down())
                            && world.getBlockState(pos).getCollisionShape(world, pos).isEmpty()) {
                        return pos;
                    }
                }
            }
        }
        int fallbackY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new BlockPos(x, fallbackY, z);
    }

    private static void ensureChurrumaisLoadedNearLeader(MinecraftServer server, StoryProgressionState story) {
        if (story.getChurrumaisUuid() == null) {
            return;
        }
        ChurrumaisEntity dog = findLoaded(server, story.getChurrumaisUuid(), ChurrumaisEntity.class);
        if (dog == null || dog.getMode() != ChurrumaisEntity.MODE_ESCORT_FOLLOW) {
            return;
        }
        UUID leaderId = dog.getFollowedUuid();
        ServerPlayerEntity leader = leaderId != null ? server.getPlayerManager().getPlayer(leaderId) : null;
        if (leader != null && leader.isAlive() && leader.getServerWorld() == server.getOverworld()
                && dog.getWorld() != leader.getServerWorld()) {
            return;
        }
        if (leader != null && leader.isAlive() && dog.getWorld() == leader.getServerWorld()
                && dog.squaredDistanceTo(leader) > 36.0D * 36.0D) {
            BlockPos safe = findSafeSurfacePos(leader.getServerWorld(), leader.getBlockX(), leader.getBlockZ());
            dog.refreshPositionAfterTeleport(safe.getX() + 0.5D, safe.getY(), safe.getZ() + 0.5D);
        }
    }

    public static boolean isChurrumaisNearNpc(MinecraftServer server, Entity npc, double radius) {
        if (server == null || npc == null || !(npc.getWorld() instanceof ServerWorld sw)) {
            return false;
        }
        ChurrumaisEntity dog = findChurrumaisNearOrWorld(server, sw, npc, radius);
        if (dog == null || !dog.isAlive() || dog.getWorld() != sw) {
            return false;
        }
        return dog.squaredDistanceTo(npc) <= radius * radius || DrafteaCasinoManager.isInSafeZone(sw, dog.getBlockPos());
    }

    public static void onChurrumaisReturnedToDraftea(MinecraftServer server, Entity tonyNpc) {
        if (server == null || tonyNpc == null || !(tonyNpc.getWorld() instanceof ServerWorld sw)) {
            return;
        }
        ChurrumaisEntity dog = findChurrumaisNearOrWorld(server, sw, tonyNpc, 48.0D);
        if (dog != null && dog.isAlive()) {
            StoryProgressionState story = StoryProgressionState.get(server);
            if (story != null && !dog.getUuid().equals(story.getChurrumaisUuid())) {
                story.setChurrumaisSpawned(dog.getUuid(), dog.getBlockX(), dog.getBlockY(), dog.getBlockZ());
            }
            Vec3d spot = tonyNpc.getPos().add(1.35D, 0.0D, 0.75D);
            dog.teleport(sw, spot.x, spot.y, spot.z, Set.of(), tonyNpc.getYaw(), 0.0F, false);
            dog.anchorAt(spot, tonyNpc.getYaw(), ChurrumaisEntity.MODE_DRAFTEA_HOME, true);
            dog.setCustomName(Text.literal("Churrumais").formatted(Formatting.GOLD));
            dog.setCustomNameVisible(true);
            sw.playSound(null, spot.x, spot.y, spot.z, SoundEvents.ENTITY_WOLF_AMBIENT, SoundCategory.NEUTRAL, 0.9F, 1.35F);
            sw.spawnParticles(ParticleTypes.HEART, spot.x, spot.y + 0.55D, spot.z, 8, 0.3D, 0.3D, 0.3D, 0.02D);
        }

        StoryProgressionState storyRef = StoryProgressionState.get(server);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (!p.isSpectator()) {
                ensurePlayerClaimedChurrumaisReward(p, storyRef);
            }
        }
    }

    public static void ensurePlayerClaimedChurrumaisReward(ServerPlayerEntity player, @Nullable StoryProgressionState story) {
        if (player == null || story == null || !story.isChurrumaisReturned() || story.hasClaimedChurrumaisReward(player.getUuid())) {
            return;
        }
        story.markChurrumaisRewardClaimed(player.getUuid());
        giveOrDrop(player, new ItemStack(ModItem.TONY_COIN, 3));
        giveOrDrop(player, new ItemStack(ModItem.CHOCOLATE_DEL_BIENESTAR, 4));
        player.sendMessage(
                Text.literal("Recibiste recompensa de Guardia Tony: 3 Monedas Tony y 4 Chocolates del Bienestar.")
                        .formatted(Formatting.GOLD),
                false
        );
    }

    /** Reúne en la azotea del Lobby a los aliados ya reclutados que estén en espera antes de escenas grupales. */
    public static void bringIdleRecruitedAlliesToLobby(MinecraftServer server) {
        if (server == null || server.getOverworld() == null) {
            return;
        }
        ServerWorld overworld = server.getOverworld();
        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(server);
        StoryProgressionState story = StoryProgressionState.get(server);
        if (anchor == null || story == null) {
            return;
        }
        ensureLobbyNpcsOnPlace(overworld);

        if (story.isZioxRescued() && !story.isZioxDead()) {
            LivingEntity ziox = findNpcByKey(server, "ziox");
            if (ziox == null && (story.isZioxPendingRespawn() || !story.isZioxSpawned() || story.getZioxUuid() == null)) {
                respawnZioxInLobby(overworld, story);
            }
        }
        if (story.isCharlieUnlocked()) {
            LivingEntity found = findNpcByKey(server, "charlie_kirk_ally");
            if (found instanceof CharlieKirkAllyEntity charlie && charlie.getMode() != ValiiUwuEntity.MODE_FOLLOW) {
                Vec3d home = anchor.resolveSafeRoofPos(overworld, anchor.charlieHomePos());
                if (charlie.getWorld() != overworld || charlie.squaredDistanceTo(home) > 20.0D * 20.0D) {
                    charlie.teleport(overworld, home.x, home.y, home.z, Set.of(), yawTowardSpawn(home, anchor), 0.0F, false);
                    charlie.anchorAt(home, yawTowardSpawn(home, anchor), ValiiUwuEntity.MODE_STAY);
                }
            } else if (found == null && (story.isCharliePendingRespawn() || story.getCharlieUuid() == null)) {
                respawnCharlieInLobby(overworld, story);
            }
        }
        if (story.isAmloUnlocked()) {
            LivingEntity found = findNpcByKey(server, "amlo_ally");
            if (found instanceof AmloAllyEntity amlo && amlo.getMode() != ValiiUwuEntity.MODE_FOLLOW) {
                Vec3d home = anchor.resolveSafeRoofPos(overworld, anchor.amloHomePos());
                if (amlo.getWorld() != overworld || amlo.squaredDistanceTo(home) > 20.0D * 20.0D) {
                    amlo.teleport(overworld, home.x, home.y, home.z, Set.of(), yawTowardSpawn(home, anchor), 0.0F, false);
                    amlo.anchorAt(home, yawTowardSpawn(home, anchor), ValiiUwuEntity.MODE_STAY);
                }
            } else if (found == null && (story.isAmloPendingRespawn() || story.getAmloUuid() == null)) {
                respawnAmloInLobby(overworld, story);
            }
        }
    }

    @Nullable
    private static ChurrumaisEntity findChurrumaisNearOrWorld(MinecraftServer server, ServerWorld sw, Entity npc, double radius) {
        StoryProgressionState story = StoryProgressionState.get(server);
        ChurrumaisEntity dog = (story != null && story.getChurrumaisUuid() != null)
                ? findLoaded(server, story.getChurrumaisUuid(), ChurrumaisEntity.class)
                : null;
        if (dog != null) {
            return dog;
        }
        dog = findUniqueInLoadedWorlds(server, ChurrumaisEntity.class, ChurrumaisEntity::isUniqueWorldDog);
        if (dog != null) {
            return dog;
        }
        List<ChurrumaisEntity> nearby = sw.getEntitiesByClass(
                ChurrumaisEntity.class,
                npc.getBoundingBox().expand(Math.max(radius, 48.0D)),
                Entity::isAlive
        );
        if (!nearby.isEmpty()) {
            return nearby.get(0);
        }
        return null;
    }

    private static void giveOrDrop(ServerPlayerEntity player, ItemStack stack) {
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
    }

    public static void spawnZioxAtIslaPenstein(ServerWorld world, Vec3d pos) {
        MinecraftServer server = world.getServer();
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null || story.isZioxDead() || story.isZioxRescued()) {
            return;
        }
        ZioxEntity existing = story.getZioxUuid() != null ? findLoaded(server, story.getZioxUuid(), ZioxEntity.class) : null;
        if (existing != null && existing.isAlive()) {
            return;
        }

        BlockPos safe = findSafeSurfacePos(world, MathHelper.floor(pos.x + 2.0D), MathHelper.floor(pos.z + 2.0D));
        discardOtherLoadedOfClass(server, ZioxEntity.class, null);
        ZioxEntity ziox = ModEntities.ZIOX.create(world, SpawnReason.EVENT);
        if (ziox != null) {
            Vec3d spawnPos = new Vec3d(safe.getX() + 0.5D, Math.max(pos.y, safe.getY()), safe.getZ() + 0.5D);
            ziox.anchorAt(spawnPos, 0.0F, ZioxEntity.MODE_ISLA_CAPTIVE, true);
            if (world.spawnEntity(ziox)) {
                story.setZioxUuid(ziox.getUuid());
                world.spawnParticles(ParticleTypes.END_ROD, spawnPos.x, spawnPos.y + 1.0D, spawnPos.z, 24, 0.5D, 0.7D, 0.5D, 0.04D);
                for (ServerPlayerEntity p : world.getPlayers(pl -> pl.squaredDistanceTo(ziox) <= 80.0D * 80.0D)) {
                    p.sendMessage(
                            Text.literal("Hay alguien vivo en la isla: hablen con Ziox antes de seguir.")
                                    .formatted(Formatting.AQUA),
                            false
                    );
                }
            }
        }
    }

    public static void moveZioxToLobbyAfterRescue(MinecraftServer server) {
        moveZioxToLobbyAfterRescue(server, null, 0, 0);
    }

    public static void moveZioxToLobbyAfterRescue(
            MinecraftServer server,
            @Nullable RegistryKey<World> originWorldKey,
            int originChunkX,
            int originChunkZ
    ) {
        if (server == null || server.getOverworld() == null) {
            return;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(server);
        if (story == null || anchor == null || story.isZioxDead()) {
            return;
        }
        ServerWorld overworld = server.getOverworld();
        Vec3d home = anchor.resolveSafeRoofPos(overworld, anchor.zioxHomePos());
        overworld.getChunk(MathHelper.floor(home.x) >> 4, MathHelper.floor(home.z) >> 4);
        ZioxEntity ziox = story.getZioxUuid() != null ? findLoaded(server, story.getZioxUuid(), ZioxEntity.class) : null;
        if (ziox == null && originWorldKey != null && story.getZioxUuid() != null) {
            ServerWorld originWorld = server.getWorld(originWorldKey);
            if (originWorld != null) {
                originWorld.getChunk(originChunkX, originChunkZ);
                ziox = findLoaded(server, story.getZioxUuid(), ZioxEntity.class);
            }
        }
        if (ziox != null && ziox.isAlive()) {
            if (ziox.getWorld() instanceof ServerWorld oldWorld) {
                oldWorld.spawnParticles(ParticleTypes.POOF, ziox.getX(), ziox.getY() + 1.0D, ziox.getZ(), 18, 0.35D, 0.5D, 0.35D, 0.03D);
                oldWorld.spawnParticles(ParticleTypes.PORTAL, ziox.getX(), ziox.getY() + 1.0D, ziox.getZ(), 24, 0.45D, 0.7D, 0.45D, 0.08D);
                oldWorld.playSound(null, ziox.getX(), ziox.getY(), ziox.getZ(),
                        SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.NEUTRAL, 0.85F, 1.0F);
            }
            float yaw = yawTowardSpawn(home, anchor);
            ziox.teleport(overworld, home.x, home.y, home.z, Set.of(), yaw, 0.0F, false);
            ziox.anchorAt(home, yaw, ZioxEntity.MODE_LOBBY_HOME, true);
            overworld.spawnParticles(ParticleTypes.END_ROD, home.x, home.y + 1.0D, home.z, 18, 0.35D, 0.5D, 0.35D, 0.03D);
            overworld.playSound(null, home.x, home.y, home.z,
                    SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.NEUTRAL, 0.65F, 1.1F);
        } else {
            respawnZioxInLobby(overworld, story);
        }
    }

    private static void respawnZioxInLobby(ServerWorld overworld, StoryProgressionState story) {
        if (story.isZioxDead()) {
            return;
        }
        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(overworld.getServer());
        if (anchor == null) {
            return;
        }
        Vec3d home = anchor.resolveSafeRoofPos(overworld, anchor.zioxHomePos());
        overworld.getChunk(MathHelper.floor(home.x) >> 4, MathHelper.floor(home.z) >> 4);
        discardOtherLoadedOfClass(overworld.getServer(), ZioxEntity.class, null);
        ZioxEntity ziox = ModEntities.ZIOX.create(overworld, SpawnReason.STRUCTURE);
        if (ziox != null) {
            ziox.anchorAt(home, yawTowardSpawn(home, anchor), ZioxEntity.MODE_LOBBY_HOME, true);
            if (overworld.spawnEntity(ziox)) {
                story.setZioxUuid(ziox.getUuid());
                overworld.spawnParticles(ParticleTypes.END_ROD, home.x, home.y + 1.0D, home.z, 18, 0.35D, 0.5D, 0.35D, 0.03D);
            }
        }
    }

    @Nullable
    public static ZioxEntity spawnZioxForZonaAntiIntro(ServerWorld endWorld, BlockPos spawnPos, Vec3d faceTargetPos) {
        MinecraftServer server = endWorld.getServer();
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null || story.isZioxDead()) {
            return null;
        }
        Vec3d targetVec = new Vec3d(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D);
        float yaw = computeYaw(targetVec, faceTargetPos);

        ZioxEntity ziox = story.getZioxUuid() != null ? findLoaded(server, story.getZioxUuid(), ZioxEntity.class) : null;
        if (ziox != null && ziox.isAlive()) {
            ziox.teleport(endWorld, targetVec.x, targetVec.y, targetVec.z, Set.of(), yaw, 0.0F, false);
            ziox.anchorAt(targetVec, yaw, ZioxEntity.MODE_ZONA_ANTI_ESCORT, true);
            return ziox;
        }

        discardOtherLoadedOfClass(server, ZioxEntity.class, null);
        ZioxEntity fresh = ModEntities.ZIOX.create(endWorld, SpawnReason.EVENT);
        if (fresh != null) {
            fresh.anchorAt(targetVec, yaw, ZioxEntity.MODE_ZONA_ANTI_ESCORT, true);
            if (endWorld.spawnEntity(fresh)) {
                story.setZioxUuid(fresh.getUuid());
                return fresh;
            }
        }
        return null;
    }

    public static void killZioxInZonaAntiIntro(ServerWorld endWorld, @Nullable ZioxEntity ziox, @Nullable LivingEntity killerBoss) {
        handleZioxZonaAntiSacrifice(endWorld, ziox, killerBoss);
    }

    public static void handleZioxZonaAntiSacrifice(ServerWorld endWorld, @Nullable ZioxEntity ziox, @Nullable LivingEntity killerBoss) {
        MinecraftServer server = endWorld.getServer();
        StoryProgressionState story = StoryProgressionState.get(server);
        boolean wasAlreadyDead = story != null && story.isZioxDead();
        boolean hadLiveEntity = ziox != null && ziox.isAlive();
        if (story != null && !wasAlreadyDead) {
            story.markZioxDead();
            StoryProgressionState.broadcastToAll(server);
        }
        if (hadLiveEntity) {
            endWorld.playSound(null, ziox.getX(), ziox.getY(), ziox.getZ(),
                    SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.HOSTILE, 1.7F, 0.72F);
            endWorld.playSound(null, ziox.getX(), ziox.getY(), ziox.getZ(),
                    SoundEvents.ITEM_TOTEM_USE, SoundCategory.HOSTILE, 1.1F, 0.68F);
            for (int i = 0; i < 14; i++) {
                double py = ziox.getY() + 0.3D + i * 0.48D;
                endWorld.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, ziox.getX(), py, ziox.getZ(),
                        4, 0.35D, 0.15D, 0.35D, 0.02D);
                endWorld.spawnParticles(ParticleTypes.END_ROD, ziox.getX(), py, ziox.getZ(),
                        5, 0.42D, 0.18D, 0.42D, 0.04D);
            }
            ziox.allowScriptedDeath();
            ziox.discard();
        }
        if (server != null && (!wasAlreadyDead || hadLiveEntity)) {
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                p.sendMessage(
                        Text.literal("✦ Ziox cayó protegiendo a Los MoMos en Zona Anti... ✦").formatted(Formatting.DARK_RED),
                        false
                );
                p.sendMessage(
                        Text.literal("✦ El alma de Ziox se funde en luz eterna... ✦").formatted(Formatting.GOLD),
                        true
                );
            }
        }
    }

    public static void spawnCharlieAllyAfterBoss(ServerWorld world, Vec3d pos) {
        MinecraftServer server = world.getServer();
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null || story.isCharlieUnlocked()) {
            return;
        }
        CharlieKirkAllyEntity existing = story.getCharlieUuid() != null
                ? findLoaded(server, story.getCharlieUuid(), CharlieKirkAllyEntity.class)
                : null;
        if (existing != null && existing.isAlive()) {
            return;
        }

        BlockPos safe = findSafeSurfacePos(world, MathHelper.floor(pos.x + 1.5D), MathHelper.floor(pos.z + 1.5D));
        discardOtherLoadedOfClass(server, CharlieKirkAllyEntity.class, null);
        CharlieKirkAllyEntity ally = ModEntities.CHARLIE_KIRK_ALLY.create(world, SpawnReason.EVENT);
        if (ally != null) {
            Vec3d spawnVec = new Vec3d(safe.getX() + 0.5D, Math.max(pos.y, safe.getY()), safe.getZ() + 0.5D);
            ally.setUniqueWorldCompanion(true);
            ally.anchorAt(spawnVec, 0.0F, ValiiUwuEntity.MODE_STAY);
            if (world.spawnEntity(ally)) {
                story.unlockCharlie(ally.getUuid());
                StoryProgressionState.broadcastToAll(server);
                for (ServerPlayerEntity p : world.getPlayers(pl -> pl.squaredDistanceTo(ally) <= 80.0D * 80.0D)) {
                    p.sendMessage(
                            Text.literal("Charlie Kirk bajó las armas y quiere hablar con ustedes.")
                                    .formatted(Formatting.AQUA),
                            false
                    );
                }
            }
        }
    }

    private static void respawnCharlieInLobby(ServerWorld overworld, StoryProgressionState story) {
        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(overworld.getServer());
        if (anchor == null) {
            return;
        }
        Vec3d home = anchor.resolveSafeRoofPos(overworld, anchor.charlieHomePos());
        overworld.getChunk(MathHelper.floor(home.x) >> 4, MathHelper.floor(home.z) >> 4);
        discardOtherLoadedOfClass(overworld.getServer(), CharlieKirkAllyEntity.class, null);
        CharlieKirkAllyEntity ally = ModEntities.CHARLIE_KIRK_ALLY.create(overworld, SpawnReason.STRUCTURE);
        if (ally != null) {
            ally.setUniqueWorldCompanion(true);
            ally.anchorAt(home, yawTowardSpawn(home, anchor), ValiiUwuEntity.MODE_STAY);
            if (overworld.spawnEntity(ally)) {
                story.unlockCharlie(ally.getUuid());
                overworld.spawnParticles(ParticleTypes.END_ROD, home.x, home.y + 1.0D, home.z, 18, 0.35D, 0.5D, 0.35D, 0.03D);
            }
        }
    }

    public static void spawnAmloAllyAfterClaudia(ServerWorld world, Vec3d pos) {
        MinecraftServer server = world.getServer();
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null || story.isAmloUnlocked()) {
            return;
        }
        AmloAllyEntity existing = story.getAmloUuid() != null
                ? findLoaded(server, story.getAmloUuid(), AmloAllyEntity.class)
                : null;
        if (existing != null && existing.isAlive()) {
            return;
        }

        BlockPos safe = findSafeSurfacePos(world, MathHelper.floor(pos.x - 2.0D), MathHelper.floor(pos.z + 2.0D));
        discardOtherLoadedOfClass(server, AmloAllyEntity.class, null);
        AmloAllyEntity ally = ModEntities.AMLO_ALLY.create(world, SpawnReason.EVENT);
        if (ally != null) {
            Vec3d spawnVec = new Vec3d(safe.getX() + 0.5D, Math.max(pos.y, safe.getY()), safe.getZ() + 0.5D);
            ally.setUniqueWorldCompanion(true);
            ally.anchorAt(spawnVec, 0.0F, ValiiUwuEntity.MODE_STAY);
            if (world.spawnEntity(ally)) {
                story.unlockAmlo(ally.getUuid());
                StoryProgressionState.broadcastToAll(server);
                for (ServerPlayerEntity p : world.getPlayers(pl -> pl.squaredDistanceTo(ally) <= 90.0D * 90.0D)) {
                    p.sendMessage(
                            Text.literal("AMLO sobrevivió al combate y salió al patio. Hablen con él.")
                                    .formatted(Formatting.GOLD),
                            false
                    );
                }
            }
        }
    }

    private static void respawnAmloInLobby(ServerWorld overworld, StoryProgressionState story) {
        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(overworld.getServer());
        if (anchor == null) {
            return;
        }
        Vec3d home = anchor.resolveSafeRoofPos(overworld, anchor.amloHomePos());
        overworld.getChunk(MathHelper.floor(home.x) >> 4, MathHelper.floor(home.z) >> 4);
        discardOtherLoadedOfClass(overworld.getServer(), AmloAllyEntity.class, null);
        AmloAllyEntity ally = ModEntities.AMLO_ALLY.create(overworld, SpawnReason.STRUCTURE);
        if (ally != null) {
            ally.setUniqueWorldCompanion(true);
            ally.anchorAt(home, yawTowardSpawn(home, anchor), ValiiUwuEntity.MODE_STAY);
            if (overworld.spawnEntity(ally)) {
                story.unlockAmlo(ally.getUuid());
                overworld.spawnParticles(ParticleTypes.END_ROD, home.x, home.y + 1.0D, home.z, 18, 0.35D, 0.5D, 0.35D, 0.03D);
            }
        }
    }

    public static void onEntityDeath(ServerWorld world, LivingEntity dead) {
        MinecraftServer server = world.getServer();
        if (server == null) {
            return;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null) {
            return;
        }
        if (dead instanceof CharlieKirkAllyEntity ally && (ally.isUniqueWorldCompanion() || dead.getUuid().equals(story.getCharlieUuid()))) {
            CHARLIE_TRACK.reset();
            story.markCharliePendingRespawn();
            notifyFollowed(server, ally.getFollowedUuid(), "Charlie Kirk cayó en combate y reaparecerá en la Torre del Lobby.", Formatting.AQUA);
        } else if (dead instanceof AmloAllyEntity ally && (ally.isUniqueWorldCompanion() || dead.getUuid().equals(story.getAmloUuid()))) {
            AMLO_TRACK.reset();
            story.markAmloPendingRespawn();
            notifyFollowed(server, ally.getFollowedUuid(), "AMLO cayó en combate y reaparecerá en la Torre del Lobby.", Formatting.GOLD);
        } else if (dead instanceof ZioxEntity ziox && !story.isZioxDead()
                && (ziox.isUniqueStoryNpc() || dead.getUuid().equals(story.getZioxUuid()))) {
            NpcCompanionMotor.releaseTrack(dead.getUuid());
            story.markZioxPendingRespawn();
        } else if (dead instanceof RoqueEntity roque
                && (roque.isUniqueLobbyNpc() || dead.getUuid().equals(story.getRoqueUuid()) || story.getRoqueUuid() == null)) {
            NpcCompanionMotor.releaseTrack(dead.getUuid());
            story.markRoquePendingRespawn();
        } else if (dead instanceof ChurrumaisEntity dog
                && (dog.isUniqueWorldDog() || dead.getUuid().equals(story.getChurrumaisUuid()) || story.getChurrumaisUuid() == null)) {
            NpcCompanionMotor.releaseTrack(dead.getUuid());
            story.markChurrumaisPendingRespawn();
        } else if (dead instanceof ChapitoEntity
                && (dead.getUuid().equals(story.getChapitoUuid()) || story.getChapitoUuid() == null)) {
            NpcCompanionMotor.releaseTrack(dead.getUuid());
            story.markChapitoPendingRespawn();
        } else if (dead instanceof WhiteHousePrisonerEntity prisoner
                && prisoner.getKind() == WhiteHousePrisonerEntity.Kind.PI_DIDI
                && (dead.getUuid().equals(story.getPiDidiUuid()) || story.getPiDidiUuid() == null)) {
            NpcCompanionMotor.releaseTrack(dead.getUuid());
            story.markPiDidiPendingRespawn();
        }
    }

    private static void notifyFollowed(MinecraftServer server, @Nullable UUID uuid, String text, Formatting color) {
        if (uuid == null) {
            return;
        }
        ServerPlayerEntity p = server.getPlayerManager().getPlayer(uuid);
        if (p != null) {
            p.sendMessage(Text.literal(text).formatted(color), false);
        }
    }

    public static void handleCompanionAction(ServerPlayerEntity player, CompanionActionPayload payload) {
        ServerWorld world = player.getServerWorld();
        Entity target = world.getEntityById(payload.entityId());
        if (!(target instanceof LivingEntity living) || !living.isAlive() || player.squaredDistanceTo(living) > 12.0D * 12.0D) {
            return;
        }
        if (StoryDialogueManager.isPlayerInStoryBox(player)) {
            return;
        }
        MinecraftServer server = player.getServer();

        if (target instanceof CharlieKirkAllyEntity charlie) {
            switch (payload.action()) {
                case CompanionActionPayload.ACTION_FOLLOW -> {
                    charlie.startFollowing(player);
                    CHARLIE_TRACK.recordLoaded(charlie, player.getUuid());
                    player.sendMessage(Text.literal("Charlie Kirk ahora te está siguiendo.").formatted(Formatting.AQUA), true);
                }
                case CompanionActionPayload.ACTION_STAY -> {
                    charlie.stayHere();
                    CHARLIE_TRACK.reset();
                    player.sendMessage(Text.literal("Charlie Kirk esperará aquí.").formatted(Formatting.YELLOW), true);
                }
                case CompanionActionPayload.ACTION_WANDER -> {
                    charlie.startWandering();
                    CHARLIE_TRACK.reset();
                    player.sendMessage(Text.literal("Charlie Kirk paseará por el área.").formatted(Formatting.GREEN), true);
                }
                case CompanionActionPayload.ACTION_RETURN_LOBBY -> {
                    CHARLIE_TRACK.reset();
                    LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(server);
                    if (anchor != null && server != null && server.getOverworld() != null) {
                        ServerWorld ow = server.getOverworld();
                        Vec3d home = anchor.resolveSafeRoofPos(ow, anchor.charlieHomePos());
                        charlie.teleport(ow, home.x, home.y, home.z, Set.of(), yawTowardSpawn(home, anchor), 0.0F, false);
                        charlie.anchorAt(home, yawTowardSpawn(home, anchor), ValiiUwuEntity.MODE_STAY);
                        player.sendMessage(Text.literal("Charlie Kirk regresó a la azotea del Lobby.").formatted(Formatting.LIGHT_PURPLE), true);
                    }
                }
                case CompanionActionPayload.ACTION_TALK ->
                        StoryDialogueManager.playProgressiveNpcChatFromMenu(player, charlie, "charlie_kirk_ally");
                case CompanionActionPayload.ACTION_START_TOPIC ->
                        NpcDialogueScripts.playTopicDialogue(player, charlie, "charlie_kirk_ally", payload.topicId());
                case CompanionActionPayload.ACTION_SPECIAL_AID ->
                        NpcDialogueScripts.executeNpcAid(player, charlie, "charlie_kirk_ally");
                case CompanionActionPayload.ACTION_UPGRADE_LEVEL ->
                        AllyProgressionManager.tryUpgradeAllyByMenu(player, charlie, "charlie_kirk_ally", "Charlie Kirk");
                default -> {
                }
            }
        } else if (target instanceof AmloAllyEntity amlo) {
            switch (payload.action()) {
                case CompanionActionPayload.ACTION_FOLLOW -> {
                    amlo.startFollowing(player);
                    AMLO_TRACK.recordLoaded(amlo, player.getUuid());
                    player.sendMessage(Text.literal("AMLO ahora te está siguiendo.").formatted(Formatting.GOLD), true);
                }
                case CompanionActionPayload.ACTION_STAY -> {
                    amlo.stayHere();
                    AMLO_TRACK.reset();
                    player.sendMessage(Text.literal("AMLO esperará aquí.").formatted(Formatting.YELLOW), true);
                }
                case CompanionActionPayload.ACTION_WANDER -> {
                    amlo.startWandering();
                    AMLO_TRACK.reset();
                    player.sendMessage(Text.literal("AMLO paseará por el área.").formatted(Formatting.GREEN), true);
                }
                case CompanionActionPayload.ACTION_RETURN_LOBBY -> {
                    AMLO_TRACK.reset();
                    LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(server);
                    if (anchor != null && server != null && server.getOverworld() != null) {
                        ServerWorld ow = server.getOverworld();
                        Vec3d home = anchor.resolveSafeRoofPos(ow, anchor.amloHomePos());
                        amlo.teleport(ow, home.x, home.y, home.z, Set.of(), yawTowardSpawn(home, anchor), 0.0F, false);
                        amlo.anchorAt(home, yawTowardSpawn(home, anchor), ValiiUwuEntity.MODE_STAY);
                        player.sendMessage(Text.literal("AMLO regresó a la azotea del Lobby.").formatted(Formatting.LIGHT_PURPLE), true);
                    }
                }
                case CompanionActionPayload.ACTION_TALK ->
                        StoryDialogueManager.playProgressiveNpcChatFromMenu(player, amlo, "amlo_ally");
                case CompanionActionPayload.ACTION_START_TOPIC ->
                        NpcDialogueScripts.playTopicDialogue(player, amlo, "amlo_ally", payload.topicId());
                case CompanionActionPayload.ACTION_SPECIAL_AID ->
                        NpcDialogueScripts.executeNpcAid(player, amlo, "amlo_ally");
                case CompanionActionPayload.ACTION_UPGRADE_LEVEL ->
                        AllyProgressionManager.tryUpgradeAllyByMenu(player, amlo, "amlo_ally", "AMLO");
                default -> {
                }
            }
        }
    }

    @Nullable
    public static LivingEntity findNpcByKey(MinecraftServer server, String npcKey) {
        if (server == null || npcKey == null) {
            return null;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        return switch (npcKey) {
            case "pibble" -> findUniqueInLoadedWorlds(server, PibbleEntity.class, PibbleEntity::isUniqueWorldGuide);
            case "valii_uwu" -> findUniqueInLoadedWorlds(server, ValiiUwuEntity.class, ValiiUwuEntity::isUniqueWorldCompanion);
            case "roque" -> {
                RoqueEntity byUuid = (story != null && story.getRoqueUuid() != null)
                        ? findLoaded(server, story.getRoqueUuid(), RoqueEntity.class) : null;
                yield byUuid != null ? byUuid : findUniqueInLoadedWorlds(server, RoqueEntity.class, e -> true);
            }
            case "guardia_tony" -> findUniqueInLoadedWorlds(server, TonyFase3Entity.class, e -> true);
            case "churrumais" -> {
                ChurrumaisEntity byUuid = (story != null && story.getChurrumaisUuid() != null)
                        ? findLoaded(server, story.getChurrumaisUuid(), ChurrumaisEntity.class) : null;
                yield byUuid != null ? byUuid : findUniqueInLoadedWorlds(server, ChurrumaisEntity.class, ChurrumaisEntity::isUniqueWorldDog);
            }
            case "ziox" -> {
                ZioxEntity byUuid = (story != null && story.getZioxUuid() != null)
                        ? findLoaded(server, story.getZioxUuid(), ZioxEntity.class) : null;
                yield byUuid != null ? byUuid : findUniqueInLoadedWorlds(server, ZioxEntity.class, ZioxEntity::isUniqueStoryNpc);
            }
            case "charlie_kirk_ally" -> {
                CharlieKirkAllyEntity byUuid = (story != null && story.getCharlieUuid() != null)
                        ? findLoaded(server, story.getCharlieUuid(), CharlieKirkAllyEntity.class) : null;
                yield byUuid != null ? byUuid : findUniqueInLoadedWorlds(server, CharlieKirkAllyEntity.class, e -> true);
            }
            case "amlo_ally" -> {
                AmloAllyEntity byUuid = (story != null && story.getAmloUuid() != null)
                        ? findLoaded(server, story.getAmloUuid(), AmloAllyEntity.class) : null;
                yield byUuid != null ? byUuid : findUniqueInLoadedWorlds(server, AmloAllyEntity.class, e -> true);
            }
            case "chapito" -> {
                ChapitoEntity byUuid = (story != null && story.getChapitoUuid() != null)
                        ? findLoaded(server, story.getChapitoUuid(), ChapitoEntity.class) : null;
                yield byUuid != null ? byUuid : findUniqueInLoadedWorlds(server, ChapitoEntity.class, e -> true);
            }
            case "pi_didi" -> {
                WhiteHousePrisonerEntity byUuid = (story != null && story.getPiDidiUuid() != null)
                        ? findLoaded(server, story.getPiDidiUuid(), WhiteHousePrisonerEntity.class) : null;
                yield byUuid != null ? byUuid : findUniqueInLoadedWorlds(
                        server, WhiteHousePrisonerEntity.class, e -> e.getKind() == WhiteHousePrisonerEntity.Kind.PI_DIDI
                );
            }
            default -> null;
        };
    }

    @Nullable
    private static <T extends Entity> T findLoaded(MinecraftServer server, UUID uuid, Class<T> clazz) {
        for (ServerWorld sw : server.getWorlds()) {
            Entity e = sw.getEntity(uuid);
            if (clazz.isInstance(e) && e.isAlive()) {
                return clazz.cast(e);
            }
        }
        return null;
    }

    @Nullable
    private static <T extends Entity> T findUniqueInLoadedWorlds(
            MinecraftServer server,
            Class<T> clazz,
            java.util.function.Predicate<T> filter
    ) {
        if (isTrackedStoryNpcClass(clazz)) {
            Iterator<Entity> it = LOADED_STORY_NPCS.iterator();
            while (it.hasNext()) {
                Entity raw = it.next();
                if (raw.isRemoved()) {
                    it.remove();
                    continue;
                }
                if (!(raw.getWorld() instanceof ServerWorld sw) || sw.getServer() != server) {
                    continue;
                }
                if (clazz.isInstance(raw) && raw.isAlive()) {
                    T typed = clazz.cast(raw);
                    if (filter.test(typed)) {
                        return typed;
                    }
                }
            }
            return null;
        }
        for (ServerWorld sw : server.getWorlds()) {
            List<T> found = sw.getEntitiesByClass(clazz, WHOLE_WORLD_SEARCH, e -> e.isAlive() && filter.test(e));
            if (!found.isEmpty()) {
                return found.get(0);
            }
        }
        return null;
    }

    private static float yawTowardSpawn(Vec3d pos, LobbyTowerManager.LobbyAnchor anchor) {
        return computeYaw(pos, Vec3d.ofCenter(anchor.spawnPos()));
    }

    private static float computeYaw(Vec3d from, Vec3d to) {
        double dx = to.x - from.x;
        double dz = to.z - from.z;
        return (float) (MathHelper.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
    }
}
