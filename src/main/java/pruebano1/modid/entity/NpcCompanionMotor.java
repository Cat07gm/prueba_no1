package pruebano1.modid.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModSounds;
import pruebano1.modid.world.AntiLonTerryDungeonManager;
import pruebano1.modid.world.StoryNpcManager;
import pruebano1.modid.world.WhiteHousePrisonManager;

import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Motor compartido de seguimiento, paseo, espera y regreso al Lobby para NPCs de historia. */
public final class NpcCompanionMotor {

    public static final int MODE_HOME_DEFAULT = 0;
    public static final int MODE_FOLLOW = 1;
    public static final int MODE_WANDER = 2;
    public static final int MODE_STAY = 3;
    public static final int MODE_LOBBY = 4;

    private static final Map<UUID, FollowTrack> FOLLOW_TRACKS = new ConcurrentHashMap<>();

    private static final class FollowTrack {
        @Nullable
        RegistryKey<World> lastWorldKey = null;
        int lastCx = 0;
        int lastCz = 0;
        @Nullable
        UUID followedUuid = null;
        @Nullable
        ServerWorld forcedWorld = null;
        int forcedCx = 0;
        int forcedCz = 0;
        int recoveryAttempts = 0;

        void recordLoaded(PathAwareEntity entity, @Nullable UUID followedUuid) {
            this.lastWorldKey = entity.getWorld().getRegistryKey();
            this.lastCx = entity.getChunkPos().x;
            this.lastCz = entity.getChunkPos().z;
            this.followedUuid = followedUuid;
        }

        void releaseForced() {
            if (this.forcedWorld != null) {
                this.forcedWorld.setChunkForced(this.forcedCx, this.forcedCz, false);
                this.forcedWorld = null;
            }
            this.recoveryAttempts = 0;
        }
    }

    private int mode = MODE_HOME_DEFAULT;
    @Nullable
    private UUID followedUuid = null;
    private String followedName = "";
    @Nullable
    private Vec3d anchorPos = null;
    private float anchorYaw = 0.0F;
    @Nullable
    private Vec3d wanderTarget = null;
    private int wanderCooldown = 20;
    private int combatCooldown = 0;
    private int supportCooldown = 40;

    public boolean isActiveOverride() {
        return this.mode != MODE_HOME_DEFAULT;
    }

    public int getMode() {
        return this.mode;
    }

    @Nullable
    public UUID getFollowedUuid() {
        return this.followedUuid;
    }

    public String getFollowedName() {
        return this.followedName == null ? "" : this.followedName;
    }

    public boolean isFollowing(@Nullable ServerPlayerEntity player) {
        return player != null
                && this.mode == MODE_FOLLOW
                && player.getUuid().equals(this.followedUuid);
    }

    public void resetToDefaultHome(@Nullable UUID selfUuid) {
        this.mode = MODE_HOME_DEFAULT;
        this.followedUuid = null;
        this.followedName = "";
        this.wanderTarget = null;
        this.anchorPos = null;
        releaseTrack(selfUuid);
    }

    public void syncAnchorAfterTeleport(Vec3d pos, float yaw) {
        if (isActiveOverride() && this.mode != MODE_FOLLOW) {
            this.anchorPos = pos;
            this.anchorYaw = yaw;
            this.wanderTarget = null;
        }
    }

    public static void recordLoadedFollowTrack(@Nullable PathAwareEntity self, @Nullable UUID followedUuid) {
        if (self == null || followedUuid == null || !self.isAlive()) {
            return;
        }
        FollowTrack track = FOLLOW_TRACKS.computeIfAbsent(self.getUuid(), k -> new FollowTrack());
        track.recordLoaded(self, followedUuid);
    }

    public void ensureMovementAttributes(PathAwareEntity self, double minSpeed) {
        if (self == null) {
            return;
        }
        EntityAttributeInstance speedAttr = self.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
        if (speedAttr != null && speedAttr.getBaseValue() < minSpeed) {
            speedAttr.setBaseValue(minSpeed);
        }
        EntityAttributeInstance stepAttr = self.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
        if (stepAttr != null && stepAttr.getBaseValue() < 1.0D) {
            stepAttr.setBaseValue(1.0D);
        }
    }

    public void startFollowing(PathAwareEntity self, ServerPlayerEntity player, double minSpeed) {
        if (self == null || player == null) {
            return;
        }
        ensureMovementAttributes(self, minSpeed);
        this.mode = MODE_FOLLOW;
        this.followedUuid = player.getUuid();
        this.followedName = player.getName().getString();
        this.anchorPos = null;
        this.wanderTarget = null;

        ServerWorld playerWorld = player.getServerWorld();
        boolean needsTeleport = self.getWorld() != playerWorld
                || self.squaredDistanceTo(player) > 16.0D * 16.0D
                || WhiteHousePrisonManager.isProtectedPrisonBlock(playerWorld, self.getBlockPos());
        PathAwareEntity liveSelf = self;
        if (needsTeleport) {
            BlockPos safe = CharlieKirkAllyEntity.findSafeSpotNear(playerWorld, player.getBlockPos());
            Vec3d dest = safe != null
                    ? new Vec3d(safe.getX() + 0.5D, safe.getY(), safe.getZ() + 0.5D)
                    : player.getPos();
            playerWorld.getChunk(MathHelper.floor(dest.x) >> 4, MathHelper.floor(dest.z) >> 4);
            UUID uuid = self.getUuid();
            self.getNavigation().stop();
            self.teleport(playerWorld, dest.x, dest.y, dest.z, Set.of(), player.getYaw(), 0.0F, false);
            Entity moved = playerWorld.getEntity(uuid);
            if (moved instanceof PathAwareEntity movedPae && movedPae.isAlive()) {
                liveSelf = movedPae;
            }
            liveSelf.setVelocity(Vec3d.ZERO);
            liveSelf.fallDistance = 0.0F;
        }
        liveSelf.setPersistent();

        FollowTrack track = FOLLOW_TRACKS.computeIfAbsent(liveSelf.getUuid(), k -> new FollowTrack());
        track.releaseForced();
        track.recordLoaded(liveSelf, this.followedUuid);
    }

    public void anchorStayAt(PathAwareEntity self, Vec3d pos, float yaw) {
        if (self == null) {
            return;
        }
        this.mode = MODE_STAY;
        this.followedUuid = null;
        this.followedName = "";
        this.anchorPos = pos;
        this.anchorYaw = yaw;
        this.wanderTarget = null;
        ensureMovementAttributes(self, 0.26D);
        self.getNavigation().stop();
        self.setVelocity(Vec3d.ZERO);
        self.setYaw(yaw);
        self.setBodyYaw(yaw);
        self.prevBodyYaw = yaw;
        self.setHeadYaw(yaw);
        self.prevHeadYaw = yaw;
        self.setPersistent();
        releaseTrack(self.getUuid());
    }

    public void startWandering(PathAwareEntity self, double minSpeed) {
        if (self == null) {
            return;
        }
        ensureMovementAttributes(self, minSpeed);
        this.mode = MODE_WANDER;
        this.followedUuid = null;
        this.followedName = "";
        this.anchorPos = self.getPos();
        this.anchorYaw = self.getYaw();
        this.wanderTarget = null;
        this.wanderCooldown = 10;
        self.setPersistent();
        releaseTrack(self.getUuid());
    }

    public void stayHere(PathAwareEntity self) {
        if (self == null) {
            return;
        }
        this.mode = MODE_STAY;
        this.followedUuid = null;
        this.followedName = "";
        this.anchorPos = self.getPos();
        this.anchorYaw = self.getYaw();
        this.wanderTarget = null;
        self.getNavigation().stop();
        self.setVelocity(Vec3d.ZERO);
        self.setPersistent();
        releaseTrack(self.getUuid());
    }

    public void returnToLobby(PathAwareEntity self, MinecraftServer server, Vec3d preferredRoofPos, float yaw) {
        if (self == null || server == null || server.getOverworld() == null) {
            return;
        }
        ServerWorld overworld = server.getOverworld();
        overworld.getChunk(MathHelper.floor(preferredRoofPos.x) >> 4, MathHelper.floor(preferredRoofPos.z) >> 4);
        this.mode = MODE_LOBBY;
        this.followedUuid = null;
        this.followedName = "";
        this.anchorPos = preferredRoofPos;
        this.anchorYaw = yaw;
        this.wanderTarget = null;
        PathAwareEntity liveSelf = self;
        UUID uuid = self.getUuid();
        self.getNavigation().stop();
        if (self.getWorld() != overworld || self.squaredDistanceTo(preferredRoofPos) > 1.0D) {
            self.teleport(overworld, preferredRoofPos.x, preferredRoofPos.y, preferredRoofPos.z, Set.of(), yaw, 0.0F, false);
            Entity moved = overworld.getEntity(uuid);
            if (moved instanceof PathAwareEntity movedPae && movedPae.isAlive()) {
                liveSelf = movedPae;
            }
        } else {
            self.refreshPositionAndAngles(preferredRoofPos.x, preferredRoofPos.y, preferredRoofPos.z, yaw, 0.0F);
        }
        liveSelf.setVelocity(Vec3d.ZERO);
        liveSelf.fallDistance = 0.0F;
        liveSelf.setYaw(yaw);
        liveSelf.setBodyYaw(yaw);
        liveSelf.prevBodyYaw = yaw;
        liveSelf.setHeadYaw(yaw);
        liveSelf.prevHeadYaw = yaw;
        liveSelf.setPersistent();
        releaseTrack(uuid);
    }

    public void tick(PathAwareEntity self, ServerWorld world) {
        if (!isActiveOverride() || self == null) {
            return;
        }
        if (this.combatCooldown > 0) {
            this.combatCooldown--;
        }
        if (this.supportCooldown > 0) {
            this.supportCooldown--;
        }
        if (this.mode == MODE_FOLLOW) {
            tickFollow(self, world);
            return;
        }
        if (tickZonaAntiCombatAssist(self, world)) {
            return;
        }
        if (this.mode == MODE_WANDER) {
            tickWander(self, world);
        } else {
            tickStayOrLobby(self, world);
        }
    }

    private boolean tickZonaAntiCombatAssist(PathAwareEntity self, ServerWorld world) {
        if (world.getRegistryKey() != World.END
                || StoryNpcManager.isHeldInScene(self.getUuid(), world)
                || ActiveBossTracker.isPlayerProtectedByBossCinematic(world, self.getBlockPos())) {
            return false;
        }

        if (this.supportCooldown <= 0) {
            if (self instanceof RoqueEntity) {
                for (ServerPlayerEntity p : world.getPlayers(pl -> pl.isAlive() && !pl.isSpectator() && pl.squaredDistanceTo(self) <= 24.0D * 24.0D)) {
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 100, 0, true, false, true));
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, 100, 0, true, false, true));
                }
                world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, self.getX(), self.getBodyY(0.6D), self.getZ(), 10, 0.4D, 0.4D, 0.4D, 0.05D);
                this.supportCooldown = 180;
            } else if (self instanceof WhiteHousePrisonerEntity prisoner
                    && prisoner.getKind() == WhiteHousePrisonerEntity.Kind.PI_DIDI) {
                for (ServerPlayerEntity p : world.getPlayers(pl -> pl.isAlive() && !pl.isSpectator() && pl.squaredDistanceTo(self) <= 24.0D * 24.0D)) {
                    p.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 80, 0, true, false, true));
                }
                world.spawnParticles(ParticleTypes.NOTE, self.getX(), self.getBodyY(0.8D), self.getZ(), 6, 0.45D, 0.35D, 0.45D, 0.02D);
                this.supportCooldown = 200;
            }
        }

        LivingEntity target = findZonaAntiTarget(self, world);
        if (target == null) {
            return false;
        }

        self.getLookControl().lookAt(target, 40.0F, 40.0F);
        double distSq = self.squaredDistanceTo(target);

        if (self instanceof ChurrumaisEntity) {
            if (distSq > 6.25D) {
                if ((self.age + self.getId()) % 5 == 0 || self.getNavigation().isIdle()) {
                    self.getNavigation().startMovingTo(target, 1.28D);
                }
            } else {
                self.getNavigation().stop();
            }
            if (distSq <= 9.0D && this.combatCooldown <= 0) {
                this.combatCooldown = 22;
                target.damage(world, self.getDamageSources().mobAttack(self), 6.0F);
                world.playSound(null, self.getX(), self.getY(), self.getZ(),
                        SoundEvents.ENTITY_WOLF_GROWL, SoundCategory.NEUTRAL, 0.8F, 1.15F);
                world.spawnParticles(ParticleTypes.CRIT, target.getX(), target.getBodyY(0.5D), target.getZ(),
                        6, 0.25D, 0.25D, 0.25D, 0.06D);
            }
            return true;
        }

        // Guardia Tony, Roque, El Chapito y Pi Didi: combate a distancia media con efecto propio
        boolean repath = (self.age + self.getId()) % 5 == 0 || self.getNavigation().isIdle();
        if (distSq > 18.0D * 18.0D) {
            if (repath) {
                self.getNavigation().startMovingTo(target, 1.12D);
            }
        } else if (distSq < 6.0D * 6.0D) {
            if (repath) {
                Vec3d away = self.getPos().subtract(target.getPos());
                Vec3d stepAway = away.lengthSquared() > 1.0E-4D
                        ? self.getPos().add(away.normalize().multiply(4.0D))
                        : self.getPos();
                self.getNavigation().startMovingTo(stepAway.x, stepAway.y, stepAway.z, 1.05D);
            }
        } else {
            self.getNavigation().stop();
        }

        if (this.combatCooldown <= 0 && self.canSee(target)) {
            if (self instanceof TonyFase3Entity) {
                this.combatCooldown = 28;
                Vec3d start = self.getEyePos().add(0.0D, -0.15D, 0.0D);
                Vec3d aim = new Vec3d(target.getX(), target.getBodyY(0.5D), target.getZ());
                Vec3d dir = aim.subtract(start).normalize();
                GuardBulletProjectileEntity bullet = new GuardBulletProjectileEntity(world, self, 7.0F);
                bullet.setPosition(start.x + dir.x * 0.6D, start.y + dir.y * 0.6D, start.z + dir.z * 0.6D);
                bullet.setVelocity(dir.x, dir.y, dir.z, 1.85F, 1.5F);
                world.spawnEntity(bullet);
                world.playSound(null, self.getX(), self.getY(), self.getZ(),
                        ModSounds.GUARD_RIFLE_SHOT, SoundCategory.NEUTRAL, 0.65F, 1.05F);
                world.spawnParticles(ParticleTypes.SMOKE, start.x, start.y, start.z, 2, 0.05D, 0.05D, 0.05D, 0.01D);
            } else if (self instanceof RoqueEntity) {
                this.combatCooldown = 32;
                dealRangedEffectAttack(world, self, target, 6.5F, ParticleTypes.ELECTRIC_SPARK,
                        SoundEvents.BLOCK_ANVIL_PLACE, 1.75F);
            } else if (self instanceof ChapitoEntity) {
                this.combatCooldown = 36;
                dealRangedEffectAttack(world, self, target, 7.5F, ParticleTypes.FLAME,
                        SoundEvents.ENTITY_BLAZE_SHOOT, 1.20F);
            } else if (self instanceof WhiteHousePrisonerEntity) {
                this.combatCooldown = 34;
                dealRangedEffectAttack(world, self, target, 6.0F, ParticleTypes.NOTE,
                        SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), 1.35F);
            }
        }
        return true;
    }

    private static void dealRangedEffectAttack(
            ServerWorld world,
            PathAwareEntity self,
            LivingEntity target,
            float damage,
            ParticleEffect trailParticle,
            SoundEvent sound,
            float pitch
    ) {
        Vec3d start = self.getEyePos();
        Vec3d end = new Vec3d(target.getX(), target.getBodyY(0.5D), target.getZ());
        Vec3d delta = end.subtract(start);
        int steps = 10;
        for (int i = 1; i <= steps; i++) {
            double u = i / (double) steps;
            world.spawnParticles(
                    trailParticle,
                    start.x + delta.x * u,
                    start.y + delta.y * u,
                    start.z + delta.z * u,
                    1, 0.04D, 0.04D, 0.04D, 0.01D
            );
        }
        target.damage(world, self.getDamageSources().mobAttack(self), damage);
        world.playSound(null, self.getX(), self.getY(), self.getZ(), sound, SoundCategory.NEUTRAL, 0.55F, pitch);
        world.spawnParticles(ParticleTypes.CRIT, end.x, end.y, end.z, 5, 0.2D, 0.2D, 0.2D, 0.05D);
    }

    @Nullable
    private UUID cachedZonaAntiTargetUuid = null;

    @Nullable
    private LivingEntity findZonaAntiTarget(PathAwareEntity self, ServerWorld world) {
        if ((self.age + self.getId()) % 10 != 0) {
            if (this.cachedZonaAntiTargetUuid != null) {
                Entity cached = world.getEntity(this.cachedZonaAntiTargetUuid);
                if (cached instanceof LivingEntity e && e.isAlive() && !e.isInvulnerable()
                        && e.squaredDistanceTo(self) <= 46.0D * 46.0D) {
                    if (e instanceof AntiLonTerryEntity anti) {
                        if (!anti.isInAnyCinematic() && !anti.isIntroFrozen()
                                && !anti.isVanished() && !anti.isDungeonSuspended()) {
                            return e;
                        }
                    } else if (AntiLonTerryDungeonManager.isAntiClone(e)) {
                        return e;
                    }
                }
                this.cachedZonaAntiTargetUuid = null;
            }
            return null;
        }
        Box box = self.getBoundingBox().expand(42.0D, 24.0D, 42.0D);
        List<LivingEntity> candidates = world.getEntitiesByClass(LivingEntity.class, box, e -> {
            if (!e.isAlive() || e.isInvulnerable()) {
                return false;
            }
            if (e instanceof AntiLonTerryEntity anti) {
                return !anti.isInAnyCinematic()
                        && !anti.isIntroFrozen()
                        && !anti.isVanished()
                        && !anti.isDungeonSuspended();
            }
            return AntiLonTerryDungeonManager.isAntiClone(e);
        });
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity c : candidates) {
            double d = self.squaredDistanceTo(c);
            if (d < bestDist) {
                bestDist = d;
                best = c;
            }
        }
        this.cachedZonaAntiTargetUuid = best != null ? best.getUuid() : null;
        return best;
    }

    private void tickFollow(PathAwareEntity self, ServerWorld world) {
        MinecraftServer server = world.getServer();
        ServerPlayerEntity followed = (server != null && this.followedUuid != null)
                ? server.getPlayerManager().getPlayer(this.followedUuid)
                : null;
        if (followed == null || !followed.isAlive() || followed.isSpectator()) {
            self.getNavigation().stop();
            return;
        }

        FollowTrack track = FOLLOW_TRACKS.computeIfAbsent(self.getUuid(), k -> new FollowTrack());
        track.recordLoaded(self, this.followedUuid);

        if (StoryNpcManager.isHeldInScene(self.getUuid(), world)) {
            self.getNavigation().stop();
            self.setVelocity(Vec3d.ZERO);
            PlayerEntity nearest = world.getClosestPlayer(self, 16.0D);
            if (nearest != null && !nearest.isSpectator()) {
                self.getLookControl().lookAt(nearest, 28.0F, 28.0F);
            }
            return;
        }

        if (followed.getServerWorld() != world) {
            ServerWorld targetWorld = followed.getServerWorld();
            BlockPos safe = CharlieKirkAllyEntity.findSafeSpotNear(targetWorld, followed.getBlockPos());
            Vec3d dest = safe != null
                    ? new Vec3d(safe.getX() + 0.5D, safe.getY(), safe.getZ() + 0.5D)
                    : followed.getPos();
            targetWorld.getChunk(MathHelper.floor(dest.x) >> 4, MathHelper.floor(dest.z) >> 4);
            UUID uuid = self.getUuid();
            self.getNavigation().stop();
            self.teleport(targetWorld, dest.x, dest.y, dest.z, Set.of(), followed.getYaw(), 0.0F, false);
            Entity moved = targetWorld.getEntity(uuid);
            PathAwareEntity liveSelf = (moved instanceof PathAwareEntity pae && pae.isAlive()) ? pae : self;
            liveSelf.setVelocity(Vec3d.ZERO);
            liveSelf.fallDistance = 0.0F;
            track.recordLoaded(liveSelf, this.followedUuid);
            return;
        }

        double distSq = self.squaredDistanceTo(followed);
        if (distSq > 25.0D * 25.0D) {
            BlockPos safe = CharlieKirkAllyEntity.findSafeSpotNear(world, followed.getBlockPos());
            if (safe != null) {
                self.getNavigation().stop();
                self.refreshPositionAfterTeleport(safe.getX() + 0.5D, safe.getY(), safe.getZ() + 0.5D);
                self.setVelocity(Vec3d.ZERO);
                self.fallDistance = 0.0F;
            }
        } else if (distSq > 3.8D * 3.8D) {
            if ((self.age + self.getId()) % 5 == 0 || self.getNavigation().isIdle()) {
                self.getNavigation().startMovingTo(followed, 1.12D);
            }
        } else {
            self.getNavigation().stop();
            self.getLookControl().lookAt(followed, 28.0F, 28.0F);
        }
    }

    private void tickWander(PathAwareEntity self, ServerWorld world) {
        if (this.anchorPos == null) {
            this.anchorPos = self.getPos();
        }
        if (this.wanderCooldown > 0) {
            this.wanderCooldown--;
        }
        if (this.wanderTarget == null || this.wanderCooldown <= 0 || self.squaredDistanceTo(this.wanderTarget) < 2.25D) {
            double angle = self.getRandom().nextDouble() * Math.PI * 2.0D;
            double rad = 2.5D + self.getRandom().nextDouble() * 4.5D;
            BlockPos candidate = BlockPos.ofFloored(
                    this.anchorPos.x + Math.cos(angle) * rad,
                    this.anchorPos.y + 1.0D,
                    this.anchorPos.z + Math.sin(angle) * rad
            );
            BlockPos safe = CharlieKirkAllyEntity.findSafeSpotNear(world, candidate);
            if (safe == null) {
                int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, candidate.getX(), candidate.getZ());
                BlockPos top = new BlockPos(candidate.getX(), y, candidate.getZ());
                if (world.getBlockState(top.down()).isSolidBlock(world, top.down())) {
                    safe = top;
                }
            }
            if (safe != null) {
                this.wanderTarget = Vec3d.ofBottomCenter(safe);
                self.getNavigation().startMovingTo(this.wanderTarget.x, this.wanderTarget.y, this.wanderTarget.z, 0.88D);
            }
            this.wanderCooldown = 50 + self.getRandom().nextInt(60);
        }
    }

    private void tickStayOrLobby(PathAwareEntity self, ServerWorld world) {
        if (this.anchorPos == null) {
            this.anchorPos = self.getPos();
            this.anchorYaw = self.getYaw();
        }
        double distSq = self.squaredDistanceTo(this.anchorPos);
        if (distSq > 12.0D * 12.0D) {
            self.getNavigation().stop();
            self.refreshPositionAfterTeleport(this.anchorPos.x, this.anchorPos.y, this.anchorPos.z);
            self.setVelocity(Vec3d.ZERO);
            self.fallDistance = 0.0F;
        } else if (distSq > 1.6D * 1.6D) {
            if ((self.age + self.getId()) % 5 == 0 || self.getNavigation().isIdle()) {
                self.getNavigation().startMovingTo(this.anchorPos.x, this.anchorPos.y, this.anchorPos.z, 0.95D);
            }
        } else {
            self.getNavigation().stop();
        }

        PlayerEntity nearest = world.getClosestPlayer(self, 12.0D);
        if (nearest != null && !nearest.isSpectator()) {
            self.getLookControl().lookAt(nearest, 26.0F, 26.0F);
        } else if (self.age % 20 == 0) {
            float yaw = MathHelper.wrapDegrees(this.anchorYaw);
            self.setYaw(yaw);
            self.setBodyYaw(yaw);
            self.setHeadYaw(yaw);
        }
    }

    public void writeNbt(NbtCompound nbt) {
        nbt.putInt("MotorMode", this.mode);
        if (this.followedUuid != null) {
            nbt.putUuid("MotorFollowedUuid", this.followedUuid);
        }
        if (this.followedName != null && !this.followedName.isEmpty()) {
            nbt.putString("MotorFollowedName", this.followedName);
        }
        nbt.putFloat("MotorAnchorYaw", this.anchorYaw);
        if (this.anchorPos != null) {
            nbt.putBoolean("HasMotorAnchor", true);
            nbt.putDouble("MotorAnchorX", this.anchorPos.x);
            nbt.putDouble("MotorAnchorY", this.anchorPos.y);
            nbt.putDouble("MotorAnchorZ", this.anchorPos.z);
        }
    }

    public void readNbt(NbtCompound nbt) {
        this.mode = MathHelper.clamp(nbt.getInt("MotorMode"), MODE_HOME_DEFAULT, MODE_LOBBY);
        this.followedUuid = nbt.containsUuid("MotorFollowedUuid") ? nbt.getUuid("MotorFollowedUuid") : null;
        this.followedName = nbt.getString("MotorFollowedName");
        this.anchorYaw = nbt.getFloat("MotorAnchorYaw");
        if (nbt.getBoolean("HasMotorAnchor")) {
            this.anchorPos = new Vec3d(
                    nbt.getDouble("MotorAnchorX"),
                    nbt.getDouble("MotorAnchorY"),
                    nbt.getDouble("MotorAnchorZ")
            );
        } else {
            this.anchorPos = null;
        }
    }

    public static void clearServerCaches() {
        for (FollowTrack track : FOLLOW_TRACKS.values()) {
            track.releaseForced();
        }
        FOLLOW_TRACKS.clear();
    }

    public static void touchTrackedChunks(@Nullable MinecraftServer server) {
        if (server == null || FOLLOW_TRACKS.isEmpty()) {
            return;
        }
        for (FollowTrack track : FOLLOW_TRACKS.values()) {
            if (track.lastWorldKey != null) {
                ServerWorld sw = server.getWorld(track.lastWorldKey);
                if (sw != null) {
                    sw.getChunk(track.lastCx, track.lastCz);
                }
            }
        }
    }

    public static void releaseTrack(@Nullable UUID entityUuid) {
        if (entityUuid == null) {
            return;
        }
        FollowTrack removed = FOLLOW_TRACKS.remove(entityUuid);
        if (removed != null) {
            removed.releaseForced();
        }
    }

    public static void tickServerFollowRecovery(@Nullable MinecraftServer server) {
        if (server == null || FOLLOW_TRACKS.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, FollowTrack>> it = FOLLOW_TRACKS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, FollowTrack> entry = it.next();
            UUID entityUuid = entry.getKey();
            FollowTrack track = entry.getValue();

            PathAwareEntity loaded = findLoadedEntity(server, entityUuid);
            if (loaded != null) {
                track.releaseForced();
                if (track.followedUuid == null) {
                    it.remove();
                    continue;
                }
                if (StoryNpcManager.isHeldInScene(entityUuid, loaded.getWorld())) {
                    continue;
                }
                ServerPlayerEntity target = server.getPlayerManager().getPlayer(track.followedUuid);
                if (target != null && target.isAlive() && !target.isSpectator()) {
                    ServerWorld targetWorld = target.getServerWorld();
                    if (targetWorld != loaded.getWorld() || loaded.squaredDistanceTo(target) > 34.0D * 34.0D) {
                        BlockPos safe = CharlieKirkAllyEntity.findSafeSpotNear(targetWorld, target.getBlockPos());
                        Vec3d dest = safe != null
                                ? new Vec3d(safe.getX() + 0.5D, safe.getY(), safe.getZ() + 0.5D)
                                : target.getPos();
                        loaded.getNavigation().stop();
                        loaded.teleport(targetWorld, dest.x, dest.y, dest.z, Set.of(), target.getYaw(), 0.0F, false);
                        Entity refreshed = targetWorld.getEntity(entityUuid);
                        if (refreshed instanceof PathAwareEntity moved && moved.isAlive()) {
                            loaded = moved;
                        }
                        loaded.setVelocity(Vec3d.ZERO);
                    }
                    track.recordLoaded(loaded, track.followedUuid);
                }
                continue;
            }

            if (track.followedUuid == null || track.lastWorldKey == null) {
                track.releaseForced();
                it.remove();
                continue;
            }
            ServerPlayerEntity target = server.getPlayerManager().getPlayer(track.followedUuid);
            if (target == null || !target.isAlive() || target.isSpectator()) {
                track.releaseForced();
                continue;
            }
            if (track.forcedWorld == null) {
                ServerWorld oldWorld = server.getWorld(track.lastWorldKey);
                if (oldWorld != null) {
                    oldWorld.setChunkForced(track.lastCx, track.lastCz, true);
                    oldWorld.getChunk(track.lastCx, track.lastCz);
                    track.forcedWorld = oldWorld;
                    track.forcedCx = track.lastCx;
                    track.forcedCz = track.lastCz;
                    track.recoveryAttempts = 0;
                }
            } else {
                track.recoveryAttempts++;
                if (track.recoveryAttempts >= 20) {
                    track.releaseForced();
                    it.remove();
                }
            }
        }
    }

    public static boolean recallFollowersToPlayer(MinecraftServer server, ServerPlayerEntity player) {
        if (server == null || player == null || !player.isAlive() || player.isSpectator() || FOLLOW_TRACKS.isEmpty()) {
            return false;
        }
        boolean hasPending = false;
        UUID playerUuid = player.getUuid();
        ServerWorld targetWorld = player.getServerWorld();
        for (Map.Entry<UUID, FollowTrack> entry : FOLLOW_TRACKS.entrySet()) {
            UUID entityUuid = entry.getKey();
            FollowTrack track = entry.getValue();
            if (!playerUuid.equals(track.followedUuid)) {
                continue;
            }
            PathAwareEntity loaded = findLoadedEntity(server, entityUuid);
            if (loaded != null) {
                track.releaseForced();
                if (!StoryNpcManager.isHeldInScene(loaded.getUuid(), loaded.getWorld())) {
                    teleportFollowerToPlayer(loaded, track, targetWorld, player, playerUuid);
                }
            } else if (track.lastWorldKey != null) {
                if (track.forcedWorld == null) {
                    ServerWorld oldWorld = server.getWorld(track.lastWorldKey);
                    if (oldWorld != null) {
                        oldWorld.setChunkForced(track.lastCx, track.lastCz, true);
                        oldWorld.getChunk(track.lastCx, track.lastCz);
                        track.forcedWorld = oldWorld;
                        track.forcedCx = track.lastCx;
                        track.forcedCz = track.lastCz;
                        track.recoveryAttempts = 0;
                    }
                }
                PathAwareEntity recovered = findLoadedEntity(server, entityUuid);
                if (recovered != null) {
                    track.releaseForced();
                    if (!StoryNpcManager.isHeldInScene(recovered.getUuid(), recovered.getWorld())) {
                        teleportFollowerToPlayer(recovered, track, targetWorld, player, playerUuid);
                    }
                } else {
                    hasPending = true;
                }
            }
        }
        return hasPending;
    }

    private static void teleportFollowerToPlayer(
            PathAwareEntity follower,
            FollowTrack track,
            ServerWorld targetWorld,
            ServerPlayerEntity player,
            UUID playerUuid
    ) {
        UUID entityUuid = follower.getUuid();
        follower.getNavigation().stop();
        follower.setTarget(null);
        follower.setAttacker(null);
        BlockPos safe = CharlieKirkAllyEntity.findSafeSpotNear(targetWorld, player.getBlockPos());
        Vec3d dest = safe != null
                ? new Vec3d(safe.getX() + 0.5D, safe.getY(), safe.getZ() + 0.5D)
                : player.getPos();
        if (follower.getWorld() != targetWorld || follower.squaredDistanceTo(dest) > 9.0D) {
            targetWorld.getChunk(MathHelper.floor(dest.x) >> 4, MathHelper.floor(dest.z) >> 4);
            follower.teleport(targetWorld, dest.x, dest.y, dest.z, Set.of(), player.getYaw(), 0.0F, false);
            Entity refreshed = targetWorld.getEntity(entityUuid);
            if (refreshed instanceof PathAwareEntity moved && moved.isAlive()) {
                follower = moved;
            }
        }
        follower.setVelocity(Vec3d.ZERO);
        follower.fallDistance = 0.0F;
        track.recordLoaded(follower, playerUuid);
    }

    @Nullable
    private static PathAwareEntity findLoadedEntity(MinecraftServer server, UUID uuid) {
        for (ServerWorld sw : server.getWorlds()) {
            Entity e = sw.getEntity(uuid);
            if (e instanceof PathAwareEntity pae && pae.isAlive()) {
                return pae;
            }
        }
        return null;
    }
}
