package pruebano1.modid.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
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
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import pruebano1.modid.ModItem;
import pruebano1.modid.world.DungeonProgressionState;

import java.util.List;

/** Objeto personalizado del mod. */
public class CajaMisteriosaDrafteaItem extends Item {

    public CajaMisteriosaDrafteaItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        if (world instanceof ServerWorld sw && user instanceof ServerPlayerEntity player) {
            DungeonProgressionState state = DungeonProgressionState.get(sw.getServer());
            int stageIdx = 0;
            if (state != null) {
                for (DungeonProgressionState.DungeonStage st : DungeonProgressionState.DungeonStage.values()) {
                    if (state.isDungeonCompleted(st)) {
                        stageIdx++;
                    }
                }
            }
            Random r = sw.getRandom();
            ItemStack reward = rollStageReward(stageIdx, r);
            ItemStack bonus = r.nextFloat() < 0.45F
                    ? new ItemStack(ModItem.TONY_COIN, 4 + r.nextInt(5))
                    : new ItemStack(ModItem.REFRESCO_LATA, 2 + r.nextInt(3));
            if (!player.isCreative()) {
                stack.decrement(1);
            }
            giveOrDrop(player, reward);
            giveOrDrop(player, bonus);
            sw.spawnParticles(ParticleTypes.FIREWORK, player.getX(), player.getBodyY(0.8D), player.getZ(), 18, 0.4D, 0.4D, 0.4D, 0.08D);
            sw.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 0.75F, 1.2F);
            player.sendMessage(Text.literal("¡Caja Draftea abierta! Recibiste: ").formatted(Formatting.GOLD).append(reward.getName()), false);
        }
        return ActionResult.SUCCESS;
    }

    private static ItemStack rollStageReward(int completedDungeons, Random r) {
        int roll = r.nextInt(100);
        if (roll < 4) return new ItemStack(ModItem.BOTIQUIN_TACTICO, 1);
        if (roll < 7) return new ItemStack(ModItem.CAPSULA_RETORNO, 1);
        if (roll < 10) return new ItemStack(ModItem.GANCHO_IMPULSO, 1);
        if (roll < 24) return new ItemStack(ModItem.CAFE_ANDATTI, 2);
        if (roll < 38) return new ItemStack(ModItem.TACO_CARNE_ASADA, 2);
        if (roll < 52) return new ItemStack(ModItem.GOLDEN_HAMBURGUESA, 2);
        if (roll < 64) return new ItemStack(Items.GOLDEN_APPLE, 2);
        if (completedDungeons >= 5 && roll < 76) return new ItemStack(ModItem.ASTRALITA_CROMICA_INGOT, 2);
        if (completedDungeons >= 4 && roll < 84) return new ItemStack(ModItem.ANORITA_INGOT, 3);
        if (completedDungeons >= 3 && roll < 90) return new ItemStack(ModItem.SALARIO_IMPERIAL_INGOT, 3);
        if (completedDungeons >= 2 && roll < 95) return new ItemStack(ModItem.REFINED_SCARLET_INGOT, 4);
        if (roll >= 96) return new ItemStack(completedDungeons >= 2 ? ModItem.ISRATOTEM : ModItem.NAZITOTEM, 1);
        return new ItemStack(ModItem.SCARLET_INGOT, 6 + r.nextInt(5));
    }

    private static void giveOrDrop(ServerPlayerEntity player, ItemStack stack) {
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.caja_misteriosa_draftea.desc").formatted(Formatting.GRAY));
    }
}
