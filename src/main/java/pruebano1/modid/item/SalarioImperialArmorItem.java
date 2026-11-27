package pruebano1.modid.item;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.equipment.ArmorMaterial;
import net.minecraft.item.equipment.EquipmentType;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pruebano1.modid.ModItem;

import java.util.List;

/**
 * Pieza de armadura de Salario Imperial (Etapa IV — Palacio Nacional).
 * Al llevar las 4 piezas equipadas:
 * - Inmunidad Ígnea (fuego y lava).
 * - Resguardo Presidencial: reduce un 35% el daño mágico y explosivo.
 * - Aguinaldo de Emergencia: al bajar de 35% HP libera pulso dorado con Absorción II + Resistencia (25 s cooldown).
 */
public class SalarioImperialArmorItem extends ArmorItem {

    public SalarioImperialArmorItem(ArmorMaterial material, EquipmentType type, Settings settings) {
        super(material, type, settings);
    }

    public static boolean hasFullSet(LivingEntity entity) {
        return entity != null
                && entity.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItem.SALARIO_IMPERIAL_HELMET)
                && entity.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItem.SALARIO_IMPERIAL_CHESTPLATE)
                && entity.getEquippedStack(EquipmentSlot.LEGS).isOf(ModItem.SALARIO_IMPERIAL_LEGGINGS)
                && entity.getEquippedStack(EquipmentSlot.FEET).isOf(ModItem.SALARIO_IMPERIAL_BOOTS);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.empty());
        tooltip.add(Text.translatable("tooltip.prueba_no1.salario_imperial.set_bonus_title")
                .formatted(Formatting.GREEN));
        tooltip.add(Text.literal(" - ").formatted(Formatting.DARK_GREEN)
                .append(Text.translatable("tooltip.prueba_no1.salario_imperial.set_bonus_blast")
                        .formatted(Formatting.AQUA)));
        tooltip.add(Text.literal(" - ").formatted(Formatting.DARK_GREEN)
                .append(Text.translatable("tooltip.prueba_no1.salario_imperial.set_bonus_pulse")
                        .formatted(Formatting.GREEN)));
        tooltip.add(Text.literal(" - ").formatted(Formatting.DARK_GREEN)
                .append(Text.translatable("tooltip.prueba_no1.salario_imperial.set_bonus_fire")
                        .formatted(Formatting.GRAY)));
    }
}
