package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

import java.util.ArrayList;
import java.util.List;

/** Paquete S2C con el catálogo actual de diálogos editable para administradores en Creativo. */
public record StoryDialogueEditorSyncPayload(
        boolean openScreen,
        List<EntryData> entries,
        String statusMessage
) implements CustomPayload {

    public record LineData(String speaker, String text) {
        public static final PacketCodec<RegistryByteBuf, LineData> CODEC = PacketCodec.tuple(
                PacketCodecs.STRING, LineData::speaker,
                PacketCodecs.STRING, LineData::text,
                LineData::new
        );
    }

    public record EntryData(
            String id,
            String category,
            String title,
            boolean customized,
            List<LineData> lines
    ) {
        public static final PacketCodec<RegistryByteBuf, EntryData> CODEC = PacketCodec.tuple(
                PacketCodecs.STRING, EntryData::id,
                PacketCodecs.STRING, EntryData::category,
                PacketCodecs.STRING, EntryData::title,
                PacketCodecs.BOOLEAN, EntryData::customized,
                PacketCodecs.collection(ArrayList::new, LineData.CODEC), EntryData::lines,
                EntryData::new
        );
    }

    public static final CustomPayload.Id<StoryDialogueEditorSyncPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "story_dialogue_editor_sync")
    );

    public static final PacketCodec<RegistryByteBuf, StoryDialogueEditorSyncPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOLEAN, StoryDialogueEditorSyncPayload::openScreen,
            PacketCodecs.collection(ArrayList::new, EntryData.CODEC), StoryDialogueEditorSyncPayload::entries,
            PacketCodecs.STRING, StoryDialogueEditorSyncPayload::statusMessage,
            StoryDialogueEditorSyncPayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
