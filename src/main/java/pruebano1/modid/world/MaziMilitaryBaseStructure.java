package pruebano1.modid.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;

import java.util.Arrays;
import java.util.Optional;

/**
 * Reemplaza las torres Pillager Outpost por bases militares oscuras de los Mazis
 * con al menos un Mazi Inmortal garantizado y sin bloques de minerales ni de ventaja.
 */
public class MaziMilitaryBaseStructure extends Structure {

    public static final MapCodec<MaziMilitaryBaseStructure> CODEC = createCodec(MaziMilitaryBaseStructure::new);

    public MaziMilitaryBaseStructure(Config config) {
        super(config);
    }

    @Override
    protected Optional<StructurePosition> getStructurePosition(Context context) {
        ChunkPos chunkPos = context.chunkPos();
        int centerX = chunkPos.getCenterX();
        int centerZ = chunkPos.getCenterZ();

        ChunkGenerator generator = context.chunkGenerator();
        NoiseConfig noise = context.noiseConfig();
        int seaLevel = generator.getSeaLevel();

        int[] heights = new int[] {
                generator.getHeightInGround(centerX, centerZ, Heightmap.Type.WORLD_SURFACE_WG, context.world(), noise),
                generator.getHeightInGround(centerX - 14, centerZ - 14, Heightmap.Type.WORLD_SURFACE_WG, context.world(), noise),
                generator.getHeightInGround(centerX + 14, centerZ - 14, Heightmap.Type.WORLD_SURFACE_WG, context.world(), noise),
                generator.getHeightInGround(centerX - 14, centerZ + 14, Heightmap.Type.WORLD_SURFACE_WG, context.world(), noise),
                generator.getHeightInGround(centerX + 14, centerZ + 14, Heightmap.Type.WORLD_SURFACE_WG, context.world(), noise)
        };
        Arrays.sort(heights);
        int minY = heights[0];
        int maxY = heights[4];
        if (minY < seaLevel || (maxY - minY) > 14) {
            return Optional.empty();
        }

        int baseY = heights[2];
        BlockPos origin = new BlockPos(centerX, baseY, centerZ);
        return Optional.of(new StructurePosition(origin, collector ->
                collector.addPiece(new MaziMilitaryBasePiece(centerX, baseY, centerZ))));
    }

    @Override
    public StructureType<?> getType() {
        return ModStructures.MAZI_MILITARY_BASE_TYPE;
    }
}
