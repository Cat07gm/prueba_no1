package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/**
 * Ordena al cliente reproducir la onda expansiva glitch de Anti-Lon Terry
 * desde la dirección exacta del Spawn hacia la posición actual del jugador.
 */
public record AntiGlitchWavePayload(
        long day,
        double spawnX,
        double spawnZ,
        boolean immediate
) implements CustomPayload {

    public static final CustomPayload.Id<AntiGlitchWavePayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "anti_glitch_wave")
    );

    public static final PacketCodec<RegistryByteBuf, AntiGlitchWavePayload> CODEC = new PacketCodec<>() {
        @Override
        public AntiGlitchWavePayload decode(RegistryByteBuf buf) {
            return new AntiGlitchWavePayload(
                    buf.readLong(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readBoolean()
            );
        }

        @Override
        public void encode(RegistryByteBuf buf, AntiGlitchWavePayload value) {
            buf.writeLong(value.day());
            buf.writeDouble(value.spawnX());
            buf.writeDouble(value.spawnZ());
            buf.writeBoolean(value.immediate());
        }
    };

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
