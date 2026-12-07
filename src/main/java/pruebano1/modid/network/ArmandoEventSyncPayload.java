package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/** Paquete de datos para sincronización de red de "Armando el Orden". */
public record ArmandoEventSyncPayload(boolean active, int kills, int required) implements CustomPayload {

    public static final CustomPayload.Id<ArmandoEventSyncPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "armando_event_sync")
    );

    public static final PacketCodec<RegistryByteBuf, ArmandoEventSyncPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOLEAN, ArmandoEventSyncPayload::active,
            PacketCodecs.VAR_INT, ArmandoEventSyncPayload::kills,
            PacketCodecs.VAR_INT, ArmandoEventSyncPayload::required,
            ArmandoEventSyncPayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
