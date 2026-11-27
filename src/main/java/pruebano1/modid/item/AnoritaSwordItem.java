package pruebano1.modid.item;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Espada de Anorita (Etapa V — La Cisterna):
 * - Detona esquirlas sónicas morado-magenta en un radio de 2.8 bloques alrededor del objetivo al golpear.
 */
public class AnoritaSwordItem extends SwordItem {

    private static final int SONIC_COOLDOWN_TICKS = 40;
    private static final double SONIC_RADIUS = 2.8D;
    private static final float SONIC_DAMAGE = 5.0F;
    private static final DustParticleEffect ANORITA_PURPLE_DUST = new DustParticleEffect(0xA855F7, 1.25F);
    private static final DustParticleEffect ANORITA_MAGENTA_DUST = new DustParticleEffect(0xEC4899, 1.15F);
    private static final Map<UUID, Long> LAST_SONIC_TICK = new ConcurrentHashMap<>();

    public AnoritaSwordItem(ToolMaterial material, float attackDamage, float attackSpeed, Settings settings) {
        super(material, attackDamage, attackSpeed, settings);
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean result = super.postHit(stack, target, attacker);
        if (target != null && target.getWorld() instanceof ServerWorld serverWorld) {
            triggerSonicCrystalPulse(serverWorld, attacker, target, stack);
        }
        return result;
    }

    public static void triggerSonicCrystalPulse(
            ServerWorld world,
            @org.jetbrains.annotations.Nullable LivingEntity attacker,
            LivingEntity target,
            @org.jetbrains.annotations.Nullable ItemStack cooldownStack
    ) {
        if (attacker == null || !attacker.isAlive() || target == null) {
            return;
        }
        long now = world.getTime();
        if (attacker instanceof PlayerEntity player && cooldownStack != null && !cooldownStack.isEmpty()) {
            if (player.getItemCooldownManager().isCoolingDown(cooldownStack)) {
                return;
            }
            player.getItemCooldownManager().set(cooldownStack, SONIC_COOLDOWN_TICKS);
        } else {
            Long prev = LAST_SONIC_TICK.get(attacker.getUuid());
            if (prev != null && now >= prev && now - prev < SONIC_COOLDOWN_TICKS) {
                return;
            }
            LAST_SONIC_TICK.put(attacker.getUuid(), now);
        }

        double cx = target.getX();
        double cy = target.getBodyY(0.5D);
        double cz = target.getZ();

        world.spawnParticles(ParticleTypes.SONIC_BOOM, cx, cy, cz, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        world.spawnParticles(ANORITA_PURPLE_DUST, cx, cy, cz, 16, 0.9D, 0.5D, 0.9D, 0.06D);
        world.spawnParticles(ANORITA_MAGENTA_DUST, cx, cy, cz, 12, 0.8D, 0.45D, 0.8D, 0.05D);
        world.playSound(null, cx, cy, cz, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.3F, 1.15F);
        world.playSound(null, cx, cy, cz, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 0.45F, 1.55F);

        for (LivingEntity victim : world.getEntitiesByClass(
                LivingEntity.class,
                target.getBoundingBox().expand(SONIC_RADIUS),
                e -> e.isAlive() && e != attacker
        )) {
            if (victim == target || (attacker instanceof PlayerEntity && victim instanceof HostileEntity)) {
                victim.timeUntilRegen = 0;
                victim.damage(world, world.getDamageSources().indirectMagic(attacker, attacker), SONIC_DAMAGE);
            }
        }
    }

    public static void clearServerCaches() {
        LAST_SONIC_TICK.clear();
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.anorita_sword.ability").formatted(Formatting.LIGHT_PURPLE));
    }
}
