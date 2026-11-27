package pruebano1.modid.entity;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.FlyingItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.thrown.ThrownItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.compat.WaystonesIntegration;
import pruebano1.modid.item.JotwilsScarletArmorItem;
import pruebano1.modid.world.CisternaStructure;
import pruebano1.modid.world.DrafteaCasinoManager;
import pruebano1.modid.world.PalacioNacionalStructure;

import java.util.List;

/**
 * Nuevo proyectil "Bola de Hielo" (usado en "La Bola de Hielo Ráfaga", en "Una Bola de Hielo" gigante
 * y también arrojadizo por el jugador):
 * - Parecido a una bola de nieve pero con textura de hielo cristalino y sonidos de hielo al impactar.
 * - Modo Ráfaga: causa un daño un poco más fuerte que la Toalla Kotex (11.0F = 5.5 corazones en Fase 1,
 *   13.0F = 6.5 corazones en Fase 2; la Toalla Kotex hace 8.0F / 9.6F) y aplica Lentitud/Congelación.
 * - Modo Gigante ("Una Bola de Hielo"): proyectil masivo cargado durante el audio del Sol/Bola de Hielo
 *   que al impactar desata una gran explosión de hielo, causando muchísimo daño (28.0F / 32.0F) y empujando
 *   fuertemente al jugador y a todo lo que esté alrededor.
 */
public class IceBallProjectileEntity extends ThrownItemEntity implements FlyingItemEntity {

    private static final TrackedData<Boolean> GIANT = DataTracker.registerData(
            IceBallProjectileEntity.class,
            TrackedDataHandlerRegistry.BOOLEAN
    );

    private static final BlockStateParticleEffect PACKED_ICE_PARTICLE =
            new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.PACKED_ICE.getDefaultState());
    private static final BlockStateParticleEffect BLUE_ICE_PARTICLE =
            new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.BLUE_ICE.getDefaultState());
    private static final DustParticleEffect ICE_GLOW_DUST = new DustParticleEffect(0x66D9FF, 1.5F);

    private float hitDamage = 11.0F; // Un poco más fuerte que la Toalla Kotex (8.0F)
    private boolean phase2Enhanced = false;

    public IceBallProjectileEntity(EntityType<? extends ThrownItemEntity> entityType, World world) {
        super(entityType, world);
    }

    public IceBallProjectileEntity(World world, LivingEntity owner, ItemStack stack, float hitDamage, boolean giant) {
        super(giant ? ModEntities.GIANT_ICE_BALL_PROJECTILE : ModEntities.ICE_BALL_PROJECTILE, owner, world, stack);
        this.hitDamage = hitDamage;
        this.dataTracker.set(GIANT, giant);
        if (giant) {
            this.setNoGravity(true);
        }
    }

    public IceBallProjectileEntity(World world, double x, double y, double z, ItemStack stack) {
        super(ModEntities.ICE_BALL_PROJECTILE, x, y, z, world, stack);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(GIANT, false);
    }

    public boolean isGiant() {
        return this.dataTracker.get(GIANT);
    }

    public void setPhase2Enhanced(boolean phase2Enhanced) {
        this.phase2Enhanced = phase2Enhanced;
    }

    public boolean isPhase2Enhanced() {
        return this.phase2Enhanced;
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putBoolean("Phase2Enhanced", this.phase2Enhanced);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        this.phase2Enhanced = nbt.getBoolean("Phase2Enhanced");
    }

    @Override
    protected Item getDefaultItem() {
        return ModItem.ICE_BALL;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.getWorld() instanceof ServerWorld serverWorld) {
            if (this.isGiant()) {
                // Estela intensa de la Gran Bola de Hielo ("Una Bola de Hielo")
                serverWorld.spawnParticles(
                        ParticleTypes.SNOWFLAKE,
                        this.getX(), this.getY() + 0.4D, this.getZ(),
                        8, 0.55D, 0.55D, 0.55D, 0.04D
                );
                serverWorld.spawnParticles(
                        BLUE_ICE_PARTICLE,
                        this.getX(), this.getY() + 0.4D, this.getZ(),
                        6, 0.45D, 0.45D, 0.45D, 0.08D
                );
                serverWorld.spawnParticles(
                        ICE_GLOW_DUST,
                        this.getX(), this.getY() + 0.4D, this.getZ(),
                        5, 0.4D, 0.4D, 0.4D, 0.02D
                );
            } else if (this.age % 2 == 0) {
                // Estela ligera de escarcha en la ráfaga de bolas de hielo
                serverWorld.spawnParticles(
                        ParticleTypes.SNOWFLAKE,
                        this.getX(), this.getY(), this.getZ(),
                        1, 0.08D, 0.08D, 0.08D, 0.01D
                );
            }

            if (this.age > 160) {
                this.discard();
            }
        }
    }

    @Override
    protected void onEntityHit(EntityHitResult entityHitResult) {
        super.onEntityHit(entityHitResult);
        Entity hitEntity = entityHitResult.getEntity();
        Entity owner = this.getOwner();

        if (hitEntity == owner || (owner instanceof JoseTorresEntity && hitEntity instanceof JoseTorresEntity)) {
            return;
        }

        if (this.getWorld() instanceof ServerWorld serverWorld) {
            if (this.isGiant()) {
                detonateGiantIceBall(serverWorld, hitEntity.getPos());
            } else {
                applyNormalIceBallImpact(serverWorld, hitEntity);
            }
            this.discard();
        }
    }

    @Override
    protected void onBlockHit(BlockHitResult blockHitResult) {
        super.onBlockHit(blockHitResult);
        if (this.getWorld() instanceof ServerWorld serverWorld) {
            Vec3d hitPos = blockHitResult.getPos();
            if (this.isGiant()) {
                detonateGiantIceBall(serverWorld, hitPos);
            } else {
                // Sonidos y partículas de hielo al chocar contra un bloque
                serverWorld.playSound(
                        null, hitPos.x, hitPos.y, hitPos.z,
                        SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.HOSTILE, 0.95F, 1.25F
                );
                serverWorld.spawnParticles(
                        PACKED_ICE_PARTICLE,
                        hitPos.x, hitPos.y + 0.1D, hitPos.z,
                        10, 0.2D, 0.2D, 0.2D, 0.08D
                );
                serverWorld.spawnParticles(
                        ParticleTypes.SNOWFLAKE,
                        hitPos.x, hitPos.y + 0.1D, hitPos.z,
                        6, 0.2D, 0.2D, 0.2D, 0.03D
                );
                if (this.phase2Enhanced) {
                    freezeGroundAroundImpact(serverWorld, BlockPos.ofFloored(hitPos.x, hitPos.y, hitPos.z), 2);
                }
            }
            this.discard();
        }
    }

    /**
     * Impacto de una bola de hielo normal (de "La Bola de Hielo Ráfaga" o lanzada por el jugador):
     * - Daño un poco más fuerte que la Toalla Kotex (11.0F / 13.0F frente a 8.0F / 9.6F).
     * - Sonidos de hielo rompiéndose y congelación + Lentitud.
     */
    private void applyNormalIceBallImpact(ServerWorld serverWorld, Entity hitEntity) {
        Entity owner = this.getOwner();
        hitEntity.damage(
                serverWorld,
                this.getDamageSources().thrown(this, owner != null ? owner : this),
                this.hitDamage
        );

        if (hitEntity instanceof LivingEntity living) {
            if (JotwilsScarletArmorItem.hasFullSet(living)) {
                serverWorld.spawnParticles(
                        ParticleTypes.FLAME,
                        living.getX(), living.getBodyY(0.5D), living.getZ(),
                        5, 0.25D, 0.3D, 0.25D, 0.03D
                );
                serverWorld.spawnParticles(
                        ParticleTypes.SMOKE,
                        living.getX(), living.getBodyY(0.5D), living.getZ(),
                        5, 0.25D, 0.3D, 0.25D, 0.02D
                );
            } else if (owner instanceof JoseTorresEntity || this.phase2Enhanced) {
                boolean fullScarlet = JotwilsScarletArmorItem.hasFullNormalScarlet(living);
                int slowDuration = this.phase2Enhanced ? 130 : 100;
                int slowAmp = this.phase2Enhanced ? (fullScarlet ? 4 : 3) : (fullScarlet ? 3 : 2);
                int extraFreezeTicks = this.phase2Enhanced ? (fullScarlet ? 340 : 240) : (fullScarlet ? 260 : 170);
                float freezeDmg = this.phase2Enhanced ? (fullScarlet ? 7.5F : 3.5F) : (fullScarlet ? 4.5F : 2.0F);

                living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, slowDuration, slowAmp), owner);
                living.setFrozenTicks(Math.min(
                        living.getMinFreezeDamageTicks() + extraFreezeTicks,
                        living.getFrozenTicks() + extraFreezeTicks
                ));
                living.damage(serverWorld, serverWorld.getDamageSources().freeze(), freezeDmg);
            } else {
                living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 20 * 4, 1), owner);
                living.setFrozenTicks(Math.min(living.getMinFreezeDamageTicks() + 100, living.getFrozenTicks() + 120));
            }
        }
        if (this.phase2Enhanced) {
            freezeGroundAroundImpact(serverWorld, hitEntity.getBlockPos(), 2);
        }

        serverWorld.playSound(
                null, hitEntity.getX(), hitEntity.getY(), hitEntity.getZ(),
                SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.HOSTILE, 1.25F, 1.15F
        );
        serverWorld.playSound(
                null, hitEntity.getX(), hitEntity.getY(), hitEntity.getZ(),
                SoundEvents.ENTITY_PLAYER_HURT_FREEZE, SoundCategory.HOSTILE, 1.2F, 1.0F
        );
        serverWorld.spawnParticles(
                PACKED_ICE_PARTICLE,
                hitEntity.getX(), hitEntity.getBodyY(0.5D), hitEntity.getZ(),
                16, 0.3D, 0.35D, 0.3D, 0.1D
        );
        serverWorld.spawnParticles(
                ParticleTypes.SNOWFLAKE,
                hitEntity.getX(), hitEntity.getBodyY(0.5D), hitEntity.getZ(),
                12, 0.35D, 0.35D, 0.35D, 0.05D
        );
    }

    /**
     * Explosión masiva del 4.º ataque especial "Una Bola de Hielo":
     * - Causa muchísimo daño al jugador más cercano y a las entidades alrededor (radio de 7.5 bloques).
     * - Empuja muchísimo a todo lo que está alrededor y aplica congelación intensa + efectos especiales de hielo.
     */
    private void detonateGiantIceBall(ServerWorld serverWorld, Vec3d center) {
        Entity owner = this.getOwner();

        serverWorld.playSound(
                null, center.x, center.y, center.z,
                SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.HOSTILE, 2.5F, 0.8F
        );
        serverWorld.playSound(
                null, center.x, center.y, center.z,
                SoundEvents.BLOCK_GLASS_BREAK, SoundCategory.HOSTILE, 2.5F, 0.65F
        );
        serverWorld.playSound(
                null, center.x, center.y, center.z,
                SoundEvents.ENTITY_PLAYER_HURT_FREEZE, SoundCategory.HOSTILE, 2.2F, 0.85F
        );

        serverWorld.spawnParticles(
                ParticleTypes.EXPLOSION_EMITTER,
                center.x, center.y + 0.5D, center.z,
                2, 0.4D, 0.4D, 0.4D, 0.0D
        );
        serverWorld.spawnParticles(
                BLUE_ICE_PARTICLE,
                center.x, center.y + 0.8D, center.z,
                this.phase2Enhanced ? 140 : 85,
                this.phase2Enhanced ? 3.8D : 2.2D,
                1.6D,
                this.phase2Enhanced ? 3.8D : 2.2D,
                0.28D
        );
        serverWorld.spawnParticles(
                PACKED_ICE_PARTICLE,
                center.x, center.y + 0.8D, center.z,
                this.phase2Enhanced ? 110 : 65,
                this.phase2Enhanced ? 3.5D : 2.0D,
                1.4D,
                this.phase2Enhanced ? 3.5D : 2.0D,
                0.22D
        );
        serverWorld.spawnParticles(
                ParticleTypes.SNOWFLAKE,
                center.x, center.y + 1.0D, center.z,
                this.phase2Enhanced ? 160 : 90,
                this.phase2Enhanced ? 4.4D : 2.5D,
                1.8D,
                this.phase2Enhanced ? 4.4D : 2.5D,
                0.16D
        );
        serverWorld.spawnParticles(
                ICE_GLOW_DUST,
                center.x, center.y + 1.0D, center.z,
                this.phase2Enhanced ? 85 : 50,
                this.phase2Enhanced ? 4.0D : 2.2D,
                1.4D,
                this.phase2Enhanced ? 4.0D : 2.2D,
                0.06D
        );

        // Convertir el terreno alrededor del impacto en hielo y nieve (radio 5 en Fase 1, expandido a radio 11 en Fase 2 Jhoseph towers)
        int conversionRadius = this.phase2Enhanced ? 11 : 5;
        freezeGroundAroundImpact(serverWorld, BlockPos.ofFloored(center.x, center.y, center.z), conversionRadius);

        double radius = this.phase2Enhanced ? 10.0D : 7.5D;
        Box area = new Box(
                center.x - radius, center.y - 4.0D, center.z - radius,
                center.x + radius, center.y + 6.0D, center.z + radius
        );
        List<LivingEntity> victims = serverWorld.getEntitiesByClass(
                LivingEntity.class,
                area,
                e -> e != owner && !(e instanceof JoseTorresEntity) && e.isAlive() && !e.isSpectator()
        );

        for (LivingEntity victim : victims) {
            double dist = Math.sqrt(victim.squaredDistanceTo(center));
            if (dist > radius) {
                continue;
            }
            // Daño masivo directo y por proximidad (hasta 28-32 puntos = 14-16 corazones)
            float falloff = (float) Math.max(0.55D, 1.0D - (dist / (radius * 1.4D)));
            float finalDamage = this.hitDamage * falloff;

            victim.damage(
                    serverWorld,
                    this.getDamageSources().thrown(this, owner != null ? owner : this),
                    finalDamage
            );
            if (!JotwilsScarletArmorItem.hasFullSet(victim)) {
                boolean fullScarlet = JotwilsScarletArmorItem.hasFullNormalScarlet(victim);
                int slowDuration = this.phase2Enhanced ? 180 : 140;
                int slowAmp = fullScarlet ? 4 : (this.phase2Enhanced ? 3 : 2);
                int freezeTarget = victim.getMinFreezeDamageTicks() + (this.phase2Enhanced ? 360 : 240);
                float freezeBonus = (this.phase2Enhanced
                        ? (fullScarlet ? 12.0F : 6.5F)
                        : (fullScarlet ? 8.0F : 4.0F)) * falloff;

                victim.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, slowDuration, slowAmp), owner);
                victim.setFrozenTicks(Math.max(victim.getFrozenTicks(), freezeTarget));
                victim.damage(serverWorld, serverWorld.getDamageSources().freeze(), freezeBonus);
            }

            // Gran empuje radial a todo lo que está alrededor
            Vec3d diff = victim.getPos().subtract(center);
            Vec3d horiz = new Vec3d(diff.x, 0.0D, diff.z);
            if (horiz.lengthSquared() < 0.001D) {
                horiz = new Vec3d(1.0D, 0.0D, 0.0D);
            } else {
                horiz = horiz.normalize();
            }
            double pushStrength = 2.45D * falloff;
            victim.setVelocity(horiz.x * pushStrength, 0.82D, horiz.z * pushStrength);
            victim.velocityModified = true;
            if (victim instanceof ServerPlayerEntity serverPlayer) {
                serverPlayer.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(serverPlayer));
            }
        }
    }

    /**
     * Convierte todo alrededor del punto de impacto de "Una Bola de Hielo" en hielo (Hielo Azul, Hielo Compacto,
     * Hielo normal, Bloques de Nieve) y capas de nieve según el radio indicado (5 en Fase 1, 11 en Fase 2 Jhoseph towers),
     * respetando bloques indestructibles como el Cassete de Podcast, Buzón de Jefri, Bedrock o zonas protegidas del Casino/Lobby.
     */
    private void freezeGroundAroundImpact(ServerWorld world, BlockPos centerPos, int r) {
        int maxDy = Math.max(3, r / 2);
        double coreRadiusSq = (r * 0.42D) * (r * 0.42D);
        double midRadiusSq = (r * 0.72D) * (r * 0.72D);
        BlockPos.Mutable mpos = new BlockPos.Mutable();

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double distSq = dx * dx + dz * dz;
                if (distSq > (r + 0.35D) * (r + 0.35D)) {
                    continue;
                }

                // Buscar el bloque de superficie más cercano a la altura del impacto
                for (int dy = maxDy; dy >= -maxDy; dy--) {
                    mpos.set(centerPos.getX() + dx, centerPos.getY() + dy, centerPos.getZ() + dz);
                    if (!canReplaceWithIceOrSnow(world, mpos)) {
                        continue;
                    }

                    BlockState state = world.getBlockState(mpos);
                    if (state.isOf(Blocks.WATER)) {
                        world.setBlockState(mpos, Blocks.ICE.getDefaultState());
                        break;
                    }

                    BlockPos abovePos = mpos.up();
                    BlockState aboveState = world.getBlockState(abovePos);
                    boolean exposedSurface = aboveState.isAir()
                            || aboveState.isReplaceable()
                            || aboveState.isOf(Blocks.SNOW)
                            || aboveState.isOf(Blocks.FIRE);

                    if (exposedSurface && !state.isAir() && !state.isReplaceable() && !state.isOf(Blocks.SNOW)) {
                        BlockState frozenBlock;
                        if (distSq <= coreRadiusSq) {
                            // Núcleo del impacto: hielo azul en Fase 2, hielo compacto y hielo puro
                            float roll = this.random.nextFloat();
                            if (this.phase2Enhanced && roll < 0.35F) {
                                frozenBlock = Blocks.BLUE_ICE.getDefaultState();
                            } else if (roll < 0.75F) {
                                frozenBlock = Blocks.PACKED_ICE.getDefaultState();
                            } else {
                                frozenBlock = Blocks.ICE.getDefaultState();
                            }
                        } else if (distSq <= midRadiusSq) {
                            frozenBlock = (this.random.nextFloat() < 0.65F)
                                    ? Blocks.PACKED_ICE.getDefaultState()
                                    : Blocks.ICE.getDefaultState();
                        } else {
                            // Borde del área: mezcla de hielo, hielo compacto y bloque de nieve
                            float roll = this.random.nextFloat();
                            if (roll < 0.45F) {
                                frozenBlock = Blocks.ICE.getDefaultState();
                            } else if (roll < 0.75F) {
                                frozenBlock = Blocks.SNOW_BLOCK.getDefaultState();
                            } else {
                                frozenBlock = Blocks.PACKED_ICE.getDefaultState();
                            }
                        }

                        world.setBlockState(mpos, frozenBlock);

                        // Colocar capa de nieve encima si el bloque superior está libre o es reemplazable
                        if (canReplaceWithIceOrSnow(world, abovePos)
                                && (aboveState.isAir() || aboveState.isReplaceable() || aboveState.isOf(Blocks.FIRE))
                                && this.random.nextFloat() < 0.75F) {
                            BlockState snowLayer = Blocks.SNOW.getDefaultState();
                            if (snowLayer.canPlaceAt(world, abovePos)) {
                                world.setBlockState(abovePos, snowLayer);
                            }
                        }
                        break;
                    }
                }
            }
        }
    }

    private static boolean canReplaceWithIceOrSnow(ServerWorld world, BlockPos pos) {
        if (DrafteaCasinoManager.isProtectedBlock(world, pos)
                || PalacioNacionalStructure.isPosInPalacioNacional(world, pos)
                || CisternaStructure.isPosInCisterna(world, pos)
                || WaystonesIntegration.isUnbreakableWaystone(world, pos)) {
            return false;
        }
        BlockState state = world.getBlockState(pos);
        if (state.isOf(ModBlocks.PODCAST_CASSETTE)
                || state.isOf(ModBlocks.JEFRI_MAILBOX)
                || state.isOf(ModBlocks.WHITE_HOUSE_MAILBOX)
                || state.isOf(ModBlocks.AMLO_STATUE)
                || state.isOf(ModBlocks.CASILLA_ELECTORAL)) {
            return false;
        }
        if (world.getBlockEntity(pos) != null) {
            return false;
        }
        // No reemplazar bloques indestructibles (bedrock, barreras, portales, etc.)
        return state.getHardness(world, pos) >= 0.0F;
    }
}
