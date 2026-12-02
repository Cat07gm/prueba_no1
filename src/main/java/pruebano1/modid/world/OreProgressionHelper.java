package pruebano1.modid.world;

import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlocks;

/** Avisa al jugador cuando intenta minar una mena progresiva con un pico de etapa inferior. */
public final class OreProgressionHelper {

    private static boolean registered = false;

    private OreProgressionHelper() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        AttackBlockCallback.EVENT.register(OreProgressionHelper::onAttackBlock);
    }

    private static ActionResult onAttackBlock(
            PlayerEntity player,
            World world,
            Hand hand,
            BlockPos pos,
            Direction direction
    ) {
        if (world.isClient() || player.isCreative() || player.isSpectator()) {
            return ActionResult.PASS;
        }
        BlockState state = world.getBlockState(pos);
        String requiredPick = requiredPickaxeLabel(state.getBlock());
        if (requiredPick != null && !player.canHarvest(state) && player instanceof ServerPlayerEntity sp) {
            sp.sendMessage(
                    Text.literal("⛏ Necesitas " + requiredPick + " (o superior) para extraer este mineral.")
                            .formatted(Formatting.RED),
                    true
            );
        }
        return ActionResult.PASS;
    }

    @Nullable
    public static String requiredPickaxeLabel(Block block) {
        if (block == ModBlocks.SCARLET_ORE || block == ModBlocks.DEEPSLATE_SCARLET_ORE || block == ModBlocks.SCARLET_BLOCK) {
            return "Pico de Diamante";
        }
        if (block == ModBlocks.REFINED_SCARLET_BLOCK) {
            return "Pico de Escarlata Jotwils";
        }
        if (block == ModBlocks.JADE_VOLCANICO_ORE || block == ModBlocks.DEEPSLATE_JADE_VOLCANICO_ORE || block == ModBlocks.SALARIO_IMPERIAL_BLOCK) {
            return "Pico de Escarlata Refinada";
        }
        if (block == ModBlocks.ANORITA_ORE || block == ModBlocks.ANORITA_BLOCK) {
            return "Pico de Salario Imperial";
        }
        if (block == ModBlocks.ASTRALITA_ORE || block == ModBlocks.FULGURITE_BLOCK || block == ModBlocks.ASTRALITA_CROMICA_BLOCK) {
            return "Pico de Anorita";
        }
        return null;
    }
}
