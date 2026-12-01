package pruebano1.modid.mixin;

import net.minecraft.entity.attribute.EntityAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Slice;

/** Mixin de integración con el motor base. */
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
