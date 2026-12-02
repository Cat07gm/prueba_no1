package pruebano1.modid.world;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Gestión de estado y lógica del sistema. */
public class CasaBlancaWorldState extends PersistentState {

    public static final int CURRENT_LAYOUT_VERSION = 4;
    private static final String STATE_KEY = Prueba_no1.MOD_ID + "_casa_blanca";
    private static volatile CasaBlancaWorldState cachedOverworldState = null;

    private volatile boolean initialized = false;
    private volatile int startChunkX = 0;
    private volatile int baseY = 72;
    private volatile int startChunkZ = 0;
    private volatile int layoutVersion = 0;
    private volatile boolean prisonsSpawned = false;
    private volatile boolean hordesCompleted = false;
    private volatile boolean allRadiusChunksUpgraded = false;
    private final Set<Long> upgradedChunks = ConcurrentHashMap.newKeySet();
    private final Set<Long> stockedChests = ConcurrentHashMap.newKeySet();

    public static final Type<CasaBlancaWorldState> TYPE = new Type<>(
            CasaBlancaWorldState::new,
            CasaBlancaWorldState::fromNbt,
            null
    );

    public CasaBlancaWorldState() {
    }

    public static void clearCache() {
        cachedOverworldState = null;
    }

    @Nullable
    public static CasaBlancaWorldState peekCached() {
        return cachedOverworldState;
    }

    public static CasaBlancaWorldState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        CasaBlancaWorldState state = new CasaBlancaWorldState();
        state.initialized = nbt.getBoolean("Initialized");
        state.startChunkX = nbt.getInt("StartChunkX");
        state.baseY = nbt.getInt("BaseY");
        state.startChunkZ = nbt.getInt("StartChunkZ");
        state.prisonsSpawned = nbt.getBoolean("PrisonsSpawned");
        state.hordesCompleted = nbt.getBoolean("HordesCompleted");
        if (nbt.contains("StockedChests")) {
            for (long packed : nbt.getLongArray("StockedChests")) {
                state.stockedChests.add(packed);
            }
        }
        int loadedVersion = nbt.getInt("LayoutVersion");
        if (loadedVersion >= CURRENT_LAYOUT_VERSION && nbt.contains("UpgradedChunks")) {
            state.layoutVersion = loadedVersion;
            for (long packed : nbt.getLongArray("UpgradedChunks")) {
                state.upgradedChunks.add(packed);
            }
        } else {
            state.layoutVersion = CURRENT_LAYOUT_VERSION;
            state.upgradedChunks.clear();
        }
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        nbt.putBoolean("Initialized", this.initialized);
        nbt.putInt("StartChunkX", this.startChunkX);
        nbt.putInt("BaseY", this.baseY);
        nbt.putInt("StartChunkZ", this.startChunkZ);
        nbt.putBoolean("PrisonsSpawned", this.prisonsSpawned);
        nbt.putBoolean("HordesCompleted", this.hordesCompleted);
        nbt.putLongArray("StockedChests", this.stockedChests.stream().mapToLong(Long::longValue).toArray());
        nbt.putInt("LayoutVersion", this.layoutVersion);
        long[] arr = this.upgradedChunks.stream().mapToLong(Long::longValue).toArray();
        nbt.putLongArray("UpgradedChunks", arr);
        return nbt;
    }

    public boolean arePrisonsSpawned() {
        return this.prisonsSpawned;
    }

    public void setPrisonsSpawned(boolean prisonsSpawned) {
        if (this.prisonsSpawned != prisonsSpawned) {
            this.prisonsSpawned = prisonsSpawned;
            this.markDirty();
        }
    }

    public static CasaBlancaWorldState get(ServerWorld overworld) {
        if (overworld.getServer() != null && !overworld.getServer().isOnThread()) {
            CasaBlancaWorldState cached = cachedOverworldState;
            return cached != null ? cached : new CasaBlancaWorldState();
        }
        PersistentStateManager manager = overworld.getPersistentStateManager();
        CasaBlancaWorldState state = manager.getOrCreate(TYPE, STATE_KEY);
        cachedOverworldState = state;
        return state;
    }

    public static void markChunkUpgradedSafe(ServerWorld overworld, int chunkX, int chunkZ) {
        if (overworld == null) {
            return;
        }
        if (overworld.getServer() != null && !overworld.getServer().isOnThread()) {
            CasaBlancaWorldState cached = cachedOverworldState;
            if (cached != null) {
                cached.layoutVersion = CURRENT_LAYOUT_VERSION;
                cached.upgradedChunks.add(packChunkPos(chunkX, chunkZ));
            }
            overworld.getServer().execute(() -> get(overworld).markChunkUpgraded(chunkX, chunkZ));
            return;
        }
        get(overworld).markChunkUpgraded(chunkX, chunkZ);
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

    public void setAnchor(int startChunkX, int baseY, int startChunkZ) {
        boolean anchorChanged = this.startChunkX != startChunkX || this.startChunkZ != startChunkZ;
        this.initialized = true;
        this.startChunkX = startChunkX;
        this.baseY = baseY;
        this.startChunkZ = startChunkZ;
        if (anchorChanged) {
            this.allRadiusChunksUpgraded = false;
        }
        if (this.layoutVersion < CURRENT_LAYOUT_VERSION) {
            this.layoutVersion = CURRENT_LAYOUT_VERSION;
        }
        this.markDirty();
    }

    public boolean areAllRadiusChunksUpgraded(int startChunkX, int startChunkZ, int radius) {
        if (this.layoutVersion < CURRENT_LAYOUT_VERSION) {
            return false;
        }
        if (this.allRadiusChunksUpgraded) {
            return true;
        }
        int diameter = radius * 2 + 1;
        if (this.upgradedChunks.size() < diameter * diameter) {
            return false;
        }
        for (int cx = startChunkX - radius; cx <= startChunkX + radius; cx++) {
            for (int cz = startChunkZ - radius; cz <= startChunkZ + radius; cz++) {
                if (!this.upgradedChunks.contains(packChunkPos(cx, cz))) {
                    return false;
                }
            }
        }
        this.allRadiusChunksUpgraded = true;
        return true;
    }

    public boolean areHordesCompleted() {
        return this.hordesCompleted;
    }

    public void setHordesCompleted(boolean completed) {
        if (this.hordesCompleted != completed) {
            this.hordesCompleted = completed;
            this.markDirty();
        }
    }

    public boolean isChestStocked(BlockPos pos) {
        return this.stockedChests.contains(pos.asLong());
    }

    public void markChestStocked(BlockPos pos) {
        if (this.stockedChests.add(pos.asLong())) {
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
        this.allRadiusChunksUpgraded = false;
        this.upgradedChunks.clear();
        this.markDirty();
    }

    private static long packChunkPos(int chunkX, int chunkZ) {
        return ((long) chunkX & 0xFFFFFFFFL) | (((long) chunkZ & 0xFFFFFFFFL) << 32);
    }
}
