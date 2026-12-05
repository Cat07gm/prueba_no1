package pruebano1.modid.entity;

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
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.village.Merchant;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModItem;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Entidad personalizada del mod. */
public class MaduroEntity extends PathAwareEntity implements GeoEntity, Merchant {

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    @Nullable
    private PlayerEntity customer;
    @Nullable
    private TradeOfferList offers;
    private int lockFeedbackCooldownTicks = 0;

    public MaduroEntity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
        this.setPersistent();
        this.experiencePoints = 0;
    }

    public static DefaultAttributeContainer.Builder createMaduroAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.MAX_HEALTH, 40.0D)
                .add(EntityAttributes.MOVEMENT_SPEED, 0.22D)
                .add(EntityAttributes.FOLLOW_RANGE, 16.0D)
                .add(EntityAttributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.add(1, new WanderAroundFarGoal(this, 0.42D));
        this.goalSelector.add(2, new LookAroundGoal(this));
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        if (this.lockFeedbackCooldownTicks > 0) {
            this.lockFeedbackCooldownTicks--;
        }
        if (this.customer != null && (!this.customer.isAlive() || this.squaredDistanceTo(this.customer) > 64.0D)) {
            this.customer = null;
        }
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND || !this.isAlive()) {
            return ActionResult.PASS;
        }
        if (this.getWorld().isClient()) {
            return ActionResult.SUCCESS;
        }
        if (player instanceof net.minecraft.server.network.ServerPlayerEntity sp) {
            pruebano1.modid.world.DungeonProgressionState.recordNpcDiscoveredForPlayer(sp, "entity_maduro");
            if (pruebano1.modid.world.StoryDialogueManager.isPlayerInStoryBox(sp)) {
                return ActionResult.SUCCESS;
            }
            if (!pruebano1.modid.world.WhiteHousePrisonManager.arePrisonerInteractionsUnlocked(sp.getServer())) {
                if (this.lockFeedbackCooldownTicks <= 0) {
                    this.lockFeedbackCooldownTicks = 20;
                    pruebano1.modid.world.WhiteHousePrisonManager.tryBlockPrisonerInteraction(sp, "Nicolás Maduro");
                }
                return ActionResult.SUCCESS;
            }
        }
        if (this.canInteract(player)) {
            this.setCustomer(player);
            this.sendOffers(player, this.getDisplayName(), 1);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void setCustomer(@Nullable PlayerEntity customer) {
        this.customer = customer;
    }

    @Nullable
    @Override
    public PlayerEntity getCustomer() {
        return this.customer;
    }

    @Override
    public TradeOfferList getOffers() {
        if (this.offers == null || this.offers.size() < 3) {
            this.offers = new TradeOfferList();
            this.offers.add(new TradeOffer(
                    new TradedItem(ModItem.DOLAR_ESTADOUNIDENSE, 1),
                    new ItemStack(ModItem.BOLIVAR_VENEZOLANO, 1),
                    Integer.MAX_VALUE,
                    0,
                    0.0F
            ));
            this.offers.add(new TradeOffer(
                    new TradedItem(ModItem.BOLIVAR_VENEZOLANO, 16),
                    new ItemStack(ModItem.SALARIADO_MINIMO, 1),
                    Integer.MAX_VALUE,
                    0,
                    0.0F
            ));
            this.offers.add(new TradeOffer(
                    new TradedItem(ModItem.DOLAR_ESTADOUNIDENSE, 12),
                    java.util.Optional.of(new TradedItem(ModItem.REFINED_SCARLET_INGOT, 4)),
                    new ItemStack(ModItem.PRESIDENTIAL_SNIPER_BOW, 1),
                    Integer.MAX_VALUE,
                    0,
                    0.0F
            ));
        }
        return this.offers;
    }

    @Override
    public void setOffersFromServer(TradeOfferList offers) {
        this.offers = offers;
    }

    @Override
    public void trade(TradeOffer offer) {
        offer.resetUses();
        this.playSound(this.getYesSound(), 0.9F, 1.0F);
    }

    @Override
    public void onSellingItem(ItemStack stack) {
        if (!this.getWorld().isClient() && this.ambientSoundChance > -this.getMinAmbientSoundDelay() + 20) {
            this.ambientSoundChance = -this.getMinAmbientSoundDelay();
            this.playSound(this.getYesSound(), 0.9F, 1.0F);
        }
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
    public boolean canRefreshTrades() {
        return false;
    }

    @Override
    public SoundEvent getYesSound() {
        return SoundEvents.ENTITY_VILLAGER_YES;
    }

    @Override
    public boolean isClient() {
        return this.getWorld().isClient();
    }

    @Override
    public boolean canInteract(PlayerEntity player) {
        if (!this.getWorld().isClient() && player instanceof net.minecraft.server.network.ServerPlayerEntity sp) {
            if (!pruebano1.modid.world.WhiteHousePrisonManager.arePrisonerInteractionsUnlocked(sp.getServer())
                    || pruebano1.modid.world.StoryDialogueManager.isPlayerInStoryBox(sp)) {
                return false;
            }
        }
        return this.isAlive()
                && (this.customer == null || this.customer == player)
                && this.squaredDistanceTo(player) <= 64.0D;
    }

    @Override
    public boolean cannotDespawn() {
        return true;
    }

    @Override
    public boolean canImmediatelyDespawn(double distanceSquared) {
        return false;
    }

    @Override
    public boolean isFireImmune() {
        return true;
    }

    @Override
    public boolean isImmuneToExplosion(Explosion explosion) {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (source.isOf(DamageTypes.OUT_OF_WORLD) || source.isOf(DamageTypes.GENERIC_KILL)) {
            return super.damage(world, source, amount);
        }
        return false;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main_controller", 4, state -> {
            if (state.isMoving()) {
                return state.setAndContinue(WALK_ANIM);
            }
            return state.setAndContinue(IDLE_ANIM);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }
}
