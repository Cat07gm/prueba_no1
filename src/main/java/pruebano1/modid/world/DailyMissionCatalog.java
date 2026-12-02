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

/** Módulo principal e implementación del sistema. */
public final class DailyMissionCatalog {

    public enum Category {
        COMBAT,
        MINING,
        FARMING,
        EXPLORATION,
        JOKE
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

        public boolean isJoke() {
            return this.category == Category.JOKE;
        }
    }

    private static final List<DailyMissionDef> NORMAL = List.of(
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

    private static final List<DailyMissionDef> JOKES = List.of(
            new DailyMissionDef("joke_hazte_gei", Category.JOKE, 1, 1, 1, Items.PINK_TULIP, 0),
            new DailyMissionDef("joke_milofan", Category.JOKE, 1, 1, 1, ModItem.MILOFANS, 0),
            new DailyMissionDef("joke_ewe_no_nada", Category.JOKE, 1, 1, 1, Items.PAPER, 0),
            new DailyMissionDef("joke_gei", Category.JOKE, 1, 1, 1, Items.MAGENTA_DYE, 0),
            new DailyMissionDef("joke_omosapien", Category.JOKE, 1, 1, 1, Items.PLAYER_HEAD, 0),
            new DailyMissionDef("joke_ia_modelo", Category.JOKE, 1, 1, 1, Items.COMPARATOR, 0)
    );

    private static final List<DailyMissionDef> ALL;
    private static final Map<String, DailyMissionDef> BY_ID = new LinkedHashMap<>();

    static {
        List<DailyMissionDef> combined = new ArrayList<>(NORMAL.size() + JOKES.size());
        combined.addAll(NORMAL);
        combined.addAll(JOKES);
        ALL = List.copyOf(combined);
        for (DailyMissionDef def : ALL) {
            BY_ID.put(def.id(), def);
        }
    }

    private DailyMissionCatalog() {
    }

    public static List<DailyMissionDef> all() {
        return ALL;
    }

    public static List<DailyMissionDef> normalMissions() {
        return NORMAL;
    }

    public static List<DailyMissionDef> jokeMissions() {
        return JOKES;
    }

    @Nullable
    public static DailyMissionDef byId(@Nullable String id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static List<DailyMissionDef> eligibleForStageCount(int completedDungeonsCount) {
        List<DailyMissionDef> list = new ArrayList<>();
        for (DailyMissionDef def : NORMAL) {
            if (completedDungeonsCount >= def.minCompletedDungeons()) {
                list.add(def);
            }
        }
        return list;
    }
}
