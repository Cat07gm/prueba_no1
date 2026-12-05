package pruebano1.modid.client;

import pruebano1.modid.network.StoryProgressionSyncPayload;
import pruebano1.modid.world.StoryProgressionState.StoryStep;

import java.util.LinkedHashSet;
import java.util.Set;

/** Módulo principal e implementación del sistema. */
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
    private static boolean chapitoQuestAccepted = false;
    private static int chapitoMercanciaDelivered = 0;
    private static boolean chapitoQuestCompleted = false;
    private static boolean piDidiQuestAccepted = false;
    private static boolean piDidiQuestCompleted = false;
    private static int lupaInvestigatedCount = 0;
    private static int sealedGlitchBreaches = 0;
    private static boolean roqueQuestAccepted = false;
    private static int roqueKitsDelivered = 0;
    private static boolean roqueQuestCompleted = false;
    private static boolean prepQuestAccepted = false;
    private static int prepProgressCount = 0;
    private static boolean prepQuestCompleted = false;
    private static boolean armandoQuestAccepted = true;
    private static boolean armandoQuestCompleted = false;
    private static int chromicLightningStrikes = 0;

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
        chapitoQuestAccepted = payload.chapitoQuestAccepted();
        chapitoMercanciaDelivered = payload.chapitoMercanciaDelivered();
        chapitoQuestCompleted = payload.chapitoQuestCompleted();
        piDidiQuestAccepted = payload.piDidiQuestAccepted();
        piDidiQuestCompleted = payload.piDidiQuestCompleted();
        lupaInvestigatedCount = payload.lupaInvestigatedCount();
        sealedGlitchBreaches = payload.sealedGlitchBreaches();
        roqueQuestAccepted = payload.roqueQuestAccepted();
        roqueKitsDelivered = payload.roqueKitsDelivered();
        roqueQuestCompleted = payload.roqueQuestCompleted();
        prepQuestAccepted = payload.prepQuestAccepted();
        prepProgressCount = payload.prepProgressCount();
        prepQuestCompleted = payload.prepQuestCompleted();
        armandoQuestAccepted = payload.armandoQuestAccepted();
        armandoQuestCompleted = payload.armandoQuestCompleted();
        chromicLightningStrikes = payload.chromicLightningStrikes();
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
        chapitoQuestAccepted = false;
        chapitoMercanciaDelivered = 0;
        chapitoQuestCompleted = false;
        piDidiQuestAccepted = false;
        piDidiQuestCompleted = false;
        lupaInvestigatedCount = 0;
        sealedGlitchBreaches = 0;
        roqueQuestAccepted = false;
        roqueKitsDelivered = 0;
        roqueQuestCompleted = false;
        prepQuestAccepted = false;
        prepProgressCount = 0;
        prepQuestCompleted = false;
        armandoQuestAccepted = true;
        armandoQuestCompleted = false;
        chromicLightningStrikes = 0;
    }

    public static int getLupaInvestigatedCount() { return lupaInvestigatedCount; }
    public static int getSealedGlitchBreaches() { return sealedGlitchBreaches; }
    public static int getChromicLightningStrikes() { return chromicLightningStrikes; }
    public static boolean isRoqueQuestAccepted() { return roqueQuestAccepted; }
    public static int getRoqueKitsDelivered() { return roqueKitsDelivered; }
    public static boolean isRoqueQuestCompleted() { return roqueQuestCompleted; }
    public static boolean isPrepQuestAccepted() { return prepQuestAccepted; }
    public static int getPrepProgressCount() { return prepProgressCount; }
    public static boolean isPrepQuestCompleted() { return prepQuestCompleted; }
    public static boolean isArmandoQuestAccepted() { return armandoQuestAccepted; }
    public static boolean isArmandoQuestCompleted() { return armandoQuestCompleted; }

    public static boolean isChapitoQuestAccepted() {
        return chapitoQuestAccepted;
    }

    public static int getChapitoMercanciaDelivered() {
        return chapitoMercanciaDelivered;
    }

    public static boolean isChapitoQuestCompleted() {
        return chapitoQuestCompleted;
    }

    public static boolean isPiDidiQuestAccepted() {
        return piDidiQuestAccepted;
    }

    public static boolean isPiDidiQuestCompleted() {
        return piDidiQuestCompleted;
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
