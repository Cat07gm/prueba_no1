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
 * Feature encargada de generar los 31×31 chunks completos (496×496 bloques) de la 6.ª Gran Dungeon
 * "Zona Anti · Anti Lon Terry" en World.END.
 */
public class AntiLonTerryDungeonFeature extends Feature<DefaultFeatureConfig> {

    public AntiLonTerryDungeonFeature(Codec<DefaultFeatureConfig> configCodec) {
        super(configCodec);
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        StructureWorldAccess world = context.getWorld();
        ServerWorld serverWorld = world.toServerWorld();
        if (serverWorld.getRegistryKey() != World.END) {
            return false;
        }

        BlockPos origin = context.getOrigin();
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;

        AntiLonTerryDungeonStructure.AntiArenaAnchor anchor = AntiLonTerryDungeonStructure.resolveUniqueAnchor(
                world.getSeed(),
                serverWorld,
                context.getGenerator(),
                context.getGenerator().getBiomeSource(),
                serverWorld.getChunkManager().getNoiseConfig(),
                world
        );

        if (Math.abs(chunkX - anchor.startChunkX()) > AntiLonTerryDungeonStructure.CHUNK_RADIUS
                || Math.abs(chunkZ - anchor.startChunkZ()) > AntiLonTerryDungeonStructure.CHUNK_RADIUS) {
            return false;
        }

        int minX = chunkX << 4;
        int minZ = chunkZ << 4;
        BlockBox chunkBox = new BlockBox(minX, 0, minZ, minX + 15, 145, minZ + 15);
        AntiLonTerryDungeonPiece.generateChunkForDungeon(world, chunkBox, anchor, true);
        AntiLonTerryDungeonWorldState.markChunkUpgradedSafe(serverWorld, chunkX, chunkZ);
        return true;
    }
}
