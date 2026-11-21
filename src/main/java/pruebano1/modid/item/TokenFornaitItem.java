package pruebano1.modid.item;

import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import pruebano1.modid.world.CasinoPrankManager;

/**
 * Token Fornait: objeto trampa del casino.
 * - Clic derecho normal: intenta cobrarlo y detona en confeti lanzando al usuario sin hacerle daño.
 * - Shift + Clic derecho: lo arroja al suelo armado para trolear al primer amigo que lo pise.
 */
public class TokenFornaitItem extends Item {

    public static final String ARMED_TAG = "prueba_no1_armed_fornait";

    public TokenFornaitItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        if (world instanceof ServerWorld serverWorld && user instanceof ServerPlayerEntity player) {
            player.getItemCooldownManager().set(stack, 30);
            if (player.isSneaking()) {
                ItemStack dropped = new ItemStack(this, 1);
                if (!player.isCreative()) {
                    stack.decrement(1);
                }
                Vec3d dir = player.getRotationVector().normalize();
                ItemEntity trap = new ItemEntity(
                        serverWorld,
                        player.getX() + dir.x * 0.7D,
                        player.getEyeY() - 0.3D,
                        player.getZ() + dir.z * 0.7D,
                        dropped
                );
                trap.setVelocity(dir.x * 0.42D, 0.2D, dir.z * 0.42D);
                trap.setPickupDelay(18);
                trap.addCommandTag(ARMED_TAG);
                serverWorld.spawnEntity(trap);
                serverWorld.playSound(
                        null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.7F, 1.35F
                );
                player.sendMessage(
                        Text.literal("Token Fornait arrojado como trampa en el suelo").formatted(Formatting.AQUA),
                        true
                );
            } else {
                if (!player.isCreative()) {
                    stack.decrement(1);
                }
                CasinoPrankManager.detonateTokenFornait(serverWorld, player, true);
            }
        }
        return ActionResult.SUCCESS;
    }
}
