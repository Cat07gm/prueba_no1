package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.world.CreeperShieldState;

import java.util.List;

/** Icono portal en el inventario (a la derecha del libro azul) que muestra usos y abre el tutorial visual. */
public class CreeperShieldPortalWidget extends ClickableWidget {

    public static final int ICON_WIDTH = 20;
    public static final int ICON_HEIGHT = 18;

    private static final Identifier PORTAL_GRAY_TEX = Identifier.of(
            Prueba_no1.MOD_ID, "textures/gui/creeper_shield_portal_gray.png"
    );
    private static final Identifier PORTAL_BLUE_TEX = Identifier.of(
            Prueba_no1.MOD_ID, "textures/gui/creeper_shield_portal_blue.png"
    );
    private static final Identifier PORTAL_GOLD_TEX = Identifier.of(
            Prueba_no1.MOD_ID, "textures/gui/creeper_shield_portal_gold.png"
    );

    public CreeperShieldPortalWidget(int x, int y) {
        super(x, y, ICON_WIDTH, ICON_HEIGHT, ScreenTexts.EMPTY);
    }

    @Override
    protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
        int tier = CreeperShieldClientState.getLocalTier();
        int charges = CreeperShieldClientState.getLocalCharges();
        Identifier tex;
        if (tier == CreeperShieldState.TIER_GOLD && charges > 0) {
            tex = PORTAL_GOLD_TEX;
        } else if (tier == CreeperShieldState.TIER_BLUE && charges > 0) {
            tex = PORTAL_BLUE_TEX;
        } else {
            tex = PORTAL_GRAY_TEX;
        }
        context.drawTexture(
                RenderLayer::getGuiTextured,
                tex,
                this.getX(), this.getY(),
                0.0F, 0.0F,
                ICON_WIDTH, ICON_HEIGHT,
                ICON_WIDTH, ICON_HEIGHT,
                0xFFFFFFFF
        );
        if (charges > 0 && (tier == CreeperShieldState.TIER_GOLD || tier == CreeperShieldState.TIER_BLUE)) {
            float sec = (Util.getMeasuringTimeMs() % 10000L) / 1000.0F;
            float pulse = 0.5F + 0.5F * MathHelper.sin(sec * 3.8F);
            int pulseAlpha = Math.round(MathHelper.lerp(pulse, 16.0F, 42.0F));
            int glowRgb = (tier == CreeperShieldState.TIER_GOLD) ? 0xFFD95A : 0x5EE0FF;
            context.fill(
                    this.getX() + 7, this.getY() + 5,
                    this.getX() + 13, this.getY() + 11,
                    (pulseAlpha << 24) | glowRgb
            );
        }
        if (this.isHovered()) {
            int hoverBorder = (tier == CreeperShieldState.TIER_GOLD && charges > 0)
                    ? 0x77FFE082
                    : (tier == CreeperShieldState.TIER_BLUE && charges > 0 ? 0x777BE8FF : 0x66B8C0CE);
            context.drawTexture(
                    RenderLayer::getGuiTextured,
                    tex,
                    this.getX(), this.getY(),
                    0.0F, 0.0F,
                    ICON_WIDTH, ICON_HEIGHT,
                    ICON_WIDTH, ICON_HEIGHT,
                    0x44FFFFFF
            );
            context.fill(this.getX() + 4, this.getY() + 1, this.getX() + 16, this.getY() + 2, hoverBorder);
            context.fill(this.getX() + 2, this.getY() + 16, this.getX() + 18, this.getY() + 17, hoverBorder);
        }
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            return;
        }
        client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        client.setScreen(new CreeperShieldTutorialScreen(client.currentScreen));
    }

    public List<Text> buildTooltipLines() {
        int tier = CreeperShieldClientState.getLocalTier();
        int charges = CreeperShieldClientState.getLocalCharges();
        int uses = (tier != CreeperShieldState.TIER_NONE && charges > 0) ? charges : 0;
        return List.of(Text.literal("Usos: " + uses));
    }

    @Override
    public void playDownSound(SoundManager soundManager) {
    }

    @Override
    protected void appendClickableNarrations(NarrationMessageBuilder builder) {
    }
}
