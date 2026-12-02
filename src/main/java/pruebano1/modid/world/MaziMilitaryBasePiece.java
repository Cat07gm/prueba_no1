package pruebano1.modid.world;

import net.minecraft.block.BarrelBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.LadderBlock;
import net.minecraft.block.LanternBlock;
import net.minecraft.block.LecternBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.WallBannerBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.block.enums.SlabType;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.raid.RaiderEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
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
import pruebano1.modid.ModItem;

import java.util.ArrayList;
import java.util.List;

/** Generación de las 4 variantes de Bases Militares Mazis. */
public class MaziMilitaryBasePiece extends StructurePiece {

    public static final int BOX_RADIUS_XZ = 17;
    public static final int MIN_REL_Y = -7;
    public static final int MAX_REL_Y = 19;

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
                        centerX - BOX_RADIUS_XZ,
                        baseY + MIN_REL_Y,
                        centerZ - BOX_RADIUS_XZ,
                        centerX + BOX_RADIUS_XZ,
                        baseY + MAX_REL_Y,
                        centerZ + BOX_RADIUS_XZ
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
        generateBaseVariant(world, chunkBox, random);
    }

    public void generateBaseVariant(StructureWorldAccess world, BlockBox chunkBox, Random random) {
        if (MaziMilitaryBaseCustomEdits.applyCustomStructureIfPresent(
                world, chunkBox, this.centerX, this.baseY, this.centerZ, this.variant)) {
            spawnGarrisonForVariant(world, chunkBox, random);
            return;
        }
        switch (this.variant) {
            case 1 -> generateWatchtowerVariant(world, chunkBox, random);
            case 2 -> generateBarracksVariant(world, chunkBox, random);
            case 3 -> generateDepotVariant(world, chunkBox, random);
            default -> generateClassicVariant(world, chunkBox, random);
        }
    }

    private void spawnGarrisonForVariant(StructureWorldAccess world, BlockBox chunkBox, Random random) {
        switch (this.variant) {
            case 1 -> {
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
            case 2 -> {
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
            case 3 -> {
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
            default -> spawnClassicGarrison(world, chunkBox, random);
        }
    }

    public void regenerateForRepair(ServerWorld world) {
        BlockBox fullBox = new BlockBox(
                this.centerX - BOX_RADIUS_XZ,
                this.baseY + MIN_REL_Y,
                this.centerZ - BOX_RADIUS_XZ,
                this.centerX + BOX_RADIUS_XZ,
                this.baseY + MAX_REL_Y,
                this.centerZ + BOX_RADIUS_XZ
        );
        Random random = Random.create(world.getSeed() ^ BlockPos.asLong(this.centerX, this.baseY, this.centerZ));
        generateBaseVariant(world, fullBox, random);
    }

    private void generateClassicVariant(StructureWorldAccess world, BlockBox chunkBox, Random random) {
        buildFoundationAndClear(world, chunkBox, RADIUS, RADIUS, 13);
        buildPerimeterWallsAndGate(world, chunkBox, RADIUS, RADIUS, true);
        buildCornerBunkers(world, chunkBox);
        buildCommandBunker(world, chunkBox);
        buildCourtyardInstallations(world, chunkBox, random);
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
        BlockState hangingLantern = Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true);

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
                    setSafe(world, chunkBox, wx, this.baseY + 4, wz, edge ? darkBrick : Blocks.DEEPSLATE_TILES.getDefaultState());
                    setSafe(world, chunkBox, wx, this.baseY + 5, wz, edge ? topSlab : Blocks.AIR.getDefaultState());
                }
            }
            setSafe(world, chunkBox, ox + 2, this.baseY + 3, oz + 2, hangingLantern);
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
        BlockState hangingLantern = Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true);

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
                            st = Blocks.IRON_BARS.getDefaultState();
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

        // Estandartes tácticos en la entrada del búnker
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 2, bz1, redAccent);
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 3, bz1, blackAccent);
        setSafe(world, chunkBox, this.centerX + 2, this.baseY + 2, bz1, redAccent);
        setSafe(world, chunkBox, this.centerX + 2, this.baseY + 3, bz1, blackAccent);
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 3, bz1 + 1,
                Blocks.RED_WALL_BANNER.getDefaultState().with(WallBannerBlock.FACING, Direction.SOUTH));
        setSafe(world, chunkBox, this.centerX + 2, this.baseY + 3, bz1 + 1,
                Blocks.BLACK_WALL_BANNER.getDefaultState().with(WallBannerBlock.FACING, Direction.SOUTH));

        // Escalera de mano al techo
        BlockState ladderState = Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.WEST);
        for (int dy = 1; dy <= 5; dy++) {
            setSafe(world, chunkBox, this.centerX + 7, this.baseY + dy, bz0 + 2, ladderState);
        }

        // Antena de comunicaciones en la azotea
        for (int dy = 6; dy <= 10; dy++) {
            setSafe(world, chunkBox, this.centerX - 7, this.baseY + dy, bz0 + 2,
                    dy <= 7 ? Blocks.COBBLED_DEEPSLATE_WALL.getDefaultState() : Blocks.IRON_BARS.getDefaultState());
        }
        setSafe(world, chunkBox, this.centerX - 7, this.baseY + 11, bz0 + 2, Blocks.CHAIN.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 7, this.baseY + 12, bz0 + 2, Blocks.LIGHTNING_ROD.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 6, this.baseY + 9, bz0 + 2, Blocks.IRON_BARS.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 8, this.baseY + 9, bz0 + 2, Blocks.IRON_BARS.getDefaultState());

        // Alfombra central y mesa táctica militar (cartografía + atril + sillas)
        for (int z = bz0 + 3; z <= bz1 - 1; z++) {
            setSafe(world, chunkBox, this.centerX, this.baseY + 1, z, Blocks.RED_CARPET.getDefaultState());
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -8; dz <= -7; dz++) {
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 1, this.centerZ + dz, Blocks.POLISHED_ANDESITE.getDefaultState());
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 2, this.centerZ + dz,
                        (dx == 0 && dz == -8) ? Blocks.AIR.getDefaultState() : Blocks.GREEN_CARPET.getDefaultState());
            }
        }
        setSafe(world, chunkBox, this.centerX, this.baseY + 1, this.centerZ - 8, Blocks.CARTOGRAPHY_TABLE.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 1, this.centerZ - 8,
                Blocks.DARK_OAK_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.EAST));
        setSafe(world, chunkBox, this.centerX + 2, this.baseY + 1, this.centerZ - 8,
                Blocks.DARK_OAK_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.WEST));
        setSafe(world, chunkBox, this.centerX - 4, this.baseY + 1, bz0 + 1,
                Blocks.LECTERN.getDefaultState().with(LecternBlock.FACING, Direction.SOUTH));

        // Cajas de mercancía y provisiones en el ala interior
        setSafe(world, chunkBox, this.centerX - 6, this.baseY + 1, bz0 + 1, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 7, this.baseY + 2, bz0 + 1, ModBlocks.MERCANCIA.getDefaultState());

        placeSupplyBarrel(world, chunkBox, this.centerX - 7, this.baseY + 1, bz0 + 1, Direction.UP, 0, 1, 2);
        placeOutpostChest(world, chunkBox, this.centerX + 5, this.baseY + 1, bz0 + 1, Direction.SOUTH, 0, 1);

        // Iluminación con faroles militares
        setSafe(world, chunkBox, this.centerX - 5, this.baseY + 4, bz0 + 5, hangingLantern);
        setSafe(world, chunkBox, this.centerX + 5, this.baseY + 4, bz0 + 5, hangingLantern);
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 6, bz1 - 2, Blocks.LANTERN.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 2, this.baseY + 6, bz1 - 2, Blocks.LANTERN.getDefaultState());
    }

    private void buildCourtyardInstallations(StructureWorldAccess world, BlockBox chunkBox, Random random) {
        BlockState fence = Blocks.DARK_OAK_FENCE.getDefaultState();
        BlockState grayWool = Blocks.GRAY_WOOL.getDefaultState();
        BlockState blackWool = Blocks.BLACK_WOOL.getDefaultState();
        BlockState sandbag = Blocks.MUD_BRICKS.getDefaultState();
        BlockState sandbagTop = Blocks.MUD_BRICK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState hangingLantern = Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true);

        // Carpa de suministros Oeste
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
        setSafe(world, chunkBox, this.centerX - 9, this.baseY + 3, this.centerZ + 3, hangingLantern);
        setSafe(world, chunkBox, this.centerX - 9, this.baseY + 1, this.centerZ + 4, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 8, this.baseY + 1, this.centerZ + 4, ModBlocks.MERCANCIA.getDefaultState());

        // Dianas de tiro militares (troncos de abeto + calabaza tallada)
        for (int zOff : new int[] { 2, 5 }) {
            setSafe(world, chunkBox, this.centerX + 9, this.baseY + 1, this.centerZ + zOff, Blocks.STRIPPED_SPRUCE_LOG.getDefaultState());
            setSafe(world, chunkBox, this.centerX + 9, this.baseY + 2, this.centerZ + zOff, Blocks.CARVED_PUMPKIN.getDefaultState());
        }

        // Barricada de sacos terreros frente a la puerta de acceso
        for (int sx : new int[] { -5, -4, 4, 5 }) {
            setSafe(world, chunkBox, this.centerX + sx, this.baseY + 1, this.centerZ + 7, sandbag);
            setSafe(world, chunkBox, this.centerX + sx, this.baseY + 2, this.centerZ + 7, sandbagTop);
        }

        // Caseta de armería y garita Sureste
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
        placeSupplyBarrel(world, chunkBox, this.centerX + 9, this.baseY + 1, this.centerZ + 9, Direction.UP, 1, 1, 2);
        setSafe(world, chunkBox, this.centerX + 7, this.baseY + 1, this.centerZ + 9, Blocks.FLETCHING_TABLE.getDefaultState());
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
        buildFoundationAndClear(world, chunkBox, rad, rad, 19);
        buildPerimeterWallsAndGate(world, chunkBox, rad, rad, true);

        // Camino de acceso central y puestos de sacos terreros
        for (int dz = -rad + 2; dz <= rad - 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) {
                setSafe(world, chunkBox, this.centerX + dx, this.baseY, this.centerZ + dz, Blocks.POLISHED_DEEPSLATE.getDefaultState());
            }
        }
        for (int sx : new int[] { -4, -3, 3, 4 }) {
            setSafe(world, chunkBox, this.centerX + sx, this.baseY + 1, this.centerZ + 9, Blocks.MUD_BRICKS.getDefaultState());
            setSafe(world, chunkBox, this.centerX + sx, this.baseY + 2, this.centerZ + 9,
                    Blocks.MUD_BRICK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM));
        }

        // Torre central blindada (dx -3..3, dz -3..3, altura +15)
        BlockState tiles = Blocks.DEEPSLATE_TILES.getDefaultState();
        BlockState darkBrick = Blocks.DEEPSLATE_BRICKS.getDefaultState();
        BlockState concrete = Blocks.GRAY_CONCRETE.getDefaultState();
        BlockState pillar = Blocks.POLISHED_DEEPSLATE.getDefaultState();
        BlockState redAcc = Blocks.RED_TERRACOTTA.getDefaultState();
        BlockState blackAcc = Blocks.BLACK_TERRACOTTA.getDefaultState();
        BlockState hangingLantern = Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true);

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
                        boolean galleryWindow = !corner && dy == 7 && Math.abs(dx) <= 1 && Math.abs(dz) == 3;
                        BlockState wallSt;
                        if (dy <= 3 && entrance) {
                            wallSt = Blocks.AIR.getDefaultState();
                        } else if (corner) {
                            wallSt = pillar;
                        } else if (dy == 9 || dy == 13) {
                            wallSt = ((dx + dz) & 1) == 0 ? redAcc : blackAcc;
                        } else if (galleryWindow) {
                            wallSt = Blocks.IRON_BARS.getDefaultState();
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

        // Contrafuertes en la base de la torre
        for (int side : new int[]{-4, 4}) {
            Direction faceToTower = side < 0 ? Direction.EAST : Direction.WEST;
            setSafe(world, chunkBox, this.centerX + side, this.baseY + 1, this.centerZ - 2, darkBrick);
            setSafe(world, chunkBox, this.centerX + side, this.baseY + 2, this.centerZ - 2,
                    Blocks.DEEPSLATE_BRICK_STAIRS.getDefaultState().with(StairsBlock.FACING, faceToTower));
            setSafe(world, chunkBox, this.centerX + side, this.baseY + 1, this.centerZ + 2, darkBrick);
            setSafe(world, chunkBox, this.centerX + side, this.baseY + 2, this.centerZ + 2,
                    Blocks.DEEPSLATE_BRICK_STAIRS.getDefaultState().with(StairsBlock.FACING, faceToTower));
        }

        // Armería en planta baja de la torre
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 1, this.centerZ - 2, Blocks.FLETCHING_TABLE.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 1, this.centerZ - 1, Blocks.GRINDSTONE.getDefaultState());
        placeSupplyBarrel(world, chunkBox, this.centerX - 2, this.baseY + 1, this.centerZ + 2, Direction.UP, 0, 1, 2);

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

        // Mástil de radar y reflector superior en la torre
        setSafe(world, chunkBox, this.centerX - 3, this.baseY + 16, this.centerZ - 3, Blocks.IRON_BARS.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 3, this.baseY + 17, this.centerZ - 3, Blocks.CHAIN.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 3, this.baseY + 18, this.centerZ - 3, Blocks.LIGHTNING_ROD.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 3, this.baseY + 17, this.centerZ - 2,
                Blocks.RED_WALL_BANNER.getDefaultState().with(WallBannerBlock.FACING, Direction.SOUTH));

        // Reflector orientable en esquina frontal SO de la torre
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 16, this.centerZ + 3, pillar);
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 17, this.centerZ + 3, Blocks.SEA_LANTERN.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 18, this.centerZ + 3,
                Blocks.DARK_OAK_TRAPDOOR.getDefaultState().with(TrapdoorBlock.FACING, Direction.SOUTH));

        // Iluminación interior y de azotea sin antorchas sueltas
        setSafe(world, chunkBox, this.centerX, this.baseY + 4, this.centerZ, hangingLantern);
        setSafe(world, chunkBox, this.centerX, this.baseY + 9, this.centerZ, hangingLantern);
        setSafe(world, chunkBox, this.centerX, this.baseY + 14, this.centerZ, hangingLantern);
        setSafe(world, chunkBox, this.centerX + 3, this.baseY + 16, this.centerZ + 3, Blocks.LANTERN.getDefaultState());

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
        placeOutpostChest(world, chunkBox, this.centerX + 10, this.baseY + 1, this.centerZ - 4, Direction.WEST, 0, 1);
        placeSupplyBarrel(world, chunkBox, this.centerX + 7, this.baseY + 1, this.centerZ - 4, Direction.UP, 1, 1, 2);
        setSafe(world, chunkBox, this.centerX + 8, this.baseY + 3, this.centerZ - 2, hangingLantern);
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
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 2, this.centerZ + dz, Blocks.IRON_BARS.getDefaultState());
                }
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 3, this.centerZ + dz, tiles);
            }
        }
        setSafe(world, chunkBox, this.centerX - 8, this.baseY + 2, this.centerZ + 4, hangingLantern);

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
        BlockState hangingLantern = Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true);
        BlockState upperBunkSlab = Blocks.SMOOTH_STONE_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.TOP);

        // Ala Oeste: Dormitorio militar con literas dobles y comedor de campaña (dx -14..-5, dz -12..4)
        for (int dx = -14; dx <= -5; dx++) {
            for (int dz = -12; dz <= 4; dz++) {
                boolean border = dx == -14 || dx == -5 || dz == -12 || dz == 4;
                boolean door = dx == -5 && (dz == -2 || dz == -1);
                setSafe(world, chunkBox, this.centerX + dx, this.baseY, this.centerZ + dz, trim);
                if (border && !door) {
                    boolean window = (dz == 4 || dz == -12) && (dx == -11 || dx == -8);
                    for (int dy = 1; dy <= 4; dy++) {
                        BlockState st = (dy == 2 && window)
                                ? Blocks.IRON_BARS.getDefaultState()
                                : (dy == 4 ? blackAcc : concrete);
                        setSafe(world, chunkBox, this.centerX + dx, this.baseY + dy, this.centerZ + dz, st);
                    }
                } else if (door) {
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 4, this.centerZ + dz, darkBrick);
                }
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 5, this.centerZ + dz, border ? trim : tiles);
            }
        }
        // Literas dobles y taquillas de tropa
        for (int dz : new int[] { -10, -6, -2 }) {
            setSafe(world, chunkBox, this.centerX - 13, this.baseY + 1, this.centerZ + dz, Blocks.DARK_OAK_FENCE.getDefaultState());
            setSafe(world, chunkBox, this.centerX - 13, this.baseY + 2, this.centerZ + dz, Blocks.DARK_OAK_FENCE.getDefaultState());
            setSafe(world, chunkBox, this.centerX - 12, this.baseY + 1, this.centerZ + dz, Blocks.RED_WOOL.getDefaultState());
            setSafe(world, chunkBox, this.centerX - 11, this.baseY + 1, this.centerZ + dz, Blocks.WHITE_WOOL.getDefaultState());
            setSafe(world, chunkBox, this.centerX - 12, this.baseY + 3, this.centerZ + dz, upperBunkSlab);
            setSafe(world, chunkBox, this.centerX - 11, this.baseY + 3, this.centerZ + dz, upperBunkSlab);
        }
        placeSupplyBarrel(world, chunkBox, this.centerX - 13, this.baseY + 1, this.centerZ - 8, Direction.UP, 0, 2, 2);
        placeSupplyBarrel(world, chunkBox, this.centerX - 13, this.baseY + 1, this.centerZ - 4, Direction.UP, 1, 2, 2);

        // Mesa larga de rancho / comedor y puesto médico de campaña en Ala Oeste
        for (int dz = -9; dz <= -7; dz++) {
            setSafe(world, chunkBox, this.centerX - 7, this.baseY + 1, this.centerZ + dz, Blocks.DARK_OAK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.TOP));
            setSafe(world, chunkBox, this.centerX - 8, this.baseY + 1, this.centerZ + dz,
                    Blocks.SPRUCE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.EAST));
        }
        // Cruz roja médica en la esquina Sur del dormitorio
        setSafe(world, chunkBox, this.centerX - 8, this.baseY + 1, this.centerZ + 3, Blocks.WHITE_WOOL.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 7, this.baseY + 1, this.centerZ + 3, Blocks.RED_TERRACOTTA.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 7, this.baseY + 2, this.centerZ + 3,
                Blocks.WHITE_WALL_BANNER.getDefaultState().with(WallBannerBlock.FACING, Direction.NORTH));

        placeOutpostChest(world, chunkBox, this.centerX - 13, this.baseY + 1, this.centerZ + 3, Direction.EAST, 0, 2);
        setSafe(world, chunkBox, this.centerX - 9, this.baseY + 4, this.centerZ - 4, hangingLantern);
        setSafe(world, chunkBox, this.centerX - 9, this.baseY + 4, this.centerZ + 1, hangingLantern);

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
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 2, this.centerZ + dz, Blocks.IRON_BARS.getDefaultState());
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 3, this.centerZ + dz, darkBrick);
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 4, this.centerZ + dz, darkBrick);
                }
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 5, this.centerZ + dz, border ? trim : tiles);
            }
        }
        // Parapeto superior con sacos terreros de barro cocido
        for (int dx = 5; dx <= 14; dx++) {
            for (int dz = -12; dz <= 4; dz++) {
                if (dx == 5 || dx == 14 || dz == -12 || dz == 4) {
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 6, this.centerZ + dz,
                            ((dx + dz) & 1) == 0 ? Blocks.MUD_BRICK_WALL.getDefaultState()
                                    : Blocks.DEEPSLATE_BRICK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM));
                }
            }
        }
        BlockState eastLadder = Blocks.LADDER.getDefaultState().with(LadderBlock.FACING, Direction.EAST);
        setSafe(world, chunkBox, this.centerX + 6, this.baseY + 5, this.centerZ + 3, Blocks.AIR.getDefaultState());
        for (int dy = 1; dy <= 4; dy++) {
            setSafe(world, chunkBox, this.centerX + 6, this.baseY + dy, this.centerZ + 3, eastLadder);
        }

        // Bóveda y sala de mando Este
        placeOutpostChest(world, chunkBox, this.centerX + 13, this.baseY + 1, this.centerZ - 11, Direction.WEST, 1, 2);
        setSafe(world, chunkBox, this.centerX + 12, this.baseY + 1, this.centerZ - 11, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 11, this.baseY + 1, this.centerZ - 11, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 12, this.baseY + 2, this.centerZ - 11, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 13, this.baseY + 1, this.centerZ - 9, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 13, this.baseY + 1, this.centerZ - 8, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 13, this.baseY + 2, this.centerZ - 9, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 6, this.baseY + 1, this.centerZ - 11, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 9, this.baseY + 4, this.centerZ - 8, hangingLantern);
        setSafe(world, chunkBox, this.centerX + 9, this.baseY + 4, this.centerZ + 1, hangingLantern);
        setSafe(world, chunkBox, this.centerX + 10, this.baseY + 1, this.centerZ + 2, Blocks.CARTOGRAPHY_TABLE.getDefaultState());

        // Patio central: alfombra táctica, sacos y diana militar
        for (int dz = -6; dz <= 6; dz++) {
            setSafe(world, chunkBox, this.centerX, this.baseY, this.centerZ + dz, redAcc);
        }
        setSafe(world, chunkBox, this.centerX, this.baseY + 1, this.centerZ - 10, Blocks.STRIPPED_SPRUCE_LOG.getDefaultState());
        setSafe(world, chunkBox, this.centerX, this.baseY + 2, this.centerZ - 10, Blocks.CARVED_PUMPKIN.getDefaultState());
        for (int sx : new int[]{-2, 2}) {
            setSafe(world, chunkBox, this.centerX + sx, this.baseY + 1, this.centerZ - 7, Blocks.MUD_BRICKS.getDefaultState());
        }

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
        BlockState oakSlab = Blocks.OAK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState hangingLantern = Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true);

        // Camión militar de transporte en el patio Oeste (dx -12..-5, dz 4..10)
        for (int tx : new int[] { -11, -7 }) {
            for (int tz : new int[] { 4, 8 }) {
                setSafe(world, chunkBox, this.centerX + tx, this.baseY + 1, this.centerZ + tz, Blocks.BLACK_CONCRETE.getDefaultState());
            }
        }
        for (int tx = -12; tx <= -6; tx++) {
            for (int tz = 5; tz <= 7; tz++) {
                setSafe(world, chunkBox, this.centerX + tx, this.baseY + 2, this.centerZ + tz, Blocks.GREEN_TERRACOTTA.getDefaultState());
                if (tx <= -10) {
                    setSafe(world, chunkBox, this.centerX + tx, this.baseY + 3, this.centerZ + tz,
                            tz == 6 && tx == -12 ? Blocks.BLACK_STAINED_GLASS.getDefaultState() : Blocks.GREEN_TERRACOTTA.getDefaultState());
                    setSafe(world, chunkBox, this.centerX + tx, this.baseY + 4, this.centerZ + tz, Blocks.GREEN_TERRACOTTA.getDefaultState());
                } else if (tz == 5 || tz == 7) {
                    setSafe(world, chunkBox, this.centerX + tx, this.baseY + 3, this.centerZ + tz, Blocks.DARK_OAK_FENCE.getDefaultState());
                }
            }
        }
        setSafe(world, chunkBox, this.centerX - 8, this.baseY + 3, this.centerZ + 6, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 7, this.baseY + 3, this.centerZ + 6, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 7, this.baseY + 4, this.centerZ + 6, ModBlocks.MERCANCIA.getDefaultState());
        placeSupplyBarrel(world, chunkBox, this.centerX - 9, this.baseY + 3, this.centerZ + 6, Direction.UP, 0, 2, 2);

        // Hangar industrial Noreste con techo abovedado y franja de carga amarilla/negra (dx 3..13, dz -12..0)
        for (int dx = 3; dx <= 13; dx++) {
            for (int dz = -12; dz <= 0; dz++) {
                boolean border = dx == 3 || dx == 13 || dz == -12 || dz == 0;
                boolean door = dz == 0 && (dx == 7 || dx == 8);
                boolean hazardFrame = dz == 0 && (dx == 6 || dx == 9);
                setSafe(world, chunkBox, this.centerX + dx, this.baseY, this.centerZ + dz, tiles);
                if (border && !door) {
                    for (int dy = 1; dy <= 4; dy++) {
                        BlockState st = hazardFrame
                                ? ((dy & 1) == 0 ? Blocks.YELLOW_CONCRETE.getDefaultState() : Blocks.BLACK_CONCRETE.getDefaultState())
                                : (dy == 4 ? trim : darkBrick);
                        setSafe(world, chunkBox, this.centerX + dx, this.baseY + dy, this.centerZ + dz, st);
                    }
                } else if (door) {
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 4, this.centerZ + dz, trim);
                }
                boolean innerBay = dx >= 5 && dx <= 11 && dz >= -10 && dz <= -2;
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 5, this.centerZ + dz,
                        innerBay ? concrete : (border ? trim : Blocks.DEEPSLATE_TILE_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM)));
                if (innerBay) {
                    setSafe(world, chunkBox, this.centerX + dx, this.baseY + 6, this.centerZ + dz,
                            Blocks.DEEPSLATE_TILE_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM));
                }
            }
        }
        setSafe(world, chunkBox, this.centerX + 10, this.baseY + 1, this.centerZ - 2, oakSlab);
        setSafe(world, chunkBox, this.centerX + 11, this.baseY + 1, this.centerZ - 2, spruce);
        setSafe(world, chunkBox, this.centerX + 12, this.baseY + 1, this.centerZ - 2, ModBlocks.MERCANCIA.getDefaultState());
        placeOutpostChest(world, chunkBox, this.centerX + 12, this.baseY + 1, this.centerZ - 11, Direction.WEST, 0, 2);
        setSafe(world, chunkBox, this.centerX + 8, this.baseY + 4, this.centerZ - 4, hangingLantern);
        setSafe(world, chunkBox, this.centerX + 8, this.baseY + 4, this.centerZ - 9, hangingLantern);

        // Viga grúa de carga frente al hangar
        for (int dy = 1; dy <= 5; dy++) {
            setSafe(world, chunkBox, this.centerX - 1, this.baseY + dy, this.centerZ - 3, Blocks.IRON_BARS.getDefaultState());
            setSafe(world, chunkBox, this.centerX + 2, this.baseY + dy, this.centerZ - 3, Blocks.IRON_BARS.getDefaultState());
        }
        for (int gx = -1; gx <= 2; gx++) {
            setSafe(world, chunkBox, this.centerX + gx, this.baseY + 5, this.centerZ - 3, trim);
        }
        setSafe(world, chunkBox, this.centerX + 1, this.baseY + 4, this.centerZ - 3, Blocks.CHAIN.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 1, this.baseY + 3, this.centerZ - 3, Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true));

        // Búnker subterráneo bajo el almacén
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
        setSafe(world, chunkBox, this.centerX + 10, this.baseY - 3, this.centerZ - 10, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 11, this.baseY - 3, this.centerZ - 10, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 11, this.baseY - 3, this.centerZ - 9, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 11, this.baseY - 2, this.centerZ - 10, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 10, this.baseY - 3, this.centerZ - 2, ModBlocks.MERCANCIA.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 11, this.baseY - 3, this.centerZ - 2, ModBlocks.MERCANCIA.getDefaultState());
        placeOutpostChest(world, chunkBox, this.centerX + 11, this.baseY - 3, this.centerZ - 5, Direction.WEST, 1, 2);
        placeSupplyBarrel(world, chunkBox, this.centerX + 11, this.baseY - 3, this.centerZ - 6, Direction.UP, 1, 2, 2);
        setSafe(world, chunkBox, this.centerX + 8, this.baseY - 1, this.centerZ - 9, hangingLantern);
        setSafe(world, chunkBox, this.centerX + 8, this.baseY - 1, this.centerZ - 3, hangingLantern);

        // Caseta de control e inventario NO (dx -12..-6, dz -12..-6)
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
        setSafe(world, chunkBox, this.centerX - 11, this.baseY + 1, this.centerZ - 11,
                Blocks.LECTERN.getDefaultState().with(LecternBlock.FACING, Direction.EAST));
        setSafe(world, chunkBox, this.centerX - 9, this.baseY + 3, this.centerZ - 9, hangingLantern);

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
        int apronRx = Math.min(BOX_RADIUS_XZ, rx + 1);
        int apronRz = Math.min(BOX_RADIUS_XZ, rz + 1);
        int minX = Math.max(chunkBox.getMinX(), this.centerX - apronRx);
        int maxX = Math.min(chunkBox.getMaxX(), this.centerX + apronRx);
        int minZ = Math.max(chunkBox.getMinZ(), this.centerZ - apronRz);
        int maxZ = Math.min(chunkBox.getMaxZ(), this.centerZ + apronRz);

        BlockState apronSlab = Blocks.DEEPSLATE_BRICK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState gateApproachStair = Blocks.POLISHED_ANDESITE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.NORTH);

        for (int x = minX; x <= maxX; x++) {
            int dx = x - this.centerX;
            for (int z = minZ; z <= maxZ; z++) {
                int dz = z - this.centerZ;
                boolean insideBase = Math.abs(dx) <= rx && Math.abs(dz) <= rz;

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

                if (insideBase) {
                    BlockState yardBlock;
                    if (Math.abs(dx) <= 2 && dz >= -1 && dz <= rz) {
                        yardBlock = ((dx + dz) & 1) == 0 ? Blocks.POLISHED_ANDESITE.getDefaultState() : Blocks.ANDESITE.getDefaultState();
                    } else {
                        int h = Math.floorMod((x * 73856093) ^ (z * 19349663), 10);
                        yardBlock = h < 5 ? Blocks.ANDESITE.getDefaultState()
                                : (h < 8 ? Blocks.COBBLESTONE.getDefaultState() : Blocks.POLISHED_ANDESITE.getDefaultState());
                    }
                    setSafe(world, chunkBox, x, this.baseY, z, yardBlock);
                } else {
                    boolean gateApproach = dz == rz + 1 && Math.abs(dx) <= 2;
                    setSafe(world, chunkBox, x, this.baseY, z, gateApproach ? gateApproachStair : apronSlab);
                }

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
        BlockState hangingLantern = Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true);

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
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 4, this.centerZ + rz, Blocks.IRON_BARS.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 2, this.baseY + 4, this.centerZ + rz, Blocks.IRON_BARS.getDefaultState());

        // Faroles militares, estandartes y topes antivehículos en el portón Sur
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 5, this.centerZ + rz - 1, trimPolished);
        setSafe(world, chunkBox, this.centerX + 2, this.baseY + 5, this.centerZ + rz - 1, trimPolished);
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 4, this.centerZ + rz - 1, hangingLantern);
        setSafe(world, chunkBox, this.centerX + 2, this.baseY + 4, this.centerZ + rz - 1, hangingLantern);
        if (rz + 1 <= BOX_RADIUS_XZ) {
            setSafe(world, chunkBox, this.centerX - 3, this.baseY + 3, this.centerZ + rz + 1,
                    Blocks.RED_WALL_BANNER.getDefaultState().with(WallBannerBlock.FACING, Direction.SOUTH));
            setSafe(world, chunkBox, this.centerX + 3, this.baseY + 3, this.centerZ + rz + 1,
                    Blocks.BLACK_WALL_BANNER.getDefaultState().with(WallBannerBlock.FACING, Direction.SOUTH));
            setSafe(world, chunkBox, this.centerX - 4, this.baseY + 1, this.centerZ + rz + 1, Blocks.POLISHED_BLACKSTONE_WALL.getDefaultState());
            setSafe(world, chunkBox, this.centerX + 4, this.baseY + 1, this.centerZ + rz + 1, Blocks.POLISHED_BLACKSTONE_WALL.getDefaultState());
        }

        if (withSandbags) {
            for (int sx : new int[] { -5, -4, 4, 5 }) {
                setSafe(world, chunkBox, this.centerX + sx, this.baseY + 1, this.centerZ + rz - 3, Blocks.MUD_BRICKS.getDefaultState());
                setSafe(world, chunkBox, this.centerX + sx, this.baseY + 2, this.centerZ + rz - 3,
                        Blocks.MUD_BRICK_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM));
            }
        }
    }

    private void placeOutpostChest(
            StructureWorldAccess world,
            BlockBox chunkBox,
            int x, int y, int z,
            Direction facing,
            int chestIndex,
            int totalChests
    ) {
        BlockPos chestPos = new BlockPos(x, y, z);
        if (chunkBox.contains(chestPos)) {
            world.setBlockState(chestPos, Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, facing), BUILD_FLAGS);
            stockMaziLootChest(world, chestPos, this.centerX, this.baseY, this.centerZ, this.variant, chestIndex, totalChests);
        }
    }

    private void placeSupplyBarrel(
            StructureWorldAccess world,
            BlockBox chunkBox,
            int x, int y, int z,
            Direction facing,
            int barrelIndex,
            int totalChests,
            int totalBarrels
    ) {
        BlockPos pos = new BlockPos(x, y, z);
        if (!chunkBox.contains(pos)) {
            return;
        }
        world.setBlockState(pos, Blocks.BARREL.getDefaultState().with(BarrelBlock.FACING, facing), BUILD_FLAGS);
        stockMaziSupplyBarrel(world, pos, this.centerX, this.baseY, this.centerZ, this.variant, barrelIndex, totalChests, totalBarrels);
    }

    public static long computeBaseLootSeed(long worldSeed, int centerX, int baseY, int centerZ, int variant) {
        return worldSeed
                ^ (BlockPos.asLong(centerX, baseY, centerZ) * 0x9E3779B97F4A7C15L)
                ^ ((long) (variant + 1) * 0xBF58476D1CE4E5B9L);
    }

    /**
     * Genera el botín de un cofre de Base Mazi con orden/posiciones aleatorias,
     * riqueza distinta según la variante, 2 Botiquines Tácticos garantizados por base
     * y 30% de probabilidad por base de contener 1 Expediente Cifrado Mazi.
     */
    public static void stockMaziLootChest(
            StructureWorldAccess world,
            BlockPos pos,
            int centerX,
            int baseY,
            int centerZ,
            int variant,
            int chestIndex,
            int totalChests
    ) {
        BlockEntity be = world.getBlockEntity(pos);
        if (!(be instanceof LootableContainerBlockEntity container)) {
            return;
        }
        int size = container.size();
        if (size <= 0) {
            return;
        }
        container.setLootTable(null, 0L);
        container.clear();

        long baseSeed = computeBaseLootSeed(world.getSeed(), centerX, baseY, centerZ, variant);
        Random baseRand = Random.create(baseSeed);
        int safeTotalChests = Math.max(1, totalChests);

        boolean baseHasDossier = baseRand.nextFloat() < 0.30F;
        int dossierChestIndex = baseRand.nextInt(safeTotalChests);
        boolean splitMedkits = safeTotalChests >= 2 && baseRand.nextBoolean();
        int medkitChestA = baseRand.nextInt(safeTotalChests);
        int medkitChestB = safeTotalChests >= 2
                ? (medkitChestA + 1 + baseRand.nextInt(safeTotalChests - 1)) % safeTotalChests
                : medkitChestA;
        boolean splitSingleChestPair = baseRand.nextBoolean();
        int baseRichnessBonus = baseRand.nextInt(2);

        long containerSeed = baseSeed
                ^ (pos.asLong() * 0x9E3779B97F4A7C15L)
                ^ ((long) chestIndex * 0x517CC1B727220A95L);
        Random containerRand = Random.create(containerSeed);

        List<ItemStack> items = new ArrayList<>();
        if (splitMedkits) {
            if (chestIndex == medkitChestA || chestIndex == medkitChestB) {
                items.add(new ItemStack(ModItem.BOTIQUIN_TACTICO, 1));
            }
        } else if (chestIndex == medkitChestA) {
            if (splitSingleChestPair) {
                items.add(new ItemStack(ModItem.BOTIQUIN_TACTICO, 1));
                items.add(new ItemStack(ModItem.BOTIQUIN_TACTICO, 1));
            } else {
                items.add(new ItemStack(ModItem.BOTIQUIN_TACTICO, 2));
            }
        }

        if (baseHasDossier && chestIndex == dossierChestIndex) {
            items.add(new ItemStack(ModItem.EXPEDIENTE_CIFRADO_MAZI, 1));
        }
        if (containerRand.nextFloat() < 0.12F) {
            items.add(new ItemStack(ModItem.CREDENCIAL_DIPLOMATICA, 1));
        }

        int rollCount = switch (variant) {
            case 3 -> 9 + containerRand.nextInt(4) + baseRichnessBonus;
            case 2 -> 6 + containerRand.nextInt(3) + baseRichnessBonus;
            case 1 -> 5 + containerRand.nextInt(3) + baseRichnessBonus;
            default -> 6 + containerRand.nextInt(3) + baseRichnessBonus;
        };
        for (int i = 0; i < rollCount; i++) {
            items.add(rollMaziChestItem(variant, containerRand));
        }

        placeStacksShuffled(container, items, containerRand);
    }

    /**
     * Abastece un barril militar con orden y ranuras aleatorias según la variante de la base.
     */
    public static void stockMaziSupplyBarrel(
            StructureWorldAccess world,
            BlockPos pos,
            int centerX,
            int baseY,
            int centerZ,
            int variant,
            int barrelIndex,
            int totalChests,
            int totalBarrels
    ) {
        BlockEntity be = world.getBlockEntity(pos);
        if (!(be instanceof LootableContainerBlockEntity container)) {
            return;
        }
        int size = container.size();
        if (size <= 0) {
            return;
        }
        container.setLootTable(null, 0L);
        container.clear();

        long baseSeed = computeBaseLootSeed(world.getSeed(), centerX, baseY, centerZ, variant);
        Random baseRand = Random.create(baseSeed);
        boolean baseHasDossier = baseRand.nextFloat() < 0.30F;
        Random barrelRand = Random.create(
                baseSeed ^ (pos.asLong() * 0x94D049BB133111EBL) ^ ((long) barrelIndex * 0x2545F4914F6CDD1DL)
        );

        List<ItemStack> items = new ArrayList<>();
        if (totalChests == 0 && barrelIndex == 0) {
            items.add(new ItemStack(ModItem.BOTIQUIN_TACTICO, 2));
            if (baseHasDossier) {
                items.add(new ItemStack(ModItem.EXPEDIENTE_CIFRADO_MAZI, 1));
            }
        }

        int rollCount = switch (variant) {
            case 3 -> 5 + barrelRand.nextInt(3);
            case 2 -> 4 + barrelRand.nextInt(3);
            default -> 4 + barrelRand.nextInt(2);
        };
        for (int i = 0; i < rollCount; i++) {
            items.add(rollMaziBarrelItem(variant, barrelRand));
        }

        placeStacksShuffled(container, items, barrelRand);
    }

    /**
     * Abastece un barril militar con raciones y munición básica en ranuras aleatorias.
     */
    public static void stockMaziSupplyBarrel(StructureWorldAccess world, BlockPos pos, Random random) {
        BlockEntity be = world.getBlockEntity(pos);
        if (!(be instanceof LootableContainerBlockEntity container)) {
            return;
        }
        if (container.size() <= 0) {
            return;
        }
        container.setLootTable(null, 0L);
        container.clear();
        List<ItemStack> items = new ArrayList<>();
        int rollCount = 4 + random.nextInt(2);
        for (int i = 0; i < rollCount; i++) {
            items.add(rollMaziBarrelItem(0, random));
        }
        placeStacksShuffled(container, items, random);
    }

    private static ItemStack rollMaziChestItem(int variant, Random rand) {
        int r = rand.nextInt(100);
        if (r < 12) return new ItemStack(Items.ARROW, 6 + rand.nextInt(11));
        if (r < 22) return new ItemStack(Items.IRON_INGOT, 2 + rand.nextInt(4));
        if (r < 30) return new ItemStack(Items.IRON_NUGGET, 6 + rand.nextInt(9));
        if (r < 40) return new ItemStack(rand.nextBoolean() ? Items.COOKED_BEEF : Items.BREAD, 2 + rand.nextInt(4));
        if (r < 48) return new ItemStack(rand.nextBoolean() ? Items.COAL : Items.TORCH, 4 + rand.nextInt(7));
        if (r < 55) return new ItemStack(rand.nextBoolean() ? Items.POTATO : Items.CARROT, 3 + rand.nextInt(5));
        if (r < 61) return new ItemStack(Items.DARK_OAK_LOG, 2 + rand.nextInt(4));
        if (r < 67) return new ItemStack(rand.nextBoolean() ? Items.LEATHER : Items.STRING, 2 + rand.nextInt(4));
        if (r < 72) return new ItemStack(Items.TRIPWIRE_HOOK, 1 + rand.nextInt(3));
        if (r < 79) {
            int coins = variant == 3 ? (3 + rand.nextInt(5)) : (2 + rand.nextInt(4));
            return new ItemStack(ModItem.TONY_COIN, coins);
        }
        if (r < 83) return new ItemStack(Items.CROSSBOW, 1);
        if (r < 87) return new ItemStack(Items.EXPERIENCE_BOTTLE, 2 + rand.nextInt(3));
        if (r < 90) return new ItemStack(ModItem.CAFE_ANDATTI, 1 + rand.nextInt(2));
        if (r < 94) {
            return rand.nextFloat() < 0.35F
                    ? new ItemStack(ModItem.SCARLET_INGOT, 1 + rand.nextInt(2))
                    : new ItemStack(ModItem.RAW_SCARLET, 1 + rand.nextInt(3));
        }
        if (r < 97) {
            int count = (variant == 3 || variant == 2) ? (1 + rand.nextInt(3)) : 1;
            return new ItemStack(ModItem.MARIJUANA, count);
        }
        if (variant == 3 && r == 97) {
            return new ItemStack(ModBlocks.MERCANCIA.asItem(), 1);
        }
        if (r < 99) {
            return new ItemStack(ModItem.MOLOTOV_COCKTAIL, 1 + rand.nextInt(2));
        }
        return new ItemStack(Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE, 1);
    }

    private static ItemStack rollMaziBarrelItem(int variant, Random rand) {
        int r = rand.nextInt(100);
        if (r < 22) return new ItemStack(Items.ARROW, 4 + rand.nextInt(7));
        if (r < 42) return new ItemStack(rand.nextBoolean() ? Items.BREAD : Items.COOKED_BEEF, 1 + rand.nextInt(3));
        if (r < 58) return new ItemStack(rand.nextBoolean() ? Items.TORCH : Items.COAL, 2 + rand.nextInt(5));
        if (r < 72) return new ItemStack(rand.nextBoolean() ? Items.LEATHER : Items.STRING, 1 + rand.nextInt(3));
        if (r < 84) return new ItemStack(Items.IRON_INGOT, 1 + rand.nextInt(3));
        if (r < 94) {
            int coins = variant == 3 ? (2 + rand.nextInt(3)) : (1 + rand.nextInt(2));
            return new ItemStack(ModItem.TONY_COIN, coins);
        }
        return new ItemStack(ModItem.CAFE_ANDATTI, 1);
    }

    private static void placeStacksShuffled(LootableContainerBlockEntity container, List<ItemStack> items, Random rand) {
        int size = container.size();
        if (size <= 0 || items.isEmpty()) {
            return;
        }
        List<ItemStack> shuffledItems = new ArrayList<>(items);
        for (int i = shuffledItems.size() - 1; i > 0; i--) {
            int j = rand.nextInt(i + 1);
            ItemStack tmp = shuffledItems.get(i);
            shuffledItems.set(i, shuffledItems.get(j));
            shuffledItems.set(j, tmp);
        }
        int[] slots = new int[size];
        for (int i = 0; i < size; i++) {
            slots[i] = i;
        }
        for (int i = size - 1; i > 0; i--) {
            int j = rand.nextInt(i + 1);
            int tmp = slots[i];
            slots[i] = slots[j];
            slots[j] = tmp;
        }
        int limit = Math.min(size, shuffledItems.size());
        for (int i = 0; i < limit; i++) {
            container.setStack(slots[i], shuffledItems.get(i));
        }
        container.markDirty();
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
