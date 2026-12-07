package pruebano1.modid;

import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import pruebano1.modid.effect.ChromaticShieldStatusEffect;
import pruebano1.modid.effect.ElectrificationStatusEffect;
import pruebano1.modid.effect.EpsteinStatusEffect;
import pruebano1.modid.effect.JeJeStatusEffect;
import pruebano1.modid.effect.RedsStatusEffect;

public class ModEffects {

    public static final RegistryEntry<StatusEffect> EPSTEIN_EFFECT = Registry.registerReference(
            Registries.STATUS_EFFECT,
            Identifier.of(Prueba_no1.MOD_ID, "epstein_effect"),
            new EpsteinStatusEffect()
    );

    public static final RegistryEntry<StatusEffect> JE_JE_EFFECT = Registry.registerReference(
            Registries.STATUS_EFFECT,
            Identifier.of(Prueba_no1.MOD_ID, "je_je"),
            new JeJeStatusEffect()
    );

    public static final RegistryEntry<StatusEffect> CHROMATIC_SHIELD = Registry.registerReference(
            Registries.STATUS_EFFECT,
            Identifier.of(Prueba_no1.MOD_ID, "chromatic_shield"),
            new ChromaticShieldStatusEffect()
                    .addAttributeModifier(
                            EntityAttributes.ARMOR,
                            Identifier.of(Prueba_no1.MOD_ID, "effect.chromatic_shield"),
                            5.0D,
                            EntityAttributeModifier.Operation.ADD_VALUE
                    )
    );

    public static final RegistryEntry<StatusEffect> EFECTO_REDS = Registry.registerReference(
            Registries.STATUS_EFFECT,
            Identifier.of(Prueba_no1.MOD_ID, "efecto_reds"),
            new RedsStatusEffect()
    );

    public static final RegistryEntry<StatusEffect> ELECTRIFICATION = Registry.registerReference(
            Registries.STATUS_EFFECT,
            Identifier.of(Prueba_no1.MOD_ID, "electrification"),
            new ElectrificationStatusEffect()
                    .addAttributeModifier(
                            EntityAttributes.MOVEMENT_SPEED,
                            Identifier.of(Prueba_no1.MOD_ID, "effect.electrification.movement_speed"),
                            -1.0D,
                            EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                    )
                    .addAttributeModifier(
                            EntityAttributes.JUMP_STRENGTH,
                            Identifier.of(Prueba_no1.MOD_ID, "effect.electrification.jump_strength"),
                            -1.0D,
                            EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                    )
                    .addAttributeModifier(
                            EntityAttributes.BLOCK_BREAK_SPEED,
                            Identifier.of(Prueba_no1.MOD_ID, "effect.electrification.block_break_speed"),
                            -1.0D,
                            EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                    )
    );

    public static void registerModEffects() {
        Prueba_no1.LOGGER.info("Registrando efectos de estado personalizados para " + Prueba_no1.MOD_ID);
    }
}
