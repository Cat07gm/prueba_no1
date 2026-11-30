package pruebano1.modid.mixin;

import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.WoodlandMansionGenerator;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.world.MaziStructureProcessor;

/**
 * Inyecta el procesador militar oscuro Mazi en todas las piezas de la Mansión del Bosque.
 */
@Mixin(WoodlandMansionGenerator.Piece.class)
public abstract class WoodlandMansionPieceMixin {

    @Inject(
            method = "createPlacementData(Lnet/minecraft/util/BlockMirror;Lnet/minecraft/util/BlockRotation;)Lnet/minecraft/structure/StructurePlacementData;",
            at = @At("RETURN")
    )
    private static void pruebaNo1$applyMaziMansionOverhaul(
            BlockMirror mirror,
            BlockRotation rotation,
            CallbackInfoReturnable<StructurePlacementData> cir) {
        StructurePlacementData data = cir.getReturnValue();
        if (data != null) {
            data.addProcessor(MaziStructureProcessor.INSTANCE);
        }
    }
}
