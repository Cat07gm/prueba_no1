package pruebano1.modid.effect;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;

/** Efecto negativo de electrificación que paraliza brevemente al jugador y daña su equipo. */
public class ElectrificationStatusEffect extends StatusEffect {

    public ElectrificationStatusEffect() {
        super(StatusEffectCategory.HARMFUL, 0x00E5FF);
    }
}
