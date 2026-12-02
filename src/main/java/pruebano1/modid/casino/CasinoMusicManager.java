package pruebano1.modid.casino;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.PersistentState;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.network.CasinoMusicControlPayload;
import pruebano1.modid.network.CasinoMusicStatePayload;
import pruebano1.modid.world.DrafteaCasinoManager;

/** Gestión de estado y lógica del sistema. */
public final class CasinoMusicManager {

    public static final int DEFAULT_VOLUME = 70;
    /** Distancia máxima (en bloques) desde la que un jugador puede usar el DJ Controller. */
    private static final double MAX_CONTROL_DISTANCE = 8.0D;
    private static long lastServerTickWallMs = 0L;

    private CasinoMusicManager() {
    }

    /** Recibe una orden de la interfaz del DJ o notificación de fin de pista y la aplica si es válida. */
    public static void handleControl(ServerPlayerEntity player, CasinoMusicControlPayload payload) {
        ServerWorld world = player.getServerWorld();
        if (payload.action() == CasinoMusicControlPayload.ACTION_AUTO_ADVANCE) {
            if (!DrafteaCasinoManager.isInSafeZone(world, player.getBlockPos())) {
                return;
            }
            MusicState state = MusicState.get(player.getServer());
            if (!CasinoSongs.isValid(state.songIndex)
                    || state.songIndex != payload.songIndex()
                    || state.playSerial != payload.volume()) {
                return;
            }
            int duration = Math.max(40, CasinoSongs.SONGS.get(state.songIndex).durationTicks());
            if (state.songElapsedTicks < (duration * 3) / 4) {
                return;
            }
            advanceToNextSong(player.getServer(), state);
            return;
        }

        BlockPos pos = payload.controllerPos();
        // Sección auxiliar
        if (!world.getBlockState(pos).isOf(ModBlocks.DJ_CONTROLLER)) {
            Prueba_no1.LOGGER.warn("[Casino DJ] Orden rechazada: en {} no hay un DJ Controller (hay {})",
                    pos, world.getBlockState(pos));
            return;
        }
        if (player.squaredDistanceTo(pos.toCenterPos()) > MAX_CONTROL_DISTANCE * MAX_CONTROL_DISTANCE) {
            Prueba_no1.LOGGER.warn("[Casino DJ] Orden rechazada: {} está demasiado lejos del DJ Controller",
                    player.getName().getString());
            return;
        }
        Prueba_no1.LOGGER.debug("[Casino DJ] {} -> acción {} canción {} volumen {}",
                player.getName().getString(), payload.action(), payload.songIndex(), payload.volume());

        MusicState state = MusicState.get(player.getServer());
        switch (payload.action()) {
            case CasinoMusicControlPayload.ACTION_PLAY -> {
                if (!CasinoSongs.isValid(payload.songIndex())) {
                    return;
                }
                state.songIndex = payload.songIndex();
                state.songElapsedTicks = 0;
                state.songElapsedMs = 0L;
                state.playSerial++;
            }
            case CasinoMusicControlPayload.ACTION_STOP -> {
                state.songIndex = -1;
                state.songElapsedTicks = 0;
                state.songElapsedMs = 0L;
                state.playSerial++;
            }
            case CasinoMusicControlPayload.ACTION_VOLUME -> state.volume = MathHelper.clamp(payload.volume(), 0, 100);
            default -> {
                return;
            }
        }
        state.markDirty();
        broadcast(player.getServer());
    }

    /** Ejecuta la actualización periódica. */
    public static void tickServer(MinecraftServer server) {
        if (server == null) {
            return;
        }
        long now = System.currentTimeMillis();
        long deltaMs = (lastServerTickWallMs > 0L) ? (now - lastServerTickWallMs) : 50L;
        lastServerTickWallMs = now;
        if (deltaMs < 20L || deltaMs > 500L) {
            deltaMs = 50L;
        }

        MusicState state = MusicState.get(server);
        if (!CasinoSongs.isValid(state.songIndex)) {
            state.songElapsedTicks = 0;
            state.songElapsedMs = 0L;
            return;
        }
        state.songElapsedMs += deltaMs;
        state.songElapsedTicks = (int) (state.songElapsedMs / 50L);
        int duration = Math.max(40, CasinoSongs.SONGS.get(state.songIndex).durationTicks());
        if (state.songElapsedTicks >= duration) {
            advanceToNextSong(server, state);
        } else if (state.songElapsedTicks > 0 && state.songElapsedTicks % 200 == 0) {
            state.markDirty();
        }
    }

    private static void advanceToNextSong(MinecraftServer server, MusicState state) {
        state.songIndex = (state.songIndex + 1) % CasinoSongs.SONGS.size();
        state.songElapsedTicks = 0;
        state.songElapsedMs = 0L;
        state.playSerial++;
        state.markDirty();
        broadcast(server);
    }

    public static void broadcast(MinecraftServer server) {
        CasinoMusicStatePayload payload = createPayload(server);
        for (ServerPlayerEntity player : PlayerLookup.all(server)) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    public static void sendTo(ServerPlayerEntity player) {
        ServerPlayNetworking.send(player, createPayload(player.getServer()));
    }

    private static CasinoMusicStatePayload createPayload(MinecraftServer server) {
        MusicState state = MusicState.get(server);
        int song = CasinoSongs.isValid(state.songIndex) ? state.songIndex : -1;
        return new CasinoMusicStatePayload(song, state.volume, state.playSerial);
    }

    /** Se guarda con el mundo para que la música siga elegida al volver a entrar. */
    public static class MusicState extends PersistentState {

        public static final String STATE_ID = "prueba_no1_casino_music";

        public static final Type<MusicState> TYPE = new Type<>(
                MusicState::new,
                MusicState::fromNbt,
                DataFixTypes.SAVED_DATA_COMMAND_STORAGE
        );

        private int songIndex = -1;
        private int volume = DEFAULT_VOLUME;
        private int playSerial = 0;
        private int songElapsedTicks = 0;
        private long songElapsedMs = 0L;

        public static MusicState get(MinecraftServer server) {
            return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, STATE_ID);
        }

        public static MusicState fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            MusicState state = new MusicState();
            state.songIndex = nbt.contains("Song") ? nbt.getInt("Song") : -1;
            state.volume = nbt.contains("Volume") ? MathHelper.clamp(nbt.getInt("Volume"), 0, 100) : DEFAULT_VOLUME;
            state.playSerial = nbt.getInt("Serial");
            state.songElapsedTicks = 0;
            state.songElapsedMs = 0L;
            return state;
        }

        @Override
        public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
            nbt.putInt("Song", songIndex);
            nbt.putInt("Volume", volume);
            nbt.putInt("Serial", playSerial);
            nbt.putInt("Elapsed", songElapsedTicks);
            return nbt;
        }
    }
}
