package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.item.Top1SpecialItemHelper;
import pruebano1.modid.network.StoryProgressionSyncPayload;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Estado persistente global de la historia secuencial principal de Los MoMos:
 * - Mantiene el paso estricto actual (StoryStep) sin saltarse diálogos ni etapas.
 * - Registra la ubicación/estado de Roque, Churrumais, Ziox, Charlie Kirk Aliado y AMLO Aliado.
 * - Registra los 6 Objetos Especiales TOP 1 de Reynosa Tamaulipas reunidos y el título final.
 */
public class StoryProgressionState extends PersistentState {

    private static final String STATE_KEY = Prueba_no1.MOD_ID + "_story_progression";

    public enum StoryStep {
        TALK_PIBBLE_INTRO(
                "talk_pibble_intro",
                "Etapa I - Inicio",
                "Habla con Pibble",
                "Azotea de la Torre ADN del Lobby",
                "Acércate con todos Los MoMos a la azotea del Lobby y habla con Pibble para arrancar la historia.",
                "Pibble",
                "pibble"
        ),
        TALK_VALII_INTRO(
                "talk_valii_intro",
                "Etapa I - Aliados",
                "Habla con Valii Uwu",
                "Azotea de la Torre ADN del Lobby",
                "Platica con Valii Uwu ahí en la azotea del Lobby. Todos tienen que estar cerca para desbloquear su diálogo.",
                "Valii Uwu",
                "valii_uwu"
        ),
        TALK_ROQUE_INTRO(
                "talk_roque_intro",
                "Etapa I - La Moto Perdida",
                "Habla con Roque",
                "Azotea de la Torre ADN del Lobby",
                "Habla con Roque en la azotea del Lobby sobre la moto que le bajaron y la marca rara de TOP 1 de Reynosa Tamaulipas.",
                "Roque",
                "roque"
        ),
        TALK_GUARDIA_TONY_QUEST(
                "talk_guardia_tony_quest",
                "Etapa I - Draftea",
                "Habla con Guardia Tony",
                "Casino Draftea Tony Diaz (enfrente del Lobby)",
                "Baja al casino Draftea Tony Diaz y habla con cualquiera de los Guardias Tony sobre su perro perdido.",
                "Guardia Tony",
                "guardia_tony"
        ),
        FIND_CHURRUMAIS(
                "find_churrumais",
                "Etapa I - Perro Perdido",
                "Encuentra a Churrumais",
                "Primera aldea israelita que descubran",
                "Explora hasta encontrar la primera aldea israelita y habla con Churrumais (camina lento arrastrando las patas traseras). También pasa con Netanyahu por el mapa.",
                "Churrumais",
                "churrumais"
        ),
        RETURN_CHURRUMAIS_TONY(
                "return_churrumais_tony",
                "Etapa I - De Vuelta a Draftea",
                "Lleva a Churrumais con Guardia Tony",
                "Casino Draftea Tony Diaz",
                "Lleva a Churrumais de regreso al casino Draftea Tony Diaz y habla otra vez con Guardia Tony para cobrar la recompensa.",
                "Guardia Tony",
                "guardia_tony"
        ),
        DEFEAT_JEFRI_PENSTEIN(
                "defeat_jefri_penstein",
                "Etapa I - Isla Penstein",
                "Derrota a Jefri Penstein",
                "Isla Penstein (mapa con Netanyahu en aldeas israelitas)",
                "Cómprale el mapa a Netanyahu en una aldea israelita, ve a Isla Penstein, derrota a Pi Didi por la Orden de arresto y baja a Jefri Penstein para conseguir Milofans.",
                "Jefri Penstein",
                ""
        ),
        RESCUE_ZIOX_ISLA(
                "rescue_ziox_isla",
                "Etapa II - El Hermano Mayor",
                "Habla con Ziox",
                "Isla Penstein (junto a donde cayó Jefri)",
                "Ziox estaba encerrado en Isla Penstein. Acércate con todos Los MoMos y habla con él antes de seguir.",
                "Ziox",
                "ziox"
        ),
        DEFEAT_JOSE_TORRES(
                "defeat_jose_torres",
                "Etapa II - Mansión de Hielo",
                "Derrota a José Torres",
                "Casa de José Torres (mapa con Netanyahu en aldeas israelitas)",
                "Consigue el mapa con Netanyahu en una aldea israelita y usa el Acordeon de José Torres en el Cassete de Podcast para bajar a José Torres y sacar GTA6 en físico.",
                "José Torres",
                ""
        ),
        TALK_ZIOX_POST_JOSE(
                "talk_ziox_post_jose",
                "Etapa II - Segundo Objeto",
                "Habla con Ziox en el Lobby",
                "Azotea de la Torre ADN del Lobby",
                "Regresa a la azotea del Lobby y habla con Ziox para revisar el siguiente paso rumbo al tercer objeto.",
                "Ziox",
                "ziox"
        ),
        DEFEAT_CHARLIE_KIRK(
                "defeat_charlie_kirk",
                "Etapa III - La Casa Blanca",
                "Derrota a Charlie Kirk y Donald Trump",
                "La Casa Blanca (mapa con Netanyahu en aldeas israelitas)",
                "Cómprale el mapa a Netanyahu, lleva un Permiso para portar armas al buzón Sur y derrota a Charlie Kirk y Donald Trump por Pormhub.",
                "Charlie Kirk",
                ""
        ),
        RECRUIT_CHARLIE_KIRK(
                "recruit_charlie_kirk",
                "Etapa III - Alianza",
                "Habla con Charlie Kirk",
                "Salón Principal de La Casa Blanca (o Torre del Lobby)",
                "Después de tumbarlo, habla con Charlie Kirk para cerrar la alianza contra los mazis.",
                "Charlie Kirk",
                "charlie_kirk_ally"
        ),
        DEFEAT_PALACIO_NACIONAL(
                "defeat_palacio_nacional",
                "Etapa IV - El Palacio Nacional",
                "Derrota a AMLO y Claudia Sheinbaum",
                "El Palacio Nacional (mapa con Netanyahu en aldeas israelitas)",
                "Consigue el mapa con Netanyahu, invoca a AMLO en el Zócalo por la INE y vence a Claudia Sheinbaum en la Casilla Electoral para recuperar la Moto de Roque.",
                "Claudia Sheinbaum",
                ""
        ),
        RECRUIT_AMLO_POST_CLAUDIA(
                "recruit_amlo_post_claudia",
                "Etapa IV - Sobreviviente",
                "Habla con AMLO",
                "Patio del Palacio Nacional (o Torre del Lobby)",
                "AMLO sobrevivió y se enteró de que van para La Cisterna. Habla con él para que se sume al equipo.",
                "AMLO",
                "amlo_ally"
        ),
        DEFEAT_DEBANI(
                "defeat_debani",
                "Etapa V - La Cisterna",
                "Derrota a Debani",
                "La Cisterna (mapa con Netanyahu en aldeas israelitas)",
                "Cómprale el mapa a Netanyahu, coloca el balón en la cancha, baja la espiral y derrota a Debani por el Sixseven.",
                "Debani",
                ""
        ),
        TALK_ZIOX_PRE_ZONA_ANTI(
                "talk_ziox_pre_zona_anti",
                "Etapa VI - Última Parada",
                "Habla con Ziox en el Lobby",
                "Azotea de la Torre ADN del Lobby",
                "Ya juntaron cinco de seis objetos especiales. Habla con Ziox en el Lobby para preparar el asalto final a Zona Anti.",
                "Ziox",
                "ziox"
        ),
        ZONA_ANTI_FINALE(
                "zona_anti_finale",
                "Etapa VI - Zona Anti",
                "Derrota a Anti Lon Terry",
                "Zona Anti en el End (mapa con Netanyahu en aldeas israelitas)",
                "Consigue el mapa de Zona Anti con Netanyahu, cruza el puente en el End, supera las fases con clones Anti y descansos de 8 minutos y derrota a Anti Lon Terry.",
                "Anti Lon Terry",
                ""
        ),
        COMPLETED(
                "completed",
                "TOP 1 de Reynosa Tamaulipas",
                "Historia Completada",
                "Todo el Mundo / Torre del Lobby",
                "Derrotaron a Anti Lon Terry y recuperaron los 6 Objetos Especiales junto con el Título TOP 1 de Reynosa Tamaulipas.",
                "",
                ""
        );

        private final String id;
        private final String stageLabel;
        private final String shortTitle;
        private final String locationHint;
        private final String detailDescription;
        private final String targetName;
        private final String expectedNpcKey;

        StoryStep(
                String id,
                String stageLabel,
                String shortTitle,
                String locationHint,
                String detailDescription,
                String targetName,
                String expectedNpcKey
        ) {
            this.id = id;
            this.stageLabel = stageLabel;
            this.shortTitle = shortTitle;
            this.locationHint = locationHint;
            this.detailDescription = detailDescription;
            this.targetName = targetName;
            this.expectedNpcKey = expectedNpcKey;
        }

        public String getId() {
            return id;
        }

        public String getStageLabel() {
            return stageLabel;
        }

        public String getShortTitle() {
            return shortTitle;
        }

        public String getLocationHint() {
            return locationHint;
        }

        public String getDetailDescription() {
            return detailDescription;
        }

        public String getTargetName() {
            return targetName;
        }

        public String getExpectedNpcKey() {
            return expectedNpcKey;
        }

        public boolean expectsNpcDialogue() {
            return !this.expectedNpcKey.isEmpty();
        }

        public StoryStep next() {
            int idx = this.ordinal() + 1;
            StoryStep[] vals = values();
            return idx < vals.length ? vals[idx] : COMPLETED;
        }

        public static StoryStep byId(@Nullable String id) {
            if (id != null) {
                for (StoryStep step : values()) {
                    if (step.id.equals(id)) {
                        return step;
                    }
                }
            }
            return TALK_PIBBLE_INTRO;
        }
    }

    public static final Type<StoryProgressionState> TYPE = new Type<>(
            StoryProgressionState::new,
            StoryProgressionState::fromNbt,
            null
    );

    private StoryStep currentStep = StoryStep.TALK_PIBBLE_INTRO;
    private final Set<String> completedNpcKeys = new LinkedHashSet<>();
    private final Set<String> collectedObjectIds = new LinkedHashSet<>();

    private boolean roqueSpawned = false;
    @Nullable
    private UUID roqueUuid = null;

    private boolean churrumaisSpawned = false;
    @Nullable
    private UUID churrumaisUuid = null;
    private int churrumaisVillageX = 0;
    private int churrumaisVillageY = 64;
    private int churrumaisVillageZ = 0;
    private boolean churrumaisFound = false;
    private boolean churrumaisReturned = false;

    private boolean zioxSpawned = false;
    @Nullable
    private UUID zioxUuid = null;
    private boolean zioxRescued = false;
    private boolean zioxDead = false;

    private boolean charlieUnlocked = false;
    @Nullable
    private UUID charlieUuid = null;
    private boolean charliePendingRespawn = false;

    private boolean amloUnlocked = false;
    @Nullable
    private UUID amloUuid = null;
    private boolean amloPendingRespawn = false;

    private boolean zioxPendingRespawn = false;
    private boolean objectsTakenByAnti = false;
    private boolean top1TitleObtained = false;

    public StoryProgressionState() {
    }

    @Nullable
    public static synchronized StoryProgressionState get(@Nullable MinecraftServer server) {
        if (server == null || server.getOverworld() == null) {
            return null;
        }
        PersistentStateManager manager = server.getOverworld().getPersistentStateManager();
        return manager.getOrCreate(TYPE, STATE_KEY);
    }

    public static StoryProgressionState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        StoryProgressionState s = new StoryProgressionState();
        s.currentStep = StoryStep.byId(nbt.getString("CurrentStep"));
        readStringSet(nbt, "CompletedNpcKeys", s.completedNpcKeys);
        readStringSet(nbt, "CollectedObjectIds", s.collectedObjectIds);

        s.roqueSpawned = nbt.getBoolean("RoqueSpawned");
        if (nbt.containsUuid("RoqueUuid")) s.roqueUuid = nbt.getUuid("RoqueUuid");

        s.churrumaisSpawned = nbt.getBoolean("ChurrumaisSpawned");
        if (nbt.containsUuid("ChurrumaisUuid")) s.churrumaisUuid = nbt.getUuid("ChurrumaisUuid");
        s.churrumaisVillageX = nbt.getInt("ChurrumaisVillageX");
        s.churrumaisVillageY = nbt.contains("ChurrumaisVillageY") ? nbt.getInt("ChurrumaisVillageY") : 64;
        s.churrumaisVillageZ = nbt.getInt("ChurrumaisVillageZ");
        s.churrumaisFound = nbt.getBoolean("ChurrumaisFound");
        s.churrumaisReturned = nbt.getBoolean("ChurrumaisReturned");

        s.zioxSpawned = nbt.getBoolean("ZioxSpawned");
        if (nbt.containsUuid("ZioxUuid")) s.zioxUuid = nbt.getUuid("ZioxUuid");
        s.zioxRescued = nbt.getBoolean("ZioxRescued");
        s.zioxDead = nbt.getBoolean("ZioxDead");
        s.zioxPendingRespawn = nbt.getBoolean("ZioxPendingRespawn");

        s.charlieUnlocked = nbt.getBoolean("CharlieUnlocked");
        if (nbt.containsUuid("CharlieUuid")) s.charlieUuid = nbt.getUuid("CharlieUuid");
        s.charliePendingRespawn = nbt.getBoolean("CharliePendingRespawn");

        s.amloUnlocked = nbt.getBoolean("AmloUnlocked");
        if (nbt.containsUuid("AmloUuid")) s.amloUuid = nbt.getUuid("AmloUuid");
        s.amloPendingRespawn = nbt.getBoolean("AmloPendingRespawn");

        s.objectsTakenByAnti = nbt.getBoolean("ObjectsTakenByAnti");
        s.top1TitleObtained = nbt.getBoolean("Top1TitleObtained");
        return s;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        nbt.putString("CurrentStep", this.currentStep.getId());
        writeStringSet(nbt, "CompletedNpcKeys", this.completedNpcKeys);
        writeStringSet(nbt, "CollectedObjectIds", this.collectedObjectIds);

        nbt.putBoolean("RoqueSpawned", this.roqueSpawned);
        if (this.roqueUuid != null) nbt.putUuid("RoqueUuid", this.roqueUuid);

        nbt.putBoolean("ChurrumaisSpawned", this.churrumaisSpawned);
        if (this.churrumaisUuid != null) nbt.putUuid("ChurrumaisUuid", this.churrumaisUuid);
        nbt.putInt("ChurrumaisVillageX", this.churrumaisVillageX);
        nbt.putInt("ChurrumaisVillageY", this.churrumaisVillageY);
        nbt.putInt("ChurrumaisVillageZ", this.churrumaisVillageZ);
        nbt.putBoolean("ChurrumaisFound", this.churrumaisFound);
        nbt.putBoolean("ChurrumaisReturned", this.churrumaisReturned);

        nbt.putBoolean("ZioxSpawned", this.zioxSpawned);
        if (this.zioxUuid != null) nbt.putUuid("ZioxUuid", this.zioxUuid);
        nbt.putBoolean("ZioxRescued", this.zioxRescued);
        nbt.putBoolean("ZioxDead", this.zioxDead);
        nbt.putBoolean("ZioxPendingRespawn", this.zioxPendingRespawn);

        nbt.putBoolean("CharlieUnlocked", this.charlieUnlocked);
        if (this.charlieUuid != null) nbt.putUuid("CharlieUuid", this.charlieUuid);
        nbt.putBoolean("CharliePendingRespawn", this.charliePendingRespawn);

        nbt.putBoolean("AmloUnlocked", this.amloUnlocked);
        if (this.amloUuid != null) nbt.putUuid("AmloUuid", this.amloUuid);
        nbt.putBoolean("AmloPendingRespawn", this.amloPendingRespawn);

        nbt.putBoolean("ObjectsTakenByAnti", this.objectsTakenByAnti);
        nbt.putBoolean("Top1TitleObtained", this.top1TitleObtained);
        return nbt;
    }

    private static void readStringSet(NbtCompound nbt, String key, Set<String> out) {
        if (nbt.contains(key, NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList(key, NbtElement.STRING_TYPE);
            for (int i = 0; i < list.size(); i++) {
                String v = list.getString(i);
                if (!v.isEmpty()) out.add(v);
            }
        }
    }

    private static void writeStringSet(NbtCompound nbt, String key, Set<String> set) {
        NbtList list = new NbtList();
        for (String v : set) {
            list.add(NbtString.of(v));
        }
        nbt.put(key, list);
    }

    public synchronized StoryStep getCurrentStep() {
        return this.currentStep;
    }

    public synchronized void setCurrentStep(StoryStep step) {
        if (this.currentStep != step) {
            this.currentStep = step;
            this.markDirty();
        }
    }

    public synchronized boolean advanceIfAt(StoryStep expected) {
        if (this.currentStep == expected) {
            this.currentStep = expected.next();
            this.markDirty();
            return true;
        }
        return false;
    }

    public synchronized boolean advancePast(StoryStep step) {
        if (this.currentStep.ordinal() <= step.ordinal()) {
            this.currentStep = step.next();
            this.markDirty();
            return true;
        }
        return false;
    }

    public synchronized void markNpcTalked(String npcKey) {
        if (this.completedNpcKeys.add(npcKey)) {
            this.markDirty();
        }
    }

    public synchronized boolean hasNpcBeenTalkedTo(String npcKey) {
        return this.completedNpcKeys.contains(npcKey);
    }

    public synchronized boolean isRoqueSpawned() {
        return roqueSpawned;
    }

    @Nullable
    public synchronized UUID getRoqueUuid() {
        return roqueUuid;
    }

    public synchronized void setRoqueLocation(UUID uuid) {
        this.roqueSpawned = true;
        this.roqueUuid = uuid;
        this.markDirty();
    }

    public synchronized boolean isChurrumaisSpawned() {
        return churrumaisSpawned;
    }

    @Nullable
    public synchronized UUID getChurrumaisUuid() {
        return churrumaisUuid;
    }

    public synchronized void setChurrumaisSpawned(UUID uuid, int vx, int vy, int vz) {
        this.churrumaisSpawned = true;
        this.churrumaisUuid = uuid;
        this.churrumaisVillageX = vx;
        this.churrumaisVillageY = vy;
        this.churrumaisVillageZ = vz;
        this.markDirty();
    }

    public synchronized boolean isChurrumaisFound() {
        return churrumaisFound;
    }

    public synchronized void markChurrumaisFound() {
        if (!this.churrumaisFound) {
            this.churrumaisFound = true;
            this.markDirty();
        }
    }

    public synchronized boolean isChurrumaisReturned() {
        return churrumaisReturned;
    }

    public synchronized void markChurrumaisReturned() {
        if (!this.churrumaisReturned) {
            this.churrumaisReturned = true;
            this.churrumaisFound = true;
            this.markDirty();
        }
    }

    public synchronized boolean isZioxSpawned() {
        return zioxSpawned;
    }

    @Nullable
    public synchronized UUID getZioxUuid() {
        return zioxUuid;
    }

    public synchronized void setZioxUuid(UUID uuid) {
        this.zioxSpawned = true;
        this.zioxUuid = uuid;
        this.zioxPendingRespawn = false;
        this.markDirty();
    }

    public synchronized boolean isZioxRescued() {
        return zioxRescued;
    }

    public synchronized void markZioxRescued() {
        if (!this.zioxRescued) {
            this.zioxRescued = true;
            this.markDirty();
        }
    }

    public synchronized boolean isZioxDead() {
        return zioxDead;
    }

    public synchronized void markZioxDead() {
        this.zioxDead = true;
        this.zioxPendingRespawn = false;
        this.markDirty();
    }

    public synchronized boolean isZioxPendingRespawn() {
        return zioxPendingRespawn && !zioxDead;
    }

    public synchronized void markZioxPendingRespawn() {
        if (!this.zioxDead) {
            this.zioxPendingRespawn = true;
            this.markDirty();
        }
    }

    public synchronized boolean isCharlieUnlocked() {
        return charlieUnlocked;
    }

    public synchronized void unlockCharlie(@Nullable UUID uuid) {
        this.charlieUnlocked = true;
        if (uuid != null) {
            this.charlieUuid = uuid;
            this.charliePendingRespawn = false;
        }
        this.markDirty();
    }

    @Nullable
    public synchronized UUID getCharlieUuid() {
        return charlieUuid;
    }

    public synchronized boolean isCharliePendingRespawn() {
        return charliePendingRespawn;
    }

    public synchronized void markCharliePendingRespawn() {
        this.charliePendingRespawn = true;
        this.markDirty();
    }

    public synchronized boolean isAmloUnlocked() {
        return amloUnlocked;
    }

    public synchronized void unlockAmlo(@Nullable UUID uuid) {
        this.amloUnlocked = true;
        if (uuid != null) {
            this.amloUuid = uuid;
            this.amloPendingRespawn = false;
        }
        this.markDirty();
    }

    @Nullable
    public synchronized UUID getAmloUuid() {
        return amloUuid;
    }

    public synchronized boolean isAmloPendingRespawn() {
        return amloPendingRespawn;
    }

    public synchronized void markAmloPendingRespawn() {
        this.amloPendingRespawn = true;
        this.markDirty();
    }

    public synchronized boolean isObjectsTakenByAnti() {
        return objectsTakenByAnti;
    }

    public synchronized void setObjectsTakenByAnti(boolean taken) {
        if (this.objectsTakenByAnti != taken) {
            this.objectsTakenByAnti = taken;
            this.markDirty();
        }
    }

    public synchronized boolean isTop1TitleObtained() {
        return top1TitleObtained;
    }

    public synchronized void setTop1TitleObtained(boolean obtained) {
        if (this.top1TitleObtained != obtained) {
            this.top1TitleObtained = obtained;
            this.markDirty();
        }
    }

    public synchronized boolean recordSpecialObject(String key) {
        if (key != null && !key.isEmpty() && this.collectedObjectIds.add(key)) {
            this.markDirty();
            return true;
        }
        return false;
    }

    public synchronized Set<String> getCollectedObjectIds() {
        return Set.copyOf(this.collectedObjectIds);
    }

    public synchronized boolean hasObjectOrCompletedMoto() {
        return this.collectedObjectIds.contains(Top1SpecialItemHelper.KEY_MOTO_DE_ROQUE)
                || this.currentStep == StoryStep.COMPLETED;
    }

    public synchronized void scanOnlinePlayersForSpecialObjects(MinecraftServer server) {
        boolean changed = false;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            for (int i = 0; i < player.getInventory().size(); i++) {
                ItemStack st = player.getInventory().getStack(i);
                if (st.isEmpty()) continue;
                String key = Top1SpecialItemHelper.getSpecialObjectKey(st);
                if (!key.isEmpty() && this.collectedObjectIds.add(key)) {
                    changed = true;
                }
                if (st.isOf(ModItem.TITULO_TOP1_REYNOSA) && !this.top1TitleObtained) {
                    this.top1TitleObtained = true;
                    changed = true;
                }
            }
            ItemStack head = player.getEquippedStack(EquipmentSlot.HEAD);
            if (head.isOf(ModItem.TITULO_TOP1_REYNOSA) && !this.top1TitleObtained) {
                this.top1TitleObtained = true;
                changed = true;
            }
        }
        if (changed) {
            this.markDirty();
            broadcastToAll(server);
        }
    }

    public synchronized StoryProgressionSyncPayload toPayload() {
        return new StoryProgressionSyncPayload(
                this.currentStep.getId(),
                new ArrayList<>(this.collectedObjectIds),
                this.top1TitleObtained,
                this.zioxRescued,
                this.zioxDead,
                this.charlieUnlocked,
                this.amloUnlocked,
                this.churrumaisFound,
                this.churrumaisReturned,
                this.objectsTakenByAnti
        );
    }

    public static void syncToPlayer(ServerPlayerEntity player) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        StoryProgressionState state = get(server);
        if (state != null) {
            ServerPlayNetworking.send(player, state.toPayload());
        }
    }

    public static void broadcastToAll(@Nullable MinecraftServer server) {
        if (server == null) return;
        StoryProgressionState state = get(server);
        if (state == null) return;
        StoryProgressionSyncPayload payload = state.toPayload();
        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, payload);
        }
    }
}
