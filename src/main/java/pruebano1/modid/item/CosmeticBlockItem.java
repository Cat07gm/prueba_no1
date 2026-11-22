package pruebano1.modid.item;

import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/**
 * Ítem de bloque puramente decorativo (ej. Micrófono de Podcast), sin estadísticas ni bonos de combate.
 */
public class CosmeticBlockItem extends BlockItem {

    public CosmeticBlockItem(Block block, Settings settings) {
        super(block, settings);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.cosmetic_no_stats").formatted(Formatting.GRAY));
    }
}
