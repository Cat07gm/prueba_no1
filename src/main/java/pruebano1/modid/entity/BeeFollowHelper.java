package pruebano1.modid.entity;

import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * Comportamiento orgánico de seguimiento aéreo estilo "abeja buscando una flor"
 * reutilizable para Pibble y cualquier otro NPC aliado que siga al jugador.
 *
 * A diferencia de un anclaje al hombro, nunca depende de la rotación de cámara del jugador:
 * cuando el jugador voltea para interactuar o hacer clic, el NPC se mantiene tranquilo en su sitio.
 */
public final class BeeFollowHelper {

    public static final double COMFORT_RADIUS = 2.85D;
    public static final double PREFERRED_ORBIT_RADIUS = 2.30D;
    public static final double TELEPORT_DISTANCE = 28.0D;

    private BeeFollowHelper() {
    }

    public static final class State {
        public double preferredAngleRad;
        public double wanderRadius = PREFERRED_ORBIT_RADIUS;
        public double hoverHeightOffset = 1.15D;
        public int wanderTimer = 0;
        public int stuckTicks = 0;
        public boolean initialized = false;

        public void reset() {
            this.initialized = false;
            this.wanderTimer = 0;
            this.stuckTicks = 0;
            this.wanderRadius = PREFERRED_ORBIT_RADIUS;
            this.hoverHeightOffset = 1.15D;
        }
    }

    public static void tickBeeFollow(
            ServerWorld world,
            MobEntity npc,
            ServerPlayerEntity player,
            State state,
            @Nullable Runnable onWorldChangeCallback
    ) {
        tickBeeFollow(world, npc, player, state, 1.0D, onWorldChangeCallback);
    }

    public static void tickBeeFollow(
            ServerWorld world,
            MobEntity npc,
            ServerPlayerEntity player,
            State state,
            double speedMultiplier,
            @Nullable Runnable onWorldChangeCallback
    ) {
        ServerWorld targetWorld = player.getServerWorld();
        if (targetWorld != world) {
            Vec3d spot = computeNaturalFollowSpot(targetWorld, player, npc);
            float yawToPlayer = computeYawTo(spot, player.getPos());
            npc.teleport(targetWorld, spot.x, spot.y, spot.z, Set.of(), yawToPlayer, 0.0F, false);
            npc.setVelocity(Vec3d.ZERO);
            state.reset();
            if (onWorldChangeCallback != null) {
                onWorldChangeCallback.run();
            }
            return;
        }

        if (!state.initialized) {
            double dxInit = npc.getX() - player.getX();
            double dzInit = npc.getZ() - player.getZ();
            if (dxInit * dxInit + dzInit * dzInit > 0.05D) {
                state.preferredAngleRad = MathHelper.atan2(dzInit, dxInit);
            } else {
                state.preferredAngleRad = npc.getRandom().nextDouble() * Math.PI * 2.0D;
            }
            state.wanderRadius = 2.05D + npc.getRandom().nextDouble() * 0.65D;
            state.hoverHeightOffset = 0.98D + npc.getRandom().nextDouble() * 0.42D;
            state.wanderTimer = 45 + npc.getRandom().nextInt(45);
            state.initialized = true;
        }

        double distSqToPlayer = npc.squaredDistanceTo(player);
        if (distSqToPlayer > TELEPORT_DISTANCE * TELEPORT_DISTANCE
                || (distSqToPlayer > 13.0D * 13.0D && state.stuckTicks > 70)) {
            Vec3d spot = computeNaturalFollowSpot(targetWorld, player, npc);
            float yawToPlayer = computeYawTo(spot, player.getPos());
            npc.teleport(targetWorld, spot.x, spot.y, spot.z, Set.of(), yawToPlayer, 0.0F, false);
            npc.setVelocity(Vec3d.ZERO);
            state.reset();
            return;
        }

        double dxFromPlayer = npc.getX() - player.getX();
        double dzFromPlayer = npc.getZ() - player.getZ();
        double horizDist = Math.sqrt(dxFromPlayer * dxFromPlayer + dzFromPlayer * dzFromPlayer);
        double dy = npc.getY() - player.getY();
        boolean playerLookingAtNpc = isPlayerLookingNear(player, npc, horizDist);

        // Actualizar suavemente la flor/punto aéreo elegido alrededor del jugador en coordenadas del mundo
        state.wanderTimer--;
        if (state.wanderTimer <= 0) {
            state.wanderTimer = 55 + npc.getRandom().nextInt(50);
            if (!playerLookingAtNpc) {
                double step = (npc.getRandom().nextDouble() - 0.5D) * 1.45D;
                state.preferredAngleRad += step;
                state.wanderRadius = 2.05D + npc.getRandom().nextDouble() * 0.75D;
                state.hoverHeightOffset = 0.92D + npc.getRandom().nextDouble() * 0.52D;
            }
        }

        double phase = (npc.age + (npc.getId() * 17)) * 0.10D;
        double targetY = player.getY() + state.hoverHeightOffset + Math.sin(phase) * 0.10D;

        if (horizDist <= COMFORT_RADIUS && Math.abs(dy) <= 1.9D) {
            state.stuckTicks = 0;

            if (playerLookingAtNpc && horizDist >= 0.85D) {
                // El jugador lo está mirando para interactuar: frenar la deriva y solo flotar suave
                Vec3d cur = npc.getVelocity();
                double vy = MathHelper.clamp((targetY - npc.getY()) * 0.14D, -0.10D, 0.10D);
                npc.setVelocity(cur.x * 0.65D, vy, cur.z * 0.65D);
            } else if (horizDist < 0.85D) {
                // Si el jugador se metió encima, apartarse muy despacio sin salir disparado
                double escapeAngle = horizDist > 0.05D
                        ? MathHelper.atan2(dzFromPlayer, dxFromPlayer)
                        : state.preferredAngleRad;
                double vy = MathHelper.clamp((targetY - npc.getY()) * 0.14D, -0.10D, 0.10D);
                Vec3d nudge = new Vec3d(Math.cos(escapeAngle) * 0.028D, vy, Math.sin(escapeAngle) * 0.028D);
                npc.setVelocity(npc.getVelocity().lerp(nudge, 0.18D));
            } else {
                // Flote ocioso de abeja alrededor de su punto actual sin tirones
                double goalX = player.getX() + Math.cos(state.preferredAngleRad) * state.wanderRadius;
                double goalZ = player.getZ() + Math.sin(state.preferredAngleRad) * state.wanderRadius;
                if (!isFreeAirSpot(world, goalX, targetY, goalZ)) {
                    goalX = npc.getX();
                    goalZ = npc.getZ();
                }
                Vec3d toGoal = new Vec3d(goalX - npc.getX(), targetY - npc.getY(), goalZ - npc.getZ());
                double goalDist = toGoal.horizontalLength();
                double vy = MathHelper.clamp(toGoal.y * 0.14D, -0.10D, 0.10D);
                if (goalDist > 0.25D) {
                    double idleSpeed = Math.min(0.042D * speedMultiplier, goalDist * 0.032D * speedMultiplier);
                    double idleLerp = MathHelper.clamp(0.08D * speedMultiplier, 0.08D, 0.16D);
                    Vec3d horizDir = new Vec3d(toGoal.x, 0.0D, toGoal.z).normalize().multiply(idleSpeed);
                    Vec3d desired = new Vec3d(horizDir.x, vy, horizDir.z);
                    npc.setVelocity(npc.getVelocity().lerp(desired, idleLerp));
                } else {
                    Vec3d cur = npc.getVelocity();
                    npc.setVelocity(cur.x * 0.80D, vy, cur.z * 0.80D);
                }
            }

            facePlayerSmoothly(npc, player, 13.0F);
            return;
        }

        // Persecución suave cuando el jugador se aleja, apuntando a ~2.25 bloques sin depender de su cámara
        double approachAngle = horizDist > 0.08D
                ? MathHelper.atan2(dzFromPlayer, dxFromPlayer)
                : state.preferredAngleRad;
        // Sincronizar suavemente el ángulo preferido al punto desde donde llega el NPC para evitar rodeos raros
        state.preferredAngleRad = approachAngle;

        double goalX = player.getX() + Math.cos(approachAngle) * 2.25D;
        double goalZ = player.getZ() + Math.sin(approachAngle) * 2.25D;

        if (!isFreeAirSpot(world, goalX, targetY, goalZ)) {
            Vec3d fallback = computeNaturalFollowSpot(world, player, npc);
            goalX = fallback.x;
            goalZ = fallback.z;
        }

        double toGoalX = goalX - npc.getX();
        double toGoalZ = goalZ - npc.getZ();
        double horizGoalDist = Math.sqrt(toGoalX * toGoalX + toGoalZ * toGoalZ);

        // Suave vaivén lateral sinusoidal de abeja en vuelo medio/largo
        double swayX = 0.0D;
        double swayZ = 0.0D;
        if (horizDist > 4.2D && horizGoalDist > 0.5D) {
            double perpX = -toGoalZ / horizGoalDist;
            double perpZ = toGoalX / horizGoalDist;
            double sway = Math.sin(phase * 0.85D) * 0.24D;
            swayX = perpX * sway;
            swayZ = perpZ * sway;
        }

        Vec3d moveDelta = new Vec3d(toGoalX + swayX, targetY - npc.getY(), toGoalZ + swayZ);
        double moveDist = moveDelta.length();
        if (moveDist > 0.08D) {
            double maxSpeed = (horizDist > 9.5D ? 0.38D : 0.30D) * speedMultiplier;
            double speed = MathHelper.clamp(moveDist * 0.09D * speedMultiplier, 0.038D * speedMultiplier, maxSpeed);
            double chaseLerp = MathHelper.clamp(0.11D * speedMultiplier, 0.11D, 0.22D);
            Vec3d desiredVel = moveDelta.normalize().multiply(speed);
            if (npc.horizontalCollision) {
                desiredVel = new Vec3d(desiredVel.x, Math.max(desiredVel.y, 0.14D), desiredVel.z);
                if (horizDist > 5.0D) {
                    state.stuckTicks++;
                }
            } else {
                state.stuckTicks = 0;
            }
            npc.setVelocity(npc.getVelocity().lerp(desiredVel, chaseLerp));
        } else {
            npc.setVelocity(npc.getVelocity().multiply(0.75D));
            state.stuckTicks = 0;
        }

        float turnStep = 14.0F * (float) Math.min(speedMultiplier, 1.4D);
        if (horizDist > 4.5D && npc.getVelocity().horizontalLengthSquared() > 0.0025D) {
            Vec3d vel = npc.getVelocity();
            float travelYaw = (float) (MathHelper.atan2(vel.z, vel.x) * (180.0D / Math.PI)) - 90.0F;
            float nextYaw = stepAngle(npc.getYaw(), travelYaw, turnStep);
            applyLookRotation(npc, nextYaw, 0.0F);
        } else {
            facePlayerSmoothly(npc, player, turnStep);
        }
    }

    /**
     * Elige un punto libre en el aire cerca del jugador sin atarlo al hombro derecho ni a su cámara.
     */
    public static Vec3d computeNaturalFollowSpot(ServerWorld world, ServerPlayerEntity player, @Nullable MobEntity npc) {
        double baseAngle;
        if (npc != null) {
            double dx = npc.getX() - player.getX();
            double dz = npc.getZ() - player.getZ();
            baseAngle = (dx * dx + dz * dz > 0.05D)
                    ? MathHelper.atan2(dz, dx)
                    : Math.toRadians(player.getYaw() + 90.0D);
        } else {
            baseAngle = Math.toRadians(player.getYaw() + 125.0D);
        }

        double[] angleOffsets = {0.0D, 0.65D, -0.65D, 1.35D, -1.35D, Math.PI, Math.PI * 0.5D, -Math.PI * 0.5D};
        double[] radii = {2.35D, 1.75D, 2.95D};
        double[] heights = {1.15D, 1.65D, 0.75D};

        for (double r : radii) {
            for (double h : heights) {
                for (double off : angleOffsets) {
                    double angle = baseAngle + off;
                    double tx = player.getX() + Math.cos(angle) * r;
                    double ty = player.getY() + h;
                    double tz = player.getZ() + Math.sin(angle) * r;
                    if (isFreeAirSpot(world, tx, ty, tz)) {
                        return new Vec3d(tx, ty, tz);
                    }
                }
            }
        }
        return new Vec3d(player.getX(), player.getY() + 1.45D, player.getZ());
    }

    public static boolean isFreeAirSpot(ServerWorld world, double x, double y, double z) {
        BlockPos feet = BlockPos.ofFloored(x, y, z);
        BlockPos head = BlockPos.ofFloored(x, y + 0.55D, z);
        return world.getBlockState(feet).getCollisionShape(world, feet).isEmpty()
                && world.getBlockState(head).getCollisionShape(world, head).isEmpty();
    }

    private static boolean isPlayerLookingNear(PlayerEntity player, MobEntity npc, double horizDist) {
        if (horizDist > 4.5D || horizDist < 0.15D) {
            return false;
        }
        Vec3d look = player.getRotationVec(1.0F);
        double lookLen = Math.sqrt(look.x * look.x + look.z * look.z);
        if (lookLen < 1.0E-4D) {
            return false;
        }
        double dirX = (npc.getX() - player.getX()) / horizDist;
        double dirZ = (npc.getZ() - player.getZ()) / horizDist;
        double dot = (look.x / lookLen) * dirX + (look.z / lookLen) * dirZ;
        return dot > 0.52D;
    }

    private static void facePlayerSmoothly(MobEntity npc, PlayerEntity target, float maxStepDeg) {
        double dx = target.getX() - npc.getX();
        double dz = target.getZ() - npc.getZ();
        if (dx * dx + dz * dz < 1.0E-4D) {
            return;
        }
        float desiredYaw = (float) (MathHelper.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        double dy = (target.getEyeY() - 0.18D) - npc.getEyeY();
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float desiredPitch = MathHelper.clamp((float) (-(MathHelper.atan2(dy, horiz) * (180.0D / Math.PI))), -12.0F, 12.0F);

        float nextYaw = stepAngle(npc.getYaw(), desiredYaw, maxStepDeg);
        float nextPitch = stepAngle(npc.getPitch(), desiredPitch, 5.0F);
        applyLookRotation(npc, nextYaw, nextPitch);
    }

    private static float computeYawTo(Vec3d from, Vec3d to) {
        double dx = to.x - from.x;
        double dz = to.z - from.z;
        if (dx * dx + dz * dz < 1.0E-4D) {
            return 0.0F;
        }
        return (float) (MathHelper.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
    }

    private static float stepAngle(float current, float target, float maxStep) {
        float diff = MathHelper.wrapDegrees(target - current);
        if (diff > maxStep) diff = maxStep;
        if (diff < -maxStep) diff = -maxStep;
        return current + diff;
    }

    private static void applyLookRotation(MobEntity npc, float yaw, float pitch) {
        npc.setYaw(yaw);
        npc.setBodyYaw(yaw);
        npc.setHeadYaw(yaw);
        npc.setPitch(pitch);
    }
}
