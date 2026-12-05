package pruebano1.modid.client;

import pruebano1.modid.network.DesarmandoSyncPayload;

/** Estado en cliente de la noche "Desarmando el Desorden". */
public final class DesarmandoClient {

    private static volatile boolean active = false;
    private static volatile int kills = 0;
    private static volatile int required = 0;
    private static volatile boolean questCompleted = false;
    private static volatile boolean everStarted = false;

    private DesarmandoClient() {
    }

    public static void applyPayload(DesarmandoSyncPayload payload) {
        if (payload == null) {
            return;
        }
        active = payload.active();
        kills = payload.kills();
        required = payload.required();
        questCompleted = payload.questCompleted();
        everStarted = payload.everStarted();
    }

    public static boolean isActive() { return active; }
    public static int getKills() { return kills; }
    public static int getRequired() { return required; }
    public static boolean isQuestCompleted() { return questCompleted; }
    public static boolean isEverStarted() { return everStarted; }

    public static void reset() {
        active = false;
        kills = 0;
        required = 0;
        questCompleted = false;
        everStarted = false;
    }
}
