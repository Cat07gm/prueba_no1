package pruebano1.modid.client;

/** Expone ID de entidad y factor suave de vuelo para animar y trazar las alas Scarty. */
public interface ScartyRenderStateAccess {

    int pruebaNo1$getScartyEntityId();

    void pruebaNo1$setScartyEntityId(int entityId);

    float pruebaNo1$getScartyFlyBlend();

    void pruebaNo1$setScartyFlyBlend(float flyBlend);
}
