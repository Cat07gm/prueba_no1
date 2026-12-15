package pruebano1.modid;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.item.model.special.SpecialModelTypes;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import pruebano1.modid.client.AmloCinematicController;
import pruebano1.modid.client.AmloRenderer;
import pruebano1.modid.client.AmloVoiceSoundInstance;
import pruebano1.modid.client.AnoritaTridentEntityRenderer;
import pruebano1.modid.client.AnoritaTridentSpecialModelRenderer;
import pruebano1.modid.client.AntiColossalAttackRenderer;
import pruebano1.modid.client.AntiForceFieldRenderer;
import pruebano1.modid.client.AntiGlitchHudOverlay;
import pruebano1.modid.client.AntiGlitchWaveClient;
import pruebano1.modid.client.AntiLonTerryBossMusicInstance;
import pruebano1.modid.client.AntiLonTerryCinematicController;
import pruebano1.modid.client.AntiLonTerryCinematicRenderer;
import pruebano1.modid.client.AntiLonTerryRenderer;
import pruebano1.modid.client.AstralitaStarParticle;
import pruebano1.modid.client.F3CompassHudOverlay;
import pruebano1.modid.client.BananaProjectileRenderer;
import pruebano1.modid.client.BetitoRenderer;
import pruebano1.modid.client.CasaJoseTorresMobRenderer;
import pruebano1.modid.client.CharlieEpsteinPopupOverlay;
import pruebano1.modid.client.CharlieKirkBossMusicInstance;
import pruebano1.modid.client.CharlieKirkCinematicController;
import pruebano1.modid.client.CharlieKirkRenderer;
import pruebano1.modid.client.CharlieWeaponParticle;
import pruebano1.modid.client.CisternaBossMusicInstance;
import pruebano1.modid.client.CisternaCinematicController;
import pruebano1.modid.client.CisternaClientState;
import pruebano1.modid.client.CisternaHoodedRenderer;
import pruebano1.modid.client.ClaudiaSheinbaumRenderer;
import pruebano1.modid.client.ClientDailyMissionState;
import pruebano1.modid.client.DailyMissionHudOverlay;
import pruebano1.modid.client.DamaDelAbismoRenderer;
import pruebano1.modid.client.LonTerryMaskShrineRenderer;
import pruebano1.modid.client.MobHealthHudOverlay;
import pruebano1.modid.client.DayCounterOverlay;
import pruebano1.modid.client.DeathMuralBlockEntityRenderer;
import pruebano1.modid.client.DeathMuralScreen;
import pruebano1.modid.client.DespensaDifProjectileRenderer;
import pruebano1.modid.client.IsraelitaVillagerRenderer;
import pruebano1.modid.client.MaziIllagerRenderer;
import pruebano1.modid.client.VillagePoleCableRenderer;
import pruebano1.modid.client.DonaldTrumpRenderer;
import pruebano1.modid.client.DownedHudOverlay;
import pruebano1.modid.client.DrafteaBlockEntityRenderer;
import pruebano1.modid.client.EmotecraftVfxClient;
import pruebano1.modid.client.NinaFubolitaRenderer;
import pruebano1.modid.client.NinaFutbolistaRenderer;
import pruebano1.modid.client.PrankHudOverlay;
import pruebano1.modid.client.RuletaTodoONadaBlockEntityRenderer;
import pruebano1.modid.client.RuletaTodoONadaScreen;
import pruebano1.modid.client.EncapsulatedVirusParticle;
import pruebano1.modid.client.encyclopedia.EncyclopediaScreen;
import pruebano1.modid.client.FerOvillaRenderer;
import pruebano1.modid.client.GuardProjectileRenderer;
import pruebano1.modid.client.HelloKittyParticle;
import pruebano1.modid.client.IceBallProjectileRenderer;
import pruebano1.modid.client.JefriBossMusicInstance;
import pruebano1.modid.client.JefriPensteinRenderer;
import pruebano1.modid.client.JoseTorresBossMusicInstance;
import pruebano1.modid.client.JoseTorresRenderer;
import pruebano1.modid.client.JoseTorresVoiceSoundInstance;
import pruebano1.modid.client.KotexProjectileRenderer;
import pruebano1.modid.client.PalacioNacionalMobRenderer;
import pruebano1.modid.client.PiDidiBossMusicInstance;
import pruebano1.modid.client.PiDidiRenderer;
import pruebano1.modid.client.PibbleDialogueOverlay;
import pruebano1.modid.client.PibbleInteractionScreen;
import pruebano1.modid.client.PibbleRenderer;
import pruebano1.modid.client.PlayerDeathKoOverlay;
import pruebano1.modid.client.PrisonNpcRenderer;
import pruebano1.modid.client.SprayPaintHudOverlay;
import pruebano1.modid.client.TonyFase1Renderer;
import pruebano1.modid.client.TonyFase2Renderer;
import pruebano1.modid.client.TonyFase3Renderer;
import pruebano1.modid.client.ValentinaPrietaRenderer;
import pruebano1.modid.client.ValiiFloralParticle;
import pruebano1.modid.client.ValiiMagicProjectileRenderer;
import pruebano1.modid.client.ValiiUwuInteractionScreen;
import pruebano1.modid.client.AmloAllyRenderer;
import pruebano1.modid.client.CharlieKirkAllyRenderer;
import pruebano1.modid.client.ChurrumaisRenderer;
import pruebano1.modid.client.ClientStoryProgression;
import pruebano1.modid.client.CompanionInteractionScreen;
import pruebano1.modid.client.RoqueRenderer;
import pruebano1.modid.client.StoryDialogueCameraController;
import pruebano1.modid.client.StoryObjectiveScreen;
import pruebano1.modid.client.ZioxRenderer;
import pruebano1.modid.client.ValiiUwuRenderer;
import pruebano1.modid.client.VitorJugoRenderer;
import pruebano1.modid.client.WeedLeafParticle;
import pruebano1.modid.client.WhiteHouseGuardRenderer;
import pruebano1.modid.client.YostinBiberRenderer;
import pruebano1.modid.entity.ActiveBossTracker;
import pruebano1.modid.entity.AmloEntity;
import pruebano1.modid.entity.AntiLonTerryEntity;
import pruebano1.modid.entity.CharlieKirkEntity;
import pruebano1.modid.entity.DamaDelAbismoEntity;
import pruebano1.modid.entity.JefriPensteinEntity;
import pruebano1.modid.entity.JoseTorresEntity;
import pruebano1.modid.entity.LonTerryMaskShrineEntity;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.entity.NinaFubolitaEntity;
import pruebano1.modid.entity.PiDidiEntity;
import pruebano1.modid.network.CharlieEpsteinPopupPayload;
import pruebano1.modid.network.CisternaBoundsPayload;
import pruebano1.modid.network.CompanionMenuPayload;
import pruebano1.modid.network.DailyMissionSyncPayload;
import pruebano1.modid.network.DeathMuralOpenPayload;
import pruebano1.modid.network.DownedPlayersSyncPayload;
import pruebano1.modid.network.PibbleDialoguePayload;
import pruebano1.modid.network.PibbleOpenMenuPayload;
import pruebano1.modid.network.PlayerDeathKoPayload;
import pruebano1.modid.network.PrankClientStatePayload;
import pruebano1.modid.network.RuletaOpenPayload;
import pruebano1.modid.network.StoryDialoguePayload;
import pruebano1.modid.network.StoryProgressionSyncPayload;
import pruebano1.modid.network.ValiiUwuOpenMenuPayload;
import pruebano1.modid.network.AntiArenaStatePayload;
import pruebano1.modid.network.AntiColossalAttackPayload;
import pruebano1.modid.network.AntiGlitchWavePayload;
import pruebano1.modid.network.AstralitaSpikeChargePayload;
import pruebano1.modid.network.DungeonBowArrowSyncPayload;
import pruebano1.modid.world.AstralitaSpikeChargeManager;
import pruebano1.modid.world.CasinoPrankManager;
import pruebano1.modid.world.DownedStateManager;

import java.util.List;

public class Prueba_no1Client implements ClientModInitializer {

    private static PiDidiBossMusicInstance activeBossMusic = null;
    private static JefriBossMusicInstance activeJefriMusic = null;
    private static JoseTorresBossMusicInstance activeJoseTorresMusic = null;
    private static JoseTorresVoiceSoundInstance activeJoseTorresVoice = null;
    private static AmloVoiceSoundInstance activeAmloVoice = null;
    private static CharlieKirkBossMusicInstance activeCharlieKirkMusic = null;
    private static AntiLonTerryBossMusicInstance activeAntiLonTerryMusic = null;
    private static CisternaBossMusicInstance activeCisternaMusic = null;
    private static boolean antiBossFullTrackFinished = false;
    private static int lastCharlieMusicEntityId = -1;
    private static boolean charlieIntroFinished = false;
    private static int lastJoseEntityId = -1;
    private static int lastJoseVoiceSeq = 0;
    private static int lastAmloEntityId = -1;
    private static int lastAmloVoiceSeq = 0;
    private static int lastAntiLonTerryId = -1;
    private static int lastAntiLonTerryPhase = 1;
    private static int activeTiktokCinematicTick = 0;
    private static int activeJoseTorresCinematicTick = 0;
    private static int activeCharlieKirkCinematicTick = 0;
    private static boolean activeDeathCageCinematic = false;
    private static boolean activeCisternaCinematic = false;
    private static boolean activeAmloCinematic = false;
    private static boolean activeAntiLonTerryCinematic = false;
    private static boolean wasInJefriCinematic = false;
    private static boolean savedHudHidden = false;
    private static Perspective savedPerspective = Perspective.FIRST_PERSON;
    private static KeyBinding encyclopediaKey = null;
    private static KeyBinding dailyMissionsKey = null;
    private static KeyBinding storyObjectivesKey = null;
    private static int perfSuggestionCountdown = -1;
    private static int pendingPerfScreenOpenTicks = -1;

    @Nullable
    public static KeyBinding getEncyclopediaKey() {
        return encyclopediaKey;
    }

    @Nullable
    public static KeyBinding getDailyMissionsKey() {
        return dailyMissionsKey;
    }

    @Nullable
    public static KeyBinding getStoryObjectivesKey() {
        return storyObjectivesKey;
    }

    public static boolean isInAnyBossCinematic() {
        return activeTiktokCinematicTick > 0
                || activeDeathCageCinematic
                || activeJoseTorresCinematicTick > 0
                || activeCharlieKirkCinematicTick > 0
                || activeCisternaCinematic
                || activeAmloCinematic
                || activeAntiLonTerryCinematic
                || wasInJefriCinematic;
    }

    @Override
    public void onInitializeClient() {
        encyclopediaKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.prueba_no1.encyclopedia",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                "category.prueba_no1.lon_terry"
        ));
        dailyMissionsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.prueba_no1.daily_missions",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_H,
                "category.prueba_no1.lon_terry"
        ));
        storyObjectivesKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.prueba_no1.story_objectives",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_J,
                "category.prueba_no1.lon_terry"
        ));
        LonTerryMaskShrineEntity.clientReadyChecker = ClientDailyMissionState::isReadyToClaim;
        AntiForceFieldRenderer.init();

        EntityRendererRegistry.register(ModEntities.PI_DIDI, PiDidiRenderer::new);
        EntityRendererRegistry.register(ModEntities.YOSTIN_BIBER, YostinBiberRenderer::new);
        EntityRendererRegistry.register(ModEntities.VITOR_JUGO, VitorJugoRenderer::new);
        EntityRendererRegistry.register(ModEntities.FER_OVILLA, FerOvillaRenderer::new);
        EntityRendererRegistry.register(ModEntities.BANANA_PROJECTILE, BananaProjectileRenderer::new);
        EntityRendererRegistry.register(ModEntities.VALENTINA_PRIETA, ValentinaPrietaRenderer::new);
        EntityRendererRegistry.register(ModEntities.JEFRI_PENSTEIN, JefriPensteinRenderer::new);
        EntityRendererRegistry.register(ModEntities.JOSE_TORRES, JoseTorresRenderer::new);
        EntityRendererRegistry.register(ModEntities.KOTEX_PROJECTILE, KotexProjectileRenderer::new);
        EntityRendererRegistry.register(ModEntities.ICE_BALL_PROJECTILE, IceBallProjectileRenderer::new);
        EntityRendererRegistry.register(ModEntities.GIANT_ICE_BALL_PROJECTILE, IceBallProjectileRenderer::createGiant);
        EntityRendererRegistry.register(ModEntities.FIRE_BALL_PROJECTILE, ctx ->
                new net.minecraft.client.render.entity.FlyingItemEntityRenderer<>(ctx, 1.15F, true));
        EntityRendererRegistry.register(ModEntities.SEAT, net.minecraft.client.render.entity.EmptyEntityRenderer::new);
        EntityRendererRegistry.register(ModEntities.TONY_FASE1, TonyFase1Renderer::new);
        EntityRendererRegistry.register(ModEntities.TONY_FASE2, TonyFase2Renderer::new);
        EntityRendererRegistry.register(ModEntities.TONY_FASE3, TonyFase3Renderer::new);
        EntityRendererRegistry.register(ModEntities.CHARLIE_KIRK, CharlieKirkRenderer::new);
        EntityRendererRegistry.register(ModEntities.DONALD_TRUMP, DonaldTrumpRenderer::new);
        EntityRendererRegistry.register(ModEntities.HIPLER, MaziIllagerRenderer::forHipler);
        EntityRendererRegistry.register(ModEntities.WHITE_HOUSE_GUARD_PISTOL, WhiteHouseGuardRenderer::pistol);
        EntityRendererRegistry.register(ModEntities.WHITE_HOUSE_GUARD_RIFLE, WhiteHouseGuardRenderer::rifle);
        EntityRendererRegistry.register(ModEntities.WHITE_HOUSE_GUARD_BAZOOKA, WhiteHouseGuardRenderer::bazooka);
        EntityRendererRegistry.register(ModEntities.GUARD_BULLET_PROJECTILE, GuardProjectileRenderer::bullet);
        EntityRendererRegistry.register(ModEntities.GUARD_ROCKET_PROJECTILE, GuardProjectileRenderer::rocket);
        EntityRendererRegistry.register(ModEntities.PIBBLE, PibbleRenderer::new);
        EntityRendererRegistry.register(ModEntities.VALII_UWU, ValiiUwuRenderer::new);
        EntityRendererRegistry.register(ModEntities.ROQUE, RoqueRenderer::new);
        EntityRendererRegistry.register(ModEntities.ZIOX, ZioxRenderer::new);
        EntityRendererRegistry.register(ModEntities.CHURRUMAIS, ChurrumaisRenderer::new);
        EntityRendererRegistry.register(ModEntities.CHARLIE_KIRK_ALLY, CharlieKirkAllyRenderer::new);
        EntityRendererRegistry.register(ModEntities.AMLO_ALLY, AmloAllyRenderer::new);
        EntityRendererRegistry.register(ModEntities.VALII_MAGIC_PROJECTILE, ValiiMagicProjectileRenderer::new);
        EntityRendererRegistry.register(ModEntities.DAMA_DEL_ABISMO, DamaDelAbismoRenderer::new);
        EntityRendererRegistry.register(ModEntities.NINA_FUBOLITA, NinaFubolitaRenderer::new);
        EntityRendererRegistry.register(ModEntities.NINA_FUTBOLISTA, NinaFutbolistaRenderer::new);
        EntityRendererRegistry.register(ModEntities.CISTERNA_HOODED_MOLOTOV, CisternaHoodedRenderer::molotov);
        EntityRendererRegistry.register(ModEntities.CISTERNA_HOODED_SIGN, CisternaHoodedRenderer::sign);
        EntityRendererRegistry.register(ModEntities.CISTERNA_HOODED_GAS, CisternaHoodedRenderer::gas);
        EntityRendererRegistry.register(ModEntities.CISTERNA_HOODED_BLOATED, CisternaHoodedRenderer::bloated);
        EntityRendererRegistry.register(ModEntities.FEMINISTA, CisternaHoodedRenderer::feminista);
        EntityRendererRegistry.register(ModEntities.BETITO, BetitoRenderer::new);
        EntityRendererRegistry.register(ModEntities.SOCCER_BALL_PROJECTILE, ctx ->
                new net.minecraft.client.render.entity.FlyingItemEntityRenderer<>(ctx, 1.0F, false));
        EntityRendererRegistry.register(ModEntities.MOLOTOV_PROJECTILE, ctx ->
                new net.minecraft.client.render.entity.FlyingItemEntityRenderer<>(ctx, 1.0F, true));
        EntityRendererRegistry.register(ModEntities.ABYSSAL_WATER_BOLT_PROJECTILE, pruebano1.modid.client.AbyssalWaterBoltRenderer::new);
        EntityRendererRegistry.register(ModEntities.BETITO_VOMIT_PROJECTILE, ctx ->
                new net.minecraft.client.render.entity.FlyingItemEntityRenderer<>(ctx, 1.15F, false));
        EntityRendererRegistry.register(ModEntities.ANORITA_TRIDENT, AnoritaTridentEntityRenderer::new);
        SpecialModelTypes.ID_MAPPER.put(
                Identifier.of(Prueba_no1.MOD_ID, "anorita_trident"),
                AnoritaTridentSpecialModelRenderer.Unbaked.CODEC
        );
        EntityRendererRegistry.register(ModEntities.GUSGRI, CasaJoseTorresMobRenderer::gusgri);
        EntityRendererRegistry.register(ModEntities.TIA_KARI, CasaJoseTorresMobRenderer::tiaKari);
        EntityRendererRegistry.register(ModEntities.CARLITA, CasaJoseTorresMobRenderer::carlita);
        EntityRendererRegistry.register(ModEntities.GRUPO_FIRME, CasaJoseTorresMobRenderer::grupoFirme);
        EntityRendererRegistry.register(ModEntities.MANGO_PROJECTILE, ctx ->
                new net.minecraft.client.render.entity.FlyingItemEntityRenderer<>(ctx, 1.0F, false));
        EntityRendererRegistry.register(ModEntities.TEAR_GAS_PROJECTILE, ctx ->
                new net.minecraft.client.render.entity.FlyingItemEntityRenderer<>(ctx, 1.05F, false));
        EntityRendererRegistry.register(ModEntities.AMLO, AmloRenderer::new);
        EntityRendererRegistry.register(ModEntities.CLAUDIA_SHEINBAUM, ClaudiaSheinbaumRenderer::new);
        EntityRendererRegistry.register(ModEntities.PALACIO_ABANDERADO, PalacioNacionalMobRenderer::abanderado);
        EntityRendererRegistry.register(ModEntities.PALACIO_SERVIDOR_NACION, PalacioNacionalMobRenderer::servidorNacion);
        EntityRendererRegistry.register(ModEntities.PALACIO_VOCERO_MANANERA, PalacioNacionalMobRenderer::voceroMananera);
        EntityRendererRegistry.register(ModEntities.PALACIO_GRANADERO, PalacioNacionalMobRenderer::granadero);
        EntityRendererRegistry.register(ModEntities.CHAPITO, PrisonNpcRenderer::chapito);
        EntityRendererRegistry.register(ModEntities.MADURO, PrisonNpcRenderer::maduro);
        EntityRendererRegistry.register(ModEntities.PI_DIDI_PRISIONERO, PrisonNpcRenderer::piDidiPrisionero);
        EntityRendererRegistry.register(ModEntities.BIENESTAR_CARD_PROJECTILE, pruebano1.modid.client.BienestarCardProjectileRenderer::new);
        EntityRendererRegistry.register(ModEntities.DESPENSA_DIF_PROJECTILE, DespensaDifProjectileRenderer::new);
        EntityRendererRegistry.register(ModEntities.LON_TERRY_MASK_SHRINE, LonTerryMaskShrineRenderer::new);
        EntityRendererRegistry.register(ModEntities.CAJERO_OXXO, pruebano1.modid.client.CajeroOxxoRenderer::new);
        EntityRendererRegistry.register(ModEntities.EL_TAQUERO, pruebano1.modid.client.TaqueroRenderer::new);
        EntityRendererRegistry.register(ModEntities.ANTI_LON_TERRY, AntiLonTerryRenderer::new);
        EntityRendererRegistry.register(ModEntities.END_WHALE, pruebano1.modid.client.EndWhaleRenderer::new);
        EntityRendererRegistry.register(EntityType.VILLAGER, IsraelitaVillagerRenderer::new);
        EntityRendererRegistry.register(EntityType.PILLAGER, MaziIllagerRenderer::forPillager);
        EntityRendererRegistry.register(EntityType.VINDICATOR, MaziIllagerRenderer::forVindicator);
        EntityRendererRegistry.register(EntityType.EVOKER, MaziIllagerRenderer::forEvoker);

        BlockEntityRendererFactories.register(ModBlockEntities.DRAFTEA, DrafteaBlockEntityRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.RULETA_TODO_O_NADA, RuletaTodoONadaBlockEntityRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.DEATH_MURAL, DeathMuralBlockEntityRenderer::new);
        BlockEntityRendererFactories.register(ModBlockEntities.VILLAGE_LIGHT_POLE_TOP, VillagePoleCableRenderer::new);
        // Plantas del casino y modelos transparentes
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(),
                ModBlocks.CASINO_PALM_POT, ModBlocks.CASINO_MONSTERA_POT,
                ModBlocks.FOREST_WALL_NOTICE, ModBlocks.FOREST_GROUND_NOTICE,
                ModBlocks.PODCAST_MICROPHONE,
                ModBlocks.AMLO_STATUE, ModBlocks.CASILLA_ELECTORAL, ModBlocks.SOCCER_BALL_BLOCK,
                ModBlocks.ASTRALITA_ORE, ModBlocks.ASTRALITA_CROMICA_BLOCK,
                ModBlocks.TALLO_CORALINO_ASTRAL, ModBlocks.BULBO_CROMICO, ModBlocks.BROTE_CORALINO_ASTRAL,
                ModBlocks.MARIJUANA_CROP,
                ModBlocks.VILLAGE_LIGHT_POLE, ModBlocks.VILLAGE_LIGHT_POLE_TOP,
                ModBlocks.PALM_LEAVES, ModBlocks.PALM_SAPLING, ModBlocks.COCONUT_BLOCK,
                ModBlocks.PALM_DOOR, ModBlocks.PALM_TRAPDOOR,
                ModBlocks.MANGO_LEAVES, ModBlocks.MANGO_SAPLING,
                ModBlocks.MANGO_DOOR, ModBlocks.MANGO_TRAPDOOR,
                ModBlocks.BANANA_LEAVES, ModBlocks.BANANA_SAPLING,
                ModBlocks.BANANA_DOOR, ModBlocks.BANANA_TRAPDOOR,
                ModBlocks.AGUACATE_LEAVES, ModBlocks.AGUACATE_SAPLING,
                ModBlocks.AGUACATE_DOOR, ModBlocks.AGUACATE_TRAPDOOR,
                ModBlocks.OXXO_FOOD_SHELF);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getTranslucent(),
                ModBlocks.JADE_VOLCANICO_ORE,
                ModBlocks.DEEPSLATE_JADE_VOLCANICO_ORE,
                ModBlocks.SALARIO_IMPERIAL_BLOCK,
                ModBlocks.ANTI_FORCE_FIELD,
                ModBlocks.OXXO_COOLER);

        ParticleFactoryRegistry.getInstance().register(ModParticles.HELLO_KITTY, HelloKittyParticle.Factory::new);
        ParticleFactoryRegistry.getInstance().register(ModParticles.WEED_LEAF, WeedLeafParticle.Factory::new);
        ParticleFactoryRegistry.getInstance().register(ModParticles.ENCAPSULATED_VIRUS, EncapsulatedVirusParticle.Factory::new);
        ParticleFactoryRegistry.getInstance().register(ModParticles.CHARLIE_WEAPON, CharlieWeaponParticle.Factory::new);
        ParticleFactoryRegistry.getInstance().register(ModParticles.VALII_PINK_PETAL, ValiiFloralParticle.Factory::new);
        ParticleFactoryRegistry.getInstance().register(ModParticles.VALII_WHITE_FLOWER, ValiiFloralParticle.Factory::new);
        ParticleFactoryRegistry.getInstance().register(ModParticles.ASTRALITA_STAR, AstralitaStarParticle.Factory::new);

        HandledScreens.register(
                pruebano1.modid.screen.ModScreenHandlers.TERRY_BACKPACK,
                pruebano1.modid.client.TerryBackpackScreen::new
        );
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) -> {
            if (entityRenderer instanceof PlayerEntityRenderer playerRenderer) {
                registrationHelper.register(new pruebano1.modid.client.PlayerPocketItemFeatureRenderer(playerRenderer));
                registrationHelper.register(new pruebano1.modid.client.Top1TitleBadgeFeatureRenderer(playerRenderer));
                registrationHelper.register(new pruebano1.modid.client.PlayerElectrifiedFeatureRenderer(playerRenderer));
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(pruebano1.modid.network.PocketTotemPopPayload.ID, (payload, context) -> {
            context.client().execute(() -> pruebano1.modid.client.PocketTotemClientCache.record(payload.stack()));
        });

        ClientPlayNetworking.registerGlobalReceiver(PlayerDeathKoPayload.ID, (payload, context) -> {
            context.client().execute(() -> PlayerDeathKoOverlay.trigger(payload.deadPlayerName()));
        });

        ClientPlayNetworking.registerGlobalReceiver(CharlieEpsteinPopupPayload.ID, (payload, context) -> {
            context.client().execute(() -> CharlieEpsteinPopupOverlay.trigger(payload.phase2()));
        });

        ClientPlayNetworking.registerGlobalReceiver(DownedPlayersSyncPayload.ID, (payload, context) -> {
            context.client().execute(() -> DownedStateManager.setClientDownedEntries(payload));
        });
        ClientPlayNetworking.registerGlobalReceiver(PrankClientStatePayload.ID, (payload, context) -> {
            context.client().execute(() -> CasinoPrankManager.applyClientPayload(payload));
        });
        ClientPlayNetworking.registerGlobalReceiver(RuletaOpenPayload.ID, (payload, context) -> {
            context.client().execute(() -> {
                MinecraftClient mc = context.client();
                if (mc.currentScreen instanceof RuletaTodoONadaScreen openScreen && openScreen.matchesPos(payload.pos())) {
                    openScreen.applyPayload(payload);
                } else if (payload.openScreen()) {
                    mc.setScreen(new RuletaTodoONadaScreen(payload));
                }
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(DeathMuralOpenPayload.ID, (payload, context) -> {
            context.client().execute(() -> context.client().setScreen(new DeathMuralScreen(payload)));
        });

        ClientPlayNetworking.registerGlobalReceiver(pruebano1.modid.network.CasinoBoundsPayload.ID, (payload, context) -> {
            context.client().execute(() -> pruebano1.modid.world.DrafteaCasinoManager.setClientBounds(payload));
        });

        // Sincronización de límites del Lobby principal
        ClientPlayNetworking.registerGlobalReceiver(pruebano1.modid.network.LobbyBoundsPayload.ID, (payload, context) -> {
            context.client().execute(() -> pruebano1.modid.world.LobbyTowerManager.setClientBounds(payload));
        });
        ClientPlayNetworking.registerGlobalReceiver(CisternaBoundsPayload.ID, (payload, context) -> {
            context.client().execute(() -> CisternaClientState.setBounds(payload));
        });
		ClientPlayNetworking.registerGlobalReceiver(pruebano1.modid.network.SprayPaintSplatterPayload.ID, (payload, context) -> {
			context.client().execute(() -> SprayPaintHudOverlay.trigger(payload.durationTicks(), payload.seed()));
		});
		ClientPlayNetworking.registerGlobalReceiver(pruebano1.modid.network.TearGasBlurPayload.ID, (payload, context) -> {
			context.client().execute(() -> pruebano1.modid.client.TearGasClientState.trigger(payload.durationTicks(), payload.intensity()));
		});
		ClientPlayNetworking.registerGlobalReceiver(pruebano1.modid.network.BossAttackVfxPayload.ID, (payload, context) -> {
			context.client().execute(() -> pruebano1.modid.client.BossAttackVfxRenderer.enqueue(payload));
		});
		ClientPlayNetworking.registerGlobalReceiver(AntiGlitchWavePayload.ID, (payload, context) -> {
			context.client().execute(() -> AntiGlitchWaveClient.queueWave(payload));
		});
		ClientPlayNetworking.registerGlobalReceiver(AntiArenaStatePayload.ID, (payload, context) -> {
			context.client().execute(() -> AntiForceFieldRenderer.applyState(payload));
		});
		ClientPlayNetworking.registerGlobalReceiver(AntiColossalAttackPayload.ID, (payload, context) -> {
			context.client().execute(() -> AntiColossalAttackRenderer.applyPayload(payload));
		});
		ClientPlayNetworking.registerGlobalReceiver(pruebano1.modid.network.ElectrifiedPlayersSyncPayload.ID, (payload, context) -> {
			context.client().execute(() -> pruebano1.modid.client.ElectrificationClientState.applyPayload(payload));
		});
		WorldRenderEvents.BEFORE_ENTITIES.register(ctx -> pruebano1.modid.client.ScartyWingTrailRenderer.beginEntityPass());
		WorldRenderEvents.AFTER_ENTITIES.register(AntiGlitchWaveClient::render);
		WorldRenderEvents.AFTER_ENTITIES.register(AntiForceFieldRenderer::render);
		WorldRenderEvents.AFTER_ENTITIES.register(AntiColossalAttackRenderer::renderWorld);
		WorldRenderEvents.AFTER_ENTITIES.register(AntiLonTerryCinematicRenderer::renderWorld);
		WorldRenderEvents.AFTER_ENTITIES.register(EmotecraftVfxClient::renderWorld);
		WorldRenderEvents.AFTER_ENTITIES.register(pruebano1.modid.client.ElectrificationClientState::renderWorld);
		WorldRenderEvents.AFTER_ENTITIES.register(pruebano1.modid.client.BossAttackVfxRenderer::renderWorld);
		WorldRenderEvents.AFTER_ENTITIES.register(pruebano1.modid.client.CreeperForceFieldRenderer::render);
		WorldRenderEvents.AFTER_ENTITIES.register(pruebano1.modid.client.ScartyWingTrailRenderer::renderWorld);
		ClientPlayNetworking.registerGlobalReceiver(pruebano1.modid.network.CreeperShieldSyncPayload.ID, (payload, context) ->
				context.client().execute(() -> pruebano1.modid.client.CreeperShieldClientState.applySync(payload))
		);
		ClientPlayNetworking.registerGlobalReceiver(pruebano1.modid.network.CreeperShieldTriggerPayload.ID, (payload, context) ->
				context.client().execute(() -> pruebano1.modid.client.CreeperShieldClientState.trigger(payload))
		);
		ClientPlayNetworking.registerGlobalReceiver(AstralitaSpikeChargePayload.ID, (payload, context) -> {
			context.client().execute(() -> AstralitaSpikeChargeManager.applyClientPayload(payload));
		});
		ClientPlayNetworking.registerGlobalReceiver(DungeonBowArrowSyncPayload.ID, (payload, context) -> {
			context.client().execute(() -> {
				MinecraftClient mc = context.client();
				net.minecraft.entity.Entity target = mc.world != null ? mc.world.getEntityById(payload.entityId()) : null;
				if (target instanceof pruebano1.modid.item.DungeonBowArrowAccess access) {
					pruebano1.modid.item.DungeonBowItem.Kind[] kinds = pruebano1.modid.item.DungeonBowItem.Kind.values();
					int idx = payload.kindOrdinal() & 0xFF;
					if (idx < kinds.length) {
						access.prueba_no1$applyClientSync(kinds[idx], payload.abilityMask() & 0xFF);
					}
				} else {
					pruebano1.modid.item.DungeonBowItem.putPendingClientArrowSync(payload);
				}
			});
		});
        ClientPlayNetworking.registerGlobalReceiver(pruebano1.modid.network.DungeonProgressionPayload.ID, (payload, context) -> {
            context.client().execute(() -> pruebano1.modid.client.encyclopedia.ClientDungeonProgression.applyPayload(payload));
        });
        ClientPlayNetworking.registerGlobalReceiver(DailyMissionSyncPayload.ID, (payload, context) -> {
            context.client().execute(() -> ClientDailyMissionState.applyPayload(payload));
        });
        ClientPlayNetworking.registerGlobalReceiver(PibbleOpenMenuPayload.ID, (payload, context) ->
                context.client().execute(() -> {
                    if (!PibbleDialogueOverlay.isDialogueBoxActive()) {
                        MinecraftClient.getInstance().setScreen(new PibbleInteractionScreen(payload));
                    }
                })
        );
        ClientPlayNetworking.registerGlobalReceiver(ValiiUwuOpenMenuPayload.ID, (payload, context) ->
                context.client().execute(() -> {
                    if (!PibbleDialogueOverlay.isDialogueBoxActive()) {
                        MinecraftClient.getInstance().setScreen(new ValiiUwuInteractionScreen(payload));
                    }
                })
        );
        ClientPlayNetworking.registerGlobalReceiver(PibbleDialoguePayload.ID, (payload, context) ->
                context.client().execute(() -> PibbleDialogueOverlay.startDialogue(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(StoryDialoguePayload.ID, (payload, context) ->
                context.client().execute(() -> PibbleDialogueOverlay.startStoryDialogue(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(pruebano1.modid.network.StoryDialogueEditorSyncPayload.ID, (payload, context) ->
                context.client().execute(() -> pruebano1.modid.client.StoryDialogueEditorScreen.handleSyncPayload(payload))
        );
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, tooltipContext, tooltipType, lines) -> {
            if (pruebano1.modid.item.MarijuanaFoodHelper.isMarijuanaInfused(stack)) {
                lines.add(net.minecraft.text.Text.translatable("tooltip.prueba_no1.marijuana_infused.header")
                        .formatted(net.minecraft.util.Formatting.GREEN));
                lines.add(net.minecraft.text.Text.translatable("tooltip.prueba_no1.marijuana_infused.effect")
                        .formatted(net.minecraft.util.Formatting.DARK_GREEN));
                lines.add(net.minecraft.text.Text.translatable("tooltip.prueba_no1.marijuana_infused.rule")
                        .formatted(net.minecraft.util.Formatting.GRAY));
            }
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null
                    && mc.player.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItem.ASTRALITA_CROMICA_CHESTPLATE)) {
                int hitCount = AstralitaSpikeChargeManager.getClientHitCount(mc.player);
                if (hitCount > 0) {
                    net.minecraft.item.Item item = stack.getItem();
                    if (stack.isOf(ModItem.ASTRALITA_CROMICA_CHESTPLATE)
                            || item instanceof net.minecraft.item.SwordItem
                            || item instanceof net.minecraft.item.MiningToolItem
                            || item instanceof net.minecraft.item.TridentItem
                            || item instanceof net.minecraft.item.MaceItem
                            || item instanceof net.minecraft.item.RangedWeaponItem) {
                        double bonus = AstralitaSpikeChargeManager.getClientBonusDamage(mc.player);
                        lines.add(net.minecraft.text.Text.translatable(
                                        "tooltip.prueba_no1.astralita_cromica.active_fury",
                                        Integer.toString(hitCount),
                                        String.format(java.util.Locale.ROOT, "%.1f", bonus))
                                .formatted(net.minecraft.util.Formatting.LIGHT_PURPLE));
                    }
                }
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(StoryProgressionSyncPayload.ID, (payload, context) ->
                context.client().execute(() -> ClientStoryProgression.applyPayload(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(CompanionMenuPayload.ID, (payload, context) ->
                context.client().execute(() -> {
                    if (!PibbleDialogueOverlay.isDialogueBoxActive()) {
                        MinecraftClient.getInstance().setScreen(new CompanionInteractionScreen(payload));
                    }
                })
        );
        ClientPlayNetworking.registerGlobalReceiver(pruebano1.modid.network.StoryNpcMenuPayload.ID, (payload, context) ->
                context.client().execute(() -> {
                    if (!PibbleDialogueOverlay.isDialogueBoxActive()) {
                        MinecraftClient.getInstance().setScreen(new pruebano1.modid.client.StoryNpcInteractionScreen(payload));
                    }
                })
        );
        ClientPlayNetworking.registerGlobalReceiver(pruebano1.modid.network.ArmandoEventSyncPayload.ID, (payload, context) ->
                context.client().execute(() -> pruebano1.modid.client.ArmandoElOrdenClient.applyEventPayload(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(pruebano1.modid.network.ArmandoShadowEntitySyncPayload.ID, (payload, context) ->
                context.client().execute(() -> pruebano1.modid.client.ArmandoElOrdenClient.applyShadowPayload(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(pruebano1.modid.network.NocheRedsSyncPayload.ID, (payload, context) ->
                context.client().execute(() -> pruebano1.modid.client.NocheRedsClient.applyEventPayload(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(pruebano1.modid.network.DesarmandoSyncPayload.ID, (payload, context) ->
                context.client().execute(() -> pruebano1.modid.client.DesarmandoClient.applyPayload(payload))
        );
        ClientPlayNetworking.registerGlobalReceiver(pruebano1.modid.network.CasinoMusicStatePayload.ID, (payload, context) ->
                context.client().execute(() -> pruebano1.modid.client.CasinoMusicClient.onState(payload))
        );
        pruebano1.modid.block.DjControllerBlock.clientScreenOpener = pos ->
                MinecraftClient.getInstance().setScreen(new pruebano1.modid.client.DjControllerScreen(pos));
        ClientTickEvents.END_CLIENT_TICK.register(pruebano1.modid.client.CasinoMusicClient::tick);
        ClientTickEvents.END_CLIENT_TICK.register(client -> AstralitaSpikeChargeManager.tickClient(client.isPaused()));
        ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> ActiveBossTracker.onClientLoad(entity));
        ClientEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            ActiveBossTracker.onClientUnload(entity);
            pruebano1.modid.client.ArmandoElOrdenClient.onEntityUnload(entity.getId());
        });

        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (!pruebano1.modid.client.PerformancePresetManager.isPresetActive()
                    && !pruebano1.modid.client.PerformancePresetManager.isPromptDismissed()) {
                perfSuggestionCountdown = 50;
            }
            client.execute(() -> client.getTextureManager().destroyTexture(
                    Identifier.of(Prueba_no1.MOD_ID, "textures/gui/title/menu_background.png")
            ));
        });

        net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("rendimiento")
                        .executes(ctx -> {
                            pendingPerfScreenOpenTicks = 2;
                            return 1;
                        })
                        .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("aplicar")
                                .executes(ctx -> {
                                    MinecraftClient mc = MinecraftClient.getInstance();
                                    mc.execute(() -> {
                                        pruebano1.modid.client.PerformancePresetManager.applyRecommendedPreset(mc);
                                        if (mc.player != null) {
                                            mc.player.sendMessage(
                                                    net.minecraft.text.Text.literal("⚡ Configuración óptima aplicada (/rendimiento restaurar para volver).")
                                                            .formatted(net.minecraft.util.Formatting.GREEN),
                                                    false
                                            );
                                        }
                                    });
                                    return 1;
                                }))
                        .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("restaurar")
                                .executes(ctx -> {
                                    MinecraftClient mc = MinecraftClient.getInstance();
                                    mc.execute(() -> {
                                        pruebano1.modid.client.PerformancePresetManager.restorePreviousOrDefault(mc);
                                        if (mc.player != null) {
                                            mc.player.sendMessage(
                                                    net.minecraft.text.Text.literal("↩ Configuración gráfica restaurada a tus valores previos.")
                                                            .formatted(net.minecraft.util.Formatting.YELLOW),
                                                    false
                                            );
                                        }
                                    });
                                    return 1;
                                }))
                )
        );

        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            perfSuggestionCountdown = -1;
            pendingPerfScreenOpenTicks = -1;
            pruebano1.modid.world.LobbyTowerManager.clearClientBounds();
            pruebano1.modid.world.DrafteaCasinoManager.clearClientBounds();
            AntiForceFieldRenderer.clear();
            pruebano1.modid.client.encyclopedia.ClientDungeonProgression.reset();
            ClientStoryProgression.reset();
            StoryDialogueCameraController.clear();
            PibbleDialogueOverlay.reset();
            DownedStateManager.clearClientCache();
            pruebano1.modid.client.ElectrificationClientState.reset();
            pruebano1.modid.client.CreeperShieldClientState.reset();
            AstralitaSpikeChargeManager.clearClientCache();
            pruebano1.modid.item.DungeonBowItem.clearClientCaches();
            CasinoPrankManager.clearClientState();
            DownedHudOverlay.reset();
            client.execute(() -> {
                pruebano1.modid.client.CasinoMusicClient.reset();
                AntiLonTerryCinematicController.reset(client);
                CharlieKirkCinematicController.reset(client);
                CisternaCinematicController.reset(client);
                AmloCinematicController.reset(client);
                restorePlayerViewAfterCinematic(client);
                CisternaClientState.clear();
                SprayPaintHudOverlay.clear();
                pruebano1.modid.client.TearGasClientState.clear();
                pruebano1.modid.client.BossAttackVfxRenderer.clear();
                AntiGlitchHudOverlay.clear();
                AntiGlitchWaveClient.reset(client);
                AntiColossalAttackRenderer.reset();
                CharlieEpsteinPopupOverlay.reset();
                PlayerDeathKoOverlay.reset();
                DayCounterOverlay.reset();
                ClientDailyMissionState.reset();
                DailyMissionHudOverlay.reset();
                MobHealthHudOverlay.reset();
                pruebano1.modid.client.ArmandoElOrdenClient.reset();
                pruebano1.modid.client.NocheRedsClient.reset();
                pruebano1.modid.client.DesarmandoClient.reset();
                pruebano1.modid.client.PocketTotemClientCache.clear();
                pruebano1.modid.client.AntiLonTerryBossBarRenderer.clear();
                pruebano1.modid.client.EmotecraftVfxClient.clearClientCaches();
                pruebano1.modid.client.PlayerPoseAnimator.clearClientCaches();
                ActiveBossTracker.clearClient();
                stopAllBossAudio(client);
            });
        });

        net.fabricmc.fabric.api.event.player.AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
            if (world.isClient() && (DownedStateManager.isDowned(player)
                    || pruebano1.modid.client.ElectrificationClientState.isLocalPlayerElectrified()
                    || pruebano1.modid.world.DrafteaCasinoProtection.shouldCancelBlockAttack(world, player, pos))) {
                return net.minecraft.util.ActionResult.FAIL;
            }
            return net.minecraft.util.ActionResult.PASS;
        });

        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClient() && (DownedStateManager.isDowned(player)
                    || DownedHudOverlay.isTargetingOrRevivingClient(MinecraftClient.getInstance())
                    || pruebano1.modid.client.ElectrificationClientState.isLocalPlayerElectrified())) {
                return net.minecraft.util.ActionResult.FAIL;
            }
            if (world.isClient() && player.getStackInHand(hand).isOf(ModItem.LUPA)) {
                MinecraftClient mc = MinecraftClient.getInstance();
                if (mc.interactionManager != null) {
                    return mc.interactionManager.interactItem(player, hand);
                }
            }
            if (world.isClient() && pruebano1.modid.world.DrafteaCasinoProtection.shouldCancelBlockUse(world, player, hand, hitResult)) {
                return net.minecraft.util.ActionResult.FAIL;
            }
            return net.minecraft.util.ActionResult.PASS;
        });

        net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() && (DownedStateManager.isDowned(player)
                    || DownedHudOverlay.isTargetingOrRevivingClient(MinecraftClient.getInstance())
                    || pruebano1.modid.client.ElectrificationClientState.isLocalPlayerElectrified())) {
                return net.minecraft.util.ActionResult.FAIL;
            }
            if (world.isClient() && PibbleDialogueOverlay.isDialogueBoxActive() && isStoryOrCompanionNpcEntity(entity)) {
                return net.minecraft.util.ActionResult.FAIL;
            }
            if (world.isClient() && player.getStackInHand(hand).isOf(ModItem.LUPA)) {
                MinecraftClient mc = MinecraftClient.getInstance();
                if (mc.interactionManager != null) {
                    return mc.interactionManager.interactItem(player, hand);
                }
            }
            return net.minecraft.util.ActionResult.PASS;
        });

        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            float tickDelta = tickCounter.getTickDelta(false);
            DownedHudOverlay.render(drawContext, tickDelta);
            PrankHudOverlay.render(drawContext, tickDelta);
            SprayPaintHudOverlay.render(drawContext, tickDelta);
            pruebano1.modid.client.TearGasHudOverlay.render(drawContext, tickDelta);
            AntiGlitchHudOverlay.render(drawContext, tickDelta);
            pruebano1.modid.client.ElectrifiedHudOverlay.render(drawContext, tickDelta);
            AntiColossalAttackRenderer.renderHud(drawContext, tickDelta);
            AntiForceFieldRenderer.renderHud(drawContext, tickDelta);
            DayCounterOverlay.renderHud(drawContext, tickDelta);
            DailyMissionHudOverlay.render(drawContext, tickDelta);
            MobHealthHudOverlay.render(drawContext, tickDelta);
            F3CompassHudOverlay.render(drawContext, tickDelta);
            pruebano1.modid.client.LupaHudOverlay.render(drawContext, tickDelta);
            MinecraftClient hudMc = MinecraftClient.getInstance();
            if (hudMc.player != null
                    && !hudMc.options.hudHidden
                    && (hudMc.interactionManager == null || !hudMc.interactionManager.hasStatusBars())) {
                pruebano1.modid.client.ArmorOverflowHudRenderer.renderAstralitaSpikeBarCreative(drawContext, hudMc.player);
            }
            if (PlayerDeathKoOverlay.isActive()) {
                PlayerDeathKoOverlay.render(drawContext, tickDelta);
            }
            if (CharlieEpsteinPopupOverlay.isActive()) {
                CharlieEpsteinPopupOverlay.render(drawContext, tickDelta);
            }
            if (activeTiktokCinematicTick > 0
                    || activeDeathCageCinematic
                    || activeJoseTorresCinematicTick > 0
                    || activeCharlieKirkCinematicTick > 0
                    || activeCisternaCinematic
                    || activeAmloCinematic
                    || activeAntiLonTerryCinematic) {
                int w = drawContext.getScaledWindowWidth();
                int h = drawContext.getScaledWindowHeight();
                int barHeight = Math.max(16, h / 10);
                // Barras negras cinematográficas arriba y abajo
                drawContext.fill(0, 0, w, barHeight, 0xDD000000);
                drawContext.fill(0, h - barHeight, w, h, 0xDD000000);

                // Destellos rítmicos en pantalla
                if (activeTiktokCinematicTick == 70 || (activeTiktokCinematicTick > 70 && activeTiktokCinematicTick % 9 == 0)) {
                    drawContext.fill(0, 0, w, h, 0x35FFFFFF);
                }
            }
            int antiFlashColor = AntiLonTerryCinematicController.getFlashColor(tickDelta);
            if (antiFlashColor != 0) {
                int w = drawContext.getScaledWindowWidth();
                int h = drawContext.getScaledWindowHeight();
                drawContext.fill(0, 0, w, h, antiFlashColor);
            }
            if (PibbleDialogueOverlay.isActive()) {
                PibbleDialogueOverlay.render(drawContext, tickDelta);
            }
            float charlieBlackoutAlpha = CharlieKirkCinematicController.getBlackoutAlpha(tickDelta);
            if (charlieBlackoutAlpha > 0.001F) {
                int w = drawContext.getScaledWindowWidth();
                int h = drawContext.getScaledWindowHeight();
                int alpha = MathHelper.clamp((int) (charlieBlackoutAlpha * 255.0F), 0, 255);
                drawContext.fill(0, 0, w, h, alpha << 24);
            }
            float cisternaBlackoutAlpha = CisternaCinematicController.getBlackoutAlpha(tickDelta);
            if (cisternaBlackoutAlpha > 0.001F) {
                int w = drawContext.getScaledWindowWidth();
                int h = drawContext.getScaledWindowHeight();
                int alpha = MathHelper.clamp((int) (cisternaBlackoutAlpha * 255.0F), 0, 255);
                drawContext.fill(0, 0, w, h, alpha << 24);
            }
        });

        // Eventos de pantalla e inventario
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof DeathScreen) {
                ScreenEvents.afterRender(screen).register((scr, drawContext, mouseX, mouseY, tickDelta) -> {
                    if (PlayerDeathKoOverlay.isActive()) {
                        PlayerDeathKoOverlay.render(drawContext, tickDelta);
                    }
                });
            } else if (screen instanceof net.minecraft.client.gui.screen.ingame.InventoryScreen
                    || screen instanceof net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen) {
                ScreenEvents.afterRender(screen).register((scr, drawContext, mouseX, mouseY, tickDelta) ->
                        DayCounterOverlay.renderInventoryWidget(scr, drawContext, mouseX, mouseY, tickDelta));
                ScreenMouseEvents.allowMouseClick(screen).register((scr, mouseX, mouseY, button) ->
                        !DayCounterOverlay.onInventoryMouseClick(scr, mouseX, mouseY, button));
                ScreenMouseEvents.allowMouseRelease(screen).register((scr, mouseX, mouseY, button) ->
                        !DayCounterOverlay.onInventoryMouseRelease(scr, mouseX, mouseY, button));
                ScreenMouseEvents.allowMouseScroll(screen).register((scr, mouseX, mouseY, horizontalAmount, verticalAmount) ->
                        !DayCounterOverlay.onInventoryMouseScroll(scr, mouseX, mouseY, verticalAmount));
                ScreenEvents.remove(screen).register(scr -> DayCounterOverlay.onInventoryClosed());
            }
        });

        // Control periódico de audio, efectos y cinemáticas de jefes
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            PlayerDeathKoOverlay.tick();
            CharlieEpsteinPopupOverlay.tick();
            PibbleDialogueOverlay.tick();
            CasinoPrankManager.tickClient();
            DownedHudOverlay.tickClient(client);
            pruebano1.modid.client.ElectrificationClientState.tick(client);
            SprayPaintHudOverlay.tick(client);
            pruebano1.modid.client.TearGasClientState.tick(client);
            pruebano1.modid.client.BossAttackVfxRenderer.tick(client);
            DailyMissionHudOverlay.tick();
            activeTiktokCinematicTick = 0;
            activeJoseTorresCinematicTick = 0;
            activeCharlieKirkCinematicTick = 0;
            activeDeathCageCinematic = false;
            activeCisternaCinematic = false;
            activeAmloCinematic = false;
            activeAntiLonTerryCinematic = false;

            if (client.world == null || client.player == null || !client.player.isAlive()) {
                AntiLonTerryCinematicController.reset(client);
                CharlieKirkCinematicController.reset(client);
                CisternaCinematicController.reset(client);
                AmloCinematicController.reset(client);
                CharlieEpsteinPopupOverlay.reset();
                restorePlayerViewAfterCinematic(client);
                stopAllBossAudio(client);
                return;
            }

            if (encyclopediaKey != null) {
                while (encyclopediaKey.wasPressed()) {
                    if (client.currentScreen == null) {
                        client.setScreen(new EncyclopediaScreen());
                    }
                }
            }
            if (dailyMissionsKey != null) {
                while (dailyMissionsKey.wasPressed()) {
                    if (client.currentScreen == null) {
                        client.setScreen(new pruebano1.modid.client.encyclopedia.DailyMissionScreen(null));
                    }
                }
            }
            if (storyObjectivesKey != null) {
                while (storyObjectivesKey.wasPressed()) {
                    if (client.currentScreen == null) {
                        client.setScreen(new StoryObjectiveScreen());
                    }
                }
            }

            if (pendingPerfScreenOpenTicks > 0) {
                pendingPerfScreenOpenTicks--;
                if (pendingPerfScreenOpenTicks == 0) {
                    pendingPerfScreenOpenTicks = -1;
                    if (client.currentScreen == null) {
                        client.setScreen(new pruebano1.modid.client.PerformancePresetScreen(null));
                    }
                }
            } else if (perfSuggestionCountdown > 0 && !client.isPaused()) {
                perfSuggestionCountdown--;
                if (perfSuggestionCountdown == 0) {
                    if (client.currentScreen == null
                            && !PibbleDialogueOverlay.isActive()
                            && activeTiktokCinematicTick == 0
                            && !activeDeathCageCinematic
                            && activeJoseTorresCinematicTick == 0
                            && activeCharlieKirkCinematicTick == 0
                            && !activeCisternaCinematic
                            && !activeAmloCinematic
                            && !activeAntiLonTerryCinematic) {
                        perfSuggestionCountdown = -1;
                        client.setScreen(new pruebano1.modid.client.PerformancePresetScreen(null));
                    } else {
                        perfSuggestionCountdown = 20;
                    }
                }
            }

            if (!client.isPaused() && client.world.getTime() % (pruebano1.modid.client.PerformancePresetManager.isPresetActive() ? 8L : 4L) == 0L) {
                spawnAstralitaSwordAura(client);
            }

            AntiLonTerryEntity antiLonTerry = ActiveBossTracker.findFirstClient(
                    client.world,
                    AntiLonTerryEntity.class,
                    client.player,
                    220.0D,
                    AntiLonTerryEntity::isAlive
            );
            if (antiLonTerry != null) {
                int phase = antiLonTerry.getPhase();
                if (antiLonTerry.getId() != lastAntiLonTerryId) {
                    lastAntiLonTerryId = antiLonTerry.getId();
                    lastAntiLonTerryPhase = phase;
                    antiBossFullTrackFinished = false;
                } else if (phase > lastAntiLonTerryPhase) {
                    lastAntiLonTerryPhase = phase;
                    AntiGlitchHudOverlay.trigger(32, antiLonTerry.age + phase * 97);
                }
                if (phase >= 2 && !antiLonTerry.isDungeonSuspended()) {
                    AntiGlitchHudOverlay.setProximityGlow(phase >= 3 ? 0.36F : 0.22F);
                }
            } else {
                lastAntiLonTerryId = -1;
                lastAntiLonTerryPhase = 1;
            }

            AntiLonTerryCinematicController.update(client, antiLonTerry);
            int desiredAntiTrack = antiLonTerry != null
                    ? antiLonTerry.getDesiredMusicTrack()
                    : (AntiLonTerryCinematicController.isPostDeathFinaleActive()
                    ? AntiLonTerryEntity.MUSIC_DEFEAT
                    : AntiLonTerryEntity.MUSIC_NONE);
            if (desiredAntiTrack == AntiLonTerryEntity.MUSIC_NONE && AntiForceFieldRenderer.isCloneWaveActiveNearby(client)) {
                desiredAntiTrack = AntiLonTerryEntity.MUSIC_CLONES;
            }
            if (desiredAntiTrack == AntiLonTerryEntity.MUSIC_INTRO) {
                antiBossFullTrackFinished = false;
            }
            if (desiredAntiTrack != AntiLonTerryEntity.MUSIC_NONE) {
                stopJoseJefriAndPiDidiAudio(client);
                stopCisternaAudio(client);
                if (activeCharlieKirkMusic != null) {
                    client.getSoundManager().stop(activeCharlieKirkMusic);
                    activeCharlieKirkMusic = null;
                }
                boolean needNewAntiTrack = activeAntiLonTerryMusic == null
                        || activeAntiLonTerryMusic.isDone()
                        || activeAntiLonTerryMusic.getTrackType() != desiredAntiTrack
                        || (activeAntiLonTerryMusic.getTicksPlayed() >= 8 && !client.getSoundManager().isPlaying(activeAntiLonTerryMusic));
                if (needNewAntiTrack) {
                    if (desiredAntiTrack == AntiLonTerryEntity.MUSIC_BOSS
                            && activeAntiLonTerryMusic != null
                            && activeAntiLonTerryMusic.getTrackType() == AntiLonTerryEntity.MUSIC_BOSS
                            && !activeAntiLonTerryMusic.isLoopTrack()
                            && (activeAntiLonTerryMusic.isDone()
                            || (activeAntiLonTerryMusic.hasStartedPlaying()
                                && !client.getSoundManager().isPlaying(activeAntiLonTerryMusic)
                                && activeAntiLonTerryMusic.getTicksPlayed() >= 200)
                            || activeAntiLonTerryMusic.getTicksPlayed() >= 4790)) {
                        antiBossFullTrackFinished = true;
                    }
                    if (activeAntiLonTerryMusic != null) {
                        activeAntiLonTerryMusic.requestStop();
                        client.getSoundManager().stop(activeAntiLonTerryMusic);
                    }
                    boolean useLoop = desiredAntiTrack == AntiLonTerryEntity.MUSIC_BOSS && antiBossFullTrackFinished;
                    activeAntiLonTerryMusic = new AntiLonTerryBossMusicInstance(desiredAntiTrack, useLoop);
                    client.getSoundManager().play(activeAntiLonTerryMusic);
                }
            } else {
                if (antiLonTerry == null) {
                    antiBossFullTrackFinished = false;
                }
                if (activeAntiLonTerryMusic != null) {
                    activeAntiLonTerryMusic.requestStop();
                    client.getSoundManager().stop(activeAntiLonTerryMusic);
                    activeAntiLonTerryMusic = null;
                    antiBossFullTrackFinished = false;
                }
            }

            if (AntiLonTerryCinematicController.isCameraOverrideActive()) {
                CharlieKirkCinematicController.reset(client);
                CisternaCinematicController.reset(client);
                AmloCinematicController.reset(client);
                enforceCinematicView(client);
                activeAntiLonTerryCinematic = true;
                client.player.setVelocity(Vec3d.ZERO);
                if (client.options != null) {
                    client.options.forwardKey.setPressed(false);
                    client.options.backKey.setPressed(false);
                    client.options.leftKey.setPressed(false);
                    client.options.rightKey.setPressed(false);
                    client.options.jumpKey.setPressed(false);
                    client.options.sprintKey.setPressed(false);
                }
                return;
            }
            if (antiLonTerry != null && desiredAntiTrack != AntiLonTerryEntity.MUSIC_NONE) {
                restorePlayerViewAfterCinematic(client);
                return;
            }

            DamaDelAbismoEntity dama = ActiveBossTracker.findFirstClient(
                    client.world,
                    DamaDelAbismoEntity.class,
                    client.player,
                    260.0D,
                    DamaDelAbismoEntity::isAlive
            );
            if (dama != null && dama.isInSpawnCinematic()) {
                stopCisternaAudio(client);
                CharlieKirkCinematicController.reset(client);
                enforceCinematicView(client);
                activeCisternaCinematic = true;
                CisternaCinematicController.update(client, dama);
                client.player.setVelocity(Vec3d.ZERO);
                if (client.options != null) {
                    client.options.forwardKey.setPressed(false);
                    client.options.backKey.setPressed(false);
                    client.options.leftKey.setPressed(false);
                    client.options.rightKey.setPressed(false);
                    client.options.jumpKey.setPressed(false);
                    client.options.sprintKey.setPressed(false);
                }
                if (dama.getSpawnCinematicTicks() >= DamaDelAbismoEntity.FADE_FROM_BLACK_TICK) {
                    focusCameraOnEntity(client, dama, 1.55D);
                }
                return;
            } else {
                CisternaCinematicController.reset(client);
            }

            LivingEntity cisternaMusicBoss = null;
            if (dama != null
                    && dama.shouldPlayBossMusic()
                    && dama.squaredDistanceTo(client.player) <= 100.0D * 100.0D) {
                cisternaMusicBoss = dama;
            } else {
                cisternaMusicBoss = ActiveBossTracker.findFirstClient(
                        client.world,
                        NinaFubolitaEntity.class,
                        client.player,
                        64.0D,
                        boss -> boss.isAlive() && boss.shouldPlayBossMusic()
                );
            }

            if (cisternaMusicBoss != null) {
                stopJoseJefriAndPiDidiAudio(client);
                if (activeCharlieKirkMusic != null) {
                    client.getSoundManager().stop(activeCharlieKirkMusic);
                    activeCharlieKirkMusic = null;
                }
                boolean needCisternaTrack = activeCisternaMusic == null
                        || activeCisternaMusic.isDone()
                        || !activeCisternaMusic.isForBoss(cisternaMusicBoss)
                        || (activeCisternaMusic.getTicksPlayed() >= 8 && !client.getSoundManager().isPlaying(activeCisternaMusic));
                if (needCisternaTrack) {
                    stopCisternaAudio(client);
                    activeCisternaMusic = new CisternaBossMusicInstance(cisternaMusicBoss);
                    client.getSoundManager().play(activeCisternaMusic);
                }
                restorePlayerViewAfterCinematic(client);
                return;
            } else {
                stopCisternaAudio(client);
            }

            CharlieKirkEntity charlie = ActiveBossTracker.findFirstClient(
                    client.world,
                    CharlieKirkEntity.class,
                    client.player,
                    280.0D,
                    CharlieKirkEntity::isAlive
            );

            if (charlie != null) {
                stopJoseJefriAndPiDidiAudio(client);
                if (charlie.getId() != lastCharlieMusicEntityId) {
                    lastCharlieMusicEntityId = charlie.getId();
                    charlieIntroFinished = false;
                    if (activeCharlieKirkMusic != null) {
                        client.getSoundManager().stop(activeCharlieKirkMusic);
                        activeCharlieKirkMusic = null;
                    }
                }

                if (charlie.shouldPlayBossMusic()) {
                    boolean musicStoppedOrDone = activeCharlieKirkMusic == null
                            || activeCharlieKirkMusic.isDone()
                            || (activeCharlieKirkMusic.getTicksPlayed() >= 5 && !client.getSoundManager().isPlaying(activeCharlieKirkMusic));
                    if (musicStoppedOrDone) {
                        if (activeCharlieKirkMusic != null
                                && !activeCharlieKirkMusic.isLoopTrack()
                                && (activeCharlieKirkMusic.isDone() || activeCharlieKirkMusic.hasStartedPlaying() || activeCharlieKirkMusic.getTicksPlayed() >= 4490)) {
                            charlieIntroFinished = true;
                        }
                        if (activeCharlieKirkMusic != null) {
                            client.getSoundManager().stop(activeCharlieKirkMusic);
                        }
                        activeCharlieKirkMusic = new CharlieKirkBossMusicInstance(charlie, charlieIntroFinished);
                        client.getSoundManager().play(activeCharlieKirkMusic);
                    }
                } else if (activeCharlieKirkMusic != null) {
                    client.getSoundManager().stop(activeCharlieKirkMusic);
                    activeCharlieKirkMusic = null;
                    charlieIntroFinished = false;
                }

                if (charlie.isInSpawnCinematic()) {
                    enforceCinematicView(client);
                    activeCharlieKirkCinematicTick = charlie.getSpawnCinematicTicks();
                    CharlieKirkCinematicController.update(client, charlie);
                    client.player.setVelocity(Vec3d.ZERO);
                    if (client.options != null) {
                        client.options.forwardKey.setPressed(false);
                        client.options.backKey.setPressed(false);
                        client.options.leftKey.setPressed(false);
                        client.options.rightKey.setPressed(false);
                        client.options.jumpKey.setPressed(false);
                        client.options.sprintKey.setPressed(false);
                    }
                    if (activeCharlieKirkCinematicTick >= CharlieKirkEntity.TELEPORT_PLAYERS_TICK) {
                        focusCameraOnEntity(client, charlie, 1.35D);
                    }
                } else if (charlie.isDyingCinematic()) {
                    CharlieKirkCinematicController.reset(client);
                    enforceCinematicView(client);
                    activeCharlieKirkCinematicTick = 1;
                    focusCameraOnEntity(client, charlie, 1.35D);
                } else {
                    CharlieKirkCinematicController.reset(client);
                    restorePlayerViewAfterCinematic(client);
                }
                return;
            } else {
                CharlieKirkCinematicController.reset(client);
                lastCharlieMusicEntityId = -1;
                charlieIntroFinished = false;
                if (activeCharlieKirkMusic != null) {
                    client.getSoundManager().stop(activeCharlieKirkMusic);
                    activeCharlieKirkMusic = null;
                }
            }

            AmloEntity amlo = ActiveBossTracker.findFirstClient(
                    client.world,
                    AmloEntity.class,
                    client.player,
                    128.0D,
                    AmloEntity::isAlive
            );
            if (amlo != null) {
                if (amlo.getId() != lastAmloEntityId) {
                    lastAmloEntityId = amlo.getId();
                    lastAmloVoiceSeq = amlo.isInSpawnCinematic() ? 0 : amlo.getVoiceSeq();
                }
                int curVoiceSeq = amlo.getVoiceSeq();
                if (curVoiceSeq != lastAmloVoiceSeq) {
                    lastAmloVoiceSeq = curVoiceSeq;
                    int voiceType = amlo.getVoiceType();
                    if (voiceType == AmloEntity.VOICE_CACAHUATES || voiceType == AmloEntity.VOICE_MASACRES) {
                        if (activeAmloVoice != null) {
                            client.getSoundManager().stop(activeAmloVoice);
                        }
                        net.minecraft.sound.SoundEvent voiceEvent = (voiceType == AmloEntity.VOICE_CACAHUATES)
                                ? ModSounds.AMLO_AY_MIS_CACAHUATES
                                : ModSounds.AMLO_AHI_ESTAN_LAS_MASACRES;
                        activeAmloVoice = new AmloVoiceSoundInstance(amlo, voiceEvent);
                        client.getSoundManager().play(activeAmloVoice);
                    }
                }

                if (amlo.isInSpawnCinematic() || amlo.isInEscapeCinematic()) {
                    enforceCinematicView(client);
                    activeAmloCinematic = true;
                    AmloCinematicController.update(client, amlo);
                    client.player.setVelocity(Vec3d.ZERO);
                    if (client.options != null) {
                        client.options.forwardKey.setPressed(false);
                        client.options.backKey.setPressed(false);
                        client.options.leftKey.setPressed(false);
                        client.options.rightKey.setPressed(false);
                        client.options.jumpKey.setPressed(false);
                        client.options.sprintKey.setPressed(false);
                    }
                    return;
                } else {
                    AmloCinematicController.reset(client);
                }
            } else {
                AmloCinematicController.reset(client);
                lastAmloEntityId = -1;
                lastAmloVoiceSeq = 0;
                if (activeAmloVoice != null) {
                    client.getSoundManager().stop(activeAmloVoice);
                    activeAmloVoice = null;
                }
            }

            JoseTorresEntity jose = ActiveBossTracker.findFirstClient(
                    client.world,
                    JoseTorresEntity.class,
                    client.player,
                    96.0D,
                    JoseTorresEntity::isAlive
            );

            if (jose != null) {
                stopJefriAndPiDidiAudio(client);

                if (jose.getId() != lastJoseEntityId) {
                    lastJoseEntityId = jose.getId();
                    lastJoseVoiceSeq = jose.getSpecialVoiceSeq();
                } else if (jose.getSpecialVoiceSeq() != lastJoseVoiceSeq) {
                    lastJoseVoiceSeq = jose.getSpecialVoiceSeq();
                    int specialType = jose.getActiveSpecialType();
                    if (specialType == JoseTorresEntity.SPECIAL_ZOMBIES
                            || specialType == JoseTorresEntity.SPECIAL_DIALECTO
                            || specialType == JoseTorresEntity.SPECIAL_GIANT_ICE_BALL) {
                        if (activeJoseTorresVoice != null) {
                            client.getSoundManager().stop(activeJoseTorresVoice);
                        }
                        net.minecraft.sound.SoundEvent voiceEvent = switch (specialType) {
                            case JoseTorresEntity.SPECIAL_ZOMBIES -> ModSounds.JOSE_TORRES_ZOMBIES;
                            case JoseTorresEntity.SPECIAL_DIALECTO -> ModSounds.JOSE_TORRES_DIALECTO;
                            default -> ModSounds.JOSE_TORRES_BOLA_HIELO;
                        };
                        activeJoseTorresVoice = new JoseTorresVoiceSoundInstance(jose, voiceEvent);
                        client.getSoundManager().play(activeJoseTorresVoice);
                    }
                }

                // Fase 1
                if (jose.shouldPlayPhase1Music()) {
                    if (activeJoseTorresMusic == null
                            || activeJoseTorresMusic.isPhase2Track()
                            || activeJoseTorresMusic.isDone()
                            || !client.getSoundManager().isPlaying(activeJoseTorresMusic)) {
                        if (activeJoseTorresMusic != null) {
                            client.getSoundManager().stop(activeJoseTorresMusic);
                        }
                        activeJoseTorresMusic = new JoseTorresBossMusicInstance(jose, false);
                        client.getSoundManager().play(activeJoseTorresMusic);
                    }
                } else if (jose.shouldPlayPhase2Music()) {
                    if (activeJoseTorresMusic == null
                            || !activeJoseTorresMusic.isPhase2Track()
                            || activeJoseTorresMusic.isDone()
                            || !client.getSoundManager().isPlaying(activeJoseTorresMusic)) {
                        if (activeJoseTorresMusic != null) {
                            client.getSoundManager().stop(activeJoseTorresMusic);
                        }
                        activeJoseTorresMusic = new JoseTorresBossMusicInstance(jose, true);
                        client.getSoundManager().play(activeJoseTorresMusic);
                    }
                } else if (activeJoseTorresMusic != null) {
                    client.getSoundManager().stop(activeJoseTorresMusic);
                    activeJoseTorresMusic = null;
                }

                if (jose.isInSpawnCinematic()) {
                    enforceCinematicView(client);
                    activeJoseTorresCinematicTick = jose.getSpawnCinematicTicks();
                    focusCameraOnEntity(client, jose, 1.35D);
                } else if (jose.isDyingCinematic()) {
                    enforceCinematicView(client);
                    activeJoseTorresCinematicTick = 1;
                    focusCameraOnEntity(client, jose, 1.35D);
                } else {
                    restorePlayerViewAfterCinematic(client);
                }
                return;
            } else {
                lastJoseEntityId = -1;
                if (activeJoseTorresVoice != null) {
                    client.getSoundManager().stop(activeJoseTorresVoice);
                    activeJoseTorresVoice = null;
                }
                if (activeJoseTorresMusic != null) {
                    client.getSoundManager().stop(activeJoseTorresMusic);
                    activeJoseTorresMusic = null;
                }
            }

            JefriPensteinEntity jefri = ActiveBossTracker.findFirstClient(
                    client.world,
                    JefriPensteinEntity.class,
                    client.player,
                    96.0D,
                    JefriPensteinEntity::isAlive
            );

            if (jefri != null) {
                if (activeBossMusic != null) {
                    client.getSoundManager().stop(activeBossMusic);
                    activeBossMusic = null;
                }

                if (jefri.shouldPlayBossMusic()) {
                    if (activeJefriMusic == null || activeJefriMusic.isDone() || !client.getSoundManager().isPlaying(activeJefriMusic)) {
                        activeJefriMusic = new JefriBossMusicInstance(jefri);
                        client.getSoundManager().play(activeJefriMusic);
                    }
                } else if (activeJefriMusic != null) {
                    client.getSoundManager().stop(activeJefriMusic);
                    activeJefriMusic = null;
                }

                if (jefri.isInSpawnCinematic()) {
                    enforceCinematicView(client);
                    int t = jefri.getSpawnCinematicTicks();
                    activeTiktokCinematicTick = t;
                    applyTiktokCinematicCamera(client, jefri, t);
                } else if (jefri.isDyingCinematic()) {
                    enforceCinematicView(client);
                    activeDeathCageCinematic = true;
                    focusCameraOnBoss(client, jefri);
                } else {
                    restorePlayerViewAfterCinematic(client);
                }
                return;
            } else if (activeJefriMusic != null) {
                client.getSoundManager().stop(activeJefriMusic);
                activeJefriMusic = null;
            }

            restorePlayerViewAfterCinematic(client);

            if (activeBossMusic != null && !activeBossMusic.isDone() && client.getSoundManager().isPlaying(activeBossMusic)) {
                return;
            }

            PiDidiEntity piDidi = ActiveBossTracker.findFirstClient(
                    client.world,
                    PiDidiEntity.class,
                    client.player,
                    40.0D,
                    boss -> boss.isAlive() && boss.isInCombat()
            );

            if (piDidi != null) {
                activeBossMusic = new PiDidiBossMusicInstance(piDidi);
                client.getSoundManager().play(activeBossMusic);
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(DayCounterOverlay::tick);
        ClientTickEvents.END_CLIENT_TICK.register(MobHealthHudOverlay::tick);
        ClientTickEvents.END_CLIENT_TICK.register(AntiGlitchWaveClient::tick);
        ClientTickEvents.END_CLIENT_TICK.register(AntiGlitchHudOverlay::tick);
        ClientTickEvents.END_CLIENT_TICK.register(AntiColossalAttackRenderer::tickClient);
        ClientTickEvents.END_CLIENT_TICK.register(pruebano1.modid.client.CreeperShieldClientState::tickClient);
        ClientTickEvents.END_CLIENT_TICK.register(pruebano1.modid.client.VfxBudgetManager::tickClient);
        EmotecraftVfxClient.init();
        ClientTickEvents.END_CLIENT_TICK.register(EmotecraftVfxClient::tick);
        ClientTickEvents.END_CLIENT_TICK.register(pruebano1.modid.client.ModIconAnimator::tick);
    }

    private static void stopJefriAndPiDidiAudio(MinecraftClient client) {
        if (activeJefriMusic != null) {
            client.getSoundManager().stop(activeJefriMusic);
            activeJefriMusic = null;
        }
        if (activeBossMusic != null) {
            client.getSoundManager().stop(activeBossMusic);
            activeBossMusic = null;
        }
    }

    private static void stopJoseJefriAndPiDidiAudio(MinecraftClient client) {
        lastJoseEntityId = -1;
        if (activeJoseTorresVoice != null) {
            client.getSoundManager().stop(activeJoseTorresVoice);
            activeJoseTorresVoice = null;
        }
        if (activeJoseTorresMusic != null) {
            client.getSoundManager().stop(activeJoseTorresMusic);
            activeJoseTorresMusic = null;
        }
        stopJefriAndPiDidiAudio(client);
    }

    private static void stopCisternaAudio(MinecraftClient client) {
        if (activeCisternaMusic != null) {
            activeCisternaMusic.requestStop();
            if (client.getSoundManager() != null) {
                client.getSoundManager().stop(activeCisternaMusic);
            }
            activeCisternaMusic = null;
        }
    }

    private static void stopAllBossAudio(MinecraftClient client) {
        if (client.getSoundManager() == null) {
            activeBossMusic = null;
            activeJefriMusic = null;
            activeJoseTorresMusic = null;
            activeJoseTorresVoice = null;
            activeAmloVoice = null;
            activeCharlieKirkMusic = null;
            activeAntiLonTerryMusic = null;
            activeCisternaMusic = null;
            lastCharlieMusicEntityId = -1;
            charlieIntroFinished = false;
            lastJoseEntityId = -1;
            lastAmloEntityId = -1;
            lastAmloVoiceSeq = 0;
            return;
        }
        stopJoseJefriAndPiDidiAudio(client);
        stopCisternaAudio(client);
        lastCharlieMusicEntityId = -1;
        charlieIntroFinished = false;
        lastAmloEntityId = -1;
        lastAmloVoiceSeq = 0;
        lastAntiLonTerryId = -1;
        lastAntiLonTerryPhase = 1;
        if (activeAmloVoice != null) {
            client.getSoundManager().stop(activeAmloVoice);
            activeAmloVoice = null;
        }
        if (activeCharlieKirkMusic != null) {
            client.getSoundManager().stop(activeCharlieKirkMusic);
            activeCharlieKirkMusic = null;
        }
        if (activeAntiLonTerryMusic != null) {
            activeAntiLonTerryMusic.requestStop();
            client.getSoundManager().stop(activeAntiLonTerryMusic);
            activeAntiLonTerryMusic = null;
        }
    }

    private static void applyTiktokCinematicCamera(MinecraftClient client, JefriPensteinEntity jefri, int tick) {
        if (client.player == null) {
            return;
        }
        Vec3d eyePos = client.player.getEyePos();
        Vec3d targetPos = jefri.getPos().add(0.0D, 1.4D, 0.0D);
        Vec3d diff = targetPos.subtract(eyePos);
        double horizDist = Math.sqrt(diff.x * diff.x + diff.z * diff.z);

        float targetYaw = (float) (MathHelper.atan2(diff.z, diff.x) * (180.0D / Math.PI)) - 90.0F;
        float targetPitch = (float) (-(MathHelper.atan2(diff.y, horizDist) * (180.0D / Math.PI)));

        // Ritmo de la canción (~130 BPM -> golpe fuerte cada 9 ticks)
        float beatKickPitch = 0.0F;
        float beatKickYaw = 0.0F;
        if (tick == 70) {
            // Golpe de impacto al aterrizar y cruzar los brazos
            beatKickPitch = 7.5F;
        } else if (tick > 70) {
            int beatPhase = tick % 9;
            if (beatPhase == 0) {
                beatKickPitch = -4.5F;
                beatKickYaw = ((tick / 9) % 2 == 0) ? 5.5F : -5.5F;
            } else if (beatPhase == 1) {
                beatKickPitch = 2.5F;
            }
        } else if (tick % 9 == 0) {
            // Pulsos rítmicos mientras desciende del cielo
            beatKickPitch = -2.8F;
            beatKickYaw = ((tick / 9) % 2 == 0) ? 3.2F : -3.2F;
        }

        float newYaw = MathHelper.lerpAngleDegrees(0.35F, client.player.getYaw(), targetYaw) + beatKickYaw;
        float newPitch = MathHelper.clamp(MathHelper.lerp(0.35F, client.player.getPitch(), targetPitch) + beatKickPitch, -89.0F, 89.0F);

        client.player.setYaw(newYaw);
        client.player.setPitch(newPitch);
    }

    private static void focusCameraOnBoss(MinecraftClient client, JefriPensteinEntity jefri) {
        focusCameraOnEntity(client, jefri, 1.0D);
    }

    private static void focusCameraOnEntity(MinecraftClient client, net.minecraft.entity.Entity target, double heightOffset) {
        if (client.player == null) {
            return;
        }
        Vec3d eyePos = client.player.getEyePos();
        Vec3d targetPos = target.getPos().add(0.0D, heightOffset, 0.0D);
        Vec3d diff = targetPos.subtract(eyePos);
        double horizDist = Math.sqrt(diff.x * diff.x + diff.z * diff.z);

        float targetYaw = (float) (MathHelper.atan2(diff.z, diff.x) * (180.0D / Math.PI)) - 90.0F;
        float targetPitch = (float) (-(MathHelper.atan2(diff.y, horizDist) * (180.0D / Math.PI)));

        float newYaw = MathHelper.lerpAngleDegrees(0.35F, client.player.getYaw(), targetYaw);
        float newPitch = MathHelper.clamp(MathHelper.lerp(0.35F, client.player.getPitch(), targetPitch), -89.0F, 89.0F);

        client.player.setYaw(newYaw);
        client.player.setPitch(newPitch);
    }

    private static void enforceCinematicView(MinecraftClient client) {
        if (client.options == null) {
            return;
        }
        if (!wasInJefriCinematic) {
            wasInJefriCinematic = true;
            savedHudHidden = client.options.hudHidden;
            savedPerspective = client.options.getPerspective();
        }
        client.options.hudHidden = true;
        if (client.options.getPerspective() != Perspective.FIRST_PERSON) {
            client.options.setPerspective(Perspective.FIRST_PERSON);
        }
    }

    private static void restorePlayerViewAfterCinematic(MinecraftClient client) {
        if (wasInJefriCinematic && client.options != null) {
            wasInJefriCinematic = false;
            client.options.hudHidden = savedHudHidden;
            client.options.setPerspective(savedPerspective);
        }
    }

    private static void spawnAstralitaSwordAura(MinecraftClient client) {
        if (client.world == null || client.player == null) {
            return;
        }
        double time = client.world.getTime() * 0.28D;
        for (PlayerEntity player : client.world.getPlayers()) {
            if (player.isSpectator() || player.squaredDistanceTo(client.player) > 24.0D * 24.0D) {
                continue;
            }
            float yawRad = player.getBodyYaw() * MathHelper.RADIANS_PER_DEGREE;
            double fwdX = -MathHelper.sin(yawRad);
            double fwdZ = MathHelper.cos(yawRad);
            double rightX = -MathHelper.cos(yawRad);
            double rightZ = -MathHelper.sin(yawRad);
            double ang = time + (player.getId() * 1.3D);

            boolean mainHeld = player.getMainHandStack().isOf(ModItem.ASTRALITA_CROMICA_SWORD)
                    || player.getMainHandStack().isOf(ModItem.ASTRALITA_ANTI_BOW);
            boolean offHeld = !mainHeld && (player.getOffHandStack().isOf(ModItem.ASTRALITA_CROMICA_SWORD)
                    || player.getOffHandStack().isOf(ModItem.ASTRALITA_ANTI_BOW));
            if (mainHeld || offHeld) {
                double sideSign = mainHeld
                        ? (player.getMainArm() == Arm.RIGHT ? 1.0D : -1.0D)
                        : (player.getMainArm() == Arm.RIGHT ? -1.0D : 1.0D);
                double forwardDist = (player == client.player && client.options.getPerspective().isFirstPerson()) ? 0.68D : 0.48D;
                double px = player.getX() + fwdX * forwardDist + rightX * (sideSign * 0.44D) + Math.cos(ang) * 0.08D;
                double py = player.getY() + (player.isSwimming() ? 0.55D : 1.05D) + Math.sin(ang * 1.4D) * 0.14D;
                double pz = player.getZ() + fwdZ * forwardDist + rightZ * (sideSign * 0.44D) + Math.sin(ang) * 0.08D;

                client.world.addParticle(
                        ModParticles.ASTRALITA_STAR,
                        px, py, pz,
                        Math.cos(ang) * 0.008D,
                        0.018D,
                        Math.sin(ang) * 0.008D
                );
            }

            boolean hasHead = player.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItem.ASTRALITA_CROMICA_HELMET);
            boolean hasBodyArmor = player.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItem.ASTRALITA_CROMICA_CHESTPLATE)
                    || player.getEquippedStack(EquipmentSlot.LEGS).isOf(ModItem.ASTRALITA_CROMICA_LEGGINGS)
                    || player.getEquippedStack(EquipmentSlot.FEET).isOf(ModItem.ASTRALITA_CROMICA_BOOTS);
            boolean isFirstPersonSelf = (player == client.player && client.options.getPerspective().isFirstPerson());
            if (!isFirstPersonSelf && (hasHead || hasBodyArmor) && ((client.world.getTime() + player.getId()) % 3L == 0L)) {
                double px;
                double py;
                double pz;
                if (hasHead && (!hasBodyArmor || client.world.getTime() % 6L < 3L)) {
                    px = player.getX() - fwdX * 0.22D + Math.cos(ang) * 0.24D;
                    py = player.getY() + (player.isSwimming() ? 0.55D : player.getStandingEyeHeight() + 0.28D) + Math.sin(ang * 1.3D) * 0.08D;
                    pz = player.getZ() - fwdZ * 0.22D + Math.sin(ang) * 0.24D;
                } else {
                    double tBand = 0.65D + (0.5D + 0.5D * Math.sin(ang * 0.7D)) * 0.70D;
                    px = player.getX() + Math.cos(ang * 1.1D) * 0.34D;
                    py = player.getY() + (player.isSwimming() ? 0.35D : tBand);
                    pz = player.getZ() + Math.sin(ang * 1.1D) * 0.34D;
                }
                client.world.addParticle(
                        ModParticles.ASTRALITA_STAR,
                        px, py, pz,
                        Math.cos(ang) * 0.004D,
                        0.011D,
                        Math.sin(ang) * 0.004D
                );
            }
        }
    }

    private static boolean isStoryOrCompanionNpcEntity(@Nullable net.minecraft.entity.Entity entity) {
        return entity instanceof pruebano1.modid.entity.PibbleEntity
                || entity instanceof pruebano1.modid.entity.ValiiUwuEntity
                || entity instanceof pruebano1.modid.entity.CharlieKirkAllyEntity
                || entity instanceof pruebano1.modid.entity.AmloAllyEntity
                || entity instanceof pruebano1.modid.entity.RoqueEntity
                || entity instanceof pruebano1.modid.entity.TonyFase3Entity
                || entity instanceof pruebano1.modid.entity.ChurrumaisEntity
                || entity instanceof pruebano1.modid.entity.ZioxEntity
                || entity instanceof pruebano1.modid.entity.ChapitoEntity
                || entity instanceof pruebano1.modid.entity.WhiteHousePrisonerEntity;
    }
}
