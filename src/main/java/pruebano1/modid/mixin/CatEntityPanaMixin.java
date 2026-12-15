package pruebano1.modid.mixin;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.passive.CatEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.entity.CatPanaAccess;

@Mixin(CatEntity.class)
public abstract class CatEntityPanaMixin extends TameableEntity implements CatPanaAccess {

    @Unique
    private static final TrackedData<Byte> PRUEBA_NO1_PANA_MODE = DataTracker.registerData(
            CatEntity.class,
            TrackedDataHandlerRegistry.BYTE
    );

    @Unique
    private int pruebaNo1$mercanciaFed = 0;

    @Unique
    private int pruebaNo1$panaTicksRemaining = 0;

    @Unique
    private boolean pruebaNo1$prevInvulnerable = false;

    protected CatEntityPanaMixin(EntityType<? extends TameableEntity> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "initDataTracker", at = @At("TAIL"))
    private void pruebaNo1$initPanaTracker(DataTracker.Builder builder, CallbackInfo ci) {
        builder.add(PRUEBA_NO1_PANA_MODE, PANA_NONE);
    }

    @Override
    public byte pruebaNo1$getPanaMode() {
        return this.dataTracker.get(PRUEBA_NO1_PANA_MODE);
    }

    @Override
    public int pruebaNo1$getMercanciaFed() {
        return this.pruebaNo1$mercanciaFed;
    }

    @Override
    public void pruebaNo1$setMercanciaFed(int count) {
        this.pruebaNo1$mercanciaFed = Math.max(0, Math.min(3, count));
    }

    @Override
    public void pruebaNo1$startPanaTransformation(byte mode, int durationTicks) {
        if (this.pruebaNo1$getPanaMode() == PANA_NONE) {
            this.pruebaNo1$prevInvulnerable = this.isInvulnerable();
        }
        this.dataTracker.set(PRUEBA_NO1_PANA_MODE, mode);
        this.pruebaNo1$panaTicksRemaining = Math.max(1, durationTicks);
        this.setVelocity(Vec3d.ZERO);
        this.velocityModified = false;
        if (!this.getWorld().isClient()) {
            this.getNavigation().stop();
        }
        this.setInvulnerable(true);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void pruebaNo1$tickPanaTransformation(CallbackInfo ci) {
        byte mode = this.pruebaNo1$getPanaMode();
        if (mode == PANA_NONE) {
            return;
        }
        this.setVelocity(Vec3d.ZERO);
        this.velocityModified = false;
        this.fallDistance = 0.0F;
        if (this.getWorld().isClient()) {
            return;
        }
        this.getNavigation().stop();
        if (this.pruebaNo1$panaTicksRemaining > 0) {
            this.pruebaNo1$panaTicksRemaining--;
        }
        ServerWorld sw = (ServerWorld) this.getWorld();
        if (mode == PANA_GOLD_FUNK && this.pruebaNo1$panaTicksRemaining % 6 == 0) {
            sw.spawnParticles(ParticleTypes.WAX_ON, this.getX(), this.getY() + 0.65D, this.getZ(), 2, 0.35D, 0.35D, 0.35D, 0.02D);
        }
        if (this.pruebaNo1$panaTicksRemaining <= 0) {
            if (mode == PANA_GOLD_FUNK) {
                sw.spawnParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.55D, this.getZ(), 18, 0.32D, 0.32D, 0.32D, 0.04D);
                sw.spawnParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 0.55D, this.getZ(), 14, 0.35D, 0.35D, 0.35D, 0.06D);
                this.discard();
            } else {
                this.dataTracker.set(PRUEBA_NO1_PANA_MODE, PANA_NONE);
                this.setInvulnerable(this.pruebaNo1$prevInvulnerable);
            }
        }
    }

    @Inject(method = "getAmbientSound", at = @At("HEAD"), cancellable = true)
    private void pruebaNo1$muteAmbientDuringPana(CallbackInfoReturnable<SoundEvent> cir) {
        if (this.pruebaNo1$getPanaMode() != PANA_NONE) {
            cir.setReturnValue(null);
        }
    }

    @Inject(method = "canImmediatelyDespawn", at = @At("HEAD"), cancellable = true)
    private void pruebaNo1$preventDespawnDuringPana(double distanceSquared, CallbackInfoReturnable<Boolean> cir) {
        if (this.pruebaNo1$getPanaMode() != PANA_NONE || this.pruebaNo1$mercanciaFed > 0) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void pruebaNo1$writePanaNbt(NbtCompound nbt, CallbackInfo ci) {
        if (this.pruebaNo1$mercanciaFed > 0) {
            nbt.putInt("PruebaNo1MercanciaFed", this.pruebaNo1$mercanciaFed);
        }
        byte mode = this.pruebaNo1$getPanaMode();
        if (mode != PANA_NONE) {
            nbt.putByte("PruebaNo1PanaMode", mode);
            nbt.putInt("PruebaNo1PanaTicks", this.pruebaNo1$panaTicksRemaining);
            nbt.putBoolean("PruebaNo1PrevInvuln", this.pruebaNo1$prevInvulnerable);
        }
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void pruebaNo1$readPanaNbt(NbtCompound nbt, CallbackInfo ci) {
        this.pruebaNo1$mercanciaFed = nbt.contains("PruebaNo1MercanciaFed", NbtElement.NUMBER_TYPE)
                ? Math.max(0, Math.min(3, nbt.getInt("PruebaNo1MercanciaFed")))
                : 0;
        if (nbt.contains("PruebaNo1PanaMode", NbtElement.NUMBER_TYPE)) {
            byte mode = nbt.getByte("PruebaNo1PanaMode");
            int ticks = nbt.getInt("PruebaNo1PanaTicks");
            this.pruebaNo1$prevInvulnerable = nbt.getBoolean("PruebaNo1PrevInvuln");
            if (mode != PANA_NONE && ticks > 0) {
                this.dataTracker.set(PRUEBA_NO1_PANA_MODE, mode);
                this.pruebaNo1$panaTicksRemaining = ticks;
            } else {
                this.dataTracker.set(PRUEBA_NO1_PANA_MODE, PANA_NONE);
                this.pruebaNo1$panaTicksRemaining = 0;
                this.setInvulnerable(this.pruebaNo1$prevInvulnerable);
            }
        }
    }
}
