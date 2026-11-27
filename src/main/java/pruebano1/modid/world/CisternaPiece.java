package pruebano1.modid.world;

import net.minecraft.block.*;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.block.entity.SignText;
import net.minecraft.loot.LootTables;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtOps;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureContext;
import net.minecraft.structure.StructurePiece;
import net.minecraft.text.Text;
import net.minecraft.util.DyeColor;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.block.CisternaHatchBlock;
import pruebano1.modid.compat.WaystonesIntegration;

/**
 * Generador de la 5.ª Gran Dungeon: "La Cisterna" (Etapa V).
 * - Superficie (240x240 bloques): Cancha de fútbol a mitad de escala rodeada por un bosque neblinoso denso
 *   con avisos de zona clausurada en troncos, suelo y carteles.
 * - Subsuelo (hasta Y = -58): Gigantesca cisterna cilíndrica azul con camino en espiral de niveles ampliados,
 *   cilindro invisible anti-atajo en el centro, mitad inferior inundada, bolsas de aire y burbujas en el fondo.
 */
public class CisternaPiece extends StructurePiece {

    public static final int FLAT_BOX_HALF = 96;
    public static final int ESTATE_RADIUS = 104;
    public static final int GRADE_RANGE = 16;
    public static final int TOTAL_RADIUS = ESTATE_RADIUS + GRADE_RANGE; // 120 -> 240x240 bloques
    public static final int TREE_CLEAR_RADIUS = ESTATE_RADIUS + 4;    // 108
    public static final int TREE_BLOCKER_RADIUS = ESTATE_RADIUS + 10; // 114

    public static final int BOTTOM_Y = -58;
    public static final int CISTERN_INNER_RADIUS = 41;
    public static final int CISTERN_WALL_OUTER = 45;
    public static final double RAMP_INNER_RADIUS = 32.5D;
    public static final double RAMP_OUTER_RADIUS = 41.0D;
    public static final double BARRIER_INNER_RADIUS = 31.0D;
    public static final double BARRIER_OUTER_RADIUS = 32.4D;
    public static final double SPIRAL_PITCH = 11.0D;
    public static final int TOP_RAMP_OFFSET = 9;

    private static final int CLEAR_FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS;

    private final int centerX;
    private final int baseY;
    private final int centerZ;

    public CisternaPiece(int centerX, int baseY, int centerZ) {
        super(
                ModStructures.CISTERNA_PIECE,
                0,
                new BlockBox(
                        centerX - TOTAL_RADIUS,
                        BOTTOM_Y - 4,
                        centerZ - TOTAL_RADIUS,
                        centerX + TOTAL_RADIUS,
                        baseY + 48,
                        centerZ + TOTAL_RADIUS
                )
        );
        this.centerX = centerX;
        this.baseY = baseY;
        this.centerZ = centerZ;
        this.setOrientation(Direction.SOUTH);
    }

    public CisternaPiece(StructureContext context, NbtCompound nbt) {
        super(ModStructures.CISTERNA_PIECE, nbt);
        this.centerX = nbt.getInt("CenterX");
        this.baseY = nbt.getInt("BaseY");
        this.centerZ = nbt.getInt("CenterZ");
    }

    public static int computeTopRampY(int baseY) {
        return baseY - TOP_RAMP_OFFSET;
    }

    public static int computeWaterSurfaceY(int baseY) {
        return (computeTopRampY(baseY) + BOTTOM_Y) / 2;
    }

    public static int computePreWaterWaystoneFloorY(int baseY) {
        return computeWaterSurfaceY(baseY) + 3;
    }

    public static BlockPos computePreWaterWaystonePos(int centerX, int baseY, int centerZ) {
        int floorY = computePreWaterWaystoneFloorY(baseY);
        double u = (computeTopRampY(baseY) - floorY) / SPIRAL_PITCH;
        double turnFrac = u - Math.floor(u);
        double theta = turnFrac * (2.0D * Math.PI) - (Math.PI / 2.0D);
        int wx = centerX + (int) Math.round(Math.cos(theta) * 41.2D);
        int wz = centerZ + (int) Math.round(Math.sin(theta) * 41.2D);
        return new BlockPos(wx, floorY + 1, wz);
    }

    public static Direction computePreWaterWaystoneFacing(int centerX, int baseY, int centerZ) {
        BlockPos wp = computePreWaterWaystonePos(centerX, baseY, centerZ);
        int dx = centerX - wp.getX();
        int dz = centerZ - wp.getZ();
        if (Math.abs(dx) >= Math.abs(dz)) {
            return dx >= 0 ? Direction.EAST : Direction.WEST;
        }
        return dz >= 0 ? Direction.SOUTH : Direction.NORTH;
    }

    @Override
    protected void writeNbt(StructureContext context, NbtCompound nbt) {
        nbt.putInt("CenterX", this.centerX);
        nbt.putInt("BaseY", this.baseY);
        nbt.putInt("CenterZ", this.centerZ);
    }

    @Override
    public void generate(
            StructureWorldAccess world,
            StructureAccessor structureAccessor,
            ChunkGenerator chunkGenerator,
            Random random,
            BlockBox chunkBox,
            ChunkPos chunkPos,
            BlockPos pivot
    ) {
        // Generado íntegramente por generateChunkForCisterna desde CisternaFeature
    }

    public static void generateChunkForCisterna(
            StructureWorldAccess world,
            BlockBox chunkBox,
            int centerX,
            int baseY,
            int centerZ,
            Random random,
            boolean useTreeBlockerPlaceholder
    ) {
        boolean hatchRevealed = false;
        boolean hatchOpened = false;
        boolean phase2Darkness = false;
        if (world instanceof net.minecraft.world.ServerWorldAccess serverAccess) {
            ServerWorld serverWorld = serverAccess.toServerWorld();
            ServerWorld overworld = serverWorld.getServer() != null ? serverWorld.getServer().getOverworld() : serverWorld;
            boolean onMainThread = overworld.getServer() == null || overworld.getServer().isOnThread();
            CisternaWorldState state = onMainThread ? CisternaWorldState.get(overworld) : CisternaWorldState.peekCached();
            if (state != null) {
                hatchRevealed = state.isHatchRevealed();
                hatchOpened = state.isHatchOpened();
                phase2Darkness = state.isPhase2Darkness();
            }
        }

        // 1. Nivelación de los 240x240 bloques de superficie y transición suave
        prepareEstateTerrainAndBlending(world, chunkBox, centerX, baseY, centerZ, useTreeBlockerPlaceholder);

        // 2. Cancha de fútbol a mitad de escala en el centro + reflectores + caseta de bombeo
        buildSoccerFieldAndPumpHouse(world, chunkBox, centerX, baseY, centerZ, hatchRevealed, hatchOpened);

        // 3. Bosque denso alrededor con carteles y hojas de zona clausurada
        buildMistyForestAndNotices(world, chunkBox, centerX, baseY, centerZ, random, useTreeBlockerPlaceholder);

        // 4. Gran cisterna subterránea azul en espiral, barrera central, agua, burbujas y luces
        buildUndergroundCistern(world, chunkBox, centerX, baseY, centerZ, hatchOpened, phase2Darkness);

        // 5. Aplicar ediciones guardadas con /cisterna guardar
        if (!useTreeBlockerPlaceholder) {
            CisternaCustomEdits.applyCustomChunkIfPresent(world, chunkBox, centerX, baseY, centerZ);
        }
    }

    public static void upgradeChunkInPlace(
            ServerWorld world,
            int chunkX,
            int chunkZ,
            CisternaStructure.CisternaAnchor anchor
    ) {
        int minX = chunkX << 4;
        int minZ = chunkZ << 4;
        BlockBox chunkBox = new BlockBox(
                minX,
                world.getBottomY() + 1,
                minZ,
                minX + 15,
                world.getTopYInclusive(),
                minZ + 15
        );
        generateChunkForCisterna(
                world,
                chunkBox,
                anchor.centerX(),
                anchor.baseY(),
                anchor.centerZ(),
                world.getRandom(),
                false
        );
        postCleanCisternaChunk(world, chunkBox, anchor.centerX(), anchor.baseY(), anchor.centerZ());
    }

    public static void placeCenterHatch(ServerWorld world, int centerX, int baseY, int centerZ, boolean opened) {
        BlockState baseHatch = ModBlocks.CISTERNA_HATCH.getDefaultState().with(CisternaHatchBlock.OPEN, opened);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos pos = new BlockPos(centerX + dx, baseY, centerZ + dz);
                world.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
                world.setBlockState(
                        pos,
                        baseHatch.with(CisternaHatchBlock.PART, CisternaHatchBlock.HatchPart.fromGridOffset(dx, dz)),
                        Block.NOTIFY_ALL
                );
            }
        }
    }

    public static void setArenaLightsDarkened(ServerWorld world, int centerX, int baseY, int centerZ, boolean darkened) {
        BlockState lightState = darkened ? Blocks.DARK_PRISMARINE.getDefaultState() : Blocks.SEA_LANTERN.getDefaultState();
        int[] radii = {14, 28};
        for (int r : radii) {
            for (int i = 0; i < 8; i++) {
                double a = (i * Math.PI) / 4.0D;
                int lx = centerX + (int) Math.round(Math.cos(a) * r);
                int lz = centerZ + (int) Math.round(Math.sin(a) * r);
                BlockPos floorPos = new BlockPos(lx, BOTTOM_Y, lz);
                if (world.isChunkLoaded(floorPos.getX() >> 4, floorPos.getZ() >> 4)) {
                    world.setBlockState(floorPos, lightState, Block.NOTIFY_ALL);
                }
            }
        }
        for (int i = 0; i < 12; i++) {
            double a = (i * Math.PI * 2.0D) / 12.0D;
            int lx = centerX + (int) Math.round(Math.cos(a) * 41.0D);
            int lz = centerZ + (int) Math.round(Math.sin(a) * 41.0D);
            for (int yOff : new int[]{BOTTOM_Y + 5, BOTTOM_Y + 13}) {
                BlockPos wallPos = new BlockPos(lx, yOff, lz);
                if (world.isChunkLoaded(wallPos.getX() >> 4, wallPos.getZ() >> 4)) {
                    world.setBlockState(wallPos, lightState, Block.NOTIFY_ALL);
                }
            }
        }
        ServerWorld overworld = world.getServer() != null ? world.getServer().getOverworld() : world;
        CisternaWorldState.get(overworld).setPhase2Darkness(darkened);
    }

    // =========================================================================
    // 1. TERRENO SUPERFICIAL Y TRANSICIÓN SUAVE
    // =========================================================================

    public static double getEffectiveEstateDistance(int dx, int dz) {
        int qx = Math.max(0, Math.abs(dx) - FLAT_BOX_HALF);
        int qz = Math.max(0, Math.abs(dz) - FLAT_BOX_HALF);
        double cornerDist = Math.sqrt((double) qx * qx + (double) qz * qz);
        return Math.max(Math.max(Math.abs(dx), Math.abs(dz)), FLAT_BOX_HALF + cornerDist);
    }

    private static void prepareEstateTerrainAndBlending(
            StructureWorldAccess world,
            BlockBox chunkBox,
            int centerX,
            int baseY,
            int centerZ,
            boolean useTreeBlockerPlaceholder
    ) {
        int minX = Math.max(centerX - TOTAL_RADIUS, chunkBox.getMinX());
        int maxX = Math.min(centerX + TOTAL_RADIUS, chunkBox.getMaxX());
        int minZ = Math.max(centerZ - TOTAL_RADIUS, chunkBox.getMinZ());
        int maxZ = Math.min(centerZ + TOTAL_RADIUS, chunkBox.getMaxZ());
        if (minX > maxX || minZ > maxZ) {
            return;
        }

        int worldBottom = world.getBottomY() + 1;
        int surfaceFoundationFloor = Math.max(worldBottom, baseY - 12);
        int worldTopY = world.getTopYInclusive();
        BlockPos.Mutable pos = new BlockPos.Mutable();

        BlockState air = Blocks.AIR.getDefaultState();
        BlockState stone = Blocks.STONE.getDefaultState();
        BlockState dirt = Blocks.DIRT.getDefaultState();
        BlockState grass = Blocks.GRASS_BLOCK.getDefaultState();
        BlockState treeBlocker = Blocks.GREEN_TERRACOTTA.getDefaultState();

        int cachedChunkX = Integer.MIN_VALUE;
        int cachedChunkZ = Integer.MIN_VALUE;
        int cachedTopClearY = Math.min(worldTopY, baseY + 48);

        for (int wx = minX; wx <= maxX; wx++) {
            int dx = wx - centerX;
            int chunkX = wx >> 4;
            for (int wz = minZ; wz <= maxZ; wz++) {
                int dz = wz - centerZ;
                int chunkZ = wz >> 4;
                if (chunkX != cachedChunkX || chunkZ != cachedChunkZ) {
                    cachedChunkX = chunkX;
                    cachedChunkZ = chunkZ;
                    cachedTopClearY = getChunkMaxClearY(world, world.getChunk(chunkX, chunkZ), baseY);
                }
                int topClearY = cachedTopClearY;
                double effectiveDist = getEffectiveEstateDistance(dx, dz);

                if (effectiveDist <= ESTATE_RADIUS) {
                    // Optimización: dentro del radio de la cisterna subterránea evitamos rellenar piedra profunda
                    // que buildUndergroundCistern excavará inmediatamente después.
                    boolean overCisternCore = (dx * dx + dz * dz) < (CISTERN_INNER_RADIUS * CISTERN_INNER_RADIUS);
                    if (!overCisternCore) {
                        for (int y = surfaceFoundationFloor; y < baseY - 3; y++) {
                            pos.set(wx, y, wz);
                            BlockState cur = world.getBlockState(pos);
                            if (cur.isAir() || cur.isLiquid() || cur.isReplaceable()) {
                                world.setBlockState(pos, stone, Block.NOTIFY_LISTENERS);
                            }
                        }
                    }
                    for (int y = baseY - 3; y < baseY; y++) {
                        pos.set(wx, y, wz);
                        world.setBlockState(pos, dirt, Block.NOTIFY_LISTENERS);
                    }
                    pos.set(wx, baseY, wz);
                    world.setBlockState(pos, useTreeBlockerPlaceholder ? treeBlocker : grass, Block.NOTIFY_LISTENERS);

                    for (int y = baseY + 1; y <= topClearY; y++) {
                        pos.set(wx, y, wz);
                        if (!world.getBlockState(pos).isAir()) {
                            world.setBlockState(pos, air, CLEAR_FLAGS);
                        }
                    }
                    continue;
                }

                if (effectiveDist > TOTAL_RADIUS) {
                    continue;
                }

                double distOut = effectiveDist - ESTATE_RADIUS;
                int capY = Math.min(worldTopY, baseY + (int) Math.floor((distOut * distOut) / 14.0D + distOut * 0.55D));
                int solidTopY = findSolidGroundTopY(world, pos, wx, wz, surfaceFoundationFloor, topClearY, baseY - 8);
                int surfaceY = solidTopY;

                if (solidTopY > capY) {
                    for (int y = topClearY; y > capY; y--) {
                        pos.set(wx, y, wz);
                        if (!world.getBlockState(pos).isAir()) {
                            world.setBlockState(pos, air, CLEAR_FLAGS);
                        }
                    }
                    if (capY >= surfaceFoundationFloor) {
                        BlockState surfaceBlock = (useTreeBlockerPlaceholder && effectiveDist <= TREE_BLOCKER_RADIUS) ? treeBlocker : grass;
                        world.setBlockState(pos.set(wx, capY, wz), surfaceBlock, Block.NOTIFY_LISTENERS);
                        if (capY - 1 >= surfaceFoundationFloor) {
                            world.setBlockState(pos.set(wx, capY - 1, wz), dirt, Block.NOTIFY_LISTENERS);
                        }
                    }
                    surfaceY = capY;
                } else {
                    for (int y = topClearY; y > solidTopY; y--) {
                        pos.set(wx, y, wz);
                        BlockState st = world.getBlockState(pos);
                        if (!st.isAir()
                                && !st.isLiquid()
                                && st.getFluidState().isEmpty()
                                && !st.isIn(BlockTags.LEAVES)
                                && !st.isIn(BlockTags.LOGS)
                                && !isWildVegetationBlock(st)
                                && !isVineBlock(st)
                                && !st.isOf(Blocks.SNOW)
                                && !st.isOf(Blocks.SNOW_BLOCK)) {
                            world.setBlockState(pos, air, CLEAR_FLAGS);
                        }
                    }
                }

                int slopeTargetY = baseY - (int) Math.ceil(distOut * 0.62D);
                pos.set(wx, slopeTargetY, wz);
                BlockState atSlope = world.getBlockState(pos);
                if (atSlope.isAir() || atSlope.isLiquid() || atSlope.isReplaceable()) {
                    for (int y = slopeTargetY; y >= Math.max(surfaceFoundationFloor, slopeTargetY - 16); y--) {
                        pos.set(wx, y, wz);
                        BlockState cur = world.getBlockState(pos);
                        if (!cur.isAir() && !cur.isLiquid() && !cur.isReplaceable()) {
                            break;
                        }
                        if (y == slopeTargetY) {
                            BlockState surfaceBlock = (useTreeBlockerPlaceholder && effectiveDist <= TREE_BLOCKER_RADIUS) ? treeBlocker : grass;
                            world.setBlockState(pos, surfaceBlock, Block.NOTIFY_LISTENERS);
                        } else if (y >= slopeTargetY - 3) {
                            world.setBlockState(pos, dirt, Block.NOTIFY_LISTENERS);
                        } else {
                            world.setBlockState(pos, stone, Block.NOTIFY_LISTENERS);
                        }
                    }
                    if (slopeTargetY > surfaceY) {
                        surfaceY = slopeTargetY;
                    }
                }

                if (effectiveDist <= TREE_BLOCKER_RADIUS) {
                    for (int y = Math.max(surfaceFoundationFloor, surfaceY + 1); y <= topClearY; y++) {
                        pos.set(wx, y, wz);
                        BlockState st = world.getBlockState(pos);
                        if (isVineBlock(st) || st.isOf(Blocks.SNOW) || st.isOf(Blocks.SNOW_BLOCK)
                                || (effectiveDist <= TREE_CLEAR_RADIUS && isWildVegetationBlock(st))) {
                            world.setBlockState(pos, air, CLEAR_FLAGS);
                        }
                    }
                    if (useTreeBlockerPlaceholder && surfaceY >= surfaceFoundationFloor) {
                        pos.set(wx, surfaceY, wz);
                        BlockState surfSt = world.getBlockState(pos);
                        boolean waterAbove = surfaceY + 1 <= worldTopY
                                && world.getFluidState(pos.set(wx, surfaceY + 1, wz)).isIn(FluidTags.WATER);
                        if (!waterAbove && !surfSt.isAir() && !surfSt.isLiquid() && surfSt.getFluidState().isEmpty() && !surfSt.isReplaceable()) {
                            world.setBlockState(pos.set(wx, surfaceY, wz), treeBlocker, Block.NOTIFY_LISTENERS);
                        }
                    }
                }
            }
        }
    }

    // =========================================================================
    // 2. CANCHA DE FÚTBOL Y CASETA DE BOMBEO EN LA SUPERFICIE
    // =========================================================================

    private static void buildSoccerFieldAndPumpHouse(
            StructureWorldAccess world,
            BlockBox chunkBox,
            int centerX,
            int baseY,
            int centerZ,
            boolean hatchRevealed,
            boolean hatchOpened
    ) {
        BlockState moss = Blocks.MOSS_BLOCK.getDefaultState();
        BlockState grass = Blocks.GRASS_BLOCK.getDefaultState();
        BlockState whiteConcrete = Blocks.WHITE_CONCRETE.getDefaultState();
        BlockState quartz = Blocks.SMOOTH_QUARTZ.getDefaultState();
        BlockState netPane = Blocks.WHITE_STAINED_GLASS_PANE.getDefaultState();
        BlockState ironBars = Blocks.IRON_BARS.getDefaultState();
        BlockState seaLantern = Blocks.SEA_LANTERN.getDefaultState();
        BlockState blueConcrete = Blocks.BLUE_CONCRETE.getDefaultState();
        BlockState lightBlueConcrete = Blocks.LIGHT_BLUE_CONCRETE.getDefaultState();
        BlockState cyanTerracotta = Blocks.CYAN_TERRACOTTA.getDefaultState();
        BlockState smoothStone = Blocks.SMOOTH_STONE.getDefaultState();
        BlockState hatchState = ModBlocks.CISTERNA_HATCH.getDefaultState().with(CisternaHatchBlock.OPEN, hatchOpened);

        for (int wx = chunkBox.getMinX(); wx <= chunkBox.getMaxX(); wx++) {
            int dx = wx - centerX;
            for (int wz = chunkBox.getMinZ(); wz <= chunkBox.getMaxZ(); wz++) {
                int dz = wz - centerZ;

                // Área total del complejo de cancha (89x57 + perímetro ±48 x ±35)
                if (Math.abs(dx) <= 48 && Math.abs(dz) <= 35) {
                    // Cancha interior
                    if (Math.abs(dx) <= 45 && Math.abs(dz) <= 29) {
                        boolean stripe = Math.floorMod(dx + 100, 8) < 4;
                        BlockState turf = stripe ? moss : grass;

                        boolean isLine = false;
                        if ((Math.abs(dx) == 42 && Math.abs(dz) <= 26) || (Math.abs(dz) == 26 && Math.abs(dx) <= 42)) {
                            isLine = true; // perímetro
                        } else if (dx == 0 && Math.abs(dz) <= 26) {
                            isLine = true; // media cancha
                        } else {
                            double centerCircleDist = Math.hypot(dx, dz);
                            if (Math.abs(centerCircleDist - 7.0D) <= 0.65D) {
                                isLine = true; // círculo central
                            }
                            if ((Math.abs(dx) == 30 && Math.abs(dz) <= 12) || (Math.abs(dz) == 12 && Math.abs(dx) >= 30 && Math.abs(dx) <= 42)) {
                                isLine = true; // área grande
                            }
                            if ((Math.abs(dx) == 37 && Math.abs(dz) <= 6) || (Math.abs(dz) == 6 && Math.abs(dx) >= 37 && Math.abs(dx) <= 42)) {
                                isLine = true; // área chica
                            }
                        }

                        boolean inCenterHatch = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
                        if (inCenterHatch) {
                            if (hatchRevealed) {
                                BlockState partState = hatchState.with(
                                        CisternaHatchBlock.PART,
                                        CisternaHatchBlock.HatchPart.fromGridOffset(dx, dz)
                                );
                                setBlock(world, chunkBox, wx, baseY, wz, partState);
                            } else {
                                setBlock(world, chunkBox, wx, baseY, wz, (dx == 0 && dz == 0) ? whiteConcrete : turf);
                            }
                        } else {
                            setBlock(world, chunkBox, wx, baseY, wz, isLine ? whiteConcrete : turf);
                        }
                    } else if (Math.abs(dx) <= 47 && Math.abs(dz) <= 31) {
                        setBlock(world, chunkBox, wx, baseY, wz, smoothStone);
                    }

                    // Malla metálica perimetral (±46 x ±30) con entradas Norte y Sur y conexiones entre barrotes
                    if (isPerimeterFence(dx, dz)) {
                        BlockState fenceState = ironBars
                                .with(PaneBlock.NORTH, isPerimeterFence(dx, dz - 1))
                                .with(PaneBlock.SOUTH, isPerimeterFence(dx, dz + 1))
                                .with(PaneBlock.EAST, isPerimeterFence(dx + 1, dz))
                                .with(PaneBlock.WEST, isPerimeterFence(dx - 1, dz));
                        for (int h = 1; h <= 4; h++) {
                            setBlock(world, chunkBox, wx, baseY + h, wz, fenceState);
                        }
                    }

                    // Gradas azules en Norte y Sur (fuera de la malla)
                    if (Math.abs(dx) >= 7 && Math.abs(dx) <= 23 && Math.abs(dz) >= 32 && Math.abs(dz) <= 34) {
                        int row = Math.abs(dz) - 31; // 1..3
                        for (int h = 1; h <= row; h++) {
                            setBlock(world, chunkBox, wx, baseY + h, wz, (h == row) ? lightBlueConcrete : blueConcrete);
                        }
                    }
                }
            }
        }

        // Dos porterías blancas 3D (Oeste dx=-42 y Este dx=+42)
        BlockState backNetState = netPane.with(PaneBlock.NORTH, true).with(PaneBlock.SOUTH, true);
        BlockState sideNetState = netPane.with(PaneBlock.EAST, true).with(PaneBlock.WEST, true);
        BlockState topNetGlass = Blocks.WHITE_STAINED_GLASS.getDefaultState();
        for (int side : new int[]{-1, 1}) {
            int gx = centerX + side * 42;
            int backX = centerX + side * 44;
            for (int y = baseY + 1; y <= baseY + 4; y++) {
                setBlock(world, chunkBox, gx, y, centerZ - 4, quartz);
                setBlock(world, chunkBox, gx, y, centerZ + 4, quartz);
                setBlock(world, chunkBox, backX, y, centerZ - 4, quartz);
                setBlock(world, chunkBox, backX, y, centerZ + 4, quartz);
            }
            for (int z = centerZ - 4; z <= centerZ + 4; z++) {
                setBlock(world, chunkBox, gx, baseY + 4, z, quartz);
                setBlock(world, chunkBox, backX, baseY + 4, z, quartz);
            }
            for (int z = centerZ - 3; z <= centerZ + 3; z++) {
                for (int y = baseY + 1; y <= baseY + 3; y++) {
                    setBlock(world, chunkBox, backX, y, z, backNetState);
                }
            }
            for (int bx = Math.min(gx, backX) + 1; bx <= Math.max(gx, backX) - 1; bx++) {
                for (int y = baseY + 1; y <= baseY + 4; y++) {
                    setBlock(world, chunkBox, bx, y, centerZ - 4, sideNetState);
                    setBlock(world, chunkBox, bx, y, centerZ + 4, sideNetState);
                }
                for (int z = centerZ - 3; z <= centerZ + 3; z++) {
                    setBlock(world, chunkBox, bx, baseY + 4, z, topNetGlass);
                }
            }
        }

        // 4 Torres de reflectores en las esquinas
        for (int sx : new int[]{-46, 46}) {
            for (int sz : new int[]{-30, 30}) {
                int tx = centerX + sx;
                int tz = centerZ + sz;
                for (int y = baseY + 1; y <= baseY + 14; y++) {
                    setBlock(world, chunkBox, tx, y, tz, ironBars);
                }
                int dirX = sx > 0 ? -1 : 1;
                setBlock(world, chunkBox, tx, baseY + 15, tz, cyanTerracotta);
                setBlock(world, chunkBox, tx + dirX, baseY + 15, tz, seaLantern);
                setBlock(world, chunkBox, tx, baseY + 15, tz + (sz > 0 ? -1 : 1), seaLantern);
            }
        }

        // Pequeña caseta de bombeo azul en el lado Oeste (dx in [-57, -51], dz in [-4, 4])
        for (int x = centerX - 57; x <= centerX - 51; x++) {
            for (int z = centerZ - 4; z <= centerZ + 4; z++) {
                setBlock(world, chunkBox, x, baseY, z, smoothStone);
                boolean wall = x == centerX - 57 || x == centerX - 51 || z == centerZ - 4 || z == centerZ + 4;
                if (wall) {
                    boolean door = x == centerX - 51 && Math.abs(z - centerZ) <= 1;
                    for (int y = baseY + 1; y <= baseY + 4; y++) {
                        if (!(door && y <= baseY + 2)) {
                            setBlock(world, chunkBox, x, y, z, y == baseY + 4 ? cyanTerracotta : blueConcrete);
                        }
                    }
                } else {
                    setBlock(world, chunkBox, x, baseY + 4, z, lightBlueConcrete);
                    setBlock(world, chunkBox, x, baseY + 5, z, cyanTerracotta);
                }
            }
        }
        // Bombas azules y tuberías conectando hacia la cisterna
        setBlock(world, chunkBox, centerX - 54, baseY + 1, centerZ, Blocks.LAPIS_BLOCK.getDefaultState());
        setBlock(world, chunkBox, centerX - 54, baseY + 2, centerZ, seaLantern);
        for (int px = centerX - 50; px <= centerX - 42; px++) {
            setBlock(world, chunkBox, px, baseY + 1, centerZ, Blocks.QUARTZ_PILLAR.getDefaultState());
        }

        // Plinto de piedra prismarina/cuarzo para el Waystone de entrada junto al acceso Sur de la cancha
        BlockState chiseledQuartz = Blocks.CHISELED_QUARTZ_BLOCK.getDefaultState();
        BlockState prismarine = Blocks.PRISMARINE_BRICKS.getDefaultState();
        BlockState airState = Blocks.AIR.getDefaultState();
        for (int dx = -6; dx <= -4; dx++) {
            for (int dz = 37; dz <= 39; dz++) {
                int px = centerX + dx;
                int pz = centerZ + dz;
                if (!chunkBox.contains(px, baseY, pz)) {
                    continue;
                }
                boolean isCenter = (dx == -5 && dz == 38);
                world.setBlockState(new BlockPos(px, baseY, pz), isCenter ? chiseledQuartz : prismarine, Block.NOTIFY_LISTENERS);
                for (int h = 1; h <= 3; h++) {
                    BlockPos clearPos = new BlockPos(px, baseY + h, pz);
                    if (!WaystonesIntegration.isWaystoneBlock(world.getBlockState(clearPos).getBlock())) {
                        world.setBlockState(clearPos, airState, CLEAR_FLAGS);
                    }
                }
            }
        }
    }

    // =========================================================================
    // 3. BOSQUE DENSO CON HOJAS DE CLAUSURA, CARTELES Y SENDEROS
    // =========================================================================

    private static BlockState computeForestSurfaceGroundBlock(int dx, int dz) {
        long h = coordHash(dx, dz, 77123L);
        boolean onSouthPath = dz >= 31 && dz <= 98 && Math.abs(dx - (int) Math.round(Math.sin(dz * 0.08D) * 2.5D)) <= 2;
        boolean onNorthPath = dz <= -31 && dz >= -92 && Math.abs(dx) <= 2;
        if (onSouthPath || onNorthPath) {
            return (h % 3 == 0) ? Blocks.COARSE_DIRT.getDefaultState() : Blocks.DIRT_PATH.getDefaultState();
        }
        if ((h & 7) == 0) {
            return Blocks.PODZOL.getDefaultState();
        }
        if ((h & 15) == 3) {
            return Blocks.COARSE_DIRT.getDefaultState();
        }
        return Blocks.GRASS_BLOCK.getDefaultState();
    }

    private static boolean isReservedEntrancePlinth(int dx, int dz) {
        return Math.abs(dx + 5) <= 2 && Math.abs(dz - 38) <= 2;
    }

    private static boolean isCustomForestTreeColumn(int dx, int dz) {
        for (int gx = -98; gx <= 98; gx += 7) {
            if (Math.abs(gx - dx) > 2) {
                continue;
            }
            for (int gz = -98; gz <= 98; gz += 7) {
                long h = coordHash(gx, gz, 991231L);
                int tx = gx + (int) ((h % 3) - 1);
                int tz = gz + (int) (((h >> 4) % 3) - 1);
                if (tx == dx && tz == dz) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void buildMistyForestAndNotices(
            StructureWorldAccess world,
            BlockBox chunkBox,
            int centerX,
            int baseY,
            int centerZ,
            Random random,
            boolean useTreeBlockerPlaceholder
    ) {
        BlockState groundNotice = ModBlocks.FOREST_GROUND_NOTICE.getDefaultState();
        BlockState darkLog = Blocks.DARK_OAK_LOG.getDefaultState();
        BlockState oakLog = Blocks.OAK_LOG.getDefaultState();
        BlockState darkLeaves = Blocks.DARK_OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true);
        BlockState oakLeaves = Blocks.OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true);

        // Suelo forestal, sendero principal Sur y hojas tiradas en el suelo
        for (int wx = chunkBox.getMinX(); wx <= chunkBox.getMaxX(); wx++) {
            int dx = wx - centerX;
            for (int wz = chunkBox.getMinZ(); wz <= chunkBox.getMaxZ(); wz++) {
                int dz = wz - centerZ;
                double dist = getEffectiveEstateDistance(dx, dz);
                if (dist > ESTATE_RADIUS) {
                    continue;
                }
                if (Math.abs(dx) <= 49 && Math.abs(dz) <= 35) {
                    continue; // Cancha y gradas
                }
                if (dx >= -58 && dx <= -50 && Math.abs(dz) <= 5) {
                    continue; // Caseta de bombeo
                }
                if (isReservedEntrancePlinth(dx, dz)) {
                    continue; // Plinto del Waystone de entrada
                }

                long h = coordHash(dx, dz, 77123L);
                boolean onSouthPath = dz >= 31 && dz <= 98 && Math.abs(dx - (int) Math.round(Math.sin(dz * 0.08D) * 2.5D)) <= 2;

                // En SURFACE_STRUCTURES mantener GREEN_TERRACOTTA como bloqueador anti-árboles vanilla;
                // postCleanCisternaChunk aplicará PODZOL/COARSE_DIRT/DIRT_PATH después de VEGETAL_DECORATION.
                if (!useTreeBlockerPlaceholder) {
                    BlockState groundBlock = computeForestSurfaceGroundBlock(dx, dz);
                    if (!groundBlock.isOf(Blocks.GRASS_BLOCK)) {
                        setBlock(world, chunkBox, wx, baseY, wz, groundBlock);
                    }
                }

                if ((onSouthPath && (h % 23 == 0)) || (!onSouthPath && (h % 37 == 0))) {
                    Direction f = Direction.fromHorizontalQuarterTurns((int) (Math.abs(h) % 4));
                    setBlock(world, chunkBox, wx, baseY + 1, wz, groundNotice.with(HorizontalFacingBlock.FACING, f));
                }
            }
        }

        // Red determinista de árboles frondosos del bosque (celdas 7x7)
        for (int gx = -98; gx <= 98; gx += 7) {
            for (int gz = -98; gz <= 98; gz += 7) {
                long h = coordHash(gx, gz, 991231L);
                int dx = gx + (int) ((h % 3) - 1);
                int dz = gz + (int) (((h >> 4) % 3) - 1);

                // Dejar despejada la cancha, la caseta, el plinto del Waystone y el pasillo visual Sur
                if (Math.abs(dx) <= 52 && Math.abs(dz) <= 38) {
                    continue;
                }
                if (dx >= -62 && dx <= -48 && Math.abs(dz) <= 8) {
                    continue;
                }
                if (Math.abs(dx + 5) <= 4 && Math.abs(dz - 38) <= 4) {
                    continue;
                }
                if (Math.abs(dx) <= 6 && dz >= 28 && dz <= 102) {
                    continue; // Corredor visual Sur entre árboles
                }
                if (Math.abs(dx) <= 5 && dz <= -28 && dz >= -96) {
                    continue;
                }
                if (getEffectiveEstateDistance(dx, dz) > ESTATE_RADIUS - 4) {
                    continue;
                }

                int tx = centerX + dx;
                int tz = centerZ + dz;
                if (tx + 4 < chunkBox.getMinX() || tx - 4 > chunkBox.getMaxX()
                        || tz + 4 < chunkBox.getMinZ() || tz - 4 > chunkBox.getMaxZ()) {
                    continue;
                }

                boolean dark = (h & 1) == 0;
                BlockState log = dark ? darkLog : oakLog;
                BlockState leaves = dark ? darkLeaves : oakLeaves;
                int trunkH = 6 + (int) (Math.abs(h >> 8) % 3);

                for (int y = 1; y <= trunkH; y++) {
                    setBlock(world, chunkBox, tx, baseY + y, tz, log);
                }
                int crownCenterY = trunkH - 1;
                for (int oy = -2; oy <= 3; oy++) {
                    int rad = oy >= 2 ? 2 : 3;
                    for (int ox = -rad; ox <= rad; ox++) {
                        for (int oz = -rad; oz <= rad; oz++) {
                            if (ox == 0 && oz == 0 && crownCenterY + oy <= trunkH) {
                                continue;
                            }
                            double d = Math.hypot(ox, oz) + Math.abs(oy) * 0.65D;
                            if (d <= 3.35D) {
                                setBlock(world, chunkBox, tx + ox, baseY + crownCenterY + oy, tz + oz, leaves);
                            }
                        }
                    }
                }

                // Pegar avisos de zona clausurada en los troncos (más frecuentes cerca del corredor Sur y cancha)
                boolean nearPath = Math.abs(dx) <= 16 && dz >= 28;
                if (nearPath || (Math.abs(h) % 3 == 0)) {
                    Direction face = dx > 0 ? Direction.WEST : (dx < 0 ? Direction.EAST : Direction.SOUTH);
                    if (Math.abs(dz) > Math.abs(dx) && !nearPath) {
                        face = dz > 0 ? Direction.NORTH : Direction.SOUTH;
                    }
                    BlockPos noticePos = new BlockPos(tx, baseY + 2, tz).offset(face);
                    if (chunkBox.contains(noticePos)) {
                        setBlock(
                                world,
                                chunkBox,
                                noticePos.getX(),
                                noticePos.getY(),
                                noticePos.getZ(),
                                ModBlocks.FOREST_WALL_NOTICE.getDefaultState().with(HorizontalFacingBlock.FACING, face)
                        );
                    }
                }
            }
        }

        // Carteles de madera en el corredor Sur y entrada Norte de la cancha
        placeWarningSign(world, chunkBox, centerX - 4, baseY + 1, centerZ + 52, 14,
                "ZONA CLAUSURADA", "CISTERNA PROHIBIDA", "NO BAJAR AL POZO", "PELIGRO EXTREMO");
        placeWarningSign(world, chunkBox, centerX + 4, baseY + 1, centerZ + 40, 2,
                "AVISO OFICIAL", "ACCESO RESTRINGIDO", "NIEBLA PERMANENTE", "BAJO SU RIESGO");
        placeWarningSign(world, chunkBox, centerX - 4, baseY + 1, centerZ + 32, 15,
                "CAMPO CLAUSURADO", "TAPADERA CENTRAL", "BAJO VIGILANCIA", "NO SE ACERQUE");
        placeWarningSign(world, chunkBox, centerX + 4, baseY + 1, centerZ - 32, 8,
                "SECTOR NORTE", "CISTERNA PROFUNDA", "EQUIPO ACUATICO", "OBLIGATORIO");

        // Un par de cofres de suministros ocultos en la caseta de bombeo
        placeLootChest(world, chunkBox, new BlockPos(centerX - 56, baseY + 1, centerZ - 2), Direction.EAST,
                LootTables.SIMPLE_DUNGEON_CHEST, random);
    }

    private static void placeWarningSign(
            StructureWorldAccess world,
            BlockBox chunkBox,
            int wx,
            int wy,
            int wz,
            int rotation,
            String l0,
            String l1,
            String l2,
            String l3
    ) {
        BlockPos pos = new BlockPos(wx, wy, wz);
        if (!chunkBox.contains(pos)) {
            return;
        }
        world.setBlockState(pos, Blocks.DARK_OAK_SIGN.getDefaultState().with(SignBlock.ROTATION, rotation & 15), Block.NOTIFY_LISTENERS);
        if (world.getBlockEntity(pos) instanceof SignBlockEntity sign) {
            SignText text = new SignText()
                    .withColor(DyeColor.WHITE)
                    .withGlowing(true)
                    .withMessage(0, Text.literal(l0))
                    .withMessage(1, Text.literal(l1))
                    .withMessage(2, Text.literal(l2))
                    .withMessage(3, Text.literal(l3));
            if (sign.getWorld() != null) {
                sign.setText(text, true);
                sign.setText(text, false);
                sign.setWaxed(true);
                sign.markDirty();
            } else {
                NbtCompound nbt = new NbtCompound();
                nbt.putBoolean("is_waxed", true);
                var ops = world.getRegistryManager().getOps(NbtOps.INSTANCE);
                SignText.CODEC.encodeStart(ops, text).result().ifPresent(encoded -> {
                    nbt.put("front_text", encoded);
                    nbt.put("back_text", encoded.copy());
                });
                sign.read(nbt, world.getRegistryManager());
            }
        }
    }

    // =========================================================================
    // 4. GRAN CISTERNA SUBTERRÁNEA EN ESPIRAL, BARRERA CENTRAL Y AGUA
    // =========================================================================

    private static void buildUndergroundCistern(
            StructureWorldAccess world,
            BlockBox chunkBox,
            int centerX,
            int baseY,
            int centerZ,
            boolean hatchOpened,
            boolean phase2Darkness
    ) {
        int waterSurfaceY = computeWaterSurfaceY(baseY);
        int topRampY = computeTopRampY(baseY);
        int bottomRampY = BOTTOM_Y + 1;
        int ceilingTopY = baseY - 2;

        BlockState air = Blocks.AIR.getDefaultState();
        BlockState water = Blocks.WATER.getDefaultState();
        BlockState barrier = Blocks.BARRIER.getDefaultState();
        BlockState bedrock = Blocks.BEDROCK.getDefaultState();
        BlockState blueConcrete = Blocks.BLUE_CONCRETE.getDefaultState();
        BlockState lightBlueConcrete = Blocks.LIGHT_BLUE_CONCRETE.getDefaultState();
        BlockState cyanTerracotta = Blocks.CYAN_TERRACOTTA.getDefaultState();
        BlockState darkPrismarine = Blocks.DARK_PRISMARINE.getDefaultState();
        BlockState prismarineBricks = Blocks.PRISMARINE_BRICKS.getDefaultState();
        BlockState lapis = Blocks.LAPIS_BLOCK.getDefaultState();
        BlockState blueGlass = Blocks.BLUE_STAINED_GLASS.getDefaultState();
        BlockState quartzPillar = Blocks.QUARTZ_PILLAR.getDefaultState();
        BlockState seaLantern = Blocks.SEA_LANTERN.getDefaultState();
        BlockState arenaLight = phase2Darkness ? darkPrismarine : seaLantern;
        BlockState openGate = Blocks.WARPED_FENCE_GATE.getDefaultState().with(FenceGateBlock.OPEN, true);

        int minX = Math.max(centerX - 46, chunkBox.getMinX());
        int maxX = Math.min(centerX + 46, chunkBox.getMaxX());
        int minZ = Math.max(centerZ - 46, chunkBox.getMinZ());
        int maxZ = Math.min(centerZ + 46, chunkBox.getMaxZ());

        if (minX > maxX || minZ > maxZ) {
            return;
        }

        int worldMinY = chunkBox.getMinY();
        int worldMaxY = chunkBox.getMaxY();
        BlockPos.Mutable pos = new BlockPos.Mutable();

        for (int wx = minX; wx <= maxX; wx++) {
            int dx = wx - centerX;
            for (int wz = minZ; wz <= maxZ; wz++) {
                int dz = wz - centerZ;
                double dist = Math.hypot(dx, dz);
                if (dist > 45.2D) {
                    continue;
                }

                // A. Suelo del fondo abisal (Y = -57 .. -54)
                int floorStartY = Math.max(worldMinY, BOTTOM_Y - 3);
                int floorEndY = Math.min(worldMaxY, BOTTOM_Y);
                for (int y = floorStartY; y <= floorEndY; y++) {
                    pos.set(wx, y, wz);
                    if (y < BOTTOM_Y) {
                        world.setBlockState(pos, cyanTerracotta, Block.NOTIFY_LISTENERS);
                    } else {
                        BlockState floorBlock;
                        if (dist <= 6.5D) {
                            floorBlock = dist <= 3.0D ? lapis : lightBlueConcrete;
                        } else if (((int) Math.round(dist)) % 6 == 0) {
                            floorBlock = prismarineBricks;
                        } else {
                            floorBlock = ((dx + dz) & 1) == 0 ? blueConcrete : cyanTerracotta;
                        }
                        world.setBlockState(pos, floorBlock, Block.NOTIFY_LISTENERS);
                    }
                }

                // B. Pared cilíndrica exterior impermeable (R = 41..45)
                if (dist >= CISTERN_INNER_RADIUS && dist <= CISTERN_WALL_OUTER) {
                    int wallStartY = Math.max(worldMinY, BOTTOM_Y + 1);
                    int wallEndY = Math.min(worldMaxY, ceilingTopY);
                    for (int y = wallStartY; y <= wallEndY; y++) {
                        pos.set(wx, y, wz);
                        BlockState wallMat;
                        if (Math.floorMod(y, 10) == 0) {
                            wallMat = darkPrismarine;
                        } else if (Math.floorMod(y, 10) == 5 && dist <= 41.8D && Math.abs(Math.floorMod(dx + dz, 7)) == 0) {
                            wallMat = seaLantern;
                        } else if (dist < 42.0D) {
                            wallMat = (y % 4 == 0) ? lightBlueConcrete : blueConcrete;
                        } else {
                            wallMat = cyanTerracotta;
                        }
                        world.setBlockState(pos, wallMat, Block.NOTIFY_LISTENERS);
                    }
                }

                // C. Interior hueco de la cisterna (R < 41), con techo en baseY-4 (4 bloques de altura sobre topRampY=baseY-9)
                // y llenado de agua en una sola pasada desde BOTTOM_Y+1 hasta waterSurfaceY
                if (dist < CISTERN_INNER_RADIUS) {
                    int colStartY = Math.max(worldMinY, BOTTOM_Y + 1);
                    int colEndY = Math.min(worldMaxY, baseY - 1);
                    boolean isHatchShaft = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;

                    for (int y = colStartY; y <= colEndY; y++) {
                        pos.set(wx, y, wz);
                        if (y >= baseY - 4) {
                            if (isHatchShaft) {
                                if (hatchOpened) {
                                    world.setBlockState(pos, air, CLEAR_FLAGS);
                                } else if (y == baseY - 1) {
                                    world.setBlockState(pos, blueConcrete, Block.NOTIFY_LISTENERS);
                                } else if (y == baseY - 2) {
                                    // Sello anti-atajo hasta vencer a La Niña Fubolita y abrir la compuerta
                                    world.setBlockState(pos, bedrock, Block.NOTIFY_LISTENERS);
                                } else {
                                    world.setBlockState(pos, air, CLEAR_FLAGS);
                                }
                            } else if (y == baseY - 4) {
                                BlockState ceilMat = (Math.abs(dist - 20.0D) < 1.2D && ((dx + dz) % 5 == 0))
                                        ? seaLantern
                                        : lightBlueConcrete;
                                world.setBlockState(pos, ceilMat, Block.NOTIFY_LISTENERS);
                            } else if (y <= baseY - 2) {
                                world.setBlockState(pos, cyanTerracotta, Block.NOTIFY_LISTENERS);
                            } else {
                                world.setBlockState(pos, blueConcrete, Block.NOTIFY_LISTENERS);
                            }
                        } else {
                            world.setBlockState(pos, y <= waterSurfaceY ? water : air, CLEAR_FLAGS);
                        }
                    }

                    // D. Rampa en espiral ancha (32.5 <= R < 41.0, k = 0..18 para llegar al fondo con mas vueltas/niveles)
                    if (dist >= RAMP_INNER_RADIUS && dist < RAMP_OUTER_RADIUS) {
                        double raw = Math.atan2(dz, dx) + (Math.PI / 2.0D);
                        if (raw < 0.0D) {
                            raw += 2.0D * Math.PI;
                        }
                        double turnFrac = raw / (2.0D * Math.PI);

                        for (int k = 0; k <= 18; k++) {
                            double exactY = topRampY - (k + turnFrac) * SPIRAL_PITCH;
                            int floorY = (int) Math.round(exactY);
                            if (floorY > topRampY || floorY < bottomRampY) {
                                continue;
                            }

                            if (floorY >= worldMinY && floorY <= worldMaxY) {
                                BlockState rampTop = dist >= 39.4D ? cyanTerracotta
                                        : (dist <= 33.4D ? darkPrismarine : lightBlueConcrete);
                                world.setBlockState(pos.set(wx, floorY, wz), rampTop, Block.NOTIFY_LISTENERS);
                            }
                            if (floorY - 1 > BOTTOM_Y && floorY - 1 >= worldMinY && floorY - 1 <= worldMaxY) {
                                world.setBlockState(pos.set(wx, floorY - 1, wz), blueConcrete, Block.NOTIFY_LISTENERS);
                            }
                            if (dist < 33.4D && floorY + 1 < baseY - 4 && floorY + 1 >= worldMinY && floorY + 1 <= worldMaxY) {
                                world.setBlockState(pos.set(wx, floorY + 1, wz), darkPrismarine, Block.NOTIFY_LISTENERS);
                            }
                        }
                    }

                    // E. Cilindro invisible anti-atajo (31.0 <= R < 32.4, desde BOTTOM_Y+9 hasta baseY-5)
                    if (dist >= BARRIER_INNER_RADIUS && dist < BARRIER_OUTER_RADIUS) {
                        int barStartY = Math.max(worldMinY, BOTTOM_Y + 9);
                        int barEndY = Math.min(worldMaxY, baseY - 5);
                        for (int y = barStartY; y <= barEndY; y++) {
                            world.setBlockState(pos.set(wx, y, wz), barrier, Block.NOTIFY_LISTENERS);
                        }
                    }

                    // F. Tubo vertical decorativo blanco de la cisterna (lado Sur contra la pared)
                    if (Math.hypot(dx, dz - 39.5D) <= 1.25D) {
                        int pipeStartY = Math.max(worldMinY, BOTTOM_Y + 1);
                        int pipeEndY = Math.min(worldMaxY, baseY - 5);
                        for (int y = pipeStartY; y <= pipeEndY; y++) {
                            world.setBlockState(pos.set(wx, y, wz), quartzPillar, Block.NOTIFY_LISTENERS);
                        }
                    }
                }
            }
        }

        // G. Cámara de recepción bajo la tapa central (pozo de 2 bloques de agua) + puente cerrado + desembarque Norte
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int wx = centerX + dx;
                int wz = centerZ + dz;
                boolean inPool = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
                if (inPool) {
                    setBlock(world, chunkBox, wx, topRampY - 2, wz, prismarineBricks);
                    setBlock(world, chunkBox, wx, topRampY - 1, wz, water);
                    setBlock(world, chunkBox, wx, topRampY, wz, water);
                } else {
                    setBlock(world, chunkBox, wx, topRampY - 1, wz, blueConcrete);
                    setBlock(world, chunkBox, wx, topRampY, wz, prismarineBricks);
                }
                boolean sideWall = Math.abs(dx) == 3 || dz == 3 || (dz == -3 && Math.abs(dx) >= 2);
                if (sideWall) {
                    setBlock(world, chunkBox, wx, topRampY + 1, wz, blueGlass);
                    setBlock(world, chunkBox, wx, topRampY + 2, wz, blueGlass);
                    setBlock(world, chunkBox, wx, topRampY + 3, wz, barrier);
                    setBlock(world, chunkBox, wx, topRampY + 4, wz, cyanTerracotta);
                } else {
                    for (int h = 1; h <= 3; h++) {
                        setBlock(world, chunkBox, wx, topRampY + h, wz, air);
                    }
                    setBlock(world, chunkBox, wx, topRampY + 4, wz, inPool ? air : lightBlueConcrete);
                }
            }
        }
        // Soporte sólido continuo y escalera para regresar a la cancha desde la cámara de recepción
        BlockState ladderNorth = Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.NORTH);
        for (int y = topRampY + 1; y <= baseY - 1; y++) {
            setBlock(world, chunkBox, centerX, y, centerZ + 2, blueConcrete);
            if (hatchOpened) {
                setBlock(world, chunkBox, centerX, y, centerZ + 1, ladderNorth);
            }
        }

        // Puente cerrado Norte (dz = -35..-4, dx = -2..2)
        for (int dz = -35; dz <= -4; dz++) {
            int wz = centerZ + dz;
            for (int dx = -2; dx <= 2; dx++) {
                int wx = centerX + dx;
                setBlock(world, chunkBox, wx, topRampY, wz, Math.abs(dx) <= 1 ? lightBlueConcrete : blueConcrete);
                setBlock(world, chunkBox, wx, topRampY - 1, wz, cyanTerracotta);
                if (Math.abs(dx) == 2) {
                    setBlock(world, chunkBox, wx, topRampY + 1, wz, blueGlass);
                    setBlock(world, chunkBox, wx, topRampY + 2, wz, blueGlass);
                    setBlock(world, chunkBox, wx, topRampY + 3, wz, barrier);
                } else {
                    for (int h = 1; h <= 3; h++) {
                        setBlock(world, chunkBox, wx, topRampY + h, wz, air);
                    }
                }
                setBlock(world, chunkBox, wx, topRampY + 4, wz, (dx == 0 && Math.floorMod(dz, 6) == 0) ? seaLantern : cyanTerracotta);
            }
        }
        // Plataforma de desembarque Norte hacia el Este (+X) y barandal Oeste (dx = -2, dz = -40..-33)
        for (int dz = -40; dz <= -33; dz++) {
            int wz = centerZ + dz;
            for (int dx = -2; dx <= 5; dx++) {
                int wx = centerX + dx;
                double d = Math.hypot(dx, dz);
                if (d >= CISTERN_INNER_RADIUS || d < RAMP_INNER_RADIUS) {
                    continue;
                }
                setBlock(world, chunkBox, wx, topRampY, wz, lightBlueConcrete);
                setBlock(world, chunkBox, wx, topRampY - 1, wz, blueConcrete);
                if (dx == -2) {
                    setBlock(world, chunkBox, wx, topRampY + 1, wz, blueGlass);
                    setBlock(world, chunkBox, wx, topRampY + 2, wz, barrier);
                    setBlock(world, chunkBox, wx, topRampY + 3, wz, barrier);
                } else {
                    for (int h = 1; h <= 4; h++) {
                        setBlock(world, chunkBox, wx, topRampY + h, wz, air);
                    }
                }
            }
        }

        // H. 4 Respiraderos con columnas de burbujas en el fondo (N, S, E, O a R=22)
        int[][] vents = {{22, 0}, {-22, 0}, {0, 22}, {0, -22}};
        for (int[] v : vents) {
            int vx = centerX + v[0];
            int vz = centerZ + v[1];
            setBlock(world, chunkBox, vx, BOTTOM_Y, vz, Blocks.SOUL_SAND.getDefaultState());
            for (int y = BOTTOM_Y + 1; y <= BOTTOM_Y + 6; y++) {
                setBlock(world, chunkBox, vx, y, vz, Blocks.BUBBLE_COLUMN.getDefaultState().with(BubbleColumnBlock.DRAG, false));
            }
            setBlock(world, chunkBox, vx, BOTTOM_Y + 7, vz, blueGlass);
            setBlock(world, chunkBox, vx, BOTTOM_Y + 8, vz, seaLantern);
        }

        // I. 6 Nichos laterales de bolsas de aire en la pared sumergida para acompañar la espiral ampliada
        int[] pocketAngles = {0, 90, 180, 270, 0, 180};
        int[] pocketHeights = {
                Math.max(BOTTOM_Y + 2, waterSurfaceY - 10),
                Math.max(BOTTOM_Y + 2, waterSurfaceY - 20),
                Math.max(BOTTOM_Y + 2, waterSurfaceY - 30),
                Math.max(BOTTOM_Y + 2, waterSurfaceY - 40),
                Math.max(BOTTOM_Y + 2, waterSurfaceY - 50),
                BOTTOM_Y + 2
        };
        for (int i = 0; i < pocketAngles.length; i++) {
            double rad = Math.toRadians(pocketAngles[i]);
            int dirX = (int) Math.round(Math.cos(rad));
            int dirZ = (int) Math.round(Math.sin(rad));
            int py = pocketHeights[i];
            if (py >= waterSurfaceY) {
                continue;
            }
            int doorX = centerX + dirX * 41;
            int doorZ = centerZ + dirZ * 41;
            Direction gateFacing = Direction.fromHorizontalQuarterTurns(i % 4);
            setBlock(world, chunkBox, doorX, py, doorZ, openGate.with(FenceGateBlock.FACING, gateFacing));
            setBlock(world, chunkBox, doorX, py + 1, doorZ, openGate.with(FenceGateBlock.FACING, gateFacing));
            for (int depth = 1; depth <= 2; depth++) {
                int ax = centerX + dirX * (41 + depth);
                int az = centerZ + dirZ * (41 + depth);
                setBlock(world, chunkBox, ax, py - 1, az, prismarineBricks);
                setBlock(world, chunkBox, ax, py, az, air);
                setBlock(world, chunkBox, ax, py + 1, az, air);
                setBlock(world, chunkBox, ax, py + 2, az, depth == 2 ? seaLantern : cyanTerracotta);
            }
        }

        // J. Anillos de iluminación controlables en el fondo (se apagan en Fase 2 de Dama del Abismo)
        int[] floorRadii = {14, 28};
        for (int r : floorRadii) {
            for (int i = 0; i < 8; i++) {
                double a = (i * Math.PI) / 4.0D;
                int lx = centerX + (int) Math.round(Math.cos(a) * r);
                int lz = centerZ + (int) Math.round(Math.sin(a) * r);
                setBlock(world, chunkBox, lx, BOTTOM_Y, lz, arenaLight);
            }
        }
        for (int i = 0; i < 12; i++) {
            double a = (i * Math.PI * 2.0D) / 12.0D;
            int lx = centerX + (int) Math.round(Math.cos(a) * 41.0D);
            int lz = centerZ + (int) Math.round(Math.sin(a) * 41.0D);
            setBlock(world, chunkBox, lx, BOTTOM_Y + 5, lz, arenaLight);
            setBlock(world, chunkBox, lx, BOTTOM_Y + 13, lz, arenaLight);
        }

        // K. Nicho seco y seguro para el Waystone justo antes de sumergirse en el agua de la cisterna
        int wsFloorY = computePreWaterWaystoneFloorY(baseY);
        BlockPos preWaterWp = computePreWaterWaystonePos(centerX, baseY, centerZ);
        BlockState chiseledQuartz = Blocks.CHISELED_QUARTZ_BLOCK.getDefaultState();
        int ax0 = preWaterWp.getX();
        int az0 = preWaterWp.getZ();
        for (int ax = ax0 - 2; ax <= ax0 + 2; ax++) {
            for (int az = az0 - 2; az <= az0 + 2; az++) {
                if (ax < chunkBox.getMinX() || ax > chunkBox.getMaxX()
                        || az < chunkBox.getMinZ() || az > chunkBox.getMaxZ()) {
                    continue;
                }
                boolean isOuterShell = Math.abs(ax - ax0) == 2 || Math.abs(az - az0) == 2;
                double rad = Math.hypot(ax - centerX, az - centerZ);
                if (isOuterShell) {
                    if (rad >= 39.2D) {
                        for (int y = Math.max(worldMinY, wsFloorY - 1); y <= Math.min(worldMaxY, wsFloorY + 5); y++) {
                            world.setBlockState(pos.set(ax, y, az), cyanTerracotta, Block.NOTIFY_LISTENERS);
                        }
                    }
                    continue;
                }
                boolean isCenter = (ax == ax0 && az == az0);
                if (wsFloorY - 1 >= worldMinY && wsFloorY - 1 <= worldMaxY) {
                    world.setBlockState(pos.set(ax, wsFloorY - 1, az), blueConcrete, Block.NOTIFY_LISTENERS);
                }
                if (wsFloorY >= worldMinY && wsFloorY <= worldMaxY) {
                    world.setBlockState(pos.set(ax, wsFloorY, az), isCenter ? chiseledQuartz : prismarineBricks, Block.NOTIFY_LISTENERS);
                }
                for (int y = wsFloorY + 1; y <= wsFloorY + 4; y++) {
                    if (y >= worldMinY && y <= worldMaxY) {
                        pos.set(ax, y, az);
                        if (!WaystonesIntegration.isWaystoneBlock(world.getBlockState(pos).getBlock())) {
                            world.setBlockState(pos, air, CLEAR_FLAGS);
                        }
                    }
                }
                if (wsFloorY + 5 >= worldMinY && wsFloorY + 5 <= worldMaxY) {
                    world.setBlockState(pos.set(ax, wsFloorY + 5, az), isCenter ? seaLantern : blueConcrete, Block.NOTIFY_LISTENERS);
                }
            }
        }
    }

    // =========================================================================
    // 5. LIMPIEZA POST-VEGETACIÓN
    // =========================================================================

    public static void postCleanCisternaChunk(
            StructureWorldAccess world,
            BlockBox chunkBox,
            int centerX,
            int baseY,
            int centerZ
    ) {
        int minX = Math.max(centerX - TOTAL_RADIUS, chunkBox.getMinX() - 4);
        int maxX = Math.min(centerX + TOTAL_RADIUS, chunkBox.getMaxX() + 4);
        int minZ = Math.max(centerZ - TOTAL_RADIUS, chunkBox.getMinZ() - 4);
        int maxZ = Math.min(centerZ + TOTAL_RADIUS, chunkBox.getMaxZ() + 4);
        if (minX > maxX || minZ > maxZ) {
            return;
        }

        int bottomY = Math.max(world.getBottomY() + 1, baseY - 10);
        int worldTopY = world.getTopYInclusive();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        BlockState air = Blocks.AIR.getDefaultState();
        BlockState grass = Blocks.GRASS_BLOCK.getDefaultState();

        for (int wx = minX; wx <= maxX; wx++) {
            int dx = wx - centerX;
            boolean insideX = wx >= chunkBox.getMinX() && wx <= chunkBox.getMaxX();
            for (int wz = minZ; wz <= maxZ; wz++) {
                int dz = wz - centerZ;
                boolean insideChunk = insideX && wz >= chunkBox.getMinZ() && wz <= chunkBox.getMaxZ();
                if (!insideChunk && !world.isValidForSetBlock(pos.set(wx, baseY, wz))) {
                    continue;
                }
                double effectiveDist = getEffectiveEstateDistance(dx, dz);
                if (effectiveDist > TOTAL_RADIUS) {
                    continue;
                }

                int topClearY = Math.min(worldTopY, baseY + 32);
                if (effectiveDist <= ESTATE_RADIUS) {
                    boolean reservedPlinth = isReservedEntrancePlinth(dx, dz);
                    pos.set(wx, baseY, wz);
                    BlockState groundSt = world.getBlockState(pos);
                    if (groundSt.isOf(Blocks.GREEN_TERRACOTTA)) {
                        BlockState targetGround = (!reservedPlinth
                                && !(Math.abs(dx) <= 49 && Math.abs(dz) <= 35)
                                && !(dx >= -58 && dx <= -50 && Math.abs(dz) <= 5))
                                ? computeForestSurfaceGroundBlock(dx, dz)
                                : grass;
                        world.setBlockState(pos, targetGround, Block.NOTIFY_LISTENERS);
                        groundSt = targetGround;
                    }
                    boolean onSoccerPitch = Math.abs(dx) <= 48 && Math.abs(dz) <= 35;
                    if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1 && groundSt.isOf(ModBlocks.CISTERNA_HATCH)) {
                        CisternaHatchBlock.HatchPart expectedPart = CisternaHatchBlock.HatchPart.fromGridOffset(dx, dz);
                        if (groundSt.get(CisternaHatchBlock.PART) != expectedPart) {
                            world.setBlockState(pos, groundSt.with(CisternaHatchBlock.PART, expectedPart), Block.NOTIFY_LISTENERS);
                        }
                    }
                    boolean customTrunk = isCustomForestTreeColumn(dx, dz);
                    for (int y = baseY + 1; y <= topClearY; y++) {
                        pos.set(wx, y, wz);
                        BlockState st = world.getBlockState(pos);
                        if (WaystonesIntegration.isWaystoneBlock(st.getBlock())) {
                            continue;
                        }
                        if (isVineBlock(st)
                                || (st.isIn(BlockTags.LEAVES) && !isPersistentLeaf(st))
                                || (st.isIn(BlockTags.LOGS) && !customTrunk)
                                || st.isOf(Blocks.TALL_GRASS)
                                || st.isOf(Blocks.LARGE_FERN)
                                || st.isOf(Blocks.BAMBOO)
                                || st.isOf(Blocks.DEAD_BUSH)
                                || (onSoccerPitch && (st.isIn(BlockTags.FLOWERS)
                                        || st.isOf(Blocks.SHORT_GRASS)
                                        || st.isOf(Blocks.FERN)
                                        || st.getBlock() instanceof PlantBlock))) {
                            world.setBlockState(pos, air, CLEAR_FLAGS);
                        }
                    }
                    // Colocar vegetación baja del bosque después de convertir GREEN_TERRACOTTA a suelo real
                    if (insideChunk
                            && !reservedPlinth
                            && groundSt.isOf(Blocks.GRASS_BLOCK)
                            && !(Math.abs(dx) <= 49 && Math.abs(dz) <= 35)
                            && !(dx >= -58 && dx <= -50 && Math.abs(dz) <= 5)) {
                        boolean onSouthPath = dz >= 31 && dz <= 98 && Math.abs(dx - (int) Math.round(Math.sin(dz * 0.08D) * 2.5D)) <= 2;
                        boolean onNorthPath = dz <= -31 && dz >= -92 && Math.abs(dx) <= 2;
                        if (!onSouthPath && !onNorthPath) {
                            long h = coordHash(dx, dz, 77123L);
                            if ((h % 37 != 0) && (h % 13 == 0) && world.getBlockState(pos.set(wx, baseY + 1, wz)).isAir()) {
                                world.setBlockState(pos, (h % 2 == 0) ? Blocks.FERN.getDefaultState() : Blocks.SHORT_GRASS.getDefaultState(), Block.NOTIFY_LISTENERS);
                            }
                        }
                    }
                } else {
                    for (int y = bottomY; y <= topClearY; y++) {
                        pos.set(wx, y, wz);
                        BlockState st = world.getBlockState(pos);
                        if (st.isOf(Blocks.GREEN_TERRACOTTA)) {
                            world.setBlockState(pos, grass, Block.NOTIFY_LISTENERS);
                        } else if (isVineBlock(st)) {
                            world.setBlockState(pos, air, CLEAR_FLAGS);
                        }
                    }
                }
            }
        }
    }

    // =========================================================================
    // HELPERS
    // =========================================================================

    private static boolean isPerimeterFence(int dx, int dz) {
        boolean onFenceX = Math.abs(dx) == 46 && Math.abs(dz) <= 30;
        boolean onFenceZ = Math.abs(dz) == 30 && Math.abs(dx) <= 46;
        boolean gateOpening = Math.abs(dx) <= 3 && Math.abs(dz) == 30;
        return (onFenceX || onFenceZ) && !gateOpening;
    }

    private static long coordHash(int x, int z, long seed) {
        long h = seed ^ ((long) x * 341873128712L) ^ ((long) z * 132897987541L);
        h ^= (h >>> 33);
        h *= 0xff51afd7ed558ccdL;
        h ^= (h >>> 33);
        return h;
    }

    private static int findSolidGroundTopY(
            StructureWorldAccess world,
            BlockPos.Mutable pos,
            int wx,
            int wz,
            int bottomY,
            int topY,
            int fallbackY
    ) {
        for (int y = topY; y >= bottomY; y--) {
            BlockState st = world.getBlockState(pos.set(wx, y, wz));
            if (isGroundScanIgnored(st)) {
                continue;
            }
            int airBelow = 0;
            boolean floating = false;
            int checkFloor = Math.max(bottomY, y - 10);
            for (int cy = y - 1; cy >= checkFloor; cy--) {
                BlockState sub = world.getBlockState(pos.set(wx, cy, wz));
                if (sub.isAir() || sub.isIn(BlockTags.LEAVES) || isVineBlock(sub)) {
                    airBelow++;
                    if (airBelow >= 4) {
                        floating = true;
                        break;
                    }
                } else if (!isGroundScanIgnored(sub)) {
                    airBelow = 0;
                }
            }
            if (!floating) {
                return y;
            }
        }
        return fallbackY;
    }

    private static boolean isGroundScanIgnored(BlockState st) {
        return st.isAir()
                || st.isLiquid()
                || !st.getFluidState().isEmpty()
                || st.isReplaceable()
                || st.isIn(BlockTags.LEAVES)
                || st.isIn(BlockTags.LOGS)
                || st.isOf(Blocks.SNOW)
                || st.isOf(Blocks.SNOW_BLOCK)
                || isVineBlock(st)
                || isWildVegetationBlock(st);
    }

    private static void placeLootChest(
            StructureWorldAccess world,
            BlockBox chunkBox,
            BlockPos pos,
            Direction facing,
            net.minecraft.registry.RegistryKey<net.minecraft.loot.LootTable> lootTable,
            Random random
    ) {
        if (chunkBox.contains(pos)) {
            world.setBlockState(pos, Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, facing), Block.NOTIFY_LISTENERS);
            if (world.getBlockEntity(pos) instanceof LootableContainerBlockEntity chest) {
                chest.setLootTable(lootTable, random.nextLong());
            }
        }
    }

    private static void setBlock(
            StructureWorldAccess world,
            BlockBox chunkBox,
            int wx,
            int wy,
            int wz,
            BlockState state
    ) {
        if (chunkBox.contains(wx, wy, wz)) {
            world.setBlockState(new BlockPos(wx, wy, wz), state, Block.NOTIFY_LISTENERS);
        }
    }

    private static int getChunkMaxClearY(StructureWorldAccess world, Chunk chunk, int baseY) {
        int highestIdx = chunk.getHighestNonEmptySection();
        int sectionTop = highestIdx >= 0 ? (chunk.sectionIndexToCoord(highestIdx) << 4) + 15 : baseY;
        return Math.min(world.getTopYInclusive(), Math.max(baseY + 48, sectionTop));
    }

    private static boolean isPersistentLeaf(BlockState st) {
        return st.getBlock() instanceof LeavesBlock
                && st.contains(LeavesBlock.PERSISTENT)
                && st.get(LeavesBlock.PERSISTENT);
    }

    private static boolean isVineBlock(BlockState st) {
        return st.isOf(Blocks.VINE)
                || st.isOf(Blocks.CAVE_VINES)
                || st.isOf(Blocks.CAVE_VINES_PLANT)
                || st.isOf(Blocks.WEEPING_VINES)
                || st.isOf(Blocks.WEEPING_VINES_PLANT)
                || st.isOf(Blocks.TWISTING_VINES)
                || st.isOf(Blocks.TWISTING_VINES_PLANT);
    }

    private static boolean isWildVegetationBlock(BlockState st) {
        if (isPersistentLeaf(st)) {
            return false;
        }
        return st.isIn(BlockTags.LOGS)
                || st.isIn(BlockTags.LEAVES)
                || st.isOf(Blocks.SHORT_GRASS)
                || st.isOf(Blocks.TALL_GRASS)
                || st.isOf(Blocks.FERN)
                || st.isOf(Blocks.LARGE_FERN)
                || st.isOf(Blocks.BAMBOO)
                || st.isOf(Blocks.DEAD_BUSH);
    }
}
