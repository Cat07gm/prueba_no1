package pruebano1.modid.world;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.LadderBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.enums.SlabType;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.raid.RaiderEntity;
import net.minecraft.loot.LootTables;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.structure.StructureContext;
import net.minecraft.structure.StructurePiece;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;

/**
 * Pieza 31x31 de la Base Militar Mazi (reemplaza las torres de saqueadores).
 * Construida exclusivamente con bloques arquitectónicos sin minerales ni ventaja para el jugador,
 * garantizando al menos un Mazi Inmortal (Evoker) en el búnker de mando junto con Mazisdores y Mazis.
 */
public class MaziMilitaryBasePiece extends StructurePiece {

    private static final int RADIUS = 15;
    private static final int BUILD_FLAGS = Block.NOTIFY_LISTENERS | Block.SKIP_DROPS;

    private final int centerX;
    private final int baseY;
    private final int centerZ;
    private int spawnedMask = 0;

    public MaziMilitaryBasePiece(int centerX, int baseY, int centerZ) {
        super(
                ModStructures.MAZI_MILITARY_BASE_PIECE,
                0,
                new BlockBox(
                        centerX - 16,
                        baseY - 6,
                        centerZ - 16,
                        centerX + 16,
                        baseY + 11,
                        centerZ + 16
                )
        );
        this.centerX = centerX;
        this.baseY = baseY;
        this.centerZ = centerZ;
        this.setOrientation(Direction.SOUTH);
    }

    public MaziMilitaryBasePiece(StructureContext context, NbtCompound nbt) {
        super(ModStructures.MAZI_MILITARY_BASE_PIECE, nbt);
        this.centerX = nbt.getInt("CenterX");
        this.baseY = nbt.getInt("BaseY");
        this.centerZ = nbt.getInt("CenterZ");
        this.spawnedMask = nbt.getInt("SpawnedMask");
    }

    @Override
    protected void writeNbt(StructureContext context, NbtCompound nbt) {
        nbt.putInt("CenterX", this.centerX);
        nbt.putInt("BaseY", this.baseY);
        nbt.putInt("CenterZ", this.centerZ);
        nbt.putInt("SpawnedMask", this.spawnedMask);
    }

    @Override
    public void generate(
            StructureWorldAccess world,
            StructureAccessor structureAccessor,
            ChunkGenerator chunkGenerator,
            Random random,
            BlockBox chunkBox,
            ChunkPos chunkPos,
            BlockPos pivot) {
        buildFoundationAndYard(world, chunkBox, random);
        buildPerimeterWallsAndGate(world, chunkBox);
        buildCornerBunkers(world, chunkBox);
        buildCommandBunker(world, chunkBox, random);
        buildCourtyardInstallations(world, chunkBox);
        spawnBaseGarrison(world, chunkBox, random);
    }

    private void buildFoundationAndYard(StructureWorldAccess world, BlockBox chunkBox, Random random) {
        BlockPos.Mutable pos = new BlockPos.Mutable();
        int minX = Math.max(chunkBox.getMinX(), this.centerX - RADIUS);
        int maxX = Math.min(chunkBox.getMaxX(), this.centerX + RADIUS);
        int minZ = Math.max(chunkBox.getMinZ(), this.centerZ - RADIUS);
        int maxZ = Math.min(chunkBox.getMaxZ(), this.centerZ + RADIUS);

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                // Cimiento sólido hasta terreno firme
                for (int dy = 1; dy <= 6; dy++) {
                    int y = this.baseY - dy;
                    if (y <= world.getBottomY()) {
                        break;
                    }
                    pos.set(x, y, z);
                    BlockState cur = world.getBlockState(pos);
                    if (cur.isAir() || !cur.getFluidState().isEmpty() || cur.isReplaceable() || cur.isIn(BlockTags.LEAVES)) {
                        world.setBlockState(pos, Blocks.COBBLED_DEEPSLATE.getDefaultState(), BUILD_FLAGS);
                    } else {
                        break;
                    }
                }

                // Pavimento militar del patio
                int dx = x - this.centerX;
                int dz = z - this.centerZ;
                BlockState yardBlock;
                if (Math.abs(dx) <= 2 && dz >= -1 && dz <= 14) {
                    yardBlock = ((dx + dz) & 1) == 0 ? Blocks.POLISHED_ANDESITE.getDefaultState() : Blocks.ANDESITE.getDefaultState();
                } else {
                    int h = Math.floorMod((x * 73856093) ^ (z * 19349663), 10);
                    yardBlock = h < 5 ? Blocks.ANDESITE.getDefaultState()
                            : (h < 8 ? Blocks.COBBLESTONE.getDefaultState() : Blocks.POLISHED_ANDESITE.getDefaultState());
                }
                setSafe(world, chunkBox, x, this.baseY, z, yardBlock);

                // Despejar vegetación y espacio interior
                for (int dy = 1; dy <= 10; dy++) {
                    setSafe(world, chunkBox, x, this.baseY + dy, z, Blocks.AIR.getDefaultState());
                }
            }
        }
    }

    private void buildPerimeterWallsAndGate(StructureWorldAccess world, BlockBox chunkBox) {
        BlockState wallBrick = Blocks.DEEPSLATE_BRICKS.getDefaultState();
        BlockState trimPolished = Blocks.POLISHED_DEEPSLATE.getDefaultState();
        BlockState parapetSlab = Blocks.STONE_BRICK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState parapetWall = Blocks.COBBLED_DEEPSLATE_WALL.getDefaultState();
        BlockState air = Blocks.AIR.getDefaultState();

        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                boolean onWall = Math.abs(dx) == RADIUS || Math.abs(dz) == RADIUS;
                if (!onWall) {
                    continue;
                }
                // Portón de acceso Sur en dz == RADIUS, dx in -2..2
                if (dz == RADIUS && Math.abs(dx) <= 2) {
                    continue;
                }
                int x = this.centerX + dx;
                int z = this.centerZ + dz;
                boolean pillar = (Math.abs(dx) % 5 == 0) && (Math.abs(dz) % 5 == 0);
                setSafe(world, chunkBox, x, this.baseY + 1, z, pillar ? trimPolished : wallBrick);
                setSafe(world, chunkBox, x, this.baseY + 2, z, wallBrick);
                setSafe(world, chunkBox, x, this.baseY + 3, z, pillar ? trimPolished : wallBrick);
                boolean crenel = ((dx + dz) & 1) == 0 || pillar;
                setSafe(world, chunkBox, x, this.baseY + 4, z, crenel ? parapetWall : parapetSlab);
            }
        }

        // Pilares y arco de control del portón Sur (dz == 15)
        for (int dy = 1; dy <= 4; dy++) {
            BlockState stripe = (dy & 1) == 1 ? Blocks.BLACK_CONCRETE.getDefaultState() : Blocks.YELLOW_TERRACOTTA.getDefaultState();
            setSafe(world, chunkBox, this.centerX - 3, this.baseY + dy, this.centerZ + RADIUS, stripe);
            setSafe(world, chunkBox, this.centerX + 3, this.baseY + dy, this.centerZ + RADIUS, stripe);
        }
        for (int dx = -3; dx <= 3; dx++) {
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 5, this.centerZ + RADIUS,
                    Math.abs(dx) == 3 ? Blocks.POLISHED_DEEPSLATE.getDefaultState() : Blocks.DEEPSLATE_BRICKS.getDefaultState());
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 6, this.centerZ + RADIUS, parapetSlab);
        }
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 4, this.centerZ + RADIUS, air);
        setSafe(world, chunkBox, this.centerX + 2, this.baseY + 4, this.centerZ + RADIUS, air);

        // Antorchas en pilares del portón
        setSafe(world, chunkBox, this.centerX - 3, this.baseY + 4, this.centerZ + RADIUS - 1, Blocks.TORCH.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 3, this.baseY + 4, this.centerZ + RADIUS - 1, Blocks.TORCH.getDefaultState());

        // Sacos de arena defensivos frente al acceso interior
        for (int sx : new int[] { -5, -4, 4, 5 }) {
            setSafe(world, chunkBox, this.centerX + sx, this.baseY + 1, this.centerZ + 12, Blocks.PACKED_MUD.getDefaultState());
        }
    }

    private void buildCornerBunkers(StructureWorldAccess world, BlockBox chunkBox) {
        int[][] corners = {
                { -15, -15, 1, 1 },
                { 11, -15, -1, 1 },
                { -15, 11, 1, -1 },
                { 11, 11, -1, -1 }
        };
        BlockState darkBrick = Blocks.DEEPSLATE_BRICKS.getDefaultState();
        BlockState grayWall = Blocks.GRAY_CONCRETE.getDefaultState();
        BlockState topSlab = Blocks.DEEPSLATE_BRICK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState slitSlab = Blocks.DEEPSLATE_BRICK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.TOP);

        for (int[] c : corners) {
            int ox = this.centerX + c[0];
            int oz = this.centerZ + c[1];
            int doorSideX = c[2] > 0 ? 4 : 0;
            int doorSideZ = c[3] > 0 ? 4 : 0;

            for (int lx = 0; lx < 5; lx++) {
                for (int lz = 0; lz < 5; lz++) {
                    boolean edge = lx == 0 || lx == 4 || lz == 0 || lz == 4;
                    int wx = ox + lx;
                    int wz = oz + lz;
                    if (edge) {
                        boolean isDoor = (lx == doorSideX && lz == 2) || (lz == doorSideZ && lx == 2);
                        boolean isCornerPillar = (lx == 0 || lx == 4) && (lz == 0 || lz == 4);
                        setSafe(world, chunkBox, wx, this.baseY + 1, wz, isDoor ? Blocks.AIR.getDefaultState() : darkBrick);
                        setSafe(world, chunkBox, wx, this.baseY + 2, wz,
                                isDoor ? Blocks.AIR.getDefaultState()
                                        : (isCornerPillar ? grayWall : slitSlab));
                        setSafe(world, chunkBox, wx, this.baseY + 3, wz, grayWall);
                    }
                    setSafe(world, chunkBox, wx, this.baseY + 4, wz, edge ? darkBrick : topSlab);
                }
            }
            setSafe(world, chunkBox, ox + 2, this.baseY + 1, oz + 2, Blocks.TORCH.getDefaultState());
        }
    }

    private void buildCommandBunker(StructureWorldAccess world, BlockBox chunkBox, Random random) {
        int bx0 = this.centerX - 9;
        int bx1 = this.centerX + 9;
        int bz0 = this.centerZ - 13;
        int bz1 = this.centerZ - 2;

        BlockState concrete = Blocks.GRAY_CONCRETE.getDefaultState();
        BlockState darkTrim = Blocks.POLISHED_DEEPSLATE.getDefaultState();
        BlockState tiles = Blocks.DEEPSLATE_TILES.getDefaultState();
        BlockState redAccent = Blocks.RED_TERRACOTTA.getDefaultState();
        BlockState blackAccent = Blocks.BLACK_TERRACOTTA.getDefaultState();
        BlockState roofWall = Blocks.DEEPSLATE_BRICK_WALL.getDefaultState();

        for (int x = bx0; x <= bx1; x++) {
            for (int z = bz0; z <= bz1; z++) {
                boolean border = x == bx0 || x == bx1 || z == bz0 || z == bz1;
                boolean doorOpening = z == bz1 && Math.abs(x - this.centerX) <= 1;

                // Suelo interior de pizarra pulida
                setSafe(world, chunkBox, x, this.baseY, z,
                        border ? darkTrim : Blocks.POLISHED_DEEPSLATE.getDefaultState());

                if (border) {
                    boolean corner = (x == bx0 || x == bx1) && (z == bz0 || z == bz1);
                    boolean window = !doorOpening && !corner
                            && ((z == bz1 && Math.abs(x - this.centerX) >= 4 && Math.abs(x - this.centerX) <= 6)
                            || ((x == bx0 || x == bx1) && z >= bz0 + 3 && z <= bz1 - 3 && ((z & 1) == 0)));
                    for (int dy = 1; dy <= 4; dy++) {
                        BlockState st;
                        if (doorOpening && dy <= 3) {
                            st = Blocks.AIR.getDefaultState();
                        } else if (dy == 2 && window) {
                            st = Blocks.DEEPSLATE_BRICK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.TOP);
                        } else if (dy == 4) {
                            st = ((x + z) & 1) == 0 ? blackAccent : darkTrim;
                        } else if (corner) {
                            st = darkTrim;
                        } else {
                            st = concrete;
                        }
                        setSafe(world, chunkBox, x, this.baseY + dy, z, st);
                    }
                }

                // Techo del búnker en baseY + 5 y parapeto en baseY + 6
                boolean ladderHole = (x == this.centerX + 7 && z == bz0 + 2);
                setSafe(world, chunkBox, x, this.baseY + 5, z,
                        ladderHole ? Blocks.AIR.getDefaultState() : (border ? darkTrim : tiles));
                if (border) {
                    boolean crenel = ((x + z) & 1) == 0;
                    setSafe(world, chunkBox, x, this.baseY + 6, z,
                            crenel ? roofWall : Blocks.DEEPSLATE_BRICK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM));
                }
            }
        }

        // Banderas/franjas rojas junto a la puerta del búnker
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 2, bz1, redAccent);
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 3, bz1, blackAccent);
        setSafe(world, chunkBox, this.centerX + 2, this.baseY + 2, bz1, redAccent);
        setSafe(world, chunkBox, this.centerX + 2, this.baseY + 3, bz1, blackAccent);

        // Escalera de mano al techo en la esquina interior Este
        BlockState ladderState = Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.WEST);
        for (int dy = 1; dy <= 5; dy++) {
            setSafe(world, chunkBox, this.centerX + 7, this.baseY + dy, bz0 + 2, ladderState);
        }

        // Antena de comunicaciones en el techo del búnker
        for (int dy = 6; dy <= 9; dy++) {
            setSafe(world, chunkBox, this.centerX - 7, this.baseY + dy, bz0 + 2,
                    dy < 8 ? Blocks.COBBLED_DEEPSLATE_WALL.getDefaultState() : Blocks.DARK_OAK_FENCE.getDefaultState());
        }
        setSafe(world, chunkBox, this.centerX - 6, this.baseY + 8, bz0 + 2, Blocks.DARK_OAK_FENCE.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 8, this.baseY + 8, bz0 + 2, Blocks.DARK_OAK_FENCE.getDefaultState());

        // Sala de guerra interior: alfombra militar, mesa táctica, cajas y cofre de suministros
        for (int z = bz0 + 3; z <= bz1 - 1; z++) {
            setSafe(world, chunkBox, this.centerX, this.baseY + 1, z, Blocks.RED_CARPET.getDefaultState());
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -8; dz <= -7; dz++) {
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 1, this.centerZ + dz, Blocks.POLISHED_ANDESITE.getDefaultState());
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 2, this.centerZ + dz, Blocks.GREEN_CARPET.getDefaultState());
            }
        }
        // Cajas militares de madera
        setSafe(world, chunkBox, this.centerX - 7, this.baseY + 1, bz0 + 1, Blocks.SPRUCE_PLANKS.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 6, this.baseY + 1, bz0 + 1, Blocks.SPRUCE_PLANKS.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 7, this.baseY + 2, bz0 + 1, Blocks.SPRUCE_PLANKS.getDefaultState());

        // Cofre de suministros en el búnker (loot table del outpost vanilla)
        BlockPos chestPos = new BlockPos(this.centerX + 5, this.baseY + 1, bz0 + 1);
        if (chunkBox.contains(chestPos)) {
            world.setBlockState(chestPos, Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, Direction.SOUTH), BUILD_FLAGS);
            if (world.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
                chest.setLootTable(LootTables.PILLAGER_OUTPOST_CHEST, world.getSeed() ^ chestPos.asLong());
            }
        }

        // Iluminación interior y de techo
        setSafe(world, chunkBox, this.centerX - 5, this.baseY + 1, bz0 + 5, Blocks.TORCH.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 5, this.baseY + 1, bz0 + 5, Blocks.TORCH.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 6, bz1 - 2, Blocks.TORCH.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 2, this.baseY + 6, bz1 - 2, Blocks.TORCH.getDefaultState());
    }

    private void buildCourtyardInstallations(StructureWorldAccess world, BlockBox chunkBox) {
        // Tienda de campaña militar oscura al Oeste del patio (dx in -11..-6, dz in 1..6)
        BlockState fence = Blocks.DARK_OAK_FENCE.getDefaultState();
        BlockState grayWool = Blocks.GRAY_WOOL.getDefaultState();
        BlockState blackWool = Blocks.BLACK_WOOL.getDefaultState();
        for (int dx : new int[] { -11, -6 }) {
            for (int dz : new int[] { 1, 6 }) {
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 1, this.centerZ + dz, fence);
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 2, this.centerZ + dz, fence);
            }
        }
        for (int dx = -11; dx <= -6; dx++) {
            for (int dz = 1; dz <= 6; dz++) {
                boolean peak = dx == -9 || dx == -8;
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + (peak ? 4 : 3), this.centerZ + dz,
                        ((dx + dz) & 1) == 0 ? grayWool : blackWool);
            }
        }
        setSafe(world, chunkBox, this.centerX - 9, this.baseY + 1, this.centerZ + 3, Blocks.TORCH.getDefaultState());

        // Campo de tiro y celda de detención con muros de pizarra al Este (sin hierro)
        for (int zOff : new int[] { 2, 5 }) {
            setSafe(world, chunkBox, this.centerX + 9, this.baseY + 1, this.centerZ + zOff, Blocks.HAY_BLOCK.getDefaultState());
            setSafe(world, chunkBox, this.centerX + 9, this.baseY + 2, this.centerZ + zOff, Blocks.CARVED_PUMPKIN.getDefaultState());
        }
        for (int dx = 6; dx <= 10; dx++) {
            for (int dz = 7; dz <= 10; dz++) {
                boolean border = dx == 6 || dx == 10 || dz == 7 || dz == 10;
                if (border && !(dx == 8 && dz == 7)) {
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 1, this.centerZ + dz, Blocks.DEEPSLATE_BRICK_WALL.getDefaultState());
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 2, this.centerZ + dz, Blocks.DEEPSLATE_BRICK_WALL.getDefaultState());
                }
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 3, this.centerZ + dz,
                        Blocks.DEEPSLATE_BRICK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM));
            }
        }
    }

    private void spawnBaseGarrison(StructureWorldAccess world, BlockBox chunkBox, Random random) {
        // Bit 0: Mazi Inmortal garantizado en el búnker de mando
        trySpawn(world, chunkBox, 0, EntityType.EVOKER, this.centerX, this.baseY + 1, this.centerZ - 9, false);
        // Bit 1: 35% de probabilidad de segundo Mazi Inmortal
        if (random.nextFloat() < 0.35F) {
            trySpawn(world, chunkBox, 1, EntityType.EVOKER, this.centerX - 4, this.baseY + 1, this.centerZ - 9, false);
        } else {
            this.spawnedMask |= (1 << 1);
        }
        // Bits 2-3: 2 Mazisdores custodiando el acceso y el salón de mando
        trySpawn(world, chunkBox, 2, EntityType.VINDICATOR, this.centerX - 3, this.baseY + 1, this.centerZ - 4, false);
        trySpawn(world, chunkBox, 3, EntityType.VINDICATOR, this.centerX + 3, this.baseY + 1, this.centerZ - 4, false);
        // Bit 4: Capitán Mazi en la azotea del búnker
        trySpawn(world, chunkBox, 4, EntityType.PILLAGER, this.centerX, this.baseY + 6, this.centerZ - 6, true);
        // Bits 5-6: 2 Mazis patrullando el patio militar
        trySpawn(world, chunkBox, 5, EntityType.PILLAGER, this.centerX - 5, this.baseY + 1, this.centerZ + 4, false);
        trySpawn(world, chunkBox, 6, EntityType.PILLAGER, this.centerX + 5, this.baseY + 1, this.centerZ + 4, false);
    }

    private void trySpawn(
            StructureWorldAccess world,
            BlockBox chunkBox,
            int bitIndex,
            EntityType<? extends MobEntity> type,
            int x, int y, int z,
            boolean captain) {
        int bit = 1 << bitIndex;
        if ((this.spawnedMask & bit) != 0) {
            return;
        }
        BlockPos pos = new BlockPos(x, y, z);
        if (!chunkBox.contains(pos)) {
            return;
        }
        MobEntity mob = type.create(world.toServerWorld(), SpawnReason.STRUCTURE);
        if (mob == null) {
            this.spawnedMask |= bit;
            return;
        }
        mob.setPersistent();
        mob.refreshPositionAndAngles(x + 0.5D, y, z + 0.5D, 0.0F, 0.0F);
        if (captain && mob instanceof RaiderEntity raider) {
            raider.setPatrolLeader(true);
        }
        mob.initialize(world, world.getLocalDifficulty(pos), SpawnReason.STRUCTURE, null);
        world.spawnEntityAndPassengers(mob);
        this.spawnedMask |= bit;
    }

    private static void setSafe(StructureWorldAccess world, BlockBox chunkBox, int x, int y, int z, BlockState state) {
        if (y <= world.getBottomY() || y >= world.getTopYInclusive()) {
            return;
        }
        BlockPos pos = new BlockPos(x, y, z);
        if (chunkBox.contains(pos)) {
            world.setBlockState(pos, state, BUILD_FLAGS);
        }
    }
}
