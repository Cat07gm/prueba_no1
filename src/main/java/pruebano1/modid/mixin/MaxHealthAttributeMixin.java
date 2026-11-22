package pruebano1.modid.mixin;

import net.minecraft.entity.attribute.EntityAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Slice;

/**
 * Amplia el limite maximo de vida en vanilla (1024.0) para que los jefes con mas de 1024 HP
 * y su escalado multijugador mantengan su vida real.
 */
@Mixin(EntityAttributes.class)
public abstract class MaxHealthAttributeMixin {

    @ModifyConstant(
            method = "<clinit>",
            constant = @Constant(doubleValue = 1024.0D),
            slice = @Slice(
                    from = @At(value = "CONSTANT", args = "stringValue=max_health"),
                    to = @At(value = "CONSTANT", args = "stringValue=mining_efficiency")
            )
    )
    private static double raiseMaxHealthLimit(double original) {
        return 100000.0D;
    }
}
