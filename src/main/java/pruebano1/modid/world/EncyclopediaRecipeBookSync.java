package pruebano1.modid.world;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.display.RecipeDisplay;
import net.minecraft.recipe.display.SlotDisplay;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.network.ServerRecipeBook;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.client.encyclopedia.EncyclopediaCategory;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry;
import pruebano1.modid.client.encyclopedia.EncyclopediaRegistry;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Sincroniza las entradas desbloqueadas en la Enciclopedia con el libro verde vanilla de recetas,
 * respetando el bloqueo de Anorita hasta completar el Paso 29 de historia.
 */
public final class EncyclopediaRecipeBookSync {

    private static volatile Map<Item, List<EncyclopediaEntry>> itemToEntriesCache = null;

    private EncyclopediaRecipeBookSync() {
    }

    public static void clearCache() {
        itemToEntriesCache = null;
    }

    public static void syncAll(@Nullable MinecraftServer server) {
        if (server == null) {
            return;
        }
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            syncForPlayer(player);
        }
    }

    public static void syncForPlayer(@Nullable ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        DungeonProgressionState prog = DungeonProgressionState.get(server);
        if (prog == null) {
            return;
        }

        ServerRecipeBook book = player.getRecipeBook();
        boolean anoritaUnlocked = AnoritaCraftLockHelper.isAnoritaForgingUnlocked(server);
        UUID playerUuid = player.getUuid();
        List<RecipeEntry<?>> toUnlock = new ArrayList<>();

        for (RecipeEntry<?> recipeEntry : server.getRecipeManager().values()) {
            if (!Prueba_no1.MOD_ID.equals(recipeEntry.id().getValue().getNamespace())) {
                continue;
            }
            if (book.isUnlocked(recipeEntry.id())) {
                continue;
            }

            ItemStack resultStack = extractResultStack(recipeEntry);
            if (resultStack.isEmpty()) {
                continue;
            }
            if (!anoritaUnlocked && AnoritaCraftLockHelper.isLockedAnoritaResult(resultStack)) {
                continue;
            }

            Item resultItem = resultStack.getItem();
            List<EncyclopediaEntry> linked = getEntriesForItem(resultItem);
            if (linked.isEmpty()) {
                EncyclopediaEntry direct = EncyclopediaRegistry.getByItem(resultItem);
                if (direct != null) {
                    linked = List.of(direct);
                }
            }

            if (linked.isEmpty()) {
                continue;
            }

            boolean unlocked = false;
            for (EncyclopediaEntry enc : linked) {
                if (isEntryUnlockedForPlayer(prog, playerUuid, enc)) {
                    unlocked = true;
                    break;
                }
            }
            if (unlocked) {
                toUnlock.add(recipeEntry);
            }
        }

        if (!toUnlock.isEmpty()) {
            book.unlockRecipes(toUnlock, player);
        }
    }

    private static boolean isEntryUnlockedForPlayer(
            DungeonProgressionState prog,
            @Nullable UUID playerUuid,
            @Nullable EncyclopediaEntry entry
    ) {
        if (entry == null) {
            return false;
        }
        if (prog.isEntryDiscoveredForPlayer(playerUuid, entry.getId())) {
            return true;
        }
        if (entry.isHiddenUntilDiscovered()) {
            return false;
        }
        DungeonStage stage = entry.getStage();
        return stage == null || prog.isStageBriefed(stage) || prog.isDungeonCompleted(stage);
    }

    private static ItemStack extractResultStack(RecipeEntry<?> recipeEntry) {
        for (RecipeDisplay display : recipeEntry.value().getDisplays()) {
            if (display == null) {
                continue;
            }
            SlotDisplay result = display.result();
            if (result instanceof SlotDisplay.StackSlotDisplay stackDisp) {
                ItemStack stack = stackDisp.stack();
                if (!stack.isEmpty()) {
                    return stack;
                }
            } else if (result instanceof SlotDisplay.ItemSlotDisplay itemDisp) {
                ItemStack stack = new ItemStack(itemDisp.item());
                if (!stack.isEmpty()) {
                    return stack;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    private static List<EncyclopediaEntry> getEntriesForItem(@Nullable Item item) {
        if (item == null || item == Items.AIR) {
            return List.of();
        }
        Map<Item, List<EncyclopediaEntry>> map = itemToEntriesCache;
        if (map == null) {
            map = buildItemIndex();
            itemToEntriesCache = map;
        }
        return map.getOrDefault(item, List.of());
    }

    private static synchronized Map<Item, List<EncyclopediaEntry>> buildItemIndex() {
        Map<Item, List<EncyclopediaEntry>> existing = itemToEntriesCache;
        if (existing != null) {
            return existing;
        }
        Map<Item, List<EncyclopediaEntry>> map = new HashMap<>();
        for (EncyclopediaEntry entry : EncyclopediaRegistry.getEntries()) {
            if (entry.isEntityEntry()
                    || entry.getCategory() == EncyclopediaCategory.STRUCTURES
                    || entry.belongsTo(EncyclopediaCategory.STRUCTURES)) {
                continue;
            }
            if (!entry.isDynamicIcon()) {
                ItemStack icon = entry.getIcon();
                if (!icon.isEmpty() && icon.getItem() != Items.AIR) {
                    addUnique(map, icon.getItem(), entry);
                }
            }
            for (EncyclopediaEntry.ObtainingMethod method : entry.getObtainingMethods()) {
                if (method == null || method.type() == EncyclopediaEntry.ObtainingType.INFO) {
                    continue;
                }
                EncyclopediaEntry.SlotRef out = method.output();
                if (out == null || out.isDynamic()) {
                    continue;
                }
                ItemStack outStack = out.getStack();
                if (!outStack.isEmpty() && outStack.getItem() != Items.AIR) {
                    addUnique(map, outStack.getItem(), entry);
                }
            }
        }
        return Map.copyOf(map);
    }

    private static void addUnique(Map<Item, List<EncyclopediaEntry>> map, Item item, EncyclopediaEntry entry) {
        List<EncyclopediaEntry> list = map.computeIfAbsent(item, ignored -> new ArrayList<>(1));
        if (!list.contains(entry)) {
            list.add(entry);
        }
    }
}
