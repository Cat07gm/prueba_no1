package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/**
 * Sincroniza con el cliente la ubicación de la dungeon única "La Cisterna",
 * su nivel de agua subterráneo y si la Fase 2 de Dama del Abismo activó la oscuridad abisal.
 */
public record CisternaBoundsPayload(
        boolean hasBounds,
        int centerX,
        int baseY,
        int centerZ,
        int radius,
        int waterSurfaceY,
        boolean phase2Darkness
) implements CustomPayload {

    public static final CustomPayload.Id<CisternaBoundsPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "cisterna_bounds")
    );

    public static final PacketCodec<RegistryByteBuf, CisternaBoundsPayload> CODEC = new PacketCodec<>() {
        @Override
        public CisternaBoundsPayload decode(RegistryByteBuf buf) {
            boolean has = buf.readBoolean();
            if (!has) {
                return empty();
            }
            return new CisternaBoundsPayload(
                    true,
                    buf.readInt(),
                    buf.readInt(),
                    buf.readInt(),
                    buf.readInt(),
                    buf.readInt(),
                    buf.readBoolean()
            );
        }

        @Override
        public void encode(RegistryByteBuf buf, CisternaBoundsPayload value) {
            buf.writeBoolean(value.hasBounds());
            if (value.hasBounds()) {
                buf.writeInt(value.centerX());
                buf.writeInt(value.baseY());
                buf.writeInt(value.centerZ());
                buf.writeInt(value.radius());
                buf.writeInt(value.waterSurfaceY());
                buf.writeBoolean(value.phase2Darkness());
            }
        }
    };

    public static CisternaBoundsPayload empty() {
        return new CisternaBoundsPayload(false, 0, 64, 0, 0, 0, false);
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
