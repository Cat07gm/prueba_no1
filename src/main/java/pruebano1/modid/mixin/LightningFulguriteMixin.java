package pruebano1.modid.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.world.CisternaStructure;
import pruebano1.modid.world.DrafteaCasinoManager;
import pruebano1.modid.world.PalacioNacionalStructure;

/**
 * Cristaliza Arena / Arena Roja cercana en Bloque de Fulgurita cuando un rayo impacta
 * un Pararrayos ({@link Blocks#LIGHTNING_ROD}) durante una tormenta.
 */
@Mixin(LightningEntity.class)
public abstract class LightningFulguriteMixin extends Entity {

    @Shadow
    private boolean cosmetic;

    @Unique
    private boolean pruebaNo1$checkedRod = false;

    protected LightningFulguriteMixin(EntityType<?> type, World world) {
        super(type, world);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void crystallizeSandNearLightningRod(CallbackInfo ci) {
        if (this.pruebaNo1$checkedRod || this.cosmetic || this.getWorld().isClient() || !(this.getWorld() instanceof ServerWorld serverWorld)) {
            return;
        }
        this.pruebaNo1$checkedRod = true;

        BlockPos origin = this.getBlockPos();
        BlockPos.Mutable mutable = new BlockPos.Mutable();
        BlockPos rodPos = null;
        for (int dx = -1; dx <= 1 && rodPos == null; dx++) {
            for (int dy = -1; dy <= 1 && rodPos == null; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    mutable.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (serverWorld.isChunkLoaded(mutable) && serverWorld.getBlockState(mutable).isOf(Blocks.LIGHTNING_ROD)) {
                        rodPos = mutable.toImmutable();
                        break;
                    }
                }
            }
        }
        if (rodPos == null) {
            return;
        }

        int converted = 0;
        for (int dy = -2; dy <= 2 && converted < 6; dy++) {
            for (int dx = -2; dx <= 2 && converted < 6; dx++) {
                for (int dz = -2; dz <= 2 && converted < 6; dz++) {
                    mutable.set(rodPos.getX() + dx, rodPos.getY() + dy, rodPos.getZ() + dz);
                    if (!serverWorld.isChunkLoaded(mutable)
                            || DrafteaCasinoManager.isProtectedBlock(serverWorld, mutable)
                            || CisternaStructure.isPosInCisterna(serverWorld, mutable)
                            || PalacioNacionalStructure.isPosInPalacioNacional(serverWorld, mutable)) {
                        continue;
                    }
                    BlockState state = serverWorld.getBlockState(mutable);
                    if (state.isOf(Blocks.SAND) || state.isOf(Blocks.RED_SAND)) {
                        BlockPos targetPos = mutable.toImmutable();
                        if (serverWorld.setBlockState(targetPos, ModBlocks.FULGURITE_BLOCK.getDefaultState(), 3)) {
                            converted++;
                            serverWorld.spawnParticles(
                                    ParticleTypes.ELECTRIC_SPARK,
                                    targetPos.getX() + 0.5D, targetPos.getY() + 0.7D, targetPos.getZ() + 0.5D,
                                    10, 0.35D, 0.35D, 0.35D, 0.08D
                            );
                            serverWorld.spawnParticles(
                                    ParticleTypes.END_ROD,
                                    targetPos.getX() + 0.5D, targetPos.getY() + 0.7D, targetPos.getZ() + 0.5D,
                                    5, 0.3D, 0.3D, 0.3D, 0.03D
                            );
                        }
                    }
                }
            }
        }

        if (converted > 0) {
            serverWorld.playSound(
                    null,
                    rodPos,
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
                    SoundCategory.BLOCKS,
                    1.6F,
                    1.35F
            );
        }
    }
}
