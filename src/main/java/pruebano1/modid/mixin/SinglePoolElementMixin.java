package pruebano1.modid.mixin;

import com.mojang.datafixers.util.Either;
import net.minecraft.structure.StructureLiquidSettings;
import net.minecraft.structure.StructurePlacementData;
import net.minecraft.structure.StructureTemplate;
import net.minecraft.structure.pool.SinglePoolElement;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.world.IsraelitaVillageProcessor;
import pruebano1.modid.world.MaziStructureProcessor;
import pruebano1.modid.world.SinglePoolElementIdAccess;

import java.util.Optional;

@Mixin(SinglePoolElement.class)
public abstract class SinglePoolElementMixin implements SinglePoolElementIdAccess {

    @Shadow
    @Final
    protected Either<Identifier, StructureTemplate> location;

    @Override
    public @Nullable Identifier pruebaNo1$getLocationId() {
        return this.location.left().orElse(null);
    }

    @Inject(method = "createPlacementData", at = @At("RETURN"))
    private void pruebaNo1$applyIsraelitaVillageFacade(
            BlockRotation rotation,
            BlockBox boundingBox,
            StructureLiquidSettings liquidSettings,
            boolean keepJigsaws,
            CallbackInfoReturnable<StructurePlacementData> cir) {
        Optional<Identifier> idOpt = this.location.left();
        if (idOpt.isEmpty()) {
            return;
        }
        Identifier id = idOpt.get();
        String path = id.getPath();
        if (!"minecraft".equals(id.getNamespace())) {
            return;
        }
        StructurePlacementData data = cir.getReturnValue();
        if (data == null) {
            return;
        }
        if (path.startsWith("pillager_outpost/")) {
            data.addProcessor(MaziStructureProcessor.INSTANCE);
            return;
        }
        if (!path.startsWith("village/") || path.contains("/zombie/")) {
            return;
        }
        if (path.startsWith("village/common/")) {
            data.addProcessor(IsraelitaVillageProcessor.INSTANCE_COMMON);
            return;
        }
        boolean isStreet = path.contains("/streets/") || path.contains("/terminators/");
        data.addProcessor(isStreet
                ? IsraelitaVillageProcessor.INSTANCE_STREET
                : IsraelitaVillageProcessor.INSTANCE_BUILDING);
    }
}
