package pruebano1.modid.world;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtSizeTracker;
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
import net.minecraft.world.World;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.compat.WaystonesIntegration;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Persistencia de ediciones personalizadas para Zona Anti (Anti-Lon Terry Dungeon). */
public final class AntiLonTerryDungeonCustomEdits {

    private static final int PLACE_FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS;

    public static final int MIN_REL_Y = -24;
    public static final int MAX_REL_Y = 64;
    private static final int Y_COUNT = MAX_REL_Y - MIN_REL_Y + 1;
    private static final String FILE_NAME = "anti_lon_terry_dungeon_custom.nbt";

    private static final Map<String, SavedChunkData> SAVED_CHUNKS = new ConcurrentHashMap<>();
    private static volatile boolean initialized = false;

    public record SavedBlockEntity(int relX, int relY, int relZ, NbtCompound nbt) {
    }

    public record SavedChunkData(
            List<BlockState> decodedPalette,
            short[] blockIndices,
            List<SavedBlockEntity> blockEntities
    ) {
    }

    private AntiLonTerryDungeonCustomEdits() {
    }

    private static String chunkKey(int relChunkX, int relChunkZ) {
        return relChunkX + "_" + relChunkZ;
    }

    private static Path resolveDevResourcePath() {
        Path parentSrc = Paths.get("..", "src", "main", "resources", "assets", Prueba_no1.MOD_ID, FILE_NAME);
        if (Files.exists(parentSrc.getParent())) {
            return parentSrc;
        }
        return Paths.get("src", "main", "resources", "assets", Prueba_no1.MOD_ID, FILE_NAME);
    }

    public static void ensureLoaded() {
        if (initialized) {
            return;
        }
        synchronized (AntiLonTerryDungeonCustomEdits.class) {
            if (initialized) {
                return;
            }
            reloadFromDisk();
            initialized = true;
        }
    }

    private static List<BlockState> decodePalette(List<NbtCompound> paletteNbt) {
        RegistryEntryLookup<Block> blockLookup = Registries.BLOCK;
        List<BlockState> decoded = new ArrayList<>(paletteNbt.size());
        for (NbtCompound stateNbt : paletteNbt) {
            decoded.add(NbtHelper.toBlockState(blockLookup, stateNbt));
        }
        return decoded;
    }

    public static synchronized int reloadFromDisk() {
        SAVED_CHUNKS.clear();
        try {
            Path configPath = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
            Path devResourcePath = resolveDevResourcePath();

            NbtCompound root = null;
            if (Files.exists(configPath)) {
                root = NbtIo.readCompressed(configPath, NbtSizeTracker.ofUnlimitedBytes());
            } else if (Files.exists(devResourcePath)) {
                root = NbtIo.readCompressed(devResourcePath, NbtSizeTracker.ofUnlimitedBytes());
            } else {
                try (InputStream in = AntiLonTerryDungeonCustomEdits.class.getResourceAsStream("/assets/" + Prueba_no1.MOD_ID + "/" + FILE_NAME)) {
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
                            beList.add(new SavedBlockEntity(
                                    beCompound.getInt("x"),
                                    beCompound.getInt("ry"),
                                    beCompound.getInt("z"),
                                    beCompound.getCompound("data")
                            ));
                        }
                    }

                    if (indices.length == 16 * 16 * Y_COUNT) {
                        SAVED_CHUNKS.put(key, new SavedChunkData(List.copyOf(decodePalette(palette)), IslaPensteinCustomEdits.toShortIndices(indices), List.copyOf(beList)));
                    }
                }
                Prueba_no1.LOGGER.info("Cargados " + SAVED_CHUNKS.size() + " chunks personalizados de Zona Anti.");
            }
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al cargar " + FILE_NAME, e);
        }
        return SAVED_CHUNKS.size();
    }

    public static void applyCustomChunkIfPresent(
            StructureWorldAccess world,
            BlockBox chunkBox,
            AntiLonTerryDungeonStructure.AntiArenaAnchor anchor
    ) {
        ensureLoaded();
        if (SAVED_CHUNKS.isEmpty() || anchor == null) {
            return;
        }

        int chunkX = chunkBox.getMinX() >> 4;
        int chunkZ = chunkBox.getMinZ() >> 4;
        int relChunkX = chunkX - anchor.startChunkX();
        int relChunkZ = chunkZ - anchor.startChunkZ();

        SavedChunkData data = SAVED_CHUNKS.get(chunkKey(relChunkX, relChunkZ));
        if (data == null) {
            return;
        }

        List<BlockState> decodedPalette = data.decodedPalette();
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;
        int baseY = anchor.baseY();
        int bottomY = world.getBottomY();
        int topY = world.getTopYInclusive();
        BlockPos.Mutable pos = new BlockPos.Mutable();

        for (int lx = 0; lx < 16; lx++) {
            int wx = baseX + lx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = baseZ + lz;
                int colBase = (lx * 16 + lz) * Y_COUNT;
                for (int ry = MAX_REL_Y; ry >= MIN_REL_Y; ry--) {
                    int wy = baseY + ry;
                    if (wy < bottomY || wy > topY) {
                        continue;
                    }
                    int palIndex = data.blockIndices()[colBase + (ry - MIN_REL_Y)];
                    if (palIndex < 0 || palIndex >= decodedPalette.size()) {
                        continue;
                    }
                    pos.set(wx, wy, wz);
                    BlockState cur = world.getBlockState(pos);
                    if (cur.isOf(ModBlocks.ANTI_FORCE_FIELD) || WaystonesIntegration.isWaystoneBlock(cur.getBlock())) {
                        continue;
                    }
                    BlockState state = decodedPalette.get(palIndex);
                    if (cur != state) {
                        if (cur.hasBlockEntity()) {
                            world.getChunk(pos).removeBlockEntity(pos);
                        }
                        world.setBlockState(pos, state, PLACE_FLAGS);
                    }
                }
            }
        }

        if (data.blockEntities() != null) {
            for (SavedBlockEntity savedBe : data.blockEntities()) {
                int wy = baseY + savedBe.relY();
                if (wy < bottomY || wy > topY) {
                    continue;
                }
                BlockPos bePos = new BlockPos(baseX + savedBe.relX(), wy, baseZ + savedBe.relZ());
                BlockState stateAtPos = world.getBlockState(bePos);
                if (stateAtPos.isOf(ModBlocks.ANTI_FORCE_FIELD) || WaystonesIntegration.isWaystoneBlock(stateAtPos.getBlock())) {
                    continue;
                }
                try {
                    NbtCompound nbtCopy = savedBe.nbt().copy();
                    nbtCopy.putInt("x", bePos.getX());
                    nbtCopy.putInt("y", bePos.getY());
                    nbtCopy.putInt("z", bePos.getZ());

                    BlockEntity existingBe = world.getBlockEntity(bePos);
                    if (existingBe != null) {
                        existingBe.read(nbtCopy, world.getRegistryManager());
                        existingBe.markDirty();
                    } else {
                        BlockEntity createdBe = BlockEntity.createFromNbt(bePos, stateAtPos, nbtCopy, world.getRegistryManager());
                        if (createdBe != null) {
                            world.getChunk(bePos).setBlockEntity(createdBe);
                            createdBe.markDirty();
                        }
                    }
                } catch (Exception e) {
                    Prueba_no1.LOGGER.warn("No se pudo restaurar BlockEntity en Zona Anti " + bePos, e);
                }
            }
        }
    }

    public static synchronized int saveFromPlayer(ServerPlayerEntity player, int chunkRadius) {
        ensureLoaded();
        if (player.getServer() == null) {
            return 0;
        }
        ServerWorld endWorld = player.getServer().getWorld(World.END);
        if (endWorld == null || player.getServerWorld() != endWorld) {
            player.sendMessage(Text.literal("Debes estar dentro de la dimensión del End (Zona Anti) para guardar cambios.")
                    .formatted(Formatting.RED), false);
            return 0;
        }

        AntiLonTerryDungeonStructure.AntiArenaAnchor anchor = AntiLonTerryDungeonStructure.getOrResolveUniqueAnchor(endWorld);
        if (anchor == null) {
            player.sendMessage(Text.literal("No se pudo resolver la ubicación de Zona Anti.")
                    .formatted(Formatting.RED), false);
            return 0;
        }

        int playerChunkX = player.getBlockPos().getX() >> 4;
        int playerChunkZ = player.getBlockPos().getZ() >> 4;
        if (Math.abs(playerChunkX - anchor.startChunkX()) > AntiLonTerryDungeonStructure.CHUNK_RADIUS + 2
                || Math.abs(playerChunkZ - anchor.startChunkZ()) > AntiLonTerryDungeonStructure.CHUNK_RADIUS + 2) {
            player.sendMessage(Text.literal("Debes estar dentro de Zona Anti para guardar cambios.")
                    .formatted(Formatting.RED), false);
            return 0;
        }

        ChunkPos centerChunk = new ChunkPos(player.getBlockPos());
        BlockPos.Mutable pos = new BlockPos.Mutable();
        int bottomY = endWorld.getBottomY();
        int topY = endWorld.getTopYInclusive();
        int savedCount = 0;

        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                int cx = centerChunk.x + dx;
                int cz = centerChunk.z + dz;
                int relChunkX = cx - anchor.startChunkX();
                int relChunkZ = cz - anchor.startChunkZ();

                if (Math.abs(relChunkX) > AntiLonTerryDungeonStructure.CHUNK_RADIUS
                        || Math.abs(relChunkZ) > AntiLonTerryDungeonStructure.CHUNK_RADIUS) {
                    continue;
                }

                List<NbtCompound> palette = new ArrayList<>();
                List<BlockState> decodedPalette = new ArrayList<>();
                Map<BlockState, Integer> stateToIndex = new HashMap<>();
                int[] indices = new int[16 * 16 * Y_COUNT];
                List<SavedBlockEntity> blockEntities = new ArrayList<>();
                int idx = 0;

                int baseX = cx << 4;
                int baseZ = cz << 4;

                for (int lx = 0; lx < 16; lx++) {
                    int wx = baseX + lx;
                    for (int lz = 0; lz < 16; lz++) {
                        int wz = baseZ + lz;
                        for (int ry = MIN_REL_Y; ry <= MAX_REL_Y; ry++) {
                            int wy = anchor.baseY() + ry;
                            if (wy < bottomY || wy > topY) {
                                indices[idx++] = -1;
                                continue;
                            }
                            pos.set(wx, wy, wz);
                            BlockState state = endWorld.getBlockState(pos);
                            if (state.isOf(ModBlocks.ANTI_FORCE_FIELD)
                                    || WaystonesIntegration.isWaystoneBlock(state.getBlock())) {
                                indices[idx++] = -1;
                                continue;
                            }
                            Integer palIdx = stateToIndex.get(state);
                            if (palIdx == null) {
                                palIdx = palette.size();
                                stateToIndex.put(state, palIdx);
                                palette.add(NbtHelper.fromBlockState(state));
                                decodedPalette.add(state);
                            }
                            indices[idx++] = palIdx;

                            BlockEntity be = endWorld.getBlockEntity(pos);
                            if (be != null) {
                                NbtCompound beNbt = be.createNbtWithIdentifyingData(endWorld.getRegistryManager());
                                beNbt.remove("LootTableSeed");
                                blockEntities.add(new SavedBlockEntity(lx, ry, lz, beNbt));
                            }
                        }
                    }
                }

                SAVED_CHUNKS.put(chunkKey(relChunkX, relChunkZ), new SavedChunkData(List.copyOf(decodedPalette), IslaPensteinCustomEdits.toShortIndices(indices), List.copyOf(blockEntities)));
                savedCount++;
            }
        }

        writeToDisk();
        return savedCount;
    }

    public static synchronized void unloadMemoryCache() {
        SAVED_CHUNKS.clear();
        initialized = false;
    }

    public static synchronized void clearAllSavedEdits() {
        SAVED_CHUNKS.clear();
        try {
            Files.deleteIfExists(FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME));
            Files.deleteIfExists(Paths.get("..", "src", "main", "resources", "assets", Prueba_no1.MOD_ID, FILE_NAME));
            Files.deleteIfExists(Paths.get("src", "main", "resources", "assets", Prueba_no1.MOD_ID, FILE_NAME));
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al limpiar " + FILE_NAME, e);
        }
    }

    private static void writeToDisk() {
        try {
            NbtCompound root = new NbtCompound();
            NbtCompound chunksTag = new NbtCompound();

            for (Map.Entry<String, SavedChunkData> entry : SAVED_CHUNKS.entrySet()) {
                NbtCompound cTag = new NbtCompound();
                NbtList palList = new NbtList();
                for (BlockState state : entry.getValue().decodedPalette()) {
                    palList.add(NbtHelper.fromBlockState(state));
                }
                cTag.put("Palette", palList);
                cTag.putIntArray("Blocks", IslaPensteinCustomEdits.toIntIndices(entry.getValue().blockIndices()));

                NbtList beList = new NbtList();
                if (entry.getValue().blockEntities() != null) {
                    for (SavedBlockEntity savedBe : entry.getValue().blockEntities()) {
                        NbtCompound beTag = new NbtCompound();
                        beTag.putInt("x", savedBe.relX());
                        beTag.putInt("ry", savedBe.relY());
                        beTag.putInt("z", savedBe.relZ());
                        beTag.put("data", savedBe.nbt());
                        beList.add(beTag);
                    }
                }
                cTag.put("BlockEntities", beList);
                chunksTag.put(entry.getKey(), cTag);
            }
            root.put("Chunks", chunksTag);

            Path configPath = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
            Files.createDirectories(configPath.getParent());
            NbtIo.writeCompressed(root, configPath);

            Path devPath = resolveDevResourcePath();
            if (Files.exists(devPath.getParent())) {
                NbtIo.writeCompressed(root, devPath);
            }
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al guardar " + FILE_NAME, e);
        }
    }
}
