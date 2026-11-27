package pruebano1.modid.world;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Catálogo oficial de misiones diarias en tiempo real (vida real).
 * Cada misión es independiente por jugador y se asigna al azar cuando el administrador
 * activa un nuevo día mediante /misiondiaria.
 */
public final class DailyMissionCatalog {

    public enum Category {
        COMBAT,
        MINING,
        FARMING,
        EXPLORATION
    }

    public record DailyMissionDef(
            String id,
            Category category,
            int minTarget,
            int maxTarget,
            int step,
            Item iconItem,
            int minCompletedDungeons
    ) {
        public String titleKey() {
            return "daily_mission.prueba_no1.type." + this.id + ".title";
        }

        public String descKey() {
            return "daily_mission.prueba_no1.type." + this.id + ".desc";
        }

        public ItemStack createIconStack() {
            return new ItemStack(this.iconItem);
        }
    }

    private static final List<DailyMissionDef> ALL = List.of(
            new DailyMissionDef("kill_hostiles", Category.COMBAT, 20, 40, 5, Items.IRON_SWORD, 0),
            new DailyMissionDef("kill_undead", Category.COMBAT, 18, 32, 2, Items.BONE, 0),
            new DailyMissionDef("kill_creepers", Category.COMBAT, 8, 15, 1, Items.GUNPOWDER, 0),
            new DailyMissionDef("kill_spiders", Category.COMBAT, 12, 22, 2, Items.SPIDER_EYE, 0),
            new DailyMissionDef("deal_hostile_damage", Category.COMBAT, 250, 500, 50, ModItem.SCARLET_SWORD, 0),
            new DailyMissionDef("ranged_hits", Category.COMBAT, 12, 24, 2, Items.BOW, 0),
            new DailyMissionDef("mine_ores", Category.MINING, 14, 28, 2, Items.DIAMOND_PICKAXE, 0),
            new DailyMissionDef("mine_stone", Category.MINING, 80, 160, 20, Items.IRON_PICKAXE, 0),
            new DailyMissionDef("chop_logs", Category.FARMING, 32, 64, 8, Items.IRON_AXE, 0),
            new DailyMissionDef("harvest_crops", Category.FARMING, 20, 40, 5, Items.WHEAT, 0),
            new DailyMissionDef("travel_blocks", Category.EXPLORATION, 1200, 2400, 200, Items.LEATHER_BOOTS, 0),
            new DailyMissionDef("catch_fish", Category.EXPLORATION, 5, 10, 1, Items.FISHING_ROD, 0),
            new DailyMissionDef("breed_animals", Category.FARMING, 4, 8, 2, Items.GOLDEN_CARROT, 0),
            new DailyMissionDef("kill_nether_mobs", Category.COMBAT, 12, 22, 2, ModItem.FIRE_BALL, 1),
            new DailyMissionDef("kill_endermen", Category.COMBAT, 10, 18, 2, Items.ENDER_PEARL, 2)
    );

    private static final Map<String, DailyMissionDef> BY_ID = new LinkedHashMap<>();

    static {
        for (DailyMissionDef def : ALL) {
            BY_ID.put(def.id(), def);
        }
    }

    private DailyMissionCatalog() {
    }

    public static List<DailyMissionDef> all() {
        return ALL;
    }

    @Nullable
    public static DailyMissionDef byId(@Nullable String id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static List<DailyMissionDef> eligibleForStageCount(int completedDungeonsCount) {
        List<DailyMissionDef> list = new ArrayList<>();
        for (DailyMissionDef def : ALL) {
            if (completedDungeonsCount >= def.minCompletedDungeons()) {
                list.add(def);
            }
        }
        return list;
    }
}
