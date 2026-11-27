package pruebano1.modid.mixin;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.AbstractCraftingScreenHandler;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.inventory.PlayerPocketSlotAccess;
import pruebano1.modid.inventory.PocketSlotInventory;

/**
 * Agrega la ranura adicional de Bolsillo directamente arriba de la ranura del escudo (x=77, y=44)
 * en {@link PlayerScreenHandler} con silueta guía de LonTotem.
 */
@Mixin(PlayerScreenHandler.class)
public abstract class PlayerScreenHandlerPocketMixin extends AbstractCraftingScreenHandler {

    private static final Identifier LONTOTEM_OUTLINE_SPRITE =
            Identifier.of(Prueba_no1.MOD_ID, "container/slot/lontotem_outline");

    protected PlayerScreenHandlerPocketMixin(ScreenHandlerType<?> type, int syncId, int width, int height) {
        super(type, syncId, width, height);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void pruebaNo1$addPocketSlot(PlayerInventory inventory, boolean onServer, PlayerEntity owner, CallbackInfo ci) {
        if (!(owner instanceof PlayerPocketSlotAccess pocketAccess)) {
            return;
        }
        PocketSlotInventory pocketInv = pocketAccess.pruebaNo1$getPocketInventory();
        this.addSlot(new Slot(pocketInv, 0, 77, 44) {
            @Override
            public Identifier getBackgroundSprite() {
                return LONTOTEM_OUTLINE_SPRITE;
            }
        });
    }

    @Inject(method = "quickMove", at = @At("HEAD"), cancellable = true)
    private void pruebaNo1$quickMovePocketSlot(PlayerEntity player, int slotIndex, CallbackInfoReturnable<ItemStack> cir) {
        int pocketSlotIndex = -1;
        for (int i = 0; i < this.slots.size(); i++) {
            if (this.slots.get(i).inventory instanceof PocketSlotInventory) {
                pocketSlotIndex = i;
                break;
            }
        }
        if (pocketSlotIndex < 0 || slotIndex < 0 || slotIndex >= this.slots.size()) {
            return;
        }

        if (slotIndex == pocketSlotIndex) {
            Slot pocketSlot = this.slots.get(pocketSlotIndex);
            if (!pocketSlot.hasStack()) {
                cir.setReturnValue(ItemStack.EMPTY);
                return;
            }
            ItemStack original = pocketSlot.getStack();
            ItemStack copy = original.copy();
            if (!this.insertItem(original, 9, 45, false)) {
                cir.setReturnValue(ItemStack.EMPTY);
                return;
            }
            if (original.isEmpty()) {
                pocketSlot.setStack(ItemStack.EMPTY);
            } else {
                pocketSlot.markDirty();
            }
            if (original.getCount() == copy.getCount()) {
                cir.setReturnValue(ItemStack.EMPTY);
                return;
            }
            pocketSlot.onTakeItem(player, original);
            cir.setReturnValue(copy);
            return;
        }

        if (slotIndex >= 9 && slotIndex < 45) {
            Slot clickedSlot = this.slots.get(slotIndex);
            if (clickedSlot.hasStack()) {
                ItemStack original = clickedSlot.getStack();
                Slot pocketSlot = this.slots.get(pocketSlotIndex);
                if (original.contains(DataComponentTypes.DEATH_PROTECTION) && !pocketSlot.hasStack()) {
                    ItemStack copy = original.copy();
                    if (this.insertItem(original, pocketSlotIndex, pocketSlotIndex + 1, false)) {
                        if (original.isEmpty()) {
                            clickedSlot.setStack(ItemStack.EMPTY);
                        } else {
                            clickedSlot.markDirty();
                        }
                        if (original.getCount() != copy.getCount()) {
                            clickedSlot.onTakeItem(player, original);
                            cir.setReturnValue(copy);
                            return;
                        }
                    }
                }
            }
        }
    }
}
