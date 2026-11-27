package pruebano1.modid.client;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.consume.UseAction;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import pruebano1.modid.world.AstralitaSpikeChargeManager;
import pruebano1.modid.world.DownedStateManager;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Animador cliente de estilo "Vanilla-Plus" para las posturas de agacharse, saltar,
 * comer y beber del jugador. Conserva los cuboides rígidos, proporciones y estética
 * de Minecraft, manteniendo sincronizados la segunda capa de skin, las armaduras,
 * las capas, las alas 3D de Scarty y los ítems en mano.
 */
public final class PlayerPoseAnimator {

    private static final float SNEAK_BLEND_RATE = 0.58F;
    private static final float JUMP_ENTER_RATE = 0.75F;
    private static final float JUMP_EXIT_RATE = 0.50F;
    private static final float TILT_BLEND_RATE = 0.45F;
    private static final float CONSUME_ENTER_RATE = 0.58F;
    private static final float CONSUME_EXIT_RATE = 0.48F;
    private static final float CONSUME_SWING_CANCEL_RATE = 0.82F;
    private static final float COMBAT_ENTER_RATE = 0.28F;
    private static final float COMBAT_EXIT_RATE = 0.14F;

    private static final Map<AbstractClientPlayerEntity, PoseTracker> TRACKERS =
            Collections.synchronizedMap(new WeakHashMap<>());

    private static final class PoseTracker {
        float lastRenderAge = Float.NaN;
        float sneakBlend = 0.0F;
        float jumpBlend = 0.0F;
        float verticalTilt = 0.0F;
        float airTicks = 0.0F;
        boolean airborneConfirmed = false;
        boolean wasJumpActive = false;
        float jumpLeadSign = 1.0F;
        float consumeBlend = 0.0F;
        int consumeKind = PlayerPoseRenderStateAccess.CONSUME_NONE;
        Arm consumeArm = Arm.RIGHT;
        float consumeTicks = 0.0F;
        float consumeProgress = 0.0F;
        float combatBlend = 0.0F;

        void reset(float renderAge) {
            this.lastRenderAge = renderAge;
            this.sneakBlend = 0.0F;
            this.jumpBlend = 0.0F;
            this.verticalTilt = 0.0F;
            this.airTicks = 0.0F;
            this.airborneConfirmed = false;
            this.wasJumpActive = false;
            this.jumpLeadSign = 1.0F;
            this.consumeBlend = 0.0F;
            this.consumeKind = PlayerPoseRenderStateAccess.CONSUME_NONE;
            this.consumeArm = Arm.RIGHT;
            this.consumeTicks = 0.0F;
            this.consumeProgress = 0.0F;
            this.combatBlend = 0.0F;
        }
    }

    private PlayerPoseAnimator() {
    }

    /**
     * Actualiza los pesos suavizados por jugador antes de copiar el estado al modelo.
     */
    public static void updateState(AbstractClientPlayerEntity player, PlayerEntityRenderState state, float tickDelta) {
        if (!(state instanceof PlayerPoseRenderStateAccess access) || player == null) {
            return;
        }

        PoseTracker tracker = TRACKERS.computeIfAbsent(player, ignored -> new PoseTracker());
        float renderAge = player.age + tickDelta;
        float dt;
        if (Float.isNaN(tracker.lastRenderAge) || renderAge < tracker.lastRenderAge - 0.5F) {
            tracker.reset(renderAge);
            dt = 0.0F;
        } else {
            dt = Math.min(2.0F, Math.max(0.0F, renderAge - tracker.lastRenderAge));
            if (dt > 0.0001F) {
                tracker.lastRenderAge = renderAge;
            }
        }

        boolean suppressAll = player.isSpectator()
                || !player.isAlive()
                || player.deathTime > 0
                || player.isSleeping()
                || player.hasVehicle()
                || player.isGliding()
                || player.isSwimming()
                || player.isInSwimmingPose()
                || player.isCrawling()
                || player.isUsingRiptide()
                || DownedStateManager.isDowned(player);

        if (suppressAll) {
            tracker.sneakBlend = 0.0F;
            tracker.jumpBlend = 0.0F;
            tracker.verticalTilt = 0.0F;
            tracker.airTicks = 0.0F;
            tracker.airborneConfirmed = false;
            tracker.wasJumpActive = false;
            tracker.consumeBlend = 0.0F;
            tracker.consumeKind = PlayerPoseRenderStateAccess.CONSUME_NONE;
            tracker.consumeArm = Arm.RIGHT;
            tracker.consumeTicks = 0.0F;
            tracker.consumeProgress = 0.0F;
        } else {
            if (dt > 0.0001F) {
                float targetSneak = player.isInSneakingPose() ? 1.0F : 0.0F;
                tracker.sneakBlend = approachExp(tracker.sneakBlend, targetSneak, SNEAK_BLEND_RATE, dt);

                double lerpVy = player.lerpVelocity(tickDelta).y;
                double deltaY = player.getY() - player.prevY;
                float vy = (player instanceof OtherClientPlayerEntity && Math.abs(deltaY) > Math.abs(lerpVy))
                        ? (float) deltaY
                        : (float) lerpVy;

                boolean suppressJump = player.getAbilities().flying
                        || player.isTouchingWater()
                        || player.isInLava()
                        || player.isClimbing();

                float targetJump = 0.0F;
                if (!suppressJump && !player.isOnGround()) {
                    tracker.airTicks += dt;
                    if (vy > 0.085F || player.fallDistance > 0.45F || vy < -0.17F || tracker.airTicks > 2.2F) {
                        tracker.airborneConfirmed = true;
                    }
                    if (tracker.airborneConfirmed) {
                        targetJump = 1.0F;
                    }
                } else {
                    tracker.airTicks = 0.0F;
                    tracker.airborneConfirmed = false;
                }

                boolean jumpActive = targetJump > 0.5F;
                if (jumpActive && !tracker.wasJumpActive) {
                    if (state.limbAmplitudeMultiplier > 0.08F) {
                        float strideCos = MathHelper.cos(state.limbFrequency * 0.6662F);
                        tracker.jumpLeadSign = (strideCos >= 0.0F) ? 1.0F : -1.0F;
                    } else {
                        tracker.jumpLeadSign = (state.mainArm == Arm.RIGHT) ? 1.0F : -1.0F;
                    }
                }
                tracker.wasJumpActive = jumpActive;

                float jumpRate = targetJump > tracker.jumpBlend ? JUMP_ENTER_RATE : JUMP_EXIT_RATE;
                tracker.jumpBlend = approachExp(tracker.jumpBlend, targetJump, jumpRate, dt);

                float targetTilt = MathHelper.clamp(vy / 0.42F, -1.0F, 1.0F);
                tracker.verticalTilt = approachExp(tracker.verticalTilt, targetTilt, TILT_BLEND_RATE, dt);
            }

            int activeKind = PlayerPoseRenderStateAccess.CONSUME_NONE;
            Arm activeArm = player.getMainArm();
            ItemStack activeStack = ItemStack.EMPTY;
            if (player.isUsingItem()) {
                Hand hand = player.getActiveHand() != null ? player.getActiveHand() : Hand.MAIN_HAND;
                activeStack = player.getActiveItem();
                if (activeStack.isEmpty()) {
                    activeStack = player.getStackInHand(hand);
                }
                UseAction useAction = activeStack.getUseAction();
                if (useAction == UseAction.EAT) {
                    activeKind = PlayerPoseRenderStateAccess.CONSUME_EAT;
                } else if (useAction == UseAction.DRINK) {
                    activeKind = PlayerPoseRenderStateAccess.CONSUME_DRINK;
                }
                activeArm = (hand == Hand.MAIN_HAND) ? player.getMainArm() : player.getMainArm().getOpposite();
            }

            if (activeKind != PlayerPoseRenderStateAccess.CONSUME_NONE) {
                if (tracker.consumeBlend <= 0.02F
                        || tracker.consumeKind != activeKind
                        || tracker.consumeArm != activeArm) {
                    tracker.consumeKind = activeKind;
                    tracker.consumeArm = activeArm;
                    tracker.consumeTicks = 0.0F;
                    tracker.consumeProgress = 0.0F;
                }

                int maxUse = activeStack.getMaxUseTime(player);
                int left = player.getItemUseTimeLeft();
                if (maxUse > 0 && left > 0 && left <= maxUse) {
                    float exactTicks = Math.max(0.0F, (float) (maxUse - left) + tickDelta - 1.0F);
                    tracker.consumeTicks = exactTicks;
                    tracker.consumeProgress = MathHelper.clamp(exactTicks / (float) maxUse, 0.0F, 1.0F);
                } else if (dt > 0.0001F) {
                    tracker.consumeTicks += dt;
                    tracker.consumeProgress = MathHelper.clamp(tracker.consumeTicks / 32.0F, 0.0F, 1.0F);
                }

                if (dt > 0.0001F) {
                    tracker.consumeBlend = approachExp(tracker.consumeBlend, 1.0F, CONSUME_ENTER_RATE, dt);
                }
            } else {
                if (dt > 0.0001F) {
                    boolean swingingArm = state.handSwingProgress > 0.01F && state.preferredArm == tracker.consumeArm;
                    float exitRate = swingingArm ? CONSUME_SWING_CANCEL_RATE : CONSUME_EXIT_RATE;
                    tracker.consumeBlend = approachExp(tracker.consumeBlend, 0.0F, exitRate, dt);
                    tracker.consumeTicks += dt * 0.35F;
                }
                if (tracker.consumeBlend <= 0.002F) {
                    tracker.consumeBlend = 0.0F;
                    tracker.consumeKind = PlayerPoseRenderStateAccess.CONSUME_NONE;
                    tracker.consumeTicks = 0.0F;
                    tracker.consumeProgress = 0.0F;
                }
            }
        }

        access.pruebaNo1$setSneakBlend(tracker.sneakBlend);
        access.pruebaNo1$setJumpBlend(tracker.jumpBlend);
        access.pruebaNo1$setVerticalTilt(tracker.verticalTilt);
        access.pruebaNo1$setJumpLeadSign(tracker.jumpLeadSign);
        access.pruebaNo1$setConsumeBlend(tracker.consumeBlend);
        access.pruebaNo1$setConsumeKind(tracker.consumeKind);
        access.pruebaNo1$setConsumeArm(tracker.consumeArm);
        access.pruebaNo1$setConsumeTicks(tracker.consumeTicks);
        access.pruebaNo1$setConsumeProgress(tracker.consumeProgress);

        // Rastreo progresivo sincronizado desde servidor para el crecimiento por golpe de los pinchos dorsales
        if (player.isSpectator() || !player.isAlive() || player.deathTime > 0 || DownedStateManager.isDowned(player)) {
            tracker.combatBlend = 0.0F;
        } else {
            float targetCharge = AstralitaSpikeChargeManager.getClientChargeRatio(player);
            if (dt > 0.0001F) {
                float combatRate = targetCharge > tracker.combatBlend ? COMBAT_ENTER_RATE : COMBAT_EXIT_RATE;
                tracker.combatBlend = approachExp(tracker.combatBlend, targetCharge, combatRate, dt);
                if (targetCharge <= 0.0F && tracker.combatBlend < 0.001F) {
                    tracker.combatBlend = 0.0F;
                }
            }
        }
        access.pruebaNo1$setCombatBlend(tracker.combatBlend);
    }

    /**
     * Suaviza la bajada vertical del modelo al agacharse para que el cambio entre
     * estar de pie y agachado no dé un salto brusco en un solo frame.
     */
    public static Vec3d adjustSneakPositionOffset(PlayerEntityRenderState state, Vec3d vanillaOffset) {
        if (!(state instanceof PlayerPoseRenderStateAccess access)) {
            return vanillaOffset;
        }
        float s = access.pruebaNo1$getEffectiveSneak();
        double desiredY = (state.baseScale * -2.0D * s) / 16.0D;
        double vanillaY = state.isInSneakingPose ? (state.baseScale * -2.0D) / 16.0D : 0.0D;
        double deltaY = desiredY - vanillaY;
        if (Math.abs(deltaY) > 1.0E-5D) {
            return vanillaOffset.add(0.0D, deltaY, 0.0D);
        }
        return vanillaOffset;
    }

    /**
     * Aplica las posturas estilizadas sobre el modelo bípedo del jugador.
     */
    public static void applyPoses(BipedEntityModel<?> model, PlayerEntityRenderState state) {
        if (!(state instanceof PlayerPoseRenderStateAccess access)) {
            return;
        }
        if (state.spectator
                || state.isSwimming
                || state.isGliding
                || state.hasVehicle
                || state.usingRiptide
                || state.pose == EntityPose.SLEEPING
                || state.deathTime > 0.0F) {
            return;
        }

        float s = access.pruebaNo1$getEffectiveSneak();
        float j = access.pruebaNo1$getJumpBlend();
        float c = access.pruebaNo1$getConsumeBlend();
        if (!state.isInSneakingPose && s <= 0.001F && j <= 0.001F && c <= 0.001F) {
            return;
        }

        // Revertir el ajuste booleano de agachado vanilla para aplicar la transición suavizada.
        if (state.isInSneakingPose) {
            model.body.pitch -= 0.5F;
            model.rightArm.pitch -= 0.4F;
            model.leftArm.pitch -= 0.4F;
            model.rightLeg.pivotZ -= 4.0F;
            model.leftLeg.pivotZ -= 4.0F;
            model.head.pivotY -= 4.2F;
            model.body.pivotY -= 3.2F;
            model.leftArm.pivotY -= 3.2F;
            model.rightArm.pivotY -= 3.2F;
        }

        boolean swingingRight = state.handSwingProgress > 0.0F && state.preferredArm == Arm.RIGHT;
        boolean swingingLeft = state.handSwingProgress > 0.0F && state.preferredArm == Arm.LEFT;
        boolean rightFree = isArmFreeForPose(state.rightArmPose, swingingRight);
        boolean leftFree = isArmFreeForPose(state.leftArmPose, swingingLeft);
        float turnScale = isAimingOrBlocking(state) ? 0.2F : 1.0F;
        if (c > 0.001F) {
            turnScale = MathHelper.lerp(c, turnScale, 0.25F);
        }
        float handSign = (state.mainArm == Arm.RIGHT) ? 1.0F : -1.0F;

        float extraBodyY = 0.0F;
        float extraBodyZ = 0.0F;
        float extraBodyYaw = 0.0F;

        if (s > 0.001F) {
            float walkFactor = MathHelper.clamp(state.limbAmplitudeMultiplier * 2.2F, 0.0F, 1.0F);
            float idleFactor = 1.0F - walkFactor;
            float breath = MathHelper.sin(state.age * 0.09F);
            float prowlBob = Math.abs(MathHelper.cos(state.limbFrequency * 0.6662F)) * 0.5F * walkFactor;

            float sneakBodyPitch = 0.54F + 0.025F * breath * idleFactor + 0.04F * walkFactor;
            float sneakBodyYaw = handSign * 0.12F * idleFactor * turnScale;
            float sneakBodyY = 3.35F + prowlBob;
            float sneakBodyZ = -0.45F * idleFactor;

            model.body.pitch += s * sneakBodyPitch;
            model.body.yaw += s * sneakBodyYaw;
            model.body.pivotY += s * sneakBodyY;
            model.body.pivotZ += s * sneakBodyZ;

            extraBodyY += s * sneakBodyY;
            extraBodyZ += s * sneakBodyZ;
            extraBodyYaw += s * sneakBodyYaw;

            model.head.pivotY += s * (4.15F + prowlBob + 0.07F * breath * idleFactor);
            model.head.pivotZ += s * (-0.60F - 0.25F * idleFactor);
            model.head.roll += s * (-handSign * 0.035F * idleFactor * turnScale);

            float legStrideScale = 1.0F + 0.12F * s * walkFactor;
            model.leftLeg.pitch *= legStrideScale;
            model.rightLeg.pitch *= legStrideScale;

            ModelPart leadLeg = (handSign > 0.0F) ? model.leftLeg : model.rightLeg;
            ModelPart rearLeg = (handSign > 0.0F) ? model.rightLeg : model.leftLeg;

            leadLeg.pivotY += s * (-0.55F * idleFactor - 0.35F * walkFactor + prowlBob * 0.4F);
            leadLeg.pivotZ += s * (3.05F * idleFactor + 4.05F * walkFactor);
            leadLeg.pitch += s * (-0.16F * idleFactor + 0.06F * walkFactor);
            leadLeg.yaw += s * (-handSign * 0.09F * idleFactor);

            rearLeg.pivotY += s * (-0.45F * idleFactor - 0.35F * walkFactor + prowlBob * 0.4F);
            rearLeg.pivotZ += s * (4.75F * idleFactor + 4.05F * walkFactor);
            rearLeg.pitch += s * (0.33F * idleFactor + 0.10F * walkFactor);
            rearLeg.yaw += s * (handSign * 0.11F * idleFactor);

            model.rightLeg.roll += s * 0.04F;
            model.leftLeg.roll -= s * 0.04F;

            if (rightFree) {
                model.rightArm.pitch += s * ((handSign > 0.0F ? 0.32F : 0.20F) * idleFactor + 0.36F * walkFactor + 0.02F * breath);
                model.rightArm.roll += s * (0.13F + 0.015F * breath);
                model.rightArm.yaw += s * sneakBodyYaw;
            } else if (state.rightArmPose != BipedEntityModel.ArmPose.SPYGLASS
                    && state.rightArmPose != BipedEntityModel.ArmPose.BOW_AND_ARROW) {
                model.rightArm.pitch += s * 0.35F;
            }

            if (leftFree) {
                model.leftArm.pitch += s * ((handSign < 0.0F ? 0.32F : 0.20F) * idleFactor + 0.36F * walkFactor + 0.02F * breath);
                model.leftArm.roll -= s * (0.13F + 0.015F * breath);
                model.leftArm.yaw += s * sneakBodyYaw;
            } else if (state.leftArmPose != BipedEntityModel.ArmPose.SPYGLASS
                    && state.leftArmPose != BipedEntityModel.ArmPose.BOW_AND_ARROW) {
                model.leftArm.pitch += s * 0.35F;
            }
        }

        if (j > 0.001F) {
            float vt = access.pruebaNo1$getVerticalTilt();
            float ascent = MathHelper.clamp(vt, 0.0F, 1.0F);
            float descent = MathHelper.clamp(-vt, 0.0F, 1.0F);
            float midAir = 1.0F - Math.min(1.0F, Math.abs(vt) * 0.85F);
            float leadSign = access.pruebaNo1$getJumpLeadSign();
            float moveFactor = MathHelper.clamp(state.limbAmplitudeMultiplier * 2.2F, 0.0F, 1.0F);
            float stillJumpFactor = 1.0F - moveFactor;
            float airFlutter = MathHelper.sin(state.age * 0.42F) * 0.035F * descent;

            // Conservamos el ritmo vanilla al correr y saltar, aplicando solo una inclinación sutil del torso.
            float airBodyPitch = (-0.03F * ascent + 0.06F * descent) + 0.05F * moveFactor;
            float airLiftY = -0.35F * ascent + 0.20F * descent;

            model.body.pitch += j * airBodyPitch;
            model.body.pivotY += j * airLiftY;
            extraBodyY += j * airLiftY;

            model.head.pivotY += j * airLiftY;
            model.head.pitch += j * (-0.04F * ascent + 0.05F * descent);

            float jumpWaistZ = 12.0F * MathHelper.sin(j * airBodyPitch);
            float legOutRoll = 0.07F * ascent + 0.09F * midAir + 0.11F * descent;
            float stillLegStagger = (0.20F * ascent + 0.14F * midAir + 0.10F * descent) * stillJumpFactor;

            model.leftLeg.pivotZ += jumpWaistZ;
            model.rightLeg.pivotZ += jumpWaistZ;

            model.leftLeg.roll -= j * legOutRoll;
            model.rightLeg.roll += j * legOutRoll;

            model.leftLeg.pitch += j * (-leadSign * stillLegStagger);
            model.rightLeg.pitch += j * (leadSign * stillLegStagger);

            // Al saltar los brazos se abren suavemente hacia los lados (roll) sin levantarse al frente.
            float armSideRoll = 0.24F * ascent + 0.29F * midAir + 0.34F * descent + airFlutter;
            float subtleArmDragPitch = (0.06F * ascent - 0.04F * descent) * stillJumpFactor;

            if (rightFree) {
                model.rightArm.roll += j * armSideRoll;
                model.rightArm.pitch += j * subtleArmDragPitch;
            }
            if (leftFree) {
                model.leftArm.roll -= j * armSideRoll;
                model.leftArm.pitch += j * subtleArmDragPitch;
            }
        }

        if (c > 0.001F && access.pruebaNo1$getConsumeKind() != PlayerPoseRenderStateAccess.CONSUME_NONE) {
            applyConsumePose(model, state, access, s, c);
        }

        // Mantener ambos hombros bloqueados al giro e inclinación del torso.
        float shoulderCosDelta = (1.0F - MathHelper.cos(extraBodyYaw)) * 5.0F;
        model.rightArm.pivotX += shoulderCosDelta;
        model.leftArm.pivotX -= shoulderCosDelta;
        model.rightArm.pivotY += extraBodyY;
        model.leftArm.pivotY += extraBodyY;
        model.rightArm.pivotZ += extraBodyZ + MathHelper.sin(extraBodyYaw) * 5.0F;
        model.leftArm.pivotZ += extraBodyZ - MathHelper.sin(extraBodyYaw) * 5.0F;
    }

    private static void applyConsumePose(
            BipedEntityModel<?> model,
            PlayerEntityRenderState state,
            PlayerPoseRenderStateAccess access,
            float sneakWeight,
            float consumeBlend
    ) {
        Arm consumeArm = access.pruebaNo1$getConsumeArm();
        ModelPart armPart = (consumeArm == Arm.RIGHT) ? model.rightArm : model.leftArm;
        float armSign = (consumeArm == Arm.RIGHT) ? 1.0F : -1.0F;

        boolean swingingThisArm = state.handSwingProgress > 0.0F && state.preferredArm == consumeArm;
        float effectiveC = swingingThisArm
                ? consumeBlend * (1.0F - MathHelper.clamp(state.handSwingProgress * 3.0F, 0.0F, 1.0F))
                : consumeBlend;
        if (effectiveC <= 0.001F) {
            return;
        }

        float clampedHeadPitch = MathHelper.clamp(model.head.pitch, -1.05F, 1.05F);
        float clampedHeadYaw = MathHelper.clamp(model.head.yaw, -1.10F, 1.10F);
        float consumeTicks = access.pruebaNo1$getConsumeTicks();
        float walkAmp = MathHelper.clamp(state.limbAmplitudeMultiplier, 0.0F, 1.0F);
        int kind = access.pruebaNo1$getConsumeKind();

        if (kind == PlayerPoseRenderStateAccess.CONSUME_EAT) {
            float actionEnv = smoothstep(MathHelper.clamp((consumeTicks - 2.5F) / 3.0F, 0.0F, 1.0F));
            float chewWave = 0.5F - 0.5F * MathHelper.cos(consumeTicks * (MathHelper.PI / 2.0F));
            float sideNibble = MathHelper.sin(consumeTicks * (MathHelper.PI / 4.0F));
            float walkCarry = MathHelper.cos(state.limbFrequency * 0.6662F) * 0.04F * walkAmp;

            float targetPitch = clampedHeadPitch * 0.68F - 1.46F + 0.08F * sneakWeight
                    + actionEnv * (0.14F * chewWave) + walkCarry;
            float targetYaw = clampedHeadYaw * 0.55F - armSign * (0.48F + actionEnv * 0.05F * chewWave)
                    + actionEnv * 0.035F * sideNibble;
            float targetRoll = armSign * (-0.08F + actionEnv * 0.04F * chewWave);

            armPart.pitch = MathHelper.lerp(effectiveC, armPart.pitch, targetPitch);
            armPart.yaw = MathHelper.lerp(effectiveC, armPart.yaw, targetYaw);
            armPart.roll = MathHelper.lerp(effectiveC, armPart.roll, targetRoll);

            model.head.pitch += effectiveC * actionEnv * (0.055F * chewWave + 0.02F);
            model.head.roll += effectiveC * actionEnv * (0.022F * sideNibble);
        } else if (kind == PlayerPoseRenderStateAccess.CONSUME_DRINK) {
            float actionEnv = smoothstep(MathHelper.clamp((consumeTicks - 3.0F) / 3.5F, 0.0F, 1.0F));
            float pourProgress = smoothstep(MathHelper.clamp(access.pruebaNo1$getConsumeProgress() * 1.15F, 0.0F, 1.0F));
            float gulpWave = 0.5F - 0.5F * MathHelper.cos(consumeTicks * (MathHelper.PI / 4.0F));
            float walkCarry = MathHelper.cos(state.limbFrequency * 0.6662F) * 0.03F * walkAmp;

            float targetPitch = clampedHeadPitch * 0.72F - (1.52F + 0.20F * pourProgress)
                    + 0.08F * sneakWeight - actionEnv * (0.065F * gulpWave) + walkCarry;
            float targetYaw = clampedHeadYaw * 0.58F - armSign * (0.52F + 0.03F * pourProgress);
            float targetRoll = armSign * (0.06F + 0.08F * pourProgress + actionEnv * 0.025F * gulpWave);

            armPart.pitch = MathHelper.lerp(effectiveC, armPart.pitch, targetPitch);
            armPart.yaw = MathHelper.lerp(effectiveC, armPart.yaw, targetYaw);
            armPart.roll = MathHelper.lerp(effectiveC, armPart.roll, targetRoll);

            model.head.pitch += effectiveC * (-0.13F - 0.11F * pourProgress - actionEnv * 0.03F * gulpWave);
            model.head.roll += effectiveC * (-armSign * 0.025F * pourProgress);
        }
    }

    /**
     * Ajusta en tercera persona la orientación del alimento o botella en la mano del jugador
     * para acercarlo a la boca e inclinar la botella progresivamente al beber.
     */
    public static void applyThirdPersonHeldConsumeTransform(
            PlayerEntityRenderState state,
            Arm arm,
            MatrixStack matrices
    ) {
        if (!(state instanceof PlayerPoseRenderStateAccess access)) {
            return;
        }
        float c = access.pruebaNo1$getConsumeBlend();
        if (c <= 0.005F || access.pruebaNo1$getConsumeArm() != arm) {
            return;
        }
        int kind = access.pruebaNo1$getConsumeKind();
        if (kind == PlayerPoseRenderStateAccess.CONSUME_NONE) {
            return;
        }
        boolean swingingThisArm = state.handSwingProgress > 0.0F && state.preferredArm == arm;
        if (swingingThisArm) {
            c *= 1.0F - MathHelper.clamp(state.handSwingProgress * 3.0F, 0.0F, 1.0F);
        }
        if (c <= 0.005F) {
            return;
        }

        float armSign = (arm == Arm.RIGHT) ? 1.0F : -1.0F;
        float consumeTicks = access.pruebaNo1$getConsumeTicks();

        if (kind == PlayerPoseRenderStateAccess.CONSUME_EAT) {
            float chewWave = 0.5F - 0.5F * MathHelper.cos(consumeTicks * (MathHelper.PI / 2.0F));
            matrices.translate(armSign * -0.02F * c, 0.02F * c, 0.025F * c);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees((16.0F + 6.0F * chewWave) * c));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(armSign * 14.0F * c));
        } else if (kind == PlayerPoseRenderStateAccess.CONSUME_DRINK) {
            float pourProgress = smoothstep(MathHelper.clamp(access.pruebaNo1$getConsumeProgress() * 1.15F, 0.0F, 1.0F));
            float gulpWave = 0.5F - 0.5F * MathHelper.cos(consumeTicks * (MathHelper.PI / 4.0F));
            matrices.translate(armSign * -0.025F * c, (0.025F + 0.025F * pourProgress) * c, 0.03F * c);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees((24.0F + 26.0F * pourProgress + 5.0F * gulpWave) * c));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(armSign * (18.0F + 14.0F * pourProgress + 4.0F * gulpWave) * c));
        }
    }

    /**
     * Aplica en primera persona animaciones diferenciadas para comer y beber
     * con estilo Vanilla-Plus.
     */
    public static boolean applyFirstPersonConsumeTransform(
            MatrixStack matrices,
            float tickDelta,
            Arm arm,
            ItemStack stack,
            PlayerEntity player
    ) {
        if (stack == null || stack.isEmpty() || player == null) {
            return false;
        }
        UseAction action = stack.getUseAction();
        if (action != UseAction.EAT && action != UseAction.DRINK) {
            return false;
        }

        float maxTime = (float) Math.max(1, stack.getMaxUseTime(player));
        float remainingTicks = (float) player.getItemUseTimeLeft() - tickDelta + 1.0F;
        float elapsed = Math.max(0.0F, maxTime - remainingTicks);
        float armSign = (arm == Arm.RIGHT) ? 1.0F : -1.0F;

        if (action == UseAction.EAT) {
            float raise = easeOutCubic(MathHelper.clamp(elapsed / 4.2F, 0.0F, 1.0F));
            float actionEnv = smoothstep(MathHelper.clamp((elapsed - 2.8F) / 2.8F, 0.0F, 1.0F));
            float chewWave = 0.5F - 0.5F * MathHelper.cos(elapsed * (MathHelper.PI / 2.0F));
            float sideSway = MathHelper.sin(elapsed * (MathHelper.PI / 4.0F));

            matrices.translate(
                    raise * 0.60F * armSign + actionEnv * sideSway * 0.018F * armSign,
                    raise * -0.50F + actionEnv * chewWave * 0.085F,
                    raise * 0.02F - actionEnv * chewWave * 0.032F
            );
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(armSign * raise * 88.0F));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(raise * 10.0F + actionEnv * chewWave * 7.5F));
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(
                    armSign * (raise * 28.0F + actionEnv * chewWave * 4.5F) + actionEnv * sideSway * 2.5F
            ));
            return true;
        }

        float raise = easeOutCubic(MathHelper.clamp(elapsed / 5.0F, 0.0F, 1.0F));
        float actionEnv = smoothstep(MathHelper.clamp((elapsed - 3.2F) / 3.2F, 0.0F, 1.0F));
        float pourCurve = smoothstep(MathHelper.clamp((elapsed - 2.5F) / Math.max(8.0F, maxTime * 0.72F), 0.0F, 1.0F));
        float gulpWave = 0.5F - 0.5F * MathHelper.cos(elapsed * (MathHelper.PI / 4.0F));

        matrices.translate(
                raise * 0.62F * armSign,
                raise * -0.46F + pourCurve * 0.045F + actionEnv * gulpWave * 0.032F,
                raise * 0.02F - actionEnv * gulpWave * 0.015F
        );
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(armSign * raise * 88.0F));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(raise * 8.0F));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(armSign * raise * 28.0F));

        // Pivotamos alrededor del agarre de la mano para inclinar la botella suavemente hacia los labios.
        matrices.translate(armSign * 0.56F, -0.52F, -0.72F);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(armSign * (pourCurve * 26.0F + actionEnv * gulpWave * 5.5F)));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-(pourCurve * 12.0F + actionEnv * gulpWave * 2.5F)));
        matrices.translate(-armSign * 0.56F, 0.52F, 0.72F);
        return true;
    }

    private static float approachExp(float current, float target, float ratePerTick, float dt) {
        if (dt <= 0.0F) {
            return current;
        }
        float alpha = 1.0F - (float) Math.pow(1.0D - ratePerTick, dt);
        float next = MathHelper.lerp(MathHelper.clamp(alpha, 0.0F, 1.0F), current, target);
        return Math.abs(next - target) < 0.002F ? target : next;
    }

    private static float smoothstep(float x) {
        float t = MathHelper.clamp(x, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    private static float easeOutCubic(float x) {
        float t = MathHelper.clamp(x, 0.0F, 1.0F);
        float inv = 1.0F - t;
        return 1.0F - inv * inv * inv;
    }

    private static boolean isArmFreeForPose(BipedEntityModel.ArmPose pose, boolean isSwingingThisArm) {
        return !isSwingingThisArm
                && (pose == BipedEntityModel.ArmPose.EMPTY || pose == BipedEntityModel.ArmPose.ITEM);
    }

    private static boolean isAimingOrBlocking(BipedEntityRenderState state) {
        if (state.handSwingProgress > 0.01F) {
            return true;
        }
        return (state.rightArmPose != BipedEntityModel.ArmPose.EMPTY && state.rightArmPose != BipedEntityModel.ArmPose.ITEM)
                || (state.leftArmPose != BipedEntityModel.ArmPose.EMPTY && state.leftArmPose != BipedEntityModel.ArmPose.ITEM);
    }
}
