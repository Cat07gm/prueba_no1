package pruebano1.modid.mixin;

import net.minecraft.client.render.model.json.GeneratedItemModel;
import net.minecraft.client.render.model.json.ModelElement;
import net.minecraft.client.texture.SpriteContents;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.Prueba_no1;

import java.util.ArrayList;
import java.util.List;

/**
 * Aplica emisión de luz máxima (lightEmission = 15, shade = false) exclusivamente a la capa *_glow
 * de los ítems de Escarlata Jotwils para que las zonas más calientes brillen en la oscuridad.
 */
@Mixin(GeneratedItemModel.class)
public abstract class EmissiveItemLayerMixin {

    @Inject(method = "addLayerElements", at = @At("RETURN"), cancellable = true)
    private void applyGlowLightEmission(
            int tintIndex,
            String name,
            SpriteContents contents,
            CallbackInfoReturnable<List<ModelElement>> cir
    ) {
        if (contents == null
                || !Prueba_no1.MOD_ID.equals(contents.getId().getNamespace())
                || !contents.getId().getPath().endsWith("_glow")) {
            return;
        }
        List<ModelElement> original = cir.getReturnValue();
        List<ModelElement> emissive = new ArrayList<>(original.size());
        for (ModelElement e : original) {
            emissive.add(new ModelElement(
                    new Vector3f(e.from.x - 0.004F, e.from.y - 0.004F, e.from.z - 0.004F),
                    new Vector3f(e.to.x + 0.004F, e.to.y + 0.004F, e.to.z + 0.004F),
                    e.faces,
                    e.rotation,
                    false,
                    15
            ));
        }
        cir.setReturnValue(emissive);
    }
}
