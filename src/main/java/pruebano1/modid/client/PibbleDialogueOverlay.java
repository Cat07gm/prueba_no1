package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.text.MutableText;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;
import pruebano1.modid.ModSounds;
import pruebano1.modid.network.PibbleDialoguePayload;

import java.util.List;

/**
 * Muestra primero los diálogos de Pibble en subtítulos pequeños sobre la barra de objetos
 * y, en cuanto termina la última línea, imprime el diálogo completo en el chat.
 */
public final class PibbleDialogueOverlay {

    private static final float SUBTITLE_SCALE = 0.78F;
    private static final float FADE_IN_TICKS = 4.0F;
    private static final float FADE_OUT_TICKS = 6.0F;

    private static boolean active = false;
    private static String activeSpeaker = "Pibble";
    private static String activeTitle = "";
    private static List<String> activeLines = List.of();
    private static int ticksPerLine = 75;
    private static int currentLineIndex = 0;
    private static int ticksInLine = 0;

    private PibbleDialogueOverlay() {
    }

    public static void startDialogue(PibbleDialoguePayload payload) {
        if (payload == null || payload.lines() == null || payload.lines().isEmpty()) {
            return;
        }
        activeSpeaker = (payload.speakerName() != null && !payload.speakerName().isEmpty())
                ? payload.speakerName()
                : "Pibble";
        activeTitle = payload.title() != null ? payload.title() : "";
        activeLines = List.copyOf(payload.lines());
        ticksPerLine = Math.max(30, payload.ticksPerLine());
        currentLineIndex = 0;
        ticksInLine = 0;
        active = true;
        playLineTalkSound(0);
    }

    public static void reset() {
        active = false;
        activeSpeaker = "Pibble";
        activeTitle = "";
        activeLines = List.of();
        currentLineIndex = 0;
        ticksInLine = 0;
    }

    public static void tick() {
        if (!active) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.isPaused()) {
            return;
        }
        ticksInLine++;
        if (ticksInLine >= ticksPerLine) {
            ticksInLine = 0;
            currentLineIndex++;
            if (currentLineIndex >= activeLines.size()) {
                finishAndPrintToChat();
            } else {
                playLineTalkSound(currentLineIndex);
            }
        }
    }

    private static void playLineTalkSound(int lineIdx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null) {
            float pitch = 0.96F + (lineIdx % 3) * 0.05F;
            client.getSoundManager().play(PositionedSoundInstance.master(ModSounds.PIBBLE_TALK, pitch, 0.75F));
        }
    }

    private static void finishAndPrintToChat() {
        String speaker = activeSpeaker;
        String title = activeTitle;
        List<String> lines = activeLines;
        reset();

        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.inGameHud == null || lines.isEmpty()) {
            return;
        }
        String headerLabel = title.isEmpty() ? "[" + speaker + "]" : "[" + speaker + " — " + title + "]";
        client.inGameHud.getChatHud().addMessage(
                Text.literal(headerLabel).formatted(Formatting.LIGHT_PURPLE)
        );
        for (String line : lines) {
            MutableText msg = Text.literal("  • ").formatted(Formatting.GOLD)
                    .append(Text.literal(line).formatted(Formatting.WHITE));
            client.inGameHud.getChatHud().addMessage(msg);
        }
    }

    public static boolean isActive() {
        return active;
    }

    public static void render(DrawContext context, float tickDelta) {
        if (!active || currentLineIndex < 0 || currentLineIndex >= activeLines.size()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.textRenderer == null || (client.options != null && client.options.hudHidden)) {
            return;
        }

        float elapsed = ticksInLine + tickDelta;
        float alpha = 1.0F;
        if (elapsed < FADE_IN_TICKS) {
            alpha = MathHelper.clamp(elapsed / FADE_IN_TICKS, 0.0F, 1.0F);
        } else if (ticksPerLine - elapsed < FADE_OUT_TICKS) {
            alpha = MathHelper.clamp((ticksPerLine - elapsed) / FADE_OUT_TICKS, 0.0F, 1.0F);
        }
        int alphaByte = MathHelper.clamp((int) (alpha * 255.0F), 0, 255);
        if (alphaByte <= 4) {
            return;
        }

        int screenW = context.getScaledWindowWidth();
        int screenH = context.getScaledWindowHeight();
        int scaledW = Math.round(screenW / SUBTITLE_SCALE);
        int maxTextWidth = Math.min(280, Math.max(140, (int) (scaledW * 0.68F)));

        String rawLine = activeLines.get(currentLineIndex);
        Text styledLine = Text.literal(activeSpeaker + ": ").formatted(Formatting.GOLD)
                .append(Text.literal(rawLine).formatted(Formatting.WHITE));

        List<OrderedText> wrapped = client.textRenderer.wrapLines(styledLine, maxTextWidth);
        int textW = 0;
        for (OrderedText ot : wrapped) {
            textW = Math.max(textW, client.textRenderer.getWidth(ot));
        }

        int padX = 7;
        int padY = 4;
        int lineH = 10;
        int boxW = textW + padX * 2;
        int boxH = wrapped.size() * lineH + padY * 2 - 1;

        float anchorBottomY = (screenH - 64.0F) / SUBTITLE_SCALE;
        int boxX = Math.round((scaledW - boxW) / 2.0F);
        int boxY = Math.round(anchorBottomY - boxH);

        int bgAlpha = MathHelper.clamp((int) (alpha * 186.0F), 0, 255);
        int borderAlpha = MathHelper.clamp((int) (alpha * 150.0F), 0, 255);
        int bgColor = (bgAlpha << 24) | 0x0B0E14;
        int borderColor = (borderAlpha << 24) | 0xF2D7D9;
        int textColor = (alphaByte << 24) | 0xFFFFFF;

        context.getMatrices().push();
        context.getMatrices().scale(SUBTITLE_SCALE, SUBTITLE_SCALE, 1.0F);

        context.fill(boxX, boxY, boxX + boxW, boxY + boxH, bgColor);
        context.drawBorder(boxX, boxY, boxW, boxH, borderColor);

        int ty = boxY + padY;
        for (OrderedText ot : wrapped) {
            int lw = client.textRenderer.getWidth(ot);
            int tx = boxX + (boxW - lw) / 2;
            context.drawText(client.textRenderer, ot, tx, ty, textColor, true);
            ty += lineH;
        }

        context.getMatrices().pop();
    }
}
