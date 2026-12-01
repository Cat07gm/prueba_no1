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

/** Gestión de estado y lógica del sistema. */
public final class StorySideQuestManager {

    public static final int CHAPITO_REQUIRED_MERCANCIA = 16;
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
        boolean carryingAnyKit = countItemInInventory(clicker, ModItem.KIT_TUNEO_MOTO) > 0;

        if (story.isRoqueQuestCompleted()) {
            ensureRoqueSpeedBonus(clicker);
            if (!clicker.isSneaking() && !holdingKit) {
                return false;
            }
            StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                    clicker,
                    roque,
                    "Roque",
                    List.of("Esos Kits de Tuneo dejaron a Los MoMos volando bajo. La moto ya va con todo cuando regrese de El Palacio Nacional."),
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
                            "Oigan parceros, aparte de recuperar mi moto de Claudia, necesito refacciones de una vez.",
                            "Si entre todos me juntan 2 Kits de Tuneo para Moto (salen en Taquerías Urbanas o con Tony en Draftea), les meto +5% de velocidad permanente y equipo de escape a todo el grupo."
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
            int taken = consumeItemFromInventory(clicker, ModItem.KIT_TUNEO_MOTO, rem);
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
                                    "¡Eso chingao! Con estos 2 Kits de Tuneo ya armé el ajuste turbo para todo el clan.",
                                    "Ahí les queda +5% de Velocidad permanente y cápsulas de escape para cada MoMo."
                            ),
                            true
                    );
                    for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                        ensureRoqueSpeedBonus(p);
                        giveOrDrop(p, new ItemStack(ModItem.CAPSULA_RETORNO, 2));
                        giveOrDrop(p, new ItemStack(ModItem.BOTIQUIN_TACTICO, 2));
                        giveOrDrop(p, new ItemStack(ModItem.TONY_COIN, 16));
                        p.sendMessage(Text.literal("Misión secundaria de Roque completada (+5% Velocidad permanente y suministros para Los MoMos).")
                                .formatted(Formatting.AQUA), false);
                    }
                    return true;
                }
                int nowDelivered = story.getRoqueKitsDelivered();
                StoryDialogueManager.sendGroupDialogue(
                        server,
                        roque,
                        "Roque",
                        List.of("Recibí " + taken + " Kit de Tuneo (" + nowDelivered + "/" + ROQUE_REQUIRED_KITS + "). Falta " + (ROQUE_REQUIRED_KITS - nowDelivered) + " más."),
                        true
                );
                return true;
            }
        }

        StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                clicker,
                roque,
                "Roque",
                List.of("Llevamos " + story.getRoqueKitsDelivered() + "/" + ROQUE_REQUIRED_KITS + " Kits de Tuneo para Moto. Búscalos en Taquerías Urbanas o con Tony en Draftea."),
                true
        );
        return true;
    }

    public static void handleChapitoInteract(ServerPlayerEntity clicker, ChapitoEntity chapito) {
        MinecraftServer server = clicker.getServer();
        if (server == null) {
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
                            "Qué onda, carnal. Aquí ando encerrado en esta celda y la neta ya urge volver a mover el jale.",
                            "Los mazis andan acaparando cargamentos en sus bases militares de la zona.",
                            "Si entre Los MoMos me traen 16 bloques de Mercancía, les suelto una buena feria y equipo chido para todos.",
                            "Cada bloque se arma con 9 marijuanas en la mesa de crafteo o los hallan en las bases militares de mazis. Con que uno lo entregue basta para todo el equipo."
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
                    List.of("Ya quedaron esos 16 bloques de Mercancía, plebes. Trato cumplido con todos Los MoMos."),
                    true
            );
            return;
        }

        Item mercanciaItem = ModBlocks.MERCANCIA.asItem();
        int carried = countItemInInventory(clicker, mercanciaItem);
        if (carried > 0) {
            int remaining = CHAPITO_REQUIRED_MERCANCIA - story.getChapitoMercanciaDelivered();
            int taken = consumeItemFromInventory(clicker, mercanciaItem, Math.min(carried, remaining));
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
                                    "Arre, ya completaron los 16 bloques de Mercancía. Así sí da gusto hacer trato.",
                                    "Ahí les va su recompensa para cada uno de Los MoMos: monedas, lingotes escarlata, un lontotem y unas hamburguesas doradas."
                            ),
                            true
                    );
                    for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
                        grantChapitoReward(p, story);
                    }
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
                                clicker.getName().getString() + " me acaba de entregar " + taken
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
                        "Todavía nos faltan " + missing + " bloques de Mercancía (llevan " + delivered
                                + " de " + CHAPITO_REQUIRED_MERCANCIA + "). Craftea con 9 marijuanas o busca en bases militares de mazis."
                ),
                true
        );
    }

    public static void handlePiDidiInteract(ServerPlayerEntity clicker, WhiteHousePrisonerEntity piDidi) {
        if (piDidi == null || piDidi.getKind() != WhiteHousePrisonerEntity.Kind.PI_DIDI) {
            return;
        }
        MinecraftServer server = clicker.getServer();
        if (server == null) {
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
                            "Qué rollo, MoMos. Qué bueno que pasaron por acá porque traigo un pendiente bien pesado.",
                            "Un líder mazi llamado Hipler se clavó mi Disco de Platino. Ese vato sale en el último asalto cuando provocan una raid en alguna aldea.",
                            "Tumben la raid, bajen a Hipler y tráiganme ese Disco de Platino. Con que uno de ustedes lo entregue cuenta para todo el equipo.",
                            "Si me lo devuelven, les suelto una mejora real: 3 corazones de vida extra permanentes para cada uno de Los MoMos."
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
                    List.of("Ya tengo mi Disco de Platino de vuelta, carnales. Esos 3 corazones extra se quedan con todo el equipo."),
                    true
            );
            return;
        }

        int discs = countItemInInventory(clicker, ModItem.DISCO_DE_PLATINO);
        if (discs > 0) {
            int taken = consumeItemFromInventory(clicker, ModItem.DISCO_DE_PLATINO, 1);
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
                                "Mi Disco de Platino. Ya volvió a mis manos, por fin.",
                                "Palabra es palabra: ahí les van +3 corazones de vida extra permanentes a cada uno de Los MoMos."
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
                return;
            }
        }

        StoryDialogueManager.sendSinglePlayerSkippableDialogue(
                clicker,
                piDidi,
                "Pi Didi",
                List.of("Todavía no traes el Disco de Platino. Hay que provocar una raid y derrotar a Hipler en la última oleada."),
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
        if (story.isPiDidiQuestCompleted()) {
            ensurePiDidiHealthBonus(player, healBonus);
        }
        if (story.isRoqueQuestCompleted()) {
            ensureRoqueSpeedBonus(player);
        }
        if (story.isChapitoQuestCompleted() && !story.hasClaimedChapitoReward(player.getUuid())) {
            grantChapitoReward(player, story);
        }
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
                Text.literal("Misión secundaria de El Chapito completada en equipo. Recompensa entregada.")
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
