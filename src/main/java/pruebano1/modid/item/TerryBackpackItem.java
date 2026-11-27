package pruebano1.modid.item;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import pruebano1.modid.screen.ModScreenHandlers;
import pruebano1.modid.screen.TerryBackpackScreenHandler;

import java.util.List;

/**
 * Mochila portátil del mod: almacena ítems dentro de {@link DataComponentTypes#CONTAINER}
 * y abre un inventario al usarse con clic derecho desde la mano principal o secundaria.
 */
public class TerryBackpackItem extends Item {

    private final TerryBackpackTier tier;

    public TerryBackpackItem(TerryBackpackTier tier, Settings settings) {
        super(settings);
        this.tier = tier;
    }

    public TerryBackpackTier getTier() {
        return this.tier;
    }

    @Override
    public boolean canBeNested() {
        return false;
    }

    @Override
    public void onItemEntityDestroyed(ItemEntity entity) {
        ContainerComponent container = entity.getStack().get(DataComponentTypes.CONTAINER);
        if (container != null) {
            entity.getStack().set(DataComponentTypes.CONTAINER, ContainerComponent.DEFAULT);
            ItemUsage.spawnItemContents(entity, container.iterateNonEmptyCopy());
        }
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!world.isClient() && user instanceof ServerPlayerEntity serverPlayer) {
            boolean offhand = hand == Hand.OFF_HAND;
            int hotbarSlot = offhand ? -1 : user.getInventory().selectedSlot;

            world.playSound(
                    null,
                    user.getX(), user.getY(), user.getZ(),
                    SoundEvents.ITEM_ARMOR_EQUIP_LEATHER.value(),
                    SoundCategory.PLAYERS,
                    0.8F,
                    this.tier.isLonTerryStyled() ? 1.10F : 0.95F
            );
            if (this.tier.isLonTerryStyled()) {
                serverPlayer.playSoundToPlayer(
                        SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT,
                        SoundCategory.PLAYERS,
                        0.55F,
                        1.08F
                );
            }

            serverPlayer.openHandledScreen(new ExtendedScreenHandlerFactory<ModScreenHandlers.BackpackOpenData>() {
                @Override
                public ModScreenHandlers.BackpackOpenData getScreenOpeningData(ServerPlayerEntity player) {
                    return new ModScreenHandlers.BackpackOpenData(tier.ordinal(), offhand, hotbarSlot);
                }

                @Override
                public Text getDisplayName() {
                    return stack.getName();
                }

                @Override
                public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
                    return new TerryBackpackScreenHandler(
                            syncId,
                            playerInventory,
                            new ModScreenHandlers.BackpackOpenData(tier.ordinal(), offhand, hotbarSlot)
                    );
                }
            });
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        if (this.tier.isLonTerryStyled()) {
            tooltip.add(Text.translatable("tooltip.prueba_no1.terry_backpack.lon_edition")
                    .formatted(Formatting.GOLD, Formatting.ITALIC));
        }
        tooltip.add(Text.translatable("tooltip.prueba_no1.terry_backpack.capacity", this.tier.getSlotCount())
                .formatted(Formatting.GRAY));

        ContainerComponent container = stack.get(DataComponentTypes.CONTAINER);
        if (container == null) {
            return;
        }
        int totalNonEmpty = 0;
        int shown = 0;
        for (ItemStack stored : container.iterateNonEmpty()) {
            totalNonEmpty++;
            if (shown < 4) {
                shown++;
                tooltip.add(Text.literal(" - ")
                        .append(stored.getName().copy())
                        .append(Text.literal(" x" + stored.getCount()))
                        .formatted(Formatting.DARK_GRAY));
            }
        }
        if (totalNonEmpty > shown) {
            tooltip.add(Text.translatable("tooltip.prueba_no1.terry_backpack.more", totalNonEmpty - shown)
                    .formatted(Formatting.DARK_GRAY, Formatting.ITALIC));
        }
    }
}
