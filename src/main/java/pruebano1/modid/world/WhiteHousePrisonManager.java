package pruebano1.modid.world;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LanternBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import pruebano1.modid.entity.ChapitoEntity;
import pruebano1.modid.entity.MaduroEntity;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.entity.WhiteHousePrisonerEntity;

/**
 * Construye y protege las dos celdas de prisión dentro de la Sala de Conferencias de La Casa Blanca
 * una vez que Charlie Kirk es derrotado:
 * - Celda Oeste (centro - 31): El Chapito (prisionero pacífico; futura misión secundaria).
 * - Celda Este (centro + 31): Maduro (mercader de Dólares -> Bolívares -> Salariado Mínimo) y Pi Didi Prisionero.
 */
public final class WhiteHousePrisonManager {

    private static final int CELL_OFFSET_X = 31;
    private static final int CELL_OFFSET_Z = -21;
    private static final int HALF_SPAN = 3;

    private WhiteHousePrisonManager() {
    }

    public static boolean ensurePrisonsSpawned(ServerWorld world) {
        if (world == null || world.getServer() == null) {
            return false;
        }
        ServerWorld overworld = world.getServer().getOverworld();
        if (overworld == null) {
            return false;
        }
        CasaBlancaStructure.WhiteHouseAnchor anchor = CasaBlancaStructure.getOrResolveUniqueAnchor(overworld);
        if (anchor == null) {
            return false;
        }

        CasaBlancaWorldState state = CasaBlancaWorldState.get(overworld);
        boolean firstUnlock = !state.arePrisonsSpawned();

        int floorY = anchor.baseY();
        int westCenterX = anchor.centerX() - CELL_OFFSET_X;
        int eastCenterX = anchor.centerX() + CELL_OFFSET_X;
        int cellCenterZ = anchor.centerZ() + CELL_OFFSET_Z;

        buildPrisonCell(overworld, westCenterX, floorY, cellCenterZ);
        buildPrisonCell(overworld, eastCenterX, floorY, cellCenterZ);

        Box westBox = createCellBox(westCenterX, floorY, cellCenterZ);
        if (overworld.getEntitiesByClass(ChapitoEntity.class, westBox, Entity::isAlive).isEmpty()) {
            ChapitoEntity chapito = ModEntities.CHAPITO.create(overworld, SpawnReason.EVENT);
            if (chapito != null) {
                chapito.refreshPositionAndAngles(westCenterX + 0.5D, floorY + 1.0D, cellCenterZ + 0.5D, 0.0F, 0.0F);
                chapito.setHeadYaw(0.0F);
                chapito.setBodyYaw(0.0F);
                overworld.spawnEntity(chapito);
            }
        }

        Box eastBox = createCellBox(eastCenterX, floorY, cellCenterZ);
        if (overworld.getEntitiesByClass(MaduroEntity.class, eastBox, Entity::isAlive).isEmpty()) {
            MaduroEntity maduro = ModEntities.MADURO.create(overworld, SpawnReason.EVENT);
            if (maduro != null) {
                maduro.refreshPositionAndAngles(eastCenterX - 0.8D, floorY + 1.0D, cellCenterZ + 0.8D, 0.0F, 0.0F);
                maduro.setHeadYaw(0.0F);
                maduro.setBodyYaw(0.0F);
                overworld.spawnEntity(maduro);
            }
        }

        if (overworld.getEntitiesByClass(
                WhiteHousePrisonerEntity.class,
                eastBox,
                e -> e.isAlive() && e.getKind() == WhiteHousePrisonerEntity.Kind.PI_DIDI
        ).isEmpty()) {
            WhiteHousePrisonerEntity piDidi = ModEntities.PI_DIDI_PRISIONERO.create(overworld, SpawnReason.EVENT);
            if (piDidi != null) {
                piDidi.refreshPositionAndAngles(eastCenterX + 1.2D, floorY + 1.0D, cellCenterZ - 0.3D, 0.0F, 0.0F);
                piDidi.setHeadYaw(0.0F);
                piDidi.setBodyYaw(0.0F);
                overworld.spawnEntity(piDidi);
            }
        }

        state.setPrisonsSpawned(true);

        if (firstUnlock) {
            overworld.playSound(null, westCenterX + 0.5D, floorY + 2.0D, cellCenterZ + 0.5D,
                    SoundEvents.BLOCK_IRON_DOOR_CLOSE, SoundCategory.BLOCKS, 1.3F, 0.75F);
            overworld.playSound(null, eastCenterX + 0.5D, floorY + 2.0D, cellCenterZ + 0.5D,
                    SoundEvents.BLOCK_IRON_DOOR_CLOSE, SoundCategory.BLOCKS, 1.3F, 0.75F);
            overworld.spawnParticles(ParticleTypes.END_ROD, westCenterX + 0.5D, floorY + 2.5D, cellCenterZ + 0.5D,
                    20, 1.8D, 1.2D, 1.8D, 0.03D);
            overworld.spawnParticles(ParticleTypes.END_ROD, eastCenterX + 0.5D, floorY + 2.5D, cellCenterZ + 0.5D,
                    20, 1.8D, 1.2D, 1.8D, 0.03D);

            Text announcement = Text.translatable("message.prueba_no1.white_house_prisons_unlocked")
                    .formatted(Formatting.GOLD);
            for (ServerPlayerEntity player : overworld.getPlayers()) {
                if (CasaBlancaStructure.isPosInCasaBlanca(overworld, player.getBlockPos())) {
                    player.sendMessage(announcement, false);
                }
            }
        }
        return true;
    }

    public static boolean isProtectedPrisonBlock(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null || world.getRegistryKey() != World.OVERWORLD) {
            return false;
        }
        CasaBlancaWorldState state = CasaBlancaWorldState.get(world);
        if (!state.arePrisonsSpawned()) {
            return false;
        }
        CasaBlancaStructure.WhiteHouseAnchor anchor = CasaBlancaStructure.getOrResolveUniqueAnchor(world);
        if (anchor == null) {
            return false;
        }
        int floorY = anchor.baseY();
        if (pos.getY() < floorY || pos.getY() > floorY + 5) {
            return false;
        }
        int cellCenterZ = anchor.centerZ() + CELL_OFFSET_Z;
        if (Math.abs(pos.getZ() - cellCenterZ) > HALF_SPAN) {
            return false;
        }
        int westCenterX = anchor.centerX() - CELL_OFFSET_X;
        int eastCenterX = anchor.centerX() + CELL_OFFSET_X;
        return Math.abs(pos.getX() - westCenterX) <= HALF_SPAN
                || Math.abs(pos.getX() - eastCenterX) <= HALF_SPAN;
    }

    private static Box createCellBox(int centerX, int floorY, int centerZ) {
        return new Box(
                centerX - HALF_SPAN, floorY, centerZ - HALF_SPAN,
                centerX + HALF_SPAN + 1, floorY + 5, centerZ + HALF_SPAN + 1
        );
    }

    private static void buildPrisonCell(ServerWorld world, int centerX, int floorY, int centerZ) {
        BlockState blackstone = Blocks.POLISHED_BLACKSTONE_BRICKS.getDefaultState();
        BlockState bars = Blocks.IRON_BARS.getDefaultState();
        BlockState air = Blocks.AIR.getDefaultState();
        BlockPos.Mutable mutable = new BlockPos.Mutable();

        // Primero limpia el interior y construye suelo, techo y muros sólidos
        for (int dy = 0; dy <= 5; dy++) {
            int wy = floorY + dy;
            for (int dx = -HALF_SPAN; dx <= HALF_SPAN; dx++) {
                int wx = centerX + dx;
                for (int dz = -HALF_SPAN; dz <= HALF_SPAN; dz++) {
                    int wz = centerZ + dz;
                    mutable.set(wx, wy, wz);
                    boolean isPerimeterX = Math.abs(dx) == HALF_SPAN;
                    boolean isBackWall = dz == -HALF_SPAN;
                    boolean isFrontWall = dz == HALF_SPAN;

                    if (dy == 0 || dy == 5) {
                        world.setBlockState(mutable, blackstone, Block.NOTIFY_ALL);
                    } else if (isBackWall || isPerimeterX) {
                        world.setBlockState(mutable, blackstone, Block.NOTIFY_ALL);
                    } else if (isFrontWall) {
                        if (dy == 4) {
                            world.setBlockState(mutable, blackstone, Block.NOTIFY_ALL);
                        } else if (Math.abs(dx) <= 1 && dy == 2) {
                            // Ventanilla 3x1 a la altura del rostro para comerciar/interactuar sin obstáculos
                            world.setBlockState(mutable, air, Block.NOTIFY_ALL);
                        } else {
                            world.setBlockState(mutable, bars, Block.NOTIFY_ALL);
                        }
                    } else {
                        world.setBlockState(mutable, air, Block.NOTIFY_ALL);
                    }
                }
            }
        }

        // Farol colgante en el centro del techo de la celda
        BlockPos lanternPos = new BlockPos(centerX, floorY + 4, centerZ);
        world.setBlockState(lanternPos, Blocks.LANTERN.getDefaultState().with(LanternBlock.HANGING, true), Block.NOTIFY_ALL);
    }
}
