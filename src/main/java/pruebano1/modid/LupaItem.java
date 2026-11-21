package pruebano1.modid;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.consume.UseAction;
import net.minecraft.particle.ParticleTypes;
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
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.LupaAnalysisHelper;
import pruebano1.modid.world.LupaAnalysisHelper.AnalysisTarget;

/**
 * Herramienta de investigación "Lupa": al mantener presionado clic derecho sobre un bloque,
 * entidad, estructura o ítem del mod durante 28 ticks, lo descubre y registra individualmente
 * en la Enciclopedia del jugador que lo analizó, sin importar la etapa actual.
 */
public class LupaItem extends Item {

    public static final int ANALYZE_DURATION_TICKS = 28;

    public LupaItem(Item.Settings settings) {
        super(settings);
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return ANALYZE_DURATION_TICKS;
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.SPYGLASS;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        user.setCurrentHand(hand);
        return ActionResult.CONSUME;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        PlayerEntity user = context.getPlayer();
        if (user != null) {
            user.setCurrentHand(context.getHand());
            return ActionResult.CONSUME;
        }
        return ActionResult.PASS;
    }

    @Override
    public ActionResult useOnEntity(ItemStack stack, PlayerEntity user, LivingEntity entity, Hand hand) {
        user.setCurrentHand(hand);
        return ActionResult.CONSUME;
    }

    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        int elapsed = getMaxUseTime(stack, user) - remainingUseTicks;
        if (!world.isClient()) {
            if (elapsed == 1) {
                world.playSound(
                        null, user.getX(), user.getY(), user.getZ(),
                        SoundEvents.ITEM_SPYGLASS_USE, SoundCategory.PLAYERS, 0.7F, 1.15F
                );
            } else if (elapsed == 14) {
                world.playSound(
                        null, user.getX(), user.getY(), user.getZ(),
                        SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.45F, 1.35F
                );
            }
            if (user instanceof ServerPlayerEntity serverPlayer && (elapsed == 6 || elapsed == 18)) {
                serverPlayer.sendMessage(
                        Text.literal("Analizando con la lupa...").formatted(Formatting.AQUA),
                        true
                );
            }
        }
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (!world.isClient() && world instanceof ServerWorld serverWorld && user instanceof ServerPlayerEntity player) {
            AnalysisTarget target = LupaAnalysisHelper.resolveTarget(serverWorld, player);
            player.getItemCooldownManager().set(stack, 15);

            if (target == null) {
                player.sendMessage(
                        Text.literal("No hay un elemento del códice bajo la lupa").formatted(Formatting.GRAY),
                        true
                );
                return stack;
            }

            Vec3d fxPos = target.effectPos();
            boolean newlyUnlocked = DungeonProgressionState.unlockEntryByLupa(
                    serverWorld.getServer(),
                    player,
                    target.entryId(),
                    target.displayName()
            );

            if (newlyUnlocked) {
                serverWorld.spawnParticles(
                        ParticleTypes.END_ROD,
                        fxPos.x, fxPos.y + 0.35D, fxPos.z,
                        14, 0.25D, 0.25D, 0.25D, 0.04D
                );
            } else {
                player.playSoundToPlayer(SoundEvents.ITEM_SPYGLASS_STOP_USING, SoundCategory.PLAYERS, 0.7F, 1.0F);
                player.sendMessage(
                        Text.literal("Ya registrado en tu Enciclopedia: " + target.displayName()).formatted(Formatting.GRAY),
                        true
                );
            }
        }
        return stack;
    }

    @Override
    public boolean onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (!world.isClient()) {
            world.playSound(
                    null, user.getX(), user.getY(), user.getZ(),
                    SoundEvents.ITEM_SPYGLASS_STOP_USING, SoundCategory.PLAYERS, 0.5F, 1.0F
            );
        }
        return false;
    }
}
