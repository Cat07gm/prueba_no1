package pruebano1.modid.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.tooltip.TooltipBackgroundRenderer;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.client.Top1TooltipRenderer;
import pruebano1.modid.item.Top1SpecialItemHelper;

@Mixin(TooltipBackgroundRenderer.class)
public abstract class Top1TooltipBackgroundMixin {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private static void pruebaNo1$renderTop1TooltipBackground(
            DrawContext context,
            int x,
            int y,
            int width,
            int height,
            int z,
            @Nullable Identifier texture,
            CallbackInfo ci
    ) {
        if (Top1SpecialItemHelper.TOOLTIP_STYLE_ID.equals(texture)) {
            Top1TooltipRenderer.renderParchmentGoldTooltip(context, x, y, width, height, z);
            ci.cancel();
        } else if (Top1SpecialItemHelper.TONY_COIN_TOOLTIP_STYLE_ID.equals(texture)) {
            Top1TooltipRenderer.renderTonyCoinTooltip(context, x, y, width, height, z);
            ci.cancel();
        }
    }
}
