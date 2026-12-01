package pruebano1.modid.client.encyclopedia;

import org.jetbrains.annotations.Nullable;
import pruebano1.modid.network.DungeonProgressionPayload;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

/** Módulo principal e implementación del sistema. */
public final class ClientDungeonProgression {

    private static final Set<DungeonStage> COMPLETED = EnumSet.noneOf(DungeonStage.class);
    private static final Set<DungeonStage> BRIEFED = EnumSet.noneOf(DungeonStage.class);
    private static final Set<String> DEFEATED_MINI_BOSSES = new HashSet<>();
    private static final Set<String> DISCOVERED_ENTRIES = new HashSet<>();

    private ClientDungeonProgression() {
    }

    public static synchronized void applyPayload(DungeonProgressionPayload payload) {
        COMPLETED.clear();
        BRIEFED.clear();
        DEFEATED_MINI_BOSSES.clear();
        DISCOVERED_ENTRIES.clear();
        if (payload == null) {
            return;
        }
        if (payload.completedDungeonIds() != null) {
            for (String id : payload.completedDungeonIds()) {
                DungeonStage stage = DungeonStage.byId(id);
                if (stage != null) {
                    COMPLETED.add(stage);
                }
            }
        }
        if (payload.briefedDungeonIds() != null) {
            for (String id : payload.briefedDungeonIds()) {
                DungeonStage stage = DungeonStage.byId(id);
                if (stage != null) {
                    BRIEFED.add(stage);
                }
            }
        }
        if (payload.defeatedMiniBossIds() != null) {
            DEFEATED_MINI_BOSSES.addAll(payload.defeatedMiniBossIds());
        }
        if (payload.discoveredEntryIds() != null) {
            DISCOVERED_ENTRIES.addAll(payload.discoveredEntryIds());
        }
    }

    public static synchronized void reset() {
        COMPLETED.clear();
        BRIEFED.clear();
        DEFEATED_MINI_BOSSES.clear();
        DISCOVERED_ENTRIES.clear();
    }

    public static synchronized boolean isCompleted(DungeonStage stage) {
        return COMPLETED.contains(stage);
    }

    public static synchronized boolean isBriefed(DungeonStage stage) {
        return BRIEFED.contains(stage);
    }

    public static synchronized boolean isRevealed(@Nullable DungeonStage stage) {
        if (stage == null) {
            return true;
        }
        return BRIEFED.contains(stage) || COMPLETED.contains(stage);
    }

    public static synchronized boolean isStageUnlocked(@Nullable DungeonStage stage) {
        return isRevealed(stage);
    }

    public static synchronized boolean isMiniBossDefeated(@Nullable String miniBossEntryId) {
        if (miniBossEntryId == null || miniBossEntryId.isEmpty()) {
            return false;
        }
        return DEFEATED_MINI_BOSSES.contains(miniBossEntryId);
    }

    public static synchronized boolean isEntryDirectlyDiscovered(@Nullable String entryId) {
        if (entryId == null || entryId.isEmpty()) {
            return false;
        }
        return DISCOVERED_ENTRIES.contains(entryId);
    }

    public static synchronized boolean isEntryUnlocked(@Nullable EncyclopediaEntry entry) {
        if (entry == null) {
            return true;
        }
        if (DISCOVERED_ENTRIES.contains(entry.getId())) {
            return true;
        }
        if (entry.isHiddenUntilDiscovered()) {
            return false;
        }
        return isStageUnlocked(entry.getStage());
    }

    public static synchronized boolean isEntityDiscovered(@Nullable String entryId) {
        if (entryId == null || entryId.isEmpty()) {
            return false;
        }
        if (DISCOVERED_ENTRIES.contains(entryId)) {
            return true;
        }
        EncyclopediaEntry entry = EncyclopediaRegistry.getById(entryId);
        if (entry != null && entry.isHiddenUntilDiscovered()) {
            return false;
        }
        return entry != null && isStageUnlocked(entry.getStage());
    }

    public static synchronized boolean isItemSpoilerLocked(@Nullable net.minecraft.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        EncyclopediaEntry entry = EncyclopediaRegistry.getByItem(stack.getItem());
        return entry != null && !isEntryUnlocked(entry);
    }

    public static synchronized int getCompletedCount() {
        return COMPLETED.size();
    }

    public static int getTotalImplementedDungeons() {
        return DungeonStage.values().length;
    }

    public static synchronized int getExplorationDiscoveredCount() {
        int count = 0;
        for (String id : DungeonProgressionState.EXPLORATION_ENTRY_IDS) {
            if (DISCOVERED_ENTRIES.contains(id)) {
                count++;
            }
        }
        return count;
    }

    public static int getExplorationTotalCount() {
        return DungeonProgressionState.EXPLORATION_ENTRY_IDS.size();
    }

    public static synchronized int getExplorationPercent() {
        int total = getExplorationTotalCount();
        if (total <= 0) {
            return 0;
        }
        return Math.min(100, (getExplorationDiscoveredCount() * 100) / total);
    }

    public static synchronized int getPersonalBuffTier() {
        int pct = getExplorationPercent();
        if (pct >= 100) return 4;
        if (pct >= 75) return 3;
        if (pct >= 50) return 2;
        if (pct >= 25) return 1;
        return 0;
    }

    public static synchronized int getCodexDiscoveredCount() {
        int unlocked = 0;
        for (EncyclopediaEntry entry : EncyclopediaRegistry.getEntries()) {
            if (isEntryUnlocked(entry)) {
                unlocked++;
            }
        }
        return unlocked;
    }

    public static int getCodexTotalCount() {
        return EncyclopediaRegistry.getEntries().size();
    }

    public static synchronized int getCodexPercent() {
        int total = getCodexTotalCount();
        if (total <= 0) {
            return 0;
        }
        return Math.min(100, (getCodexDiscoveredCount() * 100) / total);
    }

    /** Evalúa o resuelve información del estado actual. */
    public static synchronized boolean isStructureEntrySpoilerLocked(@Nullable String entryId) {
        if (entryId == null) {
            return false;
        }
        DungeonStage stage = DungeonStage.byId(entryId);
        if (stage == null) {
            return false;
        }
        return !isRevealed(stage);
    }
}
