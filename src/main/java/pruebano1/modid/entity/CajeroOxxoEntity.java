package pruebano1.modid.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.village.Merchant;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;
import pruebano1.modid.world.DungeonProgressionState;

import java.util.List;
import java.util.Optional;

public class CajeroOxxoEntity extends PathAwareEntity implements Merchant {

    private static final List<String> QUIPS = List.of(
            "Apurale w, casi acaba mi turno. Aun no hay otra caja.",
            "¿Gustas redondear tus centavos? Aceptamos Tony Coins y Esmeraldas.",
            "Ya llegó el café Andatti recién hecho y las Maruchan calientitas.",
            "Sí hay sistema hoy, lleva tus botanas o cambia Esmeraldas por Tony Coins para probar suerte en Draftea."
    );

    @Nullable
    private PlayerEntity customer;
    @Nullable
    private TradeOfferList offers;
    @Nullable
    private Vec3d storeAnchor;
    private int ambientCooldown = 200;

    public CajeroOxxoEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
        this.experiencePoints = 0;
        this.setPersistent();
    }

    public static DefaultAttributeContainer.Builder createCajeroAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.MAX_HEALTH, 40.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.22D)
                .add(EntityAttributes.FOLLOW_RANGE, 16.0D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    public void anchorAtStore(Vec3d pos, float yaw) {
        this.storeAnchor = pos;
        this.refreshPositionAndAngles(pos.x, pos.y, pos.z, yaw, 0.0F);
        this.setBodyYaw(yaw);
        this.setHeadYaw(yaw);
        this.setPersistent();
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(1, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.add(2, new WanderAroundFarGoal(this, 0.55D) {
            @Override
            public boolean canStart() {
                return CajeroOxxoEntity.this.storeAnchor == null && super.canStart();
            }
        });
        this.goalSelector.add(3, new LookAroundGoal(this));
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        if (this.storeAnchor != null) {
            double distSq = this.squaredDistanceTo(this.storeAnchor);
            if (distSq > 9.0D) {
                this.setPosition(this.storeAnchor.x, this.storeAnchor.y, this.storeAnchor.z);
                this.setVelocity(Vec3d.ZERO);
            } else if (distSq > 2.25D && this.getNavigation().isIdle()) {
                this.getNavigation().startMovingTo(this.storeAnchor.x, this.storeAnchor.y, this.storeAnchor.z, 0.65D);
            }
        }
        if (this.ambientCooldown > 0) {
            this.ambientCooldown--;
        } else {
            this.ambientCooldown = 480 + world.random.nextInt(320);
            PlayerEntity nearest = world.getClosestPlayer(this, 6.5D);
            if (nearest instanceof ServerPlayerEntity sp && !sp.isSpectator() && this.customer == null) {
                String line = QUIPS.get(world.random.nextInt(QUIPS.size()));
                sp.sendMessage(Text.literal("[Cajero OXXO] ").formatted(Formatting.RED)
                        .append(Text.literal(line).formatted(Formatting.YELLOW)), false);
                world.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.ENTITY_VILLAGER_AMBIENT, SoundCategory.NEUTRAL, 0.55F, 1.05F);
            }
        }
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (!this.isAlive() || (player.isSneaking() && player.isCreative())) {
            return super.interactMob(player, hand);
        }
        if (this.getWorld().isClient()) {
            return ActionResult.SUCCESS;
        }
        if (player instanceof ServerPlayerEntity serverPlayer) {
            DungeonProgressionState.unlockEntryByLupa(serverPlayer.getServer(), serverPlayer, "entity_cajero_oxxo", "Cajero del OXXO");
        }
        if (this.customer != null && this.customer != player) {
            player.sendMessage(Text.literal("Ahorita te atiendo joven, pasa a la fila.").formatted(Formatting.YELLOW), true);
            return ActionResult.SUCCESS;
        }
        this.setCustomer(player);
        enforceFixedPrices(this.getOffers());
        this.sendOffers(player, Text.literal("OXXO · Caja 1").formatted(Formatting.RED), 0);
        return ActionResult.SUCCESS;
    }

    @Override
    public TradeOfferList getOffers() {
        if (this.offers == null) {
            this.offers = buildOxxoOffers();
        }
        enforceFixedPrices(this.offers);
        return this.offers;
    }

    private static TradeOfferList buildOxxoOffers() {
        TradeOfferList list = new TradeOfferList();
        list.add(offerCoin(2, new ItemStack(ModItem.CAFE_ANDATTI, 2), 64));
        list.add(offerCoin(2, new ItemStack(ModItem.HOTDOG_VIKINGO, 3), 64));
        list.add(offerCoin(2, new ItemStack(ModItem.SOPA_MARUCHAN, 3), 64));
        list.add(offerCoin(1, new ItemStack(ModItem.REFRESCO_LATA, 4), 64));
        list.add(offerCoin(1, new ItemStack(ModItem.GALLETA_RELLENA, 4), 64));
        list.add(offerCoin(1, new ItemStack(ModItem.DONA_GLASEADA, 4), 64));
        list.add(offerCoin(1, new ItemStack(ModItem.PAPAS_FRITAS, 4), 64));
        list.add(offerCoin(2, new ItemStack(ModItem.REBANADA_PIZZA, 3), 64));
        list.add(offerCoin(1, new ItemStack(Items.BREAD, 4), 64));
        list.add(offerCoin(1, new ItemStack(Items.APPLE, 3), 64));
        list.add(offerCoin(1, new ItemStack(Items.COOKIE, 6), 64));
        list.add(offerCoin(1, new ItemStack(Items.TORCH, 8), 64));
        list.add(new TradeOffer(new TradedItem(Items.EMERALD, 35), Optional.empty(), new ItemStack(ModItem.TONY_COIN, 1), 64, 0, 0.0F));
        list.add(new TradeOffer(new TradedItem(Items.DIAMOND, 8), Optional.empty(), new ItemStack(ModItem.TONY_COIN, 1), 64, 0, 0.0F));
        return list;
    }

    private static void enforceFixedPrices(@Nullable TradeOfferList list) {
        if (list == null) {
            return;
        }
        for (TradeOffer offer : list) {
            offer.clearSpecialPrice();
        }
    }

    private static TradeOffer offerCoin(int coins, ItemStack result, int maxUses) {
        return new TradeOffer(new TradedItem(ModItem.TONY_COIN, coins), Optional.empty(), result, maxUses, 0, 0.0F);
    }

    @Override
    public void setCustomer(@Nullable PlayerEntity customer) {
        this.customer = customer;
    }

    @Override
    public @Nullable PlayerEntity getCustomer() {
        return this.customer;
    }

    @Override
    public void setOffersFromServer(TradeOfferList offers) {
        enforceFixedPrices(offers);
        this.offers = offers;
    }

    @Override
    public void trade(TradeOffer offer) {
        offer.use();
        offer.clearSpecialPrice();
        this.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7F, 1.25F);
    }

    @Override
    public void onSellingItem(ItemStack stack) {
    }

    @Override
    public int getExperience() {
        return 0;
    }

    @Override
    public void setExperienceFromServer(int experience) {
    }

    @Override
    public boolean isLeveledMerchant() {
        return false;
    }

    @Override
    public SoundEvent getYesSound() {
        return SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
    }

    @Override
    public boolean isClient() {
        return this.getWorld().isClient();
    }

    @Override
    public boolean canInteract(PlayerEntity player) {
        return this.customer == player && this.isAlive() && player.squaredDistanceTo(this) <= 8.0D * 8.0D;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.customer != null && !this.getWorld().isClient()
                && (!this.customer.isAlive() || this.customer.isRemoved() || this.customer.squaredDistanceTo(this) > 8.0D * 8.0D)) {
            this.customer = null;
        }
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (source.isOf(DamageTypes.OUT_OF_WORLD) || source.isOf(DamageTypes.GENERIC_KILL)) {
            return super.damage(world, source, amount);
        }
        if (source.getAttacker() instanceof PlayerEntity player && player.isCreative()) {
            return super.damage(world, source, amount);
        }
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushAway(Entity entity) {
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    public boolean cannotDespawn() {
        return true;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_VILLAGER_DEATH;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        if (this.storeAnchor != null) {
            nbt.putDouble("StoreX", this.storeAnchor.x);
            nbt.putDouble("StoreY", this.storeAnchor.y);
            nbt.putDouble("StoreZ", this.storeAnchor.z);
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("StoreX")) {
            this.storeAnchor = new Vec3d(nbt.getDouble("StoreX"), nbt.getDouble("StoreY"), nbt.getDouble("StoreZ"));
        }
    }
}
