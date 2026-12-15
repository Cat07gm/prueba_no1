package pruebano1.modid.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.particle.ParticlesMode;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Gestor de perfiles gráficos adaptado al modpack "Lon Terry - Modo Historia":
 * - Perfil Ultra Bajos Recursos ("Más FPS"): optimiza al máximo opciones base + Sodium + Sodium Extra
 *   + EntityCulling + MoreCulling + BetterBlockEntities y desactiva Natural Motion Blur / Iris.
 * - Perfil Original del Modpack: restablece exactamente la configuración establecida por el modpack.
 */
public final class PerformancePresetManager {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "prueba_no1_perf_preset.json";
    private static final Object LOCK = new Object();

    // Valores originales establecidos en el modpack Lon Terry - Modo Historia
    private static final int PACK_VIEW_DISTANCE = 10;
    private static final int PACK_SIMULATION_DISTANCE = 5;
    private static final GraphicsMode PACK_GRAPHICS_MODE = GraphicsMode.FANCY;
    private static final CloudRenderMode PACK_CLOUD_MODE = CloudRenderMode.FAST;
    private static final ParticlesMode PACK_PARTICLES = ParticlesMode.ALL;
    private static final boolean PACK_ENTITY_SHADOWS = false;
    private static final double PACK_ENTITY_DISTANCE = 1.0D;
    private static final int PACK_BIOME_BLEND = 1;
    private static final int PACK_MENU_BLUR = 5;
    private static final boolean PACK_AO = true;

    // Valores Ultra FPS para equipos de muy bajos recursos
    private static final int ULTRA_VIEW_DISTANCE = 7;
    private static final int ULTRA_SIMULATION_DISTANCE = 5;
    private static final GraphicsMode ULTRA_GRAPHICS_MODE = GraphicsMode.FAST;
    private static final CloudRenderMode ULTRA_CLOUD_MODE = CloudRenderMode.OFF;
    private static final ParticlesMode ULTRA_PARTICLES = ParticlesMode.DECREASED;
    private static final boolean ULTRA_ENTITY_SHADOWS = false;
    private static final double ULTRA_ENTITY_DISTANCE = 0.65D;
    private static final int ULTRA_BIOME_BLEND = 0;
    private static final int ULTRA_MENU_BLUR = 0;
    private static final boolean ULTRA_AO = true;

    private static final String[] SODIUM_QUALITY_FIELDS = {
            "leavesQuality",
            "weatherQuality",
            "enableVignette"
    };

    private static final String[] SODIUM_PERFORMANCE_FIELDS = {
            "useEntityCulling",
            "useBlockFaceCulling",
            "useFogOcclusion",
            "animateOnlyVisibleTextures",
            "alwaysDeferChunkUpdates",
            "useNoErrorGLContext"
    };

    private static final String[] HEAVY_AMBIENT_PARTICLES = {
            "minecraft:cherry_leaves",
            "minecraft:pale_oak_leaves",
            "minecraft:tinted_leaves",
            "minecraft:spore_blossom_air",
            "minecraft:falling_spore_blossom",
            "minecraft:dripping_water",
            "minecraft:falling_water",
            "minecraft:dripping_lava",
            "minecraft:falling_lava",
            "minecraft:dripping_dripstone_water",
            "minecraft:falling_dripstone_water",
            "minecraft:dripping_dripstone_lava",
            "minecraft:falling_dripstone_lava",
            "minecraft:ash",
            "minecraft:white_ash",
            "minecraft:crimson_spore",
            "minecraft:warped_spore",
            "minecraft:underwater",
            "minecraft:mycelium",
            "minecraft:rain"
    };

    private static PresetState state;

    public static final class VanillaBackup {
        public Integer viewDistance;
        public Integer simulationDistance;
        public String graphicsMode;
        public String cloudRenderMode;
        public String particles;
        public Boolean entityShadows;
        public Double entityDistanceScaling;
        public Integer biomeBlendRadius;
        public Integer menuBackgroundBlurriness;
        public Boolean ao;
    }

    public static final class PresetState {
        public boolean presetActive = false;
        public boolean promptDismissed = false;
        @Nullable
        public VanillaBackup vanillaBackup = null;
        public Map<String, String> sodiumBackup = new LinkedHashMap<>();
    }

    private PerformancePresetManager() {
    }

    public static boolean isSodiumLoaded() {
        return FabricLoader.getInstance().isModLoaded("sodium");
    }

    public static boolean isPresetActive() {
        return getState().presetActive;
    }

    public static boolean isPromptDismissed() {
        return getState().promptDismissed;
    }

    public static void dismissPrompt() {
        synchronized (LOCK) {
            PresetState s = getState();
            s.promptDismissed = true;
            saveStateLocked();
        }
    }

    public static PresetState getState() {
        synchronized (LOCK) {
            if (state == null) {
                loadStateLocked();
            }
            return state;
        }
    }

    /** Devuelve un resumen legible de los mods de optimización/gráficos del modpack detectados. */
    public static String getDetectedOptimizationSummary() {
        FabricLoader loader = FabricLoader.getInstance();
        List<String> found = new ArrayList<>();
        if (loader.isModLoaded("sodium")) found.add("Sodium");
        if (loader.isModLoaded("sodium-extra")) found.add("Sodium Extra");
        if (loader.isModLoaded("entityculling")) found.add("EntityCulling");
        if (loader.isModLoaded("moreculling")) found.add("MoreCulling");
        if (loader.isModLoaded("naturalmotionblur")) found.add("MotionBlur");
        if (loader.isModLoaded("iris")) found.add("Iris");
        if (found.isEmpty()) {
            return "Opciones base de Minecraft (sin mods de video extra detectados)";
        }
        return "Detectado: " + String.join(", ", found);
    }

    private static Path getStatePath() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    private static void loadStateLocked() {
        Path path = getStatePath();
        PresetState loaded = null;
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                loaded = GSON.fromJson(reader, PresetState.class);
            } catch (Exception e) {
                Prueba_no1.LOGGER.warn("No se pudo leer {}: {}", path, e.getMessage());
            }
        }
        if (loaded == null) {
            loaded = new PresetState();
        }
        if (loaded.sodiumBackup == null) {
            loaded.sodiumBackup = new LinkedHashMap<>();
        }
        state = loaded;
    }

    private static void saveStateLocked() {
        Path path = getStatePath();
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(state, writer);
            }
        } catch (IOException e) {
            Prueba_no1.LOGGER.warn("No se pudo guardar {}: {}", path, e.getMessage());
        }
    }

    /**
     * Aplica el perfil Ultra FPS adaptado a los mods del modpack Lon Terry.
     */
    public static boolean applyRecommendedPreset(@Nullable MinecraftClient client) {
        if (client == null || client.options == null) {
            return false;
        }
        synchronized (LOCK) {
            PresetState s = getState();
            GameOptions opts = client.options;
            Object sodiumOpts = resolveSodiumOptions();

            if (!s.presetActive || s.vanillaBackup == null) {
                s.vanillaBackup = captureVanillaBackup(opts);
                if (sodiumOpts != null) {
                    s.sodiumBackup.clear();
                    captureSodiumFields(sodiumOpts, "quality", SODIUM_QUALITY_FIELDS, s.sodiumBackup);
                    captureSodiumFields(sodiumOpts, "performance", SODIUM_PERFORMANCE_FIELDS, s.sodiumBackup);
                }
            }

            // 1. Opciones base de Minecraft (reduce chunks a 7, nubes OFF, 65% entidades, sin blur de menú)
            opts.getViewDistance().setValue(MathHelper.clamp(Math.min(opts.getViewDistance().getValue(), ULTRA_VIEW_DISTANCE), 2, 32));
            opts.getSimulationDistance().setValue(MathHelper.clamp(Math.min(opts.getSimulationDistance().getValue(), ULTRA_SIMULATION_DISTANCE), 5, 32));
            opts.getGraphicsMode().setValue(ULTRA_GRAPHICS_MODE);
            opts.getCloudRenderMode().setValue(ULTRA_CLOUD_MODE);
            opts.getParticles().setValue(ULTRA_PARTICLES);
            opts.getEntityShadows().setValue(ULTRA_ENTITY_SHADOWS);
            opts.getEntityDistanceScaling().setValue(ULTRA_ENTITY_DISTANCE);
            opts.getBiomeBlendRadius().setValue(ULTRA_BIOME_BLEND);
            opts.getMenuBackgroundBlurriness().setValue(ULTRA_MENU_BLUR);
            opts.getAo().setValue(ULTRA_AO);

            // 2. Sodium
            if (sodiumOpts != null) {
                Object quality = getFieldValue(sodiumOpts, "quality");
                if (quality != null) {
                    setFieldFromString(quality, "leavesQuality", "FAST");
                    setFieldFromString(quality, "weatherQuality", "FAST");
                    setFieldFromString(quality, "enableVignette", "false");
                }
                Object performance = getFieldValue(sodiumOpts, "performance");
                if (performance != null) {
                    setFieldFromString(performance, "useEntityCulling", "true");
                    setFieldFromString(performance, "useBlockFaceCulling", "true");
                    setFieldFromString(performance, "useFogOcclusion", "true");
                    setFieldFromString(performance, "animateOnlyVisibleTextures", "true");
                    setFieldFromString(performance, "alwaysDeferChunkUpdates", "true");
                    setFieldFromString(performance, "useNoErrorGLContext", "true");
                }
                persistSodiumOptions(sodiumOpts);
            }

            // 3. Natural Motion Blur -> Apagado en vivo y en disco (ahorra GPU por frame)
            applyNaturalMotionBlur(false);

            // 4. Iris Shaders -> Asegura shaders apagados si el jugador los encendió por error
            disableIrisShadersIfActive();

            // 5. Sodium Extra -> Animaciones y partículas ambientales pesadas OFF, detalles ligeros
            applySodiumExtra(true);

            // 6. EntityCulling -> Culling más agresivo (64m, sleepDelay 5, display culling ON)
            applyEntityCulling(true);

            // 7. MoreCulling -> Hojas en modo DEPTH, rango de marcos reducido, culling de raíces/portales
            applyMoreCulling(true);

            // 8. BetterBlockEntities -> Apagar animaciones pesadas de cofres/shulkers/campanas/jarrones
            applyBetterBlockEntitiesConfig(true);

            opts.write();
            if (client.player != null) {
                opts.sendClientSettings();
            }
            if (client.worldRenderer != null) {
                client.worldRenderer.reload();
            }

            s.presetActive = true;
            s.promptDismissed = true;
            saveStateLocked();
            return true;
        }
    }

    /**
     * Restaura exactamente los valores establecidos originalmente por el modpack "Lon Terry - Modo Historia".
     */
    public static boolean restorePreviousOrDefault(@Nullable MinecraftClient client) {
        if (client == null || client.options == null) {
            return false;
        }
        synchronized (LOCK) {
            PresetState s = getState();
            GameOptions opts = client.options;

            // 1. Opciones base originales del modpack (render 10, sim 5, FANCY, clouds fast, particles all, blur 5)
            opts.getViewDistance().setValue(PACK_VIEW_DISTANCE);
            opts.getSimulationDistance().setValue(PACK_SIMULATION_DISTANCE);
            opts.getGraphicsMode().setValue(PACK_GRAPHICS_MODE);
            opts.getCloudRenderMode().setValue(PACK_CLOUD_MODE);
            opts.getParticles().setValue(PACK_PARTICLES);
            opts.getEntityShadows().setValue(PACK_ENTITY_SHADOWS);
            opts.getEntityDistanceScaling().setValue(PACK_ENTITY_DISTANCE);
            opts.getBiomeBlendRadius().setValue(PACK_BIOME_BLEND);
            opts.getMenuBackgroundBlurriness().setValue(PACK_MENU_BLUR);
            opts.getAo().setValue(PACK_AO);

            // 2. Sodium original del modpack (weather FAST, leaves DEFAULT, vignette false, perf true)
            Object sodiumOpts = resolveSodiumOptions();
            if (sodiumOpts != null) {
                Object quality = getFieldValue(sodiumOpts, "quality");
                if (quality != null) {
                    setFieldFromString(quality, "leavesQuality", "DEFAULT");
                    setFieldFromString(quality, "weatherQuality", "FAST");
                    setFieldFromString(quality, "enableVignette", "false");
                }
                Object performance = getFieldValue(sodiumOpts, "performance");
                if (performance != null) {
                    setFieldFromString(performance, "useEntityCulling", "true");
                    setFieldFromString(performance, "useBlockFaceCulling", "true");
                    setFieldFromString(performance, "useFogOcclusion", "true");
                    setFieldFromString(performance, "animateOnlyVisibleTextures", "true");
                    setFieldFromString(performance, "alwaysDeferChunkUpdates", "true");
                    setFieldFromString(performance, "useNoErrorGLContext", "true");
                }
                persistSodiumOptions(sodiumOpts);
            }

            // 3. Natural Motion Blur original del modpack (enabled = true)
            applyNaturalMotionBlur(true);

            // 4. Iris original del modpack (shaders desactivados)
            disableIrisShadersIfActive();

            // 5. Sodium Extra original del modpack
            applySodiumExtra(false);

            // 6. EntityCulling original del modpack (128m, sleepDelay 10, hitboxLimit 50)
            applyEntityCulling(false);

            // 7. MoreCulling original del modpack (GAP, LOD 16, mangrove/endGateway false)
            applyMoreCulling(false);

            // 8. BetterBlockEntities original del modpack (animaciones true, distancia carteles 16)
            applyBetterBlockEntitiesConfig(false);

            opts.write();
            if (client.player != null) {
                opts.sendClientSettings();
            }
            if (client.worldRenderer != null) {
                client.worldRenderer.reload();
            }

            s.presetActive = false;
            saveStateLocked();
            return true;
        }
    }

    private static void applyNaturalMotionBlur(boolean enablePackOriginal) {
        if (FabricLoader.getInstance().isModLoaded("naturalmotionblur")) {
            try {
                Class<?> mgrCls = Class.forName("net.natural.motionblur.config.ConfigManager");
                Object cfg = mgrCls.getMethod("getConfig").invoke(null);
                if (cfg != null) {
                    setFieldDirect(cfg, "enabled", enablePackOriginal);
                    if (enablePackOriginal) {
                        setFieldDirect(cfg, "renderF5", true);
                        setFieldDirect(cfg, "refreshRateScaling", true);
                        setFieldDirect(cfg, "depthBlur", true);
                        setFieldDirect(cfg, "motionBlurStrength", 1.0F);
                    }
                    mgrCls.getMethod("saveConfig").invoke(null);
                }
            } catch (Throwable ignored) {
            }
        }

        // Respaldo/sincronización directa en disco (config/naturalmotionblur.json)
        Path path = FabricLoader.getInstance().getConfigDir().resolve("naturalmotionblur.json");
        JsonObject obj = readJsonObject(path);
        if (obj != null) {
            obj.addProperty("enabled", enablePackOriginal);
            if (enablePackOriginal) {
                obj.addProperty("renderF5", true);
                obj.addProperty("refreshRateScaling", true);
                obj.addProperty("depthBlur", true);
                obj.addProperty("motionBlurStrength", 1.0);
            }
            writeJsonObject(path, obj);
        }
    }

    private static void disableIrisShadersIfActive() {
        if (FabricLoader.getInstance().isModLoaded("iris")) {
            try {
                Class<?> irisCls = Class.forName("net.irisshaders.iris.Iris");
                Object irisCfg = irisCls.getMethod("getIrisConfig").invoke(null);
                if (irisCfg != null) {
                    boolean active = Boolean.TRUE.equals(irisCfg.getClass().getMethod("areShadersEnabled").invoke(irisCfg));
                    if (active) {
                        irisCfg.getClass().getMethod("setShadersEnabled", boolean.class).invoke(irisCfg, false);
                        irisCfg.getClass().getMethod("save").invoke(irisCfg);
                        try {
                            irisCls.getMethod("reload").invoke(null);
                        } catch (Throwable ignored) {
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private static void applySodiumExtra(boolean ultra) {
        if (FabricLoader.getInstance().isModLoaded("sodium-extra")) {
            try {
                Class<?> cls = Class.forName("me.flashyreese.mods.sodiumextra.client.SodiumExtraClientMod");
                Object opts = cls.getMethod("options").invoke(null);
                if (opts != null) {
                    Object anim = getFieldValue(opts, "animationSettings");
                    if (anim != null) {
                        setFieldDirect(anim, "water", false);
                        setFieldDirect(anim, "lava", false);
                        setFieldDirect(anim, "fire", false);
                        setFieldDirect(anim, "portal", false);
                        setFieldDirect(anim, "blockAnimations", !ultra);
                        setFieldDirect(anim, "sculkSensor", !ultra);
                    }
                    Object part = getFieldValue(opts, "particleSettings");
                    if (part != null) {
                        setFieldDirect(part, "particles", true);
                        setFieldDirect(part, "rainSplash", !ultra);
                        setFieldDirect(part, "blockBreak", true);
                        setFieldDirect(part, "blockBreaking", !ultra);
                        Object otherMap = getFieldValue(part, "otherMap");
                        if (otherMap instanceof Map<?, ?> rawMap) {
                            @SuppressWarnings("unchecked")
                            Map<Object, Boolean> map = (Map<Object, Boolean>) rawMap;
                            for (String idStr : HEAVY_AMBIENT_PARTICLES) {
                                Identifier id = Identifier.tryParse(idStr);
                                if (id != null && map.containsKey(id)) {
                                    map.put(id, !ultra);
                                }
                            }
                        }
                    }
                    Object detail = getFieldValue(opts, "detailSettings");
                    if (detail != null) {
                        setFieldDirect(detail, "stars", !ultra);
                        setFieldDirect(detail, "skyColors", !ultra);
                        setFieldDirect(detail, "biomeColors", false);
                    }
                    Object render = getFieldValue(opts, "renderSettings");
                    if (render != null) {
                        setFieldDirect(render, "piston", !ultra);
                        setFieldDirect(render, "enchantingTableBook", !ultra);
                        setFieldDirect(render, "limitBeaconBeamHeight", ultra);
                    }
                    Object extra = getFieldValue(opts, "extraSettings");
                    if (extra != null) {
                        setFieldDirect(extra, "cloudDistance", ultra ? 64 : 100);
                    }
                    persistSodiumOptions(opts);
                }
            } catch (Throwable ignored) {
            }
        }

        // Respaldo/sincronización en config/sodium-extra-options.json
        Path path = FabricLoader.getInstance().getConfigDir().resolve("sodium-extra-options.json");
        JsonObject root = readJsonObject(path);
        if (root != null) {
            JsonObject anim = getOrCreateObj(root, "animation_settings");
            anim.addProperty("water", false);
            anim.addProperty("lava", false);
            anim.addProperty("fire", false);
            anim.addProperty("portal", false);
            anim.addProperty("block_animations", !ultra);
            anim.addProperty("sculk_sensor", !ultra);

            JsonObject part = getOrCreateObj(root, "particle_settings");
            part.addProperty("particles", true);
            part.addProperty("rain_splash", !ultra);
            part.addProperty("block_break", true);
            part.addProperty("block_breaking", !ultra);
            if (part.has("other") && part.get("other").isJsonObject()) {
                JsonObject other = part.getAsJsonObject("other");
                for (String idStr : HEAVY_AMBIENT_PARTICLES) {
                    other.addProperty(idStr, !ultra);
                }
            }

            JsonObject detail = getOrCreateObj(root, "detail_settings");
            detail.addProperty("stars", !ultra);
            detail.addProperty("sky_colors", !ultra);
            detail.addProperty("biome_colors", false);

            JsonObject render = getOrCreateObj(root, "render_settings");
            render.addProperty("piston", !ultra);
            render.addProperty("enchanting_table_book", !ultra);
            render.addProperty("limit_beacon_beam_height", ultra);

            JsonObject extra = getOrCreateObj(root, "extra_settings");
            extra.addProperty("cloud_distance", ultra ? 64 : 100);

            writeJsonObject(path, root);
        }
    }

    private static void applyEntityCulling(boolean ultra) {
        if (FabricLoader.getInstance().isModLoaded("entityculling")) {
            String[] clsNames = {
                    "dev.tr7zw.entityculling.EntityCullingModBase",
                    "dev.tr7zw.entityculling.EntityCullingMod"
            };
            for (String clsName : clsNames) {
                try {
                    Class<?> cls = Class.forName(clsName);
                    Object instance = getStaticFieldValue(cls, "instance");
                    if (instance == null) {
                        continue;
                    }
                    Object cfg = getFieldValue(instance, "config");
                    if (cfg != null) {
                        setFieldDirect(cfg, "tracingDistance", ultra ? 64 : 128);
                        setFieldDirect(cfg, "sleepDelay", ultra ? 5 : 10);
                        setFieldDirect(cfg, "hitboxLimit", ultra ? 35 : 50);
                        setFieldDirect(cfg, "forceDisplayCulling", ultra);
                        setFieldDirect(cfg, "tickCulling", true);
                        setFieldDirect(cfg, "skipEntityCulling", false);
                        setFieldDirect(cfg, "skipBlockEntityCulling", false);
                        setFieldDirect(cfg, "blockEntityFrustumCulling", true);
                        try {
                            instance.getClass().getMethod("writeConfig").invoke(instance);
                        } catch (Throwable ignored) {
                        }
                        break;
                    }
                } catch (Throwable ignored) {
                }
            }
        }

        // Sincronización en config/entityculling.json
        Path path = FabricLoader.getInstance().getConfigDir().resolve("entityculling.json");
        JsonObject root = readJsonObject(path);
        if (root != null) {
            root.addProperty("tracingDistance", ultra ? 64 : 128);
            root.addProperty("sleepDelay", ultra ? 5 : 10);
            root.addProperty("hitboxLimit", ultra ? 35 : 50);
            root.addProperty("forceDisplayCulling", ultra);
            root.addProperty("tickCulling", true);
            root.addProperty("skipEntityCulling", false);
            root.addProperty("skipBlockEntityCulling", false);
            root.addProperty("blockEntityFrustumCulling", true);
            writeJsonObject(path, root);
        }
    }

    private static void applyMoreCulling(boolean ultra) {
        if (FabricLoader.getInstance().isModLoaded("moreculling")) {
            try {
                Class<?> mcCls = Class.forName("ca.fxco.moreculling.MoreCulling");
                Object cfg = getStaticFieldValue(mcCls, "CONFIG");
                if (cfg != null) {
                    setFieldFromString(cfg, "leavesCullingMode", ultra ? "DEPTH" : "GAP");
                    setFieldDirect(cfg, "leavesCullingAmount", 2);
                    setFieldDirect(cfg, "itemFrameLODRange", ultra ? 10 : 16);
                    setFieldDirect(cfg, "includeMangroveRoots", ultra);
                    setFieldDirect(cfg, "endGatewayCulling", ultra);
                    try {
                        cfg.getClass().getMethod("save").invoke(cfg);
                    } catch (Throwable ignored) {
                    }
                }
            } catch (Throwable ignored) {
            }
        }

        // Sincronización segura de líneas en config/moreculling.toml
        Path path = FabricLoader.getInstance().getConfigDir().resolve("moreculling.toml");
        if (Files.exists(path)) {
            try {
                List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
                List<String> out = new ArrayList<>(lines.size());
                for (String line : lines) {
                    String trimmed = line.trim();
                    if (trimmed.startsWith("leavesCullingMode")) {
                        out.add("leavesCullingMode = \"" + (ultra ? "DEPTH" : "GAP") + "\"");
                    } else if (trimmed.startsWith("leavesCullingAmount")) {
                        out.add("leavesCullingAmount = 2");
                    } else if (trimmed.startsWith("itemFrameLODRange")) {
                        out.add("itemFrameLODRange = " + (ultra ? 10 : 16));
                    } else if (trimmed.startsWith("includeMangroveRoots")) {
                        out.add("includeMangroveRoots = " + ultra);
                    } else if (trimmed.startsWith("endGatewayCulling")) {
                        out.add("endGatewayCulling = " + ultra);
                    } else {
                        out.add(line);
                    }
                }
                Files.write(path, out, StandardCharsets.UTF_8);
            } catch (IOException ignored) {
            }
        }
    }

    private static void applyBetterBlockEntitiesConfig(boolean ultra) {
        Path legacyPath = FabricLoader.getInstance().getConfigDir().resolve("betterblockentities.json");
        JsonObject legacy = readJsonObject(legacyPath);
        if (legacy != null) {
            legacy.addProperty("master_optimize", true);
            legacy.addProperty("chest_animations", !ultra);
            legacy.addProperty("shulker_animations", !ultra);
            legacy.addProperty("bell_animations", !ultra);
            legacy.addProperty("pot_animations", !ultra);
            legacy.addProperty("sign_text_render_distance", ultra ? 8 : 16);
            writeJsonObject(legacyPath, legacy);
        }

        Path bbePath = FabricLoader.getInstance().getConfigDir().resolve("BBEConfig.json");
        JsonObject bbe = readJsonObject(bbePath);
        if (bbe != null && bbe.has("bbe.config.storage.main") && bbe.get("bbe.config.storage.main").isJsonArray()) {
            JsonArray arr = bbe.getAsJsonArray("bbe.config.storage.main");
            for (JsonElement elem : arr) {
                if (!elem.isJsonObject()) {
                    continue;
                }
                JsonObject item = elem.getAsJsonObject();
                if (!item.has("option")) {
                    continue;
                }
                String opt = item.get("option").getAsString();
                switch (opt) {
                    case "animation.chest", "animation.shulker", "animation.bell", "animation.decoratedpot" ->
                            item.addProperty("value", !ultra);
                    case "misc.sign_text_distance" ->
                            item.addProperty("value", ultra ? 8 : 16);
                    default -> {
                    }
                }
            }
            writeJsonObject(bbePath, bbe);
        }
    }

    @Nullable
    private static JsonObject readJsonObject(Path path) {
        if (!Files.exists(path)) {
            return null;
        }
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonElement parsed = JsonParser.parseReader(reader);
            return (parsed != null && parsed.isJsonObject()) ? parsed.getAsJsonObject() : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void writeJsonObject(Path path, JsonObject obj) {
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(obj, writer);
            }
        } catch (IOException ignored) {
        }
    }

    private static JsonObject getOrCreateObj(JsonObject parent, String key) {
        if (parent.has(key) && parent.get(key).isJsonObject()) {
            return parent.getAsJsonObject(key);
        }
        JsonObject child = new JsonObject();
        parent.add(key, child);
        return child;
    }

    private static VanillaBackup captureVanillaBackup(GameOptions opts) {
        VanillaBackup backup = new VanillaBackup();
        backup.viewDistance = opts.getViewDistance().getValue();
        backup.simulationDistance = opts.getSimulationDistance().getValue();
        backup.graphicsMode = opts.getGraphicsMode().getValue().name();
        backup.cloudRenderMode = opts.getCloudRenderMode().getValue().name();
        backup.particles = opts.getParticles().getValue().name();
        backup.entityShadows = opts.getEntityShadows().getValue();
        backup.entityDistanceScaling = opts.getEntityDistanceScaling().getValue();
        backup.biomeBlendRadius = opts.getBiomeBlendRadius().getValue();
        backup.menuBackgroundBlurriness = opts.getMenuBackgroundBlurriness().getValue();
        backup.ao = opts.getAo().getValue();
        return backup;
    }

    @Nullable
    private static Object resolveSodiumOptions() {
        if (!isSodiumLoaded()) {
            return null;
        }
        String[] candidates = {
                "net.caffeinemc.mods.sodium.client.SodiumClientMod",
                "me.jellysquid.mods.sodium.client.SodiumClientMod"
        };
        for (String clsName : candidates) {
            try {
                Class<?> cls = Class.forName(clsName);
                Method optionsMethod = cls.getMethod("options");
                Object result = optionsMethod.invoke(null);
                if (result != null) {
                    return result;
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static void captureSodiumFields(
            Object sodiumOpts,
            String categoryName,
            String[] fieldNames,
            Map<String, String> out
    ) {
        Object category = getFieldValue(sodiumOpts, categoryName);
        if (category == null) {
            return;
        }
        for (String fieldName : fieldNames) {
            Object val = getFieldValue(category, fieldName);
            if (val != null) {
                String serialized = (val instanceof Enum<?> e) ? e.name() : String.valueOf(val);
                out.put(categoryName + "." + fieldName, serialized);
            }
        }
    }

    @Nullable
    private static Object getStaticFieldValue(Class<?> cls, String fieldName) {
        try {
            Field f = findField(cls, fieldName);
            if (f == null) {
                return null;
            }
            f.setAccessible(true);
            return f.get(null);
        } catch (Throwable ignored) {
            return null;
        }
    }

    @Nullable
    private static Object getFieldValue(Object target, String fieldName) {
        try {
            Field f = findField(target.getClass(), fieldName);
            if (f == null) {
                return null;
            }
            f.setAccessible(true);
            return f.get(target);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void setFieldDirect(Object target, String fieldName, Object value) {
        if (target == null) {
            return;
        }
        try {
            Field f = findField(target.getClass(), fieldName);
            if (f == null) {
                return;
            }
            f.setAccessible(true);
            f.set(target, value);
        } catch (Throwable ignored) {
        }
    }

    private static void setFieldFromString(Object target, String fieldName, String rawValue) {
        if (target == null || rawValue == null) {
            return;
        }
        try {
            Field f = findField(target.getClass(), fieldName);
            if (f == null) {
                return;
            }
            f.setAccessible(true);
            Class<?> type = f.getType();
            if (type == boolean.class || type == Boolean.class) {
                f.set(target, Boolean.parseBoolean(rawValue));
            } else if (type == int.class || type == Integer.class) {
                f.set(target, Integer.parseInt(rawValue));
            } else if (type == double.class || type == Double.class) {
                f.set(target, Double.parseDouble(rawValue));
            } else if (type == float.class || type == Float.class) {
                f.set(target, Float.parseFloat(rawValue));
            } else if (type.isEnum()) {
                Object[] constants = type.getEnumConstants();
                if (constants != null) {
                    for (Object c : constants) {
                        if (c instanceof Enum<?> e && e.name().equalsIgnoreCase(rawValue.trim())) {
                            f.set(target, c);
                            return;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    @Nullable
    private static Field findField(Class<?> cls, String name) {
        Class<?> cur = cls;
        while (cur != null && cur != Object.class) {
            try {
                return cur.getDeclaredField(name);
            } catch (NoSuchFieldException ignored) {
                cur = cur.getSuperclass();
            }
        }
        return null;
    }

    private static void persistSodiumOptions(Object sodiumOpts) {
        try {
            Method writeChanges = sodiumOpts.getClass().getMethod("writeChanges");
            writeChanges.invoke(sodiumOpts);
            return;
        } catch (Throwable ignored) {
        }
        try {
            Method writeToDisk = sodiumOpts.getClass().getMethod("writeToDisk", sodiumOpts.getClass());
            writeToDisk.invoke(null, sodiumOpts);
        } catch (Throwable ignored) {
        }
    }
}
