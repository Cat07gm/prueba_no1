package pruebano1.modid.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.BossBarHud;
import net.minecraft.client.gui.hud.ClientBossBar;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.client.AntiLonTerryBossBarRenderer;
import pruebano1.modid.client.MobHealthHudOverlay;

import java.util.Map;
import java.util.UUID;

/** Mixin de integración con el motor base. */
@Mixin(BossBarHud.class)
public abstract class BossBarHudMixin {

    @Shadow
    @Final
    private MinecraftClient client;

    @Shadow
    @Final
    private Map<UUID, ClientBossBar> bossBars;

    @Unique
    private boolean pruebaNo1$skipNextVanillaTitle = false;

    @Inject(method = "render", at = @At("HEAD"))
    private void pruebaNo1$trackActiveBossBarsBottom(DrawContext context, CallbackInfo ci) {
        if (this.bossBars == null || this.bossBars.isEmpty()) {
            MobHealthHudOverlay.setActiveBossBarsBottomY(0);
            return;
        }
        int y = 12;
        int maxY = context.getScaledWindowHeight() / 3;
        int lastBottom = 0;
        int count = this.bossBars.size();
        for (int i = 0; i < count; i++) {
            lastBottom = y + 11;
            y += 19;
            if (y >= maxY) {
                break;
            }
        }
        MobHealthHudOverlay.setActiveBossBarsBottomY(lastBottom);
    }

    @Inject(
            method = "renderBossBar(Lnet/minecraft/client/gui/DrawContext;IILnet/minecraft/entity/boss/BossBar;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void pruebaNo1$renderCustomAntiLonTerryBar(
            DrawContext context,
            int x,
            int y,
            BossBar bossBar,
            CallbackInfo ci
    ) {
        if (AntiLonTerryBossBarRenderer.isAntiLonTerryBossBar(bossBar)) {
            this.pruebaNo1$skipNextVanillaTitle = true;
            AntiLonTerryBossBarRenderer.render(context, this.client, x, y, bossBar);
            ci.cancel();
        } else {
            this.pruebaNo1$skipNextVanillaTitle = false;
        }
    }

    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/DrawContext;drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)I"
            )
    )
    private int pruebaNo1$skipVanillaAntiLonTerryTitle(
            DrawContext instance,
            TextRenderer textRenderer,
            Text text,
            int x,
            int y,
            int color
    ) {
        if (this.pruebaNo1$skipNextVanillaTitle) {
            this.pruebaNo1$skipNextVanillaTitle = false;
            return 0;
        }
        return instance.drawTextWithShadow(textRenderer, text, x, y, color);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void pruebaNo1$afterBossBarsRender(DrawContext context, CallbackInfo ci) {
        this.pruebaNo1$skipNextVanillaTitle = false;
        AntiLonTerryBossBarRenderer.pruneStaleStates();
    }

    @Inject(method = "clear", at = @At("RETURN"))
    private void pruebaNo1$onBossBarsClear(CallbackInfo ci) {
        MobHealthHudOverlay.setActiveBossBarsBottomY(0);
    }
}
