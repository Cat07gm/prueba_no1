package pruebano1.modid.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;
import pruebano1.modid.network.DownedPlayersSyncPayload;
import pruebano1.modid.network.ReviveHoldPayload;
import pruebano1.modid.world.DownedStateManager;

import java.util.UUID;

/**
 * HUD y control del lado cliente para jugadores caídos en combate y reanimación de compañeros.
 */
public final class DownedHudOverlay {

    @Nullable
    private static UUID lastHeldTargetUuid = null;
    private static int holdSendCooldown = 0;

    private DownedHudOverlay() {
    }

    public static void tickClient(MinecraftClient client) {
        if (client == null || client.world == null || client.player == null) {
            clearHold(client);
            return;
        }
        PlayerEntity self = client.player;
        if (!self.isAlive() || self.isSpectator()) {
            clearHold(client);
            return;
        }

        if (DownedStateManager.isDowned(self)) {
            clearHold(client);
            if (client.options != null) {
                client.options.jumpKey.setPressed(false);
                client.options.attackKey.setPressed(false);
                client.options.useKey.setPressed(false);
                client.options.sprintKey.setPressed(false);
            }
            return;
        }

        boolean pressingUse = client.currentScreen == null && client.options != null && client.options.useKey.isPressed();
        if (pressingUse) {
            PlayerEntity target = findLookedDownedTeammate(client, self, 3.6D);
            if (target != null) {
                UUID targetUuid = target.getUuid();
                if (!targetUuid.equals(lastHeldTargetUuid) || holdSendCooldown <= 0) {
                    ClientPlayNetworking.send(new ReviveHoldPayload(targetUuid, true));
                    lastHeldTargetUuid = targetUuid;
                    holdSendCooldown = 2;
                } else {
                    holdSendCooldown--;
                }
                return;
            }
        }
        clearHold(client);
    }

    public static void reset() {
        lastHeldTargetUuid = null;
        holdSendCooldown = 0;
    }

    private static void clearHold(@Nullable MinecraftClient client) {
        if (lastHeldTargetUuid != null && client != null && client.getNetworkHandler() != null) {
            ClientPlayNetworking.send(new ReviveHoldPayload(lastHeldTargetUuid, false));
        }
        lastHeldTargetUuid = null;
        holdSendCooldown = 0;
    }

    @Nullable
    private static PlayerEntity findLookedDownedTeammate(MinecraftClient client, PlayerEntity self, double maxRange) {
        if (client.world == null || DownedStateManager.getClientDownedMap().isEmpty()) {
            return null;
        }
        Vec3d eye = self.getEyePos();
        Vec3d look = self.getRotationVector().normalize();
        double maxDistSq = maxRange * maxRange;
        PlayerEntity best = null;
        double bestDot = 0.32D;

        for (PlayerEntity other : client.world.getPlayers()) {
            if (other == self || !other.isAlive() || !DownedStateManager.isDowned(other)) {
                continue;
            }
            double distSq = other.squaredDistanceTo(self);
            if (distSq > maxDistSq) {
                continue;
            }
            Vec3d toTarget = other.getPos().add(0.0D, 0.35D, 0.0D).subtract(eye).normalize();
            double dot = toTarget.dotProduct(look);
            if (dot > bestDot) {
                bestDot = dot;
                best = other;
            }
        }
        return best;
    }

    public static void render(DrawContext context, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null || client.player == null || !client.player.isAlive()) {
            return;
        }
        PlayerEntity self = client.player;
        TextRenderer tr = client.textRenderer;
        int w = context.getScaledWindowWidth();
        int h = context.getScaledWindowHeight();

        DownedPlayersSyncPayload.Entry selfEntry = DownedStateManager.getClientEntry(self.getUuid());
        if (selfEntry != null) {
            // Viñeta roja sutil en los bordes de pantalla
            context.fill(0, 0, w, 10, 0x668F121B);
            context.fill(0, h - 10, w, h, 0x668F121B);
            context.fill(0, 10, 8, h - 10, 0x558F121B);
            context.fill(w - 8, 10, w, h - 10, 0x558F121B);

            int boxW = 246;
            int boxH = selfEntry.reviveTicks() > 0 ? 58 : 42;
            int bx = (w - boxW) / 2;
            int by = h - 98;

            context.fill(bx, by, bx + boxW, by + boxH, 0xD8140B06);
            context.fill(bx + 1, by + 1, bx + boxW - 1, by + boxH - 1, 0xCC22130B);
            context.drawBorder(bx, by, boxW, boxH, EncyclopediaTheme.SCARLET_MAIN);

            float seconds = selfEntry.ticksRemaining() / 20.0F;
            String title = String.format(java.util.Locale.ROOT, "CAÍDO EN COMBATE · %.1fs", seconds);
            context.drawTextWithShadow(tr, title, bx + (boxW - tr.getWidth(title)) / 2, by + 6, EncyclopediaTheme.SCARLET_BRIGHT);

            int barX = bx + 12;
            int barW = boxW - 24;
            int barY = by + 20;
            float bleedPct = MathHelper.clamp(selfEntry.ticksRemaining() / (float) Math.max(1, selfEntry.maxTicks()), 0.0F, 1.0F);
            context.fill(barX, barY, barX + barW, barY + 8, 0xFF2B1215);
            context.fill(barX, barY, barX + Math.round(barW * bleedPct), barY + 8, EncyclopediaTheme.SCARLET_MAIN);
            context.drawBorder(barX, barY, barW, 8, EncyclopediaTheme.GOLD_DEEP);

            if (selfEntry.reviveTicks() > 0) {
                float revPct = MathHelper.clamp(selfEntry.reviveTicks() / (float) Math.max(1, selfEntry.maxReviveTicks()), 0.0F, 1.0F);
                int revPctInt = Math.round(revPct * 100.0F);
                String revTxt = "Reanimándote (" + selfEntry.reviverName() + "): " + revPctInt + "%";
                context.drawTextWithShadow(tr, revTxt, bx + (boxW - tr.getWidth(revTxt)) / 2, by + 34, EncyclopediaTheme.EMERALD_BRIGHT);
                context.fill(barX, by + 45, barX + barW, by + 51, 0xFF102B1A);
                context.fill(barX, by + 45, barX + Math.round(barW * revPct), by + 51, EncyclopediaTheme.EMERALD_MAIN);
            } else {
                String hint = "Un compañero debe mantener clic derecho 3s cerca de ti";
                context.drawTextWithShadow(tr, hint, bx + (boxW - tr.getWidth(hint)) / 2, by + 31, EncyclopediaTheme.CREAM_MUTED);
            }
            return;
        }

        // Si no estamos caídos, mostrar aviso para levantar al compañero más cercano al frente
        PlayerEntity nearTarget = findLookedDownedTeammate(client, self, 4.2D);
        if (nearTarget == null) {
            return;
        }
        DownedPlayersSyncPayload.Entry entry = DownedStateManager.getClientEntry(nearTarget.getUuid());
        if (entry == null) {
            return;
        }

        int boxW = 248;
        int boxH = 38;
        int bx = (w - boxW) / 2;
        int by = h / 2 + 26;
        context.fill(bx, by, bx + boxW, by + boxH, 0xCC140B06);
        context.drawBorder(bx, by, boxW, boxH, EncyclopediaTheme.GOLD_MAIN);

        float sec = entry.ticksRemaining() / 20.0F;
        String prompt = entry.reviveTicks() > 0
                ? String.format(java.util.Locale.ROOT, "Levantando a %s · %d%%", entry.playerName(),
                        Math.round(100.0F * entry.reviveTicks() / Math.max(1, entry.maxReviveTicks())))
                : String.format(java.util.Locale.ROOT, "[Mantén Clic Derecho 3s] Reanimar a %s (%.1fs)", entry.playerName(), sec);
        context.drawTextWithShadow(tr, prompt, bx + (boxW - tr.getWidth(prompt)) / 2, by + 6,
                entry.reviveTicks() > 0 ? EncyclopediaTheme.EMERALD_BRIGHT : EncyclopediaTheme.GOLD_BRIGHT);

        int barX = bx + 14;
        int barW = boxW - 28;
        int barY = by + 22;
        float revRatio = MathHelper.clamp(entry.reviveTicks() / (float) Math.max(1, entry.maxReviveTicks()), 0.0F, 1.0F);
        context.fill(barX, barY, barX + barW, barY + 7, 0xFF22130B);
        if (revRatio > 0.0F) {
            context.fill(barX, barY, barX + Math.round(barW * revRatio), barY + 7, EncyclopediaTheme.EMERALD_MAIN);
        }
        context.drawBorder(barX, barY, barW, 7, EncyclopediaTheme.PARCHMENT_BORDER);
    }
}
