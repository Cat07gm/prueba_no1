package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;
import pruebano1.modid.ModSounds;
import pruebano1.modid.item.Top1SpecialItemHelper;
import pruebano1.modid.network.StoryDialoguePayload;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;
import pruebano1.modid.world.StoryProgressionState.StoryStep;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Controlador central de todos los diálogos de la historia principal:
 * - Impone el orden estricto paso por paso; si se intenta hablar con un NPC adelantado, bloquea
 *   el diálogo, avisa con qué NPC hablar primero y resalta a ese NPC si está cerca.
 * - Exige que todos Los MoMos conectados estén en el área la primera vez que se dispara cada diálogo,
 *   reproduciéndolo a todos al mismo tiempo con enfoque de cámara y tiempo amplio de lectura.
 * - Si un jugador vuelve a interactuar con un diálogo ya visto, se reproduce únicamente para él.
 */
public final class StoryDialogueManager {

    private static final double GROUP_PROXIMITY_RADIUS = 32.0D;
    private static final Map<String, List<StoryDialoguePayload.DialogueLine>> LAST_UNLOCKED_LINES = new HashMap<>();

    private StoryDialogueManager() {
    }

    public static void clearServerCaches() {
        LAST_UNLOCKED_LINES.clear();
    }

    /**
     * Evalúa una interacción de diálogo con un NPC de la historia.
     * @return true si el diálogo se ejecutó o mostró un bloqueo explícito; false si debe delegarse a otro flujo.
     */
    public static boolean tryHandleNpcDialogue(
            ServerPlayerEntity clicker,
            Entity npc,
            String npcKey,
            String npcDisplayName
    ) {
        MinecraftServer server = clicker.getServer();
        if (server == null) {
            return false;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null) {
            return false;
        }

        StoryStep current = story.getCurrentStep();

        // 1. Si el paso actual espera exactamente a este NPC, validar proximidad de todo el grupo
        if (current.expectsNpcDialogue() && current.getExpectedNpcKey().equals(npcKey)) {
            if (current == StoryStep.RETURN_CHURRUMAIS_TONY
                    && !StoryNpcManager.isChurrumaisNearNpc(server, npc, 30.0D)) {
                clicker.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.NEUTRAL, 0.85F, 0.92F);
                clicker.sendMessage(
                        Text.literal("Todavía no traes a Churrumais aquí a Draftea. Encuéntralo en la primera aldea israelita y tráelo caminando hasta acá.")
                                .formatted(Formatting.YELLOW),
                        false
                );
                clicker.sendMessage(
                        Text.literal("Trae a Churrumais al casino Draftea primero").formatted(Formatting.GOLD),
                        true
                );
                return true;
            }
            if (!checkGroupProximityOrNotify(server, clicker, npc, npcDisplayName)) {
                return true;
            }
            executeCurrentStepDialogue(server, story, current, npc, npcKey);
            return true;
        }

        // 2. Si este NPC ya tuvo al menos un diálogo desbloqueado en esta partida (y no toca todavía su próximo paso)
        if (story.hasNpcBeenTalkedTo(npcKey)) {
            List<StoryDialoguePayload.DialogueLine> cached = resolveLatestUnlockedLines(story, npcKey, npc.getId());
            if (!cached.isEmpty()) {
                clicker.getServerWorld().playSound(
                        null, npc.getX(), npc.getY(), npc.getZ(),
                        ModSounds.PIBBLE_TALK, SoundCategory.NEUTRAL, 0.65F, 1.0F
                );
                // Repetición individual: solo al jugador que hizo clic
                ServerPlayNetworking.send(clicker, new StoryDialoguePayload(cached, true));
                return true;
            }
        }

        // 3. Intento fuera de orden antes de tiempo: bloquear claramente y señalar con quién hablar primero
        sendOutOfOrderBlock(server, clicker, npc, npcDisplayName, current);
        return true;
    }

    private static boolean checkGroupProximityOrNotify(
            MinecraftServer server,
            ServerPlayerEntity clicker,
            Entity npc,
            String npcDisplayName
    ) {
        List<ServerPlayerEntity> missing = new ArrayList<>();
        ServerWorld npcWorld = npc.getWorld() instanceof ServerWorld sw ? sw : clicker.getServerWorld();
        double maxSq = GROUP_PROXIMITY_RADIUS * GROUP_PROXIMITY_RADIUS;

        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (p.isSpectator() || !p.isAlive()) {
                continue;
            }
            if (p.getServerWorld() != npcWorld || p.squaredDistanceTo(npc) > maxSq) {
                missing.add(p);
            }
        }

        if (missing.isEmpty()) {
            return true;
        }

        StringBuilder names = new StringBuilder();
        for (int i = 0; i < missing.size(); i++) {
            if (i > 0) names.append(", ");
            names.append(missing.get(i).getName().getString());
        }

        clicker.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.MASTER, 0.85F, 0.75F);
        clicker.sendMessage(
                Text.literal("Para hablar con " + npcDisplayName + " tienen que estar cerca todos Los MoMos. Faltan: ")
                        .formatted(Formatting.YELLOW)
                        .append(Text.literal(names.toString()).formatted(Formatting.GOLD)),
                false
        );
        clicker.sendMessage(
                Text.literal("Faltan MoMos cerca: " + names).formatted(Formatting.YELLOW),
                true
        );
        for (ServerPlayerEntity absent : missing) {
            absent.sendMessage(
                    Text.literal(clicker.getName().getString() + " te está esperando para hablar con " + npcDisplayName + ".")
                            .formatted(Formatting.AQUA),
                    false
            );
        }
        return false;
    }

    private static void sendOutOfOrderBlock(
            MinecraftServer server,
            ServerPlayerEntity clicker,
            Entity clickedNpc,
            String clickedName,
            StoryStep current
    ) {
        clicker.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.NEUTRAL, 0.85F, 0.92F);
        String msgText;
        if (current.expectsNpcDialogue()) {
            msgText = "Aún no puedes platicar con " + clickedName + ". Primero hablen con "
                    + current.getTargetName() + " (" + current.getLocationHint() + "). Presiona [J] para ver el objetivo.";
            highlightExpectedNpcNear(server, clicker, current.getExpectedNpcKey());
        } else {
            msgText = "Aún no toca platicar con " + clickedName + ". Objetivo actual: "
                    + current.getShortTitle() + " en " + current.getLocationHint() + ". Presiona [J] para más detalle.";
        }

        clicker.sendMessage(Text.literal(msgText).formatted(Formatting.RED), false);
        clicker.sendMessage(
                Text.literal("Primero: " + (current.expectsNpcDialogue() ? current.getTargetName() : current.getShortTitle()))
                        .formatted(Formatting.GOLD),
                true
        );
    }

    private static void highlightExpectedNpcNear(MinecraftServer server, ServerPlayerEntity clicker, String expectedNpcKey) {
        if (expectedNpcKey.isEmpty()) {
            return;
        }
        LivingEntity found = StoryNpcManager.findNpcByKey(server, expectedNpcKey);
        if (found != null && found.isAlive() && found.getWorld() == clicker.getServerWorld()) {
            found.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 120, 0, false, false, false));
        }
    }

    private static void executeCurrentStepDialogue(
            MinecraftServer server,
            StoryProgressionState story,
            StoryStep step,
            Entity npc,
            String npcKey
    ) {
        List<StoryDialoguePayload.DialogueLine> lines = buildLinesForStep(step, npc.getId(), story);
        if (lines.isEmpty()) {
            return;
        }

        LAST_UNLOCKED_LINES.put(npcKey, lines);
        story.markNpcTalked(npcKey);
        story.advanceIfAt(step);
        applySideEffectsAfterStep(server, story, step, npc);
        StoryProgressionState.broadcastToAll(server);

        if (npc.getWorld() instanceof ServerWorld sw) {
            sw.playSound(null, npc.getX(), npc.getY(), npc.getZ(),
                    ModSounds.PIBBLE_TALK, SoundCategory.NEUTRAL, 0.75F, 1.0F);
        }

        StoryDialoguePayload payload = new StoryDialoguePayload(lines, true);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, payload);
        }
    }

    private static void applySideEffectsAfterStep(
            MinecraftServer server,
            StoryProgressionState story,
            StoryStep step,
            Entity npc
    ) {
        switch (step) {
            case TALK_PIBBLE_INTRO, TALK_ROQUE_INTRO, RETURN_CHURRUMAIS_TONY -> {
                DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.ISLA_PENSTEIN);
                if (step == StoryStep.RETURN_CHURRUMAIS_TONY) {
                    story.markChurrumaisReturned();
                    StoryNpcManager.onChurrumaisReturnedToDraftea(server, npc);
                }
            }
            case FIND_CHURRUMAIS -> {
                story.markChurrumaisFound();
                if (npc instanceof pruebano1.modid.entity.ChurrumaisEntity dog) {
                    ServerPlayerEntity closest = dog.getWorld().getClosestPlayer(dog, 24.0D) instanceof ServerPlayerEntity sp ? sp : null;
                    if (closest != null) {
                        dog.startEscortFollow(closest);
                    }
                }
            }
            case RESCUE_ZIOX_ISLA -> {
                story.markZioxRescued();
                StoryNpcManager.moveZioxToLobbyAfterRescue(server);
                DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.CASA_JOSE_TORRES);
            }
            case TALK_ZIOX_POST_JOSE -> {
                DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.CASA_BLANCA);
            }
            case RECRUIT_CHARLIE_KIRK -> {
                story.unlockCharlie(npc.getUuid());
                DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.PALACIO_NACIONAL);
            }
            case RECRUIT_AMLO_POST_CLAUDIA -> {
                story.unlockAmlo(npc.getUuid());
                DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.CISTERNA);
            }
            case TALK_ZIOX_PRE_ZONA_ANTI -> {
                DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.ANTI_LON_TERRY);
            }
            default -> {
            }
        }
    }

    public static List<StoryDialoguePayload.DialogueLine> resolveLatestUnlockedLines(
            StoryProgressionState story,
            String npcKey,
            int entityId
    ) {
        List<StoryDialoguePayload.DialogueLine> raw = LAST_UNLOCKED_LINES.get(npcKey);
        if (raw != null && !raw.isEmpty()) {
            List<StoryDialoguePayload.DialogueLine> rebound = new ArrayList<>(raw.size());
            for (StoryDialoguePayload.DialogueLine l : raw) {
                rebound.add(new StoryDialoguePayload.DialogueLine(l.speakerName(), l.text(), entityId, l.durationTicks()));
            }
            return rebound;
        }
        // Fallback determinístico tras reiniciar el mundo desde NBT según progreso actual
        StoryStep fallbackStep = switch (npcKey) {
            case "pibble" -> StoryStep.TALK_PIBBLE_INTRO;
            case "valii_uwu" -> StoryStep.TALK_VALII_INTRO;
            case "roque" -> (story.hasObjectOrCompletedMoto() ? StoryStep.COMPLETED : StoryStep.TALK_ROQUE_INTRO);
            case "guardia_tony" -> story.isChurrumaisReturned() ? StoryStep.RETURN_CHURRUMAIS_TONY : StoryStep.TALK_GUARDIA_TONY_QUEST;
            case "churrumais" -> StoryStep.FIND_CHURRUMAIS;
            case "ziox" -> {
                if (story.getCurrentStep().ordinal() > StoryStep.TALK_ZIOX_PRE_ZONA_ANTI.ordinal()) yield StoryStep.TALK_ZIOX_PRE_ZONA_ANTI;
                if (story.getCurrentStep().ordinal() > StoryStep.TALK_ZIOX_POST_JOSE.ordinal()) yield StoryStep.TALK_ZIOX_POST_JOSE;
                yield StoryStep.RESCUE_ZIOX_ISLA;
            }
            case "charlie_kirk_ally" -> StoryStep.RECRUIT_CHARLIE_KIRK;
            case "amlo_ally" -> StoryStep.RECRUIT_AMLO_POST_CLAUDIA;
            default -> null;
        };
        if (fallbackStep == null) {
            return List.of();
        }
        return buildLinesForStep(fallbackStep, entityId, story);
    }

    private static List<StoryDialoguePayload.DialogueLine> buildLinesForStep(
            StoryStep step,
            int npcId,
            StoryProgressionState story
    ) {
        List<StoryDialoguePayload.DialogueLine> list = new ArrayList<>();
        switch (step) {
            case TALK_PIBBLE_INTRO -> {
                addLine(list, "Pibble", npcId, "Que onda chavales, al fin llegaron. Soy Pibble y por ahora soy de los pocos de este lado que no les van a soltar un tiro en cuanto los vean.");
                addLine(list, "Pibble", npcId, "Últimamente el mundo anda bien raro con eso que llaman Efecto Terry. Se está glitcheando todo por partes y aparecen estructuras donde antes no había nada. Alchile yo no le sé mucho a por qué pasa, nomás se nota que cada vez está peor.");
                addLine(list, "Pibble", npcId, "Por lo pronto ya les marqué el primer expediente en su Enciclopedia. Si arman una Lupa pueden escanear cosas con la tecla G, y con la tecla J ven qué toca hacer en la historia.");
                addLine(list, "Pibble", npcId, "Antes de lanzarse a lo loco, platiquen primero con Valii Uwu aquí al lado para que les eche la mano cuando salgan a explorar.");
            }
            case TALK_VALII_INTRO -> {
                addLine(list, "Valii Uwu", npcId, "Que onda MoMos, soy Valii Uwu. Yo los puedo acompañar cuando salgan, nomás me piden que los siga y voy tirando paro con curación y magia.");
                addLine(list, "Valii Uwu", npcId, "Si me llegan a bajar en pelea no se agüiten, reaparezco acá arriba en la Torre del Lobby.");
                addLine(list, "Valii Uwu", npcId, "Hablen con Roque también aquí en la azotea antes de bajar, anda todo agüitado porque le bajaron su moto y trae una marca rara.");
            }
            case TALK_ROQUE_INTRO -> {
                addLine(list, "Roque", npcId, "Que onda we, qué bueno que ya andan por aquí. Ando bien encabronado porque me volaron mi moto y alchile no la suelto ni de pedo.");
                addLine(list, "Roque", npcId, "Lo último que supe antes de que se desapareciera es que tenía grabada una marca rara, un sello que decía TOP 1 de Reynosa Tamaulipas. Ni idea de para qué sirve ese rollo, pero varios pesados de afuera andan tras cosas con ese mismo sello.");
                addLine(list, "Roque", npcId, "Antes de salir a buscar nada, bajen al casino Draftea Tony Diaz que está enfrente y hablen con Guardia Tony, él trae más chisme de qué anda pasando cerca de la aldea.");
            }
            case TALK_GUARDIA_TONY_QUEST -> {
                addLine(list, "Guardia Tony", npcId, "Qué rollo MoMos. Bienvenidos a Draftea Tony Diaz, nomás no hagan desmadre aquí adentro porque todo está protegido.");
                addLine(list, "Guardia Tony", npcId, "Oigan, aprovechando que van saliendo para el mundo, háganme un paro. Se me perdió mi perro Churrumais y se me hace que agarró camino hacia la primera aldea que encuentren por ahí.");
                addLine(list, "Guardia Tony", npcId, "Búsquenlo en esa aldea y tráiganmelo de vuelta. Mientras tanto también vayan checando con Netanyahu en las aldeas israelitas, porque ese compa es el que vende los mapas de las dungeons.");
            }
            case FIND_CHURRUMAIS -> {
                addLine(list, "Churrumais", npcId, "Guau... que onda we. Ya sé que me veo todo jodido arrastrando las patas de atrás, ps ya que, así ando tirando barrio desde que me salí del casino.");
                addLine(list, "Churrumais", npcId, "Ya que andan aquí con los israelitas, pregúntenle a Netanyahu por el mapa de Isla Penstein, ese don guarda todos los mapas de las dungeons que van saliendo.");
                addLine(list, "Churrumais", npcId, "Dicen que en esa isla está Jefri Penstein encerrando gente y rodeado de un chingo de Niños armados hasta los dientes. A ver si me llevan de regreso con Tony al casino para que deje de chillar.");
            }
            case RETURN_CHURRUMAIS_TONY -> {
                addLine(list, "Guardia Tony", npcId, "Ah, sí lo trajeron... nombre, muchas gracias, la neta hubiera preferido que lo dejaran allá tirado en la aldea pero ps ya ni modo, aquí está su recompensa por el mandado.");
                addLine(list, "Guardia Tony", npcId, "Ya con el mapa que vende Netanyahu en las aldeas israelitas láncense a Isla Penstein. Armen su equipo de Escarlata, entren con cuidado por los Niños del patio y túmbense a Jefri Penstein.");
                addLine(list, "Guardia Tony", npcId, "Dicen que ese vato guarda un objeto con el mismo sello de TOP 1 de Reynosa Tamaulipas que mencionó Roque.");
            }
            case RESCUE_ZIOX_ISLA -> {
                addLine(list, "Ziox", npcId, "Chavales... paro ahí, no me disparen. Soy Ziox, el hermano mayor de Lon Terry. Ese enfermo de Jefri Penstein me tenía encerrado aquí en la isla junto con la demás gente.");
                addLine(list, "Ziox", npcId, "Muchas gracias por tumbarlo, la neta pensé que ya no la libraba. Eso que agarraron de él es Milofans, y por lo visto sí trae el sello del TOP 1 de Reynosa Tamaulipas.");
                addLine(list, "Ziox", npcId, "Escuchen bien porque esto ya está más denso de lo que Pibble piensa: el Efecto Terry que está glitcheando el mundo viene de Anti Lon Terry, una versión glitcheada que está intentando juntar seis objetos con ese sello para coronarse TOP 1 de Reynosa Tamaulipas.");
                addLine(list, "Ziox", npcId, "Vámonos a la Torre del Lobby para organizarnos, y vayan con Netanyahu en las aldeas israelitas por el siguiente mapa, porque el que sigue es José Torres.");
            }
            case TALK_ZIOX_POST_JOSE -> {
                addLine(list, "Ziox", npcId, "Ggs chavales, ya cayó José Torres y aseguraron el GTA6 en físico. Ya van dos de seis.");
                addLine(list, "Ziox", npcId, "Ese vato no tenía remedio, nunca iba a soltar el objeto por las buenas. Ya se siente el Efecto Terry un poco más fuerte por las orillas del mundo, así que no se apendejen.");
                addLine(list, "Ziox", npcId, "Vayan con Netanyahu en las aldeas israelitas por el mapa de La Casa Blanca. Ahí anda Charlie Kirk guardando el tercer objeto, Pormhub.");
            }
            case RECRUIT_CHARLIE_KIRK -> {
                addLine(list, "Charlie Kirk", npcId, "Tranquilos weyes, ya bájense el arma. Aguántala un segundo, ya estuvo bueno de cotorreo.");
                addLine(list, "Charlie Kirk", npcId, "Vi que ustedes traen paro firme con los israelitas de las aldeas y que también se andan dando en la madre contra los mazis. La neta tenemos los mismos aliados y los mismos enemigos, así que mejor me paso de su lado.");
                addLine(list, "Charlie Kirk", npcId, "Ahí les queda el Pormhub que guardaba, ya llevan tres objetos del TOP 1 de Reynosa Tamaulipas. Si ocupan respaldo nomás háblenme y los sigo, paseo por la zona o me regreso a la Torre del Lobby.");
                addLine(list, "Charlie Kirk", npcId, "Para lo que sigue láncense con Netanyahu en alguna aldea israelita y pídanle el mapa de El Palacio Nacional, dicen que allá andan moviendo otra pieza fuerte.");
            }
            case RECRUIT_AMLO_POST_CLAUDIA -> {
                addLine(list, "AMLO", npcId, "Que onda mis MoMos, nombre, ni crean que me morí allá en el Zócalo, nomás me hice pato un rato porque ya vi cómo se puso el desmadre con Claudia.");
                addLine(list, "AMLO", npcId, "Me enteré de que ya recuperaron la Moto de Roque y que ahora van en camino a La Cisterna para buscar a Debani. Como buen presidente no me puedo hacer wey sabiendo que van para allá, así que me apunto con ustedes para ayudarlos.");
                addLine(list, "AMLO", npcId, "Vayan por el mapa de La Cisterna con Netanyahu en una aldea israelita. Yo aquí ando para cuando quieran que los acompañe o me quede cuidando el Lobby.");
            }
            case TALK_ZIOX_PRE_ZONA_ANTI -> {
                addLine(list, "Ziox", npcId, "A ver chavales, siéntense tantito porque ya tenemos cinco de seis objetos: Milofans, GTA6 en físico, Pormhub, la Moto de Roque y el Sixseven.");
                addLine(list, "Ziox", npcId, "El último que falta es el Token Pirata, y ese lo tiene directo Anti Lon Terry en Zona Anti, allá por las islas del End.");
                addLine(list, "Ziox", npcId, "Ya que vamos para Zona Anti y la arena está suspendida sobre el vacío, ármense las Alas Scarty si quieren moverse sin regarla en los saltos y revisen el mapa de Zona Anti con Netanyahu en las aldeas israelitas.");
                addLine(list, "Ziox", npcId, "Yo voy con ustedes hasta la arena. Ya nos la debemos desde Isla Penstein, así que no se rajen.");
            }
            case COMPLETED -> {
                if (story.getCollectedObjectIds().contains(Top1SpecialItemHelper.KEY_MOTO_DE_ROQUE)) {
                    addLine(list, "Roque", npcId, "Ahuevo we, ya me regresó la moto y con el desmadre resuelto. Ggs chavales, alchile sí quedaron como TOP 1 de Reynosa Tamaulipas.");
                }
            }
            default -> {
            }
        }
        return list;
    }

    /**
     * Escena de entrada de Zona Anti con cámara alternando entre Ziox y Anti Lon Terry.
     */
    public static int playZonaAntiIntroScene(
            MinecraftServer server,
            int zioxEntityId,
            int antiBossEntityId
    ) {
        List<StoryDialoguePayload.DialogueLine> lines = new ArrayList<>();
        addLine(lines, "Ziox", zioxEntityId, "Ahí está el cabrón... mira nomás cómo tiene todo el lugar glitcheado.");
        addLine(lines, "Anti Lon Terry", antiBossEntityId, "Hasta que caen, Los MoMos. Qué buen paro me hicieron paseando cinco piezas del TOP 1 de Reynosa Tamaulipas por todo el mapa, porque aquí yo ya traigo el Token Pirata.");
        addLine(lines, "Ziox", zioxEntityId, "Pérame tantito, no te vas a pasar de lanza así nomás...");
        addLine(lines, "Anti Lon Terry", antiBossEntityId, "Tú siempre de metiche, carnal. Qué sarra verte aquí todavía.");

        int totalTicks = 0;
        for (StoryDialoguePayload.DialogueLine l : lines) {
            totalTicks += l.durationTicks();
        }

        StoryDialoguePayload payload = new StoryDialoguePayload(lines, true);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, payload);
        }
        return totalTicks;
    }

    public static void broadcastLineGroup(MinecraftServer server, String speakerName, int speakerEntityId, String text, boolean focusCamera) {
        int dur = StoryDialoguePayload.computeReadTicks(text);
        StoryDialoguePayload payload = new StoryDialoguePayload(
                List.of(new StoryDialoguePayload.DialogueLine(speakerName, text, speakerEntityId, dur)),
                focusCamera
        );
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, payload);
        }
    }

    private static void addLine(List<StoryDialoguePayload.DialogueLine> list, String speaker, int id, String text) {
        list.add(new StoryDialoguePayload.DialogueLine(
                speaker,
                text,
                id,
                StoryDialoguePayload.computeReadTicks(text)
        ));
    }

    public static void confiscateFiveObjectsFromPlayers(MinecraftServer server, StoryProgressionState story) {
        boolean modified = false;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            for (int i = 0; i < p.getInventory().size(); i++) {
                ItemStack st = p.getInventory().getStack(i);
                if (st.isOf(ModItem.MILOFANS) || st.isOf(ModItem.GTA6_FISICO) || st.isOf(ModItem.PORMHUB)
                        || st.isOf(ModItem.MOTO_DE_ROQUE) || st.isOf(ModItem.SIXSEVEN)) {
                    String key = Top1SpecialItemHelper.getSpecialObjectKey(st);
                    story.recordSpecialObject(key);
                    p.getInventory().setStack(i, ItemStack.EMPTY);
                    modified = true;
                }
            }
        }
        if (modified || !story.isObjectsTakenByAnti()) {
            story.setObjectsTakenByAnti(true);
            StoryProgressionState.broadcastToAll(server);
        }
    }
}
