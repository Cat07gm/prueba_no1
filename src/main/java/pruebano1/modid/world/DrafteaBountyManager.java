package pruebano1.modid.world;

import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.PillagerEntity;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.entity.mob.VindicatorEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DrafteaBountyManager extends PersistentState {

    private static final String STATE_KEY = Prueba_no1.MOD_ID + "_draftea_bounties";
    private static final int CONTRACT_COUNT = 6;

    public static final Type<DrafteaBountyManager> TYPE = new Type<>(
            DrafteaBountyManager::new,
            DrafteaBountyManager::fromNbt,
            null
    );

    private static final class PlayerContract {
        int index;
        boolean accepted;
        int kills;
        int completedTotal;
    }

    private final Map<UUID, PlayerContract> contracts = new HashMap<>();

    public DrafteaBountyManager() {
    }

    @Nullable
    public static synchronized DrafteaBountyManager get(@Nullable MinecraftServer server) {
        if (server == null || server.getOverworld() == null) {
            return null;
        }
        PersistentStateManager mgr = server.getOverworld().getPersistentStateManager();
        return mgr.getOrCreate(TYPE, STATE_KEY);
    }

    public static DrafteaBountyManager fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        DrafteaBountyManager state = new DrafteaBountyManager();
        if (nbt.contains("Contracts")) {
            NbtCompound root = nbt.getCompound("Contracts");
            for (String key : root.getKeys()) {
                try {
                    UUID uuid = UUID.fromString(key);
                    NbtCompound tag = root.getCompound(key);
                    PlayerContract pc = new PlayerContract();
                    pc.index = Math.floorMod(tag.getInt("Index"), CONTRACT_COUNT);
                    pc.accepted = tag.getBoolean("Accepted");
                    pc.kills = Math.max(0, tag.getInt("Kills"));
                    pc.completedTotal = Math.max(0, tag.getInt("Completed"));
                    state.contracts.put(uuid, pc);
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        NbtCompound root = new NbtCompound();
        for (Map.Entry<UUID, PlayerContract> e : this.contracts.entrySet()) {
            NbtCompound tag = new NbtCompound();
            tag.putInt("Index", e.getValue().index);
            tag.putBoolean("Accepted", e.getValue().accepted);
            tag.putInt("Kills", e.getValue().kills);
            tag.putInt("Completed", e.getValue().completedTotal);
            root.put(e.getKey().toString(), tag);
        }
        nbt.put("Contracts", root);
        return nbt;
    }

    public synchronized int getCompletedTotal(@Nullable UUID uuid) {
        if (uuid == null) {
            return 0;
        }
        PlayerContract pc = this.contracts.get(uuid);
        return pc != null ? pc.completedTotal : 0;
    }

    public static void handleSneakInteract(ServerPlayerEntity player, Entity tonyNpc) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        DrafteaBountyManager state = get(server);
        if (state == null) {
            return;
        }

        synchronized (state) {
            PlayerContract pc = state.contracts.computeIfAbsent(player.getUuid(), u -> new PlayerContract());
            int idx = Math.floorMod(pc.index, CONTRACT_COUNT);

            if (!pc.accepted) {
                pc.accepted = true;
                pc.kills = 0;
                state.markDirty();
                player.playSoundToPlayer(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundCategory.NEUTRAL, 0.8F, 1.1F);
                player.sendMessage(
                        Text.literal("[Encargo Draftea #" + (pc.completedTotal + 1) + "] ")
                                .formatted(Formatting.GOLD)
                                .append(Text.literal(describeContract(idx) + " -> Recompensa: " + coinReward(idx) + " Tony Coins + Caja Misteriosa.")
                                        .formatted(Formatting.YELLOW)),
                        false
                );
                return;
            }

            if (isKillContract(idx)) {
                int req = requiredAmount(idx);
                if (pc.kills >= req) {
                    completeAndRotate(state, player, pc, idx);
                } else {
                    player.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_AMBIENT, SoundCategory.NEUTRAL, 0.7F, 1.0F);
                    player.sendMessage(
                            Text.literal("[Encargo Draftea] ").formatted(Formatting.GOLD)
                                    .append(Text.literal(describeContract(idx) + " (" + pc.kills + "/" + req + ").")
                                            .formatted(Formatting.GRAY)),
                            false
                    );
                }
                return;
            }

            Item reqItem = requiredItem(idx);
            int reqCount = requiredAmount(idx);
            int owned = countItem(player, reqItem);
            if (owned >= reqCount) {
                consumeItem(player, reqItem, reqCount);
                completeAndRotate(state, player, pc, idx);
            } else {
                player.playSoundToPlayer(SoundEvents.ENTITY_VILLAGER_AMBIENT, SoundCategory.NEUTRAL, 0.7F, 1.0F);
                player.sendMessage(
                        Text.literal("[Encargo Draftea] ").formatted(Formatting.GOLD)
                                .append(Text.literal(describeContract(idx) + " (" + owned + "/" + reqCount + "). Shift + clic aquí cuando los juntes.")
                                        .formatted(Formatting.GRAY)),
                        false
                );
            }
        }
    }

    public static void onEntityKilled(ServerWorld world, Entity killed, DamageSource source) {
        if (world == null || killed == null || source == null) {
            return;
        }
        Entity attacker = source.getAttacker();
        if (!(attacker instanceof ServerPlayerEntity player)) {
            return;
        }
        DrafteaBountyManager state = get(world.getServer());
        if (state == null) {
            return;
        }
        synchronized (state) {
            PlayerContract pc = state.contracts.get(player.getUuid());
            if (pc == null || !pc.accepted) {
                return;
            }
            int idx = Math.floorMod(pc.index, CONTRACT_COUNT);
            if (!isKillContract(idx)) {
                return;
            }
            boolean match = switch (idx) {
                case 0 -> killed instanceof PillagerEntity || killed instanceof VindicatorEntity;
                case 2 -> killed instanceof ZombieEntity || killed instanceof SkeletonEntity || killed instanceof SpiderEntity;
                default -> false;
            };
            if (!match) {
                return;
            }
            int req = requiredAmount(idx);
            if (pc.kills < req) {
                pc.kills++;
                state.markDirty();
                if (pc.kills == req) {
                    player.playSoundToPlayer(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.9F, 1.3F);
                    player.sendMessage(
                            Text.literal("[Encargo Draftea listo] ").formatted(Formatting.GREEN)
                                    .append(Text.literal("Regresa al casino Draftea (Shift + clic en un Tony) para cobrar tus Tony Coins.")
                                            .formatted(Formatting.YELLOW)),
                            false
                    );
                } else {
                    player.sendMessage(
                            Text.literal("Encargo Draftea: " + pc.kills + "/" + req).formatted(Formatting.GOLD),
                            true
                    );
                }
            }
        }
    }

    private static void completeAndRotate(DrafteaBountyManager state, ServerPlayerEntity player, PlayerContract pc, int idx) {
        int coins = coinReward(idx);
        giveOrDrop(player, new ItemStack(ModItem.TONY_COIN, coins));
        giveOrDrop(player, new ItemStack(ModItem.CAJA_MISTERIOSA_DRAFTEA, 1));
        player.playSoundToPlayer(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 0.85F, 1.15F);

        pc.completedTotal++;
        pc.accepted = false;
        pc.kills = 0;
        pc.index = (idx + 1) % CONTRACT_COUNT;
        state.markDirty();
        ModAdvancements.recordBountyCompleted(player, pc.completedTotal);

        player.sendMessage(
                Text.literal("[Encargo Draftea Completo] ").formatted(Formatting.GREEN)
                        .append(Text.literal("Cobrado: +" + coins + " Tony Coins y 1 Caja Misteriosa Draftea. (Shift + clic para aceptar otro contrato)")
                                .formatted(Formatting.GOLD)),
                false
        );
    }

    private static boolean isKillContract(int idx) {
        return idx == 0 || idx == 2;
    }

    private static int requiredAmount(int idx) {
        return switch (idx) {
            case 0 -> 8;
            case 1 -> 6;
            case 2 -> 10;
            case 3 -> 6;
            case 4 -> 4;
            default -> 6;
        };
    }

    @Nullable
    private static Item requiredItem(int idx) {
        return switch (idx) {
            case 1 -> ModItem.AGUA_DE_COCO;
            case 3 -> ModItem.AGUACATE;
            case 4 -> ModItem.MARIJUANA;
            case 5 -> ModItem.RAW_SCARLET;
            default -> null;
        };
    }

    private static int coinReward(int idx) {
        return switch (idx) {
            case 0 -> 14;
            case 2 -> 12;
            case 4 -> 12;
            default -> 10;
        };
    }

    private static String describeContract(int idx) {
        return switch (idx) {
            case 0 -> "Elimina 8 Mazis (Soldados/Oficiales)";
            case 1 -> "Entrega 6 Aguas de Coco de palmera";
            case 2 -> "Limpia 10 monstruos nocturnos (Zombis/Esqueletos/Arañas)";
            case 3 -> "Entrega 6 Aguacates frescos";
            case 4 -> "Consigue 4 hojas de Marihuana para el bar";
            default -> "Entrega 6 trozos de Escarlata en Bruto";
        };
    }

    private static int countItem(ServerPlayerEntity player, @Nullable Item item) {
        if (item == null) return 0;
        int total = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (!st.isEmpty() && st.isOf(item)) {
                total += st.getCount();
            }
        }
        return total;
    }

    private static void consumeItem(ServerPlayerEntity player, @Nullable Item item, int amount) {
        if (item == null || amount <= 0) return;
        int rem = amount;
        for (int i = 0; i < player.getInventory().size() && rem > 0; i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (!st.isEmpty() && st.isOf(item)) {
                int take = Math.min(rem, st.getCount());
                st.decrement(take);
                if (st.isEmpty()) {
                    player.getInventory().setStack(i, ItemStack.EMPTY);
                }
                rem -= take;
            }
        }
        player.getInventory().markDirty();
        player.currentScreenHandler.sendContentUpdates();
    }

    private static void giveOrDrop(ServerPlayerEntity player, ItemStack stack) {
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
    }
}
