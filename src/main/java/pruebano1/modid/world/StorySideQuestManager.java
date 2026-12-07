package pruebano1.modid.world;

import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.ChapitoEntity;
import pruebano1.modid.entity.WhiteHousePrisonerEntity;

import java.util.List;

public final class StorySideQuestManager {

    public static final int CHAPITO_REQUIRED_MERCANCIA = 45;
    public static final int ROQUE_REQUIRED_KITS = 2;

    private static final Identifier PI_DIDI_HEALTH_BONUS_ID = Identifier.of(
            Prueba_no1.MOD_ID,
            "pi_didi_platinum_bonus_hearts"
    );
    private static final double PI_DIDI_BONUS_MAX_HEALTH = 6.0D; // +3 corazones permanentes
    private static final Identifier ROQUE_MOTO_SPEED_BONUS_ID = Identifier.of(
            Prueba_no1.MOD_ID,
            "roque_moto_speed_bonus"
    );
    private static final double ROQUE_SPEED_BONUS = 0.05D;
    private static final Identifier CHAPITO_ARMOR_BONUS_ID = Identifier.of(
            Prueba_no1.MOD_ID,
            "chapito_mercancia_bonus_armor"
    );
    private static final double CHAPITO_BONUS_ARMOR = 8.0D; // +8 de protección permanente

    private StorySideQuestManager() {
    }

    public static boolean tryHandleRoqueSideQuest(
            ServerPlayerEntity clicker,
            pruebano1.modid.entity.RoqueEntity roque
    ) {
        MinecraftServer server = clicker.getServer();
        if (server == null) {
            return false;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null || story.getCurrentStep().ordinal() <= StoryProgressionState.StoryStep.TALK_ROQUE_INTRO.ordinal()) {
            return false;
        }
        boolean holdingKit = clicker.getMainHandStack().isOf(ModItem.KIT_TUNEO_MOTO)
                || clicker.getOffHandStack().isOf(ModItem.KIT_TUNEO_MOTO);
        int carriedTeam = countTeamItemNear(server, roque, ModItem.KIT_TUNEO_MOTO);
        boolean carryingAnyKit = carriedTeam > 0;

        if (story.isRoqueQuestCompleted()) {
            ensureRoqueSpeedBonus(clicker);
            grantRoqueItemRewardIfUnclaimed(clicker, story);
            if (!clicker.isSneaking() && !holdingKit) {
                return false;
            }
            StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                    clicker,
                    roque,
                    "Roque",
                    List.of("Esos Kits de Tuneo dejaron a Los MoMos volando bajo we. Ya quedó el ajuste permanente pa todos."),
                    true
            );
            return true;
        }

        if (!story.isRoqueQuestAccepted()) {
            if (!clicker.isSneaking() && !holdingKit) {
                return false;
            }
            if (!StoryDialogueManager.checkGroupProximityOrNotify(server, clicker, roque, "Roque")) {
                return true;
            }
            story.acceptRoqueQuest();
            StoryProgressionState.broadcastToAll(server);
            StoryDialogueManager.sendGroupDialogue(
                    server,
                    roque,
                    "Roque",
                    List.of(
                            "Oigan cabrones, aparte de bajarle mi moto a quien la tenga, ocupo refacciones de una vez.",
                            "Si entre todos me juntan 2 Kits de Tuneo para Moto, salen en Taquerías Urbanas o con Tony en Draftea, les meto 5% de velocidad permanente y cápsulas de escape a todos."
                    ),
                    true
            );
            return true;
        }

        if (!clicker.isSneaking() && !carryingAnyKit) {
            return false;
        }

        if (carryingAnyKit) {
            int rem = ROQUE_REQUIRED_KITS - story.getRoqueKitsDelivered();
            int taken = consumeTeamItemNear(server, clicker, roque, ModItem.KIT_TUNEO_MOTO, rem);
            if (taken > 0) {
                story.deliverRoqueKits(taken, ROQUE_REQUIRED_KITS);
                StoryProgressionState.broadcastToAll(server);
                if (story.isRoqueQuestCompleted()) {
                    roque.getWorld().playSound(null, roque.getBlockPos(),
                            SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 0.9F, 1.1F);
                    StoryDialogueManager.sendGroupDialogue(
                            server,
                            roque,
                            "Roque",
                            List.of(
                                    "Ahuevo weyes, con estos 2 Kits de Tuneo ya quedó el tuneo pa todo el grupo.",
                                    "Ahí les va ese 5% de velocidad permanente y unas cápsulas de escape para cada uno."
                            ),
                            true
                    );
                    for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                        ensureRoqueSpeedBonus(p);
                        grantRoqueItemRewardIfUnclaimed(p, story);
                    }
                    ModAdvancements.grantTeam(server, "story_roque_tuneo");
                    return true;
                }
                int nowDelivered = story.getRoqueKitsDelivered();
                StoryDialogueManager.sendGroupDialogue(
                        server,
                        roque,
                        "Roque",
                        List.of("Ya me pasaron " + taken + " Kit de Tuneo (" + nowDelivered + "/" + ROQUE_REQUIRED_KITS + "). Falta " + (ROQUE_REQUIRED_KITS - nowDelivered) + " más."),
                        true
                );
                return true;
            }
        }

        StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                clicker,
                roque,
                "Roque",
                List.of("Llevan " + story.getRoqueKitsDelivered() + "/" + ROQUE_REQUIRED_KITS + " Kits de Tuneo. Búsquenlos en Taquerías Urbanas o en Draftea."),
                true
        );
        return true;
    }

    /** Ejecuta la acción de misión secundaria de Roque directamente desde su menú lateral. */
    public static void handleRoqueMenuQuestAction(
            ServerPlayerEntity clicker,
            pruebano1.modid.entity.RoqueEntity roque
    ) {
        MinecraftServer server = clicker.getServer();
        if (server == null || roque == null) {
            return;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null || story.getCurrentStep().ordinal() <= StoryProgressionState.StoryStep.TALK_ROQUE_INTRO.ordinal()) {
            StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                    clicker,
                    roque,
                    "Roque",
                    List.of("Primero vamos acabando el cotorreo de entrada we, ahorita vemos lo de mis refacciones."),
                    true
            );
            return;
        }

        if (story.isRoqueQuestCompleted()) {
            ensureRoqueSpeedBonus(clicker);
            grantRoqueItemRewardIfUnclaimed(clicker, story);
            StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                    clicker,
                    roque,
                    "Roque",
                    List.of("Esos Kits de Tuneo dejaron a Los MoMos volando bajo we. Ya quedó el ajuste permanente (+5% velocidad) pa todos."),
                    true
            );
            return;
        }

        if (!story.isRoqueQuestAccepted()) {
            if (!StoryDialogueManager.checkGroupProximityOrNotify(server, clicker, roque, "Roque")) {
                return;
            }
            story.acceptRoqueQuest();
            StoryProgressionState.broadcastToAll(server);
            StoryDialogueManager.sendGroupDialogue(
                    server,
                    roque,
                    "Roque",
                    List.of(
                            "Oigan cabrones, aparte de bajarle mi moto a quien la tenga, ocupo refacciones de una vez.",
                            "Si entre todos me juntan 2 Kits de Tuneo para Moto, salen en Taquerías Urbanas o con Tony en Draftea, les meto 5% de velocidad permanente y cápsulas de escape a todos."
                    ),
                    true
            );
            return;
        }

        int carriedTeam = countTeamItemNear(server, roque, ModItem.KIT_TUNEO_MOTO);
        if (carriedTeam > 0) {
            int rem = ROQUE_REQUIRED_KITS - story.getRoqueKitsDelivered();
            int taken = consumeTeamItemNear(server, clicker, roque, ModItem.KIT_TUNEO_MOTO, rem);
            if (taken > 0) {
                story.deliverRoqueKits(taken, ROQUE_REQUIRED_KITS);
                StoryProgressionState.broadcastToAll(server);
                if (story.isRoqueQuestCompleted()) {
                    roque.getWorld().playSound(null, roque.getBlockPos(),
                            SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 0.9F, 1.1F);
                    StoryDialogueManager.sendGroupDialogue(
                            server,
                            roque,
                            "Roque",
                            List.of(
                                    "Ahuevo weyes, con estos 2 Kits de Tuneo ya quedó el tuneo pa todo el grupo.",
                                    "Ahí les va ese 5% de velocidad permanente y unas cápsulas de escape para cada uno."
                            ),
                            true
                    );
                    for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                        ensureRoqueSpeedBonus(p);
                        grantRoqueItemRewardIfUnclaimed(p, story);
                    }
                    ModAdvancements.grantTeam(server, "story_roque_tuneo");
                    return;
                }
                int nowDelivered = story.getRoqueKitsDelivered();
                StoryDialogueManager.sendGroupDialogue(
                        server,
                        roque,
                        "Roque",
                        List.of("Ya me pasaron " + taken + " Kit de Tuneo (" + nowDelivered + "/" + ROQUE_REQUIRED_KITS + "). Falta " + (ROQUE_REQUIRED_KITS - nowDelivered) + " más."),
                        true
                );
                return;
            }
        }

        StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                clicker,
                roque,
                "Roque",
                List.of("Llevan " + story.getRoqueKitsDelivered() + "/" + ROQUE_REQUIRED_KITS + " Kits de Tuneo. Búsquenlos en Taquerías Urbanas o en Draftea."),
                true
        );
    }

    public static void handleChapitoInteract(ServerPlayerEntity clicker, ChapitoEntity chapito) {
        MinecraftServer server = clicker.getServer();
        if (server == null || WhiteHousePrisonManager.tryBlockPrisonerInteraction(clicker, "El Chapito")) {
            return;
        }

        StoryProgressionState story = StoryProgressionState.get(server);

        if (!story.isChapitoQuestAccepted()) {
            if (!StoryDialogueManager.checkGroupProximityOrNotify(server, clicker, chapito, "El Chapito")) {
                return;
            }
            story.acceptChapitoQuest();
            StoryProgressionState.broadcastToAll(server);
            DungeonProgressionState.recordNpcDiscoveredForTeam(server, "entity_chapito");
            StoryDialogueManager.sendGroupDialogue(
                    server,
                    chapito,
                    "El Chapito",
                    List.of(
                            "Qué onda plebes. Aquí ando encerrado en esta pinche celda y alchile ya urge volver a mover el jale.",
                            "Los mazis andan acaparando cargamentos en sus bases militares de por aquí.",
                            "Si entre todos me traen " + CHAPITO_REQUIRED_MERCANCIA + " bloques de Mercancía, les suelto +8 de protección permanente, buena feria y equipo chido para cada uno.",
                            "Cada bloque se arma con 9 marijuanas en la mesa de crafteo o los saquean en bases militares mazis. Con que uno lo entregue ya cuenta para todos."
                    ),
                    true
            );
            return;
        }

        if (story.isChapitoQuestCompleted()) {
            syncPermanentRewardsForPlayer(clicker, false);
            StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                    clicker,
                    chapito,
                    "El Chapito",
                    List.of("Ya quedaron esos " + CHAPITO_REQUIRED_MERCANCIA + " bloques de Mercancía, plebes. Esos +8 de protección permanente se quedan con todos ustedes."),
                    true
            );
            return;
        }

        Item mercanciaItem = ModBlocks.MERCANCIA.asItem();
        int carried = countTeamItemNear(server, chapito, mercanciaItem);
        if (carried > 0) {
            int remaining = CHAPITO_REQUIRED_MERCANCIA - story.getChapitoMercanciaDelivered();
            int taken = consumeTeamItemNear(server, clicker, chapito, mercanciaItem, Math.min(carried, remaining));
            if (taken > 0) {
                story.deliverChapitoMercancia(taken, CHAPITO_REQUIRED_MERCANCIA);
                StoryProgressionState.broadcastToAll(server);

                if (story.isChapitoQuestCompleted()) {
                    chapito.getWorld().playSound(
                            null,
                            chapito.getBlockPos(),
                            SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                            SoundCategory.PLAYERS,
                            0.9F,
                            1.05F
                    );
                    StoryDialogueManager.sendGroupDialogue(
                            server,
                            chapito,
                            "El Chapito",
                            List.of(
                                    "Arre plebes, ya completaron los " + CHAPITO_REQUIRED_MERCANCIA + " bloques de Mercancía entre todos. Así sí da gusto hacer negocios.",
                                    "Ahí les va su parte a cada uno: +8 de protección permanente, monedas, lingotes escarlata, un lontotem y unas hamburguesas doradas."
                            ),
                            true
                    );
                    for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                        ensureChapitoArmorBonus(p);
                        grantChapitoReward(p, story);
                    }
                    ModAdvancements.grantTeam(server, "mazi_mercancia_chapito");
                    return;
                }

                int totalNow = story.getChapitoMercanciaDelivered();
                int left = CHAPITO_REQUIRED_MERCANCIA - totalNow;
                chapito.playSound(SoundEvents.ENTITY_VILLAGER_YES, 0.9F, 1.0F);
                StoryDialogueManager.sendGroupDialogue(
                        server,
                        chapito,
                        "El Chapito",
                        List.of(
                                "Me acaban de pasar " + taken
                                        + (taken == 1 ? " bloque" : " bloques") + " de Mercancía. Llevan "
                                        + totalNow + " de " + CHAPITO_REQUIRED_MERCANCIA + ", faltan " + left + "."
                        ),
                        true
                );
                return;
            }
        }

        int delivered = story.getChapitoMercanciaDelivered();
        int missing = CHAPITO_REQUIRED_MERCANCIA - delivered;
        StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                clicker,
                chapito,
                "El Chapito",
                List.of(
                        "Todavía faltan " + missing + " bloques de Mercancía, llevan " + delivered
                                + " de " + CHAPITO_REQUIRED_MERCANCIA + ". Fórjenlos con 9 marijuanas o búsquenlos en bases mazis."
                ),
                true
        );
    }

    public static void handlePiDidiInteract(ServerPlayerEntity clicker, WhiteHousePrisonerEntity piDidi) {
        if (piDidi == null || piDidi.getKind() != WhiteHousePrisonerEntity.Kind.PI_DIDI) {
            return;
        }
        MinecraftServer server = clicker.getServer();
        if (server == null || WhiteHousePrisonManager.tryBlockPrisonerInteraction(clicker, "Pi Didi")) {
            return;
        }

        StoryProgressionState story = StoryProgressionState.get(server);

        if (!story.isPiDidiQuestAccepted()) {
            if (!StoryDialogueManager.checkGroupProximityOrNotify(server, clicker, piDidi, "Pi Didi")) {
                return;
            }
            story.acceptPiDidiQuest();
            StoryProgressionState.broadcastToAll(server);
            DungeonProgressionState.recordNpcDiscoveredForTeam(server, "entity_pi_didi_prisionero");
            StoryDialogueManager.sendGroupDialogue(
                    server,
                    piDidi,
                    "Pi Didi",
                    List.of(
                            "Qué rollo weyes. Qué bueno que bajaron acá porque traigo un pendiente bien encabronado.",
                            "Un líder mazi llamado Hipler se clavó mi Disco de Platino. Ese pinche vato cae en la última oleada cuando provocan una raid en cualquier aldea.",
                            "Tumben la raid, bajen a Hipler y tráiganme ese Disco de Platino. Con que cualquiera de ustedes me lo traiga cuenta para todos.",
                            "Si me lo regresan les tiro un paro real: 3 corazones de vida extra permanentes para cada uno."
                    ),
                    true
            );
            return;
        }

        if (story.isPiDidiQuestCompleted()) {
            ensurePiDidiHealthBonus(clicker, false);
            StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                    clicker,
                    piDidi,
                    "Pi Didi",
                    List.of("Ya traigo mi Disco de Platino de vuelta, carnales. Esos 3 corazones extra se quedan con todos ustedes."),
                    true
            );
            return;
        }

        int discs = countTeamItemNear(server, piDidi, ModItem.DISCO_DE_PLATINO);
        if (discs > 0) {
            int taken = consumeTeamItemNear(server, clicker, piDidi, ModItem.DISCO_DE_PLATINO, 1);
            if (taken > 0) {
                story.completePiDidiQuest();
                StoryProgressionState.broadcastToAll(server);

                piDidi.getWorld().playSound(
                        null,
                        piDidi.getBlockPos(),
                        SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,
                        SoundCategory.PLAYERS,
                        0.95F,
                        1.0F
                );
                StoryDialogueManager.sendGroupDialogue(
                        server,
                        piDidi,
                        "Pi Didi",
                        List.of(
                                "Ahuevo, mi Disco de Platino. Por fin volvió a mis manos esa madre.",
                                "Trato es trato weyes, ahí les van 3 corazones de vida extra permanentes para cada uno."
                        ),
                        true
                );

                for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                    ensurePiDidiHealthBonus(p, true);
                    p.sendMessage(
                            Text.literal("Misión secundaria de Pi Didi completada. Recibiste +3 corazones de vida permanentes.")
                                    .formatted(Formatting.LIGHT_PURPLE),
                            false
                    );
                }
                ModAdvancements.grantTeam(server, "mazi_disco_platino");
                return;
            }
        }

        StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                clicker,
                piDidi,
                "Pi Didi",
                List.of("Todavía no traen el Disco de Platino. Provoquen una raid en una aldea y bajen a Hipler en la última oleada."),
                true
        );
    }

    public static void syncPermanentRewardsForPlayer(ServerPlayerEntity player, boolean healBonus) {
        if (player == null) {
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null) {
            return;
        }
        if (story.isPiDidiQuestCompleted()) {
            ensurePiDidiHealthBonus(player, healBonus);
        }
        if (story.isRoqueQuestCompleted()) {
            ensureRoqueSpeedBonus(player);
            grantRoqueItemRewardIfUnclaimed(player, story);
        }
        if (story.isChapitoQuestCompleted()) {
            ensureChapitoArmorBonus(player);
            if (!story.hasClaimedChapitoReward(player.getUuid())) {
                grantChapitoReward(player, story);
            }
        }
        if (story.isChurrumaisReturned()) {
            StoryNpcManager.ensurePlayerClaimedChurrumaisReward(player, story);
        }
        if (story.isArmandoQuestCompleted()) {
            ArmandoElOrdenManager.grantFirstNightRewardIfUnclaimed(player, story);
        }
    }

    private static void grantRoqueItemRewardIfUnclaimed(ServerPlayerEntity player, StoryProgressionState story) {
        if (story.hasClaimedRoqueReward(player.getUuid())) {
            return;
        }
        story.markRoqueRewardClaimed(player.getUuid());
        giveOrDrop(player, new ItemStack(ModItem.CAPSULA_RETORNO, 2));
        giveOrDrop(player, new ItemStack(ModItem.BOTIQUIN_TACTICO, 2));
        giveOrDrop(player, new ItemStack(ModItem.TONY_COIN, 16));
        player.sendMessage(Text.literal("Misión secundaria de Roque completada (+5% Velocidad permanente y suministros para Los MoMos).")
                .formatted(Formatting.AQUA), false);
    }

    private static int countTeamItemNear(MinecraftServer server, net.minecraft.entity.Entity npc, Item item) {
        int total = 0;
        double maxSq = 40.0D * 40.0D;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (!p.isSpectator() && p.isAlive() && p.getWorld() == npc.getWorld() && p.squaredDistanceTo(npc) <= maxSq) {
                total += countItemInInventory(p, item);
            }
        }
        return total;
    }

    private static int consumeTeamItemNear(
            MinecraftServer server,
            ServerPlayerEntity preferred,
            net.minecraft.entity.Entity npc,
            Item item,
            int maxToConsume
    ) {
        int taken = consumeItemFromInventory(preferred, item, maxToConsume);
        if (taken >= maxToConsume) {
            return taken;
        }
        double maxSq = 40.0D * 40.0D;
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            if (taken >= maxToConsume) break;
            if (p != preferred && !p.isSpectator() && p.isAlive() && p.getWorld() == npc.getWorld() && p.squaredDistanceTo(npc) <= maxSq) {
                taken += consumeItemFromInventory(p, item, maxToConsume - taken);
            }
        }
        return taken;
    }

    private static void ensureRoqueSpeedBonus(ServerPlayerEntity player) {
        EntityAttributeInstance speedAttr = player.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
        if (speedAttr == null) {
            return;
        }
        if (speedAttr.getModifier(ROQUE_MOTO_SPEED_BONUS_ID) == null) {
            speedAttr.addPersistentModifier(new EntityAttributeModifier(
                    ROQUE_MOTO_SPEED_BONUS_ID,
                    ROQUE_SPEED_BONUS,
                    EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            ));
        }
    }

    private static void ensurePiDidiHealthBonus(ServerPlayerEntity player, boolean healBonus) {
        EntityAttributeInstance hpAttr = player.getAttributeInstance(EntityAttributes.MAX_HEALTH);
        if (hpAttr == null) {
            return;
        }
        boolean alreadyPresent = hpAttr.getModifier(PI_DIDI_HEALTH_BONUS_ID) != null;
        if (!alreadyPresent) {
            hpAttr.addPersistentModifier(new EntityAttributeModifier(
                    PI_DIDI_HEALTH_BONUS_ID,
                    PI_DIDI_BONUS_MAX_HEALTH,
                    EntityAttributeModifier.Operation.ADD_VALUE
            ));
        }
        if (!alreadyPresent || healBonus) {
            player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + (float) PI_DIDI_BONUS_MAX_HEALTH));
        }
    }

    private static void ensureChapitoArmorBonus(ServerPlayerEntity player) {
        EntityAttributeInstance armorAttr = player.getAttributeInstance(EntityAttributes.ARMOR);
        if (armorAttr == null) {
            return;
        }
        if (armorAttr.getModifier(CHAPITO_ARMOR_BONUS_ID) == null) {
            armorAttr.addPersistentModifier(new EntityAttributeModifier(
                    CHAPITO_ARMOR_BONUS_ID,
                    CHAPITO_BONUS_ARMOR,
                    EntityAttributeModifier.Operation.ADD_VALUE
            ));
        }
    }

    private static void grantChapitoReward(ServerPlayerEntity player, StoryProgressionState story) {
        if (story.hasClaimedChapitoReward(player.getUuid())) {
            return;
        }
        story.markChapitoRewardClaimed(player.getUuid());
        giveOrDrop(player, new ItemStack(ModItem.TONY_COIN, 24));
        giveOrDrop(player, new ItemStack(ModItem.REFINED_SCARLET_INGOT, 6));
        giveOrDrop(player, new ItemStack(ModItem.LONTOTEM, 1));
        giveOrDrop(player, new ItemStack(ModItem.GOLDEN_HAMBURGUESA, 4));
        player.playSoundToPlayer(SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.85F, 1.1F);
        player.sendMessage(
                Text.literal("Misión secundaria de El Chapito completada en equipo. Recibiste +8 de protección permanente y recompensas.")
                        .formatted(Formatting.GOLD),
                false
        );
    }

    private static int countItemInInventory(PlayerEntity player, Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (!st.isEmpty() && st.isOf(item)) {
                total += st.getCount();
            }
        }
        return total;
    }

    private static int consumeItemFromInventory(ServerPlayerEntity player, Item item, int maxToConsume) {
        int remaining = maxToConsume;
        for (int i = 0; i < player.getInventory().size() && remaining > 0; i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (!st.isEmpty() && st.isOf(item)) {
                int take = Math.min(remaining, st.getCount());
                st.decrement(take);
                if (st.isEmpty()) {
                    player.getInventory().setStack(i, ItemStack.EMPTY);
                }
                remaining -= take;
            }
        }
        int consumed = maxToConsume - remaining;
        if (consumed > 0) {
            player.getInventory().markDirty();
            player.currentScreenHandler.sendContentUpdates();
        }
        return consumed;
    }

    private static void giveOrDrop(ServerPlayerEntity player, ItemStack stack) {
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
    }
}
