package pruebano1.modid.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.MovementType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModSounds;

import java.util.UUID;

/**
 * Ballenita colosal del End del tamaño de una isla completa.
 * Estrictamente pacífica: nunca rompe bloques ni inflige daño.
 * Navega exclusivamente por el vacío abierto esquivando islas de piedra del End
 * y de vez en cuando se acerca con curiosidad a los jugadores.
 */
public class EndWhaleEntity extends MobEntity {

    private static final TrackedData<Float> WHALE_SCALE = DataTracker.registerData(
            EndWhaleEntity.class, TrackedDataHandlerRegistry.FLOAT
    );
    private static final TrackedData<Float> BODY_PITCH = DataTracker.registerData(
            EndWhaleEntity.class, TrackedDataHandlerRegistry.FLOAT
    );
    private static final TrackedData<Float> BODY_ROLL = DataTracker.registerData(
            EndWhaleEntity.class, TrackedDataHandlerRegistry.FLOAT
    );
    private static final TrackedData<Float> TURN_FLEX = DataTracker.registerData(
            EndWhaleEntity.class, TrackedDataHandlerRegistry.FLOAT
    );
    private static final TrackedData<Float> HEAD_YAW_OFFSET = DataTracker.registerData(
            EndWhaleEntity.class, TrackedDataHandlerRegistry.FLOAT
    );
    private static final TrackedData<Float> PITCH_LEAD = DataTracker.registerData(
            EndWhaleEntity.class, TrackedDataHandlerRegistry.FLOAT
    );
    private static final TrackedData<Float> SWIM_EFFORT = DataTracker.registerData(
            EndWhaleEntity.class, TrackedDataHandlerRegistry.FLOAT
    );

    private double cruiseY = Double.NaN;
    private double altitudeTargetY = Double.NaN;
    private int altitudeBand = 1;
    private int altitudeChangeTimer = 240;
    private float headingRad = 0.0F;
    private float turnRate = 0.0020F;
    private double cruiseSpeed = 0.14D;
    private int headingChangeTimer = 0;
    private int ambientSoundCooldown = 140;
    private int closePresenceSoundCooldown = 0;
    private int probeCooldown = 0;
    private boolean avoidingObstacle = false;
    private int obstacleAvoidTicks = 0;

    private int curiosityCooldown = 260;
    private int curiosityTicksRemaining = 0;
    private int curiosityPassMode = 0;
    @Nullable
    private UUID curiousPlayerUuid = null;

    // Cadena de retraso espinal en cliente para propagar subidas y bajadas desde la cabeza hacia la cola
    private boolean spineHistoryInitialized = false;
    private float prevSegPitch1 = 0.0F;
    private float prevSegPitch2 = 0.0F;
    private float prevSegPitch3 = 0.0F;
    private float prevSegPitch4 = 0.0F;
    private float segPitch1 = 0.0F;
    private float segPitch2 = 0.0F;
    private float segPitch3 = 0.0F;
    private float segPitch4 = 0.0F;

    public EndWhaleEntity(EntityType<? extends MobEntity> entityType, World world) {
        super(entityType, world);
        this.setNoGravity(true);
        this.noClip = true;
        this.experiencePoints = 15;
    }

    public static DefaultAttributeContainer.Builder createEndWhaleAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.MAX_HEALTH, 240.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.15D)
                .add(EntityAttributes.FLYING_SPEED, 0.15D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(EntityAttributes.FOLLOW_RANGE, 96.0D);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(WHALE_SCALE, 1.0F);
        builder.add(BODY_PITCH, 0.0F);
        builder.add(BODY_ROLL, 0.0F);
        builder.add(TURN_FLEX, 0.0F);
        builder.add(HEAD_YAW_OFFSET, 0.0F);
        builder.add(PITCH_LEAD, 0.0F);
        builder.add(SWIM_EFFORT, 1.0F);
    }

    @Override
    protected void initGoals() {
        // Ballenita 100% pacífica e inofensiva: sin metas de ataque.
    }

    public float getWhaleScale() {
        return MathHelper.clamp(this.dataTracker.get(WHALE_SCALE), 0.80F, 1.35F);
    }

    public void setWhaleScale(float scale) {
        this.dataTracker.set(WHALE_SCALE, MathHelper.clamp(scale, 0.80F, 1.35F));
    }

    public float getBodyPitch() {
        return this.dataTracker.get(BODY_PITCH);
    }

    public float getBodyRoll() {
        return this.dataTracker.get(BODY_ROLL);
    }

    public float getTurnFlex() {
        return this.dataTracker.get(TURN_FLEX);
    }

    public float getHeadYawOffset() {
        return this.dataTracker.get(HEAD_YAW_OFFSET);
    }

    public float getPitchLead() {
        return this.dataTracker.get(PITCH_LEAD);
    }

    public float getSwimEffort() {
        return MathHelper.clamp(this.dataTracker.get(SWIM_EFFORT), 0.85F, 1.85F);
    }

    public float getSegPitch1(float tickDelta) {
        return MathHelper.lerp(tickDelta, this.prevSegPitch1, this.segPitch1);
    }

    public float getSegPitch2(float tickDelta) {
        return MathHelper.lerp(tickDelta, this.prevSegPitch2, this.segPitch2);
    }

    public float getSegPitch3(float tickDelta) {
        return MathHelper.lerp(tickDelta, this.prevSegPitch3, this.segPitch3);
    }

    public float getSegPitch4(float tickDelta) {
        return MathHelper.lerp(tickDelta, this.prevSegPitch4, this.segPitch4);
    }

    public void configureSpawn(double cruiseY, float headingRad, float scale) {
        this.cruiseY = MathHelper.clamp(cruiseY, 8.0D, 146.0D);
        this.altitudeTargetY = this.cruiseY;
        this.altitudeBand = this.cruiseY < 32.0D ? 0 : (this.cruiseY > 92.0D ? 2 : 1);
        this.altitudeChangeTimer = 220 + this.random.nextInt(180);
        this.headingRad = wrapRadians(headingRad);
        this.turnRate = (this.random.nextBoolean() ? 1.0F : -1.0F) * (0.0012F + this.random.nextFloat() * 0.0020F);
        this.cruiseSpeed = 0.14D + this.random.nextDouble() * 0.045D;
        this.headingChangeTimer = 240 + this.random.nextInt(180);
        this.curiosityCooldown = 180 + this.random.nextInt(180);
        this.ambientSoundCooldown = 50 + this.random.nextInt(70);
        setWhaleScale(scale);

        float deg = (float) Math.toDegrees(this.headingRad);
        this.setYaw(deg);
        this.prevYaw = deg;
        this.setBodyYaw(deg);
        this.prevBodyYaw = deg;
        this.setHeadYaw(deg);
        this.prevHeadYaw = deg;
    }

    @Override
    public void tick() {
        this.noClip = true;
        this.setNoGravity(true);
        super.tick();
        if (this.getWorld().isClient()) {
            float currentBodyPitch = getBodyPitch();
            if (!this.spineHistoryInitialized) {
                this.spineHistoryInitialized = true;
                this.prevSegPitch1 = currentBodyPitch;
                this.prevSegPitch2 = currentBodyPitch;
                this.prevSegPitch3 = currentBodyPitch;
                this.prevSegPitch4 = currentBodyPitch;
                this.segPitch1 = currentBodyPitch;
                this.segPitch2 = currentBodyPitch;
                this.segPitch3 = currentBodyPitch;
                this.segPitch4 = currentBodyPitch;
            } else {
                this.prevSegPitch1 = this.segPitch1;
                this.prevSegPitch2 = this.segPitch2;
                this.prevSegPitch3 = this.segPitch3;
                this.prevSegPitch4 = this.segPitch4;
                this.segPitch1 = MathHelper.lerp(0.11F, this.segPitch1, currentBodyPitch);
                this.segPitch2 = MathHelper.lerp(0.095F, this.segPitch2, this.segPitch1);
                this.segPitch3 = MathHelper.lerp(0.085F, this.segPitch3, this.segPitch2);
                this.segPitch4 = MathHelper.lerp(0.075F, this.segPitch4, this.segPitch3);
            }

            if (this.isAlive() && this.age % 8 == 0) {
                double rx = (this.random.nextDouble() - 0.5D) * 136.0D;
                double ry = (this.random.nextDouble() - 0.5D) * 28.0D;
                double rz = (this.random.nextDouble() - 0.5D) * 136.0D;
                this.getWorld().addParticle(
                        this.random.nextInt(3) == 0 ? ParticleTypes.END_ROD : ParticleTypes.PORTAL,
                        this.getX() + rx,
                        this.getY() + 6.0D + ry,
                        this.getZ() + rz,
                        0.0D, 0.015D, 0.0D
                );
            }
        }
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        if (Double.isNaN(this.cruiseY)) {
            this.cruiseY = MathHelper.clamp(this.getY(), 8.0D, 146.0D);
        }
        if (Double.isNaN(this.altitudeTargetY)) {
            this.altitudeTargetY = this.cruiseY;
            this.altitudeBand = this.cruiseY < 32.0D ? 0 : (this.cruiseY > 92.0D ? 2 : 1);
        }

        ServerPlayerEntity nearestPlayer = null;
        double nearestDistSq = Double.MAX_VALUE;
        for (ServerPlayerEntity sp : world.getPlayers()) {
            if (sp.isSpectator()) {
                continue;
            }
            double dSq = sp.squaredDistanceTo(this);
            if (dSq < nearestDistSq) {
                nearestDistSq = dSq;
                nearestPlayer = sp;
            }
        }

        if (!this.isPersistent() && (nearestPlayer == null || nearestDistSq > 760.0D * 760.0D)) {
            this.discard();
            return;
        }

        // Sonda espacial ligera cada 10 ticks en chunks ya cargados: garantiza no atravesar islas del End.
        if (this.probeCooldown > 0) {
            this.probeCooldown--;
        } else {
            this.probeCooldown = 10;
            evaluateVoidObstacles(world);
        }

        if (this.obstacleAvoidTicks > 0) {
            this.obstacleAvoidTicks--;
            if (this.obstacleAvoidTicks == 0) {
                this.avoidingObstacle = false;
            }
        }

        if (this.closePresenceSoundCooldown > 0) {
            this.closePresenceSoundCooldown--;
        }

        // Curiosidad ocasional muy cercana hacia un jugador, pasando por arriba, por debajo de islas o de costado.
        ServerPlayerEntity curiousTarget = resolveCuriousTarget(world);
        double desiredSpeed = this.cruiseSpeed;
        float desiredHeadOffset = 0.0F;

        if (!this.avoidingObstacle && curiousTarget != null) {
            double dxP = curiousTarget.getX() - this.getX();
            double dzP = curiousTarget.getZ() - this.getZ();
            double horizDistSq = dxP * dxP + dzP * dzP;

            double desiredStandoff = switch (this.curiosityPassMode) {
                case 0 -> 28.0D;
                case 1 -> 34.0D;
                default -> 48.0D;
            };

            if (horizDistSq > desiredStandoff * desiredStandoff) {
                double dist = Math.sqrt(horizDistSq);
                double standoffX = curiousTarget.getX() - (dxP / dist) * desiredStandoff;
                double standoffZ = curiousTarget.getZ() - (dzP / dist) * desiredStandoff;
                float toStandoff = (float) MathHelper.atan2(-(standoffX - this.getX()), standoffZ - this.getZ());
                float diff = wrapRadians(toStandoff - this.headingRad);
                this.turnRate = MathHelper.clamp(diff * 0.017F, -0.0095F, 0.0095F);
            } else {
                // Desfila muy cerca rodeando despacio con presencia imponente.
                float tangent = (float) MathHelper.atan2(-dxP, dzP) + 1.48F;
                float diff = wrapRadians(tangent - this.headingRad);
                this.turnRate = MathHelper.clamp(diff * 0.014F, -0.0085F, 0.0085F);
            }

            double prefY = switch (this.curiosityPassMode) {
                case 0 -> MathHelper.clamp(curiousTarget.getY() + 30.0D, 32.0D, 148.0D);
                case 1 -> MathHelper.clamp(curiousTarget.getY() - 32.0D, 8.0D, 42.0D);
                default -> MathHelper.clamp(curiousTarget.getY() + 8.0D, 14.0D, 136.0D);
            };
            this.altitudeTargetY = prefY;
            this.cruiseY = MathHelper.lerp(0.032D, this.cruiseY, prefY);

            if (horizDistSq < 155.0D * 155.0D) {
                desiredSpeed = 0.095D;
                float toPlayer = (float) MathHelper.atan2(-dxP, dzP);
                desiredHeadOffset = MathHelper.clamp(wrapRadians(toPlayer - this.headingRad) * 0.65F, -0.42F, 0.42F);

                if (horizDistSq < 115.0D * 115.0D && this.closePresenceSoundCooldown == 0) {
                    this.closePresenceSoundCooldown = 170 + this.random.nextInt(60);
                    world.playSound(
                            null,
                            this.getX(), this.getY(), this.getZ(),
                            ModSounds.END_WHALE_MEGALOPHOBIA_RUMBLE,
                            SoundCategory.AMBIENT,
                            2.15F,
                            0.82F + this.random.nextFloat() * 0.14F
                    );
                    world.playSound(
                            null,
                            this.getX(), this.getY(), this.getZ(),
                            ModSounds.END_WHALE_SONG,
                            SoundCategory.AMBIENT,
                            2.25F,
                            0.78F + this.random.nextFloat() * 0.14F
                    );
                }
            }
        } else if (!this.avoidingObstacle) {
            if (this.headingChangeTimer > 0) {
                this.headingChangeTimer--;
            } else {
                this.headingChangeTimer = 240 + this.random.nextInt(220);
                this.turnRate = (this.random.nextFloat() - 0.5F) * 0.0068F;
                this.cruiseSpeed = 0.14D + this.random.nextDouble() * 0.045D;
            }

            // Alterna activamente entre profundidades bajo las islas (Y 8-24) y cielo alto (Y 106-146)
            if (this.altitudeChangeTimer > 0) {
                this.altitudeChangeTimer--;
            } else {
                this.altitudeChangeTimer = 280 + this.random.nextInt(240);
                int nextBand;
                if (this.altitudeBand == 0) {
                    nextBand = this.random.nextFloat() < 0.72F ? 2 : 1;
                } else if (this.altitudeBand == 2) {
                    nextBand = this.random.nextFloat() < 0.72F ? 0 : 1;
                } else {
                    nextBand = this.random.nextBoolean() ? 0 : 2;
                }
                this.altitudeBand = nextBand;
                this.altitudeTargetY = switch (nextBand) {
                    case 0 -> 8.0D + this.random.nextDouble() * 16.0D;
                    case 2 -> 106.0D + this.random.nextDouble() * 40.0D;
                    default -> 50.0D + this.random.nextDouble() * 24.0D;
                };
                playDiveClimbCall(world);
            }
            this.cruiseY = MathHelper.lerp(0.018D, this.cruiseY, this.altitudeTargetY);

            // Si se aleja demasiado de la zona activa, vuelve en un arco amplio por el vacío.
            if (nearestPlayer != null && nearestDistSq > 440.0D * 440.0D) {
                double dx = nearestPlayer.getX() - this.getX();
                double dz = nearestPlayer.getZ() - this.getZ();
                float desired = (float) MathHelper.atan2(-dx, dz) + 0.55F;
                float diff = wrapRadians(desired - this.headingRad);
                this.turnRate = MathHelper.clamp(diff * 0.013F, -0.0080F, 0.0080F);
            }
        }

        this.headingRad = wrapRadians(this.headingRad + this.turnRate);

        double phase = (this.age + (this.getId() * 23)) * 0.013D;
        double targetY = this.cruiseY + Math.sin(phase) * 8.5D;
        double maxClimb = this.avoidingObstacle ? 0.22D : 0.145D;
        double vy = MathHelper.clamp((targetY - this.getY()) * 0.042D, -maxClimb, maxClimb);
        double vx = -Math.sin(this.headingRad) * desiredSpeed;
        double vz = Math.cos(this.headingRad) * desiredSpeed;

        this.setVelocity(vx, vy, vz);

        float targetYaw = (float) Math.toDegrees(this.headingRad);
        this.setYaw(targetYaw);
        this.setBodyYaw(targetYaw);
        this.setHeadYaw(targetYaw);
        this.fallDistance = 0.0F;

        // Suavizado de inclinación vertical con anticipación de cabeza, alabeo en giro y esfuerzo de nado.
        float currentPitch = getBodyPitch();
        float targetPitch = MathHelper.clamp((float) (vy / Math.max(0.08D, desiredSpeed)) * 0.52F, -0.46F, 0.46F);
        float nextPitch = MathHelper.lerp(0.065F, currentPitch, targetPitch);
        float targetPitchLead = MathHelper.clamp(
                (targetPitch - currentPitch) * 1.85F + MathHelper.clamp((float) (vy * 1.4D), -0.22F, 0.22F),
                -0.42F,
                0.42F
        );
        float targetSwimEffort = 1.0F + Math.min(0.65F, (float) Math.abs(vy) * 4.5F);
        float targetRoll = MathHelper.clamp(-this.turnRate * 24.0F, -0.26F, 0.26F);
        float targetFlex = MathHelper.clamp(this.turnRate * 26.0F, -0.28F, 0.28F);

        float pitchLead = MathHelper.lerp(0.12F, getPitchLead(), targetPitchLead);
        float swimEffort = MathHelper.lerp(0.08F, getSwimEffort(), targetSwimEffort);
        float bodyRoll = MathHelper.lerp(0.08F, getBodyRoll(), targetRoll);
        float turnFlex = MathHelper.lerp(0.08F, getTurnFlex(), targetFlex);
        float headYaw = MathHelper.lerp(0.06F, getHeadYawOffset(), desiredHeadOffset);

        if (Math.abs(nextPitch - currentPitch) > 0.012F) this.dataTracker.set(BODY_PITCH, nextPitch);
        if (Math.abs(pitchLead - getPitchLead()) > 0.012F) this.dataTracker.set(PITCH_LEAD, pitchLead);
        if (Math.abs(swimEffort - getSwimEffort()) > 0.012F) this.dataTracker.set(SWIM_EFFORT, swimEffort);
        if (Math.abs(bodyRoll - getBodyRoll()) > 0.012F) this.dataTracker.set(BODY_ROLL, bodyRoll);
        if (Math.abs(turnFlex - getTurnFlex()) > 0.012F) this.dataTracker.set(TURN_FLEX, turnFlex);
        if (Math.abs(headYaw - getHeadYawOffset()) > 0.012F) this.dataTracker.set(HEAD_YAW_OFFSET, headYaw);

        // Cantos profundos en capas audibles desde gran distancia para generar presencia de megalofobia.
        if (this.ambientSoundCooldown > 0) {
            this.ambientSoundCooldown--;
        } else {
            this.ambientSoundCooldown = 190 + this.random.nextInt(170);
            world.playSound(
                    null,
                    this.getX(), this.getY(), this.getZ(),
                    ModSounds.END_WHALE_SONG,
                    SoundCategory.AMBIENT,
                    2.45F,
                    0.78F + this.random.nextFloat() * 0.26F
            );
            if (this.random.nextFloat() < 0.70F) {
                world.playSound(
                        null,
                        this.getX(), this.getY(), this.getZ(),
                        ModSounds.END_WHALE_DEEP_CALL,
                        SoundCategory.AMBIENT,
                        1.95F,
                        0.76F + this.random.nextFloat() * 0.20F
                );
            }
            if (this.random.nextFloat() < 0.45F) {
                world.playSound(
                        null,
                        this.getX(), this.getY(), this.getZ(),
                        ModSounds.END_WHALE_VOID_ECHO,
                        SoundCategory.AMBIENT,
                        1.65F,
                        0.80F + this.random.nextFloat() * 0.22F
                );
            }
            if (this.random.nextFloat() < 0.35F) {
                world.playSound(
                        null,
                        this.getX(), this.getY(), this.getZ(),
                        ModSounds.END_WHALE_MEGALOPHOBIA_RUMBLE,
                        SoundCategory.AMBIENT,
                        1.75F,
                        0.78F + this.random.nextFloat() * 0.18F
                );
            }
        }
    }

    private void playDiveClimbCall(ServerWorld world) {
        world.playSound(
                null,
                this.getX(), this.getY(), this.getZ(),
                ModSounds.END_WHALE_DEEP_CALL,
                SoundCategory.AMBIENT,
                2.10F,
                0.78F + this.random.nextFloat() * 0.16F
        );
        world.playSound(
                null,
                this.getX(), this.getY(), this.getZ(),
                ModSounds.END_WHALE_MEGALOPHOBIA_RUMBLE,
                SoundCategory.AMBIENT,
                1.80F,
                0.82F + this.random.nextFloat() * 0.14F
        );
    }

    @Nullable
    private ServerPlayerEntity resolveCuriousTarget(ServerWorld world) {
        if (this.curiosityTicksRemaining > 0) {
            this.curiosityTicksRemaining--;
            if (this.curiousPlayerUuid != null) {
                Entity ent = world.getEntity(this.curiousPlayerUuid);
                if (ent instanceof ServerPlayerEntity sp
                        && sp.isAlive()
                        && !sp.isSpectator()
                        && sp.squaredDistanceTo(this) <= 390.0D * 390.0D) {
                    return sp;
                }
            }
            this.curiosityTicksRemaining = 0;
            this.curiousPlayerUuid = null;
            this.curiosityCooldown = 560 + this.random.nextInt(540);
            return null;
        }

        if (this.curiosityCooldown > 0) {
            this.curiosityCooldown--;
            return null;
        }

        ServerPlayerEntity candidate = null;
        double bestDistSq = 360.0D * 360.0D;
        for (ServerPlayerEntity sp : world.getPlayers()) {
            if (!sp.isAlive() || sp.isSpectator()) {
                continue;
            }
            double dSq = sp.squaredDistanceTo(this);
            if (dSq < bestDistSq) {
                bestDistSq = dSq;
                candidate = sp;
            }
        }
        if (candidate != null) {
            this.curiousPlayerUuid = candidate.getUuid();
            this.curiosityTicksRemaining = 680 + this.random.nextInt(320);
            this.curiosityCooldown = 560 + this.random.nextInt(540);
            float modeRoll = this.random.nextFloat();
            this.curiosityPassMode = modeRoll < 0.45F ? 0 : (modeRoll < 0.80F ? 1 : 2);
            world.playSound(
                    null,
                    this.getX(), this.getY(), this.getZ(),
                    ModSounds.END_WHALE_SONG,
                    SoundCategory.AMBIENT,
                    2.45F,
                    0.88F + this.random.nextFloat() * 0.16F
            );
            world.playSound(
                    null,
                    this.getX(), this.getY(), this.getZ(),
                    ModSounds.END_WHALE_VOID_ECHO,
                    SoundCategory.AMBIENT,
                    1.65F,
                    0.85F + this.random.nextFloat() * 0.16F
            );
            return candidate;
        }
        this.curiosityCooldown = 260;
        return null;
    }

    private void evaluateVoidObstacles(ServerWorld world) {
        double x = this.getX();
        double y = this.getY();
        double z = this.getZ();

        double fx = -Math.sin(this.headingRad);
        double fz = Math.cos(this.headingRad);

        double leftAng = this.headingRad - 0.58F;
        double rightAng = this.headingRad + 0.58F;
        double lWingAng = this.headingRad - (float) (Math.PI * 0.5D);
        double rWingAng = this.headingRad + (float) (Math.PI * 0.5D);

        boolean centerBlocked = hasSolidColumnAt(world, x, y, z, 19);
        boolean fwdNearBlocked = hasSolidColumnAt(world, x + fx * 66.0D, y, z + fz * 66.0D, 17);
        boolean fwdFarBlocked = hasSolidColumnAt(world, x + fx * 118.0D, y, z + fz * 118.0D, 14);
        boolean leftBlocked = hasSolidColumnAt(world, x - Math.sin(leftAng) * 86.0D, y, z + Math.cos(leftAng) * 86.0D, 14)
                || hasSolidColumnAt(world, x - Math.sin(lWingAng) * 78.0D, y, z + Math.cos(lWingAng) * 78.0D, 10);
        boolean rightBlocked = hasSolidColumnAt(world, x - Math.sin(rightAng) * 86.0D, y, z + Math.cos(rightAng) * 86.0D, 14)
                || hasSolidColumnAt(world, x - Math.sin(rWingAng) * 78.0D, y, z + Math.cos(rWingAng) * 78.0D, 10);

        if (!centerBlocked && !fwdNearBlocked && !fwdFarBlocked && !leftBlocked && !rightBlocked) {
            return;
        }

        this.avoidingObstacle = true;
        this.obstacleAvoidTicks = 50;

        // Desvía suavemente hacia el lado del vacío que esté libre.
        if (leftBlocked && !rightBlocked) {
            this.turnRate = 0.0135F;
        } else if (rightBlocked && !leftBlocked) {
            this.turnRate = -0.0135F;
        } else {
            this.turnRate = (this.turnRate >= 0.0F ? 0.0145F : -0.0145F);
        }

        // Si hay masa sólida cerca del frente o centro, ajusta altura hacia cielo abierto superior o abismo inferior.
        if (centerBlocked || fwdNearBlocked) {
            this.curiosityTicksRemaining = Math.min(this.curiosityTicksRemaining, 60);
            if (y >= 52.0D) {
                double highY = Math.max(this.cruiseY, 114.0D + this.random.nextDouble() * 24.0D);
                this.cruiseY = highY;
                this.altitudeTargetY = highY;
                this.altitudeBand = 2;
            } else {
                double lowY = Math.min(this.cruiseY, 10.0D + this.random.nextDouble() * 12.0D);
                this.cruiseY = lowY;
                this.altitudeTargetY = lowY;
                this.altitudeBand = 0;
            }
        }
    }

    public static boolean isOpenVoidArea(ServerWorld world, double cx, double cy, double cz, int hRadius, int vRadius) {
        double diag = hRadius * 0.72D;
        double[][] offsets = {
                {0.0D, 0.0D},
                {hRadius, 0.0D}, {-hRadius, 0.0D}, {0.0D, hRadius}, {0.0D, -hRadius},
                {diag, diag}, {diag, -diag}, {-diag, diag}, {-diag, -diag}
        };
        int[] yOffsets = {-vRadius, 0, vRadius};
        BlockPos.Mutable mutable = new BlockPos.Mutable();
        for (double[] off : offsets) {
            int bx = MathHelper.floor(cx + off[0]);
            int bz = MathHelper.floor(cz + off[1]);
            if (!world.isChunkLoaded(bx >> 4, bz >> 4)) {
                return false;
            }
            for (int dy : yOffsets) {
                int by = MathHelper.clamp(MathHelper.floor(cy + dy), world.getBottomY() + 1, world.getTopYInclusive() - 1);
                mutable.set(bx, by, bz);
                if (!world.getBlockState(mutable).isAir()) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean hasSolidColumnAt(ServerWorld world, double x, double y, double z, int vHalf) {
        int bx = MathHelper.floor(x);
        int bz = MathHelper.floor(z);
        if (!world.isChunkLoaded(bx >> 4, bz >> 4)) {
            return false;
        }
        int baseY = MathHelper.floor(y);
        int[] ys = {baseY - vHalf, baseY, baseY + vHalf};
        BlockPos.Mutable mutable = new BlockPos.Mutable();
        for (int by : ys) {
            if (by <= world.getBottomY() || by >= world.getTopYInclusive()) {
                continue;
            }
            mutable.set(bx, by, bz);
            if (!world.getBlockState(mutable).isAir()) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasSolidBlockAt(ServerWorld world, double x, double y, double z) {
        int bx = MathHelper.floor(x);
        int bz = MathHelper.floor(z);
        if (!world.isChunkLoaded(bx >> 4, bz >> 4)) {
            return false;
        }
        int by = MathHelper.clamp(MathHelper.floor(y), world.getBottomY() + 1, world.getTopYInclusive() - 1);
        return !world.getBlockState(new BlockPos(bx, by, bz)).isAir();
    }

    @Override
    public void travel(Vec3d movementInput) {
        if (this.isLogicalSideForUpdatingMovement()) {
            this.move(MovementType.SELF, this.getVelocity());
        }
    }

    @Override
    public boolean isInsideWall() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushAway(Entity entity) {
    }

    @Override
    public void pushAwayFrom(Entity entity) {
    }

    @Override
    public boolean isFireImmune() {
        return true;
    }

    @Override
    public boolean isImmuneToExplosion(Explosion explosion) {
        return true;
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (source.isOf(DamageTypes.IN_WALL)
                || source.isOf(DamageTypes.FALL)
                || source.isOf(DamageTypes.DROWN)
                || source.isOf(DamageTypes.CRAMMING)
                || source.isOf(DamageTypes.OUT_OF_WORLD)
                || source.isOf(DamageTypes.FREEZE)
                || source.isOf(DamageTypes.IN_FIRE)
                || source.isOf(DamageTypes.ON_FIRE)
                || source.isOf(DamageTypes.LAVA)
                || source.isOf(DamageTypes.FLY_INTO_WALL)) {
            return false;
        }
        return super.damage(world, source, amount);
    }

    @Override
    public boolean shouldRender(double distance) {
        return distance < 896.0D * 896.0D;
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return !this.isPersistent() && distanceSquared > 760.0D * 760.0D;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_ELDER_GUARDIAN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_ELDER_GUARDIAN_DEATH;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putFloat("WhaleScale", this.getWhaleScale());
        if (!Double.isNaN(this.cruiseY)) {
            nbt.putDouble("CruiseY", this.cruiseY);
        }
        nbt.putFloat("HeadingRad", this.headingRad);
        nbt.putFloat("TurnRate", this.turnRate);
        nbt.putDouble("CruiseSpeed", this.cruiseSpeed);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("WhaleScale")) {
            setWhaleScale(nbt.getFloat("WhaleScale"));
        }
        if (nbt.contains("CruiseY")) {
            this.cruiseY = nbt.getDouble("CruiseY");
        }
        if (nbt.contains("HeadingRad")) {
            this.headingRad = wrapRadians(nbt.getFloat("HeadingRad"));
        }
        if (nbt.contains("TurnRate")) {
            this.turnRate = nbt.getFloat("TurnRate");
        }
        if (nbt.contains("CruiseSpeed")) {
            this.cruiseSpeed = MathHelper.clamp(nbt.getDouble("CruiseSpeed"), 0.08D, 0.25D);
        }
    }

    private static float wrapRadians(float rad) {
        float twoPi = (float) (Math.PI * 2.0D);
        float r = rad % twoPi;
        if (r >= (float) Math.PI) r -= twoPi;
        if (r < -(float) Math.PI) r += twoPi;
        return r;
    }
}
