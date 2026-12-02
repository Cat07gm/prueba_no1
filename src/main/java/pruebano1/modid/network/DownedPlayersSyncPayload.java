package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Paquete de datos para sincronización de red. */
public record DownedPlayersSyncPayload(List<Entry> entries) implements CustomPayload {

    public record Entry(
            UUID playerUuid,
            String playerName,
            int ticksRemaining,
            int maxTicks,
            int reviveTicks,
            int maxReviveTicks,
            String reviverName,
            double x,
            double y,
            double z,
            String dimensionId
    ) {
    }

    public static final CustomPayload.Id<DownedPlayersSyncPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "downed_players_sync")
    );

    public static final PacketCodec<RegistryByteBuf, DownedPlayersSyncPayload> CODEC = PacketCodec.ofStatic(
            DownedPlayersSyncPayload::write,
            DownedPlayersSyncPayload::read
    );

    private static void write(RegistryByteBuf buf, DownedPlayersSyncPayload payload) {
        buf.writeVarInt(payload.entries.size());
        for (Entry entry : payload.entries) {
            buf.writeUuid(entry.playerUuid);
            buf.writeString(entry.playerName, 64);
            buf.writeVarInt(entry.ticksRemaining);
            buf.writeVarInt(entry.maxTicks);
            buf.writeVarInt(entry.reviveTicks);
            buf.writeVarInt(entry.maxReviveTicks);
            buf.writeString(entry.reviverName, 64);
            buf.writeDouble(entry.x);
            buf.writeDouble(entry.y);
            buf.writeDouble(entry.z);
            buf.writeString(entry.dimensionId, 96);
        }
    }

    private static DownedPlayersSyncPayload read(RegistryByteBuf buf) {
        int size = Math.min(64, buf.readVarInt());
        List<Entry> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(new Entry(
                    buf.readUuid(),
                    buf.readString(64),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readString(64),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readString(96)
            ));
        }
        return new DownedPlayersSyncPayload(list);
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
