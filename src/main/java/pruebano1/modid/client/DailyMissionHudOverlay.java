package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import pruebano1.modid.ModItem;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;

import java.util.List;

/** Interfaz gráfica y superposición en cliente. */
public final class DailyMissionHudOverlay {

    private static final int TOTAL_TICKS = 150;
    private static final int SLIDE_IN_TICKS = 14;
    private static final int SLIDE_OUT_TICKS = 16;

    private static int ticksRemaining = 0;
    private static ItemStack maskIcon = null;
    private static final Text CACHED_TITLE = Text.translatable("hud.prueba_no1.daily_mission.toast_title");
    private static final Text CACHED_SUBTITLE = Text.translatable("hud.prueba_no1.daily_mission.toast_sub");
    private static int cachedSubTextWidth = -1;
    private static List<OrderedText> cachedWrappedSub = List.of();

    private DailyMissionHudOverlay() {
    }

    public static void triggerToast() {
        ticksRemaining = TOTAL_TICKS;
        cachedSubTextWidth = -1;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.player != null) {
            mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F));
        }
    }

    public static void reset() {
        ticksRemaining = 0;
        cachedSubTextWidth = -1;
    }

    public static void tick() {
        if (ticksRemaining > 0) {
            ticksRemaining--;
        }
    }

    public static void render(DrawContext context, float tickDelta) {
        if (ticksRemaining <= 0) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.textRenderer == null || mc.options.hudHidden) {
            return;
        }
        if (maskIcon == null) {
            maskIcon = new ItemStack(ModItem.LON_TERRY_MASK);
        }

        TextRenderer tr = mc.textRenderer;
        int screenW = context.getScaledWindowWidth();
        int boxW = Math.min(238, Math.max(180, screenW - 20));
        Text title = CACHED_TITLE;

        int textW = Math.max(80, boxW - 44);
        if (cachedSubTextWidth != textW || cachedWrappedSub.isEmpty()) {
            cachedWrappedSub = tr.wrapLines(CACHED_SUBTITLE, textW);
            cachedSubTextWidth = textW;
        }
        List<OrderedText> wrappedSub = cachedWrappedSub;
        int boxH = 26 + wrappedSub.size() * 10;

        float elapsed = (TOTAL_TICKS - ticksRemaining) + tickDelta;
        float progress;
        if (elapsed < SLIDE_IN_TICKS) {
            float t = MathHelper.clamp(elapsed / SLIDE_IN_TICKS, 0.0F, 1.0F);
            progress = 1.0F - (1.0F - t) * (1.0F - t);
        } else if (ticksRemaining <= SLIDE_OUT_TICKS) {
            float t = MathHelper.clamp((ticksRemaining - tickDelta) / SLIDE_OUT_TICKS, 0.0F, 1.0F);
            progress = t * t;
        } else {
            progress = 1.0F;
        }

        int finalX = screenW - boxW - 8;
        int x = Math.round(MathHelper.lerp(progress, screenW + 10.0F, (float) finalX));
        int y = 10;

        // Renderizado e interfaz
        context.fill(x + 2, y + 2, x + boxW + 2, y + boxH + 2, 0x66000000);
        context.fill(x, y, x + boxW, y + boxH, EncyclopediaTheme.WOOD_OUTER_BORDER);
        context.fillGradient(x + 1, y + 1, x + boxW - 1, y + boxH - 1, 0xF2281910, 0xF2190F09);
        context.drawBorder(x + 1, y + 1, boxW - 2, boxH - 2, EncyclopediaTheme.GOLD_MAIN);
        context.fill(x + 3, y + 3, x + 5, y + boxH - 3, EncyclopediaTheme.EMERALD_MAIN);

        // Sección auxiliar
        int slotX = x + 10;
        int slotY = y + (boxH - 22) / 2;
        context.fill(slotX, slotY, slotX + 22, slotY + 22, 0xFF140D08);
        context.drawBorder(slotX, slotY, 22, 22, EncyclopediaTheme.GOLD_DEEP);
        EncyclopediaTheme.drawScaledItem(context, maskIcon, slotX + 11.0F, slotY + 11.0F, 1.10F);

        int tx = slotX + 28;
        context.drawTextWithShadow(tr, title, tx, y + 7, EncyclopediaTheme.GOLD_BRIGHT);
        int lineY = y + 19;
        for (OrderedText line : wrappedSub) {
            context.drawTextWithShadow(tr, line, tx, lineY, EncyclopediaTheme.CREAM_PRIMARY);
            lineY += 10;
        }
    }
}
