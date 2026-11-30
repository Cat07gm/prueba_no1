package pruebano1.modid.world;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Estado persistente global de la 6.ª Gran Dungeon ("Zona Anti · Anti Lon Terry") en World.END.
 * Almacena la ubicación única, el punto de enlace del gran puente en la isla del End, los chunks
 * generados/actualizados y el estado del campo de fuerza (barrera activa, jugadores atrapados, jefe).
 */
public class AntiLonTerryDungeonWorldState extends PersistentState {

    public static final int CURRENT_LAYOUT_VERSION = 1;
    private static final String STATE_KEY = Prueba_no1.MOD_ID + "_anti_lon_terry_dungeon";
    private static volatile AntiLonTerryDungeonWorldState cachedState = null;

    public static final int STAGE_IDLE = 0;
    public static final int STAGE_INTRO = 1;
    public static final int STAGE_BOSS_PHASE1 = 2;
    public static final int STAGE_WAVE1_CLONES = 3;
    public static final int STAGE_REST1 = 4;
    public static final int STAGE_BOSS_PHASE2 = 5;
    public static final int STAGE_WAVE2_CLONES = 6;
    public static final int STAGE_REST2 = 7;
    public static final int STAGE_BOSS_PHASE3 = 8;
    public static final int STAGE_DEFEATED = 9;

    public static final int REST_DURATION_TICKS = 20 * 60 * 8; // 8 minutos (9600 ticks)

    private volatile boolean initialized = false;
    private volatile int startChunkX = 0;
    private volatile int baseY = 64;
    private volatile int startChunkZ = 0;
    private volatile int islandX = 0;
    private volatile int islandY = 58;
    private volatile int islandZ = 160;
    private volatile boolean needsArtificialIsland = false;
    private volatile int layoutVersion = CURRENT_LAYOUT_VERSION;

    private volatile boolean barrierActive = false;
    private volatile boolean bossSpawned = false;
    private volatile boolean bossDefeated = false;
    private volatile int encounterStage = STAGE_IDLE;
    private volatile int restTicksRemaining = 0;
    private volatile int introTicksRemaining = 0;
    private volatile boolean introPlayed = false;
    private volatile int checkpointStage = 0; // 0 = Phase 1, 1 = Phase 2, 2 = Phase 3

    private final Set<Long> upgradedChunks = ConcurrentHashMap.newKeySet();
    private final Set<UUID> trappedPlayers = ConcurrentHashMap.newKeySet();

    public static final Type<AntiLonTerryDungeonWorldState> TYPE = new Type<>(
            AntiLonTerryDungeonWorldState::new,
            AntiLonTerryDungeonWorldState::fromNbt,
            null
    );

    public AntiLonTerryDungeonWorldState() {
    }

    public static void clearCache() {
        cachedState = null;
    }

    @Nullable
    public static AntiLonTerryDungeonWorldState peekCached() {
        return cachedState;
    }

    public static AntiLonTerryDungeonWorldState get(MinecraftServer server) {
        if (server == null) {
            AntiLonTerryDungeonWorldState cached = cachedState;
            return cached != null ? cached : new AntiLonTerryDungeonWorldState();
        }
        ServerWorld overworld = server.getOverworld();
        if (overworld == null || !server.isOnThread()) {
            AntiLonTerryDungeonWorldState cached = cachedState;
            return cached != null ? cached : new AntiLonTerryDungeonWorldState();
        }
        PersistentStateManager manager = overworld.getPersistentStateManager();
        AntiLonTerryDungeonWorldState state = manager.getOrCreate(TYPE, STATE_KEY);
        cachedState = state;
        return state;
    }

    public static AntiLonTerryDungeonWorldState get(ServerWorld anyWorld) {
        if (anyWorld == null) {
            AntiLonTerryDungeonWorldState cached = cachedState;
            return cached != null ? cached : new AntiLonTerryDungeonWorldState();
        }
        return get(anyWorld.getServer());
    }

    public static void markChunkUpgradedSafe(ServerWorld anyWorld, int chunkX, int chunkZ) {
        if (anyWorld == null) {
            return;
        }
        MinecraftServer server = anyWorld.getServer();
        if (server == null || !server.isOnThread()) {
            AntiLonTerryDungeonWorldState cached = cachedState;
            if (cached != null) {
                cached.layoutVersion = CURRENT_LAYOUT_VERSION;
                cached.upgradedChunks.add(packChunkPos(chunkX, chunkZ));
            }
            if (server != null) {
                server.execute(() -> get(server).markChunkUpgraded(chunkX, chunkZ));
            }
            return;
        }
        get(server).markChunkUpgraded(chunkX, chunkZ);
    }

    public static AntiLonTerryDungeonWorldState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        AntiLonTerryDungeonWorldState state = new AntiLonTerryDungeonWorldState();
        state.initialized = nbt.getBoolean("Initialized");
        state.startChunkX = nbt.getInt("StartChunkX");
        state.baseY = nbt.contains("BaseY") ? nbt.getInt("BaseY") : 64;
        state.startChunkZ = nbt.getInt("StartChunkZ");
        state.islandX = nbt.getInt("IslandX");
        state.islandY = nbt.contains("IslandY") ? nbt.getInt("IslandY") : 58;
        state.islandZ = nbt.getInt("IslandZ");
        state.needsArtificialIsland = nbt.getBoolean("NeedsArtificialIsland");
        state.barrierActive = nbt.getBoolean("BarrierActive");
        state.bossSpawned = nbt.getBoolean("BossSpawned");
        state.bossDefeated = nbt.getBoolean("BossDefeated");
        state.encounterStage = nbt.getInt("EncounterStage");
        state.restTicksRemaining = Math.max(0, nbt.getInt("RestTicksRemaining"));
        state.introTicksRemaining = Math.max(0, nbt.getInt("IntroTicksRemaining"));
        state.introPlayed = nbt.getBoolean("IntroPlayed");
        state.checkpointStage = Math.max(0, Math.min(2, nbt.getInt("CheckpointStage")));
        if (state.bossDefeated) {
            state.encounterStage = STAGE_DEFEATED;
        }

        int loadedVer = nbt.getInt("LayoutVersion");
        if (loadedVer >= CURRENT_LAYOUT_VERSION && nbt.contains("UpgradedChunks")) {
            state.layoutVersion = loadedVer;
            for (long packed : nbt.getLongArray("UpgradedChunks")) {
                state.upgradedChunks.add(packed);
            }
        } else {
            state.layoutVersion = CURRENT_LAYOUT_VERSION;
            state.upgradedChunks.clear();
        }

        if (nbt.contains("TrappedPlayers", NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList("TrappedPlayers", NbtElement.STRING_TYPE);
            for (int i = 0; i < list.size(); i++) {
                try {
                    state.trappedPlayers.add(UUID.fromString(list.getString(i)));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        nbt.putBoolean("Initialized", this.initialized);
        nbt.putInt("StartChunkX", this.startChunkX);
        nbt.putInt("BaseY", this.baseY);
        nbt.putInt("StartChunkZ", this.startChunkZ);
        nbt.putInt("IslandX", this.islandX);
        nbt.putInt("IslandY", this.islandY);
        nbt.putInt("IslandZ", this.islandZ);
        nbt.putBoolean("NeedsArtificialIsland", this.needsArtificialIsland);
        nbt.putInt("LayoutVersion", this.layoutVersion);
        nbt.putBoolean("BarrierActive", this.barrierActive);
        nbt.putBoolean("BossSpawned", this.bossSpawned);
        nbt.putBoolean("BossDefeated", this.bossDefeated);
        nbt.putInt("EncounterStage", this.encounterStage);
        nbt.putInt("RestTicksRemaining", this.restTicksRemaining);
        nbt.putInt("IntroTicksRemaining", this.introTicksRemaining);
        nbt.putBoolean("IntroPlayed", this.introPlayed);
        nbt.putInt("CheckpointStage", this.checkpointStage);
        nbt.putLongArray("UpgradedChunks", this.upgradedChunks.stream().mapToLong(Long::longValue).toArray());

        NbtList trappedList = new NbtList();
        for (UUID id : this.trappedPlayers) {
            trappedList.add(NbtString.of(id.toString()));
        }
        nbt.put("TrappedPlayers", trappedList);
        return nbt;
    }

    public boolean isInitialized() {
        return this.initialized;
    }

    public int getStartChunkX() {
        return this.startChunkX;
    }

    public int getBaseY() {
        return this.baseY;
    }

    public int getStartChunkZ() {
        return this.startChunkZ;
    }

    public int getIslandX() {
        return this.islandX;
    }

    public int getIslandY() {
        return this.islandY;
    }

    public int getIslandZ() {
        return this.islandZ;
    }

    public boolean needsArtificialIsland() {
        return this.needsArtificialIsland;
    }

    public boolean isBarrierActive() {
        return this.barrierActive;
    }

    public void setBarrierActive(boolean active) {
        if (this.barrierActive != active) {
            this.barrierActive = active;
            this.markDirty();
        }
    }

    public boolean isBossSpawned() {
        return this.bossSpawned;
    }

    public void setBossSpawned(boolean spawned) {
        if (this.bossSpawned != spawned) {
            this.bossSpawned = spawned;
            this.markDirty();
        }
    }

    public boolean isBossDefeated() {
        return this.bossDefeated;
    }

    public void setBossDefeated(boolean defeated) {
        if (this.bossDefeated != defeated) {
            this.bossDefeated = defeated;
            this.markDirty();
        }
    }

    public int getEncounterStage() {
        return this.encounterStage;
    }

    public void setEncounterStage(int stage) {
        if (this.encounterStage != stage) {
            this.encounterStage = stage;
            this.markDirty();
        }
    }

    public int getRestTicksRemaining() {
        return this.restTicksRemaining;
    }

    public void setRestTicksRemaining(int ticks) {
        int clamped = Math.max(0, ticks);
        if (this.restTicksRemaining != clamped) {
            this.restTicksRemaining = clamped;
            this.markDirty();
        }
    }

    public int getIntroTicksRemaining() {
        return this.introTicksRemaining;
    }

    public void setIntroTicksRemaining(int ticks) {
        int clamped = Math.max(0, ticks);
        if (this.introTicksRemaining != clamped) {
            this.introTicksRemaining = clamped;
            this.markDirty();
        }
    }

    public boolean isIntroPlayed() {
        return this.introPlayed;
    }

    public void setIntroPlayed(boolean played) {
        if (this.introPlayed != played) {
            this.introPlayed = played;
            this.markDirty();
        }
    }

    public int getCheckpointStage() {
        return this.checkpointStage;
    }

    public void setCheckpointStage(int checkpointStage) {
        int clamped = Math.max(0, Math.min(2, checkpointStage));
        if (this.checkpointStage != clamped) {
            this.checkpointStage = clamped;
            this.markDirty();
        }
    }

    public boolean isPlayerTrapped(UUID uuid) {
        return this.trappedPlayers.contains(uuid);
    }

    public List<UUID> getTrappedPlayersSnapshot() {
        return List.copyOf(this.trappedPlayers);
    }

    public boolean addTrappedPlayer(UUID uuid) {
        if (this.trappedPlayers.add(uuid)) {
            this.markDirty();
            return true;
        }
        return false;
    }

    public boolean removeTrappedPlayer(UUID uuid) {
        if (this.trappedPlayers.remove(uuid)) {
            this.markDirty();
            return true;
        }
        return false;
    }

    public boolean clearTrappedPlayers() {
        if (!this.trappedPlayers.isEmpty()) {
            this.trappedPlayers.clear();
            this.markDirty();
            return true;
        }
        return false;
    }

    public void setAnchor(int startChunkX, int baseY, int startChunkZ, int islandX, int islandY, int islandZ, boolean artificialIsland) {
        boolean changed = !this.initialized
                || this.startChunkX != startChunkX
                || this.baseY != baseY
                || this.startChunkZ != startChunkZ
                || this.islandX != islandX
                || this.islandY != islandY
                || this.islandZ != islandZ
                || this.needsArtificialIsland != artificialIsland;
        this.initialized = true;
        this.startChunkX = startChunkX;
        this.baseY = baseY;
        this.startChunkZ = startChunkZ;
        this.islandX = islandX;
        this.islandY = islandY;
        this.islandZ = islandZ;
        this.needsArtificialIsland = artificialIsland;
        if (this.layoutVersion < CURRENT_LAYOUT_VERSION) {
            this.layoutVersion = CURRENT_LAYOUT_VERSION;
        }
        if (changed) {
            this.markDirty();
        }
    }

    public boolean isChunkUpgraded(int chunkX, int chunkZ) {
        return this.layoutVersion >= CURRENT_LAYOUT_VERSION && this.upgradedChunks.contains(packChunkPos(chunkX, chunkZ));
    }

    public void markChunkUpgraded(int chunkX, int chunkZ) {
        this.layoutVersion = CURRENT_LAYOUT_VERSION;
        if (this.upgradedChunks.add(packChunkPos(chunkX, chunkZ))) {
            this.markDirty();
        }
    }

    public void resetUpgradedChunks() {
        this.layoutVersion = CURRENT_LAYOUT_VERSION;
        this.upgradedChunks.clear();
        this.markDirty();
    }

    public void resetEncounterAndChunks() {
        this.barrierActive = false;
        this.bossSpawned = false;
        this.bossDefeated = false;
        this.encounterStage = STAGE_IDLE;
        this.restTicksRemaining = 0;
        this.introTicksRemaining = 0;
        this.introPlayed = false;
        this.checkpointStage = 0;
        this.trappedPlayers.clear();
        this.upgradedChunks.clear();
        this.layoutVersion = CURRENT_LAYOUT_VERSION;
        this.markDirty();
    }

    private static long packChunkPos(int chunkX, int chunkZ) {
        return ((long) chunkX & 0xFFFFFFFFL) | (((long) chunkZ & 0xFFFFFFFFL) << 32);
    }
}
