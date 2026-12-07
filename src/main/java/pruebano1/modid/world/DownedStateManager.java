package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModSounds;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.network.DownedPlayersSyncPayload;
import pruebano1.modid.network.ReviveHoldPayload;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DownedStateManager {

    public static final int BLEED_OUT_TICKS = 600;
    public static final int REVIVE_REQUIRED_TICKS = 60;
    public static final double TEAMMATE_CHECK_RADIUS = 320.0D;
    public static final double TEAMMATE_KEEP_ALIVE_RADIUS = 384.0D;
    public static final double CLIENT_REVIVE_REACH = 4.4D;
    public static final double REVIVE_REACH = 4.8D;

    private static final Identifier DOWNED_SPEED_MOD_ID = Identifier.of(Prueba_no1.MOD_ID, "downed_crawl_speed");
    private static final Identifier DOWNED_JUMP_MOD_ID = Identifier.of(Prueba_no1.MOD_ID, "downed_no_jump");

    private static final Map<UUID, DownedRecord> SERVER_DOWNED = new ConcurrentHashMap<>();
    private static final Map<UUID, ReviveHold> REVIVE_HOLDS = new ConcurrentHashMap<>();
    private static final Map<UUID, BleedOutOrigin> CONSUMABLE_BLEED_OUT_ORIGINS = new ConcurrentHashMap<>();
    private static final java.util.Set<UUID> EXECUTING_BLEED_OUT = ConcurrentHashMap.newKeySet();

    private static final Map<UUID, DownedPlayersSyncPayload.Entry> CLIENT_DOWNED = new ConcurrentHashMap<>();

    private static boolean clientHadEntriesLastSync = false;
    private static int syncTicker = 0;

    public record BleedOutOrigin(String bossKey, String causeText) {
    }

    private static final class DownedRecord {
        final UUID playerUuid;
        String playerName;
        int ticksRemaining;
        int reviveTicks;
        String activeReviverName = "";
        double x;
        double y;
        double z;
        String dimensionId;
        final BleedOutOrigin bleedOutOrigin;

        DownedRecord(
                UUID playerUuid,
                String playerName,
                double x,
                double y,
                double z,
                String dimensionId,
                BleedOutOrigin bleedOutOrigin
        ) {
            this.playerUuid = playerUuid;
            this.playerName = playerName;
            this.ticksRemaining = BLEED_OUT_TICKS;
            this.reviveTicks = 0;
            this.x = x;
            this.y = y;
            this.z = z;
            this.dimensionId = dimensionId;
            this.bleedOutOrigin = bleedOutOrigin;
        }
    }

    private static final class ReviveHold {
        final UUID reviverUuid;
        final String reviverName;
        final UUID targetUuid;
        int expiresInTicks;

        ReviveHold(UUID reviverUuid, String reviverName, UUID targetUuid, int expiresInTicks) {
            this.reviverUuid = reviverUuid;
            this.reviverName = reviverName;
            this.targetUuid = targetUuid;
            this.expiresInTicks = expiresInTicks;
        }
    }

    private DownedStateManager() {
    }

    public static boolean isDowned(@Nullable PlayerEntity player) {
        if (player == null) {
            return false;
        }
        if (player.getWorld().isClient()) {
            return CLIENT_DOWNED.containsKey(player.getUuid());
        }
        return SERVER_DOWNED.containsKey(player.getUuid());
    }

    public static boolean isDownedUuid(@Nullable UUID uuid) {
        return uuid != null && (SERVER_DOWNED.containsKey(uuid) || CLIENT_DOWNED.containsKey(uuid));
    }

    public static boolean isRevivingAnyTeammate(@Nullable PlayerEntity player) {
        return player != null && REVIVE_HOLDS.containsKey(player.getUuid());
    }

    public static boolean isExecutingBleedOut(@Nullable PlayerEntity player) {
        return player != null && EXECUTING_BLEED_OUT.contains(player.getUuid());
    }

    @Nullable
    public static BleedOutOrigin consumeBleedOutOrigin(UUID playerUuid) {
        return CONSUMABLE_BLEED_OUT_ORIGINS.remove(playerUuid);
    }

    public static void setClientDownedEntries(DownedPlayersSyncPayload payload) {
        CLIENT_DOWNED.clear();
        if (payload != null) {
            for (DownedPlayersSyncPayload.Entry entry : payload.entries()) {
                CLIENT_DOWNED.put(entry.playerUuid(), entry);
            }
        }
    }

    public static void clearClientCache() {
        CLIENT_DOWNED.clear();
    }

    @Nullable
    public static DownedPlayersSyncPayload.Entry getClientEntry(UUID playerUuid) {
        return CLIENT_DOWNED.get(playerUuid);
    }

    public static Map<UUID, DownedPlayersSyncPayload.Entry> getClientDownedMap() {
        return CLIENT_DOWNED;
    }

    public static boolean tryEnterDownedState(ServerPlayerEntity player, DamageSource source) {
        if (player == null || player.isSpectator() || player.isCreative()) {
            return false;
        }
        UUID uuid = player.getUuid();
        if (EXECUTING_BLEED_OUT.contains(uuid) || SERVER_DOWNED.containsKey(uuid)) {
            return false;
        }
        if (source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        if (pruebano1.modid.entity.CisternaHoodedEntity.isBypassingDownedState(player)) {
            return false;
        }

        ServerWorld world = player.getServerWorld();
        if (!hasStandingTeammateNearby(world, player, TEAMMATE_CHECK_RADIUS)) {
            return false;
        }

        DeathMuralState.DeathAttribution origin = DeathMuralState.classifyKiller(player, source);
        DownedRecord record = new DownedRecord(
                uuid,
                player.getName().getString(),
                player.getX(),
                player.getY(),
                player.getZ(),
                world.getRegistryKey().getValue().toString(),
                new BleedOutOrigin(origin.bossKey(), origin.causeText())
        );
        SERVER_DOWNED.put(uuid, record);

        player.stopRiding();
        player.stopUsingItem();
        player.setSprinting(false);
        player.setFireTicks(0);
        player.fallDistance = 0.0F;
        player.setPose(EntityPose.SWIMMING);
        applyDownedModifiers(player);

        world.playSound(
                null, player.getX(), player.getY(), player.getZ(),
                ModSounds.PLAYER_DOWNED, SoundCategory.PLAYERS, 1.0F, 0.9F
        );

        Text notice = Text.literal(player.getName().getString() + " cayó herido, acércate y mantén clic derecho 3s para reanimarlo")
                .formatted(Formatting.GOLD);
        double maxSq = TEAMMATE_CHECK_RADIUS * TEAMMATE_CHECK_RADIUS;
        for (ServerPlayerEntity other : world.getPlayers()) {
            if (other != player && other.squaredDistanceTo(player) <= maxSq) {
                other.sendMessage(notice, false);
            }
        }
        player.sendMessage(
                Text.literal("Caíste en combate, aguanta mientras tus compañeros te levantan").formatted(Formatting.RED),
                true
        );

        syncAll(world.getServer(), true);
        return true;
    }

    public static void handleReviveHoldPacket(ServerPlayerEntity reviver, ReviveHoldPayload payload) {
        if (reviver == null || !reviver.isAlive() || reviver.isSpectator() || isDowned(reviver)) {
            REVIVE_HOLDS.remove(reviver != null ? reviver.getUuid() : null);
            return;
        }
        if (!payload.holding() || payload.targetUuid() == null) {
            REVIVE_HOLDS.remove(reviver.getUuid());
            return;
        }
        if (SERVER_DOWNED.containsKey(payload.targetUuid())) {
            REVIVE_HOLDS.put(
                    reviver.getUuid(),
                    new ReviveHold(reviver.getUuid(), reviver.getName().getString(), payload.targetUuid(), 8)
            );
        }
    }

    public static void tick(MinecraftServer server) {
        if (server == null) {
            return;
        }
        // Decaer heartbeats de reanimación si se dejó de mantener clic derecho
        Iterator<Map.Entry<UUID, ReviveHold>> holdIt = REVIVE_HOLDS.entrySet().iterator();
        while (holdIt.hasNext()) {
            ReviveHold h = holdIt.next().getValue();
            if (h.expiresInTicks <= 1) {
                holdIt.remove();
            } else {
                h.expiresInTicks--;
            }
        }

        if (SERVER_DOWNED.isEmpty()) {
            if (clientHadEntriesLastSync) {
                syncAll(server, true);
            }
            return;
        }

        List<UUID> toBleedOut = new ArrayList<>();
        List<RevivedPair> toRevive = new ArrayList<>();
        List<UUID> toClearOnly = new ArrayList<>();

        for (DownedRecord record : SERVER_DOWNED.values()) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(record.playerUuid);
            if (player == null || !player.isAlive() || player.isSpectator()) {
                toClearOnly.add(record.playerUuid);
                continue;
            }
            record.playerName = player.getName().getString();
            record.x = player.getX();
            record.y = player.getY();
            record.z = player.getZ();
            ServerWorld world = player.getServerWorld();
            record.dimensionId = world.getRegistryKey().getValue().toString();

            // Verifica si aún queda algún compañero en pie dentro del rango de supervivencia
            if (!hasStandingTeammateNearby(world, player, TEAMMATE_KEEP_ALIVE_RADIUS)) {
                toBleedOut.add(record.playerUuid);
                continue;
            }

            // Mantener al jugador caído arrastrándose despacio
            player.setPose(EntityPose.SWIMMING);
            player.setSprinting(false);
            player.stopUsingItem();
            if (player.getHealth() > 2.0F) {
                player.setHealth(2.0F);
            }
            Vec3d vel = player.getVelocity();
            if (vel.y > 0.08D) {
                player.setVelocity(vel.x, 0.0D, vel.z);
                player.velocityModified = true;
            }

            // Reanimación cooperativa: 2 o más compañeros reaniman más rápido
            List<ReviveHold> activeHolds = collectActiveReviversFor(world, player, record.playerUuid);
            if (!activeHolds.isEmpty()) {
                int reviverCount = activeHolds.size();
                int stepGain = reviverCount >= 3 ? 2 : (reviverCount == 2 ? (world.getTime() % 2L == 0L ? 2 : 1) : 1);
                record.reviveTicks = Math.min(REVIVE_REQUIRED_TICKS, record.reviveTicks + stepGain);
                StringBuilder names = new StringBuilder();
                for (int i = 0; i < activeHolds.size(); i++) {
                    if (i > 0) names.append(" + ");
                    names.append(activeHolds.get(i).reviverName);
                }
                record.activeReviverName = names.toString();
                if (record.reviveTicks % 8 == 0) {
                    world.spawnParticles(
                            ParticleTypes.HAPPY_VILLAGER,
                            player.getX(), player.getY() + 0.45D, player.getZ(),
                            2 + reviverCount * 2, 0.3D, 0.15D, 0.3D, 0.02D
                    );
                }
                if (record.reviveTicks >= REVIVE_REQUIRED_TICKS) {
                    for (ReviveHold hold : activeHolds) {
                        ServerPlayerEntity reviver = server.getPlayerManager().getPlayer(hold.reviverUuid);
                        ModAdvancements.grant(reviver, "coop_reanimador");
                    }
                    toRevive.add(new RevivedPair(record.playerUuid, record.activeReviverName));
                    continue;
                }
            } else {
                record.activeReviverName = "";
                if (record.reviveTicks > 0) {
                    record.reviveTicks = Math.max(0, record.reviveTicks - 2);
                }
                record.ticksRemaining--;
                if (record.ticksRemaining <= 0) {
                    toBleedOut.add(record.playerUuid);
                }
            }
        }

        for (UUID id : toClearOnly) {
            SERVER_DOWNED.remove(id);
        }
        for (RevivedPair revived : toRevive) {
            completeRevive(server, revived.targetUuid(), revived.reviverName());
        }
        for (UUID id : toBleedOut) {
            executeBleedOut(server, id);
        }

        boolean stateChanged = !toRevive.isEmpty() || !toBleedOut.isEmpty() || !toClearOnly.isEmpty();
        syncTicker++;
        if (stateChanged || syncTicker >= 4) {
            syncTicker = 0;
            syncAll(server, stateChanged);
        }
    }

    private record RevivedPair(UUID targetUuid, String reviverName) {
    }

    private static List<ReviveHold> collectActiveReviversFor(ServerWorld world, ServerPlayerEntity downedPlayer, UUID targetUuid) {
        double maxDistSq = REVIVE_REACH * REVIVE_REACH;
        List<ReviveHold> out = new ArrayList<>();
        for (ReviveHold hold : REVIVE_HOLDS.values()) {
            if (!hold.targetUuid.equals(targetUuid)) {
                continue;
            }
            ServerPlayerEntity reviver = world.getServer().getPlayerManager().getPlayer(hold.reviverUuid);
            if (reviver == null || !reviver.isAlive() || reviver.isSpectator()
                    || reviver.getServerWorld() != world || isDowned(reviver)) {
                continue;
            }
            if (reviver.squaredDistanceTo(downedPlayer) <= maxDistSq) {
                out.add(hold);
            }
        }
        return out;
    }

    private static void completeRevive(MinecraftServer server, UUID targetUuid, String reviverName) {
        DownedRecord removed = SERVER_DOWNED.remove(targetUuid);
        REVIVE_HOLDS.values().removeIf(h -> h.targetUuid.equals(targetUuid));
        if (removed == null) {
            return;
        }
        ServerPlayerEntity player = server.getPlayerManager().getPlayer(targetUuid);
        if (player == null || !player.isAlive()) {
            return;
        }
        removeDownedModifiers(player);
        player.setPose(EntityPose.STANDING);
        player.setHealth(Math.min(player.getMaxHealth(), Math.max(8.0F, player.getMaxHealth() * 0.40F)));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 120, 1, false, true, true));
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 80, 1, false, true, true));

        ServerWorld world = player.getServerWorld();
        world.playSound(
                null, player.getX(), player.getY(), player.getZ(),
                ModSounds.PLAYER_REVIVED, SoundCategory.PLAYERS, 1.0F, 1.15F
        );
        world.spawnParticles(
                ParticleTypes.HEART,
                player.getX(), player.getY() + 1.0D, player.getZ(),
                10, 0.45D, 0.4D, 0.45D, 0.05D
        );
        player.sendMessage(
                Text.literal("Fuiste reanimado por " + reviverName).formatted(Formatting.GREEN),
                true
        );
    }

    private static void executeBleedOut(MinecraftServer server, UUID targetUuid) {
        DownedRecord removed = SERVER_DOWNED.remove(targetUuid);
        REVIVE_HOLDS.values().removeIf(h -> h.targetUuid.equals(targetUuid));
        if (removed == null) {
            return;
        }
        ServerPlayerEntity player = server.getPlayerManager().getPlayer(targetUuid);
        if (player == null || !player.isAlive()) {
            return;
        }

        removeDownedModifiers(player);
        player.setPose(EntityPose.STANDING);
        CONSUMABLE_BLEED_OUT_ORIGINS.put(targetUuid, removed.bleedOutOrigin);
        EXECUTING_BLEED_OUT.add(targetUuid);
        try {
            ServerWorld world = player.getServerWorld();
            player.setAbsorptionAmount(0.0F);
            player.damage(world, world.getDamageSources().genericKill(), Float.MAX_VALUE);
        } finally {
            EXECUTING_BLEED_OUT.remove(targetUuid);
            if (player.isAlive()) {
                CONSUMABLE_BLEED_OUT_ORIGINS.remove(targetUuid);
            }
        }
    }

    private static boolean hasStandingTeammateNearby(ServerWorld world, ServerPlayerEntity excludedPlayer, double radius) {
        double maxDistSq = radius * radius;
        for (ServerPlayerEntity other : world.getPlayers()) {
            if (other == excludedPlayer) {
                continue;
            }
            if (other.isAlive() && !other.isSpectator() && !isDowned(other)
                    && other.squaredDistanceTo(excludedPlayer) <= maxDistSq) {
                return true;
            }
        }
        return false;
    }

    public static void onPlayerJoin(ServerPlayerEntity player) {
        UUID uuid = player.getUuid();
        if (!SERVER_DOWNED.containsKey(uuid)) {
            removeDownedModifiers(player);
        }
        ServerPlayNetworking.send(player, buildPayload());
    }

    public static void onPlayerDeathOrDisconnect(ServerPlayerEntity player) {
        UUID uuid = player.getUuid();
        SERVER_DOWNED.remove(uuid);
        REVIVE_HOLDS.remove(uuid);
        REVIVE_HOLDS.values().removeIf(h -> h.targetUuid.equals(uuid));
        EXECUTING_BLEED_OUT.remove(uuid);
        removeDownedModifiers(player);
        player.setPose(EntityPose.STANDING);
        if (player.getServer() != null) {
            syncAll(player.getServer(), true);
        }
    }

    public static void clearServerCaches() {
        SERVER_DOWNED.clear();
        REVIVE_HOLDS.clear();
        CONSUMABLE_BLEED_OUT_ORIGINS.clear();
        EXECUTING_BLEED_OUT.clear();
        clientHadEntriesLastSync = false;
        syncTicker = 0;
    }

    private static void applyDownedModifiers(ServerPlayerEntity player) {
        EntityAttributeInstance speed = player.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(DOWNED_SPEED_MOD_ID);
            speed.addTemporaryModifier(new EntityAttributeModifier(
                    DOWNED_SPEED_MOD_ID,
                    -0.82D,
                    EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            ));
        }
        EntityAttributeInstance jump = player.getAttributeInstance(EntityAttributes.JUMP_STRENGTH);
        if (jump != null) {
            jump.removeModifier(DOWNED_JUMP_MOD_ID);
            jump.addTemporaryModifier(new EntityAttributeModifier(
                    DOWNED_JUMP_MOD_ID,
                    -1.0D,
                    EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            ));
        }
    }

    private static void removeDownedModifiers(ServerPlayerEntity player) {
        EntityAttributeInstance speed = player.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(DOWNED_SPEED_MOD_ID);
        }
        EntityAttributeInstance jump = player.getAttributeInstance(EntityAttributes.JUMP_STRENGTH);
        if (jump != null) {
            jump.removeModifier(DOWNED_JUMP_MOD_ID);
        }
    }

    private static DownedPlayersSyncPayload buildPayload() {
        List<DownedPlayersSyncPayload.Entry> entries = new ArrayList<>(SERVER_DOWNED.size());
        for (DownedRecord r : SERVER_DOWNED.values()) {
            entries.add(new DownedPlayersSyncPayload.Entry(
                    r.playerUuid,
                    r.playerName,
                    r.ticksRemaining,
                    BLEED_OUT_TICKS,
                    r.reviveTicks,
                    REVIVE_REQUIRED_TICKS,
                    r.activeReviverName,
                    r.x,
                    r.y,
                    r.z,
                    r.dimensionId
            ));
        }
        return new DownedPlayersSyncPayload(entries);
    }

    private static void syncAll(MinecraftServer server, boolean force) {
        if (server == null) {
            return;
        }
        DownedPlayersSyncPayload payload = buildPayload();
        boolean hasEntries = !payload.entries().isEmpty();
        if (!force && !hasEntries && !clientHadEntriesLastSync) {
            return;
        }
        clientHadEntriesLastSync = hasEntries;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(player, payload);
        }
    }
}
