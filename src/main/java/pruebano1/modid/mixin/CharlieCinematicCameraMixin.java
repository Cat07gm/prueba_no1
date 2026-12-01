package pruebano1.modid.mixin;

import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.client.AmloCinematicController;
import pruebano1.modid.client.AntiLonTerryCinematicController;
import pruebano1.modid.client.CharlieKirkCinematicController;
import pruebano1.modid.client.CisternaCinematicController;
import pruebano1.modid.client.StoryDialogueCameraController;
import pruebano1.modid.world.CasinoPrankManager;

/** Mixin de integración con el motor base. */
@Mixin(Camera.class)
public abstract class CharlieCinematicCameraMixin {

    @Shadow
    private boolean thirdPerson;

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Shadow
    protected abstract void setPos(double x, double y, double z);

    @Shadow
    public abstract float getYaw();

    @Shadow
    public abstract float getPitch();

    @Inject(method = "update", at = @At("TAIL"))
    private void applyCharlieCinematicCamera(
            BlockView area,
            Entity focusedEntity,
            boolean thirdPerson,
            boolean inverseView,
            float tickDelta,
            CallbackInfo ci
    ) {
        if (AntiLonTerryCinematicController.isCameraOverrideActive()) {
            this.thirdPerson = true;
            CharlieKirkCinematicController.CameraPose pose = AntiLonTerryCinematicController.computeCameraPose(tickDelta);
            if (pose != null) {
                this.setPos(pose.x(), pose.y(), pose.z());
                this.setRotation(pose.yaw(), pose.pitch());
            }
            return;
        }
        if (CharlieKirkCinematicController.isCameraOverrideActive()) {
            this.thirdPerson = true;
            CharlieKirkCinematicController.CameraPose pose = CharlieKirkCinematicController.computeCameraPose(tickDelta);
            if (pose != null) {
                this.setPos(pose.x(), pose.y(), pose.z());
                this.setRotation(pose.yaw(), pose.pitch());
            }
            return;
        }
        if (CisternaCinematicController.isCameraOverrideActive()) {
            this.thirdPerson = true;
            CharlieKirkCinematicController.CameraPose pose = CisternaCinematicController.computeCameraPose(tickDelta);
            if (pose != null) {
                this.setPos(pose.x(), pose.y(), pose.z());
                this.setRotation(pose.yaw(), pose.pitch());
            }
            return;
        }
        if (AmloCinematicController.isCameraOverrideActive()) {
            this.thirdPerson = true;
            CharlieKirkCinematicController.CameraPose pose = AmloCinematicController.computeCameraPose(tickDelta);
            if (pose != null) {
                this.setPos(pose.x(), pose.y(), pose.z());
                this.setRotation(pose.yaw(), pose.pitch());
            }
            return;
        }
        if (StoryDialogueCameraController.isCameraFocusActive()) {
            CharlieKirkCinematicController.CameraPose pose = StoryDialogueCameraController.computeCameraLookPose(
                    this.getYaw(),
                    this.getPitch()
            );
            if (pose != null) {
                this.setRotation(pose.yaw(), pose.pitch());
            }
        }
        int dizzyTicks = CasinoPrankManager.getClientYakultDizzyTicks();
        if (dizzyTicks > 0 && focusedEntity != null) {
            float time = (focusedEntity.age + tickDelta) * 0.16F;
            float intensity = MathHelper.clamp(dizzyTicks / 60.0F, 0.0F, 1.0F);
            float yawOffset = MathHelper.sin(time) * 7.5F * intensity;
            float pitchOffset = MathHelper.cos(time * 1.35F) * 4.5F * intensity;
            this.setRotation(this.getYaw() + yawOffset, MathHelper.clamp(this.getPitch() + pitchOffset, -89.0F, 89.0F));
        }
    }
}
