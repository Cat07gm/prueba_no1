package pruebano1.modid.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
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

public class TaqueroEntity extends PathAwareEntity implements Merchant {

    private static final List<String> QUIPS = List.of(
            "¡Pásele güero, sí hay de pastor con piña, birria calientita, suadero y asada!",
            "¿Con todo o sin cebolla, joven? Aquí no se cierra ni de madrugada.",
            "¡Lléguele a los tacos recién salidos del comal, aceptamos Esmeraldas y Tony Coins!",
            "Échele limón y aguacate al gusto, joven; de aquí nadie se va con hambre."
    );

    @Nullable
    private PlayerEntity customer;
    @Nullable
    private TradeOfferList offers;
    @Nullable
    private Vec3d standAnchor;
    private float anchorYaw = 0.0F;
    private int ambientCooldown = 240;

    public TaqueroEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
        this.experiencePoints = 0;
        this.setPersistent();
    }

    public static DefaultAttributeContainer.Builder createTaqueroAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.MAX_HEALTH, 40.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.0D)
                .add(EntityAttributes.FOLLOW_RANGE, 16.0D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    public void anchorAtStand(Vec3d pos, float yaw) {
        this.standAnchor = pos;
        this.anchorYaw = yaw;
        this.refreshPositionAndAngles(pos.x, pos.y, pos.z, yaw, 0.0F);
        this.setBodyYaw(yaw);
        this.setHeadYaw(yaw);
        this.setVelocity(Vec3d.ZERO);
        this.setPersistent();
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(1, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.add(2, new LookAroundGoal(this));
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        if (this.standAnchor == null) {
            this.standAnchor = this.getPos();
            this.anchorYaw = this.getYaw();
        }
        pinToStand();

        if (this.ambientCooldown > 0) {
            this.ambientCooldown--;
        } else {
            this.ambientCooldown = 500 + world.random.nextInt(300);
            PlayerEntity nearest = world.getClosestPlayer(this, 6.5D);
            if (nearest instanceof ServerPlayerEntity sp && !sp.isSpectator() && this.customer == null) {
                String line = QUIPS.get(world.random.nextInt(QUIPS.size()));
                sp.sendMessage(Text.literal("[El Taquero] ").formatted(Formatting.GOLD)
                        .append(Text.literal(line).formatted(Formatting.YELLOW)), false);
                world.playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.ENTITY_VILLAGER_AMBIENT, SoundCategory.NEUTRAL, 0.55F, 0.98F);
            }
        }
    }

    private void pinToStand() {
        this.getNavigation().stop();
        if (this.standAnchor != null && this.squaredDistanceTo(this.standAnchor) > 0.0025D) {
            this.setPosition(this.standAnchor.x, this.standAnchor.y, this.standAnchor.z);
        }
        Vec3d vel = this.getVelocity();
        if (vel.x != 0.0D || vel.z != 0.0D || vel.y > 0.0D) {
            this.setVelocity(0.0D, Math.min(0.0D, vel.y), 0.0D);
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
            DungeonProgressionState.unlockEntryByLupa(serverPlayer.getServer(), serverPlayer, "entity_el_taquero", "El Taquero");
        }
        if (this.customer != null && this.customer != player) {
            player.sendMessage(Text.literal("Aguántame tantito güero, estoy despachando otra orden.").formatted(Formatting.YELLOW), true);
            return ActionResult.SUCCESS;
        }
        this.setCustomer(player);
        enforceFixedPrices(this.getOffers());
        this.sendOffers(player, Text.literal("Taquería · El Taquero").formatted(Formatting.GOLD), 0);
        return ActionResult.SUCCESS;
    }

    @Override
    public TradeOfferList getOffers() {
        if (this.offers == null) {
            this.offers = buildTaqueroOffers();
        }
        enforceFixedPrices(this.offers);
        return this.offers;
    }

    private static TradeOfferList buildTaqueroOffers() {
        TradeOfferList list = new TradeOfferList();
        // Tacos por Esmeraldas
        list.add(offerEmerald(3, new ItemStack(ModItem.TACO_CARNE_ASADA, 2), 64));
        list.add(offerEmerald(3, new ItemStack(ModItem.TACO_AL_PASTOR, 2), 64));
        list.add(offerEmerald(4, new ItemStack(ModItem.TACO_DE_BIRRIA, 2), 64));
        list.add(offerEmerald(3, new ItemStack(ModItem.TACO_DE_SUADERO, 2), 64));
        // Tacos por Tony Coins
        list.add(offerCoin(1, new ItemStack(ModItem.TACO_CARNE_ASADA, 2), 64));
        list.add(offerCoin(1, new ItemStack(ModItem.TACO_AL_PASTOR, 2), 64));
        list.add(offerCoin(1, new ItemStack(ModItem.TACO_DE_BIRRIA, 2), 64));
        list.add(offerCoin(1, new ItemStack(ModItem.TACO_DE_SUADERO, 2), 64));
        // Complementos y bebidas
        list.add(offerEmerald(2, new ItemStack(ModItem.BROCHETA_ASADA, 2), 64));
        list.add(offerEmerald(2, new ItemStack(ModItem.AGUACATE, 3), 64));
        list.add(offerEmerald(1, new ItemStack(ModItem.LIMON, 4), 64));
        list.add(offerCoin(1, new ItemStack(ModItem.AGUA_DE_COCO, 3), 64));
        list.add(offerCoin(1, new ItemStack(ModItem.REFRESCO_LATA, 4), 64));
        // Compra de insumos frescos
        list.add(new TradeOffer(new TradedItem(Items.BEEF, 6), Optional.empty(), new ItemStack(Items.EMERALD, 1), 64, 0, 0.0F));
        list.add(new TradeOffer(new TradedItem(Items.PORKCHOP, 6), Optional.empty(), new ItemStack(Items.EMERALD, 1), 64, 0, 0.0F));
        list.add(new TradeOffer(new TradedItem(Items.WHEAT, 16), Optional.empty(), new ItemStack(Items.EMERALD, 1), 64, 0, 0.0F));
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

    private static TradeOffer offerEmerald(int emeralds, ItemStack result, int maxUses) {
        return new TradeOffer(new TradedItem(Items.EMERALD, emeralds), Optional.empty(), result, maxUses, 0, 0.0F);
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
        this.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.7F, 1.15F);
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
        if (!this.getWorld().isClient()) {
            pinToStand();
            if (this.customer != null
                    && (!this.customer.isAlive() || this.customer.isRemoved() || this.customer.squaredDistanceTo(this) > 8.0D * 8.0D)) {
                this.customer = null;
            }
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
    public void takeKnockback(double strength, double x, double z) {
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
        if (this.standAnchor != null) {
            nbt.putBoolean("HasAnchor", true);
            nbt.putDouble("StandX", this.standAnchor.x);
            nbt.putDouble("StandY", this.standAnchor.y);
            nbt.putDouble("StandZ", this.standAnchor.z);
            nbt.putFloat("StandYaw", this.anchorYaw);
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.getBoolean("HasAnchor") || nbt.contains("StandX")) {
            this.standAnchor = new Vec3d(nbt.getDouble("StandX"), nbt.getDouble("StandY"), nbt.getDouble("StandZ"));
            this.anchorYaw = nbt.getFloat("StandYaw");
        }
    }
}
