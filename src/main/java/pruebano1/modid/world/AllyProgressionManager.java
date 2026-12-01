package pruebano1.modid.world;

import net.minecraft.component.EnchantmentEffectComponentTypes;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;
import pruebano1.modid.entity.AmloAllyEntity;
import pruebano1.modid.entity.CharlieKirkAllyEntity;
import pruebano1.modid.entity.PibbleEntity;
import pruebano1.modid.entity.ValiiUwuEntity;
import pruebano1.modid.inventory.PlayerPocketSlotAccess;
import pruebano1.modid.item.MarijuanaFoodHelper;
import pruebano1.modid.world.AllyProgressionState.RescueMissionRecord;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Gestión de estado y lógica del sistema. */
public final class AllyProgressionManager {

    public static final int MAX_FREE_GRACE_DEATHS = 3;
    public static final long RESCUE_COOLDOWN_TICKS = 72000L; // 3 días de juego

    private enum DeathOutcome {
        GRACE_KEEP_ALL,
        ALLY_RESCUE_LOOT_ONLY_XP_LOST,
        NORMAL_DROP
    }

    private static final Map<UUID, DeathOutcome> ACTIVE_DEATH_OUTCOME = new ConcurrentHashMap<>();
    private static final Map<UUID, String> LAST_RESPAWN_NOTE = new ConcurrentHashMap<>();

    private AllyProgressionManager() {
    }

    public static void clearServerCaches() {
        ACTIVE_DEATH_OUTCOME.clear();
        LAST_RESPAWN_NOTE.clear();
    }

    private static long currentWorldTime(@Nullable MinecraftServer server) {
        if (server == null || server.getOverworld() == null) {
            return 0L;
        }
        return server.getOverworld().getTimeOfDay();
    }

    private static long sanitizeCooldown(long until, long now, boolean pibble, AllyProgressionState state) {
        if (until > now + RESCUE_COOLDOWN_TICKS * 2L) {
            long clamped = now + RESCUE_COOLDOWN_TICKS;
            if (pibble) {
                state.setPibbleRescueCooldownUntilTick(clamped);
            } else {
                state.setValiiRescueCooldownUntilTick(clamped);
            }
            return clamped;
        }
        return until;
    }

    public static long getRescueCooldownTicksRemaining(@Nullable MinecraftServer server, String allyKey) {
        AllyProgressionState state = AllyProgressionState.get(server);
        if (state == null || server == null) {
            return 0L;
        }
        long now = currentWorldTime(server);
        if ("pibble".equals(allyKey)) {
            long until = sanitizeCooldown(state.getPibbleRescueCooldownUntilTick(), now, true, state);
            return Math.max(0L, until - now);
        }
        if ("valii_uwu".equals(allyKey)) {
            long until = sanitizeCooldown(state.getValiiRescueCooldownUntilTick(), now, false, state);
            return Math.max(0L, until - now);
        }
        return 0L;
    }

    public static int getAllyLevel(@Nullable MinecraftServer server, String allyKey) {
        AllyProgressionState state = AllyProgressionState.get(server);
        return state == null ? 1 : state.getAllyLevel(allyKey);
    }

    public static int getUpgradeCostCoins(int currentLevel) {
        return Math.max(4, 4 * currentLevel);
    }

    public static int getRequiredXpForNextLevel(int currentLevel) {
        return Math.max(100, currentLevel * 120);
    }

    /** Procesa el evento o acción solicitada. */
    public static boolean handlePlayerDeathDropInventory(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        if (world.getGameRules().getBoolean(GameRules.KEEP_INVENTORY) || player.isSpectator()) {
            ACTIVE_DEATH_OUTCOME.remove(player.getUuid());
            return false;
        }

        DeathOutcome already = ACTIVE_DEATH_OUTCOME.get(player.getUuid());
        if (already != null) {
            return already != DeathOutcome.NORMAL_DROP;
        }

        MinecraftServer server = player.getServer();
        AllyProgressionState state = AllyProgressionState.get(server);
        if (server == null || state == null) {
            return false;
        }

        int deathNum = state.incrementPlayerDeathCount(player.getUuid());
        if (deathNum <= MAX_FREE_GRACE_DEATHS) {
            ACTIVE_DEATH_OUTCOME.put(player.getUuid(), DeathOutcome.GRACE_KEEP_ALL);
            int remaining = MAX_FREE_GRACE_DEATHS - deathNum;
            LAST_RESPAWN_NOTE.put(
                    player.getUuid(),
                    "GRACE:" + deathNum + ":" + remaining
            );
            return true;
        }

        // Lógica de combate y habilidades
        String rescuerKey = pickAvailableRescuer(server, state);
        if (rescuerKey != null) {
            List<ItemStack> captured = captureAndClearAllLoot(player);
            if (!captured.isEmpty()) {
                long now = currentWorldTime(server);
                if ("pibble".equals(rescuerKey)) {
                    state.setPibbleRescueCooldownUntilTick(now + RESCUE_COOLDOWN_TICKS);
                } else {
                    state.setValiiRescueCooldownUntilTick(now + RESCUE_COOLDOWN_TICKS);
                }
                RescueMissionRecord rec = new RescueMissionRecord(
                        player.getUuid(),
                        rescuerKey,
                        world.getRegistryKey().getValue().toString(),
                        player.getX(),
                        player.getY() + 0.5D,
                        player.getZ(),
                        captured
                );
                state.addRescueMission(rec);
                ACTIVE_DEATH_OUTCOME.put(player.getUuid(), DeathOutcome.ALLY_RESCUE_LOOT_ONLY_XP_LOST);
                LAST_RESPAWN_NOTE.put(player.getUuid(), "RESCUE:" + rescuerKey);

                String allyName = "pibble".equals(rescuerKey) ? "Pibble" : "Valii Uwu";
                Text alert = Text.literal("[Rescate de Aliado] ").formatted(Formatting.LIGHT_PURPLE)
                        .append(Text.literal(allyName).formatted(Formatting.AQUA))
                        .append(Text.literal(" dejó todo lo que hacía y salió de inmediato por el loot de ").formatted(Formatting.GRAY))
                        .append(Text.literal(player.getName().getString()).formatted(Formatting.YELLOW))
                        .append(Text.literal(" (solo se perderá la experiencia).").formatted(Formatting.GRAY));
                for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                    sp.sendMessage(alert, false);
                }
                return true;
            }
        }

        ACTIVE_DEATH_OUTCOME.put(player.getUuid(), DeathOutcome.NORMAL_DROP);
        LAST_RESPAWN_NOTE.put(player.getUuid(), "LOSS");
        return false;
    }

    @Nullable
    private static String pickAvailableRescuer(MinecraftServer server, AllyProgressionState state) {
        long now = currentWorldTime(server);
        long pibbleUntil = sanitizeCooldown(state.getPibbleRescueCooldownUntilTick(), now, true, state);
        if (state.getAllyLevel("pibble") >= 2 && now >= pibbleUntil) {
            if (StoryNpcManager.findNpcByKey(server, "pibble") != null
                    || (server.getOverworld() != null && LobbyTowerWorldState.get(server.getOverworld()).isPibbleSpawned())) {
                return "pibble";
            }
        }

        long valiiUntil = sanitizeCooldown(state.getValiiRescueCooldownUntilTick(), now, false, state);
        if (state.getAllyLevel("valii_uwu") >= 2 && now >= valiiUntil) {
            LobbyTowerWorldState lobbyState = server.getOverworld() != null ? LobbyTowerWorldState.get(server.getOverworld()) : null;
            boolean valiiAlive = lobbyState == null || (!lobbyState.isValiiPendingRespawn() && lobbyState.isValiiSpawned());
            if (valiiAlive || StoryNpcManager.findNpcByKey(server, "valii_uwu") != null) {
                return "valii_uwu";
            }
        }
        return null;
    }

    private static List<ItemStack> captureAndClearAllLoot(ServerPlayerEntity player) {
        List<ItemStack> out = new ArrayList<>();
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack st = inv.getStack(i);
            if (!st.isEmpty()) {
                if (!EnchantmentHelper.hasAnyEnchantmentsWith(st, EnchantmentEffectComponentTypes.PREVENT_EQUIPMENT_DROP)) {
                    out.add(st.copy());
                }
                inv.setStack(i, ItemStack.EMPTY);
            }
        }
        if (player instanceof PlayerPocketSlotAccess pocketAccess) {
            ItemStack pocket = pocketAccess.pruebaNo1$getPocketStack();
            if (!pocket.isEmpty()) {
                if (!EnchantmentHelper.hasAnyEnchantmentsWith(pocket, EnchantmentEffectComponentTypes.PREVENT_EQUIPMENT_DROP)) {
                    out.add(pocket.copy());
                }
                pocketAccess.pruebaNo1$setPocketStack(ItemStack.EMPTY);
            }
        }
        inv.markDirty();
        return out;
    }

    public static boolean isSuppressingDropInventory(ServerPlayerEntity player) {
        DeathOutcome out = ACTIVE_DEATH_OUTCOME.get(player.getUuid());
        return out == DeathOutcome.GRACE_KEEP_ALL || out == DeathOutcome.ALLY_RESCUE_LOOT_ONLY_XP_LOST;
    }

    public static boolean shouldSuppressXpDrop(ServerPlayerEntity player) {
        return ACTIVE_DEATH_OUTCOME.get(player.getUuid()) == DeathOutcome.GRACE_KEEP_ALL;
    }

    public static boolean shouldKeepGraceOnRespawn(ServerPlayerEntity oldPlayer) {
        return ACTIVE_DEATH_OUTCOME.get(oldPlayer.getUuid()) == DeathOutcome.GRACE_KEEP_ALL;
    }

    public static boolean consumeGraceCopyOnRespawn(ServerPlayerEntity newPlayer, ServerPlayerEntity oldPlayer) {
        DeathOutcome out = ACTIVE_DEATH_OUTCOME.remove(oldPlayer.getUuid());
        if (out == DeathOutcome.GRACE_KEEP_ALL) {
            newPlayer.getInventory().clone(oldPlayer.getInventory());
            newPlayer.experienceLevel = oldPlayer.experienceLevel;
            newPlayer.totalExperience = oldPlayer.totalExperience;
            newPlayer.experienceProgress = oldPlayer.experienceProgress;
            newPlayer.setScore(oldPlayer.getScore());
            return true;
        }
        return false;
    }

    public static void onPlayerRespawn(ServerPlayerEntity player, boolean deadRespawn) {
        if (!deadRespawn) {
            return;
        }
        ACTIVE_DEATH_OUTCOME.remove(player.getUuid());
        String note = LAST_RESPAWN_NOTE.remove(player.getUuid());
        if (note == null) {
            return;
        }
        if (note.startsWith("GRACE:")) {
            String[] parts = note.split(":");
            String used = parts.length > 1 ? parts[1] : "?";
            String left = parts.length > 2 ? parts[2] : "0";
            if ("0".equals(left)) {
                player.sendMessage(
                        Text.literal("[Protección Inicial] Usaste tu última muerte sin pérdidas (3/3). Desde la siguiente perderás cosas salvo que Pibble o Valii Uwu estén en Nivel 2 con su rescate listo.")
                                .formatted(Formatting.GOLD),
                        false
                );
            } else {
                player.sendMessage(
                        Text.literal("[Protección Inicial] Conservaste todo tu inventario y experiencia (muerte " + used + "/3; te quedan " + left + ").")
                                .formatted(Formatting.GREEN),
                        false
                );
            }
        } else if (note.startsWith("RESCUE:")) {
            String key = note.substring("RESCUE:".length());
            String allyName = "pibble".equals(key) ? "Pibble" : "Valii Uwu";
            player.sendMessage(
                    Text.literal("[Rescate Nv. 2] " + allyName + " recuperó todas tus cosas y viene en camino a soltártelas (solo perdiste la experiencia).")
                            .formatted(Formatting.AQUA),
                    false
            );
        } else if ("LOSS".equals(note)) {
            MinecraftServer server = player.getServer();
            AllyProgressionState state = AllyProgressionState.get(server);
            int pibbleLv = state == null ? 1 : state.getAllyLevel("pibble");
            int valiiLv = state == null ? 1 : state.getAllyLevel("valii_uwu");
            String msg;
            if (pibbleLv < 2 && valiiLv < 2) {
                msg = "Se agotaron tus 3 muertes gratuitas. Sube a Pibble o Valii Uwu a Nivel 2 para activar el Rescate de Loot.";
            } else {
                msg = "Se agotaron tus 3 muertes gratuitas y Pibble/Valii están en enfriamiento de rescate.";
            }
            player.sendMessage(Text.literal("[Aviso] " + msg).formatted(Formatting.YELLOW), false);
        }
    }

    public static void tickServer(MinecraftServer server) {
        if (server == null) {
            return;
        }
        AllyProgressionState state = AllyProgressionState.get(server);
        if (state == null || state.getRescueMissions().isEmpty()) {
            return;
        }
        List<RescueMissionRecord> copy = new ArrayList<>(state.getRescueMissions());
        for (RescueMissionRecord rec : copy) {
            tickSingleRescue(server, state, rec);
        }
    }

    private static void tickSingleRescue(MinecraftServer server, AllyProgressionState state, RescueMissionRecord rec) {
        rec.timerTicks++;
        state.markDirty();

        LivingEntity ally = StoryNpcManager.findNpcByKey(server, rec.allyKey);
        ServerWorld deathWorld = resolveWorld(server, rec.deathDimId);

        if (rec.phase == 0) {
            if (rec.timerTicks == 1 && deathWorld != null) {
                ensureAllyAtLocation(server, ally, rec.allyKey, deathWorld, rec.deathX, rec.deathY, rec.deathZ);
            }
            if (rec.timerTicks % 10 == 0 && deathWorld != null) {
                deathWorld.spawnParticles(ParticleTypes.CLOUD, rec.deathX, rec.deathY + 0.4D, rec.deathZ,
                        8, 0.4D, 0.3D, 0.4D, 0.03D);
            }
            if (rec.timerTicks >= 45) {
                rec.phase = 1;
                rec.timerTicks = 0;
                state.markDirty();
            }
            return;
        }

        // Fase 1
        ServerPlayerEntity player = server.getPlayerManager().getPlayer(rec.playerUuid);
        if (player == null || !player.isAlive() || player.isRemoved()) {
            return;
        }
        if (rec.timerTicks < 15) {
            return;
        }

        ServerWorld targetWorld = player.getServerWorld();
        Vec3d ahead = player.getPos().add(player.getRotationVector().multiply(1.4D));
        double dropY = player.getY() + 0.55D;
        ensureAllyAtLocation(server, ally, rec.allyKey, targetWorld, ahead.x, dropY + 0.4D, ahead.z);

        for (ItemStack st : rec.lootStacks) {
            if (!st.isEmpty()) {
                ItemEntity drop = new ItemEntity(targetWorld, player.getX(), player.getY() + 0.35D, player.getZ(), st.copy());
                drop.setPickupDelay(0);
                drop.setOwner(player.getUuid());
                drop.setVelocity(
                        (targetWorld.random.nextDouble() - 0.5D) * 0.14D,
                        0.22D,
                        (targetWorld.random.nextDouble() - 0.5D) * 0.14D
                );
                targetWorld.spawnEntity(drop);
            }
        }

        targetWorld.spawnParticles(ParticleTypes.HEART, player.getX(), player.getBodyY(0.8D), player.getZ(),
                16, 0.55D, 0.5D, 0.55D, 0.04D);
        targetWorld.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.9F, 1.35F);

        String allyName = "pibble".equals(rec.allyKey) ? "Pibble" : "Valii Uwu";
        player.sendMessage(
                Text.literal("[" + allyName + "] ")
                        .formatted("pibble".equals(rec.allyKey) ? Formatting.AQUA : Formatting.LIGHT_PURPLE)
                        .append(Text.literal("¡Aquí tienes todas tus cosas de vuelta! Mi rescate entra en recarga por 3 días.")
                                .formatted(Formatting.GOLD)),
                false
        );

        state.removeRescueMission(rec);
    }

    private static void ensureAllyAtLocation(
            MinecraftServer server,
            @Nullable LivingEntity ally,
            String allyKey,
            ServerWorld destWorld,
            double x,
            double y,
            double z
    ) {
        if (ally == null || !ally.isAlive()) {
            return;
        }
        destWorld.getChunk(BlockPos.ofFloored(x, y, z));
        ally.teleport(destWorld, x, y + 0.4D, z, Set.of(), ally.getYaw(), 0.0F, false);
        ally.setVelocity(Vec3d.ZERO);
        if (ally instanceof PibbleEntity pibble) {
            PibbleManager.updateTrackedLocation(destWorld, pibble);
        } else if (ally instanceof ValiiUwuEntity valii) {
            ValiiUwuManager.updateTrackedLocation(destWorld, valii);
        }
    }

    @Nullable
    private static ServerWorld resolveWorld(MinecraftServer server, String dimId) {
        Identifier id = Identifier.tryParse(dimId);
        return id == null ? server.getOverworld() : server.getWorld(RegistryKey.of(RegistryKeys.WORLD, id));
    }

    /** Método auxiliar del módulo. */
    public static void awardCombatXpNearby(ServerWorld world, LivingEntity killed, DamageSource source) {
        if (!(killed instanceof HostileEntity) || source == null || world.getServer() == null) {
            return;
        }
        AllyProgressionState state = AllyProgressionState.get(world.getServer());
        if (state == null) {
            return;
        }
        int gain = Math.max(8, Math.min(45, (int) (killed.getMaxHealth() / 4.0F)));
        for (LivingEntity nearby : world.getEntitiesByClass(LivingEntity.class, killed.getBoundingBox().expand(24.0D), LivingEntity::isAlive)) {
            String key = resolveAllyKey(nearby);
            if (key == null) {
                continue;
            }
            addXpAndMaybeLevelUp(world.getServer(), nearby, key, resolveAllyDisplayName(key), gain);
        }
    }

    public static void tryUpgradeAllyByMenu(ServerPlayerEntity player, LivingEntity ally, String allyKey, String displayName) {
        MinecraftServer server = player.getServer();
        AllyProgressionState state = AllyProgressionState.get(server);
        if (server == null || state == null) {
            return;
        }
        int level = state.getAllyLevel(allyKey);
        if (level >= AllyProgressionState.MAX_LEVEL) {
            player.sendMessage(Text.literal(displayName + " ya alcanzó el nivel máximo (Nv. " + level + ").").formatted(Formatting.GOLD), true);
            return;
        }

        int coinCost = getUpgradeCostCoins(level);
        if (!player.isCreative()) {
            if (!consumeItemCount(player, ModItem.TONY_COIN, coinCost)) {
                if (!consumeMarijuanaInfusedFoods(player, 2)) {
                    player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 0.8F, 0.7F);
                    player.sendMessage(
                            Text.literal("Para subir a " + displayName + " a Nv. " + (level + 1) + " necesitas " + coinCost + " Tony Coins o 2 comidas potenciadas con marijuana.")
                                    .formatted(Formatting.YELLOW),
                            false
                    );
                    return;
                }
            }
        }

        int nextLevel = level + 1;
        state.setAllyLevel(allyKey, nextLevel);
        state.setAllyXp(allyKey, 0);
        applyAllyLevelStats(ally, nextLevel);

        ServerWorld sw = player.getServerWorld();
        sw.spawnParticles(ParticleTypes.FIREWORK, ally.getX(), ally.getBodyY(0.8D), ally.getZ(), 22, 0.45D, 0.45D, 0.45D, 0.08D);
        sw.playSound(null, ally.getX(), ally.getY(), ally.getZ(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.NEUTRAL, 1.0F, 1.25F);

        Text msg = Text.literal("[Aliado +] ").formatted(Formatting.GOLD)
                .append(Text.literal(displayName).formatted(Formatting.AQUA))
                .append(Text.literal(" subió a Nivel " + nextLevel + "/5!").formatted(Formatting.GREEN));
        player.sendMessage(msg, false);
        if (nextLevel == 2 && ("pibble".equals(allyKey) || "valii_uwu".equals(allyKey))) {
            player.sendMessage(
                    Text.literal("¡Habilidad Nv. 2 desbloqueada! Si mueres desde la 4.ª muerte, " + displayName + " irá por TODO tu loot (perdiendo solo la experiencia; cooldown 3 días).")
                            .formatted(Formatting.LIGHT_PURPLE),
                    false
            );
        }
    }

    private static void addXpAndMaybeLevelUp(MinecraftServer server, LivingEntity ally, String allyKey, String displayName, int gain) {
        AllyProgressionState state = AllyProgressionState.get(server);
        if (state == null) {
            return;
        }
        int level = state.getAllyLevel(allyKey);
        if (level >= AllyProgressionState.MAX_LEVEL) {
            return;
        }
        int xp = state.getAllyXp(allyKey) + gain;
        int req = getRequiredXpForNextLevel(level);
        if (xp >= req) {
            xp -= req;
            int nextLevel = Math.min(AllyProgressionState.MAX_LEVEL, level + 1);
            state.setAllyLevel(allyKey, nextLevel);
            applyAllyLevelStats(ally, nextLevel);
            Text msg = Text.literal("[Aliado +] ").formatted(Formatting.GOLD)
                    .append(Text.literal(displayName + " subió a Nivel " + nextLevel + "/5 por experiencia de combate!").formatted(Formatting.GREEN));
            for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                sp.sendMessage(msg, false);
            }
            if (nextLevel == 2 && ("pibble".equals(allyKey) || "valii_uwu".equals(allyKey))) {
                Text unlock = Text.literal("¡Habilidad Nv. 2 desbloqueada en " + displayName + ": Rescate de Loot (cooldown 3 días)!")
                        .formatted(Formatting.LIGHT_PURPLE);
                for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
                    sp.sendMessage(unlock, false);
                }
            }
        }
        state.setAllyXp(allyKey, xp);
    }

    public static void applyAllyLevelStats(LivingEntity ally, int level) {
        int extraLevels = Math.max(0, level - 1);
        EntityAttributeInstance hp = ally.getAttributeInstance(EntityAttributes.MAX_HEALTH);
        if (hp != null) {
            double base = 40.0D;
            if (ally instanceof ValiiUwuEntity) base = 60.0D;
            else if (ally instanceof CharlieKirkAllyEntity || ally instanceof AmloAllyEntity) base = 120.0D;
            hp.setBaseValue(Math.max(hp.getBaseValue(), base + extraLevels * 15.0D));
            ally.setHealth(ally.getMaxHealth());
        }
        EntityAttributeInstance dmg = ally.getAttributeInstance(EntityAttributes.ATTACK_DAMAGE);
        if (dmg != null && extraLevels > 0) {
            dmg.setBaseValue(Math.max(dmg.getBaseValue(), 7.0D + extraLevels * 2.5D));
        }
        ally.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 100, 1, false, true, false));
    }

    @Nullable
    private static String resolveAllyKey(LivingEntity entity) {
        if (entity instanceof PibbleEntity) return "pibble";
        if (entity instanceof ValiiUwuEntity) return "valii_uwu";
        if (entity instanceof CharlieKirkAllyEntity) return "charlie_kirk_ally";
        if (entity instanceof AmloAllyEntity) return "amlo_ally";
        return null;
    }

    private static String resolveAllyDisplayName(String key) {
        return switch (key) {
            case "pibble" -> "Pibble";
            case "valii_uwu" -> "Valii Uwu";
            case "charlie_kirk_ally" -> "Charlie Kirk";
            case "amlo_ally" -> "AMLO";
            default -> "Aliado";
        };
    }

    private static boolean consumeItemCount(ServerPlayerEntity player, net.minecraft.item.Item item, int count) {
        PlayerInventory inv = player.getInventory();
        int total = 0;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack st = inv.getStack(i);
            if (st.isOf(item)) {
                total += st.getCount();
            }
        }
        if (total < count) {
            return false;
        }
        int remaining = count;
        for (int i = 0; i < inv.size() && remaining > 0; i++) {
            ItemStack st = inv.getStack(i);
            if (st.isOf(item)) {
                int take = Math.min(remaining, st.getCount());
                st.decrement(take);
                remaining -= take;
            }
        }
        inv.markDirty();
        return true;
    }

    private static boolean consumeMarijuanaInfusedFoods(ServerPlayerEntity player, int count) {
        PlayerInventory inv = player.getInventory();
        int total = 0;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack st = inv.getStack(i);
            if (MarijuanaFoodHelper.isMarijuanaInfused(st)) {
                total += st.getCount();
            }
        }
        if (total < count) {
            return false;
        }
        int remaining = count;
        for (int i = 0; i < inv.size() && remaining > 0; i++) {
            ItemStack st = inv.getStack(i);
            if (MarijuanaFoodHelper.isMarijuanaInfused(st)) {
                int take = Math.min(remaining, st.getCount());
                st.decrement(take);
                remaining -= take;
            }
        }
        inv.markDirty();
        return true;
    }
}
