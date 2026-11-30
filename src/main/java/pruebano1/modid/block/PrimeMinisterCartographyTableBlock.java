package pruebano1.modid.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.CartographyTableScreenHandler;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import pruebano1.modid.ModBlocks;

/**
 * Mesa de trabajo "Cartografía del Primer Ministro".
 * Convierte a un Israelita en Primer Ministro (Netanyahu) y permite al jugador abrir la mesa de cartografía.
 */
public class PrimeMinisterCartographyTableBlock extends Block {

    public static final MapCodec<PrimeMinisterCartographyTableBlock> CODEC = createCodec(PrimeMinisterCartographyTableBlock::new);
    private static final Text TITLE = Text.translatable("container.prueba_no1.prime_minister_cartography");

    public PrimeMinisterCartographyTableBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient()) {
            player.openHandledScreen(state.createScreenHandlerFactory(world, pos));
            player.incrementStat(Stats.INTERACT_WITH_CARTOGRAPHY_TABLE);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    protected NamedScreenHandlerFactory createScreenHandlerFactory(BlockState state, World world, BlockPos pos) {
        return new SimpleNamedScreenHandlerFactory(
                (syncId, inventory, player) -> new CartographyTableScreenHandler(
                        syncId,
                        inventory,
                        ScreenHandlerContext.create(world, pos)
                ) {
                    @Override
                    public boolean canUse(PlayerEntity screenPlayer) {
                        return canUse(ScreenHandlerContext.create(world, pos), screenPlayer, ModBlocks.PRIME_MINISTER_CARTOGRAPHY_TABLE);
                    }
                },
                TITLE
        );
    }
}
