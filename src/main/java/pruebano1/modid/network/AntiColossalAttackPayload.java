package pruebano1.modid.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;

import java.util.UUID;

/**
 * Sincroniza hacia los clientes los estados visuales e interactivos de los ataques colosales
 * y la presencia colosal permanente en Fase 3 de Anti Lon Terry:
 * - mode 0: inactivo / limpiar
 * - mode 1: Rostro Colosal + dos Manos Laterales aplastando puntos aleatorios de la explanada
 * - mode 2: Mano Gigante sosteniendo a un jugador aleatorio en el aire durante 8 segundos (escape con Espacio)
 * - mode 3: Presencia Colosal permanente en un costado de la explanada (Fase 3) + teletransportes glitch entre lados
 */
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
        boolean hasGrabTarget,
        @Nullable UUID grabbedPlayerUuid,
        double grabX,
        double grabY,
        double grabZ,
        int currentTaps,
        int requiredTaps,
        int grabOutcome,
        int phase3Side,
        int phase3TeleportTicks
) implements CustomPayload {

    public static final int MODE_NONE = 0;
    public static final int MODE_COLOSSAL_CRUSH = 1;
    public static final int MODE_HAND_GRAB = 2;
    public static final int MODE_PHASE3_PRESENCE = 3;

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
            boolean hasGrabTarget = buf.readBoolean();
            UUID grabbedPlayerUuid = hasGrabTarget ? buf.readUuid() : null;
            double grabX = buf.readDouble();
            double grabY = buf.readDouble();
            double grabZ = buf.readDouble();
            int currentTaps = buf.readVarInt();
            int requiredTaps = buf.readVarInt();
            int grabOutcome = buf.readVarInt();
            int phase3Side = buf.readVarInt();
            int phase3TeleportTicks = buf.readVarInt();
            return new AntiColossalAttackPayload(
                    bossEntityId, mode, elapsedTicks, totalTicks,
                    arenaCenterX, arenaBaseY, arenaCenterZ, arenaHalfSpan,
                    leftTargetX, leftTargetY, leftTargetZ,
                    rightTargetX, rightTargetY, rightTargetZ,
                    crushRadius,
                    hasGrabTarget, grabbedPlayerUuid,
                    grabX, grabY, grabZ,
                    currentTaps, requiredTaps, grabOutcome,
                    phase3Side, phase3TeleportTicks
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
            boolean hasGrab = value.hasGrabTarget() && value.grabbedPlayerUuid() != null;
            buf.writeBoolean(hasGrab);
            if (hasGrab) {
                buf.writeUuid(value.grabbedPlayerUuid());
            }
            buf.writeDouble(value.grabX());
            buf.writeDouble(value.grabY());
            buf.writeDouble(value.grabZ());
            buf.writeVarInt(value.currentTaps());
            buf.writeVarInt(value.requiredTaps());
            buf.writeVarInt(value.grabOutcome());
            buf.writeVarInt(value.phase3Side());
            buf.writeVarInt(value.phase3TeleportTicks());
        }
    };

    public static AntiColossalAttackPayload clear(int bossEntityId) {
        return new AntiColossalAttackPayload(
                bossEntityId, MODE_NONE, 0, 0,
                0.0D, 0.0D, 0.0D, 28.0D,
                0.0D, 0.0D, 0.0D,
                0.0D, 0.0D, 0.0D,
                5.75F,
                false, null,
                0.0D, 0.0D, 0.0D,
                0, 28, GRAB_OUTCOME_HOLDING,
                -1, 0
        );
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
