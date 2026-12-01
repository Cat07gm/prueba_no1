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
public class DailyMissionState extends PersistentState {

    private static final String STATE_KEY = Prueba_no1.MOD_ID + "_daily_missions";

    public static final class PlayerMissionRecord {
        private int assignedCycleId;
        private String missionId;
        private int progress;
        private int target;
        private boolean completed;
        private boolean claimed;
        private boolean maskEverDropped;
        private String lastMissionId;
        private final List<ItemStack> claimedRewards = new ArrayList<>();

        public PlayerMissionRecord() {
            this.assignedCycleId = 0;
            this.missionId = "";
            this.progress = 0;
            this.target = 1;
            this.completed = false;
            this.claimed = false;
            this.maskEverDropped = false;
            this.lastMissionId = "";
        }

        public int getAssignedCycleId() {
            return assignedCycleId;
        }

        public void setAssignedCycleId(int assignedCycleId) {
            this.assignedCycleId = assignedCycleId;
        }

        public String getMissionId() {
            return missionId;
        }

        public void setMissionId(String missionId) {
            this.missionId = missionId == null ? "" : missionId;
        }

        public int getProgress() {
            return progress;
        }

        public void setProgress(int progress) {
            this.progress = Math.max(0, progress);
        }

        public int getTarget() {
            return target;
        }

        public void setTarget(int target) {
            this.target = Math.max(1, target);
        }

        public boolean isCompleted() {
            return completed;
        }

        public void setCompleted(boolean completed) {
            this.completed = completed;
        }

        public boolean isClaimed() {
            return claimed;
        }

        public void setClaimed(boolean claimed) {
            this.claimed = claimed;
        }

        public boolean isMaskEverDropped() {
            return maskEverDropped;
        }

        public void setMaskEverDropped(boolean maskEverDropped) {
            this.maskEverDropped = maskEverDropped;
        }

        public String getLastMissionId() {
            return lastMissionId;
        }

        public void setLastMissionId(String lastMissionId) {
            this.lastMissionId = lastMissionId == null ? "" : lastMissionId;
        }

        public List<ItemStack> getClaimedRewards() {
            return claimedRewards;
        }

        public void setClaimedRewards(List<ItemStack> stacks) {
            this.claimedRewards.clear();
            if (stacks != null) {
                for (ItemStack stack : stacks) {
                    if (stack != null && !stack.isEmpty()) {
                        this.claimedRewards.add(stack.copy());
                    }
                }
            }
        }

        private NbtCompound toNbt(RegistryWrapper.WrapperLookup registries) {
            NbtCompound tag = new NbtCompound();
            tag.putInt("CycleId", this.assignedCycleId);
            tag.putString("MissionId", this.missionId);
            tag.putInt("Progress", this.progress);
            tag.putInt("Target", this.target);
            tag.putBoolean("Completed", this.completed);
            tag.putBoolean("Claimed", this.claimed);
            tag.putBoolean("MaskEverDropped", this.maskEverDropped);
            tag.putString("LastMissionId", this.lastMissionId);

            NbtList rewardsList = new NbtList();
            for (ItemStack stack : this.claimedRewards) {
                if (stack != null && !stack.isEmpty()) {
                    rewardsList.add(stack.toNbt(registries));
                }
            }
            tag.put("ClaimedRewards", rewardsList);
            return tag;
        }

        private static PlayerMissionRecord fromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registries) {
            PlayerMissionRecord rec = new PlayerMissionRecord();
            rec.assignedCycleId = tag.getInt("CycleId");
            rec.missionId = tag.getString("MissionId");
            rec.progress = Math.max(0, tag.getInt("Progress"));
            rec.target = Math.max(1, tag.getInt("Target"));
            rec.completed = tag.getBoolean("Completed");
            rec.claimed = tag.getBoolean("Claimed");
            rec.maskEverDropped = tag.getBoolean("MaskEverDropped");
            rec.lastMissionId = tag.getString("LastMissionId");

            if (tag.contains("ClaimedRewards", NbtElement.LIST_TYPE)) {
                NbtList list = tag.getList("ClaimedRewards", NbtElement.COMPOUND_TYPE);
                for (int i = 0; i < list.size(); i++) {
                    ItemStack stack = ItemStack.fromNbtOrEmpty(registries, list.getCompound(i));
                    if (!stack.isEmpty()) {
                        rec.claimedRewards.add(stack);
                    }
                }
            }
            return rec;
        }
    }

    public static final Type<DailyMissionState> TYPE = new Type<>(
            DailyMissionState::new,
            DailyMissionState::fromNbt,
            null
    );

    private int activeCycleId = 0;
    private int highestCycleId = 0;
    private String cycleDateLabel = "";
    private String lastAutoRealDate = "";
    private final Map<UUID, PlayerMissionRecord> records = new HashMap<>();

    private int activeFiveDayCycleId = 0;
    private int highestFiveDayCycleId = 0;
    private String fiveDayLabel = "";
    private final Map<UUID, PlayerMissionRecord> fiveDayRecords = new HashMap<>();

    public DailyMissionState() {
    }

    public static DailyMissionState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        DailyMissionState state = new DailyMissionState();
        state.activeCycleId = Math.max(0, nbt.getInt("ActiveCycleId"));
        state.highestCycleId = Math.max(state.activeCycleId, nbt.getInt("HighestCycleId"));
        state.cycleDateLabel = nbt.getString("CycleDateLabel");
        state.lastAutoRealDate = nbt.getString("LastAutoRealDate");
        if (nbt.contains("Players", NbtElement.COMPOUND_TYPE)) {
            NbtCompound players = nbt.getCompound("Players");
            for (String key : players.getKeys()) {
                try {
                    UUID uuid = UUID.fromString(key);
                    PlayerMissionRecord rec = PlayerMissionRecord.fromNbt(players.getCompound(key), registries);
                    state.records.put(uuid, rec);
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        state.activeFiveDayCycleId = Math.max(0, nbt.getInt("FiveDayCycleId"));
        state.highestFiveDayCycleId = Math.max(state.activeFiveDayCycleId, nbt.getInt("HighestFiveDayCycleId"));
        state.fiveDayLabel = nbt.getString("FiveDayLabel");
        if (nbt.contains("FiveDayPlayers", NbtElement.COMPOUND_TYPE)) {
            NbtCompound players = nbt.getCompound("FiveDayPlayers");
            for (String key : players.getKeys()) {
                try {
                    UUID uuid = UUID.fromString(key);
                    PlayerMissionRecord rec = PlayerMissionRecord.fromNbt(players.getCompound(key), registries);
                    state.fiveDayRecords.put(uuid, rec);
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        nbt.putInt("ActiveCycleId", this.activeCycleId);
        nbt.putInt("HighestCycleId", this.highestCycleId);
        nbt.putString("CycleDateLabel", this.cycleDateLabel);
        nbt.putString("LastAutoRealDate", this.lastAutoRealDate);
        NbtCompound players = new NbtCompound();
        for (Map.Entry<UUID, PlayerMissionRecord> entry : this.records.entrySet()) {
            players.put(entry.getKey().toString(), entry.getValue().toNbt(registries));
        }
        nbt.put("Players", players);

        nbt.putInt("FiveDayCycleId", this.activeFiveDayCycleId);
        nbt.putInt("HighestFiveDayCycleId", this.highestFiveDayCycleId);
        nbt.putString("FiveDayLabel", this.fiveDayLabel);
        NbtCompound fivePlayers = new NbtCompound();
        for (Map.Entry<UUID, PlayerMissionRecord> entry : this.fiveDayRecords.entrySet()) {
            fivePlayers.put(entry.getKey().toString(), entry.getValue().toNbt(registries));
        }
        nbt.put("FiveDayPlayers", fivePlayers);
        return nbt;
    }

    @Nullable
    public static DailyMissionState get(@Nullable MinecraftServer server) {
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

    public int getActiveCycleId() {
        return activeCycleId;
    }

    public void setActiveCycleId(int activeCycleId) {
        this.activeCycleId = Math.max(0, activeCycleId);
        if (this.activeCycleId > this.highestCycleId) {
            this.highestCycleId = this.activeCycleId;
        }
        this.markDirty();
    }

    public int getHighestCycleId() {
        return highestCycleId;
    }

    public String getCycleDateLabel() {
        return cycleDateLabel;
    }

    public void setCycleDateLabel(String cycleDateLabel) {
        this.cycleDateLabel = cycleDateLabel == null ? "" : cycleDateLabel;
        this.markDirty();
    }

    public Map<UUID, PlayerMissionRecord> getRecords() {
        return records;
    }

    public PlayerMissionRecord getOrCreateRecord(UUID uuid) {
        return this.records.computeIfAbsent(uuid, k -> new PlayerMissionRecord());
    }

    public String getLastAutoRealDate() {
        return lastAutoRealDate;
    }

    public void setLastAutoRealDate(String lastAutoRealDate) {
        this.lastAutoRealDate = lastAutoRealDate == null ? "" : lastAutoRealDate;
        this.markDirty();
    }

    public int getActiveFiveDayCycleId() {
        return activeFiveDayCycleId;
    }

    public void setActiveFiveDayCycleId(int cycleId) {
        this.activeFiveDayCycleId = Math.max(0, cycleId);
        if (this.activeFiveDayCycleId > this.highestFiveDayCycleId) {
            this.highestFiveDayCycleId = this.activeFiveDayCycleId;
        }
        this.markDirty();
    }

    public String getFiveDayLabel() {
        return fiveDayLabel;
    }

    public void setFiveDayLabel(String fiveDayLabel) {
        this.fiveDayLabel = fiveDayLabel == null ? "" : fiveDayLabel;
        this.markDirty();
    }

    public Map<UUID, PlayerMissionRecord> getFiveDayRecords() {
        return fiveDayRecords;
    }

    public PlayerMissionRecord getOrCreateFiveDayRecord(UUID uuid) {
        return this.fiveDayRecords.computeIfAbsent(uuid, k -> new PlayerMissionRecord());
    }
}
