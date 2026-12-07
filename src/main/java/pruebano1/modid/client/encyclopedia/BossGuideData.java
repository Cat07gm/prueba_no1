package pruebano1.modid.client.encyclopedia;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.List;
import java.util.function.Supplier;

/** Datos de capítulos, jefes y ataques para la guía táctica de jefes. */
public final class BossGuideData {

    public enum AttackAnimationKind {
        PI_DIDI_OIL_THROW,
        PI_DIDI_MONEY_SONIC,
        JEFRI_SUMMON_FLOAT,
        JEFRI_KOTEX_RAIN,
        JEFRI_TELEKINESIS_SLAM,
        JOSE_ZOMBIE_WAVE,
        JOSE_DIALECTO_PUSH,
        JOSE_ICE_VOLLEY,
        JOSE_GIANT_ICE_AURA,
        CHARLIE_WEAPON_RING,
        CHARLIE_TELEKINESIS,
        CHARLIE_TRUMP_SHIELD,
        TRUMP_BORDER_WALL,
        TRUMP_LASER_STRIKE,
        TRUMP_TARIFF_DEBUFF,
        AMLO_MASACRES_RIFT,
        AMLO_ABRAZOS_PULL,
        AMLO_BECAS_CARDS,
        AMLO_DESPENSA_DROP,
        CLAUDIA_SONIC_POINT,
        CLAUDIA_CARPETA_SLAM,
        CLAUDIA_VORTEX_LEVITATE,
        CLAUDIA_CARD_FAN,
        CLAUDIA_GROUND_SEALS,
        CLAUDIA_FLASH_STEP,
        NINA_SOCCER_SHOTS,
        DEBANI_WHIRLPOOL,
        DEBANI_HYDRO_DASH,
        DEBANI_WATER_BOLTS,
        DEBANI_GEYSER_ERUPTION,
        DEBANI_SONAR_PULSE,
        DEBANI_ABYSSAL_AMBUSH,
        DEBANI_ABYSSAL_BLACKOUT,
        ANTI_GLITCH_CLONES,
        ANTI_BLINK_STRIKE,
        ANTI_GLITCH_BARRAGE,
        ANTI_VOID_VORTEX,
        ANTI_PHANTOM_AMBUSH,
        ANTI_GIANT_SLAM,
        ANTI_ERROR_PILLARS,
        ANTI_COLOSSAL_CRUSH,
        ANTI_COLOSSAL_GRAB,
        ANTI_CHROMATIC_LASER,
        ANTI_METEOR_RINGS,
        ANTI_CORRUPT_GAZE,
        ANTI_DATA_TETHER,
        ANTI_DATA_VIRUS,
        ANTI_PHASE3_RANGED
    }

    public record AttackGuidePage(
            String title,
            String dangerBadge,
            int accentColor,
            String description,
            String avoidTips,
            String counterTips,
            AttackAnimationKind animationKind
    ) {
    }

    public record BossChapter(
            String id,
            String name,
            String roleBadge,
            int hpLabel,
            Supplier<EntityType<? extends LivingEntity>> entityTypeSupplier,
            String defeatSummary,
            String recommendedGear,
            List<AttackGuidePage> attacks
    ) {
    }

    public record StageChapter(
            String romanNumeral,
            String stageTitle,
            DungeonStage stage,
            String unlockMissionHint,
            List<BossChapter> bosses
    ) {
    }

    public static final List<StageChapter> CHAPTERS = List.of(
            new StageChapter(
                    "I",
                    "Isla Penstein",
                    DungeonStage.ISLA_PENSTEIN,
                    "Requisito: Habilitar Isla Penstein en la Enciclopedia",
                    List.of(
                            new BossChapter(
                                    "pi_didi",
                                    "Pi Didi",
                                    "Mini-Jefe de la Mansión",
                                    300,
                                    () -> ModEntities.PI_DIDI,
                                    "Despeja primero a los niños escolta del vestíbulo. Mantén distancia media usando el Arco Corto Escarlata y colócate detrás de las columnas gruesas cada vez que oigas las campanadas ascendentes del Fajo de Dinero.",
                                    "Arco Corto Escarlata, Escudo, Pociones / Manzanas",
                                    List.of(
                                            new AttackGuidePage(
                                                    "Botellazo de Aceite",
                                                    "10 dmg + Lentitud II (3s)",
                                                    0xFFE6AF35,
                                                    "Alza el brazo y arroja botellas de aceite hasta 20 bloques. Al impactar infligen 5 corazones y aplican Lentitud II durante 3 segundos.",
                                                    "Camina en zigzag lateral antes de que termine de alzar el brazo o interpón una columna entre ambos.",
                                                    "Después de cada lanzamiento tiene ~1.5s de pausa perfecta para meter 2 flechas o 1 combo rápido.",
                                                    AttackAnimationKind.PI_DIDI_OIL_THROW
                                            ),
                                            new AttackGuidePage(
                                                    "Fajo de Dinero Especial",
                                                    "24 dmg · Carga 3.4s",
                                                    0xFF28A854,
                                                    "Canaliza durante 3.4 segundos (68 ticks) un aura verde sobre su cabeza con sonido de faro y campanadas ascendentes antes de disparar un impacto sónico de 12 corazones.",
                                                    "En cuanto oigas las campanadas, corta su línea de visión detrás de un muro sólido o aléjate a >20 bloques con escudo.",
                                                    "Durante los primeros 2.5s de carga no se mueve: castígalo con arco desde esquina y cúbrete antes del destello.",
                                                    AttackAnimationKind.PI_DIDI_MONEY_SONIC
                                            )
                                    )
                            ),
                            new BossChapter(
                                    "jefri_penstein",
                                    "Jefri Penstein",
                                    "Jefe Principal · Isla",
                                    500,
                                    () -> ModEntities.JEFRI_PENSTEIN,
                                    "Lleva siempre un Cubo de Agua (o Perlas de Ender / Caída de Pluma) en el hotbar para sobrevivir a su Telequinesis. Usa arco mientras flota y limpia de inmediato a los niños invocados; en Modo Diablo duplica altura y refuerzos.",
                                    "Cubo de Agua obligatorio, Arco Escarlata, Espada de barrido",
                                    List.of(
                                            new AttackGuidePage(
                                                    "Invocación Aérea de Escoltas",
                                                    "Flota 5-10m + 2 a 6 niños",
                                                    0xFF4BB58A,
                                                    "Se eleva entre hojas verdes (5 bloques en Normal, 10 bloques en Modo Diablo) e invoca de 2 a 6 niños hostiles (Yostin, Vitor, Fer, Valentina).",
                                                    "No te quedes en rincones; muévete en círculo amplio para juntar a todos los niños en un solo frente.",
                                                    "Dispárale flechas mientras flota y elimina a los niños con ataques de barrido antes de que te rodeen.",
                                                    AttackAnimationKind.JEFRI_SUMMON_FLOAT
                                            ),
                                            new AttackGuidePage(
                                                    "Lluvia Cuadriculada de Kotex",
                                                    "Red 9x9 desde +12m",
                                                    0xFFD11F2A,
                                                    "Despliega una cuadrícula aérea de 9x9 proyectiles Kotex que caen verticalmente desde 12 bloques encima de tu zona.",
                                                    "Observa las columnas vacías entre proyectiles (separados ~3.75 bloques) y colócate en un hueco seguro sin correr a ciegas.",
                                                    "Recoge las toallas que caigan y presiona cuerpo a cuerpo a Jefri cuando baje al suelo.",
                                                    AttackAnimationKind.JEFRI_KOTEX_RAIN
                                            ),
                                            new AttackGuidePage(
                                                    "Telequinesis Ascendente",
                                                    "Radio 18m · Caída mortal",
                                                    0xFF9D1EFF,
                                                    "Atrapa con energía morada a los jugadores en un radio de 18 bloques, los mantiene flotando 1.8s a su altura y luego los catapulta hacia el cielo.",
                                                    "Al escuchar el pulso grave sal corriendo fuera de los 18m o coloca agua con el Cubo de Agua justo antes de tocar el suelo.",
                                                    "Tras soltar la telequinesis entra en enfriamiento largo: aterriza con agua cerca de él para conectarle daño máximo.",
                                                    AttackAnimationKind.JEFRI_TELEKINESIS_SLAM
                                            )
                                    )
                            )
                    )
            ),
            new StageChapter(
                    "II",
                    "Casa de José Torres",
                    DungeonStage.CASA_JOSE_TORRES,
                    "Requisito: Derrotar a Jefri Penstein (Isla Penstein)",
                    List.of(
                            new BossChapter(
                                    "jose_torres",
                                    "José Torres",
                                    "Jefe Principal · Mansión",
                                    700,
                                    () -> ModEntities.JOSE_TORRES,
                                    "PROHIBIDO llevar Escarlata normal 4/4 (conduce el frío subcero y te mata por hipotermia). Equipa Escarlata Jotwils (4/4) o Brazalete de Calor y respeta su aura gélida al transformarse en Jhoseph towers (<50% HP).",
                                    "Escarlata Jotwils 4/4 / Brazalete de Calor, Arco, Espada",
                                    List.of(
                                            new AttackGuidePage(
                                                    "Oleada de Zombies Virus-T",
                                                    "3 a 6 zombies veloces",
                                                    0xFF43A047,
                                                    "Ruge e invoca entre 3 y 6 zombies infectados con velocidad aumentada alrededor de la arena (equipados y con Fuerza I en Fase 2).",
                                                    "Retrocede hacia la piscina o el pasillo amplio para alinearlos frente a ti y nunca quedar acorralado.",
                                                    "Límpialos rápido con barridos antes de que José lance su siguiente especial de hielo.",
                                                    AttackAnimationKind.JOSE_ZOMBIE_WAVE
                                            ),
                                            new AttackGuidePage(
                                                    "Dialecto · Empuje Gélido",
                                                    "Levitación + Onda de choque",
                                                    0xFF38BDF8,
                                                    "Flota contigo elevándote con escarcha y detona un empuje vocal de alto daño acompañado de congelamiento.",
                                                    "No pelees de espaldas a paredes cerradas ni esquinas; orienta tu espalda hacia terreno libre.",
                                                    "Dispara un par de flechas con el arco mientras recuperas distancia tras el empujón.",
                                                    AttackAnimationKind.JOSE_DIALECTO_PUSH
                                            ),
                                            new AttackGuidePage(
                                                    "Ráfaga de Bolas de Hielo",
                                                    "6.5-8 corazones + Hielo",
                                                    0xFF60A5FA,
                                                    "Dispara múltiples bolas de hielo seguidas que aplican Lentitud y congelan el suelo en radio 2 durante la Fase 2.",
                                                    "Mantén movimiento lateral constante (strafe) a media distancia o intercepta disparos aislados con escudo.",
                                                    "Acorta distancia en diagonal justo al pasar la última bola de la ráfaga.",
                                                    AttackAnimationKind.JOSE_ICE_VOLLEY
                                            ),
                                            new AttackGuidePage(
                                                    "Bola de Hielo Gigante y Aura <50%",
                                                    "16-20 corazones + Aura Fase 2",
                                                    0xFF1D4ED8,
                                                    "Concentra un orbe colosal que convierte un radio de 11 bloques en hielo azul en Fase 2; por debajo del 50% HP adquiere aura gélida que repele al acercarse.",
                                                    "Esprinta 90° lateralmente fuera del punto de impacto (el escudo no detiene la explosión) y viste Jotwils 4/4.",
                                                    "Después de arrojar la esfera gigante queda abierto ~1.5s para golpes críticos o tiros cargados.",
                                                    AttackAnimationKind.JOSE_GIANT_ICE_AURA
                                            )
                                    )
                            )
                    )
            ),
            new StageChapter(
                    "III",
                    "La Casa Blanca",
                    DungeonStage.CASA_BLANCA,
                    "Requisito: Derrotar a José Torres (Casa de José Torres)",
                    List.of(
                            new BossChapter(
                                    "charlie_kirk",
                                    "Charlie Kirk",
                                    "Jefe Principal · Salón Oval",
                                    1000,
                                    () -> ModEntities.CHARLIE_KIRK,
                                    "Mueve tu órbita lateral entre las columnas del Salón Oval. Al llegar al 50% de vida invoca a Donald Trump y activa inmunidad absoluta: deja de golpear a Charlie y concéntrate 100% en derrotar a Trump primero.",
                                    "Armadura Jotwils / Escarlata alta, Cubo de Agua, Pico, Arco",
                                    List.of(
                                            new AttackGuidePage(
                                                    "Círculo Giratorio de 8 Armas",
                                                    "Rifles (8) + Cohetes (16)",
                                                    0xFFE6AF35,
                                                    "Despliega 8 armas flotantes girando a su alrededor: disparan ráfagas de balas (8 dmg) y, en Fase 2, cohetes explosivos (16 dmg directo / 14 área).",
                                                    "Corre en círculo continuo alrededor del salón y nunca te detengas sobre el mismo punto donde caen cohetes.",
                                                    "Ataca durante los 6.75s de pausa entre rondas en Fase 1.",
                                                    AttackAnimationKind.CHARLIE_WEAPON_RING
                                            ),
                                            new AttackGuidePage(
                                                    "Telequinesis y Efecto Epstein",
                                                    "Cooldown 24s · Caída alta",
                                                    0xFFA855F7,
                                                    "Te suspende en el aire aplicando el estado Epstein durante varios segundos antes de soltarte en caída.",
                                                    "Mantén salud alta y prepara Cubo de Agua o Perla de Ender en la mano antes de impactar contra el piso.",
                                                    "Tiene 24s de enfriamiento tras usarlo, dándote mucho tiempo libre para presionarlo.",
                                                    AttackAnimationKind.CHARLIE_TELEKINESIS
                                            ),
                                            new AttackGuidePage(
                                                    "Modo Trump · Escudo Presidencial",
                                                    "Inmunidad total al 50% HP",
                                                    0xFFD11F2A,
                                                    "Al bajar a 500 HP invoca a Donald Trump y despliega un escudo invulnerable mientras Trump siga vivo.",
                                                    "No malgastes flechas ni espada contra Charlie mientras su barrera brille; sigue esquivando sus cohetes de apoyo.",
                                                    "Elimina a Donald Trump por completo para apagar al instante la inmunidad de Charlie.",
                                                    AttackAnimationKind.CHARLIE_TRUMP_SHIELD
                                            )
                                    )
                            ),
                            new BossChapter(
                                    "donald_trump",
                                    "Donald Trump",
                                    "Subjefe de Fase 2 · Casa Blanca",
                                    800,
                                    () -> ModEntities.DONALD_TRUMP,
                                    "Objetivo prioritario nada más aparecer en Fase 2. Ten un pico listo por si te encierra con su Muro Fronterizo y sal de inmediato del suelo cuando marque los láseres verticales.",
                                    "Pico rápido, Manzanas Doradas, Arco o Espada pesada",
                                    List.of(
                                            new AttackGuidePage(
                                                    "Muro Fronterizo",
                                                    "Barrera sólida instantánea",
                                                    0xFFB07B16,
                                                    "Erige repentinamente un muro de bloques en medio del salón para cortar tu línea de escape o separarte.",
                                                    "Rodéalo por un extremo o pica un hueco rápido si te deja encerrado bajo fuego.",
                                                    "Puedes usar el muro brevemente como cobertura contra los rifles de Charlie mientras golpeas a Trump.",
                                                    AttackAnimationKind.TRUMP_BORDER_WALL
                                            ),
                                            new AttackGuidePage(
                                                    "Acabar con el Narco · Láseres",
                                                    "Haces verticales explosivos",
                                                    0xFFEF4444,
                                                    "Fija pilares láser desde el techo sobre tu posición que detonan tras un aviso visual y sonoro.",
                                                    "Al aparecer el haz rojo/dorado sobre ti, esprinta en línea recta hacia afuera del área sin volver atrás.",
                                                    "Queda expuesto mientras canaliza el bombardeo: dispárale desde el flanco seguro.",
                                                    AttackAnimationKind.TRUMP_LASER_STRIKE
                                            ),
                                            new AttackGuidePage(
                                                    "Arancel del 100%",
                                                    "Debuff de área cercana",
                                                    0xFF28A854,
                                                    "Emite un decreto en área que aplica penalizaciones de combate y ralentiza tu presión ofensiva.",
                                                    "Abre distancia al verlo alzar los brazos y compénsalo con manzana dorada.",
                                                    "Mantén ritmo constante hasta abatirlo y desactivar el escudo de Charlie Kirk.",
                                                    AttackAnimationKind.TRUMP_TARIFF_DEBUFF
                                            )
                                    )
                            )
                    )
            ),
            new StageChapter(
                    "IV",
                    "El Palacio Nacional",
                    DungeonStage.PALACIO_NACIONAL,
                    "Requisito: Derrotar a Charlie Kirk (La Casa Blanca)",
                    List.of(
                            new BossChapter(
                                    "amlo",
                                    "AMLO",
                                    "Mini-Jefe · Patio Central",
                                    900,
                                    () -> ModEntities.AMLO,
                                    "Esquiva siempre perpendicularmente a su frente para burlar su grieta explosiva y nunca recibas sus tarjetas antes de que lance la Despensa del DIF.",
                                    "Armadura Refinada / Palacio, Escudo, Arco, Cubo de Agua",
                                    List.of(
                                            new AttackGuidePage(
                                                    "Ahí están las masacres",
                                                    "Grieta explosiva frontal",
                                                    0xFFD11F2A,
                                                    "Desata una hilera de explosiones en cadena hacia adelante abriendo el piso en línea recta.",
                                                    "Muévete hacia un costado (90°); nunca retrocedas por la misma línea del ataque.",
                                                    "Flanquea lateralmente para pegarle mientras termina las detonaciones.",
                                                    AttackAnimationKind.AMLO_MASACRES_RIFT
                                            ),
                                            new AttackGuidePage(
                                                    "Abrazos, no balazos",
                                                    "Tirón frontal + Debilidad",
                                                    0xFFEC4899,
                                                    "Te atrae magnéticamente hacia su rango cuerpo a cuerpo y aplica debilidad.",
                                                    "Esprinta en diagonal hacia afuera o bloquea con escudo al quedar frente a él.",
                                                    "Da 1-2 golpes rápidos al acercarte y vuelve a separarte.",
                                                    AttackAnimationKind.AMLO_ABRAZOS_PULL
                                            ),
                                            new AttackGuidePage(
                                                    "Becas Benito Juárez",
                                                    "Tarjetas · Clavan en seco",
                                                    0xFF9E1620,
                                                    "Dispara tarjetas giratorias que detienen por completo tu velocidad horizontal con Lentitud V al impactar.",
                                                    "Cúbrete tras las columnas del patio o haz strafe continuo.",
                                                    "Contraataca con arco desde cobertura entre ráfagas.",
                                                    AttackAnimationKind.AMLO_BECAS_CARDS
                                            ),
                                            new AttackGuidePage(
                                                    "Despensa del DIF Aérea",
                                                    "Caja pesada parabólica",
                                                    0xFFF59E0B,
                                                    "Arroja una despensa gigante por el aire que aplasta en área al tocar el piso.",
                                                    "Sigue su trayectoria parabólica y sal del círculo de impacto.",
                                                    "AMLO queda libre mientras la despensa cae lejos de ti.",
                                                    AttackAnimationKind.AMLO_DESPENSA_DROP
                                            )
                                    )
                            ),
                            new BossChapter(
                                    "claudia_sheinbaum",
                                    "Claudia Sheinbaum",
                                    "Jefa Principal · Palacio",
                                    1250,
                                    () -> ModEntities.CLAUDIA_SHEINBAUM,
                                    "Anuncia sus frases en barra de acción junto a telegrafiados 3D (láser guinda, carpeta gigante ámbar, sellos en el piso y destello de flanqueo). Aléjate de las paredes, salta sobre sus ondas sísmicas y baja el escudo tras su barrido 360°.",
                                    "Manzanas Doradas, Agua/Perla, Arma cuerpo a cuerpo vs Granaderos",
                                    List.of(
                                            new AttackGuidePage(
                                                    "No voy a responder a eso",
                                                    "0.9s Láser -> Choque muro",
                                                    0xFFD11F2A,
                                                    "Te apunta durante 0.9s con un láser guinda y anillos cerrándose antes de lanzar un rayo de 18m (14.5-16.5 dmg + choque muro) más onda de choque.",
                                                    "Sal del eje del láser antes de los 0.9s y NUNCA pelees pegado a una pared para evitar el daño de impacto.",
                                                    "Tras el rayo entra en pausa de 2.6–3.4s perfecta para flanquearla.",
                                                    AttackAnimationKind.CLAUDIA_SONIC_POINT
                                            ),
                                            new AttackGuidePage(
                                                    "Estamos hablando de fútbol",
                                                    "2 ráfagas + Onda saltable",
                                                    0xFFD97706,
                                                    "Lanza 2 ráfagas de 3–4 balones y levanta una Carpeta Gigante que azota en el tick 72 creando 1 onda ámbar saltable en Fase 1 (2 ondas escalonadas en Fase 2).",
                                                    "Muévete en arco frente a los balones, aléjate >6.5m del azote y SALTA por encima del anillo ámbar al llegar.",
                                                    "En Fase 2 espera a saltar la segunda onda antes de entrar cuerpo a cuerpo.",
                                                    AttackAnimationKind.CLAUDIA_CARPETA_SLAM
                                            ),
                                            new AttackGuidePage(
                                                    "Voy a abrir una carpeta de investigación",
                                                    "Levita + Azote + Escoltas",
                                                    0xFF9E1620,
                                                    "Abre su carpeta atrayendo suavemente, te mantiene levitando y te azota contra el piso (13.5 mág. + caída) mientras invoca 1–2 escoltas por jugador (máx. 6).",
                                                    "Lleva vida alta o Cubo de Agua/Perla para amortiguar el azote.",
                                                    "Elimina rápido a los escoltas invocados (usa melee contra los Granaderos inmunes a flechas).",
                                                    AttackAnimationKind.CLAUDIA_VORTEX_LEVITATE
                                            ),
                                            new AttackGuidePage(
                                                    "Eeehh...",
                                                    "3 abanicos · Lentitud II",
                                                    0xFFE6AF35,
                                                    "Dispara 3 oleadas seguidas de 4 tarjetas en abanico (5 en Fase 2) con estela guinda/oro que reducen velocidad brevemente.",
                                                    "Abre un poco de distancia para que el abanico se separe y pasa por los huecos entre tarjetas.",
                                                    "Tras la tercera oleada queda sin guardia para conectarle combo directo.",
                                                    AttackAnimationKind.CLAUDIA_CARD_FAN
                                            ),
                                            new AttackGuidePage(
                                                    "Six Seven",
                                                    "Radio 2.55m · Carga 1.8s",
                                                    0xFFFACC15,
                                                    "Dibuja 3+ círculos rúnicos guinda/oro bajo tus pies que giran 1.8s (36 ticks) antes de erupcionar pilares verticales (2 tandas bajo el 45% HP).",
                                                    "Camina o esprinta fuera del borde brillante de cada círculo antes de que cierre la cruz interior.",
                                                    "Puedes seguir disparando con arco mientras sales de los círculos.",
                                                    AttackAnimationKind.CLAUDIA_GROUND_SEALS
                                            ),
                                            new AttackGuidePage(
                                                    "Yo escondí a Debani",
                                                    "Dash + 4.3m Rompe-escudos",
                                                    0xFF881337,
                                                    "En el tick 10 parpadea a tu espalda/flanco con estela dorada y 0.5s después ejecuta un tajo 360° de 4.3m que desactiva escudos (+ 6 tarjetas radiales en Fase 2).",
                                                    "Al ver el teletransporte hacia ti, esprinta >4.5m hacia afuera y NO bloquees con escudo.",
                                                    "Acércate justo al terminar el giro circular cuando termine la estela guinda.",
                                                    AttackAnimationKind.CLAUDIA_FLASH_STEP
                                            )
                                    )
                            )
                    )
            ),
            new StageChapter(
                    "V",
                    "La Cisterna",
                    DungeonStage.CISTERNA,
                    "Requisito: Derrotar a Claudia Sheinbaum (El Palacio Nacional)",
                    List.of(
                            new BossChapter(
                                    "nina_fubolita",
                                    "La Niña Futbolista",
                                    "Mini-Jefa · Cancha Exterior",
                                    450,
                                    () -> ModEntities.NINA_FUBOLITA,
                                    "Derrótala en la cancha de la superficie tras activar el balón para destapar el acceso a La Cisterna. Alterna escudo contra sus tiros y presión en diagonal.",
                                    "Escudo, Espada rápida, Arco de apoyo",
                                    List.of(
                                            new AttackGuidePage(
                                                    "Pelotazos de Cancha",
                                                    "Disparo veloz con empuje",
                                                    0xFF28A854,
                                                    "Patea balones de fútbol a alta velocidad con rebote y empuje que cortan la carga frontal.",
                                                    "Avanza en diagonal o bloquea el disparo puntual con escudo.",
                                                    "Entre disparos acorta distancia y golpéala sin descanso; vencerla abre la compuerta.",
                                                    AttackAnimationKind.NINA_SOCCER_SHOTS
                                            )
                                    )
                            ),
                            new BossChapter(
                                    "dama_del_abismo",
                                    "Debani",
                                    "Jefa Principal · 1750 HP Submarino",
                                    1750,
                                    () -> ModEntities.DAMA_DEL_ABISMO,
                                    "Combate totalmente submarino de 6 ataques especiales + Apagón en Fase 2. Es obligatorio llevar Agilidad Acuática III, Respiración Acuática y Tridente con Empalamiento o arco fuerte. Nada en las 3 dimensiones (también arriba/abajo) para esquivar.",
                                    "Agilidad Acuática III, Respiración Acuática, Tridente/Arco",
                                    List.of(
                                            new AttackGuidePage(
                                                    "Remolino de la Cisterna",
                                                    "4s Succión 15m -> Estallido 17 dmg",
                                                    0xFF06B6D4,
                                                    "Forma un embudo 3D de 6 anillos giratorios durante 4s (80 ticks) que atrae dentro de 15m, hace daño mágico continuo (4 cada 0.75s) y detona en 9.5m (17 dmg + pilar).",
                                                    "Nada en diagonal hacia afuera con Agilidad Acuática III en cuanto veas encogerse el embudo para salir de los 9.5m.",
                                                    "Mientras canaliza el embudo está inmóvil: lánzale el tridente o flechas desde fuera de 10m.",
                                                    AttackAnimationKind.DEBANI_WHIRLPOOL
                                            ),
                                            new AttackGuidePage(
                                                    "Embestida Sumergida",
                                                    "2-3 cargas · 20 dmg",
                                                    0xFF38BDF8,
                                                    "Apunta un láser cian con 3 anillos durante 0.75s y se lanza girando como taladro a gran velocidad 2 veces seguidas (3 veces en Fase 2) haciendo 20 dmg.",
                                                    "Nada perpendicularmente (hacia arriba, abajo o un costado) justo antes de cada carga y cuenta las 2–3 repeticiones.",
                                                    "Al frenar tras la última carga tiene 2.6–3.4s de pausa limpia para castigarla.",
                                                    AttackAnimationKind.DEBANI_HYDRO_DASH
                                            ),
                                            new AttackGuidePage(
                                                    "Ráfaga de Agua Negra",
                                                    "5-7 proyectiles · 15 dmg + -45 Aire",
                                                    0xFF8B5CF6,
                                                    "Dispara un abanico de 5 proyectiles de agua negra 3D (doble ráfaga de 7 en Fase 2) que dañan fuerte (15 dmg) y drenan -45 de oxígeno por impacto.",
                                                    "Aprovecha la movilidad 3D del agua (sube o baja además de ir de lado) para pasar entre los proyectiles.",
                                                    "Si te queda poco aire prioriza burbujas o poción de respiración antes de acercarte otra vez.",
                                                    AttackAnimationKind.DEBANI_WATER_BOLTS
                                            ),
                                            new AttackGuidePage(
                                                    "Desborde de la Cisterna",
                                                    "4-6 marcas 1.7s -> Pilar 18.5-21 dmg",
                                                    0xFFF59E0B,
                                                    "Invoca marcas circulares presurizadas de 2.65m en el suelo de la cisterna (4 en Fase 1; 2 oleadas en Fase 2) que burbujean 1.7s y erupcionan columnas de 14m con empuje vertical + Lentitud.",
                                                    "Sal del círculo brillante en el fondo o nada a media altura (>5.5m sobre el piso) antes de que cierre la cruz rúnica.",
                                                    "Mientras marca el piso sigue flotando lento y es un blanco fácil a distancia.",
                                                    AttackAnimationKind.DEBANI_GEYSER_ERUPTION
                                            ),
                                            new AttackGuidePage(
                                                    "Grito Bajo el Agua",
                                                    "Haz 18m (19.5-22.5) + Anillos 15.5m",
                                                    0xFF22D3EE,
                                                    "Carga 1.1s un núcleo sónico en su pecho y dispara un haz de 18m (-35 aire) junto con anillos horizontales de presión (2 en Fase 2) de hasta 15.5m con Fatiga al picar.",
                                                    "Esquiva el haz de lado antes del disparo y, al ver crecer el anillo horizontal, NADA HACIA ARRIBA O ABAJO (>1.5m de desnivel) para pasarlo limpio.",
                                                    "Tiene 1.1s de carga estática perfecta para clavarle disparos críticos desde ángulo lateral.",
                                                    AttackAnimationKind.DEBANI_SONAR_PULSE
                                            ),
                                            new AttackGuidePage(
                                                    "Aparición en lo Oscuro",
                                                    "TP tinta + 4.4m Rompe-escudos",
                                                    0xFFE11D48,
                                                    "Se disuelve en tinta luminosa para flanquear a 3.6m de ti, gira su cuchilla de agua 0.9s y ejecuta un tajo 360° de 4.4m (20–23 dmg) que DESACTIVA ESCUDOS (+ 6 proyectiles radiales en Fase 2).",
                                                    "Apenas aparezca detrás de ti y gire el anillo de 4.4m, nada rápido hacia atrás y NO levantes el escudo.",
                                                    "Al terminar el tajo circular queda descubierta para devolverle un combo rápido.",
                                                    AttackAnimationKind.DEBANI_ABYSSAL_AMBUSH
                                            ),
                                            new AttackGuidePage(
                                                    "Apagón de la Cisterna · Fase 2 (<50% HP)",
                                                    "Oscuridad + Refuerzos + Violeta",
                                                    0xFF7E22CE,
                                                    "Al bajar de 875 HP apaga la iluminación de la cisterna con Oscuridad periódica, invoca buscadoras de refuerzo y potencia a violeta todos sus ataques.",
                                                    "No te quedes quieto en lo oscuro: usa el brillo bioluminiscente violeta/cian de sus anillos, chorros y láseres como referencia.",
                                                    "Elimina rápido a las buscadoras hinchadas de refuerzo antes de seguir con Debani.",
                                                    AttackAnimationKind.DEBANI_ABYSSAL_BLACKOUT
                                            )
                                    )
                            )
                    )
            ),
            new StageChapter(
                    "VI",
                    "Zona Anti",
                    DungeonStage.ANTI_LON_TERRY,
                    "Requisito: Derrotar a Debani (La Cisterna)",
                    List.of(
                            new BossChapter(
                                    "anti_lon_terry",
                                    "Anti Lon Terry",
                                    "Jefe Final · 3 Fases + Clones",
                                    3000,
                                    () -> ModEntities.ANTI_LON_TERRY,
                                    "Batalla definitiva en 3 fases: en Fase 1 y 2 alterna cuerpo a cuerpo y lectura rápida de sus 14 mecánicas; en Fase 3 Colosal (#1 Reynosa Tamaulipas) cambia 100% a combate a distancia apuntando a la cabeza (+30% daño) y esquivando bordes.",
                                    "Equipo Astralita Crómica, Arco Astralita / Lanza a distancia, Alas Scarty, Manzanas ENC",
                                    List.of(
                                            new AttackGuidePage(
                                                    "Rondas de Clones Anti y Barrera",
                                                    "Versiones Anti invulnerables",
                                                    0xFF00F5FF,
                                                    "Entre fases de combate protege su barra e invoca versiones corruptas de jefes anteriores (Anti Jefri, Anti José Torres, Anti Charlie, Anti Trump, Anti Claudia, Anti Debani).",
                                                    "Separa a los clones usando toda la explanada para no comer combos superpuestos.",
                                                    "Derrota a todos los clones activos de la oleada para romper su campo protector y continuar la batalla.",
                                                    AttackAnimationKind.ANTI_GLITCH_CLONES
                                            ),
                                            new AttackGuidePage(
                                                    "Golpe Parpadeo (Blink Strike)",
                                                    "TP espalda -> Tajo 15-20 dmg",
                                                    0xFF06B6D4,
                                                    "Fases 1–2: en 0.2s se teletransporta detrás de ti con estela glitch y 0.3s después ejecuta un tajo cercano (~4–5.5m) con Lentitud y empuje.",
                                                    "Apenas desaparezca entre partículas cian, esprinta o da un salto lateral sin quedarte quieto en el sitio anterior.",
                                                    "Tras el tajo entra en pausa corta para responder con espada o arco.",
                                                    AttackAnimationKind.ANTI_BLINK_STRIKE
                                            ),
                                            new AttackGuidePage(
                                                    "Ráfaga de Orbes Glitch",
                                                    "3 / 5 / 9 orbes teledirigidos",
                                                    0xFF38BDF8,
                                                    "Dispara un abanico secuencial de orbes glitch rápidos: 3 orbes en Fase 1 (12 dmg), 5 en Fase 2 (13.5 dmg) y 9 de largo alcance desde el borde en Fase 3 (16 dmg).",
                                                    "Muévete lateralmente en perpendicular al abanico en Fase 1–2; en Fase 3 mantén strafe largo por los costados.",
                                                    "Aprovecha los intervalos entre descargas para cargar disparos a su cabeza en Fase 3.",
                                                    AttackAnimationKind.ANTI_GLITCH_BARRAGE
                                            ),
                                            new AttackGuidePage(
                                                    "Vórtice del Vacío y Doble Tajo",
                                                    "Atracción + 2 tajos 7m + 8 orbes",
                                                    0xFF8B5CF6,
                                                    "Fases 1–2: succiona durante 0.7s hacia un anillo de portal (7.2m), mete 2 tajos giratorios (14–17.5 dmg) y expulsa 8 orbes rasantes al suelo.",
                                                    "Esprinta o usa gancho/impulso para salir fuera del anillo de 7.2m antes del segundo 0.75 y salta/esquiva los 8 orbes.",
                                                    "Cuando termine de expulsar los 8 orbes rasantes queda libre para entrar.",
                                                    AttackAnimationKind.ANTI_VOID_VORTEX
                                            ),
                                            new AttackGuidePage(
                                                    "Emboscada de Espejismos Fantasma",
                                                    "4 puntos -> Golpea al DORADO",
                                                    0xFFFACC15,
                                                    "Fases 1–2: coloca 3 clones morados falsos y 1 cuerpo real DORADO en los 4 puntos cardinales; tras 1.3s disparan 4 láseres mortales cruzando el centro.",
                                                    "No te quedes en el centro mirando a los morados: corre directamente hacia el clon que brilla con partículas DORADAS.",
                                                    "Golpear al Anti Lon Terry DORADO antes del tick 27 INTERRUMPE por completo los 4 láseres.",
                                                    AttackAnimationKind.ANTI_PHANTOM_AMBUSH
                                            ),
                                            new AttackGuidePage(
                                                    "Pisotón Sísmico Glitch",
                                                    "Onda expansiva en Fase 2",
                                                    0xFFA855F7,
                                                    "Fase 2: golpea el suelo con fuerza generando una onda expansiva glitch veloz que recorre toda la plataforma.",
                                                    "Observa el destello al alzar el cuerpo y salta con buen timing justo sobre la onda expansiva.",
                                                    "Aterriza tras la onda y sigue presionándolo con ataques medios.",
                                                    AttackAnimationKind.ANTI_GIANT_SLAM
                                            ),
                                            new AttackGuidePage(
                                                    "Pilares de Error",
                                                    "3 / 6 columnas bajo los pies",
                                                    0xFFEC4899,
                                                    "Fases 2–3: marca 3 columnas de error en Fase 2 (16 dmg) y 6 en Fase 3 (18 dmg) debajo de los jugadores antes de erupcionar desde el suelo.",
                                                    "Camina fuera de los cuadros glitch luminosos apenas aparezcan en el piso bajo tus pies.",
                                                    "Puedes seguir disparando sin parar mientras te desplazas lateralmente.",
                                                    AttackAnimationKind.ANTI_ERROR_PILLARS
                                            ),
                                            new AttackGuidePage(
                                                    "Aplastamiento Colosal · 2 Manos",
                                                    "Radio 6.1m · Quema Tótem / Letal",
                                                    0xFFDC2626,
                                                    "Fases 1–3: desaparece/alza 2 manos gigantes sobre 2 zonas separadas de la arena y tras 2.4s aplasta el suelo (radio 6.1m) con impacto letal/rompe-tótem.",
                                                    "Identifica las 2 sombras gigantes cuadradas y sal inmediatamente de ambos cuadrados (>6.5m del centro de cada mano).",
                                                    "En Fase 3 puedes disparar flechas a las propias manos gigantes mientras bajan.",
                                                    AttackAnimationKind.ANTI_COLOSSAL_CRUSH
                                            ),
                                            new AttackGuidePage(
                                                    "Agarre de Mano Colosal",
                                                    "8s · [ESPACIO] x28 o Disparo aliado",
                                                    0xFF9D1EFF,
                                                    "Atrapa a 1–2 jugadores en el aire durante 8s dentro de manos colosales; si no se liberan antes de acabar el contador, la mano aplasta mortalmente.",
                                                    "Si te atrapa: pulsa rápido [ESPACIO] (o teclas de movimiento) 28 veces. En cooperativo: tus aliados deben DISPARAR flechas/tridentes a la mano.",
                                                    "Al romper el agarre el jugador cae con Caída Lenta y todo el equipo puede reanudar daño.",
                                                    AttackAnimationKind.ANTI_COLOSSAL_GRAB
                                            ),
                                            new AttackGuidePage(
                                                    "Láser Crómico Rasante",
                                                    "Barrido bajo -> Salta >0.9m",
                                                    0xFFF43F5E,
                                                    "Fases 2–3: carga 1.3s un extremo y barre toda la plataforma con un rayo crómico rasante de lado a lado (17–21 dmg + fuego).",
                                                    "El rayo barre pegado al piso (<0.9m): SALTA justo cuando el haz pase por ti o planea por encima con Alas Scarty.",
                                                    "Justo antes y después del barrido su cabeza queda totalmente expuesta a distancia.",
                                                    AttackAnimationKind.ANTI_CHROMATIC_LASER
                                            ),
                                            new AttackGuidePage(
                                                    "Anillos de Meteoros de Reynosa",
                                                    "3 meteoros + Ondas de 24m",
                                                    0xFFF59E0B,
                                                    "Fases 2–3: fija 3 objetivos secuenciales (cada 1.1s); cada cometa impacta en 4.2m (17.5–21 dmg) y libera una onda expansiva gigante de 24m (13–16 dmg).",
                                                    "Sal del círculo rojo de 4.2m antes de que caiga el cometa dorado y prepárate para SALTAR las 3 ondas consecutivas.",
                                                    "Sigue rotando por el borde exterior mientras disparas entre impacto e impacto.",
                                                    AttackAnimationKind.ANTI_METEOR_RINGS
                                            ),
                                            new AttackGuidePage(
                                                    "Mirada Corrupta",
                                                    "2.5s aviso -> Dale la espalda",
                                                    0xFFD11F2A,
                                                    "Fases 1–3: concentra durante 2.5s un ojo corrupto con aviso en barra; al estallar golpea con 18–22 dmg + Ceguera + Lentitud III a cualquiera que lo esté mirando.",
                                                    "Antes de cumplirse los 2.5s GIRA LA CÁMARA 180° para darle completamente la espalda.",
                                                    "Apenas suene el impacto glitch vuelve a girar la cámara y dispara sin pérdida de daño.",
                                                    AttackAnimationKind.ANTI_CORRUPT_GAZE
                                            ),
                                            new AttackGuidePage(
                                                    "Enlace de Datos",
                                                    "8s · Máximo 7 bloques de distancia",
                                                    0xFF00F5FF,
                                                    "Fases 2–3: enlaza a 2 jugadores (o a 1 jugador con un nodo glitch si va solo) durante 8s; si la separación supera 7.0 bloques el enlace revienta (16–20 dmg + Levitación).",
                                                    "Permanece a menos de 7.0 bloques de tu compañero enlazado (o del nodo en solitario); el rayo se vuelve rojo cuando está por romperse.",
                                                    "Muévanse juntos al esquivar meteoros o láseres para sobrevivir los 8s y estabilizar el enlace.",
                                                    AttackAnimationKind.ANTI_DATA_TETHER
                                            ),
                                            new AttackGuidePage(
                                                    "Virus de Datos · Puerto de Descarga",
                                                    "8.5s · Lleva al anillo dorado",
                                                    0xFFEAB308,
                                                    "Fases 2–3: marca a un portador durante 8.5s y genera un anillo dorado. Si el tiempo expira explota en 6m (22–26 dmg + Wither); si entra al anillo, el virus DAÑA AL JEFE.",
                                                    "Si portas el virus corre directo al Puerto de Descarga dorado (brillo End Rod); si NO lo portas, aléjate >6m del portador.",
                                                    "Descargar el virus le quita vida máxima porcentual a Anti Lon Terry y frena su siguiente especial.",
                                                    AttackAnimationKind.ANTI_DATA_VIRUS
                                            ),
                                            new AttackGuidePage(
                                                    "Fase 3 Colosal · #1 Reynosa",
                                                    "Solo distancia · Cabeza +30% dmg",
                                                    0xFFE6AF35,
                                                    "En Fase 3 se posiciona como coloso gigante rotando por los 4 bordes exteriores (Norte/Sur/Este/Oeste) y sus golpes escalan si intentas acercarte.",
                                                    "NO intentes pelear cuerpo a cuerpo cerca del borde donde está parado; mantente en la explanada central.",
                                                    "Dispara a distancia con el Arco de Astralita apuntando a la CABEZA para infligir +30% de daño crítico garantizado.",
                                                    AttackAnimationKind.ANTI_PHASE3_RANGED
                                            )
                                    )
                            )
                    )
            )
    );

    private BossGuideData() {
    }

    public static boolean isChapterUnlocked(StageChapter chapter) {
        if (chapter == null) {
            return false;
        }
        if (ClientDungeonProgression.isStageUnlocked(chapter.stage())) {
            return true;
        }
        DungeonStage prev = chapter.stage().previous();
        if (prev != null && ClientDungeonProgression.isCompleted(prev)) {
            return true;
        }
        for (BossChapter boss : chapter.bosses()) {
            EncyclopediaEntry entry = EncyclopediaRegistry.getById("entity_" + boss.id());
            if (entry != null && ClientDungeonProgression.isEntryUnlocked(entry)) {
                return true;
            }
        }
        return ClientDungeonProgression.isEntryDirectlyDiscovered(DungeonProgressionState.UNLOCK_ALL_ENTRIES_TOKEN);
    }

    public static int getUnlockedChapterCount() {
        int count = 0;
        for (StageChapter chapter : CHAPTERS) {
            if (isChapterUnlocked(chapter)) {
                count++;
            }
        }
        return count;
    }

    public static int findDefaultChapterIndex() {
        int lastUnlocked = -1;
        for (int i = 0; i < CHAPTERS.size(); i++) {
            StageChapter ch = CHAPTERS.get(i);
            if (isChapterUnlocked(ch)) {
                if (!ClientDungeonProgression.isCompleted(ch.stage())) {
                    return i;
                }
                lastUnlocked = i;
            }
        }
        return lastUnlocked;
    }
}
