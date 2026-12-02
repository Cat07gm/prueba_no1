package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/** Payload C2S para acciones del menú de NPCs de historia y misiones. */
public record StoryNpcActionPayload(
        int entityId,
        int action,
        String npcKey,
        String topicId
) implements CustomPayload {

    public static final int ACTION_TALK_CURRENT = 1;
    public static final int ACTION_START_TOPIC = 2;
    public static final int ACTION_QUEST = 3;
    public static final int ACTION_AID = 4;
    public static final int ACTION_FOLLOW = 5;
    public static final int ACTION_WANDER = 6;
    public static final int ACTION_STAY = 7;
    public static final int ACTION_RETURN_LOBBY = 8;

    public static final Id<StoryNpcActionPayload> ID =
            new Id<>(Identifier.of(Prueba_no1.MOD_ID, "story_npc_action"));

    public static final PacketCodec<RegistryByteBuf, StoryNpcActionPayload> CODEC = PacketCodec.ofStatic(
            StoryNpcActionPayload::write,
            StoryNpcActionPayload::read
    );

    private static void write(RegistryByteBuf buf, StoryNpcActionPayload payload) {
        buf.writeVarInt(payload.entityId());
        buf.writeVarInt(payload.action());
        buf.writeString(payload.npcKey() == null ? "" : payload.npcKey(), 64);
        buf.writeString(payload.topicId() == null ? "" : payload.topicId(), 64);
    }

    private static StoryNpcActionPayload read(RegistryByteBuf buf) {
        int entityId = buf.readVarInt();
        int action = buf.readVarInt();
        String npcKey = buf.readString(64);
        String topicId = buf.readString(64);
        return new StoryNpcActionPayload(entityId, action, npcKey, topicId);
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
