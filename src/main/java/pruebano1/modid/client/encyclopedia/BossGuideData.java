package pruebano1.modid.client.encyclopedia;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.List;
import java.util.function.Supplier;

/** Datos de capítulos, jefes y ataques para la guía de jefes. */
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
        ANTI_PHASE3_RANGED,
        GLITCH_FIST_SLAM,
        GLITCH_DATA_VIRUS,
        GLITCH_SKY_LASER
    }

    public record AttackGuidePage(
            String title,
            String dangerBadge,
            String defenseTag,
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
            @Nullable Supplier<EntityType<? extends LivingEntity>> entityTypeSupplier,
            String defeatSummary,
            String recommendedGear,
            List<AttackGuidePage> attacks
    ) {
    }

    public record StageChapter(
            String romanNumeral,
            String stageTitle,
            @Nullable DungeonStage stage,
            boolean alwaysUnlocked,
            String unlockMissionHint,
            List<BossChapter> bosses
    ) {
    }

    public static final List<StageChapter> CHAPTERS = List.of(
            new StageChapter(
                    "I",
                    "Isla Penstein",
                    DungeonStage.ISLA_PENSTEIN,
                    false,
                    "Requisito: Habilitar Isla Penstein en la Enciclopedia",
                    List.of(
                            new BossChapter(
                                    "pi_didi",
                                    "Pi Didi",
                                    "Mini jefe - Mansión",
                                    300,
                                    () -> ModEntities.PI_DIDI,
                                    "Vence primero a los niños de la entrada y usa las columnas para taparte de sus ataques.",
                                    "Arco Corto Escarlata, escudo y pociones",
                                    List.of(
                                            new AttackGuidePage(
                                                    "Botellazo de Aceite",
                                                    "Quita vida y te hace lento",
                                                    "DETRAS DE PARED",
                                                    0xFFE6AF35,
                                                    "Levanta el brazo y te avienta una botella de aceite que te hace caminar lento.",
                                                    "Ponte detrás de una columna para que no te vea o aléjate de él.",
                                                    "Dispara dos flechas justo después de que aviente la botella.",
                                                    AttackAnimationKind.PI_DIDI_OIL_THROW
                                            ),
                                            new AttackGuidePage(
                                                    "Fajo de Dinero Especial",
                                                    "Golpe fuerte - Carga 3.4s",
                                                    "USA TU ESCUDO",
                                                    0xFF28A854,
                                                    "Junta billetes arriba de su cabeza por 3 segundos y lanza un golpe que te avienta lejos.",
                                                    "Levanta tu escudo mirando hacia él antes de que termine de cargar.",
                                                    "Pégale de lejos mientras empieza a juntar los billetes.",
                                                    AttackAnimationKind.PI_DIDI_MONEY_SONIC
                                            )
                                    )
                            ),
                            new BossChapter(
                                    "jefri_penstein",
                                    "Jefri Penstein",
                                    "Jefe principal - Isla",
                                    500,
                                    () -> ModEntities.JEFRI_PENSTEIN,
                                    "Lleva Cubo de Agua para no morir si te avienta arriba y dispárale con arco cuando flote.",
                                    "Cubo de Agua obligatorio, arco y espada",
                                    List.of(
                                            new AttackGuidePage(
                                                    "Llamado de Niños en el Aire",
                                                    "Flota y saca niños",
                                                    "ARCO Y ESPADA",
                                                    0xFF4BB58A,
                                                    "Sube flotando al aire y llama de 2 a 6 niños para que te persigan.",
                                                    "Camina en círculo para que no te encierren y júntalos frente a ti.",
                                                    "Vence rápido a los niños con espada y dispárale flechas arriba.",
                                                    AttackAnimationKind.JEFRI_SUMMON_FLOAT
                                            ),
                                            new AttackGuidePage(
                                                    "Lluvia de Toallas",
                                                    "Cae desde el cielo",
                                                    "HUECO LIBRE",
                                                    0xFFD11F2A,
                                                    "Hace caer filas de toallas desde arriba dejando espacios libres entre ellas.",
                                                    "Busca un espacio vacío en el piso y quédate quieto ahí sin correr a lo loco.",
                                                    "Acércate a pegarle apenas baje al suelo cuando acabe la lluvia.",
                                                    AttackAnimationKind.JEFRI_KOTEX_RAIN
                                            ),
                                            new AttackGuidePage(
                                                    "Lanzamiento al Cielo",
                                                    "Caída muy alta",
                                                    "CUBO DE AGUA",
                                                    0xFF9D1EFF,
                                                    "Si estás cerca te levanta un momento y luego te lanza muy alto para que caigas fuerte.",
                                                    "Aléjate más de 18 bloques o pon agua en el piso justo antes de tocar tierra.",
                                                    "Después de soltarte tarda en hacerlo otra vez, aprovecha de cerca.",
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
                    false,
                    "Requisito: Derrotar a Jefri Penstein",
                    List.of(
                            new BossChapter(
                                    "jose_torres",
                                    "José Torres",
                                    "Jefe principal - Mansión",
                                    700,
                                    () -> ModEntities.JOSE_TORRES,
                                    "Usa la armadura Jotwils completa o el Brazalete de Calor. No uses Escarlata normal porque el frío te baja vida.",
                                    "Set Jotwils 4/4 o Brazalete de Calor, arco",
                                    List.of(
                                            new AttackGuidePage(
                                                    "Llamado de Zombies",
                                                    "3 a 6 zombies rápidos",
                                                    "ALINEA Y PEGA",
                                                    0xFF43A047,
                                                    "Llama varios zombies rápidos que pegan más fuerte a mitad de la pelea.",
                                                    "Camina hacia atrás al pasillo amplio para juntarlos todos frente a ti.",
                                                    "Vence rápido a los zombies antes de que José te lance hielo.",
                                                    AttackAnimationKind.JOSE_ZOMBIE_WAVE
                                            ),
                                            new AttackGuidePage(
                                                    "Vuelo y Empujón de Frío",
                                                    "Sube alto y empuja",
                                                    "ESPALDA LIBRE",
                                                    0xFF38BDF8,
                                                    "Sube muy alto flotando, te sube con él y te avienta lejos con mucho frío.",
                                                    "Pelea con espacio libre detrás tuyo y ten Cubo de Agua al bajar.",
                                                    "Dispara un par de flechas mientras vuelves a acercarte.",
                                                    AttackAnimationKind.JOSE_DIALECTO_PUSH
                                            ),
                                            new AttackGuidePage(
                                                    "Bolas de Hielo Seguidas",
                                                    "Te hace lento y congela",
                                                    "ESQUIVA DE LADO",
                                                    0xFF60A5FA,
                                                    "Avienta varias bolas de hielo seguidas que congelan el piso donde caen.",
                                                    "Camina de lado sin parar o cubre las bolas sueltas con tu escudo.",
                                                    "Acércate en diagonal justo cuando pase la última bola de hielo.",
                                                    AttackAnimationKind.JOSE_ICE_VOLLEY
                                            ),
                                            new AttackGuidePage(
                                                    "Bola de Hielo Gigante",
                                                    "Explosión grande de hielo",
                                                    "CORRE DE LADO",
                                                    0xFF1D4ED8,
                                                    "Sube al aire y junta una bola gigante de hielo arriba suyo antes de aventarla.",
                                                    "Corre hacia un lado porque tu escudo no frena la explosión de hielo.",
                                                    "Al aventar la bola gigante baja al piso y queda abierto para pegarle.",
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
                    false,
                    "Requisito: Derrotar a José Torres",
                    List.of(
                            new BossChapter(
                                    "charlie_kirk",
                                    "Charlie Kirk",
                                    "Jefe principal - Salón Oval",
                                    1000,
                                    () -> ModEntities.CHARLIE_KIRK,
                                    "Da vueltas por las orillas. Al bajar a mitad de vida llama a Trump y se vuelve inmune hasta vencerlo.",
                                    "Armadura fuerte, espada, pico y arco",
                                    List.of(
                                            new AttackGuidePage(
                                                    "Rueda de 8 Armas",
                                                    "Balas y cohetes alrededor",
                                                    "DA VUELTAS",
                                                    0xFFE6AF35,
                                                    "Ocho armas giran a su alrededor disparando balas y cohetes en su segunda fase.",
                                                    "Corre dando vueltas por el salón y nunca te quedes quieto en el mismo lugar.",
                                                    "Pégale cuando las armas paren de disparar unos segundos.",
                                                    AttackAnimationKind.CHARLIE_WEAPON_RING
                                            ),
                                            new AttackGuidePage(
                                                    "Marca Epstein y Niños",
                                                    "Te levanta y saca niños",
                                                    "MATA A LOS NINOS",
                                                    0xFFA855F7,
                                                    "Te levanta un poquito, te pone una marca en pantalla y aparecen niños alrededor a perseguirte.",
                                                    "No te hace daño al bajar, así que saca tu espada y vence rápido a los niños que salen.",
                                                    "Cuando no haya niños cerca puedes volver a pegarle directo a Charlie.",
                                                    AttackAnimationKind.CHARLIE_TELEKINESIS
                                            ),
                                            new AttackGuidePage(
                                                    "Escudo con Trump",
                                                    "Inmune a mitad de vida",
                                                    "ATACA A TRUMP",
                                                    0xFFD11F2A,
                                                    "Al llegar a mitad de vida llama a Donald Trump y bloquea todo el daño.",
                                                    "No gastes flechas ni golpes en Charlie mientras siga con su escudo.",
                                                    "Vence primero a Donald Trump para apagar el escudo de Charlie.",
                                                    AttackAnimationKind.CHARLIE_TRUMP_SHIELD
                                            )
                                    )
                            ),
                            new BossChapter(
                                    "donald_trump",
                                    "Donald Trump",
                                    "Subjefe Fase 2 - Casa Blanca",
                                    800,
                                    () -> ModEntities.DONALD_TRUMP,
                                    "Atácalo primero en cuanto salga. Lleva un pico por su pared de ladrillos y sal rápido de los círculos.",
                                    "Pico rápido, manzanas doradas y espada o arco",
                                    List.of(
                                            new AttackGuidePage(
                                                    "Muro Fronterizo",
                                                    "Pared de ladrillos rápida",
                                                    "RODEA O PICA",
                                                    0xFFB07B16,
                                                    "Marca una línea dorada y levanta una pared de ladrillos que tapa el camino.",
                                                    "Rodéala por una orilla o pica un hueco rápido si te deja encerrado.",
                                                    "Puedes usar esa misma pared un momento para taparte de Charlie.",
                                                    AttackAnimationKind.TRUMP_BORDER_WALL
                                            ),
                                            new AttackGuidePage(
                                                    "Círculos Explosivos",
                                                    "Explosiones en el piso",
                                                    "SAL DEL CIRCULO",
                                                    0xFFEF4444,
                                                    "Marca círculos rojos con luz blanca en el piso donde estás que luego explotan.",
                                                    "En cuanto veas el círculo rojo bajo tus pies, corre recto hacia afuera.",
                                                    "Mientras marca el piso se queda quieto para que le dispares.",
                                                    AttackAnimationKind.TRUMP_LASER_STRIKE
                                            ),
                                            new AttackGuidePage(
                                                    "Bolas de Arancel",
                                                    "Bolas que te hacen débil",
                                                    "DETRAS DE PARED",
                                                    0xFF28A854,
                                                    "Lanza bolas doradas y rojas que te siguen un poco y te quitan fuerza.",
                                                    "Haz que choquen contra una columna o detrás de su propia pared de ladrillos.",
                                                    "Aprovecha cuando termine de lanzarlas para acercarte a pegarle.",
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
                    false,
                    "Requisito: Derrotar a Charlie Kirk",
                    List.of(
                            new BossChapter(
                                    "amlo",
                                    "AMLO",
                                    "Mini jefe - Patio Central",
                                    900,
                                    () -> ModEntities.AMLO,
                                    "Sal rápido del círculo rojo de cohetes y usa las columnas del patio para taparte de sus tarjetas.",
                                    "Armadura Palacio, escudo, arco y agua",
                                    List.of(
                                            new AttackGuidePage(
                                                    "Ahí están las masacres",
                                                    "Cohetes desde el cielo",
                                                    "SAL DEL CIRCULO",
                                                    0xFFD11F2A,
                                                    "Señala al frente y pinta un círculo rojo grande en el piso donde caen cohetes del cielo.",
                                                    "Corre fuera del círculo rojo apenas aparezca bajo tus pies.",
                                                    "Mientras caen los cohetes lejos, AMLO queda libre para pegarle.",
                                                    AttackAnimationKind.AMLO_MASACRES_RIFT
                                            ),
                                            new AttackGuidePage(
                                                    "Abrazos, no balazos",
                                                    "Te jala y te abraza",
                                                    "QUITATE DEL FRENTE",
                                                    0xFFEC4899,
                                                    "Abre los brazos y jala a los que estén frente a él para abrazarlos y bajarles vida.",
                                                    "Corre hacia un lado suyo cuando abra los brazos para que no te agarre.",
                                                    "Si quedas detrás de él mientras abraza el aire puedes darle golpes.",
                                                    AttackAnimationKind.AMLO_ABRAZOS_PULL
                                            ),
                                            new AttackGuidePage(
                                                    "Becas Benito Juárez",
                                                    "Tarjetas que te frenan",
                                                    "TRAS COLUMNA",
                                                    0xFF9E1620,
                                                    "Avienta tarjetas hacia ti y al final hacia todos lados que no te dejan caminar.",
                                                    "Cúbrete detrás de una columna del patio o muévete de lado sin parar.",
                                                    "Dispara flechas asomándote entre cada ronda de tarjetas.",
                                                    AttackAnimationKind.AMLO_BECAS_CARDS
                                            ),
                                            new AttackGuidePage(
                                                    "Despensa del DIF",
                                                    "Dos cajas gigantes",
                                                    "MUEVETE DE LADO",
                                                    0xFFF59E0B,
                                                    "Sube una caja gigante arriba de su cabeza y te avienta dos cajas seguidas.",
                                                    "Al ver la caja arriba suyo, corre hacia un costado y sal del círculo de caída.",
                                                    "Apenas aviente la segunda caja puedes acercarte a golpearlo.",
                                                    AttackAnimationKind.AMLO_DESPENSA_DROP
                                            )
                                    )
                            ),
                            new BossChapter(
                                    "claudia_sheinbaum",
                                    "Claudia Sheinbaum",
                                    "Jefa principal - Palacio",
                                    1250,
                                    () -> ModEntities.CLAUDIA_SHEINBAUM,
                                    "No pelees pegado a las paredes, salta sus ondas bajas y baja el escudo cuando gire cerca.",
                                    "Manzanas doradas, agua y espada para Granaderos",
                                    List.of(
                                            new AttackGuidePage(
                                                    "No voy a responder a eso",
                                                    "Rayo y golpe contra pared",
                                                    "LEJOS DE PARED",
                                                    0xFFD11F2A,
                                                    "Te apunta casi un segundo con una línea roja y dispara un rayo que te choca contra la pared.",
                                                    "Quítate de la línea roja rápido y nunca pelees pegado a una pared.",
                                                    "Después del rayo descansa tres segundos para que le pegues.",
                                                    AttackAnimationKind.CLAUDIA_SONIC_POINT
                                            ),
                                            new AttackGuidePage(
                                                    "Estamos hablando de fútbol",
                                                    "Balones y onda en el piso",
                                                    "SALTA LA ONDA",
                                                    0xFFD97706,
                                                    "Patea balones y golpea el piso con una carpeta gigante sacando ondas bajas.",
                                                    "Aléjate del golpe y salta por encima de la onda amarilla (salen dos en Fase 2).",
                                                    "Espera a saltar las ondas antes de acercarte con tu espada.",
                                                    AttackAnimationKind.CLAUDIA_CARPETA_SLAM
                                            ),
                                            new AttackGuidePage(
                                                    "Carpeta de Investigación",
                                                    "Te levanta y saca guardias",
                                                    "AGUA Y ESPADA",
                                                    0xFF9E1620,
                                                    "Abre su carpeta, te levanta y te azota contra el piso mientras llama guardias.",
                                                    "Pon Cubo de Agua antes de caer para no lastimarte con el golpe en el piso.",
                                                    "Vence a los Granaderos con espada porque las flechas no les hacen daño.",
                                                    AttackAnimationKind.CLAUDIA_VORTEX_LEVITATE
                                            ),
                                            new AttackGuidePage(
                                                    "Eeehh",
                                                    "Tarjetas que te frenan",
                                                    "CRUZA POR HUECOS",
                                                    0xFFE6AF35,
                                                    "Avienta tres rondas de tarjetas hacia adelante con espacios entre ellas.",
                                                    "Aléjate un poco para ver los huecos y pasa por en medio sin que te toquen.",
                                                    "Al terminar la tercera ronda queda quieta para darle varios golpes.",
                                                    AttackAnimationKind.CLAUDIA_CARD_FAN
                                            ),
                                            new AttackGuidePage(
                                                    "Six Seven",
                                                    "Chorros bajo tus pies",
                                                    "SAL DEL CIRCULO",
                                                    0xFFFACC15,
                                                    "Pinta círculos brillantes bajo tus pies de donde salen chorros altos hacia arriba.",
                                                    "Sal caminando del círculo brillante antes de que se cierre.",
                                                    "Puedes disparar flechas mientras te mueves fuera de los círculos.",
                                                    AttackAnimationKind.CLAUDIA_GROUND_SEALS
                                            ),
                                            new AttackGuidePage(
                                                    "Yo escondí a Debani",
                                                    "Aparece y rompe escudos",
                                                    "NO USES ESCUDO",
                                                    0xFF881337,
                                                    "Aparece de golpe a tu lado y da un giro rápido que apaga tu escudo.",
                                                    "Cuando aparezca junto a ti corre hacia atrás y NO pongas escudo.",
                                                    "Pégale apenas termine de dar la vuelta con su brillo rojo.",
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
                    false,
                    "Requisito: Derrotar a Claudia Sheinbaum",
                    List.of(
                            new BossChapter(
                                    "nina_fubolita",
                                    "La Niña Futbolista",
                                    "Mini jefa - Cancha exterior",
                                    450,
                                    () -> ModEntities.NINA_FUBOLITA,
                                    "Empieza pateando el balón de la cancha. Bloquea sus tiros con escudo y acércate en diagonal.",
                                    "Escudo, espada rápida y arco de apoyo",
                                    List.of(
                                            new AttackGuidePage(
                                                    "Pelotazos de Cancha",
                                                    "Balones con mucho empuje",
                                                    "ESCUDO O LADO",
                                                    0xFF28A854,
                                                    "Patea balones rápidos que rebotan y te empujan hacia atrás si te pegan.",
                                                    "Acércate en diagonal o tapa el pelotazo con tu escudo mirando al frente.",
                                                    "Pégale entre cada patada hasta vencerla para abrir La Cisterna.",
                                                    AttackAnimationKind.NINA_SOCCER_SHOTS
                                            )
                                    )
                            ),
                            new BossChapter(
                                    "dama_del_abismo",
                                    "Debani",
                                    "Jefa principal - Bajo el agua",
                                    1750,
                                    () -> ModEntities.DAMA_DEL_ABISMO,
                                    "Toda la pelea es bajo el agua. Nada hacia arriba y abajo para esquivar y cuida no quedarte sin aire.",
                                    "Agilidad Acuática III, Respiración y tridente",
                                    List.of(
                                            new AttackGuidePage(
                                                    "Remolino de la Cisterna",
                                                    "Te jala y luego explota",
                                                    "NADA AFUERA",
                                                    0xFF06B6D4,
                                                    "Hace un remolino de agua que te jala hacia ella por 4 segundos y al final explota.",
                                                    "Nada en diagonal hacia afuera del remolino antes de que explote.",
                                                    "Tírale el tridente o flechas desde lejos mientras gira en el centro.",
                                                    AttackAnimationKind.DEBANI_WHIRLPOOL
                                            ),
                                            new AttackGuidePage(
                                                    "Embestida Sumergida",
                                                    "Se lanza 2 o 3 veces",
                                                    "SUBE O BAJA",
                                                    0xFF38BDF8,
                                                    "Te apunta con una línea azul y se lanza rápido contra ti 2 o 3 veces seguidas.",
                                                    "Nada hacia arriba, hacia abajo o a un lado antes de cada arranque.",
                                                    "Después de la última carga descansa unos segundos para pegarle.",
                                                    AttackAnimationKind.DEBANI_HYDRO_DASH
                                            ),
                                            new AttackGuidePage(
                                                    "Ráfaga de Agua Negra",
                                                    "Bolas que quitan aire",
                                                    "NADA EN HUECOS",
                                                    0xFF8B5CF6,
                                                    "Dispara varias bolas de agua oscura que bajan vida y te quitan el aire rápido.",
                                                    "Sube o baja en el agua para pasar por los huecos entre las bolas.",
                                                    "Respira en las burbujas o usa poción si ves bajar tu barra de aire.",
                                                    AttackAnimationKind.DEBANI_WATER_BOLTS
                                            ),
                                            new AttackGuidePage(
                                                    "Desborde de la Cisterna",
                                                    "Chorros desde el fondo",
                                                    "NADA MAS ARRIBA",
                                                    0xFFF59E0B,
                                                    "Pone círculos con burbujas en el piso de donde salen chorros altos de agua.",
                                                    "Sal del círculo del piso o nada alto hacia la mitad del agua.",
                                                    "Mientras pone los círculos flota despacio para tirarle el tridente.",
                                                    AttackAnimationKind.DEBANI_GEYSER_ERUPTION
                                            ),
                                            new AttackGuidePage(
                                                    "Grito Bajo el Agua",
                                                    "Rayo al frente y anillo",
                                                    "CAMBIA ALTURA",
                                                    0xFF22D3EE,
                                                    "Carga luz en el pecho y dispara un rayo al frente y un anillo plano a su altura.",
                                                    "Sal de la línea del rayo y sube o baja en el agua para evitar el anillo.",
                                                    "Mientras carga luz en el pecho puedes dispararle desde un lado.",
                                                    AttackAnimationKind.DEBANI_SONAR_PULSE
                                            ),
                                            new AttackGuidePage(
                                                    "Aparición en lo Oscuro",
                                                    "Sale atrás y rompe escudos",
                                                    "NO USES ESCUDO",
                                                    0xFFE11D48,
                                                    "Desaparece un instante, sale detrás de ti y da un giro que rompe escudos.",
                                                    "Nada rápido hacia atrás apenas aparezca y NO levantes el escudo.",
                                                    "Pégale apenas acabe su giro completo.",
                                                    AttackAnimationKind.DEBANI_ABYSSAL_AMBUSH
                                            ),
                                            new AttackGuidePage(
                                                    "Apagón de Fase 2",
                                                    "Agua oscura y ayudantes",
                                                    "SIGUE LOS BRILLOS",
                                                    0xFF7E22CE,
                                                    "A mitad de vida oscurece el agua, llama ayudantes y sus ataques brillan morado.",
                                                    "No te quedes quieto y guíate por los brillos azules y morados.",
                                                    "Vence primero a las buscadoras hinchadas antes de seguir con Debani.",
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
                    false,
                    "Requisito: Derrotar a Debani",
                    List.of(
                            new BossChapter(
                                    "anti_lon_terry",
                                    "Anti Lon Terry",
                                    "Jefe final - 3 fases",
                                    3000,
                                    () -> ModEntities.ANTI_LON_TERRY,
                                    "Fases 1 y 2 son de cerca y lejos. En Fase 3 se hace gigante: quédate al centro y dispara a su cabeza.",
                                    "Set Astralita Crómica, arco, Alas y manzanas",
                                    List.of(
                                            new AttackGuidePage(
                                                    "Rondas de Copias Anti",
                                                    "Jefe inmune con copias",
                                                    "VENCE LAS COPIAS",
                                                    0xFF00F5FF,
                                                    "Se protege con escudo y llama copias Anti de los jefes pasados.",
                                                    "Separa a las copias por la arena para que no te peguen varias juntas.",
                                                    "Vence a todas las copias para apagar el escudo de Anti Lon Terry.",
                                                    AttackAnimationKind.ANTI_GLITCH_CLONES
                                            ),
                                            new AttackGuidePage(
                                                    "Golpe Parpadeo",
                                                    "Sale atrás y corta",
                                                    "MUEVETE RAPIDO",
                                                    0xFF06B6D4,
                                                    "Desaparece en chispas azules, aparece detrás de ti y da un corte rápido.",
                                                    "En cuanto desaparezca salta o corre a un costado sin quedarte quieto.",
                                                    "Tiene una pausa corta tras el corte para devolverle el golpe.",
                                                    AttackAnimationKind.ANTI_BLINK_STRIKE
                                            ),
                                            new AttackGuidePage(
                                                    "Ráfaga de Bolas Glitch",
                                                    "3, 5 o 9 bolas seguidas",
                                                    "MUÉVETE DE LADO",
                                                    0xFF38BDF8,
                                                    "Dispara filas de bolas brillantes que suben hasta 9 tiros en Fase 3.",
                                                    "Camina de lado a lado sin parar para pasar entre las bolas.",
                                                    "Dispara flechas a su cabeza entre cada ronda de tiros.",
                                                    AttackAnimationKind.ANTI_GLITCH_BARRAGE
                                            ),
                                            new AttackGuidePage(
                                                    "Remolino del Vacío",
                                                    "Te jala y tira 8 bolas",
                                                    "SAL DEL ANILLO",
                                                    0xFF8B5CF6,
                                                    "Te jala hacia él, da dos giros cortantes y saca 8 bolas por el suelo.",
                                                    "Corre fuera del anillo azul antes del segundo giro y salta las bolas.",
                                                    "Acércate a pegarle apenas salgan las 8 bolas finales.",
                                                    AttackAnimationKind.ANTI_VOID_VORTEX
                                            ),
                                            new AttackGuidePage(
                                                    "Copias con Rayo al Centro",
                                                    "3 moradas y 1 dorada real",
                                                    "PEGA AL DORADO",
                                                    0xFFFACC15,
                                                    "Pone 3 copias moradas falsas y 1 copia dorada real que disparan rayos al centro.",
                                                    "No te quedes en medio: corre directo hacia la copia de color dorado.",
                                                    "Al golpear rápido a la copia dorada cancelas los 4 rayos.",
                                                    AttackAnimationKind.ANTI_PHANTOM_AMBUSH
                                            ),
                                            new AttackGuidePage(
                                                    "Pisotón Fuerte",
                                                    "Onda baja en el piso",
                                                    "SALTA LA ONDA",
                                                    0xFFA855F7,
                                                    "Golpea el suelo en Fase 2 sacando una onda azul que avanza por todo el piso.",
                                                    "Salta justo cuando la onda azul vaya a pasar por tus pies.",
                                                    "Cae detrás de la onda y sigue pegándole a media distancia.",
                                                    AttackAnimationKind.ANTI_GIANT_SLAM
                                            ),
                                            new AttackGuidePage(
                                                    "Cuadros Peligrosos",
                                                    "Columnas bajo tus pies",
                                                    "SAL DEL CUADRO",
                                                    0xFFEC4899,
                                                    "Pinta cuadros brillantes en el piso bajo tus pies de donde salen columnas.",
                                                    "Sal caminando del cuadro brillante apenas aparezca en el suelo.",
                                                    "Puedes seguir disparando con arco mientras sales del cuadro.",
                                                    AttackAnimationKind.ANTI_ERROR_PILLARS
                                            ),
                                            new AttackGuidePage(
                                                    "Aplastamiento de 2 Manos",
                                                    "2 manos gigantes aplastan",
                                                    "SAL DE LA SOMBRA",
                                                    0xFFDC2626,
                                                    "Dos manos gigantes proyectan sombra cuadrada en el piso y aplastan fuerte.",
                                                    "Mira las dos sombras grandes en el piso y corre fuera de ambas.",
                                                    "En Fase 3 puedes disparar flechas a las manos mientras bajan.",
                                                    AttackAnimationKind.ANTI_COLOSSAL_CRUSH
                                            ),
                                            new AttackGuidePage(
                                                    "Agarre de Mano Gigante",
                                                    "Te atrapa 8 segundos",
                                                    "SALTA O ALIADO",
                                                    0xFF9D1EFF,
                                                    "Una mano gigante te atrapa en el aire 8 segundos y te aplasta si llega a cero.",
                                                    "Pulsa Espacio 28 veces rápido o pide a un amigo disparar a la mano.",
                                                    "Al soltarte bajas despacio para seguir peleando.",
                                                    AttackAnimationKind.ANTI_COLOSSAL_GRAB
                                            ),
                                            new AttackGuidePage(
                                                    "Rayo Pegado al Piso",
                                                    "Barre todo el suelo",
                                                    "SALTA EL RAYO",
                                                    0xFFF43F5E,
                                                    "Carga luz en un lado y barre toda la arena con un rayo pegado al suelo.",
                                                    "Salta por encima del rayo bajo cuando pase o vuela con Alas Scarty.",
                                                    "Antes y después de barrer puedes tirarle flechas a la cabeza.",
                                                    AttackAnimationKind.ANTI_CHROMATIC_LASER
                                            ),
                                            new AttackGuidePage(
                                                    "Lluvia de Meteoros",
                                                    "3 meteoros y 3 ondas",
                                                    "SAL Y SALTA",
                                                    0xFFF59E0B,
                                                    "Caen 3 meteoros seguidos del cielo y cada uno saca una onda gigante en el piso.",
                                                    "Sal del círculo rojo de caída y salta cada onda al pasar.",
                                                    "Dispara entre cada meteoro mientras sigues moviéndote.",
                                                    AttackAnimationKind.ANTI_METEOR_RINGS
                                            ),
                                            new AttackGuidePage(
                                                    "Ojo Peligroso",
                                                    "Te daña si lo miras",
                                                    "DATE LA VUELTA",
                                                    0xFFD11F2A,
                                                    "Sale un ojo rojo brillante por 2.5 segundos que daña a quien lo esté mirando.",
                                                    "Voltea la vista hacia atrás para darle totalmente la espalda antes que cierre.",
                                                    "Apenas suene el golpe vuelve a mirar y dispara sin miedo.",
                                                    AttackAnimationKind.ANTI_CORRUPT_GAZE
                                            ),
                                            new AttackGuidePage(
                                                    "Cuerda Azul entre Amigos",
                                                    "Explota si se alejan 7m",
                                                    "JUNTOS A 7M",
                                                    0xFF00F5FF,
                                                    "Une a dos jugadores con una línea azul por 8s; si se alejan más de 7 bloques explota.",
                                                    "Camina cerca de tu compañero o del punto brillante para que no se ponga roja.",
                                                    "Muévanse juntos hacia el mismo lado hasta que se apague.",
                                                    AttackAnimationKind.ANTI_DATA_TETHER
                                            ),
                                            new AttackGuidePage(
                                                    "Bomba al Anillo Dorado",
                                                    "Llévala al anillo dorado",
                                                    "VE AL ANILLO ORO",
                                                    0xFFEAB308,
                                                    "Te pone una bomba de tiempo 8.5s y aparece un anillo dorado en el piso.",
                                                    "Corre dentro del anillo dorado antes que acabe el tiempo; los demás aléjense.",
                                                    "Entrar al anillo dorado quita la bomba y le baja mucha vida al jefe.",
                                                    AttackAnimationKind.ANTI_DATA_VIRUS
                                            ),
                                            new AttackGuidePage(
                                                    "Fase 3 Coloso Gigante",
                                                    "Solo arco - Cabeza +30%",
                                                    "ARCO A CABEZA",
                                                    0xFFE6AF35,
                                                    "Se vuelve gigante en la orilla y pega muy fuerte si te acercas caminando.",
                                                    "Quédate lejos en el centro de la arena y nunca vayas pegado a las orillas.",
                                                    "Dispara con arco directo a su cabeza para hacer +30% de daño extra.",
                                                    AttackAnimationKind.ANTI_PHASE3_RANGED
                                            )
                                    )
                            )
                    )
            ),
            new StageChapter(
                    "EX",
                    "Glitcheo",
                    null,
                    true,
                    "Siempre disponible desde el día 1",
                    List.of(
                            new BossChapter(
                                    "glitcheo_overworld",
                                    "Glitcheo",
                                    "Extra - Onda cada 10 días",
                                    0,
                                    null,
                                    "Cada 10 días pasa una onda de glitcheo y sale uno de estos 5 ataques al azar. Solo paran al vencer a Anti Lon Terry.",
                                    "Arco para ayudar amigos, agua y espacio libre",
                                    List.of(
                                            new AttackGuidePage(
                                                    "Enlace de Datos",
                                                    "Explota si te alejas 7m",
                                                    "JUNTOS A 7M",
                                                    0xFF00F5FF,
                                                    "Te une con una cuerda azul a un amigo o a un punto brillante en el piso por 8 segundos.",
                                                    "Quédate a menos de 7 bloques del amigo o del punto brillante para que la cuerda no se ponga roja.",
                                                    "Si aguantan juntos los 8 segundos, la cuerda se apaga sola sin hacer daño.",
                                                    AttackAnimationKind.ANTI_DATA_TETHER
                                            ),
                                            new AttackGuidePage(
                                                    "Puño Colosal",
                                                    "Puño gigante desde arriba",
                                                    "SAL DEL CUADRO",
                                                    0xFFA855F7,
                                                    "Marca un cuadro morado en el piso donde estás y a los 2 segundos cae un puño gigante.",
                                                    "Corre fuera del cuadro marcado en el suelo apenas veas el aviso y escuches el sonido.",
                                                    "Cuando el puño golpea el suelo se va de inmediato y vuelves a estar seguro.",
                                                    AttackAnimationKind.GLITCH_FIST_SLAM
                                            ),
                                            new AttackGuidePage(
                                                    "Agarre de Mano",
                                                    "Te levanta 8 segundos",
                                                    "SALTA O ALIADO",
                                                    0xFF9D1EFF,
                                                    "Una mano gigante te atrapa en el aire durante 8 segundos y te aplasta si no te sueltas.",
                                                    "Pulsa Espacio 24 veces rápido para zafarte o pide a un amigo disparar flechas a la mano.",
                                                    "Al lograr soltarte bajas despacio con Caída Lenta para no lastimarte al caer.",
                                                    AttackAnimationKind.ANTI_COLOSSAL_GRAB
                                            ),
                                            new AttackGuidePage(
                                                    "Infección de Virus",
                                                    "Bomba de 8.5 segundos",
                                                    "VE AL ANILLO ORO",
                                                    0xFFEAB308,
                                                    "Te hace brillar con una bomba de tiempo y aparece un anillo dorado cerca en el piso.",
                                                    "Corre directo dentro del anillo dorado antes de que se acabe el tiempo; tus amigos deben alejarse.",
                                                    "Al pisar el anillo dorado el virus se limpia sin explotar y nadie recibe daño.",
                                                    AttackAnimationKind.GLITCH_DATA_VIRUS
                                            ),
                                            new AttackGuidePage(
                                                    "Rayo Láser del Cielo",
                                                    "Rayo vertical con fuego",
                                                    "SAL DEL CIRCULO",
                                                    0xFF38BDF8,
                                                    "Te sigue un segundo, fija un círculo brillante en el piso y cae un rayo gigante desde el cielo.",
                                                    "No te quedes quieto y corre fuera del círculo en cuanto deje de seguirte.",
                                                    "El rayo quema poco más de un segundo, espera a que desaparezca antes de pasar por ahí.",
                                                    AttackAnimationKind.GLITCH_SKY_LASER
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
        if (chapter.alwaysUnlocked()) {
            return true;
        }
        if (chapter.stage() == null) {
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

    public static int getStoryChapterCount() {
        int count = 0;
        for (StageChapter chapter : CHAPTERS) {
            if (!chapter.alwaysUnlocked()) {
                count++;
            }
        }
        return count;
    }

    public static int getUnlockedStoryChapterCount() {
        int count = 0;
        for (StageChapter chapter : CHAPTERS) {
            if (!chapter.alwaysUnlocked() && isChapterUnlocked(chapter)) {
                count++;
            }
        }
        return count;
    }

    public static int findDefaultChapterIndex() {
        int lastStoryUnlocked = -1;
        int firstExtraUnlocked = -1;
        for (int i = 0; i < CHAPTERS.size(); i++) {
            StageChapter ch = CHAPTERS.get(i);
            if (!isChapterUnlocked(ch)) {
                continue;
            }
            if (ch.alwaysUnlocked()) {
                if (firstExtraUnlocked < 0) {
                    firstExtraUnlocked = i;
                }
                continue;
            }
            if (ch.stage() != null && !ClientDungeonProgression.isCompleted(ch.stage())) {
                return i;
            }
            lastStoryUnlocked = i;
        }
        return lastStoryUnlocked >= 0 ? lastStoryUnlocked : firstExtraUnlocked;
    }
}
