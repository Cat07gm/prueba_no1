package pruebano1.modid.world;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.EndRodBlock;
import net.minecraft.nbt.NbtCompound;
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
import pruebano1.modid.compat.WaystonesIntegration;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Generador arquitectónico de la 6.ª Gran Dungeon ("Zona Anti · Anti Lon Terry"):
 * - Explanada central gigante flotante (57×57) de {@link Blocks#END_STONE_BRICKS} sobre el vacío del End.
 * - ~80 cubos flotantes estilo arte moderno (sólidos, huecos de galería y cubos gigantes rotados en 3D),
 *   cada uno hecho al 100% de un único material claro/pastel del End distinto al suelo de la explanada y a los bloques glitch.
 * - Gran puente monumental desde la isla exterior más cercana hasta el Cubo Colosal de Entrada,
 *   seguido por un circuito guiado de 11 saltos de parkour entre cubos hasta entrar a la explanada.
 */
public class AntiLonTerryDungeonPiece extends StructurePiece {

    public static final int ESPLANADE_HALF_SPAN = 28; // 57x57 explanada central
    public static final int BARRIER_HEIGHT = 18;
    public static final int VOID_BASIN_RADIUS = 112;

    private static final int CLEAR_FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS;

    /** Paleta exclusiva para los cubos de arte moderno: tonos End brillantes/pastel, cero negro, cero glitch y distinto a la explanada. */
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

        // 1. Cubo Gigante de Entrada #0 (19x19x19 Cuarzo Liso, techo plano en baseY + 6)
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

        // 2. Circuito guiado de 10 cubos de parkour desde el techo del Cubo #0 hasta el borde de la explanada
        // Verificando matemáticamente que cada salto tenga un hueco limpio de ~2.0 bloques borde-a-borde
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

            // Avanzar paso a paso a lo largo de (sx, sz) hasta lograr un hueco libre entre 1.8 y 2.5 bloques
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

            // Mantener el último salto a distancia cómoda (~2.1 bloques) justo fuera de la explanada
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

        // 3. ~78 cubos de arte moderno ordenados de forma orgánica/aleatoria en anillo 3D alrededor de la explanada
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
            // Mantener distancia limpia del centro de la explanada (más un margen visual) y de sus muros de barrera
            if (Math.abs(candidateX - cx) < ESPLANADE_HALF_SPAN + pad + 4.0D
                    && Math.abs(candidateZ - cz) < ESPLANADE_HALF_SPAN + pad + 4.0D) {
                continue;
            }
            // Mantener libre el corredor del Gran Puente y el Cubo de Entrada #0
            if (isNearSegment(candidateX, candidateZ, cx + ux * 68.0D, cz + uz * 68.0D, anchor.islandX(), anchor.islandZ(), pad + 11.0D)) {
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

            // Elegir material distinto a cubos vecinos cercanos para máximo contraste de galería moderna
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

        // 1. Despejar la cuenca vacía alrededor de la explanada y galería (sin tocar la isla del puente)
        clearVoidBasinInChunk(world, targetChunk, mutable, chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ, anchor, overwriteExisting);

        // 2. Generar isla de respaldo si fue requerida + plaza de llegada del puente en la isla del End
        carveIslandPlazaInChunk(world, targetChunk, mutable, chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ, anchor, overwriteExisting);

        // 3. Generar el Gran Puente desde la isla del End hacia el Cubo Colosal de Entrada #0
        buildGrandBridgeInChunk(world, targetChunk, mutable, chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ, layout, overwriteExisting);

        // 4. Generar Cubo de Entrada #0 + Cubos Decorativos de Arte Moderno (todos intersectando este chunk)
        if (intersectsHorizontal(layout.entryCube(), chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ)) {
            stampCubeInChunk(world, targetChunk, mutable, layout.entryCube(), chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ, layout, overwriteExisting);
        }
        for (CubeSpec cube : layout.decorativeCubes()) {
            if (intersectsHorizontal(cube, chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ)) {
                stampCubeInChunk(world, targetChunk, mutable, cube, chunkMinX, chunkMaxX, chunkMinZ, chunkMaxZ, layout, overwriteExisting);
            }
        }

        // 5. Generar los 11 cubos del parkour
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

        // 6. Explanada Principal gigante (57x57) de Ladrillos de Piedra del End + zócalo piramidal inferior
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
                    int minY = by - 3;
                    if (cheb <= 10) {
                        minY = by - 6;
                    } else if (cheb <= 18) {
                        minY = by - 5;
                    } else if (cheb <= 24) {
                        minY = by - 4;
                    }
                    for (int y = minY; y <= by; y++) {
                        setDungeonBlock(world, targetChunk, mutable.set(x, y, z), esplanadeState, overwriteExisting);
                    }
                    for (int y = by + 1; y <= by + BARRIER_HEIGHT; y++) {
                        setDungeonBlock(world, targetChunk, mutable.set(x, y, z), air, overwriteExisting);
                    }
                }
            }
        }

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
        int radius = anchor.artificialIsland() ? 16 : 9;
        if (ix + radius < chunkMinX || ix - radius > chunkMaxX || iz + radius < chunkMinZ || iz - radius > chunkMaxZ) {
            return;
        }

        BlockState endStone = Blocks.END_STONE.getDefaultState();
        BlockState bricks = Blocks.END_STONE_BRICKS.getDefaultState();
        BlockState purpurPillar = Blocks.PURPUR_PILLAR.getDefaultState();
        BlockState air = Blocks.AIR.getDefaultState();

        for (int x = Math.max(chunkMinX, ix - radius); x <= Math.min(chunkMaxX, ix + radius); x++) {
            for (int z = Math.max(chunkMinZ, iz - radius); z <= Math.min(chunkMaxZ, iz + radius); z++) {
                int ax = Math.abs(x - ix);
                int az = Math.abs(z - iz);
                double dist = Math.hypot(ax, az);

                if (anchor.artificialIsland() && dist <= 15.0D) {
                    int depth = Math.max(1, (int) Math.round(7.0D * (1.0D - dist / 15.5D)));
                    for (int y = iy - depth; y <= iy - 1; y++) {
                        setDungeonBlock(world, targetChunk, mutable.set(x, y, z), endStone, overwriteExisting);
                    }
                    setDungeonBlock(world, targetChunk, mutable.set(x, iy, z), endStone, overwriteExisting);
                }

                // Plaza nivelada de entrada 13x13 sobre el borde de la isla del End
                if (ax <= 6 && az <= 6) {
                    boolean rim = (ax == 6 || az == 6);
                    setDungeonBlock(world, targetChunk, mutable.set(x, iy - 1, z), endStone, overwriteExisting);
                    setDungeonBlock(world, targetChunk, mutable.set(x, iy, z), rim ? purpurPillar : bricks, overwriteExisting);
                    for (int y = iy + 1; y <= iy + 8; y++) {
                        setDungeonBlock(world, targetChunk, mutable.set(x, y, z), air, overwriteExisting);
                    }
                    // Pilares de iluminación en las 4 esquinas de la plaza del puente
                    if (ax == 6 && az == 6) {
                        setDungeonBlock(world, targetChunk, mutable.set(x, iy + 1, z), purpurPillar, overwriteExisting);
                        setDungeonBlock(world, targetChunk, mutable.set(x, iy + 2, z), purpurPillar, overwriteExisting);
                        setDungeonBlock(world, targetChunk, mutable.set(x, iy + 3, z),
                                Blocks.END_ROD.getDefaultState().with(EndRodBlock.FACING, Direction.UP), overwriteExisting);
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

        BlockState deck = Blocks.END_STONE_BRICKS.getDefaultState();
        BlockState curb = Blocks.PURPUR_PILLAR.getDefaultState();
        BlockState wall = Blocks.END_STONE_BRICK_WALL.getDefaultState();
        BlockState rod = Blocks.END_ROD.getDefaultState().with(EndRodBlock.FACING, Direction.UP);
        BlockState air = Blocks.AIR.getDefaultState();

        // Iterar por (x, z) dentro del chunk proyectando sobre el eje del puente para evitar huecos en puentes diagonales
        for (int x = chunkMinX; x <= chunkMaxX; x++) {
            for (int z = chunkMinZ; z <= chunkMaxZ; z++) {
                double rx = (x + 0.5D) - cx;
                double rz = (z + 0.5D) - cz;
                double s = rx * ux + rz * uz;
                if (s < minS || s > maxS) {
                    continue;
                }
                double lat = Math.abs(rx * px + rz * pz);
                if (lat > 3.7D) {
                    continue;
                }

                double prog = MathHelper.clamp((s - minS) / span, 0.0D, 1.0D);
                double arch = Math.sin(prog * Math.PI) * 3.5D;
                int deckY = (int) Math.round(MathHelper.lerp(prog, endY, startY) + arch);

                boolean isCurb = lat >= 2.65D;
                setDungeonBlock(world, targetChunk, mutable.set(x, deckY - 1, z), isCurb ? curb : deck, overwriteExisting);
                setDungeonBlock(world, targetChunk, mutable.set(x, deckY, z), isCurb ? curb : deck, overwriteExisting);
                for (int y = deckY + 1; y <= deckY + 6; y++) {
                    setDungeonBlock(world, targetChunk, mutable.set(x, y, z), air, overwriteExisting);
                }

                if (lat >= 3.05D && prog > 0.03D && prog < 0.97D) {
                    int stepIdx = (int) Math.round(s);
                    boolean onGrid = Math.abs(s - stepIdx) <= 0.52D;
                    if (onGrid && Math.floorMod(stepIdx, 10) == 0) {
                        setDungeonBlock(world, targetChunk, mutable.set(x, deckY + 1, z), deck, overwriteExisting);
                        setDungeonBlock(world, targetChunk, mutable.set(x, deckY + 2, z), rod, overwriteExisting);
                    } else {
                        setDungeonBlock(world, targetChunk, mutable.set(x, deckY + 1, z), wall, overwriteExisting);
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
            // Cubo gigante de entrada: único material (cuarzo liso), puerta pasante + rampa escalonada interna hasta topY
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor = layout.anchor();
            double ux = Math.cos(layout.entryAngle());
            double uz = Math.sin(layout.entryAngle());
            double px = -uz;
            double pz = ux;

            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    double dx = (x + 0.5D) - cube.cx();
                    double dz = (z + 0.5D) - cube.cz();
                    if (Math.abs(dx) > half || Math.abs(dz) > half) {
                        continue;
                    }
                    double along = dx * ux + dz * uz;   // + = hacia el puente, - = hacia la explanada/parkour
                    double across = Math.abs(dx * px + dz * pz);

                    for (int y = y0; y <= y1; y++) {
                        double dy = (y + 0.5D) - cube.cy();
                        if (Math.abs(dy) > half) {
                            continue;
                        }
                        int floorBridgeY = anchor.baseY() + 3;
                        // Túnel de llegada en el borde del puente y subida escalonada de 1 bloque por paso hasta la azotea (baseY + 6)
                        int stepRise = 0;
                        if (along <= 4.0D) {
                            stepRise = MathHelper.clamp((int) Math.floor((4.5D - along) / 3.0D), 0, 3);
                        }
                        int localFloorY = floorBridgeY + stepRise;
                        boolean insideCorridor = across <= 3.6D && y > localFloorY && y <= anchor.baseY() + 11;
                        if (insideCorridor && y <= anchor.baseY() + 6 && y > localFloorY) {
                            setDungeonBlock(world, targetChunk, mutable.set(x, y, z), air, overwriteExisting);
                        } else if (insideCorridor && along > -2.0D && y <= anchor.baseY() + 8) {
                            setDungeonBlock(world, targetChunk, mutable.set(x, y, z), air, overwriteExisting);
                        } else if (!insideCorridor || y <= localFloorY || y >= anchor.baseY() + 11) {
                            setDungeonBlock(world, targetChunk, mutable.set(x, y, z), mat, overwriteExisting);
                        } else {
                            setDungeonBlock(world, targetChunk, mutable.set(x, y, z), air, overwriteExisting);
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

                        // Rotación inversa Y -> X -> Z para comprobar el paralelepípedo rotado en 3D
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
