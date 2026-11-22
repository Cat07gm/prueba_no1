package pruebano1.modid.item;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/**
 * Prenda o accesorio puramente decorativo: se puede equipar sin otorgar armadura, desgaste ni efectos extra.
 */
public class CosmeticWearableItem extends Item {

    public CosmeticWearableItem(Settings settings) {
        super(settings);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.cosmetic_no_stats").formatted(Formatting.GRAY));
    }
}
