package pruebano1.modid.block;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlockEntities;
import pruebano1.modid.ModItem;
import pruebano1.modid.ModSounds;
import pruebano1.modid.network.RuletaActionPayload;
import pruebano1.modid.network.RuletaOpenPayload;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Entidad de bloque para la Ruleta de Todo o Nada del Casino:
 * - Modo 0 (Doble o Nada): apuesta fichas, escarlata o diamantes al 50/50 con rachas acumulables.
 * - Modo 1 (Bote PvP): varios MoMos aportan la misma cuota y un giro reparte todo el bote al ganador.
 */
public class RuletaTodoONadaBlockEntity extends BlockEntity {

    public static final int MODE_SOLO = 0;
    public static final int MODE_PVP = 1;

    private static final int[] BET_PRESETS = {1, 2, 4, 8, 16};

    public record PvpParticipant(UUID uuid, String name, int amount) {
    }

    private int mode = MODE_SOLO;
    private int currencyIndex = 0; // 0: Tony Coin, 1: Scarlet Ingot, 2: Diamond
    private int betAmount = 2;

    private boolean soloActive = false;
    @Nullable
    private UUID soloOwnerUuid = null;
    private String soloOwnerName = "";
    private int soloPot = 0;
    private int soloStreak = 0;
    private int soloIdleTicks = 0;

    private final List<PvpParticipant> pvpParticipants = new ArrayList<>();

    private boolean spinning = false;
    private int spinMode = 0;
    private int spinTicksLeft = 0;
    private float wheelAngle = 0.0F;
    private float prevWheelAngle = 0.0F;
    private float spinVelocity = 0.0F;
    private String lastResultText = "Elige moneda y monto para comenzar";

    public RuletaTodoONadaBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RULETA_TODO_O_NADA, pos, state);
    }

    public static Item getCurrencyItem(int idx) {
        return switch (idx) {
            case 1 -> ModItem.SCARLET_INGOT;
            case 2 -> Items.DIAMOND;
            default -> ModItem.TONY_COIN;
        };
    }

    public int getCurrencyIndex() {
        return this.currencyIndex;
    }

    public boolean isSpinningOrMoving() {
        return this.spinning || this.spinVelocity > 0.2F;
    }

    public static String getCurrencyLabel(int idx) {
        return switch (idx) {
            case 1 -> "Lingotes de Escarlata";
            case 2 -> "Diamantes";
            default -> "Tony Coins";
        };
    }

    public float getInterpolatedWheelAngle(float tickDelta) {
        float diff = this.wheelAngle - this.prevWheelAngle;
        if (diff < -180.0F) {
            diff += 360.0F;
        } else if (diff > 180.0F) {
            diff -= 360.0F;
        }
        return this.prevWheelAngle + diff * tickDelta;
    }

    public void clientTick() {
        if (!this.spinning && this.spinVelocity <= 0.2F) {
            this.spinVelocity = 0.0F;
            this.prevWheelAngle = this.wheelAngle;
            return;
        }
        this.prevWheelAngle = this.wheelAngle;
        float step = this.spinning ? Math.max(8.0F, this.spinVelocity) : this.spinVelocity;
        this.wheelAngle = (this.wheelAngle + step) % 360.0F;
        this.spinVelocity *= 0.94F;
    }

    public void serverTick(ServerWorld world) {
        this.prevWheelAngle = this.wheelAngle;
        if (this.spinning) {
            this.wheelAngle = (this.wheelAngle + this.spinVelocity) % 360.0F;
            this.spinVelocity = Math.max(4.5F, this.spinVelocity * 0.955F);

            if (this.spinTicksLeft % 5 == 0) {
                world.playSound(
                        null, this.pos,
                        ModSounds.RULETA_SPIN, SoundCategory.BLOCKS,
                        0.65F, 0.95F + (this.spinTicksLeft * 0.008F)
                );
            }

            this.spinTicksLeft--;
            if (this.spinTicksLeft <= 0) {
                this.spinning = false;
                this.spinVelocity = 0.0F;
                if (this.spinMode == 1) {
                    finishSoloSpin(world);
                } else if (this.spinMode == 2) {
                    finishPvpSpin(world);
                }
                this.spinMode = 0;
                syncBlockAndViewers(world);
            } else if (this.spinTicksLeft % 4 == 0) {
                broadcastViewerState(world, false);
            }
            return;
        }

        if (this.soloActive) {
            this.soloIdleTicks++;
            if (this.soloIdleTicks >= 1800) { // 90s de inactividad: devolver/cobrar automáticamente para liberar la mesa
                cashOutSoloToOwner(world, true);
                syncBlockAndViewers(world);
            }
        }
    }

    public RuletaOpenPayload buildOpenPayload(boolean openScreen) {
        List<RuletaOpenPayload.PotEntry> pvpList = new ArrayList<>(this.pvpParticipants.size());
        for (PvpParticipant p : this.pvpParticipants) {
            pvpList.add(new RuletaOpenPayload.PotEntry(p.name(), p.amount()));
        }
        return new RuletaOpenPayload(
                this.pos,
                openScreen,
                this.mode,
                this.currencyIndex,
                this.betAmount,
                this.soloPot,
                this.soloStreak,
                this.soloOwnerName,
                this.soloActive,
                pvpList,
                this.spinning,
                this.spinTicksLeft,
                this.lastResultText
        );
    }

    public void handleAction(ServerWorld world, ServerPlayerEntity player, RuletaActionPayload payload) {
        this.soloIdleTicks = 0;
        switch (payload.action()) {
            case RuletaActionPayload.ACTION_SET_MODE -> {
                if (this.spinning || this.soloActive || !this.pvpParticipants.isEmpty()) {
                    player.sendMessage(Text.literal("Termina la jugada actual antes de cambiar de modo").formatted(Formatting.RED), true);
                    return;
                }
                this.mode = (payload.param() == MODE_PVP) ? MODE_PVP : MODE_SOLO;
                this.lastResultText = this.mode == MODE_PVP
                        ? "Modo Bote entre MoMos listo para recibir apuestas"
                        : "Modo Doble o Nada listo";
            }
            case RuletaActionPayload.ACTION_SET_CURRENCY -> {
                if (this.spinning || this.soloActive || !this.pvpParticipants.isEmpty()) {
                    return;
                }
                this.currencyIndex = Math.floorMod(payload.param(), 3);
            }
            case RuletaActionPayload.ACTION_SET_BET -> {
                if (this.spinning || this.soloActive || !this.pvpParticipants.isEmpty()) {
                    return;
                }
                int idx = Math.clamp(payload.param(), 0, BET_PRESETS.length - 1);
                this.betAmount = BET_PRESETS[idx];
            }
            case RuletaActionPayload.ACTION_SOLO_BET_OR_DOUBLE -> handleSoloBetOrDouble(world, player);
            case RuletaActionPayload.ACTION_SOLO_CASH_OUT -> {
                if (this.spinning || !this.soloActive) {
                    return;
                }
                if (this.soloOwnerUuid == null || !this.soloOwnerUuid.equals(player.getUuid())) {
                    player.sendMessage(Text.literal("Esta racha pertenece a " + this.soloOwnerName).formatted(Formatting.RED), true);
                    return;
                }
                cashOutSoloToOwner(world, false);
            }
            case RuletaActionPayload.ACTION_PVP_JOIN -> handlePvpJoin(world, player);
            case RuletaActionPayload.ACTION_PVP_SPIN_OR_WITHDRAW -> handlePvpSpinOrWithdraw(world, player);
            default -> {
                return;
            }
        }
        syncBlockAndViewers(world);
    }

    private void handleSoloBetOrDouble(ServerWorld world, ServerPlayerEntity player) {
        if (this.spinning || !this.pvpParticipants.isEmpty()) {
            return;
        }
        this.mode = MODE_SOLO;
        if (!this.soloActive) {
            Item currency = getCurrencyItem(this.currencyIndex);
            if (!consumeCurrency(player, currency, this.betAmount)) {
                player.sendMessage(
                        Text.literal("Necesitas " + this.betAmount + " " + getCurrencyLabel(this.currencyIndex)).formatted(Formatting.RED),
                        true
                );
                return;
            }
            this.soloActive = true;
            this.soloOwnerUuid = player.getUuid();
            this.soloOwnerName = player.getName().getString();
            this.soloPot = this.betAmount;
            this.soloStreak = 0;
            this.spinning = true;
            this.spinMode = 1;
            this.spinTicksLeft = 50;
            this.spinVelocity = 34.0F;
            this.lastResultText = "Girando ruleta por " + (this.soloPot * 2) + " " + getCurrencyLabel(this.currencyIndex);
            world.playSound(null, this.pos, ModSounds.DRAFTEA_COIN, SoundCategory.BLOCKS, 0.9F, 1.1F);
        } else {
            if (this.soloOwnerUuid == null || !this.soloOwnerUuid.equals(player.getUuid())) {
                player.sendMessage(Text.literal("Mesa ocupada por la racha de " + this.soloOwnerName).formatted(Formatting.RED), true);
                return;
            }
            if (this.soloPot * 2 > 512) {
                player.sendMessage(Text.literal("Alcanzaste el límite máximo de la mesa, cobra tu premio").formatted(Formatting.GOLD), true);
                return;
            }
            this.spinning = true;
            this.spinMode = 1;
            this.spinTicksLeft = 50;
            this.spinVelocity = 36.0F;
            this.lastResultText = "Arriesgando " + this.soloPot + " para ganar " + (this.soloPot * 2);
            world.playSound(null, this.pos, ModSounds.DRAFTEA_COIN, SoundCategory.BLOCKS, 0.9F, 1.25F);
        }
    }

    private void finishSoloSpin(ServerWorld world) {
        if (!this.soloActive) {
            return;
        }
        boolean won = world.getRandom().nextBoolean();
        if (won) {
            this.soloPot *= 2;
            this.soloStreak++;
            this.lastResultText = "Ganaste · Pozo actual: " + this.soloPot + " " + getCurrencyLabel(this.currencyIndex) + " (x" + (1 << Math.min(10, this.soloStreak)) + ")";
            world.playSound(null, this.pos, ModSounds.RULETA_WIN, SoundCategory.BLOCKS, 1.0F, 1.15F);
            world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, this.pos.getX() + 0.5D, this.pos.getY() + 1.1D, this.pos.getZ() + 0.5D, 14, 0.35D, 0.2D, 0.35D, 0.05D);
        } else {
            String loser = this.soloOwnerName;
            this.soloPot = 0;
            this.soloStreak = 0;
            this.soloActive = false;
            this.soloOwnerUuid = null;
            this.soloOwnerName = "";
            this.lastResultText = loser + " perdió el pozo contra la casa";
            world.playSound(null, this.pos, ModSounds.RULETA_LOSE, SoundCategory.BLOCKS, 1.0F, 0.75F);
            world.spawnParticles(ParticleTypes.SMOKE, this.pos.getX() + 0.5D, this.pos.getY() + 1.05D, this.pos.getZ() + 0.5D, 16, 0.3D, 0.2D, 0.3D, 0.04D);
        }
    }

    private void cashOutSoloToOwner(ServerWorld world, boolean dueToTimeout) {
        if (!this.soloActive || this.soloPot <= 0) {
            this.soloActive = false;
            this.soloPot = 0;
            this.soloStreak = 0;
            this.soloOwnerUuid = null;
            this.soloOwnerName = "";
            return;
        }
        Item item = getCurrencyItem(this.currencyIndex);
        int payout = this.soloPot;
        String ownerName = this.soloOwnerName;
        ServerPlayerEntity owner = this.soloOwnerUuid != null ? world.getServer().getPlayerManager().getPlayer(this.soloOwnerUuid) : null;
        giveCurrency(world, owner, item, payout);

        this.soloActive = false;
        this.soloPot = 0;
        this.soloStreak = 0;
        this.soloOwnerUuid = null;
        this.soloOwnerName = "";
        this.lastResultText = dueToTimeout
                ? "Racha cerrada automáticamente · Entregado a " + ownerName
                : ownerName + " cobró " + payout + " " + getCurrencyLabel(this.currencyIndex);

        world.playSound(null, this.pos, ModSounds.RULETA_WIN, SoundCategory.BLOCKS, 1.0F, 1.0F);
        world.spawnParticles(ParticleTypes.FIREWORK, this.pos.getX() + 0.5D, this.pos.getY() + 1.2D, this.pos.getZ() + 0.5D, 18, 0.35D, 0.35D, 0.35D, 0.1D);
    }

    private void handlePvpJoin(ServerWorld world, ServerPlayerEntity player) {
        if (this.spinning || this.soloActive) {
            return;
        }
        this.mode = MODE_PVP;
        for (PvpParticipant existing : this.pvpParticipants) {
            if (existing.uuid().equals(player.getUuid())) {
                player.sendMessage(Text.literal("Ya estás anotado en el bote actual").formatted(Formatting.GRAY), true);
                return;
            }
        }
        if (this.pvpParticipants.size() >= 8) {
            player.sendMessage(Text.literal("El bote llegó al máximo de 8 MoMos").formatted(Formatting.RED), true);
            return;
        }
        Item currency = getCurrencyItem(this.currencyIndex);
        if (!consumeCurrency(player, currency, this.betAmount)) {
            player.sendMessage(
                    Text.literal("Necesitas " + this.betAmount + " " + getCurrencyLabel(this.currencyIndex) + " para entrar").formatted(Formatting.RED),
                    true
            );
            return;
        }
        this.pvpParticipants.add(new PvpParticipant(player.getUuid(), player.getName().getString(), this.betAmount));
        this.lastResultText = player.getName().getString() + " entró al bote (" + this.pvpParticipants.size() + " participantes)";
        world.playSound(null, this.pos, ModSounds.DRAFTEA_COIN, SoundCategory.BLOCKS, 0.9F, 1.05F);
    }

    private void handlePvpSpinOrWithdraw(ServerWorld world, ServerPlayerEntity player) {
        if (this.mode != MODE_PVP || this.spinning) {
            return;
        }
        if (this.pvpParticipants.size() == 1 && this.pvpParticipants.get(0).uuid().equals(player.getUuid())) {
            PvpParticipant only = this.pvpParticipants.remove(0);
            giveCurrency(world, player, getCurrencyItem(this.currencyIndex), only.amount());
            this.lastResultText = only.name() + " retiró su entrada del bote";
            return;
        }
        boolean isMember = this.pvpParticipants.stream().anyMatch(p -> p.uuid().equals(player.getUuid()));
        if (!isMember) {
            player.sendMessage(Text.literal("Primero entra al bote para poder girar").formatted(Formatting.RED), true);
            return;
        }
        if (this.pvpParticipants.size() < 2) {
            player.sendMessage(Text.literal("Se necesitan al menos 2 MoMos en el bote").formatted(Formatting.YELLOW), true);
            return;
        }
        this.spinning = true;
        this.spinMode = 2;
        this.spinTicksLeft = 60;
        this.spinVelocity = 40.0F;
        this.lastResultText = "Girando ruleta por el bote de " + getTotalPvpPot() + " " + getCurrencyLabel(this.currencyIndex);
        world.playSound(null, this.pos, ModSounds.DRAFTEA_COIN, SoundCategory.BLOCKS, 1.0F, 1.2F);
    }

    private void finishPvpSpin(ServerWorld world) {
        if (this.pvpParticipants.isEmpty()) {
            return;
        }
        int winnerIdx = world.getRandom().nextInt(this.pvpParticipants.size());
        PvpParticipant winner = this.pvpParticipants.get(winnerIdx);
        int totalPot = getTotalPvpPot();
        Item currency = getCurrencyItem(this.currencyIndex);

        ServerPlayerEntity winnerPlayer = world.getServer().getPlayerManager().getPlayer(winner.uuid());
        giveCurrency(world, winnerPlayer, currency, totalPot);

        String label = getCurrencyLabel(this.currencyIndex);
        this.lastResultText = winner.name() + " se llevó el bote completo de " + totalPot + " " + label;
        Text announce = Text.literal("[Ruleta] " + winner.name() + " ganó " + totalPot + " " + label + " en el bote de Todo o Nada")
                .formatted(Formatting.GOLD);
        Vec3d center = Vec3d.ofCenter(this.pos);
        for (ServerPlayerEntity p : world.getPlayers()) {
            if (p.squaredDistanceTo(center) <= 45.0D * 45.0D) {
                p.sendMessage(announce, false);
            }
        }
        world.playSound(null, this.pos, ModSounds.RULETA_WIN, SoundCategory.BLOCKS, 1.2F, 1.05F);
        world.spawnParticles(ParticleTypes.FIREWORK, center.x, center.y + 0.7D, center.z, 26, 0.45D, 0.35D, 0.45D, 0.14D);

        this.pvpParticipants.clear();
    }

    private int getTotalPvpPot() {
        int sum = 0;
        for (PvpParticipant p : this.pvpParticipants) {
            sum += p.amount();
        }
        return sum;
    }

    private static boolean consumeCurrency(ServerPlayerEntity player, Item item, int amount) {
        if (player.isCreative()) {
            return true;
        }
        PlayerInventory inv = player.getInventory();
        if (inv.count(item) < amount) {
            return false;
        }
        int remaining = amount;
        for (int i = 0; i < inv.size() && remaining > 0; i++) {
            ItemStack stack = inv.getStack(i);
            if (!stack.isEmpty() && stack.isOf(item)) {
                int take = Math.min(remaining, stack.getCount());
                stack.decrement(take);
                remaining -= take;
            }
        }
        inv.markDirty();
        return remaining == 0;
    }

    private void giveCurrency(ServerWorld world, @Nullable ServerPlayerEntity recipient, Item item, int amount) {
        int remaining = amount;
        int maxStack = Math.max(1, item.getMaxCount());
        while (remaining > 0) {
            int count = Math.min(remaining, maxStack);
            ItemStack stack = new ItemStack(item, count);
            if (recipient != null && recipient.isAlive() && recipient.getServerWorld() == world) {
                recipient.getInventory().offerOrDrop(stack);
            } else {
                ItemEntity drop = new ItemEntity(world, this.pos.getX() + 0.5D, this.pos.getY() + 1.15D, this.pos.getZ() + 0.5D, stack);
                world.spawnEntity(drop);
            }
            remaining -= count;
        }
    }

    private void syncBlockAndViewers(ServerWorld world) {
        this.markDirty();
        BlockState state = this.getCachedState();
        world.updateListeners(this.pos, state, state, Block.NOTIFY_LISTENERS);
        broadcastViewerState(world, false);
    }

    private void broadcastViewerState(ServerWorld world, boolean openScreen) {
        RuletaOpenPayload payload = buildOpenPayload(openScreen);
        Vec3d center = Vec3d.ofCenter(this.pos);
        for (ServerPlayerEntity p : world.getPlayers()) {
            if (p.squaredDistanceTo(center) <= 12.0D * 12.0D) {
                ServerPlayNetworking.send(p, payload);
            }
        }
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.writeNbt(nbt, registries);
        nbt.putInt("Mode", this.mode);
        nbt.putInt("CurrencyIndex", this.currencyIndex);
        nbt.putInt("BetAmount", this.betAmount);
        nbt.putBoolean("SoloActive", this.soloActive);
        if (this.soloOwnerUuid != null) {
            nbt.putUuid("SoloOwnerUuid", this.soloOwnerUuid);
        }
        nbt.putString("SoloOwnerName", this.soloOwnerName);
        nbt.putInt("SoloPot", this.soloPot);
        nbt.putInt("SoloStreak", this.soloStreak);
        nbt.putBoolean("Spinning", this.spinning);
        nbt.putInt("SpinMode", this.spinMode);
        nbt.putInt("SpinTicksLeft", this.spinTicksLeft);
        nbt.putFloat("WheelAngle", this.wheelAngle);
        nbt.putFloat("SpinVelocity", this.spinVelocity);
        nbt.putString("LastResultText", this.lastResultText);

        NbtList list = new NbtList();
        for (PvpParticipant p : this.pvpParticipants) {
            NbtCompound tag = new NbtCompound();
            tag.putUuid("Uuid", p.uuid());
            tag.putString("Name", p.name());
            tag.putInt("Amount", p.amount());
            list.add(tag);
        }
        nbt.put("PvpParticipants", list);
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.readNbt(nbt, registries);
        this.mode = nbt.getInt("Mode");
        this.currencyIndex = nbt.getInt("CurrencyIndex");
        this.betAmount = nbt.contains("BetAmount") ? Math.max(1, nbt.getInt("BetAmount")) : 2;
        this.soloActive = nbt.getBoolean("SoloActive");
        this.soloOwnerUuid = nbt.containsUuid("SoloOwnerUuid") ? nbt.getUuid("SoloOwnerUuid") : null;
        this.soloOwnerName = nbt.getString("SoloOwnerName");
        this.soloPot = nbt.getInt("SoloPot");
        this.soloStreak = nbt.getInt("SoloStreak");
        this.spinning = nbt.getBoolean("Spinning");
        this.spinMode = nbt.getInt("SpinMode");
        this.spinTicksLeft = nbt.getInt("SpinTicksLeft");
        this.wheelAngle = nbt.getFloat("WheelAngle");
        this.prevWheelAngle = this.wheelAngle;
        this.spinVelocity = nbt.getFloat("SpinVelocity");
        this.lastResultText = nbt.contains("LastResultText") ? nbt.getString("LastResultText") : "Elige moneda y monto";

        this.pvpParticipants.clear();
        if (nbt.contains("PvpParticipants", NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList("PvpParticipants", NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound tag = list.getCompound(i);
                if (tag.containsUuid("Uuid")) {
                    this.pvpParticipants.add(new PvpParticipant(
                            tag.getUuid("Uuid"),
                            tag.getString("Name"),
                            tag.getInt("Amount")
                    ));
                }
            }
        }
    }

    @Override
    public @Nullable Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
        return createNbt(registries);
    }
}
