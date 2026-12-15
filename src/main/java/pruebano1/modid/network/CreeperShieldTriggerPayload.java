package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

import java.util.UUID;

public record CreeperShieldTriggerPayload(UUID playerUuid, boolean golden) implements CustomPayload {

    public static final CustomPayload.Id<CreeperShieldTriggerPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "creeper_shield_trigger")
    );

    public static final PacketCodec<RegistryByteBuf, CreeperShieldTriggerPayload> CODEC = PacketCodec.ofStatic(
            CreeperShieldTriggerPayload::write,
            CreeperShieldTriggerPayload::read
    );

    private static void write(RegistryByteBuf buf, CreeperShieldTriggerPayload payload) {
        buf.writeUuid(payload.playerUuid());
        buf.writeBoolean(payload.golden());
    }

    private static CreeperShieldTriggerPayload read(RegistryByteBuf buf) {
        return new CreeperShieldTriggerPayload(buf.readUuid(), buf.readBoolean());
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
