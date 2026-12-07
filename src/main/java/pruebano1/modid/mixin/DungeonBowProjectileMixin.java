package pruebano1.modid.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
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

    @Unique
    private double prueba_no1$launchX = 0.0D;

    @Unique
    private double prueba_no1$launchY = 0.0D;

    @Unique
    private double prueba_no1$launchZ = 0.0D;

    @Unique
    private boolean prueba_no1$hasLaunchPos = false;

    @Unique
    private boolean prueba_no1$handledTargetHit = false;

    @Unique
    private byte prueba_no1$bowState = 0;

    @Unique
    private @Nullable DungeonBowItem prueba_no1$cachedBow = null;

    @Unique
    private @Nullable DungeonBowItem prueba_no1$resolveDungeonBow() {
        if (this.prueba_no1$bowState == 1) {
            return null;
        }
        if (this.prueba_no1$bowState == 2) {
            return this.prueba_no1$cachedBow;
        }
        ItemStack weapon = this.getWeaponStack();
        if (weapon != null && !weapon.isEmpty()) {
            if (weapon.getItem() instanceof DungeonBowItem bow) {
                this.prueba_no1$cachedBow = bow;
                this.prueba_no1$bowState = 2;
                return bow;
            }
            this.prueba_no1$bowState = 1;
            return null;
        }
        if (((PersistentProjectileEntity) (Object) this).age > 2) {
            this.prueba_no1$bowState = 1;
        }
        return null;
    }

    @Override
    public void prueba_no1$configureDungeonBowArrow(double baseDamage, int bonusPierceLevel) {
        this.damage = baseDamage;
        if (bonusPierceLevel > 0) {
            int combined = Math.min(Byte.MAX_VALUE, this.getPierceLevel() + bonusPierceLevel);
            this.setPierceLevel((byte) combined);
        }
        PersistentProjectileEntity self = (PersistentProjectileEntity) (Object) this;
        Entity owner = self.getOwner();
        Vec3d origin = owner != null ? owner.getPos() : self.getPos();
        this.prueba_no1$launchX = origin.x;
        this.prueba_no1$launchY = origin.y;
        this.prueba_no1$launchZ = origin.z;
        this.prueba_no1$hasLaunchPos = true;
    }

    @Override
    public @Nullable Vec3d prueba_no1$getLaunchPos() {
        return this.prueba_no1$hasLaunchPos
                ? new Vec3d(this.prueba_no1$launchX, this.prueba_no1$launchY, this.prueba_no1$launchZ)
                : null;
    }

    @Inject(method = "getDragInWater", at = @At("HEAD"), cancellable = true)
    private void prueba_no1$applyDungeonBowWaterDrag(CallbackInfoReturnable<Float> cir) {
        DungeonBowItem bow = this.prueba_no1$resolveDungeonBow();
        if (bow != null && bow.ignoresWaterDrag()) {
            cir.setReturnValue(0.99F);
        }
    }

    @Inject(method = "getGravity", at = @At("HEAD"), cancellable = true)
    private void prueba_no1$applyDungeonBowGravity(CallbackInfoReturnable<Double> cir) {
        DungeonBowItem bow = this.prueba_no1$resolveDungeonBow();
        if (bow != null) {
            cir.setReturnValue(bow.getArrowGravity());
        }
    }

    @Inject(method = "onEntityHit", at = @At("HEAD"))
    private void prueba_no1$applyDungeonBowDamageMultiplier(EntityHitResult entityHitResult, CallbackInfo ci) {
        DungeonBowItem bow = this.prueba_no1$resolveDungeonBow();
        if (bow != null) {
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
            DungeonBowItem bow = this.prueba_no1$resolveDungeonBow();
            if (bow != null) {
                bow.onArrowHitLiving(serverWorld, self, target);
            }
        }
    }

    @Inject(method = "onBlockHit", at = @At("TAIL"))
    private void prueba_no1$onDungeonBowArrowHitBlock(BlockHitResult blockHitResult, CallbackInfo ci) {
        if (this.prueba_no1$handledTargetHit) {
            return;
        }
        PersistentProjectileEntity self = (PersistentProjectileEntity) (Object) this;
        World world = self.getWorld();
        if (world instanceof ServerWorld serverWorld) {
            DungeonBowItem bow = this.prueba_no1$resolveDungeonBow();
            if (bow != null) {
                this.prueba_no1$handledTargetHit = true;
                bow.onArrowHitBlock(serverWorld, self, blockHitResult);
            }
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void prueba_no1$spawnDungeonBowFlightTrail(CallbackInfo ci) {
        if (this.isInGround()) {
            return;
        }
        DungeonBowItem bow = this.prueba_no1$resolveDungeonBow();
        if (bow != null) {
            PersistentProjectileEntity self = (PersistentProjectileEntity) (Object) this;
            bow.spawnFlightTrail(self.getWorld(), self);
        }
    }
}
