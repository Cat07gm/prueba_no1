package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

import java.util.ArrayList;
import java.util.List;

/**
 * Servidor -> Cliente: inicia la secuencia de subtítulos de diálogo sobre la hotbar
 * que al finalizar se publica completa en el chat.
 */
public record PibbleDialoguePayload(
        String speakerName,
        String title,
        List<String> lines,
        int ticksPerLine
) implements CustomPayload {

    public static final CustomPayload.Id<PibbleDialoguePayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "pibble_dialogue")
    );

    public static final PacketCodec<RegistryByteBuf, PibbleDialoguePayload> CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, PibbleDialoguePayload::speakerName,
            PacketCodecs.STRING, PibbleDialoguePayload::title,
            PacketCodecs.collection(ArrayList::new, PacketCodecs.STRING), PibbleDialoguePayload::lines,
            PacketCodecs.VAR_INT, PibbleDialoguePayload::ticksPerLine,
            PibbleDialoguePayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
