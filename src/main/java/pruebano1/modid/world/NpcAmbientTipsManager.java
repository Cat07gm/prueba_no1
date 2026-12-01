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
import pruebano1.modid.entity.RoqueEntity;
import pruebano1.modid.entity.TonyFase1Entity;
import pruebano1.modid.entity.TonyFase2Entity;
import pruebano1.modid.entity.TonyFase3Entity;
import pruebano1.modid.entity.ValiiUwuEntity;
import pruebano1.modid.entity.ZioxEntity;
import pruebano1.modid.network.StoryDialoguePayload;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Gestión de estado y lógica del sistema. */
public final class NpcAmbientTipsManager {

    private static final double PROXIMITY_RADIUS_H = 7.5D;
    private static final double PROXIMITY_RADIUS_V = 3.5D;
    private static final long INITIAL_GRACE_TICKS = 300L;
    private static final long MIN_COOLDOWN_TICKS = 1100L;
    private static final long MAX_COOLDOWN_TICKS = 1800L;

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

            int durationTicks = StoryDialoguePayload.computeReadTicks(chosen);
            StoryDialoguePayload payload = new StoryDialoguePayload(
                    List.of(new StoryDialoguePayload.DialogueLine(speakerName, chosen, -1, durationTicks)),
                    false,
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

    private static boolean isEligibleTipSpeaker(Entity entity) {
        return entity instanceof ValiiUwuEntity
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

        if (isCasinoMember) {
            tips.add("Dato del casino: en la mesa de Draftea Diaz puedes apostar lingotes y gemas además de darle a las máquinas Draftea con Tony Coins.");
            tips.add("Por si no lo sabías, en la Ruleta de Todo o Nada te pueden tocar premios pesados, aunque también te arriesgas a quedar anexado un rato.");
            tips.add("Adentro de Draftea Tony Diaz no entran explosiones, fuego ni PvP, así que pueden usarlo como punto seguro para repartirse equipo.");
            tips.add("En la barra del Lounge Bar, Bartender Tony te cambia Tony Coins por comida y bebidas especiales que tiran paro en pelea.");
            tips.add("Los Israelitas de las aldeas no solo venden mapas con Netanyahu; varios traen trueques útiles para armarse antes de salir.");
            tips.add("Si provocan una raid en alguna aldea con Mal Presagio y aguantan hasta el último asalto, baja un líder mazi pesado con bigote.");
            if (casaBlancaRevealed) {
                tips.add("Dicen que en las celdas de La Casa Blanca tanto El Chapito como Pi Didi traen chambas en equipo si van todos juntos la primera vez.");
            }
            return tips;
        }

        tips.add("Dato rápido: con la Lupa mantén clic derecho apuntando directo a un bloque o mob, o sosteniendo un ítem en la otra mano, para destaparlo en la Enciclopedia sin esperar etapa.");
        tips.add("¿Sabías que si llevas un Tótem en la ranura especial de bolsillo de tu inventario también te salva aunque no lo traigas equipado en la mano?");
        tips.add("Las Mochilas Terry guardan todo lo que traen adentro y hasta su nombre cuando las mejoras a una versión superior en la mesa de crafteo.");
        tips.add("Los Nazitotems también los sueltan los Mazis Inmortales en las Bases Militares Mazis y Mansiones del Bosque, no nada más en las dungeons.");
        tips.add("En las Bases Militares Mazis nuevas hay bloques de Mercancía guardados, y la variante de depósito subterráneo es la que más junta.");
        tips.add("Tip útil: si ya leíste un diálogo viejo y lo volviste a picar, puedes cerrarlo de volada sin esperar a que termine la barra.");

        if (stage1Revealed) {
            tips.add("Dato poco sabido: la Marihuana se puede plantar en tierra arada como cultivo normal; crece despacio como la caña y no agarra polvo de hueso.");
            tips.add("Si rodeas en cruz cualquier comida con 4 de Marihuana en la mesa de crafteo la potencias para que dé Regeneración I y Resistencia I 15 segundos, o suba +1 nivel si ya tenías uno.");
            tips.add("Ojo con la comida potenciada: si te comes otra antes de que acaben los 15 segundos, no suma otro nivel extra, nomás reinicia los 15 segundos con esa potencia.");
        }

        if (speaker instanceof ValiiUwuEntity || speaker instanceof CharlieKirkAllyEntity || speaker instanceof AmloAllyEntity) {
            tips.add("Acuérdate que si caemos en alguna pelea afuera no nos pierdes para siempre: reaparecemos acá arriba en la Torre del Lobby.");
        } else if (speaker instanceof RoqueEntity) {
            tips.add("Dato que casi nadie pela: los Brazaletes de Escarlata se sienten un buen en combate rápido si los combinas con comida potenciada antes de entrar.");
        } else if (speaker instanceof ChurrumaisEntity) {
            tips.add("Guau... si alguna vez me atoro en el camino me pueden cargar con Carry On o picarme para que los alcance más rápido.");
        }

        return tips;
    }
}
