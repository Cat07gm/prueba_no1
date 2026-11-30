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

/**
 * Estado persistente por mundo para la ubicación única de "La Casa de José Torres"
 * y el seguimiento de actualización de chunks hacia la versión actual del diseño y terreno.
 */
public class CasaJoseTorresWorldState extends PersistentState {

    public static final int CURRENT_LAYOUT_VERSION = 6;
    private static final String STATE_KEY = Prueba_no1.MOD_ID + "_casa_jose_torres";
    private static volatile CasaJoseTorresWorldState cachedOverworldState = null;

    private volatile boolean initialized = false;
    private volatile int startChunkX = 0;
    private volatile int baseY = 72;
    private volatile int startChunkZ = 0;
    private volatile int layoutVersion = 0;
    private volatile boolean hordesCompleted = false;
    private volatile boolean allRadiusChunksUpgraded = false;
    private final Set<Long> upgradedChunks = ConcurrentHashMap.newKeySet();
    private final Set<Long> stockedChests = ConcurrentHashMap.newKeySet();

    public static final Type<CasaJoseTorresWorldState> TYPE = new Type<>(
            CasaJoseTorresWorldState::new,
            CasaJoseTorresWorldState::fromNbt,
            null
    );

    public CasaJoseTorresWorldState() {
    }

    public static void clearCache() {
        cachedOverworldState = null;
    }

    @Nullable
    public static CasaJoseTorresWorldState peekCached() {
        return cachedOverworldState;
    }

    public static CasaJoseTorresWorldState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        CasaJoseTorresWorldState state = new CasaJoseTorresWorldState();
        state.initialized = nbt.getBoolean("Initialized");
        state.startChunkX = nbt.getInt("StartChunkX");
        state.baseY = nbt.getInt("BaseY");
        state.startChunkZ = nbt.getInt("StartChunkZ");
        state.hordesCompleted = nbt.getBoolean("HordesCompleted");
        if (nbt.contains("StockedChests")) {
            for (long packedPos : nbt.getLongArray("StockedChests")) {
                state.stockedChests.add(packedPos);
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
        nbt.putBoolean("HordesCompleted", this.hordesCompleted);
        nbt.putLongArray("StockedChests", this.stockedChests.stream().mapToLong(Long::longValue).toArray());
        nbt.putInt("LayoutVersion", this.layoutVersion);
        long[] arr = this.upgradedChunks.stream().mapToLong(Long::longValue).toArray();
        nbt.putLongArray("UpgradedChunks", arr);
        return nbt;
    }

    public static CasaJoseTorresWorldState get(ServerWorld overworld) {
        if (overworld.getServer() != null && !overworld.getServer().isOnThread()) {
            CasaJoseTorresWorldState cached = cachedOverworldState;
            return cached != null ? cached : new CasaJoseTorresWorldState();
        }
        PersistentStateManager manager = overworld.getPersistentStateManager();
        CasaJoseTorresWorldState state = manager.getOrCreate(TYPE, STATE_KEY);
        cachedOverworldState = state;
        return state;
    }

    public static void markChunkUpgradedSafe(ServerWorld overworld, int chunkX, int chunkZ) {
        if (overworld == null) {
            return;
        }
        if (overworld.getServer() != null && !overworld.getServer().isOnThread()) {
            CasaJoseTorresWorldState cached = cachedOverworldState;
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
