package pruebano1.modid.world;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.block.NetherWartBlock;
import net.minecraft.block.SweetBerryBushBlock;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnchantmentLevelEntry;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.BlazeEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.GhastEntity;
import net.minecraft.entity.mob.HoglinEntity;
import net.minecraft.entity.mob.MagmaCubeEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.PiglinBruteEntity;
import net.minecraft.entity.mob.PiglinEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.WitherSkeletonEntity;
import net.minecraft.entity.mob.ZoglinEntity;
import net.minecraft.entity.mob.ZombifiedPiglinEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.EntityTypeTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.ServerStatHandler;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.LonTerryMaskShrineEntity;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.network.DailyMissionSyncPayload;
import pruebano1.modid.world.DailyMissionCatalog.DailyMissionDef;
import pruebano1.modid.world.DailyMissionState.PlayerMissionRecord;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DailyMissionManager {

    private record StatBaseline(int cycleId, long travelCmBase, int fishBase, int breedBase) {
    }

    private record EnchantPick(RegistryKey<Enchantment> key, int level) {
    }

    private static final List<EnchantPick> HIGH_ENCHANT_POOL = List.of(
            new EnchantPick(Enchantments.SHARPNESS, 5),
            new EnchantPick(Enchantments.PROTECTION, 4),
            new EnchantPick(Enchantments.MENDING, 1),
            new EnchantPick(Enchantments.UNBREAKING, 3),
            new EnchantPick(Enchantments.EFFICIENCY, 5),
            new EnchantPick(Enchantments.LOOTING, 3),
            new EnchantPick(Enchantments.FORTUNE, 3),
            new EnchantPick(Enchantments.POWER, 5),
            new EnchantPick(Enchantments.FEATHER_FALLING, 4)
    );

    private static final float DAILY_JOKE_CHANCE = 0.35F;
    private static final float FIVE_DAY_JOKE_CHANCE = 0.25F;
    private static final Map<UUID, StatBaseline> STAT_BASELINES = new ConcurrentHashMap<>();
    private static final Map<UUID, Float> DAMAGE_BUFFER = new ConcurrentHashMap<>();
    private static final Map<UUID, StatBaseline> FIVE_DAY_BASELINES = new ConcurrentHashMap<>();
    private static final Map<UUID, Float> FIVE_DAY_DAMAGE_BUFFER = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_SHRINE_INTERACT_TICK = new ConcurrentHashMap<>();
    private static final java.util.Set<UUID> PENDING_SYNC_PLAYERS = ConcurrentHashMap.newKeySet();
    private static int serverTickCounter = 0;

    private DailyMissionManager() {
    }

    public static void clearServerCaches() {
        STAT_BASELINES.clear();
        DAMAGE_BUFFER.clear();
        FIVE_DAY_BASELINES.clear();
        FIVE_DAY_DAMAGE_BUFFER.clear();
        LAST_SHRINE_INTERACT_TICK.clear();
        PENDING_SYNC_PLAYERS.clear();
        serverTickCounter = 0;
    }

    public static void registerCommands(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(
                CommandManager.literal("misiondiaria")
                        .requires(source -> source.hasPermissionLevel(2))
                        .then(CommandManager.literal("activar")
                                .executes(ctx -> activateNewDailyCycle(ctx.getSource()))
                        )
                        .then(CommandManager.literal("nueva")
                                .executes(ctx -> activateNewDailyCycle(ctx.getSource()))
                        )
                        .then(CommandManager.literal("desactivar")
                                .executes(ctx -> deactivateDailyCycle(ctx.getSource()))
                        )
                        .then(CommandManager.literal("estado")
                                .executes(ctx -> reportDailyStatus(ctx.getSource()))
                        )
                        .then(CommandManager.literal("reasignar")
                                .then(CommandManager.argument("jugador", EntityArgumentType.player())
                                        .executes(ctx -> reassignPlayerMission(
                                                ctx.getSource(),
                                                EntityArgumentType.getPlayer(ctx, "jugador")
                                        ))
                                )
                        )
                        .then(CommandManager.literal("completar")
                                .then(CommandManager.argument("jugador", EntityArgumentType.player())
                                        .executes(ctx -> forceCompletePlayerMission(
                                                ctx.getSource(),
                                                EntityArgumentType.getPlayer(ctx, "jugador")
                                        ))
                                )
                        )
                        .then(CommandManager.literal("broma")
                                .executes(ctx -> assignJokeMissionAdmin(ctx.getSource(), ctx.getSource().getPlayerOrThrow()))
                                .then(CommandManager.argument("jugador", EntityArgumentType.player())
                                        .executes(ctx -> assignJokeMissionAdmin(
                                                ctx.getSource(),
                                                EntityArgumentType.getPlayer(ctx, "jugador")
                                        ))
                                )
                        )
        );
    }

    private static int activateNewDailyCycle(ServerCommandSource source) {
        MinecraftServer server = source.getServer();
        DailyMissionState state = DailyMissionState.get(server);
        if (state == null) {
            return 0;
        }
        String today = LocalDate.now().toString();
        int count = startNewDailyCycle(server, state, today, true);
        int cycle = state.getActiveCycleId();
        source.sendFeedback(
                () -> Text.translatable("message.prueba_no1.daily_mission.admin_activated", cycle, today, count)
                        .formatted(Formatting.GREEN),
                true
        );
        return Math.max(1, count);
    }

    private static int startNewDailyCycle(MinecraftServer server, DailyMissionState state, String dateLabel, boolean manualTrigger) {
        int nextCycle = Math.max(1, state.getHighestCycleId() + 1);
        state.setActiveCycleId(nextCycle);
        state.setCycleDateLabel(dateLabel);
        state.setLastAutoRealDate(dateLabel);
        DAMAGE_BUFFER.clear();

        List<ServerPlayerEntity> players = new ArrayList<>(server.getPlayerManager().getPlayerList());
        int completedDungeons = countCompletedDungeons(server);
        List<DailyMissionDef> shuffled = new ArrayList<>(DailyMissionCatalog.eligibleForStageCount(completedDungeons));
        Collections.shuffle(shuffled, new java.util.Random(server.getOverworld().getRandom().nextLong()));

        int idx = 0;
        for (ServerPlayerEntity player : players) {
            PlayerMissionRecord rec = state.getOrCreateRecord(player.getUuid());
            DailyMissionDef chosen = pickMissionWithJokeChance(
                    shuffled, idx, rec.getMissionId(), server.getOverworld().getRandom(), DAILY_JOKE_CHANCE
            );
            idx++;
            assignMissionToRecord(server, state, player, rec, chosen, nextCycle, 2.15F, false);
            PlayerMissionRecord fiveRec = ensureFiveDayRecord(server, state, player);
            syncToPlayer(player, state, rec, fiveRec, false);
            net.minecraft.text.MutableText msg = Text.literal("[Misión Diaria · " + dateLabel + "] ")
                    .formatted(Formatting.GOLD)
                    .append(Text.translatable(chosen.titleKey()).formatted(Formatting.AQUA));
            if (!chosen.isJoke()) {
                msg = msg.append(Text.literal(" (" + rec.getTarget() + ")").formatted(Formatting.YELLOW));
            }
            player.sendMessage(msg, false);
            player.playSoundToPlayer(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.85F, 1.15F);
        }

        ensureLobbyMaskShrine(server.getOverworld(), false);
        return players.size();
    }

    private static void startNewFiveDayCycle(MinecraftServer server, DailyMissionState state, int cycleId) {
        int startDay = (cycleId - 1) * 5 + 1;
        int endDay = cycleId * 5;
        String label = "Días " + startDay + "-" + endDay;
        state.setActiveFiveDayCycleId(cycleId);
        state.setFiveDayLabel(label);
        FIVE_DAY_DAMAGE_BUFFER.clear();

        List<ServerPlayerEntity> players = new ArrayList<>(server.getPlayerManager().getPlayerList());
        int completedDungeons = countCompletedDungeons(server);
        List<DailyMissionDef> shuffled = new ArrayList<>(DailyMissionCatalog.eligibleForStageCount(completedDungeons));
        Collections.shuffle(shuffled, new java.util.Random(server.getOverworld().getRandom().nextLong() ^ (cycleId * 7919L)));

        int idx = 0;
        for (ServerPlayerEntity player : players) {
            PlayerMissionRecord dailyRec = ensurePlayerRecord(server, state, player);
            PlayerMissionRecord fiveRec = state.getOrCreateFiveDayRecord(player.getUuid());
            String avoid = dailyRec.getMissionId();
            DailyMissionDef chosen = pickMissionWithJokeChance(
                    shuffled, idx, avoid, server.getOverworld().getRandom(), FIVE_DAY_JOKE_CHANCE
            );
            idx++;
            assignMissionToRecord(server, state, player, fiveRec, chosen, cycleId, 1.15F, true);
            syncToPlayer(player, state, dailyRec, fiveRec, false);
            net.minecraft.text.MutableText msg = Text.literal("[Misión Cada 5 Días · " + label + "] ")
                    .formatted(Formatting.DARK_AQUA)
                    .append(Text.translatable(chosen.titleKey()).formatted(Formatting.YELLOW));
            if (!chosen.isJoke()) {
                msg = msg.append(Text.literal(" (" + fiveRec.getTarget() + ")").formatted(Formatting.GRAY));
            }
            player.sendMessage(msg, false);
        }
    }

    private static int deactivateDailyCycle(ServerCommandSource source) {
        MinecraftServer server = source.getServer();
        DailyMissionState state = DailyMissionState.get(server);
        if (state == null) {
            return 0;
        }
        state.setActiveCycleId(0);
        STAT_BASELINES.clear();
        DAMAGE_BUFFER.clear();

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            PlayerMissionRecord rec = state.getRecords().get(player.getUuid());
            PlayerMissionRecord fiveRec = state.getFiveDayRecords().get(player.getUuid());
            syncToPlayer(player, state, rec, fiveRec, false);
        }
        source.sendFeedback(
                () -> Text.translatable("message.prueba_no1.daily_mission.admin_deactivated").formatted(Formatting.YELLOW),
                true
        );
        return 1;
    }

    private static int reassignPlayerMission(ServerCommandSource source, ServerPlayerEntity targetPlayer) {
        MinecraftServer server = source.getServer();
        DailyMissionState state = DailyMissionState.get(server);
        if (state == null || state.getActiveCycleId() <= 0) {
            source.sendError(Text.translatable("message.prueba_no1.daily_mission.no_active_mission"));
            return 0;
        }
        PlayerMissionRecord rec = state.getOrCreateRecord(targetPlayer.getUuid());
        int completedDungeons = countCompletedDungeons(server);
        List<DailyMissionDef> pool = new ArrayList<>(DailyMissionCatalog.eligibleForStageCount(completedDungeons));
        Collections.shuffle(pool, new java.util.Random(targetPlayer.getRandom().nextLong()));
        float jokeChance = isJokeMission(rec) ? 0.0F : DAILY_JOKE_CHANCE;
        DailyMissionDef chosen = pickMissionWithJokeChance(pool, 0, rec.getMissionId(), targetPlayer.getRandom(), jokeChance);
        assignMissionToRecord(server, state, targetPlayer, rec, chosen, state.getActiveCycleId(), 2.15F, false);
        PlayerMissionRecord fiveRec = ensureFiveDayRecord(server, state, targetPlayer);
        syncToPlayer(targetPlayer, state, rec, fiveRec, false);
        targetPlayer.sendMessage(
                Text.translatable("message.prueba_no1.daily_mission.reassigned_player", Text.translatable(chosen.titleKey()))
                        .formatted(Formatting.AQUA),
                false
        );
        source.sendFeedback(
                () -> Text.translatable(
                        "message.prueba_no1.daily_mission.admin_reassigned",
                        targetPlayer.getName(),
                        Text.translatable(chosen.titleKey())
                ).formatted(Formatting.GREEN),
                true
        );
        return 1;
    }

    private static int assignJokeMissionAdmin(ServerCommandSource source, ServerPlayerEntity targetPlayer) {
        MinecraftServer server = source.getServer();
        DailyMissionState state = DailyMissionState.get(server);
        if (state == null) {
            return 0;
        }
        if (state.getActiveCycleId() <= 0) {
            startNewDailyCycle(server, state, LocalDate.now().toString(), true);
        }
        PlayerMissionRecord rec = state.getOrCreateRecord(targetPlayer.getUuid());
        DailyMissionDef chosen = pickJokeMission(rec.getMissionId(), targetPlayer.getRandom());
        assignMissionToRecord(server, state, targetPlayer, rec, chosen, state.getActiveCycleId(), 1.0F, false);
        PlayerMissionRecord fiveRec = ensureFiveDayRecord(server, state, targetPlayer);
        syncToPlayer(targetPlayer, state, rec, fiveRec, false);
        targetPlayer.sendMessage(
                Text.literal("[Misión Diaria] ")
                        .formatted(Formatting.GOLD)
                        .append(Text.translatable(chosen.titleKey()).formatted(Formatting.AQUA)),
                false
        );
        targetPlayer.playSoundToPlayer(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.85F, 1.15F);
        source.sendFeedback(
                () -> Text.literal("Misión broma asignada a ")
                        .append(targetPlayer.getName())
                        .append(": ")
                        .append(Text.translatable(chosen.titleKey()))
                        .formatted(Formatting.GREEN),
                true
        );
        return 1;
    }

    private static int forceCompletePlayerMission(ServerCommandSource source, ServerPlayerEntity targetPlayer) {
        MinecraftServer server = source.getServer();
        DailyMissionState state = DailyMissionState.get(server);
        if (state == null || state.getActiveCycleId() <= 0) {
            source.sendError(Text.translatable("message.prueba_no1.daily_mission.no_active_mission"));
            return 0;
        }
        PlayerMissionRecord rec = ensurePlayerRecord(server, state, targetPlayer);
        if (isJokeMission(rec)) {
            completeJokeMissionAndReplace(server, state, targetPlayer, false);
            source.sendFeedback(
                    () -> Text.literal("Misión broma completada y cambiada a normal para ")
                            .append(targetPlayer.getName())
                            .append(".")
                            .formatted(Formatting.GREEN),
                    true
            );
            return 1;
        }
        boolean newlyCompleted = !rec.isCompleted();
        rec.setProgress(rec.getTarget());
        rec.setCompleted(true);
        state.markDirty();
        PlayerMissionRecord fiveRec = ensureFiveDayRecord(server, state, targetPlayer);
        syncToPlayer(targetPlayer, state, rec, fiveRec, newlyCompleted);
        source.sendFeedback(
                () -> Text.translatable("message.prueba_no1.daily_mission.admin_completed", targetPlayer.getName())
                        .formatted(Formatting.GREEN),
                true
        );
        return 1;
    }

    private static int reportDailyStatus(ServerCommandSource source) {
        MinecraftServer server = source.getServer();
        DailyMissionState state = DailyMissionState.get(server);
        if (state == null || state.getActiveCycleId() <= 0) {
            source.sendFeedback(
                    () -> Text.translatable("message.prueba_no1.daily_mission.status_inactive").formatted(Formatting.YELLOW),
                    false
            );
            return 1;
        }
        int cycle = state.getActiveCycleId();
        source.sendFeedback(
                () -> Text.literal("Ciclo #" + cycle + " (" + state.getCycleDateLabel() + ") · 5D #"
                        + state.getActiveFiveDayCycleId() + " (" + state.getFiveDayLabel() + ")").formatted(Formatting.GOLD),
                false
        );
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            PlayerMissionRecord rec = ensurePlayerRecord(server, state, player);
            DailyMissionDef def = DailyMissionCatalog.byId(rec.getMissionId());
            String status = rec.isClaimed() ? "Reclamada" : (rec.isCompleted() ? "Lista" : "En curso");
            Text title = def != null ? Text.translatable(def.titleKey()) : Text.literal(rec.getMissionId());
            source.sendFeedback(
                    () -> Text.literal(" - ").append(player.getName()).append(": ").append(title)
                            .append(" (" + rec.getProgress() + "/" + rec.getTarget() + ") [" + status + "]")
                            .formatted(Formatting.GRAY),
                    false
            );
        }
        return 1;
    }

    public static void onPlayerJoin(ServerPlayerEntity player) {
        MinecraftServer server = player.getServer();
        DailyMissionState state = DailyMissionState.get(server);
        if (state == null) {
            return;
        }
        checkAutoSchedules(server, state);
        PlayerMissionRecord rec = state.getActiveCycleId() > 0 ? ensurePlayerRecord(server, state, player) : null;
        if (rec != null) {
            restoreBaselineForRecord(player, state.getActiveCycleId(), rec, STAT_BASELINES);
        }
        PlayerMissionRecord fiveRec = state.getActiveFiveDayCycleId() > 0 ? ensureFiveDayRecord(server, state, player) : null;
        if (fiveRec != null) {
            restoreBaselineForRecord(player, state.getActiveFiveDayCycleId(), fiveRec, FIVE_DAY_BASELINES);
        }
        syncToPlayer(player, state, rec, fiveRec, false);
    }

    public static void onPlayerDisconnect(UUID playerUuid) {
        if (playerUuid != null) {
            STAT_BASELINES.remove(playerUuid);
            DAMAGE_BUFFER.remove(playerUuid);
            FIVE_DAY_BASELINES.remove(playerUuid);
            FIVE_DAY_DAMAGE_BUFFER.remove(playerUuid);
            LAST_SHRINE_INTERACT_TICK.remove(playerUuid);
            PENDING_SYNC_PLAYERS.remove(playerUuid);
        }
    }

    private static void checkAutoSchedules(MinecraftServer server, DailyMissionState state) {
        if (server == null || state == null) {
            return;
        }
        String today = LocalDate.now().toString();
        if (!today.equals(state.getLastAutoRealDate())) {
            startNewDailyCycle(server, state, today, false);
        }
        ServerWorld ow = server.getOverworld();
        if (ow != null) {
            int fiveCycle = (int) ((ow.getTimeOfDay() / 24000L) / 5L) + 1;
            if (fiveCycle > state.getActiveFiveDayCycleId()) {
                startNewFiveDayCycle(server, state, fiveCycle);
            }
        }
    }

    public static void tickServer(MinecraftServer server) {
        serverTickCounter++;
        if (serverTickCounter % 40 == 0 && server.getOverworld() != null) {
            ensureLobbyMaskShrine(server.getOverworld(), false);
        }
        if (serverTickCounter % 20 != 0) {
            return;
        }
        DailyMissionState state = DailyMissionState.get(server);
        if (state == null) {
            return;
        }
        if (serverTickCounter % 100 == 0) {
            checkAutoSchedules(server, state);
        }
        int cycle = state.getActiveCycleId();
        int fiveCycle = state.getActiveFiveDayCycleId();
        if (cycle <= 0 && fiveCycle <= 0) {
            return;
        }

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (player.isSpectator()) {
                continue;
            }
            if (cycle > 0) {
                PlayerMissionRecord rec = ensurePlayerRecord(server, state, player);
                if (!rec.isCompleted()) {
                    tickStatProgressForRecord(state, player, rec, cycle, STAT_BASELINES, false);
                }
            }
            if (fiveCycle > 0) {
                PlayerMissionRecord fiveRec = ensureFiveDayRecord(server, state, player);
                if (!fiveRec.isCompleted()) {
                    tickStatProgressForRecord(state, player, fiveRec, fiveCycle, FIVE_DAY_BASELINES, true);
                }
            }
        }
        if (!PENDING_SYNC_PLAYERS.isEmpty()) {
            state.markDirty();
            for (UUID syncId : PENDING_SYNC_PLAYERS) {
                ServerPlayerEntity sp = server.getPlayerManager().getPlayer(syncId);
                if (sp != null) {
                    PlayerMissionRecord dailyRec = cycle > 0 ? state.getRecords().get(syncId) : null;
                    PlayerMissionRecord fiveRec = fiveCycle > 0 ? state.getFiveDayRecords().get(syncId) : null;
                    syncToPlayer(sp, state, dailyRec, fiveRec, false);
                }
            }
            PENDING_SYNC_PLAYERS.clear();
        }
    }

    private static void tickStatProgressForRecord(
            DailyMissionState state,
            ServerPlayerEntity player,
            PlayerMissionRecord rec,
            int cycle,
            Map<UUID, StatBaseline> baselineMap,
            boolean isFiveDay
    ) {
        String missionId = rec.getMissionId();
        if ("travel_blocks".equals(missionId) || "catch_fish".equals(missionId) || "breed_animals".equals(missionId)) {
            StatBaseline base = baselineMap.computeIfAbsent(
                    player.getUuid(),
                    id -> createRestoredBaseline(player, cycle, rec)
            );
            if (base.cycleId() != cycle) {
                base = createRestoredBaseline(player, cycle, rec);
                baselineMap.put(player.getUuid(), base);
            }
            int statProgress = switch (missionId) {
                case "travel_blocks" -> (int) Math.max(0L, (readTravelCm(player.getStatHandler()) - base.travelCmBase()) / 100L);
                case "catch_fish" -> Math.max(0, readFishCaught(player.getStatHandler()) - base.fishBase());
                case "breed_animals" -> Math.max(0, readAnimalsBred(player.getStatHandler()) - base.breedBase());
                default -> rec.getProgress();
            };
            if (statProgress > rec.getProgress()) {
                setMissionProgress(state, player, rec, statProgress);
            }
        }
    }

    public static void onEntityKilled(ServerWorld world, LivingEntity victim, DamageSource source) {
        if (world == null || victim == null || source == null) {
            return;
        }
        ServerPlayerEntity killer = resolvePlayerAttacker(source);
        if (killer == null || killer.isSpectator() || killer == victim) {
            return;
        }
        MinecraftServer server = world.getServer();
        DailyMissionState state = DailyMissionState.get(server);
        if (state == null) {
            return;
        }
        if (state.getActiveCycleId() > 0) {
            PlayerMissionRecord rec = ensurePlayerRecord(server, state, killer);
            if (!rec.isCompleted() && matchesKillMission(rec.getMissionId(), victim)) {
                addMissionProgress(state, killer, rec, 1);
            }
        }
        if (state.getActiveFiveDayCycleId() > 0) {
            PlayerMissionRecord fiveRec = ensureFiveDayRecord(server, state, killer);
            if (!fiveRec.isCompleted() && matchesKillMission(fiveRec.getMissionId(), victim)) {
                addMissionProgress(state, killer, fiveRec, 1);
            }
        }
    }

    private static boolean matchesKillMission(String missionId, LivingEntity victim) {
        return switch (missionId) {
            case "kill_hostiles" -> victim instanceof Monster;
            case "kill_undead" -> victim.getType().isIn(EntityTypeTags.UNDEAD);
            case "kill_creepers" -> victim instanceof CreeperEntity;
            case "kill_spiders" -> victim instanceof SpiderEntity;
            case "kill_nether_mobs" -> isNetherMob(victim);
            case "kill_endermen" -> victim instanceof EndermanEntity;
            default -> false;
        };
    }

    public static void onAfterEntityDamaged(LivingEntity victim, DamageSource source, float damageTaken, boolean blocked) {
        if (blocked || damageTaken <= 0.0F || victim == null || !(victim instanceof Monster)) {
            return;
        }
        ServerPlayerEntity attacker = resolvePlayerAttacker(source);
        if (attacker == null || attacker.isSpectator() || attacker == victim) {
            return;
        }
        MinecraftServer server = attacker.getServer();
        DailyMissionState state = DailyMissionState.get(server);
        if (state == null) {
            return;
        }
        if (state.getActiveCycleId() > 0) {
            applyDamageProgress(state, attacker, ensurePlayerRecord(server, state, attacker), source, damageTaken, DAMAGE_BUFFER);
        }
        if (state.getActiveFiveDayCycleId() > 0) {
            applyDamageProgress(state, attacker, ensureFiveDayRecord(server, state, attacker), source, damageTaken, FIVE_DAY_DAMAGE_BUFFER);
        }
    }

    private static void applyDamageProgress(
            DailyMissionState state,
            ServerPlayerEntity attacker,
            PlayerMissionRecord rec,
            DamageSource source,
            float damageTaken,
            Map<UUID, Float> bufferMap
    ) {
        if (rec.isCompleted()) {
            return;
        }
        if ("deal_hostile_damage".equals(rec.getMissionId())) {
            float buffered = bufferMap.getOrDefault(attacker.getUuid(), 0.0F) + damageTaken;
            int whole = (int) Math.floor(buffered);
            bufferMap.put(attacker.getUuid(), buffered - whole);
            if (whole > 0) {
                addMissionProgress(state, attacker, rec, whole);
            }
        } else if ("ranged_hits".equals(rec.getMissionId()) && source.getSource() instanceof ProjectileEntity) {
            addMissionProgress(state, attacker, rec, 1);
        }
    }

    public static void onBlockBroken(World world, net.minecraft.entity.player.PlayerEntity player, BlockPos pos, BlockState blockState) {
        if (world.isClient() || !(player instanceof ServerPlayerEntity sp) || sp.isCreative() || sp.isSpectator()) {
            return;
        }
        MinecraftServer server = sp.getServer();
        DailyMissionState state = DailyMissionState.get(server);
        if (state == null) {
            return;
        }
        if (state.getActiveCycleId() > 0) {
            PlayerMissionRecord rec = ensurePlayerRecord(server, state, sp);
            if (!rec.isCompleted() && matchesBlockMission(rec.getMissionId(), blockState)) {
                addMissionProgress(state, sp, rec, 1);
            }
        }
        if (state.getActiveFiveDayCycleId() > 0) {
            PlayerMissionRecord fiveRec = ensureFiveDayRecord(server, state, sp);
            if (!fiveRec.isCompleted() && matchesBlockMission(fiveRec.getMissionId(), blockState)) {
                addMissionProgress(state, sp, fiveRec, 1);
            }
        }
    }

    private static boolean matchesBlockMission(String missionId, BlockState blockState) {
        return switch (missionId) {
            case "mine_ores" -> isOreBlock(blockState);
            case "mine_stone" -> isStoneBlock(blockState);
            case "chop_logs" -> blockState.isIn(BlockTags.LOGS);
            case "harvest_crops" -> isMatureCropBlock(blockState);
            default -> false;
        };
    }

    public static void handleMaskShrineInteract(ServerPlayerEntity player, LonTerryMaskShrineEntity shrine) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        long nowTick = server.getOverworld() != null ? server.getOverworld().getTime() : 0L;
        Long lastTick = LAST_SHRINE_INTERACT_TICK.get(player.getUuid());
        if (lastTick != null && Math.abs(nowTick - lastTick) < 8L) {
            return;
        }
        LAST_SHRINE_INTERACT_TICK.put(player.getUuid(), nowTick);

        DailyMissionState state = DailyMissionState.get(server);
        if (state == null || (state.getActiveCycleId() <= 0 && state.getActiveFiveDayCycleId() <= 0)) {
            player.sendMessage(
                    Text.translatable("message.prueba_no1.daily_mission.no_active_mission").formatted(Formatting.YELLOW),
                    false
            );
            player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 0.7F, 0.85F);
            return;
        }

        PlayerMissionRecord dailyRec = state.getActiveCycleId() > 0 ? ensurePlayerRecord(server, state, player) : null;
        PlayerMissionRecord fiveRec = state.getActiveFiveDayCycleId() > 0 ? ensureFiveDayRecord(server, state, player) : null;

        boolean replacedJoke = false;
        if (dailyRec != null && isJokeMission(dailyRec)) {
            replacedJoke |= completeJokeMissionAndReplace(server, state, player, false);
        }
        if (fiveRec != null && isJokeMission(fiveRec)) {
            replacedJoke |= completeJokeMissionAndReplace(server, state, player, true);
        }

        boolean dailyClaimable = dailyRec != null && !isJokeMission(dailyRec) && dailyRec.isCompleted() && !dailyRec.isClaimed();
        boolean fiveClaimable = fiveRec != null && !isJokeMission(fiveRec) && fiveRec.isCompleted() && !fiveRec.isClaimed();

        if (!dailyClaimable && !fiveClaimable) {
            if (replacedJoke) {
                return;
            }
            if ((dailyRec == null || !dailyRec.isClaimed()) && dailyRec != null && !dailyRec.isCompleted()) {
                DailyMissionDef def = DailyMissionCatalog.byId(dailyRec.getMissionId());
                Text title = def != null ? Text.translatable(def.titleKey()) : Text.literal(dailyRec.getMissionId());
                player.sendMessage(
                        Text.translatable("message.prueba_no1.daily_mission.in_progress", title, dailyRec.getProgress(), dailyRec.getTarget())
                                .formatted(Formatting.GOLD),
                        false
                );
            } else if (fiveRec != null && !fiveRec.isCompleted()) {
                DailyMissionDef def = DailyMissionCatalog.byId(fiveRec.getMissionId());
                Text title = def != null ? Text.translatable(def.titleKey()) : Text.literal(fiveRec.getMissionId());
                player.sendMessage(
                        Text.literal("Misión 5 Días: ").append(title)
                                .append(" (" + fiveRec.getProgress() + "/" + fiveRec.getTarget() + ")").formatted(Formatting.AQUA),
                        false
                );
            } else {
                player.sendMessage(
                        Text.translatable("message.prueba_no1.daily_mission.already_claimed").formatted(Formatting.AQUA),
                        false
                );
                player.playSoundToPlayer(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.7F, 1.25F);
                return;
            }
            player.playSoundToPlayer(SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 0.65F, 1.0F);
            return;
        }

        List<ItemStack> allDrops = new ArrayList<>();
        if (dailyClaimable) {
            List<ItemStack> r = rollSecretRewards(server, player, dailyRec, true);
            dailyRec.setClaimed(true);
            dailyRec.setClaimedRewards(r);
            allDrops.addAll(r);
        }
        if (fiveClaimable) {
            List<ItemStack> r = rollSecretRewards(server, player, fiveRec, false);
            fiveRec.setClaimed(true);
            fiveRec.setClaimedRewards(r);
            allDrops.addAll(r);
        }
        state.markDirty();
        ModAdvancementState.get(server).incrementDailyClaimed(player.getUuid());
        ModAdvancements.grant(player, "daily_mission_claimed");

        ServerWorld world = shrine.getWorld() instanceof ServerWorld sw ? sw : player.getServerWorld();
        Vec3d spawnOrigin = new Vec3d(shrine.getX(), shrine.getY() + 0.50D, shrine.getZ());
        Vec3d toPlayer = new Vec3d(player.getX() - spawnOrigin.x, 0.0D, player.getZ() - spawnOrigin.z);
        Vec3d dir = toPlayer.lengthSquared() > 1.0E-4D ? toPlayer.normalize() : new Vec3d(0.0D, 0.0D, 1.0D);

        for (int i = 0; i < allDrops.size(); i++) {
            ItemStack dropStack = allDrops.get(i).copy();
            ItemEntity itemEntity = new ItemEntity(world, spawnOrigin.x, spawnOrigin.y, spawnOrigin.z, dropStack);
            double spread = (i - (allDrops.size() - 1) * 0.5D) * 0.05D;
            itemEntity.setVelocity(
                    dir.x * 0.16D + (-dir.z * spread),
                    0.26D + world.getRandom().nextDouble() * 0.08D,
                    dir.z * 0.16D + (dir.x * spread)
            );
            itemEntity.setPickupDelay(4);
            world.spawnEntity(itemEntity);
        }

        world.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING, spawnOrigin.x, spawnOrigin.y + 0.25D, spawnOrigin.z,
                32, 0.35D, 0.35D, 0.35D, 0.16D);
        world.spawnParticles(ParticleTypes.END_ROD, spawnOrigin.x, spawnOrigin.y + 0.25D, spawnOrigin.z,
                18, 0.3D, 0.35D, 0.3D, 0.05D);
        world.playSound(null, spawnOrigin.x, spawnOrigin.y, spawnOrigin.z,
                SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.9F, 1.15F);
        player.playSoundToPlayer(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.MASTER, 0.85F, 1.05F);

        syncToPlayer(player, state, dailyRec, fiveRec, false);
        player.sendMessage(
                Text.translatable("message.prueba_no1.daily_mission.claimed").formatted(Formatting.GREEN),
                false
        );
    }

    public static void ensureLobbyMaskShrine(@Nullable ServerWorld overworld, boolean forceLoadChunk) {
        if (overworld == null || overworld.getRegistryKey() != World.OVERWORLD) {
            return;
        }
        MinecraftServer server = overworld.getServer();
        LobbyTowerWorldState towerState = LobbyTowerWorldState.get(overworld);
        if (towerState.isDisabled() || !towerState.isPlaced()) {
            return;
        }
        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(server);
        if (anchor == null) {
            return;
        }
        Vec3d pos = anchor.dailyMaskShrinePos();
        int chunkX = MathHelper.floor(pos.x) >> 4;
        int chunkZ = MathHelper.floor(pos.z) >> 4;
        if (!forceLoadChunk && !overworld.isChunkLoaded(chunkX, chunkZ)) {
            return;
        }
        if (forceLoadChunk) {
            overworld.getChunk(chunkX, chunkZ);
        }

        Box searchBox = Box.of(pos, 18.0D, 14.0D, 18.0D);
        List<LonTerryMaskShrineEntity> existing = overworld.getEntitiesByClass(
                LonTerryMaskShrineEntity.class,
                searchBox,
                e -> !e.isRemoved()
        );
        if (!existing.isEmpty()) {
            LonTerryMaskShrineEntity primary = existing.get(0);
            if (primary.squaredDistanceTo(pos) > 0.04D
                    || Math.abs(MathHelper.wrapDegrees(primary.getYaw() - 25.0F)) > 1.0F) {
                primary.refreshPositionAndAngles(pos.x, pos.y, pos.z, 25.0F, 0.0F);
            }
            for (int i = 1; i < existing.size(); i++) {
                existing.get(i).discard();
            }
            return;
        }

        LonTerryMaskShrineEntity shrine = ModEntities.LON_TERRY_MASK_SHRINE.create(overworld, SpawnReason.STRUCTURE);
        if (shrine == null) {
            return;
        }
        shrine.refreshPositionAndAngles(pos.x, pos.y, pos.z, 25.0F, 0.0F);
        shrine.setCustomName(Text.translatable("entity.prueba_no1.lon_terry_mask_shrine"));
        shrine.setCustomNameVisible(false);
        overworld.spawnEntity(shrine);
    }

    private static PlayerMissionRecord ensurePlayerRecord(MinecraftServer server, DailyMissionState state, ServerPlayerEntity player) {
        PlayerMissionRecord rec = state.getOrCreateRecord(player.getUuid());
        int cycle = state.getActiveCycleId();
        if (cycle > 0 && (rec.getAssignedCycleId() != cycle || DailyMissionCatalog.byId(rec.getMissionId()) == null)) {
            int completedDungeons = countCompletedDungeons(server);
            List<DailyMissionDef> pool = new ArrayList<>(DailyMissionCatalog.eligibleForStageCount(completedDungeons));
            Collections.shuffle(pool, new java.util.Random(player.getRandom().nextLong() ^ player.getUuid().getLeastSignificantBits()));
            DailyMissionDef chosen = pickMissionWithJokeChance(pool, 0, rec.getLastMissionId(), player.getRandom(), DAILY_JOKE_CHANCE);
            assignMissionToRecord(server, state, player, rec, chosen, cycle, 2.15F, false);
        }
        return rec;
    }

    private static PlayerMissionRecord ensureFiveDayRecord(MinecraftServer server, DailyMissionState state, ServerPlayerEntity player) {
        PlayerMissionRecord rec = state.getOrCreateFiveDayRecord(player.getUuid());
        int cycle = state.getActiveFiveDayCycleId();
        if (cycle > 0 && (rec.getAssignedCycleId() != cycle || DailyMissionCatalog.byId(rec.getMissionId()) == null)) {
            int completedDungeons = countCompletedDungeons(server);
            List<DailyMissionDef> pool = new ArrayList<>(DailyMissionCatalog.eligibleForStageCount(completedDungeons));
            Collections.shuffle(pool, new java.util.Random(player.getRandom().nextLong() ^ (cycle * 31L)));
            PlayerMissionRecord daily = state.getRecords().get(player.getUuid());
            String avoid = daily != null ? daily.getMissionId() : rec.getLastMissionId();
            DailyMissionDef chosen = pickMissionWithJokeChance(pool, 0, avoid, player.getRandom(), FIVE_DAY_JOKE_CHANCE);
            assignMissionToRecord(server, state, player, rec, chosen, cycle, 1.15F, true);
        }
        return rec;
    }

    public static boolean isJokeMission(@Nullable PlayerMissionRecord rec) {
        if (rec == null || rec.getMissionId().isEmpty()) {
            return false;
        }
        DailyMissionDef def = DailyMissionCatalog.byId(rec.getMissionId());
        return def != null && def.isJoke();
    }

    private static DailyMissionDef pickJokeMission(@Nullable String avoidMissionId, Random random) {
        List<DailyMissionDef> jokes = DailyMissionCatalog.jokeMissions();
        if (jokes.isEmpty()) {
            return DailyMissionCatalog.normalMissions().get(0);
        }
        int start = random.nextInt(jokes.size());
        for (int offset = 0; offset < jokes.size(); offset++) {
            DailyMissionDef candidate = jokes.get(Math.floorMod(start + offset, jokes.size()));
            if (avoidMissionId == null || !candidate.id().equals(avoidMissionId) || jokes.size() == 1) {
                return candidate;
            }
        }
        return jokes.get(start);
    }

    private static DailyMissionDef pickMissionWithJokeChance(
            List<DailyMissionDef> normalPool,
            int preferredIndex,
            @Nullable String avoidMissionId,
            Random random,
            float jokeChance
    ) {
        if (jokeChance > 0.0F && random.nextFloat() < jokeChance) {
            return pickJokeMission(avoidMissionId, random);
        }
        return pickDistinctMissionForPlayer(normalPool, preferredIndex, avoidMissionId, random);
    }

    public static void handleJokeCompletePacket(ServerPlayerEntity player, boolean isFiveDay) {
        if (player == null || player.isSpectator()) {
            return;
        }
        MinecraftServer server = player.getServer();
        DailyMissionState state = DailyMissionState.get(server);
        if (server == null || state == null) {
            return;
        }
        completeJokeMissionAndReplace(server, state, player, isFiveDay);
    }

    private static boolean completeJokeMissionAndReplace(
            MinecraftServer server,
            DailyMissionState state,
            ServerPlayerEntity player,
            boolean isFiveDay
    ) {
        int cycleId = isFiveDay ? state.getActiveFiveDayCycleId() : state.getActiveCycleId();
        if (cycleId <= 0) {
            return false;
        }
        PlayerMissionRecord rec = isFiveDay
                ? ensureFiveDayRecord(server, state, player)
                : ensurePlayerRecord(server, state, player);
        DailyMissionDef currentDef = DailyMissionCatalog.byId(rec.getMissionId());
        if (currentDef == null || !currentDef.isJoke()) {
            return false;
        }

        String completedJokeId = currentDef.id();
        int completedDungeons = countCompletedDungeons(server);
        List<DailyMissionDef> normals = new ArrayList<>(DailyMissionCatalog.eligibleForStageCount(completedDungeons));
        Collections.shuffle(normals, new java.util.Random(player.getRandom().nextLong() ^ System.nanoTime()));

        PlayerMissionRecord otherRec = isFiveDay
                ? state.getRecords().get(player.getUuid())
                : state.getFiveDayRecords().get(player.getUuid());
        String avoidOther = otherRec != null ? otherRec.getMissionId() : null;
        String avoidLast = rec.getLastMissionId();

        DailyMissionDef nextNormal = null;
        for (DailyMissionDef candidate : normals) {
            if (!candidate.id().equals(avoidOther) && !candidate.id().equals(avoidLast)) {
                nextNormal = candidate;
                break;
            }
        }
        if (nextNormal == null) {
            nextNormal = pickDistinctMissionForPlayer(normals, 0, avoidOther, player.getRandom());
        }

        assignMissionToRecord(server, state, player, rec, nextNormal, cycleId, isFiveDay ? 1.15F : 2.15F, isFiveDay);
        PlayerMissionRecord dailyRec = state.getActiveCycleId() > 0 ? state.getRecords().get(player.getUuid()) : null;
        PlayerMissionRecord fiveRec = state.getActiveFiveDayCycleId() > 0 ? state.getFiveDayRecords().get(player.getUuid()) : null;
        syncToPlayer(player, state, dailyRec, fiveRec, false);

        player.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_CELEBRATE, SoundCategory.PLAYERS, 0.85F, 1.2F);
        player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), SoundCategory.PLAYERS, 0.7F, 1.4F);

        String jokeMsg = switch (completedJokeId) {
            case "joke_hazte_gei" -> "Ya quedó registrado en el servidor que te hiciste gei. Ahora sí ponte a hacer la de verdad: ";
            case "joke_milofan" -> "Oficialmente ya eres un milofan más del montón. Ahora sí toca chambear con la real: ";
            case "joke_ewe_no_nada" -> "Te dije que no era nada we, puro pedo pa hacerte perder el tiempo. Ahí te va la de verdad: ";
            case "joke_gei" -> "Confirmado por el sistema: gei. Ya en serio, esta sí es tu misión de hoy: ";
            case "joke_omosapien" -> "Felicidades, ya evolucionaste a omosapien sapien. Ahora sí ponte las pilas con la normal: ";
            case "joke_ia_modelo" -> "Confirmado: 90% IA y 10% otro modelo de IA. Ahora deja de picar botones y haz la real: ";
            default -> "Listo, ya te quitaste la broma de encima. Ahora sí va la misión normal: ";
        };
        player.sendMessage(
                Text.literal(jokeMsg).formatted(Formatting.LIGHT_PURPLE)
                        .append(Text.translatable(nextNormal.titleKey()).formatted(Formatting.AQUA))
                        .append(Text.literal(" (" + rec.getTarget() + ")").formatted(Formatting.YELLOW)),
                false
        );
        return true;
    }

    private static DailyMissionDef pickDistinctMissionForPlayer(
            List<DailyMissionDef> pool,
            int preferredIndex,
            @Nullable String avoidMissionId,
            Random random
    ) {
        if (pool.isEmpty()) {
            return DailyMissionCatalog.normalMissions().get(0);
        }
        DailyMissionDef candidate = pool.get(Math.floorMod(preferredIndex, pool.size()));
        if (avoidMissionId != null && candidate.id().equals(avoidMissionId) && pool.size() > 1) {
            for (int offset = 1; offset < pool.size(); offset++) {
                DailyMissionDef alt = pool.get(Math.floorMod(preferredIndex + offset, pool.size()));
                if (!alt.id().equals(avoidMissionId)) {
                    return alt;
                }
            }
            return pool.get(random.nextInt(pool.size()));
        }
        return candidate;
    }

    private static void assignMissionToRecord(
            MinecraftServer server,
            DailyMissionState state,
            ServerPlayerEntity player,
            PlayerMissionRecord rec,
            DailyMissionDef def,
            int cycleId,
            float targetMultiplier,
            boolean isFiveDay
    ) {
        Random random = player.getRandom();
        int scaledTarget;
        if (def.isJoke()) {
            scaledTarget = 1;
        } else {
            int step = Math.max(1, def.step());
            int span = Math.max(0, (def.maxTarget() - def.minTarget()) / step);
            int baseRoll = def.minTarget() + random.nextInt(span + 1) * step;
            scaledTarget = Math.max(def.minTarget(), Math.round(baseRoll * targetMultiplier));
        }

        if (!rec.getMissionId().isEmpty()) {
            rec.setLastMissionId(rec.getMissionId());
        }
        rec.setAssignedCycleId(cycleId);
        rec.setMissionId(def.id());
        rec.setProgress(0);
        rec.setTarget(scaledTarget);
        rec.setCompleted(false);
        rec.setClaimed(false);
        rec.setClaimedRewards(List.of());
        if (isFiveDay) {
            FIVE_DAY_DAMAGE_BUFFER.remove(player.getUuid());
            captureFreshBaseline(player, cycleId, FIVE_DAY_BASELINES);
        } else {
            DAMAGE_BUFFER.remove(player.getUuid());
            captureFreshBaseline(player, cycleId, STAT_BASELINES);
        }
        state.markDirty();
    }

    private static void captureFreshBaseline(ServerPlayerEntity player, int cycleId, Map<UUID, StatBaseline> map) {
        ServerStatHandler stats = player.getStatHandler();
        map.put(
                player.getUuid(),
                new StatBaseline(cycleId, readTravelCm(stats), readFishCaught(stats), readAnimalsBred(stats))
        );
    }

    private static void restoreBaselineForRecord(ServerPlayerEntity player, int cycleId, PlayerMissionRecord rec, Map<UUID, StatBaseline> map) {
        map.computeIfAbsent(player.getUuid(), id -> createRestoredBaseline(player, cycleId, rec));
    }

    private static StatBaseline createRestoredBaseline(ServerPlayerEntity player, int cycleId, PlayerMissionRecord rec) {
        ServerStatHandler stats = player.getStatHandler();
        long curTravel = readTravelCm(stats);
        int curFish = readFishCaught(stats);
        int curBreed = readAnimalsBred(stats);
        long travelOffset = "travel_blocks".equals(rec.getMissionId()) ? rec.getProgress() * 100L : 0L;
        int fishOffset = "catch_fish".equals(rec.getMissionId()) ? rec.getProgress() : 0;
        int breedOffset = "breed_animals".equals(rec.getMissionId()) ? rec.getProgress() : 0;
        return new StatBaseline(
                cycleId,
                Math.max(0L, curTravel - travelOffset),
                Math.max(0, curFish - fishOffset),
                Math.max(0, curBreed - breedOffset)
        );
    }

    private static long readTravelCm(ServerStatHandler stats) {
        return (long) stats.getStat(Stats.CUSTOM.getOrCreateStat(Stats.WALK_ONE_CM))
                + (long) stats.getStat(Stats.CUSTOM.getOrCreateStat(Stats.SPRINT_ONE_CM))
                + (long) stats.getStat(Stats.CUSTOM.getOrCreateStat(Stats.SWIM_ONE_CM))
                + (long) stats.getStat(Stats.CUSTOM.getOrCreateStat(Stats.AVIATE_ONE_CM));
    }

    private static int readFishCaught(ServerStatHandler stats) {
        return stats.getStat(Stats.CUSTOM.getOrCreateStat(Stats.FISH_CAUGHT));
    }

    private static int readAnimalsBred(ServerStatHandler stats) {
        return stats.getStat(Stats.CUSTOM.getOrCreateStat(Stats.ANIMALS_BRED));
    }

    private static void addMissionProgress(DailyMissionState state, ServerPlayerEntity player, PlayerMissionRecord rec, int delta) {
        if (delta <= 0 || rec.isCompleted()) {
            return;
        }
        setMissionProgress(state, player, rec, rec.getProgress() + delta);
    }

    private static void setMissionProgress(DailyMissionState state, ServerPlayerEntity player, PlayerMissionRecord rec, int nextValue) {
        int clamped = MathHelper.clamp(nextValue, 0, rec.getTarget());
        if (clamped == rec.getProgress() && !rec.isCompleted()) {
            return;
        }
        rec.setProgress(clamped);
        boolean justCompleted = false;
        if (clamped >= rec.getTarget() && !rec.isCompleted()) {
            rec.setCompleted(true);
            justCompleted = true;
        }
        if (justCompleted) {
            state.markDirty();
            PENDING_SYNC_PLAYERS.remove(player.getUuid());
            PlayerMissionRecord dailyRec = state.getActiveCycleId() > 0 ? state.getRecords().get(player.getUuid()) : null;
            PlayerMissionRecord fiveRec = state.getActiveFiveDayCycleId() > 0 ? state.getFiveDayRecords().get(player.getUuid()) : null;
            syncToPlayer(player, state, dailyRec, fiveRec, true);
        } else {
            PENDING_SYNC_PLAYERS.add(player.getUuid());
        }
    }

    public static void syncToPlayer(
            ServerPlayerEntity player,
            DailyMissionState state,
            @Nullable PlayerMissionRecord dailyRec,
            @Nullable PlayerMissionRecord fiveRec,
            boolean triggerToast
    ) {
        if (player == null) {
            return;
        }
        boolean active = state != null && state.getActiveCycleId() > 0 && dailyRec != null;
        List<ItemStack> revealed = (active && dailyRec.isClaimed())
                ? List.copyOf(dailyRec.getClaimedRewards())
                : List.of();

        boolean fiveActive = state != null && state.getActiveFiveDayCycleId() > 0 && fiveRec != null;
        List<ItemStack> fiveRevealed = (fiveActive && fiveRec.isClaimed())
                ? List.copyOf(fiveRec.getClaimedRewards())
                : List.of();

        DailyMissionSyncPayload payload = new DailyMissionSyncPayload(
                active,
                state != null ? state.getActiveCycleId() : 0,
                state != null ? state.getCycleDateLabel() : "",
                active ? dailyRec.getMissionId() : "",
                active ? dailyRec.getProgress() : 0,
                active ? dailyRec.getTarget() : 1,
                active && dailyRec.isCompleted(),
                active && dailyRec.isClaimed(),
                triggerToast && ((active && dailyRec.isCompleted() && !dailyRec.isClaimed()) || (fiveActive && fiveRec.isCompleted() && !fiveRec.isClaimed())),
                revealed,
                fiveActive,
                state != null ? state.getActiveFiveDayCycleId() : 0,
                state != null ? state.getFiveDayLabel() : "",
                fiveActive ? fiveRec.getMissionId() : "",
                fiveActive ? fiveRec.getProgress() : 0,
                fiveActive ? fiveRec.getTarget() : 1,
                fiveActive && fiveRec.isCompleted(),
                fiveActive && fiveRec.isClaimed(),
                fiveRevealed
        );
        ServerPlayNetworking.send(player, payload);
    }

    private static List<ItemStack> rollSecretRewards(MinecraftServer server, ServerPlayerEntity player, PlayerMissionRecord rec, boolean isBigDaily) {
        Random random = player.getRandom();
        int completedDungeons = countCompletedDungeons(server);
        int mult = isBigDaily ? 2 : 1;

        List<ItemStack> rewards = new ArrayList<>();

        int pool = random.nextInt(10);
        switch (pool) {
            case 0 -> {
                rewards.add(new ItemStack(Items.DIAMOND, (4 + random.nextInt(5)) * mult));
                rewards.add(new ItemStack(Items.LAPIS_LAZULI, (10 + random.nextInt(10)) * mult));
            }
            case 1 -> {
                rewards.add(new ItemStack(Items.EMERALD_BLOCK, (1 + random.nextInt(2)) * mult));
                rewards.add(new ItemStack(Items.EXPERIENCE_BOTTLE, (10 + random.nextInt(9)) * mult));
            }
            case 2 -> {
                rewards.add(new ItemStack(Items.GOLD_INGOT, (10 + random.nextInt(9)) * mult));
                rewards.add(new ItemStack(ModItem.SCARLET_INGOT, (3 + random.nextInt(4)) * mult));
            }
            case 3 -> {
                rewards.add(new ItemStack(Items.NETHERITE_SCRAP, (1 + random.nextInt(2)) * mult));
                rewards.add(new ItemStack(Items.QUARTZ, (10 + random.nextInt(10)) * mult));
            }
            case 4 -> {
                rewards.add(new ItemStack(Items.ENDER_PEARL, (6 + random.nextInt(6)) * mult));
                rewards.add(new ItemStack(Items.BLAZE_ROD, (4 + random.nextInt(5)) * mult));
            }
            case 5 -> {
                rewards.add(new ItemStack(ModItem.TONY_COIN, (5 + random.nextInt(6)) * mult));
                rewards.add(new ItemStack(ModItem.SCARLET_INGOT, (2 + random.nextInt(4)) * mult));
            }
            case 6 -> {
                rewards.add(new ItemStack(Items.IRON_BLOCK, (2 + random.nextInt(3)) * mult));
                rewards.add(new ItemStack(Items.COAL_BLOCK, (2 + random.nextInt(3)) * mult));
            }
            case 7 -> {
                if (completedDungeons >= 3) {
                    rewards.add(new ItemStack(ModItem.JADE_VOLCANICO, (3 + random.nextInt(4)) * mult));
                } else {
                    rewards.add(new ItemStack(ModItem.HEAT_DIAMOND, (1 + random.nextInt(2)) * mult));
                }
                rewards.add(new ItemStack(Items.OBSIDIAN, (6 + random.nextInt(6)) * mult));
            }
            case 8 -> {
                rewards.add(new ItemStack(Items.AMETHYST_SHARD, (10 + random.nextInt(9)) * mult));
                rewards.add(new ItemStack(Items.DIAMOND, (3 + random.nextInt(4)) * mult));
            }
            default -> {
                if (completedDungeons >= 4) {
                    rewards.add(new ItemStack(ModItem.RAW_ANORITA, (2 + random.nextInt(3)) * mult));
                } else {
                    rewards.add(new ItemStack(ModItem.REFINED_SCARLET_INGOT, (1 + (completedDungeons >= 2 ? 1 : 0)) * mult));
                }
                rewards.add(new ItemStack(Items.GOLD_BLOCK, (1 + random.nextInt(2)) * mult));
            }
        }

        if (isBigDaily) {
            rewards.add(new ItemStack(ModItem.TONY_COIN, 4 + random.nextInt(5)));
            if (random.nextFloat() < 0.40F) {
                rewards.add(new ItemStack(ModItem.CAJA_MISTERIOSA_DRAFTEA, 1));
            } else {
                rewards.add(new ItemStack(ModItem.BOTIQUIN_TACTICO, 2));
            }
        } else {
            rewards.add(new ItemStack(ModItem.TONY_COIN, 2 + random.nextInt(3)));
        }

        switch (random.nextInt(7)) {
            case 0 -> rewards.add(new ItemStack(Items.GOLDEN_APPLE, (2 + random.nextInt(3)) * mult));
            case 1 -> rewards.add(new ItemStack(ModItem.BOTIQUIN_TACTICO, 1 + random.nextInt(2)));
            case 2 -> rewards.add(new ItemStack(ModItem.TACO_CARNE_ASADA, 3 + random.nextInt(4)));
            case 3 -> rewards.add(new ItemStack(ModItem.SHOT_DE_YAKULT, (2 + random.nextInt(3)) * mult));
            case 4 -> rewards.add(new ItemStack(ModItem.HAMBURGUESA, (3 + random.nextInt(4)) * mult));
            case 5 -> rewards.add(new ItemStack(ModItem.CAFE_ANDATTI, 3 + random.nextInt(3)));
            default -> rewards.add(new ItemStack(ModItem.MANGO, (4 + random.nextInt(4)) * mult));
        }

        float rarityBoost = isBigDaily ? 1.5F : 0.85F;
        // Probabilidades escaladas por nivel del tótem (Nv.1 Nazitotem -> Nv.6 Lontotem Supremo)
        if (random.nextFloat() < 0.045F * rarityBoost) rewards.add(new ItemStack(ModItem.LONTOTEM));
        if (random.nextFloat() < 0.058F * rarityBoost) rewards.add(new ItemStack(ModItem.SIXTOTEM));
        if (random.nextFloat() < 0.072F * rarityBoost) rewards.add(new ItemStack(ModItem.TECLATOTEM));
        if (random.nextFloat() < 0.090F * rarityBoost) rewards.add(new ItemStack(ModItem.CUACKTOTEM));
        if (random.nextFloat() < 0.110F * rarityBoost) rewards.add(new ItemStack(ModItem.ISRATOTEM));
        if (random.nextFloat() < 0.130F * rarityBoost) rewards.add(new ItemStack(ModItem.NAZITOTEM));
        if (random.nextFloat() < 0.14F * rarityBoost) {
            ItemStack book = createHighEnchantedBook(server, random);
            if (!book.isEmpty()) {
                rewards.add(book);
            }
        }
        if (random.nextFloat() < 0.07F * rarityBoost) {
            rewards.add(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE));
        }
        if (!rec.isMaskEverDropped() && random.nextFloat() < 0.05F * rarityBoost) {
            rewards.add(new ItemStack(ModItem.LON_TERRY_MASK));
            rec.setMaskEverDropped(true);
            DungeonProgressionState prog = DungeonProgressionState.get(server);
            if (prog != null && prog.markEntryDiscoveredForPlayer(player.getUuid(), "lon_terry_mask")) {
                DungeonProgressionState.syncToPlayer(player);
            }
        }

        return rewards;
    }

    private static ItemStack createHighEnchantedBook(MinecraftServer server, Random random) {
        Registry<Enchantment> registry = server.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT);
        EnchantPick pick = HIGH_ENCHANT_POOL.get(random.nextInt(HIGH_ENCHANT_POOL.size()));
        Optional<RegistryEntry.Reference<Enchantment>> entryOpt = registry.getOptional(pick.key());
        if (entryOpt.isPresent()) {
            RegistryEntry<Enchantment> entry = entryOpt.get();
            int level = Math.min(pick.level(), entry.value().getMaxLevel());
            return EnchantmentHelper.getEnchantedBookWith(new EnchantmentLevelEntry(entry, Math.max(1, level)));
        }
        return ItemStack.EMPTY;
    }

    private static int countCompletedDungeons(MinecraftServer server) {
        DungeonProgressionState prog = DungeonProgressionState.get(server);
        if (prog == null) {
            return 0;
        }
        int count = 0;
        for (DungeonStage stage : DungeonStage.values()) {
            if (prog.isDungeonCompleted(stage)) {
                count++;
            }
        }
        return count;
    }

    @Nullable
    private static ServerPlayerEntity resolvePlayerAttacker(@Nullable DamageSource source) {
        if (source == null) {
            return null;
        }
        Entity attacker = source.getAttacker();
        if (attacker instanceof ServerPlayerEntity sp) {
            return sp;
        }
        if (source.getSource() instanceof ProjectileEntity proj && proj.getOwner() instanceof ServerPlayerEntity owner) {
            return owner;
        }
        return null;
    }

    private static boolean isNetherMob(LivingEntity entity) {
        return entity instanceof BlazeEntity
                || entity instanceof GhastEntity
                || entity instanceof MagmaCubeEntity
                || entity instanceof PiglinEntity
                || entity instanceof PiglinBruteEntity
                || entity instanceof HoglinEntity
                || entity instanceof ZoglinEntity
                || entity instanceof WitherSkeletonEntity
                || entity instanceof ZombifiedPiglinEntity;
    }

    private static boolean isOreBlock(BlockState state) {
        return state.isIn(BlockTags.COAL_ORES)
                || state.isIn(BlockTags.IRON_ORES)
                || state.isIn(BlockTags.COPPER_ORES)
                || state.isIn(BlockTags.GOLD_ORES)
                || state.isIn(BlockTags.REDSTONE_ORES)
                || state.isIn(BlockTags.LAPIS_ORES)
                || state.isIn(BlockTags.DIAMOND_ORES)
                || state.isIn(BlockTags.EMERALD_ORES)
                || state.isOf(Blocks.NETHER_QUARTZ_ORE)
                || state.isOf(Blocks.ANCIENT_DEBRIS)
                || state.isOf(ModBlocks.SCARLET_ORE)
                || state.isOf(ModBlocks.DEEPSLATE_SCARLET_ORE)
                || state.isOf(ModBlocks.JADE_VOLCANICO_ORE)
                || state.isOf(ModBlocks.DEEPSLATE_JADE_VOLCANICO_ORE)
                || state.isOf(ModBlocks.ANORITA_ORE)
                || state.isOf(ModBlocks.ASTRALITA_ORE);
    }

    private static boolean isStoneBlock(BlockState state) {
        return state.isIn(BlockTags.BASE_STONE_OVERWORLD)
                || state.isOf(Blocks.COBBLESTONE)
                || state.isOf(Blocks.COBBLED_DEEPSLATE)
                || state.isOf(Blocks.NETHERRACK)
                || state.isOf(Blocks.BLACKSTONE)
                || state.isOf(Blocks.BASALT)
                || state.isOf(Blocks.END_STONE);
    }

    private static boolean isMatureCropBlock(BlockState state) {
        if (state.getBlock() instanceof CropBlock crop) {
            return crop.isMature(state);
        }
        if (state.getBlock() instanceof SweetBerryBushBlock) {
            return state.contains(SweetBerryBushBlock.AGE) && state.get(SweetBerryBushBlock.AGE) >= 2;
        }
        if (state.getBlock() instanceof NetherWartBlock) {
            return state.contains(NetherWartBlock.AGE) && state.get(NetherWartBlock.AGE) >= 3;
        }
        return state.isOf(Blocks.SUGAR_CANE) || state.isOf(Blocks.MELON) || state.isOf(Blocks.PUMPKIN);
    }
}
