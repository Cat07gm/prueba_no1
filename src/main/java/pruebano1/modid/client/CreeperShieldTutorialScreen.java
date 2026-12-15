package pruebano1.modid.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.passive.CatEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;
import pruebano1.modid.item.MarijuanaFoodHelper;

/** Mini tutorial visual que explica cómo conseguir los escudos anti-Creeper azul y dorado. */
public class CreeperShieldTutorialScreen extends Screen {

    private static final Identifier PORTAL_BLUE_TEX = Identifier.of(
            Prueba_no1.MOD_ID, "textures/gui/creeper_shield_portal_blue.png"
    );
    private static final Identifier PORTAL_GOLD_TEX = Identifier.of(
            Prueba_no1.MOD_ID, "textures/gui/creeper_shield_portal_gold.png"
    );
    private static final Identifier PANA_BLUE_IMG = Identifier.of(
            Prueba_no1.MOD_ID, "textures/entity/xd_ok_pana.png"
    );
    private static final Identifier PANA_GOLD_IMG = Identifier.of(
            Prueba_no1.MOD_ID, "textures/entity/xd_ok_pana_funk.png"
    );

    private static final ItemStack[] FISH_VARIANTS = new ItemStack[] {
            new ItemStack(Items.COD),
            new ItemStack(Items.SALMON),
            new ItemStack(Items.COOKED_COD),
            new ItemStack(Items.TROPICAL_FISH)
    };

    @Nullable
    private final Screen parentScreen;
    private final ItemStack marijuanaStack = new ItemStack(ModItem.MARIJUANA);
    private final ItemStack mercanciaStack = new ItemStack(ModBlocks.MERCANCIA.asItem(), 3);
    private final ItemStack[] infusedFishVariants;
    private final Vector3f catTranslation = new Vector3f(0.0F, 0.35F, 0.0F);

    @Nullable
    private CatEntity previewCat;
    private boolean attemptedCatCreate = false;
    private int animTicks = 0;

    private int panelX, panelY, panelW, panelH;
    private int closeBtnX, closeBtnY, closeBtnSize = 14;

    @Nullable
    private ItemStack hoveredStack;

    public CreeperShieldTutorialScreen(@Nullable Screen parentScreen) {
        super(Text.literal("Tutorial: Protecciones Anti-Creeper"));
        this.parentScreen = parentScreen;
        this.infusedFishVariants = new ItemStack[FISH_VARIANTS.length];
        for (int i = 0; i < FISH_VARIANTS.length; i++) {
            this.infusedFishVariants[i] = MarijuanaFoodHelper.createInfusedCopy(FISH_VARIANTS[i]);
        }
    }

    @Override
    protected void init() {
        this.panelW = Math.min(324, this.width - 16);
        this.panelH = Math.min(212, this.height - 16);
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;
        this.closeBtnX = this.panelX + this.panelW - this.closeBtnSize - 6;
        this.closeBtnY = this.panelY + 6;
    }

    @Override
    public void tick() {
        this.animTicks++;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parentScreen);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.client != null && this.client.options.inventoryKey.matchesKey(keyCode, scanCode)) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            boolean inClose = mouseX >= this.closeBtnX && mouseX < this.closeBtnX + this.closeBtnSize
                    && mouseY >= this.closeBtnY && mouseY < this.closeBtnY + this.closeBtnSize;
            boolean outsidePanel = mouseX < this.panelX || mouseX >= this.panelX + this.panelW
                    || mouseY < this.panelY || mouseY >= this.panelY + this.panelH;
            if (inClose || outsidePanel) {
                if (this.client != null && inClose) {
                    this.client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                }
                close();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x90000000);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        this.hoveredStack = null;
        renderBackground(context, mouseX, mouseY, delta);

        // Panel principal
        context.fill(panelX + 2, panelY + 2, panelX + panelW + 2, panelY + panelH + 2, 0x66000000);
        context.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xF21A1E26);
        context.drawBorder(panelX, panelY, panelW, panelH, 0xFF727B8B);
        context.drawBorder(panelX + 1, panelY + 1, panelW - 2, panelH - 2, 0xFF2B3240);

        // Cabecera
        context.fill(panelX + 2, panelY + 2, panelX + panelW - 2, panelY + 24, 0xFF232934);
        context.fill(panelX + 2, panelY + 24, panelX + panelW - 2, panelY + 25, 0xFF454E60);
        drawTex(context, PORTAL_BLUE_TEX, panelX + 8, panelY + 4, 20, 18, 20, 18);
        context.drawText(this.textRenderer, "Cómo obtener las protecciones Anti-Creeper", panelX + 33, panelY + 9, 0xFFEAEFF7, false);

        // Botón cerrar [X]
        boolean hoverClose = mouseX >= closeBtnX && mouseX < closeBtnX + closeBtnSize
                && mouseY >= closeBtnY && mouseY < closeBtnY + closeBtnSize;
        context.fill(closeBtnX, closeBtnY, closeBtnX + closeBtnSize, closeBtnY + closeBtnSize, hoverClose ? 0xFF8C2D2D : 0xFF333B4A);
        context.drawBorder(closeBtnX, closeBtnY, closeBtnSize, closeBtnSize, 0xFF7E8796);
        context.drawText(this.textRenderer, "x", closeBtnX + 4, closeBtnY + 2, 0xFFF2F5FA, false);

        int fishIdx = (this.animTicks / 30) % FISH_VARIANTS.length;
        ItemStack baseFish = FISH_VARIANTS[fishIdx];
        ItemStack infusedFish = this.infusedFishVariants[fishIdx];

        int cardX = panelX + 8;
        int cardW = panelW - 16;

        // 1) Paso 1: Crafteo del pescado potenciado (cuadrícula 3x3 visual)
        int step1Y = panelY + 30;
        int step1H = 56;
        drawCard(context, cardX, step1Y, cardW, step1H, 0xFF4B5567);
        context.drawText(this.textRenderer, "1. Craftea un pescado potenciado", cardX + 7, step1Y + 4, 0xFFD9E2EE, false);

        int gridX = cardX + 10;
        int gridY = step1Y + 15;
        int cell = 13;
        for (int gy = 0; gy < 3; gy++) {
            for (int gx = 0; gx < 3; gx++) {
                int sx = gridX + gx * cell;
                int sy = gridY + gy * cell;
                context.fill(sx, sy, sx + cell - 1, sy + cell - 1, 0xFF2D3340);
                context.drawBorder(sx, sy, cell - 1, cell - 1, 0xFF566073);
                ItemStack slotItem = null;
                if ((gx == 1 && (gy == 0 || gy == 2)) || (gy == 1 && (gx == 0 || gx == 2))) {
                    slotItem = this.marijuanaStack;
                } else if (gx == 1 && gy == 1) {
                    slotItem = baseFish;
                }
                if (slotItem != null) {
                    drawMiniScaledItem(context, slotItem, sx + (cell - 1) * 0.5F, sy + (cell - 1) * 0.5F, 0.66F);
                    if (mouseX >= sx && mouseX < sx + cell && mouseY >= sy && mouseY < sy + cell) {
                        this.hoveredStack = slotItem;
                    }
                }
            }
        }
        int arrow1X = gridX + 3 * cell + 5;
        drawArrow(context, arrow1X, step1Y + 33, 14, 0xFF99A4B8);
        drawItemSlot(context, infusedFish, arrow1X + 20, step1Y + 25, null, mouseX, mouseY);
        context.drawText(this.textRenderer, "Pescado en el centro", arrow1X + 46, step1Y + 23, 0xFFB4BFCE, false);
        context.drawText(this.textRenderer, "+ 4 de Marihuana", arrow1X + 46, step1Y + 34, 0xFF8CD97A, false);

        // 2) Escudo Azul (1 uso)
        int step2Y = step1Y + step1H + 6;
        int step2H = 48;
        drawCard(context, cardX, step2Y, cardW, step2H, 0xFF3988DC);
        context.drawText(this.textRenderer, "2. Proteccion Azul (1 uso)", cardX + 7, step2Y + 4, 0xFF69C5FF, false);

        int y2 = step2Y + 19;
        int x2 = cardX + 10;
        drawItemSlot(context, infusedFish, x2, y2, null, mouseX, mouseY);
        drawClickBadge(context, x2 + 23, y2 + 4, 0xFF28588F, 0xFF64B5FF);
        drawArrow(context, x2 + 64, y2 + 9, 12, 0xFF64B5FF);
        drawCatPreviewBox(context, x2 + 80, y2 - 3, 24, 0xFF4F6B8E, delta);
        drawArrow(context, x2 + 108, y2 + 9, 12, 0xFF64B5FF);
        drawMemeBadge(context, PANA_BLUE_IMG, x2 + 124, y2 - 4, 22, 26, "10s", 0xFF64B5FF);
        drawArrow(context, x2 + 150, y2 + 9, 12, 0xFF64B5FF);
        drawTex(context, PORTAL_BLUE_TEX, x2 + 166, y2, 20, 18, 20, 18);
        context.drawText(this.textRenderer, "Vuelve el gato", x2 + 192, y2 + 1, 0xFFB9C6D8, false);
        context.drawText(this.textRenderer, "y da 1 uso", x2 + 192, y2 + 11, 0xFF83D0FF, false);

        // 3) Escudo Dorado (10 usos)
        int step3Y = step2Y + step2H + 6;
        int step3H = 48;
        drawCard(context, cardX, step3Y, cardW, step3H, 0xFFD99E26);
        context.drawText(this.textRenderer, "3. Proteccion Dorada (10 usos)", cardX + 7, step3Y + 4, 0xFFFFCF55, false);

        int y3 = step3Y + 19;
        int x3 = cardX + 10;
        drawItemSlot(context, this.mercanciaStack, x3, y3, "3", mouseX, mouseY);
        drawPlus(context, x3 + 21, y3 + 6, 0xFFFFCF55);
        drawItemSlot(context, infusedFish, x3 + 29, y3, null, mouseX, mouseY);
        drawClickBadge(context, x3 + 50, y3 + 4, 0xFF7D5915, 0xFFFFCF55);
        drawArrow(context, x3 + 91, y3 + 9, 10, 0xFFFFCF55);
        drawCatPreviewBox(context, x3 + 105, y3 - 3, 24, 0xFFB0872D, delta);
        drawArrow(context, x3 + 133, y3 + 9, 10, 0xFFFFCF55);
        drawMemeBadge(context, PANA_GOLD_IMG, x3 + 147, y3 - 3, 24, 24, "25s", 0xFFFFCF55);
        drawArrow(context, x3 + 175, y3 + 9, 10, 0xFFFFCF55);
        drawTex(context, PORTAL_GOLD_TEX, x3 + 189, y3, 20, 18, 20, 18);
        context.drawText(this.textRenderer, "Se va el gato", x3 + 214, y3 + 1, 0xFFD2C7AF, false);
        context.drawText(this.textRenderer, "y da 10 usos", x3 + 214, y3 + 11, 0xFFFFDF73, false);

        // Pie de página
        String footer = "Solo absorbe explosiones de Creeper - Los usos no se acumulan";
        int fw = this.textRenderer.getWidth(footer);
        context.drawText(this.textRenderer, footer, panelX + (panelW - fw) / 2, panelY + panelH - 13, 0xFF8E98A8, false);

        super.render(context, mouseX, mouseY, delta);
        if (this.hoveredStack != null && !this.hoveredStack.isEmpty()) {
            context.drawItemTooltip(this.textRenderer, this.hoveredStack, mouseX, mouseY);
        }
    }

    private void drawCard(DrawContext context, int x, int y, int w, int h, int borderColor) {
        context.fill(x, y, x + w, y + h, 0xFF1F242E);
        context.drawBorder(x, y, w, h, borderColor);
    }

    private void drawItemSlot(DrawContext context, ItemStack stack, int x, int y, @Nullable String countText, int mouseX, int mouseY) {
        context.fill(x, y, x + 18, y + 18, 0xFF2B313C);
        context.drawBorder(x, y, 18, 18, 0xFF6B7484);
        context.drawItem(stack, x + 1, y + 1);
        context.drawStackOverlay(this.textRenderer, stack, x + 1, y + 1, countText);
        if (mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18) {
            this.hoveredStack = stack;
        }
    }

    private void drawMiniScaledItem(DrawContext context, ItemStack stack, float centerX, float centerY, float scale) {
        EncyclopediaTheme.drawScaledItemDirect(context, stack, centerX, centerY, scale);
    }

    private void drawClickBadge(DrawContext context, int x, int y, int bgColor, int borderColor) {
        context.fill(x, y, x + 38, y + 11, bgColor);
        context.drawBorder(x, y, 38, 11, borderColor);
        context.drawText(this.textRenderer, "Clk Der", x + 3, y + 2, 0xFFF2F6FC, false);
    }

    private void drawArrow(DrawContext context, int x, int y, int len, int color) {
        int shaftEnd = x + Math.max(4, len - 3);
        context.fill(x, y, shaftEnd, y + 2, color);
        context.fill(shaftEnd - 2, y - 2, shaftEnd, y + 4, color);
        context.fill(shaftEnd, y - 1, shaftEnd + 2, y + 3, color);
        context.fill(shaftEnd + 2, y, shaftEnd + 3, y + 2, color);
    }

    private void drawPlus(DrawContext context, int x, int y, int color) {
        context.fill(x + 2, y, x + 4, y + 6, color);
        context.fill(x, y + 2, x + 6, y + 4, color);
    }

    private void drawCatPreviewBox(DrawContext context, int x, int y, int size, int borderColor, float delta) {
        context.fill(x, y, x + size, y + size, 0xFF141820);
        context.drawBorder(x, y, size, size, borderColor);
        CatEntity cat = getOrCreatePreviewCat();
        if (cat != null) {
            float yaw = 22.0F + (this.animTicks + delta) * 2.2F;
            EncyclopediaTheme.renderEntityViewport(
                    context,
                    x + 1, y + 1, x + size - 1, y + size - 1,
                    x + size * 0.5F, y + size * 0.56F,
                    18.0F, this.catTranslation, yaw, 8.0F,
                    cat, false, size - 4.0F
            );
        }
    }

    private void drawMemeBadge(DrawContext context, Identifier tex, int x, int y, int w, int h, String label, int borderColor) {
        context.drawTexture(RenderLayer::getGuiTextured, tex, x, y, 0.0F, 0.0F, w, h, w, h, 0xFFFFFFFF);
        context.drawBorder(x, y, w, h, borderColor);
        int lw = this.textRenderer.getWidth(label);
        context.fill(x + w - lw - 2, y + h - 8, x + w, y + h, 0xCC11141A);
        context.drawText(this.textRenderer, label, x + w - lw - 1, y + h - 8, 0xFFFFFFFF, false);
    }

    private void drawTex(DrawContext context, Identifier tex, int x, int y, int w, int h, int tw, int th) {
        context.drawTexture(RenderLayer::getGuiTextured, tex, x, y, 0.0F, 0.0F, w, h, tw, th, 0xFFFFFFFF);
    }

    @Nullable
    private CatEntity getOrCreatePreviewCat() {
        if (this.previewCat != null) {
            return this.previewCat;
        }
        if (this.attemptedCatCreate || this.client == null || this.client.world == null) {
            return null;
        }
        this.attemptedCatCreate = true;
        try {
            Entity created = EntityType.CAT.create(this.client.world, SpawnReason.LOAD);
            if (created instanceof CatEntity cat) {
                this.previewCat = cat;
            }
        } catch (Throwable ignored) {
            this.previewCat = null;
        }
        return this.previewCat;
    }
}
