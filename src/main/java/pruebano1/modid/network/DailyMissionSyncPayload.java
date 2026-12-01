package pruebano1.modid.network;

import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

import java.util.ArrayList;
import java.util.List;

/** Paquete de datos para sincronización de red. */
public record DailyMissionSyncPayload(
        boolean active,
        int cycleId,
        String dateLabel,
        String missionId,
        int progress,
        int target,
        boolean completed,
        boolean claimed,
        boolean triggerToast,
        List<ItemStack> revealedRewards,
        boolean fiveDayActive,
        int fiveDayCycleId,
        String fiveDayLabel,
        String fiveDayMissionId,
        int fiveDayProgress,
        int fiveDayTarget,
        boolean fiveDayCompleted,
        boolean fiveDayClaimed,
        List<ItemStack> fiveDayRevealedRewards
) implements CustomPayload {

    public static final CustomPayload.Id<DailyMissionSyncPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "daily_mission_sync")
    );

    public static final PacketCodec<RegistryByteBuf, DailyMissionSyncPayload> CODEC = PacketCodec.ofStatic(
            DailyMissionSyncPayload::write,
            DailyMissionSyncPayload::read
    );

    private static void write(RegistryByteBuf buf, DailyMissionSyncPayload payload) {
        buf.writeBoolean(payload.active());
        buf.writeVarInt(payload.cycleId());
        buf.writeString(payload.dateLabel() == null ? "" : payload.dateLabel(), 64);
        buf.writeString(payload.missionId() == null ? "" : payload.missionId(), 64);
        buf.writeVarInt(Math.max(0, payload.progress()));
        buf.writeVarInt(Math.max(0, payload.target()));
        buf.writeBoolean(payload.completed());
        buf.writeBoolean(payload.claimed());
        buf.writeBoolean(payload.triggerToast());

        writeRewards(buf, payload.claimed() ? payload.revealedRewards() : List.of());

        buf.writeBoolean(payload.fiveDayActive());
        buf.writeVarInt(payload.fiveDayCycleId());
        buf.writeString(payload.fiveDayLabel() == null ? "" : payload.fiveDayLabel(), 64);
        buf.writeString(payload.fiveDayMissionId() == null ? "" : payload.fiveDayMissionId(), 64);
        buf.writeVarInt(Math.max(0, payload.fiveDayProgress()));
        buf.writeVarInt(Math.max(0, payload.fiveDayTarget()));
        buf.writeBoolean(payload.fiveDayCompleted());
        buf.writeBoolean(payload.fiveDayClaimed());

        writeRewards(buf, payload.fiveDayClaimed() ? payload.fiveDayRevealedRewards() : List.of());
    }

    private static void writeRewards(RegistryByteBuf buf, List<ItemStack> rewardsList) {
        List<ItemStack> rewards = rewardsList != null ? rewardsList : List.of();
        buf.writeVarInt(rewards.size());
        for (ItemStack stack : rewards) {
            ItemStack.OPTIONAL_PACKET_CODEC.encode(buf, stack == null ? ItemStack.EMPTY : stack);
        }
    }

    private static DailyMissionSyncPayload read(RegistryByteBuf buf) {
        boolean active = buf.readBoolean();
        int cycleId = buf.readVarInt();
        String dateLabel = buf.readString(64);
        String missionId = buf.readString(64);
        int progress = buf.readVarInt();
        int target = buf.readVarInt();
        boolean completed = buf.readBoolean();
        boolean claimed = buf.readBoolean();
        boolean triggerToast = buf.readBoolean();
        List<ItemStack> rewards = readRewards(buf);

        boolean fiveDayActive = buf.readBoolean();
        int fiveDayCycleId = buf.readVarInt();
        String fiveDayLabel = buf.readString(64);
        String fiveDayMissionId = buf.readString(64);
        int fiveDayProgress = buf.readVarInt();
        int fiveDayTarget = buf.readVarInt();
        boolean fiveDayCompleted = buf.readBoolean();
        boolean fiveDayClaimed = buf.readBoolean();
        List<ItemStack> fiveDayRewards = readRewards(buf);

        return new DailyMissionSyncPayload(
                active,
                cycleId,
                dateLabel,
                missionId,
                progress,
                target,
                completed,
                claimed,
                triggerToast,
                rewards,
                fiveDayActive,
                fiveDayCycleId,
                fiveDayLabel,
                fiveDayMissionId,
                fiveDayProgress,
                fiveDayTarget,
                fiveDayCompleted,
                fiveDayClaimed,
                fiveDayRewards
        );
    }

    private static List<ItemStack> readRewards(RegistryByteBuf buf) {
        int rewardCount = Math.max(0, Math.min(32, buf.readVarInt()));
        List<ItemStack> rewards = new ArrayList<>(rewardCount);
        for (int i = 0; i < rewardCount; i++) {
            ItemStack decoded = ItemStack.OPTIONAL_PACKET_CODEC.decode(buf);
            if (!decoded.isEmpty()) {
                rewards.add(decoded);
            }
        }
        return List.copyOf(rewards);
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
