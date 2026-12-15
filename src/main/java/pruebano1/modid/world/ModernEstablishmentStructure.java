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

        int sampleHalfX = this.variant == 0 ? 13 : 10;
        int sampleMinZ = this.variant == 0 ? -12 : -8;
        int sampleMaxZ = this.variant == 0 ? 17 : 10;
        int[] xs = {centerX - sampleHalfX, centerX, centerX + sampleHalfX};
        int[] zs = {centerZ + sampleMinZ, centerZ + ((sampleMinZ + sampleMaxZ) >> 1), centerZ + sampleMaxZ};

        int[] groundHeights = new int[9];
        int idx = 0;
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        int waterHits = 0;

        for (int sx : xs) {
            for (int sz : zs) {
                int groundY = generator.getHeightInGround(sx, sz, Heightmap.Type.OCEAN_FLOOR_WG, context.world(), noise);
                int surfaceY = generator.getHeightInGround(sx, sz, Heightmap.Type.WORLD_SURFACE_WG, context.world(), noise);
                if (groundY < seaLevel || surfaceY > groundY + 1) {
                    waterHits++;
                }
                groundHeights[idx++] = groundY;
                if (groundY < minY) minY = groundY;
                if (groundY > maxY) maxY = groundY;
            }
        }

        if (waterHits > 1 || minY < seaLevel || (maxY - minY) > 6) {
            return Optional.empty();
        }

        Arrays.sort(groundHeights);
        // Mediana natural para que quede asentado a ras del terreno circundante
        int baseY = groundHeights[4];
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
