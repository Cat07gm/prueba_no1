package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import pruebano1.modid.ModSounds;
import pruebano1.modid.Prueba_no1;

/** Superposición de KO: pantalla completa solo para el caído y alerta PiP compacta para compañeros vivos. */
public class PlayerDeathKoOverlay {

    private static final int UNIQUE_FRAME_COUNT = 40;
    private static final int VIRTUAL_FRAME_COUNT = 80;
    private static final Identifier[] FRAMES = new Identifier[UNIQUE_FRAME_COUNT];

    static {
        for (int i = 0; i < UNIQUE_FRAME_COUNT; i++) {
            FRAMES[i] = Identifier.of(
                    Prueba_no1.MOD_ID,
                    String.format("textures/gui/ko_frames/frame_%03d.png", i)
            );
        }
    }

    public static final int TOTAL_DURATION_TICKS = 110;
    private static final float FADE_IN_TICKS = 16.0F;
    private static final float FADE_OUT_TICKS = 22.0F;

    private static int ticksRemaining = 0;
    private static int localRespawnLockTicks = 0;
    private static boolean localPlayerDied = false;
    private static String activeDeadName = "";
    private static String cachedLabelName = null;
    private static Text cachedPipLabel = Text.empty();
    private static int lastBoundFrame = -1;

    public static void onDeathScreenInit() {
        localRespawnLockTicks = TOTAL_DURATION_TICKS;
        localPlayerDied = true;
    }

    public static void trigger(String deadPlayerName) {
        MinecraftClient client = MinecraftClient.getInstance();
        boolean selfDied = client != null
                && client.player != null
                && (!client.player.isAlive() || client.player.getName().getString().equals(deadPlayerName));

        // Si nosotros ya estamos muertos viendo nuestra pantalla de KO, no degradarla a alerta pequeña
        if (!selfDied && localPlayerDied && ticksRemaining > 0) {
            return;
        }

        ticksRemaining = TOTAL_DURATION_TICKS;
        localPlayerDied = selfDied;
        activeDeadName = deadPlayerName == null ? "MoMo" : deadPlayerName;

        if (client != null) {
            if (selfDied) {
                localRespawnLockTicks = TOTAL_DURATION_TICKS;
                client.getSoundManager().play(PositionedSoundInstance.master(ModSounds.PLAYER_DEATH_KO, 1.0F, 1.0F));
            } else {
                client.getSoundManager().play(PositionedSoundInstance.master(ModSounds.PLAYER_DEATH_KO, 1.0F, 0.42F));
            }
        }
    }

    public static void tick() {
        if (ticksRemaining > 0) {
            ticksRemaining--;
            if (ticksRemaining == 0) {
                localPlayerDied = false;
                destroyLoadedFrames();
            }
        }
        if (localRespawnLockTicks > 0) {
            localRespawnLockTicks--;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.player != null && client.player.isAlive()
                && !(client.currentScreen instanceof DeathScreen)) {
            localRespawnLockTicks = 0;
            if (localPlayerDied) {
                localPlayerDied = false;
            }
        }
    }

    public static boolean isActive() {
        return ticksRemaining > 0;
    }

    public static boolean isRespawnLocked() {
        return (ticksRemaining > 0 && localPlayerDied) || localRespawnLockTicks > 0;
    }

    public static void reset() {
        ticksRemaining = 0;
        localRespawnLockTicks = 0;
        localPlayerDied = false;
        activeDeadName = "";
        cachedLabelName = null;
        cachedPipLabel = Text.empty();
        destroyLoadedFrames();
    }

    private static void destroyLoadedFrames() {
        if (lastBoundFrame < 0) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.getTextureManager() != null) {
            client.getTextureManager().destroyTexture(FRAMES[lastBoundFrame]);
        }
        lastBoundFrame = -1;
    }

    public static void render(DrawContext context, float tickDelta) {
        if (ticksRemaining <= 0) {
            return;
        }

        int screenW = context.getScaledWindowWidth();
        int screenH = context.getScaledWindowHeight();

        float elapsed = (TOTAL_DURATION_TICKS - ticksRemaining) + tickDelta;
        float progress = MathHelper.clamp(elapsed / (float) TOTAL_DURATION_TICKS, 0.0F, 1.0F);
        int virtualFrame = MathHelper.clamp((int) (progress * VIRTUAL_FRAME_COUNT), 0, VIRTUAL_FRAME_COUNT - 1);
        int frameIndex = virtualFrame % UNIQUE_FRAME_COUNT;

        if (frameIndex != lastBoundFrame) {
            if (lastBoundFrame >= 0) {
                MinecraftClient client = MinecraftClient.getInstance();
                if (client != null && client.getTextureManager() != null) {
                    client.getTextureManager().destroyTexture(FRAMES[lastBoundFrame]);
                }
            }
            lastBoundFrame = frameIndex;
        }

        float alpha = 1.0F;
        if (elapsed < FADE_IN_TICKS) {
            alpha = MathHelper.clamp(elapsed / FADE_IN_TICKS, 0.0F, 1.0F);
        } else if ((TOTAL_DURATION_TICKS - elapsed) < FADE_OUT_TICKS) {
            alpha = MathHelper.clamp((TOTAL_DURATION_TICKS - elapsed) / FADE_OUT_TICKS, 0.0F, 1.0F);
        }

        int alphaByte = MathHelper.clamp((int) (alpha * 255.0F), 0, 255);
        if (alphaByte <= 4) {
            return;
        }
        int color = (alphaByte << 24) | 0x00FFFFFF;

        if (localPlayerDied) {
            context.drawTexture(
                    RenderLayer::getGuiTextured,
                    FRAMES[frameIndex],
                    0, 0,
                    0.0F, 0.0F,
                    screenW, screenH,
                    screenW, screenH,
                    color
            );
            return;
        }

        // Modo cooperativo (~4 jugadores): alerta Picture-in-Picture en esquina superior derecha sin tapar el combate
        int pipW = 116;
        int pipH = 66;
        int pipX = Math.max(8, screenW - pipW - 10);
        int pipY = 10;
        int panelBg = (MathHelper.clamp((int) (alpha * 200.0F), 0, 255) << 24) | 0x120608;
        int borderCol = (MathHelper.clamp((int) (alpha * 225.0F), 0, 255) << 24) | 0xD9383A;

        context.fill(pipX - 3, pipY - 3, pipX + pipW + 3, pipY + pipH + 16, panelBg);
        context.drawBorder(pipX - 3, pipY - 3, pipW + 6, pipH + 19, borderCol);
        context.drawTexture(
                RenderLayer::getGuiTextured,
                FRAMES[frameIndex],
                pipX, pipY,
                0.0F, 0.0F,
                pipW, pipH,
                pipW, pipH,
                color
        );

        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.textRenderer != null) {
            if (!activeDeadName.equals(cachedLabelName)) {
                cachedLabelName = activeDeadName;
                cachedPipLabel = Text.literal("☠ " + activeDeadName + " cayó").formatted(Formatting.RED);
            }
            int textColor = (alphaByte << 24) | 0xFFD6D6;
            int lw = client.textRenderer.getWidth(cachedPipLabel);
            int tx = pipX + Math.max(0, (pipW - lw) / 2);
            context.drawTextWithShadow(client.textRenderer, cachedPipLabel, tx, pipY + pipH + 4, textColor);
        }
    }
}
