package pruebano1.modid.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Gestiona el factor suave de apertura al volar y renderiza dos líneas blancas continuas
 * que siguen los extremos laterales de las alas Scarty mientras el jugador planea.
 */
public final class ScartyWingTrailRenderer {

    private static final Identifier WHITE_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/guard_projectile_white.png"
    );
    private static final RenderLayer TRAIL_LAYER = RenderLayer.getEntityTranslucentEmissive(WHITE_TEXTURE, false);

    private static final float OPEN_DURATION_MS = 180.0F;
    private static final float CLOSE_DURATION_MS = 220.0F;
    private static final long TRAIL_LIFETIME_MS = 950L;
    private static final long STALE_ENTRY_MS = 3000L;
    private static final int MAX_NODES = 44;
    private static final double MIN_STEP_SQ = 0.01D;
    private static final long MIN_SAMPLE_INTERVAL_MS = 35L;
    private static final double TELEPORT_RESET_SQ = 36.0D;

    private record TrailNode(double x, double y, double z, long timeMs) {
    }

    private static final class EntityTrail {
        final Deque<TrailNode> leftNodes = new ArrayDeque<>(MAX_NODES);
        final Deque<TrailNode> rightNodes = new ArrayDeque<>(MAX_NODES);
        double liveLeftX, liveLeftY, liveLeftZ;
        double liveRightX, liveRightY, liveRightZ;
        boolean hasLiveTips = false;
        long lastTipUpdateMs = 0L;
        long lastLeftAppendMs = 0L;
        long lastRightAppendMs = 0L;
        long lastSeenMs = 0L;
        long lastBlendUpdateMs = 0L;
        float flyBlend = 0.0F;
        boolean currentlyGliding = false;
    }

    private static final Map<Integer, EntityTrail> TRAILS = new HashMap<>();
    private static World lastWorld = null;
    private static boolean inWorldEntityPass = false;

    private ScartyWingTrailRenderer() {
    }

    public static void beginEntityPass() {
        inWorldEntityPass = true;
    }

    public static boolean isInWorldEntityPass() {
        return inWorldEntityPass;
    }

    public static void clear() {
        TRAILS.clear();
        lastWorld = null;
        inWorldEntityPass = false;
    }

    private static void syncWorld(World world) {
        if (world != lastWorld) {
            TRAILS.clear();
            lastWorld = world;
        }
    }

    /** Actualiza e interpola el factor suave de apertura de las Scarty (0 = plegadas, 1 = volando). */
    public static float updateAndGetFlyBlend(LivingEntity entity) {
        if (entity == null || entity.getWorld() == null) {
            return 0.0F;
        }
        syncWorld(entity.getWorld());
        long nowMs = Util.getMeasuringTimeMs();
        EntityTrail trail = TRAILS.computeIfAbsent(entity.getId(), id -> new EntityTrail());

        boolean glidingScarty = entity.isAlive()
                && entity.isGliding()
                && entity.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItem.SCARTY);

        if (trail.lastBlendUpdateMs == 0L) {
            trail.flyBlend = glidingScarty ? 1.0F : 0.0F;
            trail.lastBlendUpdateMs = nowMs;
        } else {
            float dtMs = MathHelper.clamp(nowMs - trail.lastBlendUpdateMs, 0L, 120L);
            trail.lastBlendUpdateMs = nowMs;
            float target = glidingScarty ? 1.0F : 0.0F;
            float speed = (target > trail.flyBlend) ? (dtMs / OPEN_DURATION_MS) : (dtMs / CLOSE_DURATION_MS);
            if (trail.flyBlend < target) {
                trail.flyBlend = Math.min(target, trail.flyBlend + speed);
            } else if (trail.flyBlend > target) {
                trail.flyBlend = Math.max(target, trail.flyBlend - speed);
            }
        }

        trail.currentlyGliding = glidingScarty;
        trail.lastSeenMs = nowMs;
        return trail.flyBlend;
    }

    /** Registra las posiciones exactas de los extremos laterales renderizados durante el pase del mundo. */
    public static void recordRenderedWingTips(int entityId, Vector3f leftCamRel, Vector3f rightCamRel) {
        if (!inWorldEntityPass) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.world == null || mc.gameRenderer == null || mc.gameRenderer.getCamera() == null) {
            return;
        }
        syncWorld(mc.world);

        Entity entity = mc.world.getEntityById(entityId);
        if (!(entity instanceof LivingEntity living)
                || !living.isAlive()
                || !living.isGliding()
                || !living.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItem.SCARTY)) {
            return;
        }

        Vec3d cam = mc.gameRenderer.getCamera().getPos();
        double lx = cam.x + leftCamRel.x;
        double ly = cam.y + leftCamRel.y;
        double lz = cam.z + leftCamRel.z;
        double rx = cam.x + rightCamRel.x;
        double ry = cam.y + rightCamRel.y;
        double rz = cam.z + rightCamRel.z;

        float tickDelta = mc.getRenderTickCounter().getTickDelta(false);
        Vec3d entityPos = living.getLerpedPos(tickDelta);
        double midX = (lx + rx) * 0.5D;
        double midY = (ly + ry) * 0.5D;
        double midZ = (lz + rz) * 0.5D;
        double dx = midX - entityPos.x;
        double dy = midY - (entityPos.y + living.getHeight() * 0.5D);
        double dz = midZ - entityPos.z;
        if (dx * dx + dy * dy + dz * dz > 16.0D) {
            return;
        }

        recordWorldTips(entityId, lx, ly, lz, rx, ry, rz);
    }

    private static void recordWorldTips(
            int entityId,
            double lx, double ly, double lz,
            double rx, double ry, double rz
    ) {
        long nowMs = Util.getMeasuringTimeMs();
        EntityTrail trail = TRAILS.computeIfAbsent(entityId, id -> new EntityTrail());

        if (trail.hasLiveTips) {
            double jumpX = lx - trail.liveLeftX;
            double jumpY = ly - trail.liveLeftY;
            double jumpZ = lz - trail.liveLeftZ;
            if (jumpX * jumpX + jumpY * jumpY + jumpZ * jumpZ > TELEPORT_RESET_SQ) {
                trail.leftNodes.clear();
                trail.rightNodes.clear();
                trail.lastLeftAppendMs = 0L;
                trail.lastRightAppendMs = 0L;
            }
        }

        trail.liveLeftX = lx;
        trail.liveLeftY = ly;
        trail.liveLeftZ = lz;
        trail.liveRightX = rx;
        trail.liveRightY = ry;
        trail.liveRightZ = rz;
        trail.hasLiveTips = true;
        trail.currentlyGliding = true;
        trail.lastTipUpdateMs = nowMs;
        trail.lastSeenMs = nowMs;

        if (shouldAppend(trail.leftNodes, trail.lastLeftAppendMs, lx, ly, lz, nowMs)) {
            appendNode(trail.leftNodes, lx, ly, lz, nowMs);
            trail.lastLeftAppendMs = nowMs;
        }
        if (shouldAppend(trail.rightNodes, trail.lastRightAppendMs, rx, ry, rz, nowMs)) {
            appendNode(trail.rightNodes, rx, ry, rz, nowMs);
            trail.lastRightAppendMs = nowMs;
        }
    }

    private static boolean shouldAppend(
            Deque<TrailNode> nodes,
            long lastAppendMs,
            double x,
            double y,
            double z,
            long nowMs
    ) {
        TrailNode last = nodes.peekLast();
        if (last == null) {
            return true;
        }
        double dx = x - last.x;
        double dy = y - last.y;
        double dz = z - last.z;
        double distSq = dx * dx + dy * dy + dz * dz;
        return distSq >= MIN_STEP_SQ || (nowMs - lastAppendMs >= MIN_SAMPLE_INTERVAL_MS && distSq > 1.0E-5D);
    }

    private static void appendNode(Deque<TrailNode> nodes, double x, double y, double z, long nowMs) {
        while (nodes.size() >= MAX_NODES) {
            nodes.pollFirst();
        }
        nodes.addLast(new TrailNode(x, y, z, nowMs));
    }

    public static void renderWorld(WorldRenderContext context) {
        inWorldEntityPass = false;
        if (context == null || context.world() == null) {
            return;
        }
        syncWorld(context.world());

        MinecraftClient mc = MinecraftClient.getInstance();
        float tickDelta = context.tickCounter().getTickDelta(false);
        long nowMs = Util.getMeasuringTimeMs();

        // Respaldo en primera persona (cuando ElytraFeatureRenderer no renderiza al jugador local)
        if (mc != null && mc.player != null && mc.options.getPerspective().isFirstPerson()) {
            boolean playerGliding = mc.player.isAlive()
                    && mc.player.isGliding()
                    && mc.player.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItem.SCARTY);
            if (playerGliding) {
                EntityTrail selfTrail = TRAILS.computeIfAbsent(mc.player.getId(), id -> new EntityTrail());
                if (nowMs - selfTrail.lastTipUpdateMs > 20L) {
                    Vec3d pos = mc.player.getLerpedPos(tickDelta);
                    Vec3d look = mc.player.getRotationVec(tickDelta).normalize();
                    Vec3d worldUp = new Vec3d(0.0D, 1.0D, 0.0D);
                    Vec3d right = look.crossProduct(worldUp);
                    if (right.lengthSquared() < 1.0E-4D) {
                        float yawRad = mc.player.getYaw(tickDelta) * MathHelper.RADIANS_PER_DEGREE;
                        right = new Vec3d(MathHelper.cos(yawRad), 0.0D, MathHelper.sin(yawRad));
                    } else {
                        right = right.normalize();
                    }
                    Vec3d up = right.crossProduct(look).normalize();
                    Vec3d backCenter = pos.add(0.0D, 0.72D, 0.0D)
                            .add(up.multiply(0.18D))
                            .add(look.multiply(-0.26D));
                    double halfSpan = 0.95D;
                    Vec3d leftTip = backCenter.subtract(right.multiply(halfSpan));
                    Vec3d rightTip = backCenter.add(right.multiply(halfSpan));
                    recordWorldTips(
                            mc.player.getId(),
                            leftTip.x, leftTip.y, leftTip.z,
                            rightTip.x, rightTip.y, rightTip.z
                    );
                }
            }
        }

        if (TRAILS.isEmpty()) {
            return;
        }

        VertexConsumerProvider consumers = context.consumers();
        if (consumers == null) {
            return;
        }

        Vec3d cam = context.camera().getPos();
        MatrixStack matrices = context.matrixStack();
        if (matrices == null) {
            matrices = new MatrixStack();
        }
        MatrixStack.Entry matEntry = matrices.peek();
        Matrix4f mat = matEntry.getPositionMatrix();

        VertexConsumer vc = consumers.getBuffer(TRAIL_LAYER);
        List<TrailNode> pointsScratch = new ArrayList<>(MAX_NODES + 1);

        Iterator<Map.Entry<Integer, EntityTrail>> it = TRAILS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, EntityTrail> entry = it.next();
            EntityTrail trail = entry.getValue();

            Entity entity = context.world().getEntityById(entry.getKey());
            if (!(entity instanceof LivingEntity living)
                    || !living.isAlive()
                    || !living.isGliding()
                    || !living.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItem.SCARTY)) {
                trail.currentlyGliding = false;
                trail.hasLiveTips = false;
            }

            pruneExpired(trail.leftNodes, nowMs);
            pruneExpired(trail.rightNodes, nowMs);

            if (trail.leftNodes.isEmpty() && trail.rightNodes.isEmpty()) {
                if (!trail.currentlyGliding && trail.flyBlend <= 0.005F && (nowMs - trail.lastSeenMs) > STALE_ENTRY_MS) {
                    it.remove();
                }
                continue;
            }

            boolean firstPersonSelf = mc != null && mc.player != null
                    && mc.player.getId() == entry.getKey()
                    && mc.options.getPerspective().isFirstPerson();

            renderSideRibbon(vc, mat, matEntry, cam, trail.leftNodes,
                    trail.currentlyGliding && trail.hasLiveTips,
                    trail.liveLeftX, trail.liveLeftY, trail.liveLeftZ,
                    nowMs, firstPersonSelf, pointsScratch);

            renderSideRibbon(vc, mat, matEntry, cam, trail.rightNodes,
                    trail.currentlyGliding && trail.hasLiveTips,
                    trail.liveRightX, trail.liveRightY, trail.liveRightZ,
                    nowMs, firstPersonSelf, pointsScratch);
        }
    }

    private static void pruneExpired(Deque<TrailNode> nodes, long nowMs) {
        while (!nodes.isEmpty() && (nowMs - nodes.peekFirst().timeMs) >= TRAIL_LIFETIME_MS) {
            nodes.pollFirst();
        }
    }

    private static void renderSideRibbon(
            VertexConsumer vc,
            Matrix4f mat,
            MatrixStack.Entry matEntry,
            Vec3d cam,
            Deque<TrailNode> nodes,
            boolean appendLiveTip,
            double liveX,
            double liveY,
            double liveZ,
            long nowMs,
            boolean firstPersonSelf,
            List<TrailNode> pts
    ) {
        pts.clear();
        pts.addAll(nodes);
        if (appendLiveTip) {
            if (pts.isEmpty()) {
                pts.add(new TrailNode(liveX, liveY, liveZ, nowMs));
            } else {
                TrailNode last = pts.get(pts.size() - 1);
                double dx = liveX - last.x;
                double dy = liveY - last.y;
                double dz = liveZ - last.z;
                if (dx * dx + dy * dy + dz * dz > 1.0E-5D) {
                    pts.add(new TrailNode(liveX, liveY, liveZ, nowMs));
                }
            }
        }
        int count = pts.size();
        if (count < 2) {
            return;
        }

        // Halo suave y núcleo blanco brillante
        emitRibbonPass(vc, mat, matEntry, cam, pts, count, nowMs, firstPersonSelf,
                0.066F, 0.008F, 242, 248, 255, 78.0F, 1.6F);
        emitRibbonPass(vc, mat, matEntry, cam, pts, count, nowMs, firstPersonSelf,
                0.030F, 0.004F, 255, 255, 255, 230.0F, 1.3F);
    }

    private static void emitRibbonPass(
            VertexConsumer vc,
            Matrix4f mat,
            MatrixStack.Entry matEntry,
            Vec3d cam,
            List<TrailNode> pts,
            int count,
            long nowMs,
            boolean firstPersonSelf,
            float maxHalfWidth,
            float minHalfWidth,
            int r,
            int g,
            int b,
            float maxAlpha,
            float alphaPower
    ) {
        int light = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        int overlay = OverlayTexture.DEFAULT_UV;

        double prevLeftX = 0.0D, prevLeftY = 0.0D, prevLeftZ = 0.0D;
        double prevRightX = 0.0D, prevRightY = 0.0D, prevRightZ = 0.0D;
        int prevAlpha = 0;
        boolean hasPrev = false;

        for (int i = 0; i < count; i++) {
            TrailNode cur = pts.get(i);
            TrailNode pA = pts.get(Math.max(0, i - 1));
            TrailNode pB = pts.get(Math.min(count - 1, i + 1));

            double tx = pB.x - pA.x;
            double ty = pB.y - pA.y;
            double tz = pB.z - pA.z;
            double tLenSq = tx * tx + ty * ty + tz * tz;
            if (tLenSq < 1.0E-8D) {
                continue;
            }

            double vx = cur.x - cam.x;
            double vy = cur.y - cam.y;
            double vz = cur.z - cam.z;

            // S = T x V para orientar el grosor de la cinta hacia la cámara
            double sx = ty * vz - tz * vy;
            double sy = tz * vx - tx * vz;
            double sz = tx * vy - ty * vx;
            double sLenSq = sx * sx + sy * sy + sz * sz;
            if (sLenSq < 1.0E-8D) {
                continue;
            }
            double invS = 1.0D / Math.sqrt(sLenSq);
            sx *= invS;
            sy *= invS;
            sz *= invS;

            float ageRatio = MathHelper.clamp((nowMs - cur.timeMs) / (float) TRAIL_LIFETIME_MS, 0.0F, 1.0F);
            float timeFade = 1.0F - ageRatio;
            float indexRatio = (count > 1) ? (i / (float) (count - 1)) : 1.0F;
            float fade = timeFade * (0.25F + 0.75F * indexRatio);

            float nearFade = 1.0F;
            if (firstPersonSelf) {
                double distSq = vx * vx + vy * vy + vz * vz;
                if (distSq < 0.3025D) {
                    nearFade = MathHelper.clamp((float) ((Math.sqrt(distSq) - 0.15D) / 0.40D), 0.0F, 1.0F);
                }
            }

            int alpha = MathHelper.clamp(
                    Math.round(maxAlpha * (float) Math.pow(fade, alphaPower) * nearFade),
                    0,
                    255
            );
            float halfW = minHalfWidth + (maxHalfWidth - minHalfWidth) * fade;

            double curLeftX = vx - sx * halfW;
            double curLeftY = vy - sy * halfW;
            double curLeftZ = vz - sz * halfW;
            double curRightX = vx + sx * halfW;
            double curRightY = vy + sy * halfW;
            double curRightZ = vz + sz * halfW;

            if (hasPrev && (prevAlpha > 1 || alpha > 1)) {
                vc.vertex(mat, (float) prevLeftX, (float) prevLeftY, (float) prevLeftZ)
                        .color(r, g, b, prevAlpha).texture(0.0F, 0.0F)
                        .overlay(overlay).light(light).normal(matEntry, 0.0F, 1.0F, 0.0F);
                vc.vertex(mat, (float) prevRightX, (float) prevRightY, (float) prevRightZ)
                        .color(r, g, b, prevAlpha).texture(1.0F, 0.0F)
                        .overlay(overlay).light(light).normal(matEntry, 0.0F, 1.0F, 0.0F);
                vc.vertex(mat, (float) curRightX, (float) curRightY, (float) curRightZ)
                        .color(r, g, b, alpha).texture(1.0F, 1.0F)
                        .overlay(overlay).light(light).normal(matEntry, 0.0F, 1.0F, 0.0F);
                vc.vertex(mat, (float) curLeftX, (float) curLeftY, (float) curLeftZ)
                        .color(r, g, b, alpha).texture(0.0F, 1.0F)
                        .overlay(overlay).light(light).normal(matEntry, 0.0F, 1.0F, 0.0F);
            }

            prevLeftX = curLeftX;
            prevLeftY = curLeftY;
            prevLeftZ = curLeftZ;
            prevRightX = curRightX;
            prevRightY = curRightY;
            prevRightZ = curRightZ;
            prevAlpha = alpha;
            hasPrev = true;
        }
    }
}
