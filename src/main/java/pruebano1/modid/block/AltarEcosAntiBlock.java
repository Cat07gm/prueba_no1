package pruebano1.modid.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import pruebano1.modid.world.StoryActInterludeManager;

/** Bloque o entidad de bloque personalizada. */
public class AltarEcosAntiBlock extends Block {

    public static final MapCodec<AltarEcosAntiBlock> CODEC = createCodec(AltarEcosAntiBlock::new);

    public AltarEcosAntiBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient() && world instanceof ServerWorld sw && player instanceof ServerPlayerEntity sp) {
            if (sp.getMainHandStack().isOf(pruebano1.modid.ModItem.FULGURITA_ELECTRICA)
                    || sp.getOffHandStack().isOf(pruebano1.modid.ModItem.FULGURITA_ELECTRICA)) {
                return pruebano1.modid.item.DungeonBowItem.tryTransmuteAtAntiAltar(sw, pos, sp);
            }
            return StoryActInterludeManager.handleAltarEcosAntiActivation(sw, pos, sp);
        }
        return ActionResult.SUCCESS;
    }
}
