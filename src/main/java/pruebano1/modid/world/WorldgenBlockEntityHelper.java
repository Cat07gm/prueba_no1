package pruebano1.modid.world;

import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.chunk.Chunk;
import org.jetbrains.annotations.Nullable;

/**
 * Restaura entidades de bloque de manera segura durante la generación de chunks
 * sin provocar advertencias ni bloqueos por acceder a BlockEntities antes de tiempo.
 */
public final class WorldgenBlockEntityHelper {

    private WorldgenBlockEntityHelper() {
    }

    public static @Nullable BlockEntity restoreBlockEntitySafe(
            StructureWorldAccess world,
            BlockPos pos,
            BlockState state,
            NbtCompound beData
    ) {
        if (world == null || pos == null || state == null || !state.hasBlockEntity() || beData == null) {
            return null;
        }
        Chunk chunk = world.getChunk(pos);
        BlockEntity existing = chunk.getBlockEntity(pos);
        if (existing != null) {
            existing.read(beData, world.getRegistryManager());
            existing.markDirty();
            return existing;
        }
        if (state.getBlock() instanceof BlockEntityProvider provider) {
            BlockEntity created = provider.createBlockEntity(pos, state);
            if (created == null) {
                return null;
            }
            created.read(beData, world.getRegistryManager());
            chunk.setBlockEntity(created);
            created.markDirty();
            return created;
        }
        return null;
    }
}
