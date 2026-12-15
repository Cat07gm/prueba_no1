package pruebano1.modid.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;

/**
 * Pantalla amigable para aplicar o revertir en 1 clic el perfil recomendado de FPS (Sodium + Video).
 */
public class PerformancePresetScreen extends Screen {

    @Nullable
    private final Screen parent;

    private int boxX;
    private int boxY;
    private int boxW;
    private int boxH;

    public PerformancePresetScreen(@Nullable Screen parent) {
        super(Text.literal("Rendimiento Recomendado"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        super.init();
        this.boxW = Math.min(416, this.width - 24);
        this.boxH = Math.min(242, this.height - 24);
        this.boxX = (this.width - this.boxW) / 2;
        this.boxY = (this.height - this.boxH) / 2;

        boolean active = PerformancePresetManager.isPresetActive();
        int btnW = this.boxW - 36;
        int btnX = this.boxX + 18;
        int primaryY = this.boxY + this.boxH - (active ? 80 : 56);

        if (!active) {
            this.addDrawableChild(ButtonWidget.builder(
                            Text.literal("⚡ Optimizar Más FPS (Ultra Bajos Recursos)").formatted(Formatting.GOLD),
                            button -> applyAndClose()
                    )
                    .dimensions(btnX, primaryY, btnW, 22)
                    .build());
        } else {
            this.addDrawableChild(ButtonWidget.builder(
                            Text.literal("↩ Establecer Original del Modpack").formatted(Formatting.AQUA),
                            button -> restoreAndClose()
                    )
                    .dimensions(btnX, primaryY, btnW, 22)
                    .build());

            this.addDrawableChild(ButtonWidget.builder(
                            Text.literal("⚡ Reaplicar Perfil Ultra FPS"),
                            button -> applyAndClose()
                    )
                    .dimensions(btnX, primaryY + 26, btnW, 20)
                    .build());
        }

        int halfW = (btnW - 8) / 2;
        int footerY = this.boxY + this.boxH - 28;
        this.addDrawableChild(ButtonWidget.builder(
                        Text.literal("Ahora no"),
                        button -> close()
                )
                .dimensions(btnX, footerY, halfW, 20)
                .build());

        this.addDrawableChild(ButtonWidget.builder(
                        Text.literal("No volver a sugerir"),
                        button -> {
                            PerformancePresetManager.dismissPrompt();
                            close();
                        })
                .dimensions(btnX + halfW + 8, footerY, halfW, 20)
                .build());
    }

    private void applyAndClose() {
        if (this.client == null) {
            return;
        }
        PerformancePresetManager.applyRecommendedPreset(this.client);
        playClick();
        if (this.client.player != null) {
            this.client.player.sendMessage(
                    Text.literal("⚡ Perfil Ultra Bajos Recursos aplicado (puedes volver al Original del Modpack en ESC).").formatted(Formatting.GREEN),
                    true
            );
        }
        close();
    }

    private void restoreAndClose() {
        if (this.client == null) {
            return;
        }
        PerformancePresetManager.restorePreviousOrDefault(this.client);
        playClick();
        if (this.client.player != null) {
            this.client.player.sendMessage(
                    Text.literal("↩ Configuración restaurada exactamente al Original del Modpack.").formatted(Formatting.YELLOW),
                    true
            );
        }
        close();
    }

    private void playClick() {
        if (this.client != null && this.client.getSoundManager() != null) {
            this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        // Evita que Screen.render aplique el shader applyBlur() encima del pergamino y los textos.
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fillGradient(0, 0, this.width, this.height, 0xCC120A06, 0xE60B0604);

        // Marco de madera + fondo pergamino cálido + cabecera oscura nítida
        context.fill(this.boxX - 3, this.boxY - 3, this.boxX + this.boxW + 3, this.boxY + this.boxH + 3, EncyclopediaTheme.WOOD_OUTER_BORDER);
        context.fill(this.boxX - 1, this.boxY - 1, this.boxX + this.boxW + 1, this.boxY + this.boxH + 1, EncyclopediaTheme.GOLD_MAIN);
        context.fill(this.boxX, this.boxY, this.boxX + this.boxW, this.boxY + this.boxH, EncyclopediaTheme.PARCHMENT_BASE);
        context.fill(this.boxX + 4, this.boxY + 4, this.boxX + this.boxW - 4, this.boxY + 48, 0xFF231710);
        context.fill(this.boxX + 4, this.boxY + 47, this.boxX + this.boxW - 4, this.boxY + 48, EncyclopediaTheme.GOLD_MAIN);
        context.drawBorder(this.boxX + 3, this.boxY + 3, this.boxW - 6, this.boxH - 6, EncyclopediaTheme.PARCHMENT_BORDER);

        int cx = this.boxX + this.boxW / 2;
        int y = this.boxY + 13;

        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("⚡ Optimización del Modpack (Más FPS / Original)").formatted(Formatting.GOLD, Formatting.BOLD),
                cx, y, 0xFFFFFFFF
        );
        y += 16;

        String detected = this.textRenderer.trimToWidth(
                PerformancePresetManager.getDetectedOptimizationSummary(),
                this.boxW - 28
        );
        Text status = Text.literal(detected).formatted(
                PerformancePresetManager.isSodiumLoaded() ? Formatting.GREEN : Formatting.GOLD,
                Formatting.BOLD
        );
        context.drawCenteredTextWithShadow(this.textRenderer, status, cx, y, 0xFFFFFFFF);
        y = this.boxY + 55;

        String stateStr = PerformancePresetManager.isPresetActive()
                ? "Estado actual: Perfil Ultra Bajos Recursos ACTIVO"
                : "Estado actual: Original del Modpack";
        int stateColor = PerformancePresetManager.isPresetActive() ? 0xFF0E647A : 0xFF4A3321;
        int stateW = this.textRenderer.getWidth(stateStr);
        context.drawText(
                this.textRenderer,
                Text.literal(stateStr).formatted(Formatting.BOLD),
                cx - stateW / 2,
                y,
                stateColor,
                false
        );
        y += 13;

        context.fill(this.boxX + 16, y, this.boxX + this.boxW - 16, y + 1, EncyclopediaTheme.PARCHMENT_RULE);
        y += 7;

        int lx = this.boxX + 18;
        int maxLineW = this.boxW - 40;
        context.drawText(this.textRenderer, Text.literal("Qué cambia al activar Más FPS:").formatted(Formatting.BOLD), lx, y, EncyclopediaTheme.INK_TITLE, false);
        y += 13;
        context.drawText(this.textRenderer, this.textRenderer.trimToWidth("• 7 chunks de visión, sin Motion Blur ni desenfoque de menús.", maxLineW), lx + 4, y, EncyclopediaTheme.INK_BODY, false);
        y += 11;
        context.drawText(this.textRenderer, this.textRenderer.trimToWidth("• Apaga nubes, shaders Iris y partículas ambientales pesadas.", maxLineW), lx + 4, y, EncyclopediaTheme.INK_BODY, false);
        y += 11;
        context.drawText(this.textRenderer, this.textRenderer.trimToWidth("• Culling profundo (EntityCulling 64m / MoreCulling) y hojas rápidas.", maxLineW), lx + 4, y, EncyclopediaTheme.INK_BODY, false);
        y += 11;
        context.drawText(this.textRenderer, this.textRenderer.trimToWidth("• Al pulsar Original regresa exacto a los ajustes base del modpack.", maxLineW), lx + 4, y, EncyclopediaTheme.INK_BODY, false);

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }
}
