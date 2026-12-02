package pruebano1.modid.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.world.WhiteHousePrisonManager;

import java.util.Iterator;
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
        if (needsTeleport) {
            BlockPos safe = CharlieKirkAllyEntity.findSafeSpotNear(playerWorld, player.getBlockPos());
            Vec3d dest = safe != null
                    ? new Vec3d(safe.getX() + 0.5D, safe.getY(), safe.getZ() + 0.5D)
                    : player.getPos();
            self.getNavigation().stop();
            self.teleport(playerWorld, dest.x, dest.y, dest.z, Set.of(), player.getYaw(), 0.0F, false);
            self.setVelocity(Vec3d.ZERO);
            self.fallDistance = 0.0F;
        }
        self.setPersistent();

        FollowTrack track = FOLLOW_TRACKS.computeIfAbsent(self.getUuid(), k -> new FollowTrack());
        track.releaseForced();
        track.recordLoaded(self, this.followedUuid);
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
        self.getNavigation().stop();
        if (self.getWorld() != overworld || self.squaredDistanceTo(preferredRoofPos) > 1.0D) {
            self.teleport(overworld, preferredRoofPos.x, preferredRoofPos.y, preferredRoofPos.z, Set.of(), yaw, 0.0F, false);
        } else {
            self.refreshPositionAndAngles(preferredRoofPos.x, preferredRoofPos.y, preferredRoofPos.z, yaw, 0.0F);
        }
        self.setVelocity(Vec3d.ZERO);
        self.fallDistance = 0.0F;
        self.setBodyYaw(yaw);
        self.prevBodyYaw = yaw;
        self.setHeadYaw(yaw);
        self.prevHeadYaw = yaw;
        self.setPersistent();
        releaseTrack(self.getUuid());
    }

    public void tick(PathAwareEntity self, ServerWorld world) {
        if (!isActiveOverride() || self == null) {
            return;
        }
        if (this.mode == MODE_FOLLOW) {
            tickFollow(self, world);
        } else if (this.mode == MODE_WANDER) {
            tickWander(self, world);
        } else {
            tickStayOrLobby(self, world);
        }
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

        if (followed.getServerWorld() != world) {
            ServerWorld targetWorld = followed.getServerWorld();
            BlockPos safe = CharlieKirkAllyEntity.findSafeSpotNear(targetWorld, followed.getBlockPos());
            Vec3d dest = safe != null
                    ? new Vec3d(safe.getX() + 0.5D, safe.getY(), safe.getZ() + 0.5D)
                    : followed.getPos();
            self.getNavigation().stop();
            self.teleport(targetWorld, dest.x, dest.y, dest.z, Set.of(), followed.getYaw(), 0.0F, false);
            self.setVelocity(Vec3d.ZERO);
            self.fallDistance = 0.0F;
            track.recordLoaded(self, this.followedUuid);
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
            self.getNavigation().startMovingTo(followed, 1.12D);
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
            self.getNavigation().startMovingTo(this.anchorPos.x, this.anchorPos.y, this.anchorPos.z, 0.95D);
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
                if (track.recoveryAttempts >= 5) {
                    track.releaseForced();
                    it.remove();
                }
            }
        }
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
