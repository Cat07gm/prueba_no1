package pruebano1.modid.world;

import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.PersistentState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Gestión de estado y lógica del sistema. */
public class DrafteaCasinoWorldState extends PersistentState {

    public static final String STATE_ID = "prueba_no1_draftea_casino";

    public static final int PROTECTED_MIN_DX = -48;
    public static final int PROTECTED_MAX_DX = 48;
    public static final int PROTECTED_MIN_DZ = -38;
    public static final int PROTECTED_MAX_DZ = 42;
    public static final int PROTECTED_MIN_REL_Y = -8;
    public static final int PROTECTED_MAX_REL_Y = 44;

    public static final int CURRENT_NPC_LAYOUT_VERSION = 3;
    public static final int CURRENT_STRUCTURE_REPAIR_VERSION = 1;

    public static final Type<DrafteaCasinoWorldState> TYPE = new Type<>(
            DrafteaCasinoWorldState::new,
            DrafteaCasinoWorldState::fromNbt,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );

    private boolean initialized;
    private boolean placed;
    private boolean npcsSpawned;
    private int npcLayoutVersion;
    private boolean waystonePlaced;
    private boolean roulettePlaced;
    private int structureRepairVersion;
    private int arrivalCleanupVersion;
    private int startChunkX;
    private int startChunkZ;
    private int baseY;
    private final Map<UUID, Integer> playerBets = new HashMap<>();
    private final Map<UUID, Integer> playerLosses = new HashMap<>();

    public DrafteaCasinoWorldState() {
    }

    public static DrafteaCasinoWorldState get(MinecraftServer server) {
        return get(server.getOverworld());
    }

    public static DrafteaCasinoWorldState get(ServerWorld overworld) {
        return overworld.getPersistentStateManager().getOrCreate(TYPE, STATE_ID);
    }

    public static DrafteaCasinoWorldState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        DrafteaCasinoWorldState state = new DrafteaCasinoWorldState();
        state.initialized = nbt.getBoolean("Initialized");
        state.placed = nbt.getBoolean("Placed");
        state.npcsSpawned = nbt.getBoolean("NpcsSpawned");
        state.npcLayoutVersion = nbt.getInt("NpcLayoutVersion");
        state.waystonePlaced = nbt.getBoolean("WaystonePlaced");
        state.roulettePlaced = nbt.getBoolean("RoulettePlaced");
        state.structureRepairVersion = nbt.getInt("StructureRepairVersion");
        state.arrivalCleanupVersion = nbt.getInt("ArrivalCleanupVersion");
        state.startChunkX = nbt.getInt("StartChunkX");
        state.startChunkZ = nbt.getInt("StartChunkZ");
        state.baseY = nbt.getInt("BaseY");
        readIntMap(nbt, "PlayerBets", state.playerBets);
        readIntMap(nbt, "PlayerLosses", state.playerLosses);
        return state;
    }

    private static void readIntMap(NbtCompound nbt, String key, Map<UUID, Integer> out) {
        if (!nbt.contains(key, NbtElement.COMPOUND_TYPE)) {
            return;
        }
        NbtCompound compound = nbt.getCompound(key);
        for (String k : compound.getKeys()) {
            try {
                out.put(UUID.fromString(k), compound.getInt(k));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    private static NbtCompound writeIntMap(Map<UUID, Integer> in) {
        NbtCompound compound = new NbtCompound();
        for (Map.Entry<UUID, Integer> entry : in.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null && entry.getValue() > 0) {
                compound.putInt(entry.getKey().toString(), entry.getValue());
            }
        }
        return compound;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        nbt.putBoolean("Initialized", this.initialized);
        nbt.putBoolean("Placed", this.placed);
        nbt.putBoolean("NpcsSpawned", this.npcsSpawned);
        nbt.putInt("NpcLayoutVersion", this.npcLayoutVersion);
        nbt.putBoolean("WaystonePlaced", this.waystonePlaced);
        nbt.putBoolean("RoulettePlaced", this.roulettePlaced);
        nbt.putInt("StructureRepairVersion", this.structureRepairVersion);
        nbt.putInt("ArrivalCleanupVersion", this.arrivalCleanupVersion);
        nbt.putInt("StartChunkX", this.startChunkX);
        nbt.putInt("StartChunkZ", this.startChunkZ);
        nbt.putInt("BaseY", this.baseY);
        nbt.put("PlayerBets", writeIntMap(this.playerBets));
        nbt.put("PlayerLosses", writeIntMap(this.playerLosses));
        return nbt;
    }

    public int incrementPlayerBets(UUID uuid) {
        if (uuid == null) {
            return 0;
        }
        int next = this.playerBets.getOrDefault(uuid, 0) + 1;
        this.playerBets.put(uuid, next);
        this.markDirty();
        return next;
    }

    public int incrementPlayerLosses(UUID uuid) {
        if (uuid == null) {
            return 0;
        }
        int next = this.playerLosses.getOrDefault(uuid, 0) + 1;
        this.playerLosses.put(uuid, next);
        this.markDirty();
        return next;
    }

    public int getPlayerBets(UUID uuid) {
        return uuid != null ? this.playerBets.getOrDefault(uuid, 0) : 0;
    }

    public int getPlayerLosses(UUID uuid) {
        return uuid != null ? this.playerLosses.getOrDefault(uuid, 0) : 0;
    }

    public boolean isInitialized() {
        return initialized;
    }

    public boolean isPlaced() {
        return placed;
    }

    public boolean areNpcsSpawned() {
        return npcsSpawned;
    }

    public int getNpcLayoutVersion() {
        return npcLayoutVersion;
    }

    public void markNpcsSpawned() {
        markNpcsSpawned(CURRENT_NPC_LAYOUT_VERSION);
    }

    public void markNpcsSpawned(int layoutVersion) {
        this.npcsSpawned = true;
        this.npcLayoutVersion = layoutVersion;
        this.markDirty();
    }

    public boolean isWaystonePlaced() {
        return waystonePlaced;
    }

    public void markWaystonePlaced() {
        this.waystonePlaced = true;
        this.markDirty();
    }

    public boolean isRoulettePlaced() {
        return roulettePlaced;
    }

    public void markRoulettePlaced() {
        this.roulettePlaced = true;
        this.markDirty();
    }

    public int getStructureRepairVersion() {
        return structureRepairVersion;
    }

    public void markStructureRepaired(int version) {
        this.structureRepairVersion = version;
        this.markDirty();
    }

    public int getArrivalCleanupVersion() {
        return arrivalCleanupVersion;
    }

    public void markArrivalCleaned(int version) {
        this.arrivalCleanupVersion = version;
        this.markDirty();
    }

    public int getStartChunkX() {
        return startChunkX;
    }

    public int getStartChunkZ() {
        return startChunkZ;
    }

    public int getBaseY() {
        return baseY;
    }

    public int getCenterX() {
        return new ChunkPos(startChunkX, startChunkZ).getCenterX();
    }

    public int getCenterZ() {
        return new ChunkPos(startChunkX, startChunkZ).getCenterZ();
    }

    public void setAnchor(int startChunkX, int baseY, int startChunkZ) {
        this.initialized = true;
        this.startChunkX = startChunkX;
        this.baseY = baseY;
        this.startChunkZ = startChunkZ;
        this.markDirty();
    }

    public void markPlaced() {
        this.placed = true;
        this.markDirty();
    }

    public BlockBox getProtectedBox() {
        return computeProtectedBox(getCenterX(), baseY, getCenterZ());
    }

    public static BlockBox computeProtectedBox(int centerX, int baseY, int centerZ) {
        return new BlockBox(
                centerX + PROTECTED_MIN_DX,
                baseY + PROTECTED_MIN_REL_Y,
                centerZ + PROTECTED_MIN_DZ,
                centerX + PROTECTED_MAX_DX,
                baseY + PROTECTED_MAX_REL_Y,
                centerZ + PROTECTED_MAX_DZ
        );
    }

    public static boolean isInsideSafeZone(int centerX, int baseY, int centerZ, BlockPos pos) {
        int dx = pos.getX() - centerX;
        int dy = pos.getY() - baseY;
        int dz = pos.getZ() - centerZ;

        if (dy < -1 || dy > 36) {
            return false;
        }
        // Edificio completo (salón principal, alas y mezzanine VIP)
        if (dx >= -36 && dx <= 36 && dz >= -31 && dz <= 24) {
            return true;
        }
        // Vestíbulo / marquesina frontal de entrada
        return dx >= -12 && dx <= 12 && dz >= 24 && dz <= 28 && dy <= 8;
    }
}
