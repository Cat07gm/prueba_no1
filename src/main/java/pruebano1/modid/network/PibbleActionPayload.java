package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/** Paquete de datos para sincronización de red. */
public record PibbleActionPayload(int entityId, int action, String dialogueId) implements CustomPayload {

    public static final int ACTION_FOLLOW = 0;
    public static final int ACTION_STAY = 1;
    public static final int ACTION_RETURN_LOBBY = 2;
    public static final int ACTION_START_DIALOGUE = 3;
    public static final int ACTION_UPGRADE_LEVEL = 4;
    public static final int ACTION_TALK_CURRENT = 5;
    public static final int ACTION_WANDER = 6;
    public static final int ACTION_RECOVER_LOOT = 7;
    public static final int ACTION_GUIDE_KIT = 8;

    public static final CustomPayload.Id<PibbleActionPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "pibble_action")
    );

    public static final PacketCodec<RegistryByteBuf, PibbleActionPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, PibbleActionPayload::entityId,
            PacketCodecs.VAR_INT, PibbleActionPayload::action,
            PacketCodecs.STRING, PibbleActionPayload::dialogueId,
            PibbleActionPayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
