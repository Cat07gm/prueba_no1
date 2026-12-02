package pruebano1.modid.item;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

import java.util.List;

/** Botiquín táctico comestible: requiere comerse y solo cura vida instantánea sin subir comida. */
public class BotiquinTacticoItem extends Item {

    public static final float INSTANT_HEAL_AMOUNT = 10.0F; // 5 corazones instantáneos
    public static final int COOLDOWN_TICKS = 120;          // 6 segundos

    public BotiquinTacticoItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user.getItemCooldownManager().isCoolingDown(stack)) {
            return ActionResult.FAIL;
        }
        if (user.getHealth() >= user.getMaxHealth() && !user.isCreative()) {
            if (!world.isClient()) {
                user.sendMessage(Text.literal("Ya tienes toda la vida llena").formatted(Formatting.YELLOW), true);
            }
            return ActionResult.FAIL;
        }
        return super.use(world, user, hand);
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        ItemStack cooldownRef = stack.copyWithCount(1);
        ItemStack remaining = super.finishUsing(stack, world, user);
        if (!world.isClient() && world instanceof ServerWorld sw && user instanceof ServerPlayerEntity player) {
            player.heal(INSTANT_HEAL_AMOUNT);
            player.getItemCooldownManager().set(cooldownRef, COOLDOWN_TICKS);
            sw.spawnParticles(
                    ParticleTypes.HEART,
                    player.getX(), player.getBodyY(0.7D), player.getZ(),
                    8, 0.35D, 0.40D, 0.35D, 0.02D
            );
            sw.playSound(
                    null,
                    player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ENTITY_PLAYER_LEVELUP,
                    SoundCategory.PLAYERS,
                    0.55F,
                    1.55F
            );
            player.sendMessage(
                    Text.literal("Botiquín consumido: +5 corazones instantáneos").formatted(Formatting.GREEN),
                    true
            );
        }
        return remaining;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.botiquin_tactico.desc").formatted(Formatting.GRAY));
    }
}
