package pruebano1.modid.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;
import pruebano1.modid.network.StoryDialogueAdminPayload;
import pruebano1.modid.network.StoryDialogueEditorSyncPayload;
import pruebano1.modid.network.StoryDialogueEditorSyncPayload.EntryData;
import pruebano1.modid.network.StoryDialogueEditorSyncPayload.LineData;
import pruebano1.modid.world.StoryDialogueRegistry;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Editor visual para que el administrador en Creativo modifique diálogos de historia, NPCs y consejos. */
public class StoryDialogueEditorScreen extends Screen {

    private static final int ENTRY_ROW_H = 24;
    private static final int ENTRY_ROW_GAP = 2;
    private static final int ENTRY_ROW_PITCH = ENTRY_ROW_H + ENTRY_ROW_GAP;

    private static final int LINE_ROW_H = 24;
    private static final int LINE_ROW_GAP = 2;
    private static final int LINE_ROW_PITCH = LINE_ROW_H + LINE_ROW_GAP;

    private static final List<String> PRESET_SPEAKERS = List.of(
            "Pibble",
            "Valii Uwu",
            "Roque",
            "Guardia Tony",
            "Bartender Tony",
            "Churrumais",
            "Ziox",
            "Charlie Kirk",
            "AMLO",
            "Anti Lon Terry"
    );

    private int winX, winY, winW, winH;
    private final int topBarH = 28;
    private final int bottomBarH = 18;
    private int leftX, leftY, leftW, leftH;
    private int spineX;
    private int rightX, rightY, rightW, rightH;

    private int backBtnX, backBtnY, backBtnW, backBtnH;
    private int closeBtnX, closeBtnY, closeBtnW, closeBtnH;

    private List<EntryData> allEntries;
    private final List<EntryData> filteredEntries = new ArrayList<>();
    private String selectedCategory = "";
    private String searchQuery = "";
    private int entryScroll = 0;
    private int entryMaxScroll = 0;

    @Nullable
    private String selectedEntryId = null;
    private final List<LineData> editingLines = new ArrayList<>();
    private int selectedLineIndex = 0;
    private int lineScroll = 0;
    private int lineMaxScroll = 0;
    private boolean dirty = false;
    private String statusMessage = "";

    private TextFieldWidget searchField;
    private TextFieldWidget speakerField;
    private TextFieldWidget lineTextField;
    private boolean suppressFieldCallbacks = false;

    public StoryDialogueEditorScreen(List<EntryData> entries, String statusMessage) {
        super(Text.literal("Editor de Diálogos de Historia"));
        this.allEntries = entries != null ? List.copyOf(entries) : List.of();
        this.statusMessage = statusMessage != null ? statusMessage : "";
        if (!this.allEntries.isEmpty()) {
            this.selectedEntryId = this.allEntries.get(0).id();
        }
    }

    public static void handleSyncPayload(@Nullable StoryDialogueEditorSyncPayload payload) {
        if (payload == null) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) {
            return;
        }
        if (payload.openScreen()) {
            client.setScreen(new StoryDialogueEditorScreen(payload.entries(), payload.statusMessage()));
        } else if (client.currentScreen instanceof StoryDialogueEditorScreen editor) {
            editor.applySync(payload.entries(), payload.statusMessage());
        }
    }

    private void applySync(List<EntryData> entries, String status) {
        this.allEntries = entries != null ? List.copyOf(entries) : List.of();
        this.statusMessage = status != null ? status : "";
        refreshFilteredEntries(true);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    protected void init() {
        super.init();
        int marginX = width >= 660 ? 18 : 6;
        int marginY = height >= 380 ? 12 : 6;
        this.winW = Math.min(width - marginX * 2, 780);
        this.winH = Math.min(height - marginY * 2, 420);
        this.winX = (width - winW) / 2;
        this.winY = (height - winH) / 2;

        this.closeBtnW = 58;
        this.closeBtnH = 16;
        this.closeBtnX = winX + winW - closeBtnW - 10;
        this.closeBtnY = winY + (topBarH - closeBtnH) / 2 + 2;

        this.backBtnW = 62;
        this.backBtnH = 16;
        this.backBtnX = closeBtnX - backBtnW - 6;
        this.backBtnY = closeBtnY;

        int bodyY = winY + topBarH + 2;
        int bodyH = winH - topBarH - bottomBarH - 6;
        int innerW = winW - 24;

        this.leftW = Math.max(180, (innerW - 8) * 43 / 100);
        this.leftX = winX + 10;
        this.leftY = bodyY;
        this.leftH = bodyH;

        this.spineX = leftX + leftW + 4;
        this.rightX = spineX + 4;
        this.rightY = bodyY;
        this.rightW = winX + winW - 10 - rightX;
        this.rightH = bodyH;

        String prevSearch = this.searchField != null ? this.searchField.getText() : this.searchQuery;
        int px = leftX + 10;
        int pw = leftW - 20;
        int searchY = leftY + 28;
        this.searchField = new TextFieldWidget(
                this.textRenderer, px + 4, searchY + 4, Math.max(60, pw - 8), 11, Text.literal("Buscar")
        );
        this.searchField.setMaxLength(48);
        this.searchField.setDrawsBackground(false);
        this.searchField.setEditableColor(EncyclopediaTheme.INK_TITLE);
        this.searchField.setPlaceholder(Text.literal("Buscar paso, NPC o frase...").withColor(EncyclopediaTheme.INK_MUTED));
        if ((Object) this.searchField instanceof TextFieldShadowAccess access) {
            access.pruebano1$setTextShadow(false);
        }
        this.searchField.setText(prevSearch);
        this.searchField.setChangedListener(txt -> {
            if (suppressFieldCallbacks) return;
            this.searchQuery = txt;
            this.entryScroll = 0;
            refreshFilteredEntries(false);
        });
        addSelectableChild(this.searchField);

        int rpx = rightX + 10;
        int rpw = rightW - 20;
        int edY = editorTopY();
        this.speakerField = new TextFieldWidget(
                this.textRenderer, rpx + 30, edY + 4, Math.max(60, rpw - 86), 11, Text.literal("NPC")
        );
        this.speakerField.setMaxLength(48);
        this.speakerField.setDrawsBackground(false);
        this.speakerField.setEditableColor(EncyclopediaTheme.INK_TITLE);
        if ((Object) this.speakerField instanceof TextFieldShadowAccess access) {
            access.pruebano1$setTextShadow(false);
        }
        this.speakerField.setChangedListener(txt -> {
            if (suppressFieldCallbacks) return;
            updateCurrentEditingLine(txt, null);
        });
        addSelectableChild(this.speakerField);

        this.lineTextField = new TextFieldWidget(
                this.textRenderer, rpx + 4, edY + 24, Math.max(80, rpw - 8), 11, Text.literal("Texto")
        );
        this.lineTextField.setMaxLength(450);
        this.lineTextField.setDrawsBackground(false);
        this.lineTextField.setEditableColor(EncyclopediaTheme.INK_TITLE);
        if ((Object) this.lineTextField instanceof TextFieldShadowAccess access) {
            access.pruebano1$setTextShadow(false);
        }
        this.lineTextField.setChangedListener(txt -> {
            if (suppressFieldCallbacks) return;
            updateCurrentEditingLine(null, txt);
        });
        addSelectableChild(this.lineTextField);

        refreshFilteredEntries(true);
    }

    private void refreshFilteredEntries(boolean reloadSelectedLines) {
        this.filteredEntries.clear();
        String q = this.searchQuery == null ? "" : this.searchQuery.trim().toLowerCase(Locale.ROOT);
        for (EntryData e : this.allEntries) {
            if (!this.selectedCategory.isEmpty() && !this.selectedCategory.equals(e.category())) {
                continue;
            }
            if (!q.isEmpty() && !matchesQuery(e, q)) {
                continue;
            }
            this.filteredEntries.add(e);
        }

        EntryData selected = findEntryById(this.selectedEntryId);
        if (selected == null || !this.filteredEntries.contains(selected)) {
            if (!this.filteredEntries.isEmpty()) {
                selectEntry(this.filteredEntries.get(0));
            } else {
                this.selectedEntryId = null;
                this.editingLines.clear();
                syncLineTextFields();
            }
        } else if (reloadSelectedLines) {
            selectEntry(selected);
        }
    }

    private static boolean matchesQuery(EntryData e, String q) {
        if (e.title().toLowerCase(Locale.ROOT).contains(q)
                || e.id().toLowerCase(Locale.ROOT).contains(q)) {
            return true;
        }
        for (LineData line : e.lines()) {
            if (line.speaker().toLowerCase(Locale.ROOT).contains(q)
                    || line.text().toLowerCase(Locale.ROOT).contains(q)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    private EntryData findEntryById(@Nullable String id) {
        if (id == null) return null;
        for (EntryData e : this.allEntries) {
            if (id.equals(e.id())) {
                return e;
            }
        }
        return null;
    }

    private void selectEntry(EntryData entry) {
        this.selectedEntryId = entry.id();
        this.editingLines.clear();
        this.editingLines.addAll(entry.lines());
        this.selectedLineIndex = 0;
        this.lineScroll = 0;
        this.dirty = false;
        syncLineTextFields();
    }

    private void syncLineTextFields() {
        this.suppressFieldCallbacks = true;
        try {
            if (this.editingLines.isEmpty() || this.selectedLineIndex < 0 || this.selectedLineIndex >= this.editingLines.size()) {
                if (this.speakerField != null) this.speakerField.setText("");
                if (this.lineTextField != null) this.lineTextField.setText("");
            } else {
                LineData line = this.editingLines.get(this.selectedLineIndex);
                if (this.speakerField != null) {
                    this.speakerField.setText(line.speaker());
                    this.speakerField.setCursorToStart(false);
                }
                if (this.lineTextField != null) {
                    this.lineTextField.setText(line.text());
                    this.lineTextField.setCursorToEnd(false);
                }
            }
        } finally {
            this.suppressFieldCallbacks = false;
        }
    }

    private void updateCurrentEditingLine(@Nullable String newSpeaker, @Nullable String newText) {
        if (this.selectedLineIndex < 0 || this.selectedLineIndex >= this.editingLines.size()) {
            return;
        }
        LineData cur = this.editingLines.get(this.selectedLineIndex);
        String sp = newSpeaker != null ? newSpeaker : cur.speaker();
        String tx = newText != null ? newText : cur.text();
        this.editingLines.set(this.selectedLineIndex, new LineData(sp, tx));
        this.dirty = true;
    }

    private int entryListX() {
        return leftX + 10;
    }

    private int entryListY() {
        return leftY + 48;
    }

    private int entryListW() {
        return leftW - 28;
    }

    private int entryListH() {
        return Math.max(60, leftY + leftH - 10 - entryListY());
    }

    private int lineListX() {
        return rightX + 10;
    }

    private int lineListY() {
        return rightY + 42;
    }

    private int lineListW() {
        return rightW - 28;
    }

    private int lineListH() {
        return Math.max(68, rightH - 160);
    }

    private int editorTopY() {
        return lineListY() + lineListH() + 6;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.renderBackground(context, mouseX, mouseY, delta);
        EncyclopediaTheme.drawBookOuterFrame(context, winX, winY, winW, winH);
        renderTopBar(context, mouseX, mouseY);

        EncyclopediaTheme.drawParchmentPage(context, leftX, leftY, leftW, leftH);
        EncyclopediaTheme.drawBookSpine(context, spineX, leftY, leftH);
        EncyclopediaTheme.drawParchmentPage(context, rightX, rightY, rightW, rightH);

        renderLeftPage(context, mouseX, mouseY, delta);
        renderRightPage(context, mouseX, mouseY, delta);

        EncyclopediaTheme.drawCenteredScaledText(
                context,
                this.textRenderer,
                "Elige una entrada, edita cada línea abajo y pica Guardar para actualizar story_dialogues.json",
                winX + winW / 2.0F,
                winY + winH - 12.5F,
                0.80F,
                EncyclopediaTheme.CREAM_SECONDARY,
                false
        );
    }

    private void renderTopBar(DrawContext context, int mouseX, int mouseY) {
        context.drawText(
                this.textRenderer,
                "Editor de Diálogos (Admin Creativo)",
                winX + 14,
                winY + 10,
                EncyclopediaTheme.GOLD_BRIGHT,
                false
        );

        boolean hoverBack = isOver(mouseX, mouseY, backBtnX, backBtnY, backBtnW, backBtnH);
        EncyclopediaTheme.drawMinecraftButton(context, backBtnX, backBtnY, backBtnW, backBtnH, hoverBack, EncyclopediaTheme.ButtonStyle.WOOD);
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, "<- Panel",
                backBtnX + backBtnW / 2.0F, backBtnY + 4.5F, 0.85F,
                hoverBack ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_PRIMARY, false
        );

        boolean hoverClose = isOver(mouseX, mouseY, closeBtnX, closeBtnY, closeBtnW, closeBtnH);
        EncyclopediaTheme.drawMinecraftButton(context, closeBtnX, closeBtnY, closeBtnW, closeBtnH, hoverClose, EncyclopediaTheme.ButtonStyle.WOOD);
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, "× Cerrar",
                closeBtnX + closeBtnW / 2.0F, closeBtnY + 4.5F, 0.85F,
                hoverClose ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_PRIMARY, false
        );
    }

    private void renderLeftPage(DrawContext context, int mouseX, int mouseY, float delta) {
        int px = leftX + 10;
        int py = leftY + 8;
        int pw = leftW - 20;

        List<CategoryTab> tabs = buildCategoryTabs(px, py, pw);
        for (CategoryTab tab : tabs) {
            boolean active = tab.cat().equals(this.selectedCategory);
            boolean hover = isOver(mouseX, mouseY, tab.x(), tab.y(), tab.w(), tab.h());
            EncyclopediaTheme.ButtonStyle style = active ? EncyclopediaTheme.ButtonStyle.SCARLET_GOLD : EncyclopediaTheme.ButtonStyle.PARCHMENT;
            EncyclopediaTheme.drawMinecraftButton(context, tab.x(), tab.y(), tab.w(), tab.h(), hover, style);
            int col = active
                    ? EncyclopediaTheme.GOLD_BRIGHT
                    : (hover ? EncyclopediaTheme.INK_SCARLET : EncyclopediaTheme.INK_TITLE);
            EncyclopediaTheme.drawCenteredScaledText(
                    context, this.textRenderer, tab.label(),
                    tab.x() + tab.w() / 2.0F, tab.y() + 4.5F, 0.80F, col, false
            );
        }

        int searchY = py + 20;
        int searchH = 16;
        boolean searchFocus = this.searchField != null && this.searchField.isFocused();
        context.fill(px, searchY, px + pw, searchY + searchH, searchFocus ? 0xFFF7EBD2 : 0xFFEBDCB9);
        context.drawBorder(px, searchY, pw, searchH, searchFocus ? EncyclopediaTheme.SCARLET_MAIN : EncyclopediaTheme.PARCHMENT_BORDER);
        if (this.searchField != null) {
            this.searchField.render(context, mouseX, mouseY, delta);
        }

        int listX = entryListX();
        int listY = entryListY();
        int listW = entryListW();
        int listH = entryListH();
        int totalH = Math.max(0, this.filteredEntries.size() * ENTRY_ROW_PITCH - ENTRY_ROW_GAP);
        this.entryMaxScroll = Math.max(0, totalH - listH);
        this.entryScroll = MathHelper.clamp(this.entryScroll, 0, this.entryMaxScroll);

        context.enableScissor(listX, listY, listX + listW, listY + listH);
        try {
            for (int i = 0; i < this.filteredEntries.size(); i++) {
                EntryData e = this.filteredEntries.get(i);
                int ry = listY + i * ENTRY_ROW_PITCH - this.entryScroll;
                if (ry + ENTRY_ROW_H < listY || ry > listY + listH) {
                    continue;
                }
                boolean selected = e.id().equals(this.selectedEntryId);
                boolean hover = mouseX >= listX && mouseX < listX + listW
                        && mouseY >= Math.max(listY, ry) && mouseY < Math.min(listY + listH, ry + ENTRY_ROW_H);
                EncyclopediaTheme.drawParchmentCard(context, listX, ry, listW, ENTRY_ROW_H, hover, selected);
                if (e.customized() && !selected) {
                    context.fill(listX + 1, ry + 1, listX + 3, ry + ENTRY_ROW_H - 1, EncyclopediaTheme.EMERALD_MAIN);
                }
                String title = trimToWidth(e.title(), Math.round((listW - 10) / 0.82F));
                int tColor = selected ? EncyclopediaTheme.INK_SCARLET : EncyclopediaTheme.INK_TITLE;
                EncyclopediaTheme.drawScaledText(context, this.textRenderer, title, listX + 6.0F, ry + 3.5F, 0.82F, tColor, false);

                String meta = categoryLabel(e.category()) + " · " + e.lines().size() + " líneas"
                        + (e.customized() ? " · Editado" : "");
                int mColor = e.customized() ? EncyclopediaTheme.EMERALD_DARK : EncyclopediaTheme.INK_MUTED;
                EncyclopediaTheme.drawScaledText(context, this.textRenderer, meta, listX + 6.0F, ry + 13.5F, 0.72F, mColor, false);
            }
        } finally {
            context.disableScissor();
        }

        EncyclopediaTheme.drawParchmentScrollbar(
                context, listX + listW + 3, listY, listH, this.entryScroll, this.entryMaxScroll, listH
        );
    }

    private void renderRightPage(DrawContext context, int mouseX, int mouseY, float delta) {
        int rpx = rightX + 10;
        int rpy = rightY + 8;
        int rpw = rightW - 20;

        EntryData selected = findEntryById(this.selectedEntryId);
        if (selected == null) {
            context.drawText(this.textRenderer, "Sin entrada seleccionada", rpx, rpy + 12, EncyclopediaTheme.INK_MUTED, false);
            return;
        }

        String headerTitle = trimToWidth(selected.title() + (selected.customized() ? " [Editado]" : ""), Math.round(rpw / 0.90F));
        EncyclopediaTheme.drawScaledText(
                context, this.textRenderer, headerTitle, rpx, rpy + 1.0F, 0.90F, EncyclopediaTheme.INK_TITLE, false
        );

        int actY = rpy + 14;
        int actH = 16;
        int gap = 4;
        int btnW = (rpw - gap * 2) / 3;
        drawActionButton(context, rpx, actY, btnW, actH, "Probar", EncyclopediaTheme.ButtonStyle.PARCHMENT, mouseX, mouseY);
        drawActionButton(context, rpx + btnW + gap, actY, btnW, actH, "Restaurar", EncyclopediaTheme.ButtonStyle.SCARLET_GOLD, mouseX, mouseY);
        drawActionButton(context, rpx + (btnW + gap) * 2, actY, rpw - (btnW + gap) * 2, actH, "Recargar", EncyclopediaTheme.ButtonStyle.WOOD, mouseX, mouseY);

        int lX = lineListX();
        int lY = lineListY();
        int lW = lineListW();
        int lH = lineListH();
        int totalH = Math.max(0, this.editingLines.size() * LINE_ROW_PITCH - LINE_ROW_GAP);
        this.lineMaxScroll = Math.max(0, totalH - lH);
        this.lineScroll = MathHelper.clamp(this.lineScroll, 0, this.lineMaxScroll);

        context.enableScissor(lX, lY, lX + lW, lY + lH);
        try {
            for (int i = 0; i < this.editingLines.size(); i++) {
                LineData line = this.editingLines.get(i);
                int ry = lY + i * LINE_ROW_PITCH - this.lineScroll;
                if (ry + LINE_ROW_H < lY || ry > lY + lH) {
                    continue;
                }
                boolean isSel = (i == this.selectedLineIndex);
                boolean hover = mouseX >= lX && mouseX < lX + lW
                        && mouseY >= Math.max(lY, ry) && mouseY < Math.min(lY + lH, ry + LINE_ROW_H);
                EncyclopediaTheme.drawParchmentCard(context, lX, ry, lW, LINE_ROW_H, hover, isSel);

                int ctrlAreaW = 54;
                String topLbl = "#" + (i + 1) + " · " + line.speaker();
                EncyclopediaTheme.drawScaledText(
                        context, this.textRenderer, trimToWidth(topLbl, Math.round((lW - ctrlAreaW - 8) / 0.80F)),
                        lX + 5.0F, ry + 3.0F, 0.80F,
                        isSel ? EncyclopediaTheme.INK_SCARLET : EncyclopediaTheme.INK_TITLE, false
                );
                String bodySnippet = trimToWidth(line.text(), Math.round((lW - ctrlAreaW - 8) / 0.74F));
                EncyclopediaTheme.drawScaledText(
                        context, this.textRenderer, bodySnippet,
                        lX + 5.0F, ry + 13.0F, 0.74F, EncyclopediaTheme.INK_BODY, false
                );

                int bx = lX + lW - 50;
                int by = ry + 5;
                drawMiniBtn(context, bx, by, "↑", mouseX, mouseY, i > 0, false);
                drawMiniBtn(context, bx + 16, by, "↓", mouseX, mouseY, i + 1 < this.editingLines.size(), false);
                drawMiniBtn(context, bx + 32, by, "×", mouseX, mouseY, this.editingLines.size() > 1, true);
            }
        } finally {
            context.disableScissor();
        }
        EncyclopediaTheme.drawParchmentScrollbar(
                context, lX + lW + 3, lY, lH, this.lineScroll, this.lineMaxScroll, lH
        );

        int edY = editorTopY();
        context.fill(rpx, edY - 3, rpx + rpw, edY - 2, EncyclopediaTheme.PARCHMENT_RULE);

        // Fila 1: NPC emisor + selector rápido
        boolean spFocus = this.speakerField != null && this.speakerField.isFocused();
        int spBoxW = Math.max(60, rpw - 82);
        EncyclopediaTheme.drawScaledText(context, this.textRenderer, "NPC:", rpx + 2.0F, edY + 5.0F, 0.82F, EncyclopediaTheme.INK_TITLE, false);
        context.fill(rpx + 26, edY, rpx + 26 + spBoxW, edY + 16, spFocus ? 0xFFF7EBD2 : 0xFFEBDCB9);
        context.drawBorder(rpx + 26, edY, spBoxW, 16, spFocus ? EncyclopediaTheme.SCARLET_MAIN : EncyclopediaTheme.PARCHMENT_BORDER);
        if (this.speakerField != null) {
            this.speakerField.render(context, mouseX, mouseY, delta);
        }
        int cycleBtnX = rpx + rpw - 52;
        drawActionButton(context, cycleBtnX, edY, 52, 16, "NPC >", EncyclopediaTheme.ButtonStyle.PARCHMENT, mouseX, mouseY);

        // Fila 2: Campo editable de texto de línea
        boolean txtFocus = this.lineTextField != null && this.lineTextField.isFocused();
        int txtY = edY + 20;
        context.fill(rpx, txtY, rpx + rpw, txtY + 16, txtFocus ? 0xFFF7EBD2 : 0xFFEBDCB9);
        context.drawBorder(rpx, txtY, rpw, 16, txtFocus ? EncyclopediaTheme.SCARLET_MAIN : EncyclopediaTheme.PARCHMENT_BORDER);
        if (this.lineTextField != null) {
            this.lineTextField.render(context, mouseX, mouseY, delta);
        }

        // Fila 3: Vista previa completa envuelta en varias líneas
        int prevY = edY + 40;
        int prevH = 38;
        context.fill(rpx, prevY, rpx + rpw, prevY + prevH, 0xFFE6D4B2);
        context.drawBorder(rpx, prevY, rpw, prevH, EncyclopediaTheme.PARCHMENT_BORDER);
        String rawLine = this.lineTextField != null ? this.lineTextField.getText() : "";
        int wrapW = Math.max(60, Math.round((rpw - 10) / 0.78F));
        List<OrderedText> wrapped = this.textRenderer.wrapLines(Text.literal(rawLine), wrapW);
        int wy = prevY + 4;
        for (int li = 0; li < Math.min(4, wrapped.size()); li++) {
            context.getMatrices().push();
            context.getMatrices().translate(rpx + 5.0F, (float) wy, 0.0F);
            context.getMatrices().scale(0.78F, 0.78F, 1.0F);
            context.drawText(this.textRenderer, wrapped.get(li), 0, 0, EncyclopediaTheme.INK_BODY, false);
            context.getMatrices().pop();
            wy += 8;
        }

        // Fila 4: Botones inferiores [+ Línea], [Guardar] y estado
        int botY = rightY + rightH - 22;
        drawActionButton(context, rpx, botY, 62, 18, "+ Línea", EncyclopediaTheme.ButtonStyle.WOOD, mouseX, mouseY);
        drawActionButton(context, rpx + 66, botY, 68, 18, "Guardar", EncyclopediaTheme.ButtonStyle.EMERALD, mouseX, mouseY);

        String stText = this.dirty ? "Cambios sin guardar" : this.statusMessage;
        if (stText != null && !stText.isEmpty()) {
            int stX = rpx + 140;
            int maxStW = Math.max(40, rpx + rpw - stX);
            int stColor = this.dirty ? EncyclopediaTheme.INK_SCARLET : EncyclopediaTheme.EMERALD_DARK;
            String trimmedSt = trimToWidth(stText, Math.round(maxStW / 0.76F));
            EncyclopediaTheme.drawScaledText(context, this.textRenderer, trimmedSt, stX, botY + 5.5F, 0.76F, stColor, false);
        }
    }

    private void drawActionButton(
            DrawContext context, int x, int y, int w, int h, String label,
            EncyclopediaTheme.ButtonStyle style, int mouseX, int mouseY
    ) {
        boolean hover = isOver(mouseX, mouseY, x, y, w, h);
        EncyclopediaTheme.drawMinecraftButton(context, x, y, w, h, hover, style);
        boolean lightBg = style == EncyclopediaTheme.ButtonStyle.PARCHMENT;
        int col = lightBg
                ? (hover ? EncyclopediaTheme.INK_SCARLET : EncyclopediaTheme.INK_TITLE)
                : (hover ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_PRIMARY);
        EncyclopediaTheme.drawCenteredScaledText(
                context, this.textRenderer, label, x + w / 2.0F, y + (h - 7.0F) / 2.0F, 0.80F, col, false
        );
    }

    private void drawMiniBtn(
            DrawContext context, int x, int y, String label,
            int mouseX, int mouseY, boolean enabled, boolean danger
    ) {
        boolean hover = enabled && isOver(mouseX, mouseY, x, y, 14, 14);
        int bg = !enabled ? 0xFFD9C7A6 : (hover ? (danger ? 0xFF9E2A2B : 0xFF8B633A) : 0xFF4A311F);
        int txtCol = !enabled ? EncyclopediaTheme.INK_MUTED : (hover ? EncyclopediaTheme.GOLD_BRIGHT : EncyclopediaTheme.CREAM_PRIMARY);
        context.fill(x, y, x + 14, y + 14, bg);
        context.drawBorder(x, y, 14, 14, EncyclopediaTheme.PARCHMENT_BORDER);
        EncyclopediaTheme.drawCenteredScaledText(context, this.textRenderer, label, x + 7.0F, y + 3.5F, 0.80F, txtCol, false);
    }

    private String trimToWidth(String raw, int maxPx) {
        if (raw == null) return "";
        if (this.textRenderer.getWidth(raw) <= maxPx) {
            return raw;
        }
        String trimmed = this.textRenderer.trimToWidth(raw, Math.max(8, maxPx - 8));
        return trimmed + "...";
    }

    private static String categoryLabel(String cat) {
        return switch (cat) {
            case StoryDialogueRegistry.CAT_STORY -> "Historia";
            case StoryDialogueRegistry.CAT_NPCS -> "NPC";
            case StoryDialogueRegistry.CAT_TIPS -> "Consejo";
            default -> cat;
        };
    }

    private List<CategoryTab> buildCategoryTabs(int px, int py, int pw) {
        int gap = 3;
        int w = (pw - gap * 3) / 4;
        return List.of(
                new CategoryTab(px, py, w, 16, "", "Todos"),
                new CategoryTab(px + w + gap, py, w, 16, StoryDialogueRegistry.CAT_STORY, "Historia"),
                new CategoryTab(px + (w + gap) * 2, py, w, 16, StoryDialogueRegistry.CAT_NPCS, "NPCs"),
                new CategoryTab(px + (w + gap) * 3, py, pw - (w + gap) * 3, 16, StoryDialogueRegistry.CAT_TIPS, "Consejos")
        );
    }

    private void playClick() {
        if (this.client != null) {
            this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        }
    }

    private void setExclusiveFocus(@Nullable TextFieldWidget target) {
        if (this.searchField != null) this.searchField.setFocused(target == this.searchField);
        if (this.speakerField != null) this.speakerField.setFocused(target == this.speakerField);
        if (this.lineTextField != null) this.lineTextField.setFocused(target == this.lineTextField);
        this.setFocused(target);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        if (isOver(mouseX, mouseY, closeBtnX, closeBtnY, closeBtnW, closeBtnH)) {
            playClick();
            this.close();
            return true;
        }
        if (isOver(mouseX, mouseY, backBtnX, backBtnY, backBtnW, backBtnH)) {
            playClick();
            if (this.client != null) {
                this.client.setScreen(new StoryObjectiveScreen());
            }
            return true;
        }

        int px = leftX + 10;
        int py = leftY + 8;
        int pw = leftW - 20;
        for (CategoryTab tab : buildCategoryTabs(px, py, pw)) {
            if (isOver(mouseX, mouseY, tab.x(), tab.y(), tab.w(), tab.h())) {
                playClick();
                this.selectedCategory = tab.cat();
                this.entryScroll = 0;
                refreshFilteredEntries(false);
                return true;
            }
        }

        int searchY = py + 20;
        if (isOver(mouseX, mouseY, px, searchY, pw, 16)) {
            setExclusiveFocus(this.searchField);
            return super.mouseClicked(mouseX, mouseY, button);
        }

        int lX = entryListX();
        int lY = entryListY();
        int lW = entryListW();
        int lH = entryListH();
        if (isOver(mouseX, mouseY, lX, lY, lW, lH)) {
            setExclusiveFocus(null);
            double relY = mouseY - lY + this.entryScroll;
            int idx = (int) Math.floor(relY / ENTRY_ROW_PITCH);
            double inRowY = relY - idx * (double) ENTRY_ROW_PITCH;
            if (idx >= 0 && idx < this.filteredEntries.size() && inRowY < ENTRY_ROW_H) {
                playClick();
                selectEntry(this.filteredEntries.get(idx));
                return true;
            }
        }

        if (this.selectedEntryId != null) {
            int rpx = rightX + 10;
            int rpy = rightY + 8;
            int rpw = rightW - 20;
            int actY = rpy + 14;
            int gap = 4;
            int btnW = (rpw - gap * 2) / 3;

            if (isOver(mouseX, mouseY, rpx, actY, btnW, 16)) {
                playClick();
                ClientPlayNetworking.send(new StoryDialogueAdminPayload(
                        StoryDialogueAdminPayload.ACTION_PREVIEW_ENTRY,
                        this.selectedEntryId,
                        List.copyOf(this.editingLines)
                ));
                return true;
            }
            if (isOver(mouseX, mouseY, rpx + btnW + gap, actY, btnW, 16)) {
                playClick();
                ClientPlayNetworking.send(new StoryDialogueAdminPayload(
                        StoryDialogueAdminPayload.ACTION_RESET_ENTRY,
                        this.selectedEntryId,
                        List.of()
                ));
                return true;
            }
            if (isOver(mouseX, mouseY, rpx + (btnW + gap) * 2, actY, rpw - (btnW + gap) * 2, 16)) {
                playClick();
                ClientPlayNetworking.send(new StoryDialogueAdminPayload(
                        StoryDialogueAdminPayload.ACTION_RELOAD_FROM_DISK,
                        this.selectedEntryId,
                        List.of()
                ));
                return true;
            }

            int llX = lineListX();
            int llY = lineListY();
            int llW = lineListW();
            int llH = lineListH();
            if (isOver(mouseX, mouseY, llX, llY, llW, llH)) {
                setExclusiveFocus(null);
                double relY = mouseY - llY + this.lineScroll;
                int idx = (int) Math.floor(relY / LINE_ROW_PITCH);
                double inRowY = relY - idx * (double) LINE_ROW_PITCH;
                if (idx >= 0 && idx < this.editingLines.size() && inRowY < LINE_ROW_H) {
                    int ry = llY + idx * LINE_ROW_PITCH - this.lineScroll;
                    int bx = llX + llW - 50;
                    int by = ry + 5;
                    if (idx > 0 && isOver(mouseX, mouseY, bx, by, 14, 14)) {
                        playClick();
                        swapLines(idx, idx - 1);
                        this.selectedLineIndex = idx - 1;
                        syncLineTextFields();
                        return true;
                    }
                    if (idx + 1 < this.editingLines.size() && isOver(mouseX, mouseY, bx + 16, by, 14, 14)) {
                        playClick();
                        swapLines(idx, idx + 1);
                        this.selectedLineIndex = idx + 1;
                        syncLineTextFields();
                        return true;
                    }
                    if (this.editingLines.size() > 1 && isOver(mouseX, mouseY, bx + 32, by, 14, 14)) {
                        playClick();
                        this.editingLines.remove(idx);
                        this.selectedLineIndex = MathHelper.clamp(this.selectedLineIndex, 0, this.editingLines.size() - 1);
                        this.dirty = true;
                        syncLineTextFields();
                        return true;
                    }
                    playClick();
                    this.selectedLineIndex = idx;
                    syncLineTextFields();
                    return true;
                }
            }

            int edY = editorTopY();
            int spBoxW = Math.max(60, rpw - 82);
            if (isOver(mouseX, mouseY, rpx + 26, edY, spBoxW, 16)) {
                setExclusiveFocus(this.speakerField);
                return super.mouseClicked(mouseX, mouseY, button);
            }
            if (isOver(mouseX, mouseY, rpx + rpw - 52, edY, 52, 16)) {
                playClick();
                cycleCurrentSpeaker();
                return true;
            }
            if (isOver(mouseX, mouseY, rpx, edY + 20, rpw, 16)) {
                setExclusiveFocus(this.lineTextField);
                return super.mouseClicked(mouseX, mouseY, button);
            }

            int botY = rightY + rightH - 22;
            if (isOver(mouseX, mouseY, rpx, botY, 62, 18)) {
                playClick();
                String sp = (!this.editingLines.isEmpty() && this.selectedLineIndex >= 0 && this.selectedLineIndex < this.editingLines.size())
                        ? this.editingLines.get(this.selectedLineIndex).speaker()
                        : "Pibble";
                this.editingLines.add(new LineData(sp, "Nueva línea de diálogo"));
                this.selectedLineIndex = this.editingLines.size() - 1;
                this.dirty = true;
                syncLineTextFields();
                return true;
            }
            if (isOver(mouseX, mouseY, rpx + 66, botY, 68, 18)) {
                playClick();
                ClientPlayNetworking.send(new StoryDialogueAdminPayload(
                        StoryDialogueAdminPayload.ACTION_SAVE_ENTRY,
                        this.selectedEntryId,
                        List.copyOf(this.editingLines)
                ));
                return true;
            }
        }

        setExclusiveFocus(null);
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void swapLines(int a, int b) {
        LineData tmp = this.editingLines.get(a);
        this.editingLines.set(a, this.editingLines.get(b));
        this.editingLines.set(b, tmp);
        this.dirty = true;
    }

    private void cycleCurrentSpeaker() {
        if (this.selectedLineIndex < 0 || this.selectedLineIndex >= this.editingLines.size()) {
            return;
        }
        String cur = this.editingLines.get(this.selectedLineIndex).speaker();
        int nextIdx = 0;
        for (int i = 0; i < PRESET_SPEAKERS.size(); i++) {
            if (PRESET_SPEAKERS.get(i).equalsIgnoreCase(cur)) {
                nextIdx = (i + 1) % PRESET_SPEAKERS.size();
                break;
            }
        }
        String next = PRESET_SPEAKERS.get(nextIdx);
        updateCurrentEditingLine(next, null);
        this.suppressFieldCallbacks = true;
        try {
            if (this.speakerField != null) {
                this.speakerField.setText(next);
            }
        } finally {
            this.suppressFieldCallbacks = false;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (isOver(mouseX, mouseY, leftX, leftY, leftW, leftH)) {
            this.entryScroll = MathHelper.clamp(
                    this.entryScroll - (int) Math.round(verticalAmount * ENTRY_ROW_PITCH),
                    0,
                    this.entryMaxScroll
            );
            return true;
        }
        if (isOver(mouseX, mouseY, lineListX(), lineListY(), lineListW(), lineListH())) {
            this.lineScroll = MathHelper.clamp(
                    this.lineScroll - (int) Math.round(verticalAmount * LINE_ROW_PITCH),
                    0,
                    this.lineMaxScroll
            );
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            this.close();
            return true;
        }
        if ((this.searchField != null && this.searchField.isFocused())
                || (this.speakerField != null && this.speakerField.isFocused())
                || (this.lineTextField != null && this.lineTextField.isFocused())) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private static boolean isOver(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private record CategoryTab(int x, int y, int w, int h, String cat, String label) {
    }
}
