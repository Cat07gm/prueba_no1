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
 * Pieza de armadura de Anorita (Etapa V — La Cisterna).
 * Al llevar las 4 piezas equipadas:
 * - Visión Clara Abisal: Visión Nocturna, Respiración Acuática e inmunidad a Ceguera, Oscuridad, Náusea y Veneno.
 * - Nado Ágil: Gracia del Delfín dentro del agua.
 * - Esquirlas Sónicas: los ataques detonarán esquirlas cristalinas alrededor del objetivo.
 * - Inmunidad Ígnea.
 */
public class AnoritaArmorItem extends ArmorItem {

    public AnoritaArmorItem(ArmorMaterial material, EquipmentType type, Settings settings) {
        super(material, type, settings);
    }

    public static boolean hasFullSet(LivingEntity entity) {
        return entity != null
                && entity.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItem.ANORITA_HELMET)
                && entity.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItem.ANORITA_CHESTPLATE)
                && entity.getEquippedStack(EquipmentSlot.LEGS).isOf(ModItem.ANORITA_LEGGINGS)
                && entity.getEquippedStack(EquipmentSlot.FEET).isOf(ModItem.ANORITA_BOOTS);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.empty());
        tooltip.add(Text.translatable("tooltip.prueba_no1.anorita.set_bonus_title")
                .formatted(Formatting.LIGHT_PURPLE));
        tooltip.add(Text.literal(" - ").formatted(Formatting.DARK_PURPLE)
                .append(Text.translatable("tooltip.prueba_no1.anorita.set_bonus_vision")
                        .formatted(Formatting.AQUA)));
        tooltip.add(Text.literal(" - ").formatted(Formatting.DARK_PURPLE)
                .append(Text.translatable("tooltip.prueba_no1.anorita.set_bonus_swim")
                        .formatted(Formatting.BLUE)));
        tooltip.add(Text.literal(" - ").formatted(Formatting.DARK_PURPLE)
                .append(Text.translatable("tooltip.prueba_no1.anorita.set_bonus_sonic")
                        .formatted(Formatting.LIGHT_PURPLE)));
    }
}
