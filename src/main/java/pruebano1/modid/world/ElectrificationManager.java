package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.UpdateSelectedSlotS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModEffects;
import pruebano1.modid.network.ElectrifiedPlayersSyncPayload;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Gestiona la electrificación en servidor, el daño extra a equipo y la sincronización multijugador. */
public final class ElectrificationManager {

    public static final int STUN_DURATION_TICKS = 15; // 0.75 segundos (< 1s)
    private static final long REAPPLY_COOLDOWN_TICKS = 45L; // 2.25s entre descargas de mobs

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    private static final class ServerRecord {
        final UUID playerUuid;
        int ticksRemaining;
        int maxTicks;
        final int lockedSlot;
        final int seed;
        int elapsedTicks = 0;

        ServerRecord(UUID playerUuid, int ticksRemaining, int maxTicks, int lockedSlot, int seed) {
            this.playerUuid = playerUuid;
            this.ticksRemaining = ticksRemaining;
            this.maxTicks = maxTicks;
            this.lockedSlot = lockedSlot;
            this.seed = seed;
        }
    }

    private static final Map<UUID, ServerRecord> SERVER_ELECTRIFIED = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_MOB_ELECTRIFY_TICK = new ConcurrentHashMap<>();
    private static final Set<UUID> CLIENT_MIRROR_UUIDS = ConcurrentHashMap.newKeySet();

    private static boolean clientHadEntriesLastSync = false;
    private static int syncTicker = 0;

    private ElectrificationManager() {
    }

    public static void setClientElectrifiedUuids(Collection<UUID> uuids) {
        CLIENT_MIRROR_UUIDS.clear();
        if (uuids != null) {
            CLIENT_MIRROR_UUIDS.addAll(uuids);
        }
    }

    public static void clearClientMirror() {
        CLIENT_MIRROR_UUIDS.clear();
    }

    public static boolean isElectrified(@Nullable PlayerEntity player) {
        if (player == null || !player.isAlive()) {
            return false;
        }
        if (player.getWorld().isClient()) {
            return CLIENT_MIRROR_UUIDS.contains(player.getUuid())
                    || player.hasStatusEffect(ModEffects.ELECTRIFICATION);
        }
        return SERVER_ELECTRIFIED.containsKey(player.getUuid())
                || player.hasStatusEffect(ModEffects.ELECTRIFICATION);
    }

    public static int getLockedSlot(@Nullable PlayerEntity player) {
        if (player == null) {
            return 0;
        }
        ServerRecord rec = SERVER_ELECTRIFIED.get(player.getUuid());
        if (rec != null) {
            return rec.lockedSlot;
        }
        return MathHelper.clamp(player.getInventory().selectedSlot, 0, 8);
    }

    private static boolean isElectrificationAllowedForPlayer(@Nullable ServerPlayerEntity player) {
        if (player == null || !player.isAlive()
                || player.isCreative() || player.isSpectator() || DownedStateManager.isDowned(player)) {
            return false;
        }
        if (!(player.getWorld() instanceof ServerWorld sw) || sw.getRegistryKey() != net.minecraft.world.World.OVERWORLD) {
            return false;
        }
        if (StoryDialogueManager.isPlayerInStoryBox(player)) {
            return false;
        }
        net.minecraft.util.math.BlockPos pos = player.getBlockPos();
        if (LobbyTowerManager.isProtected(sw, pos)
                || DrafteaCasinoManager.isInSafeZone(sw, pos)
                || DrafteaCasinoManager.isProtectedBlock(sw, pos)
                || pruebano1.modid.Prueba_no1.isPosInAnyModDungeon(sw, pos)
                || WhiteHousePrisonManager.isProtectedPrisonBlock(sw, pos)
                || AntiLonTerryDungeonManager.isProtectedBlock(sw, pos)) {
            return false;
        }
        return !ArmandoElOrdenManager.isArmandoNight(sw)
                && !DesarmandoElDesordenManager.isDesarmandoNight(sw)
                && !NocheRedsManager.isNocheRedsActive(sw);
    }

    public static boolean tryElectrifyFromMobAttack(ServerWorld world, @Nullable ServerPlayerEntity player) {
        if (world == null || !isElectrificationAllowedForPlayer(player)
                || !StoryActInterludeManager.hasActiveChromicStormNear(world, player.getBlockPos(), 64.0D)) {
            return false;
        }
        MinecraftServer server = world.getServer();
        if (server == null) {
            return false;
        }
        UUID uuid = player.getUuid();
        long now = world.getTime();
        Long last = LAST_MOB_ELECTRIFY_TICK.get(uuid);
        if (last != null && now >= last && now - last < REAPPLY_COOLDOWN_TICKS) {
            return false;
        }
        LAST_MOB_ELECTRIFY_TICK.put(uuid, now);

        int lockedSlot = MathHelper.clamp(player.getInventory().selectedSlot, 0, 8);
        int seed = world.random.nextInt();

        player.stopUsingItem();
        player.setSprinting(false);
        player.addStatusEffect(new StatusEffectInstance(
                ModEffects.ELECTRIFICATION,
                STUN_DURATION_TICKS,
                0,
                false,
                true,
                true
        ));

        SERVER_ELECTRIFIED.put(uuid, new ServerRecord(uuid, STUN_DURATION_TICKS, STUN_DURATION_TICKS, lockedSlot, seed));
        applyEquipmentDurabilityShock(player, 0);

        world.playSound(null, player.getX(), player.getY() + 0.9D, player.getZ(),
                SoundEvents.ENTITY_BREEZE_CHARGE, SoundCategory.PLAYERS, 0.85F, 1.45F);
        world.playSound(null, player.getX(), player.getY() + 0.9D, player.getZ(),
                SoundEvents.ENCHANT_THORNS_HIT, SoundCategory.PLAYERS, 0.90F, 1.35F);
        world.playSound(null, player.getX(), player.getY() + 0.9D, player.getZ(),
                SoundEvents.BLOCK_COPPER_BULB_TURN_ON, SoundCategory.PLAYERS, 1.0F, 1.50F);

        world.spawnParticles(
                ParticleTypes.ELECTRIC_SPARK,
                player.getX(), player.getBodyY(0.55D), player.getZ(),
                20, 0.42D, 0.55D, 0.42D, 0.14D
        );

        syncAll(server, true);
        return true;
    }

    private static void applyEquipmentDurabilityShock(ServerPlayerEntity player, int amplifier) {
        if (player.isCreative()) {
            return;
        }
        int amp = Math.max(0, amplifier);
        boolean damagedAny = false;

        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = player.getEquippedStack(slot);
            if (!stack.isEmpty() && stack.isDamageable()) {
                int armorDmg = MathHelper.clamp(Math.round(stack.getMaxDamage() * 0.025F), 4, 24) + amp * 4;
                stack.damage(armorDmg, player, slot);
                damagedAny = true;
            }
        }

        ItemStack mainHand = player.getMainHandStack();
        if (!mainHand.isEmpty() && mainHand.isDamageable()) {
            int heldDmg = MathHelper.clamp(Math.round(mainHand.getMaxDamage() * 0.02F), 5, 36) + amp * 6;
            mainHand.damage(heldDmg, player, EquipmentSlot.MAINHAND);
            damagedAny = true;
        }

        ItemStack offHand = player.getOffHandStack();
        if (!offHand.isEmpty() && offHand.isDamageable()) {
            int offDmg = MathHelper.clamp(Math.round(offHand.getMaxDamage() * 0.02F), 5, 36) + amp * 6;
            offHand.damage(offDmg, player, EquipmentSlot.OFFHAND);
            damagedAny = true;
        }

        if (damagedAny) {
            player.getInventory().markDirty();
            player.playerScreenHandler.sendContentUpdates();
        }
    }

    public static void tickServer(MinecraftServer server) {
        if (server == null) {
            return;
        }
        if (SERVER_ELECTRIFIED.isEmpty() && !clientHadEntriesLastSync && server.getTicks() % 5 != 0) {
            return;
        }

        boolean changed = false;

        // Detecta si algún jugador recibió el efecto mediante comando u otra vía; limpia en zonas protegidas o eventos especiales.
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            StatusEffectInstance effect = player.getStatusEffect(ModEffects.ELECTRIFICATION);
            if (!isElectrificationAllowedForPlayer(player)) {
                if (effect != null) {
                    player.removeStatusEffect(ModEffects.ELECTRIFICATION);
                }
                if (SERVER_ELECTRIFIED.remove(player.getUuid()) != null) {
                    changed = true;
                }
                continue;
            }
            if (effect != null && effect.getDuration() > 0 && !SERVER_ELECTRIFIED.containsKey(player.getUuid())) {
                int dur = Math.max(1, effect.getDuration());
                int locked = MathHelper.clamp(player.getInventory().selectedSlot, 0, 8);
                int seed = player.getServerWorld().random.nextInt();
                SERVER_ELECTRIFIED.put(player.getUuid(), new ServerRecord(player.getUuid(), dur, dur, locked, seed));
                applyEquipmentDurabilityShock(player, effect.getAmplifier());
                changed = true;
            }
        }

        if (SERVER_ELECTRIFIED.isEmpty()) {
            if (clientHadEntriesLastSync) {
                syncAll(server, true);
            }
            return;
        }

        Iterator<Map.Entry<UUID, ServerRecord>> it = SERVER_ELECTRIFIED.entrySet().iterator();
        while (it.hasNext()) {
            ServerRecord rec = it.next().getValue();
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(rec.playerUuid);
            if (!isElectrificationAllowedForPlayer(player)) {
                if (player != null) {
                    player.removeStatusEffect(ModEffects.ELECTRIFICATION);
                }
                it.remove();
                changed = true;
                continue;
            }
            StatusEffectInstance effect = player.getStatusEffect(ModEffects.ELECTRIFICATION);
            if (effect == null || effect.getDuration() <= 0) {
                it.remove();
                changed = true;
                continue;
            }

            rec.ticksRemaining = effect.getDuration();
            rec.maxTicks = Math.max(rec.maxTicks, rec.ticksRemaining);

            player.setSprinting(false);
            player.stopUsingItem();

            if (player.getInventory().selectedSlot != rec.lockedSlot) {
                player.getInventory().selectedSlot = rec.lockedSlot;
                if (player.networkHandler != null) {
                    player.networkHandler.sendPacket(new UpdateSelectedSlotS2CPacket(rec.lockedSlot));
                }
            }

            if (rec.elapsedTicks >= 1) {
                Vec3d vel = player.getVelocity();
                double vy = Math.min(0.0D, vel.y);
                if (vel.x != 0.0D || vel.z != 0.0D || vel.y > 0.0D) {
                    player.setVelocity(0.0D, vy, 0.0D);
                    player.velocityModified = true;
                }
            }

            if ((rec.elapsedTicks & 1) == 0) {
                player.getServerWorld().spawnParticles(
                        ParticleTypes.ELECTRIC_SPARK,
                        player.getX(), player.getBodyY(0.55D), player.getZ(),
                        4, 0.36D, 0.55D, 0.36D, 0.06D
                );
            }

            rec.elapsedTicks++;
        }

        syncTicker++;
        if (changed || syncTicker >= 3) {
            syncTicker = 0;
            syncAll(server, changed);
        }
    }

    public static void onPlayerJoin(ServerPlayerEntity player) {
        if (player != null) {
            ServerPlayNetworking.send(player, buildPayload());
        }
    }

    public static void onPlayerDeathOrDisconnect(ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        UUID uuid = player.getUuid();
        boolean removed = SERVER_ELECTRIFIED.remove(uuid) != null;
        LAST_MOB_ELECTRIFY_TICK.remove(uuid);
        if (removed && player.getServer() != null) {
            syncAll(player.getServer(), true);
        }
    }

    public static void clearServerCaches() {
        SERVER_ELECTRIFIED.clear();
        LAST_MOB_ELECTRIFY_TICK.clear();
        clientHadEntriesLastSync = false;
        syncTicker = 0;
    }

    private static ElectrifiedPlayersSyncPayload buildPayload() {
        List<ElectrifiedPlayersSyncPayload.Entry> entries = new ArrayList<>(SERVER_ELECTRIFIED.size());
        for (ServerRecord r : SERVER_ELECTRIFIED.values()) {
            entries.add(new ElectrifiedPlayersSyncPayload.Entry(
                    r.playerUuid,
                    r.ticksRemaining,
                    r.maxTicks,
                    r.lockedSlot,
                    r.seed
            ));
        }
        return new ElectrifiedPlayersSyncPayload(entries);
    }

    private static void syncAll(MinecraftServer server, boolean force) {
        if (server == null) {
            return;
        }
        ElectrifiedPlayersSyncPayload payload = buildPayload();
        boolean hasEntries = !payload.entries().isEmpty();
        if (!force && !hasEntries && !clientHadEntriesLastSync) {
            return;
        }
        clientHadEntriesLastSync = hasEntries;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(player, payload);
        }
    }
}
