package pruebano1.modid.client;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.RaycastContext;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.entity.AntiLonTerryEntity;
import pruebano1.modid.world.AntiLonTerryDungeonPiece;

/** Controlador de cámara para las secuencias cinematográficas del jefe. */
public final class AntiLonTerryCinematicController {

    private static final double CAMERA_CLEARANCE_RADIUS = 0.42D;
    private static final int POST_DEATH_FINALE_DURATION_TICKS =
            AntiLonTerryEntity.FINAL_DEFEAT_TOTAL_TICKS
                    - (AntiLonTerryEntity.FINAL_DEFEAT_DISINTEGRATE_TICK + AntiLonTerryEntity.DISINTEGRATION_DURATION_TICKS);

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

    private static int activeScene = AntiLonTerryEntity.SCENE_NONE;
    private static int activeEntityId = -1;
    private static int serverTick = 0;
    private static int localElapsedTicks = 0;
    private static int phase3Side = -1;
    private static boolean postDeathFinaleActive = false;
    private static int postDeathTicks = 0;

    private static Vec3d anchorCenter = Vec3d.ZERO;
    private static Vec3d lastBossPos = Vec3d.ZERO;
    private static Vec3d prevBossPos = Vec3d.ZERO;
    private static Vec3d lastZioxPos = Vec3d.ZERO;
    private static boolean hasZioxPos = false;

    private static MinecraftClient activeClient = null;
    private static boolean chunkCullingOverridden = false;
    private static boolean savedChunkCulling = true;

    private AntiLonTerryCinematicController() {
    }

    public static void update(MinecraftClient client, @Nullable AntiLonTerryEntity boss) {
        if (client == null || client.world == null || client.player == null) {
            reset(client);
            return;
        }
        activeClient = client;

        if (boss != null && boss.isAlive() && !boss.isRemoved()) {
            int scene = boss.getCinematicScene();
            if (scene == AntiLonTerryEntity.SCENE_NONE) {
                if (postDeathFinaleActive) {
                    advancePostDeath(client);
                } else {
                    reset(client);
                }
                return;
            }

            postDeathFinaleActive = false;
            postDeathTicks = 0;

            int sTick = boss.getCinematicTick();
            if (activeScene != scene || activeEntityId != boss.getId()) {
                activeScene = scene;
                activeEntityId = boss.getId();
                localElapsedTicks = Math.max(0, sTick - 1);
                prevBossPos = boss.getPos();
                lastBossPos = boss.getPos();
                hasZioxPos = false;
            } else {
                localElapsedTicks++;
                int expected = Math.max(0, sTick - 1);
                int drift = expected - localElapsedTicks;
                if (Math.abs(drift) > 6) {
                    localElapsedTicks = expected;
                } else if (drift > 2) {
                    localElapsedTicks++;
                } else if (drift < -2 && localElapsedTicks > 0) {
                    localElapsedTicks--;
                }
                prevBossPos = lastBossPos;
                lastBossPos = boss.getPos();
            }

            serverTick = sTick;
            phase3Side = boss.getPhase3Side();

            BlockPos anchorBlock = boss.getCinematicAnchorPos();
            if (anchorBlock != null && !anchorBlock.equals(BlockPos.ORIGIN)) {
                anchorCenter = new Vec3d(anchorBlock.getX() + 0.5D, anchorBlock.getY(), anchorBlock.getZ() + 0.5D);
            } else {
                anchorCenter = lastBossPos;
            }

            int zioxId = boss.getZioxActorId();
            if (zioxId >= 0) {
                Entity ze = client.world.getEntityById(zioxId);
                if (ze != null && ze.isAlive()) {
                    lastZioxPos = ze.getPos();
                    hasZioxPos = true;
                }
            }
            if (!hasZioxPos) {
                lastZioxPos = new Vec3d(anchorCenter.x - 3.0D, anchorCenter.y, anchorCenter.z + 8.0D);
            }

            applyChunkCullingOverride(client);
            return;
        }

        if (activeScene == AntiLonTerryEntity.SCENE_FINAL_DEFEAT && !postDeathFinaleActive) {
            postDeathFinaleActive = true;
            postDeathTicks = 1;
            applyChunkCullingOverride(client);
            return;
        }

        if (postDeathFinaleActive) {
            advancePostDeath(client);
            return;
        }

        reset(client);
    }

    private static void advancePostDeath(MinecraftClient client) {
        postDeathTicks++;
        if (postDeathTicks > POST_DEATH_FINALE_DURATION_TICKS) {
            reset(client);
        } else {
            applyChunkCullingOverride(client);
        }
    }

    private static void applyChunkCullingOverride(MinecraftClient client) {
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
        activeScene = AntiLonTerryEntity.SCENE_NONE;
        activeEntityId = -1;
        serverTick = 0;
        localElapsedTicks = 0;
        phase3Side = -1;
        postDeathFinaleActive = false;
        postDeathTicks = 0;
        hasZioxPos = false;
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
        return (activeScene != AntiLonTerryEntity.SCENE_NONE && serverTick >= 0) || postDeathFinaleActive;
    }

    public static boolean isPostDeathFinaleActive() {
        return postDeathFinaleActive;
    }

    public static int getActiveScene() {
        return activeScene;
    }

    public static float getSmoothTicks(float tickDelta) {
        float dt = MathHelper.clamp(tickDelta, 0.0F, 1.0F);
        if (postDeathFinaleActive) {
            return (AntiLonTerryEntity.FINAL_DEFEAT_DISINTEGRATE_TICK + AntiLonTerryEntity.DISINTEGRATION_DURATION_TICKS)
                    + Math.max(0, postDeathTicks - 1) + dt;
        }
        return localElapsedTicks + dt;
    }

    public static int getPostDeathTicks() {
        return postDeathTicks;
    }

    public static Vec3d getAnchorCenterVec() {
        return anchorCenter;
    }

    public static Vec3d getSmoothBossVec(float tickDelta) {
        return lerpVec(prevBossPos, lastBossPos, MathHelper.clamp(tickDelta, 0.0F, 1.0F));
    }

    public static Vec3d getLastZioxVec() {
        return lastZioxPos;
    }

    public static int getFlashColor(float tickDelta) {
        if (!isCameraOverrideActive()) {
            return 0;
        }
        float t = getSmoothTicks(tickDelta);
        return switch (activeScene) {
            case AntiLonTerryEntity.SCENE_ZONA_ANTI_INTRO -> {
                int c = burstAlpha(t, 1.0F, 10.0F, 0xD088FF, 165);
                if (c != 0) yield c;
                c = burstAlpha(t, 235.0F, 12.0F, 0xFFE890, 175);
                if (c != 0) yield c;
                yield burstAlpha(t, 550.0F, 14.0F, 0xFF3558, 215);
            }
            case AntiLonTerryEntity.SCENE_PHASE1_DEFEAT, AntiLonTerryEntity.SCENE_PHASE2_DEFEAT -> {
                int c = burstAlpha(t, 1.0F, 10.0F, 0xFF55FF, 160);
                if (c != 0) yield c;
                yield burstAlpha(t, 250.0F, 10.0F, 0x99F8FF, 195);
            }
            case AntiLonTerryEntity.SCENE_PHASE2_RETURN -> burstAlpha(t, 35.0F, 14.0F, 0xFFE0A0, 190);
            case AntiLonTerryEntity.SCENE_PHASE3_ASCENSION -> {
                int c = burstAlpha(t, 205.0F, 12.0F, 0xFFD966, 175);
                if (c != 0) yield c;
                yield burstAlpha(t, 250.0F, 18.0F, 0xFFFFFF, 225);
            }
            case AntiLonTerryEntity.SCENE_FINAL_DEFEAT -> {
                int c = burstAlpha(t, 100.0F, 14.0F, 0x99FFFF, 205);
                if (c != 0) yield c;
                yield burstAlpha(t, 445.0F, 24.0F, 0xFFF4CC, 235);
            }
            default -> 0;
        };
    }

    private static int burstAlpha(float t, float peakTick, float duration, int rgb, int maxAlpha) {
        float dt = t - peakTick;
        if (dt < 0.0F || dt >= duration) {
            return 0;
        }
        float norm = 1.0F - (dt / duration);
        int a = MathHelper.clamp(Math.round(maxAlpha * norm * norm), 0, 255);
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    @Nullable
    public static CharlieKirkCinematicController.CameraPose computeCameraPose(float tickDelta) {
        if (!isCameraOverrideActive() || activeClient == null || activeClient.player == null) {
            return null;
        }

        double t = getSmoothTicks(tickDelta);
        double cx = anchorCenter.x;
        double by = anchorCenter.y;
        double cz = anchorCenter.z;
        Vec3d boss = getSmoothBossVec(tickDelta);
        Vec3d ziox = lastZioxPos;

        Vec3d cam;
        Vec3d look;
        double totalDuration;

        switch (activeScene) {
            case AntiLonTerryEntity.SCENE_ZONA_ANTI_INTRO -> {
                totalDuration = AntiLonTerryEntity.ZONA_ANTI_INTRO_DURATION_TICKS;
                if (t < 105.0D) {
                    double u = smoothstep(t / 105.0D);
                    cam = lerpVec(
                            new Vec3d(ziox.x - 4.2D, by + 1.9D, ziox.z + 6.5D),
                            new Vec3d(cx + 3.8D, by + 2.5D, cz + 11.5D),
                            u
                    );
                    look = lerpVec(
                            new Vec3d(cx, by + 1.5D, cz),
                            new Vec3d(boss.x, boss.y + 1.45D, boss.z),
                            u
                    );
                } else if (t < 225.0D) {
                    double u = smoothstep((t - 105.0D) / 120.0D);
                    double ang = MathHelper.lerp(u, 0.35D, -0.58D);
                    double r = MathHelper.lerp(u, 7.8D, 5.4D);
                    cam = new Vec3d(cx + Math.sin(ang) * r, by + MathHelper.lerp(u, 1.55D, 2.2D), cz + Math.cos(ang) * r);
                    look = new Vec3d(boss.x, boss.y + 1.45D, boss.z);
                } else if (t < 360.0D) {
                    double u = smoothstep((t - 225.0D) / 135.0D);
                    double ang = MathHelper.lerp(u, -0.58D, 1.35D);
                    double r = MathHelper.lerp(u, 5.8D, 9.2D);
                    cam = new Vec3d(cx + Math.sin(ang) * r, by + MathHelper.lerp(u, 2.2D, 5.8D), cz + Math.cos(ang) * r);
                    look = new Vec3d(cx, by + MathHelper.lerp(u, 1.8D, 2.6D), cz);
                } else if (t < 445.0D) {
                    double u = smoothstep((t - 360.0D) / 85.0D);
                    cam = lerpVec(
                            new Vec3d(ziox.x + 2.4D, ziox.y + 1.55D, ziox.z - 4.2D),
                            new Vec3d(ziox.x + 1.9D, ziox.y + 1.65D, ziox.z - 3.4D),
                            u
                    );
                    look = new Vec3d(ziox.x, ziox.y + 1.45D, ziox.z);
                } else if (t < 530.0D) {
                    double u = smoothstep((t - 445.0D) / 85.0D);
                    cam = lerpVec(
                            new Vec3d(cx - 2.6D, by + 1.65D, cz + 5.8D),
                            new Vec3d(cx + 0.8D, by + 1.72D, cz + 3.4D),
                            u
                    );
                    look = new Vec3d(boss.x, boss.y + 1.55D, boss.z);
                } else if (t < 588.0D) {
                    double u = smoothstep((t - 530.0D) / 58.0D);
                    double shake = (t >= 548.0D && t <= 564.0D)
                            ? Math.sin(t * 2.7D) * 0.28D * (1.0D - (t - 548.0D) / 16.0D)
                            : 0.0D;
                    cam = lerpVec(
                            new Vec3d(ziox.x - 4.6D, ziox.y + 2.1D, ziox.z + 3.6D),
                            new Vec3d(ziox.x - 5.4D, ziox.y + 2.6D, ziox.z + 4.4D),
                            u
                    ).add(shake, shake * 0.5D, 0.0D);
                    look = new Vec3d(ziox.x, ziox.y + 1.25D, ziox.z);
                } else {
                    double u = smoothstep((t - 588.0D) / 92.0D);
                    double ang = MathHelper.lerp(u, -0.35D, 0.25D);
                    double r = MathHelper.lerp(u, 6.2D, 9.6D);
                    cam = new Vec3d(cx + Math.sin(ang) * r, by + MathHelper.lerp(u, 1.4D, 3.2D), cz + Math.cos(ang) * r);
                    look = new Vec3d(boss.x, boss.y + 1.5D, boss.z);
                }
            }
            case AntiLonTerryEntity.SCENE_SPAWN_SHORT -> {
                totalDuration = AntiLonTerryEntity.SPAWN_SHORT_DURATION_TICKS;
                double u = smoothstep(t / totalDuration);
                double ang = MathHelper.lerp(u, -0.85D, 0.65D);
                double r = MathHelper.lerp(u, 4.8D, 7.6D);
                cam = new Vec3d(cx + Math.sin(ang) * r, by + MathHelper.lerp(u, 1.4D, 3.4D), cz + Math.cos(ang) * r);
                look = new Vec3d(boss.x, boss.y + 1.45D, boss.z);
            }
            case AntiLonTerryEntity.SCENE_PHASE1_DEFEAT, AntiLonTerryEntity.SCENE_PHASE2_DEFEAT -> {
                totalDuration = AntiLonTerryEntity.PHASE1_DEFEAT_DURATION_TICKS;
                double scaleFactor = (activeScene == AntiLonTerryEntity.SCENE_PHASE2_DEFEAT) ? 1.8D : 1.0D;
                if (t < 100.0D) {
                    double u = smoothstep(t / 100.0D);
                    double ang = MathHelper.lerp(u, 0.45D, -0.65D);
                    double r = MathHelper.lerp(u, 5.5D * scaleFactor, 4.4D * scaleFactor);
                    double shake = Math.sin(t * 2.1D) * 0.08D;
                    cam = new Vec3d(cx + Math.sin(ang) * r, by + 1.2D * scaleFactor + shake, cz + Math.cos(ang) * r);
                    look = new Vec3d(cx, by + 1.05D * scaleFactor, cz);
                } else if (t < 155.0D) {
                    double u = smoothstep((t - 100.0D) / 55.0D);
                    cam = new Vec3d(
                            cx - MathHelper.lerp(u, 3.8D, 6.2D) * scaleFactor,
                            by + MathHelper.lerp(u, 1.3D, 2.2D),
                            cz + MathHelper.lerp(u, 5.2D, 7.8D) * scaleFactor
                    );
                    look = new Vec3d(boss.x, boss.y + 1.5D * scaleFactor, boss.z);
                } else {
                    double u = smoothstep((t - 155.0D) / 105.0D);
                    double ang = MathHelper.lerp(u, -0.55D, 1.15D);
                    double r = MathHelper.lerp(u, 11.5D, 16.5D);
                    cam = new Vec3d(cx + Math.sin(ang) * r, by + MathHelper.lerp(u, 4.5D, 8.8D), cz + Math.cos(ang) * r);
                    look = new Vec3d(cx, by + 2.2D, cz);
                }
            }
            case AntiLonTerryEntity.SCENE_PHASE2_RETURN -> {
                totalDuration = AntiLonTerryEntity.PHASE2_RETURN_DURATION_TICKS;
                if (t < 35.0D) {
                    double u = smoothstep(t / 35.0D);
                    cam = lerpVec(
                            new Vec3d(cx + 8.0D, by + 2.4D, cz + 11.5D),
                            new Vec3d(cx + 6.5D, by + 1.7D, cz + 9.8D),
                            u
                    );
                    look = new Vec3d(boss.x, Math.max(by + 1.6D, boss.y + 1.2D), boss.z);
                } else {
                    double dt = t - 35.0D;
                    double u = smoothstep(dt / 75.0D);
                    double decay = Math.max(0.0D, 1.0D - dt / 24.0D);
                    double shake = Math.sin(dt * 3.1D) * 0.38D * decay * decay;
                    double ang = MathHelper.lerp(u, 0.55D, -0.35D);
                    double r = MathHelper.lerp(u, 9.2D, 11.5D);
                    cam = new Vec3d(cx + Math.sin(ang) * r + shake, by + MathHelper.lerp(u, 1.8D, 3.6D) + shake * 0.6D, cz + Math.cos(ang) * r);
                    look = new Vec3d(cx, by + 3.2D, cz);
                }
            }
            case AntiLonTerryEntity.SCENE_PHASE3_ASCENSION -> {
                totalDuration = AntiLonTerryEntity.PHASE3_ASCENSION_DURATION_TICKS;
                if (t < 160.0D) {
                    double u = smoothstep(t / 160.0D);
                    double ang = MathHelper.lerp(u, 0.0D, Math.PI * 1.65D);
                    double r = MathHelper.lerp(u, 9.5D, 7.5D);
                    cam = new Vec3d(cx + Math.sin(ang) * r, by + MathHelper.lerp(u, 2.2D, 6.2D), cz + Math.cos(ang) * r);
                    look = new Vec3d(cx, Math.max(by + 2.8D, boss.y + 3.0D), cz);
                } else if (t < 215.0D) {
                    double u = smoothstep((t - 160.0D) / 55.0D);
                    cam = lerpVec(
                            new Vec3d(cx - 5.2D, by + 4.8D, cz + 8.4D),
                            new Vec3d(cx - 4.0D, by + 5.6D, cz + 6.6D),
                            u
                    );
                    look = new Vec3d(cx, by + MathHelper.lerp(u, 11.0D, 9.0D), cz);
                } else if (t < 250.0D) {
                    double u = smoothstep((t - 215.0D) / 35.0D);
                    cam = lerpVec(
                            new Vec3d(cx + 4.2D, by + 7.2D, cz + 6.4D),
                            new Vec3d(cx + 2.8D, by + 8.4D, cz + 5.2D),
                            u
                    );
                    look = new Vec3d(cx, by + 8.8D, cz);
                } else {
                    double u = smoothstep((t - 250.0D) / 150.0D);
                    Vec3d colossal = getColossalCenterVec(cx, by, cz, phase3Side);
                    Vec3d inwardDir = new Vec3d(cx - colossal.x, 0.0D, cz - colossal.z);
                    Vec3d dirNorm = inwardDir.lengthSquared() > 1.0E-4D ? inwardDir.normalize() : new Vec3d(0.0D, 0.0D, 1.0D);
                    Vec3d sideNorm = new Vec3d(-dirNorm.z, 0.0D, dirNorm.x);

                    Vec3d pStart = new Vec3d(cx, by + 2.4D, cz).add(dirNorm.multiply(12.0D)).add(sideNorm.multiply(-6.5D));
                    Vec3d pEnd = new Vec3d(cx, by + 9.5D, cz).add(dirNorm.multiply(15.5D)).add(sideNorm.multiply(7.5D));
                    cam = lerpVec(pStart, pEnd, u);
                    look = lerpVec(
                            new Vec3d(colossal.x, by + 16.0D, colossal.z),
                            new Vec3d(colossal.x, by + 28.0D, colossal.z),
                            u
                    );
                }
            }
            case AntiLonTerryEntity.SCENE_FINAL_DEFEAT -> {
                totalDuration = AntiLonTerryEntity.FINAL_DEFEAT_TOTAL_TICKS;
                if (t < 100.0D) {
                    double u = smoothstep(t / 100.0D);
                    Vec3d colossal = getColossalCenterVec(cx, by, cz, phase3Side);
                    Vec3d inwardDir = new Vec3d(cx - colossal.x, 0.0D, cz - colossal.z);
                    Vec3d dirNorm = inwardDir.lengthSquared() > 1.0E-4D ? inwardDir.normalize() : new Vec3d(0.0D, 0.0D, 1.0D);
                    Vec3d sideNorm = new Vec3d(-dirNorm.z, 0.0D, dirNorm.x);
                    double shake = Math.sin(t * 2.4D) * 0.25D;

                    cam = new Vec3d(cx, by + 6.5D, cz)
                            .add(dirNorm.multiply(14.0D))
                            .add(sideNorm.multiply(MathHelper.lerp(u, -7.0D, 6.0D)))
                            .add(shake, shake * 0.4D, 0.0D);
                    look = new Vec3d(colossal.x, by + MathHelper.lerp(u, 27.0D, 21.0D), colossal.z);
                } else if (t < 260.0D) {
                    double u = smoothstep((t - 100.0D) / 160.0D);
                    double ang = MathHelper.lerp(u, -0.75D, 0.95D);
                    double r = MathHelper.lerp(u, 11.5D, 8.2D);
                    double shake = (t < 118.0D) ? Math.sin(t * 3.0D) * 0.30D * (1.0D - (t - 100.0D) / 18.0D) : 0.0D;
                    cam = new Vec3d(cx + Math.sin(ang) * r + shake, by + MathHelper.lerp(u, 3.2D, 1.9D), cz + Math.cos(ang) * r);
                    look = new Vec3d(cx, by + MathHelper.lerp(u, 2.5D, 1.6D), cz);
                } else if (t < 445.0D) {
                    double u = smoothstep((t - 260.0D) / 185.0D);
                    double ang = MathHelper.lerp(u, 0.95D, Math.PI * 1.45D);
                    double r = MathHelper.lerp(u, 8.2D, 13.0D);
                    cam = new Vec3d(cx + Math.sin(ang) * r, by + MathHelper.lerp(u, 2.0D, 8.5D), cz + Math.cos(ang) * r);
                    look = new Vec3d(cx, by + MathHelper.lerp(u, 2.4D, 4.8D), cz);
                } else {
                    double u = smoothstep((t - 445.0D) / 115.0D);
                    double ang = MathHelper.lerp(u, Math.PI * 1.45D, Math.PI * 2.15D);
                    double r = MathHelper.lerp(u, 8.5D, 5.8D);
                    cam = new Vec3d(cx + Math.sin(ang) * r, by + MathHelper.lerp(u, 3.8D, 2.4D), cz + Math.cos(ang) * r);
                    look = new Vec3d(cx, by + 1.0D, cz);
                }
            }
            default -> {
                return null;
            }
        }

        double returnStart = totalDuration - 14.0D;
        if (t > returnStart && totalDuration > 20.0D) {
            double ret = smoothstep((t - returnStart) / 14.0D);
            Vec3d playerEyes = activeClient.player.getCameraPosVec(tickDelta);
            Vec3d playerLook = playerEyes.add(activeClient.player.getRotationVec(tickDelta).multiply(6.0D));
            cam = lerpVec(cam, playerEyes, ret);
            look = lerpVec(look, playerLook, ret);
        }

        cam = ensureCameraClearSpace(cam, look, activeClient.player);
        return buildPose(cam, look);
    }

    private static Vec3d getColossalCenterVec(double cx, double by, double cz, int side) {
        double dist = AntiLonTerryDungeonPiece.ESPLANADE_HALF_SPAN + 13.5D;
        return switch (side) {
            case AntiLonTerryEntity.SIDE_SOUTH -> new Vec3d(cx, by, cz + dist);
            case AntiLonTerryEntity.SIDE_WEST -> new Vec3d(cx - dist, by, cz);
            case AntiLonTerryEntity.SIDE_EAST -> new Vec3d(cx + dist, by, cz);
            default -> new Vec3d(cx, by, cz - dist);
        };
    }

    private static Vec3d ensureCameraClearSpace(Vec3d camPos, Vec3d lookTarget, @Nullable PlayerEntity rayEntity) {
        if (activeClient == null || activeClient.world == null || rayEntity == null) {
            return camPos;
        }
        Vec3d adjusted = camPos;
        BlockPos blockPos = BlockPos.ofFloored(adjusted);
        BlockState curState = activeClient.world.getBlockState(blockPos);
        VoxelShape shape = curState.getCollisionShape(activeClient.world, blockPos);
        if (!shape.isEmpty()) {
            Vec3d escapeDir = lookTarget.subtract(adjusted);
            if (escapeDir.lengthSquared() > 1.0E-4D) {
                Vec3d step = escapeDir.normalize().multiply(0.35D);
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
                double overlap = CAMERA_CLEARANCE_RADIUS - hit.getPos().distanceTo(adjusted);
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
