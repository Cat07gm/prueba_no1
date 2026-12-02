package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/** Sincronización del estado activo del evento nocturno Noche reds. */
public record NocheRedsSyncPayload(boolean active) implements CustomPayload {

    public static final CustomPayload.Id<NocheRedsSyncPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "noche_reds_sync")
    );

    public static final PacketCodec<RegistryByteBuf, NocheRedsSyncPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOLEAN, NocheRedsSyncPayload::active,
            NocheRedsSyncPayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
