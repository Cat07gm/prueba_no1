package pruebano1.modid.world;

import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.EvokerEntity;
import net.minecraft.entity.mob.IllagerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;

import java.util.UUID;

/**
 * Helper centralizado para otorgar y sincronizar los logros vanilla (Advancements) de Los MoMos.
 */
public final class ModAdvancements {

    private static final String CRITERION = "trigger";
    public static final int LUDOPATA_BET_TARGET = 25;
    public static final int REY_DEL_VICIO_BET_TARGET = 100;
    public static final int HOUSE_WINS_LOSS_TARGET = 15;
    public static final int MAZI_EXTERMINADOR_TARGET = 30;
    public static final int TONY_VIP_BOUNTY_TARGET = 6;

    private static final String[] ARMOR_SET_IDS = {
            "armor_scarlet",
            "armor_jotwils",
            "armor_refined_scarlet",
            "armor_salario_imperial",
            "armor_anorita",
            "armor_astralita_cromica"
    };

    private static final String[] ALL_ANTI_CLONE_IDS = {
            "anti_jefri_penstein",
            "anti_jose_torres",
            "anti_charlie_kirk",
            "anti_donald_trump",
            "anti_claudia_sheinbaum",
            "anti_dama_del_abismo"
    };

    private static final String[] ALL_MINIBOSS_IDS = {
            "entity_pi_didi",
            "entity_donald_trump",
            "entity_amlo",
            "entity_nina_fubolita",
            "entity_betito",
            "entity_hipler"
    };

    private static final java.util.Map<String, Identifier> ID_CACHE = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<UUID, Long> LAST_MAZI_CHECK_CHUNK = new java.util.concurrent.ConcurrentHashMap<>();

    public static void onPlayerDisconnect(@Nullable UUID uuid) {
        if (uuid != null) {
            LAST_MAZI_CHECK_CHUNK.remove(uuid);
        }
    }

    public static void clearServerCaches() {
        LAST_MAZI_CHECK_CHUNK.clear();
    }

    private ModAdvancements() {
    }

    public static Identifier id(String name) {
        return ID_CACHE.computeIfAbsent(name, n -> Identifier.of(Prueba_no1.MOD_ID, "momos/" + n));
    }

    public static String stageToId(DungeonProgressionState.DungeonStage stage) {
        return switch (stage) {
            case ISLA_PENSTEIN -> "isla_penstein";
            case CASA_JOSE_TORRES -> "casa_jose_torres";
            case CASA_BLANCA -> "casa_blanca";
            case PALACIO_NACIONAL -> "palacio_nacional";
            case CISTERNA -> "cisterna";
            case ANTI_LON_TERRY -> "anti_lon_terry";
        };
    }

    @Nullable
    private static String miniBossToAdvancementId(@Nullable String miniBossId) {
        if (miniBossId == null) {
            return null;
        }
        return switch (miniBossId) {
            case "entity_pi_didi" -> "boss_pi_didi";
            case "entity_donald_trump" -> "boss_donald_trump";
            case "entity_amlo" -> "boss_amlo";
            case "entity_nina_fubolita" -> "boss_nina_fubolita";
            case "entity_betito" -> "boss_betito";
            case "entity_hipler" -> "mazi_hipler";
            default -> null;
        };
    }

    public static boolean isDone(@Nullable ServerPlayerEntity player, String name) {
        if (player == null || name == null || name.isEmpty() || player.getServer() == null) {
            return false;
        }
        AdvancementEntry entry = player.getServer().getAdvancementLoader().get(id(name));
        if (entry == null) {
            return false;
        }
        return player.getAdvancementTracker().getProgress(entry).isDone();
    }

    public static void grant(@Nullable ServerPlayerEntity player, String name) {
        if (player == null || name == null || name.isEmpty() || player.getServer() == null) {
            return;
        }
        MinecraftServer server = player.getServer();
        AdvancementEntry entry = server.getAdvancementLoader().get(id(name));
        if (entry == null) {
            return;
        }
        var progress = player.getAdvancementTracker().getProgress(entry);
        if (!progress.isDone()) {
            player.getAdvancementTracker().grantCriterion(entry, CRITERION);
        }
    }

    public static void grantTeam(@Nullable MinecraftServer server, String name) {
        if (server == null || name == null || name.isEmpty()) {
            return;
        }
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            grant(player, name);
        }
    }

    @Nullable
    public static ServerPlayerEntity resolvePlayerKiller(@Nullable DamageSource source) {
        if (source == null) {
            return null;
        }
        if (source.getAttacker() instanceof ServerPlayerEntity sp) {
            return sp;
        }
        if (source.getSource() instanceof ProjectileEntity proj && proj.getOwner() instanceof ServerPlayerEntity sp) {
            return sp;
        }
        return null;
    }

    public static boolean hasDefeatedAllAntiClones(DungeonProgressionState state) {
        for (String id : ALL_ANTI_CLONE_IDS) {
            if (!state.isMiniBossDefeated(id)) {
                return false;
            }
        }
        return true;
    }

    public static boolean hasDefeatedAllBosses(DungeonProgressionState state) {
        for (DungeonProgressionState.DungeonStage stage : DungeonProgressionState.DungeonStage.values()) {
            if (!state.isDungeonCompleted(stage)) {
                return false;
            }
        }
        for (String id : ALL_MINIBOSS_IDS) {
            if (!state.isMiniBossDefeated(id)) {
                return false;
            }
        }
        return true;
    }

    public static void onMiniBossOrBossRecorded(
            @Nullable MinecraftServer server,
            @Nullable DungeonProgressionState state,
            @Nullable String miniBossId
    ) {
        if (server == null || state == null) {
            return;
        }
        String specificAdv = miniBossToAdvancementId(miniBossId);
        if (specificAdv != null) {
            grantTeam(server, specificAdv);
        }
        if (miniBossId != null && miniBossId.startsWith("anti_")) {
            grantTeam(server, "anti_clone");
        }
        if (hasDefeatedAllAntiClones(state)) {
            grantTeam(server, "anti_all_clones");
        }
        if (hasDefeatedAllBosses(state)) {
            grantTeam(server, "all_bosses_master");
        }
    }

    public static void onMaziKilled(ServerWorld world, LivingEntity killed, DamageSource source) {
        if (!(killed instanceof IllagerEntity)) {
            return;
        }
        ServerPlayerEntity killer = resolvePlayerKiller(source);
        if (killer == null || world.getServer() == null) {
            return;
        }
        ModAdvancementState advState = ModAdvancementState.get(world.getServer());
        int kills = advState.incrementMaziKills(killer.getUuid());
        grant(killer, "mazi_primer_contacto");
        if (kills >= MAZI_EXTERMINADOR_TARGET) {
            grant(killer, "mazi_exterminador");
        }
        if (killed instanceof EvokerEntity) {
            advState.incrementEvokerKills(killer.getUuid());
            grant(killer, "mazi_inmortal");
        }
    }

    public static void recordBountyCompleted(@Nullable ServerPlayerEntity player, int completedTotal) {
        if (player == null) {
            return;
        }
        if (completedTotal >= 1) {
            grant(player, "casino_chambeador_tony");
        }
        if (completedTotal >= TONY_VIP_BOUNTY_TARGET) {
            grant(player, "casino_socio_vip");
        }
    }

    public static void checkPlayerInventoryAndWorld(@Nullable ServerPlayerEntity player) {
        if (player == null || player.getServer() == null) {
            return;
        }
        int scarletMask = 0;
        int jotwilsMask = 0;
        int refinedMask = 0;
        int salarioMask = 0;
        int anoritaMask = 0;
        int astralitaMask = 0;

        boolean hasScarty = false;
        boolean hasGoldBackpack = false;
        boolean hasCromicoSword = false;
        boolean hasCromicoBow = false;
        boolean hasCromicoBracelet = false;
        int intelMask = 0;

        var inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            if (stack.isEmpty()) {
                continue;
            }
            Item item = stack.getItem();

            if (item == ModItem.SCARLET_HELMET) scarletMask |= 1;
            else if (item == ModItem.SCARLET_CHESTPLATE) scarletMask |= 2;
            else if (item == ModItem.SCARLET_LEGGINGS) scarletMask |= 4;
            else if (item == ModItem.SCARLET_BOOTS) scarletMask |= 8;
            else if (item == ModItem.JOTWILS_SCARLET_HELMET) jotwilsMask |= 1;
            else if (item == ModItem.JOTWILS_SCARLET_CHESTPLATE) jotwilsMask |= 2;
            else if (item == ModItem.JOTWILS_SCARLET_LEGGINGS) jotwilsMask |= 4;
            else if (item == ModItem.JOTWILS_SCARLET_BOOTS) jotwilsMask |= 8;
            else if (item == ModItem.REFINED_SCARLET_HELMET) refinedMask |= 1;
            else if (item == ModItem.REFINED_SCARLET_CHESTPLATE) refinedMask |= 2;
            else if (item == ModItem.REFINED_SCARLET_LEGGINGS) refinedMask |= 4;
            else if (item == ModItem.REFINED_SCARLET_BOOTS) refinedMask |= 8;
            else if (item == ModItem.SALARIO_IMPERIAL_HELMET) salarioMask |= 1;
            else if (item == ModItem.SALARIO_IMPERIAL_CHESTPLATE) salarioMask |= 2;
            else if (item == ModItem.SALARIO_IMPERIAL_LEGGINGS) salarioMask |= 4;
            else if (item == ModItem.SALARIO_IMPERIAL_BOOTS) salarioMask |= 8;
            else if (item == ModItem.ANORITA_HELMET) anoritaMask |= 1;
            else if (item == ModItem.ANORITA_CHESTPLATE) anoritaMask |= 2;
            else if (item == ModItem.ANORITA_LEGGINGS) anoritaMask |= 4;
            else if (item == ModItem.ANORITA_BOOTS) anoritaMask |= 8;
            else if (item == ModItem.ASTRALITA_CROMICA_HELMET) astralitaMask |= 1;
            else if (item == ModItem.ASTRALITA_CROMICA_CHESTPLATE) astralitaMask |= 2;
            else if (item == ModItem.ASTRALITA_CROMICA_LEGGINGS) astralitaMask |= 4;
            else if (item == ModItem.ASTRALITA_CROMICA_BOOTS) astralitaMask |= 8;
            else if (item == ModItem.SCARTY) hasScarty = true;
            else if (item == ModItem.TERRY_BACKPACK_GOLD) hasGoldBackpack = true;
            else if (item == ModItem.ASTRALITA_CROMICA_SWORD) hasCromicoSword = true;
            else if (item == ModItem.ASTRALITA_ANTI_BOW) hasCromicoBow = true;
            else if (item == ModItem.ASTRALITA_CROMICA_BRACELET) hasCromicoBracelet = true;
            else if (item == ModItem.EXPEDIENTE_CIFRADO_MAZI) intelMask |= 1;
            else if (item == ModItem.CREDENCIAL_DIPLOMATICA) intelMask |= 2;
        }

        if (scarletMask == 0b1111) grant(player, "armor_scarlet");
        if (jotwilsMask == 0b1111) grant(player, "armor_jotwils");
        if (refinedMask == 0b1111) grant(player, "armor_refined_scarlet");
        if (salarioMask == 0b1111) grant(player, "armor_salario_imperial");
        if (anoritaMask == 0b1111) grant(player, "armor_anorita");
        if (astralitaMask == 0b1111) grant(player, "armor_astralita_cromica");

        if (!isDone(player, "armor_all_sets")) {
            boolean allSets = true;
            for (String setId : ARMOR_SET_IDS) {
                if (!isDone(player, setId)) {
                    allSets = false;
                    break;
                }
            }
            if (allSets) {
                grant(player, "armor_all_sets");
            }
        }

        if (hasScarty) grant(player, "gear_scarty");
        if (hasGoldBackpack) grant(player, "backpack_gold");
        if (hasCromicoSword && hasCromicoBow && hasCromicoBracelet) grant(player, "arsenal_cromico_final");
        if (player.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItem.TITULO_TOP1_REYNOSA)) {
            grant(player, "top1_reynosa");
        }

        ModAdvancementState advState = ModAdvancementState.get(player.getServer());
        if (intelMask != 0) {
            int combined = advState.recordMaziIntelBit(player.getUuid(), intelMask);
            if ((combined & 0b11) == 0b11) {
                grant(player, "mazi_inteligencia");
            }
        }

        ServerWorld world = player.getServerWorld();
        if (world.getRegistryKey() == World.OVERWORLD
                && !player.isSpectator()
                && !isDone(player, "mazi_cuatro_bases")) {
            ChunkPos cp = player.getChunkPos();
            long packedChunk = cp.toLong();
            Long prevChunk = LAST_MAZI_CHECK_CHUNK.get(player.getUuid());
            if (prevChunk == null || prevChunk.longValue() != packedChunk) {
                LAST_MAZI_CHECK_CHUNK.put(player.getUuid(), packedChunk);
                BlockPos pos = player.getBlockPos();
                MaziMilitaryBasePiece piece = MaziMilitaryBaseCustomEdits.findNearestPiece(
                        world, pos, null, MaziMilitaryBasePiece.BOX_RADIUS_XZ + 2
                );
                if (piece != null && piece.getBoundingBox().contains(pos)) {
                    grant(player, "mazi_base_raid");
                    int baseMask = advState.recordMaziBaseVariant(player.getUuid(), piece.getVariant());
                    if ((baseMask & 0b1111) == 0b1111) {
                        grant(player, "mazi_cuatro_bases");
                    }
                }
            }
        }
    }

    public static void tickServer(@Nullable MinecraftServer server) {
        if (server == null || server.getTicks() % 40 != 0) {
            return;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        boolean allAllies = story != null
                && story.isZioxRescued()
                && story.isCharlieUnlocked()
                && story.isAmloUnlocked();
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            checkPlayerInventoryAndWorld(player);
            if (allAllies) {
                grant(player, "story_escuadron_completo");
            }
        }
    }

    public static void syncForPlayer(@Nullable ServerPlayerEntity player) {
        if (player == null || player.getServer() == null) {
            return;
        }
        grant(player, "root");
        MinecraftServer server = player.getServer();
        UUID uuid = player.getUuid();

        DungeonProgressionState state = DungeonProgressionState.get(server);
        if (state != null) {
            for (DungeonProgressionState.DungeonStage stage : DungeonProgressionState.DungeonStage.values()) {
                if (state.isDungeonCompleted(stage)) {
                    grant(player, stageToId(stage));
                }
            }
            for (String miniId : ALL_MINIBOSS_IDS) {
                if (state.isMiniBossDefeated(miniId)) {
                    String advId = miniBossToAdvancementId(miniId);
                    if (advId != null) {
                        grant(player, advId);
                    }
                }
            }
            for (String antiId : ALL_ANTI_CLONE_IDS) {
                if (state.isMiniBossDefeated(antiId) || state.isEntryDiscovered(antiId)) {
                    grant(player, "anti_clone");
                    break;
                }
            }
            if (hasDefeatedAllAntiClones(state)) {
                grant(player, "anti_all_clones");
            }
            if (hasDefeatedAllBosses(state)) {
                grant(player, "all_bosses_master");
            }
            if (state.isEntryDiscoveredForPlayer(uuid, "entity_end_whale")) {
                grant(player, "end_whale");
            }
            if (state.countPersonalExplorationDiscovered(uuid) >= DungeonProgressionState.EXPLORATION_ENTRY_IDS.size()) {
                grant(player, "exploration_master");
            }
            if (state.isEntryDiscoveredForPlayer(uuid, "oxxo_store")
                    && state.isEntryDiscoveredForPlayer(uuid, "taqueria_urbana")) {
                grant(player, "explore_oxxo_taqueria");
            }
        }

        DrafteaCasinoWorldState casinoState = DrafteaCasinoWorldState.get(server);
        int bets = casinoState.getPlayerBets(uuid);
        if (bets >= 1) {
            grant(player, "casino_primera_apuesta");
        }
        if (bets >= LUDOPATA_BET_TARGET) {
            grant(player, "casino_ludopata");
        }
        if (bets >= REY_DEL_VICIO_BET_TARGET) {
            grant(player, "casino_rey_del_vicio");
        }
        if (casinoState.getPlayerLosses(uuid) >= HOUSE_WINS_LOSS_TARGET) {
            grant(player, "casino_la_casa_siempre_gana");
        }

        DrafteaBountyManager bountyState = DrafteaBountyManager.get(server);
        if (bountyState != null) {
            recordBountyCompleted(player, bountyState.getCompletedTotal(uuid));
        }

        StoryProgressionState story = StoryProgressionState.get(server);
        if (story != null) {
            if (story.isChurrumaisReturned()) grant(player, "story_churrumais");
            if (story.isRoqueQuestCompleted()) grant(player, "story_roque_tuneo");
            if (story.isChapitoQuestCompleted()) grant(player, "mazi_mercancia_chapito");
            if (story.isPiDidiQuestCompleted()) grant(player, "mazi_disco_platino");
            if (story.isZioxRescued() && story.isCharlieUnlocked() && story.isAmloUnlocked()) {
                grant(player, "story_escuadron_completo");
            }
            if (story.getSealedGlitchBreaches() >= 4) grant(player, "story_brechas_selladas");
            if (story.getCurrentStep().ordinal() > StoryProgressionState.StoryStep.INTERCEPT_MAZI_COMMANDER.ordinal()) {
                grant(player, "mazi_inteligencia");
            }
        }

        ModAdvancementState advState = ModAdvancementState.get(server);
        int maziKills = advState.getMaziKills(uuid);
        if (maziKills >= 1) grant(player, "mazi_primer_contacto");
        if (maziKills >= MAZI_EXTERMINADOR_TARGET) grant(player, "mazi_exterminador");
        if (advState.getEvokerKills(uuid) >= 1) grant(player, "mazi_inmortal");
        int baseMask = advState.getMaziBaseMask(uuid);
        if (baseMask != 0) grant(player, "mazi_base_raid");
        if ((baseMask & 0b1111) == 0b1111) grant(player, "mazi_cuatro_bases");
        if ((advState.getMaziIntelMask(uuid) & 0b11) == 0b11) grant(player, "mazi_inteligencia");
        if (advState.getDailyClaimed(uuid) >= 1) grant(player, "daily_mission_claimed");

        checkPlayerInventoryAndWorld(player);
    }

    public static boolean isModTotem(@Nullable Item item) {
        return item == ModItem.NAZITOTEM
                || item == ModItem.ISRATOTEM
                || item == ModItem.CUACKTOTEM
                || item == ModItem.TECLATOTEM
                || item == ModItem.SIXTOTEM
                || item == ModItem.LONTOTEM;
    }

    public static void recordCasinoBet(@Nullable ServerPlayerEntity player) {
        if (player == null || player.getServer() == null) {
            return;
        }
        int bets = DrafteaCasinoWorldState.get(player.getServer()).incrementPlayerBets(player.getUuid());
        grant(player, "casino_primera_apuesta");
        if (bets >= LUDOPATA_BET_TARGET) {
            grant(player, "casino_ludopata");
        }
        if (bets >= REY_DEL_VICIO_BET_TARGET) {
            grant(player, "casino_rey_del_vicio");
        }
    }

    public static void recordCasinoLoss(ServerWorld world, @Nullable UUID playerUuid, @Nullable ServerPlayerEntity fallbackPlayer) {
        if (world.getServer() == null) {
            return;
        }
        UUID uuid = playerUuid != null ? playerUuid : (fallbackPlayer != null ? fallbackPlayer.getUuid() : null);
        if (uuid == null) {
            return;
        }
        int losses = DrafteaCasinoWorldState.get(world.getServer()).incrementPlayerLosses(uuid);
        if (losses >= HOUSE_WINS_LOSS_TARGET) {
            ServerPlayerEntity target = world.getServer().getPlayerManager().getPlayer(uuid);
            if (target == null) {
                target = fallbackPlayer;
            }
            grant(target, "casino_la_casa_siempre_gana");
        }
    }

    public static void grantCasinoBigPrize(@Nullable ServerPlayerEntity player, @Nullable Item prizeItem) {
        if (player == null) {
            return;
        }
        grant(player, "casino_premio_grande");
        if (isModTotem(prizeItem)) {
            grant(player, "casino_bendecido_por_tony");
        }
    }
}
