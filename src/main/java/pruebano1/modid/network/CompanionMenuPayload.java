package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/**
 * Servidor -> Cliente: abre el menú compacto de órdenes para aliados como Charlie Kirk y AMLO.
 */
public record CompanionMenuPayload(
        int entityId,
        String npcKey,
        String displayName,
        int mode,
        boolean followingViewer,
        String followedPlayerName,
        float health,
        float maxHealth,
        int accentColorRgb
) implements CustomPayload {

    public static final CustomPayload.Id<CompanionMenuPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "companion_menu")
    );

    public static final PacketCodec<RegistryByteBuf, CompanionMenuPayload> CODEC = PacketCodec.ofStatic(
            CompanionMenuPayload::write,
            CompanionMenuPayload::read
    );

    private static void write(RegistryByteBuf buf, CompanionMenuPayload payload) {
        buf.writeVarInt(payload.entityId());
        buf.writeString(payload.npcKey() == null ? "" : payload.npcKey(), 128);
        buf.writeString(payload.displayName() == null ? "" : payload.displayName(), 128);
        buf.writeVarInt(payload.mode());
        buf.writeBoolean(payload.followingViewer());
        buf.writeString(payload.followedPlayerName() == null ? "" : payload.followedPlayerName(), 128);
        buf.writeFloat(payload.health());
        buf.writeFloat(payload.maxHealth());
        buf.writeInt(payload.accentColorRgb());
    }

    private static CompanionMenuPayload read(RegistryByteBuf buf) {
        return new CompanionMenuPayload(
                buf.readVarInt(),
                buf.readString(128),
                buf.readString(128),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readString(128),
                buf.readFloat(),
                buf.readFloat(),
                buf.readInt()
        );
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
