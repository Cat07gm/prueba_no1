package pruebano1.modid.item;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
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
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.Structure;
import pruebano1.modid.world.ModTags;

import java.util.List;

/** Objeto personalizado del mod. */
public class RadarEstructurasItem extends Item {

    private static final String MODE_TAG = "RadarMode";
    private static final int MODE_MODERN = 0;
    private static final int MODE_MAZI = 1;
    private static final int MODE_VILLAGE = 2;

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
            TagKey<Structure> tag = switch (mode) {
                case MODE_MAZI -> ModTags.MAZI_MILITARY_BASES;
                case MODE_VILLAGE -> StructureTags.VILLAGE;
                default -> ModTags.MODERN_ESTABLISHMENTS;
            };
            BlockPos found = sw.locateStructure(tag, player.getBlockPos(), 48, false);
            player.getItemCooldownManager().set(stack, 160);
            if (found == null) {
                player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 0.75F, 0.75F);
                player.sendMessage(Text.literal("Sin señal de " + modeLabel(mode) + " en ~750 bloques.").formatted(Formatting.YELLOW), false);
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
            }
        }
        return ActionResult.SUCCESS;
    }

    private static int getMode(ItemStack stack) {
        NbtComponent custom = stack.get(DataComponentTypes.CUSTOM_DATA);
        return custom == null ? MODE_MODERN : Math.floorMod(custom.copyNbt().getInt(MODE_TAG), 3);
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
    }
}
