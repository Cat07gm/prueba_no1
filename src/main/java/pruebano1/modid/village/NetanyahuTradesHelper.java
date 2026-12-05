package pruebano1.modid.village;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.MerchantScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;
import pruebano1.modid.ModItem;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;
import pruebano1.modid.world.NetanyahuDungeonMapState;

import java.util.List;
import java.util.Optional;

/** Gestión de estado y lógica del sistema. */
public final class NetanyahuTradesHelper {

    private static final String TAG_STAGE = "NetanyahuStage";
    private static final String TAG_LOCKED_STAGE = "NetanyahuLockedStage";
    private static final int EXPECTED_OFFER_COUNT = 2 + DungeonStage.values().length;

    private NetanyahuTradesHelper() {
    }

    public static void syncOffers(ServerWorld world, VillagerEntity villager, TradeOfferList offers) {
        NetanyahuDungeonMapState mapState = NetanyahuDungeonMapState.get(world.getServer());
        if (mapState == null) {
            return;
        }

        if (!matchesExpectedStructure(offers)) {
            offers.clear();
            offers.add(createEmeraldIsratotemOffer());
            offers.add(createScarletIsratotemOffer());
            for (DungeonStage stage : DungeonStage.values()) {
                if (mapState.isStageUnlocked(stage)) {
                    offers.add(createUnlockedStageOffer(world, villager, mapState, stage));
                } else {
                    offers.add(createLockedStageOffer(stage));
                }
            }
            return;
        }

        DungeonStage[] stages = DungeonStage.values();
        for (int i = 0; i < stages.length; i++) {
            DungeonStage stage = stages[i];
            int slot = 2 + i;
            TradeOffer current = offers.get(slot);
            boolean isPlaceholder = isLockedPlaceholder(current);
            if (mapState.isStageUnlocked(stage)) {
                if (isPlaceholder) {
                    offers.set(slot, createUnlockedStageOffer(world, villager, mapState, stage));
                }
            } else {
                offers.set(slot, createLockedStageOffer(stage));
            }
        }
    }

    public static void onOfferUsed(ServerWorld world, VillagerEntity villager, TradeOffer usedOffer) {
        if (usedOffer == null) {
            return;
        }
        NbtComponent custom = usedOffer.getSellItem().get(DataComponentTypes.CUSTOM_DATA);
        if (custom == null || !custom.contains(TAG_STAGE)) {
            return;
        }
        DungeonStage stage = DungeonStage.byId(custom.copyNbt().getString(TAG_STAGE));
        if (stage == null) {
            return;
        }
        NetanyahuDungeonMapState mapState = NetanyahuDungeonMapState.get(world.getServer());
        if (mapState == null) {
            return;
        }
        if (mapState.onStageMapRedeemed(stage)) {
            TradeOfferList offers = villager.getOffers();
            syncOffers(world, villager, offers);
            if (villager.getCustomer() instanceof ServerPlayerEntity serverPlayer
                    && serverPlayer.currentScreenHandler instanceof MerchantScreenHandler handler) {
                serverPlayer.sendTradeOffers(
                        handler.syncId,
                        offers,
                        villager.getVillagerData().getLevel(),
                        villager.getExperience(),
                        villager.isLeveledMerchant(),
                        villager.canRefreshTrades()
                );
            }
        }
    }

    private static boolean matchesExpectedStructure(TradeOfferList offers) {
        if (offers.size() != EXPECTED_OFFER_COUNT) {
            return false;
        }
        TradeOffer first = offers.get(0);
        return first.getSellItem().isOf(ModItem.ISRATOTEM)
                && first.getOriginalFirstBuyItem().isOf(Items.EMERALD)
                && first.getOriginalFirstBuyItem().getCount() == 48;
    }

    private static boolean isLockedPlaceholder(TradeOffer offer) {
        NbtComponent custom = offer.getSellItem().get(DataComponentTypes.CUSTOM_DATA);
        return custom != null && custom.contains(TAG_LOCKED_STAGE);
    }

    private static TradeOffer createEmeraldIsratotemOffer() {
        return new TradeOffer(
                new TradedItem(Items.EMERALD, 48),
                Optional.of(new TradedItem(Items.DIAMOND, 8)),
                new ItemStack(ModItem.ISRATOTEM, 1),
                3,
                15,
                0.25F
        );
    }

    private static TradeOffer createScarletIsratotemOffer() {
        return new TradeOffer(
                new TradedItem(ModItem.SCARLET_INGOT, 18),
                Optional.of(new TradedItem(Items.GOLD_INGOT, 16)),
                new ItemStack(ModItem.ISRATOTEM, 1),
                3,
                15,
                0.25F
        );
    }

    private static TradeOffer createUnlockedStageOffer(
            ServerWorld world,
            VillagerEntity villager,
            NetanyahuDungeonMapState mapState,
            DungeonStage stage
    ) {
        ItemStack mapStack = mapState.createOrGetDungeonMap(world, villager.getBlockPos(), stage);
        return switch (stage) {
            case ISLA_PENSTEIN -> new TradeOffer(
                    new TradedItem(ModItem.SCARLET_INGOT, 8),
                    Optional.empty(),
                    mapStack,
                    12,
                    15,
                    0.0F
            );
            case CASA_JOSE_TORRES -> new TradeOffer(
                    new TradedItem(ModItem.TOALLA_KOTEX, 8),
                    Optional.empty(),
                    mapStack,
                    12,
                    20,
                    0.0F
            );
            case CASA_BLANCA -> new TradeOffer(
                    new TradedItem(ModItem.ICE_BALL, 8),
                    Optional.empty(),
                    mapStack,
                    12,
                    25,
                    0.0F
            );
            case PALACIO_NACIONAL -> new TradeOffer(
                    new TradedItem(ModItem.DOLAR_ESTADOUNIDENSE, 8),
                    Optional.of(new TradedItem(ModItem.BOLIVAR_VENEZOLANO, 4)),
                    mapStack,
                    12,
                    30,
                    0.0F
            );
            case CISTERNA -> new TradeOffer(
                    new TradedItem(ModItem.BIENESTAR_CARD, 6),
                    Optional.of(new TradedItem(ModItem.CHOCOLATE_DEL_BIENESTAR, 2)),
                    mapStack,
                    12,
                    35,
                    0.0F
            );
            case ANTI_LON_TERRY -> new TradeOffer(
                    new TradedItem(ModItem.ESENCIA_BUSCADORA, 6),
                    Optional.of(new TradedItem(ModItem.RESIDUO_BETITO, 2)),
                    mapStack,
                    12,
                    40,
                    0.0F
            );
        };
    }

    private static TradeOffer createLockedStageOffer(DungeonStage stage) {
        String roman = NetanyahuDungeonMapState.romanStage(stage);
        String prevRoman = stage.previous() != null ? NetanyahuDungeonMapState.romanStage(stage.previous()) : "I";

        TradedItem lockedBuy;
        ItemStack lockedSell = new ItemStack(Items.MAP);
        if (stage == DungeonStage.CASA_JOSE_TORRES) {
            lockedBuy = new TradedItem(Items.BARRIER, 1).withComponents(builder -> builder
                    .add(DataComponentTypes.ITEM_NAME, Text.literal("Señal Interferida · Etapa II").formatted(Formatting.RED))
                    .add(DataComponentTypes.LORE, new LoreComponent(List.of(
                            Text.literal("Activa la Baliza Rastreadora de Terry para limpiar la interferencia.").formatted(Formatting.GRAY)
                    ))));

            lockedSell.set(DataComponentTypes.ITEM_NAME,
                    Text.literal("Mapa Interferido · Etapa II").formatted(Formatting.DARK_GRAY));
            lockedSell.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                    Text.literal("Etapa II").formatted(Formatting.GOLD),
                    Text.literal("Señal bloqueada por el Efecto Terry.").formatted(Formatting.RED),
                    Text.literal("Derrota a Jefri Penstein y activa la Baliza de Terry").formatted(Formatting.GRAY),
                    Text.literal("en campo abierto para descifrar esta carta.").formatted(Formatting.GRAY)
            )));
        } else {
            lockedBuy = new TradedItem(Items.BARRIER, 1).withComponents(builder -> builder
                    .add(DataComponentTypes.ITEM_NAME, Text.literal("Bloqueado · Etapa " + roman).formatted(Formatting.RED))
                    .add(DataComponentTypes.LORE, new LoreComponent(List.of(
                            Text.literal("Canjea primero el mapa de la Etapa " + prevRoman + ".").formatted(Formatting.GRAY)
                    ))));

            lockedSell.set(DataComponentTypes.ITEM_NAME,
                    Text.literal("Mapa Clasificado · Etapa " + roman).formatted(Formatting.DARK_GRAY));
            lockedSell.set(DataComponentTypes.LORE, new LoreComponent(List.of(
                    Text.literal("Etapa " + roman).formatted(Formatting.GOLD),
                    Text.literal("Información y nombre bloqueados.").formatted(Formatting.RED),
                    Text.literal("Canjea el mapa de la Etapa " + prevRoman + " para desbloquear.").formatted(Formatting.GRAY)
            )));
        }
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, lockedSell, nbt -> nbt.putBoolean(TAG_LOCKED_STAGE, true));

        return new TradeOffer(lockedBuy, Optional.empty(), lockedSell, 1, 1, 0, 0.0F);
    }
}
