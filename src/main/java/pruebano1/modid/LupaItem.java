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
        if (!world.isClient() && world instanceof ServerWorld serverWorld) {
            if (elapsed == 1) {
                world.playSound(
                        null, user.getX(), user.getY(), user.getZ(),
                        SoundEvents.ITEM_SPYGLASS_USE, SoundCategory.PLAYERS, 0.7F, 1.15F
                );
            } else if (elapsed == 8) {
                world.playSound(
                        null, user.getX(), user.getY(), user.getZ(),
                        SoundEvents.BLOCK_AMETHYST_CLUSTER_HIT, SoundCategory.PLAYERS, 0.40F, 1.10F
                );
            } else if (elapsed == 16) {
                world.playSound(
                        null, user.getX(), user.getY(), user.getZ(),
                        SoundEvents.BLOCK_AMETHYST_CLUSTER_HIT, SoundCategory.PLAYERS, 0.45F, 1.35F
                );
            } else if (elapsed == 23) {
                world.playSound(
                        null, user.getX(), user.getY(), user.getZ(),
                        SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.55F, 1.55F
                );
            }
            if (user instanceof ServerPlayerEntity serverPlayer) {
                if (elapsed == 6 || elapsed == 18) {
                    serverPlayer.sendMessage(
                            Text.literal("Analizando con la lupa...").formatted(Formatting.AQUA),
                            true
                    );
                }
                if (elapsed > 0 && (elapsed % 4) == 0) {
                    AnalysisTarget preview = LupaAnalysisHelper.resolveTarget(serverWorld, serverPlayer);
                    if (preview != null) {
                        Vec3d fxPos = preview.effectPos();
                        double tx = fxPos.x;
                        double ty = fxPos.y + 0.35D;
                        double tz = fxPos.z;
                        double angle = elapsed * 0.45D;
                        for (int i = 0; i < 4; i++) {
                            double a = angle + i * (Math.PI * 0.5D);
                            serverWorld.spawnParticles(
                                    ParticleTypes.ENCHANT,
                                    tx + Math.cos(a) * 0.42D,
                                    ty,
                                    tz + Math.sin(a) * 0.42D,
                                    1, 0.0D, 0.04D, 0.0D, 0.02D
                            );
                        }
                        serverWorld.spawnParticles(
                                ParticleTypes.ELECTRIC_SPARK,
                                tx, ty, tz,
                                2, 0.14D, 0.14D, 0.14D, 0.02D
                        );
                    }
                }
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
                        16, 0.28D, 0.28D, 0.28D, 0.05D
                );
                serverWorld.spawnParticles(
                        ParticleTypes.WAX_ON,
                        fxPos.x, fxPos.y + 0.40D, fxPos.z,
                        12, 0.32D, 0.32D, 0.32D, 0.04D
                );
                serverWorld.spawnParticles(
                        ParticleTypes.ENCHANT,
                        fxPos.x, fxPos.y + 0.40D, fxPos.z,
                        10, 0.30D, 0.30D, 0.30D, 0.08D
                );
                serverWorld.playSound(
                        null, fxPos.x, fxPos.y + 0.4D, fxPos.z,
                        SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.85F, 1.45F
                );
                player.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.70F, 1.25F);
                player.playSoundToPlayer(SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.PLAYERS, 0.55F, 1.35F);
            } else {
                serverWorld.spawnParticles(
                        ParticleTypes.END_ROD,
                        fxPos.x, fxPos.y + 0.35D, fxPos.z,
                        6, 0.18D, 0.18D, 0.18D, 0.02D
                );
                player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.PLAYERS, 0.55F, 1.30F);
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
