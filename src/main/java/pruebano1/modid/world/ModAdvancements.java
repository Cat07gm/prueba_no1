package pruebano1.modid.world;

import net.minecraft.advancement.AdvancementEntry;
import net.minecraft.item.Item;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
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
    public static final int HOUSE_WINS_LOSS_TARGET = 15;

    private ModAdvancements() {
    }

    public static Identifier id(String name) {
        return Identifier.of(Prueba_no1.MOD_ID, "momos/" + name);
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

    public static void syncForPlayer(@Nullable ServerPlayerEntity player) {
        if (player == null || player.getServer() == null) {
            return;
        }
        grant(player, "root");
        MinecraftServer server = player.getServer();
        DungeonProgressionState state = DungeonProgressionState.get(server);
        if (state == null) {
            return;
        }
        for (DungeonProgressionState.DungeonStage stage : DungeonProgressionState.DungeonStage.values()) {
            if (state.isDungeonCompleted(stage)) {
                grant(player, stageToId(stage));
            }
        }
        if (state.isEntryDiscovered("anti_jefri_penstein")
                || state.isEntryDiscovered("anti_jose_torres")
                || state.isEntryDiscovered("anti_charlie_kirk")
                || state.isEntryDiscovered("anti_claudia_sheinbaum")
                || state.isEntryDiscovered("anti_donald_trump")
                || state.isEntryDiscovered("anti_dama_del_abismo")) {
            grant(player, "anti_clone");
        }
        if (state.isEntryDiscoveredForPlayer(player.getUuid(), "entity_end_whale")) {
            grant(player, "end_whale");
        }
        if (state.countPersonalExplorationDiscovered(player.getUuid()) >= DungeonProgressionState.EXPLORATION_ENTRY_IDS.size()) {
            grant(player, "exploration_master");
        }
        DrafteaCasinoWorldState casinoState = DrafteaCasinoWorldState.get(server);
        if (casinoState.getPlayerBets(player.getUuid()) >= 1) {
            grant(player, "casino_primera_apuesta");
        }
        if (casinoState.getPlayerBets(player.getUuid()) >= LUDOPATA_BET_TARGET) {
            grant(player, "casino_ludopata");
        }
        if (casinoState.getPlayerLosses(player.getUuid()) >= HOUSE_WINS_LOSS_TARGET) {
            grant(player, "casino_la_casa_siempre_gana");
        }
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
