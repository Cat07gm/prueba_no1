package pruebano1.modid;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ProjectileItem;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Position;
import net.minecraft.world.World;
import pruebano1.modid.entity.FireBallProjectileEntity;

import java.util.List;

/**
 * Ítem "FireBall":
 * - Drop de Ghasts y Blazes, usado también para fabricar el Diamante de calor.
 * - Arrojadizo con clic derecho: inflige muy poco daño, produce una explosión mínima no destructiva
 *   y prende fuego al objetivo.
 */
public class FireBallItem extends Item implements ProjectileItem {

    public FireBallItem(Item.Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        world.playSound(
                null, user.getX(), user.getY(), user.getZ(),
                SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.PLAYERS,
                0.75F, 1.05F + (world.getRandom().nextFloat() * 0.2F)
        );
        world.playSound(
                null, user.getX(), user.getY(), user.getZ(),
                SoundEvents.ENTITY_BLAZE_SHOOT, SoundCategory.PLAYERS,
                0.45F, 1.25F + (world.getRandom().nextFloat() * 0.15F)
        );
        user.getItemCooldownManager().set(stack, 8);

        if (!world.isClient()) {
            FireBallProjectileEntity projectile = new FireBallProjectileEntity(
                    world, user, stack.copyWithCount(1)
            );
            projectile.setVelocity(user, user.getPitch(), user.getYaw(), 0.0F, 1.55F, 0.85F);
            world.spawnEntity(projectile);
        }

        user.incrementStat(Stats.USED.getOrCreateStat(this));
        if (!user.isInCreativeMode()) {
            stack.decrement(1);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public ProjectileEntity createEntity(World world, Position pos, ItemStack stack, Direction direction) {
        return new FireBallProjectileEntity(world, pos.getX(), pos.getY(), pos.getZ(), stack.copyWithCount(1));
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.fire_ball.desc").formatted(Formatting.GOLD));
    }
}
