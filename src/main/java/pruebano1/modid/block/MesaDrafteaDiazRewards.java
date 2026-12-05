package pruebano1.modid.block;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentLevelEntry;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.EnchantmentTags;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;

import java.util.List;

/** Módulo principal e implementación del sistema. */
public final class MesaDrafteaDiazRewards {

    /** Módulo principal e implementación del sistema. */
    public record Bet(Item item, int count, int tier) {
    }

    /**Premio (más peso = sale más dentro de su categoría)*/
    public record Reward(Item item, int count, int weight) {
    }

    public static final List<Bet> BETS = List.of(
            // Nivel 0(75% de perder)
            new Bet(Items.COAL, 16, 0),
            new Bet(Items.COPPER_INGOT, 16, 0),
            new Bet(Items.REDSTONE, 16, 0),
            new Bet(Items.LAPIS_LAZULI, 16, 0),
            new Bet(Items.QUARTZ, 12, 0),
            // Nivel 1(65% de perder)
            new Bet(Items.IRON_INGOT, 8, 1),
            new Bet(Items.GOLD_INGOT, 6, 1),
            // Nivel 2(55% de perder)
            new Bet(Items.EMERALD, 3, 2),
            new Bet(Items.DIAMOND, 2, 2),
            new Bet(ModItem.SCARLET_INGOT, 2, 2),
            // Nivel 3(15% de perder)
            new Bet(Items.NETHERITE_INGOT, 1, 3)
    );

    /** Probabilidad de que la casa gane y no salga nada, por nivel de la apuesta*/
    public static final int[] LOSE_CHANCE = {75, 65, 55, 15};

    /** Método auxiliar del módulo. */
    public static final int[][] CATEGORY_WEIGHTS = {
            {90, 9, 1},
            {70, 27, 3},
            {45, 45, 10},
            {20, 55, 25}
    };

    public static final List<Reward> BASIC = List.of(
            new Reward(Items.GOLDEN_CARROT, 8, 10),
            new Reward(Items.ENDER_PEARL, 4, 10),
            new Reward(Items.EXPERIENCE_BOTTLE, 8, 10),
            new Reward(Items.SPECTRAL_ARROW, 16, 10),
            new Reward(ModItem.TONY_COIN, 2, 10),
            new Reward(ModItem.TACO_CARNE_ASADA, 3, 10),
            new Reward(ModItem.CAFE_ANDATTI, 2, 10),
            new Reward(ModItem.CHOCOLATE_DEL_BIENESTAR, 2, 8),
            new Reward(ModItem.BOLIVAR_VENEZOLANO, 4, 8)
    );

    /** el libro encantado lleva un encantamiento aleatorio (sin maldiciones)*/
    public static final List<Reward> MEDIUM = List.of(
            new Reward(Items.GOLDEN_APPLE, 2, 12),
            new Reward(Items.ENCHANTED_BOOK, 1, 12),
            new Reward(Items.SADDLE, 1, 12),
            new Reward(Items.NAME_TAG, 1, 12),
            new Reward(Items.FIREWORK_ROCKET, 16, 12),
            new Reward(ModItem.SCARLET_INGOT, 3, 10),
            new Reward(ModItem.TONY_COIN, 5, 10),
            new Reward(ModItem.GOLDEN_HAMBURGUESA, 2, 10),
            new Reward(ModItem.GOLDEN_MANGO, 2, 10),
            new Reward(ModItem.GOLDEN_COCA_COLA_3L, 1, 8),
            new Reward(ModItem.CAJA_MISTERIOSA_DRAFTEA, 1, 4),
            new Reward(ModItem.SHOT_DE_YAKULT, 1, 2),
            new Reward(ModItem.TOKEN_FORNAIT, 2, 2),
            new Reward(ModItem.ANEXADOR, 1, 2),
            new Reward(ModItem.MEGAFONO, 1, 2),
            new Reward(ModItem.BOTIQUIN_TACTICO, 1, 2),
            new Reward(ModItem.NAZITOTEM, 1, 2),
            new Reward(ModItem.ISRATOTEM, 1, 1)
    );

    public static final List<Reward> HIGH = List.of(
            new Reward(Items.TOTEM_OF_UNDYING, 1, 8),
            new Reward(Items.ENCHANTED_GOLDEN_APPLE, 1, 8),
            new Reward(Items.TRIDENT, 1, 8),
            new Reward(ModItem.CAJA_MISTERIOSA_DRAFTEA, 2, 6),
            new Reward(ModItem.PIZZA_CROMICA, 2, 6),
            new Reward(ModItem.GOLDEN_CHOCOLATE_DEL_BIENESTAR, 2, 6),
            new Reward(ModItem.HEAT_DIAMOND, 2, 5),
            new Reward(ModItem.TONY_COIN, 12, 5),
            new Reward(ModItem.RADAR_ESTRUCTURAS, 1, 2),
            new Reward(ModItem.CAPSULA_RETORNO, 1, 2),
            new Reward(ModItem.GANCHO_IMPULSO, 1, 2),
            new Reward(ModItem.MANZANA_ESMERALDA, 1, 2),
            new Reward(ModItem.ISRATOTEM, 1, 3),
            new Reward(ModItem.CUACKTOTEM, 1, 2),
            new Reward(ModItem.TECLATOTEM, 1, 2),
            new Reward(ModItem.SIXTOTEM, 1, 1),
            new Reward(ModItem.LONTOTEM, 1, 1)
    );

    /** Categoría que devuelve {@link #roll}: -1 = perdiste, 0 = básico, 1 = medio, 2 = alto. */
    public static final int LOSE = -1;
    public static final int CATEGORY_HIGH = 2;

    public static boolean isBigPrize(int category, Item item) {
        if (category == CATEGORY_HIGH) {
            return true;
        }
        return item == ModItem.NAZITOTEM
                || item == ModItem.ISRATOTEM
                || item == ModItem.CUACKTOTEM
                || item == ModItem.TECLATOTEM
                || item == ModItem.SIXTOTEM
                || item == ModItem.LONTOTEM
                || item == ModItem.CAJA_MISTERIOSA_DRAFTEA;
    }

    private MesaDrafteaDiazRewards() {
    }

    public static @Nullable Bet findBet(ItemStack stack) {
        for (Bet bet : BETS) {
            if (stack.isOf(bet.item())) {
                return bet;
            }
        }
        return null;
    }

    /** Decide el resultado de una apuesta del nivel indicado: LOSE o la categoría del premio. */
    public static int roll(int tier, Random random) {
        tier = Math.clamp(tier, 0, LOSE_CHANCE.length - 1);
        if (random.nextInt(100) < LOSE_CHANCE[tier]) {
            return LOSE;
        }
        int[] weights = CATEGORY_WEIGHTS[tier];
        int total = 0;
        for (int w : weights) {
            total += w;
        }
        int pick = random.nextInt(total);
        for (int i = 0; i < weights.length; i++) {
            pick -= weights[i];
            if (pick < 0) {
                return i;
            }
        }
        return 0;
    }

    /** Crea el objeto de premio de la categoría indicada. */
    public static ItemStack createPrize(int category, World world, Random random) {
        List<Reward> pool = switch (category) {
            case 2 -> HIGH;
            case 1 -> MEDIUM;
            default -> BASIC;
        };
        int total = 0;
        for (Reward r : pool) {
            total += r.weight();
        }
        int pick = random.nextInt(Math.max(1, total));
        Reward chosen = pool.get(0);
        for (Reward r : pool) {
            pick -= r.weight();
            if (pick < 0) {
                chosen = r;
                break;
            }
        }
        if (chosen.item() == Items.ENCHANTED_BOOK) {
            return randomEnchantedBook(world, random);
        }
        return new ItemStack(chosen.item(), chosen.count());
    }

    private static ItemStack randomEnchantedBook(World world, Random random) {
        Registry<Enchantment> registry = world.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT);
        List<RegistryEntry.Reference<Enchantment>> options = registry.streamEntries()
                .filter(entry -> !entry.isIn(EnchantmentTags.CURSE))
                .toList();
        if (options.isEmpty()) {
            return new ItemStack(Items.BOOK);
        }
        RegistryEntry.Reference<Enchantment> entry = options.get(random.nextInt(options.size()));
        int level = 1 + random.nextInt(Math.max(1, entry.value().getMaxLevel()));
        return EnchantmentHelper.getEnchantedBookWith(new EnchantmentLevelEntry(entry, level));
    }
}
