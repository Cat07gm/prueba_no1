package pruebano1.modid.client.encyclopedia;

import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.component.type.ConsumableComponent;
import net.minecraft.component.type.DeathProtectionComponent;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.DefaultAttributeRegistry;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.consume.ApplyEffectsConsumeEffect;
import net.minecraft.item.consume.ConsumeEffect;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.DropInfo;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.EffectInfo;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.EntityPreviewConfig;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.ObtainingMethod;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.SlotRef;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.StatInfo;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.StructureFeatureInfo;
import pruebano1.modid.client.encyclopedia.EncyclopediaEntry.StructureStepInfo;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class EncyclopediaRegistry {

    private static volatile List<EncyclopediaEntry> entries;
    private static volatile Map<String, EncyclopediaEntry> byId;
    private static volatile Map<net.minecraft.item.Item, EncyclopediaEntry> byItem;

    private EncyclopediaRegistry() {
    }

    public static List<EncyclopediaEntry> getEntries() {
        List<EncyclopediaEntry> cached = entries;
        if (cached != null) {
            return cached;
        }
        ensureInitialized();
        return entries;
    }

    @Nullable
    public static EncyclopediaEntry getById(@Nullable String id) {
        if (id == null) {
            return null;
        }
        Map<String, EncyclopediaEntry> map = byId;
        if (map != null) {
            return map.get(id);
        }
        ensureInitialized();
        return byId.get(id);
    }

    @Nullable
    public static EncyclopediaEntry getByItem(@Nullable net.minecraft.item.Item item) {
        if (item == null || item == Items.AIR) {
            return null;
        }
        Map<net.minecraft.item.Item, EncyclopediaEntry> map = byItem;
        if (map != null) {
            return map.get(item);
        }
        ensureInitialized();
        return byItem.get(item);
    }

    public static List<EncyclopediaEntry> filter(EncyclopediaCategory category, String rawQuery) {
        String query = EncyclopediaEntry.normalizeForSearch(rawQuery);
        List<EncyclopediaEntry> result = new ArrayList<>();
        for (EncyclopediaEntry entry : getEntries()) {
            boolean locked = entry.isHiddenUntilDiscovered() && !ClientDungeonProgression.isEntryUnlocked(entry);
            if (locked) {
                boolean showInExploration = category == EncyclopediaCategory.EXPLORATION
                        && entry.getCategory() == EncyclopediaCategory.EXPLORATION
                        && query.isEmpty();
                boolean showInStructures = category == EncyclopediaCategory.STRUCTURES
                        && entry.belongsTo(EncyclopediaCategory.STRUCTURES)
                        && query.isEmpty();
                if (!showInExploration && !showInStructures) {
                    continue;
                }
            }
            if (entry.belongsTo(category) && (locked || entry.matchesQuery(query))) {
                result.add(entry);
            }
        }
        return result;
    }

    private static synchronized void ensureInitialized() {
        if (entries != null) {
            return;
        }
        List<EncyclopediaEntry> list = new ArrayList<>();
        registerResources(list);
        registerTools(list);
        registerArmor(list);
        registerAccessories(list);
        registerTotems(list);
        registerBlocks(list);
        registerEntities(list);
        registerFood(list);
        registerMisc(list);
        registerStructures(list);
        ProgressionEncyclopediaEntries.registerAll(list);
        StoryEncyclopediaEntries.registerAll(list);
        AntiEchoEncyclopediaEntries.registerAll(list);
        ExplorationEncyclopediaEntries.registerAll(list);

        // Ordena todas las entradas por etapa de progresión
        list.sort((a, b) -> Integer.compare(stageSortRank(a.getStage()), stageSortRank(b.getStage())));

        Map<String, EncyclopediaEntry> map = new LinkedHashMap<>();
        Map<net.minecraft.item.Item, EncyclopediaEntry> itemMap = new LinkedHashMap<>();
        for (EncyclopediaEntry entry : list) {
            map.put(entry.getId(), entry);
            if (!entry.isEntityEntry()
                    && !entry.isDynamicIcon()
                    && entry.getCategory() != EncyclopediaCategory.STRUCTURES
                    && !entry.belongsTo(EncyclopediaCategory.STRUCTURES)) {
                ItemStack icon = entry.getIcon();
                if (!icon.isEmpty() && icon.getItem() != Items.AIR) {
                    itemMap.putIfAbsent(icon.getItem(), entry);
                }
            }
        }
        byId = Collections.unmodifiableMap(map);
        byItem = Collections.unmodifiableMap(itemMap);
        entries = Collections.unmodifiableList(list);
        ClientDungeonProgression.invalidateCodexCache();
    }

    private static int stageSortRank(@Nullable DungeonStage stage) {
        return stage == null ? 0 : stage.ordinal() + 1;
    }

    private static void registerResources(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("raw_scarlet", "Escarlata en Bruto")
                .type("Mineral sin refinar")
                .category(EncyclopediaCategory.RESOURCES)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.RAW_SCARLET)
                .description("Trozo carmesí obtenido al picar Mena de Escarlata bajo tierra. Fúndelo en un Horno o Alto Horno para conseguir Lingotes de Escarlata.")
                .mystery(
                        "Mineral rojizo recién extraído de las cuevas que debe fundirse antes de forjar herramientas.",
                        "Pica Mena de Escarlata bajo tierra con pico de diamante o examínalo con la Lupa."
                )
                .stats(
                        new StatInfo("Uso principal", "Fundir en Lingote de Escarlata", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Bonificación", "Compatible con Fortuna", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Minería subterránea",
                        SlotRef.link(ModBlocks.SCARLET_ORE, "scarlet_ore"),
                        "Cae al minar Mena de Escarlata o Mena de Escarlata de Pizarra sin Toque de Seda."
                ))
                .related("scarlet_ingot", "Ver Lingote de Escarlata")
                .keywords("raw scarlet escarlata en bruto mena mineral fundir")
                .build());

        list.add(EncyclopediaEntry.builder("scarlet_ingot", "Lingote de Escarlata")
                .type("Lingote principal")
                .category(EncyclopediaCategory.RESOURCES)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.SCARLET_INGOT)
                .description("Lingote base del mod. Con esto se arman las armas, herramientas, armadura y brazaletes para lanzarse rumbo a Isla Penstein.")
                .mystery(
                        "Aleación carmesí necesaria para equiparse antes de cruzar hacia Isla Penstein.",
                        "Habla con Pibble en la azotea del Lobby o revisa un Lingote de Escarlata con la Lupa."
                )
                .stats(
                        new StatInfo("Calidad", "Superior al Diamante", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Usos principales", "Armas, armadura y accesorios")
                )
                .obtaining(
                        ObtainingMethod.smelting(
                                "Horno",
                                SlotRef.link(ModItem.RAW_SCARLET, "raw_scarlet"),
                                SlotRef.of(ModItem.SCARLET_INGOT),
                                "Funde Escarlata en Bruto para obtener lingotes."
                        ),
                        ObtainingMethod.blasting(
                                "Alto Horno más rápido",
                                SlotRef.link(ModItem.RAW_SCARLET, "raw_scarlet"),
                                SlotRef.of(ModItem.SCARLET_INGOT),
                                "También funciona directamente con las menas recogidas con Toque de Seda."
                        ),
                        ObtainingMethod.shapeless(
                                "Mesa de Crafteo",
                                List.of(SlotRef.link(ModBlocks.SCARLET_BLOCK, "scarlet_block")),
                                SlotRef.of(ModItem.SCARLET_INGOT, 9),
                                "Recupera nueve lingotes al deshacer un Bloque de Escarlata."
                        )
                )
                .keywords("scarlet ingot mineral lingote metal fundir")
                .build());

        list.add(EncyclopediaEntry.builder("scarlet_ore", "Mena de Escarlata")
                .type("Mineral subterráneo")
                .category(EncyclopediaCategory.RESOURCES, EncyclopediaCategory.BLOCKS)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModBlocks.SCARLET_ORE)
                .description("Veta rojiza oculta bajo tierra. Al picarla suelta Escarlata en Bruto escalada con Fortuna, o el bloque completo si usas Toque de Seda.")
                .mystery(
                        "Veta subterránea rojiza oculta en galerías de piedra media.",
                        "Desbloquea la primera etapa hablando con Pibble o apunta tu Lupa al bloque en una cueva."
                )
                .stats(
                        new StatInfo("Altura recomendada", "Nivel 0 a 16", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Herramienta mínima", "Pico de Diamante")
                )
                .drops(
                        DropInfo.link(ModItem.RAW_SCARLET, "Escarlata en Bruto", "Suelta unidades extra con Fortuna", "raw_scarlet")
                )
                .obtaining(ObtainingMethod.info(
                        "Minería",
                        SlotRef.of(Items.DIAMOND_PICKAXE),
                        "Búscalo en cuevas y minas entre las capas 0 y 16. Necesitas al menos un Pico de Diamante."
                ))
                .keywords("ore mena piedra mineral picar raw scarlet")
                .build());

        list.add(EncyclopediaEntry.builder("deepslate_scarlet_ore", "Mena de Escarlata de Pizarra")
                .type("Mineral profundo")
                .category(EncyclopediaCategory.RESOURCES, EncyclopediaCategory.BLOCKS)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModBlocks.DEEPSLATE_SCARLET_ORE)
                .description("Variante profunda de la Mena de Escarlata. Es más dura de picar, aparece con mayor frecuencia en pizarra baja y suelta Escarlata en Bruto.")
                .mystery(
                        "Veta de escarlata comprimida entre capas profundas de pizarra.",
                        "Recibe la misión de Isla Penstein o examina este mineral bajo tierra usando la Lupa."
                )
                .stats(
                        new StatInfo("Altura recomendada", "Nivel menos 64 a menos 1", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Herramienta mínima", "Pico de Diamante")
                )
                .drops(
                        DropInfo.link(ModItem.RAW_SCARLET, "Escarlata en Bruto", "Suelta unidades extra con Fortuna", "raw_scarlet")
                )
                .obtaining(ObtainingMethod.info(
                        "Minería profunda",
                        SlotRef.of(Items.DIAMOND_PICKAXE),
                        "Encuéntralo en profundidades de pizarra entre menos 64 y menos 1. Requiere Pico de Diamante o superior."
                ))
                .keywords("deepslate ore mena pizarra profunda raw scarlet")
                .build());

        list.add(EncyclopediaEntry.builder("heat_diamond", "Diamante de calor")
                .type("Gema Térmica / Material")
                .category(EncyclopediaCategory.RESOURCES)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.HEAT_DIAMOND)
                .description("Diamante sobrecalentado forjado rodeando un Diamante con 4 FireBalls. Sirve para mejorar el equipo de Escarlata hacia Escarlata Jotwils en la Mesa de Herrería y hacer frente al frío mortal de José Torres.")
                .mystery(
                        "Cristal ígneo necesario para forjar el equipo térmico de la segunda etapa.",
                        "Derrota a Jefri Penstein para desbloquear Etapa II o analízalo con la Lupa."
                )
                .stats(
                        new StatInfo("Calor", "Ignífugo y emisivo", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Uso", "Mesa de Herrería y Reparación")
                )
                .obtaining(ObtainingMethod.shapeless(
                        "Mesa de Crafteo",
                        List.of(
                                SlotRef.of(Items.DIAMOND),
                                SlotRef.link(ModItem.FIRE_BALL, "fire_ball"),
                                SlotRef.link(ModItem.FIRE_BALL, "fire_ball"),
                                SlotRef.link(ModItem.FIRE_BALL, "fire_ball"),
                                SlotRef.link(ModItem.FIRE_BALL, "fire_ball")
                        ),
                        SlotRef.of(ModItem.HEAT_DIAMOND),
                        "Combina 1 Diamante con 4 FireBalls en cualquier orden."
                ))
                .related("jotwils_upgrade_smithing_template", "Ver Plantilla Jotwils")
                .keywords("diamante calor heat diamond fuego escarlata jotwils")
                .build());

        list.add(EncyclopediaEntry.builder("refined_scarlet_ingot", "Lingote de Escarlata Refinada")
                .type("Aleación / Lingote Superior")
                .category(EncyclopediaCategory.RESOURCES)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.REFINED_SCARLET_INGOT)
                .description("Aleación ignífuga nacida de fundir Lingotes de Escarlata con Lingote de Netherita. Supera tanto a la Escarlata como a la Netherita y sirve para mejorar todo tu equipo en la Mesa de Herrería.")
                .mystery(
                        "Aleación carmesí-oscura necesaria para dar el salto de poder tras vencer a José Torres.",
                        "Derrota a José Torres para desbloquear la Etapa III o analiza el lingote con la Lupa."
                )
                .stats(
                        new StatInfo("Calidad", "Superior a Netherita", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Resistencia", "Ignífugo (no arde en lava)", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Uso", "Mesa de Herrería y Reparación")
                )
                .obtaining(
                        ObtainingMethod.shapeless(
                                "Fusión en Mesa de Crafteo",
                                List.of(
                                        SlotRef.of(Items.NETHERITE_INGOT),
                                        SlotRef.link(ModItem.SCARLET_INGOT, "scarlet_ingot"),
                                        SlotRef.link(ModItem.SCARLET_INGOT, "scarlet_ingot"),
                                        SlotRef.link(ModItem.SCARLET_INGOT, "scarlet_ingot"),
                                        SlotRef.link(ModItem.SCARLET_INGOT, "scarlet_ingot")
                                ),
                                SlotRef.of(ModItem.REFINED_SCARLET_INGOT),
                                "Combina 1 Lingote de Netherita con 4 Lingotes de Escarlata en cualquier orden."
                        ),
                        ObtainingMethod.shapeless(
                                "Descompactar Bloque",
                                List.of(SlotRef.link(ModBlocks.REFINED_SCARLET_BLOCK, "refined_scarlet_block")),
                                SlotRef.of(ModItem.REFINED_SCARLET_INGOT, 9),
                                "Recupera 9 lingotes al deshacer un Bloque de Escarlata Refinada."
                        )
                )
                .related("refined_scarlet_upgrade_smithing_template", "Ver Plantilla de Herrería")
                .keywords("escarlata refinada refined scarlet ingot lingote netherita aleacion fusion")
                .build());
    }

    private static void registerTools(List<EncyclopediaEntry> list) {
        SlotRef ingot = SlotRef.link(ModItem.SCARLET_INGOT, "scarlet_ingot");
        SlotRef handle = SlotRef.of(Blocks.COBBLED_DEEPSLATE);

        list.add(EncyclopediaEntry.builder("lupa", "Lupa")
                .type("Herramienta de Investigación")
                .category(EncyclopediaCategory.TOOLS, EncyclopediaCategory.MISC)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.LUPA)
                .description("Instrumento de campo de Los MoMos. Mantén presionado el clic derecho apuntando hacia cualquier bloque, entidad o estructura del mod (o sosteniendo un objeto en la mano secundaria) para registrarlo al instante en tu propia Enciclopedia, sin importar en qué etapa te encuentres.")
                .stats(
                        new StatInfo("Uso", "Mantener clic derecho", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Alcance", "8 bloques", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Registro", "Individual por jugador", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Análisis Anticipado", "Revela entradas ocultas de etapas futuras en cuanto completas la inspección.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Escaneo en Mano Secundaria", "Si no apuntas a un bloque o entidad del mod, analiza el ítem de tu otra mano.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid(" G ", "GPG", " S ",
                                'G', SlotRef.of(Items.GOLD_INGOT),
                                'P', SlotRef.of(Items.GLASS_PANE),
                                'S', SlotRef.of(Items.STICK)),
                        SlotRef.of(ModItem.LUPA),
                        "Fabricable desde el comienzo para investigar elementos antes de su etapa oficial."
                ))
                .keywords("lupa investigar analizar descubrir enciclopedia herramienta")
                .build());

        list.add(EncyclopediaEntry.builder("scarlet_sword", "Espada de Escarlata")
                .type("Arma / Espada")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.SCARLET_SWORD)
                .description("Espada de escarlata con empuñadura reforzada de pizarra profunda. Muy efectiva contra los enemigos y jefes de Isla Penstein.")
                .mystery(
                        "Arma principal de la primera etapa con empuñadura de pizarra oscura.",
                        "Pide la misión de Etapa I a Pibble o inspecciona la espada con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.SCARLET_SWORD, List.of(
                        new StatInfo("Reparación", "Lingote de Escarlata")
                )))
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("#  ", "#  ", "x  ", '#', ingot, 'x', handle),
                        SlotRef.of(ModItem.SCARLET_SWORD),
                        "Usa Pizarra profunda labrada para el mango."
                ))
                .keywords("sword espada arma combate")
                .build());

        list.add(EncyclopediaEntry.builder("scarlet_pickaxe", "Pico de Escarlata")
                .type("Herramienta / Pico")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.SCARLET_PICKAXE)
                .description("Pico rápido y resistente capaz de minar obsidiana y cualquier mineral. Ideal para recibir buenos encantamientos.")
                .mystery(
                        "Herramienta minera de gama alta ligada a los recursos de la primera etapa.",
                        "Recibe las órdenes iniciales de Pibble o analízala con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.SCARLET_PICKAXE, List.of(
                        new StatInfo("Reparación", "Lingote de Escarlata")
                )))
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("###", " x ", " x ", '#', ingot, 'x', handle),
                        SlotRef.of(ModItem.SCARLET_PICKAXE),
                        "Mango hecho con Pizarra profunda labrada."
                ))
                .keywords("pickaxe pico minar")
                .build());

        list.add(EncyclopediaEntry.builder("scarlet_axe", "Hacha de Escarlata")
                .type("Herramienta / Hacha")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.SCARLET_AXE)
                .description("Hacha pesada de gran filo q asesta golpes muy potentes en combate.")
                .mystery(
                        "Hacha de escarlata reservada para cortar paso en la primera etapa.",
                        "Inicia la misión con Pibble o escanéala en tu otra mano con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.SCARLET_AXE, List.of(
                        new StatInfo("Reparación", "Lingote de Escarlata")
                )))
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("## ", "#x ", " x ", '#', ingot, 'x', handle),
                        SlotRef.of(ModItem.SCARLET_AXE),
                        "Mango hecho con Pizarra profunda labrada."
                ))
                .keywords("axe hacha madera combate")
                .build());

        list.add(EncyclopediaEntry.builder("scarlet_shovel", "Pala de Escarlata")
                .type("Herramienta / Pala")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.SCARLET_SHOVEL)
                .description("Pala ligera y duradera de gran velocidad.")
                .mystery(
                        "Herramienta de excavación rápida perteneciente al conjunto Escarlata.",
                        "Desbloquea Etapa I o usa la Lupa para descubrir su receta antes."
                )
                .statsSupplier(() -> buildGearStats(ModItem.SCARLET_SHOVEL, List.of(
                        new StatInfo("Reparación", "Lingote de Escarlata")
                )))
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid(" # ", " x ", " x ", '#', ingot, 'x', handle),
                        SlotRef.of(ModItem.SCARLET_SHOVEL),
                        "Mango hecho con Pizarra profunda labrada."
                ))
                .keywords("shovel pala excavar")
                .build());

        list.add(EncyclopediaEntry.builder("scarlet_hoe", "Azada de Escarlata")
                .type("Herramienta / Azada")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.SCARLET_HOE)
                .description("Azada muy resistente.")
                .mystery(
                        "Pieza agrícola del set Escarlata.",
                        "Se abre junto con Etapa I al hablar con Pibble o al analizarla con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.SCARLET_HOE, List.of(
                        new StatInfo("Reparación", "Lingote de Escarlata")
                )))
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("## ", " x ", " x ", '#', ingot, 'x', handle),
                        SlotRef.of(ModItem.SCARLET_HOE),
                        "Mango hecho con Pizarra profunda labrada."
                ))
                .keywords("hoe azada cultivo")
                .build());

        SlotRef jotwilsTemplateRef = SlotRef.link(ModItem.JOTWILS_UPGRADE_SMITHING_TEMPLATE, "jotwils_upgrade_smithing_template");
        SlotRef heatDiamondRef = SlotRef.link(ModItem.HEAT_DIAMOND, "heat_diamond");

        list.add(EncyclopediaEntry.builder("jotwils_scarlet_sword", "Espada de escarlata Jotwils")
                .type("Arma / Espada Térmica")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.JOTWILS_SCARLET_SWORD)
                .description("Espada de Escarlata infundida con Calor extremo y núcleo incandescente. Conserva la durabilidad de la Escarlata normal, pero inflige un +10% de daño adicional contra José Torres, Jhoseph towers y los mobs de su etapa.")
                .mystery(
                        "Hoja ardiente forjada específicamente para derretir la defensa de José Torres.",
                        "Desbloquea Etapa II venciendo a Jefri Penstein o analízala con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.JOTWILS_SCARLET_SWORD, List.of(
                        new StatInfo("Daño vs Etapa II", "+10% contra José Torres y mobs", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Reparación", "Diamante de calor / Escarlata")
                )))
                .effects(
                        new EffectInfo("Filo Incandescente", "Aumenta un +10% el daño contra José Torres, Jhoseph towers y los mobs de su etapa.", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        jotwilsTemplateRef,
                        SlotRef.link(ModItem.SCARLET_SWORD, "scarlet_sword"),
                        heatDiamondRef,
                        SlotRef.of(ModItem.JOTWILS_SCARLET_SWORD),
                        "Conserva los encantamientos de tu Espada de Escarlata."
                ))
                .keywords("espada escarlata jotwils calor jose torres counter +10%")
                .build());

        list.add(EncyclopediaEntry.builder("jotwils_scarlet_pickaxe", "Pico de escarlata Jotwils")
                .type("Herramienta / Pico Térmico")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.JOTWILS_SCARLET_PICKAXE)
                .description("Pico de Escarlata Jotwils con punta incandescente e ignífuga. Mantiene la misma durabilidad y velocidad que el Pico de Escarlata normal.")
                .mystery(
                        "Herramienta minera de calor para abrir paso por la segunda etapa.",
                        "Supera Isla Penstein o examínalo con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.JOTWILS_SCARLET_PICKAXE, List.of(
                        new StatInfo("Reparación", "Diamante de calor / Escarlata")
                )))
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        jotwilsTemplateRef,
                        SlotRef.link(ModItem.SCARLET_PICKAXE, "scarlet_pickaxe"),
                        heatDiamondRef,
                        SlotRef.of(ModItem.JOTWILS_SCARLET_PICKAXE),
                        "Mejora directa desde el Pico de Escarlata."
                ))
                .keywords("pico escarlata jotwils calor minar")
                .build());

        list.add(EncyclopediaEntry.builder("jotwils_scarlet_axe", "Hacha de escarlata Jotwils")
                .type("Herramienta / Hacha Térmica")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.JOTWILS_SCARLET_AXE)
                .description("Hacha de Escarlata Jotwils con filo térmico brillante e ignífugo. Misma resistencia base que el Hacha de Escarlata.")
                .mystery(
                        "Hacha forjada con Diamante de calor para el combate térmico.",
                        "Supera Etapa I o analízala con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.JOTWILS_SCARLET_AXE, List.of(
                        new StatInfo("Reparación", "Diamante de calor / Escarlata")
                )))
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        jotwilsTemplateRef,
                        SlotRef.link(ModItem.SCARLET_AXE, "scarlet_axe"),
                        heatDiamondRef,
                        SlotRef.of(ModItem.JOTWILS_SCARLET_AXE),
                        "Mejora directa desde el Hacha de Escarlata."
                ))
                .keywords("hacha escarlata jotwils calor combate")
                .build());

        list.add(EncyclopediaEntry.builder("jotwils_scarlet_shovel", "Pala de escarlata Jotwils")
                .type("Herramienta / Pala Térmica")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.JOTWILS_SCARLET_SHOVEL)
                .description("Pala de Escarlata Jotwils ignífuga y luminiscente, pensada para despejar nieve y hielo sin perder durabilidad.")
                .mystery(
                        "Herramienta térmica ligada a la Casa de José Torres.",
                        "Desbloquea Etapa II o usa la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.JOTWILS_SCARLET_SHOVEL, List.of(
                        new StatInfo("Reparación", "Diamante de calor / Escarlata")
                )))
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        jotwilsTemplateRef,
                        SlotRef.link(ModItem.SCARLET_SHOVEL, "scarlet_shovel"),
                        heatDiamondRef,
                        SlotRef.of(ModItem.JOTWILS_SCARLET_SHOVEL),
                        "Mejora directa desde la Pala de Escarlata."
                ))
                .keywords("pala escarlata jotwils calor excavar")
                .build());

        list.add(EncyclopediaEntry.builder("jotwils_scarlet_hoe", "Azada de escarlata Jotwils")
                .type("Herramienta / Azada Térmica")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.JOTWILS_SCARLET_HOE)
                .description("Azada ignífuga de Escarlata Jotwils con detalles incandescentes.")
                .mystery(
                        "Pieza agrícola térmica del conjunto Jotwils.",
                        "Avanza a Etapa II o escanéala con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.JOTWILS_SCARLET_HOE, List.of(
                        new StatInfo("Reparación", "Diamante de calor / Escarlata")
                )))
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        jotwilsTemplateRef,
                        SlotRef.link(ModItem.SCARLET_HOE, "scarlet_hoe"),
                        heatDiamondRef,
                        SlotRef.of(ModItem.JOTWILS_SCARLET_HOE),
                        "Mejora directa desde la Azada de Escarlata."
                ))
                .keywords("azada escarlata jotwils calor cultivo")
                .build());

        SlotRef templateRef = SlotRef.link(ModItem.REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE, "refined_scarlet_upgrade_smithing_template");
        SlotRef refinedIngot = SlotRef.link(ModItem.REFINED_SCARLET_INGOT, "refined_scarlet_ingot");

        list.add(EncyclopediaEntry.builder("refined_scarlet_sword", "Espada de Escarlata Refinada")
                .type("Arma / Espada Refinada")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.REFINED_SCARLET_SWORD)
                .description("Hoja de Escarlata Refinada forjada con escoria de Netherita. Supera en daño, durabilidad y encantabilidad a la espada de Netherita, y no se destruye en la lava.")
                .mystery(
                        "Versión refinada de la Espada de Escarlata pensada para enfrentar La Casa Blanca.",
                        "Derrota a José Torres o escanéala en tu otra mano con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.REFINED_SCARLET_SWORD, List.of(
                        new StatInfo("Propiedad", "Ignífuga", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Reparación", "Lingote de Escarlata Refinada")
                )))
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        templateRef,
                        SlotRef.link(ModItem.SCARLET_SWORD, "scarlet_sword"),
                        refinedIngot,
                        SlotRef.of(ModItem.REFINED_SCARLET_SWORD),
                        "Conserva los encantamientos de tu Espada de Escarlata."
                ))
                .keywords("espada escarlata refinada refined sword arma netherita")
                .build());

        list.add(EncyclopediaEntry.builder("refined_scarlet_pickaxe", "Pico de Escarlata Refinada")
                .type("Herramienta / Pico Refinado")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.REFINED_SCARLET_PICKAXE)
                .description("Pico de aleación carmesí-netherita con velocidad de minería 10.5 y 2560 usos. Pica cualquier bloque de nivel Netherita más rápido y resiste el fuego.")
                .mystery(
                        "Pico superior al de Netherita forjado en Mesa de Herrería.",
                        "Desbloquea Etapa III al vencer a José Torres o examínalo con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.REFINED_SCARLET_PICKAXE, List.of(
                        new StatInfo("Velocidad", "10.5 (Netherita = 9.0)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Propiedad", "Ignífuga", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Reparación", "Lingote de Escarlata Refinada")
                )))
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        templateRef,
                        SlotRef.link(ModItem.SCARLET_PICKAXE, "scarlet_pickaxe"),
                        refinedIngot,
                        SlotRef.of(ModItem.REFINED_SCARLET_PICKAXE),
                        "Mejora directa desde el Pico de Escarlata."
                ))
                .keywords("pico escarlata refinada refined pickaxe minar")
                .build());

        list.add(EncyclopediaEntry.builder("refined_scarlet_axe", "Hacha de Escarlata Refinada")
                .type("Herramienta / Hacha Refinada")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.REFINED_SCARLET_AXE)
                .description("Hacha pesada de Escarlata Refinada con filos carmesí y lomo de Netherita. Devastadora para romper escudos y rematar enemigos blindados.")
                .mystery(
                        "Hacha de gama superior mejorada en Mesa de Herrería.",
                        "Completa Casa de José Torres o analízala usando la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.REFINED_SCARLET_AXE, List.of(
                        new StatInfo("Propiedad", "Ignífuga", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Reparación", "Lingote de Escarlata Refinada")
                )))
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        templateRef,
                        SlotRef.link(ModItem.SCARLET_AXE, "scarlet_axe"),
                        refinedIngot,
                        SlotRef.of(ModItem.REFINED_SCARLET_AXE),
                        "Mejora directa desde el Hacha de Escarlata."
                ))
                .keywords("hacha escarlata refinada refined axe combate")
                .build());

        list.add(EncyclopediaEntry.builder("refined_scarlet_shovel", "Pala de Escarlata Refinada")
                .type("Herramienta / Pala Refinada")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.REFINED_SCARLET_SHOVEL)
                .description("Pala blindada e ignífuga con velocidad extrema de excavación y 2560 usos de durabilidad.")
                .mystery(
                        "Herramienta de excavación de nivel Escarlata Refinada.",
                        "Supera Etapa II o escanéala con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.REFINED_SCARLET_SHOVEL, List.of(
                        new StatInfo("Propiedad", "Ignífuga", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Reparación", "Lingote de Escarlata Refinada")
                )))
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        templateRef,
                        SlotRef.link(ModItem.SCARLET_SHOVEL, "scarlet_shovel"),
                        refinedIngot,
                        SlotRef.of(ModItem.REFINED_SCARLET_SHOVEL),
                        "Mejora directa desde la Pala de Escarlata."
                ))
                .keywords("pala escarlata refinada refined shovel excavar")
                .build());

        list.add(EncyclopediaEntry.builder("refined_scarlet_hoe", "Azada de Escarlata Refinada")
                .type("Herramienta / Azada Refinada")
                .category(EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.REFINED_SCARLET_HOE)
                .description("Azada ignífuga de Escarlata Refinada con máxima resistencia y velocidad de cosecha.")
                .mystery(
                        "Pieza agrícola refinada con Netherita y Escarlata.",
                        "Desbloquea Etapa III o analízala con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.REFINED_SCARLET_HOE, List.of(
                        new StatInfo("Propiedad", "Ignífuga", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Reparación", "Lingote de Escarlata Refinada")
                )))
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        templateRef,
                        SlotRef.link(ModItem.SCARLET_HOE, "scarlet_hoe"),
                        refinedIngot,
                        SlotRef.of(ModItem.REFINED_SCARLET_HOE),
                        "Mejora directa desde la Azada de Escarlata."
                ))
                .keywords("azada escarlata refinada refined hoe cultivo")
                .build());
    }

    private static void registerArmor(List<EncyclopediaEntry> list) {
        SlotRef ingot = SlotRef.link(ModItem.SCARLET_INGOT, "scarlet_ingot");

        list.add(EncyclopediaEntry.builder("scarlet_helmet", "Casco de Escarlata")
                .type("Armadura / Cabeza")
                .category(EncyclopediaCategory.ARMOR)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.SCARLET_HELMET)
                .description("Casco de Escarlata que ofrece alta protección y admite encantamientos fuertes con facilidad.")
                .mystery(
                        "Protección craneal forjada para aguantar los primeros asaltos de la aventura.",
                        "Recibe el primer objetivo con Pibble o analiza el casco usando la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.SCARLET_HELMET, List.of(
                        new StatInfo("Reparación", "Lingote de Escarlata")
                )))
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("###", "# #", "   ", '#', ingot),
                        SlotRef.of(ModItem.SCARLET_HELMET),
                        "Parte del conjunto completo de Escarlata."
                ))
                .keywords("helmet casco armadura")
                .build());

        list.add(EncyclopediaEntry.builder("scarlet_chestplate", "Pechera de Escarlata")
                .type("Armadura / Torso")
                .category(EncyclopediaCategory.ARMOR)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.SCARLET_CHESTPLATE)
                .description("La pieza más god del conjunto Escarlata, pensada para resistir los golpes directos de Pi Didi y Jefri Penstein.")
                .mystery(
                        "Blindaje central del set Escarlata preparado para jefes cuerpo a cuerpo.",
                        "Pide la misión de Isla Penstein o examínala con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.SCARLET_CHESTPLATE, List.of(
                        new StatInfo("Reparación", "Lingote de Escarlata")
                )))
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("# #", "###", "###", '#', ingot),
                        SlotRef.of(ModItem.SCARLET_CHESTPLATE),
                        "Máxima defensa física para el torso."
                ))
                .keywords("chestplate pechera armadura")
                .build());

        list.add(EncyclopediaEntry.builder("scarlet_leggings", "Pantalones de Escarlata")
                .type("Armadura / Piernas")
                .category(EncyclopediaCategory.ARMOR)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.SCARLET_LEGGINGS)
                .description("Pantalones resistentes de Escarlata para largas batallas.")
                .mystery(
                        "Grebas carmesí diseñadas para acompañar a Los MoMos en Isla Penstein.",
                        "Activa la primera etapa con un NPC o usa la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.SCARLET_LEGGINGS, List.of(
                        new StatInfo("Reparación", "Lingote de Escarlata")
                )))
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("###", "# #", "# #", '#', ingot),
                        SlotRef.of(ModItem.SCARLET_LEGGINGS),
                        "Reparable en yunque con Lingote de Escarlata."
                ))
                .keywords("leggings pantalones grebas armadura")
                .build());

        list.add(EncyclopediaEntry.builder("scarlet_boots", "Botas de Escarlata")
                .type("Armadura / Pies")
                .category(EncyclopediaCategory.ARMOR)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.SCARLET_BOOTS)
                .description("Botas de Escarlata que completan la armadura ideal para explorar Isla Penstein.")
                .mystery(
                        "Calzado reforzado con escarlata para desembarcar en zonas hostiles.",
                        "Desbloquea Etapa I con Pibble o escanéalas mediante la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.SCARLET_BOOTS, List.of(
                        new StatInfo("Reparación", "Lingote de Escarlata")
                )))
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("   ", "# #", "# #", '#', ingot),
                        SlotRef.of(ModItem.SCARLET_BOOTS),
                        "Reparable en yunque con Lingote de Escarlata."
                ))
                .keywords("boots botas armadura")
                .build());

        list.add(EncyclopediaEntry.builder("scarty", "Scarty")
                .type("Armadura / Élitros Blindados · Etapa VI")
                .category(EncyclopediaCategory.ARMOR, EncyclopediaCategory.ACCESSORIES)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .icon(ModItem.SCARTY)
                .description("Élytras reforzados con Escarlata, diamante y membranas de fantasma. Te tiran paro para cruzar el puente y el parkour de Zona Anti sin perder armadura, fuerza extra ni aguante en caídas.")
                .mystery(
                        "Alas blindadas que juntan planeo y defensa pectoral en una sola pieza para la etapa final.",
                        "Se desbloquean al llegar a Etapa VI (Zona Anti) o pasándoles la Lupa encima."
                )
                .statsSupplier(() -> buildGearStats(ModItem.SCARTY, List.of(
                        new StatInfo("Daño por caída", "-75%", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Altura segura", "+4 bloques", EncyclopediaEntry.CYAN_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Vuelo en Planeo", "Funciona igual que unas Elytras usando cohetes.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Blindaje", "Otorga defensa extra en el pecho y +10% de fuerza de ataque.", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new EffectInfo("Aterrizaje", "Reduce drásticamente el daño al caer desde las alturas.", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("#D#", "#E#", "M M",
                                '#', ingot,
                                'D', SlotRef.of(Items.DIAMOND),
                                'E', SlotRef.of(Items.ELYTRA),
                                'M', SlotRef.of(Items.PHANTOM_MEMBRANE)),
                        SlotRef.of(ModItem.SCARTY),
                        "Combina tus Élytras con Escarlata, un diamante y membranas de fantasma."
                ))
                .keywords("scarty elytra elitros alas volar")
                .build());

        SlotRef jotwilsTemplateRef = SlotRef.link(ModItem.JOTWILS_UPGRADE_SMITHING_TEMPLATE, "jotwils_upgrade_smithing_template");
        SlotRef heatDiamondRef = SlotRef.link(ModItem.HEAT_DIAMOND, "heat_diamond");

        list.add(EncyclopediaEntry.builder("jotwils_scarlet_helmet", "Casco de escarlata Jotwils")
                .type("Armadura / Cabeza")
                .category(EncyclopediaCategory.ARMOR)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.JOTWILS_SCARLET_HELMET)
                .description("Casco de Escarlata con visor térmico brillante. Supera en protección y dureza a la Escarlata normal, y al completar las 4 piezas otorga inmunidad absoluta contra el frío y el congelamiento de José Torres.")
                .mystery(
                        "Yelmo incandescente diseñado como counter contra las tormentas de hielo de Etapa II.",
                        "Derrota a Jefri Penstein o analízalo con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.JOTWILS_SCARLET_HELMET, List.of(
                        new StatInfo("Dureza", "+3.0 (superior a Escarlata)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Resistencia empuje", "5% por pieza", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Reparación", "Diamante de calor / Escarlata")
                )))
                .effects(
                        new EffectInfo("Bonus 4/4: Escudo Térmico", "Inmunidad total al congelamiento, nieve polvo y aura glacial de José Torres / Jhoseph towers.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        jotwilsTemplateRef,
                        SlotRef.link(ModItem.SCARLET_HELMET, "scarlet_helmet"),
                        heatDiamondRef,
                        SlotRef.of(ModItem.JOTWILS_SCARLET_HELMET),
                        "Requiere la Plantilla Jotwils (drop de Jefri Penstein)."
                ))
                .keywords("casco helmet escarlata jotwils calor congelamiento counter")
                .build());

        list.add(EncyclopediaEntry.builder("jotwils_scarlet_chestplate", "Pechera de escarlata Jotwils")
                .type("Armadura / Torso")
                .category(EncyclopediaCategory.ARMOR)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.JOTWILS_SCARLET_CHESTPLATE)
                .description("Coraza de Escarlata con núcleo térmico ardiente en el pecho. Su calor interno anula por completo el congelamiento mortal cuando vistes el set completo.")
                .mystery(
                        "Coraza térmica con reactor brillante en el pecho para sobrevivir a Jhoseph towers.",
                        "Completa Isla Penstein o examínala con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.JOTWILS_SCARLET_CHESTPLATE, List.of(
                        new StatInfo("Dureza", "+3.0 (superior a Escarlata)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Resistencia empuje", "5% por pieza", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Reparación", "Diamante de calor / Escarlata")
                )))
                .effects(
                        new EffectInfo("Bonus 4/4: Escudo Térmico", "Inmunidad total al congelamiento, nieve polvo y aura glacial de José Torres / Jhoseph towers.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        jotwilsTemplateRef,
                        SlotRef.link(ModItem.SCARLET_CHESTPLATE, "scarlet_chestplate"),
                        heatDiamondRef,
                        SlotRef.of(ModItem.JOTWILS_SCARLET_CHESTPLATE),
                        "Conserva encantamientos previos de la Pechera de Escarlata."
                ))
                .keywords("pechera chestplate escarlata jotwils calor congelamiento counter")
                .build());

        list.add(EncyclopediaEntry.builder("jotwils_scarlet_leggings", "Grebas de escarlata Jotwils")
                .type("Armadura / Piernas")
                .category(EncyclopediaCategory.ARMOR)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.JOTWILS_SCARLET_LEGGINGS)
                .description("Grebas térmicas con hebilla y rodilleras incandescentes que protegen de la hipotermia extrema en La Casa de José Torres.")
                .mystery(
                        "Protección térmica para las piernas imprescindible antes de invocar a José Torres.",
                        "Desbloquea Etapa II o usa la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.JOTWILS_SCARLET_LEGGINGS, List.of(
                        new StatInfo("Dureza", "+3.0 (superior a Escarlata)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Resistencia empuje", "5% por pieza", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Reparación", "Diamante de calor / Escarlata")
                )))
                .effects(
                        new EffectInfo("Bonus 4/4: Escudo Térmico", "Inmunidad total al congelamiento, nieve polvo y aura glacial de José Torres / Jhoseph towers.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        jotwilsTemplateRef,
                        SlotRef.link(ModItem.SCARLET_LEGGINGS, "scarlet_leggings"),
                        heatDiamondRef,
                        SlotRef.of(ModItem.JOTWILS_SCARLET_LEGGINGS),
                        "Mejora directa desde los Pantalones de Escarlata."
                ))
                .keywords("grebas pantalones leggings escarlata jotwils calor congelamiento")
                .build());

        list.add(EncyclopediaEntry.builder("jotwils_scarlet_boots", "Botas de escarlata Jotwils")
                .type("Armadura / Pies")
                .category(EncyclopediaCategory.ARMOR)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.JOTWILS_SCARLET_BOOTS)
                .description("Botas de Escarlata con suelas incandescentes. Permiten caminar sobre nieve polvo y completan la inmunidad al congelamiento con las 4 piezas.")
                .mystery(
                        "Calzado térmico que evita congelarse al pisar el hielo generado por José Torres.",
                        "Derrota a Jefri Penstein o analízalas con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.JOTWILS_SCARLET_BOOTS, List.of(
                        new StatInfo("Dureza", "+3.0 (superior a Escarlata)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Resistencia empuje", "5% por pieza", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Reparación", "Diamante de calor / Escarlata")
                )))
                .effects(
                        new EffectInfo("Bonus 4/4: Escudo Térmico", "Inmunidad total al congelamiento, nieve polvo y aura glacial de José Torres / Jhoseph towers.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        jotwilsTemplateRef,
                        SlotRef.link(ModItem.SCARLET_BOOTS, "scarlet_boots"),
                        heatDiamondRef,
                        SlotRef.of(ModItem.JOTWILS_SCARLET_BOOTS),
                        "Mejora directa desde las Botas de Escarlata."
                ))
                .keywords("botas boots escarlata jotwils calor congelamiento")
                .build());

        SlotRef templateRef = SlotRef.link(ModItem.REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE, "refined_scarlet_upgrade_smithing_template");
        SlotRef refinedIngot = SlotRef.link(ModItem.REFINED_SCARLET_INGOT, "refined_scarlet_ingot");

        list.add(EncyclopediaEntry.builder("refined_scarlet_helmet", "Casco de Escarlata Refinada")
                .type("Armadura de cabeza")
                .category(EncyclopediaCategory.ARMOR)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.REFINED_SCARLET_HELMET)
                .description("Casco reforzado con incrustaciones de Netherita y cuernos asimétricos de Escarlata. Al vestir las cuatro piezas activa Fragmentos Cortantes e inmunidad al fuego.")
                .mystery(
                        "Yelmo con cuernos de fundición carmesí diseñado para resistir La Casa Blanca.",
                        "Derrota a José Torres para avanzar o analízalo con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.REFINED_SCARLET_HELMET, List.of(
                        new StatInfo("Dureza", "4.0 por pieza", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Resistencia empuje", "12 por ciento por pieza", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Reparación", "Lingote de Escarlata Refinada")
                )))
                .effects(
                        new EffectInfo("Conjunto completo, Fragmentos cortantes", "Los picos sobresalientes devuelven dos corazones de daño al atacante.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("Conjunto completo, Inmunidad ígnea", "Otorga Resistencia al Fuego e inmunidad total contra fuego y lava.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        templateRef,
                        SlotRef.link(ModItem.SCARLET_HELMET, "scarlet_helmet"),
                        refinedIngot,
                        SlotRef.of(ModItem.REFINED_SCARLET_HELMET),
                        "Requiere la plantilla que suelta José Torres."
                ))
                .keywords("casco helmet escarlata refinada refined armadura picos")
                .build());

        list.add(EncyclopediaEntry.builder("refined_scarlet_chestplate", "Pechera de Escarlata Refinada")
                .type("Armadura de pecho")
                .category(EncyclopediaCategory.ARMOR)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.REFINED_SCARLET_CHESTPLATE)
                .description("Coraza pesada con hombreras oscuras de Netherita y picos de Escarlata en espalda y torso. Sostiene doce puntos de defensa por sí sola y contribuye al total de treinta y cuatro puntos.")
                .mystery(
                        "Blindaje pectoral con espolones dorsales, púas en hombros y núcleo carmesí.",
                        "Completa Casa de José Torres o examínala con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.REFINED_SCARLET_CHESTPLATE, List.of(
                        new StatInfo("Dureza", "4.0 por pieza", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Resistencia empuje", "12 por ciento por pieza", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Reparación", "Lingote de Escarlata Refinada")
                )))
                .effects(
                        new EffectInfo("Conjunto completo, Fragmentos cortantes", "Los picos sobresalientes devuelven dos corazones de daño al atacante.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("Conjunto completo, Inmunidad ígnea", "Otorga Resistencia al Fuego e inmunidad total contra fuego y lava.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        templateRef,
                        SlotRef.link(ModItem.SCARLET_CHESTPLATE, "scarlet_chestplate"),
                        refinedIngot,
                        SlotRef.of(ModItem.REFINED_SCARLET_CHESTPLATE),
                        "Conserva encantamientos previos de la Pechera de Escarlata."
                ))
                .keywords("pechera chestplate escarlata refinada refined armadura picos")
                .build());

        list.add(EncyclopediaEntry.builder("refined_scarlet_leggings", "Grebas de Escarlata Refinada")
                .type("Armadura de piernas")
                .category(EncyclopediaCategory.ARMOR)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.REFINED_SCARLET_LEGGINGS)
                .description("Grebas blindadas con hebilla de escoria, rodilleras y picos en muslos y caderas. Aportan diez puntos de defensa y gran estabilidad contra explosiones y retroceso.")
                .mystery(
                        "Protección de piernas con fragmentos oscuros de Escarlata y Netherita.",
                        "Desbloquea La Casa Blanca tras vencer a José Torres o usa la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.REFINED_SCARLET_LEGGINGS, List.of(
                        new StatInfo("Dureza", "4.0 por pieza", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Resistencia empuje", "12 por ciento por pieza", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Reparación", "Lingote de Escarlata Refinada")
                )))
                .effects(
                        new EffectInfo("Conjunto completo, Fragmentos cortantes", "Los picos sobresalientes devuelven dos corazones de daño al atacante.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("Conjunto completo, Inmunidad ígnea", "Otorga Resistencia al Fuego e inmunidad total contra fuego y lava.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        templateRef,
                        SlotRef.link(ModItem.SCARLET_LEGGINGS, "scarlet_leggings"),
                        refinedIngot,
                        SlotRef.of(ModItem.REFINED_SCARLET_LEGGINGS),
                        "Mejora directa desde los Pantalones de Escarlata."
                ))
                .keywords("grebas pantalones leggings escarlata refinada refined armadura picos")
                .build());

        list.add(EncyclopediaEntry.builder("refined_scarlet_boots", "Botas de Escarlata Refinada")
                .type("Armadura de pies")
                .category(EncyclopediaCategory.ARMOR)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.REFINED_SCARLET_BOOTS)
                .description("Botas con espinilleras de Netherita y espuelas traseras sobresalientes. Aportan seis puntos de defensa para completar los treinta y cuatro puntos totales y activar los efectos del set.")
                .mystery(
                        "Calzado reforzado con espolones metálicos para asaltar La Casa Blanca.",
                        "Derrota a José Torres o analízalas con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.REFINED_SCARLET_BOOTS, List.of(
                        new StatInfo("Dureza", "4.0 por pieza", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Resistencia empuje", "12 por ciento por pieza", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Reparación", "Lingote de Escarlata Refinada")
                )))
                .effects(
                        new EffectInfo("Conjunto completo, Fragmentos cortantes", "Los picos sobresalientes devuelven dos corazones de daño al atacante.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("Conjunto completo, Inmunidad ígnea", "Otorga Resistencia al Fuego e inmunidad total contra fuego y lava.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        templateRef,
                        SlotRef.link(ModItem.SCARLET_BOOTS, "scarlet_boots"),
                        refinedIngot,
                        SlotRef.of(ModItem.REFINED_SCARLET_BOOTS),
                        "Mejora directa desde las Botas de Escarlata."
                ))
                .keywords("botas boots escarlata refinada refined armadura picos")
                .build());
    }

    private static void registerAccessories(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("scarlet_bracelet", "Brazalete de Escarlata")
                .type("Accesorio de Curación")
                .category(EncyclopediaCategory.ACCESSORIES)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.SCARLET_BRACELET)
                .description("Reliquia portátil que cura salud al instante cuando haces clic derecho. Comparte recarga de 25 segundos con todos los demás brazaletes.")
                .mystery(
                        "Amuleto de emergencia que recupera vida sin consumir comida ni pociones.",
                        "Habla con Pibble sobre el primer objetivo o analízalo con la Lupa."
                )
                .stats(
                        new StatInfo("Curación", "4 corazones", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Recarga", "25 seg (compartida)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Usos", "100 cargas")
                )
                .effects(
                        new EffectInfo("Curación Instantánea", "Clic derecho recupera 4 corazones al momento.", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("###", "# #", "#D#",
                                '#', SlotRef.link(ModItem.SCARLET_INGOT, "scarlet_ingot"),
                                'D', SlotRef.of(Items.DIAMOND)),
                        SlotRef.of(ModItem.SCARLET_BRACELET),
                        "También sirve como base para el Brazalete Dorado o el Brazalete Refinado."
                ))
                .related("refined_scarlet_bracelet", "Ver Brazalete Refinado")
                .keywords("bracelet brazalete curacion vida")
                .build());

        list.add(EncyclopediaEntry.builder("terry_backpack_white", "Mochila Terry Blanca")
                .type("Mochila de cinco espacios")
                .category(EncyclopediaCategory.ACCESSORIES)
                .stage(null)
                .icon(ModItem.TERRY_BACKPACK_WHITE)
                .description("Mochila ligera de viajero. Haz clic derecho teniéndola en la mano para abrir cinco ranuras extra de almacenamiento.")
                .mystery(
                        "Equipaje básico de viajero para llevar suministros en tus expediciones.",
                        "Se fabrica desde el inicio o escaneándola con la Lupa."
                )
                .stats(
                        new StatInfo("Capacidad", "Cinco espacios", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Uso", "Clic derecho en mano")
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("SLS", "LCL", "LWL",
                                'S', SlotRef.of(Items.STRING),
                                'L', SlotRef.of(Items.LEATHER),
                                'C', SlotRef.of(Items.CHEST),
                                'W', SlotRef.of(Items.WHITE_WOOL)),
                        SlotRef.of(ModItem.TERRY_BACKPACK_WHITE),
                        "Conserva sus objetos al moverla y al mejorarla a Mochila Azul Cian."
                ))
                .related("terry_backpack_cyan", "Ver Mochila Azul Cian")
                .keywords("mochila backpack terry blanca almacenamiento viaje")
                .build());

        list.add(EncyclopediaEntry.builder("terry_backpack_cyan", "Mochila Terry Azul Cian")
                .type("Mochila de nueve espacios")
                .category(EncyclopediaCategory.ACCESSORIES)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.TERRY_BACKPACK_CYAN)
                .description("Evolución de la Mochila Terry Blanca con nueve ranuras de carga en fila completa estilo cofre.")
                .mystery(
                        "Mochila intermedia mejorada con hierro a partir de la Mochila Terry Blanca.",
                        "Desbloquea Isla Penstein o analízala con la Lupa."
                )
                .stats(
                        new StatInfo("Capacidad", "Nueve espacios", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Uso", "Clic derecho en mano")
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("ILI", "LCL", "IWI",
                                'I', SlotRef.of(Items.IRON_INGOT),
                                'L', SlotRef.of(Items.LEATHER),
                                'C', SlotRef.link(ModItem.TERRY_BACKPACK_WHITE, "terry_backpack_white"),
                                'W', SlotRef.of(Items.CYAN_WOOL)),
                        SlotRef.of(ModItem.TERRY_BACKPACK_CYAN),
                        "Se fabrica mejorando la Mochila Terry Blanca y conserva todos los objetos que llevaba dentro."
                ))
                .related("terry_backpack_purple", "Ver Mochila Morada")
                .keywords("mochila backpack terry cian azul almacenamiento rara")
                .build());

        list.add(EncyclopediaEntry.builder("terry_backpack_purple", "Mochila Terry Morada")
                .type("Mochila de catorce espacios")
                .category(EncyclopediaCategory.ACCESSORIES)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.TERRY_BACKPACK_PURPLE)
                .description("Mochila de expedición amatista reforzada con Diamantes y evolucionada desde la Mochila Azul Cian. Ofrece catorce ranuras organizadas en dos filas.")
                .mystery(
                        "Equipaje de expedición forjado con diamantes y amatista.",
                        "Desbloquea Casa de José Torres o analízala con la Lupa."
                )
                .stats(
                        new StatInfo("Capacidad", "Catorce espacios", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Uso", "Clic derecho en mano")
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("DAD", "LCL", "DWD",
                                'D', SlotRef.of(Items.DIAMOND),
                                'A', SlotRef.of(Items.AMETHYST_SHARD),
                                'L', SlotRef.of(Items.LEATHER),
                                'C', SlotRef.link(ModItem.TERRY_BACKPACK_CYAN, "terry_backpack_cyan"),
                                'W', SlotRef.of(Items.PURPLE_WOOL)),
                        SlotRef.of(ModItem.TERRY_BACKPACK_PURPLE),
                        "Mejora tu Mochila Azul Cian conservando su contenido; ideal para dungeons."
                ))
                .related("terry_backpack_gold", "Ver Edición Lon Terry")
                .keywords("mochila backpack terry morada diamante amatista epica almacenamiento")
                .build());

        list.add(EncyclopediaEntry.builder("terry_backpack_gold", "Mochila Terry Dorada")
                .type("Mochila real de dieciocho espacios")
                .category(EncyclopediaCategory.ACCESSORIES)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.TERRY_BACKPACK_GOLD)
                .description("La mochila definitiva con los colores de Lon Terry, evolucionada desde la Mochila Morada con oro y Escarlata. Cuenta con dieciocho ranuras y resistencia al fuego.")
                .mystery(
                        "Reliquia de viaje insignia de Lon Terry con doble fila de carga y protección ígnea.",
                        "Desbloquea La Casa Blanca o analízala con la Lupa."
                )
                .stats(
                        new StatInfo("Capacidad", "Dieciocho espacios", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Protección", "No arde en fuego ni lava", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Estilo", "Edición real Lon Terry")
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("GGG", "#C#", "#R#",
                                'G', SlotRef.of(Items.GOLD_INGOT),
                                '#', SlotRef.link(ModItem.SCARLET_INGOT, "scarlet_ingot"),
                                'C', SlotRef.link(ModItem.TERRY_BACKPACK_PURPLE, "terry_backpack_purple"),
                                'R', SlotRef.of(Items.RED_WOOL)),
                        SlotRef.of(ModItem.TERRY_BACKPACK_GOLD),
                        "Mejora la Mochila Terry Morada conservando tus objetos; es la mochila de mayor capacidad."
                ))
                .related("terry_backpack_purple", "Ver Mochila Morada")
                .keywords("mochila backpack terry dorada oro lon terry escarlata epica almacenamiento")
                .build());

        list.add(EncyclopediaEntry.builder("golden_scarlet_bracelet", "Brazalete de Escarlata Dorado")
                .type("Accesorio de curación")
                .category(EncyclopediaCategory.ACCESSORIES)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.GOLDEN_SCARLET_BRACELET)
                .description("Versión mejorada del Brazalete de Escarlata. Restaura seis corazones y te da Prisa Minera al usarlo. Comparte recarga de veinticinco segundos con los demás brazaletes.")
                .mystery(
                        "Evolución dorada del brazalete carmesí con mejor curación y prisa minera.",
                        "Se habilita con Isla Penstein o escaneándolo con la Lupa en la mano secundaria."
                )
                .stats(
                        new StatInfo("Curación", "Seis corazones", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Recarga", "Veinticinco segundos compartida", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Usos", "Cien cargas"),
                        new StatInfo("Efecto extra", "Prisa Minera I por diez segundos")
                )
                .effects(
                        new EffectInfo("Curación mayor", "Clic derecho recupera seis corazones al momento.", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new EffectInfo("Prisa Minera", "Picas más rápido durante diez segundos al activarlo.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("GGG", "GBG", "GGG",
                                'G', SlotRef.of(Items.GOLD_INGOT),
                                'B', SlotRef.link(ModItem.SCARLET_BRACELET, "scarlet_bracelet")),
                        SlotRef.of(ModItem.GOLDEN_SCARLET_BRACELET),
                        "Mejora un Brazalete de Escarlata rodeándolo con ocho lingotes de oro."
                ))
                .related("heat_bracelet", "Ver Brazalete de calor")
                .keywords("bracelet brazalete dorado oro curar haste")
                .build());

        list.add(EncyclopediaEntry.builder("heat_bracelet", "Brazalete de calor")
                .type("Accesorio ígneo de área")
                .category(EncyclopediaCategory.ACCESSORIES)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.HEAT_BRACELET)
                .description("Brazalete térmico forjado con FireBalls y un Diamante de calor. Al activarlo envuelve un área de cinco por cinco en llamas que queman solo a enemigos durante seis segundos y da Resistencia al Fuego al portador por cinco segundos.")
                .mystery(
                        "Reliquia de calor capaz de prender fuego a enemigos alrededor sin dañar aliados ni jugadores.",
                        "Desbloquea Casa de José Torres o analízalo con la Lupa."
                )
                .stats(
                        new StatInfo("Área", "Cinco por cinco bloques", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Quemadura", "Seis segundos solo a enemigos", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Portador", "Resistencia al Fuego por cinco segundos", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Recarga", "Veinticinco segundos compartida", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Usos", "Cien cargas e ignífugo")
                )
                .effects(
                        new EffectInfo("Ola de calor", "Prende fuego seis segundos a todos los enemigos cercanos excluyendo jugadores y aliados.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("Escudo ígneo", "Concede Resistencia al Fuego al portador durante cinco segundos.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("FFF", "F F", "FDF",
                                'F', SlotRef.link(ModItem.FIRE_BALL, "fire_ball"),
                                'D', SlotRef.link(ModItem.HEAT_DIAMOND, "heat_diamond")),
                        SlotRef.of(ModItem.HEAT_BRACELET),
                        "Forja seis FireBalls junto a un Diamante de calor; este brazalete no tiene versión dorada."
                ))
                .related("refined_scarlet_bracelet", "Ver Brazalete Refinado")
                .keywords("brazalete heat bracelet calor fuego fireball diamante resistencia")
                .build());

        list.add(EncyclopediaEntry.builder("refined_scarlet_bracelet", "Brazalete Refinado")
                .type("Accesorio ofensivo de herrería")
                .category(EncyclopediaCategory.ACCESSORIES)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.REFINED_SCARLET_BRACELET)
                .description("Brazalete de combate forjado únicamente en la Mesa de Herrería fusionando un Brazalete de Escarlata común con Escarlata Refinada. Desata una onda de choque de cinco por cinco que empuja e inflige quince de daño instantáneo a los enemigos sin efectos secundarios.")
                .mystery(
                        "Evolución ofensiva de Escarlata Refinada forjada únicamente en la Mesa de Herrería.",
                        "Desbloquea La Casa Blanca o analízalo con la Lupa."
                )
                .stats(
                        new StatInfo("Daño", "Quince puntos instantáneo", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Empuje", "Área de cinco por cinco solo enemigos", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Recarga", "Veinticinco segundos compartida", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Usos", "Cien cargas e ignífugo")
                )
                .effects(
                        new EffectInfo("Onda de choque", "Empuja con fuerza e inflige quince de daño instantáneo a cada enemigo cercano sin afectar jugadores.", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.smithing(
                        "Mesa de Herrería",
                        SlotRef.link(ModItem.REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE, "refined_scarlet_upgrade_smithing_template"),
                        SlotRef.link(ModItem.SCARLET_BRACELET, "scarlet_bracelet"),
                        SlotRef.link(ModItem.REFINED_SCARLET_INGOT, "refined_scarlet_ingot"),
                        SlotRef.of(ModItem.REFINED_SCARLET_BRACELET),
                        "Solo se puede forjar en la Mesa de Herrería usando el Brazalete de Escarlata común."
                ))
                .related("scarlet_bracelet", "Ver Brazalete Común")
                .related("salario_imperial_bracelet", "Ver Brazalete de Salario Imperial")
                .keywords("brazalete refined bracelet refinado herreria empuje knockback quince")
                .build());

        list.add(EncyclopediaEntry.builder("grupo_firme_hat", "Sombrero de Grupo Firme")
                .type("Prenda Decorativa · Cabeza")
                .category(EncyclopediaCategory.ACCESSORIES, EncyclopediaCategory.MISC)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.GRUPO_FIRME_HAT)
                .description("Sombrero norteño negro decorativo que puedes colocarte en el espacio del casco. Puramente estético: no otorga armadura ni efectos adicionales.")
                .mystery(
                        "Tejana negra de escenario vinculada a uno de los músicos de la segunda etapa.",
                        "Derrótalo en La Casa de José Torres o analízalo con la Lupa."
                )
                .stats(
                        new StatInfo("Ranura", "Cabeza (Casco)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Protección", "0 (Decorativo)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Desgaste", "Indestructible")
                )
                .obtaining(ObtainingMethod.info(
                        "Botín de Grupo Firme",
                        SlotRef.link(ModItem.GRUPO_FIRME_SPAWN_EGG, "entity_grupo_firme"),
                        "Puede caer al derrotar a Grupo Firme (8%) o encontrarse en cofres de La Casa de José Torres."
                ))
                .related("entity_grupo_firme", "Ver Grupo Firme")
                .keywords("sombrero grupo firme tejana gorro decorativo casa jose torres")
                .build());

        list.add(EncyclopediaEntry.builder("podcast_headphones", "Audífonos de Podcast")
                .type("Prenda Decorativa · Cabeza")
                .category(EncyclopediaCategory.ACCESSORIES, EncyclopediaCategory.MISC)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.PODCAST_HEADPHONES)
                .description("Audífonos cerrados de estudio de podcast para equipar en la cabeza de forma puramente decorativa, sin armadura ni efectos extra.")
                .mystery(
                        "Equipo de audio portátil utilizado por el conductor del estudio.",
                        "Consíguelos derrotando a Gusgri en La Casa de José Torres o escanéalos con la Lupa."
                )
                .stats(
                        new StatInfo("Ranura", "Cabeza (Casco)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Protección", "0 (Decorativo)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Desgaste", "Indestructible")
                )
                .obtaining(ObtainingMethod.info(
                        "Botín de Gusgri",
                        SlotRef.link(ModItem.GUSGRI_SPAWN_EGG, "entity_gusgri"),
                        "Puede caer al derrotar a Gusgri (7%) o encontrarse en cofres de La Casa de José Torres."
                ))
                .related("entity_gusgri", "Ver Gusgri")
                .keywords("audifonos podcast gusgri diadema estudio decorativo casa jose torres")
                .build());

        list.add(EncyclopediaEntry.builder("mexico_green_shirt", "Playera Verde de México")
                .type("Prenda Decorativa · Pecho")
                .category(EncyclopediaCategory.ACCESSORIES, EncyclopediaCategory.MISC)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.MEXICO_GREEN_SHIRT)
                .description("Camiseta verde de la selección mexicana para vestir en la ranura de pechera de forma meramente decorativa, sin defensa ni efectos adicionales.")
                .mystery(
                        "Jersey verde tricolor visto en la segunda dungeon.",
                        "Derrota a Tía Kari en La Casa de José Torres o analízala con la Lupa."
                )
                .stats(
                        new StatInfo("Ranura", "Pecho (Pechera)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Protección", "0 (Decorativo)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Desgaste", "Indestructible")
                )
                .obtaining(ObtainingMethod.info(
                        "Botín de Tía Kari",
                        SlotRef.link(ModItem.TIA_KARI_SPAWN_EGG, "entity_tia_kari"),
                        "Puede caer al derrotar a Tía Kari (8%) o encontrarse en cofres de La Casa de José Torres."
                ))
                .related("entity_tia_kari", "Ver Tía Kari")
                .keywords("playera verde mexico camiseta seleccion tia kari decorativo")
                .build());

        list.add(EncyclopediaEntry.builder("mexico_white_shirt", "Playera Blanca de México")
                .type("Prenda Decorativa · Pecho")
                .category(EncyclopediaCategory.ACCESSORIES, EncyclopediaCategory.MISC)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.MEXICO_WHITE_SHIRT)
                .description("Camiseta blanca tricolor de México con detalles verde y rojo en mangas y pecho. Se equipa en la ranura de pechera sin defensa ni efectos.")
                .mystery(
                        "Camisa blanca tricolor característica de la segunda dungeon.",
                        "Derrota a Carlita en La Casa de José Torres o analízala con la Lupa."
                )
                .stats(
                        new StatInfo("Ranura", "Pecho (Pechera)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Protección", "0 (Decorativo)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Desgaste", "Indestructible")
                )
                .obtaining(ObtainingMethod.info(
                        "Botín de Carlita",
                        SlotRef.link(ModItem.CARLITA_SPAWN_EGG, "entity_carlita"),
                        "Puede caer al derrotar a Carlita (8%) o encontrarse en cofres de La Casa de José Torres."
                ))
                .related("entity_carlita", "Ver Carlita")
                .keywords("playera blanca mexico camiseta tricolor carlita decorativo")
                .build());
    }

    private static void registerTotems(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("nazitotem", "Nazitotem")
                .type("Tótem Especial · Nivel 1")
                .category(EncyclopediaCategory.TOTEMS)
                .stage(null)
                .hiddenUntilDiscovered()
                .icon(ModItem.NAZITOTEM)
                .description("Tótem básico para aguantar los primeros sustos cuando lo traes en la mano o en el bolsillo. Al salvarte de un golpe mortal te deja al menos en dos corazones, suma cuatro corazones dorados por 15 seg y activa Regeneración II, Fuerza I, Resistencia I, Resistencia al Fuego y Caída Lenta.")
                .mystery(
                        "Tótem capaz de frenar una caída mortal en cualquier punto del viaje.",
                        "Explora Isla Penstein o analízalo mediante la Lupa."
                )
                .stats(
                        new StatInfo("Curación al activar", "Mínimo 2 corazones", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Escudo extra", "4 corazones dorados (15s)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Uso", "Manos o ranura de bolsillo")
                )
                .effectsSupplier(() -> buildDeathProtectionEffects(ModItem.NAZITOTEM, List.of(
                        new EffectInfo("Segunda Oportunidad", "Te salva con 2 corazones, 4 corazones dorados y Fuerza I para responder el golpe.", EncyclopediaEntry.RED_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Cómo conseguirlo",
                        SlotRef.link(ModItem.NAZITOTEM, "isla_penstein"),
                        "Lo sueltan los Mazis Inmortales en Bases Militares Mazi y Mansiones del Bosque, o explorando Isla Penstein."
                ))
                .keywords("totem nazitotem mazi inmortal base militar mansion muerte inicio")
                .build());

        list.add(EncyclopediaEntry.builder("isratotem", "Isratotem")
                .type("Tótem Protector · Nivel 2")
                .category(EncyclopediaCategory.TOTEMS)
                .stage(null)
                .hiddenUntilDiscovered()
                .icon(ModItem.ISRATOTEM)
                .description("Tótem protector ligado a los mercaderes israelitas. Si recibes daño letal te deja al menos en tres corazones, mete seis corazones dorados por 25 seg y activa Regeneración II, Resistencia I, Resistencia al Fuego, Levitación breve y Caída Lenta para sacarte de un apuro.")
                .mystery(
                        "Tótem con escudo de absorción ligado a ciertos mercaderes de la isla.",
                        "Alíate en Isla Penstein o regístralo desde el inicio con la Lupa."
                )
                .stats(
                        new StatInfo("Curación al activar", "Mínimo 3 corazones", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Escudo extra", "6 corazones dorados (25s)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Uso", "Manos o ranura de bolsillo")
                )
                .effectsSupplier(() -> buildDeathProtectionEffects(ModItem.ISRATOTEM, List.of(
                        new EffectInfo("Escudo de Escape", "Restaura al menos 3 corazones, suma 6 corazones dorados y aplica Levitación breve (3s) con Caída Lenta.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Cómo conseguirlo",
                        SlotRef.link(ModItem.ISRATOTEM, "isla_penstein"),
                        "Recompensa especial ligada a Isla Penstein al aliarte con los Israelitas."
                ))
                .keywords("totem isratotem absorcion inicio")
                .build());

        list.add(EncyclopediaEntry.builder("cuacktotem", "Cuacktotem")
                .type("Tótem Dorado de Pato · Etapa II")
                .category(EncyclopediaCategory.TOTEMS)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.CUACKTOTEM)
                .description("Tótem dorado con forma de pato escondido en La Casa de José Torres. Al salvarte de un golpe mortal te deja al menos en cuatro corazones, otorga ocho corazones dorados de absorción por 30 seg y activa Regeneración II, Resistencia I, Velocidad I, Resistencia al Fuego, Caída Lenta y Gracia del Delfín.")
                .mystery(
                        "Tótem dorado de etapa intermedia oculto en la segunda gran mansión.",
                        "Encuentra los dos ejemplares en cofres de La Casa de José Torres, vence al jefe o escanéalo con la Lupa."
                )
                .stats(
                        new StatInfo("Curación al activar", "Mínimo 4 corazones", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Escudo extra", "8 corazones dorados (30s)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Uso", "Manos o ranura de bolsillo")
                )
                .effectsSupplier(() -> buildDeathProtectionEffects(ModItem.CUACKTOTEM, List.of(
                        new EffectInfo("Bendición del Pato", "Restaura al menos 4 corazones, suma 8 corazones de Absorción y da Velocidad I con Gracia del Delfín.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Casa de José Torres",
                        SlotRef.link(ModItem.CUACKTOTEM, "casa_jose_torres"),
                        "Aparecen dos ejemplares garantizados en cofres de La Casa de José Torres y un tercero al derrotar a José Torres."
                ))
                .keywords("totem cuacktotem pato casa jose torres etapa 2 absorcion")
                .build());

        list.add(EncyclopediaEntry.builder("sixtotem", "Sixtotem")
                .type("Tótem Dorado del Seis · Etapa V")
                .category(EncyclopediaCategory.TOTEMS)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.SIXTOTEM)
                .description("Tótem dorado en forma de 6 guardado en La Cisterna. Al evitar la muerte te recupera al 50 por ciento de tu vida máxima (mínimo 6 corazones), suma doce corazones dorados por 50 seg y mete Regeneración II, Resistencia II, Fuerza II, Velocidad II y movilidad acuática completa.")
                .mystery(
                        "Un tótem dorado en forma de 6 escondido en lo profundo de La Cisterna.",
                        "Vence a La Niña Futbolista o a Debani en La Cisterna, o analízalo con la Lupa."
                )
                .stats(
                        new StatInfo("Curación al activar", "50% vida máx. (mín. 6 corazones)", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Escudo extra", "12 corazones dorados (50s)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Uso", "Manos o ranura de bolsillo")
                )
                .effectsSupplier(() -> buildDeathProtectionEffects(ModItem.SIXTOTEM, List.of(
                        new EffectInfo("Bendición del Seis", "Recupera 50% de vida máxima (mínimo 6 corazones), suma 12 corazones de Absorción y da Respiración Acuática con Gracia del Delfín para La Cisterna.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "La Cisterna",
                        SlotRef.link(ModItem.SIXTOTEM, "cisterna"),
                        "Lo suelta La Niña Futbolista en el patio de La Cisterna y también Debani al terminar el combate final de esa dungeon."
                ))
                .related("cisterna", "Ver La Cisterna")
                .keywords("totem sixtotem seis 6 cisterna nina futbolita debani etapa 5 absorcion")
                .build());

        list.add(EncyclopediaEntry.builder("lontotem", "Lontotem")
                .type("Tótem Supremo · El Más Fuerte")
                .category(EncyclopediaCategory.TOTEMS)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.LONTOTEM)
                .description("La reliquia más fuerte del mod y el seguro definitivo contra Anti Lon Terry. Si recibes un golpe letal restaura el 100 por ciento de tu vida máxima, otorga dieciséis corazones dorados por 75 seg, aplica Regeneración III, Resistencia III, Fuerza III y Velocidad II, apaga el fuego, recarga el aire, da 2.5 seg de gracia y suelta una Onda de Choque Suprema que avienta lejos a los enemigos cercanos.")
                .mystery(
                        "Seguro de vida definitivo reservado para la etapa final de Anti Lon Terry.",
                        "Alcanza la etapa de Anti Lon Terry o escanea un ejemplar con la Lupa."
                )
                .stats(
                        new StatInfo("Curación al activar", "100% de tu vida máxima", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Escudo supremo", "16 corazones dorados (75s)", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Defensa extra", "Onda de choque (6 blq.) y 2.5s gracia", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Uso", "Manos o ranura de bolsillo")
                )
                .effectsSupplier(() -> buildDeathProtectionEffects(ModItem.LONTOTEM, List.of(
                        new EffectInfo("Onda de Choque Suprema", "Llena tu vida al 100%, suma 16 corazones de Absorción, apaga el fuego, recarga el oxígeno, extiende la invulnerabilidad a 2.5s y empuja enemigos a 6 bloques.", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Reliquia Final",
                        SlotRef.link(ModItem.LONTOTEM, "lontotem"),
                        "Tesoro supremo entregado por jefes principales para resistir el combate contra Anti Lon Terry."
                ))
                .keywords("totem lontotem epico doble vida supremo mas fuerte onda choque anti lon terry")
                .build());
    }

    private static void registerBlocks(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("scarlet_block", "Bloque de Escarlata")
                .type("Bloque / Almacenamiento")
                .category(EncyclopediaCategory.BLOCKS, EncyclopediaCategory.RESOURCES)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModBlocks.SCARLET_BLOCK)
                .description("Bloque ideal para ahorrar espacio en tus cofres o decorar construcciones. Puedes volver a convertirlo en lingotes en cualquier momento.")
                .mystery(
                        "Bloque compacto de escarlata pensado para guardar reservas del equipo.",
                        "Pide la misión de Etapa I a Pibble o apunta la Lupa al bloque."
                )
                .stats(
                        new StatInfo("Equivalente", "9 Lingotes"),
                        new StatInfo("Herramienta", "Pico de Hierro+")
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("###", "###", "###", '#', SlotRef.link(ModItem.SCARLET_INGOT, "scarlet_ingot")),
                        SlotRef.of(ModBlocks.SCARLET_BLOCK),
                        "Desarmable nuevamente en 9 Lingotes de Escarlata."
                ))
                .keywords("block bloque escarlata almacenamiento")
                .build());

        list.add(EncyclopediaEntry.builder("refined_scarlet_block", "Bloque de Escarlata Refinada")
                .type("Bloque / Almacenamiento Blindado")
                .category(EncyclopediaCategory.BLOCKS, EncyclopediaCategory.RESOURCES)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModBlocks.REFINED_SCARLET_BLOCK)
                .description("Bloque compacto e ignífugo de Escarlata Refinada con la misma resistencia a explosiones que la Netherita. Almacena 9 lingotes de aleación refinada.")
                .mystery(
                        "Bloque compacto oscuro atravesado por vetas carmesí incandescentes.",
                        "Avanza a la Etapa III tras vencer a José Torres o apunta la Lupa al bloque."
                )
                .stats(
                        new StatInfo("Equivalente", "9 Lingotes Refinados"),
                        new StatInfo("Herramienta", "Pico de Diamante+"),
                        new StatInfo("Resistencia", "Antideflagrante e ignífugo", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("###", "###", "###", '#', SlotRef.link(ModItem.REFINED_SCARLET_INGOT, "refined_scarlet_ingot")),
                        SlotRef.of(ModBlocks.REFINED_SCARLET_BLOCK),
                        "Desarmable nuevamente en 9 Lingotes de Escarlata Refinada."
                ))
                .keywords("block bloque escarlata refinada refined almacenamiento")
                .build());

        list.add(EncyclopediaEntry.builder("jefri_mailbox", "Buzón de Jefri")
                .type("Altar de Invocación")
                .category(EncyclopediaCategory.BLOCKS, EncyclopediaCategory.MISC)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModBlocks.JEFRI_MAILBOX)
                .description("Buzón de correos situado frente a la entrada de la mansión en Isla Penstein. Entrega una Orden de Arresto aquí para despertar al primer jefe final.")
                .mystery(
                        "Buzón sellado frente a la residencia principal de la isla privada.",
                        "Recibe las instrucciones de Etapa I con Pibble o escanéalo frente a la mansión con la Lupa."
                )
                .stats(
                        new StatInfo("Resistencia", "Indestructible"),
                        new StatInfo("Llave", "Orden de Arresto", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Despierta a", "Jefri Penstein", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Invocar Jefe", "Haz clic derecho con la Orden de Arresto en la mano.", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde encontrarlo",
                        SlotRef.link(ModItem.ARREST_WARRANT, "arrest_warrant"),
                        "Aparece frente a la entrada de la Residencia Principal en Isla Penstein."
                ))
                .related("entity_jefri_penstein", "Ver Jefe Jefri")
                .keywords("mailbox buzon jefri altar invocar jefe")
                .build());

        list.add(EncyclopediaEntry.builder("white_house_mailbox", "Buzón de la Casa Blanca")
                .type("Altar de Invocación")
                .category(EncyclopediaCategory.BLOCKS, EncyclopediaCategory.MISC)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.WHITE_HOUSE_MAILBOX)
                .description("Buzón presidencial indestructible ubicado en la entrada principal Sur de La Casa Blanca. Deposita un Permiso para portar armas para invocar a Charlie Kirk en la Gran Zona Principal de Conferencias.")
                .mystery(
                        "Receptor oficial custodiado tras la reja Sur de una sede gubernamental.",
                        "Desbloquea la Etapa III completando Casa de José Torres o apúntale de frente con la Lupa."
                )
                .stats(
                        new StatInfo("Resistencia", "Indestructible"),
                        new StatInfo("Ubicación", "Entrada de La Casa Blanca", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Llave", "Permiso para portar armas", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Invoca a", "Charlie Kirk", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Invocar a Charlie Kirk", "Haz clic derecho con el Permiso para portar armas en la mano y entra al Salón Principal de Conferencias.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde encontrarlo",
                        SlotRef.link(ModItem.GUN_PERMIT, "gun_permit"),
                        "Ubicado junto a la reja de la entrada principal Sur de La Casa Blanca."
                ))
                .related("entity_charlie_kirk", "Ver Jefe Charlie Kirk")
                .keywords("buzon casa blanca white house mailbox invocar charlie kirk permiso armas")
                .build());

        list.add(EncyclopediaEntry.builder("prime_minister_cartography_table", "Cartografía del Primer Ministro")
                .type("Mesa de Trabajo · Israelitas")
                .category(EncyclopediaCategory.BLOCKS, EncyclopediaCategory.MISC)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModBlocks.PRIME_MINISTER_CARTOGRAPHY_TABLE)
                .description("Mesa oficial generada en las plazas de las aldeas Israelitas y fabricable en crafteo. El Israelita que la tome se convertirá en Primer Ministro (Netanyahu), ofreciendo Isratotems y mapas secuenciales clasificados hacia todas las dungeons.")
                .stats(
                        new StatInfo("Profesión", "Primer Ministro (Netanyahu)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Ofrece", "Isratotems y Cartas de Etapa", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Primer Mapa", "8 Lingotes de Escarlata", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Desbloqueo Secuencial", "Los mapas de etapas futuras permanecen bloqueados y clasificados hasta canjear el mapa de la etapa anterior.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo y Aldeas",
                        List.of(
                                SlotRef.of(Items.PAPER), SlotRef.of(Items.LAPIS_LAZULI), SlotRef.empty(),
                                SlotRef.of(Items.OAK_PLANKS), SlotRef.of(Items.OAK_PLANKS), SlotRef.empty(),
                                SlotRef.of(Items.OAK_PLANKS), SlotRef.of(Items.OAK_PLANKS), SlotRef.empty()
                        ),
                        SlotRef.of(ModBlocks.PRIME_MINISTER_CARTOGRAPHY_TABLE),
                        "Encuéntrala en el centro de las aldeas Israelitas o fabrícala con Papel, Lapislázuli y Tablones."
                ))
                .related("isratotem", "Ver Isratotem")
                .keywords("cartografia primer ministro netanyahu israelitas aldea mapa isla penstein escarlata")
                .build());

        list.add(EncyclopediaEntry.builder("cisterna_hatch", "Tapa de La Cisterna")
                .type("Compuerta de Acceso")
                .category(EncyclopediaCategory.BLOCKS, EncyclopediaCategory.MISC)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.CISTERNA_HATCH)
                .description("Compuerta azul metálica de tres por tres bloques que aparece en el centro de la cancha tras derrotar a La Niña Futbolista. Haz clic derecho sobre ella para abrir el conducto vertical hacia las profundidades de La Cisterna.")
                .mystery(
                        "Sello hidráulico azul oculto bajo el círculo central de una cancha en medio de la niebla.",
                        "Vence a La Niña Futbolista en la superficie de La Cisterna o examínala con la Lupa."
                )
                .stats(
                        new StatInfo("Resistencia", "Indestructible"),
                        new StatInfo("Activación", "Derrotar a La Niña Futbolista", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Acceso", "Espiral submarina hasta altura menos 58", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Apertura Vertical", "Clic derecho abre la entrada al tiro con colchón de agua y puente cerrado hacia la espiral.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde se revela",
                        SlotRef.link(ModItem.SOCCER_BALL, "entity_nina_fubolita"),
                        "Aparece automáticamente en el centro de la cancha de La Cisterna al derrotar a La Niña Futbolista."
                ))
                .related("cisterna", "Ver La Cisterna")
                .keywords("tapa compuerta cisterna azul entrada cancha la nina futbolista espiral")
                .build());

        list.add(EncyclopediaEntry.builder("podcast_cassette", "Cassete de Podcast")
                .type("Altar de Invocación")
                .category(EncyclopediaCategory.BLOCKS, EncyclopediaCategory.MISC)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.PODCAST_CASSETTE)
                .description("Cassete indestructible ubicado en el patio trasero al lado de la piscina de La Casa de José Torres. Haz clic derecho sobre él con el Acordeon de José Torres para invocar al boss final José Torres god.")
                .mystery(
                        "Consola portátil instalada junto a una alberca en tierra firme.",
                        "Alcanza la Etapa II venciendo a Jefri Penstein, o analízala directamente con la Lupa."
                )
                .stats(
                        new StatInfo("Resistencia", "Indestructible"),
                        new StatInfo("Ubicación", "Casa de José Torres (Piscina)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Llave", "Acordeon de José Torres", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Invoca a", "José Torres", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Invocar Boss Final", "Haz clic derecho con el Acordeon de José Torres en la mano.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde encontrarlo",
                        SlotRef.link(ModItem.JOSE_TORRES_ACCORDION, "casa_jose_torres"),
                        "Se encuentra en el patio trasero justo al lado de la gran piscina curva de La Casa de José Torres."
                ))
                .related("entity_jose_torres", "Ver Boss José Torres")
                .keywords("cassete podcast bloque altar invocar jose torres acordeon casa piscina")
                .build());

        list.add(EncyclopediaEntry.builder("podcast_microphone", "Micrófono de Podcast")
                .type("Objeto Decorativo · Bloque")
                .category(EncyclopediaCategory.BLOCKS, EncyclopediaCategory.MISC)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModBlocks.PODCAST_MICROPHONE)
                .description("Micrófono de condensador con brazo articulado que puedes colocar sobre mesas y escritorios del estudio o llevar en la mano. Puramente decorativo.")
                .mystery(
                        "Micrófono de estudio con detalle rojo XLR presente en la mesa de grabación.",
                        "Derrótales a Gusgri o Grupo Firme en La Casa de José Torres, o escanéalo en el estudio con la Lupa."
                )
                .stats(
                        new StatInfo("Función", "Decoración orientable", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Protección", "0 (Decorativo)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Ubicación", "Estudio de Podcast y Drops")
                )
                .obtaining(ObtainingMethod.info(
                        "Estudio y Botín",
                        SlotRef.link(ModItem.GUSGRI_SPAWN_EGG, "entity_gusgri"),
                        "Se genera sobre la mesa del Estudio de Podcast y en cofres de La Casa de José Torres; también lo sueltan Gusgri (7%) y Grupo Firme (5%)."
                ))
                .related("casa_jose_torres", "Ver Casa de José Torres")
                .keywords("microfono podcast bloque estudio decorativo gusgri grupo firme")
                .build());

        list.add(EncyclopediaEntry.builder("draftea", "Máquina Draftea")
                .type("Máquina de Premios")
                .category(EncyclopediaCategory.BLOCKS, EncyclopediaCategory.MISC)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModBlocks.DRAFTEA)
                .description("Inserta un Tony Coin haciendo clic derecho para ponerla a girar y llevarte premios clásicos... o tentar suerte por un objeto con habilidad muy raro.")
                .stats(
                        new StatInfo("Costo por giro", "1 Tony Coin", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Casa gana", "25% por tirada", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Premios muy raros", "Habilidades del mod (<1%)", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .drops(
                        DropInfo.of(Items.EXPERIENCE_BOTTLE, "Frasco de Experiencia", "x6 (Común)"),
                        DropInfo.of(Items.IRON_INGOT, "Lingote de Hierro", "x6 (Común)"),
                        DropInfo.of(Items.STRING, "Hilo", "x8 (Común)"),
                        DropInfo.of(Items.GOLD_INGOT, "Lingote de Oro", "x4 (Común)"),
                        DropInfo.link(ModItem.TACO_CARNE_ASADA, "Taco de Carne Asada", "x2 (Común)", "taco_carne_asada"),
                        DropInfo.link(ModItem.CAFE_ANDATTI, "Café Andatti", "x2 (Común)", "cafe_andatti"),
                        DropInfo.link(ModItem.HOTDOG_VIKINGO, "Hotdog Vikingo", "x2 (Común)", "hotdog_vikingo"),
                        DropInfo.of(Items.GOLDEN_APPLE, "Manzana Dorada", "x1 (Poco común)"),
                        DropInfo.of(Items.DIAMOND, "Diamante", "x2 (Poco común)"),
                        DropInfo.link(ModItem.SCARLET_INGOT, "Lingote de Escarlata", "x2 (Poco común)", "scarlet_ingot"),
                        DropInfo.link(ModItem.GOLDEN_HAMBURGUESA, "Hamburguesa Dorada", "x1 (Poco común)", "golden_hamburguesa"),
                        DropInfo.link(ModItem.GOLDEN_COCA_COLA_3L, "Coca-Cola 3L Dorada", "x1 (Poco común)", "golden_coca_cola_3l"),
                        DropInfo.link(ModItem.TONY_COIN, "Tony Coin", "x3 (Poco común)", "tony_coin"),
                        DropInfo.link(ModItem.CAJA_MISTERIOSA_DRAFTEA, "Caja Misteriosa Draftea", "x1 (Premio muy raro)", "caja_misteriosa_draftea"),
                        DropInfo.link(ModItem.PIZZA_CROMICA, "Pizza Crómica", "x1 (Premio muy raro)", "pizza_cromica"),
                        DropInfo.link(ModItem.GANCHO_IMPULSO, "Gancho de Impulso", "x1 (Premio muy raro)", "gancho_impulso"),
                        DropInfo.link(ModItem.CAPSULA_RETORNO, "Cápsula de Retorno", "x1 (Premio muy raro)", "capsula_retorno"),
                        DropInfo.link(ModItem.RADAR_ESTRUCTURAS, "Radar de Estructuras", "x1 (Premio muy raro)", "radar_estructuras"),
                        DropInfo.link(ModItem.BOTIQUIN_TACTICO, "Botiquín del Fri Fayer", "x1 (Premio muy raro)", "botiquin_tactico"),
                        DropInfo.link(ModItem.MANZANA_ESMERALDA, "Manzana Esmeralda", "x1 (Premio muy raro)", "manzana_esmeralda"),
                        DropInfo.link(ModItem.ANEXADOR, "Anexador", "x1 (Premio muy raro)", "anexador"),
                        DropInfo.link(ModItem.MEGAFONO, "Megáfono", "x1 (Premio muy raro)", "megafono"),
                        DropInfo.link(ModItem.SHOT_DE_YAKULT, "Shot de Yakult", "x1 (Premio muy raro)", "shot_de_yakult"),
                        DropInfo.link(ModItem.TOKEN_FORNAIT, "Token Fornait", "x2 (Premio muy raro)", "token_fornait"),
                        DropInfo.link(ModItem.NAZITOTEM, "Nazitotem", "x1 (Tótem raro)", "nazitotem"),
                        DropInfo.link(ModItem.ISRATOTEM, "Isratotem", "x1 (Tótem raro)", "isratotem"),
                        DropInfo.link(ModItem.CUACKTOTEM, "Cuacktotem", "x1 (Tótem muy raro)", "cuacktotem"),
                        DropInfo.link(ModItem.TECLATOTEM, "Teclatotem", "x1 (Tótem muy raro)", "teclatotem"),
                        DropInfo.link(ModItem.SIXTOTEM, "Sixtotem", "x1 (Tótem legendario)", "sixtotem"),
                        DropInfo.link(ModItem.LONTOTEM, "Lontotem", "x1 (Jackpot supremo)", "lontotem")
                )
                .obtaining(ObtainingMethod.info(
                        "Cómo usarla",
                        SlotRef.link(ModItem.TONY_COIN, "tony_coin"),
                        "Ten un Tony Coin en la mano y haz clic derecho en la máquina."
                ))
                .related("tony_coin", "Ver Tony Coin")
                .keywords("draftea casino tragamonedas maquina premio gancho capsula radar")
                .build());

        list.add(EncyclopediaEntry.builder("draftea_light", "Luz Morada Draftea")
                .type("Bloque de Iluminación Neón")
                .category(EncyclopediaCategory.BLOCKS)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModBlocks.DRAFTEA_LIGHT)
                .description("Bloque luminoso de color morado característico de las máquinas Draftea.")
                .stats(
                        new StatInfo("Iluminación", "Nivel 15 (Máxima)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Color principal", "Morado Neón Draftea", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Brillo propio", "Visible en oscuridad")
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        List.of(
                                SlotRef.of(Items.PURPLE_DYE), SlotRef.of(Items.QUARTZ), SlotRef.of(Items.PURPLE_DYE),
                                SlotRef.of(Items.QUARTZ), SlotRef.of(Items.GLOWSTONE), SlotRef.of(Items.QUARTZ),
                                SlotRef.of(Items.PURPLE_DYE), SlotRef.of(Items.QUARTZ), SlotRef.of(Items.PURPLE_DYE)
                        ),
                        SlotRef.of(ModBlocks.DRAFTEA_LIGHT, 4),
                        "Receta de iluminación característica del casino Draftea Tony Diaz."
                ))
                .related("casino_light", "Ver Luz de Casino")
                .keywords("luz draftea morado neon iluminacion casino bloque")
                .build());

        list.add(EncyclopediaEntry.builder("casino_light", "Luz Animada de Casino")
                .type("Bloque de Iluminación Animado")
                .category(EncyclopediaCategory.BLOCKS)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModBlocks.CASINO_LIGHT)
                .description("Bloque de neón animado para letreros, fachadas y carruseles que alterna entre morado, rojo, amarillo y verde con destellos muy bonitos, la neta.")
                .stats(
                        new StatInfo("Iluminación", "Nivel 15 (Máxima)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Colores", "Morado, Rojo, Amarillo y Verde", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Animación", "Transición brillante", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        List.of(
                                SlotRef.of(Items.GLOWSTONE_DUST), SlotRef.of(Items.RED_DYE), SlotRef.of(Items.GLOWSTONE_DUST),
                                SlotRef.of(Items.PURPLE_DYE), SlotRef.link(ModBlocks.DRAFTEA_LIGHT, "draftea_light"), SlotRef.of(Items.GREEN_DYE),
                                SlotRef.of(Items.GLOWSTONE_DUST), SlotRef.of(Items.YELLOW_DYE), SlotRef.of(Items.GLOWSTONE_DUST)
                        ),
                        SlotRef.of(ModBlocks.CASINO_LIGHT, 4),
                        "Combina tinta de los 4 colores con Polvo de Piedra Luminosa y una Luz Morada Draftea."
                ))
                .related("draftea_tony_diaz", "Ver Casino Draftea Tony Diaz")
                .keywords("luz casino animada colores morado rojo amarillo verde neon iluminacion")
                .build());

        list.add(EncyclopediaEntry.builder("casino_chair", "Silla Negra de Casino")
                .type("Mobiliario · Asiento Funcional")
                .category(EncyclopediaCategory.BLOCKS)
                .rarity(EncyclopediaRarity.COMMON)
                .icon(ModBlocks.CASINO_CHAIR)
                .description("Elegante banquito negro de casino. Haz clic derecho sobre la silla para sentarte.")
                .stats(
                        new StatInfo("Interacción", "Clic derecho para sentarse", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Acabado", "Cuero negro y acero cromado", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Uso", "Salón Draftea y Barra VIP")
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        List.of(
                                SlotRef.empty(), SlotRef.of(Items.BLACK_WOOL), SlotRef.empty(),
                                SlotRef.empty(), SlotRef.of(Items.IRON_INGOT), SlotRef.empty(),
                                SlotRef.empty(), SlotRef.of(Items.POLISHED_BLACKSTONE), SlotRef.empty()
                        ),
                        SlotRef.of(ModBlocks.CASINO_CHAIR, 2),
                        "Fabricable con Lana Negra, Lingote de Hierro y Piedra Negra Pulida."
                ))
                .related("draftea", "Ver Máquina Draftea")
                .keywords("silla negra casino banquito taburete asiento sentarse")
                .build());

        list.add(EncyclopediaEntry.builder("mesa_draftea_diaz", "Mesa Draftea Diaz")
                .type("Mesa de Apuestas · Casino")
                .category(EncyclopediaCategory.BLOCKS, EncyclopediaCategory.MISC)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModBlocks.MESA_DRAFTEA_DIAZ)
                .description("Mesa de apuestas de 5×3 instalada en el salón del Casino Draftea Tony Diaz. Haz clic derecho con el mineral o lingote requerido en la mano para apostar según 4 niveles de riesgo: a mayor nivel de apuesta, menos probabilidad de perder y mejores probabilidades de sacar premios Medios y Altos.")
                .stats(
                        new StatInfo("Nivel 0 (35% ganar)", "64 Carbón/Cobre/Redstone/Lapis o 48 Cuarzo", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Nivel 1 (45% ganar)", "32 Hierro o 24 Oro", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Nivel 2 (55% ganar)", "35 Esmeralda, 8 Diamante o 6 Escarlata", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Nivel 3 (95% ganar)", "2 Lingotes de Netherita", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )
                .drops(
                        DropInfo.of(Items.GOLDEN_CARROT, "Zanahoria Dorada", "x8 (Básico)"),
                        DropInfo.of(Items.ENDER_PEARL, "Perla de Ender", "x4 (Básico)"),
                        DropInfo.of(Items.EXPERIENCE_BOTTLE, "Frasco de Experiencia", "x8 (Básico)"),
                        DropInfo.of(Items.SPECTRAL_ARROW, "Flecha Espectral", "x16 (Básico)"),
                        DropInfo.link(ModItem.TONY_COIN, "Tony Coin", "x2 / x5 / x12 (Básico–Alto)", "tony_coin"),
                        DropInfo.link(ModItem.TACO_CARNE_ASADA, "Taco de Carne Asada", "x3 (Básico)", "taco_carne_asada"),
                        DropInfo.link(ModItem.CAFE_ANDATTI, "Café Andatti", "x2 (Básico)", "cafe_andatti"),
                        DropInfo.link(ModItem.CHOCOLATE_DEL_BIENESTAR, "Chocolate del Bienestar", "x2 (Básico)", "chocolate_del_bienestar"),
                        DropInfo.link(ModItem.BOLIVAR_VENEZOLANO, "Bolívar Venezolano", "x4 (Básico)", "bolivar_venezolano"),
                        DropInfo.of(Items.GOLDEN_APPLE, "Manzana Dorada", "x2 (Medio)"),
                        DropInfo.of(Items.ENCHANTED_BOOK, "Libro Encantado", "x1 (Medio)"),
                        DropInfo.of(Items.SADDLE, "Montura", "x1 (Medio)"),
                        DropInfo.of(Items.NAME_TAG, "Etiqueta", "x1 (Medio)"),
                        DropInfo.of(Items.FIREWORK_ROCKET, "Cohete de Fuegos Artificiales", "x16 (Medio)"),
                        DropInfo.link(ModItem.SCARLET_INGOT, "Lingote de Escarlata", "x3 (Medio)", "scarlet_ingot"),
                        DropInfo.link(ModItem.GOLDEN_HAMBURGUESA, "Hamburguesa Dorada", "x2 (Medio)", "golden_hamburguesa"),
                        DropInfo.link(ModItem.GOLDEN_MANGO, "Mango Dorado", "x2 (Medio)", "golden_mango"),
                        DropInfo.link(ModItem.GOLDEN_COCA_COLA_3L, "Coca-Cola 3L Dorada", "x1 (Medio)", "golden_coca_cola_3l"),
                        DropInfo.link(ModItem.CAJA_MISTERIOSA_DRAFTEA, "Caja Misteriosa Draftea", "x1–x2 (Medio / Alto)", "caja_misteriosa_draftea"),
                        DropInfo.link(ModItem.SHOT_DE_YAKULT, "Shot de Yakult", "x1 (Medio)", "shot_de_yakult"),
                        DropInfo.link(ModItem.TOKEN_FORNAIT, "Token Fornait", "x2 (Medio)", "token_fornait"),
                        DropInfo.link(ModItem.ANEXADOR, "Anexador", "x1 (Medio)", "anexador"),
                        DropInfo.link(ModItem.MEGAFONO, "Megáfono", "x1 (Medio)", "megafono"),
                        DropInfo.link(ModItem.BOTIQUIN_TACTICO, "Botiquín del Fri Fayer", "x1 (Medio)", "botiquin_tactico"),
                        DropInfo.link(ModItem.NAZITOTEM, "Nazitotem", "x1 (Medio)", "nazitotem"),
                        DropInfo.of(Items.TOTEM_OF_UNDYING, "Tótem de la Inmortalidad", "x1 (Alto)"),
                        DropInfo.of(Items.ENCHANTED_GOLDEN_APPLE, "Manzana Dorada Encantada", "x1 (Alto)"),
                        DropInfo.of(Items.TRIDENT, "Tridente", "x1 (Alto)"),
                        DropInfo.link(ModItem.PIZZA_CROMICA, "Pizza Crómica", "x2 (Alto)", "pizza_cromica"),
                        DropInfo.link(ModItem.GOLDEN_CHOCOLATE_DEL_BIENESTAR, "Chocolate del Bienestar Dorado", "x2 (Alto)", "golden_chocolate_del_bienestar"),
                        DropInfo.link(ModItem.HEAT_DIAMOND, "Diamante de calor", "x2 (Alto)", "heat_diamond"),
                        DropInfo.link(ModItem.RADAR_ESTRUCTURAS, "Radar de Estructuras", "x1 (Alto)", "radar_estructuras"),
                        DropInfo.link(ModItem.CAPSULA_RETORNO, "Cápsula de Retorno", "x1 (Alto)", "capsula_retorno"),
                        DropInfo.link(ModItem.GANCHO_IMPULSO, "Gancho de Impulso", "x1 (Alto)", "gancho_impulso"),
                        DropInfo.link(ModItem.MANZANA_ESMERALDA, "Manzana Esmeralda", "x1 (Alto)", "manzana_esmeralda"),
                        DropInfo.link(ModItem.ISRATOTEM, "Isratotem", "x1 (Medio / Alto)", "isratotem"),
                        DropInfo.link(ModItem.CUACKTOTEM, "Cuacktotem", "x1 (Alto)", "cuacktotem"),
                        DropInfo.link(ModItem.TECLATOTEM, "Teclatotem", "x1 (Alto)", "teclatotem"),
                        DropInfo.link(ModItem.SIXTOTEM, "Sixtotem", "x1 (Alto)", "sixtotem"),
                        DropInfo.link(ModItem.LONTOTEM, "Lontotem", "x1 (Alto · Jackpot)", "lontotem")
                )
                .obtaining(ObtainingMethod.info(
                        "Ubicación en el Casino",
                        SlotRef.link(ModBlocks.MESA_DRAFTEA_DIAZ, "draftea_tony_diaz"),
                        "Instalada en el salón principal de Draftea Tony Diaz. Haz clic derecho sobre cualquier parte de la mesa sosteniendo el lote de minerales o lingotes para apostar."
                ))
                .related("draftea_tony_diaz", "Ver Casino Draftea Tony Diaz")
                .keywords("mesa draftea diaz casino apuesta cartas minerales lingotes netherita premios")
                .build());

        list.add(EncyclopediaEntry.builder("ruleta_todo_o_nada", "Ruleta de Todo o Nada")
                .type("Mesa de Apuestas · Casino")
                .category(EncyclopediaCategory.BLOCKS, EncyclopediaCategory.MISC)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModBlocks.RULETA_TODO_O_NADA)
                .description("Mesa giratoria en el corazón de Draftea Tony Diaz con dos modos de juego: Doble o Nada individual al 50% con rachas acumulables, o Bote entre MoMos donde varios amigos apuestan y uno solo se lleva la bolsa entera.")
                .stats(
                        new StatInfo("Monedas", "Tony Coin, Escarlata o Diamante", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Modo 1", "Doble o Nada (hasta 512 TC)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Modo 2", "Bote PvP (2 a 8 MoMos)", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Bonos de racha", "Premios extra y tótems raros", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.TONY_COIN, "Tony Coin", "x2 (Racha x2)", "tony_coin"),
                        DropInfo.link(ModItem.CAFE_ANDATTI, "Café Andatti", "x2 (Racha x2)", "cafe_andatti"),
                        DropInfo.link(ModItem.GOLDEN_HAMBURGUESA, "Hamburguesa Dorada", "x1–x2 (Racha x2 / Bote PvP)", "golden_hamburguesa"),
                        DropInfo.link(ModItem.GOLDEN_COCA_COLA_3L, "Coca-Cola 3L Dorada", "x1 (Racha x2)", "golden_coca_cola_3l"),
                        DropInfo.link(ModItem.CAJA_MISTERIOSA_DRAFTEA, "Caja Misteriosa Draftea", "x1–x2 (Racha x3+ / Bote PvP)", "caja_misteriosa_draftea"),
                        DropInfo.link(ModItem.PIZZA_CROMICA, "Pizza Crómica", "x1–x2 (Racha x3+ / Bote PvP)", "pizza_cromica"),
                        DropInfo.link(ModItem.GOLDEN_CHOCOLATE_DEL_BIENESTAR, "Chocolate del Bienestar Dorado", "x2 (Racha x3)", "golden_chocolate_del_bienestar"),
                        DropInfo.link(ModItem.MANZANA_ESMERALDA, "Manzana Esmeralda", "x1–x2 (Racha x3+)", "manzana_esmeralda"),
                        DropInfo.link(ModItem.NAZITOTEM, "Nazitotem", "x1 (Racha x2–x3 / Bote PvP)", "nazitotem"),
                        DropInfo.link(ModItem.ISRATOTEM, "Isratotem", "x1 (Racha x2+ / Bote PvP)", "isratotem"),
                        DropInfo.link(ModItem.CUACKTOTEM, "Cuacktotem", "x1 (Racha x3+ / Bote PvP)", "cuacktotem"),
                        DropInfo.link(ModItem.TECLATOTEM, "Teclatotem", "x1 (Racha x3+)", "teclatotem"),
                        DropInfo.link(ModItem.SIXTOTEM, "Sixtotem", "x1 (Racha x4+ / Bote PvP)", "sixtotem"),
                        DropInfo.link(ModItem.LONTOTEM, "Lontotem", "x1 (Racha x4+ · Jackpot)", "lontotem")
                )
                .obtaining(ObtainingMethod.info(
                        "Ubicación en el Casino",
                        SlotRef.link(ModBlocks.RULETA_TODO_O_NADA, "draftea_tony_diaz"),
                        "Instalada bajo el candelabro central y en el ala Este de Draftea Tony Diaz."
                ))
                .related("draftea_tony_diaz", "Ver Casino Draftea Tony Diaz")
                .keywords("ruleta todo o nada casino apuesta doble bote pvp momos")
                .build());

        list.add(EncyclopediaEntry.builder("death_mural", "Mural de Muertes")
                .type("Tótem Histórico · Torre ADN")
                .category(EncyclopediaCategory.BLOCKS)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModBlocks.DEATH_MURAL)
                .description("Gran tótem publicitario colocado en la azotea de la Torre ADN. Muestra al instante las papeadas sufridas por Los MoMos, cuántas víctimas lleva cada jefe y coloca la cabeza del líder en muertes sobre el podio lateral.")
                .stats(
                        new StatInfo("Ubicación", "Azotea de la Torre del Lobby", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Métricas", "Muertes, racha vivo y bajas por jefe", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Trofeo", "Cabeza del #1 en el Podio", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Cómo consultarlo",
                        SlotRef.link(ModBlocks.DEATH_MURAL, "entity_pibble"),
                        "Haz clic derecho sobre cualquier parte del tótem junto al Waystone del Lobby para abrir el historial completo."
                ))
                .related("entity_pibble", "Ver Guía Pibble en el Lobby")
                .keywords("mural muertes leaderboard top papeados podio cabeza torre adn lobby totem")
                .build());

        list.add(EncyclopediaEntry.builder("amlo_statue", "Estatua de AMLO")
                .type("Altar de Invocación · Zócalo")
                .category(EncyclopediaCategory.BLOCKS, EncyclopediaCategory.MISC)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.AMLO_STATUE)
                .description("Monumento de cantera erigido en la explanada frontal de El Palacio Nacional, frente al asta bandera de la Plaza de la Constitución. Una vez que invocas a AMLO por primera vez, queda como estatua decorativa y responde \"Ya lo invocaste\".")
                .mystery(
                        "Pedestal ceremonial tallado en piedra gris en mitad del Zócalo de El Palacio Nacional.",
                        "Completa La Casa Blanca para desbloquear la Etapa IV o apúntale directamente con la Lupa."
                )
                .stats(
                        new StatInfo("Resistencia", "Indestructible"),
                        new StatInfo("Ubicación", "Plaza del Zócalo (Frente al Palacio)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Llave", "Cabecita de algodón", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Invoca a", "AMLO (Mini-Jefe, uso único)", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Despertar al Mini-Jefe", "Coloca una Cabecita de algodón sobre la estatua con todos los jugadores dentro de El Palacio Nacional para iniciar el duelo del Zócalo. Después pasa a ser decorativa.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Ubicación en el Zócalo",
                        SlotRef.link(ModItem.CABECITA_DE_ALGODON, "cabecita_de_algodon"),
                        "Sobre la plataforma central del Zócalo frente a la fachada principal de El Palacio Nacional."
                ))
                .related("entity_amlo", "Ver Mini-Jefe AMLO")
                .keywords("estatua amlo zocalo altar cabecita algodon palacio nacional invocar")
                .build());

        list.add(EncyclopediaEntry.builder("casilla_electoral", "Casilla Electoral")
                .type("Altar de Invocación · Patio Central")
                .category(EncyclopediaCategory.BLOCKS, EncyclopediaCategory.MISC)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.CASILLA_ELECTORAL)
                .description("Mampara oficial tricolor montada sobre cuatro patas metálicas con la leyenda electoral sobre mesa negra en el estrado Norte del Patio Central. Solo permite emitir sufragio cuando todos los jugadores están presentes en la dungeon y alguien presenta su INE.")
                .mystery(
                        "Módulo blanco plegable instalado bajo los arcos interiores de El Palacio Nacional.",
                        "Desbloquea la Etapa IV al vencer a Charlie Kirk o analízalo de cerca con la Lupa."
                )
                .stats(
                        new StatInfo("Resistencia", "Indestructible"),
                        new StatInfo("Ubicación", "Patio Central del Palacio", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Llave", "INE", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Invoca a", "Claudia Sheinbaum (Jefa Final)", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Invocar a Claudia Sheinbaum", "Haz clic derecho con la INE obtenida de AMLO para dar comienzo al combate definitivo de la cuarta etapa.", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Ubicación Interior",
                        SlotRef.link(ModItem.INE, "ine"),
                        "Frente al Gran Estrado Presidencial Norte dentro del Patio Central de El Palacio Nacional."
                ))
                .related("entity_claudia_sheinbaum", "Ver Jefa Final Claudia Sheinbaum")
                .keywords("casilla electoral mampara ine altar invocar claudia sheinbaum palacio nacional")
                .build());

        list.add(EncyclopediaEntry.builder("anti_glitch_block", "Bloque Glitch Anti")
                .type("Bloque Decorativo · Anti-Lon Terry")
                .category(EncyclopediaCategory.BLOCKS)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.ANTI_GLITCH_BLOCK)
                .description("Bloque corrupto decorativo de Anti-Lon Terry con franjas horizontales desfasadas en cian eléctrico, morado neón y aberración cromática. Sus ondas expansivas aparecen en el mundo cada múltiplo de 10 días desde la dirección del Spawn sin alterar permanentemente las construcciones.")
                .mystery(
                        "Anomalía digital cian-morado vinculada a la última etapa del códice.",
                        "Supera La Cisterna para desbloquear la etapa Anti-Lon Terry o analízalo con la Lupa."
                )
                .stats(
                        new StatInfo("Brillo propio", "Nivel 12 (Emisivo en oscuridad)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Herramienta", "Picable con Pico", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Aparición", "Onda cada múltiplo de 10 días", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Uso", "Decorativo (Creativo)", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Distorsión Animada", "Alterna franjas de error y destellos cian/morados en sus 6 caras visibles incluso en oscuridad total.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Onda Expansiva y Creativo",
                        SlotRef.of(ModBlocks.ANTI_GLITCH_BLOCK),
                        "Forma parte de la franja glitch de 8 bloques que recorre el Overworld cada múltiplo de 10 días. Disponible como bloque decorativo picable en la pestaña creativa del mod."
                ))
                .related("anti_error_core", "Ver Núcleo de Error Anti")
                .keywords("anti lon terry glitch bloque error cian morado decorativo picable etapa 6")
                .build());

        list.add(EncyclopediaEntry.builder("anti_error_core", "Núcleo de Error Anti")
                .type("Bloque Decorativo · Anti-Lon Terry")
                .category(EncyclopediaCategory.BLOCKS)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.ANTI_ERROR_CORE)
                .description("Núcleo luminoso blanco-cian rodeado por un marco morado corrupto y cortes de datos negros característicos del rostro y brazos de Anti-Lon Terry. Ideal para construcciones futuristas o salas temáticas.")
                .mystery(
                        "Núcleo incandescente digital encerrado en geometría morada inestable.",
                        "Desbloquea la etapa Anti-Lon Terry tras conquistar La Cisterna o apúntale con la Lupa."
                )
                .stats(
                        new StatInfo("Brillo propio", "Nivel 12 (Emisivo en oscuridad)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Herramienta", "Picable con Pico", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Aparición", "Onda cada múltiplo de 10 días", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Uso", "Decorativo (Creativo)", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Núcleo Parpadeante", "Pulsa entre blanco intenso y cian neón con desgarros horizontales animados.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Onda Expansiva y Creativo",
                        SlotRef.of(ModBlocks.ANTI_ERROR_CORE),
                        "Aparece dentro de la onda de choque cada 10 días y está disponible como bloque decorativo picable en el inventario creativo."
                ))
                .related("anti_corrupted_void", "Ver Vacío Corrupto Anti")
                .keywords("anti lon terry nucleo error core blanco cian morado decorativo picable")
                .build());

        list.add(EncyclopediaEntry.builder("anti_corrupted_void", "Vacío Corrupto Anti")
                .type("Bloque Decorativo · Anti-Lon Terry")
                .category(EncyclopediaCategory.BLOCKS)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.ANTI_CORRUPTED_VOID)
                .description("Bloque de oscuridad profunda índigo con fragmentos morados de datos rotos y chispas cian de interferencia que contrastan con los núcleos brillantes durante las ondas de Anti-Lon Terry.")
                .mystery(
                        "Textura oscura de datos faltantes salpicada de estática púrpura y cian.",
                        "Completa La Cisterna para abrir la etapa final o regístralo con la Lupa."
                )
                .stats(
                        new StatInfo("Brillo propio", "Nivel 12 (Emisivo en oscuridad)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Herramienta", "Picable con Pico", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Aparición", "Onda cada múltiplo de 10 días", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Uso", "Decorativo (Creativo)", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Estática del Vacío", "Las teselas púrpuras y destellos digitales saltan aleatoriamente de posición sin pérdida de contraste nocturno.", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Onda Expansiva y Creativo",
                        SlotRef.of(ModBlocks.ANTI_CORRUPTED_VOID),
                        "Complementa los bloques de error en las ondas cada múltiplo de 10 días y se puede construir libremente desde el menú creativo."
                ))
                .related("anti_glitch_block", "Ver Bloque Glitch Anti")
                .keywords("anti lon terry vacio corrupto void negro morado cian error decorativo picable")
                .build());

        list.add(EncyclopediaEntry.builder("anti_force_field", "Campo de Fuerza Dimensional")
                .type("Barrera Unidireccional · Zona Anti")
                .category(EncyclopediaCategory.BLOCKS)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.ANTI_FORCE_FIELD)
                .description("Domo de energía dorada hexagonal que sella el perímetro y el techo de la Explanada Principal durante las rondas en Zona Anti. De lejos ni se ve y nomás brilla el tramo cercano cuando te arrimas al borde (<= 8.5 bloques). Se apaga durante los descansos de 8 minutos entre rondas y deja pasar flechas y proyectiles.")
                .mystery(
                        "Barrera invisible de contención que rodea los límites de la última arena en El End.",
                        "Supera La Cisterna y entra a la Explanada Principal de Zona Anti o analízala con la Lupa."
                )
                .stats(
                        new StatInfo("Visibilidad", "Solo al acercarse (<8.5 bloques)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Acceso", "Unidireccional (Entrar sí, salir en ronda no)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Proyectiles", "Flechas y tiros atraviesan libre", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Antiteleport", "Bloquea Perlas y Fruta Coral", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Glitch", "Inmune a las ondas de Anti Lon Terry", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Contención Unidireccional", "Impide salir o caer al vacío durante combate activo, pero deja entrar a rezagados y se deshabilita en los descansos de 8 minutos.", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new EffectInfo("Paso de Proyectiles", "Las flechas, tridentes y demás proyectiles atraviesan la barrera sin trabarse, clave para pegarle a Distancia en Fase 3.", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new EffectInfo("Inmunidad Glitch", "Las ondas expansivas corruptas de Anti Lon Terry nunca sobrescriben este campo de fuerza.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Zona Anti y Creativo",
                        SlotRef.link(ModBlocks.ANTI_FORCE_FIELD, "anti_lon_terry_dungeon"),
                        "Se activa automáticamente alrededor de la Explanada Principal en Zona Anti (El End) mientras dura cada fase. Disponible también en Creativo."
                ))
                .related("anti_lon_terry_dungeon", "Ver Dungeon Zona Anti")
                .keywords("campo fuerza dimensional barrera invisible anti lon terry zona anti explanada hexagono proyectiles")
                .build());
    }

    private static void registerEntities(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("entity_pibble", "Pibble")
                .type("Primer Aliado · NPC Principal")
                .category(EncyclopediaCategory.ENTITIES)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.PIBBLE_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.PIBBLE,
                        94.0F, 25.0F, 0.36F, 0.0F, 6.0F, false
                ))
                .description("Compa chiquito que flota en la cima de la Torre del Lobby apenas Los MoMos entran al mundo. Es el primero con quien hay que platicar para agarrar el hilo de la historia, sabe lo básico de los glitches raros del mundo y te sigue si se lo pides.")
                .mystery(
                        "Alguien pequeño anda flotando tranquilo arriba en la Torre del Lobby.",
                        "Lo ves nada más aparecer en la azotea del Lobby, frente al Waystone central."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.PIBBLE, List.of(
                        new StatInfo("Actitud", "Aliado Inmortal", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Ubicación", "Azotea del Lobby", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Interacción", "Clic derecho -> Menú", EncyclopediaEntry.GOLD_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Levitación de Hada", "Flota en el aire a la altura del pecho mirando hacia ti.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Compañero de Viaje", "Pídele que te siga, espere en un sitio o vuelva al Lobby.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.of(ModItem.PIBBLE_SPAWN_EGG),
                        "Espera frente al punto de aparición en la cima de la Torre del Lobby (también recuperable con /lobby pibble)."
                ))
                .keywords("pibble aliado npc lobby hada guia perro companero momos")
                .build());

        list.add(EncyclopediaEntry.builder("entity_valii_uwu", "Valii Uwu")
                .type("Hada compañera única")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.EPIC)
                .icon(Items.PINK_PETALS)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.VALII_UWU,
                        94.0F, 25.0F, 0.36F, 0.0F, 6.0F, false
                ))
                .description("Hada única del Lobby que se presenta justo después de platicar con Pibble. Te tira paro peleando de cerca o aventando magia a distancia, puedes pedirle que te siga, espere, pasee o se regrese al Lobby, y si llega a caer en pelea vuelve allá arriba.")
                .mystery(
                        "Un hada miniatura aguarda flotando junto al refugio inicial del Lobby.",
                        "Se presenta contigo después de hablar primero con Pibble en la azotea."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.VALII_UWU, List.of(
                        new StatInfo("Actitud", "Aliada única y defensiva", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Magia a distancia", "8 HP con chispas Hello Kitty", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Reaparición", "Torre del Lobby al morir", EncyclopediaEntry.GOLD_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Compañera de combate", "Con clic derecho puedes indicarle que te siga, espere, pasee por el área o regrese al Lobby.", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new EffectInfo("Magia a distancia", "Cuando detecta enemigos lejos dispara proyectiles mágicos de ocho puntos de daño que liberan partículas de Hello Kitty al impactar.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Vínculo único", "Solo existe una Valii Uwu por mundo; regenera salud fuera de combate y vuelve al Lobby si cae.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.of(Items.PINK_PETALS),
                        "Nace en la cima de la Torre del Lobby junto a Pibble y regresa allí si llega a caer en batalla."
                ))
                .related("entity_pibble", "Ver Guía Pibble en el Lobby")
                .keywords("valii uwu hada fairy aliada lobby unica companera")
                .build());

        list.add(EncyclopediaEntry.builder("entity_jefri_penstein", "Jefri Penstein")
                .type("Jefe Final · Entidad")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.JEFRI_MAILBOX)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.JEFRI_PENSTEIN,
                        50.0F, 13.0F, 1.05F, 22.0F, 8.0F, true
                ))
                .description("El dueño de Isla Penstein y el primer jefe pesado que se topan Los MoMos. No habla mucho, nada más llega a soltar vergazos y si baja vida entra en su Modo Diablo. Trae consigo el primer objeto especial con sello TOP 1: Milofans.")
                .mystery(
                        "El patrón de la isla en medio del océano profundo.",
                        "Sigue la historia con Pibble/Valii/Roque en el Lobby, consigue el mapa con Netanyahu en una aldea israelita y mete una Orden de arresto al Buzón de Jefri."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.JEFRI_PENSTEIN, List.of(
                        new StatInfo("Peligro", "Jefe Final", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Fases", "Normal / Modo Diablo", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Modo Diablo", "Segunda fase agresiva donde su cuerpo brilla en rojo. Usa el botón de arriba para ver cómo luce.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("Cómo invocarlo", "Usa una Orden de Arresto en el Buzón de Jefri de la isla.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.MILOFANS, "Milofans", "100% (x1) — Objeto Especial con sello TOP 1.", "milofans"),
                        DropInfo.link(ModItem.JOSE_TORRES_ACCORDION, "Acordeón de José Torres", "100% (x1) — Llave para la Etapa II.", "jose_torres_accordion"),
                        DropInfo.link(ModItem.JOTWILS_UPGRADE_SMITHING_TEMPLATE, "Plantilla Jotwils", "100% (x1) — Molde de herrería para forjar el set Escarlata Jotwils.", "jotwils_upgrade_smithing_template")
                )
                .obtaining(ObtainingMethod.info(
                        "Invocación",
                        SlotRef.link(ModItem.ARREST_WARRANT, "arrest_warrant"),
                        "Lleva una Orden de Arresto al Buzón de Jefri en la entrada de la mansión de Isla Penstein."
                ))
                .related("jefri_mailbox", "Ver Buzón de Jefri")
                .keywords("jefri penstein boss jefe devil modo diablo plantilla jotwils acordeon")
                .build());

        list.add(EncyclopediaEntry.builder("entity_jose_torres", "José Torres / Jhoseph towers")
                .type("Jefe Final · Entidad")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.JOSE_TORRES_ACCORDION)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.JOSE_TORRES,
                        50.0F, 13.0F, 1.05F, 22.0F, 8.0F, true, "Jhoseph Towers"
                ))
                .description("El jefe final invocado en el Cassete de Podcast del Escenario del Podcast con el Acordeon de José Torres. Desata un frío letal (mucho peor en Fase 2 como Jhoseph towers) que castiga duramente el set de Escarlata normal 4/4; su counter directo es el set Escarlata Jotwils.")
                .mystery(
                        "Segundo gran objetivo: una figura rodeada de lujos que solo se revela tras completar Isla Penstein o examinarlo con la Lupa.",
                        "Supera Isla Penstein para habilitar la Etapa II, forja Escarlata Jotwils y lleva el Acordeon de José Torres al Cassete de Podcast."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.JOSE_TORRES, List.of(
                        new StatInfo("Fase 1", "José Torres (Traje Negro/Dorado)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Fase 2", "Jhoseph towers (Blanco + Frío Extremo)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Bola de Hielo Ráfaga", "5.0 - 6.0 corazones + Congelación", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Una Bola de Hielo", "10 - 11.5 corazones + Área Hielo Fase 2", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Counter Directo", "Set Escarlata Jotwils (+10% Espada)", EncyclopediaEntry.GREEN_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("1. Zombies", "Invoca de 3 a 6 zombies con partículas del virus T. En Fase 2 tienen Fuerza I y pueden aparecer equipados.", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new EffectInfo("2. Dialecto", "Flota muy alto elevando a los jugadores con él, los empuja provocando mucho daño y congelamiento.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("3. La Bola de Hielo Ráfaga", "Dispara ráfagas de Bolas de Hielo que aplican Lentitud y Congelación extrema. En Fase 2 congela el suelo en área (radio 2).", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("4. Una Bola de Hielo", "Carga una gigantesca bola de hielo y la lanza causando daño y congelación masivos. En Fase 2 amplía enormemente la conversión de hielo y nieve del terreno (radio 11 con núcleo de Hielo Azul).", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new EffectInfo("Fase 2: Jhoseph towers y Aura Gélida", "Al 50% de vida viste su traje blanco, empuja violentamente a quienes se acerquen (6.25 corazones) e intensifica su aura letal de congelamiento.", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new EffectInfo("Desventaja: Escarlata Normal 4/4", "Llevar el set completo de Escarlata normal conduce el frío subcero, acelera el congelamiento e inflige Lentitud, Fatiga al picar y daño gélido mortal. Usa Escarlata Jotwils 4/4 para inmunidad total.", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.GTA6_FISICO, "GTA6 en físico", "100% (x1) — Objeto Especial con sello TOP 1.", "gta6_fisico"),
                        DropInfo.link(ModItem.ICE_BALL, "Bola de Hielo", "x16–24 (100%)", "ice_ball"),
                        DropInfo.link(ModItem.LONTOTEM, "Lontotem", "x1 (100%)", "lontotem"),
                        DropInfo.link(ModItem.CUACKTOTEM, "Cuacktotem", "x1 (100%)", "cuacktotem"),
                        DropInfo.link(ModItem.SCARLET_INGOT, "Lingote de Escarlata", "x6–10 (100%)", "scarlet_ingot"),
                        DropInfo.link(ModItem.REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE, "Plantilla de Escarlata Refinada", "x1 (100%)", "refined_scarlet_upgrade_smithing_template")
                )
                .obtaining(ObtainingMethod.info(
                        "Invocación",
                        SlotRef.link(ModBlocks.PODCAST_CASSETTE, "podcast_cassette"),
                        "Haz clic derecho en el Cassete de Podcast sosteniendo el Acordeon de José Torres."
                ))
                .related("casa_jose_torres", "Ver Casa de José Torres")
                .keywords("jose torres jhoseph towers boss jefe final acordeon zombies dialecto bola hielo")
                .build());

        list.add(EncyclopediaEntry.builder("entity_gusgri", "Gusgri")
                .type("Secuaz de Media Distancia · Casa de José Torres")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.PODCAST_HEADPHONES)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.GUSGRI,
                        50.0F, 13.0F, 1.0F, 22.0F, 8.0F, false
                ))
                .description("Conductor de podcast con audífonos de estudio y chamarra negra que vigila el estudio y la mansión de José Torres. Mantiene media distancia y lanza ondas acústicas musicales que ralentizan.")
                .mystery(
                        "Voz de estudio equipada con audífonos en los pasillos de la segunda dungeon.",
                        "Supera Isla Penstein para desbloquear la Etapa II o apúntale en La Casa de José Torres con la Lupa."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.GUSGRI, List.of(
                        new StatInfo("Ataque", "Onda de Podcast (3.5 corazones + Lentitud)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Distancia", "Media (6.5–15.5 bloques)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Ubicación", "Casa de José Torres")
                )))
                .effects(
                        new EffectInfo("Onda Acústica", "Cada 3.3 s dispara una ráfaga sónica visible con notas musicales que aplica Lentitud I (2.5 s).", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.PODCAST_HEADPHONES, "Audífonos de Podcast", "x1 (7%)", "podcast_headphones"),
                        DropInfo.link(ModBlocks.PODCAST_MICROPHONE, "Micrófono de Podcast", "x1 (7%)", "podcast_microphone"),
                        DropInfo.link(ModItem.MANGO, "Mango", "x1–2 (32%)", "mango"),
                        DropInfo.link(ModItem.ICE_BALL, "Bola de Hielo", "x1 (17.5%)", "ice_ball"),
                        DropInfo.link(ModItem.FIRE_BALL, "FireBall", "x1 (17.5%)", "fire_ball")
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(ModBlocks.PODCAST_CASSETTE, "casa_jose_torres"),
                        "Patrulla el Estudio de Podcast, vestíbulo y jardines de La Casa de José Torres."
                ))
                .related("casa_jose_torres", "Ver Casa de José Torres")
                .keywords("gusgri podcast audifonos microfono casa jose torres etapa 2")
                .build());

        list.add(EncyclopediaEntry.builder("entity_tia_kari", "Tía Kari")
                .type("Secuaz de Soporte · Casa de José Torres")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.MEXICO_GREEN_SHIRT)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.TIA_KARI,
                        50.0F, 13.0F, 1.0F, 22.0F, 8.0F, false
                ))
                .description("Habitante de blusa verde de México que combate cuerpo a cuerpo con fuerte empuje. Cada pocos segundos lanza un regaño en área que debilita al jugador y acelera a sus compañeros cercanos.")
                .mystery(
                        "Defensora de blusa verde en la segunda gran mansión.",
                        "Desbloquea Etapa II tras vencer a Jefri Penstein o examínala con la Lupa."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.TIA_KARI, List.of(
                        new StatInfo("Especial", "Regaño (Debilidad I / Vel. I)", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Rol", "Cuerpo a cuerpo + Soporte", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Ubicación", "Casa de José Torres")
                )))
                .effects(
                        new EffectInfo("Regaño de Tía", "Cada 9 s aplica Debilidad I (4 s) a jugadores cercanos y Velocidad I (4 s) a aliados en 10 bloques.", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.MEXICO_GREEN_SHIRT, "Playera Verde de México", "x1 (8%)", "mexico_green_shirt"),
                        DropInfo.link(ModItem.MANGO, "Mango", "x1–2 (35%)", "mango"),
                        DropInfo.link(ModItem.ICE_BALL, "Bola de Hielo", "x1 (17.5%)", "ice_ball"),
                        DropInfo.link(ModItem.FIRE_BALL, "FireBall", "x1 (17.5%)", "fire_ball")
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(ModBlocks.PODCAST_CASSETTE, "casa_jose_torres"),
                        "Patrulla la cocina, patio trasero y explanada de La Casa de José Torres."
                ))
                .related("casa_jose_torres", "Ver Casa de José Torres")
                .keywords("tia kari blusa verde mexico regano casa jose torres")
                .build());

        list.add(EncyclopediaEntry.builder("entity_carlita", "Carlita")
                .type("Escaramuzadora · Casa de José Torres")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.MEXICO_WHITE_SHIRT)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.CARLITA,
                        50.0F, 13.0F, 1.0F, 22.0F, 8.0F, false
                ))
                .description("Escaramuzadora rápida con camisa blanca tricolor y jeans que lanza mangos a media distancia y ataca velozmente cuerpo a cuerpo si te acercas demasiado.")
                .mystery(
                        "Combatiente ágil de camisa blanca escondida en la segunda etapa.",
                        "Completa Isla Penstein para habilitar Etapa II o escanéala con la Lupa."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.CARLITA, List.of(
                        new StatInfo("Proyectil", "Mango (3.5 corazones)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Estilo", "Híbrida rápida", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Ubicación", "Casa de José Torres")
                )))
                .effects(
                        new EffectInfo("Lanzamiento de Mango", "Si estás entre 6 y 16 bloques dispara un Mango cada 3.5 s antes de entrar cuerpo a cuerpo.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.MEXICO_WHITE_SHIRT, "Playera Blanca de México", "x1 (8%)", "mexico_white_shirt"),
                        DropInfo.link(ModItem.MANGO, "Mango", "x1–2 (55%)", "mango"),
                        DropInfo.link(ModItem.ICE_BALL, "Bola de Hielo", "x1 (17.5%)", "ice_ball"),
                        DropInfo.link(ModItem.FIRE_BALL, "FireBall", "x1 (17.5%)", "fire_ball")
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(ModBlocks.PODCAST_CASSETTE, "casa_jose_torres"),
                        "Patrulla los jardines, comedor, alberca y segundo piso de La Casa de José Torres."
                ))
                .related("casa_jose_torres", "Ver Casa de José Torres")
                .keywords("carlita camisa blanca mexico mango casa jose torres")
                .build());

        list.add(EncyclopediaEntry.builder("entity_grupo_firme", "Grupo Firme")
                .type("Luchador Pesado · Casa de José Torres")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.GRUPO_FIRME_HAT)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.GRUPO_FIRME,
                        50.0F, 13.0F, 1.0F, 22.0F, 8.0F, false
                ))
                .description("Luchador resistente con sombrero negro norteño y micrófono. Golpea duro cuerpo a cuerpo y desata un grito de concierto expansivo que empuja a los jugadores alrededor.")
                .mystery(
                        "Músico con tejana negra y micrófono que defiende la mansión de José Torres.",
                        "Avanza a la Etapa II venciendo a Jefri Penstein o analízalo con la Lupa."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.GRUPO_FIRME, List.of(
                        new StatInfo("Especial", "Grito de Concierto (4 corazones)", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Estilo", "Tanque pesado / Empuje", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Ubicación", "Casa de José Torres")
                )))
                .effects(
                        new EffectInfo("Grito de Concierto", "Cada 10 s emite una onda sonora en radio de 5.2 bloques con daño y fuerte empuje sin dañar la mansión.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.GRUPO_FIRME_HAT, "Sombrero de Grupo Firme", "x1 (8%)", "grupo_firme_hat"),
                        DropInfo.link(ModBlocks.PODCAST_MICROPHONE, "Micrófono de Podcast", "x1 (5%)", "podcast_microphone"),
                        DropInfo.link(ModItem.KILO_DE_TORTILLAS, "Kilo de Tortillas", "x1 (8%)", "kilo_de_tortillas"),
                        DropInfo.link(ModItem.MANGO, "Mango", "x1–2 (32%)", "mango"),
                        DropInfo.link(ModItem.ICE_BALL, "Bola de Hielo", "x1 (17.5%)", "ice_ball"),
                        DropInfo.link(ModItem.FIRE_BALL, "FireBall", "x1 (17.5%)", "fire_ball")
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(ModBlocks.PODCAST_CASSETTE, "casa_jose_torres"),
                        "Patrulla la explanada, bar VIP, glorieta y piscina de La Casa de José Torres."
                ))
                .related("casa_jose_torres", "Ver Casa de José Torres")
                .keywords("grupo firme sombrero tejana microfono concierto casa jose torres")
                .build());

        list.add(EncyclopediaEntry.builder("entity_charlie_kirk", "Charlie Kirk")
                .type("Jefe de la Casa Blanca · Entidad")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.WHITE_HOUSE_MAILBOX)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.CHARLIE_KIRK,
                        50.0F, 13.0F, 1.05F, 22.0F, 8.0F, false
                ))
                .description("Jefe de La Casa Blanca. En Fase 1 suelta rondas cada 6.75 s y en Fase 2 sube a 11 s junto a Donald Trump, mientras el Efecto Epstein tiene su propio enfriamiento largo (24 s) para que sí dé chance pegarle. Suelta el objeto especial Pormhub.")
                .mystery(
                        "Orador bien protegido tras las rejas de La Casa Blanca.",
                        "Vence a José Torres para destrabar Etapa III, consigue el mapa con Netanyahu en la aldea y mete el Permiso para portar armas en el buzón Sur."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.CHARLIE_KIRK, List.of(
                        new StatInfo("Cadencia Fase 1 / 2", "6.75 s / 11.0 s", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Cooldown Efecto Epstein", "24.0 s entre usos", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Fase 2", "Modo Trump (50% HP)", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Refuerzo Fase 2", "Invoca a Donald Trump", EncyclopediaEntry.RED_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Círculo de Armas y Telequinesis", "Alterna ráfagas de rifles/bazookas en 360° y el Efecto Epstein, con pausas más claras entre ataques para poder acercarse a pegarle.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Segunda Fase con Donald Trump", "Al 50% de vida entra a pelear con Donald Trump y sube su cooldown a 11 segundos; Charlie no cae hasta bajar primero a Trump.", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new EffectInfo("Cómo invocarlo", "Usa el Permiso para portar armas en el Buzón de la Casa Blanca de la entrada Sur.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.PORMHUB, "Pormhub", "100% (x1) — Objeto Especial con sello TOP 1.", "pormhub"),
                        DropInfo.link(ModItem.SALARIO_IMPERIAL_UPGRADE_SMITHING_TEMPLATE, "Plantilla de Salario Imperial", "Botín garantizado para avanzar de etapa", "salario_imperial_upgrade_smithing_template"),
                        DropInfo.link(ModItem.SCARLET_INGOT, "Lingote de Escarlata", "Ocho a doce lingotes garantizados", "scarlet_ingot"),
                        DropInfo.link(ModItem.DOLAR_ESTADOUNIDENSE, "Dólar Estadounidense", "Divisa verde para comerciar con Maduro", "dolar_estadounidense"),
                        DropInfo.link(ModItem.BOLIVAR_VENEZOLANO, "Bolívar Venezolano", "Billetes naranjas para conseguir Salariado Mínimo", "bolivar_venezolano"),
                        DropInfo.link(ModItem.HAMBURGUESA, "Hamburguesa", "Alimento con Fuerza I", "hamburguesa"),
                        DropInfo.link(ModItem.TONY_COIN, "Tony Coin", "Doce a veinte monedas garantizadas", "tony_coin"),
                        DropInfo.link(ModItem.LONTOTEM, "Lontotem", "Tótem garantizado", "lontotem"),
                        DropInfo.link(ModItem.CABECITA_DE_ALGODON, "Cabecita de algodón", "Llave garantizada para el Palacio Nacional", "cabecita_de_algodon")
                )
                .obtaining(ObtainingMethod.info(
                        "Invocación",
                        SlotRef.link(ModBlocks.WHITE_HOUSE_MAILBOX, "white_house_mailbox"),
                        "Deposita un Permiso para portar armas en el Buzón de la Casa Blanca y entra al Salón de Conferencias."
                ))
                .related("entity_donald_trump", "Ver Subjefe Donald Trump")
                .keywords("charlie kirk jefe boss casa blanca white house conferencia permiso armas trump modo trump")
                .build());

        list.add(EncyclopediaEntry.builder("entity_donald_trump", "Donald Trump")
                .type("Subjefe de La Casa Blanca · Entidad")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.DONALD_TRUMP_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.DONALD_TRUMP,
                        50.0F, 13.0F, 1.05F, -20.0F, 8.0F, false
                ))
                .description("Subjefe de corbata roja invocado por Charlie Kirk al comenzar el Modo Trump. Toma la iniciativa ofensiva con 3 ataques especiales seguidos mientras Charlie ataca a mitad de ritmo.")
                .mystery(
                        "Figura presidencial de respaldo en La Casa Blanca. No aparece listado hasta que alcances la Etapa III o lo analices con la Lupa.",
                        "Completa Casa de José Torres para abrir Etapa III y lleva a Charlie Kirk por debajo del 50% de vida."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.DONALD_TRUMP, List.of(
                        new StatInfo("Estilo", "Solo Ataques Especiales", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Cadencia", "2.4 s entre especiales", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Rol", "Subjefe en Modo Trump", EncyclopediaEntry.CYAN_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("1. Muro Fronterizo", "Alza temporalmente un muro de ladrillo y rejas frente a los jugadores aplicando empuje, Lentitud y daño físico/mágico.", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new EffectInfo("2. Acabar con el Narco", "Marca múltiples zonas láser en el piso y detona bombardeos tácticos sin romper bloques.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("3. Arancel del Cien por Ciento", "Lanza ráfagas doradas dirigidas que infligen Debilidad y Lentitud en cada impacto.", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.SCARLET_INGOT, "Lingote de Escarlata", "x4–7 (100%)", "scarlet_ingot"),
                        DropInfo.link(ModItem.TONY_COIN, "Tony Coin", "x6–10 (100%)", "tony_coin")
                )
                .obtaining(ObtainingMethod.info(
                        "Aparición en Combate",
                        SlotRef.link(ModBlocks.WHITE_HOUSE_MAILBOX, "entity_charlie_kirk"),
                        "Es invocado automáticamente por Charlie Kirk al activar el Modo Trump dentro del Salón de Conferencias."
                ))
                .related("entity_charlie_kirk", "Ver Jefe Charlie Kirk")
                .keywords("donald trump subjefe corbata roja casa blanca muro fronterizo narco arancel charlie kirk modo trump")
                .build());

        list.add(EncyclopediaEntry.builder("entity_white_house_guard_pistol", "Agente de Seguridad (Pistola)")
                .type("Guardia de La Casa Blanca · Entidad")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.GUARD_BULLET)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.WHITE_HOUSE_GUARD_PISTOL,
                        50.0F, 13.0F, 1.05F, 22.0F, 8.0F, false
                ))
                .description("Agente del Servicio Secreto que patrulla los jardines e interiores de La Casa Blanca manteniendo distancia media y disparando con pistola.")
                .mystery(
                        "Escolta armado con pistola que protege los accesos de La Casa Blanca. Se revela al alcanzar la Etapa III.",
                        "Supera Casa de José Torres para abrir Etapa III o examínalo en los jardines con la Lupa."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.WHITE_HOUSE_GUARD_PISTOL, List.of(
                        new StatInfo("Arma", "Pistola Táctica (4 s)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Ubicación", "Jardines y Alas", EncyclopediaEntry.GOLD_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(ModBlocks.WHITE_HOUSE_MAILBOX, "casa_blanca"),
                        "Patrulla el perímetro exterior y las salas de La Casa Blanca."
                ))
                .related("casa_blanca", "Ver La Casa Blanca")
                .keywords("agente seguridad guardia pistola casa blanca servicio secreto")
                .build());

        list.add(EncyclopediaEntry.builder("entity_white_house_guard_rifle", "Agente de Seguridad (Rifle de Asalto)")
                .type("Guardia de La Casa Blanca · Entidad")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.GUARD_BULLET)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.WHITE_HOUSE_GUARD_RIFLE,
                        50.0F, 13.0F, 1.05F, -18.0F, 8.0F, false
                ))
                .description("Tirador de élite en La Casa Blanca que suelta ráfagas rápidas de 4 balas para presionar a cualquier intruso en los jardines.")
                .mystery(
                        "Escolta con arma automática dentro del perímetro presidencial. Se desbloquea en la Etapa III.",
                        "Completa Casa de José Torres o apúntale desde lejos con la Lupa."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.WHITE_HOUSE_GUARD_RIFLE, List.of(
                        new StatInfo("Arma", "Rifle Ráfaga x4", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Ubicación", "La Casa Blanca", EncyclopediaEntry.GOLD_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(ModBlocks.WHITE_HOUSE_MAILBOX, "casa_blanca"),
                        "Patrulla las entradas, jardines y pasillos de La Casa Blanca."
                ))
                .related("casa_blanca", "Ver La Casa Blanca")
                .keywords("agente seguridad guardia rifle asalto rafaga casa blanca")
                .build());

        list.add(EncyclopediaEntry.builder("entity_white_house_guard_bazooka", "Agente de Seguridad (Bazooka)")
                .type("Guardia Pesado · La Casa Blanca")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.GUARD_ROCKET)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.WHITE_HOUSE_GUARD_BAZOOKA,
                        50.0F, 13.0F, 1.05F, 18.0F, 8.0F, false
                ))
                .description("Especialista pesado del Servicio Secreto que dispara cohetes explosivos en área sin destruir bloques del edificio.")
                .mystery(
                        "Unidad pesada explosiva asignada a defender el complejo presidencial.",
                        "Se revela en la Enciclopedia al pasar a la Etapa III o tras analizarlo con la Lupa."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.WHITE_HOUSE_GUARD_BAZOOKA, List.of(
                        new StatInfo("Arma", "Bazooka (cohete c/20 s)", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Daño en área", "Radio 4.2 bloques", EncyclopediaEntry.GOLD_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(ModBlocks.WHITE_HOUSE_MAILBOX, "casa_blanca"),
                        "Patrulla en menor número junto al resto de guardias de La Casa Blanca."
                ))
                .related("casa_blanca", "Ver La Casa Blanca")
                .keywords("agente seguridad guardia bazooka cohete explosion casa blanca")
                .build());

        list.add(EncyclopediaEntry.builder("entity_palacio_abanderado", "Militante de Morena")
                .type("Vanguardia del Zócalo")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.PALACIO_ABANDERADO_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.PALACIO_ABANDERADO,
                        50.0F, 13.0F, 1.05F, 22.0F, 8.0F, false
                ))
                .description("Simpatizante con playera blanca y bandera ondeante en mano. Embiste velozmente con el asta para ralentizarte y agita su estandarte en mitin para dar Velocidad y Fuerza a sus compañeros cercanos.")
                .mystery(
                        "Manifestante ágil que patrulla el Zócalo y las galerías del Palacio Nacional portando una bandera blanca.",
                        "Desbloquea El Palacio Nacional o analízalo con la Lupa."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.PALACIO_ABANDERADO, List.of(
                        new StatInfo("Ataque especial", "Embestida de asta con once de daño", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Soporte", "Arenga con Velocidad y Fuerza", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Ubicación", "El Palacio Nacional", EncyclopediaEntry.CYAN_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Embestida con bandera", "Se lanza desde media distancia clavando el asta e infligiendo once de daño con Lentitud breve.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("Arenga de mitin", "Alza su bandera para dar Velocidad I y Fuerza I a los aliados cercanos del Palacio.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.CHOCOLATE_DEL_BIENESTAR, "Chocolate del Bienestar", "Probabilidad de veinticinco por ciento", "chocolate_del_bienestar"),
                        DropInfo.link(ModItem.TONY_COIN, "Tony Coin", "Una a dos monedas con veintidós por ciento", "tony_coin")
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(ModBlocks.AMLO_STATUE, "palacio_nacional"),
                        "Patrulla la Plaza de la Constitución y las tres plantas de El Palacio Nacional."
                ))
                .related("palacio_nacional", "Ver El Palacio Nacional")
                .keywords("militante abanderado morena bandera blanca zocalo palacio nacional")
                .build());

        list.add(EncyclopediaEntry.builder("entity_palacio_servidor_nacion", "Servidor de la Nación")
                .type("Tirador del Palacio Nacional")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.PALACIO_SERVIDOR_NACION_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.PALACIO_SERVIDOR_NACION,
                        50.0F, 13.0F, 1.05F, -18.0F, 8.0F, false
                ))
                .description("Operador de chaleco guinda con portapapeles que mantiene distancia mientras arroja abanicos de Tarjetas del Bienestar. Con su auditoría aplica Fatiga Minera II, Debilidad y daño extra si ya estabas marcado con Luminiscencia.")
                .mystery(
                        "Enemigo a distancia vestido con chaleco guinda oficial en el complejo del Zócalo.",
                        "Alcanza El Palacio Nacional o apúntale desde lejos con la Lupa."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.PALACIO_SERVIDOR_NACION, List.of(
                        new StatInfo("Ataque", "Abanico de dos o tres tarjetas", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Habilidad", "Auditoría y censo", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Ubicación", "El Palacio Nacional", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Dispersión de becas", "Lanza abanicos de Tarjetas del Bienestar que marcan con Luminiscencia y ralentizan brevemente.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Censo y auditoría", "Levanta su portapapeles para aplicar Fatiga Minera II, Debilidad I y cuatro de daño mágico extra si ya brillabas.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.BIENESTAR_CARD, "Tarjeta del Banco del Bienestar", "Una o dos con cincuenta y cinco por ciento", "bienestar_card"),
                        DropInfo.link(ModItem.CHOCOLATE_DEL_BIENESTAR, "Chocolate del Bienestar", "Probabilidad de treinta por ciento", "chocolate_del_bienestar")
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(ModBlocks.CASILLA_ELECTORAL, "palacio_nacional"),
                        "Patrulla los accesos del Zócalo y las salas interiores de El Palacio Nacional."
                ))
                .related("palacio_nacional", "Ver El Palacio Nacional")
                .keywords("servidor nacion chaleco guinda censo tarjetas bienestar palacio nacional")
                .build());

        list.add(EncyclopediaEntry.builder("entity_palacio_vocero_mananera", "Vocero de la Mañanera")
                .type("Orador acústico del Palacio")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.PALACIO_VOCERO_MANANERA_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.PALACIO_VOCERO_MANANERA,
                        50.0F, 13.0F, 1.05F, 18.0F, 8.0F, false
                ))
                .description("Orador de traje oscuro, corbata guinda y megáfono presidencial. Dispara ondas acústicas que empujan e infligen daño mágico; al bajar de ochenta por ciento de salud alza su pizarra de Otros Datos reduciendo sesenta por ciento del daño y curándose.")
                .mystery(
                        "Presentador de conferencia que proyecta ondas sonoras desde el megáfono mientras defiende su postura.",
                        "Se revela en El Palacio Nacional o al examinarlo con la Lupa."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.PALACIO_VOCERO_MANANERA, List.of(
                        new StatInfo("Onda sonora", "Nueve puntos de daño mágico y empuje", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Defensa", "Otros Datos reduce sesenta por ciento del daño", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Ubicación", "El Palacio Nacional", EncyclopediaEntry.CYAN_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Onda matutina", "Onda viajera de megáfono que atraviesa el aire causando daño mágico y Lentitud I.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("Yo tengo otros datos", "Al bajar de ochenta por ciento de vida alza su gráfica por tres segundos y medio, reduciendo sesenta por ciento del daño, curando tres corazones y repeliendo golpes.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.BIENESTAR_CARD, "Tarjeta del Banco del Bienestar", "Una o dos con treinta por ciento", "bienestar_card"),
                        DropInfo.link(ModItem.TONY_COIN, "Tony Coin", "Una o dos con veintiocho por ciento", "tony_coin")
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(ModBlocks.AMLO_STATUE, "palacio_nacional"),
                        "Patrulla la explanada del Zócalo y las cámaras del Palacio Nacional."
                ))
                .related("palacio_nacional", "Ver El Palacio Nacional")
                .keywords("vocero mananera megafono otros datos grafica conferencia palacio nacional")
                .build());

        list.add(EncyclopediaEntry.builder("entity_palacio_granadero", "Granadero del Zócalo")
                .type("Tanque antidisturbios")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.PALACIO_GRANADERO_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.PALACIO_GRANADERO,
                        50.0F, 13.0F, 1.05F, -20.0F, 8.0F, false
                ))
                .description("Unidad pesada antidisturbios con casco de visor, tolete y enorme escudo frontal que bloquea cincuenta y cinco por ciento del daño de proyectiles frontales. Su embestida con escudo desactiva tu escudo y te lanza por los aires.")
                .mystery(
                        "Guardia blindado que resguarda las puertas de hierro y escalinatas del Palacio Nacional.",
                        "Avanza hacia El Palacio Nacional o escanéalo con la Lupa antes de atacarlo de frente."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.PALACIO_GRANADERO, List.of(
                        new StatInfo("Blindaje", "Once puntos de armadura y veinticuatro corazones", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Escudo frontal", "Mitiga cincuenta y cinco por ciento de proyectiles", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Especial", "Escudazo que rompe guardia", EncyclopediaEntry.RED_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Muro antidisturbios", "Su escudo frontal reduce cincuenta y cinco por ciento el daño de flechas y proyectiles por el frente.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Escudazo rompedor", "Carga y golpea en área frontal desactivando escudos con doce puntos y medio de daño.", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.CHOCOLATE_DEL_BIENESTAR, "Chocolate del Bienestar", "Probabilidad de treinta y cinco por ciento", "chocolate_del_bienestar"),
                        DropInfo.link(ModItem.TONY_COIN, "Tony Coin", "Una o dos monedas con veintidós por ciento", "tony_coin")
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(ModBlocks.CASILLA_ELECTORAL, "palacio_nacional"),
                        "Patrulla junto a los demás cuerpos de choque en el Zócalo y dentro de El Palacio Nacional."
                ))
                .related("palacio_nacional", "Ver El Palacio Nacional")
                .keywords("granadero escudo antidisturbios tolete zocalo palacio nacional tanque")
                .build());

        list.add(EncyclopediaEntry.builder("entity_amlo", "AMLO")
                .type("Minijefe del Zócalo")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.AMLO_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.AMLO,
                        50.0F, 13.0F, 1.05F, 22.0F, 8.0F, false
                ))
                .description("Guardián de la explanada del Zócalo vestido con traje oscuro y corbata guinda. Descarta golpes cuerpo a cuerpo y encadena cuatro ataques especiales de área, control de movimiento y proyectiles del Bienestar.")
                .mystery(
                        "Figura apostada frente a El Palacio Nacional bajo la bandera del Zócalo.",
                        "Derrota a Charlie Kirk para conseguir la Cabecita de algodón y colócala en la Estatua de AMLO."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.AMLO, List.of(
                        new StatInfo("Estilo", "Cuatro ataques especiales", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Ritmo", "Dos segundos entre técnicas", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Barra de jefe", "Amarillo dorado", EncyclopediaEntry.GOLD_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Ahí están las masacres", "Marca un círculo en el suelo donde te vio y hace caer ráfagas explosivas desde el cielo que dejan una grieta temporal de ocho segundos.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("Abrazos no balazos", "Extiende los brazos, atrae a los jugadores frontales hasta cincuenta bloques y los libera tras cinco segundos aplicando un efecto que fortalece a enemigos cercanos al golpear.", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new EffectInfo("Becas benito juárez", "Dispara Tarjetas del Banco del Bienestar en ráfagas dirigidas que frenan al objetivo con Luminiscencia.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Despensa del DIF", "Alza una gigantesca caja sobre su cabeza y lanza dos seguidas que explotan con gran fuerza sin destruir bloques.", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.INE, "INE", "Llave garantizada para la Casilla Electoral", "ine"),
                        DropInfo.link(ModItem.BIENESTAR_CARD, "Tarjeta del Banco del Bienestar", "Ocho a catorce unidades garantizadas", "bienestar_card"),
                        DropInfo.link(ModItem.CHOCOLATE_DEL_BIENESTAR, "Chocolate del Bienestar", "Cuatro a siete tabletas garantizadas", "chocolate_del_bienestar"),
                        DropInfo.link(ModItem.REFINED_SCARLET_INGOT, "Lingote Refinado de Escarlata", "Cuatro a siete lingotes garantizados", "refined_scarlet_ingot"),
                        DropInfo.link(ModItem.TONY_COIN, "Tony Coin", "Diez a dieciséis monedas garantizadas", "tony_coin")
                )
                .obtaining(ObtainingMethod.info(
                        "Invocación en el Zócalo",
                        SlotRef.link(ModBlocks.AMLO_STATUE, "amlo_statue"),
                        "Usa la Cabecita de algodón que suelta Charlie Kirk sobre la Estatua de AMLO frente a El Palacio Nacional."
                ))
                .related("entity_claudia_sheinbaum", "Ver Jefa Final Claudia Sheinbaum")
                .keywords("amlo mini jefe zocalo masacres abrazos no balazos je je becas bienestar despensa dif ine")
                .build());

        list.add(EncyclopediaEntry.builder("entity_claudia_sheinbaum", "Claudia Sheinbaum")
                .type("Jefa final del Palacio Nacional")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.CLAUDIA_SHEINBAUM_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.CLAUDIA_SHEINBAUM,
                        50.0F, 13.0F, 1.05F, -18.0F, 8.0F, false
                ))
                .description("Jefa final de El Palacio Nacional en el Patio Central. Controla la sala con seis ataques especiales bastante espaciados para meterle daño entre cada técnica. Guardaba la Moto de Roque con sello TOP 1.")
                .mystery(
                        "Mandataria que aguarda en el Patio Central interior detrás de las puertas del palacio.",
                        "Obtén la INE derrotando a AMLO en el Zócalo y úsala en la Casilla Electoral interior."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.CLAUDIA_SHEINBAUM, List.of(
                        new StatInfo("Estilo", "Seis ataques especiales", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Ritmo", "5.25 segundos entre técnicas", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Barra de jefe", "Verde presidencial", EncyclopediaEntry.GREEN_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("No voy a responder a eso", "Señala al jugador más cercano y lanza un empuje sónico frontal con cono y onda de choque que lo avienta contra las paredes del patio.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("Estamos hablando de fútbol", "Dispara una ráfaga de balones de fútbol predictivos y azota una carpeta gigante que libera ondas sísmicas saltables por toda la arena.", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new EffectInfo("Voy a abrir una carpeta de investigación", "Abre un vórtice gravitatorio que levita a todos antes de azotarlos contra el suelo mientras invoca refuerzos en el patio.", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new EffectInfo("Eeehh...", "Lanza tres descargas rápidas en abanico de Tarjetas del Bienestar a media y larga distancia.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Six Seven", "Coloca sellos guinda circulares bajo cada jugador que se telegrafían en el suelo antes de detonar.", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new EffectInfo("Yo escondí a Debani", "Ejecuta un paso relámpago de flanqueo seguido de un barrido circular de carpeta rompe-escudos.", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.MOTO_DE_ROQUE, "Moto de Roque", "100% (x1) — Objeto Especial con sello TOP 1.", "moto_de_roque"),
                        DropInfo.link(ModItem.ANORITA_UPGRADE_SMITHING_TEMPLATE, "Plantilla de Anorita", "Botín garantizado para avanzar a La Cisterna", "anorita_upgrade_smithing_template"),
                        DropInfo.link(ModItem.LONTOTEM, "Lontotem", "Tótem garantizado", "lontotem"),
                        DropInfo.link(ModItem.SOCCER_BALL, "Balón de Fútbol", "Llave garantizada para La Cisterna", "soccer_ball"),
                        DropInfo.link(ModItem.REFINED_SCARLET_INGOT, "Lingote Refinado de Escarlata", "Ocho a doce lingotes garantizados", "refined_scarlet_ingot"),
                        DropInfo.link(ModItem.SCARLET_INGOT, "Lingote de Escarlata", "Diez a catorce lingotes garantizados", "scarlet_ingot"),
                        DropInfo.link(ModItem.BIENESTAR_CARD, "Tarjeta del Banco del Bienestar", "Doce a dieciocho unidades garantizadas", "bienestar_card"),
                        DropInfo.link(ModItem.CHOCOLATE_DEL_BIENESTAR, "Chocolate del Bienestar", "Seis a diez tabletas garantizadas", "chocolate_del_bienestar"),
                        DropInfo.link(ModItem.TONY_COIN, "Tony Coin", "Dieciséis a veinticuatro monedas garantizadas", "tony_coin")
                )
                .obtaining(ObtainingMethod.info(
                        "Invocación en el Patio Central",
                        SlotRef.link(ModBlocks.CASILLA_ELECTORAL, "casilla_electoral"),
                        "Usa la INE obtenida de AMLO sobre la Casilla Electoral ubicada al norte del Patio Central."
                ))
                .related("palacio_nacional", "Ver El Palacio Nacional")
                .keywords("claudia sheinbaum jefa final palacio nacional no voy a responder futbol carpeta investigacion eeehh six seven yo escondi a debani ine anorita")
                .build());

        list.add(EncyclopediaEntry.builder("entity_nina_fubolita", "La Niña Futbolista")
                .type("Mini-Jefe de Superficie · Entidad")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.SOCCER_BALL)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.NINA_FUBOLITA,
                        50.0F, 13.0F, 1.0F, 22.0F, 8.0F, false
                ))
                .description("Mini-jefe de blusa blanca y pantalón negro que aparece en la cancha de fútbol de La Cisterna la primera vez que colocas allí el Balón de Fútbol obtenido de Claudia Sheinbaum.")
                .mystery(
                        "Rivales menores en una cancha escondida entre la niebla del bosque.",
                        "Llega a la Etapa V (La Cisterna) o apúntale en la cancha con la Lupa."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.NINA_FUBOLITA, List.of(
                        new StatInfo("Peligro", "Mini-Jefe de Cancha", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Ataque", "Pelotazo (10.5 HP)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Ubicación", "Cancha de La Cisterna", EncyclopediaEntry.GOLD_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Revelar Compuerta", "Al caer revela la Tapa Azul de 3x3 en el centro de la cancha para entrar a La Cisterna.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.ABYSS_SCROLL, "Ubicación de Debani", "x1 (100%) — Llave para despertar a Debani.", "abyss_scroll")
                )
                .obtaining(ObtainingMethod.info(
                        "Cómo invocarla",
                        SlotRef.link(ModItem.SOCCER_BALL, "soccer_ball"),
                        "Coloca dentro de la cancha de La Cisterna el Balón de Fútbol que suelta Claudia Sheinbaum. Solo funciona la primera vez."
                ))
                .related("cisterna_hatch", "Ver Tapa de La Cisterna")
                .keywords("la nina futbolista minijefe cancha balon futbol cisterna ubicacion debani")
                .build());

        list.add(EncyclopediaEntry.builder("entity_nina_futbolista", "Niña Futbolista")
                .type("Patrulla de Cancha · Entidad")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.COMMON)
                .icon(ModItem.NINA_FUTBOLISTA_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.NINA_FUTBOLISTA,
                        50.0F, 13.0F, 1.0F, 22.0F, 8.0F, false
                ))
                .description("Jugadora de fútbol vestida con camisa negra, shorts negros y cabello amarrado que acompaña a La Niña Futbolista en la cancha superficial de La Cisterna. Patea balones rápidos a distancia para presionar en grupo.")
                .mystery(
                        "Jugadoras de uniforme negro entrenando en la cancha cubierta por la niebla.",
                        "Llega a la Etapa V (La Cisterna) o escanéala sobre el césped con la Lupa."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.NINA_FUTBOLISTA, List.of(
                        new StatInfo("Peligro", "Medio (Cancha)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Ataque", "Pelotazo (6.5 HP)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Ubicación", "Cancha de La Cisterna", EncyclopediaEntry.GOLD_STAT_COLOR)
                )))
                .drops(
                        DropInfo.link(ModItem.SOCCER_BALL, "Balón de Fútbol", "x1 (25%)", "soccer_ball")
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(ModBlocks.CISTERNA_HATCH, "cisterna"),
                        "Patrulla en grupo toda la cancha de fútbol de La Cisterna mientras la tapa no haya sido abierta."
                ))
                .related("entity_nina_fubolita", "Ver La Niña Futbolista")
                .keywords("nina futbolista cancha negro uniforme cabello amarrado balon futbol cisterna")
                .build());

        list.add(EncyclopediaEntry.builder("entity_dama_del_abismo", "Debani")
                .type("Jefa Final · La Cisterna (Etapa V)")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.ABYSS_SCROLL)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.DAMA_DEL_ABISMO,
                        50.0F, 13.0F, 1.05F, 22.0F, 8.0F, false
                ))
                .description("Jefa final de vestido azul tirada en el fondo inundado de La Cisterna. Al usar la Ubicación de Debani con todo el grupo abajo arranca la pelea submarina; suelta Sixseven, el quinto objeto especial antes de pasar a Zona Anti.")
                .mystery(
                        "Alguien de vestido azul yace bajo el agua hasta el fondo de La Cisterna.",
                        "Completa El Palacio Nacional para abrir Etapa V o analízala en el fondo con la Lupa."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.DAMA_DEL_ABISMO, List.of(
                        new StatInfo("Peligro", "Jefe Final (Subacuático)", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Invocación", "Ubicación de Debani", EncyclopediaEntry.CYAN_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("1. Remolino de la Cisterna", "Jala en 3D hacia un vórtice en el agua y detona en un estallido de presión.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("2. Embestida Sumergida", "Mete 2 embestidas giratorias con láser cian previo (3 en Fase 2).", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new EffectInfo("3. Ráfaga de Agua Negra", "Dispara abanicos de 5 proyectiles de agua presurizada (doble ráfaga de 7 en Fase 2) que quitan oxígeno.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("4. Desborde de la Cisterna", "Marca puntos presurizados en el suelo que erupcionan tras 1.7s lanzando al aire.", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new EffectInfo("5. Grito Bajo el Agua", "Dispara un haz sónico de 18m junto a anillos de presión esquivables cambiando de profundidad.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("6. Aparición en lo Oscuro", "Se teletransporta en tinta luminosa a tu flanco y ejecuta un tajo circular rompe-escudos.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("Apagón de la Cisterna (Fase 2)", "Al bajar de 50% HP oscurece toda la cisterna, acelera ataques e invoca buscadoras de refuerzo.", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.SIXSEVEN, "Sixseven", "100% (x1) — Objeto Especial con sello TOP 1.", "sixseven"),
                        DropInfo.link(ModItem.ASTRALITA_CROMICA_UPGRADE_SMITHING_TEMPLATE, "Plantilla de Astralita Crómica", "Botín garantizado para forjar el equipo final", "astralita_cromica_upgrade_smithing_template"),
                        DropInfo.link(ModItem.NUCLEO_HIDROSTATICO, "Núcleo Hidrostático", "Catalizador hidrostático garantizado", "nucleo_hidrostatico"),
                        DropInfo.link(ModItem.KILO_DE_TORTILLAS, "Kilo de Tortillas", "Provisión resistente garantizada", "kilo_de_tortillas"),
                        DropInfo.link(ModItem.COCA_COLA_3L, "Coca Cola de 3 Litros", "Bebida energética garantizada", "coca_cola_3l"),
                        DropInfo.of(Items.DIAMOND, "Diamante", "Botín garantizado para todo el grupo"),
                        DropInfo.of(Items.DIAMOND_BLOCK, "Bloque de Diamante", "Botín abundante de jefe final"),
                        DropInfo.link(ModItem.SCARLET_INGOT, "Lingote de Escarlata", "Botín garantizado de etapa alta", "scarlet_ingot"),
                        DropInfo.link(ModBlocks.SCARLET_BLOCK, "Bloque de Escarlata", "Material sólido de etapa alta", "scarlet_block"),
                        DropInfo.link(ModItem.REFINED_SCARLET_INGOT, "Lingote de Escarlata Refinada", "Lingote avanzado de las profundidades", "refined_scarlet_ingot")
                )
                .obtaining(ObtainingMethod.info(
                        "Invocación",
                        SlotRef.link(ModItem.ABYSS_SCROLL, "abyss_scroll"),
                        "Con todos los jugadores dentro de La Cisterna, haz clic derecho sobre ella con la Ubicación de Debani."
                ))
                .related("cisterna", "Ver La Cisterna")
                .keywords("debani boss jefa final cisterna etapa 5 subacuatico remolino agua negra desborde grito apagon ubicacion sixseven")
                .build());

        list.add(EncyclopediaEntry.builder("entity_cisterna_hooded_molotov", "Buscadora Incendiaria")
                .type("Enemigo de Horda · La Cisterna")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.MOLOTOV_COCKTAIL)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.CISTERNA_HOODED_MOLOTOV,
                        50.0F, 13.0F, 1.05F, 22.0F, 8.0F, false
                ))
                .description("Buscadora con chaleco promocional de campaña blanco y guinda que lanza botellas incendiarias con recarga lenta. Puede prender fuego en la rampa seca y generar vapor caliente bajo el agua.")
                .mystery(
                        "Buscadora con prenda publicitaria de campaña que vigila La Cisterna y los lindes del bosque.",
                        "Alcanza la Etapa V o analízala con la Lupa."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.CISTERNA_HOODED_MOLOTOV, List.of(
                        new StatInfo("Ataque", "Cóctel Molotov (c/8 s)", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Movilidad", "Nada 3D bajo el agua", EncyclopediaEntry.CYAN_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(ModBlocks.CISTERNA_HATCH, "cisterna"),
                        "Aparece en oleadas progresivas por la espiral de La Cisterna y en pocas cantidades por el bosque."
                ))
                .related("cisterna", "Ver La Cisterna")
                .keywords("buscadora buscadoras molotov incendiario campana cisterna horda espiral bosque")
                .build());

        list.add(EncyclopediaEntry.builder("entity_cisterna_hooded_sign", "Buscadora del Cartel")
                .type("Enemigo de Horda · La Cisterna")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModBlocks.FOREST_WALL_NOTICE)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.CISTERNA_HOODED_SIGN,
                        50.0F, 13.0F, 1.05F, 22.0F, 8.0F, false
                ))
                .description("Buscadora con chaleco promocional de campaña azul que embiste cuerpo a cuerpo blandiendo un letrero rígido para empujar a los jugadores por la rampa espiral.")
                .mystery(
                        "Buscadora equipada con prenda de campaña y un letrero metálico pesado.",
                        "Alcanza la Etapa V o analízala con la Lupa."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.CISTERNA_HOODED_SIGN, List.of(
                        new StatInfo("Ataque", "Golpe con empuje alto", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Movilidad", "Nada 3D bajo el agua", EncyclopediaEntry.CYAN_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(ModBlocks.CISTERNA_HATCH, "cisterna"),
                        "Patrulla la espiral subterránea y los alrededores de La Cisterna."
                ))
                .related("cisterna", "Ver La Cisterna")
                .keywords("buscadora buscadoras cartel letrero campana melee empuje cisterna")
                .build());

        list.add(EncyclopediaEntry.builder("entity_cisterna_hooded_gas", "Buscadora de Gas")
                .type("Enemigo de Horda · La Cisterna")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(Items.ORANGE_DYE)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.CISTERNA_HOODED_GAS,
                        50.0F, 13.0F, 1.05F, 22.0F, 8.0F, false
                ))
                .description("Buscadora con chaleco publicitario naranja que rocía gas irritante a corta distancia, aplicando daño continuo junto con Ceguera y Lentitud.")
                .mystery(
                        "Hostigadora con ropa propagandística de campaña equipada con rociador de corto alcance.",
                        "Alcanza la Etapa V o analízala con la Lupa."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.CISTERNA_HOODED_GAS, List.of(
                        new StatInfo("Efecto", "Ceguera + Lentitud (5 s)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Movilidad", "Nada 3D bajo el agua", EncyclopediaEntry.CYAN_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(ModBlocks.CISTERNA_HATCH, "cisterna"),
                        "Aparece en las oleadas de descenso de La Cisterna y esporádicamente en la superficie."
                ))
                .related("cisterna", "Ver La Cisterna")
                .keywords("buscadora buscadoras gas pimienta campana ceguera cisterna horda")
                .build());

        list.add(EncyclopediaEntry.builder("entity_cisterna_hooded_bloated", "La gran buscadora")
                .type("Bomba Aérea Lenta · La Cisterna")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(Items.TNT)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.CISTERNA_HOODED_BLOATED,
                        50.0F, 13.0F, 1.05F, 22.0F, 8.0F, false
                ))
                .description("Buscadora de gran tamaño con chaleco publicitario de campaña verde que flota despacio por la espiral o nada suavemente bajo el agua. Al contacto detona consumiendo tu Tótem, o matándote si no llevas Escudo ni Tótem, sin destruir tu armadura.")
                .mystery(
                        "Buscadora flotante de gran tamaño con prenda publicitaria que avanza en vuelo lento y detona al contacto.",
                        "Alcanza la Etapa V o analízala con la Lupa."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.CISTERNA_HOODED_BLOATED, List.of(
                        new StatInfo("Peligro", "Poppea Tótem al contacto", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Armadura", "Intacta al detonar", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Counter", "Escudo activo o Tótem", EncyclopediaEntry.GREEN_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Detonación", "No rompe bloques ni destruye armadura; deshabilita el escudo si te cubres o consume tu tótem.", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(ModBlocks.CISTERNA_HATCH, "cisterna"),
                        "Aparece con muy baja probabilidad en el bosque de la superficie, en niveles profundos de La Cisterna y raramente durante el combate final."
                ))
                .related("cisterna", "Ver La Cisterna")
                .keywords("la gran buscadora buscadoras hinchado gorda flotante volador campana explosion totem escudo armadura cisterna bosque")
                .build());

        list.add(EncyclopediaEntry.builder("entity_betito", "Betito")
                .type("Coloso sumergido de La Cisterna")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.BETITO_VOMIT)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.BETITO,
                        38.0F, 12.0F, 1.05F, 22.0F, 8.0F, false
                ))
                .description("Versión colosal que no puede volar ni nadar y permanece hundida en el fondo de La Cisterna. Escupe vómito tóxico a gran distancia y al tocarte libera una onda que activa tótems en área sin dañar tu armadura.")
                .mystery(
                        "Gigante pesado que yace hundido en los niveles más profundos de La Cisterna.",
                        "Alcanza la quinta etapa o analízalo con la Lupa."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.BETITO, List.of(
                        new StatInfo("Aparición", "Muy raro en bosque; fijo al fondo", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Agua", "Permanece hundido en el suelo", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Contacto", "Activa tótems cercanos", EncyclopediaEntry.RED_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Vómito tóxico", "Lanza descargas corrosivas a larga distancia con Náusea, Veneno y Lentitud.", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new EffectInfo("Onda de choque", "Al tocarte detona un pulso cercano que consume tótems sin dañar la durabilidad de tu armadura.", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.RESIDUO_BETITO, "Residuo de Betito", "Una o dos unidades garantizadas para el Núcleo Hidrostático", "residuo_betito"),
                        DropInfo.link(ModItem.NUCLEO_HIDROSTATICO, "Núcleo Hidrostático", "Catalizador poco común de nivel profundo", "nucleo_hidrostatico"),
                        DropInfo.link(ModItem.KILO_DE_TORTILLAS, "Kilo de Tortillas", "Provisión resistente en combate", "kilo_de_tortillas")
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(ModBlocks.CISTERNA_HATCH, "cisterna"),
                        "Con muy baja probabilidad en el bosque de la superficie, raro en niveles intermedios de la espiral y garantizado en los últimos niveles profundos."
                ))
                .related("cisterna", "Ver La Cisterna")
                .keywords("betito hinchado gigante coloso vomito hundido totem area cisterna residuo bosque")
                .build());

        list.add(EncyclopediaEntry.builder("entity_feminista", "Feminista")
                .type("Hostigadora veloz de La Cisterna")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(Items.PURPLE_DYE)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.FEMINISTA,
                        50.0F, 13.0F, 1.05F, 22.0F, 8.0F, false
                ))
                .description("Feminista ágil con playera morada y cabello largo que corre entre los árboles con niebla y nada rápido bajo el agua. Al golpearte rocía pintura en aerosol morada sobre los bordes de tu pantalla.")
                .mystery(
                        "Feminista rápida con prenda morada que presiona sin descanso con pintura en aerosol.",
                        "Llega a La Cisterna o analízala con la Lupa."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.FEMINISTA, List.of(
                        new StatInfo("Ataque", "Aerosol morado en bordes de pantalla", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Ubicación", "Bosque y La Cisterna", EncyclopediaEntry.CYAN_STAT_COLOR)
                )))
                .drops(
                        DropInfo.link(ModItem.ESENCIA_BUSCADORA, "Esencia Buscadora", "Cae en los niveles finales para el Núcleo Hidrostático", "esencia_buscadora"),
                        DropInfo.link(ModItem.KILO_DE_TORTILLAS, "Kilo de Tortillas", "Botín ocasional de provisión", "kilo_de_tortillas")
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(ModBlocks.CISTERNA_HATCH, "cisterna"),
                        "Aparece en las oleadas de La Cisterna y en patrullas dispersas del bosque."
                ))
                .related("cisterna", "Ver La Cisterna")
                .keywords("feminista feministas buscadora buscadoras morada aerosol campana rapido nadador cisterna bosque esencia")
                .build());

        list.add(EncyclopediaEntry.builder("entity_pi_didi", "Pi Didi")
                .type("Subjefe de Mansión · Entidad")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(Items.GOLD_BLOCK)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.PI_DIDI,
                        50.0F, 13.0F, 1.05F, -20.0F, 8.0F, false
                ))
                .description("Subjefe que cuida el salón del trono dentro de la residencia principal en Isla Penstein. Pega duro cuerpo a cuerpo, así que mejor caer bien armado.")
                .mystery(
                        "El guardia principal dentro de la mansión de Isla Penstein.",
                        "Conoce primero el plan con Pibble y busca el mapa con Netanyahu en alguna aldea israelita."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.PI_DIDI, List.of(
                        new StatInfo("Peligro", "Subjefe", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Ubicación", "Mansión de la Isla", EncyclopediaEntry.CYAN_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Guardián del Trono", "Defiende el interior de la mansión donde se encuentra mucho loot.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde habita",
                        SlotRef.link(Items.FILLED_MAP, "isla_penstein"),
                        "Se encuentra en el salón central de la mansión en Isla Penstein."
                ))
                .related("isla_penstein", "Ir a Isla Penstein")
                .keywords("pi didi boss subjefe minijefe")
                .build());

        list.add(EncyclopediaEntry.builder("entity_yostin_biber", "Yostin Biber")
                .type("Enemigo · Entidad")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .rarity(EncyclopediaRarity.RARE)
                .icon(Items.IRON_SWORD)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.YOSTIN_BIBER,
                        82.0F, 22.0F, 0.52F, 22.0F, 8.0F, false
                ))
                .description("El más común de los niños hostiles que protegen Isla Penstein. Suele atacar en grupos pequeños y le cae bien a pi didi.")
                .mystery(
                        "Uno de los vigilantes más frecuentes en los jardines y patios de la isla privada; casi nunca anda solo.",
                        "Pon un pie en la explanada de Isla Penstein tras activar la Etapa I."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.YOSTIN_BIBER, List.of(
                        new StatInfo("Frecuencia", "Muy común en la isla"),
                        new StatInfo("Comportamiento", "Ataca en grupo")
                )))
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(Items.FILLED_MAP, "isla_penstein"),
                        "Patrulla la Isla Penstein."
                ))
                .related("isla_penstein", "Ir a Isla Penstein")
                .keywords("yostin biber nino enemigo isla")
                .build());

        list.add(EncyclopediaEntry.builder("entity_vitor_jugo", "Vitor Jugo")
                .type("Enemigo · Entidad")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(Items.IRON_SWORD)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.VITOR_JUGO,
                        68.0F, 18.0F, 0.54F, 40.0F, 24.0F, false
                ))
                .description("Peculiar enemigo de la secundaria en la Isla Penstein que flota como consecuencia de consumir no sé que cosa mientras persigue a cualquier jugador que pise la isla.")
                .mystery(
                        "Merodeador extraño de Isla Penstein que desgasta a quienes se le acercan demasiado.",
                        "Explora las zonas abiertas de Isla Penstein tras conseguir el mapa con un Israelita."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.VITOR_JUGO, List.of(
                        new StatInfo("Frecuencia", "Poco común en la isla"),
                        new StatInfo("Rasgo", "Postura horizontal")
                )))
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(Items.FILLED_MAP, "isla_penstein"),
                        "Aparece dentro de las zonas de Isla Penstein."
                ))
                .related("isla_penstein", "Ir a Isla Penstein")
                .keywords("vitor jugo nino enemigo isla")
                .build());

        list.add(EncyclopediaEntry.builder("entity_fer_ovilla", "Fer Ovilla")
                .type("Enemigo · Entidad")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(Items.IRON_SWORD)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.FER_OVILLA,
                        82.0F, 22.0F, 0.52F, -18.0F, 8.0F, false
                ))
                .description("Otro de los Niños que andan en Isla Penstein cerrando el paso hacia la mansión.")
                .mystery(
                        "Uno más de los Niños que vigilan la entrada rumbo a la mansión principal de la isla.",
                        "Recorre la explanada exterior de Isla Penstein."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.FER_OVILLA, List.of(
                        new StatInfo("Frecuencia", "Común en la isla"),
                        new StatInfo("Comportamiento", "Hostil al acercarse")
                )))
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(Items.FILLED_MAP, "isla_penstein"),
                        "Patrulla por toda la explanada de la isla Penstein... su mejor amigo."
                ))
                .related("isla_penstein", "Ir a Isla Penstein")
                .keywords("fer ovilla nino enemigo isla")
                .build());

        list.add(EncyclopediaEntry.builder("entity_valentina_prieta", "Valentina Prieta")
                .type("Enemigo · Entidad")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .rarity(EncyclopediaRarity.RARE)
                .icon(Items.IRON_SWORD)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.VALENTINA_PRIETA,
                        82.0F, 22.0F, 0.52F, 18.0F, 8.0F, false
                ))
                .description("Integrante veracruzano de la Isla Penstein que persigue sin descanso a los intrusos que quieran salvarla de mi heores PENSTEIN.")
                .mystery(
                        "Defensora incansable que busca frenar cuerpo a cuerpo a cualquiera que desembarque en la isla.",
                        "Aparece por los patios y alrededores de Isla Penstein."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.VALENTINA_PRIETA, List.of(
                        new StatInfo("Frecuencia", "Común en la isla"),
                        new StatInfo("Comportamiento", "Combate cercano")
                )))
                .obtaining(ObtainingMethod.info(
                        "Dónde aparece",
                        SlotRef.link(Items.FILLED_MAP, "isla_penstein"),
                        "Patrulla cerca de los patios y accesos principales de Isla Penstein."
                ))
                .related("isla_penstein", "Ir a Isla Penstein")
                .keywords("valentina prieta nino enemigo isla")
                .build());

        list.add(EncyclopediaEntry.builder("entity_tony_fase1", "Tony Fase 1")
                .type("Personal del Casino · Entidad")
                .category(EncyclopediaCategory.ENTITIES)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(Items.BREWING_STAND)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.TONY_FASE1,
                        50.0F, 13.0F, 1.05F, -20.0F, 8.0F, false
                ))
                .description("Bartender oficial del casino Draftea Tony Diaz. Atiende fijo detrás de la barra batiendo bebidas con coctelera y puliendo vasos el buen chambeador.")
                .mystery(
                        "Encargado de atender bebidas y provisiones tras una barra en la zona segura.",
                        "Entra al casino Draftea Tony Diaz cerca del spawn inicial y acércate a la barra Norte."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.TONY_FASE1, List.of(
                        new StatInfo("Actitud", "Pasivo", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Rol", "Bartender Fijo", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Ubicación", "Barra Norte del Casino", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Dónde habita",
                        SlotRef.link(ModBlocks.CASINO_LIGHT, "draftea_tony_diaz"),
                        "Se encuentra atendiendo el Lounge Bar dentro del casino Draftea Tony Diaz."
                ))
                .related("draftea_tony_diaz", "Ver Casino Draftea Tony Diaz")
                .keywords("tony fase 1 bartender bar sudadera verde pasivo casino")
                .build());

        list.add(EncyclopediaEntry.builder("entity_tony_fase2", "Tony Fase 2")
                .type("Cliente del Casino · Entidad")
                .category(EncyclopediaCategory.ENTITIES)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.COMMON)
                .icon(ModBlocks.DRAFTEA)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.TONY_FASE2,
                        50.0F, 13.0F, 1.05F, 22.0F, 8.0F, false
                ))
                .description("Cliente habitual del casino Draftea Tony Diaz. Le gusta apostar todo y varios de ellos recorren las salas del casino o se detienen a jugar frente a las máquinas Draftea.")
                .mystery(
                        "Visitante frecuente que suele pasear entre salas de juego y tragamonedas.",
                        "Recorre la planta baja o el piso VIP dentro del casino Draftea Tony Diaz."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.TONY_FASE2, List.of(
                        new StatInfo("Actitud", "Pasivo", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Rol", "Cliente del Casino", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Actividad", "Pasea y juega Drafteas", EncyclopediaEntry.CYAN_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Dónde habita",
                        SlotRef.link(ModBlocks.DRAFTEA, "draftea_tony_diaz"),
                        "Un grupo de clientes pasea y juega por la planta baja y el Mezzanine VIP del casino."
                ))
                .related("draftea_tony_diaz", "Ver Casino Draftea Tony Diaz")
                .keywords("tony fase 2 cliente sudadera blanca pasivo draftea casino")
                .build());

        list.add(EncyclopediaEntry.builder("entity_tony_fase3", "Tony Fase 3")
                .type("Guardia del Casino · Entidad")
                .category(EncyclopediaCategory.ENTITIES)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModBlocks.CASINO_CHAIR)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.TONY_FASE3,
                        50.0F, 13.0F, 1.05F, -18.0F, 8.0F, false
                ))
                .description("Personal de seguridad y vigilancia del casino Draftea Tony Diaz. Dos custodian la entrada principal y cuatro vigilan el interior con firmes posturas.")
                .mystery(
                        "Vigilante apostado en los accesos y salones de la zona segura.",
                        "Acércate a los arcos de entrada del casino Draftea Tony Diaz, cerca del spawn."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.TONY_FASE3, List.of(
                        new StatInfo("Actitud", "Pasivo", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Rol", "Guardia de Seguridad", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Puestos", "2 en Entrada · 4 en Interior", EncyclopediaEntry.CYAN_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Dónde habita",
                        SlotRef.link(ModBlocks.CASINO_LIGHT, "draftea_tony_diaz"),
                        "Vigila los arcos de entrada y las zonas clave dentro del casino Draftea Tony Diaz."
                ))
                .related("draftea_tony_diaz", "Ver Casino Draftea Tony Diaz")
                .keywords("tony fase 3 guardia seguridad sudadera negra pasivo casino")
                .build());

        list.add(EncyclopediaEntry.builder("entity_anti_lon_terry", "Anti Lon Terry")
                .type("Jefe Final · Entidad")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.ANTI_LON_TERRY_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.ANTI_LON_TERRY,
                        50.0F, 13.0F, 1.05F, 22.0F, 8.0F, true, "Fase 3 · #1 Reynosa"
                ))
                .description("Jefe final de la sexta dungeon (Zona Anti) en las islas exteriores del End. Trae el Token Pirata, les quita los otros 5 objetos especiales a Los MoMos apenas entran a la arena y entre rondas los manda contra clones glitcheados de jefes anteriores. Al final fusiona los 6 objetos para ponerse el título '#1 Reynosa Tamaulipas' antes de desintegrarse en puro glitch.")
                .mystery(
                        "Anomalía digital suprema que espera en la Explanada Principal de Zona Anti en El End.",
                        "Supera La Cisterna, cruza el puente con Waystone y el parkour de cubos en El End hasta pisar la Explanada Principal o analízalo con la Lupa."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.ANTI_LON_TERRY, List.of(
                        new StatInfo("Vida Base", "4200 HP (2100 corazones)", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Fase 1 + Rondas", "Clones Anti (Jefri, José Torres y Debani)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Fase 2 + Rondas", "Colosal x2.4 + Anti Charlie/Trump/Claudia", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Descansos", "8 minutos sin campo entre rondas (configurable)", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Fase 3", "#1 Reynosa Tamaulipas (<=1400 HP, solo a distancia con coraza colosal)", EncyclopediaEntry.GOLD_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Confiscación y Fusión TOP 1", "Apenas inicia la pelea en Zona Anti quita los 5 objetos especiales reunidos y los junta con su Token Pirata para formar el título de Reynosa Tamaulipas.", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new EffectInfo("Ronda 1 y 2 de Clones Anti", "Tras bajar la Fase 1 invoca juntos a Anti Jefri, Anti José Torres y Anti Debani; tras Fase 2 suelta a Anti Charlie Kirk (con Anti Trump) y Anti Claudia con sus mismos ataques, colores invertidos y glitches. Al vencer cada ronda se abre un descanso con el campo apagado.", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new EffectInfo("Onda Expansiva Glitch", "Varios de sus ataques expanden una onda corrupta por la explanada y cubos vecinos sin afectar al Campo de Fuerza Dimensional.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Rostro Colosal y Agarre Cooperativo", "Desaparece para aplastar zonas al azar con manos gigantes o levantar a 1–2 jugadores por 8 segundos glitcheando la pantalla hasta que toquen [ESPACIO] rápido. Sus compañeros pueden disparar flechas a la mano gigante para acelerar el rescate.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("Mirada, Enlace y Virus de Datos", "Ataca con Mirada Corrupta (dale la espalda antes de que cargue), Enlace de Datos (no te alejes más de 7 bloques del compañero ligado) y Virus de Datos (lleva el virus al Puerto Dorado guiado por tu HUD).", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new EffectInfo("Fase 3 · #1 Reynosa Tamaulipas", "Fija su Tamaño Colosal fuera del borde de la arena con coraza ante proyectiles para un cierre prolongado; solo recibe daño a distancia (flechas y tridentes atraviesan el campo) y al morir se desintegra glitcheándose.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.TITULO_TOP1_REYNOSA, "Título TOP 1 de Reynosa Tamaulipas", "x1 (100% — Equipable en cabeza)", "titulo_top1_reynosa"),
                        DropInfo.link(ModItem.MILOFANS, "Milofans", "x1 (100%)", "milofans"),
                        DropInfo.link(ModItem.GTA6_FISICO, "GTA6 en físico", "x1 (100%)", "gta6_fisico"),
                        DropInfo.link(ModItem.PORMHUB, "Pormhub", "x1 (100%)", "pormhub"),
                        DropInfo.link(ModItem.MOTO_DE_ROQUE, "Moto de Roque", "x1 (100%)", "moto_de_roque"),
                        DropInfo.link(ModItem.SIXSEVEN, "Sixseven", "x1 (100%)", "sixseven"),
                        DropInfo.link(ModItem.TOKEN_PIRATA, "Token Pirata", "x1 (100%)", "token_pirata"),
                        DropInfo.link(ModItem.LONTOTEM, "Lontotem", "x1 (100%)", "lontotem"),
                        DropInfo.link(ModItem.ASTRALITA_CROMICA_INGOT, "Lingote de Astralita Crómica", "x4–8 (100%)", "astralita_cromica_ingot"),
                        DropInfo.link(ModBlocks.ANTI_ERROR_CORE, "Núcleo de Error Anti", "x2–4 (100%)", "anti_error_core"),
                        DropInfo.link(ModItem.TONY_COIN, "Tony Coin", "x20–32 (100%)", "tony_coin")
                )
                .obtaining(ObtainingMethod.info(
                        "Zona Anti (El End) y Creativo",
                        SlotRef.link(ModItem.ANTI_LON_TERRY_SPAWN_EGG, "anti_lon_terry_dungeon"),
                        "Despierta automáticamente al pisar la Explanada Principal tras el parkour de Zona Anti en El End, o con su huevo en Creativo."
                ))
                .related("anti_lon_terry_dungeon", "Ver Zona Anti")
                .keywords("anti lon terry jefe final reynosa tamaulipas 1 2100 corazones 4200 vida fases end zona anti clones onda glitch mirada enlace virus rescate flechas")
                .build());
    }

    private static void registerFood(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("banana", "Banana")
                .type("Comida / Fruta")
                .category(EncyclopediaCategory.FOOD)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.BANANA)
                .description("Fruta tropical dulce para tragar.")
                .mystery(
                        "Fruta tropical escondida entre los suministros de la primera isla.",
                        "Se habilita en Etapa I con Pibble o analizándola en tu mano con la Lupa."
                )
                .statsSupplier(() -> buildConsumableStats(ModItem.BANANA, List.of(
                        new StatInfo("Tipo", "Alimento rápido")
                )))
                .effectsSupplier(() -> buildConsumableEffects(ModItem.BANANA, Collections.emptyList()))
                .obtaining(ObtainingMethod.info(
                        "Dónde conseguirla",
                        SlotRef.link(ModItem.BANANA, "isla_penstein"),
                        "Se consigue como botín al explorar Isla Penstein."
                ))
                .keywords("banana platano comida alimento")
                .build());

        list.add(EncyclopediaEntry.builder("mango", "Mango")
                .type("Comida / Fruta · Etapa II")
                .category(EncyclopediaCategory.FOOD)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .icon(ModItem.MANGO)
                .description("Alimento oficial de La Casa de José Torres. Fruta jugosa y dulce que recupera más hambre y saturación que el Plátano de Isla Penstein para sostener peleas largas en la mansión.")
                .mystery(
                        "Fruta dorada almacenada en la mansión de la segunda etapa.",
                        "Consíguela en barriles y enemigos de La Casa de José Torres o analízala con la Lupa."
                )
                .statsSupplier(() -> buildConsumableStats(ModItem.MANGO, List.of(
                        new StatInfo("Etapa", "La Casa de José Torres", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Tipo", "Alimento de exploración")
                )))
                .effectsSupplier(() -> buildConsumableEffects(ModItem.MANGO, Collections.emptyList()))
                .obtaining(ObtainingMethod.info(
                        "Dónde conseguirlo",
                        SlotRef.link(ModItem.MANGO, "casa_jose_torres"),
                        "Lo sueltan Gusgri, Tía Kari, Carlita y Grupo Firme en La Casa de José Torres, y también aparece en barriles de la cocina, el bar VIP, la dulcería y el asador trasero."
                ))
                .related("casa_jose_torres", "Ver Casa de José Torres")
                .keywords("mango fruta comida alimento jose torres carlita barriles")
                .build());

        list.add(EncyclopediaEntry.builder("chocolate_del_bienestar", "Chocolate del Bienestar")
                .type("Comida / Dulce · Etapa IV")
                .category(EncyclopediaCategory.FOOD)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.CHOCOLATE_DEL_BIENESTAR)
                .description("Alimento característico de la etapa de Claudia Sheinbaum en El Palacio Nacional. Tableta de cacao que recupera más hambre y saturación que el Mango y otorga un impulso breve de velocidad y regeneración.")
                .mystery(
                        "Dulce oficial almacenado en las cocinas y despensas de la cuarta etapa.",
                        "Consíguelo explorando El Palacio Nacional o analízalo con la Lupa."
                )
                .statsSupplier(() -> buildConsumableStats(ModItem.CHOCOLATE_DEL_BIENESTAR, List.of(
                        new StatInfo("Etapa", "El Palacio Nacional", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Uso", "Comestible incluso lleno", EncyclopediaEntry.CYAN_STAT_COLOR)
                )))
                .effectsSupplier(() -> buildConsumableEffects(ModItem.CHOCOLATE_DEL_BIENESTAR, Collections.emptyList()))
                .obtaining(
                        ObtainingMethod.info(
                                "Bodegas y Jefes del Palacio",
                                SlotRef.link(ModItem.CLAUDIA_SHEINBAUM_SPAWN_EGG, "entity_claudia_sheinbaum"),
                                "Aparece en los barriles de las Cocinas Reales de El Palacio Nacional, y también lo sueltan Claudia Sheinbaum, sus Agentes de Carpeta y AMLO."
                        ),
                        ObtainingMethod.shaped(
                                "Mesa de Crafteo",
                                patternGrid("CBC", "PSP", "   ",
                                        'C', SlotRef.of(Items.COCOA_BEANS),
                                        'B', SlotRef.link(ModItem.BIENESTAR_CARD, "bienestar_card"),
                                        'P', SlotRef.of(Items.PAPER),
                                        'S', SlotRef.of(Items.SUGAR)),
                                SlotRef.of(ModItem.CHOCOLATE_DEL_BIENESTAR, 2),
                                "Fabrica 2 Chocolates del Bienestar usando una Tarjeta del Banco del Bienestar, cacao, azúcar y papel."
                        )
                )
                .related("entity_claudia_sheinbaum", "Ver Claudia Sheinbaum")
                .keywords("chocolate del bienestar comida dulce cacao alimento claudia sheinbaum amlo palacio nacional")
                .build());
    }

    private static void registerMisc(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("arrest_warrant", "Orden de Arresto")
                .type("Llave de Jefe")
                .category(EncyclopediaCategory.MISC)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.ARREST_WARRANT)
                .description("Documento especial necesario para llamar al jefe final. Úsalo con clic derecho frente al Buzón de Jefri en Isla Penstein.")
                .mystery(
                        "Documento oficial requerido para invocar al objetivo de la primera etapa.",
                        "Habla con Pibble para destrabar Etapa I o analízalo sosteniéndolo junto a la Lupa."
                )
                .stats(
                        new StatInfo("Cómo usar", "Clic derecho en Buzón"),
                        new StatInfo("Invoca a", "Jefri Penstein", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Despertar al Jefe", "Activa el pvp contra Jefri Penstein al entregarla en su buzón.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Uso en la Isla",
                        SlotRef.link(ModBlocks.JEFRI_MAILBOX, "jefri_mailbox"),
                        "Llave ligada al Buzón de Jefri frente a la mansión de Isla Penstein."
                ))
                .related("jefri_mailbox", "Ver Buzón de Jefri")
                .keywords("orden arresto warrant invocar jefri")
                .build());

        list.add(EncyclopediaEntry.builder("gun_permit", "Permiso para portar armas")
                .type("Llave de Jefe")
                .category(EncyclopediaCategory.MISC)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.GUN_PERMIT)
                .description("Documento oficial sellado en azul real necesario para invocar a Charlie Kirk. Úsalo con clic derecho en el Buzón de la Casa Blanca ubicado en la entrada Sur.")
                .mystery(
                        "Acreditación oficial con sello presidencial necesaria en la tercera etapa.",
                        "Supera Casa de José Torres para revelar Etapa III o escanéala con la Lupa."
                )
                .stats(
                        new StatInfo("Sello", "Azul Presidencial", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Cómo usar", "Clic derecho en Buzón"),
                        new StatInfo("Invoca a", "Charlie Kirk", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Despertar a Charlie Kirk", "Invoca a Charlie Kirk en la Gran Zona Principal de Conferencias de La Casa Blanca.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Uso en La Casa Blanca",
                        SlotRef.link(ModBlocks.WHITE_HOUSE_MAILBOX, "white_house_mailbox"),
                        "Llave ligada al Buzón de la Casa Blanca situado junto a la entrada principal Sur."
                ))
                .related("white_house_mailbox", "Ver Buzón de la Casa Blanca")
                .keywords("permiso portar armas sello azul gun permit invocar charlie kirk casa blanca")
                .build());

        list.add(EncyclopediaEntry.builder("cabecita_de_algodon", "Cabecita de algodón")
                .type("Llave de Mini-Jefe · Etapa IV")
                .category(EncyclopediaCategory.MISC)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.CABECITA_DE_ALGODON)
                .description("Peluca blanca de cabello esponjado que deja caer Charlie Kirk al caer derrotado. Al colocarla sobre la Estatua de AMLO en la explanada del Zócalo inicia el combate contra el mini-jefe de la cuarta dungeon.")
                .mystery(
                        "Reliquia capilar blanca vinculada a la antesala exterior de El Palacio Nacional.",
                        "Derrota a Charlie Kirk en La Casa Blanca para desbloquear su pista o examínala con la Lupa."
                )
                .stats(
                        new StatInfo("Origen", "Charlie Kirk (100%)", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Altar", "Estatua de AMLO (Zócalo)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Invoca a", "AMLO", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Activación del Zócalo", "Haz clic derecho sobre la Estatua de AMLO con todos los jugadores dentro de la zona de El Palacio Nacional.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Botín de Jefe",
                        SlotRef.link(ModBlocks.WHITE_HOUSE_MAILBOX, "entity_charlie_kirk"),
                        "Garantizada al derrotar a Charlie Kirk tras superar la Fase 2 junto a Donald Trump."
                ))
                .related("amlo_statue", "Ver Estatua de AMLO")
                .keywords("cabecita algodon peluca blanca llave invocar amlo estatua charlie kirk")
                .build());

        list.add(EncyclopediaEntry.builder("ine", "INE")
                .type("Llave de Jefa Final · Etapa IV")
                .category(EncyclopediaCategory.MISC)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.INE)
                .description("Credencial oficial para votar entregada por AMLO al ser vencido en el Zócalo. Presentarla en la Casilla Electoral del Patio Central habilita la batalla final contra Claudia Sheinbaum.")
                .mystery(
                        "Identificación electoral requerida para emitir el último llamado dentro de El Palacio Nacional.",
                        "Derrota al mini-jefe del Zócalo o analízala con la Lupa."
                )
                .stats(
                        new StatInfo("Origen", "AMLO en el Zócalo (100%)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Altar", "Casilla Electoral interior", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Invoca a", "Claudia Sheinbaum", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Llamado en la Casilla", "Haz clic derecho sobre la Casilla Electoral del Patio Central mientras el equipo completo se encuentra dentro del Palacio Nacional.", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Botín de Mini-Jefe",
                        SlotRef.link(ModBlocks.AMLO_STATUE, "entity_amlo"),
                        "Soltada obligatoriamente por AMLO al terminar su duelo en la Plaza de la Constitución."
                ))
                .related("casilla_electoral", "Ver Casilla Electoral")
                .keywords("ine credencial votar llave invocar claudia sheinbaum casilla electoral palacio")
                .build());

        list.add(EncyclopediaEntry.builder("bienestar_card", "Tarjeta del Banco del Bienestar")
                .type("Proyectil Guinda · Munición Superior")
                .category(EncyclopediaCategory.MISC, EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.BIENESTAR_CARD)
                .description("Tarjeta blanca y guinda con chip dorado utilizada por AMLO en sus ráfagas de becas y compatible también como proyectil manual o munición de arco y ballesta. Supera ampliamente a la Bola de Hielo en daño, detiene brevemente el paso del rival impactado y lo marca con Luminiscencia.")
                .mystery(
                        "Tarjeta arrojadiza de alto impacto procedente de la cuarta etapa.",
                        "Enfréntate a AMLO en el Zócalo o analízala con la Lupa."
                )
                .stats(
                        new StatInfo("Daño (mano / arco)", "14 HP / hasta 18.5 HP", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Control", "Freno breve + Lentitud IV", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Visibilidad", "Luminiscencia (5 s)", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Inmovilización y Marcado", "Al impactar frena la velocidad horizontal del enemigo durante unos instantes, aplica Lentitud IV (1.3 s) y Luminiscencia (5 s).", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new EffectInfo("Munición de Arco y Ballesta", "Al llevarla en el inventario o mano secundaria, arcos y ballestas disparan Tarjetas del Bienestar potenciadas.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Recompensa de Jefes",
                        SlotRef.link(ModBlocks.AMLO_STATUE, "entity_amlo"),
                        "Obtenida en grandes cantidades al derrotar a AMLO en el Zócalo y a Claudia Sheinbaum en el Patio Central."
                ))
                .related("ice_ball", "Comparar con Bola de Hielo")
                .keywords("tarjeta banco bienestar becas proyectil arco ballesta luminiscencia freno amlo")
                .build());

        list.add(EncyclopediaEntry.builder("abyss_scroll", "Ubicación de Debani")
                .type("Llave de Jefa Final · Etapa V")
                .category(EncyclopediaCategory.MISC)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.ABYSS_SCROLL)
                .description("Documento sellado que suelta La Niña Futbolista al caer en la cancha de La Cisterna. Haz clic derecho con él sobre Debani en el fondo inundado para activar la cinemática e iniciar la batalla final.")
                .mystery(
                        "Reliquia húmeda vinculada al fondo de La Cisterna en el bosque neblinoso.",
                        "Derrota a La Niña Futbolista en la cancha de La Cisterna o examínala con la Lupa."
                )
                .stats(
                        new StatInfo("Botín de", "La Niña Futbolista (100%)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Cómo usar", "Clic derecho en Debani"),
                        new StatInfo("Requisito", "100% jugadores en La Cisterna", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Despertar Sumergido", "Inicia la cinemática de 42 segundos por el bosque con niebla y la espiral submarina.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(
                        ObtainingMethod.info(
                                "Botín de Mini-Jefe",
                                SlotRef.link(ModItem.SOCCER_BALL, "entity_nina_fubolita"),
                                "Garantizado (x1) al derrotar a La Niña Futbolista sobre la cancha de La Cisterna."
                        )
                )
                .related("entity_dama_del_abismo", "Ver Jefa Debani")
                .keywords("ubicacion debani pergamino registro scroll llave invocar cisterna la nina futbolista")
                .build());

        list.add(EncyclopediaEntry.builder("molotov_cocktail", "Cóctel Molotov")
                .type("Proyectil / Munición Incendiaria")
                .category(EncyclopediaCategory.MISC, EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.MOLOTOV_COCKTAIL)
                .description("Botella incendiaria arrojable con clic derecho y compatible como munición en arcos y ballestas. Prende fuego al suelo al detonar en superficie o estalla en nube química venenosa bajo el agua.")
                .mystery(
                        "Proyectil químico-incendiario empleado en los primeros niveles de La Cisterna.",
                        "Desbloquea la Etapa V o analízalo directamente con la Lupa."
                )
                .stats(
                        new StatInfo("Daño impacto / arco crítico", "9.5 HP / 13 HP", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Uso", "Clic derecho o Arco/Ballesta", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Recarga", "0.8 s (16 ticks)", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Detonación Dual", "Fuego + nube de Wither en superficie; Veneno + Lentitud + tinta hirviente bajo el agua.", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .obtaining(
                        ObtainingMethod.shaped(
                                "Mesa de Crafteo",
                                patternGrid(" P ", " B ", " G ",
                                        'P', SlotRef.of(Items.PAPER),
                                        'B', SlotRef.of(Items.BLAZE_POWDER),
                                        'G', SlotRef.of(Items.GLASS_BOTTLE)),
                                SlotRef.of(ModItem.MOLOTOV_COCKTAIL, 2),
                                "Produce 2 Cócteles Molotov arrojadizos y compatibles con arcos y ballestas."
                        ),
                        ObtainingMethod.info(
                                "Combate en La Cisterna",
                                SlotRef.link(ModItem.CISTERNA_HOODED_MOLOTOV_SPAWN_EGG, "entity_cisterna_hooded_molotov"),
                                "Usado por las Buscadoras Incendiarias en la espiral de La Cisterna."
                        )
                )
                .related("entity_cisterna_hooded_molotov", "Ver Buscadora Incendiaria")
                .keywords("coctel molotov bomba fuego quimico proyectil arco ballesta crafteo cisterna")
                .build());

        list.add(EncyclopediaEntry.builder("abyssal_water_bolt", "Esfera de Presión Subacuática")
                .type("Proyectil / Munición Subacuática")
                .category(EncyclopediaCategory.MISC, EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.ABYSSAL_WATER_BOLT)
                .description("Orbe de alta presión hidrodinámica arrojable con clic derecho y compatible como munición para arcos y ballestas. Viaja en línea recta incluso bajo el agua sin perder velocidad y drena oxígeno al impactar.")
                .mystery(
                        "Carga concentrada de presión hidráulica utilizada en el fondo inundado de La Cisterna.",
                        "Alcanza la Etapa V o inspecciona la esfera con la Lupa."
                )
                .stats(
                        new StatInfo("Daño impacto / arco crítico", "12 HP / 16.5 HP", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Bajo el agua", "Vuelo recto sin freno", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Efecto extra", "Drena aire + Lentitud II", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Presión Subacuática", "Empuja al objetivo, reduce su reserva de oxígeno y mantiene trayectoria recta bajo el agua.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(
                        ObtainingMethod.shaped(
                                "Mesa de Crafteo",
                                patternGrid(" S ", "CPC", " S ",
                                        'S', SlotRef.of(Items.PRISMARINE_SHARD),
                                        'C', SlotRef.of(Items.PRISMARINE_CRYSTALS),
                                        'P', SlotRef.of(Items.ENDER_PEARL)),
                                SlotRef.of(ModItem.ABYSSAL_WATER_BOLT, 4),
                                "Produce 4 Esferas de Presión Subacuática arrojadizas y compatibles con arcos y ballestas."
                        ),
                        ObtainingMethod.info(
                                "Combate Final",
                                SlotRef.link(ModItem.DAMA_DEL_ABISMO_SPAWN_EGG, "entity_dama_del_abismo"),
                                "Ataque insignia de Debani en la cámara profunda."
                        )
                )
                .related("entity_dama_del_abismo", "Ver a Debani")
                .keywords("esfera presion subacuatica agua proyectil arco ballesta crafteo debani cisterna")
                .build());

        list.add(EncyclopediaEntry.builder("betito_vomit", "Vómito Tóxico de Betito")
                .type("Proyectil / Munición Tóxica")
                .category(EncyclopediaCategory.MISC, EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.BETITO_VOMIT)
                .description("Masa cáustica de bilis concentrada que puedes arrojar con clic derecho o disparar con arcos y ballestas. Conserva su empuje bajo el agua y salpica efectos tóxicos en área al impactar.")
                .mystery(
                        "Residuo biológico altamente corrosivo asociado a Betito en los niveles profundos.",
                        "Llega a la Etapa V o analízalo mediante la Lupa."
                )
                .stats(
                        new StatInfo("Daño área / arco crítico", "9 HP / 12.5 HP", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Área de efecto", "Radio 2.8 bloques", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Efectos", "Náusea + Veneno II + Lentitud II", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Salpicadura Corrosiva", "Daña e intoxica a todos los enemigos cercanos tanto en aire como bajo el agua.", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .obtaining(
                        ObtainingMethod.shaped(
                                "Mesa de Crafteo",
                                patternGrid(" S ", "RFR", " S ",
                                        'S', SlotRef.of(Items.SLIME_BALL),
                                        'R', SlotRef.of(Items.ROTTEN_FLESH),
                                        'F', SlotRef.of(Items.FERMENTED_SPIDER_EYE)),
                                SlotRef.of(ModItem.BETITO_VOMIT, 4),
                                "Produce 4 cargas de Vómito Tóxico arrojadizas y compatibles con arcos y ballestas."
                        ),
                        ObtainingMethod.info(
                                "Combate Profundo",
                                SlotRef.link(ModItem.BETITO_SPAWN_EGG, "entity_betito"),
                                "Escupido a larga distancia por Betito en los últimos niveles de La Cisterna."
                        )
                )
                .related("entity_betito", "Ver Betito")
                .keywords("vomito betito toxico bilis veneno nausea proyectil arco ballesta crafteo cisterna")
                .build());

        list.add(EncyclopediaEntry.builder("soccer_ball", "Balón de Fútbol")
                .type("Objeto Colocable y Llave de Cancha")
                .category(EncyclopediaCategory.MISC, EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.COMMON)
                .icon(ModItem.SOCCER_BALL)
                .description("Balón colocable de La Cisterna. El jugador solo puede ponerlo y quitarlo como bloque, sin arrojarlo ni dispararlo con arcos o ballestas. Jefes como Claudia Sheinbaum y La Niña Futbolista sí pueden lanzarlo. Al colocarlo en la cancha de La Cisterna invocas por única vez a La Niña Futbolista.")
                .mystery(
                        "Pelota de fútbol necesaria para iniciar el duelo en la cancha sobre La Cisterna.",
                        "Alcanza la quinta etapa o analízala directamente con la Lupa."
                )
                .stats(
                        new StatInfo("Jugador", "Solo colocar y quitar como bloque", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Jefes", "Claudia y Niñas Futbolistas pueden lanzarlo", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Uso único", "Invoca a La Niña Futbolista en la cancha", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Invocación en Cancha", "Coloca en la cancha de La Cisterna el balón que suelta Claudia Sheinbaum para hacer aparecer por primera vez a La Niña Futbolista.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(
                        ObtainingMethod.info(
                                "Botín de El Palacio Nacional",
                                SlotRef.link(ModItem.CLAUDIA_SHEINBAUM_SPAWN_EGG, "entity_claudia_sheinbaum"),
                                "Claudia Sheinbaum lo suelta garantizado al derrotarla."
                        ),
                        ObtainingMethod.info(
                                "Botín de Cancha",
                                SlotRef.link(ModItem.NINA_FUTBOLISTA_SPAWN_EGG, "entity_nina_futbolista"),
                                "También puede caer con veinticinco por ciento de probabilidad al derrotar Niñas Futbolistas en la cancha."
                        )
                )
                .related("entity_nina_fubolita", "Ver La Niña Futbolista")
                .keywords("balon pelota futbol bloque colocar claudia sheinbaum nina futbolista cancha cisterna")
                .build());

        list.add(EncyclopediaEntry.builder("jose_torres_accordion", "Acordeon de José Torres")
                .type("Instrumento / Llave de Jefe")
                .category(EncyclopediaCategory.MISC)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.JOSE_TORRES_ACCORDION)
                .description("Acordeón tradicional norteño que suelta Jefri penstein al ser derrotado. sirve para invocar a José Torres haciendo clic derecho sobre el bloque Cassete de Podcast.")
                .mystery(
                        "Instrumento musical vinculado al segundo gran objetivo de Los MoMos.",
                        "Derrota a Jefri Penstein para abrir la Etapa II o inspecciona el acordeón con la Lupa."
                )
                .stats(
                        new StatInfo("Obtenido de", "Jefri penstein", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Uso", "Clic en Cassete de Podcast", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Invoca a", "José Torres", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Invocar a José Torres", "Haz clic derecho en un Cassete de Podcast para iniciar el Pebepe.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Recompensa de Jefe",
                        SlotRef.link(ModBlocks.JEFRI_MAILBOX, "entity_jefri_penstein"),
                        "Lo suelta Jefri penstein al ser derrotado."
                ))
                .related("podcast_cassette", "Ver Cassete de Podcast")
                .keywords("acordeon jose torres instrumento llave invocar")
                .build());

        list.add(EncyclopediaEntry.builder("toalla_kotex", "Toalla Kotex")
                .type("Proyectil / Munición")
                .category(EncyclopediaCategory.MISC, EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.TOALLA_KOTEX)
                .description("Proyectil arrojadizo muy rápido que inflige fuerte daño y también sirve como munición alternativa para arcos.")
                .mystery(
                        "Proyectil improvisado de gran velocidad hallado en la primera etapa.",
                        "Se revela al activar la Etapa I o al analizar una unidad con la Lupa."
                )
                .stats(
                        new StatInfo("Daño al golpear", "4 corazones", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Cadencia", "Disparo muy rápido", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Sirve en arcos", "Sí", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Lanzamiento Directo", "Haz clic derecho para arrojarla al instante sin necesitar arco.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde conseguirla",
                        SlotRef.link(ModItem.TOALLA_KOTEX, "isla_penstein"),
                        "Botín especial de las batallas en Isla Penstein."
                ))
                .keywords("toalla kotex proyectil flecha arrojadizo")
                .build());

        list.add(EncyclopediaEntry.builder("ice_ball", "Bola de Hielo")
                .type("Proyectil Glacial")
                .category(EncyclopediaCategory.MISC, EncyclopediaCategory.TOOLS)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.ICE_BALL)
                .description("pequeña bola de hielo utilizada por José Torres en su ataque 'La Bola de Hielo Ráfaga'. Se lanza como una bola de nieve, causando más daño que la Toalla Kotex y aplicando Lentitud y Congelación.")
                .mystery(
                        "Munición congelante asociada al jefe de la segunda etapa.",
                        "Avanza a la Etapa II tras Isla Penstein o analízala con la Lupa."
                )
                .stats(
                        new StatInfo("Daño al golpear", "5.5 corazones (11 HP)", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Efecto", "Lentitud II + Congelación", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Sonido", "Impacto de Hielo", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Impacto Glacial", "Congela y ralentiza al objetivo.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(
                        ObtainingMethod.info(
                                "Recompensa de Jefe",
                                SlotRef.link(ModItem.JOSE_TORRES_ACCORDION, "entity_jose_torres"),
                                "La suelta José Torres / Jhoseph towers al ser derrotado."
                        ),
                        ObtainingMethod.info(
                                "Mobs de La Casa de José Torres",
                                SlotRef.link(ModBlocks.PODCAST_CASSETTE, "casa_jose_torres"),
                                "Gusgri, Tía Kari, Carlita y Grupo Firme también tienen probabilidad media (35% total, 17.5% cada una) de soltar Bola de Hielo o FireBall."
                        )
                )
                .related("entity_jose_torres", "Ver Boss José Torres")
                .keywords("bola de hielo ice ball proyectil nieve congelacion jose torres")
                .build());

        list.add(EncyclopediaEntry.builder("marijuana", "Marihuana")
                .type("Cultivo y Potenciador")
                .category(EncyclopediaCategory.MISC, EncyclopediaCategory.FOOD)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.MARIJUANA)
                .description("Hierba god característica de Isla Penstein para los niños (vitor, ya dejalo). Ahora se puede plantar en tierra arada como un cultivo normal (crece lento como la caña de azúcar y no acepta polvo de hueso), armar bloques de Mercancía con 9, o rodear en cruz con 4 unidades cualquier comida en la mesa de crafteo para potenciarla.")
                .mystery(
                        "Reserva aromática escondida en los cuartos de Isla Penstein.",
                        "Desbloquea Etapa I con Pibble o examínala mediante la Lupa."
                )
                .stats(
                        new StatInfo("Cultivo", "Lento (sin polvo de hueso)", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Uso en comida", "Regen I y Resist I (+1) 15s", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde conseguirla",
                        SlotRef.link(ModItem.MARIJUANA, "isla_penstein"),
                        "Se consigue en Isla Penstein o plantándola directamente sobre tierra arada y esperando su crecimiento lento."
                ))
                .related("marijuana_infused_food", "Ver Comida Potenciada")
                .keywords("marijuana marihuana hierba weed cultivo comida potenciada")
                .build());

        list.add(EncyclopediaEntry.builder("tony_coin", "Tony Coin")
                .type("Ficha de Premios")
                .category(EncyclopediaCategory.MISC)
                .icon(ModItem.TONY_COIN)
                .description("Moneda de Tony que acepta la máquina Draftea. Cada moneda puede dar un premio al azar.")
                .stats(
                        new StatInfo("Sirve para", "Girar la Draftea", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Mejores premios", "Diamantes y Manzana Dorada", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModBlocks.DRAFTEA, "Ir a Máquina Draftea", "Ver todos los premios", "draftea")
                )
                .obtaining(ObtainingMethod.info(
                        "Dónde conseguirla",
                        SlotRef.link(ModBlocks.DRAFTEA, "draftea"),
                        "Aparece en cofres de botín por todo el mundo (poco común en aldeas y más frecuente en bastiones y estructuras peligrosas), además de soltarla jefes y enemigos del mod."
                ))
                .related("draftea", "Ver Máquina Draftea")
                .keywords("tony coin moneda ficha casino draftea")
                .build());

        list.add(EncyclopediaEntry.builder("shot_de_yakult", "Shot de Yakult")
                .type("Bebida de Troleo · Casino")
                .category(EncyclopediaCategory.FOOD, EncyclopediaCategory.MISC)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .hiddenUntilDiscovered()
                .icon(ModItem.SHOT_DE_YAKULT)
                .mystery(
                        "Bebida misteriosa servida tras la barra del casino.",
                        "Consíguela en una máquina del casino o analízala con la Lupa."
                )
                .description("Bebida probiótica servida tras la barra del Casino Draftea con lactobacilos de dudosa procedencia. Al tomarla te encoge tamaño bolsillo, te infla como rotoplas o te deja la vista dando vueltas.")
                .stats(
                        new StatInfo("Duración", "20 a 25 segundos", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Efectos", "Chiquito, Gigante o Mareo", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Cómo conseguirlo",
                        SlotRef.link(ModBlocks.DRAFTEA, "draftea"),
                        "Premio muy raro en las Máquinas Draftea y Mesa Draftea Diaz (retirado de la venta directa en el Bar)."
                ))
                .related("draftea", "Ver Máquina Draftea")
                .keywords("shot yakult bebida casino troleo chiquito gigante mareo")
                .build());

        list.add(EncyclopediaEntry.builder("anexador", "Anexador")
                .type("Objeto de Troleo · Patrulla")
                .category(EncyclopediaCategory.MISC)
                .rarity(EncyclopediaRarity.RARE)
                .hiddenUntilDiscovered()
                .icon(ModItem.ANEXADOR)
                .mystery(
                        "Herramienta rara de control preventivo oculta entre premios del casino.",
                        "Consíguela en una máquina del casino o analízala con la Lupa."
                )
                .description("Herramienta preventiva reservada para calmar a un MoMo demasiado alucinado. Clic derecho sobre un amigo fuera de peleas de jefe para inmovilizarlo 6 segundos con el aviso Anexado.")
                .stats(
                        new StatInfo("Retención", "6 segundos", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Recarga", "30 segundos", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Restricción", "No usable junto a jefes", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Cómo conseguirlo",
                        SlotRef.link(ModBlocks.DRAFTEA, "draftea"),
                        "Premio muy raro en las Máquinas Draftea y Mesa Draftea Diaz (ya no se vende en el Bar)."
                ))
                .related("draftea", "Ver Máquina Draftea")
                .keywords("anexador anexado inmovilizar troleo broma casino")
                .build());

        list.add(EncyclopediaEntry.builder("token_fornait", "Token Fornait")
                .type("Trampa de Confeti · Casino")
                .category(EncyclopediaCategory.MISC)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .hiddenUntilDiscovered()
                .icon(ModItem.TOKEN_FORNAIT)
                .mystery(
                        "Ficha sospechosa que esconde una sorpresa festiva al recogerla.",
                        "Consíguela en una máquina del casino o analízala con la Lupa."
                )
                .description("Moneda falsa de dudoso valor que parece un premio especial. Haz Shift + clic derecho para dejarla tirada como trampa: quien intente recogerla sale volando entre confeti sin recibir daño.")
                .stats(
                        new StatInfo("Uso normal", "Detona en tus manos", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Shift + clic", "Trampa en el suelo", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Daño", "Cero (amortiguación incluida)", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Cómo conseguirlo",
                        SlotRef.link(ModBlocks.DRAFTEA, "draftea"),
                        "Premio muy raro en las Máquinas Draftea y Mesa Draftea Diaz (ya no se vende en el Bar)."
                ))
                .related("draftea", "Ver Máquina Draftea")
                .keywords("token fornait pavos trampa confeti troleo casino")
                .build());

        list.add(EncyclopediaEntry.builder("megafono", "Megáfono")
                .type("Anuncios · 3 Usos")
                .category(EncyclopediaCategory.MISC, EncyclopediaCategory.TOOLS)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .hiddenUntilDiscovered()
                .icon(ModItem.MEGAFONO)
                .mystery(
                        "Dispositivo portátil del casino reservado para avisos ruidosos.",
                        "Consíguelo en una máquina del casino o analízalo con la Lupa."
                )
                .description("Altavoz portátil del casino con batería justa para 3 bocinazos. Empuja ligeramente a quien tengas enfrente y suelta avisos comunitarios para todo el grupo cercano.")
                .stats(
                        new StatInfo("Usos máximos", "3 usos", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Alcance", "40 bloques", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Recarga", "5 segundos", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Cómo conseguirlo",
                        SlotRef.link(ModBlocks.DRAFTEA, "draftea"),
                        "Premio muy raro en las Máquinas Draftea y Mesa Draftea Diaz (ya no se vende en el Bar)."
                ))
                .related("draftea", "Ver Máquina Draftea")
                .keywords("megafono bocina altavoz 3 usos anuncio troleo casino")
                .build());

        list.add(EncyclopediaEntry.builder("fire_ball", "FireBall")
                .type("Proyectil / Material de Calor")
                .category(EncyclopediaCategory.MISC, EncyclopediaCategory.TOOLS, EncyclopediaCategory.RESOURCES)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.FIRE_BALL)
                .description("Esfera ígnea obtenida al derrotar Ghasts o Blazes. Se puede lanzar causando muy poco daño y una explosión mínima que no destruye bloques pero prende fuego a los objetivos. También es esencial para forjar Diamantes de calor.")
                .mystery(
                        "Material ígneo dropeado por criaturas del Nether para enfrentar el frío de la Etapa II.",
                        "Supera Isla Penstein para habilitar la Etapa II o analízala con la Lupa."
                )
                .stats(
                        new StatInfo("Botín Ghast", "85% (1–2 + Botín)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Botín Blaze", "55% (1 + Botín)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Impacto directo / área", "1 corazón / 0.75 corazones + Fuego", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Uso clave", "4x FireBall + 1x Diamante", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Lanzamiento incendiario", "Explosión mínima (radio 1.65) sin destrucción de terreno que prende fuego por 4–5 s.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("Forja de calor", "Combina 4 FireBall con 1 Diamante en mesa de crafteo para obtener 1 Diamante de calor.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(
                        ObtainingMethod.info(
                                "Botín de Ghast",
                                SlotRef.of(Items.GHAST_TEAR),
                                "85% de probabilidad de soltar 1 a 2 unidades al matar un Ghast (aumenta con Botín)."
                        ),
                        ObtainingMethod.info(
                                "Botín de Blaze",
                                SlotRef.of(Items.BLAZE_ROD),
                                "55% de probabilidad de soltar 1 unidad al matar un Blaze (aumenta con Botín)."
                        ),
                        ObtainingMethod.info(
                                "Mobs de La Casa de José Torres",
                                SlotRef.link(ModBlocks.PODCAST_CASSETTE, "casa_jose_torres"),
                                "Gusgri, Tía Kari, Carlita y Grupo Firme también tienen probabilidad media (35% total, 17.5% cada una) de soltar FireBall o Bola de Hielo."
                        )
                )
                .related("heat_diamond", "Ver Diamante de calor")
                .keywords("fireball bola fuego ghast blaze diamante calor proyectil prender")
                .build());

        list.add(EncyclopediaEntry.builder("jotwils_upgrade_smithing_template", "Plantilla Jotwils")
                .type("Plantilla de Herrería · Única")
                .category(EncyclopediaCategory.MISC, EncyclopediaCategory.RESOURCES)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.JOTWILS_UPGRADE_SMITHING_TEMPLATE)
                .description("Molde de herrería soltado por Jefri Penstein al ser derrotado. Permite mejorar piezas de Escarlata normal hacia el set térmico Escarlata Jotwils en Mesa de Herrería usando un Diamante de calor.")
                .mystery(
                        "Tablilla de forja térmica oculta en Isla Penstein para preparar el asalto a La Casa de José Torres.",
                        "Derrota a Jefri Penstein en Isla Penstein o analízala con la Lupa."
                )
                .stats(
                        new StatInfo("Botín de", "Jefri Penstein (100%)", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Duplicado", "7 Escarlata + Netherrack/Magma", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Propiedad", "Ignífuga", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .effects(
                        new EffectInfo("Evolución Térmica", "Plantilla Jotwils + Pieza de Escarlata + Diamante de calor -> Escarlata Jotwils.", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new EffectInfo("Counter de José Torres", "Equipa las 4 piezas Jotwils para inmunidad total al congelamiento en la Etapa II.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(
                        ObtainingMethod.info(
                                "Botín de Jefe",
                                SlotRef.link(ModBlocks.JEFRI_MAILBOX, "entity_jefri_penstein"),
                                "Garantizada (x1) al derrotar a Jefri Penstein en Isla Penstein."
                        ),
                        ObtainingMethod.shaped(
                                "Duplicar en Mesa de Crafteo",
                                patternGrid("#T#", "#N#", "###",
                                        '#', SlotRef.link(ModItem.SCARLET_INGOT, "scarlet_ingot"),
                                        'T', SlotRef.of(ModItem.JOTWILS_UPGRADE_SMITHING_TEMPLATE),
                                        'N', SlotRef.of(Blocks.NETHERRACK)),
                                SlotRef.of(ModItem.JOTWILS_UPGRADE_SMITHING_TEMPLATE, 2),
                                "Crea 2 copias usando 7 Lingotes de Escarlata, 1 Netherrack (o Bloque de Magma) y 1 Plantilla Jotwils."
                        )
                )
                .related("heat_diamond", "Ver Diamante de calor")
                .keywords("plantilla jotwils herreria smithing template mejora escarlata calor jefri penstein duplicar")
                .build());

        list.add(EncyclopediaEntry.builder("refined_scarlet_upgrade_smithing_template", "Plantilla de Escarlata Refinada")
                .type("Plantilla de Herrería · Única")
                .category(EncyclopediaCategory.MISC, EncyclopediaCategory.RESOURCES)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE)
                .description("Molde de herrería soltado por José Torres al ser derrotado. Permite evolucionar las 4 piezas de armadura y las 5 herramientas de Escarlata hacia Escarlata Refinada junto con un Lingote de Escarlata Refinada. Puedes duplicarla en Mesa de Crafteo.")
                .mystery(
                        "Tablilla de forja que desbloquea la evolución superior del equipo de Escarlata.",
                        "Derrota a José Torres en la Etapa II o analízala con la Lupa."
                )
                .stats(
                        new StatInfo("Botín de", "José Torres (100%)", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Duplicado", "7 Escarlata + Netherrack", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Propiedad", "Ignífuga", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(
                        ObtainingMethod.info(
                                "Botín de Jefe",
                                SlotRef.link(ModItem.JOSE_TORRES_SPAWN_EGG, "entity_jose_torres"),
                                "Garantizada (x1) al derrotar a José Torres en La Casa de José Torres."
                        ),
                        ObtainingMethod.shaped(
                                "Duplicar en Mesa de Crafteo",
                                patternGrid("#T#", "#N#", "###",
                                        '#', SlotRef.link(ModItem.SCARLET_INGOT, "scarlet_ingot"),
                                        'T', SlotRef.of(ModItem.REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE),
                                        'N', SlotRef.of(Blocks.NETHERRACK)),
                                SlotRef.of(ModItem.REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE, 2),
                                "Crea 2 copias usando 7 Lingotes de Escarlata, 1 Netherrack y 1 Plantilla."
                        )
                )
                .related("refined_scarlet_ingot", "Ver Lingote de Escarlata Refinada")
                .keywords("plantilla herreria smithing template mejora escarlata refinada duplicar jose torres")
                .build());
    }

    private static void registerStructures(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("isla_penstein", "Isla Penstein")
                .type("Estructura / Isla Dungeon")
                .category(EncyclopediaCategory.STRUCTURES)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(Items.FILLED_MAP)
                .description("Una isla privada enorme en medio del océano profundo llena de lujos y los Niños rondando por todos lados. Tiene casitas, una alberca olímpica, un yate atracado y la mansión principal donde esperan los jefes.")
                .mystery(
                        "Primera etapa del recorrido en medio del océano profundo. Sus jefes y los Niños que la rondan se destapan conforme avanza la historia.",
                        "Habla primero con Pibble/Valii/Roque en el Lobby, luego consigue el mapa con Netanyahu en una aldea israelita."
                )
                .stats(
                        new StatInfo("Tamaño", "Isla Gigante", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Bioma", "Océano Profundo", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Cofres de tesoro", "Por toda la Isla", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Jefes", "Pi Didi y Jefri", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .structureContents(
                        StructureFeatureInfo.link(
                                "Gran Residencia Principal y Trono",
                                "Mansión blanca de cuarzo custodiada por Pi Didi. Trae cofres con recompensas de alto nivel.",
                                Items.CHEST,
                                "entity_pi_didi"
                        ),
                        StructureFeatureInfo.link(
                                "Altar y Buzón de Jefri",
                                "Frente a la entrada Norte de la mansión encontrarás el Buzón de Jefri. Entrega ahí una Orden de Arresto para invocar al jefe final.",
                                ModBlocks.JEFRI_MAILBOX,
                                "jefri_mailbox"
                        ),
                        StructureFeatureInfo.of(
                                "Explanada, Alberca y 4 Casillas",
                                "Amplio patio pavimentado con alberca olímpica, fuente de cuarzo, jardines de palmeras, 4 casillas decoradas y 2 helipuertos.",
                                Items.QUARTZ_BLOCK
                        ),
                        StructureFeatureInfo.of(
                                "Muelle Este y Yate de Lujo",
                                "Embarcadero de madera en la costa con un yate blanco amarrado.",
                                Items.OAK_BOAT
                        ),
                        StructureFeatureInfo.link(
                                "Patrullas Hostiles",
                                "Toda la isla está vigilada por Yostin Biber, Fer Ovilla, Valentina Prieta y Vitor Jugo.",
                                Items.IRON_SWORD,
                                "entity_yostin_biber"
                        )
                )
                .structureSteps(
                        StructureStepInfo.link(
                                1,
                                "Prepárate antes de zarpar",
                                "Lleva armadura de Escarlata, buena espada, un Brazalete curativo, comida y totems, además de una Orden de Arresto.",
                                ModItem.SCARLET_CHESTPLATE,
                                "scarlet_chestplate"
                        ),
                        StructureStepInfo.link(
                                2,
                                "Asalta la mansión y vence a Pi Didi",
                                "Cruza los arcos principales, derrota a Pi Didi en el centro del salón y saquea los cofres repartidos dentro de la mansión.",
                                ModItem.SCARLET_SWORD,
                                "entity_pi_didi"
                        ),
                        StructureStepInfo.link(
                                3,
                                "Desafía a Jefri Penstein en su buzón",
                                "Cuando estés listo, acércate al Buzón de Jefri frente a la mansión y usa una Orden de Arresto con clic derecho para iniciar el pebepe.",
                                ModItem.ARREST_WARRANT,
                                "arrest_warrant"
                        ),
                        StructureStepInfo.link(
                                4,
                                "Acaba con su Modo Diablo",
                                "En la segunda mitad del combate, Jefri se torna rojo y ataca con furia. Muévete sin parar, cúrate con tu Brazalete entre golpes y guarda tu Tótem por emergencia.",
                                ModItem.LONTOTEM,
                                "entity_jefri_penstein"
                        )
                )
                .drops(
                        DropInfo.link(ModBlocks.JEFRI_MAILBOX, "Buzón de Jefri", "Altar del jefe", "jefri_mailbox"),
                        DropInfo.link(ModItem.ARREST_WARRANT, "Orden de Arresto", "Llave de invocación", "arrest_warrant"),
                        DropInfo.link(ModItem.LONTOTEM, "Tótems del Mod", "Protección mortal", "lontotem"),
                        DropInfo.link(ModItem.TONY_COIN, "Tony Coin", "Fichas Draftea", "tony_coin")
                )
                .obtaining(ObtainingMethod.info(
                        "Cómo encontrarla",
                        SlotRef.of(Items.FILLED_MAP),
                        "Intercambiando el Mapa de la Isla Penstein con un Israelita."
                ))
                .keywords("isla penstein estructura dungeon oceano mansion jefri pi didi como vencer")
                .build());

        list.add(EncyclopediaEntry.builder("lobby_tower", "Torre ADN del Lobby")
                .type("Estructura Única · Santuario Principal")
                .category(EncyclopediaCategory.STRUCTURES)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.DEATH_MURAL)
                .description("Torre espiral de doble hélice en el spawn inicial de Los MoMos, rodeada por una plaza circular protegida. Dentro nadie recibe daño ni se pueden romper bloques; su azotea funciona como base central de aliados, Mural de Muertes y Waystone principal.")
                .stats(
                        new StatInfo("Aparición", "1 única vez en el spawn", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Protección", "Bloques indestructibles y sin daño", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Waystone", "Lobby Principal (Azotea)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Altura", "Azotea a +58 bloques", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )
                .structureContents(
                        StructureFeatureInfo.link(
                                "Azotea Principal y Aliados",
                                "Reúne a Pibble, Valii Uwu y Roque desde el comienzo, y más adelante recibe a Ziox y a tus aliados reclutados (Charlie Kirk y AMLO).",
                                ModItem.PIBBLE_SPAWN_EGG,
                                "entity_pibble"
                        ),
                        StructureFeatureInfo.link(
                                "Mural y Podio de Muertes",
                                "Tótem interactivo en el costado oeste de la azotea que registra las papeadas del equipo y corona con su cabeza al jugador con más muertes.",
                                ModBlocks.DEATH_MURAL,
                                "death_mural"
                        ),
                        StructureFeatureInfo.of(
                                "Santuario de Misiones Diarias",
                                "Afuera de la entrada sur espera la Máscara flotante para consultar o reclamar la Misión Diaria y la Misión de cada 5 días.",
                                ModItem.LON_TERRY_MASK
                        ),
                        StructureFeatureInfo.of(
                                "Escalinata de Doble Hélice",
                                "Núcleo central con cascadas e iluminación cálida que conecta la plaza inferior con el techo principal de la torre.",
                                Blocks.STONE_BRICKS
                        )
                )
                .structureSteps(
                        StructureStepInfo.link(
                                1,
                                "Inicia la historia en la azotea",
                                "Al aparecer en el mundo, sube o reaparece junto al Waystone 'Lobby Principal' y habla con Pibble y Valii Uwu para recibir la guía inicial y la Lupa.",
                                ModItem.LUPA,
                                "lupa"
                        ),
                        StructureStepInfo.link(
                                2,
                                "Consulta a tus aliados entre etapas",
                                "Regresa entre dungeons para hablar con Roque, entregar objetos clave a Ziox, mejorar la afinidad de tus aliados o revisar el Mural de Muertes.",
                                ModBlocks.DEATH_MURAL,
                                "death_mural"
                        ),
                        StructureStepInfo.of(
                                3,
                                "Reclama Misiones Diarias en la entrada sur",
                                "Baja al exterior sur de la torre e interactúa con la Máscara de Lon Terry flotante para revisar el progreso de tus misiones.",
                                ModItem.LON_TERRY_MASK
                        )
                )
                .obtaining(ObtainingMethod.info(
                        "Cómo llegar",
                        SlotRef.link(ModBlocks.DEATH_MURAL, "death_mural"),
                        "Se genera automáticamente en el spawn inicial del Overworld y cuenta con el Waystone 'Lobby Principal' para volver en cualquier momento."
                ))
                .related("entity_pibble", "Ver Pibble")
                .keywords("lobby torre adn santuario spawn azotea pibble valii roque ziox mural muertes misiones diarias")
                .build());

        list.add(EncyclopediaEntry.builder("draftea_tony_diaz", "Casino Draftea Tony Diaz")
                .type("Estructura Única · Hub Social y Zona Segura")
                .category(EncyclopediaCategory.STRUCTURES)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.CASINO_LIGHT)
                .description("Monumental casino y hub social que se genera cerca del spawn inicial. Dentro ningún jugador recibe daño y el recinto está protegido contra destrucción (Zona Segura).")
                .stats(
                        new StatInfo("Aparición", "1 única vez cerca del spawn", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Protección", "Bloques indestructibles", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Zona Segura", "Invulnerabilidad total (PvP activo)", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Entrada", "Subtítulo Draftea Tony Diaz", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .structureContents(
                        StructureFeatureInfo.link(
                                "Carruseles y Máquinas Draftea",
                                "Dos carruseles centrales gigantes y múltiples hileras de tragamonedas Draftea con sillas giratorias para apostar tus Tony Coins.",
                                ModBlocks.DRAFTEA,
                                "draftea"
                        ),
                        StructureFeatureInfo.link(
                                "Ruleta de Todo o Nada",
                                "Mesa giratoria de apuestas individuales al 50% o Bote PvP entre amigos dentro del salón.",
                                ModBlocks.RULETA_TODO_O_NADA,
                                "ruleta_todo_o_nada"
                        ),
                        StructureFeatureInfo.link(
                                "Mesa Draftea Diaz",
                                "Mesa de apuestas de 5×3 donde puedes apostar minerales y lingotes por premios básicos, medios y altos.",
                                ModBlocks.MESA_DRAFTEA_DIAZ,
                                "mesa_draftea_diaz"
                        ),
                        StructureFeatureInfo.link(
                                "Cabina DJ con Música en Ciclo",
                                "Escenario superior equipado con tornamesas, mezcladora y controlador DJ con lista de pistas en ciclo automático.",
                                ModBlocks.DJ_TURNTABLE,
                                "entity_tony_fase1"
                        ),
                        StructureFeatureInfo.link(
                                "Lounge Bar y Contratos Sociales",
                                "Tony atiende la barra vendiendo comidas, bebidas del bar y el Kit de Tuneo, además de contratos sociales (Shift + clic). Los objetos con habilidades ahora son premios muy raros de las máquinas Draftea.",
                                ModItem.CAJA_MISTERIOSA_DRAFTEA,
                                "caja_misteriosa_draftea"
                        ),
                        StructureFeatureInfo.link(
                                "Letrero Neón y Luces del Casino",
                                "Fachada escalonada iluminada con luces animadas de casino y bloques de luz morada Draftea en arcos, coronas y marquesina.",
                                ModBlocks.CASINO_LIGHT,
                                "casino_light"
                        )
                )
                .structureSteps(
                        StructureStepInfo.link(
                                1,
                                "Ubica el casino saliendo del spawn",
                                "Camina unos 175–220 bloques desde el punto de aparición (normalmente hacia el Norte) buscando la gran fachada colorida.",
                                ModBlocks.CASINO_LIGHT,
                                "casino_light"
                        ),
                        StructureStepInfo.link(
                                2,
                                "Juega, apuesta y toma contratos sociales",
                                "Al entrar aparecerá el subtítulo 'Draftea Tony Diaz'. Habla con Tony o Guardia Tony para abrir tiendas, contratos (Shift + clic) y partidas en Ruleta o Draftea.",
                                ModItem.TONY_COIN,
                                "tony_coin"
                        ),
                        StructureStepInfo.of(
                                3,
                                "Personalización en modo Creativo (Extra)",
                                "Los administradores en modo Creativo pueden modificar detalles del edificio y guardar la plantilla para futuros mundos con el comando /drafteacasino guardar.",
                                Items.COMMAND_BLOCK
                        )
                )
                .related("draftea", "Ver Máquina Draftea")
                .keywords("casino draftea tony diaz estructura hub social dj musica bar contratos caja misteriosa spawn seguro")
                .build());

        list.add(EncyclopediaEntry.builder("aldeas_israelitas", "Aldeas Israelitas")
                .type("Asentamientos del Overworld · Comercio e Historia")
                .category(EncyclopediaCategory.STRUCTURES)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModBlocks.PRIME_MINISTER_CARTOGRAPHY_TABLE)
                .description("Aldeas remodeladas del Overworld con seis paletas arquitectónicas de piedra caliza, arenisca, pizarra y terracota, además de alumbrado urbano mejorado. Aquí viven los Israelitas, trabaja el Primer Ministro Netanyahu en su mesa especial y se libran los asaltos (Raids) encabezados por Hipler.")
                .stats(
                        new StatInfo("Estilos", "6 paletas arquitectónicas", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Población", "Israelitas y Netanyahu", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Cartografía", "Mapas de las 6 Dungeons", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Peligro", "Raids con Hipler en oleada final", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .structureContents(
                        StructureFeatureInfo.link(
                                "Cartografía de Netanyahu",
                                "En la plaza central se instala la Mesa del Primer Ministro junto a Netanyahu, quien vende en orden los mapas de cada gran dungeon y el Isratotem.",
                                ModBlocks.PRIME_MINISTER_CARTOGRAPHY_TABLE,
                                "entity_netanyahu"
                        ),
                        StructureFeatureInfo.link(
                                "Calles, Fachadas y Alumbrado Urbano",
                                "Caminos renovados con postes de iluminación, jardines y casas históricas protegidas contra patrullas hostiles.",
                                Items.EMERALD,
                                "entity_israelita"
                        ),
                        StructureFeatureInfo.link(
                                "Churrumais Perdido (Primera Aldea)",
                                "En la primera aldea israelita descubierta tras hablar con Guardia Tony aparece Churrumais para guiarlo de vuelta a Draftea.",
                                ModItem.CHURRUMAIS_SPAWN_EGG,
                                "entity_churrumais"
                        ),
                        StructureFeatureInfo.link(
                                "Raids y Defensas contra Hipler",
                                "Al iniciar una raid en la aldea deberás repeler a los soldados Mazis hasta derrotar a Hipler y recuperar el Disco de Platino.",
                                ModItem.HIPLER_SPAWN_EGG,
                                "entity_hipler"
                        )
                )
                .structureSteps(
                        StructureStepInfo.link(
                                1,
                                "Localiza una aldea y protege a sus habitantes",
                                "Explora el Overworld hasta encontrar una aldea israelita, analiza a un poblador con tu Lupa y marca el sitio cerca del Waystone más próximo.",
                                Items.EMERALD,
                                "entity_israelita"
                        ),
                        StructureStepInfo.link(
                                2,
                                "Compra mapas de Dungeon con Netanyahu",
                                "Usa la Mesa de Cartografía del Primer Ministro para localizar al instante cada etapa de la historia.",
                                ModBlocks.PRIME_MINISTER_CARTOGRAPHY_TABLE,
                                "entity_netanyahu"
                        ),
                        StructureStepInfo.link(
                                3,
                                "Sobrevive al asalto final de Hipler",
                                "Si provocas una Raid con Mal Presagio, defiende las calles de la aldea hasta vencer a Hipler y reclamar su botín.",
                                ModItem.DISCO_DE_PLATINO,
                                "disco_de_platino"
                        )
                )
                .obtaining(ObtainingMethod.info(
                        "Generación Natural",
                        SlotRef.link(ModBlocks.PRIME_MINISTER_CARTOGRAPHY_TABLE, "prime_minister_cartography_table"),
                        "Aparecen en biomas de aldeas de todo el Overworld con remodelación automática."
                ))
                .related("entity_netanyahu", "Ver Netanyahu")
                .keywords("aldea israelita netanyahu cartografia mapa churrumais hipler raid iluminacion estructura")
                .build());

        list.add(EncyclopediaEntry.builder("mazi_watchtower_base", "Torre Vigía Blindada Mazi")
                .type("Base Militar Mazi · Variante Atalaya")
                .category(EncyclopediaCategory.STRUCTURES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.RARE)
                .icon(Items.POLISHED_BLACKSTONE_BRICKS)
                .description("Fortín Mazi dominado por una atalaya central de 16 bloques de altura con aspillera triple, escalera interior hasta la plataforma almenada y estandarte rojo superior. Incluye puesto de guardia oeste y caseta blindada este con 6 bloques de Mercancía.")
                .mystery(
                        "Atalaya alta de concreto gris y pizarra con mirador almenado y caseta de carga lateral.",
                        "Localiza una base con el Radar de Estructuras o explora el fortín y apúntale con la Lupa."
                )
                .stats(
                        new StatInfo("Altura torre", "16 bloques + mástil", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Mercancía", "6 bloques en caseta este", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Guarnición", "Mazis, Mazisdores y Evoker", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .structureContents(
                        StructureFeatureInfo.link(
                                "Atalaya Central de 3 Niveles",
                                "Torre cuadrada de concreto gris y ladrillo de pizarra con hendiduras de disparo, plataforma superior y capitán ballestero en la azotea.",
                                Items.CROSSBOW,
                                "entity_mazi_pillager"
                        ),
                        StructureFeatureInfo.link(
                                "Caseta Blindada de Alijo (Este)",
                                "Anexo con rejas de hierro, cofre de botín militar y una pila de 6 bloques de Mercancía.",
                                ModBlocks.MERCANCIA,
                                "mercancia"
                        ),
                        StructureFeatureInfo.link(
                                "Garita Oeste y Perímetro Amurallado",
                                "Muros exteriores de pizarra con sacos de tierra y caseta de vigilancia oeste.",
                                ModItem.EXPEDIENTE_CIFRADO_MAZI,
                                "expediente_cifrado_mazi"
                        )
                )
                .structureSteps(
                        StructureStepInfo.link(
                                1,
                                "Ubica la torre con el Radar de Estructuras",
                                "Cambia el Radar a modo Bases Mazis (Shift + clic derecho) y acércate cubriéndote de los tiradores de la cima.",
                                ModItem.RADAR_ESTRUCTURAS,
                                "radar_estructuras"
                        ),
                        StructureStepInfo.link(
                                2,
                                "Despeja la atalaya y la caseta este",
                                "Neutraliza al capitán en lo alto y al Evoker de guardia antes de abrir el cofre de mando y recoger la Mercancía.",
                                ModBlocks.MERCANCIA,
                                "mercancia"
                        )
                )
                .drops(
                        DropInfo.link(ModBlocks.MERCANCIA, "Mercancía", "6 bloques apilados en la caseta este", "mercancia"),
                        DropInfo.link(ModItem.BOTIQUIN_TACTICO, "Botiquín del Fri Fayer", "2 garantizados por base en cofres", "botiquin_tactico"),
                        DropInfo.link(ModItem.EXPEDIENTE_CIFRADO_MAZI, "Expediente Cifrado Mazi", "30% de probabilidad por base en cofre", "expediente_cifrado_mazi")
                )
                .obtaining(ObtainingMethod.info(
                        "Generación Natural",
                        SlotRef.link(ModItem.RADAR_ESTRUCTURAS, "radar_estructuras"),
                        "Se genera en el Overworld dentro del conjunto de Bases Militares Mazis."
                ))
                .related("mazi_military_bases", "Ver Bases Militares Mazis")
                .keywords("torre vigia blindada mazi atalaya estructura base militar mercancia expediente")
                .build());

        list.add(EncyclopediaEntry.builder("mazi_armored_barracks", "Cuartel Blindado Mazi")
                .type("Base Militar Mazi · Variante Dos Alas")
                .category(EncyclopediaCategory.STRUCTURES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.RARE)
                .icon(Items.DEEPSLATE_TILES)
                .description("Complejo militar amurallado dividido en dos grandes alas: dormitorio de tropa al oeste con literas y campo de tiro en el patio central, y sala de mando blindada al este con techo almenado y bóveda interior repleta de Mercancía.")
                .mystery(
                        "Guarnición fortificada de dos edificios enfrentados con patio de tiro central.",
                        "Explora biomas abiertos o usa el Radar de Estructuras y registra el complejo con la Lupa."
                )
                .stats(
                        new StatInfo("Perímetro", "33 x 31 bloques", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Mercancía", "7 bloques en bóveda este", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Guarnición", "Oficiales, tiradores y Evoker", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .structureContents(
                        StructureFeatureInfo.link(
                                "Ala Este: Sala de Mando y Bóveda",
                                "Edificio de ladrillo de pizarra con escalera al techo parapeteado, muro divisor de barrotes, cofre de mando y 7 bloques de Mercancía.",
                                ModBlocks.MERCANCIA,
                                "mercancia"
                        ),
                        StructureFeatureInfo.link(
                                "Ala Oeste: Dormitorio y Armería",
                                "Barracón de concreto gris con cuatro literas militares, cofre de suministros y guardia cuerpo a cuerpo.",
                                Items.IRON_AXE,
                                "entity_mazi_vindicator"
                        ),
                        StructureFeatureInfo.link(
                                "Patio Táctico y Documentos",
                                "Pasillo central rojo con blanco de entrenamiento donde sus cofres pueden guardar el Expediente Cifrado o la Credencial Diplomática.",
                                ModItem.CREDENCIAL_DIPLOMATICA,
                                "credencial_diplomatica"
                        )
                )
                .structureSteps(
                        StructureStepInfo.link(
                                1,
                                "Asegura el patio y los techos",
                                "Elimina primero al capitán de la azotea del Ala Este para evitar fuego cruzado al entrar al patio.",
                                Items.CROSSBOW,
                                "entity_mazi_pillager"
                        ),
                        StructureStepInfo.link(
                                2,
                                "Asalta la bóveda del Ala Este",
                                "Limpia la sala de mando, cruza la abertura hacia la bóveda norte y recoge los 7 bloques de Mercancía y el cofre de mando.",
                                ModBlocks.MERCANCIA,
                                "mercancia"
                        )
                )
                .drops(
                        DropInfo.link(ModBlocks.MERCANCIA, "Mercancía", "7 bloques en la bóveda del Ala Este", "mercancia"),
                        DropInfo.link(ModItem.BOTIQUIN_TACTICO, "Botiquín del Fri Fayer", "2 garantizados por base en cofres", "botiquin_tactico"),
                        DropInfo.link(ModItem.EXPEDIENTE_CIFRADO_MAZI, "Expediente Cifrado Mazi", "30% de probabilidad por base en cofre", "expediente_cifrado_mazi"),
                        DropInfo.link(ModItem.CREDENCIAL_DIPLOMATICA, "Credencial Diplomática", "Botín raro en cofres de bóveda", "credencial_diplomatica")
                )
                .obtaining(ObtainingMethod.info(
                        "Generación Natural",
                        SlotRef.link(ModItem.RADAR_ESTRUCTURAS, "radar_estructuras"),
                        "Se genera en biomas de superficie del Overworld dentro del conjunto de Bases Militares Mazis."
                ))
                .related("mazi_military_bases", "Ver Bases Militares Mazis")
                .keywords("cuartel blindado mazi dos alas estructura boveda mercancia credencial expediente")
                .build());

        list.add(EncyclopediaEntry.builder("mazi_mercancia_depot", "Depósito y Búnker de Mercancía")
                .type("Base Militar Mazi · Variante Búnker")
                .category(EncyclopediaCategory.STRUCTURES)
                .stage(null)
                .hiddenUntilDiscovered()
                .rarity(EncyclopediaRarity.EPIC)
                .icon(Items.BARREL)
                .description("Patio logístico mazi con un camión de carga estacionado, puesto de vigilancia noroeste y almacén conectado por escalinatas de pizarra a un búnker subterráneo custodiado por un Mazi Inmortal con Nazitotem.")
                .mystery(
                        "Patio amurallado con camión militar verde y acceso hacia un búnker enterrado.",
                        "Encuéntralo con el Radar de Estructuras y analízalo directamente con la Lupa."
                )
                .stats(
                        new StatInfo("Niveles", "Patio exterior + Búnker (-4)", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Mercancía", "Hasta 10 bloques en total", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Custodio", "Mazi Inmortal en el sótano", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .structureContents(
                        StructureFeatureInfo.link(
                                "Camión Militar de Carga",
                                "Vehículo verde estacionado en el patio oeste con cabina acristalada y 3 bloques de Mercancía en su plataforma trasera.",
                                ModBlocks.MERCANCIA,
                                "mercancia"
                        ),
                        StructureFeatureInfo.link(
                                "Búnker Subterráneo Blindado",
                                "Escalinata descendente desde el almacén hacia una cámara enterrada de concreto gris con 6 bloques de Mercancía, cofre y Mazi Inmortal.",
                                ModItem.NAZITOTEM,
                                "nazitotem"
                        ),
                        StructureFeatureInfo.link(
                                "Almacén Superior y Garita Noroeste",
                                "Caseta con barroteado de hierro, cofre exterior, tirador elevado y bloque adicional de Mercancía en recepción.",
                                ModItem.CREDENCIAL_DIPLOMATICA,
                                "credencial_diplomatica"
                        )
                )
                .structureSteps(
                        StructureStepInfo.link(
                                1,
                                "Captura el patio y el camión",
                                "Despeja a los guardias de la garita noroeste y del patio para recoger los primeros 3 bloques de Mercancía del camión.",
                                ModBlocks.MERCANCIA,
                                "mercancia"
                        ),
                        StructureStepInfo.link(
                                2,
                                "Desciende al búnker contra el Mazi Inmortal",
                                "Entra al almacén noreste, baja con cuidado por la escalinata al sótano y vence al Mazi Inmortal para reclamar el Nazitotem y los 6 bloques enterrados.",
                                ModItem.NAZITOTEM,
                                "nazitotem"
                        )
                )
                .drops(
                        DropInfo.link(ModBlocks.MERCANCIA, "Mercancía", "3 en camión + 1 arriba + 6 en búnker", "mercancia"),
                        DropInfo.link(ModItem.BOTIQUIN_TACTICO, "Botiquín del Fri Fayer", "2 garantizados por base en cofres", "botiquin_tactico"),
                        DropInfo.link(ModItem.EXPEDIENTE_CIFRADO_MAZI, "Expediente Cifrado Mazi", "30% de probabilidad por base en cofre", "expediente_cifrado_mazi"),
                        DropInfo.link(ModItem.NAZITOTEM, "Nazitotem", "Portado por el Mazi Inmortal", "nazitotem"),
                        DropInfo.link(ModItem.CREDENCIAL_DIPLOMATICA, "Credencial Diplomática", "En cofres de depósito/búnker", "credencial_diplomatica")
                )
                .obtaining(ObtainingMethod.info(
                        "Generación Natural",
                        SlotRef.link(ModItem.RADAR_ESTRUCTURAS, "radar_estructuras"),
                        "Se genera en el Overworld como la variante logística más rica en Mercancía de las Bases Mazis."
                ))
                .related("mazi_military_bases", "Ver Bases Militares Mazis")
                .keywords("deposito bunker mercancia camion mazi inmortal nazitotem estructura base militar")
                .build());

        list.add(EncyclopediaEntry.builder("casa_jose_torres", "Casa de José Torres")
                .type("Dungeon Única / Mansión Colosal")
                .category(EncyclopediaCategory.STRUCTURES)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.PODCAST_CASSETTE)
                .description("Segunda gran dungeon del mod. Es única en todo el mundo y puede aparecer en cualquier bioma con tierra. Mansión de 2 pisos totalmente amueblada y el Cassete de Podcast al lado de la piscina.")
                .mystery(
                        "Segunda etapa del recorrido: una mansión rodeada de agua y vegetación en tierra firme donde aguarda otro enfrentamiento importante.",
                        "Consigue su mapa con un Israelita tras superar Isla Penstein, lleva el Acordeon de José Torres y busca el patio de la piscina."
                )
                .stats(
                        new StatInfo("Tamaño", "Muy grande", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Bioma", "Cualquier bioma con tierra", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Altar", "Cassete al lado de la Piscina", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Jefe Final", "José Torres / Jhoseph towers", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .structureContents(
                        StructureFeatureInfo.link(
                                "Patio Trasero, Piscina y Cassete de Podcast",
                                "Justo al lado de la piscina, el altar con el bloque indestructible Cassete de Podcast.",
                                ModBlocks.PODCAST_CASSETTE,
                                "podcast_cassette"
                        ),
                        StructureFeatureInfo.link(
                                "Mansión de 2 Pisos y Pórtico Monumental",
                                "Custodiada por 4 hordas crecientes al entrar y repleta de cofres con botín propio, barriles de Mangos y dos Cuacktotems ocultos.",
                                ModItem.CUACKTOTEM,
                                "cuacktotem"
                        ),
                        StructureFeatureInfo.link(
                                "Gusgri, Tía Kari, Carlita y Grupo Firme",
                                "Patrullan la mansión y jardines con ataques de dificultad intermedia (entre Isla Penstein y La Casa Blanca) y sueltan prendas decorativas.",
                                ModItem.GRUPO_FIRME_HAT,
                                "entity_grupo_firme"
                        )
                )
                .structureSteps(
                        StructureStepInfo.link(
                                1,
                                "Consigue el Acordeon y la Plantilla Jotwils",
                                "Derrota primero a Jefri Penstein en Isla Penstein para obtener el Acordeon de José Torres y la Plantilla Jotwils.",
                                ModItem.JOTWILS_UPGRADE_SMITHING_TEMPLATE,
                                "jotwils_upgrade_smithing_template"
                        ),
                        StructureStepInfo.link(
                                2,
                                "Forja el Set Escarlata Jotwils (Counter)",
                                "Combina Plantilla Jotwils + piezas de Escarlata + Diamante de calor. Evita llevar Escarlata normal 4/4 porque amplifica el frío mortal de José Torres y Jhoseph towers.",
                                ModItem.JOTWILS_SCARLET_CHESTPLATE,
                                "jotwils_scarlet_chestplate"
                        ),
                        StructureStepInfo.link(
                                3,
                                "Adquiere el mapa de La Casa de José Torres",
                                "Tradea con un Israelita el mapa de La Casa de José Torres una vez hayas superado Isla Penstein.",
                                ModBlocks.PODCAST_CASSETTE,
                                "podcast_cassette"
                        ),
                        StructureStepInfo.link(
                                4,
                                "Invoca a José Torres junto a la Piscina",
                                "Dirígete al patio trasero junto a la piscina, haz clic derecho con el Acordeón sobre el Cassete de Podcast y vence a José Torres / Jhoseph towers.",
                                ModItem.ICE_BALL,
                                "entity_jose_torres"
                        )
                )
                .related("entity_jose_torres", "Ver Boss José Torres")
                .keywords("casa jose torres estructura dungeon tierra mansion piscina cassete podcast jhoseph towers")
                .build());

        list.add(EncyclopediaEntry.builder("casa_blanca", "La Casa Blanca")
                .type("Dungeon Única / Sede Presidencial")
                .category(EncyclopediaCategory.STRUCTURES)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.WHITE_HOUSE_MAILBOX)
                .description("Tercera gran dungeon del mod. Única en todo el Overworld en biomas terrestres templados. Incluye jardines Monumentales, Rose Garden, Helipuerto Marine One, Oficina Oval, Salas de Estado y la Gran Zona Principal de Conferencias donde habita Charlie Kirk junto a Donald Trump en Fase 2.")
                .mystery(
                        "Tercera gran fortaleza en el Overworld, protegida por rejas blancas y vigilancia armada por todos sus jardines.",
                        "Completa primero la Casa de José Torres, recibe la misión con un NPC aliado y presenta el Permiso para portar armas en la reja Sur."
                )
                .stats(
                        new StatInfo("Tamaño", "448 x 448 bloques", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Bioma", "Terrestre sin nieve", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Altar", "Buzón en la entrada Sur", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Jefe / Subjefe", "Charlie Kirk / Donald Trump", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .structureContents(
                        StructureFeatureInfo.link(
                                "Buzón de la Casa Blanca (Entrada Sur)",
                                "Justo junto a la reja de entrada principal encontrarás el Buzón de la Casa Blanca. Usa un Permiso para portar armas para invocar a Charlie Kirk.",
                                ModBlocks.WHITE_HOUSE_MAILBOX,
                                "white_house_mailbox"
                        ),
                        StructureFeatureInfo.link(
                                "Gran Zona Principal de Conferencias",
                                "Imponente salón interior de doble altura con podio presidencial donde Charlie Kirk invoca al subjefe Donald Trump al pasar a Fase 2.",
                                ModItem.DONALD_TRUMP_SPAWN_EGG,
                                "entity_donald_trump"
                        ),
                        StructureFeatureInfo.link(
                                "Servicio Secreto y Jardines",
                                "Patrullas de agentes con pistola, rifle y bazooka alrededor del Rose Garden, Estanque Este y Helipuerto con el Marine One.",
                                ModItem.GUARD_ROCKET,
                                "entity_white_house_guard_rifle"
                        )
                )
                .structureSteps(
                        StructureStepInfo.link(
                                1,
                                "Consigue el Permiso para portar armas",
                                "Obtén el documento oficial con sello azul para activar la invocación en la entrada.",
                                ModItem.GUN_PERMIT,
                                "gun_permit"
                        ),
                        StructureStepInfo.link(
                                2,
                                "Deposita el permiso en el Buzón de la Casa Blanca",
                                "Acércate a la reja exterior e interactúa con el Buzón de la Casa Blanca.",
                                ModBlocks.WHITE_HOUSE_MAILBOX,
                                "white_house_mailbox"
                        ),
                        StructureStepInfo.link(
                                3,
                                "Entra al Salón Principal de Conferencias",
                                "Cruza el Pórtico y el gran vestíbulo hasta el Salón Principal de Conferencias para iniciar el combate contra Charlie Kirk.",
                                ModBlocks.WHITE_HOUSE_MAILBOX,
                                "entity_charlie_kirk"
                        ),
                        StructureStepInfo.link(
                                4,
                                "Ultimo tiro",
                                "Al quedar a poca vida sube a la segunda planta y con francotirador pre instalado acaba con charlie kirk dandole en el cuello.",
                                ModBlocks.WHITE_HOUSE_MAILBOX,
                                "white_house_mailbox"
                        )
                )
                .related("entity_charlie_kirk", "Ver Jefe Charlie Kirk")
                .keywords("casa blanca white house dungeon charlie kirk oficina oval marine one conferencia buzon permiso")
                .build());

        list.add(EncyclopediaEntry.builder("palacio_nacional", "El Palacio Nacional de México")
                .type("Dungeon Única / Sede Histórica")
                .category(EncyclopediaCategory.STRUCTURES)
                .stage(DungeonStage.PALACIO_NACIONAL)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(Items.BELL)
                .description("Cuarta gran dungeon del mod. el Palacio Nacional de México y la Plaza de la Constitución (El Zócalo). Las explosiones no rompen bloques y ningún mob normal de Minecraft puede aparecer dentro.")
                .mystery(
                        "Cuarta sede monumental frente a la Plaza de la Constitución, dividida entre el combate previo en el Zócalo y el gran patio interior.",
                        "Avanza primero por La Casa Blanca y prepárate con tu mejor equipo antes de cruzar la explanada hacia la puerta principal."
                )
                .stats(
                        new StatInfo("Tamaño", "480 x 480 bloques", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Protección", "Anti explosiones y sin mobs vanilla", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Patrullas", "4 unidades políticas únicas", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Frente (Zócalo)", "Mini-Jefe: AMLO", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Interior", "Jefa Final: Claudia Sheinbaum", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .structureContents(
                        StructureFeatureInfo.of(
                                "Plaza de la Constitución (El Zócalo)",
                                "Explanada monumental con la Bandera de México, anillo ceremonial de la Piedra del Sol, patrullas de Militantes, Servidores, Voceros y Granaderos, y la Estatua de AMLO frente al palacio para invocar y derrotar a AMLO.",
                                Items.GREEN_BANNER
                        ),
                        StructureFeatureInfo.of(
                                "Gran Patio Central de Claudia Sheinbaum",
                                "Colosal arena interior con el Estrado Presidencial y la Casilla Electoral.",
                                Items.GOLD_BLOCK
                        ),
                        StructureFeatureInfo.of(
                                "3 Plantas de Salones Históricos",
                                "Incluye Escaleras Imperiales con murales, Tesorería y Bóveda Real, Despacho Presidencial, Salón de Gabinete, Salón Morisco, Recinto Parlamentario, Biblioteca Madero, Cocinas Reales con barriles de Chocolate del Bienestar, Patios Botánicos y cofres de tesoro.",
                                Items.CHEST
                        )
                )
                .structureSteps(
                        StructureStepInfo.link(
                                1,
                                "Consigue la Cabecita de algodón",
                                "Supera La Casa Blanca venciendo a Charlie Kirk y Donald Trump para recibir la Cabecita de algodón necesaria en el Zócalo.",
                                ModItem.CABECITA_DE_ALGODON,
                                "cabecita_de_algodon"
                        ),
                        StructureStepInfo.link(
                                2,
                                "Invoca y vence a AMLO en el Zócalo",
                                "Coloca la Cabecita de algodón en la Estatua de AMLO frente al palacio para obtener la INE al derrotarlo.",
                                ModBlocks.AMLO_STATUE,
                                "entity_amlo"
                        ),
                        StructureStepInfo.link(
                                3,
                                "Usa la INE en la Casilla Electoral",
                                "Cruza hasta el Patio Central y presenta la INE en la Casilla Electoral para enfrentar a Claudia Sheinbaum (todo el equipo debe estar en la dungeon).",
                                ModBlocks.CASILLA_ELECTORAL,
                                "entity_claudia_sheinbaum"
                        )
                )
                .related("entity_claudia_sheinbaum", "Ver Jefa Final Claudia Sheinbaum")
                .keywords("palacio nacional mexico zocalo plaza constitucion campana dolores dungeon jefe final mini jefe")
                .build());

        list.add(EncyclopediaEntry.builder("cisterna", "La Cisterna")
                .type("Dungeon Subterránea Acuatica de Quinta Etapa")
                .category(EncyclopediaCategory.STRUCTURES)
                .stage(DungeonStage.CISTERNA)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.CISTERNA_HATCH)
                .description("Penúltima dungeon antes de ir al End por Anti-Lon Terry. En medio de un bosque con niebla y con avisos de zona clausurada se esconde una cancha de fútbol. Al colocar el Balón de Fútbol sobre el pasto de la cancha aparece por primera vez La Niña Futbolista, y al vencerla abres la tapa hacia la cisterna inundada en su mitad inferior, llena de nueve oleadas crecientes hasta el fondo donde está Debani.")
                .mystery(
                        "Bosque cubierto de niebla perpetua de día y de noche alrededor de una cancha solitaria.",
                        "Termina El Palacio Nacional o explora la superficie y la espiral submarina usando la Lupa."
                )
                .stats(
                        new StatInfo("Superficie", "240 por 240 bloques", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Interior", "Espiral casi inundada", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Mini Jefe", "La Niña Futbolista", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Jefa Final", "Debani", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .structureContents(
                        StructureFeatureInfo.of(
                                "Bosque de desaparecidos y Cancha de futbol",
                                "Bosque cubierto por niebla densa día y noche, marcado con avisos de peligro en árboles y suelo, y patrullado por las madres buscadoras y unas cuantas feministas.",
                                Items.OAK_LOG
                        ),
                        StructureFeatureInfo.of(
                                "La Cisterna",
                                "Camino descendente azul con múltiples vueltas, barrera central infranqueable para evitar saltos directos, bolsas de aire en muros y ventilas de burbujas en el fondo.",
                                Items.LIGHT_BLUE_CONCRETE
                        ),
                        StructureFeatureInfo.of(
                                "Debani",
                                "Arena sumergida hasta el fondo iluminada por linternas marinas que se apagan cuando Debani baja de la mitad de vida.",
                                Items.SEA_LANTERN
                        )
                )
                .structureSteps(
                        StructureStepInfo.link(
                                1,
                                "Invoca y Derrota a La Niña Futbolista",
                                "Coloca el Balón de Fútbol que suelta Claudia Sheinbaum sobre la cancha para invocarla y conseguir la Ubicación de Debani.",
                                ModItem.SOCCER_BALL,
                                "entity_nina_fubolita"
                        ),
                        StructureStepInfo.link(
                                2,
                                "Abre la Tapa de la Cisterna y Desciende la Espiral de bajada",
                                "Haz clic derecho sobre la tapa de la Cisterna para abrir, cruza el puente cerrado y despeja las nueve oleadas crecientes hasta el fondo inundado.",
                                ModBlocks.CISTERNA_HATCH,
                                "cisterna_hatch"
                        ),
                        StructureStepInfo.link(
                                3,
                                "Despierta a Debani",
                                "Con todo el grupo dentro de La Cisterna, usa la Ubicación de Debani sobre debani tirada en el centro del fondo.",
                                ModItem.ABYSS_SCROLL,
                                "entity_dama_del_abismo"
                        )
                )
                .related("entity_dama_del_abismo", "Ver Jefa Debani")
                .keywords("cisterna etapa 5 dungeon bosque niebla cancha la nina futbolista debani ubicacion espiral submarina")
                .build());

        list.add(EncyclopediaEntry.builder("anti_lon_terry_dungeon", "Zona Anti")
                .type("Sexta Gran Dungeon · Islas Exteriores del End")
                .category(EncyclopediaCategory.STRUCTURES)
                .stage(DungeonStage.ANTI_LON_TERRY)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.ANTI_FORCE_FIELD)
                .description("La última dungeon del mod sobre el vacío en las islas exteriores del End. ('Zona Anti - Puente') ahi anda esperando Anti Lon Terry con sus clones glitcheados.")
                .mystery(
                        "Zona suspendida sobre el End, enlazada desde una isla exterior con un puente y un gran cubo.",
                        "Supera La Cisterna para revelar la etapa final o inspecciona su arquitectura en El End con la Lupa."
                )
                .stats(
                        new StatInfo("Dimensión", "Islas Exteriores del End", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Explanada", "57 x 57", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Descansos", "8 min libres tras cada ronda de clones", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Contención", "Campo de Fuerza", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Jefe Final", "Anti Lon Terry + 4 Clones Anti", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .structureContents(
                        StructureFeatureInfo.of(
                                "Puente del End y Waystone 'Zona Anti - Puente'",
                                "Calzada elevada que une la isla exterior con el Cubo Colosal de Entrada y trae un Waystone al arranque del puente para volver fácil cuando caigan o en los descansos.",
                                Blocks.PURPUR_BLOCK
                        ),
                        StructureFeatureInfo.of(
                                "Constelación de Cubos y Parkour",
                                "Cerca de 80 cubos flotantes sólidos, huecos e inclinados en 3D que arman el parkour de 10 saltos hasta la explanada.",
                                Blocks.SMOOTH_QUARTZ
                        ),
                        StructureFeatureInfo.link(
                                "Explanada Principal y Campo de Fuerza",
                                "Arena sellada durante combate por una cúpula dorada y se desactiva 8 minutos después de cada ronda de clones Anti para que se preparen.",
                                ModBlocks.ANTI_FORCE_FIELD,
                                "anti_force_field"
                        )
                )
                .structureSteps(
                        StructureStepInfo.of(
                                1,
                                "Cruza el puente en El End",
                                "Ubica Zona Anti con el mapa de Netanyahu, activa el Waystone 'Zona Anti - Puente' al principio, sube al cubo grande y entra con equipo de Astralita Crómica.",
                                Items.ENDER_EYE
                        ),
                        StructureStepInfo.of(
                                2,
                                "Completa la Primera Pelea",
                                "Salta entre los cubos hasta la Explanada Principal. Al bajar Fase 1 de Anti Lon Terry salen juntos Anti Jefri y Anti José Torres; al tumbarlos se abre un descanso de 8 minutos.",
                                Blocks.PEARLESCENT_FROGLIGHT
                        ),
                        StructureStepInfo.link(
                                3,
                                "Segunda Ronda de Clones y Fase Final TOP 1",
                                "Después de Fase 2 toca bajar juntos a Anti Charlie (con Anti Trump) y Anti Claudia. tras otro descanso de 8 minutos viene la Fase 3 a pura distancia porque los tiros del arco de astralita sí atraviesan el campo.",
                                ModBlocks.ANTI_FORCE_FIELD,
                                "entity_anti_lon_terry"
                        )
                )
                .related("entity_anti_lon_terry", "Ver Jefe Final Anti Lon Terry")
                .keywords("zona anti lon terry dungeon 6 end puente waystone cubos arte moderno parkour explanada campo fuerza clones")
                .build());
    }

    public static List<StatInfo> buildGearStats(ItemConvertible item, List<StatInfo> extraStats) {
        ItemStack stack = new ItemStack(item);
        List<StatInfo> stats = new ArrayList<>();

        AttributeModifiersComponent modifiers = stack.get(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        if (modifiers != null) {
            for (AttributeModifiersComponent.Entry entry : modifiers.modifiers()) {
                RegistryEntry<EntityAttribute> attr = entry.attribute();
                double value = entry.modifier().value();
                EntityAttributeModifier.Operation op = entry.modifier().operation();

                if (attr.equals(EntityAttributes.ATTACK_DAMAGE)) {
                    if (op == EntityAttributeModifier.Operation.ADD_VALUE) {
                        stats.add(new StatInfo("Daño", formatHeartsOrPts(1.0 + value), EncyclopediaEntry.RED_STAT_COLOR));
                    } else {
                        stats.add(new StatInfo("Fuerza extra", formatPercent(value), EncyclopediaEntry.RED_STAT_COLOR));
                    }
                } else if (attr.equals(EntityAttributes.ARMOR) && op == EntityAttributeModifier.Operation.ADD_VALUE) {
                    stats.add(new StatInfo("Defensa", formatNumber(value) + " puntos", EncyclopediaEntry.CYAN_STAT_COLOR));
                }
            }
        }

        if (stack.getMaxDamage() > 0) {
            stats.add(new StatInfo("Durabilidad", stack.getMaxDamage() + " usos", EncyclopediaEntry.GREEN_STAT_COLOR));
        }

        stats.addAll(extraStats);
        return stats;
    }

    public static List<StatInfo> buildConsumableStats(ItemConvertible item, List<StatInfo> extraStats) {
        ItemStack stack = new ItemStack(item);
        List<StatInfo> stats = new ArrayList<>();
        FoodComponent food = stack.get(DataComponentTypes.FOOD);
        if (food != null) {
            stats.add(new StatInfo("Alimento", formatNumber(food.nutrition() / 2.0) + " muslos", EncyclopediaEntry.GREEN_STAT_COLOR));
        }
        stats.addAll(extraStats);
        return stats;
    }

    public static List<EffectInfo> buildConsumableEffects(ItemConvertible item, List<EffectInfo> extraEffects) {
        ItemStack stack = new ItemStack(item);
        List<EffectInfo> effects = new ArrayList<>();
        ConsumableComponent consumable = stack.get(DataComponentTypes.CONSUMABLE);
        if (consumable != null) {
            collectConsumeEffects(consumable.onConsumeEffects(), effects);
        }
        effects.addAll(extraEffects);
        return effects;
    }

    static List<EffectInfo> buildDeathProtectionEffects(ItemConvertible item, List<EffectInfo> extraEffects) {
        ItemStack stack = new ItemStack(item);
        List<EffectInfo> effects = new ArrayList<>();
        DeathProtectionComponent protection = stack.get(DataComponentTypes.DEATH_PROTECTION);
        if (protection != null) {
            collectConsumeEffects(protection.deathEffects(), effects);
        }
        effects.addAll(extraEffects);
        return effects;
    }

    private static void collectConsumeEffects(List<ConsumeEffect> consumeEffects, List<EffectInfo> target) {
        for (ConsumeEffect effect : consumeEffects) {
            if (effect instanceof ApplyEffectsConsumeEffect applyEffects) {
                float chance = applyEffects.probability();
                for (StatusEffectInstance instance : applyEffects.effects()) {
                    String name = Text.translatable(instance.getTranslationKey()).getString();
                    String roman = toRoman(instance.getAmplifier() + 1);
                    int seconds = Math.max(1, instance.getDuration() / 20);
                    String detail = seconds + " seg";
                    if (chance < 0.999F) {
                        detail += " con " + Math.round(chance * 100.0F) + " por ciento";
                    }
                    target.add(new EffectInfo(name + " " + roman, detail, EncyclopediaEntry.CYAN_STAT_COLOR));
                }
            }
        }
    }

    public static List<StatInfo> buildEntityStats(
            EntityType<? extends LivingEntity> entityType,
            List<StatInfo> extraStats
    ) {
        List<StatInfo> stats = new ArrayList<>();
        if (DefaultAttributeRegistry.hasDefinitionFor(entityType)) {
            DefaultAttributeContainer container = DefaultAttributeRegistry.get(entityType);
            if (container.has(EntityAttributes.MAX_HEALTH)) {
                double hp = container.getValue(EntityAttributes.MAX_HEALTH);
                stats.add(new StatInfo(
                        "Vida",
                        formatNumber(hp / 2.0) + " corazones o " + formatNumber(hp) + " puntos",
                        EncyclopediaEntry.RED_STAT_COLOR
                ));
            }
            if (container.has(EntityAttributes.ATTACK_DAMAGE)) {
                double dmg = container.getValue(EntityAttributes.ATTACK_DAMAGE);
                stats.add(new StatInfo("Daño", formatHeartsOrPts(dmg), EncyclopediaEntry.GOLD_STAT_COLOR));
            }
            if (container.has(EntityAttributes.ARMOR)) {
                double armor = container.getValue(EntityAttributes.ARMOR);
                if (armor > 0.0) {
                    stats.add(new StatInfo("Defensa", formatNumber(armor), EncyclopediaEntry.CYAN_STAT_COLOR));
                }
            }
        }
        stats.addAll(extraStats);
        return stats;
    }

    public static List<SlotRef> patternGrid(
            String r0, String r1, String r2,
            Object... keyPairs
    ) {
        Map<Character, SlotRef> lookup = new LinkedHashMap<>();
        for (int i = 0; i + 1 < keyPairs.length; i += 2) {
            lookup.put((Character) keyPairs[i], (SlotRef) keyPairs[i + 1]);
        }
        String[] rows = {r0, r1, r2};
        List<SlotRef> grid = new ArrayList<>(9);
        for (int row = 0; row < 3; row++) {
            String line = row < rows.length ? rows[row] : "   ";
            for (int col = 0; col < 3; col++) {
                char c = col < line.length() ? line.charAt(col) : ' ';
                grid.add(lookup.getOrDefault(c, SlotRef.empty()));
            }
        }
        return grid;
    }

    private static String formatHeartsOrPts(double hp) {
        return formatNumber(hp / 2.0) + " corazones o " + formatNumber(hp) + " de daño";
    }

    private static String formatNumber(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.01) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String formatPercent(double ratio) {
        long pct = Math.round(ratio * 100.0);
        return (pct >= 0 ? "mas " : "menos ") + Math.abs(pct) + " por ciento";
    }

    private static String toRoman(int level) {
        return switch (level) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(level);
        };
    }
}
