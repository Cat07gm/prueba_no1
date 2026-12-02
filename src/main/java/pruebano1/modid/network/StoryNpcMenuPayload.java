package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/** Payload S2C para abrir el menú lateral izquierdo de NPCs de historia y misiones. */
public record StoryNpcMenuPayload(
        int entityId,
        String npcKey,
        String displayName,
        String subtitle,
        int mode,
        boolean followingViewer,
        String followedPlayerName,
        boolean canReturnLobby,
        int borderColorArgb,
        boolean showQuestButton,
        String questButtonLabel,
        boolean questCompleted,
        String aidButtonLabel,
        long aidCooldownSeconds
) implements CustomPayload {

    public static final Id<StoryNpcMenuPayload> ID =
            new Id<>(Identifier.of(Prueba_no1.MOD_ID, "story_npc_menu"));

    public static final PacketCodec<RegistryByteBuf, StoryNpcMenuPayload> CODEC = PacketCodec.ofStatic(
            StoryNpcMenuPayload::write,
            StoryNpcMenuPayload::read
    );

    private static void write(RegistryByteBuf buf, StoryNpcMenuPayload payload) {
        buf.writeVarInt(payload.entityId());
        buf.writeString(payload.npcKey() == null ? "" : payload.npcKey(), 64);
        buf.writeString(payload.displayName() == null ? "" : payload.displayName(), 64);
        buf.writeString(payload.subtitle() == null ? "" : payload.subtitle(), 160);
        buf.writeVarInt(payload.mode());
        buf.writeBoolean(payload.followingViewer());
        buf.writeString(payload.followedPlayerName() == null ? "" : payload.followedPlayerName(), 64);
        buf.writeBoolean(payload.canReturnLobby());
        buf.writeInt(payload.borderColorArgb());
        buf.writeBoolean(payload.showQuestButton());
        buf.writeString(payload.questButtonLabel() == null ? "" : payload.questButtonLabel(), 96);
        buf.writeBoolean(payload.questCompleted());
        buf.writeString(payload.aidButtonLabel() == null ? "" : payload.aidButtonLabel(), 96);
        buf.writeVarLong(Math.max(0L, payload.aidCooldownSeconds()));
    }

    private static StoryNpcMenuPayload read(RegistryByteBuf buf) {
        int entityId = buf.readVarInt();
        String npcKey = buf.readString(64);
        String displayName = buf.readString(64);
        String subtitle = buf.readString(160);
        int mode = buf.readVarInt();
        boolean followingViewer = buf.readBoolean();
        String followedPlayerName = buf.readString(64);
        boolean canReturnLobby = buf.readBoolean();
        int borderColorArgb = buf.readInt();
        boolean showQuestButton = buf.readBoolean();
        String questButtonLabel = buf.readString(96);
        boolean questCompleted = buf.readBoolean();
        String aidButtonLabel = buf.readString(96);
        long aidCooldownSeconds = Math.max(0L, buf.readVarLong());
        return new StoryNpcMenuPayload(
                entityId,
                npcKey,
                displayName,
                subtitle,
                mode,
                followingViewer,
                followedPlayerName,
                canReturnLobby,
                borderColorArgb,
                showQuestButton,
                questButtonLabel,
                questCompleted,
                aidButtonLabel,
                aidCooldownSeconds
        );
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
