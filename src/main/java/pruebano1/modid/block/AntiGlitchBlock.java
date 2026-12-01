package pruebano1.modid.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;

/** Bloque o entidad de bloque personalizada. */
public class AntiGlitchBlock extends Block {

    public static final BooleanProperty TRANSIENT_WAVE = BooleanProperty.of("transient_wave");

    public AntiGlitchBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(TRANSIENT_WAVE, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(TRANSIENT_WAVE);
    }

    public static int luminanceForState(BlockState state) {
        return state.get(TRANSIENT_WAVE) ? 0 : 12;
    }
}
