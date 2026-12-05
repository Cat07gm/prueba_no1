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

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Gestión de estado y lógica del sistema. */
public final class AstralitaSpikeChargeManager {

    public static final int MAX_STACKS = 10;
    public static final double DAMAGE_PER_STACK = 0.8D;
    private static final long HIT_COOLDOWN_TICKS = 4L;
    private static final int HOLD_TICKS = 400;
    private static final int DECAY_INTERVAL_TICKS = 50;
    private static final String SPIKE_COUNTED_TAG = "prueba_no1_spike_counted";
    private static final Identifier ATTACK_MODIFIER_ID =
            Identifier.of(Prueba_no1.MOD_ID, "astralita_back_spike_damage");

    private static final Map<UUID, ChargeState> SERVER_STATES = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> CLIENT_STACKS = new ConcurrentHashMap<>();

    private static final class ChargeState {
        int stacks;
        int decayTicks;
        long lastGainTick = Long.MIN_VALUE;
    }

    private AstralitaSpikeChargeManager() {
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
        if (source.isOf(DamageTypes.THORNS)) {
            return;
        }
        Entity rawAttacker = source.getAttacker();
        if (rawAttacker == null && source.getSource() instanceof ProjectileEntity projectile) {
            rawAttacker = projectile.getOwner();
        }
        if (!(rawAttacker instanceof ServerPlayerEntity player) || player == victim) {
            return;
        }
        gainStack(player, serverWorld);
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
            gainStack(player, serverWorld);
        }
    }

    private static void gainStack(ServerPlayerEntity player, ServerWorld serverWorld) {
        if (!player.isAlive()
                || player.isSpectator()
                || DownedStateManager.isDowned(player)
                || !player.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItem.ASTRALITA_CROMICA_CHESTPLATE)) {
            return;
        }

        UUID uuid = player.getUuid();
        ChargeState state = SERVER_STATES.computeIfAbsent(uuid, ignored -> new ChargeState());
        state.decayTicks = HOLD_TICKS;

        long nowTick = serverWorld.getTime();
        if (nowTick < state.lastGainTick || (nowTick - state.lastGainTick) >= HIT_COOLDOWN_TICKS) {
            state.lastGainTick = nowTick;
            if (state.stacks < MAX_STACKS) {
                state.stacks++;
                applyAttackModifier(player, state.stacks);
                broadcastStacks(player.getServer(), uuid, state.stacks);
            }
        }
    }

    /** Mantiene el modificador sincronizado y decae gradualmente las cargas fuera de combate. */
    public static void tickServer(@Nullable MinecraftServer server) {
        if (server == null) {
            return;
        }
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            UUID uuid = player.getUuid();
            ChargeState state = SERVER_STATES.get(uuid);
            boolean validWearer = player.isAlive()
                    && !player.isSpectator()
                    && !DownedStateManager.isDowned(player)
                    && player.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItem.ASTRALITA_CROMICA_CHESTPLATE);

            if (!validWearer) {
                applyAttackModifier(player, 0);
                if (state != null) {
                    boolean hadStacks = state.stacks > 0;
                    SERVER_STATES.remove(uuid);
                    if (hadStacks) {
                        broadcastStacks(server, uuid, 0);
                    }
                }
                continue;
            }

            if (state != null && state.stacks > 0) {
                applyAttackModifier(player, state.stacks);
                state.decayTicks--;
                if (state.decayTicks <= 0) {
                    state.stacks--;
                    applyAttackModifier(player, state.stacks);
                    broadcastStacks(server, uuid, state.stacks);
                    if (state.stacks > 0) {
                        state.decayTicks = DECAY_INTERVAL_TICKS;
                    } else {
                        SERVER_STATES.remove(uuid);
                    }
                }
            } else {
                applyAttackModifier(player, 0);
            }
        }
    }

    public static void onPlayerJoin(@Nullable ServerPlayerEntity joined) {
        if (joined == null || SERVER_STATES.isEmpty()) {
            return;
        }
        for (Map.Entry<UUID, ChargeState> entry : SERVER_STATES.entrySet()) {
            int stacks = entry.getValue().stacks;
            if (stacks > 0) {
                ServerPlayNetworking.send(joined, new AstralitaSpikeChargePayload(entry.getKey(), stacks));
            }
        }
    }

    public static void onPlayerDisconnectOrDeath(@Nullable ServerPlayerEntity player) {
        if (player == null) {
            return;
        }
        applyAttackModifier(player, 0);
        UUID uuid = player.getUuid();
        ChargeState removed = SERVER_STATES.remove(uuid);
        if (removed != null && removed.stacks > 0) {
            broadcastStacks(player.getServer(), uuid, 0);
        }
    }

    public static void clearServerCaches() {
        SERVER_STATES.clear();
    }

    public static void applyClientPayload(@Nullable AstralitaSpikeChargePayload payload) {
        if (payload == null || payload.playerUuid() == null) {
            return;
        }
        int clamped = MathHelper.clamp(payload.stacks(), 0, MAX_STACKS);
        if (clamped <= 0) {
            CLIENT_STACKS.remove(payload.playerUuid());
        } else {
            CLIENT_STACKS.put(payload.playerUuid(), clamped);
        }
    }

    public static void clearClientCache() {
        CLIENT_STACKS.clear();
    }

    public static float getClientChargeRatio(@Nullable PlayerEntity player) {
        if (player == null
                || !player.isAlive()
                || player.isSpectator()
                || !player.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItem.ASTRALITA_CROMICA_CHESTPLATE)) {
            return 0.0F;
        }
        int stacks = CLIENT_STACKS.getOrDefault(player.getUuid(), 0);
        return MathHelper.clamp((float) stacks / (float) MAX_STACKS, 0.0F, 1.0F);
    }

    private static void applyAttackModifier(ServerPlayerEntity player, int stacks) {
        EntityAttributeInstance inst = player.getAttributeInstance(EntityAttributes.ATTACK_DAMAGE);
        if (inst == null) {
            return;
        }
        double targetBonus = stacks > 0 ? stacks * DAMAGE_PER_STACK : 0.0D;
        EntityAttributeModifier existing = inst.getModifier(ATTACK_MODIFIER_ID);
        if (targetBonus <= 0.0001D) {
            if (existing != null) {
                inst.removeModifier(ATTACK_MODIFIER_ID);
            }
            return;
        }
        if (existing != null && Math.abs(existing.value() - targetBonus) <= 0.0001D) {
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

    private static void broadcastStacks(@Nullable MinecraftServer server, UUID playerUuid, int stacks) {
        if (server == null) {
            return;
        }
        AstralitaSpikeChargePayload payload = new AstralitaSpikeChargePayload(playerUuid, stacks);
        for (ServerPlayerEntity recipient : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(recipient, payload);
        }
    }
}
