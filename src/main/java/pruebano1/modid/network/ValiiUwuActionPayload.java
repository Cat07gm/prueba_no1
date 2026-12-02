package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/** Paquete de datos para sincronización de red. */
public record ValiiUwuActionPayload(int entityId, int action, String topicId) implements CustomPayload {

    public static final int ACTION_FOLLOW = 0;
    public static final int ACTION_STAY = 1;
    public static final int ACTION_WANDER = 2;
    public static final int ACTION_RETURN_LOBBY = 3;
    public static final int ACTION_TALK = 4;
    public static final int ACTION_UPGRADE_LEVEL = 5;
    public static final int ACTION_START_TOPIC = 6;
    public static final int ACTION_RECOVER_LOOT = 7;
    public static final int ACTION_FAIRY_BLESSING = 8;

    public static final CustomPayload.Id<ValiiUwuActionPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "valii_uwu_action")
    );

    public static final PacketCodec<RegistryByteBuf, ValiiUwuActionPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, ValiiUwuActionPayload::entityId,
            PacketCodecs.VAR_INT, ValiiUwuActionPayload::action,
            PacketCodecs.STRING, ValiiUwuActionPayload::topicId,
            ValiiUwuActionPayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
