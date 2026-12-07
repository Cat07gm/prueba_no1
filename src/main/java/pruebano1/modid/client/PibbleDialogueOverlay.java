package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;
import pruebano1.modid.ModSounds;
import pruebano1.modid.network.PibbleDialoguePayload;
import pruebano1.modid.network.StoryDialoguePayload;

import java.util.ArrayList;
import java.util.List;

public final class PibbleDialogueOverlay {

    private static final float SUBTITLE_SCALE = 1.0F;
    private static final float TIP_SCALE = 0.85F;
    private static final float FADE_IN_TICKS = 4.0F;
    private static final float FADE_OUT_TICKS = 6.0F;

    private static boolean active = false;
    private static List<StoryDialoguePayload.DialogueLine> activeEntries = List.of();
    private static boolean focusCamera = false;
    private static boolean skippable = false;
    private static boolean ambientTip = false;
    private static int currentLineIndex = 0;
    private static int ticksInLine = 0;
    private static String cachedSubKey = null;
    private static int cachedSubWrapW = -1;
    private static List<OrderedText> cachedSubWrapped = List.of();
    private static int cachedSubTextW = 0;
    private static String cachedTipKey = null;
    private static int cachedTipWrapW = -1;
    private static List<OrderedText> cachedTipWrapped = List.of();

    private PibbleDialogueOverlay() {
    }

    public static void startDialogue(PibbleDialoguePayload payload) {
        if (payload == null || payload.lines() == null || payload.lines().isEmpty()) {
            return;
        }
        String speaker = (payload.speakerName() != null && !payload.speakerName().isEmpty())
                ? payload.speakerName()
                : "Pibble";
        List<StoryDialoguePayload.DialogueLine> converted = new ArrayList<>(payload.lines().size());
        for (String text : payload.lines()) {
            int duration = Math.max(StoryDialoguePayload.computeReadTicks(text), payload.ticksPerLine());
            converted.add(new StoryDialoguePayload.DialogueLine(speaker, text, -1, duration));
        }
        startStoryDialogue(new StoryDialoguePayload(converted, false, true, false));
    }

    public static void startStoryDialogue(StoryDialoguePayload payload) {
        if (payload == null || payload.lines() == null || payload.lines().isEmpty()) {
            return;
        }
        if (active && !ambientTip && payload.ambientTip()) {
            return;
        }
        if (active && !skippable && payload.skippable()) {
            return;
        }
        activeEntries = List.copyOf(payload.lines());
        focusCamera = payload.focusCamera();
        skippable = payload.skippable();
        ambientTip = payload.ambientTip();
        currentLineIndex = 0;
        ticksInLine = 0;
        active = true;
        applyCurrentLineFocusAndSound();
    }

    public static void reset() {
        active = false;
        activeEntries = List.of();
        focusCamera = false;
        skippable = false;
        ambientTip = false;
        currentLineIndex = 0;
        ticksInLine = 0;
        cachedSubKey = null;
        cachedSubWrapW = -1;
        cachedSubWrapped = List.of();
        cachedSubTextW = 0;
        cachedTipKey = null;
        cachedTipWrapW = -1;
        cachedTipWrapped = List.of();
        StoryDialogueCameraController.clear();
    }

    public static boolean shouldHideChat() {
        return active && !ambientTip;
    }

    public static boolean isSkippableActive() {
        return active && skippable;
    }

    public static void dismissByPlayer() {
        if (!isSkippableActive()) {
            return;
        }
        reset();
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null) {
            client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK.value(), 0.9F, 0.35F));
        }
    }

    public static void tick() {
        if (!active || currentLineIndex < 0 || currentLineIndex >= activeEntries.size()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.isPaused()) {
            return;
        }
        int currentDuration = StoryDialoguePayload.effectiveDurationTicks(
                activeEntries.get(currentLineIndex).durationTicks()
        );
        ticksInLine++;
        if (ticksInLine >= currentDuration) {
            ticksInLine = 0;
            currentLineIndex++;
            if (currentLineIndex >= activeEntries.size()) {
                finishAndPrintToChat();
            } else {
                applyCurrentLineFocusAndSound();
            }
        }
    }

    private static void applyCurrentLineFocusAndSound() {
        if (currentLineIndex < 0 || currentLineIndex >= activeEntries.size()) {
            return;
        }
        StoryDialoguePayload.DialogueLine line = activeEntries.get(currentLineIndex);
        StoryDialogueCameraController.focusOn(line.speakerEntityId(), focusCamera);
        playLineTalkSound(currentLineIndex);
    }

    private static void playLineTalkSound(int lineIdx) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null) {
            float pitch = 0.96F + (lineIdx % 3) * 0.05F;
            client.getSoundManager().play(PositionedSoundInstance.master(ModSounds.PIBBLE_TALK, pitch, 0.72F));
        }
    }

    private static void finishAndPrintToChat() {
        List<StoryDialoguePayload.DialogueLine> entries = activeEntries;
        boolean wasAmbient = ambientTip;
        reset();

        if (wasAmbient) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.inGameHud == null || entries.isEmpty()) {
            return;
        }
        for (StoryDialoguePayload.DialogueLine line : entries) {
            String speaker = (line.speakerName() != null && !line.speakerName().isEmpty())
                    ? line.speakerName()
                    : "NPC";
            MutableText msg = Text.literal(speaker + ": ").formatted(Formatting.GOLD)
                    .append(Text.literal(line.text()).formatted(Formatting.WHITE));
            client.inGameHud.getChatHud().addMessage(msg);
        }
    }

    public static boolean isActive() {
        return active;
    }

    public static boolean isDialogueBoxActive() {
        return active && !ambientTip;
    }

    public static void render(DrawContext context, float tickDelta) {
        if (!active || currentLineIndex < 0 || currentLineIndex >= activeEntries.size()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        boolean inBossCinematic = pruebano1.modid.Prueba_no1Client.isInAnyBossCinematic();
        if (client == null || client.textRenderer == null
                || (client.options != null && client.options.hudHidden && !inBossCinematic)) {
            return;
        }

        StoryDialoguePayload.DialogueLine entry = activeEntries.get(currentLineIndex);
        int lineDuration = StoryDialoguePayload.effectiveDurationTicks(entry.durationTicks());

        float elapsed = ticksInLine + tickDelta;
        float alpha = 1.0F;
        if (elapsed < FADE_IN_TICKS) {
            alpha = MathHelper.clamp(elapsed / FADE_IN_TICKS, 0.0F, 1.0F);
        } else if (lineDuration - elapsed < FADE_OUT_TICKS) {
            alpha = MathHelper.clamp((lineDuration - elapsed) / FADE_OUT_TICKS, 0.0F, 1.0F);
        }
        int alphaByte = MathHelper.clamp((int) (alpha * 255.0F), 0, 255);
        if (alphaByte <= 4) {
            return;
        }

        if (ambientTip) {
            renderAmbientTipCard(context, client, entry, alpha, alphaByte, elapsed);
            return;
        }

        int screenW = context.getScaledWindowWidth();
        int screenH = context.getScaledWindowHeight();
        int scaledW = Math.round(screenW / SUBTITLE_SCALE);
        int maxTextWidth = Math.min(340, Math.max(180, Math.round(scaledW * 0.74F)));

        String speaker = (entry.speakerName() != null && !entry.speakerName().isEmpty())
                ? entry.speakerName()
                : "NPC";
        String bodyText = entry.text() != null ? entry.text() : "";
        String subKey = speaker + "\0" + bodyText;
        if (!subKey.equals(cachedSubKey) || maxTextWidth != cachedSubWrapW) {
            Text styledLine = Text.literal(speaker + ": ").formatted(Formatting.GOLD)
                    .append(Text.literal(bodyText).formatted(Formatting.WHITE));
            cachedSubWrapped = client.textRenderer.wrapLines(styledLine, maxTextWidth);
            int maxW = 0;
            for (OrderedText ot : cachedSubWrapped) {
                maxW = Math.max(maxW, client.textRenderer.getWidth(ot));
            }
            cachedSubTextW = maxW;
            cachedSubKey = subKey;
            cachedSubWrapW = maxTextWidth;
        }
        List<OrderedText> wrapped = cachedSubWrapped;
        int textW = cachedSubTextW;

        int padX = 8;
        int padY = 5;
        int lineH = 11;
        int boxW = textW + padX * 2;
        int boxH = wrapped.size() * lineH + padY * 2 - 1;

        float bottomMargin = inBossCinematic ? Math.max(68.0F, (screenH / 10.0F) + 16.0F) : 68.0F;
        float anchorBottomY = (screenH - bottomMargin) / SUBTITLE_SCALE;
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

        if (skippable) {
            Text hint = Text.literal("[ESC] o [X] para salir").formatted(Formatting.GRAY);
            int hintTextW = client.textRenderer.getWidth(hint);
            int hintPadX = 6;
            int hintW = hintTextW + hintPadX * 2;
            int hintH = 13;
            int hintX = Math.round((scaledW - hintW) / 2.0F);
            int hintY = boxY + boxH + 4;
            int hintBgColor = (MathHelper.clamp((int) (alpha * 165.0F), 0, 255) << 24) | 0x0B0E14;
            int hintBorderColor = (MathHelper.clamp((int) (alpha * 130.0F), 0, 255) << 24) | 0xD6B463;
            int hintTextColor = (alphaByte << 24) | 0xE5D3A6;
            context.fill(hintX, hintY, hintX + hintW, hintY + hintH, hintBgColor);
            context.drawBorder(hintX, hintY, hintW, hintH, hintBorderColor);
            context.drawText(client.textRenderer, "[ESC] o [X] para salir", hintX + hintPadX, hintY + 3, hintTextColor, false);
        }

        context.getMatrices().pop();
    }

    private static void renderAmbientTipCard(
            DrawContext context,
            MinecraftClient client,
            StoryDialoguePayload.DialogueLine entry,
            float alpha,
            int alphaByte,
            float elapsed
    ) {
        int screenW = context.getScaledWindowWidth();
        int cardW = Math.min(220, Math.max(150, screenW / 3));
        int wrapW = Math.max(100, Math.round((cardW - 18) / TIP_SCALE));

        String rawText = entry.text() != null ? entry.text() : "";
        if (!rawText.equals(cachedTipKey) || wrapW != cachedTipWrapW) {
            cachedTipWrapped = client.textRenderer.wrapLines(Text.literal(rawText), wrapW);
            cachedTipKey = rawText;
            cachedTipWrapW = wrapW;
        }
        List<OrderedText> wrapped = cachedTipWrapped;
        int lineH = 9;
        int boxH = 20 + wrapped.size() * lineH;

        float slideT = MathHelper.clamp(elapsed / 10.0F, 0.0F, 1.0F);
        float eased = 1.0F - (1.0F - slideT) * (1.0F - slideT);

        boolean debugOpen = client.getDebugHud() != null && client.getDebugHud().shouldShowDebugHud();
        int baseX = debugOpen ? (screenW - cardW - 10) : 10;
        float startX = debugOpen ? (screenW + 10.0F) : (-cardW - 10.0F);
        int boxX = Math.round(MathHelper.lerp(eased, startX, (float) baseX));
        int boxY = debugOpen ? 52 : 10;

        int bgAlpha = MathHelper.clamp((int) (alpha * 210.0F), 0, 255);
        int borderAlpha = MathHelper.clamp((int) (alpha * 185.0F), 0, 255);
        int stripeAlpha = MathHelper.clamp((int) (alpha * 240.0F), 0, 255);
        int bgColor = (bgAlpha << 24) | 0x0D1821;
        int borderColor = (borderAlpha << 24) | 0x4B6B82;
        int stripeColor = (stripeAlpha << 24) | 0x38BDF8;
        int headerColor = (alphaByte << 24) | 0x7DD3FC;
        int hintColor = (alphaByte << 24) | 0x94A3B8;
        int bodyColor = (alphaByte << 24) | 0xE6EEF5;

        context.fill(boxX + 1, boxY + 1, boxX + cardW + 1, boxY + boxH + 1, (MathHelper.clamp((int) (alpha * 90.0F), 0, 255) << 24));
        context.fill(boxX, boxY, boxX + cardW, boxY + boxH, bgColor);
        context.drawBorder(boxX, boxY, cardW, boxH, borderColor);
        context.fill(boxX + 1, boxY + 1, boxX + 3, boxY + boxH - 1, stripeColor);

        String speaker = (entry.speakerName() != null && !entry.speakerName().isEmpty())
                ? entry.speakerName()
                : "NPC";
        String headerText = "CONSEJO · " + speaker;
        String skipText = "[X]";
        int skipW = Math.round(client.textRenderer.getWidth(skipText) * 0.78F);

        context.getMatrices().push();
        context.getMatrices().translate(boxX + 7.0F, boxY + 5.0F, 0.0F);
        context.getMatrices().scale(TIP_SCALE, TIP_SCALE, 1.0F);
        context.drawText(client.textRenderer, headerText, 0, 0, headerColor, true);
        context.getMatrices().pop();

        context.getMatrices().push();
        context.getMatrices().translate(boxX + cardW - skipW - 6.0F, boxY + 5.0F, 0.0F);
        context.getMatrices().scale(0.78F, 0.78F, 1.0F);
        context.drawText(client.textRenderer, skipText, 0, 0, hintColor, false);
        context.getMatrices().pop();

        int ty = boxY + 15;
        for (OrderedText ot : wrapped) {
            context.getMatrices().push();
            context.getMatrices().translate(boxX + 7.0F, (float) ty, 0.0F);
            context.getMatrices().scale(TIP_SCALE, TIP_SCALE, 1.0F);
            context.drawText(client.textRenderer, ot, 0, 0, bodyColor, false);
            context.getMatrices().pop();
            ty += lineH;
        }
    }
}
