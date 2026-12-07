package pruebano1.modid.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;
import pruebano1.modid.network.DownedPlayersSyncPayload;
import pruebano1.modid.network.ReviveHoldPayload;
import pruebano1.modid.world.DownedStateManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Interfaz gráfica y seguimiento en cliente para jugadores caídos. */
public final class DownedHudOverlay {

    private static final String[] DIRECTION_ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
    private static final int MAX_TRACKER_CARDS = 4;

    private static final Map<UUID, SmoothState> SMOOTH_STATES = new ConcurrentHashMap<>();

    @Nullable
    private static UUID lastHeldTargetUuid = null;
    @Nullable
    private static UUID cachedNearTargetUuid = null;
    private static int holdSendCooldown = 0;

    private static final class SmoothState {
        float prevReviveRatio;
        float currReviveRatio;
        float prevBleedTicks;
        float currBleedTicks;

        SmoothState(float reviveRatio, float bleedTicks) {
            this.prevReviveRatio = reviveRatio;
            this.currReviveRatio = reviveRatio;
            this.prevBleedTicks = bleedTicks;
            this.currBleedTicks = bleedTicks;
        }
    }

    private DownedHudOverlay() {
    }

    public static void tickClient(MinecraftClient client) {
        if (client == null || client.world == null || client.player == null) {
            clearHold(client);
            SMOOTH_STATES.clear();
            return;
        }

        Map<UUID, DownedPlayersSyncPayload.Entry> downedMap = DownedStateManager.getClientDownedMap();
        SMOOTH_STATES.keySet().removeIf(uuid -> !downedMap.containsKey(uuid));
        for (DownedPlayersSyncPayload.Entry entry : downedMap.values()) {
            float targetRevive = MathHelper.clamp(
                    entry.reviveTicks() / (float) Math.max(1, entry.maxReviveTicks()),
                    0.0F,
                    1.0F
            );
            float targetBleed = entry.ticksRemaining();
            SmoothState state = SMOOTH_STATES.get(entry.playerUuid());
            if (state == null) {
                SMOOTH_STATES.put(entry.playerUuid(), new SmoothState(targetRevive, targetBleed));
            } else {
                state.prevReviveRatio = state.currReviveRatio;
                state.currReviveRatio = Math.abs(targetRevive - state.currReviveRatio) > 0.35F
                        ? targetRevive
                        : MathHelper.lerp(0.45F, state.currReviveRatio, targetRevive);
                state.prevBleedTicks = state.currBleedTicks;
                state.currBleedTicks = Math.abs(targetBleed - state.currBleedTicks) > 15.0F
                        ? targetBleed
                        : MathHelper.lerp(0.55F, state.currBleedTicks, targetBleed);
            }
        }

        PlayerEntity self = client.player;
        if (!self.isAlive() || self.isSpectator()) {
            cachedNearTargetUuid = null;
            clearHold(client);
            return;
        }

        if (DownedStateManager.isDowned(self)) {
            cachedNearTargetUuid = null;
            clearHold(client);
            if (client.options != null) {
                client.options.jumpKey.setPressed(false);
                client.options.attackKey.setPressed(false);
                client.options.useKey.setPressed(false);
                client.options.sprintKey.setPressed(false);
            }
            return;
        }

        if (downedMap.isEmpty()) {
            cachedNearTargetUuid = null;
            clearHold(client);
            return;
        }

        PlayerEntity nearTarget = resolveReviveTarget(client, self, DownedStateManager.CLIENT_REVIVE_REACH, true);
        cachedNearTargetUuid = nearTarget != null ? nearTarget.getUuid() : null;

        boolean pressingUse = client.currentScreen == null && client.options != null && client.options.useKey.isPressed();
        if (pressingUse && nearTarget != null) {
            self.stopUsingItem();
            UUID targetUuid = nearTarget.getUuid();
            if (!targetUuid.equals(lastHeldTargetUuid) || holdSendCooldown <= 0) {
                ClientPlayNetworking.send(new ReviveHoldPayload(targetUuid, true));
                lastHeldTargetUuid = targetUuid;
                holdSendCooldown = 2;
            } else {
                holdSendCooldown--;
            }
            return;
        }
        clearHold(client);
    }

    public static void reset() {
        lastHeldTargetUuid = null;
        cachedNearTargetUuid = null;
        holdSendCooldown = 0;
        SMOOTH_STATES.clear();
    }

    public static boolean isTargetingOrRevivingClient(@Nullable MinecraftClient client) {
        if (client == null || client.world == null || client.player == null) {
            return false;
        }
        PlayerEntity self = client.player;
        if (!self.isAlive() || self.isSpectator() || DownedStateManager.isDowned(self)) {
            return false;
        }
        if (lastHeldTargetUuid != null) {
            return true;
        }
        return findLookedDownedTeammate(client, self, DownedStateManager.CLIENT_REVIVE_REACH) != null;
    }

    private static void clearHold(@Nullable MinecraftClient client) {
        if (lastHeldTargetUuid != null && client != null && client.getNetworkHandler() != null) {
            ClientPlayNetworking.send(new ReviveHoldPayload(lastHeldTargetUuid, false));
        }
        lastHeldTargetUuid = null;
        holdSendCooldown = 0;
    }

    @Nullable
    private static PlayerEntity resolveReviveTarget(
            MinecraftClient client,
            PlayerEntity self,
            double maxRange,
            boolean allowSticky
    ) {
        if (allowSticky && lastHeldTargetUuid != null && client.world != null) {
            PlayerEntity sticky = client.world.getPlayerByUuid(lastHeldTargetUuid);
            if (sticky != null && sticky != self && sticky.isAlive() && DownedStateManager.isDowned(sticky)) {
                double stickyRange = maxRange + 0.25D;
                if (sticky.squaredDistanceTo(self) <= stickyRange * stickyRange) {
                    Vec3d eye = self.getEyePos();
                    Vec3d look = self.getRotationVector().normalize();
                    Box box = sticky.getBoundingBox().expand(0.45D);
                    Vec3d closest = closestPointOnBox(box, eye);
                    Vec3d toTarget = closest.subtract(eye);
                    if (toTarget.lengthSquared() < 1.0E-5D) {
                        return sticky;
                    }
                    if (toTarget.normalize().dotProduct(look) > -0.10D) {
                        return sticky;
                    }
                }
            }
        }
        return findLookedDownedTeammate(client, self, maxRange);
    }

    @Nullable
    private static PlayerEntity findLookedDownedTeammate(MinecraftClient client, PlayerEntity self, double maxRange) {
        if (client.world == null || DownedStateManager.getClientDownedMap().isEmpty()) {
            return null;
        }
        Vec3d eye = self.getEyePos();
        Vec3d look = self.getRotationVector().normalize();
        Vec3d rayEnd = eye.add(look.multiply(maxRange + 0.8D));
        double maxDistSq = maxRange * maxRange;
        PlayerEntity best = null;
        double bestScore = Double.NEGATIVE_INFINITY;

        for (PlayerEntity other : client.world.getPlayers()) {
            if (other == self || !other.isAlive() || !DownedStateManager.isDowned(other)) {
                continue;
            }
            double distSq = other.squaredDistanceTo(self);
            if (distSq > maxDistSq) {
                continue;
            }

            Box box = other.getBoundingBox().expand(0.45D);
            Optional<Vec3d> rayHit = box.raycast(eye, rayEnd);
            if (box.contains(eye) || rayHit.isPresent()) {
                double dist = rayHit.map(hit -> hit.distanceTo(eye)).orElse(0.0D);
                double score = 2.0D - (dist / Math.max(0.1D, maxRange));
                if (score > bestScore) {
                    bestScore = score;
                    best = other;
                }
                continue;
            }

            Vec3d closest = closestPointOnBox(box, eye);
            Vec3d toTarget = closest.subtract(eye);
            double lenSq = toTarget.lengthSquared();
            double dot = lenSq < 1.0E-5D ? 1.0D : toTarget.multiply(1.0D / Math.sqrt(lenSq)).dotProduct(look);
            double minDot = distSq < 3.0D ? 0.05D : 0.42D;
            if (dot > minDot) {
                double dist = Math.sqrt(distSq);
                double score = dot - (dist / Math.max(0.1D, maxRange * 2.0D));
                if (score > bestScore) {
                    bestScore = score;
                    best = other;
                }
            }
        }
        return best;
    }

    private static Vec3d closestPointOnBox(Box box, Vec3d point) {
        return new Vec3d(
                MathHelper.clamp(point.x, box.minX, box.maxX),
                MathHelper.clamp(point.y, box.minY, box.maxY),
                MathHelper.clamp(point.z, box.minZ, box.maxZ)
        );
    }

    private static float getSmoothBleedTicks(DownedPlayersSyncPayload.Entry entry, float tickDelta) {
        SmoothState s = SMOOTH_STATES.get(entry.playerUuid());
        if (s == null) {
            return entry.ticksRemaining();
        }
        return MathHelper.clamp(MathHelper.lerp(tickDelta, s.prevBleedTicks, s.currBleedTicks), 0.0F, entry.maxTicks());
    }

    private static float getSmoothReviveRatio(DownedPlayersSyncPayload.Entry entry, float tickDelta) {
        SmoothState s = SMOOTH_STATES.get(entry.playerUuid());
        if (s == null) {
            return MathHelper.clamp(entry.reviveTicks() / (float) Math.max(1, entry.maxReviveTicks()), 0.0F, 1.0F);
        }
        return MathHelper.clamp(MathHelper.lerp(tickDelta, s.prevReviveRatio, s.currReviveRatio), 0.0F, 1.0F);
    }

    public static void render(DrawContext context, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null || client.player == null || !client.player.isAlive()) {
            return;
        }
        if (client.options != null && client.options.hudHidden) {
            return;
        }
        PlayerEntity self = client.player;
        TextRenderer tr = client.textRenderer;
        int w = context.getScaledWindowWidth();
        int h = context.getScaledWindowHeight();

        DownedPlayersSyncPayload.Entry selfEntry = DownedStateManager.getClientEntry(self.getUuid());
        if (selfEntry != null) {
            renderSelfDownedHud(context, client, self, tr, w, h, selfEntry, tickDelta);
            return;
        }

        renderTeammateTrackerCards(context, client, self, tr, w, tickDelta);

        PlayerEntity nearTarget = cachedNearTargetUuid != null
                ? client.world.getPlayerByUuid(cachedNearTargetUuid)
                : null;
        if (nearTarget == null) {
            return;
        }
        DownedPlayersSyncPayload.Entry entry = DownedStateManager.getClientEntry(nearTarget.getUuid());
        if (entry == null) {
            return;
        }
        renderCrosshairRevivePrompt(context, tr, w, h, entry, tickDelta);
    }

    private static void renderSelfDownedHud(
            DrawContext context,
            MinecraftClient client,
            PlayerEntity self,
            TextRenderer tr,
            int w,
            int h,
            DownedPlayersSyncPayload.Entry selfEntry,
            float tickDelta
    ) {
        float pulse = 0.5F + 0.5F * MathHelper.sin((client.world.getTime() + tickDelta) * 0.25F);
        int edgeAlphaTop = Math.round(MathHelper.lerp(pulse, 69.0F, 117.0F));
        int edgeAlphaSide = Math.round(MathHelper.lerp(pulse, 56.0F, 96.0F));
        context.fill(0, 0, w, 10, (edgeAlphaTop << 24) | 0x8F121B);
        context.fill(0, h - 10, w, h, (edgeAlphaTop << 24) | 0x8F121B);
        context.fill(0, 10, 8, h - 10, (edgeAlphaSide << 24) | 0x8F121B);
        context.fill(w - 8, 10, w, h - 10, (edgeAlphaSide << 24) | 0x8F121B);

        float bleedTicks = getSmoothBleedTicks(selfEntry, tickDelta);
        float seconds = bleedTicks / 20.0F;
        float bleedPct = MathHelper.clamp(bleedTicks / (float) Math.max(1, selfEntry.maxTicks()), 0.0F, 1.0F);
        float revPct = getSmoothReviveRatio(selfEntry, tickDelta);
        boolean beingRevived = selfEntry.reviveTicks() > 0 || revPct > 0.01F;

        String titleLeft = "DESANGRÁNDOTE";
        String titleRight = String.format(Locale.ROOT, "%.1fs", seconds);
        String bottomText;
        if (beingRevived) {
            int revPctInt = Math.round(revPct * 100.0F);
            String helper = selfEntry.reviverName().isEmpty() ? "Compañero" : selfEntry.reviverName();
            bottomText = "Reanimándote: " + helper + " (" + revPctInt + "%)";
        } else {
            Integer nearestDist = findNearestStandingTeammateMeters(client, self);
            bottomText = nearestDist != null
                    ? ("Compañero a " + nearestDist + "m · Reanimar con Clic Derecho")
                    : "Espera a que un compañero te reanime (Clic Derecho)";
        }

        int headerW = tr.getWidth(titleLeft) + 14 + tr.getWidth(titleRight);
        int maxAllowedW = Math.max(180, w - 20);
        int boxW = Math.min(maxAllowedW, Math.max(216, Math.max(headerW, tr.getWidth(bottomText)) + 28));
        int boxH = 54;
        int bx = (w - boxW) / 2;
        int by = Math.max(24, h / 2 - boxH - 14);

        context.fill(bx, by, bx + boxW, by + boxH, 0xE0140B06);
        context.fill(bx + 1, by + 1, bx + boxW - 1, by + boxH - 1, 0xCC22130B);
        context.drawBorder(bx, by, boxW, boxH, EncyclopediaTheme.SCARLET_MAIN);

        context.drawTextWithShadow(tr, titleLeft, bx + 12, by + 6, EncyclopediaTheme.SCARLET_BRIGHT);
        context.drawTextWithShadow(tr, titleRight, bx + boxW - 12 - tr.getWidth(titleRight), by + 6, EncyclopediaTheme.GOLD_BRIGHT);

        int barX = bx + 12;
        int barW = boxW - 24;
        int bleedBarY = by + 19;
        int bleedFillW = Math.round(barW * bleedPct);
        context.fill(barX, bleedBarY, barX + barW, bleedBarY + 7, 0xFF2B1215);
        if (bleedFillW > 0) {
            context.fill(barX, bleedBarY, barX + bleedFillW, bleedBarY + 7, EncyclopediaTheme.SCARLET_MAIN);
            context.fill(barX, bleedBarY, barX + bleedFillW, bleedBarY + 1, 0x44FFFFFF);
        }
        context.drawBorder(barX, bleedBarY, barW, 7, EncyclopediaTheme.GOLD_DEEP);

        int innerTextMaxW = boxW - 24;
        String fittedBottom = tr.getWidth(bottomText) > innerTextMaxW ? tr.trimToWidth(bottomText, innerTextMaxW) : bottomText;
        context.drawTextWithShadow(
                tr,
                fittedBottom,
                bx + (boxW - tr.getWidth(fittedBottom)) / 2,
                by + 30,
                beingRevived ? EncyclopediaTheme.EMERALD_BRIGHT : EncyclopediaTheme.CREAM_MUTED
        );

        int revBarY = by + 42;
        context.fill(barX, revBarY, barX + barW, revBarY + 6, beingRevived ? 0xFF102B1A : 0xFF1A1412);
        if (revPct > 0.0F) {
            int revFillW = Math.round(barW * revPct);
            context.fill(barX, revBarY, barX + revFillW, revBarY + 6, EncyclopediaTheme.EMERALD_MAIN);
            context.fill(barX, revBarY, barX + revFillW, revBarY + 1, 0x44FFFFFF);
        }
        context.drawBorder(barX, revBarY, barW, 6, beingRevived ? EncyclopediaTheme.EMERALD_DARK : EncyclopediaTheme.PARCHMENT_SHADOW);
    }

    private static void renderCrosshairRevivePrompt(
            DrawContext context,
            TextRenderer tr,
            int w,
            int h,
            DownedPlayersSyncPayload.Entry entry,
            float tickDelta
    ) {
        float bleedTicks = getSmoothBleedTicks(entry, tickDelta);
        float sec = bleedTicks / 20.0F;
        float bleedPct = MathHelper.clamp(bleedTicks / (float) Math.max(1, entry.maxTicks()), 0.0F, 1.0F);
        float revRatio = getSmoothReviveRatio(entry, tickDelta);
        boolean isReviving = entry.reviveTicks() > 0 || revRatio > 0.01F;
        int revPctInt = Math.round(revRatio * 100.0F);

        String leftHeader = isReviving ? ("Levantando a " + entry.playerName()) : ("Reanimar a " + entry.playerName());
        String rightHeader = isReviving ? (revPctInt + "%") : String.format(Locale.ROOT, "%.1fs", sec);
        String subtitle = isReviving
                ? (entry.reviverName().isEmpty() ? "Mantén Clic Derecho..." : ("Por " + entry.reviverName()))
                : "Mantén [Clic Derecho] 3s";

        int headerW = tr.getWidth(leftHeader) + 14 + tr.getWidth(rightHeader);
        int subW = tr.getWidth(subtitle);
        int maxAllowedW = Math.max(180, w - 20);
        int boxW = Math.min(maxAllowedW, Math.max(204, Math.max(headerW, subW) + 28));
        int boxH = 46;
        int bx = (w - boxW) / 2;
        int by = Math.min(h / 2 + 14, h - 106);

        context.fill(bx, by, bx + boxW, by + boxH, 0xDD140B06);
        context.fill(bx + 1, by + 1, bx + boxW - 1, by + boxH - 1, 0xCC22130B);
        context.drawBorder(
                bx, by, boxW, boxH,
                isReviving ? EncyclopediaTheme.EMERALD_MAIN : EncyclopediaTheme.GOLD_MAIN
        );

        context.drawTextWithShadow(
                tr,
                leftHeader,
                bx + 12,
                by + 6,
                isReviving ? EncyclopediaTheme.EMERALD_BRIGHT : EncyclopediaTheme.GOLD_BRIGHT
        );
        context.drawTextWithShadow(
                tr,
                rightHeader,
                bx + boxW - 12 - tr.getWidth(rightHeader),
                by + 6,
                isReviving ? EncyclopediaTheme.EMERALD_BRIGHT : EncyclopediaTheme.SCARLET_BRIGHT
        );
        context.drawTextWithShadow(
                tr,
                subtitle,
                bx + (boxW - subW) / 2,
                by + 18,
                EncyclopediaTheme.CREAM_MUTED
        );

        int barX = bx + 12;
        int barW = boxW - 24;
        int barY = by + 31;
        context.fill(barX, barY, barX + barW, barY + 8, 0xFF22130B);
        if (revRatio > 0.0F) {
            int revFillW = Math.round(barW * revRatio);
            context.fill(barX, barY, barX + revFillW, barY + 8, EncyclopediaTheme.EMERALD_MAIN);
            context.fill(barX, barY, barX + revFillW, barY + 1, 0x55FFFFFF);
        }
        context.drawBorder(barX, barY, barW, 8, EncyclopediaTheme.PARCHMENT_BORDER);

        int bleedStripY = by + 40;
        context.fill(barX, bleedStripY, barX + barW, bleedStripY + 2, 0xFF2B1215);
        int bleedStripW = Math.round(barW * bleedPct);
        if (bleedStripW > 0) {
            context.fill(barX, bleedStripY, barX + bleedStripW, bleedStripY + 2, EncyclopediaTheme.SCARLET_MAIN);
        }
    }

    private static void renderTeammateTrackerCards(
            DrawContext context,
            MinecraftClient client,
            PlayerEntity self,
            TextRenderer tr,
            int screenW,
            float tickDelta
    ) {
        Map<UUID, DownedPlayersSyncPayload.Entry> map = DownedStateManager.getClientDownedMap();
        if (map.isEmpty() || client.world == null) {
            return;
        }
        String currentDim = client.world.getRegistryKey().getValue().toString();
        List<DownedPlayersSyncPayload.Entry> visible = new ArrayList<>();
        for (DownedPlayersSyncPayload.Entry entry : map.values()) {
            if (!entry.playerUuid().equals(self.getUuid()) && currentDim.equals(entry.dimensionId())) {
                visible.add(entry);
            }
        }
        if (visible.isEmpty()) {
            return;
        }
        visible.sort(Comparator.comparingDouble(e -> squaredDistToEntry(self, e)));

        float yawRad = self.getYaw() * MathHelper.RADIANS_PER_DEGREE;
        double fwdX = -MathHelper.sin(yawRad);
        double fwdZ = MathHelper.cos(yawRad);
        double rightX = -MathHelper.cos(yawRad);
        double rightZ = -MathHelper.sin(yawRad);

        int x = 10;
        int y = 12;
        int count = Math.min(MAX_TRACKER_CARDS, visible.size());
        long pulsePhase = (client.world.getTime() / 6L) % 2L;

        for (int i = 0; i < count; i++) {
            DownedPlayersSyncPayload.Entry entry = visible.get(i);
            double dx = entry.x() - self.getX();
            double dy = entry.y() - self.getY();
            double dz = entry.z() - self.getZ();
            int distMeters = (int) Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz));

            double horizSq = dx * dx + dz * dz;
            String arrow = "•";
            if (horizSq > 0.25D) {
                double invH = 1.0D / Math.sqrt(horizSq);
                double nx = dx * invH;
                double nz = dz * invH;
                double fDot = nx * fwdX + nz * fwdZ;
                double rDot = nx * rightX + nz * rightZ;
                double deg = Math.toDegrees(Math.atan2(rDot, fDot));
                int sector = Math.floorMod((int) Math.round(deg / 45.0D), 8);
                arrow = DIRECTION_ARROWS[sector];
            }

            float bleedTicks = getSmoothBleedTicks(entry, tickDelta);
            float sec = bleedTicks / 20.0F;
            float bleedPct = MathHelper.clamp(bleedTicks / (float) Math.max(1, entry.maxTicks()), 0.0F, 1.0F);
            float revRatio = getSmoothReviveRatio(entry, tickDelta);
            boolean isReviving = entry.reviveTicks() > 0 || revRatio > 0.01F;

            String leftTxt = arrow + " " + entry.playerName() + " · " + distMeters + "m";
            String rightTxt = isReviving
                    ? (Math.round(revRatio * 100.0F) + "%")
                    : String.format(Locale.ROOT, "%.0fs", sec);

            int rowW = tr.getWidth(leftTxt) + 12 + tr.getWidth(rightTxt);
            int cardW = Math.min(Math.max(140, screenW - 20), Math.max(158, rowW + 20));
            int cardH = 28;

            int borderCol = isReviving
                    ? EncyclopediaTheme.EMERALD_MAIN
                    : (sec < 10.0F
                    ? (pulsePhase == 0L ? EncyclopediaTheme.SCARLET_BRIGHT : EncyclopediaTheme.GOLD_MAIN)
                    : EncyclopediaTheme.GOLD_DEEP);

            context.fill(x, y, x + cardW, y + cardH, 0xCE140B06);
            context.drawBorder(x, y, cardW, cardH, borderCol);

            context.drawTextWithShadow(
                    tr,
                    leftTxt,
                    x + 8,
                    y + 5,
                    isReviving ? EncyclopediaTheme.EMERALD_BRIGHT : EncyclopediaTheme.CREAM_PRIMARY
            );
            context.drawTextWithShadow(
                    tr,
                    rightTxt,
                    x + cardW - 8 - tr.getWidth(rightTxt),
                    y + 5,
                    isReviving ? EncyclopediaTheme.EMERALD_BRIGHT : EncyclopediaTheme.SCARLET_BRIGHT
            );

            int barX = x + 8;
            int barW = cardW - 16;
            int barY = y + 18;
            context.fill(barX, barY, barX + barW, barY + 5, 0xFF2B1215);
            int bleedW = Math.round(barW * bleedPct);
            if (bleedW > 0) {
                context.fill(barX, barY, barX + bleedW, barY + 5, EncyclopediaTheme.SCARLET_MAIN);
            }
            if (revRatio > 0.0F) {
                context.fill(barX, barY, barX + Math.round(barW * revRatio), barY + 5, EncyclopediaTheme.EMERALD_MAIN);
            }
            y += cardH + 4;
        }
    }

    private static double squaredDistToEntry(PlayerEntity self, DownedPlayersSyncPayload.Entry e) {
        double dx = e.x() - self.getX();
        double dy = e.y() - self.getY();
        double dz = e.z() - self.getZ();
        return dx * dx + dy * dy + dz * dz;
    }

    @Nullable
    private static Integer findNearestStandingTeammateMeters(MinecraftClient client, PlayerEntity self) {
        if (client.world == null) {
            return null;
        }
        double bestSq = Double.MAX_VALUE;
        for (PlayerEntity other : client.world.getPlayers()) {
            if (other == self || !other.isAlive() || other.isSpectator() || DownedStateManager.isDowned(other)) {
                continue;
            }
            double distSq = other.squaredDistanceTo(self);
            if (distSq < bestSq) {
                bestSq = distSq;
            }
        }
        return bestSq < Double.MAX_VALUE ? (int) Math.round(Math.sqrt(bestSq)) : null;
    }
}
