package pruebano1.modid.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.LogoDrawer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;

@Mixin(LogoDrawer.class)
public abstract class LogoDrawerMixin {

    @Unique
    private static final Identifier LONTERRY_TITLE_TEXTURE =
            Identifier.of("prueba_no1", "textures/gui/title/lon_terry_title.png");

    @Unique
    private static final int LONTERRY_WIDTH = 116;

    @Unique
    private static final int LONTERRY_HEIGHT = 22;

    @Shadow
    @Final
    private boolean ignoreAlpha;

    @Inject(method = "draw(Lnet/minecraft/client/gui/DrawContext;IFI)V", at = @At("TAIL"))
    private void drawLonTerrySubtitleAboveLogo(DrawContext context, int screenWidth, float alpha, int y, CallbackInfo ci) {
        float effectiveAlpha = MathHelper.clamp(this.ignoreAlpha ? 1.0F : alpha, 0.0F, 1.0F);
        if (effectiveAlpha <= 0.01F) {
            return;
        }

        int drawX = screenWidth / 2 - LONTERRY_WIDTH / 2;
        int drawY = y - 19;

        int shadowTint = ColorHelper.getArgb(Math.round(effectiveAlpha * 115.0F), 12, 5, 3);
        context.drawTexture(
                RenderLayer::getGuiTextured,
                LONTERRY_TITLE_TEXTURE,
                drawX + 1,
                drawY + 1,
                0.0F,
                0.0F,
                LONTERRY_WIDTH,
                LONTERRY_HEIGHT,
                LONTERRY_WIDTH,
                LONTERRY_HEIGHT,
                shadowTint
        );

        int color = ColorHelper.getWhite(effectiveAlpha);
        context.drawTexture(
                RenderLayer::getGuiTextured,
                LONTERRY_TITLE_TEXTURE,
                drawX,
                drawY,
                0.0F,
                0.0F,
                LONTERRY_WIDTH,
                LONTERRY_HEIGHT,
                LONTERRY_WIDTH,
                LONTERRY_HEIGHT,
                color
        );

        int alphaByte = MathHelper.clamp(Math.round(effectiveAlpha * 255.0F), 0, 255);
        int midY = drawY + 10;
        drawFlankingOrnament(context, drawX - 9, midY, -1, alphaByte);
        drawFlankingOrnament(context, drawX + LONTERRY_WIDTH + 4, midY, 1, alphaByte);
    }

    @Unique
    private static void drawFlankingOrnament(DrawContext context, int gemX, int midY, int outwardDir, int alphaByte) {
        int gemY = midY - 2;
        int shadowColor = withAlpha(0x000000, Math.round(alphaByte * 0.40F));
        int woodDark = withAlpha(EncyclopediaTheme.WOOD_OUTER_BORDER, alphaByte);
        int goldBright = withAlpha(EncyclopediaTheme.GOLD_BRIGHT, alphaByte);
        int goldMain = withAlpha(EncyclopediaTheme.GOLD_MAIN, alphaByte);
        int goldDeep = withAlpha(EncyclopediaTheme.GOLD_DEEP, alphaByte);
        int scarletMain = withAlpha(EncyclopediaTheme.SCARLET_MAIN, alphaByte);
        int scarletBright = withAlpha(EncyclopediaTheme.SCARLET_BRIGHT, alphaByte);

        // 5x5 scarlet-and-gold clasp gem
        context.fill(gemX + 1, gemY + 1, gemX + 6, gemY + 6, shadowColor);
        context.fill(gemX, gemY, gemX + 5, gemY + 5, woodDark);
        context.fill(gemX + 1, gemY + 1, gemX + 4, gemY + 4, goldMain);
        context.fill(gemX + 1, gemY + 1, gemX + 3, gemY + 2, goldBright);
        context.fill(gemX + 2, gemY + 2, gemX + 3, gemY + 3, scarletBright);

        // 14px tapered horizontal filigree extending outward from the gem
        int lineStartX = outwardDir < 0 ? gemX - 15 : gemX + 6;
        int lineEndX = lineStartX + 14;
        int innerStartX = outwardDir < 0 ? lineEndX - 6 : lineStartX;
        int innerEndX = outwardDir < 0 ? lineEndX : lineStartX + 6;
        int outerTipStartX = outwardDir < 0 ? lineStartX : lineEndX - 4;
        int outerTipEndX = outwardDir < 0 ? lineStartX + 4 : lineEndX;
        int scarletAccentX = outwardDir < 0 ? lineEndX - 4 : lineStartX + 1;

        context.fill(lineStartX, midY + 1, lineEndX, midY + 2, woodDark);
        context.fill(lineStartX, midY, lineEndX, midY + 1, goldMain);
        context.fill(innerStartX, midY, innerEndX, midY + 1, goldBright);
        context.fill(outerTipStartX, midY, outerTipEndX, midY + 1, goldDeep);
        context.fill(scarletAccentX, midY - 1, scarletAccentX + 3, midY, scarletMain);
    }

    @Unique
    private static int withAlpha(int rgbOrArgb, int alphaByte) {
        return ((alphaByte & 0xFF) << 24) | (rgbOrArgb & 0x00FFFFFF);
    }
}
