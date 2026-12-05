package pruebano1.modid.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlockEntities;

import java.util.UUID;

/** Entidad personalizada del mod. */
public class DrafteaBlockEntity extends BlockEntity {

    public static final int REELS = 3;

    private final Item[] reels = {Items.AIR, Items.AIR, Items.AIR};
    private final ItemStack[] reelStacks = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
    private boolean hasAnyReel = false;
    /** Índice en DrafteaRewards.REWARDS del premio que va a salir, o -1 si no está girando. */
    private int pendingReward = -1;
    private String lastPlayerName = "";
    @Nullable
    private UUID lastPlayerUuid = null;

    public DrafteaBlockEntity(net.minecraft.util.math.BlockPos pos, BlockState state) {
        super(ModBlockEntities.DRAFTEA, pos, state);
    }

    public Item getReel(int index) {
        return reels[index];
    }

    public ItemStack getReelStack(int index) {
        return reelStacks[index];
    }

    public void setReel(int index, Item item) {
        reels[index] = item;
        reelStacks[index] = (item == null || item == Items.AIR) ? ItemStack.EMPTY : new ItemStack(item);
        updateHasAnyReel();
    }

    public boolean hasAnyReelItem() {
        return hasAnyReel;
    }

    public boolean isSpinning() {
        return pendingReward != -1;
    }

    private void updateHasAnyReel() {
        hasAnyReel = !reelStacks[0].isEmpty() || !reelStacks[1].isEmpty() || !reelStacks[2].isEmpty();
    }

    public int getPendingReward() {
        return pendingReward;
    }

    public void setPendingReward(int pendingReward) {
        this.pendingReward = pendingReward;
    }

    public String getLastPlayerName() {
        return lastPlayerName;
    }

    public void setLastPlayerName(@Nullable String name) {
        this.lastPlayerName = name != null ? name : "";
    }

    public @Nullable UUID getLastPlayerUuid() {
        return lastPlayerUuid;
    }

    public void setLastPlayerUuid(@Nullable UUID uuid) {
        this.lastPlayerUuid = uuid;
    }

    /** Guarda y manda los cambios a los jugadores cercanos. */
    public void sync() {
        markDirty();
        if (world != null && !world.isClient()) {
            BlockState state = getCachedState();
            world.updateListeners(pos, state, state, Block.NOTIFY_LISTENERS);
        }
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.writeNbt(nbt, registries);
        for (int i = 0; i < REELS; i++) {
            nbt.putString("Reel" + i, Registries.ITEM.getId(reels[i]).toString());
        }
        nbt.putInt("PendingReward", pendingReward);
        nbt.putString("LastPlayerName", lastPlayerName);
        if (lastPlayerUuid != null) {
            nbt.putUuid("LastPlayerUuid", lastPlayerUuid);
        }
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.readNbt(nbt, registries);
        for (int i = 0; i < REELS; i++) {
            Identifier id = Identifier.tryParse(nbt.getString("Reel" + i));
            Item item = id != null ? Registries.ITEM.get(id) : Items.AIR;
            reels[i] = item;
            reelStacks[i] = (item == null || item == Items.AIR) ? ItemStack.EMPTY : new ItemStack(item);
        }
        updateHasAnyReel();
        pendingReward = nbt.contains("PendingReward") ? nbt.getInt("PendingReward") : -1;
        lastPlayerName = nbt.contains("LastPlayerName") ? nbt.getString("LastPlayerName") : "";
        lastPlayerUuid = nbt.containsUuid("LastPlayerUuid") ? nbt.getUuid("LastPlayerUuid") : null;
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
