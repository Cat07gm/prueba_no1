package pruebano1.modid.item;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

/**
 * Uno de los 6 Objetos Especiales que comparten el sello TOP 1 de Reynosa Tamaulipas.
 */
public class Top1SpecialObjectItem extends Item {

    private final String loreTranslationKey;

    public Top1SpecialObjectItem(String loreTranslationKey, Settings settings) {
        super(settings);
        this.loreTranslationKey = loreTranslationKey;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.top1_seal").formatted(Formatting.GOLD));
        if (this.loreTranslationKey != null && !this.loreTranslationKey.isEmpty()) {
            tooltip.add(Text.translatable(this.loreTranslationKey).formatted(Formatting.GRAY));
        }
    }
}
