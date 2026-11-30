package pruebano1.modid.world;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Difficulty;
import pruebano1.modid.entity.ActiveBossTracker;
import pruebano1.modid.entity.BetitoEntity;
import pruebano1.modid.entity.CisternaHoodedEntity;
import pruebano1.modid.entity.DamaDelAbismoEntity;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.entity.NinaFutbolistaEntity;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Orquesta los encuentros activos dentro de "La Cisterna":
 * 1. Spawneo único del mini-jefe "La Niña Fubolita" en la cancha si la tapa aún no se revela.
 * 2. Spawneo único en estado dormido del jefe final "Dama del Abismo" en el fondo inundado.
 * 3. Recuperación anti-softlock si el Pergamino del Abismo se perdió antes de despertar a Dama del Abismo.
 * 4. Patrullas escasas de encapuchados en el bosque exterior (escaladas según jugadores conectados),
 *    con aparición muy poco probable de Betito y La gran buscadora.
 * 5. Hordas progresivas por nivel vertical al descender por la espiral, escaladas por jugadores conectados,
 *    con aparición rara de Betito en niveles medios y garantizada en los últimos niveles profundos.
 */
public final class CisternaHordeManager {

    private static final int[] HORDE_COUNTS = {6, 7, 9, 11, 13, 15, 17, 19, 22};
    private static final Set<Integer> TRIGGERED_TIERS = new HashSet<>();
    private static int surfacePatrolTick = 0;
    private static int pitchRespawnTick = 0;

    private CisternaHordeManager() {
    }

    public static void clearServerCaches() {
        TRIGGERED_TIERS.clear();
        surfacePatrolTick = 0;
        pitchRespawnTick = 0;
    }

    public static void onNoPlayersInside() {
        TRIGGERED_TIERS.clear();
        pitchRespawnTick = 0;
    }

    public static void tick(
            MinecraftServer server,
            CisternaStructure.CisternaAnchor anchor,
            CisternaWorldState cState,
            List<ServerPlayerEntity> insidePlayers
    ) {
        ServerWorld overworld = server.getOverworld();
        if (overworld == null || anchor == null) {
            return;
        }

        if (insidePlayers == null || insidePlayers.isEmpty()) {
            onNoPlayersInside();
            return;
        }

        // 1. Mantener a "Dama del Abismo" dormida en el fondo si la cisterna aún no ha sido conquistada
        DungeonProgressionState prog = DungeonProgressionState.get(server);
        boolean dungeonDone = prog != null && prog.isDungeonCompleted(DungeonProgressionState.DungeonStage.CISTERNA);
        boolean hasFinalBoss = ActiveBossTracker.hasServerBoss(
                overworld, DamaDelAbismoEntity.class, anchor.finalBossFloorPos(), 150.0D, DamaDelAbismoEntity::isAlive
        );
        if (!dungeonDone && !hasFinalBoss) {
            BlockPos bossPos = anchor.finalBossFloorPos();
            if (overworld.isChunkLoaded(bossPos.getX() >> 4, bossPos.getZ() >> 4)) {
                DamaDelAbismoEntity boss = ModEntities.DAMA_DEL_ABISMO.create(overworld, SpawnReason.STRUCTURE);
                if (boss != null) {
                    boss.prepareDormantAtBottom(
                            overworld,
                            bossPos.getX() + 0.5D,
                            bossPos.getY(),
                            bossPos.getZ() + 0.5D,
                            new BlockPos(anchor.centerX(), anchor.baseY(), anchor.centerZ())
                    );
                    overworld.spawnEntity(boss);
                }
            }
        }

        if (overworld.getDifficulty() == Difficulty.PEACEFUL) {
            return;
        }

        // Si Dama del Abismo está en cinemática o combate activo, pausar hordas externas/espiral
        boolean bossActiveOrCinematic = ActiveBossTracker.hasServerBoss(
                overworld, DamaDelAbismoEntity.class, anchor.finalBossFloorPos(), 180.0D,
                b -> b.isAlive() && (b.isInAnyCinematic() || (b.getTarget() != null && b.getTarget().isAlive()))
        );
        if (bossActiveOrCinematic) {
            return;
        }

        int connectedPlayers = Math.max(1, server.getPlayerManager().getPlayerList().size());

        // 3. Hordas progresivas al bajar por la espiral subterránea (9 niveles desde baseY-14 hasta BOTTOM_Y+14)
        int topCheckY = anchor.baseY() - 14;
        int bottomCheckY = CisternaPiece.BOTTOM_Y + 14;
        int span = Math.max(24, topCheckY - bottomCheckY);

        for (ServerPlayerEntity player : insidePlayers) {
            if (player.isCreative()) {
                continue;
            }
            double horizSq = Math.pow(player.getX() - anchor.centerX(), 2) + Math.pow(player.getZ() - anchor.centerZ(), 2);
            if (horizSq > 44.0D * 44.0D || player.getY() > anchor.baseY() - 6.0D) {
                continue;
            }
            for (int tier = 0; tier < HORDE_COUNTS.length; tier++) {
                int triggerY = topCheckY - (tier * span) / (HORDE_COUNTS.length - 1);
                if (player.getY() <= triggerY && TRIGGERED_TIERS.add(tier)) {
                    spawnSpiralHorde(overworld, anchor, player, tier, connectedPlayers);
                }
            }
        }

        // 4. Patrullas escasas en el bosque de la superficie y jugadoras en la cancha
        surfacePatrolTick++;
        if (surfacePatrolTick >= 4) {
            surfacePatrolTick = 0;
            maintainSurfaceForestPatrols(overworld, anchor, insidePlayers, connectedPlayers);
        }
        maintainSoccerPitchPlayers(overworld, anchor, cState, insidePlayers, connectedPlayers);
    }

    private static int resolveSpiralFloorY(double cx, double cz, int topRampY, int sx, int sz, double refY) {
        double raw = Math.atan2(sz - cz, sx - cx) + (Math.PI / 2.0D);
        if (raw < 0.0D) {
            raw += 2.0D * Math.PI;
        }
        double turnFrac = raw / (2.0D * Math.PI);

        int bestY = Integer.MIN_VALUE;
        double bestDiff = Double.MAX_VALUE;
        for (int k = 0; k <= 18; k++) {
            int candFloor = (int) Math.round(topRampY - (k + turnFrac) * CisternaPiece.SPIRAL_PITCH);
            if (candFloor <= topRampY && candFloor >= CisternaPiece.BOTTOM_Y + 1) {
                double diff = Math.abs((candFloor + 1.0D) - refY);
                if (diff < bestDiff) {
                    bestDiff = diff;
                    bestY = candFloor + 1;
                }
            }
        }
        return bestY != Integer.MIN_VALUE ? bestY : (int) Math.round(refY);
    }

    private static void spawnSpiralHorde(
            ServerWorld world,
            CisternaStructure.CisternaAnchor anchor,
            ServerPlayerEntity triggerPlayer,
            int tier,
            int connectedPlayers
    ) {
        int extraConnected = Math.max(0, connectedPlayers - 1);
        int count = HORDE_COUNTS[tier] + extraConnected * (2 + tier / 2);
        Random rand = world.getRandom();
        double cx = anchor.centerX() + 0.5D;
        double cz = anchor.centerZ() + 0.5D;
        double playerAngle = Math.atan2(triggerPlayer.getZ() - cz, triggerPlayer.getX() - cx);
        int topRampY = CisternaPiece.computeTopRampY(anchor.baseY());

        world.playSound(null, triggerPlayer.getX(), triggerPlayer.getY(), triggerPlayer.getZ(),
                SoundEvents.ENTITY_ELDER_GUARDIAN_AMBIENT, SoundCategory.HOSTILE, 1.4F, 0.72F);
        triggerPlayer.sendMessage(
                Text.literal("[La Cisterna] ").formatted(Formatting.DARK_AQUA)
                        .append(Text.literal("Oleada del nivel " + (tier + 1) + "/" + HORDE_COUNTS.length + " en la espiral")
                                .formatted(Formatting.RED)),
                true
        );

        int spawned = 0;
        for (int i = 0; i < count * 2 && spawned < count; i++) {
            double angleOffset = ((i % 2 == 0) ? 1.0D : -1.0D) * (0.28D + (i * 0.08D));
            double angle = playerAngle + angleOffset;
            double radius = 34.5D + rand.nextDouble() * 4.5D;
            int sx = (int) Math.floor(cx + Math.cos(angle) * radius);
            int sz = (int) Math.floor(cz + Math.sin(angle) * radius);
            int bestY = resolveSpiralFloorY(cx, cz, topRampY, sx, sz, triggerPlayer.getY());

            BlockPos spawnCheckPos = new BlockPos(sx, bestY, sz);
            if (!world.isChunkLoaded(spawnCheckPos)
                    || !world.getBlockState(spawnCheckPos).getCollisionShape(world, spawnCheckPos).isEmpty()) {
                continue;
            }

            EntityType<CisternaHoodedEntity> mobType = pickVariantForTier(rand, tier);
            CisternaHoodedEntity mob = mobType.create(world, SpawnReason.EVENT);
            if (mob != null) {
                mob.refreshPositionAndAngles(sx + 0.5D, bestY, sz + 0.5D, rand.nextFloat() * 360.0F, 0.0F);
                mob.setDepthTier(tier);
                mob.setTarget(triggerPlayer);
                world.spawnEntity(mob);
                world.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, sx + 0.5D, bestY + 0.6D, sz + 0.5D, 8, 0.3D, 0.4D, 0.3D, 0.02D);
                spawned++;
            }
        }

        // Aparición rara de Betito en niveles 3-4 (10%), garantizada desde el nivel 5 en adelante (tiers 4-8)
        int betitosDesired = 0;
        if (tier >= 6) {
            betitosDesired = 1 + (connectedPlayers >= 3 ? 1 : 0);
        } else if (tier >= 4) {
            betitosDesired = (connectedPlayers >= 4) ? 2 : 1;
        } else if (tier >= 2 && rand.nextInt(100) < 10) {
            betitosDesired = 1;
        }

        int betitosSpawned = 0;
        for (int b = 0; b < betitosDesired * 6 && betitosSpawned < betitosDesired; b++) {
            double sideSign = (b % 2 == 0) ? 1.0D : -1.0D;
            double angle = playerAngle + sideSign * (0.42D + b * 0.14D);
            int sx = (int) Math.floor(cx + Math.cos(angle) * 36.5D);
            int sz = (int) Math.floor(cz + Math.sin(angle) * 36.5D);
            int bestY = resolveSpiralFloorY(cx, cz, topRampY, sx, sz, triggerPlayer.getY());

            BlockPos spawnCheckPos = new BlockPos(sx, bestY, sz);
            if (!world.isChunkLoaded(spawnCheckPos)
                    || !world.getBlockState(spawnCheckPos).getCollisionShape(world, spawnCheckPos).isEmpty()
                    || !world.getBlockState(spawnCheckPos.up()).getCollisionShape(world, spawnCheckPos.up()).isEmpty()) {
                continue;
            }

            BetitoEntity betito = ModEntities.BETITO.create(world, SpawnReason.EVENT);
            if (betito != null) {
                betito.refreshPositionAndAngles(sx + 0.5D, bestY, sz + 0.5D, rand.nextFloat() * 360.0F, 0.0F);
                betito.setDepthTier(tier);
                betito.setTarget(triggerPlayer);
                world.spawnEntity(betito);
                world.spawnParticles(ParticleTypes.ITEM_SLIME, sx + 0.5D, bestY + 1.0D, sz + 0.5D, 18, 0.5D, 0.6D, 0.5D, 0.05D);
                world.playSound(null, sx + 0.5D, bestY, sz + 0.5D,
                        SoundEvents.ENTITY_RAVAGER_AMBIENT, SoundCategory.HOSTILE, 1.4F, 0.55F);
                betitosSpawned++;
            }
        }
    }

    private static EntityType<CisternaHoodedEntity> pickVariantForTier(Random rand, int tier) {
        int roll = rand.nextInt(100);
        if (tier >= 2 && roll < 14 + tier * 2) {
            return ModEntities.CISTERNA_HOODED_BLOATED;
        }
        if (roll < 36) {
            return ModEntities.FEMINISTA;
        }
        if (roll < 58) {
            return ModEntities.CISTERNA_HOODED_SIGN;
        }
        if (roll < 80) {
            return ModEntities.CISTERNA_HOODED_GAS;
        }
        return ModEntities.CISTERNA_HOODED_MOLOTOV;
    }

    private static void maintainSurfaceForestPatrols(
            ServerWorld world,
            CisternaStructure.CisternaAnchor anchor,
            List<ServerPlayerEntity> players,
            int connectedPlayers
    ) {
        int maxSurface = 6 + Math.max(0, connectedPlayers - 1) * 2;
        Box forestBox = new Box(
                anchor.centerX() - CisternaPiece.ESTATE_RADIUS,
                anchor.baseY() - 2,
                anchor.centerZ() - CisternaPiece.ESTATE_RADIUS,
                anchor.centerX() + CisternaPiece.ESTATE_RADIUS,
                anchor.baseY() + 18,
                anchor.centerZ() + CisternaPiece.ESTATE_RADIUS
        );
        List<CisternaHoodedEntity> hoodedInForest = world.getEntitiesByClass(
                CisternaHoodedEntity.class, forestBox, CisternaHoodedEntity::isAlive
        );
        List<BetitoEntity> betitosInForest = world.getEntitiesByClass(
                BetitoEntity.class, forestBox, BetitoEntity::isAlive
        );
        int surfaceBetitos = betitosInForest.size();
        int surfaceBloated = 0;
        for (CisternaHoodedEntity h : hoodedInForest) {
            if (h.getVariant() == CisternaHoodedEntity.Variant.BLOATED_BOMBER) {
                surfaceBloated++;
            }
        }
        int current = hoodedInForest.size() + surfaceBetitos;
        if (current >= maxSurface) {
            return;
        }

        Random rand = world.getRandom();
        for (int attempt = 0; attempt < maxSurface + 8 && current < maxSurface; attempt++) {
            double a = rand.nextDouble() * (Math.PI * 2.0D);
            double r = 42.0D + rand.nextDouble() * 54.0D;
            int sx = (int) Math.floor(anchor.centerX() + Math.cos(a) * r);
            int sz = (int) Math.floor(anchor.centerZ() + Math.sin(a) * r);
            if (!isValidForestPatrolColumn(anchor, sx, sz)) {
                continue;
            }

            int roll = rand.nextInt(100);
            if (surfaceBetitos < 1 && roll < 4) {
                BetitoEntity betito = ModEntities.BETITO.create(world, SpawnReason.NATURAL);
                if (betito != null && tryPlaceForestEntity(world, betito, anchor, sx, sz, players, 18.0D * 18.0D, rand)) {
                    betito.setDepthTier(0);
                    world.spawnEntity(betito);
                    surfaceBetitos++;
                    current++;
                    continue;
                }
            } else if (surfaceBloated < 1 && roll >= 4 && roll < 8) {
                CisternaHoodedEntity bloated = ModEntities.CISTERNA_HOODED_BLOATED.create(world, SpawnReason.NATURAL);
                if (bloated != null && tryPlaceForestEntity(world, bloated, anchor, sx, sz, players, 18.0D * 18.0D, rand)) {
                    bloated.setDepthTier(0);
                    world.spawnEntity(bloated);
                    surfaceBloated++;
                    current++;
                    continue;
                }
            }

            int pick = rand.nextInt(4);
            EntityType<CisternaHoodedEntity> type = switch (pick) {
                case 0 -> ModEntities.FEMINISTA;
                case 1 -> ModEntities.CISTERNA_HOODED_SIGN;
                case 2 -> ModEntities.CISTERNA_HOODED_GAS;
                default -> ModEntities.CISTERNA_HOODED_MOLOTOV;
            };
            CisternaHoodedEntity mob = type.create(world, SpawnReason.NATURAL);
            if (mob != null && tryPlaceForestEntity(world, mob, anchor, sx, sz, players, 15.0D * 15.0D, rand)) {
                mob.setDepthTier(0);
                world.spawnEntity(mob);
                current++;
            }
        }
    }

    private static boolean isValidForestPatrolColumn(CisternaStructure.CisternaAnchor anchor, int sx, int sz) {
        int dx = sx - anchor.centerX();
        int dz = sz - anchor.centerZ();
        if (Math.abs(dx) > CisternaPiece.FLAT_BOX_HALF || Math.abs(dz) > CisternaPiece.FLAT_BOX_HALF) {
            return false;
        }
        if (Math.abs(dx) <= 50 && Math.abs(dz) <= 36) {
            return false; // No en la cancha ni gradas
        }
        if (dx >= -58 && dx <= -50 && Math.abs(dz) <= 5) {
            return false; // No dentro de la caseta de bombeo
        }
        if (Math.abs(dx + 5) <= 3 && Math.abs(dz - 38) <= 3) {
            return false; // No sobre el plinto del Waystone de entrada
        }
        return true;
    }

    private static boolean tryPlaceForestEntity(
            ServerWorld world,
            MobEntity entity,
            CisternaStructure.CisternaAnchor anchor,
            int baseSx,
            int baseSz,
            List<ServerPlayerEntity> players,
            double minPlayerDistSq,
            Random rand
    ) {
        int[][] offsets = {{0, 0}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}, {3, 2}, {-3, -2}};
        for (int[] off : offsets) {
            int cx = baseSx + off[0];
            int cz = baseSz + off[1];
            if (!isValidForestPatrolColumn(anchor, cx, cz)) {
                continue;
            }
            BlockPos pos = new BlockPos(cx, anchor.baseY() + 1, cz);
            if (!world.isChunkLoaded(pos) || !world.getBlockState(pos.down()).isSolidBlock(world, pos.down())) {
                continue;
            }
            boolean tooClose = false;
            for (PlayerEntity p : players) {
                if (p.squaredDistanceTo(cx + 0.5D, pos.getY(), cz + 0.5D) < minPlayerDistSq) {
                    tooClose = true;
                    break;
                }
            }
            if (tooClose) {
                continue;
            }
            entity.refreshPositionAndAngles(cx + 0.5D, pos.getY(), cz + 0.5D, rand.nextFloat() * 360.0F, 0.0F);
            if (world.isSpaceEmpty(entity)) {
                return true;
            }
        }
        return false;
    }

    private static void maintainSoccerPitchPlayers(
            ServerWorld world,
            CisternaStructure.CisternaAnchor anchor,
            CisternaWorldState cState,
            List<ServerPlayerEntity> players,
            int connectedPlayers
    ) {
        if (cState.isHatchOpened()) {
            return;
        }
        BlockPos fieldCenter = anchor.fieldCenterPos();
        if (!world.isChunkLoaded(fieldCenter.getX() >> 4, fieldCenter.getZ() >> 4)) {
            return;
        }

        Box pitchBox = new Box(
                anchor.centerX() - 45.0D,
                anchor.baseY() - 2.0D,
                anchor.centerZ() - 29.0D,
                anchor.centerX() + 45.0D,
                anchor.baseY() + 12.0D,
                anchor.centerZ() + 29.0D
        );
        int targetCount = Math.min(12, 6 + Math.max(0, connectedPlayers - 1) * 2);
        int current = world.getEntitiesByClass(NinaFutbolistaEntity.class, pitchBox, NinaFutbolistaEntity::isAlive).size();
        if (current >= targetCount) {
            pitchRespawnTick = 0;
            return;
        }

        boolean initialBurst = (current == 0);
        if (!initialBurst) {
            pitchRespawnTick++;
            if (pitchRespawnTick < 10) {
                return;
            }
        }
        pitchRespawnTick = 0;

        Random rand = world.getRandom();
        for (int attempt = 0; attempt < 36 && current < targetCount; attempt++) {
            boolean eastSide = (current % 2 == 0);
            int dx = eastSide ? (6 + rand.nextInt(31)) : -(6 + rand.nextInt(31));
            int dz = rand.nextInt(43) - 21;
            if (Math.abs(dx) <= 4 && Math.abs(dz) <= 4) {
                continue;
            }

            BlockPos pos = new BlockPos(anchor.centerX() + dx, anchor.baseY() + 1, anchor.centerZ() + dz);
            if (!world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4)
                    || !world.getBlockState(pos.down()).isSolidBlock(world, pos.down())) {
                continue;
            }
            if (!world.getBlockState(pos).getCollisionShape(world, pos).isEmpty()
                    || !world.getBlockState(pos.up()).getCollisionShape(world, pos.up()).isEmpty()) {
                continue;
            }

            if (!initialBurst) {
                boolean tooClose = false;
                for (PlayerEntity p : players) {
                    if (p.squaredDistanceTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D) < 12.0D * 12.0D) {
                        tooClose = true;
                        break;
                    }
                }
                if (tooClose) {
                    continue;
                }
            }

            NinaFutbolistaEntity playerMob = ModEntities.NINA_FUTBOLISTA.create(world, SpawnReason.NATURAL);
            if (playerMob != null) {
                playerMob.refreshPositionAndAngles(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D,
                        rand.nextFloat() * 360.0F, 0.0F);
                world.spawnEntity(playerMob);
                current++;
            }
        }
    }
}
