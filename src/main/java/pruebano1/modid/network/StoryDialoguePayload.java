package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import pruebano1.modid.Prueba_no1;

import java.util.ArrayList;
import java.util.List;

public record StoryDialoguePayload(
        List<DialogueLine> lines,
        boolean focusCamera,
        boolean skippable,
        boolean ambientTip
) implements CustomPayload {

    public StoryDialoguePayload(List<DialogueLine> lines, boolean focusCamera, boolean skippable) {
        this(lines, focusCamera, skippable, false);
    }

    public record DialogueLine(
            String speakerName,
            String text,
            int speakerEntityId,
            int durationTicks
    ) {
        public static final PacketCodec<RegistryByteBuf, DialogueLine> CODEC = PacketCodec.tuple(
                PacketCodecs.STRING, DialogueLine::speakerName,
                PacketCodecs.STRING, DialogueLine::text,
                PacketCodecs.VAR_INT, DialogueLine::speakerEntityId,
                PacketCodecs.VAR_INT, DialogueLine::durationTicks,
                DialogueLine::new
        );
    }

    public static final CustomPayload.Id<StoryDialoguePayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "story_dialogue")
    );

    public static final PacketCodec<RegistryByteBuf, StoryDialoguePayload> CODEC = PacketCodec.tuple(
            PacketCodecs.collection(ArrayList::new, DialogueLine.CODEC), StoryDialoguePayload::lines,
            PacketCodecs.BOOLEAN, StoryDialoguePayload::focusCamera,
            PacketCodecs.BOOLEAN, StoryDialoguePayload::skippable,
            PacketCodecs.BOOLEAN, StoryDialoguePayload::ambientTip,
            StoryDialoguePayload::new
    );

    public static final int MIN_DISPLAY_TICKS = 50;
    public static final int MAX_READ_TICKS = 540;

    public static int effectiveDurationTicks(int durationTicks) {
        return Math.max(MIN_DISPLAY_TICKS, durationTicks);
    }

    /** Calcula una duración cómoda de lectura en ticks (20 ticks/s) según longitud y puntuación. */
    public static int computeReadTicks(String text) {
        if (text == null) {
            return MIN_DISPLAY_TICKS;
        }
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return MIN_DISPLAY_TICKS;
        }
        int len = trimmed.length();
        int punctuationTicks = 0;
        for (int i = 0; i < len; i++) {
            char c = trimmed.charAt(i);
            if (c == '.' || c == '?' || c == '!' || c == ':' || c == ';') {
                if (i == 0 || trimmed.charAt(i - 1) != c) {
                    punctuationTicks += 4;
                }
            } else if (c == ',') {
                punctuationTicks += 2;
            }
        }
        punctuationTicks = Math.min(20, punctuationTicks);

        float ramp = Math.min(1.0F, len / 40.0F);
        float base = 46.0F + 26.0F * ramp;
        int ticks = Math.round(base + len * 1.38F) + punctuationTicks;
        return MathHelper.clamp(ticks, MIN_DISPLAY_TICKS, MAX_READ_TICKS);
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
