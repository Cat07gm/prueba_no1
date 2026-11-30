package pruebano1.modid.item;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;

import java.util.List;

/**
 * Identificadores y utilidades para los 6 Objetos Especiales y el Título TOP 1 de Reynosa Tamaulipas.
 */
public final class Top1SpecialItemHelper {

    public static final Identifier TOOLTIP_STYLE_ID = Identifier.of(Prueba_no1.MOD_ID, "top1_reynosa");

    public static final String KEY_MILOFANS = "milofans";
    public static final String KEY_GTA6_FISICO = "gta6_fisico";
    public static final String KEY_PORMHUB = "pormhub";
    public static final String KEY_MOTO_DE_ROQUE = "moto_de_roque";
    public static final String KEY_SIXSEVEN = "sixseven";
    public static final String KEY_TOKEN_PIRATA = "token_pirata";

    public static final List<String> ORDERED_OBJECT_KEYS = List.of(
            KEY_MILOFANS,
            KEY_GTA6_FISICO,
            KEY_PORMHUB,
            KEY_MOTO_DE_ROQUE,
            KEY_SIXSEVEN,
            KEY_TOKEN_PIRATA
    );

    private Top1SpecialItemHelper() {
    }

    public static boolean isTop1SpecialItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        return item == ModItem.MILOFANS
                || item == ModItem.GTA6_FISICO
                || item == ModItem.PORMHUB
                || item == ModItem.MOTO_DE_ROQUE
                || item == ModItem.SIXSEVEN
                || item == ModItem.TOKEN_PIRATA
                || item == ModItem.TITULO_TOP1_REYNOSA;
    }

    public static String getSpecialObjectKey(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "";
        }
        Item item = stack.getItem();
        if (item == ModItem.MILOFANS) return KEY_MILOFANS;
        if (item == ModItem.GTA6_FISICO) return KEY_GTA6_FISICO;
        if (item == ModItem.PORMHUB) return KEY_PORMHUB;
        if (item == ModItem.MOTO_DE_ROQUE) return KEY_MOTO_DE_ROQUE;
        if (item == ModItem.SIXSEVEN) return KEY_SIXSEVEN;
        if (item == ModItem.TOKEN_PIRATA) return KEY_TOKEN_PIRATA;
        return "";
    }

    public static Item itemForKey(String key) {
        return switch (key) {
            case KEY_MILOFANS -> ModItem.MILOFANS;
            case KEY_GTA6_FISICO -> ModItem.GTA6_FISICO;
            case KEY_PORMHUB -> ModItem.PORMHUB;
            case KEY_MOTO_DE_ROQUE -> ModItem.MOTO_DE_ROQUE;
            case KEY_SIXSEVEN -> ModItem.SIXSEVEN;
            case KEY_TOKEN_PIRATA -> ModItem.TOKEN_PIRATA;
            default -> ModItem.TITULO_TOP1_REYNOSA;
        };
    }
}
