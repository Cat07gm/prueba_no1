package pruebano1.modid.client;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.RaycastContext;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.entity.AmloEntity;

/** Controlador de cámara para secuencias cinematográficas. */
public final class AmloCinematicController {

    private static final double CAMERA_CLEARANCE_RADIUS = 0.38D;
    private static final Vec3d[] CLEARANCE_PROBES = new Vec3d[]{
            new Vec3d(1.0D, 0.0D, 0.0D),
            new Vec3d(-1.0D, 0.0D, 0.0D),
            new Vec3d(0.0D, 1.0D, 0.0D),
            new Vec3d(0.0D, -1.0D, 0.0D),
            new Vec3d(0.0D, 0.0D, 1.0D),
            new Vec3d(0.0D, 0.0D, -1.0D),
            new Vec3d(0.7071D, 0.0D, 0.7071D),
            new Vec3d(-0.7071D, 0.0D, 0.7071D),
            new Vec3d(0.7071D, 0.0D, -0.7071D),
            new Vec3d(-0.7071D, 0.0D, -0.7071D)
    };

    private static boolean inSpawnCinematic = false;
    private static boolean inEscapeCinematic = false;
    private static int activeEntityId = -1;
    private static int activeTick = 0;
    private static int localElapsedTicks = 0;
    private static Vec3d anchorPos = Vec3d.ZERO;
    private static float introYawDeg = 0.0F;
    private static MinecraftClient activeClient = null;
    private static boolean chunkCullingOverridden = false;
    private static boolean savedChunkCulling = true;

    private AmloCinematicController() {
    }

    public static void update(MinecraftClient client, @Nullable AmloEntity amlo) {
        if (client == null || client.world == null || amlo == null
                || (!amlo.isInSpawnCinematic() && !amlo.isInEscapeCinematic())) {
            reset(client);
            return;
        }

        boolean escape = amlo.isInEscapeCinematic();
        activeClient = client;
        int serverTick = escape ? amlo.getEscapeCinematicTicks() : amlo.getSpawnCinematicTicks();
        boolean modeChanged = escape != inEscapeCinematic;
        if ((!inSpawnCinematic && !inEscapeCinematic) || modeChanged || activeEntityId != amlo.getId()) {
            activeEntityId = amlo.getId();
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

        inSpawnCinematic = !escape;
        inEscapeCinematic = escape;
        activeTick = serverTick;
        anchorPos = escape ? amlo.getEscapeLimoPos() : amlo.getIntroAnchorPos();
        introYawDeg = escape ? amlo.getEscapeYaw() : amlo.getIntroYaw();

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
        inEscapeCinematic = false;
        activeEntityId = -1;
        activeTick = 0;
        localElapsedTicks = 0;
        anchorPos = Vec3d.ZERO;
        introYawDeg = 0.0F;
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
        if (inEscapeCinematic) {
            return activeTick > 0 && activeTick <= AmloEntity.ESCAPE_TOTAL_TICKS;
        }
        return inSpawnCinematic
                && activeTick > 0
                && activeTick <= AmloEntity.SPAWN_CINEMATIC_DURATION_TICKS;
    }

    @Nullable
    public static CharlieKirkCinematicController.CameraPose computeCameraPose(float tickDelta) {
        if (!isCameraOverrideActive()) {
            return null;
        }

        if (inEscapeCinematic) {
            double clampedDelta = MathHelper.clamp(tickDelta, 0.0D, 1.0D);
            double ticks = MathHelper.clamp(localElapsedTicks + clampedDelta, 0.0D, AmloEntity.ESCAPE_TOTAL_TICKS);
            double yawRad = Math.toRadians(introYawDeg);
            Vec3d fwdCar = new Vec3d(Math.sin(yawRad), 0.0D, Math.cos(yawRad));
            Vec3d doorOut = new Vec3d(-Math.cos(yawRad), 0.0D, Math.sin(yawRad));

            Vec3d startCam = anchorPos.add(doorOut.multiply(6.8D)).add(fwdCar.multiply(-2.6D)).add(0.0D, 1.55D, 0.0D);
            Vec3d midCam = anchorPos.add(doorOut.multiply(4.8D)).add(fwdCar.multiply(2.8D)).add(0.0D, 1.45D, 0.0D);
            Vec3d departCam = anchorPos.add(doorOut.multiply(4.2D)).add(fwdCar.multiply(-3.4D)).add(0.0D, 1.85D, 0.0D);

            Vec3d amloLook = anchorPos.add(doorOut.multiply(3.2D)).add(0.0D, 1.05D, 0.0D);
            Vec3d doorLook = anchorPos.add(doorOut.multiply(0.8D)).add(0.0D, 0.95D, 0.0D);

            Vec3d cam;
            Vec3d look;
            if (ticks < AmloEntity.ESCAPE_WALK_START_TICK) {
                double u = smoothstep(ticks / AmloEntity.ESCAPE_WALK_START_TICK);
                cam = lerpVec(startCam, midCam, u * 0.45D);
                look = lerpVec(amloLook, doorLook, u * 0.55D);
            } else if (ticks < AmloEntity.ESCAPE_LIMO_DEPART_TICK) {
                double u = smoothstep((ticks - AmloEntity.ESCAPE_WALK_START_TICK)
                        / (double) (AmloEntity.ESCAPE_LIMO_DEPART_TICK - AmloEntity.ESCAPE_WALK_START_TICK));
                cam = lerpVec(lerpVec(startCam, midCam, 0.45D), midCam, u);
                look = lerpVec(lerpVec(amloLook, doorLook, 0.55D), doorLook, u);
            } else {
                double raw = MathHelper.clamp((ticks - AmloEntity.ESCAPE_LIMO_DEPART_TICK)
                        / (double) (AmloEntity.ESCAPE_TOTAL_TICKS - AmloEntity.ESCAPE_LIMO_DEPART_TICK), 0.0D, 1.0D);
                double accel = raw * raw * (0.45D + 1.55D * raw);
                cam = lerpVec(midCam, departCam, Math.min(1.0D, raw * 1.4D));
                look = anchorPos.add(fwdCar.multiply(accel * 24.0D)).add(0.0D, 0.95D, 0.0D);
            }
            cam = ensureCameraClearSpace(cam, look);
            return buildPose(cam, look);
        }

        double clampedDelta = MathHelper.clamp(tickDelta, 0.0D, 1.0D);
        double sec = MathHelper.clamp(
                (localElapsedTicks + clampedDelta) / 20.0D,
                0.0D,
                AmloEntity.SPAWN_CINEMATIC_DURATION_TICKS / 20.0D
        );

        double yawRad = Math.toRadians(introYawDeg);
        Vec3d fwd = new Vec3d(-Math.sin(yawRad), 0.0D, Math.cos(yawRad));
        Vec3d driveDir = new Vec3d(fwd.z, 0.0D, -fwd.x);

        Vec3d peanutCloseCam = anchorPos.add(fwd.multiply(1.85D)).add(0.0D, 0.55D, 0.0D);
        Vec3d peanutEndCam = anchorPos.add(fwd.multiply(1.45D)).add(0.0D, 0.42D, 0.0D);
        Vec3d dollyBackCam = anchorPos.add(fwd.multiply(3.25D)).add(driveDir.multiply(0.50D)).add(0.0D, 1.12D, 0.0D);
        Vec3d amloExitCam = anchorPos.add(fwd.multiply(2.90D)).add(driveDir.multiply(-0.80D)).add(0.0D, 1.08D, 0.0D);
        Vec3d grabFinalCam = anchorPos.add(fwd.multiply(3.15D)).add(driveDir.multiply(0.30D)).add(0.0D, 1.25D, 0.0D);

        Vec3d peanutLook = anchorPos.add(0.0D, 0.09D, 0.0D);
        Vec3d limoArrivedLook = anchorPos.add(fwd.multiply(-0.85D)).add(0.0D, 0.72D, 0.0D);
        Vec3d amloWalkLook = anchorPos.add(fwd.multiply(-0.65D)).add(0.0D, 0.92D, 0.0D);
        Vec3d grabFinalLook = anchorPos.add(fwd.multiply(-0.45D)).add(0.0D, 1.05D, 0.0D);

        Vec3d cam;
        Vec3d look;
        if (sec < 1.5D) {
            double u = smoothstep(sec / 1.5D);
            cam = lerpVec(peanutCloseCam, peanutEndCam, u);
            look = peanutLook;
        } else if (sec < 3.4D) {
            double u = smoothstep((sec - 1.5D) / 1.9D);
            cam = lerpVec(peanutEndCam, dollyBackCam, u);
            look = lerpVec(peanutLook, limoArrivedLook, u);
        } else if (sec < 5.6D) {
            double u = smoothstep((sec - 3.4D) / 2.2D);
            cam = lerpVec(dollyBackCam, amloExitCam, u);
            look = lerpVec(limoArrivedLook, amloWalkLook, u);
        } else {
            double u = smoothstep((sec - 5.6D) / 1.4D);
            cam = lerpVec(amloExitCam, grabFinalCam, u);
            look = lerpVec(amloWalkLook, grabFinalLook, u);
        }

        cam = ensureCameraClearSpace(cam, look);
        return buildPose(cam, look);
    }

    private static Vec3d ensureCameraClearSpace(Vec3d camPos, Vec3d lookTarget) {
        if (activeClient == null || activeClient.world == null || activeClient.player == null) {
            return camPos;
        }
        PlayerEntity rayEntity = activeClient.player;
        Vec3d adjusted = camPos;

        BlockPos blockPos = BlockPos.ofFloored(adjusted);
        BlockState curState = activeClient.world.getBlockState(blockPos);
        VoxelShape shape = curState.getCollisionShape(activeClient.world, blockPos);
        if (!shape.isEmpty()) {
            Vec3d escapeDir = lookTarget.subtract(adjusted);
            if (escapeDir.lengthSquared() > 1.0E-4D) {
                Vec3d step = escapeDir.normalize().multiply(0.32D);
                for (int i = 0; i < 6; i++) {
                    adjusted = adjusted.add(step);
                    BlockPos nextBp = BlockPos.ofFloored(adjusted);
                    if (activeClient.world.getBlockState(nextBp).getCollisionShape(activeClient.world, nextBp).isEmpty()) {
                        break;
                    }
                }
            }
        }

        Vec3d totalNudge = Vec3d.ZERO;
        for (Vec3d dir : CLEARANCE_PROBES) {
            Vec3d probeEnd = adjusted.add(dir.multiply(CAMERA_CLEARANCE_RADIUS));
            BlockHitResult hit = activeClient.world.raycast(new RaycastContext(
                    adjusted,
                    probeEnd,
                    RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE,
                    rayEntity
            ));
            if (hit.getType() == HitResult.Type.BLOCK) {
                double hitDist = hit.getPos().distanceTo(adjusted);
                double overlap = CAMERA_CLEARANCE_RADIUS - hitDist;
                if (overlap > 0.0D) {
                    totalNudge = totalNudge.subtract(dir.multiply(overlap));
                }
            }
        }

        if (totalNudge.lengthSquared() > 1.0E-6D) {
            Vec3d nudged = adjusted.add(totalNudge);
            BlockPos nudgedPos = BlockPos.ofFloored(nudged);
            if (activeClient.world.getBlockState(nudgedPos).getCollisionShape(activeClient.world, nudgedPos).isEmpty()) {
                return nudged;
            }
        }
        return adjusted;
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
}
