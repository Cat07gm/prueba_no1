package pruebano1.modid.mixin;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.item.DungeonBowArrowAccess;
import pruebano1.modid.item.DungeonBowItem;

/** Mixin para comportamiento balístico y efectos de flechas de arcos de dungeon. */
@Mixin(PersistentProjectileEntity.class)
public abstract class DungeonBowProjectileMixin implements DungeonBowArrowAccess {

    @Shadow
    private double damage;

    @Shadow
    private void setPierceLevel(byte level) {
    }

    @Shadow
    public abstract byte getPierceLevel();

    @Shadow
    public abstract ItemStack getWeaponStack();

    @Shadow
    protected abstract boolean isInGround();

    @Unique
    private double prueba_no1$savedDamage = Double.NaN;

    @Override
    public void prueba_no1$configureDungeonBowArrow(double baseDamage, int bonusPierceLevel) {
        this.damage = baseDamage;
        if (bonusPierceLevel > 0) {
            int combined = Math.min(Byte.MAX_VALUE, this.getPierceLevel() + bonusPierceLevel);
            this.setPierceLevel((byte) combined);
        }
    }

    @Inject(method = "getDragInWater", at = @At("HEAD"), cancellable = true)
    private void prueba_no1$applyDungeonBowWaterDrag(CallbackInfoReturnable<Float> cir) {
        ItemStack weapon = this.getWeaponStack();
        if (weapon != null && weapon.getItem() instanceof DungeonBowItem bow && bow.ignoresWaterDrag()) {
            cir.setReturnValue(0.99F);
        }
    }

    @Inject(method = "getGravity", at = @At("HEAD"), cancellable = true)
    private void prueba_no1$applyDungeonBowGravity(CallbackInfoReturnable<Double> cir) {
        ItemStack weapon = this.getWeaponStack();
        if (weapon != null && weapon.getItem() instanceof DungeonBowItem bow) {
            cir.setReturnValue(bow.getArrowGravity());
        }
    }

    @Inject(method = "onEntityHit", at = @At("HEAD"))
    private void prueba_no1$applyDungeonBowDamageMultiplier(EntityHitResult entityHitResult, CallbackInfo ci) {
        ItemStack weapon = this.getWeaponStack();
        if (weapon != null && weapon.getItem() instanceof DungeonBowItem bow) {
            this.prueba_no1$savedDamage = this.damage;
            PersistentProjectileEntity self = (PersistentProjectileEntity) (Object) this;
            this.damage *= bow.getTargetDamageMultiplier(self, entityHitResult.getEntity());
        }
    }

    @Inject(method = "onEntityHit", at = @At("RETURN"))
    private void prueba_no1$restoreDungeonBowDamageMultiplier(EntityHitResult entityHitResult, CallbackInfo ci) {
        if (!Double.isNaN(this.prueba_no1$savedDamage)) {
            this.damage = this.prueba_no1$savedDamage;
            this.prueba_no1$savedDamage = Double.NaN;
        }
    }

    @Inject(method = "onHit", at = @At("TAIL"))
    private void prueba_no1$onDungeonBowArrowHitLiving(LivingEntity target, CallbackInfo ci) {
        PersistentProjectileEntity self = (PersistentProjectileEntity) (Object) this;
        World world = self.getWorld();
        if (world instanceof ServerWorld serverWorld) {
            ItemStack weapon = this.getWeaponStack();
            if (weapon != null && weapon.getItem() instanceof DungeonBowItem bow) {
                bow.onArrowHitLiving(serverWorld, self, target);
            }
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void prueba_no1$spawnDungeonBowFlightTrail(CallbackInfo ci) {
        if (this.isInGround()) {
            return;
        }
        ItemStack weapon = this.getWeaponStack();
        if (weapon != null && weapon.getItem() instanceof DungeonBowItem bow) {
            PersistentProjectileEntity self = (PersistentProjectileEntity) (Object) this;
            bow.spawnFlightTrail(self.getWorld(), self);
        }
    }
}
