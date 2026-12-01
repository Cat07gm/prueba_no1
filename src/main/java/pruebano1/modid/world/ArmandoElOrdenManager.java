package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.ElderGuardianEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.network.ArmandoEventSyncPayload;
import pruebano1.modid.network.ArmandoShadowEntitySyncPayload;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.List;

/** Gestión de estado y lógica del sistema. */
public final class ArmandoElOrdenManager {

    public static final String SHADOW_TAG = "prueba_no1_armando_shadow";
    private static final String CHECKED_TAG = "prueba_no1_armando_checked";

    private static boolean lastActive = false;
    private static int spawnTickCounter = 0;

    private ArmandoElOrdenManager() {
    }

    public static void clearServerCaches() {
        lastActive = false;
        spawnTickCounter = 0;
    }

    public static boolean isArmandoNight(ServerWorld overworld) {
        if (overworld == null || overworld.getRegistryKey() != World.OVERWORLD) {
            return false;
        }
        long todFull = overworld.getTimeOfDay();
        long day = (todFull / 24000L) + 1L;
        long timeOfDay = Math.floorMod(todFull, 24000L);
        return day >= 7L && (day % 7L == 0L) && timeOfDay >= 13000L && timeOfDay < 23000L;
    }

    public static boolean isShadowMob(Entity entity) {
        return entity != null && entity.getCommandTags().contains(SHADOW_TAG);
    }

    public static void onPlayerJoin(ServerPlayerEntity player) {
        if (player == null || player.getServer() == null) {
            return;
        }
        boolean active = isArmandoNight(player.getServer().getOverworld());
        ServerPlayNetworking.send(player, new ArmandoEventSyncPayload(active));
    }

    public static void onStartTracking(Entity tracked, ServerPlayerEntity player) {
        if (player == null || tracked == null || player.getServer() == null) {
            return;
        }
        if (isShadowMob(tracked) && isArmandoNight(player.getServer().getOverworld())) {
            ServerPlayNetworking.send(player, new ArmandoShadowEntitySyncPayload(tracked.getId(), true));
        }
    }

    public static void onEntityLoaded(Entity entity, ServerWorld world) {
        if (entity == null || world == null || world.isClient()) {
            return;
        }
        MinecraftServer server = world.getServer();
        ServerWorld overworld = server.getOverworld();
        boolean active = isArmandoNight(overworld);

        if (entity instanceof MobEntity mob && mob.getCommandTags().contains(SHADOW_TAG)) {
            if (!active || world.getRegistryKey() != World.OVERWORLD) {
                server.execute(mob::discard);
            } else {
                broadcastShadowFlag(mob, true);
            }
            return;
        }

        if (active && world.getRegistryKey() == World.OVERWORLD
                && entity instanceof MobEntity mob
                && isEligibleShadowMob(mob)
                && !mob.getCommandTags().contains(CHECKED_TAG)) {
            rollShadowConversion(world, mob);
        }
    }

    private static boolean isEligibleShadowMob(MobEntity mob) {
        if (!(mob instanceof HostileEntity) || mob.hasCustomName()) {
            return false;
        }
        if (mob instanceof EnderDragonEntity || mob instanceof WitherEntity || mob instanceof WardenEntity || mob instanceof ElderGuardianEntity) {
            return false;
        }
        String ns = Registries.ENTITY_TYPE.getId(mob.getType()).getNamespace();
        return !Prueba_no1.MOD_ID.equals(ns);
    }

    private static void rollShadowConversion(ServerWorld world, MobEntity mob) {
        mob.addCommandTag(CHECKED_TAG);
        if (world.random.nextBoolean()) {
            mob.addCommandTag(SHADOW_TAG);
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 20 * 600, 0, true, false, false));
            mob.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 20 * 600, 0, true, false, false));
            broadcastShadowFlag(mob, true);
        }
    }

    private static void broadcastShadowFlag(MobEntity mob, boolean shadow) {
        ArmandoShadowEntitySyncPayload packet = new ArmandoShadowEntitySyncPayload(mob.getId(), shadow);
        for (ServerPlayerEntity tracker : PlayerLookup.tracking(mob)) {
            ServerPlayNetworking.send(tracker, packet);
        }
    }

    public static void tickServer(MinecraftServer server) {
        if (server == null) {
            return;
        }
        if (!lastActive && server.getTicks() % 20 != 0) {
            return;
        }
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return;
        }

        boolean active = isArmandoNight(overworld);
        if (active != lastActive) {
            lastActive = active;
            ArmandoEventSyncPayload eventPayload = new ArmandoEventSyncPayload(active);
            for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                ServerPlayNetworking.send(sp, eventPayload);
            }

            if (active) {
                long day = (overworld.getTimeOfDay() / 24000L) + 1L;
                Text startMsg = Text.literal("[" + day + " · ARMANDO EL ORDEN] ")
                        .formatted(Formatting.DARK_RED, Formatting.BOLD)
                        .append(Text.literal("¡La luna de Armando se alza sobre el mundo! La mitad de las criaturas son sombras de ojos blancos con botín mejorado.")
                                .formatted(Formatting.GRAY));
                for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                    sp.sendMessage(startMsg, false);
                    sp.playSoundToPlayer(SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.AMBIENT, 0.7F, 0.65F);
                }

                // Evaluar mobs ya cargados en Overworld al entrar la noche
                for (Entity ent : overworld.iterateEntities()) {
                    if (ent instanceof MobEntity mob && isEligibleShadowMob(mob) && !mob.getCommandTags().contains(CHECKED_TAG)) {
                        rollShadowConversion(overworld, mob);
                    }
                }
            } else {
                despawnAllShadowsWithoutLoot(server);
                Text endMsg = Text.literal("[Armando el Orden] ")
                        .formatted(Formatting.GOLD)
                        .append(Text.literal("Amanece y todas las sombras nocturnas se desvanecen sin dejar rastro.")
                                .formatted(Formatting.GRAY));
                for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                    sp.sendMessage(endMsg, false);
                }
            }
        }

        if (!active) {
            return;
        }

        spawnTickCounter++;
        if (spawnTickCounter >= 80) {
            spawnTickCounter = 0;
            spawnExtraNightMobs(overworld);
        }
    }

    private static void despawnAllShadowsWithoutLoot(MinecraftServer server) {
        for (ServerWorld world : server.getWorlds()) {
            List<MobEntity> toDiscard = new java.util.ArrayList<>();
            for (Entity ent : world.iterateEntities()) {
                if (ent instanceof MobEntity mob && mob.isAlive() && mob.getCommandTags().contains(SHADOW_TAG)) {
                    toDiscard.add(mob);
                }
            }
            for (MobEntity mob : toDiscard) {
                world.spawnParticles(ParticleTypes.LARGE_SMOKE, mob.getX(), mob.getBodyY(0.5D), mob.getZ(),
                        8, 0.3D, 0.4D, 0.3D, 0.02D);
                mob.discard();
            }
        }
    }

    private static void spawnExtraNightMobs(ServerWorld overworld) {
        Random rand = overworld.random;
        for (ServerPlayerEntity player : overworld.getPlayers()) {
            if (!player.isAlive() || player.isSpectator() || player.isCreative()) {
                continue;
            }
            BlockPos playerPos = player.getBlockPos();
            if (isInsideProtectedOrDungeonZone(overworld, playerPos)) {
                continue;
            }

            int nearbyHostiles = overworld.getEntitiesByClass(
                    HostileEntity.class,
                    new Box(playerPos).expand(34.0D, 18.0D, 34.0D),
                    Entity::isAlive
            ).size();
            if (nearbyHostiles >= 10) {
                continue;
            }

            int toSpawn = 1 + (rand.nextFloat() < 0.45F ? 1 : 0);
            for (int i = 0; i < toSpawn; i++) {
                double angle = rand.nextDouble() * Math.PI * 2.0D;
                double dist = 14.0D + rand.nextDouble() * 9.0D;
                int sx = MathHelper.floor(player.getX() + Math.cos(angle) * dist);
                int sz = MathHelper.floor(player.getZ() + Math.sin(angle) * dist);
                if (!overworld.isChunkLoaded(sx >> 4, sz >> 4)) {
                    continue;
                }
                int sy = overworld.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, sx, sz);
                BlockPos spawnPos = new BlockPos(sx, sy, sz);
                if (isInsideProtectedOrDungeonZone(overworld, spawnPos)
                        || !overworld.getBlockState(spawnPos.down()).isSolidBlock(overworld, spawnPos.down())
                        || !overworld.getBlockState(spawnPos).getCollisionShape(overworld, spawnPos).isEmpty()
                        || !overworld.getBlockState(spawnPos.up()).getCollisionShape(overworld, spawnPos.up()).isEmpty()
                        || overworld.getLightLevel(spawnPos) > 8) {
                    continue;
                }

                MobEntity extraMob = switch (rand.nextInt(5)) {
                    case 0 -> EntityType.ZOMBIE.create(overworld, SpawnReason.EVENT);
                    case 1 -> EntityType.SKELETON.create(overworld, SpawnReason.EVENT);
                    case 2 -> EntityType.SPIDER.create(overworld, SpawnReason.EVENT);
                    case 3 -> EntityType.CREEPER.create(overworld, SpawnReason.EVENT);
                    default -> EntityType.ENDERMAN.create(overworld, SpawnReason.EVENT);
                };
                if (extraMob != null) {
                    extraMob.refreshPositionAndAngles(sx + 0.5D, sy, sz + 0.5D, rand.nextFloat() * 360.0F, 0.0F);
                    overworld.spawnEntity(extraMob);
                }
            }
        }
    }

    private static boolean isInsideProtectedOrDungeonZone(ServerWorld world, BlockPos pos) {
        return LobbyTowerManager.isProtected(world, pos)
                || DrafteaCasinoManager.isInSafeZone(world, pos)
                || IslaPensteinStructure.isPosInIslandOceanPerimeter(world, pos)
                || CasaJoseTorresStructure.isPosInCasaJoseTorres(world, pos)
                || CasaBlancaStructure.isPosInCasaBlanca(world, pos)
                || PalacioNacionalStructure.isPosInPalacioNacional(world, pos)
                || CisternaStructure.isPosInCisterna(world, pos);
    }

    public static void onEntityKilled(ServerWorld world, LivingEntity victim, DamageSource source) {
        if (world == null || victim == null || source == null || !victim.getCommandTags().contains(SHADOW_TAG)) {
            return;
        }
        MinecraftServer server = world.getServer();
        if (server == null || !isArmandoNight(server.getOverworld())) {
            return;
        }
        boolean playerKill = source.getAttacker() instanceof ServerPlayerEntity
                || (source.getSource() instanceof ProjectileEntity proj && proj.getOwner() instanceof ServerPlayerEntity);
        if (!playerKill) {
            return;
        }

        Random r = world.random;
        int stage = highestCompletedStageOrdinal(server);

        // Configuración de botín
        if (r.nextFloat() < 0.70F) {
            victim.dropStack(world, new ItemStack(ModItem.TONY_COIN, 1 + r.nextInt(2)));
        }
        if (r.nextFloat() < 0.45F) {
            victim.dropStack(world, new ItemStack(ModItem.MARIJUANA, 1 + r.nextInt(2)));
        }

        int roll = r.nextInt(100);
        if (stage >= 5 && roll < 18) {
            victim.dropStack(world, new ItemStack(ModItem.RAW_ASTRALITA, 1 + r.nextInt(2)));
        } else if (stage >= 4 && roll < 32) {
            victim.dropStack(world, new ItemStack(ModItem.RAW_ANORITA, 1 + r.nextInt(2)));
        } else if (stage >= 3 && roll < 46) {
            victim.dropStack(world, new ItemStack(r.nextBoolean() ? ModItem.SALARIO_IMPERIAL_INGOT : ModItem.JADE_VOLCANICO, 1 + r.nextInt(2)));
        } else if (stage >= 2 && roll < 62) {
            victim.dropStack(world, new ItemStack(r.nextBoolean() ? ModItem.REFINED_SCARLET_INGOT : ModItem.HEAT_DIAMOND, 1 + r.nextInt(2)));
        } else if (roll < 78) {
            victim.dropStack(world, new ItemStack(r.nextBoolean() ? ModItem.RAW_SCARLET : ModItem.BOTIQUIN_TACTICO, 1 + r.nextInt(2)));
        } else {
            victim.dropStack(world, new ItemStack(r.nextBoolean() ? Items.EMERALD : Items.DIAMOND, 1 + r.nextInt(2)));
        }

        if (r.nextFloat() < 0.14F) {
            victim.dropStack(world, new ItemStack(Items.GOLDEN_APPLE, 1));
        } else if (r.nextFloat() < 0.25F) {
            victim.dropStack(world, new ItemStack(ModItem.REFRESCO_LATA, 1));
        }
    }

    private static int highestCompletedStageOrdinal(MinecraftServer server) {
        DungeonProgressionState prog = DungeonProgressionState.get(server);
        if (prog == null) {
            return 0;
        }
        int best = 0;
        for (DungeonStage stage : DungeonStage.values()) {
            if (prog.isDungeonCompleted(stage)) {
                best = Math.max(best, stage.ordinal() + 1);
            }
        }
        return best;
    }
}
