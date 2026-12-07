package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Paquete S2C para sincronizar jugadores electrificados a todos los clientes cercanos. */
public record ElectrifiedPlayersSyncPayload(List<Entry> entries) implements CustomPayload {

    public record Entry(
            UUID playerUuid,
            int ticksRemaining,
            int maxTicks,
            int lockedSlot,
            int seed
    ) {
    }

    public static final CustomPayload.Id<ElectrifiedPlayersSyncPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "electrified_players_sync")
    );

    public static final PacketCodec<RegistryByteBuf, ElectrifiedPlayersSyncPayload> CODEC = PacketCodec.ofStatic(
            ElectrifiedPlayersSyncPayload::write,
            ElectrifiedPlayersSyncPayload::read
    );

    private static void write(RegistryByteBuf buf, ElectrifiedPlayersSyncPayload payload) {
        buf.writeVarInt(payload.entries.size());
        for (Entry entry : payload.entries) {
            buf.writeUuid(entry.playerUuid);
            buf.writeVarInt(entry.ticksRemaining);
            buf.writeVarInt(entry.maxTicks);
            buf.writeVarInt(entry.lockedSlot);
            buf.writeInt(entry.seed);
        }
    }

    private static ElectrifiedPlayersSyncPayload read(RegistryByteBuf buf) {
        int size = Math.min(128, Math.max(0, buf.readVarInt()));
        List<Entry> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(new Entry(
                    buf.readUuid(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readInt()
            ));
        }
        return new ElectrifiedPlayersSyncPayload(list);
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
