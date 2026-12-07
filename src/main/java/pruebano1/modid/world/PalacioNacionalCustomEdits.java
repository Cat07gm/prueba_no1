package pruebano1.modid.world;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.loot.LootTable;
import net.minecraft.nbt.*;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.chunk.WorldChunk;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class PalacioNacionalCustomEdits {

    public static final int MIN_REL_Y = -8;
    public static final int MAX_REL_Y = 62;
    private static final int Y_COUNT = MAX_REL_Y - MIN_REL_Y + 1;

    public static final RegistryKey<LootTable> CHEST_LOOT_TABLE = RegistryKey.of(
            RegistryKeys.LOOT_TABLE,
            Identifier.of(Prueba_no1.MOD_ID, "chests/palacio_nacional")
    );
    public static final RegistryKey<LootTable> TECLATOTEM_CHEST_LOOT_TABLE = RegistryKey.of(
            RegistryKeys.LOOT_TABLE,
            Identifier.of(Prueba_no1.MOD_ID, "chests/palacio_nacional_teclatotem")
    );
    public static final int GUARANTEED_TECLATOTEM_CHESTS = 4;

    public record PalacioChestKey(int offsetX, int relY, int offsetZ) implements Comparable<PalacioChestKey> {
        @Override
        public int compareTo(PalacioChestKey other) {
            int cmp = Integer.compare(this.offsetX, other.offsetX);
            if (cmp != 0) {
                return cmp;
            }
            cmp = Integer.compare(this.relY, other.relY);
            if (cmp != 0) {
                return cmp;
            }
            return Integer.compare(this.offsetZ, other.offsetZ);
        }
    }

    private static final Map<String, SavedChunkData> SAVED_CHUNKS = new ConcurrentHashMap<>();
    private static volatile List<PalacioChestKey> sortedPalacioChests = List.of();
    private static volatile Set<PalacioChestKey> palacioChestKeys = Set.of();
    private static volatile boolean initialized = false;

    private static final int PLACE_FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS;

    public record SavedBlockEntity(int relX, int relY, int relZ, NbtCompound nbt) {}

    public record SavedChunkData(
            List<BlockState> decodedPalette,
            short[] blockIndices,
            List<SavedBlockEntity> blockEntities
    ) {}

    private static String chunkKey(int relChunkX, int relChunkZ) {
        return relChunkX + "_" + relChunkZ;
    }

    public static void ensureLoaded() {
        if (initialized) {
            return;
        }
        synchronized (PalacioNacionalCustomEdits.class) {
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
            Path devResourcePath = Paths.get("..", "src", "main", "resources", "assets", Prueba_no1.MOD_ID, "palacio_nacional_custom.nbt");
            Path configPath = FabricLoader.getInstance().getConfigDir().resolve("palacio_nacional_custom.nbt");

            NbtCompound root = null;
            if (Files.exists(configPath)) {
                root = NbtIo.readCompressed(configPath, NbtSizeTracker.ofUnlimitedBytes());
            } else if (Files.exists(devResourcePath)) {
                root = NbtIo.readCompressed(devResourcePath, NbtSizeTracker.ofUnlimitedBytes());
            } else {
                try (InputStream in = PalacioNacionalCustomEdits.class.getResourceAsStream("/assets/" + Prueba_no1.MOD_ID + "/palacio_nacional_custom.nbt")) {
                    if (in != null) {
                        root = NbtIo.readCompressed(in, NbtSizeTracker.ofUnlimitedBytes());
                    }
                }
            }

            if (root != null && root.contains("Chunks", NbtElement.COMPOUND_TYPE)) {
                NbtCompound chunksTag = root.getCompound("Chunks");
                List<PalacioChestKey> collectedChests = new ArrayList<>();
                Set<PalacioChestKey> collectedKeySet = new HashSet<>();

                for (String key : chunksTag.getKeys()) {
                    NbtCompound cTag = chunksTag.getCompound(key);
                    NbtList palList = cTag.getList("Palette", NbtElement.COMPOUND_TYPE);
                    List<NbtCompound> palette = new ArrayList<>(palList.size());
                    for (int i = 0; i < palList.size(); i++) {
                        palette.add(palList.getCompound(i));
                    }
                    int[] indices = cTag.getIntArray("Blocks");

                    int relChunkX = 0;
                    int relChunkZ = 0;
                    boolean validChunkKey = false;
                    String[] parts = key.split("_");
                    if (parts.length == 2) {
                        try {
                            relChunkX = Integer.parseInt(parts[0]);
                            relChunkZ = Integer.parseInt(parts[1]);
                            validChunkKey = true;
                        } catch (NumberFormatException ignored) {
                        }
                    }

                    List<SavedBlockEntity> beList = new ArrayList<>();
                    if (cTag.contains("BlockEntities", NbtElement.LIST_TYPE)) {
                        NbtList beNbtList = cTag.getList("BlockEntities", NbtElement.COMPOUND_TYPE);
                        for (int i = 0; i < beNbtList.size(); i++) {
                            NbtCompound beCompound = beNbtList.getCompound(i);
                            if (IslaPensteinCustomEdits.stripVanillaLootBeIfPresent(beCompound, palette, indices, "ry", MIN_REL_Y, Y_COUNT)) {
                                continue;
                            }
                            NbtCompound dataTag = beCompound.getCompound("data");
                            SavedBlockEntity savedBe = new SavedBlockEntity(
                                    beCompound.getInt("x"),
                                    beCompound.getInt("ry"),
                                    beCompound.getInt("z"),
                                    dataTag
                            );
                            beList.add(savedBe);
                            String beId = dataTag.getString("id");
                            if (validChunkKey && ("minecraft:chest".equals(beId) || "minecraft:trapped_chest".equals(beId))) {
                                int offsetX = (relChunkX << 4) + savedBe.relX();
                                int offsetZ = (relChunkZ << 4) + savedBe.relZ();
                                if (Math.abs(offsetX - 8) <= PalacioNacionalPiece.ESTATE_RADIUS
                                        && Math.abs(offsetZ - 8) <= PalacioNacionalPiece.ESTATE_RADIUS) {
                                    PalacioChestKey chestKey = new PalacioChestKey(offsetX, savedBe.relY(), offsetZ);
                                    if (collectedKeySet.add(chestKey)) {
                                        collectedChests.add(chestKey);
                                    }
                                }
                            }
                        }
                    }

                    if (indices.length == 16 * 16 * Y_COUNT) {
                        SAVED_CHUNKS.put(key, new SavedChunkData(List.copyOf(decodePalette(palette)), toShortIndices(indices), List.copyOf(beList)));
                    }
                }
                Collections.sort(collectedChests);
                sortedPalacioChests = List.copyOf(collectedChests);
                palacioChestKeys = Set.copyOf(collectedKeySet);
                Prueba_no1.LOGGER.info("Cargados " + SAVED_CHUNKS.size() + " chunks personalizados de El Palacio Nacional (" + sortedPalacioChests.size() + " cofres).");
            }
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al cargar palacio_nacional_custom.nbt", e);
        }
        return SAVED_CHUNKS.size();
    }

    public static void applyCustomChunkIfPresent(
            StructureWorldAccess world,
            BlockBox chunkBox,
            int centerX,
            int baseY,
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
        int idx = 0;

        for (int lx = 0; lx < 16; lx++) {
            int wx = baseX + lx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = baseZ + lz;
                for (int ry = MIN_REL_Y; ry <= MAX_REL_Y; ry++) {
                    int wy = baseY + ry;
                    int palIndex = data.blockIndices()[idx++];
                    if (palIndex >= 0 && palIndex < decodedPalette.size()) {
                        BlockState state = decodedPalette.get(palIndex);
                        pos.set(wx, wy, wz);
                        if (world.getBlockState(pos) != state) {
                            world.setBlockState(pos, state, PLACE_FLAGS);
                        }
                    }
                }
            }
        }

        if (data.blockEntities() != null) {
            ServerWorld seedWorld = world.toServerWorld();
            long worldSeed = seedWorld != null ? seedWorld.getSeed() : 0L;
            boolean isMainServerThread = world instanceof ServerWorld sw && sw.getServer().isOnThread();
            PalacioNacionalWorldState worldState = isMainServerThread
                    ? PalacioNacionalWorldState.get(((ServerWorld) world).getServer().getOverworld())
                    : null;

            for (SavedBlockEntity savedBe : data.blockEntities()) {
                BlockPos bePos = new BlockPos(baseX + savedBe.relX(), baseY + savedBe.relY(), baseZ + savedBe.relZ());
                BlockState stateAtPos = world.getBlockState(bePos);
                NbtCompound nbtCopy = savedBe.nbt().copy();
                nbtCopy.putInt("x", bePos.getX());
                nbtCopy.putInt("y", bePos.getY());
                nbtCopy.putInt("z", bePos.getZ());

                boolean hasEmptyContainerNbt = !nbtCopy.contains("LootTable", NbtElement.STRING_TYPE)
                        && (!nbtCopy.contains("Items", NbtElement.LIST_TYPE)
                            || nbtCopy.getList("Items", NbtElement.COMPOUND_TYPE).isEmpty());
                boolean isChestBlock = stateAtPos.isOf(Blocks.CHEST) || stateAtPos.isOf(Blocks.TRAPPED_CHEST);
                RegistryKey<LootTable> chestLootTable = null;
                if (isChestBlock && hasEmptyContainerNbt) {
                    chestLootTable = resolveLootTableForChest(
                            worldSeed,
                            toPalacioChestKey(startChunkX, baseY, startChunkZ, bePos)
                    );
                }

                BlockEntity existingBe = (world instanceof ServerWorld)
                        ? world.getBlockEntity(bePos)
                        : world.getChunk(bePos).getBlockEntity(bePos);
                if (existingBe != null) {
                    existingBe.read(nbtCopy, world.getRegistryManager());
                    if (chestLootTable != null
                            && existingBe instanceof LootableContainerBlockEntity lootable
                            && (worldState == null || !worldState.isChestStocked(bePos))) {
                        lootable.setLootTable(chestLootTable, worldSeed ^ bePos.asLong());
                        if (worldState != null) {
                            worldState.markChestStocked(bePos);
                        }
                    }
                    existingBe.markDirty();
                } else {
                    BlockEntity createdBe = BlockEntity.createFromNbt(bePos, stateAtPos, nbtCopy, world.getRegistryManager());
                    if (createdBe != null) {
                        if (chestLootTable != null && createdBe instanceof LootableContainerBlockEntity lootable) {
                            lootable.setLootTable(chestLootTable, worldSeed ^ bePos.asLong());
                            if (worldState != null) {
                                worldState.markChestStocked(bePos);
                            }
                        }
                        world.getChunk(bePos).setBlockEntity(createdBe);
                        createdBe.markDirty();
                    }
                }

                if (stateAtPos.isOf(Blocks.BARREL)
                        && hasEmptyContainerNbt
                        && (worldState == null || !worldState.isChestStocked(bePos))) {
                    PalacioNacionalPiece.stockPalacioBarrel(world, chunkBox, bePos, world.getRandom());
                    if (worldState != null) {
                        worldState.markChestStocked(bePos);
                    }
                }
            }
        }
    }

    private static PalacioChestKey toPalacioChestKey(int startChunkX, int baseY, int startChunkZ, BlockPos pos) {
        return new PalacioChestKey(
                pos.getX() - (startChunkX << 4),
                pos.getY() - baseY,
                pos.getZ() - (startChunkZ << 4)
        );
    }

    @Nullable
    public static RegistryKey<LootTable> resolveLootTableForChest(long worldSeed, PalacioChestKey key) {
        ensureLoaded();
        List<PalacioChestKey> chests = sortedPalacioChests;
        Set<PalacioChestKey> keySet = palacioChestKeys;
        if (chests.isEmpty() || !keySet.contains(key)) {
            return null;
        }
        int targetCount = Math.min(GUARANTEED_TECLATOTEM_CHESTS, chests.size());
        if (targetCount >= chests.size()) {
            return TECLATOTEM_CHEST_LOOT_TABLE;
        }

        List<PalacioChestKey> shuffled = new ArrayList<>(chests);
        java.util.Random rng = new java.util.Random(worldSeed ^ 0x50414C5445434C41L);
        Collections.shuffle(shuffled, rng);

        List<PalacioChestKey> selected = new ArrayList<>(targetCount);
        selected.add(shuffled.get(0));

        int[] thresholds = { 18, 8, 0 };
        for (int minDist : thresholds) {
            if (selected.size() >= targetCount) {
                break;
            }
            for (PalacioChestKey candidate : shuffled) {
                if (selected.contains(candidate)) {
                    continue;
                }
                if (minDist == 0 || isSeparatedFromAll(candidate, selected, minDist)) {
                    selected.add(candidate);
                    if (selected.size() >= targetCount) {
                        break;
                    }
                }
            }
        }

        return selected.contains(key) ? TECLATOTEM_CHEST_LOOT_TABLE : CHEST_LOOT_TABLE;
    }

    private static boolean isSeparatedFromAll(
            PalacioChestKey candidate,
            List<PalacioChestKey> selected,
            int minManhattan
    ) {
        for (PalacioChestKey chosen : selected) {
            int manhattan = Math.abs(candidate.offsetX() - chosen.offsetX())
                    + Math.abs(candidate.relY() - chosen.relY())
                    + Math.abs(candidate.offsetZ() - chosen.offsetZ());
            if (manhattan < minManhattan) {
                return false;
            }
        }
        return true;
    }

    public static void stockExistingWorldChestIfNeeded(
            ServerWorld world,
            PalacioNacionalStructure.PalaceAnchor anchor,
            PalacioNacionalWorldState state,
            BlockPos pos,
            LootableContainerBlockEntity chest
    ) {
        WorldChunk loadedChunk = world.getChunkManager().getWorldChunk(pos.getX() >> 4, pos.getZ() >> 4);
        stockChestInLoadedChunkIfNeeded(world, loadedChunk, anchor, state, pos, chest);
    }

    public static void stockChestInLoadedChunkIfNeeded(
            ServerWorld world,
            @Nullable WorldChunk loadedChunk,
            PalacioNacionalStructure.PalaceAnchor anchor,
            PalacioNacionalWorldState state,
            BlockPos pos,
            LootableContainerBlockEntity chest
    ) {
        if (loadedChunk == null || state.isChestStocked(pos)) {
            return;
        }
        BlockState blockState = loadedChunk.getBlockState(pos);
        boolean isChest = blockState.isOf(Blocks.CHEST) || blockState.isOf(Blocks.TRAPPED_CHEST);
        if (!isChest && !blockState.isOf(Blocks.BARREL)) {
            return;
        }
        if (chest.getLootTable() != null || !chest.isEmpty()) {
            state.markChestStocked(pos);
            return;
        }
        if (blockState.isOf(Blocks.BARREL)) {
            BlockBox singlePosBox = new BlockBox(pos);
            PalacioNacionalPiece.stockPalacioBarrel(world, singlePosBox, pos, world.getRandom());
            state.markChestStocked(pos);
            return;
        }
        PalacioChestKey key = toPalacioChestKey(anchor.startChunkX(), anchor.baseY(), anchor.startChunkZ(), pos);
        RegistryKey<LootTable> lootTable = resolveLootTableForChest(world.getSeed(), key);
        if (lootTable == null) {
            lootTable = CHEST_LOOT_TABLE;
        }
        chest.setLootTable(lootTable, world.getSeed() ^ pos.asLong());
        chest.markDirty();
        state.markChestStocked(pos);
    }

    public static synchronized int savePalacioFromPlayer(ServerPlayerEntity player, int chunkRadius) {
        ensureLoaded();
        ServerWorld world = player.getServerWorld();
        PalacioNacionalStructure.PalaceAnchor anchor = PalacioNacionalStructure.getOrResolveUniqueAnchor(world);
        if (anchor == null) {
            player.sendMessage(
                    Text.literal("No se pudo resolver la ubicación de El Palacio Nacional.")
                            .formatted(Formatting.RED),
                    false
            );
            return 0;
        }

        int playerChunkX = player.getBlockPos().getX() >> 4;
        int playerChunkZ = player.getBlockPos().getZ() >> 4;
        if (Math.abs(playerChunkX - anchor.startChunkX()) > PalacioNacionalStructure.CHUNK_RADIUS + 2
                || Math.abs(playerChunkZ - anchor.startChunkZ()) > PalacioNacionalStructure.CHUNK_RADIUS + 2) {
            player.sendMessage(
                    Text.literal("Debes estar dentro de El Palacio Nacional para guardar cambios.")
                            .formatted(Formatting.RED),
                    false
            );
            return 0;
        }

        ChunkPos centerChunk = new ChunkPos(player.getBlockPos());
        BlockPos.Mutable pos = new BlockPos.Mutable();
        int savedCount = 0;

        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                int cx = centerChunk.x + dx;
                int cz = centerChunk.z + dz;
                int relChunkX = cx - anchor.startChunkX();
                int relChunkZ = cz - anchor.startChunkZ();

                if (Math.abs(relChunkX) > PalacioNacionalStructure.CHUNK_RADIUS
                        || Math.abs(relChunkZ) > PalacioNacionalStructure.CHUNK_RADIUS) {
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
                            pos.set(wx, wy, wz);
                            BlockState state = world.getBlockState(pos);
                            if (pruebano1.modid.compat.WaystonesIntegration.isWaystoneBlock(state.getBlock())) {
                                indices[idx++] = -1;
                                continue;
                            }
                            BlockEntity be = world.getBlockEntity(pos);
                            boolean skipVanillaLoot = IslaPensteinCustomEdits.isVanillaLootContainer(be);
                            if (skipVanillaLoot) {
                                state = Blocks.AIR.getDefaultState();
                            }
                            Integer palIdx = stateToIndex.get(state);
                            if (palIdx == null) {
                                palIdx = palette.size();
                                stateToIndex.put(state, palIdx);
                                palette.add(NbtHelper.fromBlockState(state));
                                decodedPalette.add(state);
                            }
                            indices[idx++] = palIdx;

                            if (be != null && !skipVanillaLoot) {
                                NbtCompound beNbt = be.createNbtWithIdentifyingData(world.getRegistryManager());
                                blockEntities.add(new SavedBlockEntity(lx, ry, lz, beNbt));
                            }
                        }
                    }
                }

                SAVED_CHUNKS.put(chunkKey(relChunkX, relChunkZ), new SavedChunkData(List.copyOf(decodedPalette), toShortIndices(indices), List.copyOf(blockEntities)));
                savedCount++;
            }
        }

        writeToDisk();
        return savedCount;
    }

    public static synchronized void unloadMemoryCache() {
        SAVED_CHUNKS.clear();
        sortedPalacioChests = List.of();
        palacioChestKeys = Set.of();
        initialized = false;
    }

    public static synchronized void clearAllSavedEdits() {
        SAVED_CHUNKS.clear();
        sortedPalacioChests = List.of();
        palacioChestKeys = Set.of();
        try {
            Path configPath = FabricLoader.getInstance().getConfigDir().resolve("palacio_nacional_custom.nbt");
            Path devResourcePath = Paths.get("..", "src", "main", "resources", "assets", Prueba_no1.MOD_ID, "palacio_nacional_custom.nbt");
            Files.deleteIfExists(configPath);
            Files.deleteIfExists(devResourcePath);
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al limpiar palacio_nacional_custom.nbt", e);
        }
    }

    private static short[] toShortIndices(int[] src) {
        short[] dst = new short[src.length];
        for (int i = 0; i < src.length; i++) {
            dst[i] = src[i] < 0 ? (short) -1 : (short) src[i];
        }
        return dst;
    }

    private static int[] toIntIndices(short[] src) {
        int[] dst = new int[src.length];
        for (int i = 0; i < src.length; i++) {
            dst[i] = src[i];
        }
        return dst;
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
                cTag.putIntArray("Blocks", toIntIndices(entry.getValue().blockIndices()));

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

            Path configPath = FabricLoader.getInstance().getConfigDir().resolve("palacio_nacional_custom.nbt");
            Files.createDirectories(configPath.getParent());
            NbtIo.writeCompressed(root, configPath);

            Path devDir = Paths.get("..", "src", "main", "resources", "assets", Prueba_no1.MOD_ID);
            if (Files.exists(devDir)) {
                NbtIo.writeCompressed(root, devDir.resolve("palacio_nacional_custom.nbt"));
            }
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al guardar palacio_nacional_custom.nbt", e);
        }
    }
}
