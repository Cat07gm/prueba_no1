package pruebano1.modid.entity;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Difficulty;
import net.minecraft.world.Heightmap;
import net.minecraft.world.ServerWorldAccess;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.world.CasaBlancaStructure;
import pruebano1.modid.world.CasaJoseTorresStructure;
import pruebano1.modid.world.IslaPensteinStructure;
import pruebano1.modid.world.PalacioNacionalStructure;

public class ModEntities {

    public static final RegistryKey<EntityType<?>> PI_DIDI_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "pi_didi")
    );

    public static final EntityType<PiDidiEntity> PI_DIDI = Registry.register(
            Registries.ENTITY_TYPE,
            PI_DIDI_KEY,
            EntityType.Builder.create(PiDidiEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.8F, 2.2F)
                    .maxTrackingRange(8)
                    .build(PI_DIDI_KEY)
    );

    public static final RegistryKey<EntityType<?>> YOSTIN_BIBER_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "yostin_biber")
    );

    public static final EntityType<YostinBiberEntity> YOSTIN_BIBER = Registry.register(
            Registries.ENTITY_TYPE,
            YOSTIN_BIBER_KEY,
            EntityType.Builder.create(YostinBiberEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.45F, 0.95F) // Mitad del tamaño del jugador
                    .maxTrackingRange(8)
                    .build(YOSTIN_BIBER_KEY)
    );

    public static final RegistryKey<EntityType<?>> VITOR_JUGO_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "vitor_jugo")
    );

    public static final EntityType<VitorJugoEntity> VITOR_JUGO = Registry.register(
            Registries.ENTITY_TYPE,
            VITOR_JUGO_KEY,
            EntityType.Builder.create(VitorJugoEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.7F, 0.5F) // Acostado: más largo que alto
                    .maxTrackingRange(8)
                    .build(VITOR_JUGO_KEY)
    );

    public static final RegistryKey<EntityType<?>> FER_OVILLA_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "fer_ovilla")
    );

    public static final EntityType<FerOvillaEntity> FER_OVILLA = Registry.register(
            Registries.ENTITY_TYPE,
            FER_OVILLA_KEY,
            EntityType.Builder.create(FerOvillaEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.45F, 0.95F) // Mitad del tamaño del jugador
                    .maxTrackingRange(8)
                    .build(FER_OVILLA_KEY)
    );

    public static final RegistryKey<EntityType<?>> BANANA_PROJECTILE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "banana_projectile")
    );

    public static final EntityType<BananaProjectileEntity> BANANA_PROJECTILE = Registry.register(
            Registries.ENTITY_TYPE,
            BANANA_PROJECTILE_KEY,
            EntityType.Builder.<BananaProjectileEntity>create(BananaProjectileEntity::new, SpawnGroup.MISC)
                    .dimensions(0.4F, 0.25F)
                    .maxTrackingRange(5)
                    .trackingTickInterval(10)
                    .build(BANANA_PROJECTILE_KEY)
    );

    public static final RegistryKey<EntityType<?>> VALENTINA_PRIETA_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "valentina_prieta")
    );

    public static final EntityType<ValentinaPrietaEntity> VALENTINA_PRIETA = Registry.register(
            Registries.ENTITY_TYPE,
            VALENTINA_PRIETA_KEY,
            EntityType.Builder.create(ValentinaPrietaEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.45F, 0.95F) // Mitad del tamaño del jugador
                    .maxTrackingRange(8)
                    .build(VALENTINA_PRIETA_KEY)
    );

    public static final RegistryKey<EntityType<?>> JEFRI_PENSTEIN_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "jefri_penstein")
    );

    public static final EntityType<JefriPensteinEntity> JEFRI_PENSTEIN = Registry.register(
            Registries.ENTITY_TYPE,
            JEFRI_PENSTEIN_KEY,
            EntityType.Builder.create(JefriPensteinEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.8F, 2.2F)
                    .maxTrackingRange(10)
                    .build(JEFRI_PENSTEIN_KEY)
    );

    public static final RegistryKey<EntityType<?>> JOSE_TORRES_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "jose_torres")
    );

    public static final EntityType<JoseTorresEntity> JOSE_TORRES = Registry.register(
            Registries.ENTITY_TYPE,
            JOSE_TORRES_KEY,
            EntityType.Builder.create(JoseTorresEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.8F, 2.2F)
                    .maxTrackingRange(10)
                    .build(JOSE_TORRES_KEY)
    );

    public static final RegistryKey<EntityType<?>> KOTEX_PROJECTILE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "kotex_projectile")
    );

    public static final EntityType<KotexProjectileEntity> KOTEX_PROJECTILE = Registry.register(
            Registries.ENTITY_TYPE,
            KOTEX_PROJECTILE_KEY,
            EntityType.Builder.<KotexProjectileEntity>create(KotexProjectileEntity::new, SpawnGroup.MISC)
                    .dimensions(0.45F, 0.25F)
                    .maxTrackingRange(5)
                    .trackingTickInterval(10)
                    .build(KOTEX_PROJECTILE_KEY)
    );

    public static final RegistryKey<EntityType<?>> ICE_BALL_PROJECTILE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "ice_ball_projectile")
    );

    public static final EntityType<IceBallProjectileEntity> ICE_BALL_PROJECTILE = Registry.register(
            Registries.ENTITY_TYPE,
            ICE_BALL_PROJECTILE_KEY,
            EntityType.Builder.<IceBallProjectileEntity>create(IceBallProjectileEntity::new, SpawnGroup.MISC)
                    .dimensions(0.35F, 0.35F)
                    .maxTrackingRange(5)
                    .trackingTickInterval(10)
                    .build(ICE_BALL_PROJECTILE_KEY)
    );

    public static final RegistryKey<EntityType<?>> GIANT_ICE_BALL_PROJECTILE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "giant_ice_ball_projectile")
    );

    public static final EntityType<IceBallProjectileEntity> GIANT_ICE_BALL_PROJECTILE = Registry.register(
            Registries.ENTITY_TYPE,
            GIANT_ICE_BALL_PROJECTILE_KEY,
            EntityType.Builder.<IceBallProjectileEntity>create(IceBallProjectileEntity::new, SpawnGroup.MISC)
                    .dimensions(1.15F, 1.15F)
                    .maxTrackingRange(6)
                    .trackingTickInterval(10)
                    .build(GIANT_ICE_BALL_PROJECTILE_KEY)
    );

    public static final RegistryKey<EntityType<?>> FIRE_BALL_PROJECTILE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "fire_ball_projectile")
    );

    public static final EntityType<FireBallProjectileEntity> FIRE_BALL_PROJECTILE = Registry.register(
            Registries.ENTITY_TYPE,
            FIRE_BALL_PROJECTILE_KEY,
            EntityType.Builder.<FireBallProjectileEntity>create(FireBallProjectileEntity::new, SpawnGroup.MISC)
                    .dimensions(0.35F, 0.35F)
                    .maxTrackingRange(5)
                    .trackingTickInterval(10)
                    .build(FIRE_BALL_PROJECTILE_KEY)
    );

    public static final RegistryKey<EntityType<?>> SEAT_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "seat")
    );

    public static final EntityType<SeatEntity> SEAT = Registry.register(
            Registries.ENTITY_TYPE,
            SEAT_KEY,
            EntityType.Builder.<SeatEntity>create(SeatEntity::new, SpawnGroup.MISC)
                    .dimensions(0.0F, 0.0F)
                    .maxTrackingRange(3)
                    .trackingTickInterval(10)
                    .build(SEAT_KEY)
    );

    public static final RegistryKey<EntityType<?>> TONY_FASE1_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "tony_fase1")
    );

    public static final EntityType<TonyFase1Entity> TONY_FASE1 = Registry.register(
            Registries.ENTITY_TYPE,
            TONY_FASE1_KEY,
            EntityType.Builder.<TonyFase1Entity>create(TonyFase1Entity::new, SpawnGroup.CREATURE)
                    .dimensions(0.6F, 1.9F)
                    .maxTrackingRange(5)
                    .trackingTickInterval(3)
                    .build(TONY_FASE1_KEY)
    );

    public static final RegistryKey<EntityType<?>> TONY_FASE2_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "tony_fase2")
    );

    public static final EntityType<TonyFase2Entity> TONY_FASE2 = Registry.register(
            Registries.ENTITY_TYPE,
            TONY_FASE2_KEY,
            EntityType.Builder.<TonyFase2Entity>create(TonyFase2Entity::new, SpawnGroup.CREATURE)
                    .dimensions(0.6F, 1.9F)
                    .maxTrackingRange(5)
                    .trackingTickInterval(3)
                    .build(TONY_FASE2_KEY)
    );

    public static final RegistryKey<EntityType<?>> TONY_FASE3_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "tony_fase3")
    );

    public static final EntityType<TonyFase3Entity> TONY_FASE3 = Registry.register(
            Registries.ENTITY_TYPE,
            TONY_FASE3_KEY,
            EntityType.Builder.<TonyFase3Entity>create(TonyFase3Entity::new, SpawnGroup.CREATURE)
                    .dimensions(0.6F, 1.9F)
                    .maxTrackingRange(5)
                    .trackingTickInterval(3)
                    .build(TONY_FASE3_KEY)
    );

    public static final RegistryKey<EntityType<?>> CHARLIE_KIRK_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "charlie_kirk")
    );

    public static final EntityType<CharlieKirkEntity> CHARLIE_KIRK = Registry.register(
            Registries.ENTITY_TYPE,
            CHARLIE_KIRK_KEY,
            EntityType.Builder.create(CharlieKirkEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.8F, 2.2F)
                    .maxTrackingRange(18)
                    .build(CHARLIE_KIRK_KEY)
    );

    public static final RegistryKey<EntityType<?>> WHITE_HOUSE_GUARD_PISTOL_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "white_house_guard_pistol")
    );

    public static final EntityType<WhiteHouseGuardEntity> WHITE_HOUSE_GUARD_PISTOL = Registry.register(
            Registries.ENTITY_TYPE,
            WHITE_HOUSE_GUARD_PISTOL_KEY,
            EntityType.Builder.create(WhiteHouseGuardEntity::createPistolGuard, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F)
                    .maxTrackingRange(8)
                    .build(WHITE_HOUSE_GUARD_PISTOL_KEY)
    );

    public static final RegistryKey<EntityType<?>> WHITE_HOUSE_GUARD_RIFLE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "white_house_guard_rifle")
    );

    public static final EntityType<WhiteHouseGuardEntity> WHITE_HOUSE_GUARD_RIFLE = Registry.register(
            Registries.ENTITY_TYPE,
            WHITE_HOUSE_GUARD_RIFLE_KEY,
            EntityType.Builder.create(WhiteHouseGuardEntity::createRifleGuard, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F)
                    .maxTrackingRange(8)
                    .build(WHITE_HOUSE_GUARD_RIFLE_KEY)
    );

    public static final RegistryKey<EntityType<?>> WHITE_HOUSE_GUARD_BAZOOKA_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "white_house_guard_bazooka")
    );

    public static final EntityType<WhiteHouseGuardEntity> WHITE_HOUSE_GUARD_BAZOOKA = Registry.register(
            Registries.ENTITY_TYPE,
            WHITE_HOUSE_GUARD_BAZOOKA_KEY,
            EntityType.Builder.create(WhiteHouseGuardEntity::createBazookaGuard, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F)
                    .maxTrackingRange(8)
                    .build(WHITE_HOUSE_GUARD_BAZOOKA_KEY)
    );

    public static final RegistryKey<EntityType<?>> GUARD_BULLET_PROJECTILE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "guard_bullet_projectile")
    );

    public static final EntityType<GuardBulletProjectileEntity> GUARD_BULLET_PROJECTILE = Registry.register(
            Registries.ENTITY_TYPE,
            GUARD_BULLET_PROJECTILE_KEY,
            EntityType.Builder.<GuardBulletProjectileEntity>create(GuardBulletProjectileEntity::new, SpawnGroup.MISC)
                    .dimensions(0.25F, 0.25F)
                    .maxTrackingRange(5)
                    .trackingTickInterval(5)
                    .build(GUARD_BULLET_PROJECTILE_KEY)
    );

    public static final RegistryKey<EntityType<?>> GUARD_ROCKET_PROJECTILE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "guard_rocket_projectile")
    );

    public static final EntityType<GuardRocketProjectileEntity> GUARD_ROCKET_PROJECTILE = Registry.register(
            Registries.ENTITY_TYPE,
            GUARD_ROCKET_PROJECTILE_KEY,
            EntityType.Builder.<GuardRocketProjectileEntity>create(GuardRocketProjectileEntity::new, SpawnGroup.MISC)
                    .dimensions(0.45F, 0.45F)
                    .maxTrackingRange(5)
                    .trackingTickInterval(5)
                    .build(GUARD_ROCKET_PROJECTILE_KEY)
    );

    public static final RegistryKey<EntityType<?>> PIBBLE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "pibble")
    );

    public static final EntityType<PibbleEntity> PIBBLE = Registry.register(
            Registries.ENTITY_TYPE,
            PIBBLE_KEY,
            EntityType.Builder.create(PibbleEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.55F, 0.68F)
                    .maxTrackingRange(6)
                    .build(PIBBLE_KEY)
    );

    public static final RegistryKey<EntityType<?>> VALII_UWU_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "valii_uwu")
    );

    public static final EntityType<ValiiUwuEntity> VALII_UWU = Registry.register(
            Registries.ENTITY_TYPE,
            VALII_UWU_KEY,
            EntityType.Builder.create(ValiiUwuEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.55F, 0.70F)
                    .maxTrackingRange(6)
                    .build(VALII_UWU_KEY)
    );

    public static final RegistryKey<EntityType<?>> ROQUE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "roque")
    );

    public static final EntityType<RoqueEntity> ROQUE = Registry.register(
            Registries.ENTITY_TYPE,
            ROQUE_KEY,
            EntityType.Builder.create(RoqueEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.6F, 1.8F)
                    .maxTrackingRange(8)
                    .build(ROQUE_KEY)
    );

    public static final RegistryKey<EntityType<?>> ZIOX_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "ziox")
    );

    public static final EntityType<ZioxEntity> ZIOX = Registry.register(
            Registries.ENTITY_TYPE,
            ZIOX_KEY,
            EntityType.Builder.create(ZioxEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.6F, 1.8F)
                    .maxTrackingRange(8)
                    .build(ZIOX_KEY)
    );

    public static final RegistryKey<EntityType<?>> CHURRUMAIS_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "churrumais")
    );

    public static final EntityType<ChurrumaisEntity> CHURRUMAIS = Registry.register(
            Registries.ENTITY_TYPE,
            CHURRUMAIS_KEY,
            EntityType.Builder.create(ChurrumaisEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.65F, 0.65F)
                    .maxTrackingRange(8)
                    .build(CHURRUMAIS_KEY)
    );

    public static final RegistryKey<EntityType<?>> CHARLIE_KIRK_ALLY_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "charlie_kirk_ally")
    );

    public static final EntityType<CharlieKirkAllyEntity> CHARLIE_KIRK_ALLY = Registry.register(
            Registries.ENTITY_TYPE,
            CHARLIE_KIRK_ALLY_KEY,
            EntityType.Builder.create(CharlieKirkAllyEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.65F, 1.9F)
                    .maxTrackingRange(10)
                    .build(CHARLIE_KIRK_ALLY_KEY)
    );

    public static final RegistryKey<EntityType<?>> AMLO_ALLY_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "amlo_ally")
    );

    public static final EntityType<AmloAllyEntity> AMLO_ALLY = Registry.register(
            Registries.ENTITY_TYPE,
            AMLO_ALLY_KEY,
            EntityType.Builder.create(AmloAllyEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.65F, 1.9F)
                    .maxTrackingRange(10)
                    .build(AMLO_ALLY_KEY)
    );

    public static final RegistryKey<EntityType<?>> VALII_MAGIC_PROJECTILE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "valii_magic_projectile")
    );

    public static final EntityType<ValiiMagicProjectileEntity> VALII_MAGIC_PROJECTILE = Registry.register(
            Registries.ENTITY_TYPE,
            VALII_MAGIC_PROJECTILE_KEY,
            EntityType.Builder.<ValiiMagicProjectileEntity>create(ValiiMagicProjectileEntity::new, SpawnGroup.MISC)
                    .dimensions(0.30F, 0.30F)
                    .maxTrackingRange(5)
                    .trackingTickInterval(10)
                    .build(VALII_MAGIC_PROJECTILE_KEY)
    );

    public static final RegistryKey<EntityType<?>> DONALD_TRUMP_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "donald_trump")
    );

    public static final RegistryKey<EntityType<?>> HIPLER_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "hipler")
    );

    public static final EntityType<HiplerEntity> HIPLER = Registry.register(
            Registries.ENTITY_TYPE,
            HIPLER_KEY,
            EntityType.Builder.create(HiplerEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F)
                    .maxTrackingRange(10)
                    .build(HIPLER_KEY)
    );

    public static final RegistryKey<EntityType<?>> CAJERO_OXXO_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "cajero_oxxo")
    );

    public static final EntityType<CajeroOxxoEntity> CAJERO_OXXO = Registry.register(
            Registries.ENTITY_TYPE,
            CAJERO_OXXO_KEY,
            EntityType.Builder.create(CajeroOxxoEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.6F, 1.95F)
                    .maxTrackingRange(10)
                    .build(CAJERO_OXXO_KEY)
    );

    public static final RegistryKey<EntityType<?>> EL_TAQUERO_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "el_taquero")
    );

    public static final EntityType<TaqueroEntity> EL_TAQUERO = Registry.register(
            Registries.ENTITY_TYPE,
            EL_TAQUERO_KEY,
            EntityType.Builder.create(TaqueroEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.6F, 1.95F)
                    .maxTrackingRange(10)
                    .build(EL_TAQUERO_KEY)
    );

    public static final EntityType<DonaldTrumpEntity> DONALD_TRUMP = Registry.register(
            Registries.ENTITY_TYPE,
            DONALD_TRUMP_KEY,
            EntityType.Builder.create(DonaldTrumpEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.75F, 2.05F)
                    .maxTrackingRange(10)
                    .build(DONALD_TRUMP_KEY)
    );

    public static final RegistryKey<EntityType<?>> DAMA_DEL_ABISMO_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "dama_del_abismo")
    );

    public static final EntityType<DamaDelAbismoEntity> DAMA_DEL_ABISMO = Registry.register(
            Registries.ENTITY_TYPE,
            DAMA_DEL_ABISMO_KEY,
            EntityType.Builder.create(DamaDelAbismoEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.75F, 1.95F)
                    .maxTrackingRange(17)
                    .build(DAMA_DEL_ABISMO_KEY)
    );

    public static final RegistryKey<EntityType<?>> NINA_FUBOLITA_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "nina_fubolita")
    );

    public static final EntityType<NinaFubolitaEntity> NINA_FUBOLITA = Registry.register(
            Registries.ENTITY_TYPE,
            NINA_FUBOLITA_KEY,
            EntityType.Builder.create(NinaFubolitaEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.55F, 1.45F)
                    .maxTrackingRange(8)
                    .build(NINA_FUBOLITA_KEY)
    );

    public static final RegistryKey<EntityType<?>> NINA_FUTBOLISTA_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "nina_futbolista")
    );

    public static final EntityType<NinaFutbolistaEntity> NINA_FUTBOLISTA = Registry.register(
            Registries.ENTITY_TYPE,
            NINA_FUTBOLISTA_KEY,
            EntityType.Builder.create(NinaFutbolistaEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.58F, 1.75F)
                    .maxTrackingRange(8)
                    .build(NINA_FUTBOLISTA_KEY)
    );

    public static final RegistryKey<EntityType<?>> CISTERNA_HOODED_MOLOTOV_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "cisterna_hooded_molotov")
    );

    public static final EntityType<CisternaHoodedEntity> CISTERNA_HOODED_MOLOTOV = Registry.register(
            Registries.ENTITY_TYPE,
            CISTERNA_HOODED_MOLOTOV_KEY,
            EntityType.Builder.create(CisternaHoodedEntity::createMolotov, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F)
                    .maxTrackingRange(8)
                    .build(CISTERNA_HOODED_MOLOTOV_KEY)
    );

    public static final RegistryKey<EntityType<?>> CISTERNA_HOODED_SIGN_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "cisterna_hooded_sign")
    );

    public static final EntityType<CisternaHoodedEntity> CISTERNA_HOODED_SIGN = Registry.register(
            Registries.ENTITY_TYPE,
            CISTERNA_HOODED_SIGN_KEY,
            EntityType.Builder.create(CisternaHoodedEntity::createSign, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F)
                    .maxTrackingRange(8)
                    .build(CISTERNA_HOODED_SIGN_KEY)
    );

    public static final RegistryKey<EntityType<?>> CISTERNA_HOODED_GAS_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "cisterna_hooded_gas")
    );

    public static final EntityType<CisternaHoodedEntity> CISTERNA_HOODED_GAS = Registry.register(
            Registries.ENTITY_TYPE,
            CISTERNA_HOODED_GAS_KEY,
            EntityType.Builder.create(CisternaHoodedEntity::createPepperGas, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F)
                    .maxTrackingRange(8)
                    .build(CISTERNA_HOODED_GAS_KEY)
    );

    public static final RegistryKey<EntityType<?>> CISTERNA_HOODED_BLOATED_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "cisterna_hooded_bloated")
    );

    public static final EntityType<CisternaHoodedEntity> CISTERNA_HOODED_BLOATED = Registry.register(
            Registries.ENTITY_TYPE,
            CISTERNA_HOODED_BLOATED_KEY,
            EntityType.Builder.create(CisternaHoodedEntity::createBloated, SpawnGroup.MONSTER)
                    .dimensions(0.95F, 2.05F)
                    .maxTrackingRange(8)
                    .build(CISTERNA_HOODED_BLOATED_KEY)
    );

    public static final RegistryKey<EntityType<?>> FEMINISTA_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "feminista")
    );

    public static final EntityType<CisternaHoodedEntity> FEMINISTA = Registry.register(
            Registries.ENTITY_TYPE,
            FEMINISTA_KEY,
            EntityType.Builder.create(CisternaHoodedEntity::createFeminista, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F)
                    .maxTrackingRange(8)
                    .build(FEMINISTA_KEY)
    );

    public static final RegistryKey<EntityType<?>> SOCCER_BALL_PROJECTILE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "soccer_ball_projectile")
    );

    public static final EntityType<SoccerBallProjectileEntity> SOCCER_BALL_PROJECTILE = Registry.register(
            Registries.ENTITY_TYPE,
            SOCCER_BALL_PROJECTILE_KEY,
            EntityType.Builder.<SoccerBallProjectileEntity>create(SoccerBallProjectileEntity::new, SpawnGroup.MISC)
                    .dimensions(0.35F, 0.35F)
                    .maxTrackingRange(5)
                    .trackingTickInterval(10)
                    .build(SOCCER_BALL_PROJECTILE_KEY)
    );

    public static final RegistryKey<EntityType<?>> MOLOTOV_PROJECTILE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "molotov_projectile")
    );

    public static final EntityType<MolotovProjectileEntity> MOLOTOV_PROJECTILE = Registry.register(
            Registries.ENTITY_TYPE,
            MOLOTOV_PROJECTILE_KEY,
            EntityType.Builder.<MolotovProjectileEntity>create(MolotovProjectileEntity::new, SpawnGroup.MISC)
                    .dimensions(0.30F, 0.30F)
                    .maxTrackingRange(5)
                    .trackingTickInterval(10)
                    .build(MOLOTOV_PROJECTILE_KEY)
    );

    public static final RegistryKey<EntityType<?>> ABYSSAL_WATER_BOLT_PROJECTILE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "abyssal_water_bolt_projectile")
    );

    public static final EntityType<AbyssalWaterBoltEntity> ABYSSAL_WATER_BOLT_PROJECTILE = Registry.register(
            Registries.ENTITY_TYPE,
            ABYSSAL_WATER_BOLT_PROJECTILE_KEY,
            EntityType.Builder.<AbyssalWaterBoltEntity>create(AbyssalWaterBoltEntity::new, SpawnGroup.MISC)
                    .dimensions(0.40F, 0.40F)
                    .maxTrackingRange(6)
                    .trackingTickInterval(10)
                    .build(ABYSSAL_WATER_BOLT_PROJECTILE_KEY)
    );

    public static final RegistryKey<EntityType<?>> ANORITA_TRIDENT_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "anorita_trident")
    );
    public static final EntityType<AnoritaTridentEntity> ANORITA_TRIDENT = Registry.register(
            Registries.ENTITY_TYPE,
            ANORITA_TRIDENT_KEY,
            EntityType.Builder.<AnoritaTridentEntity>create(AnoritaTridentEntity::new, SpawnGroup.MISC)
                    .dimensions(0.5F, 0.5F)
                    .maxTrackingRange(5)
                    .trackingTickInterval(10)
                    .build(ANORITA_TRIDENT_KEY)
    );

    public static final RegistryKey<EntityType<?>> BETITO_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "betito")
    );

    public static final EntityType<BetitoEntity> BETITO = Registry.register(
            Registries.ENTITY_TYPE,
            BETITO_KEY,
            EntityType.Builder.create(BetitoEntity::new, SpawnGroup.MONSTER)
                    .dimensions(1.45F, 2.2F)
                    .maxTrackingRange(8)
                    .build(BETITO_KEY)
    );

    public static final RegistryKey<EntityType<?>> BETITO_VOMIT_PROJECTILE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "betito_vomit_projectile")
    );

    public static final EntityType<BetitoVomitEntity> BETITO_VOMIT_PROJECTILE = Registry.register(
            Registries.ENTITY_TYPE,
            BETITO_VOMIT_PROJECTILE_KEY,
            EntityType.Builder.<BetitoVomitEntity>create(BetitoVomitEntity::new, SpawnGroup.MISC)
                    .dimensions(0.38F, 0.38F)
                    .maxTrackingRange(5)
                    .trackingTickInterval(10)
                    .build(BETITO_VOMIT_PROJECTILE_KEY)
    );

    public static final RegistryKey<EntityType<?>> GUSGRI_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "gusgri")
    );

    public static final EntityType<CasaJoseTorresMobEntity> GUSGRI = Registry.register(
            Registries.ENTITY_TYPE,
            GUSGRI_KEY,
            EntityType.Builder.create(CasaJoseTorresMobEntity::createGusgri, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F)
                    .maxTrackingRange(8)
                    .build(GUSGRI_KEY)
    );

    public static final RegistryKey<EntityType<?>> TIA_KARI_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "tia_kari")
    );

    public static final EntityType<CasaJoseTorresMobEntity> TIA_KARI = Registry.register(
            Registries.ENTITY_TYPE,
            TIA_KARI_KEY,
            EntityType.Builder.create(CasaJoseTorresMobEntity::createTiaKari, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F)
                    .maxTrackingRange(8)
                    .build(TIA_KARI_KEY)
    );

    public static final RegistryKey<EntityType<?>> CARLITA_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "carlita")
    );

    public static final EntityType<CasaJoseTorresMobEntity> CARLITA = Registry.register(
            Registries.ENTITY_TYPE,
            CARLITA_KEY,
            EntityType.Builder.create(CasaJoseTorresMobEntity::createCarlita, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F)
                    .maxTrackingRange(8)
                    .build(CARLITA_KEY)
    );

    public static final RegistryKey<EntityType<?>> GRUPO_FIRME_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "grupo_firme")
    );

    public static final EntityType<CasaJoseTorresMobEntity> GRUPO_FIRME = Registry.register(
            Registries.ENTITY_TYPE,
            GRUPO_FIRME_KEY,
            EntityType.Builder.create(CasaJoseTorresMobEntity::createGrupoFirme, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F)
                    .maxTrackingRange(8)
                    .build(GRUPO_FIRME_KEY)
    );

    public static final RegistryKey<EntityType<?>> MANGO_PROJECTILE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "mango_projectile")
    );

    public static final EntityType<MangoProjectileEntity> MANGO_PROJECTILE = Registry.register(
            Registries.ENTITY_TYPE,
            MANGO_PROJECTILE_KEY,
            EntityType.Builder.<MangoProjectileEntity>create(MangoProjectileEntity::new, SpawnGroup.MISC)
                    .dimensions(0.30F, 0.30F)
                    .maxTrackingRange(5)
                    .trackingTickInterval(10)
                    .build(MANGO_PROJECTILE_KEY)
    );

    public static final RegistryKey<EntityType<?>> TEAR_GAS_PROJECTILE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "tear_gas_projectile")
    );

    public static final EntityType<TearGasProjectileEntity> TEAR_GAS_PROJECTILE = Registry.register(
            Registries.ENTITY_TYPE,
            TEAR_GAS_PROJECTILE_KEY,
            EntityType.Builder.<TearGasProjectileEntity>create(TearGasProjectileEntity::new, SpawnGroup.MISC)
                    .dimensions(0.32F, 0.32F)
                    .maxTrackingRange(6)
                    .trackingTickInterval(10)
                    .build(TEAR_GAS_PROJECTILE_KEY)
    );

    public static final RegistryKey<EntityType<?>> AMLO_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "amlo")
    );

    public static final EntityType<AmloEntity> AMLO = Registry.register(
            Registries.ENTITY_TYPE,
            AMLO_KEY,
            EntityType.Builder.create(AmloEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.8F, 2.2F)
                    .maxTrackingRange(10)
                    .build(AMLO_KEY)
    );

    public static final RegistryKey<EntityType<?>> CLAUDIA_SHEINBAUM_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "claudia_sheinbaum")
    );

    public static final EntityType<ClaudiaSheinbaumEntity> CLAUDIA_SHEINBAUM = Registry.register(
            Registries.ENTITY_TYPE,
            CLAUDIA_SHEINBAUM_KEY,
            EntityType.Builder.create(ClaudiaSheinbaumEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.8F, 2.2F)
                    .maxTrackingRange(12)
                    .build(CLAUDIA_SHEINBAUM_KEY)
    );

    public static final RegistryKey<EntityType<?>> BIENESTAR_CARD_PROJECTILE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "bienestar_card_projectile")
    );

    public static final EntityType<BienestarCardProjectileEntity> BIENESTAR_CARD_PROJECTILE = Registry.register(
            Registries.ENTITY_TYPE,
            BIENESTAR_CARD_PROJECTILE_KEY,
            EntityType.Builder.<BienestarCardProjectileEntity>create(BienestarCardProjectileEntity::new, SpawnGroup.MISC)
                    .dimensions(0.38F, 0.25F)
                    .maxTrackingRange(6)
                    .trackingTickInterval(10)
                    .build(BIENESTAR_CARD_PROJECTILE_KEY)
    );

    public static final RegistryKey<EntityType<?>> DESPENSA_DIF_PROJECTILE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "despensa_dif_projectile")
    );

    public static final EntityType<DespensaDifProjectileEntity> DESPENSA_DIF_PROJECTILE = Registry.register(
            Registries.ENTITY_TYPE,
            DESPENSA_DIF_PROJECTILE_KEY,
            EntityType.Builder.<DespensaDifProjectileEntity>create(DespensaDifProjectileEntity::new, SpawnGroup.MISC)
                    .dimensions(1.65F, 1.45F)
                    .maxTrackingRange(6)
                    .trackingTickInterval(10)
                    .build(DESPENSA_DIF_PROJECTILE_KEY)
    );

    public static final RegistryKey<EntityType<?>> PALACIO_ABANDERADO_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "palacio_abanderado")
    );
    public static final EntityType<PalacioNacionalMobEntity> PALACIO_ABANDERADO = Registry.register(
            Registries.ENTITY_TYPE,
            PALACIO_ABANDERADO_KEY,
            EntityType.Builder.create(PalacioNacionalMobEntity::createAbanderado, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F)
                    .maxTrackingRange(8)
                    .build(PALACIO_ABANDERADO_KEY)
    );

    public static final RegistryKey<EntityType<?>> PALACIO_SERVIDOR_NACION_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "palacio_servidor_nacion")
    );
    public static final EntityType<PalacioNacionalMobEntity> PALACIO_SERVIDOR_NACION = Registry.register(
            Registries.ENTITY_TYPE,
            PALACIO_SERVIDOR_NACION_KEY,
            EntityType.Builder.create(PalacioNacionalMobEntity::createServidorNacion, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F)
                    .maxTrackingRange(8)
                    .build(PALACIO_SERVIDOR_NACION_KEY)
    );

    public static final RegistryKey<EntityType<?>> PALACIO_VOCERO_MANANERA_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "palacio_vocero_mananera")
    );
    public static final EntityType<PalacioNacionalMobEntity> PALACIO_VOCERO_MANANERA = Registry.register(
            Registries.ENTITY_TYPE,
            PALACIO_VOCERO_MANANERA_KEY,
            EntityType.Builder.create(PalacioNacionalMobEntity::createVoceroMananera, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.95F)
                    .maxTrackingRange(8)
                    .build(PALACIO_VOCERO_MANANERA_KEY)
    );

    public static final RegistryKey<EntityType<?>> PALACIO_GRANADERO_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "palacio_granadero")
    );
    public static final EntityType<PalacioNacionalMobEntity> PALACIO_GRANADERO = Registry.register(
            Registries.ENTITY_TYPE,
            PALACIO_GRANADERO_KEY,
            EntityType.Builder.create(PalacioNacionalMobEntity::createGranadero, SpawnGroup.MONSTER)
                    .dimensions(0.7F, 2.0F)
                    .maxTrackingRange(8)
                    .build(PALACIO_GRANADERO_KEY)
    );

    public static final RegistryKey<EntityType<?>> CHAPITO_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "chapito")
    );
    public static final EntityType<ChapitoEntity> CHAPITO = Registry.register(
            Registries.ENTITY_TYPE,
            CHAPITO_KEY,
            EntityType.Builder.create(ChapitoEntity::new, SpawnGroup.MISC)
                    .dimensions(0.6F, 1.8F)
                    .maxTrackingRange(6)
                    .build(CHAPITO_KEY)
    );

    public static final RegistryKey<EntityType<?>> MADURO_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "maduro")
    );
    public static final EntityType<MaduroEntity> MADURO = Registry.register(
            Registries.ENTITY_TYPE,
            MADURO_KEY,
            EntityType.Builder.create(MaduroEntity::new, SpawnGroup.MISC)
                    .dimensions(0.65F, 1.9F)
                    .maxTrackingRange(6)
                    .build(MADURO_KEY)
    );

    public static final RegistryKey<EntityType<?>> PI_DIDI_PRISIONERO_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "pi_didi_prisionero")
    );
    public static final EntityType<WhiteHousePrisonerEntity> PI_DIDI_PRISIONERO = Registry.register(
            Registries.ENTITY_TYPE,
            PI_DIDI_PRISIONERO_KEY,
            EntityType.Builder.create(WhiteHousePrisonerEntity::createPiDidiPrisoner, SpawnGroup.MISC)
                    .dimensions(0.7F, 2.05F)
                    .maxTrackingRange(6)
                    .build(PI_DIDI_PRISIONERO_KEY)
    );

    public static final RegistryKey<EntityType<?>> LON_TERRY_MASK_SHRINE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "lon_terry_mask_shrine")
    );
    public static final EntityType<LonTerryMaskShrineEntity> LON_TERRY_MASK_SHRINE = Registry.register(
            Registries.ENTITY_TYPE,
            LON_TERRY_MASK_SHRINE_KEY,
            EntityType.Builder.<LonTerryMaskShrineEntity>create(LonTerryMaskShrineEntity::new, SpawnGroup.MISC)
                    .dimensions(0.85F, 1.05F)
                    .makeFireImmune()
                    .maxTrackingRange(4)
                    .trackingTickInterval(10)
                    .build(LON_TERRY_MASK_SHRINE_KEY)
    );

    public static final RegistryKey<EntityType<?>> ANTI_LON_TERRY_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "anti_lon_terry")
    );
    public static final EntityType<AntiLonTerryEntity> ANTI_LON_TERRY = Registry.register(
            Registries.ENTITY_TYPE,
            ANTI_LON_TERRY_KEY,
            EntityType.Builder.create(AntiLonTerryEntity::new, SpawnGroup.MONSTER)
                    .dimensions(0.6F, 1.8F)
                    .makeFireImmune()
                    .maxTrackingRange(16)
                    .build(ANTI_LON_TERRY_KEY)
    );

    public static final RegistryKey<EntityType<?>> END_WHALE_KEY = RegistryKey.of(
            RegistryKeys.ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "end_whale")
    );
    public static final EntityType<EndWhaleEntity> END_WHALE = Registry.register(
            Registries.ENTITY_TYPE,
            END_WHALE_KEY,
            EntityType.Builder.create(EndWhaleEntity::new, SpawnGroup.AMBIENT)
                    .dimensions(22.0F, 12.0F)
                    .makeFireImmune()
                    .maxTrackingRange(32)
                    .trackingTickInterval(4)
                    .build(END_WHALE_KEY)
    );

    public static void registerModEntities() {
        Prueba_no1.LOGGER.info("Registrando entidades para " + Prueba_no1.MOD_ID);
        FabricDefaultAttributeRegistry.register(ANTI_LON_TERRY, AntiLonTerryEntity.createAntiLonTerryAttributes());
        FabricDefaultAttributeRegistry.register(END_WHALE, EndWhaleEntity.createEndWhaleAttributes());
        FabricDefaultAttributeRegistry.register(CHAPITO, ChapitoEntity.createChapitoAttributes());
        FabricDefaultAttributeRegistry.register(MADURO, MaduroEntity.createMaduroAttributes());
        FabricDefaultAttributeRegistry.register(PI_DIDI_PRISIONERO, WhiteHousePrisonerEntity.createPrisonerAttributes());
        FabricDefaultAttributeRegistry.register(AMLO, AmloEntity.createAmloAttributes());
        FabricDefaultAttributeRegistry.register(CLAUDIA_SHEINBAUM, ClaudiaSheinbaumEntity.createClaudiaAttributes());
        FabricDefaultAttributeRegistry.register(PALACIO_ABANDERADO, PalacioNacionalMobEntity.createAttributes(PalacioNacionalMobEntity.Variant.ABANDERADO));
        FabricDefaultAttributeRegistry.register(PALACIO_SERVIDOR_NACION, PalacioNacionalMobEntity.createAttributes(PalacioNacionalMobEntity.Variant.SERVIDOR_NACION));
        FabricDefaultAttributeRegistry.register(PALACIO_VOCERO_MANANERA, PalacioNacionalMobEntity.createAttributes(PalacioNacionalMobEntity.Variant.VOCERO_MANANERA));
        FabricDefaultAttributeRegistry.register(PALACIO_GRANADERO, PalacioNacionalMobEntity.createAttributes(PalacioNacionalMobEntity.Variant.GRANADERO));
        FabricDefaultAttributeRegistry.register(PIBBLE, PibbleEntity.createPibbleAttributes());
        FabricDefaultAttributeRegistry.register(VALII_UWU, ValiiUwuEntity.createValiiUwuAttributes());
        FabricDefaultAttributeRegistry.register(ROQUE, RoqueEntity.createRoqueAttributes());
        FabricDefaultAttributeRegistry.register(ZIOX, ZioxEntity.createZioxAttributes());
        FabricDefaultAttributeRegistry.register(CHURRUMAIS, ChurrumaisEntity.createChurrumaisAttributes());
        FabricDefaultAttributeRegistry.register(CHARLIE_KIRK_ALLY, CharlieKirkAllyEntity.createCharlieAllyAttributes());
        FabricDefaultAttributeRegistry.register(AMLO_ALLY, AmloAllyEntity.createAmloAllyAttributes());
        FabricDefaultAttributeRegistry.register(DONALD_TRUMP, DonaldTrumpEntity.createDonaldTrumpAttributes());
        FabricDefaultAttributeRegistry.register(HIPLER, HiplerEntity.createHiplerAttributes());
        FabricDefaultAttributeRegistry.register(CAJERO_OXXO, CajeroOxxoEntity.createCajeroAttributes());
        FabricDefaultAttributeRegistry.register(EL_TAQUERO, TaqueroEntity.createTaqueroAttributes());
        FabricDefaultAttributeRegistry.register(PI_DIDI, PiDidiEntity.createPiDidiAttributes());
        FabricDefaultAttributeRegistry.register(YOSTIN_BIBER, YostinBiberEntity.createYostinBiberAttributes());
        FabricDefaultAttributeRegistry.register(VITOR_JUGO, VitorJugoEntity.createVitorJugoAttributes());
        FabricDefaultAttributeRegistry.register(FER_OVILLA, FerOvillaEntity.createFerOvillaAttributes());
        FabricDefaultAttributeRegistry.register(VALENTINA_PRIETA, ValentinaPrietaEntity.createValentinaPrietaAttributes());
        FabricDefaultAttributeRegistry.register(JEFRI_PENSTEIN, JefriPensteinEntity.createJefriPensteinAttributes());
        FabricDefaultAttributeRegistry.register(JOSE_TORRES, JoseTorresEntity.createJoseTorresAttributes());
        FabricDefaultAttributeRegistry.register(TONY_FASE1, TonyFase1Entity.createTonyFase1Attributes());
        FabricDefaultAttributeRegistry.register(TONY_FASE2, TonyFase2Entity.createTonyFase2Attributes());
        FabricDefaultAttributeRegistry.register(TONY_FASE3, TonyFase3Entity.createTonyFase3Attributes());
        FabricDefaultAttributeRegistry.register(CHARLIE_KIRK, CharlieKirkEntity.createCharlieKirkAttributes());
        FabricDefaultAttributeRegistry.register(WHITE_HOUSE_GUARD_PISTOL, WhiteHouseGuardEntity.createGuardAttributes());
        FabricDefaultAttributeRegistry.register(WHITE_HOUSE_GUARD_RIFLE, WhiteHouseGuardEntity.createGuardAttributes());
        FabricDefaultAttributeRegistry.register(WHITE_HOUSE_GUARD_BAZOOKA,
                WhiteHouseGuardEntity.createGuardAttributes(WhiteHouseGuardEntity.WeaponStyle.BAZOOKA));
        FabricDefaultAttributeRegistry.register(DAMA_DEL_ABISMO, DamaDelAbismoEntity.createDamaDelAbismoAttributes());
        FabricDefaultAttributeRegistry.register(NINA_FUBOLITA, NinaFubolitaEntity.createNinaFubolitaAttributes());
        FabricDefaultAttributeRegistry.register(NINA_FUTBOLISTA, NinaFutbolistaEntity.createNinaFutbolistaAttributes());
        FabricDefaultAttributeRegistry.register(CISTERNA_HOODED_MOLOTOV, CisternaHoodedEntity.createAttributes(CisternaHoodedEntity.Variant.MOLOTOV));
        FabricDefaultAttributeRegistry.register(CISTERNA_HOODED_SIGN, CisternaHoodedEntity.createAttributes(CisternaHoodedEntity.Variant.SIGN));
        FabricDefaultAttributeRegistry.register(CISTERNA_HOODED_GAS, CisternaHoodedEntity.createAttributes(CisternaHoodedEntity.Variant.PEPPER_GAS));
        FabricDefaultAttributeRegistry.register(CISTERNA_HOODED_BLOATED, CisternaHoodedEntity.createAttributes(CisternaHoodedEntity.Variant.BLOATED_BOMBER));
        FabricDefaultAttributeRegistry.register(FEMINISTA, CisternaHoodedEntity.createAttributes(CisternaHoodedEntity.Variant.FEMINISTA));
        FabricDefaultAttributeRegistry.register(BETITO, BetitoEntity.createBetitoAttributes());
        FabricDefaultAttributeRegistry.register(GUSGRI, CasaJoseTorresMobEntity.createAttributes(CasaJoseTorresMobEntity.Member.GUSGRI));
        FabricDefaultAttributeRegistry.register(TIA_KARI, CasaJoseTorresMobEntity.createAttributes(CasaJoseTorresMobEntity.Member.TIA_KARI));
        FabricDefaultAttributeRegistry.register(CARLITA, CasaJoseTorresMobEntity.createAttributes(CasaJoseTorresMobEntity.Member.CARLITA));
        FabricDefaultAttributeRegistry.register(GRUPO_FIRME, CasaJoseTorresMobEntity.createAttributes(CasaJoseTorresMobEntity.Member.GRUPO_FIRME));

        SpawnRestriction.register(YOSTIN_BIBER, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ModEntities::canIslandChildSpawn);
        SpawnRestriction.register(VITOR_JUGO, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ModEntities::canIslandChildSpawn);
        SpawnRestriction.register(FER_OVILLA, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ModEntities::canIslandChildSpawn);
        SpawnRestriction.register(VALENTINA_PRIETA, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ModEntities::canIslandChildSpawn);

        SpawnRestriction.register(WHITE_HOUSE_GUARD_PISTOL, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ModEntities::canWhiteHouseGuardSpawn);
        SpawnRestriction.register(WHITE_HOUSE_GUARD_RIFLE, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ModEntities::canWhiteHouseGuardSpawn);
        SpawnRestriction.register(WHITE_HOUSE_GUARD_BAZOOKA, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ModEntities::canWhiteHouseGuardSpawn);

        SpawnRestriction.register(GUSGRI, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ModEntities::canJoseTorresMobSpawn);
        SpawnRestriction.register(TIA_KARI, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ModEntities::canJoseTorresMobSpawn);
        SpawnRestriction.register(CARLITA, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ModEntities::canJoseTorresMobSpawn);
        SpawnRestriction.register(GRUPO_FIRME, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ModEntities::canJoseTorresMobSpawn);

        SpawnRestriction.register(PALACIO_ABANDERADO, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ModEntities::canPalacioMobSpawn);
        SpawnRestriction.register(PALACIO_SERVIDOR_NACION, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ModEntities::canPalacioMobSpawn);
        SpawnRestriction.register(PALACIO_VOCERO_MANANERA, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ModEntities::canPalacioMobSpawn);
        SpawnRestriction.register(PALACIO_GRANADERO, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ModEntities::canPalacioMobSpawn);
    }

    private static final java.util.Map<net.minecraft.server.world.ServerWorld, long[]> DUNGEON_SPAWN_COUNT_CACHE =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    private static int getCachedDungeonMobCount(
            ServerWorldAccess worldAccess,
            int slotIndex,
            BlockPos pos,
            java.util.function.IntSupplier recompute
    ) {
        net.minecraft.server.world.ServerWorld sw = worldAccess.toServerWorld();
        long now = sw.getTime();
        synchronized (DUNGEON_SPAWN_COUNT_CACHE) {
            long[] cache = DUNGEON_SPAWN_COUNT_CACHE.computeIfAbsent(sw, k -> {
                long[] arr = new long[8];
                arr[0] = -100L;
                arr[2] = -100L;
                arr[4] = -100L;
                arr[6] = -100L;
                return arr;
            });
            int tickIdx = slotIndex * 2;
            int countIdx = tickIdx + 1;
            if (now < cache[tickIdx] || now - cache[tickIdx] >= 15L) {
                cache[tickIdx] = now;
                cache[countIdx] = recompute.getAsInt();
            }
            return (int) cache[countIdx];
        }
    }

    public static boolean canPalacioMobSpawn(
            EntityType<? extends HostileEntity> type,
            ServerWorldAccess world,
            SpawnReason spawnReason,
            BlockPos pos,
            Random random
    ) {
        if (world.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        if (!world.getBlockState(pos.down()).isSolidBlock(world, pos.down())) {
            return false;
        }
        if (!PalacioNacionalStructure.isPosInPalacioNacional(world, pos)) {
            return false;
        }
        int totalPalacioMobs = getCachedDungeonMobCount(world, 0, pos, () ->
                world.getEntitiesByClass(PalacioNacionalMobEntity.class, new Box(pos).expand(140.0D), LivingEntity::isAlive).size());
        if (totalPalacioMobs >= 26) {
            return false;
        }
        Box closeBox = new Box(pos).expand(7.0D);
        var nearby = world.getEntitiesByClass(PalacioNacionalMobEntity.class, new Box(pos).expand(30.0D), LivingEntity::isAlive);
        if (nearby.size() >= 14) {
            return false;
        }
        int closeCount = 0;
        for (PalacioNacionalMobEntity mob : nearby) {
            if (mob.getBoundingBox().intersects(closeBox) && ++closeCount >= 2) {
                return false;
            }
        }
        return true;
    }

    public static boolean canJoseTorresMobSpawn(
            EntityType<? extends HostileEntity> type,
            ServerWorldAccess world,
            SpawnReason spawnReason,
            BlockPos pos,
            Random random
    ) {
        if (world.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        if (!world.getBlockState(pos.down()).isSolidBlock(world, pos.down())) {
            return false;
        }
        if (!CasaJoseTorresStructure.isPosInCasaJoseTorres(world, pos)) {
            return false;
        }
        int totalEstateMobs = getCachedDungeonMobCount(world, 1, pos, () ->
                world.getEntitiesByClass(CasaJoseTorresMobEntity.class, new Box(pos).expand(140.0D), LivingEntity::isAlive).size());
        if (totalEstateMobs >= 24) {
            return false;
        }
        Box closeBox = new Box(pos).expand(7.0D);
        var nearby = world.getEntitiesByClass(CasaJoseTorresMobEntity.class, new Box(pos).expand(28.0D), LivingEntity::isAlive);
        if (nearby.size() >= 12) {
            return false;
        }
        int closeCount = 0;
        for (CasaJoseTorresMobEntity mob : nearby) {
            if (mob.getBoundingBox().intersects(closeBox) && ++closeCount >= 2) {
                return false;
            }
        }
        return true;
    }

    public static boolean canWhiteHouseGuardSpawn(
            EntityType<? extends HostileEntity> type,
            ServerWorldAccess world,
            SpawnReason spawnReason,
            BlockPos pos,
            Random random
    ) {
        if (world.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        if (!world.getBlockState(pos.down()).isSolidBlock(world, pos.down())) {
            return false;
        }
        if (!CasaBlancaStructure.isPosInCasaBlanca(world, pos)) {
            return false;
        }
        int totalDungeonGuards = getCachedDungeonMobCount(world, 2, pos, () ->
                world.getEntitiesByClass(WhiteHouseGuardEntity.class, new Box(pos).expand(140.0D), LivingEntity::isAlive).size());
        if (totalDungeonGuards >= 28) {
            return false;
        }
        Box closeBox = new Box(pos).expand(7.0D);
        var nearby = world.getEntitiesByClass(WhiteHouseGuardEntity.class, new Box(pos).expand(28.0D), LivingEntity::isAlive);
        if (nearby.size() >= 13) {
            return false;
        }
        int closeCount = 0;
        for (WhiteHouseGuardEntity mob : nearby) {
            if (mob.getBoundingBox().intersects(closeBox) && ++closeCount >= 2) {
                return false;
            }
        }
        return true;
    }

    public static boolean isIslandChildMob(LivingEntity entity) {
        return entity instanceof YostinBiberEntity
                || entity instanceof VitorJugoEntity
                || entity instanceof FerOvillaEntity
                || entity instanceof ValentinaPrietaEntity;
    }

    private static boolean canIslandChildSpawn(
            EntityType<? extends HostileEntity> type,
            ServerWorldAccess world,
            SpawnReason spawnReason,
            BlockPos pos,
            Random random
    ) {
        if (world.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        if (pos.getY() < 62 || !world.getBlockState(pos.down()).isSolidBlock(world, pos.down())) {
            return false;
        }
        if (!IslaPensteinStructure.isPosOnIsland(world, pos)) {
            return false;
        }
        int totalIslandMobs = getCachedDungeonMobCount(world, 3, pos, () ->
                world.getEntitiesByClass(HostileEntity.class, new Box(pos).expand(140.0D),
                        m -> m.isAlive() && isIslandChildMob(m)).size());
        if (totalIslandMobs >= 36) {
            return false;
        }
        Box closeBox = new Box(pos).expand(7.0D);
        var nearby = world.getEntitiesByClass(HostileEntity.class, new Box(pos).expand(28.0D),
                m -> m.isAlive() && isIslandChildMob(m));
        if (nearby.size() >= 10) {
            return false;
        }
        int closeCount = 0;
        for (HostileEntity mob : nearby) {
            if (mob.getBoundingBox().intersects(closeBox) && ++closeCount >= 3) {
                return false;
            }
        }
        return true;
    }
}
