package pruebano1.modid.mixin;

import net.minecraft.component.EnchantmentEffectComponentTypes;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.inventory.PlayerPocketSlotAccess;
import pruebano1.modid.inventory.PocketSlotInventory;

/** Mixin de integración con el motor base. */
@Mixin(PlayerEntity.class)
public abstract class PlayerPocketMixin extends LivingEntity implements PlayerPocketSlotAccess {

    @Unique
    private static final TrackedData<ItemStack> PRUEBA_NO1_POCKET_STACK = DataTracker.registerData(
            PlayerEntity.class,
            TrackedDataHandlerRegistry.ITEM_STACK
    );

    @Unique
    private PocketSlotInventory pruebaNo1$pocketInventory;

    @Unique
    private boolean pruebaNo1$updatingPocket = false;

    protected PlayerPocketMixin(EntityType<? extends LivingEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "initDataTracker", at = @At("TAIL"))
    private void pruebaNo1$initPocketTracker(DataTracker.Builder builder, CallbackInfo ci) {
        builder.add(PRUEBA_NO1_POCKET_STACK, ItemStack.EMPTY);
    }

    @Override
    public PocketSlotInventory pruebaNo1$getPocketInventory() {
        if (this.pruebaNo1$pocketInventory == null) {
            this.pruebaNo1$pocketInventory = new PocketSlotInventory();
            this.pruebaNo1$pocketInventory.addListener(inv -> {
                if (this.pruebaNo1$updatingPocket) {
                    return;
                }
                ItemStack current = inv.getStack(0);
                if (!this.getWorld().isClient()) {
                    this.dataTracker.set(PRUEBA_NO1_POCKET_STACK, current.isEmpty() ? ItemStack.EMPTY : current.copy());
                }
            });
        }
        return this.pruebaNo1$pocketInventory;
    }

    @Override
    public ItemStack pruebaNo1$getPocketStack() {
        if (this.getWorld().isClient()) {
            return this.dataTracker.get(PRUEBA_NO1_POCKET_STACK);
        }
        return this.pruebaNo1$getPocketInventory().getStack(0);
    }

    @Override
    public void pruebaNo1$setPocketStack(ItemStack stack) {
        ItemStack safe = (stack == null || stack.isEmpty()) ? ItemStack.EMPTY : stack.copy();
        this.pruebaNo1$updatingPocket = true;
        try {
            PocketSlotInventory inv = this.pruebaNo1$getPocketInventory();
            inv.setStack(0, safe);
            inv.markDirty();
            if (!this.getWorld().isClient()) {
                this.dataTracker.set(PRUEBA_NO1_POCKET_STACK, safe.isEmpty() ? ItemStack.EMPTY : safe.copy());
            }
        } finally {
            this.pruebaNo1$updatingPocket = false;
        }
    }

    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void pruebaNo1$writePocketNbt(NbtCompound nbt, CallbackInfo ci) {
        ItemStack pocket = this.pruebaNo1$getPocketInventory().getStack(0);
        if (!pocket.isEmpty()) {
            nbt.put("TerryPocketSlot", pocket.toNbt(this.getRegistryManager()));
        }
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void pruebaNo1$readPocketNbt(NbtCompound nbt, CallbackInfo ci) {
        if (nbt.contains("TerryPocketSlot", NbtElement.COMPOUND_TYPE)) {
            ItemStack loaded = ItemStack.fromNbtOrEmpty(this.getRegistryManager(), nbt.getCompound("TerryPocketSlot"));
            this.pruebaNo1$setPocketStack(loaded);
        } else {
            this.pruebaNo1$setPocketStack(ItemStack.EMPTY);
        }
    }

    @Inject(method = "dropInventory", at = @At("TAIL"))
    private void pruebaNo1$dropPocketInventory(ServerWorld world, CallbackInfo ci) {
        if (world.getGameRules().getBoolean(GameRules.KEEP_INVENTORY)) {
            return;
        }
        if ((Object) this instanceof net.minecraft.server.network.ServerPlayerEntity sp
                && pruebano1.modid.world.AllyProgressionManager.isSuppressingDropInventory(sp)) {
            return;
        }
        PocketSlotInventory inv = this.pruebaNo1$getPocketInventory();
        ItemStack pocket = inv.getStack(0);
        if (!pocket.isEmpty()) {
            if (!EnchantmentHelper.hasAnyEnchantmentsWith(pocket, EnchantmentEffectComponentTypes.PREVENT_EQUIPMENT_DROP)) {
                ((PlayerEntity) (Object) this).dropItem(pocket.copy(), true, false);
            }
            this.pruebaNo1$setPocketStack(ItemStack.EMPTY);
        }
    }
}
