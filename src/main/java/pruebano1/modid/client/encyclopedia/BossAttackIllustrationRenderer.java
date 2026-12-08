package pruebano1.modid.client.encyclopedia;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;
import pruebano1.modid.client.encyclopedia.BossGuideData.AttackAnimationKind;

/** Renderiza mini historias animadas claras en 3 actos con dibujos reconocibles y alto rendimiento. */
public final class BossAttackIllustrationRenderer {

    private static final int BOSS_GOLD = 0xFFFFD166;
    private static final int PLAYER_SHIRT = 0xFF28A854;
    private static final int PLAYER_SKIN = 0xFFF3C6A5;
    private static final int PLAYER_PANTS = 0xFF1E3A8A;
    private static final int DANGER_FILL = 0x48EF4444;
    private static final int DANGER_LINE = 0xFFFF5959;
    private static final int SAFE_FILL = 0x3A22C55E;
    private static final int SAFE_LINE = 0xFF6EFF9A;
    private static final int WATER_BRIGHT = 0xFF38BDF8;
    private static final int WATER_LIGHT = 0xFFBAE6FD;

    private static final int CIRCLE_SEGMENTS = 32;
    private static final float[] UNIT_COS = new float[CIRCLE_SEGMENTS];
    private static final float[] UNIT_SIN = new float[CIRCLE_SEGMENTS];
    private static final int CHORD_STEPS = 32;
    private static final float[] DISC_CHORD = new float[CHORD_STEPS + 1];

    private record StepCaption(String notice, String action, String safe) {
    }

    private static final StepCaption[] CAPTIONS = new StepCaption[AttackAnimationKind.values().length];

    static {
        for (int i = 0; i < CIRCLE_SEGMENTS; i++) {
            float angle = (MathHelper.TAU * i) / CIRCLE_SEGMENTS;
            UNIT_COS[i] = MathHelper.cos(angle);
            UNIT_SIN[i] = MathHelper.sin(angle);
        }
        for (int i = 0; i <= CHORD_STEPS; i++) {
            float ratio = i / (float) CHORD_STEPS;
            DISC_CHORD[i] = (float) Math.sqrt(Math.max(0.0F, 1.0F - ratio * ratio));
        }

        register(AttackAnimationKind.PI_DIDI_OIL_THROW, "Alza botella en la mano", "Escóndete detrás de la pared", "La botella choca en la pared");
        register(AttackAnimationKind.PI_DIDI_MONEY_SONIC, "Junta billetes sobre su cabeza", "Levanta tu escudo mirando al jefe", "Tu escudo frena todo el golpe");
        register(AttackAnimationKind.JEFRI_SUMMON_FLOAT, "Sube al aire y llama niños", "Toma distancia y vence niños", "Dispárale flechas arriba");
        register(AttackAnimationKind.JEFRI_KOTEX_RAIN, "Aparecen carriles en el cielo", "Muévete al carril verde libre", "Las toallas caen sin tocarte");
        register(AttackAnimationKind.JEFRI_TELEKINESIS_SLAM, "Te levanta alto hacia el cielo", "Pon agua azul abajo antes de caer", "Caes sano en el charco de agua");
        register(AttackAnimationKind.JOSE_ZOMBIE_WAVE, "Llama varios zombies rápidos", "Camina atrás para juntarlos", "Los vences frente a ti con espada");
        register(AttackAnimationKind.JOSE_DIALECTO_PUSH, "Sube alto flotando contigo", "Prepara agua abajo en lugar libre", "Te empuja y caes sobre el agua");
        register(AttackAnimationKind.JOSE_ICE_VOLLEY, "Prepara varias bolas de hielo", "Camina de lado o usa escudo", "Las bolas pasan de largo");
        register(AttackAnimationKind.JOSE_GIANT_ICE_AURA, "Junta una bola gigante arriba", "Corre hacia un lado sin escudo", "La bola explota lejos de ti");
        register(AttackAnimationKind.CHARLIE_WEAPON_RING, "Ocho armas giran alrededor", "Corre dando vueltas sin parar", "Pégale cuando paren de disparar");
        register(AttackAnimationKind.CHARLIE_TELEKINESIS, "Te sube poco y salen niños", "Saca tu espada al bajar", "Vence rápido a todos los niños");
        register(AttackAnimationKind.CHARLIE_TRUMP_SHIELD, "Sale Trump y Charlie tiene escudo", "No pegues a Charlie, ve por Trump", "Al vencer a Trump se va el escudo");
        register(AttackAnimationKind.TRUMP_BORDER_WALL, "Marca línea dorada en el suelo", "Rodéala por una orilla", "Sube pared y quedas del otro lado");
        register(AttackAnimationKind.TRUMP_LASER_STRIKE, "Círculos rojos bajo tus pies", "Corre fuera de los círculos", "Explotan donde estabas antes");
        register(AttackAnimationKind.TRUMP_TARIFF_DEBUFF, "Lanza bolas doradas que siguen", "Escóndete detrás de una pared", "Las bolas chocan en la pared");
        register(AttackAnimationKind.AMLO_MASACRES_RIFT, "Pinta círculo rojo en el piso", "Sal corriendo del círculo rojo", "Los cohetes caen lejos de ti");
        register(AttackAnimationKind.AMLO_ABRAZOS_PULL, "Abre brazos para jalar al frente", "Quítate a un lado de su frente", "Abraza el aire y le pegas atrás");
        register(AttackAnimationKind.AMLO_BECAS_CARDS, "Prepara tarjetas que frenan", "Tápate detrás de una columna", "La columna detiene las tarjetas");
        register(AttackAnimationKind.AMLO_DESPENSA_DROP, "Sube una caja gigante arriba", "Corre a un lado fuera del círculo", "La caja aplasta el círculo vacío");
        register(AttackAnimationKind.CLAUDIA_SONIC_POINT, "Apunta línea roja hacia ti", "Quítate de lado lejos de la pared", "El rayo choca contra la pared");
        register(AttackAnimationKind.CLAUDIA_CARPETA_SLAM, "Tira balones y alza carpeta", "Aléjate y prepárate para saltar", "Saltas por encima de la onda baja");
        register(AttackAnimationKind.CLAUDIA_VORTEX_LEVITATE, "Te levanta y llama guardias", "Pon agua abajo antes de caer", "Caes sano y pegas con espada");
        register(AttackAnimationKind.CLAUDIA_CARD_FAN, "Avienta tarjetas con espacios", "Aléjate para ver los huecos", "Cruzas entre las tarjetas sin daño");
        register(AttackAnimationKind.CLAUDIA_GROUND_SEALS, "Pinta círculos bajo tus pies", "Sal caminando del círculo", "El chorro sube fuera de ti");
        register(AttackAnimationKind.CLAUDIA_FLASH_STEP, "Aparece de golpe a tu lado", "Corre atrás y baja tu escudo", "Su giro falla sin romper escudo");
        register(AttackAnimationKind.NINA_SOCCER_SHOTS, "Patea balones rápidos hacia ti", "Tapa con escudo o ve en diagonal", "El balón rebota en tu escudo");
        register(AttackAnimationKind.DEBANI_WHIRLPOOL, "Hace remolino que jala 4s", "Nada hacia afuera en diagonal", "El remolino explota lejos de ti");
        register(AttackAnimationKind.DEBANI_HYDRO_DASH, "Apunta línea azul antes de lanzarse", "Nada arriba o abajo de la línea", "Pasa de largo sin tocarte");
        register(AttackAnimationKind.DEBANI_WATER_BOLTS, "Dispara bolas de agua oscura", "Sube o baja buscando huecos", "Cruzas limpio y cuidas tu aire");
        register(AttackAnimationKind.DEBANI_GEYSER_ERUPTION, "Pone círculos con burbujas abajo", "Sal del círculo o nada más arriba", "Los chorros suben lejos de ti");
        register(AttackAnimationKind.DEBANI_SONAR_PULSE, "Carga luz brillante en el pecho", "Nada más arriba o más abajo", "Rayo y anillo pasan debajo tuyo");
        register(AttackAnimationKind.DEBANI_ABYSSAL_AMBUSH, "Desaparece y sale atrás de ti", "Nada atrás y NO pongas escudo", "Su giro no toca ni rompe escudo");
        register(AttackAnimationKind.DEBANI_ABYSSAL_BLACKOUT, "Oscurece el agua y saca ayudantes", "Sigue los brillos azules y morados", "Vence ayudantes y sigues peleando");
        register(AttackAnimationKind.ANTI_GLITCH_CLONES, "Pone escudo y saca copias", "Separa y vence todas las copias", "Sin copias se apaga su escudo");
        register(AttackAnimationKind.ANTI_BLINK_STRIKE, "Desaparece en chispas azules", "Salta o corre a un costado", "Su corte falla en el aire");
        register(AttackAnimationKind.ANTI_GLITCH_BARRAGE, "Dispara bolas brillantes seguidas", "Muévete de lado a lado sin parar", "Cruzas por los huecos con arco");
        register(AttackAnimationKind.ANTI_VOID_VORTEX, "Anillo azul que te jala adentro", "Corre fuera del anillo azul", "Tajos y 8 bolas pasan lejos");
        register(AttackAnimationKind.ANTI_PHANTOM_AMBUSH, "Tres copias moradas y una dorada", "Corre directo a la copia dorada", "Golpeas al dorado y apagas rayos");
        register(AttackAnimationKind.ANTI_GIANT_SLAM, "Alza brazos antes de pisar fuerte", "Mira la onda azul en el piso", "Saltas limpio por encima de ella");
        register(AttackAnimationKind.ANTI_ERROR_PILLARS, "Cuadros brillantes bajo tus pies", "Sal caminando del cuadro brillante", "Las columnas suben en el cuadro");
        register(AttackAnimationKind.ANTI_COLOSSAL_CRUSH, "Dos manos gigantes marcan el piso", "Corre fuera de las dos sombras", "Las manos aplastan el piso vacío");
        register(AttackAnimationKind.ANTI_COLOSSAL_GRAB, "Mano gigante te agarra en el aire", "Pulsa Espacio o disparo amigo", "La mano se abre y caes despacio");
        register(AttackAnimationKind.ANTI_CHROMATIC_LASER, "Carga luz rosa pegada al piso", "El rayo barre bajo, salta alto", "Pasas encima del rayo sin daño");
        register(AttackAnimationKind.ANTI_METEOR_RINGS, "Círculo rojo y meteoro arriba", "Sal del círculo y salta la onda", "Meteoro y onda pasan sin tocarte");
        register(AttackAnimationKind.ANTI_CORRUPT_GAZE, "Sale un ojo rojo brillante arriba", "Date la vuelta dándole la espalda", "No lo miras y quedas a salvo");
        register(AttackAnimationKind.ANTI_DATA_TETHER, "Cuerda azul une a dos amigos", "Acércate a menos de 7 bloques", "La cuerda sigue azul sin explotar");
        register(AttackAnimationKind.ANTI_DATA_VIRUS, "Bomba de tiempo y anillo dorado", "Corre dentro del anillo dorado", "Limpia bomba y daña al jefe");
        register(AttackAnimationKind.ANTI_PHASE3_RANGED, "Coloso gigante en la orilla", "Quédate lejos en el centro", "Flechas directas a su cabeza");
        register(AttackAnimationKind.GLITCH_FIST_SLAM, "Cuadro morado bajo tus pies", "Corre fuera del cuadro", "El puño golpea el piso vacío");
        register(AttackAnimationKind.GLITCH_DATA_VIRUS, "Brillas y sale anillo dorado", "Corre dentro del anillo dorado", "Se limpia el virus sin explotar");
        register(AttackAnimationKind.GLITCH_SKY_LASER, "El círculo sigue tus pasos", "Se fija, sal rápido de ahí", "El rayo cae lejos de ti");
    }

    private static void register(AttackAnimationKind kind, String notice, String action, String safe) {
        CAPTIONS[kind.ordinal()] = new StepCaption(notice, action, safe);
    }

    private record ArenaBounds(int ax, int ay, int aw, int ah) {
        float maxCircleRadius() {
            return Math.min(this.aw * 0.24F, this.ah * 0.37F);
        }
    }

    private BossAttackIllustrationRenderer() {
    }

    public static void drawDynamicAttackIllustration(
            DrawContext context,
            TextRenderer textRenderer,
            int x,
            int y,
            int w,
            int h,
            AttackAnimationKind kind,
            String defenseTag,
            int accentColor,
            float animTimeSec
    ) {
        EncyclopediaTheme.drawDarkShowcaseAlcove(context, x, y, w, h, accentColor);
        if (w <= 18 || h <= 34) {
            return;
        }

        int ix = x + 3;
        int iy = y + 3;
        int iw = w - 6;
        int ih = h - 6;

        context.enableScissor(ix, iy, ix + iw, iy + ih);
        try {
            drawArenaBackground(context, ix, iy, iw, ih, kind);

            float cycle = (animTimeSec % 6.0F) / 6.0F;
            int stepIdx = cycle < 0.32F ? 0 : (cycle < 0.66F ? 1 : 2);
            int topBarH = 14;
            int botBarH = 15;
            int ax = ix;
            int ay = iy + topBarH;
            int aw = iw;
            int ah = Math.max(28, ih - topBarH - botBarH);

            ArenaBounds bounds = new ArenaBounds(ax, ay, aw, ah);
            if (kind.name().startsWith("DEBANI_")) {
                drawUnderwaterBubbles(context, bounds, cycle);
            }
            renderDiagram(context, textRenderer, bounds, kind, cycle, stepIdx);

            drawTopLegendBar(context, textRenderer, ix, iy, iw, topBarH, defenseTag);
            StepCaption sc = CAPTIONS[kind.ordinal()];
            String botText = switch (stepIdx) {
                case 0 -> sc.notice();
                case 1 -> sc.action();
                default -> sc.safe();
            };
            drawBottomPhaseBar(context, textRenderer, ix, iy + ih - botBarH, iw, botBarH, stepIdx, botText, cycle, accentColor);
        } finally {
            context.disableScissor();
        }
    }

    private static void drawArenaBackground(DrawContext ctx, int ix, int iy, int iw, int ih, AttackAnimationKind kind) {
        String n = kind.name();
        boolean underwater = n.startsWith("DEBANI_");
        boolean anti = n.startsWith("ANTI_") || n.startsWith("GLITCH_");
        int top = underwater ? 0xFF071A29 : (anti ? 0xFF140B22 : 0xFF19100A);
        int bot = underwater ? 0xFF050F18 : (anti ? 0xFF080511 : 0xFF23160E);
        int grid = underwater ? 0x1A38BDF8 : (anti ? 0x1AA855F7 : 0x179C734B);
        ctx.fillGradient(ix, iy, ix + iw, iy + ih, top, bot);
        for (int gx = ix + 24; gx < ix + iw; gx += 24) {
            ctx.fill(gx, iy, gx + 1, iy + ih, grid);
        }
        for (int gy = iy + 24; gy < iy + ih; gy += 24) {
            ctx.fill(ix, gy, ix + iw, gy + 1, grid);
        }
    }

    private static void drawUnderwaterBubbles(DrawContext ctx, ArenaBounds b, float cycle) {
        for (int i = 0; i < 4; i++) {
            float bx = b.ax() + b.aw() * (0.12F + i * 0.25F);
            float t = (cycle + i * 0.23F) % 1.0F;
            float by = b.ay() + b.ah() - 8.0F - t * (b.ah() - 16.0F);
            int ix = Math.round(bx);
            int iy = Math.round(by);
            ctx.drawBorder(ix - 2, iy - 2, 4, 4, 0x55BAE6FD);
        }
    }

    private static void drawTopLegendBar(DrawContext ctx, TextRenderer tr, int ix, int iy, int iw, int h, String defenseTag) {
        ctx.fill(ix, iy, ix + iw, iy + h, 0xDC0A0604);
        ctx.fill(ix, iy + h - 1, ix + iw, iy + h, 0x38FFE588);

        int tagPillW = 0;
        if (defenseTag != null && !defenseTag.isEmpty() && iw > 120) {
            float tagScale = 0.72F;
            int rawW = tr.getWidth(defenseTag);
            int pillW = Math.min(iw / 2, Math.round(rawW * tagScale) + 10);
            int pillX = ix + iw - pillW - 3;
            int pillY = iy + 2;
            int pillH = h - 4;
            ctx.fill(pillX, pillY, pillX + pillW, pillY + pillH, 0xFF0D4A27);
            ctx.drawBorder(pillX, pillY, pillW, pillH, SAFE_LINE);
            float fitScale = Math.min(tagScale, (pillW - 6.0F) / Math.max(1, rawW));
            EncyclopediaTheme.drawCenteredScaledText(ctx, tr, defenseTag, pillX + pillW / 2.0F, pillY + 2.0F, fitScale, 0xFFFFFFFF, false);
            tagPillW = pillW + 6;
        }

        int legendAvail = iw - tagPillW - 8;
        int curX = ix + 5;
        int cy = iy + 4;
        curX = drawLegendSwatch(ctx, tr, curX, cy, BOSS_GOLD, "Jefe", legendAvail);
        if (curX - ix < legendAvail - 24) {
            curX = drawLegendSwatch(ctx, tr, curX + 4, cy, DANGER_LINE, "Peligro", legendAvail - (curX - ix));
        }
        if (curX - ix < legendAvail - 24) {
            drawLegendSwatch(ctx, tr, curX + 4, cy, PLAYER_SHIRT, "Tu ruta", legendAvail - (curX - ix));
        }
    }

    private static int drawLegendSwatch(DrawContext ctx, TextRenderer tr, int x, int y, int swatchColor, String label, int maxAvail) {
        float scale = 0.72F;
        int labelW = Math.round(tr.getWidth(label) * scale);
        int needed = 7 + labelW + 2;
        if (needed > maxAvail) {
            return x + maxAvail;
        }
        ctx.fill(x, y + 1, x + 5, y + 6, swatchColor);
        EncyclopediaTheme.drawScaledText(ctx, tr, label, x + 7.0F, y, scale, EncyclopediaTheme.CREAM_SECONDARY, false);
        return x + needed;
    }

    private static void drawBottomPhaseBar(
            DrawContext ctx, TextRenderer tr,
            int ix, int iy, int iw, int h,
            int stepIdx, String text, float cycle, int accent
    ) {
        ctx.fill(ix, iy, ix + iw, iy + h, 0xE60A0503);
        ctx.fill(ix, iy, ix + iw, iy + 1, 0x33B59366);

        String phaseLabel = switch (stepIdx) {
            case 0 -> "1. Aviso";
            case 1 -> "2. Haz esto";
            default -> "3. A salvo";
        };
        int chipBg = switch (stepIdx) {
            case 0 -> 0xCC92400E;
            case 1 -> 0xCC166534;
            default -> 0xCC065F46;
        };
        int chipBorder = switch (stepIdx) {
            case 0 -> BOSS_GOLD;
            case 1 -> SAFE_LINE;
            default -> WATER_LIGHT;
        };

        float chipScale = 0.72F;
        int chipW = Math.min(62, Math.round(tr.getWidth(phaseLabel) * chipScale) + 8);
        int chipX = ix + 3;
        int chipY = iy + 2;
        int chipH = h - 5;
        ctx.fill(chipX, chipY, chipX + chipW, chipY + chipH, chipBg);
        ctx.drawBorder(chipX, chipY, chipW, chipH, chipBorder);
        EncyclopediaTheme.drawCenteredScaledText(ctx, tr, phaseLabel, chipX + chipW / 2.0F, chipY + 2.0F, chipScale, 0xFFFFFFFF, false);

        int textStartX = chipX + chipW + 5;
        int textAreaW = Math.max(16, (ix + iw - 4) - textStartX);
        float naturalW = Math.max(1, tr.getWidth(text));
        float scale = MathHelper.clamp(textAreaW / naturalW, 0.66F, 0.80F);
        String fitted = text;
        if (naturalW * scale > textAreaW) {
            int trimTarget = Math.max(8, Math.round(textAreaW / scale) - 6);
            fitted = tr.trimToWidth(text, trimTarget) + "..";
        }
        EncyclopediaTheme.drawScaledText(ctx, tr, fitted, textStartX, iy + 3.0F, scale, EncyclopediaTheme.GOLD_BRIGHT, false);

        ctx.fill(ix, iy + h - 2, ix + iw, iy + h, 0x33000000);
        ctx.fill(ix, iy + h - 2, ix + Math.max(2, Math.round(iw * cycle)), iy + h, accent);
    }

    private static void renderDiagram(
            DrawContext ctx, TextRenderer tr,
            ArenaBounds b,
            AttackAnimationKind kind, float cycle, int stepIdx
    ) {
        int ax = b.ax();
        int ay = b.ay();
        int aw = b.aw();
        int ah = b.ah();
        float cx = ax + aw * 0.50F;
        float cy = ay + ah * 0.52F;
        float leftBossX = ax + aw * 0.16F;
        float rightPlayerX = ax + aw * 0.80F;
        float maxAoER = b.maxCircleRadius();

        // Acto 1: quieto mostrando aviso (0..0.32), Acto 2: jugador defiende (0.32..0.66), Acto 3: ataque falla (0.66..1.0)
        float act2 = MathHelper.clamp((cycle - 0.32F) / 0.34F, 0.0F, 1.0F);
        float act3 = MathHelper.clamp((cycle - 0.66F) / 0.34F, 0.0F, 1.0F);
        boolean safeNow = stepIdx == 2;

        switch (kind) {
            case PI_DIDI_OIL_THROW -> {
                float wallX = ax + aw * 0.48F;
                boolean armsUp = stepIdx <= 1;
                drawBoss(ctx, leftBossX, cy, 0xFFE6AF35, true, armsUp);
                if (stepIdx == 0) {
                    drawBottle(ctx, leftBossX + 7, cy - 12);
                }
                drawBrickWall(ctx, wallX, cy, 12, Math.round(ah * 0.60F));

                float startX = ax + aw * 0.78F;
                float startY = ay + ah * 0.72F;
                float safeX = wallX + 18.0F;
                float safeY = cy;
                drawOriginOutline(ctx, startX, startY);
                drawArrow(ctx, startX, startY, safeX, safeY, SAFE_LINE);

                float px = MathHelper.lerp(act2, startX, safeX);
                float py = MathHelper.lerp(act2, startY, safeY);
                drawPlayer(ctx, px, py, false, false, safeNow);

                if (stepIdx == 2) {
                    float bx = MathHelper.lerp(Math.min(1.0F, act3 * 1.4F), leftBossX + 8, wallX - 7);
                    drawBottle(ctx, bx, cy - MathHelper.sin(Math.min(1.0F, act3 * 1.4F) * (float) Math.PI) * 10.0F);
                    if (act3 > 0.70F) {
                        drawExplosion(ctx, wallX - 7, cy, (act3 - 0.70F) / 0.30F, 0xFFFACC15);
                    }
                }
            }
            case PI_DIDI_MONEY_SONIC -> {
                drawBoss(ctx, leftBossX, cy + 4, 0xFF28A854, true, stepIdx <= 1);
                if (stepIdx <= 1) {
                    drawMoneyStack(ctx, leftBossX, cy - 15);
                    drawCircleOutline(ctx, leftBossX, cy - 15, 7.0F + (1.0F - act2) * 5.0F, 0xFF6EFF9A);
                }
                float px = ax + aw * 0.68F;
                boolean shieldUp = stepIdx >= 1;
                drawPlayer(ctx, px, cy + 4, false, shieldUp, safeNow);

                if (stepIdx == 0) {
                    drawDashedLine(ctx, leftBossX + 10, cy + 2, px - 10, cy + 2, 0x88FFE588);
                } else if (stepIdx == 2) {
                    float beamEnd = MathHelper.lerp(Math.min(1.0F, act3 * 1.5F), leftBossX + 10, px - 8);
                    ctx.fill(Math.round(leftBossX + 10), Math.round(cy - 1), Math.round(beamEnd), Math.round(cy + 5), 0xBB6EFF9A);
                    ctx.fill(Math.round(leftBossX + 10), Math.round(cy + 1), Math.round(beamEnd), Math.round(cy + 3), 0xFFFFFFFF);
                    if (act3 > 0.65F) {
                        drawCircleOutline(ctx, px - 8, cy + 2, 5.0F + (act3 - 0.65F) * 16.0F, SAFE_LINE);
                    }
                }
            }
            case JEFRI_SUMMON_FLOAT -> {
                drawSideFloor(ctx, ax, ay, aw, ah);
                float floorY = ay + ah - 15.0F;
                float lift = stepIdx == 0 ? act2 : 1.0F;
                float floatT = stepIdx == 0 ? (cycle / 0.32F) : 1.0F;
                float by = MathHelper.lerp(floatT, floorY, ay + ah * 0.28F);
                drawBoss(ctx, ax + aw * 0.26F, by, 0xFF4BB58A, true, true);

                if (stepIdx >= 1) {
                    for (int i = 0; i < 3; i++) {
                        float mx = MathHelper.lerp(act2, ax + aw * (0.20F + i * 0.08F), ax + aw * (0.34F + i * 0.09F));
                        drawMiniEnemy(ctx, mx, floorY + 2.0F, 0xFFF97316);
                    }
                }
                float px = MathHelper.lerp(act2, ax + aw * 0.56F, rightPlayerX);
                drawOriginOutline(ctx, ax + aw * 0.56F, floorY);
                drawArrow(ctx, ax + aw * 0.56F, floorY, rightPlayerX, floorY, SAFE_LINE);
                drawPlayer(ctx, px, floorY, false, false, safeNow);
                if (stepIdx == 2) {
                    float arrowX = MathHelper.lerp(act3, rightPlayerX - 6, ax + aw * 0.29F);
                    float arrowY = MathHelper.lerp(act3, floorY - 4, by);
                    drawDashedLine(ctx, rightPlayerX - 6, floorY - 4, arrowX, arrowY, SAFE_LINE);
                    drawFilledDisc(ctx, arrowX, arrowY, 2.2F, 0xFFFFFFFF);
                }
            }
            case JEFRI_KOTEX_RAIN -> {
                drawSideFloor(ctx, ax, ay, aw, ah);
                float floorP = ay + ah - 15.0F;
                float safeColX = ax + aw * (0.14F + 3 * 0.18F);
                float startColX = ax + aw * (0.14F + 2 * 0.18F);

                for (int c = 0; c < 5; c++) {
                    float kx = ax + aw * (0.14F + c * 0.18F);
                    if (c == 3) {
                        ctx.fill(Math.round(kx) - 9, ay + 3, Math.round(kx) + 9, ay + ah - 7, SAFE_FILL);
                        ctx.drawBorder(Math.round(kx) - 9, ay + 3, 18, ah - 10, SAFE_LINE);
                    } else {
                        ctx.fill(Math.round(kx) - 8, ay + 3, Math.round(kx) + 8, ay + ah - 7, 0x26FF5959);
                        float dropY = stepIdx < 2
                                ? ay + 8.0F
                                : MathHelper.lerp(act3, ay + 8.0F, floorP + 2.0F);
                        ctx.fill(Math.round(kx) - 5, Math.round(dropY) - 2, Math.round(kx) + 5, Math.round(dropY) + 2, 0xFFFFFFFF);
                        ctx.fill(Math.round(kx) - 2, Math.round(dropY) - 1, Math.round(kx) + 2, Math.round(dropY) + 1, DANGER_LINE);
                    }
                }
                drawOriginOutline(ctx, startColX, floorP);
                drawArrow(ctx, startColX, floorP, safeColX, floorP, SAFE_LINE);
                drawPlayer(ctx, MathHelper.lerp(act2, startColX, safeColX), floorP, true, false, safeNow);
            }
            case JEFRI_TELEKINESIS_SLAM -> {
                drawSideFloor(ctx, ax, ay, aw, ah);
                float floorP = ay + ah - 15.0F;
                drawBoss(ctx, ax + aw * 0.22F, floorP, 0xFF9D1EFF, true, stepIdx == 0);
                float px = ax + aw * 0.72F;
                float py;
                if (stepIdx == 0) {
                    py = MathHelper.lerp(cycle / 0.32F, floorP, ay + ah * 0.20F);
                } else if (stepIdx == 1) {
                    py = MathHelper.lerp(act2, ay + ah * 0.20F, floorP - 6.0F);
                    drawWaterSplash(ctx, px, ay + ah - 7);
                } else {
                    py = floorP;
                    drawWaterSplash(ctx, px, ay + ah - 7);
                }
                drawPlayer(ctx, px, py, false, false, safeNow);
            }
            case JOSE_ZOMBIE_WAVE -> {
                drawBoss(ctx, leftBossX, cy, 0xFF38BDF8, true, stepIdx == 0);
                float zSpread = stepIdx == 0 ? 0.0F : (stepIdx == 1 ? act2 : 1.0F);
                for (int i = 0; i < 4; i++) {
                    float zx = MathHelper.lerp(zSpread, ax + aw * 0.30F, ax + aw * 0.50F);
                    float zy = ay + ah * (0.24F + i * 0.17F);
                    drawMiniEnemy(ctx, zx, zy, 0xFF4ADE80);
                }
                float startX = ax + aw * 0.62F;
                float safeX = ax + aw * 0.84F;
                drawOriginOutline(ctx, startX, cy);
                drawArrow(ctx, startX, cy, safeX, cy, SAFE_LINE);
                drawPlayer(ctx, MathHelper.lerp(act2, startX, safeX), cy, false, false, safeNow);
                if (stepIdx == 2) {
                    drawArcSlash(ctx, safeX - 10, cy, WATER_LIGHT);
                }
            }
            case JOSE_DIALECTO_PUSH -> {
                drawSideFloor(ctx, ax, ay, aw, ah);
                float floorP = ay + ah - 15.0F;
                float bx = ax + aw * 0.26F;
                float startX = ax + aw * 0.44F;
                float safeX = ax + aw * 0.80F;
                float climbT = stepIdx == 0 ? (cycle / 0.32F) : (stepIdx == 1 ? 1.0F : 1.0F - act3);
                float highY = ay + ah * 0.26F;
                float by = MathHelper.lerp(climbT, floorP, highY);
                drawBoss(ctx, bx, by, 0xFF38BDF8, true, stepIdx == 1);

                float px;
                float py;
                if (stepIdx == 0) {
                    px = startX;
                    py = MathHelper.lerp(climbT, floorP, highY);
                } else if (stepIdx == 1) {
                    px = MathHelper.lerp(act2, startX, safeX);
                    py = MathHelper.lerp(act2, highY, floorP - 10.0F);
                    drawCircleOutline(ctx, bx + 12, highY, 8.0F + act2 * 14.0F, WATER_LIGHT);
                    drawWaterSplash(ctx, safeX, ay + ah - 7);
                } else {
                    px = safeX;
                    py = floorP;
                    drawWaterSplash(ctx, safeX, ay + ah - 7);
                }
                drawPlayer(ctx, px, py, false, false, safeNow);
            }
            case JOSE_ICE_VOLLEY -> {
                drawBoss(ctx, leftBossX, cy, 0xFF60A5FA, true, true);
                float startY = cy + 6;
                float safeY = ay + ah * 0.24F;
                drawOriginOutline(ctx, rightPlayerX, startY);
                drawArrow(ctx, rightPlayerX, startY, rightPlayerX, safeY, SAFE_LINE);
                drawPlayer(ctx, rightPlayerX, MathHelper.lerp(act2, startY, safeY), false, false, safeNow);
                for (int i = 0; i < 3; i++) {
                    float t = stepIdx == 0 ? 0.05F : (stepIdx == 1 ? act2 * 0.45F : MathHelper.clamp(0.45F + act3 * 0.65F - i * 0.12F, 0.0F, 1.0F));
                    float ox = MathHelper.lerp(t, leftBossX + 10, rightPlayerX + 8);
                    float oy = startY + (i - 1) * 5.0F;
                    drawFilledDisc(ctx, ox, oy, 3.2F, 0xFF93C5FD);
                }
            }
            case JOSE_GIANT_ICE_AURA -> {
                drawBoss(ctx, leftBossX, cy, 0xFF1D4ED8, true, stepIdx <= 1);
                float hitX = ax + aw * 0.56F;
                float startY = cy;
                float safeY = ay + ah * 0.22F;
                drawOriginOutline(ctx, hitX, startY);
                drawDangerDisc(ctx, hitX, startY, Math.min(18.0F, maxAoER * 0.78F), DANGER_FILL, 0xFF93C5FD);
                drawArrow(ctx, hitX, startY, hitX + 16, safeY, SAFE_LINE);
                drawPlayer(ctx, MathHelper.lerp(act2, hitX, hitX + 16), MathHelper.lerp(act2, startY, safeY), false, false, safeNow);
                drawNoShieldWarning(ctx, ax + aw - 16, ay + ah - 15);

                if (stepIdx == 0) {
                    drawFilledDisc(ctx, leftBossX, cy - 16, 4.0F + (cycle / 0.32F) * 4.5F, 0xFF93C5FD);
                } else if (stepIdx == 1) {
                    float ox = MathHelper.lerp(act2, leftBossX + 8, hitX);
                    drawFilledDisc(ctx, ox, cy - 4, 8.0F, 0xFF60A5FA);
                } else {
                    drawExplosion(ctx, hitX, startY, act3, 0xFF93C5FD);
                }
            }
            case CHARLIE_WEAPON_RING -> {
                drawBoss(ctx, cx, cy, 0xFFE6AF35, true, false);
                float rr = Math.min(aw, ah) * 0.22F;
                float prx = Math.min(aw * 0.35F, ah * 0.39F);
                float pry = ah * 0.35F;
                drawEllipseOutline(ctx, cx, cy, prx, pry, 0x556EFF9A);
                for (int i = 0; i < 8; i++) {
                    float a = cycle * MathHelper.TAU + i * (MathHelper.TAU / 8.0F);
                    int wx = Math.round(cx + MathHelper.cos(a) * rr);
                    int wy = Math.round(cy + MathHelper.sin(a) * rr);
                    ctx.fill(wx - 2, wy - 2, wx + 2, wy + 2, BOSS_GOLD);
                }
                float pa = -cycle * MathHelper.TAU * 0.85F;
                float px = cx + MathHelper.cos(pa) * prx;
                float py = cy + MathHelper.sin(pa) * pry;
                drawPlayer(ctx, px, py, px < cx, false, safeNow);
            }
            case CHARLIE_TELEKINESIS -> {
                drawSideFloor(ctx, ax, ay, aw, ah);
                float floorP = ay + ah - 15.0F;
                drawBoss(ctx, ax + aw * 0.20F, floorP, 0xFFA855F7, true, stepIdx == 0);
                float px = ax + aw * 0.62F;
                float py = stepIdx == 0
                        ? MathHelper.lerp(cycle / 0.32F, floorP, floorP - 18.0F)
                        : (stepIdx == 1 ? MathHelper.lerp(act2, floorP - 18.0F, floorP) : floorP);
                if (stepIdx >= 1) {
                    drawMiniEnemy(ctx, ax + aw * 0.44F, floorP + 2.0F, 0xFFF97316);
                    drawMiniEnemy(ctx, ax + aw * 0.82F, floorP + 2.0F, 0xFFF97316);
                }
                drawPlayer(ctx, px, py, true, false, safeNow);
                if (stepIdx == 2) {
                    drawArcSlash(ctx, px + 11, floorP, SAFE_LINE);
                }
            }
            case CHARLIE_TRUMP_SHIELD -> {
                float cx1 = ax + aw * 0.20F;
                drawBoss(ctx, cx1, cy - 2, 0xFFD11F2A, true, false);
                drawCircleOutline(ctx, cx1, cy - 2, Math.min(16.0F, maxAoER * 0.72F), BOSS_GOLD);
                drawMiniTag(ctx, tr, b, Math.round(cx1), Math.round(cy + 14), "ESCUDO", 0xFF54090F, BOSS_GOLD);

                float tx = ax + aw * 0.54F;
                drawBoss(ctx, tx, cy + 4, 0xFFF59E0B, true, false);
                drawMiniTag(ctx, tr, b, Math.round(tx), Math.round(cy + 20), "TRUMP", 0xFF14532D, SAFE_LINE);

                float px = MathHelper.lerp(act2, rightPlayerX, tx + 18.0F);
                drawArrow(ctx, rightPlayerX, cy + 4, tx + 18.0F, cy + 4, SAFE_LINE);
                drawPlayer(ctx, px, cy + 4, false, false, safeNow);
                if (stepIdx == 2) {
                    drawArcSlash(ctx, tx + 8, cy + 4, SAFE_LINE);
                }
            }
            case TRUMP_BORDER_WALL -> {
                drawBoss(ctx, leftBossX, cy, 0xFFF59E0B, true, stepIdx == 0);
                float wallX = ax + aw * 0.48F;
                if (stepIdx < 2) {
                    ctx.fill(Math.round(wallX) - 2, Math.round(cy - ah * 0.30F), Math.round(wallX) + 2, Math.round(cy + ah * 0.30F), 0xAAFFE588);
                } else {
                    drawBrickWall(ctx, wallX, cy, 12, Math.round(ah * 0.62F));
                }
                float startX = ax + aw * 0.78F;
                float safeX = wallX - 18.0F;
                float safeY = ay + ah * 0.24F;
                drawOriginOutline(ctx, startX, cy);
                drawArrow(ctx, startX, cy, wallX + 10, safeY, SAFE_LINE);
                drawArrow(ctx, wallX + 10, safeY, safeX, safeY, SAFE_LINE);
                float px = act2 < 0.5F ? MathHelper.lerp(act2 * 2.0F, startX, wallX + 10) : MathHelper.lerp((act2 - 0.5F) * 2.0F, wallX + 10, safeX);
                float py = act2 < 0.5F ? MathHelper.lerp(act2 * 2.0F, cy, safeY) : safeY;
                drawPlayer(ctx, px, py, false, false, safeNow);
            }
            case TRUMP_LASER_STRIKE -> {
                drawBoss(ctx, leftBossX, cy, 0xFFEF4444, true, true);
                float tx = ax + aw * 0.54F;
                float ty = cy + 4;
                drawDangerDisc(ctx, tx, ty, Math.min(15.0F, maxAoER * 0.68F), DANGER_FILL, DANGER_LINE);
                if (stepIdx < 2) {
                    ctx.fill(Math.round(tx) - 2, ay + 4, Math.round(tx) + 2, Math.round(ty), 0x88FFFFFF);
                } else {
                    drawExplosion(ctx, tx, ty, act3, 0xFFF97316);
                }
                drawOriginOutline(ctx, tx, ty);
                drawArrow(ctx, tx, ty, ax + aw * 0.84F, ty, SAFE_LINE);
                drawPlayer(ctx, MathHelper.lerp(act2, tx, ax + aw * 0.84F), ty, true, false, safeNow);
            }
            case TRUMP_TARIFF_DEBUFF -> {
                float wallX = ax + aw * 0.48F;
                drawBoss(ctx, leftBossX, cy, 0xFF28A854, true, true);
                drawBrickWall(ctx, wallX, cy, 12, Math.round(ah * 0.60F));

                float startX = ax + aw * 0.78F;
                float startY = ay + ah * 0.74F;
                float safeX = wallX + 18.0F;
                drawOriginOutline(ctx, startX, startY);
                drawArrow(ctx, startX, startY, safeX, cy, SAFE_LINE);
                drawPlayer(ctx, MathHelper.lerp(act2, startX, safeX), MathHelper.lerp(act2, startY, cy), false, false, safeNow);

                float boltT = stepIdx == 0 ? 0.1F : (stepIdx == 1 ? act2 * 0.5F : Math.min(1.0F, 0.5F + act3 * 0.7F));
                float bx = MathHelper.lerp(boltT, leftBossX + 8, wallX - 7);
                drawFilledDisc(ctx, bx, cy - 3, 3.5F, BOSS_GOLD);
                drawFilledDisc(ctx, bx - 4, cy + 4, 3.0F, DANGER_LINE);
            }
            case AMLO_MASACRES_RIFT -> {
                drawSideFloor(ctx, ax, ay, aw, ah);
                float floorP = ay + ah - 15.0F;
                drawBoss(ctx, ax + aw * 0.18F, floorP, 0xFFD11F2A, true, true);
                float circleX = ax + aw * 0.52F;
                float circleY = ay + ah - 9.0F;
                drawFilledEllipse(ctx, circleX, circleY, 17.0F, 4.5F, DANGER_FILL);
                drawEllipseOutline(ctx, circleX, circleY, 17.0F, 4.5F, DANGER_LINE);

                float safeX = ax + aw * 0.84F;
                drawOriginOutline(ctx, circleX, floorP);
                drawArrow(ctx, circleX, floorP, safeX, floorP, SAFE_LINE);
                drawPlayer(ctx, MathHelper.lerp(act2, circleX, safeX), floorP, true, false, safeNow);

                if (stepIdx == 2) {
                    float rocketY = MathHelper.lerp(Math.min(1.0F, act3 * 1.4F), ay + 4.0F, circleY - 2.0F);
                    ctx.fill(Math.round(circleX) - 2, Math.round(rocketY) - 4, Math.round(circleX) + 2, Math.round(rocketY) + 4, BOSS_GOLD);
                    ctx.fill(Math.round(circleX) - 5, Math.round(rocketY) - 6, Math.round(circleX) - 1, Math.round(rocketY) + 2, 0xFFF97316);
                    if (act3 > 0.60F) {
                        drawExplosion(ctx, circleX, circleY - 3, (act3 - 0.60F) / 0.40F, 0xFFF97316);
                    }
                }
            }
            case AMLO_ABRAZOS_PULL -> {
                float bx = ax + aw * 0.24F;
                drawBoss(ctx, bx, cy, 0xFFEC4899, true, true);
                ctx.fill(Math.round(bx + 8), Math.round(cy - 14), Math.round(ax + aw * 0.66F), Math.round(cy + 14), DANGER_FILL);
                ctx.drawBorder(Math.round(bx + 8), Math.round(cy - 14), Math.round(ax + aw * 0.66F - bx - 8), 28, DANGER_LINE);

                float startX = ax + aw * 0.56F;
                float safeX = ax + aw * 0.64F;
                float safeY = ay + ah * 0.20F;
                drawOriginOutline(ctx, startX, cy);
                drawArrow(ctx, startX, cy, safeX, safeY, SAFE_LINE);
                drawPlayer(ctx, MathHelper.lerp(act2, startX, safeX), MathHelper.lerp(act2, cy, safeY), false, false, safeNow);
            }
            case AMLO_BECAS_CARDS -> drawColumnCardDiagram(ctx, b, stepIdx, act2, act3, safeNow, 0xFF9E1620);
            case AMLO_DESPENSA_DROP -> {
                drawSideFloor(ctx, ax, ay, aw, ah);
                float floorP = ay + ah - 15.0F;
                float bx = ax + aw * 0.20F;
                drawBoss(ctx, bx, floorP, 0xFFF59E0B, true, stepIdx <= 1);
                float dropX = ax + aw * 0.54F;
                float dropY = ay + ah - 9.0F;
                drawFilledEllipse(ctx, dropX, dropY, 15.0F, 4.5F, DANGER_FILL);
                drawEllipseOutline(ctx, dropX, dropY, 15.0F, 4.5F, DANGER_LINE);

                float safeX = ax + aw * 0.84F;
                drawOriginOutline(ctx, dropX, floorP);
                drawArrow(ctx, dropX, floorP, safeX, floorP, SAFE_LINE);
                drawPlayer(ctx, MathHelper.lerp(act2, dropX, safeX), floorP, true, false, safeNow);

                if (stepIdx <= 1) {
                    drawCrateBox(ctx, bx, floorP - 17);
                } else {
                    float boxT = Math.min(1.0F, act3 * 1.4F);
                    float boxX = MathHelper.lerp(boxT, bx + 4, dropX);
                    float boxY = MathHelper.lerp(boxT, floorP - 17, dropY - 5) - MathHelper.sin(boxT * (float) Math.PI) * Math.min(24.0F, ah * 0.36F);
                    drawCrateBox(ctx, boxX, boxY);
                    if (act3 > 0.65F) {
                        drawExplosion(ctx, dropX, dropY - 3, (act3 - 0.65F) / 0.35F, BOSS_GOLD);
                    }
                }
            }
            case CLAUDIA_SONIC_POINT -> {
                drawBoss(ctx, leftBossX, cy, 0xFF881337, true, true);
                float wallX = ax + aw * 0.88F;
                drawBrickWall(ctx, wallX, cy, 10, Math.round(ah * 0.72F));

                float startX = ax + aw * 0.62F;
                float safeY = ay + ah * 0.22F;
                drawOriginOutline(ctx, startX, cy);
                drawArrow(ctx, startX, cy, startX, safeY, SAFE_LINE);
                drawPlayer(ctx, startX, MathHelper.lerp(act2, cy, safeY), false, false, safeNow);

                if (stepIdx < 2) {
                    drawDashedLine(ctx, leftBossX + 8, cy, wallX - 6, cy, DANGER_LINE);
                } else {
                    ctx.fill(Math.round(leftBossX + 8), Math.round(cy - 4), Math.round(wallX - 5), Math.round(cy + 4), BOSS_GOLD);
                    ctx.fill(Math.round(leftBossX + 8), Math.round(cy - 1), Math.round(wallX - 5), Math.round(cy + 1), 0xFFFFFFFF);
                    drawExplosion(ctx, wallX - 5, cy, act3, DANGER_LINE);
                }
            }
            case CLAUDIA_CARPETA_SLAM -> {
                drawSideFloor(ctx, ax, ay, aw, ah);
                float floorP = ay + ah - 15.0F;
                float bx = ax + aw * 0.24F;
                drawBoss(ctx, bx, floorP, 0xFFD97706, true, stepIdx == 0);
                float folderY = stepIdx == 0 ? floorP - 18.0F : floorP + 2.0F;
                drawFolder(ctx, bx + 10, folderY);

                if (stepIdx == 0) {
                    drawSoccerBall(ctx, MathHelper.lerp(cycle / 0.32F, bx + 12, ax + aw * 0.56F), floorP + 2.0F);
                } else if (stepIdx >= 1) {
                    float waveX = MathHelper.lerp(stepIdx == 1 ? act2 * 0.55F : 0.55F + act3 * 0.45F, bx + 12, ax + aw * 0.90F);
                    ctx.fill(Math.round(waveX) - 6, ay + ah - 13, Math.round(waveX) + 6, ay + ah - 7, BOSS_GOLD);
                    ctx.fill(Math.round(waveX) - 4, ay + ah - 15, Math.round(waveX) + 4, ay + ah - 12, 0xFFFACC15);
                }
                float jump = stepIdx == 0 ? 0.0F : (stepIdx == 1 ? act2 * Math.min(20.0F, ah * 0.32F) : (1.0F - act3) * Math.min(20.0F, ah * 0.32F));
                drawPlayer(ctx, rightPlayerX, floorP - jump, false, false, safeNow);
            }
            case CLAUDIA_VORTEX_LEVITATE -> {
                drawSideFloor(ctx, ax, ay, aw, ah);
                float floorP = ay + ah - 15.0F;
                drawBoss(ctx, ax + aw * 0.22F, floorP, 0xFF9E1620, true, true);
                if (stepIdx >= 1) {
                    drawMiniEnemy(ctx, ax + aw * 0.48F, floorP + 2.0F, 0xFF475569);
                }
                float px = ax + aw * 0.74F;
                float py = stepIdx == 0
                        ? MathHelper.lerp(cycle / 0.32F, floorP, ay + ah * 0.22F)
                        : (stepIdx == 1 ? MathHelper.lerp(act2, ay + ah * 0.22F, floorP) : floorP);
                if (stepIdx >= 1) {
                    drawWaterSplash(ctx, px, ay + ah - 7);
                }
                drawPlayer(ctx, px, py, false, false, safeNow);
                if (stepIdx == 2) {
                    drawArcSlash(ctx, ax + aw * 0.56F, floorP, SAFE_LINE);
                }
            }
            case CLAUDIA_CARD_FAN -> drawCardFanDiagram(ctx, b, stepIdx, act2, act3, safeNow, 0xFF881337);
            case CLAUDIA_GROUND_SEALS -> {
                drawBoss(ctx, leftBossX, cy, 0xFF881337, true, true);
                float sx = ax + aw * 0.52F;
                float sy = cy + 2;
                float rSeal = Math.min(14.0F, maxAoER * 0.65F);
                drawDangerDisc(ctx, sx, sy, rSeal, DANGER_FILL, 0xFFFACC15);
                if (stepIdx == 2) {
                    ctx.fill(Math.round(sx) - 7, ay + 4, Math.round(sx) + 7, Math.round(sy) + 5, 0xCCFF5959);
                    ctx.fill(Math.round(sx) - 3, ay + 4, Math.round(sx) + 3, Math.round(sy) + 5, BOSS_GOLD);
                }
                drawOriginOutline(ctx, sx, sy);
                drawArrow(ctx, sx, sy, ax + aw * 0.84F, sy, SAFE_LINE);
                drawPlayer(ctx, MathHelper.lerp(act2, sx, ax + aw * 0.84F), sy, true, false, safeNow);
            }
            case CLAUDIA_FLASH_STEP -> {
                float startX = ax + aw * 0.18F;
                float dashX = ax + aw * 0.46F;
                if (stepIdx == 0) {
                    drawBoss(ctx, startX, cy, 0xFF881337, true, false);
                } else {
                    drawDashedLine(ctx, startX, cy, dashX, cy, 0xFFFACC15);
                    drawBoss(ctx, dashX, cy, 0xFF881337, true, true);
                    if (stepIdx == 2) {
                        drawDangerDisc(ctx, dashX, cy, Math.min(maxAoER, 20.0F), DANGER_FILL, DANGER_LINE);
                    }
                }
                float pStart = ax + aw * 0.58F;
                float pSafe = ax + aw * 0.86F;
                drawOriginOutline(ctx, pStart, cy);
                drawArrow(ctx, pStart, cy, pSafe, cy, SAFE_LINE);
                drawPlayer(ctx, MathHelper.lerp(act2, pStart, pSafe), cy, true, false, safeNow);
                drawNoShieldWarning(ctx, ax + aw - 16, ay + ah - 15);
            }
            case NINA_SOCCER_SHOTS -> {
                drawBoss(ctx, leftBossX, cy, 0xFF28A854, true, false);
                float px = MathHelper.lerp(act2, rightPlayerX, ax + aw * 0.50F);
                float py = MathHelper.lerp(act2, cy, ay + ah * 0.24F);
                drawOriginOutline(ctx, rightPlayerX, cy);
                drawArrow(ctx, rightPlayerX, cy, ax + aw * 0.50F, ay + ah * 0.24F, SAFE_LINE);
                drawPlayer(ctx, px, py, false, stepIdx >= 1, safeNow);
                float ballX = stepIdx == 0 ? leftBossX + 10 : MathHelper.lerp(stepIdx == 1 ? act2 * 0.5F : 0.5F + act3 * 0.5F, leftBossX + 10, rightPlayerX + 6);
                drawSoccerBall(ctx, ballX, cy);
            }
            case DEBANI_WHIRLPOOL -> {
                drawBoss(ctx, cx, cy, 0xFF06B6D4, true, true);
                float maxR = maxAoER;
                if (stepIdx < 2) {
                    drawDangerDisc(ctx, cx, cy, maxR, DANGER_FILL, 0xFF22D3EE);
                    for (int r = 0; r < 3; r++) {
                        float tRing = ((r / 3.0F) + cycle * 1.5F) % 1.0F;
                        drawCircleOutline(ctx, cx, cy, Math.max(4.0F, maxR * (1.0F - tRing)), 0xFF22D3EE);
                    }
                } else {
                    drawExplosion(ctx, cx, cy, act3, 0xFF22D3EE);
                }
                float startX = cx + maxR * 0.50F;
                float safeX = cx + aw * 0.36F;
                float safeY = ay + ah * 0.22F;
                drawOriginOutline(ctx, startX, cy + 4);
                drawArrow(ctx, startX, cy + 4, safeX, safeY, SAFE_LINE);
                drawPlayer(ctx, MathHelper.lerp(act2, startX, safeX), MathHelper.lerp(act2, cy + 4, safeY), false, false, safeNow);
            }
            case DEBANI_HYDRO_DASH -> {
                float startX = ax + aw * 0.16F;
                float endX = ax + aw * 0.84F;
                if (stepIdx < 2) {
                    ctx.fill(Math.round(startX), Math.round(cy) - 5, Math.round(endX), Math.round(cy) + 5, DANGER_FILL);
                    drawDashedLine(ctx, startX + 8, cy, endX, cy, 0xFF22D3EE);
                    drawBoss(ctx, startX, cy, 0xFF38BDF8, true, false);
                } else {
                    float bx = MathHelper.lerp(act3, startX, endX);
                    ctx.fill(Math.round(startX), Math.round(cy) - 4, Math.round(bx), Math.round(cy) + 4, 0x9922D3EE);
                    drawBoss(ctx, bx, cy, 0xFF38BDF8, true, false);
                }
                float pX = ax + aw * 0.66F;
                float safeY = ay + ah * 0.20F;
                drawOriginOutline(ctx, pX, cy);
                drawArrow(ctx, pX, cy, pX, safeY, SAFE_LINE);
                drawPlayer(ctx, pX, MathHelper.lerp(act2, cy, safeY), false, false, safeNow);
            }
            case DEBANI_WATER_BOLTS -> drawCardFanDiagram(ctx, b, stepIdx, act2, act3, safeNow, 0xFF8B5CF6);
            case DEBANI_GEYSER_ERUPTION -> {
                drawSideFloor(ctx, ax, ay, aw, ah);
                float floorP = ay + ah - 15.0F;
                drawBoss(ctx, leftBossX, ay + ah * 0.38F, 0xFF06B6D4, true, true);
                float gx = ax + aw * 0.52F;
                float gy = ay + ah - 9.0F;
                drawFilledEllipse(ctx, gx, gy, 15.0F, 4.5F, DANGER_FILL);
                drawEllipseOutline(ctx, gx, gy, 15.0F, 4.5F, 0xFFFACC15);
                if (stepIdx == 2) {
                    float topY = MathHelper.lerp(Math.min(1.0F, act3 * 1.3F), gy, ay + 4.0F);
                    ctx.fill(Math.round(gx) - 8, Math.round(topY), Math.round(gx) + 8, Math.round(gy), 0xBB38BDF8);
                    ctx.fill(Math.round(gx) - 3, Math.round(topY), Math.round(gx) + 3, Math.round(gy), 0xDDFFFFFF);
                }
                float safeX = ax + aw * 0.80F;
                float safeY = ay + ah * 0.24F;
                drawOriginOutline(ctx, gx, floorP);
                drawArrow(ctx, gx, floorP, safeX, safeY, SAFE_LINE);
                drawPlayer(ctx, MathHelper.lerp(act2, gx, safeX), MathHelper.lerp(act2, floorP, safeY), true, false, safeNow);
            }
            case DEBANI_SONAR_PULSE -> {
                drawSideFloor(ctx, ax, ay, aw, ah);
                float sonarY = cy + 6.0F;
                drawBoss(ctx, leftBossX, sonarY, 0xFF22D3EE, true, stepIdx <= 1);
                if (stepIdx < 2) {
                    drawDashedLine(ctx, leftBossX + 8, sonarY, ax + aw * 0.88F, sonarY, 0xFF22D3EE);
                } else {
                    ctx.fill(Math.round(leftBossX + 8), Math.round(sonarY - 3), Math.round(ax + aw * 0.88F), Math.round(sonarY + 3), 0xAA38BDF8);
                    ctx.fill(Math.round(leftBossX + 8), Math.round(sonarY - 1), Math.round(ax + aw * 0.88F), Math.round(sonarY + 1), 0xFFFFFFFF);
                    drawEllipseOutline(ctx, leftBossX, sonarY + 2.0F, 14.0F + act3 * (aw * 0.60F), 4.0F + act3 * 5.0F, DANGER_LINE);
                }
                float safeY = ay + ah * 0.20F;
                drawOriginOutline(ctx, rightPlayerX, sonarY);
                drawArrow(ctx, rightPlayerX, sonarY, rightPlayerX, safeY, SAFE_LINE);
                drawPlayer(ctx, rightPlayerX, MathHelper.lerp(act2, sonarY, safeY), false, false, safeNow);
            }
            case DEBANI_ABYSSAL_AMBUSH -> {
                float startX = ax + aw * 0.18F;
                float dashX = ax + aw * 0.46F;
                if (stepIdx == 0) {
                    drawBoss(ctx, startX, cy, 0xFFE11D48, true, false);
                } else {
                    drawDashedLine(ctx, startX, cy, dashX, cy, 0xFF22D3EE);
                    drawBoss(ctx, dashX, cy, 0xFFE11D48, true, true);
                    if (stepIdx == 2) {
                        drawDangerDisc(ctx, dashX, cy, Math.min(maxAoER, 20.0F), DANGER_FILL, DANGER_LINE);
                    }
                }
                float pStart = ax + aw * 0.58F;
                float pSafe = ax + aw * 0.86F;
                drawOriginOutline(ctx, pStart, cy);
                drawArrow(ctx, pStart, cy, pSafe, cy, SAFE_LINE);
                drawPlayer(ctx, MathHelper.lerp(act2, pStart, pSafe), cy, true, false, safeNow);
                drawNoShieldWarning(ctx, ax + aw - 16, ay + ah - 15);
            }
            case DEBANI_ABYSSAL_BLACKOUT -> {
                ctx.fill(ax, ay, ax + aw, ay + ah, 0xAA020617);
                drawBoss(ctx, cx, cy, 0xFF7E22CE, true, false);
                drawCircleOutline(ctx, cx, cy, Math.min(aw, ah) * 0.20F, 0xFF22D3EE);
                drawCircleOutline(ctx, cx, cy, Math.min(aw, ah) * 0.31F, 0xFFA855F7);
                drawMiniEnemy(ctx, ax + aw * 0.18F, ay + ah * 0.78F, 0xFFE11D48);
                float px = cx + MathHelper.cos(cycle * MathHelper.TAU) * (aw * 0.30F);
                float py = cy + MathHelper.sin(cycle * MathHelper.TAU) * (ah * 0.24F);
                drawPlayer(ctx, px, py, px < cx, false, safeNow);
            }
            case ANTI_GLITCH_CLONES -> {
                drawBoss(ctx, cx, cy - 10, 0xFF00F5FF, true, false);
                drawCircleOutline(ctx, cx, cy - 10, Math.min(13.0F, maxAoER * 0.55F), 0xFF9D1EFF);
                drawMiniTag(ctx, tr, b, Math.round(cx), Math.round(cy + 4), "ESCUDO", 0xFF3B0764, BOSS_GOLD);

                float c1x = ax + aw * 0.20F;
                float c2x = ax + aw * 0.80F;
                drawBoss(ctx, c1x, cy + 12, 0xFF9D1EFF, true, false);
                drawBoss(ctx, c2x, cy + 12, 0xFF9D1EFF, false, false);
                drawMiniTag(ctx, tr, b, Math.round(c1x), Math.round(cy - 6), "COPIA", 0xFF14532D, SAFE_LINE);
                drawMiniTag(ctx, tr, b, Math.round(c2x), Math.round(cy - 6), "COPIA", 0xFF14532D, SAFE_LINE);

                float px = MathHelper.lerp(act2, cx, c2x - 16.0F);
                drawArrow(ctx, cx, cy + 14, c2x - 16.0F, cy + 14, SAFE_LINE);
                drawPlayer(ctx, px, cy + 14, true, false, safeNow);
            }
            case ANTI_BLINK_STRIKE -> {
                float sx = ax + aw * 0.18F;
                float dx = ax + aw * 0.52F;
                if (stepIdx == 0) {
                    drawBoss(ctx, sx, cy, 0xFF06B6D4, true, false);
                } else {
                    drawDashedLine(ctx, sx, cy, dx, cy, 0xFF00F5FF);
                    drawBoss(ctx, dx, cy, 0xFF06B6D4, true, true);
                    if (stepIdx == 2) {
                        drawDangerDisc(ctx, dx, cy, Math.min(18.0F, maxAoER * 0.80F), DANGER_FILL, DANGER_LINE);
                    }
                }
                float px = ax + aw * 0.68F;
                float safeY = ay + ah * 0.20F;
                drawOriginOutline(ctx, px, cy);
                drawArrow(ctx, px, cy, px, safeY, SAFE_LINE);
                drawPlayer(ctx, px, MathHelper.lerp(act2, cy, safeY), false, false, safeNow);
            }
            case ANTI_GLITCH_BARRAGE -> drawCardFanDiagram(ctx, b, stepIdx, act2, act3, safeNow, 0xFF00F5FF);
            case ANTI_VOID_VORTEX -> {
                drawBoss(ctx, cx, cy, 0xFF8B5CF6, true, true);
                drawDangerDisc(ctx, cx, cy, Math.min(18.0F, maxAoER), DANGER_FILL, 0xFF00F5FF);
                if (stepIdx == 2) {
                    float maxDist = Math.min(aw * 0.36F, ah * 0.42F);
                    float dist = 6.0F + act3 * maxDist;
                    for (int i = 0; i < 8; i++) {
                        float a = i * (MathHelper.TAU / 8.0F);
                        drawFilledDisc(ctx, cx + MathHelper.cos(a) * dist, cy + MathHelper.sin(a) * dist, 2.5F, 0xFF00F5FF);
                    }
                }
                float startX = cx + 11.0F;
                float safeX = cx + aw * 0.38F;
                drawOriginOutline(ctx, startX, cy);
                drawArrow(ctx, startX, cy, safeX, cy, SAFE_LINE);
                drawPlayer(ctx, MathHelper.lerp(act2, startX, safeX), cy, true, false, safeNow);
            }
            case ANTI_PHANTOM_AMBUSH -> {
                float[][] pts = {
                        {cx, ay + ah * 0.22F},
                        {cx, ay + ah * 0.78F},
                        {ax + aw * 0.20F, cy},
                        {ax + aw * 0.80F, cy}
                };
                for (int i = 0; i < 4; i++) {
                    boolean gold = (i == 3);
                    drawBoss(ctx, pts[i][0], pts[i][1], gold ? 0xFFFACC15 : 0xFF7E22CE, true, false);
                    if (gold) {
                        drawMiniTag(ctx, tr, b, Math.round(pts[i][0]), Math.round(pts[i][1] + 13), "REAL", 0xFF713F12, 0xFFFEF08A);
                    }
                    if (stepIdx < 2) {
                        drawDashedLine(ctx, pts[i][0], pts[i][1], cx, cy, 0x66FF5959);
                    }
                }
                drawOriginOutline(ctx, cx, cy);
                drawArrow(ctx, cx, cy, pts[3][0] - 14, cy, SAFE_LINE);
                drawPlayer(ctx, MathHelper.lerp(act2, cx, pts[3][0] - 14), cy, true, false, safeNow);
                if (stepIdx == 2) {
                    drawArcSlash(ctx, pts[3][0] - 7, cy, BOSS_GOLD);
                }
            }
            case ANTI_GIANT_SLAM -> {
                drawSideFloor(ctx, ax, ay, aw, ah);
                float floorP = ay + ah - 15.0F;
                drawBoss(ctx, leftBossX, floorP, 0xFFA855F7, true, stepIdx == 0);
                if (stepIdx >= 1) {
                    float waveX = MathHelper.lerp(stepIdx == 1 ? act2 * 0.55F : 0.55F + act3 * 0.45F, leftBossX + 10, ax + aw * 0.90F);
                    ctx.fill(Math.round(waveX) - 6, ay + ah - 13, Math.round(waveX) + 6, ay + ah - 7, 0xFF00F5FF);
                    ctx.fill(Math.round(waveX) - 4, ay + ah - 15, Math.round(waveX) + 4, ay + ah - 12, 0xFFFFFFFF);
                }
                float jump = stepIdx == 0 ? 0.0F : (stepIdx == 1 ? act2 * Math.min(20.0F, ah * 0.32F) : (1.0F - act3) * Math.min(20.0F, ah * 0.32F));
                drawPlayer(ctx, rightPlayerX, floorP - jump, false, false, safeNow);
            }
            case ANTI_ERROR_PILLARS -> {
                drawBoss(ctx, leftBossX, cy, 0xFFEC4899, true, true);
                float px1 = ax + aw * 0.52F;
                float py1 = cy + 4;
                ctx.fill(Math.round(px1) - 10, Math.round(py1) - 6, Math.round(px1) + 10, Math.round(py1) + 6, DANGER_FILL);
                ctx.drawBorder(Math.round(px1) - 10, Math.round(py1) - 6, 20, 12, 0xFF00F5FF);
                if (stepIdx == 2) {
                    ctx.fill(Math.round(px1) - 7, ay + 4, Math.round(px1) + 7, Math.round(py1) + 5, 0xCC9D1EFF);
                }
                drawOriginOutline(ctx, px1, py1);
                drawArrow(ctx, px1, py1, ax + aw * 0.84F, py1, SAFE_LINE);
                drawPlayer(ctx, MathHelper.lerp(act2, px1, ax + aw * 0.84F), py1, true, false, safeNow);
            }
            case ANTI_COLOSSAL_CRUSH -> {
                drawSideFloor(ctx, ax, ay, aw, ah);
                float floorP = ay + ah - 15.0F;
                float h1x = ax + aw * 0.24F;
                float h2x = ax + aw * 0.54F;
                float floorZoneY = ay + ah - 9.0F;
                float handY = stepIdx < 2
                        ? ay + 14.0F
                        : MathHelper.lerp(Math.min(1.0F, act3 * 1.4F), ay + 14.0F, floorZoneY - 8.0F);
                for (float hx : new float[]{h1x, h2x}) {
                    drawFilledEllipse(ctx, hx, floorZoneY, 15.0F, 4.0F, DANGER_FILL);
                    drawEllipseOutline(ctx, hx, floorZoneY, 15.0F, 4.0F, DANGER_LINE);
                    drawGiantHand(ctx, hx, handY, false);
                }
                float safeX = ax + aw * 0.84F;
                drawOriginOutline(ctx, h2x, floorP);
                drawArrow(ctx, h2x, floorP, safeX, floorP, SAFE_LINE);
                drawPlayer(ctx, MathHelper.lerp(act2, h2x, safeX), floorP, true, false, safeNow);
            }
            case ANTI_COLOSSAL_GRAB -> {
                drawSideFloor(ctx, ax, ay, aw, ah);
                float grabX = ax + aw * 0.44F;
                float grabY = ay + ah * 0.44F;
                float shake = stepIdx == 1 ? MathHelper.sin(act2 * 26.0F) * 2.5F : 0.0F;
                float py = stepIdx < 2 ? grabY : MathHelper.lerp(act3, grabY, ay + ah - 15.0F);
                drawGiantHand(ctx, grabX, grabY - 2, stepIdx < 2);
                drawPlayer(ctx, grabX + shake, py, true, false, safeNow);

                float allyX = ax + aw * 0.82F;
                float allyY = ay + ah - 15.0F;
                drawPlayer(ctx, allyX, allyY, false, false, false);
                if (stepIdx >= 1) {
                    drawDashedLine(ctx, allyX - 6, allyY - 4, grabX + 8, grabY, SAFE_LINE);
                }
            }
            case ANTI_CHROMATIC_LASER -> {
                drawSideFloor(ctx, ax, ay, aw, ah);
                float floorP = ay + ah - 15.0F;
                int beamTop = ay + ah - 13;
                int beamBot = ay + ah - 8;
                if (stepIdx == 0) {
                    drawFilledDisc(ctx, ax + 14, beamTop + 2, 5.0F, 0xFFF43F5E);
                    drawDashedLine(ctx, ax + 18, beamTop + 2, ax + aw - 10, beamTop + 2, DANGER_LINE);
                } else {
                    float laserEnd = stepIdx == 1
                            ? MathHelper.lerp(act2, ax + 16, cx + 10)
                            : MathHelper.lerp(act3, cx + 10, ax + aw - 8);
                    ctx.fill(ax + 10, beamTop, Math.round(laserEnd), beamBot, 0xFFF43F5E);
                    ctx.fill(ax + 10, beamTop + 1, Math.round(laserEnd), beamBot - 1, 0xFFFFFFFF);
                }
                float jump = stepIdx == 0 ? 0.0F : (stepIdx == 1 ? act2 * Math.min(22.0F, ah * 0.34F) : (1.0F - act3) * Math.min(22.0F, ah * 0.34F));
                drawPlayer(ctx, cx, floorP - jump, true, false, safeNow);
            }
            case ANTI_METEOR_RINGS -> {
                drawSideFloor(ctx, ax, ay, aw, ah);
                float floorP = ay + ah - 15.0F;
                float tx = ax + aw * 0.44F;
                float ty = ay + ah - 9.0F;
                drawFilledEllipse(ctx, tx, ty, 15.0F, 4.5F, DANGER_FILL);
                drawEllipseOutline(ctx, tx, ty, 15.0F, 4.5F, DANGER_LINE);

                if (stepIdx < 2) {
                    float my = MathHelper.lerp(stepIdx == 0 ? 0.1F : act2 * 0.65F, ay + 6.0F, ty - 4.0F);
                    drawFilledDisc(ctx, tx, my, 5.0F, BOSS_GOLD);
                } else {
                    if (act3 < 0.35F) {
                        drawExplosion(ctx, tx, ty - 3, act3 / 0.35F, BOSS_GOLD);
                    }
                    float waveX = MathHelper.lerp(act3, tx + 10, ax + aw * 0.90F);
                    ctx.fill(Math.round(waveX) - 6, ay + ah - 13, Math.round(waveX) + 6, ay + ah - 7, BOSS_GOLD);
                }

                float safeX = ax + aw * 0.80F;
                float px = MathHelper.lerp(Math.min(1.0F, act2 * 1.4F), tx, safeX);
                float jump = stepIdx == 2 ? MathHelper.sin(act3 * (float) Math.PI) * Math.min(19.0F, ah * 0.30F) : 0.0F;
                drawOriginOutline(ctx, tx, floorP);
                drawArrow(ctx, tx, floorP, safeX, floorP, SAFE_LINE);
                drawPlayer(ctx, px, floorP - jump, true, false, safeNow);
            }
            case ANTI_CORRUPT_GAZE -> {
                drawBoss(ctx, leftBossX, cy, 0xFFD11F2A, true, stepIdx <= 1);
                drawEyeSignal(ctx, leftBossX, cy - 20, stepIdx == 2 ? 1.0F : 0.5F);
                float px = ax + aw * 0.72F;
                // Acto 1: jugador mira hacia el ojo (izquierda). Acto 2-3: gira la cara a la derecha (espaldas)
                boolean facingAway = stepIdx >= 1;
                drawPlayer(ctx, px, cy, facingAway, false, safeNow);
                drawArrow(ctx, px + 8, cy, px + 24, cy, SAFE_LINE);
                if (stepIdx == 2) {
                    float waveX = MathHelper.lerp(act3, leftBossX + 12, px - 10);
                    drawCircleOutline(ctx, waveX, cy - 6, 6.0F, DANGER_LINE);
                }
            }
            case ANTI_DATA_TETHER -> {
                float p1x = ax + aw * 0.34F;
                float startP2 = ax + aw * 0.76F;
                float safeP2 = ax + aw * 0.54F;
                float p2x = stepIdx == 0 ? startP2 : MathHelper.lerp(act2, startP2, safeP2);
                int lineColor = stepIdx == 0 ? DANGER_LINE : 0xFF00F5FF;
                ctx.fill(Math.round(p1x), Math.round(cy) - 1, Math.round(p2x), Math.round(cy) + 2, lineColor);
                drawPlayer(ctx, p1x, cy, true, false, safeNow);
                drawPlayer(ctx, p2x, cy, false, false, safeNow);
                drawArrow(ctx, startP2, cy - 14, safeP2, cy - 14, SAFE_LINE);
            }
            case ANTI_DATA_VIRUS -> {
                drawBoss(ctx, ax + aw * 0.16F, cy, 0xFF9D1EFF, true, false);
                float portX = ax + aw * 0.80F;
                drawDangerDisc(ctx, portX, cy, Math.min(14.0F, maxAoER * 0.65F), SAFE_FILL, BOSS_GOLD);
                drawMiniTag(ctx, tr, b, Math.round(portX), Math.round(cy + 16), "ANILLO", 0xFF713F12, BOSS_GOLD);

                float startX = ax + aw * 0.38F;
                float px = MathHelper.lerp(act2, startX, portX);
                drawOriginOutline(ctx, startX, cy);
                drawArrow(ctx, startX, cy, portX - 6, cy, BOSS_GOLD);
                drawPlayer(ctx, px, cy, true, false, safeNow);
                if (stepIdx < 2) {
                    drawCircleOutline(ctx, px, cy, 8.0F, DANGER_LINE);
                } else {
                    float beamX = MathHelper.lerp(act3, portX, ax + aw * 0.16F);
                    drawFilledDisc(ctx, beamX, cy, 4.0F, BOSS_GOLD);
                }
            }
            case ANTI_PHASE3_RANGED -> {
                drawSideFloor(ctx, ax, ay, aw, ah);
                float floorBase = ay + ah - 7.0F;
                float colX = ax + aw * 0.22F;
                drawColossusBoss(ctx, colX, floorBase);
                float px = ax + aw * 0.78F;
                float py = ay + ah - 15.0F;
                drawPlayer(ctx, px, py, false, false, safeNow);
                if (stepIdx >= 1) {
                    float t = stepIdx == 1 ? act2 : act3;
                    float axShot = MathHelper.lerp(t, px - 6, colX + 2);
                    float ayShot = MathHelper.lerp(t, py - 4, floorBase - 34.0F);
                    drawDashedLine(ctx, px - 6, py - 4, colX + 2, floorBase - 34.0F, SAFE_LINE);
                    drawFilledDisc(ctx, axShot, ayShot, 2.4F, 0xFFFFFFFF);
                }
            }
            case GLITCH_FIST_SLAM -> {
                drawSideFloor(ctx, ax, ay, aw, ah);
                float floorP = ay + ah - 15.0F;
                float hitX = ax + aw * 0.38F;
                float hitY = ay + ah - 9.0F;
                float handY = stepIdx < 2
                        ? ay + 14.0F
                        : MathHelper.lerp(Math.min(1.0F, act3 * 1.4F), ay + 14.0F, hitY - 8.0F);
                drawFilledEllipse(ctx, hitX, hitY, 16.0F, 4.5F, DANGER_FILL);
                drawEllipseOutline(ctx, hitX, hitY, 16.0F, 4.5F, 0xFF9D1EFF);
                drawGiantHand(ctx, hitX, handY, false);
                if (stepIdx == 2 && act3 > 0.65F) {
                    drawExplosion(ctx, hitX, hitY - 3, (act3 - 0.65F) / 0.35F, 0xFFA855F7);
                }
                float safeX = ax + aw * 0.78F;
                drawOriginOutline(ctx, hitX, floorP);
                drawArrow(ctx, hitX, floorP, safeX, floorP, SAFE_LINE);
                drawPlayer(ctx, MathHelper.lerp(act2, hitX, safeX), floorP, true, false, safeNow);
            }
            case GLITCH_DATA_VIRUS -> {
                float portX = ax + aw * 0.76F;
                drawDangerDisc(ctx, portX, cy, Math.min(15.0F, maxAoER * 0.68F), SAFE_FILL, BOSS_GOLD);
                drawMiniTag(ctx, tr, b, Math.round(portX), Math.round(cy + 17), "ANILLO", 0xFF713F12, BOSS_GOLD);

                float startX = ax + aw * 0.24F;
                float px = MathHelper.lerp(act2, startX, portX);
                drawOriginOutline(ctx, startX, cy);
                drawArrow(ctx, startX, cy, portX - 6, cy, BOSS_GOLD);
                drawPlayer(ctx, px, cy, true, false, safeNow);
                if (stepIdx < 2) {
                    drawCircleOutline(ctx, px, cy, 8.0F, DANGER_LINE);
                } else {
                    drawCircleOutline(ctx, portX, cy, 9.0F + act3 * 10.0F, SAFE_LINE);
                    drawFilledDisc(ctx, portX - 6, cy - 8, 2.0F, BOSS_GOLD);
                    drawFilledDisc(ctx, portX + 7, cy - 6, 2.0F, 0xFFFFFFFF);
                }
            }
            case GLITCH_SKY_LASER -> {
                drawSideFloor(ctx, ax, ay, aw, ah);
                float floorP = ay + ah - 15.0F;
                float lx = ax + aw * 0.38F;
                float ly = ay + ah - 9.0F;
                drawFilledEllipse(ctx, lx, ly, 14.0F, 4.0F, DANGER_FILL);
                drawEllipseOutline(ctx, lx, ly, 14.0F, 4.0F, 0xFF00F5FF);
                if (stepIdx < 2) {
                    drawDashedLine(ctx, lx, ay + 4, lx, ly, 0xFF38BDF8);
                } else {
                    ctx.fill(Math.round(lx) - 6, ay + 3, Math.round(lx) + 6, Math.round(ly), 0xBB00F5FF);
                    ctx.fill(Math.round(lx) - 2, ay + 3, Math.round(lx) + 2, Math.round(ly), 0xFFFFFFFF);
                    drawExplosion(ctx, lx, ly - 3, act3, BOSS_GOLD);
                }
                float safeX = ax + aw * 0.78F;
                drawOriginOutline(ctx, lx, floorP);
                drawArrow(ctx, lx, floorP, safeX, floorP, SAFE_LINE);
                drawPlayer(ctx, MathHelper.lerp(act2, lx, safeX), floorP, true, false, safeNow);
            }
        }
    }

    private static void drawColumnCardDiagram(
            DrawContext ctx, ArenaBounds b,
            int stepIdx, float act2, float act3, boolean safeNow, int cardColor
    ) {
        int ax = b.ax();
        int ay = b.ay();
        int aw = b.aw();
        int ah = b.ah();
        float cy = ay + ah * 0.52F;
        float bx = ax + aw * 0.17F;
        float wallX = ax + aw * 0.48F;
        drawBoss(ctx, bx, cy, cardColor, true, stepIdx <= 1);
        drawBrickWall(ctx, wallX, cy, 12, Math.round(ah * 0.58F));

        float startX = ax + aw * 0.76F;
        float startY = ay + ah * 0.74F;
        float safeX = wallX + 18.0F;
        drawOriginOutline(ctx, startX, startY);
        drawArrow(ctx, startX, startY, safeX, cy, SAFE_LINE);
        drawPlayer(ctx, MathHelper.lerp(act2, startX, safeX), MathHelper.lerp(act2, startY, cy), false, false, safeNow);

        if (stepIdx == 2) {
            float dist = act3 * (wallX - bx - 10);
            for (int i = -1; i <= 1; i++) {
                float cxCard = bx + 9 + dist;
                float cyCard = cy + i * (4.0F + act3 * 6.0F);
                ctx.fill(Math.round(cxCard) - 3, Math.round(cyCard) - 2, Math.round(cxCard) + 3, Math.round(cyCard) + 2, cardColor);
                ctx.drawBorder(Math.round(cxCard) - 3, Math.round(cyCard) - 2, 6, 4, BOSS_GOLD);
            }
        }
    }

    private static void drawCardFanDiagram(
            DrawContext ctx, ArenaBounds b,
            int stepIdx, float act2, float act3, boolean safeNow, int color
    ) {
        float bx = b.ax() + b.aw() * 0.18F;
        float cy = b.ay() + b.ah() * 0.50F;
        drawBoss(ctx, bx, cy, color, true, stepIdx <= 1);
        float maxSpread = Math.min(0.22F, (float) Math.atan2(b.ah() * 0.34F, Math.max(24.0F, b.aw() * 0.56F)) / 2.0F);

        if (stepIdx == 2) {
            float dist = act3 * b.aw() * 0.68F;
            for (int i = -2; i <= 2; i++) {
                float ang = i * maxSpread;
                float cxCard = bx + MathHelper.cos(ang) * dist;
                float pyCard = cy + MathHelper.sin(ang) * dist;
                ctx.fill(Math.round(cxCard) - 3, Math.round(pyCard) - 2, Math.round(cxCard) + 3, Math.round(pyCard) + 2, color);
                ctx.drawBorder(Math.round(cxCard) - 3, Math.round(pyCard) - 2, 6, 4, BOSS_GOLD);
            }
        }
        float px = b.ax() + b.aw() * 0.78F;
        float gapY = MathHelper.clamp(cy + MathHelper.sin(maxSpread * 0.5F) * (b.aw() * 0.54F), b.ay() + 12.0F, b.ay() + b.ah() - 12.0F);
        drawOriginOutline(ctx, px, cy);
        drawArrow(ctx, px, cy, px, gapY, SAFE_LINE);
        drawPlayer(ctx, px, MathHelper.lerp(act2, cy, gapY), false, false, safeNow);
    }

    private static void drawSideFloor(DrawContext ctx, int ax, int ay, int aw, int ah) {
        int fy = ay + ah - 7;
        ctx.fill(ax + 4, fy, ax + aw - 4, fy + 2, 0x999C734B);
    }

    private static void drawBoss(DrawContext ctx, float x, float y, int color, boolean facingRight, boolean armsUp) {
        int ix = Math.round(x);
        int iy = Math.round(y);
        // Corona de 3 puntas
        ctx.fill(ix - 3, iy - 13, ix + 4, iy - 11, BOSS_GOLD);
        ctx.fill(ix - 3, iy - 14, ix - 2, iy - 12, BOSS_GOLD);
        ctx.fill(ix, iy - 15, ix + 1, iy - 12, BOSS_GOLD);
        ctx.fill(ix + 3, iy - 14, ix + 4, iy - 12, BOSS_GOLD);

        // Brazos arriba o normales
        if (armsUp) {
            ctx.fill(ix - 7, iy - 9, ix - 5, iy - 1, color);
            ctx.fill(ix + 5, iy - 9, ix + 7, iy - 1, color);
        } else {
            ctx.fill(ix - 6, iy - 1, ix - 4, iy + 5, color);
            ctx.fill(ix + 4, iy - 1, ix + 6, iy + 5, color);
        }

        // Cuerpo y cabeza
        ctx.fill(ix - 5, iy - 10, ix + 5, iy + 8, 0xFF140B06);
        ctx.fill(ix - 3, iy - 9, ix + 3, iy - 3, color);
        int eyeX = facingRight ? ix + 1 : ix - 2;
        ctx.fill(eyeX, iy - 7, eyeX + 2, iy - 5, 0xFFFFFFFF);
        ctx.fill(ix - 4, iy - 2, ix + 4, iy + 7, color);
        ctx.drawBorder(ix - 4, iy - 2, 8, 9, BOSS_GOLD);
    }

    private static void drawColossusBoss(DrawContext ctx, float x, float floorY) {
        int ix = Math.round(x);
        int by = Math.round(floorY);
        // Zona roja peligrosa abajo
        ctx.fill(ix - 18, by - 12, ix + 18, by, DANGER_FILL);
        ctx.drawBorder(ix - 18, by - 12, 36, 12, DANGER_LINE);
        // Cuerpo gigante
        ctx.fill(ix - 9, by - 28, ix + 9, by, 0xFF4C1D95);
        ctx.drawBorder(ix - 9, by - 28, 18, 28, 0xFFA855F7);
        // Cabeza resaltada en verde + mira
        ctx.fill(ix - 7, by - 40, ix + 7, by - 28, 0xFF7E22CE);
        ctx.drawBorder(ix - 8, by - 41, 16, 14, SAFE_LINE);
        ctx.fill(ix + 1, by - 36, ix + 4, by - 34, BOSS_GOLD);
    }

    private static void drawPlayer(DrawContext ctx, float x, float y, boolean facingRight, boolean withShield, boolean safeGlow) {
        int ix = Math.round(x);
        int iy = Math.round(y);
        if (safeGlow) {
            ctx.drawBorder(ix - 6, iy - 10, 12, 19, SAFE_LINE);
        }
        ctx.fill(ix - 4, iy - 8, ix + 4, iy + 7, 0xFF052216);
        // Cabeza con ojos hacia la dirección a la que mira
        ctx.fill(ix - 3, iy - 7, ix + 3, iy - 2, PLAYER_SKIN);
        int eyeX = facingRight ? ix + 1 : ix - 2;
        ctx.fill(eyeX, iy - 5, eyeX + 1, iy - 4, 0xFF0F172A);
        // Camisa verde y pantalón azul
        ctx.fill(ix - 3, iy - 1, ix + 3, iy + 3, PLAYER_SHIRT);
        ctx.fill(ix - 3, iy + 3, ix + 3, iy + 6, PLAYER_PANTS);

        if (withShield) {
            int sx = facingRight ? ix + 4 : ix - 8;
            ctx.fill(sx, iy - 4, sx + 4, iy + 4, 0xFF60A5FA);
            ctx.drawBorder(sx, iy - 4, 4, 8, BOSS_GOLD);
        }
    }

    private static void drawOriginOutline(DrawContext ctx, float x, float y) {
        int ix = Math.round(x);
        int iy = Math.round(y);
        ctx.drawBorder(ix - 4, iy - 7, 8, 14, 0x88FF5959);
    }

    private static void drawNoShieldWarning(DrawContext ctx, float cx, float cy) {
        int ix = Math.round(cx) - 6;
        int iy = Math.round(cy) - 6;
        ctx.fill(ix, iy, ix + 12, iy + 12, 0xDD0B0604);
        ctx.drawBorder(ix, iy, 12, 12, DANGER_LINE);
        ctx.fill(ix + 3, iy + 2, ix + 9, iy + 9, 0xFF64748B);
        for (int d = 0; d < 7; d++) {
            ctx.fill(ix + 2 + d, iy + 2 + d, ix + 4 + d, iy + 4 + d, DANGER_LINE);
            ctx.fill(ix + 8 - d, iy + 2 + d, ix + 10 - d, iy + 4 + d, DANGER_LINE);
        }
    }

    private static void drawBottle(DrawContext ctx, float x, float y) {
        int ix = Math.round(x);
        int iy = Math.round(y);
        ctx.fill(ix - 2, iy - 3, ix + 2, iy + 3, 0xFFFACC15);
        ctx.fill(ix - 1, iy - 5, ix + 1, iy - 3, 0xFF78350F);
    }

    private static void drawMoneyStack(DrawContext ctx, float x, float y) {
        int ix = Math.round(x);
        int iy = Math.round(y);
        ctx.fill(ix - 4, iy - 3, ix + 4, iy + 3, 0xFF22C55E);
        ctx.drawBorder(ix - 4, iy - 3, 8, 6, 0xFFFEF08A);
    }

    private static void drawCrateBox(DrawContext ctx, float x, float y) {
        int ix = Math.round(x);
        int iy = Math.round(y);
        ctx.fill(ix - 6, iy - 6, ix + 6, iy + 6, 0xFFD97706);
        ctx.drawBorder(ix - 6, iy - 6, 12, 12, BOSS_GOLD);
        ctx.fill(ix - 5, iy - 1, ix + 5, iy + 1, 0xFFFDE68A);
    }

    private static void drawFolder(DrawContext ctx, float x, float y) {
        int ix = Math.round(x);
        int iy = Math.round(y);
        ctx.fill(ix - 7, iy - 3, ix - 1, iy - 5, BOSS_GOLD);
        ctx.fill(ix - 7, iy - 3, ix + 7, iy + 4, 0xFFD97706);
        ctx.drawBorder(ix - 7, iy - 3, 14, 7, BOSS_GOLD);
    }

    private static void drawSoccerBall(DrawContext ctx, float x, float y) {
        int ix = Math.round(x);
        int iy = Math.round(y);
        drawFilledDisc(ctx, x, y, 4.0F, 0xFFFFFFFF);
        ctx.fill(ix - 1, iy - 1, ix + 1, iy + 1, 0xFF0F172A);
    }

    private static void drawGiantHand(DrawContext ctx, float x, float y, boolean grabbing) {
        int ix = Math.round(x);
        int iy = Math.round(y);
        ctx.fill(ix - 7, iy - 5, ix + 7, iy + 3, 0xFF7E22CE);
        ctx.drawBorder(ix - 7, iy - 5, 14, 8, 0xFF00F5FF);
        int fingerBot = grabbing ? iy + 6 : iy + 7;
        for (int f = -5; f <= 4; f += 3) {
            ctx.fill(ix + f, iy + 3, ix + f + 2, fingerBot, 0xFFA855F7);
        }
    }

    private static void drawWaterSplash(DrawContext ctx, float x, int floorY) {
        int ix = Math.round(x);
        ctx.fill(ix - 14, floorY - 2, ix + 14, floorY + 1, WATER_BRIGHT);
        ctx.fill(ix - 9, floorY - 4, ix - 6, floorY - 2, WATER_LIGHT);
        ctx.fill(ix + 6, floorY - 4, ix + 9, floorY - 2, WATER_LIGHT);
    }

    private static void drawExplosion(DrawContext ctx, float x, float y, float progress, int color) {
        float r = 4.0F + MathHelper.clamp(progress, 0.0F, 1.0F) * 14.0F;
        drawDangerDisc(ctx, x, y, r, 0x55F97316, color);
    }

    private static void drawEyeSignal(DrawContext ctx, float x, float y, float pulse) {
        int ix = Math.round(x);
        int iy = Math.round(y);
        int rx = Math.round(7.0F + pulse * 2.0F);
        ctx.fill(ix - rx, iy - 4, ix + rx, iy + 4, 0xFF991B1B);
        ctx.drawBorder(ix - rx, iy - 4, rx * 2, 8, DANGER_LINE);
        ctx.fill(ix - 2, iy - 2, ix + 2, iy + 2, 0xFF00F5FF);
    }

    private static void drawArcSlash(DrawContext ctx, float x, float y, int color) {
        int ix = Math.round(x);
        int iy = Math.round(y);
        ctx.fill(ix - 3, iy - 6, ix - 1, iy + 6, color);
        ctx.fill(ix - 1, iy - 4, ix + 1, iy + 4, 0xFFFFFFFF);
    }

    private static void drawMiniEnemy(DrawContext ctx, float x, float y, int color) {
        int ix = Math.round(x);
        int iy = Math.round(y);
        ctx.fill(ix - 3, iy - 5, ix + 3, iy + 4, 0xFF140B06);
        ctx.fill(ix - 2, iy - 4, ix + 2, iy + 3, color);
        ctx.fill(ix - 2, iy - 3, ix, iy - 2, 0xFFFFFFFF);
    }

    private static void drawBrickWall(DrawContext ctx, float x, float y, int w, int h) {
        int ix = Math.round(x - w / 2.0F);
        int iy = Math.round(y - h / 2.0F);
        ctx.fill(ix, iy, ix + w, iy + h, 0xFF7C2D12);
        ctx.drawBorder(ix, iy, w, h, 0xFFD9C39E);
        for (int by = iy + 6; by < iy + h - 2; by += 6) {
            ctx.fill(ix + 1, by, ix + w - 1, by + 1, 0x99D9C39E);
        }
    }

    private static void drawMiniTag(DrawContext ctx, TextRenderer tr, ArenaBounds b, int cx, int y, String text, int bg, int fg) {
        float scale = 0.72F;
        int textW = Math.round(tr.getWidth(text) * scale);
        int w = textW + 6;
        int h = 9;
        int lx = MathHelper.clamp(cx - w / 2, b.ax() + 2, Math.max(b.ax() + 2, b.ax() + b.aw() - w - 2));
        int ly = MathHelper.clamp(y, b.ay() + 1, Math.max(b.ay() + 1, b.ay() + b.ah() - h - 1));
        ctx.fill(lx, ly, lx + w, ly + h, 0xCC0B0604);
        ctx.fill(lx + 1, ly + 1, lx + w - 1, ly + h - 1, bg);
        EncyclopediaTheme.drawScaledText(ctx, tr, text, lx + 3.0F, ly + 1.5F, scale, fg, false);
    }

    private static void drawArrow(DrawContext ctx, float x0, float y0, float x1, float y1, int color) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float lenSq = dx * dx + dy * dy;
        if (lenSq < 16.0F) {
            return;
        }
        float len = MathHelper.sqrt(lenSq);
        float ux = dx / len;
        float uy = dy / len;
        float tipX = x1 - ux * 5.0F;
        float tipY = y1 - uy * 5.0F;
        drawDashedLine(ctx, x0, y0, tipX, tipY, color);

        float perpX = -uy;
        float perpY = ux;
        int tx = Math.round(tipX);
        int ty = Math.round(tipY);
        ctx.fill(tx - 1, ty - 1, tx + 1, ty + 1, color);
        for (int s = 1; s <= 3; s++) {
            float bx = tipX - ux * s;
            float by = tipY - uy * s;
            int w1x = Math.round(bx + perpX * s);
            int w1y = Math.round(by + perpY * s);
            int w2x = Math.round(bx - perpX * s);
            int w2y = Math.round(by - perpY * s);
            ctx.fill(w1x, w1y, w1x + 2, w1y + 2, color);
            ctx.fill(w2x, w2y, w2x + 2, w2y + 2, color);
        }
    }

    private static void drawDashedLine(DrawContext ctx, float x0, float y0, float x1, float y1, int color) {
        int steps = 10;
        for (int i = 0; i <= steps; i += 2) {
            float t = i / (float) steps;
            int px = Math.round(MathHelper.lerp(t, x0, x1));
            int py = Math.round(MathHelper.lerp(t, y0, y1));
            ctx.fill(px - 1, py - 1, px + 1, py + 1, color);
        }
    }

    private static void drawDangerDisc(DrawContext ctx, float cx, float cy, float radius, int fillColor, int borderColor) {
        int r = Math.round(radius);
        int icx = Math.round(cx);
        int icy = Math.round(cy);
        float invR = 1.0F / Math.max(1.0F, radius);
        for (int dy = -r; dy <= r; dy += 2) {
            int lutIdx = Math.min(CHORD_STEPS, Math.round(Math.abs(dy) * invR * CHORD_STEPS));
            int dx = Math.round(radius * DISC_CHORD[lutIdx]);
            ctx.fill(icx - dx, icy + dy, icx + dx, icy + dy + 2, fillColor);
        }
        drawCircleOutline(ctx, cx, cy, radius, borderColor);
    }

    private static void drawCircleOutline(DrawContext ctx, float cx, float cy, float radius, int color) {
        if (radius <= 1.0F) {
            return;
        }
        int step = radius < 12.0F ? 2 : 1;
        for (int i = 0; i < CIRCLE_SEGMENTS; i += step) {
            int px = Math.round(cx + UNIT_COS[i] * radius);
            int py = Math.round(cy + UNIT_SIN[i] * radius);
            ctx.fill(px - 1, py - 1, px + 1, py + 1, color);
        }
    }

    private static void drawEllipseOutline(DrawContext ctx, float cx, float cy, float rx, float ry, int color) {
        if (rx <= 1.0F || ry <= 1.0F) {
            return;
        }
        for (int i = 0; i < CIRCLE_SEGMENTS; i++) {
            int px = Math.round(cx + UNIT_COS[i] * rx);
            int py = Math.round(cy + UNIT_SIN[i] * ry);
            ctx.fill(px - 1, py - 1, px + 1, py + 1, color);
        }
    }

    private static void drawFilledEllipse(DrawContext ctx, float cx, float cy, float rx, float ry, int color) {
        int iry = Math.round(ry);
        int icx = Math.round(cx);
        int icy = Math.round(cy);
        float invRy = 1.0F / Math.max(1.0F, ry);
        for (int dy = -iry; dy <= iry; dy += 2) {
            int lutIdx = Math.min(CHORD_STEPS, Math.round(Math.abs(dy) * invRy * CHORD_STEPS));
            int dx = Math.round(rx * DISC_CHORD[lutIdx]);
            ctx.fill(icx - dx, icy + dy, icx + dx, icy + dy + 2, color);
        }
    }

    private static void drawFilledDisc(DrawContext ctx, float cx, float cy, float radius, int color) {
        int r = Math.round(radius);
        int icx = Math.round(cx);
        int icy = Math.round(cy);
        float invR = 1.0F / Math.max(1.0F, radius);
        for (int dy = -r; dy <= r; dy += 2) {
            int lutIdx = Math.min(CHORD_STEPS, Math.round(Math.abs(dy) * invR * CHORD_STEPS));
            int dx = Math.round(radius * DISC_CHORD[lutIdx]);
            ctx.fill(icx - dx, icy + dy, icx + dx, icy + dy + 2, color);
        }
    }
}
