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
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import pruebano1.modid.Prueba_no1Client;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;
import pruebano1.modid.mixin.HandledScreenAccessor;
import pruebano1.modid.world.WorldDayDifficultyManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class DayCounterOverlay {

    private static final long TICKS_PER_DAY = 24000L;
    private static final int SMALL_TOAST_TICKS = 76;     // ~3.8 s cada nuevo día
    private static final int MILESTONE_BANNER_TICKS = 130; // ~6.5 s cada 10 días
    private static final int TOP_ROD_HEIGHT = 5;
    private static final int BANNER_TIP_HEIGHT = 26;

    private static long lastObservedDay = -1L;
    private static long pendingPopupDay = -1L;

    private static long activePopupDay = -1L;
    private static boolean activePopupMilestone = false;
    private static int activePopupTotalTicks = 0;
    private static int activePopupTicksRemaining = 0;

    private static boolean bannerExpanded = false;
    private static float bannerUnrollProgress = 0.0F;
    private static long lastBannerAnimTimeMs = 0L;
    private static int bannerScrollOffset = 0;
    private static int maxBannerScrollOffset = 0;
    private static boolean swallowNextRelease = false;

    private static int lastBadgeX = 0;
    private static int lastBadgeY = 0;
    private static int lastBadgeW = 0;
    private static int lastBadgeH = 0;

    private static int lastBannerX = 0;
    private static int lastBannerTopY = 0;
    private static int lastBannerW = 0;
    private static int lastBannerBodyH = 0;
    private static int lastBannerTipH = 0;

    private static long cachedPopupDay = -1L;
    private static boolean cachedPopupMilestone = false;
    private static Text cachedPopupTitle = null;
    private static Text cachedPopupSub = null;
    private static Text cachedPopupEvent = null;

    private static long cachedBannerDay = Long.MIN_VALUE;
    private static int cachedBannerConnected = -1;
    private static int cachedBannerTextW = -1;
    private static String cachedBannerLang = "";
    private static List<OrderedText> cachedDailyLines = List.of();
    private static List<OrderedText> cachedPlayerLines = List.of();
    private static List<OrderedText> cachedFooterLines = List.of();
    private static List<BannerEventEntry> cachedEventEntries = List.of();
    private static List<BannerEventEntry> cachedCompactEventEntries = List.of();
    private static int cachedEventsCount = 0;
    private static int cachedNaturalEventsH = 16;
    private static int cachedCompactEventsH = 16;
    private static int cachedFooterColor = 0xFF7BE0D8;

    private DayCounterOverlay() {
    }

    public static void reset() {
        lastObservedDay = -1L;
        pendingPopupDay = -1L;
        activePopupDay = -1L;
        activePopupMilestone = false;
        activePopupTotalTicks = 0;
        activePopupTicksRemaining = 0;
        cachedPopupDay = -1L;
        cachedPopupMilestone = false;
        cachedPopupTitle = null;
        cachedPopupSub = null;
        cachedPopupEvent = null;
        cachedBannerDay = Long.MIN_VALUE;
        cachedDailyLines = List.of();
        cachedPlayerLines = List.of();
        cachedFooterLines = List.of();
        cachedEventEntries = List.of();
        bannerExpanded = false;
        onInventoryClosed();
    }

    public static void onInventoryClosed() {
        boolean wasExpanded = bannerExpanded;
        bannerExpanded = false;
        if (wasExpanded) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null && client.world != null && client.player != null) {
                playBannerCloseSound();
            }
        }
        bannerUnrollProgress = 0.0F;
        lastBannerAnimTimeMs = 0L;
        bannerScrollOffset = 0;
        maxBannerScrollOffset = 0;
        swallowNextRelease = false;
        lastBadgeX = 0;
        lastBadgeY = 0;
        lastBadgeW = 0;
        lastBadgeH = 0;
        lastBannerX = 0;
        lastBannerTopY = 0;
        lastBannerW = 0;
        lastBannerBodyH = 0;
        lastBannerTipH = 0;
    }

    public static boolean isInventoryTargetScreen(Screen screen) {
        return screen instanceof InventoryScreen || screen instanceof CreativeInventoryScreen;
    }

    public static boolean isPointOverBadge(Screen screen, double mouseX, double mouseY) {
        if (!isInventoryTargetScreen(screen) || lastBadgeW <= 0 || lastBadgeH <= 0) {
            return false;
        }
        return mouseX >= lastBadgeX && mouseX <= lastBadgeX + lastBadgeW
                && mouseY >= lastBadgeY && mouseY <= lastBadgeY + lastBadgeH;
    }

    public static boolean isPointOverOpenBanner(Screen screen, double mouseX, double mouseY) {
        if (!isInventoryTargetScreen(screen) || bannerUnrollProgress <= 0.02F || lastBannerW <= 0) {
            return false;
        }
        if (mouseX >= lastBannerX - 5 && mouseX <= lastBannerX + lastBannerW + 5
                && mouseY >= lastBannerTopY && mouseY <= lastBannerTopY + TOP_ROD_HEIGHT) {
            return true;
        }
        int bodyTopY = lastBannerTopY + TOP_ROD_HEIGHT;
        int bodyBottomY = bodyTopY + lastBannerBodyH;
        if (mouseY >= bodyTopY && mouseY <= bodyBottomY + lastBannerTipH) {
            int relY = (int) Math.floor(mouseY) - bodyBottomY;
            int inset = silhouetteInset(relY, lastBannerW, lastBannerTipH);
            return mouseX >= lastBannerX + inset && mouseX <= lastBannerX + lastBannerW - inset;
        }
        return false;
    }

    public static boolean onInventoryMouseClick(Screen screen, double mouseX, double mouseY, int button) {
        if (!isInventoryTargetScreen(screen)) {
            return false;
        }
        if (isPointOverBadge(screen, mouseX, mouseY)) {
            if (button == 0) {
                bannerExpanded = !bannerExpanded;
                bannerScrollOffset = 0;
                if (bannerExpanded) {
                    playBannerOpenSound();
                } else {
                    playBannerCloseSound();
                }
            }
            swallowNextRelease = true;
            return true;
        }
        if (isPointOverOpenBanner(screen, mouseX, mouseY)) {
            int bodyBottomY = lastBannerTopY + TOP_ROD_HEIGHT + lastBannerBodyH;
            if (button == 0 && mouseY >= bodyBottomY) {
                bannerExpanded = false;
                playBannerCloseSound();
            }
            swallowNextRelease = true;
            return true;
        }
        if (bannerExpanded && button == 0) {
            bannerExpanded = false;
            playBannerCloseSound();
            swallowNextRelease = false;
        }
        return false;
    }

    public static boolean onInventoryMouseRelease(Screen screen, double mouseX, double mouseY, int button) {
        if (swallowNextRelease) {
            swallowNextRelease = false;
            return true;
        }
        return isPointOverOpenBanner(screen, mouseX, mouseY);
    }

    public static boolean onInventoryMouseScroll(Screen screen, double mouseX, double mouseY, double verticalAmount) {
        if (!isPointOverOpenBanner(screen, mouseX, mouseY)) {
            return false;
        }
        if (maxBannerScrollOffset > 0 && verticalAmount != 0.0D) {
            int delta = (int) Math.round(verticalAmount * 14.0D);
            bannerScrollOffset = MathHelper.clamp(bannerScrollOffset - delta, 0, maxBannerScrollOffset);
        }
        return true;
    }

    private static void playBannerOpenSound() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.getSoundManager() != null) {
            client.getSoundManager().play(PositionedSoundInstance.master(
                    SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1.05F, 1.0F));
            client.getSoundManager().play(PositionedSoundInstance.master(
                    SoundEvents.ITEM_BUNDLE_DROP_CONTENTS, 0.95F, 0.85F));
        }
    }

    private static void playBannerCloseSound() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.getSoundManager() != null) {
            client.getSoundManager().play(PositionedSoundInstance.master(
                    SoundEvents.UI_LOOM_TAKE_RESULT, 0.88F, 0.95F));
            client.getSoundManager().play(PositionedSoundInstance.master(
                    SoundEvents.ITEM_BOOK_PUT, 0.92F, 1.0F));
        }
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

    public static int getActiveHudBottomY(int screenH) {
        if (activePopupTicksRemaining <= 0 || activePopupDay <= 0L) {
            return 0;
        }
        if (activePopupMilestone) {
            int boxH = cachedPopupEvent != null ? 66 : 54;
            return Math.max(20, Math.round(screenH * 0.14F)) + boxH;
        }
        return 36;
    }

    public static void tick(MinecraftClient client) {
        if (client == null || client.world == null || client.player == null) {
            reset();
            return;
        }
        if (!isInventoryTargetScreen(client.currentScreen)
                && (bannerExpanded || bannerUnrollProgress > 0.0F || lastBadgeW > 0)) {
            onInventoryClosed();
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

    public static void renderInventoryWidget(Screen screen, DrawContext context, int mouseX, int mouseY, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null || client.textRenderer == null) {
            return;
        }
        if (!isInventoryTargetScreen(screen)) {
            return;
        }
        if (!(screen instanceof HandledScreenAccessor accessor)) {
            return;
        }

        long nowMs = Util.getMeasuringTimeMs();
        float dtSec = lastBannerAnimTimeMs == 0L
                ? 0.0F
                : MathHelper.clamp((nowMs - lastBannerAnimTimeMs) / 1000.0F, 0.0F, 0.08F);
        lastBannerAnimTimeMs = nowMs;
        if (bannerExpanded && bannerUnrollProgress < 1.0F) {
            bannerUnrollProgress = Math.min(1.0F, bannerUnrollProgress + (dtSec > 0.0F ? dtSec / 0.24F : 0.08F));
        } else if (!bannerExpanded && bannerUnrollProgress > 0.0F) {
            bannerUnrollProgress = Math.max(0.0F, bannerUnrollProgress - (dtSec > 0.0F ? dtSec / 0.18F : 0.10F));
        }

        long timeOfDay = Math.max(0L, client.world.getTimeOfDay());
        long day = (timeOfDay / TICKS_PER_DAY) + 1L;
        long tickInDay = timeOfDay % TICKS_PER_DAY;
        float progress = tickInDay / (float) TICKS_PER_DAY;
        boolean milestone = isMilestoneDay(day);

        int diffLevel = WorldDayDifficultyManager.getDifficultyLevel(day);
        TextRenderer tr = client.textRenderer;
        Text dayLabel = Text.translatable("hud.prueba_no1.day_counter.badge", day, diffLevel);
        int textW = tr.getWidth(dayLabel);

        int iconSize = 12;
        int padLeft = 5;
        int padRight = 6;
        int gap = 5;
        int chevronGap = 5;
        int chevronW = 5;
        int contentOffsetX = padLeft + iconSize + gap;
        int badgeW = Math.max(86, contentOffsetX + textW + chevronGap + chevronW + padRight);
        int badgeH = 20;

        int guiX = accessor.pruebaNo1$getX();
        int guiY = accessor.pruebaNo1$getY();
        int guiW = accessor.pruebaNo1$getBackgroundWidth();

        int badgeX;
        int badgeY;
        if (screen instanceof CreativeInventoryScreen) {
            if (guiY >= 28 + badgeH + 6) {
                badgeX = guiX + (guiW - badgeW) / 2;
                badgeY = guiY - 28 - badgeH - 3;
            } else {
                badgeX = 6;
                badgeY = 6;
            }
        } else {
            badgeX = guiX + (guiW - badgeW) / 2;
            badgeY = guiY - badgeH - 4;
            if (badgeY < 3) {
                badgeX = 6;
                badgeY = 6;
            }
        }

        badgeX = MathHelper.clamp(badgeX, 4, Math.max(4, screen.width - badgeW - 4));
        badgeY = MathHelper.clamp(badgeY, 4, Math.max(4, screen.height - badgeH - 4));

        lastBadgeX = badgeX;
        lastBadgeY = badgeY;
        lastBadgeW = badgeW;
        lastBadgeH = badgeH;

        boolean hovered = mouseX >= badgeX && mouseX <= badgeX + badgeW
                && mouseY >= badgeY && mouseY <= badgeY + badgeH;

        if (bannerUnrollProgress > 0.01F) {
            float easedUnroll = bannerExpanded
                    ? (1.0F - (1.0F - bannerUnrollProgress) * (1.0F - bannerUnrollProgress) * (1.0F - bannerUnrollProgress))
                    : (bannerUnrollProgress * bannerUnrollProgress * (3.0F - 2.0F * bannerUnrollProgress));
            renderUnrollingBanner(screen, context, tr, badgeX, badgeY, badgeW, badgeH, day, tickInDay, milestone, easedUnroll);
        } else {
            lastBannerBodyH = 0;
            lastBannerTipH = 0;
            lastBannerW = 0;
            maxBannerScrollOffset = 0;
            bannerScrollOffset = 0;
        }

        int outerBorder = milestone ? EncyclopediaTheme.GOLD_MAIN : ((hovered || bannerExpanded) ? EncyclopediaTheme.GOLD_DEEP : EncyclopediaTheme.WOOD_OUTER_BORDER);
        int innerBorder = milestone ? EncyclopediaTheme.SCARLET_MAIN : ((hovered || bannerExpanded) ? EncyclopediaTheme.GOLD_MAIN : EncyclopediaTheme.GOLD_DARK);

        context.getMatrices().push();
        context.getMatrices().translate(0.0F, 0.0F, 340.0F);
        try {
            context.fill(badgeX + 1, badgeY + 1, badgeX + badgeW + 1, badgeY + badgeH + 1, 0x66000000);
            context.fill(badgeX, badgeY, badgeX + badgeW, badgeY + badgeH, outerBorder);
            context.fill(badgeX + 1, badgeY + 1, badgeX + badgeW - 1, badgeY + badgeH - 1, 0xFF1D120B);
            context.drawBorder(badgeX + 1, badgeY + 1, badgeW - 2, badgeH - 2, innerBorder);

            int iconX = badgeX + padLeft;
            int iconY = badgeY + 4;
            drawCelestialIcon(context, iconX, iconY, tickInDay, 255);

            // Título "Día X (Nv.Y)"
            int contentX = badgeX + contentOffsetX;
            int contentW = Math.max(24, badgeW - contentOffsetX - chevronGap - chevronW - padRight);
            int titleColor = milestone ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_PRIMARY;
            context.drawTextWithShadow(tr, dayLabel, contentX, badgeY + 4, titleColor);

            // Barra dinámica del progreso solar dentro del día actual (24 000 ticks)
            int barX = contentX;
            int barY = badgeY + badgeH - 5;
            int fillW = Math.max(1, Math.round(contentW * MathHelper.clamp(progress, 0.0F, 1.0F)));
            boolean isNight = tickInDay >= 12600L;
            int barFillColor = milestone
                    ? EncyclopediaTheme.SCARLET_BRIGHT
                    : (isNight ? 0xFF6B8BFF : EncyclopediaTheme.GOLD_MAIN);

            context.fill(barX, barY, barX + contentW, barY + 2, 0xFF0E0805);
            context.fill(barX, barY, barX + fillW, barY + 2, barFillColor);

            // Indicador de despliegue/plegado
            int chevX = badgeX + badgeW - padRight - chevronW;
            int chevY = badgeY + (badgeH - 3) / 2;
            int chevColor = (hovered || bannerExpanded) ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.GOLD_DEEP;
            drawChevron(context, chevX, chevY, bannerExpanded, chevColor);
        } finally {
            context.getMatrices().pop();
        }
    }

    private record BannerEventEntry(List<OrderedText> lines, int height, boolean newest) {
    }

    private static int silhouetteInset(int relYFromBodyBottom, int bannerW, int tipH) {
        if (relYFromBodyBottom <= 0) {
            return 0;
        }
        if (relYFromBodyBottom >= tipH) {
            return bannerW / 2;
        }
        float t = relYFromBodyBottom / (float) tipH;
        return Math.round((bannerW / 2.0F - 1.0F) * t);
    }

    private static void renderUnrollingBanner(Screen screen, DrawContext context, TextRenderer tr,
                                              int badgeX, int badgeY, int badgeW, int badgeH,
                                              long day, long tickInDay, boolean milestone, float easedUnroll) {
        int bannerW = Math.min(204, Math.max(156, screen.width - 16)) & ~1;
        int bannerX = MathHelper.clamp(badgeX + (badgeW - bannerW) / 2, 8, Math.max(8, screen.width - bannerW - 8));
        int bannerTopY = badgeY + badgeH - 1;
        int bodyTopY = bannerTopY + TOP_ROD_HEIGHT;
        int tipH = BANNER_TIP_HEIGHT;

        int clothPadX = 8;
        int clothPadTop = 6;
        int clothPadBottom = 6;
        int boxX = bannerX + clothPadX;
        int boxW = bannerW - clothPadX * 2;
        int boxY = bodyTopY + clothPadTop;
        int textPadX = 7;
        int textLeft = boxX + textPadX;
        int textRight = boxX + boxW - textPadX;
        int textInnerW = Math.max(80, textRight - textLeft);

        String phaseKey;
        int phaseColor;
        if (tickInDay < 1500L || tickInDay >= 22500L) {
            phaseKey = "hud.prueba_no1.day_counter.phase.dawn";
            phaseColor = 0xFFFFC15A;
        } else if (tickInDay < 12000L) {
            phaseKey = "hud.prueba_no1.day_counter.phase.day";
            phaseColor = EncyclopediaTheme.GOLD_BRIGHT;
        } else if (tickInDay < 13800L) {
            phaseKey = "hud.prueba_no1.day_counter.phase.dusk";
            phaseColor = 0xFFFF8866;
        } else {
            phaseKey = "hud.prueba_no1.day_counter.phase.night";
            phaseColor = 0xFF8FB8FF;
        }

        long totalMinutes = ((tickInDay + 6000L) % TICKS_PER_DAY) * 1440L / TICKS_PER_DAY;
        String clockText = String.format(Locale.ROOT, "%02d:%02d", (int) (totalMinutes / 60L), (int) (totalMinutes % 60L));

        int diffLevel = WorldDayDifficultyManager.getDifficultyLevel(day);
        Text levelText = Text.translatable("hud.prueba_no1.day_counter.banner.level", diffLevel);
        Text phaseText = Text.translatable("hud.prueba_no1.day_counter.banner.phase_short", Text.translatable(phaseKey), clockText);
        boolean twoLineHeader = tr.getWidth(levelText) + 6 + tr.getWidth(phaseText) > textInnerW;

        MinecraftClient client = MinecraftClient.getInstance();
        int connected = (client != null && client.getNetworkHandler() != null)
                ? Math.max(1, client.getNetworkHandler().getPlayerList().size())
                : 1;
        int extraPlayers = Math.max(0, connected - 1);
        String lang = (client != null && client.getLanguageManager() != null)
                ? client.getLanguageManager().getLanguage()
                : "";

        if (day != cachedBannerDay || connected != cachedBannerConnected
                || textInnerW != cachedBannerTextW || !lang.equals(cachedBannerLang)) {
            String dailyHp = formatStat(WorldDayDifficultyManager.getDailyHpBonus(day));
            String dailyDmg = formatStat(WorldDayDifficultyManager.getDailyDamageBonus(day));
            Text dailyLine = Text.translatable("hud.prueba_no1.day_counter.banner.daily_row", dailyHp, dailyDmg);
            cachedDailyLines = tr.wrapLines(dailyLine, textInnerW);

            String pHp = Math.round(extraPlayers * WorldDayDifficultyManager.PLAYER_HP_MULT_PER_EXTRA * 100.0D) + "%";
            String pDmg = Math.round(extraPlayers * WorldDayDifficultyManager.PLAYER_DAMAGE_MULT_PER_EXTRA * 100.0D) + "%";
            Text playerLine = Text.translatable("hud.prueba_no1.day_counter.banner.player_row", connected, pHp, pDmg);
            cachedPlayerLines = tr.wrapLines(playerLine, textInnerW);

            List<WorldDayDifficultyManager.MilestoneEvent> unlocked = new ArrayList<>();
            for (WorldDayDifficultyManager.MilestoneEvent event : WorldDayDifficultyManager.MILESTONES) {
                if (event.day() <= day) {
                    unlocked.add(event);
                }
            }
            cachedEventsCount = unlocked.size();

            Text footerText;
            int fColor;
            if (day <= WorldDayDifficultyManager.MAX_TRACKED_DAY) {
                if (isMilestoneDay(day)) {
                    footerText = Text.translatable("hud.prueba_no1.day_counter.tooltip.milestone_today");
                    fColor = EncyclopediaTheme.GOLD_BRIGHT;
                } else {
                    long nextMilestone = ((day / 10L) + 1L) * 10L;
                    long remaining = nextMilestone - day;
                    footerText = Text.translatable("hud.prueba_no1.day_counter.banner.next_milestone", nextMilestone, remaining + "d");
                    fColor = 0xFF7BE0D8;
                }
            } else {
                footerText = Text.translatable("hud.prueba_no1.day_counter.banner.max_reached");
                fColor = EncyclopediaTheme.GOLD_MAIN;
            }
            cachedFooterColor = fColor;
            cachedFooterLines = tr.wrapLines(footerText, textInnerW);
            cachedEventEntries = buildBannerEventEntries(tr, day, unlocked, textInnerW - 8);
            cachedNaturalEventsH = computeEntriesHeight(cachedEventEntries);
            cachedCompactEventEntries = buildBannerEventEntries(tr, day, unlocked, textInnerW - 14);
            cachedCompactEventsH = computeEntriesHeight(cachedCompactEventEntries);

            cachedBannerDay = day;
            cachedBannerConnected = connected;
            cachedBannerTextW = textInnerW;
            cachedBannerLang = lang;
        }

        List<OrderedText> dailyLines = cachedDailyLines;
        List<OrderedText> playerLines = cachedPlayerLines;
        Text eventsHeader = Text.translatable("hud.prueba_no1.day_counter.banner.events_count", cachedEventsCount);
        int footerColor = cachedFooterColor;
        List<OrderedText> footerLines = cachedFooterLines;

        int boxTopPad = 6;
        int headerH = twoLineHeader ? 21 : 11;
        int barH = 8;
        int statsH = (dailyLines.size() * 10 + 1) + (playerLines.size() * 10 + 4);
        int eventsHeaderH = 16;
        int topContentH = boxTopPad + headerH + barH + statsH + eventsHeaderH;
        int footerH = 6 + footerLines.size() * 10 + 4;

        List<BannerEventEntry> eventEntries = cachedEventEntries;
        int naturalEventsH = cachedNaturalEventsH;
        int naturalBoxH = topContentH + naturalEventsH + footerH;
        int naturalBodyH = clothPadTop + naturalBoxH + clothPadBottom;

        int maxBodyH = Math.max(96, screen.height - bodyTopY - tipH - 6);
        if (naturalBodyH > maxBodyH) {
            eventEntries = cachedCompactEventEntries;
            naturalEventsH = cachedCompactEventsH;
            naturalBoxH = topContentH + naturalEventsH + footerH;
            naturalBodyH = clothPadTop + naturalBoxH + clothPadBottom;
        }

        int targetBodyH = Math.min(naturalBodyH, maxBodyH);
        int targetBoxH = Math.max(48, targetBodyH - clothPadTop - clothPadBottom);
        int eventsViewH = Math.max(14, targetBoxH - topContentH - footerH);
        maxBannerScrollOffset = Math.max(0, naturalEventsH - eventsViewH);
        bannerScrollOffset = MathHelper.clamp(bannerScrollOffset, 0, maxBannerScrollOffset);

        float clampedUnroll = MathHelper.clamp(easedUnroll, 0.0F, 1.0F);
        int currentBodyH = Math.max(0, Math.round(targetBodyH * clampedUnroll));
        int animatedTipH = Math.min(tipH, Math.max(4, Math.round(tipH * Math.min(1.0F, clampedUnroll * 2.5F))));
        lastBannerX = bannerX;
        lastBannerTopY = bannerTopY;
        lastBannerW = bannerW;
        lastBannerBodyH = currentBodyH;
        lastBannerTipH = animatedTipH;

        int goldTrim = milestone ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.GOLD_MAIN;
        int bodyBottomY = bodyTopY + currentBodyH;
        int totalBottomY = bodyBottomY + animatedTipH;
        int totalHeight = Math.max(1, totalBottomY - bodyTopY);
        int centerX = bannerX + bannerW / 2;

        context.getMatrices().push();
        context.getMatrices().translate(0.0F, 0.0F, 320.0F);
        try {
            int rectEndY = Math.max(bodyTopY, bodyBottomY - 2);
            if (rectEndY > bodyTopY && bannerW > 0) {
                context.fill(bannerX + 2, bodyTopY + 2, bannerX + bannerW + 2, rectEndY + 2, 0x48000000);
                context.fill(bannerX, bodyTopY, bannerX + bannerW, rectEndY, EncyclopediaTheme.WOOD_OUTER_BORDER);
                if (bannerW > 2) {
                    context.fill(bannerX + 1, bodyTopY, bannerX + bannerW - 1, rectEndY, goldTrim);
                }
                if (bannerW > 6) {
                    int cLeft = bannerX + 3;
                    int cRight = bannerX + bannerW - 3;
                    float tBottom = (rectEndY - bodyTopY) / (float) totalHeight;
                    int clothEnd = EncyclopediaTheme.lerpArgb(0xFF821924, 0xFF470B11, tBottom);
                    context.fillGradient(cLeft, bodyTopY, cRight, rectEndY, 0xFF821924, clothEnd);
                    context.fill(cLeft, bodyTopY, cLeft + 1, rectEndY, 0x38000000);
                    context.fill(cRight - 1, bodyTopY, cRight, rectEndY, 0x38000000);
                }
            }
            for (int py = rectEndY; py < totalBottomY; py++) {
                int relY = py - bodyBottomY;
                int in0 = silhouetteInset(relY, bannerW, animatedTipH);
                int in1 = silhouetteInset(relY + 1, bannerW, animatedTipH);
                int in2 = silhouetteInset(relY + 2, bannerW, animatedTipH);
                int left0 = bannerX + in0;
                int right0 = bannerX + bannerW - in0;
                if (right0 <= left0) {
                    continue;
                }

                context.fill(left0 + 2, py + 2, right0 + 2, py + 3, 0x48000000);
                context.fill(left0, py, right0, py + 1, EncyclopediaTheme.WOOD_OUTER_BORDER);

                int goldIn = Math.max(in0 + 1, in1);
                int nextGoldIn = Math.max(in1 + 1, in2);
                int gLeft = bannerX + goldIn;
                int gRight = bannerX + bannerW - goldIn;
                if (gRight > gLeft) {
                    context.fill(gLeft, py, gRight, py + 1, goldTrim);
                }

                int clothIn = Math.max(goldIn + 2, nextGoldIn);
                int cLeft = bannerX + clothIn;
                int cRight = bannerX + bannerW - clothIn;
                if (cRight > cLeft) {
                    float tCloth = (py - bodyTopY) / (float) totalHeight;
                    int clothColor = EncyclopediaTheme.lerpArgb(0xFF821924, 0xFF470B11, tCloth);
                    context.fill(cLeft, py, cRight, py + 1, clothColor);
                    context.fill(cLeft, py, cLeft + 1, py + 1, 0x38000000);
                    context.fill(cRight - 1, py, cRight, py + 1, 0x38000000);
                }
            }

            // Remache heráldico centrado en la tela de la punta inferior
            if (animatedTipH >= 16) {
                int gemY = bodyBottomY + animatedTipH / 2 - 4;
                drawCornerGem(context, centerX - 2, gemY, EncyclopediaTheme.GOLD_MAIN, EncyclopediaTheme.SCARLET_BRIGHT);
            }

            // Cuadrado de texto legible encima de la tela del estandarte
            int currentBoxH = Math.min(targetBoxH, Math.max(0, currentBodyH - clothPadTop - 2));
            if (currentBoxH > 6 && boxW > 16) {
                int boxBottom = boxY + currentBoxH;
                context.fill(boxX + 2, boxY + 2, boxX + boxW + 2, boxBottom + 2, 0x55000000);
                context.fill(boxX, boxY, boxX + boxW, boxBottom, EncyclopediaTheme.WOOD_OUTER_BORDER);
                if (boxW > 2 && currentBoxH > 2) {
                    context.fill(boxX + 1, boxY + 1, boxX + boxW - 1, boxBottom - 1, 0xF219110C);
                    context.drawBorder(boxX + 1, boxY + 1, boxW - 2, currentBoxH - 2, EncyclopediaTheme.GOLD_DARK);
                }

                if (currentBoxH > 10) {
                    context.enableScissor(boxX + 2, boxY + 2, boxX + boxW - 2, boxBottom - 2);
                    try {
                        int cursorY = boxY + boxTopPad;

                        // Nivel y fase horaria con fuente normal 1.0
                        context.drawTextWithShadow(tr, levelText, textLeft, cursorY,
                                milestone ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_PRIMARY);
                        if (twoLineHeader) {
                            cursorY += 10;
                            context.drawTextWithShadow(tr, phaseText, textLeft, cursorY, phaseColor);
                        } else {
                            int phaseX = textRight - tr.getWidth(phaseText);
                            context.drawTextWithShadow(tr, phaseText, phaseX, cursorY, phaseColor);
                        }
                        cursorY += 11;

                        // Barra segmentada de dificultad 0..10
                        drawBannerSegmentBar(context, textLeft, cursorY, textInnerW, diffLevel, day);
                        cursorY += 8;

                        // Escalado por día y por jugadores conectados
                        for (OrderedText line : dailyLines) {
                            context.drawTextWithShadow(tr, line, textLeft, cursorY, 0xFF8CD8F8);
                            cursorY += 10;
                        }
                        cursorY += 1;
                        int playerColor = extraPlayers > 0 ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_SECONDARY;
                        for (OrderedText line : playerLines) {
                            context.drawTextWithShadow(tr, line, textLeft, cursorY, playerColor);
                            cursorY += 10;
                        }
                        cursorY += 4;

                        // Separador y título de eventos
                        context.fill(textLeft, cursorY, textRight, cursorY + 1, EncyclopediaTheme.GOLD_DARK);
                        cursorY += 4;
                        context.drawTextWithShadow(tr, eventsHeader, textLeft, cursorY, EncyclopediaTheme.GOLD_MAIN);
                        cursorY += 12;

                        // Lista de eventos únicos acumulados (desplazable si supera la pantalla)
                        int eventsViewTop = cursorY;
                        int eventsViewBottom = boxY + targetBoxH - footerH;
                        int scissorTop = Math.max(boxY + 2, eventsViewTop);
                        int scissorBottom = Math.min(boxBottom - 2, eventsViewBottom);
                        if (scissorBottom > scissorTop) {
                            context.enableScissor(textLeft, scissorTop, textRight, scissorBottom);
                            try {
                                int ey = eventsViewTop - bannerScrollOffset;
                                for (BannerEventEntry entry : eventEntries) {
                                    if (ey + entry.height() >= eventsViewTop && ey <= eventsViewBottom) {
                                        int markerColor = cachedEventsCount == 0
                                                ? EncyclopediaTheme.GOLD_DARK
                                                : (entry.newest() ? EncyclopediaTheme.SCARLET_BRIGHT : EncyclopediaTheme.EMERALD_MAIN);
                                        int textColor = cachedEventsCount == 0
                                                ? EncyclopediaTheme.CREAM_MUTED
                                                : (entry.newest() ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_PRIMARY);

                                        context.fill(textLeft, ey + 2, textLeft + 3, ey + 5, markerColor);
                                        if (cachedEventsCount > 0 && entry.newest()) {
                                            context.fill(textLeft + 1, ey + 3, textLeft + 2, ey + 4, EncyclopediaTheme.GOLD_BRIGHT);
                                        }

                                        int lineY = ey;
                                        for (OrderedText line : entry.lines()) {
                                            context.drawTextWithShadow(tr, line, textLeft + 7, lineY, textColor);
                                            lineY += 10;
                                        }
                                    }
                                    ey += entry.height();
                                }

                                if (maxBannerScrollOffset > 0) {
                                    EncyclopediaTheme.drawParchmentScrollbar(
                                            context,
                                            textRight - 4,
                                            eventsViewTop,
                                            Math.max(10, eventsViewBottom - eventsViewTop),
                                            bannerScrollOffset,
                                            maxBannerScrollOffset,
                                            eventsViewH
                                    );
                                }
                            } finally {
                                context.disableScissor();
                            }
                        }

                        // Pie con el siguiente hito
                        int footerY = boxY + targetBoxH - footerH;
                        context.fill(textLeft + 4, footerY + 2, textRight - 4, footerY + 3, EncyclopediaTheme.GOLD_DARK);
                        int fy = footerY + 6;
                        for (OrderedText line : footerLines) {
                            int fw = tr.getWidth(line);
                            context.drawTextWithShadow(tr, line, centerX - fw / 2, fy, footerColor);
                            fy += 10;
                        }
                    } finally {
                        context.disableScissor();
                    }
                }
            }

            context.fill(bannerX - 4, bannerTopY, bannerX + bannerW + 4, bannerTopY + TOP_ROD_HEIGHT, EncyclopediaTheme.WOOD_OUTER_BORDER);
            context.fill(bannerX - 3, bannerTopY + 1, bannerX + bannerW + 3, bannerTopY + TOP_ROD_HEIGHT - 1, EncyclopediaTheme.WOOD_MID);
            context.fill(bannerX - 3, bannerTopY + 1, bannerX + bannerW + 3, bannerTopY + 2, EncyclopediaTheme.WOOD_HIGHLIGHT);
            context.fill(bannerX - 5, bannerTopY, bannerX - 1, bannerTopY + TOP_ROD_HEIGHT, EncyclopediaTheme.GOLD_DEEP);
            context.fill(bannerX - 4, bannerTopY + 1, bannerX - 2, bannerTopY + TOP_ROD_HEIGHT - 1, EncyclopediaTheme.GOLD_BRIGHT);
            context.fill(bannerX + bannerW + 1, bannerTopY, bannerX + bannerW + 5, bannerTopY + TOP_ROD_HEIGHT, EncyclopediaTheme.GOLD_DEEP);
            context.fill(bannerX + bannerW + 2, bannerTopY + 1, bannerX + bannerW + 4, bannerTopY + TOP_ROD_HEIGHT - 1, EncyclopediaTheme.GOLD_BRIGHT);
        } finally {
            context.getMatrices().pop();
        }
    }

    private static List<BannerEventEntry> buildBannerEventEntries(TextRenderer tr, long day,
                                                                  List<WorldDayDifficultyManager.MilestoneEvent> unlocked,
                                                                  int wrapWidth) {
        List<BannerEventEntry> entries = new ArrayList<>();
        int safeW = Math.max(60, wrapWidth);
        if (unlocked.isEmpty()) {
            List<OrderedText> lines = tr.wrapLines(Text.translatable("hud.prueba_no1.day_counter.banner.no_events"), safeW);
            int h = Math.max(12, lines.size() * 10 + 3);
            entries.add(new BannerEventEntry(lines, h, false));
            return entries;
        }
        long latestBracket = (day / 10L) * 10L;
        for (WorldDayDifficultyManager.MilestoneEvent event : unlocked) {
            List<OrderedText> lines = tr.wrapLines(Text.translatable(event.translationKey()), safeW);
            int h = Math.max(14, lines.size() * 10 + 4);
            boolean newest = event.day() == latestBracket && day <= WorldDayDifficultyManager.MAX_TRACKED_DAY + 9L;
            entries.add(new BannerEventEntry(lines, h, newest));
        }
        return entries;
    }

    private static int computeEntriesHeight(List<BannerEventEntry> entries) {
        int total = 0;
        for (BannerEventEntry entry : entries) {
            total += entry.height();
        }
        return Math.max(16, total);
    }

    private static void drawBannerSegmentBar(DrawContext context, int x, int y, int width, int diffLevel, long day) {
        int segCount = WorldDayDifficultyManager.MAX_DIFFICULTY_LEVEL;
        int gap = 1;
        int segW = Math.max(3, (width - (segCount - 1) * gap) / segCount);
        int totalW = segCount * segW + (segCount - 1) * gap;
        int startX = x + (width - totalW) / 2;

        context.fill(startX - 1, y - 1, startX + totalW + 1, y + 4, 0xFF0C0603);
        int subProgress = (int) (day % 10L);
        for (int i = 0; i < segCount; i++) {
            int sx = startX + i * (segW + gap);
            if (i < diffLevel) {
                int fill = i < 10
                        ? EncyclopediaTheme.lerpArgb(EncyclopediaTheme.GOLD_MAIN, EncyclopediaTheme.SCARLET_BRIGHT, i / 9.0F)
                        : EncyclopediaTheme.lerpArgb(EncyclopediaTheme.SCARLET_BRIGHT, 0xFFB455FF, (i - 10) / (float) Math.max(1, segCount - 11));
                context.fill(sx, y, sx + segW, y + 3, fill);
                context.fill(sx, y, sx + segW, y + 1, 0x33FFFFFF);
            } else {
                context.fill(sx, y, sx + segW, y + 3, 0xFF22130B);
                if (i == diffLevel && day < WorldDayDifficultyManager.MAX_TRACKED_DAY && subProgress > 0) {
                    int partialW = Math.max(1, Math.round(segW * (subProgress / 10.0F)));
                    context.fill(sx, y + 2, sx + partialW, y + 3, EncyclopediaTheme.GOLD_DARK);
                }
            }
        }
    }

    private static void drawChevron(DrawContext context, int x, int y, boolean up, int color) {
        if (up) {
            context.fill(x + 2, y, x + 3, y + 1, color);
            context.fill(x + 1, y + 1, x + 4, y + 2, color);
            context.fill(x, y + 2, x + 5, y + 3, color);
        } else {
            context.fill(x, y, x + 5, y + 1, color);
            context.fill(x + 1, y + 1, x + 4, y + 2, color);
            context.fill(x + 2, y + 2, x + 3, y + 3, color);
        }
    }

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

        if (cachedPopupDay != day || cachedPopupMilestone) {
            int diffLevel = WorldDayDifficultyManager.getDifficultyLevel(day);
            String dailyHp = formatStat(WorldDayDifficultyManager.getDailyHpBonus(day));
            cachedPopupDay = day;
            cachedPopupMilestone = false;
            cachedPopupTitle = Text.translatable("hud.prueba_no1.day_counter.day", day);
            cachedPopupSub = Text.translatable("hud.prueba_no1.day_counter.new_day_sub", diffLevel, dailyHp);
            cachedPopupEvent = null;
        }
        Text title = cachedPopupTitle;
        Text sub = cachedPopupSub;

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

        if (cachedPopupDay != day || !cachedPopupMilestone) {
            String eventKey = WorldDayDifficultyManager.getMilestoneTranslationKey(day);
            cachedPopupDay = day;
            cachedPopupMilestone = true;
            cachedPopupTitle = Text.translatable("hud.prueba_no1.day_counter.milestone_title", day);
            cachedPopupSub = Text.translatable("hud.prueba_no1.day_counter.milestone_sub", day);
            cachedPopupEvent = eventKey != null ? Text.translatable(eventKey) : null;
        }
        Text title = cachedPopupTitle;
        Text sub = cachedPopupSub;
        Text eventText = cachedPopupEvent;

        float titleScale = 2.15F * popScale;
        float subScale = 0.92F * popScale;
        float eventScale = 0.76F * popScale;
        int titleW = Math.round(tr.getWidth(title) * titleScale);
        int subW = Math.round(tr.getWidth(sub) * subScale);
        int eventW = eventText != null ? Math.round(tr.getWidth(eventText) * eventScale) : 0;

        int maxW = Math.max(Math.max(titleW, subW), eventW);
        int boxW = Math.max(210, Math.min(screenW - 24, maxW + 52));
        int boxH = eventText != null ? 66 : 54;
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
        if (eventText != null) {
            drawCenteredScaledText(context, tr, eventText, centerX, by + 50.0F, eventScale,
                    withAlpha(EncyclopediaTheme.GOLD_MAIN, alphaByte));
        }
    }

    private static String formatStat(double value) {
        long rounded = Math.round(value);
        if (Math.abs(value - rounded) < 0.005D) {
            return String.valueOf(rounded);
        }
        String formatted = String.format(Locale.ROOT, "%.2f", value);
        if (formatted.endsWith("0")) {
            formatted = formatted.substring(0, formatted.length() - 1);
        }
        return formatted;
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
