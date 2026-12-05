package pruebano1.modid;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Configuración externa del mod (config/prueba_no1.json).
 */
public final class ModConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "prueba_no1.json";

    private static ModConfig instance = new ModConfig();

    // Ballenas del End
    public float endWhaleSpawnChance = 0.01F;
    public int endWhaleMaxCount = 2;
    public long endWhaleCooldownTicks = 4800L;
    public float endWhalePackChance = 0.6F;

    // Zona Anti / Anti Lon Terry
    public int zonaAntiRestDurationSeconds = 480;
    public float antiPhase3DamageMultiplier = 0.58F;
    public float antiPhase3SoftCap = 13.0F;
    public float antiPhase3HardCap = 19.0F;
    public float antiPhase3SquadDrPerPlayer = 0.14F;
    public int antiPhase3MultiHitCooldownTicks = 5;
    public int antiGrabCoopArrowBonusTaps = 3;

    // Mobs de dungeon en el Overworld y Noche Reds
    public boolean dungeonWorldSpawnsEnabled = true;
    public int dungeonWorldMaxMobs = 14;
    public int dungeonWorldSpawnIntervalTicks = 120;
    public float dungeonWorldNocheRedsCapMultiplier = 1.65F;
    public float dungeonWorldRareDropChance = 0.14F;

    // HUD de vida y protección de mobs
    public boolean mobHealthHudEnabled = true;

    public ModConfig() {
    }

    public static ModConfig get() {
        return instance;
    }

    public static Path getConfigPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
    }

    public static void load() {
        Path path = getConfigPath();
        ModConfig loaded = null;
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                loaded = GSON.fromJson(reader, ModConfig.class);
            } catch (Exception e) {
                Prueba_no1.LOGGER.warn("No se pudo leer {}, usando valores por defecto: {}", path, e.getMessage());
            }
        }
        if (loaded == null) {
            loaded = new ModConfig();
        }
        loaded.sanitize();
        instance = loaded;
        save();
    }

    public static void save() {
        Path path = getConfigPath();
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(instance, writer);
            }
        } catch (IOException e) {
            Prueba_no1.LOGGER.warn("No se pudo guardar {}: {}", path, e.getMessage());
        }
    }

    public void sanitize() {
        this.endWhaleSpawnChance = clampFloat(this.endWhaleSpawnChance, 0.0001F, 1.0F, 0.01F);
        this.endWhaleMaxCount = clampInt(this.endWhaleMaxCount, 1, 16, 2);
        this.endWhaleCooldownTicks = clampLong(this.endWhaleCooldownTicks, 200L, 72000L, 4800L);
        this.endWhalePackChance = clampFloat(this.endWhalePackChance, 0.0F, 1.0F, 0.6F);

        this.zonaAntiRestDurationSeconds = clampInt(this.zonaAntiRestDurationSeconds, 15, 1800, 480);
        this.antiPhase3DamageMultiplier = clampFloat(this.antiPhase3DamageMultiplier, 0.05F, 2.0F, 0.58F);
        this.antiPhase3SoftCap = clampFloat(this.antiPhase3SoftCap, 2.0F, 200.0F, 13.0F);
        this.antiPhase3HardCap = clampFloat(this.antiPhase3HardCap, this.antiPhase3SoftCap, 400.0F, 19.0F);
        this.antiPhase3SquadDrPerPlayer = clampFloat(this.antiPhase3SquadDrPerPlayer, 0.0F, 0.35F, 0.14F);
        this.antiPhase3MultiHitCooldownTicks = clampInt(this.antiPhase3MultiHitCooldownTicks, 0, 40, 5);
        this.antiGrabCoopArrowBonusTaps = clampInt(this.antiGrabCoopArrowBonusTaps, 1, 12, 3);

        this.dungeonWorldMaxMobs = clampInt(this.dungeonWorldMaxMobs, 0, 64, 14);
        this.dungeonWorldSpawnIntervalTicks = clampInt(this.dungeonWorldSpawnIntervalTicks, 20, 2400, 120);
        this.dungeonWorldNocheRedsCapMultiplier = clampFloat(this.dungeonWorldNocheRedsCapMultiplier, 1.0F, 4.0F, 1.65F);
        this.dungeonWorldRareDropChance = clampFloat(this.dungeonWorldRareDropChance, 0.0F, 1.0F, 0.14F);
    }

    private static float clampFloat(float value, float min, float max, float fallback) {
        if (Float.isNaN(value) || Float.isInfinite(value)) {
            return fallback;
        }
        return Math.max(min, Math.min(max, value));
    }

    private static int clampInt(int value, int min, int max, int fallback) {
        if (value < min || value > max) {
            return Math.max(min, Math.min(max, fallback));
        }
        return value;
    }

    private static long clampLong(long value, long min, long max, long fallback) {
        if (value < min || value > max) {
            return Math.max(min, Math.min(max, fallback));
        }
        return value;
    }
}
