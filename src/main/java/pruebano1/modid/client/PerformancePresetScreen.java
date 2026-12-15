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
        this.boxW = Math.min(392, this.width - 24);
        this.boxH = Math.min(228, this.height - 24);
        this.boxX = (this.width - this.boxW) / 2;
        this.boxY = (this.height - this.boxH) / 2;

        boolean active = PerformancePresetManager.isPresetActive();
        int btnW = this.boxW - 36;
        int btnX = this.boxX + 18;
        int primaryY = this.boxY + this.boxH - (active ? 80 : 56);

        if (!active) {
            this.addDrawableChild(ButtonWidget.builder(
                            Text.literal("⚡ Aplicar Rendimiento Óptimo (1 Clic)").formatted(Formatting.GOLD),
                            button -> applyAndClose()
                    )
                    .dimensions(btnX, primaryY, btnW, 22)
                    .build());
        } else {
            this.addDrawableChild(ButtonWidget.builder(
                            Text.literal("↩ Restaurar Configuración Predeterminada / Anterior").formatted(Formatting.AQUA),
                            button -> restoreAndClose()
                    )
                    .dimensions(btnX, primaryY, btnW, 22)
                    .build());

            this.addDrawableChild(ButtonWidget.builder(
                            Text.literal("⚡ Reaplicar Perfil Óptimo"),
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
                    Text.literal("⚡ Configuración óptima aplicada (puedes revertirla en ESC).").formatted(Formatting.GREEN),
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
                    Text.literal("↩ Configuración gráfica restaurada a tus valores previos.").formatted(Formatting.YELLOW),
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
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0xAA090605);

        // Marco de madera + fondo pergamino cálido
        context.fill(this.boxX - 3, this.boxY - 3, this.boxX + this.boxW + 3, this.boxY + this.boxH + 3, EncyclopediaTheme.WOOD_OUTER_BORDER);
        context.fill(this.boxX - 1, this.boxY - 1, this.boxX + this.boxW + 1, this.boxY + this.boxH + 1, EncyclopediaTheme.GOLD_MAIN);
        context.fill(this.boxX, this.boxY, this.boxX + this.boxW, this.boxY + this.boxH, EncyclopediaTheme.PARCHMENT_BASE);
        context.drawBorder(this.boxX + 3, this.boxY + 3, this.boxW - 6, this.boxH - 6, EncyclopediaTheme.PARCHMENT_BORDER);

        int cx = this.boxX + this.boxW / 2;
        int y = this.boxY + 13;

        context.drawCenteredTextWithShadow(
                this.textRenderer,
                Text.literal("⚡ Rendimiento Recomendado (Sodium + Video)").formatted(Formatting.GOLD, Formatting.BOLD),
                cx, y, 0xFFFFFFFF
        );
        y += 16;

        boolean sodium = PerformancePresetManager.isSodiumLoaded();
        Text status = sodium
                ? Text.literal("Sodium detectado: optimización completa disponible").formatted(Formatting.DARK_GREEN, Formatting.BOLD)
                : Text.literal("Sodium no detectado: se optimizarán gráficos base (instalar Sodium da más FPS)").formatted(Formatting.GOLD);
        context.drawCenteredTextWithShadow(this.textRenderer, status, cx, y, 0xFFFFFFFF);
        y += 14;

        if (PerformancePresetManager.isPresetActive()) {
            context.drawCenteredTextWithShadow(
                    this.textRenderer,
                    Text.literal("Estado actual: Perfil Óptimo ACTIVO").formatted(Formatting.DARK_AQUA, Formatting.BOLD),
                    cx, y, 0xFFFFFFFF
            );
            y += 14;
        }

        context.fill(this.boxX + 16, y, this.boxX + this.boxW - 16, y + 1, EncyclopediaTheme.PARCHMENT_RULE);
        y += 8;

        int lx = this.boxX + 18;
        context.drawText(this.textRenderer, Text.literal("Ajustes recomendados sin arruinar la calidad:").formatted(Formatting.BOLD), lx, y, EncyclopediaTheme.INK_TITLE, false);
        y += 14;
        context.drawText(this.textRenderer, Text.literal("• Renderizado a 8 chunks y simulación a 6 chunks."), lx + 4, y, EncyclopediaTheme.INK_BODY, false);
        y += 12;
        context.drawText(this.textRenderer, Text.literal("• Sodium: culling de entidades, caras ocultas, niebla y texturas."), lx + 4, y, EncyclopediaTheme.INK_BODY, false);
        y += 12;
        context.drawText(this.textRenderer, Text.literal("• Hojas/nubes rápidas, menos partículas y 75% distancia de entidades."), lx + 4, y, EncyclopediaTheme.INK_BODY, false);
        y += 12;
        context.drawText(this.textRenderer, Text.literal("• Mantiene iluminación suave activa y se revierte en 1 clic desde ESC."), lx + 4, y, EncyclopediaTheme.INK_BODY, false);

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }
}
