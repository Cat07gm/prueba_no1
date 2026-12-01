package pruebano1.modid.client;

import net.minecraft.item.ItemStack;

/** Módulo principal e implementación del sistema. */
public final class PocketTotemClientCache {

    private static ItemStack recentPocketTotem = ItemStack.EMPTY;
    private static long expiresAtMs = 0L;

    private PocketTotemClientCache() {
    }

    public static void record(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        recentPocketTotem = stack.copy();
        expiresAtMs = System.currentTimeMillis() + 1500L;
    }

    public static ItemStack consumeRecent() {
        if (recentPocketTotem.isEmpty() || System.currentTimeMillis() > expiresAtMs) {
            recentPocketTotem = ItemStack.EMPTY;
            expiresAtMs = 0L;
            return ItemStack.EMPTY;
        }
        ItemStack result = recentPocketTotem.copy();
        recentPocketTotem = ItemStack.EMPTY;
        expiresAtMs = 0L;
        return result;
    }

    public static void clear() {
        recentPocketTotem = ItemStack.EMPTY;
        expiresAtMs = 0L;
    }
}
