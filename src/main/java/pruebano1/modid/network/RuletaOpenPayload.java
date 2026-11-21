package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import pruebano1.modid.Prueba_no1;

import java.util.ArrayList;
import java.util.List;

/**
 * Servidor -> Cliente: abre o actualiza la pantalla de la Ruleta de Todo o Nada.
 */
public record RuletaOpenPayload(
        BlockPos pos,
        boolean openScreen,
        int mode,
        int currencyIndex,
        int betAmount,
        int soloPot,
        int soloStreak,
        String soloOwnerName,
        boolean soloActive,
        List<PotEntry> pvpEntries,
        boolean spinning,
        int spinTicksLeft,
        String lastResultText
) implements CustomPayload {

    public record PotEntry(String playerName, int amount) {
    }

    public static final CustomPayload.Id<RuletaOpenPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "ruleta_open")
    );

    public static final PacketCodec<RegistryByteBuf, RuletaOpenPayload> CODEC = PacketCodec.ofStatic(
            RuletaOpenPayload::write,
            RuletaOpenPayload::read
    );

    private static void write(RegistryByteBuf buf, RuletaOpenPayload payload) {
        buf.writeBlockPos(payload.pos);
        buf.writeBoolean(payload.openScreen);
        buf.writeVarInt(payload.mode);
        buf.writeVarInt(payload.currencyIndex);
        buf.writeVarInt(payload.betAmount);
        buf.writeVarInt(payload.soloPot);
        buf.writeVarInt(payload.soloStreak);
        buf.writeString(payload.soloOwnerName, 64);
        buf.writeBoolean(payload.soloActive);
        buf.writeVarInt(payload.pvpEntries.size());
        for (PotEntry e : payload.pvpEntries) {
            buf.writeString(e.playerName, 64);
            buf.writeVarInt(e.amount);
        }
        buf.writeBoolean(payload.spinning);
        buf.writeVarInt(payload.spinTicksLeft);
        buf.writeString(payload.lastResultText, 256);
    }

    private static RuletaOpenPayload read(RegistryByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        boolean openScreen = buf.readBoolean();
        int mode = buf.readVarInt();
        int currencyIndex = buf.readVarInt();
        int betAmount = buf.readVarInt();
        int soloPot = buf.readVarInt();
        int soloStreak = buf.readVarInt();
        String soloOwnerName = buf.readString(64);
        boolean soloActive = buf.readBoolean();
        int count = Math.min(32, buf.readVarInt());
        List<PotEntry> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            list.add(new PotEntry(buf.readString(64), buf.readVarInt()));
        }
        boolean spinning = buf.readBoolean();
        int spinTicksLeft = buf.readVarInt();
        String lastResultText = buf.readString(256);
        return new RuletaOpenPayload(
                pos, openScreen, mode, currencyIndex, betAmount,
                soloPot, soloStreak, soloOwnerName, soloActive,
                list, spinning, spinTicksLeft, lastResultText
        );
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
