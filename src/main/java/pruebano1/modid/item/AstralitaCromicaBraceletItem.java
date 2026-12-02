package pruebano1.modid.item;

import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModEffects;
import pruebano1.modid.ModParticles;
import pruebano1.modid.world.DrafteaCasinoManager;
import pruebano1.modid.world.LobbyTowerManager;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Brazalete Crómico Astral (Etapa VI - Zona Anti):
 * Ejecuta un Desfase Crómico corto sin atravesar muros ni campos de fuerza,
 * limpia efectos negativos, otorga Escudo Crómico y detona estrellas astrales.
 */
public class AstralitaCromicaBraceletItem extends Item {

    public static final int MAX_DAMAGE = 180;
    private static final double MAX_BLINK_DISTANCE = 6.5D;
    private static final float STAR_NOVA_DAMAGE = 24.0F;
    private static final float SELF_HEAL = 8.0F; // 4 corazones
    private static final DustParticleEffect CYAN_STAR_DUST = new DustParticleEffect(0x38BDF8, 1.25F);
    private static final DustParticleEffect PINK_STAR_DUST = new DustParticleEffect(0xF472B6, 1.25F);

    public AstralitaCromicaBraceletItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (BraceletHelper.isOnBraceletCooldown(user)) {
            return ActionResult.FAIL;
        }
        ItemStack stack = user.getStackInHand(hand);

        if (!world.isClient() && world instanceof ServerWorld serverWorld) {
            Vec3d startPos = user.getPos();
            Set<UUID> damagedIds = new HashSet<>();

            // Nova estelar en el punto de salida
            triggerStarNova(serverWorld, user, damagedIds);

            // Desfase seguro paso a paso respetando colisiones y campos de fuerza
            Vec3d targetPos = computeSafeBlinkDestination(serverWorld, user);
            spawnBlinkTrail(serverWorld, startPos, targetPos);

            if (user instanceof ServerPlayerEntity sp) {
                sp.teleport(serverWorld, targetPos.x, targetPos.y, targetPos.z, Set.of(), sp.getYaw(), sp.getPitch(), false);
            } else {
                user.requestTeleport(targetPos.x, targetPos.y, targetPos.z);
            }
            user.onLanding();

            // Purgar estados negativos, curar y activar Escudo Crómico
            user.removeStatusEffect(StatusEffects.WITHER);
            user.removeStatusEffect(StatusEffects.POISON);
            user.removeStatusEffect(StatusEffects.SLOWNESS);
            user.removeStatusEffect(StatusEffects.WEAKNESS);
            user.removeStatusEffect(StatusEffects.BLINDNESS);
            user.removeStatusEffect(StatusEffects.LEVITATION);
            user.heal(SELF_HEAL);
            user.addStatusEffect(new StatusEffectInstance(ModEffects.CHROMATIC_SHIELD, 12 * 20, 0, false, true, true));

            // Nova estelar en el punto de llegada (sin golpear doble a un mismo enemigo)
            triggerStarNova(serverWorld, user, damagedIds);

            BraceletHelper.applySharedCooldown(user);
            stack.damage(1, user, LivingEntity.getSlotForHand(hand));

            serverWorld.playSound(
                    null,
                    targetPos.x, targetPos.y, targetPos.z,
                    SoundEvents.ENTITY_ENDERMAN_TELEPORT,
                    SoundCategory.PLAYERS,
                    0.90F,
                    1.35F
            );
            serverWorld.playSound(
                    null,
                    targetPos.x, targetPos.y, targetPos.z,
                    SoundEvents.BLOCK_RESPAWN_ANCHOR_CHARGE,
                    SoundCategory.PLAYERS,
                    0.75F,
                    1.45F
            );
        }

        return ActionResult.SUCCESS;
    }

    private static Vec3d computeSafeBlinkDestination(ServerWorld world, PlayerEntity user) {
        Vec3d origin = user.getPos();
        Vec3d dir = user.getRotationVec(1.0F);
        if (dir.lengthSquared() < 1.0E-4D) {
            return origin;
        }
        dir = dir.normalize();
        Vec3d best = origin;
        Box baseBox = user.getBoundingBox();

        for (double d = 0.5D; d <= MAX_BLINK_DISTANCE; d += 0.5D) {
            Vec3d candidate = origin.add(dir.multiply(d));
            BlockPos bp = BlockPos.ofFloored(candidate);
            if (!world.isChunkLoaded(bp.getX() >> 4, bp.getZ() >> 4)) {
                break;
            }
            if (LobbyTowerManager.isProtected(world, bp) != LobbyTowerManager.isProtected(world, user.getBlockPos())
                    || DrafteaCasinoManager.isInSafeZone(world, bp) != DrafteaCasinoManager.isInSafeZone(world, user.getBlockPos())) {
                break;
            }
            BlockState feetState = world.getBlockState(bp);
            BlockState headState = world.getBlockState(bp.up());
            if (feetState.isOf(ModBlocks.ANTI_FORCE_FIELD) || headState.isOf(ModBlocks.ANTI_FORCE_FIELD)) {
                break;
            }
            Box shifted = baseBox.offset(candidate.subtract(origin)).contract(0.04D);
            if (!world.isSpaceEmpty(user, shifted)) {
                break;
            }
            best = candidate;
        }
        return best;
    }

    private static void triggerStarNova(ServerWorld world, PlayerEntity user, Set<UUID> damagedIds) {
        List<LivingEntity> enemies = BraceletHelper.findEnemyTargetsInArea(world, user, 3.0D, 2.2D);
        for (LivingEntity enemy : enemies) {
            if (!damagedIds.add(enemy.getUuid())) {
                continue;
            }
            enemy.damage(world, world.getDamageSources().indirectMagic(user, user), STAR_NOVA_DAMAGE);
            world.spawnParticles(
                    ModParticles.ASTRALITA_STAR,
                    enemy.getX(), enemy.getBodyY(0.6D), enemy.getZ(),
                    10, 0.30D, 0.35D, 0.30D, 0.06D
            );
        }
        double y = user.getY() + 0.55D;
        for (int i = 0; i < 20; i++) {
            double angle = (Math.PI * 2.0D * i) / 20.0D;
            double rx = user.getX() + Math.cos(angle) * 2.5D;
            double rz = user.getZ() + Math.sin(angle) * 2.5D;
            world.spawnParticles(i % 2 == 0 ? CYAN_STAR_DUST : PINK_STAR_DUST, rx, y, rz, 1, 0.05D, 0.10D, 0.05D, 0.01D);
        }
    }

    private static void spawnBlinkTrail(ServerWorld world, Vec3d from, Vec3d to) {
        int steps = 12;
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            double px = from.x + (to.x - from.x) * t;
            double py = from.y + 0.9D + (to.y - from.y) * t;
            double pz = from.z + (to.z - from.z) * t;
            world.spawnParticles(ModParticles.ASTRALITA_STAR, px, py, pz, 2, 0.12D, 0.15D, 0.12D, 0.02D);
            world.spawnParticles(ParticleTypes.END_ROD, px, py, pz, 1, 0.05D, 0.05D, 0.05D, 0.01D);
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable("tooltip.prueba_no1.astralita_cromica_bracelet.desc").formatted(Formatting.AQUA));
    }
}
