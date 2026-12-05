package pruebano1.modid.world;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LanternBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.entity.ChapitoEntity;
import pruebano1.modid.entity.MaduroEntity;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.entity.WhiteHousePrisonerEntity;
import pruebano1.modid.world.StoryProgressionState.StoryStep;

import java.util.List;
import java.util.UUID;

/** Gestión de estado y lógica del sistema. */
public final class WhiteHousePrisonManager {

    private static final int CELL_OFFSET_X = 31;
    private static final int CELL_OFFSET_Z = -21;
    private static final int HALF_SPAN = 3;

    private WhiteHousePrisonManager() {
    }

    /** Devuelve {@code true} cuando los jugadores ya completaron la reunión del Paso 21 en el Lobby. */
    public static boolean arePrisonerInteractionsUnlocked(@Nullable MinecraftServer server) {
        if (server == null) {
            return false;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        return story != null
                && story.getCurrentStep().ordinal() > StoryStep.TALK_LOBBY_POST_CASA_BLANCA.ordinal();
    }

    /**
     * Bloquea interacciones o tradeos con los prisioneros de La Casa Blanca antes de completar el Paso 21.
     *
     * @return {@code true} si la interacción fue bloqueada.
     */
    public static boolean tryBlockPrisonerInteraction(ServerPlayerEntity player, String prisonerDisplayName) {
        if (player == null) {
            return true;
        }
        if (StoryDialogueManager.isPlayerInStoryBox(player)) {
            return true;
        }
        MinecraftServer server = player.getServer();
        if (arePrisonerInteractionsUnlocked(server)) {
            return false;
        }
        StoryProgressionState story = server != null ? StoryProgressionState.get(server) : null;
        StoryStep current = story != null ? story.getCurrentStep() : null;
        player.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.NEUTRAL, 0.85F, 0.92F);

        String chatMsg;
        String actionBarMsg;
        if (current == StoryStep.RECRUIT_CHARLIE_KIRK) {
            chatMsg = "Aún no puedes tratar con " + prisonerDisplayName
                    + ". Primero hablen con Charlie Kirk y terminen la reunión en la azotea del Lobby (Paso 21). Pícale a la J para ver qué sigue.";
            actionBarMsg = "Primero habla con Charlie y termina la reunión del Lobby";
        } else if (current == StoryStep.TALK_LOBBY_POST_CASA_BLANCA) {
            chatMsg = "Aún no puedes tratar con " + prisonerDisplayName
                    + ". Terminen primero la reunión en la azotea del Lobby con Ziox y Charlie Kirk (Paso 21) para recibir las indicaciones.";
            actionBarMsg = "Termina primero la reunión del Lobby (Paso 21)";
        } else {
            chatMsg = "Aún no puedes tratar con " + prisonerDisplayName
                    + ". Avancen la historia hasta terminar la reunión en el Lobby tras La Casa Blanca (Paso 21).";
            actionBarMsg = "Termina primero la reunión del Lobby (Paso 21)";
        }
        player.sendMessage(Text.literal(chatMsg).formatted(Formatting.RED), false);
        player.sendMessage(Text.literal(actionBarMsg).formatted(Formatting.GOLD), true);
        return true;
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
        StoryProgressionState story = StoryProgressionState.get(overworld.getServer());
        boolean firstUnlock = !state.arePrisonsSpawned();

        int floorY = anchor.baseY();
        int westCenterX = anchor.centerX() - CELL_OFFSET_X;
        int eastCenterX = anchor.centerX() + CELL_OFFSET_X;
        int cellCenterZ = anchor.centerZ() + CELL_OFFSET_Z;

        buildPrisonCell(overworld, westCenterX, floorY, cellCenterZ);
        buildPrisonCell(overworld, eastCenterX, floorY, cellCenterZ);

        Box westBox = createCellBox(westCenterX, floorY, cellCenterZ);
        ChapitoEntity loadedChapito = findLoadedChapito(overworld, westBox, story != null ? story.getChapitoUuid() : null);
        if (loadedChapito != null) {
            if (story != null && (!story.isChapitoSpawned() || story.getChapitoUuid() == null || story.isChapitoPendingRespawn())) {
                story.setChapitoUuid(loadedChapito.getUuid());
            }
        } else if (story == null || !story.isChapitoSpawned() || story.getChapitoUuid() == null || story.isChapitoPendingRespawn()) {
            ChapitoEntity chapito = ModEntities.CHAPITO.create(overworld, SpawnReason.EVENT);
            if (chapito != null) {
                chapito.refreshPositionAndAngles(westCenterX + 0.5D, floorY + 1.0D, cellCenterZ + 0.5D, 0.0F, 0.0F);
                chapito.setHeadYaw(0.0F);
                chapito.setBodyYaw(0.0F);
                if (overworld.spawnEntity(chapito) && story != null) {
                    story.setChapitoUuid(chapito.getUuid());
                }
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

        WhiteHousePrisonerEntity loadedPiDidi = findLoadedPiDidi(overworld, eastBox, story != null ? story.getPiDidiUuid() : null);
        if (loadedPiDidi != null) {
            if (story != null && (!story.isPiDidiSpawned() || story.getPiDidiUuid() == null || story.isPiDidiPendingRespawn())) {
                story.setPiDidiUuid(loadedPiDidi.getUuid());
            }
        } else if (story == null || !story.isPiDidiSpawned() || story.getPiDidiUuid() == null || story.isPiDidiPendingRespawn()) {
            WhiteHousePrisonerEntity piDidi = ModEntities.PI_DIDI_PRISIONERO.create(overworld, SpawnReason.EVENT);
            if (piDidi != null) {
                piDidi.refreshPositionAndAngles(eastCenterX + 1.2D, floorY + 1.0D, cellCenterZ - 0.3D, 0.0F, 0.0F);
                piDidi.setHeadYaw(0.0F);
                piDidi.setBodyYaw(0.0F);
                if (overworld.spawnEntity(piDidi) && story != null) {
                    story.setPiDidiUuid(piDidi.getUuid());
                }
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

    @Nullable
    private static ChapitoEntity findLoadedChapito(ServerWorld overworld, Box fallbackBox, @Nullable UUID canonicalUuid) {
        if (canonicalUuid != null) {
            for (ServerWorld sw : overworld.getServer().getWorlds()) {
                Entity byUuid = sw.getEntity(canonicalUuid);
                if (byUuid instanceof ChapitoEntity c && c.isAlive()) {
                    return c;
                }
            }
        }
        List<ChapitoEntity> local = overworld.getEntitiesByClass(ChapitoEntity.class, fallbackBox, Entity::isAlive);
        if (!local.isEmpty()) {
            return local.get(0);
        }
        Box worldBox = new Box(-30_000_000.0D, -2048.0D, -30_000_000.0D, 30_000_000.0D, 2048.0D, 30_000_000.0D);
        for (ServerWorld sw : overworld.getServer().getWorlds()) {
            List<ChapitoEntity> found = sw.getEntitiesByClass(ChapitoEntity.class, worldBox, Entity::isAlive);
            if (!found.isEmpty()) {
                return found.get(0);
            }
        }
        return null;
    }

    @Nullable
    private static WhiteHousePrisonerEntity findLoadedPiDidi(ServerWorld overworld, Box fallbackBox, @Nullable UUID canonicalUuid) {
        if (canonicalUuid != null) {
            for (ServerWorld sw : overworld.getServer().getWorlds()) {
                Entity byUuid = sw.getEntity(canonicalUuid);
                if (byUuid instanceof WhiteHousePrisonerEntity p
                        && p.isAlive()
                        && p.getKind() == WhiteHousePrisonerEntity.Kind.PI_DIDI) {
                    return p;
                }
            }
        }
        List<WhiteHousePrisonerEntity> local = overworld.getEntitiesByClass(
                WhiteHousePrisonerEntity.class,
                fallbackBox,
                e -> e.isAlive() && e.getKind() == WhiteHousePrisonerEntity.Kind.PI_DIDI
        );
        if (!local.isEmpty()) {
            return local.get(0);
        }
        Box worldBox = new Box(-30_000_000.0D, -2048.0D, -30_000_000.0D, 30_000_000.0D, 2048.0D, 30_000_000.0D);
        for (ServerWorld sw : overworld.getServer().getWorlds()) {
            List<WhiteHousePrisonerEntity> found = sw.getEntitiesByClass(
                    WhiteHousePrisonerEntity.class,
                    worldBox,
                    e -> e.isAlive() && e.getKind() == WhiteHousePrisonerEntity.Kind.PI_DIDI
            );
            if (!found.isEmpty()) {
                return found.get(0);
            }
        }
        return null;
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
                            // Sección auxiliar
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
