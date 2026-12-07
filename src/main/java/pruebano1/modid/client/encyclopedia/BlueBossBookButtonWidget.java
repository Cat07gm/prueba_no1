package pruebano1.modid.client.encyclopedia;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/** Botón de guía de jefes con el mismo sprite del libro de recetas en azul. */
public class BlueBossBookButtonWidget extends ButtonWidget {

    public static final int BUTTON_WIDTH = 20;
    public static final int BUTTON_HEIGHT = 18;

    private static final Identifier NORMAL_TEXTURE =
            Identifier.of(Prueba_no1.MOD_ID, "textures/gui/boss_book_button.png");
    private static final Identifier HIGHLIGHTED_TEXTURE =
            Identifier.of(Prueba_no1.MOD_ID, "textures/gui/boss_book_button_highlighted.png");

    public BlueBossBookButtonWidget(int x, int y) {
        super(
                x, y,
                BUTTON_WIDTH, BUTTON_HEIGHT,
                ScreenTexts.EMPTY,
                button -> openBossBook(),
                DEFAULT_NARRATION_SUPPLIER
        );
    }

    private static void openBossBook() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            return;
        }
        client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ITEM_BOOK_PAGE_TURN, 1.0F));
        client.setScreen(new BossGuideBookScreen(client.currentScreen));
    }

    @Override
    protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
        Identifier tex = this.isSelected() ? HIGHLIGHTED_TEXTURE : NORMAL_TEXTURE;
        context.drawTexture(
                RenderLayer::getGuiTextured,
                tex,
                this.getX(), this.getY(),
                0.0F, 0.0F,
                BUTTON_WIDTH, BUTTON_HEIGHT,
                BUTTON_WIDTH, BUTTON_HEIGHT,
                0xFFFFFFFF
        );
    }
}
