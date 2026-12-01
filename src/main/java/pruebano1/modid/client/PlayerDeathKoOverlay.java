package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import pruebano1.modid.ModSounds;
import pruebano1.modid.Prueba_no1;

/** Interfaz gráfica y superposición en cliente. */
public class PlayerDeathKoOverlay {

    private static final int FRAME_COUNT = 80;
    private static final Identifier[] FRAMES = new Identifier[FRAME_COUNT];

    static {
        for (int i = 0; i < FRAME_COUNT; i++) {
            FRAMES[i] = Identifier.of(
                    Prueba_no1.MOD_ID,
                    String.format("textures/gui/ko_frames/frame_%03d.png", i)
            );
        }
    }

    // Comunicación de red
    public static final int TOTAL_DURATION_TICKS = 110;
    private static final float FADE_IN_TICKS = 16.0F;
    private static final float FADE_OUT_TICKS = 22.0F;

    private static int ticksRemaining = 0;
    private static int localRespawnLockTicks = 0;

    public static void onDeathScreenInit() {
        localRespawnLockTicks = TOTAL_DURATION_TICKS;
    }

    public static void trigger(String deadPlayerName) {
        ticksRemaining = TOTAL_DURATION_TICKS;

        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null) {
            if (client.player != null
                    && (!client.player.isAlive() || client.player.getName().getString().equals(deadPlayerName))) {
                localRespawnLockTicks = TOTAL_DURATION_TICKS;
            }
            client.getSoundManager().play(PositionedSoundInstance.master(ModSounds.PLAYER_DEATH_KO, 1.0F, 1.0F));
        }
    }

    public static void tick() {
        if (ticksRemaining > 0) {
            ticksRemaining--;
        }
        if (localRespawnLockTicks > 0) {
            localRespawnLockTicks--;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.player != null && client.player.isAlive()
                && !(client.currentScreen instanceof DeathScreen)) {
            localRespawnLockTicks = 0;
        }
    }

    public static boolean isActive() {
        return ticksRemaining > 0;
    }

    public static boolean isRespawnLocked() {
        return ticksRemaining > 0 || localRespawnLockTicks > 0;
    }

    public static void reset() {
        ticksRemaining = 0;
        localRespawnLockTicks = 0;
    }

    public static void render(DrawContext context, float tickDelta) {
        if (ticksRemaining <= 0) {
            return;
        }

        int screenW = context.getScaledWindowWidth();
        int screenH = context.getScaledWindowHeight();

        float elapsed = (TOTAL_DURATION_TICKS - ticksRemaining) + tickDelta;
        float progress = MathHelper.clamp(elapsed / (float) TOTAL_DURATION_TICKS, 0.0F, 1.0F);

        // Seleccionar el fotograma actual del video (0 a 79)
        int frameIndex = MathHelper.clamp((int) (progress * FRAME_COUNT), 0, FRAME_COUNT - 1);

        // Sección auxiliar
        float alpha = 1.0F;
        if (elapsed < FADE_IN_TICKS) {
            alpha = MathHelper.clamp(elapsed / FADE_IN_TICKS, 0.0F, 1.0F);
        } else if ((TOTAL_DURATION_TICKS - elapsed) < FADE_OUT_TICKS) {
            alpha = MathHelper.clamp((TOTAL_DURATION_TICKS - elapsed) / FADE_OUT_TICKS, 0.0F, 1.0F);
        }

        int alphaByte = MathHelper.clamp((int) (alpha * 255.0F), 0, 255);
        int color = (alphaByte << 24) | 0x00FFFFFF;

        // Renderizado e interfaz
        context.drawTexture(
                RenderLayer::getGuiTextured,
                FRAMES[frameIndex],
                0, 0,
                0.0F, 0.0F,
                screenW, screenH,
                screenW, screenH,
                color
        );
    }
}
