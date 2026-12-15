package pruebano1.modid.world;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.EndermanEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.ModSounds;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;
import pruebano1.modid.world.StoryProgressionState.StoryStep;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class StoryActInterludeManager {

    private static final String BREACH_WAVE_TAG = "prueba_no1_breach_wave";
    private static final String CHROMIC_STORM_TAG = "prueba_no1_chromic_storm";
    private static final int REQUIRED_BREACHES = 4;
    private static final int REQUIRED_CHROMIC_STRIKES = 3;

    private record BreachKey(RegistryKey<World> dim, BlockPos pos) {}

    private static final class ActiveBreach {
        final RegistryKey<World> dim;
        final BlockPos pos;
        final List<UUID> waveEntityUuids = new ArrayList<>();
        final long startedTick;

        ActiveBreach(RegistryKey<World> dim, BlockPos pos, long startedTick) {
            this.dim = dim;
            this.pos = pos;
            this.startedTick = startedTick;
        }
    }

    private static final class ActiveChromicStorm {
        final RegistryKey<World> dim;
        final BlockPos centerPos;
        final long expiresTick;
        final List<UUID> mobUuids = new ArrayList<>();

        ActiveChromicStorm(RegistryKey<World> dim, BlockPos centerPos, long expiresTick) {
            this.dim = dim;
            this.centerPos = centerPos;
            this.expiresTick = expiresTick;
        }
    }

    private static final Map<BreachKey, ActiveBreach> ACTIVE_BREACHES = new ConcurrentHashMap<>();
    private static final Map<BreachKey, Long> LIGHTNING_COOLDOWNS = new ConcurrentHashMap<>();
    private static final List<ActiveChromicStorm> ACTIVE_CHROMIC_STORMS = new java.util.concurrent.CopyOnWriteArrayList<>();

    private StoryActInterludeManager() {
    }

    public static void clearServerCaches() {
        ACTIVE_BREACHES.clear();
        LIGHTNING_COOLDOWNS.clear();
        ACTIVE_CHROMIC_STORMS.clear();
    }

    public static void registerCallbacks() {
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (world.isClient() || hand != Hand.MAIN_HAND) {
                return ActionResult.PASS;
            }
            if (!(world instanceof ServerWorld sw) || !(player instanceof ServerPlayerEntity sp)) {
                return ActionResult.PASS;
            }
            BlockPos pos = hitResult.getBlockPos();
            if (sw.getBlockState(pos).isOf(Blocks.LIGHTNING_ROD)
                    && sp.getStackInHand(hand).isOf(Items.ENDER_PEARL)) {
                return handleLightningRodChromicStrike(sw, pos, sp);
            }
            return ActionResult.PASS;
        });
    }

    private static boolean isFarFromProtectedHubs(ServerWorld world, BlockPos pos, double minRadius) {
        MinecraftServer server = world.getServer();
        if (server == null) {
            return true;
        }
        if (LobbyTowerManager.isProtected(world, pos) || DrafteaCasinoManager.isInSafeZone(world, pos)) {
            return false;
        }
        double minSq = minRadius * minRadius;
        LobbyTowerManager.LobbyAnchor lobby = LobbyTowerManager.getAnchor(server);
        if (lobby != null && !LobbyTowerManager.isDisabled(server)) {
            double dx = (pos.getX() + 0.5D) - lobby.centerX();
            double dz = (pos.getZ() + 0.5D) - lobby.centerZ();
            if (dx * dx + dz * dz < minSq) {
                return false;
            }
        }
        DrafteaCasinoManager.CasinoAnchor casino = DrafteaCasinoManager.getAnchor(server);
        if (casino != null) {
            double dx = (pos.getX() + 0.5D) - casino.centerX();
            double dz = (pos.getZ() + 0.5D) - casino.centerZ();
            if (dx * dx + dz * dz < minSq) {
                return false;
            }
        }
        return true;
    }

    private static boolean isValidBeaconBaseBlock(BlockState state) {
        return state.isOf(ModBlocks.SCARLET_BLOCK);
    }

    private static String formatCardinalDirection(int dx, int dz) {
        String[] dirs = {"Este", "Sureste", "Sur", "Suroeste", "Oeste", "Noroeste", "Norte", "Noreste"};
        double deg = Math.toDegrees(Math.atan2(dz, dx));
        double norm = (deg % 360.0D + 360.0D) % 360.0D;
        int sector = (int) Math.floor((norm + 22.5D) / 45.0D) % 8;
        return dirs[sector];
    }

    public static ActionResult handleBeaconActivation(ServerWorld world, BlockPos pos, ServerPlayerEntity player) {
        MinecraftServer server = world.getServer();
        if (world.getRegistryKey() != World.OVERWORLD) {
            player.sendMessage(Text.literal("La Baliza de Terry solo puede triangular señales en el Overworld.")
                    .formatted(Formatting.RED), true);
            return ActionResult.SUCCESS;
        }
        if (!isFarFromProtectedHubs(world, pos, 80.0D)) {
            player.sendMessage(Text.literal("Estás muy cerca del Lobby o Draftea (aléjate +80 bloques en terreno abierto para triangular).")
                    .formatted(Formatting.YELLOW), false);
            world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.BLOCKS, 1.0F, 0.55F);
            return ActionResult.SUCCESS;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!isValidBeaconBaseBlock(world.getBlockState(pos.add(dx, -1, dz)))) {
                    player.sendMessage(Text.literal("Coloca una base 3x3 de Bloques de Escarlata debajo de la Baliza.")
                            .formatted(Formatting.YELLOW), false);
                    world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.BLOCKS, 1.0F, 0.65F);
                    return ActionResult.SUCCESS;
                }
            }
        }

        world.playSound(null, pos, SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.BLOCKS, 1.4F, 1.15F);
        world.spawnParticles(ParticleTypes.END_ROD, pos.getX() + 0.5D, pos.getY() + 1.2D, pos.getZ() + 0.5D,
                32, 0.45D, 1.4D, 0.45D, 0.06D);
        world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                24, 0.6D, 0.6D, 0.6D, 0.08D);

        StoryProgressionState story = StoryProgressionState.get(server);
        NetanyahuDungeonMapState mapState = NetanyahuDungeonMapState.get(server);
        DungeonProgressionState dungeonProg = DungeonProgressionState.get(server);
        if (story != null && story.getCurrentStep() == StoryStep.BUILD_TERRY_BEACON) {
            story.advancePast(StoryStep.BUILD_TERRY_BEACON);
            if (mapState != null) {
                mapState.unlockStage(DungeonStage.CASA_JOSE_TORRES);
            }
            StoryProgressionState.broadcastToAll(server);
            DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.CASA_JOSE_TORRES);

            NetanyahuDungeonMapState.StageTargetInfo target = NetanyahuDungeonMapState.resolveStageTargetInfo(
                    server, world, pos, DungeonStage.CASA_JOSE_TORRES);
            String diagnostic;
            if (target != null && target.dimension() == World.OVERWORLD) {
                int dx = target.pos().getX() - pos.getX();
                int dz = target.pos().getZ() - pos.getZ();
                diagnostic = "firma térmica congelante detectada hacia el "
                        + formatCardinalDirection(dx, dz)
                        + " — Casa de José Torres";
            } else {
                diagnostic = "firma térmica congelante detectada en la Mansión de Hielo — Casa de José Torres";
            }

            Text msg1 = Text.literal("[Acto II] ").formatted(Formatting.GOLD)
                    .append(Text.literal(player.getName().getString()).formatted(Formatting.AQUA))
                    .append(Text.literal(" activó la Baliza de Terry: interferencia despejada, " + diagnostic + ".").formatted(Formatting.GREEN));
            Text msg2 = Text.literal("[Baliza Terry] ").formatted(Formatting.AQUA)
                    .append(Text.literal("La señal de Etapa II quedó limpia y destrabó el mapa con Netanyahu. Bajen al Casino Draftea con Guardia Tony.").formatted(Formatting.YELLOW));
            for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                sp.sendMessage(msg1, false);
                sp.sendMessage(msg2, false);
                sp.playSoundToPlayer(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.MASTER, 0.9F, 1.1F);
            }
        } else {
            if (mapState != null
                    && !mapState.isStageUnlocked(DungeonStage.CASA_JOSE_TORRES)
                    && (story == null
                    || story.getCurrentStep().ordinal() >= StoryStep.BUILD_TERRY_BEACON.ordinal()
                    || (dungeonProg != null && dungeonProg.isDungeonCompleted(DungeonStage.ISLA_PENSTEIN)))) {
                mapState.unlockStage(DungeonStage.CASA_JOSE_TORRES);
                player.sendMessage(Text.literal("[Baliza Terry] Interferencia de Etapa II despejada: el mapa de la Casa de José Torres ya está disponible con Netanyahu.")
                        .formatted(Formatting.GREEN), false);
            }

            DungeonStage nextStage = dungeonProg != null ? dungeonProg.getNextActiveStage() : null;
            if (nextStage == null) {
                player.sendMessage(Text.literal("Baliza de Terry calibrada: señal limpia, sin anomalías activas del Efecto Terry.")
                        .formatted(Formatting.AQUA), true);
            } else if (nextStage == DungeonStage.ANTI_LON_TERRY) {
                player.sendMessage(Text.literal("Baliza de Terry calibrada · Anomalía principal detectada en El End (Zona Anti).")
                        .formatted(Formatting.LIGHT_PURPLE), true);
            } else {
                NetanyahuDungeonMapState.StageTargetInfo nextTarget = NetanyahuDungeonMapState.resolveStageTargetInfo(
                        server, world, pos, nextStage);
                if (nextTarget != null && nextTarget.dimension() == World.OVERWORLD) {
                    int dx = nextTarget.pos().getX() - pos.getX();
                    int dz = nextTarget.pos().getZ() - pos.getZ();
                    String dir = formatCardinalDirection(dx, dz);
                    player.sendMessage(Text.literal("Baliza de Terry calibrada · Señal activa ("
                                    + nextStage.getDungeonDisplayName() + "): rumbo " + dir + ".")
                            .formatted(Formatting.AQUA), true);
                } else {
                    player.sendMessage(Text.literal("Baliza de Terry calibrada: señal limpia rumbo a las anomalías de Lon Terry.")
                            .formatted(Formatting.AQUA), true);
                }
            }
        }
        return ActionResult.SUCCESS;
    }

    public static ActionResult handleBreachActivation(ServerWorld world, BlockPos pos, ServerPlayerEntity player) {
        if (!isFarFromProtectedHubs(world, pos, 56.0D)) {
            player.sendMessage(Text.literal("No puedes abrir una Brecha Glitch tan cerca del Lobby o de Draftea.")
                    .formatted(Formatting.RED), true);
            return ActionResult.SUCCESS;
        }
        BreachKey key = new BreachKey(world.getRegistryKey(), pos.toImmutable());
        ActiveBreach existing = ACTIVE_BREACHES.get(key);
        if (existing != null) {
            int remaining = countAliveBreachMobs(world, existing);
            if (remaining > 0) {
                player.sendMessage(Text.literal("Brecha Glitch activa: faltan " + remaining + " anomalías por eliminar.")
                        .formatted(Formatting.LIGHT_PURPLE), true);
                return ActionResult.SUCCESS;
            }
            ACTIVE_BREACHES.remove(key);
        }

        ActiveBreach breach = new ActiveBreach(world.getRegistryKey(), pos.toImmutable(), world.getTime());

        int nearbyPlayers = world.getPlayers(p -> !p.isSpectator() && p.isAlive()
                && p.squaredDistanceTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D) <= 48.0D * 48.0D).size();
        int extraPlayers = Math.max(0, nearbyPlayers - 1);
        int count = 5 + world.random.nextInt(3) + 2 * extraPlayers;
        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2.0D * i) / count;
            double sx = pos.getX() + 0.5D + Math.cos(angle) * (4.0D + world.random.nextDouble() * 3.0D);
            double sz = pos.getZ() + 0.5D + Math.sin(angle) * (4.0D + world.random.nextDouble() * 3.0D);
            double sy = pos.getY() + 0.5D;

            HostileEntity mob = switch (i % 4) {
                case 0 -> EntityType.VINDICATOR.create(world, SpawnReason.EVENT);
                case 1 -> EntityType.PILLAGER.create(world, SpawnReason.EVENT);
                case 2 -> EntityType.WITHER_SKELETON.create(world, SpawnReason.EVENT);
                default -> EntityType.ZOMBIE.create(world, SpawnReason.EVENT);
            };
            if (mob != null) {
                mob.refreshPositionAndAngles(sx, sy, sz, world.random.nextFloat() * 360.0F, 0.0F);
                mob.setPersistent();
                mob.addCommandTag(BREACH_WAVE_TAG);
                mob.setCustomName(Text.literal("Anomalía Glitch").formatted(Formatting.LIGHT_PURPLE));
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 20 * 180, 0, true, false, false));
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 20 * 180, 0, true, false, false));
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 180, 0, true, false, false));
                world.spawnEntity(mob);
                breach.waveEntityUuids.add(mob.getUuid());
            }
        }

        ACTIVE_BREACHES.put(key, breach);
        world.playSound(null, pos, ModSounds.ANTI_GLITCH_WAVE, SoundCategory.HOSTILE, 1.4F, 0.95F);
        world.spawnParticles(ParticleTypes.PORTAL, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D,
                40, 0.8D, 0.9D, 0.8D, 0.25D);
        player.sendMessage(Text.literal("Brecha Glitch abierta. Baja a la oleada corrupta para sellarla.")
                .formatted(Formatting.LIGHT_PURPLE), false);
        return ActionResult.SUCCESS;
    }

    private static int countAliveBreachMobs(ServerWorld world, ActiveBreach breach) {
        int alive = 0;
        for (UUID id : breach.waveEntityUuids) {
            Entity e = world.getEntity(id);
            if (e != null && e.isAlive()) {
                alive++;
            }
        }
        return alive;
    }

    public static ActionResult handleLightningRodChromicStrike(ServerWorld world, BlockPos pos, ServerPlayerEntity player) {
        MinecraftServer server = world.getServer();
        StoryProgressionState story = StoryProgressionState.get(server);
        DungeonProgressionState dungeonProg = DungeonProgressionState.get(server);
        boolean cisternaDone = dungeonProg != null && dungeonProg.isDungeonCompleted(DungeonStage.CISTERNA);

        if (!player.isCreative()) {
            if (!cisternaDone && (story == null || story.getCurrentStep().ordinal() < StoryStep.HARVEST_CHROMIC_LIGHTNING.ordinal())) {
                return ActionResult.PASS;
            }
            if (story != null && story.getCurrentStep().ordinal() >= StoryStep.TALK_PIBBLE_POST_DEBANI.ordinal()
                    && story.getCurrentStep().ordinal() < StoryStep.HARVEST_CHROMIC_LIGHTNING.ordinal()) {
                player.sendMessage(
                        Text.literal("Primero terminen con Pibble, sellen las 4 Brechas Glitch y consulten a Ziox en el Lobby antes de canalizar la Tormenta Crómica.")
                                .formatted(Formatting.YELLOW),
                        true
                );
                return ActionResult.SUCCESS;
            }
        }
        if (world.getRegistryKey() != World.OVERWORLD) {
            player.sendMessage(Text.literal("El Pararrayos de Fulgurita solo puede canalizar tormentas en el Overworld.")
                    .formatted(Formatting.RED), true);
            return ActionResult.SUCCESS;
        }
        if (!world.isSkyVisible(pos.up())) {
            player.sendMessage(Text.literal("El Pararrayos debe estar a cielo abierto para atraer la descarga crómica.")
                    .formatted(Formatting.YELLOW), true);
            world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.BLOCKS, 1.0F, 0.6F);
            return ActionResult.SUCCESS;
        }
        if (!isFarFromProtectedHubs(world, pos, 48.0D)
                || pruebano1.modid.Prueba_no1.isPosInAnyModDungeon(world, pos)
                || WhiteHousePrisonManager.isProtectedPrisonBlock(world, pos)
                || AntiLonTerryDungeonManager.isProtectedBlock(world, pos)) {
            player.sendMessage(Text.literal("Aléjate del Lobby, Draftea y dungeons para canalizar rayos crómicos.")
                    .formatted(Formatting.RED), false);
            world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.BLOCKS, 1.0F, 0.55F);
            return ActionResult.SUCCESS;
        }
        if (ArmandoElOrdenManager.isArmandoNight(world)
                || DesarmandoElDesordenManager.isDesarmandoNight(world)
                || NocheRedsManager.isNocheRedsActive(world)) {
            player.sendMessage(Text.literal("No puedes invocar una Tormenta Crómica durante un evento nocturno especial.")
                    .formatted(Formatting.YELLOW), true);
            world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.BLOCKS, 1.0F, 0.65F);
            return ActionResult.SUCCESS;
        }

        BreachKey key = new BreachKey(world.getRegistryKey(), pos.toImmutable());
        long now = world.getTime();
        long cooldownUntil = LIGHTNING_COOLDOWNS.getOrDefault(key, 0L);
        if (now < cooldownUntil) {
            long secLeft = (cooldownUntil - now + 19L) / 20L;
            player.sendMessage(Text.literal("El Pararrayos recargará su carga estática en " + secLeft + "s.")
                    .formatted(Formatting.AQUA), true);
            return ActionResult.SUCCESS;
        }

        int converted = crystallizeNearbySandToFulgurite(world, pos, 6);
        if (converted <= 0) {
            player.sendMessage(Text.literal("Rodea el Pararrayos con bloques de Arena o Arena Roja para cristalizar Fulgurita Eléctrica.")
                    .formatted(Formatting.YELLOW), false);
            world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.BLOCKS, 1.0F, 0.65F);
            return ActionResult.SUCCESS;
        }

        if (!player.isCreative()) {
            player.getMainHandStack().decrement(1);
        }

        LightningEntity lightning = EntityType.LIGHTNING_BOLT.create(world, SpawnReason.TRIGGERED);
        if (lightning != null) {
            lightning.refreshPositionAfterTeleport(pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D);
            lightning.setCosmetic(true);
            world.spawnEntity(lightning);
        }
        world.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 1.6F, 1.35F);
        world.playSound(null, pos, ModSounds.ANTI_GLITCH_WAVE, SoundCategory.HOSTILE, 1.25F, 1.1F);

        spawnChromicStormWave(world, pos, player);

        LIGHTNING_COOLDOWNS.put(key, now + 200L);
        recordChromicLightningStrike(world, pos);
        return ActionResult.SUCCESS;
    }

    private static int crystallizeNearbySandToFulgurite(ServerWorld world, BlockPos rodPos, int maxBlocks) {
        BlockPos.Mutable mutable = new BlockPos.Mutable();
        int converted = 0;
        for (int dy = -2; dy <= 2 && converted < maxBlocks; dy++) {
            for (int dx = -2; dx <= 2 && converted < maxBlocks; dx++) {
                for (int dz = -2; dz <= 2 && converted < maxBlocks; dz++) {
                    mutable.set(rodPos.getX() + dx, rodPos.getY() + dy, rodPos.getZ() + dz);
                    if (!world.isChunkLoaded(mutable)
                            || DrafteaCasinoManager.isProtectedBlock(world, mutable)
                            || CisternaStructure.isPosInCisterna(world, mutable)
                            || PalacioNacionalStructure.isPosInPalacioNacional(world, mutable)) {
                        continue;
                    }
                    BlockState state = world.getBlockState(mutable);
                    if (state.isOf(Blocks.SAND) || state.isOf(Blocks.RED_SAND)) {
                        BlockPos targetPos = mutable.toImmutable();
                        if (world.setBlockState(targetPos, ModBlocks.FULGURITE_BLOCK.getDefaultState(), 3)) {
                            converted++;
                            world.spawnParticles(
                                    ParticleTypes.ELECTRIC_SPARK,
                                    targetPos.getX() + 0.5D, targetPos.getY() + 0.7D, targetPos.getZ() + 0.5D,
                                    10, 0.35D, 0.35D, 0.35D, 0.08D
                            );
                            world.spawnParticles(
                                    ParticleTypes.END_ROD,
                                    targetPos.getX() + 0.5D, targetPos.getY() + 0.7D, targetPos.getZ() + 0.5D,
                                    5, 0.3D, 0.3D, 0.3D, 0.03D
                            );
                        }
                    }
                }
            }
        }
        return converted;
    }

    public static boolean isElectricStormMob(@Nullable Entity entity) {
        return entity != null && entity.getCommandTags().contains(CHROMIC_STORM_TAG);
    }

    public static boolean hasActiveChromicStormNear(@Nullable ServerWorld world, @Nullable BlockPos pos, double radius) {
        if (world == null || pos == null || ACTIVE_CHROMIC_STORMS.isEmpty()) {
            return false;
        }
        long now = world.getTime();
        double maxSq = radius * radius;
        RegistryKey<World> dim = world.getRegistryKey();
        for (ActiveChromicStorm storm : ACTIVE_CHROMIC_STORMS) {
            if (!storm.dim.equals(dim) || now > storm.expiresTick) {
                continue;
            }
            for (UUID id : storm.mobUuids) {
                Entity mob = world.getEntity(id);
                if (mob != null && mob.isAlive() && mob.squaredDistanceTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D) <= maxSq) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void spawnChromicStormWave(ServerWorld world, BlockPos pos, ServerPlayerEntity player) {
        int nearbyPlayers = world.getPlayers(p -> !p.isSpectator() && p.isAlive()
                && p.squaredDistanceTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D) <= 48.0D * 48.0D).size();
        int extraPlayers = Math.max(0, nearbyPlayers - 1);
        int count = 5 + world.random.nextInt(3) + 2 * extraPlayers;

        ActiveChromicStorm storm = new ActiveChromicStorm(world.getRegistryKey(), pos.toImmutable(), world.getTime() + 20L * 180L);

        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2.0D * i) / count + world.random.nextDouble() * 0.45D;
            double radius = 4.5D + world.random.nextDouble() * 3.0D;
            double sx = pos.getX() + 0.5D + Math.cos(angle) * radius;
            double sz = pos.getZ() + 0.5D + Math.sin(angle) * radius;
            double sy = findSpawnYNear(world, BlockPos.ofFloored(sx, pos.getY(), sz), pos.getY() + 1.0D);

            Entity created = switch (i % 6) {
                case 0, 3 -> EntityType.BREEZE.create(world, SpawnReason.EVENT);
                case 1 -> EntityType.ENDERMAN.create(world, SpawnReason.EVENT);
                case 2 -> EntityType.STRAY.create(world, SpawnReason.EVENT);
                case 4 -> EntityType.VINDICATOR.create(world, SpawnReason.EVENT);
                default -> EntityType.BOGGED.create(world, SpawnReason.EVENT);
            };
            if (created instanceof MobEntity mob) {
                mob.refreshPositionAndAngles(sx, sy, sz, world.random.nextFloat() * 360.0F, 0.0F);
                mob.setPersistent();
                mob.addCommandTag(CHROMIC_STORM_TAG);
                mob.setCustomName(Text.literal("Anomalía Eléctrica").formatted(Formatting.AQUA));
                equipElectricStormMob(mob, player);
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 20 * 180, 0, true, false, false));
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 180, 1, true, false, false));
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 20 * 180, 0, true, false, false));
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 20 * 180, 0, true, false, false));
                mob.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 20 * 180, 0, true, false, false));
                mob.setTarget(player);
                if (world.spawnEntity(mob)) {
                    storm.mobUuids.add(mob.getUuid());
                    world.spawnParticles(
                            ParticleTypes.ELECTRIC_SPARK,
                            sx, sy + 0.9D, sz,
                            12, 0.35D, 0.5D, 0.35D, 0.12D
                    );
                }
            }
        }
        if (!storm.mobUuids.isEmpty()) {
            ACTIVE_CHROMIC_STORMS.add(storm);
        }
    }

    private static double findSpawnYNear(ServerWorld world, BlockPos basePos, double fallbackY) {
        BlockPos.Mutable cursor = new BlockPos.Mutable();
        for (int dy = 3; dy >= -3; dy--) {
            cursor.set(basePos.getX(), basePos.getY() + dy, basePos.getZ());
            if (!world.isChunkLoaded(cursor)) {
                continue;
            }
            if (!world.getBlockState(cursor.down()).getCollisionShape(world, cursor.down()).isEmpty()
                    && world.getBlockState(cursor).getCollisionShape(world, cursor).isEmpty()
                    && world.getBlockState(cursor.up()).getCollisionShape(world, cursor.up()).isEmpty()) {
                return cursor.getY();
            }
        }
        return fallbackY;
    }

    private static void equipElectricStormMob(MobEntity mob, ServerPlayerEntity player) {
        if (mob.getType() == EntityType.STRAY || mob.getType() == EntityType.BOGGED) {
            mob.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            mob.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
        } else if (mob.getType() == EntityType.VINDICATOR) {
            mob.equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
            mob.setEquipmentDropChance(EquipmentSlot.MAINHAND, 0.0F);
        } else if (mob instanceof EndermanEntity enderman) {
            enderman.setAngryAt(player.getUuid());
            enderman.setProvoked();
        }
    }

    public static void onNaturalFulguriteLightning(ServerWorld world, BlockPos rodPos) {
        if (world != null && rodPos != null) {
            recordChromicLightningStrike(world, rodPos);
        }
    }

    private static void recordChromicLightningStrike(ServerWorld world, BlockPos pos) {
        MinecraftServer server = world.getServer();
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null || story.getCurrentStep() != StoryStep.HARVEST_CHROMIC_LIGHTNING) {
            return;
        }
        int strikes = story.incrementChromicLightningStrikes();
        if (strikes >= REQUIRED_CHROMIC_STRIKES) {
            story.advancePast(StoryStep.HARVEST_CHROMIC_LIGHTNING);
            Text doneMsg = Text.literal("[Acto V] ").formatted(Formatting.AQUA)
                    .append(Text.literal("3/3 Descargas Crómicas completadas. Recojan su Fulgurita Eléctrica, minen Astralita en Bruto en el End para forjar Astralita Crómica y llévenla junto con Alas Scarty (o Gancho) a Roque en el Lobby.")
                            .formatted(Formatting.LIGHT_PURPLE));
            for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                sp.sendMessage(doneMsg, false);
                sp.playSoundToPlayer(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.MASTER, 0.9F, 1.1F);
            }
        } else {
            Text progressMsg = Text.literal("[Tormenta Crómica] ").formatted(Formatting.AQUA)
                    .append(Text.literal("Descarga canalizada (" + Math.min(strikes, REQUIRED_CHROMIC_STRIKES) + "/"
                                    + REQUIRED_CHROMIC_STRIKES + "). Pica los Bloques de Fulgurita generados alrededor del Pararrayos.")
                            .formatted(Formatting.YELLOW));
            for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                sp.sendMessage(progressMsg, false);
            }
        }
        StoryProgressionState.broadcastToAll(server);
    }

    public static void tickServer(MinecraftServer server) {
        if (server == null) {
            return;
        }
        tickChromicStorms(server);
        if (ACTIVE_BREACHES.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<BreachKey, ActiveBreach>> it = ACTIVE_BREACHES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BreachKey, ActiveBreach> entry = it.next();
            ActiveBreach breach = entry.getValue();
            ServerWorld world = server.getWorld(breach.dim);
            if (world == null) {
                it.remove();
                continue;
            }
            if (world.getTime() - breach.startedTick < 15L) {
                continue;
            }
            if (!world.isChunkLoaded(breach.pos)) {
                continue;
            }
            int alive = countAliveBreachMobs(world, breach);
            if (alive > 0) {
                if (world.getTime() % 20L == 0L) {
                    world.spawnParticles(ParticleTypes.WITCH,
                            breach.pos.getX() + 0.5D, breach.pos.getY() + 1.2D, breach.pos.getZ() + 0.5D,
                            6, 0.35D, 0.4D, 0.35D, 0.02D);
                }
                continue;
            }

            it.remove();
            if (world.getBlockState(breach.pos).isOf(ModBlocks.BRECHA_GLITCH)) {
                world.setBlockState(breach.pos, Blocks.CRYING_OBSIDIAN.getDefaultState(), Block.NOTIFY_ALL);
            }
            world.playSound(null, breach.pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.BLOCKS, 1.3F, 1.1F);
            world.spawnParticles(ParticleTypes.FIREWORK,
                    breach.pos.getX() + 0.5D, breach.pos.getY() + 1.0D, breach.pos.getZ() + 0.5D,
                    36, 0.7D, 0.8D, 0.7D, 0.12D);

            for (PlayerEntity nearby : world.getPlayers()) {
                if (nearby instanceof ServerPlayerEntity sp && sp.squaredDistanceTo(
                        breach.pos.getX() + 0.5D, breach.pos.getY(), breach.pos.getZ() + 0.5D) <= 48.0D * 48.0D) {
                    ItemStack coins = new ItemStack(ModItem.TONY_COIN, 3);
                    if (!sp.getInventory().insertStack(coins)) {
                        sp.dropItem(coins, false);
                    }
                    ItemStack astral = new ItemStack(ModItem.RAW_ASTRALITA, 2);
                    if (!sp.getInventory().insertStack(astral)) {
                        sp.dropItem(astral, false);
                    }
                }
            }

            StoryProgressionState story = StoryProgressionState.get(server);
            if (story != null) {
                int sealed = story.incrementSealedGlitchBreaches();
                if (sealed >= REQUIRED_BREACHES) {
                    ModAdvancements.grantTeam(server, "story_brechas_selladas");
                }
                if (sealed >= REQUIRED_BREACHES && story.getCurrentStep() == StoryStep.SEAL_GLITCH_BREACHES) {
                    story.advancePast(StoryStep.SEAL_GLITCH_BREACHES);
                    DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.ANTI_LON_TERRY);
                    Text doneMsg = Text.literal("[Acto V] ").formatted(Formatting.LIGHT_PURPLE)
                            .append(Text.literal("Ya sellaron las 4 Brechas Glitch. Vuelvan con Ziox en la azotea del Lobby para analizar la Astralita y la Fulgurita Eléctrica.")
                                    .formatted(Formatting.AQUA));
                    for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                        sp.sendMessage(doneMsg, false);
                    }
                } else {
                    Text progressMsg = Text.literal("[Brecha Glitch] ").formatted(Formatting.LIGHT_PURPLE)
                            .append(Text.literal("Brecha sellada (" + Math.min(sealed, REQUIRED_BREACHES) + "/" + REQUIRED_BREACHES + ").")
                                    .formatted(Formatting.YELLOW));
                    for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                        sp.sendMessage(progressMsg, false);
                    }
                }
                StoryProgressionState.broadcastToAll(server);
            }
        }
    }

    private static void tickChromicStorms(MinecraftServer server) {
        if (ACTIVE_CHROMIC_STORMS.isEmpty() || server.getTicks() % 20 != 0) {
            return;
        }
        Iterator<ActiveChromicStorm> stormIt = ACTIVE_CHROMIC_STORMS.iterator();
        while (stormIt.hasNext()) {
            ActiveChromicStorm storm = stormIt.next();
            ServerWorld world = server.getWorld(storm.dim);
            if (world == null) {
                ACTIVE_CHROMIC_STORMS.remove(storm);
                continue;
            }
            long now = world.getTime();
            boolean expired = now >= storm.expiresTick
                    || ArmandoElOrdenManager.isArmandoNight(world)
                    || DesarmandoElDesordenManager.isDesarmandoNight(world)
                    || NocheRedsManager.isNocheRedsActive(world);

            Iterator<UUID> mobIt = storm.mobUuids.iterator();
            while (mobIt.hasNext()) {
                UUID mobId = mobIt.next();
                Entity entity = world.getEntity(mobId);
                if (entity == null || !entity.isAlive()) {
                    mobIt.remove();
                    continue;
                }
                BlockPos mobPos = entity.getBlockPos();
                boolean inForbiddenArea = LobbyTowerManager.isProtected(world, mobPos)
                        || DrafteaCasinoManager.isInSafeZone(world, mobPos)
                        || DrafteaCasinoManager.isProtectedBlock(world, mobPos)
                        || pruebano1.modid.Prueba_no1.isPosInAnyModDungeon(world, mobPos)
                        || WhiteHousePrisonManager.isProtectedPrisonBlock(world, mobPos)
                        || AntiLonTerryDungeonManager.isProtectedBlock(world, mobPos);
                if (expired || inForbiddenArea) {
                    entity.discard();
                    mobIt.remove();
                }
            }
            if (storm.mobUuids.isEmpty() || expired) {
                ACTIVE_CHROMIC_STORMS.remove(storm);
            }
        }
    }
}
