package pruebano1.modid.mixin;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.advancement.criterion.Criteria;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DeathProtectionComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityStatuses;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.ModItem;
import pruebano1.modid.inventory.PlayerPocketSlotAccess;
import pruebano1.modid.item.AstralitaCromicaArmorItem;
import pruebano1.modid.item.TotemEffectsHelper;
import pruebano1.modid.network.PocketTotemPopPayload;
import pruebano1.modid.world.DownedStateManager;

@Mixin(LivingEntity.class)
public abstract class TotemUseMixin extends Entity {

    @Shadow
    public abstract ItemStack getStackInHand(Hand hand);

    @Shadow
    public abstract void setHealth(float health);

    @Unique
    private ItemStack pruebaNo1$consumedTotem = ItemStack.EMPTY;

    public TotemUseMixin(EntityType<?> type, World world) {
        super(type, world);
    }

    @Inject(method = "canTarget(Lnet/minecraft/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
    private void ignoreDownedPlayers(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (target instanceof net.minecraft.entity.player.PlayerEntity player && DownedStateManager.isDowned(player)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "tryUseDeathProtector", at = @At("HEAD"))
    private void captureTotemBeforeUse(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        this.pruebaNo1$consumedTotem = ItemStack.EMPTY;
        for (Hand hand : Hand.values()) {
            ItemStack stack = this.getStackInHand(hand);
            if (stack.contains(DataComponentTypes.DEATH_PROTECTION)) {
                this.pruebaNo1$consumedTotem = stack.copy();
                break;
            }
        }
    }

    @Inject(method = "tryUseDeathProtector", at = @At("RETURN"), cancellable = true)
    private void onTotemConsumed(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue()) {
            if (!source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY)
                    && (Object) this instanceof PlayerPocketSlotAccess pocketAccess) {
                ItemStack pocketStack = pocketAccess.pruebaNo1$getPocketStack();
                if (!pocketStack.isEmpty() && pocketStack.contains(DataComponentTypes.DEATH_PROTECTION)) {
                    ItemStack consumedCopy = pocketStack.copyWithCount(1);
                    ItemStack remaining = pocketStack.copy();
                    remaining.decrement(1);
                    pocketAccess.pruebaNo1$setPocketStack(remaining.isEmpty() ? ItemStack.EMPTY : remaining);

                    if ((Object) this instanceof ServerPlayerEntity serverPlayer) {
                        serverPlayer.incrementStat(Stats.USED.getOrCreateStat(consumedCopy.getItem()));
                        Criteria.USED_TOTEM.trigger(serverPlayer, consumedCopy);
                        serverPlayer.emitGameEvent(GameEvent.ITEM_INTERACT_FINISH);
                        ServerPlayNetworking.send(serverPlayer, new PocketTotemPopPayload(consumedCopy));
                    }

                    this.setHealth(1.0F);
                    DeathProtectionComponent deathProtection = consumedCopy.get(DataComponentTypes.DEATH_PROTECTION);
                    if (deathProtection != null) {
                        deathProtection.applyDeathEffects(consumedCopy, (LivingEntity) (Object) this);
                    }
                    this.getWorld().sendEntityStatus(this, EntityStatuses.USE_TOTEM_OF_UNDYING);

                    this.pruebaNo1$consumedTotem = consumedCopy;
                    cir.setReturnValue(true);
                }
            }
        }

        if (!cir.getReturnValue()) {
            this.pruebaNo1$consumedTotem = ItemStack.EMPTY;
            if (!source.isIn(net.minecraft.registry.tag.DamageTypeTags.BYPASSES_INVULNERABILITY)
                    && AstralitaCromicaArmorItem.tryTriggerMiracleLonTotem((LivingEntity) (Object) this, source)) {
                cir.setReturnValue(true);
                return;
            }
            if ((Object) this instanceof ServerPlayerEntity serverPlayer
                    && DownedStateManager.tryEnterDownedState(serverPlayer, source)) {
                this.setHealth(2.0F);
                cir.setReturnValue(true);
            }
            return;
        }
        if (this.pruebaNo1$consumedTotem.isEmpty()) {
            return;
        }

        ItemStack totemStack = this.pruebaNo1$consumedTotem;
        this.pruebaNo1$consumedTotem = ItemStack.EMPTY;

        // Ajustar curación, absorción y bonos según el tótem personalizado
        TotemEffectsHelper.applyCustomTotemBonuses((LivingEntity) (Object) this, totemStack);
        if ((Object) this instanceof ServerPlayerEntity sp
                && pruebano1.modid.world.ModAdvancements.isModTotem(totemStack.getItem())) {
            pruebano1.modid.world.ModAdvancements.grant(sp, "totem_bolsillo");
        }

        // Anuncio en el chat y sonido global de explosión en el servidor
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            MinecraftServer server = serverWorld.getServer();
            String playerName = this.getDisplayName().getString();
            String totemName = totemStack.getName().getString();

            String description = playerName + " consumió " + totemName;
            Formatting color;
            if (totemStack.isOf(ModItem.NAZITOTEM)) {
                color = Formatting.RED;
            } else if (totemStack.isOf(ModItem.ISRATOTEM)) {
                color = Formatting.AQUA;
            } else if (totemStack.isOf(ModItem.CUACKTOTEM)) {
                color = Formatting.YELLOW;
            } else if (totemStack.isOf(ModItem.SIXTOTEM)) {
                color = Formatting.GREEN;
            } else if (totemStack.isOf(ModItem.TECLATOTEM)) {
                color = Formatting.DARK_GREEN;
            } else if (totemStack.isOf(ModItem.LONTOTEM)) {
                color = Formatting.LIGHT_PURPLE;
            } else {
                color = Formatting.GOLD;
            }

            Text chatMessage = Text.literal("[Tótem] ").formatted(Formatting.DARK_RED, Formatting.RESET)
                    .append(Text.literal(description).formatted(color));

            // Enviar mensaje a todos los jugadores en el chat
            server.getPlayerManager().broadcast(chatMessage, false);

            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                player.playSoundToPlayer(SoundEvents.ITEM_MACE_SMASH_GROUND_HEAVY, SoundCategory.PLAYERS, 1.5F, 0.85F);
                player.playSoundToPlayer(SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, SoundCategory.PLAYERS, 1.3F, 0.70F);
                player.playSoundToPlayer(SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS, 1.2F, 0.75F);

                player.playSoundToPlayer(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.PLAYERS, 1.4F, 0.60F);
                player.playSoundToPlayer(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.PLAYERS, 1.4F, 0.65F);
                player.playSoundToPlayer(SoundEvents.ENTITY_DRAGON_FIREBALL_EXPLODE, SoundCategory.PLAYERS, 1.2F, 0.75F);
            }
        }
    }
}
