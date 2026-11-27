package pruebano1.modid.world;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import pruebano1.modid.ModSounds;
import pruebano1.modid.entity.TonyFase2Entity;
import pruebano1.modid.entity.TonyFase3Entity;
import pruebano1.modid.network.PibbleDialoguePayload;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;

import java.util.List;

/**
 * Entrega instrucciones o pistas concretas del siguiente objetivo desde NPCs aliados
 * (Pibble o personal/clientes del casino Draftea Tony Diaz) y desbloquea los datos del
 * jefe y enemigos de esa dungeon en la Enciclopedia al encomendar la misión.
 */
public final class NpcMissionBriefingHelper {

    private NpcMissionBriefingHelper() {
    }

    public static void handleCasinoNpcTalk(Entity npc, ServerPlayerEntity player) {
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        DungeonProgressionState state = DungeonProgressionState.get(server);
        DungeonStage nextStage = state != null ? state.getNextActiveStage() : DungeonStage.ISLA_PENSTEIN;

        String speaker;
        String title = "";
        List<String> lines;

        if (npc instanceof TonyFase3Entity) {
            speaker = "Guardia Tony";
            lines = buildGuardLines(nextStage);
        } else {
            speaker = "Tony";
            lines = buildClientLines(nextStage);
        }

        if (nextStage != null) {
            DungeonProgressionState.assignCurrentOrStageMission(server, nextStage);
        }

        player.getServerWorld().playSound(
                null, npc.getX(), npc.getY(), npc.getZ(),
                ModSounds.PIBBLE_TALK, SoundCategory.NEUTRAL, 0.55F, 0.92F
        );
        ServerPlayNetworking.send(player, new PibbleDialoguePayload(speaker, title, lines, 78));
    }

    private static List<String> buildGuardLines(DungeonStage stage) {
        if (stage == null) {
            return List.of(
                    "Los cuatro frentes principales quedaron despejados. Aquí adentro nadie rompe el reglamento.",
                    "Puedes revisar todo lo que registraste en la Enciclopedia con la tecla G cuando gustes."
            );
        }
        return switch (stage) {
            case ISLA_PENSTEIN -> List.of(
                    "Primer encargo serio para Los MoMos: tienen que bajar a Jefri Penstein en Isla Penstein.",
                    "Está custodiado por Pi Didi adentro de la mansión y por sus escoltas menores afuera: Yostin Biber, Vitor Jugo, Fer Ovilla y Valentina Prieta.",
                    "Consigue el mapa con un Israelita y mete una Orden de arresto al buzón frente a su mansión."
            );
            case CASA_JOSE_TORRES -> List.of(
                    "Ya limpiaste la isla; el siguiente blanco es José Torres, también conocido como Jhoseph towers.",
                    "Búscalo en la Casa de José Torres y usa su acordeón sobre el Cassete de Podcast junto a la piscina."
            );
            case CASA_BLANCA -> List.of(
                    "Tu siguiente misión está en La Casa Blanca: el objetivo principal es Charlie Kirk.",
                    "Afuera patrullan agentes armados con pistola, rifle y bazooka, y cuando Charlie caiga a mitad de vida invocará a Donald Trump.",
                    "Necesitas un Permiso para portar armas en el buzón de la reja Sur antes de cruzar al Salón de Conferencias."
            );
            case PALACIO_NACIONAL -> List.of(
                    "El siguiente frente abierto está en El Palacio Nacional de la Plaza de la Constitución.",
                    "Coloca la Cabecita de algodón sobre la Estatua de AMLO en el Zócalo para conseguir la INE y luego úsala en la Casilla Electoral interior frente a Claudia Sheinbaum."
            );
            case CISTERNA -> List.of(
                    "La última parada antes del End por Anti-Lon Terry está en un bosque con niebla: La Cisterna.",
                    "Coloca en la cancha el balón que soltó Claudia para sacar a La Niña Futbolista, abre la compuerta azul, baja la espiral inundada entre Buscadoras y usa la Ubicación de Debani."
            );
            case ANTI_LON_TERRY -> List.of(
                    "Las cinco fortalezas previas ya cayeron, pero cada 10 días las ondas glitch de Anti-Lon Terry barren el mundo desde la dirección del Spawn.",
                    "Los bloques decorativos de esta última etapa ya aparecen registrados en tu Enciclopedia mientras preparamos el cierre contra Anti-Lon Terry."
            );
        };
    }

    private static List<String> buildClientLines(DungeonStage stage) {
        if (stage == null) {
            return List.of(
                    "Dicen por todas las mesas que ya tumbaste a todos los jefes activos. Mereces gastar unas Tony Coins en la Draftea."
            );
        }
        return switch (stage) {
            case ISLA_PENSTEIN -> List.of(
                    "Si quieres entrarle a lo bueno, ve por Jefri Penstein en Isla Penstein; un Israelita vende el mapa.",
                    "Ojo con Pi Didi adentro de la mansión y con Yostin Biber, Vitor Jugo, Fer Ovilla y Valentina Prieta rondando los patios."
            );
            case CASA_JOSE_TORRES -> List.of(
                    "Dicen que ahora toca ir tras José Torres en su mansión de tierra firme.",
                    "Lleva el Acordeon de José Torres al Cassete de Podcast en la piscina si quieres que salga a pelear en modo Jhoseph towers."
            );
            case CASA_BLANCA -> List.of(
                    "El siguiente objetivo es La Casa Blanca: allá adentro te espera Charlie Kirk.",
                    "Ve preparado contra los agentes del Servicio Secreto y contra Donald Trump, que entra con su corbata roja apenas Charlie pase a segunda fase."
            );
            case PALACIO_NACIONAL -> List.of(
                    "Ahora sigue El Palacio Nacional frente al Zócalo: pon la Cabecita de algodón en la estatua de AMLO para sacar la INE y entra al Patio Central por Claudia Sheinbaum. Llévate tótems de sobra."
            );
            case CISTERNA -> List.of(
                    "Dicen que en medio del bosque con niebla hay una cancha rodeada de Buscadoras. Abajo espera Debani.",
                    "Llévate el balón que suelta Claudia para ponerlo en la cancha, respiración acuática, escudo y tótems porque la gran buscadora explota al contacto."
            );
            case ANTI_LON_TERRY -> List.of(
                    "Con Debani derrotada solo quedan las anomalías de Anti-Lon Terry: cada múltiplo de 10 días pasa una franja glitch desde el Spawn.",
                    "Ya puedes revisar sus bloques decorativos en la última etapa de la Enciclopedia con la tecla G."
            );
        };
    }
}
