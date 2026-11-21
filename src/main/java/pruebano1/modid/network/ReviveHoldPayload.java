package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

import java.util.UUID;

/**
 * Cliente -> Servidor: notifica si un jugador mantiene clic derecho para levantar a un compañero caído.
 */
public record ReviveHoldPayload(UUID targetUuid, boolean holding) implements CustomPayload {

    public static final CustomPayload.Id<ReviveHoldPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "revive_hold")
    );

    public static final PacketCodec<RegistryByteBuf, ReviveHoldPayload> CODEC = PacketCodec.ofStatic(
            ReviveHoldPayload::write,
            ReviveHoldPayload::read
    );

    private static void write(RegistryByteBuf buf, ReviveHoldPayload payload) {
        buf.writeUuid(payload.targetUuid);
        buf.writeBoolean(payload.holding);
    }

    private static ReviveHoldPayload read(RegistryByteBuf buf) {
        return new ReviveHoldPayload(buf.readUuid(), buf.readBoolean());
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
