package pruebano1.modid.world;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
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
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.ModSounds;
import pruebano1.modid.entity.BossScalingHelper;
import pruebano1.modid.entity.CharlieKirkEntity;
import pruebano1.modid.entity.ClaudiaSheinbaumEntity;
import pruebano1.modid.entity.DamaDelAbismoEntity;
import pruebano1.modid.entity.DonaldTrumpEntity;
import pruebano1.modid.entity.JefriPensteinEntity;
import pruebano1.modid.entity.JoseTorresEntity;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;
import pruebano1.modid.world.StoryProgressionState.StoryStep;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Gestión de estado y lógica del sistema. */
public final class StoryActInterludeManager {

    private static final String BREACH_WAVE_TAG = "prueba_no1_breach_wave";
    private static final int REQUIRED_BREACHES = 3;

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

    private static final Map<BreachKey, ActiveBreach> ACTIVE_BREACHES = new ConcurrentHashMap<>();
    private static final Map<BreachKey, Long> ALTAR_COOLDOWNS = new ConcurrentHashMap<>();
    private static final Map<BreachKey, Integer> ALTAR_CYCLE_INDEX = new ConcurrentHashMap<>();

    private StoryActInterludeManager() {
    }

    public static void clearServerCaches() {
        ACTIVE_BREACHES.clear();
        ALTAR_COOLDOWNS.clear();
        ALTAR_CYCLE_INDEX.clear();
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
        Block b = state.getBlock();
        return b == Blocks.IRON_BLOCK
                || b == Blocks.GOLD_BLOCK
                || b == Blocks.EMERALD_BLOCK
                || b == Blocks.DIAMOND_BLOCK
                || b == Blocks.COPPER_BLOCK
                || b == Blocks.WAXED_COPPER_BLOCK
                || b == ModBlocks.SCARLET_BLOCK
                || b == ModBlocks.REFINED_SCARLET_BLOCK
                || b == ModBlocks.ASTRALITA_CROMICA_BLOCK;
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
                    player.sendMessage(Text.literal("Coloca una base 3x3 de bloques metálicos (Hierro, Cobre, Oro, Diamante o Escarlata) debajo de la Baliza.")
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
        if (story != null && story.getCurrentStep() == StoryStep.BUILD_TERRY_BEACON) {
            story.advancePast(StoryStep.BUILD_TERRY_BEACON);
            StoryProgressionState.broadcastToAll(server);
            DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.CASA_JOSE_TORRES);
            Text msg = Text.literal("[Acto II] ").formatted(Formatting.GOLD)
                    .append(Text.literal(player.getName().getString()).formatted(Formatting.AQUA))
                    .append(Text.literal(" activó la Baliza de Terry en terreno abierto. Señal de la Casa de José Torres fijada.").formatted(Formatting.GREEN));
            for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                sp.sendMessage(msg, false);
                sp.playSoundToPlayer(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.MASTER, 0.9F, 1.1F);
            }
        } else {
            player.sendMessage(Text.literal("Baliza de Terry calibrada: señal limpia rumbo a las anomalías de Lon Terry.")
                    .formatted(Formatting.AQUA), true);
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

        int count = 5 + world.random.nextInt(3);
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
        player.sendMessage(Text.literal("¡Brecha Glitch abierta! Elimina la oleada corrupta para sellarla.")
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

    public static ActionResult handleAltarEcosAntiActivation(ServerWorld world, BlockPos pos, ServerPlayerEntity player) {
        if (!isFarFromProtectedHubs(world, pos, 64.0D)) {
            player.sendMessage(Text.literal("Coloca el Altar de Ecos Anti al menos a 64 bloques del Lobby y de Draftea.")
                    .formatted(Formatting.RED), false);
            return ActionResult.SUCCESS;
        }
        BreachKey key = new BreachKey(world.getRegistryKey(), pos.toImmutable());
        long now = world.getTime();
        long cooldownUntil = ALTAR_COOLDOWNS.getOrDefault(key, 0L);
        if (now < cooldownUntil) {
            long secLeft = (cooldownUntil - now + 19L) / 20L;
            player.sendMessage(Text.literal("El Altar de Ecos recargará en " + secLeft + "s.")
                    .formatted(Formatting.DARK_PURPLE), true);
            return ActionResult.SUCCESS;
        }

        List<LivingEntityMarker> nearbyAnti = new ArrayList<>();
        Box box = new Box(pos).expand(48.0D);
        for (Entity e : world.getOtherEntities(player, box)) {
            if (e.isAlive() && AntiLonTerryDungeonManager.isAntiClone(e)) {
                nearbyAnti.add(new LivingEntityMarker(e.getName().getString()));
            }
        }
        if (!nearbyAnti.isEmpty()) {
            player.sendMessage(Text.literal("Ya hay un Eco Anti activo (" + nearbyAnti.get(0).name() + ") cerca del Altar.")
                    .formatted(Formatting.LIGHT_PURPLE), true);
            return ActionResult.SUCCESS;
        }

        MinecraftServer server = world.getServer();
        DungeonProgressionState prog = DungeonProgressionState.get(server);
        String[] cloneIds = {
                "anti_jefri_penstein",
                "anti_jose_torres",
                "anti_charlie_kirk",
                "anti_donald_trump",
                "anti_claudia_sheinbaum",
                "anti_dama_del_abismo"
        };
        int chosenIdx = -1;
        if (prog != null) {
            for (int i = 0; i < cloneIds.length; i++) {
                if (!prog.isMiniBossDefeated(cloneIds[i])) {
                    chosenIdx = i;
                    break;
                }
            }
        }
        if (chosenIdx < 0) {
            int next = ALTAR_CYCLE_INDEX.getOrDefault(key, 0) % cloneIds.length;
            chosenIdx = next;
            ALTAR_CYCLE_INDEX.put(key, next + 1);
        }

        double sx = pos.getX() + 0.5D;
        double sy = pos.getY() + 1.2D;
        double sz = pos.getZ() + 0.5D;
        String spawnedLabel;
        switch (chosenIdx) {
            case 0 -> {
                JefriPensteinEntity clone = ModEntities.JEFRI_PENSTEIN.create(world, SpawnReason.EVENT);
                if (clone != null) {
                    clone.refreshPositionAndAngles(sx, sy, sz, player.getYaw() + 180.0F, 0.0F);
                    clone.setAntiClone(true);
                    world.spawnEntity(clone);
                }
                spawnedLabel = "Anti Jefri Penstein";
            }
            case 1 -> {
                JoseTorresEntity clone = ModEntities.JOSE_TORRES.create(world, SpawnReason.EVENT);
                if (clone != null) {
                    clone.refreshPositionAndAngles(sx, sy, sz, player.getYaw() + 180.0F, 0.0F);
                    clone.setAntiClone(true);
                    world.spawnEntity(clone);
                }
                spawnedLabel = "Anti José Torres";
            }
            case 2 -> {
                CharlieKirkEntity clone = ModEntities.CHARLIE_KIRK.create(world, SpawnReason.EVENT);
                if (clone != null) {
                    clone.refreshPositionAndAngles(sx, sy + 1.2D, sz, player.getYaw() + 180.0F, 0.0F);
                    clone.setAntiClone(true);
                    world.spawnEntity(clone);
                }
                spawnedLabel = "Anti Charlie Kirk";
            }
            case 3 -> {
                DonaldTrumpEntity clone = ModEntities.DONALD_TRUMP.create(world, SpawnReason.EVENT);
                if (clone != null) {
                    clone.refreshPositionAndAngles(sx, sy, sz, player.getYaw() + 180.0F, 0.0F);
                    clone.setAntiClone(true);
                    clone.playSpawnIntro(null);
                    world.spawnEntity(clone);
                }
                spawnedLabel = "Anti Donald Trump";
            }
            case 4 -> {
                ClaudiaSheinbaumEntity clone = ModEntities.CLAUDIA_SHEINBAUM.create(world, SpawnReason.EVENT);
                if (clone != null) {
                    clone.refreshPositionAndAngles(sx, sy, sz, player.getYaw() + 180.0F, 0.0F);
                    clone.setAntiClone(true);
                    world.spawnEntity(clone);
                }
                spawnedLabel = "Anti Claudia Sheinbaum";
            }
            default -> {
                DamaDelAbismoEntity clone = ModEntities.DAMA_DEL_ABISMO.create(world, SpawnReason.EVENT);
                if (clone != null) {
                    clone.refreshPositionAndAngles(sx, sy + 1.4D, sz, player.getYaw() + 180.0F, 0.0F);
                    clone.setAntiClone(true);
                    world.spawnEntity(clone);
                }
                spawnedLabel = "Anti Debani (Dama del Abismo)";
            }
        }

        ALTAR_COOLDOWNS.put(key, now + 200L);
        world.playSound(null, pos, ModSounds.ANTI_GLITCH_WAVE, SoundCategory.HOSTILE, 1.6F, 0.85F);
        world.spawnParticles(ParticleTypes.END_ROD, sx, sy + 0.8D, sz, 32, 0.7D, 1.0D, 0.7D, 0.08D);

        Text msg = Text.literal("[Altar Anti] ").formatted(Formatting.DARK_PURPLE)
                .append(Text.literal(player.getName().getString()).formatted(Formatting.AQUA))
                .append(Text.literal(" invocó a ").formatted(Formatting.GRAY))
                .append(Text.literal(spawnedLabel).formatted(Formatting.LIGHT_PURPLE))
                .append(Text.literal("!").formatted(Formatting.GRAY));
        for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
            sp.sendMessage(msg, false);
        }
        return ActionResult.SUCCESS;
    }

    private record LivingEntityMarker(String name) {}

    public static void tickServer(MinecraftServer server) {
        if (server == null || ACTIVE_BREACHES.isEmpty()) {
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
                if (sealed >= REQUIRED_BREACHES && story.getCurrentStep() == StoryStep.SEAL_GLITCH_BREACHES) {
                    story.advancePast(StoryStep.SEAL_GLITCH_BREACHES);
                    DungeonProgressionState.assignCurrentOrStageMission(server, DungeonStage.CISTERNA);
                    Text doneMsg = Text.literal("[Acto IV] ").formatted(Formatting.LIGHT_PURPLE)
                            .append(Text.literal("¡Las 3 Brechas Glitch han sido selladas! Rumbo a La Cisterna.")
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
}
