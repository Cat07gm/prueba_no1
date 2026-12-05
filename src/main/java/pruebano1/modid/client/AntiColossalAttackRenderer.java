package pruebano1.modid.client;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.ActiveBossTracker;
import pruebano1.modid.entity.AntiLonTerryEntity;
import pruebano1.modid.network.AntiColossalAttackPayload;
import pruebano1.modid.network.AntiGrabTapPayload;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Componente de renderizado en cliente. */
public final class AntiColossalAttackRenderer {

    private static final Identifier CLEAN_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID, "textures/entity/anti_lon_terry.png"
    );
    private static final Identifier GLOW_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID, "textures/entity/anti_lon_terry_glow.png"
    );
    private static final Identifier PHASE3_CLEAN_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID, "textures/entity/anti_lon_terry_phase3.png"
    );
    private static final Identifier PHASE3_GLOW_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID, "textures/entity/anti_lon_terry_phase3_glow.png"
    );
    private static final Identifier GLITCH_OVERLAY_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID, "textures/entity/anti_lon_terry_glitch_overlay.png"
    );
    private static final Identifier REYNOSA_BADGE_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID, "textures/gui/reynosa_title_badge.png"
    );
    private static final Identifier WHITE_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID, "textures/entity/guard_projectile_white.png"
    );

    private static final int LIGHT_FULL = LightmapTextureManager.MAX_LIGHT_COORDINATE;
    private static final int OVERLAY_DEFAULT = OverlayTexture.DEFAULT_UV;
    private static final float TEX_SIZE = 128.0F;

    private static final Map<Integer, ClientAttackState> ACTIVE_STATES = new ConcurrentHashMap<>();
    private static final Random HUD_RNG = new Random();

    private static boolean wasJumpKeyDown = false;
    private static int localTapFlashTicks = 0;
    private static int localOptimisticTaps = 0;
    private static int lastTopMechanicHudBottomY = 0;

    private static final class ClientGrabSlot {
        @Nullable UUID playerUuid;
        double x, y, z;
        int elapsedTicks;
        int currentTaps;
        int requiredTaps = AntiLonTerryEntity.HAND_GRAB_REQUIRED_TAPS;
        int outcome = AntiColossalAttackPayload.GRAB_OUTCOME_HOLDING;
        int aftermathTicks = 0;
        float handYawRad;
        boolean leftHand;
        int tapFlashTicks = 0;
    }

    private record LocalGrabRef(int bossEntityId, int totalTicks, ClientGrabSlot slot) {}

    private static final class ClientAttackState {
        final int bossEntityId;
        int mode;
        int elapsedTicks;
        int totalTicks;
        double arenaCenterX;
        double arenaBaseY;
        double arenaCenterZ;
        double arenaHalfSpan;
        double leftTargetX;
        double leftTargetY;
        double leftTargetZ;
        double rightTargetX;
        double rightTargetY;
        double rightTargetZ;
        float crushRadius;
        final List<ClientGrabSlot> grabs = new ArrayList<>();
        int phase3Side = -1;
        int phase3TeleportTicks = 0;
        AntiColossalAttackPayload.MechanicHudState mechanicHud = AntiColossalAttackPayload.MechanicHudState.NONE;
        int staleTicks;

        ClientAttackState(int bossEntityId) {
            this.bossEntityId = bossEntityId;
        }
    }

    private AntiColossalAttackRenderer() {
    }

    public static void applyPayload(AntiColossalAttackPayload payload) {
        if (payload == null) {
            return;
        }
        if (payload.mode() == AntiColossalAttackPayload.MODE_NONE) {
            ACTIVE_STATES.remove(payload.bossEntityId());
            if (ACTIVE_STATES.isEmpty()) {
                localOptimisticTaps = 0;
            }
            return;
        }

        ClientAttackState state = ACTIVE_STATES.computeIfAbsent(payload.bossEntityId(), ClientAttackState::new);

        state.mode = payload.mode();
        state.elapsedTicks = payload.elapsedTicks();
        state.totalTicks = Math.max(1, payload.totalTicks());
        state.arenaCenterX = payload.arenaCenterX();
        state.arenaBaseY = payload.arenaBaseY();
        state.arenaCenterZ = payload.arenaCenterZ();
        state.arenaHalfSpan = payload.arenaHalfSpan();
        state.leftTargetX = payload.leftTargetX();
        state.leftTargetY = payload.leftTargetY();
        state.leftTargetZ = payload.leftTargetZ();
        state.rightTargetX = payload.rightTargetX();
        state.rightTargetY = payload.rightTargetY();
        state.rightTargetZ = payload.rightTargetZ();
        state.crushRadius = payload.crushRadius();
        state.phase3Side = payload.phase3Side();
        state.phase3TeleportTicks = payload.phase3TeleportTicks();
        state.mechanicHud = payload.mechanicHud() != null
                ? payload.mechanicHud()
                : AntiColossalAttackPayload.MechanicHudState.NONE;
        state.staleTicks = 0;

        List<ClientGrabSlot> previousGrabs = new ArrayList<>(state.grabs);
        state.grabs.clear();

        MinecraftClient mc = MinecraftClient.getInstance();
        UUID selfUuid = (mc != null && mc.player != null) ? mc.player.getUuid() : null;
        boolean localFoundHolding = false;

        List<AntiColossalAttackPayload.GrabEntry> incomingGrabs = payload.grabs() != null ? payload.grabs() : List.of();
        for (AntiColossalAttackPayload.GrabEntry incoming : incomingGrabs) {
            ClientGrabSlot matched = null;
            for (ClientGrabSlot prev : previousGrabs) {
                if (incoming.playerUuid() != null && incoming.playerUuid().equals(prev.playerUuid)) {
                    matched = prev;
                    break;
                }
                if (prev.leftHand == incoming.leftHand()
                        && Math.abs(prev.x - incoming.x()) < 1.5D
                        && Math.abs(prev.y - incoming.y()) < 1.5D
                        && Math.abs(prev.z - incoming.z()) < 1.5D) {
                    matched = prev;
                    break;
                }
            }

            ClientGrabSlot slot = new ClientGrabSlot();
            slot.playerUuid = incoming.playerUuid();
            slot.x = incoming.x();
            slot.y = incoming.y();
            slot.z = incoming.z();
            slot.elapsedTicks = incoming.elapsedTicks();
            slot.currentTaps = incoming.currentTaps();
            slot.requiredTaps = Math.max(1, incoming.requiredTaps());
            slot.outcome = incoming.outcome();
            slot.handYawRad = incoming.handYawRad();
            slot.leftHand = incoming.leftHand();

            if (matched != null) {
                slot.aftermathTicks = (incoming.outcome() != AntiColossalAttackPayload.GRAB_OUTCOME_HOLDING
                        && matched.outcome == incoming.outcome())
                        ? matched.aftermathTicks
                        : 0;
                slot.tapFlashTicks = incoming.currentTaps() > matched.currentTaps ? 4 : matched.tapFlashTicks;
            }
            state.grabs.add(slot);

            if (selfUuid != null
                    && incoming.outcome() == AntiColossalAttackPayload.GRAB_OUTCOME_HOLDING
                    && selfUuid.equals(incoming.playerUuid())) {
                localFoundHolding = true;
                localOptimisticTaps = Math.max(localOptimisticTaps, incoming.currentTaps());
            }
        }
        if (!localFoundHolding) {
            localOptimisticTaps = 0;
        }
    }

    public static void reset() {
        ACTIVE_STATES.clear();
        wasJumpKeyDown = false;
        localTapFlashTicks = 0;
        localOptimisticTaps = 0;
        lastTopMechanicHudBottomY = 0;
    }

    public static int getActiveTopHudBottomY() {
        return lastTopMechanicHudBottomY;
    }

    public static void tickClient(MinecraftClient client) {
        if (client == null || client.world == null || client.player == null) {
            reset();
            return;
        }
        if (client.isPaused()) {
            return;
        }

        if (localTapFlashTicks > 0) {
            localTapFlashTicks--;
        }

        Iterator<Map.Entry<Integer, ClientAttackState>> it = ACTIVE_STATES.entrySet().iterator();
        boolean locallyGrabbed = false;
        while (it.hasNext()) {
            ClientAttackState s = it.next().getValue();
            s.staleTicks++;
            if (s.elapsedTicks < s.totalTicks) {
                s.elapsedTicks++;
            }
            if (s.mechanicHud.hasAny()) {
                AntiColossalAttackPayload.MechanicHudState m = s.mechanicHud;
                s.mechanicHud = new AntiColossalAttackPayload.MechanicHudState(
                        Math.max(0, m.gazeTicksLeft() - 1),
                        m.gazeTotalTicks(),
                        m.tetherActive(),
                        Math.max(0, m.tetherTicksLeft() - 1),
                        m.tetherDistance(),
                        m.tetherMaxDist(),
                        m.virusActive(),
                        m.virusIsCarrier(),
                        Math.max(0, m.virusTicksLeft() - 1),
                        m.virusPadX(),
                        m.virusPadY(),
                        m.virusPadZ()
                );
            }
            for (ClientGrabSlot g : s.grabs) {
                if (g.tapFlashTicks > 0) {
                    g.tapFlashTicks--;
                }
                if (g.outcome == AntiColossalAttackPayload.GRAB_OUTCOME_HOLDING) {
                    if (g.elapsedTicks < AntiLonTerryEntity.HAND_GRAB_DURATION_TICKS) {
                        g.elapsedTicks++;
                    }
                    if (client.player.getUuid().equals(g.playerUuid)) {
                        locallyGrabbed = true;
                    }
                } else {
                    g.aftermathTicks++;
                }
            }
            if (s.staleTicks > 240) {
                it.remove();
            }
        }

        if (locallyGrabbed) {
            client.player.setVelocity(Vec3d.ZERO);
            client.player.fallDistance = 0.0F;
            if (client.options != null) {
                client.options.jumpKey.setPressed(false);
            }
            AntiGlitchHudOverlay.trigger(22, client.player.age * 17 + 19);
            pollSpaceTapEdge(client);
        } else {
            wasJumpKeyDown = isPhysicalSpaceOrJumpDown(client);
            if (!ACTIVE_STATES.isEmpty()) {
                localOptimisticTaps = 0;
            }
        }
    }

    @Nullable
    private static LocalGrabRef findLocalActiveGrab(MinecraftClient client) {
        if (client == null || client.player == null) {
            return null;
        }
        UUID selfUuid = client.player.getUuid();
        for (ClientAttackState s : ACTIVE_STATES.values()) {
            for (ClientGrabSlot g : s.grabs) {
                if (g.outcome == AntiColossalAttackPayload.GRAB_OUTCOME_HOLDING && selfUuid.equals(g.playerUuid)) {
                    return new LocalGrabRef(s.bossEntityId, AntiLonTerryEntity.HAND_GRAB_DURATION_TICKS, g);
                }
            }
        }
        return null;
    }

    private static boolean isPhysicalSpaceOrJumpDown(MinecraftClient client) {
        if (client == null || client.getWindow() == null || client.currentScreen != null) {
            return false;
        }
        long handle = client.getWindow().getHandle();
        if (InputUtil.isKeyPressed(handle, GLFW.GLFW_KEY_SPACE)) {
            return true;
        }
        if (client.options != null) {
            InputUtil.Key bound = KeyBindingHelper.getBoundKeyOf(client.options.jumpKey);
            if (bound != null && bound.getCategory() == InputUtil.Type.KEYSYM && bound.getCode() != GLFW.GLFW_KEY_SPACE) {
                return InputUtil.isKeyPressed(handle, bound.getCode());
            }
        }
        return false;
    }

    private static void pollSpaceTapEdge(MinecraftClient client) {
        LocalGrabRef activeGrab = findLocalActiveGrab(client);
        if (activeGrab == null) {
            wasJumpKeyDown = false;
            return;
        }
        boolean down = isPhysicalSpaceOrJumpDown(client);
        if (down && !wasJumpKeyDown) {
            localTapFlashTicks = 4;
            activeGrab.slot().tapFlashTicks = 4;
            localOptimisticTaps = Math.min(activeGrab.slot().requiredTaps,
                    Math.max(localOptimisticTaps, activeGrab.slot().currentTaps) + 1);
            ClientPlayNetworking.send(new AntiGrabTapPayload(activeGrab.bossEntityId()));
            client.getSoundManager().play(
                    PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK.value(), 1.35F, 0.35F)
            );
        }
        wasJumpKeyDown = down;
    }

    // Renderizado e interfaz

    public static void renderHud(DrawContext context, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.player == null || (client.options != null && client.options.hudHidden)) {
            return;
        }
        renderMechanicHudPanels(context, client, tickDelta);
        LocalGrabRef ref = findLocalActiveGrab(client);
        if (ref == null) {
            return;
        }

        // Sección auxiliar
        pollSpaceTapEdge(client);

        int w = context.getScaledWindowWidth();
        int h = context.getScaledWindowHeight();
        if (w < 100 || h < 80) {
            return;
        }

        ClientGrabSlot slot = ref.slot();
        float exactTicks = Math.min(ref.totalTicks(), slot.elapsedTicks + tickDelta);
        float timeFrac = MathHelper.clamp(exactTicks / (float) ref.totalTicks(), 0.0F, 1.0F);
        float remainingSeconds = Math.max(0.0F, (ref.totalTicks() - exactTicks) / 20.0F);

        int displayedTaps = Math.max(slot.currentTaps, localOptimisticTaps);
        float escapeFrac = MathHelper.clamp(displayedTaps / (float) slot.requiredTaps, 0.0F, 1.0F);

        renderGrabScreenGlitch(context, w, h, exactTicks, timeFrac, ref.bossEntityId());

        int boxW = Math.min(w - 24, 286);
        int boxH = 74;
        int boxX = (w - boxW) / 2;
        int boxY = Math.max(24, Math.round(h * 0.56F));

        int jitterX = ((Math.round(exactTicks * 2.0F) & 3) == 0 && timeFrac > 0.55F)
                ? (((int) (exactTicks * 7) % 3) - 1) * 2
                : 0;
        int px = boxX + jitterX;

        boolean panicBlink = (Math.round(exactTicks * 1.4F) & 1) == 0;
        int borderCol = timeFrac > 0.70F
                ? (panicBlink ? 0xFFFF2255 : 0xFF09FEF6)
                : (panicBlink ? 0xFF09FEF6 : 0xFFB026FF);

        // Fondo oscuro traslúcido + aberración de borde
        context.fill(px - 2, boxY, px + boxW + 2, boxY + boxH, 0xCC070312);
        context.fill(px, boxY, px + boxW, boxY + 2, borderCol);
        context.fill(px, boxY + boxH - 2, px + boxW, boxY + boxH, borderCol);
        context.fill(px, boxY, px + 2, boxY + boxH, 0xFF09FEF6);
        context.fill(px + boxW - 2, boxY, px + boxW, boxY + boxH, 0xFFB026FF);

        TextRenderer tr = client.textRenderer;
        String header = "¡ATRAPADO POR ANTI LON TERRY!";
        context.drawTextWithShadow(tr, header, px + (boxW - tr.getWidth(header)) / 2, boxY + 6, 0xFFFF4070);

        String sub = "¡TOCA [ESPACIO] MUY RÁPIDO PARA SAFARTE!";
        context.drawTextWithShadow(tr, sub, px + (boxW - tr.getWidth(sub)) / 2, boxY + 18, panicBlink ? 0xFFFFFFFF : 0xFF09FEF6);

        // Tecla visual [ ESPACIO ] animada
        int keyW = 104;
        int keyH = 16;
        int keyX = px + (boxW - keyW) / 2;
        int keyY = boxY + 31 + (localTapFlashTicks > 0 ? 1 : 0);
        int keyBg = localTapFlashTicks > 0 ? 0xFF09FEF6 : (panicBlink ? 0xFF2D1259 : 0xFF1A0B38);
        int keyTextCol = localTapFlashTicks > 0 ? 0xFF070312 : 0xFFFFFFFF;
        context.fill(keyX - 1, keyY - 1, keyX + keyW + 1, keyY + keyH + 1, localTapFlashTicks > 0 ? 0xFFFFFFFF : 0xFF09FEF6);
        context.fill(keyX, keyY, keyX + keyW, keyY + keyH, keyBg);
        String keyLabel = ">>> [ ESPACIO ] <<<";
        context.drawTextWithShadow(tr, keyLabel, keyX + (keyW - tr.getWidth(keyLabel)) / 2, keyY + 4, keyTextCol);

        // Barra de progreso de escape + cuenta regresiva de 8 segundos
        int barX = px + 14;
        int barY = boxY + 54;
        int barW = boxW - 74;
        int barH = 10;
        context.fill(barX - 1, barY - 1, barX + barW + 1, barY + barH + 1, 0xFF09FEF6);
        context.fill(barX, barY, barX + barW, barY + barH, 0xFF140929);
        int fillW = Math.round(barW * escapeFrac);
        if (fillW > 0) {
            context.fill(barX, barY, barX + fillW, barY + barH, 0xFF09FEF6);
            context.fill(barX, barY, barX + fillW, barY + 3, 0xFFFFFFFF);
        }

        String tapCounter = displayedTaps + "/" + slot.requiredTaps;
        context.drawTextWithShadow(tr, tapCounter, barX + (barW - tr.getWidth(tapCounter)) / 2, barY + 1, 0xFFFFFFFF);

        String timerStr = String.format(java.util.Locale.US, "%.1fs", remainingSeconds);
        int timerCol = remainingSeconds <= 2.5F ? (panicBlink ? 0xFFFF2244 : 0xFFFF99AA) : 0xFFFFFF55;
        context.drawTextWithShadow(tr, timerStr, barX + barW + 10, barY + 1, timerCol);
    }

    private static void renderMechanicHudPanels(DrawContext context, MinecraftClient client, float tickDelta) {
        lastTopMechanicHudBottomY = 0;
        if (ACTIVE_STATES.isEmpty() || client.player == null) {
            return;
        }
        AntiColossalAttackPayload.MechanicHudState activeHud = null;
        for (ClientAttackState s : ACTIVE_STATES.values()) {
            if (s.mechanicHud != null && s.mechanicHud.hasAny()) {
                activeHud = s.mechanicHud;
                break;
            }
        }
        if (activeHud == null) {
            return;
        }

        int w = context.getScaledWindowWidth();
        int h = context.getScaledWindowHeight();
        if (w < 120 || h < 80) {
            return;
        }
        TextRenderer tr = client.textRenderer;
        int panelW = Math.min(w - 24, 276);
        int px = (w - panelW) / 2;
        int y = 38;
        boolean blink = ((client.player.age / 4) & 1) == 0;

        // 1) Mirada Corrupta
        if (activeHud.gazeTicksLeft() > 0) {
            float sec = Math.max(0.0F, (activeHud.gazeTicksLeft() - tickDelta) / 20.0F);
            float frac = MathHelper.clamp(activeHud.gazeTicksLeft() / (float) Math.max(1, activeHud.gazeTotalTicks()), 0.0F, 1.0F);
            int boxH = 26;
            int border = blink ? 0xFFFF2277 : 0xFFB026FF;
            context.fill(px - 1, y - 1, px + panelW + 1, y + boxH + 1, border);
            context.fill(px, y, px + panelW, y + boxH, 0xCC12031C);
            String title = String.format(java.util.Locale.US, "¡MIRA HACIA OTRO LADO! · Mirada Corrupta (%.1fs)", sec);
            context.drawTextWithShadow(tr, title, px + (panelW - tr.getWidth(title)) / 2, y + 4, 0xFFFF77CC);
            int barX = px + 8;
            int barY = y + 16;
            int barW = panelW - 16;
            context.fill(barX, barY, barX + barW, barY + 5, 0xFF280B3B);
            context.fill(barX, barY, barX + Math.round(barW * frac), barY + 5, blink ? 0xFFFF2266 : 0xFFCC44FF);
            y += boxH + 5;
        }

        // 2) Enlace de Datos
        if (activeHud.tetherActive()) {
            float dist = activeHud.tetherDistance();
            float maxDist = Math.max(1.0F, activeHud.tetherMaxDist());
            float dangerFrac = MathHelper.clamp(dist / maxDist, 0.0F, 1.0F);
            boolean danger = dangerFrac >= 0.72F;
            if (danger) {
                int alpha = MathHelper.clamp(Math.round((blink ? 0.30F : 0.16F) * 255.0F), 24, 95);
                int edgeCol = (alpha << 24) | 0xFF1530;
                int borderThick = Math.max(6, Math.round(w * 0.018F));
                context.fill(0, 0, w, borderThick, edgeCol);
                context.fill(0, h - borderThick, w, h, edgeCol);
                context.fill(0, borderThick, borderThick, h - borderThick, edgeCol);
                context.fill(w - borderThick, borderThick, w, h - borderThick, edgeCol);
            }
            float sec = Math.max(0.0F, activeHud.tetherTicksLeft() / 20.0F);
            int boxH = 26;
            int border = danger ? (blink ? 0xFFFF2244 : 0xFFFF8833) : 0xFF09FEF6;
            context.fill(px - 1, y - 1, px + panelW + 1, y + boxH + 1, border);
            context.fill(px, y, px + panelW, y + boxH, 0xCC041422);
            String title = String.format(java.util.Locale.US, "Enlace de Datos · Dist: %.1fm / %.0fm (%.1fs)", dist, maxDist, sec);
            context.drawTextWithShadow(tr, title, px + (panelW - tr.getWidth(title)) / 2, y + 4, danger ? 0xFFFF6677 : 0xFF66FFFF);
            int barX = px + 8;
            int barY = y + 16;
            int barW = panelW - 16;
            context.fill(barX, barY, barX + barW, barY + 5, 0xFF0B2234);
            context.fill(barX, barY, barX + Math.round(barW * dangerFrac), barY + 5, danger ? 0xFFFF2244 : 0xFF09FEF6);
            y += boxH + 5;
        }

        // 3) Virus de Datos
        if (activeHud.virusActive()) {
            float sec = Math.max(0.0F, activeHud.virusTicksLeft() / 20.0F);
            int boxH = 26;
            boolean carrier = activeHud.virusIsCarrier();
            int border = carrier ? (blink ? 0xFFFFDD33 : 0xFFFF8800) : 0xFFCC44FF;
            context.fill(px - 1, y - 1, px + panelW + 1, y + boxH + 1, border);
            context.fill(px, y, px + panelW, y + boxH, 0xCC1E1202);
            String msg;
            if (carrier) {
                double dx = activeHud.virusPadX() - client.player.getX();
                double dz = activeHud.virusPadZ() - client.player.getZ();
                int dist = Math.max(0, (int) Math.round(Math.hypot(dx, dz)));
                double targetYaw = Math.toDegrees(Math.atan2(-dx, dz));
                float relDeg = MathHelper.wrapDegrees((float) (targetYaw - client.player.getYaw()));
                String[] arrows = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
                String arrow = arrows[Math.floorMod(Math.round(relDeg / 45.0F), 8)];
                msg = String.format(java.util.Locale.US, "VIRUS DE DATOS · Puerto Dorado %s %dm (%.1fs)", arrow, dist, sec);
            } else {
                msg = String.format(java.util.Locale.US, "¡ALÉJATE DEL PORTADOR DEL VIRUS! (%.1fs)", sec);
            }
            context.drawTextWithShadow(tr, msg, px + (panelW - tr.getWidth(msg)) / 2, y + 9, carrier ? 0xFFFFE066 : 0xFFFF77FF);
            y += boxH + 5;
        }
        if (y > 38) {
            lastTopMechanicHudBottomY = y;
        }
    }

    private static void renderGrabScreenGlitch(DrawContext context, int w, int h, float exactTicks, float timeFrac, int seed) {
        int step = Math.round(exactTicks * 1.25F);
        HUD_RNG.setSeed(seed * 918273645L + step * 1442695040888963407L);

        // Viñeta pulsante de peligro morado/rojo/cian
        int edgeAlpha = MathHelper.clamp(Math.round((0.18F + timeFrac * 0.24F) * 255.0F), 28, 125);
        int edgeCol = (edgeAlpha << 24) | (timeFrac > 0.65F ? 0xC80838 : 0x6200B8);
        int border = Math.max(12, Math.round(w * 0.045F));
        context.fill(0, 0, w, border, edgeCol);
        context.fill(0, h - border, w, h, edgeCol);
        context.fill(0, border, border, h - border, edgeCol);
        context.fill(w - border, border, w, h - border, edgeCol);

        // Scanlines y desgarros horizontales por toda la pantalla
        int sliceCount = 14 + Math.round(timeFrac * 18.0F);
        int[] palette = {0x09FEF6, 0xA820FF, 0xFF1F66, 0x05020A, 0xFFFFFF};
        for (int i = 0; i < sliceCount; i++) {
            int sw = 24 + HUD_RNG.nextInt(Math.max(20, w / 2));
            int sh = 2 + HUD_RNG.nextInt(5);
            int sx = HUD_RNG.nextInt(Math.max(8, w - sw));
            int sy = HUD_RNG.nextInt(Math.max(8, h - sh));
            int alpha = 75 + HUD_RNG.nextInt(105);
            int rgb = palette[HUD_RNG.nextInt(palette.length)];
            context.fill(sx, sy, sx + sw, sy + sh, (alpha << 24) | rgb);

            // Doble eco cromático desplazado
            int ghostX = MathHelper.clamp(sx + (HUD_RNG.nextBoolean() ? 6 : -6), 0, w - sw);
            context.fill(ghostX, sy + 1, ghostX + sw, sy + 1 + Math.max(1, sh - 1), (0x44 << 24) | 0x09FEF6);
        }
    }

    public static void renderWorld(WorldRenderContext context) {
        if (context.world() == null) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        AntiLonTerryEntity fallbackBoss = (mc != null && mc.player != null)
                ? ActiveBossTracker.findFirstClient(
                        context.world(),
                        AntiLonTerryEntity.class,
                        mc.player,
                        240.0D,
                        AntiLonTerryEntity::isAlive
                )
                : null;
        boolean hasFallbackPresence = fallbackBoss != null
                && fallbackBoss.getPhase() >= 3
                && fallbackBoss.getPhase3Side() >= 0
                && !fallbackBoss.isRenderingCenterPhase3Ascension()
                && !fallbackBoss.isVanished()
                && !fallbackBoss.isDungeonSuspended()
                && fallbackBoss.deathTime == 0;
        if (ACTIVE_STATES.isEmpty() && !hasFallbackPresence) {
            return;
        }
        VertexConsumerProvider consumers = context.consumers();
        if (consumers == null) {
            return;
        }

        MatrixStack matrices = context.matrixStack();
        if (matrices == null) {
            matrices = new MatrixStack();
        }
        Vec3d cam = context.camera().getPos();
        float tickDelta = context.tickCounter().getTickDelta(false);
        Set<Integer> renderedPresenceIds = new HashSet<>();

        for (ClientAttackState state : ACTIVE_STATES.values()) {
            AntiLonTerryEntity boss = context.world().getEntityById(state.bossEntityId) instanceof AntiLonTerryEntity e ? e : null;
            if (boss != null && (!boss.isAlive() || boss.deathTime > 0)) {
                continue;
            }
            int liveSide = (boss != null && boss.getPhase3Side() >= 0) ? boss.getPhase3Side() : state.phase3Side;
            int liveTpTicks = (boss != null && boss.getPhase3TeleportTicks() > 0) ? boss.getPhase3TeleportTicks() : state.phase3TeleportTicks;
            boolean hurting = boss != null && boss.hurtTime > 0;
            float animClock = (boss != null ? boss.age : context.world().getTime()) + tickDelta;

            if (liveSide >= 0 && (boss == null || (!boss.isRenderingCenterPhase3Ascension() && !boss.isVanished() && !boss.isDungeonSuspended()))) {
                renderPhase3ColossalPresence(matrices, consumers, context.camera().getRotation(), cam, state, liveSide, liveTpTicks, animClock, hurting, tickDelta);
                renderedPresenceIds.add(state.bossEntityId);
            }
            if (state.mode == AntiColossalAttackPayload.MODE_COLOSSAL_CRUSH) {
                if (liveSide >= 0) {
                    renderPhase3CrushHandsAndTelegraphs(matrices, consumers, cam, state, liveSide, tickDelta);
                } else {
                    renderColossalCrushWorld(matrices, consumers, cam, state, tickDelta);
                }
            } else if (state.mode == AntiColossalAttackPayload.MODE_LASER_SWEEP) {
                renderChromaticLaserSweepWorld(matrices, consumers, cam, boss, state, liveSide, animClock, tickDelta);
            }
            if (!state.grabs.isEmpty()) {
                renderGiantHandGrabWorld(matrices, consumers, cam, state, liveSide >= 0, animClock, tickDelta);
            }
        }

        if (hasFallbackPresence && !renderedPresenceIds.contains(fallbackBoss.getId())) {
            int side = fallbackBoss.getPhase3Side();
            ClientAttackState fallbackState = buildFallbackPhase3State(fallbackBoss, side);
            float animClock = fallbackBoss.age + tickDelta;
            renderPhase3ColossalPresence(
                    matrices,
                    consumers,
                    context.camera().getRotation(),
                    cam,
                    fallbackState,
                    side,
                    fallbackBoss.getPhase3TeleportTicks(),
                    animClock,
                    fallbackBoss.hurtTime > 0,
                    tickDelta
            );
        }
    }

    private static ClientAttackState buildFallbackPhase3State(AntiLonTerryEntity boss, int side) {
        ClientAttackState state = new ClientAttackState(boss.getId());
        state.mode = AntiColossalAttackPayload.MODE_PHASE3_PRESENCE;
        state.arenaHalfSpan = 28.0D;
        state.phase3Side = side;
        state.phase3TeleportTicks = boss.getPhase3TeleportTicks();

        BlockPos anchor = boss.getCinematicAnchorPos();
        if (anchor != null && !anchor.equals(BlockPos.ORIGIN)) {
            state.arenaCenterX = anchor.getX() + 0.5D;
            state.arenaBaseY = anchor.getY();
            state.arenaCenterZ = anchor.getZ() + 0.5D;
        } else {
            double dist = state.arenaHalfSpan + 13.5D;
            double bx = boss.getX();
            double by = boss.getY();
            double bz = boss.getZ();
            switch (side) {
                case AntiLonTerryEntity.SIDE_SOUTH -> bz -= dist;
                case AntiLonTerryEntity.SIDE_WEST -> bx += dist;
                case AntiLonTerryEntity.SIDE_EAST -> bx -= dist;
                default -> bz += dist;
            }
            state.arenaCenterX = bx;
            state.arenaBaseY = by;
            state.arenaCenterZ = bz;
        }
        return state;
    }

    private static void renderPhase3ColossalPresence(
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            org.joml.Quaternionf cameraRot,
            Vec3d cam,
            ClientAttackState state,
            int side,
            int tpTicks,
            float animClock,
            boolean hurting,
            float tickDelta
    ) {
        double dist = state.arenaHalfSpan + 13.5D;
        double cx = state.arenaCenterX;
        double cz = state.arenaCenterZ;
        double baseY = state.arenaBaseY;
        float yawDeg;
        double inwardX = 0.0D;
        double inwardZ = 1.0D;
        double rightX = 1.0D;
        double rightZ = 0.0D;
        switch (side) {
            case AntiLonTerryEntity.SIDE_SOUTH -> {
                cz += dist;
                yawDeg = 180.0F;
                inwardX = 0.0D;
                inwardZ = -1.0D;
                rightX = -1.0D;
                rightZ = 0.0D;
            }
            case AntiLonTerryEntity.SIDE_WEST -> {
                cx -= dist;
                yawDeg = 90.0F;
                inwardX = 1.0D;
                inwardZ = 0.0D;
                rightX = 0.0D;
                rightZ = -1.0D;
            }
            case AntiLonTerryEntity.SIDE_EAST -> {
                cx += dist;
                yawDeg = -90.0F;
                inwardX = -1.0D;
                inwardZ = 0.0D;
                rightX = 0.0D;
                rightZ = 1.0D;
            }
            default -> {
                cz -= dist;
                yawDeg = 0.0F;
            }
        }

        // Animación de teletransporte glitch entre lados de la explanada
        float scaleXZ = 1.0F;
        float scaleY = 1.0F;
        float jitterX = 0.0F;
        float alphaScale = 1.0F;
        if (tpTicks > 0) {
            float tpNorm = MathHelper.clamp((tpTicks + tickDelta) / (float) AntiLonTerryEntity.PHASE3_TELEPORT_DURATION, 0.0F, 1.0F);
            float glitchPeak = MathHelper.sin(tpNorm * (float) Math.PI);
            scaleXZ = 1.0F + glitchPeak * 0.45F;
            scaleY = Math.max(0.55F, 1.0F - glitchPeak * 0.30F);
            jitterX = MathHelper.sin(tpNorm * 38.0F) * (1.2F + glitchPeak * 2.8F);
            alphaScale = Math.max(0.18F, 1.0F - glitchPeak * 0.72F);
        }

        double bob = Math.sin(animClock * 0.09D) * 0.75D;
        double posY = baseY + bob;

        int tintR = hurting ? 255 : 255;
        int tintG = hurting ? 140 : 255;
        int tintB = hurting ? 165 : 255;
        int baseA = MathHelper.clamp(Math.round(255.0F * alphaScale), 40, 255);

        boolean baseResting = (state.mode != AntiColossalAttackPayload.MODE_COLOSSAL_CRUSH
                && state.mode != AntiColossalAttackPayload.MODE_LASER_SWEEP);
        boolean hasRightGrab = false;
        boolean hasLeftGrab = false;
        for (ClientGrabSlot g : state.grabs) {
            if (g.leftHand) {
                hasLeftGrab = true;
            } else {
                hasRightGrab = true;
            }
        }
        boolean renderRightRestingArm = baseResting && !hasRightGrab;
        boolean renderLeftRestingArm = baseResting && !hasLeftGrab;

        // Sección auxiliar
        Identifier[] passTex = {PHASE3_CLEAN_TEXTURE, PHASE3_GLOW_TEXTURE, GLITCH_OVERLAY_TEXTURE};
        boolean[] passEmissive = {false, true, true};
        for (int p = 0; p < passTex.length; p++) {
            int pr = (p == 2) ? 9 : tintR;
            int pg = (p == 2) ? 254 : tintG;
            int pb = (p == 2) ? 246 : tintB;
            int pa = (p == 2) ? Math.round((130 + 90 * Math.abs(MathHelper.sin(animClock * 0.16F))) * alphaScale) : baseA;
            if (p == 0 && baseA < 250) {
                pa = baseA;
            }
            RenderLayer layer = passEmissive[p]
                    ? RenderLayer.getEntityTranslucentEmissive(passTex[p])
                    : (pa < 250 ? RenderLayer.getEntityTranslucent(passTex[p]) : RenderLayer.getEntityCutoutNoCull(passTex[p]));
            VertexConsumer vc = consumers.getBuffer(layer);

            drawPhase3BodyHeadAndSideHands(
                    matrices, vc, cam, cx, posY, cz, yawDeg,
                    jitterX, scaleXZ, scaleY, animClock, renderRightRestingArm, renderLeftRestingArm,
                    pr, pg, pb, pa
            );

            // Eco cromático cian/dorado en teletransporte o pulso periódico de Fase 3
            if (p == 1 && (tpTicks > 0 || ((int) animClock) % 14 < 2)) {
                drawPhase3BodyHeadAndSideHands(
                        matrices, vc, cam, cx, posY, cz, yawDeg,
                        jitterX - 1.35F, scaleXZ, scaleY, animClock, false, false,
                        9, 254, 246, Math.round(135 * alphaScale)
                );
                drawPhase3BodyHeadAndSideHands(
                        matrices, vc, cam, cx, posY, cz, yawDeg,
                        jitterX + 1.35F, scaleXZ, scaleY, animClock, false, false,
                        255, 200, 69, Math.round(115 * alphaScale)
                );
            }

            if (consumers instanceof VertexConsumerProvider.Immediate imm) {
                imm.draw(layer);
            }
        }

        // Fragmentos digitales orbitando cabeza y hombros en Fase 3
        renderPhase3OrbitingShards(matrices, consumers, cam, cx, posY, cz, yawDeg, animClock, alphaScale);

        // Título "#1 Reynosa Tamaulipas" adelantado sobre el plano frontal de la cabeza colosal
        double inwardOffset = 11.6D * scaleXZ;
        double badgeX = cx + inwardX * inwardOffset + rightX * jitterX;
        double badgeZ = cz + inwardZ * inwardOffset + rightZ * jitterX;
        double badgeBob = Math.sin(animClock * 0.085D) * 0.45D;
        double badgeY = posY + 40.6D * scaleY + badgeBob;
        float halfW = 14.0F * scaleXZ;
        float halfH = 3.5F * scaleY;

        RenderLayer badgeMainLayer = RenderLayer.getEntityTranslucent(REYNOSA_BADGE_TEXTURE);
        VertexConsumer badgeVc = consumers.getBuffer(badgeMainLayer);
        matrices.push();
        matrices.translate(badgeX - cam.x, badgeY - cam.y, badgeZ - cam.z);
        matrices.multiply(cameraRot);
        matrices.scale(1.0F, -1.0F, 1.0F);
        drawColossalBadgeQuad(badgeVc, matrices.peek(), halfW, halfH, 0.0F, baseA);
        matrices.pop();
        if (consumers instanceof VertexConsumerProvider.Immediate imm) {
            imm.draw(badgeMainLayer);
        }

        int glowAlpha = Math.round((55.0F + 35.0F * Math.abs(MathHelper.sin(animClock * 0.12F))) * alphaScale);
        RenderLayer badgeGlowLayer = RenderLayer.getEntityTranslucentEmissive(REYNOSA_BADGE_TEXTURE, false);
        VertexConsumer glowVc = consumers.getBuffer(badgeGlowLayer);
        matrices.push();
        matrices.translate(badgeX - cam.x, badgeY - cam.y, badgeZ - cam.z);
        matrices.multiply(cameraRot);
        matrices.scale(1.0F, -1.0F, 1.0F);
        drawColossalBadgeQuad(glowVc, matrices.peek(), halfW, halfH, 0.02F, glowAlpha);
        matrices.pop();
        if (consumers instanceof VertexConsumerProvider.Immediate imm) {
            imm.draw(badgeGlowLayer);
        }
    }

    private static void drawColossalBadgeQuad(
            VertexConsumer vc,
            MatrixStack.Entry entry,
            float halfW,
            float halfH,
            float z,
            int alpha
    ) {
        Matrix4f bMat = entry.getPositionMatrix();
        vc.vertex(bMat, -halfW, -halfH, z).color(255, 255, 255, alpha).texture(0.0F, 0.0F)
                .overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, 0.0F, 1.0F, 0.0F);
        vc.vertex(bMat, -halfW, halfH, z).color(255, 255, 255, alpha).texture(0.0F, 1.0F)
                .overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, 0.0F, 1.0F, 0.0F);
        vc.vertex(bMat, halfW, halfH, z).color(255, 255, 255, alpha).texture(1.0F, 1.0F)
                .overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, 0.0F, 1.0F, 0.0F);
        vc.vertex(bMat, halfW, -halfH, z).color(255, 255, 255, alpha).texture(1.0F, 0.0F)
                .overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, 0.0F, 1.0F, 0.0F);
    }

    private static void drawPhase3BodyHeadAndSideHands(
            MatrixStack matrices,
            VertexConsumer vc,
            Vec3d cam,
            double cx, double baseY, double cz,
            float yawDeg,
            float jitterX,
            float scaleXZ,
            float scaleY,
            float animClock,
            boolean renderRightRestingArm,
            boolean renderLeftRestingArm,
            int r, int g, int b, int a
    ) {
        matrices.push();
        matrices.translate(cx - cam.x, baseY - cam.y, cz - cam.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yawDeg));
        matrices.translate(jitterX, 0.0F, 0.0F);
        matrices.scale(scaleXZ, scaleY, scaleXZ);

        // Torso del coloso
        drawTexturedTorsoCube(vc, matrices.peek(), -9.0F, -8.0F, -4.5F, 18.0F, 24.0F, 9.0F, false, r, g, b, a);
        drawTexturedTorsoCube(vc, matrices.peek(), -9.6F, -8.6F, -5.1F, 19.2F, 25.2F, 10.2F, true, r, g, b, a);

        matrices.push();
        matrices.translate(0.0F, 26.0F, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(MathHelper.sin(animClock * 0.045F) * 6.0F));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(4.0F + MathHelper.sin(animClock * 0.08F) * 2.0F));
        drawTexturedHeadCube(vc, matrices.peek(), -10.0F, -10.0F, -10.0F, 20.0F, 20.0F, 20.0F, false, r, g, b, a);
        drawTexturedHeadCube(vc, matrices.peek(), -10.8F, -10.8F, -10.8F, 21.6F, 21.6F, 21.6F, true, r, g, b, a);
        matrices.pop();

        // Sección auxiliar
        if (renderRightRestingArm || renderLeftRestingArm) {
            for (int sideSign = -1; sideSign <= 1; sideSign += 2) {
                boolean isLeftArm = (sideSign > 0);
                if (isLeftArm && !renderLeftRestingArm) {
                    continue;
                }
                if (!isLeftArm && !renderRightRestingArm) {
                    continue;
                }
                float bobY = MathHelper.sin(animClock * 0.14F + (isLeftArm ? 1.5F : 0.0F)) * 1.15F;
                float swingX = -24.0F + MathHelper.sin(animClock * 0.10F + (isLeftArm ? 2.1F : 0.0F)) * 4.0F;
                float splayZ = sideSign * (7.5F + MathHelper.cos(animClock * 0.11F + sideSign) * 1.8F);
                matrices.push();
                matrices.translate(sideSign * 16.3F, 20.5F + bobY, 0.6F);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(splayZ));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(swingX));
                // Renderizado e interfaz
                drawTexturedArmCube(vc, matrices.peek(), -4.5F, -21.0F, -4.5F, 9.0F, 24.0F, 9.0F, isLeftArm, false, r, g, b, a);
                drawTexturedArmCube(vc, matrices.peek(), -4.9F, -21.5F, -4.9F, 9.8F, 25.0F, 9.8F, isLeftArm, true, r, g, b, a);
                matrices.pop();
            }
        }
        matrices.pop();
    }

    private static void renderPhase3OrbitingShards(
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            Vec3d cam,
            double cx, double baseY, double cz,
            float yawDeg,
            float animClock,
            float alphaScale
    ) {
        RenderLayer layer = RenderLayer.getEntityTranslucentEmissive(WHITE_TEXTURE, false);
        VertexConsumer vc = consumers.getBuffer(layer);
        matrices.push();
        matrices.translate(cx - cam.x, baseY + 21.0D - cam.y, cz - cam.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yawDeg));
        for (int i = 0; i < 8; i++) {
            float angle = animClock * 0.06F + i * (MathHelper.TAU / 8.0F);
            float rad = 14.5F + (i % 2) * 3.5F;
            float sx = MathHelper.cos(angle) * rad;
            float sz = MathHelper.sin(angle) * (rad * 0.55F);
            float sy = MathHelper.sin(animClock * 0.11F + i * 0.9F) * 4.5F + (i - 3.5F) * 1.4F;
            int sr = (i % 3 == 0) ? 255 : ((i % 3 == 1) ? 9 : 196);
            int sg = (i % 3 == 0) ? 200 : ((i % 3 == 1) ? 254 : 58);
            int sb = (i % 3 == 0) ? 69 : ((i % 3 == 1) ? 246 : 255);
            int sa = Math.round(210.0F * alphaScale);
            drawSingleColorUvBox(vc, matrices.peek(), sx - 0.7F, sy - 0.7F, sz - 0.7F, 1.4F, 1.4F, 1.4F, 0, 0, 1, 1, sr, sg, sb, sa);
        }
        matrices.pop();
        if (consumers instanceof VertexConsumerProvider.Immediate imm) {
            imm.draw(layer);
        }
    }

    private static void renderPhase3CrushHandsAndTelegraphs(
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            Vec3d cam,
            ClientAttackState state,
            int side,
            float tickDelta
    ) {
        float t = Math.min(state.totalTicks, state.elapsedTicks + tickDelta);
        renderCrushFloorTelegraphs(matrices, consumers, cam, state, t);

        float emerge = MathHelper.clamp(t / 13.0F, 0.0F, 1.0F);
        float emergeSmooth = emerge * emerge * (3.0F - 2.0F * emerge);
        float fadeOut = t <= 58.0F ? 1.0F : MathHelper.clamp(1.0F - ((t - 58.0F) / 17.0F), 0.0F, 1.0F);

        RenderLayer cleanLayer = RenderLayer.getEntityCutoutNoCull(PHASE3_CLEAN_TEXTURE);
        VertexConsumer vcClean = consumers.getBuffer(cleanLayer);
        drawSideCrushHand(matrices, vcClean, cam, state, t, true, emergeSmooth, fadeOut, 255, 255, 255, 255);
        drawSideCrushHand(matrices, vcClean, cam, state, t, false, emergeSmooth, fadeOut, 255, 255, 255, 255);
        if (consumers instanceof VertexConsumerProvider.Immediate imm) {
            imm.draw(cleanLayer);
        }

        RenderLayer glowLayer = RenderLayer.getEntityTranslucentEmissive(PHASE3_GLOW_TEXTURE);
        VertexConsumer vcGlow = consumers.getBuffer(glowLayer);
        drawSideCrushHand(matrices, vcGlow, cam, state, t, true, emergeSmooth, fadeOut, 255, 255, 255, 255);
        drawSideCrushHand(matrices, vcGlow, cam, state, t, false, emergeSmooth, fadeOut, 255, 255, 255, 255);
        if (consumers instanceof VertexConsumerProvider.Immediate imm) {
            imm.draw(glowLayer);
        }
    }

    private static void renderColossalCrushWorld(
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            Vec3d cam,
            ClientAttackState state,
            float tickDelta
    ) {
        float t = Math.min(state.totalTicks, state.elapsedTicks + tickDelta);

        // Zonas de peligro en el suelo de la explanada + onda de choque al impacto
        renderCrushFloorTelegraphs(matrices, consumers, cam, state, t);

        // Sección auxiliar
        float emerge = MathHelper.clamp(t / 13.0F, 0.0F, 1.0F);
        float emergeSmooth = emerge * emerge * (3.0F - 2.0F * emerge);
        float fadeOut = t <= 58.0F ? 1.0F : MathHelper.clamp(1.0F - ((t - 58.0F) / 17.0F), 0.0F, 1.0F);

        double headYOffset = (1.0F - emergeSmooth) * -28.0D + Math.sin(t * 0.14D) * 0.8D - (1.0F - fadeOut) * 24.0D;
        double headX = state.arenaCenterX;
        double headY = (state.arenaBaseY - 4.0D) + headYOffset;
        double headZ = state.arenaCenterZ - state.arenaHalfSpan - 17.5D;

        float glitchJitterX = ((Math.round(t) % 7) == 0) ? ((Math.sin(t * 9.0F) > 0) ? 0.65F : -0.65F) : 0.0F;
        float yawOsc = (float) Math.sin(t * 0.055D) * 7.5F;

        // Pass Base (CLEAN_TEXTURE) + Pass Emisivo (GLOW_TEXTURE)
        renderTexturedColossalEntityGeometry(matrices, consumers, cam, state, t,
                headX + glitchJitterX, headY, headZ, yawOsc, emergeSmooth, fadeOut, CLEAN_TEXTURE, false, 255, 255, 255, 255);
        renderTexturedColossalEntityGeometry(matrices, consumers, cam, state, t,
                headX + glitchJitterX, headY, headZ, yawOsc, emergeSmooth, fadeOut, GLOW_TEXTURE, true, 255, 255, 255, 255);

        // Eco cromático sutil durante los momentos pico de glitch
        if (((int) t) % 9 < 2) {
            renderTexturedColossalEntityGeometry(matrices, consumers, cam, state, t,
                    headX - 1.1D, headY, headZ + 0.25D, yawOsc, emergeSmooth, fadeOut, CLEAN_TEXTURE, true, 9, 254, 246, 120);
        }
    }

    private static void renderTexturedColossalEntityGeometry(
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            Vec3d cam,
            ClientAttackState state,
            float t,
            double headX,
            double headY,
            double headZ,
            float yawOsc,
            float emergeSmooth,
            float fadeOut,
            Identifier texture,
            boolean emissive,
            int r, int g, int b, int a
    ) {
        RenderLayer layer = emissive
                ? RenderLayer.getEntityTranslucentEmissive(texture)
                : RenderLayer.getEntityCutoutNoCull(texture);
        VertexConsumer vc = consumers.getBuffer(layer);

        // Cabeza y manos colosales
        matrices.push();
        matrices.translate(headX - cam.x, headY + 23.0D - cam.y, headZ - cam.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yawOsc));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(5.0F + (float) Math.sin(t * 0.09D) * 2.5F));

        // Base head cube (46 x 46 x 30, front face looking +Z onto esplanade)
        drawTexturedHeadCube(vc, matrices.peek(), -23.0F, -23.0F, -15.0F, 46.0F, 46.0F, 30.0F, false, r, g, b, a);
        // Outer hat cube (48.8 x 48.8 x 32.8)
        drawTexturedHeadCube(vc, matrices.peek(), -24.4F, -24.4F, -16.4F, 48.8F, 48.8F, 32.8F, true, r, g, b, a);
        matrices.pop();

        drawSideCrushHand(matrices, vc, cam, state, t, true, emergeSmooth, fadeOut, r, g, b, a);
        drawSideCrushHand(matrices, vc, cam, state, t, false, emergeSmooth, fadeOut, r, g, b, a);

        if (consumers instanceof VertexConsumerProvider.Immediate imm) {
            imm.draw(layer);
        }
    }

    private static void drawSideCrushHand(
            MatrixStack matrices,
            VertexConsumer vc,
            Vec3d cam,
            ClientAttackState state,
            float t,
            boolean isLeftWest,
            float emergeSmooth,
            float fadeOut,
            int r, int g, int b, int a
    ) {
        double targetX = isLeftWest ? state.leftTargetX : state.rightTargetX;
        double targetY = isLeftWest ? state.leftTargetY : state.rightTargetY;
        double targetZ = isLeftWest ? state.leftTargetZ : state.rightTargetZ;

        double edgeX = isLeftWest
                ? (state.arenaCenterX - state.arenaHalfSpan - 19.0D)
                : (state.arenaCenterX + state.arenaHalfSpan + 19.0D);

        float hoverY = 16.5F + (float) Math.sin(t * 0.20F + (isLeftWest ? 0.0F : 1.7F)) * 1.1F;
        float handHeight;
        float outwardLeanDeg;

        if (t < 37.0F) {
            handHeight = hoverY;
            outwardLeanDeg = 18.0F;
        } else if (t < 43.0F) {
            float wind = MathHelper.clamp((t - 37.0F) / 6.0F, 0.0F, 1.0F);
            float smoothWind = wind * wind * (3.0F - 2.0F * wind);
            handHeight = MathHelper.lerp(smoothWind, hoverY, hoverY + 3.8F);
            outwardLeanDeg = MathHelper.lerp(smoothWind, 18.0F, 24.0F);
        } else if (t < 48.0F) {
            float drop = MathHelper.clamp((t - 43.0F) / 5.0F, 0.0F, 1.0F);
            float accel = drop * drop * drop;
            handHeight = MathHelper.lerp(accel, hoverY + 3.8F, 0.08F);
            outwardLeanDeg = MathHelper.lerp(accel, 24.0F, 0.0F);
        } else {
            float liftBack = t <= 58.0F ? 0.0F : MathHelper.clamp((t - 58.0F) / 17.0F, 0.0F, 1.0F);
            handHeight = 0.08F + liftBack * 9.0F;
            outwardLeanDeg = liftBack * 16.0F;
        }

        double currentX = MathHelper.lerp(emergeSmooth * fadeOut, edgeX, targetX);
        double currentY = targetY + handHeight + (1.0F - emergeSmooth) * 8.0D;
        double currentZ = targetZ;

        float sideSign = isLeftWest ? -1.0F : 1.0F;
        boolean isLeftArm = !isLeftWest;

        matrices.push();
        matrices.translate(currentX - cam.x, currentY - cam.y, currentZ - cam.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(sideSign * -6.0F * (outwardLeanDeg / 18.0F)));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-sideSign * outwardLeanDeg));

        // Sección auxiliar
        drawTexturedArmCube(vc, matrices.peek(), -5.3F, 0.0F, -5.3F, 10.6F, 31.8F, 10.6F, isLeftArm, false, r, g, b, a);
        drawTexturedArmCube(vc, matrices.peek(), -5.7F, -0.03F, -5.7F, 11.4F, 32.6F, 11.4F, isLeftArm, true, r, g, b, a);

        matrices.pop();
    }

    private static void renderCrushFloorTelegraphs(
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            Vec3d cam,
            ClientAttackState state,
            float t
    ) {
        if (t > 62.0F) {
            return;
        }
        RenderLayer layer = RenderLayer.getEntityTranslucentEmissive(WHITE_TEXTURE, false);
        VertexConsumer vc = consumers.getBuffer(layer);

        float chargeFrac = MathHelper.clamp(t / 48.0F, 0.0F, 1.0F);
        float pulse = 0.72F + 0.28F * MathHelper.sin(t * 0.75F);
        float radius = state.crushRadius;

        double[][] spots = {
                {state.leftTargetX, state.leftTargetY, state.leftTargetZ},
                {state.rightTargetX, state.rightTargetY, state.rightTargetZ}
        };

        matrices.push();
        matrices.translate(-cam.x, -cam.y, -cam.z);
        MatrixStack.Entry entry = matrices.peek();
        Matrix4f mat = entry.getPositionMatrix();

        for (double[] spot : spots) {
            float cx = (float) spot[0];
            float y = (float) spot[1] + 0.06F;
            float cz = (float) spot[2];

            if (t < 49.5F) {
                // Área exterior de advertencia
                int baseAlpha = Math.round((55 + chargeFrac * 60) * pulse);
                emitHorizontalQuad(vc, mat, entry, cx - radius, cz - radius, cx + radius, cz - radius + 0.0F + radius * 2.0F, y,
                        180, 35, 255, baseAlpha);

                // Núcleo interior de impacto
                float inner = radius * Math.max(0.15F, chargeFrac);
                int rCol = Math.round(MathHelper.lerp(chargeFrac, 9.0F, 255.0F));
                int gCol = Math.round(MathHelper.lerp(chargeFrac, 254.0F, 28.0F));
                int bCol = Math.round(MathHelper.lerp(chargeFrac, 246.0F, 95.0F));
                emitHorizontalQuad(vc, mat, entry, cx - inner, cz - inner, cx + inner, cz + inner, y + 0.02F,
                        rCol, gCol, bCol, 130);

                // Borde brillante nítido del área exacta de impacto
                float rim = 0.35F;
                emitHorizontalQuad(vc, mat, entry, cx - radius, cz - radius, cx + radius, cz - radius + rim, y + 0.04F, 9, 254, 246, 225);
                emitHorizontalQuad(vc, mat, entry, cx - radius, cz + radius - rim, cx + radius, cz + radius, y + 0.04F, 9, 254, 246, 225);
                emitHorizontalQuad(vc, mat, entry, cx - radius, cz - radius, cx - radius + rim, cz + radius, y + 0.04F, 9, 254, 246, 225);
                emitHorizontalQuad(vc, mat, entry, cx + radius - rim, cz - radius, cx + radius, cz + radius, y + 0.04F, 9, 254, 246, 225);
            } else {
                // Onda expansiva tras el impacto (t >= 48)
                float after = MathHelper.clamp((t - 48.0F) / 14.0F, 0.0F, 1.0F);
                float waveHalf = radius + after * 6.5F;
                int waveAlpha = Math.round((1.0F - after) * 200.0F);
                if (waveAlpha > 4) {
                    emitHorizontalQuad(vc, mat, entry, cx - waveHalf, cz - waveHalf, cx + waveHalf, cz - waveHalf + 0.65F, y + 0.08F,
                            9, 254, 246, waveAlpha);
                    emitHorizontalQuad(vc, mat, entry, cx - waveHalf, cz + waveHalf - 0.65F, cx + waveHalf, cz + waveHalf, y + 0.08F,
                            210, 45, 255, waveAlpha);
                    emitHorizontalQuad(vc, mat, entry, cx - waveHalf, cz - waveHalf, cx - waveHalf + 0.65F, cz + waveHalf, y + 0.08F,
                            9, 254, 246, waveAlpha);
                    emitHorizontalQuad(vc, mat, entry, cx + waveHalf - 0.65F, cz - waveHalf, cx + waveHalf, cz + waveHalf, y + 0.08F,
                            210, 45, 255, waveAlpha);
                }
            }
        }

        matrices.pop();
        if (consumers instanceof VertexConsumerProvider.Immediate imm) {
            imm.draw(layer);
        }
    }

    private static void renderGiantHandGrabWorld(
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            Vec3d cam,
            ClientAttackState state,
            boolean phase3Look,
            float animClock,
            float tickDelta
    ) {
        for (ClientGrabSlot slot : state.grabs) {
            renderSingleGrabHand(matrices, consumers, cam, slot, phase3Look, animClock, tickDelta);
        }
    }

    private static int scaleColor(int channel, int tint) {
        return MathHelper.clamp((channel * tint) / 255, 0, 255);
    }

    private static void renderSingleGrabHand(
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            Vec3d cam,
            ClientGrabSlot slot,
            boolean phase3Look,
            float animClock,
            float tickDelta
    ) {
        float exactTicks = Math.min(AntiLonTerryEntity.HAND_GRAB_DURATION_TICKS, slot.elapsedTicks + tickDelta);
        float gripFrac = MathHelper.clamp(exactTicks / (float) AntiLonTerryEntity.HAND_GRAB_DURATION_TICKS, 0.0F, 1.0F);
        float outcomeProg = MathHelper.clamp((slot.aftermathTicks + tickDelta) / 14.0F, 0.0F, 1.0F);

        int tintR = 255;
        int tintG = 255;
        int tintB = 255;
        int alpha = 255;

        float tapKick = (slot.outcome == AntiColossalAttackPayload.GRAB_OUTCOME_HOLDING)
                ? (slot.tapFlashTicks / 4.0F) * 7.5F
                : 0.0F;

        float a1, a2, a3, ta1, ta2;
        if (slot.outcome == AntiColossalAttackPayload.GRAB_OUTCOME_ESCAPED) {
            float e = 1.0F - (1.0F - outcomeProg) * (1.0F - outcomeProg);
            a1 = MathHelper.lerp(e, 60.0F, 15.0F);
            a2 = MathHelper.lerp(e, 55.0F, 12.0F);
            a3 = MathHelper.lerp(e, 40.0F, 8.0F);
            ta1 = MathHelper.lerp(e, 62.0F, 18.0F);
            ta2 = MathHelper.lerp(e, 50.0F, 12.0F);
            tintR = 115;
            tintG = 255;
            tintB = 255;
            alpha = MathHelper.clamp(Math.round((1.0F - outcomeProg) * 245.0F), 0, 245);
        } else if (slot.outcome == AntiColossalAttackPayload.GRAB_OUTCOME_CRUSHED) {
            float slam = MathHelper.clamp(outcomeProg * 3.0F, 0.0F, 1.0F);
            a1 = MathHelper.lerp(slam, 84.0F, 96.0F);
            a2 = MathHelper.lerp(slam, 74.0F, 86.0F);
            a3 = MathHelper.lerp(slam, 54.0F, 65.0F);
            ta1 = MathHelper.lerp(slam, 82.0F, 95.0F);
            ta2 = MathHelper.lerp(slam, 68.0F, 82.0F);
            tintR = 255;
            tintG = 85;
            tintB = 130;
            alpha = MathHelper.clamp(Math.round(MathHelper.lerp(outcomeProg, 255.0F, 70.0F)), 0, 255);
        } else {
            a1 = MathHelper.lerp(gripFrac, 62.0F, 84.0F) - tapKick;
            a2 = MathHelper.lerp(gripFrac, 58.0F, 74.0F) - tapKick * 0.8F;
            a3 = MathHelper.lerp(gripFrac, 42.0F, 54.0F) - tapKick * 0.5F;
            ta1 = MathHelper.lerp(gripFrac, 64.0F, 82.0F) - tapKick;
            ta2 = MathHelper.lerp(gripFrac, 52.0F, 68.0F) - tapKick * 0.7F;
        }
        if (alpha <= 4) {
            return;
        }

        double jitterX = (slot.outcome == AntiColossalAttackPayload.GRAB_OUTCOME_HOLDING)
                ? Math.sin(exactTicks * 1.9D) * (0.03D + gripFrac * 0.09D)
                : 0.0D;
        double jitterZ = (slot.outcome == AntiColossalAttackPayload.GRAB_OUTCOME_HOLDING)
                ? Math.cos(exactTicks * 2.3D) * (0.03D + gripFrac * 0.09D)
                : 0.0D;

        float handSign = slot.leftHand ? -1.0F : 1.0F;

        int skinR = scaleColor(0xDC, tintR), skinG = scaleColor(0xEB, tintG), skinB = scaleColor(0xFF, tintB);
        int knuckleR = scaleColor(0xBD, tintR), knuckleG = scaleColor(0xD4, tintG), knuckleB = scaleColor(0xF5, tintB);
        int armR = scaleColor(0x26, tintR), armG = scaleColor(0x13, tintG), armB = scaleColor(0x51, tintB);
        int darkR = scaleColor(0x14, tintR), darkG = scaleColor(0x09, tintG), darkB = scaleColor(0x2E, tintB);
        int portalR = scaleColor(0x07, tintR), portalG = scaleColor(0x03, tintG), portalB = scaleColor(0x12, tintB);

        // Pass 1: Mano gigante articulada (palma, guantelete, 4 dedos articulados, pulgar opuesto y antebrazo desde brecha)
        RenderLayer baseLayer = alpha < 250
                ? RenderLayer.getEntityTranslucent(WHITE_TEXTURE)
                : RenderLayer.getEntityCutoutNoCull(WHITE_TEXTURE);
        VertexConsumer vc = consumers.getBuffer(baseLayer);

        matrices.push();
        matrices.translate(slot.x + jitterX - cam.x, slot.y - cam.y, slot.z + jitterZ - cam.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation(slot.handYawRad));

        // Palma vertical detrás del jugador, por debajo de los ojos (y = 0.18..1.48)
        drawShadedBox(vc, matrices.peek(), -0.82F, 0.18F, -1.06F, 1.64F, 1.30F, 0.50F,
                skinR, skinG, skinB, alpha);
        // Placa trasera del guantelete morado
        drawShadedBox(vc, matrices.peek(), -0.68F, 0.30F, -1.14F, 1.36F, 1.06F, 0.10F,
                armR, armG, armB, alpha);
        drawShadedBox(vc, matrices.peek(), -0.46F, 0.48F, -1.19F, 0.92F, 0.70F, 0.06F,
                darkR, darkG, darkB, alpha);
        // Cresta de nudillos en el borde de los dedos
        float knuckleX = handSign > 0 ? 0.68F : -0.88F;
        drawShadedBox(vc, matrices.peek(), knuckleX, 0.22F, -1.04F, 0.20F, 1.24F, 0.50F,
                knuckleR, knuckleG, knuckleB, alpha);

        // Muñeca, antebrazo y entrada de portal dimensional
        matrices.push();
        matrices.translate(-handSign * 0.78F, 0.78F, -0.78F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-handSign * 18.0F));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(handSign * 28.0F));
        float cuffOx = handSign > 0 ? -0.52F : 0.0F;
        drawShadedBox(vc, matrices.peek(), cuffOx, -0.62F, -0.56F, 0.52F, 1.24F, 1.12F,
                darkR, darkG, darkB, alpha);
        float sleeveOx = handSign > 0 ? -4.15F : 0.45F;
        drawShadedBox(vc, matrices.peek(), sleeveOx, -0.54F, -0.49F, 3.70F, 1.08F, 0.98F,
                armR, armG, armB, alpha);
        float bandOx = handSign > 0 ? -2.35F : 1.75F;
        drawShadedBox(vc, matrices.peek(), bandOx, -0.57F, -0.52F, 0.60F, 1.14F, 1.04F,
                darkR, darkG, darkB, alpha);
        float portalX = -handSign * 4.15F;
        drawShadedBox(vc, matrices.peek(), portalX - 0.06F, -1.30F, -1.30F, 0.12F, 2.60F, 2.60F,
                portalR, portalG, portalB, alpha);
        matrices.pop();

        // 4 dedos articulados (Índice, Medio, Anular, Meñique)
        float[] fingerY = {1.32F, 1.00F, 0.68F, 0.37F};
        float[] len1 = {0.84F, 0.90F, 0.84F, 0.70F};
        float[] len2 = {0.68F, 0.74F, 0.68F, 0.56F};
        float[] len3 = {0.48F, 0.52F, 0.48F, 0.42F};
        float[] thick = {0.25F, 0.26F, 0.25F, 0.22F};
        float[] stagger = {-3.0F, 0.0F, 3.0F, 6.0F};

        for (int f = 0; f < 4; f++) {
            float l1 = len1[f];
            float l2 = len2[f];
            float l3 = len3[f];
            float th = thick[f];
            float half = th * 0.5F;
            float f1 = a1 + stagger[f];
            float f2 = a2 + stagger[f] * 0.6F;
            float f3 = a3;

            matrices.push();
            matrices.translate(handSign * 0.76F, fingerY[f], -0.68F);
            // Nudillo
            drawShadedBox(vc, matrices.peek(), -half * 0.85F, -half * 1.1F, -half * 1.1F,
                    th * 0.85F, th * 1.1F, th * 1.1F, armR, armG, armB, alpha);

            // Falange 1
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-handSign * f1));
            float ox1 = handSign > 0 ? 0.0F : -l1;
            drawShadedBox(vc, matrices.peek(), ox1, -half, -half, l1, th, th, skinR, skinG, skinB, alpha);

            // Falange 2
            matrices.translate(handSign * l1, 0.0F, 0.0F);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-handSign * f2));
            float th2 = th * 0.92F;
            float half2 = th2 * 0.5F;
            float ox2 = handSign > 0 ? 0.0F : -l2;
            drawShadedBox(vc, matrices.peek(), ox2, -half2, -half2, l2, th2, th2, skinR, skinG, skinB, alpha);

            // Falange 3 + garra oscura
            matrices.translate(handSign * l2, 0.0F, 0.0F);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-handSign * f3));
            float th3 = th * 0.84F;
            float half3 = th3 * 0.5F;
            float ox3 = handSign > 0 ? 0.0F : -l3;
            drawShadedBox(vc, matrices.peek(), ox3, -half3, -half3, l3, th3, th3, skinR, skinG, skinB, alpha);
            float nailOx = handSign > 0 ? (l3 - 0.14F) : -l3;
            drawShadedBox(vc, matrices.peek(), nailOx, -half3 * 0.85F, -half3 - 0.04F,
                    0.14F, th3 * 0.85F, 0.06F, darkR, darkG, darkB, alpha);

            matrices.pop();
        }

        // Pulgar opuesto envolviendo el costado contrario
        matrices.push();
        matrices.translate(-handSign * 0.66F, 1.24F, -0.58F);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-handSign * 14.0F));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(10.0F));
        drawShadedBox(vc, matrices.peek(), -0.15F, -0.18F, -0.18F, 0.30F, 0.36F, 0.36F, armR, armG, armB, alpha);

        float tl1 = 0.74F;
        float tl2 = 0.56F;
        float tTh1 = 0.29F;
        float tHalf1 = tTh1 * 0.5F;
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(handSign * ta1));
        float tox1 = handSign > 0 ? -tl1 : 0.0F;
        drawShadedBox(vc, matrices.peek(), tox1, -tHalf1, -tHalf1, tl1, tTh1, tTh1, skinR, skinG, skinB, alpha);

        matrices.translate(-handSign * tl1, 0.0F, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(handSign * ta2));
        float tTh2 = 0.25F;
        float tHalf2 = tTh2 * 0.5F;
        float tox2 = handSign > 0 ? -tl2 : 0.0F;
        drawShadedBox(vc, matrices.peek(), tox2, -tHalf2, -tHalf2, tl2, tTh2, tTh2, skinR, skinG, skinB, alpha);
        float tNailOx = handSign > 0 ? -tl2 : (tl2 - 0.14F);
        drawShadedBox(vc, matrices.peek(), tNailOx, -tHalf2 * 0.85F, -tHalf2 - 0.04F,
                0.14F, tTh2 * 0.85F, 0.06F, darkR, darkG, darkB, alpha);
        matrices.pop();

        matrices.pop();
        if (consumers instanceof VertexConsumerProvider.Immediate imm) {
            imm.draw(baseLayer);
        }

        // Pass 2: Circuitos emisivos cian/morado/dorado y marcos glitch del portal dimensional
        RenderLayer glowLayer = RenderLayer.getEntityTranslucentEmissive(WHITE_TEXTURE, false);
        VertexConsumer gvc = consumers.getBuffer(glowLayer);

        boolean panicColors = slot.outcome == AntiColossalAttackPayload.GRAB_OUTCOME_CRUSHED
                || (slot.outcome == AntiColossalAttackPayload.GRAB_OUTCOME_HOLDING && gripFrac > 0.65F);
        int cyR = panicColors ? 255 : (slot.outcome == AntiColossalAttackPayload.GRAB_OUTCOME_ESCAPED ? 160 : 9);
        int cyG = panicColors ? 34 : 254;
        int cyB = panicColors ? 85 : 246;
        int purR = phase3Look ? 255 : 176;
        int purG = phase3Look ? 200 : 38;
        int purB = phase3Look ? 69 : 255;
        int glowA = MathHelper.clamp(Math.round(alpha * 0.90F), 0, 235);

        matrices.push();
        matrices.translate(slot.x + jitterX - cam.x, slot.y - cam.y, slot.z + jitterZ - cam.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation(slot.handYawRad));

        // Líneas brillantes en la placa trasera del guantelete
        drawShadedBox(gvc, matrices.peek(), -0.58F, 0.38F, -1.21F, 1.16F, 0.07F, 0.05F, cyR, cyG, cyB, glowA);
        drawShadedBox(gvc, matrices.peek(), -0.58F, 1.19F, -1.21F, 1.16F, 0.07F, 0.05F, purR, purG, purB, glowA);
        drawShadedBox(gvc, matrices.peek(), -0.10F, 0.56F, -1.23F, 0.20F, 0.52F, 0.05F, cyR, cyG, cyB, glowA);

        // Anillo luminoso de muñeca y marcos rotatorios de brecha en la entrada del antebrazo
        matrices.push();
        matrices.translate(-handSign * 0.78F, 0.78F, -0.78F);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-handSign * 18.0F));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(handSign * 28.0F));
        float ringOx = handSign > 0 ? -0.44F : 0.26F;
        drawShadedBox(gvc, matrices.peek(), ringOx, -0.66F, -0.60F, 0.18F, 1.32F, 1.20F, cyR, cyG, cyB, glowA);

        matrices.push();
        matrices.translate(portalX, 0.0F, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(animClock * 4.0F));
        drawShadedBox(gvc, matrices.peek(), -0.04F, 1.30F, -1.42F, 0.08F, 0.14F, 2.84F, cyR, cyG, cyB, glowA);
        drawShadedBox(gvc, matrices.peek(), -0.04F, -1.44F, -1.42F, 0.08F, 0.14F, 2.84F, cyR, cyG, cyB, glowA);
        drawShadedBox(gvc, matrices.peek(), -0.04F, -1.30F, -1.42F, 0.08F, 2.60F, 0.14F, cyR, cyG, cyB, glowA);
        drawShadedBox(gvc, matrices.peek(), -0.04F, -1.30F, 1.28F, 0.08F, 2.60F, 0.14F, cyR, cyG, cyB, glowA);
        matrices.pop();

        matrices.push();
        matrices.translate(portalX + handSign * 0.06F, 0.0F, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-animClock * 5.5F + 22.0F));
        drawShadedBox(gvc, matrices.peek(), -0.03F, 1.02F, -1.14F, 0.06F, 0.12F, 2.28F, purR, purG, purB, glowA);
        drawShadedBox(gvc, matrices.peek(), -0.03F, -1.14F, -1.14F, 0.06F, 0.12F, 2.28F, purR, purG, purB, glowA);
        drawShadedBox(gvc, matrices.peek(), -0.03F, -1.02F, -1.14F, 0.06F, 2.04F, 0.12F, purR, purG, purB, glowA);
        drawShadedBox(gvc, matrices.peek(), -0.03F, -1.02F, 1.02F, 0.06F, 2.04F, 0.12F, purR, purG, purB, glowA);
        matrices.pop();
        matrices.pop();

        // Puntas brillantes en cada dedo para que se lea la silueta de la garra incluso de noche
        for (int f = 0; f < 4; f++) {
            float l1 = len1[f], l2 = len2[f], l3 = len3[f];
            float th3 = thick[f] * 0.84F;
            float f1 = a1 + stagger[f], f2 = a2 + stagger[f] * 0.6F, f3 = a3;
            matrices.push();
            matrices.translate(handSign * 0.76F, fingerY[f], -0.68F);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-handSign * f1));
            matrices.translate(handSign * l1, 0.0F, 0.0F);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-handSign * f2));
            matrices.translate(handSign * l2, 0.0F, 0.0F);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-handSign * f3));
            float tipOx = handSign > 0 ? (l3 - 0.10F) : -l3;
            drawShadedBox(gvc, matrices.peek(), tipOx, -th3 * 0.55F, -th3 * 0.55F,
                    0.10F, th3 * 1.10F, th3 * 1.10F, cyR, cyG, cyB, glowA);
            matrices.pop();
        }

        matrices.pop();
        if (consumers instanceof VertexConsumerProvider.Immediate imm) {
            imm.draw(glowLayer);
        }
    }

    private static void drawShadedBox(
            VertexConsumer vc,
            MatrixStack.Entry entry,
            float ox, float oy, float oz,
            float sx, float sy, float sz,
            int r, int g, int b, int a
    ) {
        Matrix4f mat = entry.getPositionMatrix();
        float x1 = ox + sx, y1 = oy + sy, z1 = oz + sz;

        int topR = r, topG = g, topB = b;
        int fzR = Math.round(r * 0.88F), fzG = Math.round(g * 0.88F), fzB = Math.round(b * 0.88F);
        int bzR = Math.round(r * 0.78F), bzG = Math.round(g * 0.78F), bzB = Math.round(b * 0.78F);
        int sxR = Math.round(r * 0.72F), sxG = Math.round(g * 0.72F), sxB = Math.round(b * 0.72F);
        int botR = Math.round(r * 0.56F), botG = Math.round(g * 0.56F), botB = Math.round(b * 0.56F);

        emitSolidQuad(vc, mat, entry, ox, oy, z1, x1, oy, z1, x1, y1, z1, ox, y1, z1, 0, 0, 1, fzR, fzG, fzB, a);
        emitSolidQuad(vc, mat, entry, x1, oy, oz, ox, oy, oz, ox, y1, oz, x1, y1, oz, 0, 0, -1, bzR, bzG, bzB, a);
        emitSolidQuad(vc, mat, entry, x1, oy, z1, x1, oy, oz, x1, y1, oz, x1, y1, z1, 1, 0, 0, sxR, sxG, sxB, a);
        emitSolidQuad(vc, mat, entry, ox, oy, oz, ox, oy, z1, ox, y1, z1, ox, y1, oz, -1, 0, 0, sxR, sxG, sxB, a);
        emitSolidQuad(vc, mat, entry, ox, y1, z1, x1, y1, z1, x1, y1, oz, ox, y1, oz, 0, 1, 0, topR, topG, topB, a);
        emitSolidQuad(vc, mat, entry, ox, oy, oz, x1, oy, oz, x1, oy, z1, ox, oy, z1, 0, -1, 0, botR, botG, botB, a);
    }

    private static void emitSolidQuad(
            VertexConsumer vc, Matrix4f mat, MatrixStack.Entry entry,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float nx, float ny, float nz,
            int r, int g, int b, int a
    ) {
        vc.vertex(mat, x0, y0, z0).color(r, g, b, a).texture(0.0F, 1.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, nx, ny, nz);
        vc.vertex(mat, x1, y1, z1).color(r, g, b, a).texture(1.0F, 1.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, nx, ny, nz);
        vc.vertex(mat, x2, y2, z2).color(r, g, b, a).texture(1.0F, 0.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, nx, ny, nz);
        vc.vertex(mat, x3, y3, z3).color(r, g, b, a).texture(0.0F, 0.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, nx, ny, nz);

        vc.vertex(mat, x3, y3, z3).color(r, g, b, a).texture(0.0F, 0.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, -nx, -ny, -nz);
        vc.vertex(mat, x2, y2, z2).color(r, g, b, a).texture(1.0F, 0.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, -nx, -ny, -nz);
        vc.vertex(mat, x1, y1, z1).color(r, g, b, a).texture(1.0F, 1.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, -nx, -ny, -nz);
        vc.vertex(mat, x0, y0, z0).color(r, g, b, a).texture(0.0F, 1.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, -nx, -ny, -nz);
    }

    private static void renderChromaticLaserSweepWorld(
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            Vec3d cam,
            AntiLonTerryEntity boss,
            ClientAttackState state,
            int liveSide,
            float animClock,
            float tickDelta
    ) {
        float t = Math.min(state.totalTicks, state.elapsedTicks + tickDelta);
        double dist = state.arenaHalfSpan + 13.5D;
        double originX;
        double originY;
        double originZ;

        if (liveSide >= 0) {
            double sideX = state.arenaCenterX;
            double sideZ = state.arenaCenterZ;
            float yawDeg;
            switch (liveSide) {
                case AntiLonTerryEntity.SIDE_SOUTH -> {
                    sideZ += dist;
                    yawDeg = 180.0F;
                }
                case AntiLonTerryEntity.SIDE_WEST -> {
                    sideX -= dist;
                    yawDeg = 90.0F;
                }
                case AntiLonTerryEntity.SIDE_EAST -> {
                    sideX += dist;
                    yawDeg = -90.0F;
                }
                default -> {
                    sideZ -= dist;
                    yawDeg = 0.0F;
                }
            }
            double inX = state.arenaCenterX - sideX;
            double inZ = state.arenaCenterZ - sideZ;
            double inLen = Math.max(1.0D, Math.hypot(inX, inZ));
            inX /= inLen;
            inZ /= inLen;

            double bob = Math.sin(animClock * 0.09D) * 0.75D;
            originX = sideX + inX * 14.5D;
            originY = state.arenaBaseY + 14.5D + bob;
            originZ = sideZ + inZ * 14.5D;

            // Brazos colosales extendidos al frente concentrando el rayo
            float channelSwing = t < 26.0F ? 0.0F : MathHelper.clamp((t - 26.0F) / Math.max(1.0F, state.totalTicks - 26.0F), 0.0F, 1.0F);
            float yawSweepOffset = -32.0F + channelSwing * 64.0F;
            for (int pass = 0; pass < 2; pass++) {
                RenderLayer armLayer = pass == 1
                        ? RenderLayer.getEntityTranslucentEmissive(PHASE3_GLOW_TEXTURE)
                        : RenderLayer.getEntityCutoutNoCull(PHASE3_CLEAN_TEXTURE);
                VertexConsumer armVc = consumers.getBuffer(armLayer);
                for (int sideSign = -1; sideSign <= 1; sideSign += 2) {
                    boolean isLeftArm = sideSign > 0;
                    matrices.push();
                    matrices.translate(sideX - cam.x, (state.arenaBaseY + bob) - cam.y, sideZ - cam.z);
                    matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yawDeg + yawSweepOffset * 0.45F));
                    matrices.translate(sideSign * 13.5F, 20.0F, 4.0F);
                    matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-sideSign * 20.0F));
                    matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-78.0F));
                    drawTexturedArmCube(armVc, matrices.peek(), -4.5F, -21.0F, -4.5F, 9.0F, 24.0F, 9.0F, isLeftArm, false, 255, 255, 255, 255);
                    drawTexturedArmCube(armVc, matrices.peek(), -4.9F, -21.5F, -4.9F, 9.8F, 25.0F, 9.8F, isLeftArm, true, 255, 255, 255, 255);
                    matrices.pop();
                }
                if (consumers instanceof VertexConsumerProvider.Immediate imm) {
                    imm.draw(armLayer);
                }
            }
        } else if (boss != null) {
            float scale = Math.max(1.0F, boss.getScale());
            originX = MathHelper.lerp((double) tickDelta, boss.prevX, boss.getX());
            originY = MathHelper.lerp((double) tickDelta, boss.prevY, boss.getY()) + 1.65D * scale;
            originZ = MathHelper.lerp((double) tickDelta, boss.prevZ, boss.getZ());
        } else {
            originX = state.arenaCenterX;
            originY = state.arenaBaseY + 3.8D;
            originZ = state.arenaCenterZ;
        }

        Vec3d start = new Vec3d(originX, originY, originZ);
        RenderLayer layer = RenderLayer.getEntityTranslucentEmissive(WHITE_TEXTURE, false);
        VertexConsumer vc = consumers.getBuffer(layer);

        // Esfera de carga frente al pecho/manos
        float chargeFrac = t < 26.0F ? MathHelper.clamp(t / 26.0F, 0.0F, 1.0F) : 1.0F - 0.15F * MathHelper.sin(t * 0.4F);
        float coreR = (liveSide >= 0 ? 1.85F : 0.72F) * (0.45F + 0.65F * chargeFrac);
        matrices.push();
        matrices.translate(originX - cam.x, originY - cam.y, originZ - cam.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(t * 14.0F));
        drawSingleColorUvBox(vc, matrices.peek(), -coreR, -coreR, -coreR, coreR * 2.0F, coreR * 2.0F, coreR * 2.0F,
                0, 0, 1, 1, 9, 254, 246, 225);
        drawSingleColorUvBox(vc, matrices.peek(), -coreR * 1.35F, -coreR * 1.35F, -coreR * 1.35F, coreR * 2.7F, coreR * 2.7F, coreR * 2.7F,
                0, 0, 1, 1, 196, 58, 255, 130);
        matrices.pop();

        Vec3d sweepFrom = new Vec3d(state.leftTargetX, state.arenaBaseY + 0.45D, state.leftTargetZ);
        Vec3d sweepTo = new Vec3d(state.rightTargetX, state.arenaBaseY + 0.45D, state.rightTargetZ);

        if (t < 26.0F) {
            // Trazo guía sobre el suelo para advertir el barrido antes del disparo
            drawBeamSegment(matrices, vc, cam, sweepFrom, sweepTo, 0.24F, t * 4.0F, 255, 70, 120, Math.round(70 + 135 * chargeFrac));
            drawBeamSegment(matrices, vc, cam, start, sweepFrom, 0.16F, t * 6.0F, 9, 254, 246, Math.round(55 + 95 * chargeFrac));
        } else {
            float sweepFrac = MathHelper.clamp((t - 26.0F) / Math.max(1.0F, state.totalTicks - 26.0F), 0.0F, 1.0F);
            Vec3d impact = new Vec3d(
                    MathHelper.lerp(sweepFrac, sweepFrom.x, sweepTo.x),
                    state.arenaBaseY + 0.48D,
                    MathHelper.lerp(sweepFrac, sweepFrom.z, sweepTo.z)
            );
            // Haz multicapa cian / magenta / blanco-dorado
            drawBeamSegment(matrices, vc, cam, start, impact, 0.92F, t * 18.0F, 185, 36, 255, 115);
            drawBeamSegment(matrices, vc, cam, start, impact, 0.54F, -t * 24.0F, 9, 254, 246, 185);
            drawBeamSegment(matrices, vc, cam, start, impact, 0.24F, t * 32.0F, 255, 248, 210, 245);

            // Remanente de ruta y foco ardiente en el piso
            drawBeamSegment(matrices, vc, cam, sweepFrom, impact, 0.22F, t * 8.0F, 255, 195, 70, 110);
            matrices.push();
            matrices.translate(impact.x - cam.x, impact.y - cam.y, impact.z - cam.z);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(t * 22.0F));
            drawSingleColorUvBox(vc, matrices.peek(), -1.15F, -0.35F, -1.15F, 2.3F, 0.85F, 2.3F,
                    0, 0, 1, 1, 255, 225, 120, 220);
            matrices.pop();
        }

        if (consumers instanceof VertexConsumerProvider.Immediate imm) {
            imm.draw(layer);
        }
    }

    private static void drawBeamSegment(
            MatrixStack matrices,
            VertexConsumer vc,
            Vec3d cam,
            Vec3d start,
            Vec3d end,
            float halfRadius,
            float spinDeg,
            int r,
            int g,
            int b,
            int a
    ) {
        Vec3d diff = end.subtract(start);
        double len = diff.length();
        if (len < 0.05D) {
            return;
        }
        double horiz = Math.hypot(diff.x, diff.z);
        float yawRad = (float) Math.atan2(diff.x, diff.z);
        float pitchRad = (float) Math.atan2(horiz, diff.y);

        matrices.push();
        matrices.translate(start.x - cam.x, start.y - cam.y, start.z - cam.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotation(yawRad));
        matrices.multiply(RotationAxis.POSITIVE_X.rotation(pitchRad));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(spinDeg));
        drawSingleColorUvBox(vc, matrices.peek(),
                -halfRadius, 0.0F, -halfRadius,
                halfRadius * 2.0F, (float) len, halfRadius * 2.0F,
                0, 0, 1, 1, r, g, b, a);
        matrices.pop();
    }

    private static void drawTexturedTorsoCube(
            VertexConsumer vc,
            MatrixStack.Entry entry,
            float ox, float oy, float oz,
            float sx, float sy, float sz,
            boolean jacketLayer,
            int r, int g, int b, int a
    ) {
        int vOff = jacketLayer ? 32 : 0;
        Matrix4f mat = entry.getPositionMatrix();
        float x1 = ox + sx, y1 = oy + sy, z1 = oz + sz;

        emitQuad(vc, mat, entry, ox, oy, z1, x1, oy, z1, x1, y1, z1, ox, y1, z1, 40, 40 + vOff, 16, 24, 0, 0, 1, r, g, b, a);
        emitQuad(vc, mat, entry, x1, oy, oz, ox, oy, oz, ox, y1, oz, x1, y1, oz, 64, 40 + vOff, 16, 24, 0, 0, -1, r, g, b, a);
        emitQuad(vc, mat, entry, x1, oy, z1, x1, oy, oz, x1, y1, oz, x1, y1, z1, 56, 40 + vOff, 8, 24, 1, 0, 0, r, g, b, a);
        emitQuad(vc, mat, entry, ox, oy, oz, ox, oy, z1, ox, y1, z1, ox, y1, oz, 32, 40 + vOff, 8, 24, -1, 0, 0, r, g, b, a);
        emitQuad(vc, mat, entry, ox, y1, z1, x1, y1, z1, x1, y1, oz, ox, y1, oz, 40, 32 + vOff, 16, 8, 0, 1, 0, r, g, b, a);
        emitQuad(vc, mat, entry, ox, oy, oz, x1, oy, oz, x1, oy, z1, ox, oy, z1, 56, 32 + vOff, 16, 8, 0, -1, 0, r, g, b, a);
    }

    private static void drawTexturedArmCube(
            VertexConsumer vc,
            MatrixStack.Entry entry,
            float ox, float oy, float oz,
            float sx, float sy, float sz,
            boolean isLeftArm,
            boolean sleeveLayer,
            int r, int g, int b, int a
    ) {
        int uBase = isLeftArm ? (sleeveLayer ? 96 : 64) : 80;
        int vBase = isLeftArm ? 96 : (sleeveLayer ? 64 : 32);
        Matrix4f mat = entry.getPositionMatrix();
        float x1 = ox + sx, y1 = oy + sy, z1 = oz + sz;

        // Frente (+Z -> north)
        emitQuad(vc, mat, entry, ox, oy, z1, x1, oy, z1, x1, y1, z1, ox, y1, z1, uBase + 8, vBase + 8, 8, 24, 0, 0, 1, r, g, b, a);
        // Atrás (-Z -> south)
        emitQuad(vc, mat, entry, x1, oy, oz, ox, oy, oz, ox, y1, oz, x1, y1, oz, uBase + 24, vBase + 8, 8, 24, 0, 0, -1, r, g, b, a);
        // Costado +X (west)
        emitQuad(vc, mat, entry, x1, oy, z1, x1, oy, oz, x1, y1, oz, x1, y1, z1, uBase + 16, vBase + 8, 8, 24, 1, 0, 0, r, g, b, a);
        // Costado -X (east)
        emitQuad(vc, mat, entry, ox, oy, oz, ox, oy, z1, ox, y1, z1, ox, y1, oz, uBase, vBase + 8, 8, 24, -1, 0, 0, r, g, b, a);
        // Hombro superior (+Y -> up)
        emitQuad(vc, mat, entry, ox, y1, z1, x1, y1, z1, x1, y1, oz, ox, y1, oz, uBase + 8, vBase, 8, 8, 0, 1, 0, r, g, b, a);
        // Puño/mano cuadrada inferior (-Y -> down)
        emitQuad(vc, mat, entry, ox, oy, oz, x1, oy, oz, x1, oy, z1, ox, oy, z1, uBase + 16, vBase, 8, 8, 0, -1, 0, r, g, b, a);
    }

    private static void drawTexturedHeadCube(
            VertexConsumer vc,
            MatrixStack.Entry entry,
            float ox, float oy, float oz,
            float sx, float sy, float sz,
            boolean hatLayer,
            int r, int g, int b, int a
    ) {
        int uOff = hatLayer ? 64 : 0;
        Matrix4f mat = entry.getPositionMatrix();
        float x1 = ox + sx, y1 = oy + sy, z1 = oz + sz;

        // Sección auxiliar
        emitQuad(vc, mat, entry,
                ox, oy, z1, x1, oy, z1, x1, y1, z1, ox, y1, z1,
                16 + uOff, 16, 16, 16, 0, 0, 1, r, g, b, a);
        // Atrás (-Z -> [48, 16, 16, 16])
        emitQuad(vc, mat, entry,
                x1, oy, oz, ox, oy, oz, ox, y1, oz, x1, y1, oz,
                48 + uOff, 16, 16, 16, 0, 0, -1, r, g, b, a);
        // Derecha (+X -> [32, 16, 16, 16])
        emitQuad(vc, mat, entry,
                x1, oy, z1, x1, oy, oz, x1, y1, oz, x1, y1, z1,
                32 + uOff, 16, 16, 16, 1, 0, 0, r, g, b, a);
        // Izquierda (-X -> [0, 16, 16, 16])
        emitQuad(vc, mat, entry,
                ox, oy, oz, ox, oy, z1, ox, y1, z1, ox, y1, oz,
                0 + uOff, 16, 16, 16, -1, 0, 0, r, g, b, a);
        // Arriba (+Y -> [16, 0, 16, 16])
        emitQuad(vc, mat, entry,
                ox, y1, z1, x1, y1, z1, x1, y1, oz, ox, y1, oz,
                16 + uOff, 0, 16, 16, 0, 1, 0, r, g, b, a);
        // Abajo (-Y -> [32, 0, 16, 16])
        emitQuad(vc, mat, entry,
                ox, oy, oz, x1, oy, oz, x1, oy, z1, ox, oy, z1,
                32 + uOff, 0, 16, 16, 0, -1, 0, r, g, b, a);
    }

    private static void drawSingleColorUvBox(
            VertexConsumer vc,
            MatrixStack.Entry entry,
            float ox, float oy, float oz,
            float sx, float sy, float sz,
            int uPx, int vPx, int uW, int vH,
            int r, int g, int b, int a
    ) {
        Matrix4f mat = entry.getPositionMatrix();
        float x1 = ox + sx, y1 = oy + sy, z1 = oz + sz;
        emitQuad(vc, mat, entry, ox, oy, z1, x1, oy, z1, x1, y1, z1, ox, y1, z1, uPx, vPx, uW, vH, 0, 0, 1, r, g, b, a);
        emitQuad(vc, mat, entry, x1, oy, oz, ox, oy, oz, ox, y1, oz, x1, y1, oz, uPx, vPx, uW, vH, 0, 0, -1, r, g, b, a);
        emitQuad(vc, mat, entry, x1, oy, z1, x1, oy, oz, x1, y1, oz, x1, y1, z1, uPx, vPx, uW, vH, 1, 0, 0, r, g, b, a);
        emitQuad(vc, mat, entry, ox, oy, oz, ox, oy, z1, ox, y1, z1, ox, y1, oz, uPx, vPx, uW, vH, -1, 0, 0, r, g, b, a);
        emitQuad(vc, mat, entry, ox, y1, z1, x1, y1, z1, x1, y1, oz, ox, y1, oz, uPx, vPx, uW, vH, 0, 1, 0, r, g, b, a);
        emitQuad(vc, mat, entry, ox, oy, oz, x1, oy, oz, x1, oy, z1, ox, oy, z1, uPx, vPx, uW, vH, 0, -1, 0, r, g, b, a);
    }

    private static void emitQuad(
            VertexConsumer vc, Matrix4f mat, MatrixStack.Entry entry,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            int uPx, int vPx, int uW, int vH,
            float nx, float ny, float nz,
            int r, int g, int b, int a
    ) {
        float u0 = uPx / TEX_SIZE;
        float u1 = (uPx + uW) / TEX_SIZE;
        float vTop = vPx / TEX_SIZE;
        float vBot = (vPx + vH) / TEX_SIZE;

        // Sección auxiliar
        vc.vertex(mat, x0, y0, z0).color(r, g, b, a).texture(u0, vBot).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, nx, ny, nz);
        vc.vertex(mat, x1, y1, z1).color(r, g, b, a).texture(u1, vBot).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, nx, ny, nz);
        vc.vertex(mat, x2, y2, z2).color(r, g, b, a).texture(u1, vTop).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, nx, ny, nz);
        vc.vertex(mat, x3, y3, z3).color(r, g, b, a).texture(u0, vTop).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, nx, ny, nz);

        // Cara inversa visible desde cualquier ángulo (culling disabled)
        vc.vertex(mat, x3, y3, z3).color(r, g, b, a).texture(u0, vTop).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, -nx, -ny, -nz);
        vc.vertex(mat, x2, y2, z2).color(r, g, b, a).texture(u1, vTop).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, -nx, -ny, -nz);
        vc.vertex(mat, x1, y1, z1).color(r, g, b, a).texture(u1, vBot).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, -nx, -ny, -nz);
        vc.vertex(mat, x0, y0, z0).color(r, g, b, a).texture(u0, vBot).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, -nx, -ny, -nz);
    }

    private static void emitHorizontalQuad(
            VertexConsumer vc, Matrix4f mat, MatrixStack.Entry entry,
            float minX, float minZ, float maxX, float maxZ, float y,
            int r, int g, int b, int a
    ) {
        vc.vertex(mat, minX, y, minZ).color(r, g, b, a).texture(0.0F, 0.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, 0, 1, 0);
        vc.vertex(mat, minX, y, maxZ).color(r, g, b, a).texture(0.0F, 1.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, 0, 1, 0);
        vc.vertex(mat, maxX, y, maxZ).color(r, g, b, a).texture(1.0F, 1.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, 0, 1, 0);
        vc.vertex(mat, maxX, y, minZ).color(r, g, b, a).texture(1.0F, 0.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, 0, 1, 0);

        vc.vertex(mat, maxX, y, minZ).color(r, g, b, a).texture(1.0F, 0.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, 0, -1, 0);
        vc.vertex(mat, maxX, y, maxZ).color(r, g, b, a).texture(1.0F, 1.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, 0, -1, 0);
        vc.vertex(mat, minX, y, maxZ).color(r, g, b, a).texture(0.0F, 1.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, 0, -1, 0);
        vc.vertex(mat, minX, y, minZ).color(r, g, b, a).texture(0.0F, 0.0F).overlay(OVERLAY_DEFAULT).light(LIGHT_FULL).normal(entry, 0, -1, 0);
    }
}
