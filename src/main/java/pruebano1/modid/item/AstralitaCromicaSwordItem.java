package pruebano1.modid.item;

import net.minecraft.entity.DamageUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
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
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModParticles;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Espada de Astralita Crómica (Etapa VI — Pre-Anti-Lon Terry):
 * - Corte Penetrante: ignora el 30% de la mitigación por armadura del objetivo.
 */
public class AstralitaCromicaSwordItem extends SwordItem {

    private static final float ARMOR_PENETRATION_RATIO = 0.30F;
    private static final DustParticleEffect CHROME_WHITE_DUST = new DustParticleEffect(0xE2E8F0, 1.15F);
    private static final DustParticleEffect CELESTIAL_CYAN_DUST = new DustParticleEffect(0x59C1EB, 1.25F);
    private static final DustParticleEffect VOID_VIOLET_DUST = new DustParticleEffect(0xA855F7, 1.25F);
    private static final Set<UUID> PIERCING_REENTRY_GUARD = ConcurrentHashMap.newKeySet();

    public AstralitaCromicaSwordItem(ToolMaterial material, float attackDamage, float attackSpeed, Settings settings) {
        super(material, attackDamage, attackSpeed, settings);
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean result = super.postHit(stack, target, attacker);
        if (target != null && target.getWorld() instanceof ServerWorld serverWorld) {
            float hitRef = Math.max(8.0F, (float) attacker.getAttributeValue(EntityAttributes.ATTACK_DAMAGE));
            applyArmorPiercingBonus(serverWorld, attacker, target, hitRef);
        }
        return result;
    }

    /**
     * Inflige daño mágico adicional equivalente al 30% del daño bloqueado por la armadura del objetivo.
     */
    public static void applyArmorPiercingBonus(
            ServerWorld world,
            @Nullable LivingEntity attacker,
            LivingEntity target,
            float rawDamage
    ) {
        if (attacker == null || target == null || !target.isAlive() || rawDamage <= 0.0F) {
            return;
        }
        UUID guardId = target.getUuid();
        if (!PIERCING_REENTRY_GUARD.add(guardId)) {
            return;
        }
        try {
            int armor = target.getArmor();
            float toughness = (float) target.getAttributeValue(EntityAttributes.ARMOR_TOUGHNESS);
            DamageSource meleeSource = world.getDamageSources().mobAttack(attacker);
            float postArmor = DamageUtil.getDamageLeft(target, rawDamage, meleeSource, (float) armor, toughness);
            float mitigatedByArmor = Math.max(0.0F, rawDamage - postArmor);
            float bonusTrueDamage = Math.max(2.0F, mitigatedByArmor * ARMOR_PENETRATION_RATIO);

            target.timeUntilRegen = 0;
            target.damage(world, world.getDamageSources().indirectMagic(attacker, attacker), bonusTrueDamage);

            world.spawnParticles(CHROME_WHITE_DUST, target.getX(), target.getBodyY(0.55D), target.getZ(),
                    6, 0.35D, 0.45D, 0.35D, 0.04D);
            world.spawnParticles(CELESTIAL_CYAN_DUST, target.getX(), target.getBodyY(0.55D), target.getZ(),
                    6, 0.35D, 0.45D, 0.35D, 0.04D);
            world.spawnParticles(VOID_VIOLET_DUST, target.getX(), target.getBodyY(0.55D), target.getZ(),
                    6, 0.35D, 0.45D, 0.35D, 0.04D);
            world.spawnParticles(ParticleTypes.CRIT, target.getX(), target.getBodyY(0.55D), target.getZ(),
                    5, 0.3D, 0.4D, 0.3D, 0.08D);
            spawnChromaticSlashAndStarburst(world, attacker, target);
        } finally {
            PIERCING_REENTRY_GUARD.remove(guardId);
        }
    }

    private static void spawnChromaticSlashAndStarburst(ServerWorld world, LivingEntity attacker, LivingEntity target) {
        double tx = target.getX();
        double ty = target.getBodyY(0.55D);
        double tz = target.getZ();

        Vec3d forward = new Vec3d(tx - attacker.getX(), 0.0D, tz - attacker.getZ());
        if (forward.lengthSquared() < 1.0E-4D) {
            forward = attacker.getRotationVec(1.0F);
        }
        forward = new Vec3d(forward.x, 0.0D, forward.z).normalize();
        Vec3d right = new Vec3d(-forward.z, 0.0D, forward.x);
        float tilt = ((target.age & 1) == 0 ? 1.0F : -1.0F) * 0.48F;

        // Arco creciente diagonal de 9 puntos atravesando al objetivo
        for (int i = -4; i <= 4; i++) {
            double ang = i * (Math.PI * 0.60D / 8.0D);
            double s = Math.sin(ang);
            double c = Math.cos(ang);
            double px = tx + right.x * s * 1.15D + forward.x * (c * 0.55D - 0.35D);
            double py = ty + s * tilt * 1.05D;
            double pz = tz + right.z * s * 1.15D + forward.z * (c * 0.55D - 0.35D);
            world.spawnParticles(ModParticles.ASTRALITA_STAR, px, py, pz, 1, 0.02D, 0.02D, 0.02D, 0.01D);
            DustParticleEffect tint = (i & 1) == 0 ? CELESTIAL_CYAN_DUST : VOID_VIOLET_DUST;
            world.spawnParticles(tint, px, py, pz, 1, 0.02D, 0.02D, 0.02D, 0.01D);
        }

        // Anillo estelar expansivo de 8 puntas alrededor del impacto
        for (int i = 0; i < 8; i++) {
            double a = (i * MathHelper.TAU) / 8.0D;
            double vx = Math.cos(a);
            double vz = Math.sin(a);
            world.spawnParticles(ModParticles.ASTRALITA_STAR, tx, ty, tz, 0, vx, 0.22D, vz, 0.16D);
        }

        world.playSound(null, tx, ty, tz, SoundEvents.BLOCK_AMETHYST_CLUSTER_HIT, SoundCategory.PLAYERS, 0.70F, 1.35F);
        world.playSound(null, tx, ty, tz, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.50F, 1.55F);
    }

    public static void clearServerCaches() {
        PIERCING_REENTRY_GUARD.clear();
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.astralita_cromica_sword.ability").formatted(Formatting.LIGHT_PURPLE));
    }
}
