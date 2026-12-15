package pruebano1.modid.entity;

/** Acceso al estado de transformación "xd ok pana" / "XD OK PANA FUNK" en CatEntity. */
public interface CatPanaAccess {
    byte PANA_NONE = 0;
    byte PANA_BLUE = 1;
    byte PANA_GOLD_FUNK = 2;

    byte pruebaNo1$getPanaMode();

    int pruebaNo1$getMercanciaFed();

    void pruebaNo1$setMercanciaFed(int count);

    void pruebaNo1$startPanaTransformation(byte mode, int durationTicks);
}
