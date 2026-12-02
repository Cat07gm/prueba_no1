package pruebano1.modid.item;

import net.minecraft.entity.LivingEntity;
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
import pruebano1.modid.ModItem;
import pruebano1.modid.entity.BienestarCardProjectileEntity;

import java.util.List;

/** Objeto personalizado del mod. */
public class BienestarCardItem extends Item implements ProjectileItem {

    public BienestarCardItem(Item.Settings settings) {
        super(settings);
    }

    public static boolean isBowAmmo(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof BienestarCardItem;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        float pitchOffset = (world.getRandom().nextFloat() - 0.5F) * 0.14F;
        world.playSound(
                null,
                user.getX(),
                user.getY(),
                user.getZ(),
                SoundEvents.ENTITY_SNOWBALL_THROW,
                SoundCategory.PLAYERS,
                0.85F,
                1.20F + pitchOffset
        );
        user.getItemCooldownManager().set(stack, 7);

        if (!world.isClient()) {
            BienestarCardProjectileEntity projectile = new BienestarCardProjectileEntity(
                    world, user, stack.copyWithCount(1), 14.0F
            );
            projectile.setVelocity(user, user.getPitch(), user.getYaw(), 0.0F, 1.85F, 0.5F);
            world.spawnEntity(projectile);
        }

        user.incrementStat(Stats.USED.getOrCreateStat(this));
        if (!user.isInCreativeMode()) {
            stack.decrement(1);
        }
        return ActionResult.SUCCESS;
    }

    public ProjectileEntity createBowProjectile(World world, LivingEntity shooter, ItemStack ammoStack, boolean critical) {
        return createBowProjectile(world, shooter, ItemStack.EMPTY, ammoStack, critical);
    }

    public ProjectileEntity createBowProjectile(
            World world,
            LivingEntity shooter,
            ItemStack weaponStack,
            ItemStack ammoStack,
            boolean critical
    ) {
        float multiplier = (weaponStack != null && (weaponStack.isOf(ModItem.SALARIO_IMPERIAL_BOW) || weaponStack.isOf(ModItem.ASTRALITA_ANTI_BOW)))
                ? 1.35F
                : 1.0F;
        return new BienestarCardProjectileEntity(
                world,
                shooter,
                ammoStack.copyWithCount(1),
                (critical ? 18.5F : 14.5F) * multiplier
        );
    }

    @Override
    public ProjectileEntity createEntity(World world, Position pos, ItemStack stack, Direction direction) {
        return new BienestarCardProjectileEntity(world, pos.getX(), pos.getY(), pos.getZ(), stack.copyWithCount(1));
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.bienestar_card.desc").formatted(Formatting.GOLD));
    }
}
