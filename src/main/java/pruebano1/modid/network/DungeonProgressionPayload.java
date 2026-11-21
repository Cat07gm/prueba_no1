package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

import java.util.ArrayList;
import java.util.List;

/**
 * Sincroniza del servidor a los clientes el progreso global de dungeons completadas,
 * etapas desbloqueadas por los NPCs, subjefes derrotados y entradas analizadas con la Lupa,
 * actualizando dinámicamente el Mapa de Progresión y la Enciclopedia.
 */
public record DungeonProgressionPayload(
        List<String> completedDungeonIds,
        List<String> briefedDungeonIds,
        List<String> defeatedMiniBossIds,
        List<String> discoveredEntryIds
) implements CustomPayload {

    public static final CustomPayload.Id<DungeonProgressionPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "dungeon_progression")
    );

    public static final PacketCodec<RegistryByteBuf, DungeonProgressionPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.collection(ArrayList::new, PacketCodecs.STRING),
            DungeonProgressionPayload::completedDungeonIds,
            PacketCodecs.collection(ArrayList::new, PacketCodecs.STRING),
            DungeonProgressionPayload::briefedDungeonIds,
            PacketCodecs.collection(ArrayList::new, PacketCodecs.STRING),
            DungeonProgressionPayload::defeatedMiniBossIds,
            PacketCodecs.collection(ArrayList::new, PacketCodecs.STRING),
            DungeonProgressionPayload::discoveredEntryIds,
            DungeonProgressionPayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
