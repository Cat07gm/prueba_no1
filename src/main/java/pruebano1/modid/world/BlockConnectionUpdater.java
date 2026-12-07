package pruebano1.modid.world;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.HorizontalConnectingBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.WallBlock;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;
import pruebano1.modid.block.CasinoSofaBlock;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Recalcula conexiones vecinas de ventanas, muros, vallas, escaleras y sofás en chunks ya cargados. */
public final class BlockConnectionUpdater {

    private static final int UPDATE_FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS;
    private static final int NON_OP_COOLDOWN_TICKS = 200;
    private static final int MAX_OP_CHUNK_RADIUS = 32;
    private static final int MAX_NON_OP_CHUNK_RADIUS = 2;
    private static final Direction[] UPDATE_DIRECTIONS = {
            Direction.NORTH,
            Direction.SOUTH,
            Direction.EAST,
            Direction.WEST,
            Direction.UP,
            Direction.DOWN
    };
    private static final Map<UUID, Long> LAST_USE_WORLD_TICK = new ConcurrentHashMap<>();

    public record RefreshResult(int scannedChunks, int updatedBlocks) {
    }

    private BlockConnectionUpdater() {
    }

    public static void clearServerCaches() {
        LAST_USE_WORLD_TICK.clear();
    }

    public static void registerCommands(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(
                CommandManager.literal("actualizarbloques")
                        .executes(ctx -> executeFromCommand(ctx.getSource(), 0))
                        .then(CommandManager.argument("radioChunks", IntegerArgumentType.integer(1, MAX_OP_CHUNK_RADIUS))
                                .executes(ctx -> executeFromCommand(
                                        ctx.getSource(),
                                        IntegerArgumentType.getInteger(ctx, "radioChunks")
                                ))
                        )
        );
    }

    public static void handleClientRequest(ServerPlayerEntity player, int requestedRadius) {
        if (player == null) {
            return;
        }
        executeForPlayer(player, requestedRadius);
    }

    private static int executeFromCommand(ServerCommandSource source, int requestedRadius) {
        if (source == null) {
            return 0;
        }
        if (source.getEntity() instanceof ServerPlayerEntity player) {
            return executeForPlayer(player, requestedRadius);
        }
        ServerWorld world = source.getWorld();
        if (world == null || source.getServer() == null) {
            return 0;
        }
        int serverView = Math.max(2, source.getServer().getPlayerManager().getViewDistance());
        int radius = MathHelper.clamp(requestedRadius > 0 ? requestedRadius : serverView, 1, MAX_OP_CHUNK_RADIUS);
        ChunkPos center = ChunkPos.fromRegion(0, 0);
        if (source.getPosition() != null) {
            BlockPos bp = BlockPos.ofFloored(source.getPosition());
            center = new ChunkPos(bp);
        }
        RefreshResult result = refreshLoadedBlocksAround(world, center, radius);
        source.sendFeedback(
                () -> Text.literal("Bloques actualizados: " + result.updatedBlocks()
                                + " en " + result.scannedChunks() + " chunks cargados (radio " + radius + ").")
                        .formatted(result.updatedBlocks() > 0 ? Formatting.GREEN : Formatting.YELLOW),
                false
        );
        return result.updatedBlocks();
    }

    public static int executeForPlayer(ServerPlayerEntity player, int requestedRadius) {
        MinecraftServer server = player.getServer();
        ServerWorld world = player.getServerWorld();
        if (server == null || world == null) {
            return 0;
        }

        if (!player.hasPermissionLevel(2)) {
            long now = world.getTime();
            Long lastTick = LAST_USE_WORLD_TICK.get(player.getUuid());
            if (lastTick != null && now - lastTick < NON_OP_COOLDOWN_TICKS) {
                long remainingSeconds = Math.max(1L, (NON_OP_COOLDOWN_TICKS - (now - lastTick) + 19L) / 20L);
                player.sendMessage(
                        Text.literal("Espera " + remainingSeconds + "s antes de volver a actualizar los bloques.")
                                .formatted(Formatting.YELLOW),
                        false
                );
                return 0;
            }
            LAST_USE_WORLD_TICK.put(player.getUuid(), now);
        }

        int serverView = Math.max(2, server.getPlayerManager().getViewDistance());
        int maxAllowed = player.hasPermissionLevel(2)
                ? MAX_OP_CHUNK_RADIUS
                : MAX_NON_OP_CHUNK_RADIUS;
        int defaultRadius = player.hasPermissionLevel(2)
                ? Math.max(player.getViewDistance(), serverView)
                : MAX_NON_OP_CHUNK_RADIUS;
        int radius = MathHelper.clamp(requestedRadius > 0 ? requestedRadius : defaultRadius, 1, maxAllowed);

        RefreshResult result = refreshLoadedBlocksAround(world, player.getChunkPos(), radius);
        if (result.updatedBlocks() > 0) {
            player.sendMessage(
                    Text.literal("Reconectados " + result.updatedBlocks() + " bloques en "
                                    + result.scannedChunks() + " chunks renderizados (radio " + radius + ").")
                            .formatted(Formatting.GREEN),
                    false
            );
            player.playSoundToPlayer(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.65F, 1.15F);
        } else {
            player.sendMessage(
                    Text.literal("Todos los bloques conectables en los " + result.scannedChunks()
                                    + " chunks cargados (radio " + radius + ") ya estaban actualizados.")
                            .formatted(Formatting.YELLOW),
                    false
            );
            player.playSoundToPlayer(SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 0.45F, 1.0F);
        }
        return result.updatedBlocks();
    }

    public static boolean isConnectableBlock(BlockState state) {
        if (state == null || state.isAir()) {
            return false;
        }
        Block block = state.getBlock();
        return block instanceof HorizontalConnectingBlock
                || block instanceof WallBlock
                || block instanceof FenceGateBlock
                || block instanceof StairsBlock
                || block instanceof CasinoSofaBlock;
    }

    public static RefreshResult refreshLoadedBlocksAround(ServerWorld world, ChunkPos centerChunk, int chunkRadius) {
        int scannedChunks = 0;
        LongOpenHashSet updatedPositions = new LongOpenHashSet();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        BlockPos.Mutable neighborPos = new BlockPos.Mutable();

        for (int cx = centerChunk.x - chunkRadius; cx <= centerChunk.x + chunkRadius; cx++) {
            for (int cz = centerChunk.z - chunkRadius; cz <= centerChunk.z + chunkRadius; cz++) {
                WorldChunk chunk = world.getChunkManager().getWorldChunk(cx, cz);
                if (chunk == null) {
                    continue;
                }
                scannedChunks++;

                boolean northLoaded = world.getChunkManager().getWorldChunk(cx, cz - 1) != null;
                boolean southLoaded = world.getChunkManager().getWorldChunk(cx, cz + 1) != null;
                boolean eastLoaded = world.getChunkManager().getWorldChunk(cx + 1, cz) != null;
                boolean westLoaded = world.getChunkManager().getWorldChunk(cx - 1, cz) != null;

                int baseX = cx << 4;
                int baseZ = cz << 4;
                ChunkSection[] sections = chunk.getSectionArray();
                for (int secIdx = sections.length - 1; secIdx >= 0; secIdx--) {
                    ChunkSection section = sections[secIdx];
                    if (section == null || section.isEmpty() || !section.hasAny(BlockConnectionUpdater::isConnectableBlock)) {
                        continue;
                    }
                    int baseY = chunk.sectionIndexToCoord(secIdx) << 4;
                    for (int ly = 15; ly >= 0; ly--) {
                        for (int lx = 0; lx < 16; lx++) {
                            if ((lx == 0 && !westLoaded) || (lx == 15 && !eastLoaded)) {
                                continue;
                            }
                            for (int lz = 0; lz < 16; lz++) {
                                if ((lz == 0 && !northLoaded) || (lz == 15 && !southLoaded)) {
                                    continue;
                                }
                                BlockState state = section.getBlockState(lx, ly, lz);
                                if (!isConnectableBlock(state)) {
                                    continue;
                                }
                                pos.set(baseX + lx, baseY + ly, baseZ + lz);
                                BlockState updated = recomputeConnectedState(world, pos, state, neighborPos);
                                if (updated != state && updated.getBlock() == state.getBlock()) {
                                    world.setBlockState(pos, updated, UPDATE_FLAGS);
                                    updatedPositions.add(pos.asLong());
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!updatedPositions.isEmpty()) {
            int minY = world.getBottomY();
            int maxY = world.getTopYInclusive();
            LongOpenHashSet secondPassTargets = new LongOpenHashSet(updatedPositions.size() * 2);
            LongIterator it = updatedPositions.iterator();
            while (it.hasNext()) {
                long packed = it.nextLong();
                secondPassTargets.add(packed);
                pos.set(packed);
                for (Direction dir : UPDATE_DIRECTIONS) {
                    neighborPos.set(pos, dir);
                    int ny = neighborPos.getY();
                    if (ny < minY || ny > maxY) {
                        continue;
                    }
                    if (areHorizontalNeighborsLoaded(world, neighborPos)) {
                        secondPassTargets.add(neighborPos.asLong());
                    }
                }
            }

            LongIterator pass2It = secondPassTargets.iterator();
            while (pass2It.hasNext()) {
                long packed = pass2It.nextLong();
                pos.set(packed);
                if (!areHorizontalNeighborsLoaded(world, pos)) {
                    continue;
                }
                BlockState state = world.getBlockState(pos);
                if (!isConnectableBlock(state)) {
                    continue;
                }
                BlockState updated = recomputeConnectedState(world, pos, state, neighborPos);
                if (updated != state && updated.getBlock() == state.getBlock()) {
                    world.setBlockState(pos, updated, UPDATE_FLAGS);
                    updatedPositions.add(packed);
                }
            }
        }

        return new RefreshResult(scannedChunks, updatedPositions.size());
    }

    private static BlockState recomputeConnectedState(
            ServerWorld world,
            BlockPos pos,
            BlockState state,
            BlockPos.Mutable neighborPos
    ) {
        int minY = world.getBottomY();
        int maxY = world.getTopYInclusive();
        BlockState current = state;
        for (Direction dir : UPDATE_DIRECTIONS) {
            neighborPos.set(pos, dir);
            int ny = neighborPos.getY();
            if (ny < minY || ny > maxY || !world.isChunkLoaded(neighborPos.getX() >> 4, neighborPos.getZ() >> 4)) {
                continue;
            }
            BlockState next = current.getStateForNeighborUpdate(
                    world,
                    world,
                    pos,
                    dir,
                    neighborPos,
                    world.getBlockState(neighborPos),
                    world.getRandom()
            );
            if (next != null && next.getBlock() == state.getBlock()) {
                current = next;
            }
        }
        return current;
    }

    private static boolean areHorizontalNeighborsLoaded(ServerWorld world, BlockPos pos) {
        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        if (world.getChunkManager().getWorldChunk(cx, cz) == null) {
            return false;
        }
        int lx = pos.getX() & 15;
        int lz = pos.getZ() & 15;
        if (lz == 0 && world.getChunkManager().getWorldChunk(cx, cz - 1) == null) {
            return false;
        }
        if (lz == 15 && world.getChunkManager().getWorldChunk(cx, cz + 1) == null) {
            return false;
        }
        if (lx == 0 && world.getChunkManager().getWorldChunk(cx - 1, cz) == null) {
            return false;
        }
        if (lx == 15 && world.getChunkManager().getWorldChunk(cx + 1, cz) == null) {
            return false;
        }
        return true;
    }
}
