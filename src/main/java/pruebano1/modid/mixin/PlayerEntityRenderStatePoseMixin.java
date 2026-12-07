package pruebano1.modid.mixin;

import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import pruebano1.modid.client.ElectrifiedRenderStateAccess;
import pruebano1.modid.client.PlayerPoseRenderStateAccess;
import pruebano1.modid.client.PocketSlotRenderStateAccess;

@Mixin(PlayerEntityRenderState.class)
public abstract class PlayerEntityRenderStatePoseMixin implements PlayerPoseRenderStateAccess, PocketSlotRenderStateAccess, ElectrifiedRenderStateAccess {

    @Unique
    private ItemStack pruebaNo1$pocketRenderStack = ItemStack.EMPTY;

    @Unique
    private float pruebaNo1$sneakBlend;

    @Unique
    private float pruebaNo1$jumpBlend;

    @Unique
    private float pruebaNo1$verticalTilt;

    @Unique
    private float pruebaNo1$jumpLeadSign = 1.0F;

    @Unique
    private float pruebaNo1$consumeBlend;

    @Unique
    private int pruebaNo1$consumeKind = PlayerPoseRenderStateAccess.CONSUME_NONE;

    @Unique
    private Arm pruebaNo1$consumeArm = Arm.RIGHT;

    @Unique
    private float pruebaNo1$consumeTicks;

    @Unique
    private float pruebaNo1$consumeProgress;

    @Unique
    private float pruebaNo1$combatBlend;

    @Unique
    private float pruebaNo1$sprintBlend;

    @Unique
    private float pruebaNo1$idleBlend;

    @Unique
    private float pruebaNo1$idleTicks;

    @Unique
    private float pruebaNo1$freefallBlend;

    @Unique
    private float pruebaNo1$freefallTicks;

    @Unique
    private float pruebaNo1$landingBlend;

    @Unique
    private float pruebaNo1$landingProgress;

    @Unique
    private boolean pruebaNo1$electrified;

    @Unique
    private float pruebaNo1$electrifiedStrength;

    @Unique
    private int pruebaNo1$electrifiedSeed;

    @Unique
    private float pruebaNo1$electrifiedAnimTime;

    @Override
    public float pruebaNo1$getSneakBlend() {
        return this.pruebaNo1$sneakBlend;
    }

    @Override
    public void pruebaNo1$setSneakBlend(float value) {
        this.pruebaNo1$sneakBlend = value;
    }

    @Override
    public float pruebaNo1$getJumpBlend() {
        return this.pruebaNo1$jumpBlend;
    }

    @Override
    public void pruebaNo1$setJumpBlend(float value) {
        this.pruebaNo1$jumpBlend = value;
    }

    @Override
    public float pruebaNo1$getVerticalTilt() {
        return this.pruebaNo1$verticalTilt;
    }

    @Override
    public void pruebaNo1$setVerticalTilt(float value) {
        this.pruebaNo1$verticalTilt = value;
    }

    @Override
    public float pruebaNo1$getJumpLeadSign() {
        return this.pruebaNo1$jumpLeadSign;
    }

    @Override
    public void pruebaNo1$setJumpLeadSign(float value) {
        this.pruebaNo1$jumpLeadSign = value;
    }

    @Override
    public float pruebaNo1$getConsumeBlend() {
        return this.pruebaNo1$consumeBlend;
    }

    @Override
    public void pruebaNo1$setConsumeBlend(float value) {
        this.pruebaNo1$consumeBlend = value;
    }

    @Override
    public int pruebaNo1$getConsumeKind() {
        return this.pruebaNo1$consumeKind;
    }

    @Override
    public void pruebaNo1$setConsumeKind(int kind) {
        this.pruebaNo1$consumeKind = kind;
    }

    @Override
    public Arm pruebaNo1$getConsumeArm() {
        return this.pruebaNo1$consumeArm;
    }

    @Override
    public void pruebaNo1$setConsumeArm(Arm arm) {
        this.pruebaNo1$consumeArm = arm != null ? arm : Arm.RIGHT;
    }

    @Override
    public float pruebaNo1$getConsumeTicks() {
        return this.pruebaNo1$consumeTicks;
    }

    @Override
    public void pruebaNo1$setConsumeTicks(float ticks) {
        this.pruebaNo1$consumeTicks = ticks;
    }

    @Override
    public float pruebaNo1$getConsumeProgress() {
        return this.pruebaNo1$consumeProgress;
    }

    @Override
    public void pruebaNo1$setConsumeProgress(float progress) {
        this.pruebaNo1$consumeProgress = progress;
    }

    @Override
    public float pruebaNo1$getCombatBlend() {
        return this.pruebaNo1$combatBlend;
    }

    @Override
    public void pruebaNo1$setCombatBlend(float value) {
        this.pruebaNo1$combatBlend = value;
    }

    @Override
    public float pruebaNo1$getSprintBlend() {
        return this.pruebaNo1$sprintBlend;
    }

    @Override
    public void pruebaNo1$setSprintBlend(float value) {
        this.pruebaNo1$sprintBlend = value;
    }

    @Override
    public float pruebaNo1$getIdleBlend() {
        return this.pruebaNo1$idleBlend;
    }

    @Override
    public void pruebaNo1$setIdleBlend(float value) {
        this.pruebaNo1$idleBlend = value;
    }

    @Override
    public float pruebaNo1$getIdleTicks() {
        return this.pruebaNo1$idleTicks;
    }

    @Override
    public void pruebaNo1$setIdleTicks(float ticks) {
        this.pruebaNo1$idleTicks = ticks;
    }

    @Override
    public float pruebaNo1$getFreefallBlend() {
        return this.pruebaNo1$freefallBlend;
    }

    @Override
    public void pruebaNo1$setFreefallBlend(float value) {
        this.pruebaNo1$freefallBlend = value;
    }

    @Override
    public float pruebaNo1$getFreefallTicks() {
        return this.pruebaNo1$freefallTicks;
    }

    @Override
    public void pruebaNo1$setFreefallTicks(float ticks) {
        this.pruebaNo1$freefallTicks = ticks;
    }

    @Override
    public float pruebaNo1$getLandingBlend() {
        return this.pruebaNo1$landingBlend;
    }

    @Override
    public void pruebaNo1$setLandingBlend(float value) {
        this.pruebaNo1$landingBlend = value;
    }

    @Override
    public float pruebaNo1$getLandingProgress() {
        return this.pruebaNo1$landingProgress;
    }

    @Override
    public void pruebaNo1$setLandingProgress(float progress) {
        this.pruebaNo1$landingProgress = progress;
    }

    @Override
    public ItemStack pruebaNo1$getPocketRenderStack() {
        return this.pruebaNo1$pocketRenderStack;
    }

    @Override
    public void pruebaNo1$setPocketRenderStack(ItemStack stack) {
        this.pruebaNo1$pocketRenderStack = (stack == null || stack.isEmpty()) ? ItemStack.EMPTY : stack;
    }

    @Override
    public boolean pruebaNo1$isElectrified() {
        return this.pruebaNo1$electrified;
    }

    @Override
    public void pruebaNo1$setElectrified(boolean value) {
        this.pruebaNo1$electrified = value;
    }

    @Override
    public float pruebaNo1$getElectrifiedStrength() {
        return this.pruebaNo1$electrifiedStrength;
    }

    @Override
    public void pruebaNo1$setElectrifiedStrength(float value) {
        this.pruebaNo1$electrifiedStrength = value;
    }

    @Override
    public int pruebaNo1$getElectrifiedSeed() {
        return this.pruebaNo1$electrifiedSeed;
    }

    @Override
    public void pruebaNo1$setElectrifiedSeed(int value) {
        this.pruebaNo1$electrifiedSeed = value;
    }

    @Override
    public float pruebaNo1$getElectrifiedAnimTime() {
        return this.pruebaNo1$electrifiedAnimTime;
    }

    @Override
    public void pruebaNo1$setElectrifiedAnimTime(float value) {
        this.pruebaNo1$electrifiedAnimTime = value;
    }
}
