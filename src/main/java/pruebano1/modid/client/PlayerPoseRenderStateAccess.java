package pruebano1.modid.client;

import net.minecraft.util.Arm;

/**
 * Acceso auxiliar sobre {@code PlayerEntityRenderState} para almacenar pesos suavizados
 * de agacharse, saltar y consumir (comer/beber) sin modificar el layout público de Minecraft.
 */
public interface PlayerPoseRenderStateAccess {

    int CONSUME_NONE = 0;
    int CONSUME_EAT = 1;
    int CONSUME_DRINK = 2;

    float pruebaNo1$getSneakBlend();

    void pruebaNo1$setSneakBlend(float value);

    float pruebaNo1$getJumpBlend();

    void pruebaNo1$setJumpBlend(float value);

    float pruebaNo1$getVerticalTilt();

    void pruebaNo1$setVerticalTilt(float value);

    float pruebaNo1$getJumpLeadSign();

    void pruebaNo1$setJumpLeadSign(float value);

    float pruebaNo1$getConsumeBlend();

    void pruebaNo1$setConsumeBlend(float value);

    int pruebaNo1$getConsumeKind();

    void pruebaNo1$setConsumeKind(int kind);

    Arm pruebaNo1$getConsumeArm();

    void pruebaNo1$setConsumeArm(Arm arm);

    float pruebaNo1$getConsumeTicks();

    void pruebaNo1$setConsumeTicks(float ticks);

    float pruebaNo1$getConsumeProgress();

    void pruebaNo1$setConsumeProgress(float progress);

    float pruebaNo1$getCombatBlend();

    void pruebaNo1$setCombatBlend(float value);

    /**
     * Peso efectivo de agacharse: se suaviza ligeramente durante un salto en el aire
     * para evitar que el agachado y el encogimiento de salto se aplasten entre sí.
     */
    default float pruebaNo1$getEffectiveSneak() {
        return pruebaNo1$getSneakBlend() * (1.0F - 0.35F * pruebaNo1$getJumpBlend());
    }
}
