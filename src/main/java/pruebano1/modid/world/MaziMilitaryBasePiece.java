package pruebano1.modid.world;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.LadderBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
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
import pruebano1.modid.ModBlocks;

/** Generación y estructura del mundo. */
public class MaziMilitaryBasePiece extends StructurePiece {

    private static final int RADIUS = 15;
    private static final int BUILD_FLAGS = Block.NOTIFY_LISTENERS | Block.SKIP_DROPS;

    private final int centerX;
    private final int baseY;
    private final int centerZ;
    private final int variant;
    private int spawnedMask = 0;

    public MaziMilitaryBasePiece(int centerX, int baseY, int centerZ) {
        this(centerX, baseY, centerZ, 0);
    }

    public MaziMilitaryBasePiece(int centerX, int baseY, int centerZ, int variant) {
        super(
                ModStructures.MAZI_MILITARY_BASE_PIECE,
                0,
                new BlockBox(
                        centerX - 17,
                        baseY - 7,
                        centerZ - 17,
                        centerX + 17,
                        baseY + 19,
                        centerZ + 17
                )
        );
        this.centerX = centerX;
        this.baseY = baseY;
        this.centerZ = centerZ;
        this.variant = Math.max(0, Math.min(3, variant));
        this.setOrientation(Direction.SOUTH);
    }

    public MaziMilitaryBasePiece(StructureContext context, NbtCompound nbt) {
        super(ModStructures.MAZI_MILITARY_BASE_PIECE, nbt);
        this.centerX = nbt.getInt("CenterX");
        this.baseY = nbt.getInt("BaseY");
        this.centerZ = nbt.getInt("CenterZ");
        this.variant = Math.max(0, Math.min(3, nbt.getInt("Variant")));
        this.spawnedMask = nbt.getInt("SpawnedMask");
    }

    @Override
    protected void writeNbt(StructureContext context, NbtCompound nbt) {
        nbt.putInt("CenterX", this.centerX);
        nbt.putInt("BaseY", this.baseY);
        nbt.putInt("CenterZ", this.centerZ);
        nbt.putInt("Variant", this.variant);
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
        switch (this.variant) {
            case 1 -> generateWatchtowerVariant(world, chunkBox, random);
            case 2 -> generateBarracksVariant(world, chunkBox, random);
            case 3 -> generateDepotVariant(world, chunkBox, random);
            default -> generateClassicVariant(world, chunkBox, random);
        }
    }

    private void generateClassicVariant(StructureWorldAccess world, BlockBox chunkBox, Random random) {
        buildFoundationAndClear(world, chunkBox, RADIUS, RADIUS, 12);
        buildPerimeterWallsAndGate(world, chunkBox, RADIUS, RADIUS, true);
        buildCornerBunkers(world, chunkBox);
        buildCommandBunker(world, chunkBox);
        buildCourtyardInstallations(world, chunkBox);
        spawnClassicGarrison(world, chunkBox, random);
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

    private void buildCommandBunker(StructureWorldAccess world, BlockBox chunkBox) {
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

                setSafe(world, chunkBox, x, this.baseY, z, darkTrim);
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

        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 2, bz1, redAccent);
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 3, bz1, blackAccent);
        setSafe(world, chunkBox, this.centerX + 2, this.baseY + 2, bz1, redAccent);
        setSafe(world, chunkBox, this.centerX + 2, this.baseY + 3, bz1, blackAccent);

        BlockState ladderState = Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.WEST);
        for (int dy = 1; dy <= 5; dy++) {
            setSafe(world, chunkBox, this.centerX + 7, this.baseY + dy, bz0 + 2, ladderState);
        }

        for (int dy = 6; dy <= 9; dy++) {
            setSafe(world, chunkBox, this.centerX - 7, this.baseY + dy, bz0 + 2,
                    dy < 8 ? Blocks.COBBLED_DEEPSLATE_WALL.getDefaultState() : Blocks.DARK_OAK_FENCE.getDefaultState());
        }
        setSafe(world, chunkBox, this.centerX - 6, this.baseY + 8, bz0 + 2, Blocks.DARK_OAK_FENCE.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 8, this.baseY + 8, bz0 + 2, Blocks.DARK_OAK_FENCE.getDefaultState());

        for (int z = bz0 + 3; z <= bz1 - 1; z++) {
            setSafe(world, chunkBox, this.centerX, this.baseY + 1, z, Blocks.RED_CARPET.getDefaultState());
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -8; dz <= -7; dz++) {
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 1, this.centerZ + dz, Blocks.POLISHED_ANDESITE.getDefaultState());
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 2, this.centerZ + dz, Blocks.GREEN_CARPET.getDefaultState());
            }
        }
        setSafe(world, chunkBox, this.centerX - 7, this.baseY + 1, bz0 + 1, Blocks.SPRUCE_PLANKS.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 6, this.baseY + 1, bz0 + 1, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 7, this.baseY + 2, bz0 + 1, ModBlocks.MERCANCIA.getDefaultState());

        placeOutpostChest(world, chunkBox, this.centerX + 5, this.baseY + 1, bz0 + 1, Direction.SOUTH);

        setSafe(world, chunkBox, this.centerX - 5, this.baseY + 1, bz0 + 5, Blocks.TORCH.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 5, this.baseY + 1, bz0 + 5, Blocks.TORCH.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 6, bz1 - 2, Blocks.TORCH.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 2, this.baseY + 6, bz1 - 2, Blocks.TORCH.getDefaultState());
    }

    private void buildCourtyardInstallations(StructureWorldAccess world, BlockBox chunkBox) {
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
        setSafe(world, chunkBox, this.centerX - 9, this.baseY + 1, this.centerZ + 4, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 8, this.baseY + 1, this.centerZ + 4, ModBlocks.MERCANCIA.getDefaultState());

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

    private void spawnClassicGarrison(StructureWorldAccess world, BlockBox chunkBox, Random random) {
        trySpawn(world, chunkBox, 0, EntityType.EVOKER, this.centerX, this.baseY + 1, this.centerZ - 9, false);
        if (random.nextFloat() < 0.35F) {
            trySpawn(world, chunkBox, 1, EntityType.EVOKER, this.centerX - 4, this.baseY + 1, this.centerZ - 9, false);
        } else {
            this.spawnedMask |= (1 << 1);
        }
        trySpawn(world, chunkBox, 2, EntityType.VINDICATOR, this.centerX - 3, this.baseY + 1, this.centerZ - 4, false);
        trySpawn(world, chunkBox, 3, EntityType.VINDICATOR, this.centerX + 3, this.baseY + 1, this.centerZ - 4, false);
        trySpawn(world, chunkBox, 4, EntityType.PILLAGER, this.centerX, this.baseY + 6, this.centerZ - 6, true);
        trySpawn(world, chunkBox, 5, EntityType.PILLAGER, this.centerX - 5, this.baseY + 1, this.centerZ + 4, false);
        trySpawn(world, chunkBox, 6, EntityType.PILLAGER, this.centerX + 5, this.baseY + 1, this.centerZ + 4, false);
    }

    private void generateWatchtowerVariant(StructureWorldAccess world, BlockBox chunkBox, Random random) {
        int rad = 13;
        buildFoundationAndClear(world, chunkBox, rad, rad, 18);
        buildPerimeterWallsAndGate(world, chunkBox, rad, rad, true);

        // Camino de acceso central y barreras de control
        for (int dz = -rad + 2; dz <= rad - 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                setSafe(world, chunkBox, this.centerX + dx, this.baseY, this.centerZ + dz, Blocks.POLISHED_DEEPSLATE.getDefaultState());
            }
        }
        for (int sx : new int[] { -4, -3, 3, 4 }) {
            setSafe(world, chunkBox, this.centerX + sx, this.baseY + 1, this.centerZ + 9, Blocks.PACKED_MUD.getDefaultState());
        }

        // Torre central blindada (dx -3..3, dz -3..3, altura +15)
        BlockState tiles = Blocks.DEEPSLATE_TILES.getDefaultState();
        BlockState darkBrick = Blocks.DEEPSLATE_BRICKS.getDefaultState();
        BlockState concrete = Blocks.GRAY_CONCRETE.getDefaultState();
        BlockState pillar = Blocks.POLISHED_DEEPSLATE.getDefaultState();
        BlockState redAcc = Blocks.RED_TERRACOTTA.getDefaultState();
        BlockState blackAcc = Blocks.BLACK_TERRACOTTA.getDefaultState();

        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                boolean border = Math.abs(dx) == 3 || Math.abs(dz) == 3;
                boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
                boolean entrance = (dz == 3 || dz == -3) && dx == 0;
                int x = this.centerX + dx;
                int z = this.centerZ + dz;

                setSafe(world, chunkBox, x, this.baseY, z, darkBrick);
                for (int dy = 1; dy <= 14; dy++) {
                    boolean floorSlab = (dy == 5 || dy == 10);
                    boolean ladderHole = (dx == 2 && dz == -2 && dy >= 1 && dy <= 15);
                    if (floorSlab && !ladderHole) {
                        setSafe(world, chunkBox, x, this.baseY + dy, z, border ? pillar : tiles);
                    } else if (border) {
                        boolean slit = !corner && (dy == 3 || dy == 8 || dy == 12) && (dx == 0 || dz == 0);
                        BlockState wallSt;
                        if (dy <= 3 && entrance) {
                            wallSt = Blocks.AIR.getDefaultState();
                        } else if (corner) {
                            wallSt = pillar;
                        } else if (dy == 9 || dy == 13) {
                            wallSt = ((dx + dz) & 1) == 0 ? redAcc : blackAcc;
                        } else if (slit) {
                            wallSt = Blocks.DEEPSLATE_BRICK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.TOP);
                        } else {
                            wallSt = dy > 9 ? darkBrick : concrete;
                        }
                        setSafe(world, chunkBox, x, this.baseY + dy, z, wallSt);
                    }
                }
            }
        }

        // Plataforma superior en y+15 y parapetos almenados en y+16
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                int x = this.centerX + dx;
                int z = this.centerZ + dz;
                boolean ladderHole = (dx == 2 && dz == -2);
                setSafe(world, chunkBox, x, this.baseY + 15, z, ladderHole ? Blocks.AIR.getDefaultState() : tiles);
                if (Math.abs(dx) == 4 || Math.abs(dz) == 4) {
                    boolean crenel = ((dx + dz) & 1) == 0;
                    setSafe(world, chunkBox, x, this.baseY + 16, z,
                            crenel ? Blocks.DEEPSLATE_BRICK_WALL.getDefaultState()
                                    : Blocks.DEEPSLATE_BRICK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM));
                }
            }
        }

        // Escalera interior hasta la cima
        BlockState ladder = Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.SOUTH);
        for (int dy = 1; dy <= 15; dy++) {
            setSafe(world, chunkBox, this.centerX + 2, this.baseY + dy, this.centerZ - 2, ladder);
        }
        // Mástil/antena en esquina NO de la torre
        for (int dy = 16; dy <= 18; dy++) {
            setSafe(world, chunkBox, this.centerX - 3, this.baseY + dy, this.centerZ - 3, Blocks.DARK_OAK_FENCE.getDefaultState());
        }
        setSafe(world, chunkBox, this.centerX - 3, this.baseY + 18, this.centerZ - 2, Blocks.RED_WOOL.getDefaultState());
        setSafe(world, chunkBox, this.centerX, this.baseY + 16, this.centerZ, Blocks.TORCH.getDefaultState());
        setSafe(world, chunkBox, this.centerX, this.baseY + 6, this.centerZ, Blocks.TORCH.getDefaultState());
        setSafe(world, chunkBox, this.centerX, this.baseY + 11, this.centerZ, Blocks.TORCH.getDefaultState());

        // Caseta Este con alijo de Mercancía (dx 6..11, dz -5..3)
        for (int dx = 6; dx <= 11; dx++) {
            for (int dz = -5; dz <= 3; dz++) {
                boolean border = dx == 6 || dx == 11 || dz == -5 || dz == 3;
                boolean door = dx == 6 && dz == -1;
                setSafe(world, chunkBox, this.centerX + dx, this.baseY, this.centerZ + dz, pillar);
                if (border && !door) {
                    for (int dy = 1; dy <= 3; dy++) {
                        setSafe(world, chunkBox, this.centerX + dx, this.baseY + dy, this.centerZ + dz,
                                dy == 2 && (dz == -3 || dz == 1) ? Blocks.IRON_BARS.getDefaultState() : darkBrick);
                    }
                } else if (door) {
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 3, this.centerZ + dz, darkBrick);
                }
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 4, this.centerZ + dz, tiles);
            }
        }
        placeOutpostChest(world, chunkBox, this.centerX + 10, this.baseY + 1, this.centerZ - 4, Direction.WEST);
        setSafe(world, chunkBox, this.centerX + 8, this.baseY + 1, this.centerZ - 4, Blocks.TORCH.getDefaultState());
        // 6 bloques de Mercancía apilados en la caseta
        setSafe(world, chunkBox, this.centerX + 9, this.baseY + 1, this.centerZ + 1, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 10, this.baseY + 1, this.centerZ + 1, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 10, this.baseY + 1, this.centerZ + 2, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 9, this.baseY + 1, this.centerZ + 2, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 10, this.baseY + 2, this.centerZ + 1, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 10, this.baseY + 2, this.centerZ + 2, ModBlocks.MERCANCIA.getDefaultState());

        // Puesto de guardia Oeste
        for (int dx = -10; dx <= -7; dx++) {
            for (int dz = 2; dz <= 6; dz++) {
                boolean border = dx == -10 || dx == -7 || dz == 2 || dz == 6;
                boolean open = dx == -7 && dz == 4;
                if (border && !open) {
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 1, this.centerZ + dz, concrete);
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 2, this.centerZ + dz, darkBrick);
                }
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 3, this.centerZ + dz, tiles);
            }
        }
        setSafe(world, chunkBox, this.centerX - 9, this.baseY + 1, this.centerZ + 4, Blocks.TORCH.getDefaultState());

        // Guarnición de la Torre
        trySpawn(world, chunkBox, 0, EntityType.EVOKER, this.centerX, this.baseY + 6, this.centerZ, false);
        if (random.nextFloat() < 0.35F) {
            trySpawn(world, chunkBox, 1, EntityType.EVOKER, this.centerX, this.baseY + 11, this.centerZ, false);
        } else {
            this.spawnedMask |= (1 << 1);
        }
        trySpawn(world, chunkBox, 2, EntityType.VINDICATOR, this.centerX + 8, this.baseY + 1, this.centerZ - 1, false);
        trySpawn(world, chunkBox, 3, EntityType.VINDICATOR, this.centerX, this.baseY + 1, this.centerZ + 5, false);
        trySpawn(world, chunkBox, 4, EntityType.PILLAGER, this.centerX - 1, this.baseY + 16, this.centerZ + 1, true);
        trySpawn(world, chunkBox, 5, EntityType.PILLAGER, this.centerX - 5, this.baseY + 1, this.centerZ + 3, false);
        trySpawn(world, chunkBox, 6, EntityType.PILLAGER, this.centerX + 4, this.baseY + 1, this.centerZ - 7, false);
    }

    private void generateBarracksVariant(StructureWorldAccess world, BlockBox chunkBox, Random random) {
        int rx = 16;
        int rz = 15;
        buildFoundationAndClear(world, chunkBox, rx, rz, 12);
        buildPerimeterWallsAndGate(world, chunkBox, rx, rz, true);

        BlockState concrete = Blocks.GRAY_CONCRETE.getDefaultState();
        BlockState darkBrick = Blocks.DEEPSLATE_BRICKS.getDefaultState();
        BlockState trim = Blocks.POLISHED_DEEPSLATE.getDefaultState();
        BlockState tiles = Blocks.DEEPSLATE_TILES.getDefaultState();
        BlockState redAcc = Blocks.RED_TERRACOTTA.getDefaultState();
        BlockState blackAcc = Blocks.BLACK_TERRACOTTA.getDefaultState();

        // Ala Oeste: Dormitorio militar (dx -14..-5, dz -12..4)
        for (int dx = -14; dx <= -5; dx++) {
            for (int dz = -12; dz <= 4; dz++) {
                boolean border = dx == -14 || dx == -5 || dz == -12 || dz == 4;
                boolean door = dx == -5 && (dz == -2 || dz == -1);
                setSafe(world, chunkBox, this.centerX + dx, this.baseY, this.centerZ + dz, trim);
                if (border && !door) {
                    boolean window = (dz == 4 || dz == -12) && (dx == -11 || dx == -8);
                    for (int dy = 1; dy <= 4; dy++) {
                        BlockState st = (dy == 2 && window)
                                ? Blocks.DEEPSLATE_BRICK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.TOP)
                                : (dy == 4 ? blackAcc : concrete);
                        setSafe(world, chunkBox, this.centerX + dx, this.baseY + dy, this.centerZ + dz, st);
                    }
                } else if (door) {
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 4, this.centerZ + dz, darkBrick);
                }
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 5, this.centerZ + dz, border ? trim : tiles);
            }
        }
        // Literas y cajas en dormitorio
        for (int dz : new int[] { -10, -7, -4, 1 }) {
            setSafe(world, chunkBox, this.centerX - 13, this.baseY + 1, this.centerZ + dz, Blocks.DARK_OAK_PLANKS.getDefaultState());
            setSafe(world, chunkBox, this.centerX - 12, this.baseY + 1, this.centerZ + dz, Blocks.RED_WOOL.getDefaultState());
            setSafe(world, chunkBox, this.centerX - 11, this.baseY + 1, this.centerZ + dz, Blocks.WHITE_WOOL.getDefaultState());
        }
        placeOutpostChest(world, chunkBox, this.centerX - 13, this.baseY + 1, this.centerZ + 3, Direction.EAST);
        setSafe(world, chunkBox, this.centerX - 9, this.baseY + 1, this.centerZ - 4, Blocks.TORCH.getDefaultState());

        // Ala Este: Sala de mando y bóveda de Mercancía (dx 5..14, dz -12..4)
        for (int dx = 5; dx <= 14; dx++) {
            for (int dz = -12; dz <= 4; dz++) {
                boolean border = dx == 5 || dx == 14 || dz == -12 || dz == 4;
                boolean innerVaultWall = (dz == -4 && dx >= 6 && dx <= 13);
                boolean door = dx == 5 && (dz == 0 || dz == 1);
                boolean vaultDoor = innerVaultWall && (dx == 8 || dx == 9);
                setSafe(world, chunkBox, this.centerX + dx, this.baseY, this.centerZ + dz, trim);
                if (border && !door) {
                    for (int dy = 1; dy <= 4; dy++) {
                        BlockState st = dy == 4 ? ((dx + dz) % 2 == 0 ? redAcc : blackAcc) : darkBrick;
                        setSafe(world, chunkBox, this.centerX + dx, this.baseY + dy, this.centerZ + dz, st);
                    }
                } else if (door) {
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 4, this.centerZ + dz, darkBrick);
                } else if (innerVaultWall && !vaultDoor) {
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 1, this.centerZ + dz, darkBrick);
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 2, this.centerZ + dz, Blocks.DEEPSLATE_BRICK_WALL.getDefaultState());
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 3, this.centerZ + dz, darkBrick);
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 4, this.centerZ + dz, darkBrick);
                }
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 5, this.centerZ + dz, border ? trim : tiles);
            }
        }
        // Escalera al techo de East wing + parapet
        for (int dx = 5; dx <= 14; dx++) {
            for (int dz = -12; dz <= 4; dz++) {
                if (dx == 5 || dx == 14 || dz == -12 || dz == 4) {
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 6, this.centerZ + dz,
                            ((dx + dz) & 1) == 0 ? Blocks.DEEPSLATE_BRICK_WALL.getDefaultState()
                                    : Blocks.DEEPSLATE_BRICK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM));
                }
            }
        }
        BlockState eastLadder = Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.EAST);
        for (int dy = 1; dy <= 5; dy++) {
            setSafe(world, chunkBox, this.centerX + 6, this.baseY + dy, this.centerZ + 3, eastLadder);
            if (dy == 5) {
                setSafe(world, chunkBox, this.centerX + 6, this.baseY + dy, this.centerZ + 3, Blocks.AIR.getDefaultState());
            }
        }
        setSafe(world, chunkBox, this.centerX + 6, this.baseY + 5, this.centerZ + 3, Blocks.AIR.getDefaultState());
        for (int dy = 1; dy <= 4; dy++) {
            setSafe(world, chunkBox, this.centerX + 6, this.baseY + dy, this.centerZ + 3, eastLadder);
        }

        // Configuración de botín
        placeOutpostChest(world, chunkBox, this.centerX + 13, this.baseY + 1, this.centerZ - 11, Direction.WEST);
        setSafe(world, chunkBox, this.centerX + 12, this.baseY + 1, this.centerZ - 11, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 11, this.baseY + 1, this.centerZ - 11, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 12, this.baseY + 2, this.centerZ - 11, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 13, this.baseY + 1, this.centerZ - 9, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 13, this.baseY + 1, this.centerZ - 8, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 13, this.baseY + 2, this.centerZ - 9, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 6, this.baseY + 1, this.centerZ - 11, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 9, this.baseY + 1, this.centerZ - 8, Blocks.TORCH.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 9, this.baseY + 1, this.centerZ + 1, Blocks.TORCH.getDefaultState());

        // Patio central: alfombra táctica / blancos
        for (int dz = -6; dz <= 6; dz++) {
            setSafe(world, chunkBox, this.centerX, this.baseY, this.centerZ + dz, redAcc);
        }
        setSafe(world, chunkBox, this.centerX, this.baseY + 1, this.centerZ - 10, Blocks.HAY_BLOCK.getDefaultState());
        setSafe(world, chunkBox, this.centerX, this.baseY + 2, this.centerZ - 10, Blocks.CARVED_PUMPKIN.getDefaultState());

        // Guarnición del Cuartel
        trySpawn(world, chunkBox, 0, EntityType.EVOKER, this.centerX + 9, this.baseY + 1, this.centerZ - 1, false);
        if (random.nextFloat() < 0.35F) {
            trySpawn(world, chunkBox, 1, EntityType.EVOKER, this.centerX - 9, this.baseY + 1, this.centerZ - 3, false);
        } else {
            this.spawnedMask |= (1 << 1);
        }
        trySpawn(world, chunkBox, 2, EntityType.VINDICATOR, this.centerX + 9, this.baseY + 1, this.centerZ - 7, false);
        trySpawn(world, chunkBox, 3, EntityType.VINDICATOR, this.centerX - 8, this.baseY + 1, this.centerZ + 1, false);
        trySpawn(world, chunkBox, 4, EntityType.PILLAGER, this.centerX + 9, this.baseY + 6, this.centerZ - 4, true);
        trySpawn(world, chunkBox, 5, EntityType.PILLAGER, this.centerX - 2, this.baseY + 1, this.centerZ + 8, false);
        trySpawn(world, chunkBox, 6, EntityType.PILLAGER, this.centerX + 2, this.baseY + 1, this.centerZ + 8, false);
    }

    private void generateDepotVariant(StructureWorldAccess world, BlockBox chunkBox, Random random) {
        buildFoundationAndClear(world, chunkBox, RADIUS, RADIUS, 12);
        buildPerimeterWallsAndGate(world, chunkBox, RADIUS, RADIUS, true);

        BlockState concrete = Blocks.GRAY_CONCRETE.getDefaultState();
        BlockState darkBrick = Blocks.DEEPSLATE_BRICKS.getDefaultState();
        BlockState trim = Blocks.POLISHED_DEEPSLATE.getDefaultState();
        BlockState tiles = Blocks.DEEPSLATE_TILES.getDefaultState();
        BlockState spruce = Blocks.SPRUCE_PLANKS.getDefaultState();

        // Camión militar de transporte en el patio Oeste (dx -12..-5, dz 4..10)
        // Llantas negras
        for (int tx : new int[] { -11, -7 }) {
            for (int tz : new int[] { 4, 8 }) {
                setSafe(world, chunkBox, this.centerX + tx, this.baseY + 1, this.centerZ + tz, Blocks.BLACK_CONCRETE.getDefaultState());
            }
        }
        // Chasis y plataforma trasera cargada con Mercancía
        for (int tx = -12; tx <= -6; tx++) {
            for (int tz = 5; tz <= 7; tz++) {
                setSafe(world, chunkBox, this.centerX + tx, this.baseY + 2, this.centerZ + tz, Blocks.GREEN_TERRACOTTA.getDefaultState());
                if (tx <= -10) {
                    // Cabina delantera del camión
                    setSafe(world, chunkBox, this.centerX + tx, this.baseY + 3, this.centerZ + tz,
                            tz == 6 && tx == -12 ? Blocks.BLACK_STAINED_GLASS.getDefaultState() : Blocks.GREEN_TERRACOTTA.getDefaultState());
                    setSafe(world, chunkBox, this.centerX + tx, this.baseY + 4, this.centerZ + tz, Blocks.GREEN_TERRACOTTA.getDefaultState());
                } else if (tz == 5 || tz == 7) {
                    setSafe(world, chunkBox, this.centerX + tx, this.baseY + 3, this.centerZ + tz, Blocks.DARK_OAK_FENCE.getDefaultState());
                }
            }
        }
        // 3 bloques de Mercancía cargados en la caja del camión
        setSafe(world, chunkBox, this.centerX - 8, this.baseY + 3, this.centerZ + 6, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 7, this.baseY + 3, this.centerZ + 6, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 7, this.baseY + 4, this.centerZ + 6, ModBlocks.MERCANCIA.getDefaultState());

        // Sección auxiliar
        for (int dx = 3; dx <= 13; dx++) {
            for (int dz = -12; dz <= 0; dz++) {
                boolean border = dx == 3 || dx == 13 || dz == -12 || dz == 0;
                boolean door = dz == 0 && (dx == 7 || dx == 8);
                setSafe(world, chunkBox, this.centerX + dx, this.baseY, this.centerZ + dz, tiles);
                if (border && !door) {
                    for (int dy = 1; dy <= 4; dy++) {
                        setSafe(world, chunkBox, this.centerX + dx, this.baseY + dy, this.centerZ + dz,
                                dy == 4 ? trim : darkBrick);
                    }
                } else if (door) {
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 4, this.centerZ + dz, trim);
                }
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 5, this.centerZ + dz,
                        border ? trim : Blocks.DEEPSLATE_BRICK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM));
            }
        }
        setSafe(world, chunkBox, this.centerX + 11, this.baseY + 1, this.centerZ - 2, spruce);
        setSafe(world, chunkBox, this.centerX + 12, this.baseY + 1, this.centerZ - 2, ModBlocks.MERCANCIA.getDefaultState());
        placeOutpostChest(world, chunkBox, this.centerX + 12, this.baseY + 1, this.centerZ - 11, Direction.WEST);
        setSafe(world, chunkBox, this.centerX + 5, this.baseY + 1, this.centerZ - 2, Blocks.TORCH.getDefaultState());

        for (int dx = 4; dx <= 12; dx++) {
            for (int dz = -11; dz <= -1; dz++) {
                boolean wall = dx == 4 || dx == 12 || dz == -11 || dz == -1;
                setSafe(world, chunkBox, this.centerX + dx, this.baseY - 4, this.centerZ + dz, trim);
                for (int y = this.baseY - 3; y <= this.baseY - 1; y++) {
                    setSafe(world, chunkBox, this.centerX + dx, y, this.centerZ + dz,
                            wall ? concrete : Blocks.AIR.getDefaultState());
                }
            }
        }
        // Hueco de escalera (dx 5, dz -9..-6) bajando al búnker subterráneo
        BlockState stairDown = Blocks.DEEPSLATE_BRICK_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.SOUTH);
        for (int step = 0; step < 4; step++) {
            int sz = this.centerZ - 9 + step;
            int sy = this.baseY - step;
            setSafe(world, chunkBox, this.centerX + 5, this.baseY, sz, Blocks.AIR.getDefaultState());
            setSafe(world, chunkBox, this.centerX + 5, sy, sz, stairDown);
            for (int cy = sy + 1; cy <= this.baseY + 1; cy++) {
                setSafe(world, chunkBox, this.centerX + 5, cy, sz, Blocks.AIR.getDefaultState());
            }
        }
        // Configuración de botín
        setSafe(world, chunkBox, this.centerX + 10, this.baseY - 3, this.centerZ - 10, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 11, this.baseY - 3, this.centerZ - 10, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 11, this.baseY - 3, this.centerZ - 9, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 11, this.baseY - 2, this.centerZ - 10, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 10, this.baseY - 3, this.centerZ - 2, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 11, this.baseY - 3, this.centerZ - 2, ModBlocks.MERCANCIA.getDefaultState());
        placeOutpostChest(world, chunkBox, this.centerX + 11, this.baseY - 3, this.centerZ - 5, Direction.WEST);
        setSafe(world, chunkBox, this.centerX + 8, this.baseY - 3, this.centerZ - 10, Blocks.TORCH.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 8, this.baseY - 3, this.centerZ - 2, Blocks.TORCH.getDefaultState());

        // Puesto de vigilancia NO (dx -12..-6, dz -12..-6)
        for (int dx = -12; dx <= -6; dx++) {
            for (int dz = -12; dz <= -6; dz++) {
                boolean border = dx == -12 || dx == -6 || dz == -12 || dz == -6;
                boolean open = dz == -6 && dx == -9;
                setSafe(world, chunkBox, this.centerX + dx, this.baseY, this.centerZ + dz, trim);
                if (border && !open) {
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 1, this.centerZ + dz, concrete);
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 2, this.centerZ + dz,
                            (dx == -9 || dz == -9) ? Blocks.IRON_BARS.getDefaultState() : darkBrick);
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 3, this.centerZ + dz, trim);
                }
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 4, this.centerZ + dz, tiles);
            }
        }
        setSafe(world, chunkBox, this.centerX - 9, this.baseY + 1, this.centerZ - 9, Blocks.TORCH.getDefaultState());

        // Guarnición del Depósito
        trySpawn(world, chunkBox, 0, EntityType.EVOKER, this.centerX + 8, this.baseY - 3, this.centerZ - 6, false);
        if (random.nextFloat() < 0.35F) {
            trySpawn(world, chunkBox, 1, EntityType.EVOKER, this.centerX + 8, this.baseY + 1, this.centerZ - 3, false);
        } else {
            this.spawnedMask |= (1 << 1);
        }
        trySpawn(world, chunkBox, 2, EntityType.VINDICATOR, this.centerX - 9, this.baseY + 1, this.centerZ - 9, false);
        trySpawn(world, chunkBox, 3, EntityType.VINDICATOR, this.centerX + 7, this.baseY + 1, this.centerZ + 2, false);
        trySpawn(world, chunkBox, 4, EntityType.PILLAGER, this.centerX - 9, this.baseY + 5, this.centerZ - 9, true);
        trySpawn(world, chunkBox, 5, EntityType.PILLAGER, this.centerX - 5, this.baseY + 1, this.centerZ + 5, false);
        trySpawn(world, chunkBox, 6, EntityType.PILLAGER, this.centerX + 3, this.baseY + 1, this.centerZ + 7, false);
    }

    private void buildFoundationAndClear(
            StructureWorldAccess world,
            BlockBox chunkBox,
            int rx,
            int rz,
            int clearHeight
    ) {
        BlockPos.Mutable pos = new BlockPos.Mutable();
        int minX = Math.max(chunkBox.getMinX(), this.centerX - rx);
        int maxX = Math.min(chunkBox.getMaxX(), this.centerX + rx);
        int minZ = Math.max(chunkBox.getMinZ(), this.centerZ - rz);
        int maxZ = Math.min(chunkBox.getMaxZ(), this.centerZ + rz);

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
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

                int dx = x - this.centerX;
                int dz = z - this.centerZ;
                BlockState yardBlock;
                if (Math.abs(dx) <= 2 && dz >= -1 && dz <= rz - 1) {
                    yardBlock = ((dx + dz) & 1) == 0 ? Blocks.POLISHED_ANDESITE.getDefaultState() : Blocks.ANDESITE.getDefaultState();
                } else {
                    int h = Math.floorMod((x * 73856093) ^ (z * 19349663), 10);
                    yardBlock = h < 5 ? Blocks.ANDESITE.getDefaultState()
                            : (h < 8 ? Blocks.COBBLESTONE.getDefaultState() : Blocks.POLISHED_ANDESITE.getDefaultState());
                }
                setSafe(world, chunkBox, x, this.baseY, z, yardBlock);

                for (int dy = 1; dy <= clearHeight; dy++) {
                    setSafe(world, chunkBox, x, this.baseY + dy, z, Blocks.AIR.getDefaultState());
                }
            }
        }
    }

    private void buildPerimeterWallsAndGate(
            StructureWorldAccess world,
            BlockBox chunkBox,
            int rx,
            int rz,
            boolean withSandbags
    ) {
        BlockState wallBrick = Blocks.DEEPSLATE_BRICKS.getDefaultState();
        BlockState trimPolished = Blocks.POLISHED_DEEPSLATE.getDefaultState();
        BlockState parapetSlab = Blocks.STONE_BRICK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState parapetWall = Blocks.COBBLED_DEEPSLATE_WALL.getDefaultState();
        BlockState air = Blocks.AIR.getDefaultState();

        for (int dx = -rx; dx <= rx; dx++) {
            for (int dz = -rz; dz <= rz; dz++) {
                boolean onWall = Math.abs(dx) == rx || Math.abs(dz) == rz;
                if (!onWall) {
                    continue;
                }
                if (dz == rz && Math.abs(dx) <= 2) {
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

        for (int dy = 1; dy <= 4; dy++) {
            BlockState stripe = (dy & 1) == 1 ? Blocks.BLACK_CONCRETE.getDefaultState() : Blocks.YELLOW_TERRACOTTA.getDefaultState();
            setSafe(world, chunkBox, this.centerX - 3, this.baseY + dy, this.centerZ + rz, stripe);
            setSafe(world, chunkBox, this.centerX + 3, this.baseY + dy, this.centerZ + rz, stripe);
        }
        for (int dx = -3; dx <= 3; dx++) {
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 5, this.centerZ + rz,
                    Math.abs(dx) == 3 ? trimPolished : wallBrick);
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 6, this.centerZ + rz, parapetSlab);
        }
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 4, this.centerZ + rz, air);
        setSafe(world, chunkBox, this.centerX + 2, this.baseY + 4, this.centerZ + rz, air);
        setSafe(world, chunkBox, this.centerX - 3, this.baseY + 4, this.centerZ + rz - 1, Blocks.TORCH.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 3, this.baseY + 4, this.centerZ + rz - 1, Blocks.TORCH.getDefaultState());

        if (withSandbags) {
            for (int sx : new int[] { -5, -4, 4, 5 }) {
                setSafe(world, chunkBox, this.centerX + sx, this.baseY + 1, this.centerZ + rz - 3, Blocks.PACKED_MUD.getDefaultState());
            }
        }
    }

    private static void placeOutpostChest(StructureWorldAccess world, BlockBox chunkBox, int x, int y, int z, Direction facing) {
        BlockPos chestPos = new BlockPos(x, y, z);
        if (chunkBox.contains(chestPos)) {
            world.setBlockState(chestPos, Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, facing), BUILD_FLAGS);
            if (world.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
                chest.setLootTable(LootTables.PILLAGER_OUTPOST_CHEST, world.getSeed() ^ chestPos.asLong());
            }
        }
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
