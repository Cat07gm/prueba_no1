package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/** Paquete de datos para sincronización de red. */
public record ArmandoShadowEntitySyncPayload(int entityId, boolean shadow) implements CustomPayload {

    public static final CustomPayload.Id<ArmandoShadowEntitySyncPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "armando_shadow_entity_sync")
    );

    public static final PacketCodec<RegistryByteBuf, ArmandoShadowEntitySyncPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, ArmandoShadowEntitySyncPayload::entityId,
            PacketCodecs.BOOLEAN, ArmandoShadowEntitySyncPayload::shadow,
            ArmandoShadowEntitySyncPayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
