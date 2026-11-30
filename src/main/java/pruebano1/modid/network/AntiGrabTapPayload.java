package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/**
 * Paquete C2S enviado cuando el jugador atrapado por la Mano Gigante de Anti Lon Terry
 * presiona la tecla Espacio para intentar liberarse antes de que pasen los 8 segundos.
 */
public record AntiGrabTapPayload(int bossEntityId) implements CustomPayload {

    public static final CustomPayload.Id<AntiGrabTapPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "anti_grab_tap")
    );

    public static final PacketCodec<RegistryByteBuf, AntiGrabTapPayload> CODEC = new PacketCodec<>() {
        @Override
        public AntiGrabTapPayload decode(RegistryByteBuf buf) {
            return new AntiGrabTapPayload(buf.readVarInt());
        }

        @Override
        public void encode(RegistryByteBuf buf, AntiGrabTapPayload value) {
            buf.writeVarInt(value.bossEntityId());
        }
    };

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
