package pruebano1.modid.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.item.ItemGroup;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.inventory.PocketSlotInventory;

/**
 * Integra el Slot de Bolsillo en la pestaña de Supervivencia del Inventario Creativo
 * junto a la ranura del escudo (x=16, y=20) y evita que quede desplazado sobre la barra rápida.
 */
@Mixin(CreativeInventoryScreen.class)
public abstract class CreativeInventoryScreenPocketMixin extends Screen {

    @Shadow
    private static ItemGroup selectedTab;

    protected CreativeInventoryScreenPocketMixin(Text title) {
        super(title);
    }

    @Inject(method = "setSelectedTab", at = @At("TAIL"))
    private void pruebaNo1$positionPocketSlotInCreativeTab(ItemGroup group, CallbackInfo ci) {
        if (group == null || group.getType() != ItemGroup.Type.INVENTORY) {
            return;
        }
        HandledScreen<?> screen = (HandledScreen<?>) (Object) this;
        for (Slot slot : screen.getScreenHandler().slots) {
            if (slot.inventory instanceof PocketSlotInventory) {
                ((SlotAccessor) slot).pruebaNo1$setX(16);
                ((SlotAccessor) slot).pruebaNo1$setY(20);
            }
        }
    }

    @Inject(method = "drawBackground", at = @At("TAIL"))
    private void pruebaNo1$drawCreativePocketSlotFrame(DrawContext context, float delta, int mouseX, int mouseY, CallbackInfo ci) {
        if (selectedTab == null || selectedTab.getType() != ItemGroup.Type.INVENTORY) {
            return;
        }
        HandledScreenAccessor accessor = (HandledScreenAccessor) this;
        int sx = accessor.pruebaNo1$getX() + 15;
        int sy = accessor.pruebaNo1$getY() + 19;

        context.fill(sx, sy, sx + 18, sy + 18, 0xFF8B8B8B);
        context.fill(sx, sy, sx + 17, sy + 1, 0xFF373737);
        context.fill(sx, sy, sx + 1, sy + 17, 0xFF373737);
        context.fill(sx + 1, sy + 17, sx + 18, sy + 18, 0xFFFFFFFF);
        context.fill(sx + 17, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF);
    }
}
