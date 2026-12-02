package pruebano1.modid.world;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Gestión de estado y lógica del sistema. */
public class AllyProgressionState extends PersistentState {

    private static final String STATE_KEY = Prueba_no1.MOD_ID + "_ally_progression";
    public static final int MAX_LEVEL = 5;

    public static final class RescueMissionRecord {
        public final UUID playerUuid;
        public final String allyKey;
        public final String deathDimId;
        public final double deathX;
        public final double deathY;
        public final double deathZ;
        public final List<ItemStack> lootStacks = new ArrayList<>();
        public int phase = 0;
        public int timerTicks = 0;
        public boolean pendingGroundScan = false;

        public RescueMissionRecord(UUID playerUuid, String allyKey, String deathDimId,
                                   double deathX, double deathY, double deathZ,
                                   List<ItemStack> lootStacks) {
            this.playerUuid = playerUuid;
            this.allyKey = allyKey;
            this.deathDimId = deathDimId == null ? "minecraft:overworld" : deathDimId;
            this.deathX = deathX;
            this.deathY = deathY;
            this.deathZ = deathZ;
            if (lootStacks != null) {
                for (ItemStack s : lootStacks) {
                    if (s != null && !s.isEmpty()) {
                        this.lootStacks.add(s.copy());
                    }
                }
            }
        }

        private NbtCompound toNbt(RegistryWrapper.WrapperLookup registries) {
            NbtCompound tag = new NbtCompound();
            tag.putUuid("PlayerUuid", this.playerUuid);
            tag.putString("AllyKey", this.allyKey);
            tag.putString("DeathDim", this.deathDimId);
            tag.putDouble("DeathX", this.deathX);
            tag.putDouble("DeathY", this.deathY);
            tag.putDouble("DeathZ", this.deathZ);
            tag.putInt("Phase", this.phase);
            tag.putInt("TimerTicks", this.timerTicks);
            tag.putBoolean("PendingGroundScan", this.pendingGroundScan);
            NbtList list = new NbtList();
            for (ItemStack s : this.lootStacks) {
                if (s != null && !s.isEmpty()) {
                    list.add(s.toNbt(registries));
                }
            }
            tag.put("Loot", list);
            return tag;
        }

        @Nullable
        private static RescueMissionRecord fromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registries) {
            if (!tag.containsUuid("PlayerUuid")) {
                return null;
            }
            UUID playerUuid = tag.getUuid("PlayerUuid");
            String allyKey = tag.getString("AllyKey");
            String dim = tag.getString("DeathDim");
            double dx = tag.getDouble("DeathX");
            double dy = tag.getDouble("DeathY");
            double dz = tag.getDouble("DeathZ");
            List<ItemStack> items = new ArrayList<>();
            if (tag.contains("Loot", NbtElement.LIST_TYPE)) {
                NbtList list = tag.getList("Loot", NbtElement.COMPOUND_TYPE);
                for (int i = 0; i < list.size(); i++) {
                    ItemStack st = ItemStack.fromNbtOrEmpty(registries, list.getCompound(i));
                    if (!st.isEmpty()) {
                        items.add(st);
                    }
                }
            }
            RescueMissionRecord rec = new RescueMissionRecord(playerUuid, allyKey, dim, dx, dy, dz, items);
            rec.phase = tag.getInt("Phase");
            rec.timerTicks = tag.getInt("TimerTicks");
            rec.pendingGroundScan = tag.getBoolean("PendingGroundScan");
            return rec;
        }
    }

    public static final Type<AllyProgressionState> TYPE = new Type<>(
            AllyProgressionState::new,
            AllyProgressionState::fromNbt,
            null
    );

    private final Map<UUID, Integer> playerDeathCounts = new HashMap<>();
    private final Map<String, Integer> allyLevels = new HashMap<>();
    private final Map<String, Integer> allyXp = new HashMap<>();
    private long pibbleRescueCooldownUntilTick = 0L;
    private long valiiRescueCooldownUntilTick = 0L;
    private final Map<UUID, Long> playerPibbleCooldownUntil = new HashMap<>();
    private final Map<UUID, Long> playerValiiCooldownUntil = new HashMap<>();
    private final List<RescueMissionRecord> rescueMissions = new ArrayList<>();

    public AllyProgressionState() {
    }

    public static AllyProgressionState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        AllyProgressionState state = new AllyProgressionState();
        if (nbt.contains("DeathCounts", NbtElement.COMPOUND_TYPE)) {
            NbtCompound dc = nbt.getCompound("DeathCounts");
            for (String key : dc.getKeys()) {
                try {
                    state.playerDeathCounts.put(UUID.fromString(key), Math.max(0, dc.getInt(key)));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        if (nbt.contains("AllyLevels", NbtElement.COMPOUND_TYPE)) {
            NbtCompound al = nbt.getCompound("AllyLevels");
            for (String key : al.getKeys()) {
                state.allyLevels.put(key, Math.max(1, Math.min(MAX_LEVEL, al.getInt(key))));
            }
        }
        if (nbt.contains("AllyXp", NbtElement.COMPOUND_TYPE)) {
            NbtCompound ax = nbt.getCompound("AllyXp");
            for (String key : ax.getKeys()) {
                state.allyXp.put(key, Math.max(0, ax.getInt(key)));
            }
        }
        state.pibbleRescueCooldownUntilTick = Math.max(0L, nbt.getLong("PibbleRescueCooldownUntil"));
        state.valiiRescueCooldownUntilTick = Math.max(0L, nbt.getLong("ValiiRescueCooldownUntil"));
        if (nbt.contains("PlayerPibbleCooldowns", NbtElement.COMPOUND_TYPE)) {
            NbtCompound pc = nbt.getCompound("PlayerPibbleCooldowns");
            for (String key : pc.getKeys()) {
                try {
                    state.playerPibbleCooldownUntil.put(UUID.fromString(key), Math.max(0L, pc.getLong(key)));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        if (nbt.contains("PlayerValiiCooldowns", NbtElement.COMPOUND_TYPE)) {
            NbtCompound vc = nbt.getCompound("PlayerValiiCooldowns");
            for (String key : vc.getKeys()) {
                try {
                    state.playerValiiCooldownUntil.put(UUID.fromString(key), Math.max(0L, vc.getLong(key)));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        if (nbt.contains("RescueMissions", NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList("RescueMissions", NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                RescueMissionRecord rec = RescueMissionRecord.fromNbt(list.getCompound(i), registries);
                if (rec != null && (!rec.lootStacks.isEmpty() || rec.pendingGroundScan)) {
                    state.rescueMissions.add(rec);
                }
            }
        }
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        NbtCompound dc = new NbtCompound();
        for (Map.Entry<UUID, Integer> e : this.playerDeathCounts.entrySet()) {
            dc.putInt(e.getKey().toString(), e.getValue());
        }
        nbt.put("DeathCounts", dc);

        NbtCompound al = new NbtCompound();
        for (Map.Entry<String, Integer> e : this.allyLevels.entrySet()) {
            al.putInt(e.getKey(), e.getValue());
        }
        nbt.put("AllyLevels", al);

        NbtCompound ax = new NbtCompound();
        for (Map.Entry<String, Integer> e : this.allyXp.entrySet()) {
            ax.putInt(e.getKey(), e.getValue());
        }
        nbt.put("AllyXp", ax);

        nbt.putLong("PibbleRescueCooldownUntil", this.pibbleRescueCooldownUntilTick);
        nbt.putLong("ValiiRescueCooldownUntil", this.valiiRescueCooldownUntilTick);

        NbtCompound ppc = new NbtCompound();
        for (Map.Entry<UUID, Long> e : this.playerPibbleCooldownUntil.entrySet()) {
            ppc.putLong(e.getKey().toString(), e.getValue());
        }
        nbt.put("PlayerPibbleCooldowns", ppc);

        NbtCompound pvc = new NbtCompound();
        for (Map.Entry<UUID, Long> e : this.playerValiiCooldownUntil.entrySet()) {
            pvc.putLong(e.getKey().toString(), e.getValue());
        }
        nbt.put("PlayerValiiCooldowns", pvc);

        NbtList list = new NbtList();
        for (RescueMissionRecord rec : this.rescueMissions) {
            list.add(rec.toNbt(registries));
        }
        nbt.put("RescueMissions", list);
        return nbt;
    }

    @Nullable
    public static AllyProgressionState get(@Nullable MinecraftServer server) {
        if (server == null) {
            return null;
        }
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return null;
        }
        PersistentStateManager manager = overworld.getPersistentStateManager();
        return manager.getOrCreate(TYPE, STATE_KEY);
    }

    public synchronized int getPlayerDeathCount(UUID uuid) {
        return this.playerDeathCounts.getOrDefault(uuid, 0);
    }

    public synchronized int incrementPlayerDeathCount(UUID uuid) {
        int next = this.playerDeathCounts.getOrDefault(uuid, 0) + 1;
        this.playerDeathCounts.put(uuid, next);
        this.markDirty();
        return next;
    }

    public synchronized int getAllyLevel(String allyKey) {
        return Math.max(1, Math.min(MAX_LEVEL, this.allyLevels.getOrDefault(allyKey, 1)));
    }

    public synchronized void setAllyLevel(String allyKey, int level) {
        int clamped = Math.max(1, Math.min(MAX_LEVEL, level));
        if (this.allyLevels.getOrDefault(allyKey, 1) != clamped) {
            this.allyLevels.put(allyKey, clamped);
            this.markDirty();
        }
    }

    public synchronized int getAllyXp(String allyKey) {
        return Math.max(0, this.allyXp.getOrDefault(allyKey, 0));
    }

    public synchronized void setAllyXp(String allyKey, int xp) {
        this.allyXp.put(allyKey, Math.max(0, xp));
        this.markDirty();
    }

    public synchronized long getPibbleRescueCooldownUntilTick() {
        return this.pibbleRescueCooldownUntilTick;
    }

    public synchronized void setPibbleRescueCooldownUntilTick(long tick) {
        this.pibbleRescueCooldownUntilTick = Math.max(0L, tick);
        this.markDirty();
    }

    public synchronized long getValiiRescueCooldownUntilTick() {
        return this.valiiRescueCooldownUntilTick;
    }

    public synchronized void setValiiRescueCooldownUntilTick(long tick) {
        this.valiiRescueCooldownUntilTick = Math.max(0L, tick);
        this.markDirty();
    }

    public synchronized long getPlayerRescueCooldownUntil(UUID playerUuid, boolean pibble) {
        if (playerUuid == null) {
            return pibble ? this.pibbleRescueCooldownUntilTick : this.valiiRescueCooldownUntilTick;
        }
        return (pibble ? this.playerPibbleCooldownUntil : this.playerValiiCooldownUntil).getOrDefault(playerUuid, 0L);
    }

    public synchronized void setPlayerRescueCooldownUntil(UUID playerUuid, boolean pibble, long tick) {
        if (playerUuid == null) {
            return;
        }
        (pibble ? this.playerPibbleCooldownUntil : this.playerValiiCooldownUntil).put(playerUuid, Math.max(0L, tick));
        this.markDirty();
    }

    public synchronized List<RescueMissionRecord> getRescueMissions() {
        return this.rescueMissions;
    }

    public synchronized void addRescueMission(RescueMissionRecord record) {
        this.rescueMissions.add(record);
        this.markDirty();
    }

    public synchronized void removeRescueMission(RescueMissionRecord record) {
        if (this.rescueMissions.remove(record)) {
            this.markDirty();
        }
    }
}
