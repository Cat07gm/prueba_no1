package pruebano1.modid.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.state.property.Property;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.processor.StructureProcessor;
import net.minecraft.structure.processor.StructureProcessorType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;
import org.jetbrains.annotations.Nullable;

/**
 * Procesador determinista para adaptar la fachada exterior y calles de las aldeas vanilla
 * a un pueblo israelita variado y acogedor, sin introducir bloques que otorguen ventaja al jugador.
 */
public class IsraelitaVillageProcessor extends StructureProcessor {

    public static final IsraelitaVillageProcessor INSTANCE_BUILDING = new IsraelitaVillageProcessor(false);
    public static final IsraelitaVillageProcessor INSTANCE_STREET = new IsraelitaVillageProcessor(true);

    public static final MapCodec<IsraelitaVillageProcessor> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(Codec.BOOL.optionalFieldOf("street", false).forGetter(p -> p.street))
                    .apply(instance, IsraelitaVillageProcessor::new)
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

    private final boolean street;

    public IsraelitaVillageProcessor(boolean street) {
        this.street = street;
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

        BlockPos blockPos = currentBlockInfo.pos();
        Block replacement = this.street
                ? pickStreetReplacement(state.getBlock(), blockPos)
                : pickBuildingReplacement(state.getBlock(), blockPos, pos, pivot);

        if (replacement == null || replacement == state.getBlock()) {
            return currentBlockInfo;
        }

        BlockState newState = copySharedProperties(state, replacement.getDefaultState());
        return new StructureTemplate.StructureBlockInfo(blockPos, newState, currentBlockInfo.nbt());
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

        // Fundaciones y muros de mampostería
        if (block == Blocks.COBBLESTONE
                || block == Blocks.MOSSY_COBBLESTONE
                || block == Blocks.CUT_SANDSTONE
                || block == Blocks.CHISELED_SANDSTONE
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

        // Tablones: planta baja como entablado de madera; planta alta/fachada alterna revestimiento del pueblo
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

        // Techos inclinados (madera o arenisca pulida en techos)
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

        // Bloques de ladrillo liso de chimeneas/adornos si no son roofBlock directo
        if (block == Blocks.STONE) {
            return palette.roofBlock();
        }

        return null;
    }

    private static BlockState copySharedProperties(BlockState source, BlockState target) {
        BlockState result = target;
        for (Property<?> property : target.getProperties()) {
            if (source.contains(property)) {
                result = copyProperty(result, source, property);
            }
        }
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
