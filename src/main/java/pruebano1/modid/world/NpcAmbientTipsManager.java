package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.Box;
import pruebano1.modid.ModSounds;
import pruebano1.modid.entity.AmloAllyEntity;
import pruebano1.modid.entity.CharlieKirkAllyEntity;
import pruebano1.modid.entity.ChurrumaisEntity;
import pruebano1.modid.entity.PibbleEntity;
import pruebano1.modid.entity.RoqueEntity;
import pruebano1.modid.entity.TonyFase1Entity;
import pruebano1.modid.entity.TonyFase2Entity;
import pruebano1.modid.entity.TonyFase3Entity;
import pruebano1.modid.entity.ValiiUwuEntity;
import pruebano1.modid.entity.ZioxEntity;
import pruebano1.modid.network.StoryDialoguePayload;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;
import pruebano1.modid.world.StoryProgressionState.StoryStep;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Gestión de estado y lógica del sistema. */
public final class NpcAmbientTipsManager {

    private static final double PROXIMITY_RADIUS_H = 7.5D;
    private static final double PROXIMITY_RADIUS_V = 3.5D;
    private static final long INITIAL_GRACE_TICKS = 200L;
    private static final long MIN_COOLDOWN_TICKS = 750L;
    private static final long MAX_COOLDOWN_TICKS = 1250L;

    private static final Map<UUID, Long> NEXT_TIP_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> DIALOGUE_BUSY_UNTIL = new ConcurrentHashMap<>();
    private static final Map<UUID, String> LAST_TIP_TEXT = new ConcurrentHashMap<>();

    private NpcAmbientTipsManager() {
    }

    public static void clearAll() {
        NEXT_TIP_TICK.clear();
        DIALOGUE_BUSY_UNTIL.clear();
        LAST_TIP_TEXT.clear();
    }

    public static void onPlayerJoin(ServerPlayerEntity player) {
        if (player == null || player.getServer() == null) {
            return;
        }
        long now = player.getServerWorld().getTime();
        NEXT_TIP_TICK.put(player.getUuid(), now + INITIAL_GRACE_TICKS);
    }

    public static void onPlayerDisconnect(UUID uuid) {
        if (uuid != null) {
            NEXT_TIP_TICK.remove(uuid);
            DIALOGUE_BUSY_UNTIL.remove(uuid);
            LAST_TIP_TEXT.remove(uuid);
        }
    }

    public static void markDialogueBusy(ServerPlayerEntity player, int busyTicks) {
        if (player == null) {
            return;
        }
        long until = player.getServerWorld().getTime() + Math.max(40, busyTicks);
        DIALOGUE_BUSY_UNTIL.merge(player.getUuid(), until, Math::max);
    }

    public static void markDialogueBusyForAll(MinecraftServer server, int busyTicks) {
        if (server == null) {
            return;
        }
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            markDialogueBusy(p, busyTicks);
        }
    }

    public static void tickServer(MinecraftServer server) {
        if (server == null || server.getTicks() % 40 != 0) {
            return;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        DungeonProgressionState prog = DungeonProgressionState.get(server);

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (!player.isAlive() || player.isSpectator()) {
                continue;
            }
            ServerWorld world = player.getServerWorld();
            long now = world.getTime();
            UUID uuid = player.getUuid();

            if (player.age - player.getLastAttackedTime() < 100) {
                continue;
            }

            long busyUntil = DIALOGUE_BUSY_UNTIL.getOrDefault(uuid, 0L);
            if (now < busyUntil) {
                continue;
            }

            Long nextTick = NEXT_TIP_TICK.get(uuid);
            if (nextTick == null) {
                NEXT_TIP_TICK.put(uuid, now + INITIAL_GRACE_TICKS);
                continue;
            }
            if (now < nextTick) {
                continue;
            }

            Box searchBox = player.getBoundingBox().expand(PROXIMITY_RADIUS_H, PROXIMITY_RADIUS_V, PROXIMITY_RADIUS_H);
            List<Entity> candidates = world.getOtherEntities(player, searchBox, e -> e.isAlive() && isEligibleTipSpeaker(e));
            if (candidates.isEmpty()) {
                continue;
            }

            Entity nearest = null;
            double bestDistSq = Double.MAX_VALUE;
            for (Entity candidate : candidates) {
                double dSq = candidate.squaredDistanceTo(player);
                if (dSq < bestDistSq) {
                    bestDistSq = dSq;
                    nearest = candidate;
                }
            }
            if (nearest == null) {
                continue;
            }

            String speakerName = resolveSpeakerName(nearest);
            List<String> pool = buildTipsForSpeaker(nearest, player, story, prog);
            if (pool.isEmpty()) {
                continue;
            }

            String lastTip = LAST_TIP_TEXT.get(uuid);
            String chosen = pool.get(world.getRandom().nextInt(pool.size()));
            if (pool.size() > 1 && chosen.equals(lastTip)) {
                for (int tries = 0; tries < 4 && chosen.equals(lastTip); tries++) {
                    chosen = pool.get(world.getRandom().nextInt(pool.size()));
                }
            }

            int durationTicks = computeTipReadTicks(chosen);
            StoryDialoguePayload payload = new StoryDialoguePayload(
                    List.of(new StoryDialoguePayload.DialogueLine(speakerName, chosen, -1, durationTicks)),
                    false,
                    true,
                    true
            );
            ServerPlayNetworking.send(player, payload);

            LAST_TIP_TEXT.put(uuid, chosen);
            long range = MAX_COOLDOWN_TICKS - MIN_COOLDOWN_TICKS + 1L;
            long cooldown = MIN_COOLDOWN_TICKS + (long) world.getRandom().nextInt((int) range);
            NEXT_TIP_TICK.put(uuid, now + cooldown);
            markDialogueBusy(player, durationTicks + 60);
        }
    }

    /** Duración extendida para consejos: ~10s base + 2.5 ticks por carácter, entre 13s y 30s. */
    private static int computeTipReadTicks(String text) {
        int len = text == null ? 0 : text.length();
        return Math.max(260, Math.min(600, 200 + Math.round(len * 2.5F)));
    }

    private static boolean isEligibleTipSpeaker(Entity entity) {
        return entity instanceof PibbleEntity
                || entity instanceof ValiiUwuEntity
                || entity instanceof RoqueEntity
                || entity instanceof ChurrumaisEntity
                || entity instanceof ZioxEntity
                || entity instanceof CharlieKirkAllyEntity
                || entity instanceof AmloAllyEntity
                || entity instanceof TonyFase1Entity
                || entity instanceof TonyFase2Entity
                || entity instanceof TonyFase3Entity;
    }

    private static String resolveSpeakerName(Entity entity) {
        if (entity instanceof PibbleEntity) return "Pibble";
        if (entity instanceof ValiiUwuEntity) return "Valii Uwu";
        if (entity instanceof RoqueEntity) return "Roque";
        if (entity instanceof ChurrumaisEntity) return "Churrumais";
        if (entity instanceof ZioxEntity) return "Ziox";
        if (entity instanceof CharlieKirkAllyEntity) return "Charlie Kirk";
        if (entity instanceof AmloAllyEntity) return "AMLO";
        if (entity instanceof TonyFase1Entity) return "Bartender Tony";
        if (entity instanceof TonyFase3Entity) return "Guardia Tony";
        return "Tony";
    }

    private static List<String> buildTipsForSpeaker(
            Entity speaker,
            ServerPlayerEntity player,
            StoryProgressionState story,
            DungeonProgressionState prog
    ) {
        List<String> tips = new ArrayList<>();
        boolean isCasinoMember = speaker instanceof TonyFase1Entity
                || speaker instanceof TonyFase2Entity
                || speaker instanceof TonyFase3Entity;
        boolean stage1Revealed = (prog != null && (prog.isStageBriefed(DungeonStage.ISLA_PENSTEIN)
                || prog.isDungeonCompleted(DungeonStage.ISLA_PENSTEIN)
                || prog.isEntryDiscoveredForPlayer(player.getUuid(), "marijuana")));
        boolean casaBlancaRevealed = (prog != null && (prog.isStageBriefed(DungeonStage.CASA_BLANCA)
                || prog.isDungeonCompleted(DungeonStage.CASA_BLANCA)));

        StoryStep step = story != null ? story.getCurrentStep() : StoryStep.TALK_PIBBLE_INTRO;
        int stepOrdinal = step.ordinal();
        boolean postDebani = stepOrdinal >= StoryStep.TALK_PIBBLE_POST_DEBANI.ordinal()
                || (prog != null && prog.isDungeonCompleted(DungeonStage.CISTERNA));

        if (isCasinoMember) {
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:casino"));
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:pc_java"));
            if (speaker instanceof TonyFase3Entity) {
                tips.addAll(StoryDialogueRegistry.getLineTexts("tips:guardia"));
            }
            if (casaBlancaRevealed) {
                tips.addAll(StoryDialogueRegistry.getLineTexts("tips:casino_casa_blanca"));
            }
            if (postDebani) {
                tips.addAll(StoryDialogueRegistry.getLineTexts("tips:etapa_zona_anti"));
            }
            return tips;
        }

        tips.addAll(StoryDialogueRegistry.getLineTexts("tips:general"));
        tips.addAll(StoryDialogueRegistry.getLineTexts("tips:pc_java"));

        if (stage1Revealed) {
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:marihuana"));
        }

        if (speaker instanceof PibbleEntity) {
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:pibble"));
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:aliados"));
        } else if (speaker instanceof ZioxEntity) {
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:ziox"));
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:aliados"));
        } else if (speaker instanceof CharlieKirkAllyEntity) {
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:charlie"));
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:aliados"));
        } else if (speaker instanceof AmloAllyEntity) {
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:amlo"));
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:aliados"));
        } else if (speaker instanceof ValiiUwuEntity) {
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:aliados"));
        } else if (speaker instanceof RoqueEntity) {
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:roque"));
        } else if (speaker instanceof ChurrumaisEntity) {
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:churrumais"));
        }

        if (stepOrdinal <= StoryStep.DEFEAT_JEFRI_PENSTEIN.ordinal()) {
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:etapa_temprana"));
        } else if (stepOrdinal <= StoryStep.DEFEAT_JOSE_TORRES.ordinal()) {
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:etapa_hielo"));
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:etapa_media"));
        } else if (stepOrdinal <= StoryStep.DEFEAT_PALACIO_NACIONAL.ordinal()) {
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:etapa_media"));
        } else if (!postDebani) {
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:etapa_abismo"));
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:etapa_final"));
        } else {
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:etapa_zona_anti"));
            tips.addAll(StoryDialogueRegistry.getLineTexts("tips:etapa_final"));
        }

        return tips;
    }
}
