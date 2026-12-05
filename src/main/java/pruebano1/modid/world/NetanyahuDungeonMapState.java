package pruebano1.modid.world;

import net.minecraft.block.MapColor;
import net.minecraft.block.MapColor.Brightness;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.MapColorComponent;
import net.minecraft.component.type.MapIdComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.map.MapDecorationType;
import net.minecraft.item.map.MapDecorationTypes;
import net.minecraft.item.map.MapState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;
import net.minecraft.world.World;
import net.minecraft.world.biome.source.BiomeSource;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.noise.NoiseConfig;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Gestión de estado y lógica del sistema. */
public class NetanyahuDungeonMapState extends PersistentState {

    private static final String STATE_KEY = Prueba_no1.MOD_ID + "_netanyahu_dungeon_maps";
    private static final String TAG_MAPS = "CachedMaps";
    private static final String TAG_UNLOCKED_STAGE = "UnlockedStageOrdinal";
    private static final String KEY_PREFIX = "v2_";

    public static final Type<NetanyahuDungeonMapState> TYPE = new Type<>(
            NetanyahuDungeonMapState::new,
            NetanyahuDungeonMapState::fromNbt,
            null
    );

    private final Map<String, Integer> cachedMapIds = new HashMap<>();
    private int unlockedStageOrdinal = 0;

    public NetanyahuDungeonMapState() {
    }

    public static NetanyahuDungeonMapState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        NetanyahuDungeonMapState state = new NetanyahuDungeonMapState();
        int maxStage = DungeonStage.values().length - 1;
        state.unlockedStageOrdinal = MathHelper.clamp(nbt.getInt(TAG_UNLOCKED_STAGE), 0, maxStage);
        if (nbt.contains(TAG_MAPS, NbtElement.COMPOUND_TYPE)) {
            NbtCompound maps = nbt.getCompound(TAG_MAPS);
            for (String key : maps.getKeys()) {
                state.cachedMapIds.put(key, maps.getInt(key));
            }
        }
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        nbt.putInt(TAG_UNLOCKED_STAGE, this.unlockedStageOrdinal);
        NbtCompound maps = new NbtCompound();
        for (Map.Entry<String, Integer> entry : this.cachedMapIds.entrySet()) {
            maps.putInt(entry.getKey(), entry.getValue());
        }
        nbt.put(TAG_MAPS, maps);
        return nbt;
    }

    @Nullable
    public static NetanyahuDungeonMapState get(MinecraftServer server) {
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return null;
        }
        PersistentStateManager manager = overworld.getPersistentStateManager();
        return manager.getOrCreate(TYPE, STATE_KEY);
    }

    public synchronized int getUnlockedStageOrdinal() {
        return this.unlockedStageOrdinal;
    }

    public synchronized boolean isStageUnlocked(DungeonStage stage) {
        return stage.ordinal() <= this.unlockedStageOrdinal;
    }

    public synchronized void setUnlockedStageOrdinalForAdmin(int ordinal) {
        int clamped = MathHelper.clamp(ordinal, 0, DungeonStage.values().length - 1);
        if (this.unlockedStageOrdinal != clamped) {
            this.unlockedStageOrdinal = clamped;
            this.markDirty();
        }
    }

    public synchronized boolean unlockStage(@Nullable DungeonStage stage) {
        if (stage == null) {
            return false;
        }
        if (stage.ordinal() > this.unlockedStageOrdinal) {
            this.unlockedStageOrdinal = stage.ordinal();
            this.markDirty();
            return true;
        }
        return false;
    }

    public synchronized boolean onStageMapRedeemed(DungeonStage redeemedStage) {
        if (redeemedStage == DungeonStage.ISLA_PENSTEIN) {
            return false;
        }
        int maxOrdinal = DungeonStage.values().length - 1;
        if (redeemedStage.ordinal() >= this.unlockedStageOrdinal && this.unlockedStageOrdinal < maxOrdinal) {
            this.unlockedStageOrdinal = redeemedStage.ordinal() + 1;
            this.markDirty();
            return true;
        }
        return false;
    }

    public synchronized ItemStack createOrGetDungeonMap(ServerWorld sourceWorld, BlockPos originPos, DungeonStage stage) {
        MinecraftServer server = sourceWorld.getServer();
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return new ItemStack(Items.MAP);
        }

        ResolvedTarget target = resolveStageTarget(server, overworld, originPos, stage);
        if (target == null) {
            return buildFallbackMap(stage);
        }

        Integer existingId = this.cachedMapIds.get(target.cacheKey());
        ItemStack mapStack;
        if (existingId != null && target.world().getMapState(new MapIdComponent(existingId)) != null) {
            mapStack = new ItemStack(Items.FILLED_MAP);
            mapStack.set(DataComponentTypes.MAP_ID, new MapIdComponent(existingId));
        } else {
            MapState draft = MapState.of(
                    target.pos().getX(),
                    target.pos().getZ(),
                    (byte) 2,
                    true,
                    true,
                    target.world().getRegistryKey()
            );
            int step = 1 << draft.scale;
            int markPx = MathHelper.clamp(64 + ((target.pos().getX() - draft.centerX) / step), 16, 111);
            int markPz = MathHelper.clamp(64 + ((target.pos().getZ() - draft.centerZ) / step), 16, 111);
            drawStageArtwork(draft, markPx, markPz, stage);

            MapState lockedState = draft.copy();
            MapIdComponent createdId = target.world().increaseAndGetMapId();
            target.world().putMapState(createdId, lockedState);

            this.cachedMapIds.put(target.cacheKey(), createdId.id());
            this.markDirty();

            mapStack = new ItemStack(Items.FILLED_MAP);
            mapStack.set(DataComponentTypes.MAP_ID, createdId);
        }

        MapState.addDecorationsNbt(mapStack, target.pos(), "+", decorationForStage(stage));
        mapStack.set(DataComponentTypes.MAP_COLOR, new MapColorComponent(colorForStage(stage)));
        mapStack.set(DataComponentTypes.ITEM_NAME,
                Text.translatable("item.prueba_no1.map." + stage.getId()).formatted(formattingForStage(stage)));
        mapStack.set(DataComponentTypes.LORE, buildLore(stage));
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, mapStack, nbt -> nbt.putString("NetanyahuStage", stage.getId()));
        return mapStack;
    }

    private static ItemStack buildFallbackMap(DungeonStage stage) {
        ItemStack stack = new ItemStack(Items.MAP);
        stack.set(DataComponentTypes.ITEM_NAME,
                Text.translatable("item.prueba_no1.map." + stage.getId()).formatted(formattingForStage(stage)));
        stack.set(DataComponentTypes.LORE, buildLore(stage));
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, nbt -> nbt.putString("NetanyahuStage", stage.getId()));
        return stack;
    }

    private static LoreComponent buildLore(DungeonStage stage) {
        List<Text> lines = new ArrayList<>(3);
        lines.add(Text.literal("Etapa " + romanStage(stage) + " · " + stage.getDungeonDisplayName())
                .formatted(Formatting.GOLD));
        if (stage == DungeonStage.ANTI_LON_TERRY) {
            lines.add(Text.literal("Dimensión: El End").formatted(Formatting.LIGHT_PURPLE));
        }
        lines.add(Text.literal("Sigue la marca en la carta para hallar el destino.")
                .formatted(Formatting.GRAY));
        return new LoreComponent(lines);
    }

    public static String romanStage(DungeonStage stage) {
        return switch (stage) {
            case ISLA_PENSTEIN -> "I";
            case CASA_JOSE_TORRES -> "II";
            case CASA_BLANCA -> "III";
            case PALACIO_NACIONAL -> "IV";
            case CISTERNA -> "V";
            case ANTI_LON_TERRY -> "VI";
        };
    }

    private static RegistryEntry<MapDecorationType> decorationForStage(DungeonStage stage) {
        return switch (stage) {
            case ISLA_PENSTEIN, PALACIO_NACIONAL -> MapDecorationTypes.RED_X;
            case CASA_JOSE_TORRES, ANTI_LON_TERRY -> MapDecorationTypes.TARGET_X;
            case CASA_BLANCA, CISTERNA -> MapDecorationTypes.TARGET_POINT;
        };
    }

    private static int colorForStage(DungeonStage stage) {
        return switch (stage) {
            case ISLA_PENSTEIN -> 0x2B7DE9;
            case CASA_JOSE_TORRES -> 0xE09F3E;
            case CASA_BLANCA -> 0xD62828;
            case PALACIO_NACIONAL -> 0x2A9D8F;
            case CISTERNA -> 0x1D4ED8;
            case ANTI_LON_TERRY -> 0x9333EA;
        };
    }

    private static Formatting formattingForStage(DungeonStage stage) {
        return switch (stage) {
            case ISLA_PENSTEIN -> Formatting.AQUA;
            case CASA_JOSE_TORRES -> Formatting.GOLD;
            case CASA_BLANCA -> Formatting.RED;
            case PALACIO_NACIONAL -> Formatting.GREEN;
            case CISTERNA -> Formatting.BLUE;
            case ANTI_LON_TERRY -> Formatting.LIGHT_PURPLE;
        };
    }

    private static void drawStageArtwork(MapState state, int markPx, int markPz, DungeonStage stage) {
        switch (stage) {
            case ISLA_PENSTEIN -> drawNauticalChart(state, markPx, markPz);
            case CASA_JOSE_TORRES -> drawSepiaTopographicChart(state, markPx, markPz);
            case CASA_BLANCA -> drawTacticalBlueprint(state, markPx, markPz);
            case PALACIO_NACIONAL -> drawImperialJadeCodex(state, markPx, markPz);
            case CISTERNA -> drawHydraulicSonarChart(state, markPx, markPz);
            case ANTI_LON_TERRY -> drawAstralVoidChart(state, markPx, markPz);
        }
    }

    private static void drawNauticalChart(MapState s, int mx, int mz) {
        for (int z = 0; z < 128; z++) {
            for (int x = 0; x < 128; x++) {
                boolean wave = ((x + (z * 3)) % 14 == 0) || ((x - z + 256) % 23 == 0);
                MapColor color = wave ? MapColor.LIGHT_BLUE : MapColor.WATER_BLUE;
                Brightness br = ((x / 8 + z / 8) & 1) == 0 ? Brightness.NORMAL : Brightness.LOW;
                s.setColor(x, z, color.getRenderColorByte(br));
            }
        }
        drawBorder(s, 3, MapColor.BLUE, Brightness.LOW);
        drawBorder(s, 5, MapColor.GOLD, Brightness.NORMAL);
        drawCircleOutline(s, mx, mz, 22, MapColor.LIGHT_BLUE, Brightness.HIGH);
        drawCircleOutline(s, mx, mz, 14, MapColor.PALE_YELLOW, Brightness.NORMAL);
        drawCircleOutline(s, mx, mz, 7, MapColor.WHITE, Brightness.HIGH);
        drawCompassRose(s, 20, 20, MapColor.GOLD, MapColor.OFF_WHITE);
    }

    private static void drawSepiaTopographicChart(MapState s, int mx, int mz) {
        for (int z = 0; z < 128; z++) {
            for (int x = 0; x < 128; x++) {
                int grain = Math.floorMod(x * 73856093 ^ z * 19349663, 16);
                MapColor c = grain == 0 ? MapColor.OAK_TAN : MapColor.PALE_YELLOW;
                Brightness br = (grain % 3 == 0) ? Brightness.LOW : Brightness.NORMAL;
                s.setColor(x, z, c.getRenderColorByte(br));
            }
        }
        drawBorder(s, 4, MapColor.BROWN, Brightness.LOW);
        drawBorder(s, 7, MapColor.DIRT_BROWN, Brightness.NORMAL);
        drawCircleOutline(s, mx, mz, 26, MapColor.OAK_TAN, Brightness.LOW);
        drawCircleOutline(s, mx, mz, 18, MapColor.DIRT_BROWN, Brightness.NORMAL);
        drawCircleOutline(s, mx, mz, 10, MapColor.BROWN, Brightness.NORMAL);
        // Ruta punteada sin revelar estructura
        drawDottedLine(s, 18, 108, mx, mz, MapColor.BROWN, Brightness.LOWEST);
        drawCompassRose(s, 106, 22, MapColor.BROWN, MapColor.OFF_WHITE);
    }

    private static void drawTacticalBlueprint(MapState s, int mx, int mz) {
        for (int z = 0; z < 128; z++) {
            for (int x = 0; x < 128; x++) {
                boolean majorGrid = (x % 16 == 0) || (z % 16 == 0);
                boolean minorGrid = (x % 8 == 0) || (z % 8 == 0);
                if (majorGrid) {
                    s.setColor(x, z, MapColor.LIGHT_BLUE_GRAY.getRenderColorByte(Brightness.HIGH));
                } else if (minorGrid) {
                    s.setColor(x, z, MapColor.BLUE.getRenderColorByte(Brightness.HIGH));
                } else {
                    s.setColor(x, z, MapColor.BLUE.getRenderColorByte(Brightness.NORMAL));
                }
            }
        }
        drawBorder(s, 3, MapColor.WHITE, Brightness.HIGH);
        drawBorder(s, 5, MapColor.BRIGHT_RED, Brightness.NORMAL);
        drawCircleOutline(s, mx, mz, 24, MapColor.WHITE, Brightness.NORMAL);
        drawCircleOutline(s, mx, mz, 15, MapColor.LIGHT_BLUE_GRAY, Brightness.HIGH);
        drawCircleOutline(s, mx, mz, 6, MapColor.BRIGHT_RED, Brightness.HIGH);
        drawCrosshair(s, mx, mz, 18, MapColor.WHITE, Brightness.HIGH);
    }

    private static void drawImperialJadeCodex(MapState s, int mx, int mz) {
        for (int z = 0; z < 128; z++) {
            for (int x = 0; x < 128; x++) {
                boolean weave = ((x + z) % 12 == 0) || ((x - z + 256) % 12 == 0);
                MapColor c = weave ? MapColor.GREEN : MapColor.DARK_GREEN;
                s.setColor(x, z, c.getRenderColorByte(Brightness.NORMAL));
            }
        }
        drawBorder(s, 3, MapColor.GOLD, Brightness.HIGH);
        drawBorder(s, 6, MapColor.TERRACOTTA_RED, Brightness.NORMAL);
        // Sello solar de 8 rayos alrededor del destino
        for (int i = -18; i <= 18; i++) {
            setSafe(s, mx + i, mz, MapColor.GOLD, Brightness.HIGH);
            setSafe(s, mx, mz + i, MapColor.GOLD, Brightness.HIGH);
            if (Math.abs(i) <= 14) {
                setSafe(s, mx + i, mz + i, MapColor.PALE_YELLOW, Brightness.HIGH);
                setSafe(s, mx + i, mz - i, MapColor.PALE_YELLOW, Brightness.HIGH);
            }
        }
        drawCircleOutline(s, mx, mz, 20, MapColor.GOLD, Brightness.HIGH);
        drawCircleOutline(s, mx, mz, 11, MapColor.TERRACOTTA_RED, Brightness.HIGH);
    }

    private static void drawHydraulicSonarChart(MapState s, int mx, int mz) {
        for (int z = 0; z < 128; z++) {
            for (int x = 0; x < 128; x++) {
                boolean conduit = (x % 24 == 0) || (z % 24 == 0);
                MapColor c = conduit ? MapColor.DARK_AQUA : MapColor.DEEPSLATE_GRAY;
                Brightness br = conduit ? Brightness.NORMAL : Brightness.LOW;
                s.setColor(x, z, c.getRenderColorByte(br));
            }
        }
        drawBorder(s, 3, MapColor.IRON_GRAY, Brightness.HIGH);
        drawBorder(s, 5, MapColor.TEAL, Brightness.NORMAL);
        drawCircleOutline(s, mx, mz, 28, MapColor.DARK_AQUA, Brightness.NORMAL);
        drawCircleOutline(s, mx, mz, 20, MapColor.TEAL, Brightness.NORMAL);
        drawCircleOutline(s, mx, mz, 12, MapColor.BRIGHT_TEAL, Brightness.HIGH);
        drawCircleOutline(s, mx, mz, 5, MapColor.CYAN, Brightness.HIGH);
        drawCrosshair(s, mx, mz, 14, MapColor.BRIGHT_TEAL, Brightness.HIGH);
    }

    private static void drawAstralVoidChart(MapState s, int mx, int mz) {
        for (int z = 0; z < 128; z++) {
            for (int x = 0; x < 128; x++) {
                int h = Math.floorMod(x * 374761393 ^ z * 668265263, 251);
                if (h == 7 || h == 113) {
                    s.setColor(x, z, MapColor.GOLD.getRenderColorByte(Brightness.HIGH));
                } else if (h == 23 || h == 199) {
                    s.setColor(x, z, MapColor.OFF_WHITE.getRenderColorByte(Brightness.HIGH));
                } else if ((x + z) % 19 == 0) {
                    s.setColor(x, z, MapColor.PURPLE.getRenderColorByte(Brightness.LOWEST));
                } else {
                    s.setColor(x, z, MapColor.BLACK.getRenderColorByte(Brightness.NORMAL));
                }
            }
        }
        drawBorder(s, 3, MapColor.PURPLE, Brightness.HIGH);
        drawBorder(s, 5, MapColor.MAGENTA, Brightness.NORMAL);
        drawCircleOutline(s, mx, mz, 25, MapColor.PURPLE, Brightness.HIGH);
        drawCircleOutline(s, mx, mz, 16, MapColor.MAGENTA, Brightness.HIGH);
        drawCircleOutline(s, mx, mz, 8, MapColor.PALE_PURPLE, Brightness.HIGH);
        drawCompassRose(s, 20, 107, MapColor.MAGENTA, MapColor.GOLD);
    }

    private static void drawBorder(MapState s, int inset, MapColor color, Brightness br) {
        byte val = color.getRenderColorByte(br);
        for (int i = inset; i <= 127 - inset; i++) {
            s.setColor(i, inset, val);
            s.setColor(i, 127 - inset, val);
            s.setColor(inset, i, val);
            s.setColor(127 - inset, i, val);
        }
    }

    private static void drawCircleOutline(MapState s, int cx, int cz, int radius, MapColor color, Brightness br) {
        byte val = color.getRenderColorByte(br);
        int min = radius * radius - radius;
        int max = radius * radius + radius;
        for (int dz = -radius; dz <= radius; dz++) {
            for (int dx = -radius; dx <= radius; dx++) {
                int d2 = dx * dx + dz * dz;
                if (d2 >= min && d2 <= max) {
                    int x = cx + dx;
                    int z = cz + dz;
                    if (x >= 0 && x < 128 && z >= 0 && z < 128) {
                        s.setColor(x, z, val);
                    }
                }
            }
        }
    }

    private static void drawCrosshair(MapState s, int cx, int cz, int radius, MapColor color, Brightness br) {
        for (int i = 4; i <= radius; i++) {
            setSafe(s, cx + i, cz, color, br);
            setSafe(s, cx - i, cz, color, br);
            setSafe(s, cx, cz + i, color, br);
            setSafe(s, cx, cz - i, color, br);
        }
    }

    private static void drawDottedLine(MapState s, int x0, int z0, int x1, int z1, MapColor color, Brightness br) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0));
        if (steps <= 0) {
            return;
        }
        for (int i = 0; i <= steps; i++) {
            if ((i % 4) < 2) {
                int x = Math.round(x0 + (x1 - x0) * (i / (float) steps));
                int z = Math.round(z0 + (z1 - z0) * (i / (float) steps));
                setSafe(s, x, z, color, br);
            }
        }
    }

    private static void drawCompassRose(MapState s, int cx, int cz, MapColor primary, MapColor accent) {
        for (int i = -6; i <= 6; i++) {
            setSafe(s, cx + i, cz, primary, Brightness.HIGH);
            setSafe(s, cx, cz + i, primary, Brightness.HIGH);
        }
        for (int i = -3; i <= 3; i++) {
            setSafe(s, cx + i, cz + i, accent, Brightness.HIGH);
            setSafe(s, cx + i, cz - i, accent, Brightness.HIGH);
        }
    }

    private static void setSafe(MapState s, int x, int z, MapColor color, Brightness br) {
        if (x >= 0 && x < 128 && z >= 0 && z < 128) {
            s.setColor(x, z, color.getRenderColorByte(br));
        }
    }

    public record StageTargetInfo(RegistryKey<World> dimension, BlockPos pos) {
    }

    @Nullable
    public static StageTargetInfo resolveStageTargetInfo(
            MinecraftServer server,
            ServerWorld overworld,
            BlockPos originPos,
            DungeonStage stage
    ) {
        ResolvedTarget target = resolveStageTarget(server, overworld, originPos, stage);
        if (target == null) {
            return null;
        }
        return new StageTargetInfo(target.world().getRegistryKey(), target.pos());
    }

    private record ResolvedTarget(ServerWorld world, BlockPos pos, String cacheKey) {
    }

    @Nullable
    private static ResolvedTarget resolveStageTarget(
            MinecraftServer server,
            ServerWorld overworld,
            BlockPos originPos,
            DungeonStage stage
    ) {
        switch (stage) {
            case ISLA_PENSTEIN -> {
                ChunkPos island = findNearestIslaPensteinChunk(overworld, originPos);
                if (island == null) {
                    return null;
                }
                BlockPos pos = new BlockPos(island.getCenterX(), 64, island.getCenterZ());
                return new ResolvedTarget(overworld, pos, KEY_PREFIX + "isla_penstein_" + island.x + "_" + island.z);
            }
            case CASA_JOSE_TORRES -> {
                CasaJoseTorresStructure.HouseAnchor anchor = CasaJoseTorresStructure.getOrResolveUniqueAnchor(overworld);
                if (anchor == null) {
                    return null;
                }
                return new ResolvedTarget(overworld, new BlockPos(anchor.centerX(), anchor.baseY(), anchor.centerZ()), KEY_PREFIX + "casa_jose_torres");
            }
            case CASA_BLANCA -> {
                CasaBlancaStructure.WhiteHouseAnchor anchor = CasaBlancaStructure.getOrResolveUniqueAnchor(overworld);
                if (anchor == null) {
                    return null;
                }
                return new ResolvedTarget(overworld, new BlockPos(anchor.centerX(), anchor.baseY(), anchor.centerZ()), KEY_PREFIX + "casa_blanca");
            }
            case PALACIO_NACIONAL -> {
                PalacioNacionalStructure.PalaceAnchor anchor = PalacioNacionalStructure.getOrResolveUniqueAnchor(overworld);
                if (anchor == null) {
                    return null;
                }
                return new ResolvedTarget(overworld, new BlockPos(anchor.centerX(), anchor.baseY(), anchor.centerZ()), KEY_PREFIX + "palacio_nacional");
            }
            case CISTERNA -> {
                CisternaStructure.CisternaAnchor anchor = CisternaStructure.getOrResolveUniqueAnchor(overworld);
                if (anchor == null) {
                    return null;
                }
                return new ResolvedTarget(overworld, new BlockPos(anchor.centerX(), anchor.baseY(), anchor.centerZ()), KEY_PREFIX + "cisterna");
            }
            case ANTI_LON_TERRY -> {
                ServerWorld endWorld = server.getWorld(World.END);
                if (endWorld == null) {
                    return null;
                }
                AntiLonTerryDungeonStructure.AntiArenaAnchor anchor = AntiLonTerryDungeonStructure.getOrResolveUniqueAnchor(endWorld);
                if (anchor == null) {
                    return null;
                }
                return new ResolvedTarget(endWorld, anchor.islandArrivalTpPos(), KEY_PREFIX + "anti_lon_terry");
            }
        }
        return null;
    }

    @Nullable
    public static ChunkPos findNearestIslaPensteinChunk(ServerWorld overworld, BlockPos originPos) {
        long seed = overworld.getSeed();
        ChunkGenerator generator = overworld.getChunkManager().getChunkGenerator();
        BiomeSource biomeSource = generator.getBiomeSource();
        NoiseConfig noiseConfig = overworld.getChunkManager().getNoiseConfig();

        int spacing = IslaPensteinStructure.PLACEMENT.getSpacing();
        int baseRegionX = Math.floorDiv(originPos.getX() >> 4, spacing);
        int baseRegionZ = Math.floorDiv(originPos.getZ() >> 4, spacing);

        ChunkPos bestChunk = null;
        double bestDistSq = Double.MAX_VALUE;
        int maxRadius = 10;

        for (int r = 0; r <= maxRadius; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                        continue;
                    }
                    int sampleChunkX = (baseRegionX + dx) * spacing;
                    int sampleChunkZ = (baseRegionZ + dz) * spacing;
                    ChunkPos candidate = IslaPensteinStructure.PLACEMENT.getStartChunk(seed, sampleChunkX, sampleChunkZ);
                    if (IslaPensteinStructure.isValidIslandCenter(seed, generator, biomeSource, noiseConfig, overworld, candidate)) {
                        double cx = candidate.getCenterX() - originPos.getX();
                        double cz = candidate.getCenterZ() - originPos.getZ();
                        double distSq = cx * cx + cz * cz;
                        if (distSq < bestDistSq) {
                            bestDistSq = distSq;
                            bestChunk = candidate;
                        }
                    }
                }
            }
            if (bestChunk != null && r >= 1) {
                break;
            }
        }
        return bestChunk;
    }
}
