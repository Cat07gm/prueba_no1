package pruebano1.modid.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.world.DrafteaCasinoManager;
import pruebano1.modid.world.NpcMissionBriefingHelper;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Entidad personalizada del mod. */
public abstract class TonyCasinoNpcEntity extends PathAwareEntity implements GeoEntity {

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final Map<UUID, Long> lastTalkTickByPlayer = new HashMap<>();

    @Nullable
    private Vec3d homePos;
    private float homeYaw;
    private boolean casinoBound;

    protected TonyCasinoNpcEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
        this.experiencePoints = 0;
        this.setPersistent();
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (!this.isAlive() || (player.isSneaking() && player.isCreative())) {
            return super.interactMob(player, hand);
        }
        if (this.getWorld().isClient()) {
            return ActionResult.SUCCESS;
        }
        if (player instanceof ServerPlayerEntity serverPlayer) {
            if (this instanceof TonyFase2Entity) {
                pruebano1.modid.world.DungeonProgressionState.recordNpcDiscoveredForPlayer(serverPlayer, "entity_tony_fase2");
            }
            if (hand == Hand.MAIN_HAND && player.isSneaking()) {
                pruebano1.modid.world.DrafteaBountyManager.handleSneakInteract(serverPlayer, this);
                return ActionResult.SUCCESS;
            }
            long now = this.getWorld().getTime();
            Long prev = this.lastTalkTickByPlayer.get(player.getUuid());
            if (prev == null || (now - prev) >= 80L) {
                this.lastTalkTickByPlayer.put(player.getUuid(), now);
                NpcMissionBriefingHelper.handleCasinoNpcTalk(this, serverPlayer);
            }
        }
        return ActionResult.SUCCESS;
    }

    public static DefaultAttributeContainer.Builder createTonyNpcAttributes(boolean stationary) {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.MAX_HEALTH, 20.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, stationary ? 0.0D : 0.23D)
                .add(EntityAttributes.FOLLOW_RANGE, 16.0D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, stationary ? 1.0D : 0.3D);
    }

    protected abstract boolean isStationaryNpc();

    public void anchorAt(Vec3d pos, float yaw, boolean bindToCasino) {
        this.homePos = pos;
        this.homeYaw = yaw;
        this.casinoBound = bindToCasino;
        this.refreshPositionAndAngles(pos.x, pos.y, pos.z, yaw, 0.0F);
        this.setBodyYaw(yaw);
        this.prevBodyYaw = yaw;
        this.setHeadYaw(yaw);
        this.prevHeadYaw = yaw;
        this.setPersistent();
    }

    public void ensureDefaultHomeAnchored() {
        if (this.homePos == null) {
            this.homePos = this.getPos();
            this.homeYaw = this.getYaw();
        }
    }

    @Nullable
    public Vec3d getHomePos() {
        return this.homePos;
    }

    public float getHomeYaw() {
        return this.homeYaw;
    }

    public boolean isCasinoBound() {
        return this.casinoBound;
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        if (this.isStationaryNpc()) {
            this.ensureDefaultHomeAnchored();
            this.pinToHome();
        }
    }

    protected void pinToHome() {
        if (this.homePos == null) {
            return;
        }
        if (!this.getNavigation().isIdle()) {
            this.getNavigation().stop();
        }
        Vec3d vel = this.getVelocity();
        if (vel.x != 0.0 || vel.z != 0.0 || vel.y > 0.0) {
            this.setVelocity(0.0, Math.min(0.0, vel.y), 0.0);
        }
        double dx = this.getX() - this.homePos.x;
        double dz = this.getZ() - this.homePos.z;
        double dy = Math.abs(this.getY() - this.homePos.y);
        if ((dx * dx + dz * dz) > 0.0025 || dy > 1.25) {
            this.setPosition(this.homePos.x, this.homePos.y, this.homePos.z);
        }
        if (Math.abs(MathHelper.wrapDegrees(this.getYaw() - this.homeYaw)) > 0.01F) {
            this.setYaw(this.homeYaw);
        }
        this.prevYaw = this.homeYaw;
        if (Math.abs(MathHelper.wrapDegrees(this.bodyYaw - this.homeYaw)) > 0.01F) {
            this.setBodyYaw(this.homeYaw);
        }
        this.prevBodyYaw = this.homeYaw;
        if (Math.abs(MathHelper.wrapDegrees(this.headYaw - this.homeYaw)) > 0.01F) {
            this.setHeadYaw(this.homeYaw);
        }
        this.prevHeadYaw = this.homeYaw;
        if (Math.abs(this.getPitch()) > 0.01F) {
            this.setPitch(0.0F);
        }
        this.prevPitch = 0.0F;
    }

    @Override
    public void travel(Vec3d movementInput) {
        if (this.isStationaryNpc()) {
            super.travel(Vec3d.ZERO);
            return;
        }
        super.travel(movementInput);
    }

    @Override
    public boolean isPushable() {
        return !this.isStationaryNpc() && super.isPushable();
    }

    @Override
    protected void pushAway(Entity entity) {
        if (this.isStationaryNpc()) {
            return;
        }
        super.pushAway(entity);
    }

    @Override
    public void pushAwayFrom(Entity entity) {
        if (this.isStationaryNpc()) {
            return;
        }
        super.pushAwayFrom(entity);
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (source.isOf(DamageTypes.OUT_OF_WORLD) || source.isOf(DamageTypes.GENERIC_KILL)) {
            return super.damage(world, source, amount);
        }
        if (source.getAttacker() instanceof PlayerEntity player && player.isCreative()) {
            return super.damage(world, source, amount);
        }
        if (this instanceof TonyFase3Entity tony
                && (tony.getMotor().isActiveOverride() || world.getRegistryKey() == World.END)) {
            return false;
        }
        BlockPos pos = this.getBlockPos();
        if (this.isStationaryNpc() || this.casinoBound || DrafteaCasinoManager.isInSafeZone(world, pos)) {
            return false;
        }
        return super.damage(world, source, amount);
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    public boolean cannotDespawn() {
        return true;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_PLAYER_DEATH;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("CasinoBound", this.casinoBound);
        nbt.putFloat("HomeYaw", this.homeYaw);
        if (this.homePos != null) {
            nbt.putBoolean("HasHomePos", true);
            nbt.putDouble("HomeX", this.homePos.x);
            nbt.putDouble("HomeY", this.homePos.y);
            nbt.putDouble("HomeZ", this.homePos.z);
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.casinoBound = nbt.getBoolean("CasinoBound");
        this.homeYaw = nbt.getFloat("HomeYaw");
        if (nbt.getBoolean("HasHomePos")) {
            this.homePos = new Vec3d(
                    nbt.getDouble("HomeX"),
                    nbt.getDouble("HomeY"),
                    nbt.getDouble("HomeZ")
            );
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
