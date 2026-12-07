package pruebano1.modid.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.village.Merchant;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

public class TonyFase1Entity extends TonyCasinoNpcEntity implements Merchant {

    public static final int ACTION_SHAKE_DRINKS = 0;
    public static final int ACTION_WIPE_GLASS = 1;
    public static final int ACTION_IDLE = 2;

    private static final TrackedData<Integer> ACTION_MODE = DataTracker.registerData(
            TonyFase1Entity.class, TrackedDataHandlerRegistry.INTEGER
    );

    private static final RawAnimation SHAKE_ANIM = RawAnimation.begin().thenLoop("shake_drinks");
    private static final RawAnimation WIPE_ANIM = RawAnimation.begin().thenLoop("wipe_glass");
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");

    private int cycleTicks = 0;

    // Tienda del bar (como un aldeano): quién está comprando y el menú
    @Nullable
    private PlayerEntity customer;
    @Nullable
    private TradeOfferList offers;

    public TonyFase1Entity(EntityType<? extends PathAwareEntity> entityType, World world) {
        super(entityType, world);
    }

    public static DefaultAttributeContainer.Builder createTonyFase1Attributes() {
        return createTonyNpcAttributes(true);
    }

    @Override
    protected boolean isStationaryNpc() {
        return true;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(ACTION_MODE, ACTION_SHAKE_DRINKS);
    }

    @Override
    protected void initGoals() {
    }

    public int getActionMode() {
        return this.dataTracker.get(ACTION_MODE);
    }

    public void setActionMode(int mode) {
        int clamped = (mode < ACTION_SHAKE_DRINKS || mode > ACTION_IDLE) ? ACTION_SHAKE_DRINKS : mode;
        this.dataTracker.set(ACTION_MODE, clamped);
    }

    @Override
    protected void mobTick(ServerWorld world) {
        super.mobTick(world);
        this.cycleTicks++;

        // 0..119 ticks (6s): batir bebidas con coctelera
        // 120..239 ticks (6s): limpiar vaso con paño
        // 240..299 ticks (3s): postura relajada mirando la barra
        int phase = Math.floorMod(this.cycleTicks, 300);
        int desiredMode;
        if (phase < 120) {
            desiredMode = ACTION_SHAKE_DRINKS;
        } else if (phase < 240) {
            desiredMode = ACTION_WIPE_GLASS;
        } else {
            desiredMode = ACTION_IDLE;
        }

        if (this.getActionMode() != desiredMode) {
            this.setActionMode(desiredMode);
        }
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("ActionMode", this.getActionMode());
        nbt.putInt("CycleTicks", this.cycleTicks);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.setActionMode(nbt.getInt("ActionMode"));
        this.cycleTicks = nbt.getInt("CycleTicks");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 6, state -> {
            int mode = this.getActionMode();
            if (mode == ACTION_WIPE_GLASS) {
                state.setAndContinue(WIPE_ANIM);
            } else if (mode == ACTION_IDLE) {
                state.setAndContinue(IDLE_ANIM);
            } else {
                state.setAndContinue(SHAKE_ANIM);
            }
            return PlayState.CONTINUE;
        }));
    }

    // Tienda del Lounge Bar: comida y bebidas a cambio de Tony Coins

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (!this.isAlive() || (player.isSneaking() && player.isCreative())) {
            return super.interactMob(player, hand);
        }
        if (this.getWorld().isClient()) {
            return ActionResult.SUCCESS;
        }
        if (player instanceof net.minecraft.server.network.ServerPlayerEntity serverPlayer) {
            pruebano1.modid.world.DungeonProgressionState.recordNpcDiscoveredForPlayer(serverPlayer, "entity_tony_fase1");
        }
        // Sesión independiente por jugador para que los ~4 MoMos compren al mismo tiempo
        net.minecraft.village.SimpleMerchant session = new net.minecraft.village.SimpleMerchant(player) {
            @Override
            public void trade(TradeOffer offer) {
                super.trade(offer);
                if (player instanceof net.minecraft.server.network.ServerPlayerEntity sp) {
                    pruebano1.modid.world.ModAdvancements.grant(sp, "casino_barra_libre");
                }
            }
        };
        session.getOffers().addAll(TonyBarTrades.create());
        session.sendOffers(player, Text.literal("Lounge Bar - Tony").formatted(Formatting.DARK_PURPLE), 0);
        return ActionResult.SUCCESS;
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
    public TradeOfferList getOffers() {
        if (this.offers == null) {
            this.offers = TonyBarTrades.create();
        }
        return this.offers;
    }

    @Override
    public void setOffersFromServer(TradeOfferList offers) {
        this.offers = offers;
    }

    @Override
    public void trade(TradeOffer offer) {
        offer.use();
        this.playSound(SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6F, 1.2F);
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
}
