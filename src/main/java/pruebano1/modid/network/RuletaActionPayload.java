package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import pruebano1.modid.Prueba_no1;

/**
 * Cliente -> Servidor: acción del jugador en la Ruleta de Todo o Nada.
 */
public record RuletaActionPayload(BlockPos pos, int action, int param) implements CustomPayload {

    public static final int ACTION_SET_MODE = 0;
    public static final int ACTION_SET_CURRENCY = 1;
    public static final int ACTION_SET_BET = 2;
    public static final int ACTION_SOLO_BET_OR_DOUBLE = 3;
    public static final int ACTION_SOLO_CASH_OUT = 4;
    public static final int ACTION_PVP_JOIN = 5;
    public static final int ACTION_PVP_SPIN_OR_WITHDRAW = 6;

    public static final CustomPayload.Id<RuletaActionPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "ruleta_action")
    );

    public static final PacketCodec<RegistryByteBuf, RuletaActionPayload> CODEC = PacketCodec.ofStatic(
            RuletaActionPayload::write,
            RuletaActionPayload::read
    );

    private static void write(RegistryByteBuf buf, RuletaActionPayload payload) {
        buf.writeBlockPos(payload.pos);
        buf.writeVarInt(payload.action);
        buf.writeVarInt(payload.param);
    }

    private static RuletaActionPayload read(RegistryByteBuf buf) {
        return new RuletaActionPayload(
                buf.readBlockPos(),
                buf.readVarInt(),
                buf.readVarInt()
        );
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
