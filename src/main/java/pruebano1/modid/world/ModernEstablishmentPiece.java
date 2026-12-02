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
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtOps;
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
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import pruebano1.modid.ModItem;
import pruebano1.modid.entity.CajeroOxxoEntity;
import pruebano1.modid.entity.ModEntities;

import java.util.List;

/** Generación de Tiendas OXXO y Taquerías Urbanas del mod. */
public class ModernEstablishmentPiece extends StructurePiece {

    public static final int HALF_SPAN_X = 11;
    public static final int HALF_SPAN_Z = 11;
    public static final int MIN_REL_Y = -5;
    public static final int MAX_REL_Y = 12;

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

    private void buildLotFoundationAndApron(
            StructureWorldAccess world,
            BlockBox chunkBox,
            int padHalfX,
            int padMinZ,
            int padMaxZ,
            BlockState subFoundation,
            BlockState apronSlab
    ) {
        int apronHalfX = Math.min(HALF_SPAN_X, padHalfX + 1);
        int apronMinZ = Math.max(-HALF_SPAN_Z, padMinZ - 1);
        int apronMaxZ = Math.min(HALF_SPAN_Z, padMaxZ + 1);

        for (int dx = -apronHalfX; dx <= apronHalfX; dx++) {
            for (int dz = apronMinZ; dz <= apronMaxZ; dz++) {
                int x = this.centerX + dx;
                int z = this.centerZ + dz;
                boolean isOuterApron = Math.abs(dx) == apronHalfX || dz == apronMinZ || dz == apronMaxZ;
                for (int dy = MIN_REL_Y; dy < 0; dy++) {
                    setSafe(world, chunkBox, x, this.baseY + dy, z, subFoundation);
                }
                if (isOuterApron) {
                    setSafe(world, chunkBox, x, this.baseY, z, apronSlab);
                }
                for (int dy = 1; dy <= MAX_REL_Y; dy++) {
                    setSafe(world, chunkBox, x, this.baseY + dy, z, Blocks.AIR.getDefaultState());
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
        BlockState apronSlab = Blocks.SMOOTH_STONE_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState glassPane = Blocks.LIGHT_BLUE_STAINED_GLASS_PANE.getDefaultState();

        // Plataforma con faldón escalonado (dx = -9..9, dz = -7..9 + borde -10..10 / -8..10)
        buildLotFoundationAndApron(world, chunkBox, 9, -7, 9, stoneBricks, apronSlab);

        // Suelo exterior: banquetas laterales/frontales y estacionamiento frontal
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -7; dz <= 9; dz++) {
                int x = this.centerX + dx;
                int z = this.centerZ + dz;
                BlockState floor;
                if (Math.abs(dx) <= 6 && dz >= -4 && dz <= 3) {
                    floor = ((dx + dz) & 1) == 0 ? whiteConcrete : lightGrayConcrete;
                } else if (dz == 4 && Math.abs(dx) <= 1) {
                    floor = smoothAndesite;
                } else if (dz >= 7 && Math.abs(dx) <= 8) {
                    boolean stallStripe = (dx == -5 || dx == 0 || dx == 5) && dz >= 8;
                    floor = stallStripe ? whiteConcrete : grayConcrete;
                } else if (dz == 6 && Math.abs(dx) >= 2 && Math.abs(dx) <= 7) {
                    floor = yellowConcrete;
                } else {
                    floor = smoothStone;
                }
                setSafe(world, chunkBox, x, this.baseY, z, floor);
            }
        }

        // Muros de la tienda (dx = -7..7, dz = -5..4, dy = 1..4)
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -5; dz <= 4; dz++) {
                boolean wall = Math.abs(dx) == 7 || dz == -5 || dz == 4;
                if (!wall) {
                    continue;
                }
                int x = this.centerX + dx;
                int z = this.centerZ + dz;
                boolean corner = Math.abs(dx) == 7 && (dz == -5 || dz == 4);
                boolean entrance = (dz == 4 && Math.abs(dx) <= 1);
                boolean frontWindow = (dz == 4 && Math.abs(dx) >= 3 && Math.abs(dx) <= 5);
                boolean sideWindow = (Math.abs(dx) == 7 && Math.abs(dz) <= 1);
                boolean doorJamb = (dz == 4 && Math.abs(dx) == 2);

                for (int dy = 1; dy <= 4; dy++) {
                    if (entrance && dy <= 3) {
                        continue;
                    }
                    BlockState blockState;
                    if (corner) {
                        blockState = smoothQuartz;
                    } else if (doorJamb && dy <= 3) {
                        blockState = smoothQuartz;
                    } else if ((frontWindow || sideWindow) && (dy == 2 || dy == 3)) {
                        blockState = glassPane;
                    } else if (dy == 1) {
                        blockState = (dz == 4) ? redTerracotta : smoothAndesite;
                    } else {
                        blockState = whiteConcrete;
                    }
                    setSafe(world, chunkBox, x, this.baseY + dy, z, blockState);
                }
            }
        }

        // Marquesina icónica OXXO con voladizo frontal (dz = 5) y franjas amarillo / rojo / blanco
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                int x = this.centerX + dx;
                int z = this.centerZ + dz;
                boolean onFacadeRim = Math.abs(dx) == 7 || dz == -5 || dz == 5 || dz == 4;
                if (dz <= 4) {
                    boolean lamp = (Math.abs(dx) == 3 || dx == 0) && (dz == -2 || dz == 1);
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

        // Unidad de clima en azotea (sin bloques de hierro macizos)
        for (int dx = 3; dx <= 5; dx++) {
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 7, this.centerZ - 3, smoothAndesite);
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 8, this.centerZ - 3,
                    Blocks.IRON_TRAPDOOR.getDefaultState().with(TrapdoorBlock.FACING, Direction.SOUTH));
        }
        setSafe(world, chunkBox, this.centerX + 4, this.baseY + 7, this.centerZ - 2, Blocks.IRON_BARS.getDefaultState());

        // Letrero OXXO y estandartes en marquesina frontal (dz = 6)
        placeWallSign(world, chunkBox, this.centerX, this.baseY + 5, this.centerZ + 6, Direction.SOUTH,
                Blocks.BIRCH_WALL_SIGN, DyeColor.YELLOW,
                "TIENDA OXXO", "Abierto 24 Horas", "Café Andatti", "y Vikingos");
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 5, this.centerZ + 6,
                Blocks.RED_WALL_BANNER.getDefaultState().with(WallBannerBlock.FACING, Direction.SOUTH));
        setSafe(world, chunkBox, this.centerX + 2, this.baseY + 5, this.centerZ + 6,
                Blocks.YELLOW_WALL_BANNER.getDefaultState().with(WallBannerBlock.FACING, Direction.SOUTH));

        // Mobiliario de banqueta: bolardos, farola, bote de basura y maceteras
        for (int bx : new int[]{-3, 3}) {
            setSafe(world, chunkBox, this.centerX + bx, this.baseY + 1, this.centerZ + 6, Blocks.POLISHED_BLACKSTONE_WALL.getDefaultState());
            setSafe(world, chunkBox, this.centerX + bx, this.baseY + 2, this.centerZ + 6, Blocks.YELLOW_CARPET.getDefaultState());
        }
        for (int px : new int[]{-6, 6}) {
            setSafe(world, chunkBox, this.centerX + px, this.baseY + 1, this.centerZ + 5, stoneBricks);
            setSafe(world, chunkBox, this.centerX + px, this.baseY + 2, this.centerZ + 5, Blocks.POTTED_AZALEA_BUSH.getDefaultState());
        }
        setSafe(world, chunkBox, this.centerX + 7, this.baseY + 1, this.centerZ + 6, Blocks.CAULDRON.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 7, this.baseY + 2, this.centerZ + 6, Blocks.IRON_TRAPDOOR.getDefaultState());

        for (int ly = 1; ly <= 4; ly++) {
            setSafe(world, chunkBox, this.centerX - 8, this.baseY + ly, this.centerZ + 6, Blocks.STONE_BRICK_WALL.getDefaultState());
        }
        setSafe(world, chunkBox, this.centerX - 8, this.baseY + 5, this.centerZ + 6, smoothAndesite);
        setSafe(world, chunkBox, this.centerX - 7, this.baseY + 5, this.centerZ + 6, Blocks.IRON_BARS.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 7, this.baseY + 4, this.centerZ + 6,
                Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true));

        // Muro de refrigeradores al fondo (dx = -1..5, dz = -4..-3, cero bloques de hierro)
        BlockState invertedQuartzStair = Blocks.SMOOTH_QUARTZ_STAIRS.getDefaultState()
                .with(StairsBlock.FACING, Direction.NORTH)
                .with(StairsBlock.HALF, net.minecraft.block.enums.BlockHalf.TOP);
        for (int dx = -1; dx <= 5; dx++) {
            BlockState coldCore = (dx & 1) == 0 ? Blocks.PACKED_ICE.getDefaultState() : Blocks.BLUE_ICE.getDefaultState();
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 1, this.centerZ - 4, coldCore);
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 2, this.centerZ - 4, coldCore);
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 3, this.centerZ - 4, smoothAndesite);
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 1, this.centerZ - 3, glassPane);
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 2, this.centerZ - 3, glassPane);
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 3, this.centerZ - 3, invertedQuartzStair);
            if (dx == 0 || dx == 2 || dx == 4) {
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 4, this.centerZ - 3, Blocks.SEA_LANTERN.getDefaultState());
            }
        }

        // Mostrador en L de caja registradora (izquierda, acceso libre por dz = -2)
        for (int dx = -5; dx <= -2; dx++) {
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 1, this.centerZ + 1, redTerracotta);
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 2, this.centerZ + 1,
                    dx == -3 ? Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE.getDefaultState() : Blocks.WHITE_CARPET.getDefaultState());
        }
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 1, this.centerZ, redTerracotta);
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 1, this.centerZ - 1, redTerracotta);
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 1, this.centerZ - 2,
                Blocks.OAK_FENCE_GATE.getDefaultState().with(FenceGateBlock.FACING, Direction.EAST));

        // Góndola central de botanas (dx = 2, dz = -1..1)
        for (int dz = -1; dz <= 1; dz++) {
            setSafe(world, chunkBox, this.centerX + 2, this.baseY + 1, this.centerZ + dz, redTerracotta);
            setSafe(world, chunkBox, this.centerX + 2, this.baseY + 2, this.centerZ + dz,
                    dz == 0 ? Blocks.BOOKSHELF.getDefaultState() : quartzSlab);
        }
        setSafe(world, chunkBox, this.centerX + 2, this.baseY + 3, this.centerZ + 1, Blocks.DECORATED_POT.getDefaultState());

        // Barra derecha de Café Andatti y Vikingos (dx = 6, dz = -2..2)
        setSafe(world, chunkBox, this.centerX + 6, this.baseY + 1, this.centerZ - 2, redTerracotta);
        setSafe(world, chunkBox, this.centerX + 6, this.baseY + 2, this.centerZ - 2, Blocks.FLOWER_POT.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 6, this.baseY + 1, this.centerZ - 1,
                Blocks.SMOKER.getDefaultState().with(net.minecraft.block.SmokerBlock.FACING, Direction.WEST));
        setSafe(world, chunkBox, this.centerX + 6, this.baseY + 1, this.centerZ, Blocks.CAULDRON.getDefaultState());
        setSafe(world, chunkBox, this.centerX + 6, this.baseY + 1, this.centerZ + 1, smoothAndesite);
        setSafe(world, chunkBox, this.centerX + 6, this.baseY + 2, this.centerZ + 1, Blocks.WHITE_CARPET.getDefaultState());

        // Cofre de mostrador/snacks (stockRole = 0) y bodega trasera (stockRole = 1)
        placeLootContainer(world, chunkBox, this.centerX + 6, this.baseY + 1, this.centerZ + 2, Direction.WEST, random, true, 0);
        setSafe(world, chunkBox, this.centerX - 6, this.baseY + 1, this.centerZ - 3, Blocks.BARREL.getDefaultState());
        placeLootContainer(world, chunkBox, this.centerX - 5, this.baseY + 1, this.centerZ - 3, Direction.SOUTH, random, true, 1);

        ensureCajeroSpawned(world, chunkBox);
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
        BlockState apronSlab = Blocks.SMOOTH_SANDSTONE_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState spruceLog = Blocks.STRIPPED_SPRUCE_LOG.getDefaultState();
        BlockState spruceFence = Blocks.SPRUCE_FENCE.getDefaultState();
        BlockState spruceSlabTop = Blocks.SPRUCE_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.TOP);

        // Plataforma con faldón escalonado (dx = -9..9, dz = -7..9)
        buildLotFoundationAndApron(world, chunkBox, 9, -7, 9, cobblestone, apronSlab);

        // Piso: cocina limpia al norte, patio cálido de barro al sur y banqueta frontal
        for (int dx = -9; dx <= 9; dx++) {
            for (int dz = -7; dz <= 9; dz++) {
                int x = this.centerX + dx;
                int z = this.centerZ + dz;
                BlockState floor;
                if (Math.abs(dx) <= 7 && dz >= -6 && dz <= -1) {
                    floor = ((dx + dz) & 1) == 0 ? whiteTerracotta : smoothStone;
                } else if (dz >= 8 || Math.abs(dx) == 9 || dz == -7) {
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

        // Techo de cocina y chimenea extractora humeante (dx = -1..1, dz = -6)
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
        // Tiro de chimenea sobre el centro de la cocina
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

        // Trompo al Pastor icónico (carne adobada, piña superior y espetón metálico)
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

        // Cartel de menú luminoso sobre la viga de cocina
        placeWallSign(world, chunkBox, this.centerX, this.baseY + 4, this.centerZ, Direction.SOUTH,
                Blocks.DARK_OAK_WALL_SIGN, DyeColor.ORANGE,
                "TAQUERÍA URBANA", "Tacos al Pastor", "Brochetas al Carbón", "Salsas Frescas");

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
    }

    public void ensureCajeroSpawned(StructureWorldAccess world, BlockBox chunkBox) {
        if (this.variant != 0 || this.entitySpawned) {
            return;
        }
        BlockPos spawnPos = new BlockPos(this.centerX - 4, this.baseY + 1, this.centerZ);
        if (!chunkBox.contains(spawnPos)) {
            return;
        }
        ServerWorld sw = world.toServerWorld();
        if (sw != null) {
            Box checkBox = Box.from(new BlockBox(
                    this.centerX - 8, this.baseY - 1, this.centerZ - 6,
                    this.centerX + 8, this.baseY + 6, this.centerZ + 6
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
        BlockEntity be = world.getBlockEntity(pos);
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
                if (random.nextFloat() < 0.28F) {
                    placeInRandomEmptySlot(container, random, new ItemStack(ModItem.TACO_CARNE_ASADA, 1));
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
        if (world.getBlockEntity(pos) instanceof SignBlockEntity sign) {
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
