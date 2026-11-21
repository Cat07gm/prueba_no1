package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

import java.util.ArrayList;
import java.util.List;

/**
 * Servidor -> Cliente: envía el historial completo del Mural de Muertes de la Torre ADN.
 */
public record DeathMuralOpenPayload(
        int totalDeaths,
        List<PlayerDeathEntry> players,
        List<BossKillEntry> bosses
) implements CustomPayload {

    public record PlayerDeathEntry(String name, int deaths, int currentStreakMinutes, String lastCause) {
    }

    public record BossKillEntry(String bossId, String bossName, int kills) {
    }

    public static final CustomPayload.Id<DeathMuralOpenPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "death_mural_open")
    );

    public static final PacketCodec<RegistryByteBuf, DeathMuralOpenPayload> CODEC = PacketCodec.ofStatic(
            DeathMuralOpenPayload::write,
            DeathMuralOpenPayload::read
    );

    private static void write(RegistryByteBuf buf, DeathMuralOpenPayload payload) {
        buf.writeVarInt(payload.totalDeaths);
        buf.writeVarInt(payload.players.size());
        for (PlayerDeathEntry p : payload.players) {
            buf.writeString(p.name, 64);
            buf.writeVarInt(p.deaths);
            buf.writeVarInt(p.currentStreakMinutes);
            buf.writeString(p.lastCause, 128);
        }
        buf.writeVarInt(payload.bosses.size());
        for (BossKillEntry b : payload.bosses) {
            buf.writeString(b.bossId, 64);
            buf.writeString(b.bossName, 64);
            buf.writeVarInt(b.kills);
        }
    }

    private static DeathMuralOpenPayload read(RegistryByteBuf buf) {
        int totalDeaths = buf.readVarInt();
        int playerCount = Math.min(128, buf.readVarInt());
        List<PlayerDeathEntry> players = new ArrayList<>(playerCount);
        for (int i = 0; i < playerCount; i++) {
            players.add(new PlayerDeathEntry(
                    buf.readString(64),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readString(128)
            ));
        }
        int bossCount = Math.min(32, buf.readVarInt());
        List<BossKillEntry> bosses = new ArrayList<>(bossCount);
        for (int i = 0; i < bossCount; i++) {
            bosses.add(new BossKillEntry(
                    buf.readString(64),
                    buf.readString(64),
                    buf.readVarInt()
            ));
        }
        return new DeathMuralOpenPayload(totalDeaths, players, bosses);
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
