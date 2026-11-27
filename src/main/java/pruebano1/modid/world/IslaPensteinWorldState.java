package pruebano1.modid.world;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;
import pruebano1.modid.Prueba_no1;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Estado persistente por mundo para el saneamiento de chunks de la Isla Penstein
 * en mundos guardados (limpieza de arena flotante, algas huérfanas y entidades acumuladas).
 */
public class IslaPensteinWorldState extends PersistentState {

    public static final int CURRENT_LAYOUT_VERSION = 2;
    private static final String STATE_KEY = Prueba_no1.MOD_ID + "_isla_penstein";
    private static volatile IslaPensteinWorldState cachedOverworldState = null;

    private volatile int layoutVersion = CURRENT_LAYOUT_VERSION;
    private final Set<Long> sanitizedChunks = ConcurrentHashMap.newKeySet();

    public static final Type<IslaPensteinWorldState> TYPE = new Type<>(
            IslaPensteinWorldState::new,
            IslaPensteinWorldState::fromNbt,
            null
    );

    public IslaPensteinWorldState() {
    }

    public static void clearCache() {
        cachedOverworldState = null;
    }

    public static IslaPensteinWorldState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        IslaPensteinWorldState state = new IslaPensteinWorldState();
        int loadedVersion = nbt.getInt("LayoutVersion");
        if (loadedVersion >= CURRENT_LAYOUT_VERSION && nbt.contains("SanitizedChunks")) {
            state.layoutVersion = loadedVersion;
            for (long packed : nbt.getLongArray("SanitizedChunks")) {
                state.sanitizedChunks.add(packed);
            }
        } else {
            state.layoutVersion = CURRENT_LAYOUT_VERSION;
            state.sanitizedChunks.clear();
        }
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        nbt.putInt("LayoutVersion", this.layoutVersion);
        long[] arr = this.sanitizedChunks.stream().mapToLong(Long::longValue).toArray();
        nbt.putLongArray("SanitizedChunks", arr);
        return nbt;
    }

    public static IslaPensteinWorldState get(ServerWorld overworld) {
        ServerWorld target = (overworld.getServer() != null && overworld.getServer().getOverworld() != null)
                ? overworld.getServer().getOverworld()
                : overworld;
        if (target.getServer() != null && !target.getServer().isOnThread()) {
            IslaPensteinWorldState cached = cachedOverworldState;
            return cached != null ? cached : new IslaPensteinWorldState();
        }
        PersistentStateManager manager = target.getPersistentStateManager();
        IslaPensteinWorldState state = manager.getOrCreate(TYPE, STATE_KEY);
        cachedOverworldState = state;
        return state;
    }

    public static void markChunkSanitizedSafe(ServerWorld overworld, int chunkX, int chunkZ) {
        if (overworld == null) {
            return;
        }
        if (overworld.getServer() != null && !overworld.getServer().isOnThread()) {
            IslaPensteinWorldState cached = cachedOverworldState;
            if (cached != null) {
                cached.layoutVersion = CURRENT_LAYOUT_VERSION;
                cached.sanitizedChunks.add(packChunkPos(chunkX, chunkZ));
            }
            overworld.getServer().execute(() -> get(overworld).markChunkSanitized(chunkX, chunkZ));
            return;
        }
        get(overworld).markChunkSanitized(chunkX, chunkZ);
    }

    public boolean isChunkSanitized(int chunkX, int chunkZ) {
        return this.layoutVersion >= CURRENT_LAYOUT_VERSION
                && this.sanitizedChunks.contains(packChunkPos(chunkX, chunkZ));
    }

    public void markChunkSanitized(int chunkX, int chunkZ) {
        this.layoutVersion = CURRENT_LAYOUT_VERSION;
        if (this.sanitizedChunks.add(packChunkPos(chunkX, chunkZ))) {
            this.markDirty();
        }
    }

    public void resetSanitizedChunks() {
        this.layoutVersion = CURRENT_LAYOUT_VERSION;
        this.sanitizedChunks.clear();
        this.markDirty();
    }

    private static long packChunkPos(int chunkX, int chunkZ) {
        return ((long) chunkX & 0xFFFFFFFFL) | (((long) chunkZ & 0xFFFFFFFFL) << 32);
    }
}
