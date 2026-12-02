package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

import java.util.ArrayList;
import java.util.List;

/** Paquete C2S para abrir, guardar, restaurar, recargar o previsualizar diálogos de historia. */
public record StoryDialogueAdminPayload(
        int action,
        String entryId,
        List<StoryDialogueEditorSyncPayload.LineData> lines
) implements CustomPayload {

    public static final int ACTION_REQUEST_OPEN = 0;
    public static final int ACTION_SAVE_ENTRY = 1;
    public static final int ACTION_RESET_ENTRY = 2;
    public static final int ACTION_RELOAD_FROM_DISK = 3;
    public static final int ACTION_PREVIEW_ENTRY = 4;

    public static final CustomPayload.Id<StoryDialogueAdminPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "story_dialogue_admin")
    );

    public static final PacketCodec<RegistryByteBuf, StoryDialogueAdminPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, StoryDialogueAdminPayload::action,
            PacketCodecs.STRING, StoryDialogueAdminPayload::entryId,
            PacketCodecs.collection(ArrayList::new, StoryDialogueEditorSyncPayload.LineData.CODEC), StoryDialogueAdminPayload::lines,
            StoryDialogueAdminPayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
