package pruebano1.modid.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme.ButtonStyle;
import pruebano1.modid.network.DeathMuralOpenPayload;
import pruebano1.modid.world.DeathMuralState;

/** Interfaz gráfica y superposición en cliente. */
public class DeathMuralScreen extends Screen {

    private final DeathMuralOpenPayload data;
    private int scrollOffset = 0;
    private int bossScrollOffset = 0;
    private int lastRightX = 0;

    private int guiX;
    private int guiY;
    private int guiW;
    private int guiH;
    private int closeBtnX;
    private int closeBtnY;

    public DeathMuralScreen(DeathMuralOpenPayload data) {
        super(Text.literal("Mural de Muertes"));
        this.data = data;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    protected void init() {
        this.guiW = Math.min(480, this.width - 24);
        this.guiH = Math.min(286, this.height - 20);
        this.guiX = (this.width - this.guiW) / 2;
        this.guiY = (this.height - this.guiH) / 2;
        this.closeBtnX = this.guiX + this.guiW - 60;
        this.closeBtnY = this.guiY + 19;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fillGradient(0, 0, this.width, this.height, 0xCC120A06, 0xE60B0604);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        EncyclopediaTheme.drawBookOuterFrame(context, guiX, guiY, guiW, guiH);

        int innerX = guiX + 10;
        int innerY = guiY + 10;
        int innerW = guiW - 20;
        int innerH = guiH - 20;

        int leftW = (innerW * 55) / 100;
        int spineX = innerX + leftW + 4;
        int rightX = spineX + 6;
        int rightW = innerX + innerW - rightX;
        this.lastRightX = rightX;

        EncyclopediaTheme.drawParchmentPage(context, innerX, innerY, leftW, innerH);
        EncyclopediaTheme.drawParchmentPage(context, rightX, innerY, rightW, innerH);
        EncyclopediaTheme.drawBookSpine(context, spineX, innerY, innerH);

        // Encabezado izquierdo directo en tinta sobre el pergamino
        context.drawText(textRenderer, "Papeados", innerX + 14, innerY + 13, EncyclopediaTheme.INK_TITLE, false);
        String groupLabel = "Los MoMos";
        context.drawText(textRenderer, groupLabel, innerX + leftW - 14 - textRenderer.getWidth(groupLabel), innerY + 13, EncyclopediaTheme.INK_MUTED, false);
        context.fill(innerX + 12, innerY + 25, innerX + leftW - 12, innerY + 26, EncyclopediaTheme.SCARLET_MAIN);

        // Ranking limpio de una línea por jugador, sin causa debajo del nombre
        int listY = innerY + 34;
        int rowH = 21;
        int maxRows = Math.max(1, (innerH - 52) / rowH);
        int maxScroll = Math.max(0, data.players().size() - maxRows);
        scrollOffset = MathHelper.clamp(scrollOffset, 0, maxScroll);

        if (data.players().isEmpty()) {
            context.drawText(textRenderer, "Sin registros todavía", innerX + 14, listY + 6, EncyclopediaTheme.INK_MUTED, false);
        } else {
            for (int i = 0; i < maxRows && (scrollOffset + i) < data.players().size(); i++) {
                int rank = scrollOffset + i + 1;
                DeathMuralOpenPayload.PlayerDeathEntry entry = data.players().get(scrollOffset + i);
                int ry = listY + i * rowH;
                boolean isLeader = rank == 1 && entry.deaths() > 0;

                if (isLeader) {
                    context.fill(innerX + 12, ry + 1, innerX + leftW - 12, ry + rowH - 2, 0x209E1620);
                }

                int rowColor = isLeader ? EncyclopediaTheme.INK_SCARLET : EncyclopediaTheme.INK_TITLE;
                int countColor = isLeader ? EncyclopediaTheme.INK_SCARLET : EncyclopediaTheme.INK_BODY;
                String countText = String.valueOf(entry.deaths());
                int countW = textRenderer.getWidth(countText);
                String nameText = textRenderer.trimToWidth(rank + ". " + entry.name(), leftW - 38 - countW);

                context.drawText(textRenderer, nameText, innerX + 14, ry + 5, rowColor, false);
                context.drawText(textRenderer, countText, innerX + leftW - 14 - countW, ry + 5, countColor, false);
                context.fill(innerX + 12, ry + rowH - 1, innerX + leftW - 12, ry + rowH, EncyclopediaTheme.PARCHMENT_AGED);
            }
        }

        if (data.players().size() > maxRows) {
            context.drawText(textRenderer, "Desplazar con rueda", innerX + 14, innerY + innerH - 14, EncyclopediaTheme.INK_MUTED, false);
        }

        // Encabezado derecho + Botón Cerrar
        context.drawText(textRenderer, "Bajas", rightX + 12, innerY + 13, EncyclopediaTheme.INK_TITLE, false);
        boolean closeHov = mouseX >= closeBtnX && mouseX <= closeBtnX + 44 && mouseY >= closeBtnY && mouseY <= closeBtnY + 14;
        EncyclopediaTheme.drawMinecraftButton(context, closeBtnX, closeBtnY, 44, 14, closeHov, ButtonStyle.WOOD);
        context.drawTextWithShadow(textRenderer, "Cerrar", closeBtnX + (44 - textRenderer.getWidth("Cerrar")) / 2, closeBtnY + 3, EncyclopediaTheme.CREAM_PRIMARY);
        context.fill(rightX + 12, innerY + 25, rightX + rightW - 12, innerY + 26, EncyclopediaTheme.PARCHMENT_RULE);

        // Lista limpia por jefe / Antis / Mundo+
        int maxKills = 1;
        for (DeathMuralOpenPayload.BossKillEntry b : data.bosses()) {
            if (b.kills() > maxKills) {
                maxKills = b.kills();
            }
        }
        int bossListTop = innerY + 32;
        int bossListBottom = innerY + innerH - 20;
        int bossRowH = 19;
        int maxBossRows = Math.max(1, (bossListBottom - bossListTop) / bossRowH);
        int maxBossScroll = Math.max(0, data.bosses().size() - maxBossRows);
        bossScrollOffset = MathHelper.clamp(bossScrollOffset, 0, maxBossScroll);

        int barW = maxBossScroll > 0 ? (rightW - 30) : (rightW - 24);
        int textRightEdge = maxBossScroll > 0 ? (rightX + rightW - 16) : (rightX + rightW - 12);
        int maxLabelWidth = Math.max(30, textRightEdge - (rightX + 12));
        if (maxBossScroll > 0) {
            EncyclopediaTheme.drawParchmentScrollbar(
                    context,
                    rightX + rightW - 10,
                    bossListTop,
                    bossListBottom - bossListTop,
                    bossScrollOffset,
                    maxBossScroll,
                    maxBossRows
            );
        }

        for (int i = 0; i < maxBossRows && (bossScrollOffset + i) < data.bosses().size(); i++) {
            DeathMuralOpenPayload.BossKillEntry b = data.bosses().get(bossScrollOffset + i);
            int by = bossListTop + i * bossRowH;
            boolean isAntis = DeathMuralState.BOSS_ANTIS.equals(b.bossId());
            String count = String.valueOf(b.kills());
            int countW = textRenderer.getWidth(count);
            String label = textRenderer.trimToWidth(b.bossName(), Math.max(20, maxLabelWidth - 10 - countW));
            int labelColor = b.kills() > 0
                    ? (isAntis ? 0xFF5E1778 : EncyclopediaTheme.INK_BODY)
                    : EncyclopediaTheme.INK_MUTED;
            int numColor = b.kills() > 0
                    ? (isAntis ? 0xFF7B1FA2 : EncyclopediaTheme.INK_SCARLET)
                    : EncyclopediaTheme.INK_MUTED;
            int barColor = isAntis ? 0xFF8E24AA : EncyclopediaTheme.SCARLET_MAIN;

            context.drawText(textRenderer, label, rightX + 12, by, labelColor, false);
            context.drawText(textRenderer, count, textRightEdge - countW, by, numColor, false);

            int barY = by + 10;
            context.fill(rightX + 12, barY, rightX + 12 + barW, barY + 3, EncyclopediaTheme.PARCHMENT_AGED);
            int filled = b.kills() > 0 ? Math.max(3, Math.round(barW * (b.kills() / (float) maxKills))) : 0;
            if (filled > 0) {
                context.fill(rightX + 12, barY, rightX + 12 + filled, barY + 3, barColor);
            }
        }

        String footer = "Total: " + data.totalDeaths();
        context.drawText(textRenderer, footer, rightX + 12, innerY + innerH - 14, EncyclopediaTheme.INK_MUTED, false);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseX >= this.lastRightX) {
            if (verticalAmount > 0) {
                bossScrollOffset = Math.max(0, bossScrollOffset - 1);
                return true;
            } else if (verticalAmount < 0) {
                bossScrollOffset++;
                return true;
            }
        } else {
            if (verticalAmount > 0) {
                scrollOffset = Math.max(0, scrollOffset - 1);
                return true;
            } else if (verticalAmount < 0) {
                scrollOffset++;
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseX >= closeBtnX && mouseX <= closeBtnX + 44 && mouseY >= closeBtnY && mouseY <= closeBtnY + 14) {
            close();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
