package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/** Solicitud cliente -> servidor para reconectar bloques (ventanas, muros, vallas, escaleras) en los chunks cargados. */
public record RefreshRenderedBlocksPayload(int chunkRadius) implements CustomPayload {

    public static final CustomPayload.Id<RefreshRenderedBlocksPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "refresh_rendered_blocks")
    );

    public static final PacketCodec<RegistryByteBuf, RefreshRenderedBlocksPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, RefreshRenderedBlocksPayload::chunkRadius,
            RefreshRenderedBlocksPayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
