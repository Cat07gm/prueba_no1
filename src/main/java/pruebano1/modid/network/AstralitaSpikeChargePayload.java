package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

import java.util.UUID;

public record AstralitaSpikeChargePayload(UUID playerUuid, float charge, boolean decaying, int holdTicks) implements CustomPayload {

    public static final CustomPayload.Id<AstralitaSpikeChargePayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "astralita_spike_charge")
    );

    public static final PacketCodec<RegistryByteBuf, AstralitaSpikeChargePayload> CODEC = PacketCodec.ofStatic(
            AstralitaSpikeChargePayload::write,
            AstralitaSpikeChargePayload::read
    );

    private static void write(RegistryByteBuf buf, AstralitaSpikeChargePayload payload) {
        buf.writeUuid(payload.playerUuid());
        buf.writeFloat(payload.charge());
        buf.writeBoolean(payload.decaying());
        buf.writeVarInt(Math.max(0, payload.holdTicks()));
    }

    private static AstralitaSpikeChargePayload read(RegistryByteBuf buf) {
        return new AstralitaSpikeChargePayload(buf.readUuid(), buf.readFloat(), buf.readBoolean(), buf.readVarInt());
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
