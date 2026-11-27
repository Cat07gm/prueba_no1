package pruebano1.modid.mixin;

import net.minecraft.entity.attribute.EntityAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Slice;

/**
 * Amplía el límite máximo del atributo armor en vanilla (30.0) hasta 100.0
 * para soportar armaduras que superan la primera barra adicional sin romper
 * la fórmula de reducción de daño de DamageUtil (armor * 0.2F <= 20.0F).
 */
@Mixin(EntityAttributes.class)
public abstract class ArmorAttributeLimitMixin {

    @ModifyConstant(
            method = "<clinit>",
            constant = @Constant(doubleValue = 30.0D),
            slice = @Slice(
                    from = @At(value = "CONSTANT", args = "stringValue=armor"),
                    to = @At(value = "CONSTANT", args = "stringValue=armor_toughness")
            )
    )
    private static double raiseMaxArmorLimit(double original) {
        return 100.0D;
    }
}
