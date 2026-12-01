package pruebano1.modid.world;

import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Gestión de estado y lógica del sistema. */
public final class EncyclopediaBuffManager {

    private static final Identifier EXPLORE_HP_MOD_ID = Identifier.of(Prueba_no1.MOD_ID, "exploration_codex_max_health");
    private static final Identifier EXPLORE_SPEED_MOD_ID = Identifier.of(Prueba_no1.MOD_ID, "exploration_codex_speed");

    private static final Map<UUID, Integer> LAST_NOTIFIED_TIER = new ConcurrentHashMap<>();

    private EncyclopediaBuffManager() {
    }

    public static void clearServerCaches() {
        LAST_NOTIFIED_TIER.clear();
    }

    public static void tickServer(MinecraftServer server) {
        if (server == null || server.getTicks() % 100 != 0) {
            return;
        }
        DungeonProgressionState state = DungeonProgressionState.get(server);
        if (state == null) {
            return;
        }
        int total = Math.max(1, DungeonProgressionState.EXPLORATION_ENTRY_IDS.size());

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if (!player.isAlive() || player.isSpectator()) {
                continue;
            }
            int discovered = state.countPersonalExplorationDiscovered(player.getUuid());
            int percent = Math.min(100, (discovered * 100) / total);
            int tier = computeTier(percent);
            applyPersonalBuffs(player, tier, percent, discovered, total);
        }
    }

    public static int computeTier(int percent) {
        if (percent >= 100) return 4;
        if (percent >= 75) return 3;
        if (percent >= 50) return 2;
        if (percent >= 25) return 1;
        return 0;
    }

    private static void applyPersonalBuffs(ServerPlayerEntity player, int tier, int percent, int discovered, int total) {
        double bonusHp = switch (tier) {
            case 4 -> 8.0D;
            case 3 -> 6.0D;
            case 2 -> 4.0D;
            case 1 -> 2.0D;
            default -> 0.0D;
        };
        double bonusSpeed = switch (tier) {
            case 4 -> 0.10D;
            case 3 -> 0.08D;
            case 2 -> 0.06D;
            case 1 -> 0.04D;
            default -> 0.0D;
        };

        syncAttributeModifier(player.getAttributeInstance(EntityAttributes.MAX_HEALTH), EXPLORE_HP_MOD_ID, bonusHp);
        syncAttributeModifier(player.getAttributeInstance(EntityAttributes.MOVEMENT_SPEED), EXPLORE_SPEED_MOD_ID, bonusSpeed);

        if (tier >= 2) {
            int hasteAmp = tier >= 4 ? 1 : 0;
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.HASTE, 220, hasteAmp, true, false, false));
        }
        if (tier >= 3) {
            int luckAmp = tier >= 4 ? 1 : 0;
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.LUCK, 220, luckAmp, true, false, false));
        }
        if (tier >= 4) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 220, 0, true, false, false));
        }

        UUID uuid = player.getUuid();
        Integer prev = LAST_NOTIFIED_TIER.get(uuid);
        if (prev == null) {
            LAST_NOTIFIED_TIER.put(uuid, tier);
        } else if (tier > prev) {
            LAST_NOTIFIED_TIER.put(uuid, tier);
            player.playSoundToPlayer(SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.75F, 1.2F);
            player.sendMessage(
                    Text.literal("[Enciclopedia · Exploración " + percent + "% (" + discovered + "/" + total + ")] ")
                            .formatted(Formatting.GREEN)
                            .append(Text.literal("Desbloqueaste tu buff personal Nivel " + tier + ": " + tierSummary(tier))
                                    .formatted(Formatting.GOLD)),
                    false
            );
        }
    }

    private static void syncAttributeModifier(
            EntityAttributeInstance instance,
            Identifier id,
            double value
    ) {
        if (instance == null) {
            return;
        }
        EntityAttributeModifier existing = instance.getModifier(id);
        if (value <= 0.0D) {
            if (existing != null) {
                instance.removeModifier(id);
            }
            return;
        }
        if (existing == null || Math.abs(existing.value() - value) > 0.0001D) {
            if (existing != null) {
                instance.removeModifier(id);
            }
            EntityAttributeModifier.Operation op = id.equals(EXPLORE_HP_MOD_ID)
                    ? EntityAttributeModifier.Operation.ADD_VALUE
                    : EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
            instance.addPersistentModifier(new EntityAttributeModifier(id, value, op));
        }
    }

    private static String tierSummary(int tier) {
        return switch (tier) {
            case 1 -> "+1 ♥ Vida Máx. y +4% Velocidad";
            case 2 -> "+2 ♥ Vida Máx., +6% Velocidad y Prisa I";
            case 3 -> "+3 ♥ Vida Máx., +8% Velocidad, Prisa I y Suerte I";
            case 4 -> "+4 ♥ Vida Máx., +10% Velocidad, Prisa II, Suerte II y Fuerza I";
            default -> "";
        };
    }
}
