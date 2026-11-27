package pruebano1.modid.item;

import net.minecraft.util.Rarity;
import pruebano1.modid.client.encyclopedia.EncyclopediaTheme;

/**
 * Define las 4 variantes de Mochila Terry, sus ranuras de almacenamiento,
 * disposición visual en pantalla y estilo de interfaz (Cofre clásico o Lon Terry).
 */
public enum TerryBackpackTier {
    WHITE(
            "terry_backpack_white",
            5, 1, 5,
            Rarity.COMMON,
            false,
            0xFFD8D2C5,
            176, 133,
            44, 20,
            8, 51, 109
    ),
    CYAN(
            "terry_backpack_cyan",
            9, 1, 9,
            Rarity.RARE,
            false,
            0xFF28A3B5,
            176, 133,
            8, 20,
            8, 51, 109
    ),
    PURPLE(
            "terry_backpack_purple",
            14, 2, 7,
            Rarity.EPIC,
            false,
            0xFF8B35D6,
            176, 151,
            26, 20,
            8, 69, 127
    ),
    GOLD(
            "terry_backpack_gold",
            18, 2, 9,
            Rarity.EPIC,
            true,
            EncyclopediaTheme.GOLD_MAIN,
            190, 174,
            15, 30,
            15, 84, 142
    );

    private final String id;
    private final int slotCount;
    private final int rows;
    private final int columns;
    private final Rarity rarity;
    private final boolean lonTerryStyled;
    private final int accentColor;
    private final int backgroundWidth;
    private final int backgroundHeight;
    private final int storageStartX;
    private final int storageStartY;
    private final int playerInvX;
    private final int playerInvY;
    private final int hotbarY;

    TerryBackpackTier(
            String id,
            int slotCount,
            int rows,
            int columns,
            Rarity rarity,
            boolean lonTerryStyled,
            int accentColor,
            int backgroundWidth,
            int backgroundHeight,
            int storageStartX,
            int storageStartY,
            int playerInvX,
            int playerInvY,
            int hotbarY
    ) {
        this.id = id;
        this.slotCount = slotCount;
        this.rows = rows;
        this.columns = columns;
        this.rarity = rarity;
        this.lonTerryStyled = lonTerryStyled;
        this.accentColor = accentColor;
        this.backgroundWidth = backgroundWidth;
        this.backgroundHeight = backgroundHeight;
        this.storageStartX = storageStartX;
        this.storageStartY = storageStartY;
        this.playerInvX = playerInvX;
        this.playerInvY = playerInvY;
        this.hotbarY = hotbarY;
    }

    public String getId() {
        return this.id;
    }

    public int getSlotCount() {
        return this.slotCount;
    }

    public int getRows() {
        return this.rows;
    }

    public int getColumns() {
        return this.columns;
    }

    public Rarity getRarity() {
        return this.rarity;
    }

    public boolean isLonTerryStyled() {
        return this.lonTerryStyled;
    }

    public int getAccentColor() {
        return this.accentColor;
    }

    public int getBackgroundWidth() {
        return this.backgroundWidth;
    }

    public int getBackgroundHeight() {
        return this.backgroundHeight;
    }

    public int getStorageStartX() {
        return this.storageStartX;
    }

    public int getStorageStartY() {
        return this.storageStartY;
    }

    public int getPlayerInvX() {
        return this.playerInvX;
    }

    public int getPlayerInvY() {
        return this.playerInvY;
    }

    public int getHotbarY() {
        return this.hotbarY;
    }

    public static TerryBackpackTier byOrdinal(int ordinal) {
        TerryBackpackTier[] values = values();
        if (ordinal < 0 || ordinal >= values.length) {
            return WHITE;
        }
        return values[ordinal];
    }
}
