package pruebano1.modid.mixin;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.explosion.ExplosionImpl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.world.AntiLonTerryDungeonManager;
import pruebano1.modid.world.CisternaStructure;
import pruebano1.modid.world.DrafteaCasinoManager;
import pruebano1.modid.world.PalacioNacionalStructure;

import java.util.ArrayList;
import java.util.List;

/**
 * Evita que TNT, creepers, camas u otras explosiones destruyan bloques dentro del casino "Draftea Tony Diaz",
 * de las dungeons principales o de Zona Anti (Anti Lon Terry).
 */
@Mixin(ExplosionImpl.class)
public abstract class CasinoExplosionMixin {

    @Shadow
    @Final
    private ServerWorld world;

    private static boolean isExplosionProtected(ServerWorld world, BlockPos pos) {
        return DrafteaCasinoManager.isProtectedBlock(world, pos)
                || PalacioNacionalStructure.isPosInPalacioNacional(world, pos)
                || CisternaStructure.isPosInCisterna(world, pos)
                || AntiLonTerryDungeonManager.isProtectedBlock(world, pos)
                || pruebano1.modid.compat.WaystonesIntegration.isUnbreakableWaystone(world, pos);
    }

    @Inject(method = "getBlocksToDestroy", at = @At("RETURN"), cancellable = true)
    private void filterCasinoProtectedBlocks(CallbackInfoReturnable<List<BlockPos>> cir) {
        List<BlockPos> blocks = cir.getReturnValue();
        if (blocks == null || blocks.isEmpty()) {
            return;
        }
        var dim = this.world.getRegistryKey();
        if (dim != net.minecraft.world.World.OVERWORLD && dim != net.minecraft.world.World.END) {
            return;
        }

        List<BlockPos> filtered = null;
        int size = blocks.size();
        for (int i = 0; i < size; i++) {
            BlockPos pos = blocks.get(i);
            if (isExplosionProtected(this.world, pos)) {
                if (filtered == null) {
                    filtered = new ArrayList<>(size);
                    for (int j = 0; j < i; j++) {
                        filtered.add(blocks.get(j));
                    }
                }
            } else if (filtered != null) {
                filtered.add(pos);
            }
        }
        if (filtered != null) {
            cir.setReturnValue(filtered);
        }
    }
}
