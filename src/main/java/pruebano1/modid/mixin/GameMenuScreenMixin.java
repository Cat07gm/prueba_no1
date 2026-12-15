package pruebano1.modid.mixin;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TextWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.client.PauseMenuBannerRenderer;
import pruebano1.modid.client.PerformancePresetManager;
import pruebano1.modid.client.PerformancePresetScreen;
import pruebano1.modid.network.RefreshRenderedBlocksPayload;

@Mixin(GameMenuScreen.class)
public abstract class GameMenuScreenMixin extends Screen {

    @Shadow
    public abstract boolean shouldShowMenu();

    @Unique
    private long pruebaNo1$bannerOpenTimeMs = 0L;

    @Unique
    private boolean pruebaNo1$unfurlSoundPlayed = false;

    @Unique
    private int pruebaNo1$firstButtonY = 78;

    protected GameMenuScreenMixin(Text title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void pruebaNo1$preparePauseBannerLayout(CallbackInfo ci) {
        if (!this.shouldShowMenu()) {
            return;
        }

        int minButtonY = Integer.MAX_VALUE;
        int maxButtonBottom = 0;

        for (Element element : this.children()) {
            if (element instanceof TextWidget textWidget) {
                textWidget.visible = false;
            } else if (element instanceof ClickableWidget widget && widget.visible) {
                if (widget.getY() < minButtonY) {
                    minButtonY = widget.getY();
                }
                int bottom = widget.getY() + widget.getHeight();
                if (bottom > maxButtonBottom) {
                    maxButtonBottom = bottom;
                }
            }
        }

        int desiredMinButtonY = this.height >= 310 ? 88 : 78;
        if (minButtonY < desiredMinButtonY && minButtonY < Integer.MAX_VALUE) {
            int maxAllowedShift = Math.max(0, (this.height - 8) - maxButtonBottom);
            int shift = Math.min(desiredMinButtonY - minButtonY, maxAllowedShift);
            if (shift > 0) {
                for (Element element : this.children()) {
                    if (!(element instanceof TextWidget) && element instanceof ClickableWidget widget && widget.visible) {
                        widget.setY(widget.getY() + shift);
                    }
                }
                minButtonY += shift;
            }
        }

        this.pruebaNo1$firstButtonY = minButtonY < Integer.MAX_VALUE ? minButtonY : 78;
        if (this.pruebaNo1$bannerOpenTimeMs == 0L) {
            this.pruebaNo1$bannerOpenTimeMs = Util.getMeasuringTimeMs();
        }

        if (this.client != null
                && this.client.world != null
                && ClientPlayNetworking.canSend(RefreshRenderedBlocksPayload.ID)) {
            int btnW = 128;
            int btnH = 20;
            int btnX = this.width - btnW - 8;
            int btnY = this.height - btnH - 8;
            this.addDrawableChild(
                    ButtonWidget.builder(Text.literal("Actualizar Bloques"), button -> {
                                int viewDist = this.client != null && this.client.options != null
                                        ? this.client.options.getClampedViewDistance()
                                        : 0;
                                ClientPlayNetworking.send(new RefreshRenderedBlocksPayload(viewDist));
                                if (this.client != null) {
                                    this.client.setScreen(null);
                                    this.client.mouse.lockCursor();
                                }
                            })
                            .dimensions(btnX, btnY, btnW, btnH)
                            .tooltip(Tooltip.of(Text.literal(
                                    "Reconecta ventanas, muros, vallas y escaleras en los chunks cargados (/actualizarbloques)."
                            )))
                            .build()
            );
        }

        if (this.client != null) {
            boolean active = PerformancePresetManager.isPresetActive();
            int perfW = 148;
            int perfH = 20;
            int perfX = 8;
            int perfY = this.height - perfH - 8;
            this.addDrawableChild(
                    ButtonWidget.builder(
                                    Text.literal(active ? "↩ Original Modpack" : "⚡ Optimizar Más FPS"),
                                    button -> {
                                        if (Screen.hasShiftDown()) {
                                            this.client.setScreen(new PerformancePresetScreen((Screen) (Object) this));
                                            return;
                                        }
                                        boolean nowActive;
                                        if (PerformancePresetManager.isPresetActive()) {
                                            PerformancePresetManager.restorePreviousOrDefault(this.client);
                                            nowActive = false;
                                        } else {
                                            PerformancePresetManager.applyRecommendedPreset(this.client);
                                            nowActive = true;
                                        }
                                        button.setMessage(Text.literal(nowActive ? "↩ Original Modpack" : "⚡ Optimizar Más FPS"));
                                        button.setTooltip(Tooltip.of(Text.literal(nowActive
                                                ? "Clic: vuelve exacto al Original del Modpack (10 chunks, Motion Blur). Shift + clic: detalles."
                                                : "Clic: aplica Modo Ultra Bajos Recursos (7 chunks, sin Motion Blur/nubes, culling profundo). Shift + clic: detalles.")));
                                        if (this.client.getSoundManager() != null) {
                                            this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                                        }
                                        if (this.client.player != null) {
                                            this.client.player.sendMessage(
                                                    Text.literal(nowActive
                                                            ? "⚡ Perfil Ultra FPS aplicado (clic de nuevo para volver al Original del Modpack)."
                                                            : "↩ Restaurado a la configuración Original del Modpack.")
                                                            .formatted(nowActive ? Formatting.GREEN : Formatting.YELLOW),
                                                    true
                                            );
                                        }
                                    })
                            .dimensions(perfX, perfY, perfW, perfH)
                            .tooltip(Tooltip.of(Text.literal(active
                                    ? "Clic: vuelve exacto al Original del Modpack (10 chunks, Motion Blur). Shift + clic: detalles."
                                    : "Clic: aplica Modo Ultra Bajos Recursos (7 chunks, sin Motion Blur/nubes, culling profundo). Shift + clic: detalles.")))
                            .build()
            );
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void pruebaNo1$renderPauseBannerTitle(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!this.shouldShowMenu()) {
            return;
        }

        if (!this.pruebaNo1$unfurlSoundPlayed) {
            this.pruebaNo1$unfurlSoundPlayed = true;
            if (this.client != null && this.client.getSoundManager() != null) {
                this.client.getSoundManager().play(PositionedSoundInstance.master(
                        SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1.05F, 0.42F));
                this.client.getSoundManager().play(PositionedSoundInstance.master(
                        SoundEvents.ITEM_BUNDLE_DROP_CONTENTS, 0.95F, 0.35F));
            }
        }

        PauseMenuBannerRenderer.render(context, this.width, this.height, this.pruebaNo1$firstButtonY, this.pruebaNo1$bannerOpenTimeMs);
    }
}
