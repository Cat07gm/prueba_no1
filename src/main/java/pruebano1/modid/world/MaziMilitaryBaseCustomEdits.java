package pruebano1.modid.world;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructureStart;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.ChunkStatus;
import org.jetbrains.annotations.Nullable;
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

/** Persistencia de ediciones personalizadas para las 4 variantes de Bases Militares Mazis. */
public final class MaziMilitaryBaseCustomEdits {

    private static final int PLACE_FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS;

    public static final int MIN_DX = -MaziMilitaryBasePiece.BOX_RADIUS_XZ;
    public static final int MAX_DX = MaziMilitaryBasePiece.BOX_RADIUS_XZ;
    public static final int SIZE_X = MAX_DX - MIN_DX + 1;

    public static final int MIN_REL_Y = MaziMilitaryBasePiece.MIN_REL_Y;
    public static final int MAX_REL_Y = MaziMilitaryBasePiece.MAX_REL_Y;
    public static final int SIZE_Y = MAX_REL_Y - MIN_REL_Y + 1;

    public static final int MIN_DZ = -MaziMilitaryBasePiece.BOX_RADIUS_XZ;
    public static final int MAX_DZ = MaziMilitaryBasePiece.BOX_RADIUS_XZ;
    public static final int SIZE_Z = MAX_DZ - MIN_DZ + 1;

    private static final Map<Integer, SavedTemplate> SAVED_TEMPLATES = new ConcurrentHashMap<>();
    private static volatile boolean initialized = false;

    public record SavedBlockEntity(int dx, int relY, int dz, NbtCompound nbt) {
    }

    public record SavedTemplate(
            List<BlockState> decodedPalette,
            short[] blockIndices,
            List<SavedBlockEntity> blockEntities
    ) {
    }

    private MaziMilitaryBaseCustomEdits() {
    }

    public static String fileNameForVariant(int variant) {
        return switch (variant) {
            case 1 -> "mazi_watchtower_base_custom.nbt";
            case 2 -> "mazi_armored_barracks_custom.nbt";
            case 3 -> "mazi_mercancia_depot_custom.nbt";
            default -> "mazi_base_classic_custom.nbt";
        };
    }

    public static String labelForVariant(int variant) {
        return switch (variant) {
            case 1 -> "Torre de Vigilancia Mazi";
            case 2 -> "Cuartel Blindado Mazi";
            case 3 -> "Depósito de Mercancía Mazi";
            default -> "Base Militar Clásica Mazi";
        };
    }

    private static Path resolveDevResourcePath(String fileName) {
        Path parentSrc = Paths.get("..", "src", "main", "resources", "assets", Prueba_no1.MOD_ID, fileName);
        if (Files.exists(parentSrc.getParent())) {
            return parentSrc;
        }
        return Paths.get("src", "main", "resources", "assets", Prueba_no1.MOD_ID, fileName);
    }

    public static void ensureLoaded() {
        if (initialized) {
            return;
        }
        synchronized (MaziMilitaryBaseCustomEdits.class) {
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

    public static synchronized void reloadFromDisk() {
        SAVED_TEMPLATES.clear();
        for (int variant = 0; variant <= 3; variant++) {
            loadVariantFromDisk(variant);
        }
    }

    private static void loadVariantFromDisk(int variant) {
        String fileName = fileNameForVariant(variant);
        try {
            Path configPath = FabricLoader.getInstance().getConfigDir().resolve(fileName);
            Path devResourcePath = resolveDevResourcePath(fileName);

            NbtCompound root = null;
            if (Files.exists(configPath)) {
                root = NbtIo.readCompressed(configPath, NbtSizeTracker.ofUnlimitedBytes());
            } else if (Files.exists(devResourcePath)) {
                root = NbtIo.readCompressed(devResourcePath, NbtSizeTracker.ofUnlimitedBytes());
            } else {
                try (InputStream in = MaziMilitaryBaseCustomEdits.class.getResourceAsStream("/assets/" + Prueba_no1.MOD_ID + "/" + fileName)) {
                    if (in != null) {
                        root = NbtIo.readCompressed(in, NbtSizeTracker.ofUnlimitedBytes());
                    }
                }
            }

            if (root != null && root.contains("Blocks", NbtElement.INT_ARRAY_TYPE)) {
                NbtList palList = root.getList("Palette", NbtElement.COMPOUND_TYPE);
                List<NbtCompound> palette = new ArrayList<>(palList.size());
                for (int i = 0; i < palList.size(); i++) {
                    palette.add(palList.getCompound(i));
                }
                int[] indices = root.getIntArray("Blocks");
                List<SavedBlockEntity> beList = new ArrayList<>();
                if (root.contains("BlockEntities", NbtElement.LIST_TYPE)) {
                    NbtList beNbtList = root.getList("BlockEntities", NbtElement.COMPOUND_TYPE);
                    for (int i = 0; i < beNbtList.size(); i++) {
                        NbtCompound beTag = beNbtList.getCompound(i);
                        beList.add(new SavedBlockEntity(
                                beTag.getInt("dx"),
                                beTag.getInt("relY"),
                                beTag.getInt("dz"),
                                beTag.getCompound("data")
                        ));
                    }
                }
                if (indices.length == SIZE_X * SIZE_Z * SIZE_Y) {
                    SAVED_TEMPLATES.put(variant, new SavedTemplate(List.copyOf(decodePalette(palette)), IslaPensteinCustomEdits.toShortIndices(indices), List.copyOf(beList)));
                    Prueba_no1.LOGGER.info("Cargada plantilla personalizada para " + labelForVariant(variant) + ".");
                }
            }
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al cargar " + fileName, e);
        }
    }

    @Nullable
    public static MaziMilitaryBasePiece findNearestPiece(
            ServerWorld world,
            BlockPos origin,
            @Nullable Integer expectedVariant,
            int maxBlockDist
    ) {
        int ocx = origin.getX() >> 4;
        int ocz = origin.getZ() >> 4;
        int chunkRange = (maxBlockDist >> 4) + 2;
        long maxDistSq = (long) maxBlockDist * maxBlockDist;

        MaziMilitaryBasePiece best = null;
        long bestDistSq = Long.MAX_VALUE;

        for (int cx = ocx - chunkRange; cx <= ocx + chunkRange; cx++) {
            for (int cz = ocz - chunkRange; cz <= ocz + chunkRange; cz++) {
                Chunk chunk = world.getChunk(cx, cz, ChunkStatus.STRUCTURE_STARTS, false);
                if (chunk == null) {
                    continue;
                }
                for (StructureStart start : chunk.getStructureStarts().values()) {
                    if (start == null || !start.hasChildren()) {
                        continue;
                    }
                    for (StructurePiece piece : start.getChildren()) {
                        if (piece instanceof MaziMilitaryBasePiece base
                                && (expectedVariant == null || base.getVariant() == expectedVariant)) {
                            long dx = base.getCenterX() - origin.getX();
                            long dz = base.getCenterZ() - origin.getZ();
                            long distSq = dx * dx + dz * dz;
                            if (distSq <= maxDistSq && distSq < bestDistSq) {
                                bestDistSq = distSq;
                                best = base;
                            }
                        }
                    }
                }
            }
        }
        return best;
    }

    public static boolean applyCustomStructureIfPresent(
            StructureWorldAccess world,
            BlockBox chunkBox,
            int centerX,
            int baseY,
            int centerZ,
            int variant
    ) {
        ensureLoaded();
        SavedTemplate data = SAVED_TEMPLATES.get(variant);
        if (data == null) {
            return false;
        }

        List<BlockState> decodedPalette = data.decodedPalette();
        int bottomY = world.getBottomY();
        int topY = world.getTopYInclusive();
        BlockPos.Mutable pos = new BlockPos.Mutable();

        for (int ix = 0; ix < SIZE_X; ix++) {
            int dx = MIN_DX + ix;
            int wx = centerX + dx;
            if (wx < chunkBox.getMinX() || wx > chunkBox.getMaxX()) {
                continue;
            }
            for (int iz = 0; iz < SIZE_Z; iz++) {
                int dz = MIN_DZ + iz;
                int wz = centerZ + dz;
                if (wz < chunkBox.getMinZ() || wz > chunkBox.getMaxZ()) {
                    continue;
                }
                int colBase = (ix * SIZE_Z + iz) * SIZE_Y;
                for (int relY = MAX_REL_Y; relY >= MIN_REL_Y; relY--) {
                    int wy = baseY + relY;
                    if (wy < bottomY || wy > topY || wy < chunkBox.getMinY() || wy > chunkBox.getMaxY()) {
                        continue;
                    }
                    int palIndex = data.blockIndices()[colBase + (relY - MIN_REL_Y)];
                    if (palIndex >= 0 && palIndex < decodedPalette.size()) {
                        BlockState state = decodedPalette.get(palIndex);
                        pos.set(wx, wy, wz);
                        BlockState cur = world.getBlockState(pos);
                        if (cur != state) {
                            if (cur.hasBlockEntity()) {
                                world.getChunk(pos).removeBlockEntity(pos);
                            }
                            world.setBlockState(pos, state, PLACE_FLAGS);
                        }
                    }
                }
            }
        }

        if (data.blockEntities() != null) {
            List<SavedBlockEntity> beList = data.blockEntities();
            int[] chestIndices = new int[beList.size()];
            int[] barrelIndices = new int[beList.size()];
            int totalChests = 0;
            int totalBarrels = 0;
            for (int i = 0; i < beList.size(); i++) {
                chestIndices[i] = -1;
                barrelIndices[i] = -1;
                SavedBlockEntity sbe = beList.get(i);
                Block block = resolveTemplateBlockAt(data, sbe.dx(), sbe.relY(), sbe.dz());
                if (block instanceof ChestBlock) {
                    chestIndices[i] = totalChests++;
                } else if (block instanceof BarrelBlock) {
                    barrelIndices[i] = totalBarrels++;
                }
            }

            for (int i = 0; i < beList.size(); i++) {
                SavedBlockEntity sbe = beList.get(i);
                BlockPos targetPos = new BlockPos(centerX + sbe.dx(), baseY + sbe.relY(), centerZ + sbe.dz());
                if (!chunkBox.contains(targetPos)) {
                    continue;
                }
                BlockState stateAtPos = world.getBlockState(targetPos);
                try {
                    NbtCompound beData = sbe.nbt().copy();
                    beData.putInt("x", targetPos.getX());
                    beData.putInt("y", targetPos.getY());
                    beData.putInt("z", targetPos.getZ());

                    boolean isMaziChest = stateAtPos.getBlock() instanceof ChestBlock && chestIndices[i] >= 0;
                    boolean isMaziBarrel = stateAtPos.getBlock() instanceof BarrelBlock && barrelIndices[i] >= 0;
                    if (isMaziChest || isMaziBarrel) {
                        beData.remove("Items");
                        beData.remove("LootTable");
                        beData.remove("LootTableSeed");
                    }

                    boolean hasCustomLootTable = !isMaziChest && !isMaziBarrel
                            && beData.contains("LootTable", NbtElement.STRING_TYPE)
                            && !beData.getString("LootTable").isEmpty();

                    BlockEntity existingBe = world.getBlockEntity(targetPos);
                    if (existingBe != null) {
                        existingBe.read(beData, world.getRegistryManager());
                        if (hasCustomLootTable && existingBe instanceof LootableContainerBlockEntity lootable) {
                            Identifier id = Identifier.tryParse(beData.getString("LootTable"));
                            if (id != null) {
                                lootable.setLootTable(RegistryKey.of(RegistryKeys.LOOT_TABLE, id), world.getSeed() ^ targetPos.asLong());
                            }
                        }
                        existingBe.markDirty();
                    } else {
                        BlockEntity created = BlockEntity.createFromNbt(targetPos, stateAtPos, beData, world.getRegistryManager());
                        if (created != null) {
                            if (hasCustomLootTable && created instanceof LootableContainerBlockEntity lootable) {
                                Identifier id = Identifier.tryParse(beData.getString("LootTable"));
                                if (id != null) {
                                    lootable.setLootTable(RegistryKey.of(RegistryKeys.LOOT_TABLE, id), world.getSeed() ^ targetPos.asLong());
                                }
                            }
                            world.getChunk(targetPos).setBlockEntity(created);
                            created.markDirty();
                        }
                    }

                    if (isMaziChest) {
                        MaziMilitaryBasePiece.stockMaziLootChest(
                                world, targetPos, centerX, baseY, centerZ, variant, chestIndices[i], totalChests
                        );
                    } else if (isMaziBarrel) {
                        MaziMilitaryBasePiece.stockMaziSupplyBarrel(
                                world, targetPos, centerX, baseY, centerZ, variant, barrelIndices[i], totalChests, totalBarrels
                        );
                    }
                } catch (Exception e) {
                    Prueba_no1.LOGGER.warn("No se pudo restaurar BlockEntity en " + targetPos, e);
                }
            }
        }
        return true;
    }

    @Nullable
    private static Block resolveTemplateBlockAt(SavedTemplate data, int dx, int relY, int dz) {
        int ix = dx - MIN_DX;
        int iz = dz - MIN_DZ;
        int iy = relY - MIN_REL_Y;
        if (ix < 0 || ix >= SIZE_X || iz < 0 || iz >= SIZE_Z || iy < 0 || iy >= SIZE_Y) {
            return null;
        }
        int idx = (ix * SIZE_Z + iz) * SIZE_Y + iy;
        if (idx < 0 || idx >= data.blockIndices().length) {
            return null;
        }
        int palIndex = data.blockIndices()[idx];
        if (palIndex < 0 || palIndex >= data.decodedPalette().size()) {
            return null;
        }
        return data.decodedPalette().get(palIndex).getBlock();
    }

    /** Guarda cambios en la base Mazi más cercana y devuelve la variante guardada o -1 si falló. */
    public static synchronized int saveFromPlayer(ServerPlayerEntity player) {
        ensureLoaded();
        ServerWorld world = player.getServerWorld();
        if (world.getRegistryKey() != World.OVERWORLD) {
            player.sendMessage(Text.literal("Este comando solo funciona en el Overworld.").formatted(Formatting.RED), false);
            return -1;
        }
        MaziMilitaryBasePiece piece = findNearestPiece(world, player.getBlockPos(), null, 36);
        if (piece == null) {
            player.sendMessage(
                    Text.literal("Acércate a una Base Militar Mazi (radio 36 bloques) para guardar sus cambios.")
                            .formatted(Formatting.RED),
                    false
            );
            return -1;
        }

        int variant = piece.getVariant();
        int centerX = piece.getCenterX();
        int baseY = piece.getBaseY();
        int centerZ = piece.getCenterZ();
        int bottomY = world.getBottomY();
        int topY = world.getTopYInclusive();

        List<NbtCompound> palette = new ArrayList<>();
        List<BlockState> decodedPalette = new ArrayList<>();
        Map<BlockState, Integer> stateToIndex = new HashMap<>();
        int[] indices = new int[SIZE_X * SIZE_Z * SIZE_Y];
        List<SavedBlockEntity> blockEntities = new ArrayList<>();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        int idx = 0;

        for (int ix = 0; ix < SIZE_X; ix++) {
            int dx = MIN_DX + ix;
            int wx = centerX + dx;
            for (int iz = 0; iz < SIZE_Z; iz++) {
                int dz = MIN_DZ + iz;
                int wz = centerZ + dz;
                for (int iy = 0; iy < SIZE_Y; iy++) {
                    int relY = MIN_REL_Y + iy;
                    int wy = baseY + relY;
                    if (wy < bottomY || wy > topY) {
                        indices[idx++] = -1;
                        continue;
                    }
                    pos.set(wx, wy, wz);
                    BlockState state = world.getBlockState(pos);
                    Integer palIdx = stateToIndex.get(state);
                    if (palIdx == null) {
                        palIdx = palette.size();
                        stateToIndex.put(state, palIdx);
                        palette.add(NbtHelper.fromBlockState(state));
                        decodedPalette.add(state);
                    }
                    indices[idx++] = palIdx;

                    BlockEntity be = world.getBlockEntity(pos);
                    if (be != null) {
                        NbtCompound beNbt = be.createNbtWithIdentifyingData(world.getRegistryManager());
                        beNbt.remove("LootTableSeed");
                        blockEntities.add(new SavedBlockEntity(dx, relY, dz, beNbt));
                    }
                }
            }
        }

        SavedTemplate template = new SavedTemplate(List.copyOf(decodedPalette), IslaPensteinCustomEdits.toShortIndices(indices), List.copyOf(blockEntities));
        SAVED_TEMPLATES.put(variant, template);
        writeToDisk(variant, template);
        return variant;
    }

    public static synchronized void unloadMemoryCache() {
        SAVED_TEMPLATES.clear();
        initialized = false;
    }

    public static boolean repairNearest(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        if (world.getRegistryKey() != World.OVERWORLD) {
            player.sendMessage(Text.literal("Este comando solo funciona en el Overworld.").formatted(Formatting.RED), false);
            return false;
        }
        MaziMilitaryBasePiece piece = findNearestPiece(world, player.getBlockPos(), null, 45);
        if (piece == null) {
            player.sendMessage(
                    Text.literal("No se encontró ninguna Base Militar Mazi cercana (radio 45 bloques).")
                            .formatted(Formatting.RED),
                    false
            );
            return false;
        }
        piece.regenerateForRepair(world);
        player.sendMessage(
                Text.literal("Reparada " + labelForVariant(piece.getVariant()) + " en ("
                        + piece.getCenterX() + ", " + piece.getBaseY() + ", " + piece.getCenterZ() + ").")
                        .formatted(Formatting.GREEN),
                false
        );
        return true;
    }

    public static synchronized void clearVariant(int variant) {
        SAVED_TEMPLATES.remove(variant);
        String fileName = fileNameForVariant(variant);
        try {
            Files.deleteIfExists(FabricLoader.getInstance().getConfigDir().resolve(fileName));
            Files.deleteIfExists(Paths.get("..", "src", "main", "resources", "assets", Prueba_no1.MOD_ID, fileName));
            Files.deleteIfExists(Paths.get("src", "main", "resources", "assets", Prueba_no1.MOD_ID, fileName));
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al limpiar " + fileName, e);
        }
    }

    public static synchronized void clearAllSavedEdits() {
        for (int variant = 0; variant <= 3; variant++) {
            clearVariant(variant);
        }
    }

    private static void writeToDisk(int variant, SavedTemplate template) {
        String fileName = fileNameForVariant(variant);
        try {
            NbtCompound root = new NbtCompound();
            NbtList palList = new NbtList();
            for (BlockState state : template.decodedPalette()) {
                palList.add(NbtHelper.fromBlockState(state));
            }
            root.put("Palette", palList);
            root.putIntArray("Blocks", IslaPensteinCustomEdits.toIntIndices(template.blockIndices()));

            NbtList beList = new NbtList();
            if (template.blockEntities() != null) {
                for (SavedBlockEntity savedBe : template.blockEntities()) {
                    NbtCompound beTag = new NbtCompound();
                    beTag.putInt("dx", savedBe.dx());
                    beTag.putInt("relY", savedBe.relY());
                    beTag.putInt("dz", savedBe.dz());
                    beTag.put("data", savedBe.nbt());
                    beList.add(beTag);
                }
            }
            root.put("BlockEntities", beList);

            Path configPath = FabricLoader.getInstance().getConfigDir().resolve(fileName);
            Files.createDirectories(configPath.getParent());
            NbtIo.writeCompressed(root, configPath);

            Path devPath = resolveDevResourcePath(fileName);
            if (Files.exists(devPath.getParent())) {
                NbtIo.writeCompressed(root, devPath);
            }
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al guardar " + fileName, e);
        }
    }
}
