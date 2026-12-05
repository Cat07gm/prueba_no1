package pruebano1.modid.mixin;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.CraftingResultInventory;
import net.minecraft.inventory.RecipeInputInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.ScreenHandlerSlotUpdateS2CPacket;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.screen.CraftingScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.world.AnoritaCraftLockHelper;

/** Bloquea recetas de crafteo de Anorita en mesa 3x3 e inventario 2x2 hasta terminar el Paso 29. */
@Mixin(CraftingScreenHandler.class)
public abstract class AnoritaCraftingLockMixin {

    @Inject(
            method = "updateResult",
            at = @At("TAIL")
    )
    private static void pruebano1$blockLockedAnoritaCrafting(
            ScreenHandler handler,
            ServerWorld world,
            PlayerEntity player,
            RecipeInputInventory craftingInventory,
            CraftingResultInventory resultInventory,
            @Nullable RecipeEntry<CraftingRecipe> recipe,
            CallbackInfo ci
    ) {
        ItemStack out = resultInventory.getStack(0);
        if (player instanceof ServerPlayerEntity serverPlayer
                && AnoritaCraftLockHelper.shouldBlockAnoritaCrafting(world.getServer(), serverPlayer, out)) {
            resultInventory.setLastRecipe(null);
            resultInventory.setStack(0, ItemStack.EMPTY);
            handler.setPreviousTrackedSlot(0, ItemStack.EMPTY);
            serverPlayer.networkHandler.sendPacket(
                    new ScreenHandlerSlotUpdateS2CPacket(handler.syncId, handler.nextRevision(), 0, ItemStack.EMPTY)
            );
            AnoritaCraftLockHelper.notifyLockedAttempt(serverPlayer);
        }
    }
}
