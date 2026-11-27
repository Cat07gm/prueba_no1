package pruebano1.modid.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.client.ArmorOverflowHudRenderer;

/**
 * Superpone los contornos de rareza en los iconos de armadura del HUD cuando
 * el jugador supera el límite visible vanilla de 20 puntos (10 iconos).
 */
@Mixin(InGameHud.class)
public abstract class ArmorHudOverlayMixin {

    @Inject(method = "renderArmor", at = @At("TAIL"))
    private static void pruebaNo1$renderOverflowArmorOutlines(
            DrawContext context,
            PlayerEntity player,
            int i,
            int j,
            int k,
            int x,
            CallbackInfo ci
    ) {
        ArmorOverflowHudRenderer.renderOverflowOutlines(context, player, i, j, k, x);
    }
}
