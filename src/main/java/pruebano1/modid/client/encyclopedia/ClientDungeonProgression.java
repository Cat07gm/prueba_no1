package pruebano1.modid.client.encyclopedia;

import org.jetbrains.annotations.Nullable;
import pruebano1.modid.network.DungeonProgressionPayload;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Caché en cliente de progresión de etapas y descubrimientos de la enciclopedia. */
public final class ClientDungeonProgression {

    private static volatile Set<DungeonStage> completed = Collections.emptySet();
    private static volatile Set<DungeonStage> briefed = Collections.emptySet();
    private static volatile Set<String> defeatedMiniBosses = Collections.emptySet();
    private static volatile Set<String> discoveredEntries = Collections.emptySet();

    private static volatile int progressVersion = 0;
    private static volatile int cachedCodexVersion = -1;
    private static volatile int cachedCodexDiscovered = 0;
    private static volatile int cachedExplorationDiscovered = 0;

    private ClientDungeonProgression() {
    }

    public static synchronized void applyPayload(@Nullable DungeonProgressionPayload payload) {
        if (payload == null) {
            reset();
            return;
        }
        EnumSet<DungeonStage> nextCompleted = EnumSet.noneOf(DungeonStage.class);
        if (payload.completedDungeonIds() != null) {
            for (String id : payload.completedDungeonIds()) {
                DungeonStage stage = DungeonStage.byId(id);
                if (stage != null) {
                    nextCompleted.add(stage);
                }
            }
        }

        EnumSet<DungeonStage> nextBriefed = EnumSet.noneOf(DungeonStage.class);
        if (payload.briefedDungeonIds() != null) {
            for (String id : payload.briefedDungeonIds()) {
                DungeonStage stage = DungeonStage.byId(id);
                if (stage != null) {
                    nextBriefed.add(stage);
                }
            }
        }

        completed = Collections.unmodifiableSet(nextCompleted);
        briefed = Collections.unmodifiableSet(nextBriefed);
        defeatedMiniBosses = payload.defeatedMiniBossIds() != null
                ? Set.copyOf(payload.defeatedMiniBossIds())
                : Collections.emptySet();
        discoveredEntries = payload.discoveredEntryIds() != null
                ? Set.copyOf(payload.discoveredEntryIds())
                : Collections.emptySet();
        invalidateCodexCache();
    }

    public static synchronized void reset() {
        completed = Collections.emptySet();
        briefed = Collections.emptySet();
        defeatedMiniBosses = Collections.emptySet();
        discoveredEntries = Collections.emptySet();
        invalidateCodexCache();
    }

    public static void invalidateCodexCache() {
        progressVersion++;
        cachedCodexVersion = -1;
    }

    private static void ensureStatsCacheValid() {
        int ver = progressVersion;
        if (cachedCodexVersion == ver) {
            return;
        }
        List<EncyclopediaEntry> allEntries = EncyclopediaRegistry.getEntries();
        int codexCount = 0;
        for (EncyclopediaEntry entry : allEntries) {
            if (isEntryUnlocked(entry)) {
                codexCount++;
            }
        }
        Set<String> discovered = discoveredEntries;
        int expCount = 0;
        for (String id : DungeonProgressionState.EXPLORATION_ENTRY_IDS) {
            if (discovered.contains(id)) {
                expCount++;
            }
        }
        cachedCodexDiscovered = codexCount;
        cachedExplorationDiscovered = expCount;
        cachedCodexVersion = ver;
    }

    public static boolean isCompleted(DungeonStage stage) {
        return stage != null && completed.contains(stage);
    }

    public static boolean isBriefed(DungeonStage stage) {
        return stage != null && briefed.contains(stage);
    }

    public static boolean isRevealed(@Nullable DungeonStage stage) {
        if (stage == null) {
            return true;
        }
        return briefed.contains(stage) || completed.contains(stage);
    }

    public static boolean isStageUnlocked(@Nullable DungeonStage stage) {
        return isRevealed(stage);
    }

    public static boolean isMiniBossDefeated(@Nullable String miniBossEntryId) {
        return miniBossEntryId != null && !miniBossEntryId.isEmpty() && defeatedMiniBosses.contains(miniBossEntryId);
    }

    public static boolean isEntryDirectlyDiscovered(@Nullable String entryId) {
        if (discoveredEntries.contains(DungeonProgressionState.UNLOCK_ALL_ENTRIES_TOKEN)) {
            return true;
        }
        return entryId != null && !entryId.isEmpty() && discoveredEntries.contains(entryId);
    }

    public static boolean isEntryUnlocked(@Nullable EncyclopediaEntry entry) {
        if (entry == null) {
            return true;
        }
        if (discoveredEntries.contains(DungeonProgressionState.UNLOCK_ALL_ENTRIES_TOKEN)
                || discoveredEntries.contains(entry.getId())) {
            return true;
        }
        if (entry.isHiddenUntilDiscovered()) {
            return false;
        }
        return isStageUnlocked(entry.getStage());
    }

    public static boolean isEntityDiscovered(@Nullable String entryId) {
        if (entryId == null || entryId.isEmpty()) {
            return false;
        }
        if (discoveredEntries.contains(DungeonProgressionState.UNLOCK_ALL_ENTRIES_TOKEN)
                || discoveredEntries.contains(entryId)) {
            return true;
        }
        EncyclopediaEntry entry = EncyclopediaRegistry.getById(entryId);
        if (entry != null && entry.isHiddenUntilDiscovered()) {
            return false;
        }
        return entry != null && isStageUnlocked(entry.getStage());
    }

    public static boolean isItemSpoilerLocked(@Nullable net.minecraft.item.ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        EncyclopediaEntry entry = EncyclopediaRegistry.getByItem(stack.getItem());
        return entry != null && !isEntryUnlocked(entry);
    }

    public static int getCompletedCount() {
        return completed.size();
    }

    public static int getTotalImplementedDungeons() {
        return DungeonStage.values().length;
    }

    public static int getExplorationDiscoveredCount() {
        ensureStatsCacheValid();
        return cachedExplorationDiscovered;
    }

    public static int getExplorationTotalCount() {
        return DungeonProgressionState.EXPLORATION_ENTRY_IDS.size();
    }

    public static int getExplorationPercent() {
        int total = getExplorationTotalCount();
        if (total <= 0) {
            return 0;
        }
        return Math.min(100, (getExplorationDiscoveredCount() * 100) / total);
    }

    public static int getPersonalBuffTier() {
        int pct = getExplorationPercent();
        if (pct >= 100) return 4;
        if (pct >= 75) return 3;
        if (pct >= 50) return 2;
        if (pct >= 25) return 1;
        return 0;
    }

    public static int getCodexDiscoveredCount() {
        ensureStatsCacheValid();
        return cachedCodexDiscovered;
    }

    public static int getCodexTotalCount() {
        return EncyclopediaRegistry.getEntries().size();
    }

    public static int getCodexPercent() {
        int total = getCodexTotalCount();
        if (total <= 0) {
            return 0;
        }
        return Math.min(100, (getCodexDiscoveredCount() * 100) / total);
    }

    public static boolean isStructureEntrySpoilerLocked(@Nullable String entryId) {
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
