package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/** Paquete de acciones administrativas para pruebas rápidas de historia. */
public record StoryAdminActionPayload(int action, int targetStepOrdinal) implements CustomPayload {

    public static final int ACTION_SET_STEP = 0;
    public static final int ACTION_COMPLETE_CURRENT = 1;
    public static final int ACTION_PREV_STEP = 2;
    public static final int ACTION_TP_CURRENT = 3;
    public static final int ACTION_GIVE_STEP_KIT = 4;
    public static final int ACTION_GIVE_COMBAT_KIT = 5;
    public static final int ACTION_SKIP_ANTI_TIMER = 6;
    public static final int ACTION_RESET_ALL = 7;

    public static final CustomPayload.Id<StoryAdminActionPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "story_admin_action")
    );

    public static final PacketCodec<RegistryByteBuf, StoryAdminActionPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, StoryAdminActionPayload::action,
            PacketCodecs.VAR_INT, StoryAdminActionPayload::targetStepOrdinal,
            StoryAdminActionPayload::new
    );

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
