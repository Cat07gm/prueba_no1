package pruebano1.modid.item;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import pruebano1.modid.entity.BossScalingHelper;
import pruebano1.modid.world.CasinoPrankManager;
import pruebano1.modid.world.DownedStateManager;

/**
 * Anexador: al hacer clic derecho sobre otro jugador fuera de peleas de jefe lo inmoviliza
 * durante 6 segundos mostrándole el aviso en pantalla "Anexado".
 */
public class AnexadorItem extends Item {

    public AnexadorItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnEntity(ItemStack stack, PlayerEntity user, LivingEntity entity, Hand hand) {
        if (!(entity instanceof PlayerEntity targetPlayer) || !targetPlayer.isAlive()) {
            return ActionResult.PASS;
        }
        if (user.getItemCooldownManager().isCoolingDown(stack)) {
            return ActionResult.FAIL;
        }
        if (user.getWorld().isClient()) {
            return ActionResult.SUCCESS;
        }
        if (user instanceof ServerPlayerEntity initiator
                && targetPlayer instanceof ServerPlayerEntity target
                && user.getWorld() instanceof ServerWorld serverWorld) {
            if (target.isSpectator() || DownedStateManager.isDowned(target)) {
                initiator.sendMessage(Text.literal("No puedes anexar a alguien en ese estado").formatted(Formatting.GRAY), true);
                return ActionResult.FAIL;
            }
            if (BossScalingHelper.isNearActiveBoss(serverWorld, initiator, 64.0D)
                    || BossScalingHelper.isNearActiveBoss(serverWorld, target, 64.0D)) {
                initiator.sendMessage(
                        Text.literal("El anexo suspende operativos mientras hay un jefe activo").formatted(Formatting.RED),
                        true
                );
                return ActionResult.FAIL;
            }

            user.getItemCooldownManager().set(stack, 600); // 30s de cooldown
            if (!initiator.isCreative()) {
                stack.decrement(1);
            }
            CasinoPrankManager.applyAnexado(serverWorld, initiator, target);
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }
}
