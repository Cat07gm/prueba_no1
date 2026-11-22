package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.entity.DamaDelAbismoEntity;
import pruebano1.modid.world.CisternaPiece;

/**
 * Controla la cámara suave y la pantalla en negro durante la cinemática de 42 segundos (840 ticks)
 * de "Dama del Abismo" al usar el Pergamino del Abismo en el fondo de La Cisterna:
 * - 0s..9s: Travelling lento entre los árboles del bosque neblinoso con avisos y carteles.
 * - 9s..18s: Vista aérea tipo dron sobre el bosque con niebla y la cancha de fútbol.
 * - 18s..31s: Descenso desde la boca de la cisterna hasta el fondo inundado.
 * - 31s..35.5s: Pantalla a negro (teletransporte de jugadores abajo).
 * - 35.5s..42s: Primer plano cerrado al rostro de Dama del Abismo bajo el agua antes de combatir.
 */
public final class CisternaCinematicController {

    private static boolean inSpawnCinematic = false;
    private static int activeEntityId = -1;
    private static int activeTick = 0;
    private static int localElapsedTicks = 0;
    private static BlockPos surfaceCenterPos = BlockPos.ORIGIN;
    private static double bossX = 0.5D;
    private static double bossY = CisternaPiece.BOTTOM_Y + 1.0D;
    private static double bossZ = 0.5D;
    private static MinecraftClient activeClient = null;
    private static boolean chunkCullingOverridden = false;
    private static boolean savedChunkCulling = true;

    private CisternaCinematicController() {
    }

    public static void update(MinecraftClient client, @Nullable DamaDelAbismoEntity dama) {
        if (client == null || client.world == null || dama == null || !dama.isInSpawnCinematic()) {
            reset(client);
            return;
        }

        activeClient = client;
        int serverTick = dama.getSpawnCinematicTicks();
        if (!inSpawnCinematic || activeEntityId != dama.getId()) {
            activeEntityId = dama.getId();
            localElapsedTicks = Math.max(0, serverTick - 1);
        } else {
            localElapsedTicks++;
            int expected = Math.max(0, serverTick - 1);
            int drift = expected - localElapsedTicks;
            if (Math.abs(drift) > 6) {
                localElapsedTicks = expected;
            } else if (drift > 2) {
                localElapsedTicks++;
            } else if (drift < -2 && localElapsedTicks > 0) {
                localElapsedTicks--;
            }
        }

        inSpawnCinematic = true;
        activeTick = serverTick;
        surfaceCenterPos = dama.hasDungeonCenter()
                ? dama.getDungeonCenterPos()
                : new BlockPos((int) Math.floor(dama.getX()), (int) Math.floor(dama.getY() + 126.0D), (int) Math.floor(dama.getZ()));
        bossX = dama.getX();
        bossY = dama.getY();
        bossZ = dama.getZ();

        if (isCameraOverrideActive()) {
            if (!chunkCullingOverridden) {
                savedChunkCulling = client.chunkCullingEnabled;
                chunkCullingOverridden = true;
            }
            client.chunkCullingEnabled = false;
        } else {
            restoreChunkCulling(client);
        }
    }

    public static void reset(@Nullable MinecraftClient client) {
        inSpawnCinematic = false;
        activeEntityId = -1;
        activeTick = 0;
        localElapsedTicks = 0;
        surfaceCenterPos = BlockPos.ORIGIN;
        restoreChunkCulling(client != null ? client : activeClient);
        if (client != null) {
            activeClient = null;
        }
    }

    private static void restoreChunkCulling(@Nullable MinecraftClient client) {
        if (chunkCullingOverridden && client != null) {
            client.chunkCullingEnabled = savedChunkCulling;
        }
        chunkCullingOverridden = false;
    }

    public static boolean isCameraOverrideActive() {
        return inSpawnCinematic
                && activeTick > 0
                && activeTick <= DamaDelAbismoEntity.SPAWN_CINEMATIC_DURATION_TICKS;
    }

    public static boolean isDroneAerialShotActive() {
        if (!isCameraOverrideActive()) {
            return false;
        }
        double sec = localElapsedTicks / 20.0D;
        return sec >= 9.0D && sec < 18.5D;
    }

    public static float getBlackoutAlpha(float tickDelta) {
        if (!inSpawnCinematic || activeTick <= 0) {
            return 0.0F;
        }
        float t = (localElapsedTicks + 1) + MathHelper.clamp(tickDelta, 0.0F, 1.0F);
        if (t < DamaDelAbismoEntity.BLACKOUT_START_TICK || t >= DamaDelAbismoEntity.FADE_FROM_BLACK_TICK + 6.0F) {
            return 0.0F;
        }
        if (t < DamaDelAbismoEntity.BLACKOUT_START_TICK + 6.0F) {
            return smoothstep((t - DamaDelAbismoEntity.BLACKOUT_START_TICK) / 6.0F);
        }
        if (t <= DamaDelAbismoEntity.FADE_FROM_BLACK_TICK - 2.0F) {
            return 1.0F;
        }
        return 1.0F - smoothstep((t - (DamaDelAbismoEntity.FADE_FROM_BLACK_TICK - 2.0F)) / 8.0F);
    }

    @Nullable
    public static CharlieKirkCinematicController.CameraPose computeCameraPose(float tickDelta) {
        if (!isCameraOverrideActive()) {
            return null;
        }
        double clampedDelta = MathHelper.clamp(tickDelta, 0.0D, 1.0D);
        double sec = MathHelper.clamp((localElapsedTicks + clampedDelta) / 20.0D, 0.0D, 42.0D);

        double cx = surfaceCenterPos.getX() + 0.5D;
        double by = surfaceCenterPos.getY();
        double cz = surfaceCenterPos.getZ() + 0.5D;

        if (sec < 9.0D) {
            // Escena 1 (0s..9s): Travelling lento entre los árboles del bosque neblinoso y sus avisos/carteles
            double u = smoothstep(sec / 9.0D);
            Vec3d cam = lerpVec(
                    new Vec3d(cx + 2.8D, by + 2.35D, cz + 88.0D),
                    new Vec3d(cx - 2.2D, by + 2.55D, cz + 38.0D),
                    u
            );
            Vec3d look = lerpVec(
                    new Vec3d(cx - 5.0D, by + 2.1D, cz + 68.0D),
                    new Vec3d(cx + 2.5D, by + 2.3D, cz + 26.0D),
                    u
            );
            return buildPose(cam, look);
        }

        if (sec < 18.0D) {
            // Escena 2 (9s..18s): Vista aérea dramática tipo dron sobrevolando el bosque y la cancha
            double u = smoothstep((sec - 9.0D) / 9.0D);
            Vec3d cam = lerpVec(
                    new Vec3d(cx + 42.0D, by + 29.0D, cz + 68.0D),
                    new Vec3d(cx - 10.0D, by + 20.0D, cz + 14.0D),
                    u
            );
            Vec3d look = lerpVec(
                    new Vec3d(cx, by + 2.0D, cz + 18.0D),
                    new Vec3d(cx, by + 1.0D, cz),
                    u
            );
            return buildPose(cam, look);
        }

        if (sec < 31.0D) {
            // Escena 3 (18s..31s): La cámara aparece en la cima de la cisterna y desciende en espiral hasta Dama del Abismo
            double u = smoothstep((sec - 18.0D) / 13.0D);
            double topY = by - 10.5D;
            double endY = bossY + 5.5D;
            double camY = MathHelper.lerp(u, topY, endY);
            double orbitAngle = u * Math.PI * 0.85D;
            double orbitRadius = MathHelper.lerp(u, 6.5D, 4.2D);
            Vec3d cam = new Vec3d(
                    cx + Math.sin(orbitAngle) * orbitRadius,
                    camY,
                    cz + Math.cos(orbitAngle) * orbitRadius
            );
            Vec3d look = lerpVec(
                    new Vec3d(cx, camY - 10.0D, cz),
                    new Vec3d(bossX, bossY + 1.0D, bossZ),
                    smoothstep(MathHelper.clamp((u - 0.35D) / 0.65D, 0.0D, 1.0D))
            );
            return buildPose(cam, look);
        }

        if (sec < 35.5D) {
            // Escena 4 (31s..35.5s): Pantalla en negro (los jugadores son teletransportados abajo)
            Vec3d cam = new Vec3d(bossX, bossY + 1.9D, bossZ + 4.0D);
            Vec3d look = new Vec3d(bossX, bossY + 1.65D, bossZ);
            return buildPose(cam, look);
        }

        // Escena 5 (35.5s..42s): Regresa la imagen enfocando el rostro de Dama del Abismo bajo el agua
        double u = smoothstep((sec - 35.5D) / 6.5D);
        Vec3d cam = lerpVec(
                new Vec3d(bossX, bossY + 1.65D, bossZ + 3.6D),
                new Vec3d(bossX, bossY + 1.72D, bossZ + 2.3D),
                u
        );
        Vec3d look = new Vec3d(bossX, bossY + 1.68D, bossZ);
        return buildPose(cam, look);
    }

    private static CharlieKirkCinematicController.CameraPose buildPose(Vec3d camPos, Vec3d lookTarget) {
        Vec3d diff = lookTarget.subtract(camPos);
        double horizDist = Math.sqrt(diff.x * diff.x + diff.z * diff.z);
        float yaw = MathHelper.wrapDegrees((float) (MathHelper.atan2(diff.z, diff.x) * (180.0D / Math.PI)) - 90.0F);
        float pitch = (float) (-(MathHelper.atan2(diff.y, Math.max(1.0E-5D, horizDist)) * (180.0D / Math.PI)));
        pitch = MathHelper.clamp(pitch, -89.0F, 89.0F);
        return new CharlieKirkCinematicController.CameraPose(camPos.x, camPos.y, camPos.z, yaw, pitch);
    }

    private static Vec3d lerpVec(Vec3d a, Vec3d b, double t) {
        return new Vec3d(
                MathHelper.lerp(t, a.x, b.x),
                MathHelper.lerp(t, a.y, b.y),
                MathHelper.lerp(t, a.z, b.z)
        );
    }

    private static double smoothstep(double t) {
        double c = MathHelper.clamp(t, 0.0D, 1.0D);
        return c * c * (3.0D - 2.0D * c);
    }

    private static float smoothstep(float t) {
        float c = MathHelper.clamp(t, 0.0F, 1.0F);
        return c * c * (3.0F - 2.0F * c);
    }
}
