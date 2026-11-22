package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/**
 * Notifica al cliente que un Encapuchado Morado lo roció con pintura en aerosol,
 * manchando únicamente las orillas de la pantalla durante unos segundos sin cegarlo.
 */
public record SprayPaintSplatterPayload(int durationTicks, int seed) implements CustomPayload {

    public static final CustomPayload.Id<SprayPaintSplatterPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "spray_paint_splatter")
    );

    public static final PacketCodec<RegistryByteBuf, SprayPaintSplatterPayload> CODEC = new PacketCodec<>() {
        @Override
        public SprayPaintSplatterPayload decode(RegistryByteBuf buf) {
            return new SprayPaintSplatterPayload(buf.readInt(), buf.readInt());
        }

        @Override
        public void encode(RegistryByteBuf buf, SprayPaintSplatterPayload value) {
            buf.writeInt(value.durationTicks());
            buf.writeInt(value.seed());
        }
    };

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
