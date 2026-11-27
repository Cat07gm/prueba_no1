package pruebano1.modid.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Dibuja el marco clásico 18x18 de la ranura adicional de Bolsillo justo arriba de la ranura del escudo.
 */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenPocketMixin extends Screen {

    protected InventoryScreenPocketMixin(Text title) {
        super(title);
    }

    @Inject(method = "drawBackground", at = @At("TAIL"))
    private void pruebaNo1$drawPocketSlotFrame(DrawContext context, float delta, int mouseX, int mouseY, CallbackInfo ci) {
        HandledScreenAccessor accessor = (HandledScreenAccessor) this;
        int sx = accessor.pruebaNo1$getX() + 76;
        int sy = accessor.pruebaNo1$getY() + 43;

        context.fill(sx, sy, sx + 18, sy + 18, 0xFF8B8B8B);
        context.fill(sx, sy, sx + 17, sy + 1, 0xFF373737);
        context.fill(sx, sy, sx + 1, sy + 17, 0xFF373737);
        context.fill(sx + 1, sy + 17, sx + 18, sy + 18, 0xFFFFFFFF);
        context.fill(sx + 17, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF);
    }
}
