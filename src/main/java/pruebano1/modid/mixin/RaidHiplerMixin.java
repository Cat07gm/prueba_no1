package pruebano1.modid.mixin;

import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.raid.RaiderEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.village.raid.Raid;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.entity.HiplerEntity;
import pruebano1.modid.entity.ModEntities;

import java.util.Set;

/** Mixin de integración con el motor base. */
@Mixin(Raid.class)
public abstract class RaidHiplerMixin {

    @Shadow
    @Final
    private ServerWorld world;

    @Shadow
    private int wavesSpawned;

    @Shadow
    @Final
    private int waveCount;

    @Shadow
    private BlockPos center;

    @Shadow
    protected abstract boolean hasExtraWave();

    @Shadow
    public abstract Set<RaiderEntity> getAllRaiders();

    @Shadow
    public abstract void addRaider(int wave, RaiderEntity raider, @Nullable BlockPos pos, boolean existing);

    @Inject(
            method = "spawnNextWave",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/village/raid/Raid;updateBar()V"
            )
    )
    private void pruebaNo1$spawnHiplerInFinalWave(BlockPos pos, CallbackInfo ci) {
        int finalWave = this.waveCount + (this.hasExtraWave() ? 1 : 0);
        if (this.wavesSpawned != finalWave) {
            return;
        }
        for (RaiderEntity existing : this.getAllRaiders()) {
            if (existing instanceof HiplerEntity && existing.isAlive()) {
                return;
            }
        }
        HiplerEntity hipler = ModEntities.HIPLER.create(this.world, SpawnReason.EVENT);
        if (hipler == null) {
            return;
        }
        hipler.setPatrolLeader(false);
        this.addRaider(this.wavesSpawned, hipler, pos, false);

        for (ServerPlayerEntity player : this.world.getPlayers(p ->
                p.isAlive() && !p.isSpectator() && p.squaredDistanceTo(
                        this.center.getX() + 0.5D, this.center.getY(), this.center.getZ() + 0.5D) <= 128.0D * 128.0D)) {
            player.sendMessage(
                    Text.literal("El líder mazi Hipler apareció encabezando el último asalto de la raid.")
                            .formatted(Formatting.DARK_RED),
                    false
            );
        }
    }
}
