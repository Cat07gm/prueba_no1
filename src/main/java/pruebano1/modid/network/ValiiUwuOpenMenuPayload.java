package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/**
 * Servidor -> Cliente: abre el menú lateral compacto al hacer clic derecho sobre Valii Uwu.
 */
public record ValiiUwuOpenMenuPayload(
        int entityId,
        int mode,
        boolean followingViewer,
        String followedPlayerName,
        float health,
        float maxHealth
) implements CustomPayload {

    public static final CustomPayload.Id<ValiiUwuOpenMenuPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "valii_uwu_open_menu")
    );

    public static final PacketCodec<RegistryByteBuf, ValiiUwuOpenMenuPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, ValiiUwuOpenMenuPayload::entityId,
            PacketCodecs.VAR_INT, ValiiUwuOpenMenuPayload::mode,
            PacketCodecs.BOOLEAN, ValiiUwuOpenMenuPayload::followingViewer,
            PacketCodecs.STRING, ValiiUwuOpenMenuPayload::followedPlayerName,
            PacketCodecs.FLOAT, ValiiUwuOpenMenuPayload::health,
            PacketCodecs.FLOAT, ValiiUwuOpenMenuPayload::maxHealth,
            ValiiUwuOpenMenuPayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
