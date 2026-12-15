package pruebano1.modid.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.registry.tag.StructureTags;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.Structure;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.world.ModTags;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class RadarEstructurasItem extends Item {

    private static final String MODE_TAG = "RadarMode";
    private static final int MODE_MODERN = 0;
    private static final int MODE_MAZI = 1;
    private static final int MODE_VILLAGE = 2;

    private record MaziVariantSpec(Identifier id, String label) {
    }

    private record MaziRadarHit(String label, BlockPos pos, int dist, String dir) {
    }

    private static final List<MaziVariantSpec> MAZI_VARIANTS = List.of(
            new MaziVariantSpec(Identifier.ofVanilla("pillager_outpost"), "Base Militar Clásica Mazi"),
            new MaziVariantSpec(Identifier.of(Prueba_no1.MOD_ID, "mazi_watchtower_base"), "Torre de Vigilancia Mazi"),
            new MaziVariantSpec(Identifier.of(Prueba_no1.MOD_ID, "mazi_armored_barracks"), "Cuartel Blindado Mazi"),
            new MaziVariantSpec(Identifier.of(Prueba_no1.MOD_ID, "mazi_mercancia_depot"), "Depósito de Mercancía Mazi")
    );

    public RadarEstructurasItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        if (world instanceof ServerWorld sw && user instanceof ServerPlayerEntity player) {
            int mode = getMode(stack);
            if (player.isSneaking()) {
                mode = (mode + 1) % 3;
                setMode(stack, mode);
                player.playSoundToPlayer(SoundEvents.UI_BUTTON_CLICK.value(), SoundCategory.PLAYERS, 0.7F, 1.25F);
                player.sendMessage(Text.literal("Radar ajustado a: " + modeLabel(mode)).formatted(Formatting.AQUA), true);
                return ActionResult.SUCCESS;
            }
            if (sw.getRegistryKey() != World.OVERWORLD) {
                player.sendMessage(Text.literal("Este radar solo escanea estructuras del Overworld.").formatted(Formatting.YELLOW), true);
                return ActionResult.FAIL;
            }
            if (mode == MODE_MAZI) {
                scanAllMaziVariants(sw, player, stack, hand);
                return ActionResult.SUCCESS;
            }
            TagKey<Structure> tag = mode == MODE_VILLAGE ? StructureTags.VILLAGE : ModTags.MODERN_ESTABLISHMENTS;
            BlockPos found = sw.locateStructure(tag, player.getBlockPos(), 4, false);
            player.getItemCooldownManager().set(stack, 160);
            if (found == null) {
                player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 0.75F, 0.75F);
                player.sendMessage(Text.literal("Sin señal de " + modeLabel(mode) + " en ~750 bloques (no se gastó uso).").formatted(Formatting.YELLOW), false);
            } else {
                int dx = found.getX() - player.getBlockX();
                int dz = found.getZ() - player.getBlockZ();
                int dist = (int) Math.round(Math.hypot(dx, dz));
                String dir = cardinal(dx, dz);
                player.playSoundToPlayer(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.85F, 1.3F);
                player.sendMessage(
                        Text.literal("Radar [" + modeLabel(mode) + "]: " + dist + " bloques al " + dir + " (X: " + found.getX() + ", Z: " + found.getZ() + ")")
                                .formatted(Formatting.GREEN),
                        false
                );
                if (!player.isCreative()) {
                    stack.damage(1, player, LivingEntity.getSlotForHand(hand));
                }
            }
        }
        return ActionResult.SUCCESS;
    }

    private static void scanAllMaziVariants(ServerWorld sw, ServerPlayerEntity player, ItemStack stack, Hand hand) {
        BlockPos origin = player.getBlockPos();
        List<MaziRadarHit> hits = new ArrayList<>();
        for (MaziVariantSpec spec : MAZI_VARIANTS) {
            BlockPos found = locateStructureById(sw, spec.id(), origin, 4);
            if (found != null) {
                int dx = found.getX() - origin.getX();
                int dz = found.getZ() - origin.getZ();
                int dist = (int) Math.round(Math.hypot(dx, dz));
                hits.add(new MaziRadarHit(spec.label(), found, dist, cardinal(dx, dz)));
            }
        }
        hits.sort(Comparator.comparingInt(MaziRadarHit::dist));
        player.getItemCooldownManager().set(stack, 160);
        if (hits.isEmpty()) {
            player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 0.75F, 0.75F);
            player.sendMessage(
                    Text.literal("Sin señal de Bases Militares Mazis ni sus variantes en ~1000 bloques (no se gastó uso).")
                            .formatted(Formatting.YELLOW),
                    false
            );
            return;
        }
        MaziRadarHit closest = hits.get(0);
        player.playSoundToPlayer(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.85F, 1.3F);
        player.sendMessage(
                Text.literal("Radar [Bases Militares Mazis · " + closest.label() + "]: "
                                + closest.dist() + " bloques al " + closest.dir()
                                + " (X: " + closest.pos().getX() + ", Z: " + closest.pos().getZ() + ")")
                        .formatted(Formatting.GREEN),
                false
        );
        for (int i = 1; i < hits.size(); i++) {
            MaziRadarHit hit = hits.get(i);
            player.sendMessage(
                    Text.literal("  · " + hit.label() + ": " + hit.dist() + " bloques al " + hit.dir()
                                    + " (X: " + hit.pos().getX() + ", Z: " + hit.pos().getZ() + ")")
                            .formatted(Formatting.AQUA),
                    false
            );
        }
        if (!player.isCreative()) {
            stack.damage(1, player, LivingEntity.getSlotForHand(hand));
        }
    }

    @Nullable
    private static BlockPos locateStructureById(ServerWorld world, Identifier structureId, BlockPos origin, int radiusChunks) {
        Registry<Structure> registry = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE);
        var entryOpt = registry.getEntry(structureId);
        if (entryOpt.isEmpty()) {
            return null;
        }
        var pair = world.getChunkManager().getChunkGenerator().locateStructure(
                world,
                RegistryEntryList.of(entryOpt.get()),
                origin,
                radiusChunks,
                false
        );
        return pair != null ? pair.getFirst() : null;
    }

    private static volatile NbtComponent lastModeNbtComponent;
    private static volatile int lastModeNbtValue = MODE_MODERN;

    private static int getMode(ItemStack stack) {
        NbtComponent custom = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (custom == null) {
            return MODE_MODERN;
        }
        if (custom == lastModeNbtComponent) {
            return lastModeNbtValue;
        }
        if (!custom.contains(MODE_TAG)) {
            return MODE_MODERN;
        }
        int parsed = Math.floorMod(custom.copyNbt().getInt(MODE_TAG), 3);
        lastModeNbtComponent = custom;
        lastModeNbtValue = parsed;
        return parsed;
    }

    private static void setMode(ItemStack stack, int mode) {
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, nbt -> nbt.putInt(MODE_TAG, mode));
    }

    private static String modeLabel(int mode) {
        return switch (mode) {
            case MODE_MAZI -> "Bases Militares Mazis";
            case MODE_VILLAGE -> "Aldeas Israelitas";
            default -> "OXXO / Taquerías";
        };
    }

    private static String cardinal(int dx, int dz) {
        String ns = Math.abs(dz) > Math.abs(dx) * 0.4 ? (dz < 0 ? "Norte" : "Sur") : "";
        String ew = Math.abs(dx) > Math.abs(dz) * 0.4 ? (dx > 0 ? "Este" : "Oeste") : "";
        if (!ns.isEmpty() && !ew.isEmpty()) return ns + "-" + ew;
        return !ns.isEmpty() ? ns : (!ew.isEmpty() ? ew : "cerca");
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.radar_estructuras.desc").formatted(Formatting.GRAY));
        int max = stack.getMaxDamage();
        if (max > 0) {
            int remaining = Math.max(0, max - stack.getDamage());
            tooltip.add(Text.literal("Modo: " + modeLabel(getMode(stack)) + " · Usos: " + remaining + "/" + max)
                    .formatted(Formatting.AQUA));
        }
    }
}
