package pruebano1.modid.world;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.LanternBlock;
import net.minecraft.block.LeveledCauldronBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.TripwireHookBlock;
import net.minecraft.block.WallBannerBlock;
import net.minecraft.block.WallSignBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.block.entity.SignText;
import net.minecraft.block.enums.SlabType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtOps;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureContext;
import net.minecraft.structure.StructurePiece;
import net.minecraft.text.Text;
import net.minecraft.util.DyeColor;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.block.OxxoContainerBlock;
import pruebano1.modid.entity.CajeroOxxoEntity;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.entity.TaqueroEntity;

import java.util.ArrayList;
import java.util.List;

/** Generación de Tiendas OXXO y Taquerías Urbanas del mod. */
public class ModernEstablishmentPiece extends StructurePiece {

    public static final int HALF_SPAN_X = 21;
    public static final int HALF_SPAN_Z = 23;
    public static final int MIN_REL_Y = -12;
    public static final int MAX_REL_Y = 16;

    private static final int BUILD_FLAGS = Block.NOTIFY_LISTENERS | Block.SKIP_DROPS;

    private final int centerX;
    private final int baseY;
    private final int centerZ;
    private final int variant;
    private boolean entitySpawned = false;

    public ModernEstablishmentPiece(int centerX, int baseY, int centerZ, int variant) {
        super(
                ModStructures.MODERN_ESTABLISHMENT_PIECE,
                0,
                new BlockBox(
                        centerX - HALF_SPAN_X,
                        baseY + MIN_REL_Y,
                        centerZ - HALF_SPAN_Z,
                        centerX + HALF_SPAN_X,
                        baseY + MAX_REL_Y,
                        centerZ + HALF_SPAN_Z
                )
        );
        this.centerX = centerX;
        this.baseY = baseY;
        this.centerZ = centerZ;
        this.variant = Math.max(0, Math.min(1, variant));
        this.setOrientation(Direction.SOUTH);
    }

    public ModernEstablishmentPiece(StructureContext context, NbtCompound nbt) {
        super(ModStructures.MODERN_ESTABLISHMENT_PIECE, nbt);
        this.centerX = nbt.getInt("CenterX");
        this.baseY = nbt.getInt("BaseY");
        this.centerZ = nbt.getInt("CenterZ");
        this.variant = Math.max(0, Math.min(1, nbt.getInt("Variant")));
        this.entitySpawned = nbt.getBoolean("EntitySpawned");
    }

    public int getCenterX() {
        return this.centerX;
    }

    public int getBaseY() {
        return this.baseY;
    }

    public int getCenterZ() {
        return this.centerZ;
    }

    public int getVariant() {
        return this.variant;
    }

    public int getRoadEntryZ() {
        return this.variant == 0 ? this.centerZ + 18 : this.centerZ + 10;
    }

    @Override
    protected void writeNbt(StructureContext context, NbtCompound nbt) {
        nbt.putInt("CenterX", this.centerX);
        nbt.putInt("BaseY", this.baseY);
        nbt.putInt("CenterZ", this.centerZ);
        nbt.putInt("Variant", this.variant);
        nbt.putBoolean("EntitySpawned", this.entitySpawned);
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
        generateStructure(world, chunkBox, random);
    }

    public void generateStructure(StructureWorldAccess world, BlockBox chunkBox, Random random) {
        if (ModernEstablishmentCustomEdits.applyCustomStructureIfPresent(
                world, chunkBox, this.centerX, this.baseY, this.centerZ, this.variant)) {
            ensureCajeroSpawned(world, chunkBox);
            ensureTaqueroSpawned(world, chunkBox);
            return;
        }
        if (this.variant == 0) {
            generateOxxo(world, chunkBox, random);
        } else {
            generateTaqueria(world, chunkBox, random);
        }
    }

    public void regenerateForRepair(ServerWorld world) {
        BlockBox fullBox = new BlockBox(
                this.centerX - HALF_SPAN_X,
                this.baseY + MIN_REL_Y,
                this.centerZ - HALF_SPAN_Z,
                this.centerX + HALF_SPAN_X,
                this.baseY + MAX_REL_Y,
                this.centerZ + HALF_SPAN_Z
        );
        Random random = Random.create(world.getSeed() ^ BlockPos.asLong(this.centerX, this.baseY, this.centerZ));
        generateStructure(world, fullBox, random);
    }

    private record BiomeSoil(BlockState top, BlockState under, BlockState stone) {
    }

    private BiomeSoil detectLocalBiomeSoil(StructureWorldAccess world, BlockBox chunkBox) {
        int probeX = MathHelper.clamp(this.centerX, chunkBox.getMinX(), chunkBox.getMaxX());
        int probeZ = MathHelper.clamp(this.centerZ, chunkBox.getMinZ(), chunkBox.getMaxZ());
        int y = findNaturalGroundY(world, probeX, probeZ, this.baseY);
        if (y != Integer.MIN_VALUE) {
            BlockState top = world.getBlockState(new BlockPos(probeX, y, probeZ));
            if (top.isOf(Blocks.SAND) || top.isOf(Blocks.SANDSTONE)) {
                return new BiomeSoil(Blocks.SAND.getDefaultState(), Blocks.SANDSTONE.getDefaultState(), Blocks.SANDSTONE.getDefaultState());
            }
            if (top.isOf(Blocks.RED_SAND) || top.isOf(Blocks.RED_SANDSTONE)) {
                return new BiomeSoil(Blocks.RED_SAND.getDefaultState(), Blocks.RED_SANDSTONE.getDefaultState(), Blocks.RED_SANDSTONE.getDefaultState());
            }
            if (top.isOf(Blocks.PODZOL)) {
                return new BiomeSoil(Blocks.PODZOL.getDefaultState(), Blocks.DIRT.getDefaultState(), Blocks.STONE.getDefaultState());
            }
            if (top.isOf(Blocks.SNOW_BLOCK)) {
                return new BiomeSoil(Blocks.SNOW_BLOCK.getDefaultState(), Blocks.DIRT.getDefaultState(), Blocks.STONE.getDefaultState());
            }
        }
        return new BiomeSoil(Blocks.GRASS_BLOCK.getDefaultState(), Blocks.DIRT.getDefaultState(), Blocks.STONE.getDefaultState());
    }

    private static int findNaturalGroundY(StructureWorldAccess world, int x, int z, int hintY) {
        int hm = world.getTopY(Heightmap.Type.OCEAN_FLOOR_WG, x, z) - 1;
        int startY = Math.min(world.getTopYInclusive() - 2, Math.max(hm, hintY + 8));
        int minY = Math.max(world.getBottomY() + 2, Math.min(hm, hintY) - 12);
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int y = startY; y >= minY; y--) {
            pos.set(x, y, z);
            BlockState s = world.getBlockState(pos);
            if (s.isAir() || !s.getFluidState().isEmpty() || s.isIn(BlockTags.LEAVES) || s.isIn(BlockTags.LOGS) || isVegetationOrSnow(s)) {
                continue;
            }
            if (s.isSolidBlock(world, pos)) {
                return y;
            }
        }
        return hintY;
    }

    private static boolean isVegetationOrSnow(BlockState state) {
        return state.isIn(BlockTags.LEAVES)
                || state.isIn(BlockTags.LOGS)
                || state.isIn(BlockTags.FLOWERS)
                || state.isIn(BlockTags.SAPLINGS)
                || state.isIn(BlockTags.REPLACEABLE_BY_TREES)
                || state.isOf(Blocks.VINE)
                || state.isOf(Blocks.SNOW)
                || state.isOf(Blocks.RED_MUSHROOM_BLOCK)
                || state.isOf(Blocks.BROWN_MUSHROOM_BLOCK)
                || state.isOf(Blocks.MUSHROOM_STEM);
    }

    /**
     * Adapta naturalmente la parcela al terreno del bioma (relleno orgánico sin torres de piedra,
     * talud perimetral suavizado en 5 bloques y limpieza total de troncos/hojas superpuestos).
     */
    private void gradeTerrainAndClearCanopy(
            StructureWorldAccess world,
            BlockBox chunkBox,
            int lotHalfX,
            int lotMinDz,
            int lotMaxDz,
            int blendWidth
    ) {
        BiomeSoil soil = detectLocalBiomeSoil(world, chunkBox);
        BlockState air = Blocks.AIR.getDefaultState();
        int bottomLimit = Math.max(world.getBottomY() + 1, this.baseY + MIN_REL_Y);
        int topClearY = Math.min(world.getTopYInclusive(), this.baseY + MAX_REL_Y + 6);
        int minDx = Math.max(-HALF_SPAN_X, -lotHalfX - blendWidth);
        int maxDx = Math.min(HALF_SPAN_X, lotHalfX + blendWidth);
        int minDz = Math.max(-HALF_SPAN_Z, lotMinDz - blendWidth);
        int maxDz = Math.min(HALF_SPAN_Z, lotMaxDz + blendWidth);

        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int dx = minDx; dx <= maxDx; dx++) {
            int wx = this.centerX + dx;
            if (wx < chunkBox.getMinX() || wx > chunkBox.getMaxX()) {
                continue;
            }
            int outX = Math.max(0, Math.abs(dx) - lotHalfX);
            for (int dz = minDz; dz <= maxDz; dz++) {
                int wz = this.centerZ + dz;
                if (wz < chunkBox.getMinZ() || wz > chunkBox.getMaxZ()) {
                    continue;
                }
                int outZ = dz < lotMinDz ? (lotMinDz - dz) : (dz > lotMaxDz ? (dz - lotMaxDz) : 0);
                int dist = Math.max(outX, outZ);

                if (dist == 0) {
                    // Relleno natural debajo del lote hasta tocar suelo firme
                    for (int dy = -1; dy >= MIN_REL_Y; dy--) {
                        int wy = this.baseY + dy;
                        if (wy < bottomLimit) {
                            break;
                        }
                        pos.set(wx, wy, wz);
                        BlockState cur = world.getBlockState(pos);
                        if (!cur.isAir() && cur.getFluidState().isEmpty()
                                && !cur.isIn(BlockTags.LEAVES) && !cur.isIn(BlockTags.LOGS)
                                && !isVegetationOrSnow(cur) && cur.isSolidBlock(world, pos)) {
                            break;
                        }
                        setDirect(world, pos, dy >= -3 ? soil.under() : soil.stone());
                    }
                    // Limpiar espacio interior y copa de árboles encima
                    for (int wy = this.baseY + 1; wy <= topClearY; wy++) {
                        pos.set(wx, wy, wz);
                        if (!world.getBlockState(pos).isAir()) {
                            setDirect(world, pos, air);
                        }
                    }
                } else {
                    int natY = findNaturalGroundY(world, wx, wz, this.baseY);
                    float t = (float) dist / (float) (blendWidth + 1);
                    float smoothT = t * t * (3.0F - 2.0F * t);
                    int targetY = Math.round(MathHelper.lerp(smoothT, (float) this.baseY, (float) natY));
                    targetY = MathHelper.clamp(targetY, bottomLimit + 1, this.baseY + MAX_REL_Y - 1);

                    if (targetY > natY) {
                        for (int wy = Math.max(bottomLimit, natY - 2); wy < targetY; wy++) {
                            pos.set(wx, wy, wz);
                            BlockState fill = (targetY - wy <= 3) ? soil.under() : soil.stone();
                            if (world.getBlockState(pos) != fill) {
                                setDirect(world, pos, fill);
                            }
                        }
                        pos.set(wx, targetY, wz);
                        setDirect(world, pos, soil.top());
                    } else if (targetY < natY) {
                        pos.set(wx, targetY, wz);
                        setDirect(world, pos, soil.top());
                        for (int wy = targetY - 1; wy >= Math.max(bottomLimit, targetY - 3); wy--) {
                            pos.set(wx, wy, wz);
                            BlockState cur = world.getBlockState(pos);
                            if (cur.isAir() || !cur.getFluidState().isEmpty() || isVegetationOrSnow(cur)) {
                                setDirect(world, pos, soil.under());
                            }
                        }
                    } else {
                        pos.set(wx, targetY, wz);
                        BlockState cur = world.getBlockState(pos);
                        if (cur.isAir() || cur.isIn(BlockTags.LEAVES) || cur.isIn(BlockTags.LOGS)) {
                            setDirect(world, pos, soil.top());
                        }
                    }

                    // Despejar aire, troncos y hojas flotantes sobre el talud suavizado
                    for (int wy = targetY + 1; wy <= topClearY; wy++) {
                        pos.set(wx, wy, wz);
                        BlockState cur = world.getBlockState(pos);
                        if (cur.isAir()) {
                            continue;
                        }
                        if (wy <= natY || dist <= 2 || isVegetationOrSnow(cur) || !cur.getFluidState().isEmpty()) {
                            setDirect(world, pos, air);
                        }
                    }
                }
            }
        }
    }

    /** Limpia árboles/hojas que la fase VEGETAL_DECORATION pudiera haber generado encima de la estructura. */
    public static void clearOverhangingTreesAbovePiece(StructureWorldAccess world, BlockBox chunkBox, ModernEstablishmentPiece piece) {
        int lotHalfX = piece.variant == 0 ? 15 : 10;
        int lotMinDz = piece.variant == 0 ? -13 : -8;
        int lotMaxDz = piece.variant == 0 ? 18 : 10;
        int margin = 3;

        int minX = Math.max(chunkBox.getMinX(), piece.centerX - lotHalfX - margin);
        int maxX = Math.min(chunkBox.getMaxX(), piece.centerX + lotHalfX + margin);
        int minZ = Math.max(chunkBox.getMinZ(), piece.centerZ + lotMinDz - margin);
        int maxZ = Math.min(chunkBox.getMaxZ(), piece.centerZ + lotMaxDz + margin);
        if (minX > maxX || minZ > maxZ) {
            return;
        }
        int startY = piece.baseY + (piece.variant == 0 ? 4 : 4);
        int endY = Math.min(world.getTopYInclusive(), piece.baseY + MAX_REL_Y + 8);
        BlockPos.Mutable pos = new BlockPos.Mutable();
        BlockState air = Blocks.AIR.getDefaultState();
        for (int wx = minX; wx <= maxX; wx++) {
            for (int wz = minZ; wz <= maxZ; wz++) {
                boolean insideBuilding = piece.variant == 0
                        ? (Math.abs(wx - piece.centerX) <= 12 && wz >= piece.centerZ - 12 && wz <= piece.centerZ + 4)
                        : (Math.abs(wx - piece.centerX) <= 8 && wz >= piece.centerZ - 7 && wz <= piece.centerZ + 7);
                int fromY = insideBuilding ? piece.baseY + 7 : piece.baseY + 2;
                fromY = Math.max(startY, fromY);
                for (int wy = fromY; wy <= endY; wy++) {
                    pos.set(wx, wy, wz);
                    BlockState s = world.getBlockState(pos);
                    if (s.isIn(BlockTags.LEAVES) || s.isIn(BlockTags.LOGS) || s.isOf(Blocks.VINE)) {
                        world.setBlockState(pos, air, BUILD_FLAGS);
                    }
                }
            }
        }
    }

    private void generateOxxo(StructureWorldAccess world, BlockBox chunkBox, Random random) {
        BlockState stoneBricks = Blocks.STONE_BRICKS.getDefaultState();
        BlockState smoothStone = Blocks.SMOOTH_STONE.getDefaultState();
        BlockState smoothAndesite = Blocks.POLISHED_ANDESITE.getDefaultState();
        BlockState whiteConcrete = Blocks.WHITE_CONCRETE.getDefaultState();
        BlockState lightGrayConcrete = Blocks.LIGHT_GRAY_CONCRETE.getDefaultState();
        BlockState grayConcrete = Blocks.GRAY_CONCRETE.getDefaultState();
        BlockState redConcrete = Blocks.RED_CONCRETE.getDefaultState();
        BlockState yellowConcrete = Blocks.YELLOW_CONCRETE.getDefaultState();
        BlockState redTerracotta = Blocks.RED_TERRACOTTA.getDefaultState();
        BlockState smoothQuartz = Blocks.SMOOTH_QUARTZ.getDefaultState();
        BlockState quartzSlab = Blocks.SMOOTH_QUARTZ_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState glassPane = Blocks.LIGHT_BLUE_STAINED_GLASS_PANE.getDefaultState();

        // Terreno nivelado + talud natural de 5 bloques + limpieza de copas (lote dx=-15..15, dz=-13..18)
        gradeTerrainAndClearCanopy(world, chunkBox, 15, -13, 18, 5);

        // Suelo de la parcela: piso ajedrezado interior, banqueta amplia, 6 cajones + carril amplio
        for (int dx = -15; dx <= 15; dx++) {
            for (int dz = -13; dz <= 18; dz++) {
                int x = this.centerX + dx;
                int z = this.centerZ + dz;
                BlockState floor;
                if (Math.abs(dx) <= 10 && dz >= -11 && dz <= 1) {
                    floor = ((dx + dz) & 1) == 0 ? whiteConcrete : lightGrayConcrete;
                } else if (dz == 2 && Math.abs(dx) <= 1) {
                    floor = smoothAndesite;
                } else if (Math.abs(dx) <= 14 && dz >= 6 && dz <= 17) {
                    boolean stallDivider = dz >= 7 && dz <= 11
                            && (dx == -14 || dx == -10 || dx == -6 || dx == -2 || dx == 2 || dx == 6 || dx == 10 || dx == 14);
                    boolean wheelStop = dz == 6 && ((Math.abs(dx) >= 3 && Math.abs(dx) <= 4)
                            || (Math.abs(dx) >= 7 && Math.abs(dx) <= 8)
                            || (Math.abs(dx) >= 11 && Math.abs(dx) <= 12));
                    boolean centerDash = dz == 14 && Math.abs(dx) <= 11 && Math.floorMod(dx, 4) < 2;
                    boolean crosswalk = dz >= 6 && dz <= 11 && Math.abs(dx) <= 1 && ((dz & 1) == 0);
                    if (wheelStop) {
                        floor = yellowConcrete;
                    } else if (stallDivider || centerDash || crosswalk) {
                        floor = whiteConcrete;
                    } else {
                        floor = grayConcrete;
                    }
                } else if (dz == 18 && Math.abs(dx) <= 3) {
                    floor = grayConcrete;
                } else if (dz == 5 && Math.abs(dx) >= 2 && Math.abs(dx) <= 13) {
                    floor = yellowConcrete;
                } else {
                    floor = smoothStone;
                }
                setSafe(world, chunkBox, x, this.baseY, z, floor);
            }
        }

        // Muros de la tienda ampliada (dx = -11..11, dz = -12..2, dy = 1..4)
        for (int dx = -11; dx <= 11; dx++) {
            for (int dz = -12; dz <= 2; dz++) {
                boolean wall = Math.abs(dx) == 11 || dz == -12 || dz == 2;
                if (!wall) {
                    continue;
                }
                int x = this.centerX + dx;
                int z = this.centerZ + dz;
                boolean corner = Math.abs(dx) == 11 && (dz == -12 || dz == 2);
                boolean entrance = (dz == 2 && Math.abs(dx) <= 1);
                boolean doorJamb = (dz == 2 && Math.abs(dx) == 2);
                boolean frontWindow = (dz == 2 && Math.abs(dx) >= 4 && Math.abs(dx) <= 9);
                boolean sideWindow = (Math.abs(dx) == 11 && (dz == -8 || dz == -7 || dz == -4 || dz == -3 || dz == -2));

                for (int dy = 1; dy <= 4; dy++) {
                    if (entrance && dy <= 3) {
                        continue;
                    }
                    BlockState blockState;
                    if (corner || (doorJamb && dy <= 3)) {
                        blockState = smoothQuartz;
                    } else if ((frontWindow || sideWindow) && (dy == 2 || dy == 3)) {
                        blockState = glassPane;
                    } else if (dy == 1) {
                        blockState = (dz == 2) ? redTerracotta : smoothAndesite;
                    } else {
                        blockState = whiteConcrete;
                    }
                    setSafe(world, chunkBox, x, this.baseY + dy, z, blockState);
                }
            }
        }

        // Marquesina OXXO extendida (dx = -11..11, dz = -12..3)
        for (int dx = -11; dx <= 11; dx++) {
            for (int dz = -12; dz <= 3; dz++) {
                int x = this.centerX + dx;
                int z = this.centerZ + dz;
                boolean onFacadeRim = Math.abs(dx) == 11 || dz == -12 || dz == 3 || dz == 2;
                if (dz <= 2) {
                    boolean lamp = (dx == -6 || dx == 0 || dx == 6) && (dz == -8 || dz == -4 || dz == 0);
                    setSafe(world, chunkBox, x, this.baseY + 5, z, lamp ? Blocks.SEA_LANTERN.getDefaultState() : whiteConcrete);
                    setSafe(world, chunkBox, x, this.baseY + 6, z, smoothStone);
                }
                if (onFacadeRim) {
                    setSafe(world, chunkBox, x, this.baseY + 4, z, yellowConcrete);
                    setSafe(world, chunkBox, x, this.baseY + 5, z, redConcrete);
                    setSafe(world, chunkBox, x, this.baseY + 6, z, redConcrete);
                    setSafe(world, chunkBox, x, this.baseY + 7, z, quartzSlab);
                }
            }
        }

        // Unidades de aire acondicionado en azotea
        for (int dx = 4; dx <= 8; dx++) {
            for (int dz = -9; dz <= -7; dz++) {
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 7, this.centerZ + dz, smoothAndesite);
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 8, this.centerZ + dz,
                        Blocks.IRON_TRAPDOOR.getDefaultState().with(TrapdoorBlock.FACING, Direction.SOUTH));
            }
        }

        // Letrero OXXO y estandartes frontales (dz = 4)
        placeWallSign(world, chunkBox, this.centerX, this.baseY + 5, this.centerZ + 4, Direction.SOUTH,
                Blocks.BIRCH_WALL_SIGN, DyeColor.YELLOW,
                "TIENDA OXXO", "Abierto 24 Horas", "Café Andatti", "y Vikingos");
        setSafe(world, chunkBox, this.centerX - 3, this.baseY + 5, this.centerZ + 4,
                Blocks.RED_WALL_BANNER.getDefaultState().with(WallBannerBlock.FACING, Direction.SOUTH));
        setSafe(world, chunkBox, this.centerX + 3, this.baseY + 5, this.centerZ + 4,
                Blocks.YELLOW_WALL_BANNER.getDefaultState().with(WallBannerBlock.FACING, Direction.SOUTH));

        // Mobiliario de banqueta y farolas del estacionamiento grande
        for (int bx : new int[]{-3, 3}) {
            setSafe(world, chunkBox, this.centerX + bx, this.baseY + 1, this.centerZ + 4, Blocks.POLISHED_BLACKSTONE_WALL.getDefaultState());
            setSafe(world, chunkBox, this.centerX + bx, this.baseY + 2, this.centerZ + 4, Blocks.YELLOW_CARPET.getDefaultState());
        }
        for (int px : new int[]{-9, 9}) {
            setSafe(world, chunkBox, this.centerX + px, this.baseY + 1, this.centerZ + 4, stoneBricks);
            setSafe(world, chunkBox, this.centerX + px, this.baseY + 2, this.centerZ + 4, Blocks.POTTED_AZALEA_BUSH.getDefaultState());
        }
        setSafe(world, chunkBox, this.centerX + 11, this.baseY + 1, this.centerZ + 5, Blocks.CAULDRON.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 11, this.baseY + 2, this.centerZ + 5, Blocks.IRON_TRAPDOOR.getDefaultState());

        placeStreetLamp(world, chunkBox, this.centerX - 12, this.centerZ + 4, Direction.EAST);
        placeStreetLamp(world, chunkBox, this.centerX - 14, this.centerZ + 17, Direction.EAST);
        placeStreetLamp(world, chunkBox, this.centerX + 14, this.centerZ + 17, Direction.WEST);

        // Cuarto frío trasero tras los enfriadores (dz = -11, dx = 0 pilar; iluminación arriba a dy = 3)
        setSafe(world, chunkBox, this.centerX, this.baseY + 1, this.centerZ - 11, smoothQuartz);
        setSafe(world, chunkBox, this.centerX, this.baseY + 2, this.centerZ - 11, smoothQuartz);
        setSafe(world, chunkBox, this.centerX, this.baseY + 3, this.centerZ - 11, smoothQuartz);
        for (int dx = -4; dx <= 4; dx++) {
            if (dx != 0) {
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 3, this.centerZ - 11,
                        (dx & 1) == 0 ? Blocks.SEA_LANTERN.getDefaultState() : smoothQuartz);
            }
        }

        // Mostrador doble en L (izquierda, acceso libre por dz = -5)
        for (int dx = -10; dx <= -5; dx++) {
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 1, this.centerZ, redTerracotta);
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 2, this.centerZ,
                    (dx == -8 || dx == -6) ? Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE.getDefaultState() : Blocks.WHITE_CARPET.getDefaultState());
        }
        for (int dz = -4; dz <= -1; dz++) {
            if (dz == -4) {
                setSafe(world, chunkBox, this.centerX - 5, this.baseY + 1, this.centerZ + dz,
                        Blocks.OAK_FENCE_GATE.getDefaultState().with(FenceGateBlock.FACING, Direction.EAST));
            } else {
                setSafe(world, chunkBox, this.centerX - 5, this.baseY + 1, this.centerZ + dz, redTerracotta);
            }
        }

        // Barra derecha de Café Andatti y Vikingos (dx = 10, dz = -8..0)
        setSafe(world, chunkBox, this.centerX + 10, this.baseY + 1, this.centerZ - 8, redTerracotta);
        setSafe(world, chunkBox, this.centerX + 10, this.baseY + 2, this.centerZ - 8, Blocks.FLOWER_POT.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 10, this.baseY + 1, this.centerZ - 7,
                Blocks.SMOKER.getDefaultState().with(net.minecraft.block.SmokerBlock.FACING, Direction.WEST));
        setSafe(world, chunkBox, this.centerX + 10, this.baseY + 1, this.centerZ - 6,
                Blocks.SMOKER.getDefaultState().with(net.minecraft.block.SmokerBlock.FACING, Direction.WEST));
        setSafe(world, chunkBox, this.centerX + 10, this.baseY + 1, this.centerZ - 5, Blocks.CAULDRON.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 10, this.baseY + 1, this.centerZ - 4, smoothAndesite);
        setSafe(world, chunkBox, this.centerX + 10, this.baseY + 2, this.centerZ - 4, Blocks.WHITE_CARPET.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 10, this.baseY + 1, this.centerZ - 3, redTerracotta);
        setSafe(world, chunkBox, this.centerX + 10, this.baseY + 2, this.centerZ - 3, Blocks.DECORATED_POT.getDefaultState());

        // Cofre de mostrador (role 0) y bodega trasera izquierda (role 1)
        placeLootContainer(world, chunkBox, this.centerX + 10, this.baseY + 1, this.centerZ, Direction.WEST, random, true, 0);
        setSafe(world, chunkBox, this.centerX - 10, this.baseY + 1, this.centerZ - 11, Blocks.BARREL.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 10, this.baseY + 2, this.centerZ - 11, Blocks.BARREL.getDefaultState());
        placeLootContainer(world, chunkBox, this.centerX - 9, this.baseY + 1, this.centerZ - 11, Direction.SOUTH, random, true, 1);

        // 48 Contenedores comerciales (filas de 2 bloques de altura): 32 Estanterías de comida + 16 Enfriadores del OXXO
        // Algoritmo determinista: se rellena 1 de cada 4 usando populateEstablishmentChest(..., isOxxo = true, 0)
        List<ShelfPlacement> shopContainers = new ArrayList<>(48);
        for (int dz = -7; dz <= -4; dz++) {
            for (int dy = 1; dy <= 2; dy++) {
                shopContainers.add(new ShelfPlacement(this.centerX - 2, this.baseY + dy, this.centerZ + dz, Direction.EAST, false));
            }
        }
        for (int dz = -7; dz <= -4; dz++) {
            for (int dy = 1; dy <= 2; dy++) {
                shopContainers.add(new ShelfPlacement(this.centerX + 2, this.baseY + dy, this.centerZ + dz, Direction.WEST, false));
            }
        }
        for (int dz = -7; dz <= -4; dz++) {
            for (int dy = 1; dy <= 2; dy++) {
                shopContainers.add(new ShelfPlacement(this.centerX + 3, this.baseY + dy, this.centerZ + dz, Direction.EAST, false));
            }
        }
        for (int dz = -7; dz <= -4; dz++) {
            for (int dy = 1; dy <= 2; dy++) {
                shopContainers.add(new ShelfPlacement(this.centerX + 7, this.baseY + dy, this.centerZ + dz, Direction.WEST, false));
            }
        }
        for (int dx : new int[]{-4, -3, -2, -1, 1, 2, 3, 4}) {
            for (int dy = 1; dy <= 2; dy++) {
                shopContainers.add(new ShelfPlacement(this.centerX + dx, this.baseY + dy, this.centerZ - 11, Direction.SOUTH, true));
            }
        }

        Random layoutRng = Random.create(world.getSeed() ^ BlockPos.asLong(this.centerX, this.baseY, this.centerZ) ^ 0x4F58584FL);
        for (int groupStart = 0; groupStart < shopContainers.size(); groupStart += 4) {
            int groupLen = Math.min(4, shopContainers.size() - groupStart);
            int chosenOffset = layoutRng.nextInt(groupLen);
            long itemSeedBase = layoutRng.nextLong();
            for (int offset = 0; offset < groupLen; offset++) {
                ShelfPlacement sp = shopContainers.get(groupStart + offset);
                BlockPos pos = new BlockPos(sp.x(), sp.y(), sp.z());
                if (!chunkBox.contains(pos)) {
                    continue;
                }
                BlockState state = (sp.cooler() ? ModBlocks.OXXO_COOLER : ModBlocks.OXXO_FOOD_SHELF)
                        .getDefaultState()
                        .with(OxxoContainerBlock.FACING, sp.facing());
                world.setBlockState(pos, state, BUILD_FLAGS);
                if (offset == chosenOffset) {
                    populateEstablishmentChest(world, pos, Random.create(itemSeedBase ^ pos.asLong()), true, 0);
                }
            }
        }

        ensureCajeroSpawned(world, chunkBox);
    }

    private record ShelfPlacement(int x, int y, int z, Direction facing, boolean cooler) {
    }

    private void placeStreetLamp(StructureWorldAccess world, BlockBox chunkBox, int x, int z, Direction armDir) {
        for (int ly = 1; ly <= 4; ly++) {
            setSafe(world, chunkBox, x, this.baseY + ly, z, Blocks.STONE_BRICK_WALL.getDefaultState());
        }
        setSafe(world, chunkBox, x, this.baseY + 5, z, Blocks.POLISHED_ANDESITE.getDefaultState());
        int lx = x + armDir.getOffsetX();
        int lz = z + armDir.getOffsetZ();
        setSafe(world, chunkBox, lx, this.baseY + 5, lz, Blocks.IRON_BARS.getDefaultState());
        setSafe(world, chunkBox, lx, this.baseY + 4, lz,
                Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true));
    }

    private void generateTaqueria(StructureWorldAccess world, BlockBox chunkBox, Random random) {
        BlockState cobblestone = Blocks.COBBLESTONE.getDefaultState();
        BlockState bricks = Blocks.BRICKS.getDefaultState();
        BlockState mudBricks = Blocks.MUD_BRICKS.getDefaultState();
        BlockState terracotta = Blocks.TERRACOTTA.getDefaultState();
        BlockState orangeTerracotta = Blocks.ORANGE_TERRACOTTA.getDefaultState();
        BlockState brownTerracotta = Blocks.BROWN_TERRACOTTA.getDefaultState();
        BlockState whiteTerracotta = Blocks.WHITE_TERRACOTTA.getDefaultState();
        BlockState smoothStone = Blocks.SMOOTH_STONE.getDefaultState();
        BlockState polishedGranite = Blocks.POLISHED_GRANITE.getDefaultState();
        BlockState smoothAndesite = Blocks.POLISHED_ANDESITE.getDefaultState();
        BlockState smoothSandstone = Blocks.SMOOTH_SANDSTONE.getDefaultState();
        BlockState spruceLog = Blocks.STRIPPED_SPRUCE_LOG.getDefaultState();
        BlockState spruceFence = Blocks.SPRUCE_FENCE.getDefaultState();
        BlockState spruceSlabTop = Blocks.SPRUCE_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.TOP);

        // Terreno nivelado + talud natural de 5 bloques + limpieza de árboles (dx = -10..10, dz = -8..10)
        gradeTerrainAndClearCanopy(world, chunkBox, 10, -8, 10, 5);

        // Piso: cocina limpia al norte, patio cálido de barro al sur y banqueta frontal
        for (int dx = -10; dx <= 10; dx++) {
            for (int dz = -8; dz <= 10; dz++) {
                int x = this.centerX + dx;
                int z = this.centerZ + dz;
                BlockState floor;
                if (Math.abs(dx) <= 7 && dz >= -6 && dz <= -1) {
                    floor = ((dx + dz) & 1) == 0 ? whiteTerracotta : smoothStone;
                } else if (dz >= 8 || Math.abs(dx) >= 9 || dz <= -7) {
                    floor = (dz == 7 || dz == 8) ? smoothAndesite : smoothStone;
                } else if (Math.abs(dx) == 8 || dz == 7) {
                    floor = bricks;
                } else {
                    floor = ((dx + dz) & 1) == 0 ? terracotta : brownTerracotta;
                }
                setSafe(world, chunkBox, x, this.baseY, z, floor);
            }
        }

        // Muros traseros y laterales de la cocina (dz = -6, dx = ±7)
        for (int dx = -7; dx <= 7; dx++) {
            for (int dy = 1; dy <= 5; dy++) {
                BlockState rearMat = dy == 1 ? mudBricks : (dy == 5 ? smoothSandstone : bricks);
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + dy, this.centerZ - 6, rearMat);
            }
        }
        for (int dz = -5; dz <= -1; dz++) {
            for (int side : new int[]{-7, 7}) {
                boolean archOpening = (dz == -3 || dz == -2);
                for (int dy = 1; dy <= 5; dy++) {
                    if (archOpening && (dy == 2 || dy == 3)) {
                        continue;
                    }
                    setSafe(world, chunkBox, this.centerX + side, this.baseY + dy, this.centerZ + dz, dy == 5 ? smoothSandstone : bricks);
                }
            }
        }

        // Techo de cocina y chimenea extractora humeante
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -6; dz <= -1; dz++) {
                boolean kitchenLight = (dx == -4 || dx == 0 || dx == 4) && dz == -3;
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 5, this.centerZ + dz,
                        kitchenLight ? Blocks.OCHRE_FROGLIGHT.getDefaultState() : terracotta);
                if (dz <= -2 && Math.abs(dx) <= 6) {
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 6, this.centerZ + dz, bricks);
                }
            }
        }
        setSafe(world, chunkBox, this.centerX, this.baseY + 6, this.centerZ - 6, bricks);
        setSafe(world, chunkBox, this.centerX, this.baseY + 7, this.centerZ - 6, Blocks.CAMPFIRE.getDefaultState());
        for (int side : new int[]{-1, 1}) {
            setSafe(world, chunkBox, this.centerX + side, this.baseY + 6, this.centerZ - 6, bricks);
            setSafe(world, chunkBox, this.centerX + side, this.baseY + 7, this.centerZ - 6, Blocks.BRICK_WALL.getDefaultState());
        }

        // Postes de madera del patio y toldo rayado mexicano (dx = -7..7, dz = 0..6)
        int[][] posts = {{-7, 0}, {7, 0}, {-7, 5}, {-3, 5}, {3, 5}, {7, 5}};
        for (int[] p : posts) {
            for (int dy = 1; dy <= 4; dy++) {
                setSafe(world, chunkBox, this.centerX + p[0], this.baseY + dy, this.centerZ + p[1], spruceLog);
            }
        }
        for (int lx : new int[]{-5, 0, 5}) {
            setSafe(world, chunkBox, this.centerX + lx, this.baseY + 4, this.centerZ + 3,
                    Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true));
        }

        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = 0; dz <= 6; dz++) {
                if (dz == 6) {
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 4, this.centerZ + dz, spruceSlabTop);
                    continue;
                }
                BlockState canopy = switch (Math.floorMod(dx, 3)) {
                    case 0 -> Blocks.RED_WOOL.getDefaultState();
                    case 1 -> Blocks.WHITE_WOOL.getDefaultState();
                    default -> Blocks.ORANGE_WOOL.getDefaultState();
                };
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 5, this.centerZ + dz, canopy);
            }
        }

        // Estaciones de cocina: mesa de preparación, trompo al pastor, planchas y fregadero
        setSafe(world, chunkBox, this.centerX - 5, this.baseY + 1, this.centerZ - 5, Blocks.CRAFTING_TABLE.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 4, this.baseY + 1, this.centerZ - 5, smoothAndesite);
        setSafe(world, chunkBox, this.centerX - 4, this.baseY + 2, this.centerZ - 5, Blocks.FLOWER_POT.getDefaultState());

        // Trompo al Pastor icónico
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 1, this.centerZ - 4, smoothAndesite);
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 2, this.centerZ - 4, orangeTerracotta);
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 3, this.centerZ - 4, Blocks.YELLOW_CONCRETE.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 4, this.centerZ - 4, Blocks.LIGHTNING_ROD.getDefaultState());

        // Plancha doble de carbón/asado
        setSafe(world, chunkBox, this.centerX, this.baseY + 1, this.centerZ - 5,
                Blocks.SMOKER.getDefaultState().with(net.minecraft.block.SmokerBlock.FACING, Direction.SOUTH));
        setSafe(world, chunkBox, this.centerX + 1, this.baseY + 1, this.centerZ - 5,
                Blocks.SMOKER.getDefaultState().with(net.minecraft.block.SmokerBlock.FACING, Direction.SOUTH));

        // Fregadero funcional
        setSafe(world, chunkBox, this.centerX + 4, this.baseY + 1, this.centerZ - 5,
                Blocks.WATER_CAULDRON.getDefaultState().with(LeveledCauldronBlock.LEVEL, 3));
        setSafe(world, chunkBox, this.centerX + 4, this.baseY + 2, this.centerZ - 5,
                Blocks.TRIPWIRE_HOOK.getDefaultState().with(TripwireHookBlock.FACING, Direction.SOUTH));

        // Barra frontal de servicio y salsas (dz = -1, puerta lateral en dx = 5..6)
        for (int dx = -6; dx <= 4; dx++) {
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 1, this.centerZ - 1, polishedGranite);
        }
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 2, this.centerZ - 1, Blocks.FLOWER_POT.getDefaultState());
        setSafe(world, chunkBox, this.centerX, this.baseY + 2, this.centerZ - 1, Blocks.DECORATED_POT.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 2, this.baseY + 2, this.centerZ - 1, Blocks.FLOWER_POT.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 5, this.baseY + 1, this.centerZ - 1,
                Blocks.SPRUCE_FENCE_GATE.getDefaultState().with(FenceGateBlock.FACING, Direction.SOUTH));
        setSafe(world, chunkBox, this.centerX + 6, this.baseY + 1, this.centerZ - 1, bricks);

        // Cartel de menú luminoso
        placeWallSign(world, chunkBox, this.centerX, this.baseY + 4, this.centerZ, Direction.SOUTH,
                Blocks.DARK_OAK_WALL_SIGN, DyeColor.ORANGE,
                "TAQUERÍA URBANA", "Pastor y Birria", "Suadero y Asada", "Salsas Frescas");

        // Comedor exterior en patio (4 mesas con corredor central libre)
        int[][] tables = {{-4, 2}, {4, 2}, {-4, 5}, {4, 5}};
        for (int i = 0; i < tables.length; i++) {
            int tx = this.centerX + tables[i][0];
            int tz = this.centerZ + tables[i][1];
            setSafe(world, chunkBox, tx, this.baseY + 1, tz, spruceFence);
            setSafe(world, chunkBox, tx, this.baseY + 2, tz,
                    (i < 2 ? Blocks.YELLOW_CARPET : Blocks.RED_CARPET).getDefaultState());
            setSafe(world, chunkBox, tx - 1, this.baseY + 1, tz,
                    Blocks.SPRUCE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.EAST));
            setSafe(world, chunkBox, tx + 1, this.baseY + 1, tz,
                    Blocks.SPRUCE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.WEST));
        }

        // Jardineras laterales en bordes del patio
        for (int sx : new int[]{-7, 7}) {
            setSafe(world, chunkBox, this.centerX + sx, this.baseY + 1, this.centerZ + 2, mudBricks);
            setSafe(world, chunkBox, this.centerX + sx, this.baseY + 2, this.centerZ + 2, Blocks.POTTED_CACTUS.getDefaultState());
            setSafe(world, chunkBox, this.centerX + sx, this.baseY + 1, this.centerZ + 4, mudBricks);
            setSafe(world, chunkBox, this.centerX + sx, this.baseY + 2, this.centerZ + 4, Blocks.POTTED_ORANGE_TULIP.getDefaultState());
        }

        // 2 Cofres: barra de tacos (stockRole = 0) y despensa trasera (stockRole = 1)
        placeLootContainer(world, chunkBox, this.centerX - 4, this.baseY + 1, this.centerZ - 2, Direction.SOUTH, random, false, 0);
        placeLootContainer(world, chunkBox, this.centerX + 3, this.baseY + 1, this.centerZ - 4, Direction.SOUTH, random, false, 1);

        ensureTaqueroSpawned(world, chunkBox);
    }

    public void ensureCajeroSpawned(StructureWorldAccess world, BlockBox chunkBox) {
        if (this.variant != 0 || this.entitySpawned) {
            return;
        }
        BlockPos spawnPos = new BlockPos(this.centerX - 8, this.baseY + 1, this.centerZ - 2);
        if (!chunkBox.contains(spawnPos)) {
            return;
        }
        ServerWorld sw = world.toServerWorld();
        if (sw != null) {
            Box checkBox = Box.from(new BlockBox(
                    this.centerX - 12, this.baseY - 1, this.centerZ - 12,
                    this.centerX + 12, this.baseY + 6, this.centerZ + 4
            ));
            List<CajeroOxxoEntity> existing = sw.getEntitiesByClass(CajeroOxxoEntity.class, checkBox, CajeroOxxoEntity::isAlive);
            if (!existing.isEmpty()) {
                this.entitySpawned = true;
                return;
            }
            CajeroOxxoEntity cajero = ModEntities.CAJERO_OXXO.create(sw, SpawnReason.STRUCTURE);
            if (cajero != null) {
                cajero.anchorAtStore(new Vec3d(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D), 0.0F);
                world.spawnEntityAndPassengers(cajero);
                this.entitySpawned = true;
            }
        }
    }

    public void ensureTaqueroSpawned(StructureWorldAccess world, BlockBox chunkBox) {
        if (this.variant != 1 || this.entitySpawned) {
            return;
        }
        BlockPos spawnPos = new BlockPos(this.centerX - 1, this.baseY + 1, this.centerZ - 3);
        if (!chunkBox.contains(spawnPos)) {
            return;
        }
        ServerWorld sw = world.toServerWorld();
        if (sw != null) {
            Box checkBox = Box.from(new BlockBox(
                    this.centerX - 8, this.baseY - 1, this.centerZ - 8,
                    this.centerX + 8, this.baseY + 6, this.centerZ + 4
            ));
            List<TaqueroEntity> existing = sw.getEntitiesByClass(TaqueroEntity.class, checkBox, TaqueroEntity::isAlive);
            if (!existing.isEmpty()) {
                this.entitySpawned = true;
                return;
            }
            TaqueroEntity taquero = ModEntities.EL_TAQUERO.create(sw, SpawnReason.STRUCTURE);
            if (taquero != null) {
                taquero.anchorAtStand(new Vec3d(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D), 0.0F);
                world.spawnEntityAndPassengers(taquero);
                this.entitySpawned = true;
            }
        }
    }

    private static void placeLootContainer(
            StructureWorldAccess world,
            BlockBox chunkBox,
            int x,
            int y,
            int z,
            Direction facing,
            Random random,
            boolean isOxxo,
            int stockRole
    ) {
        BlockPos pos = new BlockPos(x, y, z);
        if (!chunkBox.contains(pos)) {
            return;
        }
        world.setBlockState(pos, Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, facing), BUILD_FLAGS);
        populateEstablishmentChest(world, pos, random, isOxxo, stockRole);
    }

    private static Item randomTacoItem(Random random) {
        return switch (random.nextInt(4)) {
            case 0 -> ModItem.TACO_CARNE_ASADA;
            case 1 -> ModItem.TACO_AL_PASTOR;
            case 2 -> ModItem.TACO_DE_BIRRIA;
            default -> ModItem.TACO_DE_SUADERO;
        };
    }

    /**
     * Llena un contenedor con botín cotidiano de Etapa I:
     * comidas moderadas del mod y suministros clásicos de Minecraft sin dar ventaja excesiva.
     */
    public static void populateEstablishmentChest(
            StructureWorldAccess world,
            BlockPos pos,
            Random random,
            boolean isOxxo,
            int stockRole
    ) {
        BlockEntity be = world.getChunk(pos).getBlockEntity(pos);
        if (be == null) {
            be = world.getBlockEntity(pos);
        }
        if (!(be instanceof LootableContainerBlockEntity container)) {
            return;
        }
        int size = container.size();
        if (size <= 0) {
            return;
        }
        if (stockRole == 0) {
            if (isOxxo) {
                ItemStack primarySnack = switch (random.nextInt(3)) {
                    case 0 -> new ItemStack(ModItem.PAPAS_FRITAS, 1 + random.nextInt(2));
                    case 1 -> new ItemStack(ModItem.GALLETA_RELLENA, 1 + random.nextInt(2));
                    default -> new ItemStack(ModItem.REBANADA_PIZZA, 1 + random.nextInt(2));
                };
                placeInRandomEmptySlot(container, random, primarySnack);
                if (random.nextFloat() < 0.55F) {
                    ItemStack secondary = switch (random.nextInt(3)) {
                        case 0 -> new ItemStack(ModItem.REFRESCO_LATA, 1);
                        case 1 -> new ItemStack(ModItem.HOTDOG_VIKINGO, 1);
                        default -> new ItemStack(ModItem.DONA_GLASEADA, 1);
                    };
                    placeInRandomEmptySlot(container, random, secondary);
                }
                if (random.nextFloat() < 0.28F) {
                    placeInRandomEmptySlot(container, random,
                            new ItemStack(random.nextBoolean() ? ModItem.SOPA_MARUCHAN : ModItem.CAFE_ANDATTI, 1));
                }
                placeInRandomEmptySlot(container, random, random.nextBoolean()
                        ? new ItemStack(Items.BREAD, 1 + random.nextInt(2))
                        : new ItemStack(Items.COOKIE, 2 + random.nextInt(3)));
                if (random.nextFloat() < 0.75F) {
                    placeInRandomEmptySlot(container, random, new ItemStack(Items.APPLE, 1 + random.nextInt(2)));
                }
                if (random.nextFloat() < 0.65F) {
                    placeInRandomEmptySlot(container, random, random.nextBoolean()
                            ? new ItemStack(Items.PAPER, 1 + random.nextInt(3))
                            : new ItemStack(Items.GLASS_BOTTLE, 1 + random.nextInt(2)));
                }
                if (random.nextFloat() < 0.50F) {
                    placeInRandomEmptySlot(container, random, random.nextBoolean()
                            ? new ItemStack(Items.SUGAR, 1 + random.nextInt(2))
                            : new ItemStack(Items.EGG, 1 + random.nextInt(2)));
                }
                if (random.nextFloat() < 0.25F) {
                    placeInRandomEmptySlot(container, random, new ItemStack(Items.PUMPKIN_PIE, 1));
                }
            } else {
                boolean firstLimon = random.nextBoolean();
                placeInRandomEmptySlot(container, random, new ItemStack(
                        firstLimon ? ModItem.LIMON : ModItem.AGUACATE, 1 + random.nextInt(2)));
                if (random.nextFloat() < 0.40F) {
                    placeInRandomEmptySlot(container, random, new ItemStack(
                            firstLimon ? ModItem.AGUACATE : ModItem.LIMON, 1));
                }
                if (random.nextFloat() < 0.55F) {
                    placeInRandomEmptySlot(container, random, random.nextBoolean()
                            ? new ItemStack(ModItem.BROCHETA_ASADA, 1)
                            : new ItemStack(ModItem.PAPAS_FRITAS, 1 + random.nextInt(2)));
                }
                if (stockRole == 0) {
                    Item firstTaco = randomTacoItem(random);
                    placeInRandomEmptySlot(container, random, new ItemStack(firstTaco, 1));
                    if (random.nextFloat() < 0.50F) {
                        Item secondTaco = randomTacoItem(random);
                        if (secondTaco == firstTaco) {
                            secondTaco = firstTaco == ModItem.TACO_AL_PASTOR ? ModItem.TACO_DE_BIRRIA : ModItem.TACO_AL_PASTOR;
                        }
                        placeInRandomEmptySlot(container, random, new ItemStack(secondTaco, 1));
                    }
                } else if (random.nextFloat() < 0.45F) {
                    placeInRandomEmptySlot(container, random, new ItemStack(randomTacoItem(random), 1));
                }
                if (random.nextFloat() < 0.35F) {
                    placeInRandomEmptySlot(container, random,
                            new ItemStack(random.nextBoolean() ? ModItem.AGUA_DE_COCO : ModItem.REFRESCO_LATA, 1));
                }
                placeInRandomEmptySlot(container, random, random.nextBoolean()
                        ? new ItemStack(Items.BAKED_POTATO, 1 + random.nextInt(2))
                        : new ItemStack(Items.BREAD, 1 + random.nextInt(2)));
                if (random.nextFloat() < 0.55F) {
                    ItemStack classicMeat = switch (random.nextInt(3)) {
                        case 0 -> new ItemStack(Items.COOKED_CHICKEN, 1);
                        case 1 -> new ItemStack(Items.COOKED_PORKCHOP, 1);
                        default -> new ItemStack(Items.COOKED_MUTTON, 1);
                    };
                    placeInRandomEmptySlot(container, random, classicMeat);
                }
                if (random.nextFloat() < 0.65F) {
                    placeInRandomEmptySlot(container, random, random.nextBoolean()
                            ? new ItemStack(Items.BOWL, 1 + random.nextInt(2))
                            : new ItemStack(Items.WHEAT, 1 + random.nextInt(3)));
                }
                if (random.nextFloat() < 0.50F) {
                    placeInRandomEmptySlot(container, random, random.nextBoolean()
                            ? new ItemStack(Items.CARROT, 1 + random.nextInt(2))
                            : new ItemStack(Items.POTATO, 1 + random.nextInt(2)));
                }
            }
            if (random.nextFloat() < 0.28F) {
                placeInRandomEmptySlot(container, random, new ItemStack(ModItem.TONY_COIN, 1));
            }
        } else {
            if (random.nextFloat() < 0.75F) {
                placeInRandomEmptySlot(container, random, new ItemStack(Items.TORCH, 2 + random.nextInt(4)));
            }
            if (random.nextFloat() < 0.65F) {
                placeInRandomEmptySlot(container, random,
                        new ItemStack(random.nextBoolean() ? Items.COAL : Items.CHARCOAL, 1 + random.nextInt(3)));
            }
            if (random.nextFloat() < 0.65F) {
                placeInRandomEmptySlot(container, random, random.nextBoolean()
                        ? new ItemStack(Items.PAPER, 2 + random.nextInt(3))
                        : new ItemStack(Items.STRING, 1 + random.nextInt(3)));
            }
            if (random.nextFloat() < 0.55F) {
                placeInRandomEmptySlot(container, random, random.nextBoolean()
                        ? new ItemStack(Items.GLASS_BOTTLE, 1 + random.nextInt(3))
                        : new ItemStack(Items.BOWL, 1 + random.nextInt(2)));
            }
            if (random.nextFloat() < 0.60F) {
                ItemStack pantryBase = switch (random.nextInt(3)) {
                    case 0 -> new ItemStack(Items.WHEAT, 2 + random.nextInt(3));
                    case 1 -> new ItemStack(Items.SUGAR, 1 + random.nextInt(2));
                    default -> new ItemStack(Items.EGG, 1 + random.nextInt(2));
                };
                placeInRandomEmptySlot(container, random, pantryBase);
            }
            if (random.nextFloat() < 0.45F) {
                placeInRandomEmptySlot(container, random, random.nextBoolean()
                        ? new ItemStack(Items.LEATHER, 1 + random.nextInt(2))
                        : new ItemStack(Items.STICK, 2 + random.nextInt(4)));
            }
            if (random.nextFloat() < 0.35F) {
                placeInRandomEmptySlot(container, random, new ItemStack(Items.IRON_NUGGET, 2 + random.nextInt(4)));
            }
            if (random.nextFloat() < 0.18F) {
                placeInRandomEmptySlot(container, random, new ItemStack(Items.EMERALD, 1));
            }
            if (!isOxxo && random.nextFloat() < 0.22F) {
                placeInRandomEmptySlot(container, random, new ItemStack(ModItem.KIT_TUNEO_MOTO, 1));
            }
        }
        container.markDirty();
    }

    private static void placeInRandomEmptySlot(LootableContainerBlockEntity container, Random random, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        int size = container.size();
        for (int attempt = 0; attempt < size; attempt++) {
            int slot = random.nextInt(size);
            if (container.getStack(slot).isEmpty()) {
                container.setStack(slot, stack);
                return;
            }
        }
        for (int slot = 0; slot < size; slot++) {
            if (container.getStack(slot).isEmpty()) {
                container.setStack(slot, stack);
                return;
            }
        }
    }

    private static void placeWallSign(
            StructureWorldAccess world,
            BlockBox chunkBox,
            int x,
            int y,
            int z,
            Direction facing,
            Block signBlock,
            DyeColor color,
            String l0,
            String l1,
            String l2,
            String l3
    ) {
        BlockPos pos = new BlockPos(x, y, z);
        if (!chunkBox.contains(pos)) {
            return;
        }
        BlockState existing = world.getBlockState(pos);
        if (existing.hasBlockEntity() && !existing.isOf(signBlock)) {
            world.getChunk(pos).removeBlockEntity(pos);
        }
        world.setBlockState(pos, signBlock.getDefaultState().with(WallSignBlock.FACING, facing), BUILD_FLAGS);
        BlockEntity rawBe = world.getChunk(pos).getBlockEntity(pos);
        if (rawBe == null) {
            rawBe = world.getBlockEntity(pos);
        }
        if (rawBe instanceof SignBlockEntity sign) {
            Text[] messages = {
                    Text.literal(l0),
                    Text.literal(l1),
                    Text.literal(l2),
                    Text.literal(l3)
            };
            SignText signText = new SignText(messages, messages, color, true);
            if (sign.getWorld() != null) {
                sign.setText(signText, true);
                sign.setWaxed(true);
                sign.markDirty();
            } else {
                NbtCompound nbt = new NbtCompound();
                nbt.putBoolean("is_waxed", true);
                SignText.CODEC.encodeStart(world.getRegistryManager().getOps(NbtOps.INSTANCE), signText)
                        .result()
                        .ifPresent(encoded -> nbt.put("front_text", encoded));
                sign.read(nbt, world.getRegistryManager());
            }
        }
    }

    private static void setDirect(StructureWorldAccess world, BlockPos pos, BlockState state) {
        Chunk chunk = world.getChunk(pos);
        if (chunk.getBlockState(pos).hasBlockEntity()) {
            chunk.removeBlockEntity(pos);
        }
        world.setBlockState(pos, state, BUILD_FLAGS);
    }

    private static void setSafe(StructureWorldAccess world, BlockBox chunkBox, int x, int y, int z, BlockState state) {
        BlockPos pos = new BlockPos(x, y, z);
        if (!chunkBox.contains(pos)) {
            return;
        }
        if (y < world.getBottomY() || y > world.getTopYInclusive()) {
            return;
        }
        Chunk chunk = world.getChunk(pos);
        BlockState existing = chunk.getBlockState(pos);
        if (existing.hasBlockEntity() && !existing.isOf(state.getBlock())) {
            chunk.removeBlockEntity(pos);
        }
        world.setBlockState(pos, state, BUILD_FLAGS);
    }
}
