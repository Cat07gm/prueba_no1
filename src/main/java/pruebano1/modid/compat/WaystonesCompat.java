package pruebano1.modid.compat;

import net.blay09.mods.balm.api.Balm;
import net.blay09.mods.balm.api.event.ConfigLoadedEvent;
import net.blay09.mods.balm.api.event.EventPriority;
import net.blay09.mods.balm.api.event.server.ServerStartingEvent;
import net.blay09.mods.waystones.api.MutableWaystone;
import net.blay09.mods.waystones.api.Waystone;
import net.blay09.mods.waystones.api.WaystoneOrigin;
import net.blay09.mods.waystones.api.WaystoneStyles;
import net.blay09.mods.waystones.api.WaystoneVisibility;
import net.blay09.mods.waystones.api.event.GenerateWaystoneNameEvent;
import net.blay09.mods.waystones.block.WaystoneBlockBase;
import net.blay09.mods.waystones.block.entity.WaystoneBlockEntityBase;
import net.blay09.mods.waystones.config.WaystonesConfig;
import net.blay09.mods.waystones.config.WaystonesConfigData;
import net.blay09.mods.waystones.core.PlayerWaystoneManager;
import net.blay09.mods.waystones.core.WaystoneManagerImpl;
import net.blay09.mods.waystones.core.WaystoneSyncManager;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import pruebano1.modid.Prueba_no1;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

final class WaystonesCompat {

    private static final String VILLAGE_NAME_PREFIX = "Israel ";
    private static volatile MinecraftServer activeServer;

    private static final EnumSet<WaystoneOrigin> RESTRICTED_ORIGINS = EnumSet.of(
            WaystoneOrigin.PLAYER,
            WaystoneOrigin.VILLAGE,
            WaystoneOrigin.WILDERNESS,
            WaystoneOrigin.DUNGEON,
            WaystoneOrigin.UNKNOWN
    );

    private WaystonesCompat() {
    }

    static void register() {
        applyLonTerryConfig();
        try {
            Balm.getEvents().onEvent(ConfigLoadedEvent.class, event -> applyLonTerryConfig(), EventPriority.High);
            Balm.getEvents().onEvent(ServerStartingEvent.class, event -> applyLonTerryConfig(), EventPriority.High);
            Balm.getEvents().onEvent(GenerateWaystoneNameEvent.class, WaystonesCompat::onGenerateWaystoneName, EventPriority.High);
        } catch (Throwable t) {
            Prueba_no1.LOGGER.warn("No se pudieron registrar los eventos Balm de prioridad alta para Waystones.", t);
        }
        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            activeServer = server;
            applyLonTerryConfig();
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            activeServer = server;
            applyLonTerryConfig();
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            if (activeServer == server) {
                activeServer = null;
            }
        });
    }

    private static synchronized void onGenerateWaystoneName(GenerateWaystoneNameEvent event) {
        if (event == null || event.getWaystone() == null || event.getWaystone().getOrigin() != WaystoneOrigin.VILLAGE) {
            return;
        }
        try {
            Set<Integer> usedNumbers = new HashSet<>();
            UUID currentUid = event.getWaystone().getWaystoneUid();
            WaystoneManagerImpl manager = activeServer != null ? WaystoneManagerImpl.get(activeServer) : null;
            if (manager != null) {
                manager.getWaystones().forEach(ws -> {
                    if (ws == null || (currentUid != null && currentUid.equals(ws.getWaystoneUid()))) {
                        return;
                    }
                    String existing = ws.getName() != null ? ws.getName().getString().trim() : "";
                    if (existing.startsWith(VILLAGE_NAME_PREFIX)) {
                        try {
                            int n = Integer.parseInt(existing.substring(VILLAGE_NAME_PREFIX.length()).trim());
                            if (n >= 1) {
                                usedNumbers.add(n);
                            }
                        } catch (NumberFormatException ignored) {
                        }
                    }
                });
            }
            int next = 1;
            while (usedNumbers.contains(next)) {
                next++;
            }
            event.setName(Text.literal(VILLAGE_NAME_PREFIX + next));
        } catch (Throwable t) {
            Prueba_no1.LOGGER.warn("No se pudo asignar el nombre secuencial de aldea al Waystone.", t);
        }
    }

    static void applyLonTerryConfig() {
        try {
            if (Balm.getConfig().getSchema(WaystonesConfigData.class) == null) {
                return;
            }
            WaystonesConfigData current = WaystonesConfig.getActive();
            boolean needsUpdate = current == null
                    || current.worldGen.chunksBetweenWildWaystones != 0
                    || current.worldGen.spawnInVillages != WaystonesConfigData.VillageWaystoneGeneration.FREQUENT
                    || current.teleports.enableCosts
                    || hasXpRequirements(current.teleports.warpRequirements)
                    || !current.general.restrictedWaystones.containsAll(RESTRICTED_ORIGINS);

            if (!needsUpdate) {
                return;
            }

            Balm.getConfig().updateLocalConfig(WaystonesConfigData.class, cfg -> {
                cfg.worldGen.chunksBetweenWildWaystones = 0;
                cfg.worldGen.spawnInVillages = WaystonesConfigData.VillageWaystoneGeneration.FREQUENT;

                // Sin costo de experiencia al teletransportarse entre waystones
                cfg.teleports.enableCosts = false;
                cfg.teleports.warpRequirements = stripXpRequirements(cfg.teleports.warpRequirements);

                // Evitar edición/renombrado de waystones generadas en supervivencia
                Set<WaystoneOrigin> restricted = new LinkedHashSet<>(cfg.general.restrictedWaystones);
                restricted.addAll(RESTRICTED_ORIGINS);
                cfg.general.restrictedWaystones = restricted;
            });

            Prueba_no1.LOGGER.info("Ajustes de Waystones aplicados para Lon Terry: waystones habilitados en aldeas, sin generación salvaje y sin costo de XP.");
        } catch (Throwable t) {
            Prueba_no1.LOGGER.warn("No se pudieron aplicar los ajustes automáticos de Waystones.", t);
        }
    }

    private static boolean hasXpRequirements(List<String> rules) {
        if (rules == null) {
            return false;
        }
        for (String rule : rules) {
            if (isXpRule(rule)) {
                return true;
            }
        }
        return false;
    }

    private static List<String> stripXpRequirements(List<String> rules) {
        List<String> filtered = new ArrayList<>();
        if (rules != null) {
            for (String rule : rules) {
                if (!isXpRule(rule)) {
                    filtered.add(rule);
                }
            }
        }
        return filtered;
    }

    private static boolean isXpRule(String rule) {
        return rule != null && (rule.contains("xp_cost") || rule.contains("level_cost"));
    }

    static boolean ensureSafeZoneEntranceWaystone(
            ServerWorld world,
            BlockPos lowerPos,
            Direction facing,
            String displayName
    ) {
        if (world == null || lowerPos == null) {
            return false;
        }
        try {
            world.getChunk(lowerPos.getX() >> 4, lowerPos.getZ() >> 4);
            BlockPos upperPos = lowerPos.up();
            BlockState existingLower = world.getBlockState(lowerPos);

            if (!(existingLower.getBlock() instanceof WaystoneBlockBase)) {
                Block waystoneBlock = Registries.BLOCK.get(WaystoneStyles.BLACKSTONE.getBlockRegistryName());
                if (!(waystoneBlock instanceof WaystoneBlockBase)) {
                    waystoneBlock = Registries.BLOCK.get(WaystoneStyles.DEFAULT.getBlockRegistryName());
                }
                if (!(waystoneBlock instanceof WaystoneBlockBase)) {
                    return false;
                }

                BlockState baseState = waystoneBlock.getDefaultState()
                        .with(WaystoneBlockBase.FACING, facing)
                        .with(WaystoneBlockBase.ORIGIN, WaystoneOrigin.DUNGEON)
                        .with(WaystoneBlockBase.WATERLOGGED, false);

                world.setBlockState(
                        lowerPos,
                        baseState.with(WaystoneBlockBase.HALF, DoubleBlockHalf.LOWER),
                        Block.NOTIFY_ALL
                );
                world.setBlockState(
                        upperPos,
                        baseState.with(WaystoneBlockBase.HALF, DoubleBlockHalf.UPPER),
                        Block.NOTIFY_ALL
                );
            }

            BlockEntity lowerBe = world.getBlockEntity(lowerPos);
            if (!(lowerBe instanceof WaystoneBlockEntityBase tile)) {
                return false;
            }

            Waystone waystone = tile.getWaystone();
            if (waystone == null || !waystone.isValid()) {
                tile.initializeWaystone(world, null, WaystoneOrigin.DUNGEON);
                waystone = tile.getWaystone();
            }

            if (world.getBlockEntity(upperPos) instanceof WaystoneBlockEntityBase upperTile) {
                upperTile.initializeFromBase(tile);
            }

            if (waystone == null || !waystone.isValid()) {
                return false;
            }

            if (waystone instanceof MutableWaystone mutable) {
                mutable.setName(Text.literal(displayName));
                mutable.setVisibility(WaystoneVisibility.ACTIVATION);
            }

            WaystoneManagerImpl.get(world.getServer()).updateWaystone(waystone);
            WaystoneSyncManager.sendWaystoneUpdateToAll(world.getServer(), waystone);
            tile.markDirty();
            return true;
        } catch (Throwable t) {
            Prueba_no1.LOGGER.warn("No se pudo colocar el Waystone de zona segura '{}' en {}.", displayName, lowerPos, t);
            return false;
        }
    }

    static void syncTeamActivatedWaystones(MinecraftServer server) {
        if (server == null) {
            return;
        }
        try {
            List<ServerPlayerEntity> players = server.getPlayerManager().getPlayerList();
            if (players.size() < 2) {
                return;
            }
            Set<Waystone> teamKnown = new LinkedHashSet<>();
            for (ServerPlayerEntity p : players) {
                if (!p.isSpectator()) {
                    teamKnown.addAll(PlayerWaystoneManager.getActivatedWaystones(p));
                }
            }
            if (teamKnown.isEmpty()) {
                return;
            }
            for (ServerPlayerEntity p : players) {
                if (p.isSpectator()) {
                    continue;
                }
                boolean addedAny = false;
                for (Waystone ws : teamKnown) {
                    if (ws != null && ws.isValid() && !PlayerWaystoneManager.isWaystoneActivated(p, ws)) {
                        PlayerWaystoneManager.activateWaystone(p, ws);
                        addedAny = true;
                    }
                }
                if (addedAny) {
                    WaystoneSyncManager.sendActivatedWaystones(p);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    static boolean isWaystoneBlock(Block block) {
        return block instanceof WaystoneBlockBase;
    }

    static boolean isUnbreakableWaystone(World world, BlockPos pos) {
        if (world == null || pos == null) {
            return false;
        }
        BlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof WaystoneBlockBase)) {
            return false;
        }
        return state.get(WaystoneBlockBase.ORIGIN) != WaystoneOrigin.PLAYER;
    }
}
