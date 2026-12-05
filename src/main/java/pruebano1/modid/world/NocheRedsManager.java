package pruebano1.modid.world;

import com.mojang.brigadier.CommandDispatcher;
import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.BambooBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CactusBlock;
import net.minecraft.block.CocoaBlock;
import net.minecraft.block.CropBlock;
import net.minecraft.block.Fertilizable;
import net.minecraft.block.NetherWartBlock;
import net.minecraft.block.SaplingBlock;
import net.minecraft.block.StemBlock;
import net.minecraft.block.SugarCaneBlock;
import net.minecraft.block.SweetBerryBushBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.Monster;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.ParticleTypes;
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
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;
import pruebano1.modid.ModEffects;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.block.ExploreSaplingBlock;
import pruebano1.modid.block.FruitLeavesBlock;
import pruebano1.modid.network.NocheRedsSyncPayload;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Evento nocturno aleatorio "Noche reds" (1 vez cada 7 noches):
 * - Ilumina la noche con la luna personalizada de Reds.
 * - Otorga "Efecto reds" a todos los jugadores (repara herramientas en mano y armadura puesta).
 * - Debilita a cualquier enemigo con efectos negativos.
 * - Acelera el crecimiento de cultivos cercanos incluso sin antorchas.
 */
public final class NocheRedsManager {

    private static final String STATE_KEY = Prueba_no1.MOD_ID + "_noche_reds";
    private static boolean lastActive = false;
    private static int pulseTimer = 0;
    private static int cropTimer = 0;

    private NocheRedsManager() {
    }

    public static final class State extends PersistentState {
        public static final Type<State> TYPE = new Type<>(State::new, State::fromNbt, null);

        private final Long2LongMap scheduledDayByWeek = new Long2LongOpenHashMap();
        private long forcedActiveDay = -1L;

        public State() {
            this.scheduledDayByWeek.defaultReturnValue(-1L);
        }

        public static State fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
            State state = new State();
            state.forcedActiveDay = nbt.contains("ForcedActiveDay") ? nbt.getLong("ForcedActiveDay") : -1L;
            if (nbt.contains("Weeks", NbtElement.LIST_TYPE)) {
                NbtList list = nbt.getList("Weeks", NbtElement.COMPOUND_TYPE);
                for (int i = 0; i < list.size(); i++) {
                    NbtCompound entry = list.getCompound(i);
                    state.scheduledDayByWeek.put(entry.getLong("Week"), entry.getLong("Day"));
                }
            }
            return state;
        }

        @Override
        public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
            nbt.putLong("ForcedActiveDay", this.forcedActiveDay);
            NbtList list = new NbtList();
            for (Long2LongMap.Entry e : this.scheduledDayByWeek.long2LongEntrySet()) {
                NbtCompound tag = new NbtCompound();
                tag.putLong("Week", e.getLongKey());
                tag.putLong("Day", e.getLongValue());
                list.add(tag);
            }
            nbt.put("Weeks", list);
            return nbt;
        }

        public synchronized long getOrRollDayForWeek(long weekIndex, Random random) {
            long existing = this.scheduledDayByWeek.get(weekIndex);
            if (existing > 0L) {
                return existing;
            }
            // Cada bloque de 7 días reserva el día múltiplo de 7 para Armando el Orden;
            // elegimos 1 noche aleatoria entre los demás días de la semana.
            long weekStartDay = weekIndex * 7L + 1L;
            long chosen;
            if (weekIndex == 0L) {
                chosen = 2L + random.nextInt(5); // Días 2..6 en la primera semana
            } else {
                chosen = weekStartDay + random.nextInt(6); // Días [weekStart .. weekStart+5]
            }
            this.scheduledDayByWeek.put(weekIndex, chosen);
            this.markDirty();
            return chosen;
        }

        public synchronized long getForcedActiveDay() {
            return this.forcedActiveDay;
        }

        public synchronized void setForcedActiveDay(long day) {
            if (this.forcedActiveDay != day) {
                this.forcedActiveDay = day;
                this.markDirty();
            }
        }
    }

    public static State getState(ServerWorld overworld) {
        return overworld.getPersistentStateManager().getOrCreate(State.TYPE, STATE_KEY);
    }

    public static void clearServerCaches() {
        lastActive = false;
        pulseTimer = 0;
        cropTimer = 0;
    }

    public static boolean isNocheRedsActive(ServerWorld overworld) {
        if (overworld == null || overworld.getRegistryKey() != World.OVERWORLD) {
            return false;
        }
        if (ArmandoElOrdenManager.isArmandoNight(overworld)) {
            return false;
        }
        long todFull = Math.max(0L, overworld.getTimeOfDay());
        long day = (todFull / 24000L) + 1L;
        long timeOfDay = Math.floorMod(todFull, 24000L);
        if (timeOfDay < 13000L || timeOfDay >= 23000L) {
            return false;
        }
        if (DesarmandoElDesordenManager.isDesarmandoDay(overworld, day)) {
            return false;
        }
        State state = getState(overworld);
        if (state.getForcedActiveDay() == day) {
            return true;
        }
        long weekIndex = (day - 1L) / 7L;
        long scheduledDay = state.getOrRollDayForWeek(weekIndex, overworld.random);
        return scheduledDay == day;
    }

    public static void onPlayerJoin(ServerPlayerEntity player) {
        if (player == null || player.getServer() == null) {
            return;
        }
        ServerWorld overworld = player.getServer().getOverworld();
        boolean active = isNocheRedsActive(overworld);
        ServerPlayNetworking.send(player, new NocheRedsSyncPayload(active));
        if (active && player.isAlive() && !player.isSpectator()) {
            applyRedsBlessing(player);
        }
    }

    public static void onEntityLoaded(Entity entity, ServerWorld world) {
        if (entity == null || world == null || world.isClient() || world.getServer() == null) {
            return;
        }
        if (isNocheRedsActive(world.getServer().getOverworld()) && isEnemyEntity(entity)) {
            applyEnemyDebuffs((LivingEntity) entity);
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

        if (!lastActive && server.getTicks() % 20 != 0) {
            return;
        }

        boolean active = isNocheRedsActive(overworld);
        if (active != lastActive) {
            lastActive = active;
            NocheRedsSyncPayload sync = new NocheRedsSyncPayload(active);
            for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                ServerPlayNetworking.send(sp, sync);
            }

            if (active) {
                long day = (Math.max(0L, overworld.getTimeOfDay()) / 24000L) + 1L;
                Text startMsg = Text.literal("[" + day + " · NOCHE REDS] ")
                        .formatted(Formatting.RED, Formatting.BOLD)
                        .append(Text.literal("¡La Noche reds ilumina el cielo! La noche es más clara, los cultivos crecen acelerados, los enemigos se debilitan y todos reciben Efecto reds.")
                                .formatted(Formatting.GOLD));
                for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                    sp.sendMessage(startMsg, false);
                    sp.playSoundToPlayer(SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.AMBIENT, 0.85F, 1.18F);
                    sp.networkHandler.sendPacket(new TitleFadeS2CPacket(10, 65, 20));
                    sp.networkHandler.sendPacket(new TitleS2CPacket(
                            Text.literal("NOCHE REDS").formatted(Formatting.RED, Formatting.BOLD)
                    ));
                    sp.networkHandler.sendPacket(new SubtitleS2CPacket(
                            Text.literal("Efecto reds activo · Cultivos acelerados · Enemigos debilitados")
                                    .formatted(Formatting.GOLD)
                    ));
                }
                applyPlayersAndEnemiesPulse(server);
            } else {
                State state = getState(overworld);
                state.setForcedActiveDay(-1L);
                Text endMsg = Text.literal("[Noche reds] ")
                        .formatted(Formatting.RED)
                        .append(Text.literal("Sale el sol y concluye el resplandor de la Noche reds.")
                                .formatted(Formatting.GRAY));
                for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                    sp.sendMessage(endMsg, false);
                }
            }
        }

        if (!active) {
            return;
        }

        pulseTimer++;
        if (pulseTimer >= 80) {
            pulseTimer = 0;
            applyPlayersAndEnemiesPulse(server);
        }

        cropTimer++;
        if (cropTimer >= 30) {
            cropTimer = 0;
            accelerateNearbyCrops(overworld);
        }
    }

    private static void applyPlayersAndEnemiesPulse(MinecraftServer server) {
        Set<UUID> debuffed = new HashSet<>();
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (!player.isAlive() || player.isSpectator()) {
                continue;
            }
            applyRedsBlessing(player);
            ServerWorld world = player.getServerWorld();
            for (LivingEntity enemy : world.getEntitiesByClass(
                    LivingEntity.class,
                    player.getBoundingBox().expand(48.0D),
                    NocheRedsManager::isEnemyEntity
            )) {
                if (debuffed.add(enemy.getUuid())) {
                    applyEnemyDebuffs(enemy);
                }
            }
        }
    }

    private static void applyRedsBlessing(ServerPlayerEntity player) {
        player.addStatusEffect(new StatusEffectInstance(
                ModEffects.EFECTO_REDS,
                20 * 12,
                0,
                true,
                false,
                true
        ));
    }

    private static boolean isEnemyEntity(Entity entity) {
        return entity instanceof LivingEntity living
                && living.isAlive()
                && entity instanceof Monster;
    }

    private static void applyEnemyDebuffs(LivingEntity enemy) {
        enemy.addStatusEffect(new StatusEffectInstance(
                StatusEffects.WEAKNESS,
                20 * 8,
                0,
                true,
                true,
                true
        ));
        enemy.addStatusEffect(new StatusEffectInstance(
                StatusEffects.SLOWNESS,
                20 * 8,
                0,
                true,
                true,
                true
        ));
    }

    private static void accelerateNearbyCrops(ServerWorld overworld) {
        Random rand = overworld.random;
        BlockPos.Mutable mutable = new BlockPos.Mutable();
        for (ServerPlayerEntity player : overworld.getPlayers()) {
            if (!player.isAlive() || player.isSpectator()) {
                continue;
            }
            BlockPos center = player.getBlockPos();
            for (int i = 0; i < 24; i++) {
                int px = center.getX() + rand.nextInt(65) - 32;
                int py = center.getY() + rand.nextInt(13) - 6;
                int pz = center.getZ() + rand.nextInt(65) - 32;
                if (!overworld.isChunkLoaded(px >> 4, pz >> 4)) {
                    continue;
                }
                mutable.set(px, py, pz);
                BlockState state = overworld.getBlockState(mutable);
                if (state.isAir()) {
                    continue;
                }
                Block block = state.getBlock();
                BlockPos immutable = null;

                if (block instanceof CropBlock crop) {
                    if (!crop.isMature(state)) {
                        immutable = mutable.toImmutable();
                        overworld.setBlockState(immutable, crop.withAge(crop.getAge(state) + 1), Block.NOTIFY_LISTENERS);
                        spawnGrowthSparkle(overworld, immutable);
                    }
                } else if (block instanceof StemBlock || block instanceof SweetBerryBushBlock
                        || block instanceof CocoaBlock || block instanceof BambooBlock) {
                    if (block instanceof Fertilizable fert && fert.isFertilizable(overworld, mutable, state)) {
                        immutable = mutable.toImmutable();
                        fert.grow(overworld, rand, immutable, state);
                        spawnGrowthSparkle(overworld, immutable);
                    }
                } else if (block instanceof SaplingBlock || block instanceof ExploreSaplingBlock) {
                    if (rand.nextInt(4) == 0 && block instanceof Fertilizable fert && fert.isFertilizable(overworld, mutable, state)) {
                        immutable = mutable.toImmutable();
                        fert.grow(overworld, rand, immutable, state);
                        spawnGrowthSparkle(overworld, immutable);
                    }
                } else if (block instanceof FruitLeavesBlock) {
                    if (state.get(FruitLeavesBlock.FRUITING) && !state.get(FruitLeavesBlock.RIPE)) {
                        immutable = mutable.toImmutable();
                        overworld.setBlockState(immutable, state.with(FruitLeavesBlock.RIPE, true), Block.NOTIFY_LISTENERS);
                        spawnGrowthSparkle(overworld, immutable);
                    }
                } else if (block instanceof SugarCaneBlock || block instanceof CactusBlock || block instanceof NetherWartBlock) {
                    immutable = mutable.toImmutable();
                    state.randomTick(overworld, immutable, rand);
                }
            }
        }
    }

    private static void spawnGrowthSparkle(ServerWorld world, BlockPos pos) {
        world.spawnParticles(
                ParticleTypes.HAPPY_VILLAGER,
                pos.getX() + 0.5D,
                pos.getY() + 0.55D,
                pos.getZ() + 0.5D,
                2,
                0.25D,
                0.20D,
                0.25D,
                0.01D
        );
    }

    public static void registerCommands(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(
                CommandManager.literal("nochereds")
                        .requires(source -> source.hasPermissionLevel(2))
                        .then(CommandManager.literal("activar")
                                .executes(ctx -> {
                                    ServerWorld ow = ctx.getSource().getServer().getOverworld();
                                    long curDay = (Math.max(0L, ow.getTimeOfDay()) / 24000L) + 1L;
                                    if (curDay >= 7L && curDay % 7L == 0L) {
                                        curDay++;
                                    }
                                    long tod = Math.floorMod(ow.getTimeOfDay(), 24000L);
                                    if (tod < 13000L || tod >= 23000L || ((Math.max(0L, ow.getTimeOfDay()) / 24000L) + 1L) != curDay) {
                                        ow.setTimeOfDay((curDay - 1L) * 24000L + 13200L);
                                    }
                                    getState(ow).setForcedActiveDay(curDay);
                                    final long activeDay = curDay;
                                    ctx.getSource().sendFeedback(
                                            () -> Text.literal("[Admin] Noche reds activada en Día " + activeDay + ".")
                                                    .formatted(Formatting.RED),
                                            true
                                    );
                                    return 1;
                                })
                        )
                        .then(CommandManager.literal("desactivar")
                                .executes(ctx -> {
                                    ServerWorld ow = ctx.getSource().getServer().getOverworld();
                                    getState(ow).setForcedActiveDay(-1L);
                                    long curDay = (Math.max(0L, ow.getTimeOfDay()) / 24000L) + 1L;
                                    ow.setTimeOfDay((curDay - 1L) * 24000L + 23100L);
                                    ctx.getSource().sendFeedback(
                                            () -> Text.literal("[Admin] Noche reds finalizada.")
                                                    .formatted(Formatting.YELLOW),
                                            true
                                    );
                                    return 1;
                                })
                        )
                        .then(CommandManager.literal("estado")
                                .executes(ctx -> {
                                    ServerWorld ow = ctx.getSource().getServer().getOverworld();
                                    long day = (Math.max(0L, ow.getTimeOfDay()) / 24000L) + 1L;
                                    long week = (day - 1L) / 7L;
                                    long scheduled = getState(ow).getOrRollDayForWeek(week, ow.random);
                                    boolean active = isNocheRedsActive(ow);
                                    ctx.getSource().sendFeedback(
                                            () -> Text.literal("[Noche reds] Día actual: " + day
                                                            + " | Programada en esta semana: Día " + scheduled
                                                            + " | Activa ahora: " + (active ? "Sí" : "No"))
                                                    .formatted(Formatting.GOLD),
                                            false
                                    );
                                    return 1;
                                })
                        )
        );
    }
}
