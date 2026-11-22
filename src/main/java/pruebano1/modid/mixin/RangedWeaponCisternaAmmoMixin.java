package pruebano1.modid.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.item.BienestarCardItem;
import pruebano1.modid.item.CisternaProjectileAmmoItem;

/**
 * Permite que arcos y ballestas disparen Cóctel Molotov, Esfera Abisal,
 * Vómito de Betito, Balón de Fútbol y Tarjeta del Bienestar cuando son seleccionados como munición.
 */
@Mixin(RangedWeaponItem.class)
public abstract class RangedWeaponCisternaAmmoMixin {

    @Inject(method = "createArrowEntity", at = @At("HEAD"), cancellable = true)
    private void createCisternaProjectile(
            World world,
            LivingEntity shooter,
            ItemStack weaponStack,
            ItemStack projectileStack,
            boolean critical,
            CallbackInfoReturnable<ProjectileEntity> cir
    ) {
        if (projectileStack.getItem() instanceof CisternaProjectileAmmoItem ammo) {
            cir.setReturnValue(ammo.createBowProjectile(world, shooter, weaponStack, projectileStack, critical));
        } else if (projectileStack.getItem() instanceof BienestarCardItem card) {
            cir.setReturnValue(card.createBowProjectile(world, shooter, projectileStack, critical));
        }
    }
}
