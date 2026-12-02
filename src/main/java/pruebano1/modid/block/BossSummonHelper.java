package pruebano1.modid.block;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Gestión de estado y lógica del sistema. */
public final class BossSummonHelper {

    private BossSummonHelper() {
    }

    public static boolean ensureAllPlayersPresent(
            ServerWorld serverWorld,
            BlockPos altarPos,
            PlayerEntity caller,
            String blockTitle,
            String bossDisplayName,
            double fallbackDistance,
            Predicate<BlockPos> dungeonAreaCheck
    ) {
        return ensureAllPlayersPresent(
                serverWorld,
                altarPos,
                caller,
                blockTitle,
                bossDisplayName,
                "la dungeon",
                fallbackDistance,
                dungeonAreaCheck
        );
    }

    public static boolean ensureAllPlayersPresent(
            ServerWorld serverWorld,
            BlockPos altarPos,
            PlayerEntity caller,
            String blockTitle,
            String bossDisplayName,
            String dungeonDisplayName,
            double fallbackDistance,
            Predicate<BlockPos> dungeonAreaCheck
    ) {
        if (caller instanceof ServerPlayerEntity sp && sp.isCreative() && sp.hasPermissionLevel(2)) {
            return true;
        }
        boolean altarInsideDungeon = dungeonAreaCheck.test(altarPos);
        List<ServerPlayerEntity> allPlayers = serverWorld.getServer().getPlayerManager().getPlayerList();
        List<String> missingNames = new ArrayList<>();
        List<ServerPlayerEntity> missingPlayers = new ArrayList<>();
        int presentCount = 0;
        int totalEligible = 0;

        for (ServerPlayerEntity p : allPlayers) {
            if (p.isSpectator() || !p.isAlive()) {
                continue;
            }
            totalEligible++;
            boolean sameWorld = p.getServerWorld() == serverWorld;
            boolean inPlace = sameWorld && (altarInsideDungeon
                    ? dungeonAreaCheck.test(p.getBlockPos())
                    : p.getBlockPos().isWithinDistance(altarPos, fallbackDistance));
            if (inPlace) {
                presentCount++;
            } else {
                missingNames.add(p.getName().getString());
                missingPlayers.add(p);
            }
        }

        if (!missingNames.isEmpty()) {
            serverWorld.playSound(null, altarPos, SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.BLOCKS, 0.9F, 0.75F);
            String joined = String.join(", ", missingNames);
            String placeLabel = altarInsideDungeon ? dungeonDisplayName : "el área de invocación";
            caller.sendMessage(
                    Text.literal(blockTitle + ": ")
                            .formatted(Formatting.RED)
                            .append(Text.literal(
                                    "Todos los jugadores conectados deben estar dentro de " + placeLabel
                                            + " para invocar a " + bossDisplayName
                                            + " (" + presentCount + "/" + totalEligible
                                            + "). Faltan: " + joined
                            ).formatted(Formatting.YELLOW)),
                    false
            );
            for (ServerPlayerEntity absent : missingPlayers) {
                absent.sendMessage(
                        Text.literal("[Jefe] " + caller.getName().getString() + " y el escuadrón te esperan en "
                                        + placeLabel + " (X " + altarPos.getX() + ", Z " + altarPos.getZ()
                                        + ") para invocar a " + bossDisplayName + ".")
                                .formatted(Formatting.AQUA),
                        false
                );
                absent.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.MASTER, 0.65F, 1.15F);
            }
            return false;
        }
        return true;
    }
}
