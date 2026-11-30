package pruebano1.modid.world;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FallingBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.nbt.*;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.WorldView;
import pruebano1.modid.Prueba_no1;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Sistema que permite al jugador modificar cualquier construcción de la Isla Penstein dentro del juego
 * y guardar sus cambios con el comando "/islapenstein guardar", incluyendo el contenido de cofres,
 * barriles, carteles y tablas de botín, para que aparezcan automáticamente en cada nuevo spawneo de la dungeon.
 */
public class IslaPensteinCustomEdits {

    public static final int MIN_SAVE_Y = 60;
    public static final int MAX_SAVE_Y = 104;
    private static final int Y_COUNT = MAX_SAVE_Y - MIN_SAVE_Y + 1;
    private static final int PLACE_FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS;

    // Mapa en memoria: clave "(relChunkX)_(relChunkZ)" -> datos comprimidos del chunk con bloques y BlockEntities (cofres, etc.)
    private static final Map<String, SavedChunkData> SAVED_CHUNKS = new ConcurrentHashMap<>();
    private static volatile boolean initialized = false;

    public record SavedBlockEntity(int relX, int y, int relZ, NbtCompound nbt) {}

    public record SavedChunkData(
            List<NbtCompound> paletteNbt,
            List<BlockState> decodedPalette,
            int[] blockIndices,
            List<SavedBlockEntity> blockEntities
    ) {}

    private static String chunkKey(int relChunkX, int relChunkZ) {
        return relChunkX + "_" + relChunkZ;
    }

    public static void ensureLoaded() {
        if (initialized) {
            return;
        }
        synchronized (IslaPensteinCustomEdits.class) {
            if (initialized) {
                return;
            }
            reloadFromDisk();
            initialized = true;
        }
    }

    private static List<BlockState> decodeAndSanitizePalette(List<NbtCompound> paletteNbt) {
        RegistryEntryLookup<Block> blockLookup = Registries.BLOCK;
        List<BlockState> decoded = new ArrayList<>(paletteNbt.size());
        for (NbtCompound stateNbt : paletteNbt) {
            BlockState state = NbtHelper.toBlockState(blockLookup, stateNbt);
            if (state.getBlock() instanceof LeavesBlock
                    && state.contains(LeavesBlock.PERSISTENT)
                    && !state.get(LeavesBlock.PERSISTENT)) {
                state = state.with(LeavesBlock.PERSISTENT, true);
            }
            decoded.add(state);
        }
        return decoded;
    }

    static boolean isVanillaLootContainer(BlockEntity be) {
        return be instanceof LootableContainerBlockEntity container
                && container.getLootTable() != null
                && "minecraft".equals(container.getLootTable().getValue().getNamespace());
    }

    static boolean stripVanillaLootBeIfPresent(
            NbtCompound beCompound,
            List<NbtCompound> palette,
            int[] indices,
            String yKey,
            int minY,
            int yCount
    ) {
        NbtCompound data = beCompound.getCompound("data");
        if (!data.contains("LootTable", NbtElement.STRING_TYPE)
                || !data.getString("LootTable").startsWith("minecraft:")) {
            return false;
        }
        if (indices.length == 16 * 16 * yCount) {
            int lx = beCompound.getInt("x");
            int yVal = beCompound.getInt(yKey);
            int lz = beCompound.getInt("z");
            if (lx >= 0 && lx < 16 && lz >= 0 && lz < 16 && yVal >= minY && yVal < minY + yCount) {
                int airIdx = -1;
                for (int i = 0; i < palette.size(); i++) {
                    if ("minecraft:air".equals(palette.get(i).getString("Name"))) {
                        airIdx = i;
                        break;
                    }
                }
                if (airIdx < 0) {
                    airIdx = palette.size();
                    palette.add(NbtHelper.fromBlockState(Blocks.AIR.getDefaultState()));
                }
                indices[(lx * 16 + lz) * yCount + (yVal - minY)] = airIdx;
            }
        }
        return true;
    }

    public static synchronized int reloadFromDisk() {
        SAVED_CHUNKS.clear();
        try {
            Path devResourcePath = Paths.get("..", "src", "main", "resources", "assets", Prueba_no1.MOD_ID, "isla_penstein_custom.nbt");
            Path configPath = FabricLoader.getInstance().getConfigDir().resolve("isla_penstein_custom.nbt");

            NbtCompound root = null;
            if (Files.exists(configPath)) {
                root = NbtIo.readCompressed(configPath, NbtSizeTracker.ofUnlimitedBytes());
            } else if (Files.exists(devResourcePath)) {
                root = NbtIo.readCompressed(devResourcePath, NbtSizeTracker.ofUnlimitedBytes());
            } else {
                try (InputStream in = IslaPensteinCustomEdits.class.getResourceAsStream("/assets/" + Prueba_no1.MOD_ID + "/isla_penstein_custom.nbt")) {
                    if (in != null) {
                        root = NbtIo.readCompressed(in, NbtSizeTracker.ofUnlimitedBytes());
                    }
                }
            }

            if (root != null && root.contains("Chunks", NbtElement.COMPOUND_TYPE)) {
                NbtCompound chunksTag = root.getCompound("Chunks");
                for (String key : chunksTag.getKeys()) {
                    NbtCompound cTag = chunksTag.getCompound(key);
                    NbtList palList = cTag.getList("Palette", NbtElement.COMPOUND_TYPE);
                    List<NbtCompound> palette = new ArrayList<>(palList.size());
                    for (int i = 0; i < palList.size(); i++) {
                        palette.add(palList.getCompound(i));
                    }
                    int[] indices = cTag.getIntArray("Blocks");

                    List<SavedBlockEntity> beList = new ArrayList<>();
                    if (cTag.contains("BlockEntities", NbtElement.LIST_TYPE)) {
                        NbtList beNbtList = cTag.getList("BlockEntities", NbtElement.COMPOUND_TYPE);
                        for (int i = 0; i < beNbtList.size(); i++) {
                            NbtCompound beCompound = beNbtList.getCompound(i);
                            if (stripVanillaLootBeIfPresent(beCompound, palette, indices, "y", MIN_SAVE_Y, Y_COUNT)) {
                                continue;
                            }
                            beList.add(new SavedBlockEntity(
                                    beCompound.getInt("x"),
                                    beCompound.getInt("y"),
                                    beCompound.getInt("z"),
                                    beCompound.getCompound("data")
                            ));
                        }
                    }

                    if (indices.length == 16 * 16 * Y_COUNT) {
                        List<BlockState> decodedPalette = decodeAndSanitizePalette(palette);
                        SAVED_CHUNKS.put(key, new SavedChunkData(palette, decodedPalette, indices, beList));
                    }
                }
                Prueba_no1.LOGGER.info("Cargados " + SAVED_CHUNKS.size() + " chunks personalizados de Isla Penstein con inventarios.");
            }
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al cargar isla_penstein_custom.nbt", e);
        }
        return SAVED_CHUNKS.size();
    }

    private static BlockState sanitizeSavedBlockState(
            WorldView world,
            int wx,
            int y,
            int wz,
            boolean inOceanPerimeter,
            BlockState state,
            BlockState prevYState,
            BlockPos.Mutable belowPos
    ) {
        if (state.getBlock() instanceof LeavesBlock
                && state.contains(LeavesBlock.PERSISTENT)
                && !state.get(LeavesBlock.PERSISTENT)) {
            state = state.with(LeavesBlock.PERSISTENT, true);
        }
        if (state.getBlock() instanceof FallingBlock) {
            belowPos.set(wx, y - 1, wz);
            BlockState below = (prevYState != null) ? prevYState : world.getBlockState(belowPos);
            if (FallingBlock.canFallThrough(below)) {
                return (inOceanPerimeter && y <= IslaPensteinPiece.SEA_LEVEL)
                        ? Blocks.WATER.getDefaultState()
                        : Blocks.SANDSTONE.getDefaultState();
            }
        } else if (IslaPensteinPiece.isAquaticPlant(state)) {
            belowPos.set(wx, y - 1, wz);
            BlockState below = (prevYState != null) ? prevYState : world.getBlockState(belowPos);
            if (!IslaPensteinPiece.isValidAquaticSupport(world, belowPos, state, below)) {
                return Blocks.WATER.getDefaultState();
            }
        }
        return state;
    }

    /**
     * Aplica los bloques y el contenido de cofres personalizados guardados por el usuario.
     */
    public static void applyCustomChunkIfPresent(
            StructureWorldAccess world,
            BlockBox chunkBox,
            int centerX,
            int centerZ
    ) {
        ensureLoaded();
        if (SAVED_CHUNKS.isEmpty()) {
            return;
        }

        int chunkX = chunkBox.getMinX() >> 4;
        int chunkZ = chunkBox.getMinZ() >> 4;
        int startChunkX = centerX >> 4;
        int startChunkZ = centerZ >> 4;
        int relChunkX = chunkX - startChunkX;
        int relChunkZ = chunkZ - startChunkZ;

        SavedChunkData data = SAVED_CHUNKS.get(chunkKey(relChunkX, relChunkZ));
        if (data == null) {
            return;
        }

        List<BlockState> decodedPalette = data.decodedPalette();
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        BlockPos.Mutable pos = new BlockPos.Mutable();
        BlockPos.Mutable belowPos = new BlockPos.Mutable();
        int idx = 0;

        // 1. Colocar los bloques saneando arena flotante y algas/hierba marina huérfanas
        for (int lx = 0; lx < 16; lx++) {
            int wx = baseX + lx;
            int dx = wx - centerX;
            for (int lz = 0; lz < 16; lz++) {
                int wz = baseZ + lz;
                int dz = wz - centerZ;
                boolean inOceanPerimeter = IslaPensteinPiece.getIslandShapeFactor(dx, dz) <= 0.0D;
                BlockState prevYState = null;

                for (int y = MIN_SAVE_Y; y <= MAX_SAVE_Y; y++) {
                    int palIndex = data.blockIndices()[idx++];
                    if (palIndex >= 0 && palIndex < decodedPalette.size()) {
                        BlockState state = sanitizeSavedBlockState(
                                world, wx, y, wz, inOceanPerimeter, decodedPalette.get(palIndex), prevYState, belowPos
                        );
                        pos.set(wx, y, wz);
                        if (world.getBlockState(pos) != state) {
                            world.setBlockState(pos, state, PLACE_FLAGS);
                        }
                        prevYState = state;
                    } else {
                        prevYState = null;
                    }
                }
            }
        }

        // 2. Restaurar contenido de cofres, barriles, carteles, etc. (BlockEntities)
        if (data.blockEntities() != null) {
            for (SavedBlockEntity sbe : data.blockEntities()) {
                BlockPos targetPos = new BlockPos(baseX + sbe.relX(), sbe.y(), baseZ + sbe.relZ());
                BlockState stateAtPos = world.getBlockState(targetPos);
                NbtCompound beData = sbe.nbt().copy();
                beData.putInt("x", targetPos.getX());
                beData.putInt("y", targetPos.getY());
                beData.putInt("z", targetPos.getZ());

                BlockEntity be = world.getBlockEntity(targetPos);
                if (be != null) {
                    try {
                        be.read(beData, world.getRegistryManager());
                        be.markDirty();
                    } catch (Exception e) {
                        Prueba_no1.LOGGER.warn("No se pudo restaurar BlockEntity en " + targetPos, e);
                    }
                } else {
                    try {
                        BlockEntity createdBe = BlockEntity.createFromNbt(
                                targetPos, stateAtPos, beData, world.getRegistryManager()
                        );
                        if (createdBe != null) {
                            world.getChunk(targetPos).setBlockEntity(createdBe);
                        }
                    } catch (Exception e) {
                        Prueba_no1.LOGGER.warn("No se pudo crear BlockEntity en " + targetPos, e);
                    }
                }
            }
        }
    }

    /**
     * Escanea el complejo de la Isla Penstein donde está parado el jugador y guarda bloques e inventarios de cofres.
     */
    public static int saveIslandFromPlayer(ServerPlayerEntity player, int chunkRadius) {
        ServerWorld world = player.getServerWorld();
        BlockPos playerPos = player.getBlockPos();
        ChunkPos startChunk = IslaPensteinStructure.findIslandStartChunk(
                world.getSeed(),
                playerPos.getX() >> 4,
                playerPos.getZ() >> 4
        );

        if (startChunk == null || !IslaPensteinStructure.isValidIslandCenter(
                world.getSeed(),
                world.getChunkManager().getChunkGenerator(),
                world.getChunkManager().getChunkGenerator().getBiomeSource(),
                world.getChunkManager().getNoiseConfig(),
                world,
                startChunk
        )) {
            player.sendMessage(
                    Text.literal("Debes estar dentro de la Isla Penstein para guardar los cambios.")
                            .formatted(Formatting.RED),
                    false
            );
            return 0;
        }

        ensureLoaded();
        int playerChunkX = playerPos.getX() >> 4;
        int playerChunkZ = playerPos.getZ() >> 4;
        int centerX = startChunk.getCenterX();
        int centerZ = startChunk.getCenterZ();
        int savedCount = 0;
        int savedChests = 0;
        BlockPos.Mutable pos = new BlockPos.Mutable();
        BlockPos.Mutable belowPos = new BlockPos.Mutable();

        for (int cx = playerChunkX - chunkRadius; cx <= playerChunkX + chunkRadius; cx++) {
            for (int cz = playerChunkZ - chunkRadius; cz <= playerChunkZ + chunkRadius; cz++) {
                int relChunkX = cx - startChunk.x;
                int relChunkZ = cz - startChunk.z;
                if (Math.abs(relChunkX) > IslaPensteinStructure.CHUNK_RADIUS
                        || Math.abs(relChunkZ) > IslaPensteinStructure.CHUNK_RADIUS) {
                    continue;
                }

                List<BlockState> paletteStates = new ArrayList<>();
                List<NbtCompound> paletteNbt = new ArrayList<>();
                Map<BlockState, Integer> stateToIndex = new HashMap<>();
                List<SavedBlockEntity> chunkBlockEntities = new ArrayList<>();
                int[] indices = new int[16 * 16 * Y_COUNT];
                int idx = 0;
                int baseX = cx << 4;
                int baseZ = cz << 4;

                for (int lx = 0; lx < 16; lx++) {
                    int wx = baseX + lx;
                    int dx = wx - centerX;
                    for (int lz = 0; lz < 16; lz++) {
                        int wz = baseZ + lz;
                        int dz = wz - centerZ;
                        boolean inOceanPerimeter = IslaPensteinPiece.getIslandShapeFactor(dx, dz) <= 0.0D;
                        BlockState prevYState = null;

                        for (int y = MIN_SAVE_Y; y <= MAX_SAVE_Y; y++) {
                            pos.set(wx, y, wz);
                            BlockState rawState = world.getBlockState(pos);
                            if (pruebano1.modid.compat.WaystonesIntegration.isWaystoneBlock(rawState.getBlock())) {
                                indices[idx++] = -1;
                                prevYState = null;
                                continue;
                            }

                            BlockEntity be = world.getBlockEntity(pos);
                            boolean skipVanillaLoot = isVanillaLootContainer(be);
                            BlockState state = skipVanillaLoot
                                    ? Blocks.AIR.getDefaultState()
                                    : sanitizeSavedBlockState(
                                            world, wx, y, wz, inOceanPerimeter, rawState, prevYState, belowPos
                                    );
                            prevYState = state;

                            Integer palIdx = stateToIndex.get(state);
                            if (palIdx == null) {
                                palIdx = paletteStates.size();
                                stateToIndex.put(state, palIdx);
                                paletteStates.add(state);
                                paletteNbt.add(NbtHelper.fromBlockState(state));
                            }
                            indices[idx++] = palIdx;

                            // Si tiene inventario o datos (cofre, barril, dispensador, etc.), guardar su NBT completo
                            if (be != null && !skipVanillaLoot) {
                                NbtCompound beTag = be.createNbtWithId(world.getRegistryManager());
                                chunkBlockEntities.add(new SavedBlockEntity(lx, y, lz, beTag));
                                savedChests++;
                            }
                        }
                    }
                }

                SAVED_CHUNKS.put(
                        chunkKey(relChunkX, relChunkZ),
                        new SavedChunkData(paletteNbt, paletteStates, indices, chunkBlockEntities)
                );
                savedCount++;
            }
        }

        writeAllToDisk();
        final int finalSavedChests = savedChests;
        player.sendMessage(
                Text.literal("Se guardaron " + finalSavedChests + " cofres/contenedores con sus inventarios y botín exactos.")
                        .formatted(Formatting.AQUA),
                false
        );
        return savedCount;
    }

    public static synchronized void clearAllSavedEdits() {
        SAVED_CHUNKS.clear();
        try {
            Path configPath = FabricLoader.getInstance().getConfigDir().resolve("isla_penstein_custom.nbt");
            Path devResourcePath = Paths.get("..", "src", "main", "resources", "assets", Prueba_no1.MOD_ID, "isla_penstein_custom.nbt");
            Files.deleteIfExists(configPath);
            Files.deleteIfExists(devResourcePath);
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al borrar isla_penstein_custom.nbt", e);
        }
    }

    private static synchronized void writeAllToDisk() {
        try {
            NbtCompound root = new NbtCompound();
            NbtCompound chunksTag = new NbtCompound();

            for (Map.Entry<String, SavedChunkData> entry : SAVED_CHUNKS.entrySet()) {
                NbtCompound cTag = new NbtCompound();
                NbtList palList = new NbtList();
                palList.addAll(entry.getValue().paletteNbt());
                cTag.put("Palette", palList);
                cTag.putIntArray("Blocks", entry.getValue().blockIndices());

                if (entry.getValue().blockEntities() != null && !entry.getValue().blockEntities().isEmpty()) {
                    NbtList beList = new NbtList();
                    for (SavedBlockEntity sbe : entry.getValue().blockEntities()) {
                        NbtCompound beCompound = new NbtCompound();
                        beCompound.putInt("x", sbe.relX());
                        beCompound.putInt("y", sbe.y());
                        beCompound.putInt("z", sbe.relZ());
                        beCompound.put("data", sbe.nbt());
                        beList.add(beCompound);
                    }
                    cTag.put("BlockEntities", beList);
                }

                chunksTag.put(entry.getKey(), cTag);
            }
            root.put("Chunks", chunksTag);

            Path configPath = FabricLoader.getInstance().getConfigDir().resolve("isla_penstein_custom.nbt");
            Files.createDirectories(configPath.getParent());
            NbtIo.writeCompressed(root, configPath);

            Path devResourcePath = Paths.get("..", "src", "main", "resources", "assets", Prueba_no1.MOD_ID, "isla_penstein_custom.nbt");
            if (Files.exists(devResourcePath.getParent())) {
                NbtIo.writeCompressed(root, devResourcePath);
            }
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al guardar isla_penstein_custom.nbt", e);
        }
    }
}
