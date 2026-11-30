package pruebano1.modid.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlockEntities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Almacena únicamente las coordenadas de los postes vecinos conectados por cable decorativo.
 * No usa ticker para no consumir CPU en aldeas grandes.
 */
public class VillagePoleTopBlockEntity extends BlockEntity {

    private static final String TAG_TARGETS = "Targets";
    private final List<BlockPos> connectedTargets = new ArrayList<>(4);
    private int renderVersion = 0;

    public VillagePoleTopBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.VILLAGE_LIGHT_POLE_TOP, pos, state);
    }

    public List<BlockPos> getConnectedTargets() {
        return Collections.unmodifiableList(this.connectedTargets);
    }

    public int getRenderVersion() {
        return this.renderVersion;
    }

    public void setConnectedTargets(List<BlockPos> targets) {
        this.connectedTargets.clear();
        int limit = Math.min(4, targets.size());
        for (int i = 0; i < limit; i++) {
            BlockPos target = targets.get(i);
            if (target != null && !target.equals(this.pos)) {
                this.connectedTargets.add(target.toImmutable());
            }
        }
        this.renderVersion++;
        this.markDirty();
        if (this.world != null && !this.world.isClient()) {
            BlockState s = this.getCachedState();
            this.world.updateListeners(this.pos, s, s, Block.NOTIFY_LISTENERS);
        }
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.writeNbt(nbt, registries);
        long[] packed = new long[this.connectedTargets.size()];
        for (int i = 0; i < this.connectedTargets.size(); i++) {
            packed[i] = this.connectedTargets.get(i).asLong();
        }
        nbt.putLongArray(TAG_TARGETS, packed);
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.readNbt(nbt, registries);
        this.connectedTargets.clear();
        if (nbt.contains(TAG_TARGETS, NbtElement.LONG_ARRAY_TYPE)) {
            long[] packed = nbt.getLongArray(TAG_TARGETS);
            int limit = Math.min(4, packed.length);
            for (int i = 0; i < limit; i++) {
                BlockPos target = BlockPos.fromLong(packed[i]);
                if (!target.equals(this.pos)) {
                    this.connectedTargets.add(target);
                }
            }
        }
        this.renderVersion++;
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
        return this.createNbt(registries);
    }

    @Override
    public @Nullable Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }
}
