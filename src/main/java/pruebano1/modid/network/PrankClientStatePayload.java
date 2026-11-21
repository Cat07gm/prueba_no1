package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/**
 * Servidor -> Cliente: sincroniza efectos visuales y avisos en HUD del Anexador y Shot de Yakult.
 */
public record PrankClientStatePayload(int anexadoTicks, String anexadorName, int yakultDizzyTicks) implements CustomPayload {

    public static final CustomPayload.Id<PrankClientStatePayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "prank_client_state")
    );

    public static final PacketCodec<RegistryByteBuf, PrankClientStatePayload> CODEC = PacketCodec.ofStatic(
            PrankClientStatePayload::write,
            PrankClientStatePayload::read
    );

    private static void write(RegistryByteBuf buf, PrankClientStatePayload payload) {
        buf.writeVarInt(payload.anexadoTicks);
        buf.writeString(payload.anexadorName, 64);
        buf.writeVarInt(payload.yakultDizzyTicks);
    }

    private static PrankClientStatePayload read(RegistryByteBuf buf) {
        return new PrankClientStatePayload(
                buf.readVarInt(),
                buf.readString(64),
                buf.readVarInt()
        );
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
