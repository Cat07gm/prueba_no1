package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/** Paquete de datos para sincronización de red. */
public record ArmandoEventSyncPayload(boolean active) implements CustomPayload {

    public static final CustomPayload.Id<ArmandoEventSyncPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "armando_event_sync")
    );

    public static final PacketCodec<RegistryByteBuf, ArmandoEventSyncPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOLEAN, ArmandoEventSyncPayload::active,
            ArmandoEventSyncPayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
