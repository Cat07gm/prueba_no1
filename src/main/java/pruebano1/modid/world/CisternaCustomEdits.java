package pruebano1.modid.world;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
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
import net.minecraft.world.World;
import net.minecraft.world.chunk.WorldChunk;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.compat.WaystonesIntegration;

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

public class CisternaCustomEdits {

    public static final int LEGACY_MIN_REL_Y = -132;
    public static final int MAX_REL_Y = 36;
    public static final int SURFACE_MIN_REL_Y = -12;
    public static final int OUTER_MIN_REL_Y = -16;
    public static final int LEGACY_DEFAULT_BASE_Y = 72;

    public static final RegistryKey<LootTable> SURFACE_LOOT_TABLE = RegistryKey.of(
            RegistryKeys.LOOT_TABLE,
            Identifier.of(Prueba_no1.MOD_ID, "chests/cisterna")
    );
    public static final RegistryKey<LootTable> ABYSS_LOOT_TABLE = RegistryKey.of(
            RegistryKeys.LOOT_TABLE,
            Identifier.of(Prueba_no1.MOD_ID, "chests/cisterna_abyss")
    );
    public static final RegistryKey<LootTable> SURFACE_SIXTOTEM_LOOT_TABLE = RegistryKey.of(
            RegistryKeys.LOOT_TABLE,
            Identifier.of(Prueba_no1.MOD_ID, "chests/cisterna_sixtotem")
    );
    public static final RegistryKey<LootTable> ABYSS_SIXTOTEM_LOOT_TABLE = RegistryKey.of(
            RegistryKeys.LOOT_TABLE,
            Identifier.of(Prueba_no1.MOD_ID, "chests/cisterna_abyss_sixtotem")
    );
    public static final int GUARANTEED_SURFACE_SIXTOTEM_CHESTS = 5;
    public static final int GUARANTEED_ABYSS_SIXTOTEM_CHESTS = 2;

    public record CisternaChestKey(int offsetX, int yCoord, int offsetZ, boolean bottomAnchored)
            implements Comparable<CisternaChestKey> {
        @Override
        public int compareTo(CisternaChestKey other) {
            int cmp = Integer.compare(this.offsetX, other.offsetX);
            if (cmp != 0) {
                return cmp;
            }
            cmp = Integer.compare(this.yCoord, other.yCoord);
            if (cmp != 0) {
                return cmp;
            }
            cmp = Integer.compare(this.offsetZ, other.offsetZ);
            if (cmp != 0) {
                return cmp;
            }
            return Boolean.compare(this.bottomAnchored, other.bottomAnchored);
        }
    }

    private record SelectionCacheKey(long worldSeed, int baseY, int revision) {}

    private static final Map<String, SavedChunkData> SAVED_CHUNKS = new ConcurrentHashMap<>();
    private static final Map<SelectionCacheKey, Set<CisternaChestKey>> SELECTION_CACHE = new ConcurrentHashMap<>();
    private static volatile Set<CisternaChestKey> customChestKeys = Set.of();
    private static volatile int chestCatalogRevision = 0;
    private static volatile boolean initialized = false;

    private static final int PLACE_FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS;

    public record SavedBlockEntity(int relX, int relY, int relZ, NbtCompound nbt) {}

    public record SavedChunkData(
            int minRelY,
            int maxRelY,
            int savedBaseY,
            List<BlockState> decodedPalette,
            short[] blockIndices,
            List<SavedBlockEntity> blockEntities
    ) {}

    private static String chunkKey(int relChunkX, int relChunkZ) {
        return relChunkX + "_" + relChunkZ;
    }

    private static Path resolveDevResourcePath() {
        Path parentRelative = Paths.get("..", "src", "main", "resources", "assets", Prueba_no1.MOD_ID, "cisterna_custom.nbt");
        if (parentRelative.getParent() != null && Files.exists(parentRelative.getParent())) {
            return parentRelative;
        }
        return Paths.get("src", "main", "resources", "assets", Prueba_no1.MOD_ID, "cisterna_custom.nbt");
    }

    public static boolean hasSavedEdits() {
        ensureLoaded();
        return !SAVED_CHUNKS.isEmpty();
    }

    public static void ensureLoaded() {
        if (initialized) {
            return;
        }
        synchronized (CisternaCustomEdits.class) {
            if (initialized) {
                return;
            }
            reloadFromDisk();
            initialized = true;
        }
    }

    private static BlockState sanitizeSavedState(BlockState state) {
        if (state.getBlock() instanceof LeavesBlock
                && state.contains(LeavesBlock.PERSISTENT)
                && !state.get(LeavesBlock.PERSISTENT)) {
            return state.with(LeavesBlock.PERSISTENT, true);
        }
        return state;
    }

    private static List<BlockState> decodePalette(List<NbtCompound> paletteNbt) {
        RegistryEntryLookup<Block> blockLookup = Registries.BLOCK;
        List<BlockState> decoded = new ArrayList<>(paletteNbt.size());
        for (NbtCompound stateNbt : paletteNbt) {
            decoded.add(sanitizeSavedState(NbtHelper.toBlockState(blockLookup, stateNbt)));
        }
        return decoded;
    }

    public static synchronized int reloadFromDisk() {
        SAVED_CHUNKS.clear();
        try {
            Path devResourcePath = resolveDevResourcePath();
            Path configPath = FabricLoader.getInstance().getConfigDir().resolve("cisterna_custom.nbt");

            NbtCompound root = null;
            if (Files.exists(configPath)) {
                root = NbtIo.readCompressed(configPath, NbtSizeTracker.ofUnlimitedBytes());
            } else if (Files.exists(devResourcePath)) {
                root = NbtIo.readCompressed(devResourcePath, NbtSizeTracker.ofUnlimitedBytes());
            } else {
                try (InputStream in = CisternaCustomEdits.class.getResourceAsStream("/assets/" + Prueba_no1.MOD_ID + "/cisterna_custom.nbt")) {
                    if (in != null) {
                        root = NbtIo.readCompressed(in, NbtSizeTracker.ofUnlimitedBytes());
                    }
                }
            }

            if (root != null && root.contains("Chunks", NbtElement.COMPOUND_TYPE)) {
                int rootSavedBaseY = root.contains("SavedBaseY", NbtElement.INT_TYPE)
                        ? root.getInt("SavedBaseY")
                        : LEGACY_DEFAULT_BASE_Y;
                NbtCompound chunksTag = root.getCompound("Chunks");
                for (String key : chunksTag.getKeys()) {
                    NbtCompound cTag = chunksTag.getCompound(key);
                    int minRelY = cTag.contains("MinRelY", NbtElement.INT_TYPE) ? cTag.getInt("MinRelY") : LEGACY_MIN_REL_Y;
                    int maxRelY = cTag.contains("MaxRelY", NbtElement.INT_TYPE) ? cTag.getInt("MaxRelY") : MAX_REL_Y;
                    int savedBaseY = cTag.contains("SavedBaseY", NbtElement.INT_TYPE) ? cTag.getInt("SavedBaseY") : rootSavedBaseY;
                    int yCount = maxRelY - minRelY + 1;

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
                            if (yCount > 0 && IslaPensteinCustomEdits.stripVanillaLootBeIfPresent(beCompound, palette, indices, "ry", minRelY, yCount)) {
                                continue;
                            }
                            beList.add(new SavedBlockEntity(
                                    beCompound.getInt("x"),
                                    beCompound.getInt("ry"),
                                    beCompound.getInt("z"),
                                    beCompound.getCompound("data")
                            ));
                        }
                    }

                    if (yCount > 0 && indices.length == 16 * 16 * yCount) {
                        SAVED_CHUNKS.put(
                                key,
                                new SavedChunkData(
                                        minRelY,
                                        maxRelY,
                                        savedBaseY,
                                        List.copyOf(decodePalette(palette)),
                                        IslaPensteinCustomEdits.toShortIndices(indices),
                                        List.copyOf(beList)
                                )
                        );
                    }
                }
                Prueba_no1.LOGGER.info("Cargados " + SAVED_CHUNKS.size() + " chunks personalizados de La Cisterna.");
            }
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al cargar cisterna_custom.nbt", e);
        }
        rebuildCustomChestCatalog();
        return SAVED_CHUNKS.size();
    }

    private static void rebuildCustomChestCatalog() {
        Set<CisternaChestKey> collected = new HashSet<>();
        for (Map.Entry<String, SavedChunkData> entry : SAVED_CHUNKS.entrySet()) {
            String[] parts = entry.getKey().split("_");
            if (parts.length != 2) {
                continue;
            }
            int relChunkX;
            int relChunkZ;
            try {
                relChunkX = Integer.parseInt(parts[0]);
                relChunkZ = Integer.parseInt(parts[1]);
            } catch (NumberFormatException ignored) {
                continue;
            }
            SavedChunkData data = entry.getValue();
            if (data.blockEntities() == null) {
                continue;
            }
            for (SavedBlockEntity savedBe : data.blockEntities()) {
                NbtCompound dataTag = savedBe.nbt();
                String beId = dataTag.getString("id");
                if (!"minecraft:chest".equals(beId) && !"minecraft:trapped_chest".equals(beId)) {
                    continue;
                }
                boolean hasNoCustomItems = !dataTag.contains("Items", NbtElement.LIST_TYPE)
                        || dataTag.getList("Items", NbtElement.COMPOUND_TYPE).isEmpty();
                String savedLoot = dataTag.contains("LootTable", NbtElement.STRING_TYPE)
                        ? dataTag.getString("LootTable")
                        : "";
                if (!hasNoCustomItems || (!savedLoot.isEmpty() && !savedLoot.startsWith("prueba_no1:chests/cisterna"))) {
                    continue;
                }
                int offsetX = (relChunkX << 4) + savedBe.relX();
                int offsetZ = (relChunkZ << 4) + savedBe.relZ();
                if (Math.abs(offsetX - 8) > CisternaPiece.ESTATE_RADIUS
                        || Math.abs(offsetZ - 8) > CisternaPiece.ESTATE_RADIUS) {
                    continue;
                }
                boolean bottomAnchored = savedBe.relY() < SURFACE_MIN_REL_Y;
                int yCoord = bottomAnchored ? (data.savedBaseY() + savedBe.relY()) : savedBe.relY();
                collected.add(new CisternaChestKey(offsetX, yCoord, offsetZ, bottomAnchored));
            }
        }
        customChestKeys = Set.copyOf(collected);
        chestCatalogRevision++;
        SELECTION_CACHE.clear();
    }

    private static CisternaChestKey toCisternaChestKey(int startChunkX, int baseY, int startChunkZ, BlockPos pos) {
        int offsetX = pos.getX() - (startChunkX << 4);
        int offsetZ = pos.getZ() - (startChunkZ << 4);
        int relY = pos.getY() - baseY;
        if (relY >= SURFACE_MIN_REL_Y) {
            return new CisternaChestKey(offsetX, relY, offsetZ, false);
        }
        return new CisternaChestKey(offsetX, pos.getY(), offsetZ, true);
    }

    private static boolean isAbyssKey(CisternaChestKey key) {
        return key.bottomAnchored() || key.yCoord() < 0;
    }

    private static Set<CisternaChestKey> getSelectedSixtotemChests(long worldSeed, int baseY) {
        ensureLoaded();
        SelectionCacheKey cacheKey = new SelectionCacheKey(worldSeed, baseY, chestCatalogRevision);
        Set<CisternaChestKey> cached = SELECTION_CACHE.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        Set<CisternaChestKey> combined = new HashSet<>(customChestKeys);
        for (CisternaPiece.ProceduralChestSpec spec : CisternaPiece.computeProceduralChests(baseY)) {
            BlockPos relPos = new BlockPos(spec.dx() + 8, spec.y(), spec.dz() + 8);
            combined.add(toCisternaChestKey(0, baseY, 0, relPos));
        }

        List<CisternaChestKey> surfaceList = new ArrayList<>();
        List<CisternaChestKey> abyssList = new ArrayList<>();
        for (CisternaChestKey key : combined) {
            if (isAbyssKey(key)) {
                abyssList.add(key);
            } else {
                surfaceList.add(key);
            }
        }
        Collections.sort(surfaceList);
        Collections.sort(abyssList);

        Set<CisternaChestKey> selected = new HashSet<>();
        pickSeparatedKeys(surfaceList, GUARANTEED_SURFACE_SIXTOTEM_CHESTS, worldSeed ^ 0x4349535453555246L,
                new int[]{48, 28, 14, 0}, selected);
        pickSeparatedKeys(abyssList, GUARANTEED_ABYSS_SIXTOTEM_CHESTS, worldSeed ^ 0x4349535441425953L,
                new int[]{32, 16, 0}, selected);

        Set<CisternaChestKey> immutable = Set.copyOf(selected);
        SELECTION_CACHE.put(cacheKey, immutable);
        return immutable;
    }

    private static void pickSeparatedKeys(
            List<CisternaChestKey> candidates,
            int targetCount,
            long rngSeed,
            int[] thresholds,
            Set<CisternaChestKey> outSelected
    ) {
        if (candidates.isEmpty() || targetCount <= 0) {
            return;
        }
        int needed = Math.min(targetCount, candidates.size());
        if (needed >= candidates.size()) {
            outSelected.addAll(candidates);
            return;
        }
        List<CisternaChestKey> shuffled = new ArrayList<>(candidates);
        Collections.shuffle(shuffled, new java.util.Random(rngSeed));
        List<CisternaChestKey> chosen = new ArrayList<>(needed);
        chosen.add(shuffled.get(0));

        for (int minDist : thresholds) {
            if (chosen.size() >= needed) {
                break;
            }
            for (CisternaChestKey cand : shuffled) {
                if (chosen.contains(cand)) {
                    continue;
                }
                if (minDist == 0 || isSeparatedFromAll(cand, chosen, minDist)) {
                    chosen.add(cand);
                    if (chosen.size() >= needed) {
                        break;
                    }
                }
            }
        }
        outSelected.addAll(chosen);
    }

    private static boolean isSeparatedFromAll(
            CisternaChestKey candidate,
            List<CisternaChestKey> selected,
            int minManhattan
    ) {
        for (CisternaChestKey chosen : selected) {
            int manhattan = Math.abs(candidate.offsetX() - chosen.offsetX())
                    + Math.abs(candidate.yCoord() - chosen.yCoord())
                    + Math.abs(candidate.offsetZ() - chosen.offsetZ());
            if (manhattan < minManhattan) {
                return false;
            }
        }
        return true;
    }

    public static RegistryKey<LootTable> resolveLootTableForChest(long worldSeed, int baseY, CisternaChestKey key) {
        boolean abyss = isAbyssKey(key);
        boolean guaranteed = getSelectedSixtotemChests(worldSeed, baseY).contains(key);
        if (abyss) {
            return guaranteed ? ABYSS_SIXTOTEM_LOOT_TABLE : ABYSS_LOOT_TABLE;
        }
        return guaranteed ? SURFACE_SIXTOTEM_LOOT_TABLE : SURFACE_LOOT_TABLE;
    }

    private static int resolveTargetY(int ry, int savedBaseY, int targetBaseY, boolean insideCisternCylinder) {
        if (ry >= SURFACE_MIN_REL_Y) {
            return targetBaseY + ry;
        }
        if (savedBaseY == targetBaseY) {
            if (!insideCisternCylinder && ry < OUTER_MIN_REL_Y) {
                return Integer.MIN_VALUE;
            }
            return targetBaseY + ry;
        }
        if (!insideCisternCylinder) {
            return Integer.MIN_VALUE;
        }
        int bottomMinAbsY = CisternaPiece.BOTTOM_Y - 3;
        int bottomMaxAbsY = CisternaPiece.BOTTOM_Y + 18;
        int savedAbsY = savedBaseY + ry;
        if (savedAbsY >= bottomMinAbsY && savedAbsY <= bottomMaxAbsY && savedAbsY < targetBaseY + SURFACE_MIN_REL_Y) {
            return savedAbsY;
        }
        return Integer.MIN_VALUE;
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
        int minY = world.getBottomY() + 1;
        int maxY = world.getTopYInclusive();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        int idx = 0;

        for (int lx = 0; lx < 16; lx++) {
            int wx = baseX + lx;
            int dx = wx - centerX;
            for (int lz = 0; lz < 16; lz++) {
                int wz = baseZ + lz;
                int dz = wz - centerZ;
                boolean insideCisternCylinder = (dx * dx + dz * dz) <= 47 * 47;
                for (int ry = data.minRelY(); ry <= data.maxRelY(); ry++) {
                    int palIndex = data.blockIndices()[idx++];
                    int wy = resolveTargetY(ry, data.savedBaseY(), baseY, insideCisternCylinder);
                    if (wy == Integer.MIN_VALUE || wy < minY || wy > maxY || palIndex < 0 || palIndex >= decodedPalette.size()) {
                        continue;
                    }
                    pos.set(wx, wy, wz);
                    BlockState existing = world.getBlockState(pos);
                    if (WaystonesIntegration.isWaystoneBlock(existing.getBlock())) {
                        continue;
                    }
                    BlockState state = decodedPalette.get(palIndex);
                    if (existing != state) {
                        world.setBlockState(pos, state, PLACE_FLAGS);
                    }
                }
            }
        }

        if (data.blockEntities() != null) {
            ServerWorld seedWorld = world.toServerWorld();
            long worldSeed = seedWorld != null ? seedWorld.getSeed() : 0L;
            boolean isMainServerThread = world instanceof ServerWorld sw && sw.getServer().isOnThread();
            CisternaWorldState worldState = isMainServerThread
                    ? CisternaWorldState.get(((ServerWorld) world).getServer().getOverworld())
                    : null;

            for (SavedBlockEntity savedBe : data.blockEntities()) {
                int wx = baseX + savedBe.relX();
                int wz = baseZ + savedBe.relZ();
                int dx = wx - centerX;
                int dz = wz - centerZ;
                boolean insideCisternCylinder = (dx * dx + dz * dz) <= 47 * 47;
                int wy = resolveTargetY(savedBe.relY(), data.savedBaseY(), baseY, insideCisternCylinder);
                if (wy == Integer.MIN_VALUE || wy < minY || wy > maxY) {
                    continue;
                }
                BlockPos bePos = new BlockPos(wx, wy, wz);
                BlockState stateAtPos = world.getBlockState(bePos);
                if (WaystonesIntegration.isWaystoneBlock(stateAtPos.getBlock())) {
                    continue;
                }
                NbtCompound nbtCopy = savedBe.nbt().copy();
                nbtCopy.putInt("x", bePos.getX());
                nbtCopy.putInt("y", bePos.getY());
                nbtCopy.putInt("z", bePos.getZ());

                boolean hasNoCustomItems = !nbtCopy.contains("Items", NbtElement.LIST_TYPE)
                        || nbtCopy.getList("Items", NbtElement.COMPOUND_TYPE).isEmpty();
                String savedLootTable = nbtCopy.contains("LootTable", NbtElement.STRING_TYPE)
                        ? nbtCopy.getString("LootTable")
                        : "";
                boolean isChestBlock = stateAtPos.isOf(Blocks.CHEST) || stateAtPos.isOf(Blocks.TRAPPED_CHEST);
                boolean eligibleForCisternaLoot = isChestBlock
                        && hasNoCustomItems
                        && (savedLootTable.isEmpty() || savedLootTable.startsWith("prueba_no1:chests/cisterna"));
                RegistryKey<LootTable> chestLootTable = null;
                if (eligibleForCisternaLoot) {
                    nbtCopy.remove("LootTable");
                    nbtCopy.remove("LootTableSeed");
                    chestLootTable = resolveLootTableForChest(
                            worldSeed,
                            baseY,
                            toCisternaChestKey(startChunkX, baseY, startChunkZ, bePos)
                    );
                }

                BlockEntity existingBe = (world instanceof ServerWorld)
                        ? world.getBlockEntity(bePos)
                        : world.getChunk(bePos).getBlockEntity(bePos);
                if (existingBe != null) {
                    try {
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
                        if (world instanceof ServerWorld sw) {
                            sw.updateListeners(bePos, stateAtPos, stateAtPos, Block.NOTIFY_ALL);
                        }
                    } catch (Exception e) {
                        Prueba_no1.LOGGER.warn("No se pudo restaurar BlockEntity en " + bePos, e);
                    }
                } else {
                    try {
                        BlockEntity createdBe = BlockEntity.createFromNbt(bePos, stateAtPos, nbtCopy, world.getRegistryManager());
                        if (createdBe != null) {
                            if (chestLootTable != null
                                    && createdBe instanceof LootableContainerBlockEntity lootable
                                    && (worldState == null || !worldState.isChestStocked(bePos))) {
                                lootable.setLootTable(chestLootTable, worldSeed ^ bePos.asLong());
                                if (worldState != null) {
                                    worldState.markChestStocked(bePos);
                                }
                            }
                            world.getChunk(bePos).setBlockEntity(createdBe);
                            createdBe.markDirty();
                            if (world instanceof ServerWorld sw) {
                                sw.updateListeners(bePos, stateAtPos, stateAtPos, Block.NOTIFY_ALL);
                            }
                        }
                    } catch (Exception e) {
                        Prueba_no1.LOGGER.warn("No se pudo crear BlockEntity en " + bePos, e);
                    }
                }
            }
        }
    }

    public static void stockProceduralChestIfNeeded(
            StructureWorldAccess world,
            BlockPos pos,
            int startChunkX,
            int baseY,
            int startChunkZ
    ) {
        boolean isMainServerThread = world instanceof ServerWorld sw && sw.getServer().isOnThread();
        CisternaWorldState worldState = isMainServerThread
                ? CisternaWorldState.get(((ServerWorld) world).getServer().getOverworld())
                : null;
        if (worldState != null && worldState.isChestStocked(pos)) {
            return;
        }
        BlockEntity be = (world instanceof ServerWorld)
                ? world.getBlockEntity(pos)
                : world.getChunk(pos).getBlockEntity(pos);
        if (!(be instanceof LootableContainerBlockEntity lootable)) {
            return;
        }
        if (lootable.getLootTable() != null || !lootable.isEmpty()) {
            if (worldState != null) {
                worldState.markChestStocked(pos);
            }
            return;
        }
        ServerWorld seedWorld = world.toServerWorld();
        long worldSeed = seedWorld != null ? seedWorld.getSeed() : 0L;
        RegistryKey<LootTable> lootTable = resolveLootTableForChest(
                worldSeed,
                baseY,
                toCisternaChestKey(startChunkX, baseY, startChunkZ, pos)
        );
        lootable.setLootTable(lootTable, worldSeed ^ pos.asLong());
        lootable.markDirty();
        if (worldState != null) {
            worldState.markChestStocked(pos);
        }
    }

    public static void stockExistingWorldChestIfNeeded(
            ServerWorld world,
            CisternaStructure.CisternaAnchor anchor,
            CisternaWorldState state,
            BlockPos pos,
            LootableContainerBlockEntity chest
    ) {
        WorldChunk loadedChunk = world.getChunkManager().getWorldChunk(pos.getX() >> 4, pos.getZ() >> 4);
        stockChestInLoadedChunkIfNeeded(world, loadedChunk, anchor, state, pos, chest);
    }

    public static void stockChestInLoadedChunkIfNeeded(
            ServerWorld world,
            @Nullable WorldChunk loadedChunk,
            CisternaStructure.CisternaAnchor anchor,
            CisternaWorldState state,
            BlockPos pos,
            LootableContainerBlockEntity chest
    ) {
        if (loadedChunk == null || state.isChestStocked(pos)) {
            return;
        }
        if (Math.abs(pos.getX() - anchor.centerX()) > CisternaPiece.ESTATE_RADIUS
                || Math.abs(pos.getZ() - anchor.centerZ()) > CisternaPiece.ESTATE_RADIUS) {
            return;
        }
        BlockState blockState = loadedChunk.getBlockState(pos);
        if (!blockState.isOf(Blocks.CHEST) && !blockState.isOf(Blocks.TRAPPED_CHEST)) {
            return;
        }
        if (chest.getLootTable() != null || !chest.isEmpty()) {
            state.markChestStocked(pos);
            return;
        }
        CisternaChestKey key = toCisternaChestKey(anchor.startChunkX(), anchor.baseY(), anchor.startChunkZ(), pos);
        RegistryKey<LootTable> lootTable = resolveLootTableForChest(world.getSeed(), anchor.baseY(), key);
        chest.setLootTable(lootTable, world.getSeed() ^ pos.asLong());
        chest.markDirty();
        state.markChestStocked(pos);
    }

    public static synchronized int saveFullCisternaFromPlayer(ServerPlayerEntity player) {
        return saveCisternaChunks(player, true, CisternaStructure.CHUNK_RADIUS);
    }

    public static synchronized int saveCisternaFromPlayer(ServerPlayerEntity player, int chunkRadius) {
        return saveCisternaChunks(player, false, chunkRadius);
    }

    private static int saveCisternaChunks(ServerPlayerEntity player, boolean fullStructure, int chunkRadius) {
        ServerWorld world = player.getServerWorld();
        if (world.getRegistryKey() != World.OVERWORLD) {
            player.sendMessage(
                    Text.literal("Debes estar en el Overworld dentro de La Cisterna para guardar cambios.")
                            .formatted(Formatting.RED),
                    false
            );
            return 0;
        }

        CisternaStructure.CisternaAnchor anchor = CisternaStructure.getOrResolveUniqueAnchor(world);
        if (anchor == null) {
            player.sendMessage(
                    Text.literal("No se pudo resolver la ubicación de La Cisterna.")
                            .formatted(Formatting.RED),
                    false
            );
            return 0;
        }

        int playerChunkX = player.getBlockPos().getX() >> 4;
        int playerChunkZ = player.getBlockPos().getZ() >> 4;
        if (Math.abs(playerChunkX - anchor.startChunkX()) > CisternaStructure.CHUNK_RADIUS + 2
                || Math.abs(playerChunkZ - anchor.startChunkZ()) > CisternaStructure.CHUNK_RADIUS + 2) {
            player.sendMessage(
                    Text.literal("Debes estar dentro de La Cisterna para guardar cambios.")
                            .formatted(Formatting.RED),
                    false
            );
            return 0;
        }

        if (!fullStructure) {
            ensureLoaded();
        }

        ChunkPos centerChunk = new ChunkPos(player.getBlockPos());
        int minDx = fullStructure ? -CisternaStructure.CHUNK_RADIUS : -chunkRadius;
        int maxDx = fullStructure ? CisternaStructure.CHUNK_RADIUS : chunkRadius;
        int minDz = fullStructure ? -CisternaStructure.CHUNK_RADIUS : -chunkRadius;
        int maxDz = fullStructure ? CisternaStructure.CHUNK_RADIUS : chunkRadius;
        int originChunkX = fullStructure ? anchor.startChunkX() : centerChunk.x;
        int originChunkZ = fullStructure ? anchor.startChunkZ() : centerChunk.z;

        BlockPos.Mutable pos = new BlockPos.Mutable();
        int minY = world.getBottomY() + 1;
        int maxY = world.getTopYInclusive();
        Map<String, SavedChunkData> newChunks = fullStructure ? new HashMap<>() : null;
        int savedCount = 0;

        for (int dx = minDx; dx <= maxDx; dx++) {
            for (int dz = minDz; dz <= maxDz; dz++) {
                int cx = originChunkX + dx;
                int cz = originChunkZ + dz;
                int relChunkX = cx - anchor.startChunkX();
                int relChunkZ = cz - anchor.startChunkZ();

                if (Math.abs(relChunkX) > CisternaStructure.CHUNK_RADIUS
                        || Math.abs(relChunkZ) > CisternaStructure.CHUNK_RADIUS) {
                    continue;
                }

                boolean isCisternCoreChunk = Math.abs(relChunkX) <= 4 && Math.abs(relChunkZ) <= 4;
                int chunkMinRelY = isCisternCoreChunk
                        ? Math.min(OUTER_MIN_REL_Y, (CisternaPiece.BOTTOM_Y - 3) - anchor.baseY())
                        : OUTER_MIN_REL_Y;
                int chunkMaxRelY = MAX_REL_Y;
                int yCount = chunkMaxRelY - chunkMinRelY + 1;

                List<NbtCompound> palette = new ArrayList<>();
                List<BlockState> decodedPalette = new ArrayList<>();
                Map<BlockState, Integer> stateToIndex = new HashMap<>();
                int[] indices = new int[16 * 16 * yCount];
                List<SavedBlockEntity> blockEntities = new ArrayList<>();
                int idx = 0;

                int baseX = cx << 4;
                int baseZ = cz << 4;

                for (int lx = 0; lx < 16; lx++) {
                    int wx = baseX + lx;
                    int bdx = wx - anchor.centerX();
                    for (int lz = 0; lz < 16; lz++) {
                        int wz = baseZ + lz;
                        int bdz = wz - anchor.centerZ();
                        boolean insideCylinder = (bdx * bdx + bdz * bdz) <= 48 * 48;
                        for (int ry = chunkMinRelY; ry <= chunkMaxRelY; ry++) {
                            if (ry < OUTER_MIN_REL_Y && !insideCylinder) {
                                indices[idx++] = -1;
                                continue;
                            }
                            int wy = anchor.baseY() + ry;
                            if (wy < minY || wy > maxY) {
                                indices[idx++] = -1;
                                continue;
                            }
                            pos.set(wx, wy, wz);
                            BlockState rawState = world.getBlockState(pos);
                            if (WaystonesIntegration.isWaystoneBlock(rawState.getBlock())) {
                                indices[idx++] = -1;
                                continue;
                            }
                            BlockEntity be = world.getBlockEntity(pos);
                            boolean skipVanillaLoot = IslaPensteinCustomEdits.isVanillaLootContainer(be);
                            BlockState state = skipVanillaLoot
                                    ? Blocks.AIR.getDefaultState()
                                    : sanitizeSavedState(rawState);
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

                SavedChunkData chunkData = new SavedChunkData(
                        chunkMinRelY,
                        chunkMaxRelY,
                        anchor.baseY(),
                        List.copyOf(decodedPalette),
                        IslaPensteinCustomEdits.toShortIndices(indices),
                        List.copyOf(blockEntities)
                );
                String key = chunkKey(relChunkX, relChunkZ);
                if (newChunks != null) {
                    newChunks.put(key, chunkData);
                } else {
                    SAVED_CHUNKS.put(key, chunkData);
                }
                savedCount++;
            }
        }

        if (newChunks != null) {
            SAVED_CHUNKS.clear();
            SAVED_CHUNKS.putAll(newChunks);
        }
        initialized = true;
        rebuildCustomChestCatalog();

        if (!writeToDisk(anchor.baseY())) {
            player.sendMessage(
                    Text.literal("Error al escribir cisterna_custom.nbt en disco; revisa los logs.")
                            .formatted(Formatting.RED),
                    false
            );
            return 0;
        }
        return savedCount;
    }

    public static synchronized void unloadMemoryCache() {
        SAVED_CHUNKS.clear();
        customChestKeys = Set.of();
        SELECTION_CACHE.clear();
        chestCatalogRevision++;
        initialized = false;
    }

    public static synchronized void clearAllSavedEdits() {
        SAVED_CHUNKS.clear();
        customChestKeys = Set.of();
        SELECTION_CACHE.clear();
        chestCatalogRevision++;
        initialized = true;
        try {
            Path configPath = FabricLoader.getInstance().getConfigDir().resolve("cisterna_custom.nbt");
            Path devResourcePath = resolveDevResourcePath();
            Files.deleteIfExists(configPath);
            Files.deleteIfExists(devResourcePath);
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al limpiar cisterna_custom.nbt", e);
        }
    }

    private static boolean writeToDisk(int savedBaseY) {
        try {
            NbtCompound root = new NbtCompound();
            root.putInt("SavedBaseY", savedBaseY);
            NbtCompound chunksTag = new NbtCompound();

            for (Map.Entry<String, SavedChunkData> entry : SAVED_CHUNKS.entrySet()) {
                SavedChunkData chunkData = entry.getValue();
                NbtCompound cTag = new NbtCompound();
                cTag.putInt("MinRelY", chunkData.minRelY());
                cTag.putInt("MaxRelY", chunkData.maxRelY());
                cTag.putInt("SavedBaseY", chunkData.savedBaseY());

                NbtList palList = new NbtList();
                for (BlockState state : chunkData.decodedPalette()) {
                    palList.add(NbtHelper.fromBlockState(state));
                }
                cTag.put("Palette", palList);
                cTag.putIntArray("Blocks", IslaPensteinCustomEdits.toIntIndices(chunkData.blockIndices()));

                NbtList beList = new NbtList();
                if (chunkData.blockEntities() != null) {
                    for (SavedBlockEntity savedBe : chunkData.blockEntities()) {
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

            Path configPath = FabricLoader.getInstance().getConfigDir().resolve("cisterna_custom.nbt");
            Files.createDirectories(configPath.getParent());
            NbtIo.writeCompressed(root, configPath);

            Path devResourcePath = resolveDevResourcePath();
            if (devResourcePath.getParent() != null && Files.exists(devResourcePath.getParent())) {
                NbtIo.writeCompressed(root, devResourcePath);
            }
            return true;
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al guardar cisterna_custom.nbt", e);
            return false;
        }
    }
}
