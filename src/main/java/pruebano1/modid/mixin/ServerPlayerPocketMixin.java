package pruebano1.modid.mixin;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pruebano1.modid.inventory.PlayerPocketSlotAccess;

/** Mixin de integración con el motor base. */
@Mixin(ServerPlayerEntity.class)
public abstract class ServerPlayerPocketMixin {

    @Shadow
    public abstract ServerWorld getServerWorld();

    @Inject(method = "copyFrom", at = @At("TAIL"))
    private void pruebaNo1$copyPocketSlotOnRespawn(ServerPlayerEntity oldPlayer, boolean alive, CallbackInfo ci) {
        boolean graceKeep = !alive && pruebano1.modid.world.AllyProgressionManager.consumeGraceCopyOnRespawn(
                (ServerPlayerEntity) (Object) this, oldPlayer
        );
        if ((Object) this instanceof PlayerPocketSlotAccess newAccess && oldPlayer instanceof PlayerPocketSlotAccess oldAccess) {
            boolean keep = alive
                    || graceKeep
                    || this.getServerWorld().getGameRules().getBoolean(GameRules.KEEP_INVENTORY)
                    || oldPlayer.isSpectator();
            if (keep) {
                ItemStack oldStack = oldAccess.pruebaNo1$getPocketStack();
                newAccess.pruebaNo1$setPocketStack(oldStack.isEmpty() ? ItemStack.EMPTY : oldStack.copy());
            }
        }
    }
}
