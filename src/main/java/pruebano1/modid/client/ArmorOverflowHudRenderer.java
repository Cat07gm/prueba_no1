package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.client.encyclopedia.EncyclopediaRarity;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;
import pruebano1.modid.world.AstralitaSpikeChargeManager;

public final class ArmorOverflowHudRenderer {

    public static final int VANILLA_MAX_ARMOR = 20;
    private static final int ICONS_PER_BAR = 10;
    private static final int POINTS_PER_BAR = 20;
    private static final int MAX_OVERFLOW_TIER = 4;

    private static final int LEGENDARY_GOLD_PRIMARY = 0xFFF2B632;
    private static final int LEGENDARY_GOLD_HIGHLIGHT = 0xFFFFDF66;

    private static final Identifier OUTLINE_FULL_TEXTURE =
            Identifier.of(Prueba_no1.MOD_ID, "hud/armor_outline_full");
    private static final Identifier OUTLINE_HALF_TEXTURE =
            Identifier.of(Prueba_no1.MOD_ID, "hud/armor_outline_half");

    private ArmorOverflowHudRenderer() {
    }

    public static void renderOverflowOutlines(
            DrawContext context,
            PlayerEntity player,
            int topY,
            int heartRows,
            int heartRowHeight,
            int leftX
    ) {
        if (player == null) {
            return;
        }

        int armor = player.getArmor();
        if (armor <= VANILLA_MAX_ARMOR) {
            return;
        }

        int y = topY - (heartRows - 1) * heartRowHeight - 10;

        int overflow = armor - VANILLA_MAX_ARMOR;
        int rawTier = (overflow - 1) / POINTS_PER_BAR + 1;
        int currentTier;
        int pointsInTier;
        if (rawTier > MAX_OVERFLOW_TIER) {
            currentTier = MAX_OVERFLOW_TIER;
            pointsInTier = POINTS_PER_BAR;
        } else {
            currentTier = rawTier;
            pointsInTier = overflow - (currentTier - 1) * POINTS_PER_BAR;
        }
        int previousTier = currentTier - 1;

        float animTimeSeconds = (Util.getMeasuringTimeMs() % 100000L) / 1000.0F;
        int currentColor = getTierOutlineColor(currentTier, animTimeSeconds);
        int previousColor = getTierOutlineColor(previousTier, animTimeSeconds);

        if (previousTier >= 1) {
            for (int i = 0; i < ICONS_PER_BAR; i++) {
                if (i * 2 + 1 >= pointsInTier) {
                    context.drawGuiTexture(
                            RenderLayer::getGuiTextured,
                            OUTLINE_FULL_TEXTURE,
                            leftX + i * 8,
                            y,
                            9,
                            9,
                            previousColor
                    );
                }
            }
        }

        for (int i = 0; i < ICONS_PER_BAR; i++) {
            int iconX = leftX + i * 8;
            int threshold = i * 2 + 1;
            if (threshold < pointsInTier) {
                context.drawGuiTexture(
                        RenderLayer::getGuiTextured,
                        OUTLINE_FULL_TEXTURE,
                        iconX,
                        y,
                        9,
                        9,
                        currentColor
                );
            } else if (threshold == pointsInTier) {
                context.drawGuiTexture(
                        RenderLayer::getGuiTextured,
                        OUTLINE_HALF_TEXTURE,
                        iconX,
                        y,
                        9,
                        9,
                        currentColor
                );
            }
        }
    }

    public static void renderAstralitaSpikeBar(
            DrawContext context,
            PlayerEntity player,
            int topY,
            int heartRows,
            int heartRowHeight,
            int leftX
    ) {
        int armorRowY = topY - (heartRows - 1) * heartRowHeight - 10;
        renderAstralitaSpikeBarAt(context, player, leftX, armorRowY - 5);
    }

    public static void renderAstralitaSpikeBarCreative(DrawContext context, PlayerEntity player) {
        if (context == null || player == null) {
            return;
        }
        int leftX = (context.getScaledWindowWidth() / 2) - 91;
        int barY = context.getScaledWindowHeight() - 48;
        renderAstralitaSpikeBarAt(context, player, leftX, barY);
    }

    private static void renderAstralitaSpikeBarAt(DrawContext context, PlayerEntity player, int leftX, int barY) {
        if (player == null || !player.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItem.ASTRALITA_CROMICA_CHESTPLATE)) {
            return;
        }
        int hits = AstralitaSpikeChargeManager.getClientHitCount(player);
        float ratio = AstralitaSpikeChargeManager.getClientChargeRatio(player);
        if (hits <= 0 && ratio <= 0.01F) {
            return;
        }
        float barRatio = hits > 0 ? MathHelper.clamp(hits / (float) AstralitaSpikeChargeManager.MAX_STACKS, 0.0F, 1.0F) : ratio;
        int barW = 81;
        int fillW = Math.max(1, Math.round(barW * barRatio));

        float animSec = (Util.getMeasuringTimeMs() % 100000L) / 1000.0F;
        float wave = 0.5F + 0.5F * MathHelper.sin(animSec * 4.0F);
        int fillColor = EncyclopediaTheme.lerpArgb(0xFF38BDF8, 0xFFC084FC, wave);

        context.fill(leftX - 1, barY - 1, leftX + barW + 1, barY + 4, 0xAA0B0E17);
        context.fill(leftX, barY, leftX + barW, barY + 3, 0xFF1F2437);
        context.fill(leftX, barY, leftX + fillW, barY + 3, fillColor);

        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        int shownHits = Math.max(1, hits);
        double bonusDmg = shownHits * AstralitaSpikeChargeManager.DAMAGE_PER_STACK;
        float holdSec = AstralitaSpikeChargeManager.getClientHoldSeconds(player);
        String holdTxt = holdSec > 0.05F
                ? String.format(java.util.Locale.ROOT, " · %.0fs", Math.ceil(holdSec))
                : "";
        String label = "Pinchos " + shownHits + "/" + AstralitaSpikeChargeManager.MAX_STACKS
                + " (+" + String.format(java.util.Locale.ROOT, "%.1f", bonusDmg) + " dmg)" + holdTxt;
        var matrices = context.getMatrices();
        matrices.push();
        matrices.translate(leftX, barY - 7, 0.0F);
        matrices.scale(0.75F, 0.75F, 1.0F);
        context.drawTextWithShadow(font, label, 0, 0, 0xFFE2E8F0);
        matrices.pop();
    }

    private static int getTierOutlineColor(int tier, float animTimeSeconds) {
        if (tier <= 0) {
            return 0;
        }
        float wave = 0.5F + 0.5F * MathHelper.sin(animTimeSeconds * 3.2F);
        return switch (tier) {
            case 1 -> EncyclopediaRarity.RARE.getBorderColor();
            case 2 -> EncyclopediaRarity.EPIC.getBorderColor();
            case 3 -> EncyclopediaTheme.lerpArgb(LEGENDARY_GOLD_PRIMARY, LEGENDARY_GOLD_HIGHLIGHT, wave);
            default -> EncyclopediaTheme.lerpArgb(EncyclopediaTheme.SCARLET_MAIN, EncyclopediaTheme.SCARLET_BRIGHT, wave);
        };
    }
}
