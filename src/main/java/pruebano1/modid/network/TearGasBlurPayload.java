package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/** Paquete S2C para activar o refrescar el desenfoque por gas lacrimógeno en el cliente. */
public record TearGasBlurPayload(int durationTicks, float intensity) implements CustomPayload {

    public static final CustomPayload.Id<TearGasBlurPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "tear_gas_blur")
    );

    public static final PacketCodec<RegistryByteBuf, TearGasBlurPayload> CODEC = new PacketCodec<>() {
        @Override
        public TearGasBlurPayload decode(RegistryByteBuf buf) {
            return new TearGasBlurPayload(buf.readVarInt(), buf.readFloat());
        }

        @Override
        public void encode(RegistryByteBuf buf, TearGasBlurPayload value) {
            buf.writeVarInt(value.durationTicks());
            buf.writeFloat(value.intensity());
        }
    };

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
