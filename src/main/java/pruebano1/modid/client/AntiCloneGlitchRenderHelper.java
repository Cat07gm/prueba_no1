package pruebano1.modid.client;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import pruebano1.modid.Prueba_no1;
import software.bernie.geckolib.object.Color;

/**
 * Helper compartido para dar el efecto visual de glitch, parpadeo cian/morado y vibración
 * de fotogramas a los clones Anti de Zona Anti.
 */
public final class AntiCloneGlitchRenderHelper {

    public static final Identifier GLITCH_OVERLAY_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/anti_lon_terry_glitch_overlay.png"
    );

    public static final RenderLayer OVERLAY_LAYER = RenderLayer.getEntityTranslucentEmissive(GLITCH_OVERLAY_TEXTURE);

    private AntiCloneGlitchRenderHelper() {
    }

    public static boolean isGlitchBurstFrame(Entity entity, float partialTick) {
        float t = entity.age + partialTick;
        int bucket = Math.floorMod((int) (t * 0.65F) + entity.getId() * 7, 29);
        return bucket < 5;
    }

    public static void applyPreRenderJitter(MatrixStack poseStack, Entity entity, float partialTick) {
        if (!isGlitchBurstFrame(entity, partialTick)) {
            return;
        }
        int frame = (int) ((entity.age + partialTick) * 3.0F) + entity.getId() * 13;
        float jx = (((frame * 73) & 15) / 15.0F - 0.5F) * 0.14F;
        float jy = (((frame * 37) & 15) / 15.0F - 0.5F) * 0.06F;
        float jz = (((frame * 97) & 15) / 15.0F - 0.5F) * 0.14F;
        poseStack.translate(jx, jy, jz);
        if ((frame & 3) == 0) {
            float sx = 1.0F + (((frame & 7) - 3) * 0.025F);
            poseStack.scale(sx, 1.0F / MathHelper.sqrt(Math.max(0.85F, sx)), sx);
        }
    }

    public static Color applyAntiCloneTint(Entity entity, float partialTick, Color baseColor) {
        if (!isGlitchBurstFrame(entity, partialTick)) {
            return baseColor;
        }
        int step = Math.floorMod(entity.age + entity.getId(), 3);
        return switch (step) {
            case 0 -> Color.ofRGBA(125, 250, 255, 255);
            case 1 -> Color.ofRGBA(225, 130, 255, 255);
            default -> Color.ofRGBA(235, 245, 255, 220);
        };
    }

    public static int computeOverlayColor(Entity entity, float partialTick) {
        float pulse = Math.abs(MathHelper.sin((entity.age + partialTick) * 0.22F + entity.getId()));
        int alpha = isGlitchBurstFrame(entity, partialTick)
                ? 175
                : Math.round(70.0F + 65.0F * pulse);
        return (entity.age & 4) == 0
                ? Color.ofRGBA(25, 245, 255, alpha).argbInt()
                : Color.ofRGBA(185, 65, 255, alpha).argbInt();
    }
}
