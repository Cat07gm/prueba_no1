package pruebano1.modid.mixin;

import com.mojang.datafixers.util.Pair;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePoolElement;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.world.SinglePoolElementIdAccess;

import java.util.ArrayList;
import java.util.List;

/** Elimina los centros y piezas de aldeas zombis/abandonadas de los pools de generación. */
@Mixin(StructurePool.class)
public abstract class NoZombieVillagePoolMixin {

    @Shadow
    @Final
    @Mutable
    private List<Pair<StructurePoolElement, Integer>> elementWeights;

    @Shadow
    @Final
    private ObjectArrayList<StructurePoolElement> elements;

    @Inject(
            method = {
                    "<init>(Lnet/minecraft/registry/entry/RegistryEntry;Ljava/util/List;)V",
                    "<init>(Lnet/minecraft/registry/entry/RegistryEntry;Ljava/util/List;Lnet/minecraft/structure/pool/StructurePool$Projection;)V"
            },
            at = @At("RETURN")
    )
    private void pruebaNo1$stripZombieVillageElements(CallbackInfo ci) {
        if (this.elementWeights == null || this.elementWeights.isEmpty()) {
            return;
        }
        boolean hasZombie = false;
        boolean hasNormal = false;
        for (Pair<StructurePoolElement, Integer> pair : this.elementWeights) {
            if (isZombieVillageElement(pair.getFirst())) {
                hasZombie = true;
            } else {
                hasNormal = true;
            }
        }
        if (!hasZombie || !hasNormal) {
            return;
        }
        List<Pair<StructurePoolElement, Integer>> filtered = new ArrayList<>(this.elementWeights.size());
        for (Pair<StructurePoolElement, Integer> pair : this.elementWeights) {
            if (!isZombieVillageElement(pair.getFirst())) {
                filtered.add(pair);
            }
        }
        this.elementWeights = filtered;
        if (this.elements != null) {
            this.elements.removeIf(NoZombieVillagePoolMixin::isZombieVillageElement);
        }
    }

    @Unique
    private static boolean isZombieVillageElement(StructurePoolElement element) {
        if (element instanceof SinglePoolElementIdAccess access) {
            Identifier id = access.pruebaNo1$getLocationId();
            if (id != null && "minecraft".equals(id.getNamespace())) {
                String path = id.getPath();
                return path.startsWith("village/") && path.contains("/zombie/");
            }
        }
        return false;
    }
}
