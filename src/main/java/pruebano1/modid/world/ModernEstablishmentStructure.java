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
public class ModernEstablishmentStructure extends Structure {

    public static final MapCodec<ModernEstablishmentStructure> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    configCodecBuilder(instance),
                    Codec.INT.optionalFieldOf("variant", 0).forGetter(ModernEstablishmentStructure::getVariant)
            ).apply(instance, ModernEstablishmentStructure::new)
    );

    private final int variant;

    public ModernEstablishmentStructure(Config config) {
        this(config, 0);
    }

    public ModernEstablishmentStructure(Config config, int variant) {
        super(config);
        this.variant = Math.max(0, Math.min(1, variant));
    }

    public int getVariant() {
        return this.variant;
    }

    @Override
    protected Optional<StructurePosition> getStructurePosition(Context context) {
        ChunkPos chunkPos = context.chunkPos();
        int centerX = chunkPos.getCenterX();
        int centerZ = chunkPos.getCenterZ();

        // Respetar zonas iniciales cerca del spawn/Lobby (radio 180 bloques)
        if ((long) centerX * centerX + (long) centerZ * centerZ < 180L * 180L) {
            return Optional.empty();
        }

        ChunkGenerator generator = context.chunkGenerator();
        NoiseConfig noise = context.noiseConfig();
        int seaLevel = generator.getSeaLevel();

        int[] heights = new int[] {
                generator.getHeightInGround(centerX, centerZ, Heightmap.Type.WORLD_SURFACE_WG, context.world(), noise),
                generator.getHeightInGround(centerX - 9, centerZ - 9, Heightmap.Type.WORLD_SURFACE_WG, context.world(), noise),
                generator.getHeightInGround(centerX + 9, centerZ - 9, Heightmap.Type.WORLD_SURFACE_WG, context.world(), noise),
                generator.getHeightInGround(centerX - 9, centerZ + 9, Heightmap.Type.WORLD_SURFACE_WG, context.world(), noise),
                generator.getHeightInGround(centerX + 9, centerZ + 9, Heightmap.Type.WORLD_SURFACE_WG, context.world(), noise)
        };
        Arrays.sort(heights);
        int minY = heights[0];
        int maxY = heights[4];
        if (minY < seaLevel + 1 || (maxY - minY) > 7) {
            return Optional.empty();
        }

        int baseY = heights[2];
        BlockPos origin = new BlockPos(centerX, baseY, centerZ);
        int chosenVariant = this.variant;
        return Optional.of(new StructurePosition(origin, collector ->
                collector.addPiece(new ModernEstablishmentPiece(centerX, baseY, centerZ, chosenVariant))));
    }

    @Override
    public StructureType<?> getType() {
        return ModStructures.MODERN_ESTABLISHMENT_TYPE;
    }
}
