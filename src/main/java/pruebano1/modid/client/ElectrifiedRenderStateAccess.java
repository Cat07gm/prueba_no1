package pruebano1.modid.client;

/** Acceso en RenderState para mostrar efectos eléctricos sobre cualquier jugador. */
public interface ElectrifiedRenderStateAccess {

    boolean pruebaNo1$isElectrified();

    void pruebaNo1$setElectrified(boolean value);

    float pruebaNo1$getElectrifiedStrength();

    void pruebaNo1$setElectrifiedStrength(float value);

    int pruebaNo1$getElectrifiedSeed();

    void pruebaNo1$setElectrifiedSeed(int value);

    float pruebaNo1$getElectrifiedAnimTime();

    void pruebaNo1$setElectrifiedAnimTime(float value);
}
