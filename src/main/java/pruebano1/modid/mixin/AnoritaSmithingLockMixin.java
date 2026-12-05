package pruebano1.modid.mixin;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ForgingScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.SmithingScreenHandler;
import net.minecraft.screen.slot.ForgingSlotsManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.world.AnoritaCraftLockHelper;

/** Bloquea mejoras de herrería a Anorita hasta terminar el Paso 29. */
@Mixin(SmithingScreenHandler.class)
public abstract class AnoritaSmithingLockMixin extends ForgingScreenHandler {

    @Shadow
    @Final
    private World world;

    protected AnoritaSmithingLockMixin(
            @Nullable ScreenHandlerType<?> type,
            int syncId,
            PlayerInventory playerInventory,
            ScreenHandlerContext context,
            ForgingSlotsManager forgingSlotsManager
    ) {
        super(type, syncId, playerInventory, context, forgingSlotsManager);
    }

    @Inject(method = "updateResult", at = @At("TAIL"))
    private void pruebano1$blockLockedAnoritaSmithing(CallbackInfo ci) {
        if (this.world instanceof ServerWorld serverWorld) {
            ItemStack out = this.output.getStack(0);
            ServerPlayerEntity serverPlayer = this.player instanceof ServerPlayerEntity sp ? sp : null;
            if (AnoritaCraftLockHelper.shouldBlockAnoritaCrafting(serverWorld.getServer(), serverPlayer, out)) {
                this.output.setLastRecipe(null);
                this.output.setStack(0, ItemStack.EMPTY);
                AnoritaCraftLockHelper.notifyLockedAttempt(serverPlayer);
            }
        }
    }
}
