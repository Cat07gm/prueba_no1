package pruebano1.modid.effect;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;

/** Módulo principal e implementación del sistema. */
public class EpsteinStatusEffect extends StatusEffect {

    public EpsteinStatusEffect() {
        super(StatusEffectCategory.HARMFUL, 0x5B21B6);
    }
}
