package pruebano1.modid.item;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.consume.UseAction;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import pruebano1.modid.world.CasinoPrankManager;

/**
 * Shot de Yakult vendido en el bar del Casino Draftea: al beberlo aplica un efecto temporal aleatorio
 * entre tamaño bolsillo, tamaño rotoplas o mareo visual.
 */
public class ShotDeYakultItem extends Item {

    public ShotDeYakultItem(Settings settings) {
        super(settings);
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.DRINK;
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return 26;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        user.setCurrentHand(hand);
        return ActionResult.CONSUME;
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (!world.isClient() && world instanceof ServerWorld serverWorld && user instanceof ServerPlayerEntity player) {
            CasinoPrankManager.applyYakultPrank(serverWorld, player);
            player.getItemCooldownManager().set(stack, 40);
            if (!player.isCreative()) {
                stack.decrement(1);
            }
        }
        return stack;
    }
}
