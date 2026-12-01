package pruebano1.modid.network;

import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import pruebano1.modid.Prueba_no1;
import net.minecraft.util.Identifier;

/** Paquete de datos para sincronización de red. */
public record PocketTotemPopPayload(ItemStack stack) implements CustomPayload {

    public static final CustomPayload.Id<PocketTotemPopPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "pocket_totem_pop")
    );

    public static final PacketCodec<RegistryByteBuf, PocketTotemPopPayload> CODEC = PacketCodec.tuple(
            ItemStack.OPTIONAL_PACKET_CODEC, PocketTotemPopPayload::stack,
            PocketTotemPopPayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
