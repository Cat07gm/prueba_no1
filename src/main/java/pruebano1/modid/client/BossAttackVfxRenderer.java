package pruebano1.modid.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.ClaudiaSheinbaumEntity;
import pruebano1.modid.entity.DamaDelAbismoEntity;
import pruebano1.modid.network.BossAttackVfxPayload;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Renderizador 3D emisivo de alta frecuencia para los ataques especiales de Claudia Sheinbaum y Debani. */
public final class BossAttackVfxRenderer {

    private static final Identifier WHITE_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID, "textures/entity/guard_projectile_white.png"
    );
    private static final RenderLayer WHITE_EMISSIVE_LAYER = RenderLayer.getEntityTranslucentEmissive(WHITE_TEXTURE, false);
    private static final List<ClaudiaSheinbaumEntity> CLAUDIAS_SCRATCH = new ArrayList<>(4);
    private static final List<DamaDelAbismoEntity> DEBANIS_SCRATCH = new ArrayList<>(4);
    private static final int LIGHT_FULL = LightmapTextureManager.MAX_LIGHT_COORDINATE;
    private static final int OVERLAY_DEFAULT = OverlayTexture.DEFAULT_UV;
    private static final int MAX_ACTIVE_EFFECTS = 96;

    private record ThemePalette(
            int outerR, int outerG, int outerB,
            int innerR, int innerG, int innerB,
            int coreR, int coreG, int coreB
    ) {}

    private static final ThemePalette PALETTE_CLAUDIA_GUINDA = new ThemePalette(175, 18, 62, 250, 204, 21, 255, 251, 235);
    private static final ThemePalette PALETTE_CLAUDIA_AMBER = new ThemePalette(217, 119, 6, 253, 224, 71, 255, 255, 255);
    private static final ThemePalette PALETTE_DEBANI_CYAN = new ThemePalette(2, 132, 199, 34, 211, 238, 224, 242, 254);
    private static final ThemePalette PALETTE_DEBANI_VIOLET = new ThemePalette(126, 34, 206, 56, 189, 248, 245, 243, 255);
    private static final ThemePalette PALETTE_ANTI_GLITCH = new ThemePalette(157, 30, 255, 0, 245, 255, 255, 255, 255);

    private static final class ActiveVfx {
        final BossAttackVfxPayload payload;
        final int maxLifetime;
        int elapsedTicks = 0;

        ActiveVfx(BossAttackVfxPayload payload, int maxLifetime) {
            this.payload = payload;
            this.maxLifetime = Math.max(1, maxLifetime);
        }
    }

    private static final List<ActiveVfx> ACTIVE_EFFECTS = new ArrayList<>();

    private BossAttackVfxRenderer() {
    }

    public static void enqueue(BossAttackVfxPayload payload) {
        if (payload == null) {
            return;
        }
        int baseDur = Math.max(4, payload.durationTicks());
        int maxLife = (payload.vfxType() == BossAttackVfxPayload.TYPE_GROUND_SEAL)
                ? baseDur + 14
                : baseDur;
        synchronized (ACTIVE_EFFECTS) {
            if (ACTIVE_EFFECTS.size() >= MAX_ACTIVE_EFFECTS) {
                ACTIVE_EFFECTS.remove(0);
            }
            ACTIVE_EFFECTS.add(new ActiveVfx(payload, maxLife));
        }
    }

    public static void tick(MinecraftClient client) {
        if (client.world == null) {
            clear();
            return;
        }
        synchronized (ACTIVE_EFFECTS) {
            Iterator<ActiveVfx> it = ACTIVE_EFFECTS.iterator();
            while (it.hasNext()) {
                ActiveVfx vfx = it.next();
                vfx.elapsedTicks++;
                if (vfx.elapsedTicks >= vfx.maxLifetime) {
                    it.remove();
                }
            }
        }
    }

    public static void clear() {
        synchronized (ACTIVE_EFFECTS) {
            ACTIVE_EFFECTS.clear();
        }
    }

    private static ThemePalette paletteFor(int theme) {
        return switch (theme) {
            case BossAttackVfxPayload.THEME_CLAUDIA_AMBER_GOLD -> PALETTE_CLAUDIA_AMBER;
            case BossAttackVfxPayload.THEME_DEBANI_ABYSS_CYAN -> PALETTE_DEBANI_CYAN;
            case BossAttackVfxPayload.THEME_DEBANI_PHASE2_VIOLET -> PALETTE_DEBANI_VIOLET;
            case BossAttackVfxPayload.THEME_ANTI_GLITCH -> PALETTE_ANTI_GLITCH;
            default -> PALETTE_CLAUDIA_GUINDA;
        };
    }

    public static void renderWorld(WorldRenderContext context) {
        if (context.world() == null) {
            return;
        }
        VertexConsumerProvider consumers = context.consumers();
        if (consumers == null) {
            return;
        }

        List<ActiveVfx> snapshot;
        synchronized (ACTIVE_EFFECTS) {
            snapshot = ACTIVE_EFFECTS.isEmpty() ? List.of() : new ArrayList<>(ACTIVE_EFFECTS);
        }

        CLAUDIAS_SCRATCH.clear();
        DEBANIS_SCRATCH.clear();
        Vec3d cam = context.camera().getPos();
        pruebano1.modid.entity.ActiveBossTracker.collectClientBosses(
                context.world(), CLAUDIAS_SCRATCH, DEBANIS_SCRATCH, cam.x, cam.y, cam.z, 96.0D * 96.0D
        );

        if (snapshot.isEmpty() && CLAUDIAS_SCRATCH.isEmpty() && DEBANIS_SCRATCH.isEmpty()) {
            return;
        }

        MatrixStack matrices = context.matrixStack();
        if (matrices == null) {
            matrices = new MatrixStack();
        }
        float tickDelta = context.tickCounter().getTickDelta(false);
        float clock = context.world().getTime() + tickDelta;

        VertexConsumer vc = consumers.getBuffer(WHITE_EMISSIVE_LAYER);

        for (ActiveVfx vfx : snapshot) {
            renderTimedVfx(matrices, vc, cam, vfx, tickDelta, clock);
        }
        for (ClaudiaSheinbaumEntity claudia : CLAUDIAS_SCRATCH) {
            renderClaudiaLiveVfx(matrices, vc, cam, claudia, tickDelta);
        }
        for (DamaDelAbismoEntity debani : DEBANIS_SCRATCH) {
            renderDebaniLiveVfx(matrices, vc, cam, debani, tickDelta);
        }

        if (consumers instanceof VertexConsumerProvider.Immediate imm) {
            imm.draw(WHITE_EMISSIVE_LAYER);
        }
    }

    private static void renderTimedVfx(
            MatrixStack matrices,
            VertexConsumer vc,
            Vec3d cam,
            ActiveVfx vfx,
            float tickDelta,
            float clock
    ) {
        BossAttackVfxPayload p = vfx.payload;
        ThemePalette pal = paletteFor(p.colorTheme());
        float age = Math.min(vfx.maxLifetime, vfx.elapsedTicks + tickDelta);
        float progress = MathHelper.clamp(age / vfx.maxLifetime, 0.0F, 1.0F);
        float fade = progress < 0.2F ? (progress / 0.2F) : MathHelper.clamp(1.0F - (progress - 0.2F) / 0.8F, 0.0F, 1.0F);

        switch (p.vfxType()) {
            case BossAttackVfxPayload.TYPE_SHOCK_RING -> {
                double startR = Math.max(0.4D, p.targetX());
                double currR = MathHelper.lerp(progress, startR, Math.max(startR + 0.5D, p.radius()));
                float alphaScale = MathHelper.clamp(1.0F - progress * 0.85F, 0.05F, 1.0F);
                drawHorizontalRing(matrices, vc, cam, p.x(), p.y(), p.z(), currR, 28,
                        0.16F, clock * 6.0F, pal.outerR(), pal.outerG(), pal.outerB(), Math.round(185 * alphaScale));
                drawHorizontalRing(matrices, vc, cam, p.x(), p.y() + 0.14D, p.z(), currR * 0.96D, 24,
                        0.085F, -clock * 9.0F, pal.innerR(), pal.innerG(), pal.innerB(), Math.round(230 * alphaScale));
                drawHorizontalRing(matrices, vc, cam, p.x(), p.y() + 0.28D, p.z(), Math.max(0.25D, currR - 0.35D), 20,
                        0.045F, clock * 12.0F, pal.coreR(), pal.coreG(), pal.coreB(), Math.round(200 * alphaScale));
            }
            case BossAttackVfxPayload.TYPE_GROUND_SEAL -> {
                float chargeTicks = Math.max(1.0F, p.durationTicks());
                if (age <= chargeTicks) {
                    float chargeFrac = MathHelper.clamp(age / chargeTicks, 0.0F, 1.0F);
                    double r = p.radius();
                    int a = Math.round(135 + 110 * chargeFrac);
                    drawHorizontalRing(matrices, vc, cam, p.x(), p.y() + 0.05D, p.z(), r, 24,
                            0.095F, clock * (4.0F + 6.0F * chargeFrac), pal.outerR(), pal.outerG(), pal.outerB(), a);
                    drawHorizontalRing(matrices, vc, cam, p.x(), p.y() + 0.12D, p.z(), r * (1.0D - 0.72D * chargeFrac), 16,
                            0.07F, -clock * 10.0F, pal.innerR(), pal.innerG(), pal.innerB(), Math.min(255, a + 20));
                    // Cuadrícula en cruz giratoria interior
                    float spin = clock * 4.5F;
                    drawPolygonRing(matrices, vc, cam, p.x(), p.y() + 0.09D, p.z(), r * 0.85D, 4,
                            0.06F, spin, pal.innerR(), pal.innerG(), pal.innerB(), a);
                    drawPolygonRing(matrices, vc, cam, p.x(), p.y() + 0.09D, p.z(), r * 0.85D, 4,
                            0.06F, spin + 45.0F, pal.coreR(), pal.coreG(), pal.coreB(), Math.round(a * 0.85F));
                } else {
                    float eruptFrac = MathHelper.clamp((age - chargeTicks) / 14.0F, 0.0F, 1.0F);
                    float eAlpha = MathHelper.clamp(1.0F - eruptFrac, 0.0F, 1.0F);
                    double height = 9.0D * (0.45D + 0.55D * MathHelper.sin(eruptFrac * (float) Math.PI * 0.5F));
                    Vec3d base = new Vec3d(p.x(), p.y(), p.z());
                    Vec3d top = new Vec3d(p.x(), p.y() + height, p.z());
                    drawBeamSegment(matrices, vc, cam, base, top, (float) (p.radius() * 0.55F * eAlpha), clock * 14.0F,
                            pal.outerR(), pal.outerG(), pal.outerB(), Math.round(140 * eAlpha));
                    drawBeamSegment(matrices, vc, cam, base, top, (float) (p.radius() * 0.25F * eAlpha), -clock * 20.0F,
                            pal.coreR(), pal.coreG(), pal.coreB(), Math.round(235 * eAlpha));
                    drawHorizontalRing(matrices, vc, cam, p.x(), p.y() + 0.2D, p.z(), p.radius() * (1.0F + eruptFrac * 1.1F),
                            22, 0.14F * eAlpha, clock * 8.0F, pal.innerR(), pal.innerG(), pal.innerB(), Math.round(220 * eAlpha));
                }
            }
            case BossAttackVfxPayload.TYPE_SONIC_BEAM -> {
                Vec3d start = new Vec3d(p.x(), p.y(), p.z());
                Vec3d end = new Vec3d(p.targetX(), p.targetY(), p.targetZ());
                float scale = MathHelper.clamp(1.0F - progress * 0.85F, 0.08F, 1.0F);
                drawBeamSegment(matrices, vc, cam, start, end, p.radius() * 1.85F * scale, clock * 16.0F,
                        pal.outerR(), pal.outerG(), pal.outerB(), Math.round(115 * scale));
                drawBeamSegment(matrices, vc, cam, start, end, p.radius() * 1.0F * scale, -clock * 22.0F,
                        pal.innerR(), pal.innerG(), pal.innerB(), Math.round(190 * scale));
                drawBeamSegment(matrices, vc, cam, start, end, p.radius() * 0.42F * scale, clock * 30.0F,
                        pal.coreR(), pal.coreG(), pal.coreB(), Math.round(245 * scale));
                for (int i = 1; i <= 4; i++) {
                    double tFrac = i / 5.0D;
                    Vec3d ringPt = start.lerp(end, tFrac);
                    double ringR = (0.7D + i * 0.32D) * (0.85D + 0.35D * progress);
                    drawOrientedRing(matrices, vc, cam, ringPt, end.subtract(start), ringR, 16,
                            0.09F * scale, clock * 12.0F + i * 35.0F,
                            pal.innerR(), pal.innerG(), pal.innerB(), Math.round(210 * scale));
                }
            }
            case BossAttackVfxPayload.TYPE_DASH_STREAK -> {
                Vec3d start = new Vec3d(p.x(), p.y(), p.z());
                Vec3d end = new Vec3d(p.targetX(), p.targetY(), p.targetZ());
                float scale = MathHelper.clamp(1.0F - progress, 0.0F, 1.0F);
                drawBeamSegment(matrices, vc, cam, start, end, p.radius() * 1.35F * scale, clock * 15.0F,
                        pal.outerR(), pal.outerG(), pal.outerB(), Math.round(135 * scale));
                drawBeamSegment(matrices, vc, cam, start, end, p.radius() * 0.55F * scale, -clock * 24.0F,
                        pal.coreR(), pal.coreG(), pal.coreB(), Math.round(225 * scale));
                Vec3d dir = end.subtract(start);
                for (int i = 0; i < 4; i++) {
                    double frac = (i + 0.5D) / 4.0D;
                    Vec3d ringPos = start.lerp(end, frac);
                    drawOrientedRing(matrices, vc, cam, ringPos, dir, p.radius() * (1.2F + 0.5F * progress), 14,
                            0.075F * scale, clock * 14.0F + i * 25.0F,
                            pal.innerR(), pal.innerG(), pal.innerB(), Math.round(195 * scale));
                }
            }
            case BossAttackVfxPayload.TYPE_CRESCENT_ARC -> {
                double dx = p.targetX() - p.x();
                double dz = p.targetZ() - p.z();
                double aimAngle = Math.atan2(dz, dx);
                double arcR = p.radius() * (0.45D + 0.72D * progress);
                float alpha = MathHelper.clamp(1.0F - progress * 0.85F, 0.05F, 1.0F);
                drawArcSlash(matrices, vc, cam, p.x(), p.y(), p.z(), arcR, aimAngle, Math.toRadians(72.0D), 14,
                        0.15F * fade + 0.05F, pal.outerR(), pal.outerG(), pal.outerB(), Math.round(210 * alpha));
                drawArcSlash(matrices, vc, cam, p.x(), p.y() + 0.08D, p.z(), arcR * 0.92D, aimAngle, Math.toRadians(64.0D), 14,
                        0.08F * fade + 0.03F, pal.coreR(), pal.coreG(), pal.coreB(), Math.round(240 * alpha));
            }
            case BossAttackVfxPayload.TYPE_WHIRLWIND_SLASH -> {
                double spinR = p.radius() * (0.42D + 0.70D * progress);
                float alpha = MathHelper.clamp(1.0F - progress * 0.88F, 0.05F, 1.0F);
                drawHorizontalRing(matrices, vc, cam, p.x(), p.y() + 0.35D, p.z(), spinR, 28,
                        0.18F * alpha + 0.04F, clock * 18.0F, pal.outerR(), pal.outerG(), pal.outerB(), Math.round(215 * alpha));
                drawHorizontalRing(matrices, vc, cam, p.x(), p.y() + 0.55D, p.z(), spinR * 0.88D, 24,
                        0.10F * alpha + 0.03F, -clock * 22.0F, pal.innerR(), pal.innerG(), pal.innerB(), Math.round(240 * alpha));
                for (int i = 0; i < 6; i++) {
                    double a = Math.toRadians(clock * 14.0F) + i * (MathHelper.TAU / 6.0D);
                    Vec3d p0 = new Vec3d(p.x() + Math.cos(a) * (spinR * 0.25D), p.y() + 0.45D, p.z() + Math.sin(a) * (spinR * 0.25D));
                    Vec3d p1 = new Vec3d(p.x() + Math.cos(a) * spinR, p.y() + 0.45D, p.z() + Math.sin(a) * spinR);
                    drawBeamSegment(matrices, vc, cam, p0, p1, 0.07F * alpha + 0.02F, 0.0F,
                            pal.coreR(), pal.coreG(), pal.coreB(), Math.round(210 * alpha));
                }
            }
            case BossAttackVfxPayload.TYPE_SLAM_PILLAR -> {
                float alpha = MathHelper.clamp(1.0F - progress * 0.90F, 0.05F, 1.0F);
                double height = Math.max(4.0D, p.targetY());
                Vec3d base = new Vec3d(p.x(), p.y(), p.z());
                Vec3d top = new Vec3d(p.x(), p.y() + height, p.z());
                drawBeamSegment(matrices, vc, cam, base, top, p.radius() * 0.52F * alpha, clock * 12.0F,
                        pal.outerR(), pal.outerG(), pal.outerB(), Math.round(130 * alpha));
                drawBeamSegment(matrices, vc, cam, base, top, p.radius() * 0.24F * alpha, -clock * 18.0F,
                        pal.coreR(), pal.coreG(), pal.coreB(), Math.round(230 * alpha));
                double rayLen = p.radius() * (1.2D + 1.4D * progress);
                for (int i = 0; i < 8; i++) {
                    double a = i * (MathHelper.TAU / 8.0D);
                    Vec3d rayEnd = new Vec3d(p.x() + Math.cos(a) * rayLen, p.y() + 0.12D, p.z() + Math.sin(a) * rayLen);
                    drawBeamSegment(matrices, vc, cam, new Vec3d(p.x(), p.y() + 0.12D, p.z()), rayEnd,
                            0.11F * alpha + 0.03F, 0.0F,
                            pal.innerR(), pal.innerG(), pal.innerB(), Math.round(215 * alpha));
                }
            }
            default -> {
            }
        }
    }

    private static void renderClaudiaLiveVfx(
            MatrixStack matrices,
            VertexConsumer vc,
            Vec3d cam,
            ClaudiaSheinbaumEntity claudia,
            float tickDelta
    ) {
        double ex = MathHelper.lerp(tickDelta, claudia.prevX, claudia.getX());
        double ey = MathHelper.lerp(tickDelta, claudia.prevY, claudia.getY());
        double ez = MathHelper.lerp(tickDelta, claudia.prevZ, claudia.getZ());
        float animTime = claudia.age + tickDelta;
        ThemePalette pal = claudia.isAntiClone()
                ? PALETTE_ANTI_GLITCH
                : (claudia.getActiveSpecial() == ClaudiaSheinbaumEntity.SPECIAL_FUTBOL_CARPETA
                ? PALETTE_CLAUDIA_AMBER
                : PALETTE_CLAUDIA_GUINDA);

        // Aura constante en Fase 2 o modo Anti-Clon
        if (claudia.isEnragedPhase() || claudia.isAntiClone()) {
            drawHorizontalRing(matrices, vc, cam, ex, ey + 0.12D, ez, 1.38D, 20,
                    0.075F, animTime * 4.5F, pal.outerR(), pal.outerG(), pal.outerB(), 155);
            drawHorizontalRing(matrices, vc, cam, ex, ey + 0.22D, ez, 0.98D, 16,
                    0.055F, -animTime * 6.5F, pal.innerR(), pal.innerG(), pal.innerB(), 185);
            for (int i = 0; i < 4; i++) {
                double a = Math.toRadians(animTime * 5.0F) + i * (MathHelper.TAU * 0.25D);
                double mx = ex + Math.cos(a) * 1.25D;
                double mz = ez + Math.sin(a) * 1.25D;
                double my = ey + 1.05D + Math.sin(animTime * 0.18F + i) * 0.22D;
                drawGlowingCube(matrices, vc, cam, mx, my, mz, 0.11F, animTime * 8.0F,
                        pal.innerR(), pal.innerG(), pal.innerB(), 210);
            }
        }

        int special = claudia.getActiveSpecial();
        int ticks = claudia.getSpecialTicks();
        if (special == ClaudiaSheinbaumEntity.SPECIAL_NO_RESPONDER && ticks > 0 && ticks < 18) {
            float chargeFrac = MathHelper.clamp(ticks / 18.0F, 0.0F, 1.0F);
            Vec3d look = claudia.getRotationVec(tickDelta).normalize();
            Vec3d chest = new Vec3d(ex, ey + 1.25D, ez).add(look.multiply(0.55D));
            Vec3d beamEnd = chest.add(look.multiply(18.0D));
            drawBeamSegment(matrices, vc, cam, chest, beamEnd, 0.05F + 0.06F * chargeFrac, animTime * 12.0F,
                    pal.innerR(), pal.innerG(), pal.innerB(), Math.round(105 + 110 * chargeFrac));
            drawOrientedRing(matrices, vc, cam, chest, look, 1.35D * (1.0D - chargeFrac * 0.55D), 18,
                    0.075F, animTime * 14.0F, pal.outerR(), pal.outerG(), pal.outerB(), 215);
            drawOrientedRing(matrices, vc, cam, chest.add(look.multiply(0.45D)), look, 0.72D * (1.0D - chargeFrac * 0.4D), 14,
                    0.055F, -animTime * 18.0F, pal.coreR(), pal.coreG(), pal.coreB(), 230);
        } else if (special == ClaudiaSheinbaumEntity.SPECIAL_FUTBOL_CARPETA && ticks >= 48 && ticks < 72) {
            float chargeFrac = MathHelper.clamp((ticks - 48) / 24.0F, 0.0F, 1.0F);
            drawHorizontalRing(matrices, vc, cam, ex, ey + 0.12D, ez, 3.6D, 26,
                    0.12F, animTime * 6.0F, pal.outerR(), pal.outerG(), pal.outerB(), 195);
            drawPolygonRing(matrices, vc, cam, ex, ey + 0.18D, ez, 3.1D, 4,
                    0.08F, -animTime * 7.5F, pal.innerR(), pal.innerG(), pal.innerB(), 220);
            for (int i = 0; i < 4; i++) {
                double a = Math.toRadians(animTime * 7.0F) + i * (MathHelper.TAU * 0.25D);
                Vec3d gPt = new Vec3d(ex + Math.cos(a) * 2.6D, ey + 0.15D, ez + Math.sin(a) * 2.6D);
                Vec3d tPt = new Vec3d(ex + Math.cos(a) * 0.7D, ey + 3.4D, ez + Math.sin(a) * 0.7D);
                drawBeamSegment(matrices, vc, cam, gPt, tPt, 0.08F + 0.05F * chargeFrac, 0.0F,
                        pal.innerR(), pal.innerG(), pal.innerB(), 185);
            }
        } else if (special == ClaudiaSheinbaumEntity.SPECIAL_ABRIR_CARPETA && ticks > 0 && ticks < 68) {
            if (ticks < 26) {
                float pullPhase = (ticks * 0.16F) % 1.0F;
                for (int rIdx = 0; rIdx < 3; rIdx++) {
                    double r = 2.2D + rIdx * 2.1D - pullPhase * 1.4D;
                    drawHorizontalRing(matrices, vc, cam, ex, ey + 0.25D + rIdx * 0.45D, ez, Math.max(0.8D, r), 22,
                            0.085F, animTime * (5.0F + rIdx * 2.5F), pal.innerR(), pal.innerG(), pal.innerB(), 185);
                }
            } else {
                drawHorizontalRing(matrices, vc, cam, ex, ey + 2.75D, ez, 1.9D, 20,
                        0.095F, animTime * 9.0F, pal.innerR(), pal.innerG(), pal.innerB(), 220);
                drawBeamSegment(matrices, vc, cam, new Vec3d(ex, ey, ez), new Vec3d(ex, ey + 3.8D, ez),
                        0.32F, animTime * 14.0F, pal.outerR(), pal.outerG(), pal.outerB(), 125);
            }
        } else if (special == ClaudiaSheinbaumEntity.SPECIAL_SELLOS_GUINDA && ticks > 0 && ticks < 34) {
            Vec3d look = claudia.getRotationVec(tickDelta).normalize();
            Vec3d center = new Vec3d(ex, ey + 1.45D, ez).add(look.multiply(0.9D));
            drawOrientedRing(matrices, vc, cam, center, look, 1.15D, 16,
                    0.07F, animTime * 10.0F, pal.outerR(), pal.outerG(), pal.outerB(), 210);
            drawOrientedRing(matrices, vc, cam, center, look, 0.72D, 4,
                    0.06F, -animTime * 12.0F, pal.innerR(), pal.innerG(), pal.innerB(), 230);
        }
    }

    private static void renderDebaniLiveVfx(
            MatrixStack matrices,
            VertexConsumer vc,
            Vec3d cam,
            DamaDelAbismoEntity debani,
            float tickDelta
    ) {
        double ex = MathHelper.lerp(tickDelta, debani.prevX, debani.getX());
        double ey = MathHelper.lerp(tickDelta, debani.prevY, debani.getY());
        double ez = MathHelper.lerp(tickDelta, debani.prevZ, debani.getZ());
        float animTime = debani.age + tickDelta;
        ThemePalette pal = debani.isAntiClone()
                ? PALETTE_ANTI_GLITCH
                : (debani.isPhase2() ? PALETTE_DEBANI_VIOLET : PALETTE_DEBANI_CYAN);

        if (debani.isPhase2() || debani.isAntiClone()) {
            Vec3d tiltA = new Vec3d(0.25D, 1.0D, 0.15D).normalize();
            Vec3d tiltB = new Vec3d(-0.25D, 1.0D, -0.15D).normalize();
            drawOrientedRing(matrices, vc, cam, new Vec3d(ex, ey + 1.05D, ez), tiltA, 1.45D, 20,
                    0.065F, animTime * 5.0F, pal.outerR(), pal.outerG(), pal.outerB(), 165);
            drawOrientedRing(matrices, vc, cam, new Vec3d(ex, ey + 1.10D, ez), tiltB, 1.25D, 18,
                    0.055F, -animTime * 6.5F, pal.innerR(), pal.innerG(), pal.innerB(), 185);
        }

        int special = debani.getActiveSpecial();
        int ticks = debani.getSpecialTicks();
        if (special == DamaDelAbismoEntity.SPECIAL_VORTEX && ticks > 0) {
            float progress = MathHelper.clamp(ticks / 80.0F, 0.0F, 1.0F);
            float spinSpeed = 6.0F + 14.0F * progress;
            // Embudo abisal de 6 anillos apilados
            for (int tier = 0; tier < 6; tier++) {
                float tierFrac = tier / 5.0F;
                double yOff = -0.35D + tier * 0.72D;
                double r = MathHelper.lerp(tierFrac, 2.0D, 10.8D) * (0.90D + 0.15D * MathHelper.sin(animTime * 0.25F + tier));
                int a = Math.round(135 + 95 * progress);
                boolean even = tier % 2 == 0;
                drawHorizontalRing(matrices, vc, cam, ex, ey + yOff, ez, r, 24,
                        0.095F, (even ? 1.0F : -1.0F) * animTime * spinSpeed + tier * 20.0F,
                        even ? pal.outerR() : pal.innerR(),
                        even ? pal.outerG() : pal.innerG(),
                        even ? pal.outerB() : pal.innerB(),
                        a);
            }
            // 4 corrientes helicoidales hacia el núcleo
            for (int arm = 0; arm < 4; arm++) {
                double baseA = Math.toRadians(animTime * spinSpeed * 0.8F) + arm * (MathHelper.TAU * 0.25D);
                Vec3d prevPt = new Vec3d(ex + Math.cos(baseA) * 9.5D, ey + 3.2D, ez + Math.sin(baseA) * 9.5D);
                for (int seg = 1; seg <= 4; seg++) {
                    double frac = seg / 4.0D;
                    double r = MathHelper.lerp(frac, 9.5D, 1.2D);
                    double a = baseA + frac * 1.8D;
                    Vec3d nextPt = new Vec3d(ex + Math.cos(a) * r, ey + MathHelper.lerp(frac, 3.2D, 0.9D), ez + Math.sin(a) * r);
                    drawBeamSegment(matrices, vc, cam, prevPt, nextPt, 0.11F, 0.0F,
                            pal.coreR(), pal.coreG(), pal.coreB(), Math.round(165 + 75 * progress));
                    prevPt = nextPt;
                }
            }
            drawGlowingCube(matrices, vc, cam, ex, ey + 1.15D, ez, 0.45F + 0.35F * progress,
                    animTime * 14.0F, pal.coreR(), pal.coreG(), pal.coreB(), 230);
        } else if (special == DamaDelAbismoEntity.SPECIAL_DASH && ticks > 0) {
            int cycleTick = (ticks - 1) % 31;
            Vec3d vel = debani.getVelocity();
            Vec3d dir = (cycleTick >= 15 && vel.lengthSquared() > 0.04D)
                    ? vel.normalize()
                    : debani.getRotationVec(tickDelta).normalize();
            Vec3d center = new Vec3d(ex, ey + 1.1D, ez);

            if (cycleTick < 15) {
                float chargeFrac = MathHelper.clamp(cycleTick / 15.0F, 0.0F, 1.0F);
                Vec3d laserEnd = center.add(dir.multiply(16.0D));
                drawBeamSegment(matrices, vc, cam, center, laserEnd, 0.075F + 0.065F * chargeFrac, animTime * 14.0F,
                        pal.innerR(), pal.innerG(), pal.innerB(), Math.round(125 + 115 * chargeFrac));
                for (int i = 1; i <= 3; i++) {
                    Vec3d ringPt = center.add(dir.multiply(i * 3.8D));
                    drawOrientedRing(matrices, vc, cam, ringPt, dir, 1.35D - i * 0.18D, 16,
                            0.065F, animTime * 12.0F + i * 30.0F,
                            pal.outerR(), pal.outerG(), pal.outerB(), 195);
                }
                drawOrientedRing(matrices, vc, cam, center, dir, 1.65D * (1.0D - 0.55D * chargeFrac), 18,
                        0.095F, -animTime * 16.0F, pal.coreR(), pal.coreG(), pal.coreB(), 230);
            } else {
                // Hidro-taladro cónico alrededor de Debani durante la embestida
                for (int i = 0; i < 4; i++) {
                    double forwardOffset = 1.6D - i * 1.1D;
                    double r = 0.42D + i * 0.38D;
                    Vec3d ringPt = center.add(dir.multiply(forwardOffset));
                    drawOrientedRing(matrices, vc, cam, ringPt, dir, r, 18,
                            0.11F, (i % 2 == 0 ? 1.0F : -1.0F) * animTime * 24.0F,
                            i == 0 ? pal.coreR() : pal.innerR(),
                            i == 0 ? pal.coreG() : pal.innerG(),
                            i == 0 ? pal.coreB() : pal.innerB(),
                            235);
                }
                Vec3d sideRef = Math.abs(dir.y) > 0.9D ? new Vec3d(1.0D, 0.0D, 0.0D) : new Vec3d(0.0D, 1.0D, 0.0D);
                Vec3d right = dir.crossProduct(sideRef).normalize();
                Vec3d up = right.crossProduct(dir).normalize();
                Vec3d nose = center.add(dir.multiply(1.9D));
                for (int blade = 0; blade < 3; blade++) {
                    double a = Math.toRadians(animTime * 22.0F) + blade * (MathHelper.TAU / 3.0D);
                    Vec3d tail = center.subtract(dir.multiply(1.8D))
                            .add(right.multiply(Math.cos(a) * 1.35D))
                            .add(up.multiply(Math.sin(a) * 1.35D));
                    drawBeamSegment(matrices, vc, cam, nose, tail, 0.085F, 0.0F,
                            pal.outerR(), pal.outerG(), pal.outerB(), 200);
                }
            }
        } else if (special == DamaDelAbismoEntity.SPECIAL_WATER_BOLTS && ticks > 0 && ticks <= 16) {
            Vec3d look = debani.getRotationVec(tickDelta).normalize();
            Vec3d front = new Vec3d(ex, ey + 1.3D, ez).add(look.multiply(1.25D));
            drawOrientedRing(matrices, vc, cam, front, look, 1.55D, 20,
                    0.095F, animTime * 14.0F, pal.outerR(), pal.outerG(), pal.outerB(), 220);
            drawOrientedRing(matrices, vc, cam, front, look, 1.05D, 4,
                    0.08F, -animTime * 18.0F, pal.innerR(), pal.innerG(), pal.innerB(), 240);
            drawOrientedRing(matrices, vc, cam, front.add(look.multiply(0.35D)), look, 0.65D, 4,
                    0.06F, animTime * 20.0F + 45.0F, pal.coreR(), pal.coreG(), pal.coreB(), 245);
        } else if (special == DamaDelAbismoEntity.SPECIAL_GEYSER_ERUPTION && ticks > 0) {
            drawHorizontalRing(matrices, vc, cam, ex, ey + 0.25D, ez, 2.3D, 20,
                    0.09F, animTime * 10.0F, pal.outerR(), pal.outerG(), pal.outerB(), 200);
            drawPolygonRing(matrices, vc, cam, ex, ey + 1.45D, ez, 1.45D, 4,
                    0.075F, -animTime * 14.0F, pal.innerR(), pal.innerG(), pal.innerB(), 225);
        } else if (special == DamaDelAbismoEntity.SPECIAL_SONAR_PULSE && ticks > 0 && ticks < 22) {
            float chargeFrac = MathHelper.clamp(ticks / 22.0F, 0.0F, 1.0F);
            Vec3d look = debani.getRotationVec(tickDelta).normalize();
            Vec3d core = new Vec3d(ex, ey + 1.25D, ez).add(look.multiply(0.6D));
            Vec3d beamEnd = core.add(look.multiply(18.0D));
            drawBeamSegment(matrices, vc, cam, core, beamEnd, 0.055F + 0.065F * chargeFrac, animTime * 15.0F,
                    pal.innerR(), pal.innerG(), pal.innerB(), Math.round(115 + 120 * chargeFrac));
            drawOrientedRing(matrices, vc, cam, core, look, 1.65D * (1.0D - 0.55D * chargeFrac), 20,
                    0.085F, animTime * 14.0F, pal.outerR(), pal.outerG(), pal.outerB(), 220);
            drawOrientedRing(matrices, vc, cam, core.add(look.multiply(0.45D)), look, 0.90D * (1.0D - 0.4D * chargeFrac), 16,
                    0.065F, -animTime * 18.0F, pal.coreR(), pal.coreG(), pal.coreB(), 235);
        } else if (special == DamaDelAbismoEntity.SPECIAL_ABYSSAL_AMBUSH && ticks >= 10 && ticks < 28) {
            float windFrac = MathHelper.clamp((ticks - 10) / 18.0F, 0.0F, 1.0F);
            drawHorizontalRing(matrices, vc, cam, ex, ey + 0.35D, ez, 4.4D, 28,
                    0.105F, animTime * 16.0F, pal.outerR(), pal.outerG(), pal.outerB(), Math.round(150 + 95 * windFrac));
            drawHorizontalRing(matrices, vc, cam, ex, ey + 0.45D, ez, 4.4D * (1.0D - 0.45D * windFrac), 22,
                    0.075F, -animTime * 20.0F, pal.coreR(), pal.coreG(), pal.coreB(), 225);
        }
    }

    private static void drawArcSlash(
            MatrixStack matrices,
            VertexConsumer vc,
            Vec3d cam,
            double cx,
            double y,
            double cz,
            double radius,
            double centerAngleRad,
            double halfSpanRad,
            int segments,
            float tubeHalfRadius,
            int r, int g, int b, int a
    ) {
        double startA = centerAngleRad - halfSpanRad;
        double step = (halfSpanRad * 2.0D) / Math.max(4, segments);
        double prevX = cx + Math.cos(startA) * radius;
        double prevZ = cz + Math.sin(startA) * radius;
        for (int i = 1; i <= segments; i++) {
            double a1 = startA + i * step;
            double nextX = cx + Math.cos(a1) * radius;
            double nextZ = cz + Math.sin(a1) * radius;
            drawBeamCoords(matrices, vc, cam, prevX, y, prevZ, nextX, y, nextZ, tubeHalfRadius, 0.0F, r, g, b, a);
            prevX = nextX;
            prevZ = nextZ;
        }
    }

    private static void drawHorizontalRing(
            MatrixStack matrices,
            VertexConsumer vc,
            Vec3d cam,
            double cx, double y, double cz,
            double radius,
            int segments,
            float tubeHalfRadius,
            float spinDeg,
            int r, int g, int b, int a
    ) {
        drawPolygonRing(matrices, vc, cam, cx, y, cz, radius, segments, tubeHalfRadius, spinDeg, r, g, b, a);
    }

    private static void drawPolygonRing(
            MatrixStack matrices,
            VertexConsumer vc,
            Vec3d cam,
            double cx, double y, double cz,
            double radius,
            int segments,
            float tubeHalfRadius,
            float spinDeg,
            int r, int g, int b, int a
    ) {
        int seg = Math.max(4, segments);
        double step = MathHelper.TAU / seg;
        double spinRad = Math.toRadians(spinDeg);
        double prevX = cx + Math.cos(spinRad) * radius;
        double prevZ = cz + Math.sin(spinRad) * radius;
        for (int i = 1; i <= seg; i++) {
            double a1 = spinRad + i * step;
            double nextX = cx + Math.cos(a1) * radius;
            double nextZ = cz + Math.sin(a1) * radius;
            drawBeamCoords(matrices, vc, cam, prevX, y, prevZ, nextX, y, nextZ, tubeHalfRadius, 0.0F, r, g, b, a);
            prevX = nextX;
            prevZ = nextZ;
        }
    }

    private static void drawOrientedRing(
            MatrixStack matrices,
            VertexConsumer vc,
            Vec3d cam,
            Vec3d center,
            Vec3d axis,
            double radius,
            int segments,
            float tubeHalfRadius,
            float spinDeg,
            int r, int g, int b, int a
    ) {
        Vec3d n = axis.lengthSquared() < 1.0E-5D ? new Vec3d(0.0D, 1.0D, 0.0D) : axis.normalize();
        Vec3d ref = Math.abs(n.y) > 0.9D ? new Vec3d(1.0D, 0.0D, 0.0D) : new Vec3d(0.0D, 1.0D, 0.0D);
        Vec3d u = n.crossProduct(ref).normalize();
        Vec3d v = n.crossProduct(u).normalize();
        int seg = Math.max(4, segments);
        double step = MathHelper.TAU / seg;
        double spinRad = Math.toRadians(spinDeg);
        for (int i = 0; i < seg; i++) {
            double a0 = spinRad + i * step;
            double a1 = spinRad + (i + 1) * step;
            Vec3d p0 = center.add(u.multiply(Math.cos(a0) * radius)).add(v.multiply(Math.sin(a0) * radius));
            Vec3d p1 = center.add(u.multiply(Math.cos(a1) * radius)).add(v.multiply(Math.sin(a1) * radius));
            drawBeamSegment(matrices, vc, cam, p0, p1, tubeHalfRadius, 0.0F, r, g, b, a);
        }
    }

    private static void drawGlowingCube(
            MatrixStack matrices,
            VertexConsumer vc,
            Vec3d cam,
            double cx, double cy, double cz,
            float halfSize,
            float spinDeg,
            int r, int g, int b, int a
    ) {
        matrices.push();
        matrices.translate(cx - cam.x, cy - cam.y, cz - cam.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(spinDeg));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(spinDeg * 0.7F));
        drawColoredBox(vc, matrices.peek(), -halfSize, -halfSize, -halfSize,
                halfSize * 2.0F, halfSize * 2.0F, halfSize * 2.0F, r, g, b, a);
        matrices.pop();
    }

    private static void drawBeamSegment(
            MatrixStack matrices,
            VertexConsumer vc,
            Vec3d cam,
            Vec3d start,
            Vec3d end,
            float halfRadius,
            float spinDeg,
            int r, int g, int b, int a
    ) {
        drawBeamCoords(matrices, vc, cam, start.x, start.y, start.z, end.x, end.y, end.z, halfRadius, spinDeg, r, g, b, a);
    }

    private static void drawBeamCoords(
            MatrixStack matrices,
            VertexConsumer vc,
            Vec3d cam,
            double sx, double sy, double sz,
            double ex, double ey, double ez,
            float halfRadius,
            float spinDeg,
            int r, int g, int b, int a
    ) {
        double dx = ex - sx;
        double dy = ey - sy;
        double dz = ez - sz;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 0.03D || halfRadius <= 0.002F || a <= 1) {
            return;
        }
        double horiz = Math.hypot(dx, dz);
        float yawRad = (float) Math.atan2(dx, dz);
        float pitchRad = (float) Math.atan2(horiz, dy);

        matrices.push();
        matrices.translate(sx - cam.x, sy - cam.y, sz - cam.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation(yawRad));
        matrices.multiply(RotationAxis.POSITIVE_X.rotation(pitchRad));
        if (spinDeg != 0.0F) {
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(spinDeg));
        }
        drawColoredBox(vc, matrices.peek(),
                -halfRadius, 0.0F, -halfRadius,
                halfRadius * 2.0F, (float) len, halfRadius * 2.0F,
                r, g, b, a);
        matrices.pop();
    }

    private static void drawColoredBox(
            VertexConsumer vc,
            MatrixStack.Entry entry,
            float ox, float oy, float oz,
            float sx, float sy, float sz,
            int r, int g, int b, int a
    ) {
        Matrix4f mat = entry.getPositionMatrix();
        float x1 = ox + sx;
        float y1 = oy + sy;
        float z1 = oz + sz;
        emitQuad(vc, mat, entry, ox, oy, z1, x1, oy, z1, x1, y1, z1, ox, y1, z1, 0, 0, 1, r, g, b, a);
        emitQuad(vc, mat, entry, x1, oy, oz, ox, oy, oz, ox, y1, oz, x1, y1, oz, 0, 0, -1, r, g, b, a);
        emitQuad(vc, mat, entry, x1, oy, z1, x1, oy, oz, x1, y1, oz, x1, y1, z1, 1, 0, 0, r, g, b, a);
        emitQuad(vc, mat, entry, ox, oy, oz, ox, oy, z1, ox, y1, z1, ox, y1, oz, -1, 0, 0, r, g, b, a);
        emitQuad(vc, mat, entry, ox, y1, z1, x1, y1, z1, x1, y1, oz, ox, y1, oz, 0, 1, 0, r, g, b, a);
        emitQuad(vc, mat, entry, ox, oy, oz, x1, oy, oz, x1, oy, z1, ox, oy, z1, 0, -1, 0, r, g, b, a);
    }

    private static void emitQuad(
            VertexConsumer vc, Matrix4f mat, MatrixStack.Entry entry,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float nx, float ny, float nz,
            int r, int g, int b, int a
    ) {
        int outA = a >= 255 ? 255 : Math.min(255, a + ((a * (255 - a) + 127) / 255));
        vc.vertex(mat, x0, y0, z0).color(r, g, b, outA).texture(0.0F, 1.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, nx, ny, nz);
        vc.vertex(mat, x1, y1, z1).color(r, g, b, outA).texture(1.0F, 1.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, nx, ny, nz);
        vc.vertex(mat, x2, y2, z2).color(r, g, b, outA).texture(1.0F, 0.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, nx, ny, nz);
        vc.vertex(mat, x3, y3, z3).color(r, g, b, outA).texture(0.0F, 0.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, nx, ny, nz);
    }
}
