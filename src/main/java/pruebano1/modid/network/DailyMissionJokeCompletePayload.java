package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/** Paquete C2S para completar al instante una misión diaria broma y cambiarla por una normal. */
public record DailyMissionJokeCompletePayload(boolean fiveDay) implements CustomPayload {

    public static final CustomPayload.Id<DailyMissionJokeCompletePayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "daily_mission_joke_complete")
    );

    public static final PacketCodec<RegistryByteBuf, DailyMissionJokeCompletePayload> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOLEAN, DailyMissionJokeCompletePayload::fiveDay,
            DailyMissionJokeCompletePayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
