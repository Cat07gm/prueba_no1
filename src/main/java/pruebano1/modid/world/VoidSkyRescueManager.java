package pruebano1.modid.world;

import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.border.WorldBorder;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mecánica global del mundo: cualquier jugador que caiga al vacío en cualquier dimensión
 * reaparece automáticamente cayendo desde lo alto del cielo del Overworld.
 */
public final class VoidSkyRescueManager {

    public static final double VOID_RESCUE_DEPTH_BELOW_BOTTOM = 32.0D;
    private static final double CISTERNA_PRIORITY_DEPTH = 56.0D;
    private static final double SKY_OFFSET_ABOVE_TOP_Y = 24.0D;
    private static final long RESCUE_COOLDOWN_TICKS = 20L;
    private static final Map<UUID, Long> LAST_RESCUE_TICK = new ConcurrentHashMap<>();

    private VoidSkyRescueManager() {
    }

    public static void clearAll() {
        LAST_RESCUE_TICK.clear();
    }

    /**
     * Revisa cada tick a todos los jugadores vivos (no espectadores) y rescata a quienes caen al vacío.
     */
    public static void tickServer(MinecraftServer server) {
        if (server == null) {
            return;
        }
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (player == null || !player.isAlive() || player.isSpectator()) {
                continue;
            }
            ServerWorld world = player.getServerWorld();
            if (world == null) {
                continue;
            }
            if (player.getY() >= world.getBottomY() - VOID_RESCUE_DEPTH_BELOW_BOTTOM) {
                continue;
            }
            // Dentro de La Cisterna se respeta primero el rescate local a la entrada de la dungeon (-8 bloques).
            if (world.getRegistryKey() == World.OVERWORLD
                    && player.getY() >= world.getBottomY() - CISTERNA_PRIORITY_DEPTH
                    && CisternaStructure.isPosInCisterna(world, player.getBlockPos())
                    && CisternaStructure.getOrResolveUniqueAnchor(world) != null) {
                continue;
            }
            rescueToOverworldSky(player);
        }
    }

    /**
     * Teletransporta naturalmente al jugador desde el vacío hacia lo alto del cielo del Overworld.
     */
    public static boolean rescueToOverworldSky(ServerPlayerEntity player) {
        if (player == null || !player.isAlive() || player.isSpectator() || player.getServer() == null) {
            return false;
        }
        ServerWorld overworld = player.getServer().getOverworld();
        if (overworld == null) {
            return false;
        }

        long now = overworld.getTime();
        Long last = LAST_RESCUE_TICK.get(player.getUuid());
        if (last != null && now >= last && now - last < RESCUE_COOLDOWN_TICKS) {
            return true;
        }
        LAST_RESCUE_TICK.put(player.getUuid(), now);

        ServerWorld fromWorld = player.getServerWorld();
        double overworldScale = Math.max(1.0E-4D, overworld.getDimension().coordinateScale());
        double scale = fromWorld.getDimension().coordinateScale() / overworldScale;
        double rawX = player.getX() * scale;
        double rawZ = player.getZ() * scale;

        WorldBorder border = overworld.getWorldBorder();
        double minX = Math.max(-29999872.0D, border.getBoundWest());
        double maxX = Math.min(29999872.0D, border.getBoundEast());
        double minZ = Math.max(-29999872.0D, border.getBoundNorth());
        double maxZ = Math.min(29999872.0D, border.getBoundSouth());

        double safeX = maxX - minX > 4.0D
                ? MathHelper.clamp(rawX, minX + 2.0D, maxX - 2.0D)
                : MathHelper.clamp(rawX, -29999872.0D, 29999872.0D);
        double safeZ = maxZ - minZ > 4.0D
                ? MathHelper.clamp(rawZ, minZ + 2.0D, maxZ - 2.0D)
                : MathHelper.clamp(rawZ, -29999872.0D, 29999872.0D);
        double skyY = overworld.getTopYInclusive() + SKY_OFFSET_ABOVE_TOP_Y;

        Vec3d prevVel = player.getVelocity();
        double keepVx = MathHelper.clamp(prevVel.x, -0.8D, 0.8D);
        double keepVz = MathHelper.clamp(prevVel.z, -0.8D, 0.8D);
        double startVy = MathHelper.clamp(prevVel.y, -0.8D, -0.1D);

        player.stopRiding();
        player.fallDistance = 0.0F;
        player.teleport(overworld, safeX, skyY, safeZ, Set.of(), player.getYaw(), player.getPitch(), true);
        // Reiniciar distancia de caída tras cambiar de dimensión para comenzar la caída natural desde el cielo.
        player.onLanding();
        player.fallDistance = 0.0F;
        player.setVelocity(keepVx, startVy, keepVz);
        player.velocityModified = true;

        overworld.playSound(null, safeX, skyY, safeZ, SoundEvents.ENTITY_ENDERMAN_TELEPORT, SoundCategory.PLAYERS, 0.65F, 1.15F);
        overworld.spawnParticles(ParticleTypes.CLOUD, safeX, skyY, safeZ, 20, 0.7D, 0.5D, 0.7D, 0.03D);
        return true;
    }
}
