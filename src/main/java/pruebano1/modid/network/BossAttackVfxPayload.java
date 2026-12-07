package pruebano1.modid.network;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import pruebano1.modid.Prueba_no1;

/** Paquete S2C para efectos visuales 3D en mundo de ataques de jefes. */
public record BossAttackVfxPayload(
        int vfxType,
        double x,
        double y,
        double z,
        double targetX,
        double targetY,
        double targetZ,
        float radius,
        int durationTicks,
        int colorTheme
) implements CustomPayload {

    public static final int TYPE_SHOCK_RING = 1;
    public static final int TYPE_GROUND_SEAL = 2;
    public static final int TYPE_SONIC_BEAM = 3;
    public static final int TYPE_DASH_STREAK = 4;
    public static final int TYPE_CRESCENT_ARC = 5;
    public static final int TYPE_WHIRLWIND_SLASH = 6;
    public static final int TYPE_SLAM_PILLAR = 7;

    public static final int THEME_CLAUDIA_GUINDA_GOLD = 0;
    public static final int THEME_CLAUDIA_AMBER_GOLD = 1;
    public static final int THEME_DEBANI_ABYSS_CYAN = 2;
    public static final int THEME_DEBANI_PHASE2_VIOLET = 3;
    public static final int THEME_ANTI_GLITCH = 4;

    public static final CustomPayload.Id<BossAttackVfxPayload> ID = new CustomPayload.Id<>(
            Identifier.of(Prueba_no1.MOD_ID, "boss_attack_vfx")
    );

    public static final PacketCodec<RegistryByteBuf, BossAttackVfxPayload> CODEC = new PacketCodec<>() {
        @Override
        public BossAttackVfxPayload decode(RegistryByteBuf buf) {
            return new BossAttackVfxPayload(
                    buf.readVarInt(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readFloat(),
                    buf.readVarInt(),
                    buf.readVarInt()
            );
        }

        @Override
        public void encode(RegistryByteBuf buf, BossAttackVfxPayload value) {
            buf.writeVarInt(value.vfxType());
            buf.writeDouble(value.x());
            buf.writeDouble(value.y());
            buf.writeDouble(value.z());
            buf.writeDouble(value.targetX());
            buf.writeDouble(value.targetY());
            buf.writeDouble(value.targetZ());
            buf.writeFloat(value.radius());
            buf.writeVarInt(value.durationTicks());
            buf.writeVarInt(value.colorTheme());
        }
    };

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void sendToNearby(ServerWorld world, Vec3d origin, double range, BossAttackVfxPayload payload) {
        if (world == null || payload == null) {
            return;
        }
        double rangeSq = range * range;
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.squaredDistanceTo(origin.x, origin.y, origin.z) <= rangeSq) {
                ServerPlayNetworking.send(player, payload);
            }
        }
    }
}
