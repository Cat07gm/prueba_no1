package pruebano1.modid.client;

import net.minecraft.item.ItemStack;
import pruebano1.modid.network.DailyMissionSyncPayload;

import java.util.Collections;
import java.util.List;

/**
 * Caché en cliente del estado individual de la misión diaria en tiempo real.
 */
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

        if (payload.triggerToast() && active && completed) {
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
    }

    public static boolean isActive() {
        return active;
    }

    public static int getCycleId() {
        return cycleId;
    }

    public static String getDateLabel() {
        return dateLabel;
    }

    public static String getMissionId() {
        return missionId;
    }

    public static int getProgress() {
        return progress;
    }

    public static int getTarget() {
        return target;
    }

    public static boolean isCompleted() {
        return completed;
    }

    public static boolean isClaimed() {
        return claimed;
    }

    public static boolean isReadyToClaim() {
        return active && completed && !claimed;
    }

    public static List<ItemStack> getRevealedRewards() {
        return revealedRewards;
    }
}
