package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

import java.util.ArrayList;
import java.util.List;

/** Paquete de datos para sincronización de red. */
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
        boolean objectsTakenByAnti,
        boolean chapitoQuestAccepted,
        int chapitoMercanciaDelivered,
        boolean chapitoQuestCompleted,
        boolean piDidiQuestAccepted,
        boolean piDidiQuestCompleted,
        int lupaInvestigatedCount,
        int sealedGlitchBreaches,
        boolean roqueQuestAccepted,
        int roqueKitsDelivered,
        boolean roqueQuestCompleted,
        boolean prepQuestAccepted,
        int prepProgressCount,
        boolean prepQuestCompleted,
        boolean armandoQuestAccepted,
        boolean armandoQuestCompleted,
        int chromicLightningStrikes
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
        buf.writeBoolean(payload.chapitoQuestAccepted());
        buf.writeVarInt(payload.chapitoMercanciaDelivered());
        buf.writeBoolean(payload.chapitoQuestCompleted());
        buf.writeBoolean(payload.piDidiQuestAccepted());
        buf.writeBoolean(payload.piDidiQuestCompleted());
        buf.writeVarInt(payload.lupaInvestigatedCount());
        buf.writeVarInt(payload.sealedGlitchBreaches());
        buf.writeBoolean(payload.roqueQuestAccepted());
        buf.writeVarInt(payload.roqueKitsDelivered());
        buf.writeBoolean(payload.roqueQuestCompleted());
        buf.writeBoolean(payload.prepQuestAccepted());
        buf.writeVarInt(payload.prepProgressCount());
        buf.writeBoolean(payload.prepQuestCompleted());
        buf.writeBoolean(payload.armandoQuestAccepted());
        buf.writeBoolean(payload.armandoQuestCompleted());
        buf.writeVarInt(payload.chromicLightningStrikes());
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
                buf.readBoolean(),
                buf.readBoolean(),
                Math.max(0, buf.readVarInt()),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                Math.max(0, buf.readVarInt()),
                Math.max(0, buf.readVarInt()),
                buf.readBoolean(),
                Math.max(0, buf.readVarInt()),
                buf.readBoolean(),
                buf.readBoolean(),
                Math.max(0, buf.readVarInt()),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readBoolean(),
                Math.max(0, buf.readVarInt())
        );
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
