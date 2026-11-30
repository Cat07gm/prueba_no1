package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Sincroniza al cliente los límites exactos de la Explanada Principal de la 6.ª Dungeon
 * (Anti Lon Terry en El End), si el campo de fuerza está activo y qué jugadores están atrapados dentro.
 */
public record AntiArenaStatePayload(
        boolean present,
        int centerX,
        int baseY,
        int centerZ,
        int halfSpan,
        int wallHeight,
        boolean barrierActive,
        int encounterStage,
        int restTicksRemaining,
        List<UUID> trappedPlayers
) implements CustomPayload {

    public static final CustomPayload.Id<AntiArenaStatePayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "anti_arena_state")
    );

    public static final PacketCodec<RegistryByteBuf, AntiArenaStatePayload> CODEC = new PacketCodec<>() {
        @Override
        public AntiArenaStatePayload decode(RegistryByteBuf buf) {
            boolean present = buf.readBoolean();
            int centerX = buf.readVarInt();
            int baseY = buf.readVarInt();
            int centerZ = buf.readVarInt();
            int halfSpan = buf.readVarInt();
            int wallHeight = buf.readVarInt();
            boolean barrierActive = buf.readBoolean();
            int encounterStage = buf.readVarInt();
            int restTicksRemaining = buf.readVarInt();
            int count = Math.max(0, Math.min(256, buf.readVarInt()));
            List<UUID> trapped = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                trapped.add(buf.readUuid());
            }
            return new AntiArenaStatePayload(present, centerX, baseY, centerZ, halfSpan, wallHeight,
                    barrierActive, encounterStage, restTicksRemaining, List.copyOf(trapped));
        }

        @Override
        public void encode(RegistryByteBuf buf, AntiArenaStatePayload value) {
            buf.writeBoolean(value.present());
            buf.writeVarInt(value.centerX());
            buf.writeVarInt(value.baseY());
            buf.writeVarInt(value.centerZ());
            buf.writeVarInt(value.halfSpan());
            buf.writeVarInt(value.wallHeight());
            buf.writeBoolean(value.barrierActive());
            buf.writeVarInt(value.encounterStage());
            buf.writeVarInt(value.restTicksRemaining());
            List<UUID> list = value.trappedPlayers() != null ? value.trappedPlayers() : List.of();
            buf.writeVarInt(list.size());
            for (UUID id : list) {
                buf.writeUuid(id);
            }
        }
    };

    public static AntiArenaStatePayload empty() {
        return new AntiArenaStatePayload(false, 0, 64, 0, 28, 18, false, 0, 0, List.of());
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
