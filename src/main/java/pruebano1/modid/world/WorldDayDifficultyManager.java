package pruebano1.modid.world;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.AbstractSkeletonEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.PillagerEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.VindicatorEntity;
import net.minecraft.entity.mob.WitchEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.raid.RaiderEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.AmloEntity;
import pruebano1.modid.entity.AntiLonTerryEntity;
import pruebano1.modid.entity.BossScalingHelper;
import pruebano1.modid.entity.CharlieKirkEntity;
import pruebano1.modid.entity.ClaudiaSheinbaumEntity;
import pruebano1.modid.entity.DamaDelAbismoEntity;
import pruebano1.modid.entity.DonaldTrumpEntity;
import pruebano1.modid.entity.JefriPensteinEntity;
import pruebano1.modid.entity.JoseTorresEntity;
import pruebano1.modid.entity.NinaFubolitaEntity;
import pruebano1.modid.entity.PiDidiEntity;
import pruebano1.modid.mixin.CreeperEntityAccessor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

/**
 * Escalado progresivo por día (0..100 días) y por jugadores conectados para mobs hostiles comunes,
 * incluyendo eventos únicos acumulativos cada 10 días hasta el Día 100.
 */
public final class WorldDayDifficultyManager {

    public static final long TICKS_PER_DAY = 24000L;
    public static final int MAX_TRACKED_DAY = 100;
    public static final int MAX_DIFFICULTY_LEVEL = 10;
    public static final long DIMENSIONAL_BREACH_DAY = 80L;
    public static final float SHULKER_DAMAGE_MULTIPLIER = 3.0F;

    public static final double DAILY_HP_PER_DAY = 0.20D;
    public static final double DAILY_DAMAGE_PER_DAY = 0.04D;
    public static final double DAILY_ARMOR_PER_DAY = 0.05D;
    public static final double DAILY_SPEED_MULT_PER_DAY = 0.0008D;

    public static final double PLAYER_HP_MULT_PER_EXTRA = 0.15D;
    public static final double PLAYER_DAMAGE_MULT_PER_EXTRA = 0.08D;
    public static final double PLAYER_ARMOR_PER_EXTRA = 0.5D;
    public static final double PLAYER_ARMOR_CAP = 3.0D;

    public record MilestoneEvent(int day, String translationKey) {
    }

    public static final List<MilestoneEvent> MILESTONES = List.of(
            new MilestoneEvent(10, "hud.prueba_no1.day_counter.event.10"),
            new MilestoneEvent(20, "hud.prueba_no1.day_counter.event.20"),
            new MilestoneEvent(30, "hud.prueba_no1.day_counter.event.30"),
            new MilestoneEvent(40, "hud.prueba_no1.day_counter.event.40"),
            new MilestoneEvent(50, "hud.prueba_no1.day_counter.event.50"),
            new MilestoneEvent(60, "hud.prueba_no1.day_counter.event.60"),
            new MilestoneEvent(70, "hud.prueba_no1.day_counter.event.70"),
            new MilestoneEvent(80, "hud.prueba_no1.day_counter.event.80"),
            new MilestoneEvent(90, "hud.prueba_no1.day_counter.event.90"),
            new MilestoneEvent(100, "hud.prueba_no1.day_counter.event.100")
    );

    private static final String INIT_TAG = "prueba_no1_day_init";
    private static final String AGGRO_ENDERMAN_TAG = "prueba_no1_aggro_enderman";
    private static final int LONG_EFFECT_TICKS = 999999;

    private static final Identifier DAILY_HP_ID = Identifier.of(Prueba_no1.MOD_ID, "daily_mob_hp");
    private static final Identifier PLAYER_HP_ID = Identifier.of(Prueba_no1.MOD_ID, "player_mob_hp");
    private static final Identifier DAILY_ATK_ID = Identifier.of(Prueba_no1.MOD_ID, "daily_mob_atk");
    private static final Identifier PLAYER_ATK_ID = Identifier.of(Prueba_no1.MOD_ID, "player_mob_atk");
    private static final Identifier DAILY_ARMOR_ID = Identifier.of(Prueba_no1.MOD_ID, "daily_mob_armor");
    private static final Identifier PLAYER_ARMOR_ID = Identifier.of(Prueba_no1.MOD_ID, "player_mob_armor");
    private static final Identifier DAILY_SPEED_ID = Identifier.of(Prueba_no1.MOD_ID, "daily_mob_speed");

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.FEET,
            EquipmentSlot.LEGS,
            EquipmentSlot.CHEST,
            EquipmentSlot.HEAD
    };

    private static final Map<MobEntity, Long> APPLIED_SIGNATURES = Collections.synchronizedMap(new WeakHashMap<>());

    private static int tickCounter = 0;

    private WorldDayDifficultyManager() {
    }

    public static void clearServerCaches() {
        tickCounter = 0;
        APPLIED_SIGNATURES.clear();
    }

    private static long scaleSignature(long day, int connectedPlayers) {
        return (day << 10) | Math.min(1023, Math.max(1, connectedPlayers));
    }

    public static long getServerDay(@Nullable ServerWorld world) {
        if (world == null) {
            return 1L;
        }
        MinecraftServer server = world.getServer();
        ServerWorld overworld = (server != null && server.getOverworld() != null) ? server.getOverworld() : world;
        long timeOfDay = Math.max(0L, overworld.getTimeOfDay());
        return (timeOfDay / TICKS_PER_DAY) + 1L;
    }

    public static int getElapsedDays(long day) {
        return (int) Math.max(0L, day - 1L);
    }

    public static int getDifficultyLevel(long day) {
        return (int) MathHelper.clamp(day / 10L, 0L, MAX_DIFFICULTY_LEVEL);
    }

    public static boolean isShulkerTripleDamageActive(@Nullable ServerWorld world) {
        return world != null && getServerDay(world) >= DIMENSIONAL_BREACH_DAY;
    }

    public static boolean areDimensionalCreepersActive(@Nullable ServerWorld world) {
        return world != null && getServerDay(world) >= DIMENSIONAL_BREACH_DAY;
    }

    public static float getMaziNonMeleeDamageMultiplier(@Nullable ServerWorld world) {
        if (world == null) {
            return 1.0F;
        }
        long day = getServerDay(world);
        int connected = world.getServer() != null
                ? Math.max(1, world.getServer().getCurrentPlayerCount())
                : Math.max(1, world.getPlayers().size());
        int extraPlayers = Math.max(0, connected - 1);
        return (float) (1.0D + getDailyDamageBonus(day) * 0.15D + extraPlayers * PLAYER_DAMAGE_MULT_PER_EXTRA);
    }

    public static double getDailyHpBonus(long day) {
        int elapsed = Math.min(MAX_TRACKED_DAY, getElapsedDays(day));
        return elapsed * DAILY_HP_PER_DAY + (day >= 100L ? 20.0D : 0.0D);
    }

    public static double getDailyDamageBonus(long day) {
        int elapsed = Math.min(MAX_TRACKED_DAY, getElapsedDays(day));
        return elapsed * DAILY_DAMAGE_PER_DAY;
    }

    public static double getDailyArmorBonus(long day) {
        int elapsed = Math.min(MAX_TRACKED_DAY, getElapsedDays(day));
        return elapsed * DAILY_ARMOR_PER_DAY;
    }

    public static double getDailySpeedMultiplier(long day) {
        int elapsed = Math.min(MAX_TRACKED_DAY, getElapsedDays(day));
        return elapsed * DAILY_SPEED_MULT_PER_DAY;
    }

    @Nullable
    public static String getMilestoneTranslationKey(long day) {
        for (MilestoneEvent event : MILESTONES) {
            if (event.day() == day) {
                return event.translationKey();
            }
        }
        return null;
    }

    public static boolean isScalableCommonMob(@Nullable Entity entity) {
        if (!(entity instanceof MobEntity) || !(entity instanceof Monster)) {
            return false;
        }
        if (entity instanceof EnderDragonEntity || entity instanceof WitherEntity) {
            return false;
        }
        return !(entity instanceof NinaFubolitaEntity
                || entity instanceof PiDidiEntity
                || entity instanceof JefriPensteinEntity
                || entity instanceof JoseTorresEntity
                || entity instanceof DonaldTrumpEntity
                || entity instanceof CharlieKirkEntity
                || entity instanceof AmloEntity
                || entity instanceof ClaudiaSheinbaumEntity
                || entity instanceof DamaDelAbismoEntity
                || entity instanceof AntiLonTerryEntity);
    }

    public static void onEntityLoad(Entity entity, ServerWorld world) {
        if (!isScalableCommonMob(entity) || !(entity instanceof MobEntity mob) || !mob.isAlive()) {
            return;
        }
        long day = getServerDay(world);
        int connected = world.getServer() != null
                ? Math.max(1, world.getServer().getCurrentPlayerCount())
                : Math.max(1, world.getPlayers().size());
        boolean isFirstInit = !mob.getCommandTags().contains(INIT_TAG);
        long sig = scaleSignature(day, connected);
        if (isFirstInit || !Objects.equals(APPLIED_SIGNATURES.get(mob), sig)) {
            applyOrUpdateAttributes(mob, day, connected, isFirstInit);
            APPLIED_SIGNATURES.put(mob, sig);
        }

        if (isFirstInit) {
            mob.addCommandTag(INIT_TAG);
            applyMilestoneSpawnEvents(mob, world, day);
        }
    }

    public static void tickServer(MinecraftServer server) {
        if (server == null) {
            return;
        }
        tickCounter++;
        if (tickCounter < 80) {
            return;
        }
        tickCounter = 0;

        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return;
        }
        long day = getServerDay(overworld);
        int connected = Math.max(1, server.getCurrentPlayerCount());
        long sig = scaleSignature(day, connected);

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (!(player.getWorld() instanceof ServerWorld world)) {
                continue;
            }
            List<MobEntity> nearby = world.getEntitiesByClass(
                    MobEntity.class,
                    player.getBoundingBox().expand(48.0D),
                    m -> m.isAlive() && isScalableCommonMob(m)
            );
            for (MobEntity mob : nearby) {
                boolean isFirstInit = !mob.getCommandTags().contains(INIT_TAG);
                if (isFirstInit || !Objects.equals(APPLIED_SIGNATURES.get(mob), sig)) {
                    applyOrUpdateAttributes(mob, day, connected, isFirstInit);
                    APPLIED_SIGNATURES.put(mob, sig);
                }
                if (isFirstInit) {
                    mob.addCommandTag(INIT_TAG);
                    applyMilestoneSpawnEvents(mob, world, day);
                }
                if (day >= 80L && mob instanceof EndermanEntity enderman
                        && enderman.getCommandTags().contains(AGGRO_ENDERMAN_TAG)
                        && enderman.getTarget() == null
                        && enderman.squaredDistanceTo(player) <= 12.0D * 12.0D
                        && BossScalingHelper.isValidCombatPlayer(player)) {
                    enderman.setTarget(player);
                }
            }
        }
    }

    public static void onAfterDamage(LivingEntity victim, DamageSource source, float damageTaken, boolean blocked) {
        if (blocked || damageTaken <= 0.0F || !(victim instanceof ServerPlayerEntity player)) {
            return;
        }
        if (!(player.getWorld() instanceof ServerWorld world) || !BossScalingHelper.isValidCombatPlayer(player)) {
            return;
        }

        Entity attacker = source.getAttacker();
        if (attacker == null && source.getSource() instanceof ProjectileEntity proj) {
            attacker = proj.getOwner();
        }
        if (!isScalableCommonMob(attacker) || !(attacker instanceof MobEntity mob)) {
            return;
        }

        long day = getServerDay(world);
        if (day >= 60L && isUndeadMob(mob)) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.HUNGER, 80, 1, false, true, true));
        }
        if (day >= 90L) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 60, 0, false, true, true));
        }
    }

    private static void applyOrUpdateAttributes(MobEntity mob, long day, int connectedPlayers, boolean isFirstInit) {
        int extraPlayers = Math.max(0, connectedPlayers - 1);

        double dailyHp = getDailyHpBonus(day);
        double playerHpMult = extraPlayers * PLAYER_HP_MULT_PER_EXTRA;

        EntityAttributeInstance hpAttr = mob.getAttributeInstance(EntityAttributes.MAX_HEALTH);
        if (hpAttr != null) {
            float oldMax = Math.max(1.0F, mob.getMaxHealth());
            float ratio = MathHelper.clamp(mob.getHealth() / oldMax, 0.0F, 1.0F);

            setTempModifier(hpAttr, DAILY_HP_ID, dailyHp, EntityAttributeModifier.Operation.ADD_VALUE);
            setTempModifier(hpAttr, PLAYER_HP_ID, playerHpMult, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);

            float newMax = mob.getMaxHealth();
            if (isFirstInit) {
                mob.setHealth(newMax);
            } else if (Math.abs(newMax - oldMax) > 0.01F && mob.isAlive()) {
                mob.setHealth(MathHelper.clamp(ratio * newMax, 1.0F, newMax));
            }
        }

        EntityAttributeInstance atkAttr = mob.getAttributeInstance(EntityAttributes.ATTACK_DAMAGE);
        if (atkAttr != null) {
            setTempModifier(atkAttr, DAILY_ATK_ID, getDailyDamageBonus(day), EntityAttributeModifier.Operation.ADD_VALUE);
            setTempModifier(atkAttr, PLAYER_ATK_ID, extraPlayers * PLAYER_DAMAGE_MULT_PER_EXTRA, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        }

        EntityAttributeInstance armorAttr = mob.getAttributeInstance(EntityAttributes.ARMOR);
        if (armorAttr != null) {
            setTempModifier(armorAttr, DAILY_ARMOR_ID, getDailyArmorBonus(day), EntityAttributeModifier.Operation.ADD_VALUE);
            double playerArmor = Math.min(PLAYER_ARMOR_CAP, extraPlayers * PLAYER_ARMOR_PER_EXTRA);
            setTempModifier(armorAttr, PLAYER_ARMOR_ID, playerArmor, EntityAttributeModifier.Operation.ADD_VALUE);
        }

        EntityAttributeInstance speedAttr = mob.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            setTempModifier(speedAttr, DAILY_SPEED_ID, getDailySpeedMultiplier(day), EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        }
    }

    private static void setTempModifier(
            EntityAttributeInstance instance,
            Identifier id,
            double value,
            EntityAttributeModifier.Operation operation
    ) {
        EntityAttributeModifier existing = instance.getModifier(id);
        double current = existing != null ? existing.value() : 0.0D;
        if (Math.abs(current - value) <= 0.0001D) {
            if (value <= 0.0001D && existing != null) {
                instance.removeModifier(id);
            }
            return;
        }
        if (existing != null) {
            instance.removeModifier(id);
        }
        if (value > 0.0001D) {
            instance.addTemporaryModifier(new EntityAttributeModifier(id, value, operation));
        }
    }

    private static void applyMilestoneSpawnEvents(MobEntity mob, ServerWorld world, long day) {
        Random random = world.getRandom();
        boolean undead = isUndeadMob(mob);

        if (mob instanceof CreeperEntity creeper) {
            if (day >= 50L) {
                creeper.getDataTracker().set(CreeperEntityAccessor.pruebaNo1$getCharged(), true);
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, LONG_EFFECT_TICKS, 0, true, false, false));
            } else if (day >= 10L && random.nextFloat() < 0.50F) {
                creeper.getDataTracker().set(CreeperEntityAccessor.pruebaNo1$getCharged(), true);
            }
        }

        if (undead && day >= 20L) {
            applyUndeadEquipmentEvents(mob, world, day, random);
        }

        if (mob instanceof SpiderEntity && day >= 30L) {
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, LONG_EFFECT_TICKS, 1, true, false, false));
            if (random.nextFloat() < 0.35F) {
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, LONG_EFFECT_TICKS, 0, true, false, false));
            }
        }

        if (mob instanceof AbstractSkeletonEntity && day >= 30L) {
            ItemStack mainHand = mob.getMainHandStack();
            if (mainHand.getItem() instanceof BowItem) {
                if (day >= 70L) {
                    applyEnchantment(world, mainHand, Enchantments.POWER, 4);
                    applyEnchantment(world, mainHand, Enchantments.FLAME, 1);
                } else {
                    applyEnchantment(world, mainHand, Enchantments.POWER, 2);
                }
            }
        }

        if ((mob instanceof WitchEntity || mob instanceof RaiderEntity) && day >= 50L) {
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, LONG_EFFECT_TICKS, 0, true, false, false));
        }

        if (mob instanceof PillagerEntity && mob.getMainHandStack().isOf(Items.CROSSBOW)) {
            ItemStack crossbow = mob.getMainHandStack();
            if (day >= 70L) {
                applyEnchantment(world, crossbow, Enchantments.QUICK_CHARGE, 2);
                applyEnchantment(world, crossbow, Enchantments.PIERCING, 4);
                applyEnchantment(world, crossbow, Enchantments.MULTISHOT, 1);
                mob.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
            } else if (day >= 40L) {
                applyEnchantment(world, crossbow, Enchantments.QUICK_CHARGE, 2);
                applyEnchantment(world, crossbow, Enchantments.PIERCING, 2);
                mob.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
            } else if (day >= 20L) {
                applyEnchantment(world, crossbow, Enchantments.QUICK_CHARGE, 1);
                mob.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
            }
        }

        if (mob instanceof VindicatorEntity && !mob.getMainHandStack().isEmpty()) {
            ItemStack weapon = mob.getMainHandStack();
            if (day >= 70L) {
                applyEnchantment(world, weapon, Enchantments.SHARPNESS, 4);
                mob.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
            } else if (day >= 30L) {
                applyEnchantment(world, weapon, Enchantments.SHARPNESS, 2);
                mob.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
            }
        }

        if (mob instanceof EndermanEntity && day >= 80L && random.nextFloat() < 0.35F) {
            mob.addCommandTag(AGGRO_ENDERMAN_TAG);
        }

        if (day >= 90L) {
            if (!(mob instanceof SpiderEntity) && !(mob instanceof CreeperEntity)) {
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, LONG_EFFECT_TICKS, 0, true, false, false));
            }
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, LONG_EFFECT_TICKS, 0, true, false, false));
        }

        if (day >= 100L) {
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, LONG_EFFECT_TICKS, 1, true, false, false));
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, LONG_EFFECT_TICKS, 0, true, false, false));
        } else if (day >= 70L) {
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, LONG_EFFECT_TICKS, 0, true, false, false));
        }
    }

    private static boolean isUndeadMob(MobEntity mob) {
        return mob.getType().isIn(EntityTypeTags.UNDEAD)
                || mob instanceof ZombieEntity
                || mob instanceof AbstractSkeletonEntity;
    }

    private static void applyUndeadEquipmentEvents(MobEntity mob, ServerWorld world, long day, Random random) {
        List<EquipmentSlot> shuffled = new ArrayList<>(List.of(ARMOR_SLOTS));
        Collections.shuffle(shuffled, new java.util.Random(random.nextLong()));

        int minTotalPieces;
        int netheriteCount;
        int protLevel;
        if (day >= 80L) {
            minTotalPieces = 4;
            netheriteCount = 2;
            protLevel = 3;
        } else if (day >= 60L) {
            minTotalPieces = 2;
            netheriteCount = 2;
            protLevel = 2;
        } else if (day >= 40L) {
            minTotalPieces = 2;
            netheriteCount = 0;
            protLevel = 2;
        } else {
            minTotalPieces = 1;
            netheriteCount = 0;
            protLevel = 0;
        }

        for (int i = 0; i < minTotalPieces; i++) {
            EquipmentSlot slot = shuffled.get(i);
            boolean useNetherite = i < netheriteCount;
            Item armorItem = armorForSlot(slot, useNetherite);
            ItemStack piece = new ItemStack(armorItem);
            if (protLevel > 0) {
                applyEnchantment(world, piece, Enchantments.PROTECTION, protLevel);
            }
            mob.equipStack(slot, piece);
            mob.setEquipmentDropChance(slot, useNetherite ? 0.0F : 0.02F);
        }

        if (day >= 40L && !(mob instanceof AbstractSkeletonEntity) && mob.getMainHandStack().isEmpty()
                && random.nextFloat() < 0.40F) {
            mob.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
            mob.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.02F);
        }
    }

    private static Item armorForSlot(EquipmentSlot slot, boolean netherite) {
        return switch (slot) {
            case HEAD -> netherite ? Items.NETHERITE_HELMET : Items.DIAMOND_HELMET;
            case CHEST -> netherite ? Items.NETHERITE_CHESTPLATE : Items.DIAMOND_CHESTPLATE;
            case LEGS -> netherite ? Items.NETHERITE_LEGGINGS : Items.DIAMOND_LEGGINGS;
            default -> netherite ? Items.NETHERITE_BOOTS : Items.DIAMOND_BOOTS;
        };
    }

    private static void applyEnchantment(
            ServerWorld world,
            ItemStack stack,
            RegistryKey<Enchantment> key,
            int level
    ) {
        Registry<Enchantment> registry = world.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT);
        registry.getOptional(key).ifPresent(entry -> stack.addEnchantment(entry, level));
    }
}
