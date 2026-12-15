package pruebano1.modid.world;

import com.mojang.brigadier.CommandDispatcher;
import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.network.DesarmandoSyncPayload;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Evento nocturno + misión secundaria "Desarmando el Desorden":
 * - Ocurre 1 noche aleatoria dentro de cada bloque de 10 noches, sin empalmarse
 *   con Armando el Orden (múltiplos de 7) ni con la Noche reds.
 * - La luna cambia a la de Lon Terry; todos los mobs hostiles son invisibles y
 *   algunos pueden volar hasta el amanecer.
 * - Los mobs derrotados esa noche sueltan botín especial (similar a los mobs sombríos).
 * - Misión de equipo (la primera vez): derrotar una cantidad mínima de mobs y
 *   sobrevivir hasta el amanecer.
 */
public final class DesarmandoElDesordenManager {

    private static final String STATE_KEY = Prueba_no1.MOD_ID + "_desarmando_desorden";
    public static final String NIGHT_TAG = "prueba_no1_desarmando";
    private static final String CHECKED_TAG = "prueba_no1_desarmando_checked";
    private static final String FLYER_TAG = "prueba_no1_desarmando_flyer";
    private static final int BASE_REQUIRED_KILLS = 20;
    private static final int REQUIRED_KILLS_PER_EXTRA_PLAYER = 5;
    private static final float FLYER_CHANCE = 0.30F;

    private static boolean lastActive = false;
    private static int pulseTimer = 0;
    private static final Set<UUID> FLYERS = new HashSet<>();

    private DesarmandoElDesordenManager() {
    }

    public static final class State extends PersistentState {
        public static final Type<State> TYPE = new Type<>(State::new, State::fromNbt, null);

        private final Long2LongMap scheduledDayByBlock = new Long2LongOpenHashMap();
        private long forcedActiveDay = -1L;
        private boolean questCompleted = false;
        private boolean everStarted = false;
        private int nightKills = 0;
        private int nightRequired = BASE_REQUIRED_KILLS;
        private long missionCycle = 0L;
        private final Set<String> rewardClaimed = new HashSet<>();

        public State() {
            this.scheduledDayByBlock.defaultReturnValue(-1L);
        }

        public static State fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
            State s = new State();
            s.forcedActiveDay = nbt.contains("ForcedActiveDay") ? nbt.getLong("ForcedActiveDay") : -1L;
            s.questCompleted = nbt.getBoolean("QuestCompleted");
            s.everStarted = nbt.getBoolean("EverStarted");
            s.nightKills = Math.max(0, nbt.getInt("NightKills"));
            s.nightRequired = nbt.contains("NightRequired") ? Math.max(1, nbt.getInt("NightRequired")) : BASE_REQUIRED_KILLS;
            s.missionCycle = nbt.contains("MissionCycle") ? Math.max(0L, nbt.getLong("MissionCycle")) : 0L;
            if (nbt.contains("Blocks", NbtElement.LIST_TYPE)) {
                NbtList list = nbt.getList("Blocks", NbtElement.COMPOUND_TYPE);
                for (int i = 0; i < list.size(); i++) {
                    NbtCompound e = list.getCompound(i);
                    s.scheduledDayByBlock.put(e.getLong("Block"), e.getLong("Day"));
                }
            }
            if (nbt.contains("RewardClaimed", NbtElement.LIST_TYPE)) {
                NbtList list = nbt.getList("RewardClaimed", NbtElement.STRING_TYPE);
                for (int i = 0; i < list.size(); i++) {
                    s.rewardClaimed.add(list.getString(i));
                }
            }
            return s;
        }

        @Override
        public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
            nbt.putLong("ForcedActiveDay", this.forcedActiveDay);
            nbt.putBoolean("QuestCompleted", this.questCompleted);
            nbt.putBoolean("EverStarted", this.everStarted);
            nbt.putInt("NightKills", this.nightKills);
            nbt.putInt("NightRequired", this.nightRequired);
            nbt.putLong("MissionCycle", this.missionCycle);
            NbtList blocks = new NbtList();
            for (Long2LongMap.Entry e : this.scheduledDayByBlock.long2LongEntrySet()) {
                NbtCompound tag = new NbtCompound();
                tag.putLong("Block", e.getLongKey());
                tag.putLong("Day", e.getLongValue());
                blocks.add(tag);
            }
            nbt.put("Blocks", blocks);
            NbtList claimed = new NbtList();
            for (String id : this.rewardClaimed) {
                claimed.add(NbtString.of(id));
            }
            nbt.put("RewardClaimed", claimed);
            return nbt;
        }

        /** Elige 1 noche aleatoria del bloque de 10 días que no choque con Armando ni con la Noche reds. */
        public synchronized long getOrRollDayForBlock(long blockIndex, ServerWorld overworld) {
            long existing = this.scheduledDayByBlock.get(blockIndex);
            if (existing > 0L) {
                return existing;
            }
            NocheRedsManager.State reds = NocheRedsManager.getState(overworld);
            Random random = overworld.random;
            long start = blockIndex * 10L + 1L;
            List<Long> candidates = new ArrayList<>();
            for (long d = Math.max(3L, start); d <= start + 9L; d++) {
                if (d >= 7L && d % 7L == 0L) {
                    continue; // Armando el Orden
                }
                long redsDay = reds.getOrRollDayForWeek((d - 1L) / 7L, random);
                if (redsDay == d) {
                    continue; // Noche reds
                }
                candidates.add(d);
            }
            long chosen = candidates.isEmpty() ? start + 1L : candidates.get(random.nextInt(candidates.size()));
            this.scheduledDayByBlock.put(blockIndex, chosen);
            this.markDirty();
            return chosen;
        }

        public synchronized boolean isScheduledDay(long day) {
            long block = (day - 1L) / 10L;
            return this.scheduledDayByBlock.get(block) == day;
        }
    }

    public static State getState(ServerWorld overworld) {
        return overworld.getPersistentStateManager().getOrCreate(State.TYPE, STATE_KEY);
    }

    public static void clearServerCaches() {
        lastActive = false;
        pulseTimer = 0;
        FLYERS.clear();
    }

    private static long currentDay(ServerWorld overworld) {
        return (Math.max(0L, overworld.getTimeOfDay()) / 24000L) + 1L;
    }

    /** Día programado para este bloque (lo genera si aún no existe). Usado también por la Noche reds para no empalmarse. */
    public static boolean isDesarmandoDay(ServerWorld overworld, long day) {
        State state = getState(overworld);
        if (state.forcedActiveDay == day) {
            return true;
        }
        return state.getOrRollDayForBlock((day - 1L) / 10L, overworld) == day;
    }

    public static boolean isDesarmandoNight(ServerWorld overworld) {
        if (overworld == null || overworld.getRegistryKey() != World.OVERWORLD) {
            return false;
        }
        if (ArmandoElOrdenManager.isArmandoNight(overworld)) {
            return false;
        }
        long tod = Math.floorMod(overworld.getTimeOfDay(), 24000L);
        if (tod < 13000L || tod >= 23000L) {
            return false;
        }
        return isDesarmandoDay(overworld, currentDay(overworld));
    }

    private static int computeRequired(MinecraftServer server) {
        int players = Math.max(1, server.getCurrentPlayerCount());
        return BASE_REQUIRED_KILLS + REQUIRED_KILLS_PER_EXTRA_PLAYER * (players - 1);
    }

    private static DesarmandoSyncPayload buildPayload(ServerWorld overworld) {
        State s = getState(overworld);
        return new DesarmandoSyncPayload(isDesarmandoNight(overworld), s.nightKills, s.nightRequired, s.questCompleted, s.everStarted);
    }

    private static void syncAll(MinecraftServer server) {
        ServerWorld ow = server.getOverworld();
        if (ow == null) {
            return;
        }
        DesarmandoSyncPayload payload = buildPayload(ow);
        for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(sp, payload);
        }
    }

    public static void onPlayerJoin(ServerPlayerEntity player) {
        if (player == null || player.getServer() == null || player.getServer().getOverworld() == null) {
            return;
        }
        MinecraftServer server = player.getServer();
        ServerWorld ow = server.getOverworld();
        State state = getState(ow);
        refreshTwentyDayMissionCycle(server, ow, state);
        ServerPlayNetworking.send(player, buildPayload(ow));
        if (state.questCompleted) {
            grantRewardIfUnclaimed(player, state);
        }
    }

    private static void refreshTwentyDayMissionCycle(MinecraftServer server, ServerWorld overworld, State state) {
        long cycle = Math.max(0L, (currentDay(overworld) - 1L) / 20L);
        if (state.missionCycle == cycle) {
            return;
        }
        boolean wasCompleted = state.questCompleted;
        state.missionCycle = cycle;
        state.questCompleted = false;
        state.rewardClaimed.clear();
        state.markDirty();
        syncAll(server);
        if (wasCompleted) {
            Text notice = Text.literal("[Desarmando el Desorden] ")
                    .formatted(Formatting.LIGHT_PURPLE)
                    .append(Text.literal("Nuevo ciclo de 20 días: la misión nocturna se ha actualizado.").formatted(Formatting.YELLOW));
            for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                sp.sendMessage(notice, false);
            }
        }
    }

    public static void onEntityLoaded(Entity entity, ServerWorld world) {
        if (!(entity instanceof MobEntity mob) || world == null || world.isClient() || world.getRegistryKey() != World.OVERWORLD) {
            return;
        }
        if (mob.getCommandTags().contains(FLYER_TAG) && !isDesarmandoNight(world)) {
            // Restaurar mobs que quedaron volando tras el amanecer.
            mob.setNoGravity(false);
            mob.removeCommandTag(FLYER_TAG);
            return;
        }
        if (isEligible(mob) && isDesarmandoNight(world)) {
            applyNightEffects(world, mob);
        }
    }

    private static boolean isEligible(Entity entity) {
        return entity instanceof MobEntity mob
                && mob.isAlive()
                && WorldDayDifficultyManager.isScalableCommonMob(mob);
    }

    private static void applyNightEffects(ServerWorld world, MobEntity mob) {
        mob.addCommandTag(NIGHT_TAG);
        mob.addStatusEffect(new StatusEffectInstance(StatusEffects.INVISIBILITY, 20 * 15, 0, true, false, false));
        if (!mob.getCommandTags().contains(CHECKED_TAG)) {
            mob.addCommandTag(CHECKED_TAG);
            if (world.random.nextFloat() < FLYER_CHANCE) {
                mob.addCommandTag(FLYER_TAG);
                mob.setNoGravity(true);
                FLYERS.add(mob.getUuid());
            }
        } else if (mob.getCommandTags().contains(FLYER_TAG)) {
            mob.setNoGravity(true);
            FLYERS.add(mob.getUuid());
        }
    }

    public static void tickServer(MinecraftServer server) {
        if (server == null) {
            return;
        }
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return;
        }
        if (lastActive) {
            steerFlyers(overworld);
        }
        if (!lastActive && server.getTicks() % 20 != 0) {
            return;
        }

        boolean active = isDesarmandoNight(overworld);
        State state = getState(overworld);
        refreshTwentyDayMissionCycle(server, overworld, state);
        if (active != lastActive) {
            lastActive = active;
            if (active) {
                startNight(server, overworld, state);
            } else {
                endNight(server, overworld, state);
            }
            syncAll(server);
        }

        if (!active) {
            return;
        }
        pulseTimer++;
        if (pulseTimer >= 40) {
            pulseTimer = 0;
            for (ServerPlayerEntity player : overworld.getPlayers()) {
                if (!player.isAlive() || player.isSpectator()) {
                    continue;
                }
                for (MobEntity mob : overworld.getEntitiesByClass(MobEntity.class,
                        player.getBoundingBox().expand(64.0D, 32.0D, 64.0D),
                        DesarmandoElDesordenManager::isEligible)) {
                    applyNightEffects(overworld, mob);
                }
            }
        }
    }

    private static void startNight(MinecraftServer server, ServerWorld overworld, State state) {
        state.nightKills = 0;
        state.nightRequired = computeRequired(server);
        state.everStarted = true;
        state.markDirty();
        boolean missionPending = !state.questCompleted;
        long day = currentDay(overworld);
        Text startMsg = Text.literal("[" + day + " · DESARMANDO EL DESORDEN] ")
                .formatted(Formatting.DARK_PURPLE)
                .append(Text.literal("La luna de Lon Terry se alza. Todos los mobs se vuelven invisibles y algunos pueden volar hasta el amanecer. Sueltan botín especial.")
                        .formatted(Formatting.GRAY));
        for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
            sp.sendMessage(startMsg, false);
            sp.playSoundToPlayer(SoundEvents.ENTITY_ILLUSIONER_PREPARE_MIRROR, SoundCategory.AMBIENT, 1.0F, 0.6F);
            if (missionPending) {
                sp.sendMessage(Text.literal("[Misión de Equipo · Desarmando el Desorden] ")
                        .formatted(Formatting.LIGHT_PURPLE)
                        .append(Text.literal("Derroten al menos " + state.nightRequired
                                + " mobs entre todos y sobrevivan hasta el amanecer para recibir su recompensa.")
                                .formatted(Formatting.YELLOW)), false);
            }
            sp.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 65, 20));
            sp.networkHandler.sendPacket(new TitleS2CPacket(
                    Text.literal("DESARMANDO EL DESORDEN").formatted(Formatting.DARK_PURPLE, Formatting.BOLD)));
            sp.networkHandler.sendPacket(new SubtitleS2CPacket(
                    Text.literal(missionPending
                            ? "Misión: derrota " + state.nightRequired + " mobs y sobrevive"
                            : "Mobs invisibles y voladores hasta el amanecer")
                            .formatted(Formatting.LIGHT_PURPLE)));
        }
        for (Entity ent : overworld.iterateEntities()) {
            if (isEligible(ent)) {
                applyNightEffects(overworld, (MobEntity) ent);
            }
        }
    }

    private static void endNight(MinecraftServer server, ServerWorld overworld, State state) {
        // Quitar vuelo e invisibilidad a los mobs del evento.
        for (Entity ent : overworld.iterateEntities()) {
            if (ent instanceof MobEntity mob && mob.getCommandTags().contains(NIGHT_TAG)) {
                mob.removeCommandTag(NIGHT_TAG);
                mob.removeStatusEffect(StatusEffects.INVISIBILITY);
                if (mob.getCommandTags().contains(FLYER_TAG)) {
                    mob.removeCommandTag(FLYER_TAG);
                    mob.setNoGravity(false);
                    mob.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 200, 0, true, false, false));
                }
            }
        }
        FLYERS.clear();
        state.forcedActiveDay = -1L;
        state.markDirty();

        Text endMsg = Text.literal("[Desarmando el Desorden] ").formatted(Formatting.DARK_PURPLE)
                .append(Text.literal("Amanece: los mobs vuelven a ser visibles y caen al suelo.").formatted(Formatting.GRAY));
        for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
            sp.sendMessage(endMsg, false);
        }

        if (!state.questCompleted && state.everStarted) {
            if (state.nightKills >= state.nightRequired && hasSurvivingTeamMember(server)) {
                state.questCompleted = true;
                state.markDirty();
                StoryProgressionState.broadcastToAll(server);
                for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                    sp.sendMessage(Text.literal("[Misión Completada · Desarmando el Desorden] ")
                            .formatted(Formatting.GREEN)
                            .append(Text.literal("Derrotaron " + state.nightKills + " mobs y sobrevivieron. Aquí tienen su recompensa.")
                                    .formatted(Formatting.YELLOW)), false);
                    grantRewardIfUnclaimed(sp, state);
                    sp.sendMessage(Text.literal("[Aviso] ").formatted(Formatting.GOLD)
                            .append(Text.literal("Desarmando el Desorden volverá en una noche aleatoria de cada 10 noches.")
                                    .formatted(Formatting.AQUA)), false);
                    sp.playSoundToPlayer(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 0.95F, 1.05F);
                    sp.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 75, 20));
                    sp.networkHandler.sendPacket(new TitleS2CPacket(
                            Text.literal("DESORDEN DESARMADO").formatted(Formatting.GOLD, Formatting.BOLD)));
                    sp.networkHandler.sendPacket(new SubtitleS2CPacket(
                            Text.literal("Volverá en una noche aleatoria cada 10 noches").formatted(Formatting.AQUA)));
                }
            } else {
                for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                    sp.sendMessage(Text.literal("[Desarmando el Desorden] ").formatted(Formatting.RED)
                            .append(Text.literal("Misión fallida: derrotaron " + state.nightKills + "/" + state.nightRequired
                                    + " mobs. Lo podrán reintentar la próxima noche del desorden.").formatted(Formatting.GRAY)), false);
                }
            }
        }
    }

    private static boolean hasSurvivingTeamMember(MinecraftServer server) {
        for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
            if (sp.isAlive() && !sp.isSpectator() && !DownedStateManager.isDowned(sp)) {
                return true;
            }
        }
        return false;
    }

    private static void steerFlyers(ServerWorld overworld) {
        if (overworld.getTime() % 2L != 0L || FLYERS.isEmpty()) {
            return;
        }
        Iterator<UUID> it = FLYERS.iterator();
        while (it.hasNext()) {
            Entity e = overworld.getEntity(it.next());
            if (!(e instanceof MobEntity mob) || !mob.isAlive()) {
                it.remove();
                continue;
            }
            if (WorldDayDifficultyManager.isPhantomHoldingAnyPlayer(mob)) {
                continue;
            }
            mob.setNoGravity(true);
            LivingEntity target = mob.getTarget();
            Vec3d vel = mob.getVelocity();
            if (target != null && target.isAlive()) {
                Vec3d to = target.getEyePos().subtract(mob.getPos());
                double dist = to.length();
                if (dist > 0.01D) {
                    Vec3d dir = to.multiply(1.0D / dist);
                    double accel = dist > 3.5D ? 0.115D : 0.055D;
                    Vec3d nextVel = vel.multiply(0.50D).add(dir.multiply(accel));
                    double maxSpeed = 0.23D;
                    double nextSpeedSq = nextVel.lengthSquared();
                    if (nextSpeedSq > maxSpeed * maxSpeed) {
                        nextVel = nextVel.multiply(maxSpeed / Math.sqrt(nextSpeedSq));
                    }
                    mob.setVelocity(nextVel);
                    mob.velocityModified = true;
                }
                mob.getLookControl().lookAt(target, 30.0F, 30.0F);
            } else {
                // Flotar suavemente cuando no tiene objetivo.
                double bob = Math.sin((overworld.getTime() + mob.getId()) * 0.08D) * 0.03D;
                mob.setVelocity(vel.x * 0.8D, bob, vel.z * 0.8D);
                mob.velocityModified = true;
            }
            mob.fallDistance = 0.0F;
            if (overworld.random.nextInt(10) == 0) {
                overworld.spawnParticles(ParticleTypes.PORTAL, mob.getX(), mob.getY() + 0.2D, mob.getZ(), 2, 0.25D, 0.1D, 0.25D, 0.02D);
            }
        }
    }

    public static void onEntityKilled(ServerWorld world, LivingEntity victim, DamageSource source) {
        if (world == null || victim == null || source == null || world.getRegistryKey() != World.OVERWORLD) {
            return;
        }
        if (!victim.getCommandTags().contains(NIGHT_TAG) || !isDesarmandoNight(world)) {
            return;
        }
        ServerPlayerEntity killer = null;
        if (source.getAttacker() instanceof ServerPlayerEntity sp) {
            killer = sp;
        } else if (source.getSource() instanceof ProjectileEntity proj && proj.getOwner() instanceof ServerPlayerEntity sp) {
            killer = sp;
        }
        if (killer == null) {
            return;
        }
        MinecraftServer server = world.getServer();
        State state = getState(world);
        state.nightKills++;
        state.markDirty();
        if (!state.questCompleted) {
            int shown = Math.min(state.nightKills, state.nightRequired);
            Text progress = Text.literal("Desarmando el Desorden: " + shown + "/" + state.nightRequired + " mobs")
                    .formatted(state.nightKills >= state.nightRequired ? Formatting.GREEN : Formatting.LIGHT_PURPLE);
            for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                sp.sendMessage(progress, true);
            }
            if (state.nightKills == state.nightRequired) {
                for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                    sp.sendMessage(Text.literal("[Desarmando el Desorden] ").formatted(Formatting.LIGHT_PURPLE)
                            .append(Text.literal("Mínimo de mobs alcanzado. Ahora sobrevivan hasta el amanecer.")
                                    .formatted(Formatting.GREEN)), false);
                }
            }
        }
        syncAll(server);
        dropNightLoot(world, victim, killer);
    }

    private static void dropNightLoot(ServerWorld world, LivingEntity victim, ServerPlayerEntity killer) {
        Random r = world.random;
        int stage = highestCompletedStageOrdinal(world.getServer());
        int lootingLevel = 0;
        var enchRegistry = world.getRegistryManager().getOptional(RegistryKeys.ENCHANTMENT);
        if (enchRegistry.isPresent()) {
            var lootingEntry = enchRegistry.get().getOptional(Enchantments.LOOTING);
            if (lootingEntry.isPresent()) {
                lootingLevel = EnchantmentHelper.getLevel(lootingEntry.get(), killer.getMainHandStack());
            }
        }
        if (r.nextFloat() < 0.20F + Math.min(0.06F, lootingLevel * 0.02F)) {
            victim.dropStack(world, new ItemStack(ModItem.TONY_COIN, 1));
        }
        if (r.nextFloat() < 0.12F) {
            victim.dropStack(world, new ItemStack(ModItem.MARIJUANA, 1));
        }
        float bonusChance = Math.min(0.42F, 0.32F + lootingLevel * 0.03F);
        if (r.nextFloat() < bonusChance) {
            int roll = r.nextInt(100);
            if (stage >= 5 && roll < 4) {
                victim.dropStack(world, new ItemStack(ModItem.RAW_ASTRALITA, 1));
            } else if (stage >= 4 && roll < 9) {
                victim.dropStack(world, new ItemStack(ModItem.RAW_ANORITA, 1));
            } else if (stage >= 3 && roll < 16) {
                victim.dropStack(world, new ItemStack(ModItem.JADE_VOLCANICO, 1));
            } else if (stage >= 2 && roll < 25) {
                victim.dropStack(world, new ItemStack(r.nextBoolean() ? ModItem.SCARLET_INGOT : ModItem.HEAT_DIAMOND, 1));
            } else if (roll < 42) {
                victim.dropStack(world, new ItemStack(r.nextBoolean() ? ModItem.RAW_SCARLET : Items.EMERALD, 1));
            } else if (roll < 50) {
                victim.dropStack(world, new ItemStack(r.nextBoolean() ? Items.DIAMOND : ModItem.BOTIQUIN_TACTICO, 1));
            } else if (roll < 78) {
                victim.dropStack(world, new ItemStack(r.nextBoolean() ? Items.IRON_INGOT : Items.GOLD_INGOT, 1 + r.nextInt(2)));
            } else {
                victim.dropStack(world, new ItemStack(Items.ENDER_PEARL, 1));
            }
        }
        if (r.nextFloat() < 0.03F) {
            victim.dropStack(world, new ItemStack(Items.GOLDEN_APPLE, 1));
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

    private static void grantRewardIfUnclaimed(ServerPlayerEntity player, State state) {
        String id = player.getUuid().toString();
        if (!state.rewardClaimed.add(id)) {
            return;
        }
        state.markDirty();
        giveOrDrop(player, new ItemStack(ModItem.TONY_COIN, 5));
        giveOrDrop(player, new ItemStack(ModItem.REFINED_SCARLET_INGOT, 3));
        giveOrDrop(player, new ItemStack(ModItem.BOTIQUIN_TACTICO, 2));
        giveOrDrop(player, new ItemStack(Items.GOLDEN_APPLE, 2));
        giveOrDrop(player, new ItemStack(Items.ENDER_PEARL, 4));
        player.addExperience(160);
        player.playSoundToPlayer(SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.85F, 1.15F);
    }

    private static void giveOrDrop(ServerPlayerEntity player, ItemStack stack) {
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
    }

    public static void registerCommands(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(
                CommandManager.literal("desarmando")
                        .requires(source -> source.hasPermissionLevel(2))
                        .then(CommandManager.literal("activar").executes(ctx -> {
                            ServerWorld ow = ctx.getSource().getServer().getOverworld();
                            long day = currentDay(ow);
                            if (day >= 7L && day % 7L == 0L) {
                                day++;
                            }
                            ow.setTimeOfDay((day - 1L) * 24000L + 13200L);
                            getState(ow).forcedActiveDay = day;
                            getState(ow).markDirty();
                            final long d = day;
                            ctx.getSource().sendFeedback(() -> Text.literal("[Admin] Desarmando el Desorden activado (Día " + d + ").")
                                    .formatted(Formatting.DARK_PURPLE), true);
                            return 1;
                        }))
                        .then(CommandManager.literal("amanecer").executes(ctx -> {
                            ServerWorld ow = ctx.getSource().getServer().getOverworld();
                            long day = currentDay(ow);
                            ow.setTimeOfDay((day - 1L) * 24000L + 23100L);
                            ctx.getSource().sendFeedback(() -> Text.literal("[Admin] Amanecer forzado tras Desarmando el Desorden.")
                                    .formatted(Formatting.GREEN), true);
                            return 1;
                        }))
                        .then(CommandManager.literal("estado").executes(ctx -> {
                            ServerWorld ow = ctx.getSource().getServer().getOverworld();
                            long day = currentDay(ow);
                            long scheduled = getState(ow).getOrRollDayForBlock((day - 1L) / 10L, ow);
                            State s = getState(ow);
                            ctx.getSource().sendFeedback(() -> Text.literal("[Desarmando] Día " + day
                                    + " | Programada en este bloque: Día " + scheduled
                                    + " | Activa: " + (isDesarmandoNight(ow) ? "Sí" : "No")
                                    + " | Mobs: " + s.nightKills + "/" + s.nightRequired
                                    + " | Misión: " + (s.questCompleted ? "Completada" : "Pendiente"))
                                    .formatted(Formatting.LIGHT_PURPLE), false);
                            return 1;
                        }))
        );
    }
}
