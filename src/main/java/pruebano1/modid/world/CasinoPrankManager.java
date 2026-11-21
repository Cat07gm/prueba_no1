package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModSounds;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.network.PrankClientStatePayload;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Controla los efectos temporales de los objetos de troleo ligero del Casino:
 * - Shot de Yakult (escala chiquita, gigante o cámara mareada).
 * - Anexador (inmoviliza 6 segundos con anuncio "Anexado").
 * - Token Fornait (confeti + impulso inofensivo con amortiguación de caída).
 */
public final class CasinoPrankManager {

    private static final Identifier YAKULT_SCALE_ID = Identifier.of(Prueba_no1.MOD_ID, "yakult_scale");
    private static final Identifier ANEXADO_SPEED_ID = Identifier.of(Prueba_no1.MOD_ID, "anexado_lock_speed");
    private static final Identifier ANEXADO_JUMP_ID = Identifier.of(Prueba_no1.MOD_ID, "anexado_lock_jump");

    private static final class PlayerPrankState {
        int yakultScaleTicks = 0;
        double yakultScaleDelta = 0.0D;
        int yakultDizzyTicks = 0;
        int anexadoTicks = 0;
        String anexadorName = "";
        int fallSafeTicks = 0;
    }

    private static final Map<UUID, PlayerPrankState> STATES = new ConcurrentHashMap<>();

    // Estado del lado cliente (sincronizado con PrankClientStatePayload)
    private static volatile int clientAnexadoTicks = 0;
    private static volatile String clientAnexadorName = "";
    private static volatile int clientYakultDizzyTicks = 0;

    private CasinoPrankManager() {
    }

    public static void applyYakultPrank(ServerWorld world, ServerPlayerEntity player) {
        PlayerPrankState state = STATES.computeIfAbsent(player.getUuid(), k -> new PlayerPrankState());
        world.playSound(
                null, player.getX(), player.getY(), player.getZ(),
                ModSounds.YAKULT_GULP, SoundCategory.PLAYERS, 0.9F, 1.1F
        );

        int roll = world.getRandom().nextInt(3);
        if (roll == 0) {
            state.yakultScaleTicks = 500; // 25s
            state.yakultScaleDelta = -0.58D; // escala final ~0.42
            state.yakultDizzyTicks = 0;
            applyScaleModifier(player, state.yakultScaleDelta);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 500, 0, false, true, true));
            player.sendMessage(
                    Text.literal("El Yakult estaba caducado y quedaste tamaño bolsillo").formatted(Formatting.LIGHT_PURPLE),
                    true
            );
        } else if (roll == 1) {
            state.yakultScaleTicks = 500; // 25s
            state.yakultScaleDelta = 0.85D; // escala final 1.85
            state.yakultDizzyTicks = 0;
            applyScaleModifier(player, state.yakultScaleDelta);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 500, 0, false, true, true));
            player.sendMessage(
                    Text.literal("Los lactobacilos mutaron y creciste como rotoplas").formatted(Formatting.GOLD),
                    true
            );
        } else {
            state.yakultScaleTicks = 0;
            state.yakultScaleDelta = 0.0D;
            removeScaleModifier(player);
            state.yakultDizzyTicks = 400; // 20s mareo visual
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 220, 0, false, true, true));
            player.sendMessage(
                    Text.literal("Ese Shot de Yakult traía piquete del Tony").formatted(Formatting.GREEN),
                    true
            );
        }
        syncClientState(player, state);
    }

    public static void applyAnexado(ServerWorld world, ServerPlayerEntity initiator, ServerPlayerEntity target) {
        PlayerPrankState state = STATES.computeIfAbsent(target.getUuid(), k -> new PlayerPrankState());
        state.anexadoTicks = 120; // 6 segundos
        state.anexadorName = initiator.getName().getString();
        applyAnexoLockModifiers(target);
        target.setVelocity(0.0D, Math.min(0.0D, target.getVelocity().y), 0.0D);
        target.velocityModified = true;
        target.stopRiding();

        world.playSound(
                null, target.getX(), target.getY(), target.getZ(),
                ModSounds.PLAYER_ANEXADO, SoundCategory.PLAYERS, 1.0F, 0.9F
        );
        world.spawnParticles(
                ParticleTypes.SMOKE,
                target.getX(), target.getBodyY(0.5D), target.getZ(),
                18, 0.4D, 0.6D, 0.4D, 0.02D
        );

        target.sendMessage(
                Text.literal("Anexado por " + state.anexadorName).formatted(Formatting.GOLD),
                false
        );
        target.networkHandler.sendPacket(new TitleFadeS2CPacket(5, 95, 20));
        target.networkHandler.sendPacket(new TitleS2CPacket(
                Text.literal("Anexado").formatted(Formatting.GOLD)
        ));
        target.networkHandler.sendPacket(new SubtitleS2CPacket(
                Text.literal("Traslado forzoso cortesía de " + state.anexadorName).formatted(Formatting.GRAY)
        ));
        initiator.sendMessage(
                Text.literal("Anexaste a " + target.getName().getString() + " por 6 segundos").formatted(Formatting.YELLOW),
                true
        );

        syncClientState(target, state);
    }

    public static void detonateTokenFornait(ServerWorld world, ServerPlayerEntity victim, boolean selfOpened) {
        PlayerPrankState state = STATES.computeIfAbsent(victim.getUuid(), k -> new PlayerPrankState());
        state.fallSafeTicks = 80;

        world.playSound(
                null, victim.getX(), victim.getY(), victim.getZ(),
                ModSounds.TOKEN_FORNAIT_POP, SoundCategory.PLAYERS, 1.1F, 1.1F
        );

        world.spawnParticles(
                ParticleTypes.FIREWORK,
                victim.getX(), victim.getBodyY(0.6D), victim.getZ(),
                36, 0.55D, 0.5D, 0.55D, 0.16D
        );
        world.spawnParticles(
                new DustParticleEffect(0x2CB5FF, 1.5F),
                victim.getX(), victim.getBodyY(0.6D), victim.getZ(),
                28, 0.65D, 0.55D, 0.65D, 0.08D
        );
        world.spawnParticles(
                new DustParticleEffect(0xF2C94C, 1.5F),
                victim.getX(), victim.getBodyY(0.6D), victim.getZ(),
                22, 0.65D, 0.55D, 0.65D, 0.08D
        );

        Vec3d look = victim.getRotationVector();
        double pushX = -look.x * 0.75D + (world.getRandom().nextDouble() - 0.5D) * 0.3D;
        double pushZ = -look.z * 0.75D + (world.getRandom().nextDouble() - 0.5D) * 0.3D;
        victim.addVelocity(pushX, 0.82D, pushZ);
        victim.velocityModified = true;

        victim.sendMessage(
                Text.literal(selfOpened
                        ? "Ese Token Fornait era más falso que promesa de campaña"
                        : "Caíste redondito por un Token Fornait falso").formatted(Formatting.AQUA),
                true
        );
    }

    public static void tick(MinecraftServer server) {
        if (server == null || STATES.isEmpty()) {
            return;
        }
        var it = STATES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, PlayerPrankState> entry = it.next();
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
            PlayerPrankState s = entry.getValue();
            if (player == null) {
                continue;
            }
            if (!player.isAlive()) {
                clearPlayerModifiers(player);
                s.yakultScaleTicks = 0;
                s.yakultDizzyTicks = 0;
                s.anexadoTicks = 0;
                s.fallSafeTicks = 0;
                syncClientState(player, s);
                it.remove();
                continue;
            }

            boolean dirtySync = false;

            if (s.yakultScaleTicks > 0) {
                s.yakultScaleTicks--;
                if (s.yakultScaleTicks == 0) {
                    s.yakultScaleDelta = 0.0D;
                    removeScaleModifier(player);
                }
            }

            if (s.yakultDizzyTicks > 0) {
                s.yakultDizzyTicks--;
                if (s.yakultDizzyTicks == 0) {
                    dirtySync = true;
                }
            }

            if (s.anexadoTicks > 0) {
                s.anexadoTicks--;
                player.setSprinting(false);
                Vec3d v = player.getVelocity();
                player.setVelocity(0.0D, Math.min(0.0D, v.y), 0.0D);
                player.velocityModified = true;
                if (s.anexadoTicks % 10 == 0) {
                    player.getServerWorld().spawnParticles(
                            ParticleTypes.CRIT,
                            player.getX(), player.getBodyY(0.5D), player.getZ(),
                            4, 0.3D, 0.45D, 0.3D, 0.02D
                    );
                }
                if (s.anexadoTicks == 0) {
                    s.anexadorName = "";
                    removeAnexoLockModifiers(player);
                    player.sendMessage(Text.literal("Saliste del anexo por buena conducta").formatted(Formatting.GREEN), true);
                    dirtySync = true;
                }
            }

            if (s.fallSafeTicks > 0) {
                s.fallSafeTicks--;
                player.fallDistance = 0.0F;
            }

            if (dirtySync) {
                syncClientState(player, s);
            }

            if (s.yakultScaleTicks <= 0 && s.yakultDizzyTicks <= 0 && s.anexadoTicks <= 0 && s.fallSafeTicks <= 0) {
                it.remove();
            }
        }
    }

    public static void onPlayerJoin(ServerPlayerEntity player) {
        PlayerPrankState s = STATES.get(player.getUuid());
        if (s == null) {
            clearPlayerModifiers(player);
            ServerPlayNetworking.send(player, new PrankClientStatePayload(0, "", 0));
            return;
        }
        if (s.yakultScaleTicks > 0 && Math.abs(s.yakultScaleDelta) > 0.001D) {
            applyScaleModifier(player, s.yakultScaleDelta);
        } else {
            removeScaleModifier(player);
        }
        if (s.anexadoTicks > 0) {
            applyAnexoLockModifiers(player);
        } else {
            removeAnexoLockModifiers(player);
        }
        syncClientState(player, s);
    }

    public static void onPlayerDisconnectOrDeath(ServerPlayerEntity player) {
        clearPlayerModifiers(player);
        STATES.remove(player.getUuid());
    }

    public static void clearServerCaches() {
        STATES.clear();
    }

    private static void clearPlayerModifiers(ServerPlayerEntity player) {
        removeScaleModifier(player);
        removeAnexoLockModifiers(player);
    }

    private static void applyScaleModifier(ServerPlayerEntity player, double delta) {
        EntityAttributeInstance scale = player.getAttributeInstance(EntityAttributes.SCALE);
        if (scale != null) {
            scale.removeModifier(YAKULT_SCALE_ID);
            scale.addTemporaryModifier(new EntityAttributeModifier(
                    YAKULT_SCALE_ID, delta, EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE
            ));
        }
    }

    private static void removeScaleModifier(ServerPlayerEntity player) {
        EntityAttributeInstance scale = player.getAttributeInstance(EntityAttributes.SCALE);
        if (scale != null) {
            scale.removeModifier(YAKULT_SCALE_ID);
        }
    }

    private static void applyAnexoLockModifiers(ServerPlayerEntity player) {
        EntityAttributeInstance speed = player.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(ANEXADO_SPEED_ID);
            speed.addTemporaryModifier(new EntityAttributeModifier(
                    ANEXADO_SPEED_ID, -1.0D, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            ));
        }
        EntityAttributeInstance jump = player.getAttributeInstance(EntityAttributes.JUMP_STRENGTH);
        if (jump != null) {
            jump.removeModifier(ANEXADO_JUMP_ID);
            jump.addTemporaryModifier(new EntityAttributeModifier(
                    ANEXADO_JUMP_ID, -1.0D, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
            ));
        }
    }

    private static void removeAnexoLockModifiers(ServerPlayerEntity player) {
        EntityAttributeInstance speed = player.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(ANEXADO_SPEED_ID);
        }
        EntityAttributeInstance jump = player.getAttributeInstance(EntityAttributes.JUMP_STRENGTH);
        if (jump != null) {
            jump.removeModifier(ANEXADO_JUMP_ID);
        }
    }

    private static void syncClientState(ServerPlayerEntity player, @Nullable PlayerPrankState s) {
        if (s == null) {
            ServerPlayNetworking.send(player, new PrankClientStatePayload(0, "", 0));
        } else {
            ServerPlayNetworking.send(player, new PrankClientStatePayload(s.anexadoTicks, s.anexadorName, s.yakultDizzyTicks));
        }
    }

    // ---- Cliente ----

    public static void applyClientPayload(PrankClientStatePayload payload) {
        if (payload == null) {
            clearClientState();
            return;
        }
        clientAnexadoTicks = Math.max(0, payload.anexadoTicks());
        clientAnexadorName = payload.anexadorName() != null ? payload.anexadorName() : "";
        clientYakultDizzyTicks = Math.max(0, payload.yakultDizzyTicks());
    }

    public static void tickClient() {
        if (clientAnexadoTicks > 0) {
            clientAnexadoTicks--;
        }
        if (clientYakultDizzyTicks > 0) {
            clientYakultDizzyTicks--;
        }
    }

    public static void clearClientState() {
        clientAnexadoTicks = 0;
        clientAnexadorName = "";
        clientYakultDizzyTicks = 0;
    }

    public static int getClientAnexadoTicks() {
        return clientAnexadoTicks;
    }

    public static String getClientAnexadorName() {
        return clientAnexadorName;
    }

    public static int getClientYakultDizzyTicks() {
        return clientYakultDizzyTicks;
    }

    public static boolean isOwnerInActiveAnexoCooldown(Entity entity) {
        return entity instanceof ServerPlayerEntity sp && STATES.containsKey(sp.getUuid()) && STATES.get(sp.getUuid()).anexadoTicks > 0;
    }
}
