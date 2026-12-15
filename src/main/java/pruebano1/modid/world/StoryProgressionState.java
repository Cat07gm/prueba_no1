package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.item.Top1SpecialItemHelper;
import pruebano1.modid.network.StoryProgressionSyncPayload;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class StoryProgressionState extends PersistentState {

    private static final String STATE_KEY = Prueba_no1.MOD_ID + "_story_progression";

    public enum StoryStep {
        TALK_PIBBLE_INTRO(
                "talk_pibble_intro",
                "Etapa I - Inicio",
                "Habla con Pibble",
                "Azotea de la Torre ADN del Lobby",
                "Acércate con todos Los MoMos a la azotea del Lobby y habla con Pibble para arrancar la historia.",
                "Pibble",
                "pibble"
        ),
        TALK_VALII_INTRO(
                "talk_valii_intro",
                "Etapa I - Aliados",
                "Habla con Valii Uwu",
                "Azotea de la Torre ADN del Lobby",
                "Platica con Valii Uwu ahí en la azotea del Lobby. Todos tienen que estar cerca para desbloquear su diálogo.",
                "Valii Uwu",
                "valii_uwu"
        ),
        TALK_ROQUE_INTRO(
                "talk_roque_intro",
                "Etapa I - La Moto Perdida",
                "Habla con Roque",
                "Azotea de la Torre ADN del Lobby",
                "Habla con Roque en la azotea del Lobby sobre la moto que le bajaron y la marca rara de TOP 1 de Reynosa Tamaulipas.",
                "Roque",
                "roque"
        ),
        TALK_GUARDIA_TONY_QUEST(
                "talk_guardia_tony_quest",
                "Etapa I - Draftea",
                "Habla con Guardia Tony",
                "Casino Draftea Tony Diaz (enfrente del Lobby)",
                "Baja al casino Draftea Tony Diaz enfrente del Lobby y habla con cualquiera de los Guardias Tony.",
                "Guardia Tony",
                "guardia_tony"
        ),
        FIND_CHURRUMAIS(
                "find_churrumais",
                "Etapa I - Perro Perdido",
                "Encuentra a Churrumais",
                "Aldea israelita marcada en el mapa de Guardia Tony",
                "Sigue el mapa con la ubicación exacta de la aldea que te dio Guardia Tony y busca a Churrumais en la plaza del pueblo. De paso pasa con Netanyahu.",
                "Churrumais",
                "churrumais"
        ),
        RETURN_CHURRUMAIS_TONY(
                "return_churrumais_tony",
                "Etapa I - De Vuelta a Draftea",
                "Lleva a Churrumais con Guardia Tony",
                "Casino Draftea Tony Diaz",
                "Lleva a Churrumais cargado (agáchate con las manos vacías si usas Carry On) o caminando hasta el casino Draftea Tony Diaz y habla otra vez con Guardia Tony.",
                "Guardia Tony",
                "guardia_tony"
        ),
        INVESTIGATE_WORLD_LUPA(
                "investigate_world_lupa",
                "Acto 1 - Primeras Pistas",
                "Escanea 5 elementos con la Lupa",
                "Aldeas, OXXOs, árboles frutales y menas de Escarlata",
                "Antes de abrir rutas peligrosas, usen su Lupa para registrar 5 entradas distintas de la Enciclopedia con la tecla G (Escarlata, Israelitas, OXXOs, Taquerías o árboles nuevos).",
                "Lupa",
                ""
        ),
        STOCK_URBAN_SUPPLIES(
                "stock_urban_supplies",
                "Acto 1 - Expedición Urbana",
                "Forja Arco y Brazalete de Escarlata",
                "Mesa de Crafteo / Draftea (reportar a Guardia Tony)",
                "Forjen un Arco Corto Escarlata y 1 Brazalete de Escarlata (7 Lingotes de Escarlata y 1 Diamante) para mostrárselos a Guardia Tony en Draftea.",
                "Guardia Tony",
                "guardia_tony"
        ),
        RECOVER_MAZI_DOSSIER(
                "recover_mazi_dossier",
                "Acto 1 - Inteligencia Mazi",
                "Consigue el Expediente Cifrado Mazi",
                "Bases Militares Mazis (entregar a Guardia Tony)",
                "Ubiquen y asalten una Base Militar Mazi para sacar el Expediente Cifrado Mazi de sus cofres o jefes y llévenselo a Guardia Tony en Draftea para habilitar Isla Penstein.",
                "Guardia Tony",
                "guardia_tony"
        ),
        DEFEAT_JEFRI_PENSTEIN(
                "defeat_jefri_penstein",
                "Etapa I - Isla Penstein",
                "Derrota a Jefri Penstein",
                "Isla Penstein (mapa con Netanyahu en aldeas israelitas)",
                "Cómprale el mapa a Netanyahu en una aldea israelita, ve a Isla Penstein con equipo y Arco Escarlata, derrota a Pi Didi por la Orden de arresto y baja a Jefri Penstein por Milofans.",
                "Jefri Penstein",
                ""
        ),
        RESCUE_ZIOX_ISLA(
                "rescue_ziox_isla",
                "Etapa II - El Hermano Mayor",
                "Habla con Ziox",
                "Isla Penstein (junto a donde cayó Jefri)",
                "Ziox estaba encerrado en Isla Penstein. Acércate con todos Los MoMos y habla con él antes de seguir.",
                "Ziox",
                "ziox"
        ),
        TALK_ZIOX_LOBBY_ARRIVAL(
                "talk_ziox_lobby_arrival",
                "Etapa II - Reagrupamiento",
                "Recibe a Ziox en el Lobby",
                "Azotea de la Torre ADN del Lobby",
                "Ziox regresó a salvo a la Torre del Lobby. Reúnanse con Pibble, Valii y Roque en la azotea para trazar la ruta hacia la Mansión de Hielo.",
                "Ziox",
                "ziox"
        ),
        BUILD_TERRY_BEACON(
                "build_terry_beacon",
                "Acto 2 - Antena de Rastreo",
                "Construye la Baliza Rastreadora Terry",
                "Terreno abierto (a más de 80 bloques del Lobby/Draftea)",
                "La carta de Etapa II de Netanyahu está bloqueada por interferencia del Efecto Terry: craftea la Baliza Terry, arma una base 3x3 de Bloques de Escarlata a cielo abierto (>80m del Lobby/Draftea) y actívala para despejar la señal.",
                "Baliza Terry",
                ""
        ),
        TALK_TONY_KOTEX_INTEL(
                "talk_tony_kotex_intel",
                "Acto 2 - El Rastro de Hielo",
                "Habla con Guardia Tony sobre Netanyahu",
                "Casino Draftea Tony Diaz (muestra Toalla Kotex o mapa)",
                "La Baliza despejó la interferencia, detectó frío extremo y destrabó el mapa de la Casa de José Torres con Netanyahu. Bajen al Casino Draftea con al menos una Toalla Kotex de Jefri (o el mapa/GTA6) y platiquen con Guardia Tony.",
                "Guardia Tony",
                "guardia_tony"
        ),
        TALK_VALII_NETHER_HEAT(
                "talk_valii_nether_heat",
                "Acto 2 - Contramedida Térmica",
                "Consulta a Valii Uwu sobre el frío",
                "Azotea de la Torre ADN del Lobby",
                "El clima de José Torres congela el Escarlata común. Hablen con Valii Uwu en el Lobby para aprender cómo forjar Diamante Térmico y Escarlata Jotwils.",
                "Valii Uwu",
                "valii_uwu"
        ),
        CHECK_JOTWILS_THERMAL_GEAR(
                "check_jotwils_thermal_gear",
                "Acto 2 - Equipo Jotwils",
                "Muestra equipo térmico a Valii Uwu",
                "Forja / Nether / OXXO, después Lobby con Valii Uwu",
                "Consigan un Diamante Térmico, Brazalete de Calor o cualquier pieza Escarlata Jotwils (o superior) y muéstrenselo a Valii Uwu en el Lobby.",
                "Valii Uwu",
                "valii_uwu"
        ),
        FORGE_SQUAD_MIONLIR(
                "forge_squad_mionlir",
                "Acto 2 - Soporte Pesado",
                "Forja el martillo Mionlir para el equipo",
                "Mesa de Crafteo, después Azotea del Lobby con Ziox",
                "Las hordas heladas destrozan armaduras: forjen el martillo Mionlir (Bloques de Hierro, Bloque de Esmeralda y Pizarra Profunda Rocosa) para reparar armaduras con XP y muéstrenselo a Ziox en el Lobby.",
                "Ziox",
                "ziox"
        ),
        DEFEAT_JOSE_TORRES(
                "defeat_jose_torres",
                "Etapa II - Mansión de Hielo",
                "Derrota a José Torres",
                "Casa de José Torres (mapa con Netanyahu en aldeas israelitas)",
                "Consigue el mapa con Netanyahu, afina opcionalmente el Arco Acústico en el Micrófono del Estudio y usa el Acordeon en el Cassete de Podcast para vencer a José Torres por GTA6 en físico.",
                "José Torres",
                ""
        ),
        TALK_ZIOX_POST_JOSE(
                "talk_ziox_post_jose",
                "Etapa II - Segundo Objeto",
                "Reporta GTA6 a Ziox en el Lobby",
                "Azotea de la Torre ADN del Lobby",
                "Regresa a la azotea del Lobby con el equipo y habla con Ziox para asegurar GTA6 en físico y rastrear el tercer objeto rumbo a La Casa Blanca.",
                "Ziox",
                "ziox"
        ),
        TALK_TONY_WHITE_HOUSE_TIPS(
                "talk_tony_white_house_tips",
                "Acto 2 - Soplo de Draftea",
                "Consulta a Guardia Tony sobre los Mazis",
                "Casino Draftea Tony Diaz",
                "Baja a Draftea con Los MoMos para que Guardia Tony les pase ubicación de patrullas Mazis y recetas de comida infusionada antes de asaltar bases.",
                "Guardia Tony",
                "guardia_tony"
        ),
        INTERCEPT_MAZI_COMMANDER(
                "intercept_mazi_commander",
                "Acto 2 - Ruta Diplomática",
                "Obtén la Credencial Diplomática Mazi",
                "Bases Militares / Raids Mazis (entregar a Ziox)",
                "Intercepta un Mazi Inmortal o al líder Hipler en una Base Militar o Raid para conseguir la Credencial Diplomática y llévasela a Ziox en el Lobby.",
                "Ziox",
                "ziox"
        ),
        FORGE_REFINED_SCARLET_GEAR(
                "forge_refined_scarlet_gear",
                "Etapa III - Escarlata Refinado",
                "Muestra Escarlata Refinado a Ziox",
                "Mesa de Herrería / Horno, después Lobby con Ziox",
                "El fuego pesado de La Casa Blanca perfora armaduras débiles. Forjen al menos un Lingote, pieza o arma de Escarlata Refinado (o superior) y muéstrenselo a Ziox.",
                "Ziox",
                "ziox"
        ),
        PREPARE_COMBAT_RATIONS_ROQUE(
                "prepare_combat_rations_roque",
                "Etapa III - Provisiones Tácticas",
                "Lleva raciones de combate a Roque",
                "Azotea de la Torre ADN del Lobby",
                "Antes de tocar el buzón de La Casa Blanca, preparen comida infusionada con Marihuana (o comida dorada del mod) y un Botiquín del Fri Fayer para mostrárselos a Roque.",
                "Roque",
                "roque"
        ),
        DEFEAT_CHARLIE_KIRK(
                "defeat_charlie_kirk",
                "Etapa III - La Casa Blanca",
                "Derrota a Charlie Kirk y Donald Trump",
                "La Casa Blanca (mapa con Netanyahu en aldeas israelitas)",
                "Cómprale el mapa a Netanyahu, lleva un Permiso para portar armas al buzón Sur y derrota a Charlie Kirk y Donald Trump por Pormhub.",
                "Charlie Kirk",
                ""
        ),
        RECRUIT_CHARLIE_KIRK(
                "recruit_charlie_kirk",
                "Etapa III - Alianza",
                "Habla con Charlie Kirk",
                "Salón Principal de La Casa Blanca (o Torre del Lobby)",
                "Después de tumbarlo, habla con Charlie Kirk para cerrar la alianza contra los mazis y abrir el acceso a las celdas subterráneas.",
                "Charlie Kirk",
                "charlie_kirk_ally"
        ),
        TALK_LOBBY_POST_CASA_BLANCA(
                "talk_lobby_post_casa_blanca",
                "Etapa IV - Rumbo al Zócalo",
                "Reúnete con Ziox y Charlie en el Lobby",
                "Azotea de la Torre ADN del Lobby",
                "Regresen juntos a la azotea del Lobby para integrar a Charlie Kirk al escuadrón y ubicar la pista del cuarto objeto en México.",
                "Ziox",
                "ziox"
        ),
        SMUGGLE_MADURO_CONTRABAND(
                "smuggle_maduro_contraband",
                "Acto 3 - Trato Subterráneo",
                "Negocia con Maduro y reporta a Charlie",
                "Celdas de La Casa Blanca, después Lobby con Charlie Kirk",
                "Bajen a las celdas bajo La Casa Blanca, cambien divisas con Nicolás Maduro por Salariado Mínimo o Arco Táctico Presidencial y muéstrenselo a Charlie Kirk en el Lobby.",
                "Charlie Kirk",
                "charlie_kirk_ally"
        ),
        FORGE_IMPERIAL_ARSENAL(
                "forge_imperial_arsenal",
                "Acto 3 - Jade Volcánico",
                "Forja Salario Imperial y reporta a Roque",
                "Minas Profundas y Herrería, después Lobby con Roque",
                "Minen Jade Volcánico en las profundidades, fundan Lingotes de Salario Imperial y muestren su primer lingote, arma, arco o pieza de armadura a Roque en el Lobby.",
                "Roque",
                "roque"
        ),
        TALK_TONY_PALACIO_BRIEFING(
                "talk_tony_palacio_briefing",
                "Etapa IV - Operación Zócalo",
                "Pide el briefing del Palacio a Guardia Tony",
                "Casino Draftea Tony Diaz",
                "Con el equipo de Salario Imperial listo, bajen a Draftea para que Guardia Tony les explique cómo funcionan la INE, las Tarjetas del Bienestar y la Casilla Electoral.",
                "Guardia Tony",
                "guardia_tony"
        ),
        DEFEAT_PALACIO_NACIONAL(
                "defeat_palacio_nacional",
                "Etapa IV - El Palacio Nacional",
                "Derrota a AMLO y Claudia Sheinbaum",
                "El Palacio Nacional (mapa con Netanyahu en aldeas israelitas)",
                "Consigue el mapa con Netanyahu, invoca a AMLO en el Zócalo por la INE y Tarjetas del Bienestar, y vence a Claudia Sheinbaum en la Casilla Electoral para recuperar la Moto de Roque.",
                "Claudia Sheinbaum",
                ""
        ),
        RECRUIT_AMLO_POST_CLAUDIA(
                "recruit_amlo_post_claudia",
                "Etapa IV - Sobreviviente",
                "Habla con AMLO",
                "Patio del Palacio Nacional (o Torre del Lobby)",
                "AMLO sobrevivió y se enteró de que van para La Cisterna. Habla con él para que se sume al equipo.",
                "AMLO",
                "amlo_ally"
        ),
        TALK_ROQUE_MOTO_REUNION(
                "talk_roque_moto_reunion",
                "Etapa V - La Moto Recuperada",
                "Enséñale su Moto a Roque en el Lobby",
                "Azotea de la Torre ADN del Lobby",
                "Vuelvan a la azotea del Lobby para entregarle a Roque su Moto de regreso y escuchar el aviso de AMLO sobre el abismo de La Cisterna.",
                "Roque",
                "roque"
        ),
        TALK_ZIOX_CISTERNA_TRAIL(
                "talk_ziox_cisterna_trail",
                "Etapa V - Pistas del Sixseven",
                "Traza el plan de La Cisterna con Ziox",
                "Azotea de la Torre ADN del Lobby",
                "Platiquen con Ziox en el Lobby sobre La Cisterna, la cancha sellada del estadio subterráneo, el Pergamino del Abismo y el mineral Anorita.",
                "Ziox",
                "ziox"
        ),
        FORGE_ANORITA_ALLOY_VALII(
                "forge_anorita_alloy_valii",
                "Acto 4 - Metal Abisal",
                "Muestra Anorita en Bruto a Valii Uwu",
                "Minas Profundas (-50 a 20), después Lobby con Valii Uwu",
                "Exploren las capas profundas en busca de Anorita en Bruto y llévensela a Valii Uwu para comprobar su resistencia al Efecto Terry.",
                "Valii Uwu",
                "valii_uwu"
        ),
        STOCK_CISTERNA_UTILITIES_TONY(
                "stock_cisterna_utilities_tony",
                "Acto 4 - Equipo de Descenso",
                "Prepara movilidad y suministros con Tony",
                "Máquinas Draftea / Crafteo, después Draftea con Guardia Tony",
                "Para bajar y subir la espiral de La Cisterna, junten un Tridente de Anorita o un Gancho de Impulso (premio muy raro en Máquinas Draftea), junto con un Botiquín del Fri Fayer o Cóctel Molotov para Guardia Tony.",
                "Guardia Tony",
                "guardia_tony"
        ),
        CHECK_CISTERNA_ARMOR_CHARLIE(
                "check_cisterna_armor_charlie",
                "Acto 4 - Revisión Táctica",
                "Muestra equipo de combate Anorita a Charlie",
                "Herrería / Forja, después Lobby con Charlie Kirk",
                "Antes de bajar con Debani, Charlie Kirk quiere ver al escuadrón armado: forjen al menos una pieza de armadura, espada, tridente o brazalete de Anorita (o superior).",
                "Charlie Kirk",
                "charlie_kirk_ally"
        ),
        PREPARE_ABYSSAL_EXPEDITION(
                "prepare_abyssal_expedition",
                "Acto 4 - Junta Final Abisal",
                "Recibe la bendición del Bienestar con AMLO",
                "Azotea de la Torre ADN del Lobby",
                "Con equipo Anorita y Gancho o Botiquín listos, hablen con AMLO en el Lobby para repasar el ritual del Balón y el Pergamino en la cancha de La Cisterna.",
                "AMLO",
                "amlo_ally"
        ),
        DEFEAT_DEBANI(
                "defeat_debani",
                "Etapa V - La Cisterna",
                "Derrota a Debani",
                "La Cisterna (mapa con Netanyahu en aldeas israelitas)",
                "Cómprale el mapa a Netanyahu, coloca el balón en la cancha, baja la espiral y derrota a Debani por el Sixseven y el Arco Abisal de Anorita.",
                "Debani",
                ""
        ),
        TALK_PIBBLE_POST_DEBANI(
                "talk_pibble_post_debani",
                "Acto 5 - Realidad Fracturada",
                "Habla con Pibble sobre las Grietas",
                "Azotea de la Torre ADN del Lobby",
                "Con 5 de 6 Objetos TOP 1 reunidos el Efecto Terry está abriendo fisuras. Regresen al Lobby y hablen con Pibble y Ziox para recibir los 4 bloques de Brecha Glitch.",
                "Pibble",
                "pibble"
        ),
        SEAL_GLITCH_BREACHES(
                "seal_glitch_breaches",
                "Acto 5 - Grietas del Mundo",
                "Sella 4 Brechas Glitch",
                "Overworld / End (usa Bloques de Brecha Glitch)",
                "Anti Lon Terry está rompiendo la realidad. Coloquen y activen 4 Brechas Glitch en equipo lejos de zonas seguras (+56m del Lobby/Draftea) para derrotar sus oleadas corruptas.",
                "Brecha Glitch",
                ""
        ),
        TALK_ZIOX_ASTRAL_FORGE(
                "talk_ziox_astral_forge",
                "Acto 5 - Tormenta Crómica",
                "Habla con Ziox sobre la Fulgurita",
                "Azotea de la Torre ADN del Lobby",
                "Con las 4 Brechas Glitch selladas, vuelvan al Lobby con Ziox para aprender a canalizar descargas eléctricas de Fulgurita en un Pararrayos y forjar Astralita Crómica.",
                "Ziox",
                "ziox"
        ),
        HARVEST_CHROMIC_LIGHTNING(
                "harvest_chromic_lightning",
                "Acto 5 - Tormenta Crómica",
                "Canaliza 3 Descargas en Pararrayos",
                "Terreno abierto (+48m de hubs) con Pararrayos y Arena",
                "Coloquen un Pararrayos rodeado de Arena o Arena Roja a cielo abierto (+48m del Lobby/Draftea) y hagan clic derecho con una Perla de Ender 3 veces (o reciban rayos de tormenta) para cristalizar Fulgurita Eléctrica y despejar la estática del End.",
                "Pararrayos (Fulgurita)",
                ""
        ),
        CHECK_SCARTY_AND_CROMICA_ROQUE(
                "check_scarty_and_cromica_roque",
                "Etapa VI - Equipo de Vacío",
                "Muestra Astralita Crómica y Alas Scarty a Roque",
                "Crafteo / End, después Lobby con Roque",
                "El puente de Zona Anti cruza el vacío del End. Forjen equipo o lingote de Astralita Crómica y unas Alas Scarty (o Gancho de Impulso) para enseñárselos a Roque en el Lobby.",
                "Roque",
                "roque"
        ),
        TALK_ZIOX_PRE_ZONA_ANTI(
                "talk_ziox_pre_zona_anti",
                "Etapa VI - Arco Rompebarreras y Reunión",
                "Forja el Arco Crómico y habla con Ziox",
                "Pararrayos a cielo abierto, después Azotea de la Torre ADN del Lobby",
                "Transmuten el Arco Abisal de Anorita haciendo clic derecho con él sobre un Pararrayos a cielo abierto llevando 2 Lingotes de Astralita Crómica y 1 Fulgurita Eléctrica para crear el Arco Crómico Rompebarreras, y hablen con Ziox.",
                "Ziox",
                "ziox"
        ),
        ZONA_ANTI_FINALE(
                "zona_anti_finale",
                "Etapa VI - Zona Anti",
                "Derrota a Anti Lon Terry",
                "Zona Anti en el End (mapa con Netanyahu)",
                "Compren el mapa de Zona Anti con Netanyahu, crucen juntos el puente en el End, rompan el Campo de Fuerza final y derroten a Anti Lon Terry.",
                "Anti Lon Terry",
                ""
        ),
        TALK_PIBBLE_EPILOGUE(
                "talk_pibble_epilogue",
                "Epílogo - Cierre en el Lobby",
                "Habla con Pibble y el Equipo en el Lobby",
                "Azotea de la Torre ADN del Lobby",
                "Anti Lon Terry cayó y cada MoMo obtuvo su Corona TOP 1 de Reynosa. Vuelvan juntos a la azotea del Lobby para despedir a Ziox y cerrar la historia.",
                "Pibble",
                "pibble"
        ),
        COMPLETED(
                "completed",
                "TOP 1 de Reynosa Tamaulipas",
                "Historia Completada",
                "Todo el Mundo / Torre del Lobby",
                "Derrotaron a Anti Lon Terry y recuperaron los 6 Objetos Especiales junto con el Título TOP 1 de Reynosa Tamaulipas.",
                "",
                ""
        );

        private final String id;
        private final String stageLabel;
        private final String shortTitle;
        private final String locationHint;
        private final String detailDescription;
        private final String targetName;
        private final String expectedNpcKey;

        StoryStep(
                String id,
                String stageLabel,
                String shortTitle,
                String locationHint,
                String detailDescription,
                String targetName,
                String expectedNpcKey
        ) {
            this.id = id;
            this.stageLabel = stageLabel;
            this.shortTitle = shortTitle;
            this.locationHint = locationHint;
            this.detailDescription = detailDescription;
            this.targetName = targetName;
            this.expectedNpcKey = expectedNpcKey;
        }

        public String getId() {
            return id;
        }

        public String getStageLabel() {
            return stageLabel;
        }

        public String getShortTitle() {
            return shortTitle;
        }

        public String getLocationHint() {
            return locationHint;
        }

        public String getDetailDescription() {
            return detailDescription;
        }

        public String getTargetName() {
            return targetName;
        }

        public String getExpectedNpcKey() {
            return expectedNpcKey;
        }

        public boolean expectsNpcDialogue() {
            return !this.expectedNpcKey.isEmpty();
        }

        public StoryStep next() {
            int idx = this.ordinal() + 1;
            StoryStep[] vals = values();
            return idx < vals.length ? vals[idx] : COMPLETED;
        }

        public static StoryStep byId(@Nullable String id) {
            if (id != null) {
                if ("defeat_anti_echoes_altar".equals(id)) {
                    return HARVEST_CHROMIC_LIGHTNING;
                }
                for (StoryStep step : values()) {
                    if (step.id.equals(id)) {
                        return step;
                    }
                }
            }
            return TALK_PIBBLE_INTRO;
        }
    }

    public static final Type<StoryProgressionState> TYPE = new Type<>(
            StoryProgressionState::new,
            StoryProgressionState::fromNbt,
            null
    );

    private StoryStep currentStep = StoryStep.TALK_PIBBLE_INTRO;
    private final Set<String> completedNpcKeys = new LinkedHashSet<>();
    private final Set<String> collectedObjectIds = new LinkedHashSet<>();

    private boolean roqueSpawned = false;
    @Nullable
    private UUID roqueUuid = null;
    private boolean roquePendingRespawn = false;

    private boolean churrumaisSpawned = false;
    @Nullable
    private UUID churrumaisUuid = null;
    private boolean churrumaisPendingRespawn = false;
    private boolean churrumaisVillageLocked = false;
    private int churrumaisMapId = -1;
    private int churrumaisVillageX = 0;
    private int churrumaisVillageY = 64;
    private int churrumaisVillageZ = 0;
    private boolean churrumaisFound = false;
    private boolean churrumaisReturned = false;

    private boolean zioxSpawned = false;
    @Nullable
    private UUID zioxUuid = null;
    private boolean zioxRescued = false;
    private boolean zioxDead = false;

    private boolean charlieUnlocked = false;
    @Nullable
    private UUID charlieUuid = null;
    private boolean charliePendingRespawn = false;

    private boolean amloUnlocked = false;
    @Nullable
    private UUID amloUuid = null;
    private boolean amloPendingRespawn = false;

    private boolean chapitoSpawned = false;
    @Nullable
    private UUID chapitoUuid = null;
    private boolean chapitoPendingRespawn = false;

    private boolean piDidiSpawned = false;
    @Nullable
    private UUID piDidiUuid = null;
    private boolean piDidiPendingRespawn = false;

    private boolean zioxPendingRespawn = false;
    private boolean objectsTakenByAnti = false;
    private boolean top1TitleObtained = false;
    private boolean chapitoQuestAccepted = false;
    private int chapitoMercanciaDelivered = 0;
    private boolean chapitoQuestCompleted = false;
    private final java.util.Set<String> chapitoRewardClaimedPlayerUuids = new java.util.HashSet<>();
    private final java.util.Set<String> churrumaisRewardClaimedPlayerUuids = new java.util.HashSet<>();
    private final java.util.Set<String> roqueRewardClaimedPlayerUuids = new java.util.HashSet<>();
    private final Set<String> unlockedBossAltars = new LinkedHashSet<>();
    private final Set<String> teamLupaStepEntries = new LinkedHashSet<>();
    private boolean breachKitGranted = false;
    private boolean piDidiQuestAccepted = false;
    private boolean piDidiQuestCompleted = false;
    private boolean starterLupaGranted = false;
    private final java.util.Set<String> starterLupaClaimedUuids = new java.util.HashSet<>();
    private int lupaInvestigatedCount = 0;
    private int sealedGlitchBreaches = 0;
    private boolean roqueQuestAccepted = false;
    private int roqueKitsDelivered = 0;
    private boolean roqueQuestCompleted = false;
    private boolean prepQuestAccepted = false;
    private int prepProgressCount = 0;
    private boolean prepQuestCompleted = false;
    private boolean armandoQuestAccepted = true;
    private boolean armandoQuestCompleted = false;
    private long armandoQuestCycle = 0L;
    private int chromicLightningStrikes = 0;
    private long worldEventsFrozenDay = -1L;
    private final java.util.Set<String> armandoRewardClaimedPlayerUuids = new java.util.HashSet<>();

    public StoryProgressionState() {
    }

    @Nullable
    public static synchronized StoryProgressionState get(@Nullable MinecraftServer server) {
        if (server == null || server.getOverworld() == null) {
            return null;
        }
        PersistentStateManager manager = server.getOverworld().getPersistentStateManager();
        return manager.getOrCreate(TYPE, STATE_KEY);
    }

    public static StoryProgressionState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        StoryProgressionState s = new StoryProgressionState();
        s.currentStep = StoryStep.byId(nbt.getString("CurrentStep"));
        readStringSet(nbt, "CompletedNpcKeys", s.completedNpcKeys);
        readStringSet(nbt, "CollectedObjectIds", s.collectedObjectIds);

        s.roqueSpawned = nbt.getBoolean("RoqueSpawned");
        if (nbt.containsUuid("RoqueUuid")) s.roqueUuid = nbt.getUuid("RoqueUuid");
        s.roquePendingRespawn = nbt.getBoolean("RoquePendingRespawn");

        s.churrumaisSpawned = nbt.getBoolean("ChurrumaisSpawned");
        if (nbt.containsUuid("ChurrumaisUuid")) s.churrumaisUuid = nbt.getUuid("ChurrumaisUuid");
        s.churrumaisPendingRespawn = nbt.getBoolean("ChurrumaisPendingRespawn");
        s.churrumaisVillageLocked = nbt.getBoolean("ChurrumaisVillageLocked") || s.churrumaisSpawned;
        s.churrumaisMapId = nbt.contains("ChurrumaisMapId") ? nbt.getInt("ChurrumaisMapId") : -1;
        s.churrumaisVillageX = nbt.getInt("ChurrumaisVillageX");
        s.churrumaisVillageY = nbt.contains("ChurrumaisVillageY") ? nbt.getInt("ChurrumaisVillageY") : 64;
        s.churrumaisVillageZ = nbt.getInt("ChurrumaisVillageZ");
        s.churrumaisFound = nbt.getBoolean("ChurrumaisFound");
        s.churrumaisReturned = nbt.getBoolean("ChurrumaisReturned");

        s.zioxSpawned = nbt.getBoolean("ZioxSpawned");
        if (nbt.containsUuid("ZioxUuid")) s.zioxUuid = nbt.getUuid("ZioxUuid");
        s.zioxRescued = nbt.getBoolean("ZioxRescued");
        s.zioxDead = nbt.getBoolean("ZioxDead");
        s.zioxPendingRespawn = nbt.getBoolean("ZioxPendingRespawn");

        s.charlieUnlocked = nbt.getBoolean("CharlieUnlocked");
        if (nbt.containsUuid("CharlieUuid")) s.charlieUuid = nbt.getUuid("CharlieUuid");
        s.charliePendingRespawn = nbt.getBoolean("CharliePendingRespawn");

        s.amloUnlocked = nbt.getBoolean("AmloUnlocked");
        if (nbt.containsUuid("AmloUuid")) s.amloUuid = nbt.getUuid("AmloUuid");
        s.amloPendingRespawn = nbt.getBoolean("AmloPendingRespawn");

        s.chapitoSpawned = nbt.getBoolean("ChapitoSpawned");
        if (nbt.containsUuid("ChapitoUuid")) s.chapitoUuid = nbt.getUuid("ChapitoUuid");
        s.chapitoPendingRespawn = nbt.getBoolean("ChapitoPendingRespawn");

        s.piDidiSpawned = nbt.getBoolean("PiDidiSpawned");
        if (nbt.containsUuid("PiDidiUuid")) s.piDidiUuid = nbt.getUuid("PiDidiUuid");
        s.piDidiPendingRespawn = nbt.getBoolean("PiDidiPendingRespawn");

        s.objectsTakenByAnti = nbt.getBoolean("ObjectsTakenByAnti");
        s.top1TitleObtained = nbt.getBoolean("Top1TitleObtained");
        s.chapitoQuestAccepted = nbt.getBoolean("ChapitoQuestAccepted");
        s.chapitoMercanciaDelivered = Math.max(0, nbt.getInt("ChapitoMercanciaDelivered"));
        s.chapitoQuestCompleted = nbt.getBoolean("ChapitoQuestCompleted");
        readStringSet(nbt, "ChapitoRewardClaimed", s.chapitoRewardClaimedPlayerUuids);
        readStringSet(nbt, "ChurrumaisRewardClaimed", s.churrumaisRewardClaimedPlayerUuids);
        readStringSet(nbt, "RoqueRewardClaimed", s.roqueRewardClaimedPlayerUuids);
        readStringSet(nbt, "UnlockedBossAltars", s.unlockedBossAltars);
        readStringSet(nbt, "TeamLupaStepEntries", s.teamLupaStepEntries);
        s.breachKitGranted = nbt.getBoolean("BreachKitGranted");
        s.piDidiQuestAccepted = nbt.getBoolean("PiDidiQuestAccepted");
        s.piDidiQuestCompleted = nbt.getBoolean("PiDidiQuestCompleted");
        s.starterLupaGranted = nbt.getBoolean("StarterLupaGranted");
        readStringSet(nbt, "StarterLupaClaimed", s.starterLupaClaimedUuids);
        s.lupaInvestigatedCount = Math.max(0, nbt.getInt("LupaInvestigatedCount"));
        s.sealedGlitchBreaches = Math.max(0, nbt.getInt("SealedGlitchBreaches"));
        s.roqueQuestAccepted = nbt.getBoolean("RoqueQuestAccepted");
        s.roqueKitsDelivered = Math.max(0, nbt.getInt("RoqueKitsDelivered"));
        s.roqueQuestCompleted = nbt.getBoolean("RoqueQuestCompleted");
        s.prepQuestAccepted = nbt.getBoolean("PrepQuestAccepted");
        s.prepProgressCount = Math.max(0, nbt.getInt("PrepProgressCount"));
        s.prepQuestCompleted = nbt.getBoolean("PrepQuestCompleted");
        s.armandoQuestAccepted = !nbt.contains("ArmandoQuestAccepted") || nbt.getBoolean("ArmandoQuestAccepted");
        s.armandoQuestCompleted = nbt.getBoolean("ArmandoQuestCompleted");
        s.armandoQuestCycle = nbt.contains("ArmandoQuestCycle") ? Math.max(0L, nbt.getLong("ArmandoQuestCycle")) : 0L;
        s.chromicLightningStrikes = nbt.contains("ChromicLightningStrikes")
                ? Math.max(0, nbt.getInt("ChromicLightningStrikes"))
                : 0;
        readStringSet(nbt, "ArmandoRewardClaimed", s.armandoRewardClaimedPlayerUuids);
        s.worldEventsFrozenDay = nbt.contains("WorldEventsFrozenDay") ? nbt.getLong("WorldEventsFrozenDay") : -1L;
        return s;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        nbt.putString("CurrentStep", this.currentStep.getId());
        writeStringSet(nbt, "CompletedNpcKeys", this.completedNpcKeys);
        writeStringSet(nbt, "CollectedObjectIds", this.collectedObjectIds);

        nbt.putBoolean("RoqueSpawned", this.roqueSpawned);
        if (this.roqueUuid != null) nbt.putUuid("RoqueUuid", this.roqueUuid);
        nbt.putBoolean("RoquePendingRespawn", this.roquePendingRespawn);

        nbt.putBoolean("ChurrumaisSpawned", this.churrumaisSpawned);
        if (this.churrumaisUuid != null) nbt.putUuid("ChurrumaisUuid", this.churrumaisUuid);
        nbt.putBoolean("ChurrumaisPendingRespawn", this.churrumaisPendingRespawn);
        nbt.putBoolean("ChurrumaisVillageLocked", this.churrumaisVillageLocked);
        nbt.putInt("ChurrumaisMapId", this.churrumaisMapId);
        nbt.putInt("ChurrumaisVillageX", this.churrumaisVillageX);
        nbt.putInt("ChurrumaisVillageY", this.churrumaisVillageY);
        nbt.putInt("ChurrumaisVillageZ", this.churrumaisVillageZ);
        nbt.putBoolean("ChurrumaisFound", this.churrumaisFound);
        nbt.putBoolean("ChurrumaisReturned", this.churrumaisReturned);

        nbt.putBoolean("ZioxSpawned", this.zioxSpawned);
        if (this.zioxUuid != null) nbt.putUuid("ZioxUuid", this.zioxUuid);
        nbt.putBoolean("ZioxRescued", this.zioxRescued);
        nbt.putBoolean("ZioxDead", this.zioxDead);
        nbt.putBoolean("ZioxPendingRespawn", this.zioxPendingRespawn);

        nbt.putBoolean("CharlieUnlocked", this.charlieUnlocked);
        if (this.charlieUuid != null) nbt.putUuid("CharlieUuid", this.charlieUuid);
        nbt.putBoolean("CharliePendingRespawn", this.charliePendingRespawn);

        nbt.putBoolean("AmloUnlocked", this.amloUnlocked);
        if (this.amloUuid != null) nbt.putUuid("AmloUuid", this.amloUuid);
        nbt.putBoolean("AmloPendingRespawn", this.amloPendingRespawn);

        nbt.putBoolean("ChapitoSpawned", this.chapitoSpawned);
        if (this.chapitoUuid != null) nbt.putUuid("ChapitoUuid", this.chapitoUuid);
        nbt.putBoolean("ChapitoPendingRespawn", this.chapitoPendingRespawn);

        nbt.putBoolean("PiDidiSpawned", this.piDidiSpawned);
        if (this.piDidiUuid != null) nbt.putUuid("PiDidiUuid", this.piDidiUuid);
        nbt.putBoolean("PiDidiPendingRespawn", this.piDidiPendingRespawn);

        nbt.putBoolean("ObjectsTakenByAnti", this.objectsTakenByAnti);
        nbt.putBoolean("Top1TitleObtained", this.top1TitleObtained);
        nbt.putBoolean("ChapitoQuestAccepted", this.chapitoQuestAccepted);
        nbt.putInt("ChapitoMercanciaDelivered", this.chapitoMercanciaDelivered);
        nbt.putBoolean("ChapitoQuestCompleted", this.chapitoQuestCompleted);
        writeStringSet(nbt, "ChapitoRewardClaimed", this.chapitoRewardClaimedPlayerUuids);
        writeStringSet(nbt, "ChurrumaisRewardClaimed", this.churrumaisRewardClaimedPlayerUuids);
        writeStringSet(nbt, "RoqueRewardClaimed", this.roqueRewardClaimedPlayerUuids);
        writeStringSet(nbt, "UnlockedBossAltars", this.unlockedBossAltars);
        writeStringSet(nbt, "TeamLupaStepEntries", this.teamLupaStepEntries);
        nbt.putBoolean("BreachKitGranted", this.breachKitGranted);
        nbt.putBoolean("PiDidiQuestAccepted", this.piDidiQuestAccepted);
        nbt.putBoolean("PiDidiQuestCompleted", this.piDidiQuestCompleted);
        nbt.putBoolean("StarterLupaGranted", this.starterLupaGranted);
        writeStringSet(nbt, "StarterLupaClaimed", this.starterLupaClaimedUuids);
        nbt.putInt("LupaInvestigatedCount", this.lupaInvestigatedCount);
        nbt.putInt("SealedGlitchBreaches", this.sealedGlitchBreaches);
        nbt.putBoolean("RoqueQuestAccepted", this.roqueQuestAccepted);
        nbt.putInt("RoqueKitsDelivered", this.roqueKitsDelivered);
        nbt.putBoolean("RoqueQuestCompleted", this.roqueQuestCompleted);
        nbt.putBoolean("PrepQuestAccepted", this.prepQuestAccepted);
        nbt.putInt("PrepProgressCount", this.prepProgressCount);
        nbt.putBoolean("PrepQuestCompleted", this.prepQuestCompleted);
        nbt.putBoolean("ArmandoQuestAccepted", this.armandoQuestAccepted);
        nbt.putBoolean("ArmandoQuestCompleted", this.armandoQuestCompleted);
        nbt.putLong("ArmandoQuestCycle", this.armandoQuestCycle);
        nbt.putInt("ChromicLightningStrikes", this.chromicLightningStrikes);
        nbt.putLong("WorldEventsFrozenDay", this.worldEventsFrozenDay);
        writeStringSet(nbt, "ArmandoRewardClaimed", this.armandoRewardClaimedPlayerUuids);
        return nbt;
    }

    private static void readStringSet(NbtCompound nbt, String key, Set<String> out) {
        if (nbt.contains(key, NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList(key, NbtElement.STRING_TYPE);
            for (int i = 0; i < list.size(); i++) {
                String v = list.getString(i);
                if (!v.isEmpty()) out.add(v);
            }
        }
    }

    private static void writeStringSet(NbtCompound nbt, String key, Set<String> set) {
        NbtList list = new NbtList();
        for (String v : set) {
            list.add(NbtString.of(v));
        }
        nbt.put(key, list);
    }

    public synchronized StoryStep getCurrentStep() {
        return this.currentStep;
    }

    public synchronized void setCurrentStep(StoryStep step) {
        if (this.currentStep != step) {
            this.currentStep = step;
            this.markDirty();
        }
    }

    public synchronized boolean advanceIfAt(StoryStep expected) {
        if (this.currentStep == expected) {
            this.currentStep = expected.next();
            this.markDirty();
            return true;
        }
        return false;
    }

    public synchronized boolean advancePast(StoryStep step) {
        if (this.currentStep.ordinal() <= step.ordinal()) {
            this.currentStep = step.next();
            this.markDirty();
            return true;
        }
        return false;
    }

    public synchronized void resetAll() {
        this.currentStep = StoryStep.TALK_PIBBLE_INTRO;
        this.completedNpcKeys.clear();
        this.collectedObjectIds.clear();
        this.roqueSpawned = false;
        this.roqueUuid = null;
        this.roquePendingRespawn = false;
        this.churrumaisSpawned = false;
        this.churrumaisUuid = null;
        this.churrumaisPendingRespawn = false;
        this.churrumaisVillageLocked = false;
        this.churrumaisMapId = -1;
        this.churrumaisVillageX = 0;
        this.churrumaisVillageY = 64;
        this.churrumaisVillageZ = 0;
        this.churrumaisFound = false;
        this.churrumaisReturned = false;
        this.zioxSpawned = false;
        this.zioxUuid = null;
        this.zioxRescued = false;
        this.zioxDead = false;
        this.zioxPendingRespawn = false;
        this.charlieUnlocked = false;
        this.charlieUuid = null;
        this.charliePendingRespawn = false;
        this.amloUnlocked = false;
        this.amloUuid = null;
        this.amloPendingRespawn = false;
        this.chapitoSpawned = false;
        this.chapitoUuid = null;
        this.chapitoPendingRespawn = false;
        this.piDidiSpawned = false;
        this.piDidiUuid = null;
        this.piDidiPendingRespawn = false;
        this.objectsTakenByAnti = false;
        this.top1TitleObtained = false;
        this.chapitoQuestAccepted = false;
        this.chapitoMercanciaDelivered = 0;
        this.chapitoQuestCompleted = false;
        this.chapitoRewardClaimedPlayerUuids.clear();
        this.churrumaisRewardClaimedPlayerUuids.clear();
        this.roqueRewardClaimedPlayerUuids.clear();
        this.unlockedBossAltars.clear();
        this.teamLupaStepEntries.clear();
        this.breachKitGranted = false;
        this.piDidiQuestAccepted = false;
        this.piDidiQuestCompleted = false;
        this.starterLupaGranted = false;
        this.starterLupaClaimedUuids.clear();
        this.lupaInvestigatedCount = 0;
        this.sealedGlitchBreaches = 0;
        this.roqueQuestAccepted = false;
        this.roqueKitsDelivered = 0;
        this.roqueQuestCompleted = false;
        this.prepQuestAccepted = false;
        this.prepProgressCount = 0;
        this.prepQuestCompleted = false;
        this.armandoQuestAccepted = true;
        this.armandoQuestCompleted = false;
        this.armandoQuestCycle = 0L;
        this.chromicLightningStrikes = 0;
        this.armandoRewardClaimedPlayerUuids.clear();
        this.worldEventsFrozenDay = -1L;
        this.markDirty();
    }

    /** Día en que se congelaron los eventos únicos por día (al derrotar a Anti Lon Terry). -1 = no congelado. */
    public synchronized long getWorldEventsFrozenDay() {
        return this.worldEventsFrozenDay;
    }

    public synchronized void freezeWorldEventsAt(long day) {
        if (this.worldEventsFrozenDay < 0L) {
            this.worldEventsFrozenDay = Math.max(1L, day);
            this.markDirty();
        }
    }

    /** La historia se considera terminada una vez derrotado Anti Lon Terry (epílogo o completada). */
    public synchronized boolean isStoryFinished() {
        return this.top1TitleObtained || this.currentStep.ordinal() >= StoryStep.TALK_PIBBLE_EPILOGUE.ordinal();
    }

    public synchronized void syncStateForAdminStep(StoryStep targetStep) {
        int ord = targetStep.ordinal();
        this.currentStep = targetStep;

        this.completedNpcKeys.clear();
        for (StoryStep s : StoryStep.values()) {
            if (s.expectsNpcDialogue() && s.ordinal() < ord) {
                this.completedNpcKeys.add(s.getExpectedNpcKey());
            }
        }

        this.collectedObjectIds.clear();
        if (ord > StoryStep.DEFEAT_JEFRI_PENSTEIN.ordinal()) {
            this.collectedObjectIds.add(Top1SpecialItemHelper.KEY_MILOFANS);
        }
        if (ord > StoryStep.DEFEAT_JOSE_TORRES.ordinal()) {
            this.collectedObjectIds.add(Top1SpecialItemHelper.KEY_GTA6_FISICO);
        }
        if (ord > StoryStep.DEFEAT_CHARLIE_KIRK.ordinal()) {
            this.collectedObjectIds.add(Top1SpecialItemHelper.KEY_PORMHUB);
        }
        if (ord > StoryStep.DEFEAT_PALACIO_NACIONAL.ordinal()) {
            this.collectedObjectIds.add(Top1SpecialItemHelper.KEY_MOTO_DE_ROQUE);
        }
        if (ord > StoryStep.DEFEAT_DEBANI.ordinal()) {
            this.collectedObjectIds.add(Top1SpecialItemHelper.KEY_SIXSEVEN);
        }
        if (ord > StoryStep.ZONA_ANTI_FINALE.ordinal()) {
            this.collectedObjectIds.addAll(Top1SpecialItemHelper.ORDERED_OBJECT_KEYS);
        }

        this.starterLupaGranted = ord > StoryStep.TALK_PIBBLE_INTRO.ordinal();
        this.churrumaisFound = ord > StoryStep.FIND_CHURRUMAIS.ordinal();
        this.churrumaisReturned = ord > StoryStep.RETURN_CHURRUMAIS_TONY.ordinal();
        this.lupaInvestigatedCount = ord > StoryStep.INVESTIGATE_WORLD_LUPA.ordinal() ? 5 : 0;
        if (this.lupaInvestigatedCount == 0) {
            this.teamLupaStepEntries.clear();
        }
        this.zioxRescued = ord > StoryStep.RESCUE_ZIOX_ISLA.ordinal();
        this.zioxDead = ord > StoryStep.ZONA_ANTI_FINALE.ordinal();
        this.zioxPendingRespawn = false;
        this.charlieUnlocked = ord > StoryStep.RECRUIT_CHARLIE_KIRK.ordinal();
        this.charliePendingRespawn = false;
        this.amloUnlocked = ord > StoryStep.RECRUIT_AMLO_POST_CLAUDIA.ordinal();
        this.amloPendingRespawn = false;
        this.breachKitGranted = ord > StoryStep.TALK_PIBBLE_POST_DEBANI.ordinal();
        this.sealedGlitchBreaches = ord > StoryStep.SEAL_GLITCH_BREACHES.ordinal() ? 4 : 0;
        this.chromicLightningStrikes = ord > StoryStep.HARVEST_CHROMIC_LIGHTNING.ordinal() ? 3 : 0;
        this.objectsTakenByAnti = (targetStep == StoryStep.ZONA_ANTI_FINALE);
        this.top1TitleObtained = ord > StoryStep.ZONA_ANTI_FINALE.ordinal();
        this.markDirty();
    }

    public synchronized void markNpcTalked(String npcKey) {
        if (this.completedNpcKeys.add(npcKey)) {
            this.markDirty();
        }
    }

    public synchronized boolean hasNpcBeenTalkedTo(String npcKey) {
        return this.completedNpcKeys.contains(npcKey);
    }

    public synchronized boolean isRoqueSpawned() {
        return roqueSpawned;
    }

    @Nullable
    public synchronized UUID getRoqueUuid() {
        return roqueUuid;
    }

    public synchronized void setRoqueLocation(UUID uuid) {
        this.roqueSpawned = true;
        this.roqueUuid = uuid;
        this.roquePendingRespawn = false;
        this.markDirty();
    }

    public synchronized boolean isRoquePendingRespawn() {
        return roquePendingRespawn;
    }

    public synchronized void markRoquePendingRespawn() {
        this.roquePendingRespawn = true;
        this.markDirty();
    }

    public synchronized boolean isChurrumaisSpawned() {
        return churrumaisSpawned;
    }

    @Nullable
    public synchronized UUID getChurrumaisUuid() {
        return churrumaisUuid;
    }

    public synchronized void setChurrumaisUuid(UUID uuid) {
        this.churrumaisSpawned = true;
        this.churrumaisUuid = uuid;
        this.churrumaisPendingRespawn = false;
        this.markDirty();
    }

    public synchronized boolean isChurrumaisPendingRespawn() {
        return churrumaisPendingRespawn;
    }

    public synchronized void markChurrumaisPendingRespawn() {
        this.churrumaisPendingRespawn = true;
        this.markDirty();
    }

    public synchronized void setChurrumaisSpawned(UUID uuid, int vx, int vy, int vz) {
        this.churrumaisSpawned = true;
        this.churrumaisUuid = uuid;
        this.churrumaisPendingRespawn = false;
        this.churrumaisVillageLocked = true;
        this.churrumaisVillageX = vx;
        this.churrumaisVillageY = vy;
        this.churrumaisVillageZ = vz;
        this.markDirty();
    }

    public synchronized boolean hasChurrumaisVillageTarget() {
        return this.churrumaisVillageLocked || this.churrumaisSpawned;
    }

    public synchronized BlockPos getChurrumaisVillagePos() {
        return new BlockPos(this.churrumaisVillageX, this.churrumaisVillageY, this.churrumaisVillageZ);
    }

    public synchronized void setChurrumaisVillageTarget(int vx, int vy, int vz) {
        this.churrumaisVillageLocked = true;
        this.churrumaisVillageX = vx;
        this.churrumaisVillageY = vy;
        this.churrumaisVillageZ = vz;
        this.markDirty();
    }

    public synchronized int getChurrumaisMapId() {
        return this.churrumaisMapId;
    }

    public synchronized void setChurrumaisMapId(int mapId) {
        if (this.churrumaisMapId != mapId) {
            this.churrumaisMapId = mapId;
            this.markDirty();
        }
    }

    public synchronized boolean isChurrumaisFound() {
        return churrumaisFound;
    }

    public synchronized void markChurrumaisFound() {
        if (!this.churrumaisFound) {
            this.churrumaisFound = true;
            this.markDirty();
        }
    }

    public synchronized boolean isChurrumaisReturned() {
        return churrumaisReturned;
    }

    public synchronized void markChurrumaisReturned() {
        if (!this.churrumaisReturned) {
            this.churrumaisReturned = true;
            this.churrumaisFound = true;
            this.markDirty();
        }
    }

    public synchronized boolean isZioxSpawned() {
        return zioxSpawned;
    }

    @Nullable
    public synchronized UUID getZioxUuid() {
        return zioxUuid;
    }

    public synchronized void setZioxUuid(UUID uuid) {
        this.zioxSpawned = true;
        this.zioxUuid = uuid;
        this.zioxPendingRespawn = false;
        this.markDirty();
    }

    public synchronized boolean isZioxRescued() {
        return zioxRescued;
    }

    public synchronized void markZioxRescued() {
        if (!this.zioxRescued) {
            this.zioxRescued = true;
            this.markDirty();
        }
    }

    public synchronized boolean isZioxDead() {
        return zioxDead;
    }

    public synchronized void markZioxDead() {
        this.zioxDead = true;
        this.zioxPendingRespawn = false;
        this.markDirty();
    }

    public synchronized boolean isZioxPendingRespawn() {
        return zioxPendingRespawn && !zioxDead;
    }

    public synchronized void markZioxPendingRespawn() {
        if (!this.zioxDead) {
            this.zioxPendingRespawn = true;
            this.markDirty();
        }
    }

    public synchronized boolean isCharlieUnlocked() {
        return charlieUnlocked;
    }

    public synchronized void unlockCharlie(@Nullable UUID uuid) {
        this.charlieUnlocked = true;
        if (uuid != null) {
            this.charlieUuid = uuid;
            this.charliePendingRespawn = false;
        }
        this.markDirty();
    }

    @Nullable
    public synchronized UUID getCharlieUuid() {
        return charlieUuid;
    }

    public synchronized boolean isCharliePendingRespawn() {
        return charliePendingRespawn;
    }

    public synchronized void markCharliePendingRespawn() {
        this.charliePendingRespawn = true;
        this.markDirty();
    }

    public synchronized boolean isAmloUnlocked() {
        return amloUnlocked;
    }

    public synchronized void unlockAmlo(@Nullable UUID uuid) {
        this.amloUnlocked = true;
        if (uuid != null) {
            this.amloUuid = uuid;
            this.amloPendingRespawn = false;
        }
        this.markDirty();
    }

    @Nullable
    public synchronized UUID getAmloUuid() {
        return amloUuid;
    }

    public synchronized boolean isAmloPendingRespawn() {
        return amloPendingRespawn;
    }

    public synchronized void markAmloPendingRespawn() {
        this.amloPendingRespawn = true;
        this.markDirty();
    }

    public synchronized boolean isChapitoSpawned() {
        return chapitoSpawned;
    }

    @Nullable
    public synchronized UUID getChapitoUuid() {
        return chapitoUuid;
    }

    public synchronized void setChapitoUuid(UUID uuid) {
        this.chapitoSpawned = true;
        this.chapitoUuid = uuid;
        this.chapitoPendingRespawn = false;
        this.markDirty();
    }

    public synchronized boolean isChapitoPendingRespawn() {
        return chapitoPendingRespawn;
    }

    public synchronized void markChapitoPendingRespawn() {
        this.chapitoPendingRespawn = true;
        this.markDirty();
    }

    public synchronized boolean isPiDidiSpawned() {
        return piDidiSpawned;
    }

    @Nullable
    public synchronized UUID getPiDidiUuid() {
        return piDidiUuid;
    }

    public synchronized void setPiDidiUuid(UUID uuid) {
        this.piDidiSpawned = true;
        this.piDidiUuid = uuid;
        this.piDidiPendingRespawn = false;
        this.markDirty();
    }

    public synchronized boolean isPiDidiPendingRespawn() {
        return piDidiPendingRespawn;
    }

    public synchronized void markPiDidiPendingRespawn() {
        this.piDidiPendingRespawn = true;
        this.markDirty();
    }

    public synchronized boolean isObjectsTakenByAnti() {
        return objectsTakenByAnti;
    }

    public synchronized void setObjectsTakenByAnti(boolean taken) {
        if (this.objectsTakenByAnti != taken) {
            this.objectsTakenByAnti = taken;
            this.markDirty();
        }
    }

    public synchronized boolean isTop1TitleObtained() {
        return top1TitleObtained;
    }

    public synchronized void setTop1TitleObtained(boolean obtained) {
        if (this.top1TitleObtained != obtained) {
            this.top1TitleObtained = obtained;
            this.markDirty();
        }
    }

    public synchronized boolean recordSpecialObject(String key) {
        if (key != null && !key.isEmpty() && this.collectedObjectIds.add(key)) {
            this.markDirty();
            return true;
        }
        return false;
    }

    public synchronized Set<String> getCollectedObjectIds() {
        return Set.copyOf(this.collectedObjectIds);
    }

    public synchronized boolean hasObjectOrCompletedMoto() {
        return this.collectedObjectIds.contains(Top1SpecialItemHelper.KEY_MOTO_DE_ROQUE)
                || this.currentStep == StoryStep.COMPLETED;
    }

    public synchronized void scanOnlinePlayersForSpecialObjects(MinecraftServer server) {
        boolean changed = false;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            for (int i = 0; i < player.getInventory().size(); i++) {
                ItemStack st = player.getInventory().getStack(i);
                if (st.isEmpty()) continue;
                String key = Top1SpecialItemHelper.getSpecialObjectKey(st);
                if (!key.isEmpty() && this.collectedObjectIds.add(key)) {
                    changed = true;
                }
                if (st.isOf(ModItem.TITULO_TOP1_REYNOSA) && !this.top1TitleObtained) {
                    this.top1TitleObtained = true;
                    changed = true;
                }
            }
            ItemStack head = player.getEquippedStack(EquipmentSlot.HEAD);
            if (head.isOf(ModItem.TITULO_TOP1_REYNOSA) && !this.top1TitleObtained) {
                this.top1TitleObtained = true;
                changed = true;
            }
        }
        if (changed) {
            this.markDirty();
            broadcastToAll(server);
        }
    }

    public synchronized StoryProgressionSyncPayload toPayload() {
        return new StoryProgressionSyncPayload(
                this.currentStep.getId(),
                new ArrayList<>(this.collectedObjectIds),
                this.top1TitleObtained,
                this.zioxRescued,
                this.zioxDead,
                this.charlieUnlocked,
                this.amloUnlocked,
                this.churrumaisFound,
                this.churrumaisReturned,
                this.objectsTakenByAnti,
                this.chapitoQuestAccepted,
                this.chapitoMercanciaDelivered,
                this.chapitoQuestCompleted,
                this.piDidiQuestAccepted,
                this.piDidiQuestCompleted,
                this.lupaInvestigatedCount,
                this.sealedGlitchBreaches,
                this.roqueQuestAccepted,
                this.roqueKitsDelivered,
                this.roqueQuestCompleted,
                this.prepQuestAccepted,
                this.prepProgressCount,
                this.prepQuestCompleted,
                this.armandoQuestAccepted,
                this.armandoQuestCompleted,
                this.chromicLightningStrikes
        );
    }

    public synchronized int getChromicLightningStrikes() { return this.chromicLightningStrikes; }
    public synchronized int incrementChromicLightningStrikes() {
        this.chromicLightningStrikes++;
        this.markDirty();
        return this.chromicLightningStrikes;
    }

    public synchronized boolean isArmandoQuestAccepted() { return this.armandoQuestAccepted; }
    public synchronized boolean isArmandoQuestCompleted() { return this.armandoQuestCompleted; }
    public synchronized void acceptArmandoQuest() {
        if (!this.armandoQuestAccepted) {
            this.armandoQuestAccepted = true;
            this.markDirty();
        }
    }
    public synchronized void completeArmandoQuest() {
        if (!this.armandoQuestCompleted || !this.armandoQuestAccepted) {
            this.armandoQuestAccepted = true;
            this.armandoQuestCompleted = true;
            this.markDirty();
        }
    }
    public synchronized boolean refreshArmandoQuestCycle(long cycle) {
        long safeCycle = Math.max(0L, cycle);
        if (this.armandoQuestCycle == safeCycle) {
            return false;
        }
        this.armandoQuestCycle = safeCycle;
        this.armandoQuestCompleted = false;
        this.armandoRewardClaimedPlayerUuids.clear();
        this.markDirty();
        return true;
    }
    public synchronized boolean hasClaimedArmandoReward(UUID playerUuid) {
        return playerUuid != null && this.armandoRewardClaimedPlayerUuids.contains(playerUuid.toString());
    }
    public synchronized void markArmandoRewardClaimed(UUID playerUuid) {
        if (playerUuid != null && this.armandoRewardClaimedPlayerUuids.add(playerUuid.toString())) {
            this.markDirty();
        }
    }

    public synchronized int getLupaInvestigatedCount() { return this.lupaInvestigatedCount; }
    public synchronized int incrementLupaInvestigatedCount(int targetRequired) {
        if (this.lupaInvestigatedCount < targetRequired) {
            this.lupaInvestigatedCount++;
            this.markDirty();
        }
        return this.lupaInvestigatedCount;
    }

    public synchronized int getSealedGlitchBreaches() { return this.sealedGlitchBreaches; }
    public synchronized int incrementSealedGlitchBreaches() {
        this.sealedGlitchBreaches++;
        this.markDirty();
        return this.sealedGlitchBreaches;
    }

    public synchronized boolean isRoqueQuestAccepted() { return this.roqueQuestAccepted; }
    public synchronized boolean isRoqueQuestCompleted() { return this.roqueQuestCompleted; }
    public synchronized int getRoqueKitsDelivered() { return this.roqueKitsDelivered; }
    public synchronized void acceptRoqueQuest() {
        if (!this.roqueQuestAccepted) {
            this.roqueQuestAccepted = true;
            this.markDirty();
        }
    }
    public synchronized int deliverRoqueKits(int count, int requiredTotal) {
        if (count <= 0 || this.roqueQuestCompleted) return 0;
        int acc = Math.min(count, Math.max(0, requiredTotal - this.roqueKitsDelivered));
        if (acc <= 0) return 0;
        this.roqueQuestAccepted = true;
        this.roqueKitsDelivered += acc;
        if (this.roqueKitsDelivered >= requiredTotal) {
            this.roqueKitsDelivered = requiredTotal;
            this.roqueQuestCompleted = true;
        }
        this.markDirty();
        return acc;
    }

    public synchronized boolean isPrepQuestAccepted() { return this.prepQuestAccepted; }
    public synchronized boolean isPrepQuestCompleted() { return this.prepQuestCompleted; }
    public synchronized int getPrepProgressCount() { return this.prepProgressCount; }
    public synchronized void acceptPrepQuest() {
        if (!this.prepQuestAccepted) {
            this.prepQuestAccepted = true;
            this.markDirty();
        }
    }
    public synchronized int deliverPrepItems(int count, int requiredTotal) {
        if (count <= 0 || this.prepQuestCompleted) return 0;
        int acc = Math.min(count, Math.max(0, requiredTotal - this.prepProgressCount));
        if (acc <= 0) return 0;
        this.prepQuestAccepted = true;
        this.prepProgressCount += acc;
        if (this.prepProgressCount >= requiredTotal) {
            this.prepProgressCount = requiredTotal;
            this.prepQuestCompleted = true;
        }
        this.markDirty();
        return acc;
    }

    public synchronized boolean isChapitoQuestAccepted() {
        return this.chapitoQuestAccepted;
    }

    public synchronized boolean acceptChapitoQuest() {
        if (this.chapitoQuestAccepted) {
            return false;
        }
        this.chapitoQuestAccepted = true;
        this.markDirty();
        return true;
    }

    public synchronized int getChapitoMercanciaDelivered() {
        return this.chapitoMercanciaDelivered;
    }

    public synchronized boolean isChapitoQuestCompleted() {
        return this.chapitoQuestCompleted;
    }

    public synchronized int deliverChapitoMercancia(int count, int requiredTotal) {
        if (count <= 0 || this.chapitoQuestCompleted) {
            return 0;
        }
        int remaining = Math.max(0, requiredTotal - this.chapitoMercanciaDelivered);
        int accepted = Math.min(count, remaining);
        if (accepted <= 0) {
            return 0;
        }
        this.chapitoQuestAccepted = true;
        this.chapitoMercanciaDelivered += accepted;
        if (this.chapitoMercanciaDelivered >= requiredTotal) {
            this.chapitoMercanciaDelivered = requiredTotal;
            this.chapitoQuestCompleted = true;
        }
        this.markDirty();
        return accepted;
    }

    public synchronized boolean hasClaimedChapitoReward(java.util.UUID playerUuid) {
        return playerUuid != null && this.chapitoRewardClaimedPlayerUuids.contains(playerUuid.toString());
    }

    public synchronized void markChapitoRewardClaimed(java.util.UUID playerUuid) {
        if (playerUuid != null && this.chapitoRewardClaimedPlayerUuids.add(playerUuid.toString())) {
            this.markDirty();
        }
    }

    public synchronized boolean hasClaimedChurrumaisReward(UUID playerUuid) {
        return playerUuid != null && this.churrumaisRewardClaimedPlayerUuids.contains(playerUuid.toString());
    }

    public synchronized void markChurrumaisRewardClaimed(UUID playerUuid) {
        if (playerUuid != null && this.churrumaisRewardClaimedPlayerUuids.add(playerUuid.toString())) {
            this.markDirty();
        }
    }

    public synchronized boolean hasClaimedRoqueReward(UUID playerUuid) {
        return playerUuid != null && this.roqueRewardClaimedPlayerUuids.contains(playerUuid.toString());
    }

    public synchronized void markRoqueRewardClaimed(UUID playerUuid) {
        if (playerUuid != null && this.roqueRewardClaimedPlayerUuids.add(playerUuid.toString())) {
            this.markDirty();
        }
    }

    public synchronized boolean isBossAltarUnlocked(String altarKey) {
        return altarKey != null && !altarKey.isEmpty() && this.unlockedBossAltars.contains(altarKey);
    }

    public synchronized void markBossAltarUnlocked(String altarKey) {
        if (altarKey != null && !altarKey.isEmpty() && this.unlockedBossAltars.add(altarKey)) {
            this.markDirty();
        }
    }

    public synchronized boolean isBreachKitGranted() {
        return this.breachKitGranted;
    }

    public synchronized void markBreachKitGranted() {
        if (!this.breachKitGranted) {
            this.breachKitGranted = true;
            this.markDirty();
        }
    }

    public synchronized int recordDistinctTeamLupaScan(String entryId, int targetRequired) {
        if (entryId != null && !entryId.isEmpty() && this.teamLupaStepEntries.add(entryId)) {
            if (this.lupaInvestigatedCount < targetRequired) {
                this.lupaInvestigatedCount = Math.min(targetRequired, Math.max(this.lupaInvestigatedCount + 1, this.teamLupaStepEntries.size()));
            }
            this.markDirty();
        }
        return this.lupaInvestigatedCount;
    }

    public synchronized boolean isPiDidiQuestAccepted() {
        return this.piDidiQuestAccepted;
    }

    public synchronized boolean acceptPiDidiQuest() {
        if (this.piDidiQuestAccepted) {
            return false;
        }
        this.piDidiQuestAccepted = true;
        this.markDirty();
        return true;
    }

    public synchronized boolean isPiDidiQuestCompleted() {
        return this.piDidiQuestCompleted;
    }

    public synchronized boolean completePiDidiQuest() {
        if (this.piDidiQuestCompleted) {
            return false;
        }
        this.piDidiQuestAccepted = true;
        this.piDidiQuestCompleted = true;
        this.markDirty();
        return true;
    }

    public synchronized boolean isStarterLupaGranted() {
        return this.starterLupaGranted;
    }

    public synchronized void markStarterLupaGranted() {
        if (!this.starterLupaGranted) {
            this.starterLupaGranted = true;
            this.markDirty();
        }
    }

    public synchronized boolean hasClaimedStarterLupa(UUID playerUuid) {
        return playerUuid != null && this.starterLupaClaimedUuids.contains(playerUuid.toString());
    }

    public synchronized void markStarterLupaClaimed(UUID playerUuid) {
        if (playerUuid != null && this.starterLupaClaimedUuids.add(playerUuid.toString())) {
            this.markDirty();
        }
    }

    public static void syncToPlayer(ServerPlayerEntity player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        StoryProgressionState state = get(server);
        if (state != null) {
            ServerPlayNetworking.send(player, state.toPayload());
        }
    }

    public static void broadcastToAll(@Nullable MinecraftServer server) {
        if (server == null) return;
        StoryProgressionState state = get(server);
        if (state == null) return;
        StoryProgressionSyncPayload payload = state.toPayload();
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, payload);
            EncyclopediaRecipeBookSync.syncForPlayer(p);
        }
    }
}
