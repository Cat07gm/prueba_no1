package pruebano1.modid.client;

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
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModSounds;
import pruebano1.modid.Prueba_no1Client;
import pruebano1.modid.block.AntiGlitchBlock;
import pruebano1.modid.network.AntiGlitchWavePayload;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;

/**
 * Ejecuta en el cliente la onda expansiva glitch de Anti-Lon Terry cada múltiplo de 10 días:
 * una franja circular de 8 bloques de ancho originada desde la dirección del Spawn que convierte
 * temporalmente los bloques sólidos y construcciones del entorno en variantes de Anti-Lon Terry,
 * disparando sonido y glitch en bordes de pantalla y restaurando absolutamente todo al avanzar.
 */
public final class AntiGlitchWaveClient {

    private static final double BAND_WIDTH = 8.0D;
    private static final double BAND_HALF_WIDTH = BAND_WIDTH * 0.5D; // 4.0 bloques
    private static final double SPEED_BLOCKS_PER_TICK = 2.0D;        // 40 bloques/segundo
    private static final int SCAN_HORIZONTAL_RADIUS = 62;
    private static final int SCAN_MIN_Y_OFFSET = -14;
    private static final int SCAN_MAX_Y_OFFSET = 22;
    private static final double HORIZON_MARGIN = 68.0D;

    private static final DustParticleEffect CYAN_GLITCH_DUST = new DustParticleEffect(0x00F5FF, 1.15F);
    private static final DustParticleEffect PURPLE_GLITCH_DUST = new DustParticleEffect(0x9D00FF, 1.25F);

    private record ActiveBlockEntry(long packedPos, double distance, BlockState originalState) {
    }

    private record ColumnTarget(int x, int z, double distance) {
    }

    private static AntiGlitchWavePayload pendingWave = null;
    private static ActiveWave activeWave = null;

    private static final class ActiveWave {
        final ClientWorld world;
        final RegistryKey<World> dimensionKey;
        final double spawnX;
        final double spawnZ;
        final double endRadius;
        final int scanOriginY;
        final int seed;
        final ColumnTarget[] sortedColumns;
        final Deque<ActiveBlockEntry> activeBlocks = new ArrayDeque<>();
        int enterCursor = 0;
        double currentRadius;
        boolean impactedPlayer = false;

        ActiveWave(
                ClientWorld world,
                double spawnX,
                double spawnZ,
                double startRadius,
                double endRadius,
                int scanOriginX,
                int scanOriginY,
                int scanOriginZ,
                int seed
        ) {
            this.world = world;
            this.dimensionKey = world.getRegistryKey();
            this.spawnX = spawnX;
            this.spawnZ = spawnZ;
            this.currentRadius = startRadius;
            this.endRadius = endRadius;
            this.scanOriginY = scanOriginY;
            this.seed = seed;
            this.sortedColumns = buildSortedColumns(scanOriginX, scanOriginZ, spawnX, spawnZ);
        }
    }

    private AntiGlitchWaveClient() {
    }

    public static void queueWave(AntiGlitchWavePayload payload) {
        pendingWave = payload;
    }

    public static void reset(MinecraftClient client) {
        pendingWave = null;
        restoreAllActive(client);
    }

    public static void tick(MinecraftClient client) {
        if (client == null || client.world == null || client.player == null) {
            pendingWave = null;
            restoreAllActive(client);
            return;
        }
        if (client.isPaused()) {
            return;
        }

        if (activeWave != null && (activeWave.world != client.world
                || !activeWave.dimensionKey.equals(client.world.getRegistryKey()))) {
            restoreAllActive(client);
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
        restoreAllActive(client);
        if (client.world == null || client.player == null) {
            return;
        }
        if (client.world.getRegistryKey() != World.OVERWORLD && !payload.immediate()) {
            return;
        }

        double px = client.player.getX();
        double pz = client.player.getZ();
        double playerDist = Math.hypot(px - payload.spawnX(), pz - payload.spawnZ());
        double startRadius = Math.max(0.0D, playerDist - HORIZON_MARGIN);
        double endRadius = playerDist + HORIZON_MARGIN + BAND_WIDTH;
        int seed = Long.hashCode(payload.day()) ^ (int) client.world.getTime();

        activeWave = new ActiveWave(
                client.world,
                payload.spawnX(),
                payload.spawnZ(),
                startRadius,
                endRadius,
                client.player.getBlockX(),
                client.player.getBlockY(),
                client.player.getBlockZ(),
                seed
        );

        if (client.getSoundManager() != null) {
            client.getSoundManager().play(PositionedSoundInstance.master(ModSounds.ANTI_GLITCH_WAVE, 1.0F, 0.85F));
        }
    }

    private static void stepActiveWave(MinecraftClient client, ActiveWave wave) {
        ClientWorld world = wave.world;
        PlayerEntity player = client.player;
        if (world == null || player == null) {
            restoreAllActive(client);
            return;
        }

        wave.currentRadius += SPEED_BLOCKS_PER_TICK;
        double outerEdge = wave.currentRadius + BAND_HALF_WIDTH;
        double innerEdge = wave.currentRadius - BAND_HALF_WIDTH;

        // 1. Transformar nuevas columnas que entran en la franja de 8 bloques de ancho
        int worldBottom = world.getBottomY();
        int worldTop = world.getTopYInclusive();
        int minY = Math.max(worldBottom, wave.scanOriginY + SCAN_MIN_Y_OFFSET);
        int maxY = Math.min(worldTop, wave.scanOriginY + SCAN_MAX_Y_OFFSET);

        BlockPos.Mutable mPos = new BlockPos.Mutable();
        BlockPos.Mutable neighborPos = new BlockPos.Mutable();
        Box playerFeetSafeBox = player.getBoundingBox().expand(0.18D, 0.06D, 0.18D);

        int particleSpawned = 0;
        while (wave.enterCursor < wave.sortedColumns.length) {
            ColumnTarget col = wave.sortedColumns[wave.enterCursor];
            if (col.distance > outerEdge) {
                break;
            }
            wave.enterCursor++;

            if (col.distance < innerEdge) {
                continue;
            }
            if (!world.isChunkLoaded(col.x >> 4, col.z >> 4)) {
                continue;
            }

            boolean columnHadSurface = false;
            for (int y = maxY; y >= minY; y--) {
                mPos.set(col.x, y, col.z);
                BlockState original = world.getBlockState(mPos);
                if (!isTransformableBlock(world, mPos, original, playerFeetSafeBox, wave.scanOriginY, neighborPos)) {
                    continue;
                }

                BlockState glitchState = chooseAntiGlitchState(col.x, y, col.z, wave.seed);
                boolean replaced = world.setBlockState(mPos, glitchState, Block.NOTIFY_LISTENERS | Block.FORCE_STATE, 0);
                if (replaced) {
                    wave.activeBlocks.addLast(new ActiveBlockEntry(mPos.asLong(), col.distance, original));
                    if (!columnHadSurface) {
                        columnHadSurface = true;
                        if (particleSpawned < 28 && (((col.x * 73 + col.z * 31) & 15) == 0)) {
                            DustParticleEffect dust = (((col.x + col.z) & 1) == 0) ? CYAN_GLITCH_DUST : PURPLE_GLITCH_DUST;
                            world.addParticle(dust, col.x + 0.5D, y + 1.15D, col.z + 0.5D, 0.0D, 0.06D, 0.0D);
                            particleSpawned++;
                        }
                    }
                }
            }
        }

        // 2. Restaurar exactamente los bloques que acaban de salir por detrás de la franja de 8 bloques
        while (!wave.activeBlocks.isEmpty()) {
            ActiveBlockEntry head = wave.activeBlocks.peekFirst();
            if (head.distance >= innerEdge) {
                break;
            }
            wave.activeBlocks.pollFirst();
            mPos.set(head.packedPos);
            BlockState current = world.getBlockState(mPos);
            if (isTransientWaveState(current)) {
                world.setBlockState(mPos, head.originalState, Block.NOTIFY_LISTENERS | Block.FORCE_STATE, 0);
            }
        }

        // 3. Activar glitch visual en las orillas de la pantalla y sonido de impacto al cruzar al jugador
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

        // 4. Finalizar cuando ya rebasó el borde exterior del entorno y se vació la cola
        if (wave.currentRadius > wave.endRadius && wave.activeBlocks.isEmpty()) {
            activeWave = null;
        }
    }

    private static void restoreAllActive(MinecraftClient client) {
        if (activeWave == null) {
            return;
        }
        ClientWorld world = activeWave.world;
        BlockPos.Mutable mPos = new BlockPos.Mutable();
        if (world != null) {
            while (!activeWave.activeBlocks.isEmpty()) {
                ActiveBlockEntry entry = activeWave.activeBlocks.pollFirst();
                mPos.set(entry.packedPos);
                if (world.isChunkLoaded(mPos.getX() >> 4, mPos.getZ() >> 4)) {
                    BlockState current = world.getBlockState(mPos);
                    if (isTransientWaveState(current)) {
                        world.setBlockState(mPos, entry.originalState, Block.NOTIFY_LISTENERS | Block.FORCE_STATE, 0);
                    }
                }
            }
        } else {
            activeWave.activeBlocks.clear();
        }
        activeWave = null;
    }

    private static boolean isTransientWaveState(BlockState state) {
        return state.getBlock() instanceof AntiGlitchBlock && state.get(AntiGlitchBlock.TRANSIENT_WAVE);
    }

    private static BlockState chooseAntiGlitchState(int x, int y, int z, int seed) {
        int h = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791) ^ seed;
        // Mezcla agrupada para crear parches de vacío corrupto + tiras glitch + núcleos blancos brillantes
        int cluster = ((Math.floorDiv(x, 2) * 374761393) ^ (Math.floorDiv(z, 2) * 668265263) ^ seed);
        int roll = Math.floorMod((h & 0x7FFFFFFF) + (cluster & 3), 100);
        Block block;
        if (roll < 52) {
            block = ModBlocks.ANTI_GLITCH_BLOCK;
        } else if (roll < 82) {
            block = ModBlocks.ANTI_CORRUPTED_VOID;
        } else {
            block = ModBlocks.ANTI_ERROR_CORE;
        }
        return block.getDefaultState().with(AntiGlitchBlock.TRANSIENT_WAVE, true);
    }

    private static boolean isTransformableBlock(
            ClientWorld world,
            BlockPos pos,
            BlockState state,
            Box playerFeetSafeBox,
            int scanOriginY,
            BlockPos.Mutable neighborPos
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
        // Ignorar cultivos, antorchas, flores, botones, rieles, redstone, lianas, etc. (sin colisión sólida)
        if (state.getCollisionShape(world, pos).isEmpty()) {
            return false;
        }
        // Evitar empujar o atorar al jugador si está tocando o parado dentro de un bloque no completo (losa/escalera/valla)
        if (!state.isFullCube(world, pos) && playerFeetSafeBox.intersects(
                pos.getX(), pos.getY(), pos.getZ(),
                pos.getX() + 1.0D, pos.getY() + 1.0D, pos.getZ() + 1.0D)) {
            return false;
        }
        // Optimización FPS: bajo el nivel del suelo solo transformar bloques expuestos a al menos 1 cara no opaca
        if (pos.getY() < scanOriginY - 2 && isCompletelyBuried(world, pos, neighborPos)) {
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
                || block == ModBlocks.FOREST_WALL_NOTICE
                || block == ModBlocks.FOREST_GROUND_NOTICE
                || block == ModBlocks.SOCCER_BALL_BLOCK
                || block == ModBlocks.PODCAST_CASSETTE
                || block == ModBlocks.PODCAST_MICROPHONE;
    }

    private static boolean isCompletelyBuried(ClientWorld world, BlockPos pos, BlockPos.Mutable neighborPos) {
        for (Direction dir : Direction.values()) {
            neighborPos.set(pos, dir);
            BlockState ns = world.getBlockState(neighborPos);
            if (!ns.isOpaqueFullCube()) {
                return false;
            }
        }
        return true;
    }

    private static ColumnTarget[] buildSortedColumns(int originX, int originZ, double spawnX, double spawnZ) {
        int r = SCAN_HORIZONTAL_RADIUS;
        int rSq = r * r;
        int maxCount = (2 * r + 1) * (2 * r + 1);
        ColumnTarget[] raw = new ColumnTarget[maxCount];
        int count = 0;

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > rSq) {
                    continue;
                }
                int x = originX + dx;
                int z = originZ + dz;
                double dist = Math.hypot((x + 0.5D) - spawnX, (z + 0.5D) - spawnZ);
                raw[count++] = new ColumnTarget(x, z, dist);
            }
        }

        ColumnTarget[] trimmed = Arrays.copyOf(raw, count);
        Arrays.sort(trimmed, (a, b) -> Double.compare(a.distance, b.distance));
        return trimmed;
    }
}
