package pruebano1.modid.item;

import net.minecraft.component.EnchantmentEffectComponentTypes;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.TridentItem;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Position;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import pruebano1.modid.entity.AnoritaTridentEntity;

import java.util.List;

/**
 * Tridente de Anorita (Etapa V — La Cisterna).
 * Alta durabilidad (2850), retorno automático y propulsión acuática suave
 * natural en agua o lluvia sin necesidad del encantamiento Propulsión Acuática.
 * Agacharse en el agua (o usarlo en tierra) permite arrojarlo normalmente.
 */
public class AnoritaTridentItem extends TridentItem {

    public static final double MELEE_ATTACK_DAMAGE = 10.0D;
    public static final double MELEE_ATTACK_SPEED = -2.75D;
    public static final float NATURAL_PROPULSION_STRENGTH = 1.15F;
    public static final float MAX_ENCH_PROPULSION_STRENGTH = 2.10F;

    public AnoritaTridentItem(Item.Settings settings) {
        super(settings);
    }

    public static AttributeModifiersComponent createAnoritaAttributeModifiers() {
        return AttributeModifiersComponent.builder()
                .add(
                        EntityAttributes.ATTACK_DAMAGE,
                        new EntityAttributeModifier(BASE_ATTACK_DAMAGE_MODIFIER_ID, MELEE_ATTACK_DAMAGE, EntityAttributeModifier.Operation.ADD_VALUE),
                        AttributeModifierSlot.MAINHAND
                )
                .add(
                        EntityAttributes.ATTACK_SPEED,
                        new EntityAttributeModifier(BASE_ATTACK_SPEED_MODIFIER_ID, MELEE_ATTACK_SPEED, EntityAttributeModifier.Operation.ADD_VALUE),
                        AttributeModifierSlot.MAINHAND
                )
                .build();
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (stack.willBreakNextUse()) {
            return ActionResult.FAIL;
        }
        user.setCurrentHand(hand);
        return ActionResult.CONSUME;
    }

    @Override
    public boolean onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (!(user instanceof PlayerEntity player)) {
            return false;
        }
        int heldTicks = this.getMaxUseTime(stack, user) - remainingUseTicks;
        if (heldTicks < MIN_DRAW_DURATION || stack.willBreakNextUse()) {
            return false;
        }

        boolean propel = player.isTouchingWaterOrRain() && !player.isSneaking();
        player.incrementStat(Stats.USED.getOrCreateStat(this));

        if (!propel) {
            if (world instanceof ServerWorld serverWorld) {
                stack.damage(1, player);
                AnoritaTridentEntity thrown = ProjectileEntity.spawnWithVelocity(
                        AnoritaTridentEntity::new, serverWorld, stack, player, 0.0F, THROW_SPEED, 1.0F
                );
                if (player.isInCreativeMode()) {
                    thrown.pickupType = PersistentProjectileEntity.PickupPermission.CREATIVE_ONLY;
                } else {
                    player.getInventory().removeOne(stack);
                }
                RegistryEntry<SoundEvent> sound = EnchantmentHelper
                        .getEffect(stack, EnchantmentEffectComponentTypes.TRIDENT_SOUND)
                        .orElse(SoundEvents.ITEM_TRIDENT_THROW);
                world.playSoundFromEntity(null, thrown, sound.value(), SoundCategory.PLAYERS, 1.0F, 1.0F);
            }
            return true;
        }

        // Propulsión natural suave en agua o lluvia (menor al Tridente vanilla con Propulsión)
        float enchSpin = EnchantmentHelper.getTridentSpinAttackStrength(stack, player);
        float impulse = enchSpin > 0.0F
                ? Math.min(MAX_ENCH_PROPULSION_STRENGTH, NATURAL_PROPULSION_STRENGTH + enchSpin * 0.22F)
                : NATURAL_PROPULSION_STRENGTH;

        if (world instanceof ServerWorld) {
            stack.damage(1, player);
        }

        float yawRad = player.getYaw() * ((float) Math.PI / 180.0F);
        float pitchRad = player.getPitch() * ((float) Math.PI / 180.0F);
        float vx = -MathHelper.sin(yawRad) * MathHelper.cos(pitchRad);
        float vy = -MathHelper.sin(pitchRad);
        float vz = MathHelper.cos(yawRad) * MathHelper.cos(pitchRad);
        float len = MathHelper.sqrt(vx * vx + vy * vy + vz * vz);
        if (len > 1.0E-4F) {
            vx *= impulse / len;
            vy *= impulse / len;
            vz *= impulse / len;
        }

        player.addVelocity(vx, vy, vz);
        player.useRiptide(20, 6.0F, stack);
        if (player.isOnGround()) {
            player.move(MovementType.SELF, new Vec3d(0.0D, 0.45D, 0.0D));
        }
        world.playSoundFromEntity(null, player, SoundEvents.ITEM_TRIDENT_RIPTIDE_1.value(), SoundCategory.PLAYERS, 0.9F, 1.1F);
        return true;
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker.getWorld() instanceof ServerWorld serverWorld) {
            AnoritaSwordItem.triggerSonicCrystalPulse(serverWorld, attacker, target, stack);
        }
        return super.postHit(stack, target, attacker);
    }

    @Override
    public ProjectileEntity createEntity(World world, Position pos, ItemStack stack, Direction direction) {
        AnoritaTridentEntity trident = new AnoritaTridentEntity(world, pos.getX(), pos.getY(), pos.getZ(), stack.copyWithCount(1));
        trident.pickupType = PersistentProjectileEntity.PickupPermission.ALLOWED;
        return trident;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.anorita_trident.propulsion")
                .formatted(Formatting.AQUA));
        tooltip.add(Text.translatable("tooltip.prueba_no1.anorita_trident.return_sonic")
                .formatted(Formatting.LIGHT_PURPLE));
        tooltip.add(Text.translatable("tooltip.prueba_no1.anorita_trident.sneak_throw")
                .formatted(Formatting.GRAY));
    }
}
