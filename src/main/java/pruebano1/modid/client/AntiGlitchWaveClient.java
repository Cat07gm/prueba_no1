package pruebano1.modid.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.AbstractPressurePlateBlock;
import net.minecraft.block.AmethystClusterBlock;
import net.minecraft.block.BambooBlock;
import net.minecraft.block.BedBlock;
import net.minecraft.block.BellBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CactusBlock;
import net.minecraft.block.CakeBlock;
import net.minecraft.block.CandleBlock;
import net.minecraft.block.CandleCakeBlock;
import net.minecraft.block.CarpetBlock;
import net.minecraft.block.ChorusFlowerBlock;
import net.minecraft.block.ChorusPlantBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FlowerPotBlock;
import net.minecraft.block.LadderBlock;
import net.minecraft.block.LanternBlock;
import net.minecraft.block.PistonBlock;
import net.minecraft.block.PistonExtensionBlock;
import net.minecraft.block.PistonHeadBlock;
import net.minecraft.block.PointedDripstoneBlock;
import net.minecraft.block.ScaffoldingBlock;
import net.minecraft.block.SnowBlock;
import net.minecraft.block.TallPlantBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.TurtleEggBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModSounds;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.Prueba_no1Client;
import pruebano1.modid.block.AntiGlitchBlock;
import pruebano1.modid.network.AntiGlitchWavePayload;

import java.util.Arrays;
import java.util.function.Function;

/**
 * Ejecuta en el cliente la onda expansiva glitch de Anti-Lon Terry cada múltiplo de 10 días y en combates:
 * - Renderizado GPU Zero-Remesh: en lugar de mutar bloques en {@link ClientWorld} (lo cual reconstruye
 *   docenas de secciones de chunks y satura el motor de iluminación cada tick), extrae únicamente las caras
 *   expuestas de la superficie mediante un escaneo radial por cubetas O(N) sin asignaciones en heap y dibuja
 *   las texturas animadas del atlas directamente sobre el mundo en un único lote {@link RenderLayer}.
 */
public final class AntiGlitchWaveClient {

    private static final float BAND_WIDTH = 8.0F;
    private static final float BAND_HALF_WIDTH = BAND_WIDTH * 0.5F; // 4.0 bloques
    private static final float SPEED_BLOCKS_PER_TICK = 2.0F;       // 40 bloques/segundo

    private static final int SCAN_HORIZONTAL_RADIUS = 56;
    private static final int SCAN_MIN_Y_OFFSET = -12;
    private static final int SCAN_MAX_Y_OFFSET = 20;
    private static final float HORIZON_MARGIN = 60.0F;

    private static final int ARENA_HORIZONTAL_RADIUS = 74;
    private static final int ARENA_MIN_Y_OFFSET = -18;
    private static final int ARENA_MAX_Y_OFFSET = 28;
    private static final float ARENA_HORIZON_MARGIN = 78.0F;

    private static final int MAX_EXPOSED_CELLS_PER_COLUMN = 10;
    private static final float PREFETCH_PAD = 2.5F;

    private static final int FACE_DOWN = 1;
    private static final int FACE_UP = 1 << 1;
    private static final int FACE_NORTH = 1 << 2;
    private static final int FACE_SOUTH = 1 << 3;
    private static final int FACE_WEST = 1 << 4;
    private static final int FACE_EAST = 1 << 5;

    private static final int MAX_GRID_DIAMETER = ARENA_HORIZONTAL_RADIUS * 2 + 1; // 149
    private static final int MAX_GRID_COLUMNS = MAX_GRID_DIAMETER * MAX_GRID_DIAMETER; // 22,201
    private static final int MAX_BUCKETS = 384; // 0.5 bloques por cubeta -> 192 bloques de rango radial

    private static final Identifier TEX_GLITCH = Identifier.of(Prueba_no1.MOD_ID, "block/anti_glitch_block");
    private static final Identifier TEX_VOID = Identifier.of(Prueba_no1.MOD_ID, "block/anti_corrupted_void");
    private static final Identifier TEX_CORE = Identifier.of(Prueba_no1.MOD_ID, "block/anti_error_core");

    private static final DustParticleEffect CYAN_GLITCH_DUST = new DustParticleEffect(0x00F5FF, 1.15F);
    private static final DustParticleEffect PURPLE_GLITCH_DUST = new DustParticleEffect(0x9D00FF, 1.25F);

    // Buffers reutilizables sin asignaciones para ordenar columnas por cubetas radiales y guardar celdas activas
    private static final int[] COL_WX = new int[MAX_GRID_COLUMNS];
    private static final int[] COL_WZ = new int[MAX_GRID_COLUMNS];
    private static final float[] COL_DIST = new float[MAX_GRID_COLUMNS];
    private static final int[] COL_NEXT = new int[MAX_GRID_COLUMNS];
    private static final int[] BUCKET_HEAD = new int[MAX_BUCKETS];

    private static int activeCapacity = 16384;
    private static long[] activePackedPos = new long[activeCapacity];
    private static float[] activeDist = new float[activeCapacity];
    private static short[] activeMeta = new short[activeCapacity];
    private static int activeCount = 0;

    private static AntiGlitchWavePayload pendingWave = null;
    private static ActiveWave activeWave = null;

    private static final class ActiveWave {
        final ClientWorld world;
        final RegistryKey<World> dimensionKey;
        final double spawnX;
        final double spawnZ;
        final float minBucketDist;
        final float endRadius;
        final int scanOriginY;
        final int minYOffset;
        final int maxYOffset;
        final int seed;
        final int maxBucketUsed;
        int currentBucket = 0;
        float prevRadius;
        float currentRadius;
        boolean impactedPlayer = false;

        ActiveWave(
                ClientWorld world,
                double spawnX,
                double spawnZ,
                float minBucketDist,
                float startRadius,
                float endRadius,
                int scanOriginY,
                int minYOffset,
                int maxYOffset,
                int seed,
                int maxBucketUsed
        ) {
            this.world = world;
            this.dimensionKey = world.getRegistryKey();
            this.spawnX = spawnX;
            this.spawnZ = spawnZ;
            this.minBucketDist = minBucketDist;
            this.prevRadius = startRadius;
            this.currentRadius = startRadius;
            this.endRadius = endRadius;
            this.scanOriginY = scanOriginY;
            this.minYOffset = minYOffset;
            this.maxYOffset = maxYOffset;
            this.seed = seed;
            this.maxBucketUsed = maxBucketUsed;
        }
    }

    private AntiGlitchWaveClient() {
    }

    public static void queueWave(AntiGlitchWavePayload payload) {
        pendingWave = payload;
    }

    public static void reset(MinecraftClient client) {
        pendingWave = null;
        clearActiveWave();
    }

    private static void clearActiveWave() {
        activeWave = null;
        activeCount = 0;
    }

    public static void tick(MinecraftClient client) {
        if (client == null || client.world == null || client.player == null) {
            pendingWave = null;
            clearActiveWave();
            return;
        }
        if (client.isPaused()) {
            return;
        }

        if (activeWave != null && (activeWave.world != client.world
                || !activeWave.dimensionKey.equals(client.world.getRegistryKey()))) {
            clearActiveWave();
        }

        boolean blocked = !client.player.isAlive()
                || client.currentScreen instanceof DeathScreen
                || Prueba_no1Client.isInAnyBossCinematic()
                || PlayerDeathKoOverlay.isActive();

        if (!blocked && pendingWave != null) {
            AntiGlitchWavePayload wave = pendingWave;
            pendingWave = null;
            startWave(client, wave);
        }

        if (activeWave != null) {
            stepActiveWave(client, activeWave);
        }
    }

    private static void startWave(MinecraftClient client, AntiGlitchWavePayload payload) {
        clearActiveWave();
        if (client.world == null || client.player == null) {
            return;
        }
        if (client.world.getRegistryKey() != World.OVERWORLD && !payload.immediate()) {
            return;
        }

        double px = client.player.getX();
        double pz = client.player.getZ();
        double playerDist = Math.hypot(px - payload.spawnX(), pz - payload.spawnZ());
        boolean arenaMode = payload.immediate();
        float margin = arenaMode ? ARENA_HORIZON_MARGIN : HORIZON_MARGIN;
        int horizRadius = arenaMode ? ARENA_HORIZONTAL_RADIUS : SCAN_HORIZONTAL_RADIUS;
        int minYOff = arenaMode ? ARENA_MIN_Y_OFFSET : SCAN_MIN_Y_OFFSET;
        int maxYOff = arenaMode ? ARENA_MAX_Y_OFFSET : SCAN_MAX_Y_OFFSET;

        float startRadius = Math.max(0.0F, (float) (playerDist - margin));
        float endRadius = (float) (playerDist + margin + BAND_WIDTH);
        float minBucketDist = Math.max(0.0F, startRadius - PREFETCH_PAD);
        int seed = Long.hashCode(payload.day()) ^ (int) client.world.getTime();

        Arrays.fill(BUCKET_HEAD, -1);
        int originX = client.player.getBlockX();
        int originZ = client.player.getBlockZ();
        int rSq = horizRadius * horizRadius;
        int count = 0;
        int maxBucket = 0;

        for (int dx = -horizRadius; dx <= horizRadius; dx++) {
            int dxSq = dx * dx;
            for (int dz = -horizRadius; dz <= horizRadius; dz++) {
                if (dxSq + dz * dz > rSq) {
                    continue;
                }
                int wx = originX + dx;
                int wz = originZ + dz;
                float dist = (float) Math.hypot((wx + 0.5D) - payload.spawnX(), (wz + 0.5D) - payload.spawnZ());
                int bucket = MathHelper.clamp((int) Math.floor((dist - minBucketDist) * 2.0F), 0, MAX_BUCKETS - 1);
                COL_WX[count] = wx;
                COL_WZ[count] = wz;
                COL_DIST[count] = dist;
                COL_NEXT[count] = BUCKET_HEAD[bucket];
                BUCKET_HEAD[bucket] = count;
                if (bucket > maxBucket) {
                    maxBucket = bucket;
                }
                count++;
            }
        }

        activeWave = new ActiveWave(
                client.world,
                payload.spawnX(),
                payload.spawnZ(),
                minBucketDist,
                startRadius,
                endRadius,
                client.player.getBlockY(),
                minYOff,
                maxYOff,
                seed,
                maxBucket
        );

        if (client.getSoundManager() != null) {
            client.getSoundManager().play(PositionedSoundInstance.master(ModSounds.ANTI_GLITCH_WAVE, 1.0F, 0.85F));
        }
    }

    private static void stepActiveWave(MinecraftClient client, ActiveWave wave) {
        ClientWorld world = wave.world;
        PlayerEntity player = client.player;
        if (world == null || player == null) {
            clearActiveWave();
            return;
        }

        wave.prevRadius = wave.currentRadius;
        wave.currentRadius += SPEED_BLOCKS_PER_TICK;

        float scanOuter = wave.currentRadius + BAND_HALF_WIDTH + PREFETCH_PAD;
        float cullInner = wave.currentRadius - BAND_HALF_WIDTH - PREFETCH_PAD;

        // 1. Compactar celdas que ya salieron por detrás de la franja de 8 bloques en O(activeCount)
        int writeIdx = 0;
        for (int i = 0; i < activeCount; i++) {
            if (activeDist[i] >= cullInner) {
                if (writeIdx != i) {
                    activePackedPos[writeIdx] = activePackedPos[i];
                    activeDist[writeIdx] = activeDist[i];
                    activeMeta[writeIdx] = activeMeta[i];
                }
                writeIdx++;
            }
        }
        activeCount = writeIdx;

        // 2. Extraer superficies visibles de las nuevas cubetas radiales mediante acceso directo a ChunkSection
        int targetBucket = Math.min(wave.maxBucketUsed,
                Math.max(0, (int) Math.ceil((scanOuter - wave.minBucketDist) * 2.0F)));

        int minY = Math.max(world.getBottomY(), wave.scanOriginY + wave.minYOffset);
        int maxY = Math.min(world.getTopYInclusive(), wave.scanOriginY + wave.maxYOffset);
        int minSecIdx = MathHelper.clamp(world.getSectionIndex(minY), 0, world.countVerticalSections() - 1);
        int maxSecIdx = MathHelper.clamp(world.getSectionIndex(maxY), 0, world.countVerticalSections() - 1);

        Box playerFeetSafeBox = player.getBoundingBox().expand(0.18D, 0.06D, 0.18D);
        BlockPos.Mutable mPos = new BlockPos.Mutable();
        BlockPos.Mutable neighborPos = new BlockPos.Mutable();
        double playerX = player.getX();
        double playerZ = player.getZ();
        int particleBudget = 8;

        while (wave.currentBucket <= targetBucket) {
            int colIdx = BUCKET_HEAD[wave.currentBucket];
            wave.currentBucket++;

            while (colIdx != -1) {
                int wx = COL_WX[colIdx];
                int wz = COL_WZ[colIdx];
                float colDist = COL_DIST[colIdx];
                colIdx = COL_NEXT[colIdx];

                if (colDist < cullInner) {
                    continue;
                }
                WorldChunk chunk = world.getChunkManager().getWorldChunk(wx >> 4, wz >> 4);
                if (chunk == null) {
                    continue;
                }

                ChunkSection[] sections = chunk.getSectionArray();
                int localX = wx & 15;
                int localZ = wz & 15;
                int exposedInColumn = 0;
                boolean spawnedParticleInCol = false;

                for (int secIdx = maxSecIdx; secIdx >= minSecIdx && exposedInColumn < MAX_EXPOSED_CELLS_PER_COLUMN; secIdx--) {
                    ChunkSection section = sections[secIdx];
                    if (section == null || section.isEmpty()) {
                        continue;
                    }
                    int secBaseY = world.sectionIndexToCoord(secIdx) << 4;
                    int yStart = Math.min(maxY, secBaseY + 15);
                    int yEnd = Math.max(minY, secBaseY);

                    for (int y = yStart; y >= yEnd && exposedInColumn < MAX_EXPOSED_CELLS_PER_COLUMN; y--) {
                        BlockState state = section.getBlockState(localX, y & 15, localZ);
                        mPos.set(wx, y, wz);
                        if (!isTransformableBlock(world, mPos, state, playerFeetSafeBox)) {
                            continue;
                        }

                        int faceMask = computeExposedFaceMask(world, chunk, sections, wx, y, wz, localX, localZ, neighborPos);
                        if (faceMask == 0) {
                            continue;
                        }

                        int variant = chooseAntiGlitchVariant(wx, y, wz, wave.seed);
                        pushActiveCell(BlockPos.asLong(wx, y, wz), colDist, (short) (faceMask | (variant << 6)));
                        exposedInColumn++;

                        if (!spawnedParticleInCol && (faceMask & FACE_UP) != 0) {
                            spawnedParticleInCol = true;
                            if (particleBudget > 0 && (((wx * 73 + wz * 31) & 31) == 0)) {
                                double dpx = (wx + 0.5D) - playerX;
                                double dpz = (wz + 0.5D) - playerZ;
                                if (dpx * dpx + dpz * dpz <= 28.0D * 28.0D) {
                                    DustParticleEffect dust = (((wx + wz) & 1) == 0) ? CYAN_GLITCH_DUST : PURPLE_GLITCH_DUST;
                                    world.addParticle(dust, wx + 0.5D, y + 1.15D, wz + 0.5D, 0.0D, 0.05D, 0.0D);
                                    particleBudget--;
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Efecto visual de borde HUD y sonido de impacto al cruzar al jugador
        double playerDist = Math.hypot(player.getX() - wave.spawnX, player.getZ() - wave.spawnZ);
        double distFromBandCenter = Math.abs(playerDist - wave.currentRadius);
        if (distFromBandCenter <= 14.0D) {
            float glow = (float) (1.0D - (distFromBandCenter / 14.0D));
            AntiGlitchHudOverlay.setProximityGlow(glow);
        }
        if (!wave.impactedPlayer && distFromBandCenter <= BAND_HALF_WIDTH + 1.5D) {
            wave.impactedPlayer = true;
            AntiGlitchHudOverlay.trigger(40, wave.seed ^ 0x1A2B3C);
            if (client.getSoundManager() != null) {
                client.getSoundManager().play(PositionedSoundInstance.master(ModSounds.ANTI_GLITCH_IMPACT, 1.0F, 0.88F));
            }
        }

        // 4. Finalizar cuando ya rebasó el borde exterior del entorno y se vació la lista
        if (wave.currentRadius > wave.endRadius && activeCount == 0) {
            clearActiveWave();
        }
    }

    public static void render(WorldRenderContext context) {
        ActiveWave wave = activeWave;
        if (wave == null || activeCount <= 0 || context.world() == null) {
            return;
        }
        if (context.world() != wave.world || !wave.dimensionKey.equals(context.world().getRegistryKey())) {
            return;
        }
        VertexConsumerProvider consumers = context.consumers();
        if (consumers == null) {
            return;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        Function<Identifier, Sprite> atlas = client.getSpriteAtlas(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE);
        Sprite spriteGlitch = atlas.apply(TEX_GLITCH);
        Sprite spriteVoid = atlas.apply(TEX_VOID);
        Sprite spriteCore = atlas.apply(TEX_CORE);

        float tickDelta = context.tickCounter().getTickDelta(false);
        float renderRadius = MathHelper.lerp(tickDelta, wave.prevRadius, wave.currentRadius);
        float minBand = renderRadius - BAND_HALF_WIDTH;
        float maxBand = renderRadius + BAND_HALF_WIDTH;

        Camera camera = context.camera();
        Vec3d camPos = camera.getPos();
        float camX = (float) camPos.x;
        float camY = (float) camPos.y;
        float camZ = (float) camPos.z;
        Vector3f forward = camera.getHorizontalPlane();
        float fwdX = forward.x;
        float fwdY = forward.y;
        float fwdZ = forward.z;

        MatrixStack matrices = context.matrixStack();
        if (matrices == null) {
            matrices = new MatrixStack();
        }

        RenderLayer layer = RenderLayer.getEntityCutout(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE);
        VertexConsumer vc = consumers.getBuffer(layer);

        matrices.push();
        matrices.translate(-camPos.x, -camPos.y, -camPos.z);
        MatrixStack.Entry entry = matrices.peek();
        Matrix4f mat = entry.getPositionMatrix();

        int light = LightmapTextureManager.MAX_LIGHT_COORDINATE;
        int overlay = OverlayTexture.DEFAULT_UV;

        float uMin0 = spriteGlitch.getMinU(), uMax0 = spriteGlitch.getMaxU();
        float vMin0 = spriteGlitch.getMinV(), vMax0 = spriteGlitch.getMaxV();
        float uMin1 = spriteVoid.getMinU(), uMax1 = spriteVoid.getMaxU();
        float vMin1 = spriteVoid.getMinV(), vMax1 = spriteVoid.getMaxV();
        float uMin2 = spriteCore.getMinU(), uMax2 = spriteCore.getMaxU();
        float vMin2 = spriteCore.getMinV(), vMax2 = spriteCore.getMaxV();

        for (int i = 0; i < activeCount; i++) {
            float d = activeDist[i];
            if (d < minBand || d > maxBand) {
                continue;
            }

            long packed = activePackedPos[i];
            int bx = BlockPos.unpackLongX(packed);
            int by = BlockPos.unpackLongY(packed);
            int bz = BlockPos.unpackLongZ(packed);

            float dx = (bx + 0.5F) - camX;
            float dy = (by + 0.5F) - camY;
            float dz = (bz + 0.5F) - camZ;
            float distSq = dx * dx + dy * dy + dz * dz;
            if (distSq > 25.0F) {
                float distToCam = MathHelper.sqrt(distSq);
                if (dx * fwdX + dy * fwdY + dz * fwdZ < -0.35F * distToCam) {
                    continue;
                }
            }

            int meta = activeMeta[i] & 0xFFFF;
            int variant = (meta >> 6) & 3;
            float u0;
            float u1;
            float v0;
            float v1;
            if (variant == 0) {
                u0 = uMin0;
                u1 = uMax0;
                v0 = vMin0;
                v1 = vMax0;
            } else if (variant == 1) {
                u0 = uMin1;
                u1 = uMax1;
                v0 = vMin1;
                v1 = vMax1;
            } else {
                u0 = uMin2;
                u1 = uMax2;
                v0 = vMin2;
                v1 = vMax2;
            }

            float eps = 0.0022F + distSq * 0.0000025F;
            float x0 = bx - eps;
            float y0 = by - eps;
            float z0 = bz - eps;
            float x1 = bx + 1.0F + eps;
            float y1 = by + 1.0F + eps;
            float z1 = bz + 1.0F + eps;

            if ((meta & FACE_UP) != 0 && camY > by + 0.96F) {
                emitFace(vc, mat, entry, light, overlay,
                        x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0,
                        u0, v0, u1, v1, 0.0F, 1.0F, 0.0F);
            }
            if ((meta & FACE_DOWN) != 0 && camY < by + 0.04F) {
                emitFace(vc, mat, entry, light, overlay,
                        x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1,
                        u0, v0, u1, v1, 0.0F, -1.0F, 0.0F);
            }
            if ((meta & FACE_SOUTH) != 0 && camZ > bz + 0.96F) {
                emitFace(vc, mat, entry, light, overlay,
                        x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1,
                        u0, v0, u1, v1, 0.0F, 0.0F, 1.0F);
            }
            if ((meta & FACE_NORTH) != 0 && camZ < bz + 0.04F) {
                emitFace(vc, mat, entry, light, overlay,
                        x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0,
                        u0, v0, u1, v1, 0.0F, 0.0F, -1.0F);
            }
            if ((meta & FACE_WEST) != 0 && camX < bx + 0.04F) {
                emitFace(vc, mat, entry, light, overlay,
                        x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0,
                        u0, v0, u1, v1, -1.0F, 0.0F, 0.0F);
            }
            if ((meta & FACE_EAST) != 0 && camX > bx + 0.96F) {
                emitFace(vc, mat, entry, light, overlay,
                        x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1,
                        u0, v0, u1, v1, 1.0F, 0.0F, 0.0F);
            }
        }

        matrices.pop();

        if (consumers instanceof VertexConsumerProvider.Immediate immediate) {
            immediate.draw(layer);
        }
    }

    private static void emitFace(
            VertexConsumer vc,
            Matrix4f mat,
            MatrixStack.Entry entry,
            int light,
            int overlay,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float x4, float y4, float z4,
            float u0, float v0, float u1, float v1,
            float nx, float ny, float nz
    ) {
        vc.vertex(mat, x1, y1, z1).color(255, 255, 255, 255).texture(u0, v0).overlay(overlay).light(light).normal(entry, nx, ny, nz);
        vc.vertex(mat, x2, y2, z2).color(255, 255, 255, 255).texture(u0, v1).overlay(overlay).light(light).normal(entry, nx, ny, nz);
        vc.vertex(mat, x3, y3, z3).color(255, 255, 255, 255).texture(u1, v1).overlay(overlay).light(light).normal(entry, nx, ny, nz);
        vc.vertex(mat, x4, y4, z4).color(255, 255, 255, 255).texture(u1, v0).overlay(overlay).light(light).normal(entry, nx, ny, nz);
    }

    private static void pushActiveCell(long packedPos, float dist, short meta) {
        if (activeCount >= activeCapacity) {
            int nextCap = activeCapacity * 2;
            activePackedPos = Arrays.copyOf(activePackedPos, nextCap);
            activeDist = Arrays.copyOf(activeDist, nextCap);
            activeMeta = Arrays.copyOf(activeMeta, nextCap);
            activeCapacity = nextCap;
        }
        activePackedPos[activeCount] = packedPos;
        activeDist[activeCount] = dist;
        activeMeta[activeCount] = meta;
        activeCount++;
    }

    private static int chooseAntiGlitchVariant(int x, int y, int z, int seed) {
        int h = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ seed;
        int cluster = ((Math.floorDiv(x, 2) * 374761393) ^ (Math.floorDiv(z, 2) * 668265263) ^ seed);
        int roll = Math.floorMod((h & 0x7FFFFFFF) + (cluster & 3), 100);
        if (roll < 52) {
            return 0; // ANTI_GLITCH_BLOCK
        }
        if (roll < 82) {
            return 1; // ANTI_CORRUPTED_VOID
        }
        return 2; // ANTI_ERROR_CORE
    }

    private static boolean isTransformableBlock(
            ClientWorld world,
            BlockPos pos,
            BlockState state,
            Box playerFeetSafeBox
    ) {
        if (state.isAir() || !state.getFluidState().isEmpty()) {
            return false;
        }
        if (state.hasBlockEntity()) {
            return false;
        }
        if (state.getHardness(world, pos) < 0.0F) {
            return false;
        }
        Block block = state.getBlock();
        if (block instanceof AntiGlitchBlock || isProtectedFragileOrMultiBlock(block)) {
            return false;
        }
        if (state.getCollisionShape(world, pos).isEmpty()) {
            return false;
        }
        if (!state.isFullCube(world, pos) && playerFeetSafeBox.intersects(
                pos.getX(), pos.getY(), pos.getZ(),
                pos.getX() + 1.0D, pos.getY() + 1.0D, pos.getZ() + 1.0D)) {
            return false;
        }
        return true;
    }

    private static boolean isProtectedFragileOrMultiBlock(Block block) {
        return block instanceof DoorBlock
                || block instanceof TrapdoorBlock
                || block instanceof BedBlock
                || block instanceof TallPlantBlock
                || block instanceof PistonBlock
                || block instanceof PistonHeadBlock
                || block instanceof PistonExtensionBlock
                || block instanceof LadderBlock
                || block instanceof CarpetBlock
                || block instanceof SnowBlock
                || block instanceof AbstractPressurePlateBlock
                || block instanceof CakeBlock
                || block instanceof CandleBlock
                || block instanceof CandleCakeBlock
                || block instanceof LanternBlock
                || block instanceof BellBlock
                || block instanceof FlowerPotBlock
                || block instanceof TurtleEggBlock
                || block instanceof PointedDripstoneBlock
                || block instanceof AmethystClusterBlock
                || block instanceof CactusBlock
                || block instanceof BambooBlock
                || block instanceof ScaffoldingBlock
                || block instanceof ChorusPlantBlock
                || block instanceof ChorusFlowerBlock
                || block == ModBlocks.ANTI_FORCE_FIELD
                || block == ModBlocks.FOREST_WALL_NOTICE
                || block == ModBlocks.FOREST_GROUND_NOTICE
                || block == ModBlocks.SOCCER_BALL_BLOCK
                || block == ModBlocks.PODCAST_CASSETTE
                || block == ModBlocks.PODCAST_MICROPHONE;
    }

    private static int computeExposedFaceMask(
            ClientWorld world,
            WorldChunk chunk,
            ChunkSection[] sections,
            int wx,
            int y,
            int wz,
            int localX,
            int localZ,
            BlockPos.Mutable neighborPos
    ) {
        int mask = 0;
        if (!isNeighborOpaqueFast(world, chunk, sections, wx, y - 1, wz, localX, localZ, neighborPos)) mask |= FACE_DOWN;
        if (!isNeighborOpaqueFast(world, chunk, sections, wx, y + 1, wz, localX, localZ, neighborPos)) mask |= FACE_UP;
        if (!isNeighborOpaqueFast(world, chunk, sections, wx, y, wz - 1, localX, localZ - 1, neighborPos)) mask |= FACE_NORTH;
        if (!isNeighborOpaqueFast(world, chunk, sections, wx, y, wz + 1, localX, localZ + 1, neighborPos)) mask |= FACE_SOUTH;
        if (!isNeighborOpaqueFast(world, chunk, sections, wx - 1, y, wz, localX - 1, localZ, neighborPos)) mask |= FACE_WEST;
        if (!isNeighborOpaqueFast(world, chunk, sections, wx + 1, y, wz, localX + 1, localZ, neighborPos)) mask |= FACE_EAST;
        return mask;
    }

    private static boolean isNeighborOpaqueFast(
            ClientWorld world,
            WorldChunk chunk,
            ChunkSection[] sections,
            int nx,
            int ny,
            int nz,
            int nLocalX,
            int nLocalZ,
            BlockPos.Mutable neighborPos
    ) {
        if (ny < world.getBottomY() || ny > world.getTopYInclusive()) {
            return false;
        }
        if ((nLocalX & ~15) == 0 && (nLocalZ & ~15) == 0) {
            int secIdx = world.getSectionIndex(ny);
            if (secIdx >= 0 && secIdx < sections.length) {
                ChunkSection sec = sections[secIdx];
                if (sec == null || sec.isEmpty()) {
                    return false;
                }
                return sec.getBlockState(nLocalX, ny & 15, nLocalZ).isOpaqueFullCube();
            }
        }
        return world.getBlockState(neighborPos.set(nx, ny, nz)).isOpaqueFullCube();
    }
}
