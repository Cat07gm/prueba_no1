package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.TridentEntity;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModConfig;
import pruebano1.modid.ModParticles;
import pruebano1.modid.ModSounds;
import pruebano1.modid.entity.AnoritaTridentEntity;
import pruebano1.modid.entity.AntiLonTerryEntity;
import pruebano1.modid.network.AntiColossalAttackPayload;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Orquesta ataques aleatorios de Anti Lon Terry en el Overworld cuando ocurre la onda expansiva cada 10 días. */
public final class AntiGlitchOverworldAttackManager {

    public enum OverworldAttackType {
        DATA_TETHER("enlace", "Enlace de Datos"),
        FIST_SLAM("puno", "Puño Colosal"),
        HAND_GRAB("agarre", "Agarre de Mano"),
        DATA_VIRUS("virus", "Infección de Virus"),
        SKY_LASER("laser", "Rayo Láser del Cielo");

        private final String commandKey;
        private final String displayName;

        OverworldAttackType(String commandKey, String displayName) {
            this.commandKey = commandKey;
            this.displayName = displayName;
        }

        public String getCommandKey() {
            return commandKey;
        }

        public String getDisplayName() {
            return displayName;
        }

        @Nullable
        public static OverworldAttackType fromName(@Nullable String raw) {
            if (raw == null || raw.isBlank()) {
                return null;
            }
            String norm = raw.trim().toLowerCase(Locale.ROOT);
            return switch (norm) {
                case "enlace", "tether", "datos" -> DATA_TETHER;
                case "puno", "puño", "fist", "slam" -> FIST_SLAM;
                case "agarre", "mano", "grab" -> HAND_GRAB;
                case "virus", "infeccion", "infección" -> DATA_VIRUS;
                case "laser", "láser", "rayo" -> SKY_LASER;
                default -> null;
            };
        }
    }

    private static final int TETHER_DURATION_TICKS = 160;
    private static final double TETHER_MAX_DIST = 7.0D;
    private static final int FIST_SLAM_TOTAL_TICKS = AntiLonTerryEntity.COLOSSAL_CRUSH_TOTAL_TICKS;
    private static final int FIST_SLAM_IMPACT_TICK = AntiLonTerryEntity.COLOSSAL_SLAM_TICK;
    private static final float FIST_SLAM_RADIUS = 4.75F;
    private static final int HAND_GRAB_DURATION_TICKS = AntiLonTerryEntity.HAND_GRAB_DURATION_TICKS;
    private static final int HAND_GRAB_REQUIRED_TAPS = 24;
    private static final int HAND_GRAB_AFTERMATH_TICKS = 14;
    private static final int VIRUS_DURATION_TICKS = 170;
    private static final int SKY_LASER_TOTAL_TICKS = 84;
    private static final int SKY_LASER_TRACK_END = 22;
    private static final int SKY_LASER_FIRE_TICK = 44;
    private static final int SKY_LASER_END_TICK = 74;
    private static final float SKY_LASER_RADIUS = 3.0F;

    private static final DustParticleEffect CYAN_GLITCH_DUST = new DustParticleEffect(0x00F5FF, 1.35F);
    private static final DustParticleEffect PURPLE_GLITCH_DUST = new DustParticleEffect(0x9D1EFF, 1.45F);
    private static final DustParticleEffect GOLD_REYNOSA_DUST = new DustParticleEffect(0xF5B942, 1.50F);
    private static final DustParticleEffect CRIMSON_SLASH_DUST = new DustParticleEffect(0xFF2848, 1.45F);

    private static final AtomicInteger NEXT_ATTACK_ID = new AtomicInteger(-1000);
    private static final Random RANDOM = new Random();

    private static final List<PendingAttack> PENDING_ATTACKS = new ArrayList<>();
    private static final List<ActiveDataTether> ACTIVE_TETHERS = new ArrayList<>();
    private static final List<ActiveFistSlam> ACTIVE_FIST_SLAMS = new ArrayList<>();
    private static final List<ActiveOverworldGrab> ACTIVE_GRABS = new ArrayList<>();
    private static final List<ActiveDataVirus> ACTIVE_VIRUSES = new ArrayList<>();
    private static final List<ActiveSkyLaser> ACTIVE_SKY_LASERS = new ArrayList<>();
    private static final Map<UUID, ActiveOverworldGrab> ACTIVE_GRAB_BY_PLAYER = new ConcurrentHashMap<>();

    private static final class PendingAttack {
        final UUID playerA;
        @Nullable final UUID playerB;
        final OverworldAttackType type;
        final long day;
        final boolean allowCreative;
        int delayTicks;
        int deferTicks = 0;

        PendingAttack(UUID playerA, @Nullable UUID playerB, OverworldAttackType type, long day, boolean allowCreative, int delayTicks) {
            this.playerA = playerA;
            this.playerB = playerB;
            this.type = type;
            this.day = day;
            this.allowCreative = allowCreative;
            this.delayTicks = delayTicks;
        }
    }

    private static final class ActiveDataTether {
        final int attackId;
        final UUID playerA;
        @Nullable final UUID playerB;
        final Vec3d anchor;
        final long day;
        int ticksLeft = TETHER_DURATION_TICKS;

        ActiveDataTether(int attackId, UUID playerA, @Nullable UUID playerB, Vec3d anchor, long day) {
            this.attackId = attackId;
            this.playerA = playerA;
            this.playerB = playerB;
            this.anchor = anchor;
            this.day = day;
        }
    }

    private static final class ActiveFistSlam {
        final int attackId;
        final double targetX;
        final double targetY;
        final double targetZ;
        final long day;
        int elapsedTicks = 0;
        boolean slammed = false;

        ActiveFistSlam(int attackId, double targetX, double targetY, double targetZ, long day) {
            this.attackId = attackId;
            this.targetX = targetX;
            this.targetY = targetY;
            this.targetZ = targetZ;
            this.day = day;
        }
    }

    private static final class ActiveOverworldGrab {
        final int attackId;
        @Nullable UUID playerUuid;
        final Vec3d pos;
        final float handYawRad;
        final boolean leftHand;
        final long day;
        int ticks = 0;
        int taps = 0;
        int outcome = AntiColossalAttackPayload.GRAB_OUTCOME_HOLDING;
        int aftermathTicks = 0;
        long lastTapWorldTick = -1L;
        int tapsInCurrentTick = 0;
        final Map<UUID, Long> handledProjExpiry = new HashMap<>();

        ActiveOverworldGrab(int attackId, UUID playerUuid, Vec3d pos, float handYawRad, boolean leftHand, long day) {
            this.attackId = attackId;
            this.playerUuid = playerUuid;
            this.pos = pos;
            this.handYawRad = handYawRad;
            this.leftHand = leftHand;
            this.day = day;
        }
    }

    private static final class ActiveDataVirus {
        final int attackId;
        final UUID carrierUuid;
        final Vec3d pad;
        final long day;
        int ticksLeft = VIRUS_DURATION_TICKS;

        ActiveDataVirus(int attackId, UUID carrierUuid, Vec3d pad, long day) {
            this.attackId = attackId;
            this.carrierUuid = carrierUuid;
            this.pad = pad;
            this.day = day;
        }
    }

    private static final class ActiveSkyLaser {
        final int attackId;
        final UUID targetUuid;
        double targetX;
        double targetY;
        double targetZ;
        final long day;
        int elapsedTicks = 0;
        final Map<UUID, Integer> lastHitByPlayer = new HashMap<>();

        ActiveSkyLaser(int attackId, UUID targetUuid, double targetX, double targetY, double targetZ, long day) {
            this.attackId = attackId;
            this.targetUuid = targetUuid;
            this.targetX = targetX;
            this.targetY = targetY;
            this.targetZ = targetZ;
            this.day = day;
        }
    }

    private AntiGlitchOverworldAttackManager() {
    }

    private static int nextAttackId() {
        int id = NEXT_ATTACK_ID.getAndDecrement();
        if (id < -1_000_000) {
            NEXT_ATTACK_ID.compareAndSet(id - 1, -1000);
        }
        return id;
    }

    public static void clearServerCaches() {
        PENDING_ATTACKS.clear();
        ACTIVE_TETHERS.clear();
        ACTIVE_FIST_SLAMS.clear();
        ACTIVE_GRABS.clear();
        ACTIVE_VIRUSES.clear();
        ACTIVE_SKY_LASERS.clear();
        ACTIVE_GRAB_BY_PLAYER.clear();
    }

    public static boolean isPlayerGrabbed(@Nullable UUID playerUuid) {
        return playerUuid != null && ACTIVE_GRAB_BY_PLAYER.containsKey(playerUuid);
    }

    public static boolean isPlayerInRestrictedContext(@Nullable ServerPlayerEntity player) {
        if (player == null || !(player.getWorld() instanceof ServerWorld sw)) {
            return true;
        }
        if (sw.getRegistryKey() != World.OVERWORLD) {
            return true;
        }
        if (StoryDialogueManager.isPlayerInStoryBox(player)) {
            return true;
        }
        BlockPos pos = player.getBlockPos();
        if (isPosInSafeOrDungeonArea(sw, pos)) {
            return true;
        }
        return ArmandoElOrdenManager.isArmandoNight(sw)
                || DesarmandoElDesordenManager.isDesarmandoNight(sw)
                || NocheRedsManager.isNocheRedsActive(sw);
    }

    private static boolean isPosInSafeOrDungeonArea(ServerWorld world, BlockPos pos) {
        return LobbyTowerManager.isProtected(world, pos)
                || DrafteaCasinoManager.isProtectedBlock(world, pos)
                || pruebano1.modid.Prueba_no1.isPosInAnyModDungeon(world, pos)
                || WhiteHousePrisonManager.isProtectedPrisonBlock(world, pos)
                || AntiLonTerryDungeonManager.isProtectedBlock(world, pos);
    }

    private static boolean isStoryFinished(@Nullable MinecraftServer server) {
        StoryProgressionState story = StoryProgressionState.get(server);
        return story != null && story.isStoryFinished();
    }

    public static void scheduleWaveAttacksForOverworld(
            MinecraftServer server,
            ServerWorld overworld,
            long day,
            double spawnX,
            double spawnZ,
            boolean allowCreative,
            @Nullable OverworldAttackType forcedType
    ) {
        if (server == null || overworld == null) {
            return;
        }
        if (forcedType == null && isStoryFinished(server)) {
            return;
        }

        List<ServerPlayerEntity> eligible = new ArrayList<>();
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (isEligibleOverworldTarget(p, allowCreative)) {
                eligible.add(p);
            }
        }
        if (eligible.isEmpty()) {
            return;
        }

        Text waveMsg = Text.literal("Efecto Terry (Día " + day + "): Una anomalía de Anti Lon Terry ataca a Los MoMos")
                .formatted(Formatting.LIGHT_PURPLE);
        for (ServerPlayerEntity p : eligible) {
            p.sendMessage(waveMsg, false);
        }

        OverworldAttackType[] allTypes = OverworldAttackType.values();
        List<ServerPlayerEntity> tetherCandidates = new ArrayList<>();
        Map<UUID, Integer> delayByPlayer = new HashMap<>();

        for (ServerPlayerEntity p : eligible) {
            int delay = forcedType != null
                    ? 16
                    : MathHelper.clamp((int) Math.round(Math.min(Math.hypot(p.getX() - spawnX, p.getZ() - spawnZ), 60.0D) / 2.0D), 12, 34);
            delayByPlayer.put(p.getUuid(), delay);

            OverworldAttackType rolled = forcedType != null
                    ? forcedType
                    : allTypes[RANDOM.nextInt(allTypes.length)];
            if (rolled == OverworldAttackType.DATA_TETHER) {
                tetherCandidates.add(p);
            } else {
                PENDING_ATTACKS.add(new PendingAttack(p.getUuid(), null, rolled, day, allowCreative, delay));
            }
        }

        // Emparejar jugadores que sacaron Enlace de Datos si están cerca; los demás quedan enlazados a un nodo glitch
        boolean[] paired = new boolean[tetherCandidates.size()];
        for (int i = 0; i < tetherCandidates.size(); i++) {
            if (paired[i]) {
                continue;
            }
            ServerPlayerEntity a = tetherCandidates.get(i);
            ServerPlayerEntity partner = null;
            int partnerIdx = -1;
            double bestDistSq = 14.0D * 14.0D;
            for (int j = i + 1; j < tetherCandidates.size(); j++) {
                if (paired[j]) {
                    continue;
                }
                ServerPlayerEntity b = tetherCandidates.get(j);
                if (Math.abs(a.getY() - b.getY()) > 6.0D) {
                    continue;
                }
                double dx = a.getX() - b.getX();
                double dz = a.getZ() - b.getZ();
                double dSq = dx * dx + dz * dz;
                if (dSq <= bestDistSq) {
                    bestDistSq = dSq;
                    partner = b;
                    partnerIdx = j;
                }
            }
            int dA = delayByPlayer.getOrDefault(a.getUuid(), 16);
            if (partner != null) {
                paired[i] = true;
                paired[partnerIdx] = true;
                int dB = delayByPlayer.getOrDefault(partner.getUuid(), 16);
                PENDING_ATTACKS.add(new PendingAttack(
                        a.getUuid(), partner.getUuid(), OverworldAttackType.DATA_TETHER,
                        day, allowCreative, Math.min(dA, dB)
                ));
            } else {
                paired[i] = true;
                PENDING_ATTACKS.add(new PendingAttack(
                        a.getUuid(), null, OverworldAttackType.DATA_TETHER,
                        day, allowCreative, dA
                ));
            }
        }
    }

    public static void scheduleManualAttackForPlayer(
            ServerPlayerEntity player,
            long day,
            @Nullable OverworldAttackType forcedType
    ) {
        if (player == null || player.getServer() == null || !player.isAlive() || player.isSpectator()) {
            return;
        }
        OverworldAttackType[] allTypes = OverworldAttackType.values();
        OverworldAttackType chosen = forcedType != null ? forcedType : allTypes[RANDOM.nextInt(allTypes.length)];
        player.sendMessage(
                Text.literal("Efecto Terry (Día " + day + "): Ataque entrante -> " + chosen.getDisplayName())
                        .formatted(Formatting.LIGHT_PURPLE),
                false
        );
        PENDING_ATTACKS.add(new PendingAttack(player.getUuid(), null, chosen, day, true, 16));
    }

    public static void tickServer(MinecraftServer server) {
        if (server == null) {
            return;
        }
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return;
        }

        tickPendingAttacks(server, overworld);
        tickDataTethers(server, overworld);
        tickFistSlams(server, overworld);
        tickGrabs(server, overworld);
        tickDataViruses(server, overworld);
        tickSkyLasers(server, overworld);
    }

    private static void tickPendingAttacks(MinecraftServer server, ServerWorld overworld) {
        if (PENDING_ATTACKS.isEmpty()) {
            return;
        }
        Iterator<PendingAttack> it = PENDING_ATTACKS.iterator();
        while (it.hasNext()) {
            PendingAttack pending = it.next();
            if (pending.delayTicks > 0) {
                pending.delayTicks--;
                continue;
            }
            if (!pending.allowCreative && isStoryFinished(server)) {
                it.remove();
                continue;
            }
            ServerPlayerEntity a = server.getPlayerManager().getPlayer(pending.playerA);
            if (a == null || !isEligibleOverworldTarget(a, pending.allowCreative)) {
                it.remove();
                continue;
            }
            if (!pending.allowCreative && StoryDialogueManager.isPlayerInStoryBox(a)) {
                pending.deferTicks++;
                if (pending.deferTicks > 400) {
                    it.remove();
                }
                continue;
            }
            ServerPlayerEntity b = pending.playerB != null ? server.getPlayerManager().getPlayer(pending.playerB) : null;
            if (pending.playerB != null && (b == null || !isEligibleOverworldTarget(b, pending.allowCreative))) {
                b = null;
            }
            spawnAttack(overworld, a, b, pending.type, pending.day);
            it.remove();
        }
    }

    private static void spawnAttack(
            ServerWorld world,
            ServerPlayerEntity player,
            @Nullable ServerPlayerEntity partner,
            OverworldAttackType type,
            long day
    ) {
        switch (type) {
            case DATA_TETHER -> startDataTether(world, player, partner, day);
            case FIST_SLAM -> startFistSlam(world, player, day);
            case HAND_GRAB -> startHandGrab(world, player, day);
            case DATA_VIRUS -> startDataVirus(world, player, day);
            case SKY_LASER -> startSkyLaser(world, player, day);
        }
    }

    // 1) Enlace de Datos

    private static void startDataTether(
            ServerWorld world,
            ServerPlayerEntity a,
            @Nullable ServerPlayerEntity b,
            long day
    ) {
        int id = nextAttackId();
        Vec3d anchor = Vec3d.ZERO;
        if (b != null) {
            ACTIVE_TETHERS.add(new ActiveDataTether(id, a.getUuid(), b.getUuid(), anchor, day));
            Text msg = Text.literal("Enlace de Datos: no te alejes más de 7m de " + b.getName().getString())
                    .formatted(Formatting.AQUA);
            Text msgB = Text.literal("Enlace de Datos: no te alejes más de 7m de " + a.getName().getString())
                    .formatted(Formatting.AQUA);
            a.sendMessage(msg, true);
            b.sendMessage(msgB, true);
        } else {
            double ang = RANDOM.nextDouble() * Math.PI * 2.0D;
            double ax = a.getX() + Math.cos(ang) * 1.2D;
            double az = a.getZ() + Math.sin(ang) * 1.2D;
            double ay = resolveOverworldSurfaceY(world, ax, a.getY(), az);
            anchor = new Vec3d(ax, ay, az);
            ACTIVE_TETHERS.add(new ActiveDataTether(id, a.getUuid(), null, anchor, day));
            a.sendMessage(Text.literal("Enlace de Datos: quédate cerca del nodo glitch (7m)")
                    .formatted(Formatting.AQUA), true);
        }
        world.playSound(null, a.getX(), a.getY(), a.getZ(),
                SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE, SoundCategory.HOSTILE, 1.3F, 0.78F);
        broadcastTetherPacket(world, ACTIVE_TETHERS.get(ACTIVE_TETHERS.size() - 1));
    }

    private static void tickDataTethers(MinecraftServer server, ServerWorld world) {
        if (ACTIVE_TETHERS.isEmpty()) {
            return;
        }
        Iterator<ActiveDataTether> it = ACTIVE_TETHERS.iterator();
        while (it.hasNext()) {
            ActiveDataTether t = it.next();
            t.ticksLeft--;
            ServerPlayerEntity a = server.getPlayerManager().getPlayer(t.playerA);
            ServerPlayerEntity b = t.playerB != null ? server.getPlayerManager().getPlayer(t.playerB) : null;
            if (a == null || !a.isAlive() || a.isSpectator() || a.getServerWorld() != world
                    || isPlayerInRestrictedContext(a)
                    || (t.playerB != null && (b == null || !b.isAlive() || b.isSpectator() || b.getServerWorld() != world || isPlayerInRestrictedContext(b)))) {
                broadcastClearOverworldAttack(world, t.attackId);
                it.remove();
                continue;
            }

            Vec3d pa = a.getPos().add(0.0D, 1.0D, 0.0D);
            Vec3d pb = b != null ? b.getPos().add(0.0D, 1.0D, 0.0D) : t.anchor.add(0.0D, 1.0D, 0.0D);
            double dist = pa.distanceTo(pb);

            if (dist > TETHER_MAX_DIST * 0.72D && t.ticksLeft % 10 == 0) {
                float pitch = 0.9F + (float) MathHelper.clamp((dist - TETHER_MAX_DIST * 0.72D) / 2.0D, 0.0D, 0.7D);
                world.playSound(null, a.getX(), a.getY(), a.getZ(),
                        SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), SoundCategory.HOSTILE, 0.9F, pitch);
            }
            if (t.ticksLeft % 2 == 0) {
                int steps = Math.max(4, (int) (dist * 1.5D));
                boolean strained = dist > TETHER_MAX_DIST * 0.72D;
                for (int i = 0; i <= steps; i += 2) {
                    Vec3d p = pa.lerp(pb, i / (double) steps);
                    world.spawnParticles(strained ? CRIMSON_SLASH_DUST : CYAN_GLITCH_DUST, p.x, p.y, p.z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
                }
                broadcastTetherPacket(world, t);
            }

            if (dist > TETHER_MAX_DIST) {
                float dmg = scaleDamage(t.day, 12.0F, 1.5F, 20.0F);
                for (ServerPlayerEntity victim : b != null ? List.of(a, b) : List.of(a)) {
                    if (isDamageable(victim)) {
                        victim.damage(world, world.getDamageSources().magic(), dmg);
                        victim.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 25, 1, false, true, true));
                    }
                    victim.sendMessage(Text.literal("El Enlace de Datos se reventó").formatted(Formatting.DARK_RED), true);
                    world.spawnParticles(CRIMSON_SLASH_DUST, victim.getX(), victim.getBodyY(0.5D), victim.getZ(), 24, 0.4D, 0.6D, 0.4D, 0.05D);
                }
                world.playSound(null, a.getX(), a.getY(), a.getZ(),
                        SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.15F, 1.4F);
                broadcastClearOverworldAttack(world, t.attackId);
                it.remove();
                continue;
            }

            if (t.ticksLeft <= 0) {
                Text ok = Text.literal("Enlace de Datos estabilizado").formatted(Formatting.GREEN);
                a.sendMessage(ok, true);
                if (b != null) {
                    b.sendMessage(ok, true);
                }
                world.playSound(null, a.getX(), a.getY(), a.getZ(),
                        SoundEvents.BLOCK_BEACON_DEACTIVATE, SoundCategory.HOSTILE, 1.0F, 1.5F);
                broadcastClearOverworldAttack(world, t.attackId);
                it.remove();
            }
        }
    }

    private static void broadcastTetherPacket(ServerWorld world, ActiveDataTether t) {
        MinecraftServer server = world.getServer();
        ServerPlayerEntity a = server != null ? server.getPlayerManager().getPlayer(t.playerA) : null;
        if (a == null) {
            return;
        }
        ServerPlayerEntity b = (server != null && t.playerB != null) ? server.getPlayerManager().getPlayer(t.playerB) : null;
        Vec3d pa = a.getPos().add(0.0D, 1.0D, 0.0D);
        Vec3d pb = b != null ? b.getPos().add(0.0D, 1.0D, 0.0D) : t.anchor.add(0.0D, 1.0D, 0.0D);
        float dist = (float) pa.distanceTo(pb);

        List<AntiColossalAttackPayload.TetherEntry> tetherList = List.of(
                new AntiColossalAttackPayload.TetherEntry(
                        t.playerA, t.playerB,
                        t.anchor.x, t.anchor.y, t.anchor.z,
                        Math.max(0, t.ticksLeft), TETHER_DURATION_TICKS,
                        (float) TETHER_MAX_DIST
                )
        );

        for (ServerPlayerEntity p : world.getPlayers(sp -> sp.squaredDistanceTo(a) <= 120.0D * 120.0D)) {
            boolean linked = p.getUuid().equals(t.playerA) || p.getUuid().equals(t.playerB);
            AntiColossalAttackPayload.MechanicHudState hud = linked
                    ? new AntiColossalAttackPayload.MechanicHudState(
                            0, 1,
                            true, Math.max(0, t.ticksLeft), dist, (float) TETHER_MAX_DIST,
                            false, false, 0, 0.0D, 0.0D, 0.0D
                    )
                    : AntiColossalAttackPayload.MechanicHudState.NONE;

            ServerPlayNetworking.send(p, new AntiColossalAttackPayload(
                    t.attackId,
                    AntiColossalAttackPayload.MODE_MECHANIC_HUD,
                    TETHER_DURATION_TICKS - t.ticksLeft,
                    TETHER_DURATION_TICKS,
                    pa.x, pa.y, pa.z, 24.0D,
                    0.0D, 0.0D, 0.0D,
                    0.0D, 0.0D, 0.0D,
                    5.75F,
                    List.of(),
                    -1, 0,
                    hud,
                    tetherList
            ));
        }
    }

    // 2) Puño Colosal encima

    private static void startFistSlam(ServerWorld world, ServerPlayerEntity player, long day) {
        double tx = player.getX();
        double tz = player.getZ();
        double ty = resolveOverworldSurfaceY(world, tx, player.getY(), tz);
        int id = nextAttackId();
        ActiveFistSlam slam = new ActiveFistSlam(id, tx, ty, tz, day);
        ACTIVE_FIST_SLAMS.add(slam);

        player.sendMessage(
                Text.literal("⚠ Puño Colosal encima. Sal del área marcada ⚠")
                        .formatted(Formatting.LIGHT_PURPLE),
                true
        );
        spawnGlitchBurst(world, tx, ty + 1.0D, tz, 20);
        world.playSound(null, tx, ty + 2.0D, tz, ModSounds.ANTI_LON_TERRY_GLITCH, SoundCategory.HOSTILE, 1.5F, 0.85F);
        world.playSound(null, tx, ty + 2.0D, tz, SoundEvents.ENTITY_WARDEN_SONIC_CHARGE, SoundCategory.HOSTILE, 1.4F, 0.78F);
        broadcastFistSlamPacket(world, slam);
    }

    private static void tickFistSlams(MinecraftServer server, ServerWorld world) {
        if (ACTIVE_FIST_SLAMS.isEmpty()) {
            return;
        }
        Iterator<ActiveFistSlam> it = ACTIVE_FIST_SLAMS.iterator();
        while (it.hasNext()) {
            ActiveFistSlam s = it.next();
            s.elapsedTicks++;

            if (s.elapsedTicks == FIST_SLAM_IMPACT_TICK && !s.slammed) {
                s.slammed = true;
                world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, s.targetX, s.targetY + 0.5D, s.targetZ, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                spawnGlitchBurst(world, s.targetX, s.targetY + 0.8D, s.targetZ, 24);
                world.playSound(null, s.targetX, s.targetY + 0.5D, s.targetZ,
                        SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY, SoundCategory.HOSTILE, 2.0F, 0.74F);
                world.playSound(null, s.targetX, s.targetY + 0.5D, s.targetZ,
                        SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.6F, 0.68F);
                world.playSound(null, s.targetX, s.targetY + 0.5D, s.targetZ,
                        ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 1.5F, 0.78F);

                double hitHalf = FIST_SLAM_RADIUS + 0.35D;
                float dmg = scaleDamage(s.day, 14.0F, 2.0F, 24.0F);
                for (ServerPlayerEntity p : world.getPlayers(pl -> !isPlayerGrabbed(pl.getUuid()) && !isPlayerInRestrictedContext(pl))) {
                    if (Math.abs(p.getX() - s.targetX) <= hitHalf
                            && Math.abs(p.getZ() - s.targetZ) <= hitHalf
                            && Math.abs(p.getY() - s.targetY) <= 4.5D) {
                        if (isDamageable(p)) {
                            p.damage(world, world.getDamageSources().magic(), dmg);
                            p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 50, 1, false, true, true));
                            p.takeKnockback(0.95D, s.targetX - p.getX(), s.targetZ - p.getZ());
                            p.addVelocity(0.0D, 0.42D, 0.0D);
                            p.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(p));
                        }
                    }
                }
                broadcastFistSlamPacket(world, s);
            } else if (s.elapsedTicks % 4 == 0 && s.elapsedTicks < FIST_SLAM_TOTAL_TICKS) {
                broadcastFistSlamPacket(world, s);
            }

            if (s.elapsedTicks >= FIST_SLAM_TOTAL_TICKS) {
                broadcastClearOverworldAttack(world, s.attackId);
                it.remove();
            }
        }
    }

    private static void broadcastFistSlamPacket(ServerWorld world, ActiveFistSlam s) {
        for (ServerPlayerEntity p : world.getPlayers(sp ->
                sp.squaredDistanceTo(s.targetX, s.targetY, s.targetZ) <= 140.0D * 140.0D)) {
            ServerPlayNetworking.send(p, new AntiColossalAttackPayload(
                    s.attackId,
                    AntiColossalAttackPayload.MODE_OVERWORLD_FIST_SLAM,
                    s.elapsedTicks,
                    FIST_SLAM_TOTAL_TICKS,
                    s.targetX, s.targetY, s.targetZ, 24.0D,
                    s.targetX, s.targetY, s.targetZ,
                    0.0D, 0.0D, 0.0D,
                    FIST_SLAM_RADIUS,
                    List.of(),
                    -1, 0,
                    AntiColossalAttackPayload.MechanicHudState.NONE,
                    List.of()
            ));
        }
    }

    // 3) Agarre de Mano

    private static void startHandGrab(ServerWorld world, ServerPlayerEntity player, long day) {
        if (AntiLonTerryEntity.isPlayerCurrentlyGrabbed(player) || isPlayerGrabbed(player.getUuid())) {
            startFistSlam(world, player, day);
            return;
        }
        double gx = player.getX();
        double gz = player.getZ();
        double gy = resolveSafeGrabLiftY(world, gx, player.getY(), gz);
        Vec3d grabPos = new Vec3d(gx, gy, gz);
        float handYawRad = (float) Math.toRadians(MathHelper.wrapDegrees(player.getYaw() + 180.0F));
        boolean leftHand = RANDOM.nextBoolean();

        int id = nextAttackId();
        ActiveOverworldGrab grab = new ActiveOverworldGrab(id, player.getUuid(), grabPos, handYawRad, leftHand, day);
        ACTIVE_GRABS.add(grab);
        ACTIVE_GRAB_BY_PLAYER.put(player.getUuid(), grab);

        player.stopRiding();
        player.stopUsingItem();
        player.fallDistance = 0.0F;
        player.setNoGravity(true);
        player.teleport(world, gx, gy, gz, Set.of(), player.getYaw(), player.getPitch(), true);
        player.setVelocity(Vec3d.ZERO);
        player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));

        spawnGlitchBurst(world, gx, gy + 0.8D, gz, 24);
        world.playSound(null, gx, gy, gz, ModSounds.ANTI_LON_TERRY_GLITCH, SoundCategory.HOSTILE, 1.6F, 0.90F);
        world.playSound(null, gx, gy, gz, SoundEvents.ENTITY_WARDEN_DIG, SoundCategory.HOSTILE, 1.3F, 1.25F);
        broadcastGrabPacket(world, grab);
    }

    private static void tickGrabs(MinecraftServer server, ServerWorld world) {
        if (ACTIVE_GRABS.isEmpty()) {
            return;
        }
        Iterator<ActiveOverworldGrab> it = ACTIVE_GRABS.iterator();
        while (it.hasNext()) {
            ActiveOverworldGrab g = it.next();
            if (g.aftermathTicks > 0) {
                g.aftermathTicks--;
                if (g.aftermathTicks <= 0) {
                    broadcastClearOverworldAttack(world, g.attackId);
                    it.remove();
                }
                continue;
            }
            if (g.playerUuid == null) {
                broadcastClearOverworldAttack(world, g.attackId);
                it.remove();
                continue;
            }
            ServerPlayerEntity held = server.getPlayerManager().getPlayer(g.playerUuid);
            if (held == null || !held.isAlive() || held.isSpectator() || held.getServerWorld() != world
                    || isPlayerInRestrictedContext(held)) {
                ACTIVE_GRAB_BY_PLAYER.remove(g.playerUuid);
                if (held != null && !held.isCreative() && !held.isSpectator()) {
                    held.setNoGravity(false);
                    held.fallDistance = 0.0F;
                }
                broadcastClearOverworldAttack(world, g.attackId);
                it.remove();
                continue;
            }

            held.fallDistance = 0.0F;
            held.setNoGravity(true);
            held.setVelocity(Vec3d.ZERO);
            if (held.squaredDistanceTo(g.pos) > 0.08D || (g.ticks % 10 == 0)) {
                held.teleport(world, g.pos.x, g.pos.y, g.pos.z, Set.of(), held.getYaw(), held.getPitch(), false);
            }
            held.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(held));

            boolean changed = false;
            if (checkGrabHandProjectileHits(world, g, held)) {
                changed = true;
                if (g.taps >= HAND_GRAB_REQUIRED_TAPS) {
                    executeGrabEscapeSuccess(world, g, held);
                    continue;
                }
            }

            g.ticks++;
            if (g.ticks >= HAND_GRAB_DURATION_TICKS) {
                executeGrabCrushFailure(world, g, held);
                continue;
            }

            if (changed || g.ticks % 4 == 0) {
                broadcastGrabPacket(world, g);
            }
        }
    }

    public static void handleGrabTap(ServerPlayerEntity player, int attackId) {
        if (player == null || !player.isAlive() || player.isSpectator()) {
            return;
        }
        ActiveOverworldGrab g = ACTIVE_GRAB_BY_PLAYER.get(player.getUuid());
        if (g == null) {
            AntiLonTerryEntity.restoreGravityIfNotGrabbed(player);
            return;
        }
        if (attackId < 0 && g.attackId != attackId) {
            return;
        }
        if (!(player.getWorld() instanceof ServerWorld world)) {
            return;
        }
        long now = world.getTime();
        if (now != g.lastTapWorldTick) {
            g.lastTapWorldTick = now;
            g.tapsInCurrentTick = 0;
        }
        if (g.tapsInCurrentTick >= 2) {
            return;
        }
        g.tapsInCurrentTick++;
        g.taps = Math.min(HAND_GRAB_REQUIRED_TAPS, g.taps + 1);

        float frac = g.taps / (float) HAND_GRAB_REQUIRED_TAPS;
        player.playSoundToPlayer(SoundEvents.BLOCK_AMETHYST_CLUSTER_HIT, SoundCategory.PLAYERS, 0.75F, 1.10F + frac * 0.65F);

        if (g.taps >= HAND_GRAB_REQUIRED_TAPS) {
            executeGrabEscapeSuccess(world, g, player);
        } else {
            broadcastGrabPacket(world, g);
        }
    }

    private static boolean checkGrabHandProjectileHits(ServerWorld world, ActiveOverworldGrab g, ServerPlayerEntity held) {
        if (g.ticks % 40 == 0 && !g.handledProjExpiry.isEmpty()) {
            long nowCleanup = world.getTime();
            g.handledProjExpiry.entrySet().removeIf(entry -> entry.getValue() < nowCleanup);
        }
        Box searchBox = new Box(
                g.pos.x - 3.5D, g.pos.y - 2.0D, g.pos.z - 3.5D,
                g.pos.x + 3.5D, g.pos.y + 4.0D, g.pos.z + 3.5D
        );
        Box handHitBox = new Box(
                g.pos.x - 1.5D, g.pos.y - 0.8D, g.pos.z - 1.5D,
                g.pos.x + 1.5D, g.pos.y + 2.4D, g.pos.z + 1.5D
        );
        List<ProjectileEntity> projectiles = world.getEntitiesByClass(
                ProjectileEntity.class,
                searchBox,
                p -> p.isAlive()
                        && !p.isRemoved()
                        && p.getOwner() instanceof ServerPlayerEntity shooter
                        && !shooter.getUuid().equals(g.playerUuid)
                        && !(p instanceof PersistentProjectileEntity ppe && ppe.isOnGround())
                        && p.getVelocity().lengthSquared() >= 0.008D
        );
        if (projectiles.isEmpty()) {
            return false;
        }
        long now = world.getTime();
        boolean anyHit = false;
        int bonusTaps = Math.max(1, ModConfig.get().antiGrabCoopArrowBonusTaps);
        for (ProjectileEntity proj : projectiles) {
            UUID projId = proj.getUuid();
            Long prevExp = g.handledProjExpiry.get(projId);
            if (prevExp != null && prevExp >= now) {
                continue;
            }
            Vec3d prev = new Vec3d(proj.prevX, proj.prevY, proj.prevZ);
            Vec3d cur = proj.getPos();
            Vec3d next = cur.add(proj.getVelocity());
            Box expanded = handHitBox.expand(0.65D);
            boolean hit = expanded.contains(prev) || expanded.contains(cur) || expanded.raycast(prev, next).isPresent();
            if (!hit) {
                continue;
            }
            g.handledProjExpiry.put(projId, now + 100L);
            g.taps = Math.min(HAND_GRAB_REQUIRED_TAPS, g.taps + bonusTaps);
            anyHit = true;

            if (proj.getOwner() instanceof ServerPlayerEntity shooter) {
                ModAdvancements.grant(shooter, "coop_rescue");
                shooter.sendMessage(Text.literal("✦ Disparo a la mano: +" + bonusTaps + " progreso de rescate")
                        .formatted(Formatting.AQUA), true);
                held.sendMessage(Text.literal("✦ " + shooter.getName().getString() + " debilitó el agarre")
                        .formatted(Formatting.GREEN), true);
            }
            world.spawnParticles(ParticleTypes.CRIT, proj.getX(), proj.getY(), proj.getZ(), 14, 0.35D, 0.35D, 0.35D, 0.12D);
            world.spawnParticles(ParticleTypes.END_ROD, proj.getX(), proj.getY(), proj.getZ(), 8, 0.25D, 0.25D, 0.25D, 0.06D);
            float frac = g.taps / (float) HAND_GRAB_REQUIRED_TAPS;
            world.playSound(null, g.pos.x, g.pos.y + 0.8D, g.pos.z,
                    SoundEvents.BLOCK_AMETHYST_CLUSTER_HIT, SoundCategory.PLAYERS, 1.35F, 1.05F + frac * 0.6F);

            if (proj instanceof TridentEntity || proj instanceof AnoritaTridentEntity) {
                proj.setVelocity(proj.getVelocity().multiply(-0.35D, 0.25D, -0.35D));
            } else if (!(proj instanceof PersistentProjectileEntity ppe) || ppe.getPierceLevel() <= 0) {
                proj.discard();
            }

            if (g.taps >= HAND_GRAB_REQUIRED_TAPS) {
                break;
            }
        }
        return anyHit;
    }

    private static void executeGrabEscapeSuccess(ServerWorld world, ActiveOverworldGrab g, ServerPlayerEntity player) {
        ACTIVE_GRAB_BY_PLAYER.remove(player.getUuid());
        g.playerUuid = null;
        g.outcome = AntiColossalAttackPayload.GRAB_OUTCOME_ESCAPED;
        g.aftermathTicks = HAND_GRAB_AFTERMATH_TICKS;

        player.setNoGravity(false);
        player.fallDistance = 0.0F;
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 60, 0, false, false, true));
        player.setVelocity(0.0D, 0.28D, 0.0D);
        player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
        player.sendMessage(Text.literal("Te safaste del agarre de Anti Lon Terry").formatted(Formatting.AQUA), true);

        world.playSound(null, g.pos.x, g.pos.y, g.pos.z,
                SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.HOSTILE, 1.5F, 0.75F);
        world.playSound(null, g.pos.x, g.pos.y, g.pos.z,
                ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 1.4F, 1.35F);
        spawnGlitchBurst(world, g.pos.x, g.pos.y + 0.9D, g.pos.z, 24);
        broadcastGrabPacket(world, g);
    }

    private static void executeGrabCrushFailure(ServerWorld world, ActiveOverworldGrab g, ServerPlayerEntity player) {
        ACTIVE_GRAB_BY_PLAYER.remove(player.getUuid());
        g.playerUuid = null;
        g.outcome = AntiColossalAttackPayload.GRAB_OUTCOME_CRUSHED;
        g.aftermathTicks = HAND_GRAB_AFTERMATH_TICKS;

        player.setNoGravity(false);
        player.fallDistance = 0.0F;
        player.sendMessage(Text.literal("La mano de Anti Lon Terry te aplastó").formatted(Formatting.RED), true);

        world.playSound(null, g.pos.x, g.pos.y, g.pos.z,
                ModSounds.ANTI_HAND_CRUNCH, SoundCategory.HOSTILE, 1.8F, 0.95F);
        world.playSound(null, g.pos.x, g.pos.y, g.pos.z,
                SoundEvents.ENTITY_TURTLE_EGG_BREAK, SoundCategory.HOSTILE, 1.7F, 0.52F);
        world.playSound(null, g.pos.x, g.pos.y, g.pos.z,
                SoundEvents.BLOCK_BONE_BLOCK_BREAK, SoundCategory.HOSTILE, 1.7F, 0.56F);
        world.playSound(null, g.pos.x, g.pos.y, g.pos.z,
                SoundEvents.ENTITY_WARDEN_ATTACK_IMPACT, SoundCategory.HOSTILE, 1.5F, 0.64F);
        player.playSoundToPlayer(ModSounds.ANTI_HAND_CRUNCH, SoundCategory.HOSTILE, 1.4F, 0.95F);

        spawnGlitchBurst(world, g.pos.x, g.pos.y + 0.8D, g.pos.z, 28);
        broadcastGrabPacket(world, g);

        if (isDamageable(player)) {
            float dmg = scaleDamage(g.day, 15.0F, 2.0F, 24.0F);
            player.damage(world, world.getDamageSources().magic(), dmg);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 60, 1, false, true, true));
        }
    }

    private static void broadcastGrabPacket(ServerWorld world, ActiveOverworldGrab g) {
        List<AntiColossalAttackPayload.GrabEntry> entries = List.of(
                new AntiColossalAttackPayload.GrabEntry(
                        g.playerUuid,
                        g.pos.x, g.pos.y, g.pos.z,
                        g.ticks,
                        g.taps,
                        HAND_GRAB_REQUIRED_TAPS,
                        g.outcome,
                        g.handYawRad,
                        g.leftHand
                )
        );
        for (ServerPlayerEntity p : world.getPlayers(sp -> sp.squaredDistanceTo(g.pos) <= 120.0D * 120.0D)) {
            ServerPlayNetworking.send(p, new AntiColossalAttackPayload(
                    g.attackId,
                    AntiColossalAttackPayload.MODE_HAND_GRAB,
                    g.ticks,
                    HAND_GRAB_DURATION_TICKS,
                    g.pos.x, g.pos.y, g.pos.z, 24.0D,
                    0.0D, 0.0D, 0.0D,
                    0.0D, 0.0D, 0.0D,
                    5.75F,
                    entries,
                    -1, 0,
                    AntiColossalAttackPayload.MechanicHudState.NONE,
                    List.of()
            ));
        }
    }

    // 4) Infección de Virus

    private static void startDataVirus(ServerWorld world, ServerPlayerEntity carrier, long day) {
        Vec3d pad = findVirusPadLocation(world, carrier);
        int id = nextAttackId();
        ActiveDataVirus virus = new ActiveDataVirus(id, carrier.getUuid(), pad, day);
        ACTIVE_VIRUSES.add(virus);

        carrier.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, VIRUS_DURATION_TICKS, 0, false, false, true));
        carrier.sendMessage(
                Text.literal("⚠ Cargas el Virus de Datos: llévalo al Puerto de Descarga dorado ⚠")
                        .formatted(Formatting.GOLD),
                true
        );
        for (ServerPlayerEntity other : world.getPlayers(p -> p != carrier && p.squaredDistanceTo(carrier) <= 28.0D * 28.0D)) {
            other.sendMessage(
                    Text.literal(carrier.getName().getString() + " carga el Virus de Datos: aléjense de él")
                            .formatted(Formatting.GOLD),
                    true
            );
        }
        world.playSound(null, carrier.getX(), carrier.getY(), carrier.getZ(),
                SoundEvents.ENTITY_WARDEN_HEARTBEAT, SoundCategory.HOSTILE, 1.8F, 1.2F);
        broadcastDataVirusPacket(world, virus, carrier);
    }

    private static Vec3d findVirusPadLocation(ServerWorld world, ServerPlayerEntity carrier) {
        double cx = carrier.getX();
        double cy = carrier.getY();
        double cz = carrier.getZ();

        for (int pass = 0; pass < 2; pass++) {
            double minD = pass == 0 ? 10.0D : 7.0D;
            double maxD = pass == 0 ? 14.5D : 10.0D;
            for (int i = 0; i < 14; i++) {
                double ang = RANDOM.nextDouble() * Math.PI * 2.0D;
                double dist = minD + RANDOM.nextDouble() * (maxD - minD);
                double px = cx + Math.cos(ang) * dist;
                double pz = cz + Math.sin(ang) * dist;
                int bx = MathHelper.floor(px);
                int bz = MathHelper.floor(pz);
                if (!world.isChunkLoaded(bx >> 4, bz >> 4)) {
                    continue;
                }
                double py = resolveOverworldSurfaceY(world, px, cy, pz);
                if (Math.abs(py - cy) <= 4.0D) {
                    return new Vec3d(px, py, pz);
                }
            }
        }
        return new Vec3d(cx + 8.0D, resolveOverworldSurfaceY(world, cx + 8.0D, cy, cz), cz);
    }

    private static void tickDataViruses(MinecraftServer server, ServerWorld world) {
        if (ACTIVE_VIRUSES.isEmpty()) {
            return;
        }
        Iterator<ActiveDataVirus> it = ACTIVE_VIRUSES.iterator();
        while (it.hasNext()) {
            ActiveDataVirus v = it.next();
            v.ticksLeft--;
            ServerPlayerEntity carrier = server.getPlayerManager().getPlayer(v.carrierUuid);
            Vec3d pad = v.pad;

            if (v.ticksLeft % 3 == 0) {
                for (int i = 0; i < 16; i++) {
                    double a = Math.PI * 2.0D * i / 16.0D + v.ticksLeft * 0.08D;
                    world.spawnParticles(GOLD_REYNOSA_DUST,
                            pad.x + Math.cos(a) * 1.6D, pad.y + 0.15D, pad.z + Math.sin(a) * 1.6D,
                            1, 0.0D, 0.0D, 0.0D, 0.0D);
                }
                world.spawnParticles(ParticleTypes.END_ROD, pad.x, pad.y + 1.0D, pad.z, 2, 0.1D, 1.2D, 0.1D, 0.01D);
            }

            boolean carrierGone = carrier == null || !carrier.isAlive() || carrier.isSpectator() || carrier.getServerWorld() != world;
            if (!carrierGone && isPlayerInRestrictedContext(carrier)) {
                carrier.removeStatusEffect(StatusEffects.GLOWING);
                broadcastClearOverworldAttack(world, v.attackId);
                it.remove();
                continue;
            }
            if (!carrierGone) {
                if (v.ticksLeft % 4 == 0) {
                    world.spawnParticles(PURPLE_GLITCH_DUST, carrier.getX(), carrier.getBodyY(0.6D), carrier.getZ(),
                            4, 0.35D, 0.5D, 0.35D, 0.01D);
                }
                if (v.ticksLeft % 20 == 0 && v.ticksLeft > 0) {
                    world.playSound(null, carrier.getX(), carrier.getY(), carrier.getZ(),
                            SoundEvents.BLOCK_NOTE_BLOCK_BIT.value(), SoundCategory.HOSTILE, 1.1F,
                            0.6F + (1.0F - v.ticksLeft / (float) VIRUS_DURATION_TICKS));
                }
                if (v.ticksLeft % 2 == 0) {
                    broadcastDataVirusPacket(world, v, carrier);
                }

                double dx = carrier.getX() - pad.x;
                double dz = carrier.getZ() - pad.z;
                if (dx * dx + dz * dz <= 2.1D * 2.1D && Math.abs(carrier.getY() - pad.y) <= 3.0D) {
                    carrier.removeStatusEffect(StatusEffects.GLOWING);
                    carrier.sendMessage(Text.literal("Virus de Datos purgado").formatted(Formatting.GREEN), true);
                    world.spawnParticles(ParticleTypes.FIREWORK, pad.x, pad.y + 1.0D, pad.z, 36, 0.5D, 1.0D, 0.5D, 0.15D);
                    world.playSound(null, pad.x, pad.y, pad.z,
                            SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.HOSTILE, 1.1F, 1.4F);
                    broadcastClearOverworldAttack(world, v.attackId);
                    it.remove();
                    continue;
                }
            }

            if (carrierGone || v.ticksLeft <= 0) {
                Vec3d blast = carrierGone ? pad : carrier.getPos();
                float dmg = scaleDamage(v.day, 14.0F, 2.0F, 22.0F);
                for (ServerPlayerEntity p : world.getPlayers(pl -> !isPlayerGrabbed(pl.getUuid()) && !isPlayerInRestrictedContext(pl))) {
                    if (p.squaredDistanceTo(blast) <= 5.5D * 5.5D && isDamageable(p)) {
                        p.damage(world, world.getDamageSources().magic(), dmg);
                        p.addStatusEffect(new StatusEffectInstance(StatusEffects.WITHER, 60, 1, false, true, true));
                    }
                }
                if (!carrierGone) {
                    carrier.removeStatusEffect(StatusEffects.GLOWING);
                    carrier.sendMessage(Text.literal("El Virus de Datos explotó").formatted(Formatting.RED), true);
                }
                world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, blast.x, blast.y + 1.0D, blast.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                spawnGlitchBurst(world, blast.x, blast.y + 1.0D, blast.z, 36);
                world.playSound(null, blast.x, blast.y, blast.z,
                        SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 1.6F, 0.65F);
                broadcastClearOverworldAttack(world, v.attackId);
                it.remove();
            }
        }
    }

    private static void broadcastDataVirusPacket(ServerWorld world, ActiveDataVirus v, ServerPlayerEntity carrier) {
        for (ServerPlayerEntity p : world.getPlayers(sp ->
                sp == carrier || sp.squaredDistanceTo(carrier) <= 28.0D * 28.0D || sp.squaredDistanceTo(v.pad) <= 28.0D * 28.0D)) {
            boolean isCarrier = p.getUuid().equals(v.carrierUuid);
            AntiColossalAttackPayload.MechanicHudState hud = new AntiColossalAttackPayload.MechanicHudState(
                    0, 1,
                    false, 0, 0.0F, (float) TETHER_MAX_DIST,
                    true, isCarrier, Math.max(0, v.ticksLeft),
                    v.pad.x, v.pad.y, v.pad.z
            );
            ServerPlayNetworking.send(p, new AntiColossalAttackPayload(
                    v.attackId,
                    AntiColossalAttackPayload.MODE_MECHANIC_HUD,
                    VIRUS_DURATION_TICKS - v.ticksLeft,
                    VIRUS_DURATION_TICKS,
                    v.pad.x, v.pad.y, v.pad.z, 24.0D,
                    0.0D, 0.0D, 0.0D,
                    0.0D, 0.0D, 0.0D,
                    5.75F,
                    List.of(),
                    -1, 0,
                    hud,
                    List.of()
            ));
        }
    }

    // 5) Rayo Láser desde el Cielo

    private static void startSkyLaser(ServerWorld world, ServerPlayerEntity player, long day) {
        double tx = player.getX();
        double tz = player.getZ();
        double ty = resolveOverworldSurfaceY(world, tx, player.getY(), tz);
        int id = nextAttackId();
        ActiveSkyLaser laser = new ActiveSkyLaser(id, player.getUuid(), tx, ty, tz, day);
        ACTIVE_SKY_LASERS.add(laser);

        player.sendMessage(
                Text.literal("⚠ Rayo Láser Orbital desde el cielo. Muévete ⚠")
                        .formatted(Formatting.AQUA),
                true
        );
        world.playSound(null, tx, ty + 4.0D, tz,
                SoundEvents.ENTITY_WARDEN_SONIC_CHARGE, SoundCategory.HOSTILE, 1.5F, 1.05F);
        broadcastSkyLaserPacket(world, laser);
    }

    private static void tickSkyLasers(MinecraftServer server, ServerWorld world) {
        if (ACTIVE_SKY_LASERS.isEmpty()) {
            return;
        }
        Iterator<ActiveSkyLaser> it = ACTIVE_SKY_LASERS.iterator();
        while (it.hasNext()) {
            ActiveSkyLaser l = it.next();
            l.elapsedTicks++;

            if (l.elapsedTicks <= SKY_LASER_TRACK_END) {
                ServerPlayerEntity target = server.getPlayerManager().getPlayer(l.targetUuid);
                if (target != null && target.isAlive() && target.getServerWorld() == world) {
                    if (isPlayerInRestrictedContext(target)) {
                        broadcastClearOverworldAttack(world, l.attackId);
                        it.remove();
                        continue;
                    }
                    l.targetX = MathHelper.lerp(0.22D, l.targetX, target.getX());
                    l.targetZ = MathHelper.lerp(0.22D, l.targetZ, target.getZ());
                    l.targetY = resolveOverworldSurfaceY(world, l.targetX, target.getY(), l.targetZ);
                }
            } else if (l.elapsedTicks < SKY_LASER_FIRE_TICK && l.elapsedTicks % 8 == 0) {
                world.playSound(null, l.targetX, l.targetY + 1.0D, l.targetZ,
                        SoundEvents.BLOCK_BEACON_AMBIENT, SoundCategory.HOSTILE, 1.2F,
                        0.95F + 0.5F * ((l.elapsedTicks - SKY_LASER_TRACK_END) / (float) (SKY_LASER_FIRE_TICK - SKY_LASER_TRACK_END)));
            }

            if (l.elapsedTicks == SKY_LASER_FIRE_TICK) {
                LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world, SpawnReason.TRIGGERED);
                if (bolt != null) {
                    bolt.refreshPositionAfterTeleport(l.targetX, l.targetY, l.targetZ);
                    bolt.setCosmetic(true);
                    world.spawnEntity(bolt);
                }
                world.playSound(null, l.targetX, l.targetY + 2.0D, l.targetZ,
                        SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.HOSTILE, 1.7F, 1.15F);
                world.playSound(null, l.targetX, l.targetY + 2.0D, l.targetZ,
                        SoundEvents.ENTITY_GUARDIAN_ATTACK, SoundCategory.HOSTILE, 1.8F, 0.70F);
                world.playSound(null, l.targetX, l.targetY + 2.0D, l.targetZ,
                        ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.HOSTILE, 1.6F, 0.85F);
                spawnGlitchBurst(world, l.targetX, l.targetY + 1.2D, l.targetZ, 26);
            }

            if (l.elapsedTicks >= SKY_LASER_FIRE_TICK && l.elapsedTicks <= SKY_LASER_END_TICK) {
                if (l.elapsedTicks % 2 == 0) {
                    world.spawnParticles(CYAN_GLITCH_DUST, l.targetX, l.targetY + 0.6D, l.targetZ, 5, 1.1D, 0.35D, 1.1D, 0.05D);
                    world.spawnParticles(GOLD_REYNOSA_DUST, l.targetX, l.targetY + 0.6D, l.targetZ, 4, 0.9D, 0.35D, 0.9D, 0.05D);
                    world.spawnParticles(ParticleTypes.FIREWORK, l.targetX, l.targetY + 0.8D, l.targetZ, 3, 0.7D, 0.6D, 0.7D, 0.08D);
                }

                float pulseDmg = scaleDamage(l.day, 5.5F, 0.8F, 9.0F);
                for (ServerPlayerEntity p : world.getPlayers(pl -> !isPlayerGrabbed(pl.getUuid()) && !isPlayerInRestrictedContext(pl))) {
                    double dx = p.getX() - l.targetX;
                    double dz = p.getZ() - l.targetZ;
                    if (dx * dx + dz * dz <= (SKY_LASER_RADIUS + 0.15D) * (SKY_LASER_RADIUS + 0.15D)
                            && p.getY() >= l.targetY - 2.0D
                            && p.getY() <= l.targetY + 46.0D) {
                        int lastHit = l.lastHitByPlayer.getOrDefault(p.getUuid(), -100);
                        if (l.elapsedTicks - lastHit >= 6 && isDamageable(p)) {
                            l.lastHitByPlayer.put(p.getUuid(), l.elapsedTicks);
                            p.damage(world, world.getDamageSources().magic(), pulseDmg);
                            p.setOnFireFor(2.0F);
                            double kDist = Math.hypot(dx, dz);
                            double kx = kDist > 0.05D ? (-dx / kDist) : 1.0D;
                            double kz = kDist > 0.05D ? (-dz / kDist) : 0.0D;
                            p.takeKnockback(0.45D, kx, kz);
                            p.addVelocity(0.0D, 0.28D, 0.0D);
                            p.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(p));
                        }
                    }
                }
            }

            if (l.elapsedTicks % 2 == 0 && l.elapsedTicks < SKY_LASER_TOTAL_TICKS) {
                broadcastSkyLaserPacket(world, l);
            }
            if (l.elapsedTicks >= SKY_LASER_TOTAL_TICKS) {
                broadcastClearOverworldAttack(world, l.attackId);
                it.remove();
            }
        }
    }

    private static void broadcastSkyLaserPacket(ServerWorld world, ActiveSkyLaser l) {
        for (ServerPlayerEntity p : world.getPlayers(sp ->
                sp.squaredDistanceTo(l.targetX, l.targetY, l.targetZ) <= 160.0D * 160.0D)) {
            ServerPlayNetworking.send(p, new AntiColossalAttackPayload(
                    l.attackId,
                    AntiColossalAttackPayload.MODE_SKY_LASER,
                    l.elapsedTicks,
                    SKY_LASER_TOTAL_TICKS,
                    l.targetX, l.targetY, l.targetZ, 24.0D,
                    l.targetX, l.targetY, l.targetZ,
                    0.0D, 0.0D, 0.0D,
                    SKY_LASER_RADIUS,
                    List.of(),
                    -1, 0,
                    AntiColossalAttackPayload.MechanicHudState.NONE,
                    List.of()
            ));
        }
    }

    // Utilidades y desconexión

    public static void onPlayerDisconnect(@Nullable ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        UUID uuid = player.getUuid();
        ActiveOverworldGrab grab = ACTIVE_GRAB_BY_PLAYER.remove(uuid);
        if (player.hasNoGravity() && !player.isCreative() && !player.isSpectator()) {
            player.setNoGravity(false);
            player.fallDistance = 0.0F;
        }
        if (grab != null) {
            grab.playerUuid = null;
            if (player.getWorld() instanceof ServerWorld sw) {
                broadcastClearOverworldAttack(sw, grab.attackId);
            }
            ACTIVE_GRABS.remove(grab);
        }
    }

    private static void broadcastClearOverworldAttack(ServerWorld world, int attackId) {
        AntiColossalAttackPayload clear = AntiColossalAttackPayload.clear(attackId);
        for (ServerPlayerEntity p : world.getPlayers()) {
            ServerPlayNetworking.send(p, clear);
        }
    }

    private static boolean isEligibleOverworldTarget(ServerPlayerEntity player, boolean allowCreative) {
        if (player == null || !player.isAlive() || player.isSpectator()) {
            return false;
        }
        if (player.getServerWorld().getRegistryKey() != World.OVERWORLD) {
            return false;
        }
        if (!allowCreative) {
            if (player.isCreative() || isPlayerInRestrictedContext(player)) {
                return false;
            }
        }
        return !DownedStateManager.isDowned(player);
    }

    private static boolean isDamageable(ServerPlayerEntity player) {
        return player != null
                && player.isAlive()
                && !player.isCreative()
                && !player.isSpectator()
                && !DownedStateManager.isDowned(player);
    }

    private static float scaleDamage(long day, float baseDay10, float perDecade, float maxCap) {
        long safeDay = Math.max(10L, day);
        long extraDecades = Math.max(0L, (safeDay - 10L) / 10L);
        return Math.min(maxCap, baseDay10 + extraDecades * perDecade);
    }

    private static double resolveOverworldSurfaceY(ServerWorld world, double x, double referenceY, double z) {
        int bx = MathHelper.floor(x);
        int bz = MathHelper.floor(z);
        int startY = Math.min(world.getTopYInclusive() - 2, MathHelper.floor(referenceY) + 4);
        int minY = Math.max(world.getBottomY() + 1, MathHelper.floor(referenceY) - 6);
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int y = startY; y >= minY; y--) {
            pos.set(bx, y, bz);
            if (!world.isChunkLoaded(pos)) {
                break;
            }
            if (!world.getBlockState(pos).getCollisionShape(world, pos).isEmpty()
                    && world.getBlockState(pos.up()).getCollisionShape(world, pos.up()).isEmpty()
                    && world.getBlockState(pos.up(2)).getCollisionShape(world, pos.up(2)).isEmpty()) {
                return y + 1.0D;
            }
        }
        return referenceY;
    }

    private static double resolveSafeGrabLiftY(ServerWorld world, double x, double startY, double z) {
        int bx = MathHelper.floor(x);
        int bz = MathHelper.floor(z);
        double bestY = startY;
        BlockPos.Mutable feetPos = new BlockPos.Mutable();
        BlockPos.Mutable headPos = new BlockPos.Mutable();
        double maxTarget = Math.min(world.getTopYInclusive() - 2.0D, startY + 4.8D);
        for (double candY = startY + 0.5D; candY <= maxTarget; candY += 0.5D) {
            feetPos.set(bx, MathHelper.floor(candY + 0.95D), bz);
            headPos.set(bx, MathHelper.floor(candY + 1.75D), bz);
            if (!world.isChunkLoaded(feetPos) || !world.isChunkLoaded(headPos)) {
                break;
            }
            if (world.getBlockState(feetPos).getCollisionShape(world, feetPos).isEmpty()
                    && world.getBlockState(headPos).getCollisionShape(world, headPos).isEmpty()) {
                bestY = candY;
            } else {
                break;
            }
        }
        return bestY;
    }

    private static void spawnGlitchBurst(ServerWorld world, double x, double y, double z, int count) {
        int clamped = Math.min(count, 18);
        world.spawnParticles(CYAN_GLITCH_DUST, x, y, z, clamped, 0.65D, 0.8D, 0.65D, 0.05D);
        world.spawnParticles(PURPLE_GLITCH_DUST, x, y, z, clamped, 0.65D, 0.8D, 0.65D, 0.05D);
    }
}
