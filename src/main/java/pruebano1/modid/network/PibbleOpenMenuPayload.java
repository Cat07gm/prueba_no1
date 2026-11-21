package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/**
 * Servidor -> Cliente: abre el menú lateral compacto al hacer clic derecho sobre Pibble.
 */
public record PibbleOpenMenuPayload(
        int entityId,
        int mode,
        boolean followingViewer,
        String followedPlayerName,
        boolean lobbyAvailable,
        boolean introCompleted
) implements CustomPayload {

    public static final CustomPayload.Id<PibbleOpenMenuPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "pibble_open_menu")
    );

    public static final PacketCodec<RegistryByteBuf, PibbleOpenMenuPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, PibbleOpenMenuPayload::entityId,
            PacketCodecs.VAR_INT, PibbleOpenMenuPayload::mode,
            PacketCodecs.BOOLEAN, PibbleOpenMenuPayload::followingViewer,
            PacketCodecs.STRING, PibbleOpenMenuPayload::followedPlayerName,
            PacketCodecs.BOOLEAN, PibbleOpenMenuPayload::lobbyAvailable,
            PacketCodecs.BOOLEAN, PibbleOpenMenuPayload::introCompleted,
            PibbleOpenMenuPayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
