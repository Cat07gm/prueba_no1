package pruebano1.modid.client.encyclopedia;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;
import pruebano1.modid.client.encyclopedia.BossGuideData.AttackAnimationKind;

/** Renderiza diagramas tácticos animados en vivo paso a paso para cada ataque de jefe. */
public final class BossAttackIllustrationRenderer {

    private static final int BOSS_GOLD = 0xFFFFD166;
    private static final int PLAYER_EMERALD = 0xFF28A854;
    private static final int PLAYER_MINT = 0xFF86EFAC;
    private static final int DANGER_FILL = 0x44EF4444;
    private static final int DANGER_LINE = 0xFFFF5959;
    private static final int SAFE_FILL = 0x3322C55E;
    private static final int SAFE_LINE = 0xFF6EFF9A;

    private record StepCaption(String notice, String action, String counter, String hintTag) {
    }

    private record ArenaBounds(int ax, int ay, int aw, int ah) {
        float maxCircleRadius() {
            return Math.min(this.aw * 0.23F, this.ah * 0.36F);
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
            int accentColor,
            float animTimeSec
    ) {
        EncyclopediaTheme.drawDarkShowcaseAlcove(context, x, y, w, h, accentColor);
        if (w <= 16 || h <= 28) {
            return;
        }

        int ix = x + 3;
        int iy = y + 3;
        int iw = w - 6;
        int ih = h - 6;

        context.enableScissor(ix, iy, ix + iw, iy + ih);
        try {
            drawArenaBackground(context, ix, iy, iw, ih, kind);

            float cycle = (animTimeSec % 4.8F) / 4.8F;
            int stepIdx = cycle < 0.34F ? 0 : (cycle < 0.70F ? 1 : 2);
            int topBarH = 12;
            int botBarH = 13;
            int ax = ix;
            int ay = iy + topBarH;
            int aw = iw;
            int ah = Math.max(24, ih - topBarH - botBarH);

            ArenaBounds bounds = new ArenaBounds(ax, ay, aw, ah);
            StepCaption sc = renderDiagram(context, textRenderer, bounds, kind, cycle);

            drawTopStepBar(context, textRenderer, ix, iy, iw, topBarH, stepIdx);
            String botText = switch (stepIdx) {
                case 0 -> "1. AVISO: " + sc.notice();
                case 1 -> "2. ATAQUE: " + sc.action();
                default -> "3. ESQUIVA: " + sc.counter();
            };
            drawBottomStatusBar(context, textRenderer, ix, iy + ih - botBarH, iw, botBarH, botText, cycle, accentColor);
        } finally {
            context.disableScissor();
        }
    }

    private static void drawArenaBackground(DrawContext ctx, int ix, int iy, int iw, int ih, AttackAnimationKind kind) {
        String n = kind.name();
        boolean underwater = n.startsWith("DEBANI_");
        boolean anti = n.startsWith("ANTI_");
        int top = underwater ? 0xFF091B29 : (anti ? 0xFF140B21 : 0xFF1A100A);
        int bot = underwater ? 0xFF06111B : (anti ? 0xFF090512 : 0xFF25170F);
        int grid = underwater ? 0x2438BDF8 : (anti ? 0x24A855F7 : 0x229C734B);
        ctx.fillGradient(ix, iy, ix + iw, iy + ih, top, bot);
        for (int gx = ix + 16; gx < ix + iw; gx += 16) {
            ctx.fill(gx, iy, gx + 1, iy + ih, grid);
        }
        for (int gy = iy + 16; gy < iy + ih; gy += 16) {
            ctx.fill(ix, gy, ix + iw, gy + 1, grid);
        }
    }

    private static void drawTopStepBar(DrawContext ctx, TextRenderer tr, int ix, int iy, int iw, int h, int activeStep) {
        ctx.fill(ix, iy, ix + iw, iy + h, 0xCC0C0705);
        ctx.fill(ix, iy + h - 1, ix + iw, iy + h, 0x44FFE588);
        String[] labels = {"1. AVISO", "2. ATAQUE", "3. ESQUIVA"};
        int segW = iw / 3;
        for (int i = 0; i < 3; i++) {
            int sx = ix + i * segW;
            int curSegW = (i == 2) ? (ix + iw - sx) : segW;
            boolean active = (i == activeStep);
            if (active) {
                int bg = i == 0 ? 0xAA92400E : (i == 1 ? 0xAA991B1B : 0xAA166534);
                ctx.fill(sx + 1, iy + 1, sx + curSegW - 1, iy + h - 1, bg);
            }
            String txt = labels[i];
            float scale = Math.min(0.84F, (curSegW - 4.0F) / Math.max(1, tr.getWidth(txt)));
            int color = active ? 0xFFFFFFFF : 0xFF8C7762;
            EncyclopediaTheme.drawCenteredScaledText(ctx, tr, txt, sx + curSegW / 2.0F, iy + 2.5F, scale, color, false);
        }
    }

    private static void drawBottomStatusBar(
            DrawContext ctx, TextRenderer tr,
            int ix, int iy, int iw, int h,
            String text, float cycle, int accent
    ) {
        ctx.fill(ix, iy, ix + iw, iy + h, 0xDD0B0604);
        float maxW = Math.max(12.0F, iw - 8.0F);
        float naturalW = Math.max(1, tr.getWidth(text));
        float scale = MathHelper.clamp(maxW / naturalW, 0.68F, 0.86F);
        String fitted = text;
        if (naturalW * scale > maxW) {
            int trimTarget = Math.max(8, Math.round(maxW / scale) - 6);
            fitted = tr.trimToWidth(text, trimTarget) + "..";
        }
        EncyclopediaTheme.drawCenteredScaledText(ctx, tr, fitted, ix + iw / 2.0F, iy + 2.5F, scale, EncyclopediaTheme.GOLD_BRIGHT, false);
        ctx.fill(ix, iy + h - 2, ix + Math.max(2, Math.round(iw * cycle)), iy + h, accent);
    }

    private static StepCaption renderDiagram(
            DrawContext ctx, TextRenderer tr,
            ArenaBounds b,
            AttackAnimationKind kind, float cycle
    ) {
        int ax = b.ax();
        int ay = b.ay();
        int aw = b.aw();
        int ah = b.ah();
        float cx = ax + aw * 0.50F;
        float cy = ay + ah * 0.52F;
        float leftBossX = ax + aw * 0.18F;
        float rightPlayerX = ax + aw * 0.78F;
        float maxAoER = b.maxCircleRadius();

        return switch (kind) {
            case PI_DIDI_OIL_THROW -> {
                drawHumanoidBoss(ctx, tr, b, leftBossX, cy, 0xFFE6AF35, "JEFE");
                drawPillarBlock(ctx, tr, b, ax + aw * 0.48F, cy, 10, Math.round(ah * 0.54F), "COL.");
                float pX = MathHelper.lerp(cycle, leftBossX + 10, ax + aw * 0.74F);
                float pY = cy - MathHelper.sin(cycle * (float) Math.PI) * Math.min(14.0F, ah * 0.22F);
                ctx.fill(Math.round(pX) - 3, Math.round(pY) - 4, Math.round(pX) + 3, Math.round(pY) + 4, 0xFFFACC15);
                float py = ay + ah * (0.50F + 0.24F * MathHelper.sin(cycle * MathHelper.TAU));
                drawArrow(ctx, rightPlayerX, cy, rightPlayerX, py, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, rightPlayerX, py, "ZIGZAG");
                yield new StepCaption("Alza brazo con botella", "Aceite 20m + Lentitud II", "Zigzag o columna (pausa 1.5s)", "ZIGZAG");
            }
            case PI_DIDI_MONEY_SONIC -> {
                drawHumanoidBoss(ctx, tr, b, leftBossX, cy + 4, 0xFF28A854, "JEFE");
                int wallX = Math.round(ax + aw * 0.48F);
                drawPillarBlock(ctx, tr, b, wallX, cy, 10, Math.round(ah * 0.68F), "MURO");
                if (cycle < 0.62F) {
                    drawCircleOutline(ctx, leftBossX, cy - 11, Math.min(13.0F, ah * 0.22F) * (1.0F - cycle), 16, 0xFF6EFF9A);
                    drawDashedLine(ctx, leftBossX + 8, cy, wallX - 6, cy, 0xAAFFE588);
                } else {
                    ctx.fill(Math.round(leftBossX + 8), Math.round(cy) - 4, wallX - 5, Math.round(cy) + 4, 0xFF6EFF9A);
                    drawCircleOutline(ctx, wallX - 5, cy, Math.min(maxAoER, 8.0F + (cycle - 0.62F) * 28.0F), 18, DANGER_LINE);
                }
                float px = ax + aw * 0.74F;
                float py = MathHelper.lerp(MathHelper.clamp(cycle / 0.45F, 0.0F, 1.0F), cy + 10, cy - 4);
                drawArrow(ctx, px, cy + 10, px, cy - 4, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, px, py, "CUBRIR");
                yield new StepCaption("Campanadas verdes (3.4s)", "Estallido sónico 24 dmg", "Rompe visión tras muro", "CUBRIR");
            }
            case JEFRI_SUMMON_FLOAT -> {
                float lift = MathHelper.sin(cycle * (float) Math.PI) * Math.min(14.0F, ah * 0.22F);
                float bx = ax + aw * 0.30F;
                float by = cy + 4 - lift;
                drawHumanoidBoss(ctx, tr, b, bx, by, 0xFF4BB58A, "JEFRI");
                for (int i = 0; i < 3; i++) {
                    drawMiniMob(ctx, ax + aw * (0.20F + i * 0.10F), ay + ah * 0.78F, 0xFFF97316);
                }
                float py = ay + ah * (0.48F + 0.22F * MathHelper.cos(cycle * MathHelper.TAU));
                drawDashedLine(ctx, rightPlayerX - 8, py, bx + 8, by, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, rightPlayerX, py, "ARCO");
                yield new StepCaption("Flota 5-10m con hojas", "Invoca 2-6 niños hostiles", "Arco arriba y barrido abajo", "ARCO");
            }
            case JEFRI_KOTEX_RAIN -> {
                float dropY = MathHelper.lerp(cycle, ay + 6.0F, ay + ah - 10.0F);
                for (int c = 0; c < 5; c++) {
                    float kx = ax + aw * (0.14F + c * 0.18F);
                    if (c == 3) {
                        ctx.fill(Math.round(kx) - 9, ay + 4, Math.round(kx) + 9, ay + ah - 4, SAFE_FILL);
                        drawHumanoidPlayer(ctx, tr, b, kx, ay + ah - 14, "HUECO");
                    } else {
                        ctx.fill(Math.round(kx) - 8, ay + 4, Math.round(kx) + 8, ay + ah - 4, 0x22FF5959);
                        ctx.fill(Math.round(kx) - 5, Math.round(dropY) - 2, Math.round(kx) + 5, Math.round(dropY) + 2, 0xFFFFFFFF);
                        ctx.fill(Math.round(kx) - 2, Math.round(dropY) - 1, Math.round(kx) + 2, Math.round(dropY) + 1, 0xFFFF5959);
                    }
                }
                yield new StepCaption("Cuadrícula 9x9 (+12m)", "Caída vertical en rejilla", "Quédate en el hueco libre", "HUECO");
            }
            case JEFRI_TELEKINESIS_SLAM -> {
                float bx = ax + aw * 0.22F;
                drawHumanoidBoss(ctx, tr, b, bx, cy + 4, 0xFF9D1EFF, "JEFRI");
                drawDangerDisc(ctx, bx, cy + 4, Math.min(22.0F, maxAoER), DANGER_FILL, 0xFF9D1EFF);
                float px = ax + aw * 0.74F;
                float py = cycle < 0.45F
                        ? MathHelper.lerp(cycle / 0.45F, ay + ah * 0.70F, ay + ah * 0.22F)
                        : MathHelper.lerp((cycle - 0.45F) / 0.55F, ay + ah * 0.22F, ay + ah * 0.70F);
                int wx = Math.round(px);
                int wy = Math.round(ay + ah * 0.84F);
                ctx.fill(wx - 12, wy - 2, wx + 12, wy + 2, 0xFF38BDF8);
                drawHumanoidPlayer(ctx, tr, b, px, py, cycle > 0.50F ? "AGUA!" : "FLOTA");
                yield new StepCaption("Pulso grave en 18m (1.8s)", "Catapulta alto al cielo", "Sal >18m o usa Cubo de Agua", "AGUA");
            }
            case JOSE_ZOMBIE_WAVE -> {
                drawHumanoidBoss(ctx, tr, b, leftBossX, cy, 0xFF38BDF8, "JOSÉ");
                for (int i = 0; i < 4; i++) {
                    float zx = MathHelper.lerp(cycle, ax + aw * 0.30F, ax + aw * 0.56F);
                    float zy = ay + ah * (0.24F + i * 0.18F);
                    drawMiniMob(ctx, zx, zy, 0xFF4ADE80);
                }
                float px = MathHelper.lerp(cycle, ax + aw * 0.66F, ax + aw * 0.84F);
                drawArrow(ctx, ax + aw * 0.64F, cy, px, cy, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, px, cy, "ALINEA");
                yield new StepCaption("Rugido Virus-T", "3-6 zombies veloz/Fuerza I", "Retrocede y barre en línea", "ALINEA");
            }
            case JOSE_DIALECTO_PUSH -> {
                float bx = ax + aw * 0.24F;
                drawHumanoidBoss(ctx, tr, b, bx, cy, 0xFF38BDF8, "JOSÉ");
                drawCircleOutline(ctx, bx, cy, Math.min(maxAoER, 6.0F + cycle * maxAoER), 20, 0xFF60A5FA);
                float px = MathHelper.lerp(MathHelper.clamp((cycle - 0.30F) / 0.65F, 0.0F, 1.0F), ax + aw * 0.52F, ax + aw * 0.82F);
                drawArrow(ctx, ax + aw * 0.52F, cy, ax + aw * 0.82F, cy, 0xFF38BDF8);
                drawHumanoidPlayer(ctx, tr, b, px, cy, "SIN MURO");
                yield new StepCaption("Flota elevándote", "Empuje vocal gélido", "Evita tener muros detrás", "SIN MURO");
            }
            case JOSE_ICE_VOLLEY -> {
                drawHumanoidBoss(ctx, tr, b, leftBossX, cy, 0xFF60A5FA, "JOSÉ");
                for (int i = 0; i < 3; i++) {
                    float t = (cycle + i * 0.28F) % 1.0F;
                    float ox = MathHelper.lerp(t, leftBossX + 8, ax + aw * 0.84F);
                    float oy = cy + (i - 1) * Math.min(9.0F, ah * 0.14F);
                    drawFilledDisc(ctx, ox, oy, 3.5F, 0xFF93C5FD);
                }
                float py = ay + ah * (0.26F + 0.48F * (0.5F + 0.5F * MathHelper.sin(cycle * MathHelper.TAU)));
                drawHumanoidPlayer(ctx, tr, b, rightPlayerX, py, "STRAFE");
                yield new StepCaption("Apunta ráfaga helada", "Bolas de hielo (congela)", "Strafe lateral o escudo", "STRAFE");
            }
            case JOSE_GIANT_ICE_AURA -> {
                drawHumanoidBoss(ctx, tr, b, leftBossX, cy, 0xFF1D4ED8, "JOSÉ");
                drawCircleOutline(ctx, leftBossX, cy, Math.min(18.0F, maxAoER * 0.82F), 18, 0xAA38BDF8);
                float ix = ax + aw * 0.54F;
                if (cycle < 0.56F) {
                    drawFilledDisc(ctx, MathHelper.lerp(cycle / 0.56F, leftBossX + 10, ix), cy, 6.5F, 0xFF60A5FA);
                } else {
                    float r = Math.min(maxAoER, 9.0F + (cycle - 0.56F) * maxAoER);
                    drawDangerDisc(ctx, ix, cy, r, DANGER_FILL, 0xFF93C5FD);
                }
                float py = MathHelper.lerp(MathHelper.clamp(cycle / 0.52F, 0.0F, 1.0F), cy, ay + ah * 0.24F);
                drawArrow(ctx, ix + 12, cy, ix + 22, ay + ah * 0.24F, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, ix + 24, py, "JOTWILS 4/4");
                yield new StepCaption("Orbe gigante + Aura <50%", "10-11.5 cor. + Hielo r=11", "Usa Jotwils 4/4 y corre 90°", "JOTWILS");
            }
            case CHARLIE_WEAPON_RING -> {
                drawHumanoidBoss(ctx, tr, b, cx, cy, 0xFFE6AF35, "CHARLIE");
                float rr = Math.min(aw, ah) * 0.22F;
                for (int i = 0; i < 8; i++) {
                    float a = cycle * MathHelper.TAU + i * (MathHelper.TAU / 8.0F);
                    ctx.fill(Math.round(cx + MathHelper.cos(a) * rr) - 2, Math.round(cy + MathHelper.sin(a) * rr) - 2,
                            Math.round(cx + MathHelper.cos(a) * rr) + 2, Math.round(cy + MathHelper.sin(a) * rr) + 2, BOSS_GOLD);
                }
                float pa = -cycle * MathHelper.TAU * 0.75F;
                float prx = Math.min(aw * 0.34F, ah * 0.38F);
                float pry = ah * 0.35F;
                float px = cx + MathHelper.cos(pa) * prx;
                float py = cy + MathHelper.sin(pa) * pry;
                drawEllipseOutline(ctx, cx, cy, prx, pry, 0x556EFF9A);
                drawHumanoidPlayer(ctx, tr, b, px, py, "ÓRBITA");
                yield new StepCaption("Anillo de 8 armas", "Balas + Cohetes (18.5 dmg)", "Orbita continua sin frenar", "ÓRBITA");
            }
            case CHARLIE_TELEKINESIS -> {
                float bx = ax + aw * 0.24F;
                drawHumanoidBoss(ctx, tr, b, bx, cy + 4, 0xFFA855F7, "CHARLIE");
                float px = ax + aw * 0.74F;
                float py = cycle < 0.45F
                        ? MathHelper.lerp(cycle / 0.45F, ay + ah * 0.70F, ay + ah * 0.22F)
                        : MathHelper.lerp((cycle - 0.45F) / 0.55F, ay + ah * 0.22F, ay + ah * 0.70F);
                int wx = Math.round(px);
                int wy = Math.round(ay + ah * 0.84F);
                ctx.fill(wx - 12, wy - 2, wx + 12, wy + 2, 0xFF38BDF8);
                drawHumanoidPlayer(ctx, tr, b, px, py, "AGUA");
                yield new StepCaption("Efecto Epstein aéreo", "Suspende y suelta (CD 24s)", "Cubo de Agua o Perla al caer", "AGUA");
            }
            case CHARLIE_TRUMP_SHIELD -> {
                float cx1 = ax + aw * 0.24F;
                drawHumanoidBoss(ctx, tr, b, cx1, cy - 3, 0xFFD11F2A, "CHARLIE");
                drawCircleOutline(ctx, cx1, cy - 3, Math.min(15.0F, maxAoER * 0.70F), 18, BOSS_GOLD);
                float tx = ax + aw * 0.54F;
                drawHumanoidBoss(ctx, tr, b, tx, cy + 6, 0xFFF59E0B, "TRUMP");
                drawDashedLine(ctx, rightPlayerX - 8, cy + 6, tx + 8, cy + 6, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, rightPlayerX, cy + 6, "FOCO TRUMP");
                yield new StepCaption("Charlie al 50% HP", "Escudo 100% inmune", "Mata primero a Donald Trump", "FOCO TRUMP");
            }
            case TRUMP_BORDER_WALL -> {
                drawHumanoidBoss(ctx, tr, b, leftBossX, cy, 0xFFF59E0B, "TRUMP");
                drawPillarBlock(ctx, tr, b, ax + aw * 0.46F, cy, 10, Math.round(ah * 0.56F), "MURO");
                float px = ax + aw * (cycle < 0.5F ? MathHelper.lerp(cycle * 2, 0.78F, 0.58F) : MathHelper.lerp((cycle - 0.5F) * 2, 0.58F, 0.34F));
                float py = ay + ah * (cycle < 0.5F ? MathHelper.lerp(cycle * 2, 0.54F, 0.22F) : MathHelper.lerp((cycle - 0.5F) * 2, 0.22F, 0.28F));
                drawArrow(ctx, ax + aw * 0.76F, cy, px, py, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, px, py, "RODEA/PICA");
                yield new StepCaption("Alza barrera de bloques", "Corta el Salón Oval", "Rodéalo o pica salida rápida", "RODEA");
            }
            case TRUMP_LASER_STRIKE -> {
                drawHumanoidBoss(ctx, tr, b, leftBossX, cy, 0xFFEF4444, "TRUMP");
                float tx = ax + aw * 0.54F;
                float ty = cy + 6;
                if (cycle < 0.62F) {
                    ctx.fill(Math.round(tx) - 3, ay + 4, Math.round(tx) + 3, Math.round(ty), 0xAAFF5959);
                    drawDangerDisc(ctx, tx, ty, Math.min(14.0F, maxAoER * 0.65F), DANGER_FILL, DANGER_LINE);
                } else {
                    drawDangerDisc(ctx, tx, ty, Math.min(maxAoER, 11.0F + (cycle - 0.62F) * maxAoER), DANGER_FILL, BOSS_GOLD);
                }
                float px = MathHelper.lerp(MathHelper.clamp(cycle / 0.58F, 0.0F, 1.0F), tx, ax + aw * 0.84F);
                drawArrow(ctx, tx, ty, ax + aw * 0.84F, ty, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, px, ty, "ESPRINTA");
                yield new StepCaption("Haz rojo vertical", "Detonación orbital", "Sal en línea recta sin volver", "ESPRINTA");
            }
            case TRUMP_TARIFF_DEBUFF -> {
                drawHumanoidBoss(ctx, tr, b, cx, cy, 0xFF28A854, "TRUMP");
                drawDangerDisc(ctx, cx, cy, Math.min(maxAoER, 8.0F + cycle * maxAoER), 0x2228A854, 0xFF6EFF9A);
                float px = cx + MathHelper.lerp(cycle, 16.0F, aw * 0.34F);
                drawArrow(ctx, cx + 16.0F, cy + 4, px, cy + 4, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, px, cy + 4, "ALÉJATE");
                yield new StepCaption("Alza brazos (Arancel)", "Debuff de área cercano", "Abre distancia y usa manzana", "ALÉJATE");
            }
            case AMLO_MASACRES_RIFT -> {
                drawHumanoidBoss(ctx, tr, b, leftBossX, cy, 0xFFD11F2A, "AMLO");
                float bx = MathHelper.lerp(cycle, leftBossX + 10, ax + aw * 0.84F);
                ctx.fill(Math.round(leftBossX + 10), Math.round(cy) - 8, Math.round(bx), Math.round(cy) + 8, DANGER_FILL);
                drawCircleOutline(ctx, bx, cy, 8.0F, 16, BOSS_GOLD);
                float py = MathHelper.lerp(MathHelper.clamp(cycle / 0.50F, 0.0F, 1.0F), cy, ay + ah * 0.24F);
                drawArrow(ctx, ax + aw * 0.56F, cy, ax + aw * 0.56F, ay + ah * 0.24F, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, ax + aw * 0.56F, py, "90° LADO");
                yield new StepCaption("Línea frontal al suelo", "Grieta explosiva recta", "Sal 90° lateral, nunca atrás", "90° LADO");
            }
            case AMLO_ABRAZOS_PULL -> {
                float bx = ax + aw * 0.28F;
                drawHumanoidBoss(ctx, tr, b, bx, cy, 0xFFEC4899, "AMLO");
                drawCircleOutline(ctx, bx, cy, Math.max(6.0F, maxAoER * (1.0F - cycle * 0.72F)), 20, 0xFFF472B6);
                float px = ax + aw * 0.72F;
                float py = MathHelper.lerp(cycle, cy, ay + ah * 0.26F);
                drawArrow(ctx, px, cy, px + 8, py, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, px + 6, py, "DIAGONAL");
                yield new StepCaption("Pulso magnético frontal", "Atracción + Debilidad", "Esprinta diagonal o escudo", "DIAGONAL");
            }
            case AMLO_BECAS_CARDS -> drawCardFanDiagram(ctx, tr, b, cycle, 0xFF9E1620, "AMLO", "Clava 0 vel + Lentitud V", "HUECO");
            case AMLO_DESPENSA_DROP -> {
                drawHumanoidBoss(ctx, tr, b, leftBossX, cy + 6, 0xFFF59E0B, "AMLO");
                float tx = ax + aw * 0.56F;
                float ty = cy + 8;
                drawDangerDisc(ctx, tx, ty, Math.min(15.0F, maxAoER * 0.65F), DANGER_FILL, DANGER_LINE);
                float boxX = MathHelper.lerp(cycle, leftBossX, tx);
                float boxY = MathHelper.lerp(cycle, cy + 4, ty) - MathHelper.sin(cycle * (float) Math.PI) * Math.min(24.0F, ah * 0.36F);
                ctx.fill(Math.round(boxX) - 6, Math.round(boxY) - 6, Math.round(boxX) + 6, Math.round(boxY) + 6, 0xFFD97706);
                ctx.drawBorder(Math.round(boxX) - 6, Math.round(boxY) - 6, 12, 12, BOSS_GOLD);
                float px = MathHelper.lerp(MathHelper.clamp(cycle / 0.58F, 0.0F, 1.0F), tx, ax + aw * 0.84F);
                drawArrow(ctx, tx, ty, ax + aw * 0.84F, ty, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, px, ty, "SAL CÍRCULO");
                yield new StepCaption("Arco parabólico DIF", "Aplastamiento en área", "Sal del círculo de impacto", "SAL");
            }
            case CLAUDIA_SONIC_POINT -> {
                drawHumanoidBoss(ctx, tr, b, leftBossX, cy, 0xFF881337, "CLAUDIA");
                int wallX = Math.round(ax + aw * 0.88F);
                drawPillarBlock(ctx, tr, b, wallX, cy, 8, Math.round(ah * 0.72F), "PARED");
                ctx.drawBorder(wallX - 4, Math.round(cy - ah * 0.36F), 8, Math.round(ah * 0.72F), DANGER_LINE);
                if (cycle < 0.45F) {
                    drawDashedLine(ctx, leftBossX + 8, cy, wallX - 4, cy, DANGER_LINE);
                } else {
                    ctx.fill(Math.round(leftBossX + 8), Math.round(cy) - 4, wallX - 4, Math.round(cy) + 4, BOSS_GOLD);
                    ctx.fill(Math.round(leftBossX + 8), Math.round(cy) - 1, wallX - 4, Math.round(cy) + 1, 0xFFFFFFFF);
                }
                float py = MathHelper.lerp(MathHelper.clamp(cycle / 0.45F, 0.0F, 1.0F), cy, ay + ah * 0.24F);
                drawArrow(ctx, ax + aw * 0.58F, cy, ax + aw * 0.58F, ay + ah * 0.24F, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, ax + aw * 0.58F, py, "SIN PARED");
                yield new StepCaption("Láser guinda (0.9s)", "Rayo 18m + Choque muro", "Sal lateral y evita paredes", "SIN MURO");
            }
            case CLAUDIA_CARPETA_SLAM -> {
                float bx = ax + aw * 0.26F;
                drawHumanoidBoss(ctx, tr, b, bx, cy + 4, 0xFFD97706, "CLAUDIA");
                float fy = cycle < 0.36F ? (cy - 12) : (cy + 2);
                ctx.fill(Math.round(bx) - 9, Math.round(fy) - 4, Math.round(bx) + 9, Math.round(fy) + 4, 0xFFD97706);
                ctx.drawBorder(Math.round(bx) - 9, Math.round(fy) - 4, 18, 8, BOSS_GOLD);
                if (cycle >= 0.36F) {
                    float wave = (cycle - 0.36F) / 0.64F;
                    drawEllipseOutline(ctx, bx, cy + 8, 8.0F + wave * aw * 0.54F, Math.min(ah * 0.32F, 5.0F + wave * ah * 0.24F), BOSS_GOLD);
                }
                float jump = (cycle > 0.60F && cycle < 0.88F) ? MathHelper.sin(((cycle - 0.60F) / 0.28F) * (float) Math.PI) * Math.min(16.0F, ah * 0.26F) : 0.0F;
                drawHumanoidPlayer(ctx, tr, b, rightPlayerX, cy + 4 - jump, jump > 2.0F ? "¡SALTA!" : "ESPERA");
                yield new StepCaption("Balones + Carpeta arriba", "Onda ámbar (2 en Fase 2)", "Aléjate >6.5m y SALTA ondas", "SALTA");
            }
            case CLAUDIA_VORTEX_LEVITATE -> {
                float bx = ax + aw * 0.26F;
                drawHumanoidBoss(ctx, tr, b, bx, cy + 4, 0xFF9E1620, "CLAUDIA");
                drawCircleOutline(ctx, bx, cy + 4, Math.min(maxAoER, 20.0F * (1.0F - 0.35F * cycle)), 20, 0xFFFACC15);
                float px = ax + aw * 0.72F;
                float py = cycle < 0.52F
                        ? MathHelper.lerp(cycle / 0.52F, ay + ah * 0.70F, ay + ah * 0.24F)
                        : MathHelper.lerp((cycle - 0.52F) / 0.48F, ay + ah * 0.24F, ay + ah * 0.70F);
                drawMiniMob(ctx, ax + aw * 0.48F, ay + ah * 0.76F, 0xFFF97316);
                ctx.fill(Math.round(px) - 10, Math.round(ay + ah * 0.80F), Math.round(px) + 10, Math.round(ay + ah * 0.85F), 0xFF38BDF8);
                drawHumanoidPlayer(ctx, tr, b, px, py, "AGUA + LIMPIA");
                yield new StepCaption("Carpeta abierta + Tirón", "Azote + Invoca escoltas", "Amortigua caída; limpia mobs", "AGUA");
            }
            case CLAUDIA_CARD_FAN -> drawCardFanDiagram(ctx, tr, b, cycle, 0xFF881337, "CLAUDIA", "3 abanicos (4-5) Lentitud II", "HUECOS");
            case CLAUDIA_GROUND_SEALS -> {
                drawHumanoidBoss(ctx, tr, b, leftBossX, cy, 0xFF881337, "CLAUDIA");
                float sx = ax + aw * 0.52F;
                float sy = cy + 2;
                float rSeal = Math.min(14.0F, maxAoER * 0.65F);
                if (cycle < 0.62F) {
                    drawDangerDisc(ctx, sx, sy, rSeal, DANGER_FILL, 0xFFFACC15);
                    drawCircleOutline(ctx, sx, sy, rSeal * (1.0F - cycle / 0.62F), 16, DANGER_LINE);
                } else {
                    ctx.fill(Math.round(sx) - 9, ay + 4, Math.round(sx) + 9, Math.round(sy) + 6, 0xCCFF5959);
                }
                float px = MathHelper.lerp(MathHelper.clamp(cycle / 0.54F, 0.0F, 1.0F), sx, ax + aw * 0.84F);
                drawArrow(ctx, sx, sy, ax + aw * 0.84F, sy, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, px, sy, "SAL 2.6m");
                yield new StepCaption("Círculos bajo tus pies (1.8s)", "Pilares verticales (2x F2)", "Sal del borde antes que cierre", "SAL");
            }
            case CLAUDIA_FLASH_STEP -> {
                float startX = ax + aw * 0.20F;
                float dashX = ax + aw * 0.48F;
                if (cycle < 0.34F) {
                    drawHumanoidBoss(ctx, tr, b, startX, cy, 0xFF881337, "CLAUDIA");
                } else {
                    drawDashedLine(ctx, startX, cy, dashX, cy, 0xFFFACC15);
                    drawHumanoidBoss(ctx, tr, b, dashX, cy, 0xFF881337, "CLAUDIA");
                    drawDangerDisc(ctx, dashX, cy, Math.min(maxAoER, 22.0F), DANGER_FILL, DANGER_LINE);
                }
                float px = MathHelper.lerp(MathHelper.clamp((cycle - 0.32F) / 0.44F, 0.0F, 1.0F), ax + aw * 0.62F, ax + aw * 0.86F);
                drawArrow(ctx, ax + aw * 0.62F, cy, ax + aw * 0.86F, cy, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, px, cy, "SIN ESCUDO");
                yield new StepCaption("TP dorado a tu lado (0.5s)", "Tajo 360° rompe-escudos", "Sal >4.5m y baja el escudo", "SIN ESCUDO");
            }
            case NINA_SOCCER_SHOTS -> {
                drawHumanoidBoss(ctx, tr, b, leftBossX, cy, 0xFF28A854, "NIÑA");
                drawFilledDisc(ctx, MathHelper.lerp(cycle, leftBossX + 8, ax + aw * 0.84F), cy, 4.0F, 0xFFFFFFFF);
                float px = MathHelper.lerp(cycle, rightPlayerX, ax + aw * 0.42F);
                float py = MathHelper.lerp(cycle, cy, ay + ah * 0.24F);
                drawArrow(ctx, rightPlayerX, cy, px, py, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, px, py, "DIAGONAL");
                yield new StepCaption("Prepara pelotazo rápido", "Balón con rebote y empuje", "Avanza en diagonal o escudo", "DIAGONAL");
            }
            case DEBANI_WHIRLPOOL -> {
                drawHumanoidBoss(ctx, tr, b, cx, cy, 0xFF06B6D4, "DEBANI");
                float maxR = maxAoER;
                if (cycle < 0.68F) {
                    drawDangerDisc(ctx, cx, cy, maxR, DANGER_FILL, 0xFF22D3EE);
                    for (int r = 0; r < 3; r++) {
                        float tRing = ((r / 3.0F) + cycle * 1.4F) % 1.0F;
                        float rad = Math.max(4.0F, maxR * (1.0F - tRing));
                        drawCircleOutline(ctx, cx, cy, rad, 20, r % 2 == 0 ? 0xFF22D3EE : 0xFF8B5CF6);
                    }
                } else {
                    float burstT = (cycle - 0.68F) / 0.32F;
                    drawDangerDisc(ctx, cx, cy, Math.min(maxR * 1.15F, maxR * (0.65F + burstT * 0.50F)), 0x6622D3EE, DANGER_LINE);
                }
                float px = cx + MathHelper.lerp(cycle, maxR * 0.65F, aw * 0.35F);
                float py = cy + MathHelper.lerp(cycle, 4.0F, -ah * 0.26F);
                drawArrow(ctx, cx + maxR * 0.65F, cy + 4.0F, px, py, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, px, py, "SAL >10m");
                yield new StepCaption("Embudo 3D gira 4s (15m)", "Succión + Estallido 17 dmg", "Nada diagonal fuera de 9.5m", "SAL >10m");
            }
            case DEBANI_HYDRO_DASH -> {
                float startX = ax + aw * 0.20F;
                float endX = ax + aw * 0.84F;
                float bx = cycle < 0.36F ? startX : MathHelper.lerp((cycle - 0.36F) / 0.64F, startX, endX);
                if (cycle < 0.36F) {
                    ctx.fill(Math.round(startX), Math.round(cy) - 6, Math.round(endX), Math.round(cy) + 6, DANGER_FILL);
                    drawDashedLine(ctx, startX + 8, cy, endX, cy, 0xFF22D3EE);
                    for (int r = 1; r <= 3; r++) {
                        float rx = MathHelper.lerp(r * 0.26F, startX + 8, endX);
                        drawCircleOutline(ctx, rx, cy, 6.0F, 14, 0xFF38BDF8);
                    }
                } else {
                    ctx.fill(Math.round(startX), Math.round(cy) - 4, Math.round(bx), Math.round(cy) + 4, 0x8822D3EE);
                    drawCircleOutline(ctx, bx + 4, cy, 7.0F, 14, 0xFF67E8F9);
                }
                drawHumanoidBoss(ctx, tr, b, bx, cy, 0xFF38BDF8, "DEBANI");
                float pX = ax + aw * 0.68F;
                float py = MathHelper.lerp(MathHelper.clamp(cycle / 0.42F, 0.0F, 1.0F), cy, ay + ah * 0.22F);
                drawArrow(ctx, pX, cy, pX, ay + ah * 0.22F, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, pX, py, "ARRIBA/ABAJO");
                yield new StepCaption("Láser cian + 3 anillos", "2–3 embestidas de 20 dmg", "Nada arriba o abajo del eje", "ARRIBA/ABAJO");
            }
            case DEBANI_WATER_BOLTS -> {
                float bx = ax + aw * 0.18F;
                drawHumanoidBoss(ctx, tr, b, bx, cy, 0xFF06B6D4, "DEBANI");
                float maxSpread = Math.min(0.22F, (float) Math.atan2(ah * 0.34F, Math.max(24.0F, aw * 0.56F)) / 2.0F);
                float dist = cycle * aw * 0.62F;
                for (int i = -2; i <= 2; i++) {
                    float ang = i * maxSpread;
                    float cos = MathHelper.cos(ang);
                    float sin = MathHelper.sin(ang);
                    float pxBolt = bx + cos * dist;
                    float pyBolt = cy + sin * dist;
                    float tailX = bx + cos * Math.max(0.0F, dist - 7.0F);
                    float tailY = cy + sin * Math.max(0.0F, dist - 7.0F);
                    drawDashedLine(ctx, tailX, tailY, pxBolt, pyBolt, 0x888B5CF6);
                    drawFilledDisc(ctx, pxBolt, pyBolt, 2.8F, (i % 2 == 0) ? 0xFF22D3EE : 0xFFA855F7);
                }
                float gapY = cy + MathHelper.sin(maxSpread * 0.5F) * (aw * 0.56F);
                float dodgeT = MathHelper.clamp((cycle - 0.15F) / 0.55F, 0.0F, 1.0F);
                float playerY = MathHelper.clamp(MathHelper.lerp(dodgeT, cy, gapY), ay + 12.0F, ay + ah - 12.0F);
                drawArrow(ctx, rightPlayerX, cy, rightPlayerX, playerY, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, rightPlayerX, playerY, "NADA 3D");
                yield new StepCaption("Abanico 5-7 proyectiles", "15 dmg + drena -45 aire", "Nada arriba/abajo entre huecos", "NADA 3D");
            }
            case DEBANI_GEYSER_ERUPTION -> {
                int floorY = ay + ah - 6;
                ctx.fill(ax + 4, floorY, ax + aw - 4, floorY + 2, 0xFF164E63);
                drawHumanoidBoss(ctx, tr, b, leftBossX, ay + ah * 0.42F, 0xFF06B6D4, "DEBANI");
                float gx = ax + aw * 0.52F;
                float gy = floorY - 3.0F;
                if (cycle < 0.58F) {
                    float pulse = cycle / 0.58F;
                    drawFilledEllipse(ctx, gx, gy, 15.0F, 5.0F, DANGER_FILL);
                    drawEllipseOutline(ctx, gx, gy, 15.0F, 5.0F, 0xFFFACC15);
                    drawEllipseOutline(ctx, gx, gy, Math.max(3.0F, 15.0F * (1.0F - pulse)), Math.max(1.5F, 5.0F * (1.0F - pulse)), DANGER_LINE);
                    float bubbleY = gy - 4.0F - pulse * (ah * 0.35F);
                    drawCircleOutline(ctx, gx - 4, bubbleY, 2.5F, 10, 0xFF67E8F9);
                    drawCircleOutline(ctx, gx + 5, bubbleY - 4.0F, 2.0F, 10, 0xFF22D3EE);
                } else {
                    ctx.fill(Math.round(gx) - 8, ay + 6, Math.round(gx) + 8, floorY, 0xBB38BDF8);
                    ctx.fill(Math.round(gx) - 3, ay + 6, Math.round(gx) + 3, floorY, 0xCCECFEFF);
                    ctx.drawBorder(Math.round(gx) - 8, ay + 6, 16, floorY - ay - 6, 0xFFFFFFFF);
                }
                float moveT = MathHelper.clamp(cycle / 0.50F, 0.0F, 1.0F);
                float py = MathHelper.lerp(moveT, gy - 8.0F, ay + ah * 0.25F);
                float px = MathHelper.lerp(moveT, gx, ax + aw * 0.80F);
                drawArrow(ctx, gx, gy - 8.0F, ax + aw * 0.80F, ay + ah * 0.25F, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, px, py, "SUBE >5.5m");
                yield new StepCaption("Marcas presurizadas (1.7s)", "Pilar 14m (18.5-21 dmg)", "Sal de la marca o nada alto", "SUBE >5.5m");
            }
            case DEBANI_SONAR_PULSE -> {
                float bx = ax + aw * 0.20F;
                float sonarY = cy + 6.0F;
                drawHumanoidBoss(ctx, tr, b, bx, sonarY, 0xFF22D3EE, "DEBANI");
                if (cycle < 0.44F) {
                    float chargeR = 4.0F + 6.0F * (1.0F - cycle / 0.44F);
                    drawCircleOutline(ctx, bx + 5, sonarY - 1, chargeR, 14, 0xFF67E8F9);
                    drawDashedLine(ctx, bx + 8, sonarY, ax + aw * 0.88F, sonarY, 0xFF22D3EE);
                } else {
                    float beamT = (cycle - 0.44F) / 0.56F;
                    ctx.fill(Math.round(bx + 8), Math.round(sonarY - 3), Math.round(ax + aw * 0.88F), Math.round(sonarY + 3), 0xAA38BDF8);
                    ctx.fill(Math.round(bx + 8), Math.round(sonarY - 1), Math.round(ax + aw * 0.88F), Math.round(sonarY + 1), 0xFFFFFFFF);
                    float rx = 12.0F + beamT * (aw * 0.62F);
                    float ry = 4.0F + beamT * 5.0F;
                    drawEllipseOutline(ctx, bx, sonarY + 2.0F, rx, ry, DANGER_LINE);
                }
                float py = MathHelper.lerp(MathHelper.clamp(cycle / 0.46F, 0.0F, 1.0F), sonarY, ay + ah * 0.22F);
                drawArrow(ctx, rightPlayerX, sonarY, rightPlayerX, ay + ah * 0.22F, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, rightPlayerX, py, "CAMBIA Y");
                yield new StepCaption("Carga sónica 1.1s en pecho", "Haz 18m + Anillo horizontal", "Sube o baja >1.5m en agua", "CAMBIA Y");
            }
            case DEBANI_ABYSSAL_AMBUSH -> {
                float startX = ax + aw * 0.20F;
                float dashX = ax + aw * 0.48F;
                if (cycle < 0.34F) {
                    drawHumanoidBoss(ctx, tr, b, startX, cy, 0xFFE11D48, "DEBANI");
                    drawCircleOutline(ctx, startX, cy, 8.0F + (cycle / 0.34F) * 6.0F, 12, 0xAA0F172A);
                } else {
                    drawDashedLine(ctx, startX, cy, dashX, cy, 0xFF22D3EE);
                    drawHumanoidBoss(ctx, tr, b, dashX, cy, 0xFFE11D48, "DEBANI");
                    drawDangerDisc(ctx, dashX, cy, Math.min(maxAoER, 20.0F), DANGER_FILL, DANGER_LINE);
                }
                float px = MathHelper.lerp(MathHelper.clamp((cycle - 0.32F) / 0.44F, 0.0F, 1.0F), ax + aw * 0.62F, ax + aw * 0.86F);
                drawArrow(ctx, ax + aw * 0.62F, cy, ax + aw * 0.86F, cy, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, px, cy, "SIN ESCUDO");
                yield new StepCaption("TP en tinta (0.9s giro)", "Tajo 360° 4.4m rompe-escudo", "Aléjate rápido sin escudo", "SIN ESCUDO");
            }
            case DEBANI_ABYSSAL_BLACKOUT -> {
                ctx.fill(ax, ay, ax + aw, ay + ah, 0xAA020617);
                float r1 = Math.min(aw, ah) * 0.20F + MathHelper.sin(cycle * MathHelper.TAU) * 2.5F;
                float r2 = Math.min(aw, ah) * 0.31F;
                drawHumanoidBoss(ctx, tr, b, cx, cy, 0xFF7E22CE, "DEBANI F2");
                drawCircleOutline(ctx, cx, cy, r1, 18, 0xFF22D3EE);
                drawCircleOutline(ctx, cx, cy, r2, 22, 0xFFA855F7);
                drawMiniMob(ctx, ax + aw * 0.14F, ay + ah * 0.78F, 0xFFE11D48);
                float px = cx + MathHelper.cos(cycle * MathHelper.TAU) * (aw * 0.32F);
                float py = cy + MathHelper.sin(cycle * MathHelper.TAU) * (ah * 0.24F);
                drawHumanoidPlayer(ctx, tr, b, px, py, "SIGUE BRILLO");
                yield new StepCaption("Debani <50% HP (875 HP)", "Apagón + Violeta + Mobs", "Guíate por los anillos neón", "SIGUE BRILLO");
            }
            case ANTI_GLITCH_CLONES -> {
                drawHumanoidBoss(ctx, tr, b, cx, cy - 6, 0xFF00F5FF, "ANTI");
                drawCircleOutline(ctx, cx, cy - 6, Math.min(14.0F, maxAoER * 0.62F), 16, 0xFF9D1EFF);
                float c1x = ax + aw * 0.20F;
                float c2x = ax + aw * 0.80F;
                drawHumanoidBoss(ctx, tr, b, c1x, cy + 10, 0xFF9D1EFF, "CLON");
                drawHumanoidBoss(ctx, tr, b, c2x, cy + 10, 0xFF9D1EFF, "CLON");
                drawDashedLine(ctx, ax + aw * 0.48F, cy + 12, c2x - 8, cy + 10, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, ax + aw * 0.48F, cy + 12, "MATA CLONES");
                yield new StepCaption("Barrera protectora activa", "Clones de jefes pasados", "Elimina primero a los clones", "CLONES");
            }
            case ANTI_BLINK_STRIKE -> {
                float sx = ax + aw * 0.22F;
                float dx = ax + aw * 0.56F;
                if (cycle < 0.30F) {
                    drawHumanoidBoss(ctx, tr, b, sx, cy, 0xFF06B6D4, "ANTI");
                } else {
                    drawDashedLine(ctx, sx, cy, dx, cy, 0xFF00F5FF);
                    drawHumanoidBoss(ctx, tr, b, dx, cy, 0xFF06B6D4, "ANTI");
                    drawDangerDisc(ctx, dx, cy, Math.min(18.0F, maxAoER * 0.85F), DANGER_FILL, DANGER_LINE);
                }
                float py = MathHelper.lerp(MathHelper.clamp((cycle - 0.28F) / 0.40F, 0.0F, 1.0F), cy, ay + ah * 0.24F);
                drawArrow(ctx, ax + aw * 0.72F, cy, ax + aw * 0.72F, ay + ah * 0.24F, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, ax + aw * 0.72F, py, "SALTO LADO");
                yield new StepCaption("Parpadeo tras espalda", "Tajo cercano 18-24 dmg", "Desplázate al instante", "MUÉVETE");
            }
            case ANTI_GLITCH_BARRAGE -> drawCardFanDiagram(ctx, tr, b, cycle, 0xFF00F5FF, "ANTI", "3/5/9 orbes en abanico", "STRAFE");
            case ANTI_VOID_VORTEX -> {
                drawHumanoidBoss(ctx, tr, b, cx, cy, 0xFF8B5CF6, "ANTI");
                drawDangerDisc(ctx, cx, cy, Math.min(20.0F, maxAoER), DANGER_FILL, 0xFF00F5FF);
                if (cycle > 0.58F) {
                    float maxDist = Math.min(aw * 0.36F, ah * 0.42F);
                    for (int i = 0; i < 8; i++) {
                        float a = i * (MathHelper.TAU / 8.0F);
                        float dist = 8.0F + ((cycle - 0.58F) / 0.42F) * maxDist;
                        drawFilledDisc(ctx, cx + MathHelper.cos(a) * dist, cy + MathHelper.sin(a) * dist, 2.5F, 0xFF00F5FF);
                    }
                }
                float px = cx + MathHelper.lerp(cycle, 14.0F, aw * 0.36F);
                drawArrow(ctx, cx + 14.0F, cy, px, cy, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, px, cy, "FUERA >7.5m");
                yield new StepCaption("Atracción hacia portal 7m", "2 tajos + 8 orbes rasantes", "Sal de los 7.2m y esquiva orbes", "FUERA");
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
                    drawHumanoidBoss(ctx, tr, b, pts[i][0], pts[i][1], gold ? 0xFFFACC15 : 0xFF7E22CE, gold ? "DORADO!" : "FALSO");
                    if (cycle > 0.56F) {
                        drawDashedLine(ctx, pts[i][0], pts[i][1], cx, cy, DANGER_LINE);
                    }
                }
                float px = MathHelper.lerp(MathHelper.clamp(cycle / 0.55F, 0.0F, 1.0F), cx, pts[3][0] - 12);
                drawArrow(ctx, cx, cy, pts[3][0] - 14, cy, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, px, cy, "PEGA DORADO");
                yield new StepCaption("3 morados + 1 DORADO", "4 láseres hacia el centro", "Golpea al clon DORADO rápido", "DORADO");
            }
            case ANTI_GIANT_SLAM -> {
                drawHumanoidBoss(ctx, tr, b, leftBossX, cy + 4, 0xFFA855F7, "ANTI F2");
                float wave = cycle < 0.35F ? 0.0F : ((cycle - 0.35F) / 0.65F);
                if (wave > 0.0F) {
                    drawEllipseOutline(ctx, leftBossX, cy + 8, 8.0F + wave * aw * 0.64F, Math.min(ah * 0.32F, 5.0F + wave * ah * 0.24F), 0xFF00F5FF);
                }
                float jump = (cycle > 0.58F && cycle < 0.86F) ? MathHelper.sin(((cycle - 0.58F) / 0.28F) * (float) Math.PI) * Math.min(16.0F, ah * 0.26F) : 0.0F;
                drawHumanoidPlayer(ctx, tr, b, rightPlayerX, cy + 4 - jump, jump > 2.0F ? "¡SALTA!" : "ATENTO");
                yield new StepCaption("Se eleva para pisotón", "Onda glitch de alta vel.", "Salta limpio sobre la onda", "SALTA");
            }
            case ANTI_ERROR_PILLARS -> {
                drawHumanoidBoss(ctx, tr, b, leftBossX, cy, 0xFFEC4899, "ANTI");
                float px1 = ax + aw * 0.52F;
                float py1 = cy + 6;
                if (cycle < 0.56F) {
                    ctx.fill(Math.round(px1) - 10, Math.round(py1) - 6, Math.round(px1) + 10, Math.round(py1) + 6, DANGER_FILL);
                    ctx.drawBorder(Math.round(px1) - 10, Math.round(py1) - 6, 20, 12, 0xFF00F5FF);
                } else {
                    ctx.fill(Math.round(px1) - 8, ay + 4, Math.round(px1) + 8, Math.round(py1) + 4, 0xCC9D1EFF);
                }
                float px = MathHelper.lerp(MathHelper.clamp(cycle / 0.50F, 0.0F, 1.0F), px1, ax + aw * 0.84F);
                drawArrow(ctx, px1, py1, ax + aw * 0.84F, py1, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, px, py1, "CAMINA FUERA");
                yield new StepCaption("Cuadros glitch bajo pies", "3/6 pilares erupcionan", "Camina fuera al aparecer", "FUERA");
            }
            case ANTI_COLOSSAL_CRUSH -> {
                float h1x = ax + aw * 0.24F;
                float h2x = ax + aw * 0.58F;
                int half = Math.min(16, Math.round(ah * 0.26F));
                for (float hx : new float[]{h1x, h2x}) {
                    ctx.fill(Math.round(hx) - half, Math.round(cy) - half, Math.round(hx) + half, Math.round(cy) + half, DANGER_FILL);
                    ctx.drawBorder(Math.round(hx) - half, Math.round(cy) - half, half * 2, half * 2, DANGER_LINE);
                    if (cycle > 0.60F) {
                        int inner = Math.max(4, half - 5);
                        ctx.fill(Math.round(hx) - inner, Math.round(cy) - inner, Math.round(hx) + inner, Math.round(cy) + inner, 0xFF9D1EFF);
                    }
                }
                float px = MathHelper.lerp(MathHelper.clamp(cycle / 0.55F, 0.0F, 1.0F), h2x, ax + aw * 0.88F);
                drawArrow(ctx, h2x, cy, ax + aw * 0.88F, cy, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, px, cy, "SAL >6.5m");
                yield new StepCaption("2 sombras gigantes (2.4s)", "Aplastamiento rompe-tótem", "Sal de ambos cuadrados ya", "SAL >6.5m");
            }
            case ANTI_COLOSSAL_GRAB -> {
                drawHumanoidBoss(ctx, tr, b, ax + aw * 0.20F, cy, 0xFF9D1EFF, "MANO");
                drawCircleOutline(ctx, ax + aw * 0.48F, cy, Math.min(14.0F, maxAoER * 0.65F), 16, 0xFF9D1EFF);
                float shake = cycle < 0.65F ? MathHelper.sin(cycle * 55.0F) * 2.5F : 0.0F;
                float px = cycle < 0.65F ? (ax + aw * 0.48F + shake) : MathHelper.lerp((cycle - 0.65F) / 0.35F, ax + aw * 0.48F, ax + aw * 0.72F);
                drawHumanoidPlayer(ctx, tr, b, px, cy, "[ESPACIO] x28");
                drawHumanoidPlayer(ctx, tr, b, ax + aw * 0.86F, ay + ah * 0.30F, "ALIADO");
                drawDashedLine(ctx, ax + aw * 0.82F, ay + ah * 0.30F, ax + aw * 0.54F, cy, SAFE_LINE);
                yield new StepCaption("Atrapa 1-2 jugadores (8s)", "Aplasta si llega a 0s", "Pulsa [ESPACIO] o flechas aliadas", "ESPACIO x28");
            }
            case ANTI_CHROMATIC_LASER -> {
                float laserX = MathHelper.lerp(MathHelper.clamp((cycle - 0.28F) / 0.72F, 0.0F, 1.0F), ax + aw * 0.14F, ax + aw * 0.86F);
                ctx.fill(ax + 4, Math.round(ay + ah * 0.70F), ax + aw - 4, Math.round(ay + ah * 0.84F), DANGER_FILL);
                ctx.fill(Math.round(laserX) - 2, ay + 6, Math.round(laserX) + 2, Math.round(ay + ah * 0.82F), 0xFFF43F5E);
                float jump = Math.abs(laserX - cx) < 22.0F ? Math.min(18.0F, ah * 0.28F) : 0.0F;
                drawHumanoidPlayer(ctx, tr, b, cx, ay + ah * 0.72F - jump, "¡SALTA!");
                yield new StepCaption("Carga 1.3s en un lado", "Barrido bajo rasante (<0.9m)", "Salta sobre el rayo o Alas Scarty", "SALTA");
            }
            case ANTI_METEOR_RINGS -> {
                float tx = ax + aw * 0.52F;
                float ty = cy + 6;
                drawDangerDisc(ctx, tx, ty, Math.min(14.0F, maxAoER * 0.65F), DANGER_FILL, DANGER_LINE);
                if (cycle < 0.52F) {
                    float my = MathHelper.lerp(cycle / 0.52F, ay + 6, ty);
                    drawFilledDisc(ctx, tx, my, 5.0F, BOSS_GOLD);
                } else {
                    float tWave = (cycle - 0.52F) / 0.48F;
                    drawEllipseOutline(ctx, tx, ty + 2, 12.0F + tWave * (aw * 0.40F), Math.min(ah * 0.30F, 5.0F + tWave * (ah * 0.24F)), BOSS_GOLD);
                }
                float jump = (cycle > 0.66F && cycle < 0.90F) ? MathHelper.sin(((cycle - 0.66F) / 0.24F) * (float) Math.PI) * Math.min(14.0F, ah * 0.22F) : 0.0F;
                drawHumanoidPlayer(ctx, tr, b, ax + aw * 0.82F, ty - jump, jump > 2.0F ? "SALTA ONDA" : "FUERA 4.2m");
                yield new StepCaption("3 marcas cada 1.1s", "Meteoro + Onda de 24m", "Sal del círculo y salta ondas", "SALTA");
            }
            case ANTI_CORRUPT_GAZE -> {
                drawHumanoidBoss(ctx, tr, b, leftBossX, cy, 0xFFD11F2A, "ANTI");
                drawCircleOutline(ctx, leftBossX, cy - 11, Math.min(7.0F, 5.0F + MathHelper.sin(cycle * MathHelper.TAU) * 2.0F), 14, DANGER_LINE);
                ctx.fill(Math.round(leftBossX) - 2, Math.round(cy - 13), Math.round(leftBossX) + 2, Math.round(cy - 9), 0xFF00F5FF);
                float px = ax + aw * 0.70F;
                drawArrow(ctx, px + 6, cy, px + 26, cy, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, px, cy, "ESPALDA ->");
                yield new StepCaption("Ojo brilla 2.5s", "21-25 dmg + Ceguera", "Gira cámara 180° dándole espalda", "ESPALDA");
            }
            case ANTI_DATA_TETHER -> {
                float p1x = ax + aw * 0.34F;
                float p2x = ax + aw * (0.54F + 0.10F * MathHelper.sin(cycle * MathHelper.TAU));
                ctx.fill(Math.round(p1x), Math.round(cy) - 1, Math.round(p2x), Math.round(cy) + 1, 0xFF00F5FF);
                drawHumanoidPlayer(ctx, tr, b, p1x, cy, "TÚ");
                drawHumanoidPlayer(ctx, tr, b, p2x, cy, "ALIADO <7m");
                yield new StepCaption("Enlace cian 8s", "Revienta si distancia >7m", "Manténganse juntos <7 bloques", "< 7m");
            }
            case ANTI_DATA_VIRUS -> {
                drawHumanoidBoss(ctx, tr, b, ax + aw * 0.16F, cy, 0xFF9D1EFF, "ANTI");
                float portX = ax + aw * 0.82F;
                drawDangerDisc(ctx, portX, cy, Math.min(14.0F, maxAoER * 0.65F), SAFE_FILL, BOSS_GOLD);
                float px = MathHelper.lerp(cycle, ax + aw * 0.36F, portX);
                drawArrow(ctx, ax + aw * 0.36F, cy, portX - 10, cy, BOSS_GOLD);
                drawHumanoidPlayer(ctx, tr, b, px, cy, "AL ANILLO ORO");
                yield new StepCaption("Brillas 8.5s con Virus", "Explota 6m o daña al jefe", "Lleva al Puerto Dorado", "PUERTO ORO");
            }
            case ANTI_PHASE3_RANGED -> {
                drawHumanoidBoss(ctx, tr, b, cx, cy, 0xFF9D1EFF, "COLOSO");
                ctx.drawBorder(Math.round(cx) - 9, Math.round(cy) - 14, 18, 9, 0xFF6EFF9A);
                drawDangerDisc(ctx, cx, cy, Math.min(20.0F, maxAoER * 0.90F), DANGER_FILL, DANGER_LINE);
                float a = cycle * MathHelper.TAU;
                float prx = Math.min(aw * 0.36F, ah * 0.40F);
                float pry = ah * 0.35F;
                float px = cx + MathHelper.cos(a) * prx;
                float py = cy + MathHelper.sin(a) * pry;
                drawDashedLine(ctx, px, py, cx, cy - 10, SAFE_LINE);
                drawHumanoidPlayer(ctx, tr, b, px, py, "CABEZA +30%");
                yield new StepCaption("Rota por los 4 bordes", "Mortal cerca de manos/pies", "Arco desde centro a la CABEZA", "CABEZA +30%");
            }
        };
    }

    private static StepCaption drawCardFanDiagram(
            DrawContext ctx, TextRenderer tr,
            ArenaBounds b, float cycle,
            int color, String bossTag, String actionDesc, String playerTag
    ) {
        float bx = b.ax() + b.aw() * 0.18F;
        float cy = b.ay() + b.ah() * 0.50F;
        drawHumanoidBoss(ctx, tr, b, bx, cy, color, bossTag);
        float maxSpread = Math.min(0.22F, (float) Math.atan2(b.ah() * 0.34F, Math.max(24.0F, b.aw() * 0.56F)) / 2.0F);
        float dist = cycle * b.aw() * 0.62F;
        for (int i = -2; i <= 2; i++) {
            float ang = i * maxSpread;
            float cxCard = bx + MathHelper.cos(ang) * dist;
            float pyCard = cy + MathHelper.sin(ang) * dist;
            ctx.fill(Math.round(cxCard) - 3, Math.round(pyCard) - 2, Math.round(cxCard) + 3, Math.round(pyCard) + 2, color);
            ctx.drawBorder(Math.round(cxCard) - 3, Math.round(pyCard) - 2, 6, 4, BOSS_GOLD);
        }
        float px = b.ax() + b.aw() * 0.76F;
        float gapY = cy + MathHelper.sin(maxSpread * 0.5F) * (b.aw() * 0.56F);
        float dodgeT = MathHelper.clamp((cycle - 0.15F) / 0.55F, 0.0F, 1.0F);
        float py = MathHelper.clamp(MathHelper.lerp(dodgeT, cy, gapY), b.ay() + 12.0F, b.ay() + b.ah() - 12.0F);
        drawArrow(ctx, px, cy, px, py, SAFE_LINE);
        drawHumanoidPlayer(ctx, tr, b, px, py, playerTag);
        return new StepCaption("Carga abanico frontal", actionDesc, "Abre distancia y pasa por hueco", playerTag);
    }

    private static void drawHumanoidBoss(DrawContext ctx, TextRenderer tr, ArenaBounds b, float x, float y, int color, String label) {
        int ix = Math.round(x);
        int iy = Math.round(y);
        ctx.fill(ix - 5, iy - 9, ix + 5, iy + 8, 0xFF140B06);
        ctx.fill(ix - 3, iy - 8, ix + 3, iy - 2, color);
        ctx.fill(ix - 4, iy - 1, ix + 4, iy + 7, color);
        ctx.drawBorder(ix - 4, iy - 1, 8, 8, BOSS_GOLD);
        int tagY = (iy - 19 >= b.ay() + 1) ? (iy - 19) : (iy + 9);
        drawTag(ctx, tr, b, ix, tagY, label, 0xFF54090F, BOSS_GOLD);
    }

    private static void drawHumanoidPlayer(DrawContext ctx, TextRenderer tr, ArenaBounds b, float x, float y, String tag) {
        int ix = Math.round(x);
        int iy = Math.round(y);
        ctx.fill(ix - 4, iy - 8, ix + 4, iy + 7, 0xFF062519);
        ctx.fill(ix - 3, iy - 7, ix + 3, iy - 2, PLAYER_MINT);
        ctx.fill(ix - 3, iy - 1, ix + 3, iy + 6, PLAYER_EMERALD);
        int tagY = (iy - 18 >= b.ay() + 1) ? (iy - 18) : (iy + 8);
        drawTag(ctx, tr, b, ix, tagY, tag, 0xFF0D4A27, 0xFFFFFFFF);
    }

    private static void drawMiniMob(DrawContext ctx, float x, float y, int color) {
        int ix = Math.round(x);
        int iy = Math.round(y);
        ctx.fill(ix - 3, iy - 4, ix + 3, iy + 4, 0xFF140B06);
        ctx.fill(ix - 2, iy - 3, ix + 2, iy + 3, color);
    }

    private static void drawPillarBlock(DrawContext ctx, TextRenderer tr, ArenaBounds b, float x, float y, int w, int h, String label) {
        int ix = Math.round(x - w / 2.0F);
        int iy = Math.round(y - h / 2.0F);
        ctx.fill(ix, iy, ix + w, iy + h, 0xFF6B4C33);
        ctx.drawBorder(ix, iy, w, h, 0xFFBCA582);
        if (label != null && !label.isEmpty()) {
            drawTag(ctx, tr, b, Math.round(x), iy + h + 2, label, 0xFF3E2918, 0xFFEADBC4);
        }
    }

    private static void drawTag(DrawContext ctx, TextRenderer tr, ArenaBounds b, int cx, int y, String text, int bg, int fg) {
        float scale = 0.80F;
        int textW = Math.round(tr.getWidth(text) * scale);
        int w = textW + 5;
        int h = 9;
        int lx = MathHelper.clamp(cx - w / 2, b.ax() + 2, Math.max(b.ax() + 2, b.ax() + b.aw() - w - 2));
        int ly = MathHelper.clamp(y, b.ay() + 1, Math.max(b.ay() + 1, b.ay() + b.ah() - h - 1));
        ctx.fill(lx, ly, lx + w, ly + h, 0xCC0B0604);
        ctx.fill(lx + 1, ly + 1, lx + w - 1, ly + h - 1, bg);
        EncyclopediaTheme.drawScaledText(ctx, tr, text, lx + 2.5F, ly + 1.5F, scale, fg, false);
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
        for (int dy = -r; dy <= r; dy += 2) {
            int dx = Math.round((float) Math.sqrt(Math.max(0.0F, radius * radius - dy * dy)));
            ctx.fill(icx - dx, icy + dy, icx + dx, icy + dy + 2, fillColor);
        }
        drawCircleOutline(ctx, cx, cy, radius, Math.max(18, Math.round(radius * 2.2F)), borderColor);
    }

    private static void drawCircleOutline(DrawContext ctx, float cx, float cy, float radius, int segments, int color) {
        if (radius <= 1.0F) {
            return;
        }
        int segs = Math.max(segments, Math.round(radius * 2.2F));
        for (int i = 0; i < segs; i++) {
            float a = (MathHelper.TAU * i) / segs;
            int px = Math.round(cx + MathHelper.cos(a) * radius);
            int py = Math.round(cy + MathHelper.sin(a) * radius);
            ctx.fill(px - 1, py - 1, px + 1, py + 1, color);
        }
    }

    private static void drawEllipseOutline(DrawContext ctx, float cx, float cy, float rx, float ry, int color) {
        if (rx <= 1.0F || ry <= 1.0F) {
            return;
        }
        int segs = Math.max(20, Math.round(Math.max(rx, ry) * 2.4F));
        for (int i = 0; i < segs; i++) {
            float a = (MathHelper.TAU * i) / segs;
            int px = Math.round(cx + MathHelper.cos(a) * rx);
            int py = Math.round(cy + MathHelper.sin(a) * ry);
            ctx.fill(px - 1, py - 1, px + 1, py + 1, color);
        }
    }

    private static void drawFilledEllipse(DrawContext ctx, float cx, float cy, float rx, float ry, int color) {
        int iry = Math.round(ry);
        int icx = Math.round(cx);
        int icy = Math.round(cy);
        for (int dy = -iry; dy <= iry; dy++) {
            float ratio = dy / Math.max(1.0F, ry);
            int dx = Math.round(rx * (float) Math.sqrt(Math.max(0.0F, 1.0F - ratio * ratio)));
            ctx.fill(icx - dx, icy + dy, icx + dx, icy + dy + 1, color);
        }
    }

    private static void drawFilledDisc(DrawContext ctx, float cx, float cy, float radius, int color) {
        int r = Math.round(radius);
        int icx = Math.round(cx);
        int icy = Math.round(cy);
        for (int dy = -r; dy <= r; dy++) {
            int dx = Math.round((float) Math.sqrt(Math.max(0.0F, radius * radius - dy * dy)));
            ctx.fill(icx - dx, icy + dy, icx + dx, icy + dy + 1, color);
        }
    }
}
