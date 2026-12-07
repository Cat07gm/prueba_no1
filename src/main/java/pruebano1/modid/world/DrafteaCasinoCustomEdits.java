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
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.World;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.block.MesaDrafteaDiazBlock;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class DrafteaCasinoCustomEdits {

    private static final int PLACE_FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE | Block.SKIP_DROPS;

    public static final int MIN_REL_Y = -8;
    public static final int MAX_REL_Y = 44;
    private static final int Y_COUNT = MAX_REL_Y - MIN_REL_Y + 1;
    private static final String FILE_NAME = "draftea_casino_custom.nbt";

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

    private DrafteaCasinoCustomEdits() {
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
        synchronized (DrafteaCasinoCustomEdits.class) {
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
                try (InputStream in = DrafteaCasinoCustomEdits.class.getResourceAsStream("/assets/" + Prueba_no1.MOD_ID + "/" + FILE_NAME)) {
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
                                    beCompound.getInt("relY"),
                                    beCompound.getInt("z"),
                                    beCompound.getCompound("data")
                            ));
                        }
                    }

                    if (indices.length == 16 * 16 * Y_COUNT) {
                        SAVED_CHUNKS.put(key, new SavedChunkData(List.copyOf(decodePalette(palette)), IslaPensteinCustomEdits.toShortIndices(indices), List.copyOf(beList)));
                    }
                }
                Prueba_no1.LOGGER.info("Cargados " + SAVED_CHUNKS.size() + " chunks personalizados de Draftea Tony Diaz.");
            }
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al cargar " + FILE_NAME, e);
        }
        return SAVED_CHUNKS.size();
    }

    /** La construcción termina en el borde blanco de la plaza; nada guardado más allá se aplica. */
    private static boolean isInsideBuildFootprint(int dx, int dz) {
        return dx >= DrafteaCasinoPiece.PLAZA_MIN_X && dx <= DrafteaCasinoPiece.PLAZA_MAX_X
                && dz >= DrafteaCasinoPiece.PLAZA_MIN_Z && dz <= DrafteaCasinoPiece.PLAZA_MAX_Z;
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

        for (int lx = 0; lx < 16; lx++) {
            int wx = baseX + lx;
            for (int lz = 0; lz < 16; lz++) {
                int wz = baseZ + lz;
                if (!isInsideBuildFootprint(wx - centerX, wz - centerZ)) {
                    continue;
                }
                int colBase = (lx * 16 + lz) * Y_COUNT;
                // Aplicar de arriba hacia abajo para evitar caídas o drops de decoración frágil.
                for (int relY = MAX_REL_Y; relY >= MIN_REL_Y; relY--) {
                    int palIndex = data.blockIndices()[colBase + (relY - MIN_REL_Y)];
                    if (palIndex >= 0 && palIndex < decodedPalette.size()) {
                        BlockState state = decodedPalette.get(palIndex);
                        pos.set(wx, baseY + relY, wz);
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
            for (SavedBlockEntity sbe : data.blockEntities()) {
                BlockPos targetPos = new BlockPos(baseX + sbe.relX(), baseY + sbe.relY(), baseZ + sbe.relZ());
                if (!isInsideBuildFootprint(targetPos.getX() - centerX, targetPos.getZ() - centerZ)) {
                    continue;
                }
                try {
                    NbtCompound beData = sbe.nbt().copy();
                    beData.putInt("x", targetPos.getX());
                    beData.putInt("y", targetPos.getY());
                    beData.putInt("z", targetPos.getZ());
                    BlockEntity be = world.getBlockEntity(targetPos);
                    if (be != null) {
                        be.read(beData, world.getRegistryManager());
                        be.markDirty();
                    } else {
                        BlockEntity created = BlockEntity.createFromNbt(
                                targetPos, world.getBlockState(targetPos), beData, world.getRegistryManager()
                        );
                        if (created != null) {
                            world.getChunk(targetPos).setBlockEntity(created);
                            created.markDirty();
                        }
                    }
                } catch (Exception e) {
                    Prueba_no1.LOGGER.warn("No se pudo restaurar BlockEntity en " + targetPos, e);
                }
            }
        }
    }

    /** Verifica y reconstruye mesas multibloque guardadas que cruzan bordes de chunk. */
    public static int restoreSavedMultiBlockTables(ServerWorld overworld, DrafteaCasinoManager.CasinoAnchor anchor) {
        if (overworld == null || anchor == null) {
            return 0;
        }
        ensureLoaded();
        if (SAVED_CHUNKS.isEmpty()) {
            return 0;
        }
        int restored = 0;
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
            List<BlockState> decodedPalette = data.decodedPalette();
            int chunkWorldX = (anchor.startChunkX() + relChunkX) << 4;
            int chunkWorldZ = (anchor.startChunkZ() + relChunkZ) << 4;
            int idx = 0;
            for (int lx = 0; lx < 16; lx++) {
                int wx = chunkWorldX + lx;
                for (int lz = 0; lz < 16; lz++) {
                    int wz = chunkWorldZ + lz;
                    for (int relY = MIN_REL_Y; relY <= MAX_REL_Y; relY++) {
                        int palIndex = data.blockIndices()[idx++];
                        if (palIndex < 0 || palIndex >= decodedPalette.size()) {
                            continue;
                        }
                        BlockState state = decodedPalette.get(palIndex);
                        if (!state.isOf(ModBlocks.MESA_DRAFTEA_DIAZ)
                                || state.get(MesaDrafteaDiazBlock.PART) != MesaDrafteaDiazBlock.CENTER_PART) {
                            continue;
                        }
                        if (!isInsideBuildFootprint(wx - anchor.centerX(), wz - anchor.centerZ())) {
                            continue;
                        }
                        for (int cx = (wx - 2) >> 4; cx <= (wx + 2) >> 4; cx++) {
                            for (int cz = (wz - 2) >> 4; cz <= (wz + 2) >> 4; cz++) {
                                overworld.getChunk(cx, cz);
                            }
                        }
                        MesaDrafteaDiazBlock.placeCompleteTable(
                                overworld,
                                new BlockPos(wx, anchor.baseY() + relY, wz),
                                state.get(MesaDrafteaDiazBlock.FACING)
                        );
                        restored++;
                    }
                }
            }
        }
        return restored;
    }

    /** Serializa o carga datos persistentes. */
    public static int saveCasinoFromPlayer(ServerPlayerEntity player, int chunkRadius) {
        ServerWorld world = player.getServerWorld();
        if (world.getRegistryKey() != World.OVERWORLD) {
            player.sendMessage(
                    Text.literal("Debes estar en el Overworld dentro del casino para guardar cambios.")
                            .formatted(Formatting.RED),
                    false
            );
            return 0;
        }

        DrafteaCasinoManager.CasinoAnchor anchor = DrafteaCasinoManager.getAnchor(world.getServer());
        if (anchor == null) {
            player.sendMessage(
                    Text.literal("No hay un casino registrado en este mundo.")
                            .formatted(Formatting.RED),
                    false
            );
            return 0;
        }

        BlockPos playerPos = player.getBlockPos();
        int distSq = (playerPos.getX() - anchor.centerX()) * (playerPos.getX() - anchor.centerX())
                + (playerPos.getZ() - anchor.centerZ()) * (playerPos.getZ() - anchor.centerZ());
        if (distSq > 140 * 140) {
            player.sendMessage(
                    Text.literal("Acércate al casino Draftea Tony Diaz (en " + anchor.centerX() + ", " + anchor.baseY() + ", " + anchor.centerZ() + ") para guardar los cambios.")
                            .formatted(Formatting.RED),
                    false
            );
            return 0;
        }

        ensureLoaded();
        int radius = Math.max(1, Math.min(DrafteaCasinoManager.CHUNK_RADIUS, chunkRadius));
        int savedChunks = 0;
        int savedBlockEntities = 0;
        BlockPos.Mutable pos = new BlockPos.Mutable();

        for (int relChunkX = -radius; relChunkX <= radius; relChunkX++) {
            for (int relChunkZ = -radius; relChunkZ <= radius; relChunkZ++) {
                int cx = anchor.startChunkX() + relChunkX;
                int cz = anchor.startChunkZ() + relChunkZ;
                world.getChunk(cx, cz);

                List<BlockState> paletteStates = new ArrayList<>();
                List<NbtCompound> paletteNbt = new ArrayList<>();
                List<SavedBlockEntity> chunkBlockEntities = new ArrayList<>();
                int[] indices = new int[16 * 16 * Y_COUNT];
                int idx = 0;
                int baseX = cx << 4;
                int baseZ = cz << 4;

                for (int lx = 0; lx < 16; lx++) {
                    for (int lz = 0; lz < 16; lz++) {
                        for (int relY = MIN_REL_Y; relY <= MAX_REL_Y; relY++) {
                            pos.set(baseX + lx, anchor.baseY() + relY, baseZ + lz);
                            BlockState state = world.getBlockState(pos);

                            int palIdx = paletteStates.indexOf(state);
                            if (palIdx == -1) {
                                palIdx = paletteStates.size();
                                paletteStates.add(state);
                                paletteNbt.add(NbtHelper.fromBlockState(state));
                            }
                            indices[idx++] = palIdx;

                            BlockEntity be = world.getBlockEntity(pos);
                            if (be != null) {
                                NbtCompound beTag = be.createNbtWithId(world.getRegistryManager());
                                chunkBlockEntities.add(new SavedBlockEntity(lx, relY, lz, beTag));
                                savedBlockEntities++;
                            }
                        }
                    }
                }

                SAVED_CHUNKS.put(chunkKey(relChunkX, relChunkZ), new SavedChunkData(List.copyOf(paletteStates), IslaPensteinCustomEdits.toShortIndices(indices), List.copyOf(chunkBlockEntities)));
                savedChunks++;
            }
        }

        writeAllToDisk();
        player.sendMessage(
                Text.literal("Se guardaron " + savedChunks + " chunks y " + savedBlockEntities + " elementos especiales (Drafteas, carteles, cofres) del casino.")
                        .formatted(Formatting.AQUA),
                false
        );
        return savedChunks;
    }

    public static synchronized void unloadMemoryCache() {
        SAVED_CHUNKS.clear();
        initialized = false;
    }

    public static synchronized void clearAllSavedEdits() {
        SAVED_CHUNKS.clear();
        try {
            Files.deleteIfExists(FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME));
            Files.deleteIfExists(resolveDevResourcePath());
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al borrar " + FILE_NAME, e);
        }
    }

    private static synchronized void writeAllToDisk() {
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

                if (entry.getValue().blockEntities() != null && !entry.getValue().blockEntities().isEmpty()) {
                    NbtList beList = new NbtList();
                    for (SavedBlockEntity sbe : entry.getValue().blockEntities()) {
                        NbtCompound beCompound = new NbtCompound();
                        beCompound.putInt("x", sbe.relX());
                        beCompound.putInt("relY", sbe.relY());
                        beCompound.putInt("z", sbe.relZ());
                        beCompound.put("data", sbe.nbt());
                        beList.add(beCompound);
                    }
                    cTag.put("BlockEntities", beList);
                }

                chunksTag.put(entry.getKey(), cTag);
            }
            root.put("Chunks", chunksTag);

            Path configPath = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
            Files.createDirectories(configPath.getParent());
            NbtIo.writeCompressed(root, configPath);

            Path devResourcePath = resolveDevResourcePath();
            if (Files.exists(devResourcePath.getParent())) {
                NbtIo.writeCompressed(root, devResourcePath);
            }
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al guardar " + FILE_NAME, e);
        }
    }
}
