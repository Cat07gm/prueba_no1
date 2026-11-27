package pruebano1.modid.mixin;

import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import pruebano1.modid.client.PlayerPoseRenderStateAccess;
import pruebano1.modid.client.PocketSlotRenderStateAccess;

/**
 * Extiende {@link PlayerEntityRenderState} con los pesos de mezcla de postura
 * para agacharse, saltar y consumir (comer/beber), además del ítem en el Slot de Bolsillo,
 * sin alterar la API pública del render state vanilla.
 */
@Mixin(PlayerEntityRenderState.class)
public abstract class PlayerEntityRenderStatePoseMixin implements PlayerPoseRenderStateAccess, PocketSlotRenderStateAccess {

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
    public ItemStack pruebaNo1$getPocketRenderStack() {
        return this.pruebaNo1$pocketRenderStack;
    }

    @Override
    public void pruebaNo1$setPocketRenderStack(ItemStack stack) {
        this.pruebaNo1$pocketRenderStack = (stack == null || stack.isEmpty()) ? ItemStack.EMPTY : stack;
    }
}
