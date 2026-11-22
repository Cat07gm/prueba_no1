package pruebano1.modid.item;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.Monster;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import pruebano1.modid.entity.ActiveBossTracker;
import pruebano1.modid.entity.CasaJoseTorresMobEntity;
import pruebano1.modid.entity.CharlieKirkEntity;
import pruebano1.modid.entity.DonaldTrumpEntity;
import pruebano1.modid.entity.FerOvillaEntity;
import pruebano1.modid.entity.JefriPensteinEntity;
import pruebano1.modid.entity.JoseTorresEntity;
import pruebano1.modid.entity.PiDidiEntity;
import pruebano1.modid.entity.ValentinaPrietaEntity;
import pruebano1.modid.entity.VitorJugoEntity;
import pruebano1.modid.entity.WhiteHouseGuardEntity;
import pruebano1.modid.entity.YostinBiberEntity;
import pruebano1.modid.world.CasaJoseTorresStructure;

import java.util.List;

/**
 * Espada de Escarlata Jotwils:
 * - Inflige un +10% de daño adicional contra José Torres / Jhoseph towers y los mobs de su etapa.
 */
public class JotwilsScarletSwordItem extends SwordItem {

    private static final DustParticleEffect HEAT_SLASH_DUST = new DustParticleEffect(0xFF6D00, 1.0F);

    public JotwilsScarletSwordItem(ToolMaterial material, float attackDamage, float attackSpeed, Settings settings) {
        super(material, attackDamage, attackSpeed, settings);
    }

    public static boolean isJoseTorresStageEntity(Entity target) {
        if (target == null || !target.isAlive()) {
            return false;
        }
        if (target instanceof JoseTorresEntity || target instanceof CasaJoseTorresMobEntity) {
            return true;
        }
        if (target.getCommandTags().contains(JoseTorresEntity.SUMMONED_ZOMBIE_TAG)) {
            return true;
        }
        if (target instanceof JefriPensteinEntity
                || target instanceof PiDidiEntity
                || target instanceof YostinBiberEntity
                || target instanceof VitorJugoEntity
                || target instanceof FerOvillaEntity
                || target instanceof ValentinaPrietaEntity
                || target instanceof CharlieKirkEntity
                || target instanceof DonaldTrumpEntity
                || target instanceof WhiteHouseGuardEntity) {
            return false;
        }
        if (target instanceof Monster && target.getWorld() instanceof ServerWorld serverWorld) {
            return CasaJoseTorresStructure.isPosInCasaJoseTorres(serverWorld, target.getBlockPos())
                    || ActiveBossTracker.hasServerBoss(
                            serverWorld,
                            JoseTorresEntity.class,
                            target.getBlockPos(),
                            64.0D,
                            JoseTorresEntity::isAlive
                    );
        }
        return false;
    }

    @Override
    public float getBonusAttackDamage(Entity target, float baseAttackDamage, DamageSource damageSource) {
        return isJoseTorresStageEntity(target) ? (baseAttackDamage * 0.10F) : 0.0F;
    }

    @Override
    public boolean postHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean result = super.postHit(stack, target, attacker);
        if (isJoseTorresStageEntity(target) && target.getWorld() instanceof ServerWorld serverWorld) {
            serverWorld.spawnParticles(
                    ParticleTypes.FLAME,
                    target.getX(), target.getBodyY(0.5D), target.getZ(),
                    8, 0.35D, 0.45D, 0.35D, 0.04D
            );
            serverWorld.spawnParticles(
                    HEAT_SLASH_DUST,
                    target.getX(), target.getBodyY(0.5D), target.getZ(),
                    6, 0.30D, 0.40D, 0.30D, 0.02D
            );
        }
        return result;
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.empty());
        tooltip.add(Text.literal(" - ").formatted(Formatting.DARK_RED)
                .append(Text.translatable("tooltip.prueba_no1.jotwils_scarlet_sword.boss_bonus")
                        .formatted(Formatting.GOLD)));
    }
}
