package pruebano1.modid.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.mob.IllagerEntity;
import net.minecraft.entity.mob.ShulkerEntity;
import net.minecraft.entity.projectile.ShulkerBulletEntity;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pruebano1.modid.item.AstralitaCromicaArmorItem;
import pruebano1.modid.item.SalarioImperialArmorItem;
import pruebano1.modid.world.WorldDayDifficultyManager;

@Mixin(LivingEntity.class)
public abstract class ProgressionArmorLivingMixin {

    @ModifyVariable(
            method = "damage(Lnet/minecraft/server/world/ServerWorld;Lnet/minecraft/entity/damage/DamageSource;F)Z",
            at = @At("HEAD"),
            argsOnly = true
    )
    private float scaleArmorSetIncomingDamage(
            float amount,
            @Local(argsOnly = true) ServerWorld world,
            @Local(argsOnly = true) DamageSource source
    ) {
        if (amount <= 0.0F || source == null) {
            return amount;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        float spikeProjBonus = pruebano1.modid.world.AstralitaSpikeChargeManager.getProjectileBonusDamage(source, self);
        if (spikeProjBonus > 0.0F) {
            amount += spikeProjBonus;
        }
        float multiplier = 1.0F;

        if (!(self instanceof ShulkerEntity)
                && (source.getAttacker() instanceof ShulkerEntity || source.getSource() instanceof ShulkerBulletEntity)) {
            float shulkerMult = WorldDayDifficultyManager.getShulkerDamageMultiplier(world);
            if (shulkerMult > 1.0F) {
                multiplier *= shulkerMult;
            }
        }

        if (!(self instanceof IllagerEntity)
                && source.getAttacker() instanceof IllagerEntity
                && !source.isOf(DamageTypes.MOB_ATTACK)
                && !source.isOf(DamageTypes.MOB_ATTACK_NO_AGGRO)) {
            multiplier *= WorldDayDifficultyManager.getMaziNonMeleeDamageMultiplier(world);
        }

        if (AstralitaCromicaArmorItem.hasFullSet(self) && source.isIn(DamageTypeTags.IS_FALL)) {
            multiplier *= 0.33F;
        } else if (SalarioImperialArmorItem.hasFullSet(self)
                && (source.isIn(DamageTypeTags.IS_EXPLOSION)
                        || source.isOf(DamageTypes.MAGIC)
                        || source.isOf(DamageTypes.INDIRECT_MAGIC))) {
            multiplier *= 0.65F;
        }

        if (self.getArmor() > 20
                && !source.isIn(DamageTypeTags.BYPASSES_ARMOR)
                && !source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            float extraMitigation = 0.25F * MathHelper.clamp((self.getArmor() - 20.0F) / 40.0F, 0.0F, 1.0F);
            multiplier *= (1.0F - extraMitigation);
        }

        return Math.abs(multiplier - 1.0F) > 1.0E-4F ? amount * multiplier : amount;
    }

    @ModifyVariable(
            method = "addStatusEffect(Lnet/minecraft/entity/effect/StatusEffectInstance;Lnet/minecraft/entity/Entity;)Z",
            at = @At("HEAD"),
            argsOnly = true
    )
    private StatusEffectInstance halveHarmfulEffectsWithAstralita(StatusEffectInstance effect) {
        if (effect == null) {
            return null;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        if (!AstralitaCromicaArmorItem.hasFullSet(self)
                || effect.isInfinite()
                || effect.getDuration() <= 1
                || effect.getEffectType().value().getCategory() != StatusEffectCategory.HARMFUL) {
            return effect;
        }

        int halvedDuration = Math.max(1, effect.getDuration() / 2);
        return new StatusEffectInstance(
                effect.getEffectType(),
                halvedDuration,
                effect.getAmplifier(),
                effect.isAmbient(),
                effect.shouldShowParticles(),
                effect.shouldShowIcon()
        );
    }
}
