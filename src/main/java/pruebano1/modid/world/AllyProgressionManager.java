package pruebano1.modid.world;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;
import pruebano1.modid.entity.AmloAllyEntity;
import pruebano1.modid.entity.CharlieKirkAllyEntity;
import pruebano1.modid.entity.PibbleEntity;
import pruebano1.modid.entity.ValiiUwuEntity;
import pruebano1.modid.item.MarijuanaFoodHelper;
import pruebano1.modid.world.AllyProgressionState.RescueMissionRecord;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AllyProgressionManager {

    public static final int MAX_FREE_GRACE_DEATHS = 3;
    public static final int LOOT_RESCUE_MAX_LEVEL = 4;
    public static final long RESCUE_COOLDOWN_LV2_TICKS = 5L * 24000L; // 5 días de juego
    public static final long RESCUE_COOLDOWN_LV3_TICKS = 3L * 24000L; // 3 días de juego
    public static final long RESCUE_COOLDOWN_LV4_TICKS = 2L * 24000L; // 2 días de juego
    public static final long RESCUE_COOLDOWN_TICKS = RESCUE_COOLDOWN_LV2_TICKS;

    private enum DeathOutcome {
        GRACE_KEEP_ALL,
        NORMAL_DROP
    }

    private record ForcedChunkArea(ServerWorld world, List<ChunkPos> newlyForcedChunks) {
    }

    private static final Map<UUID, DeathOutcome> ACTIVE_DEATH_OUTCOME = new ConcurrentHashMap<>();
    private static final Map<UUID, String> LAST_RESPAWN_NOTE = new ConcurrentHashMap<>();
    private static final Map<String, Long> PLAYER_NPC_AID_COOLDOWN_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, ForcedChunkArea> ACTIVE_SCAN_FORCED_CHUNKS = new ConcurrentHashMap<>();
    private static final Set<LivingEntity> ACTIVE_COMBAT_XP_ALLIES = ConcurrentHashMap.newKeySet();
    private static volatile boolean activeRescuesLikely = true;

    private AllyProgressionManager() {
    }

    public static void onEntityLoaded(Entity entity) {
        if (entity instanceof CharlieKirkAllyEntity || entity instanceof AmloAllyEntity) {
            ACTIVE_COMBAT_XP_ALLIES.add((LivingEntity) entity);
        }
    }

    public static void onEntityUnloaded(Entity entity) {
        if (entity instanceof CharlieKirkAllyEntity || entity instanceof AmloAllyEntity) {
            ACTIVE_COMBAT_XP_ALLIES.remove(entity);
        }
    }

    public static void clearServerCaches() {
        activeRescuesLikely = true;
        ACTIVE_COMBAT_XP_ALLIES.clear();
        ACTIVE_DEATH_OUTCOME.clear();
        LAST_RESPAWN_NOTE.clear();
        PLAYER_NPC_AID_COOLDOWN_UNTIL.clear();
        for (ForcedChunkArea area : ACTIVE_SCAN_FORCED_CHUNKS.values()) {
            for (ChunkPos cp : area.newlyForcedChunks()) {
                area.world().setChunkForced(cp.x, cp.z, false);
            }
        }
        ACTIVE_SCAN_FORCED_CHUNKS.clear();
    }

    private static String aidKey(UUID playerUuid, String npcKey) {
        return playerUuid + ":" + npcKey;
    }

    public static long getAidCooldownSecondsRemaining(
            @Nullable MinecraftServer server,
            @Nullable UUID playerUuid,
            String npcKey
    ) {
        if (server == null || server.getOverworld() == null || playerUuid == null || npcKey == null) {
            return 0L;
        }
        long until = PLAYER_NPC_AID_COOLDOWN_UNTIL.getOrDefault(aidKey(playerUuid, npcKey), 0L);
        long now = server.getOverworld().getTime();
        return Math.max(0L, (until - now + 19L) / 20L);
    }

    public static void setAidCooldownSeconds(
            @Nullable MinecraftServer server,
            @Nullable UUID playerUuid,
            String npcKey,
            int seconds
    ) {
        if (server == null || server.getOverworld() == null || playerUuid == null || npcKey == null) {
            return;
        }
        long now = server.getOverworld().getTime();
        PLAYER_NPC_AID_COOLDOWN_UNTIL.put(aidKey(playerUuid, npcKey), now + Math.max(1, seconds) * 20L);
    }

    private static long currentWorldTime(@Nullable MinecraftServer server) {
        if (server == null || server.getOverworld() == null) {
            return 0L;
        }
        return server.getOverworld().getTimeOfDay();
    }

    private static long sanitizeCooldown(long until, long now, boolean pibble, AllyProgressionState state) {
        if (until > now + RESCUE_COOLDOWN_TICKS * 2L) {
            long clamped = now + RESCUE_COOLDOWN_TICKS;
            if (pibble) {
                state.setPibbleRescueCooldownUntilTick(clamped);
            } else {
                state.setValiiRescueCooldownUntilTick(clamped);
            }
            return clamped;
        }
        return until;
    }

    public static long getRescueCooldownTicksRemaining(@Nullable MinecraftServer server, String allyKey) {
        return getRescueCooldownTicksRemainingForPlayer(server, null, allyKey);
    }

    public static long getRescueCooldownTicksRemainingForPlayer(
            @Nullable MinecraftServer server,
            @Nullable java.util.UUID playerUuid,
            String allyKey
    ) {
        AllyProgressionState state = AllyProgressionState.get(server);
        if (state == null || server == null) {
            return 0L;
        }
        long now = currentWorldTime(server);
        if ("pibble".equals(allyKey)) {
            long raw = playerUuid != null ? state.getPlayerRescueCooldownUntil(playerUuid, true) : state.getPibbleRescueCooldownUntilTick();
            if (raw > now + RESCUE_COOLDOWN_TICKS * 2L) {
                raw = now + RESCUE_COOLDOWN_TICKS;
                if (playerUuid != null) state.setPlayerRescueCooldownUntil(playerUuid, true, raw);
            }
            return Math.max(0L, raw - now);
        }
        if ("valii_uwu".equals(allyKey)) {
            long raw = playerUuid != null ? state.getPlayerRescueCooldownUntil(playerUuid, false) : state.getValiiRescueCooldownUntilTick();
            if (raw > now + RESCUE_COOLDOWN_TICKS * 2L) {
                raw = now + RESCUE_COOLDOWN_TICKS;
                if (playerUuid != null) state.setPlayerRescueCooldownUntil(playerUuid, false, raw);
            }
            return Math.max(0L, raw - now);
        }
        return 0L;
    }

    public static int getMaxLevel(String allyKey) {
        return isLootRescueAlly(allyKey) ? LOOT_RESCUE_MAX_LEVEL : AllyProgressionState.MAX_LEVEL;
    }

    public static int getRescueCooldownDays(int level) {
        if (level >= 4) {
            return 2;
        }
        if (level == 3) {
            return 3;
        }
        return 5;
    }

    public static long getRescueCooldownTicks(int level) {
        return getRescueCooldownDays(level) * 24000L;
    }

    public static int getAllyLevel(@Nullable MinecraftServer server, String allyKey) {
        AllyProgressionState state = AllyProgressionState.get(server);
        int raw = state == null ? 1 : state.getAllyLevel(allyKey);
        return Math.min(getMaxLevel(allyKey), raw);
    }

    public static boolean isLootRescueAlly(String allyKey) {
        return "pibble".equals(allyKey) || "valii_uwu".equals(allyKey);
    }

    public static int getUpgradeCostCoins(int currentLevel) {
        return Math.max(4, 4 * currentLevel);
    }

    public static int getUpgradeCostCoins(String allyKey, int currentLevel) {
        if (isLootRescueAlly(allyKey)) {
            if (currentLevel >= LOOT_RESCUE_MAX_LEVEL) {
                return 0;
            }
            return currentLevel <= 1 ? 16 : 15;
        }
        return getUpgradeCostCoins(currentLevel);
    }

    public static int getUpgradeCostDiamonds(String allyKey, int currentLevel) {
        if (isLootRescueAlly(allyKey)) {
            if (currentLevel >= LOOT_RESCUE_MAX_LEVEL) {
                return 0;
            }
            return currentLevel <= 1 ? 32 : 40;
        }
        return 0;
    }

    public static int getUpgradeCostScarletIngots(String allyKey, int currentLevel) {
        return 0;
    }

    public static int getRequiredXpForNextLevel(int currentLevel) {
        return Math.max(100, currentLevel * 120);
    }

    public static int getRequiredXpForNextLevel(String allyKey, int currentLevel) {
        if (isLootRescueAlly(allyKey)) {
            return currentLevel <= 1 ? 800 : currentLevel * 200;
        }
        return getRequiredXpForNextLevel(currentLevel);
    }

    public static boolean handlePlayerDeathDropInventory(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        if (world.getGameRules().getBoolean(GameRules.KEEP_INVENTORY) || player.isSpectator()) {
            ACTIVE_DEATH_OUTCOME.remove(player.getUuid());
            return false;
        }

        DeathOutcome already = ACTIVE_DEATH_OUTCOME.get(player.getUuid());
        if (already != null) {
            return already != DeathOutcome.NORMAL_DROP;
        }

        MinecraftServer server = player.getServer();
        AllyProgressionState state = AllyProgressionState.get(server);
        if (server == null || state == null) {
            return false;
        }

        int deathNum = state.incrementPlayerDeathCount(player.getUuid());
        if (deathNum <= MAX_FREE_GRACE_DEATHS) {
            ACTIVE_DEATH_OUTCOME.put(player.getUuid(), DeathOutcome.GRACE_KEEP_ALL);
            int remaining = MAX_FREE_GRACE_DEATHS - deathNum;
            LAST_RESPAWN_NOTE.put(
                    player.getUuid(),
                    "GRACE:" + deathNum + ":" + remaining
            );
            return true;
        }

        // Desde la 4.ª muerte el loot cae normalmente; el rescate de Pibble/Valii se solicita manualmente desde su menú
        ACTIVE_DEATH_OUTCOME.put(player.getUuid(), DeathOutcome.NORMAL_DROP);
        LAST_RESPAWN_NOTE.put(player.getUuid(), "LOSS");
        return false;
    }

    public static boolean isSuppressingDropInventory(ServerPlayerEntity player) {
        return ACTIVE_DEATH_OUTCOME.get(player.getUuid()) == DeathOutcome.GRACE_KEEP_ALL;
    }

    public static boolean shouldSuppressXpDrop(ServerPlayerEntity player) {
        return ACTIVE_DEATH_OUTCOME.get(player.getUuid()) == DeathOutcome.GRACE_KEEP_ALL;
    }

    public static boolean shouldKeepGraceOnRespawn(ServerPlayerEntity oldPlayer) {
        return ACTIVE_DEATH_OUTCOME.get(oldPlayer.getUuid()) == DeathOutcome.GRACE_KEEP_ALL;
    }

    public static boolean consumeGraceCopyOnRespawn(ServerPlayerEntity newPlayer, ServerPlayerEntity oldPlayer) {
        DeathOutcome out = ACTIVE_DEATH_OUTCOME.remove(oldPlayer.getUuid());
        if (out == DeathOutcome.GRACE_KEEP_ALL) {
            newPlayer.getInventory().clone(oldPlayer.getInventory());
            newPlayer.experienceLevel = oldPlayer.experienceLevel;
            newPlayer.totalExperience = oldPlayer.totalExperience;
            newPlayer.experienceProgress = oldPlayer.experienceProgress;
            newPlayer.setScore(oldPlayer.getScore());
            return true;
        }
        return false;
    }

    public static void onPlayerRespawn(ServerPlayerEntity player, boolean deadRespawn) {
        if (!deadRespawn) {
            return;
        }
        ACTIVE_DEATH_OUTCOME.remove(player.getUuid());
        String note = LAST_RESPAWN_NOTE.remove(player.getUuid());
        if (note == null) {
            return;
        }
        if (note.startsWith("GRACE:")) {
            String[] parts = note.split(":");
            String used = parts.length > 1 ? parts[1] : "?";
            String left = parts.length > 2 ? parts[2] : "0";
            if ("0".equals(left)) {
                player.sendMessage(
                        Text.literal("[Protección Inicial] Usaste tu última muerte sin pérdidas (3/3). Desde la siguiente tu loot caerá al morir; habla con Pibble o Valii Uwu (Nv. 2) y elige 'Recoger Loot Perdido' para pedir que lo recuperen.")
                                .formatted(Formatting.GOLD),
                        false
                );
            } else {
                player.sendMessage(
                        Text.literal("[Protección Inicial] Conservaste todo tu inventario y experiencia (muerte " + used + "/3; te quedan " + left + ").")
                                .formatted(Formatting.GREEN),
                        false
                );
            }
        } else if ("LOSS".equals(note)) {
            MinecraftServer server = player.getServer();
            AllyProgressionState state = AllyProgressionState.get(server);
            int pibbleLv = state == null ? 1 : state.getAllyLevel("pibble");
            int valiiLv = state == null ? 1 : state.getAllyLevel("valii_uwu");
            boolean pibbleReady = pibbleLv >= 2
                    && getRescueCooldownTicksRemainingForPlayer(server, player.getUuid(), "pibble") <= 0L;
            boolean valiiReady = valiiLv >= 2
                    && getRescueCooldownTicksRemainingForPlayer(server, player.getUuid(), "valii_uwu") <= 0L;
            if (pibbleReady || valiiReady) {
                String who = (pibbleReady && valiiReady) ? "Pibble o Valii Uwu"
                        : (pibbleReady ? "Pibble" : "Valii Uwu");
                player.sendMessage(
                        Text.literal("[Rescate Nv. 2] Tu loot cayó donde moriste. Interactúa con " + who
                                + " y selecciona 'Recoger Loot Perdido' en su menú para mandarlo a recogerlo.")
                                .formatted(Formatting.AQUA),
                        false
                );
            } else {
                String msg;
                if (pibbleLv < 2 && valiiLv < 2) {
                    msg = "Se agotaron tus 3 muertes gratuitas. Sube a Pibble o Valii Uwu a Nivel 2 para desbloquear 'Recoger Loot Perdido'.";
                } else {
                    msg = "Se agotaron tus 3 muertes gratuitas y Pibble/Valii están en enfriamiento de rescate.";
                }
                player.sendMessage(Text.literal("[Aviso] " + msg).formatted(Formatting.YELLOW), false);
            }
        }
    }

    public static void tickServer(MinecraftServer server) {
        if (server == null) {
            return;
        }
        if (!activeRescuesLikely && server.getTicks() % 40 != 0) {
            return;
        }
        AllyProgressionState state = AllyProgressionState.get(server);
        if (state == null || state.getRescueMissions().isEmpty()) {
            activeRescuesLikely = false;
            return;
        }
        activeRescuesLikely = true;
        List<RescueMissionRecord> copy = new ArrayList<>(state.getRescueMissions());
        for (RescueMissionRecord rec : copy) {
            tickSingleRescue(server, state, rec);
        }
    }

    private static void tickSingleRescue(MinecraftServer server, AllyProgressionState state, RescueMissionRecord rec) {
        rec.timerTicks++;
        if (rec.timerTicks % 100 == 0) {
            state.markDirty();
        }

        if (rec.phase != 0) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(rec.playerUuid);
            if (player == null || !player.isAlive() || player.isRemoved() || rec.timerTicks < 15) {
                return;
            }
            LivingEntity ally = StoryNpcManager.findNpcByKey(server, rec.allyKey);
            ServerWorld deathWorld = resolveWorld(server, rec.deathDimId);
            // Fase 1
            finishRescuePhase1(server, state, rec, player, ally);
            return;
        }

        LivingEntity ally = StoryNpcManager.findNpcByKey(server, rec.allyKey);
        ServerWorld deathWorld = resolveWorld(server, rec.deathDimId);

        if (rec.phase == 0) {
            if (rec.timerTicks == 1 && deathWorld != null) {
                if (rec.pendingGroundScan) {
                    ensureScanChunksForced(rec.playerUuid, deathWorld, BlockPos.ofFloored(rec.deathX, rec.deathY, rec.deathZ));
                }
                ensureAllyAtLocation(server, ally, rec.allyKey, deathWorld, rec.deathX, rec.deathY, rec.deathZ);
            }
            if (rec.timerTicks % 10 == 0 && deathWorld != null) {
                deathWorld.spawnParticles(ParticleTypes.CLOUD, rec.deathX, rec.deathY + 0.4D, rec.deathZ,
                        8, 0.4D, 0.3D, 0.4D, 0.03D);
            }
            if (rec.pendingGroundScan && deathWorld != null
                    && (rec.timerTicks == 10 || rec.timerTicks == 20 || rec.timerTicks == 30 || rec.timerTicks >= 45)) {
                collectGroundLootAtDeathPos(deathWorld, rec);
            }
            if (rec.timerTicks >= 45) {
                if (rec.pendingGroundScan) {
                    rec.pendingGroundScan = false;
                    ServerPlayerEntity player = server.getPlayerManager().getPlayer(rec.playerUuid);
                    if (rec.lootStacks.isEmpty()) {
                        returnAllyAfterScan(server, ally, rec.allyKey, player);
                        releaseScanChunksForced(rec.playerUuid);
                        if (player != null && player.isAlive() && !player.isRemoved()) {
                            String allyName = "pibble".equals(rec.allyKey) ? "Pibble" : "Valii Uwu";
                            String msg = "Fui a revisar donde te enfriaron ("
                                    + (int) Math.floor(rec.deathX) + ", " + (int) Math.floor(rec.deathZ)
                                    + ") y ya no había ni madres tirado. Tu rescate Nv. 2 sigue listo pa cuando lo ocupes we.";
                            if (ally != null && ally.isAlive()) {
                                StoryDialogueManager.sendSinglePlayerSkippableDialogue(player, ally, allyName, List.of(msg), false);
                            } else {
                                player.sendMessage(
                                        Text.literal("[" + allyName + "] ")
                                                .formatted("pibble".equals(rec.allyKey) ? Formatting.AQUA : Formatting.LIGHT_PURPLE)
                                                .append(Text.literal(msg).formatted(Formatting.YELLOW)),
                                        false
                                );
                            }
                        }
                        state.removeRescueMission(rec);
                        return;
                    }
                    long cdTicks = getRescueCooldownTicks(getAllyLevel(server, rec.allyKey));
                    state.setPlayerRescueCooldownUntil(
                            rec.playerUuid,
                            "pibble".equals(rec.allyKey),
                            currentWorldTime(server) + cdTicks
                    );
                    returnAllyAfterScan(server, ally, rec.allyKey, player);
                    releaseScanChunksForced(rec.playerUuid);
                } else {
                    releaseScanChunksForced(rec.playerUuid);
                }
                rec.phase = 1;
                rec.timerTicks = 0;
                state.markDirty();
            }
            return;
        }

        state.removeRescueMission(rec);
    }

    private static void finishRescuePhase1(
            MinecraftServer server,
            AllyProgressionState state,
            RescueMissionRecord rec,
            ServerPlayerEntity player,
            @Nullable LivingEntity ally
    ) {
        ServerWorld targetWorld = player.getServerWorld();
        Vec3d ahead = player.getPos().add(player.getRotationVector().multiply(1.4D));
        double dropY = player.getY() + 0.55D;
        ensureAllyAtLocation(server, ally, rec.allyKey, targetWorld, ahead.x, dropY + 0.4D, ahead.z);

        for (ItemStack st : rec.lootStacks) {
            if (!st.isEmpty()) {
                ItemEntity drop = new ItemEntity(targetWorld, player.getX(), player.getY() + 0.35D, player.getZ(), st.copy());
                drop.setPickupDelay(0);
                drop.setOwner(player.getUuid());
                drop.setVelocity(
                        (targetWorld.random.nextDouble() - 0.5D) * 0.14D,
                        0.22D,
                        (targetWorld.random.nextDouble() - 0.5D) * 0.14D
                );
                targetWorld.spawnEntity(drop);
            }
        }

        targetWorld.spawnParticles(ParticleTypes.HEART, player.getX(), player.getBodyY(0.8D), player.getZ(),
                16, 0.55D, 0.5D, 0.55D, 0.04D);
        targetWorld.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.9F, 1.35F);

        String allyName = "pibble".equals(rec.allyKey) ? "Pibble" : "Valii Uwu";
        int cdDays = getRescueCooldownDays(getAllyLevel(server, rec.allyKey));
        player.sendMessage(
                Text.literal("[" + allyName + "] ")
                        .formatted("pibble".equals(rec.allyKey) ? Formatting.AQUA : Formatting.LIGHT_PURPLE)
                        .append(Text.literal("Aquí tienes todas tus cosas de vuelta we. Mi rescate entra en recarga por " + cdDays + " días.")
                                .formatted(Formatting.GOLD)),
                false
        );

        state.removeRescueMission(rec);
    }

    public static void tryManualRecoverLostLoot(
            ServerPlayerEntity player,
            LivingEntity ally,
            String allyKey,
            String displayName
    ) {
        if (!"pibble".equals(allyKey) && !"valii_uwu".equals(allyKey)) {
            return;
        }
        MinecraftServer server = player.getServer();
        AllyProgressionState state = AllyProgressionState.get(server);
        if (server == null || state == null) {
            return;
        }

        int level = getAllyLevel(server, allyKey);
        if (level < 2) {
            player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 0.85F, 0.72F);
            player.sendMessage(
                    Text.literal("Sube a " + displayName + " a Nivel 2 ("
                                    + getUpgradeCostCoins(allyKey, 1) + " Tony Coins o "
                                    + getUpgradeCostDiamonds(allyKey, 1)
                                    + " Diamantes) para desbloquear el Rescate de Loot Perdido.")
                            .formatted(Formatting.YELLOW),
                    false
            );
            return;
        }

        for (RescueMissionRecord rec : new ArrayList<>(state.getRescueMissions())) {
            if (player.getUuid().equals(rec.playerUuid)) {
                if (rec.phase == 0 && rec.pendingGroundScan) {
                    StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                            player,
                            ally,
                            displayName,
                            List.of("Ya voy en camino a revisar donde moriste, aguanta un segundo we."),
                            false
                    );
                    return;
                }
                rec.phase = 1;
                rec.timerTicks = 15;
                tickSingleRescue(server, state, rec);
                return;
            }
        }

        long remTicks = getRescueCooldownTicksRemainingForPlayer(server, player.getUuid(), allyKey);
        if (remTicks > 0L) {
            long mins = Math.max(1L, (remTicks + 1199L) / 1200L);
            player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 0.85F, 0.72F);
            StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                    player,
                    ally,
                    displayName,
                    List.of("Aguanta we, todavía me estoy recuperando del último mandado. Mi rescate de loot recarga en ~" + mins + " min."),
                    false
            );
            return;
        }

        Optional<GlobalPos> lastDeath = player.getLastDeathPos();
        if (lastDeath.isPresent()) {
            ServerWorld deathWorld = server.getWorld(lastDeath.get().dimension());
            BlockPos deathPos = lastDeath.get().pos();
            if (deathWorld != null) {
                ensureScanChunksForced(player.getUuid(), deathWorld, deathPos);
                RescueMissionRecord rec = new RescueMissionRecord(
                        player.getUuid(),
                        allyKey,
                        deathWorld.getRegistryKey().getValue().toString(),
                        deathPos.getX() + 0.5D,
                        deathPos.getY() + 0.5D,
                        deathPos.getZ() + 0.5D,
                        List.of()
                );
                rec.pendingGroundScan = true;
                activeRescuesLikely = true;
                state.addRescueMission(rec);
                String line = "pibble".equals(allyKey)
                        ? "Va we, voy en chinga a revisar (" + deathPos.getX() + ", " + deathPos.getZ()
                                + ") pa recoger todo tu loot tirado y traértelo."
                        : "Ahí voy volando a (" + deathPos.getX() + ", " + deathPos.getZ()
                                + ") a revisar tu tiradero y traerte tus cosas de vuelta uwu.";
                StoryDialogueManager.sendSinglePlayerSkippableDialogue(player, ally, displayName, List.of(line), false);
                return;
            }
        }

        String emptyLine = "Me asomé pero ni rastro de que hayas valido verga recientemente we. Como ya soy Nivel 2, cuando mueras después de tus 3 muertes gratis ven y pídeme 'Recoger Loot Perdido' en mi menú.";
        StoryDialogueManager.sendSinglePlayerSkippableDialogue(player, ally, displayName, List.of(emptyLine), false);
    }

    private static void ensureScanChunksForced(UUID playerUuid, ServerWorld deathWorld, BlockPos centerPos) {
        if (ACTIVE_SCAN_FORCED_CHUNKS.containsKey(playerUuid)) {
            return;
        }
        int baseCx = centerPos.getX() >> 4;
        int baseCz = centerPos.getZ() >> 4;
        List<ChunkPos> newlyForced = new ArrayList<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int cx = baseCx + dx;
                int cz = baseCz + dz;
                if (!deathWorld.getForcedChunks().contains(ChunkPos.toLong(cx, cz))) {
                    deathWorld.setChunkForced(cx, cz, true);
                    newlyForced.add(new ChunkPos(cx, cz));
                }
                deathWorld.getChunk(cx, cz);
            }
        }
        ACTIVE_SCAN_FORCED_CHUNKS.put(playerUuid, new ForcedChunkArea(deathWorld, newlyForced));
    }

    private static void releaseScanChunksForced(UUID playerUuid) {
        ForcedChunkArea removed = ACTIVE_SCAN_FORCED_CHUNKS.remove(playerUuid);
        if (removed == null) {
            return;
        }
        for (ChunkPos cp : removed.newlyForcedChunks()) {
            boolean stillNeeded = false;
            for (ForcedChunkArea other : ACTIVE_SCAN_FORCED_CHUNKS.values()) {
                if (other.world() == removed.world() && other.newlyForcedChunks().contains(cp)) {
                    stillNeeded = true;
                    break;
                }
            }
            if (!stillNeeded) {
                removed.world().setChunkForced(cp.x, cp.z, false);
            }
        }
    }

    private static void collectGroundLootAtDeathPos(ServerWorld deathWorld, RescueMissionRecord rec) {
        Box searchBox = Box.of(new Vec3d(rec.deathX, rec.deathY, rec.deathZ), 36.0D, 48.0D, 36.0D);
        for (ItemEntity ie : deathWorld.getEntitiesByClass(ItemEntity.class, searchBox, Entity::isAlive)) {
            if (ie.getStack().isEmpty()) {
                continue;
            }
            NbtCompound tag = new NbtCompound();
            ie.writeCustomDataToNbt(tag);
            UUID ownerUuid = tag.containsUuid("Owner") ? tag.getUuid("Owner") : null;
            if (ownerUuid == null || rec.playerUuid.equals(ownerUuid)) {
                rec.lootStacks.add(ie.getStack().copy());
                ie.discard();
            }
        }
    }

    private static void returnAllyAfterScan(
            MinecraftServer server,
            @Nullable LivingEntity ally,
            String allyKey,
            @Nullable ServerPlayerEntity player
    ) {
        if (player != null && player.isAlive() && !player.isRemoved()) {
            ServerWorld targetWorld = player.getServerWorld();
            Vec3d ahead = player.getPos().add(player.getRotationVector().multiply(1.4D));
            ensureAllyAtLocation(server, ally, allyKey, targetWorld, ahead.x, player.getY() + 0.95D, ahead.z);
            return;
        }
        if (server.getOverworld() != null) {
            if ("pibble".equals(allyKey)) {
                PibbleManager.summonOrRecoverToLobby(server.getOverworld());
            } else {
                ValiiUwuManager.summonOrRecoverToLobby(server.getOverworld());
            }
        }
    }

    private static void ensureAllyAtLocation(
            MinecraftServer server,
            @Nullable LivingEntity ally,
            String allyKey,
            ServerWorld destWorld,
            double x,
            double y,
            double z
    ) {
        if (ally == null || !ally.isAlive()) {
            return;
        }
        destWorld.getChunk(BlockPos.ofFloored(x, y, z));
        ally.teleport(destWorld, x, y + 0.4D, z, Set.of(), ally.getYaw(), 0.0F, false);
        ally.setVelocity(Vec3d.ZERO);
        if (ally instanceof PibbleEntity pibble) {
            PibbleManager.updateTrackedLocation(destWorld, pibble);
        } else if (ally instanceof ValiiUwuEntity valii) {
            ValiiUwuManager.updateTrackedLocation(destWorld, valii);
        }
    }

    @Nullable
    private static ServerWorld resolveWorld(MinecraftServer server, String dimId) {
        Identifier id = Identifier.tryParse(dimId);
        return id == null ? server.getOverworld() : server.getWorld(RegistryKey.of(RegistryKeys.WORLD, id));
    }

    public static void awardCombatXpNearby(ServerWorld world, LivingEntity killed, DamageSource source) {
        if (ACTIVE_COMBAT_XP_ALLIES.isEmpty() || !(killed instanceof HostileEntity) || source == null || world.getServer() == null) {
            return;
        }
        AllyProgressionState state = AllyProgressionState.get(world.getServer());
        if (state == null) {
            return;
        }
        int gain = Math.max(8, Math.min(45, (int) (killed.getMaxHealth() / 4.0F)));
        double maxDistSq = 24.0D * 24.0D;
        for (LivingEntity ally : ACTIVE_COMBAT_XP_ALLIES) {
            if (ally.isRemoved() || !ally.isAlive() || ally.getWorld() != world) {
                continue;
            }
            if (ally.squaredDistanceTo(killed) > maxDistSq) {
                continue;
            }
            String key = resolveAllyKey(ally);
            if (key != null) {
                addXpAndMaybeLevelUp(world.getServer(), ally, key, resolveAllyDisplayName(key), gain);
            }
        }
    }

    public static void awardCombatXpNearby(ServerWorld world, net.minecraft.util.math.Vec3d pos, double radius, int gain) {
        if (ACTIVE_COMBAT_XP_ALLIES.isEmpty() || world == null || pos == null || gain <= 0 || world.getServer() == null) {
            return;
        }
        double maxDistSq = radius * radius;
        for (LivingEntity ally : ACTIVE_COMBAT_XP_ALLIES) {
            if (ally.isRemoved() || !ally.isAlive() || ally.getWorld() != world) {
                continue;
            }
            if (ally.squaredDistanceTo(pos) > maxDistSq) {
                continue;
            }
            String key = resolveAllyKey(ally);
            if (key != null) {
                addXpAndMaybeLevelUp(world.getServer(), ally, key, resolveAllyDisplayName(key), gain);
            }
        }
    }

    public static void tryUpgradeAllyByMenu(ServerPlayerEntity player, LivingEntity ally, String allyKey, String displayName) {
        MinecraftServer server = player.getServer();
        AllyProgressionState state = AllyProgressionState.get(server);
        if (server == null || state == null) {
            return;
        }
        int maxLevel = getMaxLevel(allyKey);
        int level = Math.min(maxLevel, state.getAllyLevel(allyKey));
        if (level >= maxLevel) {
            player.sendMessage(Text.literal(displayName + " ya alcanzó el nivel máximo (Nv. " + maxLevel + ").").formatted(Formatting.GOLD), true);
            return;
        }

        int coinCost = getUpgradeCostCoins(allyKey, level);
        int diamondCost = getUpgradeCostDiamonds(allyKey, level);
        if (!player.isCreative()) {
            if (isLootRescueAlly(allyKey)) {
                boolean preferDiamonds = (player.getMainHandStack().isOf(Items.DIAMOND) || player.getOffHandStack().isOf(Items.DIAMOND))
                        && countItemInInventory(player, Items.DIAMOND) >= diamondCost;
                boolean paid = false;
                if (preferDiamonds) {
                    paid = consumeItemCount(player, Items.DIAMOND, diamondCost);
                } else if (consumeItemCount(player, ModItem.TONY_COIN, coinCost)) {
                    paid = true;
                } else if (diamondCost > 0 && consumeItemCount(player, Items.DIAMOND, diamondCost)) {
                    paid = true;
                }
                if (!paid) {
                    player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 0.8F, 0.7F);
                    player.sendMessage(
                            Text.literal("Para subir a " + displayName + " a Nv. " + (level + 1)
                                            + " necesitas " + coinCost + " Tony Coins o " + diamondCost + " Diamantes.")
                                    .formatted(Formatting.YELLOW),
                            false
                    );
                    return;
                }
            } else {
                int foodCost = 2;
                if (!consumeItemCount(player, ModItem.TONY_COIN, coinCost)) {
                    if (!consumeMarijuanaInfusedFoods(player, foodCost)) {
                        player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 0.8F, 0.7F);
                        player.sendMessage(
                                Text.literal("Para subir a " + displayName + " a Nv. " + (level + 1)
                                                + " necesitas " + coinCost + " Tony Coins o " + foodCost + " comidas potenciadas con marijuana.")
                                        .formatted(Formatting.YELLOW),
                                false
                        );
                        return;
                    }
                }
            }
        }

        int nextLevel = level + 1;
        state.setAllyLevel(allyKey, nextLevel);
        state.setAllyXp(allyKey, 0);
        applyAllyLevelStats(ally, nextLevel);

        if (isLootRescueAlly(allyKey) && nextLevel >= 2) {
            long capUntil = currentWorldTime(server) + getRescueCooldownTicks(nextLevel);
            boolean isPibble = "pibble".equals(allyKey);
            for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                long curUntil = state.getPlayerRescueCooldownUntil(sp.getUuid(), isPibble);
                if (curUntil > capUntil) {
                    state.setPlayerRescueCooldownUntil(sp.getUuid(), isPibble, capUntil);
                }
            }
        }

        ServerWorld sw = player.getServerWorld();
        sw.spawnParticles(ParticleTypes.FIREWORK, ally.getX(), ally.getBodyY(0.8D), ally.getZ(), 22, 0.45D, 0.45D, 0.45D, 0.08D);
        sw.playSound(null, ally.getX(), ally.getY(), ally.getZ(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.NEUTRAL, 1.0F, 1.25F);

        Text msg = Text.literal("[Aliado +] ").formatted(Formatting.GOLD)
                .append(Text.literal(displayName).formatted(Formatting.AQUA))
                .append(Text.literal(" subió a Nivel " + nextLevel + "/" + maxLevel + ".").formatted(Formatting.GREEN));
        player.sendMessage(msg, false);
        if (isLootRescueAlly(allyKey)) {
            if (nextLevel == 2) {
                player.sendMessage(
                        Text.literal("Habilidad Nv. 2 desbloqueada. Si mueres desde la 4.ª muerte, habla con " + displayName + " y elige 'Recoger Loot Perdido' en su menú para que vaya por tu loot (cooldown 5 días).")
                                .formatted(Formatting.LIGHT_PURPLE),
                        false
                );
            } else if (nextLevel == 3) {
                player.sendMessage(
                        Text.literal("Rescate de Loot mejorado en " + displayName + ": el enfriamiento bajó a 3 días.")
                                .formatted(Formatting.LIGHT_PURPLE),
                        false
                );
            } else if (nextLevel >= 4) {
                player.sendMessage(
                        Text.literal("Rescate de Loot al máximo en " + displayName + ": el enfriamiento bajó a 2 días.")
                                .formatted(Formatting.LIGHT_PURPLE),
                        false
                );
            }
        }
    }

    private static void addXpAndMaybeLevelUp(MinecraftServer server, LivingEntity ally, String allyKey, String displayName, int gain) {
        if (isLootRescueAlly(allyKey)) {
            return;
        }
        AllyProgressionState state = AllyProgressionState.get(server);
        if (state == null) {
            return;
        }
        int maxLevel = getMaxLevel(allyKey);
        int level = state.getAllyLevel(allyKey);
        if (level >= maxLevel) {
            return;
        }
        int xp = state.getAllyXp(allyKey) + gain;
        int req = getRequiredXpForNextLevel(allyKey, level);
        if (xp >= req) {
            xp -= req;
            int nextLevel = Math.min(maxLevel, level + 1);
            state.setAllyLevel(allyKey, nextLevel);
            applyAllyLevelStats(ally, nextLevel);
            Text msg = Text.literal("[Aliado +] ").formatted(Formatting.GOLD)
                    .append(Text.literal(displayName + " subió a Nivel " + nextLevel + "/" + maxLevel + " por experiencia de combate.").formatted(Formatting.GREEN));
            for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                sp.sendMessage(msg, false);
            }
        }
        state.setAllyXp(allyKey, xp);
    }

    public static void applyAllyLevelStats(LivingEntity ally, int level) {
        int extraLevels = Math.max(0, level - 1);
        EntityAttributeInstance hp = ally.getAttributeInstance(EntityAttributes.MAX_HEALTH);
        if (hp != null) {
            double base = 40.0D;
            if (ally instanceof ValiiUwuEntity) base = 60.0D;
            else if (ally instanceof CharlieKirkAllyEntity || ally instanceof AmloAllyEntity) base = 120.0D;
            hp.setBaseValue(Math.max(hp.getBaseValue(), base + extraLevels * 15.0D));
            ally.setHealth(ally.getMaxHealth());
        }
        EntityAttributeInstance dmg = ally.getAttributeInstance(EntityAttributes.ATTACK_DAMAGE);
        if (dmg != null && extraLevels > 0) {
            dmg.setBaseValue(Math.max(dmg.getBaseValue(), 7.0D + extraLevels * 2.5D));
        }
        ally.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 100, 1, false, true, false));
    }

    @Nullable
    private static String resolveAllyKey(LivingEntity entity) {
        if (entity instanceof PibbleEntity) return "pibble";
        if (entity instanceof ValiiUwuEntity) return "valii_uwu";
        if (entity instanceof CharlieKirkAllyEntity) return "charlie_kirk_ally";
        if (entity instanceof AmloAllyEntity) return "amlo_ally";
        return null;
    }

    private static String resolveAllyDisplayName(String key) {
        return switch (key) {
            case "pibble" -> "Pibble";
            case "valii_uwu" -> "Valii Uwu";
            case "charlie_kirk_ally" -> "Charlie Kirk";
            case "amlo_ally" -> "AMLO";
            default -> "Aliado";
        };
    }

    private static int countItemInInventory(ServerPlayerEntity player, net.minecraft.item.Item item) {
        PlayerInventory inv = player.getInventory();
        int total = 0;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack st = inv.getStack(i);
            if (st.isOf(item)) {
                total += st.getCount();
            }
        }
        return total;
    }

    private static boolean consumeItemCount(ServerPlayerEntity player, net.minecraft.item.Item item, int count) {
        PlayerInventory inv = player.getInventory();
        if (countItemInInventory(player, item) < count) {
            return false;
        }
        int remaining = count;
        for (int i = 0; i < inv.size() && remaining > 0; i++) {
            ItemStack st = inv.getStack(i);
            if (st.isOf(item)) {
                int take = Math.min(remaining, st.getCount());
                st.decrement(take);
                remaining -= take;
            }
        }
        inv.markDirty();
        return true;
    }

    private static boolean consumeMarijuanaInfusedFoods(ServerPlayerEntity player, int count) {
        PlayerInventory inv = player.getInventory();
        int total = 0;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack st = inv.getStack(i);
            if (MarijuanaFoodHelper.isMarijuanaInfused(st)) {
                total += st.getCount();
            }
        }
        if (total < count) {
            return false;
        }
        int remaining = count;
        for (int i = 0; i < inv.size() && remaining > 0; i++) {
            ItemStack st = inv.getStack(i);
            if (MarijuanaFoodHelper.isMarijuanaInfused(st)) {
                int take = Math.min(remaining, st.getCount());
                st.decrement(take);
                remaining -= take;
            }
        }
        inv.markDirty();
        return true;
    }
}
