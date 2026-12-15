package pruebano1.modid.item;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Unit;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.ModParticles;
import pruebano1.modid.ModSounds;
import pruebano1.modid.entity.CharlieKirkEntity;
import pruebano1.modid.entity.DonaldTrumpEntity;
import pruebano1.modid.entity.FerOvillaEntity;
import pruebano1.modid.entity.JefriPensteinEntity;
import pruebano1.modid.entity.PiDidiEntity;
import pruebano1.modid.entity.ValentinaPrietaEntity;
import pruebano1.modid.entity.VitorJugoEntity;
import pruebano1.modid.entity.WhiteHouseGuardEntity;
import pruebano1.modid.entity.YostinBiberEntity;
import pruebano1.modid.network.DungeonBowArrowSyncPayload;
import pruebano1.modid.world.AnoritaCraftLockHelper;
import pruebano1.modid.world.AntiLonTerryDungeonManager;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.DungeonProgressionState.DungeonStage;
import pruebano1.modid.world.StoryDialogueManager;
import pruebano1.modid.world.StoryProgressionState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Arco personalizado escalado por etapa de dungeon. */
public class DungeonBowItem extends BowItem {

    public enum Kind {
        SCARLET(
                "scarlet_bow", 15, 3.15F, 2.5D, 0.05D, 0.15F, 0, false,
                Formatting.RED, "tooltip.prueba_no1.scarlet_bow"
        ),
        JOTWILS_ACOUSTIC(
                "jotwils_acoustic_bow", 17, 3.35F, 2.9D, 0.048D, 0.16F, 0, false,
                Formatting.GOLD, "tooltip.prueba_no1.jotwils_acoustic_bow"
        ),
        PRESIDENTIAL_SNIPER(
                "presidential_sniper_bow", 23, 4.30F, 3.1D, 0.022D, 0.24F, 1, false,
                Formatting.BLUE, "tooltip.prueba_no1.presidential_sniper_bow"
        ),
        SALARIO_IMPERIAL(
                "salario_imperial_bow", 18, 3.60F, 3.4D, 0.044D, 0.16F, 0, false,
                Formatting.GREEN, "tooltip.prueba_no1.salario_imperial_bow"
        ),
        ANORITA_SONIC(
                "anorita_sonic_bow", 16, 3.85F, 3.8D, 0.036D, 0.17F, 1, true,
                Formatting.LIGHT_PURPLE, "tooltip.prueba_no1.anorita_sonic_bow"
        ),
        ASTRALITA_ANTI(
                "astralita_anti_bow", 13, 4.55F, 4.3D, 0.018D, 0.20F, 2, false,
                Formatting.AQUA, "tooltip.prueba_no1.astralita_anti_bow"
        );

        private final String entryId;
        private final int fullDrawTicks;
        private final float projectileSpeed;
        private final double baseArrowDamage;
        private final double arrowGravity;
        private final float fovZoomFactor;
        private final int bonusPierce;
        private final boolean ignoresWaterDrag;
        private final Formatting accentColor;
        private final String tooltipPrefix;

        Kind(
                String entryId,
                int fullDrawTicks,
                float projectileSpeed,
                double baseArrowDamage,
                double arrowGravity,
                float fovZoomFactor,
                int bonusPierce,
                boolean ignoresWaterDrag,
                Formatting accentColor,
                String tooltipPrefix
        ) {
            this.entryId = entryId;
            this.fullDrawTicks = fullDrawTicks;
            this.projectileSpeed = projectileSpeed;
            this.baseArrowDamage = baseArrowDamage;
            this.arrowGravity = arrowGravity;
            this.fovZoomFactor = fovZoomFactor;
            this.bonusPierce = bonusPierce;
            this.ignoresWaterDrag = ignoresWaterDrag;
            this.accentColor = accentColor;
            this.tooltipPrefix = tooltipPrefix;
        }
    }

    private static final double SNIPER_LONG_RANGE_SQ = 14.0D * 14.0D;
    private static final long IMPERIAL_ABSORPTION_COOLDOWN_TICKS = 100L;
    private static final int TUNE_ICE_BALL_COST = 4;
    private static final int TUNE_FIRE_BALL_COST = 2;
    private static final int ANORITA_RITUAL_INGOT_COST = 3;
    private static final int ANORITA_RITUAL_ECHO_COST = 4;
    private static final int ANORITA_RITUAL_BOLT_COST = 8;
    private static final int ANORITA_RITUAL_XP_LEVELS = 10;
    private static final double SNIPER_TRIAL_MIN_DIST = 22.0D;
    private static final int SNIPER_TRIAL_MIN_POWER = 8;
    private static final int SNIPER_TRIAL_REQUIRED_HITS = 3;
    private static final long SNIPER_TRIAL_WINDOW_TICKS = 1800L;
    private static final int SNIPER_REFINED_COST = 4;
    private static final int SNIPER_SPYGLASS_COST = 1;
    private static final int SNIPER_CROSSBOW_COST = 1;
    private static final int SNIPER_CREDENTIAL_COST = 1;
    private static final int ANTI_INGOT_COST = 2;
    private static final int ANTI_FULGURITE_COST = 1;

    public static final int ABILITY_SCARLET = 1;
    public static final int ABILITY_JOTWILS_ACOUSTIC = 1 << 1;
    public static final int ABILITY_PRESIDENTIAL_SNIPER = 1 << 2;
    public static final int ABILITY_SALARIO_IMPERIAL = 1 << 3;
    public static final int ABILITY_ANORITA_SONIC = 1 << 4;
    private static final float CHROMIC_ABILITY_PROC_CHANCE = 0.35F;
    private static final int MAX_PENDING_CLIENT_ARROW_SYNCS = 256;

    private record SniperTrialState(int hits, long lastHitTick, RegistryKey<World> dim) {}

    private static final DustParticleEffect SCARLET_DUST = new DustParticleEffect(0xDC2626, 1.15F);
    private static final DustParticleEffect PRESIDENTIAL_BLUE_DUST = new DustParticleEffect(0x1D4ED8, 1.10F);
    private static final DustParticleEffect PRESIDENTIAL_WHITE_DUST = new DustParticleEffect(0xF8FAFC, 1.00F);
    private static final DustParticleEffect PRESIDENTIAL_RED_DUST = new DustParticleEffect(0xDC2626, 1.10F);
    private static final DustParticleEffect IMPERIAL_EMERALD_DUST = new DustParticleEffect(0x10B981, 1.15F);
    private static final DustParticleEffect IMPERIAL_CYAN_DUST = new DustParticleEffect(0x38BDF8, 1.10F);
    private static final DustParticleEffect ANORITA_VIOLET_DUST = new DustParticleEffect(0xA855F7, 1.15F);
    private static final DustParticleEffect ANTI_CYAN_DUST = new DustParticleEffect(0x59C1EB, 1.25F);
    private static final DustParticleEffect ANTI_PURPLE_DUST = new DustParticleEffect(0xA855F7, 1.25F);
    private static final DustParticleEffect ANTI_GOLD_DUST = new DustParticleEffect(0xFBBF24, 1.15F);

    private static final Map<UUID, Long> LAST_IMPERIAL_ABSORPTION_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Integer> ACOUSTIC_SHOT_COUNTER = new ConcurrentHashMap<>();
    private static final Map<UUID, SniperTrialState> SNIPER_TRIAL_PROGRESS = new ConcurrentHashMap<>();
    private static final ThreadLocal<Integer> ACTIVE_SHOT_ABILITY_MASK = ThreadLocal.withInitial(() -> 0);
    private static final Map<Integer, DungeonBowArrowSyncPayload> PENDING_CLIENT_ARROW_SYNC = new ConcurrentHashMap<>();

    private final Kind kind;

    public DungeonBowItem(Kind kind, Item.Settings settings) {
        super(settings);
        this.kind = kind;
    }

    public static @Nullable DungeonBowItem getByKind(@Nullable Kind kind) {
        if (kind == null) {
            return null;
        }
        Item item = switch (kind) {
            case SCARLET -> ModItem.SCARLET_BOW;
            case JOTWILS_ACOUSTIC -> ModItem.JOTWILS_ACOUSTIC_BOW;
            case PRESIDENTIAL_SNIPER -> ModItem.PRESIDENTIAL_SNIPER_BOW;
            case SALARIO_IMPERIAL -> ModItem.SALARIO_IMPERIAL_BOW;
            case ANORITA_SONIC -> ModItem.ANORITA_SONIC_BOW;
            case ASTRALITA_ANTI -> ModItem.ASTRALITA_ANTI_BOW;
        };
        return item instanceof DungeonBowItem bow ? bow : null;
    }

    public static void putPendingClientArrowSync(@Nullable DungeonBowArrowSyncPayload payload) {
        if (payload == null) {
            return;
        }
        if (PENDING_CLIENT_ARROW_SYNC.size() >= MAX_PENDING_CLIENT_ARROW_SYNCS) {
            PENDING_CLIENT_ARROW_SYNC.clear();
        }
        PENDING_CLIENT_ARROW_SYNC.put(payload.entityId(), payload);
    }

    public static @Nullable DungeonBowArrowSyncPayload consumePendingClientArrowSync(int entityId) {
        return PENDING_CLIENT_ARROW_SYNC.remove(entityId);
    }

    public static void clearClientCaches() {
        PENDING_CLIENT_ARROW_SYNC.clear();
    }

    private static int rollChromicAbilities(Random random) {
        int mask = 0;
        if (random.nextFloat() < CHROMIC_ABILITY_PROC_CHANCE) mask |= ABILITY_SCARLET;
        if (random.nextFloat() < CHROMIC_ABILITY_PROC_CHANCE) mask |= ABILITY_JOTWILS_ACOUSTIC;
        if (random.nextFloat() < CHROMIC_ABILITY_PROC_CHANCE) mask |= ABILITY_PRESIDENTIAL_SNIPER;
        if (random.nextFloat() < CHROMIC_ABILITY_PROC_CHANCE) mask |= ABILITY_SALARIO_IMPERIAL;
        if (random.nextFloat() < CHROMIC_ABILITY_PROC_CHANCE) mask |= ABILITY_ANORITA_SONIC;
        return mask;
    }

    private static int getArrowAbilityMask(@Nullable PersistentProjectileEntity arrow) {
        return arrow instanceof DungeonBowArrowAccess access ? access.prueba_no1$getRolledAbilityMask() : 0;
    }

    public Kind getKind() {
        return this.kind;
    }

    public int getFullDrawTicks() {
        return this.kind.fullDrawTicks;
    }

    public float getFovZoomFactor() {
        return this.kind.fovZoomFactor;
    }

    public double getArrowGravity() {
        return this.kind.arrowGravity;
    }

    public double getArrowGravity(@Nullable PersistentProjectileEntity arrow) {
        if (this.kind == Kind.ASTRALITA_ANTI && (getArrowAbilityMask(arrow) & ABILITY_PRESIDENTIAL_SNIPER) != 0) {
            return 0.012D;
        }
        return this.kind.arrowGravity;
    }

    public boolean ignoresWaterDrag() {
        return this.kind.ignoresWaterDrag;
    }

    public boolean ignoresWaterDrag(@Nullable PersistentProjectileEntity arrow) {
        if (this.kind.ignoresWaterDrag) {
            return true;
        }
        return this.kind == Kind.ASTRALITA_ANTI && (getArrowAbilityMask(arrow) & ABILITY_ANORITA_SONIC) != 0;
    }

    public float getCustomPullProgress(int useTicks) {
        float f = (float) useTicks / (float) this.kind.fullDrawTicks;
        f = (f * f + f * 2.0F) / 3.0F;
        return Math.min(f, 1.0F);
    }

    @Override
    public int getRange() {
        return (this.kind == Kind.PRESIDENTIAL_SNIPER || this.kind == Kind.ASTRALITA_ANTI) ? 24 : 16;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (this.kind == Kind.ASTRALITA_ANTI) {
            user.setCurrentHand(hand);
            return ActionResult.CONSUME;
        }
        return super.use(world, user, hand);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        if (this.kind == Kind.SALARIO_IMPERIAL && world.getBlockState(pos).isOf(Blocks.CONDUIT)) {
            if (world.isClient()) {
                return ActionResult.SUCCESS;
            }
            if (world instanceof ServerWorld serverWorld && context.getPlayer() instanceof ServerPlayerEntity sp) {
                return trySubmergeAtConduit(serverWorld, pos, sp, context.getHand());
            }
        }
        if (this.kind == Kind.ANORITA_SONIC && world.getBlockState(pos).isOf(Blocks.LIGHTNING_ROD)) {
            if (world.isClient()) {
                return ActionResult.SUCCESS;
            }
            if (world instanceof ServerWorld serverWorld && context.getPlayer() instanceof ServerPlayerEntity sp) {
                return tryTransmuteAtLightningRod(serverWorld, pos, sp);
            }
        }
        return super.useOnBlock(context);
    }

    @Override
    public boolean onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (!(user instanceof PlayerEntity player)) {
            return false;
        }

        int useTicks = this.getMaxUseTime(stack, user) - remainingUseTicks;
        float pull = getCustomPullProgress(useTicks);
        if (pull < 0.1F) {
            return false;
        }

        ItemStack ammo = player.getProjectileType(stack);
        boolean usedSyntheticGlitchArrow = false;
        List<ItemStack> projectiles;

        if (this.kind == Kind.ASTRALITA_ANTI && (ammo.isEmpty() || ammo.isOf(Items.ARROW))) {
            usedSyntheticGlitchArrow = true;
            int count = world instanceof ServerWorld sw
                    ? EnchantmentHelper.getProjectileCount(sw, stack, player, 1)
                    : 1;
            projectiles = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                ItemStack synthetic = new ItemStack(Items.ARROW);
                synthetic.set(DataComponentTypes.INTANGIBLE_PROJECTILE, Unit.INSTANCE);
                projectiles.add(synthetic);
            }
        } else {
            if (ammo.isEmpty()) {
                return false;
            }
            projectiles = load(stack, ammo, player);
        }

        if (projectiles.isEmpty()) {
            return false;
        }

        boolean usedBienestarAmmo = !usedSyntheticGlitchArrow
                && projectiles.stream().anyMatch(p -> p.getItem() instanceof BienestarCardItem);

        if (world instanceof ServerWorld serverWorld) {
            boolean critical = pull >= 1.0F;
            int rolledMask = (this.kind == Kind.ASTRALITA_ANTI)
                    ? rollChromicAbilities(serverWorld.getRandom())
                    : 0;
            float shotSpeed = pull * this.kind.projectileSpeed
                    * ((this.kind == Kind.ASTRALITA_ANTI && (rolledMask & ABILITY_PRESIDENTIAL_SNIPER) != 0) ? 1.08F : 1.0F);

            ACTIVE_SHOT_ABILITY_MASK.set(rolledMask);
            try {
                this.shootAll(
                        serverWorld,
                        player,
                        player.getActiveHand(),
                        stack,
                        projectiles,
                        shotSpeed,
                        1.0F,
                        critical,
                        null
                );

                if (this.kind == Kind.JOTWILS_ACOUSTIC && critical && !stack.isEmpty()) {
                    int shotCount = ACOUSTIC_SHOT_COUNTER.merge(player.getUuid(), 1, Integer::sum);
                    if (shotCount % 3 == 0) {
                        spawnAcousticEncoreArrow(serverWorld, player, stack, pull);
                    }
                } else if (this.kind == Kind.ASTRALITA_ANTI && (rolledMask & ABILITY_JOTWILS_ACOUSTIC) != 0 && !stack.isEmpty()) {
                    spawnAcousticEncoreArrow(serverWorld, player, stack, pull);
                }

                if ((this.kind == Kind.SALARIO_IMPERIAL && pull >= 0.85F && !stack.isEmpty())
                        || (this.kind == Kind.ASTRALITA_ANTI && (rolledMask & ABILITY_SALARIO_IMPERIAL) != 0 && !stack.isEmpty())) {
                    spawnSalarioImperialSalvo(serverWorld, player, stack, pull, critical);
                }

                if (usedBienestarAmmo && (this.kind == Kind.SALARIO_IMPERIAL
                        || (this.kind == Kind.ASTRALITA_ANTI && (rolledMask & ABILITY_SALARIO_IMPERIAL) != 0))) {
                    grantImperialBienestarAbsorption(serverWorld, player);
                }

                if (this.kind == Kind.ASTRALITA_ANTI && rolledMask != 0) {
                    playChromicAbilityHintSounds(serverWorld, player, rolledMask);
                }
            } finally {
                ACTIVE_SHOT_ABILITY_MASK.set(0);
            }
        }

        playShootSound(world, player, pull);
        player.incrementStat(Stats.USED.getOrCreateStat(this));
        return true;
    }

    @Override
    protected ProjectileEntity createArrowEntity(
            World world,
            LivingEntity shooter,
            ItemStack weaponStack,
            ItemStack projectileStack,
            boolean critical
    ) {
        ProjectileEntity projectile = super.createArrowEntity(world, shooter, weaponStack, projectileStack, critical);
        if (projectile instanceof DungeonBowArrowAccess access) {
            int rolledMask = (this.kind == Kind.ASTRALITA_ANTI) ? ACTIVE_SHOT_ABILITY_MASK.get() : 0;
            int extraPierce = computeEffectiveBonusPierce(rolledMask);
            access.prueba_no1$configureDungeonBowArrow(this.kind, this.kind.baseArrowDamage, extraPierce, rolledMask);
        }
        return projectile;
    }

    private int computeEffectiveBonusPierce(int rolledMask) {
        int extraPierce = this.kind.bonusPierce;
        if (this.kind == Kind.ASTRALITA_ANTI) {
            if ((rolledMask & ABILITY_PRESIDENTIAL_SNIPER) != 0) {
                extraPierce += 1;
            }
            if ((rolledMask & ABILITY_ANORITA_SONIC) != 0) {
                extraPierce += 1;
            }
        }
        return extraPierce;
    }

    private void spawnAcousticEncoreArrow(ServerWorld world, PlayerEntity player, ItemStack bowStack, float pull) {
        ItemStack phantomAmmo = new ItemStack(Items.ARROW);
        phantomAmmo.set(DataComponentTypes.INTANGIBLE_PROJECTILE, Unit.INSTANCE);
        ProjectileEntity extra = super.createArrowEntity(world, player, bowStack, phantomAmmo, true);
        int rolledMask = (this.kind == Kind.ASTRALITA_ANTI) ? ACTIVE_SHOT_ABILITY_MASK.get() : 0;
        if (extra instanceof DungeonBowArrowAccess access) {
            access.prueba_no1$configureDungeonBowArrow(
                    this.kind,
                    this.kind.baseArrowDamage * 0.70D,
                    computeEffectiveBonusPierce(rolledMask),
                    rolledMask
            );
        }
        if (extra instanceof PersistentProjectileEntity persistent) {
            persistent.pickupType = PersistentProjectileEntity.PickupPermission.CREATIVE_ONLY;
        }
        float speed = pull * this.kind.projectileSpeed * 0.98F;
        ProjectileEntity.spawn(
                extra,
                world,
                phantomAmmo,
                p -> p.setVelocity(player, player.getPitch() - 0.8F, player.getYaw() + 1.8F, 0.0F, speed, 0.6F)
        );
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.PLAYERS, 0.75F, 1.45F);
    }

    private void spawnSalarioImperialSalvo(
            ServerWorld world,
            PlayerEntity player,
            ItemStack bowStack,
            float pull,
            boolean critical
    ) {
        ItemStack phantomAmmo = new ItemStack(Items.ARROW);
        phantomAmmo.set(DataComponentTypes.INTANGIBLE_PROJECTILE, Unit.INSTANCE);
        float sideSpeed = pull * this.kind.projectileSpeed * 0.96F;
        int rolledMask = (this.kind == Kind.ASTRALITA_ANTI) ? ACTIVE_SHOT_ABILITY_MASK.get() : 0;
        int effectivePierce = computeEffectiveBonusPierce(rolledMask);
        float[] yawOffsets = {-5.5F, 5.5F};
        for (float yawOffset : yawOffsets) {
            ProjectileEntity sideProj = super.createArrowEntity(world, player, bowStack, phantomAmmo, critical);
            if (sideProj instanceof DungeonBowArrowAccess access) {
                access.prueba_no1$configureDungeonBowArrow(
                        this.kind,
                        this.kind.baseArrowDamage * 0.50D,
                        effectivePierce,
                        rolledMask
                );
            }
            if (sideProj instanceof PersistentProjectileEntity persistent) {
                persistent.pickupType = PersistentProjectileEntity.PickupPermission.CREATIVE_ONLY;
            }
            ProjectileEntity.spawn(
                    sideProj,
                    world,
                    phantomAmmo,
                    p -> p.setVelocity(player, player.getPitch(), player.getYaw() + yawOffset, 0.0F, sideSpeed, 1.0F)
            );
        }
    }

    private static void playChromicAbilityHintSounds(ServerWorld world, PlayerEntity player, int rolledMask) {
        if ((rolledMask & ABILITY_SALARIO_IMPERIAL) != 0) {
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.45F, 1.30F);
        }
        if ((rolledMask & ABILITY_PRESIDENTIAL_SNIPER) != 0) {
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.GUARD_PISTOL_SHOT, SoundCategory.PLAYERS, 0.28F, 1.55F);
        }
        if ((rolledMask & ABILITY_ANORITA_SONIC) != 0) {
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_AMETHYST_CLUSTER_HIT, SoundCategory.PLAYERS, 0.45F, 1.35F);
        }
    }

    private static void grantImperialBienestarAbsorption(ServerWorld world, PlayerEntity player) {
        long now = world.getTime();
        Long prev = LAST_IMPERIAL_ABSORPTION_TICK.get(player.getUuid());
        if (prev == null || now < prev || now - prev >= IMPERIAL_ABSORPTION_COOLDOWN_TICKS) {
            LAST_IMPERIAL_ABSORPTION_TICK.put(player.getUuid(), now);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 6 * 20, 0, false, true, true));
        }
    }

    private void playShootSound(World world, PlayerEntity player, float pull) {
        float pitch = 1.0F / (world.getRandom().nextFloat() * 0.4F + 1.2F) + pull * 0.5F;
        SoundEvent sound = SoundEvents.ENTITY_ARROW_SHOOT;
        float volume = 1.0F;

        switch (this.kind) {
            case JOTWILS_ACOUSTIC -> {
                world.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BLOCK_NOTE_BLOCK_GUITAR.value(), SoundCategory.PLAYERS, 0.65F, 0.95F + pull * 0.35F);
            }
            case PRESIDENTIAL_SNIPER -> {
                pitch += 0.25F;
                world.playSound(null, player.getX(), player.getY(), player.getZ(),
                        ModSounds.GUARD_PISTOL_SHOT, SoundCategory.PLAYERS, 0.40F, 1.45F);
            }
            case SALARIO_IMPERIAL -> {
                world.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.55F, 1.25F);
            }
            case ANORITA_SONIC -> {
                world.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BLOCK_AMETHYST_CLUSTER_HIT, SoundCategory.PLAYERS, 0.65F, 1.30F);
            }
            case ASTRALITA_ANTI -> {
                pitch += 0.30F;
                world.playSound(null, player.getX(), player.getY(), player.getZ(),
                        ModSounds.ANTI_GLITCH_IMPACT, SoundCategory.PLAYERS, 0.45F, 1.45F);
            }
            default -> {
            }
        }
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                sound, SoundCategory.PLAYERS, volume, pitch);
    }

    public double getTargetDamageMultiplier(PersistentProjectileEntity arrow, Entity target) {
        if (target == null || !target.isAlive()) {
            return 1.0D;
        }
        return switch (this.kind) {
            case SCARLET -> isIslaPensteinEntity(target) ? 1.15D : 1.0D;
            case JOTWILS_ACOUSTIC -> JotwilsScarletSwordItem.isJoseTorresStageEntity(target) ? 1.15D : 1.0D;
            case PRESIDENTIAL_SNIPER -> {
                double mult = isCasaBlancaEntity(target) ? 1.12D : 1.0D;
                Entity owner = arrow.getOwner();
                if (owner != null && owner.squaredDistanceTo(target) >= SNIPER_LONG_RANGE_SQ) {
                    mult *= 1.25D;
                }
                yield mult;
            }
            case SALARIO_IMPERIAL, ANORITA_SONIC -> 1.0D;
            case ASTRALITA_ANTI -> {
                double mult = AntiLonTerryDungeonManager.isAntiTeam(target) ? 1.25D : 1.0D;
                int mask = getArrowAbilityMask(arrow);
                Entity owner = arrow.getOwner();
                if ((mask & ABILITY_SCARLET) != 0 && isIslaPensteinEntity(target)) {
                    mult *= 1.15D;
                }
                if ((mask & ABILITY_JOTWILS_ACOUSTIC) != 0 && JotwilsScarletSwordItem.isJoseTorresStageEntity(target)) {
                    mult *= 1.15D;
                }
                if ((mask & ABILITY_PRESIDENTIAL_SNIPER) != 0) {
                    if (isCasaBlancaEntity(target)) {
                        mult *= 1.12D;
                    }
                    if (owner != null && owner.squaredDistanceTo(target) >= SNIPER_LONG_RANGE_SQ) {
                        mult *= 1.25D;
                    }
                }
                if ((mask & ABILITY_ANORITA_SONIC) != 0
                        && (arrow.isTouchingWater() || target.isTouchingWater() || (owner != null && owner.isTouchingWater()))) {
                    mult *= 1.25D;
                }
                yield mult;
            }
        };
    }

    public void onArrowHitLiving(ServerWorld world, PersistentProjectileEntity arrow, LivingEntity target) {
        if (target == null || !target.isAlive()) {
            return;
        }
        Entity ownerEntity = arrow.getOwner();
        LivingEntity livingOwner = ownerEntity instanceof LivingEntity le ? le : null;

        switch (this.kind) {
            case SCARLET -> {
                if (arrow.isCritical()) {
                    applyScarletHitEffect(world, arrow, ownerEntity, target);
                }
            }
            case JOTWILS_ACOUSTIC -> {
                if (arrow.isCritical()) {
                    applyAcousticHitEffect(world, target);
                }
            }
            case PRESIDENTIAL_SNIPER -> {
                if (ownerEntity != null && ownerEntity.squaredDistanceTo(target) >= SNIPER_LONG_RANGE_SQ) {
                    applySniperHitVfx(world, target);
                }
            }
            case SALARIO_IMPERIAL -> {
                applyImperialHitEffect(world, arrow, ownerEntity, livingOwner, target, arrow.isCritical());
            }
            case ANORITA_SONIC -> {
                if (arrow.isCritical() && livingOwner != null) {
                    AnoritaSwordItem.triggerSonicCrystalPulse(world, livingOwner, target, null);
                }
            }
            case ASTRALITA_ANTI -> {
                if (livingOwner != null) {
                    float rawHitRef = (float) Math.max(8.0D, arrow.getDamage() * arrow.getVelocity().length());
                    AstralitaCromicaSwordItem.applyArmorPiercingBonus(world, livingOwner, target, rawHitRef);
                }
                if (AntiLonTerryDungeonManager.isAntiTeam(target)) {
                    world.spawnParticles(ModParticles.ASTRALITA_STAR, target.getX(), target.getBodyY(0.60D), target.getZ(),
                            8, 0.45D, 0.50D, 0.45D, 0.08D);
                    world.spawnParticles(ANTI_CYAN_DUST, target.getX(), target.getBodyY(0.55D), target.getZ(),
                            8, 0.35D, 0.45D, 0.35D, 0.04D);
                    world.spawnParticles(ANTI_PURPLE_DUST, target.getX(), target.getBodyY(0.55D), target.getZ(),
                            8, 0.35D, 0.45D, 0.35D, 0.04D);
                }
                int mask = getArrowAbilityMask(arrow);
                if ((mask & ABILITY_SCARLET) != 0 && target.isAlive()) {
                    applyScarletHitEffect(world, arrow, ownerEntity, target);
                }
                if ((mask & ABILITY_JOTWILS_ACOUSTIC) != 0 && target.isAlive()) {
                    applyAcousticHitEffect(world, target);
                }
                if ((mask & ABILITY_PRESIDENTIAL_SNIPER) != 0 && target.isAlive()) {
                    applySniperHitVfx(world, target);
                }
                if ((mask & ABILITY_SALARIO_IMPERIAL) != 0 && target.isAlive()) {
                    applyImperialHitEffect(world, arrow, ownerEntity, livingOwner, target, true);
                }
                if ((mask & ABILITY_ANORITA_SONIC) != 0 && livingOwner != null && target.isAlive()) {
                    AnoritaSwordItem.triggerSonicCrystalPulse(world, livingOwner, target, null);
                }
            }
        }
    }

    private static void applyScarletHitEffect(
            ServerWorld world,
            PersistentProjectileEntity arrow,
            @Nullable Entity ownerEntity,
            LivingEntity target
    ) {
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 80, 0, false, true, true));
        target.timeUntilRegen = 0;
        target.damage(world, world.getDamageSources().indirectMagic(arrow, ownerEntity), 2.0F);
        world.spawnParticles(SCARLET_DUST, target.getX(), target.getBodyY(0.55D), target.getZ(),
                10, 0.30D, 0.40D, 0.30D, 0.03D);
        world.spawnParticles(ParticleTypes.CRIT, target.getX(), target.getBodyY(0.55D), target.getZ(),
                6, 0.25D, 0.35D, 0.25D, 0.05D);
    }

    private static void applyAcousticHitEffect(ServerWorld world, LivingEntity target) {
        target.setOnFireFor(4.0F);
        target.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 60, 1, false, true, true));
        target.setFrozenTicks(Math.min(target.getMinFreezeDamageTicks() + 70, 220));
        world.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.BLOCK_NOTE_BLOCK_GUITAR.value(), SoundCategory.PLAYERS, 0.90F, 1.35F);
        world.spawnParticles(ParticleTypes.FLAME, target.getX(), target.getBodyY(0.55D), target.getZ(),
                8, 0.30D, 0.40D, 0.30D, 0.03D);
        world.spawnParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getBodyY(0.55D), target.getZ(),
                10, 0.32D, 0.42D, 0.32D, 0.03D);
        world.spawnParticles(ParticleTypes.NOTE, target.getX(), target.getBodyY(0.90D), target.getZ(),
                3, 0.35D, 0.20D, 0.35D, 0.50D);
    }

    private static void applySniperHitVfx(ServerWorld world, LivingEntity target) {
        world.playSound(null, target.getX(), target.getY(), target.getZ(),
                ModSounds.GUARD_BULLET_HIT, SoundCategory.PLAYERS, 0.80F, 1.25F);
        world.spawnParticles(PRESIDENTIAL_BLUE_DUST, target.getX(), target.getBodyY(0.55D), target.getZ(),
                6, 0.28D, 0.38D, 0.28D, 0.04D);
        world.spawnParticles(PRESIDENTIAL_WHITE_DUST, target.getX(), target.getBodyY(0.55D), target.getZ(),
                5, 0.28D, 0.38D, 0.28D, 0.04D);
        world.spawnParticles(PRESIDENTIAL_RED_DUST, target.getX(), target.getBodyY(0.55D), target.getZ(),
                6, 0.28D, 0.38D, 0.28D, 0.04D);
    }

    private static void applyImperialHitEffect(
            ServerWorld world,
            PersistentProjectileEntity arrow,
            @Nullable Entity ownerEntity,
            @Nullable LivingEntity livingOwner,
            LivingEntity target,
            boolean triggerWave
    ) {
        world.spawnParticles(IMPERIAL_EMERALD_DUST, target.getX(), target.getBodyY(0.55D), target.getZ(),
                6, 0.28D, 0.38D, 0.28D, 0.03D);
        world.spawnParticles(IMPERIAL_CYAN_DUST, target.getX(), target.getBodyY(0.55D), target.getZ(),
                5, 0.28D, 0.38D, 0.28D, 0.03D);
        if (triggerWave) {
            target.setOnFireFor(3.0F);
            Box waveBox = target.getBoundingBox().expand(2.6D, 1.6D, 2.6D);
            for (HostileEntity nearby : world.getEntitiesByClass(HostileEntity.class, waveBox, e -> e.isAlive() && e != target)) {
                nearby.setOnFireFor(2.5F);
                nearby.damage(world, world.getDamageSources().indirectMagic(arrow, ownerEntity), 3.5F);
            }
            world.spawnParticles(ParticleTypes.FLAME, target.getX(), target.getBodyY(0.45D), target.getZ(),
                    10, 0.75D, 0.30D, 0.75D, 0.03D);
            if (livingOwner instanceof PlayerEntity ownerPlayer) {
                grantImperialBienestarAbsorption(world, ownerPlayer);
            }
        }
    }

    public void spawnFlightTrail(World world, PersistentProjectileEntity arrow) {
        if (!world.isClient || (arrow.age & 1) != 0) {
            return;
        }
        double x = arrow.getX();
        double y = arrow.getY();
        double z = arrow.getZ();
        switch (this.kind) {
            case SCARLET -> {
                if (arrow.isCritical()) {
                    world.addParticle(SCARLET_DUST, x, y, z, 0.0D, 0.0D, 0.0D);
                }
            }
            case JOTWILS_ACOUSTIC -> world.addParticle(
                    (arrow.age & 2) == 0 ? ParticleTypes.FLAME : ParticleTypes.SNOWFLAKE,
                    x, y, z, 0.0D, 0.0D, 0.0D
            );
            case PRESIDENTIAL_SNIPER -> world.addParticle(PRESIDENTIAL_BLUE_DUST, x, y, z, 0.0D, 0.0D, 0.0D);
            case SALARIO_IMPERIAL -> world.addParticle(
                    (arrow.age & 2) == 0 ? IMPERIAL_EMERALD_DUST : IMPERIAL_CYAN_DUST,
                    x, y, z, 0.0D, 0.0D, 0.0D
            );
            case ANORITA_SONIC -> world.addParticle(
                    arrow.isTouchingWater() ? ParticleTypes.BUBBLE : ANORITA_VIOLET_DUST,
                    x, y, z, 0.0D, 0.0D, 0.0D
            );
            case ASTRALITA_ANTI -> {
                world.addParticle(ModParticles.ASTRALITA_STAR, x, y, z, 0.0D, 0.0D, 0.0D);
                world.addParticle(
                        (arrow.age & 2) == 0 ? ANTI_CYAN_DUST : ANTI_PURPLE_DUST,
                        x, y, z, 0.0D, 0.0D, 0.0D
                );
                int mask = getArrowAbilityMask(arrow);
                if ((mask & ABILITY_SCARLET) != 0) {
                    world.addParticle(SCARLET_DUST, x, y, z, 0.0D, 0.0D, 0.0D);
                }
                if ((mask & ABILITY_JOTWILS_ACOUSTIC) != 0) {
                    world.addParticle(
                            (arrow.age & 2) == 0 ? ParticleTypes.FLAME : ParticleTypes.SNOWFLAKE,
                            x, y, z, 0.0D, 0.0D, 0.0D
                    );
                }
                if ((mask & ABILITY_PRESIDENTIAL_SNIPER) != 0) {
                    world.addParticle(PRESIDENTIAL_BLUE_DUST, x, y, z, 0.0D, 0.0D, 0.0D);
                }
                if ((mask & ABILITY_SALARIO_IMPERIAL) != 0) {
                    world.addParticle(
                            (arrow.age & 2) == 0 ? IMPERIAL_EMERALD_DUST : IMPERIAL_CYAN_DUST,
                            x, y, z, 0.0D, 0.0D, 0.0D
                    );
                }
                if ((mask & ABILITY_ANORITA_SONIC) != 0) {
                    world.addParticle(
                            arrow.isTouchingWater() ? ParticleTypes.BUBBLE : ANORITA_VIOLET_DUST,
                            x, y, z, 0.0D, 0.0D, 0.0D
                    );
                }
            }
        }
    }

    public static ActionResult tryTuneBowAtMicrophone(
            ServerWorld world,
            BlockPos pos,
            ServerPlayerEntity player,
            Hand hand
    ) {
        ItemStack held = player.getStackInHand(hand);
        if (!held.isOf(ModItem.SCARLET_BOW) && !held.isOf(Items.BOW)) {
            return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        }

        if (!player.isCreative()) {
            int iceCount = countItemInInventory(player, ModItem.ICE_BALL);
            int fireCount = countItemInInventory(player, ModItem.FIRE_BALL);
            if (iceCount < TUNE_ICE_BALL_COST || fireCount < TUNE_FIRE_BALL_COST) {
                world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.BLOCKS, 0.9F, 0.70F);
                player.sendMessage(
                        Text.literal("Micrófono de Podcast: ")
                                .formatted(Formatting.GOLD)
                                .append(Text.literal("necesitas " + TUNE_ICE_BALL_COST + " Bolas de Hielo (" + iceCount + "/" + TUNE_ICE_BALL_COST
                                        + ") y " + TUNE_FIRE_BALL_COST + " FireBalls (" + fireCount + "/" + TUNE_FIRE_BALL_COST + ") para sintonizar el Arco Acústico.")
                                        .formatted(Formatting.YELLOW)),
                        true
                );
                return ActionResult.SUCCESS;
            }
            consumeItemFromInventory(player, ModItem.ICE_BALL, TUNE_ICE_BALL_COST);
            consumeItemFromInventory(player, ModItem.FIRE_BALL, TUNE_FIRE_BALL_COST);
        }

        ItemStack tunedBow = createUpgradedBow(held, ModItem.JOTWILS_ACOUSTIC_BOW);
        player.setStackInHand(hand, tunedBow);
        player.getInventory().markDirty();
        player.currentScreenHandler.sendContentUpdates();

        double cx = pos.getX() + 0.5D;
        double cy = pos.getY() + 0.7D;
        double cz = pos.getZ() + 0.5D;
        world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_GUITAR.value(), SoundCategory.BLOCKS, 1.2F, 1.15F);
        world.playSound(null, pos, SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, SoundCategory.BLOCKS, 1.0F, 1.20F);
        world.spawnParticles(ParticleTypes.FLAME, cx, cy, cz, 16, 0.35D, 0.35D, 0.35D, 0.04D);
        world.spawnParticles(ParticleTypes.SNOWFLAKE, cx, cy, cz, 16, 0.35D, 0.35D, 0.35D, 0.04D);
        world.spawnParticles(ParticleTypes.NOTE, cx, cy + 0.3D, cz, 6, 0.40D, 0.25D, 0.40D, 0.60D);

        player.sendMessage(
                Text.literal("Sintonizaste tu arco en el Micrófono de Podcast y creaste el ")
                        .formatted(Formatting.GOLD)
                        .append(Text.literal("Arco Acústico del Podcast").formatted(Formatting.AQUA))
                        .append(Text.literal(".").formatted(Formatting.GOLD)),
                false
        );
        return ActionResult.SUCCESS;
    }

    public static ActionResult tryTransmuteAtLightningRod(
            ServerWorld world,
            BlockPos pos,
            ServerPlayerEntity player
    ) {
        MinecraftServer server = world.getServer();
        DungeonProgressionState prog = server != null ? DungeonProgressionState.get(server) : null;
        if (!player.isCreative() && (prog == null || !prog.isDungeonCompleted(DungeonStage.CISTERNA))) {
            world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.BLOCKS, 0.95F, 0.55F);
            player.sendMessage(
                    Text.literal("Pararrayos Crómico: ")
                            .formatted(Formatting.DARK_PURPLE)
                            .append(Text.literal("derrota primero a Debani en La Cisterna para despertar la transmutación crómica.")
                                    .formatted(Formatting.RED)),
                    false
            );
            return ActionResult.SUCCESS;
        }
        if (!world.isSkyVisible(pos.up())) {
            world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.BLOCKS, 0.95F, 0.65F);
            player.sendMessage(
                    Text.literal("Pararrayos Crómico: ")
                            .formatted(Formatting.DARK_PURPLE)
                            .append(Text.literal("coloca el Pararrayos a cielo abierto para recibir la descarga crómica.")
                                    .formatted(Formatting.YELLOW)),
                    false
            );
            return ActionResult.SUCCESS;
        }

        int sourceSlot = findAnoritaBowSlot(player);
        if (sourceSlot < 0 && !player.isCreative()) {
            world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.BLOCKS, 0.95F, 0.65F);
            player.sendMessage(
                    Text.literal("Pararrayos Crómico: ")
                            .formatted(Formatting.DARK_PURPLE)
                            .append(Text.literal("necesitas llevar el Arco Abisal de Anorita para transmutarlo.")
                                    .formatted(Formatting.LIGHT_PURPLE)),
                    false
            );
            return ActionResult.SUCCESS;
        }

        if (!player.isCreative()) {
            int ingots = countItemInInventory(player, ModItem.ASTRALITA_CROMICA_INGOT);
            int fulgurites = countItemInInventory(player, ModItem.FULGURITA_ELECTRICA);
            if (ingots < ANTI_INGOT_COST || fulgurites < ANTI_FULGURITE_COST) {
                world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.BLOCKS, 0.95F, 0.65F);
                player.sendMessage(
                        Text.literal("Creación por Rayo: ")
                                .formatted(Formatting.DARK_PURPLE)
                                .append(Text.literal("necesitas " + ANTI_INGOT_COST + " Lingotes de Astralita Crómica (" + ingots + "/" + ANTI_INGOT_COST
                                        + ") y " + ANTI_FULGURITE_COST + " Fulgurita Eléctrica (" + fulgurites + "/" + ANTI_FULGURITE_COST + ").")
                                        .formatted(Formatting.YELLOW)),
                        false
                );
                return ActionResult.SUCCESS;
            }
            consumeItemFromInventory(player, ModItem.ASTRALITA_CROMICA_INGOT, ANTI_INGOT_COST);
            consumeItemFromInventory(player, ModItem.FULGURITA_ELECTRICA, ANTI_FULGURITE_COST);
        }

        if (sourceSlot >= 0) {
            ItemStack sourceBow = player.getInventory().getStack(sourceSlot);
            ItemStack transmuted = createUpgradedBow(sourceBow, ModItem.ASTRALITA_ANTI_BOW);
            player.getInventory().setStack(sourceSlot, transmuted);
        } else {
            ItemStack transmuted = new ItemStack(ModItem.ASTRALITA_ANTI_BOW);
            if (!player.getInventory().insertStack(transmuted)) {
                player.dropItem(transmuted, false);
            }
        }
        player.getInventory().markDirty();
        player.currentScreenHandler.sendContentUpdates();

        double cx = pos.getX() + 0.5D;
        double cy = pos.getY() + 1.1D;
        double cz = pos.getZ() + 0.5D;
        LightningEntity lightning = EntityType.LIGHTNING_BOLT.create(world, SpawnReason.TRIGGERED);
        if (lightning != null) {
            lightning.refreshPositionAfterTeleport(cx, cy, cz);
            lightning.setCosmetic(true);
            world.spawnEntity(lightning);
        }
        world.playSound(null, pos, ModSounds.ANTI_LON_TERRY_GLITCH, SoundCategory.BLOCKS, 1.3F, 1.05F);
        world.playSound(null, pos, SoundEvents.BLOCK_END_PORTAL_FRAME_FILL, SoundCategory.BLOCKS, 1.1F, 1.15F);
        world.spawnParticles(ModParticles.ASTRALITA_STAR, cx, cy, cz, 20, 0.55D, 0.65D, 0.55D, 0.08D);
        world.spawnParticles(ANTI_CYAN_DUST, cx, cy, cz, 18, 0.50D, 0.60D, 0.50D, 0.05D);
        world.spawnParticles(ANTI_PURPLE_DUST, cx, cy, cz, 18, 0.50D, 0.60D, 0.50D, 0.05D);
        world.spawnParticles(ANTI_GOLD_DUST, cx, cy, cz, 12, 0.45D, 0.50D, 0.45D, 0.04D);

        player.sendMessage(
                Text.literal("[Creación por Rayo] ")
                        .formatted(Formatting.DARK_PURPLE)
                        .append(Text.literal("Un rayo crómico fracturó tu Arco Abisal de Anorita en el ")
                                .formatted(Formatting.LIGHT_PURPLE))
                        .append(Text.literal("Arco Crómico Rompebarreras").formatted(Formatting.AQUA))
                        .append(Text.literal(".").formatted(Formatting.LIGHT_PURPLE)),
                false
        );
        return ActionResult.SUCCESS;
    }

    public static ActionResult trySubmergeAtConduit(
            ServerWorld world,
            BlockPos pos,
            ServerPlayerEntity player,
            Hand hand
    ) {
        if (StoryDialogueManager.isPlayerInStoryBox(player)) {
            return ActionResult.SUCCESS;
        }
        MinecraftServer server = world.getServer();
        if (!player.isCreative() && !AnoritaCraftLockHelper.isAnoritaForgingUnlocked(server)) {
            AnoritaCraftLockHelper.notifyLockedAttempt(player);
            return ActionResult.SUCCESS;
        }

        boolean conduitSubmerged = world.getFluidState(pos).isIn(FluidTags.WATER)
                && world.getFluidState(pos.north()).isIn(FluidTags.WATER)
                && world.getFluidState(pos.south()).isIn(FluidTags.WATER)
                && world.getFluidState(pos.east()).isIn(FluidTags.WATER)
                && world.getFluidState(pos.west()).isIn(FluidTags.WATER);
        if (!conduitSubmerged || !player.isTouchingWater()) {
            world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.BLOCKS, 0.95F, 0.65F);
            player.sendMessage(
                    Text.literal("Inmersión Marina: ")
                            .formatted(Formatting.DARK_AQUA)
                            .append(Text.literal("el Canalizador debe estar completamente rodeado de agua (4 lados) y tú debes estar sumergido en el agua.")
                                    .formatted(Formatting.YELLOW)),
                    false
            );
            return ActionResult.SUCCESS;
        }

        if (!isValidConduitPedestal(world, pos)) {
            world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.BLOCKS, 0.95F, 0.65F);
            player.sendMessage(
                    Text.literal("Altar Submarino incompleto: ")
                            .formatted(Formatting.DARK_AQUA)
                            .append(Text.literal("debajo del Canalizador arma una base 3x3 con 1 Bloque de Anorita al centro, 4 bloques de Prismarina en cruz y 4 Bloques de Amatista en las esquinas.")
                                    .formatted(Formatting.YELLOW)),
                    false
            );
            return ActionResult.SUCCESS;
        }

        ItemStack held = player.getStackInHand(hand);
        if (!held.isOf(ModItem.SALARIO_IMPERIAL_BOW)) {
            return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        }

        if (!player.isCreative()) {
            int ingots = countItemInInventory(player, ModItem.ANORITA_INGOT);
            int echoes = countItemInInventory(player, Items.ECHO_SHARD);
            int bolts = countItemInInventory(player, ModItem.ABYSSAL_WATER_BOLT);
            int xpLevels = player.experienceLevel;
            if (ingots < ANORITA_RITUAL_INGOT_COST
                    || echoes < ANORITA_RITUAL_ECHO_COST
                    || bolts < ANORITA_RITUAL_BOLT_COST
                    || xpLevels < ANORITA_RITUAL_XP_LEVELS) {
                world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.BLOCKS, 0.95F, 0.65F);
                player.sendMessage(
                        Text.literal("Inmersión Marina: ")
                                .formatted(Formatting.LIGHT_PURPLE)
                                .append(Text.literal("necesitas "
                                        + ANORITA_RITUAL_INGOT_COST + " Lingotes de Anorita (" + ingots + "/" + ANORITA_RITUAL_INGOT_COST + "), "
                                        + ANORITA_RITUAL_ECHO_COST + " Fragmentos de Eco (" + echoes + "/" + ANORITA_RITUAL_ECHO_COST + "), "
                                        + ANORITA_RITUAL_BOLT_COST + " Esferas de Presión Abisal (" + bolts + "/" + ANORITA_RITUAL_BOLT_COST + ") y "
                                        + ANORITA_RITUAL_XP_LEVELS + " niveles de XP (" + xpLevels + "/" + ANORITA_RITUAL_XP_LEVELS + ").")
                                        .formatted(Formatting.YELLOW)),
                        false
                );
                return ActionResult.SUCCESS;
            }
            consumeItemFromInventory(player, ModItem.ANORITA_INGOT, ANORITA_RITUAL_INGOT_COST);
            consumeItemFromInventory(player, Items.ECHO_SHARD, ANORITA_RITUAL_ECHO_COST);
            consumeItemFromInventory(player, ModItem.ABYSSAL_WATER_BOLT, ANORITA_RITUAL_BOLT_COST);
            player.addExperienceLevels(-ANORITA_RITUAL_XP_LEVELS);
        }

        ItemStack abyssalBow = createUpgradedBow(held, ModItem.ANORITA_SONIC_BOW);
        player.setStackInHand(hand, abyssalBow);
        player.getInventory().markDirty();
        player.currentScreenHandler.sendContentUpdates();
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.WATER_BREATHING, 10 * 20, 0, false, true, true));

        double cx = pos.getX() + 0.5D;
        double cy = pos.getY() + 0.5D;
        double cz = pos.getZ() + 0.5D;
        world.playSound(null, pos, SoundEvents.BLOCK_CONDUIT_ACTIVATE, SoundCategory.BLOCKS, 1.35F, 1.15F);
        world.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 1.25F, 1.20F);
        world.playSound(null, pos, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.BLOCKS, 0.65F, 1.45F);
        world.spawnParticles(ParticleTypes.SONIC_BOOM, cx, cy + 0.3D, cz, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        world.spawnParticles(ParticleTypes.BUBBLE_COLUMN_UP, cx, cy, cz, 28, 0.65D, 0.65D, 0.65D, 0.08D);
        world.spawnParticles(ANORITA_VIOLET_DUST, cx, cy, cz, 24, 0.55D, 0.55D, 0.55D, 0.05D);

        player.sendMessage(
                Text.literal("Se templó tu Arco de Salario Imperial en el ")
                        .formatted(Formatting.AQUA)
                        .append(Text.literal("Arco Abisal de Anorita").formatted(Formatting.LIGHT_PURPLE))
                        .append(Text.literal(".").formatted(Formatting.AQUA)),
                false
        );
        return ActionResult.SUCCESS;
    }

    private static boolean isValidConduitPedestal(ServerWorld world, BlockPos conduitPos) {
        BlockPos centerBase = conduitPos.down();
        if (!world.getBlockState(centerBase).isOf(ModBlocks.ANORITA_BLOCK)) {
            return false;
        }
        BlockPos[] cross = {
                centerBase.north(),
                centerBase.south(),
                centerBase.east(),
                centerBase.west()
        };
        for (BlockPos p : cross) {
            if (!isPrismarineBase(world.getBlockState(p))) {
                return false;
            }
        }
        BlockPos[] corners = {
                centerBase.add(1, 0, 1),
                centerBase.add(1, 0, -1),
                centerBase.add(-1, 0, 1),
                centerBase.add(-1, 0, -1)
        };
        for (BlockPos p : corners) {
            if (!world.getBlockState(p).isOf(Blocks.AMETHYST_BLOCK)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isPrismarineBase(BlockState state) {
        return state.isOf(Blocks.PRISMARINE)
                || state.isOf(Blocks.PRISMARINE_BRICKS)
                || state.isOf(Blocks.DARK_PRISMARINE)
                || state.isOf(Blocks.SEA_LANTERN);
    }

    public void onArrowHitBlock(ServerWorld world, PersistentProjectileEntity arrow, BlockHitResult blockHitResult) {
        if (this.kind != Kind.SCARLET && this.kind != Kind.JOTWILS_ACOUSTIC) {
            return;
        }
        if (arrow.getItemStack().contains(DataComponentTypes.INTANGIBLE_PROJECTILE)) {
            return;
        }
        BlockPos targetPos = blockHitResult.getBlockPos();
        if (!world.getBlockState(targetPos).isOf(Blocks.TARGET)) {
            return;
        }
        if (!(arrow.getOwner() instanceof ServerPlayerEntity player)) {
            return;
        }
        if (StoryDialogueManager.isPlayerInStoryBox(player)) {
            return;
        }

        UUID playerId = player.getUuid();
        boolean activelyAttempting = player.isCreative()
                || SNIPER_TRIAL_PROGRESS.containsKey(playerId)
                || countItemInInventory(player, ModItem.CREDENCIAL_DIPLOMATICA) >= 1
                || (countItemInInventory(player, ModItem.REFINED_SCARLET_INGOT) >= 1
                && countItemInInventory(player, Items.SPYGLASS) >= 1);
        if (!activelyAttempting) {
            return;
        }

        MinecraftServer server = world.getServer();
        DungeonProgressionState dungeonProg = server != null ? DungeonProgressionState.get(server) : null;
        StoryProgressionState story = server != null ? StoryProgressionState.get(server) : null;
        boolean stage3Unlocked = player.isCreative()
                || (dungeonProg != null && dungeonProg.isDungeonCompleted(DungeonStage.CASA_JOSE_TORRES))
                || (story != null && story.getCurrentStep().ordinal() >= StoryProgressionState.StoryStep.TALK_TONY_WHITE_HOUSE_TIPS.ordinal());
        if (!stage3Unlocked) {
            player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 0.85F, 0.65F);
            player.sendMessage(
                    Text.literal("Derrota primero a José Torres (Etapa II) para habilitar el ensamblaje presidencial.")
                            .formatted(Formatting.RED),
                    true
            );
            return;
        }

        Vec3d origin = (arrow instanceof DungeonBowArrowAccess access && access.prueba_no1$getLaunchPos() != null)
                ? access.prueba_no1$getLaunchPos()
                : player.getPos();
        double dist = origin.distanceTo(Vec3d.ofCenter(targetPos));
        if (dist < SNIPER_TRIAL_MIN_DIST) {
            player.sendMessage(
                    Text.literal("Aléjate al menos 22 bloques de la Diana (actual: " + (int) Math.floor(dist) + " m).")
                            .formatted(Formatting.YELLOW),
                    true
            );
            return;
        }

        if (!arrow.isCritical()) {
            player.sendMessage(
                    Text.literal("Tensa el arco al máximo para registrar el disparo.")
                            .formatted(Formatting.YELLOW),
                    true
            );
            return;
        }

        int power = calculateTargetPower(blockHitResult);
        if (power < SNIPER_TRIAL_MIN_POWER) {
            player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 0.85F, 0.70F);
            player.sendMessage(
                    Text.literal("Impacto en el borde (" + power + "/15); acierta en los anillos internos (8+/15).")
                            .formatted(Formatting.YELLOW),
                    true
            );
            return;
        }

        if (!player.isCreative()) {
            int refined = countItemInInventory(player, ModItem.REFINED_SCARLET_INGOT);
            int spyglass = countItemInInventory(player, Items.SPYGLASS);
            int crossbow = countItemInInventory(player, Items.CROSSBOW);
            int cred = countItemInInventory(player, ModItem.CREDENCIAL_DIPLOMATICA);
            if (refined < SNIPER_REFINED_COST
                    || spyglass < SNIPER_SPYGLASS_COST
                    || crossbow < SNIPER_CROSSBOW_COST
                    || cred < SNIPER_CREDENTIAL_COST) {
                player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 0.85F, 0.65F);
                player.sendMessage(
                        Text.literal("Necesitas "
                                + SNIPER_REFINED_COST + " Escarlata Refinada (" + refined + "/" + SNIPER_REFINED_COST + "), "
                                + SNIPER_SPYGLASS_COST + " Catalejo (" + spyglass + "/" + SNIPER_SPYGLASS_COST + "), "
                                + SNIPER_CROSSBOW_COST + " Ballesta (" + crossbow + "/" + SNIPER_CROSSBOW_COST + ") y "
                                + SNIPER_CREDENTIAL_COST + " Credencial Diplomática Mazi (" + cred + "/" + SNIPER_CREDENTIAL_COST + ").")
                                .formatted(Formatting.YELLOW),
                        false
                );
                return;
            }
        }

        long now = world.getTime();
        SniperTrialState prev = SNIPER_TRIAL_PROGRESS.get(playerId);
        int prevHits = (prev != null && prev.dim() == world.getRegistryKey() && now >= prev.lastHitTick()
                && now - prev.lastHitTick() <= SNIPER_TRIAL_WINDOW_TICKS)
                ? prev.hits()
                : 0;
        int nextHits = prevHits + 1;

        Vec3d hitPos = blockHitResult.getPos();
        world.spawnParticles(PRESIDENTIAL_BLUE_DUST, hitPos.x, hitPos.y, hitPos.z, 8, 0.25D, 0.25D, 0.25D, 0.03D);
        world.spawnParticles(PRESIDENTIAL_WHITE_DUST, hitPos.x, hitPos.y, hitPos.z, 6, 0.25D, 0.25D, 0.25D, 0.03D);
        world.spawnParticles(PRESIDENTIAL_RED_DUST, hitPos.x, hitPos.y, hitPos.z, 8, 0.25D, 0.25D, 0.25D, 0.03D);

        if (nextHits < SNIPER_TRIAL_REQUIRED_HITS) {
            SNIPER_TRIAL_PROGRESS.put(playerId, new SniperTrialState(nextHits, now, world.getRegistryKey()));
            player.playSoundToPlayer(SoundEvents.ITEM_SPYGLASS_USE, SoundCategory.PLAYERS, 0.90F, 1.15F);
            player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), SoundCategory.PLAYERS, 0.95F, 1.0F + nextHits * 0.2F);
            Text progressMsg = Text.literal("[" + nextHits + "/" + SNIPER_TRIAL_REQUIRED_HITS + "] ")
                    .formatted(Formatting.BLUE)
                    .append(Text.literal("Tiro certero desde " + (int) Math.round(dist) + " m (precisión " + power + "/15).")
                            .formatted(Formatting.AQUA));
            player.sendMessage(progressMsg, true);
            player.sendMessage(progressMsg, false);
            return;
        }

        Item preferredItem = (arrow.getWeaponStack() != null && !arrow.getWeaponStack().isEmpty())
                ? arrow.getWeaponStack().getItem()
                : this;
        int sourceSlot = findSniperSourceBowSlot(player, preferredItem);
        if (sourceSlot < 0 && !player.isCreative()) {
            player.playSoundToPlayer(SoundEvents.BLOCK_NOTE_BLOCK_BASS.value(), SoundCategory.PLAYERS, 0.85F, 0.65F);
            player.sendMessage(
                    Text.literal("Necesitas llevar tu Arco Corto Escarlata o Arco Acústico en el inventario para ensamblarlo.")
                            .formatted(Formatting.RED),
                    false
            );
            return;
        }

        SNIPER_TRIAL_PROGRESS.remove(playerId);
        if (!player.isCreative()) {
            consumeItemFromInventory(player, ModItem.REFINED_SCARLET_INGOT, SNIPER_REFINED_COST);
            consumeItemFromInventory(player, Items.SPYGLASS, SNIPER_SPYGLASS_COST);
            consumeItemFromInventory(player, Items.CROSSBOW, SNIPER_CROSSBOW_COST);
            consumeItemFromInventory(player, ModItem.CREDENCIAL_DIPLOMATICA, SNIPER_CREDENTIAL_COST);
        }

        if (sourceSlot >= 0) {
            ItemStack sourceBow = player.getInventory().getStack(sourceSlot);
            ItemStack presidentialBow = createUpgradedBow(sourceBow, ModItem.PRESIDENTIAL_SNIPER_BOW);
            player.getInventory().setStack(sourceSlot, presidentialBow);
        } else {
            ItemStack presidentialBow = new ItemStack(ModItem.PRESIDENTIAL_SNIPER_BOW);
            if (!player.getInventory().insertStack(presidentialBow)) {
                player.dropItem(presidentialBow, false);
            }
        }
        player.getInventory().markDirty();
        player.currentScreenHandler.sendContentUpdates();

        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.GUARD_PISTOL_SHOT, SoundCategory.PLAYERS, 0.90F, 1.25F);
        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLOCK_ANVIL_USE, SoundCategory.PLAYERS, 0.85F, 1.15F);
        player.playSoundToPlayer(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.MASTER, 0.85F, 1.15F);
        world.spawnParticles(PRESIDENTIAL_BLUE_DUST, player.getX(), player.getBodyY(0.6D), player.getZ(), 12, 0.4D, 0.5D, 0.4D, 0.05D);
        world.spawnParticles(PRESIDENTIAL_WHITE_DUST, player.getX(), player.getBodyY(0.6D), player.getZ(), 10, 0.4D, 0.5D, 0.4D, 0.05D);
        world.spawnParticles(PRESIDENTIAL_RED_DUST, player.getX(), player.getBodyY(0.6D), player.getZ(), 12, 0.4D, 0.5D, 0.4D, 0.05D);

        player.sendMessage(
                Text.literal("[3/3] ")
                        .formatted(Formatting.BLUE)
                        .append(Text.literal("Mira telescópica calibrada. Ensamblaste el ")
                                .formatted(Formatting.WHITE))
                        .append(Text.literal("Arco Táctico Presidencial").formatted(Formatting.AQUA))
                        .append(Text.literal(".").formatted(Formatting.WHITE)),
                false
        );
    }

    private static int calculateTargetPower(BlockHitResult hit) {
        Vec3d p = hit.getPos();
        double dx = Math.abs(MathHelper.fractionalPart(p.x) - 0.5D);
        double dy = Math.abs(MathHelper.fractionalPart(p.y) - 0.5D);
        double dz = Math.abs(MathHelper.fractionalPart(p.z) - 0.5D);
        double offset = switch (hit.getSide().getAxis()) {
            case Y -> Math.max(dx, dz);
            case Z -> Math.max(dx, dy);
            case X -> Math.max(dy, dz);
        };
        return Math.max(1, MathHelper.ceil(15.0D * MathHelper.clamp((0.5D - offset) / 0.5D, 0.0D, 1.0D)));
    }

    private static int findSniperSourceBowSlot(PlayerEntity player, Item preferredItem) {
        int preferredSlot = findItemSlot(player, preferredItem);
        if (preferredSlot >= 0) {
            return preferredSlot;
        }
        int acousticSlot = findItemSlot(player, ModItem.JOTWILS_ACOUSTIC_BOW);
        if (acousticSlot >= 0) {
            return acousticSlot;
        }
        return findItemSlot(player, ModItem.SCARLET_BOW);
    }

    private static int findItemSlot(PlayerEntity player, Item item) {
        if (player.getMainHandStack().isOf(item)) {
            return player.getInventory().selectedSlot;
        }
        if (player.getOffHandStack().isOf(item)) {
            return 40;
        }
        for (int i = 0; i < player.getInventory().size(); i++) {
            if (player.getInventory().getStack(i).isOf(item)) {
                return i;
            }
        }
        return -1;
    }

    private static ItemStack createUpgradedBow(ItemStack source, Item targetItem) {
        ItemStack upgraded = new ItemStack(targetItem);
        ItemEnchantmentsComponent ench = source.get(DataComponentTypes.ENCHANTMENTS);
        if (ench != null && !ench.isEmpty()) {
            upgraded.set(DataComponentTypes.ENCHANTMENTS, ench);
        }
        Text customName = source.get(DataComponentTypes.CUSTOM_NAME);
        if (customName != null) {
            upgraded.set(DataComponentTypes.CUSTOM_NAME, customName);
        }
        return upgraded;
    }

    private static int findAnoritaBowSlot(PlayerEntity player) {
        if (player.getMainHandStack().isOf(ModItem.ANORITA_SONIC_BOW)) {
            return player.getInventory().selectedSlot;
        }
        if (player.getOffHandStack().isOf(ModItem.ANORITA_SONIC_BOW)) {
            return 40;
        }
        for (int i = 0; i < player.getInventory().size(); i++) {
            if (player.getInventory().getStack(i).isOf(ModItem.ANORITA_SONIC_BOW)) {
                return i;
            }
        }
        return -1;
    }

    private static int countItemInInventory(PlayerEntity player, Item item) {
        int total = 0;
        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (!st.isEmpty() && st.isOf(item)) {
                total += st.getCount();
            }
        }
        return total;
    }

    private static void consumeItemFromInventory(ServerPlayerEntity player, Item item, int amount) {
        int remaining = amount;
        for (int i = 0; i < player.getInventory().size() && remaining > 0; i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (!st.isEmpty() && st.isOf(item)) {
                int take = Math.min(remaining, st.getCount());
                st.decrement(take);
                if (st.isEmpty()) {
                    player.getInventory().setStack(i, ItemStack.EMPTY);
                }
                remaining -= take;
            }
        }
    }

    private static boolean isIslaPensteinEntity(Entity target) {
        return target instanceof JefriPensteinEntity
                || target instanceof PiDidiEntity
                || target instanceof YostinBiberEntity
                || target instanceof VitorJugoEntity
                || target instanceof FerOvillaEntity
                || target instanceof ValentinaPrietaEntity;
    }

    private static boolean isCasaBlancaEntity(Entity target) {
        return target instanceof CharlieKirkEntity
                || target instanceof DonaldTrumpEntity
                || target instanceof WhiteHouseGuardEntity;
    }

    public static void clearServerCaches() {
        LAST_IMPERIAL_ABSORPTION_TICK.clear();
        ACOUSTIC_SHOT_COUNTER.clear();
        SNIPER_TRIAL_PROGRESS.clear();
    }

    public static void onPlayerDisconnect(UUID uuid) {
        if (uuid != null) {
            LAST_IMPERIAL_ABSORPTION_TICK.remove(uuid);
            ACOUSTIC_SHOT_COUNTER.remove(uuid);
            SNIPER_TRIAL_PROGRESS.remove(uuid);
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        super.appendTooltip(stack, context, tooltip, type);
        tooltip.add(Text.translatable(this.kind.tooltipPrefix + ".stage").formatted(Formatting.GRAY));
        tooltip.add(Text.translatable(this.kind.tooltipPrefix + ".stats").formatted(Formatting.DARK_AQUA));
        tooltip.add(Text.translatable(this.kind.tooltipPrefix + ".ability").formatted(this.kind.accentColor));
        tooltip.add(Text.translatable(this.kind.tooltipPrefix + ".obtain").formatted(Formatting.GOLD));
    }
}
