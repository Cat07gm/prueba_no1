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

/**
 * Servidor -> Cliente: reproduce una secuencia de líneas de diálogo con soporte de múltiples
 * hablantes por escena, duración extendida para lectura grupal y enfoque suave de cámara.
 */
public record StoryDialoguePayload(
        List<DialogueLine> lines,
        boolean focusCamera
) implements CustomPayload {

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
            StoryDialoguePayload::new
    );

    /**
     * Tiempo de lectura amplio para que todos los jugadores alcancen a leer cada caja de texto.
     */
    public static int computeReadTicks(String text) {
        int len = text == null ? 0 : text.length();
        return MathHelper.clamp(110 + Math.round(len * 1.15F), 135, 240);
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
