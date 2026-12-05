package pruebano1.modid.world;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.EndRodBlock;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.structure.StructureContext;
import net.minecraft.structure.StructurePiece;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.compat.WaystonesIntegration;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Generación y estructura del mundo. */
public class AntiLonTerryDungeonPiece extends StructurePiece {

    public static final int ESPLANADE_HALF_SPAN = 28; // 57x57 explanada central
    public static final int BARRIER_HEIGHT = 18;
    public static final int VOID_BASIN_RADIUS = 112;

    private static final int CLEAR_FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS;

    /** Evalúa o resuelve información del estado actual. */
    private static final BlockState[] CUBE_PALETTE = new BlockState[]{
            Blocks.SMOOTH_QUARTZ.getDefaultState(),
            Blocks.PURPUR_BLOCK.getDefaultState(),
            Blocks.PEARLESCENT_FROGLIGHT.getDefaultState(),
            Blocks.PINK_CONCRETE.getDefaultState(),
            Blocks.VERDANT_FROGLIGHT.getDefaultState(),
            Blocks.MAGENTA_CONCRETE.getDefaultState()
    };

    private static final Map<String, DungeonLayout> LAYOUT_CACHE = new ConcurrentHashMap<>();

    private enum CubeStyle {
        SOLID,
        HOLLOW_FRAME,
        TILTED,
        ENTRY_MONOLITH
    }

    private record CubeSpec(
            double cx,
            double cy,
            double cz,
            int size,
            CubeStyle style,
            BlockState material,
            double rotX,
            double rotY,
            double rotZ,
            int minX,
            int minY,
            int minZ,
            int maxX,
            int maxY,
            int maxZ
    ) {
    }

    private record ParkourJump(
            int cx,
            int topY,
            int cz,
            int size,
            BlockState material
    ) {
        int halfFloor() {
            return (size - 1) / 2;
        }

        int halfCeil() {
            return size / 2;
        }
    }

    private record DungeonLayout(
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor,
            List<CubeSpec> decorativeCubes,
            CubeSpec entryCube,
            List<ParkourJump> parkourJumps,
            double entryAngle,
            double bridgeStartDist,
            double bridgeEndDist
    ) {
    }

    private final int centerX;
    private final int baseY;
    private final int centerZ;
    private final int islandX;
    private final int islandY;
    private final int islandZ;
    private final boolean artificialIsland;

    public AntiLonTerryDungeonPiece(AntiLonTerryDungeonStructure.AntiArenaAnchor anchor) {
        super(
                ModStructures.ANTI_LON_TERRY_DUNGEON_PIECE,
                0,
                new BlockBox(
                        anchor.centerX() - 240,
                        0,
                        anchor.centerZ() - 240,
                        anchor.centerX() + 240,
                        145,
                        anchor.centerZ() + 240
                )
        );
        this.centerX = anchor.centerX();
        this.baseY = anchor.baseY();
        this.centerZ = anchor.centerZ();
        this.islandX = anchor.islandX();
        this.islandY = anchor.islandY();
        this.islandZ = anchor.islandZ();
        this.artificialIsland = anchor.artificialIsland();
        this.setOrientation(Direction.SOUTH);
    }

    public AntiLonTerryDungeonPiece(StructureContext context, NbtCompound nbt) {
        super(ModStructures.ANTI_LON_TERRY_DUNGEON_PIECE, nbt);
        this.centerX = nbt.getInt("CenterX");
        this.baseY = nbt.getInt("BaseY");
        this.centerZ = nbt.getInt("CenterZ");
        this.islandX = nbt.getInt("IslandX");
        this.islandY = nbt.getInt("IslandY");
        this.islandZ = nbt.getInt("IslandZ");
        this.artificialIsland = nbt.getBoolean("ArtificialIsland");
    }

    @Override
    protected void writeNbt(StructureContext context, NbtCompound nbt) {
        nbt.putInt("CenterX", this.centerX);
        nbt.putInt("BaseY", this.baseY);
        nbt.putInt("CenterZ", this.centerZ);
        nbt.putInt("IslandX", this.islandX);
        nbt.putInt("IslandY", this.islandY);
        nbt.putInt("IslandZ", this.islandZ);
        nbt.putBoolean("ArtificialIsland", this.artificialIsland);
    }

    public static void clearLayoutCache() {
        LAYOUT_CACHE.clear();
    }

    public static BlockPos getParkourFinalJumpPos(AntiLonTerryDungeonStructure.AntiArenaAnchor anchor) {
        DungeonLayout layout = getOrBuildLayout(anchor);
        List<ParkourJump> jumps = layout.parkourJumps();
        if (jumps.isEmpty()) {
            return new BlockPos(anchor.centerX(), anchor.baseY() + 2, anchor.centerZ() + ESPLANADE_HALF_SPAN + 4);
        }
        ParkourJump last = jumps.get(jumps.size() - 1);
        return new BlockPos(last.cx(), last.topY() + 1, last.cz());
    }

    private static DungeonLayout getOrBuildLayout(AntiLonTerryDungeonStructure.AntiArenaAnchor anchor) {
        String key = anchor.centerX() + ":" + anchor.baseY() + ":" + anchor.centerZ()
                + ":" + anchor.islandX() + ":" + anchor.islandY() + ":" + anchor.islandZ()
                + ":" + anchor.artificialIsland();
        return LAYOUT_CACHE.computeIfAbsent(key, k -> buildLayout(anchor));
    }

    private static DungeonLayout buildLayout(AntiLonTerryDungeonStructure.AntiArenaAnchor anchor) {
        int cx = anchor.centerX();
        int by = anchor.baseY();
        int cz = anchor.centerZ();

        double dxI = anchor.islandX() - cx;
        double dzI = anchor.islandZ() - cz;
        double distToIsland = Math.max(125.0D, Math.hypot(dxI, dzI));
        double angle = Math.atan2(dzI, dxI);
        double ux = Math.cos(angle);
        double uz = Math.sin(angle);

        // Control de cámara y cinemática
        double entryDist = 88.0D;
        int eSize = 19;
        int eHalf = eSize / 2; // 9
        double eCx = Math.round(cx + ux * entryDist);
        double eCz = Math.round(cz + uz * entryDist);
        double eCy = (by + 6) - eHalf; // top = by + 6, bottom = by - 12
        CubeSpec entryCube = new CubeSpec(
                eCx, eCy, eCz, eSize, CubeStyle.ENTRY_MONOLITH, CUBE_PALETTE[0],
                0.0D, 0.0D, 0.0D,
                (int) Math.floor(eCx) - eHalf - 1, (int) Math.floor(eCy) - eHalf - 1, (int) Math.floor(eCz) - eHalf - 1,
                (int) Math.ceil(eCx) + eHalf + 1, (int) Math.ceil(eCy) + eHalf + 1, (int) Math.ceil(eCz) + eHalf + 1
        );

        // Sección auxiliar
        // Definición de bloques
        List<ParkourJump> parkour = new ArrayList<>();
        int[] jumpSizes = {5, 4, 5, 4, 5, 4, 5, 4, 4, 5};
        int[] jumpHeights = {by + 6, by + 5, by + 5, by + 4, by + 4, by + 3, by + 3, by + 2, by + 2, by + 1};

        int prevCx = (int) Math.round(eCx - ux * (eHalf - 1));
        int prevCz = (int) Math.round(eCz - uz * (eHalf - 1));
        int prevHalfFloor = 1;
        int prevHalfCeil = 1;

        for (int i = 0; i < jumpSizes.length; i++) {
            double frac = (i + 1) / (double) jumpSizes.length;
            double targetR = MathHelper.lerp(frac, entryDist - eHalf - 3.5D, ESPLANADE_HALF_SPAN + 4.3D);
            double theta = angle + (i + 1) * 0.062D;
            double dirX = cx + Math.cos(theta) * targetR - prevCx;
            double dirZ = cz + Math.sin(theta) * targetR - prevCz;
            double dirLen = Math.max(1.0E-4D, Math.hypot(dirX, dirZ));
            double sx = dirX / dirLen;
            double sz = dirZ / dirLen;

            int curSize = jumpSizes[i];
            int curHalfFloor = (curSize - 1) / 2;
            int curHalfCeil = curSize / 2;

            int bestPx = (int) Math.round(prevCx + sx * 6.0D);
            int bestPz = (int) Math.round(prevCz + sz * 6.0D);
            double bestErr = Double.MAX_VALUE;
            for (double step = 3.5D; step <= 9.5D; step += 0.35D) {
                int candX = (int) Math.round(prevCx + sx * step);
                int candZ = (int) Math.round(prevCz + sz * step);
                double gap = boxHorizontalGap(
                        prevCx - prevHalfFloor, prevCx + prevHalfCeil + 1,
                        prevCz - prevHalfFloor, prevCz + prevHalfCeil + 1,
                        candX - curHalfFloor, candX + curHalfCeil + 1,
                        candZ - curHalfFloor, candZ + curHalfCeil + 1
                );
                if (gap >= 1.5D && gap <= 2.75D) {
                    double err = Math.abs(gap - 2.15D);
                    if (err < bestErr) {
                        bestErr = err;
                        bestPx = candX;
                        bestPz = candZ;
                    }
                }
            }

            // Definición de bloques
            if (i == jumpSizes.length - 1) {
                double exGap = boxHorizontalGap(
                        cx - ESPLANADE_HALF_SPAN, cx + ESPLANADE_HALF_SPAN + 1,
                        cz - ESPLANADE_HALF_SPAN, cz + ESPLANADE_HALF_SPAN + 1,
                        bestPx - curHalfFloor, bestPx + curHalfCeil + 1,
                        bestPz - curHalfFloor, bestPz + curHalfCeil + 1
                );
                if (exGap < 1.6D || exGap > 2.8D) {
                    double toCenterLen = Math.max(1.0D, Math.hypot(bestPx - cx, bestPz - cz));
                    double rx = (bestPx - cx) / toCenterLen;
                    double rz = (bestPz - cz) / toCenterLen;
                    for (double dist = ESPLANADE_HALF_SPAN + 3.0D; dist <= ESPLANADE_HALF_SPAN + 14.0D; dist += 0.4D) {
                        int candX = (int) Math.round(cx + rx * dist);
                        int candZ = (int) Math.round(cz + rz * dist);
                        double gEsp = boxHorizontalGap(
                                cx - ESPLANADE_HALF_SPAN, cx + ESPLANADE_HALF_SPAN + 1,
                                cz - ESPLANADE_HALF_SPAN, cz + ESPLANADE_HALF_SPAN + 1,
                                candX - curHalfFloor, candX + curHalfCeil + 1,
                                candZ - curHalfFloor, candZ + curHalfCeil + 1
                        );
                        if (gEsp >= 1.8D && gEsp <= 2.6D) {
                            bestPx = candX;
                            bestPz = candZ;
                            break;
                        }
                    }
                }
            }

            BlockState mat = CUBE_PALETTE[(i + 1) % CUBE_PALETTE.length];
            parkour.add(new ParkourJump(bestPx, jumpHeights[i], bestPz, curSize, mat));
            prevCx = bestPx;
            prevCz = bestPz;
            prevHalfFloor = curHalfFloor;
            prevHalfCeil = curHalfCeil;
        }

        // Sección auxiliar
        List<CubeSpec> decoCubes = new ArrayList<>();
        long rngState = (cx * 341873128712L) ^ (cz * 132897987541L) ^ 0x5A17E903L;
        java.util.Random rng = new java.util.Random(rngState);

        double bridgeStartDist = distToIsland - 4.0D;
        double bridgeEndDist = entryDist + eHalf - 1.0D;

        int attempts = 0;
        int targetCount = 78;
        while (decoCubes.size() < targetCount && attempts < 1400) {
            attempts++;
            int countSoFar = decoCubes.size();
            boolean colossal = countSoFar < 16;
            boolean medium = countSoFar >= 16 && countSoFar < 42;

            int size;
            double rMin, rMax;
            int yMin, yMax;
            if (colossal) {
                size = 15 + rng.nextInt(10); // 15..24
                rMin = 50.0D;
                rMax = 96.0D;
                yMin = by - 14;
                yMax = by + 26;
            } else if (medium) {
                size = 7 + rng.nextInt(6); // 7..12
                rMin = 42.0D;
                rMax = 98.0D;
                yMin = by - 17;
                yMax = by + 31;
            } else {
                size = 3 + rng.nextInt(3); // 3..5
                rMin = 37.0D;
                rMax = 104.0D;
                yMin = by - 18;
                yMax = by + 34;
            }

            double cAngle = rng.nextDouble() * Math.PI * 2.0D;
            double dist = rMin + rng.nextDouble() * (rMax - rMin);
            double candidateX = cx + Math.cos(cAngle) * dist;
            double candidateZ = cz + Math.sin(cAngle) * dist;
            double candidateY = yMin + rng.nextDouble() * (yMax - yMin);

            double pad = size * 0.72D;
            // Reglas de protección
            if (Math.abs(candidateX - cx) < ESPLANADE_HALF_SPAN + pad + 4.0D
                    && Math.abs(candidateZ - cz) < ESPLANADE_HALF_SPAN + pad + 4.0D) {
                continue;
            }
            // Mantener libre el corredor del Gran Puente y el Cubo de Entrada #0
            if (isNearSegment(candidateX, candidateZ, cx + ux * 68.0D, cz + uz * 68.0D, anchor.islandX(), anchor.islandZ(), pad + 16.0D)) {
                continue;
            }
            // Mantener despejado todo el recorrido de los cubos del parkour
            boolean blocksParkour = false;
            for (ParkourJump pj : parkour) {
                double dxp = candidateX - pj.cx();
                double dzp = candidateZ - pj.cz();
                double minClearHoriz = pj.size() * 0.5D + pad + 3.2D;
                if (dxp * dxp + dzp * dzp < minClearHoriz * minClearHoriz
                        && candidateY + pad >= pj.topY() - 3.0D
                        && candidateY - pad <= pj.topY() + 7.5D) {
                    blocksParkour = true;
                    break;
                }
            }
            if (blocksParkour) {
                continue;
            }
            // Evitar superposición fuerte entre cubos gigantes
            if (colossal) {
                boolean overlapsColossus = false;
                for (CubeSpec existing : decoCubes) {
                    if (existing.size() < 13) {
                        continue;
                    }
                    double d = Math.hypot(candidateX - existing.cx(), candidateZ - existing.cz());
                    if (d < (size + existing.size()) * 0.52D && Math.abs(candidateY - existing.cy()) < (size + existing.size()) * 0.48D) {
                        overlapsColossus = true;
                        break;
                    }
                }
                if (overlapsColossus) {
                    continue;
                }
            }

            CubeStyle style;
            double rx = 0.0D, ry = 0.0D, rz = 0.0D;
            if (colossal) {
                int roll = rng.nextInt(10);
                if (roll < 3) {
                    style = CubeStyle.HOLLOW_FRAME;
                } else if (roll < 6) {
                    style = CubeStyle.TILTED;
                    rx = Math.toRadians((rng.nextBoolean() ? 1 : -1) * (18.0D + rng.nextDouble() * 14.0D));
                    ry = Math.toRadians((rng.nextDouble() - 0.5D) * 54.0D);
                    rz = Math.toRadians((rng.nextBoolean() ? 1 : -1) * (14.0D + rng.nextDouble() * 16.0D));
                } else {
                    style = CubeStyle.SOLID;
                }
            } else if (medium && rng.nextInt(3) == 0) {
                style = CubeStyle.TILTED;
                rx = Math.toRadians((rng.nextBoolean() ? 1 : -1) * (16.0D + rng.nextDouble() * 14.0D));
                ry = Math.toRadians((rng.nextDouble() - 0.5D) * 50.0D);
                rz = Math.toRadians((rng.nextBoolean() ? 1 : -1) * (12.0D + rng.nextDouble() * 16.0D));
            } else {
                style = CubeStyle.SOLID;
            }

            // Sección auxiliar
            int preferredIdx = rng.nextInt(CUBE_PALETTE.length);
            BlockState chosenMat = pickContrastingMaterial(preferredIdx, candidateX, candidateY, candidateZ, decoCubes);

            int boundHalf = (style == CubeStyle.TILTED) ? (int) Math.ceil(size * 0.88D) : (size / 2 + 1);
            int cbx = (int) Math.round(candidateX);
            int cby = (int) Math.round(candidateY);
            int cbz = (int) Math.round(candidateZ);
            decoCubes.add(new CubeSpec(
                    cbx, cby, cbz, size, style, chosenMat, rx, ry, rz,
                    cbx - boundHalf, cby - boundHalf, cbz - boundHalf,
                    cbx + boundHalf, cby + boundHalf, cbz + boundHalf
            ));
        }

        return new DungeonLayout(anchor, decoCubes, entryCube, parkour, angle, bridgeStartDist, bridgeEndDist);
    }

    private static BlockState pickContrastingMaterial(
            int startIdx,
            double x,
            double y,
            double z,
            List<CubeSpec> existing
    ) {
        for (int attempt = 0; attempt < CUBE_PALETTE.length; attempt++) {
            BlockState candidate = CUBE_PALETTE[(startIdx + attempt) % CUBE_PALETTE.length];
            boolean conflict = false;
            for (CubeSpec c : existing) {
                double dist = Math.hypot(x - c.cx(), z - c.cz());
                if (dist < (c.size() * 0.7D + 10.0D) && Math.abs(y - c.cy()) < 16.0D && c.material().equals(candidate)) {
                    conflict = true;
                    break;
                }
            }
            if (!conflict) {
                return candidate;
            }
        }
        return CUBE_PALETTE[startIdx % CUBE_PALETTE.length];
    }

    private static boolean isNearSegment(double px, double pz, double ax, double az, double bx, double bz, double threshold) {
        double vx = bx - ax;
        double vz = bz - az;
        double wx = px - ax;
        double wz = pz - az;
        double lenSq = vx * vx + vz * vz;
        double proj = lenSq > 1.0E-4D ? MathHelper.clamp((wx * vx + wz * vz) / lenSq, 0.0D, 1.0D) : 0.0D;
        double nx = ax + proj * vx;
        double nz = az + proj * vz;
        return Math.hypot(px - nx, pz - nz) <= threshold;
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
        AntiLonTerryDungeonStructure.AntiArenaAnchor anchor = new AntiLonTerryDungeonStructure.AntiArenaAnchor(
                this.centerX >> 4,
                this.baseY,
                this.centerZ >> 4,
                this.islandX,
                this.islandY,
                this.islandZ,
                this.artificialIsland
        );
        generateChunkForDungeon(world, chunkBox, anchor, false);
    }

    public static void generateChunkForDungeon(
            StructureWorldAccess world,
            BlockBox chunkBox,
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor,
            boolean overwriteExisting
    ) {
        DungeonLayout layout = getOrBuildLayout(anchor);
        int chunkMinX = chunkBox.getMinX();
        int chunkMaxX = chunkBox.getMaxX();
        int chunkMinZ = chunkBox.getMinZ();
        int chunkMaxZ = chunkBox.getMaxZ();
        int cx = anchor.centerX();
        int by = anchor.baseY();
        int cz = anchor.centerZ();

        Chunk targetChunk = overwriteExisting ? null : world.getChunk(chunkMinX >> 4, chunkMinZ >> 4);
        BlockPos.Mutable mutable = new BlockPos.Mutable();

        // Sección auxiliar
        clearVoidBasinInChunk(world, targetChunk, mutable, chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ, anchor, overwriteExisting);

        carveIslandPlazaInChunk(world, targetChunk, mutable, chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ, anchor, overwriteExisting);

        buildGrandBridgeInChunk(world, targetChunk, mutable, chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ, layout, overwriteExisting);

        // Mantenimiento periódico de chunks
        if (intersectsHorizontal(layout.entryCube(), chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ)) {
            stampCubeInChunk(world, targetChunk, mutable, layout.entryCube(), chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ, layout, overwriteExisting);
        }
        for (CubeSpec cube : layout.decorativeCubes()) {
            if (intersectsHorizontal(cube, chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ)) {
                stampCubeInChunk(world, targetChunk, mutable, cube, chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ, layout, overwriteExisting);
            }
        }

        // Generar los 11 cubos del parkour
        for (ParkourJump jump : layout.parkourJumps()) {
            int x0 = jump.cx() - jump.halfFloor();
            int x1 = jump.cx() + jump.halfCeil();
            int z0 = jump.cz() - jump.halfFloor();
            int z1 = jump.cz() + jump.halfCeil();
            if (x1 < chunkMinX || x0 > chunkMaxX || z1 < chunkMinZ || z0 > chunkMaxZ) {
                continue;
            }
            int y0 = jump.topY() - jump.size() + 1;
            int y1 = jump.topY();
            for (int x = Math.max(chunkMinX, x0); x <= Math.min(chunkMaxX, x1); x++) {
                for (int z = Math.max(chunkMinZ, z0); z <= Math.min(chunkMaxZ, z1); z++) {
                    for (int y = y0; y <= y1; y++) {
                        setDungeonBlock(world, targetChunk, mutable.set(x, y, z), jump.material(), overwriteExisting);
                    }
                    // Despejar corredor aéreo encima de cada cubo de parkour
                    for (int y = y1 + 1; y <= y1 + 6; y++) {
                        setDungeonBlock(world, targetChunk, mutable.set(x, y, z), Blocks.AIR.getDefaultState(), overwriteExisting);
                    }
                }
            }
        }

        // Sección auxiliar
        int exMinX = cx - ESPLANADE_HALF_SPAN;
        int exMaxX = cx + ESPLANADE_HALF_SPAN;
        int exMinZ = cz - ESPLANADE_HALF_SPAN;
        int exMaxZ = cz + ESPLANADE_HALF_SPAN;
        if (exMaxX >= chunkMinX && exMinX <= chunkMaxX && exMaxZ >= chunkMinZ && exMinZ <= chunkMaxZ) {
            BlockState esplanadeState = Blocks.END_STONE_BRICKS.getDefaultState();
            BlockState air = Blocks.AIR.getDefaultState();
            for (int x = Math.max(chunkMinX, exMinX); x <= Math.min(chunkMaxX, exMaxX); x++) {
                int ax = Math.abs(x - cx);
                for (int z = Math.max(chunkMinZ, exMinZ); z <= Math.min(chunkMaxZ, exMaxZ); z++) {
                    int az = Math.abs(z - cz);
                    int cheb = Math.max(ax, az);
                    int minY = esplanadeMinY(by, cheb);
                    for (int y = minY; y <= by; y++) {
                        setDungeonBlock(world, targetChunk, mutable.set(x, y, z), esplanadeState, overwriteExisting);
                    }
                    for (int y = by + 1; y <= by + BARRIER_HEIGHT; y++) {
                        setDungeonBlock(world, targetChunk, mutable.set(x, y, z), air, overwriteExisting);
                    }
                }
            }
        }

        // Aplicar ediciones personalizadas guardadas de Zona Anti antes del Waystone
        AntiLonTerryDungeonCustomEdits.applyCustomChunkIfPresent(world, chunkBox, anchor);

        // Waystone en el cabezal del puente si el chunk corresponde
        BlockPos wayPos = anchor.bridgeWaystonePos();
        if (wayPos.getX() >= chunkMinX && wayPos.getX() <= chunkMaxX
                && wayPos.getZ() >= chunkMinZ && wayPos.getZ() <= chunkMaxZ) {
            setDungeonBlock(world, targetChunk, mutable.set(wayPos.getX(), wayPos.getY() - 1, wayPos.getZ()),
                    Blocks.PURPUR_PILLAR.getDefaultState(), overwriteExisting);
            if (!overwriteExisting) {
                setDungeonBlock(world, targetChunk, mutable.set(wayPos), Blocks.AIR.getDefaultState(), false);
            }
            if (world instanceof net.minecraft.server.world.ServerWorld sw) {
                WaystonesIntegration.ensureSafeZoneEntranceWaystone(sw, wayPos, Direction.SOUTH, "Zona Anti - Puente");
            }
        }
    }

    private static int esplanadeMinY(int by, int cheb) {
        if (cheb <= 10) {
            return by - 6;
        }
        if (cheb <= 18) {
            return by - 5;
        }
        if (cheb <= 24) {
            return by - 4;
        }
        return by - 3;
    }

    /** Reconstruye el suelo y despeja hielo/nieve/daños sobre la explanada tras el combate contra clones Anti. */
    public static void rebuildEsplanadePlatform(ServerWorld world, AntiLonTerryDungeonStructure.AntiArenaAnchor anchor) {
        if (world == null || anchor == null) {
            return;
        }
        int cx = anchor.centerX();
        int by = anchor.baseY();
        int cz = anchor.centerZ();
        int exMinX = cx - ESPLANADE_HALF_SPAN;
        int exMaxX = cx + ESPLANADE_HALF_SPAN;
        int exMinZ = cz - ESPLANADE_HALF_SPAN;
        int exMaxZ = cz + ESPLANADE_HALF_SPAN;

        BlockState esplanadeState = Blocks.END_STONE_BRICKS.getDefaultState();
        BlockState air = Blocks.AIR.getDefaultState();
        BlockPos.Mutable mutable = new BlockPos.Mutable();

        for (int x = exMinX; x <= exMaxX; x++) {
            int ax = Math.abs(x - cx);
            for (int z = exMinZ; z <= exMaxZ; z++) {
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    continue;
                }
                int az = Math.abs(z - cz);
                int minY = esplanadeMinY(by, Math.max(ax, az));
                for (int y = minY; y <= by; y++) {
                    mutable.set(x, y, z);
                    BlockState cur = world.getBlockState(mutable);
                    if (cur.isOf(ModBlocks.ANTI_FORCE_FIELD) || WaystonesIntegration.isWaystoneBlock(cur.getBlock())) {
                        continue;
                    }
                    if (cur != esplanadeState) {
                        if (cur.hasBlockEntity()) {
                            world.getChunk(mutable).removeBlockEntity(mutable);
                        }
                        world.setBlockState(mutable, esplanadeState, CLEAR_FLAGS);
                    }
                }
                for (int y = by + 1; y <= by + BARRIER_HEIGHT; y++) {
                    mutable.set(x, y, z);
                    BlockState cur = world.getBlockState(mutable);
                    if (cur.isOf(ModBlocks.ANTI_FORCE_FIELD) || WaystonesIntegration.isWaystoneBlock(cur.getBlock())) {
                        continue;
                    }
                    if (!cur.isAir()) {
                        if (cur.hasBlockEntity()) {
                            world.getChunk(mutable).removeBlockEntity(mutable);
                        }
                        world.setBlockState(mutable, air, CLEAR_FLAGS);
                    }
                }
            }
        }

        int minCx = exMinX >> 4;
        int maxCx = exMaxX >> 4;
        int minCz = exMinZ >> 4;
        int maxCz = exMaxZ >> 4;
        int bottomY = world.getBottomY();
        int topY = world.getTopYInclusive();
        for (int chunkX = minCx; chunkX <= maxCx; chunkX++) {
            for (int chunkZ = minCz; chunkZ <= maxCz; chunkZ++) {
                if (!world.isChunkLoaded(chunkX, chunkZ)) {
                    continue;
                }
                BlockBox chunkBox = new BlockBox(
                        chunkX << 4, bottomY, chunkZ << 4,
                        (chunkX << 4) + 15, topY, (chunkZ << 4) + 15
                );
                AntiLonTerryDungeonCustomEdits.applyCustomChunkIfPresent(world, chunkBox, anchor);
            }
        }

        for (int x = exMinX; x <= exMaxX; x += 4) {
            for (int z = exMinZ; z <= exMaxZ; z += 4) {
                world.spawnParticles(ParticleTypes.END_ROD, x + 0.5D, by + 1.15D, z + 0.5D,
                        1, 0.25D, 0.15D, 0.25D, 0.02D);
            }
        }
        world.playSound(null, cx + 0.5D, by + 1.5D, cz + 0.5D,
                SoundEvents.BLOCK_END_PORTAL_FRAME_FILL, SoundCategory.BLOCKS, 1.3F, 1.15F);
    }

    private static void clearVoidBasinInChunk(
            StructureWorldAccess world,
            Chunk targetChunk,
            BlockPos.Mutable mutable,
            int chunkMinX,
            int chunkMaxX,
            int chunkMinZ,
            int chunkMaxZ,
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor,
            boolean overwriteExisting
    ) {
        int cx = anchor.centerX();
        int cz = anchor.centerZ();
        int ix = anchor.islandX();
        int iz = anchor.islandZ();
        int maxDistSq = VOID_BASIN_RADIUS * VOID_BASIN_RADIUS;
        int chunkCornerDistSq = minDistSqToPoint(chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ, cx, cz);
        if (chunkCornerDistSq > maxDistSq) {
            return;
        }
        BlockState air = Blocks.AIR.getDefaultState();
        for (int x = chunkMinX; x <= chunkMaxX; x++) {
            for (int z = chunkMinZ; z <= chunkMaxZ; z++) {
                double dSq = (double) (x - cx) * (x - cx) + (double) (z - cz) * (z - cz);
                if (dSq > maxDistSq) {
                    continue;
                }
                double dIslSq = (double) (x - ix) * (x - ix) + (double) (z - iz) * (z - iz);
                if (dIslSq <= 24.0D * 24.0D) {
                    continue;
                }
                for (int y = 24; y <= 110; y++) {
                    mutable.set(x, y, z);
                    BlockState existing = world.getBlockState(mutable);
                    if (!existing.isAir() && (existing.isOf(Blocks.END_STONE)
                            || existing.isOf(Blocks.CHORUS_PLANT)
                            || existing.isOf(Blocks.CHORUS_FLOWER))) {
                        setDungeonBlock(world, targetChunk, mutable, air, overwriteExisting);
                    }
                }
            }
        }
    }

    private static void carveIslandPlazaInChunk(
            StructureWorldAccess world,
            Chunk targetChunk,
            BlockPos.Mutable mutable,
            int chunkMinX,
            int chunkMaxX,
            int chunkMinZ,
            int chunkMaxZ,
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor,
            boolean overwriteExisting
    ) {
        int ix = anchor.islandX();
        int iy = anchor.islandY();
        int iz = anchor.islandZ();
        int radius = anchor.artificialIsland() ? 19 : 15;
        if (ix + radius < chunkMinX || ix - radius > chunkMaxX || iz + radius < chunkMinZ || iz - radius > chunkMaxZ) {
            return;
        }

        double ux = anchor.bridgeDirX();
        double uz = anchor.bridgeDirZ();
        double px = -uz;
        double pz = ux;
        BlockPos wayPos = anchor.bridgeWaystonePos();

        BlockState endStone = Blocks.END_STONE.getDefaultState();
        BlockState bricks = Blocks.END_STONE_BRICKS.getDefaultState();
        BlockState purpurPillar = Blocks.PURPUR_PILLAR.getDefaultState();
        BlockState quartz = Blocks.SMOOTH_QUARTZ.getDefaultState();
        BlockState blackstone = Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState();
        BlockState chiseledBlackstone = Blocks.CHISELED_POLISHED_BLACKSTONE.getDefaultState();
        BlockState blackstoneWall = Blocks.POLISHED_BLACKSTONE_BRICK_WALL.getDefaultState();
        BlockState cryingObsidian = Blocks.CRYING_OBSIDIAN.getDefaultState();
        BlockState froglight = Blocks.PEARLESCENT_FROGLIGHT.getDefaultState();
        BlockState verdantFroglight = Blocks.VERDANT_FROGLIGHT.getDefaultState();
        BlockState seaLantern = Blocks.SEA_LANTERN.getDefaultState();
        BlockState endRodUp = Blocks.END_ROD.getDefaultState().with(EndRodBlock.FACING, Direction.UP);
        BlockState air = Blocks.AIR.getDefaultState();

        for (int x = Math.max(chunkMinX, ix - radius); x <= Math.min(chunkMaxX, ix + radius); x++) {
            for (int z = Math.max(chunkMinZ, iz - radius); z <= Math.min(chunkMaxZ, iz + radius); z++) {
                double dx = (x + 0.5D) - (ix + 0.5D);
                double dz = (z + 0.5D) - (iz + 0.5D);
                double dist = Math.hypot(dx, dz);
                double alongIsl = dx * ux + dz * uz;
                double latIsl = dx * px + dz * pz;
                double absLat = Math.abs(latIsl);
                double wayDist = Math.hypot(x - wayPos.getX(), z - wayPos.getZ());
                boolean nearWaystone = wayDist <= 2.4D;

                if (anchor.artificialIsland() && dist <= 18.0D) {
                    int depth = Math.max(1, (int) Math.round(9.0D * (1.0D - dist / 18.5D)));
                    for (int y = iy - depth; y <= iy - 1; y++) {
                        BlockState sub = (y == iy - 1 && dist <= 13.5D && dist > 11.2D) ? blackstone : endStone;
                        setDungeonBlock(world, targetChunk, mutable.set(x, y, z), sub, overwriteExisting);
                    }
                    if (dist > 12.5D) {
                        setDungeonBlock(world, targetChunk, mutable.set(x, iy, z), endStone, overwriteExisting);
                    }
                }

                // Plaza circular/octogonal monumental de llegada (radio 12.5 + esquinas de torres)
                boolean isPylonZone = alongIsl >= -10.8D && alongIsl <= -7.8D && absLat >= 5.2D && absLat <= 7.2D;
                if (dist <= 12.5D || isPylonZone) {
                    setDungeonBlock(
                            world,
                            targetChunk,
                            mutable.set(x, iy - 1, z),
                            (isPylonZone || dist >= 10.2D) ? blackstone : endStone,
                            overwriteExisting
                    );
                    for (int y = iy + 1; y <= iy + 11; y++) {
                        setDungeonBlock(world, targetChunk, mutable.set(x, y, z), air, overwriteExisting);
                    }

                    BlockState floorState;
                    if (nearWaystone) {
                        floorState = wayDist <= 1.1D ? chiseledBlackstone : purpurPillar;
                    } else if (isPylonZone && dist > 12.5D) {
                        floorState = blackstone;
                    } else if (dist <= 3.2D) {
                        if (dist <= 1.1D) {
                            floorState = froglight;
                        } else if (dist <= 2.2D) {
                            floorState = cryingObsidian;
                        } else {
                            floorState = chiseledBlackstone;
                        }
                    } else if (dist <= 9.2D) {
                        boolean mainAxis = Math.abs(alongIsl) <= 1.25D || absLat <= 1.25D;
                        boolean diagAxis = Math.abs(Math.abs(alongIsl) - absLat) <= 1.15D;
                        if (mainAxis) {
                            floorState = quartz;
                        } else if (diagAxis) {
                            floorState = purpurPillar;
                        } else {
                            floorState = bricks;
                        }
                    } else {
                        boolean lanternRing = dist >= 9.6D && dist <= 10.8D && (Math.abs(alongIsl) <= 1.2D || absLat <= 1.2D);
                        floorState = lanternRing ? seaLantern : blackstone;
                    }
                    setDungeonBlock(world, targetChunk, mutable.set(x, iy, z), floorState, overwriteExisting);

                    if (nearWaystone) {
                        continue;
                    }

                    // Parapeto perimetral dejando accesos amplios hacia el puente y hacia la isla
                    boolean bridgeGateGap = alongIsl < -3.5D && absLat <= 5.5D;
                    boolean islandExitGap = alongIsl > 4.0D && absLat <= 5.8D;

                    if (isPylonZone) {
                        double pylonLocalAlong = Math.abs(alongIsl + 9.3D);
                        double pylonLocalLat = Math.abs(absLat - 6.2D);
                        boolean innerCore = pylonLocalAlong <= 0.65D && pylonLocalLat <= 0.65D;
                        for (int h = 1; h <= 9; h++) {
                            BlockState mat;
                            if (h <= 2) {
                                mat = (h == 1 && !innerCore) ? cryingObsidian : blackstone;
                            } else if (h == 3 || h == 7) {
                                mat = innerCore ? froglight : quartz;
                            } else if (h <= 6) {
                                mat = innerCore ? purpurPillar : (pylonLocalAlong > 0.95D ? quartz : blackstone);
                            } else {
                                mat = blackstone;
                            }
                            setDungeonBlock(world, targetChunk, mutable.set(x, iy + h, z), mat, overwriteExisting);
                        }
                        if (innerCore) {
                            setDungeonBlock(world, targetChunk, mutable.set(x, iy + 10, z), froglight, overwriteExisting);
                            setDungeonBlock(world, targetChunk, mutable.set(x, iy + 11, z), endRodUp, overwriteExisting);
                        }
                    } else if (dist >= 11.2D && dist <= 12.35D && !bridgeGateGap && !islandExitGap) {
                        boolean post = Math.abs(Math.abs(alongIsl) - absLat) <= 0.95D
                                || (Math.abs(alongIsl) <= 6.2D && Math.abs(alongIsl) >= 5.1D && alongIsl > 0.0D);
                        if (post) {
                            setDungeonBlock(world, targetChunk, mutable.set(x, iy + 1, z), blackstone, overwriteExisting);
                            setDungeonBlock(world, targetChunk, mutable.set(x, iy + 2, z), verdantFroglight, overwriteExisting);
                            setDungeonBlock(world, targetChunk, mutable.set(x, iy + 3, z), endRodUp, overwriteExisting);
                        } else {
                            setDungeonBlock(world, targetChunk, mutable.set(x, iy + 1, z), blackstoneWall, overwriteExisting);
                        }
                    }

                    // Arco superior conectando ambas torres sobre el umbral del puente
                    if (alongIsl >= -10.3D && alongIsl <= -8.3D && absLat <= 5.3D) {
                        double normLat = absLat / 5.4D;
                        int archBottomY = iy + 7 + (int) Math.round((1.0D - normLat * normLat) * 2.2D);
                        int archTopY = archBottomY + 2;
                        for (int ay = archBottomY; ay <= archTopY; ay++) {
                            BlockState archMat;
                            if (absLat <= 1.2D) {
                                archMat = (ay == archBottomY) ? froglight : cryingObsidian;
                            } else if (ay == archTopY) {
                                archMat = quartz;
                            } else {
                                archMat = blackstone;
                            }
                            setDungeonBlock(world, targetChunk, mutable.set(x, ay, z), archMat, overwriteExisting);
                        }
                    }
                }
            }
        }
    }

    private static void buildGrandBridgeInChunk(
            StructureWorldAccess world,
            Chunk targetChunk,
            BlockPos.Mutable mutable,
            int chunkMinX,
            int chunkMaxX,
            int chunkMinZ,
            int chunkMaxZ,
            DungeonLayout layout,
            boolean overwriteExisting
    ) {
        AntiLonTerryDungeonStructure.AntiArenaAnchor anchor = layout.anchor();
        double cx = anchor.centerX() + 0.5D;
        double cz = anchor.centerZ() + 0.5D;
        double ux = Math.cos(layout.entryAngle());
        double uz = Math.sin(layout.entryAngle());
        double px = -uz;
        double pz = ux;

        double minS = layout.bridgeEndDist() - 1.5D;
        double maxS = layout.bridgeStartDist() + 1.5D;
        double span = Math.max(10.0D, maxS - minS);

        double startY = anchor.islandY();
        double endY = anchor.baseY() + 3.0D;
        BlockPos wayPos = anchor.bridgeWaystonePos();
        CubeSpec entryCube = layout.entryCube();
        double entryHalf = entryCube.size() * 0.5D + 0.5D;

        BlockState deck = Blocks.END_STONE_BRICKS.getDefaultState();
        BlockState curb = Blocks.PURPUR_PILLAR.getDefaultState();
        BlockState quartz = Blocks.SMOOTH_QUARTZ.getDefaultState();
        BlockState blackstone = Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState();
        BlockState wall = Blocks.POLISHED_BLACKSTONE_BRICK_WALL.getDefaultState();
        BlockState cryingObsidian = Blocks.CRYING_OBSIDIAN.getDefaultState();
        BlockState amethyst = Blocks.AMETHYST_BLOCK.getDefaultState();
        BlockState froglight = Blocks.PEARLESCENT_FROGLIGHT.getDefaultState();
        BlockState verdantFroglight = Blocks.VERDANT_FROGLIGHT.getDefaultState();
        BlockState seaLantern = Blocks.SEA_LANTERN.getDefaultState();
        BlockState cyanGlass = Blocks.CYAN_STAINED_GLASS.getDefaultState();
        BlockState magentaGlass = Blocks.MAGENTA_STAINED_GLASS.getDefaultState();
        BlockState chain = Blocks.CHAIN.getDefaultState();
        BlockState rodUp = Blocks.END_ROD.getDefaultState().with(EndRodBlock.FACING, Direction.UP);
        BlockState rodDown = Blocks.END_ROD.getDefaultState().with(EndRodBlock.FACING, Direction.DOWN);
        BlockState air = Blocks.AIR.getDefaultState();

        double midS = minS + span * 0.5D;
        double midSpanHalf = 7.0D;

        for (int x = chunkMinX; x <= chunkMaxX; x++) {
            for (int z = chunkMinZ; z <= chunkMaxZ; z++) {
                double rx = (x + 0.5D) - cx;
                double rz = (z + 0.5D) - cz;
                double s = rx * ux + rz * uz;
                if (s < minS || s > maxS) {
                    continue;
                }
                double lat = Math.abs(rx * px + rz * pz);
                if (lat > 10.6D) {
                    continue;
                }

                double wayDist = Math.hypot(x - wayPos.getX(), z - wayPos.getZ());
                if (wayDist <= 2.4D) {
                    continue;
                }

                double rxIsl = (x + 0.5D) - (anchor.islandX() + 0.5D);
                double rzIsl = (z + 0.5D) - (anchor.islandZ() + 0.5D);
                double distToIsl = Math.hypot(rxIsl, rzIsl);
                double alongIsl = rxIsl * ux + rzIsl * uz;
                boolean isIslandPylonZone = alongIsl >= -10.8D && alongIsl <= -7.8D && lat >= 5.2D && lat <= 7.2D;
                if (isIslandPylonZone) {
                    continue;
                }
                boolean insideIslandPlaza = distToIsl <= 12.5D;
                boolean nearEntryCube = Math.abs((x + 0.5D) - entryCube.cx()) <= entryHalf
                        && Math.abs((z + 0.5D) - entryCube.cz()) <= entryHalf;

                double prog = MathHelper.clamp((s - minS) / span, 0.0D, 1.0D);
                double arch = Math.sin(prog * Math.PI) * 4.0D;
                int deckY = (int) Math.round(MathHelper.lerp(prog, endY, startY) + arch);
                int stepIdx = (int) Math.round(s);

                double distFromMid = Math.abs(s - midS);
                boolean inMidWindow = distFromMid <= midSpanHalf;
                double rotundaMaxLat = inMidWindow ? (5.6D + 3.2D * (1.0D - distFromMid / midSpanHalf)) : 0.0D;
                boolean onRotunda = inMidWindow && lat <= rotundaMaxLat && !insideIslandPlaza && !nearEntryCube;

                if (overwriteExisting && !insideIslandPlaza && !nearEntryCube) {
                    int clearBottom = Math.max(2, deckY - 12);
                    int clearTop = Math.min(140, deckY + 13);
                    for (int y = clearBottom; y <= clearTop; y++) {
                        setDungeonBlock(world, targetChunk, mutable.set(x, y, z), air, true);
                    }
                }

                // Tramo final entrando bajo el portal de la isla como escalinata continua sin tapar los pilones
                if (insideIslandPlaza) {
                    boolean beforePortal = alongIsl < -10.8D;
                    double maxPlazaWidth = beforePortal ? 5.15D : 3.55D;
                    if (lat <= maxPlazaWidth && s <= maxS - 0.5D) {
                        int floorY = Math.max(anchor.islandY(), deckY);
                        for (int y = anchor.islandY(); y < floorY - 1; y++) {
                            setDungeonBlock(world, targetChunk, mutable.set(x, y, z), blackstone, overwriteExisting);
                        }
                        BlockState topState;
                        BlockState underState;
                        if (lat <= 0.85D) {
                            topState = Math.floorMod(stepIdx, 12) < 6 ? cyanGlass : magentaGlass;
                            underState = Math.floorMod(stepIdx, 4) == 0 ? froglight : seaLantern;
                        } else if (lat <= 3.55D) {
                            topState = Math.floorMod(stepIdx, 8) == 0 ? quartz : deck;
                            underState = deck;
                        } else if (lat <= 4.65D) {
                            topState = curb;
                            underState = cryingObsidian;
                        } else {
                            topState = blackstone;
                            underState = blackstone;
                        }
                        if (floorY > anchor.islandY() || lat <= 0.85D) {
                            setDungeonBlock(world, targetChunk, mutable.set(x, floorY - 1, z), underState, overwriteExisting);
                        }
                        setDungeonBlock(world, targetChunk, mutable.set(x, floorY, z), topState, overwriteExisting);
                        if (beforePortal && lat > 4.65D) {
                            setDungeonBlock(world, targetChunk, mutable.set(x, floorY + 1, z), wall, overwriteExisting);
                        }
                    }
                    continue;
                }

                // Calzada ensanchada y Mirador Central
                if (lat <= 5.55D || onRotunda) {
                    boolean isBalconyInterior = onRotunda && lat <= rotundaMaxLat - 1.05D;
                    boolean isBalconyRim = onRotunda && !isBalconyInterior;
                    boolean clearHeadroom = onRotunda ? isBalconyInterior : (lat <= 4.65D);

                    if (clearHeadroom) {
                        for (int y = deckY + 1; y <= deckY + 7; y++) {
                            setDungeonBlock(world, targetChunk, mutable.set(x, y, z), air, overwriteExisting);
                        }
                    }

                    BlockState topState;
                    BlockState underState;
                    if (lat <= 0.85D) {
                        topState = Math.floorMod(stepIdx, 12) < 6 ? cyanGlass : magentaGlass;
                        int mod4 = Math.floorMod(stepIdx, 4);
                        underState = mod4 == 0 ? froglight : (mod4 == 2 ? seaLantern : cryingObsidian);
                    } else if (lat <= 3.55D) {
                        boolean rib = Math.floorMod(stepIdx, 8) == 0;
                        topState = rib ? quartz : (Math.floorMod(stepIdx, 8) == 4 ? blackstone : deck);
                        underState = rib ? blackstone : deck;
                    } else if (lat <= 4.65D) {
                        boolean accent = Math.floorMod(stepIdx, 4) == 0;
                        topState = accent ? blackstone : curb;
                        underState = accent ? cryingObsidian : amethyst;
                    } else if (isBalconyInterior) {
                        boolean pattern = (Math.floorMod(stepIdx, 4) == 0) || (Math.abs(lat - 6.6D) <= 0.55D);
                        topState = (distFromMid <= 1.15D && Math.abs(lat - 6.6D) <= 0.8D)
                                ? verdantFroglight
                                : (pattern ? quartz : blackstone);
                        underState = blackstone;
                    } else {
                        boolean trim = Math.floorMod(stepIdx, 8) == 0;
                        topState = trim ? cryingObsidian : blackstone;
                        underState = blackstone;
                    }

                    setDungeonBlock(world, targetChunk, mutable.set(x, deckY - 1, z), underState, overwriteExisting);
                    setDungeonBlock(world, targetChunk, mutable.set(x, deckY, z), topState, overwriteExisting);

                    // Pretiles y obeliscos de cristal del Mirador Central
                    if (isBalconyRim || (!onRotunda && lat > 4.65D && lat <= 5.55D)) {
                        setDungeonBlock(world, targetChunk, mutable.set(x, deckY + 1, z), wall, overwriteExisting);
                    }
                    if (onRotunda && !nearEntryCube) {
                        boolean wingObelisk = Math.abs(distFromMid - 2.6D) <= 0.65D
                                && lat >= rotundaMaxLat - 1.35D && lat <= rotundaMaxLat - 0.15D;
                        if (wingObelisk) {
                            setDungeonBlock(world, targetChunk, mutable.set(x, deckY + 1, z), cryingObsidian, overwriteExisting);
                            setDungeonBlock(world, targetChunk, mutable.set(x, deckY + 2, z), amethyst, overwriteExisting);
                            setDungeonBlock(world, targetChunk, mutable.set(x, deckY + 3, z), froglight, overwriteExisting);
                            setDungeonBlock(world, targetChunk, mutable.set(x, deckY + 4, z), rodUp, overwriteExisting);
                        }
                    }

                    // Quilla inferior y arcos bajo los bordillos
                    if (lat <= 1.35D) {
                        setDungeonBlock(world, targetChunk, mutable.set(x, deckY - 2, z), blackstone, overwriteExisting);
                        setDungeonBlock(
                                world,
                                targetChunk,
                                mutable.set(x, deckY - 3, z),
                                Math.floorMod(stepIdx, 6) == 0 ? froglight : blackstone,
                                overwriteExisting
                        );
                    }
                    if (lat >= 3.7D && lat <= 4.7D && !onRotunda) {
                        double subWave = Math.floorMod(stepIdx, 16) / 16.0D;
                        int underArchBottom = deckY - 2 - (int) Math.round(2.0D * Math.pow(Math.cos(subWave * Math.PI), 2.0D));
                        for (int y = underArchBottom; y <= deckY - 2; y++) {
                            setDungeonBlock(
                                    world,
                                    targetChunk,
                                    mutable.set(x, y, z),
                                    y == underArchBottom && subWave < 0.12D ? curb : blackstone,
                                    overwriteExisting
                            );
                        }
                    }
                    if (onRotunda && lat <= rotundaMaxLat - 1.5D) {
                        double cradleNorm = MathHelper.clamp(lat / Math.max(2.0D, rotundaMaxLat - 1.5D), 0.0D, 1.0D);
                        int cradleBottom = deckY - 2 - (int) Math.round((1.0D - cradleNorm) * 4.0D * Math.max(0.0D, 1.0D - distFromMid / midSpanHalf));
                        for (int y = cradleBottom; y <= deckY - 2; y++) {
                            BlockState cradleMat = (y == cradleBottom && distFromMid <= 0.9D && lat <= 0.9D)
                                    ? froglight
                                    : (y == cradleBottom + 1 && distFromMid <= 1.4D && lat <= 1.4D ? cryingObsidian : blackstone);
                            setDungeonBlock(world, targetChunk, mutable.set(x, y, z), cradleMat, overwriteExisting);
                        }
                        if (distFromMid <= 0.65D && lat <= 0.65D) {
                            setDungeonBlock(world, targetChunk, mutable.set(x, deckY - 7, z), rodDown, overwriteExisting);
                        }
                    }
                }

                // Estaciones monumentales cada 16 bloques: costilla + obelisco inferior + arco superior con farol
                double nearestStation = Math.round(s / 16.0D) * 16.0D;
                double stationDelta = Math.abs(s - nearestStation);
                boolean onArchStation = stationDelta <= 1.15D && prog >= 0.08D && prog <= 0.92D && !onRotunda && !nearEntryCube;
                if (onArchStation) {
                    // Costilla inferior + obelisco invertido al vacío
                    if (lat <= 5.4D) {
                        double latNorm = lat / 5.4D;
                        int ribDepth = 2 + (int) Math.round((1.0D - latNorm * latNorm) * 3.0D);
                        if (lat <= 1.05D) {
                            ribDepth = 9;
                        }
                        int ribBottom = deckY - ribDepth;
                        for (int y = ribBottom; y <= deckY - 2; y++) {
                            BlockState ribMat;
                            if (lat <= 1.05D && y == deckY - 9) {
                                ribMat = froglight;
                            } else if (lat <= 1.05D && y == deckY - 8) {
                                ribMat = cryingObsidian;
                            } else if (y == ribBottom) {
                                ribMat = quartz;
                            } else {
                                ribMat = blackstone;
                            }
                            setDungeonBlock(world, targetChunk, mutable.set(x, y, z), ribMat, overwriteExisting);
                        }
                        if (stationDelta <= 0.65D && lat <= 0.65D) {
                            setDungeonBlock(world, targetChunk, mutable.set(x, deckY - 10, z), rodDown, overwriteExisting);
                        }
                    }

                    // Contrafuertes laterales y arco superior monumental
                    if (lat >= 4.7D && lat <= 6.6D) {
                        boolean isInnerShaft = lat <= 5.7D;
                        for (int h = 0; h <= 7; h++) {
                            BlockState pillarMat;
                            if (h == 3 || h == 6) {
                                pillarMat = isInnerShaft ? froglight : cryingObsidian;
                            } else if (h == 5) {
                                pillarMat = quartz;
                            } else {
                                pillarMat = isInnerShaft ? curb : blackstone;
                            }
                            setDungeonBlock(world, targetChunk, mutable.set(x, deckY + h, z), pillarMat, overwriteExisting);
                        }
                    }
                    if (lat <= 6.2D) {
                        double normLat = MathHelper.clamp(lat / 6.2D, 0.0D, 1.0D);
                        int vaultBottomY = deckY + 9 - (int) Math.round(normLat * normLat * 3.0D);
                        int vaultTopY = vaultBottomY + 2;
                        for (int y = vaultBottomY; y <= vaultTopY; y++) {
                            BlockState archMat;
                            if (lat <= 1.15D) {
                                archMat = y == vaultTopY ? quartz : cryingObsidian;
                            } else if (y == vaultTopY) {
                                archMat = quartz;
                            } else {
                                archMat = blackstone;
                            }
                            setDungeonBlock(world, targetChunk, mutable.set(x, y, z), archMat, overwriteExisting);
                        }
                        if (lat <= 1.15D) {
                            setDungeonBlock(world, targetChunk, mutable.set(x, deckY + 12, z), cryingObsidian, overwriteExisting);
                        }
                        if (stationDelta <= 0.68D && lat <= 0.68D) {
                            setDungeonBlock(world, targetChunk, mutable.set(x, deckY + 13, z), rodUp, overwriteExisting);
                            setDungeonBlock(world, targetChunk, mutable.set(x, deckY + 8, z), chain, overwriteExisting);
                            int stationIdx = (int) Math.round(nearestStation / 16.0D);
                            setDungeonBlock(
                                    world,
                                    targetChunk,
                                    mutable.set(x, deckY + 7, z),
                                    Math.floorMod(stationIdx, 2) == 0 ? seaLantern : froglight,
                                    overwriteExisting
                            );
                        }
                    }
                }

                // Prismas flotantes de energía Anti en los costados entre arcos
                if (!onRotunda && !nearEntryCube && prog >= 0.14D && prog <= 0.86D) {
                    double midArchDelta = s - (Math.floor(s / 16.0D) * 16.0D + 8.0D);
                    if (Math.hypot(midArchDelta, lat - 8.9D) <= 0.78D) {
                        BlockState prismLamp = Math.floorMod(stepIdx, 32) < 16 ? froglight : verdantFroglight;
                        setDungeonBlock(world, targetChunk, mutable.set(x, deckY + 2, z), rodDown, overwriteExisting);
                        setDungeonBlock(world, targetChunk, mutable.set(x, deckY + 3, z), cryingObsidian, overwriteExisting);
                        setDungeonBlock(world, targetChunk, mutable.set(x, deckY + 4, z), amethyst, overwriteExisting);
                        setDungeonBlock(world, targetChunk, mutable.set(x, deckY + 5, z), prismLamp, overwriteExisting);
                        setDungeonBlock(world, targetChunk, mutable.set(x, deckY + 6, z), rodUp, overwriteExisting);
                    }
                }
            }
        }
    }

    private static boolean intersectsHorizontal(CubeSpec cube, int minX, int maxX, int minZ, int maxZ) {
        return cube.maxX() >= minX && cube.minX() <= maxX && cube.maxZ() >= minZ && cube.minZ() <= maxZ;
    }

    private static void stampCubeInChunk(
            StructureWorldAccess world,
            Chunk targetChunk,
            BlockPos.Mutable mutable,
            CubeSpec cube,
            int chunkMinX,
            int chunkMaxX,
            int chunkMinZ,
            int chunkMaxZ,
            DungeonLayout layout,
            boolean overwriteExisting
    ) {
        int x0 = Math.max(chunkMinX, cube.minX());
        int x1 = Math.min(chunkMaxX, cube.maxX());
        int z0 = Math.max(chunkMinZ, cube.minZ());
        int z1 = Math.min(chunkMaxZ, cube.maxZ());
        int y0 = Math.max(2, cube.minY());
        int y1 = Math.min(140, cube.maxY());

        BlockState mat = cube.material();
        BlockState air = Blocks.AIR.getDefaultState();
        double half = cube.size() * 0.5D;

        if (cube.style() == CubeStyle.ENTRY_MONOLITH) {
            // Monolito abovedado de entrada al puente y transición al parkour
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor = layout.anchor();
            double ux = Math.cos(layout.entryAngle());
            double uz = Math.sin(layout.entryAngle());
            double px = -uz;
            double pz = ux;
            BlockState blackstone = Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState();
            BlockState endStoneBricks = Blocks.END_STONE_BRICKS.getDefaultState();
            BlockState purpurPillar = Blocks.PURPUR_PILLAR.getDefaultState();
            BlockState purpurBlock = Blocks.PURPUR_BLOCK.getDefaultState();
            BlockState cryingObsidian = Blocks.CRYING_OBSIDIAN.getDefaultState();
            BlockState froglight = Blocks.PEARLESCENT_FROGLIGHT.getDefaultState();
            BlockState seaLantern = Blocks.SEA_LANTERN.getDefaultState();
            BlockState cyanGlass = Blocks.CYAN_STAINED_GLASS.getDefaultState();
            BlockState magentaGlass = Blocks.MAGENTA_STAINED_GLASS.getDefaultState();

            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    double dx = (x + 0.5D) - cube.cx();
                    double dz = (z + 0.5D) - cube.cz();
                    if (Math.abs(dx) > half || Math.abs(dz) > half) {
                        continue;
                    }
                    double along = dx * ux + dz * uz;
                    double across = Math.abs(dx * px + dz * pz);
                    int floorBridgeY = anchor.baseY() + 3;
                    int stepRise = 0;
                    if (along <= 4.0D) {
                        stepRise = MathHelper.clamp((int) Math.floor((4.5D - along) / 3.0D), 0, 3);
                    }
                    int localFloorY = floorBridgeY + stepRise;
                    int vaultTopY = Math.max(localFloorY + 5, anchor.baseY() + 12 - (int) Math.round((across * across) * 0.16D));
                    int alongStep = (int) Math.round(along);
                    boolean portalThreshold = Math.abs(along) >= half - 1.6D;

                    for (int y = y0; y <= y1; y++) {
                        double dy = (y + 0.5D) - cube.cy();
                        if (Math.abs(dy) > half) {
                            continue;
                        }
                        boolean insideCorridor = across <= 4.4D && y > localFloorY && y <= vaultTopY;
                        if (insideCorridor) {
                            setDungeonBlock(world, targetChunk, mutable.set(x, y, z), air, overwriteExisting);
                        } else if (y == localFloorY && across <= 4.4D) {
                            BlockState floorMat;
                            if (across <= 0.85D) {
                                floorMat = Math.floorMod(alongStep, 4) < 2 ? cyanGlass : magentaGlass;
                            } else if (across <= 2.8D) {
                                floorMat = Math.floorMod(alongStep, 4) == 0 ? mat : endStoneBricks;
                            } else {
                                floorMat = blackstone;
                            }
                            setDungeonBlock(world, targetChunk, mutable.set(x, y, z), floorMat, overwriteExisting);
                        } else if (y == localFloorY - 1 && across <= 0.85D) {
                            setDungeonBlock(
                                    world,
                                    targetChunk,
                                    mutable.set(x, y, z),
                                    Math.floorMod(alongStep, 2) == 0 ? seaLantern : froglight,
                                    overwriteExisting
                            );
                        } else {
                            int edgeAxes = (Math.abs(dx) >= half - 1.6D ? 1 : 0)
                                    + (Math.abs(dy) >= half - 1.6D ? 1 : 0)
                                    + (Math.abs(dz) >= half - 1.6D ? 1 : 0);
                            boolean portalJamb = portalThreshold
                                    && across > 4.2D && across <= 6.2D
                                    && y >= localFloorY && y <= anchor.baseY() + 12;
                            boolean portalLintel = portalThreshold
                                    && across <= 6.2D
                                    && y > vaultTopY && y <= anchor.baseY() + 13;
                            boolean interiorRib = !portalThreshold
                                    && (Math.abs(along) <= 0.85D || Math.abs(Math.abs(along) - 4.5D) <= 0.85D)
                                    && across >= 3.8D && across <= 5.4D
                                    && y > localFloorY && y <= anchor.baseY() + 12;

                            BlockState blockMat;
                            if (edgeAxes >= 3) {
                                blockMat = cryingObsidian;
                            } else if (edgeAxes == 2) {
                                blockMat = blackstone;
                            } else if (portalJamb || portalLintel) {
                                boolean beaconCorner = (across >= 4.5D && across <= 5.6D && y == localFloorY + 4)
                                        || (across <= 1.2D && y == vaultTopY + 1);
                                blockMat = beaconCorner ? froglight : cryingObsidian;
                            } else if (interiorRib) {
                                blockMat = (y == localFloorY + 3 || y == anchor.baseY() + 10) ? froglight : purpurPillar;
                            } else if (Math.floorMod(y, 4) == 0) {
                                blockMat = purpurBlock;
                            } else {
                                blockMat = mat;
                            }
                            setDungeonBlock(world, targetChunk, mutable.set(x, y, z), blockMat, overwriteExisting);
                        }
                    }
                }
            }
            return;
        }

        if (cube.style() == CubeStyle.TILTED) {
            double cosX = Math.cos(cube.rotX()), sinX = Math.sin(cube.rotX());
            double cosY = Math.cos(cube.rotY()), sinY = Math.sin(cube.rotY());
            double cosZ = Math.cos(cube.rotZ()), sinZ = Math.sin(cube.rotZ());

            for (int x = x0; x <= x1; x++) {
                double dx = (x + 0.5D) - cube.cx();
                for (int z = z0; z <= z1; z++) {
                    double dz = (z + 0.5D) - cube.cz();
                    for (int y = y0; y <= y1; y++) {
                        double dy = (y + 0.5D) - cube.cy();

                        // Sección auxiliar
                        double x1r = dx * cosY - dz * sinY;
                        double z1r = dx * sinY + dz * cosY;

                        double y2r = dy * cosX - z1r * sinX;
                        double z2r = dy * sinX + z1r * cosX;

                        double x3r = x1r * cosZ - y2r * sinZ;
                        double y3r = x1r * sinZ + y2r * cosZ;

                        if (Math.abs(x3r) <= half && Math.abs(y3r) <= half && Math.abs(z2r) <= half) {
                            setDungeonBlock(world, targetChunk, mutable.set(x, y, z), mat, overwriteExisting);
                        }
                    }
                }
            }
            return;
        }

        // Sólido o Marco Hueco de Galería Moderna
        boolean hollow = cube.style() == CubeStyle.HOLLOW_FRAME && cube.size() >= 14;
        double frameWall = hollow ? Math.max(2.5D, cube.size() * 0.16D) : 0.0D;
        double cutoutHalf = Math.max(0.0D, half - frameWall);

        for (int x = x0; x <= x1; x++) {
            double adx = Math.abs((x + 0.5D) - cube.cx());
            if (adx > half) continue;
            for (int z = z0; z <= z1; z++) {
                double adz = Math.abs((z + 0.5D) - cube.cz());
                if (adz > half) continue;
                for (int y = y0; y <= y1; y++) {
                    double ady = Math.abs((y + 0.5D) - cube.cy());
                    if (ady > half) continue;

                    if (hollow) {
                        boolean inInterior = adx < cutoutHalf && ady < cutoutHalf && adz < cutoutHalf;
                        boolean inWindowX = ady < cutoutHalf && adz < cutoutHalf;
                        boolean inWindowY = adx < cutoutHalf && adz < cutoutHalf;
                        boolean inWindowZ = adx < cutoutHalf && ady < cutoutHalf;
                        if (inInterior || inWindowX || inWindowY || inWindowZ) {
                            continue;
                        }
                    }
                    setDungeonBlock(world, targetChunk, mutable.set(x, y, z), mat, overwriteExisting);
                }
            }
        }
    }

    private static void setDungeonBlock(
            StructureWorldAccess world,
            Chunk targetChunk,
            BlockPos pos,
            BlockState state,
            boolean overwriteExisting
    ) {
        if (!overwriteExisting && targetChunk != null) {
            targetChunk.setBlockState(pos, state, false);
        } else {
            world.setBlockState(pos, state, CLEAR_FLAGS);
        }
    }

    private static double boxHorizontalGap(
            int aMinX, int aMaxX, int aMinZ, int aMaxZ,
            int bMinX, int bMaxX, int bMinZ, int bMaxZ
    ) {
        int gx = Math.max(0, Math.max(aMinX - bMaxX, bMinX - aMaxX));
        int gz = Math.max(0, Math.max(aMinZ - bMaxZ, bMinZ - aMaxZ));
        return Math.hypot(gx, gz);
    }

    private static int minDistSqToPoint(int minX, int maxX, int minZ, int maxZ, int px, int pz) {
        int dx = px < minX ? (minX - px) : (px > maxX ? (px - maxX) : 0);
        int dz = pz < minZ ? (minZ - pz) : (pz > maxZ ? (pz - maxZ) : 0);
        return dx * dx + dz * dz;
    }
}
