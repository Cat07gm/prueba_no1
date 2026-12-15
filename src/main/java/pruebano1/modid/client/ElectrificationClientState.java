package pruebano1.modid.client;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import pruebano1.modid.ModEffects;
import pruebano1.modid.network.ElectrifiedPlayersSyncPayload;
import pruebano1.modid.world.ElectrificationManager;

import java.util.Iterator;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Estado y VFX en cliente para la electrificación (HUD, bloqueo local y rayos 3D multijugador). */
public final class ElectrificationClientState {

    private static final DustParticleEffect ELECTRIC_CYAN_DUST = new DustParticleEffect(0x00F5FF, 0.85F);
    private static final Random RNG = new Random();

    public static final class ClientEntry {
        final UUID playerUuid;
        int ticksRemaining;
        int maxTicks;
        final int lockedSlot;
        final int seed;

        ClientEntry(UUID playerUuid, int ticksRemaining, int maxTicks, int lockedSlot, int seed) {
            this.playerUuid = playerUuid;
            this.ticksRemaining = ticksRemaining;
            this.maxTicks = Math.max(1, maxTicks);
            this.lockedSlot = MathHelper.clamp(lockedSlot, 0, 8);
            this.seed = seed;
        }
    }

    private static final Map<UUID, ClientEntry> CLIENT_ELECTRIFIED = new ConcurrentHashMap<>();
    private static volatile boolean cachedLocalElectrified = false;
    private static volatile boolean cachedAnyWorldElectrified = false;
    private static long clientAnimTick = 0L;

    private ElectrificationClientState() {
    }

    public static void applyPayload(@Nullable ElectrifiedPlayersSyncPayload payload) {
        CLIENT_ELECTRIFIED.clear();
        if (payload != null && payload.entries() != null) {
            for (ElectrifiedPlayersSyncPayload.Entry e : payload.entries()) {
                if (e.ticksRemaining() > 0) {
                    CLIENT_ELECTRIFIED.put(e.playerUuid(), new ClientEntry(
                            e.playerUuid(),
                            e.ticksRemaining(),
                            e.maxTicks(),
                            e.lockedSlot(),
                            e.seed()
                    ));
                }
            }
        }
        ElectrificationManager.setClientElectrifiedUuids(CLIENT_ELECTRIFIED.keySet());
        refreshFastStateFlags(MinecraftClient.getInstance());
    }

    public static void reset() {
        CLIENT_ELECTRIFIED.clear();
        cachedLocalElectrified = false;
        cachedAnyWorldElectrified = false;
        clientAnimTick = 0L;
        ElectrificationManager.clearClientMirror();
    }

    private static void refreshFastStateFlags(@Nullable MinecraftClient client) {
        if (client == null || client.world == null || client.player == null) {
            cachedLocalElectrified = false;
            cachedAnyWorldElectrified = false;
            return;
        }
        cachedLocalElectrified = isPlayerElectrified(client.player);
        boolean anyWorld = !CLIENT_ELECTRIFIED.isEmpty();
        if (!anyWorld) {
            for (PlayerEntity player : client.world.getPlayers()) {
                if (isPlayerElectrified(player)) {
                    anyWorld = true;
                    break;
                }
            }
        }
        cachedAnyWorldElectrified = anyWorld;
    }

    public static boolean isLocalPlayerElectrified() {
        return cachedLocalElectrified;
    }

    public static boolean isPlayerElectrified(@Nullable PlayerEntity player) {
        if (player == null || !player.isAlive()) {
            return false;
        }
        ClientEntry entry = CLIENT_ELECTRIFIED.get(player.getUuid());
        if (entry != null && entry.ticksRemaining > 0) {
            return true;
        }
        StatusEffectInstance effect = player.getStatusEffect(ModEffects.ELECTRIFICATION);
        return effect != null && effect.getDuration() > 0;
    }

    public static int getLockedSlot(PlayerEntity player) {
        if (player == null) {
            return 0;
        }
        ClientEntry entry = CLIENT_ELECTRIFIED.get(player.getUuid());
        if (entry != null) {
            return entry.lockedSlot;
        }
        return MathHelper.clamp(player.getInventory().selectedSlot, 0, 8);
    }

    public static float getElectrifiedStrength(@Nullable PlayerEntity player, float tickDelta) {
        if (player == null || !player.isAlive()) {
            return 0.0F;
        }
        ClientEntry entry = CLIENT_ELECTRIFIED.get(player.getUuid());
        if (entry != null && entry.ticksRemaining > 0) {
            float rem = Math.max(0.0F, entry.ticksRemaining - tickDelta);
            return rem < 4.0F ? MathHelper.clamp(rem / 4.0F, 0.0F, 1.0F) : 1.0F;
        }
        StatusEffectInstance effect = player.getStatusEffect(ModEffects.ELECTRIFICATION);
        if (effect != null && effect.getDuration() > 0) {
            float rem = Math.max(0.0F, effect.getDuration() - tickDelta);
            return rem < 4.0F ? MathHelper.clamp(rem / 4.0F, 0.0F, 1.0F) : 1.0F;
        }
        return 0.0F;
    }

    public static int getElectrifiedSeed(@Nullable PlayerEntity player) {
        if (player == null) {
            return 0;
        }
        ClientEntry entry = CLIENT_ELECTRIFIED.get(player.getUuid());
        return entry != null ? entry.seed : player.getUuid().hashCode();
    }

    public static float getAnimTime(float tickDelta) {
        return clientAnimTick + tickDelta;
    }

    public static void tick(MinecraftClient client) {
        if (client == null || client.world == null || client.player == null) {
            reset();
            return;
        }
        if (client.isPaused()) {
            return;
        }
        clientAnimTick++;

        Iterator<Map.Entry<UUID, ClientEntry>> it = CLIENT_ELECTRIFIED.entrySet().iterator();
        boolean removedAny = false;
        while (it.hasNext()) {
            ClientEntry e = it.next().getValue();
            if (e.ticksRemaining <= 1) {
                it.remove();
                removedAny = true;
            } else {
                e.ticksRemaining--;
            }
        }
        if (removedAny) {
            ElectrificationManager.setClientElectrifiedUuids(CLIENT_ELECTRIFIED.keySet());
        }
        refreshFastStateFlags(client);

        if (!cachedAnyWorldElectrified) {
            return;
        }

        if (isLocalPlayerElectrified()) {
            client.player.setSprinting(false);
            client.player.stopUsingItem();
            int locked = getLockedSlot(client.player);
            if (client.player.getInventory().selectedSlot != locked) {
                client.player.getInventory().selectedSlot = locked;
            }
        }

        ClientWorld world = client.world;
        for (PlayerEntity player : world.getPlayers()) {
            if (!isPlayerElectrified(player)) {
                continue;
            }
            if (player.squaredDistanceTo(client.player) > 64.0D * 64.0D) {
                continue;
            }
            boolean firstPersonSelf = (player == client.player && client.options.getPerspective().isFirstPerson());
            double spread = firstPersonSelf ? 0.55D : 0.42D;
            double px = player.getX();
            double py = player.getY();
            double pz = player.getZ();

            for (int i = 0; i < 3; i++) {
                double ox = (world.random.nextDouble() - 0.5D) * 2.0D * spread;
                double oy = 0.2D + world.random.nextDouble() * 1.6D;
                double oz = (world.random.nextDouble() - 0.5D) * 2.0D * spread;
                world.addParticle(ParticleTypes.ELECTRIC_SPARK, px + ox, py + oy, pz + oz, 0.0D, 0.04D, 0.0D);
            }
            if ((clientAnimTick & 1L) == 0L) {
                double ox = (world.random.nextDouble() - 0.5D) * 2.0D * spread;
                double oy = 0.25D + world.random.nextDouble() * 1.45D;
                double oz = (world.random.nextDouble() - 0.5D) * 2.0D * spread;
                world.addParticle(ELECTRIC_CYAN_DUST, px + ox, py + oy, pz + oz, 0.0D, 0.02D, 0.0D);
            }
        }
    }

    public static void renderWorld(WorldRenderContext context) {
        if (!cachedAnyWorldElectrified) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null || client.world == null || client.player == null) {
            return;
        }
        MatrixStack matrices = context.matrixStack();
        VertexConsumerProvider consumers = context.consumers();
        Camera camera = context.camera();
        if (matrices == null || consumers == null || camera == null) {
            return;
        }

        float tickDelta = context.tickCounter().getTickDelta(true);
        Vec3d camPos = camera.getPos();
        boolean flushImmediate = consumers instanceof VertexConsumerProvider.Immediate;
        VertexConsumer vc = null;

        for (PlayerEntity player : client.world.getPlayers()) {
            float strength = getElectrifiedStrength(player, tickDelta);
            if (strength <= 0.02F || player.isInvisible()) {
                continue;
            }
            if (player.squaredDistanceTo(client.player) > 64.0D * 64.0D) {
                continue;
            }
            if (player == client.player && client.options.getPerspective().isFirstPerson()) {
                continue;
            }
            if (vc == null) {
                vc = consumers.getBuffer(RenderLayer.getLightning());
            }

            double px = MathHelper.lerp(tickDelta, player.prevX, player.getX());
            double py = MathHelper.lerp(tickDelta, player.prevY, player.getY());
            double pz = MathHelper.lerp(tickDelta, player.prevZ, player.getZ());

            renderWorldArcsAroundPlayer(matrices, vc, camPos, px, py, pz, getElectrifiedSeed(player), strength, tickDelta);
        }

        if (vc != null && flushImmediate) {
            ((VertexConsumerProvider.Immediate) consumers).draw(RenderLayer.getLightning());
        }
    }

    private static void renderWorldArcsAroundPlayer(
            MatrixStack matrices,
            VertexConsumer vc,
            Vec3d camPos,
            double px,
            double py,
            double pz,
            int seed,
            float strength,
            float tickDelta
    ) {
        int step = Math.round((clientAnimTick + tickDelta) * 0.65F);
        RNG.setSeed((long) seed * 6364136223846793005L + (long) step * 1442695040888963407L);

        matrices.push();
        matrices.translate(px - camPos.x, py - camPos.y, pz - camPos.z);
        Matrix4f mat = matrices.peek().getPositionMatrix();

        int outerAlpha = MathHelper.clamp(Math.round(165.0F * strength), 0, 255);
        int coreAlpha = MathHelper.clamp(Math.round(235.0F * strength), 0, 255);

        // 4 arcos helicoidales/quebrados rodeando el cuerpo del jugador
        for (int b = 0; b < 4; b++) {
            float baseAngle = RNG.nextFloat() * (float) (Math.PI * 2.0D);
            float yStart = 0.15F + RNG.nextFloat() * 0.45F;
            float yEnd = 1.35F + RNG.nextFloat() * 0.55F;
            float prevX = MathHelper.cos(baseAngle) * 0.48F;
            float prevY = yStart;
            float prevZ = MathHelper.sin(baseAngle) * 0.48F;

            int segments = 5;
            for (int s = 1; s <= segments; s++) {
                float t = (float) s / (float) segments;
                float ang = baseAngle + t * (1.2F + RNG.nextFloat() * 0.8F) + (RNG.nextFloat() - 0.5F) * 0.75F;
                float r = 0.42F + RNG.nextFloat() * 0.22F;
                float nx = MathHelper.cos(ang) * r;
                float ny = MathHelper.lerp(t, yStart, yEnd) + (RNG.nextFloat() - 0.5F) * 0.14F;
                float nz = MathHelper.sin(ang) * r;

                drawWorldBoltSegment(vc, mat, prevX, prevY, prevZ, nx, ny, nz, 0.032F, 0, 215, 255, outerAlpha);
                drawWorldBoltSegment(vc, mat, prevX, prevY, prevZ, nx, ny, nz, 0.013F, 235, 255, 255, coreAlpha);

                prevX = nx;
                prevY = ny;
                prevZ = nz;
            }
        }

        // Anillo quebrado a la altura de los pies
        int ringSegs = 12;
        float prevRx = 0.55F;
        float prevRz = 0.0F;
        for (int i = 1; i <= ringSegs; i++) {
            float a = (float) (i * Math.PI * 2.0D / ringSegs);
            float r = (i == ringSegs) ? 0.55F : (0.48F + RNG.nextFloat() * 0.22F);
            float rx = MathHelper.cos(a) * r;
            float rz = MathHelper.sin(a) * r;
            float ry0 = 0.08F + RNG.nextFloat() * 0.08F;
            drawWorldBoltSegment(vc, mat, prevRx, ry0, prevRz, rx, ry0, rz, 0.025F, 0, 225, 255, outerAlpha);
            prevRx = rx;
            prevRz = rz;
        }

        matrices.pop();
    }

    public static void drawWorldBoltSegment(
            VertexConsumer vc,
            Matrix4f mat,
            float x0, float y0, float z0,
            float x1, float y1, float z1,
            float halfW,
            int r, int g, int b, int a
    ) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float dz = z1 - z0;
        float lenSq = dx * dx + dy * dy + dz * dz;
        if (lenSq < 1.0E-6F) {
            return;
        }
        // Primer vector perpendicular a (dx, dy, dz)
        float px = -dz;
        float py = 0.0F;
        float pz = dx;
        float pLenSq = px * px + pz * pz;
        if (pLenSq < 1.0E-5F) {
            px = 1.0F;
            py = 0.0F;
            pz = 0.0F;
        } else {
            float inv = 1.0F / MathHelper.sqrt(pLenSq);
            px *= inv;
            pz *= inv;
        }

        // Segundo vector perpendicular (cruzado) para visibilidad desde cualquier ángulo
        float invDir = 1.0F / MathHelper.sqrt(lenSq);
        float ux = dx * invDir;
        float uy = dy * invDir;
        float uz = dz * invDir;
        float qx = uy * pz - uz * py;
        float qy = uz * px - ux * pz;
        float qz = ux * py - uy * px;

        emitQuadDouble(vc, mat,
                x0 - px * halfW, y0 - py * halfW, z0 - pz * halfW,
                x0 + px * halfW, y0 + py * halfW, z0 + pz * halfW,
                x1 + px * halfW, y1 + py * halfW, z1 + pz * halfW,
                x1 - px * halfW, y1 - py * halfW, z1 - pz * halfW,
                r, g, b, a);

        emitQuadDouble(vc, mat,
                x0 - qx * halfW, y0 - qy * halfW, z0 - qz * halfW,
                x0 + qx * halfW, y0 + qy * halfW, z0 + qz * halfW,
                x1 + qx * halfW, y1 + qy * halfW, z1 + qz * halfW,
                x1 - qx * halfW, y1 - qy * halfW, z1 - qz * halfW,
                r, g, b, a);
    }

    private static void emitQuadDouble(
            VertexConsumer vc,
            Matrix4f mat,
            float ax, float ay, float az,
            float bx, float by, float bz,
            float cx, float cy, float cz,
            float dx, float dy, float dz,
            int r, int g, int b, int a
    ) {
        int outA = a >= 255 ? 255 : Math.min(255, a + ((a * (255 - a) + 127) / 255));
        vc.vertex(mat, ax, ay, az).color(r, g, b, outA);
        vc.vertex(mat, bx, by, bz).color(r, g, b, outA);
        vc.vertex(mat, cx, cy, cz).color(r, g, b, outA);
        vc.vertex(mat, dx, dy, dz).color(r, g, b, outA);
    }
}
