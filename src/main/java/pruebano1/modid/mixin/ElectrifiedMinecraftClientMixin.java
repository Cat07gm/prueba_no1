package pruebano1.modid.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.client.ElectrificationClientState;

/** Bloquea ataques, uso de ítems, picado, cambio de slot, soltar objetos y apertura de inventario durante la electrificación. */
@Mixin(MinecraftClient.class)
public abstract class ElectrifiedMinecraftClientMixin {

    @Shadow
    @Final
    public GameOptions options;

    @Shadow
    @Nullable
    public ClientPlayerEntity player;

    @Shadow
    @Nullable
    public ClientPlayerInteractionManager interactionManager;

    @Shadow
    @Nullable
    public Screen currentScreen;

    @Inject(method = "handleInputEvents", at = @At("HEAD"))
    private void lockActionInputsWhileElectrified(CallbackInfo ci) {
        if (!ElectrificationClientState.isLocalPlayerElectrified() || this.player == null) {
            return;
        }
        if (this.options != null) {
            for (KeyBinding key : this.options.hotbarKeys) {
                drainKey(key);
            }
            drainKey(this.options.swapHandsKey);
            drainKey(this.options.dropKey);
            drainKey(this.options.pickItemKey);
            drainKey(this.options.attackKey);
            drainKey(this.options.useKey);
            drainKey(this.options.inventoryKey);
        }
        int locked = ElectrificationClientState.getLockedSlot(this.player);
        if (this.player.getInventory().selectedSlot != locked) {
            this.player.getInventory().selectedSlot = locked;
        }
        this.player.stopUsingItem();
        if (this.currentScreen instanceof HandledScreen<?>) {
            this.player.closeHandledScreen();
        }
    }

    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void cancelAttackWhileElectrified(CallbackInfoReturnable<Boolean> cir) {
        if (ElectrificationClientState.isLocalPlayerElectrified()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "doItemUse", at = @At("HEAD"), cancellable = true)
    private void cancelItemUseWhileElectrified(CallbackInfo ci) {
        if (ElectrificationClientState.isLocalPlayerElectrified()) {
            ci.cancel();
        }
    }

    @Inject(method = "doItemPick", at = @At("HEAD"), cancellable = true)
    private void cancelItemPickWhileElectrified(CallbackInfo ci) {
        if (ElectrificationClientState.isLocalPlayerElectrified()) {
            ci.cancel();
        }
    }

    @Inject(method = "handleBlockBreaking", at = @At("HEAD"), cancellable = true)
    private void cancelBlockBreakingWhileElectrified(boolean breaking, CallbackInfo ci) {
        if (ElectrificationClientState.isLocalPlayerElectrified()) {
            if (this.interactionManager != null) {
                this.interactionManager.cancelBlockBreaking();
            }
            ci.cancel();
        }
    }

    @Unique
    private static void drainKey(@Nullable KeyBinding key) {
        if (key == null) {
            return;
        }
        while (key.wasPressed()) {
            // Descarta pulsaciones en cola
        }
        key.setPressed(false);
    }
}
