package pruebano1.modid.client;

import net.minecraft.block.BlockState;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.joml.Matrix4f;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.block.VillageLightPoleTopBlock;
import pruebano1.modid.block.VillagePoleTopBlockEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Renderizador liviano de cables aéreos entre postes decorativos de aldea.
 * Alinea las dos líneas paralelas a los aisladores transversales y reconstruye la geometría
 * automáticamente cuando el chunk destino termina de cargarse con su altura y orientación reales.
 */
public class VillagePoleCableRenderer implements BlockEntityRenderer<VillagePoleTopBlockEntity> {

    private static final Identifier CABLE_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID, "textures/block/village_cable.png");
    private static final RenderLayer CABLE_LAYER = RenderLayer.getEntityCutoutNoCull(CABLE_TEXTURE);
    private static final int SEGMENTS = 6;
    private static final float HALF_THICKNESS = 0.024F;
    private static final float INSULATOR_Y = 0.8875F;
    private static final float INSULATOR_OFFSET = 0.375F;

    private final Map<VillagePoleTopBlockEntity, CachedPoleCables> cache = new WeakHashMap<>();

    public VillagePoleCableRenderer(BlockEntityRendererFactory.Context context) {
    }

    @Override
    public boolean rendersOutsideBoundingBox(VillagePoleTopBlockEntity entity) {
        return true;
    }

    @Override
    public int getRenderDistance() {
        return 72;
    }

    @Override
    public void render(VillagePoleTopBlockEntity entity, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertexConsumers, int light, int overlay) {
        World world = entity.getWorld();
        if (world == null) {
            return;
        }
        List<BlockPos> rawTargets = entity.getConnectedTargets();
        if (rawTargets.isEmpty()) {
            this.cache.remove(entity);
            return;
        }

        BlockState selfState = entity.getCachedState();
        Direction selfFacing = selfState.contains(VillageLightPoleTopBlock.FACING)
                ? selfState.get(VillageLightPoleTopBlock.FACING)
                : Direction.NORTH;

        CachedPoleCables cached = this.cache.get(entity);
        int version = entity.getRenderVersion();
        long now = world.getTime();

        if (cached == null
                || cached.version != version
                || cached.selfFacing != selfFacing
                || !cached.originPos.equals(entity.getPos())) {
            cached = buildCache(world, entity.getPos(), selfFacing, version, rawTargets, now);
            this.cache.put(entity, cached);
        }

        if (cached.spans.length == 0) {
            return;
        }

        VertexConsumer vc = vertexConsumers.getBuffer(CABLE_LAYER);
        MatrixStack.Entry entry = matrices.peek();
        Matrix4f mat = entry.getPositionMatrix();

        for (CableSpan span : cached.spans) {
            long interval = span.valid ? 40L : 15L;
            if (Math.abs(now - span.lastCheckedTick) >= interval) {
                span.refreshValidationAndLight(world, entity.getPos(), selfFacing, now);
            }
            if (!span.valid || span.wireAQuads == null || span.wireBQuads == null) {
                continue;
            }
            int spanLight = span.cachedLight;
            emitRibbonMesh(vc, mat, entry, span.wireAQuads, span.sideNx, span.sideNz, spanLight);
            emitRibbonMesh(vc, mat, entry, span.wireBQuads, span.sideNx, span.sideNz, spanLight);
        }
    }

    private static void emitRibbonMesh(VertexConsumer vc, Matrix4f mat, MatrixStack.Entry entry,
                                       float[] quads, float sideNx, float sideNz, int light) {
        int quadsCount = quads.length / 12;
        for (int q = 0; q < quadsCount; q++) {
            int base = q * 12;
            boolean isVerticalRibbon = (q & 1) == 1;
            float nx = isVerticalRibbon ? sideNx : 0.0F;
            float ny = isVerticalRibbon ? 0.0F : 1.0F;
            float nz = isVerticalRibbon ? sideNz : 0.0F;

            vc.vertex(mat, quads[base], quads[base + 1], quads[base + 2])
                    .color(255, 255, 255, 255).texture(0.0F, 0.0F)
                    .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
            vc.vertex(mat, quads[base + 3], quads[base + 4], quads[base + 5])
                    .color(255, 255, 255, 255).texture(0.0F, 1.0F)
                    .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
            vc.vertex(mat, quads[base + 6], quads[base + 7], quads[base + 8])
                    .color(255, 255, 255, 255).texture(1.0F, 1.0F)
                    .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
            vc.vertex(mat, quads[base + 9], quads[base + 10], quads[base + 11])
                    .color(255, 255, 255, 255).texture(1.0F, 0.0F)
                    .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
        }
    }

    private static CachedPoleCables buildCache(World world, BlockPos originPos, Direction selfFacing,
                                               int version, List<BlockPos> rawTargets, long now) {
        List<CableSpan> spans = new ArrayList<>(rawTargets.size());
        for (BlockPos rawTarget : rawTargets) {
            if (rawTarget == null || rawTarget.equals(originPos)) {
                continue;
            }
            if (originPos.getSquaredDistance(rawTarget) > 40.0D * 40.0D) {
                continue;
            }
            BlockPos resolvedTarget = resolvePoleTopNear(world, rawTarget);
            if (resolvedTarget != null) {
                BlockState targetState = world.getBlockState(resolvedTarget);
                Direction targetFacing = targetState.contains(VillageLightPoleTopBlock.FACING)
                        ? targetState.get(VillageLightPoleTopBlock.FACING)
                        : Direction.NORTH;
                CableSpan span = new CableSpan(rawTarget, resolvedTarget, targetFacing, true, now);
                span.rebuildGeometry(world, originPos, selfFacing, resolvedTarget, targetFacing);
                spans.add(span);
            } else {
                spans.add(new CableSpan(rawTarget, null, Direction.NORTH, false, now));
            }
        }
        return new CachedPoleCables(version, originPos.toImmutable(), selfFacing, spans.toArray(new CableSpan[0]));
    }

    private static float[] buildWireQuads(float x0, float y0, float z0, float x1, float y1, float z1,
                                        float sideX, float sideZ) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float dz = z1 - z0;
        float totalLen = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);
        float sag = MathHelper.clamp(totalLen * 0.038F, 0.14F, 0.58F);

        float hx = sideX * HALF_THICKNESS;
        float hz = sideZ * HALF_THICKNESS;
        float vy = HALF_THICKNESS;

        float[] quads = new float[SEGMENTS * 24];
        int ptr = 0;

        float prevX = x0;
        float prevY = y0;
        float prevZ = z0;
        for (int i = 1; i <= SEGMENTS; i++) {
            float t = (float) i / (float) SEGMENTS;
            float curX = x0 + dx * t;
            float curY = y0 + dy * t - (4.0F * sag * t * (1.0F - t));
            float curZ = z0 + dz * t;

            ptr = putQuad(quads, ptr,
                    prevX - hx, prevY, prevZ - hz,
                    curX - hx, curY, curZ - hz,
                    curX + hx, curY, curZ + hz,
                    prevX + hx, prevY, prevZ + hz);
            ptr = putQuad(quads, ptr,
                    prevX, prevY - vy, prevZ,
                    curX, curY - vy, curZ,
                    curX, curY + vy, curZ,
                    prevX, prevY + vy, prevZ);

            prevX = curX;
            prevY = curY;
            prevZ = curZ;
        }
        return quads;
    }

    private static int putQuad(float[] out, int ptr,
                               float x0, float y0, float z0,
                               float x1, float y1, float z1,
                               float x2, float y2, float z2,
                               float x3, float y3, float z3) {
        out[ptr++] = x0; out[ptr++] = y0; out[ptr++] = z0;
        out[ptr++] = x1; out[ptr++] = y1; out[ptr++] = z1;
        out[ptr++] = x2; out[ptr++] = y2; out[ptr++] = z2;
        out[ptr++] = x3; out[ptr++] = y3; out[ptr++] = z3;
        return ptr;
    }

    private static float distSq(float x0, float z0, float x1, float z1) {
        float dx = x1 - x0;
        float dz = z1 - z0;
        return dx * dx + dz * dz;
    }

    private static BlockPos resolvePoleTopNear(World world, BlockPos expected) {
        if (!world.isChunkLoaded(expected)) {
            return null;
        }
        if (world.getBlockState(expected).isOf(ModBlocks.VILLAGE_LIGHT_POLE_TOP)) {
            return expected;
        }
        BlockPos.Mutable m = expected.mutableCopy();
        for (int dy = 1; dy <= 10; dy++) {
            m.set(expected.getX(), expected.getY() + dy, expected.getZ());
            if (world.getBlockState(m).isOf(ModBlocks.VILLAGE_LIGHT_POLE_TOP)) {
                return m.toImmutable();
            }
            m.set(expected.getX(), expected.getY() - dy, expected.getZ());
            if (world.getBlockState(m).isOf(ModBlocks.VILLAGE_LIGHT_POLE_TOP)) {
                return m.toImmutable();
            }
        }
        return null;
    }

    private static int computeLightmap(World world, BlockPos pos) {
        if (!world.isChunkLoaded(pos)) {
            return LightmapTextureManager.pack(0, 15);
        }
        return WorldRenderer.getLightmapCoordinates(world, pos);
    }

    private static final class CachedPoleCables {
        final int version;
        final BlockPos originPos;
        final Direction selfFacing;
        final CableSpan[] spans;

        CachedPoleCables(int version, BlockPos originPos, Direction selfFacing, CableSpan[] spans) {
            this.version = version;
            this.originPos = originPos;
            this.selfFacing = selfFacing;
            this.spans = spans;
        }
    }

    private static final class CableSpan {
        final BlockPos storedTarget;
        BlockPos resolvedTarget;
        Direction targetFacing;
        float[] wireAQuads;
        float[] wireBQuads;
        float sideNx;
        float sideNz;
        BlockPos midpointPos;
        boolean valid;
        int cachedLight;
        long lastCheckedTick;

        CableSpan(BlockPos storedTarget, BlockPos resolvedTarget, Direction targetFacing,
                  boolean valid, long lastCheckedTick) {
            this.storedTarget = storedTarget;
            this.resolvedTarget = resolvedTarget;
            this.targetFacing = targetFacing;
            this.valid = valid;
            this.lastCheckedTick = lastCheckedTick;
        }

        void rebuildGeometry(World world, BlockPos originPos, Direction selfFacing,
                             BlockPos targetPos, Direction curTargetFacing) {
            boolean selfZAxis = selfFacing == Direction.NORTH || selfFacing == Direction.SOUTH;
            float ax1 = 0.5F + (selfZAxis ? 0.0F : -INSULATOR_OFFSET);
            float az1 = 0.5F + (selfZAxis ? -INSULATOR_OFFSET : 0.0F);
            float ax2 = 0.5F + (selfZAxis ? 0.0F : INSULATOR_OFFSET);
            float az2 = 0.5F + (selfZAxis ? INSULATOR_OFFSET : 0.0F);

            float relX = targetPos.getX() - originPos.getX();
            float relY = targetPos.getY() - originPos.getY();
            float relZ = targetPos.getZ() - originPos.getZ();

            boolean targetZAxis = curTargetFacing == Direction.NORTH || curTargetFacing == Direction.SOUTH;
            float bx1 = relX + 0.5F + (targetZAxis ? 0.0F : -INSULATOR_OFFSET);
            float bz1 = relZ + 0.5F + (targetZAxis ? -INSULATOR_OFFSET : 0.0F);
            float bx2 = relX + 0.5F + (targetZAxis ? 0.0F : INSULATOR_OFFSET);
            float bz2 = relZ + 0.5F + (targetZAxis ? INSULATOR_OFFSET : 0.0F);

            float directCost = distSq(ax1, az1, bx1, bz1) + distSq(ax2, az2, bx2, bz2);
            float crossCost = distSq(ax1, az1, bx2, bz2) + distSq(ax2, az2, bx1, bz1);
            boolean swapTarget = crossCost < directCost;

            float endAx = swapTarget ? bx2 : bx1;
            float endAz = swapTarget ? bz2 : bz1;
            float endBx = swapTarget ? bx1 : bx2;
            float endBz = swapTarget ? bz1 : bz2;
            float targetY = relY + INSULATOR_Y;

            float horizLen = MathHelper.sqrt(relX * relX + relZ * relZ);
            this.sideNx = horizLen > 1.0E-4F ? (-relZ / horizLen) : 1.0F;
            this.sideNz = horizLen > 1.0E-4F ? (relX / horizLen) : 0.0F;

            this.wireAQuads = buildWireQuads(ax1, INSULATOR_Y, az1, endAx, targetY, endAz, this.sideNx, this.sideNz);
            this.wireBQuads = buildWireQuads(ax2, INSULATOR_Y, az2, endBx, targetY, endBz, this.sideNx, this.sideNz);
            this.resolvedTarget = targetPos;
            this.targetFacing = curTargetFacing;
            this.midpointPos = new BlockPos(
                    (originPos.getX() + targetPos.getX()) >> 1,
                    ((originPos.getY() + targetPos.getY()) >> 1) + 1,
                    (originPos.getZ() + targetPos.getZ()) >> 1
            );
            this.cachedLight = computeLightmap(world, this.midpointPos);
        }

        void refreshValidationAndLight(World world, BlockPos originPos, Direction selfFacing, long now) {
            this.lastCheckedTick = now;
            if (!world.isChunkLoaded(this.storedTarget)) {
                this.valid = false;
                return;
            }
            BlockPos current = resolvePoleTopNear(world, this.storedTarget);
            if (current == null) {
                this.valid = false;
                return;
            }
            BlockState targetState = world.getBlockState(current);
            Direction curTargetFacing = targetState.contains(VillageLightPoleTopBlock.FACING)
                    ? targetState.get(VillageLightPoleTopBlock.FACING)
                    : Direction.NORTH;
            this.valid = true;
            if (!current.equals(this.resolvedTarget) || curTargetFacing != this.targetFacing || this.wireAQuads == null) {
                rebuildGeometry(world, originPos, selfFacing, current, curTargetFacing);
            } else {
                this.cachedLight = computeLightmap(world, this.midpointPos);
            }
        }
    }
}
