package pruebano1.modid.world;

import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Estado persistente por jugador para contadores de logros vanilla (Mazis, bases, inteligencia, diarias). */
public class ModAdvancementState extends PersistentState {

    public static final String STATE_ID = "prueba_no1_advancement_state";

    public static final Type<ModAdvancementState> TYPE = new Type<>(
            ModAdvancementState::new,
            ModAdvancementState::fromNbt,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );

    private final Map<UUID, Integer> maziKills = new HashMap<>();
    private final Map<UUID, Integer> maziBaseMask = new HashMap<>();
    private final Map<UUID, Integer> maziIntelMask = new HashMap<>();
    private final Map<UUID, Integer> evokerKills = new HashMap<>();
    private final Map<UUID, Integer> dailyMissionsClaimed = new HashMap<>();

    public ModAdvancementState() {
    }

    public static ModAdvancementState get(MinecraftServer server) {
        return get(server.getOverworld());
    }

    public static ModAdvancementState get(ServerWorld overworld) {
        return overworld.getPersistentStateManager().getOrCreate(TYPE, STATE_ID);
    }

    public static ModAdvancementState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        ModAdvancementState state = new ModAdvancementState();
        readIntMap(nbt, "MaziKills", state.maziKills);
        readIntMap(nbt, "MaziBaseMask", state.maziBaseMask);
        readIntMap(nbt, "MaziIntelMask", state.maziIntelMask);
        readIntMap(nbt, "EvokerKills", state.evokerKills);
        readIntMap(nbt, "DailyMissionsClaimed", state.dailyMissionsClaimed);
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
    public synchronized NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        nbt.put("MaziKills", writeIntMap(this.maziKills));
        nbt.put("MaziBaseMask", writeIntMap(this.maziBaseMask));
        nbt.put("MaziIntelMask", writeIntMap(this.maziIntelMask));
        nbt.put("EvokerKills", writeIntMap(this.evokerKills));
        nbt.put("DailyMissionsClaimed", writeIntMap(this.dailyMissionsClaimed));
        return nbt;
    }

    public synchronized int incrementMaziKills(UUID uuid) {
        if (uuid == null) {
            return 0;
        }
        int next = this.maziKills.getOrDefault(uuid, 0) + 1;
        this.maziKills.put(uuid, next);
        this.markDirty();
        return next;
    }

    public synchronized int getMaziKills(UUID uuid) {
        return uuid != null ? this.maziKills.getOrDefault(uuid, 0) : 0;
    }

    public synchronized int recordMaziBaseVariant(UUID uuid, int variant) {
        if (uuid == null || variant < 0 || variant > 3) {
            return 0;
        }
        int prev = this.maziBaseMask.getOrDefault(uuid, 0);
        int next = prev | (1 << variant);
        if (next != prev) {
            this.maziBaseMask.put(uuid, next);
            this.markDirty();
        }
        return next;
    }

    public synchronized int getMaziBaseMask(UUID uuid) {
        return uuid != null ? this.maziBaseMask.getOrDefault(uuid, 0) : 0;
    }

    public synchronized int recordMaziIntelBit(UUID uuid, int bitMask) {
        if (uuid == null || bitMask == 0) {
            return 0;
        }
        int prev = this.maziIntelMask.getOrDefault(uuid, 0);
        int next = prev | bitMask;
        if (next != prev) {
            this.maziIntelMask.put(uuid, next);
            this.markDirty();
        }
        return next;
    }

    public synchronized int getMaziIntelMask(UUID uuid) {
        return uuid != null ? this.maziIntelMask.getOrDefault(uuid, 0) : 0;
    }

    public synchronized int incrementEvokerKills(UUID uuid) {
        if (uuid == null) {
            return 0;
        }
        int next = this.evokerKills.getOrDefault(uuid, 0) + 1;
        this.evokerKills.put(uuid, next);
        this.markDirty();
        return next;
    }

    public synchronized int getEvokerKills(UUID uuid) {
        return uuid != null ? this.evokerKills.getOrDefault(uuid, 0) : 0;
    }

    public synchronized int incrementDailyClaimed(UUID uuid) {
        if (uuid == null) {
            return 0;
        }
        int next = this.dailyMissionsClaimed.getOrDefault(uuid, 0) + 1;
        this.dailyMissionsClaimed.put(uuid, next);
        this.markDirty();
        return next;
    }

    public synchronized int getDailyClaimed(UUID uuid) {
        return uuid != null ? this.dailyMissionsClaimed.getOrDefault(uuid, 0) : 0;
    }
}
