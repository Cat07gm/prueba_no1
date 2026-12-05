package pruebano1.modid.world;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.PropertyMap;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Blocks;
import net.minecraft.block.SkullBlock;
import net.minecraft.block.entity.SkullBlockEntity;
import net.minecraft.component.type.ProfileComponent;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.UserCache;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.block.DeathMuralBlock;
import pruebano1.modid.block.DeathMuralBlockEntity;
import pruebano1.modid.entity.BananaProjectileEntity;
import pruebano1.modid.entity.CasaJoseTorresMobEntity;
import pruebano1.modid.entity.CharlieEpsteinSummonHelper;
import pruebano1.modid.entity.CharlieKirkEntity;
import pruebano1.modid.entity.CisternaHoodedEntity;
import pruebano1.modid.entity.DamaDelAbismoEntity;
import pruebano1.modid.entity.DonaldTrumpEntity;
import pruebano1.modid.entity.FerOvillaEntity;
import pruebano1.modid.entity.GuardBulletProjectileEntity;
import pruebano1.modid.entity.GuardRocketProjectileEntity;
import pruebano1.modid.entity.IceBallProjectileEntity;
import pruebano1.modid.entity.JefriPensteinEntity;
import pruebano1.modid.entity.JoseTorresEntity;
import pruebano1.modid.entity.KotexProjectileEntity;
import pruebano1.modid.entity.MangoProjectileEntity;
import pruebano1.modid.entity.MolotovProjectileEntity;
import pruebano1.modid.entity.NinaFubolitaEntity;
import pruebano1.modid.entity.PiDidiEntity;
import pruebano1.modid.entity.SoccerBallProjectileEntity;
import pruebano1.modid.entity.ValentinaPrietaEntity;
import pruebano1.modid.entity.VitorJugoEntity;
import pruebano1.modid.entity.AbyssalWaterBoltEntity;
import pruebano1.modid.entity.AntiLonTerryEntity;
import pruebano1.modid.entity.WhiteHouseGuardEntity;
import pruebano1.modid.entity.YostinBiberEntity;
import pruebano1.modid.network.DeathMuralOpenPayload;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Gestión de estado y lógica del sistema. */
public class DeathMuralState extends PersistentState {

    public static final String STATE_ID = "prueba_no1_death_mural";

    public static final String BOSS_JEFRI = "jefri_penstein";
    public static final String BOSS_PI_DIDI = "pi_didi";
    public static final String BOSS_JOSE = "jose_torres";
    public static final String BOSS_CHARLIE = "charlie_kirk";
    public static final String BOSS_TRUMP = "donald_trump";
    public static final String BOSS_AMLO = "amlo";
    public static final String BOSS_CLAUDIA = "claudia_sheinbaum";
    public static final String BOSS_DAMA = "dama_del_abismo";
    public static final String BOSS_FUBOLITA = "nina_fubolita";
    public static final String BOSS_ANTIS = "antis";
    public static final String BOSS_WORLD = "mundo";

    private static final Map<String, String> BOSS_LABELS = new LinkedHashMap<>();

    static {
        BOSS_LABELS.put(BOSS_JEFRI, "Jefri Penstein");
        BOSS_LABELS.put(BOSS_PI_DIDI, "Pi Didi");
        BOSS_LABELS.put(BOSS_JOSE, "José Torres");
        BOSS_LABELS.put(BOSS_CHARLIE, "Charlie Kirk");
        BOSS_LABELS.put(BOSS_TRUMP, "Donald Trump");
        BOSS_LABELS.put(BOSS_AMLO, "AMLO");
        BOSS_LABELS.put(BOSS_CLAUDIA, "Claudia Sheinbaum");
        BOSS_LABELS.put(BOSS_DAMA, "Debani");
        BOSS_LABELS.put(BOSS_FUBOLITA, "La Niña Futbolista");
        BOSS_LABELS.put(BOSS_ANTIS, "Antis");
        BOSS_LABELS.put(BOSS_WORLD, "Mundo+");
    }

    public static final Type<DeathMuralState> TYPE = new Type<>(
            DeathMuralState::new,
            DeathMuralState::fromNbt,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );

    public record DeathAttribution(String bossKey, String causeText) {
    }

    public static final class PlayerDeathRecord {
        public final UUID uuid;
        public String name;
        public int deaths;
        public long streakStartTick;
        public String lastCause;

        PlayerDeathRecord(UUID uuid, String name, int deaths, long streakStartTick, String lastCause) {
            this.uuid = uuid;
            this.name = name;
            this.deaths = deaths;
            this.streakStartTick = streakStartTick;
            this.lastCause = lastCause;
        }
    }

    private final Map<UUID, PlayerDeathRecord> players = new LinkedHashMap<>();
    private final Map<String, Integer> bossKills = new LinkedHashMap<>();
    private int totalDeaths = 0;
    private boolean pendingLobbySync = false;

    public DeathMuralState() {
        for (String key : BOSS_LABELS.keySet()) {
            bossKills.put(key, 0);
        }
    }

    public static DeathMuralState get(ServerWorld world) {
        ServerWorld overworld = world.getServer().getOverworld();
        return overworld.getPersistentStateManager().getOrCreate(TYPE, STATE_ID);
    }

    public static DeathMuralState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        DeathMuralState state = new DeathMuralState();
        state.totalDeaths = nbt.getInt("TotalDeaths");
        state.pendingLobbySync = nbt.getBoolean("PendingLobbySync");

        if (nbt.contains("BossKills", NbtElement.COMPOUND_TYPE)) {
            NbtCompound bk = nbt.getCompound("BossKills");
            for (String key : BOSS_LABELS.keySet()) {
                state.bossKills.put(key, bk.getInt(key));
            }
        }

        if (nbt.contains("Players", NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList("Players", NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound tag = list.getCompound(i);
                if (!tag.containsUuid("Uuid")) {
                    continue;
                }
                UUID uuid = tag.getUuid("Uuid");
                String name = tag.getString("Name");
                int deaths = tag.getInt("Deaths");
                long streakStart = tag.getLong("StreakStartTick");
                String lastCause = tag.getString("LastCause");
                if (lastCause == null || lastCause.isEmpty()) {
                    lastCause = deaths == 0 ? "Invicto hasta ahora" : "Desconocido";
                }
                state.players.put(uuid, new PlayerDeathRecord(uuid, name, deaths, streakStart, lastCause));
            }
        }
        return state;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        nbt.putInt("TotalDeaths", this.totalDeaths);
        nbt.putBoolean("PendingLobbySync", this.pendingLobbySync);

        NbtCompound bk = new NbtCompound();
        for (Map.Entry<String, Integer> entry : this.bossKills.entrySet()) {
            bk.putInt(entry.getKey(), entry.getValue());
        }
        nbt.put("BossKills", bk);

        NbtList list = new NbtList();
        for (PlayerDeathRecord r : this.players.values()) {
            NbtCompound tag = new NbtCompound();
            tag.putUuid("Uuid", r.uuid);
            tag.putString("Name", r.name);
            tag.putInt("Deaths", r.deaths);
            tag.putLong("StreakStartTick", r.streakStartTick);
            tag.putString("LastCause", r.lastCause);
            list.add(tag);
        }
        nbt.put("Players", list);
        return nbt;
    }

    public static void onPlayerJoin(ServerPlayerEntity player) {
        if (player == null || player.getServer() == null) {
            return;
        }
        ServerWorld overworld = player.getServer().getOverworld();
        if (overworld == null) {
            return;
        }
        DeathMuralState state = get(overworld);
        UUID uuid = player.getUuid();
        String name = player.getName().getString();
        PlayerDeathRecord existing = state.players.get(uuid);
        if (existing == null) {
            state.players.put(uuid, new PlayerDeathRecord(uuid, name, 0, overworld.getTime(), "Invicto hasta ahora"));
            state.markDirty();
            refreshLobbyMuralAndPodium(overworld);
        } else if (!existing.name.equals(name)) {
            existing.name = name;
            state.markDirty();
            refreshLobbyMuralAndPodium(overworld);
        }
    }

    public static void recordPlayerDeath(MinecraftServer server, ServerPlayerEntity deadPlayer, DamageSource source) {
        if (server == null || deadPlayer == null) {
            return;
        }
        ServerWorld overworld = server.getOverworld();
        if (overworld == null) {
            return;
        }
        DeathMuralState state = get(overworld);
        DeathAttribution attr = classifyKiller(deadPlayer, source);

        UUID uuid = deadPlayer.getUuid();
        String name = deadPlayer.getName().getString();
        long now = overworld.getTime();

        PlayerDeathRecord rec = state.players.get(uuid);
        if (rec == null) {
            rec = new PlayerDeathRecord(uuid, name, 1, now, attr.causeText());
            state.players.put(uuid, rec);
        } else {
            rec.name = name;
            rec.deaths++;
            rec.streakStartTick = now;
            rec.lastCause = attr.causeText();
        }

        state.totalDeaths++;
        state.bossKills.merge(attr.bossKey(), 1, Integer::sum);
        state.markDirty();

        refreshLobbyMuralAndPodium(overworld);
    }

    public static DeathAttribution classifyKiller(ServerPlayerEntity deadPlayer, DamageSource source) {
        DownedStateManager.BleedOutOrigin bleedOrigin = DownedStateManager.consumeBleedOutOrigin(deadPlayer.getUuid());
        if (bleedOrigin != null) {
            return new DeathAttribution(bleedOrigin.bossKey(), bleedOrigin.causeText());
        }

        Entity attacker = source.getAttacker();
        Entity direct = source.getSource();
        if (attacker == null && direct instanceof ProjectileEntity proj) {
            attacker = proj.getOwner();
        }
        if (attacker == null) {
            LivingEntity prime = deadPlayer.getPrimeAdversary();
            if (prime != null) {
                attacker = prime;
            }
        }

        if (attacker instanceof AntiLonTerryEntity) {
            return new DeathAttribution(BOSS_ANTIS, "Eliminado por Anti Lon Terry");
        }
        if (attacker instanceof JefriPensteinEntity jefri && jefri.isAntiClone()) {
            return new DeathAttribution(BOSS_ANTIS, "Papeado por Anti Jefri Penstein");
        }
        if (attacker instanceof JoseTorresEntity jose && jose.isAntiClone()) {
            return new DeathAttribution(BOSS_ANTIS, "Congelado por Anti José Torres");
        }
        if (attacker instanceof CharlieKirkEntity charlie && charlie.isAntiClone()) {
            return new DeathAttribution(BOSS_ANTIS, "Debate corrupto de Anti Charlie Kirk");
        }
        if (attacker instanceof DonaldTrumpEntity trump && trump.isAntiClone()) {
            return new DeathAttribution(BOSS_ANTIS, "Decreto corrupto de Anti Donald Trump");
        }
        if (attacker instanceof pruebano1.modid.entity.ClaudiaSheinbaumEntity claudia && claudia.isAntiClone()) {
            return new DeathAttribution(BOSS_ANTIS, "Carpeta corrupta de Anti Claudia Sheinbaum");
        }
        if (attacker instanceof DamaDelAbismoEntity dama && dama.isAntiClone()) {
            return new DeathAttribution(BOSS_ANTIS, "Ahogado por Anti Debani");
        }
        if (attacker != null && attacker.getCommandTags().contains(AntiLonTerryDungeonManager.ANTI_SUMMON_TAG)) {
            if (CharlieEpsteinSummonHelper.isEpsteinSummon(attacker)) {
                return new DeathAttribution(BOSS_ANTIS, "Debate corrupto de Anti Charlie Kirk");
            }
            if (attacker.getCommandTags().contains(pruebano1.modid.entity.ClaudiaSheinbaumEntity.CLAUDIA_SUMMON_TAG)) {
                return new DeathAttribution(BOSS_ANTIS, "Carpeta corrupta de Anti Claudia Sheinbaum");
            }
            return new DeathAttribution(BOSS_ANTIS, "Eliminado por invocación Anti");
        }
        if (AntiLonTerryDungeonManager.isAntiTeam(direct)) {
            return new DeathAttribution(BOSS_ANTIS, "Eliminado por los Antis");
        }

        if (attacker instanceof JefriPensteinEntity || direct instanceof KotexProjectileEntity) {
            return new DeathAttribution(BOSS_JEFRI, "Papeado por Jefri Penstein");
        }
        if (attacker instanceof PiDidiEntity) {
            return new DeathAttribution(BOSS_PI_DIDI, "Aceite mortal de Pi Didi");
        }
        if (attacker instanceof JoseTorresEntity || direct instanceof IceBallProjectileEntity) {
            return new DeathAttribution(BOSS_JOSE, "Congelado por José Torres");
        }
        if (direct instanceof MangoProjectileEntity) {
            return new DeathAttribution(BOSS_WORLD, "Mangazo de Carlita");
        }
        if (attacker instanceof CasaJoseTorresMobEntity jtm) {
            String msg = switch (jtm.getMember()) {
                case GUSGRI -> "Podcast letal de Gusgri";
                case TIA_KARI -> "Regaño letal de Tía Kari";
                case CARLITA -> "Eliminado por Carlita";
                case GRUPO_FIRME -> "Concierto mortal de Grupo Firme";
            };
            return new DeathAttribution(BOSS_WORLD, msg);
        }
        if (attacker instanceof CharlieKirkEntity || CharlieEpsteinSummonHelper.isEpsteinSummon(attacker)) {
            return new DeathAttribution(BOSS_CHARLIE, "Debate letal de Charlie Kirk");
        }
        if (attacker instanceof DonaldTrumpEntity) {
            return new DeathAttribution(BOSS_TRUMP, "Decreto arancelario de Donald Trump");
        }
        if (attacker instanceof pruebano1.modid.entity.AmloEntity) {
            return new DeathAttribution(BOSS_AMLO, "Ataque especial de AMLO");
        }
        if (attacker instanceof pruebano1.modid.entity.ClaudiaSheinbaumEntity
                || (attacker != null && attacker.getCommandTags().contains(pruebano1.modid.entity.ClaudiaSheinbaumEntity.CLAUDIA_SUMMON_TAG))) {
            return new DeathAttribution(BOSS_CLAUDIA, "Carpeta o embate de Claudia Sheinbaum");
        }
        if (attacker instanceof pruebano1.modid.entity.PalacioNacionalMobEntity pm) {
            String msg = switch (pm.getVariant()) {
                case ABANDERADO -> "Arenga de Militante de Morena";
                case SERVIDOR_NACION -> "Auditoría de Servidor de la Nación";
                case VOCERO_MANANERA -> "Onda mañanera del Vocero";
                case GRANADERO -> "Escudazo de Granadero del Zócalo";
            };
            return new DeathAttribution(BOSS_WORLD, msg);
        }
        if (attacker instanceof WhiteHouseGuardEntity
                || direct instanceof GuardBulletProjectileEntity
                || direct instanceof GuardRocketProjectileEntity) {
            return new DeathAttribution(BOSS_WORLD, "Servicio Secreto de la Casa Blanca");
        }
        if (attacker instanceof YostinBiberEntity) {
            return new DeathAttribution(BOSS_WORLD, "Papeado por Yostin Biber");
        }
        if (attacker instanceof VitorJugoEntity) {
            return new DeathAttribution(BOSS_WORLD, "Tumbado por Vitor Jugo");
        }
        if (attacker instanceof FerOvillaEntity || direct instanceof BananaProjectileEntity) {
            return new DeathAttribution(BOSS_WORLD, "Platanazo de Fer Ovilla");
        }
        if (attacker instanceof ValentinaPrietaEntity) {
            return new DeathAttribution(BOSS_WORLD, "Estallido de Valentina Prieta");
        }
        if (attacker instanceof DamaDelAbismoEntity || direct instanceof AbyssalWaterBoltEntity) {
            return new DeathAttribution(BOSS_DAMA, "Ahogado por Debani");
        }
        if (attacker instanceof NinaFubolitaEntity || direct instanceof SoccerBallProjectileEntity) {
            return new DeathAttribution(BOSS_FUBOLITA, "Balonazo de La Niña Futbolista");
        }
        if (attacker instanceof CisternaHoodedEntity hooded) {
            String msg = switch (hooded.getVariant()) {
                case MOLOTOV -> "Calcinado por Buscadora Incendiaria";
                case SIGN -> "Golpeado por Buscadora del Cartel";
                case PEPPER_GAS -> "Cegado por Buscadora de Gas";
                case BLOATED_BOMBER -> "Desintegrado por La gran buscadora";
                case FEMINISTA -> "Eliminado por Feminista";
            };
            return new DeathAttribution(BOSS_WORLD, msg);
        }
        if (direct instanceof MolotovProjectileEntity) {
            return new DeathAttribution(BOSS_WORLD, "Calcinado por Molotov de La Cisterna");
        }
        if (attacker instanceof PlayerEntity p) {
            return new DeathAttribution(BOSS_WORLD, "Traición de " + p.getName().getString());
        }
        if (attacker != null) {
            return new DeathAttribution(BOSS_WORLD, "Eliminado por " + attacker.getName().getString());
        }

        if (source.isOf(DamageTypes.FALL)) {
            return new DeathAttribution(BOSS_WORLD, "Gravedad traicionera");
        }
        if (source.isOf(DamageTypes.LAVA) || source.isOf(DamageTypes.IN_FIRE) || source.isOf(DamageTypes.ON_FIRE)) {
            return new DeathAttribution(BOSS_WORLD, "Rosticería involuntaria");
        }
        if (source.isOf(DamageTypes.OUT_OF_WORLD)) {
            return new DeathAttribution(BOSS_WORLD, "Salto directo al vacío");
        }
        if (source.isOf(DamageTypes.DROWN)) {
            return new DeathAttribution(BOSS_WORLD, "Se le olvidó respirar bajo el agua");
        }
        if (source.isOf(DamageTypes.EXPLOSION) || source.isOf(DamageTypes.PLAYER_EXPLOSION)) {
            return new DeathAttribution(BOSS_WORLD, "Explosión sin seguro médico");
        }
        return new DeathAttribution(BOSS_WORLD, "Baja por el entorno");
    }

    public List<PlayerDeathRecord> getSortedPlayers() {
        List<PlayerDeathRecord> list = new ArrayList<>(this.players.values());
        list.sort(Comparator.<PlayerDeathRecord>comparingInt(r -> r.deaths).reversed()
                .thenComparing(r -> r.name, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    @Nullable
    public PlayerDeathRecord getTopDeadPlayer() {
        List<PlayerDeathRecord> sorted = getSortedPlayers();
        if (sorted.isEmpty() || sorted.get(0).deaths <= 0) {
            return null;
        }
        return sorted.get(0);
    }

    public Map<String, Integer> getBossKills() {
        return this.bossKills;
    }

    public static String getBossDisplayName(String key) {
        return BOSS_LABELS.getOrDefault(key, key);
    }

    public int getTotalDeaths() {
        return this.totalDeaths;
    }

    public static void openMuralFor(ServerPlayerEntity viewer) {
        if (viewer == null || viewer.getServer() == null) {
            return;
        }
        ServerWorld overworld = viewer.getServer().getOverworld();
        if (overworld == null) {
            return;
        }
        DeathMuralState state = get(overworld);
        long now = overworld.getTime();

        List<DeathMuralOpenPayload.PlayerDeathEntry> playerEntries = new ArrayList<>();
        for (PlayerDeathRecord r : state.getSortedPlayers()) {
            long ticksAlive = Math.max(0L, now - r.streakStartTick);
            int streakMinutes = (int) (ticksAlive / 1200L);
            playerEntries.add(new DeathMuralOpenPayload.PlayerDeathEntry(
                    r.name, r.deaths, streakMinutes, sanitizeNoBang(r.lastCause)
            ));
        }

        List<DeathMuralOpenPayload.BossKillEntry> bossEntries = new ArrayList<>();
        for (Map.Entry<String, String> def : BOSS_LABELS.entrySet()) {
            int kills = state.bossKills.getOrDefault(def.getKey(), 0);
            bossEntries.add(new DeathMuralOpenPayload.BossKillEntry(def.getKey(), def.getValue(), kills));
        }
        bossEntries.sort(Comparator.<DeathMuralOpenPayload.BossKillEntry>comparingInt(DeathMuralOpenPayload.BossKillEntry::kills).reversed());

        ServerPlayNetworking.send(viewer, new DeathMuralOpenPayload(state.totalDeaths, playerEntries, bossEntries));
    }

    public static void syncLobbyIfPending(@Nullable ServerWorld overworld) {
        if (overworld == null || overworld.getRegistryKey() != World.OVERWORLD) {
            return;
        }
        DeathMuralState state = get(overworld);
        if (state.pendingLobbySync) {
            refreshLobbyMuralAndPodium(overworld);
        }
    }

    /** Método auxiliar del módulo. */
    public static void refreshLobbyMuralAndPodium(ServerWorld overworld) {
        if (overworld == null || overworld.getRegistryKey() != World.OVERWORLD) {
            return;
        }
        LobbyTowerManager.LobbyAnchor anchor = LobbyTowerManager.getAnchor(overworld.getServer());
        if (anchor == null) {
            return;
        }
        DeathMuralState state = get(overworld);
        BlockPos muralPos = anchor.deathMuralPos();
        BlockPos podiumHeadPos = anchor.deathPodiumHeadPos();

        boolean muralLoaded = overworld.isChunkLoaded(muralPos.getX() >> 4, muralPos.getZ() >> 4);
        boolean podiumLoaded = overworld.isChunkLoaded(podiumHeadPos.getX() >> 4, podiumHeadPos.getZ() >> 4);

        if (muralLoaded && overworld.getBlockEntity(muralPos) instanceof DeathMuralBlockEntity muralEntity) {
            muralEntity.updateFromState(state);
        }
        if (podiumLoaded
                && overworld.getBlockState(podiumHeadPos).isOf(Blocks.PLAYER_HEAD)
                && overworld.getBlockEntity(podiumHeadPos) instanceof SkullBlockEntity skull) {
            PlayerDeathRecord top = state.getTopDeadPlayer();
            if (top != null) {
                ProfileComponent profile = resolveProfile(overworld.getServer(), top.uuid, top.name);
                skull.setOwner(profile);
                skull.markDirty();
                overworld.updateListeners(podiumHeadPos, skull.getCachedState(), skull.getCachedState(), 3);
            }
        }

        boolean stillPending = !muralLoaded || !podiumLoaded;
        if (state.pendingLobbySync != stillPending) {
            state.pendingLobbySync = stillPending;
            state.markDirty();
        }
    }

    public static void ensureMuralAndPodiumBlocks(ServerWorld overworld, LobbyTowerManager.LobbyAnchor anchor) {
        BlockPos muralPos = anchor.deathMuralPos();
        overworld.getChunk(muralPos.getX() >> 4, muralPos.getZ() >> 4);

        int bx = muralPos.getX();
        int deckY = muralPos.getY();
        int bz = muralPos.getZ();

        // Limpieza de entidades
        for (int dz = -2; dz <= 3; dz++) {
            for (int dy = 0; dy <= 3; dy++) {
                overworld.setBlockState(new BlockPos(bx, deckY + dy, bz + dz), Blocks.AIR.getDefaultState());
            }
        }

        DeathMuralBlock.placeTotemStructure(overworld, muralPos, net.minecraft.util.math.Direction.EAST);

        // Podio adyacente en bz + 3 con la cabeza del jugador #1 en muertes
        BlockPos podiumBase = new BlockPos(bx, deckY, bz + 3);
        BlockPos podiumHead = anchor.deathPodiumHeadPos();
        overworld.setBlockState(podiumBase, Blocks.QUARTZ_PILLAR.getDefaultState());
        overworld.setBlockState(
                podiumHead,
                Blocks.PLAYER_HEAD.getDefaultState().with(SkullBlock.ROTATION, 12)
        );

        refreshLobbyMuralAndPodium(overworld);
    }

    private static ProfileComponent resolveProfile(@Nullable MinecraftServer server, UUID uuid, String name) {
        if (server != null) {
            ServerPlayerEntity online = server.getPlayerManager().getPlayer(uuid);
            if (online != null) {
                return new ProfileComponent(online.getGameProfile());
            }
            UserCache cache = server.getUserCache();
            if (cache != null) {
                Optional<GameProfile> cached = cache.getByUuid(uuid);
                if (cached.isPresent()) {
                    return new ProfileComponent(cached.get());
                }
            }
        }
        return new ProfileComponent(Optional.ofNullable(name), Optional.ofNullable(uuid), new PropertyMap());
    }

    private static String sanitizeNoBang(String input) {
        if (input == null) {
            return "";
        }
        return input.replace("\u0021", "").replace("\u00A1", "");
    }
}
