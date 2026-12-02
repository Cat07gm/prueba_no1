package pruebano1.modid;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.fabricmc.fabric.api.registry.StrippableBlockRegistry;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockSetType;
import net.minecraft.block.Blocks;
import net.minecraft.block.ButtonBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.MapColor;
import net.minecraft.block.PillarBlock;
import net.minecraft.block.PressurePlateBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.WoodType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.Direction;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.util.shape.VoxelShapes;
import pruebano1.modid.block.AltarEcosAntiBlock;
import pruebano1.modid.block.AmloStatueBlock;
import pruebano1.modid.block.AntiForceFieldBlock;
import pruebano1.modid.block.AntiGlitchBlock;
import pruebano1.modid.block.BalizaTerryBlock;
import pruebano1.modid.block.BrechaGlitchBlock;
import pruebano1.modid.block.BroteCoralinoAstralBlock;
import pruebano1.modid.block.BulboCromicoBlock;
import pruebano1.modid.block.CasinoBarStoolBlock;
import pruebano1.modid.block.CoconutBlock;
import pruebano1.modid.block.ExploreSaplingBlock;
import pruebano1.modid.block.FruitLeavesBlock;
import pruebano1.modid.block.PalmLeavesBlock;
import pruebano1.modid.block.PalmLogBlock;
import pruebano1.modid.block.TalloCoralinoAstralBlock;
import pruebano1.modid.block.CasinoChairBlock;
import pruebano1.modid.block.CasinoDecorBlock;
import pruebano1.modid.block.CasinoSofaBlock;
import pruebano1.modid.block.CasillaElectoralBlock;
import pruebano1.modid.block.CisternaHatchBlock;
import pruebano1.modid.block.DeathMuralBlock;
import pruebano1.modid.block.ForestNoticeBlock;
import pruebano1.modid.block.MesaDrafteaDiazBlock;
import pruebano1.modid.block.NeonSignBlock;
import pruebano1.modid.block.DjComponentBlock;
import pruebano1.modid.block.DjControllerBlock;
import pruebano1.modid.block.DrafteaBlock;
import pruebano1.modid.block.JefriMailboxBlock;
import pruebano1.modid.block.MarijuanaCropBlock;
import pruebano1.modid.block.PodcastCassetteBlock;
import pruebano1.modid.block.PodcastMicrophoneBlock;
import pruebano1.modid.block.PrimeMinisterCartographyTableBlock;
import pruebano1.modid.block.RuletaTodoONadaBlock;
import pruebano1.modid.block.SoccerBallBlock;
import pruebano1.modid.block.VillageLightPoleBlock;
import pruebano1.modid.block.VillageLightPoleTopBlock;
import pruebano1.modid.block.WhiteHouseMailboxBlock;
import pruebano1.modid.item.CosmeticBlockItem;

public class ModBlocks {

    // Definición de bloques
    public static final RegistryKey<Block> SCARLET_ORE_KEY = RegistryKey.of(RegistryKeys.BLOCK, Identifier.of(Prueba_no1.MOD_ID, "scarlet_ore"));
    public static final RegistryKey<Item> SCARLET_ORE_ITEM_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_ore"));

    public static final Block SCARLET_ORE = new Block(AbstractBlock.Settings.create()
            .registryKey(SCARLET_ORE_KEY)
            .requiresTool()
            .strength(3.0f, 1200.0f));

    private static Block registerBlock(RegistryKey<Block> blockKey, RegistryKey<Item> itemKey, Block block) {
        Registry.register(Registries.BLOCK, blockKey, block);
        Registry.register(Registries.ITEM, itemKey, new BlockItem(block, new Item.Settings().registryKey(itemKey)));
        return block;
    }

    public static final RegistryKey<Block> DEEPSLATE_SCARLET_ORE_KEY = RegistryKey.of(RegistryKeys.BLOCK, Identifier.of(Prueba_no1.MOD_ID, "deepslate_scarlet_ore"));
    public static final RegistryKey<Item> DEEPSLATE_SCARLET_ORE_ITEM_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "deepslate_scarlet_ore"));

    public static final Block DEEPSLATE_SCARLET_ORE = new Block(AbstractBlock.Settings.create()
            .registryKey(DEEPSLATE_SCARLET_ORE_KEY)
            .requiresTool()
            .strength(4.5f, 1200.0f));

    public static final RegistryKey<Block> SCARLET_BLOCK_KEY = RegistryKey.of(RegistryKeys.BLOCK, Identifier.of(Prueba_no1.MOD_ID, "scarlet_block"));
    public static final RegistryKey<Item> SCARLET_BLOCK_ITEM_KEY = RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, "scarlet_block"));

    public static final Block SCARLET_BLOCK = new Block(AbstractBlock.Settings.create()
            .registryKey(SCARLET_BLOCK_KEY)
            .requiresTool()
            .strength(5.0f, 6.0f));

    // Definición de bloques
    public static final RegistryKey<Block> REFINED_SCARLET_BLOCK_KEY = blockKey("refined_scarlet_block");
    public static final RegistryKey<Item> REFINED_SCARLET_BLOCK_ITEM_KEY = itemKey("refined_scarlet_block");
    public static final Block REFINED_SCARLET_BLOCK = new Block(AbstractBlock.Settings.create()
            .registryKey(REFINED_SCARLET_BLOCK_KEY)
            .mapColor(MapColor.DARK_RED)
            .requiresTool()
            .strength(30.0f, 1200.0f)
            .sounds(BlockSoundGroup.NETHERITE));

    // Control de aparición y oleadas
    public static final RegistryKey<Block> JEFRI_MAILBOX_KEY = RegistryKey.of(
            RegistryKeys.BLOCK,
            Identifier.of(Prueba_no1.MOD_ID, "jefri_mailbox")
    );
    public static final RegistryKey<Item> JEFRI_MAILBOX_ITEM_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "jefri_mailbox")
    );

    public static final Block JEFRI_MAILBOX = new JefriMailboxBlock(AbstractBlock.Settings.create()
            .registryKey(JEFRI_MAILBOX_KEY)
            .strength(-1.0f, 3600000.0f)
            .dropsNothing()
            .nonOpaque()
            .sounds(BlockSoundGroup.LANTERN));

    public static final RegistryKey<Block> WHITE_HOUSE_MAILBOX_KEY = RegistryKey.of(
            RegistryKeys.BLOCK,
            Identifier.of(Prueba_no1.MOD_ID, "white_house_mailbox")
    );
    public static final RegistryKey<Item> WHITE_HOUSE_MAILBOX_ITEM_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "white_house_mailbox")
    );

    public static final Block WHITE_HOUSE_MAILBOX = new WhiteHouseMailboxBlock(AbstractBlock.Settings.create()
            .registryKey(WHITE_HOUSE_MAILBOX_KEY)
            .mapColor(MapColor.BLUE)
            .strength(-1.0f, 3600000.0f)
            .dropsNothing()
            .nonOpaque()
            .pistonBehavior(PistonBehavior.BLOCK)
            .sounds(BlockSoundGroup.LANTERN));

    // Control de aparición y oleadas
    public static final RegistryKey<Block> PODCAST_CASSETTE_KEY = RegistryKey.of(
            RegistryKeys.BLOCK,
            Identifier.of(Prueba_no1.MOD_ID, "podcast_cassette")
    );
    public static final RegistryKey<Item> PODCAST_CASSETTE_ITEM_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "podcast_cassette")
    );

    public static final Block PODCAST_CASSETTE = new PodcastCassetteBlock(AbstractBlock.Settings.create()
            .registryKey(PODCAST_CASSETTE_KEY)
            .strength(-1.0f, 3600000.0f)
            .dropsNothing()
            .nonOpaque()
            .pistonBehavior(PistonBehavior.BLOCK)
            .sounds(BlockSoundGroup.METAL));

    // Definición de bloques
    public static final RegistryKey<Block> DRAFTEA_KEY = RegistryKey.of(
            RegistryKeys.BLOCK,
            Identifier.of(Prueba_no1.MOD_ID, "draftea")
    );
    public static final RegistryKey<Item> DRAFTEA_ITEM_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "draftea")
    );

    // Reglas de protección
    public static final Block DRAFTEA = new DrafteaBlock(AbstractBlock.Settings.create()
            .registryKey(DRAFTEA_KEY)
            .strength(-1.0f, 3600000.0f)
            .dropsNothing()
            .nonOpaque()
            .luminance(state -> 6)
            .pistonBehavior(PistonBehavior.BLOCK)
            .sounds(BlockSoundGroup.METAL));

    // Efectos de partículas
    public static final RegistryKey<Block> CASINO_LIGHT_KEY = RegistryKey.of(
            RegistryKeys.BLOCK,
            Identifier.of(Prueba_no1.MOD_ID, "casino_light")
    );
    public static final RegistryKey<Item> CASINO_LIGHT_ITEM_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "casino_light")
    );

    public static final Block CASINO_LIGHT = new Block(AbstractBlock.Settings.create()
            .registryKey(CASINO_LIGHT_KEY)
            .mapColor(MapColor.PURPLE)
            .strength(0.8f, 6.0f)
            .luminance(state -> 15)
            .sounds(BlockSoundGroup.LANTERN));

    // Sección auxiliar
    public static final RegistryKey<Block> DRAFTEA_LIGHT_KEY = RegistryKey.of(
            RegistryKeys.BLOCK,
            Identifier.of(Prueba_no1.MOD_ID, "draftea_light")
    );
    public static final RegistryKey<Item> DRAFTEA_LIGHT_ITEM_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "draftea_light")
    );

    public static final Block DRAFTEA_LIGHT = new Block(AbstractBlock.Settings.create()
            .registryKey(DRAFTEA_LIGHT_KEY)
            .mapColor(MapColor.PURPLE)
            .strength(0.8f, 6.0f)
            .luminance(state -> 15)
            .sounds(BlockSoundGroup.LANTERN));

    // SILLA NEGRA DE CASINO (Banquito giratorio acolchado para sentarse)
    public static final RegistryKey<Block> CASINO_CHAIR_KEY = RegistryKey.of(
            RegistryKeys.BLOCK,
            Identifier.of(Prueba_no1.MOD_ID, "casino_chair")
    );
    public static final RegistryKey<Item> CASINO_CHAIR_ITEM_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "casino_chair")
    );

    public static final Block CASINO_CHAIR = new CasinoChairBlock(AbstractBlock.Settings.create()
            .registryKey(CASINO_CHAIR_KEY)
            .mapColor(MapColor.BLACK)
            .strength(1.5f, 4.0f)
            .nonOpaque()
            .pistonBehavior(PistonBehavior.DESTROY)
            .sounds(BlockSoundGroup.METAL));

    public static final RegistryKey<Block> DJ_TURNTABLE_KEY = RegistryKey.of(
            RegistryKeys.BLOCK,
            Identifier.of(Prueba_no1.MOD_ID, "dj_turntable")
    );
    public static final RegistryKey<Item> DJ_TURNTABLE_ITEM_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "dj_turntable")
    );

    public static final Block DJ_TURNTABLE = new DjComponentBlock(6.5, AbstractBlock.Settings.create()
            .registryKey(DJ_TURNTABLE_KEY)
            .mapColor(MapColor.BLACK)
            .strength(1.8f, 5.0f)
            .nonOpaque()
            .luminance(state -> 6)
            .pistonBehavior(PistonBehavior.BLOCK)
            .sounds(BlockSoundGroup.METAL));

    // Gestión de audio
    public static final RegistryKey<Block> DJ_MIXER_KEY = RegistryKey.of(
            RegistryKeys.BLOCK,
            Identifier.of(Prueba_no1.MOD_ID, "dj_mixer")
    );
    public static final RegistryKey<Item> DJ_MIXER_ITEM_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "dj_mixer")
    );

    public static final Block DJ_MIXER = new DjComponentBlock(7.2, AbstractBlock.Settings.create()
            .registryKey(DJ_MIXER_KEY)
            .mapColor(MapColor.BLACK)
            .strength(1.8f, 5.0f)
            .nonOpaque()
            .luminance(state -> 7)
            .pistonBehavior(PistonBehavior.BLOCK)
            .sounds(BlockSoundGroup.METAL));

    // Sección auxiliar
    public static final RegistryKey<Block> DJ_CONTROLLER_KEY = RegistryKey.of(
            RegistryKeys.BLOCK,
            Identifier.of(Prueba_no1.MOD_ID, "dj_controller")
    );
    public static final RegistryKey<Item> DJ_CONTROLLER_ITEM_KEY = RegistryKey.of(
            RegistryKeys.ITEM,
            Identifier.of(Prueba_no1.MOD_ID, "dj_controller")
    );

    public static final Block DJ_CONTROLLER = new DjControllerBlock(AbstractBlock.Settings.create()
            .registryKey(DJ_CONTROLLER_KEY)
            .mapColor(MapColor.BLACK)
            .strength(2.0f, 6.0f)
            .nonOpaque()
            .luminance(state -> 10)
            .pistonBehavior(PistonBehavior.BLOCK)
            .sounds(BlockSoundGroup.METAL));

    // Definición de bloques

    private static RegistryKey<Block> blockKey(String name) {
        return RegistryKey.of(RegistryKeys.BLOCK, Identifier.of(Prueba_no1.MOD_ID, name));
    }

    private static RegistryKey<Item> itemKey(String name) {
        return RegistryKey.of(RegistryKeys.ITEM, Identifier.of(Prueba_no1.MOD_ID, name));
    }

    // Registro de comandos
    public static final RegistryKey<Block> MESA_DRAFTEA_DIAZ_KEY = blockKey("mesa_draftea_diaz");
    public static final Block MESA_DRAFTEA_DIAZ = new MesaDrafteaDiazBlock(AbstractBlock.Settings.create()
            .registryKey(MESA_DRAFTEA_DIAZ_KEY)
            .mapColor(MapColor.PURPLE)
            .strength(2.5f, 1200.0f)
            .nonOpaque()
            .pistonBehavior(PistonBehavior.BLOCK)
            .sounds(BlockSoundGroup.WOOD));

    // Sección auxiliar
    public static final RegistryKey<Block> CASINO_SOFA_KEY = blockKey("casino_sofa");
    public static final Block CASINO_SOFA = new CasinoSofaBlock(AbstractBlock.Settings.create()
            .registryKey(CASINO_SOFA_KEY)
            .mapColor(MapColor.BLACK)
            .strength(1.0f, 3.0f)
            .nonOpaque()
            .pistonBehavior(PistonBehavior.DESTROY)
            .sounds(BlockSoundGroup.WOOL));

    // MESA DE CENTRO (baja, para las salas con sofás)
    public static final RegistryKey<Block> CASINO_COFFEE_TABLE_KEY = blockKey("casino_coffee_table");
    public static final Block CASINO_COFFEE_TABLE = new CasinoDecorBlock(
            Block.createCuboidShape(0, 0, 0, 16, 8, 16),
            AbstractBlock.Settings.create()
                    .registryKey(CASINO_COFFEE_TABLE_KEY)
                    .mapColor(MapColor.WHITE)
                    .strength(1.5f, 4.0f)
                    .nonOpaque()
                    .pistonBehavior(PistonBehavior.DESTROY)
                    .sounds(BlockSoundGroup.STONE));

    // MESA ALTA DE COCTEL (pie cromado)
    public static final RegistryKey<Block> CASINO_COCKTAIL_TABLE_KEY = blockKey("casino_cocktail_table");
    public static final Block CASINO_COCKTAIL_TABLE = new CasinoDecorBlock(
            VoxelShapes.union(
                    Block.createCuboidShape(3, 0, 3, 13, 1, 13),
                    Block.createCuboidShape(7, 1, 7, 9, 14, 9),
                    Block.createCuboidShape(1, 14, 1, 15, 16, 15)),
            AbstractBlock.Settings.create()
                    .registryKey(CASINO_COCKTAIL_TABLE_KEY)
                    .mapColor(MapColor.WHITE)
                    .strength(1.5f, 4.0f)
                    .nonOpaque()
                    .pistonBehavior(PistonBehavior.DESTROY)
                    .sounds(BlockSoundGroup.METAL));

    public static final RegistryKey<Block> CASINO_BAR_STOOL_KEY = blockKey("casino_bar_stool");
    public static final Block CASINO_BAR_STOOL = new CasinoBarStoolBlock(AbstractBlock.Settings.create()
            .registryKey(CASINO_BAR_STOOL_KEY)
            .mapColor(MapColor.BLACK)
            .strength(1.5f, 4.0f)
            .nonOpaque()
            .pistonBehavior(PistonBehavior.DESTROY)
            .sounds(BlockSoundGroup.METAL));

    public static final RegistryKey<Block> CASINO_PALM_POT_KEY = blockKey("casino_palm_pot");
    public static final Block CASINO_PALM_POT = createPlant(CASINO_PALM_POT_KEY);
    public static final RegistryKey<Block> CASINO_MONSTERA_POT_KEY = blockKey("casino_monstera_pot");
    public static final Block CASINO_MONSTERA_POT = createPlant(CASINO_MONSTERA_POT_KEY);

    private static Block createPlant(RegistryKey<Block> key) {
        return new CasinoDecorBlock(Block.createCuboidShape(3, 0, 3, 13, 16, 13), AbstractBlock.Settings.create()
                .registryKey(key)
                .mapColor(MapColor.BLACK)
                .strength(0.8f, 2.0f)
                .nonOpaque()
                .pistonBehavior(PistonBehavior.DESTROY)
                .sounds(BlockSoundGroup.DECORATED_POT));
    }

    public static final RegistryKey<Block> NEON_SIGN_CARDS_KEY = blockKey("neon_sign_cards");
    public static final Block NEON_SIGN_CARDS = createNeonSign(NEON_SIGN_CARDS_KEY);
    public static final RegistryKey<Block> NEON_SIGN_CHIP_KEY = blockKey("neon_sign_chip");
    public static final Block NEON_SIGN_CHIP = createNeonSign(NEON_SIGN_CHIP_KEY);
    public static final RegistryKey<Block> NEON_SIGN_DICE_KEY = blockKey("neon_sign_dice");
    public static final Block NEON_SIGN_DICE = createNeonSign(NEON_SIGN_DICE_KEY);
    public static final RegistryKey<Block> NEON_SIGN_777_KEY = blockKey("neon_sign_777");
    public static final Block NEON_SIGN_777 = createNeonSign(NEON_SIGN_777_KEY);

    private static Block createNeonSign(RegistryKey<Block> key) {
        return new NeonSignBlock(AbstractBlock.Settings.create()
                .registryKey(key)
                .mapColor(MapColor.PURPLE)
                .strength(0.8f, 2.0f)
                .nonOpaque()
                .noCollision()
                .luminance(state -> 10)
                .pistonBehavior(PistonBehavior.DESTROY)
                .sounds(BlockSoundGroup.GLASS));
    }

    /** Método auxiliar del módulo. */
    public static final Block[] CASINO_DECOR = {
            CASINO_SOFA, CASINO_COFFEE_TABLE, CASINO_COCKTAIL_TABLE, CASINO_BAR_STOOL,
            CASINO_PALM_POT, CASINO_MONSTERA_POT,
            NEON_SIGN_CARDS, NEON_SIGN_CHIP, NEON_SIGN_DICE, NEON_SIGN_777
    };

    // RULETA DE TODO O NADA (Juego de casino Doble o Nada y Bote PvP)
    public static final RegistryKey<Block> RULETA_TODO_O_NADA_KEY = blockKey("ruleta_todo_o_nada");
    public static final Block RULETA_TODO_O_NADA = new RuletaTodoONadaBlock(AbstractBlock.Settings.create()
            .registryKey(RULETA_TODO_O_NADA_KEY)
            .mapColor(MapColor.PURPLE)
            .strength(-1.0f, 3600000.0f)
            .dropsNothing()
            .nonOpaque()
            .luminance(state -> 7)
            .pistonBehavior(PistonBehavior.BLOCK)
            .sounds(BlockSoundGroup.WOOD));

    // Sección auxiliar
    public static final RegistryKey<Block> DEATH_MURAL_KEY = blockKey("death_mural");
    public static final Block DEATH_MURAL = new DeathMuralBlock(AbstractBlock.Settings.create()
            .registryKey(DEATH_MURAL_KEY)
            .mapColor(MapColor.DARK_RED)
            .strength(-1.0f, 3600000.0f)
            .dropsNothing()
            .nonOpaque()
            .luminance(state -> 5)
            .pistonBehavior(PistonBehavior.BLOCK)
            .sounds(BlockSoundGroup.WOOD));

    public static final RegistryKey<Block> CISTERNA_HATCH_KEY = blockKey("cisterna_hatch");
    public static final Block CISTERNA_HATCH = new CisternaHatchBlock(AbstractBlock.Settings.create()
            .registryKey(CISTERNA_HATCH_KEY)
            .mapColor(MapColor.BLUE)
            .strength(-1.0f, 3600000.0f)
            .dropsNothing()
            .nonOpaque()
            .pistonBehavior(PistonBehavior.BLOCK)
            .sounds(BlockSoundGroup.METAL));

    public static final RegistryKey<Block> FOREST_WALL_NOTICE_KEY = blockKey("forest_wall_notice");
    public static final Block FOREST_WALL_NOTICE = new ForestNoticeBlock(AbstractBlock.Settings.create()
            .registryKey(FOREST_WALL_NOTICE_KEY)
            .mapColor(MapColor.WHITE)
            .strength(0.8f, 1200.0f)
            .dropsNothing()
            .noCollision()
            .nonOpaque()
            .pistonBehavior(PistonBehavior.DESTROY)
            .sounds(BlockSoundGroup.WOOD), true);

    public static final RegistryKey<Block> FOREST_GROUND_NOTICE_KEY = blockKey("forest_ground_notice");
    public static final Block FOREST_GROUND_NOTICE = new ForestNoticeBlock(AbstractBlock.Settings.create()
            .registryKey(FOREST_GROUND_NOTICE_KEY)
            .mapColor(MapColor.WHITE)
            .strength(0.8f, 1200.0f)
            .dropsNothing()
            .noCollision()
            .nonOpaque()
            .pistonBehavior(PistonBehavior.DESTROY)
            .sounds(BlockSoundGroup.WOOD), false);

    // Sección auxiliar
    public static final RegistryKey<Block> PODCAST_MICROPHONE_KEY = blockKey("podcast_microphone");
    public static final RegistryKey<Item> PODCAST_MICROPHONE_ITEM_KEY = itemKey("podcast_microphone");
    public static final Block PODCAST_MICROPHONE = new PodcastMicrophoneBlock(AbstractBlock.Settings.create()
            .registryKey(PODCAST_MICROPHONE_KEY)
            .mapColor(MapColor.BLACK)
            .strength(0.8f, 2.0f)
            .nonOpaque()
            .pistonBehavior(PistonBehavior.DESTROY)
            .sounds(BlockSoundGroup.METAL));

    // Control de aparición y oleadas
    public static final RegistryKey<Block> AMLO_STATUE_KEY = blockKey("amlo_statue");
    public static final RegistryKey<Item> AMLO_STATUE_ITEM_KEY = itemKey("amlo_statue");
    public static final Block AMLO_STATUE = new AmloStatueBlock(AbstractBlock.Settings.create()
            .registryKey(AMLO_STATUE_KEY)
            .mapColor(MapColor.STONE_GRAY)
            .strength(-1.0f, 3600000.0f)
            .dropsNothing()
            .nonOpaque()
            .pistonBehavior(PistonBehavior.BLOCK)
            .sounds(BlockSoundGroup.STONE));

    public static final RegistryKey<Block> CASILLA_ELECTORAL_KEY = blockKey("casilla_electoral");
    public static final RegistryKey<Item> CASILLA_ELECTORAL_ITEM_KEY = itemKey("casilla_electoral");
    public static final Block CASILLA_ELECTORAL = new CasillaElectoralBlock(AbstractBlock.Settings.create()
            .registryKey(CASILLA_ELECTORAL_KEY)
            .mapColor(MapColor.WHITE)
            .strength(-1.0f, 3600000.0f)
            .dropsNothing()
            .nonOpaque()
            .pistonBehavior(PistonBehavior.BLOCK)
            .sounds(BlockSoundGroup.METAL));

    // Definición de bloques
    public static final RegistryKey<Block> SOCCER_BALL_BLOCK_KEY = blockKey("soccer_ball");
    public static final Block SOCCER_BALL_BLOCK = new SoccerBallBlock(AbstractBlock.Settings.create()
            .registryKey(SOCCER_BALL_BLOCK_KEY)
            .mapColor(MapColor.WHITE)
            .strength(0.15f, 1.0f)
            .nonOpaque()
            .pistonBehavior(PistonBehavior.DESTROY)
            .sounds(BlockSoundGroup.WOOL));

    public static final RegistryKey<Block> ANTI_GLITCH_BLOCK_KEY = blockKey("anti_glitch_block");
    public static final RegistryKey<Item> ANTI_GLITCH_BLOCK_ITEM_KEY = itemKey("anti_glitch_block");
    public static final Block ANTI_GLITCH_BLOCK = new AntiGlitchBlock(AbstractBlock.Settings.create()
            .registryKey(ANTI_GLITCH_BLOCK_KEY)
            .mapColor(MapColor.PURPLE)
            .strength(1.8f, 6.0f)
            .luminance(AntiGlitchBlock::luminanceForState)
            .emissiveLighting(Blocks::always)
            .sounds(BlockSoundGroup.AMETHYST_BLOCK));

    public static final RegistryKey<Block> ANTI_ERROR_CORE_KEY = blockKey("anti_error_core");
    public static final RegistryKey<Item> ANTI_ERROR_CORE_ITEM_KEY = itemKey("anti_error_core");
    public static final Block ANTI_ERROR_CORE = new AntiGlitchBlock(AbstractBlock.Settings.create()
            .registryKey(ANTI_ERROR_CORE_KEY)
            .mapColor(MapColor.CYAN)
            .strength(1.8f, 6.0f)
            .luminance(AntiGlitchBlock::luminanceForState)
            .emissiveLighting(Blocks::always)
            .sounds(BlockSoundGroup.AMETHYST_BLOCK));

    public static final RegistryKey<Block> ANTI_CORRUPTED_VOID_KEY = blockKey("anti_corrupted_void");
    public static final RegistryKey<Item> ANTI_CORRUPTED_VOID_ITEM_KEY = itemKey("anti_corrupted_void");
    public static final Block ANTI_CORRUPTED_VOID = new AntiGlitchBlock(AbstractBlock.Settings.create()
            .registryKey(ANTI_CORRUPTED_VOID_KEY)
            .mapColor(MapColor.BLACK)
            .strength(1.8f, 6.0f)
            .luminance(AntiGlitchBlock::luminanceForState)
            .emissiveLighting(Blocks::always)
            .sounds(BlockSoundGroup.AMETHYST_BLOCK));

    public static final RegistryKey<Block> ANTI_FORCE_FIELD_KEY = blockKey("anti_force_field");
    public static final RegistryKey<Item> ANTI_FORCE_FIELD_ITEM_KEY = itemKey("anti_force_field");
    public static final Block ANTI_FORCE_FIELD = new AntiForceFieldBlock(AbstractBlock.Settings.create()
            .registryKey(ANTI_FORCE_FIELD_KEY)
            .mapColor(MapColor.GOLD)
            .strength(-1.0f, 3600000.0f)
            .nonOpaque()
            .noBlockBreakParticles()
            .dropsNothing()
            .luminance(AntiForceFieldBlock::luminanceForState)
            .pistonBehavior(PistonBehavior.BLOCK)
            .sounds(BlockSoundGroup.AMETHYST_BLOCK));

    public static final RegistryKey<Block> JADE_VOLCANICO_ORE_KEY = blockKey("jade_volcanico_ore");
    public static final RegistryKey<Item> JADE_VOLCANICO_ORE_ITEM_KEY = itemKey("jade_volcanico_ore");
    public static final Block JADE_VOLCANICO_ORE = new Block(AbstractBlock.Settings.create()
            .registryKey(JADE_VOLCANICO_ORE_KEY)
            .mapColor(MapColor.EMERALD_GREEN)
            .requiresTool()
            .strength(3.8f, 1200.0f)
            .luminance(state -> 5)
            .sounds(BlockSoundGroup.STONE));

    public static final RegistryKey<Block> DEEPSLATE_JADE_VOLCANICO_ORE_KEY = blockKey("deepslate_jade_volcanico_ore");
    public static final RegistryKey<Item> DEEPSLATE_JADE_VOLCANICO_ORE_ITEM_KEY = itemKey("deepslate_jade_volcanico_ore");
    public static final Block DEEPSLATE_JADE_VOLCANICO_ORE = new Block(AbstractBlock.Settings.create()
            .registryKey(DEEPSLATE_JADE_VOLCANICO_ORE_KEY)
            .mapColor(MapColor.EMERALD_GREEN)
            .requiresTool()
            .strength(5.0f, 1200.0f)
            .luminance(state -> 5)
            .sounds(BlockSoundGroup.DEEPSLATE));

    public static final RegistryKey<Block> SALARIO_IMPERIAL_BLOCK_KEY = blockKey("salario_imperial_block");
    public static final RegistryKey<Item> SALARIO_IMPERIAL_BLOCK_ITEM_KEY = itemKey("salario_imperial_block");
    public static final Block SALARIO_IMPERIAL_BLOCK = new Block(AbstractBlock.Settings.create()
            .registryKey(SALARIO_IMPERIAL_BLOCK_KEY)
            .mapColor(MapColor.EMERALD_GREEN)
            .requiresTool()
            .strength(35.0f, 1200.0f)
            .luminance(state -> 7)
            .sounds(BlockSoundGroup.NETHERITE));

    public static final RegistryKey<Block> ANORITA_ORE_KEY = blockKey("anorita_ore");
    public static final RegistryKey<Item> ANORITA_ORE_ITEM_KEY = itemKey("anorita_ore");
    public static final Block ANORITA_ORE = new Block(AbstractBlock.Settings.create()
            .registryKey(ANORITA_ORE_KEY)
            .mapColor(MapColor.PURPLE)
            .requiresTool()
            .strength(5.5f, 1200.0f)
            .luminance(state -> 8)
            .sounds(BlockSoundGroup.AMETHYST_CLUSTER));

    public static final RegistryKey<Block> ANORITA_BLOCK_KEY = blockKey("anorita_block");
    public static final RegistryKey<Item> ANORITA_BLOCK_ITEM_KEY = itemKey("anorita_block");
    public static final Block ANORITA_BLOCK = new Block(AbstractBlock.Settings.create()
            .registryKey(ANORITA_BLOCK_KEY)
            .mapColor(MapColor.PURPLE)
            .requiresTool()
            .strength(40.0f, 1200.0f)
            .luminance(state -> 10)
            .sounds(BlockSoundGroup.AMETHYST_BLOCK));

    public static final RegistryKey<Block> FULGURITE_BLOCK_KEY = blockKey("fulgurite_block");
    public static final RegistryKey<Item> FULGURITE_BLOCK_ITEM_KEY = itemKey("fulgurite_block");
    public static final Block FULGURITE_BLOCK = new Block(AbstractBlock.Settings.create()
            .registryKey(FULGURITE_BLOCK_KEY)
            .mapColor(MapColor.LIGHT_BLUE)
            .requiresTool()
            .strength(3.2f, 1200.0f)
            .luminance(state -> 10)
            .sounds(BlockSoundGroup.GLASS));

    public static final RegistryKey<Block> ASTRALITA_ORE_KEY = blockKey("astralita_ore");
    public static final RegistryKey<Item> ASTRALITA_ORE_ITEM_KEY = itemKey("astralita_ore");
    public static final Block ASTRALITA_ORE = new Block(AbstractBlock.Settings.create()
            .registryKey(ASTRALITA_ORE_KEY)
            .mapColor(MapColor.WHITE_GRAY)
            .requiresTool()
            .strength(6.5f, 1200.0f)
            .luminance(state -> 12)
            .sounds(BlockSoundGroup.AMETHYST_CLUSTER));

    public static final RegistryKey<Block> ASTRALITA_CROMICA_BLOCK_KEY = blockKey("astralita_cromica_block");
    public static final RegistryKey<Item> ASTRALITA_CROMICA_BLOCK_ITEM_KEY = itemKey("astralita_cromica_block");
    public static final Block ASTRALITA_CROMICA_BLOCK = new Block(AbstractBlock.Settings.create()
            .registryKey(ASTRALITA_CROMICA_BLOCK_KEY)
            .mapColor(MapColor.MAGENTA)
            .requiresTool()
            .strength(48.0f, 1500.0f)
            .luminance(state -> 15)
            .sounds(BlockSoundGroup.NETHERITE));

    // Configuración de botín
    public static final RegistryKey<Block> MERCANCIA_KEY = blockKey("mercancia");
    public static final RegistryKey<Item> MERCANCIA_ITEM_KEY = itemKey("mercancia");
    public static final Block MERCANCIA = new Block(AbstractBlock.Settings.create()
            .registryKey(MERCANCIA_KEY)
            .mapColor(MapColor.DARK_GREEN)
            .strength(0.8f, 1.5f)
            .sounds(BlockSoundGroup.MOSS_BLOCK));

    // Efectos de partículas
    public static final RegistryKey<Block> MARIJUANA_CROP_KEY = blockKey("marijuana_crop");
    public static final Block MARIJUANA_CROP = new MarijuanaCropBlock(AbstractBlock.Settings.create()
            .registryKey(MARIJUANA_CROP_KEY)
            .mapColor(MapColor.DARK_GREEN)
            .noCollision()
            .ticksRandomly()
            .breakInstantly()
            .sounds(BlockSoundGroup.CROP)
            .pistonBehavior(PistonBehavior.DESTROY));

    // Plantas coralinas astrales del End (Etapa VI)
    public static final RegistryKey<Block> TALLO_CORALINO_ASTRAL_KEY = blockKey("tallo_coralino_astral");
    public static final RegistryKey<Item> TALLO_CORALINO_ASTRAL_ITEM_KEY = itemKey("tallo_coralino_astral");
    public static final Block TALLO_CORALINO_ASTRAL = new TalloCoralinoAstralBlock(AbstractBlock.Settings.create()
            .registryKey(TALLO_CORALINO_ASTRAL_KEY)
            .mapColor(MapColor.PALE_PURPLE)
            .strength(0.8f, 2.0f)
            .luminance(state -> 6)
            .nonOpaque()
            .sounds(BlockSoundGroup.CORAL));

    public static final RegistryKey<Block> BULBO_CROMICO_KEY = blockKey("bulbo_cromico");
    public static final RegistryKey<Item> BULBO_CROMICO_ITEM_KEY = itemKey("bulbo_cromico");
    public static final Block BULBO_CROMICO = new BulboCromicoBlock(AbstractBlock.Settings.create()
            .registryKey(BULBO_CROMICO_KEY)
            .mapColor(MapColor.DIAMOND_BLUE)
            .strength(0.6f, 1.5f)
            .luminance(state -> 14)
            .nonOpaque()
            .sounds(BlockSoundGroup.AMETHYST_CLUSTER));

    public static final RegistryKey<Block> BROTE_CORALINO_ASTRAL_KEY = blockKey("brote_coralino_astral");
    public static final RegistryKey<Item> BROTE_CORALINO_ASTRAL_ITEM_KEY = itemKey("brote_coralino_astral");
    public static final Block BROTE_CORALINO_ASTRAL = new BroteCoralinoAstralBlock(AbstractBlock.Settings.create()
            .registryKey(BROTE_CORALINO_ASTRAL_KEY)
            .mapColor(MapColor.MAGENTA)
            .noCollision()
            .ticksRandomly()
            .breakInstantly()
            .luminance(state -> 9)
            .pistonBehavior(PistonBehavior.DESTROY)
            .sounds(BlockSoundGroup.AMETHYST_CLUSTER));

    public static final RegistryKey<Block> PRIME_MINISTER_CARTOGRAPHY_TABLE_KEY = blockKey("prime_minister_cartography_table");
    public static final RegistryKey<Item> PRIME_MINISTER_CARTOGRAPHY_TABLE_ITEM_KEY = itemKey("prime_minister_cartography_table");
    public static final Block PRIME_MINISTER_CARTOGRAPHY_TABLE = new PrimeMinisterCartographyTableBlock(AbstractBlock.Settings.create()
            .registryKey(PRIME_MINISTER_CARTOGRAPHY_TABLE_KEY)
            .mapColor(MapColor.OAK_TAN)
            .strength(2.5f)
            .sounds(BlockSoundGroup.WOOD));

    public static final RegistryKey<Block> VILLAGE_LIGHT_POLE_KEY = blockKey("village_light_pole");
    public static final RegistryKey<Item> VILLAGE_LIGHT_POLE_ITEM_KEY = itemKey("village_light_pole");
    public static final Block VILLAGE_LIGHT_POLE = new VillageLightPoleBlock(AbstractBlock.Settings.create()
            .registryKey(VILLAGE_LIGHT_POLE_KEY)
            .mapColor(MapColor.SPRUCE_BROWN)
            .strength(1.2f, 2.0f)
            .dropsNothing()
            .nonOpaque()
            .sounds(BlockSoundGroup.WOOD));

    public static final RegistryKey<Block> VILLAGE_LIGHT_POLE_TOP_KEY = blockKey("village_light_pole_top");
    public static final RegistryKey<Item> VILLAGE_LIGHT_POLE_TOP_ITEM_KEY = itemKey("village_light_pole_top");
    public static final Block VILLAGE_LIGHT_POLE_TOP = new VillageLightPoleTopBlock(AbstractBlock.Settings.create()
            .registryKey(VILLAGE_LIGHT_POLE_TOP_KEY)
            .mapColor(MapColor.IRON_GRAY)
            .strength(1.2f, 2.0f)
            .dropsNothing()
            .nonOpaque()
            .luminance(state -> 15)
            .sounds(BlockSoundGroup.LANTERN));

    // Definición de bloques
    public static final RegistryKey<Block> PALM_LOG_KEY = blockKey("palm_log");
    public static final RegistryKey<Item> PALM_LOG_ITEM_KEY = itemKey("palm_log");
    public static final Block PALM_LOG = new PalmLogBlock(AbstractBlock.Settings.create()
            .registryKey(PALM_LOG_KEY)
            .mapColor(MapColor.SPRUCE_BROWN)
            .strength(2.0f)
            .burnable()
            .sounds(BlockSoundGroup.WOOD));

    public static final RegistryKey<Block> PALM_PLANKS_KEY = blockKey("palm_planks");
    public static final RegistryKey<Item> PALM_PLANKS_ITEM_KEY = itemKey("palm_planks");
    public static final Block PALM_PLANKS = new Block(AbstractBlock.Settings.create()
            .registryKey(PALM_PLANKS_KEY)
            .mapColor(MapColor.OAK_TAN)
            .strength(2.0f, 3.0f)
            .burnable()
            .sounds(BlockSoundGroup.WOOD));

    public static final RegistryKey<Block> PALM_LEAVES_KEY = blockKey("palm_leaves");
    public static final RegistryKey<Item> PALM_LEAVES_ITEM_KEY = itemKey("palm_leaves");
    public static final Block PALM_LEAVES = new PalmLeavesBlock(AbstractBlock.Settings.create()
            .registryKey(PALM_LEAVES_KEY)
            .mapColor(MapColor.DARK_GREEN)
            .strength(0.2f)
            .ticksRandomly()
            .sounds(BlockSoundGroup.GRASS)
            .nonOpaque()
            .allowsSpawning(Blocks::canSpawnOnLeaves)
            .suffocates(Blocks::never)
            .blockVision(Blocks::never)
            .burnable()
            .pistonBehavior(PistonBehavior.DESTROY)
            .solidBlock(Blocks::never));

    public static final RegistryKey<Block> PALM_SAPLING_KEY = blockKey("palm_sapling");
    public static final RegistryKey<Item> PALM_SAPLING_ITEM_KEY = itemKey("palm_sapling");
    public static final Block PALM_SAPLING = new ExploreSaplingBlock(0, AbstractBlock.Settings.create()
            .registryKey(PALM_SAPLING_KEY)
            .mapColor(MapColor.DARK_GREEN)
            .noCollision()
            .ticksRandomly()
            .breakInstantly()
            .sounds(BlockSoundGroup.GRASS)
            .pistonBehavior(PistonBehavior.DESTROY));

    public static final RegistryKey<Block> COCONUT_BLOCK_KEY = blockKey("coconut_block");
    public static final RegistryKey<Item> COCONUT_BLOCK_ITEM_KEY = itemKey("coconut_block");
    public static final Block COCONUT_BLOCK = new CoconutBlock(AbstractBlock.Settings.create()
            .registryKey(COCONUT_BLOCK_KEY)
            .mapColor(MapColor.BROWN)
            .strength(0.6f)
            .nonOpaque()
            .sounds(BlockSoundGroup.WOOD)
            .pistonBehavior(PistonBehavior.DESTROY));

    public static final RegistryKey<Block> MANGO_LEAVES_KEY = blockKey("mango_leaves");
    public static final RegistryKey<Item> MANGO_LEAVES_ITEM_KEY = itemKey("mango_leaves");
    public static final Block MANGO_LEAVES = new FruitLeavesBlock(0, AbstractBlock.Settings.create()
            .registryKey(MANGO_LEAVES_KEY)
            .mapColor(MapColor.DARK_GREEN)
            .strength(0.2f)
            .ticksRandomly()
            .sounds(BlockSoundGroup.GRASS)
            .nonOpaque()
            .allowsSpawning(Blocks::canSpawnOnLeaves)
            .suffocates(Blocks::never)
            .blockVision(Blocks::never)
            .burnable()
            .pistonBehavior(PistonBehavior.DESTROY)
            .solidBlock(Blocks::never));

    public static final RegistryKey<Block> MANGO_SAPLING_KEY = blockKey("mango_sapling");
    public static final RegistryKey<Item> MANGO_SAPLING_ITEM_KEY = itemKey("mango_sapling");
    public static final Block MANGO_SAPLING = new ExploreSaplingBlock(1, AbstractBlock.Settings.create()
            .registryKey(MANGO_SAPLING_KEY)
            .mapColor(MapColor.DARK_GREEN)
            .noCollision()
            .ticksRandomly()
            .breakInstantly()
            .sounds(BlockSoundGroup.GRASS)
            .pistonBehavior(PistonBehavior.DESTROY));

    public static final RegistryKey<Block> BANANA_LEAVES_KEY = blockKey("banana_leaves");
    public static final RegistryKey<Item> BANANA_LEAVES_ITEM_KEY = itemKey("banana_leaves");
    public static final Block BANANA_LEAVES = new FruitLeavesBlock(1, AbstractBlock.Settings.create()
            .registryKey(BANANA_LEAVES_KEY)
            .mapColor(MapColor.DARK_GREEN)
            .strength(0.2f)
            .ticksRandomly()
            .sounds(BlockSoundGroup.GRASS)
            .nonOpaque()
            .allowsSpawning(Blocks::canSpawnOnLeaves)
            .suffocates(Blocks::never)
            .blockVision(Blocks::never)
            .burnable()
            .pistonBehavior(PistonBehavior.DESTROY)
            .solidBlock(Blocks::never));

    public static final RegistryKey<Block> BANANA_SAPLING_KEY = blockKey("banana_sapling");
    public static final RegistryKey<Item> BANANA_SAPLING_ITEM_KEY = itemKey("banana_sapling");
    public static final Block BANANA_SAPLING = new ExploreSaplingBlock(2, AbstractBlock.Settings.create()
            .registryKey(BANANA_SAPLING_KEY)
            .mapColor(MapColor.DARK_GREEN)
            .noCollision()
            .ticksRandomly()
            .breakInstantly()
            .sounds(BlockSoundGroup.GRASS)
            .pistonBehavior(PistonBehavior.DESTROY));

    public static final RegistryKey<Block> AGUACATE_LEAVES_KEY = blockKey("aguacate_leaves");
    public static final RegistryKey<Item> AGUACATE_LEAVES_ITEM_KEY = itemKey("aguacate_leaves");
    public static final Block AGUACATE_LEAVES = new FruitLeavesBlock(2, AbstractBlock.Settings.create()
            .registryKey(AGUACATE_LEAVES_KEY)
            .mapColor(MapColor.DARK_GREEN)
            .strength(0.2f)
            .ticksRandomly()
            .sounds(BlockSoundGroup.GRASS)
            .nonOpaque()
            .allowsSpawning(Blocks::canSpawnOnLeaves)
            .suffocates(Blocks::never)
            .blockVision(Blocks::never)
            .burnable()
            .pistonBehavior(PistonBehavior.DESTROY)
            .solidBlock(Blocks::never));

    public static final RegistryKey<Block> AGUACATE_SAPLING_KEY = blockKey("aguacate_sapling");
    public static final RegistryKey<Item> AGUACATE_SAPLING_ITEM_KEY = itemKey("aguacate_sapling");
    public static final Block AGUACATE_SAPLING = new ExploreSaplingBlock(3, AbstractBlock.Settings.create()
            .registryKey(AGUACATE_SAPLING_KEY)
            .mapColor(MapColor.DARK_GREEN)
            .noCollision()
            .ticksRandomly()
            .breakInstantly()
            .sounds(BlockSoundGroup.GRASS)
            .pistonBehavior(PistonBehavior.DESTROY));

    public static final RegistryKey<Block> BALIZA_TERRY_KEY = blockKey("baliza_terry");
    public static final RegistryKey<Item> BALIZA_TERRY_ITEM_KEY = itemKey("baliza_terry");
    public static final Block BALIZA_TERRY = new BalizaTerryBlock(AbstractBlock.Settings.create()
            .registryKey(BALIZA_TERRY_KEY)
            .mapColor(MapColor.DIAMOND_BLUE)
            .requiresTool()
            .strength(4.0f, 8.0f)
            .luminance(state -> 12)
            .sounds(BlockSoundGroup.GLASS));

    public static final RegistryKey<Block> BRECHA_GLITCH_KEY = blockKey("brecha_glitch");
    public static final RegistryKey<Item> BRECHA_GLITCH_ITEM_KEY = itemKey("brecha_glitch");
    public static final Block BRECHA_GLITCH = new BrechaGlitchBlock(AbstractBlock.Settings.create()
            .registryKey(BRECHA_GLITCH_KEY)
            .mapColor(MapColor.PURPLE)
            .requiresTool()
            .strength(6.0f, 12.0f)
            .luminance(state -> 10)
            .sounds(BlockSoundGroup.AMETHYST_BLOCK));

    public static final RegistryKey<Block> ALTAR_ECOS_ANTI_KEY = blockKey("altar_ecos_anti");
    public static final RegistryKey<Item> ALTAR_ECOS_ANTI_ITEM_KEY = itemKey("altar_ecos_anti");
    public static final Block ALTAR_ECOS_ANTI = new AltarEcosAntiBlock(AbstractBlock.Settings.create()
            .registryKey(ALTAR_ECOS_ANTI_KEY)
            .mapColor(MapColor.BLACK)
            .requiresTool()
            .strength(8.0f, 18.0f)
            .luminance(state -> 11)
            .sounds(BlockSoundGroup.NETHERITE));

    // Familias completas de madera estilo vanilla (Palmera, Mango, Platanero y Aguacate)
    private static Block createPalmPillarBlock(String id, MapColor topColor, MapColor sideColor) {
        return new PalmLogBlock(AbstractBlock.Settings.create()
                .registryKey(blockKey(id))
                .mapColor(state -> state.get(PillarBlock.AXIS) == Direction.Axis.Y ? topColor : sideColor)
                .strength(2.0f)
                .burnable()
                .sounds(BlockSoundGroup.WOOD));
    }

    private static Block createWoodPillarBlock(String id, MapColor topColor, MapColor sideColor) {
        return new PillarBlock(AbstractBlock.Settings.create()
                .registryKey(blockKey(id))
                .mapColor(state -> state.get(PillarBlock.AXIS) == Direction.Axis.Y ? topColor : sideColor)
                .strength(2.0f)
                .burnable()
                .sounds(BlockSoundGroup.WOOD));
    }

    private static Block createPlanksBlock(String id, MapColor color) {
        return new Block(AbstractBlock.Settings.create()
                .registryKey(blockKey(id))
                .mapColor(color)
                .strength(2.0f, 3.0f)
                .burnable()
                .sounds(BlockSoundGroup.WOOD));
    }

    private static Block createWoodenStairsBlock(String id, Block basePlanks, MapColor color) {
        return new StairsBlock(basePlanks.getDefaultState(), AbstractBlock.Settings.create()
                .registryKey(blockKey(id))
                .mapColor(color)
                .strength(2.0f, 3.0f)
                .burnable()
                .sounds(BlockSoundGroup.WOOD)) {};
    }

    private static Block createWoodenSlabBlock(String id, MapColor color) {
        return new SlabBlock(AbstractBlock.Settings.create()
                .registryKey(blockKey(id))
                .mapColor(color)
                .strength(2.0f, 3.0f)
                .burnable()
                .sounds(BlockSoundGroup.WOOD));
    }

    private static Block createWoodenFenceBlock(String id, MapColor color) {
        return new FenceBlock(AbstractBlock.Settings.create()
                .registryKey(blockKey(id))
                .mapColor(color)
                .strength(2.0f, 3.0f)
                .burnable()
                .sounds(BlockSoundGroup.WOOD));
    }

    private static Block createWoodenFenceGateBlock(String id, MapColor color) {
        return new FenceGateBlock(WoodType.OAK, AbstractBlock.Settings.create()
                .registryKey(blockKey(id))
                .mapColor(color)
                .strength(2.0f, 3.0f)
                .burnable()
                .sounds(BlockSoundGroup.WOOD));
    }

    private static Block createWoodenDoorBlock(String id, MapColor color) {
        return new DoorBlock(BlockSetType.OAK, AbstractBlock.Settings.create()
                .registryKey(blockKey(id))
                .mapColor(color)
                .strength(3.0f)
                .nonOpaque()
                .burnable()
                .pistonBehavior(PistonBehavior.DESTROY)
                .sounds(BlockSoundGroup.WOOD)) {};
    }

    private static Block createWoodenTrapdoorBlock(String id, MapColor color) {
        return new TrapdoorBlock(BlockSetType.OAK, AbstractBlock.Settings.create()
                .registryKey(blockKey(id))
                .mapColor(color)
                .strength(3.0f)
                .nonOpaque()
                .burnable()
                .sounds(BlockSoundGroup.WOOD)) {};
    }

    private static Block createWoodenPressurePlateBlock(String id, MapColor color) {
        return new PressurePlateBlock(BlockSetType.OAK, AbstractBlock.Settings.create()
                .registryKey(blockKey(id))
                .mapColor(color)
                .noCollision()
                .strength(0.5f)
                .burnable()
                .pistonBehavior(PistonBehavior.DESTROY)
                .sounds(BlockSoundGroup.WOOD)) {};
    }

    private static Block createWoodenButtonBlock(String id) {
        return new ButtonBlock(BlockSetType.OAK, 30, AbstractBlock.Settings.create()
                .registryKey(blockKey(id))
                .noCollision()
                .strength(0.5f)
                .pistonBehavior(PistonBehavior.DESTROY)
                .sounds(BlockSoundGroup.WOOD)) {};
    }

    // Variantes restantes de Palmera
    public static final Block STRIPPED_PALM_LOG = createPalmPillarBlock("stripped_palm_log", MapColor.OAK_TAN, MapColor.OAK_TAN);
    public static final Block PALM_WOOD = createPalmPillarBlock("palm_wood", MapColor.SPRUCE_BROWN, MapColor.SPRUCE_BROWN);
    public static final Block STRIPPED_PALM_WOOD = createPalmPillarBlock("stripped_palm_wood", MapColor.OAK_TAN, MapColor.OAK_TAN);
    public static final Block PALM_STAIRS = createWoodenStairsBlock("palm_stairs", PALM_PLANKS, MapColor.OAK_TAN);
    public static final Block PALM_SLAB = createWoodenSlabBlock("palm_slab", MapColor.OAK_TAN);
    public static final Block PALM_FENCE = createWoodenFenceBlock("palm_fence", MapColor.OAK_TAN);
    public static final Block PALM_FENCE_GATE = createWoodenFenceGateBlock("palm_fence_gate", MapColor.OAK_TAN);
    public static final Block PALM_DOOR = createWoodenDoorBlock("palm_door", MapColor.OAK_TAN);
    public static final Block PALM_TRAPDOOR = createWoodenTrapdoorBlock("palm_trapdoor", MapColor.OAK_TAN);
    public static final Block PALM_PRESSURE_PLATE = createWoodenPressurePlateBlock("palm_pressure_plate", MapColor.OAK_TAN);
    public static final Block PALM_BUTTON = createWoodenButtonBlock("palm_button");

    // Familia completa de Mango
    public static final Block MANGO_LOG = createWoodPillarBlock("mango_log", MapColor.TERRACOTTA_ORANGE, MapColor.SPRUCE_BROWN);
    public static final Block STRIPPED_MANGO_LOG = createWoodPillarBlock("stripped_mango_log", MapColor.TERRACOTTA_ORANGE, MapColor.TERRACOTTA_ORANGE);
    public static final Block MANGO_WOOD = createWoodPillarBlock("mango_wood", MapColor.SPRUCE_BROWN, MapColor.SPRUCE_BROWN);
    public static final Block STRIPPED_MANGO_WOOD = createWoodPillarBlock("stripped_mango_wood", MapColor.TERRACOTTA_ORANGE, MapColor.TERRACOTTA_ORANGE);
    public static final Block MANGO_PLANKS = createPlanksBlock("mango_planks", MapColor.TERRACOTTA_ORANGE);
    public static final Block MANGO_STAIRS = createWoodenStairsBlock("mango_stairs", MANGO_PLANKS, MapColor.TERRACOTTA_ORANGE);
    public static final Block MANGO_SLAB = createWoodenSlabBlock("mango_slab", MapColor.TERRACOTTA_ORANGE);
    public static final Block MANGO_FENCE = createWoodenFenceBlock("mango_fence", MapColor.TERRACOTTA_ORANGE);
    public static final Block MANGO_FENCE_GATE = createWoodenFenceGateBlock("mango_fence_gate", MapColor.TERRACOTTA_ORANGE);
    public static final Block MANGO_DOOR = createWoodenDoorBlock("mango_door", MapColor.TERRACOTTA_ORANGE);
    public static final Block MANGO_TRAPDOOR = createWoodenTrapdoorBlock("mango_trapdoor", MapColor.TERRACOTTA_ORANGE);
    public static final Block MANGO_PRESSURE_PLATE = createWoodenPressurePlateBlock("mango_pressure_plate", MapColor.TERRACOTTA_ORANGE);
    public static final Block MANGO_BUTTON = createWoodenButtonBlock("mango_button");

    // Familia completa de Platanero (Banana)
    public static final Block BANANA_LOG = createWoodPillarBlock("banana_log", MapColor.PALE_YELLOW, MapColor.PALE_GREEN);
    public static final Block STRIPPED_BANANA_LOG = createWoodPillarBlock("stripped_banana_log", MapColor.PALE_YELLOW, MapColor.PALE_YELLOW);
    public static final Block BANANA_WOOD = createWoodPillarBlock("banana_wood", MapColor.PALE_GREEN, MapColor.PALE_GREEN);
    public static final Block STRIPPED_BANANA_WOOD = createWoodPillarBlock("stripped_banana_wood", MapColor.PALE_YELLOW, MapColor.PALE_YELLOW);
    public static final Block BANANA_PLANKS = createPlanksBlock("banana_planks", MapColor.PALE_YELLOW);
    public static final Block BANANA_STAIRS = createWoodenStairsBlock("banana_stairs", BANANA_PLANKS, MapColor.PALE_YELLOW);
    public static final Block BANANA_SLAB = createWoodenSlabBlock("banana_slab", MapColor.PALE_YELLOW);
    public static final Block BANANA_FENCE = createWoodenFenceBlock("banana_fence", MapColor.PALE_YELLOW);
    public static final Block BANANA_FENCE_GATE = createWoodenFenceGateBlock("banana_fence_gate", MapColor.PALE_YELLOW);
    public static final Block BANANA_DOOR = createWoodenDoorBlock("banana_door", MapColor.PALE_YELLOW);
    public static final Block BANANA_TRAPDOOR = createWoodenTrapdoorBlock("banana_trapdoor", MapColor.PALE_YELLOW);
    public static final Block BANANA_PRESSURE_PLATE = createWoodenPressurePlateBlock("banana_pressure_plate", MapColor.PALE_YELLOW);
    public static final Block BANANA_BUTTON = createWoodenButtonBlock("banana_button");

    // Familia completa de Aguacate
    public static final Block AGUACATE_LOG = createWoodPillarBlock("aguacate_log", MapColor.BROWN, MapColor.TERRACOTTA_BROWN);
    public static final Block STRIPPED_AGUACATE_LOG = createWoodPillarBlock("stripped_aguacate_log", MapColor.BROWN, MapColor.BROWN);
    public static final Block AGUACATE_WOOD = createWoodPillarBlock("aguacate_wood", MapColor.TERRACOTTA_BROWN, MapColor.TERRACOTTA_BROWN);
    public static final Block STRIPPED_AGUACATE_WOOD = createWoodPillarBlock("stripped_aguacate_wood", MapColor.BROWN, MapColor.BROWN);
    public static final Block AGUACATE_PLANKS = createPlanksBlock("aguacate_planks", MapColor.BROWN);
    public static final Block AGUACATE_STAIRS = createWoodenStairsBlock("aguacate_stairs", AGUACATE_PLANKS, MapColor.BROWN);
    public static final Block AGUACATE_SLAB = createWoodenSlabBlock("aguacate_slab", MapColor.BROWN);
    public static final Block AGUACATE_FENCE = createWoodenFenceBlock("aguacate_fence", MapColor.BROWN);
    public static final Block AGUACATE_FENCE_GATE = createWoodenFenceGateBlock("aguacate_fence_gate", MapColor.BROWN);
    public static final Block AGUACATE_DOOR = createWoodenDoorBlock("aguacate_door", MapColor.BROWN);
    public static final Block AGUACATE_TRAPDOOR = createWoodenTrapdoorBlock("aguacate_trapdoor", MapColor.BROWN);
    public static final Block AGUACATE_PRESSURE_PLATE = createWoodenPressurePlateBlock("aguacate_pressure_plate", MapColor.BROWN);
    public static final Block AGUACATE_BUTTON = createWoodenButtonBlock("aguacate_button");

    private static void registerWoodVariant(String id, Block block) {
        registerBlock(blockKey(id), itemKey(id), block);
    }

    private static void registerAntiBlock(RegistryKey<Block> blockKey, RegistryKey<Item> itemKey, Block block) {
        Registry.register(Registries.BLOCK, blockKey, block);
        Registry.register(
                Registries.ITEM,
                itemKey,
                new BlockItem(block, new Item.Settings().registryKey(itemKey).rarity(Rarity.EPIC))
        );
    }

    private static void registerProgressionBlock(RegistryKey<Block> blockKey, RegistryKey<Item> itemKey, Block block, Rarity rarity, boolean fireproof) {
        Registry.register(Registries.BLOCK, blockKey, block);
        Item.Settings settings = new Item.Settings().registryKey(itemKey).rarity(rarity);
        if (fireproof) {
            settings = settings.fireproof();
        }
        Registry.register(Registries.ITEM, itemKey, new BlockItem(block, settings));
    }

    private static void registerSimple(Block block, RegistryKey<Block> key) {
        registerBlock(key, itemKey(key.getValue().getPath()), block);
    }

    public static void registerModBlocks() {
        registerSimple(MESA_DRAFTEA_DIAZ, MESA_DRAFTEA_DIAZ_KEY);
        registerSimple(RULETA_TODO_O_NADA, RULETA_TODO_O_NADA_KEY);
        registerSimple(DEATH_MURAL, DEATH_MURAL_KEY);
        registerSimple(CISTERNA_HATCH, CISTERNA_HATCH_KEY);
        registerSimple(FOREST_WALL_NOTICE, FOREST_WALL_NOTICE_KEY);
        registerSimple(FOREST_GROUND_NOTICE, FOREST_GROUND_NOTICE_KEY);
        registerSimple(CASINO_SOFA, CASINO_SOFA_KEY);
        registerSimple(CASINO_COFFEE_TABLE, CASINO_COFFEE_TABLE_KEY);
        registerSimple(CASINO_COCKTAIL_TABLE, CASINO_COCKTAIL_TABLE_KEY);
        registerSimple(CASINO_BAR_STOOL, CASINO_BAR_STOOL_KEY);
        registerSimple(CASINO_PALM_POT, CASINO_PALM_POT_KEY);
        registerSimple(CASINO_MONSTERA_POT, CASINO_MONSTERA_POT_KEY);
        registerSimple(NEON_SIGN_CARDS, NEON_SIGN_CARDS_KEY);
        registerSimple(NEON_SIGN_CHIP, NEON_SIGN_CHIP_KEY);
        registerSimple(NEON_SIGN_DICE, NEON_SIGN_DICE_KEY);
        registerSimple(NEON_SIGN_777, NEON_SIGN_777_KEY);

        Prueba_no1.LOGGER.info("Registrando bloques para " + Prueba_no1.MOD_ID);

        registerBlock(SCARLET_ORE_KEY, SCARLET_ORE_ITEM_KEY, SCARLET_ORE);
        registerBlock(DEEPSLATE_SCARLET_ORE_KEY, DEEPSLATE_SCARLET_ORE_ITEM_KEY, DEEPSLATE_SCARLET_ORE);
        registerBlock(SCARLET_BLOCK_KEY, SCARLET_BLOCK_ITEM_KEY, SCARLET_BLOCK);
        Registry.register(Registries.BLOCK, REFINED_SCARLET_BLOCK_KEY, REFINED_SCARLET_BLOCK);
        Registry.register(
                Registries.ITEM,
                REFINED_SCARLET_BLOCK_ITEM_KEY,
                new BlockItem(REFINED_SCARLET_BLOCK, new Item.Settings().registryKey(REFINED_SCARLET_BLOCK_ITEM_KEY).fireproof())
        );
        registerProgressionBlock(JADE_VOLCANICO_ORE_KEY, JADE_VOLCANICO_ORE_ITEM_KEY, JADE_VOLCANICO_ORE, Rarity.RARE, false);
        registerProgressionBlock(DEEPSLATE_JADE_VOLCANICO_ORE_KEY, DEEPSLATE_JADE_VOLCANICO_ORE_ITEM_KEY, DEEPSLATE_JADE_VOLCANICO_ORE, Rarity.RARE, false);
        registerProgressionBlock(SALARIO_IMPERIAL_BLOCK_KEY, SALARIO_IMPERIAL_BLOCK_ITEM_KEY, SALARIO_IMPERIAL_BLOCK, Rarity.RARE, true);
        registerProgressionBlock(ANORITA_ORE_KEY, ANORITA_ORE_ITEM_KEY, ANORITA_ORE, Rarity.RARE, false);
        registerProgressionBlock(ANORITA_BLOCK_KEY, ANORITA_BLOCK_ITEM_KEY, ANORITA_BLOCK, Rarity.EPIC, true);
        registerProgressionBlock(FULGURITE_BLOCK_KEY, FULGURITE_BLOCK_ITEM_KEY, FULGURITE_BLOCK, Rarity.RARE, false);
        registerProgressionBlock(ASTRALITA_ORE_KEY, ASTRALITA_ORE_ITEM_KEY, ASTRALITA_ORE, Rarity.EPIC, true);
        registerProgressionBlock(ASTRALITA_CROMICA_BLOCK_KEY, ASTRALITA_CROMICA_BLOCK_ITEM_KEY, ASTRALITA_CROMICA_BLOCK, Rarity.EPIC, true);
        registerProgressionBlock(TALLO_CORALINO_ASTRAL_KEY, TALLO_CORALINO_ASTRAL_ITEM_KEY, TALLO_CORALINO_ASTRAL, Rarity.RARE, true);
        registerProgressionBlock(BULBO_CROMICO_KEY, BULBO_CROMICO_ITEM_KEY, BULBO_CROMICO, Rarity.EPIC, true);
        registerProgressionBlock(BROTE_CORALINO_ASTRAL_KEY, BROTE_CORALINO_ASTRAL_ITEM_KEY, BROTE_CORALINO_ASTRAL, Rarity.RARE, true);
        registerBlock(JEFRI_MAILBOX_KEY, JEFRI_MAILBOX_ITEM_KEY, JEFRI_MAILBOX);
        registerBlock(WHITE_HOUSE_MAILBOX_KEY, WHITE_HOUSE_MAILBOX_ITEM_KEY, WHITE_HOUSE_MAILBOX);
        registerBlock(PODCAST_CASSETTE_KEY, PODCAST_CASSETTE_ITEM_KEY, PODCAST_CASSETTE);
        registerBlock(AMLO_STATUE_KEY, AMLO_STATUE_ITEM_KEY, AMLO_STATUE);
        registerBlock(CASILLA_ELECTORAL_KEY, CASILLA_ELECTORAL_ITEM_KEY, CASILLA_ELECTORAL);
        Registry.register(Registries.BLOCK, SOCCER_BALL_BLOCK_KEY, SOCCER_BALL_BLOCK);
        Registry.register(Registries.BLOCK, PODCAST_MICROPHONE_KEY, PODCAST_MICROPHONE);
        Registry.register(
                Registries.ITEM,
                PODCAST_MICROPHONE_ITEM_KEY,
                new CosmeticBlockItem(PODCAST_MICROPHONE, new Item.Settings().registryKey(PODCAST_MICROPHONE_ITEM_KEY).maxCount(16).rarity(Rarity.UNCOMMON))
        );
        registerBlock(DRAFTEA_KEY, DRAFTEA_ITEM_KEY, DRAFTEA);
        registerBlock(CASINO_LIGHT_KEY, CASINO_LIGHT_ITEM_KEY, CASINO_LIGHT);
        registerBlock(DRAFTEA_LIGHT_KEY, DRAFTEA_LIGHT_ITEM_KEY, DRAFTEA_LIGHT);
        registerBlock(CASINO_CHAIR_KEY, CASINO_CHAIR_ITEM_KEY, CASINO_CHAIR);
        registerBlock(DJ_TURNTABLE_KEY, DJ_TURNTABLE_ITEM_KEY, DJ_TURNTABLE);
        registerBlock(DJ_MIXER_KEY, DJ_MIXER_ITEM_KEY, DJ_MIXER);
        registerBlock(DJ_CONTROLLER_KEY, DJ_CONTROLLER_ITEM_KEY, DJ_CONTROLLER);
        registerAntiBlock(ANTI_GLITCH_BLOCK_KEY, ANTI_GLITCH_BLOCK_ITEM_KEY, ANTI_GLITCH_BLOCK);
        registerAntiBlock(ANTI_ERROR_CORE_KEY, ANTI_ERROR_CORE_ITEM_KEY, ANTI_ERROR_CORE);
        registerAntiBlock(ANTI_CORRUPTED_VOID_KEY, ANTI_CORRUPTED_VOID_ITEM_KEY, ANTI_CORRUPTED_VOID);
        registerAntiBlock(ANTI_FORCE_FIELD_KEY, ANTI_FORCE_FIELD_ITEM_KEY, ANTI_FORCE_FIELD);
        registerBlock(PRIME_MINISTER_CARTOGRAPHY_TABLE_KEY, PRIME_MINISTER_CARTOGRAPHY_TABLE_ITEM_KEY, PRIME_MINISTER_CARTOGRAPHY_TABLE);
        registerBlock(VILLAGE_LIGHT_POLE_KEY, VILLAGE_LIGHT_POLE_ITEM_KEY, VILLAGE_LIGHT_POLE);
        registerBlock(VILLAGE_LIGHT_POLE_TOP_KEY, VILLAGE_LIGHT_POLE_TOP_ITEM_KEY, VILLAGE_LIGHT_POLE_TOP);
        registerBlock(MERCANCIA_KEY, MERCANCIA_ITEM_KEY, MERCANCIA);
        Registry.register(Registries.BLOCK, MARIJUANA_CROP_KEY, MARIJUANA_CROP);
        registerBlock(PALM_LOG_KEY, PALM_LOG_ITEM_KEY, PALM_LOG);
        registerWoodVariant("stripped_palm_log", STRIPPED_PALM_LOG);
        registerWoodVariant("palm_wood", PALM_WOOD);
        registerWoodVariant("stripped_palm_wood", STRIPPED_PALM_WOOD);
        registerBlock(PALM_PLANKS_KEY, PALM_PLANKS_ITEM_KEY, PALM_PLANKS);
        registerWoodVariant("palm_stairs", PALM_STAIRS);
        registerWoodVariant("palm_slab", PALM_SLAB);
        registerWoodVariant("palm_fence", PALM_FENCE);
        registerWoodVariant("palm_fence_gate", PALM_FENCE_GATE);
        registerWoodVariant("palm_door", PALM_DOOR);
        registerWoodVariant("palm_trapdoor", PALM_TRAPDOOR);
        registerWoodVariant("palm_pressure_plate", PALM_PRESSURE_PLATE);
        registerWoodVariant("palm_button", PALM_BUTTON);
        registerBlock(PALM_LEAVES_KEY, PALM_LEAVES_ITEM_KEY, PALM_LEAVES);
        registerBlock(PALM_SAPLING_KEY, PALM_SAPLING_ITEM_KEY, PALM_SAPLING);
        registerBlock(COCONUT_BLOCK_KEY, COCONUT_BLOCK_ITEM_KEY, COCONUT_BLOCK);

        registerWoodVariant("mango_log", MANGO_LOG);
        registerWoodVariant("stripped_mango_log", STRIPPED_MANGO_LOG);
        registerWoodVariant("mango_wood", MANGO_WOOD);
        registerWoodVariant("stripped_mango_wood", STRIPPED_MANGO_WOOD);
        registerWoodVariant("mango_planks", MANGO_PLANKS);
        registerWoodVariant("mango_stairs", MANGO_STAIRS);
        registerWoodVariant("mango_slab", MANGO_SLAB);
        registerWoodVariant("mango_fence", MANGO_FENCE);
        registerWoodVariant("mango_fence_gate", MANGO_FENCE_GATE);
        registerWoodVariant("mango_door", MANGO_DOOR);
        registerWoodVariant("mango_trapdoor", MANGO_TRAPDOOR);
        registerWoodVariant("mango_pressure_plate", MANGO_PRESSURE_PLATE);
        registerWoodVariant("mango_button", MANGO_BUTTON);
        registerBlock(MANGO_LEAVES_KEY, MANGO_LEAVES_ITEM_KEY, MANGO_LEAVES);
        registerBlock(MANGO_SAPLING_KEY, MANGO_SAPLING_ITEM_KEY, MANGO_SAPLING);

        registerWoodVariant("banana_log", BANANA_LOG);
        registerWoodVariant("stripped_banana_log", STRIPPED_BANANA_LOG);
        registerWoodVariant("banana_wood", BANANA_WOOD);
        registerWoodVariant("stripped_banana_wood", STRIPPED_BANANA_WOOD);
        registerWoodVariant("banana_planks", BANANA_PLANKS);
        registerWoodVariant("banana_stairs", BANANA_STAIRS);
        registerWoodVariant("banana_slab", BANANA_SLAB);
        registerWoodVariant("banana_fence", BANANA_FENCE);
        registerWoodVariant("banana_fence_gate", BANANA_FENCE_GATE);
        registerWoodVariant("banana_door", BANANA_DOOR);
        registerWoodVariant("banana_trapdoor", BANANA_TRAPDOOR);
        registerWoodVariant("banana_pressure_plate", BANANA_PRESSURE_PLATE);
        registerWoodVariant("banana_button", BANANA_BUTTON);
        registerBlock(BANANA_LEAVES_KEY, BANANA_LEAVES_ITEM_KEY, BANANA_LEAVES);
        registerBlock(BANANA_SAPLING_KEY, BANANA_SAPLING_ITEM_KEY, BANANA_SAPLING);

        registerWoodVariant("aguacate_log", AGUACATE_LOG);
        registerWoodVariant("stripped_aguacate_log", STRIPPED_AGUACATE_LOG);
        registerWoodVariant("aguacate_wood", AGUACATE_WOOD);
        registerWoodVariant("stripped_aguacate_wood", STRIPPED_AGUACATE_WOOD);
        registerWoodVariant("aguacate_planks", AGUACATE_PLANKS);
        registerWoodVariant("aguacate_stairs", AGUACATE_STAIRS);
        registerWoodVariant("aguacate_slab", AGUACATE_SLAB);
        registerWoodVariant("aguacate_fence", AGUACATE_FENCE);
        registerWoodVariant("aguacate_fence_gate", AGUACATE_FENCE_GATE);
        registerWoodVariant("aguacate_door", AGUACATE_DOOR);
        registerWoodVariant("aguacate_trapdoor", AGUACATE_TRAPDOOR);
        registerWoodVariant("aguacate_pressure_plate", AGUACATE_PRESSURE_PLATE);
        registerWoodVariant("aguacate_button", AGUACATE_BUTTON);
        registerBlock(AGUACATE_LEAVES_KEY, AGUACATE_LEAVES_ITEM_KEY, AGUACATE_LEAVES);
        registerBlock(AGUACATE_SAPLING_KEY, AGUACATE_SAPLING_ITEM_KEY, AGUACATE_SAPLING);

        registerProgressionBlock(BALIZA_TERRY_KEY, BALIZA_TERRY_ITEM_KEY, BALIZA_TERRY, Rarity.RARE, false);
        registerProgressionBlock(BRECHA_GLITCH_KEY, BRECHA_GLITCH_ITEM_KEY, BRECHA_GLITCH, Rarity.EPIC, true);
        registerProgressionBlock(ALTAR_ECOS_ANTI_KEY, ALTAR_ECOS_ANTI_ITEM_KEY, ALTAR_ECOS_ANTI, Rarity.EPIC, true);

        // Descortezado con hacha e inflamabilidad estilo vanilla
        StrippableBlockRegistry.register(PALM_LOG, STRIPPED_PALM_LOG);
        StrippableBlockRegistry.register(PALM_WOOD, STRIPPED_PALM_WOOD);
        StrippableBlockRegistry.register(MANGO_LOG, STRIPPED_MANGO_LOG);
        StrippableBlockRegistry.register(MANGO_WOOD, STRIPPED_MANGO_WOOD);
        StrippableBlockRegistry.register(BANANA_LOG, STRIPPED_BANANA_LOG);
        StrippableBlockRegistry.register(BANANA_WOOD, STRIPPED_BANANA_WOOD);
        StrippableBlockRegistry.register(AGUACATE_LOG, STRIPPED_AGUACATE_LOG);
        StrippableBlockRegistry.register(AGUACATE_WOOD, STRIPPED_AGUACATE_WOOD);

        FlammableBlockRegistry flammable = FlammableBlockRegistry.getDefaultInstance();
        for (Block logOrWood : new Block[]{
                PALM_LOG, STRIPPED_PALM_LOG, PALM_WOOD, STRIPPED_PALM_WOOD,
                MANGO_LOG, STRIPPED_MANGO_LOG, MANGO_WOOD, STRIPPED_MANGO_WOOD,
                BANANA_LOG, STRIPPED_BANANA_LOG, BANANA_WOOD, STRIPPED_BANANA_WOOD,
                AGUACATE_LOG, STRIPPED_AGUACATE_LOG, AGUACATE_WOOD, STRIPPED_AGUACATE_WOOD
        }) {
            flammable.add(logOrWood, 5, 5);
        }
        for (Block plankVariant : new Block[]{
                PALM_PLANKS, PALM_STAIRS, PALM_SLAB, PALM_FENCE, PALM_FENCE_GATE,
                MANGO_PLANKS, MANGO_STAIRS, MANGO_SLAB, MANGO_FENCE, MANGO_FENCE_GATE,
                BANANA_PLANKS, BANANA_STAIRS, BANANA_SLAB, BANANA_FENCE, BANANA_FENCE_GATE,
                AGUACATE_PLANKS, AGUACATE_STAIRS, AGUACATE_SLAB, AGUACATE_FENCE, AGUACATE_FENCE_GATE
        }) {
            flammable.add(plankVariant, 5, 20);
        }
        for (Block leaf : new Block[]{PALM_LEAVES, MANGO_LEAVES, BANANA_LEAVES, AGUACATE_LEAVES}) {
            flammable.add(leaf, 30, 60);
        }

        // Inyectar al inventario del creativo ordenado por categoría
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.NATURAL).register(entries -> {
            entries.add(SCARLET_ORE);
            entries.add(DEEPSLATE_SCARLET_ORE);
            entries.add(JADE_VOLCANICO_ORE);
            entries.add(DEEPSLATE_JADE_VOLCANICO_ORE);
            entries.add(ANORITA_ORE);
            entries.add(FULGURITE_BLOCK);
            entries.add(ASTRALITA_ORE);
            entries.add(TALLO_CORALINO_ASTRAL);
            entries.add(BULBO_CROMICO);
            entries.add(BROTE_CORALINO_ASTRAL);
            entries.add(PALM_LOG);
            entries.add(PALM_LEAVES);
            entries.add(PALM_SAPLING);
            entries.add(COCONUT_BLOCK);
            entries.add(MANGO_LOG);
            entries.add(MANGO_LEAVES);
            entries.add(MANGO_SAPLING);
            entries.add(BANANA_LOG);
            entries.add(BANANA_LEAVES);
            entries.add(BANANA_SAPLING);
            entries.add(AGUACATE_LOG);
            entries.add(AGUACATE_LEAVES);
            entries.add(AGUACATE_SAPLING);
        });

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FUNCTIONAL).register(entries -> {
            entries.add(PRIME_MINISTER_CARTOGRAPHY_TABLE);
            entries.add(VILLAGE_LIGHT_POLE);
            entries.add(VILLAGE_LIGHT_POLE_TOP);
            entries.add(JEFRI_MAILBOX);
            entries.add(WHITE_HOUSE_MAILBOX);
            entries.add(PODCAST_CASSETTE);
            entries.add(AMLO_STATUE);
            entries.add(CASILLA_ELECTORAL);
            entries.add(PODCAST_MICROPHONE);
            entries.add(DRAFTEA);
            entries.add(CASINO_LIGHT);
            entries.add(DRAFTEA_LIGHT);
            entries.add(CASINO_CHAIR);
            entries.add(DJ_TURNTABLE);
            entries.add(DJ_MIXER);
            entries.add(DJ_CONTROLLER);
            entries.add(MESA_DRAFTEA_DIAZ);
            entries.add(RULETA_TODO_O_NADA);
            entries.add(DEATH_MURAL);
            entries.add(CISTERNA_HATCH);
            entries.add(FOREST_WALL_NOTICE);
            entries.add(FOREST_GROUND_NOTICE);
            entries.add(BALIZA_TERRY);
            entries.add(BRECHA_GLITCH);
            entries.add(ALTAR_ECOS_ANTI);
            for (Block decor : CASINO_DECOR) {
                entries.add(decor);
            }
        });

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.BUILDING_BLOCKS).register(entries -> {
            entries.add(SCARLET_BLOCK);
            entries.add(REFINED_SCARLET_BLOCK);
            entries.add(SALARIO_IMPERIAL_BLOCK);
            entries.add(ANORITA_BLOCK);
            entries.add(FULGURITE_BLOCK);
            entries.add(ASTRALITA_CROMICA_BLOCK);
            entries.add(MERCANCIA);

            entries.add(PALM_LOG);
            entries.add(PALM_WOOD);
            entries.add(STRIPPED_PALM_LOG);
            entries.add(STRIPPED_PALM_WOOD);
            entries.add(PALM_PLANKS);
            entries.add(PALM_STAIRS);
            entries.add(PALM_SLAB);
            entries.add(PALM_FENCE);
            entries.add(PALM_FENCE_GATE);
            entries.add(PALM_DOOR);
            entries.add(PALM_TRAPDOOR);
            entries.add(PALM_PRESSURE_PLATE);
            entries.add(PALM_BUTTON);

            entries.add(MANGO_LOG);
            entries.add(MANGO_WOOD);
            entries.add(STRIPPED_MANGO_LOG);
            entries.add(STRIPPED_MANGO_WOOD);
            entries.add(MANGO_PLANKS);
            entries.add(MANGO_STAIRS);
            entries.add(MANGO_SLAB);
            entries.add(MANGO_FENCE);
            entries.add(MANGO_FENCE_GATE);
            entries.add(MANGO_DOOR);
            entries.add(MANGO_TRAPDOOR);
            entries.add(MANGO_PRESSURE_PLATE);
            entries.add(MANGO_BUTTON);

            entries.add(BANANA_LOG);
            entries.add(BANANA_WOOD);
            entries.add(STRIPPED_BANANA_LOG);
            entries.add(STRIPPED_BANANA_WOOD);
            entries.add(BANANA_PLANKS);
            entries.add(BANANA_STAIRS);
            entries.add(BANANA_SLAB);
            entries.add(BANANA_FENCE);
            entries.add(BANANA_FENCE_GATE);
            entries.add(BANANA_DOOR);
            entries.add(BANANA_TRAPDOOR);
            entries.add(BANANA_PRESSURE_PLATE);
            entries.add(BANANA_BUTTON);

            entries.add(AGUACATE_LOG);
            entries.add(AGUACATE_WOOD);
            entries.add(STRIPPED_AGUACATE_LOG);
            entries.add(STRIPPED_AGUACATE_WOOD);
            entries.add(AGUACATE_PLANKS);
            entries.add(AGUACATE_STAIRS);
            entries.add(AGUACATE_SLAB);
            entries.add(AGUACATE_FENCE);
            entries.add(AGUACATE_FENCE_GATE);
            entries.add(AGUACATE_DOOR);
            entries.add(AGUACATE_TRAPDOOR);
            entries.add(AGUACATE_PRESSURE_PLATE);
            entries.add(AGUACATE_BUTTON);

            entries.add(CASINO_LIGHT);
            entries.add(DRAFTEA_LIGHT);
            entries.add(ANTI_GLITCH_BLOCK);
            entries.add(ANTI_ERROR_CORE);
            entries.add(ANTI_CORRUPTED_VOID);
            entries.add(ANTI_FORCE_FIELD);
        });
    }
}
