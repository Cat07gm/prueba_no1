package pruebano1.modid.item;

import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import pruebano1.modid.entity.AmloAllyEntity;
import pruebano1.modid.entity.CharlieKirkAllyEntity;
import pruebano1.modid.entity.PibbleEntity;
import pruebano1.modid.entity.RoqueEntity;
import pruebano1.modid.entity.ValiiUwuEntity;
import pruebano1.modid.entity.ZioxEntity;
import pruebano1.modid.world.DownedStateManager;

import java.util.List;

/**
 * Martillo de soporte de Etapa II ("Mionlir"): con cada clic sobre un compañero consume un poco de XP
 * y repara gradualmente las 4 piezas de su armadura completa.
 */
public class MionlirItem extends Item {

    public static final int XP_COST_PER_CLICK = 5;
    public static final float REPAIR_FRACTION_PER_CLICK = 0.065F;
    public static final int MIN_REPAIR_POINTS_PER_PIECE = 26;
    public static final int CLICK_COOLDOWN_TICKS = 6;

    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    public MionlirItem(Settings settings) {
        super(settings);
    }

    public static AttributeModifiersComponent createAttributeModifiers() {
        return AttributeModifiersComponent.builder()
                .add(
                        EntityAttributes.ATTACK_DAMAGE,
                        new EntityAttributeModifier(
                                BASE_ATTACK_DAMAGE_MODIFIER_ID,
                                6.5D,
                                EntityAttributeModifier.Operation.ADD_VALUE
                        ),
                        AttributeModifierSlot.MAINHAND
                )
                .add(
                        EntityAttributes.ATTACK_SPEED,
                        new EntityAttributeModifier(
                                BASE_ATTACK_SPEED_MODIFIER_ID,
                                -2.8D,
                                EntityAttributeModifier.Operation.ADD_VALUE
                        ),
                        AttributeModifierSlot.MAINHAND
                )
                .build();
    }

    public static boolean isEligibleTeammate(PlayerEntity user, Entity target) {
        if (target == null || target == user || !target.isAlive() || !(target instanceof LivingEntity living)) {
            return false;
        }
        if (living instanceof PlayerEntity targetPlayer) {
            return !targetPlayer.isSpectator();
        }
        return living instanceof ValiiUwuEntity
                || living instanceof CharlieKirkAllyEntity
                || living instanceof AmloAllyEntity
                || living instanceof PibbleEntity
                || living instanceof RoqueEntity
                || living instanceof ZioxEntity;
    }

    @Override
    public ActionResult useOnEntity(ItemStack stack, PlayerEntity user, LivingEntity entity, Hand hand) {
        if (entity instanceof PlayerEntity targetPlayer && DownedStateManager.isDowned(targetPlayer) && user.isSneaking()) {
            return ActionResult.PASS;
        }
        if (!isEligibleTeammate(user, entity)) {
            return ActionResult.PASS;
        }
        return tryRepairTeammateArmor(user.getWorld(), user, entity, hand, stack);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (!world.isClient() && user.isSneaking()) {
            user.sendMessage(
                    Text.literal("Haz clic sobre un compañero para reparar poco a poco su armadura completa usando tu XP.")
                            .formatted(Formatting.AQUA),
                    true
            );
            return ActionResult.SUCCESS;
        }
        return super.use(world, user, hand);
    }

    public static ActionResult tryRepairTeammateArmor(
            World world,
            PlayerEntity user,
            LivingEntity teammate,
            Hand hand,
            ItemStack hammerStack
    ) {
        if (user.getItemCooldownManager().isCoolingDown(hammerStack)) {
            return ActionResult.CONSUME;
        }
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        if (!(world instanceof ServerWorld serverWorld) || !(user instanceof ServerPlayerEntity healer)) {
            return ActionResult.PASS;
        }

        int equippedPieces = 0;
        int damagedPieces = 0;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack armor = teammate.getEquippedStack(slot);
            if (!armor.isEmpty() && armor.isDamageable()) {
                equippedPieces++;
                if (armor.getDamage() > 0) {
                    damagedPieces++;
                }
            }
        }

        String mateName = teammate.getName().getString();
        if (equippedPieces == 0) {
            healer.sendMessage(
                    Text.literal(mateName + " no lleva ninguna pieza de armadura equipada.")
                            .formatted(Formatting.YELLOW),
                    true
            );
            healer.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 0.7F, 0.85F);
            healer.getItemCooldownManager().set(hammerStack, CLICK_COOLDOWN_TICKS);
            return ActionResult.SUCCESS;
        }

        if (damagedPieces == 0) {
            healer.sendMessage(
                    Text.literal("La armadura completa de " + mateName + " ya está al 100%.")
                            .formatted(Formatting.AQUA),
                    true
            );
            healer.playSoundToPlayer(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.8F, 1.35F);
            healer.getItemCooldownManager().set(hammerStack, CLICK_COOLDOWN_TICKS);
            return ActionResult.SUCCESS;
        }

        if (!healer.isCreative()) {
            int availableXp = getTotalPlayerXp(healer);
            if (availableXp < XP_COST_PER_CLICK) {
                healer.sendMessage(
                        Text.literal("Necesitas al menos " + XP_COST_PER_CLICK + " de XP para reparar con Mionlir.")
                                .formatted(Formatting.RED),
                        true
                );
                healer.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_DIDGERIDOO.value(), SoundCategory.PLAYERS, 0.8F, 0.75F);
                healer.getItemCooldownManager().set(hammerStack, CLICK_COOLDOWN_TICKS);
                return ActionResult.SUCCESS;
            }
            healer.addExperience(-XP_COST_PER_CLICK);
        }

        int totalRepaired = 0;
        int sumRemainingDurability = 0;
        int sumMaxDurability = 0;

        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack armor = teammate.getEquippedStack(slot);
            if (armor.isEmpty() || !armor.isDamageable()) {
                continue;
            }
            int maxDmg = armor.getMaxDamage();
            int curDmg = armor.getDamage();
            if (curDmg > 0) {
                int step = Math.max(MIN_REPAIR_POINTS_PER_PIECE, Math.round(maxDmg * REPAIR_FRACTION_PER_CLICK));
                int newDmg = Math.max(0, curDmg - step);
                totalRepaired += (curDmg - newDmg);
                armor.setDamage(newDmg);
                curDmg = newDmg;
            }
            sumMaxDurability += maxDmg;
            sumRemainingDurability += (maxDmg - curDmg);
        }

        if (teammate instanceof ServerPlayerEntity targetSp) {
            targetSp.getInventory().markDirty();
            targetSp.playerScreenHandler.sendContentUpdates();
        }
        if (totalRepaired > 0) {
            pruebano1.modid.world.ModAdvancements.grant(healer, "support_mionlir");
        }

        if (!healer.isCreative()) {
            EquipmentSlot handSlot = hand == Hand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
            hammerStack.damage(1, healer, handSlot);
        }

        healer.getItemCooldownManager().set(hammerStack, CLICK_COOLDOWN_TICKS);
        healer.swingHand(hand, true);

        int pct = sumMaxDurability > 0
                ? Math.min(100, Math.round((sumRemainingDurability * 100.0F) / sumMaxDurability))
                : 100;

        double tx = teammate.getX();
        double ty = teammate.getBodyY(0.65D);
        double tz = teammate.getZ();
        serverWorld.spawnParticles(ParticleTypes.HAPPY_VILLAGER, tx, ty, tz, 9, 0.38D, 0.48D, 0.38D, 0.04D);
        serverWorld.spawnParticles(ParticleTypes.WAX_OFF, tx, ty, tz, 10, 0.35D, 0.45D, 0.35D, 0.08D);
        serverWorld.spawnParticles(ParticleTypes.ENCHANTED_HIT, tx, ty + 0.15D, tz, 8, 0.30D, 0.35D, 0.30D, 0.12D);

        float pitch = 1.15F + (pct * 0.004F);
        serverWorld.playSound(null, tx, teammate.getY(), tz, SoundEvents.BLOCK_ANVIL_USE, SoundCategory.PLAYERS, 0.48F, pitch);
        serverWorld.playSound(null, tx, teammate.getY(), tz, SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.PLAYERS, 0.50F, 1.35F);

        String xpLabel = healer.isCreative() ? "Creativo" : ("-" + XP_COST_PER_CLICK + " XP");
        healer.sendMessage(
                Text.literal("⚒ Armadura de " + mateName + ": +" + totalRepaired + " dur. (" + pct + "%) · " + xpLabel)
                        .formatted(pct >= 100 ? Formatting.AQUA : Formatting.GREEN),
                true
        );

        if (teammate instanceof ServerPlayerEntity targetSp) {
            targetSp.sendMessage(
                    Text.literal("⚒ " + healer.getName().getString() + " reparó tu armadura con Mionlir (" + pct + "%)")
                            .formatted(Formatting.GREEN),
                    true
            );
        }

        return ActionResult.SUCCESS;
    }

    public static int getTotalPlayerXp(PlayerEntity player) {
        int level = Math.max(0, player.experienceLevel);
        int base;
        if (level <= 16) {
            base = level * level + 6 * level;
        } else if (level <= 31) {
            base = (int) (2.5D * level * level - 40.5D * level + 360.0D);
        } else {
            base = (int) (4.5D * level * level - 162.5D * level + 2220.0D);
        }
        int within = Math.round(player.experienceProgress * player.getNextLevelExperience());
        return Math.max(player.totalExperience, base + within);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.mionlir.desc").formatted(Formatting.AQUA));
        tooltip.add(Text.translatable("tooltip.prueba_no1.mionlir.cost").formatted(Formatting.GREEN));
        tooltip.add(Text.translatable("tooltip.prueba_no1.mionlir.joke").formatted(Formatting.DARK_GRAY, Formatting.ITALIC));
    }
}
