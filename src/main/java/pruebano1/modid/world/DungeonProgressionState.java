package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.network.DungeonProgressionPayload;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class DungeonProgressionState extends PersistentState {

    private static final String STATE_KEY = Prueba_no1.MOD_ID + "_dungeon_progression";
    public static final String UNLOCK_ALL_ENTRIES_TOKEN = "*";

    public static final List<String> DISCOVERABLE_ENTITY_IDS = List.of(
            "entity_pibble",
            "entity_valii_uwu",
            "entity_jefri_penstein",
            "entity_jose_torres",
            "entity_gusgri",
            "entity_tia_kari",
            "entity_carlita",
            "entity_grupo_firme",
            "entity_charlie_kirk",
            "entity_donald_trump",
            "entity_palacio_abanderado",
            "entity_palacio_servidor_nacion",
            "entity_palacio_vocero_mananera",
            "entity_palacio_granadero",
            "entity_amlo",
            "entity_claudia_sheinbaum",
            "entity_white_house_guard_pistol",
            "entity_white_house_guard_rifle",
            "entity_white_house_guard_bazooka",
            "entity_pi_didi",
            "entity_yostin_biber",
            "entity_vitor_jugo",
            "entity_fer_ovilla",
            "entity_valentina_prieta",
            "entity_tony_fase1",
            "entity_tony_fase2",
            "entity_tony_fase3",
            "entity_dama_del_abismo",
            "entity_nina_fubolita",
            "entity_nina_futbolista",
            "entity_cisterna_hooded_molotov",
            "entity_cisterna_hooded_sign",
            "entity_cisterna_hooded_gas",
            "entity_cisterna_hooded_bloated",
            "entity_feminista",
            "entity_betito",
            "entity_chapito",
            "entity_maduro",
            "entity_pi_didi_prisionero",
            "entity_anti_lon_terry",
            "entity_roque",
            "entity_churrumais",
            "entity_ziox",
            "entity_charlie_kirk_ally",
            "entity_amlo_ally",
            "entity_hipler",
            "entity_end_whale"
    );

    public static final List<String> ALL_DISCOVERABLE_ENTRY_IDS = List.of(
            "lupa",
            "scarlet_ingot",
            "scarlet_ore",
            "raw_scarlet",
            "deepslate_scarlet_ore",
            "scarlet_block",
            "scarlet_sword",
            "scarlet_pickaxe",
            "scarlet_axe",
            "scarlet_shovel",
            "scarlet_hoe",
            "scarlet_helmet",
            "scarlet_chestplate",
            "scarlet_leggings",
            "scarlet_boots",
            "fire_ball",
            "heat_diamond",
            "jotwils_upgrade_smithing_template",
            "jotwils_scarlet_sword",
            "jotwils_scarlet_pickaxe",
            "jotwils_scarlet_axe",
            "jotwils_scarlet_shovel",
            "jotwils_scarlet_hoe",
            "jotwils_scarlet_helmet",
            "jotwils_scarlet_chestplate",
            "jotwils_scarlet_leggings",
            "jotwils_scarlet_boots",
            "refined_scarlet_ingot",
            "refined_scarlet_block",
            "refined_scarlet_upgrade_smithing_template",
            "refined_scarlet_sword",
            "refined_scarlet_pickaxe",
            "refined_scarlet_axe",
            "refined_scarlet_shovel",
            "refined_scarlet_hoe",
            "refined_scarlet_helmet",
            "refined_scarlet_chestplate",
            "refined_scarlet_leggings",
            "refined_scarlet_boots",
            "scarlet_bracelet",
            "golden_scarlet_bracelet",
            "heat_bracelet",
            "refined_scarlet_bracelet",
            "terry_backpack_white",
            "terry_backpack_cyan",
            "terry_backpack_purple",
            "terry_backpack_gold",
            "nazitotem",
            "isratotem",
            "cuacktotem",
            "sixtotem",
            "lontotem",
            "jefri_mailbox",
            "white_house_mailbox",
            "prime_minister_cartography_table",
            "podcast_cassette",
            "draftea",
            "draftea_light",
            "casino_light",
            "casino_chair",
            "banana",
            "mango",
            "grupo_firme_hat",
            "podcast_headphones",
            "podcast_microphone",
            "mexico_green_shirt",
            "mexico_white_shirt",
            "arrest_warrant",
            "gun_permit",
            "jose_torres_accordion",
            "toalla_kotex",
            "ice_ball",
            "marijuana",
            "tony_coin",
            "shot_de_yakult",
            "anexador",
            "token_fornait",
            "megafono",
            "ruleta_todo_o_nada",
            "death_mural",
            "isla_penstein",
            "draftea_tony_diaz",
            "casa_jose_torres",
            "casa_blanca",
            "palacio_nacional",
            "amlo_statue",
            "casilla_electoral",
            "cabecita_de_algodon",
            "ine",
            "bienestar_card",
            "chocolate_del_bienestar",
            "cisterna",
            "abyss_scroll",
            "molotov_cocktail",
            "abyssal_water_bolt",
            "betito_vomit",
            "soccer_ball",
            "cisterna_hatch",
            "entity_pibble",
            "entity_valii_uwu",
            "entity_jefri_penstein",
            "entity_jose_torres",
            "entity_gusgri",
            "entity_tia_kari",
            "entity_carlita",
            "entity_grupo_firme",
            "entity_charlie_kirk",
            "entity_donald_trump",
            "entity_palacio_abanderado",
            "entity_palacio_servidor_nacion",
            "entity_palacio_vocero_mananera",
            "entity_palacio_granadero",
            "entity_amlo",
            "entity_claudia_sheinbaum",
            "entity_white_house_guard_pistol",
            "entity_white_house_guard_rifle",
            "entity_white_house_guard_bazooka",
            "entity_pi_didi",
            "entity_yostin_biber",
            "entity_vitor_jugo",
            "entity_fer_ovilla",
            "entity_valentina_prieta",
            "entity_tony_fase1",
            "entity_tony_fase2",
            "entity_tony_fase3",
            "entity_dama_del_abismo",
            "entity_nina_fubolita",
            "entity_nina_futbolista",
            "entity_cisterna_hooded_molotov",
            "entity_cisterna_hooded_sign",
            "entity_cisterna_hooded_gas",
            "entity_cisterna_hooded_bloated",
            "entity_feminista",
            "entity_betito",
            "anti_glitch_block",
            "anti_error_core",
            "anti_corrupted_void",
            "anti_force_field",
            "dolar_estadounidense",
            "bolivar_venezolano",
            "salariado_minimo",
            "jade_volcanico_ore",
            "deepslate_jade_volcanico_ore",
            "jade_volcanico",
            "salario_imperial_ingot",
            "salario_imperial_block",
            "salario_imperial_upgrade_smithing_template",
            "salario_imperial_sword",
            "salario_imperial_pickaxe",
            "salario_imperial_axe",
            "salario_imperial_shovel",
            "salario_imperial_hoe",
            "salario_imperial_helmet",
            "salario_imperial_chestplate",
            "salario_imperial_leggings",
            "salario_imperial_boots",
            "salario_imperial_bracelet",
            "anorita_ore",
            "raw_anorita",
            "anorita_ingot",
            "anorita_block",
            "anorita_upgrade_smithing_template",
            "anorita_sword",
            "anorita_pickaxe",
            "anorita_axe",
            "anorita_shovel",
            "anorita_hoe",
            "anorita_helmet",
            "anorita_chestplate",
            "anorita_leggings",
            "anorita_boots",
            "anorita_bracelet",
            "residuo_betito",
            "esencia_buscadora",
            "nucleo_hidrostatico",
            "fulgurite_block",
            "fulgurita_electrica",
            "astralita_ore",
            "raw_astralita",
            "astralita_cromica_ingot",
            "astralita_cromica_block",
            "astralita_cromica_upgrade_smithing_template",
            "astralita_cromica_sword",
            "astralita_cromica_pickaxe",
            "astralita_cromica_axe",
            "astralita_cromica_shovel",
            "astralita_cromica_hoe",
            "astralita_cromica_helmet",
            "astralita_cromica_chestplate",
            "astralita_cromica_leggings",
            "astralita_cromica_boots",
            "astralita_cromica_bracelet",
            "banana_jade_volcanica",
            "golden_mango",
            "hamburguesa",
            "golden_hamburguesa",
            "golden_chocolate_del_bienestar",
            "kilo_de_tortillas",
            "golden_kilo_de_tortillas",
            "coca_cola_3l",
            "golden_coca_cola_3l",
            "entity_chapito",
            "entity_maduro",
            "entity_pi_didi_prisionero",
            "lon_terry_mask",
            "scarty",
            "entity_anti_lon_terry",
            "anti_lon_terry_dungeon",
            "entity_roque",
            "entity_churrumais",
            "entity_ziox",
            "entity_charlie_kirk_ally",
            "entity_amlo_ally",
            "milofans",
            "gta6_fisico",
            "pormhub",
            "moto_de_roque",
            "sixseven",
            "token_pirata",
            "titulo_top1_reynosa",
            "mercancia",
            "marijuana_infused_food",
            "disco_de_platino",
            "entity_hipler",
            "mazi_military_bases",
            "teclatotem",
            "baliza_terry",
            "brecha_glitch",
            "expediente_cifrado_mazi",
            "credencial_diplomatica",
            "kit_tuneo_moto",
            "palm_log",
            "palm_planks",
            "palm_leaves",
            "palm_sapling",
            "coconut_block",
            "mango_log",
            "mango_planks",
            "mango_leaves",
            "mango_sapling",
            "banana_log",
            "banana_planks",
            "banana_leaves",
            "banana_sapling",
            "aguacate_log",
            "aguacate_planks",
            "aguacate_leaves",
            "aguacate_sapling",
            "agua_de_coco",
            "aguacate",
            "limon",
            "hotdog_vikingo",
            "papas_fritas",
            "rebanada_pizza",
            "galleta_rellena",
            "dona_glaseada",
            "sopa_maruchan",
            "cafe_andatti",
            "refresco_lata",
            "brocheta_asada",
            "taco_carne_asada",
            "taco_al_pastor",
            "taco_de_birria",
            "taco_de_suadero",
            "manzana_esmeralda",
            "botiquin_tactico",
            "capsula_retorno",
            "corazon_de_piedra",
            "gancho_impulso",
            "radar_estructuras",
            "caja_misteriosa_draftea",
            "oxxo_food_shelf",
            "oxxo_cooler",
            "entity_cajero_oxxo",
            "entity_el_taquero",
            "entity_israelita",
            "entity_netanyahu",
            "entity_mazi_pillager",
            "entity_mazi_vindicator",
            "entity_shadow_zombie",
            "entity_shadow_skeleton",
            "entity_shadow_spider",
            "entity_shadow_creeper",
            "entity_shadow_enderman",
            "entity_shadow_witch",
            "entity_shadow_zombie_villager",
            "entity_shadow_drowned",
            "entity_shadow_husk",
            "entity_shadow_stray",
            "entity_shadow_bogged",
            "entity_shadow_cave_spider",
            "oxxo_store",
            "taqueria_urbana",
            "lobby_tower",
            "aldeas_israelitas",
            "mazi_watchtower_base",
            "mazi_armored_barracks",
            "mazi_mercancia_depot",
            "mionlir",
            "scarlet_bow",
            "jotwils_acoustic_bow",
            "presidential_sniper_bow",
            "salario_imperial_bow",
            "anorita_sonic_bow",
            "astralita_anti_bow",
            "entity_end_whale",
            "anti_jefri_penstein",
            "anti_jose_torres",
            "anti_charlie_kirk",
            "anti_donald_trump",
            "anti_claudia_sheinbaum",
            "anti_dama_del_abismo"
    );

    public static final Set<String> ALL_DISCOVERABLE_ENTRY_SET = Set.copyOf(ALL_DISCOVERABLE_ENTRY_IDS);

    public static final List<String> EXPLORATION_ENTRY_IDS = List.of(
            "palm_log",
            "palm_planks",
            "palm_leaves",
            "palm_sapling",
            "coconut_block",
            "mango_log",
            "mango_planks",
            "mango_leaves",
            "mango_sapling",
            "banana_log",
            "banana_planks",
            "banana_leaves",
            "banana_sapling",
            "aguacate_log",
            "aguacate_planks",
            "aguacate_leaves",
            "aguacate_sapling",
            "agua_de_coco",
            "aguacate",
            "limon",
            "hotdog_vikingo",
            "papas_fritas",
            "rebanada_pizza",
            "galleta_rellena",
            "dona_glaseada",
            "sopa_maruchan",
            "cafe_andatti",
            "refresco_lata",
            "brocheta_asada",
            "taco_carne_asada",
            "taco_al_pastor",
            "taco_de_birria",
            "taco_de_suadero",
            "manzana_esmeralda",
            "botiquin_tactico",
            "capsula_retorno",
            "corazon_de_piedra",
            "gancho_impulso",
            "radar_estructuras",
            "caja_misteriosa_draftea",
            "oxxo_food_shelf",
            "oxxo_cooler",
            "entity_cajero_oxxo",
            "entity_el_taquero",
            "entity_israelita",
            "entity_netanyahu",
            "entity_mazi_pillager",
            "entity_mazi_vindicator",
            "entity_hipler",
            "entity_shadow_zombie",
            "entity_shadow_skeleton",
            "entity_shadow_spider",
            "entity_shadow_creeper",
            "entity_shadow_enderman",
            "entity_shadow_witch",
            "entity_shadow_zombie_villager",
            "entity_shadow_drowned",
            "entity_shadow_husk",
            "entity_shadow_stray",
            "entity_shadow_bogged",
            "entity_shadow_cave_spider",
            "oxxo_store",
            "taqueria_urbana",
            "mazi_military_bases"
    );

    public static final Set<String> EXPLORATION_ENTRY_SET = Set.copyOf(EXPLORATION_ENTRY_IDS);

    public enum DungeonStage {
        ISLA_PENSTEIN("isla_penstein", "Isla Penstein", "Jefri Penstein"),
        CASA_JOSE_TORRES("casa_jose_torres", "Casa de José Torres", "José Torres"),
        CASA_BLANCA("casa_blanca", "La Casa Blanca", "Charlie Kirk"),
        PALACIO_NACIONAL("palacio_nacional", "El Palacio Nacional", "Claudia Sheinbaum"),
        CISTERNA("cisterna", "La Cisterna", "Debani"),
        ANTI_LON_TERRY("anti_lon_terry", "Zona Anti", "Anti Lon Terry");

        private final String id;
        private final String dungeonDisplayName;
        private final String bossDisplayName;

        DungeonStage(String id, String dungeonDisplayName, String bossDisplayName) {
            this.id = id;
            this.dungeonDisplayName = dungeonDisplayName;
            this.bossDisplayName = bossDisplayName;
        }

        public String getId() {
            return this.id;
        }

        public String getDungeonDisplayName() {
            return this.dungeonDisplayName;
        }

        public String getBossDisplayName() {
            return this.bossDisplayName;
        }

        @Nullable
        public DungeonStage previous() {
            int idx = this.ordinal();
            return idx > 0 ? values()[idx - 1] : null;
        }

        @Nullable
        public DungeonStage next() {
            int idx = this.ordinal() + 1;
            return idx < values().length ? values()[idx] : null;
        }

        @Nullable
        public static DungeonStage byId(String id) {
            for (DungeonStage stage : values()) {
                if (stage.id.equalsIgnoreCase(id)) {
                    return stage;
                }
            }
            return null;
        }
    }

    private final Set<DungeonStage> completedDungeons = EnumSet.noneOf(DungeonStage.class);
    private final Set<DungeonStage> briefedDungeons = EnumSet.noneOf(DungeonStage.class);
    private final Set<String> defeatedMiniBosses = new HashSet<>();
    private final Set<String> discoveredEntries = new HashSet<>();
    private final Map<UUID, Set<String>> playerDiscoveredEntries = new HashMap<>();

    public static final Type<DungeonProgressionState> TYPE = new Type<>(
            DungeonProgressionState::new,
            DungeonProgressionState::fromNbt,
            null
    );

    public DungeonProgressionState() {
    }

    @Nullable
    public static String bossEntryIdForStage(@Nullable DungeonStage stage) {
        if (stage == null) {
            return null;
        }
        return switch (stage) {
            case ISLA_PENSTEIN -> "entity_jefri_penstein";
            case CASA_JOSE_TORRES -> "entity_jose_torres";
            case CASA_BLANCA -> "entity_charlie_kirk";
            case PALACIO_NACIONAL -> "entity_claudia_sheinbaum";
            case CISTERNA -> "entity_dama_del_abismo";
            case ANTI_LON_TERRY -> "entity_anti_lon_terry";
        };
    }

    public static List<String> entitiesForStage(@Nullable DungeonStage stage) {
        if (stage == null) {
            return List.of();
        }
        return switch (stage) {
            case ISLA_PENSTEIN -> List.of(
                    "entity_jefri_penstein",
                    "entity_pi_didi",
                    "entity_yostin_biber",
                    "entity_vitor_jugo",
                    "entity_fer_ovilla",
                    "entity_valentina_prieta"
            );
            case CASA_JOSE_TORRES -> List.of(
                    "entity_jose_torres",
                    "entity_gusgri",
                    "entity_tia_kari",
                    "entity_carlita",
                    "entity_grupo_firme"
            );
            case CASA_BLANCA -> List.of(
                    "entity_charlie_kirk",
                    "entity_donald_trump",
                    "entity_white_house_guard_pistol",
                    "entity_white_house_guard_rifle",
                    "entity_white_house_guard_bazooka",
                    "entity_chapito",
                    "entity_maduro",
                    "entity_pi_didi_prisionero"
            );
            case PALACIO_NACIONAL -> List.of(
                    "entity_palacio_abanderado",
                    "entity_palacio_servidor_nacion",
                    "entity_palacio_vocero_mananera",
                    "entity_palacio_granadero",
                    "entity_amlo",
                    "entity_claudia_sheinbaum"
            );
            case CISTERNA -> List.of(
                    "entity_dama_del_abismo",
                    "entity_nina_fubolita",
                    "entity_nina_futbolista",
                    "entity_cisterna_hooded_molotov",
                    "entity_cisterna_hooded_sign",
                    "entity_cisterna_hooded_gas",
                    "entity_cisterna_hooded_bloated",
                    "entity_feminista",
                    "entity_betito"
            );
            case ANTI_LON_TERRY -> List.of(
                    "entity_anti_lon_terry",
                    "anti_jefri_penstein",
                    "anti_jose_torres",
                    "anti_charlie_kirk",
                    "anti_donald_trump",
                    "anti_claudia_sheinbaum",
                    "anti_dama_del_abismo"
            );
        };
    }

    private static final Map<String, DungeonStage> STAGE_BY_ENTITY_ID = buildStageByEntityMap();

    private static Map<String, DungeonStage> buildStageByEntityMap() {
        Map<String, DungeonStage> map = new HashMap<>();
        for (DungeonStage stage : DungeonStage.values()) {
            for (String entityId : entitiesForStage(stage)) {
                map.put(entityId, stage);
            }
        }
        return Map.copyOf(map);
    }

    @Nullable
    public static DungeonStage requiredStageForEntity(@Nullable String entryId) {
        if (entryId == null || entryId.isEmpty()) {
            return null;
        }
        return STAGE_BY_ENTITY_ID.get(entryId);
    }

    public static DungeonProgressionState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        DungeonProgressionState state = new DungeonProgressionState();
        if (nbt.contains("CompletedDungeons", NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList("CompletedDungeons", NbtElement.STRING_TYPE);
            for (int i = 0; i < list.size(); i++) {
                DungeonStage stage = DungeonStage.byId(list.getString(i));
                if (stage != null) {
                    state.completedDungeons.add(stage);
                    state.briefedDungeons.add(stage);
                    DungeonStage next = stage.next();
                    if (next != null) {
                        state.briefedDungeons.add(next);
                    }
                }
            }
        }
        boolean hasBriefedKey = nbt.contains("BriefedDungeons", NbtElement.LIST_TYPE);
        if (hasBriefedKey) {
            NbtList briefedList = nbt.getList("BriefedDungeons", NbtElement.STRING_TYPE);
            for (int i = 0; i < briefedList.size(); i++) {
                DungeonStage stage = DungeonStage.byId(briefedList.getString(i));
                if (stage != null) {
                    state.briefedDungeons.add(stage);
                }
            }
        }
        if (nbt.contains("DefeatedMiniBosses", NbtElement.LIST_TYPE)) {
            NbtList miniList = nbt.getList("DefeatedMiniBosses", NbtElement.STRING_TYPE);
            for (int i = 0; i < miniList.size(); i++) {
                String id = miniList.getString(i);
                if (!id.isEmpty()) {
                    state.defeatedMiniBosses.add(id);
                }
            }
        }
        if (nbt.contains("DiscoveredEntries", NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList("DiscoveredEntries", NbtElement.STRING_TYPE);
            for (int i = 0; i < list.size(); i++) {
                String id = list.getString(i);
                if (!id.isEmpty()) {
                    state.discoveredEntries.add(id);
                }
            }
        } else if (nbt.contains("DiscoveredEntities", NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList("DiscoveredEntities", NbtElement.STRING_TYPE);
            for (int i = 0; i < list.size(); i++) {
                String id = list.getString(i);
                if (!id.isEmpty()) {
                    DungeonStage req = requiredStageForEntity(id);
                    if (req == null || state.briefedDungeons.contains(req) || hasBriefedKey) {
                        state.discoveredEntries.add(id);
                    }
                }
            }
        }
        if (nbt.contains("PlayerDiscoveredEntries", NbtElement.COMPOUND_TYPE)) {
            NbtCompound perPlayer = nbt.getCompound("PlayerDiscoveredEntries");
            for (String uuidStr : perPlayer.getKeys()) {
                try {
                    UUID uuid = UUID.fromString(uuidStr);
                    NbtList pList = perPlayer.getList(uuidStr, NbtElement.STRING_TYPE);
                    Set<String> set = new HashSet<>();
                    for (int i = 0; i < pList.size(); i++) {
                        String id = pList.getString(i);
                        if (!id.isEmpty()) {
                            set.add(id);
                        }
                    }
                    if (!set.isEmpty()) {
                        state.playerDiscoveredEntries.put(uuid, set);
                    }
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        NbtList list = new NbtList();
        for (DungeonStage stage : this.completedDungeons) {
            list.add(NbtString.of(stage.getId()));
        }
        nbt.put("CompletedDungeons", list);

        NbtList briefedList = new NbtList();
        for (DungeonStage stage : this.briefedDungeons) {
            briefedList.add(NbtString.of(stage.getId()));
        }
        nbt.put("BriefedDungeons", briefedList);

        NbtList miniList = new NbtList();
        for (String miniId : this.defeatedMiniBosses) {
            miniList.add(NbtString.of(miniId));
        }
        nbt.put("DefeatedMiniBosses", miniList);

        NbtList entriesList = new NbtList();
        for (String entryId : this.discoveredEntries) {
            entriesList.add(NbtString.of(entryId));
        }
        nbt.put("DiscoveredEntries", entriesList);

        NbtCompound perPlayerTag = new NbtCompound();
        for (Map.Entry<UUID, Set<String>> entry : this.playerDiscoveredEntries.entrySet()) {
            Set<String> set = entry.getValue();
            if (set == null || set.isEmpty()) {
                continue;
            }
            NbtList pList = new NbtList();
            for (String entryId : set) {
                pList.add(NbtString.of(entryId));
            }
            perPlayerTag.put(entry.getKey().toString(), pList);
        }
        nbt.put("PlayerDiscoveredEntries", perPlayerTag);
        return nbt;
    }

    @Nullable
    public static synchronized DungeonProgressionState get(MinecraftServer server) {
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return null;
        }
        PersistentStateManager manager = overworld.getPersistentStateManager();
        return manager.getOrCreate(TYPE, STATE_KEY);
    }

    public synchronized boolean isDungeonCompleted(DungeonStage stage) {
        return this.completedDungeons.contains(stage);
    }

    public synchronized boolean isStageBriefed(DungeonStage stage) {
        return this.briefedDungeons.contains(stage);
    }

    public synchronized boolean isMiniBossDefeated(String miniBossEntryId) {
        return this.defeatedMiniBosses.contains(miniBossEntryId);
    }

    public synchronized boolean canDiscoverEntity(String entryId) {
        DungeonStage req = requiredStageForEntity(entryId);
        return req == null || this.briefedDungeons.contains(req) || this.completedDungeons.contains(req);
    }

    public synchronized boolean markCompleted(DungeonStage stage) {
        boolean changed = this.completedDungeons.add(stage);
        if (this.briefedDungeons.add(stage)) {
            changed = true;
        }
        DungeonStage next = stage.next();
        if (next != null && this.briefedDungeons.add(next)) {
            changed = true;
        }
        if (changed) {
            this.markDirty();
        }
        return changed;
    }

    public synchronized boolean markMiniBossDefeated(String miniBossEntryId) {
        if (miniBossEntryId == null || miniBossEntryId.isEmpty()) {
            return false;
        }
        boolean changed = this.defeatedMiniBosses.add(miniBossEntryId);
        if (this.discoveredEntries.add(miniBossEntryId)) {
            changed = true;
        }
        if (changed) {
            this.markDirty();
        }
        return changed;
    }

    @Nullable
    public synchronized DungeonStage getNextActiveStage() {
        for (DungeonStage stage : DungeonStage.values()) {
            if (!this.completedDungeons.contains(stage)) {
                return stage;
            }
        }
        return null;
    }

    public synchronized boolean assignMissionStage(DungeonStage stage) {
        DungeonStage prev = stage.previous();
        if (prev != null && !this.completedDungeons.contains(prev)) {
            return false;
        }
        boolean changed = this.briefedDungeons.add(stage);
        if (changed) {
            this.markDirty();
        }
        return changed;
    }

    public synchronized boolean isEntryDiscovered(String entryId) {
        return this.discoveredEntries.contains(UNLOCK_ALL_ENTRIES_TOKEN)
                || this.discoveredEntries.contains(entryId);
    }

    public synchronized boolean isEntryDiscoveredForPlayer(@Nullable UUID playerUuid, String entryId) {
        if (entryId == null || entryId.isEmpty()) {
            return false;
        }
        if (this.discoveredEntries.contains(UNLOCK_ALL_ENTRIES_TOKEN)
                || this.discoveredEntries.contains(entryId)) {
            return true;
        }
        if (playerUuid == null) {
            return false;
        }
        Set<String> set = this.playerDiscoveredEntries.get(playerUuid);
        return set != null && (set.contains(UNLOCK_ALL_ENTRIES_TOKEN) || set.contains(entryId));
    }

    public synchronized boolean isEntityDiscovered(String entryId) {
        return isEntryDiscovered(entryId);
    }

    public synchronized boolean markEntityDiscovered(String entryId) {
        if (entryId == null || entryId.isEmpty() || !canDiscoverEntity(entryId)) {
            return false;
        }
        if (this.discoveredEntries.add(entryId)) {
            this.markDirty();
            return true;
        }
        return false;
    }

    public synchronized boolean markEntityDiscoveredForPlayer(UUID playerUuid, String entryId) {
        if (playerUuid == null || entryId == null || entryId.isEmpty() || !canDiscoverEntity(entryId)) {
            return false;
        }
        if (this.discoveredEntries.contains(entryId)) {
            return false;
        }
        Set<String> set = this.playerDiscoveredEntries.computeIfAbsent(playerUuid, k -> new HashSet<>());
        if (set.add(entryId)) {
            this.markDirty();
            return true;
        }
        return false;
    }

    public synchronized boolean markEntitiesDiscovered(Collection<String> entryIds) {
        boolean changed = false;
        for (String entryId : entryIds) {
            if (entryId != null && !entryId.isEmpty() && canDiscoverEntity(entryId)
                    && this.discoveredEntries.add(entryId)) {
                changed = true;
            }
        }
        if (changed) {
            this.markDirty();
        }
        return changed;
    }

    public synchronized boolean markEntryDiscoveredForPlayer(UUID playerUuid, String entryId) {
        if (playerUuid == null || entryId == null || entryId.isEmpty()) {
            return false;
        }
        if (this.discoveredEntries.contains(entryId)) {
            return false;
        }
        Set<String> set = this.playerDiscoveredEntries.computeIfAbsent(playerUuid, k -> new HashSet<>());
        if (set.add(entryId)) {
            this.markDirty();
            return true;
        }
        return false;
    }

    public synchronized boolean markEntitiesDiscoveredForPlayer(UUID playerUuid, Collection<String> entryIds) {
        if (playerUuid == null || entryIds == null || entryIds.isEmpty()) {
            return false;
        }
        Set<String> set = this.playerDiscoveredEntries.computeIfAbsent(playerUuid, k -> new HashSet<>());
        boolean changed = false;
        for (String entryId : entryIds) {
            if (entryId != null && !entryId.isEmpty()
                    && !this.discoveredEntries.contains(entryId)
                    && set.add(entryId)) {
                changed = true;
            }
        }
        if (changed) {
            this.markDirty();
        }
        return changed;
    }

    public synchronized boolean forceMarkEntryDiscovered(String entryId) {
        if (entryId == null || entryId.isEmpty()) {
            return false;
        }
        if (this.discoveredEntries.add(entryId)) {
            this.markDirty();
            return true;
        }
        return false;
    }

    public synchronized boolean forceMarkEntityDiscovered(String entryId) {
        return forceMarkEntryDiscovered(entryId);
    }

    public synchronized boolean forceMarkEntitiesDiscovered(Collection<String> entryIds) {
        boolean changed = false;
        for (String entryId : entryIds) {
            if (entryId != null && !entryId.isEmpty() && this.discoveredEntries.add(entryId)) {
                changed = true;
            }
        }
        if (changed) {
            this.markDirty();
        }
        return changed;
    }

    public synchronized void unlockEntireEncyclopediaForPlayer(UUID playerUuid) {
        if (playerUuid == null) {
            return;
        }
        Set<String> set = this.playerDiscoveredEntries.computeIfAbsent(playerUuid, k -> new LinkedHashSet<>());
        set.addAll(ALL_DISCOVERABLE_ENTRY_IDS);
        set.add(UNLOCK_ALL_ENTRIES_TOKEN);
        this.markDirty();
    }

    public synchronized void unlockEntireEncyclopediaForAll() {
        this.discoveredEntries.addAll(ALL_DISCOVERABLE_ENTRY_IDS);
        this.discoveredEntries.add(UNLOCK_ALL_ENTRIES_TOKEN);
        this.markDirty();
    }

    public synchronized void resetAll() {
        this.completedDungeons.clear();
        this.briefedDungeons.clear();
        this.defeatedMiniBosses.clear();
        this.discoveredEntries.clear();
        this.playerDiscoveredEntries.clear();
        this.markDirty();
    }

    public synchronized void syncStagesForAdmin(
            Collection<DungeonStage> completedSet,
            @Nullable DungeonStage activeBriefed
    ) {
        this.completedDungeons.clear();
        this.briefedDungeons.clear();
        if (completedSet != null) {
            for (DungeonStage stage : completedSet) {
                this.completedDungeons.add(stage);
                this.briefedDungeons.add(stage);
                DungeonStage next = stage.next();
                if (next != null) {
                    this.briefedDungeons.add(next);
                }
            }
        }
        if (activeBriefed != null) {
            this.briefedDungeons.add(activeBriefed);
        }
        this.markDirty();
    }

    public synchronized DungeonProgressionPayload toPayload() {
        return toPayloadFor(null);
    }

    public synchronized DungeonProgressionPayload toPayloadFor(@Nullable UUID playerUuid) {
        List<String> stageIds = new ArrayList<>(this.completedDungeons.size());
        for (DungeonStage stage : this.completedDungeons) {
            stageIds.add(stage.getId());
        }
        List<String> briefedIds = new ArrayList<>(this.briefedDungeons.size());
        for (DungeonStage stage : this.briefedDungeons) {
            briefedIds.add(stage.getId());
        }
        List<String> miniIds = new ArrayList<>(this.defeatedMiniBosses);
        Set<String> combinedEntries = new HashSet<>(this.discoveredEntries);
        if (playerUuid != null) {
            Set<String> personal = this.playerDiscoveredEntries.get(playerUuid);
            if (personal != null) {
                combinedEntries.addAll(personal);
            }
        }
        List<String> entryIds = new ArrayList<>(combinedEntries);
        return new DungeonProgressionPayload(stageIds, briefedIds, miniIds, entryIds);
    }

    public static void syncToPlayer(ServerPlayerEntity player) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        DungeonProgressionState state = get(server);
        if (state != null) {
            ServerPlayNetworking.send(player, state.toPayloadFor(player.getUuid()));
        }
        EncyclopediaRecipeBookSync.syncForPlayer(player);
    }

    public static void broadcastToAll(MinecraftServer server) {
        DungeonProgressionState state = get(server);
        if (state == null) {
            return;
        }
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(player, state.toPayloadFor(player.getUuid()));
            EncyclopediaRecipeBookSync.syncForPlayer(player);
        }
    }

    public static boolean assignCurrentOrStageMission(@Nullable MinecraftServer server, @Nullable DungeonStage stage) {
        if (server == null || stage == null) {
            return false;
        }
        DungeonProgressionState state = get(server);
        if (state == null) {
            return false;
        }
        DungeonStage prev = stage.previous();
        if (prev != null && !state.isDungeonCompleted(prev)) {
            return false;
        }
        boolean newlyUnlocked = state.assignMissionStage(stage);
        if (newlyUnlocked) {
            broadcastToAll(server);
            Text msg = Text.literal("Objetivo encomendado: ").formatted(Formatting.GOLD)
                    .append(Text.literal(stage.getDungeonDisplayName()).formatted(Formatting.AQUA))
                    .append(Text.literal(" — Toda la etapa quedó desbloqueada en la Enciclopedia para Los MoMos.").formatted(Formatting.GRAY));
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                player.sendMessage(msg, false);
                player.playSoundToPlayer(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundCategory.MASTER, 0.85F, 1.05F);
            }
        }
        return newlyUnlocked;
    }

    public static boolean unlockEntryByLupa(
            @Nullable MinecraftServer server,
            @Nullable ServerPlayerEntity player,
            String entryId,
            String displayName
    ) {
        if (server == null || player == null || entryId == null || entryId.isEmpty()) {
            return false;
        }
        DungeonProgressionState state = get(server);
        if (state == null) {
            return false;
        }
        boolean unlocked = state.markEntryDiscoveredForPlayer(player.getUuid(), entryId);
        if ("mazi_watchtower_base".equals(entryId)
                || "mazi_armored_barracks".equals(entryId)
                || "mazi_mercancia_depot".equals(entryId)) {
            if (state.markEntryDiscoveredForPlayer(player.getUuid(), "mazi_military_bases")) {
                unlocked = true;
            }
        }
        if (unlocked) {
            syncToPlayer(player);
            if ("entity_end_whale".equals(entryId)) {
                ModAdvancements.grant(player, "end_whale");
            }
            if (state.countPersonalExplorationDiscovered(player.getUuid()) >= EXPLORATION_ENTRY_IDS.size()) {
                ModAdvancements.grant(player, "exploration_master");
            }
            if (state.isEntryDiscoveredForPlayer(player.getUuid(), "oxxo_store")
                    && state.isEntryDiscoveredForPlayer(player.getUuid(), "taqueria_urbana")) {
                ModAdvancements.grant(player, "explore_oxxo_taqueria");
            }
            Text msg = Text.literal("[Lupa] ").formatted(Formatting.GOLD)
                    .append(Text.literal("Registraste ").formatted(Formatting.GRAY))
                    .append(Text.literal(displayName).formatted(Formatting.YELLOW))
                    .append(Text.literal(" en tu Enciclopedia.").formatted(Formatting.GRAY));
            player.sendMessage(msg, false);
            player.playSoundToPlayer(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundCategory.MASTER, 0.75F, 1.15F);

            StoryProgressionState story = StoryProgressionState.get(server);
            if (story != null && story.getCurrentStep() == StoryProgressionState.StoryStep.INVESTIGATE_WORLD_LUPA) {
                int scans = story.recordDistinctTeamLupaScan(entryId, 5);
                if (scans >= 5) {
                    story.advancePast(StoryProgressionState.StoryStep.INVESTIGATE_WORLD_LUPA);
                    Text doneMsg = Text.literal("[Acto 1] ").formatted(Formatting.GOLD)
                            .append(Text.literal("Calibración de Lupa completada (5/5). ").formatted(Formatting.GREEN))
                            .append(Text.literal("Ahora forjen su Arco Corto Escarlata y 1 Brazalete de Escarlata para reportarse con Guardia Tony en Draftea.")
                                    .formatted(Formatting.GRAY));
                    for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                        sp.sendMessage(doneMsg, false);
                        sp.playSoundToPlayer(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.MASTER, 0.85F, 1.1F);
                    }
                } else {
                    Text stepMsg = Text.literal("[Acto 1 · Lupa " + scans + "/5] ").formatted(Formatting.AQUA)
                            .append(Text.literal(player.getName().getString() + " registró " + displayName + ".").formatted(Formatting.GRAY));
                    for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                        sp.sendMessage(stepMsg, false);
                    }
                }
                StoryProgressionState.broadcastToAll(server);
            }
            return true;
        }
        return false;
    }

    public synchronized int countPersonalExplorationDiscovered(@Nullable UUID playerUuid) {
        if (playerUuid == null) {
            return 0;
        }
        Set<String> personal = this.playerDiscoveredEntries.get(playerUuid);
        if (personal == null || personal.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (String id : EXPLORATION_ENTRY_IDS) {
            if (personal.contains(id)) {
                count++;
            }
        }
        return count;
    }

    public static void recordEntityDiscoveredForPlayer(@Nullable ServerPlayerEntity player, String entryId) {
        if (player == null || player.getServer() == null || entryId == null || entryId.isEmpty()) {
            return;
        }
        DungeonProgressionState state = get(player.getServer());
        if (state != null && state.markEntityDiscoveredForPlayer(player.getUuid(), entryId)) {
            syncToPlayer(player);
            if ("entity_end_whale".equals(entryId)) {
                ModAdvancements.grant(player, "end_whale");
            }
            if (state.countPersonalExplorationDiscovered(player.getUuid()) >= EXPLORATION_ENTRY_IDS.size()) {
                ModAdvancements.grant(player, "exploration_master");
            }
            if (state.isEntryDiscoveredForPlayer(player.getUuid(), "oxxo_store")
                    && state.isEntryDiscoveredForPlayer(player.getUuid(), "taqueria_urbana")) {
                ModAdvancements.grant(player, "explore_oxxo_taqueria");
            }
        }
    }

    public static void recordNpcDiscoveredForPlayer(@Nullable ServerPlayerEntity player, String entryId) {
        if (player == null || player.getServer() == null || entryId == null || entryId.isEmpty()) {
            return;
        }
        DungeonProgressionState state = get(player.getServer());
        if (state != null && state.markEntryDiscoveredForPlayer(player.getUuid(), entryId)) {
            syncToPlayer(player);
        }
    }

    public static void recordNpcDiscoveredForTeam(@Nullable MinecraftServer server, String entryId) {
        if (server == null || entryId == null || entryId.isEmpty()) {
            return;
        }
        DungeonProgressionState state = get(server);
        if (state != null && state.forceMarkEntryDiscovered(entryId)) {
            broadcastToAll(server);
        }
    }

    public static void recordEntityDiscovered(ServerWorld world, String entryId) {
        MinecraftServer server = world.getServer();
        if (server == null) {
            return;
        }
        DungeonProgressionState state = get(server);
        if (state != null && state.markEntityDiscovered(entryId)) {
            broadcastToAll(server);
        }
    }

    public static void recordEntitiesDiscovered(MinecraftServer server, Collection<String> entryIds) {
        if (server == null || entryIds == null || entryIds.isEmpty()) {
            return;
        }
        DungeonProgressionState state = get(server);
        if (state != null && state.markEntitiesDiscovered(entryIds)) {
            broadcastToAll(server);
        }
    }

    public static void recordMiniBossDefeated(ServerWorld world, String miniBossEntryId) {
        MinecraftServer server = world.getServer();
        if (server == null || miniBossEntryId == null || miniBossEntryId.isEmpty()) {
            return;
        }
        DungeonProgressionState state = get(server);
        if (state != null && state.markMiniBossDefeated(miniBossEntryId)) {
            broadcastToAll(server);
        }
        if (state != null) {
            ModAdvancements.onMiniBossOrBossRecorded(server, state, miniBossEntryId);
        }
    }

    public static void recordBossDefeated(ServerWorld world, DungeonStage stage) {
        MinecraftServer server = world.getServer();
        if (server == null) {
            return;
        }
        DungeonProgressionState state = get(server);
        if (state == null) {
            return;
        }
        DungeonStage next = stage.next();
        boolean nextWasLocked = next != null && !state.isStageBriefed(next);
        ModAdvancements.grantTeam(server, ModAdvancements.stageToId(stage));
        if (state.markCompleted(stage)) {
            Prueba_no1.LOGGER.info("Progresión de dungeons: {} ({}) ha sido completada.", stage.getDungeonDisplayName(), stage.getBossDisplayName());
            broadcastToAll(server);
            if (nextWasLocked) {
                Text unlockMsg = Text.literal("[Etapa] ").formatted(Formatting.GOLD)
                        .append(Text.literal(stage.getBossDisplayName()).formatted(Formatting.AQUA))
                        .append(Text.literal(" cayó ante Los MoMos. Información de ").formatted(Formatting.GRAY))
                        .append(Text.literal(next.getDungeonDisplayName()).formatted(Formatting.GOLD))
                        .append(Text.literal(" desbloqueada en la Enciclopedia y Guía de jefe.").formatted(Formatting.GRAY));
                for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                    player.sendMessage(unlockMsg, false);
                }
            }
        }
        ModAdvancements.onMiniBossOrBossRecorded(server, state, null);
    }

    public static void checkAndWarnOnDungeonEntry(ServerPlayerEntity player, DungeonStage enteringStage) {
        DungeonStage previous = enteringStage.previous();
        if (previous == null) {
            return;
        }

        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        DungeonProgressionState state = get(server);
        if (state == null || state.isDungeonCompleted(previous)) {
            return;
        }

        player.playSoundToPlayer(SoundEvents.BLOCK_BELL_RESONATE, SoundCategory.MASTER, 0.9F, 0.75F);
        player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.MASTER, 1.0F, 0.6F);

        Text chatWarning = Text.literal("[Aviso] ")
                .formatted(Formatting.RED)
                .append(Text.literal("Entraste a ").formatted(Formatting.GRAY))
                .append(Text.literal(enteringStage.getDungeonDisplayName()).formatted(Formatting.GOLD))
                .append(Text.literal(" sin haber vencido antes a ").formatted(Formatting.GRAY))
                .append(Text.literal(previous.getBossDisplayName() + " en " + previous.getDungeonDisplayName())
                        .formatted(Formatting.YELLOW))
                .append(Text.literal(".").formatted(Formatting.GRAY));

        player.sendMessage(chatWarning, false);

        Text actionBarWarning = Text.literal("Falta vencer antes a " + previous.getBossDisplayName() + " (" + previous.getDungeonDisplayName() + ")")
                .formatted(Formatting.RED);
        player.sendMessage(actionBarWarning, true);
    }
}
