package pruebano1.modid.entity;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import pruebano1.modid.ModItem;
import pruebano1.modid.ModParticles;
import pruebano1.modid.world.DailyMissionManager;

import java.util.function.BooleanSupplier;

/**
 * Máscara flotante interactuable de Lon Terry colocada afuera de la entrada de la Torre ADN del Lobby.
 * Al hacer clic derecho verifica y entrega las recompensas secretas de la misión diaria real del jugador.
 */
public class LonTerryMaskShrineEntity extends Entity {

    /** Hook inicializado en el cliente para mostrar aura extra cuando el jugador tiene recompensa lista. */
    public static BooleanSupplier clientReadyChecker = () -> false;

    public LonTerryMaskShrineEntity(EntityType<? extends LonTerryMaskShrineEntity> type, World world) {
        super(type, world);
        this.noClip = true;
        this.setNoGravity(true);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
    }

    @Override
    public boolean canHit() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean isCollidable() {
        return false;
    }

    @Override
    public boolean isFireImmune() {
        return true;
    }

    @Override
    public boolean damage(ServerWorld world, DamageSource source, float amount) {
        if (source.isOf(DamageTypes.OUT_OF_WORLD)) {
            this.discard();
            return true;
        }
        return false;
    }

    @Override
    public ActionResult interact(PlayerEntity player, Hand hand) {
        if (player.getStackInHand(hand).isOf(ModItem.LUPA)) {
            return ActionResult.PASS;
        }
        if (this.getWorld().isClient()) {
            return ActionResult.SUCCESS;
        }
        if (hand == Hand.MAIN_HAND && player instanceof ServerPlayerEntity serverPlayer) {
            DailyMissionManager.handleMaskShrineInteract(serverPlayer, this);
            return ActionResult.SUCCESS;
        }
        return ActionResult.CONSUME;
    }

    @Override
    public void tick() {
        super.baseTick();
        World world = this.getWorld();
        if (world.isClient() && world.isPlayerInRange(this.getX(), this.getY(), this.getZ(), 32.0D)) {
            boolean ready = clientReadyChecker != null && clientReadyChecker.getAsBoolean();
            Random random = world.getRandom();
            if (this.age % (ready ? 3 : 9) == 0) {
                double ox = (random.nextDouble() - 0.5D) * 0.7D;
                double oy = 0.25D + random.nextDouble() * 0.55D;
                double oz = (random.nextDouble() - 0.5D) * 0.7D;
                world.addParticle(
                        ready ? ModParticles.ASTRALITA_STAR : ParticleTypes.END_ROD,
                        this.getX() + ox,
                        this.getY() + oy,
                        this.getZ() + oz,
                        0.0D,
                        0.025D,
                        0.0D
                );
            }
        }
    }
}
