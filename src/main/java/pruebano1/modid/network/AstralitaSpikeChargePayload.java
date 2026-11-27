package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

import java.util.UUID;

/**
 * Servidor -> Cliente: sincroniza las cargas actuales (0..10) de crecimiento progresivo
 * de los pinchos dorsales de Astralita Crómica para un jugador.
 */
public record AstralitaSpikeChargePayload(UUID playerUuid, int stacks) implements CustomPayload {

    public static final CustomPayload.Id<AstralitaSpikeChargePayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "astralita_spike_charge")
    );

    public static final PacketCodec<RegistryByteBuf, AstralitaSpikeChargePayload> CODEC = PacketCodec.ofStatic(
            AstralitaSpikeChargePayload::write,
            AstralitaSpikeChargePayload::read
    );

    private static void write(RegistryByteBuf buf, AstralitaSpikeChargePayload payload) {
        buf.writeUuid(payload.playerUuid());
        buf.writeVarInt(payload.stacks());
    }

    private static AstralitaSpikeChargePayload read(RegistryByteBuf buf) {
        return new AstralitaSpikeChargePayload(buf.readUuid(), buf.readVarInt());
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
