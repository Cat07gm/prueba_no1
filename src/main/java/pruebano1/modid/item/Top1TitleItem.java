package pruebano1.modid.item;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/**
 * Título TOP 1 de Reynosa Tamaulipas:
 * - Se equipa en la cabeza y muestra el emblema "#1 Reynosa Tamaulipas" encima del jugador.
 * - Otorga la protección completa de un set de armadura de Escarlata (20 de armadura y 10 de dureza).
 * - Mantiene el hambre al máximo mientras está equipado.
 */
public class Top1TitleItem extends Item {

    public Top1TitleItem(Settings settings) {
        super(settings);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.top1_title.badge").formatted(Formatting.GOLD));
        tooltip.add(Text.translatable("tooltip.prueba_no1.top1_title.armor").formatted(Formatting.AQUA));
        tooltip.add(Text.translatable("tooltip.prueba_no1.top1_title.hunger").formatted(Formatting.GREEN));
        tooltip.add(Text.translatable("tooltip.prueba_no1.top1_title.lore").formatted(Formatting.GRAY));
    }
}
