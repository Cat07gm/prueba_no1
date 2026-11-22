package pruebano1.modid.world;

import com.mojang.serialization.Codec;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;

/**
 * Feature encargada de generar los 17x17 chunks completos (272x272 bloques) de la 5.ª gran dungeon
 * única "La Cisterna" desde Y=-63 hasta la copa del bosque, sin cortes en bordes de chunk.
 */
public class CisternaFeature extends Feature<DefaultFeatureConfig> {

    public CisternaFeature(Codec<DefaultFeatureConfig> configCodec) {
        super(configCodec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        ServerWorld serverWorld = world.toServerWorld();
        if (serverWorld.getRegistryKey() != World.OVERWORLD) {
            return false;
        }

        BlockPos origin = context.getOrigin();
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;

        CisternaStructure.CisternaAnchor anchor = CisternaStructure.resolveUniqueAnchor(
                world.getSeed(),
                serverWorld,
                context.getGenerator(),
                context.getGenerator().getBiomeSource(),
                serverWorld.getChunkManager().getNoiseConfig(),
                world
        );

        if (Math.abs(chunkX - anchor.startChunkX()) > CisternaStructure.CHUNK_RADIUS
                || Math.abs(chunkZ - anchor.startChunkZ()) > CisternaStructure.CHUNK_RADIUS) {
            return false;
        }

        int minX = chunkX << 4;
        int minZ = chunkZ << 4;
        BlockBox chunkBox = new BlockBox(
                minX,
                world.getBottomY() + 1,
                minZ,
                minX + 15,
                world.getTopYInclusive(),
                minZ + 15
        );

        CisternaPiece.generateChunkForCisterna(
                world,
                chunkBox,
                anchor.centerX(),
                anchor.baseY(),
                anchor.centerZ(),
                context.getRandom(),
                true
        );
        CisternaWorldState.markChunkUpgradedSafe(serverWorld, chunkX, chunkZ);
        return true;
    }
}
