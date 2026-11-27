package pruebano1.modid.world;

import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Estado persistente del Overworld para la torre del Lobby principal: dónde quedó,
 * si ya se terminó de colocar, seguimiento del Pibble único y estado de mundos previos.
 */
public class LobbyTowerWorldState extends PersistentState {

    public static final String STATE_ID = "prueba_no1_lobby_tower";
    public static final int CURRENT_DEATH_MURAL_VERSION = 2;

    public static final Type<LobbyTowerWorldState> TYPE = new Type<>(
            LobbyTowerWorldState::new,
            LobbyTowerWorldState::fromNbt,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );

    private boolean initialized;
    private boolean placed;
    private boolean disabled;
    private int chunkX;
    private int chunkZ;
    private int baseY;

    private boolean pibbleSpawned;
    private boolean deathMuralPlaced;
    private int deathMuralVersion = 0;
    @Nullable
    private UUID pibbleUuid;
    private String pibbleDim = "minecraft:overworld";
    private int pibbleChunkX;
    private int pibbleChunkZ;
    @Nullable
    private UUID pibbleFollowingUuid;

    private boolean valiiSpawned;
    private boolean valiiPendingRespawn;
    @Nullable
    private UUID valiiUuid;
    private String valiiDim = "minecraft:overworld";
    private int valiiChunkX;
    private int valiiChunkZ;
    @Nullable
    private UUID valiiFollowingUuid;

    private final Set<UUID> introReadPlayers = new HashSet<>();

    public static LobbyTowerWorldState get(ServerWorld overworld) {
        return overworld.getPersistentStateManager().getOrCreate(TYPE, STATE_ID);
    }

    public static LobbyTowerWorldState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        LobbyTowerWorldState state = new LobbyTowerWorldState();
        state.initialized = nbt.getBoolean("Initialized");
        state.placed = nbt.getBoolean("Placed");
        state.disabled = nbt.getBoolean("Disabled");
        state.chunkX = nbt.getInt("ChunkX");
        state.chunkZ = nbt.getInt("ChunkZ");
        state.baseY = nbt.getInt("BaseY");

        state.pibbleSpawned = nbt.getBoolean("PibbleSpawned");
        state.deathMuralPlaced = nbt.getBoolean("DeathMuralPlaced");
        if (nbt.contains("DeathMuralVersion", NbtElement.INT_TYPE)) {
            state.deathMuralVersion = nbt.getInt("DeathMuralVersion");
        } else {
            state.deathMuralVersion = state.deathMuralPlaced ? 1 : 0;
        }
        if (nbt.containsUuid("PibbleUuid")) {
            state.pibbleUuid = nbt.getUuid("PibbleUuid");
        }
        if (nbt.contains("PibbleDim", NbtElement.STRING_TYPE)) {
            state.pibbleDim = nbt.getString("PibbleDim");
        }
        state.pibbleChunkX = nbt.getInt("PibbleChunkX");
        state.pibbleChunkZ = nbt.getInt("PibbleChunkZ");
        if (nbt.containsUuid("PibbleFollowingUuid")) {
            state.pibbleFollowingUuid = nbt.getUuid("PibbleFollowingUuid");
        }
        state.valiiSpawned = nbt.getBoolean("ValiiSpawned");
        state.valiiPendingRespawn = nbt.getBoolean("ValiiPendingRespawn");
        if (nbt.containsUuid("ValiiUuid")) {
            state.valiiUuid = nbt.getUuid("ValiiUuid");
        }
        if (nbt.contains("ValiiDim", NbtElement.STRING_TYPE)) {
            state.valiiDim = nbt.getString("ValiiDim");
        }
        state.valiiChunkX = nbt.getInt("ValiiChunkX");
        state.valiiChunkZ = nbt.getInt("ValiiChunkZ");
        if (nbt.containsUuid("ValiiFollowingUuid")) {
            state.valiiFollowingUuid = nbt.getUuid("ValiiFollowingUuid");
        }
        if (nbt.contains("IntroReadPlayers", NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList("IntroReadPlayers", NbtElement.STRING_TYPE);
            for (int i = 0; i < list.size(); i++) {
                try {
                    state.introReadPlayers.add(UUID.fromString(list.getString(i)));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        nbt.putBoolean("Initialized", initialized);
        nbt.putBoolean("Placed", placed);
        nbt.putBoolean("Disabled", disabled);
        nbt.putInt("ChunkX", chunkX);
        nbt.putInt("ChunkZ", chunkZ);
        nbt.putInt("BaseY", baseY);

        nbt.putBoolean("PibbleSpawned", pibbleSpawned);
        nbt.putBoolean("DeathMuralPlaced", deathMuralPlaced);
        nbt.putInt("DeathMuralVersion", deathMuralVersion);
        if (pibbleUuid != null) {
            nbt.putUuid("PibbleUuid", pibbleUuid);
        }
        nbt.putString("PibbleDim", pibbleDim != null ? pibbleDim : "minecraft:overworld");
        nbt.putInt("PibbleChunkX", pibbleChunkX);
        nbt.putInt("PibbleChunkZ", pibbleChunkZ);
        if (pibbleFollowingUuid != null) {
            nbt.putUuid("PibbleFollowingUuid", pibbleFollowingUuid);
        }
        nbt.putBoolean("ValiiSpawned", valiiSpawned);
        nbt.putBoolean("ValiiPendingRespawn", valiiPendingRespawn);
        if (valiiUuid != null) {
            nbt.putUuid("ValiiUuid", valiiUuid);
        }
        nbt.putString("ValiiDim", valiiDim != null ? valiiDim : "minecraft:overworld");
        nbt.putInt("ValiiChunkX", valiiChunkX);
        nbt.putInt("ValiiChunkZ", valiiChunkZ);
        if (valiiFollowingUuid != null) {
            nbt.putUuid("ValiiFollowingUuid", valiiFollowingUuid);
        }
        NbtList list = new NbtList();
        for (UUID id : introReadPlayers) {
            list.add(NbtString.of(id.toString()));
        }
        nbt.put("IntroReadPlayers", list);
        return nbt;
    }

    public boolean isInitialized() {
        return initialized;
    }

    public boolean isPlaced() {
        return placed;
    }

    public boolean isDisabled() {
        return disabled;
    }

    public int getChunkX() {
        return chunkX;
    }

    public int getChunkZ() {
        return chunkZ;
    }

    public int getBaseY() {
        return baseY;
    }

    public void setAnchor(int chunkX, int baseY, int chunkZ) {
        this.initialized = true;
        this.disabled = false;
        this.chunkX = chunkX;
        this.baseY = baseY;
        this.chunkZ = chunkZ;
        this.markDirty();
    }

    public void markPlaced() {
        this.placed = true;
        this.markDirty();
    }

    public void setDisabled(boolean disabled) {
        this.disabled = disabled;
        this.markDirty();
    }

    public boolean isPibbleSpawned() {
        return pibbleSpawned;
    }

    public boolean isDeathMuralPlaced() {
        return deathMuralPlaced;
    }

    public int getDeathMuralVersion() {
        return deathMuralVersion;
    }

    public void markDeathMuralPlaced() {
        markDeathMuralPlaced(CURRENT_DEATH_MURAL_VERSION);
    }

    public void markDeathMuralPlaced(int version) {
        this.deathMuralPlaced = true;
        this.deathMuralVersion = version;
        this.markDirty();
    }

    @Nullable
    public UUID getPibbleUuid() {
        return pibbleUuid;
    }

    public String getPibbleDim() {
        return pibbleDim;
    }

    public int getPibbleChunkX() {
        return pibbleChunkX;
    }

    public int getPibbleChunkZ() {
        return pibbleChunkZ;
    }

    @Nullable
    public UUID getPibbleFollowingUuid() {
        return pibbleFollowingUuid;
    }

    public void setPibbleLocation(UUID uuid, String dim, int chunkX, int chunkZ) {
        this.pibbleSpawned = true;
        this.pibbleUuid = uuid;
        this.pibbleDim = dim;
        this.pibbleChunkX = chunkX;
        this.pibbleChunkZ = chunkZ;
        this.markDirty();
    }

    public void setPibbleFollowingUuid(@Nullable UUID uuid) {
        this.pibbleFollowingUuid = uuid;
        this.markDirty();
    }

    public boolean hasReadIntro(UUID playerUuid) {
        return introReadPlayers.contains(playerUuid);
    }

    public void markIntroRead(UUID playerUuid) {
        if (introReadPlayers.add(playerUuid)) {
            this.markDirty();
        }
    }

    public boolean isValiiSpawned() {
        return valiiSpawned;
    }

    public boolean isValiiPendingRespawn() {
        return valiiPendingRespawn;
    }

    @Nullable
    public UUID getValiiUuid() {
        return valiiUuid;
    }

    public String getValiiDim() {
        return valiiDim;
    }

    public int getValiiChunkX() {
        return valiiChunkX;
    }

    public int getValiiChunkZ() {
        return valiiChunkZ;
    }

    @Nullable
    public UUID getValiiFollowingUuid() {
        return valiiFollowingUuid;
    }

    public void setValiiLocation(UUID uuid, String dim, int chunkX, int chunkZ) {
        this.valiiSpawned = true;
        this.valiiPendingRespawn = false;
        this.valiiUuid = uuid;
        this.valiiDim = dim;
        this.valiiChunkX = chunkX;
        this.valiiChunkZ = chunkZ;
        this.markDirty();
    }

    public void setValiiFollowingUuid(@Nullable UUID uuid) {
        this.valiiFollowingUuid = uuid;
        this.markDirty();
    }

    public void markValiiDeadForRespawn() {
        this.valiiSpawned = false;
        this.valiiPendingRespawn = true;
        this.valiiUuid = null;
        this.valiiFollowingUuid = null;
        this.markDirty();
    }
}
