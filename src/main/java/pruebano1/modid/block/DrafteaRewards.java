package pruebano1.modid.block;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.random.Random;
import pruebano1.modid.ModItem;

import java.util.List;

/** Módulo principal e implementación del sistema. */
public final class DrafteaRewards {

    public record Reward(Item item, int count, int weight) {
        public ItemStack toStack() {
            return new ItemStack(item, count);
        }

        public boolean isRarePrize() {
            return this.weight <= 10;
        }
    }

    public static final List<Reward> REWARDS = List.of(
            // ítem                                  cantidad  peso (total 1000)
            new Reward(Items.EXPERIENCE_BOTTLE,             6,       160),
            new Reward(Items.IRON_INGOT,                    6,       145),
            new Reward(Items.STRING,                        8,       120),
            new Reward(Items.GOLD_INGOT,                    4,       105),
            new Reward(ModItem.TACO_CARNE_ASADA,            2,        70),
            new Reward(ModItem.CAFE_ANDATTI,                2,        65),
            new Reward(ModItem.HOTDOG_VIKINGO,              2,        55),
            new Reward(Items.GOLDEN_APPLE,                  1,        45),
            new Reward(Items.DIAMOND,                       2,        35),
            new Reward(ModItem.SCARLET_INGOT,               2,        30),
            new Reward(ModItem.GOLDEN_HAMBURGUESA,          1,        25),
            new Reward(ModItem.GOLDEN_COCA_COLA_3L,         1,        20),
            new Reward(ModItem.TONY_COIN,                   3,        20),
            // Premios muy raros de habilidades, casino y tótems del mod (105/1000 del pozo)
            new Reward(ModItem.CAJA_MISTERIOSA_DRAFTEA,     1,        10),
            new Reward(ModItem.SHOT_DE_YAKULT,              1,         9),
            new Reward(ModItem.TOKEN_FORNAIT,               2,         9),
            new Reward(ModItem.MEGAFONO,                    1,         8),
            new Reward(ModItem.BOTIQUIN_TACTICO,            1,         8),
            new Reward(ModItem.ANEXADOR,                    1,         7),
            new Reward(ModItem.MANZANA_ESMERALDA,           1,         6),
            new Reward(ModItem.RADAR_ESTRUCTURAS,           1,         6),
            new Reward(ModItem.CAPSULA_RETORNO,             1,         6),
            new Reward(ModItem.PIZZA_CROMICA,               1,         6),
            new Reward(ModItem.GANCHO_IMPULSO,              1,         5),
            // Tótems del mod con probabilidades raras (25/1000 del pozo)
            new Reward(ModItem.NAZITOTEM,                   1,         8),
            new Reward(ModItem.ISRATOTEM,                   1,         6),
            new Reward(ModItem.CUACKTOTEM,                  1,         5),
            new Reward(ModItem.TECLATOTEM,                  1,         3),
            new Reward(ModItem.SIXTOTEM,                    1,         2),
            new Reward(ModItem.LONTOTEM,                    1,         1)
    );

    /** Probabilidad real (%) de que la casa gane y la máquina no suelte nada (la enciclopedia anuncia 25%). */
    public static final int LOSE_CHANCE = 55;
    /** Resultado especial: la casa gana (los rodillos se detienen en 3 ítems distintos). */
    public static final int LOSE = -2;

    private DrafteaRewards() {
    }

    /** Resultado de una tirada: {@link #LOSE} (55%) o el índice de un premio de la tabla. */
    public static int roll(Random random) {
        if (random.nextInt(100) < LOSE_CHANCE) {
            return LOSE;
        }
        return pickIndex(random);
    }

    /** ¿Es un resultado válido (perder o un premio existente)? */
    public static boolean isValidResult(int result) {
        return result == LOSE || (result >= 0 && result < REWARDS.size());
    }

    /**premio al azar*/
    public static int pickIndex(Random random) {
        int total = 0;
        for (Reward reward : REWARDS) {
            total += reward.weight();
        }
        int roll = random.nextInt(total);
        for (int i = 0; i < REWARDS.size(); i++) {
            roll -= REWARDS.get(i).weight();
            if (roll < 0) {
                return i;
            }
        }
        return 0;
    }

    /** Un ítem cualquiera de la tabla (sin pesos), para animar los rodillos mientras giran. */
    public static Item randomDisplayItem(Random random, Item avoid) {
        Item item = REWARDS.get(random.nextInt(REWARDS.size())).item();
        if (item == avoid && REWARDS.size() > 1) {
            item = REWARDS.get(random.nextInt(REWARDS.size())).item();
        }
        return item;
    }
}
