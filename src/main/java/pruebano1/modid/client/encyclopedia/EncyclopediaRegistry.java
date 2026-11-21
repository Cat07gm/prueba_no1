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

/**
 * Central catalog registering player-facing descriptions, stats, crafting recipes,
 * 3D entities, and structure guides for the Lon Terry mod.
 */
public final class EncyclopediaRegistry {

    private static List<EncyclopediaEntry> entries;
    private static Map<String, EncyclopediaEntry> byId;

    private EncyclopediaRegistry() {
    }

    public static synchronized List<EncyclopediaEntry> getEntries() {
        ensureInitialized();
        return entries;
    }

    @Nullable
    public static synchronized EncyclopediaEntry getById(@Nullable String id) {
        if (id == null) {
            return null;
        }
        ensureInitialized();
        return byId.get(id);
    }

    public static List<EncyclopediaEntry> filter(EncyclopediaCategory category, String rawQuery) {
        String query = EncyclopediaEntry.normalizeForSearch(rawQuery);
        List<EncyclopediaEntry> result = new ArrayList<>();
        for (EncyclopediaEntry entry : getEntries()) {
            if (entry.belongsTo(category) && entry.matchesQuery(query)) {
                result.add(entry);
            }
        }
        return result;
    }

    private static void ensureInitialized() {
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

        // Ordenar manteniendo el orden interno por etapas (Base -> Etapa I -> II -> III -> IV)
        list.sort((a, b) -> Integer.compare(stageSortRank(a.getStage()), stageSortRank(b.getStage())));

        Map<String, EncyclopediaEntry> map = new LinkedHashMap<>();
        for (EncyclopediaEntry entry : list) {
            map.put(entry.getId(), entry);
        }
        entries = Collections.unmodifiableList(list);
        byId = Collections.unmodifiableMap(map);
    }

    private static int stageSortRank(@Nullable DungeonStage stage) {
        return stage == null ? 0 : stage.ordinal() + 1;
    }

    private static void registerResources(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("scarlet_ingot", "Lingote de Escarlata")
                .type("Material / Lingote")
                .category(EncyclopediaCategory.RESOURCES)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.SCARLET_INGOT)
                .description("Lingote de escarlata. Es el material principal para fabricar armas, herramientas, armaduras, brazaletes y las alas Scarty rumbo a Isla Penstein.")
                .mystery(
                        "Aleación carmesí necesaria para equipar a Los MoMos antes de cruzar hacia Isla Penstein.",
                        "Pídele el primer encargo a Pibble en el Lobby o analiza un Lingote de Escarlata con la Lupa."
                )
                .stats(
                        new StatInfo("Calidad", "ligeramente superior al Diamante", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Usos principales", "Armas, Armadura, Alas y objetos especiales")
                )
                .obtaining(
                        ObtainingMethod.smelting(
                                "Horno",
                                SlotRef.link(ModBlocks.SCARLET_ORE, "scarlet_ore"),
                                SlotRef.of(ModItem.SCARLET_INGOT),
                                "Funde Mena de Escarlata para obtener lingotes."
                        ),
                        ObtainingMethod.blasting(
                                "Alto Horno (Más rápido)",
                                SlotRef.link(ModBlocks.SCARLET_ORE, "scarlet_ore"),
                                SlotRef.of(ModItem.SCARLET_INGOT),
                                "También funciona con la mena de pizarra profunda."
                        ),
                        ObtainingMethod.shapeless(
                                "Mesa de Crafteo",
                                List.of(SlotRef.link(ModBlocks.SCARLET_BLOCK, "scarlet_block")),
                                SlotRef.of(ModItem.SCARLET_INGOT, 9),
                                "Recupera 9 lingotes al deshacer un Bloque de Escarlata."
                        )
                )
                .keywords("scarlet ingot mineral lingote metal fundir")
                .build());

        list.add(EncyclopediaEntry.builder("scarlet_ore", "Mena de Escarlata")
                .type("Mineral Subterráneo")
                .category(EncyclopediaCategory.RESOURCES, EncyclopediaCategory.BLOCKS)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModBlocks.SCARLET_ORE)
                .description("Mineral poco común escondido bajo tierra. Al picarlo obtienes el bloque para fundirlo en un Horno o Alto Horno.")
                .mystery(
                        "Veta subterránea rojiza oculta en galerías de piedra media.",
                        "Desbloquea la Etapa I hablando con Pibble o apunta tu Lupa al bloque en una cueva."
                )
                .stats(
                        new StatInfo("Altura recomendada", "Nivel 0 a 16", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Herramienta mínima", "Pico de Hierro")
                )
                .drops(
                        DropInfo.link(ModItem.SCARLET_INGOT, "Lingote de Escarlata", "Al fundir en horno", "scarlet_ingot")
                )
                .obtaining(ObtainingMethod.info(
                        "Minería",
                        SlotRef.of(Items.IRON_PICKAXE),
                        "Búscalo en cuevas y minas entre las capas 0 y 16. Necesitas al menos un Pico de Hierro."
                ))
                .keywords("ore mena piedra mineral picar")
                .build());

        list.add(EncyclopediaEntry.builder("deepslate_scarlet_ore", "Mena de Escarlata de Pizarra")
                .type("Mineral Profundo")
                .category(EncyclopediaCategory.RESOURCES, EncyclopediaCategory.BLOCKS)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModBlocks.DEEPSLATE_SCARLET_ORE)
                .description("Variante profunda de la Mena de Escarlata. Es más dura de picar, pero aparece con mayor frecuencia en las cuevas más bajas.")
                .mystery(
                        "Veta de escarlata comprimida entre capas profundas de pizarra.",
                        "Recibe la misión de Etapa I o examina este mineral bajo tierra usando la Lupa."
                )
                .stats(
                        new StatInfo("Altura recomendada", "Nivel -64 a -1", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Herramienta mínima", "Pico de Hierro")
                )
                .drops(
                        DropInfo.link(ModItem.SCARLET_INGOT, "Lingote de Escarlata", "Al fundir en horno", "scarlet_ingot")
                )
                .obtaining(ObtainingMethod.info(
                        "Minería Profunda",
                        SlotRef.of(Items.IRON_PICKAXE),
                        "Encuéntralo en las profundidades de pizarra entre -64 y -1. Requiere Pico de Hierro o superior."
                ))
                .keywords("deepslate ore mena pizarra profunda")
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
                .type("Armadura / Élitros Blindados")
                .category(EncyclopediaCategory.ARMOR, EncyclopediaCategory.ACCESSORIES)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.SCARTY)
                .description("Élytras evolucionados con Escarlata, diamante y membranas de fantasma. Te permiten volar por el cielo mientras conservas armadura, fuerza extra y amortiguación contra caídas.")
                .mystery(
                        "Alas blindadas que combinan planeo y defensa pectoral en una sola pieza.",
                        "Se revelan al recibir la misión de Etapa I o al pasar la Lupa sobre ellas."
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

        SlotRef templateRef = SlotRef.link(ModItem.REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE, "refined_scarlet_upgrade_smithing_template");
        SlotRef refinedIngot = SlotRef.link(ModItem.REFINED_SCARLET_INGOT, "refined_scarlet_ingot");

        list.add(EncyclopediaEntry.builder("refined_scarlet_helmet", "Casco de Escarlata Refinada")
                .type("Armadura / Cabeza")
                .category(EncyclopediaCategory.ARMOR)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.REFINED_SCARLET_HELMET)
                .description("Casco reforzado con incrustaciones irregulares de Netherita y cuernos asimétricos de Escarlata. Al vestir las 4 piezas activa Fragmentos Cortantes e inmunidad al fuego.")
                .mystery(
                        "Yelmo con cuernos de fundición imperfecta diseñado para resistir La Casa Blanca.",
                        "Derrota a José Torres para abrir Etapa III o analízalo con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.REFINED_SCARLET_HELMET, List.of(
                        new StatInfo("Dureza", "+3.5", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Resistencia empuje", "+12%", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Reparación", "Lingote de Escarlata Refinada")
                )))
                .effects(
                        new EffectInfo("Bonus 4/4: Fragmentos Cortantes", "Los picos sobresalientes devuelven 2 corazones de daño al atacante.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("Bonus 4/4: Inmunidad Ígnea", "Otorga Resistencia al Fuego e inmunidad total contra fuego y lava.", EncyclopediaEntry.GOLD_STAT_COLOR)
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
                .type("Armadura / Torso")
                .category(EncyclopediaCategory.ARMOR)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.REFINED_SCARLET_CHESTPLATE)
                .description("Coraza pesada con hombreras de Netherita sin fundir del todo y picos de Escarlata y Netherita sobresalientes en espalda y pecho. Parte central del set de Escarlata Refinada.")
                .mystery(
                        "Blindaje pectoral con espolones dorsales, púas en hombros y núcleo carmesí.",
                        "Completa Casa de José Torres o examínala con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.REFINED_SCARLET_CHESTPLATE, List.of(
                        new StatInfo("Dureza", "+3.5", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Resistencia empuje", "+12%", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Reparación", "Lingote de Escarlata Refinada")
                )))
                .effects(
                        new EffectInfo("Bonus 4/4: Fragmentos Cortantes", "Los picos sobresalientes devuelven 2 corazones de daño al atacante.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("Bonus 4/4: Inmunidad Ígnea", "Otorga Resistencia al Fuego e inmunidad total contra fuego y lava.", EncyclopediaEntry.GOLD_STAT_COLOR)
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
                .type("Armadura / Piernas")
                .category(EncyclopediaCategory.ARMOR)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.REFINED_SCARLET_LEGGINGS)
                .description("Grebas blindadas con hebilla de escoria, rodilleras y picos en muslos y caderas. Aportan dureza y resistencia al empuje superior a la Netherita.")
                .mystery(
                        "Protección de piernas con fragmentos irregulares de Escarlata y Netherita.",
                        "Desbloquea Etapa III con José Torres o usa la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.REFINED_SCARLET_LEGGINGS, List.of(
                        new StatInfo("Dureza", "+3.5", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Resistencia empuje", "+12%", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Reparación", "Lingote de Escarlata Refinada")
                )))
                .effects(
                        new EffectInfo("Bonus 4/4: Fragmentos Cortantes", "Los picos sobresalientes devuelven 2 corazones de daño al atacante.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("Bonus 4/4: Inmunidad Ígnea", "Otorga Resistencia al Fuego e inmunidad total contra fuego y lava.", EncyclopediaEntry.GOLD_STAT_COLOR)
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
                .type("Armadura / Pies")
                .category(EncyclopediaCategory.ARMOR)
                .stage(DungeonStage.CASA_BLANCA)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.REFINED_SCARLET_BOOTS)
                .description("Botas con espinilleras de Netherita, aletas en los tobillos y espuelas traseras sobresalientes. Completan las 4 piezas necesarias para activar el bonus completo.")
                .mystery(
                        "Calzado reforzado con espolones metálicos para asaltar La Casa Blanca.",
                        "Derrota a José Torres o analízalas con la Lupa."
                )
                .statsSupplier(() -> buildGearStats(ModItem.REFINED_SCARLET_BOOTS, List.of(
                        new StatInfo("Dureza", "+3.5", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Resistencia empuje", "+12%", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Reparación", "Lingote de Escarlata Refinada")
                )))
                .effects(
                        new EffectInfo("Bonus 4/4: Fragmentos Cortantes", "Los picos sobresalientes devuelven 2 corazones de daño al atacante.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("Bonus 4/4: Inmunidad Ígnea", "Otorga Resistencia al Fuego e inmunidad total contra fuego y lava.", EncyclopediaEntry.GOLD_STAT_COLOR)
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
                .description("Reliquia portátil que cura salud al instante cuando haces clic derecho.")
                .mystery(
                        "Amuleto de emergencia que recupera vida sin consumir comida ni pociones.",
                        "Habla con Pibble sobre el primer objetivo o analízalo con la Lupa."
                )
                .stats(
                        new StatInfo("Curación", "4 corazones", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Recarga", "25 seg", EncyclopediaEntry.CYAN_STAT_COLOR),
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
                        "También puedes mejorarlo rodeándolo de oro."
                ))
                .related("golden_scarlet_bracelet", "Ver Mejora Dorada")
                .keywords("bracelet brazalete curacion vida")
                .build());

        list.add(EncyclopediaEntry.builder("golden_scarlet_bracelet", "Brazalete de Escarlata Dorado")
                .type("Accesorio Mejorado")
                .category(EncyclopediaCategory.ACCESSORIES)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.GOLDEN_SCARLET_BRACELET)
                .description("Versión mejorada del Brazalete de Escarlata. Restaura más vida en menos tiempo de espera y te da Prisa Minera al usarlo.")
                .mystery(
                        "Evolución dorada del brazalete carmesí con mejor curación y prisa minera.",
                        "Se habilita con Etapa I o escaneándolo con la Lupa en la mano secundaria."
                )
                .stats(
                        new StatInfo("Curación", "6 corazones", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Recarga", "22 seg", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Usos", "80 cargas"),
                        new StatInfo("Bono extra", "Prisa Minera I (10s)")
                )
                .effects(
                        new EffectInfo("Curación Mayor", "Clic derecho recupera 6 corazones al instante.", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new EffectInfo("Prisa Minera I", "Picas más rápido durante 10 segundos al activarlo.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.shaped(
                        "Mesa de Crafteo",
                        patternGrid("GGG", "GBG", "GGG",
                                'G', SlotRef.of(Items.GOLD_INGOT),
                                'B', SlotRef.link(ModItem.SCARLET_BRACELET, "scarlet_bracelet")),
                        SlotRef.of(ModItem.GOLDEN_SCARLET_BRACELET),
                        "Mejora un Brazalete de Escarlata rodeándolo con 8 lingotes de oro."
                ))
                .keywords("bracelet brazalete dorado oro curar haste")
                .build());
    }

    private static void registerTotems(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("nazitotem", "Nazitotem")
                .type("Tótem Especial")
                .category(EncyclopediaCategory.TOTEMS)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.NAZITOTEM)
                .description("Tótem especial que evita que mueras cuando lo llevas en la mano")
                .mystery(
                        "Tótem de dudosa procedencia capaz de frenar una caída mortal en combate.",
                        "Desbloquea Etapa I con Pibble o analízalo mediante la Lupa."
                )
                .stats(
                        new StatInfo("Protección", "Evita 1 muerte"),
                        new StatInfo("Uso", "En cualquier mano")
                )
                .effectsSupplier(() -> buildDeathProtectionEffects(ModItem.NAZITOTEM, List.of(
                        new EffectInfo("Segunda Oportunidad", "Se consume automáticamente ante un golpe mortal.", EncyclopediaEntry.RED_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Cómo conseguirlo",
                        SlotRef.link(ModItem.NAZITOTEM, "isla_penstein"),
                        "Se consigue explorando Isla Penstein y enemistandote con los Nazillagers."
                ))
                .keywords("totem nazitotem inmortal muerte")
                .build());

        list.add(EncyclopediaEntry.builder("isratotem", "Isratotem")
                .type("Tótem Protector")
                .category(EncyclopediaCategory.TOTEMS)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.ISRATOTEM)
                .description("Tótem avanzado que te salva de morir y otorga 5 corazones dorados extra de protección")
                .mystery(
                        "Tótem con escudo de absorción ligado a ciertos mercaderes de la isla.",
                        "Activa Etapa I con un NPC aliado o regístralo antes con la Lupa."
                )
                .stats(
                        new StatInfo("Escudo extra", "5 corazones dorados", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Uso", "En cualquier mano")
                )
                .effectsSupplier(() -> buildDeathProtectionEffects(ModItem.ISRATOTEM, List.of(
                        new EffectInfo("Escudo Dorado", "Garantiza 5 corazones de Absorción justo al revivir.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Cómo conseguirlo",
                        SlotRef.link(ModItem.ISRATOTEM, "isla_penstein"),
                        "Recompensa especial ligada a Isla Penstein y Aliandote con los Israelitas."
                ))
                .keywords("totem isratotem absorcion")
                .build());

        list.add(EncyclopediaEntry.builder("lontotem", "Lontotem")
                .type("Tótem Supremo")
                .category(EncyclopediaCategory.TOTEMS)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.LONTOTEM)
                .description("El tótem más poderoso del mod. Si recibes un golpe letal, te mantiene con vida, te rodea con 8 corazones dorados extra y desata poderosas bendiciones.")
                .mystery(
                        "Seguro de vida definitivo cuando las peleas de Los MoMos se ponen feas.",
                        "Disponible al iniciar la Etapa I o tras escanear un ejemplar con la Lupa."
                )
                .stats(
                        new StatInfo("Escudo máximo", "8 corazones dorados", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new StatInfo("Uso", "En cualquier mano")
                )
                .effectsSupplier(() -> buildDeathProtectionEffects(ModItem.LONTOTEM, List.of(
                        new EffectInfo("Doble Vida", "Te protege con 8 corazones de Absorción y fuertes mejoras temporales.", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Reliquia Épica",
                        SlotRef.link(ModItem.LONTOTEM, "isla_penstein"),
                        "Tesoro supremo para los combates más canijos de Lon Terry."
                ))
                .keywords("totem lontotem epico doble vida")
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

        list.add(EncyclopediaEntry.builder("draftea", "Máquina Draftea")
                .type("Máquina de Premios")
                .category(EncyclopediaCategory.BLOCKS, EncyclopediaCategory.MISC)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModBlocks.DRAFTEA)
                .description("Inserta un Tony Coin haciendo clic derecho para ponerla a girar y llevarte recompensas al azar... o regalar tus coins a la casa.")
                .stats(
                        new StatInfo("Costo por giro", "1 Tony Coin", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Premio", "No Garantizado al girar", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .drops(
                        DropInfo.of(Items.EXPERIENCE_BOTTLE, "Frasco de Experiencia", "x8 (25%)"),
                        DropInfo.of(Items.IRON_INGOT, "Lingote de Hierro", "x8 (25%)"),
                        DropInfo.of(Items.STRING, "Hilo", "x8 (25%)"),
                        DropInfo.of(Items.GOLD_INGOT, "Lingote de Oro", "x5 (15%)"),
                        DropInfo.of(Items.DIAMOND, "Diamante", "x2 (5%)"),
                        DropInfo.of(Items.GOLDEN_APPLE, "Manzana Dorada", "x1 (5%)")
                )
                .obtaining(ObtainingMethod.info(
                        "Cómo usarla",
                        SlotRef.link(ModItem.TONY_COIN, "tony_coin"),
                        "Ten un Tony Coin en la mano y haz clic derecho en la máquina."
                ))
                .related("tony_coin", "Ver Tony Coin")
                .keywords("draftea casino tragamonedas maquina premio")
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

        list.add(EncyclopediaEntry.builder("ruleta_todo_o_nada", "Ruleta de Todo o Nada")
                .type("Mesa de Apuestas · Casino")
                .category(EncyclopediaCategory.BLOCKS)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModBlocks.RULETA_TODO_O_NADA)
                .description("Mesa giratoria en el corazón de Draftea Tony Diaz con dos modos de juego: Doble o Nada individual al 50% con rachas acumulables, o Bote entre MoMos donde varios amigos apuestan y uno solo se lleva la bolsa entera.")
                .stats(
                        new StatInfo("Monedas", "Tony Coin, Escarlata o Diamante", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Modo 1", "Doble o Nada (hasta 512)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Modo 2", "Bote PvP (2 a 8 MoMos)", EncyclopediaEntry.GREEN_STAT_COLOR)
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
    }

    private static void registerEntities(List<EncyclopediaEntry> list) {
        list.add(EncyclopediaEntry.builder("entity_pibble", "Pibble")
                .type("Primer Aliado · NPC Principal")
                .category(EncyclopediaCategory.ENTITIES)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.PIBBLE_SPAWN_EGG)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.PIBBLE,
                        94.0F, 25.0F, 0.36F, 0.0F, 6.0F, false
                ))
                .description("Compañero ligero que flota en la cima de la Torre del Lobby apenas Los MoMos ponen un pie en el mundo. Te ubica cuando no sabes qué rumbo tomar y te sigue junto al hombro si se lo pides.")
                .mystery(
                        "Alguien pequeño aguarda flotando en silencio sobre el punto más alto del refugio inicial.",
                        "Lo encuentras apenas apareces en la azotea de la Torre del Lobby, frente al Waystone central."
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
                .description("El gran jefe de Isla Penstein. Llega con una entrada y música god; cuando pierde suficiente vida entra en su temible Modo Diablo de MrStiven.")
                .mystery(
                        "El dueño absoluto de la isla privada en medio del océano profundo. Su expediente permanece bloqueado hasta que un NPC aliado te encomiende la misión.",
                        "Habla con Pibble (Objetivo actual) o con algún Tony del casino para recibir la misión de Isla Penstein, luego usa una Orden de arresto en el Buzón de Jefri."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.JEFRI_PENSTEIN, List.of(
                        new StatInfo("Peligro", "Jefe Final", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Fases", "Normal / Modo Diablo", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Modo Diablo", "Segunda fase agresiva donde su cuerpo brilla en rojo. Usa el botón de arriba para ver cómo luce.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("Cómo invocarlo", "Usa una Orden de Arresto en el Buzón de Jefri de la isla.", EncyclopediaEntry.CYAN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Invocación",
                        SlotRef.link(ModItem.ARREST_WARRANT, "arrest_warrant"),
                        "Lleva una Orden de Arresto al Buzón de Jefri en la entrada de la mansión de Isla Penstein."
                ))
                .related("jefri_mailbox", "Ver Buzón de Jefri")
                .keywords("jefri penstein boss jefe devil modo diablo")
                .build());

        list.add(EncyclopediaEntry.builder("entity_jose_torres", "José Torres / Jhoseph towers")
                .type("Jefe Final · Entidad")
                .category(EncyclopediaCategory.ENTITIES)
                .stage(DungeonStage.CASA_JOSE_TORRES)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModItem.JOSE_TORRES_ACCORDION)
                .entityPreview(new EntityPreviewConfig(
                        () -> ModEntities.JOSE_TORRES,
                        50.0F, 13.0F, 1.05F, 22.0F, 8.0F, true
                ))
                .description("El jefe final invocado en el Cassete de Podcast del Escenario del Podcast con el Acordeon de José Torres. Posee 4 ataques especiales.")
                .mystery(
                        "Segundo gran objetivo: una figura rodeada de lujos que solo se revela tras completar Isla Penstein o examinarlo con la Lupa.",
                        "Supera Isla Penstein para habilitar la Etapa II y lleva el Acordeon de José Torres al Cassete de Podcast."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.JOSE_TORRES, List.of(
                        new StatInfo("Fase 1", "José Torres (Traje Negro/Dorado)", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Fase 2", "Jhoseph towers (Blanco + Empuje)", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Bola de Hielo Ráfaga", "5.5 - 6.5 ❤ + Congelación", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Una Bola de Hielo", "14 - 16 ❤ + Explosión", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Dialecto / Zombies", "9-11 ❤ / 3-6 Zombies", EncyclopediaEntry.GREEN_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("1. Zombies", "Invoca de 3 a 6 zombies con partículas del virus T. En Fase 2 tienen Fuerza I y pueden aparecer equipados.", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new EffectInfo("2. Dialecto", "Flota muy alto elevando a los jugadores con él, los empuja provocando mucho daño.", EncyclopediaEntry.RED_STAT_COLOR),
                        new EffectInfo("3. La Bola de Hielo Ráfaga", "Dispara ráfagas de Bolas de Hielo más fuertes que la Toalla Kotex que aplican Lentitud y Congelación.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("4. Una Bola de Hielo", "Se eleva mientras habla bien raro cargando una gigantesca bola de hielo y la lanza al jugador más cercano causando daño masivo y empuje en área.", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new EffectInfo("Fase 2: Jhoseph towers", "Al 50% de vida viste su traje blanco y empuja violentamente a quienes se acerquen causando gran daño (7.5 ❤).", EncyclopediaEntry.PURPLE_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.ICE_BALL, "Bola de Hielo", "x16–24 (100%)", "ice_ball"),
                        DropInfo.link(ModItem.LONTOTEM, "Lontotem", "x1 (100%)", "lontotem"),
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
                .description("El temible jefe de La Casa Blanca. Ataca rápido durante la Fase 1 y, al bajar al 50% de vida, duplica su enfriamiento entre ataques para pelear en equipo tras invocar a Donald Trump.")
                .mystery(
                        "Orador fuertemente escoltado tras las rejas de La Casa Blanca. Su ficha y la de sus escoltas permanecen ocultas hasta alcanzar la Etapa III.",
                        "Derrota a José Torres para desbloquear la Etapa III y lleva el Permiso para portar armas al buzón Sur."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.CHARLIE_KIRK, List.of(
                        new StatInfo("Cadencia Fase 1 / 2", "3.75 s / 7.5 s", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Barra de Jefe", "Azul Presidencial", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Refuerzo Fase 2", "Invoca a Donald Trump", EncyclopediaEntry.RED_STAT_COLOR)
                )))
                .effects(
                        new EffectInfo("Círculo de Armas y Telequinesis", "Alterna ráfagas de rifles/bazookas en 360° y telequinesis con Efecto Epstein a ritmo veloz en Fase 1.", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new EffectInfo("Segunda Fase: Dúo Presidencial", "Al 50% de vida duplica el cooldown de sus ataques y llama al subjefe Donald Trump; Charlie no muere hasta vencer primero a Trump.", EncyclopediaEntry.PURPLE_STAT_COLOR),
                        new EffectInfo("Cómo invocarlo", "Usa el Permiso para portar armas en el Buzón de la Casa Blanca de la entrada Sur.", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .drops(
                        DropInfo.link(ModItem.SCARLET_INGOT, "Lingote de Escarlata", "x8–12 (100%)", "scarlet_ingot"),
                        DropInfo.link(ModItem.TONY_COIN, "Tony Coin", "x12–20 (100%)", "tony_coin"),
                        DropInfo.link(ModItem.LONTOTEM, "Lontotem", "x1 (100%)", "lontotem")
                )
                .obtaining(ObtainingMethod.info(
                        "Invocación",
                        SlotRef.link(ModBlocks.WHITE_HOUSE_MAILBOX, "white_house_mailbox"),
                        "Deposita un Permiso para portar armas en el Buzón de la Casa Blanca y entra al Salón de Conferencias."
                ))
                .related("entity_donald_trump", "Ver Subjefe Donald Trump")
                .keywords("charlie kirk jefe boss casa blanca white house conferencia permiso armas trump")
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
                .description("Subjefe de corbata roja invocado por Charlie Kirk al comenzar la Fase 2. Toma la iniciativa ofensiva con 3 ataques especiales seguidos mientras Charlie ataca a mitad de ritmo.")
                .mystery(
                        "Figura presidencial de respaldo en La Casa Blanca. No aparece listado hasta que alcances la Etapa III o lo analices con la Lupa.",
                        "Completa Casa de José Torres para abrir Etapa III y lleva a Charlie Kirk por debajo del 50% de vida."
                )
                .statsSupplier(() -> buildEntityStats(ModEntities.DONALD_TRUMP, List.of(
                        new StatInfo("Estilo", "Solo Ataques Especiales", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Cadencia", "2.4 s entre especiales", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Rol", "Subjefe en Fase 2", EncyclopediaEntry.CYAN_STAT_COLOR)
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
                        "Es invocado automáticamente por Charlie Kirk al iniciar su Segunda Fase dentro del Salón de Conferencias."
                ))
                .related("entity_charlie_kirk", "Ver Jefe Charlie Kirk")
                .keywords("donald trump subjefe corbata roja casa blanca muro fronterizo narco arancel charlie kirk")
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
                .description("Subjefe que custodia el salón del trono dentro de la Gran Residencia Principal en Isla Penstein. Golpea muy duro cuerpo a cuerpo, así que no vayas sin buena armadura.")
                .mystery(
                        "Guardián de confianza dentro de la residencia principal de Isla Penstein; se revela cuando un NPC te da los detalles del primer encargo.",
                        "Habla con Pibble (Objetivo actual) o algún Tony del casino y cruza los arcos principales de la mansión en Isla Penstein."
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
                .description("victima en la Isla Penstein que acompaña a los demas niños para impedir que alcances la mansión.")
                .mystery(
                        "Otro integrante de la escolta que vigila el acceso hacia la mansión principal de la isla.",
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
                .obtaining(ObtainingMethod.info(
                        "Recompensa de Jefe",
                        SlotRef.link(ModItem.JOSE_TORRES_ACCORDION, "entity_jose_torres"),
                        "La suelta José Torres / Jhoseph towers al ser derrotado."
                ))
                .related("entity_jose_torres", "Ver Boss José Torres")
                .keywords("bola de hielo ice ball proyectil nieve congelacion jose torres")
                .build());

        list.add(EncyclopediaEntry.builder("marijuana", "Marihuana")
                .type("Consumible Especial")
                .category(EncyclopediaCategory.MISC, EncyclopediaCategory.FOOD)
                .stage(DungeonStage.ISLA_PENSTEIN)
                .icon(ModItem.MARIJUANA)
                .description("Hierba god característica de Isla Penstein para los niños (vitor, ya dejalo).")
                .mystery(
                        "Reserva aromática escondida en los cuartos de Isla Penstein.",
                        "Desbloquea Etapa I con Pibble o examínala mediante la Lupa."
                )
                .statsSupplier(() -> buildConsumableStats(ModItem.MARIJUANA, List.of(
                        new StatInfo("Origen", "Isla Penstein", EncyclopediaEntry.GREEN_STAT_COLOR)
                )))
                .effectsSupplier(() -> buildConsumableEffects(ModItem.MARIJUANA, List.of(
                        new EffectInfo("Humo Verde", "Libera nubes de humo aromático verde.", EncyclopediaEntry.GREEN_STAT_COLOR)
                )))
                .obtaining(ObtainingMethod.info(
                        "Dónde conseguirla",
                        SlotRef.link(ModItem.MARIJUANA, "isla_penstein"),
                        "Se encuentra en el botín temático de Isla Penstein."
                ))
                .keywords("marijuana marihuana hierba weed consumible")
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
                        "Consíguela explorando Isla Penstein y derrotando enemigos del mod."
                ))
                .related("draftea", "Ver Máquina Draftea")
                .keywords("tony coin moneda ficha casino draftea")
                .build());

        list.add(EncyclopediaEntry.builder("shot_de_yakult", "Shot de Yakult")
                .type("Bebida de Troleo · Casino")
                .category(EncyclopediaCategory.FOOD, EncyclopediaCategory.MISC)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.SHOT_DE_YAKULT)
                .description("Bebida probiótica servida tras la barra del Casino Draftea con lactobacilos de dudosa procedencia. Al tomarla te encoge tamaño bolsillo, te infla como rotoplas o te deja la vista dando vueltas.")
                .stats(
                        new StatInfo("Duración", "20 a 25 segundos", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Efectos", "Chiquito, Gigante o Mareo", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Cómo conseguirlo",
                        SlotRef.link(ModItem.TONY_COIN, "entity_tony_fase1"),
                        "Vendido por Tony en el Lounge Bar del casino y en premios de las máquinas Draftea."
                ))
                .related("entity_tony_fase1", "Ver Bartender Tony")
                .keywords("shot yakult bebida casino troleo chiquito gigante mareo")
                .build());

        list.add(EncyclopediaEntry.builder("anexador", "Anexador")
                .type("Objeto de Troleo · Patrulla")
                .category(EncyclopediaCategory.MISC)
                .rarity(EncyclopediaRarity.RARE)
                .icon(ModItem.ANEXADOR)
                .description("Herramienta preventiva reservada para calmar a un MoMo demasiado alucinado. Clic derecho sobre un amigo fuera de peleas de jefe para inmovilizarlo 6 segundos con el aviso Anexado.")
                .stats(
                        new StatInfo("Retención", "6 segundos", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Recarga", "30 segundos", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Restricción", "No usable junto a jefes", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Cómo conseguirlo",
                        SlotRef.link(ModItem.TONY_COIN, "entity_tony_fase1"),
                        "A la venta en el bar de Tony o como premio raro en las mesas del casino."
                ))
                .related("entity_tony_fase1", "Ver Bartender Tony")
                .keywords("anexador anexado inmovilizar troleo broma casino")
                .build());

        list.add(EncyclopediaEntry.builder("token_fornait", "Token Fornait")
                .type("Trampa de Confeti · Casino")
                .category(EncyclopediaCategory.MISC)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.TOKEN_FORNAIT)
                .description("Moneda falsa de dudoso valor que parece un premio especial. Haz Shift + clic derecho para dejarla tirada como trampa: quien intente recogerla sale volando entre confeti sin recibir daño.")
                .stats(
                        new StatInfo("Uso normal", "Detona en tus manos", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Shift + clic", "Trampa en el suelo", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Daño", "Cero (amortiguación incluida)", EncyclopediaEntry.GREEN_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Cómo conseguirlo",
                        SlotRef.link(ModItem.TONY_COIN, "entity_tony_fase1"),
                        "Disponible en el Lounge Bar por Tony Coins y en premios de las máquinas Draftea."
                ))
                .related("draftea", "Ver Máquina Draftea")
                .keywords("token fornait pavos trampa confeti troleo casino")
                .build());

        list.add(EncyclopediaEntry.builder("megafono", "Megáfono")
                .type("Anuncios · 3 Usos")
                .category(EncyclopediaCategory.MISC, EncyclopediaCategory.TOOLS)
                .rarity(EncyclopediaRarity.UNCOMMON)
                .icon(ModItem.MEGAFONO)
                .description("Altavoz portátil del casino con batería justa para 3 bocinazos. Empuja ligeramente a quien tengas enfrente y suelta avisos comunitarios para todo el grupo cercano.")
                .stats(
                        new StatInfo("Usos máximos", "3 usos", EncyclopediaEntry.RED_STAT_COLOR),
                        new StatInfo("Alcance", "40 bloques", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Recarga", "5 segundos", EncyclopediaEntry.GOLD_STAT_COLOR)
                )
                .obtaining(ObtainingMethod.info(
                        "Cómo conseguirlo",
                        SlotRef.link(ModItem.TONY_COIN, "entity_tony_fase1"),
                        "Se compra en el Lounge Bar de Tony o sale como premio en la Draftea."
                ))
                .related("entity_tony_fase1", "Ver Bartender Tony")
                .keywords("megafono bocina altavoz 3 usos anuncio troleo casino")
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
                .description("Una enorme isla privada en medio del océano profundo llena de lujos y niños. Alberga sus casitas pa los niños, una alberca olímpica, un yate atracado y la mansión principal donde te esperan los gods.")
                .mystery(
                        "Primera etapa del recorrido en medio del océano profundo. Sus jefes y escoltas se revelan en tu libro al hablar con un NPC aliado.",
                        "Habla con Pibble en la azotea del Lobby (Objetivo actual) o con algún Tony del casino para encargar el asalto, luego consigue el mapa con un Israelita."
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

        list.add(EncyclopediaEntry.builder("draftea_tony_diaz", "Casino Draftea Tony Diaz")
                .type("Estructura Única · Zona Segura")
                .category(EncyclopediaCategory.STRUCTURES)
                .rarity(EncyclopediaRarity.EPIC)
                .icon(ModBlocks.CASINO_LIGHT)
                .description("Monumental casino único que se genera cerca del spawn inicial. Dentro ningún jugador recibe daño y el recinto está protegido contra destrucción (Zona Segura).")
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
                                "Letrero Neón y Luces del Casino",
                                "Fachada escalonada iluminada con luces animadas de casino y bloques de luz morada Draftea en arcos, coronas y marquesina.",
                                ModBlocks.CASINO_LIGHT,
                                "casino_light"
                        ),
                        StructureFeatureInfo.link(
                                "Mesas de Blackjack, Bar y Mezzanine VIP",
                                "Ala este con mesas de juego, zona norte con barra de bar y escalinatas hacia el balcón VIP y escenario musical del segundo piso.",
                                ModBlocks.DRAFTEA_LIGHT,
                                "draftea_light"
                        ),
                        StructureFeatureInfo.link(
                                "Refugio Seguro de Jugadores",
                                "Al cruzar la entrada recibes invulnerabilidad completa contra todo daño mientras juegas o convives con el resto de Los MoMos.",
                                ModItem.TONY_COIN,
                                "tony_coin"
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
                                "Entra y juega tus Tony Coins",
                                "Al entrar aparecerá el subtítulo 'Draftea Tony Diaz'. No podrás romper ni colocar bloques en supervivencia, pero sí podrás usar el waystone y serás invulnerable mientras usas las máquinas Draftea.",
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
                .keywords("casino draftea tony diaz estructura spawn seguro invulnerable tragamonedas")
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
                                "Casilla de Jose torres con buen loot y el chance de enfrentarte a esa cosa.",
                                ModItem.JOSE_TORRES_ACCORDION,
                                "entity_jose_torres"
                        )
                )
                .structureSteps(
                        StructureStepInfo.link(
                                1,
                                "Consigue el Acordeon de José Torres",
                                "Derrota primero a Jefri penstein en la Isla Penstein para obtener el Acordeon de José Torres.",
                                ModItem.JOSE_TORRES_ACCORDION,
                                "jose_torres_accordion"
                        ),
                        StructureStepInfo.link(
                                2,
                                "Adquiere el mapa de La Casa de José Torres",
                                "Tradea con un Israelita el mapa de La Casa de José Torres una vez hayas conseguido el Acordeon de José Torres en la Isla Penstein y úsalo en el Cassete de Podcast.",
                                ModBlocks.PODCAST_CASSETTE,
                                "podcast_cassette"
                        ),
                        StructureStepInfo.link(
                                3,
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
                                "Acércate a la reja Sur exterior e interactúa con el Buzón de la Casa Blanca.",
                                ModBlocks.WHITE_HOUSE_MAILBOX,
                                "white_house_mailbox"
                        ),
                        StructureStepInfo.link(
                                3,
                                "Entra al Salón Principal de Conferencias",
                                "Cruza el Pórtico Sur y el gran vestíbulo hasta el Salón Principal de Conferencias para iniciar el combate contra Charlie Kirk.",
                                ModBlocks.WHITE_HOUSE_MAILBOX,
                                "entity_charlie_kirk"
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
                .description("Cuarta y casi última gran dungeon del mod. Recreación colosal de 480x480 bloques del Palacio Nacional de México y la Plaza de la Constitución (El Zócalo) con su Asta Bandera Monumental, toldos rojos, Campana de Dolores, salones históricos de 3 plantas y dos grandes arenas de jefe. Las explosiones no rompen bloques y ningún mob normal de Minecraft puede aparecer dentro.")
                .mystery(
                        "Cuarta sede monumental frente a la Plaza de la Constitución, dividida entre el combate previo en el Zócalo y el gran patio interior.",
                        "Avanza primero por La Casa Blanca y prepárate con tu mejor equipo antes de cruzar la explanada hacia la puerta principal."
                )
                .stats(
                        new StatInfo("Tamaño", "480 x 480 bloques", EncyclopediaEntry.GOLD_STAT_COLOR),
                        new StatInfo("Protección", "Anti-explosiones y sin mobs vanilla", EncyclopediaEntry.GREEN_STAT_COLOR),
                        new StatInfo("Frente (Zócalo)", "Mini-Jefe: ???", EncyclopediaEntry.CYAN_STAT_COLOR),
                        new StatInfo("Interior", "Boss Final: ???", EncyclopediaEntry.RED_STAT_COLOR)
                )
                .structureContents(
                        StructureFeatureInfo.of(
                                "Plaza de la Constitución (El Zócalo) y Arena del Mini-Jefe",
                                "Explanada monumental con la gigantesca Bandera de México y el anillo ceremonial de la Piedra del Sol enfrente del palacio para derrotar primero al Mini-Jefe.",
                                Items.GREEN_BANNER
                        ),
                        StructureFeatureInfo.of(
                                "Gran Patio Central / Salón Magno del Jefe Final",
                                "Colosal arena interior libre de obstáculos rodeada por 3 pisos de arcadas virreinales y domo abovedado de cristal y oro, con el Gran Estrado Presidencial al Norte.",
                                Items.GOLD_BLOCK
                        ),
                        StructureFeatureInfo.of(
                                "3 Plantas de Salones Históricos",
                                "Incluye Escaleras Imperiales con murales, Tesorería y Bóveda Real, Despacho Presidencial, Salón de Gabinete, Salón Morisco, Recinto Parlamentario, Biblioteca Madero, Patios Botánicos y cofres de tesoro.",
                                Items.CHEST
                        )
                )
                .structureSteps(
                        StructureStepInfo.link(
                                1,
                                "Conquista antes La Casa Blanca",
                                "Sigue el orden oficial (Isla Penstein -> Casa de José Torres -> Casa Blanca -> Palacio Nacional) derrotando primero a Charlie Kirk para no recibir la advertencia de progresión.",
                                ModBlocks.WHITE_HOUSE_MAILBOX,
                                "casa_blanca"
                        ),
                        StructureStepInfo.of(
                                2,
                                "Enfrenta primero al Mini-Jefe en el Zócalo",
                                "En la explanada frontal del Palacio Nacional deberás vencer primero al Mini-Jefe antes de desafiar al Jefe Final en el interior.",
                                Items.IRON_SWORD
                        ),
                        StructureStepInfo.of(
                                3,
                                "Combate Final dentro del Palacio Nacional",
                                "Cruza la Puerta Central y el Gran Vestíbulo Imperial hasta el enorme Patio Central abovedado para el enfrentamiento definitivo (todos los jugadores deben estar en la dungeon al invocar).",
                                ModItem.LONTOTEM
                        )
                )
                .related("casa_blanca", "Ver Dungeon Anterior")
                .keywords("palacio nacional mexico zocalo plaza constitucion campana dolores dungeon jefe final mini jefe")
                .build());
    }

    private static List<StatInfo> buildGearStats(ItemConvertible item, List<StatInfo> extraStats) {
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
                    stats.add(new StatInfo("Defensa", "+" + formatNumber(value), EncyclopediaEntry.CYAN_STAT_COLOR));
                }
            }
        }

        if (stack.getMaxDamage() > 0) {
            stats.add(new StatInfo("Durabilidad", stack.getMaxDamage() + " usos", EncyclopediaEntry.GREEN_STAT_COLOR));
        }

        stats.addAll(extraStats);
        return stats;
    }

    private static List<StatInfo> buildConsumableStats(ItemConvertible item, List<StatInfo> extraStats) {
        ItemStack stack = new ItemStack(item);
        List<StatInfo> stats = new ArrayList<>();
        FoodComponent food = stack.get(DataComponentTypes.FOOD);
        if (food != null) {
            stats.add(new StatInfo("Alimento", "+" + formatNumber(food.nutrition() / 2.0) + " muslos", EncyclopediaEntry.GREEN_STAT_COLOR));
        }
        stats.addAll(extraStats);
        return stats;
    }

    private static List<EffectInfo> buildConsumableEffects(ItemConvertible item, List<EffectInfo> extraEffects) {
        ItemStack stack = new ItemStack(item);
        List<EffectInfo> effects = new ArrayList<>();
        ConsumableComponent consumable = stack.get(DataComponentTypes.CONSUMABLE);
        if (consumable != null) {
            collectConsumeEffects(consumable.onConsumeEffects(), effects);
        }
        effects.addAll(extraEffects);
        return effects;
    }

    private static List<EffectInfo> buildDeathProtectionEffects(ItemConvertible item, List<EffectInfo> extraEffects) {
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
                        detail += " (" + Math.round(chance * 100.0F) + "%)";
                    }
                    target.add(new EffectInfo(name + " " + roman, detail, EncyclopediaEntry.CYAN_STAT_COLOR));
                }
            }
        }
    }

    private static List<StatInfo> buildEntityStats(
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
                        formatNumber(hp / 2.0) + " ❤ (" + formatNumber(hp) + " HP)",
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

    private static List<SlotRef> patternGrid(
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
        return formatNumber(hp / 2.0) + " ❤ (" + formatNumber(hp) + " HP)";
    }

    private static String formatNumber(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.01) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String formatPercent(double ratio) {
        long pct = Math.round(ratio * 100.0);
        return (pct >= 0 ? "+" : "") + pct + "%";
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
