package pruebano1.modid.mixin;

import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.client.PlayerPoseAnimator;

/** Mixin de integración con el motor base. */
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemConsumeAnimationMixin {

    @Inject(
            method = "applyEatOrDrinkTransformation(Lnet/minecraft/client/util/math/MatrixStack;FLnet/minecraft/util/Arm;Lnet/minecraft/item/ItemStack;Lnet/minecraft/entity/player/PlayerEntity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void pruebaNo1$applyVanillaPlusEatOrDrink(
            MatrixStack matrices,
            float tickDelta,
            Arm arm,
            ItemStack stack,
            PlayerEntity player,
            CallbackInfo ci
    ) {
        if (PlayerPoseAnimator.applyFirstPersonConsumeTransform(matrices, tickDelta, arm, stack, player)) {
            ci.cancel();
        }
    }
}
