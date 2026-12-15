package pruebano1.modid.world;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.entity.AbyssalWaterBoltEntity;
import pruebano1.modid.entity.AmloAllyEntity;
import pruebano1.modid.entity.AnoritaTridentEntity;
import pruebano1.modid.entity.AntiLonTerryEntity;
import pruebano1.modid.entity.BetitoEntity;
import pruebano1.modid.entity.BetitoVomitEntity;
import pruebano1.modid.entity.CasaJoseTorresMobEntity;
import pruebano1.modid.entity.ChapitoEntity;
import pruebano1.modid.entity.CharlieKirkAllyEntity;
import pruebano1.modid.entity.CharlieKirkEntity;
import pruebano1.modid.entity.ChurrumaisEntity;
import pruebano1.modid.entity.CisternaHoodedEntity;
import pruebano1.modid.entity.DamaDelAbismoEntity;
import pruebano1.modid.entity.DonaldTrumpEntity;
import pruebano1.modid.entity.FerOvillaEntity;
import pruebano1.modid.entity.JefriPensteinEntity;
import pruebano1.modid.entity.JoseTorresEntity;
import pruebano1.modid.entity.MaduroEntity;
import pruebano1.modid.entity.MangoProjectileEntity;
import pruebano1.modid.entity.MolotovProjectileEntity;
import pruebano1.modid.entity.NinaFubolitaEntity;
import pruebano1.modid.entity.NinaFutbolistaEntity;
import pruebano1.modid.entity.PalacioNacionalMobEntity;
import pruebano1.modid.entity.PiDidiEntity;
import pruebano1.modid.entity.PibbleEntity;
import pruebano1.modid.entity.RoqueEntity;
import pruebano1.modid.entity.SoccerBallProjectileEntity;
import pruebano1.modid.entity.TonyFase1Entity;
import pruebano1.modid.entity.TonyFase2Entity;
import pruebano1.modid.entity.TonyFase3Entity;
import pruebano1.modid.entity.ValiiUwuEntity;
import pruebano1.modid.entity.ValentinaPrietaEntity;
import pruebano1.modid.entity.VitorJugoEntity;
import pruebano1.modid.entity.WhiteHouseGuardEntity;
import pruebano1.modid.entity.WhiteHousePrisonerEntity;
import pruebano1.modid.entity.YostinBiberEntity;
import pruebano1.modid.entity.ZioxEntity;
import pruebano1.modid.world.CisternaStructure;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

public final class LupaAnalysisHelper {

    public record AnalysisTarget(String entryId, String displayName, Vec3d effectPos) {
    }

    private static Map<Item, AnalysisEntryMeta> itemTargets;

    private record AnalysisEntryMeta(String entryId, String displayName) {
    }

    private LupaAnalysisHelper() {
    }

    /** Devuelve el ID de entrada de enciclopedia asociado a un ítem, o {@code null} si no aplica. */
    public static @Nullable String resolveEntryIdForItem(@Nullable Item item) {
        if (item == null) {
            return null;
        }
        AnalysisEntryMeta meta = getItemTargets().get(item);
        return meta != null ? meta.entryId() : null;
    }

    private static Map<Item, AnalysisEntryMeta> getItemTargets() {
        if (itemTargets != null) {
            return itemTargets;
        }
        Map<Item, AnalysisEntryMeta> map = new HashMap<>();
        register(map, ModItem.LUPA, "lupa", "Lupa");
        register(map, ModItem.SCARLET_INGOT, "scarlet_ingot", "Lingote de Escarlata");
        register(map, ModBlocks.SCARLET_ORE.asItem(), "scarlet_ore", "Mena de Escarlata");
        register(map, ModBlocks.DEEPSLATE_SCARLET_ORE.asItem(), "deepslate_scarlet_ore", "Mena de Escarlata de Pizarra");
        register(map, ModBlocks.SCARLET_BLOCK.asItem(), "scarlet_block", "Bloque de Escarlata");

        register(map, ModItem.SCARLET_SWORD, "scarlet_sword", "Espada de Escarlata");
        register(map, ModItem.SCARLET_PICKAXE, "scarlet_pickaxe", "Pico de Escarlata");
        register(map, ModItem.SCARLET_AXE, "scarlet_axe", "Hacha de Escarlata");
        register(map, ModItem.SCARLET_SHOVEL, "scarlet_shovel", "Pala de Escarlata");
        register(map, ModItem.SCARLET_HOE, "scarlet_hoe", "Azada de Escarlata");

        register(map, ModItem.SCARLET_HELMET, "scarlet_helmet", "Casco de Escarlata");
        register(map, ModItem.SCARLET_CHESTPLATE, "scarlet_chestplate", "Pechera de Escarlata");
        register(map, ModItem.SCARLET_LEGGINGS, "scarlet_leggings", "Pantalones de Escarlata");
        register(map, ModItem.SCARLET_BOOTS, "scarlet_boots", "Botas de Escarlata");
        register(map, ModItem.SCARTY, "scarty", "Scarty");

        register(map, ModItem.FIRE_BALL, "fire_ball", "FireBall");
        register(map, ModItem.HEAT_DIAMOND, "heat_diamond", "Diamante de calor");
        register(map, ModItem.JOTWILS_UPGRADE_SMITHING_TEMPLATE, "jotwils_upgrade_smithing_template", "Plantilla Jotwils");
        register(map, ModItem.JOTWILS_SCARLET_SWORD, "jotwils_scarlet_sword", "Espada de escarlata Jotwils");
        register(map, ModItem.JOTWILS_SCARLET_PICKAXE, "jotwils_scarlet_pickaxe", "Pico de escarlata Jotwils");
        register(map, ModItem.JOTWILS_SCARLET_AXE, "jotwils_scarlet_axe", "Hacha de escarlata Jotwils");
        register(map, ModItem.JOTWILS_SCARLET_SHOVEL, "jotwils_scarlet_shovel", "Pala de escarlata Jotwils");
        register(map, ModItem.JOTWILS_SCARLET_HOE, "jotwils_scarlet_hoe", "Azada de escarlata Jotwils");
        register(map, ModItem.JOTWILS_SCARLET_HELMET, "jotwils_scarlet_helmet", "Casco de escarlata Jotwils");
        register(map, ModItem.JOTWILS_SCARLET_CHESTPLATE, "jotwils_scarlet_chestplate", "Pechera de escarlata Jotwils");
        register(map, ModItem.JOTWILS_SCARLET_LEGGINGS, "jotwils_scarlet_leggings", "Grebas de escarlata Jotwils");
        register(map, ModItem.JOTWILS_SCARLET_BOOTS, "jotwils_scarlet_boots", "Botas de escarlata Jotwils");

        register(map, ModItem.REFINED_SCARLET_INGOT, "refined_scarlet_ingot", "Lingote de Escarlata Refinada");
        register(map, ModBlocks.REFINED_SCARLET_BLOCK.asItem(), "refined_scarlet_block", "Bloque de Escarlata Refinada");
        register(map, ModItem.REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE, "refined_scarlet_upgrade_smithing_template", "Plantilla de Escarlata Refinada");
        register(map, ModItem.REFINED_SCARLET_SWORD, "refined_scarlet_sword", "Espada de Escarlata Refinada");
        register(map, ModItem.REFINED_SCARLET_PICKAXE, "refined_scarlet_pickaxe", "Pico de Escarlata Refinada");
        register(map, ModItem.REFINED_SCARLET_AXE, "refined_scarlet_axe", "Hacha de Escarlata Refinada");
        register(map, ModItem.REFINED_SCARLET_SHOVEL, "refined_scarlet_shovel", "Pala de Escarlata Refinada");
        register(map, ModItem.REFINED_SCARLET_HOE, "refined_scarlet_hoe", "Azada de Escarlata Refinada");
        register(map, ModItem.REFINED_SCARLET_HELMET, "refined_scarlet_helmet", "Casco de Escarlata Refinada");
        register(map, ModItem.REFINED_SCARLET_CHESTPLATE, "refined_scarlet_chestplate", "Pechera de Escarlata Refinada");
        register(map, ModItem.REFINED_SCARLET_LEGGINGS, "refined_scarlet_leggings", "Grebas de Escarlata Refinada");
        register(map, ModItem.REFINED_SCARLET_BOOTS, "refined_scarlet_boots", "Botas de Escarlata Refinada");

        register(map, ModItem.SCARLET_BRACELET, "scarlet_bracelet", "Brazalete de Escarlata");
        register(map, ModItem.GOLDEN_SCARLET_BRACELET, "golden_scarlet_bracelet", "Brazalete de Escarlata Dorado");
        register(map, ModItem.HEAT_BRACELET, "heat_bracelet", "Brazalete de calor");
        register(map, ModItem.REFINED_SCARLET_BRACELET, "refined_scarlet_bracelet", "Brazalete Refinado");
        register(map, ModItem.TERRY_BACKPACK_WHITE, "terry_backpack_white", "Mochila Terry Blanca");
        register(map, ModItem.TERRY_BACKPACK_CYAN, "terry_backpack_cyan", "Mochila Terry Azul Cian");
        register(map, ModItem.TERRY_BACKPACK_PURPLE, "terry_backpack_purple", "Mochila Terry Morada");
        register(map, ModItem.TERRY_BACKPACK_GOLD, "terry_backpack_gold", "Mochila Terry Dorada");
        register(map, ModItem.NAZITOTEM, "nazitotem", "Nazitotem");
        register(map, ModItem.ISRATOTEM, "isratotem", "Isratotem");
        register(map, ModItem.CUACKTOTEM, "cuacktotem", "Cuacktotem");
        register(map, ModItem.SIXTOTEM, "sixtotem", "Sixtotem");
        register(map, ModItem.LONTOTEM, "lontotem", "Lontotem");

        register(map, ModBlocks.JEFRI_MAILBOX.asItem(), "jefri_mailbox", "Buzón de Jefri");
        register(map, ModBlocks.WHITE_HOUSE_MAILBOX.asItem(), "white_house_mailbox", "Buzón de la Casa Blanca");
        register(map, ModBlocks.PRIME_MINISTER_CARTOGRAPHY_TABLE.asItem(), "prime_minister_cartography_table", "Cartografía del Primer Ministro");
        register(map, ModBlocks.PODCAST_CASSETTE.asItem(), "podcast_cassette", "Cassete de Podcast");
        register(map, ModBlocks.DRAFTEA.asItem(), "draftea", "Máquina Draftea");
        register(map, ModBlocks.DRAFTEA_LIGHT.asItem(), "draftea_light", "Luz Morada Draftea");
        register(map, ModBlocks.CASINO_LIGHT.asItem(), "casino_light", "Luz Animada de Casino");
        register(map, ModBlocks.CASINO_CHAIR.asItem(), "casino_chair", "Silla Negra de Casino");
        register(map, ModBlocks.MESA_DRAFTEA_DIAZ.asItem(), "mesa_draftea_diaz", "Mesa Draftea Diaz");
        register(map, ModBlocks.RULETA_TODO_O_NADA.asItem(), "ruleta_todo_o_nada", "Ruleta de Todo o Nada");
        register(map, ModBlocks.DEATH_MURAL.asItem(), "death_mural", "Mural de Muertes");
        register(map, ModBlocks.DJ_TURNTABLE.asItem(), "draftea_tony_diaz", "Casino Draftea Tony Diaz");
        register(map, ModBlocks.DJ_MIXER.asItem(), "draftea_tony_diaz", "Casino Draftea Tony Diaz");
        register(map, ModBlocks.DJ_CONTROLLER.asItem(), "draftea_tony_diaz", "Casino Draftea Tony Diaz");
        for (Block decor : ModBlocks.CASINO_DECOR) {
            register(map, decor.asItem(), "draftea_tony_diaz", "Casino Draftea Tony Diaz");
        }

        register(map, ModItem.BANANA, "banana", "Banana");
        register(map, ModItem.MANGO, "mango", "Mango");
        register(map, ModItem.GRUPO_FIRME_HAT, "grupo_firme_hat", "Sombrero de Grupo Firme");
        register(map, ModItem.PODCAST_HEADPHONES, "podcast_headphones", "Audífonos de Podcast");
        register(map, ModBlocks.PODCAST_MICROPHONE.asItem(), "podcast_microphone", "Micrófono de Podcast");
        register(map, ModItem.MEXICO_GREEN_SHIRT, "mexico_green_shirt", "Playera Verde de México");
        register(map, ModItem.MEXICO_WHITE_SHIRT, "mexico_white_shirt", "Playera Blanca de México");
        register(map, ModItem.MARIJUANA, "marijuana", "Marihuana");
        register(map, ModItem.SHOT_DE_YAKULT, "shot_de_yakult", "Shot de Yakult");
        register(map, ModItem.ANEXADOR, "anexador", "Anexador");
        register(map, ModItem.TOKEN_FORNAIT, "token_fornait", "Token Fornait");
        register(map, ModItem.MEGAFONO, "megafono", "Megáfono");
        register(map, ModItem.TOALLA_KOTEX, "toalla_kotex", "Toalla Kotex");
        register(map, ModItem.ARREST_WARRANT, "arrest_warrant", "Orden de Arresto");
        register(map, ModItem.TONY_COIN, "tony_coin", "Tony Coin");
        register(map, ModItem.JOSE_TORRES_ACCORDION, "jose_torres_accordion", "Acordeon de José Torres");
        register(map, ModItem.ICE_BALL, "ice_ball", "Bola de Hielo");
        register(map, ModItem.GUN_PERMIT, "gun_permit", "Permiso para portar armas");
        register(map, ModItem.CABECITA_DE_ALGODON, "cabecita_de_algodon", "Cabecita de algodón");
        register(map, ModItem.INE, "ine", "INE");
        register(map, ModItem.BIENESTAR_CARD, "bienestar_card", "Tarjeta del Banco del Bienestar");
        register(map, ModItem.CHOCOLATE_DEL_BIENESTAR, "chocolate_del_bienestar", "Chocolate del Bienestar");
        register(map, ModBlocks.AMLO_STATUE.asItem(), "amlo_statue", "Estatua de AMLO");
        register(map, ModBlocks.CASILLA_ELECTORAL.asItem(), "casilla_electoral", "Casilla Electoral");
        register(map, ModItem.AMLO_SPAWN_EGG, "entity_amlo", "AMLO");
        register(map, ModItem.CLAUDIA_SHEINBAUM_SPAWN_EGG, "entity_claudia_sheinbaum", "Claudia Sheinbaum");
        register(map, ModItem.PALACIO_ABANDERADO_SPAWN_EGG, "entity_palacio_abanderado", "Militante de Morena");
        register(map, ModItem.PALACIO_SERVIDOR_NACION_SPAWN_EGG, "entity_palacio_servidor_nacion", "Servidor de la Nación");
        register(map, ModItem.PALACIO_VOCERO_MANANERA_SPAWN_EGG, "entity_palacio_vocero_mananera", "Vocero de la Mañanera");
        register(map, ModItem.PALACIO_GRANADERO_SPAWN_EGG, "entity_palacio_granadero", "Granadero del Zócalo");
        register(map, ModItem.GUARD_BULLET, "entity_white_house_guard_rifle", "Agente de Seguridad (Rifle de Asalto)");
        register(map, ModItem.GUARD_ROCKET, "entity_white_house_guard_bazooka", "Agente de Seguridad (Bazooka)");

        register(map, ModItem.PIBBLE_SPAWN_EGG, "entity_pibble", "Pibble");
        register(map, ModItem.JEFRI_PENSTEIN_SPAWN_EGG, "entity_jefri_penstein", "Jefri Penstein");
        register(map, ModItem.PI_DIDI_SPAWN_EGG, "entity_pi_didi", "Pi Didi");
        register(map, ModItem.YOSTIN_BIBER_SPAWN_EGG, "entity_yostin_biber", "Yostin Biber");
        register(map, ModItem.VITOR_JUGO_SPAWN_EGG, "entity_vitor_jugo", "Vitor Jugo");
        register(map, ModItem.FER_OVILLA_SPAWN_EGG, "entity_fer_ovilla", "Fer Ovilla");
        register(map, ModItem.VALENTINA_PRIETA_SPAWN_EGG, "entity_valentina_prieta", "Valentina Prieta");
        register(map, ModItem.JOSE_TORRES_SPAWN_EGG, "entity_jose_torres", "José Torres / Jhoseph towers");
        register(map, ModItem.GUSGRI_SPAWN_EGG, "entity_gusgri", "Gusgri");
        register(map, ModItem.TIA_KARI_SPAWN_EGG, "entity_tia_kari", "Tía Kari");
        register(map, ModItem.CARLITA_SPAWN_EGG, "entity_carlita", "Carlita");
        register(map, ModItem.GRUPO_FIRME_SPAWN_EGG, "entity_grupo_firme", "Grupo Firme");
        register(map, ModItem.CHARLIE_KIRK_SPAWN_EGG, "entity_charlie_kirk", "Charlie Kirk");
        register(map, ModItem.DONALD_TRUMP_SPAWN_EGG, "entity_donald_trump", "Donald Trump");
        register(map, ModItem.WHITE_HOUSE_GUARD_PISTOL_SPAWN_EGG, "entity_white_house_guard_pistol", "Agente de Seguridad (Pistola)");
        register(map, ModItem.WHITE_HOUSE_GUARD_RIFLE_SPAWN_EGG, "entity_white_house_guard_rifle", "Agente de Seguridad (Rifle de Asalto)");
        register(map, ModItem.WHITE_HOUSE_GUARD_BAZOOKA_SPAWN_EGG, "entity_white_house_guard_bazooka", "Agente de Seguridad (Bazooka)");
        register(map, ModItem.TONY_FASE1_SPAWN_EGG, "entity_tony_fase1", "Tony Fase 1");
        register(map, ModItem.TONY_FASE2_SPAWN_EGG, "entity_tony_fase2", "Tony Fase 2");
        register(map, ModItem.TONY_FASE3_SPAWN_EGG, "entity_tony_fase3", "Tony Fase 3");

        register(map, ModBlocks.CISTERNA_HATCH.asItem(), "cisterna_hatch", "Tapa de La Cisterna");
        register(map, ModBlocks.FOREST_WALL_NOTICE.asItem(), "cisterna", "La Cisterna");
        register(map, ModBlocks.FOREST_GROUND_NOTICE.asItem(), "cisterna", "La Cisterna");
        register(map, ModItem.ABYSS_SCROLL, "abyss_scroll", "Ubicación de Debani");
        register(map, ModItem.SOCCER_BALL, "soccer_ball", "Balón de Fútbol");
        register(map, ModItem.MOLOTOV_COCKTAIL, "molotov_cocktail", "Cóctel Molotov");
        register(map, ModItem.ABYSSAL_WATER_BOLT, "abyssal_water_bolt", "Esfera de Presión Subacuática");
        register(map, ModItem.DAMA_DEL_ABISMO_SPAWN_EGG, "entity_dama_del_abismo", "Debani");
        register(map, ModItem.NINA_FUBOLITA_SPAWN_EGG, "entity_nina_fubolita", "La Niña Futbolista");
        register(map, ModItem.NINA_FUTBOLISTA_SPAWN_EGG, "entity_nina_futbolista", "Niña Futbolista");
        register(map, ModItem.CISTERNA_HOODED_MOLOTOV_SPAWN_EGG, "entity_cisterna_hooded_molotov", "Buscadora Incendiaria");
        register(map, ModItem.CISTERNA_HOODED_SIGN_SPAWN_EGG, "entity_cisterna_hooded_sign", "Buscadora del Cartel");
        register(map, ModItem.CISTERNA_HOODED_GAS_SPAWN_EGG, "entity_cisterna_hooded_gas", "Buscadora de Gas");
        register(map, ModItem.CISTERNA_HOODED_BLOATED_SPAWN_EGG, "entity_cisterna_hooded_bloated", "La gran buscadora");
        register(map, ModItem.FEMINISTA_SPAWN_EGG, "entity_feminista", "Feminista");
        register(map, ModItem.BETITO_SPAWN_EGG, "entity_betito", "Betito");
        register(map, ModItem.BETITO_VOMIT, "betito_vomit", "Vómito Tóxico de Betito");

        register(map, ModBlocks.ANTI_GLITCH_BLOCK.asItem(), "anti_glitch_block", "Bloque Glitch Anti");
        register(map, ModBlocks.ANTI_ERROR_CORE.asItem(), "anti_error_core", "Núcleo de Error Anti");
        register(map, ModBlocks.ANTI_CORRUPTED_VOID.asItem(), "anti_corrupted_void", "Vacío Corrupto Anti");
        register(map, ModBlocks.ANTI_FORCE_FIELD.asItem(), "anti_force_field", "Campo de Fuerza Dimensional");

        register(map, ModItem.DOLAR_ESTADOUNIDENSE, "dolar_estadounidense", "Dólar Estadounidense");
        register(map, ModItem.BOLIVAR_VENEZOLANO, "bolivar_venezolano", "Bolívar Venezolano");
        register(map, ModItem.SALARIADO_MINIMO, "salariado_minimo", "Salariado Mínimo");
        register(map, ModBlocks.JADE_VOLCANICO_ORE.asItem(), "jade_volcanico_ore", "Mena de Jade Volcánico");
        register(map, ModBlocks.DEEPSLATE_JADE_VOLCANICO_ORE.asItem(), "deepslate_jade_volcanico_ore", "Mena de Jade Volcánico de Pizarra");
        register(map, ModItem.JADE_VOLCANICO, "jade_volcanico", "Jade Volcánico");
        register(map, ModItem.SALARIO_IMPERIAL_INGOT, "salario_imperial_ingot", "Lingote de Salario Imperial");
        register(map, ModBlocks.SALARIO_IMPERIAL_BLOCK.asItem(), "salario_imperial_block", "Bloque de Salario Imperial");
        register(map, ModItem.SALARIO_IMPERIAL_UPGRADE_SMITHING_TEMPLATE, "salario_imperial_upgrade_smithing_template", "Plantilla de Salario Imperial");
        register(map, ModItem.SALARIO_IMPERIAL_SWORD, "salario_imperial_sword", "Espada de Salario Imperial");
        register(map, ModItem.SALARIO_IMPERIAL_PICKAXE, "salario_imperial_pickaxe", "Pico de Salario Imperial");
        register(map, ModItem.SALARIO_IMPERIAL_AXE, "salario_imperial_axe", "Hacha de Salario Imperial");
        register(map, ModItem.SALARIO_IMPERIAL_SHOVEL, "salario_imperial_shovel", "Pala de Salario Imperial");
        register(map, ModItem.SALARIO_IMPERIAL_HOE, "salario_imperial_hoe", "Azada de Salario Imperial");
        register(map, ModItem.SALARIO_IMPERIAL_HELMET, "salario_imperial_helmet", "Casco de Salario Imperial");
        register(map, ModItem.SALARIO_IMPERIAL_CHESTPLATE, "salario_imperial_chestplate", "Pechera de Salario Imperial");
        register(map, ModItem.SALARIO_IMPERIAL_LEGGINGS, "salario_imperial_leggings", "Grebas de Salario Imperial");
        register(map, ModItem.SALARIO_IMPERIAL_BOOTS, "salario_imperial_boots", "Botas de Salario Imperial");
        register(map, ModItem.SALARIO_IMPERIAL_BRACELET, "salario_imperial_bracelet", "Brazalete de Salario Imperial");

        register(map, ModBlocks.ANORITA_ORE.asItem(), "anorita_ore", "Mena de Anorita");
        register(map, ModItem.RAW_ANORITA, "raw_anorita", "Anorita en Bruto");
        register(map, ModItem.ANORITA_INGOT, "anorita_ingot", "Lingote de Anorita");
        register(map, ModBlocks.ANORITA_BLOCK.asItem(), "anorita_block", "Bloque de Anorita");
        register(map, ModItem.ANORITA_UPGRADE_SMITHING_TEMPLATE, "anorita_upgrade_smithing_template", "Plantilla de Anorita");
        register(map, ModItem.ANORITA_SWORD, "anorita_sword", "Espada de Anorita");
        register(map, ModItem.ANORITA_TRIDENT, "anorita_trident", "Tridente de Anorita");
        register(map, ModItem.ANORITA_PICKAXE, "anorita_pickaxe", "Pico de Anorita");
        register(map, ModItem.ANORITA_AXE, "anorita_axe", "Hacha de Anorita");
        register(map, ModItem.ANORITA_SHOVEL, "anorita_shovel", "Pala de Anorita");
        register(map, ModItem.ANORITA_HOE, "anorita_hoe", "Azada de Anorita");
        register(map, ModItem.ANORITA_HELMET, "anorita_helmet", "Casco de Anorita");
        register(map, ModItem.ANORITA_CHESTPLATE, "anorita_chestplate", "Pechera de Anorita");
        register(map, ModItem.ANORITA_LEGGINGS, "anorita_leggings", "Grebas de Anorita");
        register(map, ModItem.ANORITA_BOOTS, "anorita_boots", "Botas de Anorita");
        register(map, ModItem.ANORITA_BRACELET, "anorita_bracelet", "Brazalete Sónico de Anorita");

        register(map, ModItem.RESIDUO_BETITO, "residuo_betito", "Residuo de Betito");
        register(map, ModItem.ESENCIA_BUSCADORA, "esencia_buscadora", "Esencia Buscadora");
        register(map, ModItem.NUCLEO_HIDROSTATICO, "nucleo_hidrostatico", "Núcleo Hidrostático");
        register(map, ModBlocks.FULGURITE_BLOCK.asItem(), "fulgurite_block", "Bloque de Fulgurita");
        register(map, ModItem.FULGURITA_ELECTRICA, "fulgurita_electrica", "Fulgurita Eléctrica");
        register(map, ModBlocks.ASTRALITA_ORE.asItem(), "astralita_ore", "Mena de Astralita");
        register(map, ModBlocks.TALLO_CORALINO_ASTRAL.asItem(), "tallo_coralino_astral", "Tallo Coralino Astral");
        register(map, ModBlocks.BULBO_CROMICO.asItem(), "bulbo_cromico", "Bulbo Crómico");
        register(map, ModBlocks.BROTE_CORALINO_ASTRAL.asItem(), "brote_coralino_astral", "Brote Coralino Astral");
        register(map, ModItem.RAW_ASTRALITA, "raw_astralita", "Astralita en Bruto");
        register(map, ModItem.ASTRALITA_CROMICA_INGOT, "astralita_cromica_ingot", "Lingote de Astralita Crómica");
        register(map, ModBlocks.ASTRALITA_CROMICA_BLOCK.asItem(), "astralita_cromica_block", "Bloque de Astralita Crómica");
        register(map, ModItem.ASTRALITA_CROMICA_UPGRADE_SMITHING_TEMPLATE, "astralita_cromica_upgrade_smithing_template", "Plantilla de Astralita Crómica");
        register(map, ModItem.ASTRALITA_CROMICA_SWORD, "astralita_cromica_sword", "Espada de Astralita Crómica");
        register(map, ModItem.ASTRALITA_CROMICA_PICKAXE, "astralita_cromica_pickaxe", "Pico de Astralita Crómica");
        register(map, ModItem.ASTRALITA_CROMICA_AXE, "astralita_cromica_axe", "Hacha de Astralita Crómica");
        register(map, ModItem.ASTRALITA_CROMICA_SHOVEL, "astralita_cromica_shovel", "Pala de Astralita Crómica");
        register(map, ModItem.ASTRALITA_CROMICA_HOE, "astralita_cromica_hoe", "Azada de Astralita Crómica");
        register(map, ModItem.ASTRALITA_CROMICA_HELMET, "astralita_cromica_helmet", "Casco de Astralita Crómica");
        register(map, ModItem.ASTRALITA_CROMICA_CHESTPLATE, "astralita_cromica_chestplate", "Pechera de Astralita Crómica");
        register(map, ModItem.ASTRALITA_CROMICA_LEGGINGS, "astralita_cromica_leggings", "Grebas de Astralita Crómica");
        register(map, ModItem.ASTRALITA_CROMICA_BOOTS, "astralita_cromica_boots", "Botas de Astralita Crómica");
        register(map, ModItem.ASTRALITA_CROMICA_BRACELET, "astralita_cromica_bracelet", "Brazalete Crómico Astral");

        register(map, ModItem.BANANA_JADE_VOLCANICA, "banana_jade_volcanica", "Banana de Jade Volcánica");
        register(map, ModItem.PIZZA_CROMICA, "pizza_cromica", "Pizza Crómica");
        register(map, ModItem.GOLDEN_MANGO, "golden_mango", "Mango Dorado");
        register(map, ModItem.HAMBURGUESA, "hamburguesa", "Hamburguesa");
        register(map, ModItem.GOLDEN_HAMBURGUESA, "golden_hamburguesa", "Hamburguesa Dorada");
        register(map, ModItem.GOLDEN_CHOCOLATE_DEL_BIENESTAR, "golden_chocolate_del_bienestar", "Chocolate del Bienestar Dorado");
        register(map, ModItem.KILO_DE_TORTILLAS, "kilo_de_tortillas", "Kilo de Tortillas");
        register(map, ModItem.GOLDEN_KILO_DE_TORTILLAS, "golden_kilo_de_tortillas", "Kilo de Tortillas Dorado");
        register(map, ModItem.COCA_COLA_3L, "coca_cola_3l", "Coca Cola de 3 Litros");
        register(map, ModItem.GOLDEN_COCA_COLA_3L, "golden_coca_cola_3l", "Coca Cola de 3 Litros Dorada");

        register(map, ModItem.CHAPITO_SPAWN_EGG, "entity_chapito", "El Chapito");
        register(map, ModItem.MADURO_SPAWN_EGG, "entity_maduro", "Maduro");
        register(map, ModItem.PI_DIDI_PRISIONERO_SPAWN_EGG, "entity_pi_didi_prisionero", "Pi Didi Prisionero");
        register(map, ModItem.RAW_SCARLET, "raw_scarlet", "Escarlata en Bruto");
        register(map, ModItem.VALII_UWU_SPAWN_EGG, "entity_valii_uwu", "Valii_UwU");
        register(map, ModItem.ROQUE_SPAWN_EGG, "entity_roque", "Roque");
        register(map, ModItem.ZIOX_SPAWN_EGG, "entity_ziox", "Ziox");
        register(map, ModItem.CHURRUMAIS_SPAWN_EGG, "entity_churrumais", "Churrumais");
        register(map, ModItem.CHARLIE_KIRK_ALLY_SPAWN_EGG, "entity_charlie_kirk_ally", "Charlie Kirk (Aliado)");
        register(map, ModItem.AMLO_ALLY_SPAWN_EGG, "entity_amlo_ally", "AMLO (Aliado)");
        register(map, ModItem.LON_TERRY_MASK, "lon_terry_mask", "Máscara de Lon Terry");
        register(map, ModItem.ANTI_LON_TERRY_SPAWN_EGG, "entity_anti_lon_terry", "Anti Lon Terry");
        register(map, ModItem.END_WHALE_SPAWN_EGG, "entity_end_whale", "Ballena del End");

        register(map, ModItem.MILOFANS, "milofans", "Milofans");
        register(map, ModItem.GTA6_FISICO, "gta6_fisico", "GTA6 en físico");
        register(map, ModItem.PORMHUB, "pormhub", "Pormhub");
        register(map, ModItem.MOTO_DE_ROQUE, "moto_de_roque", "Moto de Roque");
        register(map, ModItem.SIXSEVEN, "sixseven", "Sixseven");
        register(map, ModItem.TOKEN_PIRATA, "token_pirata", "Token Pirata");
        register(map, ModItem.TITULO_TOP1_REYNOSA, "titulo_top1_reynosa", "Título TOP 1 de Reynosa Tamaulipas");
        register(map, ModBlocks.MERCANCIA.asItem(), "mercancia", "Mercancía");
        register(map, ModItem.DISCO_DE_PLATINO, "disco_de_platino", "Disco de Platino");
        register(map, ModItem.HIPLER_SPAWN_EGG, "entity_hipler", "Hipler");
        register(map, ModItem.TECLATOTEM, "teclatotem", "Teclatotem");
        register(map, ModItem.EXPEDIENTE_CIFRADO_MAZI, "expediente_cifrado_mazi", "Expediente Cifrado Mazi");
        register(map, ModItem.CREDENCIAL_DIPLOMATICA, "credencial_diplomatica", "Credencial Diplomática Mazi");
        register(map, ModItem.KIT_TUNEO_MOTO, "kit_tuneo_moto", "Kit de Tuneo para Moto");
        register(map, ModBlocks.BALIZA_TERRY.asItem(), "baliza_terry", "Baliza Rastreadora de Terry");
        register(map, ModBlocks.BRECHA_GLITCH.asItem(), "brecha_glitch", "Brecha Glitch");
        register(map, ModItem.CAJERO_OXXO_SPAWN_EGG, "entity_cajero_oxxo", "Cajero del OXXO");
        register(map, ModItem.EL_TAQUERO_SPAWN_EGG, "entity_el_taquero", "El Taquero");
        register(map, ModBlocks.OXXO_FOOD_SHELF.asItem(), "oxxo_food_shelf", "Estante de Comida OXXO");
        register(map, ModBlocks.OXXO_COOLER.asItem(), "oxxo_cooler", "Enfriador del OXXO");

        registerWoodFamilyTargets(map, "palm_log", "Tronco de Palmera", "palm_planks", "Tablones de Palmera",
                new Block[]{ModBlocks.PALM_LOG, ModBlocks.STRIPPED_PALM_LOG, ModBlocks.PALM_WOOD, ModBlocks.STRIPPED_PALM_WOOD},
                new Block[]{ModBlocks.PALM_PLANKS, ModBlocks.PALM_STAIRS, ModBlocks.PALM_SLAB, ModBlocks.PALM_FENCE,
                        ModBlocks.PALM_FENCE_GATE, ModBlocks.PALM_DOOR, ModBlocks.PALM_TRAPDOOR,
                        ModBlocks.PALM_PRESSURE_PLATE, ModBlocks.PALM_BUTTON});
        register(map, ModBlocks.PALM_LEAVES.asItem(), "palm_leaves", "Hojas de Palmera");
        register(map, ModBlocks.PALM_SAPLING.asItem(), "palm_sapling", "Brote de Palmera");
        register(map, ModBlocks.COCONUT_BLOCK.asItem(), "coconut_block", "Coco Colgante");

        registerWoodFamilyTargets(map, "mango_log", "Tronco de Mango", "mango_planks", "Tablones de Mango",
                new Block[]{ModBlocks.MANGO_LOG, ModBlocks.STRIPPED_MANGO_LOG, ModBlocks.MANGO_WOOD, ModBlocks.STRIPPED_MANGO_WOOD},
                new Block[]{ModBlocks.MANGO_PLANKS, ModBlocks.MANGO_STAIRS, ModBlocks.MANGO_SLAB, ModBlocks.MANGO_FENCE,
                        ModBlocks.MANGO_FENCE_GATE, ModBlocks.MANGO_DOOR, ModBlocks.MANGO_TRAPDOOR,
                        ModBlocks.MANGO_PRESSURE_PLATE, ModBlocks.MANGO_BUTTON});
        register(map, ModBlocks.MANGO_LEAVES.asItem(), "mango_leaves", "Hojas de Árbol de Mango");
        register(map, ModBlocks.MANGO_SAPLING.asItem(), "mango_sapling", "Brote de Mango");

        registerWoodFamilyTargets(map, "banana_log", "Tronco de Platanero", "banana_planks", "Tablones de Platanero",
                new Block[]{ModBlocks.BANANA_LOG, ModBlocks.STRIPPED_BANANA_LOG, ModBlocks.BANANA_WOOD, ModBlocks.STRIPPED_BANANA_WOOD},
                new Block[]{ModBlocks.BANANA_PLANKS, ModBlocks.BANANA_STAIRS, ModBlocks.BANANA_SLAB, ModBlocks.BANANA_FENCE,
                        ModBlocks.BANANA_FENCE_GATE, ModBlocks.BANANA_DOOR, ModBlocks.BANANA_TRAPDOOR,
                        ModBlocks.BANANA_PRESSURE_PLATE, ModBlocks.BANANA_BUTTON});
        register(map, ModBlocks.BANANA_LEAVES.asItem(), "banana_leaves", "Hojas de Platanero");
        register(map, ModBlocks.BANANA_SAPLING.asItem(), "banana_sapling", "Brote de Platanero");

        registerWoodFamilyTargets(map, "aguacate_log", "Tronco de Aguacate", "aguacate_planks", "Tablones de Aguacate",
                new Block[]{ModBlocks.AGUACATE_LOG, ModBlocks.STRIPPED_AGUACATE_LOG, ModBlocks.AGUACATE_WOOD, ModBlocks.STRIPPED_AGUACATE_WOOD},
                new Block[]{ModBlocks.AGUACATE_PLANKS, ModBlocks.AGUACATE_STAIRS, ModBlocks.AGUACATE_SLAB, ModBlocks.AGUACATE_FENCE,
                        ModBlocks.AGUACATE_FENCE_GATE, ModBlocks.AGUACATE_DOOR, ModBlocks.AGUACATE_TRAPDOOR,
                        ModBlocks.AGUACATE_PRESSURE_PLATE, ModBlocks.AGUACATE_BUTTON});
        register(map, ModBlocks.AGUACATE_LEAVES.asItem(), "aguacate_leaves", "Hojas de Aguacate y Limón");
        register(map, ModBlocks.AGUACATE_SAPLING.asItem(), "aguacate_sapling", "Brote de Aguacate");

        register(map, ModItem.AGUA_DE_COCO, "agua_de_coco", "Agua de Coco");
        register(map, ModItem.AGUACATE, "aguacate", "Aguacate");
        register(map, ModItem.LIMON, "limon", "Limón");
        register(map, ModItem.HOTDOG_VIKINGO, "hotdog_vikingo", "Hotdog Vikingo del OXXO");
        register(map, ModItem.PAPAS_FRITAS, "papas_fritas", "Papas Fritas");
        register(map, ModItem.REBANADA_PIZZA, "rebanada_pizza", "Rebanada de Pizza");
        register(map, ModItem.GALLETA_RELLENA, "galleta_rellena", "Galleta Rellena");
        register(map, ModItem.DONA_GLASEADA, "dona_glaseada", "Dona Glaseada");
        register(map, ModItem.SOPA_MARUCHAN, "sopa_maruchan", "Sopa Maruchan Preparada");
        register(map, ModItem.CAFE_ANDATTI, "cafe_andatti", "Café Andatti");
        register(map, ModItem.REFRESCO_LATA, "refresco_lata", "Refresco en Lata");
        register(map, ModItem.BROCHETA_ASADA, "brocheta_asada", "Brocheta Asada");
        register(map, ModItem.TACO_CARNE_ASADA, "taco_carne_asada", "Taco de Carne Asada");
        register(map, ModItem.TACO_AL_PASTOR, "taco_al_pastor", "Taco al Pastor");
        register(map, ModItem.TACO_DE_BIRRIA, "taco_de_birria", "Taco de Birria");
        register(map, ModItem.TACO_DE_SUADERO, "taco_de_suadero", "Taco de Suadero");
        register(map, ModItem.MANZANA_ESMERALDA, "manzana_esmeralda", "Manzana Esmeralda");

        register(map, ModItem.BOTIQUIN_TACTICO, "botiquin_tactico", "Botiquín del Fri Fayer");
        register(map, ModItem.CAPSULA_RETORNO, "capsula_retorno", "Cápsula de Retorno");
        register(map, ModItem.CORAZON_DE_PIEDRA, "corazon_de_piedra", "Corazón de Piedra");
        register(map, ModItem.GANCHO_IMPULSO, "gancho_impulso", "Gancho de Impulso");
        register(map, ModItem.RADAR_ESTRUCTURAS, "radar_estructuras", "Radar de Estructuras");
        register(map, ModItem.CAJA_MISTERIOSA_DRAFTEA, "caja_misteriosa_draftea", "Caja Misteriosa Draftea");

        register(map, ModItem.MIONLIR, "mionlir", "Mionlir");
        register(map, ModItem.SCARLET_BOW, "scarlet_bow", "Arco Corto Escarlata");
        register(map, ModItem.JOTWILS_ACOUSTIC_BOW, "jotwils_acoustic_bow", "Arco Acústico del Podcast");
        register(map, ModItem.PRESIDENTIAL_SNIPER_BOW, "presidential_sniper_bow", "Arco Táctico Presidencial");
        register(map, ModItem.SALARIO_IMPERIAL_BOW, "salario_imperial_bow", "Arco de Salario Imperial");
        register(map, ModItem.ANORITA_SONIC_BOW, "anorita_sonic_bow", "Arco Abisal de Anorita");
        register(map, ModItem.ASTRALITA_ANTI_BOW, "astralita_anti_bow", "Arco Crómico Rompebarreras");

        itemTargets = map;
        return itemTargets;
    }

    private static void register(Map<Item, AnalysisEntryMeta> map, Item item, String id, String name) {
        if (item != null) {
            map.put(item, new AnalysisEntryMeta(id, name));
        }
    }

    private static void registerWoodFamilyTargets(
            Map<Item, AnalysisEntryMeta> map,
            String logEntryId,
            String logEntryName,
            String planksEntryId,
            String planksEntryName,
            Block[] logBlocks,
            Block[] plankBlocks
    ) {
        for (Block b : logBlocks) {
            if (b != null) {
                register(map, b.asItem(), logEntryId, logEntryName);
            }
        }
        for (Block b : plankBlocks) {
            if (b != null) {
                register(map, b.asItem(), planksEntryId, planksEntryName);
            }
        }
    }

    @Nullable
    public static AnalysisTarget resolveTarget(ServerWorld world, ServerPlayerEntity player) {
        double reach = 8.0D;
        Vec3d eyePos = player.getCameraPosVec(1.0F);
        Vec3d look = player.getRotationVec(1.0F);
        Vec3d maxEnd = eyePos.add(look.multiply(reach));

        BlockHitResult blockHit = world.raycast(new net.minecraft.world.RaycastContext(
                eyePos, maxEnd,
                net.minecraft.world.RaycastContext.ShapeType.OUTLINE,
                net.minecraft.world.RaycastContext.FluidHandling.NONE,
                player
        ));
        double blockDistSq = blockHit.getType() == HitResult.Type.BLOCK
                ? eyePos.squaredDistanceTo(blockHit.getPos())
                : (reach * reach);

        // Buscar entidad viva, ítem en el suelo o cuadro en la línea de visión
        Box searchBox = player.getBoundingBox().stretch(look.multiply(reach)).expand(1.25D);
        Entity bestEntity = null;
        Vec3d bestHitPos = null;
        double bestDistSq = blockDistSq + 0.05D;

        for (Entity candidate : world.getOtherEntities(player, searchBox, e -> e.isAlive() && !e.isSpectator())) {
            Box box = candidate.getBoundingBox().expand(0.32D);
            Optional<Vec3d> hitOpt = box.raycast(eyePos, maxEnd);
            if (hitOpt.isPresent()) {
                double dSq = eyePos.squaredDistanceTo(hitOpt.get());
                if (dSq < bestDistSq && resolveEntityMeta(candidate) != null) {
                    bestDistSq = dSq;
                    bestEntity = candidate;
                    bestHitPos = hitOpt.get();
                }
            }
        }

        if (bestEntity != null) {
            AnalysisEntryMeta meta = resolveEntityMeta(bestEntity);
            if (meta != null) {
                return new AnalysisTarget(meta.entryId(), meta.displayName(), bestHitPos != null ? bestHitPos : bestEntity.getPos());
            }
        }

        if (blockHit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = blockHit.getBlockPos();
            Block block = world.getBlockState(pos).getBlock();
            AnalysisEntryMeta blockMeta = resolveBlockMeta(block);
            if (blockMeta != null) {
                return new AnalysisTarget(blockMeta.entryId(), blockMeta.displayName(), blockHit.getPos());
            }
            AnalysisEntryMeta structureMeta = resolveStructureMeta(world, pos);
            if (structureMeta != null) {
                return new AnalysisTarget(structureMeta.entryId(), structureMeta.displayName(), blockHit.getPos());
            }
        }

        // Ítem sostenido en la otra mano
        ItemStack otherHandStack = player.getMainHandStack().isOf(ModItem.LUPA)
                ? player.getOffHandStack()
                : player.getMainHandStack();
        AnalysisEntryMeta heldMeta = resolveItemStackMeta(otherHandStack);
        if (heldMeta != null) {
            Vec3d frontPos = eyePos.add(look.multiply(1.4D));
            return new AnalysisTarget(heldMeta.entryId(), heldMeta.displayName(), frontPos);
        }

        return null;
    }

    /** Previsualización segura en cliente del objetivo bajo la lupa (sin imports de cliente). */
    @Nullable
    public static AnalysisTarget resolveClientPreviewTarget(
            @Nullable World world,
            @Nullable PlayerEntity player,
            float tickDelta,
            @Nullable Predicate<Entity> clientShadowDetector
    ) {
        if (world == null || player == null) {
            return null;
        }
        double reach = 8.0D;
        Vec3d eyePos = player.getCameraPosVec(tickDelta);
        Vec3d look = player.getRotationVec(tickDelta);
        Vec3d maxEnd = eyePos.add(look.multiply(reach));

        BlockHitResult blockHit = world.raycast(new net.minecraft.world.RaycastContext(
                eyePos, maxEnd,
                net.minecraft.world.RaycastContext.ShapeType.OUTLINE,
                net.minecraft.world.RaycastContext.FluidHandling.NONE,
                player
        ));
        double blockDistSq = blockHit.getType() == HitResult.Type.BLOCK
                ? eyePos.squaredDistanceTo(blockHit.getPos())
                : (reach * reach);

        Box searchBox = player.getBoundingBox().stretch(look.multiply(reach)).expand(1.25D);
        Entity bestEntity = null;
        Vec3d bestHitPos = null;
        double bestDistSq = blockDistSq + 0.05D;

        for (Entity candidate : world.getOtherEntities(player, searchBox, e -> e.isAlive() && !e.isSpectator())) {
            Box box = candidate.getBoundingBox().expand(0.32D);
            Optional<Vec3d> hitOpt = box.raycast(eyePos, maxEnd);
            if (hitOpt.isPresent()) {
                double dSq = eyePos.squaredDistanceTo(hitOpt.get());
                AnalysisEntryMeta candMeta = resolveEntityMetaForPreview(candidate, clientShadowDetector);
                if (dSq < bestDistSq && candMeta != null) {
                    bestDistSq = dSq;
                    bestEntity = candidate;
                    bestHitPos = hitOpt.get();
                }
            }
        }

        if (bestEntity != null) {
            AnalysisEntryMeta meta = resolveEntityMetaForPreview(bestEntity, clientShadowDetector);
            if (meta != null) {
                return new AnalysisTarget(meta.entryId(), meta.displayName(), bestHitPos != null ? bestHitPos : bestEntity.getPos());
            }
        }

        if (blockHit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = blockHit.getBlockPos();
            Block block = world.getBlockState(pos).getBlock();
            AnalysisEntryMeta blockMeta = resolveBlockMeta(block);
            if (blockMeta != null) {
                return new AnalysisTarget(blockMeta.entryId(), blockMeta.displayName(), blockHit.getPos());
            }
            if (DrafteaCasinoManager.isProtectedBlock(world, pos)) {
                return new AnalysisTarget("draftea_tony_diaz", "Casino Draftea Tony Diaz", blockHit.getPos());
            }
            if (LobbyTowerManager.isProtected(world, pos)) {
                return new AnalysisTarget("lobby_tower", "Torre ADN del Lobby", blockHit.getPos());
            }
        }

        ItemStack otherHandStack = player.getMainHandStack().isOf(ModItem.LUPA)
                ? player.getOffHandStack()
                : player.getMainHandStack();
        AnalysisEntryMeta heldMeta = resolveItemStackMeta(otherHandStack);
        if (heldMeta != null) {
            return new AnalysisTarget(heldMeta.entryId(), heldMeta.displayName(), eyePos.add(look.multiply(1.4D)));
        }
        return null;
    }

    @Nullable
    private static AnalysisEntryMeta resolveEntityMetaForPreview(
            Entity entity,
            @Nullable Predicate<Entity> clientShadowDetector
    ) {
        if (clientShadowDetector != null && clientShadowDetector.test(entity)) {
            ArmandoElOrdenManager.ShadowMobKind kind = ArmandoElOrdenManager.ShadowMobKind.fromEntityType(entity.getType());
            if (kind != null) {
                return new AnalysisEntryMeta(kind.getEntryId(), kind.getDisplayName());
            }
            return new AnalysisEntryMeta(
                    ArmandoElOrdenManager.ShadowMobKind.ZOMBIE.getEntryId(),
                    ArmandoElOrdenManager.ShadowMobKind.ZOMBIE.getDisplayName()
            );
        }
        return resolveEntityMeta(entity);
    }

    @Nullable
    private static AnalysisEntryMeta resolveEntityMeta(Entity entity) {
        if (ArmandoElOrdenManager.isShadowMob(entity)) {
            ArmandoElOrdenManager.ShadowMobKind kind = ArmandoElOrdenManager.ShadowMobKind.fromEntityType(entity.getType());
            if (kind != null) {
                return new AnalysisEntryMeta(kind.getEntryId(), kind.getDisplayName());
            }
            return new AnalysisEntryMeta(
                    ArmandoElOrdenManager.ShadowMobKind.ZOMBIE.getEntryId(),
                    ArmandoElOrdenManager.ShadowMobKind.ZOMBIE.getDisplayName()
            );
        }
        if (entity instanceof pruebano1.modid.entity.CajeroOxxoEntity) {
            return new AnalysisEntryMeta("entity_cajero_oxxo", "Cajero del OXXO");
        }
        if (entity instanceof pruebano1.modid.entity.TaqueroEntity) {
            return new AnalysisEntryMeta("entity_el_taquero", "El Taquero");
        }
        if (entity instanceof net.minecraft.entity.passive.VillagerEntity villager) {
            if (villager.getVillagerData().getProfession() == pruebano1.modid.village.ModVillagers.PRIMER_MINISTRO
                    || (villager.hasCustomName() && "Netanyahu".equals(villager.getCustomName().getString()))) {
                return new AnalysisEntryMeta("entity_netanyahu", "Netanyahu");
            }
            return new AnalysisEntryMeta("entity_israelita", "Israelita");
        }
        if (entity instanceof net.minecraft.entity.mob.PillagerEntity) {
            return new AnalysisEntryMeta("entity_mazi_pillager", "Soldado Mazi");
        }
        if (entity instanceof net.minecraft.entity.mob.VindicatorEntity) {
            return new AnalysisEntryMeta("entity_mazi_vindicator", "Oficial Mazi");
        }
        if (entity instanceof PibbleEntity) {
            return new AnalysisEntryMeta("entity_pibble", "Pibble");
        }
        if (entity instanceof ValiiUwuEntity) {
            return new AnalysisEntryMeta("entity_valii_uwu", "Valii Uwu");
        }
        if (entity instanceof RoqueEntity) {
            return new AnalysisEntryMeta("entity_roque", "Roque");
        }
        if (entity instanceof ZioxEntity) {
            return new AnalysisEntryMeta("entity_ziox", "Ziox");
        }
        if (entity instanceof ChurrumaisEntity) {
            return new AnalysisEntryMeta("entity_churrumais", "Churrumais");
        }
        if (entity instanceof CharlieKirkAllyEntity) {
            return new AnalysisEntryMeta("entity_charlie_kirk_ally", "Charlie Kirk (Aliado)");
        }
        if (entity instanceof AmloAllyEntity) {
            return new AnalysisEntryMeta("entity_amlo_ally", "AMLO (Aliado)");
        }
        if (entity instanceof pruebano1.modid.entity.LonTerryMaskShrineEntity) {
            return new AnalysisEntryMeta("lon_terry_mask", "Máscara de Lon Terry");
        }
        if (entity instanceof JefriPensteinEntity) {
            return new AnalysisEntryMeta("entity_jefri_penstein", "Jefri Penstein");
        }
        if (entity instanceof PiDidiEntity) {
            return new AnalysisEntryMeta("entity_pi_didi", "Pi Didi");
        }
        if (entity instanceof YostinBiberEntity) {
            return new AnalysisEntryMeta("entity_yostin_biber", "Yostin Biber");
        }
        if (entity instanceof VitorJugoEntity) {
            return new AnalysisEntryMeta("entity_vitor_jugo", "Vitor Jugo");
        }
        if (entity instanceof FerOvillaEntity) {
            return new AnalysisEntryMeta("entity_fer_ovilla", "Fer Ovilla");
        }
        if (entity instanceof ValentinaPrietaEntity) {
            return new AnalysisEntryMeta("entity_valentina_prieta", "Valentina Prieta");
        }
        if (entity instanceof JoseTorresEntity) {
            return new AnalysisEntryMeta("entity_jose_torres", "José Torres / Jhoseph towers");
        }
        if (entity instanceof MangoProjectileEntity) {
            return new AnalysisEntryMeta("mango", "Mango");
        }
        if (entity instanceof CasaJoseTorresMobEntity jtm) {
            return switch (jtm.getMember()) {
                case GUSGRI -> new AnalysisEntryMeta("entity_gusgri", "Gusgri");
                case TIA_KARI -> new AnalysisEntryMeta("entity_tia_kari", "Tía Kari");
                case CARLITA -> new AnalysisEntryMeta("entity_carlita", "Carlita");
                case GRUPO_FIRME -> new AnalysisEntryMeta("entity_grupo_firme", "Grupo Firme");
            };
        }
        if (entity instanceof CharlieKirkEntity) {
            return new AnalysisEntryMeta("entity_charlie_kirk", "Charlie Kirk");
        }
        if (entity instanceof DonaldTrumpEntity) {
            return new AnalysisEntryMeta("entity_donald_trump", "Donald Trump");
        }
        if (entity instanceof ChapitoEntity) {
            return new AnalysisEntryMeta("entity_chapito", "El Chapito");
        }
        if (entity instanceof MaduroEntity) {
            return new AnalysisEntryMeta("entity_maduro", "Maduro");
        }
        if (entity instanceof WhiteHousePrisonerEntity prisoner && prisoner.getKind() == WhiteHousePrisonerEntity.Kind.PI_DIDI) {
            return new AnalysisEntryMeta("entity_pi_didi_prisionero", "Pi Didi Prisionero");
        }
        if (entity instanceof pruebano1.modid.entity.HiplerEntity) {
            return new AnalysisEntryMeta("entity_hipler", "Hipler");
        }
        if (entity instanceof pruebano1.modid.entity.AmloEntity) {
            return new AnalysisEntryMeta("entity_amlo", "AMLO");
        }
        if (entity instanceof pruebano1.modid.entity.ClaudiaSheinbaumEntity) {
            return new AnalysisEntryMeta("entity_claudia_sheinbaum", "Claudia Sheinbaum");
        }
        if (entity instanceof PalacioNacionalMobEntity palacioMob) {
            return switch (palacioMob.getVariant()) {
                case ABANDERADO -> new AnalysisEntryMeta("entity_palacio_abanderado", "Militante de Morena");
                case SERVIDOR_NACION -> new AnalysisEntryMeta("entity_palacio_servidor_nacion", "Servidor de la Nación");
                case VOCERO_MANANERA -> new AnalysisEntryMeta("entity_palacio_vocero_mananera", "Vocero de la Mañanera");
                case GRANADERO -> new AnalysisEntryMeta("entity_palacio_granadero", "Granadero del Zócalo");
            };
        }
        if (entity instanceof pruebano1.modid.entity.BienestarCardProjectileEntity) {
            return new AnalysisEntryMeta("bienestar_card", "Tarjeta del Banco del Bienestar");
        }
        if (entity instanceof pruebano1.modid.entity.DespensaDifProjectileEntity) {
            return new AnalysisEntryMeta("entity_amlo", "AMLO");
        }
        if (entity instanceof WhiteHouseGuardEntity guard) {
            return switch (guard.getWeaponStyle()) {
                case PISTOL -> new AnalysisEntryMeta("entity_white_house_guard_pistol", "Agente de Seguridad (Pistola)");
                case ASSAULT_RIFLE -> new AnalysisEntryMeta("entity_white_house_guard_rifle", "Agente de Seguridad (Rifle de Asalto)");
                case BAZOOKA -> new AnalysisEntryMeta("entity_white_house_guard_bazooka", "Agente de Seguridad (Bazooka)");
            };
        }
        if (entity instanceof TonyFase1Entity) {
            return new AnalysisEntryMeta("entity_tony_fase1", "Tony Fase 1");
        }
        if (entity instanceof TonyFase2Entity) {
            return new AnalysisEntryMeta("entity_tony_fase2", "Tony Fase 2");
        }
        if (entity instanceof TonyFase3Entity) {
            return new AnalysisEntryMeta("entity_tony_fase3", "Tony Fase 3");
        }
        if (entity instanceof DamaDelAbismoEntity) {
            return new AnalysisEntryMeta("entity_dama_del_abismo", "Debani");
        }
        if (entity instanceof AntiLonTerryEntity) {
            return new AnalysisEntryMeta("entity_anti_lon_terry", "Anti Lon Terry");
        }
        if (entity instanceof pruebano1.modid.entity.EndWhaleEntity) {
            return new AnalysisEntryMeta("entity_end_whale", "Ballena del End");
        }
        if (entity instanceof AbyssalWaterBoltEntity) {
            return new AnalysisEntryMeta("abyssal_water_bolt", "Esfera de Presión Subacuática");
        }
        if (entity instanceof AnoritaTridentEntity) {
            return new AnalysisEntryMeta("anorita_trident", "Tridente de Anorita");
        }
        if (entity instanceof NinaFubolitaEntity) {
            return new AnalysisEntryMeta("entity_nina_fubolita", "La Niña Futbolista");
        }
        if (entity instanceof NinaFutbolistaEntity) {
            return new AnalysisEntryMeta("entity_nina_futbolista", "Niña Futbolista");
        }
        if (entity instanceof SoccerBallProjectileEntity) {
            return new AnalysisEntryMeta("soccer_ball", "Balón de Fútbol");
        }
        if (entity instanceof MolotovProjectileEntity) {
            return new AnalysisEntryMeta("molotov_cocktail", "Cóctel Molotov");
        }
        if (entity instanceof BetitoVomitEntity) {
            return new AnalysisEntryMeta("betito_vomit", "Vómito Tóxico de Betito");
        }
        if (entity instanceof BetitoEntity) {
            return new AnalysisEntryMeta("entity_betito", "Betito");
        }
        if (entity instanceof CisternaHoodedEntity hooded) {
            return switch (hooded.getVariant()) {
                case MOLOTOV -> new AnalysisEntryMeta("entity_cisterna_hooded_molotov", "Buscadora Incendiaria");
                case SIGN -> new AnalysisEntryMeta("entity_cisterna_hooded_sign", "Buscadora del Cartel");
                case PEPPER_GAS -> new AnalysisEntryMeta("entity_cisterna_hooded_gas", "Buscadora de Gas");
                case BLOATED_BOMBER -> new AnalysisEntryMeta("entity_cisterna_hooded_bloated", "La gran buscadora");
                case FEMINISTA -> new AnalysisEntryMeta("entity_feminista", "Feminista");
            };
        }
        if (entity instanceof ItemEntity itemEntity) {
            return resolveItemStackMeta(itemEntity.getStack());
        }
        if (entity instanceof ItemFrameEntity frame) {
            return resolveItemStackMeta(frame.getHeldItemStack());
        }
        return null;
    }

    @Nullable
    private static AnalysisEntryMeta resolveBlockMeta(Block block) {
        if (block == ModBlocks.JEFRI_MAILBOX) {
            return new AnalysisEntryMeta("jefri_mailbox", "Buzón de Jefri");
        }
        if (block == ModBlocks.WHITE_HOUSE_MAILBOX) {
            return new AnalysisEntryMeta("white_house_mailbox", "Buzón de la Casa Blanca");
        }
        if (block == ModBlocks.PRIME_MINISTER_CARTOGRAPHY_TABLE) {
            return new AnalysisEntryMeta("prime_minister_cartography_table", "Cartografía del Primer Ministro");
        }
        if (block == ModBlocks.AMLO_STATUE) {
            return new AnalysisEntryMeta("amlo_statue", "Estatua de AMLO");
        }
        if (block == ModBlocks.CASILLA_ELECTORAL) {
            return new AnalysisEntryMeta("casilla_electoral", "Casilla Electoral");
        }
        if (block == ModBlocks.PODCAST_CASSETTE) {
            return new AnalysisEntryMeta("podcast_cassette", "Cassete de Podcast");
        }
        if (block == ModBlocks.PODCAST_MICROPHONE) {
            return new AnalysisEntryMeta("podcast_microphone", "Micrófono de Podcast");
        }
        if (block == ModBlocks.CISTERNA_HATCH) {
            return new AnalysisEntryMeta("cisterna_hatch", "Tapa de La Cisterna");
        }
        if (block == ModBlocks.SOCCER_BALL_BLOCK) {
            return new AnalysisEntryMeta("soccer_ball", "Balón de Fútbol");
        }
        if (block == ModBlocks.FOREST_WALL_NOTICE || block == ModBlocks.FOREST_GROUND_NOTICE) {
            return new AnalysisEntryMeta("cisterna", "La Cisterna");
        }
        if (block == ModBlocks.DRAFTEA) {
            return new AnalysisEntryMeta("draftea", "Máquina Draftea");
        }
        if (block == ModBlocks.MESA_DRAFTEA_DIAZ) {
            return new AnalysisEntryMeta("mesa_draftea_diaz", "Mesa Draftea Diaz");
        }
        if (block == ModBlocks.RULETA_TODO_O_NADA) {
            return new AnalysisEntryMeta("ruleta_todo_o_nada", "Ruleta de Todo o Nada");
        }
        if (block == ModBlocks.DEATH_MURAL) {
            return new AnalysisEntryMeta("death_mural", "Mural de Muertes");
        }
        if (block == ModBlocks.ANTI_GLITCH_BLOCK) {
            return new AnalysisEntryMeta("anti_glitch_block", "Bloque Glitch Anti");
        }
        if (block == ModBlocks.ANTI_ERROR_CORE) {
            return new AnalysisEntryMeta("anti_error_core", "Núcleo de Error Anti");
        }
        if (block == ModBlocks.ANTI_CORRUPTED_VOID) {
            return new AnalysisEntryMeta("anti_corrupted_void", "Vacío Corrupto Anti");
        }
        if (block == ModBlocks.ANTI_FORCE_FIELD) {
            return new AnalysisEntryMeta("anti_force_field", "Campo de Fuerza Dimensional");
        }
        if (block == ModBlocks.MARIJUANA_CROP) {
            return new AnalysisEntryMeta("marijuana", "Marihuana");
        }
        return getItemTargets().get(block.asItem());
    }

    @Nullable
    private static AnalysisEntryMeta resolveItemStackMeta(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        if (pruebano1.modid.item.MarijuanaFoodHelper.isMarijuanaInfused(stack)) {
            return new AnalysisEntryMeta("marijuana_infused_food", "Comida Potenciada con Marihuana");
        }
        return getItemTargets().get(stack.getItem());
    }

    @Nullable
    private static AnalysisEntryMeta resolveStructureMeta(ServerWorld world, BlockPos pos) {
        if (DrafteaCasinoManager.isInSafeZone(world, pos)) {
            return new AnalysisEntryMeta("draftea_tony_diaz", "Casino Draftea Tony Diaz");
        }
        if (LobbyTowerManager.isProtected(world, pos)) {
            return new AnalysisEntryMeta("lobby_tower", "Torre ADN del Lobby");
        }
        if (IslaPensteinStructure.isPosOnIsland(world, pos)) {
            return new AnalysisEntryMeta("isla_penstein", "Isla Penstein");
        }
        if (CasaJoseTorresStructure.isPosInCasaJoseTorres(world, pos)) {
            return new AnalysisEntryMeta("casa_jose_torres", "Casa de José Torres");
        }
        if (CasaBlancaStructure.isPosInCasaBlanca(world, pos)) {
            return new AnalysisEntryMeta("casa_blanca", "La Casa Blanca");
        }
        if (PalacioNacionalStructure.isPosInPalacioNacional(world, pos)) {
            return new AnalysisEntryMeta("palacio_nacional", "El Palacio Nacional de México");
        }
        if (CisternaStructure.isPosInCisterna(world, pos)) {
            return new AnalysisEntryMeta("cisterna", "La Cisterna");
        }
        if (AntiLonTerryDungeonStructure.isPosInDungeonBounds(world, pos)) {
            return new AnalysisEntryMeta("anti_lon_terry_dungeon", "Zona Anti");
        }
        net.minecraft.world.gen.StructureAccessor accessor = world.getStructureAccessor();
        net.minecraft.structure.StructureStart modernStart = accessor.getStructureContaining(pos, ModTags.MODERN_ESTABLISHMENTS);
        if (modernStart != null && modernStart.hasChildren()) {
            if (modernStart.getStructure() instanceof ModernEstablishmentStructure mes && mes.getVariant() == 1) {
                return new AnalysisEntryMeta("taqueria_urbana", "Taquería Urbana");
            }
            return new AnalysisEntryMeta("oxxo_store", "Tienda OXXO");
        }
        net.minecraft.structure.StructureStart maziStart = accessor.getStructureContaining(pos, ModTags.MAZI_MILITARY_BASES);
        if (maziStart != null && maziStart.hasChildren()) {
            if (maziStart.getStructure() instanceof MaziMilitaryBaseStructure mmbs) {
                return switch (mmbs.getVariant()) {
                    case 1 -> new AnalysisEntryMeta("mazi_watchtower_base", "Torre Vigía Blindada Mazi");
                    case 2 -> new AnalysisEntryMeta("mazi_armored_barracks", "Cuartel Blindado Mazi");
                    case 3 -> new AnalysisEntryMeta("mazi_mercancia_depot", "Depósito y Búnker de Mercancía");
                    default -> new AnalysisEntryMeta("mazi_military_bases", "Bases Militares Mazis");
                };
            }
            return new AnalysisEntryMeta("mazi_military_bases", "Bases Militares Mazis");
        }
        boolean isPillagerOutpost = world.getRegistryManager()
                .getOrThrow(net.minecraft.registry.RegistryKeys.STRUCTURE)
                .getOptional(net.minecraft.world.gen.structure.StructureKeys.PILLAGER_OUTPOST)
                .map(entry -> accessor.getStructureContaining(pos, entry.value()).hasChildren())
                .orElse(false);
        if (isPillagerOutpost) {
            return new AnalysisEntryMeta("mazi_military_bases", "Bases Militares Mazis");
        }
        net.minecraft.structure.StructureStart villageStart = accessor.getStructureContaining(pos, net.minecraft.registry.tag.StructureTags.VILLAGE);
        if (villageStart != null && villageStart.hasChildren()) {
            return new AnalysisEntryMeta("aldeas_israelitas", "Aldeas Israelitas");
        }
        return null;
    }
}
