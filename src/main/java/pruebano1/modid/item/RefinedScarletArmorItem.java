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
 * Pieza de armadura de Escarlata Refinada.
 * Al llevar las 4 piezas equipadas activa el Bonus de Set Completo:
 * - Púas de Escarlata Refinada (devuelve daño de espinas al atacante).
 * - Inmunidad Ígnea (protección total contra fuego y lava).
 */
public class RefinedScarletArmorItem extends ArmorItem {

    public RefinedScarletArmorItem(ArmorMaterial material, EquipmentType type, Settings settings) {
        super(material, type, settings);
    }

    public static boolean hasFullSet(LivingEntity entity) {
        return entity != null
                && entity.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItem.REFINED_SCARLET_HELMET)
                && entity.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItem.REFINED_SCARLET_CHESTPLATE)
                && entity.getEquippedStack(EquipmentSlot.LEGS).isOf(ModItem.REFINED_SCARLET_LEGGINGS)
                && entity.getEquippedStack(EquipmentSlot.FEET).isOf(ModItem.REFINED_SCARLET_BOOTS);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.empty());
        tooltip.add(Text.translatable("tooltip.prueba_no1.refined_scarlet.set_bonus_title")
                .formatted(Formatting.GOLD, Formatting.BOLD));
        tooltip.add(Text.literal(" • ").formatted(Formatting.DARK_RED)
                .append(Text.translatable("tooltip.prueba_no1.refined_scarlet.set_bonus_thorns")
                        .formatted(Formatting.RED)));
        tooltip.add(Text.literal(" • ").formatted(Formatting.DARK_RED)
                .append(Text.translatable("tooltip.prueba_no1.refined_scarlet.set_bonus_fire")
                        .formatted(Formatting.GRAY)));
    }
}
