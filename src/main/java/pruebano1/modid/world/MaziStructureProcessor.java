package pruebano1.modid.world;

import com.mojang.serialization.MapCodec;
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

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class MaziStructureProcessor extends StructureProcessor {

    public static final MaziStructureProcessor INSTANCE = new MaziStructureProcessor();
    public static final MapCodec<MaziStructureProcessor> CODEC = MapCodec.unit(INSTANCE);
    private static final Block NO_REPLACEMENT = Blocks.STRUCTURE_VOID;
    private static final Map<Block, Block> REPLACEMENT_CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<BlockState, ConcurrentHashMap<Block, BlockState>> SHARED_PROP_CACHE = new ConcurrentHashMap<>();

    private MaziStructureProcessor() {
    }

    @Override
    protected StructureProcessorType<?> getType() {
        return ModStructures.MAZI_STRUCTURE_PROCESSOR;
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
        Block replacement = pickReplacement(block);
        if (replacement == null || replacement == block) {
            return currentBlockInfo;
        }

        BlockState newState = copySharedProperties(state, replacement.getDefaultState());
        return new StructureTemplate.StructureBlockInfo(currentBlockInfo.pos(), newState, currentBlockInfo.nbt());
    }

    private static @Nullable Block pickReplacement(Block block) {
        Block cached = REPLACEMENT_CACHE.get(block);
        if (cached != null) {
            return cached == NO_REPLACEMENT ? null : cached;
        }
        Block computed = computeReplacement(block);
        REPLACEMENT_CACHE.put(block, computed != null ? computed : NO_REPLACEMENT);
        return computed;
    }

    private static @Nullable Block computeReplacement(Block block) {
        // Limpieza de entidades y bloques minerales
        if (block == Blocks.DIAMOND_BLOCK || block == Blocks.IRON_BLOCK || block == Blocks.COAL_BLOCK
                || block == Blocks.NETHERITE_BLOCK) {
            return Blocks.POLISHED_BLACKSTONE;
        }
        if (block == Blocks.LAPIS_BLOCK || block == Blocks.GOLD_BLOCK || block == Blocks.EMERALD_BLOCK
                || block == Blocks.REDSTONE_BLOCK || block == Blocks.COPPER_BLOCK
                || block == Blocks.AMETHYST_BLOCK
                || block == Blocks.RAW_IRON_BLOCK || block == Blocks.RAW_GOLD_BLOCK
                || block == Blocks.RAW_COPPER_BLOCK) {
            return Blocks.GRAY_CONCRETE;
        }
        if (block == Blocks.OBSIDIAN || block == Blocks.CRYING_OBSIDIAN) {
            return Blocks.POLISHED_DEEPSLATE;
        }
        if (block == Blocks.ANVIL || block == Blocks.CHIPPED_ANVIL || block == Blocks.DAMAGED_ANVIL) {
            return Blocks.DEEPSLATE_BRICK_WALL;
        }
        if (block == Blocks.IRON_BARS) {
            return Blocks.DARK_OAK_FENCE;
        }
        if (block == Blocks.IRON_DOOR) {
            return Blocks.DARK_OAK_DOOR;
        }
        if (block == Blocks.TNT) {
            return Blocks.RED_TERRACOTTA;
        }
        if (block == Blocks.BOOKSHELF) {
            return Blocks.DARK_OAK_PLANKS;
        }
        if (block == Blocks.REDSTONE_WIRE) {
            return Blocks.AIR;
        }

        // Conversión estética militar oscura de la Mansión / Outpost
        if (block == Blocks.COBBLESTONE
                || block == Blocks.MOSSY_COBBLESTONE
                || block == Blocks.INFESTED_COBBLESTONE) {
            return Blocks.DEEPSLATE_BRICKS;
        }
        if (block == Blocks.COBBLESTONE_STAIRS || block == Blocks.MOSSY_COBBLESTONE_STAIRS) {
            return Blocks.DEEPSLATE_BRICK_STAIRS;
        }
        if (block == Blocks.COBBLESTONE_SLAB
                || block == Blocks.MOSSY_COBBLESTONE_SLAB
                || block == Blocks.SMOOTH_STONE_SLAB) {
            return Blocks.DEEPSLATE_BRICK_SLAB;
        }
        if (block == Blocks.COBBLESTONE_WALL || block == Blocks.MOSSY_COBBLESTONE_WALL) {
            return Blocks.DEEPSLATE_BRICK_WALL;
        }
        if (block == Blocks.DARK_OAK_LOG) {
            return Blocks.POLISHED_BASALT;
        }
        if (block == Blocks.DARK_OAK_PLANKS) {
            return Blocks.GRAY_CONCRETE;
        }
        if (block == Blocks.OAK_PLANKS) {
            return Blocks.POLISHED_DEEPSLATE;
        }
        if (block == Blocks.BIRCH_PLANKS) {
            return Blocks.POLISHED_ANDESITE;
        }
        if (block == Blocks.DARK_OAK_STAIRS) {
            return Blocks.POLISHED_DEEPSLATE_STAIRS;
        }
        if (block == Blocks.OAK_STAIRS || block == Blocks.BIRCH_STAIRS) {
            return Blocks.POLISHED_ANDESITE_STAIRS;
        }
        if (block == Blocks.DARK_OAK_SLAB || block == Blocks.OAK_SLAB || block == Blocks.BIRCH_SLAB) {
            return Blocks.POLISHED_DEEPSLATE_SLAB;
        }
        if (block == Blocks.OAK_FENCE || block == Blocks.BIRCH_FENCE) {
            return Blocks.DARK_OAK_FENCE;
        }

        // Alfombras militares oscuras
        if (block == Blocks.RED_CARPET || block == Blocks.MAGENTA_CARPET
                || block == Blocks.PINK_CARPET || block == Blocks.ORANGE_CARPET) {
            return Blocks.RED_CARPET;
        }
        if (block == Blocks.BLUE_CARPET || block == Blocks.LIGHT_BLUE_CARPET
                || block == Blocks.CYAN_CARPET || block == Blocks.PURPLE_CARPET
                || block == Blocks.GREEN_CARPET || block == Blocks.LIME_CARPET
                || block == Blocks.BLACK_CARPET) {
            return Blocks.BLACK_CARPET;
        }
        if (block == Blocks.WHITE_CARPET || block == Blocks.YELLOW_CARPET
                || block == Blocks.BROWN_CARPET || block == Blocks.LIGHT_GRAY_CARPET
                || block == Blocks.GRAY_CARPET) {
            return Blocks.GRAY_CARPET;
        }

        // Lanas / tapices militares
        if (block == Blocks.RED_WOOL || block == Blocks.ORANGE_WOOL
                || block == Blocks.PINK_WOOL || block == Blocks.MAGENTA_WOOL) {
            return Blocks.RED_WOOL;
        }
        if (block == Blocks.BLUE_WOOL || block == Blocks.CYAN_WOOL
                || block == Blocks.LIGHT_BLUE_WOOL || block == Blocks.PURPLE_WOOL
                || block == Blocks.BLACK_WOOL) {
            return Blocks.BLACK_WOOL;
        }
        if (block == Blocks.WHITE_WOOL || block == Blocks.YELLOW_WOOL
                || block == Blocks.GREEN_WOOL || block == Blocks.LIME_WOOL
                || block == Blocks.BROWN_WOOL || block == Blocks.LIGHT_GRAY_WOOL
                || block == Blocks.GRAY_WOOL) {
            return Blocks.GRAY_WOOL;
        }

        // Red de seguridad contra cualquier bloque mineral o metálico adicional
        String path = Registries.BLOCK.getId(block).getPath();
        if (path.endsWith("_ore")
                || path.startsWith("raw_")
                || path.contains("copper")
                || path.equals("iron_block")
                || path.equals("gold_block")
                || path.equals("emerald_block")
                || path.equals("coal_block")
                || path.equals("redstone_block")
                || path.equals("quartz_block")
                || path.equals("amethyst_block")
                || path.equals("netherite_block")
                || path.equals("ancient_debris")
                || path.equals("gilded_blackstone")) {
            return Blocks.POLISHED_DEEPSLATE;
        }

        return null;
    }

    private static BlockState copySharedProperties(BlockState source, BlockState target) {
        if (source.getProperties().isEmpty() || target.getProperties().isEmpty()) {
            return target;
        }
        ConcurrentHashMap<Block, BlockState> byTarget = SHARED_PROP_CACHE.computeIfAbsent(source, k -> new ConcurrentHashMap<>());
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
}
