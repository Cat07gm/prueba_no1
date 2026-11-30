package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

import java.util.ArrayList;
import java.util.List;

/**
 * Sincroniza el paso actual de la historia principal, los Objetos Especiales TOP 1 reunidos
 * y el estado de los aliados para alimentar la pantalla [J] y la lógica del cliente.
 */
public record StoryProgressionSyncPayload(
        String currentStepId,
        List<String> collectedObjectIds,
        boolean top1TitleObtained,
        boolean zioxRescued,
        boolean zioxDead,
        boolean charlieUnlocked,
        boolean amloUnlocked,
        boolean churrumaisFound,
        boolean churrumaisReturned,
        boolean objectsTakenByAnti
) implements CustomPayload {

    public static final CustomPayload.Id<StoryProgressionSyncPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "story_progression_sync")
    );

    public static final PacketCodec<RegistryByteBuf, StoryProgressionSyncPayload> CODEC = PacketCodec.ofStatic(
            StoryProgressionSyncPayload::write,
            StoryProgressionSyncPayload::read
    );

    private static void write(RegistryByteBuf buf, StoryProgressionSyncPayload payload) {
        buf.writeString(payload.currentStepId() == null ? "" : payload.currentStepId(), 128);
        List<String> ids = payload.collectedObjectIds() != null ? payload.collectedObjectIds() : List.of();
        buf.writeVarInt(ids.size());
        for (String id : ids) {
            buf.writeString(id == null ? "" : id, 128);
        }
        buf.writeBoolean(payload.top1TitleObtained());
        buf.writeBoolean(payload.zioxRescued());
        buf.writeBoolean(payload.zioxDead());
        buf.writeBoolean(payload.charlieUnlocked());
        buf.writeBoolean(payload.amloUnlocked());
        buf.writeBoolean(payload.churrumaisFound());
        buf.writeBoolean(payload.churrumaisReturned());
        buf.writeBoolean(payload.objectsTakenByAnti());
    }

    private static StoryProgressionSyncPayload read(RegistryByteBuf buf) {
        String stepId = buf.readString(128);
        int count = Math.max(0, Math.min(buf.readVarInt(), 64));
        List<String> ids = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            ids.add(buf.readString(128));
        }
        return new StoryProgressionSyncPayload(
                stepId,
                ids,
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean()
        );
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
