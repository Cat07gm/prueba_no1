package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.inventory.EnderChestInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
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
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.ModSounds;
import pruebano1.modid.entity.TonyFase1Entity;
import pruebano1.modid.item.MarijuanaFoodHelper;
import pruebano1.modid.item.Top1SpecialItemHelper;
import pruebano1.modid.network.StoryDialoguePayload;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;
import pruebano1.modid.world.StoryProgressionState.StoryStep;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Gestión central de diálogos narrativos, escenas grupales y progresión conversacional. */
public final class StoryDialogueManager {

    private static final double GROUP_PROXIMITY_RADIUS = 36.0D;
    private static final Map<String, List<StoryDialoguePayload.DialogueLine>> LAST_UNLOCKED_LINES = new HashMap<>();
    private static final Map<UUID, Long> ACTIVE_STORY_BOX_UNTIL_TICK = new ConcurrentHashMap<>();

    private static int pendingStarterLupaTicks = -1;
    private static int pendingZioxRescueTeleportTicks = -1;
    private static int pendingPreZonaAntiLontotemsTicks = -1;
    @Nullable
    private static RegistryKey<World> pendingZioxOriginWorld = null;
    private static int pendingZioxOriginChunkX = 0;
    private static int pendingZioxOriginChunkZ = 0;

    private StoryDialogueManager() {
    }

    public static void clearServerCaches() {
        LAST_UNLOCKED_LINES.clear();
        ACTIVE_STORY_BOX_UNTIL_TICK.clear();
        cancelPendingTimers();
    }

    public static void markPlayerInStoryBox(@Nullable ServerPlayerEntity player, int durationTicks) {
        if (player == null || player.getServer() == null || player.getServer().getOverworld() == null) {
            return;
        }
        long until = player.getServer().getOverworld().getTime() + Math.max(20, durationTicks);
        ACTIVE_STORY_BOX_UNTIL_TICK.merge(player.getUuid(), until, Math::max);
    }

    public static void markAllPlayersInStoryBox(@Nullable MinecraftServer server, int durationTicks) {
        if (server == null || server.getOverworld() == null) {
            return;
        }
        long until = server.getOverworld().getTime() + Math.max(20, durationTicks);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ACTIVE_STORY_BOX_UNTIL_TICK.merge(p.getUuid(), until, Math::max);
        }
    }

    public static boolean isPlayerInStoryBox(@Nullable ServerPlayerEntity player) {
        if (player == null || player.getServer() == null || player.getServer().getOverworld() == null) {
            return false;
        }
        long now = player.getServer().getOverworld().getTime();
        return now < ACTIVE_STORY_BOX_UNTIL_TICK.getOrDefault(player.getUuid(), 0L);
    }

    public static boolean isNpcIntroducedForMenu(@Nullable StoryProgressionState story, String npcKey) {
        if (story == null || npcKey == null) {
            return true;
        }
        if (story.hasNpcBeenTalkedTo(npcKey)) {
            return true;
        }
        int ord = story.getCurrentStep().ordinal();
        return switch (npcKey) {
            case "pibble" -> ord > StoryStep.TALK_PIBBLE_INTRO.ordinal();
            case "valii_uwu" -> ord > StoryStep.TALK_VALII_INTRO.ordinal();
            case "roque" -> ord > StoryStep.TALK_ROQUE_INTRO.ordinal();
            case "guardia_tony" -> ord > StoryStep.TALK_GUARDIA_TONY_QUEST.ordinal();
            case "churrumais" -> ord > StoryStep.FIND_CHURRUMAIS.ordinal();
            case "ziox" -> story.isZioxRescued() || ord > StoryStep.RESCUE_ZIOX_ISLA.ordinal();
            case "charlie_kirk_ally" -> ord > StoryStep.RECRUIT_CHARLIE_KIRK.ordinal();
            case "amlo_ally" -> ord > StoryStep.RECRUIT_AMLO_POST_CLAUDIA.ordinal();
            case "chapito", "pi_didi" -> ord > StoryStep.TALK_LOBBY_POST_CASA_BLANCA.ordinal();
            default -> true;
        };
    }

    public static boolean shouldRunStoryOrBlockMenu(
            ServerPlayerEntity clicker,
            Entity npc,
            String npcKey,
            String displayName
    ) {
        if (isPlayerInStoryBox(clicker)) {
            return true;
        }
        if (("pibble".equals(npcKey) && isStarterLupaPending())
                || ("ziox".equals(npcKey) && isZioxRescueTeleportPending())) {
            return true;
        }
        MinecraftServer server = clicker.getServer();
        StoryProgressionState story = server != null ? StoryProgressionState.get(server) : null;
        if (story != null) {
            StoryStep current = story.getCurrentStep();
            if (current.expectsNpcDialogue() && current.getExpectedNpcKey().equals(npcKey)) {
                tryHandleNpcDialogue(clicker, npc, npcKey, displayName);
                return true;
            }
            if (!isNpcIntroducedForMenu(story, npcKey)) {
                tryHandleNpcDialogue(clicker, npc, npcKey, displayName);
                return true;
            }
        }
        return false;
    }

    public static void playProgressiveNpcChatFromMenu(
            ServerPlayerEntity clicker,
            Entity npc,
            String npcKey
    ) {
        MinecraftServer server = clicker.getServer();
        StoryProgressionState story = server != null ? StoryProgressionState.get(server) : null;
        if (server == null || story == null) {
            return;
        }
        playContextualChat(server, story, clicker, npc, npcKey);
    }

    public static void cancelPendingTimers() {
        pendingStarterLupaTicks = -1;
        pendingZioxRescueTeleportTicks = -1;
        pendingPreZonaAntiLontotemsTicks = -1;
        pendingZioxOriginWorld = null;
        pendingZioxOriginChunkX = 0;
        pendingZioxOriginChunkZ = 0;
    }

    public static boolean triggerStepDialogueForAdmin(MinecraftServer server, ServerPlayerEntity admin) {
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null || admin == null) {
            return false;
        }
        StoryStep current = story.getCurrentStep();
        if (!current.expectsNpcDialogue()) {
            return false;
        }
        LivingEntity npc = StoryNpcManager.findNpcByKey(server, current.getExpectedNpcKey());
        if (npc == null || !npc.isAlive() || npc.getWorld() != admin.getServerWorld()
                || npc.squaredDistanceTo(admin) > 64.0D * 64.0D) {
            return false;
        }
        executeCurrentStepDialogue(server, story, current, npc, current.getExpectedNpcKey(), admin);
        return true;
    }

    public static boolean isStarterLupaPending() {
        return pendingStarterLupaTicks >= 0;
    }

    public static boolean isZioxRescueTeleportPending() {
        return pendingZioxRescueTeleportTicks >= 0;
    }

    public static boolean isPreZonaAntiLontotemsPending() {
        return pendingPreZonaAntiLontotemsTicks >= 0;
    }

    private static int computeDisplayTicks(StoryDialoguePayload.DialogueLine line) {
        return StoryDialoguePayload.effectiveDurationTicks(line.durationTicks());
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

    private static int computeDelayUntilPreZonaAntiLontotemLine(
            List<StoryDialoguePayload.DialogueLine> lines,
            int extraTicks
    ) {
        if (lines.isEmpty()) {
            return Math.max(0, extraTicks);
        }
        int targetIdx = -1;
        for (int i = 0; i < lines.size(); i++) {
            String text = lines.get(i).text();
            if (text != null) {
                String lower = text.toLowerCase(Locale.ROOT);
                if (lower.contains("3 lontotem") || lower.contains("3 lon totem")) {
                    targetIdx = i;
                    break;
                }
            }
        }
        if (targetIdx < 0) {
            targetIdx = Math.min(5, Math.max(0, lines.size() - 1));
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
        if (pendingPreZonaAntiLontotemsTicks >= 0) {
            pendingPreZonaAntiLontotemsTicks--;
            if (pendingPreZonaAntiLontotemsTicks <= 0) {
                pendingPreZonaAntiLontotemsTicks = -1;
                grantPreZonaAntiLontotems(server);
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
        if (pendingPreZonaAntiLontotemsTicks >= 0) {
            pendingPreZonaAntiLontotemsTicks = -1;
            grantPreZonaAntiLontotems(server);
        }
    }

    /** Procesa la interacción principal o secundaria de diálogo con un NPC de historia. */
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

        if (current.expectsNpcDialogue() && current.getExpectedNpcKey().equals(npcKey)) {
            if (current == StoryStep.RETURN_CHURRUMAIS_TONY
                    && !StoryNpcManager.isChurrumaisNearNpc(server, npc, 32.0D)) {
                clicker.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.NEUTRAL, 0.85F, 0.92F);
                clicker.sendMessage(
                        Text.literal("Todavía no traen a Churrumais aquí a Draftea. Búsquenlo en la aldea del mapa y tráiganlo cargado (Carry On) o caminando en equipo.")
                                .formatted(Formatting.YELLOW),
                        false
                );
                clicker.sendMessage(
                        Text.literal("Traigan a Churrumais al casino Draftea primero").formatted(Formatting.GOLD),
                        true
                );
                return true;
            }
            if (current == StoryStep.STOCK_URBAN_SUPPLIES && !(clicker.isCreative() && clicker.hasPermissionLevel(2))) {
                boolean hasBow = hasTeamInventoryItemNear(server, npc, ModItem.SCARLET_BOW);
                boolean hasBracelet = hasTeamAnyItemNear(
                        server,
                        npc,
                        ModItem.SCARLET_BRACELET,
                        ModItem.GOLDEN_SCARLET_BRACELET,
                        ModItem.HEAT_BRACELET,
                        ModItem.REFINED_SCARLET_BRACELET,
                        ModItem.SALARIO_IMPERIAL_BRACELET,
                        ModItem.ANORITA_BRACELET,
                        ModItem.ASTRALITA_CROMICA_BRACELET
                );
                if (!hasBow || !hasBracelet) {
                    clicker.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.NEUTRAL, 0.85F, 0.92F);
                    clicker.sendMessage(
                            Text.literal("Antes de caerle a las bases mazis, junten entre todos mínimo 1 Arco Corto Escarlata (3 Lingotes de Escarlata y 3 de cuerda) y 1 Brazalete de Escarlata (7 Lingotes de Escarlata y 1 Diamante). No se los quitan.")
                                    .formatted(Formatting.YELLOW),
                            false
                    );
                    clicker.sendMessage(Text.literal("Traigan Arco Corto Escarlata y 1 Brazalete de Escarlata").formatted(Formatting.GOLD), true);
                    return true;
                }
            }
            if (current == StoryStep.RECOVER_MAZI_DOSSIER
                    && !(clicker.isCreative() && clicker.hasPermissionLevel(2))
                    && !hasTeamInventoryItemNear(server, npc, ModItem.EXPEDIENTE_CIFRADO_MAZI)) {
                clicker.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.NEUTRAL, 0.85F, 0.92F);
                clicker.sendMessage(
                        Text.literal("Todavía nadie del grupo trae el Expediente Cifrado Mazi. Usen el Radar de Estructuras o salgan a buscar una Base Militar Mazi para sacarlo de los cofres o de algún capitán, o bajen a Hipler.")
                                .formatted(Formatting.YELLOW),
                        false
                );
                clicker.sendMessage(Text.literal("Ocupan un Expediente Cifrado Mazi en el equipo").formatted(Formatting.GOLD), true);
                return true;
            }
            if (current == StoryStep.TALK_TONY_KOTEX_INTEL && !(clicker.isCreative() && clicker.hasPermissionLevel(2))) {
                boolean hasKotexOrPass = isStageDefeated(server, DungeonStage.CASA_JOSE_TORRES)
                        || hasTeamAnyItemNear(server, npc, ModItem.TOALLA_KOTEX, ModItem.GTA6_FISICO)
                        || hasTeamJotwilsOrBetterNear(server, npc);
                if (!hasKotexOrPass) {
                    notifyMissingRequirement(
                            clicker,
                            "La Baliza Terry ya despejó la señal de la Mansión de Hielo y destrabó el mapa con Netanyahu, pero Guardia Tony necesita ver al menos 1 Toalla Kotex que soltó Jefri Penstein (Netanyahu pide 8 para el mapa). No se consume.",
                            "Traigan al menos 1 Toalla Kotex de Jefri para Guardia Tony"
                    );
                    return true;
                }
            }
            if (current == StoryStep.CHECK_JOTWILS_THERMAL_GEAR && !(clicker.isCreative() && clicker.hasPermissionLevel(2))) {
                boolean hasThermal = isStageDefeated(server, DungeonStage.CASA_JOSE_TORRES)
                        || hasTeamAnyItemNear(server, npc, ModItem.HEAT_DIAMOND, ModItem.HEAT_BRACELET)
                        || hasTeamJotwilsOrBetterNear(server, npc);
                if (!hasThermal) {
                    notifyMissingRequirement(
                            clicker,
                            "El frío de la Mansión de Hielo congela el equipo normal: forjen un Diamante Térmico, Brazalete de Calor o alguna pieza/arco Escarlata Jotwils (con la Plantilla Jotwils) y muéstrenselo a Valii Uwu. No se consume.",
                            "Forjen Diamante Térmico, Brazalete o equipo Escarlata Jotwils"
                    );
                    return true;
                }
            }
            if (current == StoryStep.FORGE_SQUAD_MIONLIR
                    && !(clicker.isCreative() && clicker.hasPermissionLevel(2))
                    && !hasTeamInventoryItemNear(server, npc, ModItem.MIONLIR)) {
                notifyMissingRequirement(
                        clicker,
                        "Todavía nadie trae el martillo Mionlir. Fórjenlo en la Mesa de Crafteo con 4 Bloques de Hierro, 1 Bloque de Esmeralda y 2 de Pizarra Profunda Rocosa. No se consume.",
                        "Forjen primero el martillo Mionlir para el equipo"
                );
                return true;
            }
            if (current == StoryStep.INTERCEPT_MAZI_COMMANDER
                    && !(clicker.isCreative() && clicker.hasPermissionLevel(2))
                    && !hasTeamInventoryItemNear(server, npc, ModItem.CREDENCIAL_DIPLOMATICA)) {
                notifyMissingRequirement(
                        clicker,
                        "Todavía falta la Credencial Diplomática Mazi en el grupo. Sáquenla tumbando a Hipler en una raid o saqueando bóvedas de Bases Militares Mazis.",
                        "Ocupan la Credencial Diplomática Mazi"
                );
                return true;
            }
            if (current == StoryStep.FORGE_REFINED_SCARLET_GEAR
                    && !(clicker.isCreative() && clicker.hasPermissionLevel(2))
                    && !isStageDefeated(server, DungeonStage.CASA_BLANCA)
                    && !hasTeamRefinedScarletOrBetterNear(server, npc)) {
                notifyMissingRequirement(
                        clicker,
                        "Las ráfagas de Trump y las torretas de La Casa Blanca perforan el equipo Jotwils: refinen Escarlata en Lingote, Arma o Armadura de Escarlata Refinado (o superior) y muéstrenselo a Ziox. No se consume.",
                        "Traigan lingote, arma o armadura de Escarlata Refinado"
                );
                return true;
            }
            if (current == StoryStep.PREPARE_COMBAT_RATIONS_ROQUE && !(clicker.isCreative() && clicker.hasPermissionLevel(2))) {
                boolean hasRations = hasTeamInfusedOrGoldenFoodNear(server, npc);
                boolean hasMedkitOrPermit = isStageDefeated(server, DungeonStage.CASA_BLANCA)
                        || hasTeamAnyItemNear(server, npc, ModItem.BOTIQUIN_TACTICO, ModItem.GUN_PERMIT);
                if (!hasRations || !hasMedkitOrPermit) {
                    notifyMissingRequirement(
                            clicker,
                            "Roque dice que nadie entra a La Casa Blanca con hambre: traigan entre el grupo comida infusionada con Marihuana (o comida dorada del mod) y un Botiquín del Fri Fayer. No se consumen.",
                            "Traigan comida infusionada/dorada + Botiquín del Fri Fayer"
                    );
                    return true;
                }
            }
            if (current == StoryStep.SMUGGLE_MADURO_CONTRABAND && !(clicker.isCreative() && clicker.hasPermissionLevel(2))) {
                boolean hasMaduroDeal = isStageDefeated(server, DungeonStage.PALACIO_NACIONAL)
                        || hasTeamAnyItemNear(server, npc, ModItem.SALARIADO_MINIMO, ModItem.PRESIDENTIAL_SNIPER_BOW)
                        || hasTeamSalarioImperialOrBetterNear(server, npc);
                if (!hasMaduroDeal) {
                    notifyMissingRequirement(
                            clicker,
                            "Bajen a las celdas bajo La Casa Blanca, negocien divisas con Nicolás Maduro para conseguir Salariado Mínimo o el Arco Táctico Presidencial y muéstrenselo a Charlie Kirk. No se consume.",
                            "Consigan Salariado Mínimo o Arco Presidencial con Maduro"
                    );
                    return true;
                }
            }
            if (current == StoryStep.FORGE_IMPERIAL_ARSENAL
                    && !(clicker.isCreative() && clicker.hasPermissionLevel(2))
                    && !isStageDefeated(server, DungeonStage.PALACIO_NACIONAL)
                    && !hasTeamSalarioImperialOrBetterNear(server, npc)) {
                notifyMissingRequirement(
                        clicker,
                        "Antes de marchar al Palacio Nacional, minen Jade Volcánico y forjen al menos 1 lingote, arma, arco o pieza de Salario Imperial para mostrárselo a Roque. No se consume.",
                        "Forjen equipo o lingote de Salario Imperial"
                );
                return true;
            }
            if (current == StoryStep.FORGE_ANORITA_ALLOY_VALII
                    && !(clicker.isCreative() && clicker.hasPermissionLevel(2))
                    && !isStageDefeated(server, DungeonStage.CISTERNA)
                    && !hasTeamAnyItemNear(server, npc, ModItem.RAW_ANORITA)
                    && !hasTeamAnoritaOrBetterNear(server, npc)) {
                notifyMissingRequirement(
                        clicker,
                        "Antes de bajar al abismo, minen Anorita en Bruto en capas profundas y muéstrenle una muestra a Valii Uwu. No se consume.",
                        "Muestren Anorita en Bruto a Valii Uwu"
                );
                return true;
            }
            if (current == StoryStep.STOCK_CISTERNA_UTILITIES_TONY && !(clicker.isCreative() && clicker.hasPermissionLevel(2))) {
                boolean hasHook = hasTeamInventoryItemNear(server, npc, ModItem.GANCHO_IMPULSO)
                        || hasTeamInventoryItemNear(server, npc, ModItem.ANORITA_TRIDENT);
                boolean hasSupply = hasTeamAnyItemNear(server, npc, ModItem.BOTIQUIN_TACTICO, ModItem.MOLOTOV_COCKTAIL);
                if (!isStageDefeated(server, DungeonStage.CISTERNA) && (!hasHook || !hasSupply)) {
                    notifyMissingRequirement(
                            clicker,
                            "La espiral de La Cisterna requiere movilidad: junten un Gancho de Impulso (premio muy raro en Máquinas Draftea) o un Tridente de Anorita, además de un Botiquín del Fri Fayer o Cóctel Molotov para Guardia Tony. No se consumen.",
                            "Traigan Gancho o Tridente de Anorita + Botiquín o Molotov"
                    );
                    return true;
                }
            }
            if (current == StoryStep.CHECK_CISTERNA_ARMOR_CHARLIE
                    && !(clicker.isCreative() && clicker.hasPermissionLevel(2))
                    && !isStageDefeated(server, DungeonStage.CISTERNA)
                    && !hasTeamCraftedAnoritaOrBetterNear(server, npc)) {
                notifyMissingRequirement(
                        clicker,
                        "Con lingotes crudos no aguantan la presión abisal: forjen al menos 1 arma, tridente, arco sónico, brazalete o pieza de armadura de Anorita (o Astralita Crómica) y muéstrenselo a Charlie Kirk. No se consume.",
                        "Forjen arma, tridente o armadura de Anorita"
                );
                return true;
            }
            if (current == StoryStep.PREPARE_ABYSSAL_EXPEDITION && !(clicker.isCreative() && clicker.hasPermissionLevel(2))) {
                boolean hasAnorita = hasTeamAnoritaOrBetterNear(server, npc);
                boolean hasUtility = hasTeamAnyItemNear(server, npc, ModItem.GANCHO_IMPULSO, ModItem.BOTIQUIN_TACTICO, ModItem.MOLOTOV_COCKTAIL);
                if (!isStageDefeated(server, DungeonStage.CISTERNA) && (!hasAnorita || !hasUtility)) {
                    notifyMissingRequirement(
                            clicker,
                            "Para bajar a La Cisterna ocupan traer entre el grupo mínimo un lingote o pieza de Anorita junto con un Botiquín del Fri Fayer, Cóctel Molotov o Gancho de Impulso. No se consumen.",
                            "Traigan Anorita + Botiquín, Molotov o Gancho"
                    );
                    return true;
                }
            }
            if (current == StoryStep.CHECK_SCARTY_AND_CROMICA_ROQUE && !(clicker.isCreative() && clicker.hasPermissionLevel(2))) {
                boolean hasWingsOrHook = hasTeamAnyItemNear(server, npc, ModItem.SCARTY, ModItem.GANCHO_IMPULSO);
                boolean hasCromica = hasTeamCromicaNear(server, npc);
                if (!isStageDefeated(server, DungeonStage.ANTI_LON_TERRY) && (!hasWingsOrHook || !hasCromica)) {
                    notifyMissingRequirement(
                            clicker,
                            "El puente hacia Anti Lon Terry cruza sobre el vacío del End: forjen lingote/equipo de Astralita Crómica y unas Alas Scarty (o Gancho de Impulso) para enseñárselos a Roque. No se consumen.",
                            "Traigan Astralita Crómica + Alas Scarty (o Gancho)"
                    );
                    return true;
                }
            }
            if (current == StoryStep.TALK_ZIOX_PRE_ZONA_ANTI
                    && !(clicker.isCreative() && clicker.hasPermissionLevel(2))
                    && !hasTeamInventoryItemNear(server, npc, ModItem.ASTRALITA_ANTI_BOW)) {
                clicker.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.NEUTRAL, 0.85F, 0.92F);
                clicker.sendMessage(
                        Text.literal("Para romper el Campo de Fuerza de Anti Lon Terry, primero hagan clic derecho con el Arco Abisal de Anorita sobre un Pararrayos a cielo abierto llevando 2 Lingotes de Astralita Crómica y 1 Fulgurita Eléctrica para forjar el Arco Crómico Rompebarreras. No se consume.")
                                .formatted(Formatting.LIGHT_PURPLE),
                        false
                );
                clicker.sendMessage(Text.literal("Forjen el Arco Crómico Rompebarreras en un Pararrayos").formatted(Formatting.AQUA), true);
                return true;
            }
            if (!checkGroupProximityOrNotify(server, clicker, npc, npcDisplayName)) {
                return true;
            }
            if (current == StoryStep.RECOVER_MAZI_DOSSIER) {
                consumeTeamInventoryItemNear(server, clicker, npc, ModItem.EXPEDIENTE_CIFRADO_MAZI, 1);
            } else if (current == StoryStep.INTERCEPT_MAZI_COMMANDER) {
                consumeTeamInventoryItemNear(server, clicker, npc, ModItem.CREDENCIAL_DIPLOMATICA, 1);
            }
            executeCurrentStepDialogue(server, story, current, npc, npcKey, clicker);
            return true;
        }

        if (story.hasNpcBeenTalkedTo(npcKey)) {
            if (("pibble".equals(npcKey) && isStarterLupaPending())
                    || ("ziox".equals(npcKey) && isZioxRescueTeleportPending())) {
                return true;
            }
            if (playContextualChat(server, story, clicker, npc, npcKey)) {
                return true;
            }
        }

        sendOutOfOrderBlock(server, clicker, npc, npcDisplayName, current);
        return true;
    }

    private static boolean playContextualChat(
            MinecraftServer server,
            StoryProgressionState story,
            ServerPlayerEntity clicker,
            Entity npc,
            String npcKey
    ) {
        StoryStep current = story.getCurrentStep();
        if ("guardia_tony".equals(npcKey) && current == StoryStep.FIND_CHURRUMAIS) {
            StoryNpcManager.ensurePlayerHasChurrumaisMap(server, clicker, npc.getBlockPos());
        }
        if ("guardia_tony".equals(npcKey) && story.isChurrumaisReturned()) {
            StoryNpcManager.ensurePlayerClaimedChurrumaisReward(clicker, story);
        }
        List<StoryDialoguePayload.DialogueLine> contextual = buildProgressiveChatForNpc(server, story, npc, npcKey, npc.getId());
        if (!contextual.isEmpty()) {
            clicker.getServerWorld().playSound(
                    null, npc.getX(), npc.getY(), npc.getZ(),
                    ModSounds.PIBBLE_TALK, SoundCategory.NEUTRAL, 0.65F, 1.0F
            );
            ServerPlayNetworking.send(clicker, new StoryDialoguePayload(contextual, true, true));
            NpcAmbientTipsManager.markDialogueBusy(clicker, Math.max(160, computeTotalDialogueTicks(contextual, 10)));
            return true;
        }
        return false;
    }

    public static boolean checkGroupProximityOrNotify(
            MinecraftServer server,
            ServerPlayerEntity clicker,
            Entity npc,
            String npcDisplayName
    ) {
        if (clicker.isCreative() && clicker.hasPermissionLevel(2)) {
            return true;
        }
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
                Text.literal("Para hablar con " + npcDisplayName + " tienen que estar reunidos todos Los MoMos (~" + (int) GROUP_PROXIMITY_RADIUS + "m). Faltan: ")
                        .formatted(Formatting.YELLOW)
                        .append(Text.literal(names.toString()).formatted(Formatting.GOLD)),
                false
        );
        clicker.sendMessage(
                Text.literal("Reúnanse todos Los MoMos, faltan: " + names).formatted(Formatting.YELLOW),
                true
        );
        for (ServerPlayerEntity absent : missing) {
            absent.sendMessage(
                    Text.literal("Historia: " + clicker.getName().getString() + " y el grupo te esperan con "
                                    + npcDisplayName + " (X " + npc.getBlockX() + ", Z " + npc.getBlockZ() + ").")
                            .formatted(Formatting.AQUA),
                    false
            );
            absent.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.MASTER, 0.65F, 1.15F);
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
            msgText = "Aún no toca platicar con " + clickedName + ". Primero júntense con "
                    + current.getTargetName() + " (" + current.getLocationHint() + "). Pícale a la J para ver qué sigue.";
            highlightExpectedNpcNear(server, clicker, current.getExpectedNpcKey());
        } else {
            msgText = "Aún no toca platicar con " + clickedName + ". Lo que sigue para el grupo es: "
                    + current.getShortTitle() + " en " + current.getLocationHint() + ". Pícale a la J para ver más.";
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
            String npcKey,
            @Nullable ServerPlayerEntity actor
    ) {
        if (step != StoryStep.RESCUE_ZIOX_ISLA
                && step != StoryStep.RECRUIT_CHARLIE_KIRK
                && step != StoryStep.RECRUIT_AMLO_POST_CLAUDIA
                && ("pibble".equals(npcKey)
                || "valii_uwu".equals(npcKey)
                || "roque".equals(npcKey)
                || "ziox".equals(npcKey)
                || "charlie_kirk_ally".equals(npcKey)
                || "amlo_ally".equals(npcKey))) {
            StoryNpcManager.bringIdleRecruitedAlliesToLobby(server);
        }
        List<StoryDialoguePayload.DialogueLine> lines = buildLinesForStep(server, step, npc, story);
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
        applySideEffectsAfterStep(server, story, step, npc, lines, actor);
        StoryProgressionState.broadcastToAll(server);

        if (npc.getWorld() instanceof ServerWorld sw) {
            sw.playSound(null, npc.getX(), npc.getY(), npc.getZ(),
                    ModSounds.PIBBLE_TALK, SoundCategory.NEUTRAL, 0.75F, 1.0F);
        }

        StoryDialoguePayload payload = new StoryDialoguePayload(lines, true, false);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, payload);
        }
        markAllPlayersInStoryBox(server, computeTotalDialogueTicks(lines, 0));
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

    private static boolean hasTeamInventoryItemNear(MinecraftServer server, Entity npc, Item item) {
        double maxSq = (GROUP_PROXIMITY_RADIUS + 8.0D) * (GROUP_PROXIMITY_RADIUS + 8.0D);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (p.isSpectator() || !p.isAlive() || p.getWorld() != npc.getWorld()) {
                continue;
            }
            if (p.squaredDistanceTo(npc) <= maxSq && hasInventoryItem(p, item)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isStageDefeated(MinecraftServer server, DungeonStage stage) {
        DungeonProgressionState dp = DungeonProgressionState.get(server);
        return dp != null && dp.isDungeonCompleted(stage);
    }

    private static void notifyMissingRequirement(ServerPlayerEntity clicker, String chatMsg, String overlayMsg) {
        clicker.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.NEUTRAL, 0.85F, 0.92F);
        clicker.sendMessage(Text.literal(chatMsg).formatted(Formatting.YELLOW), false);
        clicker.sendMessage(Text.literal(overlayMsg).formatted(Formatting.GOLD), true);
    }

    private static boolean hasTeamJotwilsOrBetterNear(MinecraftServer server, Entity npc) {
        return hasTeamAnyItemNear(server, npc,
                ModItem.JOTWILS_ACOUSTIC_BOW,
                ModItem.JOTWILS_SCARLET_SWORD,
                ModItem.JOTWILS_SCARLET_PICKAXE,
                ModItem.JOTWILS_SCARLET_AXE,
                ModItem.JOTWILS_SCARLET_SHOVEL,
                ModItem.JOTWILS_SCARLET_HOE,
                ModItem.JOTWILS_SCARLET_HELMET,
                ModItem.JOTWILS_SCARLET_CHESTPLATE,
                ModItem.JOTWILS_SCARLET_LEGGINGS,
                ModItem.JOTWILS_SCARLET_BOOTS)
                || hasTeamRefinedScarletOrBetterNear(server, npc);
    }

    private static boolean hasTeamRefinedScarletOrBetterNear(MinecraftServer server, Entity npc) {
        return hasTeamAnyItemNear(server, npc,
                ModItem.REFINED_SCARLET_INGOT,
                ModBlocks.REFINED_SCARLET_BLOCK.asItem(),
                ModItem.PRESIDENTIAL_SNIPER_BOW,
                ModItem.REFINED_SCARLET_SWORD,
                ModItem.REFINED_SCARLET_PICKAXE,
                ModItem.REFINED_SCARLET_AXE,
                ModItem.REFINED_SCARLET_SHOVEL,
                ModItem.REFINED_SCARLET_HOE,
                ModItem.REFINED_SCARLET_HELMET,
                ModItem.REFINED_SCARLET_CHESTPLATE,
                ModItem.REFINED_SCARLET_LEGGINGS,
                ModItem.REFINED_SCARLET_BOOTS,
                ModItem.REFINED_SCARLET_BRACELET)
                || hasTeamSalarioImperialOrBetterNear(server, npc);
    }

    private static boolean hasTeamSalarioImperialOrBetterNear(MinecraftServer server, Entity npc) {
        return hasTeamAnyItemNear(server, npc,
                ModItem.SALARIO_IMPERIAL_INGOT,
                ModBlocks.SALARIO_IMPERIAL_BLOCK.asItem(),
                ModItem.SALARIO_IMPERIAL_SWORD,
                ModItem.SALARIO_IMPERIAL_PICKAXE,
                ModItem.SALARIO_IMPERIAL_AXE,
                ModItem.SALARIO_IMPERIAL_SHOVEL,
                ModItem.SALARIO_IMPERIAL_HOE,
                ModItem.SALARIO_IMPERIAL_BOW,
                ModItem.SALARIO_IMPERIAL_HELMET,
                ModItem.SALARIO_IMPERIAL_CHESTPLATE,
                ModItem.SALARIO_IMPERIAL_LEGGINGS,
                ModItem.SALARIO_IMPERIAL_BOOTS,
                ModItem.SALARIO_IMPERIAL_BRACELET)
                || hasTeamAnoritaOrBetterNear(server, npc);
    }

    private static boolean hasTeamAnoritaOrBetterNear(MinecraftServer server, Entity npc) {
        return hasTeamAnyItemNear(server, npc,
                ModItem.ANORITA_INGOT,
                ModBlocks.ANORITA_BLOCK.asItem())
                || hasTeamCraftedAnoritaOrBetterNear(server, npc);
    }

    private static boolean hasTeamCraftedAnoritaOrBetterNear(MinecraftServer server, Entity npc) {
        return hasTeamAnyItemNear(server, npc,
                ModItem.ANORITA_SWORD,
                ModItem.ANORITA_PICKAXE,
                ModItem.ANORITA_AXE,
                ModItem.ANORITA_SHOVEL,
                ModItem.ANORITA_HOE,
                ModItem.ANORITA_TRIDENT,
                ModItem.ANORITA_SONIC_BOW,
                ModItem.ANORITA_HELMET,
                ModItem.ANORITA_CHESTPLATE,
                ModItem.ANORITA_LEGGINGS,
                ModItem.ANORITA_BOOTS,
                ModItem.ANORITA_BRACELET)
                || hasTeamCromicaNear(server, npc);
    }

    private static boolean hasTeamCromicaNear(MinecraftServer server, Entity npc) {
        return hasTeamAnyItemNear(server, npc,
                ModItem.ASTRALITA_CROMICA_INGOT,
                ModBlocks.ASTRALITA_CROMICA_BLOCK.asItem(),
                ModItem.ASTRALITA_CROMICA_SWORD,
                ModItem.ASTRALITA_CROMICA_PICKAXE,
                ModItem.ASTRALITA_CROMICA_AXE,
                ModItem.ASTRALITA_CROMICA_SHOVEL,
                ModItem.ASTRALITA_CROMICA_HOE,
                ModItem.ASTRALITA_CROMICA_HELMET,
                ModItem.ASTRALITA_CROMICA_CHESTPLATE,
                ModItem.ASTRALITA_CROMICA_LEGGINGS,
                ModItem.ASTRALITA_CROMICA_BOOTS,
                ModItem.ASTRALITA_CROMICA_BRACELET,
                ModItem.ASTRALITA_ANTI_BOW);
    }

    private static boolean hasTeamInfusedOrGoldenFoodNear(MinecraftServer server, Entity npc) {
        double maxSq = (GROUP_PROXIMITY_RADIUS + 8.0D) * (GROUP_PROXIMITY_RADIUS + 8.0D);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (p.isSpectator() || !p.isAlive() || p.getWorld() != npc.getWorld() || p.squaredDistanceTo(npc) > maxSq) {
                continue;
            }
            for (int i = 0; i < p.getInventory().size(); i++) {
                ItemStack st = p.getInventory().getStack(i);
                if (st.isEmpty()) {
                    continue;
                }
                if (MarijuanaFoodHelper.isMarijuanaInfused(st)
                        || st.isOf(ModItem.GOLDEN_HAMBURGUESA)
                        || st.isOf(ModItem.GOLDEN_MANGO)
                        || st.isOf(ModItem.GOLDEN_CHOCOLATE_DEL_BIENESTAR)
                        || st.isOf(ModItem.GOLDEN_COCA_COLA_3L)
                        || st.isOf(ModItem.GOLDEN_KILO_DE_TORTILLAS)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasTeamAnyItemNear(MinecraftServer server, Entity npc, Item... items) {
        for (Item item : items) {
            if (hasTeamInventoryItemNear(server, npc, item)) {
                return true;
            }
        }
        return false;
    }

    private static int countTeamInventoryItemNear(MinecraftServer server, Entity npc, Item item) {
        int total = 0;
        double maxSq = (GROUP_PROXIMITY_RADIUS + 8.0D) * (GROUP_PROXIMITY_RADIUS + 8.0D);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (p.isSpectator() || !p.isAlive() || p.getWorld() != npc.getWorld()) {
                continue;
            }
            if (p.squaredDistanceTo(npc) <= maxSq) {
                for (int i = 0; i < p.getInventory().size(); i++) {
                    ItemStack st = p.getInventory().getStack(i);
                    if (!st.isEmpty() && st.isOf(item)) {
                        total += st.getCount();
                    }
                }
            }
        }
        return total;
    }

    private static void consumeTeamInventoryItemNear(
            MinecraftServer server,
            ServerPlayerEntity preferred,
            Entity npc,
            Item item,
            int count
    ) {
        int rem = consumeInventoryItem(preferred, item, count);
        if (rem <= 0) {
            return;
        }
        double maxSq = (GROUP_PROXIMITY_RADIUS + 8.0D) * (GROUP_PROXIMITY_RADIUS + 8.0D);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (rem <= 0) break;
            if (p == preferred || p.isSpectator() || !p.isAlive() || p.getWorld() != npc.getWorld()) {
                continue;
            }
            if (p.squaredDistanceTo(npc) <= maxSq) {
                rem = consumeInventoryItem(p, item, rem);
            }
        }
    }

    private static boolean hasInventoryItem(ServerPlayerEntity player, Item item) {
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (!st.isEmpty() && st.isOf(item)) {
                return true;
            }
        }
        return false;
    }

    private static int consumeInventoryItem(ServerPlayerEntity player, Item item, int count) {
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
        if (rem < count) {
            player.getInventory().markDirty();
            player.currentScreenHandler.sendContentUpdates();
        }
        return rem;
    }

    private static void applySideEffectsAfterStep(
            MinecraftServer server,
            StoryProgressionState story,
            StoryStep step,
            Entity npc,
            List<StoryDialoguePayload.DialogueLine> lines,
            @Nullable ServerPlayerEntity actor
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
            case STOCK_URBAN_SUPPLIES -> {
                DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.ISLA_PENSTEIN);
                if (actor != null && !actor.isSpectator()) {
                    giveOrDrop(actor, new ItemStack(ModItem.RADAR_ESTRUCTURAS, 1));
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
            case TALK_ZIOX_LOBBY_ARRIVAL, TALK_VALII_NETHER_HEAT ->
                    DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.CASA_JOSE_TORRES);
            case TALK_TONY_KOTEX_INTEL -> {
                NetanyahuDungeonMapState mapState = NetanyahuDungeonMapState.get(server);
                if (mapState != null) {
                    mapState.unlockStage(DungeonStage.CASA_JOSE_TORRES);
                }
                DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.CASA_JOSE_TORRES);
                giveSquadSupply(server, new ItemStack(ModItem.CAFE_ANDATTI, 2), new ItemStack(ModItem.TONY_COIN, 8));
            }
            case CHECK_JOTWILS_THERMAL_GEAR -> {
                DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.CASA_JOSE_TORRES);
                giveSquadSupply(server, new ItemStack(ModItem.GOLDEN_MANGO, 2));
            }
            case FORGE_SQUAD_MIONLIR, TALK_ZIOX_POST_JOSE ->
                    DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.CASA_JOSE_TORRES);
            case TALK_TONY_WHITE_HOUSE_TIPS -> {
                DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.CASA_BLANCA);
                giveSquadSupply(server, new ItemStack(ModItem.MARIJUANA, 20));
            }
            case INTERCEPT_MAZI_COMMANDER ->
                    DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.CASA_BLANCA);
            case FORGE_REFINED_SCARLET_GEAR -> {
                DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.CASA_BLANCA);
                giveSquadSupply(server, new ItemStack(ModItem.BOTIQUIN_TACTICO, 2));
            }
            case PREPARE_COMBAT_RATIONS_ROQUE ->
                    DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.CASA_BLANCA);
            case RECRUIT_CHARLIE_KIRK ->
                    story.unlockCharlie(npc.getUuid());
            case TALK_LOBBY_POST_CASA_BLANCA ->
                    DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.PALACIO_NACIONAL);
            case SMUGGLE_MADURO_CONTRABAND -> {
                DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.PALACIO_NACIONAL);
                giveSquadSupply(server, new ItemStack(ModItem.GOLDEN_HAMBURGUESA, 2), new ItemStack(ModItem.TONY_COIN, 8));
            }
            case FORGE_IMPERIAL_ARSENAL ->
                    DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.PALACIO_NACIONAL);
            case TALK_TONY_PALACIO_BRIEFING -> {
                DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.PALACIO_NACIONAL);
                giveSquadSupply(server, new ItemStack(ModItem.TACO_CARNE_ASADA, 3));
            }
            case RECRUIT_AMLO_POST_CLAUDIA ->
                    story.unlockAmlo(npc.getUuid());
            case TALK_ROQUE_MOTO_REUNION, TALK_ZIOX_CISTERNA_TRAIL, FORGE_ANORITA_ALLOY_VALII, CHECK_CISTERNA_ARMOR_CHARLIE ->
                    DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.CISTERNA);
            case STOCK_CISTERNA_UTILITIES_TONY -> {
                DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.CISTERNA);
                giveSquadSupply(server, new ItemStack(ModItem.MOLOTOV_COCKTAIL, 4));
            }
            case PREPARE_ABYSSAL_EXPEDITION -> {
                DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.CISTERNA);
                giveSquadSupply(server, new ItemStack(ModItem.GOLDEN_CHOCOLATE_DEL_BIENESTAR, 1));
            }
            case TALK_PIBBLE_POST_DEBANI ->
                    grantBreachStabilizerKitToSquad(server, story, actor);
            case TALK_ZIOX_ASTRAL_FORGE ->
                    DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.ANTI_LON_TERRY);
            case TALK_ZIOX_PRE_ZONA_ANTI -> {
                DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.ANTI_LON_TERRY);
                pendingPreZonaAntiLontotemsTicks = computeDelayUntilPreZonaAntiLontotemLine(lines, 15);
            }
            case CHECK_SCARTY_AND_CROMICA_ROQUE -> {
                DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.ANTI_LON_TERRY);
                giveSquadSupply(server, new ItemStack(ModItem.COCA_COLA_3L, 2));
            }
            case TALK_PIBBLE_EPILOGUE -> {
                if (server.getOverworld() != null) {
                    for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                        p.playSoundToPlayer(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.MASTER, 0.95F, 1.05F);
                        giveOrDrop(p, new ItemStack(ModItem.TONY_COIN, 32));
                        giveOrDrop(p, new ItemStack(ModItem.GOLDEN_HAMBURGUESA, 4));
                    }
                }
            }
            default -> {
            }
        }
    }

    private static void giveSquadSupply(MinecraftServer server, ItemStack... stacks) {
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (p.isSpectator() || !p.isAlive()) {
                continue;
            }
            for (ItemStack template : stacks) {
                if (!template.isEmpty()) {
                    giveOrDrop(p, template.copy());
                }
            }
            p.playSoundToPlayer(SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.75F, 1.15F);
        }
    }

    private static void grantPreZonaAntiLontotems(MinecraftServer server) {
        if (server == null) {
            return;
        }
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (p.isSpectator() || !p.isAlive()) {
                continue;
            }
            for (int i = 0; i < 3; i++) {
                giveOrDrop(p, new ItemStack(ModItem.LONTOTEM));
            }
            p.getInventory().markDirty();
            p.currentScreenHandler.sendContentUpdates();
            p.playSoundToPlayer(SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.85F, 1.15F);
            p.sendMessage(
                    Text.literal("AMLO te dio 3 Lontotems de parte del cartel de jaki.")
                            .formatted(Formatting.GOLD),
                    false
            );
        }
    }

    private static void grantBreachStabilizerKitToSquad(
            MinecraftServer server,
            StoryProgressionState story,
            @Nullable ServerPlayerEntity actor
    ) {
        if (story.isBreachKitGranted()) {
            return;
        }
        story.markBreachKitGranted();
        List<ServerPlayerEntity> online = server.getPlayerManager().getPlayerList().stream()
                .filter(p -> !p.isSpectator() && p.isAlive())
                .toList();
        if (online.isEmpty()) {
            return;
        }
        // Repartir 4 bloques de Brecha Glitch en el equipo + botiquines tácticos para los ~4 jugadores
        ServerPlayerEntity leader = (actor != null && !actor.isSpectator()) ? actor : online.get(0);
        giveOrDrop(leader, new ItemStack(ModBlocks.BRECHA_GLITCH.asItem(), 4));
        for (ServerPlayerEntity p : online) {
            giveOrDrop(p, new ItemStack(ModItem.BOTIQUIN_TACTICO, 2));
            p.playSoundToPlayer(SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.85F, 1.1F);
            p.sendMessage(
                    Text.literal("Acto IV: Pibble y Ziox le pasaron 4 Bloques de Brecha Glitch al grupo y 2 Botiquines del Fri Fayer a cada uno.")
                            .formatted(Formatting.LIGHT_PURPLE),
                    false
            );
        }
    }

    private static void giveOrDrop(ServerPlayerEntity player, ItemStack stack) {
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
    }

    private static int computeTotalDialogueTicksForStored(List<StoryDialogueRegistry.StoredLine> stored, int extraTicks) {
        int total = 0;
        for (StoryDialogueRegistry.StoredLine line : stored) {
            int dur = StoryDialoguePayload.computeReadTicks(line.text());
            total += StoryDialoguePayload.effectiveDurationTicks(dur);
        }
        return total + extraTicks;
    }

    private static int resolveCastId(
            @Nullable MinecraftServer server,
            @Nullable Entity anchorNpc,
            String castKey,
            int fallbackId,
            Map<String, Integer> sceneCastIds,
            int[] nextSlot,
            int holdTicks
    ) {
        if (server == null || anchorNpc == null || castKey == null || castKey.isEmpty()) {
            return fallbackId;
        }
        Integer cached = sceneCastIds.get(castKey);
        if (cached != null) {
            return cached;
        }
        int slotIndex = nextSlot[0]++;
        LivingEntity present = StoryNpcManager.ensureNpcPresentAtScene(server, anchorNpc, castKey, slotIndex, holdTicks);
        int resolved = (present != null && present.isAlive()) ? present.getId() : fallbackId;
        sceneCastIds.put(castKey, resolved);
        return resolved;
    }

    public static List<StoryDialoguePayload.DialogueLine> resolveLatestUnlockedLines(
            StoryProgressionState story,
            String npcKey,
            int entityId
    ) {
        return buildProgressiveChatForNpc(null, story, null, npcKey, entityId);
    }

    /** Conversaciones dinámicas entre misiones según el acto actual de la historia. */
    public static List<StoryDialoguePayload.DialogueLine> buildProgressiveChatForNpc(
            @Nullable MinecraftServer server,
            StoryProgressionState story,
            String npcKey,
            int npcId
    ) {
        return buildProgressiveChatForNpc(server, story, null, npcKey, npcId);
    }

    public static List<StoryDialoguePayload.DialogueLine> buildProgressiveChatForNpc(
            @Nullable MinecraftServer server,
            StoryProgressionState story,
            @Nullable Entity anchorNpc,
            String npcKey,
            int npcId
    ) {
        String entryId = resolveProgressiveChatEntryId(story, npcKey);
        if (entryId == null) {
            return List.of();
        }
        List<StoryDialogueRegistry.StoredLine> stored = StoryDialogueRegistry.getLines(entryId);
        int holdTicks = computeTotalDialogueTicksForStored(stored, 40);
        if (anchorNpc != null && anchorNpc.getWorld() instanceof ServerWorld sw) {
            StoryNpcManager.markSceneHold(anchorNpc.getUuid(), sw, holdTicks);
        }
        Map<String, Integer> sceneCastIds = new HashMap<>();
        int[] nextSlot = {0};
        List<StoryDialoguePayload.DialogueLine> list = new ArrayList<>(stored.size());
        for (StoryDialogueRegistry.StoredLine line : stored) {
            int speakerEntityId = npcId;
            if (server != null) {
                String castKey = StoryDialogueRegistry.resolveSpeakerKey(line.speaker());
                if (!castKey.isEmpty() && !castKey.equals(npcKey)) {
                    if (anchorNpc != null) {
                        speakerEntityId = resolveCastId(server, anchorNpc, castKey, npcId, sceneCastIds, nextSlot, holdTicks);
                    } else {
                        LivingEntity other = StoryNpcManager.findNpcByKey(server, castKey);
                        if (other != null && other.isAlive()) {
                            speakerEntityId = other.getId();
                        }
                    }
                }
            }
            addLine(list, line.speaker(), speakerEntityId, line.text());
        }
        return list;
    }

    @Nullable
    private static String resolveProgressiveChatEntryId(StoryProgressionState story, String npcKey) {
        if (story == null || npcKey == null) {
            return null;
        }
        int ord = story.getCurrentStep().ordinal();
        return switch (npcKey) {
            case "pibble" -> {
                if (ord <= StoryStep.RECOVER_MAZI_DOSSIER.ordinal()) yield "chat:pibble_1";
                if (ord <= StoryStep.TALK_ZIOX_POST_JOSE.ordinal()) yield "chat:pibble_2";
                if (ord <= StoryStep.TALK_LOBBY_POST_CASA_BLANCA.ordinal()) yield "chat:pibble_3";
                if (ord <= StoryStep.TALK_ROQUE_MOTO_REUNION.ordinal()) yield "chat:pibble_4";
                if (ord <= StoryStep.ZONA_ANTI_FINALE.ordinal()) yield "chat:pibble_5";
                yield "chat:pibble_6";
            }
            case "valii_uwu" -> {
                if (ord <= StoryStep.DEFEAT_JEFRI_PENSTEIN.ordinal()) yield "chat:valii_1";
                if (ord <= StoryStep.DEFEAT_CHARLIE_KIRK.ordinal()) yield "chat:valii_2";
                if (ord <= StoryStep.DEFEAT_DEBANI.ordinal()) yield "chat:valii_3";
                yield "chat:valii_4";
            }
            case "roque" -> {
                if (story.hasObjectOrCompletedMoto()) yield "chat:roque_moto";
                if (ord <= StoryStep.DEFEAT_JEFRI_PENSTEIN.ordinal()) yield "chat:roque_1";
                yield "chat:roque_2";
            }
            case "guardia_tony" -> {
                if (!story.isChurrumaisReturned()) yield "chat:guardia_tony_1";
                if (ord <= StoryStep.DEFEAT_JEFRI_PENSTEIN.ordinal()) yield "chat:guardia_tony_2";
                yield "chat:guardia_tony_3";
            }
            case "churrumais" -> story.isChurrumaisReturned() ? "chat:churrumais_2" : "chat:churrumais_1";
            case "ziox" -> {
                if (ord <= StoryStep.DEFEAT_JOSE_TORRES.ordinal()) yield "chat:ziox_1";
                if (ord <= StoryStep.RECRUIT_CHARLIE_KIRK.ordinal()) yield "chat:ziox_2";
                if (ord <= StoryStep.RECRUIT_AMLO_POST_CLAUDIA.ordinal()) yield "chat:ziox_3";
                if (ord <= StoryStep.SEAL_GLITCH_BREACHES.ordinal()) yield "chat:ziox_4";
                yield "chat:ziox_5";
            }
            case "charlie_kirk_ally" ->
                    ord <= StoryStep.RECRUIT_AMLO_POST_CLAUDIA.ordinal() ? "chat:charlie_1" : "chat:charlie_2";
            case "amlo_ally" ->
                    ord <= StoryStep.DEFEAT_DEBANI.ordinal() ? "chat:amlo_1" : "chat:amlo_2";
            default -> null;
        };
    }

    private static List<StoryDialoguePayload.DialogueLine> buildLinesForStep(
            @Nullable MinecraftServer server,
            StoryStep step,
            Entity npc,
            StoryProgressionState story
    ) {
        int npcId = npc.getId();
        String expectedKey = step.getExpectedNpcKey();
        List<StoryDialogueRegistry.StoredLine> stored = StoryDialogueRegistry.getLines("step:" + step.getId());
        int holdTicks = computeTotalDialogueTicksForStored(stored, 40);
        if (npc.getWorld() instanceof ServerWorld sw) {
            StoryNpcManager.markSceneHold(npc.getUuid(), sw, holdTicks);
        }
        Map<String, Integer> sceneCastIds = new HashMap<>();
        int[] nextSlot = {0};
        List<StoryDialoguePayload.DialogueLine> list = new ArrayList<>(stored.size());
        for (StoryDialogueRegistry.StoredLine line : stored) {
            String castKey = StoryDialogueRegistry.resolveSpeakerKey(line.speaker());
            int speakerId = (!castKey.isEmpty() && !castKey.equals(expectedKey))
                    ? resolveCastId(server, npc, castKey, npcId, sceneCastIds, nextSlot, holdTicks)
                    : npcId;
            addLine(list, line.speaker(), speakerId, line.text());
        }
        return list;
    }

    /** Escena dramática en la explanada de Zona Anti antes del sacrificio de Ziox. */
    public static int playZonaAntiIntroScene(
            MinecraftServer server,
            int zioxEntityId,
            int antiBossEntityId
    ) {
        List<StoryDialogueRegistry.StoredLine> stored = StoryDialogueRegistry.getLines("scene:zona_anti_intro");
        List<StoryDialoguePayload.DialogueLine> lines = new ArrayList<>(stored.size());
        for (StoryDialogueRegistry.StoredLine line : stored) {
            String castKey = StoryDialogueRegistry.resolveSpeakerKey(line.speaker());
            int id;
            if ("anti_boss".equals(castKey)) {
                id = antiBossEntityId;
            } else if ("ziox".equals(castKey)) {
                id = zioxEntityId;
            } else {
                LivingEntity actor = StoryNpcManager.findNpcByKey(server, castKey);
                id = actor != null ? actor.getId() : zioxEntityId;
            }
            addLine(lines, line.speaker(), id, line.text());
        }

        int totalTicks = 0;
        for (StoryDialoguePayload.DialogueLine l : lines) {
            totalTicks += computeDisplayTicks(l);
        }

        StoryDialoguePayload payload = new StoryDialoguePayload(lines, true, false);
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, payload);
        }
        NpcAmbientTipsManager.markDialogueBusyForAll(server, totalTicks + 60);
        return totalTicks;
    }

    public static void broadcastLineGroup(MinecraftServer server, String speakerName, int speakerEntityId, String text, boolean focusCamera) {
        if (server == null) {
            return;
        }
        int dur = StoryDialoguePayload.computeReadTicks(text);
        StoryDialoguePayload payload = new StoryDialoguePayload(
                List.of(new StoryDialoguePayload.DialogueLine(speakerName, text, speakerEntityId, dur)),
                focusCamera,
                false
        );
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, payload);
        }
        NpcAmbientTipsManager.markDialogueBusyForAll(server, dur + 40);
    }

    public static void broadcastArenaDialogue(ServerWorld world, Entity speaker, String speakerName, String text, double radius) {
        if (world == null || speaker == null || text == null || text.isEmpty()) {
            return;
        }
        int dur = StoryDialoguePayload.computeReadTicks(text);
        StoryDialoguePayload payload = new StoryDialoguePayload(
                List.of(new StoryDialoguePayload.DialogueLine(speakerName, text, speaker.getId(), dur)),
                false,
                true
        );
        double maxSq = radius * radius;
        for (ServerPlayerEntity p : world.getPlayers(pl -> pl.squaredDistanceTo(speaker) <= maxSq)) {
            ServerPlayNetworking.send(p, payload);
            NpcAmbientTipsManager.markDialogueBusy(p, dur + 40);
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
        int totalTicks = computeTotalDialogueTicks(dialogueLines, 0);
        markAllPlayersInStoryBox(server, totalTicks);
        NpcAmbientTipsManager.markDialogueBusyForAll(server, Math.max(200, totalTicks + 40));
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
        NpcAmbientTipsManager.markDialogueBusy(player, Math.max(160, computeTotalDialogueTicks(dialogueLines, 40)));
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
                    Text.literal("Pibble te dio una Lupa. Mantén clic derecho sobre bloques, ítems o mobs para guardarlos en tu Enciclopedia con la tecla G.")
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
                if (isConfiscatableTop1Relic(st)) {
                    String key = Top1SpecialItemHelper.getSpecialObjectKey(st);
                    story.recordSpecialObject(key);
                    p.getInventory().setStack(i, ItemStack.EMPTY);
                    modified = true;
                }
            }
            EnderChestInventory ender = p.getEnderChestInventory();
            for (int i = 0; i < ender.size(); i++) {
                ItemStack st = ender.getStack(i);
                if (isConfiscatableTop1Relic(st)) {
                    String key = Top1SpecialItemHelper.getSpecialObjectKey(st);
                    story.recordSpecialObject(key);
                    ender.setStack(i, ItemStack.EMPTY);
                    modified = true;
                }
            }
        }
        if (modified || !story.isObjectsTakenByAnti()) {
            story.setObjectsTakenByAnti(true);
            StoryProgressionState.broadcastToAll(server);
        }
    }

    private static boolean isConfiscatableTop1Relic(ItemStack st) {
        return st.isOf(ModItem.MILOFANS)
                || st.isOf(ModItem.GTA6_FISICO)
                || st.isOf(ModItem.PORMHUB)
                || st.isOf(ModItem.MOTO_DE_ROQUE)
                || st.isOf(ModItem.SIXSEVEN);
    }
}
