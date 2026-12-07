package pruebano1.modid.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.mixin.TextureManagerAccessor;

import java.io.InputStream;

/** Anima el ícono del mod en Mod Menu usando un sprite strip PNG sin inicializar AWT. */
public final class ModIconAnimator {

    private static final String MODS_SCREEN_CLASS = "com.terraformersmc.modmenu.gui.ModsScreen";
    private static final Identifier MOD_MENU_ICON_ID = Identifier.of("modmenu", Prueba_no1.MOD_ID + "_icon");
    private static final String STRIP_RESOURCE_PATH = "/assets/" + Prueba_no1.MOD_ID + "/textures/gui/mod_icon_strip.png";
    private static final int ICON_SIZE = 128;
    private static final int[] FRAME_DELAYS_MS = {
            100, 100, 100, 100, 100, 100, 100, 100, 100, 100, 100, 100, 100, 100,
            50, 50, 50, 50, 80, 50, 50, 50, 50, 50, 50, 50, 50, 50, 50, 50, 50, 50, 50, 50, 50,
            100, 100, 100, 100, 100, 100, 100, 100, 100, 100, 100, 100, 100, 100,
            50, 50, 50, 50, 50, 50, 50
    };

    private static NativeImage stripImage = null;
    private static int frameCount = 0;
    private static boolean loadAttempted = false;
    private static NativeImageBackedTexture animatedTexture = null;
    private static int currentFrame = 0;
    private static long lastFrameAdvanceMs = 0L;

    private ModIconAnimator() {
    }

    public static void tick(MinecraftClient client) {
        if (client == null || client.currentScreen == null
                || !MODS_SCREEN_CLASS.equals(client.currentScreen.getClass().getName())) {
            releaseOffscreenResources();
            return;
        }

        ensureStripLoaded();
        if (stripImage == null || frameCount <= 0) {
            return;
        }

        TextureManager tm = client.getTextureManager();
        AbstractTexture current = ((TextureManagerAccessor) tm).pruebaNo1$getTextures().get(MOD_MENU_ICON_ID);
        if (current == null) {
            return;
        }

        long now = System.currentTimeMillis();
        if (animatedTexture == null || animatedTexture.getImage() == null || current != animatedTexture) {
            if (animatedTexture != null && current != animatedTexture) {
                animatedTexture.close();
                animatedTexture = null;
            }
            NativeImageBackedTexture tex = new NativeImageBackedTexture(ICON_SIZE, ICON_SIZE, false);
            copyFrameToTarget(tex.getImage(), currentFrame);
            tex.upload();
            animatedTexture = tex;
            tm.registerTexture(MOD_MENU_ICON_ID, tex);
            lastFrameAdvanceMs = now;
            return;
        }

        if (lastFrameAdvanceMs == 0L) {
            lastFrameAdvanceMs = now;
            return;
        }

        int delayMs = currentFrame < FRAME_DELAYS_MS.length ? FRAME_DELAYS_MS[currentFrame] : 100;
        if (now - lastFrameAdvanceMs >= delayMs) {
            currentFrame = (currentFrame + 1) % frameCount;
            copyFrameToTarget(animatedTexture.getImage(), currentFrame);
            animatedTexture.upload();
            lastFrameAdvanceMs = now;
        }
    }

    private static void copyFrameToTarget(NativeImage target, int frame) {
        stripImage.copyRect(target, 0, frame * ICON_SIZE, 0, 0, ICON_SIZE, ICON_SIZE, false, false);
    }

    private static void ensureStripLoaded() {
        if (stripImage != null || loadAttempted) {
            return;
        }
        loadAttempted = true;
        try (InputStream raw = ModIconAnimator.class.getResourceAsStream(STRIP_RESOURCE_PATH)) {
            if (raw == null) {
                return;
            }
            NativeImage loaded = NativeImage.read(raw);
            int count = loaded.getHeight() / ICON_SIZE;
            if (count <= 0 || loaded.getWidth() < ICON_SIZE) {
                loaded.close();
                return;
            }
            stripImage = loaded;
            frameCount = count;
        } catch (Exception e) {
            Prueba_no1.LOGGER.warn("No se pudo cargar {} para animar el icono en Mod Menu.", STRIP_RESOURCE_PATH, e);
        }
    }

    private static void releaseOffscreenResources() {
        lastFrameAdvanceMs = 0L;
        loadAttempted = false;
        if (stripImage != null) {
            stripImage.close();
            stripImage = null;
            frameCount = 0;
        }
    }
}
