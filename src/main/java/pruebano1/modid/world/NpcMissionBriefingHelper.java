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
                    List.of("Qué onda we, yo nomás vengo a apostar unas Tony Coins. Si andan buscando jale platiquen con Guardia Tony acá en el casino."),
                    135
            ));
            NpcAmbientTipsManager.markDialogueBusy(player, 200);
            return;
        }

        DungeonStage nextStage = prog != null ? prog.getNextActiveStage() : DungeonStage.ISLA_PENSTEIN;
        List<String> lines = new java.util.ArrayList<>(buildClientLines(nextStage));
        lines.add("Si quieren sacar Tony Coins y Cajas Misteriosas extras, háganme Shift y clic derecho para agarrar encargos de Draftea.");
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
                    "Dicen por todas las mesas que ya se echaron a todos los jefes y quedaron TOP 1 de Reynosa Tamaulipas. Échense unas tiradas en las máquinas."
            );
        }
        return switch (stage) {
            case ISLA_PENSTEIN -> List.of(
                    "Si van saliendo los cuatro de cacería, Netanyahu en las aldeas israelitas vende el mapa para Isla Penstein.",
                    "Aguas con los Niños armados del patio y con Pi Didi adentro, entren juntos por la Orden de arresto antes de picar el buzón de Jefri."
            );
            case CASA_JOSE_TORRES -> List.of(
                    "Dicen por las mesas que ya toca caerle a la Casa de José Torres. Netanyahu vende ese mapa en las aldeas israelitas.",
                    "No se lancen sin armadura Jotwils completa todos o el pinche frío de la segunda fase de José Torres los va a dejar tiesos."
            );
            case CASA_BLANCA -> List.of(
                    "El que sigue está en La Casa Blanca, metan el Permiso para portar armas que soltó José Torres en el buzón Sur.",
                    "Trucha cuando Charlie baje a media vida porque entra Donald Trump a querer aventarlos a las celdas del sótano."
            );
            case PALACIO_NACIONAL -> List.of(
                    "Todo el bar anda comentando que la Moto de Roque apareció confiscada en El Palacio Nacional frente al Zócalo.",
                    "Despierten primero la Estatua de AMLO con la Cabecita de algodón por la INE, y guarden tótems pa Claudia en la Casilla Electoral."
            );
            case CISTERNA -> List.of(
                    "Dicen que entre el bosque con niebla anda La Cisterna. Pongan el Balón en la cancha pa sacar a La Niña Futbolista.",
                    "Bajen juntos la espiral con escudos arriba por los encapuchados que explotan y lleven respiración acuática pa Debani."
            );
            case ANTI_LON_TERRY -> List.of(
                    "Ya con los cinco sellos del Overworld nomás les falta Zona Anti en el End. Váyanse los cuatro con Alas Scarty, Astralita Crómica y el Arco Crómico Rompebarreras.",
                    "Cuando estén todos en el puente y pisen la explanada se cierra la cúpula contra Anti Lon Terry. A ver si regresan todos con corona cabrones."
            );
        };
    }
}
