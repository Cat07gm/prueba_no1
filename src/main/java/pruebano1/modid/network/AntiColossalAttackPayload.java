package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public record AntiColossalAttackPayload(
        int bossEntityId,
        int mode,
        int elapsedTicks,
        int totalTicks,
        double arenaCenterX,
        double arenaBaseY,
        double arenaCenterZ,
        double arenaHalfSpan,
        double leftTargetX,
        double leftTargetY,
        double leftTargetZ,
        double rightTargetX,
        double rightTargetY,
        double rightTargetZ,
        float crushRadius,
        List<GrabEntry> grabs,
        int phase3Side,
        int phase3TeleportTicks,
        MechanicHudState mechanicHud,
        List<TetherEntry> tethers
) implements CustomPayload {

    public record GrabEntry(
            @Nullable UUID playerUuid,
            double x,
            double y,
            double z,
            int elapsedTicks,
            int currentTaps,
            int requiredTaps,
            int outcome,
            float handYawRad,
            boolean leftHand
    ) {}

    public record TetherEntry(
            @Nullable UUID playerAUuid,
            @Nullable UUID playerBUuid,
            double anchorX,
            double anchorY,
            double anchorZ,
            int ticksLeft,
            int totalTicks,
            float maxDist
    ) {}

    public record MechanicHudState(
            int gazeTicksLeft,
            int gazeTotalTicks,
            boolean tetherActive,
            int tetherTicksLeft,
            float tetherDistance,
            float tetherMaxDist,
            boolean virusActive,
            boolean virusIsCarrier,
            int virusTicksLeft,
            double virusPadX,
            double virusPadY,
            double virusPadZ
    ) {
        public static final MechanicHudState NONE = new MechanicHudState(
                0, 1,
                false, 0, 0.0F, 7.0F,
                false, false, 0, 0.0D, 0.0D, 0.0D
        );

        public boolean hasAny() {
            return gazeTicksLeft > 0 || tetherActive || virusActive;
        }
    }

    public static final int MODE_NONE = 0;
    public static final int MODE_COLOSSAL_CRUSH = 1;
    public static final int MODE_HAND_GRAB = 2;
    public static final int MODE_PHASE3_PRESENCE = 3;
    public static final int MODE_LASER_SWEEP = 4;
    public static final int MODE_MECHANIC_HUD = 5;
    public static final int MODE_OVERWORLD_FIST_SLAM = 6;
    public static final int MODE_SKY_LASER = 7;

    public static final int GRAB_OUTCOME_HOLDING = 0;
    public static final int GRAB_OUTCOME_ESCAPED = 1;
    public static final int GRAB_OUTCOME_CRUSHED = 2;

    public static final CustomPayload.Id<AntiColossalAttackPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "anti_colossal_attack")
    );

    public static final PacketCodec<RegistryByteBuf, AntiColossalAttackPayload> CODEC = new PacketCodec<>() {
        @Override
        public AntiColossalAttackPayload decode(RegistryByteBuf buf) {
            int bossEntityId = buf.readVarInt();
            int mode = buf.readVarInt();
            int elapsedTicks = buf.readVarInt();
            int totalTicks = buf.readVarInt();
            double arenaCenterX = buf.readDouble();
            double arenaBaseY = buf.readDouble();
            double arenaCenterZ = buf.readDouble();
            double arenaHalfSpan = buf.readDouble();
            double leftTargetX = buf.readDouble();
            double leftTargetY = buf.readDouble();
            double leftTargetZ = buf.readDouble();
            double rightTargetX = buf.readDouble();
            double rightTargetY = buf.readDouble();
            double rightTargetZ = buf.readDouble();
            float crushRadius = buf.readFloat();
            int grabCount = Math.min(4, Math.max(0, buf.readVarInt()));
            List<GrabEntry> grabs = new ArrayList<>(grabCount);
            for (int i = 0; i < grabCount; i++) {
                boolean hasUuid = buf.readBoolean();
                UUID playerUuid = hasUuid ? buf.readUuid() : null;
                double gx = buf.readDouble();
                double gy = buf.readDouble();
                double gz = buf.readDouble();
                int gElapsed = buf.readVarInt();
                int gTaps = buf.readVarInt();
                int gReq = buf.readVarInt();
                int gOutcome = buf.readVarInt();
                float gYaw = buf.readFloat();
                boolean gLeft = buf.readBoolean();
                grabs.add(new GrabEntry(playerUuid, gx, gy, gz, gElapsed, gTaps, gReq, gOutcome, gYaw, gLeft));
            }
            int phase3Side = buf.readVarInt();
            int phase3TeleportTicks = buf.readVarInt();
            boolean hasHud = buf.readBoolean();
            MechanicHudState hud = MechanicHudState.NONE;
            if (hasHud) {
                int gazeLeft = buf.readVarInt();
                int gazeTotal = Math.max(1, buf.readVarInt());
                boolean tetherActive = buf.readBoolean();
                int tetherLeft = buf.readVarInt();
                float tetherDist = buf.readFloat();
                float tetherMax = buf.readFloat();
                boolean virusActive = buf.readBoolean();
                boolean virusIsCarrier = buf.readBoolean();
                int virusLeft = buf.readVarInt();
                double padX = buf.readDouble();
                double padY = buf.readDouble();
                double padZ = buf.readDouble();
                hud = new MechanicHudState(
                        gazeLeft, gazeTotal,
                        tetherActive, tetherLeft, tetherDist, tetherMax,
                        virusActive, virusIsCarrier, virusLeft, padX, padY, padZ
                );
            }
            int tetherCount = Math.min(16, Math.max(0, buf.readVarInt()));
            List<TetherEntry> tethers = new ArrayList<>(tetherCount);
            for (int i = 0; i < tetherCount; i++) {
                boolean hasA = buf.readBoolean();
                UUID playerAUuid = hasA ? buf.readUuid() : null;
                boolean hasB = buf.readBoolean();
                UUID playerBUuid = hasB ? buf.readUuid() : null;
                double ax = buf.readDouble();
                double ay = buf.readDouble();
                double az = buf.readDouble();
                int tLeft = buf.readVarInt();
                int tTotal = Math.max(1, buf.readVarInt());
                float tMaxDist = buf.readFloat();
                tethers.add(new TetherEntry(playerAUuid, playerBUuid, ax, ay, az, tLeft, tTotal, tMaxDist));
            }
            return new AntiColossalAttackPayload(
                    bossEntityId, mode, elapsedTicks, totalTicks,
                    arenaCenterX, arenaBaseY, arenaCenterZ, arenaHalfSpan,
                    leftTargetX, leftTargetY, leftTargetZ,
                    rightTargetX, rightTargetY, rightTargetZ,
                    crushRadius,
                    List.copyOf(grabs),
                    phase3Side, phase3TeleportTicks,
                    hud,
                    List.copyOf(tethers)
            );
        }

        @Override
        public void encode(RegistryByteBuf buf, AntiColossalAttackPayload value) {
            buf.writeVarInt(value.bossEntityId());
            buf.writeVarInt(value.mode());
            buf.writeVarInt(value.elapsedTicks());
            buf.writeVarInt(value.totalTicks());
            buf.writeDouble(value.arenaCenterX());
            buf.writeDouble(value.arenaBaseY());
            buf.writeDouble(value.arenaCenterZ());
            buf.writeDouble(value.arenaHalfSpan());
            buf.writeDouble(value.leftTargetX());
            buf.writeDouble(value.leftTargetY());
            buf.writeDouble(value.leftTargetZ());
            buf.writeDouble(value.rightTargetX());
            buf.writeDouble(value.rightTargetY());
            buf.writeDouble(value.rightTargetZ());
            buf.writeFloat(value.crushRadius());
            List<GrabEntry> grabs = value.grabs() != null ? value.grabs() : List.of();
            buf.writeVarInt(grabs.size());
            for (GrabEntry g : grabs) {
                boolean hasUuid = g.playerUuid() != null;
                buf.writeBoolean(hasUuid);
                if (hasUuid) {
                    buf.writeUuid(g.playerUuid());
                }
                buf.writeDouble(g.x());
                buf.writeDouble(g.y());
                buf.writeDouble(g.z());
                buf.writeVarInt(g.elapsedTicks());
                buf.writeVarInt(g.currentTaps());
                buf.writeVarInt(g.requiredTaps());
                buf.writeVarInt(g.outcome());
                buf.writeFloat(g.handYawRad());
                buf.writeBoolean(g.leftHand());
            }
            buf.writeVarInt(value.phase3Side());
            buf.writeVarInt(value.phase3TeleportTicks());
            MechanicHudState hud = value.mechanicHud() != null ? value.mechanicHud() : MechanicHudState.NONE;
            boolean hasHud = hud.hasAny();
            buf.writeBoolean(hasHud);
            if (hasHud) {
                buf.writeVarInt(hud.gazeTicksLeft());
                buf.writeVarInt(hud.gazeTotalTicks());
                buf.writeBoolean(hud.tetherActive());
                buf.writeVarInt(hud.tetherTicksLeft());
                buf.writeFloat(hud.tetherDistance());
                buf.writeFloat(hud.tetherMaxDist());
                buf.writeBoolean(hud.virusActive());
                buf.writeBoolean(hud.virusIsCarrier());
                buf.writeVarInt(hud.virusTicksLeft());
                buf.writeDouble(hud.virusPadX());
                buf.writeDouble(hud.virusPadY());
                buf.writeDouble(hud.virusPadZ());
            }
            List<TetherEntry> tethers = value.tethers() != null ? value.tethers() : List.of();
            buf.writeVarInt(tethers.size());
            for (TetherEntry t : tethers) {
                boolean hasA = t.playerAUuid() != null;
                buf.writeBoolean(hasA);
                if (hasA) {
                    buf.writeUuid(t.playerAUuid());
                }
                boolean hasB = t.playerBUuid() != null;
                buf.writeBoolean(hasB);
                if (hasB) {
                    buf.writeUuid(t.playerBUuid());
                }
                buf.writeDouble(t.anchorX());
                buf.writeDouble(t.anchorY());
                buf.writeDouble(t.anchorZ());
                buf.writeVarInt(t.ticksLeft());
                buf.writeVarInt(Math.max(1, t.totalTicks()));
                buf.writeFloat(t.maxDist());
            }
        }
    };

    public static AntiColossalAttackPayload clear(int bossEntityId) {
        return new AntiColossalAttackPayload(
                bossEntityId, MODE_NONE, 0, 0,
                0.0D, 0.0D, 0.0D, 28.0D,
                0.0D, 0.0D, 0.0D,
                0.0D, 0.0D, 0.0D,
                5.75F,
                List.of(),
                -1, 0,
                MechanicHudState.NONE,
                List.of()
        );
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
