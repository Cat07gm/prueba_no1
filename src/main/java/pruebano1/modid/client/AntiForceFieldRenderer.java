package pruebano1.modid.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.block.AntiForceFieldBlock;
import pruebano1.modid.network.AntiArenaStatePayload;
import pruebano1.modid.world.AntiLonTerryDungeonManager;
import pruebano1.modid.world.AntiLonTerryDungeonWorldState;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AntiForceFieldRenderer {

    private static final Identifier FORCE_FIELD_GRID = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/misc/anti_force_field_grid.png"
    );
    private static final RenderLayer FORCE_FIELD_LAYER = RenderLayer.getEntityTranslucentEmissive(FORCE_FIELD_GRID, false);

    private static final double REVEAL_RADIUS = 8.5D;
    private static final double REVEAL_RADIUS_SQ = REVEAL_RADIUS * REVEAL_RADIUS;
    private static final double WALL_INSET = 0.02D;

    private static volatile boolean present = false;
    private static volatile int centerX = 0;
    private static volatile int baseY = 64;
    private static volatile int centerZ = 0;
    private static volatile int halfSpan = 28;
    private static volatile int wallHeight = 18;
    private static volatile boolean barrierActive = false;
    private static volatile int encounterStage = 0;
    private static volatile int restTicksRemaining = 0;
    private static final Set<UUID> TRAPPED_PLAYERS = ConcurrentHashMap.newKeySet();
    private static final List<Vec3d> VIEWERS_SCRATCH = new ArrayList<>();
    private static int cachedRestSec = -1;
    private static Text cachedRestText = null;
    private static int cachedRestWidth = 0;

    static {
        AntiForceFieldBlock.clientCollisionPredicate = AntiForceFieldRenderer::shouldCollideClient;
    }

    private AntiForceFieldRenderer() {
    }

    public static void init() {
        AntiForceFieldBlock.clientCollisionPredicate = AntiForceFieldRenderer::shouldCollideClient;
    }

    public static void applyState(@Nullable AntiArenaStatePayload payload) {
        if (payload == null || !payload.present()) {
            clear();
            return;
        }
        present = true;
        centerX = payload.centerX();
        baseY = payload.baseY();
        centerZ = payload.centerZ();
        halfSpan = Math.max(8, payload.halfSpan());
        wallHeight = Math.max(8, payload.wallHeight());
        barrierActive = payload.barrierActive();
        encounterStage = payload.encounterStage();
        restTicksRemaining = Math.max(0, payload.restTicksRemaining());
        TRAPPED_PLAYERS.clear();
        if (payload.trappedPlayers() != null) {
            TRAPPED_PLAYERS.addAll(payload.trappedPlayers());
        }
        AntiLonTerryDungeonManager.setClientBounds(true, centerX, centerZ);
    }

    public static void clear() {
        present = false;
        barrierActive = false;
        encounterStage = 0;
        restTicksRemaining = 0;
        TRAPPED_PLAYERS.clear();
        VIEWERS_SCRATCH.clear();
        cachedRestSec = -1;
        cachedRestText = null;
        cachedRestWidth = 0;
        AntiLonTerryDungeonManager.clearClientBounds();
    }

    /** True durante las oleadas de clones Anti si el jugador está en el End cerca de la arena. */
    public static boolean isCloneWaveActiveNearby(MinecraftClient mc) {
        if (!present || mc == null || mc.player == null || mc.world == null || mc.world.getRegistryKey() != World.END) {
            return false;
        }
        if (encounterStage != AntiLonTerryDungeonWorldState.STAGE_WAVE1_CLONES
                && encounterStage != AntiLonTerryDungeonWorldState.STAGE_WAVE2_CLONES) {
            return false;
        }
        double dx = mc.player.getX() - (centerX + 0.5D);
        double dz = mc.player.getZ() - (centerZ + 0.5D);
        return dx * dx + dz * dz <= 160.0D * 160.0D;
    }

    public static boolean isRestHudActive() {
        return present && (encounterStage == AntiLonTerryDungeonWorldState.STAGE_REST1
                || encounterStage == AntiLonTerryDungeonWorldState.STAGE_REST2);
    }

    public static void renderHud(DrawContext context, float tickDelta) {
        if (!present) {
            return;
        }
        boolean inRest = encounterStage == AntiLonTerryDungeonWorldState.STAGE_REST1
                || encounterStage == AntiLonTerryDungeonWorldState.STAGE_REST2;
        if (!inRest) {
            return;
        }
        // Visible en cualquier dimensión (p. ej. al volver al Overworld por el Waystone).
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.player == null || mc.world == null) {
            return;
        }
        int totalSec = Math.max(0, (restTicksRemaining + 19) / 20);
        if (cachedRestText == null || totalSec != cachedRestSec) {
            cachedRestSec = totalSec;
            if (totalSec <= 0) {
                cachedRestText = Text.literal(
                        "Zona Anti - Descanso terminado · Entra a la explanada para enfrentar a Anti Lon Terry");
            } else {
                int mins = totalSec / 60;
                int secs = totalSec % 60;
                cachedRestText = Text.literal(String.format(
                        "Zona Anti - Descanso (%02d:%02d) · Campo de fuerza desactivado",
                        mins, secs
                ));
            }
            cachedRestWidth = mc.textRenderer.getWidth(cachedRestText);
        }
        int w = mc.getWindow().getScaledWidth();
        int tw = cachedRestWidth;
        int bx = (w - tw) / 2 - 8;
        int by = 32;
        context.fill(bx, by, bx + tw + 16, by + 16, 0xCC120D1B);
        context.drawBorder(bx, by, tw + 16, 16, 0xFFF5B942);
        context.drawTextWithShadow(mc.textRenderer, cachedRestText, bx + 8, by + 4, 0xFF7CF7FF);
    }

    public static boolean isProtectedClientBlock(@Nullable World world, int x, int y, int z) {
        if (!present || world == null || world.getRegistryKey() != World.END) {
            return false;
        }
        return y >= 0 && y <= 145
                && Math.abs(x - centerX) <= 235
                && Math.abs(z - centerZ) <= 235;
    }

    public static boolean shouldCollideClient(@Nullable PlayerEntity player) {
        if (!present || !barrierActive || player == null || player.isSpectator()) {
            return false;
        }
        if (player.getWorld() == null || player.getWorld().getRegistryKey() != World.END) {
            return false;
        }
        if (TRAPPED_PLAYERS.contains(player.getUuid())) {
            return true;
        }
        Box box = player.getBoundingBox();
        double minX = (centerX - halfSpan) + 0.08D;
        double maxX = (centerX + halfSpan + 1) - 0.08D;
        double minZ = (centerZ - halfSpan) + 0.08D;
        double maxZ = (centerZ + halfSpan + 1) - 0.08D;
        double minY = baseY + 0.5D;
        double maxY = baseY + wallHeight + 0.9D;
        return box.minX >= minX && box.maxX <= maxX
                && box.minZ >= minZ && box.maxZ <= maxZ
                && box.minY >= minY && box.maxY <= maxY;
    }

    public static void render(WorldRenderContext context) {
        if (!present || !barrierActive || context.world() == null || context.world().getRegistryKey() != World.END) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null) {
            return;
        }

        int minX = centerX - halfSpan;
        int maxX = centerX + halfSpan;
        int minZ = centerZ - halfSpan;
        int maxZ = centerZ + halfSpan;
        int floorY = baseY + 1;
        int topY = baseY + 1 + wallHeight;

        List<Vec3d> viewers = VIEWERS_SCRATCH;
        viewers.clear();
        double cullMaxX = maxX + 1.0D + 16.0D;
        double cullMinX = minX - 16.0D;
        double cullMaxZ = maxZ + 1.0D + 16.0D;
        double cullMinZ = minZ - 16.0D;
        for (PlayerEntity p : context.world().getPlayers()) {
            if (!p.isAlive() || p.isSpectator()) {
                continue;
            }
            if (p.getX() >= cullMinX && p.getX() <= cullMaxX
                    && p.getZ() >= cullMinZ && p.getZ() <= cullMaxZ
                    && p.getY() >= baseY - 10.0D && p.getY() <= topY + 12.0D) {
                viewers.add(p.getPos().add(0.0D, 1.05D, 0.0D));
            }
        }
        if (viewers.isEmpty()) {
            return;
        }

        MatrixStack matrices = context.matrixStack();
        if (matrices == null) {
            matrices = new MatrixStack();
        }
        Vec3d cam = context.camera().getPos();
        float tickDelta = context.tickCounter().getTickDelta(false);
        float animTime = (context.world().getTime() + tickDelta);
        float scrollU = (animTime * 0.012F) % 1.0F;
        float scrollV = (animTime * 0.018F) % 1.0F;

        VertexConsumerProvider consumers = context.consumers();
        if (consumers == null) {
            return;
        }
        VertexConsumer vc = consumers.getBuffer(FORCE_FIELD_LAYER);

        matrices.push();
        matrices.translate(-cam.x, -cam.y, -cam.z);
        MatrixStack.Entry entry = matrices.peek();
        Matrix4f mat = entry.getPositionMatrix();

        int vMinX = Integer.MAX_VALUE, vMaxX = Integer.MIN_VALUE;
        int vMinY = Integer.MAX_VALUE, vMaxY = Integer.MIN_VALUE;
        int vMinZ = Integer.MAX_VALUE, vMaxZ = Integer.MIN_VALUE;
        for (Vec3d v : viewers) {
            vMinX = Math.min(vMinX, MathHelper.floor(v.x - REVEAL_RADIUS - 1.0D));
            vMaxX = Math.max(vMaxX, MathHelper.ceil(v.x + REVEAL_RADIUS + 1.0D));
            vMinY = Math.min(vMinY, MathHelper.floor(v.y - REVEAL_RADIUS - 1.0D));
            vMaxY = Math.max(vMaxY, MathHelper.ceil(v.y + REVEAL_RADIUS + 1.0D));
            vMinZ = Math.min(vMinZ, MathHelper.floor(v.z - REVEAL_RADIUS - 1.0D));
            vMaxZ = Math.max(vMaxZ, MathHelper.ceil(v.z + REVEAL_RADIUS + 1.0D));
        }
        int wXStart = Math.max(minX, vMinX);
        int wXEnd = Math.min(maxX + 1, vMaxX);
        int wYStart = Math.max(floorY, vMinY);
        int wYEnd = Math.min(topY, vMaxY);
        int wZStart = Math.max(minZ, vMinZ);
        int wZEnd = Math.min(maxZ + 1, vMaxZ);

        // Pared Oeste (x = minX + WALL_INSET)
        renderZWall(vc, mat, entry, viewers, minX + WALL_INSET, wZStart, wZEnd, wYStart, wYEnd, animTime, scrollU, scrollV);
        // Pared Este (x = maxX + 1 - WALL_INSET)
        renderZWall(vc, mat, entry, viewers, (maxX + 1) - WALL_INSET, wZStart, wZEnd, wYStart, wYEnd, animTime, scrollU, scrollV);
        // Pared Norte (z = minZ + WALL_INSET)
        renderXWall(vc, mat, entry, viewers, minZ + WALL_INSET, wXStart, wXEnd, wYStart, wYEnd, animTime, scrollU, scrollV);
        // Pared Sur (z = maxZ + 1 - WALL_INSET)
        renderXWall(vc, mat, entry, viewers, (maxZ + 1) - WALL_INSET, wXStart, wXEnd, wYStart, wYEnd, animTime, scrollU, scrollV);
        // Techo (y = topY - WALL_INSET)
        renderCeiling(vc, mat, entry, viewers, topY - WALL_INSET, wXStart, wXEnd, wZStart, wZEnd, animTime, scrollU, scrollV);

        matrices.pop();

        if (consumers instanceof VertexConsumerProvider.Immediate immediate) {
            immediate.draw(FORCE_FIELD_LAYER);
        }
    }

    private static void renderZWall(
            VertexConsumer vc,
            Matrix4f mat,
            MatrixStack.Entry entry,
            List<Vec3d> viewers,
            double wallX,
            int zStart,
            int zEnd,
            int yStart,
            int yEnd,
            float time,
            float scrollU,
            float scrollV
    ) {
        int yCount = yEnd - yStart;
        if (yCount <= 0) {
            return;
        }
        int[] prevColAlpha = new int[yCount + 1];
        int[] currColAlpha = new int[yCount + 1];
        boolean hasPrevCol = false;

        for (int z = zStart; z < zEnd; z++) {
            double cz = z + 0.5D;
            if (!anyViewerNearPlaneAndCoord(viewers, wallX, true, cz)) {
                hasPrevCol = false;
                continue;
            }
            if (!hasPrevCol) {
                for (int yi = 0; yi <= yCount; yi++) {
                    prevColAlpha[yi] = alphaAt(viewers, wallX, yStart + yi, z, time);
                }
            }
            for (int yi = 0; yi <= yCount; yi++) {
                currColAlpha[yi] = alphaAt(viewers, wallX, yStart + yi, z + 1, time);
            }
            for (int yi = 0; yi < yCount; yi++) {
                int y = yStart + yi;
                double cy = y + 0.5D;
                if (!anyViewerNearPointSq(viewers, wallX, cy, cz)) {
                    continue;
                }
                int a00 = prevColAlpha[yi];
                int a01 = prevColAlpha[yi + 1];
                int a11 = currColAlpha[yi + 1];
                int a10 = currColAlpha[yi];
                if (a00 == 0 && a01 == 0 && a11 == 0 && a10 == 0) {
                    continue;
                }
                float u0 = ((z & 1) * 0.5F) + scrollU;
                float u1 = u0 + 0.5F;
                float v0 = ((y & 1) * 0.5F) + scrollV;
                float v1 = v0 + 0.5F;

                float fx = (float) wallX;
                float y0 = y;
                float y1 = y + 1.0F;
                float z0 = z;
                float z1 = z + 1.0F;

                emitDoubleSidedQuad(vc, mat, entry,
                        fx, y0, z0, a00,
                        fx, y1, z0, a01,
                        fx, y1, z1, a11,
                        fx, y0, z1, a10,
                        u0, v0, u1, v1,
                        1.0F, 0.0F, 0.0F);
            }
            int[] tmp = prevColAlpha;
            prevColAlpha = currColAlpha;
            currColAlpha = tmp;
            hasPrevCol = true;
        }
    }

    private static void renderXWall(
            VertexConsumer vc,
            Matrix4f mat,
            MatrixStack.Entry entry,
            List<Vec3d> viewers,
            double wallZ,
            int xStart,
            int xEnd,
            int yStart,
            int yEnd,
            float time,
            float scrollU,
            float scrollV
    ) {
        int yCount = yEnd - yStart;
        if (yCount <= 0) {
            return;
        }
        int[] prevColAlpha = new int[yCount + 1];
        int[] currColAlpha = new int[yCount + 1];
        boolean hasPrevCol = false;

        for (int x = xStart; x < xEnd; x++) {
            double cx = x + 0.5D;
            if (!anyViewerNearPlaneAndCoord(viewers, wallZ, false, cx)) {
                hasPrevCol = false;
                continue;
            }
            if (!hasPrevCol) {
                for (int yi = 0; yi <= yCount; yi++) {
                    prevColAlpha[yi] = alphaAt(viewers, x, yStart + yi, wallZ, time);
                }
            }
            for (int yi = 0; yi <= yCount; yi++) {
                currColAlpha[yi] = alphaAt(viewers, x + 1, yStart + yi, wallZ, time);
            }
            for (int yi = 0; yi < yCount; yi++) {
                int y = yStart + yi;
                double cy = y + 0.5D;
                if (!anyViewerNearPointSq(viewers, cx, cy, wallZ)) {
                    continue;
                }
                int a00 = prevColAlpha[yi];
                int a01 = prevColAlpha[yi + 1];
                int a11 = currColAlpha[yi + 1];
                int a10 = currColAlpha[yi];
                if (a00 == 0 && a01 == 0 && a11 == 0 && a10 == 0) {
                    continue;
                }
                float u0 = ((x & 1) * 0.5F) + scrollU;
                float u1 = u0 + 0.5F;
                float v0 = ((y & 1) * 0.5F) + scrollV;
                float v1 = v0 + 0.5F;

                float x0 = x;
                float x1 = x + 1.0F;
                float y0 = y;
                float y1 = y + 1.0F;
                float fz = (float) wallZ;

                emitDoubleSidedQuad(vc, mat, entry,
                        x0, y0, fz, a00,
                        x0, y1, fz, a01,
                        x1, y1, fz, a11,
                        x1, y0, fz, a10,
                        u0, v0, u1, v1,
                        0.0F, 0.0F, 1.0F);
            }
            int[] tmp = prevColAlpha;
            prevColAlpha = currColAlpha;
            currColAlpha = tmp;
            hasPrevCol = true;
        }
    }

    private static void renderCeiling(
            VertexConsumer vc,
            Matrix4f mat,
            MatrixStack.Entry entry,
            List<Vec3d> viewers,
            double ceilY,
            int xStart,
            int xEnd,
            int zStart,
            int zEnd,
            float time,
            float scrollU,
            float scrollV
    ) {
        boolean anyNearCeil = false;
        for (Vec3d v : viewers) {
            if (Math.abs(v.y - ceilY) <= REVEAL_RADIUS + 0.8D) {
                anyNearCeil = true;
                break;
            }
        }
        int zCount = zEnd - zStart;
        if (!anyNearCeil || zCount <= 0) {
            return;
        }
        float fy = (float) ceilY;
        int[] prevColAlpha = new int[zCount + 1];
        int[] currColAlpha = new int[zCount + 1];
        boolean hasPrevCol = false;

        for (int x = xStart; x < xEnd; x++) {
            double cx = x + 0.5D;
            if (!hasPrevCol) {
                for (int zi = 0; zi <= zCount; zi++) {
                    prevColAlpha[zi] = alphaAt(viewers, x, ceilY, zStart + zi, time);
                }
            }
            for (int zi = 0; zi <= zCount; zi++) {
                currColAlpha[zi] = alphaAt(viewers, x + 1, ceilY, zStart + zi, time);
            }
            for (int zi = 0; zi < zCount; zi++) {
                int z = zStart + zi;
                double cz = z + 0.5D;
                if (!anyViewerNearPointSq(viewers, cx, ceilY, cz)) {
                    continue;
                }
                int a00 = prevColAlpha[zi];
                int a01 = prevColAlpha[zi + 1];
                int a11 = currColAlpha[zi + 1];
                int a10 = currColAlpha[zi];
                if (a00 == 0 && a01 == 0 && a11 == 0 && a10 == 0) {
                    continue;
                }
                float u0 = ((x & 1) * 0.5F) + scrollU;
                float u1 = u0 + 0.5F;
                float v0 = ((z & 1) * 0.5F) + scrollV;
                float v1 = v0 + 0.5F;

                emitDoubleSidedQuad(vc, mat, entry,
                        x, fy, z, a00,
                        x, fy, z + 1.0F, a01,
                        x + 1.0F, fy, z + 1.0F, a11,
                        x + 1.0F, fy, z, a10,
                        u0, v0, u1, v1,
                        0.0F, -1.0F, 0.0F);
            }
            int[] tmp = prevColAlpha;
            prevColAlpha = currColAlpha;
            currColAlpha = tmp;
            hasPrevCol = true;
        }
    }

    private static boolean anyViewerNearPlaneAndCoord(List<Vec3d> viewers, double planeCoord, boolean planeIsX, double alongCoord) {
        for (Vec3d v : viewers) {
            double dPlane = planeIsX ? Math.abs(v.x - planeCoord) : Math.abs(v.z - planeCoord);
            double dAlong = planeIsX ? Math.abs(v.z - alongCoord) : Math.abs(v.x - alongCoord);
            if (dPlane <= REVEAL_RADIUS + 0.8D && dAlong <= REVEAL_RADIUS + 0.8D) {
                return true;
            }
        }
        return false;
    }

    private static boolean anyViewerNearPointSq(List<Vec3d> viewers, double px, double py, double pz) {
        double max = REVEAL_RADIUS + 0.85D;
        double maxSq = max * max;
        for (Vec3d v : viewers) {
            double dx = v.x - px;
            double dy = v.y - py;
            double dz = v.z - pz;
            if (dx * dx + dy * dy + dz * dz <= maxSq) {
                return true;
            }
        }
        return false;
    }

    private static int alphaAt(List<Vec3d> viewers, double vx, double vy, double vz, float time) {
        double minDistSq = Double.MAX_VALUE;
        for (Vec3d v : viewers) {
            double dx = v.x - vx;
            double dy = v.y - vy;
            double dz = v.z - vz;
            double dSq = dx * dx + dy * dy + dz * dz;
            if (dSq < minDistSq) {
                minDistSq = dSq;
            }
        }
        if (minDistSq >= REVEAL_RADIUS_SQ) {
            return 0;
        }
        double dist = Math.sqrt(minDistSq);
        double t = MathHelper.clamp(1.0D - (dist / REVEAL_RADIUS), 0.0D, 1.0D);
        double smooth = t * t * (3.0D - 2.0D * t);
        double ripple = 0.86D + 0.14D * Math.sin(dist * 2.4D - time * 0.22D);
        return MathHelper.clamp((int) Math.round(220.0D * smooth * ripple), 0, 225);
    }

    private static void emitDoubleSidedQuad(
            VertexConsumer vc,
            Matrix4f mat,
            MatrixStack.Entry entry,
            float x0, float y0, float z0, int a0,
            float x1, float y1, float z1, int a1,
            float x2, float y2, float z2, int a2,
            float x3, float y3, float z3, int a3,
            float u0, float v0, float u1, float v1,
            float nx, float ny, float nz
    ) {
        int light = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        int ov = OverlayTexture.DEFAULT_UV;

        int r0 = 255; int g0 = 216 + (a0 >> 4); int b0 = 110 + (a0 >> 1);
        int r1 = 255; int g1 = 216 + (a1 >> 4); int b1 = 110 + (a1 >> 1);
        int r2 = 255; int g2 = 216 + (a2 >> 4); int b2 = 110 + (a2 >> 1);
        int r3 = 255; int g3 = 216 + (a3 >> 4); int b3 = 110 + (a3 >> 1);

        vc.vertex(mat, x0, y0, z0).color(r0, g0, b0, a0).texture(u0, v0).overlay(ov).light(light).normal(entry, nx, ny, nz);
        vc.vertex(mat, x1, y1, z1).color(r1, g1, b1, a1).texture(u0, v1).overlay(ov).light(light).normal(entry, nx, ny, nz);
        vc.vertex(mat, x2, y2, z2).color(r2, g2, b2, a2).texture(u1, v1).overlay(ov).light(light).normal(entry, nx, ny, nz);
        vc.vertex(mat, x3, y3, z3).color(r3, g3, b3, a3).texture(u1, v0).overlay(ov).light(light).normal(entry, nx, ny, nz);
    }
}
