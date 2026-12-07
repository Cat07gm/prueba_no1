package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.FireworkRocketEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.network.AstralitaSpikeChargePayload;

import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AstralitaSpikeChargeManager {

    public static final int MAX_STACKS = 10;
    public static final float MAX_CHARGE = 10.0F;
    public static final double DAMAGE_PER_STACK = 0.8D;
    private static final long GAIN_COOLDOWN_TICKS = 3L;
    public static final int HOLD_TICKS = 160;
    public static final int FULL_DECAY_TICKS = 160;
    private static final float DECAY_PER_TICK = MAX_CHARGE / (float) FULL_DECAY_TICKS;
    private static final String SPIKE_COUNTED_TAG = "prueba_no1_spike_counted";
    private static final Identifier ATTACK_MODIFIER_ID =
            Identifier.of(Prueba_no1.MOD_ID, "astralita_back_spike_damage");

    private static final Map<UUID, ChargeState> SERVER_STATES = new ConcurrentHashMap<>();
    private static final Map<UUID, ClientChargeState> CLIENT_STATES = new ConcurrentHashMap<>();

    private static final class ChargeState {
        float charge;
        int holdTicks;
        boolean decaying;
        int syncTicks;
        long lastGainTick = Long.MIN_VALUE;
    }

    private static final class ClientChargeState {
        float targetCharge;
        boolean decaying;
        float prevDisplayRatio;
        float displayRatio;
    }

    private AstralitaSpikeChargeManager() {
    }

    private static boolean isValidWearer(@Nullable PlayerEntity player) {
        return player != null
                && player.isAlive()
                && !player.isSpectator()
                && !DownedStateManager.isDowned(player)
                && player.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItem.ASTRALITA_CROMICA_CHESTPLATE);
    }

    /** Incrementa paso a paso la carga al acertar un golpe válido con la pechera equipada. */
    public static void onAfterEntityDamaged(
            @Nullable LivingEntity victim,
            @Nullable DamageSource source,
            float baseDamageTaken,
            boolean blocked
    ) {
        if (blocked || baseDamageTaken <= 0.0F || victim == null || source == null
                || !(victim.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }
        if (victim instanceof ServerPlayerEntity hurtPlayer && isValidWearer(hurtPlayer)) {
            Entity attacker = source.getAttacker();
            if (attacker != null && attacker != hurtPlayer) {
                refreshCombatHold(hurtPlayer);
            }
        }
        handlePlayerOffensiveHit(victim, source, serverWorld);
    }

    /** Incrementa o refresca la carga incluso si el golpe o disparo mata al objetivo. */
    public static void onAfterEntityKilled(
            @Nullable ServerWorld serverWorld,
            @Nullable LivingEntity victim,
            @Nullable DamageSource source
    ) {
        if (serverWorld == null || victim == null || source == null) {
            return;
        }
        handlePlayerOffensiveHit(victim, source, serverWorld);
    }

    private static void handlePlayerOffensiveHit(LivingEntity victim, DamageSource source, ServerWorld serverWorld) {
        if (source.isOf(DamageTypes.THORNS)) {
            return;
        }
        if (source.isOf(DamageTypes.INDIRECT_MAGIC) && !(source.getSource() instanceof ProjectileEntity)) {
            return;
        }
        Entity rawAttacker = source.getAttacker();
        if (rawAttacker == null && source.getSource() instanceof ProjectileEntity projectile) {
            rawAttacker = projectile.getOwner();
        }
        if (!(rawAttacker instanceof ServerPlayerEntity player) || player == victim) {
            return;
        }
        if (source.getSource() instanceof ProjectileEntity proj) {
            if (proj.getCommandTags().contains(SPIKE_COUNTED_TAG)) {
                refreshCombatHold(player);
                return;
            }
            proj.addCommandTag(SPIKE_COUNTED_TAG);
            gainCharge(player, serverWorld);
            return;
        }
        gainCharge(player, serverWorld);
    }

    /** Incrementa paso a paso la carga al disparar cualquier proyectil con la pechera equipada. */
    public static void onEntityLoad(@Nullable Entity entity, @Nullable ServerWorld serverWorld) {
        if (serverWorld == null || !(entity instanceof ProjectileEntity projectile)) {
            return;
        }
        if (projectile instanceof FishingBobberEntity) {
            return;
        }
        if (projectile instanceof FireworkRocketEntity fw && !fw.wasShotAtAngle()) {
            return;
        }
        if (projectile.age > 1 || projectile.getCommandTags().contains(SPIKE_COUNTED_TAG)) {
            return;
        }
        if (projectile.getOwner() instanceof ServerPlayerEntity player) {
            projectile.addCommandTag(SPIKE_COUNTED_TAG);
            gainCharge(player, serverWorld);
        }
    }

    private static void refreshCombatHold(ServerPlayerEntity player) {
        if (!isValidWearer(player)) {
            return;
        }
        UUID uuid = player.getUuid();
        ChargeState state = SERVER_STATES.get(uuid);
        if (state != null && state.charge > 0.0F) {
            state.holdTicks = HOLD_TICKS;
            if (state.decaying) {
                state.decaying = false;
                state.syncTicks = 0;
                broadcastCharge(player.getServer(), uuid, state.charge, false);
            }
        }
    }

    private static void gainCharge(ServerPlayerEntity player, ServerWorld serverWorld) {
        if (!isValidWearer(player)) {
            return;
        }

        UUID uuid = player.getUuid();
        ChargeState state = SERVER_STATES.computeIfAbsent(uuid, ignored -> new ChargeState());
        boolean wasDecaying = state.decaying;
        state.holdTicks = HOLD_TICKS;
        state.decaying = false;
        state.syncTicks = 0;

        long nowTick = serverWorld.getTime();
        if (nowTick < state.lastGainTick || (nowTick - state.lastGainTick) >= GAIN_COOLDOWN_TICKS) {
            state.lastGainTick = nowTick;
            float next = Math.min(MAX_CHARGE, state.charge + 1.0F);
            if (next > state.charge + 1.0E-4F || wasDecaying) {
                state.charge = next;
                applyAttackModifier(player, state.charge, true);
                broadcastCharge(player.getServer(), uuid, state.charge, false);
            }
        } else if (wasDecaying) {
            broadcastCharge(player.getServer(), uuid, state.charge, false);
        }
    }

    /** Mantiene el modificador sincronizado y decae gradualmente las cargas fuera de combate. */
    public static void tickServer(@Nullable MinecraftServer server) {
        if (server == null) {
            return;
        }
        boolean periodicModCheck = (server.getTicks() % 40 == 0);
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            UUID uuid = player.getUuid();
            ChargeState state = SERVER_STATES.get(uuid);
            if (state == null && !periodicModCheck) {
                continue;
            }
            boolean validWearer = isValidWearer(player);

            if (!validWearer) {
                if (state != null || periodicModCheck) {
                    applyAttackModifier(player, 0.0F, true);
                }
                if (state != null) {
                    boolean hadCharge = state.charge > 0.0F;
                    SERVER_STATES.remove(uuid);
                    if (hadCharge) {
                        broadcastCharge(server, uuid, 0.0F, false);
                    }
                }
                continue;
            }

            if (state != null && state.charge > 0.0F) {
                if (state.holdTicks > 0) {
                    state.holdTicks--;
                    applyAttackModifier(player, state.charge, false);
                    if (state.holdTicks == 0) {
                        state.decaying = true;
                        state.syncTicks = 0;
                        broadcastCharge(server, uuid, state.charge, true);
                    }
                } else {
                    state.decaying = true;
                    state.charge = Math.max(0.0F, state.charge - DECAY_PER_TICK);
                    if (state.charge <= 1.0E-4F) {
                        state.charge = 0.0F;
                        applyAttackModifier(player, 0.0F, true);
                        SERVER_STATES.remove(uuid);
                        broadcastCharge(server, uuid, 0.0F, false);
                    } else {
                        if (server.getTicks() % 4 == 0) {
                            applyAttackModifier(player, state.charge, true);
                        }
                        state.syncTicks++;
                        if (state.syncTicks >= 20) {
                            state.syncTicks = 0;
                            broadcastCharge(server, uuid, state.charge, true);
                        }
                    }
                }
            } else {
                applyAttackModifier(player, 0.0F, false);
            }
        }
    }

    public static float getProjectileBonusDamage(@Nullable DamageSource source, @Nullable LivingEntity victim) {
        if (source == null || victim == null || !(source.getSource() instanceof ProjectileEntity projectile)) {
            return 0.0F;
        }
        if (source.isOf(DamageTypes.THORNS) || source.isOf(DamageTypes.INDIRECT_MAGIC)) {
            return 0.0F;
        }
        Entity attacker = source.getAttacker();
        if (attacker == null) {
            attacker = projectile.getOwner();
        }
        if (!(attacker instanceof ServerPlayerEntity player) || player == victim || !isValidWearer(player)) {
            return 0.0F;
        }
        ChargeState state = SERVER_STATES.get(player.getUuid());
        if (state == null || state.charge <= 0.0F) {
            return 0.0F;
        }
        float bonus = (float) (state.charge * DAMAGE_PER_STACK);
        if (projectile instanceof PersistentProjectileEntity) {
            bonus *= MathHelper.clamp((float) (projectile.getVelocity().length() / 2.5D), 0.25F, 1.0F);
        }
        return bonus;
    }

    public static void onPlayerJoin(@Nullable ServerPlayerEntity joined) {
        if (joined == null || SERVER_STATES.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, ChargeState> entry : SERVER_STATES.entrySet()) {
            ChargeState state = entry.getValue();
            if (state.charge > 0.0F) {
                ServerPlayNetworking.send(joined, new AstralitaSpikeChargePayload(entry.getKey(), state.charge, state.decaying));
            }
        }
    }

    public static void onPlayerDisconnectOrDeath(@Nullable ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        applyAttackModifier(player, 0.0F, true);
        UUID uuid = player.getUuid();
        ChargeState removed = SERVER_STATES.remove(uuid);
        if (removed != null && removed.charge > 0.0F) {
            broadcastCharge(player.getServer(), uuid, 0.0F, false);
        }
    }

    public static void clearServerCaches() {
        SERVER_STATES.clear();
    }

    public static void applyClientPayload(@Nullable AstralitaSpikeChargePayload payload) {
        if (payload == null || payload.playerUuid() == null) {
            return;
        }
        float clamped = MathHelper.clamp(payload.charge(), 0.0F, MAX_CHARGE);
        if (clamped <= 0.0F && !payload.decaying()) {
            ClientChargeState existing = CLIENT_STATES.get(payload.playerUuid());
            if (existing != null) {
                existing.targetCharge = 0.0F;
                existing.decaying = false;
            }
            return;
        }
        ClientChargeState state = CLIENT_STATES.computeIfAbsent(payload.playerUuid(), ignored -> new ClientChargeState());
        state.targetCharge = clamped;
        state.decaying = payload.decaying();
    }

    public static void tickClient(boolean paused) {
        if (paused || CLIENT_STATES.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, ClientChargeState>> it = CLIENT_STATES.entrySet().iterator();
        while (it.hasNext()) {
            ClientChargeState st = it.next().getValue();
            st.prevDisplayRatio = st.displayRatio;
            if (st.decaying) {
                st.targetCharge = Math.max(0.0F, st.targetCharge - DECAY_PER_TICK);
            }
            float goalRatio = MathHelper.clamp(st.targetCharge / MAX_CHARGE, 0.0F, 1.0F);
            float rate = goalRatio >= st.displayRatio ? 0.38F : 0.28F;
            st.displayRatio += (goalRatio - st.displayRatio) * rate;
            if (goalRatio <= 0.0F && st.displayRatio < 0.001F) {
                it.remove();
            }
        }
    }

    public static void clearClientCache() {
        CLIENT_STATES.clear();
    }

    public static float getClientChargeRatio(@Nullable PlayerEntity player) {
        return getClientChargeRatio(player, 1.0F);
    }

    public static float getClientChargeRatio(@Nullable PlayerEntity player, float tickDelta) {
        if (!isValidWearer(player)) {
            return 0.0F;
        }
        ClientChargeState state = CLIENT_STATES.get(player.getUuid());
        if (state == null) {
            return 0.0F;
        }
        return MathHelper.clamp(MathHelper.lerp(tickDelta, state.prevDisplayRatio, state.displayRatio), 0.0F, 1.0F);
    }

    private static void applyAttackModifier(ServerPlayerEntity player, float charge, boolean forceUpdate) {
        EntityAttributeInstance inst = player.getAttributeInstance(EntityAttributes.ATTACK_DAMAGE);
        if (inst == null) {
            return;
        }
        double targetBonus = charge > 0.0F ? charge * DAMAGE_PER_STACK : 0.0D;
        EntityAttributeModifier existing = inst.getModifier(ATTACK_MODIFIER_ID);
        if (targetBonus <= 0.0001D) {
            if (existing != null) {
                inst.removeModifier(ATTACK_MODIFIER_ID);
            }
            return;
        }
        double tolerance = forceUpdate ? 0.001D : 0.20D;
        if (existing != null && Math.abs(existing.value() - targetBonus) <= tolerance) {
            return;
        }
        if (existing != null) {
            inst.removeModifier(ATTACK_MODIFIER_ID);
        }
        inst.addTemporaryModifier(new EntityAttributeModifier(
                ATTACK_MODIFIER_ID,
                targetBonus,
                EntityAttributeModifier.Operation.ADD_VALUE
        ));
    }

    private static void broadcastCharge(@Nullable MinecraftServer server, UUID playerUuid, float charge, boolean decaying) {
        if (server == null) {
            return;
        }
        AstralitaSpikeChargePayload payload = new AstralitaSpikeChargePayload(playerUuid, charge, decaying);
        for (ServerPlayerEntity recipient : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(recipient, payload);
        }
    }
}
