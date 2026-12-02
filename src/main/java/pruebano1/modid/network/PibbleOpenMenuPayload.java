package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/** Paquete de datos para sincronización de red. */
public record PibbleOpenMenuPayload(
        int entityId,
        int mode,
        boolean followingViewer,
        String followedPlayerName,
        boolean lobbyAvailable,
        boolean introCompleted,
        int allyLevel,
        long rescueCooldownSeconds,
        long aidCooldownSeconds
) implements CustomPayload {

    public static final CustomPayload.Id<PibbleOpenMenuPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "pibble_open_menu")
    );

    public static final PacketCodec<RegistryByteBuf, PibbleOpenMenuPayload> CODEC = PacketCodec.ofStatic(
            PibbleOpenMenuPayload::write,
            PibbleOpenMenuPayload::read
    );

    private static void write(RegistryByteBuf buf, PibbleOpenMenuPayload p) {
        buf.writeVarInt(p.entityId());
        buf.writeVarInt(p.mode());
        buf.writeBoolean(p.followingViewer());
        buf.writeString(p.followedPlayerName() == null ? "" : p.followedPlayerName(), 64);
        buf.writeBoolean(p.lobbyAvailable());
        buf.writeBoolean(p.introCompleted());
        buf.writeVarInt(p.allyLevel());
        buf.writeVarLong(p.rescueCooldownSeconds());
        buf.writeVarLong(p.aidCooldownSeconds());
    }

    private static PibbleOpenMenuPayload read(RegistryByteBuf buf) {
        return new PibbleOpenMenuPayload(
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readString(64),
                buf.readBoolean(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readVarLong(),
                buf.readVarLong()
        );
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
