package pruebano1.modid.mixin;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Difficulty;
import net.minecraft.world.LightType;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.world.WorldDayDifficultyManager;

/**
 * Controla la aparición natural de Creepers fuera del Overworld para que solo
 * se desbloquee a partir del evento único del Día 80 en adelante.
 */
@Mixin(HostileEntity.class)
public abstract class DimensionalCreeperSpawnMixin {

    @Inject(
            method = "canSpawnInDark(Lnet/minecraft/entity/EntityType;Lnet/minecraft/world/ServerWorldAccess;Lnet/minecraft/entity/SpawnReason;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/math/random/Random;)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void controlDimensionalCreeperSpawn(
            EntityType<? extends HostileEntity> type,
            ServerWorldAccess world,
            SpawnReason spawnReason,
            BlockPos pos,
            Random random,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (type != EntityType.CREEPER || world == null) {
            return;
        }
        ServerWorld serverWorld = world.toServerWorld();
        if (serverWorld == null || serverWorld.getRegistryKey() == World.OVERWORLD) {
            return;
        }
        if (!WorldDayDifficultyManager.areDimensionalCreepersActive(serverWorld)) {
            if (spawnReason == SpawnReason.NATURAL
                    || spawnReason == SpawnReason.CHUNK_GENERATION
                    || spawnReason == SpawnReason.STRUCTURE) {
                cir.setReturnValue(false);
            }
            return;
        }
        if (serverWorld.getRegistryKey() == World.NETHER) {
            boolean canSpawn = world.getDifficulty() != Difficulty.PEACEFUL
                    && world.getLightLevel(LightType.BLOCK, pos) <= 11
                    && HostileEntity.canSpawnIgnoreLightLevel(type, world, spawnReason, pos, random);
            cir.setReturnValue(canSpawn);
        }
    }
}
