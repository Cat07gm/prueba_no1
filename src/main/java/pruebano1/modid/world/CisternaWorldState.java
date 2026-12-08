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

public class CisternaWorldState extends PersistentState {

    public static final int CURRENT_LAYOUT_VERSION = 6;
    private static final String STATE_KEY = Prueba_no1.MOD_ID + "_cisterna";
    private static volatile CisternaWorldState cachedOverworldState = null;

    private volatile boolean initialized = false;
    private volatile int startChunkX = 0;
    private volatile int baseY = 72;
    private volatile int startChunkZ = 0;
    private volatile int layoutVersion = 0;
    private volatile boolean hatchRevealed = false;
    private volatile boolean hatchOpened = false;
    private volatile boolean phase2Darkness = false;
    private volatile boolean ninaSummoned = false;
    private volatile boolean forestHordesCompleted = false;
    private volatile int spiralHordeTiersMask = 0;
    private volatile boolean allRadiusChunksUpgraded = false;
    private final Set<Long> upgradedChunks = ConcurrentHashMap.newKeySet();
    private final Set<Long> stockedChests = ConcurrentHashMap.newKeySet();

    public static final Type<CisternaWorldState> TYPE = new Type<>(
            CisternaWorldState::new,
            CisternaWorldState::fromNbt,
            null
    );

    public CisternaWorldState() {
    }

    public static void clearCache() {
        cachedOverworldState = null;
    }

    @Nullable
    public static CisternaWorldState peekCached() {
        return cachedOverworldState;
    }

    public static CisternaWorldState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        CisternaWorldState state = new CisternaWorldState();
        state.initialized = nbt.getBoolean("Initialized");
        state.startChunkX = nbt.getInt("StartChunkX");
        state.baseY = nbt.getInt("BaseY");
        state.startChunkZ = nbt.getInt("StartChunkZ");
        state.hatchRevealed = nbt.getBoolean("HatchRevealed");
        state.hatchOpened = nbt.getBoolean("HatchOpened");
        state.phase2Darkness = nbt.getBoolean("Phase2Darkness");
        state.ninaSummoned = nbt.contains("NinaSummoned")
                ? nbt.getBoolean("NinaSummoned")
                : state.hatchRevealed;
        state.forestHordesCompleted = nbt.getBoolean("ForestHordesCompleted");
        state.spiralHordeTiersMask = nbt.getInt("SpiralHordeTiersMask");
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
        nbt.putInt("LayoutVersion", this.layoutVersion);
        nbt.putBoolean("HatchRevealed", this.hatchRevealed);
        nbt.putBoolean("HatchOpened", this.hatchOpened);
        nbt.putBoolean("Phase2Darkness", this.phase2Darkness);
        nbt.putBoolean("NinaSummoned", this.ninaSummoned);
        nbt.putBoolean("ForestHordesCompleted", this.forestHordesCompleted);
        nbt.putInt("SpiralHordeTiersMask", this.spiralHordeTiersMask);
        nbt.putLongArray("StockedChests", this.stockedChests.stream().mapToLong(Long::longValue).toArray());
        long[] arr = this.upgradedChunks.stream().mapToLong(Long::longValue).toArray();
        nbt.putLongArray("UpgradedChunks", arr);
        return nbt;
    }

    public static CisternaWorldState get(ServerWorld overworld) {
        if (overworld.getServer() != null && !overworld.getServer().isOnThread()) {
            CisternaWorldState cached = cachedOverworldState;
            return cached != null ? cached : new CisternaWorldState();
        }
        PersistentStateManager manager = overworld.getPersistentStateManager();
        CisternaWorldState state = manager.getOrCreate(TYPE, STATE_KEY);
        cachedOverworldState = state;
        return state;
    }

    public static void markChunkUpgradedSafe(ServerWorld overworld, int chunkX, int chunkZ) {
        if (overworld == null) {
            return;
        }
        if (overworld.getServer() != null && !overworld.getServer().isOnThread()) {
            CisternaWorldState cached = cachedOverworldState;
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

    public boolean isHatchRevealed() {
        return this.hatchRevealed;
    }

    public boolean isHatchOpened() {
        return this.hatchOpened;
    }

    public boolean isPhase2Darkness() {
        return this.phase2Darkness;
    }

    public boolean isNinaSummoned() {
        return this.ninaSummoned;
    }

    public void setNinaSummoned(boolean summoned) {
        if (this.ninaSummoned != summoned) {
            this.ninaSummoned = summoned;
            this.markDirty();
        }
    }

    public void setHatchRevealed(boolean revealed) {
        if (this.hatchRevealed != revealed) {
            this.hatchRevealed = revealed;
            this.markDirty();
        }
    }

    public void setHatchOpened(boolean opened) {
        if (this.hatchOpened != opened) {
            this.hatchOpened = opened;
            this.markDirty();
        }
    }

    public void setPhase2Darkness(boolean darkness) {
        if (this.phase2Darkness != darkness) {
            this.phase2Darkness = darkness;
            this.markDirty();
        }
    }

    public boolean areForestHordesCompleted() {
        return this.forestHordesCompleted;
    }

    public void setForestHordesCompleted(boolean completed) {
        if (this.forestHordesCompleted != completed) {
            this.forestHordesCompleted = completed;
            this.markDirty();
        }
    }

    public boolean isSpiralHordeTierTriggered(int tier) {
        return tier >= 0 && tier < 31 && (this.spiralHordeTiersMask & (1 << tier)) != 0;
    }

    public boolean markSpiralHordeTierTriggered(int tier) {
        if (tier < 0 || tier >= 31) {
            return false;
        }
        int bit = 1 << tier;
        if ((this.spiralHordeTiersMask & bit) == 0) {
            this.spiralHordeTiersMask |= bit;
            this.markDirty();
            return true;
        }
        return false;
    }

    public void resetSpiralHordeTiers() {
        if (this.spiralHordeTiersMask != 0) {
            this.spiralHordeTiersMask = 0;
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
