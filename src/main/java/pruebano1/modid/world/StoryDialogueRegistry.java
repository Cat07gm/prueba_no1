package pruebano1.modid.world;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pruebano1.modid.ModSounds;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.network.StoryDialogueAdminPayload;
import pruebano1.modid.network.StoryDialogueEditorSyncPayload;
import pruebano1.modid.network.StoryDialoguePayload;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Registro persistente y editable de todos los diálogos de historia, charlas de NPC y consejos ambientales. */
public final class StoryDialogueRegistry {

    public static final String CAT_STORY = "historia";
    public static final String CAT_NPCS = "npcs";
    public static final String CAT_TIPS = "consejos";

    private static final String FILE_NAME = "story_dialogues.json";
    private static final String CONFIG_FILE_NAME = "prueba_no1_story_dialogues.json";
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();

    public record StoredLine(String speaker, String text) {
    }

    private static final class EntryRecord {
        final String id;
        final String category;
        final String title;
        final List<StoredLine> defaultLines;
        List<StoredLine> lines;
        boolean customized;

        EntryRecord(String id, String category, String title, List<StoredLine> defaultLines) {
            this.id = id;
            this.category = category;
            this.title = title;
            this.defaultLines = List.copyOf(defaultLines);
            this.lines = List.copyOf(defaultLines);
            this.customized = false;
        }
    }

    private static final class JsonRoot {
        int version = 1;
        String description = "Catalogo editable de dialogos de historia, charlas de NPC y consejos. Se sincroniza automaticamente entre config y el workspace.";
        List<JsonEntry> entries = new ArrayList<>();
    }

    private static final class JsonEntry {
        String id;
        String category;
        String title;
        boolean customized;
        List<StoredLine> lines;
    }

    private static final Object LOCK = new Object();
    private static final Map<String, EntryRecord> CATALOG = new LinkedHashMap<>();
    private static boolean loaded = false;

    private StoryDialogueRegistry() {
    }

    public static void ensureLoaded() {
        synchronized (LOCK) {
            if (loaded) {
                return;
            }
            reloadFromDiskLocked(true);
            loaded = true;
        }
    }

    public static String reloadFromDisk() {
        synchronized (LOCK) {
            reloadFromDiskLocked(false);
            loaded = true;
            return "Diálogos recargados desde story_dialogues.json";
        }
    }

    public static String saveToDisk() {
        synchronized (LOCK) {
            if (!loaded) {
                buildDefaultCatalogLocked();
                loaded = true;
            }
            writeJsonToConfiguredLocationsLocked();
            Path dev = devResourcePath();
            return Files.exists(dev.getParent()) ? dev.toString() : configPath().toString();
        }
    }

    public static List<StoredLine> getLines(String entryId) {
        ensureLoaded();
        synchronized (LOCK) {
            EntryRecord rec = CATALOG.get(entryId);
            return rec == null ? List.of() : rec.lines;
        }
    }

    public static List<String> getLineTexts(String entryId) {
        List<StoredLine> stored = getLines(entryId);
        if (stored.isEmpty()) {
            return List.of();
        }
        List<String> out = new ArrayList<>(stored.size());
        for (StoredLine line : stored) {
            if (line.text() != null && !line.text().isEmpty()) {
                out.add(line.text());
            }
        }
        return out;
    }

    public static String resolveSpeakerKey(String speakerName) {
        if (speakerName == null || speakerName.isEmpty()) {
            return "";
        }
        String norm = speakerName.trim().toLowerCase(Locale.ROOT);
        return switch (norm) {
            case "pibble" -> "pibble";
            case "valii", "valii uwu", "valii_uwu" -> "valii_uwu";
            case "roque" -> "roque";
            case "guardia tony", "guardia_tony" -> "guardia_tony";
            case "bartender tony", "bartender_tony" -> "bartender_tony";
            case "churrumais" -> "churrumais";
            case "ziox" -> "ziox";
            case "charlie", "charlie kirk", "charlie_kirk_ally" -> "charlie_kirk_ally";
            case "amlo", "amlo_ally" -> "amlo_ally";
            case "anti lon terry", "anti_boss" -> "anti_boss";
            default -> "";
        };
    }

    public static void sendEditorSync(ServerPlayerEntity player, boolean openScreen, String statusMessage) {
        if (player == null) {
            return;
        }
        ensureLoaded();
        List<StoryDialogueEditorSyncPayload.EntryData> payloadEntries;
        synchronized (LOCK) {
            payloadEntries = new ArrayList<>(CATALOG.size());
            for (EntryRecord rec : CATALOG.values()) {
                List<StoryDialogueEditorSyncPayload.LineData> lineData = new ArrayList<>(rec.lines.size());
                for (StoredLine l : rec.lines) {
                    lineData.add(new StoryDialogueEditorSyncPayload.LineData(l.speaker(), l.text()));
                }
                payloadEntries.add(new StoryDialogueEditorSyncPayload.EntryData(
                        rec.id,
                        rec.category,
                        rec.title,
                        rec.customized,
                        lineData
                ));
            }
        }
        ServerPlayNetworking.send(player, new StoryDialogueEditorSyncPayload(
                openScreen,
                payloadEntries,
                statusMessage == null ? "" : statusMessage
        ));
    }

    public static void handleAdminPayload(ServerPlayerEntity player, StoryDialogueAdminPayload payload) {
        if (player == null || player.getServer() == null || payload == null) {
            return;
        }
        if (!player.isCreative() || !player.hasPermissionLevel(2)) {
            player.sendMessage(
                    Text.literal("Requiere modo Creativo y permisos de administrador (OP) para editar los diálogos.")
                            .formatted(Formatting.RED),
                    false
            );
            return;
        }

        ensureLoaded();
        switch (payload.action()) {
            case StoryDialogueAdminPayload.ACTION_REQUEST_OPEN -> sendEditorSync(player, true, "");
            case StoryDialogueAdminPayload.ACTION_SAVE_ENTRY -> {
                String status;
                synchronized (LOCK) {
                    EntryRecord rec = CATALOG.get(payload.entryId());
                    if (rec == null) {
                        status = "Entrada no encontrada: " + payload.entryId();
                    } else {
                        String fallbackSpeaker = rec.defaultLines.isEmpty() ? "Pibble" : rec.defaultLines.get(0).speaker();
                        List<StoredLine> sanitized = sanitizeLines(payload.lines(), fallbackSpeaker);
                        if (sanitized.isEmpty()) {
                            status = "Agrega al menos una línea con texto antes de guardar.";
                        } else {
                            rec.lines = List.copyOf(sanitized);
                            rec.customized = !rec.lines.equals(rec.defaultLines);
                            writeJsonToConfiguredLocationsLocked();
                            status = "Guardado en story_dialogues.json";
                        }
                    }
                }
                sendEditorSync(player, false, status);
            }
            case StoryDialogueAdminPayload.ACTION_RESET_ENTRY -> {
                String status;
                synchronized (LOCK) {
                    EntryRecord rec = CATALOG.get(payload.entryId());
                    if (rec == null) {
                        status = "Entrada no encontrada: " + payload.entryId();
                    } else {
                        rec.lines = List.copyOf(rec.defaultLines);
                        rec.customized = false;
                        writeJsonToConfiguredLocationsLocked();
                        status = "Restaurado al diálogo original";
                    }
                }
                sendEditorSync(player, false, status);
            }
            case StoryDialogueAdminPayload.ACTION_RELOAD_FROM_DISK -> {
                String status = reloadFromDisk();
                sendEditorSync(player, false, status);
            }
            case StoryDialogueAdminPayload.ACTION_PREVIEW_ENTRY -> previewEntryForPlayer(player, payload);
            default -> {
            }
        }
    }

    private static void previewEntryForPlayer(ServerPlayerEntity player, StoryDialogueAdminPayload payload) {
        EntryRecord rec;
        List<StoredLine> toShow;
        synchronized (LOCK) {
            rec = CATALOG.get(payload.entryId());
            if (rec == null) {
                return;
            }
            String fallbackSpeaker = rec.defaultLines.isEmpty() ? "Pibble" : rec.defaultLines.get(0).speaker();
            List<StoredLine> candidate = sanitizeLines(payload.lines(), fallbackSpeaker);
            toShow = candidate.isEmpty() ? rec.lines : candidate;
        }
        if (toShow.isEmpty()) {
            return;
        }
        boolean isTip = CAT_TIPS.equals(rec.category);
        List<StoryDialoguePayload.DialogueLine> packetLines = new ArrayList<>(toShow.size());
        for (StoredLine l : toShow) {
            packetLines.add(new StoryDialoguePayload.DialogueLine(
                    l.speaker(),
                    l.text(),
                    -1,
                    StoryDialoguePayload.computeReadTicks(l.text())
            ));
        }
        if (!isTip) {
            player.playSoundToPlayer(ModSounds.PIBBLE_TALK, SoundCategory.NEUTRAL, 0.75F, 1.0F);
        }
        ServerPlayNetworking.send(player, new StoryDialoguePayload(packetLines, false, true, isTip));
    }

    private static List<StoredLine> sanitizeLines(List<StoryDialogueEditorSyncPayload.LineData> raw, String fallbackSpeaker) {
        if (raw == null || raw.isEmpty()) {
            return List.of();
        }
        List<StoredLine> cleaned = new ArrayList<>(raw.size());
        for (StoryDialogueEditorSyncPayload.LineData item : raw) {
            if (item == null || item.text() == null) {
                continue;
            }
            String txt = item.text().trim();
            if (txt.isEmpty()) {
                continue;
            }
            String sp = (item.speaker() != null && !item.speaker().trim().isEmpty())
                    ? item.speaker().trim()
                    : fallbackSpeaker;
            cleaned.add(new StoredLine(sp, txt));
        }
        return cleaned;
    }

    private static Path devResourcePath() {
        Path parentSrc = Paths.get("..", "src", "main", "resources", "assets", Prueba_no1.MOD_ID, FILE_NAME);
        if (Files.exists(parentSrc.getParent())) {
            return parentSrc;
        }
        return Paths.get("src", "main", "resources", "assets", Prueba_no1.MOD_ID, FILE_NAME);
    }

    private static Path configPath() {
        return FabricLoader.getInstance().getConfigDir().resolve(CONFIG_FILE_NAME);
    }

    private static void reloadFromDiskLocked(boolean allowSyncBackToWorkspace) {
        buildDefaultCatalogLocked();

        Path cfg = configPath();
        Path dev = devResourcePath();
        Path source = null;
        try {
            boolean hasCfg = Files.exists(cfg);
            boolean hasDev = Files.exists(dev);
            if (hasCfg && hasDev) {
                long cfgTime = Files.getLastModifiedTime(cfg).toMillis();
                long devTime = Files.getLastModifiedTime(dev).toMillis();
                source = devTime >= cfgTime ? dev : cfg;
            } else if (hasDev) {
                source = dev;
            } else if (hasCfg) {
                source = cfg;
            }
        } catch (Exception e) {
            Prueba_no1.LOGGER.warn("No se pudo comparar fechas de {}, usando valores por defecto.", FILE_NAME, e);
        }

        JsonRoot loadedRoot = null;
        if (source != null) {
            loadedRoot = readJsonFromPath(source);
        } else {
            try (InputStream in = StoryDialogueRegistry.class.getResourceAsStream(
                    "/assets/" + Prueba_no1.MOD_ID + "/" + FILE_NAME)) {
                if (in != null) {
                    try (InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                        loadedRoot = GSON.fromJson(reader, JsonRoot.class);
                    }
                }
            } catch (Exception e) {
                Prueba_no1.LOGGER.warn("Error leyendo recurso embebido {}.", FILE_NAME, e);
            }
        }

        boolean skippedNonCustomized = false;
        if (loadedRoot != null && loadedRoot.entries != null) {
            for (JsonEntry je : loadedRoot.entries) {
                if (je == null || je.id == null) {
                    continue;
                }
                EntryRecord rec = CATALOG.get(je.id);
                if (rec == null || je.lines == null) {
                    continue;
                }
                if (!je.customized) {
                    skippedNonCustomized = true;
                    continue;
                }
                List<StoredLine> parsed = new ArrayList<>(je.lines.size());
                String fallbackSpeaker = rec.defaultLines.isEmpty() ? "Pibble" : rec.defaultLines.get(0).speaker();
                for (StoredLine l : je.lines) {
                    if (l == null || l.text() == null) {
                        continue;
                    }
                    String txt = l.text().trim();
                    if (txt.isEmpty()) {
                        continue;
                    }
                    String sp = (l.speaker() != null && !l.speaker().trim().isEmpty())
                            ? l.speaker().trim()
                            : fallbackSpeaker;
                    parsed.add(new StoredLine(sp, txt));
                }
                if (!parsed.isEmpty()) {
                    rec.lines = List.copyOf(parsed);
                    rec.customized = !rec.lines.equals(rec.defaultLines);
                }
            }
        }

        boolean needCatalogRefresh = loadedRoot == null
                || loadedRoot.entries == null
                || loadedRoot.entries.size() < CATALOG.size()
                || skippedNonCustomized;

        if (needCatalogRefresh) {
            JsonRoot refreshed = buildJsonSnapshotLocked();
            try {
                if (cfg.getParent() != null) {
                    Files.createDirectories(cfg.getParent());
                }
                writeJsonFile(cfg, refreshed);
            } catch (Exception e) {
                Prueba_no1.LOGGER.warn("No se pudo actualizar {} en config.", FILE_NAME, e);
            }
            if (allowSyncBackToWorkspace && Files.exists(dev.getParent())) {
                try {
                    writeJsonFile(dev, refreshed);
                } catch (Exception e) {
                    Prueba_no1.LOGGER.warn("No se pudo sincronizar {} al workspace.", FILE_NAME, e);
                }
            }
        } else if (allowSyncBackToWorkspace && Files.exists(dev.getParent())) {
            try {
                boolean needWorkspaceSync = !Files.exists(dev);
                if (!needWorkspaceSync && Files.exists(cfg)) {
                    needWorkspaceSync = Files.getLastModifiedTime(cfg).toMillis() > Files.getLastModifiedTime(dev).toMillis();
                }
                if (needWorkspaceSync) {
                    writeJsonFile(dev, buildJsonSnapshotLocked());
                }
            } catch (Exception e) {
                Prueba_no1.LOGGER.warn("No se pudo sincronizar {} al workspace.", FILE_NAME, e);
            }
        }
    }

    private static JsonRoot readJsonFromPath(Path path) {
        try {
            String raw = Files.readString(path, StandardCharsets.UTF_8);
            return GSON.fromJson(raw, JsonRoot.class);
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error leyendo " + path, e);
            return null;
        }
    }

    private static JsonRoot buildJsonSnapshotLocked() {
        JsonRoot root = new JsonRoot();
        root.entries = new ArrayList<>(CATALOG.size());
        for (EntryRecord rec : CATALOG.values()) {
            JsonEntry je = new JsonEntry();
            je.id = rec.id;
            je.category = rec.category;
            je.title = rec.title;
            je.customized = rec.customized;
            je.lines = new ArrayList<>(rec.lines);
            root.entries.add(je);
        }
        return root;
    }

    private static void writeJsonToConfiguredLocationsLocked() {
        JsonRoot root = buildJsonSnapshotLocked();
        String json = GSON.toJson(root) + "\n";
        Path cfg = configPath();
        try {
            if (cfg.getParent() != null) {
                Files.createDirectories(cfg.getParent());
            }
            Files.writeString(cfg, json, StandardCharsets.UTF_8);
        } catch (Exception e) {
            Prueba_no1.LOGGER.error("Error al guardar " + cfg, e);
        }
        Path dev = devResourcePath();
        if (Files.exists(dev.getParent())) {
            try {
                Files.writeString(dev, json, StandardCharsets.UTF_8);
            } catch (Exception e) {
                Prueba_no1.LOGGER.error("Error al guardar " + dev, e);
            }
        }
    }

    private static void writeJsonFile(Path target, JsonRoot root) throws Exception {
        if (target.getParent() != null) {
            Files.createDirectories(target.getParent());
        }
        Files.writeString(target, GSON.toJson(root) + "\n", StandardCharsets.UTF_8);
    }

    /** Exportador CLI independiente para generar el archivo canónico en el workspace. */
    public static void main(String[] args) throws Exception {
        Path outPath = (args != null && args.length > 0 && args[0] != null && !args[0].isEmpty())
                ? Paths.get(args[0])
                : Paths.get("src", "main", "resources", "assets", Prueba_no1.MOD_ID, FILE_NAME);
        synchronized (LOCK) {
            buildDefaultCatalogLocked();
            writeJsonFile(outPath, buildJsonSnapshotLocked());
            System.out.println("Exported " + CATALOG.size() + " entries to " + outPath.toAbsolutePath());
        }
    }

    private static void addEntry(String id, String category, String title, StoredLine... lines) {
        List<StoredLine> list = new ArrayList<>(lines.length);
        Collections.addAll(list, lines);
        CATALOG.put(id, new EntryRecord(id, category, title, list));
    }

    private static StoredLine l(String speaker, String text) {
        return new StoredLine(speaker, text);
    }

    private static void buildDefaultCatalogLocked() {
        CATALOG.clear();

        // HISTORIA PRINCIPAL (37 pasos + escena intro Zona Anti)
        addEntry("step:talk_pibble_intro", CAT_STORY, "Paso 1 · Inicio con Pibble en el Lobby",
                l("Pibble", "Qué onda chavales, ahora mismo nos encontramos en la Torre ADN. Soy Pibble, y seré su ayudante, por cierto, cuiden que Milo no ande spoileando mamads, la neta, wtf, pinchi vato."),
                l("Pibble", "Me alegro que Lon Terry haya regresado, desde que desapareciste se soltó este desmadre del Efecto Terry, la tierra pega tirones morados y andan apareciendo sujetos muy fuertes en busca de algo en común que todos quieren."),
                l("Valii Uwu", "Seeh, Salieron tipos alemanes llamados mazis, aldeas israelitas, mansiones blindadas y hasta el Casino Draftea que estña por aquí enfrente. (Milo no debe hablar mientras están los dialogos)."),
                l("Roque", "Y en medio de todo ese pedo unos cabrones aprovecharon para volarme mi moto we. nomas porque atropelle a un perro y lo dejé medio jodido."),
                l("Pibble", "Pa que no arranquen a ciegas, ahí les va una Lupa a cada uno. Con la tecla G abren la Enciclopedia pa sacar mejoras cuando escaneen cosas y con la J checan en qué va el grupo (los objetivos actuales)."),
                l("Pibble", "Platiquen aquí al lado con Valii Uwu (la hada) pa que les explique algunas cosas sobre la mecánica de reanimación.")
        );

        addEntry("step:talk_valii_intro", CAT_STORY, "Paso 2 · Explicación de Valii Uwu",
                l("Valii Uwu", "Qué onda weyes, soy Valii Uwu. Cuando salgan a explorar o a darse en la madre me pueden jalar con ustedes para irlos curando y tirando magia de apoyo."),
                l("Valii Uwu", "Pongan atención a esto: si tumban a alguien, no se muere al instante si hay otro compa vivo cerca, se queda tirado desangrándose."),
                l("Valii Uwu", "Nomás se le acercan agachados manteniendo clic derecho para levantarlo, y si se juntan dos o más a meterle mano al mismo tiempo lo paran mucho más rápido."),
                l("Pibble", "Y si nos suben de nivel con Tony Coins, tanto Valii como yo podemos ir a rescatarles todas sus cosas si llegan a valer verga lejos."),
                l("Valii Uwu", "Andale, y bueno, ahora platiquen con Roque antes de bajar a Draftea, que trae la primera pista real de qué andan buscando estos cabrones.")
        );

        addEntry("step:talk_roque_intro", CAT_STORY, "Paso 3 · Roque y la Moto Perdida",
                l("Roque", "Qué onda weyes, quieren saber por qué me volaron mi moto y no cualquier otra madre?"),
                l("Roque", "Pues despues de atropellar ese perro (alchile que bueno), unos sujetos me siguieron hasta la uni, me bajaron de la motao y revisaron si tenía un sello raro en dorado para poder llevarselo."),
                l("Roque", "Pero anoche escuché a unos patrulleros mazis diciendo que hay seis objetos especiales con ese mismo sello, y que el pendejo que los junte todos será proclamado como el Top #1 de Reynosa Tamaulipas."),
                l("Valii Uwu", "Con razón hay tanto pinche enfermo loco por las cosas con ese sello, a esos objetos los llaman objetos especiales y al parecer mi moto se convirtió en una."),
                l("Roque", "Vayan juntos al Casino Draftea Tony Diaz aquí enfrente o atrás y hablen con el Guardia Tony, él vio pa dónde jalaron los convois cerca de las aldeas. Y si ven Kits de Tuneo me los pasan we, porfa, pa mi italika."),
                l("Roque", "xd")
        );

        addEntry("step:talk_guardia_tony_quest", CAT_STORY, "Paso 4 · Guardia Tony y Churrumais",
                l("Guardia Tony", "Qué onda weyes, pásenle al Casino Draftea Tony Diaz. Aquí adentro es zona segura, les menciono que la moneda principal es la Tony Coin."),
                l("Guardia Tony", "Y por acá en la barra del Lounge Bar pueden comprar diferentes tipos de cosas con sus Tony Coins o apostarlo en las maquinas del casino."),
                l("Guardia Tony", "Y buneo, miren, les paso el chisme de los mazis con una condición: se me escapó mi perro Churrumais siguiendo el olor de unos tacos de asada aca bien sambrosos rumbo a una aldea israelita."),
                l("Guardia Tony", "Ahí les va una copia del mapa exacto a cada uno. Cáiganle juntos a esa aldea, hablen con Churrumais, y traiganmelo."),
                l("Guardia Tony", "pinchi perro prieto, lo mato.")
        );

        addEntry("step:find_churrumais", CAT_STORY, "Paso 5 · Encuentro con Churrumais",
                l("Churrumais", "Guau... qué onda weyes. Ya sé que me veo todo jodido aca bien hecho mierda desde que UN PENDEJO me arrolló con su pinchi moto toda pitera."),
                l("Churrumais", "y bueno, aquí en la aldea israelita vi pasar lanchas llenas de mazis rumbo al mar. Iban hablando de una tal Isla Penstein donde se van de fiesta, o algoasi nosé."),
                l("Churrumais", "Mi compilla el Netanyahu, ahí en su mesa de cartografía del pueblo elegido, dice que tiene la informacion necesaria para dar con lo que buscan, pero antes."),
                l("Churrumais", "Llévenme cargado porque como que camino medio chueco, eda, o despacito de vuelta con Tony al casino porque sé que me extraña.")
        );

        addEntry("step:return_churrumais_tony", CAT_STORY, "Paso 6 · De Vuelta con Guardia Tony",
                l("Guardia Tony", "Ah, sí me lo trajeron... nombre, muchas gracias, la neta hubiera preferido que lo dejaran allá tirado en la aldea pero ps ya ni modo, aquí está su feria y unos chocolates para cada uno."),
                l("Churrumais", "Guau... yo también te extrañé, culero. Mejor diles de una vez cómo armarse pa las bases mazis."),
                l("Guardia Tony", "Vamos por partes porque esto va pa largo: primero agarren la Lupa y escaneen 5 cosas distintas de por ahí pa la Enciclopedia en la G, lo que sea, árboles frutales, OXXOs, Taquerías, Escarlata o aldeanos."),
                l("Guardia Tony", "Ya que acaben esas 5 cosas, fórjense un Arco Corto Escarlata y 1 Brazalete de Escarlata (7 Lingotes de Escarlata y 1 Diamante) y vienen a enseñármelos.")
        );

        addEntry("step:stock_urban_supplies", CAT_STORY, "Paso 7 · Suministros y Radar de Estructuras",
                l("Guardia Tony", "Ahuevo weyes, con ese Arco Corto Escarlata que tensa en corto y ese Brazalete de Escarlata pa curarse en pleno vergazo ya no van tan en pelotas."),
                l("Bartender Tony", "Y no se les olvide pasar por los OXXOs y las Taquerías Urbanas cuando anden dando el rol, los cafés Andatti, las botanas y los ingredientes frescos pa cocinar tiran un parote."),
                l("Guardia Tony", "Ahí les va este Radar de Estructuras para el grupo: con Shift y clic derecho lo cambian entre buscar OXXOs y Taquerías o rastrear Bases Militares Mazis."),
                l("Guardia Tony", "Úsenlo para encontrar una Base Militar Mazi, rómpenles la madre adentro, saquen el Expediente Cifrado Mazi de sus cofres y tráiganmelo acá a Draftea.")
        );

        addEntry("step:recover_mazi_dossier", CAT_STORY, "Paso 8 · Lectura del Expediente Mazi",
                l("Guardia Tony", "A ver, pásenme ese Expediente Cifrado Mazi... chale we, esto está más jodido de lo que pensaba."),
                l("Guardia Tony", "Aquí dice que Jefri Penstein le compró armas a los mazis pa blindar Isla Penstein, que Pi Didi tiene guardada la Orden de arresto adentro de la mansión y que ahí esconden Milofans."),
                l("Guardia Tony", "Y lo peor es que traen registrado a un vato encerrado allá con el mismo apellido de Lon Terry."),
                l("Guardia Tony", "Váyanse los cuatro bien forrados de Escarlata, usen el Arco Corto Escarlata pa bajar de lejos a los Niños armados del patio, cómprenle el mapa a Netanyahu y tumben a ese pinche enfermo.")
        );

        addEntry("step:rescue_ziox_isla", CAT_STORY, "Paso 9 · Rescate de Ziox en Isla Penstein",
                l("Ziox", "Chavales... paro ahí, no me disparen. Soy Ziox, el hermano mayor de Lon Terry. Ese enfermo de Jefri Penstein me tenía amarrado aquí en la isla desde que empezó todo este desmadre."),
                l("Ziox", "Se la rifaron tumbando a Pi Didi y a Jefri. Ese Milofans que acaban de agarrar trae el primer sello real del TOP 1 de Reynosa Tamaulipas."),
                l("Ziox", "Escúchenme bien porque nadie más sabe qué pedo: Lon Terry quiso cerrar una grieta en el End, y de ese madrazo nació su versión corrupta, Anti Lon Terry."),
                l("Ziox", "Ese cabrón ya tiene el sexto objeto, el Token Pirata, y nomás está dejando que los pendejos del mundo guarden los otros cinco sellos pa robárselos todos de jalón. Si los agarra antes que nosotros nos va a cargar el payaso."),
                l("Ziox", "Guárdense también las Toallas Kotex que soltó Jefri que luego van a ocuparlas. Yo me adelanto a la azotea de la Torre ADN en el Lobby pa conocer a toda su banda y trazar el siguiente movimiento.")
        );

        addEntry("step:talk_ziox_lobby_arrival", CAT_STORY, "Paso 10 · Llegada de Ziox al Lobby",
                l("Ziox", "Órale, qué chida vista tienen acá arriba en la Torre ADN. Alchile gracias por sacarme de esa isla toda rancia de Jefri Penstein."),
                l("Pibble", "Qué onda Ziox, qué pinche gusto tener al carnal de Lon Terry aquí entero. Milo casi nos spoilea que seguías vivo pero lo mantuvimos callado."),
                l("Roque", "A huevo, entre más banda mejor we. Oye carnal, neta no viste por allá si el enfermo de Jefri tenía guardada mi Italika con el sello dorado?"),
                l("Ziox", "Negativo Roque, en esa isla nomás había puro Milofans y Toallas Kotex tiradas por todos lados. Pero ya siento el segundo sello vibrando, aunque viene tapado por una tormenta de interferencia del Efecto Terry."),
                l("Valii Uwu", "Con razón el siguiente mapa de Netanyahu salía todo bloqueado y con estática: sin limpiar esa interferencia ni él sabe en cuál estructura cayó el sello ni qué nos espera allá."),
                l("Ziox", "Exacto. Pa romper esa interferencia y leer el clima de allá ocupamos la Baliza de Terry: craftéenla, armen una base 3x3 de Bloques de Escarlata a cielo abierto a más de 80 bloques del Lobby y Draftea, y préndanla pa destrabarle la señal a Netanyahu.")
        );

        addEntry("step:talk_tony_kotex_intel", CAT_STORY, "Paso 11 · Guardia Tony y el Rastro de Hielo",
                l("Guardia Tony", "Quiúbole banda, ya me llegó el chisme desde la Torre de que prendieron la Baliza de Terry: limpiaron la interferencia y la señal pegó directo en una tal Mansión de Hielo."),
                l("Churrumais", "Guau... con esa frecuencia despejada mi compilla Netanyahu ya pudo descifrar su carta vieja de la Etapa II en la aldea israelita. Por cierto Roque, sí te escuché ladrando que me atropellaste por accidente, culero."),
                l("Guardia Tony", "A ver, sí traen al menos una Toalla Kotex de las que tiró Jefri? Con madre, porque ahora que la señal está limpia Netanyahu intercambia exactamente 8 Toallas Kotex por el mapa exacto de la Casa de José Torres."),
                l("Bartender Tony", "Esas rutas heladas que detectó la Baliza pegan feo al hambre y la vista, chavales. Agárrense estos Cafés Andatti y 8 Tony Coins cada uno cortesía del Lounge Bar."),
                l("Guardia Tony", "Ya quedó destrabado ese mapa con Netanyahu, pero aguanten antes de lanzarse a lo pendejo: la lectura térmica de la Baliza marcó un frío que congela hasta el metal."),
                l("Guardia Tony", "Súbanse otra vez al Lobby con Valii Uwu pa que les explique cómo armarse protección térmica antes de irle a tocar la puerta a José Torres.")
        );

        addEntry("step:talk_valii_nether_heat", CAT_STORY, "Paso 12 · Contramedida Térmica con Valii",
                l("Valii Uwu", "Qué bueno que subieron primero weyes. Sentí la onda helada desde que activaron esa Baliza y eso no es frío normal, es puro Efecto Terry congelado."),
                l("Pibble", "Si se meten a la Casa de José Torres con puro Escarlata básico van a parecer paletas de OXXO en dos segundos, chavales."),
                l("Valii Uwu", "Ocupan equipo térmico Jotwils: métanse al Nether por Polvo o Varas de Blaze pa forjar un Diamante Térmico o un Brazalete de Calor."),
                l("Valii Uwu", "Con la Plantilla Jotwils pueden subir su Escarlata a Armadura Escarlata Jotwils en la Mesa de Herrería, o ya dentro del Estudio de José Torres usar su Micrófono pa sacar el Arco Acústico."),
                l("Ziox", "Vayan a forjar al menos un Diamante Térmico, Brazalete de Calor o alguna pieza Jotwils, y regrésense aquí a enseñárselo a Valii pa estar seguros de que no se nos congelan.")
        );

        addEntry("step:check_jotwils_thermal_gear", CAT_STORY, "Paso 13 · Revisión Térmica del Equipo",
                l("Valii Uwu", "A ver esa temperatura... uff, ahora sí ya se siente calorcito del bueno con ese equipo térmico Jotwils."),
                l("Roque", "No mames lo que costó andar esquivando Blazes pa sacar el polvo caliente ese, casi pierdo mis botas allá en la lava."),
                l("Pibble", "Ya deja de llorar Roque, mira que con eso por lo menos no nos vamos a quedar tiesos en la Mansión de Hielo. Ahí les van unos Mangos Dorados pa que recuperen energía."),
                l("Valii Uwu", "La neta con el frío ya cubierto falta un detalle bien importante pa aguantar peleas largas contra José Torres y su séquito."),
                l("Valii Uwu", "Volteen aquí al lado con Ziox, que sacó planos de un martillo pesado pa andar reparando armaduras en pleno desmadre.")
        );

        addEntry("step:forge_squad_mionlir", CAT_STORY, "Paso 14 · Mionlir y Ruta a José Torres",
                l("Ziox", "Justo ese martillo era el que ocupábamos. Esa madre les va a tirar un parote toda la serie cuando las peleas se alarguen un chingo."),
                l("Roque", "Aguanta we, neta sí le grabaron Mionlir en el mango? Jajaja ya sé que no se escribe así, pero es nuestro desmadre y le ponemos como nos dé la gana."),
                l("Valii Uwu", "Lo chido es cómo jala: cada que le picas a un compa con ese martillo te quita poquita experiencia y le va reparando poco a poco las cuatro piezas de armadura en pleno desmadre."),
                l("Ziox", "Y ahí les va otro tip del estudio de José Torres: si hacen clic derecho en su Micrófono de Podcast trayendo su Arco Corto Escarlata, 4 Bolas de Hielo y 2 FireBalls, se arman el Arco Acústico del Podcast."),
                l("Ziox", "Llévense su armadura Jotwils, cómprenle el mapa de la Casa de José Torres a Netanyahu usando las 8 Toallas Kotex y usen su Acordeón en el Cassete de Podcast pa ganarse ese GTA6 en físico.")
        );

        addEntry("step:talk_ziox_post_jose", CAT_STORY, "Paso 15 · Ziox Post José Torres",
                l("Ziox", "Ahuevo chavales, sí le partieron su madre a José Torres con todo y su tormenta de hielo, ya traen el GTA6 en físico y aparte le bajaron el Permiso para portar armas."),
                l("Roque", "Ya van dos de seis en la bolsa... alchile todavía no sale ni un puto rastro de dónde escondieron mi moto?"),
                l("Ziox", "Ya casi Roque, con dos sellos vibrando juntos la señal apunta directo pa Washington: La Casa Blanca, donde Charlie Kirk y Donald Trump traen guardado Pormhub."),
                l("Pibble", "El pedo es que los mazis cerraron todo el perímetro diplomático y sin papel oficial los van a recibir a puros bazookazos antes de que toquen la reja."),
                l("Valii Uwu", "Antes de lanzarse a lo loco contra las bases mazis, bajen al Casino Draftea con Guardia Tony pa ver dónde andan patrullando esos convoyes y cómo bufear comida pa aguantar fuego pesado.")
        );

        addEntry("step:talk_tony_white_house_tips", CAT_STORY, "Paso 16 · Soplo de Guardia Tony sobre los Mazis",
                l("Guardia Tony", "Bien hecho tumbando a ese mamón de José Torres, ya escuché en la radio de Draftea que agarraron el GTA6 en físico."),
                l("Bartender Tony", "Pal que sigue van a ocupar más aguante weyes: agarren cualquier comida y júntenla con Marihuana en la mesa de crafteo pa infusionarla con bufos chidos en combate."),
                l("Guardia Tony", "Ahí les rolo 4 de Marihuana a cada uno pa que empiecen a cocinar sus raciones, y no suelten los Botiquines del Fri Fayer cuando entren al fuego cruzado."),
                l("Churrumais", "Guau... también vi a los capitanes mazis de las raids cargando un folder dorado bien mamón cuando patrullan con Hipler."),
                l("Guardia Tony", "Exacto: asalten Bases Militares Mazis con su Radar de Estructuras o bájenle una raid a Hipler hasta conseguir la Credencial Diplomática, y llévensela directo a Ziox en el Lobby.")
        );

        addEntry("step:intercept_mazi_commander", CAT_STORY, "Paso 17 · Credencial Diplomática",
                l("Ziox", "Con madre, con los sellos de esta Credencial Diplomática ya destrabaron la ruta oficial con Netanyahu pa ubicar La Casa Blanca."),
                l("Pibble", "Nomás que espérense un segundo antes de salir corriendo al buzón: lo que viene en Washington pega muchísimo más duro que los muñecos de nieve de José Torres."),
                l("Valii Uwu", "Donald Trump avienta explosivos a lo pendejo y las torretas del jardín atraviesan el Escarlata Jotwils como si fuera cartón mojado."),
                l("Ziox", "Antes de que metan ese Permiso para portar armas en el buzón Sur, refinen su Escarlata en Lingotes y armadura de Escarlata Refinado, y vuelvan a enseñármelo aquí arriba.")
        );

        addEntry("step:forge_refined_scarlet_gear", CAT_STORY, "Paso 18 · Blindaje de Escarlata Refinado",
                l("Ziox", "Eso mero chavales, el Escarlata Refinado ya aguanta las ráfagas de las bazookas sin deshacerse al primer misilazo."),
                l("Valii Uwu", "Acuérdense de usar el Mionlir entre oleadas allá adentro pa no gastar piezas en vano, y dupliquen las plantillas de herrería pa que vayan los cuatro bien parejos."),
                l("Ziox", "Tip extra pa los tiradores: si quieren sacar el Arco Táctico Presidencial antes de entrar, claven 3 tiros cargados al centro de una Diana desde 22+ bloques trayendo 4 Escarlata Refinada, Catalejo, Ballesta y Credencial Diplomática."),
                l("Pibble", "Tómense estos 2 Botiquines del Fri Fayer cada uno por si un francotirador mazi les pega de esquina en esquina."),
                l("Ziox", "Ya nomás falta revisar sus raciones antes de la misión. Dense la vuelta aquí al lado con Roque pa que cheque qué tragazón traen preparada.")
        );

        addEntry("step:prepare_combat_rations_roque", CAT_STORY, "Paso 19 · Provisiones Tácticas con Roque",
                l("Roque", "Órale cabrones, ahora sí traen comida infusionada de la buena y Botiquines del Fri Fayer en la mochila. Hasta me dio hambre de ver esos tacos preparados."),
                l("Valii Uwu", "Jajaja nomás no dejes que Churrumais se meta al patio mientras comes, o te va a volver a morder la llanta de la Italika cuando vuelva."),
                l("Pibble", "Anota el plan exacto de La Casa Blanca weyes: cómprele el mapa a Netanyahu, lleven el Permiso para portar armas que soltó José Torres y úsenlo en el buzón Sur."),
                l("Ziox", "Aguanten las oleadas del jardín, entren al Salón Principal contra Charlie Kirk y pónganse buzos cuando baje a media vida porque se mete Donald Trump a encerrarlos en el sótano."),
                l("Roque", "Túmbense a ese par de gringos, tráiganse el Pormhub con el tercer sello y encuéntrenme algo sobre mi moto en sus archivos.")
        );

        addEntry("step:recruit_charlie_kirk", CAT_STORY, "Paso 20 · Alianza con Charlie Kirk",
                l("Charlie Kirk", "Tranquilos weyes, ya bájense el arma. Aguántala un segundo, ya estuvo bueno de cotorreo, ni trayendo a Donald Trump de paro les pudimos bajar el ritmo."),
                l("Charlie Kirk", "Vi que ustedes traen paro firme con los israelitas de las aldeas y que también se andan dando en la madre contra los mazis. La neta tenemos los mismos aliados y los mismos enemigos, así que mejor me paso de su lado."),
                l("Charlie Kirk", "Ahí les queda el Pormhub con el tercer sello del TOP 1, y agárrense esta Cabecita de algodón que llegó por valija diplomática desde México."),
                l("Charlie Kirk", "Bájense ahorita a las celdas del sótano: allá abajo están El Chapito, Pi Didi y Nicolás Maduro moviendo dólares y el Arco Táctico Presidencial. Al rato los topo con Ziox en el Lobby.")
        );

        addEntry("step:talk_lobby_post_casa_blanca", CAT_STORY, "Paso 21 · Reunión Post Casa Blanca",
                l("Ziox", "A ver weyes, les presento formalmente al nuevo aliado del cuartel... escuchen lo que sacó Charlie de los cables antes de salirse de Washington."),
                l("Charlie Kirk", "En los archivos federales registraron que Claudia Sheinbaum blindó todo El Palacio Nacional porque mandó confiscar una moto modificada que soltaba chispas doradas con el sello de Reynosa Tamaulipas."),
                l("Roque", "Qué dijiste we?! Esa es mi pinche moto! Con razón nadie la hallaba en las bases mazis, la tienen guardada en el Zócalo esos perros."),
                l("Pibble", "Cálmate tantito Roque, que los granaderos y la guardia del Palacio pegan bien culero si van sin armadura de Etapa IV."),
                l("Valii Uwu", "Charlie conoce a los prisioneros de las celdas bajo La Casa Blanca: primero bajen allá abajo a cambiar dólares con Nicolás Maduro por Salariado Mínimo o el Arco Táctico Presidencial, y se reportan con Charlie.")
        );

        addEntry("step:smuggle_maduro_contraband", CAT_STORY, "Paso 22 · Contrabando en las Celdas",
                l("Charlie Kirk", "Con madres weyes, sí salieron vivos del trato con Nicolás Maduro allá en las celdas del sótano y ya traen divisas de contrabando."),
                l("Roque", "Pinche Maduro todavía se puso sus moños cobrando dólares en lugar de Tony Coins, qué mamón el vato."),
                l("Pibble", "Pues aprovechando que no gastaron sus Tony Coins en él, ahí les van 2 Hamburguesas Doradas pa cada uno por la movida."),
                l("Ziox", "Ahora el siguiente paso pa forjar blindaje del Zócalo es bajar a las minas profundas en busca de Jade Volcánico."),
                l("Charlie Kirk", "Combinen ese Jade Volcánico con el Salariado Mínimo o mejoren su Arco Presidencial a Salario Imperial en la Mesa de Herrería, y muéstrenselo a Roque aquí en la azotea.")
        );

        addEntry("step:forge_imperial_arsenal", CAT_STORY, "Paso 23 · Salario Imperial y Asalto al Zócalo",
                l("Roque", "A la madre, miren nomás ese brillo verde imperial. Así de mamados sí les creo que me van a traer mi pinche Italika enterita."),
                l("Charlie Kirk", "Y trucha con el trato que armaron: si mejoran el Arco Táctico Presidencial con Salario Imperial en la herrería, dispara Tarjetas del Bienestar con 35% más daño."),
                l("Ziox", "Antes de comprar el mapa con Netanyahu y lanzarse directo al Zócalo, bájense un momento al Casino Draftea con Guardia Tony pa que les explique lo de la INE y la Casilla Electoral.")
        );

        addEntry("step:talk_tony_palacio_briefing", CAT_STORY, "Paso 24 · Briefing de Draftea para el Zócalo",
                l("Guardia Tony", "Quiúbole banda, ya me avisó Roque por radio que andan forrados en Salario Imperial pa ir a sacar su moto del Zócalo."),
                l("Bartender Tony", "Pongan atención porque El Palacio Nacional tiene truco político: primero cómprenle el mapa a Netanyahu en cualquier aldea israelita."),
                l("Guardia Tony", "Al llegar al Zócalo usen la Cabecita de algodón en la Estatua de AMLO pa que salga y les dé la INE tras tumbarlo. Con esa INE activan la Casilla Electoral donde se atrincheró Claudia Sheinbaum."),
                l("Churrumais", "Guau... aguas con la frase de 'No voy a responder a eso' y los granaderos que avienta Claudia, pegan duro si se quedan amontonados en la puerta."),
                l("Guardia Tony", "Ahí les van 3 Tacos de Carne Asada a cada uno pa aguantar el desmadre — y no le den ni un taco a Churrumais —. Vayan juntos y tráiganle su moto a Roque.")
        );

        addEntry("step:recruit_amlo_post_claudia", CAT_STORY, "Paso 25 · Alianza con AMLO",
                l("AMLO", "Qué onda mis MoMos, nombre, ni crean que me morí allá en el Zócalo, nomás me hice pato un rato porque ya vi cómo se puso el desmadre con Claudia."),
                l("AMLO", "Ya vi que le pusieron su estate quieto en el Salón Magno y que ya traen tanto la Moto de Roque como el Balón que tenían guardado bajo llave."),
                l("AMLO", "Pero oigan muchachos... alcancé a escuchar que el quinto sello está tirado allá en el fondo de La Cisterna con Debani, y allá abajo está bien culero y oscuro."),
                l("AMLO", "Como buen presidente no me puedo hacer wey sabiendo que van para allá, así que me apunto con ustedes a la azotea del Lobby para conocer al compa de la moto y aventarles apoyos del Bienestar.")
        );

        addEntry("step:talk_roque_moto_reunion", CAT_STORY, "Paso 26 · Roque Recupera su Moto",
                l("Roque", "No mames we, sí es mi moto! Mírala nomás, hasta brilla el sello de TOP 1 de Reynosa Tamaulipas en el tanque. Ahuevo cabrones, alchile los amo pendejos, sí se la rifaron."),
                l("Pibble", "Hasta el escape suena limpio cabrón, nomás no te vayas a emocionar y vuelvas a atropellar a Churrumais aquí enfrente."),
                l("AMLO", "Muchachos, ya llegué acá arriba con ustedes tal como prometí. Ese tanque trae uno de los cinco sellos mayores, así que por nada del mundo se separen de él."),
                l("Roque", "Va, se las presto pa juntar los cinco sellos, pero me la cuidan más que a su vida cabrones. Pásenle aquí con Ziox pa que les trace la ruta de esa tal Cisterna.")
        );

        addEntry("step:talk_ziox_cisterna_trail", CAT_STORY, "Paso 27 · Pistas del Abismo y Anorita",
                l("Ziox", "Ya con cuatro de seis sellos en la bolsa, la quinta señal viene desde lo más hondo bajo tierra: La Cisterna, donde Debani esconde el Sixseven."),
                l("AMLO", "La entrada no está a la vista muchachos: en la superficie hay una cancha de fútbol cubierta de niebla donde deben colocar el Balón que soltó Claudia."),
                l("Charlie Kirk", "Si colocan el Balón allí sale La Niña Futbolista, y al ganarle se abre la Tapa Azul de 3x3 y les suelta la Ubicación de Debani pa bajar hasta el fondo inundado."),
                l("Valii Uwu", "Abajo hay pura presión marina y bichos como Betito que pegan durísimo: el Salario Imperial ya se queda corto en la profundidad."),
                l("Ziox", "Piquen abajo en capas profundas entre Y=-50 y Y=20 hasta hallar Anorita Cruda, fúndanla en Lingotes de Anorita y enséñenle una muestra a Valii Uwu pa probar su resistencia.")
        );

        addEntry("step:forge_anorita_alloy_valii", CAT_STORY, "Paso 28 · Resonancia de la Anorita",
                l("Valii Uwu", "A ver esa piedra morada... ándale weyes, la Anorita vibra justo en contra del Efecto Terry y aguanta la presión del agua negra de La Cisterna."),
                l("AMLO", "Pero nomás con metal crudo no suben esa espiral resbalosa muchachos, menos cuando los bichos empiecen a aventar vómito desde arriba."),
                l("Valii Uwu", "Exacto: antes de forjar toda su armadura abisal, bajen al Casino Draftea con Guardia Tony llevando movilidad (Gancho, Tridente o 4 Perlas) y Botiquines o Molotovs."),
                l("Roque", "Si tienen suerte en las maquinitas Draftea les puede caer un Gancho de Impulso muy raro, o si no armen un Tridente de Anorita o junten mínimo 4 Perlas de Ender pa no quedarse atorados abajo.")
        );

        addEntry("step:stock_cisterna_utilities_tony", CAT_STORY, "Paso 29 · Equipo Táctico en Draftea",
                l("Guardia Tony", "Bien armados cabrones, ese equipo de movilidad les va a salvar la vida cuando caigan por la espiral de La Cisterna y quieran brincar plataformas bajo el agua."),
                l("Bartender Tony", "Aquí tienen 4 Cócteles Molotov pa cada uno por parte de la casa, sirven con madre pa limpiar enjambres rápidos en pasillos cerrados."),
                l("Churrumais", "Guau... aguas abajo porque también patrullan Niñas Futbolistas en la niebla de la cancha antes de abrir la escotilla."),
                l("Guardia Tony", "Súbanse a la Torre ADN con Charlie Kirk ahora que ya tienen las herramientas: toca convertir esa Anorita en armadura y armas serias antes de ir con AMLO.")
        );

        addEntry("step:check_cisterna_armor_charlie", CAT_STORY, "Paso 30 · Revisión Abisal con Charlie Kirk",
                l("Charlie Kirk", "A ver esa forja weyes... con armadura, tridente o armas de Anorita ya tienen el aguante mínimo pa no ahogarse a golpes frente a Debani."),
                l("Valii Uwu", "Allá abajo Betito y Debani sueltan el Arco Abisal de Anorita, pero si quieren ir preparados antes de bajar, sumerjan un Canalizador sobre 1 Bloque de Anorita, 4 de Prismarina y 4 de Amatista y témprenlo con su Arco de Salario Imperial, 3 Lingotes de Anorita, 4 Fragmentos de Eco, 8 Esferas Abisales y 10 niveles de XP."),
                l("Ziox", "Guárdense ese Arco Abisal de Anorita como oro molido porque lo vamos a necesitar después cuando abran las grietas finales."),
                l("Charlie Kirk", "Denle la última vuelta al lado con AMLO pa que les dé su bendición del Bienestar y repasen el ritual completo de La Cisterna.")
        );

        addEntry("step:prepare_abyssal_expedition", CAT_STORY, "Paso 31 · Preparación Final para La Cisterna",
                l("AMLO", "Eso mero muchachos... con su Anorita bien forjada, Gancho de Impulso y suministros ya aguantan el chingadazo allá abajo del agua."),
                l("Pibble", "Ahí les da el presidente su Chocolate del Bienestar Dorado pa cada uno, no lo desperdicien antes de entrar con Debani."),
                l("Ziox", "Repaso rápido en La Cisterna: arriba en la cancha con niebla pongan el Balón de Fútbol que soltó Claudia para tumbar a La Niña Futbolista, abrir la compuerta y recoger la Ubicación de Debani."),
                l("AMLO", "Cómprenle el mapa de La Cisterna a Netanyahu, repárense las armaduras con el Mionlir antes de usar el Pergamino en el fondo y tráiganse ese Sixseven.")
        );

        addEntry("step:talk_pibble_post_debani", CAT_STORY, "Paso 32 · Brechas Glitch",
                l("Pibble", "Qué bueno que sí salieron vivos de La Cisterna weyes. Apenas agarraron ese Sixseven se soltó un zumbido bien cabrón en toda la Torre ADN."),
                l("Ziox", "Es Anti Lon Terry. Ya con cinco de los seis sellos juntos en este mundo nos está ubicando desde el End y anda rompiendo la realidad con Brechas Glitch."),
                l("Charlie Kirk", "No nomás son tirones morados: si siguen abiertas va a empezar a vomitar anomalías por todo el Overworld."),
                l("Pibble", "Ahí les van 4 Bloques de Brecha Glitch y Botiquines del Fri Fayer. Váyanse a más de 56 bloques del Lobby y Draftea, colóquenlos, bajen las oleadas y regresen directo con Ziox pa analizar qué sueltan.")
        );

        addEntry("step:talk_ziox_astral_forge", CAT_STORY, "Paso 33 · Tormenta Crómica y Fulgurita",
                l("Ziox", "Ya sellaron las 4 Brechas Glitch... miren cómo ese madrazo energético hizo brotar Astralita en Bruto en las islas del End."),
                l("Valii Uwu", "El problema es que para forjar Lingotes de Astralita Crómica también ocupan Fulgurita Eléctrica, y la estática del End está bloqueando los rayos naturales."),
                l("Pibble", "Monten un Pararrayos rodeado de Arena o Arena Roja a cielo abierto (+48m del Lobby/Draftea) y háganle clic derecho con una Perla de Ender 3 veces pa canalizar descargas eléctricas y picar su Fulgurita."),
                l("Ziox", "Ojo que cada descarga atrae anomalías eléctricas: saquen su Fulgurita en las 3 descargas, minen Astralita en el End y pasen con Roque a revisar el equipo aéreo antes de forjar el arco final.")
        );

        addEntry("step:check_scarty_and_cromica_roque", CAT_STORY, "Paso 34 · Revisión Final en el Taller de Roque",
                l("Roque", "A la madre, sí dominaron esas 3 descargas de Fulgurita y ya traen Astralita Crómica y Alas Scarty en el inventario, cabrones."),
                l("AMLO", "Con esa armadura de Astralita Crómica y las Alas Scarty ya no se caen al vacío tan fácil como se caen mis adversarios en las encuestas."),
                l("Roque", "Jajaja nomás imagínense cruzar el puente del End sobre puro vacío... ahí les regalo 2 Coca-Cola de 3 Litros a cada uno pa que no les baje el azúcar."),
                l("Valii Uwu", "Ahora salgan con su Arco Abisal de Anorita, 2 Lingotes de Astralita Crómica y 1 Fulgurita Eléctrica, hagan clic derecho con el arco sobre un Pararrayos a cielo abierto pa forjar con un rayo el Arco Crómico Rompebarreras, y se lo enseñan a Ziox.")
        );

        addEntry("step:talk_ziox_pre_zona_anti", CAT_STORY, "Paso 35 · Rumbo a Zona Anti",
                l("Ziox", "A la madre, sí se la rifaron Los MoMos: sellaron las 4 grietas, dominaron la Tormenta Crómica y ya traen en la mano el Arco Crómico Rompebarreras con los cinco sellos."),
                l("Pibble", "Ese arco les va a salvar el culo weyes: en la tercera fase Anti Lon Terry levanta un Campo de Fuerza donde nomás entran proyectiles y flechas rompebarreras."),
                l("Valii Uwu", "La arena allá en el End está rodeada de puro vacío y tiene dos descansos de 8 minutos entre oleadas: lleven Alas Scarty, Ganchos de Impulso y el Mionlir con bastante XP para reparar armaduras."),
                l("AMLO", "La grieta principal de Anti Lon Terry ya está abierta en el End, así que váyanse bien forrados de Astralita Crómica y Lontotems antes de cruzar."),
                l("Roque", "Más les vale regresar todos con esa corona del TOP 1 de Reynosa Tamaulipas puesta y mi pinche moto sin un rasguño, cabrones."),
                l("Ziox", "Cómprenle el último mapa a Netanyahu y crucen juntos el puente de Zona Anti cuando estén listos. Yo los topo allá en la explanada... ya estuvo bueno de este pinche Efecto Terry.")
        );

        addEntry("scene:zona_anti_intro", CAT_STORY, "Escena · Confrontación Inicial en Zona Anti",
                l("Ziox", "Ahí está el cabrón... háganse tantito atrás MoMos, mira nomás cómo tiene todo el núcleo del End glitcheado."),
                l("Anti Lon Terry", "Hasta que caen, Los MoMos. Qué buen paro me hicieron paseando cinco piezas del TOP 1 de Reynosa Tamaulipas por todo el mapa, porque aquí yo ya traigo el Token Pirata."),
                l("Anti Lon Terry", "Con las seis juntas me los voy a chingar a todos y yo quedo como el único TOP 1 de Reynosa Tamaulipas."),
                l("Anti Lon Terry", "Suéltense de sus baratijas, pendejos... esas reliquias nunca fueron suyas, ¡ahora vienen directo al vacío!"),
                l("Ziox", "Pérame tantito cabrón, ya encerraste a mi hermano en el vacío una vez, no te vas a pasar de lanza así nomás con ellos."),
                l("Ziox", "¡No se queden parados, MoMos! ¡Yo le rompo el escudo primero— prepárense para partirle la madre entre todos!"),
                l("Anti Lon Terry", "Tú siempre de metiche, carnal. Qué sarra ver que ni muriendo entiendes quién manda aquí."),
                l("Ziox", "Agh... perdón cabrones... este pinche corte sí me caló hasta el hueso... no alcancé a bajarle el núcleo."),
                l("Ziox", "Díganle a Pibble... a Valii y a Roque... que cumplieron. Recuperen las piezas, salven a mi hermano... y quédense con Reynosa..."),
                l("Anti Lon Terry", "Qué pinche escena tan patética... Ahora sí se quedan encerrados conmigo aquí en Zona Anti. ¡Que empiece su funeral!")
        );

        addEntry("step:talk_pibble_epilogue", CAT_STORY, "Paso 36 · Epílogo con Todo el Equipo",
                l("Pibble", "A la madre... sí volvieron los cuatro con el cielo limpio y las coronas del TOP 1 de Reynosa Tamaulipas puestas. Alchile pensé que ese culero sí se los iba a llevar allá en el End."),
                l("Valii Uwu", "Sentimos desde acá cuando se rompió el campo de fuerza del End... Ziox ya no alcanzó a volver con nosotros, verdad?"),
                l("Charlie Kirk", "Se le puso al pedo de frente a Anti Lon Terry para que ustedes pudieran darle en la madre. Alchile se la rifó hasta el final, no como cuando lo tenían amarrado en la isla."),
                l("AMLO", "Mis respetos para ese muchacho... gracias a Ziox y a ustedes cuatro ya se acabó todo ese cagadero de grietas por el mundo."),
                l("Roque", "Aquí en la azotea siempre va a quedar su lugar junto a mi moto weyes. Ggs chavales, alchile sí quedaron como TOP 1 de Reynosa Tamaulipas."),
                l("Pibble", "Ps ya estuvo cabrones, el mundo ya es de ustedes. Si quieren seguirle, todavía pueden acabar las secundarias, llenar la Enciclopedia en la G o irse a quemar todo su dinero a Draftea.")
        );

        addEntry("step:completed", CAT_STORY, "Paso 37 · Diálogo Post-Final",
                l("Pibble", "Qué onda chavales, ya andan paseando con el título de TOP 1 de Reynosa Tamaulipas. La historia ya quedó lista de principio a fin."),
                l("Roque", "Cuando quieran echar desmadre en Draftea, volver a desafiar Zona Anti o terminar la Enciclopedia al 100%, acá arriba en la Torre sigue siendo su casa.")
        );

        // CHARLAS CONTEXTUALES DE NPCS AL HACER CLIC (27 entradas)
        addEntry("chat:pibble_1", CAT_NPCS, "Pibble · Acto 1 (Hasta Expediente Mazi)",
                l("Pibble", "Vayan juntos todos we, no se separen a lo pendejo. Entre la Lupa con la G, los mandados de Guardia Tony y los escudos nadie se queda tirado."),
                l("Pibble", "Si tumban a alguno en pelea, nomás agáchense pegados a él manteniendo clic derecho para levantarlo antes de que valga verga.")
        );
        addEntry("chat:pibble_2", CAT_NPCS, "Pibble · Acto 2 (Hasta Post José Torres)",
                l("Pibble", "No mames que Ziox seguía vivo en Isla Penstein. Alchile yo pensé que el carnal de Lon Terry ya había colgado los tenis cuando empezó el Efecto Terry."),
                l("Pibble", "Háganle caso con el pinche frío de José Torres, repártanse las plantillas Jotwils entre todos antes de poner el Cassete o se van a quedar tiesos.")
        );
        addEntry("chat:pibble_3", CAT_NPCS, "Pibble · Acto 3 (Hasta Post Casa Blanca)",
                l("Pibble", "Qué pedo con este mundo we, ahora hasta Charlie Kirk anda cotorreando acá arriba en la azotea con nosotros."),
                l("Pibble", "Acuérdense de subirnos de nivel a Valii y a mí con Tony Coins si quieren que les rescatemos el loot cuando se los chinguen.")
        );
        addEntry("chat:pibble_4", CAT_NPCS, "Pibble · Acto 4 (Hasta Reunión Moto)",
                l("Pibble", "Roque lleva como media hora limpiándole los espejos a la pinche moto desde que se la bajaron a Claudia."),
                l("Pibble", "Para La Cisterna lleven escudo arriba en la espiral porque esos encapuchados inflados te revientan en corto si te apendejas.")
        );
        addEntry("chat:pibble_5", CAT_NPCS, "Pibble · Acto 5 (Rumbo a Zona Anti)",
                l("Pibble", "El cielo del End ya se siente bien culero desde acá... cuídense entre todos allá en Zona Anti y no vayan a dejar solo a Ziox."),
                l("Pibble", "Lleven el Mionlir con bastante XP y comida potenciada en el inventario; allá no hay chance de dormir ni parar en medio de una fase."),
                l("Pibble", "Si a alguien lo agarra la mano colosal en la última fase, grítenle para que los demás le disparen o revienten [ESPACIO] rápido.")
        );
        addEntry("chat:pibble_6", CAT_NPCS, "Pibble · Historia Terminada",
                l("Pibble", "Mírense nomás con sus coronas de TOP 1 de Reynosa Tamaulipas. Alchile Ziox y Lon Terry andarían bien orgullosos de ustedes cabrones.")
        );

        addEntry("chat:valii_1", CAT_NPCS, "Valii Uwu · Antes de Vencer a Jefri",
                l("Valii Uwu", "Cuando le caigan a Isla Penstein llévenme con ustedes o traigan Botiquines del Fri Fayer, se comen rápido y te regresan 5 corazones de golpe cuando andas en las últimas."),
                l("Valii Uwu", "Pi Didi trae la Orden de arresto adentro de la mansión, entre todos se lo bajan de volada.")
        );
        addEntry("chat:valii_2", CAT_NPCS, "Valii Uwu · Rumbo a Casa Blanca",
                l("Valii Uwu", "En La Casa Blanca pónganse truchas cuando Charlie baje a media vida porque se mete Donald Trump a querer aventarlos al bote del sótano."),
                l("Valii Uwu", "De paso bajen a las celdas cuando acabe el desmadre, El Chapito y Pi Didi traen paro bueno con mejoras permanentes para todos.")
        );
        addEntry("chat:valii_3", CAT_NPCS, "Valii Uwu · Rumbo a La Cisterna",
                l("Valii Uwu", "AMLO y Charlie hacen buen paro juntos, uno soltando balazos con el rifle y el otro aventando Regeneración y Resistencia."),
                l("Valii Uwu", "Allá en el fondo de La Cisterna no se separen mucho por si las cadenas de Debani jalan a alguno y toca levantarlo en corto.")
        );
        addEntry("chat:valii_4", CAT_NPCS, "Valii Uwu · Post Cisterna",
                l("Valii Uwu", "Qué pinche viaje tan largo nos aventamos weyes. Cuando quieran salir a buscar lo que falte de la Enciclopedia o echar desmadre, aquí ando."),
                l("Valii Uwu", "En las Brechas Glitch y al activar Pararrayos de Fulgurita no se pongan cerca de la Torre ni de Draftea; busquen terreno plano y abierto."),
                l("Valii Uwu", "Asegúrense de que todos lleven el Arco Crómico Rompebarreras o buen stock de flechas antes de cruzar el puente de Zona Anti.")
        );

        addEntry("chat:roque_moto", CAT_NPCS, "Roque · Con Moto Recuperada",
                l("Roque", "Todavía no me la creo que le tumbaron mi moto a Claudia en pleno Palacio Nacional. Alchile ustedes sí son la mera verga."),
                l("Roque", "Si todavía no me pasan los 2 Kits de Tuneo con Shift y clic derecho, ahí me los avientan cuando puedan pa meterles ese 5% de velocidad permanente a todos.")
        );
        addEntry("chat:roque_1", CAT_NPCS, "Roque · Antes de Vencer a Jefri",
                l("Roque", "Ese sello de TOP 1 de Reynosa Tamaulipas que traía mi tanque no era de adorno we, hasta los pinches mazis andan correteando esas seis cosas."),
                l("Roque", "Por cierto, si hallan Kits de Tuneo en Taquerías o en Draftea háganme Shift y clic derecho y les dejo a todos corriendo más rápido para siempre.")
        );
        addEntry("chat:roque_2", CAT_NPCS, "Roque · Buscando su Moto",
                l("Roque", "Ziox dice que mi moto acabó confiscada por rumbos políticos bien pesados... más les vale a esos cabrones no haberme rayado la pintura."),
                l("Roque", "Lleven comida potenciada con 4 de marihuana en cruz antes de cada jefe weyes, con eso aguantan un chingo más.")
        );

        addEntry("chat:guardia_tony_1", CAT_NPCS, "Guardia Tony · Buscando a Churrumais",
                l("Guardia Tony", "Sigan el mapa que les solté a cada uno, Churrumais ha de andar tirado en la plaza de esa aldea israelita junto a la mesa de Netanyahu."),
                l("Guardia Tony", "Tráiganselo caminando o cárguenlo con Carry On, como se les haga menos hueva.")
        );
        addEntry("chat:guardia_tony_2", CAT_NPCS, "Guardia Tony · Post Churrumais",
                l("Guardia Tony", "Aquí Churrumais ya anda echado sin dar tanta lata. Pasen a la barra por comida y tragos, o métele Tony Coins a las máquinas Draftea por si les toca algún premio muy raro con habilidad."),
                l("Guardia Tony", "Con ese Expediente Mazi ya saben qué pedo, cómprenle el mapa a Netanyahu y vayan a tumbar a Jefri Penstein en su isla.")
        );
        addEntry("chat:guardia_tony_3", CAT_NPCS, "Guardia Tony · Etapas Avanzadas",
                l("Guardia Tony", "Todo el casino anda apostando a que sí se la arman, weyes. Acuérdense que aquí adentro de Draftea nadie los puede chingar, úsenlo para repartirse el loot a gusto."),
                l("Guardia Tony", "Si van rumbo al End, aprovechen los descansos entre fases con su Waystone para venir a Draftea por comida del bar o probar suerte en las máquinas Draftea por Cápsulas de Retorno y equipo raro."),
                l("Guardia Tony", "No se guarden los Tony Coins debajo del colchón; aquí entre tragos, tacos y munición sacan ventaja pa cualquier jefe.")
        );

        addEntry("chat:churrumais_1", CAT_NPCS, "Churrumais · Escolta hacia Draftea",
                l("Churrumais", "Guau... espérenme tantito o cárguenme weyes, que con estas patas jodidas nomás vengo patinando.")
        );
        addEntry("chat:churrumais_2", CAT_NPCS, "Churrumais · Ya en el Casino Draftea",
                l("Churrumais", "Guau we, aquí en la alfombra morada de Draftea sí me deslizo a toda madre. Rífense contra Anti Lon Terry, yo acá les cuido las maquinitas.")
        );

        addEntry("chat:ziox_1", CAT_NPCS, "Ziox · Antes de Vencer a José Torres",
                l("Ziox", "Lon Terry desapareció queriendo cerrar la primera grieta, y de ese desmadre salió Anti Lon Terry obsesionado con juntar los seis sellos de Reynosa."),
                l("Ziox", "José Torres congela todo el patio en la segunda fase, asegúrense de llevar su armadura Jotwils completa todos antes de invocarlo.")
        );
        addEntry("chat:ziox_2", CAT_NPCS, "Ziox · Rumbo a Casa Blanca",
                l("Ziox", "José Torres les soltó el Permiso para portar armas con el GTA6 en físico, guárdenlo bien para el buzón Sur de La Casa Blanca."),
                l("Ziox", "Si tumban a alguien contra Charlie y Trump, que uno haga ruido mientras los otros lo levantan en corto.")
        );
        addEntry("chat:ziox_3", CAT_NPCS, "Ziox · Rumbo a Palacio Nacional",
                l("Ziox", "En El Palacio Nacional primero despierten la Estatua de AMLO en el Zócalo con la Cabecita de algodón para sacar la INE, y con eso abren la Casilla Electoral."),
                l("Ziox", "Ya vamos a mitad del desmadre carnales, no se me apendejen ahorita.")
        );
        addEntry("chat:ziox_4", CAT_NPCS, "Ziox · Rumbo a La Cisterna y Brechas",
                l("Ziox", "Cada objeto del TOP 1 que juntan hace que la señal de Zona Anti pegue más duro. No se separen ni en La Cisterna ni en las Brechas Glitch."),
                l("Ziox", "En La Cisterna mantengan un ojo puesto en la brújula y el Gancho de Impulso listo pa que nadie se quede ahogado abajo."),
                l("Ziox", "Recuerden guardar el Arco Abisal de Anorita intacto: será la base para transmutar el Arco Crómico Rompebarreras.")
        );
        addEntry("chat:ziox_5", CAT_NPCS, "Ziox · Listo para Zona Anti",
                l("Ziox", "Cinco sellos en nuestras manos y el sexto allá en el End... ármense hasta los dientes weyes, allá los topo en la explanada."),
                l("Ziox", "En Zona Anti pongan Waystone seguro antes de cruzar el puente final y revisen que todos traigan Alas Scarty contra caídas al vacío."),
                l("Ziox", "Pase lo que pase allá arriba en la explanada, no suelten el ritmo ni se rindan si Anti Lon Terry intenta quebrarlos al principio.")
        );

        addEntry("chat:charlie_1", CAT_NPCS, "Charlie Kirk · Antes de Palacio Nacional",
                l("Charlie Kirk", "Todavía me duele la verguiza que me pusieron en La Casa Blanca, pero palabra es palabra, mi rifle jala con ustedes contra mazis y corruptos."),
                l("Charlie Kirk", "En México pónganse truchas con los granaderos de Claudia cuando llame refuerzos al patio.")
        );
        addEntry("chat:charlie_2", CAT_NPCS, "Charlie Kirk · Etapas Finales",
                l("Charlie Kirk", "En mi puta vida pensé acabar haciendo equipo con AMLO y cuatro locos rumbo al End, pero alchile ustedes pegan bien cabrón."),
                l("Charlie Kirk", "Mantengan presión a distancia y cuiden los ángulos cuando un jefe telegrafíe un barrido por el suelo."),
                l("Charlie Kirk", "Si un jefe abre clones o espejismos en la arena, busquen la señal distinta al instante antes de que carguen el rayo.")
        );

        addEntry("chat:amlo_1", CAT_NPCS, "AMLO · Antes de Vencer a Debani",
                l("AMLO", "Tranquilos muchachos... para bajar a La Cisterna llévense pociones o cascos para respirar bajo el agua y no suelten el escudo en la rampa."),
                l("AMLO", "Si me piden que los acompañe ahí les voy aventando apoyo del Bienestar con Regeneración y Resistencia.")
        );
        addEntry("chat:amlo_2", CAT_NPCS, "AMLO · Etapas Finales",
                l("AMLO", "Ese tal Anti Lon Terry anda muy fifí escondido en el End... vamos a ponerle su estate quieto entre todos, mis MoMos."),
                l("AMLO", "No se atolondren si el jefe cambia de fase y pide oleadas de clones; tómense su Chocolate del Bienestar Dorado y avancen parejos."),
                l("AMLO", "La paciencia le gana a la fuerza bruta: reparen sus armaduras en el descanso y regresen con todo al campo de batalla.")
        );

        // CONSEJOS AMBIENTALES AUTOMÁTICOS (19 grupos)
        addEntry("tips:pc_java", CAT_TIPS, "Consejos · Minecraft Java en PC (Para los de Cel)",
                l("Pibble", "Tip de PC pa los que vienen de cel: en Java NO spameen el clic con espada o hacha; esperen a que se llene la barrita debajo de la mira pa pegar todo el daño."),
                l("Ziox", "En Java el hacha mete un chingadazo más fuerte de un solo golpe y desactiva escudos, mientras la espada hace barrido en área si la barra está llena y no estás saltando."),
                l("Charlie Kirk", "Si saltan y pegan justo cuando van cayendo en PC hacen golpe crítico con chispas (+50% de daño); es clave para bajar jefes rápido."),
                l("Guardia Tony", "Ojo los de cel: en Minecraft Java el escudo NO se levanta agachándose con Shift, aquí se mantiene presionado el Clic Derecho (o ponlo en la mano izquierda con F)."),
                l("Pibble", "Presionen la tecla F para pasar volando cualquier cosa a la mano izquierda: antorchas, escudo, comida, mapa o un Tótem de emergencia."),
                l("Roque", "En cofres, hornos e inventario usen Shift + Clic Izquierdo para mover todo el stack de golpe sin andar arrastrando ítem por ítem."),
                l("Valii Uwu", "Truco del mouse en inventario: Clic Derecho agarra la mitad del stack; si arrastran con Clic Izquierdo reparten parejo y arrastrando con Clic Derecho ponen de uno en uno."),
                l("Roque", "Hagan Doble Clic Izquierdo sobre un ítem en su inventario o cofre para juntar de jalón todos los stacks regados del mismo material."),
                l("Guardia Tony", "Usen los números del 1 al 9 o la rueda del mouse para cambiar rápido en la barra; y si presionan 1 al 9 apuntando a un ítem en el inventario, lo mandan directo a esa casilla."),
                l("Pibble", "Cuidado con la tecla Q que tira un objeto al piso y Ctrl + Q que avienta todo el stack; si andan en pelea mejor no la piquen pa no tirar la espada."),
                l("AMLO", "Mantengan presionado Shift izquierdo al hacer puentes para no caerse al vacío, y usen Ctrl izquierdo para correr fijo sin darle doble tap a la W."),
                l("Roque", "Si hacen clic en la rueda del mouse (botón central) apuntando a un bloque que ya traen en el inventario, se les sube directo a la mano."),
                l("Ziox", "Piquen F3 para ver coordenadas, bioma y la brújula gráfica arriba; y piquen F3 + H una vez para ver la durabilidad exacta en números de sus armaduras y herramientas."),
                l("Pibble", "En PC tienen atajos chidos: F5 cambia entre primera y tercera persona, F3 + G muestra los bordes de chunks y F3 + B muestra las cajas de golpe."),
                l("Bartender Tony", "Si en algún momento se les traba el sonido o una textura rara en el mod, piquen F3 + T para recargar audio y texturas sin salirse del servidor."),
                l("Valii Uwu", "En Java la regeneración natural va rapidísimo cuando traen la barra de comida llena arriba de 9 muslitos; no entren a pelear con hambre."),
                l("AMLO", "Truco viejo de PC bajo el agua: pongan una puerta de madera en el fondo y se arma una burbuja de aire donde pueden respirar y picar a gusto."),
                l("Pibble", "El librito verde en la mesa de crafteo les enseña recetas rápido, y con Shift + Clic en el resultado craftean todo el stack de una sola vez. Con Tab ven quién está conectado y con T abren el chat.")
        );

        addEntry("tips:casino", CAT_TIPS, "Consejos · Casino Draftea (Generales)",
                l("Tony", "Por si no sabías, en la mesa de Draftea Diaz puedes apostar lingotes y gemas aparte de meterle Tony Coins a las maquinitas."),
                l("Tony", "En la Ruleta de Todo o Nada te pueden salir cosas bien pasadas de lanza, aunque también te arriesgas a que te anexen un rato."),
                l("Tony", "Aquí adentro de Draftea Tony Diaz no entran explosiones, fuego ni PvP, así que pásense acá pa repartirse el loot sin pedo."),
                l("Tony", "En la barra del Lounge Bar, Bartender Tony te cambia Tony Coins por comida y tragos que tiran buen paro en pelea."),
                l("Tony", "Los Israelitas de las aldeas no nomás venden mapas con Netanyahu, varios traen trueques chidos pa armarse antes de salir."),
                l("Tony", "Si provocan una raid en una aldea con Mal Presagio y aguantan hasta la última oleada, baja un líder mazi bien pesado con bigote."),
                l("Tony", "Las Cápsulas de Retorno y Ganchos de Impulso que salen como premio muy raro en las máquinas Draftea sirven de paro gigante si alguien necesita reagruparse o cruzar rápido."),
                l("Tony", "Si andan cortos de comida buena para un jefe, compren Tacos de Carne Asada o tragos en el Lounge Bar antes de salir."),
                l("Tony", "Revisen las esquinas del casino y la azotea de Draftea por si encuentran recompensas o Kits de Tuneo sueltos."),
                l("Tony", "Acuérdense que los jefes escalan su vida según cuántos MoMos estén cerca; coordinen quién entra primero si uno anda sin armadura.")
        );

        addEntry("tips:casino_casa_blanca", CAT_TIPS, "Consejos · Casino Draftea (Casa Blanca)",
                l("Tony", "Dicen que en las celdas de La Casa Blanca tanto El Chapito como Pi Didi traen jale bueno si bajan todos juntos la primera vez."),
                l("Tony", "También anda encerrado Nicolás Maduro por los pasillos de abajo soltando trueques pesados de Salariado Mínimo y armamento táctico."),
                l("Tony", "Si salen vivos de las celdas de La Casa Blanca, pásense la Mercancía y las divisas pa mejorar su equipo antes de cruzar a México.")
        );

        addEntry("tips:general", CAT_TIPS, "Consejos · Generales de Aventura",
                l("Pibble", "Si mantienes clic derecho con la Lupa apuntando a un bloque o un mob, o agarrando un ítem en la otra mano, lo destapas en la Enciclopedia sin esperar etapa."),
                l("Pibble", "Sabías que si traes un Tótem en la ranura de bolsillo del inventario también te salva aunque no lo lleves en la mano?"),
                l("Pibble", "Las Mochilas Terry guardan todo lo que traen adentro y hasta el nombre cuando las mejoras en la mesa de crafteo."),
                l("Pibble", "Los Nazitotems también los sueltan los Mazis Inmortales en las Bases Militares Mazis y Mansiones del Bosque, no nomás en las dungeons."),
                l("Pibble", "En las Bases Militares Mazis nuevas hay bloques de Mercancía guardados, y la de depósito subterráneo es la que más trae."),
                l("Pibble", "Si tumban a un compa y dos o tres se agachan manteniendo clic derecho juntos, lo levantan hasta el doble de rápido."),
                l("Pibble", "Los Botiquines del Fri Fayer se comen rápido y te regresan 5 corazones al instante, aunque tienen unos segundos de espera entre cada uno."),
                l("Pibble", "Ya que abren el altar de un jefe con su llave queda desbloqueado, por si los revientan y toca volver a intentarlo."),
                l("Pibble", "Si picas un diálogo que ya viste, lo puedes cerrar de volada sin esperar a que acabe la barra."),
                l("Pibble", "Con el Radar de Estructuras en la mano, haz Shift + Clic Derecho para cambiar de objetivo y Clic Derecho normal para medir distancia y rumbo."),
                l("Pibble", "La tecla G abre la Enciclopedia de Dungeons en cualquier momento para checar recetas, debilidades de jefes y el paso actual de la historia."),
                l("Pibble", "Las Waystones que encuentren cerca de aldeas o dungeons ahórranles caminatas largas: actívenlas antes de invocar a cualquier jefe."),
                l("Pibble", "Cuando un jefe telegrafíe círculos o líneas de partículas en el suelo, salgan del área antes de gastar el cooldown en curarse."),
                l("Pibble", "Traigan siempre dos piezas o armas de respaldo y XP acumulada pa que el martillo Mionlir les repare todo sin volver a minar."),
                l("Pibble", "En escuadrón de 4 MoMos cada jefe gana vida adicional por cada jugador extra cerca: peleen juntos y enfoquen el mismo blanco.")
        );

        addEntry("tips:marihuana", CAT_TIPS, "Consejos · Marihuana y Comida Potenciada",
                l("Valii Uwu", "La Marihuana se puede sembrar en tierra arada como cultivo normal, nomás crece despacio como la caña y no agarra polvo de hueso."),
                l("Valii Uwu", "Si rodeas en cruz cualquier comida con 4 de Marihuana en la mesa de crafteo la potencias para que dé Regeneración y Resistencia 15 segundos, o te suba un nivel si ya traías."),
                l("Valii Uwu", "Trucha con la comida potenciada: si te comes otra antes de que acaben los 15 segundos no sube otro nivel extra, nomás te reinicia el tiempo."),
                l("Valii Uwu", "La Coca-Cola de 3 Litros y las comidas doradas del mod sirven de lujo en emergencias pa recuperar vida y aguante entre combos."),
                l("Valii Uwu", "No gasten su comida potenciada en bichos sueltos; guárdenla en la barra rápida pa los segundos de enrage de cada jefe."),
                l("Valii Uwu", "Si cultivan Marihuana al lado de la Torre del Lobby o de su base, siempre tendrán buffet infinito antes de cada expedición.")
        );

        addEntry("tips:aliados", CAT_TIPS, "Consejos · Aliados (Valii, Charlie, AMLO)",
                l("Valii Uwu", "Acuérdate que si nos tumban afuera no nos pierdes para siempre, reaparecemos acá arriba en la Torre del Lobby."),
                l("Valii Uwu", "Si nos mejoran con Tony Coins a Pibble y a mí en el Lobby, desbloquean rescate de equipo más cabrón cuando alguien cae en dungeon."),
                l("Valii Uwu", "En peleas contra oleadas grandes, uno de nosotros puede llamar el agro mientras los otros flanquean o disparan desde altura."),
                l("Valii Uwu", "No nos metan a pasillos de un bloque sin salida contra jefes explosivos; dennos tantito espacio pa movernos y apoyar."),
                l("Valii Uwu", "Cuando necesiten repasar qué toca en la historia, platiquen con quien marque el indicador en la Torre o Draftea."),
                l("Valii Uwu", "Entre fases largas conviene que uno cubra al compa que se quedó sin vida pa levantarlo agachados con clic derecho.")
        );

        addEntry("tips:guardia", CAT_TIPS, "Consejos · Guardia Tony (Draftea)",
                l("Guardia Tony", "Antes de abrir cualquier dungeon pesada, pasen con Bartender Tony por tacos y bebidas, y lleven Botiquines del Fri Fayer crafteados en la mochila."),
                l("Guardia Tony", "Si usan el Radar de Estructuras en el Overworld, acuérdense de cambiar de modo con Shift + Clic Derecho según lo que busquen."),
                l("Guardia Tony", "Con Kits de Tuneo encima, háganle Shift + Clic Derecho a Roque en el Lobby para exprimir ese aumento permanente de velocidad."),
                l("Guardia Tony", "No entren a un jefe sin activar una Waystone afuera primero; si algo sale mal, regresar caminando mil bloques da mucha hueva."),
                l("Guardia Tony", "Las Mansiones Mazi y las Bases Militares traen Mercancía y Nazitotems; limpien una o dos entre capítulos para ir sobrados."),
                l("Guardia Tony", "En combate en equipo nunca se queden los cuatro pegados en la misma loseta; sepárense en cruz pa que un solo golpe no los tumbe juntos.")
        );

        addEntry("tips:pibble", CAT_TIPS, "Consejos · Pibble (Líder del Escuadrón)",
                l("Pibble", "Soy el único que lleva registro completo del equipo: abran la Enciclopedia con la tecla G si se pierden entre tantos crafteos."),
                l("Pibble", "No avancen de dungeon nomás porque sí; sigan el orden de la historia para destapar todas las mejoras de aliados y armas."),
                l("Pibble", "Si me suben de nivel con Tony Coins en la Torre, les hago paro rescatando cosas cuando la cosa se ponga fea allá afuera."),
                l("Pibble", "Antes de cruzar portales o activar buzones de jefe, revisen durabilidad de casco, pechera y flechas entre los cuatro."),
                l("Pibble", "La Lupa sigue siendo su mejor amiga: escaneen cada mineral raro nuevo pa ver rápido pa qué armadura o arco se usa."),
                l("Pibble", "Cuando alguien muera o quede tumbado, no corran todos sin mirar al jefe; uno distrae y dos levantan en corto."),
                l("Pibble", "Combinen roles: quien traiga arco pesado cubre desde lejos y quien traiga escudo o espada corta las cargas de cerca."),
                l("Pibble", "Si el Radar de Estructuras apunta lejos, armen provisiones de viaje o unas Alas Scarty en cuanto las desbloqueen.")
        );

        addEntry("tips:ziox", CAT_TIPS, "Consejos · Ziox (Táctica de Campo)",
                l("Ziox", "Cada jefe del mod marca su ataque fuerte con sonido y destello antes de pegar; aprendan esa media décima de ventaja y esquivan todo."),
                l("Ziox", "No spameen clic sin escudo cuando un jefe entra en animación giratoria o de salto; aléjense primero y castiguen al aterrizar."),
                l("Ziox", "El martillo Mionlir repara su armadura usando experiencia: si traen niveles de XP guardados nunca se les rompe el set en plena pelea."),
                l("Ziox", "Guarden un Lontotem o Nazitotem en la ranura de bolsillo y un Tótem extra en la barra por si les cae un combo doble."),
                l("Ziox", "Las armaduras nuevas no solo suman defensa: Escarlata Jotwils corta el frío y Anorita aguanta la presión de La Cisterna."),
                l("Ziox", "Si un jefe invoca clones o secuaces, bajen primero a los que disparan desde lejos para limpiar la arena."),
                l("Ziox", "Pongan su punto de retorno en Waystone justo afuera de la estructura antes de meter llave, Pergamino o INE."),
                l("Ziox", "El Efecto Terry se vuelve más pesado conforme juntamos los seis sellos de Reynosa; nunca subestimen la siguiente etapa.")
        );

        addEntry("tips:charlie", CAT_TIPS, "Consejos · Charlie Kirk (Combate a Distancia)",
                l("Charlie Kirk", "Con cualquier arco bueno del mod, tensar al máximo hace muchísima diferencia contra armadura de jefe; no suelten tiros a medias."),
                l("Charlie Kirk", "Si mejoran el Arco Táctico Presidencial con Salario Imperial, las Tarjetas del Bienestar pegan 35% más duro y limpian guardias rápido."),
                l("Charlie Kirk", "Kiteen en círculo por los bordes de la arena en vez de retroceder en línea recta hacia la pared."),
                l("Charlie Kirk", "Siempre lleven al menos dos stacks de flechas o Infinitud cuando el jefe se mueva lejos o levante barreras."),
                l("Charlie Kirk", "Si un jefe prepara un ataque de rayo o embestida, crucen perpendicular al trazo en vez de correr hacia atrás."),
                l("Charlie Kirk", "Las perlas de Ender o el Gancho de Impulso salvan de caer en trampas o quedar arrinconados en esquinas."),
                l("Charlie Kirk", "Guarden ángulo alto o plataforma despejada para el tirador del equipo mientras los de cuerpo a cuerpo mantienen el centro.")
        );

        addEntry("tips:amlo", CAT_TIPS, "Consejos · AMLO (Resistencia y Apoyo)",
                l("AMLO", "Muchachos, el Chocolate del Bienestar Dorado no es adorno: da un respiro enorme cuando el jefe empieza a apretar en segunda fase."),
                l("AMLO", "Antes de salir del Lobby chequen su barra de comida, sus Botiquines y que no traigan las botas a punto de romperse."),
                l("AMLO", "Con serenidad y paciencia se gana mejor que aventándose a lo loco: esperen su ventana de golpe después de cada impacto del jefe."),
                l("AMLO", "Cuando los acompañe afuera les aviento Regeneración y Resistencia del Bienestar, nomás no se me escapen cien bloques adelante."),
                l("AMLO", "Entre ronda y ronda repartan equitativamente los minerales y los lingotes entre todo el equipo para que nadie vaya en cueros."),
                l("AMLO", "Un buen escudo levantado bloquea muchísimo daño inicial, pero no bloquea láseres ni explosiones del suelo: hay que moverse."),
                l("AMLO", "Si ya ven que dos compas andan abajo de medio corazón, aguanten tantito el empujón y cúbranse pa curar parejos.")
        );

        addEntry("tips:roque", CAT_TIPS, "Consejos · Roque Específico",
                l("Roque", "Casi nadie pela los Brazaletes de Escarlata we, pero en pelea rápida con comida potenciada se sienten un chingo."),
                l("Roque", "Con dos Kits de Tuneo que me pasen con Shift + Clic Derecho, todo el escuadrón corre más rápido pa esquivar cualquier área."),
                l("Roque", "Cuando destraben las Alas Scarty ni se la piensen: les quita el miedo a caerse del puente del End o de plataformas altas."),
                l("Roque", "La movilidad gana jefes más fácil que quedarse parado tanqueando todo; aprendan a usar el Gancho de Impulso en horizontal también."),
                l("Roque", "En Taquerías y OXXOs suelen salir botiquines, comida y piezas útiles sin tener que meterse a la dungeon más pesada."),
                l("Roque", "Cuídenme la pinche Italika cabrones, y nunca suban a un jefe con las bolsas llenas de basura sin Mochila Terry.")
        );

        addEntry("tips:churrumais", CAT_TIPS, "Consejos · Churrumais Específico",
                l("Churrumais", "Guau... si me llego a atorar en el camino cárguenme con Carry On o píquenme para alcanzarlos más rápido."),
                l("Churrumais", "Guau... aguas con los guardias mazis que atacan en manada; sepárenlos por pasillos o puertas en vez de pelear en patio abierto."),
                l("Churrumais", "Guau... huelo cofres buenos en los OXXOs y en los sótanos de las Bases Militares, revísenlos siempre por si cae Tótem."),
                l("Churrumais", "Guau... cuando los jefes gritan fuerte y sale humo morado o rojo en el suelo, corran pa otro lado que ahí viene vergazo."),
                l("Churrumais", "Guau... no me avienten Tacos picantes sin mirar, pero sí llévenselos ustedes que en pelea larga curan bonito.")
        );

        addEntry("tips:etapa_temprana", CAT_TIPS, "Consejos · Etapa Inicial (Isla Penstein)",
                l("Guardia Tony", "Para entrar a Isla Penstein primero necesitan el Expediente Cifrado Mazi de una Base Militar Mazi y el mapa de Netanyahu."),
                l("Valii Uwu", "Un Arco Corto Escarlata y 1 Brazalete de Escarlata marcan la diferencia completa contra Pi Didi y Jefri Penstein."),
                l("Pibble", "Adentro de la mansión de Isla Penstein busquen primero a Pi Didi para tumbarlo y agarrar la Orden de arresto del altar."),
                l("Pibble", "Limpiando 5 escaneos con la Lupa desde el arranque destapan pistas de minerales y estructuras en la Enciclopedia con G."),
                l("Roque", "Si ven una Base Militar Mazi con depósito subterráneo, entren con calma que allá abajo hay cofres y Mercancía pa armarse."),
                l("Guardia Tony", "Acuérdense que la Toalla Kotex y los objetos clave que suelte Jefri se guardan pal rastro del siguiente capítulo.")
        );

        addEntry("tips:etapa_hielo", CAT_TIPS, "Consejos · Etapa Helada (José Torres)",
                l("Ziox", "Antes de buscar a José Torres armen la Baliza Rastreadora Terry sobre una base 3x3 de Bloques de Escarlata lejos de bases."),
                l("Valii Uwu", "El frío de la Mansión de Hielo revienta al que no traiga Diamante Térmico o piezas Escarlata Jotwils puestas."),
                l("Charlie Kirk", "El Arco Acústico de Jotwils se afina en el Micrófono del Estudio para sacarle sonido y daño limpio en combate."),
                l("Ziox", "Forjen el martillo Mionlir en equipo: agachado o en uso con XP repara sus armaduras mientras aguantan las oleadas de hielo."),
                l("Pibble", "Antes de meter el Acordeón en el Cassete de Podcast, asegúrense de traer armadura Jotwils completa para aguantar la segunda fase."),
                l("Ziox", "Cuando José Torres congele el patio, sigan moviéndose y rompan línea de tiro detrás de pilares o esquinas.")
        );

        addEntry("tips:etapa_media", CAT_TIPS, "Consejos · Etapa Media (Casa Blanca y Palacio)",
                l("Ziox", "El Escarlata Refinado sube bastante el aguante pa entrarle a los guardias con rifle y bazooka de La Casa Blanca."),
                l("Charlie Kirk", "En La Casa Blanca usen el Permiso para portar armas en el buzón Sur; a mitad de vida también salta Donald Trump al pleito."),
                l("Valii Uwu", "Después de vencer a Charlie en La Casa Blanca bajen a las celdas subterráneas a hablar con El Chapito, Pi Didi y Maduro."),
                l("Roque", "Con Jade Volcánico de minas profundas fundan Salario Imperial; su arco y armadura aguantan sin pedos el Zócalo."),
                l("Guardia Tony", "En El Palacio Nacional usen primero la Cabecita de algodón en la Estatua de AMLO pa ganar la INE y abrir la Casilla Electoral."),
                l("AMLO", "Contra Claudia Sheinbaum sepárense en el Salón Magno para que sus granaderos y gritos de 'No voy a responder a eso' no encierren al grupo.")
        );

        addEntry("tips:etapa_abismo", CAT_TIPS, "Consejos · Etapa Abisal (La Cisterna)",
                l("Ziox", "La Anorita se mina bien abajo (entre Y=-50 y Y=20) y resiste la presión del agua negra mucho mejor que el Salario Imperial."),
                l("Guardia Tony", "Traigan un Gancho de Impulso en la barra pa escalar rápido la espiral resbalosa de La Cisterna sin quedar atrapados."),
                l("Charlie Kirk", "En la superficie de La Cisterna coloquen el Balón en la cancha con niebla, bajen a La Niña Futbolista y abran la Tapa Azul 3x3."),
                l("Valii Uwu", "El Tridente de Anorita y el Arco Abisal de Anorita conservan velocidad bajo el agua; úsenlos contra Betito y Debani."),
                l("AMLO", "Si no agachan al usar el Tridente de Anorita en el agua se impulsan rapidísimo; para lanzarlo y que regrese nomás tiren en seco o agachados."),
                l("Valii Uwu", "En el fondo de La Cisterna no se amontonen: si las cadenas de Debani jalan a un compa, los demás cubren y lo levantan rápido.")
        );

        addEntry("tips:etapa_final", CAT_TIPS, "Consejos · Etapa Final (Brechas y Fulgurita)",
                l("Pibble", "Las 4 Brechas Glitch deben colocarse y limpiarse a más de 56 bloques del Lobby y de Draftea pa evitar broncas con zonas seguras."),
                l("Ziox", "Para sacar Fulgurita Eléctrica rodeen un Pararrayos con Arena a cielo abierto (+48m de hubs) y denle clic derecho con una Perla de Ender 3 veces (o en tormenta real)."),
                l("Valii Uwu", "La Astralita en Bruto se pica en las islas del End; júntenla con Fulgurita Eléctrica y Núcleo Hidrostático para fundir Lingotes de Astralita Crómica."),
                l("Roque", "Antes de ir al End crafteen sus Alas Scarty y lleven Gancho de Impulso por si un golpe los avienta fuera del puente."),
                l("Pibble", "Transmuten su Arco Abisal de Anorita haciendo clic derecho sobre un Pararrayos a cielo abierto con 2 Lingotes de Astralita Crómica y 1 Fulgurita Eléctrica pa sacar el Arco Crómico Rompebarreras."),
                l("AMLO", "Antes de usar el mapa de Zona Anti en el End, asegúrense de llevar Lontotems en bolsillo y sets completos de Astralita Crómica.")
        );

        addEntry("tips:etapa_zona_anti", CAT_TIPS, "Consejos · Tácticas de Zona Anti (Anti Lon Terry)",
                l("Ziox", "En la Fase 3 de Anti Lon Terry se levanta un Campo de Fuerza donde solo entran proyectiles: ahí el Arco Crómico Rompebarreras es obligatorio."),
                l("Charlie Kirk", "Cuando Anti Lon Terry se vuelva colosal afuera del borde en Fase 3, apunten arriba a su Cabeza gigante para meterle daño crítico de punto débil."),
                l("Pibble", "Si lanza el Láser Crómico Rasante por el suelo, preparen el salto o planeen tantito con las Alas Scarty para pasarlo por encima sin tocar el rayo."),
                l("Ziox", "Sus Meteoritos de Reynosa dejan anillos expansivos por el piso después del impacto: brínquenlos justo al llegar igual que un resorte."),
                l("Charlie Kirk", "Si invoca Espejismos Fantasma alrededor de la arena, busquen cuál de los cuatro brilla con chispas doradas y péguenle rápido para interrumpirlo."),
                l("Roque", "Si una mano colosal atrapa a un compañero en el aire, quien fue agarrado debe machacar [ESPACIO] mientras los demás disparan para salvarlo."),
                l("Valii Uwu", "Durante la Fase 3 fíjense bien en las sombras rojas gigantes sobre el suelo antes de que bajen sus manos aplastantes."),
                l("Guardia Tony", "Cuando termine la Fase 1 y la Fase 2 tienen un descanso con Waystone activa: úsenla rápido para ir a Draftea o reparar con Mionlir."),
                l("AMLO", "Lleven varias pilas de flechas y Lontotems en el bolsillo; la pelea final ahora exige aguante largo por sus tres fases."),
                l("Pibble", "Si los intenta arrastrar con su corte giratorio de vacío hacia el centro, usen el Gancho de Impulso o salgan en diagonal al acabar el tirón.")
        );
    }
}
