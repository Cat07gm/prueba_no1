package pruebano1.modid.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.client.CreeperShieldPortalWidget;
import pruebano1.modid.client.encyclopedia.BlueBossBookButtonWidget;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenPocketMixin extends Screen {

    @Unique
    @Nullable
    private BlueBossBookButtonWidget pruebaNo1$blueBossBookButton;

    @Unique
    @Nullable
    private CreeperShieldPortalWidget pruebaNo1$creeperShieldPortal;

    protected InventoryScreenPocketMixin(Text title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void pruebaNo1$addBlueBossBookButton(CallbackInfo ci) {
        if (this.client == null || this.client.interactionManager == null || this.client.interactionManager.hasCreativeInventory()) {
            this.pruebaNo1$blueBossBookButton = null;
            this.pruebaNo1$creeperShieldPortal = null;
            return;
        }
        HandledScreenAccessor accessor = (HandledScreenAccessor) this;
        int bx = accessor.pruebaNo1$getX() + 128;
        int by = this.height / 2 - 22;
        this.pruebaNo1$blueBossBookButton = new BlueBossBookButtonWidget(bx, by);
        this.addDrawableChild(this.pruebaNo1$blueBossBookButton);
        this.pruebaNo1$creeperShieldPortal = new CreeperShieldPortalWidget(accessor.pruebaNo1$getX() + 152, by);
        this.addDrawableChild(this.pruebaNo1$creeperShieldPortal);
    }

    @Inject(method = "onRecipeBookToggled", at = @At("TAIL"))
    private void pruebaNo1$syncBlueBookOnToggle(CallbackInfo ci) {
        pruebaNo1$updateBlueBookPosition();
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void pruebaNo1$syncBlueBookOnRender(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        pruebaNo1$updateBlueBookPosition();
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void pruebaNo1$renderCreeperPortalTooltip(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (this.pruebaNo1$creeperShieldPortal != null && this.pruebaNo1$creeperShieldPortal.isHovered()) {
            context.drawTooltip(this.textRenderer, this.pruebaNo1$creeperShieldPortal.buildTooltipLines(), mouseX, mouseY);
        }
    }

    @Unique
    private void pruebaNo1$updateBlueBookPosition() {
        HandledScreenAccessor accessor = (HandledScreenAccessor) this;
        int by = this.height / 2 - 22;
        if (this.pruebaNo1$blueBossBookButton != null) {
            this.pruebaNo1$blueBossBookButton.setPosition(accessor.pruebaNo1$getX() + 128, by);
        }
        if (this.pruebaNo1$creeperShieldPortal != null) {
            this.pruebaNo1$creeperShieldPortal.setPosition(accessor.pruebaNo1$getX() + 152, by);
        }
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
