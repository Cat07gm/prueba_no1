package pruebano1.modid.mixin;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.client.ElectrificationClientState;
import pruebano1.modid.client.ElectrifiedRenderStateAccess;
import pruebano1.modid.client.PlayerPoseAnimator;
import pruebano1.modid.client.PocketSlotRenderStateAccess;
import pruebano1.modid.inventory.PlayerPocketSlotAccess;

@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerPoseRendererMixin {

    @Inject(
            method = "updateRenderState(Lnet/minecraft/client/network/AbstractClientPlayerEntity;Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;F)V",
            at = @At("TAIL")
    )
    private void pruebaNo1$updatePlayerPoseState(
            AbstractClientPlayerEntity player,
            PlayerEntityRenderState state,
            float tickDelta,
            CallbackInfo ci
    ) {
        PlayerPoseAnimator.updateState(player, state, tickDelta);
        if (state instanceof PocketSlotRenderStateAccess renderAccess && player instanceof PlayerPocketSlotAccess pocketAccess) {
            ItemStack pocket = pocketAccess.pruebaNo1$getPocketStack();
            ItemStack prev = renderAccess.pruebaNo1$getPocketRenderStack();
            if (pocket.isEmpty()) {
                if (prev == null || !prev.isEmpty()) {
                    renderAccess.pruebaNo1$setPocketRenderStack(ItemStack.EMPTY);
                }
            } else if (prev == null || !ItemStack.areEqual(prev, pocket)) {
                renderAccess.pruebaNo1$setPocketRenderStack(pocket.copy());
            }
        }
        if (state instanceof ElectrifiedRenderStateAccess elecAccess) {
            boolean electrified = ElectrificationClientState.isPlayerElectrified(player);
            elecAccess.pruebaNo1$setElectrified(electrified);
            if (electrified) {
                elecAccess.pruebaNo1$setElectrifiedStrength(ElectrificationClientState.getElectrifiedStrength(player, tickDelta));
                elecAccess.pruebaNo1$setElectrifiedSeed(ElectrificationClientState.getElectrifiedSeed(player));
                elecAccess.pruebaNo1$setElectrifiedAnimTime(ElectrificationClientState.getAnimTime(tickDelta));
            } else {
                elecAccess.pruebaNo1$setElectrifiedStrength(0.0F);
            }
        }
    }

    @Inject(
            method = "getPositionOffset(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;)Lnet/minecraft/util/math/Vec3d;",
            at = @At("RETURN"),
            cancellable = true
    )
    private void pruebaNo1$smoothSneakOffset(
            PlayerEntityRenderState state,
            CallbackInfoReturnable<Vec3d> cir
    ) {
        cir.setReturnValue(PlayerPoseAnimator.adjustSneakPositionOffset(state, cir.getReturnValue()));
    }
}
