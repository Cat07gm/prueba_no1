package pruebano1.modid.mixin;

import net.minecraft.entity.EntityData;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.VillagerData;
import net.minecraft.world.LocalDifficulty;
import net.minecraft.world.ServerWorldAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pruebano1.modid.village.IsraelitaNames;
import pruebano1.modid.village.ModVillagers;
import pruebano1.modid.village.NetanyahuTradesHelper;

import java.util.UUID;

/**
 * Confiere nombres comunes israelíes emparejados por skin a los Israelitas,
 * cambia automáticamente a "Netanyahu" cuando toman el trabajo de Primer Ministro,
 * respeta etiquetas de nombre del jugador y rellena los intercambios de Netanyahu.
 */
@Mixin(VillagerEntity.class)
public abstract class VillagerIsraelitaMixin {

    @Unique
    private static final String TAG_AUTO_NETANYAHU = "AutoNamedNetanyahu";

    @Unique
    private static final String TAG_AUTO_ISRAELITA = "AutoNamedIsraelita";

    @Unique
    private boolean pruebaNo1$autoNamedNetanyahu = false;

    @Unique
    private boolean pruebaNo1$autoNamedIsraelita = false;

    @Unique
    private UUID pruebaNo1$namedForUuid = null;

    @Inject(method = "initialize", at = @At("TAIL"))
    private void pruebaNo1$onInitialize(
            ServerWorldAccess world,
            LocalDifficulty difficulty,
            SpawnReason spawnReason,
            EntityData entityData,
            CallbackInfoReturnable<EntityData> cir) {
        VillagerEntity self = (VillagerEntity) (Object) this;
        if (!self.getWorld().isClient()) {
            this.pruebaNo1$syncVillagerName(self, self.getVillagerData());
        }
    }

    @Inject(method = "mobTick", at = @At("HEAD"))
    private void pruebaNo1$ensureIsraeliNameInTick(ServerWorld world, CallbackInfo ci) {
        VillagerEntity self = (VillagerEntity) (Object) this;
        if (!self.getUuid().equals(this.pruebaNo1$namedForUuid)) {
            this.pruebaNo1$syncVillagerName(self, self.getVillagerData());
        }
    }

    @Inject(method = "setVillagerData", at = @At("TAIL"))
    private void pruebaNo1$onVillagerDataChanged(VillagerData data, CallbackInfo ci) {
        VillagerEntity self = (VillagerEntity) (Object) this;
        if (this.pruebaNo1$namedForUuid != null && !self.getWorld().isClient()) {
            this.pruebaNo1$syncVillagerName(self, data);
        }
    }

    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void pruebaNo1$writeAutoNameFlag(NbtCompound nbt, CallbackInfo ci) {
        VillagerEntity self = (VillagerEntity) (Object) this;
        if (this.pruebaNo1$autoNamedIsraelita) {
            String expected = IsraelitaNames.pickForUuid(self.getUuid());
            if (!self.hasCustomName() || !expected.equals(self.getCustomName().getString())) {
                this.pruebaNo1$autoNamedIsraelita = false;
            }
        }
        if (this.pruebaNo1$autoNamedNetanyahu) {
            if (!self.hasCustomName() || !"Netanyahu".equals(self.getCustomName().getString())) {
                this.pruebaNo1$autoNamedNetanyahu = false;
            }
        }
        if (this.pruebaNo1$autoNamedNetanyahu) {
            nbt.putBoolean(TAG_AUTO_NETANYAHU, true);
        }
        if (this.pruebaNo1$autoNamedIsraelita) {
            nbt.putBoolean(TAG_AUTO_ISRAELITA, true);
        }
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void pruebaNo1$readAutoNameFlag(NbtCompound nbt, CallbackInfo ci) {
        this.pruebaNo1$autoNamedNetanyahu = nbt.getBoolean(TAG_AUTO_NETANYAHU);
        this.pruebaNo1$autoNamedIsraelita = nbt.getBoolean(TAG_AUTO_ISRAELITA);
        VillagerEntity self = (VillagerEntity) (Object) this;
        if (!self.getWorld().isClient()) {
            this.pruebaNo1$syncVillagerName(self, self.getVillagerData());
        }
    }

    @Inject(method = "fillRecipes", at = @At("HEAD"), cancellable = true)
    private void pruebaNo1$fillPrimeMinisterOffers(CallbackInfo ci) {
        VillagerEntity self = (VillagerEntity) (Object) this;
        if (self.getVillagerData().getProfession() == ModVillagers.PRIMER_MINISTRO
                && self.getWorld() instanceof ServerWorld serverWorld) {
            NetanyahuTradesHelper.syncOffers(serverWorld, self, self.getOffers());
            ci.cancel();
        }
    }

    @Inject(method = "interactMob", at = @At("HEAD"))
    private void pruebaNo1$ensurePrimeMinisterOffersOnInteract(
            PlayerEntity player,
            Hand hand,
            CallbackInfoReturnable<ActionResult> cir) {
        VillagerEntity self = (VillagerEntity) (Object) this;
        if (!self.getWorld().isClient()
                && !self.isBaby()
                && self.getVillagerData().getProfession() == ModVillagers.PRIMER_MINISTRO
                && self.getWorld() instanceof ServerWorld serverWorld) {
            NetanyahuTradesHelper.syncOffers(serverWorld, self, self.getOffers());
        }
    }

    @Inject(method = "afterUsing", at = @At("TAIL"))
    private void pruebaNo1$onPrimeMinisterTradeUsed(TradeOffer offer, CallbackInfo ci) {
        VillagerEntity self = (VillagerEntity) (Object) this;
        if (!self.getWorld().isClient()
                && self.getVillagerData().getProfession() == ModVillagers.PRIMER_MINISTRO
                && self.getWorld() instanceof ServerWorld serverWorld) {
            NetanyahuTradesHelper.onOfferUsed(serverWorld, self, offer);
        }
    }

    @Inject(method = "restock", at = @At("TAIL"))
    private void pruebaNo1$onPrimeMinisterRestock(CallbackInfo ci) {
        VillagerEntity self = (VillagerEntity) (Object) this;
        if (!self.getWorld().isClient()
                && self.getVillagerData().getProfession() == ModVillagers.PRIMER_MINISTRO
                && self.getWorld() instanceof ServerWorld serverWorld) {
            NetanyahuTradesHelper.syncOffers(serverWorld, self, self.getOffers());
        }
    }

    @Unique
    private void pruebaNo1$syncVillagerName(VillagerEntity self, VillagerData data) {
        UUID uuid = self.getUuid();
        String expectedIsraeliName = IsraelitaNames.pickForUuid(uuid);

        if (self.hasCustomName()) {
            String current = self.getCustomName().getString();
            if (!this.pruebaNo1$autoNamedIsraelita && !this.pruebaNo1$autoNamedNetanyahu) {
                this.pruebaNo1$namedForUuid = uuid;
                return;
            }
            if (this.pruebaNo1$autoNamedIsraelita
                    && uuid.equals(this.pruebaNo1$namedForUuid)
                    && !current.equals(expectedIsraeliName)) {
                this.pruebaNo1$autoNamedIsraelita = false;
                return;
            }
            if (this.pruebaNo1$autoNamedNetanyahu
                    && uuid.equals(this.pruebaNo1$namedForUuid)
                    && !"Netanyahu".equals(current)) {
                this.pruebaNo1$autoNamedNetanyahu = false;
                return;
            }
        }

        if (data.getProfession() == ModVillagers.PRIMER_MINISTRO) {
            if (!self.hasCustomName() || !"Netanyahu".equals(self.getCustomName().getString())) {
                self.setCustomName(Text.literal("Netanyahu"));
            }
            this.pruebaNo1$autoNamedNetanyahu = true;
            this.pruebaNo1$autoNamedIsraelita = false;
            this.pruebaNo1$namedForUuid = uuid;
        } else {
            if (!self.hasCustomName() || !expectedIsraeliName.equals(self.getCustomName().getString())) {
                self.setCustomName(Text.literal(expectedIsraeliName));
            }
            this.pruebaNo1$autoNamedIsraelita = true;
            this.pruebaNo1$autoNamedNetanyahu = false;
            this.pruebaNo1$namedForUuid = uuid;
        }
    }
}
