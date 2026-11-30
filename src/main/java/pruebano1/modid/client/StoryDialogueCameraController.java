package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

/**
 * Enfoca suavemente la cámara de los jugadores hacia el NPC que está hablando durante
 * secuencias de diálogo encadenadas entre distintos personajes en la misma zona.
 */
public final class StoryDialogueCameraController {

    private static boolean active = false;
    private static int targetEntityId = -1;
    private static boolean hasSmoothedAngle = false;
    private static float currentYaw = 0.0F;
    private static float currentPitch = 0.0F;

    private StoryDialogueCameraController() {
    }

    public static void focusOn(int entityId, boolean enable) {
        if (!enable || entityId <= 0) {
            targetEntityId = -1;
            if (!enable) {
                clear();
            }
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc != null && mc.player != null && !hasSmoothedAngle) {
            currentYaw = mc.player.getYaw();
            currentPitch = mc.player.getPitch();
            hasSmoothedAngle = true;
        }
        targetEntityId = entityId;
        active = true;
    }

    public static void clear() {
        active = false;
        targetEntityId = -1;
        hasSmoothedAngle = false;
    }

    public static boolean isCameraFocusActive() {
        if (!active || targetEntityId <= 0) {
            return false;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.world == null || mc.player == null || mc.currentScreen != null) {
            return false;
        }
        Entity target = mc.world.getEntityById(targetEntityId);
        return target != null && target.isAlive() && target.squaredDistanceTo(mc.player) <= 48.0D * 48.0D;
    }

    @Nullable
    public static CharlieKirkCinematicController.CameraPose computeCameraLookPose(
            float baseYaw,
            float basePitch
    ) {
        if (!isCameraFocusActive()) {
            return null;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc == null || mc.world == null || mc.player == null) {
            return null;
        }
        Entity target = mc.world.getEntityById(targetEntityId);
        if (target == null) {
            return null;
        }

        Vec3d eye = mc.player.getEyePos();
        Vec3d lookPos = target.getEyePos();
        double dx = lookPos.x - eye.x;
        double dy = lookPos.y - eye.y;
        double dz = lookPos.z - eye.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        if (horiz < 0.01D && Math.abs(dy) < 0.01D) {
            return null;
        }

        float desiredYaw = (float) (MathHelper.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        float desiredPitch = MathHelper.clamp((float) (-(MathHelper.atan2(dy, horiz) * (180.0D / Math.PI))), -55.0F, 55.0F);

        if (!hasSmoothedAngle) {
            currentYaw = baseYaw;
            currentPitch = basePitch;
            hasSmoothedAngle = true;
        }

        float yawDiff = MathHelper.wrapDegrees(desiredYaw - currentYaw);
        float pitchDiff = desiredPitch - currentPitch;
        currentYaw += yawDiff * 0.12F;
        currentPitch = MathHelper.clamp(currentPitch + pitchDiff * 0.12F, -65.0F, 65.0F);

        return new CharlieKirkCinematicController.CameraPose(eye.x, eye.y, eye.z, currentYaw, currentPitch);
    }
}
