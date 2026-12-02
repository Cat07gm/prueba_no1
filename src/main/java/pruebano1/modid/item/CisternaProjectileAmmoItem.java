package pruebano1.modid.item;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ProjectileItem;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Position;
import net.minecraft.world.World;
import pruebano1.modid.ModItem;
import pruebano1.modid.entity.AbyssalWaterBoltEntity;
import pruebano1.modid.entity.BetitoVomitEntity;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.entity.MolotovProjectileEntity;

import java.util.List;

/** Objeto personalizado del mod. */
public class CisternaProjectileAmmoItem extends Item implements ProjectileItem {

    public enum Kind {
        MOLOTOV(1.45F, 16, SoundEvents.ENTITY_SPLASH_POTION_THROW, 0.85F, 0.9F,
                "tooltip.prueba_no1.molotov_cocktail.desc", Formatting.GOLD),
        ABYSSAL_BOLT(1.75F, 12, SoundEvents.ENTITY_BREEZE_SHOOT, 1.0F, 1.35F,
                "tooltip.prueba_no1.abyssal_water_bolt.desc", Formatting.AQUA),
        BETITO_VOMIT(1.50F, 16, SoundEvents.ENTITY_SLIME_JUMP, 0.95F, 0.72F,
                "tooltip.prueba_no1.betito_vomit.desc", Formatting.GREEN);

        private final float throwSpeed;
        private final int cooldownTicks;
        private final SoundEvent throwSound;
        private final float soundVolume;
        private final float soundPitch;
        private final String tooltipKey;
        private final Formatting tooltipColor;

        Kind(float throwSpeed, int cooldownTicks, SoundEvent throwSound, float soundVolume,
             float soundPitch, String tooltipKey, Formatting tooltipColor) {
            this.throwSpeed = throwSpeed;
            this.cooldownTicks = cooldownTicks;
            this.throwSound = throwSound;
            this.soundVolume = soundVolume;
            this.soundPitch = soundPitch;
            this.tooltipKey = tooltipKey;
            this.tooltipColor = tooltipColor;
        }
    }

    private final Kind kind;

    public CisternaProjectileAmmoItem(Kind kind, Item.Settings settings) {
        super(settings);
        this.kind = kind;
    }

    public Kind getKind() {
        return this.kind;
    }

    public static boolean isBowAmmo(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof CisternaProjectileAmmoItem;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        float pitchOffset = (world.getRandom().nextFloat() - 0.5F) * 0.14F;
        world.playSound(
                null,
                user.getX(),
                user.getY(),
                user.getZ(),
                this.kind.throwSound,
                SoundCategory.PLAYERS,
                this.kind.soundVolume,
                this.kind.soundPitch + pitchOffset
        );
        user.getItemCooldownManager().set(stack, this.kind.cooldownTicks);

        if (!world.isClient()) {
            ProjectileEntity projectile = createOwnerProjectile(world, user, false);
            projectile.setVelocity(user, user.getPitch(), user.getYaw(), 0.0F, this.kind.throwSpeed, 1.0F);
            world.spawnEntity(projectile);
        }

        user.incrementStat(Stats.USED.getOrCreateStat(this));
        if (!user.isInCreativeMode()) {
            stack.decrement(1);
        }
        return ActionResult.SUCCESS;
    }

    public ProjectileEntity createBowProjectile(World world, LivingEntity shooter, ItemStack weaponStack, ItemStack ammoStack, boolean critical) {
        float multiplier = (weaponStack != null && (weaponStack.isOf(ModItem.ANORITA_SONIC_BOW) || weaponStack.isOf(ModItem.ASTRALITA_ANTI_BOW)))
                ? 1.30F
                : 1.0F;
        return createOwnerProjectile(world, shooter, critical, multiplier);
    }

    private ProjectileEntity createOwnerProjectile(World world, LivingEntity owner, boolean critical) {
        return createOwnerProjectile(world, owner, critical, 1.0F);
    }

    private ProjectileEntity createOwnerProjectile(World world, LivingEntity owner, boolean critical, float damageMultiplier) {
        return switch (this.kind) {
            case MOLOTOV -> new MolotovProjectileEntity(world, owner, (critical ? 13.0F : 9.5F) * damageMultiplier);
            case ABYSSAL_BOLT -> new AbyssalWaterBoltEntity(world, owner, (critical ? 16.5F : 12.0F) * damageMultiplier);
            case BETITO_VOMIT -> new BetitoVomitEntity(world, owner, (critical ? 12.5F : 9.0F) * damageMultiplier);
        };
    }

    @Override
    public ProjectileEntity createEntity(World world, Position pos, ItemStack stack, Direction direction) {
        ProjectileEntity entity = switch (this.kind) {
            case MOLOTOV -> new MolotovProjectileEntity(ModEntities.MOLOTOV_PROJECTILE, world);
            case ABYSSAL_BOLT -> new AbyssalWaterBoltEntity(ModEntities.ABYSSAL_WATER_BOLT_PROJECTILE, world);
            case BETITO_VOMIT -> new BetitoVomitEntity(ModEntities.BETITO_VOMIT_PROJECTILE, world);
        };
        entity.setPosition(pos.getX(), pos.getY(), pos.getZ());
        return entity;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable(this.kind.tooltipKey).formatted(this.kind.tooltipColor));
    }
}
