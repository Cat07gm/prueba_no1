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
import net.minecraft.world.chunk.WorldChunk;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class CasaJoseTorresCustomEdits {

    public static final int MIN_REL_Y = -8;
    public static final int MAX_REL_Y = 38;
    private static final int Y_COUNT = MAX_REL_Y - MIN_REL_Y + 1;

    public static final RegistryKey<LootTable> CHEST_LOOT_TABLE = RegistryKey.of(
            RegistryKeys.LOOT_TABLE,
            Identifier.of(Prueba_no1.MOD_ID, "chests/casa_jose_torres")
    );
    public static final RegistryKey<LootTable> CUACKTOTEM_CHEST_LOOT_TABLE = RegistryKey.of(
            RegistryKeys.LOOT_TABLE,
            Identifier.of(Prueba_no1.MOD_ID, "chests/casa_jose_torres_cuacktotem")
    );

    public record HouseChestKey(int offsetX, int relY, int offsetZ) implements Comparable<HouseChestKey> {
        @Override
        public int compareTo(HouseChestKey other) {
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
    private static volatile List<HouseChestKey> sortedHouseChests = List.of();
    private static volatile Set<HouseChestKey> houseChestKeys = Set.of();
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
        synchronized (CasaJoseTorresCustomEdits.class) {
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
        sortedHouseChests = List.of();
        houseChestKeys = Set.of();
        List<HouseChestKey> collectedChests = new ArrayList<>();
        Set<HouseChestKey> collectedKeySet = new java.util.HashSet<>();
        try {
            Path devResourcePath = Paths.get("..", "src", "main", "resources", "assets", Prueba_no1.MOD_ID, "casa_jose_torres_custom.nbt");
            Path configPath = FabricLoader.getInstance().getConfigDir().resolve("casa_jose_torres_custom.nbt");

            NbtCompound root = null;
            if (Files.exists(configPath)) {
                root = NbtIo.readCompressed(configPath, NbtSizeTracker.ofUnlimitedBytes());
            } else if (Files.exists(devResourcePath)) {
                root = NbtIo.readCompressed(devResourcePath, NbtSizeTracker.ofUnlimitedBytes());
            } else {
                try (InputStream in = CasaJoseTorresCustomEdits.class.getResourceAsStream("/assets/" + Prueba_no1.MOD_ID + "/casa_jose_torres_custom.nbt")) {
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
                            if (validChunkKey && "minecraft:chest".equals(dataTag.getString("id"))) {
                                int offsetX = (relChunkX << 4) + savedBe.relX();
                                int offsetZ = (relChunkZ << 4) + savedBe.relZ();
                                if (Math.abs(offsetX - 8) <= CasaJoseTorresPiece.FLAT_BOX_HALF
                                        && Math.abs(offsetZ - 8) <= CasaJoseTorresPiece.FLAT_BOX_HALF) {
                                    HouseChestKey chestKey = new HouseChestKey(offsetX, savedBe.relY(), offsetZ);
                                    if (collectedKeySet.add(chestKey)) {
                                        collectedChests.add(chestKey);
                                    }
                                }
                            }
                        }
                    }

                    if (indices.length == 16 * 16 * Y_COUNT) {
                        SAVED_CHUNKS.put(key, new SavedChunkData(List.copyOf(decodePalette(palette)), IslaPensteinCustomEdits.toShortIndices(indices), List.copyOf(beList)));
                    }
                }
                Collections.sort(collectedChests);
                sortedHouseChests = List.copyOf(collectedChests);
                houseChestKeys = Set.copyOf(collectedKeySet);
                Prueba_no1.LOGGER.info("Cargados " + SAVED_CHUNKS.size() + " chunks personalizados de La Casa de José Torres (" + sortedHouseChests.size() + " cofres).");
            }
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al cargar casa_jose_torres_custom.nbt", e);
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
        BlockState airState = Blocks.AIR.getDefaultState();
        BlockState grassState = Blocks.GRASS_BLOCK.getDefaultState();
        int idx = 0;

        for (int lx = 0; lx < 16; lx++) {
            int wx = baseX + lx;
            int dx = wx - centerX;
            for (int lz = 0; lz < 16; lz++) {
                int wz = baseZ + lz;
                int dz = wz - centerZ;
                if (!isInsideCustomEstateFootprint(dx, dz)) {
                    idx += Y_COUNT;
                    continue;
                }
                if (Math.max(Math.abs(dx), Math.abs(dz)) >= 134
                        && !isOuterBorderProtectedFeature(dx, dz)
                        && hasBakedOuterTerrainDefect(data.blockIndices(), idx, decodedPalette)) {
                    idx += Y_COUNT;
                    continue;
                }

                int ry1PalIdx = data.blockIndices()[idx + (1 - MIN_REL_Y)];
                boolean hadWildLogAtBase = ry1PalIdx >= 0 && ry1PalIdx < decodedPalette.size()
                        && isBakedWildLog(decodedPalette.get(ry1PalIdx), dx, dz);

                for (int ry = MIN_REL_Y; ry <= MAX_REL_Y; ry++) {
                    int wy = baseY + ry;
                    int palIndex = data.blockIndices()[idx++];
                    if (palIndex >= 0 && palIndex < decodedPalette.size()) {
                        BlockState state = decodedPalette.get(palIndex);
                        if (ry >= 1 && isBakedWildBiomeVegetation(state, dx, dz)) {
                            state = airState;
                        } else if (ry == 0 && hadWildLogAtBase && (state.isOf(Blocks.DIRT) || state.isOf(Blocks.PODZOL))) {
                            state = grassState;
                        } else if (ry < 0 && (state.isOf(Blocks.CAVE_AIR) || state.isOf(Blocks.LAVA))) {
                            state = (ry >= -3 ? Blocks.DIRT : Blocks.STONE).getDefaultState();
                        }
                        pos.set(wx, wy, wz);
                        if (world.getBlockState(pos) != state) {
                            world.setBlockState(pos, state, PLACE_FLAGS);
                        }
                    }
                }
            }
        }

        if (data.blockEntities() != null) {
            long worldSeed = world.toServerWorld().getSeed();
            boolean isMainServerThread = world instanceof ServerWorld sw && sw.getServer().isOnThread();
            CasaJoseTorresWorldState worldState = isMainServerThread
                    ? CasaJoseTorresWorldState.get(((ServerWorld) world).getServer().getOverworld())
                    : null;

            for (SavedBlockEntity savedBe : data.blockEntities()) {
                int beWx = baseX + savedBe.relX();
                int beWz = baseZ + savedBe.relZ();
                if (!isInsideCustomEstateFootprint(beWx - centerX, beWz - centerZ)) {
                    continue;
                }
                BlockPos bePos = new BlockPos(beWx, baseY + savedBe.relY(), beWz);
                BlockState stateAtPos = world.getBlockState(bePos);
                NbtCompound nbtCopy = savedBe.nbt().copy();
                nbtCopy.putInt("x", bePos.getX());
                nbtCopy.putInt("y", bePos.getY());
                nbtCopy.putInt("z", bePos.getZ());

                RegistryKey<LootTable> chestLootTable = null;
                if (stateAtPos.isOf(Blocks.CHEST)
                        && !nbtCopy.contains("LootTable", NbtElement.STRING_TYPE)
                        && (!nbtCopy.contains("Items", NbtElement.LIST_TYPE)
                            || nbtCopy.getList("Items", NbtElement.COMPOUND_TYPE).isEmpty())) {
                    chestLootTable = resolveLootTableForChest(worldSeed, toHouseChestKey(startChunkX, baseY, startChunkZ, bePos));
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
            }
        }
    }

    private static HouseChestKey toHouseChestKey(int startChunkX, int baseY, int startChunkZ, BlockPos pos) {
        return new HouseChestKey(
                pos.getX() - (startChunkX << 4),
                pos.getY() - baseY,
                pos.getZ() - (startChunkZ << 4)
        );
    }

    @Nullable
    public static RegistryKey<LootTable> resolveLootTableForChest(long worldSeed, HouseChestKey key) {
        ensureLoaded();
        List<HouseChestKey> chests = sortedHouseChests;
        Set<HouseChestKey> keySet = houseChestKeys;
        if (chests.isEmpty() || !keySet.contains(key)) {
            return null;
        }
        if (chests.size() == 1) {
            return chests.get(0).equals(key) ? CUACKTOTEM_CHEST_LOOT_TABLE : CHEST_LOOT_TABLE;
        }
        java.util.Random rng = new java.util.Random(worldSeed ^ 0x435541434B544F54L);
        int firstIdx = rng.nextInt(chests.size());
        HouseChestKey firstKey = chests.get(firstIdx);

        List<HouseChestKey> candidates = new ArrayList<>(chests.size());
        for (int i = 0; i < chests.size(); i++) {
            if (i == firstIdx) {
                continue;
            }
            HouseChestKey candidate = chests.get(i);
            int manhattan = Math.abs(candidate.offsetX() - firstKey.offsetX())
                    + Math.abs(candidate.relY() - firstKey.relY())
                    + Math.abs(candidate.offsetZ() - firstKey.offsetZ());
            if (manhattan >= 6) {
                candidates.add(candidate);
            }
        }
        HouseChestKey secondKey = !candidates.isEmpty()
                ? candidates.get(rng.nextInt(candidates.size()))
                : chests.get((firstIdx + 1) % chests.size());

        return (key.equals(firstKey) || key.equals(secondKey))
                ? CUACKTOTEM_CHEST_LOOT_TABLE
                : CHEST_LOOT_TABLE;
    }

    public static void stockExistingWorldChestIfNeeded(
            ServerWorld world,
            CasaJoseTorresStructure.HouseAnchor anchor,
            CasaJoseTorresWorldState state,
            BlockPos pos,
            LootableContainerBlockEntity chest
    ) {
        WorldChunk loadedChunk = world.getChunkManager().getWorldChunk(pos.getX() >> 4, pos.getZ() >> 4);
        stockChestInLoadedChunkIfNeeded(world, loadedChunk, anchor, state, pos, chest);
    }

    public static void stockChestInLoadedChunkIfNeeded(
            ServerWorld world,
            @Nullable WorldChunk loadedChunk,
            CasaJoseTorresStructure.HouseAnchor anchor,
            CasaJoseTorresWorldState state,
            BlockPos pos,
            LootableContainerBlockEntity chest
    ) {
        if (loadedChunk == null
                || state.isChestStocked(pos)
                || !loadedChunk.getBlockState(pos).isOf(Blocks.CHEST)) {
            return;
        }
        if (chest.getLootTable() != null || !chest.isEmpty()) {
            state.markChestStocked(pos);
            return;
        }
        HouseChestKey key = toHouseChestKey(anchor.startChunkX(), anchor.baseY(), anchor.startChunkZ(), pos);
        RegistryKey<LootTable> lootTable = resolveLootTableForChest(world.getSeed(), key);
        if (lootTable == null) {
            return;
        }
        chest.setLootTable(lootTable, world.getSeed() ^ pos.asLong());
        chest.markDirty();
        state.markChestStocked(pos);
    }

    private static boolean isInsideCustomEstateFootprint(int dx, int dz) {
        return (Math.abs(dx) <= 156 && Math.abs(dz) <= 156)
                || (Math.abs(dx) <= 17 && dz >= 154 && dz <= 162);
    }

    private static boolean isOuterBorderProtectedFeature(int dx, int dz) {
        return (Math.abs(dx) <= 64 && dz >= -148 && dz <= -48)
                || (Math.abs(dx) <= 18 && dz >= 146 && dz <= 162);
    }

    private static boolean hasBakedOuterTerrainDefect(
            short[] blockIndices,
            int colBaseIdx,
            List<BlockState> decodedPalette
    ) {
        int palSize = decodedPalette.size();
        int palIdx0 = blockIndices[colBaseIdx + (0 - MIN_REL_Y)];
        if (palIdx0 >= 0 && palIdx0 < palSize) {
            BlockState state0 = decodedPalette.get(palIdx0);
            if (state0.isOf(Blocks.AIR)
                    || state0.isOf(Blocks.CAVE_AIR)
                    || state0.isOf(Blocks.WATER)
                    || state0.isOf(Blocks.SEAGRASS)
                    || state0.isOf(Blocks.TALL_SEAGRASS)
                    || state0.isOf(Blocks.STONE)
                    || state0.isOf(Blocks.GRANITE)
                    || state0.isOf(Blocks.DIORITE)
                    || state0.isOf(Blocks.ANDESITE)
                    || state0.isOf(Blocks.SAND)
                    || state0.isOf(Blocks.SANDSTONE)
                    || state0.isOf(Blocks.GRAVEL)
                    || state0.isOf(Blocks.COAL_ORE)
                    || state0.isOf(Blocks.IRON_ORE)
                    || state0.isOf(Blocks.COPPER_ORE)
                    || state0.isOf(Blocks.LAPIS_ORE)) {
                return true;
            }
        }
        for (int ry = 1; ry <= MAX_REL_Y; ry++) {
            int palIdx = blockIndices[colBaseIdx + (ry - MIN_REL_Y)];
            if (palIdx < 0 || palIdx >= palSize) {
                continue;
            }
            BlockState st = decodedPalette.get(palIdx);
            if (st.isOf(Blocks.GRASS_BLOCK)
                    || st.isOf(Blocks.DIRT)
                    || st.isOf(Blocks.COARSE_DIRT)
                    || st.isOf(Blocks.PODZOL)
                    || st.isOf(Blocks.STONE)
                    || st.isOf(Blocks.GRANITE)
                    || st.isOf(Blocks.DIORITE)
                    || st.isOf(Blocks.ANDESITE)
                    || st.isOf(Blocks.SAND)
                    || st.isOf(Blocks.SANDSTONE)
                    || st.isOf(Blocks.GRAVEL)
                    || st.isOf(Blocks.CLAY)
                    || st.isOf(Blocks.SUGAR_CANE)
                    || st.isOf(Blocks.WATER)
                    || st.isOf(Blocks.SEAGRASS)
                    || st.isOf(Blocks.TALL_SEAGRASS)
                    || st.isOf(Blocks.COAL_ORE)
                    || st.isOf(Blocks.IRON_ORE)
                    || st.isOf(Blocks.COPPER_ORE)
                    || st.isOf(Blocks.LAPIS_ORE)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isBakedWildLog(BlockState st, int dx, int dz) {
        if (st.isOf(Blocks.DARK_OAK_LOG)) {
            return !(dx == -42 && (dz == 5 || dz == 6));
        }
        return st.isOf(Blocks.ACACIA_LOG)
                || st.isOf(Blocks.OAK_LOG)
                || st.isOf(Blocks.BIRCH_LOG)
                || st.isOf(Blocks.JUNGLE_LOG)
                || st.isOf(Blocks.MANGROVE_LOG)
                || st.isOf(Blocks.CHERRY_LOG)
                || st.isOf(Blocks.PALE_OAK_LOG);
    }

    private static boolean isBakedWildBiomeVegetation(BlockState st, int dx, int dz) {
        if (isBakedWildLog(st, dx, dz)) {
            return true;
        }
        if (st.getBlock() instanceof LeavesBlock) {
            return !st.contains(LeavesBlock.PERSISTENT) || !st.get(LeavesBlock.PERSISTENT);
        }
        return st.isOf(Blocks.VINE)
                || st.isOf(Blocks.CAVE_VINES)
                || st.isOf(Blocks.CAVE_VINES_PLANT)
                || st.isOf(Blocks.WEEPING_VINES)
                || st.isOf(Blocks.WEEPING_VINES_PLANT)
                || st.isOf(Blocks.TWISTING_VINES)
                || st.isOf(Blocks.TWISTING_VINES_PLANT)
                || st.isOf(Blocks.SHORT_GRASS)
                || st.isOf(Blocks.TALL_GRASS)
                || st.isOf(Blocks.FERN)
                || st.isOf(Blocks.LARGE_FERN)
                || st.isOf(Blocks.DEAD_BUSH)
                || st.isOf(Blocks.MOSS_CARPET)
                || st.isOf(Blocks.BAMBOO)
                || st.isOf(Blocks.BAMBOO_SAPLING)
                || st.isOf(Blocks.COCOA)
                || st.isOf(Blocks.MELON)
                || st.isOf(Blocks.PUMPKIN)
                || st.isOf(Blocks.BEE_NEST)
                || st.isOf(Blocks.POPPY)
                || st.isOf(Blocks.DANDELION)
                || st.isOf(Blocks.OXEYE_DAISY)
                || st.isOf(Blocks.CORNFLOWER)
                || st.isOf(Blocks.AZURE_BLUET)
                || st.isOf(Blocks.ALLIUM)
                || st.isOf(Blocks.LILY_OF_THE_VALLEY)
                || st.isOf(Blocks.SUGAR_CANE)
                || st.isOf(Blocks.SEAGRASS)
                || st.isOf(Blocks.TALL_SEAGRASS);
    }

    public static synchronized int saveHouseFromPlayer(ServerPlayerEntity player, int chunkRadius) {
        ensureLoaded();
        ServerWorld world = player.getServerWorld();
        CasaJoseTorresStructure.HouseAnchor anchor = CasaJoseTorresStructure.getOrResolveUniqueAnchor(world);
        if (anchor == null) {
            player.sendMessage(
                    Text.literal("No se pudo resolver la ubicación de La Casa de José Torres.")
                            .formatted(Formatting.RED),
                    false
            );
            return 0;
        }

        int playerChunkX = player.getBlockPos().getX() >> 4;
        int playerChunkZ = player.getBlockPos().getZ() >> 4;
        if (Math.abs(playerChunkX - anchor.startChunkX()) > CasaJoseTorresStructure.CHUNK_RADIUS + 2
                || Math.abs(playerChunkZ - anchor.startChunkZ()) > CasaJoseTorresStructure.CHUNK_RADIUS + 2) {
            player.sendMessage(
                    Text.literal("Debes estar dentro de La Casa de José Torres para guardar cambios.")
                            .formatted(Formatting.RED),
                    false
            );
            return 0;
        }

        ChunkPos centerChunk = new ChunkPos( player.getBlockPos() );
        BlockPos.Mutable pos = new BlockPos.Mutable();
        int savedCount = 0;

        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                int cx = centerChunk.x + dx;
                int cz = centerChunk.z + dz;
                int relChunkX = cx - anchor.startChunkX();
                int relChunkZ = cz - anchor.startChunkZ();

                if (Math.abs(relChunkX) > CasaJoseTorresStructure.CHUNK_RADIUS
                        || Math.abs(relChunkZ) > CasaJoseTorresStructure.CHUNK_RADIUS) {
                    continue;
                }

                List<NbtCompound> palette = new ArrayList<>();
                List<BlockState> decodedPalette = new ArrayList<>();
                Map<BlockState, Integer> stateToIndex = new java.util.HashMap<>();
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

                SAVED_CHUNKS.put(chunkKey(relChunkX, relChunkZ), new SavedChunkData(List.copyOf(decodedPalette), IslaPensteinCustomEdits.toShortIndices(indices), List.copyOf(blockEntities)));
                savedCount++;
            }
        }

        writeToDisk();
        return savedCount;
    }

    public static synchronized void unloadMemoryCache() {
        SAVED_CHUNKS.clear();
        sortedHouseChests = List.of();
        houseChestKeys = Set.of();
        initialized = false;
    }

    public static synchronized void clearAllSavedEdits() {
        SAVED_CHUNKS.clear();
        sortedHouseChests = List.of();
        houseChestKeys = Set.of();
        try {
            Path configPath = FabricLoader.getInstance().getConfigDir().resolve("casa_jose_torres_custom.nbt");
            Path devResourcePath = Paths.get("..", "src", "main", "resources", "assets", Prueba_no1.MOD_ID, "casa_jose_torres_custom.nbt");
            Files.deleteIfExists(configPath);
            Files.deleteIfExists(devResourcePath);
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al limpiar casa_jose_torres_custom.nbt", e);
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

            Path configPath = FabricLoader.getInstance().getConfigDir().resolve("casa_jose_torres_custom.nbt");
            Files.createDirectories(configPath.getParent());
            NbtIo.writeCompressed(root, configPath);

            Path devDir = Paths.get("..", "src", "main", "resources", "assets", Prueba_no1.MOD_ID);
            if (Files.exists(devDir)) {
                NbtIo.writeCompressed(root, devDir.resolve("casa_jose_torres_custom.nbt"));
            }
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al guardar casa_jose_torres_custom.nbt", e);
        }
    }
}
