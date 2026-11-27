package pruebano1.modid.entity;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ProjectileDeflection;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;
import pruebano1.modid.item.AnoritaSwordItem;

/**
 * Proyectil del Tridente de Anorita (Etapa V).
 * Posee retorno automático natural (sin requerir encantamiento de Lealtad) y
 * detona esquirlas sónicas al impactar objetivos vivos.
 */
public class AnoritaTridentEntity extends PersistentProjectileEntity {

    private static final TrackedData<Byte> LOYALTY = DataTracker.registerData(
            AnoritaTridentEntity.class, TrackedDataHandlerRegistry.BYTE
    );
    private static final TrackedData<Boolean> ENCHANTED = DataTracker.registerData(
            AnoritaTridentEntity.class, TrackedDataHandlerRegistry.BOOLEAN
    );

    private static final float BASE_THROWN_DAMAGE = 10.5F;
    private static final int VOID_SAFETY_RETURN_AGE = 90;

    private boolean dealtDamage;
    public int returnTimer;

    public AnoritaTridentEntity(EntityType<? extends AnoritaTridentEntity> entityType, World world) {
        super(entityType, world);
    }

    public AnoritaTridentEntity(World world, LivingEntity owner, ItemStack stack) {
        super(ModEntities.ANORITA_TRIDENT, owner, world, stack, null);
        this.dataTracker.set(LOYALTY, computeReturnStrength(stack));
        this.dataTracker.set(ENCHANTED, stack.hasGlint());
    }

    public AnoritaTridentEntity(World world, double x, double y, double z, ItemStack stack) {
        super(ModEntities.ANORITA_TRIDENT, x, y, z, world, stack, stack);
        this.dataTracker.set(LOYALTY, computeReturnStrength(stack));
        this.dataTracker.set(ENCHANTED, stack.hasGlint());
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(LOYALTY, (byte) 1);
        builder.add(ENCHANTED, false);
    }

    @Override
    public void tick() {
        if (this.inGroundTime > 4) {
            this.dealtDamage = true;
        }

        Entity owner = this.getOwner();
        // Safeguard against throwing into the End void or endless open sky
        if (!this.dealtDamage && owner != null && (this.age > VOID_SAFETY_RETURN_AGE || this.getY() < this.getWorld().getBottomY() - 8)) {
            this.dealtDamage = true;
        }

        byte loyalty = this.dataTracker.get(LOYALTY);
        if (loyalty > 0 && (this.dealtDamage || this.isNoClip()) && owner != null) {
            if (!isOwnerAlive()) {
                if (this.getWorld() instanceof ServerWorld serverWorld && this.pickupType == PickupPermission.ALLOWED) {
                    this.dropStack(serverWorld, this.asItemStack(), 0.1F);
                }
                this.discard();
            } else {
                this.setNoClip(true);
                Vec3d toOwner = owner.getEyePos().subtract(this.getPos());
                this.setPos(this.getX(), this.getY() + toOwner.y * 0.015D * loyalty, this.getZ());
                double pullSpeed = 0.05D * loyalty;
                this.setVelocity(this.getVelocity().multiply(0.95D).add(toOwner.normalize().multiply(pullSpeed)));
                if (this.returnTimer == 0) {
                    this.playSound(SoundEvents.ITEM_TRIDENT_RETURN, 10.0F, 1.0F);
                }
                this.returnTimer++;
            }
        }

        super.tick();
    }

    private boolean isOwnerAlive() {
        Entity owner = this.getOwner();
        if (owner == null || !owner.isAlive()) {
            return false;
        }
        return !(owner instanceof ServerPlayerEntity serverPlayer && serverPlayer.isSpectator());
    }

    public boolean isEnchanted() {
        return this.dataTracker.get(ENCHANTED);
    }

    @Override
    @Nullable
    protected EntityHitResult getEntityCollision(Vec3d currentPosition, Vec3d nextPosition) {
        return this.dealtDamage ? null : super.getEntityCollision(currentPosition, nextPosition);
    }

    @Override
    protected void onEntityHit(EntityHitResult entityHitResult) {
        Entity target = entityHitResult.getEntity();
        float damage = BASE_THROWN_DAMAGE;
        Entity owner = this.getOwner();
        DamageSource damageSource = this.getDamageSources().trident(this, owner == null ? this : owner);
        ItemStack weapon = this.getWeaponStack();
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            damage = EnchantmentHelper.getDamage(serverWorld, weapon, target, damageSource, damage);
        }

        this.dealtDamage = true;
        if (target.sidedDamage(damageSource, damage)) {
            if (target.getType() == EntityType.ENDERMAN) {
                return;
            }
            if (this.getWorld() instanceof ServerWorld serverWorld) {
                EnchantmentHelper.onTargetDamaged(serverWorld, target, damageSource, weapon, item -> this.kill(serverWorld));
                if (target instanceof LivingEntity livingTarget && owner instanceof LivingEntity livingOwner) {
                    AnoritaSwordItem.triggerSonicCrystalPulse(serverWorld, livingOwner, livingTarget, weapon);
                }
            }
            if (target instanceof LivingEntity livingTarget) {
                this.knockback(livingTarget, damageSource);
                this.onHit(livingTarget);
            }
        }

        this.deflect(ProjectileDeflection.SIMPLE, target, this.getOwner(), false);
        this.setVelocity(this.getVelocity().multiply(0.02D, 0.2D, 0.02D));
        this.playSound(SoundEvents.ITEM_TRIDENT_HIT, 1.0F, 1.0F);
    }

    @Override
    protected void onBlockHitEnchantmentEffects(ServerWorld world, BlockHitResult blockHitResult, ItemStack weaponStack) {
        Vec3d hitPos = blockHitResult.getBlockPos().clampToWithin(blockHitResult.getPos());
        LivingEntity livingOwner = this.getOwner() instanceof LivingEntity owner ? owner : null;
        EnchantmentHelper.onHitBlock(
                world,
                weaponStack,
                livingOwner,
                this,
                null,
                hitPos,
                world.getBlockState(blockHitResult.getBlockPos()),
                item -> this.kill(world)
        );
    }

    @Override
    public ItemStack getWeaponStack() {
        return this.getItemStack();
    }

    @Override
    protected boolean tryPickup(PlayerEntity player) {
        return super.tryPickup(player)
                || (this.isNoClip() && this.isOwner(player) && player.getInventory().insertStack(this.asItemStack()));
    }

    @Override
    protected ItemStack getDefaultItemStack() {
        return new ItemStack(ModItem.ANORITA_TRIDENT);
    }

    @Override
    protected SoundEvent getHitSound() {
        return SoundEvents.ITEM_TRIDENT_HIT_GROUND;
    }

    @Override
    public void onPlayerCollision(PlayerEntity player) {
        if (this.isOwner(player) || this.getOwner() == null) {
            super.onPlayerCollision(player);
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.dealtDamage = nbt.getBoolean("DealtDamage");
        this.dataTracker.set(LOYALTY, computeReturnStrength(this.getItemStack()));
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("DealtDamage", this.dealtDamage);
    }

    private byte computeReturnStrength(ItemStack stack) {
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            int bonus = EnchantmentHelper.getTridentReturnAcceleration(serverWorld, stack, this);
            return (byte) MathHelper.clamp(Math.max(1, bonus), 1, 127);
        }
        return (byte) 1;
    }

    @Override
    public void age() {
        byte loyalty = this.dataTracker.get(LOYALTY);
        if (this.pickupType != PickupPermission.ALLOWED || loyalty <= 0) {
            super.age();
        }
    }

    @Override
    protected float getDragInWater() {
        return 0.99F;
    }

    @Override
    public boolean shouldRender(double cameraX, double cameraY, double cameraZ) {
        return true;
    }
}
