package pruebano1.modid.screen;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.collection.DefaultedList;
import pruebano1.modid.item.TerryBackpackItem;
import pruebano1.modid.item.TerryBackpackTier;

import java.util.ArrayList;
import java.util.List;

/**
 * ScreenHandler compartido para todas las variantes de Mochila Terry (5, 9, 14 o 18 ranuras).
 * Bloquea el movimiento o intercambio del propio slot donde está la mochila abierta para evitar duplicaciones.
 */
public class TerryBackpackScreenHandler extends ScreenHandler {

    private final PlayerInventory playerInventory;
    private final TerryBackpackTier tier;
    private final boolean offhand;
    private final int hotbarSlot;
    private final SimpleInventory backpackInventory;
    private boolean loading = true;

    public TerryBackpackScreenHandler(int syncId, PlayerInventory playerInventory, ModScreenHandlers.BackpackOpenData data) {
        super(ModScreenHandlers.TERRY_BACKPACK, syncId);
        this.playerInventory = playerInventory;
        this.tier = TerryBackpackTier.byOrdinal(data.tierOrdinal());
        this.offhand = data.offhand();
        this.hotbarSlot = data.hotbarSlot();
        this.backpackInventory = new SimpleInventory(this.tier.getSlotCount());

        loadFromLiveStack();
        this.loading = false;
        this.backpackInventory.addListener(this::onBackpackInventoryChanged);

        // Ranuras de la mochila
        int cols = this.tier.getColumns();
        int startX = this.tier.getStorageStartX();
        int startY = this.tier.getStorageStartY();
        for (int i = 0; i < this.tier.getSlotCount(); i++) {
            int row = i / cols;
            int col = i % cols;
            this.addSlot(new BackpackStorageSlot(this.backpackInventory, i, startX + col * 18, startY + row * 18));
        }

        // Inventario principal del jugador (3x9)
        int invX = this.tier.getPlayerInvX();
        int invY = this.tier.getPlayerInvY();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, invX + col * 18, invY + row * 18));
            }
        }

        // Barra rápida (Hotbar 1x9)
        int hotbarY = this.tier.getHotbarY();
        for (int col = 0; col < 9; col++) {
            boolean locked = !this.offhand && col == this.hotbarSlot;
            if (locked) {
                this.addSlot(new LockedBackpackHotbarSlot(playerInventory, col, invX + col * 18, hotbarY));
            } else {
                this.addSlot(new Slot(playerInventory, col, invX + col * 18, hotbarY));
            }
        }
    }

    public TerryBackpackTier getTier() {
        return this.tier;
    }

    private void loadFromLiveStack() {
        ItemStack live = getLiveBackpackStack();
        if (live.isEmpty()) {
            return;
        }
        DefaultedList<ItemStack> loaded = DefaultedList.ofSize(this.tier.getSlotCount(), ItemStack.EMPTY);
        ContainerComponent container = live.getOrDefault(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT);
        container.copyTo(loaded);
        for (int i = 0; i < this.tier.getSlotCount(); i++) {
            this.backpackInventory.setStack(i, loaded.get(i));
        }
    }

    private void onBackpackInventoryChanged(Inventory ignored) {
        if (!this.loading && !this.playerInventory.player.getWorld().isClient()) {
            saveToLiveStack();
        }
    }

    private void saveToLiveStack() {
        ItemStack live = getLiveBackpackStack();
        if (live.isEmpty()
                || !(live.getItem() instanceof TerryBackpackItem backpackItem)
                || backpackItem.getTier() != this.tier) {
            return;
        }
        List<ItemStack> stacks = new ArrayList<>(this.tier.getSlotCount());
        for (int i = 0; i < this.tier.getSlotCount(); i++) {
            stacks.add(this.backpackInventory.getStack(i).copy());
        }
        live.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(stacks));
    }

    private ItemStack getLiveBackpackStack() {
        if (this.offhand) {
            return this.playerInventory.offHand.get(0);
        }
        if (this.hotbarSlot >= 0 && this.hotbarSlot < 9) {
            return this.playerInventory.getStack(this.hotbarSlot);
        }
        return ItemStack.EMPTY;
    }

    public static boolean canStoreInBackpack(ItemStack stack) {
        if (stack.isEmpty()) {
            return true;
        }
        return !(stack.getItem() instanceof TerryBackpackItem) && stack.getItem().canBeNested();
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        ItemStack live = getLiveBackpackStack();
        return player.isAlive()
                && !live.isEmpty()
                && live.getItem() instanceof TerryBackpackItem backpackItem
                && backpackItem.getTier() == this.tier;
    }

    @Override
    public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
        if (actionType == SlotActionType.SWAP) {
            if ((this.offhand && button == 40) || (!this.offhand && button == this.hotbarSlot)) {
                return;
            }
        }
        if (!this.offhand && slotIndex >= 0 && slotIndex < this.slots.size()
                && this.slots.get(slotIndex) instanceof LockedBackpackHotbarSlot) {
            return;
        }
        super.onSlotClick(slotIndex, button, actionType, player);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slotIndex) {
        Slot slot = this.slots.get(slotIndex);
        if (slot == null || !slot.hasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack original = slot.getStack();
        ItemStack copy = original.copy();
        int storageCount = this.tier.getSlotCount();

        if (slotIndex < storageCount) {
            if (!this.insertItem(original, storageCount, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            if (!canStoreInBackpack(original) || !slot.canTakeItems(player)) {
                return ItemStack.EMPTY;
            }
            if (!this.insertItem(original, 0, storageCount, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (original.isEmpty()) {
            slot.setStack(ItemStack.EMPTY);
        } else {
            slot.markDirty();
        }
        return copy;
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        if (!player.getWorld().isClient()) {
            saveToLiveStack();
        }
    }

    private static final class BackpackStorageSlot extends Slot {
        BackpackStorageSlot(Inventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean canInsert(ItemStack stack) {
            return canStoreInBackpack(stack);
        }
    }

    private static final class LockedBackpackHotbarSlot extends Slot {
        LockedBackpackHotbarSlot(Inventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean canInsert(ItemStack stack) {
            return false;
        }

        @Override
        public boolean canTakeItems(PlayerEntity playerEntity) {
            return false;
        }
    }
}
