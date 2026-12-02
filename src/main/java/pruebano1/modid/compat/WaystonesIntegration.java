package pruebano1.modid.compat;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import pruebano1.modid.world.DrafteaCasinoManager;

/** Módulo principal e implementación del sistema. */
public final class WaystonesIntegration {

    public static final String MOD_ID = "waystones";
    private static final boolean LOADED = FabricLoader.getInstance().isModLoaded(MOD_ID);

    private WaystonesIntegration() {
    }

    public static boolean isLoaded() {
        return LOADED;
    }

    public static void registerIfLoaded() {
        if (isLoaded()) {
            WaystonesCompat.register();
        }
    }

    public static boolean ensureCasinoEntranceWaystone(ServerWorld world, DrafteaCasinoManager.CasinoAnchor anchor) {
        if (!isLoaded() || world == null || anchor == null) {
            return false;
        }
        // Sección auxiliar
        BlockPos waystonePos = new BlockPos(anchor.centerX(), anchor.baseY() + 1, anchor.centerZ() + 32);
        return WaystonesCompat.ensureSafeZoneEntranceWaystone(
                world,
                waystonePos,
                Direction.SOUTH,
                "Draftea Tony Diaz"
        );
    }

    public static boolean ensureSafeZoneEntranceWaystone(
            ServerWorld world,
            BlockPos lowerPos,
            Direction facing,
            String displayName
    ) {
        if (!isLoaded()) {
            return false;
        }
        return WaystonesCompat.ensureSafeZoneEntranceWaystone(world, lowerPos, facing, displayName);
    }

    public static boolean isWaystoneBlock(Block block) {
        return isLoaded() && WaystonesCompat.isWaystoneBlock(block);
    }

    public static boolean isUnbreakableWaystone(World world, BlockPos pos) {
        return isLoaded() && WaystonesCompat.isUnbreakableWaystone(world, pos);
    }

    public static void syncTeamActivatedWaystones(net.minecraft.server.MinecraftServer server) {
        if (isLoaded()) {
            WaystonesCompat.syncTeamActivatedWaystones(server);
        }
    }
}
