package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.ActiveBossTracker;
import pruebano1.modid.entity.AntiLonTerryEntity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Renderizador HUD personalizado y glitcheado animado para la barra de jefe de Anti Lon Terry.
 * - Sustituye la barra vanilla con un chasis cibernético segmentado en 3 franjas horizontales que se desgarran al glitchear.
 * - Adapta su paleta por fase (Cian/Morado -> Astralita/Magenta -> Dorado Reynosa corrupto) y muestra los umbrales de 1/3 y 2/3.
 * - Incluye un zócalo con el rostro pixelado de Anti Lon Terry, estela de daño estática, destello de energía y título con aberración cromática.
 */
public final class AntiLonTerryBossBarRenderer {

    private static final String KEY_PHASE_1 = "entity.prueba_no1.anti_lon_terry";
    private static final String KEY_PHASE_2 = "bossbar.prueba_no1.anti_lon_terry.phase2";
    private static final String KEY_PHASE_3 = "bossbar.prueba_no1.anti_lon_terry.phase3";

    private static final Identifier CLEAN_FACE_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/anti_lon_terry.png"
    );
    private static final Identifier CORRUPTED_FACE_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID,
            "textures/entity/anti_lon_terry_corrupted.png"
    );

    private static final char[] GLITCH_GLYPHS = {
            '#', '%', '&', '?', '!', '/', '0', '1', '\u2591', '\u2592', '\u2593'
    };

    private static final int BAR_WIDTH = 208;
    private static final int BAR_HEIGHT = 8;
    private static final long STALE_STATE_MS = 5000L;

    private static final class BarAnimState {
        float trailPercent;
        float lastPercent;
        long lastDamageTimeMs;
        long lastUpdateTimeMs;
        long lastSeenTimeMs;

        BarAnimState(float initialPercent, long nowMs) {
            this.trailPercent = initialPercent;
            this.lastPercent = initialPercent;
            this.lastDamageTimeMs = 0L;
            this.lastUpdateTimeMs = nowMs;
            this.lastSeenTimeMs = nowMs;
        }
    }

    private static final Map<UUID, BarAnimState> BAR_STATES = new HashMap<>();

    private AntiLonTerryBossBarRenderer() {
    }

    public static boolean isAntiLonTerryBossBar(@Nullable BossBar bossBar) {
        if (bossBar == null || bossBar.getName() == null) {
            return false;
        }
        if (bossBar.getName().getContent() instanceof TranslatableTextContent tc) {
            String key = tc.getKey();
            if (KEY_PHASE_1.equals(key) || KEY_PHASE_2.equals(key) || KEY_PHASE_3.equals(key)) {
                return true;
            }
        }
        return bossBar.getName().getString().contains("Anti Lon Terry");
    }

    public static void pruneStaleStates() {
        if (BAR_STATES.isEmpty()) {
            return;
        }
        long nowMs = Util.getMeasuringTimeMs();
        Iterator<Map.Entry<UUID, BarAnimState>> it = BAR_STATES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, BarAnimState> entry = it.next();
            if (nowMs - entry.getValue().lastSeenTimeMs > STALE_STATE_MS) {
                it.remove();
            }
        }
    }

    public static void render(
            DrawContext context,
            MinecraftClient client,
            int vanillaX,
            int vanillaY,
            BossBar bossBar
    ) {
        if (client == null || context == null) {
            return;
        }

        long nowMs = Util.getMeasuringTimeMs();
        float currentPercent = MathHelper.clamp(bossBar.getPercent(), 0.0F, 1.0F);
        BarAnimState anim = updateBarAnimState(bossBar.getUuid(), currentPercent, nowMs);

        AntiLonTerryEntity liveEntity = findLiveEntity(client);
        int phase = resolvePhase(bossBar, liveEntity);

        // Resolver estado de glitch (entidad en vivo -> pico de daño -> micro-glitch autónomo periódico)
        float glitchStrength = 0.0F;
        int glitchMode = 0;
        int glitchSeed = 0;

        if (liveEntity != null && (liveEntity.isGlitching() || liveEntity.isTransitioning())) {
            glitchStrength = 1.0F;
            glitchMode = liveEntity.isGlitching()
                    ? liveEntity.getGlitchType()
                    : AntiLonTerryEntity.GLITCH_TYPE_CORRUPTED_INVERT;
            glitchSeed = liveEntity.getGlitchSeed() != 0 ? liveEntity.getGlitchSeed() : (int) (nowMs / 32L);
        } else if (anim.lastDamageTimeMs > 0L && (nowMs - anim.lastDamageTimeMs) < 260L) {
            glitchStrength = 0.85F;
            glitchMode = 1 + Math.floorMod(glitchHash((int) anim.lastDamageTimeMs, 0, 1), 5);
            glitchSeed = (int) anim.lastDamageTimeMs;
        } else {
            long window = nowMs / 2600L;
            long inWindowMs = nowMs % 2600L;
            long burstStart = 350L + Math.floorMod(glitchHash((int) window, 7, 13), 1700);
            if (inWindowMs >= burstStart && inWindowMs < burstStart + 210L) {
                glitchStrength = 0.75F;
                glitchMode = 1 + Math.floorMod(glitchHash((int) window, 9, 29), 5);
                glitchSeed = glitchHash((int) window, 3, 55);
            }
        }

        int subFrame = (int) (nowMs / 32L);
        boolean isGlitching = glitchStrength > 0.05F;

        int screenW = context.getScaledWindowWidth();
        int centerX = screenW / 2;
        int barX = centerX - (BAR_WIDTH / 2);
        int barY = vanillaY + 1;

        // 1. Marco fantasma de aberración cromática detrás de la barra durante ráfagas glitch
        if (isGlitching) {
            int ghostShift = 2 + Math.floorMod(glitchHash(glitchSeed, subFrame, 4), 4);
            int cyanGhostAlpha = MathHelper.clamp(Math.round(glitchStrength * 115.0F), 0, 180);
            int magGhostAlpha = MathHelper.clamp(Math.round(glitchStrength * 115.0F), 0, 180);
            int cyanGhost = (cyanGhostAlpha << 24) | 0x00F5FF;
            int magGhost = (magGhostAlpha << 24) | 0xD400FF;
            context.fill(barX - ghostShift - 1, barY, barX + BAR_WIDTH - ghostShift + 1, barY + BAR_HEIGHT, cyanGhost);
            context.fill(barX + ghostShift - 1, barY, barX + BAR_WIDTH + ghostShift + 1, barY + BAR_HEIGHT, magGhost);
        }

        // 2. Desplazamiento horizontal independiente por franja (Top 2px, Core 4px, Bottom 2px)
        int topShift = computeBandShift(isGlitching, glitchMode, glitchStrength, glitchSeed, subFrame, 0);
        int coreShift = computeBandShift(isGlitching, glitchMode, glitchStrength, glitchSeed, subFrame, 1);
        int botShift = computeBandShift(isGlitching, glitchMode, glitchStrength, glitchSeed, subFrame, 2);

        renderTopBand(context, barX + topShift, barY, BAR_WIDTH, phase, isGlitching, glitchSeed, subFrame);
        renderCoreBand(
                context, barX + coreShift, barY + 2, BAR_WIDTH,
                currentPercent, anim.trailPercent, phase, nowMs, isGlitching, glitchMode, glitchSeed, subFrame
        );
        renderBottomBand(context, barX + botShift, barY + 6, BAR_WIDTH, phase, isGlitching, glitchSeed, subFrame);

        // 3. Zócalo blindado izquierdo con la cara pixelada de Anti Lon Terry
        renderPortraitSocket(context, barX - 16, barY - 2, phase, isGlitching, glitchMode, glitchSeed, subFrame);

        // 4. Fragmentos digitales flotantes alrededor de la barra
        renderFloatingShards(context, barX, barY, BAR_WIDTH, BAR_HEIGHT, currentPercent, phase, isGlitching, glitchStrength, glitchSeed, subFrame, nowMs);

        // 5. Título animado con aberración cromática y corrupción temporal de caracteres
        renderGlitchedTitle(context, client.textRenderer, bossBar.getName().getString(), centerX, vanillaY - 9, phase, isGlitching, glitchSeed, subFrame);
    }

    private static BarAnimState updateBarAnimState(UUID uuid, float currentPercent, long nowMs) {
        BarAnimState state = BAR_STATES.get(uuid);
        if (state == null) {
            state = new BarAnimState(currentPercent, nowMs);
            BAR_STATES.put(uuid, state);
            return state;
        }

        float dtSec = Math.max(0.0F, Math.min(0.25F, (nowMs - state.lastUpdateTimeMs) / 1000.0F));
        state.lastUpdateTimeMs = nowMs;
        state.lastSeenTimeMs = nowMs;

        if (currentPercent < state.lastPercent - 0.001F) {
            state.lastDamageTimeMs = nowMs;
        } else if (currentPercent > state.trailPercent) {
            state.trailPercent = currentPercent;
        }

        if (state.trailPercent > currentPercent) {
            if (nowMs - state.lastDamageTimeMs > 110L) {
                state.trailPercent = Math.max(currentPercent, state.trailPercent - 0.45F * dtSec);
            }
        } else {
            state.trailPercent = currentPercent;
        }

        state.lastPercent = currentPercent;
        return state;
    }

    @Nullable
    private static AntiLonTerryEntity findLiveEntity(MinecraftClient client) {
        if (client.world == null || client.player == null) {
            return null;
        }
        return ActiveBossTracker.findFirstClient(
                client.world,
                AntiLonTerryEntity.class,
                client.player,
                160.0D,
                AntiLonTerryEntity::isAlive
        );
    }

    private static int resolvePhase(BossBar bossBar, @Nullable AntiLonTerryEntity liveEntity) {
        if (liveEntity != null) {
            return MathHelper.clamp(liveEntity.getPhase(), 1, 3);
        }
        if (bossBar.getName().getContent() instanceof TranslatableTextContent tc) {
            String key = tc.getKey();
            if (KEY_PHASE_3.equals(key)) {
                return 3;
            }
            if (KEY_PHASE_2.equals(key)) {
                return 2;
            }
            if (KEY_PHASE_1.equals(key)) {
                return 1;
            }
        }
        String text = bossBar.getName().getString();
        if (text.contains("Reynosa")) {
            return 3;
        }
        if (text.contains("Fase II") || text.contains("Phase II")) {
            return 2;
        }
        return 1;
    }

    private static int computeBandShift(
            boolean isGlitching,
            int glitchMode,
            float glitchStrength,
            int seed,
            int subFrame,
            int bandIndex
    ) {
        if (!isGlitching) {
            return 0;
        }
        int h = glitchHash(seed, subFrame, 40 + bandIndex * 11);
        if (glitchMode == AntiLonTerryEntity.GLITCH_TYPE_SLICE_SHEAR || glitchMode == AntiLonTerryEntity.GLITCH_TYPE_STATIC_SCRAMBLE) {
            int maxShift = Math.max(2, Math.round(6.0F * glitchStrength));
            int sign = ((h & 1) == 0) ? 1 : -1;
            return sign * (1 + Math.floorMod(h >>> 2, maxShift));
        }
        if ((h & 3) == 0) {
            return 0;
        }
        int maxShift = Math.max(1, Math.round(4.0F * glitchStrength));
        int sign = ((h & 2) == 0) ? 1 : -1;
        return sign * (1 + Math.floorMod(h >>> 4, maxShift));
    }

    private static void renderTopBand(
            DrawContext context,
            int x,
            int y,
            int w,
            int phase,
            boolean isGlitching,
            int seed,
            int subFrame
    ) {
        int borderCol = phasePrimaryBorder(phase);
        int accentCol = phaseSecondaryAccent(phase);

        // Chasis exterior y corchetes laterales superiores [- ... -]
        context.fill(x - 2, y, x + w + 2, y + 2, 0xEE06030D);
        context.fill(x, y, x + w, y + 1, borderCol);
        context.fill(x - 2, y, x + 5, y + 1, accentCol);
        context.fill(x + w - 5, y, x + w + 2, y + 1, accentCol);
        context.fill(x - 2, y + 1, x, y + 2, accentCol);
        context.fill(x + w, y + 1, x + w + 2, y + 2, accentCol);

        // Borde biselado interior superior (y + 1)
        context.fill(x, y + 1, x + w, y + 2, 0xCC150C2E);
        if (isGlitching && (glitchHash(seed, subFrame, 71) & 1) == 0) {
            int tearX = x + 8 + Math.floorMod(glitchHash(seed, subFrame, 72), Math.max(8, w - 36));
            int tearW = 10 + Math.floorMod(glitchHash(seed, subFrame, 73), 24);
            context.fill(tearX, y, Math.min(x + w, tearX + tearW), y + 1, 0xFFFFFFFF);
        }
    }

    private static void renderCoreBand(
            DrawContext context,
            int x,
            int y,
            int w,
            float currentPercent,
            float trailPercent,
            int phase,
            long nowMs,
            boolean isGlitching,
            int glitchMode,
            int seed,
            int subFrame
    ) {
        int h = 4;
        int innerW = w - 2;
        int innerX = x + 1;

        int borderCol = phasePrimaryBorder(phase);
        int accentCol = phaseSecondaryAccent(phase);

        // Fondo oscuro del carril + bordes laterales del cuerpo
        context.fill(x - 1, y, x + w + 1, y + h, 0xEE06030D);
        context.fill(x - 1, y, x, y + h, borderCol);
        context.fill(x + w, y, x + w + 1, y + h, borderCol);
        context.fill(innerX, y, innerX + innerW, y + h, 0xE60B0619);

        // Patrón sutil de rejilla interna
        for (int gx = 0; gx < innerW; gx += 8) {
            context.fill(innerX + gx, y, innerX + gx + 1, y + h, 0x332B1854);
        }

        int fillW = Math.round(innerW * MathHelper.clamp(currentPercent, 0.0F, 1.0F));
        int trailW = Math.round(innerW * MathHelper.clamp(trailPercent, 0.0F, 1.0F));

        // 1. Estela de daño con bloques estáticos bitcrushed
        if (trailW > fillW) {
            int staticStart = innerX + fillW;
            int staticEnd = innerX + trailW;
            for (int bx = staticStart; bx < staticEnd; bx += 2) {
                int bw = Math.min(2, staticEnd - bx);
                int roll = Math.floorMod(glitchHash(seed ^ bx, subFrame, 91), 3);
                int col = switch (roll) {
                    case 0 -> 0xE8FFFFFF;
                    case 1 -> 0xE8FF00B8;
                    default -> 0xE800F5FF;
                };
                int rowShift = ((bx / 2 + subFrame) & 1);
                context.fill(bx, y + rowShift, bx + bw, y + h - (1 - rowShift), col);
            }
        }

        // 2. Relleno principal escalonado según la fase
        if (fillW > 0) {
            int segments = Math.max(4, Math.min(26, fillW / 6));
            float pulsePos = (nowMs % 1500L) / 1500.0F;
            boolean invertFlash = isGlitching
                    && (glitchMode == AntiLonTerryEntity.GLITCH_TYPE_CORRUPTED_INVERT || glitchMode == AntiLonTerryEntity.GLITCH_TYPE_STATIC_SCRAMBLE)
                    && (glitchHash(seed, subFrame, 102) & 3) == 0;

            for (int i = 0; i < segments; i++) {
                int sx0 = innerX + (i * fillW) / segments;
                int sx1 = innerX + ((i + 1) * fillW) / segments;
                if (sx1 <= sx0) {
                    continue;
                }
                float t = (i + 0.5F) / segments;
                int segColor = samplePhaseFillColor(phase, t, nowMs, isGlitching, invertFlash, seed, subFrame, i);
                context.fill(sx0, y, sx1, y + h, segColor);

                // Brillo especular superior y sombra inferior dentro de la barra llena
                context.fill(sx0, y, sx1, y + 1, brightenColor(segColor, 0.28F));
                context.fill(sx0, y + h - 1, sx1, y + h, darkenColor(segColor, 0.35F));

                // Onda viajera de pulso de datos de izquierda a derecha
                float distToPulse = Math.abs(t - pulsePos);
                if (distToPulse < 0.09F) {
                    float intensity = 1.0F - (distToPulse / 0.09F);
                    int a = MathHelper.clamp(Math.round(intensity * 150.0F), 0, 175);
                    context.fill(sx0, y, sx1, y + h, (a << 24) | 0xFFFFFF);
                }
            }

            // Cursor de plasma pulsante en el borde exacto de la vida restante
            int tipX = Math.max(innerX, innerX + fillW - 2);
            int tipColor = ((subFrame & 1) == 0) ? 0xFFFFFFFF : 0xFF00F5FF;
            context.fill(tipX, y, innerX + fillW, y + h, tipColor);
        }

        // 3. Muescas sutiles de 12 divisiones y marcadores clave de Fase 2 (2/3) y Fase 3 (1/3)
        for (int d = 1; d < 12; d++) {
            int nx = innerX + (innerW * d) / 12;
            boolean isPhaseThreshold = (d == 4 || d == 8);
            if (isPhaseThreshold) {
                context.fill(nx - 1, y - 1, nx + 2, y + h + 1, 0xEE06030D);
                context.fill(nx, y - 1, nx + 1, y + h + 1, accentCol);
            } else {
                context.fill(nx, y, nx + 1, y + h, 0x6606030D);
            }
        }
    }

    private static void renderBottomBand(
            DrawContext context,
            int x,
            int y,
            int w,
            int phase,
            boolean isGlitching,
            int seed,
            int subFrame
    ) {
        int borderCol = phasePrimaryBorder(phase);
        int accentCol = phaseSecondaryAccent(phase);

        context.fill(x - 2, y, x + w + 2, y + 2, 0xEE06030D);
        context.fill(x, y, x + w, y + 1, 0xCC0D061F);
        context.fill(x, y + 1, x + w, y + 2, borderCol);
        context.fill(x - 2, y, x, y + 1, accentCol);
        context.fill(x + w, y, x + w + 2, y + 1, accentCol);
        context.fill(x - 2, y + 1, x + 5, y + 2, accentCol);
        context.fill(x + w - 5, y + 1, x + w + 2, y + 2, accentCol);

        if (isGlitching && (glitchHash(seed, subFrame, 81) & 1) == 1) {
            int tearX = x + 6 + Math.floorMod(glitchHash(seed, subFrame, 82), Math.max(8, w - 34));
            int tearW = 8 + Math.floorMod(glitchHash(seed, subFrame, 83), 22);
            context.fill(tearX, y + 1, Math.min(x + w, tearX + tearW), y + 2, 0xFFD400FF);
        }
    }

    private static void renderPortraitSocket(
            DrawContext context,
            int socketX,
            int socketY,
            int phase,
            boolean isGlitching,
            int glitchMode,
            int seed,
            int subFrame
    ) {
        int jx = 0;
        int jy = 0;
        boolean corruptedFace = false;

        if (isGlitching) {
            int h = glitchHash(seed, subFrame, 120);
            jx = ((h & 3) == 0) ? 0 : (((h & 1) == 0) ? 1 : -1);
            jy = (((h >>> 2) & 3) == 0) ? (((h & 4) == 0) ? 1 : -1) : 0;
            corruptedFace = glitchMode == AntiLonTerryEntity.GLITCH_TYPE_CORRUPTED_INVERT
                    || (glitchMode == AntiLonTerryEntity.GLITCH_TYPE_STATIC_SCRAMBLE && (h & 3) == 0)
                    || ((h & 7) == 0);
        }

        int sx = socketX + jx;
        int sy = socketY + jy;
        int borderCol = phasePrimaryBorder(phase);
        int cornerCol = phaseSecondaryAccent(phase);

        if (isGlitching) {
            context.fill(sx - 1, sy, sx + 11, sy + 12, 0x8800F5FF);
            context.fill(sx + 1, sy, sx + 13, sy + 12, 0x88D400FF);
        }

        // Marco blindado de 12x12
        context.fill(sx, sy, sx + 12, sy + 12, 0xEE06030D);
        context.fill(sx, sy, sx + 12, sy + 1, borderCol);
        context.fill(sx, sy + 11, sx + 12, sy + 12, borderCol);
        context.fill(sx, sy, sx + 1, sy + 12, borderCol);
        context.fill(sx + 11, sy, sx + 12, sy + 12, borderCol);
        // Esquinas acentuadas
        context.fill(sx, sy, sx + 2, sy + 2, cornerCol);
        context.fill(sx + 10, sy, sx + 12, sy + 2, cornerCol);
        context.fill(sx, sy + 10, sx + 2, sy + 12, cornerCol);
        context.fill(sx + 10, sy + 10, sx + 12, sy + 12, cornerCol);

        // Cara de Anti Lon Terry (16x16 en u=16, v=16 de la textura 128x128) escalada a 10x10
        Identifier faceTex = corruptedFace ? CORRUPTED_FACE_TEXTURE : CLEAN_FACE_TEXTURE;
        context.getMatrices().push();
        context.getMatrices().translate(sx + 1.0F, sy + 1.0F, 0.0F);
        context.getMatrices().scale(10.0F / 16.0F, 10.0F / 16.0F, 1.0F);
        context.drawTexture(
                RenderLayer::getGuiTextured,
                faceTex,
                0,
                0,
                16.0F,
                16.0F,
                16,
                16,
                128,
                128,
                0xFFFFFFFF
        );
        context.getMatrices().pop();
    }

    private static void renderFloatingShards(
            DrawContext context,
            int barX,
            int barY,
            int barW,
            int barH,
            float currentPercent,
            int phase,
            boolean isGlitching,
            float glitchStrength,
            int seed,
            int subFrame,
            long nowMs
    ) {
        // 1-2 chispas sutiles en la punta de vida incluso en reposo
        int tipX = barX + 1 + Math.round((barW - 2) * currentPercent);
        int pulseTick = (int) (nowMs / 95L);
        for (int i = 0; i < 2; i++) {
            int h = glitchHash(pulseTick, i, 210 + phase);
            int sx = tipX + Math.floorMod(h, 7) - 3;
            int sy = barY - 2 + Math.floorMod(h >>> 4, barH + 4);
            int sw = 2 + Math.floorMod(h >>> 8, 3);
            int col = (i == 0)
                    ? (phase >= 3 ? 0xCCFFD859 : 0xCC00F5FF)
                    : 0xAAD400FF;
            context.fill(sx, sy, sx + sw, sy + 1, col);
        }

        if (!isGlitching) {
            return;
        }

        int count = 6 + Math.round(glitchStrength * 6.0F);
        for (int i = 0; i < count; i++) {
            int h = glitchHash(seed, subFrame, 240 + i);
            int sx = barX - 20 + Math.floorMod(h, barW + 40);
            int sy = barY - 4 + Math.floorMod(h >>> 6, barH + 8);
            int sw = 3 + Math.floorMod(h >>> 12, 12);
            int sh = ((h & 15) < 3) ? 2 : 1;
            int col = switch (Math.floorMod(h >>> 16, 4)) {
                case 0 -> 0xE600F5FF;
                case 1 -> 0xE6D400FF;
                case 2 -> 0xEEFFFFFF;
                default -> 0xEE070310;
            };
            context.fill(sx, sy, sx + sw, sy + sh, col);
        }
    }

    private static void renderGlitchedTitle(
            DrawContext context,
            TextRenderer textRenderer,
            String baseName,
            int centerX,
            int titleY,
            int phase,
            boolean isGlitching,
            int seed,
            int subFrame
    ) {
        String displayCore = baseName;
        int jitterX = 0;
        int jitterY = 0;

        if (isGlitching) {
            displayCore = corruptTitleChars(baseName, seed, subFrame);
            int h = glitchHash(seed, subFrame, 300);
            jitterX = ((h & 3) == 0) ? 0 : (((h & 1) == 0) ? 1 : -1);
            jitterY = ((h & 7) == 0) ? -1 : 0;
        }

        String framed = "\u00AB " + displayCore + " \u00BB";
        int textW = textRenderer.getWidth(framed);
        int textX = centerX - (textW / 2) + jitterX;
        int textY = titleY + jitterY;

        // Píldora oscura sutil para garantizar lectura nítida sobre cualquier fondo
        context.fill(textX - 4, textY - 1, textX + textW + 4, textY + 9, 0x8806030D);

        if (isGlitching) {
            int ghostOffset = 1 + (Math.floorMod(glitchHash(seed, subFrame, 305), 2));
            context.drawText(textRenderer, framed, textX - ghostOffset, textY, 0xAA00F5FF, false);
            context.drawText(textRenderer, framed, textX + ghostOffset, textY, 0xAAD400FF, false);
        }

        int mainColor = switch (phase) {
            case 3 -> (isGlitching && (subFrame & 1) == 0) ? 0xFF00F5FF : 0xFFFFD859;
            case 2 -> (isGlitching && (subFrame & 1) == 0) ? 0xFF00F5FF : 0xFFE5B8FF;
            default -> (isGlitching && (subFrame & 1) == 0) ? 0xFFFFFFFF : 0xFFE8FAFE;
        };

        context.drawTextWithShadow(textRenderer, framed, textX, textY, mainColor);
    }

    private static String corruptTitleChars(String raw, int seed, int subFrame) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        char[] chars = raw.toCharArray();
        int corruptCount = 1 + Math.floorMod(glitchHash(seed, subFrame, 320), 3);
        for (int i = 0; i < corruptCount; i++) {
            int idx = Math.floorMod(glitchHash(seed, subFrame, 330 + i), chars.length);
            if (!Character.isWhitespace(chars[idx])) {
                int glyphIdx = Math.floorMod(glitchHash(seed, subFrame, 350 + i), GLITCH_GLYPHS.length);
                chars[idx] = GLITCH_GLYPHS[glyphIdx];
            }
        }
        return new String(chars);
    }

    private static int phasePrimaryBorder(int phase) {
        return switch (phase) {
            case 3 -> 0xFFF5B942;
            case 2 -> 0xFFB829FF;
            default -> 0xFF00F5FF;
        };
    }

    private static int phaseSecondaryAccent(int phase) {
        return switch (phase) {
            case 3 -> 0xFF00F5FF;
            case 2 -> 0xFF00F5FF;
            default -> 0xFF8C00FF;
        };
    }

    private static int samplePhaseFillColor(
            int phase,
            float t,
            long nowMs,
            boolean isGlitching,
            boolean invertFlash,
            int seed,
            int subFrame,
            int segIndex
    ) {
        if (invertFlash) {
            int roll = Math.floorMod(glitchHash(seed, subFrame, 140 + segIndex), 3);
            return switch (roll) {
                case 0 -> 0xFF00F5FF;
                case 1 -> 0xFFD400FF;
                default -> 0xFF06030D;
            };
        }

        if (phase >= 3) {
            // Dorado Reynosa entrelazado con chispas cian/moradas animadas
            int waveSlot = (int) ((nowMs / 110L) + segIndex);
            if ((isGlitching && Math.floorMod(glitchHash(seed, subFrame, 150 + segIndex), 5) == 0)
                    || (!isGlitching && Math.floorMod(waveSlot, 13) == 0)) {
                return (segIndex % 2 == 0) ? 0xFF00F5FF : 0xFFB829FF;
            }
            return lerpRgb(0xFFB86B0B, 0xFFFFD859, t);
        }

        if (phase == 2) {
            // Morado Astralita -> Magenta Neón -> Cian eléctrico en la punta
            if (t < 0.58F) {
                return lerpRgb(0xFF520DC4, 0xFFD400FF, t / 0.58F);
            }
            return lerpRgb(0xFFD400FF, 0xFF00F5FF, (t - 0.58F) / 0.42F);
        }

        // Fase 1: Violeta Profundo -> Cian Eléctrico -> Blanco Hielo
        if (t < 0.65F) {
            return lerpRgb(0xFF6E0FD1, 0xFF0AF2F2, t / 0.65F);
        }
        return lerpRgb(0xFF0AF2F2, 0xFFE8FAFE, (t - 0.65F) / 0.35F);
    }

    private static int lerpRgb(int argbA, int argbB, float t) {
        float clamped = MathHelper.clamp(t, 0.0F, 1.0F);
        int rA = (argbA >> 16) & 0xFF;
        int gA = (argbA >> 8) & 0xFF;
        int bA = argbA & 0xFF;
        int rB = (argbB >> 16) & 0xFF;
        int gB = (argbB >> 8) & 0xFF;
        int bB = argbB & 0xFF;
        int r = Math.round(MathHelper.lerp(clamped, rA, rB));
        int g = Math.round(MathHelper.lerp(clamped, gA, gB));
        int b = Math.round(MathHelper.lerp(clamped, bA, bB));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static int brightenColor(int argb, float amount) {
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        int nr = Math.min(255, Math.round(r + (255 - r) * amount));
        int ng = Math.min(255, Math.round(g + (255 - g) * amount));
        int nb = Math.min(255, Math.round(b + (255 - b) * amount));
        return (argb & 0xFF000000) | (nr << 16) | (ng << 8) | nb;
    }

    private static int darkenColor(int argb, float amount) {
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        float factor = MathHelper.clamp(1.0F - amount, 0.0F, 1.0F);
        int nr = Math.round(r * factor);
        int ng = Math.round(g * factor);
        int nb = Math.round(b * factor);
        return (argb & 0xFF000000) | (nr << 16) | (ng << 8) | nb;
    }

    private static int glitchHash(int seed, int subFrame, int salt) {
        int h = (seed * 0x9E3779B9) ^ (subFrame * 0x85EBCA6B) ^ (salt * 0xC2B2AE35);
        h ^= (h >>> 16);
        h *= 0x7FEB352D;
        h ^= (h >>> 15);
        h *= 0x846CA68B;
        h ^= (h >>> 16);
        return h;
    }
}
