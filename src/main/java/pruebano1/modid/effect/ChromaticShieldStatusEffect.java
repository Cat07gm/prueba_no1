package pruebano1.modid.effect;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;

/**
 * Efecto beneficioso "Blindaje Crómico" otorgado por la Pizza Crómica.
 * Suma cinco puntos directos de armadura al jugador durante un minuto.
 */
public class ChromaticShieldStatusEffect extends StatusEffect {

    public ChromaticShieldStatusEffect() {
        super(StatusEffectCategory.BENEFICIAL, 0x59C1EB);
    }
}
