package pruebano1.modid.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlockEntities;
import pruebano1.modid.world.DeathMuralState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Entidad de bloque del Mural de Muertes en la Torre ADN: guarda un resumen ligero
 * sincronizado con el cliente para dibujar el Top en tiempo real sobre el tótem publicitario.
 */
public class DeathMuralBlockEntity extends BlockEntity {

    private int totalDeaths = 0;
    private final List<String> topLines = new ArrayList<>();
    private final List<Integer> topCounts = new ArrayList<>();
    private final List<String> topCauses = new ArrayList<>();
    private final List<String> topBossLines = new ArrayList<>();
    private String topBossLine = "Sin bajas";
    private int renderDataVersion = 0;

    public DeathMuralBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DEATH_MURAL, pos, state);
    }

    public int getRenderDataVersion() {
        return this.renderDataVersion;
    }

    public int getTotalDeaths() {
        return this.totalDeaths;
    }

    public List<String> getTopLines() {
        return this.topLines;
    }

    public List<Integer> getTopCounts() {
        return this.topCounts;
    }

    public List<String> getTopCauses() {
        return this.topCauses;
    }

    public List<String> getTopBossLines() {
        return this.topBossLines;
    }

    public String getTopBossLine() {
        return this.topBossLine;
    }

    public void updateFromState(DeathMuralState state) {
        this.totalDeaths = state.getTotalDeaths();
        this.topLines.clear();
        this.topCounts.clear();
        this.topCauses.clear();
        List<DeathMuralState.PlayerDeathRecord> sorted = state.getSortedPlayers();
        int limit = Math.min(5, sorted.size());
        for (int i = 0; i < limit; i++) {
            DeathMuralState.PlayerDeathRecord r = sorted.get(i);
            String shortName = r.name.length() > 15 ? r.name.substring(0, 14) + "." : r.name;
            this.topLines.add((i + 1) + ". " + shortName);
            this.topCounts.add(r.deaths);
        }

        this.topBossLines.clear();
        List<Map.Entry<String, Integer>> sortedBosses = new ArrayList<>();
        for (Map.Entry<String, Integer> e : state.getBossKills().entrySet()) {
            if (e.getValue() > 0) {
                sortedBosses.add(e);
            }
        }
        sortedBosses.sort(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()));
        for (int i = 0; i < Math.min(3, sortedBosses.size()); i++) {
            Map.Entry<String, Integer> e = sortedBosses.get(i);
            String label = DeathMuralState.getBossDisplayName(e.getKey());
            if (label.length() > 18) {
                label = label.substring(0, 17) + ".";
            }
            this.topBossLines.add(label + ": " + e.getValue());
        }

        this.topBossLine = !this.topBossLines.isEmpty()
                ? this.topBossLines.get(0) + " bajas"
                : "Sin bajas";
        this.renderDataVersion++;

        this.markDirty();
        if (this.world != null && !this.world.isClient()) {
            BlockState s = this.getCachedState();
            this.world.updateListeners(this.pos, s, s, Block.NOTIFY_LISTENERS);
        }
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.writeNbt(nbt, registries);
        nbt.putInt("TotalDeaths", this.totalDeaths);
        nbt.putString("TopBossLine", this.topBossLine);

        NbtList list = new NbtList();
        for (String line : this.topLines) {
            list.add(NbtString.of(line));
        }
        nbt.put("TopLines", list);

        int[] counts = new int[this.topCounts.size()];
        for (int i = 0; i < this.topCounts.size(); i++) {
            counts[i] = this.topCounts.get(i);
        }
        nbt.putIntArray("TopCounts", counts);

        NbtList causes = new NbtList();
        for (String cause : this.topCauses) {
            causes.add(NbtString.of(cause));
        }
        nbt.put("TopCauses", causes);

        NbtList bosses = new NbtList();
        for (String b : this.topBossLines) {
            bosses.add(NbtString.of(b));
        }
        nbt.put("TopBossLines", bosses);
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.readNbt(nbt, registries);
        this.totalDeaths = nbt.getInt("TotalDeaths");
        this.topBossLine = nbt.contains("TopBossLine") ? nbt.getString("TopBossLine") : "Sin bajas";

        this.topLines.clear();
        if (nbt.contains("TopLines", NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList("TopLines", NbtElement.STRING_TYPE);
            for (int i = 0; i < list.size(); i++) {
                this.topLines.add(list.getString(i));
            }
        }

        this.topCounts.clear();
        if (nbt.contains("TopCounts", NbtElement.INT_ARRAY_TYPE)) {
            for (int c : nbt.getIntArray("TopCounts")) {
                this.topCounts.add(c);
            }
        } else if (!this.topLines.isEmpty()) {
            // Compatibilidad con mundos anteriores donde el conteo iba pegado en TopLines ("#1 Nombre · 3")
            for (int i = 0; i < this.topLines.size(); i++) {
                String raw = this.topLines.get(i);
                int sep = raw.lastIndexOf(" · ");
                if (sep > 0) {
                    String left = raw.substring(0, sep);
                    if (left.startsWith("#")) {
                        int sp = left.indexOf(' ');
                        if (sp > 0) {
                            left = (i + 1) + ". " + left.substring(sp + 1);
                        }
                    }
                    int parsed = 0;
                    try {
                        parsed = Integer.parseInt(raw.substring(sep + 3).trim());
                    } catch (NumberFormatException ignored) {
                    }
                    this.topLines.set(i, left);
                    this.topCounts.add(parsed);
                } else {
                    this.topCounts.add(0);
                }
            }
        }

        this.topCauses.clear();
        if (nbt.contains("TopCauses", NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList("TopCauses", NbtElement.STRING_TYPE);
            for (int i = 0; i < list.size(); i++) {
                this.topCauses.add(list.getString(i));
            }
        }

        this.topBossLines.clear();
        if (nbt.contains("TopBossLines", NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList("TopBossLines", NbtElement.STRING_TYPE);
            for (int i = 0; i < list.size(); i++) {
                this.topBossLines.add(list.getString(i));
            }
        }
        this.renderDataVersion++;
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
