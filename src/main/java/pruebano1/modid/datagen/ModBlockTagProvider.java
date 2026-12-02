package pruebano1.modid.datagen;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.BlockTags;
import pruebano1.modid.ModBlocks;

import java.util.concurrent.CompletableFuture;

/** Módulo principal e implementación del sistema. */
public class ModBlockTagProvider extends FabricTagProvider.BlockTagProvider {

    public ModBlockTagProvider(FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> registriesFuture) {
        super(output, registriesFuture);
    }

    @Override
    protected void configure(RegistryWrapper.WrapperLookup wrapperLookup) {
        // Bloques que se pican rápido con el pico
        getOrCreateTagBuilder(BlockTags.PICKAXE_MINEABLE)
                .add(ModBlocks.SCARLET_ORE)
                .add(ModBlocks.DEEPSLATE_SCARLET_ORE)
                .add(ModBlocks.SCARLET_BLOCK)
                .add(ModBlocks.REFINED_SCARLET_BLOCK)
                .add(ModBlocks.JADE_VOLCANICO_ORE)
                .add(ModBlocks.DEEPSLATE_JADE_VOLCANICO_ORE)
                .add(ModBlocks.SALARIO_IMPERIAL_BLOCK)
                .add(ModBlocks.ANORITA_ORE)
                .add(ModBlocks.ANORITA_BLOCK)
                .add(ModBlocks.FULGURITE_BLOCK)
                .add(ModBlocks.ASTRALITA_ORE)
                .add(ModBlocks.ASTRALITA_CROMICA_BLOCK)
                .add(ModBlocks.CASINO_LIGHT)
                .add(ModBlocks.DRAFTEA_LIGHT)
                .add(ModBlocks.CASINO_CHAIR)
                .add(ModBlocks.DJ_TURNTABLE)
                .add(ModBlocks.DJ_MIXER)
                .add(ModBlocks.DJ_CONTROLLER)
                .add(ModBlocks.CASINO_COFFEE_TABLE)
                .add(ModBlocks.CASINO_COCKTAIL_TABLE)
                .add(ModBlocks.CASINO_BAR_STOOL)
                .add(ModBlocks.NEON_SIGN_CARDS)
                .add(ModBlocks.NEON_SIGN_CHIP)
                .add(ModBlocks.NEON_SIGN_DICE)
                .add(ModBlocks.NEON_SIGN_777)
                .add(ModBlocks.PODCAST_MICROPHONE)
                .add(ModBlocks.ANTI_GLITCH_BLOCK)
                .add(ModBlocks.ANTI_ERROR_CORE)
                .add(ModBlocks.ANTI_CORRUPTED_VOID);

        // Sección auxiliar
        getOrCreateTagBuilder(BlockTags.AXE_MINEABLE)
                .add(ModBlocks.MESA_DRAFTEA_DIAZ);

        // Progresión estricta de picos: cada mena requiere el pico del material obtenido previamente
        getOrCreateTagBuilder(BlockTags.NEEDS_IRON_TOOL);

        getOrCreateTagBuilder(BlockTags.NEEDS_DIAMOND_TOOL)
                .add(ModBlocks.SCARLET_ORE)
                .add(ModBlocks.DEEPSLATE_SCARLET_ORE)
                .add(ModBlocks.SCARLET_BLOCK);

        getOrCreateTagBuilder(pruebano1.modid.ModToolMaterials.NEEDS_JOTWILS_SCARLET_TOOL)
                .add(ModBlocks.REFINED_SCARLET_BLOCK);

        getOrCreateTagBuilder(pruebano1.modid.ModToolMaterials.NEEDS_REFINED_SCARLET_TOOL)
                .add(ModBlocks.JADE_VOLCANICO_ORE)
                .add(ModBlocks.DEEPSLATE_JADE_VOLCANICO_ORE)
                .add(ModBlocks.SALARIO_IMPERIAL_BLOCK);

        getOrCreateTagBuilder(pruebano1.modid.ModToolMaterials.NEEDS_SALARIO_IMPERIAL_TOOL)
                .add(ModBlocks.ANORITA_ORE)
                .add(ModBlocks.ANORITA_BLOCK);

        getOrCreateTagBuilder(pruebano1.modid.ModToolMaterials.NEEDS_ANORITA_TOOL)
                .add(ModBlocks.ASTRALITA_ORE)
                .add(ModBlocks.FULGURITE_BLOCK)
                .add(ModBlocks.ASTRALITA_CROMICA_BLOCK);

        getOrCreateTagBuilder(pruebano1.modid.ModToolMaterials.NEEDS_ASTRALITA_CROMICA_TOOL);

        getOrCreateTagBuilder(pruebano1.modid.ModToolMaterials.NEEDS_ABOVE_NETHERITE_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_JOTWILS_SCARLET_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_REFINED_SCARLET_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_SALARIO_IMPERIAL_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_ANORITA_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_ASTRALITA_CROMICA_TOOL);

        getOrCreateTagBuilder(BlockTags.INCORRECT_FOR_WOODEN_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_ABOVE_NETHERITE_TOOL);
        getOrCreateTagBuilder(BlockTags.INCORRECT_FOR_GOLD_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_ABOVE_NETHERITE_TOOL);
        getOrCreateTagBuilder(BlockTags.INCORRECT_FOR_STONE_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_ABOVE_NETHERITE_TOOL);
        getOrCreateTagBuilder(BlockTags.INCORRECT_FOR_IRON_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_ABOVE_NETHERITE_TOOL);
        getOrCreateTagBuilder(BlockTags.INCORRECT_FOR_DIAMOND_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_ABOVE_NETHERITE_TOOL);
        getOrCreateTagBuilder(BlockTags.INCORRECT_FOR_NETHERITE_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_ABOVE_NETHERITE_TOOL);

        getOrCreateTagBuilder(pruebano1.modid.ModToolMaterials.INCORRECT_FOR_SCARLET_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_JOTWILS_SCARLET_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_REFINED_SCARLET_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_SALARIO_IMPERIAL_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_ANORITA_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_ASTRALITA_CROMICA_TOOL);

        getOrCreateTagBuilder(pruebano1.modid.ModToolMaterials.INCORRECT_FOR_JOTWILS_SCARLET_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_REFINED_SCARLET_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_SALARIO_IMPERIAL_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_ANORITA_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_ASTRALITA_CROMICA_TOOL);

        getOrCreateTagBuilder(pruebano1.modid.ModToolMaterials.INCORRECT_FOR_REFINED_SCARLET_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_SALARIO_IMPERIAL_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_ANORITA_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_ASTRALITA_CROMICA_TOOL);

        getOrCreateTagBuilder(pruebano1.modid.ModToolMaterials.INCORRECT_FOR_SALARIO_IMPERIAL_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_ANORITA_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_ASTRALITA_CROMICA_TOOL);

        getOrCreateTagBuilder(pruebano1.modid.ModToolMaterials.INCORRECT_FOR_ANORITA_TOOL)
                .addOptionalTag(pruebano1.modid.ModToolMaterials.NEEDS_ASTRALITA_CROMICA_TOOL);

        getOrCreateTagBuilder(pruebano1.modid.ModToolMaterials.INCORRECT_FOR_ASTRALITA_CROMICA_TOOL);

        getOrCreateTagBuilder(BlockTags.WITHER_IMMUNE)
                .add(ModBlocks.DRAFTEA)
                .add(ModBlocks.JEFRI_MAILBOX)
                .add(ModBlocks.WHITE_HOUSE_MAILBOX)
                .add(ModBlocks.PODCAST_CASSETTE)
                .add(ModBlocks.RULETA_TODO_O_NADA)
                .add(ModBlocks.DEATH_MURAL)
                .add(ModBlocks.CISTERNA_HATCH)
                .add(ModBlocks.AMLO_STATUE)
                .add(ModBlocks.CASILLA_ELECTORAL);
        getOrCreateTagBuilder(BlockTags.DRAGON_IMMUNE)
                .add(ModBlocks.DRAFTEA)
                .add(ModBlocks.JEFRI_MAILBOX)
                .add(ModBlocks.WHITE_HOUSE_MAILBOX)
                .add(ModBlocks.PODCAST_CASSETTE)
                .add(ModBlocks.RULETA_TODO_O_NADA)
                .add(ModBlocks.DEATH_MURAL)
                .add(ModBlocks.CISTERNA_HATCH)
                .add(ModBlocks.AMLO_STATUE)
                .add(ModBlocks.CASILLA_ELECTORAL);
    }
}
