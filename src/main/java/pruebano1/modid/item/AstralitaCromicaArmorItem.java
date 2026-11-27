package pruebano1.modid.item;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DeathProtectionComponent;
import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.equipment.ArmorMaterial;
import net.minecraft.item.equipment.EquipmentType;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.event.GameEvent;
import pruebano1.modid.ModItem;
import pruebano1.modid.network.PocketTotemPopPayload;

import java.util.List;

/**
 * Pieza de armadura de Astralita Crómica (Etapa VI — Pre-Anti-Lon Terry).
 * Bonus de Set Completo:
 * - Reduce a la mitad la duración de efectos negativos.
 * - Reduce un 67% el daño por caída.
 * - Corte penetrante que ignora 30% de mitigación por armadura.
 * - Inmunidad total al fuego y a la congelación.
 * - 20% de probabilidad ante golpe mortal (sin tótem) de sacrificar 1 pieza como un LonTotem extra.
 */
public class AstralitaCromicaArmorItem extends ArmorItem {

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };
    private static final float MIRACLE_TOTEM_CHANCE = 0.20F;
    private static final DustParticleEffect CHROME_DUST = new DustParticleEffect(0xE2E8F0, 1.4F);
    private static final DustParticleEffect VOID_PURPLE_DUST = new DustParticleEffect(0x9333EA, 1.4F);

    public AstralitaCromicaArmorItem(ArmorMaterial material, EquipmentType type, Settings settings) {
        super(material, type, settings);
    }

    public static boolean hasFullSet(LivingEntity entity) {
        return entity != null
                && entity.getEquippedStack(EquipmentSlot.HEAD).isOf(ModItem.ASTRALITA_CROMICA_HELMET)
                && entity.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItem.ASTRALITA_CROMICA_CHESTPLATE)
                && entity.getEquippedStack(EquipmentSlot.LEGS).isOf(ModItem.ASTRALITA_CROMICA_LEGGINGS)
                && entity.getEquippedStack(EquipmentSlot.FEET).isOf(ModItem.ASTRALITA_CROMICA_BOOTS);
    }

    /**
     * Si la entidad lleva el set completo de Astralita Crómica y recibe daño letal sin tótem,
     * tiene 20% de probabilidad de destruir una pieza aleatoria de la armadura y activar un LonTotem.
     */
    public static boolean tryTriggerMiracleLonTotem(LivingEntity entity, DamageSource source) {
        if (!hasFullSet(entity) || !(entity.getWorld() instanceof ServerWorld serverWorld)) {
            return false;
        }
        if (entity.getRandom().nextFloat() >= MIRACLE_TOTEM_CHANCE) {
            return false;
        }

        EquipmentSlot sacrificedSlot = ARMOR_SLOTS[entity.getRandom().nextInt(ARMOR_SLOTS.length)];
        ItemStack sacrificedPiece = entity.getEquippedStack(sacrificedSlot);
        if (sacrificedPiece.isEmpty()) {
            return false;
        }
        String sacrificedName = sacrificedPiece.getName().getString();
        entity.equipStack(sacrificedSlot, ItemStack.EMPTY);

        ItemStack lonTotemRef = new ItemStack(ModItem.LONTOTEM);
        entity.setHealth(Math.max(10.0F, entity.getMaxHealth() * 0.5F));
        DeathProtectionComponent protection = lonTotemRef.get(DataComponentTypes.DEATH_PROTECTION);
        if (protection != null) {
            protection.applyDeathEffects(lonTotemRef, entity);
        }
        entity.setAbsorptionAmount(24.0F);

        if (entity instanceof ServerPlayerEntity serverPlayer) {
            serverPlayer.incrementStat(Stats.USED.getOrCreateStat(ModItem.LONTOTEM));
            serverPlayer.emitGameEvent(GameEvent.ITEM_INTERACT_FINISH);
            ServerPlayNetworking.send(serverPlayer, new PocketTotemPopPayload(lonTotemRef));
        }

        serverWorld.sendEntityStatus(entity, EntityStatuses.USE_TOTEM_OF_UNDYING);
        serverWorld.playSound(null, entity.getX(), entity.getY() + 1.0D, entity.getZ(),
                SoundEvents.ENTITY_ITEM_BREAK, SoundCategory.PLAYERS, 1.4F, 0.85F);
        serverWorld.spawnParticles(CHROME_DUST, entity.getX(), entity.getBodyY(0.6D), entity.getZ(),
                24, 0.65D, 0.75D, 0.65D, 0.08D);
        serverWorld.spawnParticles(VOID_PURPLE_DUST, entity.getX(), entity.getBodyY(0.6D), entity.getZ(),
                24, 0.65D, 0.75D, 0.65D, 0.08D);

        MinecraftServer server = serverWorld.getServer();
        String entityName = entity.getDisplayName().getString();
        Text msg = Text.literal("[Astralita Crómica] ").formatted(Formatting.DARK_PURPLE)
                .append(Text.literal("¡" + entityName + " tuvo mucha suerte! Se destruyó " + sacrificedName + " y lo salvó como un LonTotem extra.")
                        .formatted(Formatting.LIGHT_PURPLE));
        server.getPlayerManager().broadcast(msg, false);

        for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            p.playSoundToPlayer(SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY, SoundCategory.PLAYERS, 1.4F, 0.9F);
            p.playSoundToPlayer(SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, SoundCategory.PLAYERS, 1.3F, 0.75F);
            p.playSoundToPlayer(SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 1.1F, 0.85F);
            p.playSoundToPlayer(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 1.3F, 0.65F);
        }
        return true;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.empty());
        tooltip.add(Text.translatable("tooltip.prueba_no1.astralita_cromica.set_bonus_title")
                .formatted(Formatting.LIGHT_PURPLE));
        tooltip.add(Text.literal(" - ").formatted(Formatting.DARK_PURPLE)
                .append(Text.translatable("tooltip.prueba_no1.astralita_cromica.set_bonus_debuff")
                        .formatted(Formatting.AQUA)));
        tooltip.add(Text.literal(" - ").formatted(Formatting.DARK_PURPLE)
                .append(Text.translatable("tooltip.prueba_no1.astralita_cromica.set_bonus_fall")
                        .formatted(Formatting.GREEN)));
        tooltip.add(Text.literal(" - ").formatted(Formatting.DARK_PURPLE)
                .append(Text.translatable("tooltip.prueba_no1.astralita_cromica.set_bonus_pierce")
                        .formatted(Formatting.GOLD)));
        tooltip.add(Text.literal(" - ").formatted(Formatting.DARK_PURPLE)
                .append(Text.translatable("tooltip.prueba_no1.astralita_cromica.set_bonus_elements")
                        .formatted(Formatting.YELLOW)));
        tooltip.add(Text.literal(" - ").formatted(Formatting.DARK_PURPLE)
                .append(Text.translatable("tooltip.prueba_no1.astralita_cromica.set_bonus_miracle")
                        .formatted(Formatting.LIGHT_PURPLE)));
        if (stack.isOf(ModItem.ASTRALITA_CROMICA_CHESTPLATE)) {
            tooltip.add(Text.empty());
            tooltip.add(Text.translatable("tooltip.prueba_no1.astralita_cromica.chest_fury")
                    .formatted(Formatting.AQUA));
        }
    }
}
