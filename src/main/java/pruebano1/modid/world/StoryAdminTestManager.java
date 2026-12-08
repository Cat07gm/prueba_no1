package pruebano1.modid.world;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.item.MarijuanaFoodHelper;
import pruebano1.modid.item.Top1SpecialItemHelper;
import pruebano1.modid.network.StoryAdminActionPayload;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;
import pruebano1.modid.world.StoryProgressionState.StoryStep;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Herramientas y comandos administrativos para probar el modo historia en Creativo. */
public final class StoryAdminTestManager {

    private static final List<String> NAMED_DESTINATIONS = List.of(
            "lobby",
            "draftea",
            "aldea_churrumais",
            "campo_abierto",
            "isla_penstein",
            "casa_jose_torres",
            "casa_blanca",
            "palacio_nacional",
            "cisterna",
            "zona_anti_puente",
            "zona_anti_explanada"
    );

    private StoryAdminTestManager() {
    }

    public static void handlePayload(ServerPlayerEntity player, StoryAdminActionPayload payload) {
        if (player == null || player.getServer() == null) {
            return;
        }
        if (!player.isCreative() || !player.hasPermissionLevel(2)) {
            player.sendMessage(
                    Text.literal("Requiere modo Creativo y permisos de administrador (OP) para usar el panel de pruebas.")
                            .formatted(Formatting.RED),
                    false
            );
            return;
        }

        MinecraftServer server = player.getServer();
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null) {
            return;
        }

        switch (payload.action()) {
            case StoryAdminActionPayload.ACTION_SET_STEP -> {
                StoryStep[] steps = StoryStep.values();
                int idx = MathHelper.clamp(payload.targetStepOrdinal(), 0, steps.length - 1);
                jumpToStep(server, player, steps[idx]);
            }
            case StoryAdminActionPayload.ACTION_COMPLETE_CURRENT -> completeCurrentStep(server, player);
            case StoryAdminActionPayload.ACTION_PREV_STEP -> rewindOneStep(server, player);
            case StoryAdminActionPayload.ACTION_TP_CURRENT -> teleportToStepTarget(player, story.getCurrentStep());
            case StoryAdminActionPayload.ACTION_GIVE_STEP_KIT -> giveStepKit(player, story.getCurrentStep());
            case StoryAdminActionPayload.ACTION_GIVE_COMBAT_KIT -> giveCombatAndKeysKit(player);
            case StoryAdminActionPayload.ACTION_SKIP_ANTI_TIMER -> {
                String res = AntiLonTerryDungeonManager.skipCurrentWaitOrWaveForAdmin(server);
                player.sendMessage(Text.literal("[Admin Historia] " + res).formatted(Formatting.LIGHT_PURPLE), false);
            }
            case StoryAdminActionPayload.ACTION_RESET_ALL -> resetAllStoryProgress(server, player);
            default -> {
            }
        }
    }

    public static void registerCommands(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(
                CommandManager.literal("historia")
                        .requires(source -> source.hasPermissionLevel(2))
                        .executes(ctx -> reportStatus(ctx.getSource()))
                        .then(CommandManager.literal("estado")
                                .executes(ctx -> reportStatus(ctx.getSource()))
                        )
                        .then(CommandManager.literal("ir")
                                .then(CommandManager.argument("paso", StringArgumentType.word())
                                        .suggests((ctx, builder) -> {
                                            for (StoryStep step : StoryStep.values()) {
                                                builder.suggest(step.getId());
                                            }
                                            return builder.buildFuture();
                                        })
                                        .executes(ctx -> {
                                            String raw = StringArgumentType.getString(ctx, "paso");
                                            StoryStep resolved = resolveStepStrict(raw);
                                            if (resolved == null) {
                                                ctx.getSource().sendError(Text.literal("Paso de historia desconocido: " + raw));
                                                return 0;
                                            }
                                            jumpToStep(ctx.getSource().getServer(), ctx.getSource().getPlayer(), resolved);
                                            return 1;
                                        })
                                )
                        )
                        .then(CommandManager.literal("siguiente")
                                .executes(ctx -> {
                                    completeCurrentStep(ctx.getSource().getServer(), ctx.getSource().getPlayer());
                                    return 1;
                                })
                        )
                        .then(CommandManager.literal("anterior")
                                .executes(ctx -> {
                                    rewindOneStep(ctx.getSource().getServer(), ctx.getSource().getPlayer());
                                    return 1;
                                })
                        )
                        .then(CommandManager.literal("tp")
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                    StoryProgressionState story = StoryProgressionState.get(ctx.getSource().getServer());
                                    StoryStep step = story != null ? story.getCurrentStep() : StoryStep.TALK_PIBBLE_INTRO;
                                    return teleportToStepTarget(player, step) ? 1 : 0;
                                })
                                .then(CommandManager.argument("destino", StringArgumentType.word())
                                        .suggests((ctx, builder) -> {
                                            for (String d : NAMED_DESTINATIONS) {
                                                builder.suggest(d);
                                            }
                                            return builder.buildFuture();
                                        })
                                        .executes(ctx -> {
                                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                            String dest = StringArgumentType.getString(ctx, "destino");
                                            return teleportToNamedPlace(player, dest) ? 1 : 0;
                                        })
                                )
                        )
                        .then(CommandManager.literal("kit")
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                    StoryProgressionState story = StoryProgressionState.get(ctx.getSource().getServer());
                                    StoryStep step = story != null ? story.getCurrentStep() : StoryStep.TALK_PIBBLE_INTRO;
                                    giveStepKit(player, step);
                                    return 1;
                                })
                                .then(CommandManager.literal("combate")
                                        .executes(ctx -> {
                                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                            giveCombatAndKeysKit(player);
                                            return 1;
                                        })
                                )
                        )
                        .then(CommandManager.literal("saltardescanso")
                                .executes(ctx -> {
                                    String msg = AntiLonTerryDungeonManager.skipCurrentWaitOrWaveForAdmin(ctx.getSource().getServer());
                                    ctx.getSource().sendFeedback(() -> Text.literal("[Admin Historia] " + msg).formatted(Formatting.LIGHT_PURPLE), false);
                                    return 1;
                                })
                        )
                        .then(CommandManager.literal("reiniciar")
                                .executes(ctx -> {
                                    resetAllStoryProgress(ctx.getSource().getServer(), ctx.getSource().getPlayer());
                                    return 1;
                                })
                        )
                        .then(CommandManager.literal("dialogos")
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                                    if (!player.isCreative()) {
                                        ctx.getSource().sendError(Text.literal("Necesitas estar en modo Creativo para editar los diálogos."));
                                        return 0;
                                    }
                                    StoryDialogueRegistry.sendEditorSync(player, true, "");
                                    return 1;
                                })
                                .then(CommandManager.literal("recargar")
                                        .executes(ctx -> {
                                            String msg = StoryDialogueRegistry.reloadFromDisk();
                                            ctx.getSource().sendFeedback(() -> Text.literal("[Admin Historia] " + msg).formatted(Formatting.AQUA), false);
                                            return 1;
                                        })
                                )
                                .then(CommandManager.literal("exportar")
                                        .executes(ctx -> {
                                            String path = StoryDialogueRegistry.saveToDisk();
                                            ctx.getSource().sendFeedback(() -> Text.literal("[Admin Historia] Diálogos guardados en: " + path).formatted(Formatting.GREEN), false);
                                            return 1;
                                        })
                                )
                        )
        );
    }

    @Nullable
    private static StoryStep resolveStepStrict(String raw) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        for (StoryStep step : StoryStep.values()) {
            if (step.getId().equalsIgnoreCase(raw)) {
                return step;
            }
        }
        try {
            int oneBased = Integer.parseInt(raw);
            StoryStep[] all = StoryStep.values();
            if (oneBased >= 1 && oneBased <= all.length) {
                return all[oneBased - 1];
            }
        } catch (NumberFormatException ignored) {
        }
        return null;
    }

    private static int reportStatus(ServerCommandSource source) {
        StoryProgressionState story = StoryProgressionState.get(source.getServer());
        if (story == null) {
            return 0;
        }
        StoryStep step = story.getCurrentStep();
        source.sendFeedback(() -> Text.literal("[Historia " + (step.ordinal() + 1) + "/" + StoryStep.values().length + "] ")
                .formatted(Formatting.GOLD)
                .append(Text.literal(step.getStageLabel() + " · " + step.getShortTitle()).formatted(Formatting.AQUA)), false);
        source.sendFeedback(() -> Text.literal("Objetos TOP 1: " + story.getCollectedObjectIds().size() + "/6"
                        + " | Ziox=" + (story.isZioxDead() ? "Caído" : (story.isZioxRescued() ? "Rescatado" : "Pendiente"))
                        + " | Charlie=" + story.isCharlieUnlocked()
                        + " | AMLO=" + story.isAmloUnlocked())
                .formatted(Formatting.GRAY), false);
        source.sendFeedback(() -> Text.literal("Atajos: [J] Panel Admin Test · /historia ir <paso> | siguiente | anterior | tp [destino] | kit [combate] | saltardescanso | reiniciar")
                .formatted(Formatting.YELLOW), false);
        return 1;
    }

    public static void jumpToStep(MinecraftServer server, @Nullable ServerPlayerEntity actor, StoryStep targetStep) {
        if (server == null || targetStep == null) {
            return;
        }
        StoryDialogueManager.cancelPendingTimers();

        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null) {
            return;
        }
        story.syncStateForAdminStep(targetStep);

        syncDungeonProgressionAndMapsForStep(server, targetStep);

        ServerWorld overworld = server.getOverworld();
        if (overworld != null) {
            if (targetStep.ordinal() <= StoryStep.DEFEAT_PALACIO_NACIONAL.ordinal()) {
                PalacioNacionalWorldState.get(overworld).setAmloSummoned(false);
            }
            if (targetStep.ordinal() <= StoryStep.DEFEAT_DEBANI.ordinal()) {
                CisternaWorldState.get(overworld).setNinaSummoned(false);
            }
            if (targetStep.ordinal() <= StoryStep.ZONA_ANTI_FINALE.ordinal()) {
                AntiLonTerryDungeonManager.resetFullDungeonEncounter(server);
            }
            StoryNpcManager.ensureLobbyAndUnlockedAlliesForAdmin(overworld, story);
        }

        if (targetStep.ordinal() > StoryStep.TALK_PIBBLE_INTRO.ordinal()) {
            StoryDialogueManager.grantStarterLupaToAllMoMos(server, story);
        }
        if (targetStep.ordinal() >= StoryStep.FIND_CHURRUMAIS.ordinal() && overworld != null && !story.hasChurrumaisVillageTarget()) {
            BlockPos origin = actor != null && actor.getServerWorld() == overworld ? actor.getBlockPos() : overworld.getSpawnPos();
            StoryNpcManager.prepareChurrumaisVillageForAdmin(overworld, origin, story);
        }

        StoryProgressionState.broadcastToAll(server);
        notifyAction(server, actor, "Paso activo cambiado a [" + (targetStep.ordinal() + 1) + "/" + StoryStep.values().length + "] " + targetStep.getShortTitle(), Formatting.GREEN);
    }

    public static void completeCurrentStep(MinecraftServer server, @Nullable ServerPlayerEntity actor) {
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null) {
            return;
        }
        StoryStep current = story.getCurrentStep();
        if (current == StoryStep.COMPLETED) {
            notifyAction(server, actor, "La historia ya está completada (" + StoryStep.values().length + "/" + StoryStep.values().length + ").", Formatting.GOLD);
            return;
        }
        if (actor != null && current.expectsNpcDialogue() && StoryDialogueManager.triggerStepDialogueForAdmin(server, actor)) {
            notifyAction(server, actor, "Diálogo completado para: " + current.getShortTitle(), Formatting.AQUA);
            return;
        }
        jumpToStep(server, actor, current.next());
    }

    public static void rewindOneStep(MinecraftServer server, @Nullable ServerPlayerEntity actor) {
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null) {
            return;
        }
        StoryStep current = story.getCurrentStep();
        int prevIdx = Math.max(0, current.ordinal() - 1);
        jumpToStep(server, actor, StoryStep.values()[prevIdx]);
    }

    public static void resetAllStoryProgress(MinecraftServer server, @Nullable ServerPlayerEntity actor) {
        if (server == null) {
            return;
        }
        StoryDialogueManager.clearServerCaches();
        StoryNpcManager.discardAllSpawnedStoryCompanions(server);

        StoryProgressionState story = StoryProgressionState.get(server);
        if (story != null) {
            story.resetAll();
        }
        DungeonProgressionState dungeonState = DungeonProgressionState.get(server);
        if (dungeonState != null) {
            dungeonState.resetAll();
            DungeonProgressionState.broadcastToAll(server);
        }
        NetanyahuDungeonMapState mapState = NetanyahuDungeonMapState.get(server);
        if (mapState != null) {
            mapState.setUnlockedStageOrdinalForAdmin(0);
        }

        ServerWorld overworld = server.getOverworld();
        if (overworld != null) {
            PalacioNacionalWorldState.get(overworld).setAmloSummoned(false);
            CisternaWorldState.get(overworld).setNinaSummoned(false);
            CasaJoseTorresHordeManager.resetHordes(overworld);
            CasaBlancaHordeManager.resetHordes(overworld);
            PalacioNacionalHordeManager.resetHordes(overworld);
            CisternaHordeManager.resetHordes(overworld);
            if (story != null) {
                StoryNpcManager.ensureLobbyNpcsOnPlace(overworld);
            }
        }
        AntiLonTerryDungeonManager.resetFullDungeonEncounter(server);
        StoryProgressionState.broadcastToAll(server);
        notifyAction(server, actor, "Historia, etapas, aliados y jefes reiniciados al Paso 1.", Formatting.YELLOW);
    }

    private static void syncDungeonProgressionAndMapsForStep(MinecraftServer server, StoryStep step) {
        DungeonProgressionState state = DungeonProgressionState.get(server);
        int ord = step.ordinal();

        EnumSet<DungeonStage> completed = EnumSet.noneOf(DungeonStage.class);
        if (ord > StoryStep.DEFEAT_JEFRI_PENSTEIN.ordinal()) completed.add(DungeonStage.ISLA_PENSTEIN);
        if (ord > StoryStep.DEFEAT_JOSE_TORRES.ordinal()) completed.add(DungeonStage.CASA_JOSE_TORRES);
        if (ord > StoryStep.DEFEAT_CHARLIE_KIRK.ordinal()) completed.add(DungeonStage.CASA_BLANCA);
        if (ord > StoryStep.DEFEAT_PALACIO_NACIONAL.ordinal()) completed.add(DungeonStage.PALACIO_NACIONAL);
        if (ord > StoryStep.DEFEAT_DEBANI.ordinal()) completed.add(DungeonStage.CISTERNA);
        if (ord > StoryStep.ZONA_ANTI_FINALE.ordinal()) completed.add(DungeonStage.ANTI_LON_TERRY);

        DungeonStage briefed = null;
        if (ord >= StoryStep.TALK_VALII_INTRO.ordinal() && ord <= StoryStep.RESCUE_ZIOX_ISLA.ordinal()) {
            briefed = DungeonStage.ISLA_PENSTEIN;
        } else if (ord > StoryStep.RESCUE_ZIOX_ISLA.ordinal() && ord <= StoryStep.TALK_ZIOX_POST_JOSE.ordinal()) {
            briefed = DungeonStage.CASA_JOSE_TORRES;
        } else if (ord >= StoryStep.TALK_TONY_WHITE_HOUSE_TIPS.ordinal() && ord <= StoryStep.RECRUIT_CHARLIE_KIRK.ordinal()) {
            briefed = DungeonStage.CASA_BLANCA;
        } else if (ord >= StoryStep.TALK_LOBBY_POST_CASA_BLANCA.ordinal() && ord <= StoryStep.RECRUIT_AMLO_POST_CLAUDIA.ordinal()) {
            briefed = DungeonStage.PALACIO_NACIONAL;
        } else if (ord >= StoryStep.TALK_ROQUE_MOTO_REUNION.ordinal() && ord <= StoryStep.TALK_PIBBLE_POST_DEBANI.ordinal()) {
            briefed = DungeonStage.CISTERNA;
        } else if (ord >= StoryStep.SEAL_GLITCH_BREACHES.ordinal() && ord <= StoryStep.ZONA_ANTI_FINALE.ordinal()) {
            briefed = DungeonStage.ANTI_LON_TERRY;
        }

        if (state != null) {
            state.syncStagesForAdmin(completed, briefed);
            DungeonProgressionState.broadcastToAll(server);
        }

        NetanyahuDungeonMapState mapState = NetanyahuDungeonMapState.get(server);
        if (mapState != null) {
            int mapOrd = 0;
            if (ord >= StoryStep.TALK_ZIOX_PRE_ZONA_ANTI.ordinal()) mapOrd = 5;
            else if (ord >= StoryStep.TALK_ROQUE_MOTO_REUNION.ordinal()) mapOrd = 4;
            else if (ord >= StoryStep.TALK_LOBBY_POST_CASA_BLANCA.ordinal()) mapOrd = 3;
            else if (ord >= StoryStep.INTERCEPT_MAZI_COMMANDER.ordinal()) mapOrd = 2;
            else if (ord >= StoryStep.TALK_TONY_KOTEX_INTEL.ordinal()) mapOrd = 1;
            mapState.setUnlockedStageOrdinalForAdmin(mapOrd);
        }
    }

    public static boolean teleportToStepTarget(ServerPlayerEntity player, StoryStep step) {
        if (player == null || player.getServer() == null || step == null) {
            return false;
        }
        MinecraftServer server = player.getServer();
        ServerWorld overworld = server.getOverworld();
        StoryProgressionState story = StoryProgressionState.get(server);
        if (overworld == null || story == null) {
            return false;
        }

        return switch (step) {
            case TALK_PIBBLE_INTRO, TALK_VALII_INTRO, TALK_ROQUE_INTRO,
                 TALK_ZIOX_LOBBY_ARRIVAL, TALK_VALII_NETHER_HEAT, CHECK_JOTWILS_THERMAL_GEAR,
                 FORGE_SQUAD_MIONLIR, TALK_ZIOX_POST_JOSE, INTERCEPT_MAZI_COMMANDER,
                 FORGE_REFINED_SCARLET_GEAR, PREPARE_COMBAT_RATIONS_ROQUE,
                 TALK_LOBBY_POST_CASA_BLANCA, SMUGGLE_MADURO_CONTRABAND, FORGE_IMPERIAL_ARSENAL,
                 TALK_ROQUE_MOTO_REUNION, TALK_ZIOX_CISTERNA_TRAIL, FORGE_ANORITA_ALLOY_VALII,
                 CHECK_CISTERNA_ARMOR_CHARLIE, PREPARE_ABYSSAL_EXPEDITION,
                 TALK_PIBBLE_POST_DEBANI, TALK_ZIOX_ASTRAL_FORGE,
                 CHECK_SCARTY_AND_CROMICA_ROQUE, TALK_ZIOX_PRE_ZONA_ANTI,
                 TALK_PIBBLE_EPILOGUE, COMPLETED -> {
                StoryNpcManager.ensureLobbyAndUnlockedAlliesForAdmin(overworld, story);
                yield teleportToNamedPlace(player, "lobby");
            }
            case TALK_GUARDIA_TONY_QUEST, STOCK_URBAN_SUPPLIES, RECOVER_MAZI_DOSSIER,
                 TALK_TONY_KOTEX_INTEL, TALK_TONY_WHITE_HOUSE_TIPS,
                 TALK_TONY_PALACIO_BRIEFING, STOCK_CISTERNA_UTILITIES_TONY ->
                    teleportToNamedPlace(player, "draftea");
            case FIND_CHURRUMAIS -> teleportToNamedPlace(player, "aldea_churrumais");
            case RETURN_CHURRUMAIS_TONY -> {
                BlockPos tonySpot = StoryNpcManager.prepareChurrumaisAtDrafteaForAdmin(overworld, story);
                teleportSafe(player, overworld, tonySpot.getX() + 0.5D, tonySpot.getY(), tonySpot.getZ() + 2.5D, 180.0F);
                player.sendMessage(Text.literal("[Admin Historia] Teletransportado junto a Guardia Tony y Churrumais en Draftea.").formatted(Formatting.GOLD), false);
                yield true;
            }
            case INVESTIGATE_WORLD_LUPA -> teleportToNamedPlace(player, "aldea_churrumais");
            case DEFEAT_JEFRI_PENSTEIN -> teleportToNamedPlace(player, "isla_penstein");
            case RESCUE_ZIOX_ISLA -> {
                boolean ok = teleportToNamedPlace(player, "isla_penstein");
                if (ok) {
                    StoryNpcManager.spawnZioxAtIslaPenstein(overworld, player.getPos().add(2.0D, 0.0D, 2.0D));
                }
                yield ok;
            }
            case BUILD_TERRY_BEACON, SEAL_GLITCH_BREACHES, HARVEST_CHROMIC_LIGHTNING -> teleportToNamedPlace(player, "campo_abierto");
            case DEFEAT_JOSE_TORRES -> teleportToNamedPlace(player, "casa_jose_torres");
            case DEFEAT_CHARLIE_KIRK -> teleportToNamedPlace(player, "casa_blanca");
            case RECRUIT_CHARLIE_KIRK -> {
                boolean ok = teleportToNamedPlace(player, "casa_blanca");
                if (ok && !story.isCharlieUnlocked()) {
                    StoryNpcManager.spawnCharlieAllyAfterBoss(overworld, player.getPos().add(2.0D, 0.0D, 2.0D));
                }
                yield ok;
            }
            case DEFEAT_PALACIO_NACIONAL -> teleportToNamedPlace(player, "palacio_nacional");
            case RECRUIT_AMLO_POST_CLAUDIA -> {
                boolean ok = teleportToNamedPlace(player, "palacio_nacional");
                if (ok && !story.isAmloUnlocked()) {
                    StoryNpcManager.spawnAmloAllyAfterClaudia(overworld, player.getPos().add(-2.0D, 0.0D, 2.0D));
                }
                yield ok;
            }
            case DEFEAT_DEBANI -> teleportToNamedPlace(player, "cisterna");
            case ZONA_ANTI_FINALE -> teleportToNamedPlace(player, "zona_anti_explanada");
        };
    }

    public static boolean teleportToNamedPlace(ServerPlayerEntity player, String placeKey) {
        if (player == null || player.getServer() == null || placeKey == null) {
            return false;
        }
        MinecraftServer server = player.getServer();
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return false;
        }

        String normalized = placeKey.toLowerCase();
        switch (normalized) {
            case "lobby" -> {
                LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(server);
                BlockPos tp = anchor != null ? anchor.spawnPos() : overworld.getSpawnPos();
                overworld.getChunk(tp.getX() >> 4, tp.getZ() >> 4);
                StoryProgressionState story = StoryProgressionState.get(server);
                if (story != null) {
                    StoryNpcManager.ensureLobbyAndUnlockedAlliesForAdmin(overworld, story);
                }
                teleportSafe(player, overworld, tp.getX() + 0.5D, tp.getY(), tp.getZ() + 0.5D, 180.0F);
                player.sendMessage(Text.literal("[Admin Historia] Teletransportado a la Azotea del Lobby.").formatted(Formatting.AQUA), false);
                return true;
            }
            case "draftea" -> {
                LivingEntity tony = StoryNpcManager.findNpcByKey(server, "guardia_tony");
                if (tony != null && tony.isAlive() && tony.getWorld() == overworld) {
                    BlockPos p = tony.getBlockPos();
                    teleportSafe(player, overworld, p.getX() + 0.5D, p.getY(), p.getZ() + 2.5D, 180.0F);
                } else {
                    DrafteaCasinoManager.CasinoAnchor casino = DrafteaCasinoManager.getAnchor(server);
                    BlockPos tp = casino != null ? casino.entranceTpPos() : overworld.getSpawnPos();
                    overworld.getChunk(tp.getX() >> 4, tp.getZ() >> 4);
                    teleportSafe(player, overworld, tp.getX() + 0.5D, tp.getY(), tp.getZ() + 0.5D, 180.0F);
                }
                player.sendMessage(Text.literal("[Admin Historia] Teletransportado al Casino Draftea Tony Diaz.").formatted(Formatting.GOLD), false);
                return true;
            }
            case "aldea_churrumais" -> {
                StoryProgressionState story = StoryProgressionState.get(server);
                if (story == null) {
                    return false;
                }
                BlockPos plaza = StoryNpcManager.prepareChurrumaisVillageForAdmin(overworld, overworld.getSpawnPos(), story);
                if (plaza == null) {
                    player.sendMessage(Text.literal("No se encontró ninguna aldea cercana para teletransportar.").formatted(Formatting.RED), false);
                    return false;
                }
                teleportSafe(player, overworld, plaza.getX() + 0.5D, plaza.getY(), plaza.getZ() + 2.5D, 180.0F);
                player.sendMessage(Text.literal("[Admin Historia] Teletransportado a la Aldea Israelita (" + plaza.getX() + ", " + plaza.getZ() + ").").formatted(Formatting.GREEN), false);
                return true;
            }
            case "campo_abierto" -> {
                BlockPos openSpot = findOpenFieldFarFromHubs(server, overworld);
                teleportSafe(player, overworld, openSpot.getX() + 0.5D, openSpot.getY(), openSpot.getZ() + 0.5D, 0.0F);
                player.sendMessage(Text.literal("[Admin Historia] Teletransportado a terreno abierto (+110m del Lobby/Draftea) en (" + openSpot.getX() + ", " + openSpot.getY() + ", " + openSpot.getZ() + ").").formatted(Formatting.AQUA), false);
                return true;
            }
            case "isla_penstein" -> {
                BlockPos origin = player.getServerWorld() == overworld ? player.getBlockPos() : overworld.getSpawnPos();
                ChunkPos islandChunk = NetanyahuDungeonMapState.findNearestIslaPensteinChunk(overworld, origin);
                if (islandChunk == null) {
                    islandChunk = NetanyahuDungeonMapState.findNearestIslaPensteinChunk(overworld, overworld.getSpawnPos());
                }
                if (islandChunk == null) {
                    player.sendMessage(Text.literal("No se encontró ninguna Isla Penstein cercana.").formatted(Formatting.RED), false);
                    return false;
                }
                int tx = islandChunk.getCenterX() + 7;
                int tz = islandChunk.getCenterZ() + 3;
                for (int cx = (tx >> 4) - 1; cx <= (tx >> 4) + 1; cx++) {
                    for (int cz = (tz >> 4) - 1; cz <= (tz >> 4) + 1; cz++) {
                        overworld.getChunk(cx, cz);
                    }
                }
                int ty = overworld.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, tx, tz);
                if (ty < IslaPensteinPiece.SEA_LEVEL + 1) {
                    ty = IslaPensteinPiece.PLATEAU_Y + 1;
                }
                teleportSafe(player, overworld, tx + 0.5D, ty, tz + 0.5D, 0.0F);
                player.sendMessage(Text.literal("[Admin Historia] Teletransportado a Isla Penstein en (" + tx + ", " + ty + ", " + tz + ").").formatted(Formatting.AQUA), false);
                return true;
            }
            case "casa_jose_torres" -> {
                CasaJoseTorresStructure.HouseAnchor anchor = CasaJoseTorresStructure.getOrResolveUniqueAnchor(overworld);
                if (anchor == null) {
                    return false;
                }
                BlockPos tp = anchor.frontEntranceTpPos();
                teleportSafe(player, overworld, tp.getX() + 0.5D, tp.getY(), tp.getZ() + 0.5D, 180.0F);
                CasaJoseTorresWorldState state = CasaJoseTorresWorldState.get(overworld);
                Prueba_no1.upgradeNearbyCasaJoseTorresChunks(overworld, anchor, state, anchor.startChunkX(), anchor.startChunkZ(), 36);
                Prueba_no1.upgradeNearbyCasaJoseTorresChunks(overworld, anchor, state, tp.getX() >> 4, tp.getZ() >> 4, 24);
                Prueba_no1.ensureCasaJoseWaystone(overworld, anchor);
                player.sendMessage(Text.literal("[Admin Historia] Teletransportado a La Casa de José Torres.").formatted(Formatting.GOLD), false);
                return true;
            }
            case "casa_blanca" -> {
                CasaBlancaStructure.WhiteHouseAnchor anchor = CasaBlancaStructure.getOrResolveUniqueAnchor(overworld);
                if (anchor == null) {
                    return false;
                }
                BlockPos tp = anchor.frontEntranceTpPos();
                teleportSafe(player, overworld, tp.getX() + 0.5D, tp.getY(), tp.getZ() + 0.5D, 180.0F);
                CasaBlancaWorldState state = CasaBlancaWorldState.get(overworld);
                Prueba_no1.upgradeNearbyCasaBlancaChunks(overworld, anchor, state, anchor.startChunkX(), anchor.startChunkZ(), 36);
                Prueba_no1.upgradeNearbyCasaBlancaChunks(overworld, anchor, state, tp.getX() >> 4, tp.getZ() >> 4, 24);
                Prueba_no1.ensureCasaBlancaWaystone(overworld, anchor);
                player.sendMessage(Text.literal("[Admin Historia] Teletransportado a La Casa Blanca.").formatted(Formatting.BLUE), false);
                return true;
            }
            case "palacio_nacional" -> {
                PalacioNacionalStructure.PalaceAnchor anchor = PalacioNacionalStructure.getOrResolveUniqueAnchor(overworld);
                if (anchor == null) {
                    return false;
                }
                BlockPos tp = anchor.frontEntranceTpPos();
                teleportSafe(player, overworld, tp.getX() + 0.5D, tp.getY(), tp.getZ() + 0.5D, 180.0F);
                PalacioNacionalWorldState state = PalacioNacionalWorldState.get(overworld);
                Prueba_no1.upgradeNearbyPalacioNacionalChunks(overworld, anchor, state, anchor.startChunkX(), anchor.startChunkZ(), 36);
                Prueba_no1.upgradeNearbyPalacioNacionalChunks(overworld, anchor, state, tp.getX() >> 4, tp.getZ() >> 4, 24);
                Prueba_no1.ensurePalacioWaystone(overworld, anchor);
                player.sendMessage(Text.literal("[Admin Historia] Teletransportado a El Palacio Nacional.").formatted(Formatting.GREEN), false);
                return true;
            }
            case "cisterna" -> {
                CisternaStructure.CisternaAnchor anchor = CisternaStructure.getOrResolveUniqueAnchor(overworld);
                if (anchor == null) {
                    return false;
                }
                BlockPos tp = anchor.frontEntranceTpPos();
                teleportSafe(player, overworld, tp.getX() + 0.5D, tp.getY(), tp.getZ() + 0.5D, 180.0F);
                CisternaWorldState state = CisternaWorldState.get(overworld);
                Prueba_no1.upgradeNearbyCisternaChunks(overworld, anchor, state, anchor.startChunkX(), anchor.startChunkZ(), 36);
                Prueba_no1.upgradeNearbyCisternaChunks(overworld, anchor, state, tp.getX() >> 4, tp.getZ() >> 4, 24);
                Prueba_no1.ensureCisternaWaystones(overworld, anchor);
                player.sendMessage(Text.literal("[Admin Historia] Teletransportado a La Cisterna.").formatted(Formatting.AQUA), false);
                return true;
            }
            case "zona_anti_puente", "zona_anti_explanada" -> {
                ServerWorld endWorld = server.getWorld(World.END);
                if (endWorld == null) {
                    return false;
                }
                AntiLonTerryDungeonStructure.AntiArenaAnchor anchor = AntiLonTerryDungeonStructure.getOrResolveUniqueAnchor(endWorld);
                if (anchor == null) {
                    return false;
                }
                boolean esplanade = "zona_anti_explanada".equals(normalized);
                BlockPos tp = esplanade ? anchor.parkourEndTpPos() : anchor.islandArrivalTpPos();
                if (esplanade) {
                    AntiLonTerryDungeonManager.forceLoadAndUpgradeAround(endWorld, anchor, anchor.bossSpawnPos());
                }
                AntiLonTerryDungeonManager.forceLoadAndUpgradeAround(endWorld, anchor, tp);
                double yawDx = (anchor.centerX() + 0.5D) - (tp.getX() + 0.5D);
                double yawDz = (anchor.centerZ() + 0.5D) - (tp.getZ() + 0.5D);
                float yaw = (float) (MathHelper.atan2(yawDz, yawDx) * (180.0D / Math.PI)) - 90.0F;
                teleportSafe(player, endWorld, tp.getX() + 0.5D, tp.getY(), tp.getZ() + 0.5D, yaw);
                AntiLonTerryDungeonManager.syncToPlayer(player);
                player.sendMessage(
                        Text.literal("[Admin Historia] Teletransportado a " + (esplanade ? "la Explanada de Zona Anti." : "el Puente de Zona Anti."))
                                .formatted(Formatting.LIGHT_PURPLE),
                        false
                );
                return true;
            }
            default -> {
                player.sendMessage(Text.literal("Destino desconocido: " + placeKey).formatted(Formatting.RED), false);
                return false;
            }
        }
    }

    private static BlockPos findOpenFieldFarFromHubs(MinecraftServer server, ServerWorld overworld) {
        BlockPos base = overworld.getSpawnPos();
        LobbyTowerManager.LobbyAnchor lobby = LobbyTowerManager.getAnchor(server);
        if (lobby != null) {
            base = new BlockPos(lobby.centerX(), lobby.baseY(), lobby.centerZ());
        }
        int[][] offsets = {{115, 0}, {-115, 0}, {0, 115}, {0, -115}, {140, 140}, {-140, 140}};
        for (int[] off : offsets) {
            int x = base.getX() + off[0];
            int z = base.getZ() + off[1];
            overworld.getChunk(x >> 4, z >> 4);
            int y = overworld.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (!LobbyTowerManager.isProtected(overworld, pos)
                    && !DrafteaCasinoManager.isInSafeZone(overworld, pos)
                    && overworld.getBlockState(pos.down()).getFluidState().isEmpty()) {
                return pos;
            }
        }
        int x = base.getX() + 125;
        int z = base.getZ() + 125;
        overworld.getChunk(x >> 4, z >> 4);
        return new BlockPos(x, overworld.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }

    private static void teleportSafe(ServerPlayerEntity player, ServerWorld world, double x, double y, double z, float yaw) {
        player.fallDistance = 0.0F;
        player.teleport(world, x, y, z, Set.of(), yaw, 0.0F, true);
        player.setVelocity(Vec3d.ZERO);
        player.velocityModified = true;
        player.onLanding();
    }

    public static void giveStepKit(ServerPlayerEntity player, StoryStep step) {
        if (player == null || step == null) {
            return;
        }
        switch (step) {
            case TALK_PIBBLE_INTRO, TALK_VALII_INTRO, TALK_ROQUE_INTRO, INVESTIGATE_WORLD_LUPA ->
                    giveOrDrop(player, new ItemStack(ModItem.LUPA));
            case TALK_GUARDIA_TONY_QUEST -> {
                if (player.getServer() != null) {
                    StoryNpcManager.ensurePlayerHasChurrumaisMap(player.getServer(), player, player.getBlockPos());
                }
            }
            case FIND_CHURRUMAIS, RETURN_CHURRUMAIS_TONY -> {
                if (player.getServer() != null) {
                    StoryNpcManager.ensurePlayerHasChurrumaisMap(player.getServer(), player, player.getBlockPos());
                }
                giveOrDrop(player, new ItemStack(ModItem.LUPA));
            }
            case STOCK_URBAN_SUPPLIES -> {
                giveOrDrop(player, new ItemStack(ModItem.SCARLET_BOW));
                giveOrDrop(player, new ItemStack(ModItem.SCARLET_BRACELET, 1));
                giveOrDrop(player, new ItemStack(Items.ARROW, 32));
            }
            case RECOVER_MAZI_DOSSIER -> {
                giveOrDrop(player, new ItemStack(ModItem.EXPEDIENTE_CIFRADO_MAZI));
                giveOrDrop(player, new ItemStack(ModItem.RADAR_ESTRUCTURAS));
            }
            case DEFEAT_JEFRI_PENSTEIN -> {
                giveOrDrop(player, new ItemStack(ModItem.ARREST_WARRANT));
                giveOrDrop(player, new ItemStack(ModItem.SCARLET_BOW));
                giveStageMapIfPossible(player, DungeonStage.ISLA_PENSTEIN);
            }
            case RESCUE_ZIOX_ISLA, TALK_ZIOX_LOBBY_ARRIVAL, TALK_VALII_NETHER_HEAT,
                 TALK_ZIOX_POST_JOSE, TALK_LOBBY_POST_CASA_BLANCA,
                 TALK_ROQUE_MOTO_REUNION, TALK_ZIOX_CISTERNA_TRAIL, TALK_PIBBLE_POST_DEBANI ->
                    giveOrDrop(player, new ItemStack(ModItem.LUPA));
            case BUILD_TERRY_BEACON -> {
                giveOrDrop(player, new ItemStack(ModBlocks.BALIZA_TERRY.asItem()));
                giveOrDrop(player, new ItemStack(ModBlocks.SCARLET_BLOCK, 9));
            }
            case TALK_TONY_KOTEX_INTEL -> giveOrDrop(player, new ItemStack(ModItem.TOALLA_KOTEX, 8));
            case CHECK_JOTWILS_THERMAL_GEAR -> {
                giveOrDrop(player, new ItemStack(ModItem.HEAT_DIAMOND));
                giveOrDrop(player, new ItemStack(ModItem.HEAT_BRACELET));
                giveOrDrop(player, new ItemStack(ModItem.JOTWILS_SCARLET_CHESTPLATE));
            }
            case FORGE_SQUAD_MIONLIR -> giveOrDrop(player, new ItemStack(ModItem.MIONLIR));
            case DEFEAT_JOSE_TORRES -> {
                giveOrDrop(player, new ItemStack(ModItem.JOSE_TORRES_ACCORDION));
                giveOrDrop(player, new ItemStack(ModItem.JOTWILS_ACOUSTIC_BOW));
                giveStageMapIfPossible(player, DungeonStage.CASA_JOSE_TORRES);
            }
            case TALK_TONY_WHITE_HOUSE_TIPS -> {
                giveOrDrop(player, new ItemStack(ModItem.MARIJUANA, 20));
                giveOrDrop(player, new ItemStack(ModItem.RADAR_ESTRUCTURAS));
            }
            case INTERCEPT_MAZI_COMMANDER -> giveOrDrop(player, new ItemStack(ModItem.CREDENCIAL_DIPLOMATICA));
            case FORGE_REFINED_SCARLET_GEAR -> {
                giveOrDrop(player, new ItemStack(ModItem.REFINED_SCARLET_CHESTPLATE));
                giveOrDrop(player, new ItemStack(ModItem.REFINED_SCARLET_SWORD));
            }
            case PREPARE_COMBAT_RATIONS_ROQUE -> {
                giveOrDrop(player, MarijuanaFoodHelper.createInfusedCopy(new ItemStack(ModItem.TACO_CARNE_ASADA, 2)));
                giveOrDrop(player, new ItemStack(ModItem.BOTIQUIN_TACTICO, 2));
            }
            case DEFEAT_CHARLIE_KIRK, RECRUIT_CHARLIE_KIRK -> {
                giveOrDrop(player, new ItemStack(ModItem.GUN_PERMIT));
                giveStageMapIfPossible(player, DungeonStage.CASA_BLANCA);
            }
            case SMUGGLE_MADURO_CONTRABAND -> {
                giveOrDrop(player, new ItemStack(ModItem.SALARIADO_MINIMO, 4));
                giveOrDrop(player, new ItemStack(ModItem.PRESIDENTIAL_SNIPER_BOW));
            }
            case FORGE_IMPERIAL_ARSENAL -> {
                giveOrDrop(player, new ItemStack(ModItem.PRESIDENTIAL_SNIPER_BOW));
                giveOrDrop(player, new ItemStack(ModItem.SALARIO_IMPERIAL_BOW));
            }
            case TALK_TONY_PALACIO_BRIEFING -> {
                giveOrDrop(player, new ItemStack(ModItem.TACO_CARNE_ASADA, 3));
                giveOrDrop(player, new ItemStack(ModItem.LUPA));
            }
            case DEFEAT_PALACIO_NACIONAL, RECRUIT_AMLO_POST_CLAUDIA -> {
                giveOrDrop(player, new ItemStack(ModItem.CABECITA_DE_ALGODON));
                giveOrDrop(player, new ItemStack(ModItem.INE));
                giveStageMapIfPossible(player, DungeonStage.PALACIO_NACIONAL);
            }
            case FORGE_ANORITA_ALLOY_VALII -> giveOrDrop(player, new ItemStack(ModItem.ANORITA_INGOT, 4));
            case STOCK_CISTERNA_UTILITIES_TONY -> {
                giveOrDrop(player, new ItemStack(ModItem.GANCHO_IMPULSO));
                giveOrDrop(player, new ItemStack(ModItem.BOTIQUIN_TACTICO, 2));
            }
            case CHECK_CISTERNA_ARMOR_CHARLIE -> {
                giveOrDrop(player, new ItemStack(ModItem.ANORITA_CHESTPLATE));
                giveOrDrop(player, new ItemStack(ModItem.ANORITA_TRIDENT));
            }
            case PREPARE_ABYSSAL_EXPEDITION -> {
                giveOrDrop(player, new ItemStack(ModItem.ANORITA_TRIDENT));
                giveOrDrop(player, new ItemStack(ModItem.GANCHO_IMPULSO));
            }
            case DEFEAT_DEBANI -> {
                giveOrDrop(player, new ItemStack(ModItem.SOCCER_BALL));
                giveOrDrop(player, new ItemStack(ModItem.ABYSS_SCROLL));
                giveStageMapIfPossible(player, DungeonStage.CISTERNA);
            }
            case SEAL_GLITCH_BREACHES -> giveOrDrop(player, new ItemStack(ModBlocks.BRECHA_GLITCH.asItem(), 4));
            case TALK_ZIOX_ASTRAL_FORGE -> {
                giveOrDrop(player, new ItemStack(net.minecraft.item.Items.LIGHTNING_ROD, 1));
                giveOrDrop(player, new ItemStack(net.minecraft.block.Blocks.SAND.asItem(), 16));
                giveOrDrop(player, new ItemStack(net.minecraft.item.Items.ENDER_PEARL, 4));
                giveOrDrop(player, new ItemStack(ModItem.ASTRALITA_CROMICA_INGOT, 4));
            }
            case HARVEST_CHROMIC_LIGHTNING -> {
                giveOrDrop(player, new ItemStack(net.minecraft.item.Items.LIGHTNING_ROD, 1));
                giveOrDrop(player, new ItemStack(net.minecraft.block.Blocks.SAND.asItem(), 16));
                giveOrDrop(player, new ItemStack(net.minecraft.item.Items.ENDER_PEARL, 4));
            }
            case CHECK_SCARTY_AND_CROMICA_ROQUE -> {
                giveOrDrop(player, new ItemStack(ModItem.SCARTY));
                giveOrDrop(player, new ItemStack(ModItem.ASTRALITA_CROMICA_CHESTPLATE));
                giveOrDrop(player, new ItemStack(ModItem.ASTRALITA_CROMICA_INGOT, 2));
            }
            case TALK_ZIOX_PRE_ZONA_ANTI -> {
                giveOrDrop(player, new ItemStack(ModItem.ASTRALITA_ANTI_BOW));
                giveOrDrop(player, new ItemStack(ModItem.SCARTY));
            }
            case ZONA_ANTI_FINALE -> {
                giveStageMapIfPossible(player, DungeonStage.ANTI_LON_TERRY);
                giveOrDrop(player, new ItemStack(ModItem.ASTRALITA_ANTI_BOW));
                giveOrDrop(player, new ItemStack(ModItem.MIONLIR));
                giveOrDrop(player, new ItemStack(ModItem.SCARTY));
            }
            case TALK_PIBBLE_EPILOGUE, COMPLETED -> {
                for (String key : Top1SpecialItemHelper.ORDERED_OBJECT_KEYS) {
                    giveOrDrop(player, new ItemStack(Top1SpecialItemHelper.itemForKey(key)));
                }
                giveOrDrop(player, new ItemStack(ModItem.TITULO_TOP1_REYNOSA));
            }
        }
        player.playSoundToPlayer(SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.8F, 1.2F);
        player.sendMessage(Text.literal("[Admin Historia] Entregados los objetos para: " + step.getShortTitle()).formatted(Formatting.GOLD), false);
    }

    public static void giveCombatAndKeysKit(ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        giveOrDrop(player, new ItemStack(ModItem.ASTRALITA_CROMICA_HELMET));
        giveOrDrop(player, new ItemStack(ModItem.ASTRALITA_CROMICA_CHESTPLATE));
        giveOrDrop(player, new ItemStack(ModItem.ASTRALITA_CROMICA_LEGGINGS));
        giveOrDrop(player, new ItemStack(ModItem.ASTRALITA_CROMICA_BOOTS));
        giveOrDrop(player, new ItemStack(ModItem.ASTRALITA_CROMICA_SWORD));
        giveOrDrop(player, new ItemStack(ModItem.ASTRALITA_ANTI_BOW));
        giveOrDrop(player, new ItemStack(ModItem.MIONLIR));
        giveOrDrop(player, new ItemStack(ModItem.ANORITA_TRIDENT));
        giveOrDrop(player, new ItemStack(ModItem.SCARTY));
        giveOrDrop(player, new ItemStack(ModItem.ASTRALITA_CROMICA_BRACELET));
        giveOrDrop(player, new ItemStack(ModItem.LONTOTEM));
        giveOrDrop(player, new ItemStack(ModItem.TECLATOTEM));
        giveOrDrop(player, new ItemStack(ModItem.GOLDEN_COCA_COLA_3L, 8));
        giveOrDrop(player, new ItemStack(Items.ARROW, 64));

        giveOrDrop(player, new ItemStack(ModItem.ARREST_WARRANT));
        giveOrDrop(player, new ItemStack(ModItem.JOSE_TORRES_ACCORDION));
        giveOrDrop(player, new ItemStack(ModItem.GUN_PERMIT));
        giveOrDrop(player, new ItemStack(ModItem.CABECITA_DE_ALGODON));
        giveOrDrop(player, new ItemStack(ModItem.INE));
        giveOrDrop(player, new ItemStack(ModItem.SOCCER_BALL));
        giveOrDrop(player, new ItemStack(ModItem.ABYSS_SCROLL));

        player.playSoundToPlayer(SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.75F, 1.3F);
        player.sendMessage(Text.literal("[Admin Historia] Entregado Kit de Combate + todas las Llaves de Jefes.").formatted(Formatting.AQUA), false);
    }

    private static void giveStageMapIfPossible(ServerPlayerEntity player, DungeonStage stage) {
        if (player.getServer() == null) {
            return;
        }
        NetanyahuDungeonMapState mapState = NetanyahuDungeonMapState.get(player.getServer());
        if (mapState != null) {
            ItemStack map = mapState.createOrGetDungeonMap(player.getServerWorld(), player.getBlockPos(), stage);
            if (!map.isEmpty()) {
                giveOrDrop(player, map);
            }
        }
    }

    private static void giveOrDrop(ServerPlayerEntity player, ItemStack stack) {
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
    }

    private static void notifyAction(MinecraftServer server, @Nullable ServerPlayerEntity actor, String msg, Formatting color) {
        Text text = Text.literal("[Admin Historia] " + msg).formatted(color);
        if (actor != null) {
            actor.sendMessage(text, false);
        } else if (server != null) {
            server.sendMessage(text);
        }
    }
}
