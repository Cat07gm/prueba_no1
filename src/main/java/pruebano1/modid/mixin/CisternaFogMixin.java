package pruebano1.modid.mixin;

import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Fog;
import net.minecraft.client.render.FogShape;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.client.CisternaCinematicController;
import pruebano1.modid.client.CisternaClientState;
import pruebano1.modid.network.CisternaBoundsPayload;

/**
 * Aplica niebla densa permanente en todo el bosque de "La Cisterna" sin importar
 * si es de día o de noche, y oscurecimiento abisal en el fondo durante la Fase 2.
 */
@Mixin(BackgroundRenderer.class)
public abstract class CisternaFogMixin {

    @Inject(method = "getFogColor", at = @At("RETURN"), cancellable = true)
    private static void applyCisternaFogColor(
            Camera camera,
            float tickDelta,
            ClientWorld world,
            int viewDistance,
            float skyDarkness,
            CallbackInfoReturnable<Vector4f> cir
    ) {
        CisternaBoundsPayload bounds = CisternaClientState.getBounds();
        net.minecraft.client.world.ClientWorld clientWorld = net.minecraft.client.MinecraftClient.getInstance().world;
        if (bounds == null || !bounds.hasBounds() || camera == null
                || clientWorld == null || clientWorld.getRegistryKey() != net.minecraft.world.World.OVERWORLD) {
            return;
        }

        Vec3d camPos = camera.getPos();
        if (camPos.y < -64.0D || camPos.y > bounds.baseY() + 85.0D) {
            return;
        }
        double dx = camPos.x - (bounds.centerX() + 0.5D);
        double dz = camPos.z - (bounds.centerZ() + 0.5D);
        double outerRange = bounds.radius() + 44.0D;
        double distSq = dx * dx + dz * dz;
        if (distSq >= outerRange * outerRange) {
            return;
        }
        double horizDist = Math.sqrt(distSq);

        float blend = MathHelper.clamp((float) ((outerRange - horizDist) / 28.0D), 0.0F, 1.0F);
        boolean inCisternCore = horizDist <= 44.0D;
        boolean underwater = inCisternCore && camPos.y <= bounds.waterSurfaceY() + 0.5D;

        float tr;
        float tg;
        float tb;
        if (underwater) {
            if (bounds.phase2Darkness()) {
                tr = 0.015F;
                tg = 0.045F;
                tb = 0.11F;
            } else {
                tr = 0.04F;
                tg = 0.17F;
                tb = 0.34F;
            }
        } else if (inCisternCore && camPos.y < bounds.baseY() - 2.0D) {
            tr = 0.12F;
            tg = 0.30F;
            tb = 0.50F;
        } else {
            tr = 0.58F;
            tg = 0.64F;
            tb = 0.70F;
        }

        Vector4f orig = cir.getReturnValue();
        if (orig != null) {
            Vector4f tinted = new Vector4f(
                    MathHelper.lerp(blend, orig.x, tr),
                    MathHelper.lerp(blend, orig.y, tg),
                    MathHelper.lerp(blend, orig.z, tb),
                    orig.w
            );
            cir.setReturnValue(tinted);
        }
    }

    @Inject(method = "applyFog", at = @At("RETURN"), cancellable = true)
    private static void applyCisternaFogDistance(
            Camera camera,
            BackgroundRenderer.FogType fogType,
            Vector4f color,
            float viewDistance,
            boolean thickenFog,
            float skyDarkness,
            CallbackInfoReturnable<Fog> cir
    ) {
        CisternaBoundsPayload bounds = CisternaClientState.getBounds();
        net.minecraft.client.world.ClientWorld clientWorld = net.minecraft.client.MinecraftClient.getInstance().world;
        if (bounds == null || !bounds.hasBounds() || camera == null
                || clientWorld == null || clientWorld.getRegistryKey() != net.minecraft.world.World.OVERWORLD) {
            return;
        }

        Vec3d camPos = camera.getPos();
        if (camPos.y < -64.0D || camPos.y > bounds.baseY() + 85.0D) {
            return;
        }
        double dx = camPos.x - (bounds.centerX() + 0.5D);
        double dz = camPos.z - (bounds.centerZ() + 0.5D);
        double outerRange = bounds.radius() + 44.0D;
        double distSq = dx * dx + dz * dz;
        if (distSq >= outerRange * outerRange) {
            return;
        }
        double horizDist = Math.sqrt(distSq);

        Fog orig = cir.getReturnValue();
        if (orig == null) {
            return;
        }

        float blend = MathHelper.clamp((float) ((outerRange - horizDist) / 28.0D), 0.0F, 1.0F);
        boolean inCisternCore = horizDist <= 44.0D;
        boolean underwater = inCisternCore && camPos.y <= bounds.waterSurfaceY() + 0.5D;

        float targetStart;
        float targetEnd;
        float tr;
        float tg;
        float tb;

        if (underwater) {
            targetStart = 1.0F;
            targetEnd = bounds.phase2Darkness() ? 13.0F : 26.0F;
            if (bounds.phase2Darkness()) {
                tr = 0.015F;
                tg = 0.045F;
                tb = 0.11F;
            } else {
                tr = 0.04F;
                tg = 0.17F;
                tb = 0.34F;
            }
        } else if (inCisternCore && camPos.y < bounds.baseY() - 2.0D) {
            targetStart = 3.0F;
            targetEnd = 36.0F;
            tr = 0.12F;
            tg = 0.30F;
            tb = 0.50F;
        } else {
            boolean aerialDrone = CisternaCinematicController.isDroneAerialShotActive()
                    || camPos.y > bounds.baseY() + 14.0D;
            targetStart = aerialDrone ? 8.0F : 3.5F;
            targetEnd = aerialDrone ? 68.0F : 26.0F;
            tr = 0.58F;
            tg = 0.64F;
            tb = 0.70F;
        }

        float newStart = MathHelper.lerp(blend, orig.start(), targetStart);
        float newEnd = MathHelper.lerp(blend, orig.end(), targetEnd);
        if (newEnd < newStart + 1.5F) {
            newEnd = newStart + 1.5F;
        }

        float r = MathHelper.lerp(blend, orig.red(), tr);
        float g = MathHelper.lerp(blend, orig.green(), tg);
        float b = MathHelper.lerp(blend, orig.blue(), tb);

        cir.setReturnValue(new Fog(newStart, newEnd, FogShape.SPHERE, r, g, b, orig.alpha()));
    }
}
