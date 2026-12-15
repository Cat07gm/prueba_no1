package pruebano1.modid.world;

import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Persistencia por jugador del escudo anti-Creeper (Ninguno, Azul 1 uso, Dorado 10 usos). */
public class CreeperShieldState extends PersistentState {

    public static final String STATE_ID = "prueba_no1_creeper_shield";

    public static final int TIER_NONE = 0;
    public static final int TIER_BLUE = 1;
    public static final int TIER_GOLD = 2;

    public static final int BLUE_MAX_CHARGES = 1;
    public static final int GOLD_MAX_CHARGES = 10;

    public record Entry(int tier, int charges) {
        public static final Entry EMPTY = new Entry(TIER_NONE, 0);
    }

    public static final PersistentState.Type<CreeperShieldState> TYPE = new PersistentState.Type<>(
            CreeperShieldState::new,
            CreeperShieldState::fromNbt,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );

    private final Map<UUID, Entry> shields = new HashMap<>();

    public CreeperShieldState() {
    }

    public static CreeperShieldState get(MinecraftServer server) {
        ServerWorld overworld = server.getOverworld();
        return overworld.getPersistentStateManager().getOrCreate(TYPE, STATE_ID);
    }

    public Entry getShield(UUID playerUuid) {
        if (playerUuid == null) {
            return Entry.EMPTY;
        }
        return this.shields.getOrDefault(playerUuid, Entry.EMPTY);
    }

    public void setShield(UUID playerUuid, int tier, int charges) {
        if (playerUuid == null) {
            return;
        }
        int clampedCharges;
        int safeTier;
        if (tier == TIER_GOLD && charges > 0) {
            safeTier = TIER_GOLD;
            clampedCharges = Math.min(GOLD_MAX_CHARGES, charges);
        } else if (tier == TIER_BLUE && charges > 0) {
            safeTier = TIER_BLUE;
            clampedCharges = Math.min(BLUE_MAX_CHARGES, charges);
        } else {
            safeTier = TIER_NONE;
            clampedCharges = 0;
        }
        if (safeTier == TIER_NONE || clampedCharges <= 0) {
            if (this.shields.remove(playerUuid) != null) {
                this.markDirty();
            }
            return;
        }
        Entry next = new Entry(safeTier, clampedCharges);
        Entry prev = this.shields.put(playerUuid, next);
        if (!next.equals(prev)) {
            this.markDirty();
        }
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        NbtList list = new NbtList();
        for (Map.Entry<UUID, Entry> entry : this.shields.entrySet()) {
            Entry value = entry.getValue();
            if (value == null || value.charges() <= 0 || value.tier() == TIER_NONE) {
                continue;
            }
            NbtCompound tag = new NbtCompound();
            tag.putUuid("Uuid", entry.getKey());
            tag.putInt("Tier", value.tier());
            tag.putInt("Charges", value.charges());
            list.add(tag);
        }
        nbt.put("Players", list);
        return nbt;
    }

    private static CreeperShieldState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        CreeperShieldState state = new CreeperShieldState();
        if (nbt.contains("Players", NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList("Players", NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound tag = list.getCompound(i);
                if (!tag.containsUuid("Uuid")) {
                    continue;
                }
                UUID uuid = tag.getUuid("Uuid");
                int tier = tag.getInt("Tier");
                int charges = tag.getInt("Charges");
                state.setShield(uuid, tier, charges);
            }
        }
        return state;
    }
}
