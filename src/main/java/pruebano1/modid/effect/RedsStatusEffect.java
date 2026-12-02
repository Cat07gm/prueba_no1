package pruebano1.modid.effect;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;

/** Efecto benéfico de la Noche reds que repara herramientas en mano y armadura equipada. */
public class RedsStatusEffect extends StatusEffect {

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    public RedsStatusEffect() {
        super(StatusEffectCategory.BENEFICIAL, 0xE11D48);
    }

    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        int interval = Math.max(10, 40 >> Math.min(2, Math.max(0, amplifier)));
        return duration % interval == 0;
    }

    @Override
    public boolean applyUpdateEffect(ServerWorld world, LivingEntity entity, int amplifier) {
        if (entity == null || !entity.isAlive()) {
            return false;
        }
        int repairAmount = 1 + Math.max(0, amplifier);
        repairIfDamaged(entity.getMainHandStack(), repairAmount);
        repairIfDamaged(entity.getOffHandStack(), repairAmount);
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            repairIfDamaged(entity.getEquippedStack(slot), repairAmount);
        }
        return true;
    }

    private static void repairIfDamaged(ItemStack stack, int amount) {
        if (stack != null && !stack.isEmpty() && stack.isDamageable() && stack.isDamaged()) {
            stack.setDamage(Math.max(0, stack.getDamage() - amount));
        }
    }
}
