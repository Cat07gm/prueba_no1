package pruebano1.modid.mixin;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import pruebano1.modid.client.TextFieldShadowAccess;

/** Controla la sombra de texto en TextFieldWidget para evitar borrosidad sobre pergamino claro. */
@Mixin(TextFieldWidget.class)
public abstract class TextFieldWidgetShadowMixin implements TextFieldShadowAccess {

    @Unique
    private boolean pruebano1$textShadow = true;

    @Override
    public void pruebano1$setTextShadow(boolean shadow) {
        this.pruebano1$textShadow = shadow;
    }

    @Redirect(
            method = "renderWidget(Lnet/minecraft/client/gui/DrawContext;IIF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/OrderedText;III)I"
            )
    )
    private int pruebano1$redirectOrderedShadow(
            DrawContext context,
            TextRenderer textRenderer,
            OrderedText text,
            int x,
            int y,
            int color
    ) {
        return context.drawText(textRenderer, text, x, y, color, this.pruebano1$textShadow);
    }

    @Redirect(
            method = "renderWidget(Lnet/minecraft/client/gui/DrawContext;IIF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)I"
            )
    )
    private int pruebano1$redirectTextShadow(
            DrawContext context,
            TextRenderer textRenderer,
            Text text,
            int x,
            int y,
            int color
    ) {
        return context.drawText(textRenderer, text, x, y, color, this.pruebano1$textShadow);
    }

    @Redirect(
            method = "renderWidget(Lnet/minecraft/client/gui/DrawContext;IIF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;III)I"
            )
    )
    private int pruebano1$redirectStringShadow(
            DrawContext context,
            TextRenderer textRenderer,
            String text,
            int x,
            int y,
            int color
    ) {
        return context.drawText(textRenderer, text, x, y, color, this.pruebano1$textShadow);
    }
}
