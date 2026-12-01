package pruebano1.modid.item;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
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

/** Objeto personalizado del mod. */
public class BotiquinTacticoItem extends Item {

    public BotiquinTacticoItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        if (world instanceof ServerWorld sw && user instanceof ServerPlayerEntity player) {
            player.heal(10.0F);
            player.removeStatusEffect(StatusEffects.WITHER);
            player.removeStatusEffect(StatusEffects.POISON);
            player.removeStatusEffect(StatusEffects.SLOWNESS);
            player.removeStatusEffect(StatusEffects.WEAKNESS);
            player.removeStatusEffect(StatusEffects.MINING_FATIGUE);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 100, 0, false, true, true));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 140, 0, false, true, true));
            player.getItemCooldownManager().set(stack, 240);
            if (!player.isCreative()) {
                stack.decrement(1);
            }
            sw.spawnParticles(ParticleTypes.HEART, player.getX(), player.getBodyY(0.7D), player.getZ(), 8, 0.35D, 0.4D, 0.35D, 0.02D);
            sw.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_HONEY_BOTTLE_DRINK.value(), SoundCategory.PLAYERS, 0.9F, 1.25F);
            player.sendMessage(Text.literal("Botiquín aplicado: +5 corazones y efectos negativos limpiados").formatted(Formatting.GREEN), true);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.botiquin_tactico.desc").formatted(Formatting.GRAY));
    }
}
