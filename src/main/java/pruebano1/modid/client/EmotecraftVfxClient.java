package pruebano1.modid.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import pruebano1.modid.Prueba_no1;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Motor de efectos especiales 3D (anillos de aura, pilares de energía, texto flotante,
 * partículas y sonidos) sincronizado con las animaciones activas de Emotecraft.
 */
public final class EmotecraftVfxClient {

    private static final Pattern JSON_TEXT_PATTERN = Pattern.compile("\"(?:text|fallback)\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern SECTION_CODE_PATTERN = Pattern.compile("§[0-9a-fk-or]", Pattern.CASE_INSENSITIVE);

    private static final DustParticleEffect GOLD_DUST = new DustParticleEffect(0xFFD700, 1.25F);
    private static final DustParticleEffect CYAN_DUST = new DustParticleEffect(0x00F5FF, 1.25F);
    private static final DustParticleEffect WHITE_GOLD_DUST = new DustParticleEffect(0xFFF2A6, 1.15F);
    private static final DustParticleEffect ICE_CYAN_DUST = new DustParticleEffect(0x7CF7FF, 1.15F);
    private static final DustParticleEffect VIOLET_DUST = new DustParticleEffect(0xA855F7, 1.30F);
    private static final DustParticleEffect SKY_CYAN_DUST = new DustParticleEffect(0x38BDF8, 1.25F);
    private static final DustParticleEffect FIRE_GOLD_DUST = new DustParticleEffect(0xFFCC00, 1.35F);
    private static final DustParticleEffect FIRE_ORANGE_DUST = new DustParticleEffect(0xFF4500, 1.35F);
    private static final DustParticleEffect FLASH_YELLOW_DUST = new DustParticleEffect(0xFFE600, 1.20F);
    private static final DustParticleEffect FLASH_CRIMSON_DUST = new DustParticleEffect(0xFF2A2A, 1.20F);

    private static final RenderLayer LIGHTNING_LAYER = RenderLayer.getLightning();
    private static final Map<UUID, ActiveEmoteVfx> ACTIVE_EMOTES = new ConcurrentHashMap<>();
    private static volatile boolean hooked = false;
    private static long clientTickCounter = 0L;

    public static void clearClientCaches() {
        ACTIVE_EMOTES.clear();
    }

    public enum VfxProfile {
        SIX_SEVEN,
        MEWING,
        LEVITATION_AURA,
        EXPLOSIVE_POWER,
        SPEED_FLASH,
        PARTY_DANCE
    }

    private static final class ActiveEmoteVfx {
        final VfxProfile profile;
        final String emoteLabel;
        final long startedAtTick;
        final int durationTicks;
        final boolean infinite;
        boolean burstPlayed = false;
        long lastBeatTick = -100L;

        ActiveEmoteVfx(VfxProfile profile, String emoteLabel, long startedAtTick, int durationTicks, boolean infinite) {
            this.profile = profile;
            this.emoteLabel = emoteLabel;
            this.startedAtTick = startedAtTick;
            this.durationTicks = durationTicks;
            this.infinite = infinite;
        }
    }

    private EmotecraftVfxClient() {
    }

    /** Conecta de forma segura los eventos de Emotecraft por reflexión si el mod está presente. */
    public static void init() {
        if (hooked) {
            return;
        }
        try {
            Class<?> eventsClass = Class.forName("io.github.kosmx.emotes.api.events.client.ClientEmoteEvents");
            Class<?> playInterface = Class.forName("io.github.kosmx.emotes.api.events.client.ClientEmoteEvents$EmotePlayEvent");
            Class<?> stopInterface = Class.forName("io.github.kosmx.emotes.api.events.client.ClientEmoteEvents$EmoteStopEvent");
            Class<?> localStopInterface = Class.forName("io.github.kosmx.emotes.api.events.client.ClientEmoteEvents$LocalEmoteStopEvent");

            ClassLoader cl = eventsClass.getClassLoader();

            Object playListener = Proxy.newProxyInstance(cl, new Class<?>[]{playInterface}, (proxy, method, args) -> {
                if ("onEmotePlay".equals(method.getName()) && args != null && args.length >= 3) {
                    onReflectiveEmotePlay(args[0], args[2]);
                    return null;
                }
                return handleObjectMethod(proxy, method, args);
            });

            Object stopListener = Proxy.newProxyInstance(cl, new Class<?>[]{stopInterface}, (proxy, method, args) -> {
                if ("onEmoteStop".equals(method.getName()) && args != null && args.length >= 2) {
                    if (args[1] instanceof UUID playerUuid) {
                        ACTIVE_EMOTES.remove(playerUuid);
                    }
                    return null;
                }
                return handleObjectMethod(proxy, method, args);
            });

            Object localStopListener = Proxy.newProxyInstance(cl, new Class<?>[]{localStopInterface}, (proxy, method, args) -> {
                if ("onEmoteStop".equals(method.getName())) {
                    MinecraftClient client = MinecraftClient.getInstance();
                    if (client != null && client.player != null) {
                        ACTIVE_EMOTES.remove(client.player.getUuid());
                    }
                    return null;
                }
                return handleObjectMethod(proxy, method, args);
            });

            registerEvent(eventsClass, "EMOTE_PLAY", playListener);
            registerEvent(eventsClass, "EMOTE_STOP", stopListener);
            registerEvent(eventsClass, "LOCAL_EMOTE_STOP", localStopListener);

            hooked = true;
            Prueba_no1.LOGGER.info("EmotecraftVfxClient conectado correctamente a ClientEmoteEvents.");
        } catch (ClassNotFoundException e) {
            Prueba_no1.LOGGER.info("Emotecraft no detectado; EmotecraftVfxClient permanece inactivo.");
        } catch (Throwable t) {
            Prueba_no1.LOGGER.warn("No se pudo conectar EmotecraftVfxClient: {}", t.toString());
        }
    }

    private static Object handleObjectMethod(Object proxy, Method method, Object[] args) {
        return switch (method.getName()) {
            case "toString" -> "EmotecraftVfxListener";
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> args != null && args.length == 1 && proxy == args[0];
            default -> null;
        };
    }

    private static void registerEvent(Class<?> eventsClass, String fieldName, Object listener) throws Exception {
        Field field = eventsClass.getField(fieldName);
        Object eventObj = field.get(null);
        Method registerMethod = eventObj.getClass().getMethod("register", Object.class);
        registerMethod.invoke(eventObj, listener);
    }

    private static void onReflectiveEmotePlay(Object animObj, Object uuidObj) {
        if (animObj == null || !(uuidObj instanceof UUID playerUuid)) {
            return;
        }
        String label = extractEmoteSearchText(animObj);
        boolean infinite = readBooleanMethod(animObj, "isInfinite", false);
        int length = readIntMethod(animObj, "getLength", -1);
        if (length <= 0) {
            length = readIntField(animObj, "stopTick", 120);
        }
        if (length <= 0) {
            length = 120;
        }
        VfxProfile profile = resolveProfile(label);
        if (profile == null) {
            ACTIVE_EMOTES.remove(playerUuid);
            return;
        }
        ACTIVE_EMOTES.put(playerUuid, new ActiveEmoteVfx(profile, label, clientTickCounter, length, infinite));
    }

    private static String extractEmoteSearchText(Object animObj) {
        StringBuilder sb = new StringBuilder();
        try {
            Method getName = animObj.getClass().getMethod("getName");
            Object nameVal = getName.invoke(animObj);
            if (nameVal != null) {
                appendCleanText(sb, nameVal.toString());
            }
        } catch (Throwable ignored) {
        }
        try {
            Field extraField = animObj.getClass().getField("extraData");
            Object extraObj = extraField.get(animObj);
            if (extraObj instanceof Map<?, ?> map) {
                for (String key : new String[]{"name", "description"}) {
                    Object val = map.get(key);
                    if (val != null) {
                        appendCleanText(sb, val.toString());
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return sb.toString().toLowerCase(Locale.ROOT).trim();
    }

    private static void appendCleanText(StringBuilder sb, String raw) {
        if (raw == null || raw.isBlank()) {
            return;
        }
        String text = raw;
        Matcher m = JSON_TEXT_PATTERN.matcher(raw);
        if (m.find()) {
            text = m.group(1);
        } else if (text.startsWith("\"") && text.endsWith("\"") && text.length() >= 2) {
            text = text.substring(1, text.length() - 1);
        }
        text = SECTION_CODE_PATTERN.matcher(text).replaceAll("");
        if (!text.isBlank()) {
            if (!sb.isEmpty()) {
                sb.append(' ');
            }
            sb.append(text);
        }
    }

    private static boolean readBooleanMethod(Object target, String methodName, boolean fallback) {
        try {
            Object val = target.getClass().getMethod(methodName).invoke(target);
            return val instanceof Boolean b ? b : fallback;
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    private static int readIntMethod(Object target, String methodName, int fallback) {
        try {
            Object val = target.getClass().getMethod(methodName).invoke(target);
            return val instanceof Number n ? n.intValue() : fallback;
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    private static int readIntField(Object target, String fieldName, int fallback) {
        try {
            Object val = target.getClass().getField(fieldName).get(target);
            return val instanceof Number n ? n.intValue() : fallback;
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    private static VfxProfile resolveProfile(String label) {
        if (containsAny(label, "six seven", "six_seven", "sixseven", "67", "6-7")) {
            return VfxProfile.SIX_SEVEN;
        }
        if (containsAny(label, "mewing", "gigachad", "sigma", "metro man", "mog")) {
            return VfxProfile.MEWING;
        }
        if (containsAny(label, "comfortlevitate", "levitate", "gojo", "domain", "sukuna", "honored")) {
            return VfxProfile.LEVITATION_AURA;
        }
        if (containsAny(label, "explod", "superjump", "super_jump", "saiyan", "goku", "kamehameha", "bankai", "hakai", "aura", "jojo", "menacing", "mr beee", "mr beast", "mrbeast", "yamcha", "skeleton shield")) {
            return VfxProfile.EXPLOSIVE_POWER;
        }
        if (containsAny(label, "flash", "phasing", "naruto", "dexter", "helicopter")) {
            return VfxProfile.SPEED_FLASH;
        }
        if (containsAny(label, "rat dance", "california girls", "breakdance", "stock dance", "amogus", "among us", "club penguin", "orange justice", "floss", "dab", "twerk", "take the l", "t-pose", "tpose", "oiia")) {
            return VfxProfile.PARTY_DANCE;
        }
        return null;
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (String needle : needles) {
            if (haystack.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    /** Actualiza partículas, sonidos y limpieza de estado cada tick de cliente. */
    public static void tick(MinecraftClient client) {
        clientTickCounter++;
        if (client == null || client.world == null || client.player == null) {
            ACTIVE_EMOTES.clear();
            return;
        }
        if (ACTIVE_EMOTES.isEmpty()) {
            return;
        }

        ClientWorld world = client.world;
        Iterator<Map.Entry<UUID, ActiveEmoteVfx>> it = ACTIVE_EMOTES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, ActiveEmoteVfx> entry = it.next();
            UUID uuid = entry.getKey();
            ActiveEmoteVfx vfx = entry.getValue();
            long elapsed = clientTickCounter - vfx.startedAtTick;

            if (!vfx.infinite && elapsed > (long) vfx.durationTicks + 10L) {
                it.remove();
                continue;
            }
            PlayerEntity player = world.getPlayerByUuid(uuid);
            if (player == null || !player.isAlive()) {
                it.remove();
                continue;
            }
            if (player.squaredDistanceTo(client.player) > 64.0D * 64.0D) {
                continue;
            }

            boolean firstPersonSelf = (player == client.player && client.options.getPerspective().isFirstPerson());
            if (!vfx.burstPlayed) {
                vfx.burstPlayed = true;
                spawnActivationBurst(world, player, vfx, firstPersonSelf);
            }
            spawnContinuousParticles(world, player, vfx, elapsed, firstPersonSelf);
        }
    }

    private static void spawnActivationBurst(ClientWorld world, PlayerEntity player, ActiveEmoteVfx vfx, boolean firstPersonSelf) {
        double x = player.getX();
        double y = player.getY() + 1.0D;
        double z = player.getZ();

        switch (vfx.profile) {
            case SIX_SEVEN -> {
                playLocalSound(world, x, y, z, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.80F, 1.40F);
                emitBurstRing(world, player, ParticleTypes.TOTEM_OF_UNDYING, 18, firstPersonSelf ? 0.95D : 0.70D, 0.14D);
                emitBurstRing(world, player, ParticleTypes.ELECTRIC_SPARK, 16, firstPersonSelf ? 0.90D : 0.60D, 0.18D);
            }
            case MEWING -> {
                playLocalSound(world, x, y, z, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.85F, 1.15F);
                playLocalSound(world, x, y, z, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.55F, 1.35F);
                emitBurstRing(world, player, ParticleTypes.END_ROD, 18, firstPersonSelf ? 0.95D : 0.65D, 0.12D);
            }
            case LEVITATION_AURA -> {
                playLocalSound(world, x, y, z, SoundEvents.BLOCK_BEACON_ACTIVATE, 0.55F, 1.20F);
                emitBurstRing(world, player, ParticleTypes.PORTAL, 24, firstPersonSelf ? 1.05D : 0.80D, 0.25D);
                emitBurstRing(world, player, ParticleTypes.END_ROD, 12, firstPersonSelf ? 0.95D : 0.65D, 0.10D);
            }
            case EXPLOSIVE_POWER -> {
                playLocalSound(world, x, y, z, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 0.45F, 1.15F);
                playLocalSound(world, x, y, z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), 0.35F, 1.30F);
                if (!firstPersonSelf) {
                    world.addParticle(ParticleTypes.SONIC_BOOM, x, y + 0.2D, z, 0.0D, 0.0D, 0.0D);
                }
                emitBurstRing(world, player, ParticleTypes.FLAME, 22, firstPersonSelf ? 1.00D : 0.75D, 0.18D);
                emitBurstRing(world, player, ParticleTypes.ELECTRIC_SPARK, 18, firstPersonSelf ? 1.00D : 0.70D, 0.24D);
            }
            case SPEED_FLASH -> {
                playLocalSound(world, x, y, z, SoundEvents.ENTITY_BREEZE_WIND_BURST.value(), 0.55F, 1.25F);
                emitBurstRing(world, player, ParticleTypes.ELECTRIC_SPARK, 22, firstPersonSelf ? 0.95D : 0.65D, 0.26D);
            }
            case PARTY_DANCE -> {
                playLocalSound(world, x, y, z, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.65F, 1.25F);
                emitBurstRing(world, player, ParticleTypes.GLOW, 14, firstPersonSelf ? 0.95D : 0.65D, 0.10D);
            }
        }
    }

    private static void spawnContinuousParticles(ClientWorld world, PlayerEntity player, ActiveEmoteVfx vfx, long elapsed, boolean firstPersonSelf) {
        double minRadius = firstPersonSelf ? 0.85D : 0.55D;
        double baseAngle = (clientTickCounter * 0.26D) + (player.getId() * 0.9D);

        switch (vfx.profile) {
            case SIX_SEVEN -> {
                for (int i = 0; i < 2; i++) {
                    double a = baseAngle + i * Math.PI;
                    double r = minRadius + 0.30D;
                    double py = player.getY() + 0.15D + ((elapsed * 0.09D + i * 0.9D) % 2.1D);
                    DustParticleEffect dust = (i == 0) ? GOLD_DUST : CYAN_DUST;
                    world.addParticle(dust, player.getX() + Math.cos(a) * r, py, player.getZ() + Math.sin(a) * r, 0.0D, 0.04D, 0.0D);
                }
                if (elapsed % 3L == 0L) {
                    world.addParticle(ParticleTypes.TOTEM_OF_UNDYING,
                            player.getX() + Math.cos(baseAngle * 1.4D) * (minRadius + 0.25D),
                            player.getY() + 0.8D + world.random.nextDouble() * 1.0D,
                            player.getZ() + Math.sin(baseAngle * 1.4D) * (minRadius + 0.25D),
                            0.0D, 0.06D, 0.0D);
                }
                if (elapsed % 4L == 0L) {
                    world.addParticle(ParticleTypes.ELECTRIC_SPARK,
                            player.getX() + (world.random.nextDouble() - 0.5D) * 1.4D,
                            player.getY() + 0.4D + world.random.nextDouble() * 1.5D,
                            player.getZ() + (world.random.nextDouble() - 0.5D) * 1.4D,
                            0.0D, 0.05D, 0.0D);
                    world.addParticle(ParticleTypes.END_ROD,
                            player.getX() + Math.cos(-baseAngle) * (minRadius + 0.35D),
                            player.getY() + 1.1D,
                            player.getZ() + Math.sin(-baseAngle) * (minRadius + 0.35D),
                            0.0D, 0.03D, 0.0D);
                }
                if (elapsed - vfx.lastBeatTick >= 10L) {
                    vfx.lastBeatTick = elapsed;
                    float pitch = ((elapsed / 10L) % 2L == 0L) ? 1.15F : 1.45F;
                    playLocalSound(world, player.getX(), player.getY() + 1.0D, player.getZ(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.32F, pitch);
                }
            }
            case MEWING -> {
                for (int i = 0; i < 2; i++) {
                    double a = baseAngle + i * Math.PI;
                    double r = minRadius + 0.25D;
                    DustParticleEffect dust = (i == 0) ? WHITE_GOLD_DUST : ICE_CYAN_DUST;
                    world.addParticle(dust, player.getX() + Math.cos(a) * r, player.getY() + 0.25D + (elapsed % 20L) * 0.09D, player.getZ() + Math.sin(a) * r, 0.0D, 0.03D, 0.0D);
                }
                if (elapsed % 3L == 0L) {
                    world.addParticle(ParticleTypes.END_ROD,
                            player.getX() + Math.cos(baseAngle * 0.8D) * (minRadius + 0.35D),
                            player.getY() + 1.75D,
                            player.getZ() + Math.sin(baseAngle * 0.8D) * (minRadius + 0.35D),
                            0.0D, 0.02D, 0.0D);
                    world.addParticle(ParticleTypes.WAX_ON,
                            player.getX() + (world.random.nextDouble() - 0.5D) * 1.1D,
                            player.getY() + 1.2D + world.random.nextDouble() * 0.9D,
                            player.getZ() + (world.random.nextDouble() - 0.5D) * 1.1D,
                            0.0D, 0.02D, 0.0D);
                }
                if (elapsed % 5L == 0L) {
                    world.addParticle(ParticleTypes.ENCHANT,
                            player.getX(), player.getY() + 2.2D, player.getZ(),
                            (world.random.nextDouble() - 0.5D) * 0.8D, 0.2D, (world.random.nextDouble() - 0.5D) * 0.8D);
                }
            }
            case LEVITATION_AURA -> {
                for (int i = 0; i < 2; i++) {
                    double a = baseAngle + i * Math.PI;
                    double r = minRadius + 0.45D;
                    double py = player.getY() + 0.1D + ((elapsed * 0.08D + i * 1.1D) % 2.3D);
                    DustParticleEffect dust = (i == 0) ? VIOLET_DUST : SKY_CYAN_DUST;
                    world.addParticle(dust, player.getX() + Math.cos(a) * r, py, player.getZ() + Math.sin(a) * r, 0.0D, 0.04D, 0.0D);
                }
                if (elapsed % 2L == 0L) {
                    world.addParticle(ParticleTypes.REVERSE_PORTAL,
                            player.getX() + (world.random.nextDouble() - 0.5D) * 1.4D,
                            player.getY() + 0.3D + world.random.nextDouble() * 1.6D,
                            player.getZ() + (world.random.nextDouble() - 0.5D) * 1.4D,
                            0.0D, 0.04D, 0.0D);
                }
                if (elapsed % 4L == 0L) {
                    world.addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                            player.getX() + Math.cos(-baseAngle) * (minRadius + 0.35D),
                            player.getY() + 0.25D,
                            player.getZ() + Math.sin(-baseAngle) * (minRadius + 0.35D),
                            0.0D, 0.05D, 0.0D);
                    world.addParticle(ParticleTypes.END_ROD,
                            player.getX() + Math.cos(baseAngle) * (minRadius + 0.30D),
                            player.getY() + 1.4D,
                            player.getZ() + Math.sin(baseAngle) * (minRadius + 0.30D),
                            0.0D, 0.03D, 0.0D);
                }
                if (elapsed - vfx.lastBeatTick >= 30L) {
                    vfx.lastBeatTick = elapsed;
                    playLocalSound(world, player.getX(), player.getY() + 1.0D, player.getZ(), SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 0.35F, 1.10F);
                }
            }
            case EXPLOSIVE_POWER -> {
                for (int i = 0; i < 3; i++) {
                    double a = baseAngle * 1.5D + i * (Math.PI * 2.0D / 3.0D);
                    double r = minRadius + 0.25D + world.random.nextDouble() * 0.45D;
                    DustParticleEffect dust = (i % 2 == 0) ? FIRE_GOLD_DUST : FIRE_ORANGE_DUST;
                    world.addParticle(dust,
                            player.getX() + Math.cos(a) * r,
                            player.getY() + 0.15D + world.random.nextDouble() * 1.8D,
                            player.getZ() + Math.sin(a) * r,
                            0.0D, 0.10D, 0.0D);
                }
                if (elapsed % 2L == 0L) {
                    world.addParticle(ParticleTypes.FLAME,
                            player.getX() + (world.random.nextDouble() - 0.5D) * 1.2D,
                            player.getY() + 0.15D,
                            player.getZ() + (world.random.nextDouble() - 0.5D) * 1.2D,
                            0.0D, 0.09D, 0.0D);
                }
                if (elapsed % 3L == 0L) {
                    world.addParticle(ParticleTypes.ELECTRIC_SPARK,
                            player.getX() + (world.random.nextDouble() - 0.5D) * 1.5D,
                            player.getY() + 0.4D + world.random.nextDouble() * 1.6D,
                            player.getZ() + (world.random.nextDouble() - 0.5D) * 1.5D,
                            (world.random.nextDouble() - 0.5D) * 0.08D, 0.08D, (world.random.nextDouble() - 0.5D) * 0.08D);
                }
            }
            case SPEED_FLASH -> {
                for (int i = 0; i < 2; i++) {
                    double a = baseAngle * 2.0D + i * Math.PI;
                    double r = minRadius + 0.35D;
                    DustParticleEffect dust = (i == 0) ? FLASH_YELLOW_DUST : FLASH_CRIMSON_DUST;
                    world.addParticle(dust,
                            player.getX() + Math.cos(a) * r,
                            player.getY() + 0.3D + world.random.nextDouble() * 1.4D,
                            player.getZ() + Math.sin(a) * r,
                            -Math.sin(a) * 0.06D, 0.02D, Math.cos(a) * 0.06D);
                }
                if (elapsed % 2L == 0L) {
                    world.addParticle(ParticleTypes.ELECTRIC_SPARK,
                            player.getX() + (world.random.nextDouble() - 0.5D) * 1.2D,
                            player.getY() + 0.2D + world.random.nextDouble() * 1.5D,
                            player.getZ() + (world.random.nextDouble() - 0.5D) * 1.2D,
                            0.0D, 0.04D, 0.0D);
                }
                if (elapsed % 5L == 0L) {
                    world.addParticle(ParticleTypes.CLOUD,
                            player.getX() + (world.random.nextDouble() - 0.5D) * 0.8D,
                            player.getY() + 0.1D,
                            player.getZ() + (world.random.nextDouble() - 0.5D) * 0.8D,
                            0.0D, 0.02D, 0.0D);
                }
            }
            case PARTY_DANCE -> {
                float hue = ((clientTickCounter % 72L) / 72.0F);
                int rgb = MathHelper.hsvToRgb(hue, 0.90F, 1.0F) & 0x00FFFFFF;
                DustParticleEffect rainbowDust = new DustParticleEffect(rgb, 1.15F);
                double r = minRadius + 0.35D;
                world.addParticle(rainbowDust,
                        player.getX() + Math.cos(baseAngle) * r,
                        player.getY() + 0.25D + world.random.nextDouble() * 1.4D,
                        player.getZ() + Math.sin(baseAngle) * r,
                        0.0D, 0.04D, 0.0D);
                if (elapsed % 8L == 0L) {
                    world.addParticle(ParticleTypes.NOTE,
                            player.getX() + (world.random.nextDouble() - 0.5D) * 1.1D,
                            player.getY() + 1.95D,
                            player.getZ() + (world.random.nextDouble() - 0.5D) * 1.1D,
                            world.random.nextDouble(), 0.0D, 0.0D);
                }
                if (elapsed % 5L == 0L) {
                    world.addParticle(ParticleTypes.GLOW,
                            player.getX() + Math.cos(-baseAngle) * r,
                            player.getY() + 0.9D,
                            player.getZ() + Math.sin(-baseAngle) * r,
                            0.0D, 0.03D, 0.0D);
                }
            }
        }
    }

    private static void emitBurstRing(ClientWorld world, PlayerEntity player, net.minecraft.particle.ParticleEffect effect, int count, double radius, double ySpeed) {
        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2.0D * i) / count;
            double vx = Math.cos(angle) * 0.06D;
            double vz = Math.sin(angle) * 0.06D;
            world.addParticle(effect,
                    player.getX() + Math.cos(angle) * radius,
                    player.getY() + 0.35D + (i % 3) * 0.35D,
                    player.getZ() + Math.sin(angle) * radius,
                    vx, ySpeed, vz);
        }
    }

    private static void playLocalSound(ClientWorld world, double x, double y, double z, SoundEvent sound, float volume, float pitch) {
        world.playSound(x, y, z, sound, SoundCategory.PLAYERS, volume, pitch, false);
    }

    /** Renderiza en 3D anillos de energía, pilares, ondas y textos flotantes sobre jugadores con emote activo. */
    public static void renderWorld(WorldRenderContext context) {
        if (ACTIVE_EMOTES.isEmpty()) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null || client.player == null) {
            return;
        }

        MatrixStack matrices = context.matrixStack();
        VertexConsumerProvider consumers = context.consumers();
        Camera camera = context.camera();
        if (matrices == null || consumers == null || camera == null) {
            return;
        }

        Vec3d camPos = camera.getPos();
        float tickDelta = context.tickCounter().getTickDelta(true);
        float time = clientTickCounter + tickDelta;
        boolean flushImmediate = consumers instanceof VertexConsumerProvider.Immediate;

        for (Map.Entry<UUID, ActiveEmoteVfx> entry : ACTIVE_EMOTES.entrySet()) {
            PlayerEntity player = client.world.getPlayerByUuid(entry.getKey());
            if (player == null || !player.isAlive()) {
                continue;
            }
            if (player.squaredDistanceTo(client.player) > 64.0D * 64.0D) {
                continue;
            }

            boolean firstPersonSelf = (player == client.player && client.options.getPerspective().isFirstPerson());
            double px = MathHelper.lerp(tickDelta, player.prevX, player.getX());
            double py = MathHelper.lerp(tickDelta, player.prevY, player.getY());
            double pz = MathHelper.lerp(tickDelta, player.prevZ, player.getZ());

            ActiveEmoteVfx vfx = entry.getValue();
            renderProfileGeometry(matrices, consumers, camPos, camera, px, py, pz, time, vfx, firstPersonSelf);
        }

        if (flushImmediate) {
            ((VertexConsumerProvider.Immediate) consumers).draw(LIGHTNING_LAYER);
        }
    }

    private static void renderProfileGeometry(
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            Vec3d camPos,
            Camera camera,
            double px,
            double py,
            double pz,
            float time,
            ActiveEmoteVfx vfx,
            boolean firstPersonSelf
    ) {
        VertexConsumer vc = consumers.getBuffer(LIGHTNING_LAYER);
        float pulse = 0.72F + 0.28F * MathHelper.sin(time * 0.22F);

        switch (vfx.profile) {
            case SIX_SEVEN -> {
                drawAuraRing(matrices, vc, camPos, px, py + 0.05D, pz, 0.95F, 1.35F, 28, time * 3.2F, 255, 215, 0, Math.round(170 * pulse));
                drawAuraRing(matrices, vc, camPos, px, py + 0.14D, pz, 1.30F, 1.65F, 28, -time * 2.4F, 0, 245, 255, Math.round(145 * pulse));
                if (!firstPersonSelf) {
                    drawEnergyRays(matrices, vc, camPos, px, py + 0.1D, pz, 6, 1.15F, 2.35F, time * 2.5F, 255, 215, 0, 0, 245, 255, 115);
                    float bob6 = MathHelper.sin(time * 0.35F) * 0.28F;
                    float bob7 = MathHelper.sin(time * 0.35F + (float) Math.PI) * 0.28F;
                    float yawRad = (float) Math.toRadians(camera.getYaw());
                    double rightX = Math.cos(yawRad);
                    double rightZ = Math.sin(yawRad);
                    drawBillboardText(matrices, consumers, camPos, camera, "6",
                            px - rightX * 0.85D, py + 1.45D + bob6, pz - rightZ * 0.85D, 0.048F, 0xFFFFD700);
                    drawBillboardText(matrices, consumers, camPos, camera, "7",
                            px + rightX * 0.85D, py + 1.45D + bob7, pz + rightZ * 0.85D, 0.048F, 0xFF00F5FF);
                }
            }
            case MEWING -> {
                drawAuraRing(matrices, vc, camPos, px, py + 0.05D, pz, 0.85F, 1.25F, 28, time * 2.0F, 124, 247, 255, Math.round(165 * pulse));
                drawAuraRing(matrices, vc, camPos, px, py + 2.15D, pz, 0.42F, 0.56F, 24, -time * 2.8F, 255, 242, 166, 185);
                if (!firstPersonSelf) {
                    drawEnergyPillar(matrices, vc, camPos, px, py, pz, 0.48F, 3.2F, time * 2.0F, 124, 247, 255, 70);
                    float bob = MathHelper.sin(time * 0.16F) * 0.08F;
                    drawBillboardText(matrices, consumers, camPos, camera, "AURA +9999",
                            px, py + 2.52D + bob, pz, 0.026F, 0xFFFFD700);
                }
            }
            case LEVITATION_AURA -> {
                drawAuraRing(matrices, vc, camPos, px, py + 0.05D, pz, 1.05F, 1.55F, 32, time * 2.6F, 168, 85, 247, Math.round(175 * pulse));
                drawAuraRing(matrices, vc, camPos, px, py + 0.35D, pz, 0.72F, 1.05F, 28, -time * 3.4F, 56, 189, 248, 150);
                if (!firstPersonSelf) {
                    drawEnergyPillar(matrices, vc, camPos, px, py, pz, 0.65F, 3.8F, time * 1.8F, 168, 85, 247, 78);
                    drawEnergyRays(matrices, vc, camPos, px, py + 0.1D, pz, 8, 1.25F, 2.8F, -time * 1.9F, 168, 85, 247, 56, 189, 248, 95);
                }
            }
            case EXPLOSIVE_POWER -> {
                float wavePhase = (time * 0.055F) % 1.0F;
                float shockInner = 0.70F + wavePhase * 1.85F;
                int shockAlpha = Math.round(190 * (1.0F - wavePhase));
                drawAuraRing(matrices, vc, camPos, px, py + 0.06D, pz, shockInner, shockInner + 0.35F, 32, time * 4.0F, 255, 165, 0, shockAlpha);
                drawAuraRing(matrices, vc, camPos, px, py + 0.04D, pz, 0.90F, 1.40F, 28, -time * 3.0F, 255, 69, 0, Math.round(165 * pulse));
                if (!firstPersonSelf) {
                    drawEnergyPillar(matrices, vc, camPos, px, py, pz, 0.75F, 4.2F, time * 4.5F, 255, 196, 0, 92);
                    drawEnergyRays(matrices, vc, camPos, px, py + 0.05D, pz, 8, 1.15F, 3.2F, time * 3.6F, 255, 204, 0, 255, 69, 0, 130);
                    String tag = (vfx.emoteLabel.contains("jojo") || vfx.emoteLabel.contains("menacing")) ? "ゴゴゴ" : "AURA MAX";
                    int tagColor = tag.equals("ゴゴゴ") ? 0xFFD946EF : 0xFFFFAE00;
                    drawBillboardText(matrices, consumers, camPos, camera, tag,
                            px, py + 2.50D + MathHelper.sin(time * 0.25F) * 0.08D, pz, 0.028F, tagColor);
                }
            }
            case SPEED_FLASH -> {
                drawAuraRing(matrices, vc, camPos, px, py + 0.05D, pz, 0.90F, 1.32F, 28, time * 6.0F, 255, 230, 0, 175);
                drawAuraRing(matrices, vc, camPos, px, py + 0.18D, pz, 1.15F, 1.48F, 24, -time * 5.2F, 255, 42, 42, 150);
                if (!firstPersonSelf) {
                    drawEnergyRays(matrices, vc, camPos, px, py + 0.1D, pz, 6, 1.10F, 2.2F, time * 6.5F, 255, 230, 0, 255, 42, 42, 135);
                }
            }
            case PARTY_DANCE -> {
                float hue = (time * 0.015F) % 1.0F;
                int rgb = MathHelper.hsvToRgb(hue, 0.90F, 1.0F);
                int r = (rgb >> 16) & 0xFF;
                int g = (rgb >> 8) & 0xFF;
                int b = rgb & 0xFF;
                drawAuraRing(matrices, vc, camPos, px, py + 0.05D, pz, 0.90F, 1.35F, 28, time * 3.0F, r, g, b, Math.round(165 * pulse));
            }
        }
    }

    private static void drawAuraRing(
            MatrixStack matrices,
            VertexConsumer vc,
            Vec3d camPos,
            double cx,
            double cy,
            double cz,
            float innerR,
            float outerR,
            int segments,
            float rotDeg,
            int r,
            int g,
            int b,
            int alpha
    ) {
        if (alpha <= 4) {
            return;
        }
        matrices.push();
        matrices.translate(cx - camPos.x, cy - camPos.y, cz - camPos.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(rotDeg));
        Matrix4f mat = matrices.peek().getPositionMatrix();

        float step = (float) (Math.PI * 2.0D / segments);
        for (int i = 0; i < segments; i++) {
            float a0 = i * step;
            float a1 = (i + 1) * step;
            float c0 = MathHelper.cos(a0);
            float s0 = MathHelper.sin(a0);
            float c1 = MathHelper.cos(a1);
            float s1 = MathHelper.sin(a1);

            int edgeAlpha = Math.max(12, alpha / 4);
            vc.vertex(mat, c0 * innerR, 0.0F, s0 * innerR).color(r, g, b, alpha);
            vc.vertex(mat, c0 * outerR, 0.0F, s0 * outerR).color(r, g, b, edgeAlpha);
            vc.vertex(mat, c1 * outerR, 0.0F, s1 * outerR).color(r, g, b, edgeAlpha);
            vc.vertex(mat, c1 * innerR, 0.0F, s1 * innerR).color(r, g, b, alpha);

            // Cara inversa para visibilidad desde arriba y abajo
            vc.vertex(mat, c1 * innerR, 0.0F, s1 * innerR).color(r, g, b, alpha);
            vc.vertex(mat, c1 * outerR, 0.0F, s1 * outerR).color(r, g, b, edgeAlpha);
            vc.vertex(mat, c0 * outerR, 0.0F, s0 * outerR).color(r, g, b, edgeAlpha);
            vc.vertex(mat, c0 * innerR, 0.0F, s0 * innerR).color(r, g, b, alpha);
        }

        matrices.pop();
    }

    private static void drawEnergyPillar(
            MatrixStack matrices,
            VertexConsumer vc,
            Vec3d camPos,
            double cx,
            double cy,
            double cz,
            float halfW,
            float height,
            float rotDeg,
            int r,
            int g,
            int b,
            int alpha
    ) {
        if (alpha <= 4) {
            return;
        }
        matrices.push();
        matrices.translate(cx - camPos.x, cy - camPos.y, cz - camPos.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(rotDeg));
        Matrix4f mat = matrices.peek().getPositionMatrix();

        emitColorQuadDouble(vc, mat, -halfW, 0.0F, 0.0F, halfW, height, 0.0F, r, g, b, alpha, 0);
        emitColorQuadDouble(vc, mat, 0.0F, 0.0F, -halfW, 0.0F, height, halfW, r, g, b, alpha, 0);

        matrices.pop();
    }

    private static void drawEnergyRays(
            MatrixStack matrices,
            VertexConsumer vc,
            Vec3d camPos,
            double cx,
            double cy,
            double cz,
            int count,
            float radius,
            float height,
            float rotDeg,
            int r1, int g1, int b1,
            int r2, int g2, int b2,
            int alpha
    ) {
        matrices.push();
        matrices.translate(cx - camPos.x, cy - camPos.y, cz - camPos.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(rotDeg));
        Matrix4f mat = matrices.peek().getPositionMatrix();

        for (int i = 0; i < count; i++) {
            float ang = (float) (i * Math.PI * 2.0D / count);
            float dx = MathHelper.cos(ang);
            float dz = MathHelper.sin(ang);
            float px = -dz * 0.08F;
            float pz = dx * 0.08F;
            float xBase = dx * radius;
            float zBase = dz * radius;
            boolean alt = (i & 1) == 0;
            int r = alt ? r1 : r2;
            int g = alt ? g1 : g2;
            int b = alt ? b1 : b2;
            emitColorQuadDouble(vc, mat,
                    xBase - px, 0.0F, zBase - pz,
                    xBase + px, height, zBase + pz,
                    r, g, b, alpha, 0);
        }

        matrices.pop();
    }

    private static void emitColorQuadDouble(
            VertexConsumer vc,
            Matrix4f mat,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            int r, int g, int b,
            int bottomAlpha,
            int topAlpha
    ) {
        vc.vertex(mat, x0, y0, z0).color(r, g, b, bottomAlpha);
        vc.vertex(mat, x1, y0, z1).color(r, g, b, bottomAlpha);
        vc.vertex(mat, x1, y1, z1).color(r, g, b, topAlpha);
        vc.vertex(mat, x0, y1, z0).color(r, g, b, topAlpha);

        vc.vertex(mat, x0, y1, z0).color(r, g, b, topAlpha);
        vc.vertex(mat, x1, y1, z1).color(r, g, b, topAlpha);
        vc.vertex(mat, x1, y0, z1).color(r, g, b, bottomAlpha);
        vc.vertex(mat, x0, y0, z0).color(r, g, b, bottomAlpha);
    }

    private static void drawBillboardText(
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            Vec3d camPos,
            Camera camera,
            String text,
            double x,
            double y,
            double z,
            float scale,
            int color
    ) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.textRenderer == null) {
            return;
        }
        matrices.push();
        matrices.translate(x - camPos.x, y - camPos.y, z - camPos.z);
        matrices.multiply(camera.getRotation());
        matrices.scale(scale, -scale, scale);
        float halfW = client.textRenderer.getWidth(text) * 0.5F;
        Matrix4f mat = matrices.peek().getPositionMatrix();
        client.textRenderer.draw(
                text,
                -halfW,
                -4.0F,
                color,
                true,
                mat,
                consumers,
                TextRenderer.TextLayerType.SEE_THROUGH,
                0x40000000,
                LightmapTextureManager.MAX_LIGHT_COORDINATE
        );
        matrices.pop();
    }
}
