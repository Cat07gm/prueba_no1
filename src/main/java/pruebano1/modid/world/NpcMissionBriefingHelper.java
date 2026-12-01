package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import pruebano1.modid.ModSounds;
import pruebano1.modid.entity.TonyFase3Entity;
import pruebano1.modid.network.PibbleDialoguePayload;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.List;

/** Gestión de estado y lógica del sistema. */
public final class NpcMissionBriefingHelper {

    private NpcMissionBriefingHelper() {
    }

    public static void handleCasinoNpcTalk(Entity npc, ServerPlayerEntity player) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }

        if (npc instanceof TonyFase3Entity) {
            StoryDialogueManager.tryHandleNpcDialogue(player, npc, "guardia_tony", "Guardia Tony");
            return;
        }

        StoryProgressionState story = StoryProgressionState.get(server);
        DungeonProgressionState prog = DungeonProgressionState.get(server);
        if (story != null && !story.hasNpcBeenTalkedTo("guardia_tony")) {
            player.getServerWorld().playSound(
                    null, npc.getX(), npc.getY(), npc.getZ(),
                    ModSounds.PIBBLE_TALK, SoundCategory.NEUTRAL, 0.55F, 0.92F
            );
            ServerPlayNetworking.send(player, new PibbleDialoguePayload(
                    "Tony",
                    "",
                    List.of("Qué onda we, yo nomás vengo a apostar unas Tony Coins. Si vienes por jale, platiquen con Guardia Tony acá en el casino."),
                    135
            ));
            NpcAmbientTipsManager.markDialogueBusy(player, 200);
            return;
        }

        DungeonStage nextStage = prog != null ? prog.getNextActiveStage() : DungeonStage.ISLA_PENSTEIN;
        List<String> lines = new java.util.ArrayList<>(buildClientLines(nextStage));
        lines.add("Si quieres sacar Tony Coins y Cajas Misteriosas extras, haz Shift + clic derecho conmigo para agarrar encargos de Draftea.");
        if (nextStage != null) {
            DungeonProgressionState.assignCurrentOrStageMission(server, nextStage);
        }

        player.getServerWorld().playSound(
                null, npc.getX(), npc.getY(), npc.getZ(),
                ModSounds.PIBBLE_TALK, SoundCategory.NEUTRAL, 0.55F, 0.92F
        );
        ServerPlayNetworking.send(player, new PibbleDialoguePayload("Tony", "", lines, 140));
        NpcAmbientTipsManager.markDialogueBusy(player, Math.max(200, lines.size() * 150));
    }

    private static List<String> buildClientLines(DungeonStage stage) {
        if (stage == null) {
            return List.of(
                    "Dicen por todas las mesas que ya bajaron a todos los jefes y quedaron TOP 1 de Reynosa Tamaulipas. Échense unas tiradas en la Draftea."
            );
        }
        return switch (stage) {
            case ISLA_PENSTEIN -> List.of(
                    "Si van saliendo de cacería, Netanyahu en las aldeas israelitas vende el mapa para Isla Penstein.",
                    "Aguas con los Niños rondando el patio y con Pi Didi adentro de la mansión."
            );
            case CASA_JOSE_TORRES -> List.of(
                    "Dicen que ya toca caerle a la Casa de José Torres en tierra firme. Netanyahu vende ese mapa en las aldeas israelitas.",
                    "Llévense su acordeón al Cassete de Podcast en el patio y prepárense para el frío."
            );
            case CASA_BLANCA -> List.of(
                    "El que sigue anda en La Casa Blanca; el mapa lo tiene Netanyahu en las aldeas israelitas.",
                    "Trucha con los guardias armados de afuera y con Donald Trump cuando Charlie pierda la mitad de vida."
            );
            case PALACIO_NACIONAL -> List.of(
                    "Ahora dicen que sigue El Palacio Nacional frente al Zócalo. Chequen el mapa con Netanyahu en las aldeas israelitas.",
                    "Llévense varios tótems para la Casilla Electoral con Claudia Sheinbaum."
            );
            case CISTERNA -> List.of(
                    "Dicen que entre el bosque con niebla está La Cisterna. Netanyahu les suelta el mapa en las aldeas israelitas.",
                    "Pongan el balón en la cancha para abrir la compuerta y llévense respiración acuática."
            );
            case ANTI_LON_TERRY -> List.of(
                    "Con lo del Overworld resuelto ya nomás queda ir al End por Zona Anti. Pídanle el mapa a Netanyahu en las aldeas israelitas.",
                    "Si pueden háganse las Alas Scarty para cruzar los cubos flotantes sin caer al vacío."
            );
        };
    }
}
