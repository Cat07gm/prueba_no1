package pruebano1.modid.world;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.LanternBlock;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.structure.StructureContext;
import net.minecraft.structure.StructurePiece;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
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

/** Generación y estructura del mundo. */
public class ModernEstablishmentPiece extends StructurePiece {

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
                new BlockBox(centerX - 9, baseY - 5, centerZ - 9, centerX + 9, baseY + 9, centerZ + 9)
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
        if (this.variant == 0) {
            generateOxxo(world, chunkBox, random);
        } else {
            generateTaqueria(world, chunkBox, random);
        }
    }

    private void generateOxxo(StructureWorldAccess world, BlockBox chunkBox, Random random) {
        int rx = 7;
        int rz = 6;
        // Cimientos y piso de loseta ajedrezada
        for (int dx = -rx; dx <= rx; dx++) {
            for (int dz = -rz; dz <= rz; dz++) {
                int x = this.centerX + dx;
                int z = this.centerZ + dz;
                for (int dy = -5; dy < 0; dy++) {
                    setSafe(world, chunkBox, x, this.baseY + dy, z, Blocks.SMOOTH_STONE.getDefaultState());
                }
                boolean inside = Math.abs(dx) <= 6 && Math.abs(dz) <= 4;
                BlockState floor = inside
                        ? (((dx + dz) & 1) == 0 ? Blocks.WHITE_CONCRETE.getDefaultState() : Blocks.LIGHT_GRAY_CONCRETE.getDefaultState())
                        : Blocks.STONE_BRICKS.getDefaultState();
                setSafe(world, chunkBox, x, this.baseY, z, floor);
                for (int dy = 1; dy <= 7; dy++) {
                    setSafe(world, chunkBox, x, this.baseY + dy, z, Blocks.AIR.getDefaultState());
                }
            }
        }

        // Sección auxiliar
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                boolean wall = Math.abs(dx) == 6 || Math.abs(dz) == 4;
                if (!wall) {
                    continue;
                }
                int x = this.centerX + dx;
                int z = this.centerZ + dz;
                boolean entrance = (dz == 4 && Math.abs(dx) <= 1);
                boolean frontGlass = (dz == 4 && Math.abs(dx) >= 2 && Math.abs(dx) <= 4);

                for (int dy = 1; dy <= 4; dy++) {
                    if (entrance && dy <= 3) {
                        continue;
                    }
                    if (dy == 4 && dz == 4) {
                        BlockState stripe = (Math.abs(dx) <= 3)
                                ? Blocks.YELLOW_CONCRETE.getDefaultState()
                                : Blocks.RED_CONCRETE.getDefaultState();
                        setSafe(world, chunkBox, x, this.baseY + dy, z, stripe);
                        setSafe(world, chunkBox, x, this.baseY + dy + 1, z, Blocks.RED_CONCRETE.getDefaultState());
                    } else if (frontGlass && (dy == 2 || dy == 3)) {
                        setSafe(world, chunkBox, x, this.baseY + dy, z, Blocks.GLASS_PANE.getDefaultState());
                    } else {
                        setSafe(world, chunkBox, x, this.baseY + dy, z,
                                dy == 1 ? Blocks.RED_CONCRETE.getDefaultState() : Blocks.WHITE_CONCRETE.getDefaultState());
                    }
                }
            }
        }

        // Techo con iluminación
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                int x = this.centerX + dx;
                int z = this.centerZ + dz;
                boolean lamp = (Math.abs(dx) == 3 && dz == 0) || (dx == 0 && dz == 0);
                setSafe(world, chunkBox, x, this.baseY + 5, z,
                        lamp ? Blocks.SEA_LANTERN.getDefaultState() : Blocks.SMOOTH_STONE_SLAB.getDefaultState());
            }
        }

        // Mostrador de caja y área de café Andatti
        for (int dx = -5; dx <= -2; dx++) {
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 1, this.centerZ - 1, Blocks.RED_TERRACOTTA.getDefaultState());
        }
        setSafe(world, chunkBox, this.centerX - 5, this.baseY + 1, this.centerZ - 2, Blocks.RED_TERRACOTTA.getDefaultState());
        setSafe(world, chunkBox, this.centerX - 2, this.baseY + 1, this.centerZ - 2, Blocks.SMOKER.getDefaultState());

        // Refrigeradores al fondo
        for (int dx = 1; dx <= 5; dx++) {
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 1, this.centerZ - 3, Blocks.BLUE_ICE.getDefaultState());
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 2, this.centerZ - 3, Blocks.LIGHT_BLUE_STAINED_GLASS.getDefaultState());
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 3, this.centerZ - 3, Blocks.IRON_BLOCK.getDefaultState());
        }

        // Configuración de botín
        placeLootChest(world, chunkBox, this.centerX - 4, this.baseY + 1, this.centerZ - 3, Direction.SOUTH, random, true);
        placeLootChest(world, chunkBox, this.centerX + 4, this.baseY + 1, this.centerZ + 1, Direction.WEST, random, true);

        // Sección auxiliar
        if (!this.entitySpawned) {
            BlockPos spawnPos = new BlockPos(this.centerX - 4, this.baseY + 1, this.centerZ - 2);
            if (chunkBox.contains(spawnPos)) {
                CajeroOxxoEntity cajero = ModEntities.CAJERO_OXXO.create(world.toServerWorld(), SpawnReason.STRUCTURE);
                if (cajero != null) {
                    cajero.anchorAtStore(new Vec3d(spawnPos.getX() + 0.5D, spawnPos.getY(), spawnPos.getZ() + 0.5D), 0.0F);
                    world.spawnEntityAndPassengers(cajero);
                    this.entitySpawned = true;
                }
            }
        }
    }

    private void generateTaqueria(StructureWorldAccess world, BlockBox chunkBox, Random random) {
        int rx = 6;
        int rz = 6;
        // Terraza de ladrillo y piso cálido
        for (int dx = -rx; dx <= rx; dx++) {
            for (int dz = -rz; dz <= rz; dz++) {
                int x = this.centerX + dx;
                int z = this.centerZ + dz;
                for (int dy = -5; dy < 0; dy++) {
                    setSafe(world, chunkBox, x, this.baseY + dy, z, Blocks.COBBLESTONE.getDefaultState());
                }
                BlockState floor = (Math.abs(dx) <= 4 && Math.abs(dz) <= 4)
                        ? Blocks.TERRACOTTA.getDefaultState()
                        : Blocks.BRICKS.getDefaultState();
                setSafe(world, chunkBox, x, this.baseY, z, floor);
                for (int dy = 1; dy <= 6; dy++) {
                    setSafe(world, chunkBox, x, this.baseY + dy, z, Blocks.AIR.getDefaultState());
                }
            }
        }

        // Postes de esquina y barra trasera
        int[][] posts = {{-5, -5}, {5, -5}, {-5, 5}, {5, 5}};
        for (int[] p : posts) {
            for (int dy = 1; dy <= 4; dy++) {
                setSafe(world, chunkBox, this.centerX + p[0], this.baseY + dy, this.centerZ + p[1], Blocks.STRIPPED_OAK_LOG.getDefaultState());
            }
            setSafe(world, chunkBox, this.centerX + p[0], this.baseY + 3, this.centerZ + p[1] + (p[1] < 0 ? 1 : -1),
                    Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true));
        }

        // Toldo rayado rojo/blanco/amarillo
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                BlockState canopy = switch (Math.floorMod(dx, 3)) {
                    case 0 -> Blocks.RED_WOOL.getDefaultState();
                    case 1 -> Blocks.WHITE_WOOL.getDefaultState();
                    default -> Blocks.ORANGE_WOOL.getDefaultState();
                };
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 5, this.centerZ + dz, canopy);
            }
        }

        // Barra de taquero y parrilla al fondo (z = -3..-4)
        for (int dx = -4; dx <= 4; dx++) {
            setSafe(world, chunkBox, this.centerX + dx, this.baseY + 1, this.centerZ - 2, Blocks.POLISHED_GRANITE.getDefaultState());
            if (Math.abs(dx) <= 1) {
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 1, this.centerZ - 4, Blocks.SMOKER.getDefaultState());
            } else {
                setSafe(world, chunkBox, this.centerX + dx, this.baseY + 1, this.centerZ - 4, Blocks.BRICKS.getDefaultState());
            }
        }
        setSafe(world, chunkBox, this.centerX, this.baseY + 2, this.centerZ - 4, Blocks.CRAFTING_TABLE.getDefaultState());

        // Mesas y bancos de madera al frente
        for (int sx : new int[]{-3, 3}) {
            setSafe(world, chunkBox, this.centerX + sx, this.baseY + 1, this.centerZ + 2, Blocks.OAK_FENCE.getDefaultState());
            setSafe(world, chunkBox, this.centerX + sx, this.baseY + 2, this.centerZ + 2, Blocks.OAK_PRESSURE_PLATE.getDefaultState());
            setSafe(world, chunkBox, this.centerX + sx - 1, this.baseY + 1, this.centerZ + 2, Blocks.OAK_STAIRS.getDefaultState());
            setSafe(world, chunkBox, this.centerX + sx + 1, this.baseY + 1, this.centerZ + 2, Blocks.OAK_STAIRS.getDefaultState());
        }

        // 2 Cofres con tacos, ingredientes y utilidad de viaje
        placeLootChest(world, chunkBox, this.centerX - 3, this.baseY + 1, this.centerZ - 3, Direction.SOUTH, random, false);
        placeLootChest(world, chunkBox, this.centerX + 3, this.baseY + 1, this.centerZ - 3, Direction.SOUTH, random, false);
    }

    private static void placeLootChest(
            StructureWorldAccess world,
            BlockBox chunkBox,
            int x, int y, int z,
            Direction facing,
            Random random,
            boolean isOxxo
    ) {
        BlockPos pos = new BlockPos(x, y, z);
        if (!chunkBox.contains(pos)) {
            return;
        }
        world.setBlockState(pos, Blocks.CHEST.getDefaultState().with(ChestBlock.FACING, facing), BUILD_FLAGS);
        if (world.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            int idx = 0;
            if (isOxxo) {
                chest.setStack(idx++, new ItemStack(ModItem.HOTDOG_VIKINGO, 2 + random.nextInt(3)));
                chest.setStack(idx++, new ItemStack(ModItem.CAFE_ANDATTI, 1 + random.nextInt(3)));
                chest.setStack(idx++, new ItemStack(ModItem.SOPA_MARUCHAN, 2 + random.nextInt(3)));
                chest.setStack(idx++, new ItemStack(ModItem.REFRESCO_LATA, 2 + random.nextInt(4)));
                chest.setStack(idx++, new ItemStack(ModItem.DONA_GLASEADA, 2 + random.nextInt(3)));
                chest.setStack(idx++, new ItemStack(ModItem.BOTIQUIN_TACTICO, 1 + (random.nextBoolean() ? 1 : 0)));
                if (random.nextFloat() < 0.65F) chest.setStack(idx++, new ItemStack(ModItem.CAPSULA_RETORNO, 1));
                if (random.nextFloat() < 0.55F) chest.setStack(idx++, new ItemStack(ModItem.RADAR_ESTRUCTURAS, 1));
            } else {
                chest.setStack(idx++, new ItemStack(ModItem.TACO_CARNE_ASADA, 2 + random.nextInt(3)));
                chest.setStack(idx++, new ItemStack(ModItem.BROCHETA_ASADA, 2 + random.nextInt(3)));
                chest.setStack(idx++, new ItemStack(ModItem.AGUACATE, 2 + random.nextInt(3)));
                chest.setStack(idx++, new ItemStack(ModItem.LIMON, 2 + random.nextInt(3)));
                chest.setStack(idx++, new ItemStack(ModItem.PAPAS_FRITAS, 2 + random.nextInt(4)));
                chest.setStack(idx++, new ItemStack(ModItem.REFRESCO_LATA, 2 + random.nextInt(3)));
                if (random.nextFloat() < 0.55F) chest.setStack(idx++, new ItemStack(ModItem.GANCHO_IMPULSO, 1));
                if (random.nextFloat() < 0.45F) chest.setStack(idx++, new ItemStack(ModItem.KIT_TUNEO_MOTO, 1));
            }
            chest.setStack(idx++, new ItemStack(ModItem.TONY_COIN, 3 + random.nextInt(5)));
            if (random.nextFloat() < 0.40F) {
                chest.setStack(idx++, new ItemStack(ModItem.MANZANA_ESMERALDA, 1));
            }
            if (random.nextFloat() < 0.65F) {
                chest.setStack(idx++, new ItemStack(Items.EMERALD, 3 + random.nextInt(6)));
            }
            chest.setStack(idx, new ItemStack(Items.IRON_INGOT, 4 + random.nextInt(7)));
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
