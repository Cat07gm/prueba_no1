package pruebano1.modid.entity;

import net.minecraft.entity.EntityData;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.IllagerEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.SpellcastingIllagerEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.MerchantEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.raid.RaiderEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;

import java.util.List;

/** Entidad personalizada del mod. */
public class HiplerEntity extends SpellcastingIllagerEntity {

    private static final DustParticleEffect CRIMSON_RALLY_DUST = new DustParticleEffect(0xA61C1C, 1.35F);

    private final ServerBossBar bossBar = new ServerBossBar(
            Text.literal("Hipler · Líder Mazi").formatted(Formatting.DARK_RED),
            BossBar.Color.RED,
            BossBar.Style.NOTCHED_10
    );

    private boolean guaranteedLootDropped = false;

    public HiplerEntity(EntityType<? extends SpellcastingIllagerEntity> entityType, World world) {
        super(entityType, world);
        this.experiencePoints = 65;
    }

    public static DefaultAttributeContainer.Builder createHiplerAttributes() {
        return HostileEntity.createHostileAttributes()
                .add(EntityAttributes.MAX_HEALTH, 240.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.34D)
                .add(EntityAttributes.ATTACK_DAMAGE, 9.0D)
                .add(EntityAttributes.ARMOR, 8.0D)
                .add(EntityAttributes.ARMOR_TOUGHNESS, 2.0D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 0.65D)
                .add(EntityAttributes.FOLLOW_RANGE, 42.0D);
    }

    @Override
    protected void initGoals() {
        super.initGoals();
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new SpellcastingIllagerEntity.LookAtTargetGoal());
        this.goalSelector.add(2, new SummonMazisGoal());
        this.goalSelector.add(3, new MeleeAttackGoal(this, 1.15D, false));
        this.goalSelector.add(5, new WanderAroundGoal(this, 0.72D));
        this.goalSelector.add(8, new LookAtEntityGoal(this, PlayerEntity.class, 10.0F, 1.0F));
        this.goalSelector.add(9, new LookAtEntityGoal(this, MobEntity.class, 8.0F));

        this.targetSelector.add(1, new RevengeGoal(this, RaiderEntity.class).setGroupRevenge());
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, PlayerEntity.class, true));
        this.targetSelector.add(3, new ActiveTargetGoal<>(this, MerchantEntity.class, false));
        this.targetSelector.add(3, new ActiveTargetGoal<>(this, IronGolemEntity.class, true));
        this.targetSelector.add(3, new ActiveTargetGoal<>(this, CharlieKirkAllyEntity.class, true));
        this.targetSelector.add(3, new ActiveTargetGoal<>(this, AmloAllyEntity.class, true));
    }

    @Override
    public EntityData initialize(
            ServerWorldAccess world,
            LocalDifficulty difficulty,
            SpawnReason spawnReason,
            @Nullable EntityData entityData
    ) {
        EntityData data = super.initialize(world, difficulty, spawnReason, entityData);
        if (this.getEquippedStack(EquipmentSlot.MAINHAND).isEmpty()) {
            this.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
        }
        return data;
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        this.bossBar.setPercent(Math.max(0.0F, Math.min(1.0F, this.getHealth() / this.getMaxHealth())));
        if (this.age % 60 == 0 && this.getTarget() != null) {
            List<IllagerEntity> allies = world.getEntitiesByClass(
                    IllagerEntity.class,
                    this.getBoundingBox().expand(18.0D),
                    mob -> mob != this && mob.isAlive()
            );
            for (IllagerEntity ally : allies) {
                ally.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 90, 0, true, false, true));
                ally.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 90, 0, true, false, true));
            }
        }
    }

    @Override
    public void onStartedTrackingBy(ServerPlayerEntity player) {
        super.onStartedTrackingBy(player);
        this.bossBar.addPlayer(player);
    }

    @Override
    public void onStoppedTrackingBy(ServerPlayerEntity player) {
        super.onStoppedTrackingBy(player);
        this.bossBar.removePlayer(player);
    }

    @Override
    public void onDeath(DamageSource damageSource) {
        if (!this.guaranteedLootDropped && this.getWorld() instanceof ServerWorld serverWorld) {
            this.guaranteedLootDropped = true;
            this.dropStack(serverWorld, new ItemStack(ModItem.DISCO_DE_PLATINO, 1));
            this.dropStack(serverWorld, new ItemStack(ModItem.EXPEDIENTE_CIFRADO_MAZI, 1));
            this.dropStack(serverWorld, new ItemStack(ModItem.CREDENCIAL_DIPLOMATICA, 1));
            this.dropStack(serverWorld, new ItemStack(ModBlocks.MERCANCIA, 2));
            int emeralds = 4 + this.random.nextInt(4);
            this.dropStack(serverWorld, new ItemStack(Items.EMERALD, emeralds));
        }
        this.bossBar.clearPlayers();
        super.onDeath(damageSource);
    }

    @Override
    public void remove(RemovalReason reason) {
        this.bossBar.clearPlayers();
        super.remove(reason);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("GuaranteedLootDropped", this.guaranteedLootDropped);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.guaranteedLootDropped = nbt.getBoolean("GuaranteedLootDropped");
    }

    @Override
    public void addBonusForWave(ServerWorld world, int wave, boolean unused) {
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENTITY_EVOKER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_EVOKER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_EVOKER_DEATH;
    }

    @Override
    public SoundEvent getCelebratingSound() {
        return SoundEvents.ENTITY_EVOKER_CELEBRATE;
    }

    @Override
    protected SoundEvent getCastSpellSound() {
        return SoundEvents.ENTITY_EVOKER_CAST_SPELL;
    }

    @Override
    public float getSoundPitch() {
        return 0.78F;
    }

    private final class SummonMazisGoal extends SpellcastingIllagerEntity.CastSpellGoal {

        @Override
        public boolean canStart() {
            if (!super.canStart()) {
                return false;
            }
            if (!(HiplerEntity.this.getWorld() instanceof ServerWorld sw)) {
                return false;
            }
            int nearbyMazis = sw.getEntitiesByClass(
                    IllagerEntity.class,
                    HiplerEntity.this.getBoundingBox().expand(28.0D),
                    mob -> mob != HiplerEntity.this && mob.isAlive()
            ).size();
            return nearbyMazis < 6;
        }

        @Override
        protected int getSpellTicks() {
            return 40;
        }

        @Override
        protected int startTimeDelay() {
            return 240;
        }

        @Override
        protected SoundEvent getSoundPrepare() {
            return SoundEvents.ENTITY_EVOKER_PREPARE_SUMMON;
        }

        @Override
        protected SpellcastingIllagerEntity.Spell getSpell() {
            return SpellcastingIllagerEntity.Spell.SUMMON_VEX;
        }

        @Override
        protected void castSpell() {
            if (!(HiplerEntity.this.getWorld() instanceof ServerWorld sw)) {
                return;
            }
            LivingEntity target = HiplerEntity.this.getTarget();
            sw.spawnParticles(
                    CRIMSON_RALLY_DUST,
                    HiplerEntity.this.getX(),
                    HiplerEntity.this.getBodyY(0.65D),
                    HiplerEntity.this.getZ(),
                    20, 0.65D, 0.75D, 0.65D, 0.03D
            );
            sw.spawnParticles(
                    ParticleTypes.LARGE_SMOKE,
                    HiplerEntity.this.getX(),
                    HiplerEntity.this.getBodyY(0.5D),
                    HiplerEntity.this.getZ(),
                    12, 0.55D, 0.5D, 0.55D, 0.02D
            );

            EntityType<?>[] summons = { EntityType.PILLAGER, EntityType.VINDICATOR };
            for (EntityType<?> type : summons) {
                double angle = HiplerEntity.this.random.nextDouble() * Math.PI * 2.0D;
                double dist = 2.0D + HiplerEntity.this.random.nextDouble() * 2.2D;
                int sx = (int) Math.round(HiplerEntity.this.getX() + Math.cos(angle) * dist);
                int sz = (int) Math.round(HiplerEntity.this.getZ() + Math.sin(angle) * dist);
                int topY = sw.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, sx, sz);
                int sy = Math.abs(topY - HiplerEntity.this.getBlockY()) <= 5 ? topY : HiplerEntity.this.getBlockY();

                if (type.create(sw, SpawnReason.MOB_SUMMONED) instanceof MobEntity mob) {
                    mob.refreshPositionAndAngles(sx + 0.5D, sy, sz + 0.5D, HiplerEntity.this.getYaw(), 0.0F);
                    if (mob instanceof RaiderEntity raider) {
                        raider.setAbleToJoinRaid(false);
                    }
                    mob.initialize(sw, sw.getLocalDifficulty(new BlockPos(sx, sy, sz)), SpawnReason.MOB_SUMMONED, null);
                    if (target != null) {
                        mob.setTarget(target);
                    }
                    sw.spawnEntityAndPassengers(mob);
                    sw.spawnParticles(ParticleTypes.POOF, sx + 0.5D, sy + 0.8D, sz + 0.5D, 8, 0.3D, 0.4D, 0.3D, 0.02D);
                }
            }
        }
    }
}
