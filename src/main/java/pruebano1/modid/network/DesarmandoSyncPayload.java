package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/** Sincroniza el estado de la noche "Desarmando el Desorden" y su misión de equipo. */
public record DesarmandoSyncPayload(
        boolean active,
        int kills,
        int required,
        boolean questCompleted,
        boolean everStarted
) implements CustomPayload {

    public static final CustomPayload.Id<DesarmandoSyncPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "desarmando_sync")
    );

    public static final PacketCodec<RegistryByteBuf, DesarmandoSyncPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOLEAN, DesarmandoSyncPayload::active,
            PacketCodecs.VAR_INT, DesarmandoSyncPayload::kills,
            PacketCodecs.VAR_INT, DesarmandoSyncPayload::required,
            PacketCodecs.BOOLEAN, DesarmandoSyncPayload::questCompleted,
            PacketCodecs.BOOLEAN, DesarmandoSyncPayload::everStarted,
            DesarmandoSyncPayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
