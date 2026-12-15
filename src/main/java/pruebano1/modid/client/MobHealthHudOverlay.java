package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.dragon.EnderDragonPart;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModConfig;
import pruebano1.modid.Prueba_no1Client;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;
import pruebano1.modid.world.CasinoPrankManager;
import pruebano1.modid.world.DownedStateManager;

/**
 * HUD compacto estilo ToroHealth/Jade que muestra únicamente la vida y armadura
 * del mob (no jugador) al que apunta el jugador.
 */
public final class MobHealthHudOverlay {

    private static final Identifier HEART_CONTAINER = Identifier.ofVanilla("hud/heart/container");
    private static final Identifier HEART_FULL = Identifier.ofVanilla("hud/heart/full");
    private static final Identifier ARMOR_FULL = Identifier.ofVanilla("hud/armor_full");
    private static final Identifier ARMOR_EMPTY = Identifier.ofVanilla("hud/armor_empty");

    private static final double MAX_RANGE = 16.0D;
    private static final int LINGER_TICKS = 6;
    private static final float FADE_IN_SEC = 0.08F;
    private static final float FADE_OUT_SEC = 0.14F;

    private static int trackedEntityId = -1;
    private static int lingerTicks = 0;
    private static float cachedHealth = 0.0F;
    private static float cachedMaxHealth = 0.0F;
    private static int cachedArmor = 0;

    private static int lastHealthKey = Integer.MIN_VALUE;
    private static int lastMaxHealthKey = Integer.MIN_VALUE;
    private static int lastArmorKey = Integer.MIN_VALUE;
    private static String cachedHpCurText = "";
    private static String cachedHpMaxSuffix = "";
    private static String cachedArmorText = "0";

    private static float trailRatio = 0.0F;
    private static float fadeAlpha = 0.0F;
    private static long lastFrameTimeMs = 0L;
    private static int activeBossBarsBottomY = 0;
    private static int raycastSkipTick = 0;

    private MobHealthHudOverlay() {
    }

    public static void setActiveBossBarsBottomY(int bottomY) {
        activeBossBarsBottomY = Math.max(0, bottomY);
    }

    public static int getActiveBossBarsBottomY() {
        return activeBossBarsBottomY;
    }

    public static void reset() {
        clearTarget();
        fadeAlpha = 0.0F;
        lastFrameTimeMs = 0L;
        activeBossBarsBottomY = 0;
    }

    private static void clearTarget() {
        trackedEntityId = -1;
        lingerTicks = 0;
        cachedHealth = 0.0F;
        cachedMaxHealth = 0.0F;
        cachedArmor = 0;
        lastHealthKey = Integer.MIN_VALUE;
        lastMaxHealthKey = Integer.MIN_VALUE;
        lastArmorKey = Integer.MIN_VALUE;
        cachedHpCurText = "";
        cachedHpMaxSuffix = "";
        cachedArmorText = "0";
        trailRatio = 0.0F;
    }

    public static void tick(MinecraftClient client) {
        if (!ModConfig.get().mobHealthHudEnabled
                || client == null
                || client.world == null
                || client.player == null) {
            clearTarget();
            return;
        }
        if (client.isPaused()) {
            return;
        }

        boolean directHit = unwrapMob(client.targetedEntity, client.player) != null;
        boolean shouldQuery = directHit || (trackedEntityId >= 0 ? (raycastSkipTick++ & 1) == 0 : (raycastSkipTick++ % 3) == 0);
        if (shouldQuery) {
            MobEntity lookedMob = findLookedAtMob(client);
            if (lookedMob != null) {
                boolean isNewTarget = lookedMob.getId() != trackedEntityId;
                updateStats(lookedMob);
                float hpRatio = computeHpRatio();
                if (isNewTarget || hpRatio > trailRatio) {
                    trailRatio = hpRatio;
                }
                trackedEntityId = lookedMob.getId();
                lingerTicks = LINGER_TICKS;
                return;
            }
        }

        if (lingerTicks > 0) {
            lingerTicks--;
            if (trackedEntityId >= 0) {
                Entity existing = client.world.getEntityById(trackedEntityId);
                if (existing instanceof MobEntity mob && !mob.isRemoved()) {
                    updateStats(mob);
                    float hpRatio = computeHpRatio();
                    if (hpRatio > trailRatio) {
                        trailRatio = hpRatio;
                    }
                }
            }
        }
    }

    public static void render(DrawContext context, float tickDelta) {
        if (!ModConfig.get().mobHealthHudEnabled) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null || client.player == null || client.textRenderer == null) {
            return;
        }

        long nowMs = Util.getMeasuringTimeMs();
        float dtSec = lastFrameTimeMs == 0L
                ? 0.0F
                : MathHelper.clamp((nowMs - lastFrameTimeMs) / 1000.0F, 0.0F, 0.08F);
        lastFrameTimeMs = nowMs;

        boolean shouldShow = lingerTicks > 0 && cachedMaxHealth > 0.0F && !isHudSuppressed(client);
        if (shouldShow) {
            fadeAlpha = Math.min(1.0F, fadeAlpha + (dtSec > 0.0F ? dtSec / FADE_IN_SEC : 0.25F));
        } else {
            fadeAlpha = Math.max(0.0F, fadeAlpha - (dtSec > 0.0F ? dtSec / FADE_OUT_SEC : 0.20F));
        }

        float easedAlpha = fadeAlpha * fadeAlpha * (3.0F - 2.0F * fadeAlpha);
        int alphaByte = MathHelper.clamp(Math.round(easedAlpha * 255.0F), 0, 255);
        if (alphaByte < 8) {
            if (!shouldShow && trackedEntityId >= 0) {
                trackedEntityId = -1;
            }
            return;
        }

        float hpRatio = computeHpRatio();
        if (trailRatio > hpRatio) {
            trailRatio = Math.max(hpRatio, trailRatio - dtSec * 1.15F);
        } else if (hpRatio > trailRatio) {
            trailRatio = hpRatio;
        }

        int screenW = context.getScaledWindowWidth();
        int screenH = context.getScaledWindowHeight();
        int topY = computeNonOverlappingTopY(screenH);
        if (topY > Math.max(6, screenH / 2 - 42)) {
            return;
        }

        int slideY = Math.round((1.0F - easedAlpha) * 3.0F);
        int by = Math.max(2, topY - slideY);

        TextRenderer tr = client.textRenderer;
        int hpCurW = tr.getWidth(cachedHpCurText);
        int hpMaxW = tr.getWidth(cachedHpMaxSuffix);
        int hpTextW = hpCurW + hpMaxW;
        int armorTextW = tr.getWidth(cachedArmorText);
        // Fila 1: [9px corazón][3px][hpCur][hpMaxSuffix][6px][3px divisor][6px][9px escudo][3px][armadura]
        int contentW = 9 + 3 + hpTextW + 15 + 9 + 3 + armorTextW;
        int boxW = Math.max(104, contentW + 16);
        int boxH = 26;
        int bx = (screenW - boxW) / 2;

        boolean lowHp = cachedHealth > 0.0F && hpRatio <= 0.25F;

        // Sombra suave con esquinas biseladas de 1px
        int shadowCol = withAlpha(0x000000, Math.round(alphaByte * 0.34F));
        context.fill(bx + 2, by + 1, bx + boxW, by + boxH + 2, shadowCol);
        context.fill(bx + 1, by + 2, bx + boxW + 1, by + boxH + 1, shadowCol);

        // Marco exterior oscuro tipo obsidiana/madera con esquinas biseladas
        int outerRim = withAlpha(EncyclopediaTheme.WOOD_OUTER_BORDER, Math.round(alphaByte * 0.94F));
        context.fill(bx + 1, by, bx + boxW - 1, by + boxH, outerRim);
        context.fill(bx, by + 1, bx + boxW, by + boxH - 1, outerRim);

        // Fondo interior degradado
        context.fillGradient(
                bx + 1, by + 1,
                bx + boxW - 1, by + boxH - 1,
                withAlpha(0x281911, Math.round(alphaByte * 0.88F)),
                withAlpha(0x130B08, Math.round(alphaByte * 0.90F))
        );

        // Bisel metálico interior (dorado o carmesí con poca vida)
        int topTrim = withAlpha(lowHp ? EncyclopediaTheme.SCARLET_BRIGHT : EncyclopediaTheme.GOLD_MAIN, Math.round(alphaByte * 0.78F));
        int sideTrim = withAlpha(lowHp ? EncyclopediaTheme.SCARLET_DEEP : EncyclopediaTheme.GOLD_DEEP, Math.round(alphaByte * 0.65F));
        int botTrim = withAlpha(EncyclopediaTheme.GOLD_DARK, Math.round(alphaByte * 0.70F));
        context.fill(bx + 2, by + 1, bx + boxW - 2, by + 2, topTrim);
        context.fill(bx + 2, by + boxH - 2, bx + boxW - 2, by + boxH - 1, botTrim);
        context.fill(bx + 1, by + 2, bx + 2, by + boxH - 2, sideTrim);
        context.fill(bx + boxW - 2, by + 2, bx + boxW - 1, by + boxH - 2, sideTrim);

        // Pequeños destellos en las 4 esquinas internas
        int studCol = withAlpha(lowHp ? EncyclopediaTheme.SCARLET_BRIGHT : EncyclopediaTheme.GOLD_BRIGHT, Math.round(alphaByte * 0.75F));
        context.fill(bx + 2, by + 2, bx + 3, by + 3, studCol);
        context.fill(bx + boxW - 3, by + 2, bx + boxW - 2, by + 3, studCol);
        context.fill(bx + 2, by + boxH - 3, bx + 3, by + boxH - 2, studCol);
        context.fill(bx + boxW - 3, by + boxH - 3, bx + boxW - 2, by + boxH - 2, studCol);

        // Fila 1: vida y protección
        int rowY = by + 5;
        int startX = bx + (boxW - contentW) / 2;
        int spriteTint = withAlpha(0xFFFFFF, alphaByte);

        context.drawGuiTexture(RenderLayer::getGuiTextured, HEART_CONTAINER, startX, rowY, 9, 9, spriteTint);
        context.drawGuiTexture(RenderLayer::getGuiTextured, HEART_FULL, startX, rowY, 9, 9, spriteTint);

        int hpCurCol = withAlpha(lowHp ? 0xFF9C9C : EncyclopediaTheme.CREAM_PRIMARY, alphaByte);
        int hpMaxCol = withAlpha(0xBFA98E, alphaByte);
        context.drawTextWithShadow(tr, cachedHpCurText, startX + 12, rowY + 1, hpCurCol);
        context.drawTextWithShadow(tr, cachedHpMaxSuffix, startX + 12 + hpCurW, rowY + 1, hpMaxCol);

        // Divisor vertical con remache dorado central
        int divX = startX + 12 + hpTextW + 7;
        context.fill(divX, rowY + 1, divX + 1, rowY + 8, withAlpha(EncyclopediaTheme.GOLD_DARK, Math.round(alphaByte * 0.75F)));
        context.fill(divX - 1, rowY + 4, divX + 2, rowY + 5, withAlpha(EncyclopediaTheme.GOLD_MAIN, Math.round(alphaByte * 0.85F)));

        int armorIconX = divX + 8;
        Identifier armorTex = cachedArmor > 0 ? ARMOR_FULL : ARMOR_EMPTY;
        int armorTint = cachedArmor > 0 ? spriteTint : withAlpha(0xFFFFFF, Math.round(alphaByte * 0.65F));
        context.drawGuiTexture(RenderLayer::getGuiTextured, armorTex, armorIconX, rowY, 9, 9, armorTint);

        int armorTextRgb = cachedArmor > 20
                ? EncyclopediaTheme.GOLD_BRIGHT
                : (cachedArmor > 0 ? 0xDCEBFF : 0x9A8E82);
        context.drawTextWithShadow(tr, cachedArmorText, armorIconX + 12, rowY + 1, withAlpha(armorTextRgb, alphaByte));

        // Fila 2: barra de vida pulida con bisel, estela de daño y micro-marcas
        int barX = bx + 8;
        int barW = boxW - 16;
        int barY = by + 18;
        int barH = 4;

        context.fill(barX - 1, barY - 1, barX + barW + 1, barY + barH + 1, withAlpha(0x0A0503, Math.round(alphaByte * 0.90F)));
        context.fill(barX, barY + barH + 1, barX + barW, barY + barH + 2, withAlpha(0x4A3321, Math.round(alphaByte * 0.45F)));
        context.fill(barX, barY, barX + barW, barY + barH, withAlpha(0x1D110F, Math.round(alphaByte * 0.94F)));

        if (trailRatio > hpRatio + 0.005F) {
            int trailW = Math.round(barW * trailRatio);
            if (trailW > 0) {
                int trailAlpha = Math.round(alphaByte * 0.88F);
                context.fillGradient(
                        barX, barY,
                        barX + trailW, barY + barH,
                        withAlpha(0xFFE8A3, trailAlpha),
                        withAlpha(0xD49435, trailAlpha)
                );
            }
        }

        int fillW = cachedHealth > 0.0F ? Math.max(1, Math.round(barW * hpRatio)) : 0;
        if (fillW > 0) {
            int topRgb;
            int botRgb;
            int sheenRgb;
            if (hpRatio > 0.55F) {
                topRgb = 0x5AE073;
                botRgb = 0x249942;
                sheenRgb = 0xA6F7B4;
            } else if (hpRatio > 0.25F) {
                topRgb = 0xF5C242;
                botRgb = 0xBF7A15;
                sheenRgb = 0xFFEA9E;
            } else {
                topRgb = 0xF24B53;
                botRgb = 0xA61922;
                sheenRgb = 0xFF999E;
            }
            context.fillGradient(
                    barX, barY,
                    barX + fillW, barY + barH,
                    withAlpha(topRgb, alphaByte),
                    withAlpha(botRgb, alphaByte)
            );
            context.fill(barX, barY, barX + fillW, barY + 1, withAlpha(sheenRgb, Math.round(alphaByte * 0.65F)));
        }

        // Marcas sutiles en 25%, 50% y 75% de la barra
        int notchCol = withAlpha(0x000000, Math.round(alphaByte * 0.24F));
        context.fill(barX + barW / 4, barY, barX + barW / 4 + 1, barY + barH, notchCol);
        context.fill(barX + barW / 2, barY, barX + barW / 2 + 1, barY + barH, notchCol);
        context.fill(barX + (barW * 3) / 4, barY, barX + (barW * 3) / 4 + 1, barY + barH, notchCol);
    }

    @Nullable
    private static MobEntity findLookedAtMob(MinecraftClient client) {
        if (client.world == null || client.player == null) {
            return null;
        }
        MobEntity direct = unwrapMob(client.targetedEntity, client.player);
        if (direct != null) {
            return direct;
        }

        Entity camera = client.getCameraEntity() != null ? client.getCameraEntity() : client.player;
        Vec3d eyePos = camera.getCameraPosVec(1.0F);
        Vec3d look = camera.getRotationVec(1.0F);
        Vec3d endPos = eyePos.add(look.multiply(MAX_RANGE));

        BlockHitResult blockHit = client.world.raycast(new RaycastContext(
                eyePos,
                endPos,
                RaycastContext.ShapeType.VISUAL,
                RaycastContext.FluidHandling.NONE,
                camera
        ));

        double maxDistSq = MAX_RANGE * MAX_RANGE;
        if (blockHit.getType() != HitResult.Type.MISS) {
            maxDistSq = eyePos.squaredDistanceTo(blockHit.getPos());
            endPos = blockHit.getPos();
        }

        Box searchBox = camera.getBoundingBox().stretch(endPos.subtract(eyePos)).expand(1.0D);
        EntityHitResult hit = ProjectileUtil.raycast(
                camera,
                eyePos,
                endPos,
                searchBox,
                e -> isValidMobCandidate(e, client.player),
                maxDistSq
        );
        return hit != null ? unwrapMob(hit.getEntity(), client.player) : null;
    }

    private static boolean isValidMobCandidate(@Nullable Entity entity, PlayerEntity viewer) {
        if (entity == null || entity.isRemoved() || entity.isSpectator()) {
            return false;
        }
        return unwrapMob(entity, viewer) != null;
    }

    @Nullable
    private static MobEntity unwrapMob(@Nullable Entity entity, PlayerEntity viewer) {
        if (entity instanceof EnderDragonPart part) {
            entity = part.owner;
        }
        if (!(entity instanceof MobEntity mob) || entity instanceof PlayerEntity) {
            return null;
        }
        if (!mob.isAlive()
                || mob.isRemoved()
                || mob.isSpectator()
                || mob.isInvisibleTo(viewer)
                || viewer.getVehicle() == mob
                || mob.getMaxHealth() <= 0.0F) {
            return null;
        }
        return mob;
    }

    private static void updateStats(MobEntity mob) {
        float maxHp = Math.max(1.0F, mob.getMaxHealth());
        float hp = Math.max(0.0F, mob.getHealth());
        int armor = Math.max(0, mob.getArmor());

        cachedHealth = hp;
        cachedMaxHealth = maxHp;
        cachedArmor = armor;

        boolean integerMode = maxHp >= 100.0F;
        int hpKey = integerMode
                ? (hp > 0.0F ? MathHelper.ceil(hp) : 0)
                : (hp > 0.0F ? Math.max(1, Math.round(hp * 10.0F)) : 0);
        int maxHpKey = integerMode
                ? -Math.max(1, Math.round(maxHp))
                : Math.max(1, Math.round(maxHp * 10.0F));

        if (hpKey != lastHealthKey || maxHpKey != lastMaxHealthKey) {
            lastHealthKey = hpKey;
            lastMaxHealthKey = maxHpKey;
            if (integerMode) {
                cachedHpCurText = Integer.toString(hpKey);
                cachedHpMaxSuffix = "/" + (-maxHpKey);
            } else {
                cachedHpCurText = formatTenths(hpKey);
                cachedHpMaxSuffix = "/" + formatTenths(maxHpKey);
            }
        }

        if (armor != lastArmorKey) {
            lastArmorKey = armor;
            cachedArmorText = Integer.toString(armor);
        }
    }

    private static String formatTenths(int tenths) {
        int whole = tenths / 10;
        int frac = tenths % 10;
        if (frac == 0) {
            return Integer.toString(whole);
        }
        return whole + "." + frac;
    }

    private static float computeHpRatio() {
        if (cachedMaxHealth <= 0.0F) {
            return 0.0F;
        }
        return MathHelper.clamp(cachedHealth / cachedMaxHealth, 0.0F, 1.0F);
    }

    private static boolean isHudSuppressed(MinecraftClient client) {
        return (client.options != null && (client.options.hudHidden || client.options.playerListKey.isPressed()))
                || client.currentScreen != null
                || Prueba_no1Client.isInAnyBossCinematic()
                || PlayerDeathKoOverlay.isActive()
                || PibbleDialogueOverlay.isActive()
                || DownedStateManager.isDowned(client.player);
    }

    private static int computeNonOverlappingTopY(int screenH) {
        int topY = 6;
        if (activeBossBarsBottomY > 0) {
            topY = Math.max(topY, activeBossBarsBottomY + 4);
        }
        int dayBottom = DayCounterOverlay.getActiveHudBottomY(screenH);
        if (dayBottom > 0) {
            topY = Math.max(topY, dayBottom + 4);
        }
        if (CasinoPrankManager.getClientAnexadoTicks() > 0) {
            topY = Math.max(topY, 52);
        }
        if (AntiForceFieldRenderer.isRestHudActive()) {
            topY = Math.max(topY, 52);
        }
        int colossalBottom = AntiColossalAttackRenderer.getActiveTopHudBottomY();
        if (colossalBottom > 0) {
            topY = Math.max(topY, colossalBottom + 4);
        }
        return topY;
    }

    private static int withAlpha(int rgb, int alphaByte) {
        return ((alphaByte & 0xFF) << 24) | (rgb & 0x00FFFFFF);
    }
}
