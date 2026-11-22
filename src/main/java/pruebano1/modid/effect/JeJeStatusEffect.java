package pruebano1.modid.effect;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;

/**
 * Efecto de estado "Je je" aplicado al soltar a los jugadores de "Abrazos no balazos".
 * Mientras el jugador lo tiene activo, cualquier mob, criatura o jugador al que golpee recibe efectos buff.
 */
public class JeJeStatusEffect extends StatusEffect {

    public JeJeStatusEffect() {
        super(StatusEffectCategory.HARMFUL, 0xD97706);
    }
}
