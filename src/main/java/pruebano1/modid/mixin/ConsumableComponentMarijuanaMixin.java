package pruebano1.modid.mixin;

import net.minecraft.component.type.ConsumableComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.item.MarijuanaFoodHelper;
import pruebano1.modid.world.MarijuanaFoodBoostManager;

/** Mixin de integración con el motor base. */
@Mixin(ConsumableComponent.class)
public abstract class ConsumableComponentMarijuanaMixin {

    @Inject(
            method = "finishConsumption",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/entity/LivingEntity;emitGameEvent(Lnet/minecraft/registry/entry/RegistryEntry;)V"
            )
    )
    private void pruebaNo1$applyMarijuanaFoodBoost(
            World world,
            LivingEntity user,
            ItemStack stack,
            CallbackInfoReturnable<ItemStack> cir
    ) {
        if (!world.isClient()
                && user instanceof ServerPlayerEntity serverPlayer
                && MarijuanaFoodHelper.isMarijuanaInfused(stack)) {
            MarijuanaFoodBoostManager.onEatInfusedFood(serverPlayer);
        }
    }
}
