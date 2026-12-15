package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

public record DungeonBowArrowSyncPayload(int entityId, byte kindOrdinal, byte abilityMask) implements CustomPayload {

    public static final CustomPayload.Id<DungeonBowArrowSyncPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "dungeon_bow_arrow_sync")
    );

    public static final PacketCodec<RegistryByteBuf, DungeonBowArrowSyncPayload> CODEC = PacketCodec.ofStatic(
            DungeonBowArrowSyncPayload::write,
            DungeonBowArrowSyncPayload::read
    );

    private static void write(RegistryByteBuf buf, DungeonBowArrowSyncPayload payload) {
        buf.writeVarInt(payload.entityId());
        buf.writeByte(payload.kindOrdinal());
        buf.writeByte(payload.abilityMask());
    }

    private static DungeonBowArrowSyncPayload read(RegistryByteBuf buf) {
        return new DungeonBowArrowSyncPayload(buf.readVarInt(), buf.readByte(), buf.readByte());
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
