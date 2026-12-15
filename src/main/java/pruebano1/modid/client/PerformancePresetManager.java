package pruebano1.modid.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.particle.ParticlesMode;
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
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Gestor de perfil recomendado de rendimiento (Sodium + opciones base de Minecraft)
 * aplicable y reversible en un solo clic.
 */
public final class PerformancePresetManager {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "prueba_no1_perf_preset.json";
    private static final Object LOCK = new Object();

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
     * Aplica en 1 clic la configuración recomendada de video y Sodium (si está instalado),
     * guardando un respaldo exacto de los valores previos del jugador.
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

            // Opciones base: mantiene iluminación suave (AO) intacta para conservar calidad visual
            opts.getViewDistance().setValue(MathHelper.clamp(Math.min(opts.getViewDistance().getValue(), 8), 2, 32));
            opts.getSimulationDistance().setValue(MathHelper.clamp(Math.min(opts.getSimulationDistance().getValue(), 6), 5, 32));
            opts.getGraphicsMode().setValue(GraphicsMode.FAST);
            opts.getCloudRenderMode().setValue(CloudRenderMode.FAST);
            opts.getParticles().setValue(ParticlesMode.DECREASED);
            opts.getEntityShadows().setValue(false);
            opts.getEntityDistanceScaling().setValue(0.75D);
            opts.getBiomeBlendRadius().setValue(1);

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
     * Revierte en 1 clic a los valores guardados antes del preset o a los valores predeterminados.
     */
    public static boolean restorePreviousOrDefault(@Nullable MinecraftClient client) {
        if (client == null || client.options == null) {
            return false;
        }
        synchronized (LOCK) {
            PresetState s = getState();
            GameOptions opts = client.options;
            VanillaBackup backup = s.vanillaBackup;

            if (backup != null) {
                opts.getViewDistance().setValue(MathHelper.clamp(orDefault(backup.viewDistance, 12), 2, 32));
                opts.getSimulationDistance().setValue(MathHelper.clamp(orDefault(backup.simulationDistance, 12), 5, 32));
                opts.getGraphicsMode().setValue(parseEnum(GraphicsMode.class, backup.graphicsMode, GraphicsMode.FANCY));
                opts.getCloudRenderMode().setValue(parseEnum(CloudRenderMode.class, backup.cloudRenderMode, CloudRenderMode.FANCY));
                opts.getParticles().setValue(parseEnum(ParticlesMode.class, backup.particles, ParticlesMode.ALL));
                opts.getEntityShadows().setValue(orDefault(backup.entityShadows, true));
                opts.getEntityDistanceScaling().setValue(MathHelper.clamp(orDefault(backup.entityDistanceScaling, 1.0D), 0.5D, 5.0D));
                opts.getBiomeBlendRadius().setValue(MathHelper.clamp(orDefault(backup.biomeBlendRadius, 2), 0, 7));
            } else {
                opts.getViewDistance().setValue(12);
                opts.getSimulationDistance().setValue(12);
                opts.getGraphicsMode().setValue(GraphicsMode.FANCY);
                opts.getCloudRenderMode().setValue(CloudRenderMode.FANCY);
                opts.getParticles().setValue(ParticlesMode.ALL);
                opts.getEntityShadows().setValue(true);
                opts.getEntityDistanceScaling().setValue(1.0D);
                opts.getBiomeBlendRadius().setValue(2);
            }

            Object sodiumOpts = resolveSodiumOptions();
            if (sodiumOpts != null) {
                if (s.sodiumBackup != null && !s.sodiumBackup.isEmpty()) {
                    for (Map.Entry<String, String> entry : s.sodiumBackup.entrySet()) {
                        String key = entry.getKey();
                        int dot = key.indexOf('.');
                        if (dot <= 0 || dot >= key.length() - 1) {
                            continue;
                        }
                        String catName = key.substring(0, dot);
                        String fieldName = key.substring(dot + 1);
                        Object category = getFieldValue(sodiumOpts, catName);
                        if (category != null) {
                            setFieldFromString(category, fieldName, entry.getValue());
                        }
                    }
                } else {
                    Object quality = getFieldValue(sodiumOpts, "quality");
                    if (quality != null) {
                        setFieldFromString(quality, "leavesQuality", "DEFAULT");
                        setFieldFromString(quality, "weatherQuality", "DEFAULT");
                        setFieldFromString(quality, "enableVignette", "true");
                    }
                }
                persistSodiumOptions(sodiumOpts);
            }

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

    private static <T extends Enum<T>> T parseEnum(Class<T> enumClass, @Nullable String name, T fallback) {
        if (name == null || name.isBlank()) {
            return fallback;
        }
        String norm = name.trim().toUpperCase(Locale.ROOT);
        try {
            return Enum.valueOf(enumClass, norm);
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }

    private static int orDefault(@Nullable Integer value, int fallback) {
        return value != null ? value : fallback;
    }

    private static boolean orDefault(@Nullable Boolean value, boolean fallback) {
        return value != null ? value : fallback;
    }

    private static double orDefault(@Nullable Double value, double fallback) {
        return value != null ? value : fallback;
    }
}
