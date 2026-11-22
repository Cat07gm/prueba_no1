package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;
import pruebano1.modid.Prueba_no1Client;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;
import pruebano1.modid.mixin.HandledScreenAccessor;

import java.util.List;
import java.util.Locale;

/**
 * Contador dinámico de días del mundo en el cliente:
 * - Insignia interactiva acoplada al GUI del inventario (supervivencia y creativo) con ciclo solar en vivo.
 * - Notificación compacta ("en chico") cada nuevo día.
 * - Estandarte ceremonial ("en grande") cada 10 días sobrevividos (Día 10, 20, 30...).
 */
public final class DayCounterOverlay {

    private static final long TICKS_PER_DAY = 24000L;
    private static final int SMALL_TOAST_TICKS = 76;     // ~3.8 s cada nuevo día
    private static final int MILESTONE_BANNER_TICKS = 130; // ~6.5 s cada 10 días

    private static long lastObservedDay = -1L;
    private static long pendingPopupDay = -1L;

    private static long activePopupDay = -1L;
    private static boolean activePopupMilestone = false;
    private static int activePopupTotalTicks = 0;
    private static int activePopupTicksRemaining = 0;

    private DayCounterOverlay() {
    }

    public static void reset() {
        lastObservedDay = -1L;
        pendingPopupDay = -1L;
        activePopupDay = -1L;
        activePopupMilestone = false;
        activePopupTotalTicks = 0;
        activePopupTicksRemaining = 0;
    }

    public static long getCurrentDay(MinecraftClient client) {
        if (client == null || client.world == null) {
            return 1L;
        }
        long timeOfDay = Math.max(0L, client.world.getTimeOfDay());
        return (timeOfDay / TICKS_PER_DAY) + 1L;
    }

    public static boolean isMilestoneDay(long day) {
        return day >= 10L && (day % 10L == 0L);
    }

    public static void tick(MinecraftClient client) {
        if (client == null || client.world == null || client.player == null) {
            reset();
            return;
        }
        if (client.isPaused()) {
            return;
        }

        if (activePopupTicksRemaining > 0) {
            activePopupTicksRemaining--;
            if (activePopupTicksRemaining <= 0) {
                activePopupDay = -1L;
                activePopupMilestone = false;
                activePopupTotalTicks = 0;
            }
        }

        long timeOfDay = Math.max(0L, client.world.getTimeOfDay());
        long currentDay = (timeOfDay / TICKS_PER_DAY) + 1L;
        long tickInDay = timeOfDay % TICKS_PER_DAY;

        if (lastObservedDay < 0L) {
            lastObservedDay = currentDay;
            // En un mundo recién iniciado (primeros segundos del Día 1), mostrar el aviso inicial en chico
            if (currentDay == 1L && tickInDay < 160L) {
                pendingPopupDay = 1L;
            }
        } else if (currentDay > lastObservedDay) {
            lastObservedDay = currentDay;
            pendingPopupDay = currentDay;
        } else if (currentDay < lastObservedDay) {
            // Reajuste por comandos (/time set 0, etc.) sin disparar falsos positivos
            lastObservedDay = currentDay;
            if (pendingPopupDay > currentDay) {
                pendingPopupDay = -1L;
            }
        }

        boolean blocked = !client.player.isAlive()
                || client.currentScreen instanceof DeathScreen
                || Prueba_no1Client.isInAnyBossCinematic()
                || PlayerDeathKoOverlay.isActive();

        if (!blocked && pendingPopupDay > 0L) {
            long triggerDay = pendingPopupDay;
            pendingPopupDay = -1L;
            startPopup(client, triggerDay);
        }
    }

    private static void startPopup(MinecraftClient client, long day) {
        activePopupDay = day;
        activePopupMilestone = isMilestoneDay(day);
        activePopupTotalTicks = activePopupMilestone ? MILESTONE_BANNER_TICKS : SMALL_TOAST_TICKS;
        activePopupTicksRemaining = activePopupTotalTicks;

        if (client.getSoundManager() != null) {
            if (activePopupMilestone) {
                client.getSoundManager().play(PositionedSoundInstance.master(
                        SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 0.72F));
            } else {
                client.getSoundManager().play(PositionedSoundInstance.master(
                        SoundEvents.BLOCK_BELL_USE, 1.38F, 0.34F));
            }
        }
    }

    /**
     * Renderiza la insignia dinámica del día dentro del GUI de Inventario / Inventario Creativo.
     */
    public static void renderInventoryWidget(Screen screen, DrawContext context, int mouseX, int mouseY, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null || client.textRenderer == null) {
            return;
        }
        if (!(screen instanceof InventoryScreen) && !(screen instanceof CreativeInventoryScreen)) {
            return;
        }
        if (!(screen instanceof HandledScreenAccessor accessor)) {
            return;
        }

        long timeOfDay = Math.max(0L, client.world.getTimeOfDay());
        long day = (timeOfDay / TICKS_PER_DAY) + 1L;
        long tickInDay = timeOfDay % TICKS_PER_DAY;
        float progress = tickInDay / (float) TICKS_PER_DAY;
        boolean milestone = isMilestoneDay(day);

        TextRenderer tr = client.textRenderer;
        Text dayLabel = Text.translatable("hud.prueba_no1.day_counter.day", day);
        int textW = tr.getWidth(dayLabel);

        int iconSize = 12;
        int padLeft = 5;
        int padRight = 7;
        int gap = 5;
        int badgeW = Math.max(76, padLeft + iconSize + gap + textW + padRight);
        int badgeH = 20;

        int guiX = accessor.pruebaNo1$getX();
        int guiY = accessor.pruebaNo1$getY();
        int guiW = accessor.pruebaNo1$getBackgroundWidth();

        int badgeX;
        int badgeY;
        if (screen instanceof CreativeInventoryScreen) {
            // En Creativo hay pestañas encima (guiY - 28 .. guiY): centrar arriba solo si cabe, si no arriba-izquierda
            if (guiY >= 28 + badgeH + 6) {
                badgeX = guiX + (guiW - badgeW) / 2;
                badgeY = guiY - 28 - badgeH - 3;
            } else {
                badgeX = 6;
                badgeY = 6;
            }
        } else {
            // En Supervivencia centrar justo encima del inventario, siguiendo al Libro de Recetas al abrirse/cerrarse
            badgeX = guiX + (guiW - badgeW) / 2;
            badgeY = guiY - badgeH - 4;
            if (badgeY < 3) {
                badgeX = 6;
                badgeY = 6;
            }
        }

        badgeX = MathHelper.clamp(badgeX, 4, Math.max(4, screen.width - badgeW - 4));
        badgeY = MathHelper.clamp(badgeY, 4, Math.max(4, screen.height - badgeH - 4));

        boolean hovered = mouseX >= badgeX && mouseX <= badgeX + badgeW
                && mouseY >= badgeY && mouseY <= badgeY + badgeH;

        int outerBorder = milestone ? EncyclopediaTheme.GOLD_MAIN : (hovered ? EncyclopediaTheme.GOLD_DEEP : EncyclopediaTheme.WOOD_OUTER_BORDER);
        int innerBorder = milestone ? EncyclopediaTheme.SCARLET_MAIN : (hovered ? EncyclopediaTheme.GOLD_MAIN : EncyclopediaTheme.GOLD_DARK);

        // Sombra suave + marco madera oscura Lon Terry + fondo cálido oscuro legible
        context.fill(badgeX + 1, badgeY + 1, badgeX + badgeW + 1, badgeY + badgeH + 1, 0x66000000);
        context.fill(badgeX, badgeY, badgeX + badgeW, badgeY + badgeH, outerBorder);
        context.fill(badgeX + 1, badgeY + 1, badgeX + badgeW - 1, badgeY + badgeH - 1, 0xFF1D120B);
        context.drawBorder(badgeX + 1, badgeY + 1, badgeW - 2, badgeH - 2, innerBorder);

        // Icono celeste dinámico según la hora real del mundo (amanecer / día / atardecer / noche)
        int iconX = badgeX + padLeft;
        int iconY = badgeY + 4;
        drawCelestialIcon(context, iconX, iconY, tickInDay, 255);

        // Título "Día X"
        int contentX = iconX + iconSize + gap;
        int contentW = badgeW - (contentX - badgeX) - padRight;
        int titleColor = milestone ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_PRIMARY;
        context.drawTextWithShadow(tr, dayLabel, contentX, badgeY + 4, titleColor);

        // Barra dinámica del progreso solar dentro del día actual (24 000 ticks)
        int barX = contentX;
        int barY = badgeY + badgeH - 5;
        int barW = Math.max(24, contentW);
        int fillW = Math.max(1, Math.round(barW * MathHelper.clamp(progress, 0.0F, 1.0F)));
        boolean isNight = tickInDay >= 12600L;
        int barFillColor = milestone
                ? EncyclopediaTheme.SCARLET_BRIGHT
                : (isNight ? 0xFF6B8BFF : EncyclopediaTheme.GOLD_MAIN);

        context.fill(barX, barY, barX + barW, barY + 2, 0xFF0E0805);
        context.fill(barX, barY, barX + fillW, barY + 2, barFillColor);

        if (hovered) {
            renderInventoryTooltip(context, tr, mouseX, mouseY, day, tickInDay);
        }
    }

    private static void renderInventoryTooltip(DrawContext context, TextRenderer tr,
                                               int mouseX, int mouseY, long day, long tickInDay) {
        String phaseKey;
        Formatting phaseFormat;
        if (tickInDay < 1500L || tickInDay >= 22500L) {
            phaseKey = "hud.prueba_no1.day_counter.phase.dawn";
            phaseFormat = Formatting.GOLD;
        } else if (tickInDay < 12000L) {
            phaseKey = "hud.prueba_no1.day_counter.phase.day";
            phaseFormat = Formatting.YELLOW;
        } else if (tickInDay < 13800L) {
            phaseKey = "hud.prueba_no1.day_counter.phase.dusk";
            phaseFormat = Formatting.RED;
        } else {
            phaseKey = "hud.prueba_no1.day_counter.phase.night";
            phaseFormat = Formatting.AQUA;
        }

        long totalMinutes = ((tickInDay + 6000L) % TICKS_PER_DAY) * 1440L / TICKS_PER_DAY;
        String clockText = String.format(Locale.ROOT, "%02d:%02d", (int) (totalMinutes / 60L), (int) (totalMinutes % 60L));

        Text header = Text.translatable("hud.prueba_no1.day_counter.day", day)
                .formatted(isMilestoneDay(day) ? Formatting.GOLD : Formatting.WHITE);
        Text phaseLine = Text.translatable(
                "hud.prueba_no1.day_counter.tooltip.phase",
                Text.translatable(phaseKey).formatted(phaseFormat),
                Text.literal(clockText).formatted(Formatting.GRAY)
        ).formatted(Formatting.GRAY);

        Text milestoneLine;
        if (isMilestoneDay(day)) {
            milestoneLine = Text.translatable("hud.prueba_no1.day_counter.tooltip.milestone_today")
                    .formatted(Formatting.LIGHT_PURPLE);
        } else {
            long nextMilestone = ((day / 10L) + 1L) * 10L;
            long remaining = nextMilestone - day;
            milestoneLine = Text.translatable(
                    "hud.prueba_no1.day_counter.tooltip.next_milestone",
                    nextMilestone,
                    remaining + "d"
            ).formatted(Formatting.DARK_AQUA);
        }

        context.drawTooltip(tr, List.of(header, phaseLine, milestoneLine), mouseX, mouseY);
    }

    /**
     * Renderiza el aviso en HUD cuando inicia un día nuevo (chico) o múltiplo de 10 (grande).
     */
    public static void renderHud(DrawContext context, float tickDelta) {
        if (activePopupTicksRemaining <= 0 || activePopupDay <= 0L) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null || client.textRenderer == null
                || (client.options != null && client.options.hudHidden)
                || PlayerDeathKoOverlay.isActive()) {
            return;
        }

        float total = Math.max(1.0F, activePopupTotalTicks);
        float elapsed = (activePopupTotalTicks - activePopupTicksRemaining) + tickDelta;
        float remaining = total - elapsed;

        float fadeIn = activePopupMilestone ? 12.0F : 8.0F;
        float fadeOut = activePopupMilestone ? 24.0F : 16.0F;

        float alpha = 1.0F;
        if (elapsed < fadeIn) {
            alpha = MathHelper.clamp(elapsed / fadeIn, 0.0F, 1.0F);
        } else if (remaining < fadeOut) {
            alpha = MathHelper.clamp(remaining / fadeOut, 0.0F, 1.0F);
        }
        int alphaByte = MathHelper.clamp((int) (alpha * 255.0F), 0, 255);
        if (alphaByte <= 8) {
            return;
        }

        long tickInDay = Math.max(0L, client.world.getTimeOfDay()) % TICKS_PER_DAY;
        if (activePopupMilestone) {
            renderLargeMilestoneBanner(context, client.textRenderer, activePopupDay, tickInDay, elapsed, alpha, alphaByte);
        } else {
            renderSmallDailyToast(context, client.textRenderer, activePopupDay, tickInDay, elapsed, alpha, alphaByte);
        }
    }

    private static void renderSmallDailyToast(DrawContext context, TextRenderer tr,
                                              long day, long tickInDay, float elapsed,
                                              float alpha, int alphaByte) {
        int screenW = context.getScaledWindowWidth();

        float slideT = MathHelper.clamp(elapsed / 8.0F, 0.0F, 1.0F);
        float easedSlide = 1.0F - (1.0F - slideT) * (1.0F - slideT);

        Text title = Text.translatable("hud.prueba_no1.day_counter.day", day);
        Text sub = Text.translatable("hud.prueba_no1.day_counter.new_day_sub");

        float titleScale = 0.95F;
        float subScale = 0.72F;
        int titleW = Math.round(tr.getWidth(title) * titleScale);
        int subW = Math.round(tr.getWidth(sub) * subScale);

        int iconSize = 12;
        int boxW = Math.max(108, 10 + iconSize + 7 + Math.max(titleW, subW) + 12);
        int boxH = 26;
        int bx = (screenW - boxW) / 2;
        int by = Math.round(-6.0F + 16.0F * easedSlide);

        context.fill(bx + 1, by + 1, bx + boxW + 1, by + boxH + 1, withAlpha(0x000000, Math.round(alphaByte * 0.35F)));
        context.fill(bx, by, bx + boxW, by + boxH, withAlpha(EncyclopediaTheme.WOOD_OUTER_BORDER, Math.round(alphaByte * 0.92F)));
        context.fill(bx + 1, by + 1, bx + boxW - 1, by + boxH - 1, withAlpha(0x1C110A, Math.round(alphaByte * 0.88F)));
        context.drawBorder(bx + 1, by + 1, boxW - 2, boxH - 2, withAlpha(EncyclopediaTheme.GOLD_DEEP, alphaByte));

        int iconX = bx + 7;
        int iconY = by + 7;
        drawCelestialIcon(context, iconX, iconY, tickInDay, alphaByte);

        float textCenterX = iconX + iconSize + (boxW - (iconX + iconSize - bx)) / 2.0F - 1.0F;
        drawCenteredScaledText(context, tr, title, textCenterX, by + 4.5F, titleScale,
                withAlpha(EncyclopediaTheme.GOLD_BRIGHT, alphaByte));
        drawCenteredScaledText(context, tr, sub, textCenterX, by + 15.5F, subScale,
                withAlpha(EncyclopediaTheme.CREAM_SECONDARY, alphaByte));
    }

    private static void renderLargeMilestoneBanner(DrawContext context, TextRenderer tr,
                                                   long day, long tickInDay, float elapsed,
                                                   float alpha, int alphaByte) {
        int screenW = context.getScaledWindowWidth();
        int screenH = context.getScaledWindowHeight();

        float popT = MathHelper.clamp(elapsed / 12.0F, 0.0F, 1.0F);
        float popScale = 0.78F + 0.22F * (1.0F - (1.0F - popT) * (1.0F - popT));

        Text title = Text.translatable("hud.prueba_no1.day_counter.milestone_title", day);
        Text sub = Text.translatable("hud.prueba_no1.day_counter.milestone_sub", day);

        float titleScale = 2.15F * popScale;
        float subScale = 0.92F * popScale;
        int titleW = Math.round(tr.getWidth(title) * titleScale);
        int subW = Math.round(tr.getWidth(sub) * subScale);

        int boxW = Math.max(210, Math.min(screenW - 24, Math.max(titleW, subW) + 52));
        int boxH = 54;
        int bx = (screenW - boxW) / 2;
        int by = Math.max(20, Math.round(screenH * 0.14F));

        // Resplandor suave superior e inferior
        int pulse = (int) (Math.sin(elapsed * 0.22F) * 20.0F);
        int bgAlpha = MathHelper.clamp((int) (alpha * 228.0F), 0, 255);
        int borderGoldAlpha = MathHelper.clamp((int) (alpha * (220 + pulse)), 0, 255);

        context.fill(bx + 3, by + 3, bx + boxW + 3, by + boxH + 3, withAlpha(0x000000, Math.round(alphaByte * 0.48F)));
        context.fill(bx, by, bx + boxW, by + boxH, withAlpha(EncyclopediaTheme.WOOD_OUTER_BORDER, bgAlpha));
        context.fillGradient(
                bx + 2, by + 2,
                bx + boxW - 2, by + boxH - 2,
                withAlpha(0x2D160B, bgAlpha),
                withAlpha(0x160A05, bgAlpha)
        );
        context.drawBorder(bx + 1, by + 1, boxW - 2, boxH - 2, withAlpha(EncyclopediaTheme.GOLD_MAIN, borderGoldAlpha));
        context.drawBorder(bx + 3, by + 3, boxW - 6, boxH - 6, withAlpha(EncyclopediaTheme.SCARLET_MAIN, alphaByte));

        // Remaches escarlata y oro en las 4 esquinas del estandarte grande
        int gemGold = withAlpha(EncyclopediaTheme.GOLD_BRIGHT, alphaByte);
        int gemRed = withAlpha(EncyclopediaTheme.SCARLET_BRIGHT, alphaByte);
        drawCornerGem(context, bx + 4, by + 4, gemGold, gemRed);
        drawCornerGem(context, bx + boxW - 9, by + 4, gemGold, gemRed);
        drawCornerGem(context, bx + 4, by + boxH - 9, gemGold, gemRed);
        drawCornerGem(context, bx + boxW - 9, by + boxH - 9, gemGold, gemRed);

        // Iconos solares laterales en los hitos cada 10 días
        if (boxW >= 220) {
            drawCelestialIcon(context, bx + 13, by + (boxH - 12) / 2, tickInDay, alphaByte);
            drawCelestialIcon(context, bx + boxW - 25, by + (boxH - 12) / 2, tickInDay, alphaByte);
        }

        // Filete decorativo dorado entre el título grande y el subtítulo
        int ruleHalfW = Math.min((boxW - 44) / 2, Math.max(48, titleW / 2 + 10));
        int centerX = bx + boxW / 2;
        context.fill(centerX - ruleHalfW, by + 31, centerX + ruleHalfW, by + 32,
                withAlpha(EncyclopediaTheme.GOLD_DEEP, alphaByte));

        drawCenteredScaledText(context, tr, title, centerX, by + 8.0F, titleScale,
                withAlpha(EncyclopediaTheme.GOLD_BRIGHT, alphaByte));
        drawCenteredScaledText(context, tr, sub, centerX, by + 37.0F, subScale,
                withAlpha(EncyclopediaTheme.CREAM_PRIMARY, alphaByte));
    }

    private static void drawCornerGem(DrawContext context, int x, int y, int gold, int red) {
        context.fill(x, y, x + 5, y + 5, gold);
        context.fill(x + 1, y + 1, x + 4, y + 4, red);
    }

    private static void drawCenteredScaledText(DrawContext context, TextRenderer tr,
                                               Text text, float centerX, float y,
                                               float scale, int argbColor) {
        int textW = tr.getWidth(text);
        context.getMatrices().push();
        context.getMatrices().translate(centerX, y, 0.0F);
        context.getMatrices().scale(scale, scale, 1.0F);
        context.drawText(tr, text, -textW / 2, 0, argbColor, true);
        context.getMatrices().pop();
    }

    /**
     * Dibuja un cuadrante pixel-art dinámico de 12x12 que representa el cielo y la posición real del sol/luna.
     */
    private static void drawCelestialIcon(DrawContext context, int x, int y, long tickInDay, int alphaByte) {
        int skyTop;
        int skyBottom;
        if (tickInDay < 1500L || tickInDay >= 22500L) {
            skyTop = 0x45598E;
            skyBottom = 0xE28446;
        } else if (tickInDay < 12000L) {
            skyTop = 0x2F74CF;
            skyBottom = 0x7BC7FF;
        } else if (tickInDay < 13800L) {
            skyTop = 0x3D2554;
            skyBottom = 0xDC5E42;
        } else {
            skyTop = 0x0A0E24;
            skyBottom = 0x1A254F;
        }

        context.fill(x, y, x + 12, y + 12, withAlpha(EncyclopediaTheme.GOLD_DARK, alphaByte));
        context.fillGradient(x + 1, y + 1, x + 11, y + 11,
                withAlpha(skyTop, alphaByte), withAlpha(skyBottom, alphaByte));

        boolean isDayArc = tickInDay < 12600L;
        if (!isDayArc) {
            int star = withAlpha(0xC8DCFF, alphaByte);
            context.fill(x + 2, y + 3, x + 3, y + 4, star);
            context.fill(x + 9, y + 4, x + 10, y + 5, star);
            context.fill(x + 5, y + 2, x + 6, y + 3, star);
        }

        float arc = isDayArc
                ? (tickInDay / 12600.0F)
                : ((tickInDay - 12600L) / 11400.0F);
        arc = MathHelper.clamp(arc, 0.0F, 1.0F);
        int cx = x + 2 + Math.round(arc * 5.0F);
        int cy = y + 7 - Math.round(MathHelper.sin(arc * (float) Math.PI) * 5.0F);

        if (isDayArc) {
            context.fill(cx, cy, cx + 3, cy + 3, withAlpha(0xFFD84A, alphaByte));
            context.fill(cx + 1, cy + 1, cx + 2, cy + 2, withAlpha(0xFFF6B0, alphaByte));
        } else {
            context.fill(cx, cy, cx + 3, cy + 3, withAlpha(0xD8E4FA, alphaByte));
            context.fill(cx + 2, cy, cx + 3, cy + 1, withAlpha(skyTop, alphaByte));
        }
    }

    private static int withAlpha(int rgbOrArgb, int alphaByte) {
        return ((alphaByte & 0xFF) << 24) | (rgbOrArgb & 0x00FFFFFF);
    }
}
