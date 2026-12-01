package pruebano1.modid.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import pruebano1.modid.world.AntiLonTerryDungeonManager;
import pruebano1.modid.world.LobbyTowerManager;

import java.util.List;
import java.util.Set;

/** Objeto personalizado del mod. */
public class CapsulaRetornoItem extends Item {

    public CapsulaRetornoItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        if (world instanceof ServerWorld sw && user instanceof ServerPlayerEntity player) {
            if (AntiLonTerryDungeonManager.shouldCollideWithBarrier(player)) {
                player.sendMessage(Text.literal("El campo de fuerza dimensional bloquea la Cápsula de Retorno.").formatted(Formatting.GOLD), true);
                return ActionResult.FAIL;
            }
            MinecraftServer server = sw.getServer();
            BlockPos spawnPos = player.getSpawnPointPosition();
            ServerWorld destWorld = server.getWorld(player.getSpawnPointDimension());
            boolean teleported = false;
            if (spawnPos != null && destWorld != null) {
                Vec3d safe = Vec3d.ofBottomCenter(spawnPos).add(0.0D, 0.2D, 0.0D);
                sw.spawnParticles(ParticleTypes.PORTAL, player.getX(), player.getBodyY(0.5D), player.getZ(), 24, 0.4D, 0.6D, 0.4D, 0.1D);
                player.teleport(destWorld, safe.x, safe.y, safe.z, Set.of(), player.getYaw(), player.getPitch(), false);
                destWorld.playSound(null, safe.x, safe.y, safe.z, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 0.9F, 1.15F);
                teleported = true;
            } else if (LobbyTowerManager.teleportToTop(player)) {
                teleported = true;
            }
            if (teleported) {
                player.getItemCooldownManager().set(stack, 3600);
                if (!player.isCreative()) {
                    stack.decrement(1);
                }
                player.sendMessage(Text.literal("Retorno completado a tu base segura").formatted(Formatting.AQUA), true);
            }
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.capsula_retorno.desc").formatted(Formatting.GRAY));
    }
}
