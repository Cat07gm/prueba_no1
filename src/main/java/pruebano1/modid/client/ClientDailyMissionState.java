package pruebano1.modid.client;

import net.minecraft.item.ItemStack;
import pruebano1.modid.network.DailyMissionSyncPayload;

import java.util.Collections;
import java.util.List;

/** Gestión de estado y lógica del sistema. */
public final class ClientDailyMissionState {

    private static boolean active = false;
    private static int cycleId = 0;
    private static String dateLabel = "";
    private static String missionId = "";
    private static int progress = 0;
    private static int target = 1;
    private static boolean completed = false;
    private static boolean claimed = false;
    private static List<ItemStack> revealedRewards = Collections.emptyList();

    private static boolean fiveDayActive = false;
    private static int fiveDayCycleId = 0;
    private static String fiveDayLabel = "";
    private static String fiveDayMissionId = "";
    private static int fiveDayProgress = 0;
    private static int fiveDayTarget = 1;
    private static boolean fiveDayCompleted = false;
    private static boolean fiveDayClaimed = false;
    private static List<ItemStack> fiveDayRevealedRewards = Collections.emptyList();

    private ClientDailyMissionState() {
    }

    public static void applyPayload(DailyMissionSyncPayload payload) {
        if (payload == null) {
            return;
        }
        active = payload.active();
        cycleId = payload.cycleId();
        dateLabel = payload.dateLabel() == null ? "" : payload.dateLabel();
        missionId = payload.missionId() == null ? "" : payload.missionId();
        progress = payload.progress();
        target = Math.max(1, payload.target());
        completed = payload.completed();
        claimed = payload.claimed();
        revealedRewards = (claimed && payload.revealedRewards() != null)
                ? List.copyOf(payload.revealedRewards())
                : Collections.emptyList();

        fiveDayActive = payload.fiveDayActive();
        fiveDayCycleId = payload.fiveDayCycleId();
        fiveDayLabel = payload.fiveDayLabel() == null ? "" : payload.fiveDayLabel();
        fiveDayMissionId = payload.fiveDayMissionId() == null ? "" : payload.fiveDayMissionId();
        fiveDayProgress = payload.fiveDayProgress();
        fiveDayTarget = Math.max(1, payload.fiveDayTarget());
        fiveDayCompleted = payload.fiveDayCompleted();
        fiveDayClaimed = payload.fiveDayClaimed();
        fiveDayRevealedRewards = (fiveDayClaimed && payload.fiveDayRevealedRewards() != null)
                ? List.copyOf(payload.fiveDayRevealedRewards())
                : Collections.emptyList();

        if (payload.triggerToast() && ((active && completed && !claimed) || (fiveDayActive && fiveDayCompleted && !fiveDayClaimed))) {
            DailyMissionHudOverlay.triggerToast();
        }
    }

    public static void reset() {
        active = false;
        cycleId = 0;
        dateLabel = "";
        missionId = "";
        progress = 0;
        target = 1;
        completed = false;
        claimed = false;
        revealedRewards = Collections.emptyList();

        fiveDayActive = false;
        fiveDayCycleId = 0;
        fiveDayLabel = "";
        fiveDayMissionId = "";
        fiveDayProgress = 0;
        fiveDayTarget = 1;
        fiveDayCompleted = false;
        fiveDayClaimed = false;
        fiveDayRevealedRewards = Collections.emptyList();
    }

    public static boolean isActive() { return active; }
    public static int getCycleId() { return cycleId; }
    public static String getDateLabel() { return dateLabel; }
    public static String getMissionId() { return missionId; }
    public static int getProgress() { return progress; }
    public static int getTarget() { return target; }
    public static boolean isCompleted() { return completed; }
    public static boolean isClaimed() { return claimed; }
    public static List<ItemStack> getRevealedRewards() { return revealedRewards; }

    public static boolean isFiveDayActive() { return fiveDayActive; }
    public static int getFiveDayCycleId() { return fiveDayCycleId; }
    public static String getFiveDayLabel() { return fiveDayLabel; }
    public static String getFiveDayMissionId() { return fiveDayMissionId; }
    public static int getFiveDayProgress() { return fiveDayProgress; }
    public static int getFiveDayTarget() { return fiveDayTarget; }
    public static boolean isFiveDayCompleted() { return fiveDayCompleted; }
    public static boolean isFiveDayClaimed() { return fiveDayClaimed; }
    public static List<ItemStack> getFiveDayRevealedRewards() { return fiveDayRevealedRewards; }

    public static boolean isDailyReadyToClaim() {
        return active && completed && !claimed;
    }

    public static boolean isFiveDayReadyToClaim() {
        return fiveDayActive && fiveDayCompleted && !fiveDayClaimed;
    }

    public static boolean isReadyToClaim() {
        return isDailyReadyToClaim() || isFiveDayReadyToClaim();
    }
}
