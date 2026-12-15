package pruebano1.modid.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.Property;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.processor.StructureProcessor;
import net.minecraft.structure.processor.StructureProcessorType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlocks;

import java.util.Locale;

/** Procesador arquitectónico y estético para Aldeas Israelitas. */
public class IsraelitaVillageProcessor extends StructureProcessor {

    public enum Mode {
        BUILDING("building"),
        STREET("street"),
        COMMON("common");

        private final String id;

        Mode(String id) {
            this.id = id;
        }

        public String id() {
            return this.id;
        }

        public static Mode fromId(String id) {
            if (id == null) {
                return BUILDING;
            }
            return switch (id.toLowerCase(Locale.ROOT)) {
                case "street" -> STREET;
                case "common" -> COMMON;
                default -> BUILDING;
            };
        }
    }

    public static final IsraelitaVillageProcessor INSTANCE_BUILDING = new IsraelitaVillageProcessor(Mode.BUILDING);
    public static final IsraelitaVillageProcessor INSTANCE_STREET = new IsraelitaVillageProcessor(Mode.STREET);
    public static final IsraelitaVillageProcessor INSTANCE_COMMON = new IsraelitaVillageProcessor(Mode.COMMON);

    public static final MapCodec<IsraelitaVillageProcessor> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.STRING.optionalFieldOf("mode", "building").forGetter(p -> p.mode.id())
            ).apply(instance, modeStr -> new IsraelitaVillageProcessor(Mode.fromId(modeStr)))
    );

    private record FacadePalette(
            Block foundation,
            Block upperWall,
            Block woodTrim,
            Block beam,
            Block roofStairs,
            Block roofSlab,
            Block roofBlock,
            Block stoneStairs,
            Block stoneSlab,
            Block wall,
            Block fence
    ) {}

    private static final FacadePalette[] PALETTES = new FacadePalette[] {
            // 0: Piedra caliza de Jerusalén y cedro
            new FacadePalette(
                    Blocks.SMOOTH_SANDSTONE, Blocks.CALCITE, Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_DARK_OAK_LOG,
                    Blocks.MUD_BRICK_STAIRS, Blocks.MUD_BRICK_SLAB, Blocks.MUD_BRICKS,
                    Blocks.SMOOTH_SANDSTONE_STAIRS, Blocks.SMOOTH_SANDSTONE_SLAB, Blocks.SANDSTONE_WALL, Blocks.SPRUCE_FENCE
            ),
            // 1: Ladrillo de piedra y terracota de Galilea
            new FacadePalette(
                    Blocks.STONE_BRICKS, Blocks.WHITE_TERRACOTTA, Blocks.DARK_OAK_PLANKS, Blocks.SPRUCE_LOG,
                    Blocks.BRICK_STAIRS, Blocks.BRICK_SLAB, Blocks.BRICKS,
                    Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB, Blocks.STONE_BRICK_WALL, Blocks.DARK_OAK_FENCE
            ),
            // 2: Arenisca cálida y granito pulido del Néguev
            new FacadePalette(
                    Blocks.SANDSTONE, Blocks.WHITE_TERRACOTTA, Blocks.OAK_PLANKS, Blocks.DARK_OAK_LOG,
                    Blocks.POLISHED_GRANITE_STAIRS, Blocks.POLISHED_GRANITE_SLAB, Blocks.POLISHED_GRANITE,
                    Blocks.SANDSTONE_STAIRS, Blocks.SANDSTONE_SLAB, Blocks.SANDSTONE_WALL, Blocks.OAK_FENCE
            ),
            // 3: Pizarra profunda y yeso blanco de Tiberíades
            new FacadePalette(
                    Blocks.COBBLED_DEEPSLATE, Blocks.CALCITE, Blocks.BIRCH_PLANKS, Blocks.OAK_LOG,
                    Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB, Blocks.DEEPSLATE_TILES,
                    Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB, Blocks.COBBLED_DEEPSLATE_WALL, Blocks.OAK_FENCE
            ),
            // 4: Andesita marina y piedra arenisca de Jaffa
            new FacadePalette(
                    Blocks.ANDESITE, Blocks.SMOOTH_SANDSTONE, Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_LOG,
                    Blocks.POLISHED_ANDESITE_STAIRS, Blocks.POLISHED_ANDESITE_SLAB, Blocks.POLISHED_ANDESITE,
                    Blocks.ANDESITE_STAIRS, Blocks.ANDESITE_SLAB, Blocks.ANDESITE_WALL, Blocks.SPRUCE_FENCE
            ),
            // 5: Adobe y teja oscura del Levante
            new FacadePalette(
                    Blocks.MUD_BRICKS, Blocks.SMOOTH_SANDSTONE, Blocks.OAK_PLANKS, Blocks.OAK_LOG,
                    Blocks.COBBLED_DEEPSLATE_STAIRS, Blocks.COBBLED_DEEPSLATE_SLAB, Blocks.COBBLED_DEEPSLATE,
                    Blocks.MUD_BRICK_STAIRS, Blocks.MUD_BRICK_SLAB, Blocks.MUD_BRICK_WALL, Blocks.OAK_FENCE
            )
    };

    private static final java.util.Map<Block, Block> MINERAL_STRIP_CACHE = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.concurrent.ConcurrentHashMap<BlockState, java.util.concurrent.ConcurrentHashMap<Block, BlockState>> SHARED_PROP_CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    private final Mode mode;

    public IsraelitaVillageProcessor(Mode mode) {
        this.mode = mode != null ? mode : Mode.BUILDING;
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return ModStructures.ISRAELITA_VILLAGE_PROCESSOR;
    }

    @Override
    public @Nullable StructureTemplate.StructureBlockInfo process(
            WorldView world,
            BlockPos pos,
            BlockPos pivot,
            StructureTemplate.StructureBlockInfo originalBlockInfo,
            StructureTemplate.StructureBlockInfo currentBlockInfo,
            StructurePlacementData data) {
        if (currentBlockInfo == null) {
            return null;
        }
        BlockState state = currentBlockInfo.state();
        if (state.isAir() || !state.getFluidState().isEmpty() || state.hasBlockEntity()) {
            return currentBlockInfo;
        }

        Block block = state.getBlock();
        if (block == Blocks.BELL) {
            return currentBlockInfo;
        }
        if (block == Blocks.COBWEB) {
            return new StructureTemplate.StructureBlockInfo(currentBlockInfo.pos(), Blocks.AIR.getDefaultState(), null);
        }

        BlockPos blockPos = currentBlockInfo.pos();
        Block replacement = stripMineralBlock(block);
        if (replacement == null) {
            replacement = switch (this.mode) {
                case STREET -> pickStreetReplacement(block, blockPos);
                case COMMON -> pickCommonReplacement(block, blockPos);
                case BUILDING -> pickBuildingReplacement(block, blockPos, pos, pivot);
            };
        }

        if (replacement == null || replacement == block) {
            return currentBlockInfo;
        }

        BlockState newState = copySharedProperties(state, replacement.getDefaultState());
        if (newState == state) {
            return currentBlockInfo;
        }
        return new StructureTemplate.StructureBlockInfo(blockPos, newState, currentBlockInfo.nbt());
    }

    /** Elimina cualquier bloque mineral o mena de las aldeas para mantener la progresión justa. */
    private static @Nullable Block stripMineralBlock(Block block) {
        Block cached = MINERAL_STRIP_CACHE.get(block);
        if (cached != null) {
            return cached == block ? null : cached;
        }
        Block computed = computeMineralStrip(block);
        MINERAL_STRIP_CACHE.put(block, computed != null ? computed : block);
        return computed;
    }

    private static @Nullable Block computeMineralStrip(Block block) {
        if (block == Blocks.IRON_BLOCK
                || block == Blocks.COAL_BLOCK
                || block == Blocks.NETHERITE_BLOCK
                || block == Blocks.RAW_IRON_BLOCK
                || block == ModBlocks.SCARLET_BLOCK
                || block == ModBlocks.REFINED_SCARLET_BLOCK
                || block == ModBlocks.SALARIO_IMPERIAL_BLOCK
                || block == ModBlocks.ANORITA_BLOCK
                || block == ModBlocks.FULGURITE_BLOCK
                || block == ModBlocks.ASTRALITA_CROMICA_BLOCK) {
            return Blocks.SMOOTH_QUARTZ;
        }
        if (block == Blocks.GOLD_BLOCK || block == Blocks.RAW_GOLD_BLOCK) {
            return Blocks.SMOOTH_SANDSTONE;
        }
        if (block == Blocks.EMERALD_BLOCK
                || block == Blocks.DIAMOND_BLOCK
                || block == Blocks.LAPIS_BLOCK
                || block == Blocks.REDSTONE_BLOCK
                || block == Blocks.AMETHYST_BLOCK
                || block == Blocks.RAW_COPPER_BLOCK) {
            return Blocks.CUT_SANDSTONE;
        }
        String path = Registries.BLOCK.getId(block).getPath();
        if (path.endsWith("_ore")
                || path.contains("copper_block")
                || path.endsWith("_copper")) {
            return Blocks.CUT_SANDSTONE;
        }
        return null;
    }

    private static @Nullable Block pickCommonReplacement(Block block, BlockPos pos) {
        if (block == Blocks.COBBLESTONE
                || block == Blocks.MOSSY_COBBLESTONE
                || block == Blocks.STONE_BRICKS
                || block == Blocks.MOSSY_STONE_BRICKS) {
            return ((pos.getX() + pos.getZ()) & 1) == 0 ? Blocks.SMOOTH_SANDSTONE : Blocks.SANDSTONE;
        }
        if (block == Blocks.COBBLESTONE_SLAB
                || block == Blocks.MOSSY_COBBLESTONE_SLAB
                || block == Blocks.STONE_BRICK_SLAB) {
            return Blocks.SMOOTH_SANDSTONE_SLAB;
        }
        if (block == Blocks.COBBLESTONE_STAIRS
                || block == Blocks.MOSSY_COBBLESTONE_STAIRS
                || block == Blocks.STONE_BRICK_STAIRS) {
            return Blocks.SMOOTH_SANDSTONE_STAIRS;
        }
        if (block == Blocks.COBBLESTONE_WALL
                || block == Blocks.MOSSY_COBBLESTONE_WALL
                || block == Blocks.STONE_BRICK_WALL) {
            return Blocks.SANDSTONE_WALL;
        }
        if (block == Blocks.OAK_LOG
                || block == Blocks.SPRUCE_LOG
                || block == Blocks.ACACIA_LOG
                || block == Blocks.BIRCH_LOG
                || block == Blocks.DARK_OAK_LOG
                || block == Blocks.JUNGLE_LOG) {
            return Blocks.QUARTZ_PILLAR;
        }
        if (block == Blocks.OAK_PLANKS
                || block == Blocks.SPRUCE_PLANKS
                || block == Blocks.ACACIA_PLANKS
                || block == Blocks.BIRCH_PLANKS
                || block == Blocks.DARK_OAK_PLANKS
                || block == Blocks.JUNGLE_PLANKS) {
            return Blocks.SMOOTH_QUARTZ;
        }
        if (block == Blocks.OAK_SLAB
                || block == Blocks.SPRUCE_SLAB
                || block == Blocks.ACACIA_SLAB
                || block == Blocks.BIRCH_SLAB
                || block == Blocks.DARK_OAK_SLAB
                || block == Blocks.JUNGLE_SLAB) {
            return Blocks.SMOOTH_QUARTZ_SLAB;
        }
        if (block == Blocks.OAK_STAIRS
                || block == Blocks.SPRUCE_STAIRS
                || block == Blocks.ACACIA_STAIRS
                || block == Blocks.BIRCH_STAIRS
                || block == Blocks.DARK_OAK_STAIRS
                || block == Blocks.JUNGLE_STAIRS) {
            return Blocks.SMOOTH_QUARTZ_STAIRS;
        }
        return null;
    }

    private static @Nullable Block pickStreetReplacement(Block block, BlockPos pos) {
        if (block == Blocks.DIRT_PATH
                || block == Blocks.GRAVEL
                || block == Blocks.SMOOTH_SANDSTONE
                || block == Blocks.COBBLESTONE
                || block == Blocks.MOSSY_COBBLESTONE) {
            int hash = Math.floorMod(mixCoords(pos.getX(), pos.getZ()), 20);
            if (hash < 10) {
                return Blocks.ANDESITE;
            }
            if (hash < 17) {
                return Blocks.COBBLESTONE;
            }
            return Blocks.STONE_BRICKS;
        }
        if (block == Blocks.OAK_PLANKS
                || block == Blocks.SPRUCE_PLANKS
                || block == Blocks.ACACIA_PLANKS
                || block == Blocks.BIRCH_PLANKS
                || block == Blocks.DARK_OAK_PLANKS) {
            return Blocks.POLISHED_ANDESITE;
        }
        if (block == Blocks.OAK_SLAB
                || block == Blocks.SPRUCE_SLAB
                || block == Blocks.ACACIA_SLAB
                || block == Blocks.BIRCH_SLAB
                || block == Blocks.SMOOTH_SANDSTONE_SLAB
                || block == Blocks.COBBLESTONE_SLAB) {
            return Blocks.STONE_BRICK_SLAB;
        }
        return null;
    }

    private static @Nullable Block pickBuildingReplacement(Block block, BlockPos blockPos, BlockPos pieceOrigin, BlockPos pivot) {
        int paletteIndex = Math.floorMod(mixCoords(pieceOrigin.getX() ^ pivot.getX(), pieceOrigin.getZ() ^ pivot.getZ()), PALETTES.length);
        FacadePalette palette = PALETTES[paletteIndex];

        if (block == Blocks.GLASS_PANE) {
            return Blocks.LIGHT_BLUE_STAINED_GLASS_PANE;
        }
        if (block == Blocks.GLASS) {
            return Blocks.LIGHT_BLUE_STAINED_GLASS;
        }
        if (block == Blocks.CHISELED_STONE_BRICKS
                || block == Blocks.CHISELED_SANDSTONE
                || block == Blocks.CHISELED_RED_SANDSTONE) {
            return Blocks.CHISELED_QUARTZ_BLOCK;
        }
        if (block == Blocks.TORCH) {
            return Blocks.LANTERN;
        }

        // Fundaciones y muros de mampostería
        if (block == Blocks.COBBLESTONE
                || block == Blocks.MOSSY_COBBLESTONE
                || block == Blocks.CUT_SANDSTONE
                || block == Blocks.POLISHED_BASALT
                || block == Blocks.BASALT
                || block == Blocks.STONE_BRICKS
                || block == Blocks.MOSSY_STONE_BRICKS) {
            return palette.foundation();
        }

        // Muros principales (terracotas / arenisca / nieve)
        if (block == Blocks.WHITE_TERRACOTTA
                || block == Blocks.YELLOW_TERRACOTTA
                || block == Blocks.ORANGE_TERRACOTTA
                || block == Blocks.LIGHT_GRAY_TERRACOTTA
                || block == Blocks.TERRACOTTA
                || block == Blocks.SMOOTH_SANDSTONE
                || block == Blocks.SANDSTONE
                || block == Blocks.RED_SANDSTONE
                || block == Blocks.CUT_RED_SANDSTONE
                || block == Blocks.SNOW_BLOCK
                || block == Blocks.BRICKS) {
            return palette.upperWall();
        }

        if (block == Blocks.OAK_PLANKS
                || block == Blocks.SPRUCE_PLANKS
                || block == Blocks.ACACIA_PLANKS
                || block == Blocks.BIRCH_PLANKS
                || block == Blocks.DARK_OAK_PLANKS
                || block == Blocks.JUNGLE_PLANKS) {
            return (blockPos.getY() <= pivot.getY() + 1) ? palette.woodTrim() : palette.upperWall();
        }

        // Vigas y columnas estructurales
        if (block == Blocks.OAK_LOG
                || block == Blocks.SPRUCE_LOG
                || block == Blocks.ACACIA_LOG
                || block == Blocks.BIRCH_LOG
                || block == Blocks.DARK_OAK_LOG
                || block == Blocks.JUNGLE_LOG
                || block == Blocks.STRIPPED_OAK_LOG
                || block == Blocks.STRIPPED_SPRUCE_LOG
                || block == Blocks.STRIPPED_ACACIA_LOG
                || block == Blocks.STRIPPED_BIRCH_LOG
                || block == Blocks.STRIPPED_DARK_OAK_LOG
                || block == Blocks.OAK_WOOD
                || block == Blocks.SPRUCE_WOOD
                || block == Blocks.ACACIA_WOOD
                || block == Blocks.BIRCH_WOOD
                || block == Blocks.DARK_OAK_WOOD) {
            return palette.beam();
        }

        // Techos inclinados
        if (block == Blocks.OAK_STAIRS
                || block == Blocks.SPRUCE_STAIRS
                || block == Blocks.ACACIA_STAIRS
                || block == Blocks.BIRCH_STAIRS
                || block == Blocks.DARK_OAK_STAIRS
                || block == Blocks.JUNGLE_STAIRS
                || block == Blocks.SMOOTH_SANDSTONE_STAIRS) {
            return palette.roofStairs();
        }
        if (block == Blocks.OAK_SLAB
                || block == Blocks.SPRUCE_SLAB
                || block == Blocks.ACACIA_SLAB
                || block == Blocks.BIRCH_SLAB
                || block == Blocks.DARK_OAK_SLAB
                || block == Blocks.JUNGLE_SLAB
                || block == Blocks.SMOOTH_SANDSTONE_SLAB
                || block == Blocks.CUT_SANDSTONE_SLAB) {
            return palette.roofSlab();
        }

        // Escaleras, losas y muros de piedra
        if (block == Blocks.COBBLESTONE_STAIRS
                || block == Blocks.MOSSY_COBBLESTONE_STAIRS
                || block == Blocks.SANDSTONE_STAIRS
                || block == Blocks.STONE_BRICK_STAIRS
                || block == Blocks.MOSSY_STONE_BRICK_STAIRS
                || block == Blocks.BRICK_STAIRS) {
            return palette.stoneStairs();
        }
        if (block == Blocks.COBBLESTONE_SLAB
                || block == Blocks.MOSSY_COBBLESTONE_SLAB
                || block == Blocks.SANDSTONE_SLAB
                || block == Blocks.STONE_BRICK_SLAB
                || block == Blocks.MOSSY_STONE_BRICK_SLAB
                || block == Blocks.STONE_SLAB
                || block == Blocks.SMOOTH_STONE_SLAB
                || block == Blocks.BRICK_SLAB) {
            return palette.stoneSlab();
        }
        if (block == Blocks.COBBLESTONE_WALL
                || block == Blocks.MOSSY_COBBLESTONE_WALL
                || block == Blocks.SANDSTONE_WALL
                || block == Blocks.STONE_BRICK_WALL
                || block == Blocks.MOSSY_STONE_BRICK_WALL
                || block == Blocks.ANDESITE_WALL) {
            return palette.wall();
        }

        // Cercas decorativas
        if (block == Blocks.OAK_FENCE
                || block == Blocks.SPRUCE_FENCE
                || block == Blocks.ACACIA_FENCE
                || block == Blocks.BIRCH_FENCE
                || block == Blocks.DARK_OAK_FENCE
                || block == Blocks.JUNGLE_FENCE) {
            return palette.fence();
        }

        // Toldos de mercado: tonos blanco y azul clásico
        if (block == Blocks.YELLOW_WOOL
                || block == Blocks.ORANGE_WOOL
                || block == Blocks.RED_WOOL
                || block == Blocks.BROWN_WOOL
                || block == Blocks.LIME_WOOL
                || block == Blocks.GREEN_WOOL
                || block == Blocks.WHITE_WOOL) {
            return ((blockPos.getX() + blockPos.getZ()) & 1) == 0 ? Blocks.WHITE_WOOL : Blocks.BLUE_WOOL;
        }

        // Caminos dentro de patios de edificios
        if (block == Blocks.DIRT_PATH || block == Blocks.GRAVEL) {
            int hash = Math.floorMod(mixCoords(blockPos.getX(), blockPos.getZ()), 10);
            return hash < 6 ? Blocks.ANDESITE : Blocks.COBBLESTONE;
        }

        if (block == Blocks.STONE) {
            return palette.roofBlock();
        }

        return null;
    }

    private static BlockState copySharedProperties(BlockState source, BlockState target) {
        if (source.getProperties().isEmpty() || target.getProperties().isEmpty()) {
            return target;
        }
        java.util.concurrent.ConcurrentHashMap<Block, BlockState> byTarget =
                SHARED_PROP_CACHE.computeIfAbsent(source, k -> new java.util.concurrent.ConcurrentHashMap<>());
        Block targetBlock = target.getBlock();
        BlockState cached = byTarget.get(targetBlock);
        if (cached != null) {
            return cached;
        }
        BlockState result = target;
        for (Property<?> property : target.getProperties()) {
            if (source.contains(property)) {
                result = copyProperty(result, source, property);
            }
        }
        byTarget.putIfAbsent(targetBlock, result);
        return result;
    }

    private static <T extends Comparable<T>> BlockState copyProperty(BlockState target, BlockState source, Property<T> prop) {
        return target.with(prop, source.get(prop));
    }

    private static int mixCoords(int x, int z) {
        int h = x * 0x45d9f3b + z * 0x119de1f3;
        h = (h ^ (h >>> 16)) * 0x45d9f3b;
        return h ^ (h >>> 16);
    }
}
