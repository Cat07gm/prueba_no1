package pruebano1.modid.client;

import pruebano1.modid.network.StoryProgressionSyncPayload;
import pruebano1.modid.world.StoryProgressionState.StoryStep;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Caché del cliente con el objetivo actual de historia, objetos TOP 1 obtenidos y aliados activos.
 */
public final class ClientStoryProgression {

    private static StoryStep currentStep = StoryStep.TALK_PIBBLE_INTRO;
    private static final Set<String> COLLECTED_OBJECTS = new LinkedHashSet<>();
    private static boolean top1TitleObtained = false;
    private static boolean zioxRescued = false;
    private static boolean zioxDead = false;
    private static boolean charlieUnlocked = false;
    private static boolean amloUnlocked = false;
    private static boolean churrumaisFound = false;
    private static boolean churrumaisReturned = false;
    private static boolean objectsTakenByAnti = false;

    private ClientStoryProgression() {
    }

    public static void applyPayload(StoryProgressionSyncPayload payload) {
        if (payload == null) {
            return;
        }
        currentStep = StoryStep.byId(payload.currentStepId());
        COLLECTED_OBJECTS.clear();
        if (payload.collectedObjectIds() != null) {
            COLLECTED_OBJECTS.addAll(payload.collectedObjectIds());
        }
        top1TitleObtained = payload.top1TitleObtained();
        zioxRescued = payload.zioxRescued();
        zioxDead = payload.zioxDead();
        charlieUnlocked = payload.charlieUnlocked();
        amloUnlocked = payload.amloUnlocked();
        churrumaisFound = payload.churrumaisFound();
        churrumaisReturned = payload.churrumaisReturned();
        objectsTakenByAnti = payload.objectsTakenByAnti();
    }

    public static void reset() {
        currentStep = StoryStep.TALK_PIBBLE_INTRO;
        COLLECTED_OBJECTS.clear();
        top1TitleObtained = false;
        zioxRescued = false;
        zioxDead = false;
        charlieUnlocked = false;
        amloUnlocked = false;
        churrumaisFound = false;
        churrumaisReturned = false;
        objectsTakenByAnti = false;
    }

    public static StoryStep getCurrentStep() {
        return currentStep;
    }

    public static boolean hasObject(String key) {
        return COLLECTED_OBJECTS.contains(key);
    }

    public static int getCollectedObjectCount() {
        return COLLECTED_OBJECTS.size();
    }

    public static boolean isTop1TitleObtained() {
        return top1TitleObtained;
    }

    public static boolean isZioxRescued() {
        return zioxRescued;
    }

    public static boolean isZioxDead() {
        return zioxDead;
    }

    public static boolean isCharlieUnlocked() {
        return charlieUnlocked;
    }

    public static boolean isAmloUnlocked() {
        return amloUnlocked;
    }

    public static boolean isChurrumaisFound() {
        return churrumaisFound;
    }

    public static boolean isChurrumaisReturned() {
        return churrumaisReturned;
    }

    public static boolean isObjectsTakenByAnti() {
        return objectsTakenByAnti;
    }
}
