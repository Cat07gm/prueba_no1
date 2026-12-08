package pruebano1.modid.world;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.entity.AntiLonTerryEntity;
import pruebano1.modid.entity.BetitoEntity;
import pruebano1.modid.entity.CisternaHoodedEntity;

/** Utilidades compartidas para todas las oleadas de dungeons (luminiscencia diferida y control de TP). */
public final class HordeMobHelper {

    public static final String HORDE_ELITE_TAG = "prueba_no1_horde_elite";
    public static final int WAVE_GLOW_DELAY_TICKS = 30 * 20;

    private HordeMobHelper() {
    }

    /** Impide teletransportar a jugadores a élites, Betitos, La gran buscadora o mobs con instakill. */
    public static boolean canRelocateToPlayer(@Nullable Entity mob) {
        if (mob == null) {
            return false;
        }
        if (mob.getCommandTags().contains(HORDE_ELITE_TAG)) {
            return false;
        }
        if (mob instanceof BetitoEntity) {
            return false;
        }
        if (mob instanceof CisternaHoodedEntity hooded
                && hooded.getVariant() == CisternaHoodedEntity.Variant.BLOATED_BOMBER) {
            return false;
        }
        return !(mob instanceof AntiLonTerryEntity);
    }

    public static void ensureHordeMobGlowing(@Nullable LivingEntity mob) {
        if (mob == null || !mob.isAlive() || mob.isRemoved()) {
            return;
        }
        if (!mob.hasStatusEffect(StatusEffects.GLOWING)) {
            mob.addStatusEffect(new StatusEffectInstance(
                    StatusEffects.GLOWING,
                    StatusEffectInstance.INFINITE,
                    0,
                    false,
                    false,
                    false
            ));
        }
    }
}
