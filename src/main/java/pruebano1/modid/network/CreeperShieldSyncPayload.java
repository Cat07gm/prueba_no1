package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

public record CreeperShieldSyncPayload(int tier, int charges) implements CustomPayload {

    public static final CustomPayload.Id<CreeperShieldSyncPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "creeper_shield_sync")
    );

    public static final PacketCodec<RegistryByteBuf, CreeperShieldSyncPayload> CODEC = PacketCodec.ofStatic(
            CreeperShieldSyncPayload::write,
            CreeperShieldSyncPayload::read
    );

    private static void write(RegistryByteBuf buf, CreeperShieldSyncPayload payload) {
        buf.writeVarInt(Math.max(0, payload.tier()));
        buf.writeVarInt(Math.max(0, payload.charges()));
    }

    private static CreeperShieldSyncPayload read(RegistryByteBuf buf) {
        return new CreeperShieldSyncPayload(buf.readVarInt(), buf.readVarInt());
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
