package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModSounds;
import pruebano1.modid.entity.ChapitoEntity;
import pruebano1.modid.entity.ChurrumaisEntity;
import pruebano1.modid.entity.NpcCompanionMotor;
import pruebano1.modid.entity.RoqueEntity;
import pruebano1.modid.entity.TonyFase3Entity;
import pruebano1.modid.entity.WhiteHousePrisonerEntity;
import pruebano1.modid.entity.ZioxEntity;
import pruebano1.modid.network.StoryNpcActionPayload;
import pruebano1.modid.network.StoryNpcMenuPayload;
import pruebano1.modid.world.StoryProgressionState.StoryStep;

import java.util.List;
import java.util.Set;

/** Gestiona el menú lateral izquierdo y acciones de NPCs de historia y misiones. */
public final class StoryNpcMenuManager {

    private StoryNpcMenuManager() {
    }

    public static void openMenuFor(ServerPlayerEntity player, LivingEntity npc, String npcKey) {
        if (player == null || npc == null || player.isSpectator() || !npc.isAlive()) {
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null || StoryDialogueManager.isPlayerInStoryBox(player)) {
            return;
        }

        String resolvedKey = resolveNpcKey(npc, npcKey);
        if (("chapito".equals(resolvedKey) || "pi_didi".equals(resolvedKey))
                && !WhiteHousePrisonManager.arePrisonerInteractionsUnlocked(server)) {
            return;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        long aidCooldownSec = AllyProgressionManager.getAidCooldownSecondsRemaining(server, player.getUuid(), resolvedKey);
        NpcCompanionMotor motor = resolveMotor(npc);

        int mode = NpcCompanionMotor.MODE_HOME_DEFAULT;
        boolean followingViewer = false;
        String followedName = "";
        if (motor != null && motor.isActiveOverride()) {
            mode = motor.getMode();
            followingViewer = motor.isFollowing(player);
            followedName = motor.getFollowedName();
        } else if (npc instanceof ChurrumaisEntity dog && dog.getMode() == ChurrumaisEntity.MODE_ESCORT_FOLLOW) {
            mode = NpcCompanionMotor.MODE_FOLLOW;
            followingViewer = player.getUuid().equals(dog.getFollowedUuid());
        }

        String displayName;
        String subtitle;
        int borderColorArgb;
        boolean canReturnLobby = !"churrumais".equals(resolvedKey) || (story != null && story.isChurrumaisReturned());
        boolean showQuestButton = false;
        String questButtonLabel = "";
        boolean questCompleted = false;
        String aidButtonLabel;

        switch (resolvedKey) {
            case "roque" -> {
                displayName = "Roque";
                borderColorArgb = 0xFFFFA54F;
                boolean postIntro = story != null && story.getCurrentStep().ordinal() > StoryStep.TALK_ROQUE_INTRO.ordinal();
                int kits = story != null ? story.getRoqueKitsDelivered() : 0;
                questCompleted = story != null && story.isRoqueQuestCompleted();
                boolean accepted = story != null && story.isRoqueQuestAccepted();
                subtitle = questCompleted
                        ? "Tuneo +5% activo"
                        : (accepted ? "Kits " + kits + "/2" : "Mecánico de Los MoMos");
                showQuestButton = postIntro;
                if (!accepted) {
                    questButtonLabel = "🔧 Misión: Kits de Tuneo";
                } else if (questCompleted) {
                    questButtonLabel = "✅ Kits Completados (+5%)";
                } else {
                    questButtonLabel = "🔧 Entregar Kits (" + kits + "/2)";
                }
                aidButtonLabel = "⚡ Chicle y Refacción";
            }
            case "guardia_tony" -> {
                displayName = "Guardia Tony";
                borderColorArgb = 0xFF63D2FF;
                questCompleted = story != null && story.isChurrumaisReturned();
                subtitle = questCompleted ? "Churrumais en casa" : "Casino Draftea";
                showQuestButton = story != null && story.getCurrentStep().ordinal() >= StoryStep.FIND_CHURRUMAIS.ordinal();
                questButtonLabel = questCompleted
                        ? "✅ Churrumais Recuperado"
                        : "🗺️ Mapa / Estado Churrumais";
                aidButtonLabel = "🪙 Tanda de Draftea";
            }
            case "churrumais" -> {
                displayName = "Churrumais";
                borderColorArgb = 0xFFE8B86B;
                boolean returned = story != null && story.isChurrumaisReturned();
                subtitle = returned ? "Mascota de Draftea" : "Cárgame con Shift+vacío";
                aidButtonLabel = "🐾 Olfatear Amenazas";
            }
            case "ziox" -> {
                displayName = "Ziox";
                borderColorArgb = 0xFFB87BFF;
                boolean readyForZonaAnti = story != null
                        && story.getCurrentStep().ordinal() >= StoryStep.ZONA_ANTI_FINALE.ordinal();
                subtitle = "Forja · Zona Anti";
                showQuestButton = true;
                questCompleted = readyForZonaAnti;
                questButtonLabel = "📡 Plan Final Zona Anti";
                aidButtonLabel = "🛡️ Blindaje Dimensional";
            }
            case "chapito" -> {
                displayName = "El Chapito";
                borderColorArgb = 0xFF66E382;
                int req = StorySideQuestManager.CHAPITO_REQUIRED_MERCANCIA;
                int delivered = story != null ? story.getChapitoMercanciaDelivered() : 0;
                questCompleted = story != null && story.isChapitoQuestCompleted();
                subtitle = questCompleted ? "+8 protección activa" : "Mercancía " + delivered + "/" + req;
                showQuestButton = true;
                questButtonLabel = questCompleted
                        ? "✅ Mercancía Completa (+8 Prot.)"
                        : "📦 Entregar Mercancía (" + delivered + "/" + req + ")";
                aidButtonLabel = "🌿 Muestra del Patrón";
            }
            case "pi_didi" -> {
                displayName = "Pi Didi";
                borderColorArgb = 0xFFF48FB1;
                questCompleted = story != null && story.isPiDidiQuestCompleted();
                subtitle = questCompleted ? "+3 ❤ activos" : "Disco pendiente";
                showQuestButton = true;
                questButtonLabel = questCompleted
                        ? "✅ Disco Entregado (+3 ❤)"
                        : "💿 Entregar Disco de Platino";
                aidButtonLabel = "🎵 Ritmo Platino";
            }
            default -> {
                displayName = npc.getDisplayName().getString();
                borderColorArgb = 0xFFF7B7CD;
                subtitle = "Esc para salir";
                aidButtonLabel = "✨ Pedir Ayuda";
            }
        }

        ServerPlayNetworking.send(player, new StoryNpcMenuPayload(
                npc.getId(),
                resolvedKey,
                displayName,
                subtitle,
                mode,
                followingViewer,
                followedName,
                canReturnLobby,
                borderColorArgb,
                showQuestButton,
                questButtonLabel,
                questCompleted,
                aidButtonLabel,
                aidCooldownSec
        ));
    }

    public static void handleAction(ServerPlayerEntity player, StoryNpcActionPayload payload) {
        if (player == null || player.isSpectator() || payload == null) {
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null || StoryDialogueManager.isPlayerInStoryBox(player)) {
            return;
        }
        Entity entity = player.getServerWorld().getEntityById(payload.entityId());
        if (!(entity instanceof LivingEntity npc) || !npc.isAlive() || npc.squaredDistanceTo(player) > 100.0D) {
            return;
        }

        String npcKey = resolveNpcKey(npc, payload.npcKey());
        String displayName = resolveDisplayName(npcKey, npc);

        switch (payload.action()) {
            case StoryNpcActionPayload.ACTION_TALK_CURRENT ->
                    handleTalkCurrentAction(server, player, npc, npcKey);
            case StoryNpcActionPayload.ACTION_START_TOPIC ->
                    NpcDialogueScripts.playTopicDialogue(player, npc, npcKey, payload.topicId());
            case StoryNpcActionPayload.ACTION_QUEST ->
                    handleQuestAction(server, player, npc, npcKey);
            case StoryNpcActionPayload.ACTION_AID ->
                    NpcDialogueScripts.executeNpcAid(player, npc, npcKey);
            case StoryNpcActionPayload.ACTION_FOLLOW ->
                    handleFollow(server, player, npc, npcKey, displayName);
            case StoryNpcActionPayload.ACTION_WANDER ->
                    handleWander(server, player, npc, npcKey, displayName);
            case StoryNpcActionPayload.ACTION_STAY ->
                    handleStay(player, npc, displayName);
            case StoryNpcActionPayload.ACTION_RETURN_LOBBY ->
                    handleReturnLobby(server, player, npc, npcKey, displayName);
            default -> {
            }
        }
    }

    private static void handleFollow(
            MinecraftServer server,
            ServerPlayerEntity player,
            LivingEntity npc,
            String npcKey,
            String displayName
    ) {
        NpcCompanionMotor motor = resolveMotor(npc);
        if (!(npc instanceof PathAwareEntity pae) || motor == null) {
            return;
        }
        if (npc instanceof ZioxEntity ziox && ziox.getMode() == ZioxEntity.MODE_ZONA_ANTI_ESCORT) {
            return;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        boolean woundedChurrumais = "churrumais".equals(npcKey) && (story == null || !story.isChurrumaisReturned());
        double speed = woundedChurrumais ? 0.17D : 0.26D;
        motor.startFollowing(pae, player, speed);
        playInteractFeedback(player.getServerWorld(), npc, npcKey, 1.15F);
        player.sendMessage(Text.literal(displayName + " ahora te está siguiendo.").formatted(Formatting.AQUA), true);
    }

    private static void handleWander(
            MinecraftServer server,
            ServerPlayerEntity player,
            LivingEntity npc,
            String npcKey,
            String displayName
    ) {
        NpcCompanionMotor motor = resolveMotor(npc);
        if (!(npc instanceof PathAwareEntity pae) || motor == null) {
            return;
        }
        if (npc instanceof ZioxEntity ziox && ziox.getMode() == ZioxEntity.MODE_ZONA_ANTI_ESCORT) {
            return;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        boolean woundedChurrumais = "churrumais".equals(npcKey) && (story == null || !story.isChurrumaisReturned());
        double speed = woundedChurrumais ? 0.16D : 0.24D;
        motor.startWandering(pae, speed);
        playInteractFeedback(player.getServerWorld(), npc, npcKey, 1.05F);
        player.sendMessage(Text.literal(displayName + " paseará por el área.").formatted(Formatting.GREEN), true);
    }

    private static void handleStay(ServerPlayerEntity player, LivingEntity npc, String displayName) {
        NpcCompanionMotor motor = resolveMotor(npc);
        if (!(npc instanceof PathAwareEntity pae) || motor == null) {
            return;
        }
        if (npc instanceof ZioxEntity ziox && ziox.getMode() == ZioxEntity.MODE_ZONA_ANTI_ESCORT) {
            return;
        }
        motor.stayHere(pae);
        playInteractFeedback(player.getServerWorld(), npc, "", 0.92F);
        player.sendMessage(Text.literal(displayName + " esperará aquí.").formatted(Formatting.YELLOW), true);
    }

    private static void handleReturnLobby(
            MinecraftServer server,
            ServerPlayerEntity player,
            LivingEntity npc,
            String npcKey,
            String displayName
    ) {
        ServerWorld overworld = server.getOverworld();
        if (overworld == null || !(npc instanceof PathAwareEntity pae)) {
            return;
        }
        if (npc instanceof ZioxEntity ziox && ziox.getMode() == ZioxEntity.MODE_ZONA_ANTI_ESCORT) {
            return;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        if ("churrumais".equals(npcKey) && (story == null || !story.isChurrumaisReturned())) {
            player.sendMessage(
                    Text.literal("Primero llévenme con Guardia Tony en Casino Draftea antes de regresarme al Lobby.")
                            .formatted(Formatting.YELLOW),
                    true
            );
            return;
        }

        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(server);
        Vec3d preferred = resolveLobbyPos(overworld, anchor, npcKey);
        float yaw = computeYawTowardLobbyCenter(preferred, anchor);

        if (npc instanceof RoqueEntity roque) {
            overworld.getChunk(MathHelper.floor(preferred.x) >> 4, MathHelper.floor(preferred.z) >> 4);
            java.util.UUID id = roque.getUuid();
            if (roque.getWorld() != overworld || roque.squaredDistanceTo(preferred) > 1.0D) {
                roque.teleport(overworld, preferred.x, preferred.y, preferred.z, Set.of(), yaw, 0.0F, false);
                Entity moved = overworld.getEntity(id);
                if (moved instanceof RoqueEntity movedRoque && movedRoque.isAlive()) {
                    roque = movedRoque;
                }
            }
            roque.anchorAt(preferred, yaw, roque.isUniqueLobbyNpc());
        } else if (npc instanceof ZioxEntity ziox) {
            overworld.getChunk(MathHelper.floor(preferred.x) >> 4, MathHelper.floor(preferred.z) >> 4);
            java.util.UUID id = ziox.getUuid();
            if (ziox.getWorld() != overworld || ziox.squaredDistanceTo(preferred) > 1.0D) {
                ziox.teleport(overworld, preferred.x, preferred.y, preferred.z, Set.of(), yaw, 0.0F, false);
                Entity moved = overworld.getEntity(id);
                if (moved instanceof ZioxEntity movedZiox && movedZiox.isAlive()) {
                    ziox = movedZiox;
                }
            }
            ziox.anchorAt(preferred, yaw, ZioxEntity.MODE_LOBBY_HOME, ziox.isUniqueStoryNpc());
        } else {
            NpcCompanionMotor motor = resolveMotor(npc);
            if (motor == null) {
                return;
            }
            motor.returnToLobby(pae, server, preferred, yaw);
        }

        overworld.playSound(null, preferred.x, preferred.y, preferred.z,
                ModSounds.PIBBLE_INTERACT, SoundCategory.NEUTRAL, 0.7F, 1.05F);
        player.sendMessage(Text.literal(displayName + " regresó a la azotea del Lobby.").formatted(Formatting.LIGHT_PURPLE), true);
    }

    private static Vec3d resolveLobbyPos(
            ServerWorld overworld,
            @Nullable LobbyTowerManager.LobbyAnchor anchor,
            String npcKey
    ) {
        if (anchor != null) {
            Vec3d preferred = switch (npcKey) {
                case "roque" -> anchor.roqueHomePos();
                case "ziox" -> anchor.zioxHomePos();
                case "guardia_tony" -> anchor.tonyHomePos();
                case "churrumais" -> anchor.churrumaisHomePos();
                case "chapito" -> anchor.chapitoHomePos();
                case "pi_didi" -> anchor.piDidiHomePos();
                default -> anchor.roqueHomePos();
            };
            return anchor.resolveSafeRoofPos(overworld, preferred);
        }
        BlockPos spawn = overworld.getSpawnPos();
        BlockPos safe = pruebano1.modid.entity.CharlieKirkAllyEntity.findSafeSpotNear(overworld, spawn);
        return safe != null
                ? new Vec3d(safe.getX() + 0.5D, safe.getY(), safe.getZ() + 0.5D)
                : new Vec3d(spawn.getX() + 0.5D, spawn.getY() + 1.0D, spawn.getZ() + 0.5D);
    }

    private static float computeYawTowardLobbyCenter(Vec3d pos, @Nullable LobbyTowerManager.LobbyAnchor anchor) {
        if (anchor == null) {
            return 0.0F;
        }
        double sx = anchor.spawnPos().getX() + 0.5D;
        double sz = anchor.spawnPos().getZ() + 0.5D;
        double dx = sx - pos.x;
        double dz = sz - pos.z;
        return (float) (MathHelper.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
    }

    private static void playInteractFeedback(ServerWorld world, LivingEntity npc, String npcKey, float pitch) {
        if ("churrumais".equals(npcKey)) {
            world.playSound(null, npc.getX(), npc.getY(), npc.getZ(),
                    SoundEvents.ENTITY_WOLF_AMBIENT, SoundCategory.NEUTRAL, 0.75F, Math.max(0.95F, pitch));
        } else {
            world.playSound(null, npc.getX(), npc.getY(), npc.getZ(),
                    ModSounds.PIBBLE_INTERACT, SoundCategory.NEUTRAL, 0.65F, pitch);
        }
    }

    private static void handleTalkCurrentAction(
            MinecraftServer server,
            ServerPlayerEntity player,
            LivingEntity npc,
            String npcKey
    ) {
        StoryProgressionState story = StoryProgressionState.get(server);
        if ("chapito".equals(npcKey)) {
            if (story != null && story.isChapitoQuestCompleted()) {
                StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                        player,
                        npc,
                        "El Chapito",
                        List.of("Ya quedaron esos " + StorySideQuestManager.CHAPITO_REQUIRED_MERCANCIA
                                + " bloques de Mercancía, plebes. Disfruten esos +8 de protección permanente y aquí sigo firme por si ocupan otra muestra del patrón."),
                        true
                );
            } else {
                int delivered = story != null ? story.getChapitoMercanciaDelivered() : 0;
                int missing = StorySideQuestManager.CHAPITO_REQUIRED_MERCANCIA - delivered;
                StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                        player,
                        npc,
                        "El Chapito",
                        List.of("Llevan " + delivered + " de " + StorySideQuestManager.CHAPITO_REQUIRED_MERCANCIA
                                + " bloques de Mercancía, todavía faltan " + missing
                                + ". Fórjenlos con 9 marijuanas o sáquenlos de bases militares mazis."),
                        true
                );
            }
            return;
        }
        if ("pi_didi".equals(npcKey)) {
            if (story != null && story.isPiDidiQuestCompleted()) {
                StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                        player,
                        npc,
                        "Pi Didi",
                        List.of("Mi Disco de Platino ya está a salvo conmigo, carnales. Disfruten esos +3 corazones permanentes allá arriba."),
                        true
                );
            } else {
                StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                        player,
                        npc,
                        "Pi Didi",
                        List.of("Todavía me falta mi Disco de Platino, carnal. Provoquen una raid en cualquier aldea y bajen a Hipler en la última oleada pa soltarles los +3 corazones permanentes."),
                        true
                );
            }
            return;
        }
        StoryDialogueManager.playProgressiveNpcChatFromMenu(player, npc, npcKey);
    }

    private static void handleQuestAction(
            MinecraftServer server,
            ServerPlayerEntity player,
            LivingEntity npc,
            String npcKey
    ) {
        switch (npcKey) {
            case "roque" -> {
                if (npc instanceof RoqueEntity roque) {
                    StorySideQuestManager.handleRoqueMenuQuestAction(player, roque);
                }
            }
            case "chapito" -> {
                if (npc instanceof ChapitoEntity chapito) {
                    StorySideQuestManager.handleChapitoInteract(player, chapito);
                }
            }
            case "pi_didi" -> {
                if (npc instanceof WhiteHousePrisonerEntity piDidi) {
                    StorySideQuestManager.handlePiDidiInteract(player, piDidi);
                }
            }
            case "guardia_tony" -> {
                StoryProgressionState story = StoryProgressionState.get(server);
                if (story == null) {
                    return;
                }
                if (story.isChurrumaisReturned()) {
                    StoryNpcManager.ensurePlayerClaimedChurrumaisReward(player, story);
                    StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                            player,
                            npc,
                            "Guardia Tony",
                            List.of("Churrumais ya anda tragando croquetas finas aquí en Draftea. Ahí tienen sus fichas y pócima del trato."),
                            true
                    );
                } else {
                    if (story.hasChurrumaisVillageTarget()) {
                        StoryNpcManager.ensurePlayerHasChurrumaisMap(server, player, story.getChurrumaisVillagePos());
                    }
                    StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                            player,
                            npc,
                            "Guardia Tony",
                            List.of("Ahí te chequé el mapa pa la aldea donde anda tirado Churrumais. Cárguenlo agachados con manos vacías y tráiganmelo de regreso a Draftea."),
                            true
                    );
                }
            }
            case "ziox" -> {
                StoryProgressionState story = StoryProgressionState.get(server);
                boolean readyForZonaAnti = story != null
                        && story.getCurrentStep().ordinal() >= StoryStep.ZONA_ANTI_FINALE.ordinal();
                List<String> lines = readyForZonaAnti
                        ? List.of(
                        "La Zona Anti ya está abierta en el End. Cómprenle el mapa final a Netanyahu y crucen juntos el puente hacia la explanada.",
                        "Aseguren el Arco Crómico Rompebarreras, Alas Scarty, Astralita Crómica y el Mionlir antes de enfrentar a Anti Lon Terry."
                )
                        : List.of(
                        "En cuanto junten los cinco sellos y forjen su equipo final podrán cruzar directo a Zona Anti en el End.",
                        "Aprovechen para conseguir los Objetos Especiales, forjar Astralita Crómica, Alas Scarty y el Arco Crómico Rompebarreras, y subir de nivel a sus compas."
                );
                StoryDialogueManager.sendSinglePlayerSkippableDialogue(player, npc, "Ziox", lines, true);
            }
            default -> {
            }
        }
    }

    @Nullable
    private static NpcCompanionMotor resolveMotor(LivingEntity npc) {
        if (npc instanceof RoqueEntity roque) return roque.getMotor();
        if (npc instanceof TonyFase3Entity tony) return tony.getMotor();
        if (npc instanceof ChurrumaisEntity dog) return dog.getMotor();
        if (npc instanceof ZioxEntity ziox) return ziox.getMotor();
        if (npc instanceof ChapitoEntity chapito) return chapito.getMotor();
        if (npc instanceof WhiteHousePrisonerEntity prisoner) return prisoner.getMotor();
        return null;
    }

    private static String resolveNpcKey(LivingEntity npc, @Nullable String fallback) {
        if (npc instanceof RoqueEntity) return "roque";
        if (npc instanceof TonyFase3Entity) return "guardia_tony";
        if (npc instanceof ChurrumaisEntity) return "churrumais";
        if (npc instanceof ZioxEntity) return "ziox";
        if (npc instanceof ChapitoEntity) return "chapito";
        if (npc instanceof WhiteHousePrisonerEntity prisoner && prisoner.getKind() == WhiteHousePrisonerEntity.Kind.PI_DIDI) {
            return "pi_didi";
        }
        return fallback == null ? "" : fallback;
    }

    private static String resolveDisplayName(String npcKey, LivingEntity npc) {
        return switch (npcKey) {
            case "roque" -> "Roque";
            case "guardia_tony" -> "Guardia Tony";
            case "churrumais" -> "Churrumais";
            case "ziox" -> "Ziox";
            case "chapito" -> "El Chapito";
            case "pi_didi" -> "Pi Didi";
            default -> npc.getDisplayName().getString();
        };
    }
}
