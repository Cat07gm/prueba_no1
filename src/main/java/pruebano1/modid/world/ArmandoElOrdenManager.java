package pruebano1.modid.world;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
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
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.network.ArmandoEventSyncPayload;
import pruebano1.modid.network.ArmandoShadowEntitySyncPayload;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ArmandoElOrdenManager {

    public enum ShadowMobKind {
        ZOMBIE("entity_shadow_zombie", "Zombi Sombrío", EntityType.ZOMBIE),
        SKELETON("entity_shadow_skeleton", "Esqueleto Sombrío", EntityType.SKELETON),
        SPIDER("entity_shadow_spider", "Araña Sombría", EntityType.SPIDER),
        CREEPER("entity_shadow_creeper", "Creeper Sombrío", EntityType.CREEPER),
        ENDERMAN("entity_shadow_enderman", "Enderman Sombrío", EntityType.ENDERMAN),
        WITCH("entity_shadow_witch", "Bruja Sombría", EntityType.WITCH),
        ZOMBIE_VILLAGER("entity_shadow_zombie_villager", "Aldeano Zombi Sombrío", EntityType.ZOMBIE_VILLAGER),
        DROWNED("entity_shadow_drowned", "Ahogado Sombrío", EntityType.DROWNED),
        HUSK("entity_shadow_husk", "Zombi Momificado Sombrío", EntityType.HUSK),
        STRAY("entity_shadow_stray", "Esqueleto Glacial Sombrío", EntityType.STRAY),
        BOGGED("entity_shadow_bogged", "Esqueleto Pantanoso Sombrío", EntityType.BOGGED),
        CAVE_SPIDER("entity_shadow_cave_spider", "Araña de Cueva Sombría", EntityType.CAVE_SPIDER);

        private static final Map<EntityType<?>, ShadowMobKind> BY_ENTITY_TYPE;

        static {
            Map<EntityType<?>, ShadowMobKind> map = new HashMap<>();
            for (ShadowMobKind kind : values()) {
                map.put(kind.entityType, kind);
            }
            BY_ENTITY_TYPE = Map.copyOf(map);
        }

        private final String entryId;
        private final String displayName;
        private final EntityType<? extends HostileEntity> entityType;

        ShadowMobKind(String entryId, String displayName, EntityType<? extends HostileEntity> entityType) {
            this.entryId = entryId;
            this.displayName = displayName;
            this.entityType = entityType;
        }

        public String getEntryId() {
            return this.entryId;
        }

        public String getDisplayName() {
            return this.displayName;
        }

        public EntityType<? extends HostileEntity> getEntityType() {
            return this.entityType;
        }

        @Nullable
        public static ShadowMobKind fromEntityType(@Nullable EntityType<?> type) {
            return type == null ? null : BY_ENTITY_TYPE.get(type);
        }
    }

    public static final String SHADOW_TAG = "prueba_no1_armando_shadow";
    private static final String CHECKED_TAG = "prueba_no1_armando_checked";
    private static final String STATE_KEY = Prueba_no1.MOD_ID + "_armando_orden";
    private static final int BASE_REQUIRED_KILLS = 20;
    private static final int REQUIRED_KILLS_PER_EXTRA_PLAYER = 5;

    private static boolean lastActive = false;
    private static int spawnTickCounter = 0;
    private static long activeNightStartFullTime = -1L;
    private static boolean firstNightMissionPendingCompletion = false;
    private static boolean sleepHookRegistered = false;

    private ArmandoElOrdenManager() {
    }

    public static final class State extends PersistentState {
        public static final Type<State> TYPE = new Type<>(State::new, State::fromNbt, null);

        private int nightKills = 0;
        private int nightRequired = BASE_REQUIRED_KILLS;
        private long activeDay = -1L;

        public State() {
        }

        public static State fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
            State s = new State();
            s.nightKills = Math.max(0, nbt.getInt("NightKills"));
            s.nightRequired = nbt.contains("NightRequired") ? Math.max(1, nbt.getInt("NightRequired")) : BASE_REQUIRED_KILLS;
            s.activeDay = nbt.contains("ActiveDay") ? nbt.getLong("ActiveDay") : -1L;
            return s;
        }

        @Override
        public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
            nbt.putInt("NightKills", this.nightKills);
            nbt.putInt("NightRequired", this.nightRequired);
            nbt.putLong("ActiveDay", this.activeDay);
            return nbt;
        }
    }

    public static State getState(ServerWorld overworld) {
        return overworld.getPersistentStateManager().getOrCreate(State.TYPE, STATE_KEY);
    }

    private static int computeRequired(MinecraftServer server) {
        int players = Math.max(1, server.getCurrentPlayerCount());
        return BASE_REQUIRED_KILLS + REQUIRED_KILLS_PER_EXTRA_PLAYER * (players - 1);
    }

    private static ArmandoEventSyncPayload buildPayload(MinecraftServer server, ServerWorld overworld) {
        boolean active = isArmandoNight(overworld);
        State s = getState(overworld);
        int req = active ? s.nightRequired : computeRequired(server);
        return new ArmandoEventSyncPayload(active, s.nightKills, req);
    }

    private static void syncAll(MinecraftServer server) {
        ServerWorld ow = server.getOverworld();
        if (ow == null) {
            return;
        }
        ArmandoEventSyncPayload payload = buildPayload(server, ow);
        for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(sp, payload);
        }
    }

    public static void registerEvents() {
        if (sleepHookRegistered) {
            return;
        }
        sleepHookRegistered = true;
        EntitySleepEvents.ALLOW_SLEEPING.register((player, sleepingPos) -> {
            if (player.getWorld() instanceof ServerWorld sw
                    && sw.getServer() != null
                    && isArmandoNight(sw.getServer().getOverworld())) {
                player.sendMessage(
                        Text.literal("No puedes dormir bajo la luna de Armando el Orden. Sobrevive hasta el amanecer.")
                                .formatted(Formatting.RED),
                        true
                );
                return PlayerEntity.SleepFailureReason.OTHER_PROBLEM;
            }
            return null;
        });
    }

    public static void registerCommands(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(
                CommandManager.literal("armando")
                        .requires(source -> source.hasPermissionLevel(2))
                        .then(CommandManager.literal("activar")
                                .executes(ctx -> {
                                    ServerWorld ow = ctx.getSource().getServer().getOverworld();
                                    long curDay = (ow.getTimeOfDay() / 24000L) + 1L;
                                    long targetDay = curDay % 7L == 0L ? curDay : ((curDay / 7L) + 1L) * 7L;
                                    ow.setTimeOfDay((targetDay - 1L) * 24000L + 13200L);
                                    ctx.getSource().sendFeedback(
                                            () -> Text.literal("[Admin] Noche de Armando el Orden iniciada (Día " + targetDay + ").")
                                                    .formatted(Formatting.GOLD),
                                            true
                                    );
                                    return 1;
                                })
                        )
                        .then(CommandManager.literal("amanecer")
                                .executes(ctx -> {
                                    ServerWorld ow = ctx.getSource().getServer().getOverworld();
                                    long curDay = (ow.getTimeOfDay() / 24000L) + 1L;
                                    ow.setTimeOfDay((curDay - 1L) * 24000L + 23100L);
                                    ctx.getSource().sendFeedback(
                                            () -> Text.literal("[Admin] Amanecer forzado tras la noche de Armando el Orden.")
                                                    .formatted(Formatting.GREEN),
                                            true
                                    );
                                    return 1;
                                })
                        )
                        .then(CommandManager.literal("estado")
                                .executes(ctx -> {
                                    MinecraftServer server = ctx.getSource().getServer();
                                    ServerWorld ow = server.getOverworld();
                                    long day = (ow.getTimeOfDay() / 24000L) + 1L;
                                    State s = getState(ow);
                                    StoryProgressionState story = StoryProgressionState.get(server);
                                    boolean done = story != null && story.isArmandoQuestCompleted();
                                    boolean active = isArmandoNight(ow);
                                    int req = active ? s.nightRequired : computeRequired(server);
                                    ctx.getSource().sendFeedback(
                                            () -> Text.literal("[Armando] Día " + day
                                                            + " | Activa: " + (active ? "Sí" : "No")
                                                            + " | Mobs: " + s.nightKills + "/" + req
                                                            + " | Misión: " + (done ? "Completada" : "Pendiente"))
                                                    .formatted(Formatting.GOLD),
                                            false
                                    );
                                    return 1;
                                })
                        )
        );
    }

    public static void clearServerCaches() {
        lastActive = false;
        spawnTickCounter = 0;
        activeNightStartFullTime = -1L;
        firstNightMissionPendingCompletion = false;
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
        MinecraftServer server = player.getServer();
        ServerWorld overworld = server.getOverworld();
        if (overworld != null) {
            refreshTwentyDayMissionCycle(server, overworld);
            ServerPlayNetworking.send(player, buildPayload(server, overworld));
        }

        StoryProgressionState story = StoryProgressionState.get(server);
        if (story != null && !story.isArmandoQuestAccepted()) {
            story.acceptArmandoQuest();
            StoryProgressionState.broadcastToAll(server);
        }
        if (story != null && story.isArmandoQuestCompleted()) {
            grantFirstNightRewardIfUnclaimed(player, story);
        }
    }

    private static void refreshTwentyDayMissionCycle(MinecraftServer server, ServerWorld overworld) {
        long day = (Math.max(0L, overworld.getTimeOfDay()) / 24000L) + 1L;
        long cycle = (day - 1L) / 20L;
        StoryProgressionState story = StoryProgressionState.get(server);
        if (story == null) {
            return;
        }
        boolean wasCompleted = story.isArmandoQuestCompleted();
        if (story.refreshArmandoQuestCycle(cycle)) {
            StoryProgressionState.broadcastToAll(server);
            syncAll(server);
            if (wasCompleted) {
                Text notice = Text.literal("[Armando el Orden] ")
                        .formatted(Formatting.GOLD)
                        .append(Text.literal("Nuevo ciclo de 20 días: la misión nocturna se ha actualizado.").formatted(Formatting.YELLOW));
                for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                    sp.sendMessage(notice, false);
                }
            }
        }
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
        if (!(entity instanceof MobEntity mob) || world == null || world.isClient() || world.getRegistryKey() != World.OVERWORLD) {
            return;
        }
        boolean hasShadowTag = mob.getCommandTags().contains(SHADOW_TAG);
        if (!hasShadowTag && (!isEligibleShadowMob(mob) || mob.getCommandTags().contains(CHECKED_TAG))) {
            return;
        }
        MinecraftServer server = world.getServer();
        ServerWorld overworld = server.getOverworld();
        boolean active = isArmandoNight(overworld);

        if (hasShadowTag) {
            if (!active) {
                server.execute(mob::discard);
            } else {
                broadcastShadowFlag(mob, true);
            }
            return;
        }

        if (active) {
            rollShadowConversion(world, mob);
        }
    }

    private static boolean isEligibleShadowMob(MobEntity mob) {
        return mob != null && !mob.hasCustomName() && ShadowMobKind.fromEntityType(mob.getType()) != null;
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
        int step = lastActive ? 10 : 20;
        if (server.getTicks() % step != 0) {
            return;
        }
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return;
        }
        refreshTwentyDayMissionCycle(server, overworld);

        boolean active = isArmandoNight(overworld);
        if (active != lastActive) {
            lastActive = active;
            State state = getState(overworld);
            StoryProgressionState story = StoryProgressionState.get(server);
            if (active) {
                long day = (overworld.getTimeOfDay() / 24000L) + 1L;
                if (state.activeDay != day) {
                    state.activeDay = day;
                    state.nightKills = 0;
                    state.nightRequired = computeRequired(server);
                    state.markDirty();
                }
                activeNightStartFullTime = overworld.getTimeOfDay();
                firstNightMissionPendingCompletion = story != null && !story.isArmandoQuestCompleted();
                if (story != null && !story.isArmandoQuestAccepted()) {
                    story.acceptArmandoQuest();
                    StoryProgressionState.broadcastToAll(server);
                }
                syncAll(server);

                Text startMsg = Text.literal("[" + day + " · ARMANDO EL ORDEN] ")
                        .formatted(Formatting.DARK_RED)
                        .append(Text.literal("La luna de Armando se alza sobre el mundo. La mitad de las criaturas son sombras nocturnas con botín especial.")
                                .formatted(Formatting.GRAY));
                for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                    sp.sendMessage(startMsg, false);
                    sp.playSoundToPlayer(SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.AMBIENT, 0.7F, 0.65F);
                    if (firstNightMissionPendingCompletion) {
                        sp.sendMessage(
                                Text.literal("[Misión de Equipo · Armando el Orden] ")
                                        .formatted(Formatting.GOLD)
                                        .append(Text.literal("Derroten al menos " + state.nightRequired
                                                + " mobs entre todos y sobrevivan hasta el amanecer para recibir su recompensa.")
                                                .formatted(Formatting.YELLOW)),
                                false
                        );
                        sp.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 65, 20));
                        sp.networkHandler.sendPacket(new TitleS2CPacket(
                                Text.literal("ARMANDO EL ORDEN").formatted(Formatting.DARK_RED, Formatting.BOLD)
                        ));
                        sp.networkHandler.sendPacket(new SubtitleS2CPacket(
                                Text.literal("Misión: derrota " + state.nightRequired + " mobs y sobrevive").formatted(Formatting.GOLD)
                        ));
                    }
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

                boolean reachedDawnForward = activeNightStartFullTime >= 0L && overworld.getTimeOfDay() > activeNightStartFullTime;
                if (firstNightMissionPendingCompletion
                        && reachedDawnForward
                        && story != null
                        && !story.isArmandoQuestCompleted()) {
                    if (state.nightKills >= state.nightRequired && hasSurvivingTeamMember(server)) {
                        completeFirstArmandoNightMission(server, story, state.nightKills);
                    } else {
                        for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                            sp.sendMessage(
                                    Text.literal("[Armando el Orden] ").formatted(Formatting.RED)
                                            .append(Text.literal("Misión fallida: derrotaron " + state.nightKills + "/" + state.nightRequired
                                                            + " mobs. Lo podrán reintentar la próxima noche de Armando el Orden.")
                                                    .formatted(Formatting.GRAY)),
                                    false
                            );
                        }
                    }
                }
                state.activeDay = -1L;
                state.markDirty();
                syncAll(server);
                activeNightStartFullTime = -1L;
                firstNightMissionPendingCompletion = false;
            }
        }

        if (!active) {
            return;
        }

        spawnTickCounter += 10;
        if (spawnTickCounter >= 80) {
            spawnTickCounter = 0;
            spawnExtraNightMobs(overworld);
        }
    }

    private static boolean hasSurvivingTeamMember(MinecraftServer server) {
        List<ServerPlayerEntity> players = server.getPlayerManager().getPlayerList();
        if (players.isEmpty()) {
            return false;
        }
        for (ServerPlayerEntity sp : players) {
            if (sp.isAlive() && !sp.isSpectator() && !DownedStateManager.isDowned(sp)) {
                return true;
            }
        }
        return false;
    }

    private static void completeFirstArmandoNightMission(MinecraftServer server, StoryProgressionState story, int kills) {
        story.completeArmandoQuest();
        StoryProgressionState.broadcastToAll(server);

        Text rewardBanner = Text.literal("[Misión Completada · Armando el Orden] ")
                .formatted(Formatting.GREEN)
                .append(Text.literal("Derrotaron " + kills + " mobs y sobrevivieron a Armando el Orden. Aquí tienen su recompensa.")
                        .formatted(Formatting.YELLOW));
        Text repeatWarning = Text.literal("[Aviso Importante] ")
                .formatted(Formatting.GOLD)
                .append(Text.literal("Prepárense bien: la noche de Armando el Orden se repetirá una vez cada 7 noches (días 14, 21, 28...).")
                        .formatted(Formatting.AQUA));

        for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
            sp.sendMessage(rewardBanner, false);
            grantFirstNightRewardIfUnclaimed(sp, story);
            sp.sendMessage(repeatWarning, false);
            sp.playSoundToPlayer(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 0.95F, 1.05F);
            sp.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 75, 20));
            sp.networkHandler.sendPacket(new TitleS2CPacket(
                    Text.literal("NOCHE SUPERADA").formatted(Formatting.GOLD, Formatting.BOLD)
            ));
            sp.networkHandler.sendPacket(new SubtitleS2CPacket(
                    Text.literal("Se repetirá una vez cada 7 noches").formatted(Formatting.AQUA)
            ));
        }
    }

    public static void grantFirstNightRewardIfUnclaimed(ServerPlayerEntity player, StoryProgressionState story) {
        if (player == null || story == null || story.hasClaimedArmandoReward(player.getUuid())) {
            return;
        }
        story.markArmandoRewardClaimed(player.getUuid());
        giveOrDrop(player, new ItemStack(ModItem.TONY_COIN, 5));
        giveOrDrop(player, new ItemStack(ModItem.SCARLET_INGOT, 3));
        giveOrDrop(player, new ItemStack(ModItem.BOTIQUIN_TACTICO, 2));
        giveOrDrop(player, new ItemStack(Items.GOLDEN_APPLE, 2));
        player.addExperience(120);
        player.playSoundToPlayer(SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.85F, 1.15F);
    }

    private static void giveOrDrop(ServerPlayerEntity player, ItemStack stack) {
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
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

                RegistryEntry<Biome> biome = overworld.getBiome(spawnPos);
                EntityType<? extends HostileEntity> spawnType;
                int pick = rand.nextInt(20);
                if (pick <= 3) {
                    if (biome.matchesKey(BiomeKeys.DESERT)) {
                        spawnType = EntityType.HUSK;
                    } else if (rand.nextInt(7) == 0) {
                        spawnType = EntityType.ZOMBIE_VILLAGER;
                    } else {
                        spawnType = EntityType.ZOMBIE;
                    }
                } else if (pick <= 7) {
                    if (biome.matchesKey(BiomeKeys.SWAMP) || biome.matchesKey(BiomeKeys.MANGROVE_SWAMP)) {
                        spawnType = EntityType.BOGGED;
                    } else if (isSnowyBiome(biome)) {
                        spawnType = EntityType.STRAY;
                    } else {
                        spawnType = EntityType.SKELETON;
                    }
                } else if (pick <= 11) {
                    spawnType = EntityType.SPIDER;
                } else if (pick <= 15) {
                    spawnType = EntityType.CREEPER;
                } else if (pick <= 18) {
                    spawnType = EntityType.ENDERMAN;
                } else {
                    spawnType = EntityType.WITCH;
                }

                MobEntity extraMob = spawnType.create(overworld, SpawnReason.EVENT);
                if (extraMob != null) {
                    extraMob.refreshPositionAndAngles(sx + 0.5D, sy, sz + 0.5D, rand.nextFloat() * 360.0F, 0.0F);
                    overworld.spawnEntity(extraMob);
                }
            }
        }
    }

    private static boolean isSnowyBiome(RegistryEntry<Biome> biome) {
        return biome.matchesKey(BiomeKeys.SNOWY_PLAINS)
                || biome.matchesKey(BiomeKeys.ICE_SPIKES)
                || biome.matchesKey(BiomeKeys.SNOWY_TAIGA)
                || biome.matchesKey(BiomeKeys.FROZEN_RIVER)
                || biome.matchesKey(BiomeKeys.GROVE)
                || biome.matchesKey(BiomeKeys.SNOWY_SLOPES)
                || biome.matchesKey(BiomeKeys.FROZEN_PEAKS)
                || biome.matchesKey(BiomeKeys.JAGGED_PEAKS)
                || biome.matchesKey(BiomeKeys.SNOWY_BEACH);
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
        if (world == null || victim == null || source == null || world.getRegistryKey() != World.OVERWORLD) {
            return;
        }
        MinecraftServer server = world.getServer();
        if (server == null) {
            return;
        }
        ServerWorld overworld = server.getOverworld();
        if (overworld == null || !isArmandoNight(overworld)) {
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

        boolean isShadow = victim.getCommandTags().contains(SHADOW_TAG);
        if (isShadow) {
            ModAdvancements.grant(killer, "armando_cazador_sombras");
        }
        if (isShadow || WorldDayDifficultyManager.isScalableCommonMob(victim)) {
            State state = getState(overworld);
            state.nightKills++;
            state.markDirty();
            StoryProgressionState story = StoryProgressionState.get(server);
            if (story != null && !story.isArmandoQuestCompleted()) {
                int shown = Math.min(state.nightKills, state.nightRequired);
                Text progress = Text.literal("Armando el Orden: " + shown + "/" + state.nightRequired + " mobs")
                        .formatted(state.nightKills >= state.nightRequired ? Formatting.GREEN : Formatting.GOLD);
                for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                    sp.sendMessage(progress, true);
                }
                if (state.nightKills == state.nightRequired) {
                    for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                        sp.sendMessage(Text.literal("[Armando el Orden] ").formatted(Formatting.GOLD)
                                .append(Text.literal("Mínimo de mobs alcanzado. Ahora sobrevivan hasta el amanecer.")
                                        .formatted(Formatting.GREEN)), false);
                    }
                }
            }
            syncAll(server);
        }

        if (!isShadow) {
            return;
        }

        Random r = world.random;
        int stage = highestCompletedStageOrdinal(server);

        int lootingLevel = 0;
        var enchRegistry = world.getRegistryManager().getOptional(RegistryKeys.ENCHANTMENT);
        if (enchRegistry.isPresent()) {
            var lootingEntry = enchRegistry.get().getOptional(Enchantments.LOOTING);
            if (lootingEntry.isPresent()) {
                lootingLevel = EnchantmentHelper.getLevel(lootingEntry.get(), killer.getMainHandStack());
            }
        }

        // Fortuna reducida del botín sombrío para mantener la economía balanceada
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
                victim.dropStack(world, new ItemStack(ModItem.REFRESCO_LATA, 1));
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
}
