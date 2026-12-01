package pruebano1.modid.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;

import java.util.Arrays;
import java.util.Optional;

/** Generación y estructura del mundo. */
public class MaziMilitaryBaseStructure extends Structure {

    public static final MapCodec<MaziMilitaryBaseStructure> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    configCodecBuilder(instance),
                    Codec.INT.optionalFieldOf("variant", 0).forGetter(MaziMilitaryBaseStructure::getVariant)
            ).apply(instance, MaziMilitaryBaseStructure::new)
    );

    private final int variant;

    public MaziMilitaryBaseStructure(Config config) {
        this(config, 0);
    }

    public MaziMilitaryBaseStructure(Config config, int variant) {
        super(config);
        this.variant = Math.max(0, Math.min(3, variant));
    }

    public int getVariant() {
        return this.variant;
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
        int chosenVariant = this.variant;
        return Optional.of(new StructurePosition(origin, collector ->
                collector.addPiece(new MaziMilitaryBasePiece(centerX, baseY, centerZ, chosenVariant))));
    }

    @Override
    public StructureType<?> getType() {
        return ModStructures.MAZI_MILITARY_BASE_TYPE;
    }
}
