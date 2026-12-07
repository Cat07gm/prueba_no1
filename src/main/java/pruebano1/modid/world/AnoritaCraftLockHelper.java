package pruebano1.modid.world;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;
import pruebano1.modid.world.StoryProgressionState.StoryStep;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Controla el bloqueo de fusión y forja de Anorita hasta completar el Paso 29 de la historia. */
public final class AnoritaCraftLockHelper {

    private static final Map<UUID, Long> LOCK_NOTICE_UNTIL_TICK = new ConcurrentHashMap<>();

    private AnoritaCraftLockHelper() {
    }

    public static void clearServerCaches() {
        LOCK_NOTICE_UNTIL_TICK.clear();
    }

    public static void onPlayerDisconnect(UUID uuid) {
        if (uuid != null) {
            LOCK_NOTICE_UNTIL_TICK.remove(uuid);
        }
    }

    /** Devuelve {@code true} si el resultado corresponde a Lingote, Bloque, Plantilla o equipo/arma de Anorita. */
    public static boolean isLockedAnoritaResult(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        return item == ModItem.ANORITA_INGOT
                || item == ModBlocks.ANORITA_BLOCK.asItem()
                || item == ModItem.ANORITA_UPGRADE_SMITHING_TEMPLATE
                || item == ModItem.ANORITA_SWORD
                || item == ModItem.ANORITA_PICKAXE
                || item == ModItem.ANORITA_AXE
                || item == ModItem.ANORITA_SHOVEL
                || item == ModItem.ANORITA_HOE
                || item == ModItem.ANORITA_HELMET
                || item == ModItem.ANORITA_CHESTPLATE
                || item == ModItem.ANORITA_LEGGINGS
                || item == ModItem.ANORITA_BOOTS
                || item == ModItem.ANORITA_BRACELET
                || item == ModItem.ANORITA_TRIDENT
                || item == ModItem.ANORITA_SONIC_BOW;
    }

    /** Devuelve {@code true} cuando ya se completó el Paso 29 (o La Cisterna ya fue derrotada). */
    public static boolean isAnoritaForgingUnlocked(@Nullable MinecraftServer server) {
        if (server == null) {
            return true;
        }
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null) {
            return true;
        }
        if (story.getCurrentStep().ordinal() > StoryStep.STOCK_CISTERNA_UTILITIES_TONY.ordinal()) {
            return true;
        }
        DungeonProgressionState dp = DungeonProgressionState.get(server);
        return dp != null && dp.isDungeonCompleted(DungeonStage.CISTERNA);
    }

    /** Devuelve {@code true} si debe bloquearse el resultado de crafteo/herrería de Anorita para este jugador. */
    public static boolean shouldBlockAnoritaCrafting(
            @Nullable MinecraftServer server,
            @Nullable ServerPlayerEntity player,
            @Nullable ItemStack result
    ) {
        if (!isLockedAnoritaResult(result)) {
            return false;
        }
        if (!isAnoritaForgingUnlocked(server)) {
            return true;
        }
        return player != null && StoryDialogueManager.isPlayerInStoryBox(player);
    }

    /** Notifica al jugador (con enfriamiento) que la fusión y forja de Anorita sigue bloqueada. */
    public static void notifyLockedAttempt(@Nullable ServerPlayerEntity player) {
        if (player == null || StoryDialogueManager.isPlayerInStoryBox(player)) {
            return;
        }
        long now = player.getServerWorld().getTime();
        long until = LOCK_NOTICE_UNTIL_TICK.getOrDefault(player.getUuid(), 0L);
        if (now < until && until - now <= 200L) {
            return;
        }
        LOCK_NOTICE_UNTIL_TICK.put(player.getUuid(), now + 40L);
        player.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_NO, SoundCategory.NEUTRAL, 0.85F, 0.92F);
        player.sendMessage(
                Text.literal("Todavía no puedes fundir ni forjar Anorita. Termina primero las indicaciones hasta el Paso 29 (Equipo Táctico con Guardia Tony en Draftea).")
                        .formatted(Formatting.RED),
                false
        );
        player.sendMessage(
                Text.literal("Anorita bloqueada hasta terminar el Paso 29").formatted(Formatting.GOLD),
                true
        );
    }
}
