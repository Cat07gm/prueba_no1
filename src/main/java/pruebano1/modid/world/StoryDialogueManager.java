package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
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

/** Gestión de estado y lógica del sistema. */
public final class StoryDialogueManager {

    private static final double GROUP_PROXIMITY_RADIUS = 32.0D;
    private static final Map<String, List<StoryDialoguePayload.DialogueLine>> LAST_UNLOCKED_LINES = new HashMap<>();

    private static int pendingStarterLupaTicks = -1;
    private static int pendingZioxRescueTeleportTicks = -1;
    @Nullable
    private static RegistryKey<World> pendingZioxOriginWorld = null;
    private static int pendingZioxOriginChunkX = 0;
    private static int pendingZioxOriginChunkZ = 0;

    private StoryDialogueManager() {
    }

    public static void clearServerCaches() {
        LAST_UNLOCKED_LINES.clear();
        pendingStarterLupaTicks = -1;
        pendingZioxRescueTeleportTicks = -1;
        pendingZioxOriginWorld = null;
        pendingZioxOriginChunkX = 0;
        pendingZioxOriginChunkZ = 0;
    }

    public static boolean isStarterLupaPending() {
        return pendingStarterLupaTicks >= 0;
    }

    public static boolean isZioxRescueTeleportPending() {
        return pendingZioxRescueTeleportTicks >= 0;
    }

    private static int computeDisplayTicks(StoryDialoguePayload.DialogueLine line) {
        return Math.max(115, line.durationTicks());
    }

    private static int computeDelayUntilLineContaining(
            List<StoryDialoguePayload.DialogueLine> lines,
            String needle,
            int fallbackIndex,
            int extraTicks
    ) {
        if (lines.isEmpty()) {
            return Math.max(0, extraTicks);
        }
        int targetIdx = -1;
        for (int i = 0; i < lines.size(); i++) {
            String text = lines.get(i).text();
            if (text != null && text.contains(needle)) {
                targetIdx = i;
                break;
            }
        }
        if (targetIdx < 0) {
            targetIdx = Math.min(fallbackIndex, Math.max(0, lines.size() - 1));
        }
        int delay = 0;
        for (int i = 0; i < targetIdx; i++) {
            delay += computeDisplayTicks(lines.get(i));
        }
        return delay + extraTicks;
    }

    private static int computeTotalDialogueTicks(List<StoryDialoguePayload.DialogueLine> lines, int extraTicks) {
        int total = 0;
        for (StoryDialoguePayload.DialogueLine line : lines) {
            total += computeDisplayTicks(line);
        }
        return total + extraTicks;
    }

    public static void tickServer(MinecraftServer server) {
        if (server == null) {
            return;
        }
        if (pendingStarterLupaTicks >= 0) {
            pendingStarterLupaTicks--;
            if (pendingStarterLupaTicks <= 0) {
                pendingStarterLupaTicks = -1;
                StoryProgressionState story = StoryProgressionState.get(server);
                grantStarterLupaToAllMoMos(server, story);
            }
        }
        if (pendingZioxRescueTeleportTicks >= 0) {
            pendingZioxRescueTeleportTicks--;
            if (pendingZioxRescueTeleportTicks <= 0) {
                RegistryKey<World> originWorld = pendingZioxOriginWorld;
                int cx = pendingZioxOriginChunkX;
                int cz = pendingZioxOriginChunkZ;
                pendingZioxRescueTeleportTicks = -1;
                pendingZioxOriginWorld = null;
                StoryNpcManager.moveZioxToLobbyAfterRescue(server, originWorld, cx, cz);
            }
        }
    }

    public static void flushPendingDialogueActionsOnStopping(MinecraftServer server) {
        if (server == null) {
            return;
        }
        if (pendingStarterLupaTicks >= 0) {
            pendingStarterLupaTicks = -1;
            grantStarterLupaToAllMoMos(server, StoryProgressionState.get(server));
        }
        if (pendingZioxRescueTeleportTicks >= 0) {
            RegistryKey<World> originWorld = pendingZioxOriginWorld;
            int cx = pendingZioxOriginChunkX;
            int cz = pendingZioxOriginChunkZ;
            pendingZioxRescueTeleportTicks = -1;
            pendingZioxOriginWorld = null;
            StoryNpcManager.moveZioxToLobbyAfterRescue(server, originWorld, cx, cz);
        }
    }

    /** Procesa el evento o acción solicitada. */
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

        // Progresión y eventos
        if (current.expectsNpcDialogue() && current.getExpectedNpcKey().equals(npcKey)) {
            if (current == StoryStep.RETURN_CHURRUMAIS_TONY
                    && !StoryNpcManager.isChurrumaisNearNpc(server, npc, 30.0D)) {
                clicker.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.NEUTRAL, 0.85F, 0.92F);
                clicker.sendMessage(
                        Text.literal("Todavía no traes a Churrumais aquí a Draftea. Búscalo en la aldea del mapa y tráelo cargado (con Carry On) o caminando hasta acá.")
                                .formatted(Formatting.YELLOW),
                        false
                );
                clicker.sendMessage(
                        Text.literal("Trae a Churrumais al casino Draftea primero").formatted(Formatting.GOLD),
                        true
                );
                return true;
            }
            if (current == StoryStep.RECOVER_MAZI_DOSSIER && !hasInventoryItem(clicker, ModItem.EXPEDIENTE_CIFRADO_MAZI)) {
                clicker.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.NEUTRAL, 0.85F, 0.92F);
                clicker.sendMessage(
                        Text.literal("Todavía no traes el Expediente Cifrado Mazi. Asalten una Base Militar Mazi (cofres o capitán) o bajen a Hipler para sacarlo.")
                                .formatted(Formatting.YELLOW),
                        false
                );
                clicker.sendMessage(Text.literal("Necesitas un Expediente Cifrado Mazi").formatted(Formatting.GOLD), true);
                return true;
            }
            if (current == StoryStep.INTERCEPT_MAZI_COMMANDER && !hasInventoryItem(clicker, ModItem.CREDENCIAL_DIPLOMATICA)) {
                clicker.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.NEUTRAL, 0.85F, 0.92F);
                clicker.sendMessage(
                        Text.literal("Falta la Credencial Diplomática Mazi. Consíguela con Hipler en una raid o en bóvedas de Bases Militares Mazis.")
                                .formatted(Formatting.YELLOW),
                        false
                );
                clicker.sendMessage(Text.literal("Necesitas la Credencial Diplomática Mazi").formatted(Formatting.GOLD), true);
                return true;
            }
            if (!checkGroupProximityOrNotify(server, clicker, npc, npcDisplayName)) {
                return true;
            }
            if (current == StoryStep.RECOVER_MAZI_DOSSIER) {
                consumeInventoryItem(clicker, ModItem.EXPEDIENTE_CIFRADO_MAZI, 1);
            } else if (current == StoryStep.INTERCEPT_MAZI_COMMANDER) {
                consumeInventoryItem(clicker, ModItem.CREDENCIAL_DIPLOMATICA, 1);
            }
            executeCurrentStepDialogue(server, story, current, npc, npcKey);
            return true;
        }

        // Progresión y eventos
        if (story.hasNpcBeenTalkedTo(npcKey)) {
            if (("pibble".equals(npcKey) && isStarterLupaPending())
                    || ("ziox".equals(npcKey) && isZioxRescueTeleportPending())) {
                return true;
            }
            if ("guardia_tony".equals(npcKey) && current == StoryStep.FIND_CHURRUMAIS) {
                StoryNpcManager.ensurePlayerHasChurrumaisMap(server, clicker, npc.getBlockPos());
            }
            List<StoryDialoguePayload.DialogueLine> cached = resolveLatestUnlockedLines(story, npcKey, npc.getId());
            if (!cached.isEmpty()) {
                clicker.getServerWorld().playSound(
                        null, npc.getX(), npc.getY(), npc.getZ(),
                        ModSounds.PIBBLE_TALK, SoundCategory.NEUTRAL, 0.65F, 1.0F
                );
                // Sección auxiliar
                ServerPlayNetworking.send(clicker, new StoryDialoguePayload(cached, true, true));
                return true;
            }
        }

        // Actualización periódica
        sendOutOfOrderBlock(server, clicker, npc, npcDisplayName, current);
        return true;
    }

    public static boolean checkGroupProximityOrNotify(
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
        String discoveredEntityEntryId = npcEntityEntryId(npcKey);
        if (discoveredEntityEntryId != null) {
            DungeonProgressionState.recordNpcDiscoveredForTeam(server, discoveredEntityEntryId);
        }
        story.advanceIfAt(step);
        applySideEffectsAfterStep(server, story, step, npc, lines);
        StoryProgressionState.broadcastToAll(server);

        if (npc.getWorld() instanceof ServerWorld sw) {
            sw.playSound(null, npc.getX(), npc.getY(), npc.getZ(),
                    ModSounds.PIBBLE_TALK, SoundCategory.NEUTRAL, 0.75F, 1.0F);
        }

        StoryDialoguePayload payload = new StoryDialoguePayload(lines, true, false);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, payload);
        }
        int busyTicks = Math.max(240, computeTotalDialogueTicks(lines, 20));
        NpcAmbientTipsManager.markDialogueBusyForAll(server, busyTicks);
    }

    @Nullable
    private static String npcEntityEntryId(String npcKey) {
        if (npcKey == null) {
            return null;
        }
        return switch (npcKey) {
            case "pibble" -> "entity_pibble";
            case "valii_uwu" -> "entity_valii_uwu";
            case "roque" -> "entity_roque";
            case "guardia_tony" -> "entity_tony_fase3";
            case "churrumais" -> "entity_churrumais";
            case "ziox" -> "entity_ziox";
            case "charlie_kirk_ally" -> "entity_charlie_kirk_ally";
            case "amlo_ally" -> "entity_amlo_ally";
            default -> null;
        };
    }

    private static boolean hasInventoryItem(ServerPlayerEntity player, net.minecraft.item.Item item) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (!st.isEmpty() && st.isOf(item)) {
                return true;
            }
        }
        return false;
    }

    private static void consumeInventoryItem(ServerPlayerEntity player, net.minecraft.item.Item item, int count) {
        int rem = count;
        for (int i = 0; i < player.getInventory().size() && rem > 0; i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (!st.isEmpty() && st.isOf(item)) {
                int take = Math.min(rem, st.getCount());
                st.decrement(take);
                if (st.isEmpty()) {
                    player.getInventory().setStack(i, ItemStack.EMPTY);
                }
                rem -= take;
            }
        }
        player.getInventory().markDirty();
        player.currentScreenHandler.sendContentUpdates();
    }

    private static void applySideEffectsAfterStep(
            MinecraftServer server,
            StoryProgressionState story,
            StoryStep step,
            Entity npc,
            List<StoryDialoguePayload.DialogueLine> lines
    ) {
        switch (step) {
            case TALK_PIBBLE_INTRO -> {
                DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.ISLA_PENSTEIN);
                pendingStarterLupaTicks = computeDelayUntilLineContaining(lines, "Lupa", 2, 15);
            }
            case TALK_ROQUE_INTRO, RETURN_CHURRUMAIS_TONY -> {
                DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.ISLA_PENSTEIN);
                if (step == StoryStep.RETURN_CHURRUMAIS_TONY) {
                    story.markChurrumaisReturned();
                    StoryNpcManager.onChurrumaisReturnedToDraftea(server, npc);
                }
            }
            case RECOVER_MAZI_DOSSIER -> DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.ISLA_PENSTEIN);
            case TALK_GUARDIA_TONY_QUEST -> StoryNpcManager.onGuardiaTonyAssignChurrumaisQuest(server, npc);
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
                if (npc.getWorld() instanceof ServerWorld sw) {
                    pendingZioxOriginWorld = sw.getRegistryKey();
                    pendingZioxOriginChunkX = npc.getChunkPos().x;
                    pendingZioxOriginChunkZ = npc.getChunkPos().z;
                } else {
                    pendingZioxOriginWorld = null;
                }
                pendingZioxRescueTeleportTicks = computeTotalDialogueTicks(lines, 10);
                DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.CASA_JOSE_TORRES);
            }
            case INTERCEPT_MAZI_COMMANDER -> {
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
        // Persistencia y estado
        StoryStep fallbackStep = switch (npcKey) {
            case "pibble" -> StoryStep.TALK_PIBBLE_INTRO;
            case "valii_uwu" -> StoryStep.TALK_VALII_INTRO;
            case "roque" -> (story.hasObjectOrCompletedMoto() ? StoryStep.COMPLETED : StoryStep.TALK_ROQUE_INTRO);
            case "guardia_tony" -> {
                if (story.getCurrentStep().ordinal() > StoryStep.RECOVER_MAZI_DOSSIER.ordinal()) yield StoryStep.RECOVER_MAZI_DOSSIER;
                yield story.isChurrumaisReturned() ? StoryStep.RETURN_CHURRUMAIS_TONY : StoryStep.TALK_GUARDIA_TONY_QUEST;
            }
            case "churrumais" -> StoryStep.FIND_CHURRUMAIS;
            case "ziox" -> {
                if (story.getCurrentStep().ordinal() > StoryStep.TALK_ZIOX_PRE_ZONA_ANTI.ordinal()) yield StoryStep.TALK_ZIOX_PRE_ZONA_ANTI;
                if (story.getCurrentStep().ordinal() > StoryStep.INTERCEPT_MAZI_COMMANDER.ordinal()) yield StoryStep.INTERCEPT_MAZI_COMMANDER;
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
                addLine(list, "Pibble", npcId, "Por lo pronto ya les marqué el primer expediente y ahí les va una Lupa a cada uno para que escaneen cosas; con la tecla G abren la Enciclopedia y con la tecla J ven qué toca hacer en la historia.");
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
                addLine(list, "Guardia Tony", npcId, "Oigan, aprovechando que van saliendo para el mundo, háganme un paro. Se me perdió mi perro Churrumais y se me hace que agarró camino hacia una aldea israelita.");
                addLine(list, "Guardia Tony", npcId, "Ahí les va un mapa a cada uno con la ubicación exacta de esa aldea para que no anden dando vueltas. Búsquenlo allá y tráiganmelo cargado o caminando, y de paso chequen los mapas de dungeons con Netanyahu.");
            }
            case FIND_CHURRUMAIS -> {
                addLine(list, "Churrumais", npcId, "Guau... que onda we. Ya sé que me veo todo jodido arrastrando las patas de atrás, ps ya que, así ando tirando barrio desde que me salí del casino.");
                addLine(list, "Churrumais", npcId, "Ya que andan aquí con los israelitas, pregúntenle a Netanyahu por el mapa de Isla Penstein, ese don guarda todos los mapas de las dungeons que van saliendo.");
                addLine(list, "Churrumais", npcId, "Dicen que en esa isla está Jefri Penstein encerrando gente y rodeado de un chingo de Niños armados hasta los dientes. A ver si me llevan de regreso con Tony al casino para que deje de chillar.");
            }
            case RETURN_CHURRUMAIS_TONY -> {
                addLine(list, "Guardia Tony", npcId, "Ah, sí lo trajeron... nombre, muchas gracias, la neta hubiera preferido que lo dejaran allá tirado en la aldea pero ps ya ni modo, aquí está su recompensa por el mandado.");
                addLine(list, "Guardia Tony", npcId, "Antes de lanzarse directo al mar, calibren su Enciclopedia usando la Lupa en 3 cosas nuevas del mundo (palmeras, tiendas OXXO, aldeanos o minerales de Escarlata). Cada quien sube su propio % de Exploración con buffs personales.");
                addLine(list, "Guardia Tony", npcId, "Ya que calibren la Lupa (3/3), asalten una Base Militar Mazi para sacarle el Expediente Cifrado Mazi a sus cofres o capitanes y me lo traen aquí a Draftea para ubicar bien Isla Penstein.");
            }
            case RECOVER_MAZI_DOSSIER -> {
                addLine(list, "Guardia Tony", npcId, "¡Órale, sí sacaron el Expediente Cifrado Mazi! Dejen le pego una revisada rápida a estas coordenadas...");
                addLine(list, "Guardia Tony", npcId, "Ya quedó amarrado: los mazis estaban moviendo suministros rumbo a Isla Penstein. Vayan con Netanyahu en una aldea israelita por el mapa, equipen armadura de Escarlata y bajen a Jefri Penstein por Milofans.");
            }
            case RESCUE_ZIOX_ISLA -> {
                addLine(list, "Ziox", npcId, "Chavales... paro ahí, no me disparen. Soy Ziox, el hermano mayor de Lon Terry. Ese enfermo de Jefri Penstein me tenía encerrado aquí en la isla junto con la demás gente.");
                addLine(list, "Ziox", npcId, "Muchas gracias por tumbarlo, la neta pensé que ya no la libraba. Eso que agarraron de él es Milofans, y por lo visto sí trae el sello del TOP 1 de Reynosa Tamaulipas.");
                addLine(list, "Ziox", npcId, "Escuchen bien porque esto ya está más denso de lo que Pibble piensa: el Efecto Terry viene de Anti Lon Terry, una versión glitcheada que busca juntar seis objetos con ese sello para coronarse TOP 1 de Reynosa Tamaulipas.");
                addLine(list, "Ziox", npcId, "Como la azotea del Lobby está bien apretada y no cabe ni madres ahí, vámonos a terreno abierto (a más de 80 bloques del Lobby y de Draftea), crafteen la Baliza Rastreadora de Terry sobre una base metálica 3x3 y actívenla para fijar la señal de José Torres.");
            }
            case TALK_ZIOX_POST_JOSE -> {
                addLine(list, "Ziox", npcId, "Ggs chavales, ya cayó José Torres y aseguraron el GTA6 en físico. Ya van dos de seis.");
                addLine(list, "Ziox", npcId, "Pero todavía nos falta paso libre hacia la Casa Blanca: los mazis cerraron las rutas diplomáticas.");
                addLine(list, "Ziox", npcId, "Consigan una Credencial Diplomática Mazi tumbándose al líder Hipler al final de una raid o saqueando la bóveda de una Base Militar Mazi, y tráiganmela aquí al Lobby.");
            }
            case INTERCEPT_MAZI_COMMANDER -> {
                addLine(list, "Ziox", npcId, "¡A huevo! Con esta Credencial Diplomática Mazi ya tenemos paso limpio hacia La Casa Blanca.");
                addLine(list, "Ziox", npcId, "Láncense con Netanyahu en las aldeas israelitas por el mapa de La Casa Blanca, pasen su Permiso para portar armas y túmbense a Charlie Kirk y Donald Trump por Pormhub.");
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
                addLine(list, "Ziox", npcId, "A ver chavales, siéntense tantito porque ya sellaron las 3 Brechas Glitch y tenemos cinco de seis objetos: Milofans, GTA6 en físico, Pormhub, la Moto de Roque y el Sixseven.");
                addLine(list, "Ziox", npcId, "El último que falta es el Token Pirata, y ese lo tiene directo Anti Lon Terry en Zona Anti, allá por las islas del End, acompañado de los Ecos Modo Anti de los jefes pasados.");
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

    /** Procesa el evento o acción solicitada. */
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

        StoryDialoguePayload payload = new StoryDialoguePayload(lines, true, false);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, payload);
        }
        return totalTicks;
    }

    public static void broadcastLineGroup(MinecraftServer server, String speakerName, int speakerEntityId, String text, boolean focusCamera) {
        int dur = StoryDialoguePayload.computeReadTicks(text);
        StoryDialoguePayload payload = new StoryDialoguePayload(
                List.of(new StoryDialoguePayload.DialogueLine(speakerName, text, speakerEntityId, dur)),
                focusCamera,
                false
        );
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, payload);
        }
    }

    public static void sendSinglePlayerSkippableLine(
            ServerPlayerEntity player,
            String speakerName,
            int speakerEntityId,
            String text,
            boolean focusCamera
    ) {
        int dur = StoryDialoguePayload.computeReadTicks(text);
        StoryDialoguePayload payload = new StoryDialoguePayload(
                List.of(new StoryDialoguePayload.DialogueLine(speakerName, text, speakerEntityId, dur)),
                focusCamera,
                true
        );
        ServerPlayNetworking.send(player, payload);
    }

    private static void addLine(List<StoryDialoguePayload.DialogueLine> list, String speaker, int id, String text) {
        list.add(new StoryDialoguePayload.DialogueLine(
                speaker,
                text,
                id,
                StoryDialoguePayload.computeReadTicks(text)
        ));
    }

    public static void sendGroupDialogue(
            MinecraftServer server,
            Entity speakerNpc,
            String speakerName,
            List<String> texts,
            boolean focusCamera
    ) {
        if (server == null || speakerNpc == null || texts == null || texts.isEmpty()) {
            return;
        }
        List<StoryDialoguePayload.DialogueLine> dialogueLines = new ArrayList<>(texts.size());
        for (String line : texts) {
            dialogueLines.add(new StoryDialoguePayload.DialogueLine(
                    speakerName,
                    line,
                    speakerNpc.getId(),
                    StoryDialoguePayload.computeReadTicks(line)
            ));
        }
        StoryDialoguePayload payload = new StoryDialoguePayload(dialogueLines, focusCamera, false);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, payload);
        }
        NpcAmbientTipsManager.markDialogueBusyForAll(server, Math.max(200, dialogueLines.size() * 150));
        speakerNpc.getWorld().playSound(
                null,
                speakerNpc.getBlockPos(),
                ModSounds.PIBBLE_TALK,
                SoundCategory.NEUTRAL,
                0.75F,
                1.0F
        );
    }

    public static void sendSinglePlayerSkippableDialogue(
            ServerPlayerEntity player,
            Entity speakerNpc,
            String speakerName,
            List<String> texts,
            boolean focusCamera
    ) {
        if (player == null || speakerNpc == null || texts == null || texts.isEmpty()) {
            return;
        }
        List<StoryDialoguePayload.DialogueLine> dialogueLines = new ArrayList<>(texts.size());
        for (String line : texts) {
            dialogueLines.add(new StoryDialoguePayload.DialogueLine(
                    speakerName,
                    line,
                    speakerNpc.getId(),
                    StoryDialoguePayload.computeReadTicks(line)
            ));
        }
        ServerPlayNetworking.send(player, new StoryDialoguePayload(dialogueLines, focusCamera, true));
        NpcAmbientTipsManager.markDialogueBusy(player, Math.max(160, dialogueLines.size() * 150));
        player.playSoundToPlayer(ModSounds.PIBBLE_TALK, SoundCategory.NEUTRAL, 0.7F, 1.0F);
    }

    public static void grantStarterLupaToAllMoMos(MinecraftServer server, StoryProgressionState story) {
        if (server == null || story == null) {
            return;
        }
        story.markStarterLupaGranted();
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ensurePlayerHasStarterLupa(p, story);
        }
    }

    public static void ensurePlayerHasStarterLupaIfUnlocked(ServerPlayerEntity player) {
        if (player == null || player.getServer() == null) {
            return;
        }
        if (isStarterLupaPending()) {
            return;
        }
        StoryProgressionState story = StoryProgressionState.get(player.getServer());
        if (story != null && (story.isStarterLupaGranted() || story.hasNpcBeenTalkedTo("pibble"))) {
            if (!story.isStarterLupaGranted()) {
                story.markStarterLupaGranted();
            }
            ensurePlayerHasStarterLupa(player, story);
        }
    }

    private static void ensurePlayerHasStarterLupa(ServerPlayerEntity player, StoryProgressionState story) {
        if (!story.isStarterLupaGranted() || story.hasClaimedStarterLupa(player.getUuid())) {
            return;
        }
        story.markStarterLupaClaimed(player.getUuid());
        boolean alreadyCarrying = false;
        for (int i = 0; i < player.getInventory().size(); i++) {
            if (player.getInventory().getStack(i).isOf(ModItem.LUPA)) {
                alreadyCarrying = true;
                break;
            }
        }
        if (!alreadyCarrying) {
            ItemStack lupa = new ItemStack(ModItem.LUPA);
            if (!player.getInventory().insertStack(lupa)) {
                player.dropItem(lupa, false);
            }
            player.playSoundToPlayer(SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.75F, 1.15F);
            player.sendMessage(
                    Text.literal("Pibble te dio una Lupa. Mantén clic derecho sobre bloques, ítems o mobs para registrarlos en tu Enciclopedia [G].")
                            .formatted(Formatting.GOLD),
                    false
            );
        }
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
