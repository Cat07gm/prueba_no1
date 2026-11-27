package pruebano1.modid.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.block.BlockState;
import net.minecraft.block.FireBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.world.CisternaStructure;
import pruebano1.modid.world.DrafteaCasinoManager;

/**
 * Impide que el fuego se propague o queme estructuras del casino "Draftea Tony Diaz"
 * y el bosque/estructuras de "La Cisterna".
 */
@Mixin(FireBlock.class)
public abstract class CasinoFireMixin {

    @Inject(method = "trySpreadingFire", at = @At("HEAD"), cancellable = true)
    private void preventFireSpreadInsideCasino(
            World world,
            BlockPos pos,
            int spreadFactor,
            Random random,
            int currentAge,
            CallbackInfo ci
    ) {
        if (DrafteaCasinoManager.isProtectedBlock(world, pos)
                || (world instanceof ServerWorld sw && CisternaStructure.isPosInCisterna(sw, pos))) {
            ci.cancel();
        }
    }

    @WrapOperation(
            method = "scheduledTick",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/world/ServerWorld;setBlockState(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;I)Z",
                    ordinal = 1
            )
    )
    private boolean preventScheduledTickFireSpread(
            ServerWorld world,
            BlockPos pos,
            BlockState state,
            int flags,
            Operation<Boolean> original
    ) {
        if (DrafteaCasinoManager.isProtectedBlock(world, pos)
                || CisternaStructure.isPosInCisterna(world, pos)) {
            return false;
        }
        return original.call(world, pos, state, flags);
    }
}
