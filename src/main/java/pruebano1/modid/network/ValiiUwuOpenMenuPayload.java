package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/** Paquete de datos para sincronización de red. */
public record ValiiUwuOpenMenuPayload(
        int entityId,
        int mode,
        boolean followingViewer,
        String followedPlayerName,
        float health,
        float maxHealth,
        int allyLevel,
        long rescueCooldownSeconds,
        long aidCooldownSeconds
) implements CustomPayload {

    public static final CustomPayload.Id<ValiiUwuOpenMenuPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "valii_uwu_open_menu")
    );

    public static final PacketCodec<RegistryByteBuf, ValiiUwuOpenMenuPayload> CODEC = PacketCodec.ofStatic(
            ValiiUwuOpenMenuPayload::write,
            ValiiUwuOpenMenuPayload::read
    );

    private static void write(RegistryByteBuf buf, ValiiUwuOpenMenuPayload p) {
        buf.writeVarInt(p.entityId());
        buf.writeVarInt(p.mode());
        buf.writeBoolean(p.followingViewer());
        buf.writeString(p.followedPlayerName() == null ? "" : p.followedPlayerName(), 64);
        buf.writeFloat(p.health());
        buf.writeFloat(p.maxHealth());
        buf.writeVarInt(p.allyLevel());
        buf.writeVarLong(p.rescueCooldownSeconds());
        buf.writeVarLong(p.aidCooldownSeconds());
    }

    private static ValiiUwuOpenMenuPayload read(RegistryByteBuf buf) {
        return new ValiiUwuOpenMenuPayload(
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readString(64),
                buf.readFloat(),
                buf.readFloat(),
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
