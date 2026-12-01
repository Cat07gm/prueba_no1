package pruebano1.modid.item;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/** Objeto personalizado del mod. */
public class TeclatotemItem extends Item {

    public TeclatotemItem(Settings settings) {
        super(settings);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.teclatotem.line1").formatted(Formatting.GOLD));
        tooltip.add(Text.translatable("tooltip.prueba_no1.teclatotem.line2").formatted(Formatting.LIGHT_PURPLE));
    }
}
