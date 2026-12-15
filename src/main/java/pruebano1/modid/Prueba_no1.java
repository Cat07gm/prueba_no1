package pruebano1.modid;

import net.fabricmc.api.ModInitializer;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.LootTables;
import net.minecraft.loot.condition.KilledByPlayerLootCondition;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.condition.RandomChanceWithEnchantedBonusLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.function.EnchantedCountIncreaseLootFunction;
import net.minecraft.loot.function.SetCountLootFunction;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.loot.provider.number.UniformLootNumberProvider;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.Vec3d;
import pruebano1.modid.item.AnoritaArmorItem;
import pruebano1.modid.item.AnoritaSwordItem;
import pruebano1.modid.item.AstralitaCromicaArmorItem;
import pruebano1.modid.item.AstralitaCromicaSwordItem;
import pruebano1.modid.item.JotwilsScarletArmorItem;
import pruebano1.modid.item.RefinedScarletArmorItem;
import pruebano1.modid.item.SalarioImperialArmorItem;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.world.chunk.WorldChunk;
import pruebano1.modid.world.WhiteHousePrisonManager;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import pruebano1.modid.block.RuletaTodoONadaBlockEntity;
import pruebano1.modid.network.DeathMuralOpenPayload;
import pruebano1.modid.network.DownedPlayersSyncPayload;
import pruebano1.modid.network.PrankClientStatePayload;
import pruebano1.modid.network.ReviveHoldPayload;
import pruebano1.modid.network.RuletaActionPayload;
import pruebano1.modid.network.RuletaOpenPayload;
import pruebano1.modid.network.StoryAdminActionPayload;
import pruebano1.modid.world.CasinoPrankManager;
import pruebano1.modid.world.StoryAdminTestManager;
import pruebano1.modid.world.DeathMuralState;
import pruebano1.modid.world.DeathRespawnLockManager;
import pruebano1.modid.world.DownedStateManager;
import pruebano1.modid.world.VoidSkyRescueManager;
import net.minecraft.block.FallingBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleFadeS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureStart;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pruebano1.modid.entity.ActiveBossTracker;
import pruebano1.modid.entity.BetitoEntity;
import pruebano1.modid.entity.CasaJoseTorresMobEntity;
import pruebano1.modid.entity.CharlieEpsteinSummonHelper;
import pruebano1.modid.entity.CharlieKirkEntity;
import pruebano1.modid.entity.CisternaHoodedEntity;
import pruebano1.modid.entity.DamaDelAbismoEntity;
import pruebano1.modid.entity.DonaldTrumpEntity;
import pruebano1.modid.entity.JefriPensteinEntity;
import pruebano1.modid.entity.JoseTorresEntity;
import pruebano1.modid.entity.ModEntities;
import pruebano1.modid.entity.NinaFubolitaEntity;
import pruebano1.modid.entity.PalacioNacionalMobEntity;
import pruebano1.modid.entity.PiDidiEntity;
import pruebano1.modid.entity.PibbleEntity;
import pruebano1.modid.entity.ValiiUwuEntity;
import pruebano1.modid.entity.WhiteHouseGuardEntity;
import pruebano1.modid.network.CharlieEpsteinPopupPayload;
import pruebano1.modid.network.CisternaBoundsPayload;
import pruebano1.modid.network.PibbleActionPayload;
import pruebano1.modid.network.PibbleDialoguePayload;
import pruebano1.modid.network.PibbleOpenMenuPayload;
import pruebano1.modid.network.PlayerDeathKoPayload;
import pruebano1.modid.network.ValiiUwuActionPayload;
import pruebano1.modid.network.ValiiUwuOpenMenuPayload;
import pruebano1.modid.network.AntiArenaStatePayload;
import pruebano1.modid.network.AntiColossalAttackPayload;
import pruebano1.modid.network.AntiGlitchWavePayload;
import pruebano1.modid.network.AntiGrabTapPayload;
import pruebano1.modid.network.AstralitaSpikeChargePayload;
import pruebano1.modid.network.DungeonBowArrowSyncPayload;
import pruebano1.modid.network.CompanionActionPayload;
import pruebano1.modid.network.CompanionMenuPayload;
import pruebano1.modid.network.DailyMissionJokeCompletePayload;
import pruebano1.modid.network.DailyMissionSyncPayload;
import pruebano1.modid.network.StoryDialoguePayload;
import pruebano1.modid.network.StoryProgressionSyncPayload;
import pruebano1.modid.world.AntiGlitchWaveManager;
import pruebano1.modid.world.AntiLonTerryDungeonManager;
import pruebano1.modid.world.AntiLonTerryDungeonStructure;
import pruebano1.modid.world.AntiLonTerryDungeonWorldState;
import pruebano1.modid.world.AstralitaSpikeChargeManager;
import pruebano1.modid.world.DailyMissionManager;
import pruebano1.modid.world.PibbleManager;
import pruebano1.modid.world.StoryDialogueManager;
import pruebano1.modid.world.StoryNpcManager;
import pruebano1.modid.world.StoryProgressionState;
import pruebano1.modid.world.ValiiUwuManager;
import pruebano1.modid.world.CasaBlancaCustomEdits;
import pruebano1.modid.world.CasaBlancaPiece;
import pruebano1.modid.world.CasaBlancaStructure;
import pruebano1.modid.world.CasaBlancaWorldState;
import pruebano1.modid.world.CasaJoseTorresCustomEdits;
import pruebano1.modid.world.CasaJoseTorresPiece;
import pruebano1.modid.world.CasaJoseTorresStructure;
import pruebano1.modid.world.CasaJoseTorresWorldState;
import pruebano1.modid.world.CisternaCustomEdits;
import pruebano1.modid.world.CisternaHordeManager;
import pruebano1.modid.world.CisternaPiece;
import pruebano1.modid.world.CisternaStructure;
import pruebano1.modid.world.CisternaWorldState;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.IslaPensteinCustomEdits;
import pruebano1.modid.world.IslaPensteinPiece;
import pruebano1.modid.world.IslaPensteinStructure;
import pruebano1.modid.world.IslaPensteinWorldState;
import pruebano1.modid.world.ModStructures;
import pruebano1.modid.world.PalacioNacionalCustomEdits;
import pruebano1.modid.world.PalacioNacionalPiece;
import pruebano1.modid.world.PalacioNacionalStructure;
import pruebano1.modid.world.PalacioNacionalWorldState;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.registry.Registries;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;

public class Prueba_no1 implements ModInitializer {
	public static final String MOD_ID = "prueba_no1";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	private static final Set<UUID> PLAYERS_IN_ISLA_PENSTEIN = new HashSet<>();
	private static final Set<UUID> PLAYERS_IN_CASA_JOSE_TORRES = new HashSet<>();
	private static final Set<UUID> PLAYERS_IN_CASA_BLANCA = new HashSet<>();
	private static final Set<UUID> PLAYERS_IN_PALACIO_NACIONAL = new HashSet<>();
	private static final Set<UUID> PLAYERS_IN_CISTERNA = new HashSet<>();
	private static final Set<BlockPos> PLACED_DUNGEON_WAYSTONES = new HashSet<>();
	private static final Set<Long> VALIDATED_ISLAND_CENTERS = new HashSet<>();
	private static final Set<Long> INVALID_ISLAND_CENTERS = new HashSet<>();
	private static final Map<UUID, Long> LAST_SALARIO_IMPERIAL_PULSE_TICK = new ConcurrentHashMap<>();
	private record PendingChunkLootCheck(int chunkX, int chunkZ, WeakReference<WorldChunk> chunkRef) {}
	private static final Queue<PendingChunkLootCheck> PENDING_OVERWORLD_CHUNK_LOOT_CHECKS = new ConcurrentLinkedQueue<>();
	private static final Set<Long> QUEUED_OVERWORLD_CHUNK_LOOT_CHECKS = ConcurrentHashMap.newKeySet();
	private static final DustParticleEffect JOTWILS_WARM_EMBER = new DustParticleEffect(0xFF7B00, 0.7F);
	private static int islandTitleCheckTimer = 0;
	private static int heavyMaintenanceCycle = 0;

	@Override
	public void onInitialize() {
		LOGGER.info("Hello Fabric world");
		ModConfig.load();
		ModSounds.registerModSounds();
		ModParticles.registerModParticles();
		ModEffects.registerModEffects();
		ModEntities.registerModEntities();
		ModItemGroups.registerItemGroups();
		ModItem.registerModItems();
		ModBlocks.registerModBlocks();
		net.minecraft.registry.Registry.register(
				net.minecraft.registry.Registries.RECIPE_SERIALIZER,
				Identifier.of(MOD_ID, "marijuana_infused_food"),
				pruebano1.modid.recipe.MarijuanaInfusedFoodRecipe.SERIALIZER
		);
		ModBlockEntities.registerModBlockEntities();
		pruebano1.modid.village.ModVillagers.registerModVillagers();
		pruebano1.modid.screen.ModScreenHandlers.registerScreenHandlers();
		ModStructures.registerModStructures();
		ModWorldGeneration.generateModWorldGen();

		// Configuración de botín
		LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
			if (source.isBuiltin()) {
				if (EntityType.GHAST.getLootTableKey().map(k -> k.equals(key)).orElse(false)) {
					LootPool.Builder pool = LootPool.builder()
							.rolls(ConstantLootNumberProvider.create(1.0F))
							.conditionally(KilledByPlayerLootCondition.builder())
							.conditionally(RandomChanceWithEnchantedBonusLootCondition.builder(registries, 0.85F, 0.05F))
							.with(ItemEntry.builder(ModItem.FIRE_BALL)
									.apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(1.0F, 2.0F)))
									.apply(EnchantedCountIncreaseLootFunction.builder(registries, UniformLootNumberProvider.create(0.0F, 1.0F))));
					tableBuilder.pool(pool);
				} else if (EntityType.BLAZE.getLootTableKey().map(k -> k.equals(key)).orElse(false)) {
					LootPool.Builder pool = LootPool.builder()
							.rolls(ConstantLootNumberProvider.create(1.0F))
							.conditionally(KilledByPlayerLootCondition.builder())
							.conditionally(RandomChanceWithEnchantedBonusLootCondition.builder(registries, 0.55F, 0.12F))
							.with(ItemEntry.builder(ModItem.FIRE_BALL)
									.apply(SetCountLootFunction.builder(ConstantLootNumberProvider.create(1.0F)))
									.apply(EnchantedCountIncreaseLootFunction.builder(registries, UniformLootNumberProvider.create(0.0F, 1.0F))));
					tableBuilder.pool(pool);
				} else if (LootTables.END_CITY_TREASURE_CHEST.equals(key)) {
					LootPool.Builder lonTotemPool = LootPool.builder()
							.rolls(ConstantLootNumberProvider.create(1.0F))
							.conditionally(RandomChanceLootCondition.builder(0.10F))
							.with(ItemEntry.builder(ModItem.LONTOTEM)
									.apply(SetCountLootFunction.builder(ConstantLootNumberProvider.create(1.0F))));
					tableBuilder.pool(lonTotemPool);

					LootPool.Builder marijuanaPool = LootPool.builder()
							.rolls(ConstantLootNumberProvider.create(1.0F))
							.conditionally(RandomChanceLootCondition.builder(0.40F))
							.with(ItemEntry.builder(ModItem.MARIJUANA)
									.apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(1.0F, 3.0F))));
					tableBuilder.pool(marijuanaPool);

					LootPool.Builder maskPool = LootPool.builder()
							.rolls(ConstantLootNumberProvider.create(1.0F))
							.conditionally(RandomChanceLootCondition.builder(0.06F))
							.with(ItemEntry.builder(ModItem.LON_TERRY_MASK)
									.apply(SetCountLootFunction.builder(ConstantLootNumberProvider.create(1.0F))));
					tableBuilder.pool(maskPool);
				} else if (LootTables.PILLAGER_OUTPOST_CHEST.equals(key)) {
					LootPool.Builder dossierPool = LootPool.builder()
							.rolls(ConstantLootNumberProvider.create(1.0F))
							.conditionally(RandomChanceLootCondition.builder(0.30F))
							.with(ItemEntry.builder(ModItem.EXPEDIENTE_CIFRADO_MAZI)
									.apply(SetCountLootFunction.builder(ConstantLootNumberProvider.create(1.0F))));
					tableBuilder.pool(dossierPool);

					LootPool.Builder credPool = LootPool.builder()
							.rolls(ConstantLootNumberProvider.create(1.0F))
							.conditionally(RandomChanceLootCondition.builder(0.12F))
							.with(ItemEntry.builder(ModItem.CREDENCIAL_DIPLOMATICA)
									.apply(SetCountLootFunction.builder(ConstantLootNumberProvider.create(1.0F))));
					tableBuilder.pool(credPool);
				} else if (isIsraelitaVillageHouseChest(key)) {
					LootPool.Builder harvestPool = LootPool.builder()
							.rolls(ConstantLootNumberProvider.create(1.0F))
							.conditionally(RandomChanceLootCondition.builder(0.35F))
							.with(ItemEntry.builder(ModItem.MANGO)
									.apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(1.0F, 2.0F))))
							.with(ItemEntry.builder(ModItem.BANANA)
									.apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(1.0F, 2.0F))))
							.with(ItemEntry.builder(ModItem.AGUACATE)
									.apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(1.0F, 2.0F))))
							.with(ItemEntry.builder(ModItem.LIMON)
									.apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(1.0F, 2.0F))));
					tableBuilder.pool(harvestPool);

					LootPool.Builder villageCoinPool = LootPool.builder()
							.rolls(ConstantLootNumberProvider.create(1.0F))
							.conditionally(RandomChanceLootCondition.builder(0.18F))
							.with(ItemEntry.builder(ModItem.TONY_COIN)
									.apply(SetCountLootFunction.builder(ConstantLootNumberProvider.create(1.0F))));
					tableBuilder.pool(villageCoinPool);
				}
			}
			if (!isIsraelitaVillageHouseChest(key)) {
				appendWorldChestTonyCoinPool(key.getValue(), tableBuilder);
			}
			appendUndergroundChestStoneHeartPool(key, tableBuilder);
		});

		// Registrar paquetes de red del mod
		PayloadTypeRegistry.playS2C().register(PlayerDeathKoPayload.ID, PlayerDeathKoPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(
				pruebano1.modid.network.PocketTotemPopPayload.ID,
				pruebano1.modid.network.PocketTotemPopPayload.CODEC
		);
		PayloadTypeRegistry.playS2C().register(CharlieEpsteinPopupPayload.ID, CharlieEpsteinPopupPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(DownedPlayersSyncPayload.ID, DownedPlayersSyncPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(PrankClientStatePayload.ID, PrankClientStatePayload.CODEC);
		PayloadTypeRegistry.playS2C().register(RuletaOpenPayload.ID, RuletaOpenPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(DeathMuralOpenPayload.ID, DeathMuralOpenPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(ReviveHoldPayload.ID, ReviveHoldPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(RuletaActionPayload.ID, RuletaActionPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(
				pruebano1.modid.network.CasinoBoundsPayload.ID,
				pruebano1.modid.network.CasinoBoundsPayload.CODEC
		);

		PayloadTypeRegistry.playS2C().register(
				pruebano1.modid.network.LobbyBoundsPayload.ID,
				pruebano1.modid.network.LobbyBoundsPayload.CODEC
		);
		PayloadTypeRegistry.playS2C().register(
				CisternaBoundsPayload.ID,
				CisternaBoundsPayload.CODEC
		);
		PayloadTypeRegistry.playS2C().register(
				pruebano1.modid.network.SprayPaintSplatterPayload.ID,
				pruebano1.modid.network.SprayPaintSplatterPayload.CODEC
		);
		PayloadTypeRegistry.playS2C().register(
				AntiGlitchWavePayload.ID,
				AntiGlitchWavePayload.CODEC
		);
		PayloadTypeRegistry.playS2C().register(
				AntiArenaStatePayload.ID,
				AntiArenaStatePayload.CODEC
		);
		PayloadTypeRegistry.playS2C().register(
				AntiColossalAttackPayload.ID,
				AntiColossalAttackPayload.CODEC
		);
		PayloadTypeRegistry.playC2S().register(
				AntiGrabTapPayload.ID,
				AntiGrabTapPayload.CODEC
		);
		ServerPlayNetworking.registerGlobalReceiver(AntiGrabTapPayload.ID, (payload, context) ->
				context.server().execute(() ->
						pruebano1.modid.entity.AntiLonTerryEntity.handlePlayerGrabTap(context.player(), payload.bossEntityId()))
		);
		PayloadTypeRegistry.playS2C().register(
				AstralitaSpikeChargePayload.ID,
				AstralitaSpikeChargePayload.CODEC
		);
		PayloadTypeRegistry.playS2C().register(
				DungeonBowArrowSyncPayload.ID,
				DungeonBowArrowSyncPayload.CODEC
		);
		PayloadTypeRegistry.playS2C().register(
				pruebano1.modid.network.DungeonProgressionPayload.ID,
				pruebano1.modid.network.DungeonProgressionPayload.CODEC
		);
		PayloadTypeRegistry.playS2C().register(DailyMissionSyncPayload.ID, DailyMissionSyncPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(DailyMissionJokeCompletePayload.ID, DailyMissionJokeCompletePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(DailyMissionJokeCompletePayload.ID, (payload, context) ->
				context.server().execute(() -> DailyMissionManager.handleJokeCompletePacket(context.player()))
		);
		PayloadTypeRegistry.playS2C().register(PibbleOpenMenuPayload.ID, PibbleOpenMenuPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(PibbleDialoguePayload.ID, PibbleDialoguePayload.CODEC);
		PayloadTypeRegistry.playC2S().register(PibbleActionPayload.ID, PibbleActionPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(PibbleActionPayload.ID, (payload, context) ->
				context.server().execute(() -> PibbleManager.handleAction(context.player(), payload))
		);
		PayloadTypeRegistry.playS2C().register(ValiiUwuOpenMenuPayload.ID, ValiiUwuOpenMenuPayload.CODEC);
		PayloadTypeRegistry.playC2S().register(ValiiUwuActionPayload.ID, ValiiUwuActionPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ValiiUwuActionPayload.ID, (payload, context) ->
				context.server().execute(() -> ValiiUwuEntity.handleAction(context.player(), payload))
		);
		PayloadTypeRegistry.playS2C().register(StoryDialoguePayload.ID, StoryDialoguePayload.CODEC);
		PayloadTypeRegistry.playS2C().register(StoryProgressionSyncPayload.ID, StoryProgressionSyncPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(CompanionMenuPayload.ID, CompanionMenuPayload.CODEC);
		PayloadTypeRegistry.playS2C().register(
				pruebano1.modid.network.StoryNpcMenuPayload.ID,
				pruebano1.modid.network.StoryNpcMenuPayload.CODEC
		);
		PayloadTypeRegistry.playC2S().register(
				pruebano1.modid.network.StoryNpcActionPayload.ID,
				pruebano1.modid.network.StoryNpcActionPayload.CODEC
		);
		ServerPlayNetworking.registerGlobalReceiver(
				pruebano1.modid.network.StoryNpcActionPayload.ID,
				(payload, context) -> context.server().execute(() ->
						pruebano1.modid.world.StoryNpcMenuManager.handleAction(context.player(), payload)
				)
		);
		PayloadTypeRegistry.playS2C().register(
				pruebano1.modid.network.ArmandoEventSyncPayload.ID,
				pruebano1.modid.network.ArmandoEventSyncPayload.CODEC
		);
		PayloadTypeRegistry.playS2C().register(
				pruebano1.modid.network.ArmandoShadowEntitySyncPayload.ID,
				pruebano1.modid.network.ArmandoShadowEntitySyncPayload.CODEC
		);
		PayloadTypeRegistry.playS2C().register(
				pruebano1.modid.network.NocheRedsSyncPayload.ID,
				pruebano1.modid.network.NocheRedsSyncPayload.CODEC
		);
		PayloadTypeRegistry.playS2C().register(
				pruebano1.modid.network.DesarmandoSyncPayload.ID,
				pruebano1.modid.network.DesarmandoSyncPayload.CODEC
		);
		PayloadTypeRegistry.playS2C().register(
				pruebano1.modid.network.ElectrifiedPlayersSyncPayload.ID,
				pruebano1.modid.network.ElectrifiedPlayersSyncPayload.CODEC
		);
		pruebano1.modid.world.ArmandoElOrdenManager.registerEvents();
		pruebano1.modid.world.OreProgressionHelper.register();
		PayloadTypeRegistry.playC2S().register(CompanionActionPayload.ID, CompanionActionPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(CompanionActionPayload.ID, (payload, context) ->
				context.server().execute(() -> StoryNpcManager.handleCompanionAction(context.player(), payload))
		);
		PayloadTypeRegistry.playC2S().register(StoryAdminActionPayload.ID, StoryAdminActionPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(StoryAdminActionPayload.ID, (payload, context) ->
				context.server().execute(() -> StoryAdminTestManager.handlePayload(context.player(), payload))
		);
		PayloadTypeRegistry.playS2C().register(
				pruebano1.modid.network.StoryDialogueEditorSyncPayload.ID,
				pruebano1.modid.network.StoryDialogueEditorSyncPayload.CODEC
		);
		PayloadTypeRegistry.playS2C().register(
				pruebano1.modid.network.TearGasBlurPayload.ID,
				pruebano1.modid.network.TearGasBlurPayload.CODEC
		);
		PayloadTypeRegistry.playS2C().register(
				pruebano1.modid.network.BossAttackVfxPayload.ID,
				pruebano1.modid.network.BossAttackVfxPayload.CODEC
		);
		PayloadTypeRegistry.playC2S().register(
				pruebano1.modid.network.StoryDialogueAdminPayload.ID,
				pruebano1.modid.network.StoryDialogueAdminPayload.CODEC
		);
		ServerPlayNetworking.registerGlobalReceiver(
				pruebano1.modid.network.StoryDialogueAdminPayload.ID,
				(payload, context) -> context.server().execute(() ->
						pruebano1.modid.world.StoryDialogueRegistry.handleAdminPayload(context.player(), payload))
		);
		PayloadTypeRegistry.playC2S().register(
				pruebano1.modid.network.RefreshRenderedBlocksPayload.ID,
				pruebano1.modid.network.RefreshRenderedBlocksPayload.CODEC
		);
		ServerPlayNetworking.registerGlobalReceiver(
				pruebano1.modid.network.RefreshRenderedBlocksPayload.ID,
				(payload, context) -> context.server().execute(() ->
						pruebano1.modid.world.BlockConnectionUpdater.handleClientRequest(
								context.player(), payload.chunkRadius()))
		);
		ServerPlayNetworking.registerGlobalReceiver(ReviveHoldPayload.ID, (payload, context) ->
				context.server().execute(() -> DownedStateManager.handleReviveHoldPacket(context.player(), payload))
		);
		ServerPlayNetworking.registerGlobalReceiver(RuletaActionPayload.ID, (payload, context) ->
				context.server().execute(() -> {
					ServerPlayerEntity sp = context.player();
					if (sp != null && sp.squaredDistanceTo(Vec3d.ofCenter(payload.pos())) <= 64.0D) {
						ServerWorld sw = sp.getServerWorld();
						if (sw.getBlockEntity(payload.pos()) instanceof RuletaTodoONadaBlockEntity roulette) {
							roulette.handleAction(sw, sp, payload);
						}
					}
				})
		);

		pruebano1.modid.casino.CasinoSongs.registerCasinoSongs();
		PayloadTypeRegistry.playC2S().register(
				pruebano1.modid.network.CasinoMusicControlPayload.ID,
				pruebano1.modid.network.CasinoMusicControlPayload.CODEC
		);
		PayloadTypeRegistry.playS2C().register(
				pruebano1.modid.network.CasinoMusicStatePayload.ID,
				pruebano1.modid.network.CasinoMusicStatePayload.CODEC
		);
		PayloadTypeRegistry.playS2C().register(
				pruebano1.modid.network.CreeperShieldSyncPayload.ID,
				pruebano1.modid.network.CreeperShieldSyncPayload.CODEC
		);
		PayloadTypeRegistry.playS2C().register(
				pruebano1.modid.network.CreeperShieldTriggerPayload.ID,
				pruebano1.modid.network.CreeperShieldTriggerPayload.CODEC
		);
		ServerPlayNetworking.registerGlobalReceiver(pruebano1.modid.network.CasinoMusicControlPayload.ID, (payload, context) ->
				context.server().execute(() -> pruebano1.modid.casino.CasinoMusicManager.handleControl(context.player(), payload))
		);
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			ServerPlayerEntity joined = handler.getPlayer();
			pruebano1.modid.casino.CasinoMusicManager.sendTo(joined);
			DungeonProgressionState.syncToPlayer(joined);
			StoryProgressionState.syncToPlayer(joined);
			pruebano1.modid.world.EncyclopediaRecipeBookSync.syncForPlayer(joined);
			StoryDialogueManager.ensurePlayerHasStarterLupaIfUnlocked(joined);
			pruebano1.modid.world.NpcAmbientTipsManager.onPlayerJoin(joined);
			pruebano1.modid.world.StorySideQuestManager.syncPermanentRewardsForPlayer(joined, false);
			DailyMissionManager.onPlayerJoin(joined);
			DownedStateManager.onPlayerJoin(joined);
			pruebano1.modid.world.ElectrificationManager.onPlayerJoin(joined);
			CasinoPrankManager.onPlayerJoin(joined);
			DeathMuralState.onPlayerJoin(joined);
			AstralitaSpikeChargeManager.onPlayerJoin(joined);
			ServerWorld overworldJoin = server.getOverworld();
			if (overworldJoin != null) {
				ServerPlayNetworking.send(joined, CisternaStructure.getBoundsPayload(overworldJoin));
			}
			AntiLonTerryDungeonManager.syncToPlayer(joined);
			pruebano1.modid.world.ArmandoElOrdenManager.onPlayerJoin(joined);
			pruebano1.modid.world.NocheRedsManager.onPlayerJoin(joined);
			pruebano1.modid.world.DesarmandoElDesordenManager.onPlayerJoin(joined);
			pruebano1.modid.entity.AntiLonTerryEntity.restoreGravityIfNotGrabbed(joined);
			pruebano1.modid.world.ModAdvancements.syncForPlayer(joined);
			pruebano1.modid.world.CreeperShieldManager.syncToPlayer(joined);
		});
		net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents.START_TRACKING.register((trackedEntity, trackingPlayer) -> {
			pruebano1.modid.world.ArmandoElOrdenManager.onStartTracking(trackedEntity, trackingPlayer);
			if (trackedEntity instanceof net.minecraft.entity.projectile.PersistentProjectileEntity
					&& trackedEntity instanceof pruebano1.modid.item.DungeonBowArrowAccess access
					&& access.prueba_no1$getBowKind() != null) {
				ServerPlayNetworking.send(trackingPlayer, new DungeonBowArrowSyncPayload(
						trackedEntity.getId(),
						(byte) access.prueba_no1$getBowKind().ordinal(),
						(byte) (access.prueba_no1$getRolledAbilityMask() & 0xFF)
				));
			}
		});
		ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) ->
				AntiLonTerryDungeonManager.syncToPlayer(player)
		);
		net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
				pruebano1.modid.world.StorySideQuestManager.syncPermanentRewardsForPlayer(newPlayer, !alive);
				pruebano1.modid.world.AllyProgressionManager.onPlayerRespawn(newPlayer, !alive);
				pruebano1.modid.world.CreeperShieldManager.syncToPlayer(newPlayer);
				pruebano1.modid.world.EncyclopediaRecipeBookSync.syncForPlayer(newPlayer);
				if (!alive) {
					StoryNpcManager.onPlayerRespawnAfterDeath(newPlayer);
				}
		});
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			ServerPlayerEntity left = handler.getPlayer();
			UUID leftUuid = left.getUuid();
			PLAYERS_IN_ISLA_PENSTEIN.remove(leftUuid);
			PLAYERS_IN_CASA_JOSE_TORRES.remove(leftUuid);
			PLAYERS_IN_CASA_BLANCA.remove(leftUuid);
			PLAYERS_IN_PALACIO_NACIONAL.remove(leftUuid);
			PLAYERS_IN_CISTERNA.remove(leftUuid);
			DailyMissionManager.onPlayerDisconnect(leftUuid);
			DownedStateManager.onPlayerDeathOrDisconnect(left);
			pruebano1.modid.world.ElectrificationManager.onPlayerDeathOrDisconnect(left);
			CasinoPrankManager.onPlayerDisconnectOrDeath(left);
			pruebano1.modid.world.MarijuanaFoodBoostManager.onPlayerDisconnectOrDeath(left);
			pruebano1.modid.world.NpcAmbientTipsManager.onPlayerDisconnect(leftUuid);
			pruebano1.modid.world.WorldDayDifficultyManager.onPlayerDisconnect(leftUuid);
			DeathRespawnLockManager.onDisconnect(leftUuid);
			AstralitaSpikeChargeManager.onPlayerDisconnectOrDeath(left);
			pruebano1.modid.entity.AntiLonTerryEntity.onPlayerDisconnect(left);
			pruebano1.modid.world.AntiGlitchOverworldAttackManager.onPlayerDisconnect(left);
			AntiLonTerryDungeonManager.onPlayerDisconnect(leftUuid);
			pruebano1.modid.world.AnoritaCraftLockHelper.onPlayerDisconnect(leftUuid);
			VoidSkyRescueManager.onPlayerDisconnect(leftUuid);
			LAST_SALARIO_IMPERIAL_PULSE_TICK.remove(leftUuid);
			pruebano1.modid.item.AnoritaSwordItem.onPlayerDisconnect(leftUuid);
			pruebano1.modid.item.AstralitaCromicaToolHelper.onPlayerDisconnect(leftUuid);
			pruebano1.modid.item.CorazonDePiedraItem.onPlayerDisconnect(leftUuid);
			pruebano1.modid.item.DungeonBowItem.onPlayerDisconnect(leftUuid);
			pruebano1.modid.world.ModAdvancements.onPlayerDisconnect(leftUuid);
		});

		pruebano1.modid.world.StoryDialogueRegistry.ensureLoaded();
		pruebano1.modid.world.DrafteaCasinoProtection.registerServer();
		pruebano1.modid.world.StoryActInterludeManager.registerCallbacks();
		pruebano1.modid.compat.WaystonesIntegration.registerIfLoaded();

		AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) -> {
			if (!world.isClient() && (DownedStateManager.isDowned(player)
					|| pruebano1.modid.world.ElectrificationManager.isElectrified(player))) {
				return ActionResult.FAIL;
			}
			if (world instanceof ServerWorld sw && !player.isCreative() && WhiteHousePrisonManager.isProtectedPrisonBlock(sw, pos)) {
				return ActionResult.FAIL;
			}
			return ActionResult.PASS;
		});
		PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
			if (!world.isClient() && (DownedStateManager.isDowned(player)
					|| pruebano1.modid.world.ElectrificationManager.isElectrified(player))) {
				return false;
			}
			if (world instanceof ServerWorld sw && !player.isCreative() && WhiteHousePrisonManager.isProtectedPrisonBlock(sw, pos)) {
				return false;
			}
			if (!world.isClient()) {
				pruebano1.modid.item.AstralitaCromicaToolHelper.captureHitFace(player);
				if (pruebano1.modid.item.AstralitaCromicaHoeItem.tryInterceptMatureCropBreak(world, player, pos, state)) {
					return false;
				}
			}
			return true;
		});
		PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
			DailyMissionManager.onBlockBroken(world, player, pos, state);
			pruebano1.modid.item.AstralitaCromicaToolHelper.onAfterBlockBroken(world, player, pos, state);
		});
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
			if (!world.isClient() && (DownedStateManager.isDowned(player)
					|| pruebano1.modid.world.ElectrificationManager.isElectrified(player))) {
				return ActionResult.FAIL;
			}
			ItemStack held = player.getStackInHand(hand);
			if (held.isOf(ModItem.MIONLIR)
					&& !player.isSpectator()
					&& pruebano1.modid.item.MionlirItem.isEligibleTeammate(player, entity)
					&& entity instanceof LivingEntity livingTarget) {
				return pruebano1.modid.item.MionlirItem.tryRepairTeammateArmor(world, player, livingTarget, hand, held);
			}
			return ActionResult.PASS;
		});
		UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
			if (!world.isClient() && pruebano1.modid.world.ElectrificationManager.isElectrified(player)) {
				return ActionResult.FAIL;
			}
			ActionResult catPanaResult = pruebano1.modid.world.CreeperShieldManager.handleEntityUse(player, world, hand, entity);
			if (catPanaResult != ActionResult.PASS) {
				return catPanaResult;
			}
			return ActionResult.PASS;
		});
		UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
			if (!world.isClient() && (DownedStateManager.isDowned(player)
					|| DownedStateManager.isRevivingAnyTeammate(player)
					|| pruebano1.modid.world.ElectrificationManager.isElectrified(player))) {
				return ActionResult.FAIL;
			}
			if (!world.isClient()
					&& world instanceof ServerWorld sw
					&& sw.getBlockEntity(hitResult.getBlockPos()) instanceof LootableContainerBlockEntity chest
					&& hasVanillaLootTable(chest)
					&& isPosInAnyModDungeon(sw, hitResult.getBlockPos())) {
				clearVanillaLootContainer(sw, hitResult.getBlockPos(), chest);
				return ActionResult.SUCCESS;
			}
			if (!world.isClient()
					&& world instanceof ServerWorld sw
					&& sw.getRegistryKey() == World.OVERWORLD
					&& sw.getBlockState(hitResult.getBlockPos()).isOf(Blocks.CHEST)
					&& CasaJoseTorresStructure.isPosInCasaJoseTorres(sw, hitResult.getBlockPos())) {
				CasaJoseTorresStructure.HouseAnchor houseAnchor = CasaJoseTorresStructure.getOrResolveUniqueAnchor(sw);
				if (houseAnchor != null) {
					CasaJoseTorresWorldState houseState = CasaJoseTorresWorldState.get(sw);
					BlockPos clickedPos = hitResult.getBlockPos();
					if (sw.getBlockEntity(clickedPos) instanceof LootableContainerBlockEntity houseChest) {
						CasaJoseTorresCustomEdits.stockExistingWorldChestIfNeeded(sw, houseAnchor, houseState, clickedPos, houseChest);
					}
					for (net.minecraft.util.math.Direction dir : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
						BlockPos adjPos = clickedPos.offset(dir);
						if (isWorldChunkReady(sw, adjPos.getX() >> 4, adjPos.getZ() >> 4)
								&& sw.getBlockState(adjPos).isOf(Blocks.CHEST)
								&& sw.getBlockEntity(adjPos) instanceof LootableContainerBlockEntity adjChest) {
							CasaJoseTorresCustomEdits.stockExistingWorldChestIfNeeded(sw, houseAnchor, houseState, adjPos, adjChest);
						}
					}
				}
			}
			if (!world.isClient()
					&& world instanceof ServerWorld sw
					&& sw.getRegistryKey() == World.OVERWORLD) {
				BlockPos clickedPos = hitResult.getBlockPos();
				net.minecraft.block.BlockState clickedState = sw.getBlockState(clickedPos);
				boolean isChestLike = clickedState.isOf(Blocks.CHEST) || clickedState.isOf(Blocks.TRAPPED_CHEST);
				boolean isContainerLike = isChestLike || clickedState.isOf(Blocks.BARREL);
				if (isContainerLike && CasaBlancaStructure.isPosInCasaBlanca(sw, clickedPos)) {
					CasaBlancaStructure.WhiteHouseAnchor blancaAnchor = CasaBlancaStructure.getOrResolveUniqueAnchor(sw);
					if (blancaAnchor != null) {
						CasaBlancaWorldState blancaState = CasaBlancaWorldState.get(sw);
						if (sw.getBlockEntity(clickedPos) instanceof LootableContainerBlockEntity container) {
							CasaBlancaCustomEdits.stockExistingWorldChestIfNeeded(sw, blancaAnchor, blancaState, clickedPos, container);
						}
						if (clickedState.isOf(Blocks.CHEST)) {
							for (net.minecraft.util.math.Direction dir : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
								BlockPos adjPos = clickedPos.offset(dir);
								if (isWorldChunkReady(sw, adjPos.getX() >> 4, adjPos.getZ() >> 4)
										&& sw.getBlockState(adjPos).isOf(Blocks.CHEST)
										&& sw.getBlockEntity(adjPos) instanceof LootableContainerBlockEntity adjChest) {
									CasaBlancaCustomEdits.stockExistingWorldChestIfNeeded(sw, blancaAnchor, blancaState, adjPos, adjChest);
								}
							}
						}
					}
				} else if (isContainerLike && PalacioNacionalStructure.isPosInPalacioNacional(sw, clickedPos)) {
					PalacioNacionalStructure.PalaceAnchor palacioAnchor = PalacioNacionalStructure.getOrResolveUniqueAnchor(sw);
					if (palacioAnchor != null) {
						PalacioNacionalWorldState palacioState = PalacioNacionalWorldState.get(sw);
						if (sw.getBlockEntity(clickedPos) instanceof LootableContainerBlockEntity container) {
							PalacioNacionalCustomEdits.stockExistingWorldChestIfNeeded(sw, palacioAnchor, palacioState, clickedPos, container);
						}
						if (isChestLike) {
							for (net.minecraft.util.math.Direction dir : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
								BlockPos adjPos = clickedPos.offset(dir);
								if (isWorldChunkReady(sw, adjPos.getX() >> 4, adjPos.getZ() >> 4)
										&& (sw.getBlockState(adjPos).isOf(Blocks.CHEST) || sw.getBlockState(adjPos).isOf(Blocks.TRAPPED_CHEST))
										&& sw.getBlockEntity(adjPos) instanceof LootableContainerBlockEntity adjChest) {
									PalacioNacionalCustomEdits.stockExistingWorldChestIfNeeded(sw, palacioAnchor, palacioState, adjPos, adjChest);
								}
							}
						}
					}
				} else if (isChestLike && CisternaStructure.isPosInCisterna(sw, clickedPos)) {
					CisternaStructure.CisternaAnchor cisternaAnchor = CisternaStructure.getOrResolveUniqueAnchor(sw);
					if (cisternaAnchor != null) {
						CisternaWorldState cisternaState = CisternaWorldState.get(sw);
						if (sw.getBlockEntity(clickedPos) instanceof LootableContainerBlockEntity container) {
							CisternaCustomEdits.stockExistingWorldChestIfNeeded(sw, cisternaAnchor, cisternaState, clickedPos, container);
						}
						for (net.minecraft.util.math.Direction dir : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
							BlockPos adjPos = clickedPos.offset(dir);
							if (isWorldChunkReady(sw, adjPos.getX() >> 4, adjPos.getZ() >> 4)
									&& (sw.getBlockState(adjPos).isOf(Blocks.CHEST) || sw.getBlockState(adjPos).isOf(Blocks.TRAPPED_CHEST))
									&& sw.getBlockEntity(adjPos) instanceof LootableContainerBlockEntity adjChest) {
								CisternaCustomEdits.stockExistingWorldChestIfNeeded(sw, cisternaAnchor, cisternaState, adjPos, adjChest);
							}
						}
					}
				}
			}
			return ActionResult.PASS;
		});
		UseItemCallback.EVENT.register((player, world, hand) -> {
			if (!world.isClient() && (DownedStateManager.isDowned(player)
					|| DownedStateManager.isRevivingAnyTeammate(player)
					|| pruebano1.modid.world.ElectrificationManager.isElectrified(player))) {
				return ActionResult.FAIL;
			}
			if (!world.isClient()
					&& player instanceof ServerPlayerEntity sp
					&& AntiLonTerryDungeonManager.shouldCancelTeleportItem(sp, player.getStackInHand(hand))) {
				return ActionResult.FAIL;
			}
			return ActionResult.PASS;
		});

		ServerWorldEvents.LOAD.register((server, world) -> {
			if (world.getRegistryKey() == World.OVERWORLD) {
				IslaPensteinWorldState.get(world);
			}
			CasaJoseTorresStructure.onOverworldLoaded(world);
			CasaBlancaStructure.onOverworldLoaded(world);
			PalacioNacionalStructure.onOverworldLoaded(world);
			CisternaStructure.onOverworldLoaded(world);
			AntiLonTerryDungeonStructure.onEndWorldLoaded(world);
		});
		ServerChunkEvents.CHUNK_LOAD.register((world, chunk) -> purgeVanillaLootContainersInDungeonChunk(world, chunk));
		ServerLifecycleEvents.SERVER_STARTING.register(server -> clearAllServerCaches(server));
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> StoryDialogueManager.flushPendingDialogueActionsOnStopping(server));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> clearAllServerCaches(server));

		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (entity instanceof LivingEntity living) {
				boolean isFire = source.isIn(DamageTypeTags.IS_FIRE);
				if (isFire
						&& (RefinedScarletArmorItem.hasFullSet(living)
						|| SalarioImperialArmorItem.hasFullSet(living)
						|| AnoritaArmorItem.hasFullSet(living)
						|| AstralitaCromicaArmorItem.hasFullSet(living))) {
					return false;
				}
				if (!isFire
						&& source.isIn(DamageTypeTags.IS_FREEZING)
						&& (JotwilsScarletArmorItem.hasFullSet(living) || AstralitaCromicaArmorItem.hasFullSet(living))) {
					return false;
				}
			}
			if (entity instanceof ServerPlayerEntity voidPlayer
					&& !voidPlayer.isSpectator()
					&& source.isOf(DamageTypes.OUT_OF_WORLD)
					&& VoidSkyRescueManager.rescueToOverworldSky(voidPlayer)) {
				return false;
			}
			if (entity instanceof ServerPlayerEntity downedPlayer && DownedStateManager.isDowned(downedPlayer)) {
				return DownedStateManager.isExecutingBleedOut(downedPlayer)
						|| source.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY);
			}
			Entity attacker = source.getAttacker();
			if (attacker == null && source.getSource() instanceof ProjectileEntity projectile) {
				attacker = projectile.getOwner();
			}
			if (pruebano1.modid.world.WorldDayDifficultyManager.isPhantomHoldingPlayer(attacker, entity)) {
				return false;
			}
			if (CharlieEpsteinSummonHelper.isEpsteinSummon(attacker)
					&& !(entity instanceof LivingEntity livingTarget && CharlieEpsteinSummonHelper.hasEpsteinEffect(livingTarget))) {
				return false;
			}
			if (entity instanceof ServerPlayerEntity player && player.getWorld() instanceof ServerWorld serverWorld) {
				if (pruebano1.modid.world.DrafteaCasinoProtection.isImmuneInSafeZone(player, serverWorld, source)) {
					return false;
				}
				if (ActiveBossTracker.isPlayerProtectedByBossCinematic(serverWorld, player.getBlockPos())) {
					return false;
				}
			}
			return true;
		});

		DustParticleEffect refinedScarletDust = new DustParticleEffect(0xEF233C, 1.1F);
		DustParticleEffect refinedNetheriteDust = new DustParticleEffect(0x3B3136, 1.0F);
		DustParticleEffect salarioGoldDust = new DustParticleEffect(0xFACC15, 1.25F);
		DustParticleEffect salarioJadeDust = new DustParticleEffect(0x10B981, 1.15F);
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamageTaken, damageTaken, blocked) -> {
			if (!(entity.getWorld() instanceof ServerWorld serverWorld)) {
				return;
			}
			pruebano1.modid.world.WorldDayDifficultyManager.onAfterDamage(entity, source, damageTaken, blocked);
			Entity rawAttacker = source.getAttacker();
			if (rawAttacker == null && source.getSource() instanceof ProjectileEntity proj) {
				rawAttacker = proj.getOwner();
			}
			if (rawAttacker instanceof PlayerEntity jeJeAttacker
					&& jeJeAttacker != entity
					&& entity.isAlive()
					&& jeJeAttacker.hasStatusEffect(ModEffects.JE_JE_EFFECT)) {
				entity.addStatusEffect(new StatusEffectInstance(StatusEffects.SPEED, 120, 0, false, true, true));
				entity.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 120, 0, false, true, true));
				entity.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 100, 0, false, true, true));
				entity.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 80, 0, false, true, true));
				serverWorld.spawnParticles(
						ParticleTypes.HAPPY_VILLAGER,
						entity.getX(), entity.getBodyY(0.6D), entity.getZ(),
						8, 0.45D, 0.5D, 0.45D, 0.04D
				);
				serverWorld.spawnParticles(
						ParticleTypes.HEART,
						entity.getX(), entity.getBodyY(0.85D), entity.getZ(),
						3, 0.35D, 0.3D, 0.35D, 0.02D
				);
				if (entity.age % 3 == 0) {
					serverWorld.playSound(
							null, entity.getX(), entity.getY(), entity.getZ(),
							SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(),
							SoundCategory.PLAYERS, 0.8F, 1.15F
					);
				}
			}

			if (blocked) {
				return;
			}
			if (entity instanceof ServerPlayerEntity damagedPlayer && damagedPlayer.isAlive()) {
				pruebano1.modid.item.CorazonDePiedraItem.tryActivate(serverWorld, damagedPlayer, true);
			}
			if (entity instanceof ServerPlayerEntity targetPlayer
					&& pruebano1.modid.world.StoryActInterludeManager.isElectricStormMob(rawAttacker)) {
				pruebano1.modid.world.ElectrificationManager.tryElectrifyFromMobAttack(serverWorld, targetPlayer);
			}
			AstralitaSpikeChargeManager.onAfterEntityDamaged(entity, source, baseDamageTaken, damageTaken, blocked);
			DailyMissionManager.onAfterEntityDamaged(entity, source, damageTaken, blocked);

			if (!source.isOf(DamageTypes.THORNS)
					&& !source.isOf(DamageTypes.INDIRECT_MAGIC)
					&& source.getSource() instanceof LivingEntity meleeAttacker
					&& meleeAttacker != entity) {
				if (AnoritaArmorItem.hasFullSet(meleeAttacker)
						&& !(meleeAttacker.getMainHandStack().getItem() instanceof AnoritaSwordItem)) {
					AnoritaSwordItem.triggerSonicCrystalPulse(serverWorld, meleeAttacker, entity, meleeAttacker.getMainHandStack());
				}
				if (AstralitaCromicaArmorItem.hasFullSet(meleeAttacker)
						&& !(meleeAttacker.getMainHandStack().getItem() instanceof AstralitaCromicaSwordItem)) {
					AstralitaCromicaSwordItem.applyArmorPiercingBonus(serverWorld, meleeAttacker, entity, baseDamageTaken);
				}
			}

			if (entity.isAlive()
					&& entity instanceof ServerPlayerEntity spikeWearer
					&& !source.isOf(DamageTypes.THORNS)
					&& source.getSource() instanceof LivingEntity meleeAttackerOnWearer
					&& meleeAttackerOnWearer != entity) {
				AstralitaSpikeChargeManager.onWearerHitByMelee(serverWorld, spikeWearer, meleeAttackerOnWearer);
			}

			if (entity.isAlive()
					&& SalarioImperialArmorItem.hasFullSet(entity)
					&& entity.getHealth() <= entity.getMaxHealth() * 0.35F) {
				long nowTick = serverWorld.getTime();
				Long prevPulse = LAST_SALARIO_IMPERIAL_PULSE_TICK.get(entity.getUuid());
				if (prevPulse == null || nowTick < prevPulse || nowTick - prevPulse >= 500L) {
					LAST_SALARIO_IMPERIAL_PULSE_TICK.put(entity.getUuid(), nowTick);
					entity.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 240, 1, false, true, true));
					entity.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 100, 0, false, true, true));
					for (HostileEntity hostile : serverWorld.getEntitiesByClass(
							HostileEntity.class,
							entity.getBoundingBox().expand(4.5D),
							LivingEntity::isAlive
					)) {
						double kx = entity.getX() - hostile.getX();
						double kz = entity.getZ() - hostile.getZ();
						hostile.takeKnockback(1.25D, kx, kz);
					}
					serverWorld.playSound(null, entity.getX(), entity.getY() + 1.0D, entity.getZ(),
							SoundEvents.BLOCK_BELL_RESONATE, SoundCategory.PLAYERS, 1.2F, 1.25F);
					serverWorld.spawnParticles(salarioGoldDust, entity.getX(), entity.getBodyY(0.55D), entity.getZ(),
							20, 1.1D, 0.5D, 1.1D, 0.06D);
					serverWorld.spawnParticles(salarioJadeDust, entity.getX(), entity.getBodyY(0.55D), entity.getZ(),
							16, 1.0D, 0.45D, 1.0D, 0.05D);
				}
			}

			if (source.isOf(DamageTypes.THORNS) || !RefinedScarletArmorItem.hasFullSet(entity)) {
				return;
			}
			if (source.getAttacker() instanceof LivingEntity attacker && attacker.isAlive() && attacker != entity) {
				if (source.getSource() == attacker || entity.squaredDistanceTo(attacker) <= 36.0D) {
					attacker.damage(serverWorld, serverWorld.getDamageSources().thorns(entity), 4.0F);
					serverWorld.playSound(
							null,
							entity.getX(),
							entity.getY() + 1.0D,
							entity.getZ(),
							SoundEvents.ENCHANT_THORNS_HIT,
							SoundCategory.PLAYERS,
							0.9F,
							0.95F + serverWorld.getRandom().nextFloat() * 0.2F
					);
					serverWorld.spawnParticles(
							refinedScarletDust,
							entity.getX(), entity.getY() + 1.05D, entity.getZ(),
							10, 0.45D, 0.55D, 0.45D, 0.04D
					);
					serverWorld.spawnParticles(
							refinedNetheriteDust,
							entity.getX(), entity.getY() + 1.05D, entity.getZ(),
							8, 0.45D, 0.55D, 0.45D, 0.04D
					);
				}
			}
		});

		ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
			ActiveBossTracker.onServerLoad(entity);
			pruebano1.modid.world.AllyProgressionManager.onEntityLoaded(entity);
			pruebano1.modid.world.WorldDayDifficultyManager.onEntityLoad(entity, world);
			pruebano1.modid.world.ArmandoElOrdenManager.onEntityLoaded(entity, world);
			pruebano1.modid.world.NocheRedsManager.onEntityLoaded(entity, world);
			pruebano1.modid.world.DesarmandoElDesordenManager.onEntityLoaded(entity, world);
			ValiiUwuManager.onEntityLoaded(entity, world);
			PibbleManager.onEntityLoaded(entity);
			StoryNpcManager.onEntityLoaded(entity, world);
			pruebano1.modid.world.EndWhaleSpawnManager.onEntityLoaded(entity, world);
			pruebano1.modid.world.DungeonMobWorldSpawnManager.onEntityLoaded(entity, world);
			pruebano1.modid.world.CasaJoseTorresHordeManager.onEntityLoaded(entity, world);
			pruebano1.modid.world.CasaBlancaHordeManager.onEntityLoaded(entity, world);
			pruebano1.modid.world.PalacioNacionalHordeManager.onEntityLoaded(entity, world);
			pruebano1.modid.world.CisternaForestHordeManager.onEntityLoaded(entity, world);
			boolean isOverworld = world.getRegistryKey() == World.OVERWORLD;
			if (isOverworld) {
				if (entity instanceof FallingBlockEntity falling
						&& falling.getBlockState().getBlock() instanceof FallingBlock
						&& (IslaPensteinStructure.isPosInIslandOceanPerimeter(world, falling.getBlockPos())
						|| pruebano1.modid.world.DrafteaCasinoManager.isProtectedBlock(world, falling.getBlockPos()))) {
					world.getServer().execute(() -> {
						if (!falling.isRemoved()) {
							falling.discard();
						}
					});
				}
				if (entity instanceof ItemEntity itemEntity && itemEntity.getOwner() == null) {
					ItemStack stack = itemEntity.getStack();
					boolean removeIslaTrash = (stack.isOf(Items.KELP) || stack.isOf(Items.SEAGRASS))
							&& IslaPensteinStructure.isPosInIslandOceanPerimeter(world, itemEntity.getBlockPos());
					boolean removeCasinoStrayDrop = pruebano1.modid.world.DrafteaCasinoManager.isProtectedBlock(world, itemEntity.getBlockPos())
							&& !world.isPlayerInRange(itemEntity.getX(), itemEntity.getY(), itemEntity.getZ(), 28.0D);
					if (removeIslaTrash || removeCasinoStrayDrop) {
						world.getServer().execute(() -> {
							if (!itemEntity.isRemoved()) {
								itemEntity.discard();
							}
						});
					}
				}
				if (entity instanceof Monster && !isAllowedInCasaBlanca(entity)) {
					if (CasaBlancaStructure.isPosInCasaBlanca(world, entity.getBlockPos())) {
						world.getServer().execute(() -> {
							if (!entity.isRemoved() && CasaBlancaStructure.isPosInCasaBlanca(world, entity.getBlockPos())) {
								entity.discard();
							}
						});
					}
				}
				if (entity instanceof MobEntity && !isAllowedInPalacioNacional(entity)) {
					if (PalacioNacionalStructure.isPosInPalacioNacional(world, entity.getBlockPos())) {
						world.getServer().execute(() -> {
							if (!entity.isRemoved() && PalacioNacionalStructure.isPosInPalacioNacional(world, entity.getBlockPos())) {
								entity.discard();
							}
						});
					}
				}
				if (entity instanceof MobEntity && !isAllowedInCisterna(entity)) {
					if (CisternaStructure.isPosInCisterna(world, entity.getBlockPos())) {
						world.getServer().execute(() -> {
							if (!entity.isRemoved() && CisternaStructure.isPosInCisterna(world, entity.getBlockPos())) {
								entity.discard();
							}
						});
					}
				}
			}
			if (world.getRegistryKey() == World.END
					&& entity instanceof MobEntity
					&& !isAllowedInAntiLonTerryDungeon(entity)) {
				if (AntiLonTerryDungeonStructure.isPosInDungeonBounds(world, entity.getBlockPos())) {
					world.getServer().execute(() -> {
						if (!entity.isRemoved() && AntiLonTerryDungeonStructure.isPosInDungeonBounds(world, entity.getBlockPos())) {
							entity.discard();
						}
					});
				}
			}
		});
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
			ActiveBossTracker.onServerUnload(entity);
			pruebano1.modid.world.AllyProgressionManager.onEntityUnloaded(entity);
			PibbleManager.onEntityUnloaded(entity);
			ValiiUwuManager.onEntityUnloaded(entity);
			StoryNpcManager.onEntityUnloaded(entity);
			pruebano1.modid.world.EndWhaleSpawnManager.onEntityUnloaded(entity);
			pruebano1.modid.world.DungeonMobWorldSpawnManager.onEntityUnloaded(entity);
		});

		// Registro de eventos y contenido del servidor
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
			if (entity.getWorld() instanceof ServerWorld bossWorld) {
				pruebano1.modid.world.WorldDayDifficultyManager.onEntityKilled(entity);
				DailyMissionManager.onEntityKilled(bossWorld, entity, damageSource);
				AstralitaSpikeChargeManager.onAfterEntityKilled(bossWorld, entity, damageSource);
				pruebano1.modid.world.DrafteaBountyManager.onEntityKilled(bossWorld, entity, damageSource);
				pruebano1.modid.world.AllyProgressionManager.awardCombatXpNearby(bossWorld, entity, damageSource);
				pruebano1.modid.world.ArmandoElOrdenManager.onEntityKilled(bossWorld, entity, damageSource);
				pruebano1.modid.world.NocheRedsManager.onEntityKilled(bossWorld, entity, damageSource);
				pruebano1.modid.world.DesarmandoElDesordenManager.onEntityKilled(bossWorld, entity, damageSource);
				pruebano1.modid.world.ModAdvancements.onMaziKilled(bossWorld, entity, damageSource);
				if (damageSource.getAttacker() instanceof ServerPlayerEntity
						&& entity instanceof net.minecraft.entity.raid.RaiderEntity raider
						&& !(entity instanceof pruebano1.modid.entity.HiplerEntity)) {
					DungeonProgressionState progState = DungeonProgressionState.get(bossWorld.getServer());
					boolean etapa3Unlocked = progState != null
							&& progState.isDungeonCompleted(DungeonProgressionState.DungeonStage.CASA_JOSE_TORRES);
					if (raider.isPatrolLeader()) {
						raider.dropStack(bossWorld, new ItemStack(ModItem.EXPEDIENTE_CIFRADO_MAZI, 1));
						if (etapa3Unlocked && bossWorld.random.nextFloat() < 0.30F) {
							raider.dropStack(bossWorld, new ItemStack(ModItem.CREDENCIAL_DIPLOMATICA, 1));
						}
					} else if (raider instanceof net.minecraft.entity.mob.VindicatorEntity
							|| raider instanceof net.minecraft.entity.mob.EvokerEntity) {
						if (bossWorld.random.nextFloat() < 0.25F) {
							raider.dropStack(bossWorld, new ItemStack(ModItem.EXPEDIENTE_CIFRADO_MAZI, 1));
						}
						if (etapa3Unlocked && bossWorld.random.nextFloat() < 0.20F) {
							raider.dropStack(bossWorld, new ItemStack(ModItem.CREDENCIAL_DIPLOMATICA, 1));
						}
					}
				}
				pruebano1.modid.world.DungeonMobWorldSpawnManager.onMobDeath(bossWorld, entity, damageSource);
				if (entity instanceof JefriPensteinEntity jefri) {
					if (jefri.isAntiClone()) {
						DungeonProgressionState.recordMiniBossDefeated(bossWorld, "anti_jefri_penstein");
					} else {
						DungeonProgressionState.recordBossDefeated(bossWorld, DungeonProgressionState.DungeonStage.ISLA_PENSTEIN);
					}
				} else if (entity instanceof JoseTorresEntity jose) {
					if (jose.isAntiClone()) {
						DungeonProgressionState.recordMiniBossDefeated(bossWorld, "anti_jose_torres");
					} else {
						DungeonProgressionState.recordBossDefeated(bossWorld, DungeonProgressionState.DungeonStage.CASA_JOSE_TORRES);
					}
				} else if (entity instanceof CharlieKirkEntity charlie) {
					if (charlie.isAntiClone()) {
						DungeonProgressionState.recordMiniBossDefeated(bossWorld, "anti_charlie_kirk");
					} else {
						DungeonProgressionState.recordBossDefeated(bossWorld, DungeonProgressionState.DungeonStage.CASA_BLANCA);
					}
				} else if (entity instanceof DamaDelAbismoEntity dama) {
					if (dama.isAntiClone()) {
						DungeonProgressionState.recordMiniBossDefeated(bossWorld, "anti_dama_del_abismo");
					} else {
						DungeonProgressionState.recordBossDefeated(bossWorld, DungeonProgressionState.DungeonStage.CISTERNA);
					}
				} else if (entity instanceof PiDidiEntity) {
					DungeonProgressionState.recordMiniBossDefeated(bossWorld, "entity_pi_didi");
				} else if (entity instanceof DonaldTrumpEntity trump) {
					if (trump.isAntiClone()) {
						DungeonProgressionState.recordMiniBossDefeated(bossWorld, "anti_donald_trump");
					} else {
						DungeonProgressionState.recordMiniBossDefeated(bossWorld, "entity_donald_trump");
					}
				} else if (entity instanceof NinaFubolitaEntity) {
					DungeonProgressionState.recordMiniBossDefeated(bossWorld, "entity_nina_fubolita");
				} else if (entity instanceof BetitoEntity) {
					DungeonProgressionState.recordMiniBossDefeated(bossWorld, "entity_betito");
				} else if (entity instanceof pruebano1.modid.entity.HiplerEntity) {
					DungeonProgressionState.recordMiniBossDefeated(bossWorld, "entity_hipler");
				} else if (entity instanceof pruebano1.modid.entity.AmloEntity) {
					DungeonProgressionState.recordMiniBossDefeated(bossWorld, "entity_amlo");
				} else if (entity instanceof pruebano1.modid.entity.ClaudiaSheinbaumEntity claudia) {
					if (claudia.isAntiClone()) {
						DungeonProgressionState.recordMiniBossDefeated(bossWorld, "anti_claudia_sheinbaum");
					} else {
						DungeonProgressionState.recordBossDefeated(bossWorld, DungeonProgressionState.DungeonStage.PALACIO_NACIONAL);
					}
				} else if (entity instanceof pruebano1.modid.entity.AntiLonTerryEntity antiBoss) {
					DungeonProgressionState.recordBossDefeated(bossWorld, DungeonProgressionState.DungeonStage.ANTI_LON_TERRY);
					AntiLonTerryDungeonManager.onBossDefeatedInDungeon(bossWorld, antiBoss);
				} else if (entity instanceof ValiiUwuEntity deadValii) {
					ValiiUwuManager.onValiiDeath(bossWorld, deadValii);
				} else {
					StoryNpcManager.onEntityDeath(bossWorld, entity);
				}
			}
			if (entity instanceof ServerPlayerEntity deadPlayer) {
				StoryNpcManager.onPlayerDeath(deadPlayer);
				DeathMuralState.recordPlayerDeath(deadPlayer.getServer(), deadPlayer, damageSource);
				DownedStateManager.onPlayerDeathOrDisconnect(deadPlayer);
				pruebano1.modid.world.ElectrificationManager.onPlayerDeathOrDisconnect(deadPlayer);
				CasinoPrankManager.onPlayerDisconnectOrDeath(deadPlayer);
				pruebano1.modid.world.MarijuanaFoodBoostManager.onPlayerDisconnectOrDeath(deadPlayer);
				AstralitaSpikeChargeManager.onPlayerDisconnectOrDeath(deadPlayer);
				pruebano1.modid.world.CasaJoseTorresHordeManager.onPlayerDeath(deadPlayer);
				pruebano1.modid.world.CasaBlancaHordeManager.onPlayerDeath(deadPlayer);
				pruebano1.modid.world.PalacioNacionalHordeManager.onPlayerDeath(deadPlayer);
				pruebano1.modid.world.CisternaForestHordeManager.onPlayerDeath(deadPlayer);

				ServerWorld world = deadPlayer.getServerWorld();
				LightningEntity lightning = EntityType.LIGHTNING_BOLT.create(world, SpawnReason.TRIGGERED);
				if (lightning != null) {
					lightning.refreshPositionAfterTeleport(deadPlayer.getX(), deadPlayer.getY(), deadPlayer.getZ());
					lightning.setCosmetic(true);
					world.spawnEntity(lightning);
				}

				MinecraftServer server = deadPlayer.getServer();
				if (server != null) {
					DeathRespawnLockManager.onPlayerDeath(server, deadPlayer);
					PlayerDeathKoPayload payload = new PlayerDeathKoPayload(deadPlayer.getName().getString());
					Text chatNotice = Text.literal(deadPlayer.getName().getString() + " FUE TERRY PAPEADO ALABERGA KEIJO ")
							.formatted(Formatting.DARK_RED);

					for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
						ServerPlayNetworking.send(player, payload);
						player.sendMessage(chatNotice, false);
					}
				}
			}
		});

		ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register(
				(player, origin, destination) -> StoryNpcManager.onPlayerChangedDimension(player, origin, destination)
		);

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			pruebano1.modid.world.ModAdvancements.tickServer(server);
			if (server.getTicks() % 20 == 0) {
				for (ServerPlayerEntity top1Player : server.getPlayerManager().getPlayerList()) {
					if (top1Player.getEquippedStack(net.minecraft.entity.EquipmentSlot.HEAD).isOf(ModItem.TITULO_TOP1_REYNOSA)) {
						if (top1Player.getHungerManager().getFoodLevel() < 20) {
							top1Player.getHungerManager().setFoodLevel(20);
						}
						if (top1Player.getHungerManager().getSaturationLevel() < 20.0F) {
							top1Player.getHungerManager().setSaturationLevel(20.0F);
						}
					}
				}
			}
			processPendingChunkLootChecks(server);
			PibbleManager.tick(server);
			ValiiUwuManager.tick(server);
			pruebano1.modid.world.AllyProgressionManager.tickServer(server);
			pruebano1.modid.world.EncyclopediaBuffManager.tickServer(server);
			pruebano1.modid.world.StoryActInterludeManager.tickServer(server);
			StoryNpcManager.tick(server);
			StoryDialogueManager.tickServer(server);
			pruebano1.modid.world.NpcAmbientTipsManager.tickServer(server);
			if (server.getTicks() % 40 == 0) {
				StoryProgressionState story = StoryProgressionState.get(server);
				if (story != null) {
					story.scanOnlinePlayersForSpecialObjects(server);
				}
			}
			if (server.getTicks() % 40 == 0) {
				pruebano1.modid.compat.WaystonesIntegration.syncTeamActivatedWaystones(server);
			}
			DownedStateManager.tick(server);
			pruebano1.modid.world.ElectrificationManager.tickServer(server);
			CasinoPrankManager.tick(server);
			pruebano1.modid.casino.CasinoMusicManager.tickServer(server);
			pruebano1.modid.world.MarijuanaFoodBoostManager.tickServer(server);
			DeathRespawnLockManager.tick(server);
			pruebano1.modid.world.WorldDayDifficultyManager.tickServer(server);
			pruebano1.modid.world.ArmandoElOrdenManager.tickServer(server);
			pruebano1.modid.world.NocheRedsManager.tickServer(server);
			pruebano1.modid.world.DesarmandoElDesordenManager.tickServer(server);
			AntiGlitchWaveManager.tickServer(server);
			AntiLonTerryDungeonManager.tickServer(server);
			pruebano1.modid.world.EndWhaleSpawnManager.tickServer(server);
			pruebano1.modid.world.DungeonMobWorldSpawnManager.tickServer(server);
			VoidSkyRescueManager.tickServer(server);
			AstralitaSpikeChargeManager.tickServer(server);
			if ((server.getTicks() % 5) == 0) {
				for (ServerPlayerEntity sp : server.getPlayerManager().getPlayerList()) {
					if (sp.isAlive()
							&& sp.getHealth() > 0.0F
							&& sp.getHealth() <= pruebano1.modid.item.CorazonDePiedraItem.TRIGGER_HEALTH_THRESHOLD) {
						pruebano1.modid.item.CorazonDePiedraItem.tryActivate(sp.getServerWorld(), sp, false);
					}
				}
			}
			DailyMissionManager.tickServer(server);
			pruebano1.modid.world.CasaJoseTorresHordeManager.tickServer(server);
			pruebano1.modid.world.CasaBlancaHordeManager.tickServer(server);
			pruebano1.modid.world.PalacioNacionalHordeManager.tickServer(server);
			pruebano1.modid.world.CisternaForestHordeManager.tickServer(server);
			pruebano1.modid.entity.TearGasProjectileEntity.tickActiveClouds(server);
			islandTitleCheckTimer++;
			if (islandTitleCheckTimer < 20) {
				return;
			}
			islandTitleCheckTimer = 0;
			heavyMaintenanceCycle++;
			int maintenancePhase = Math.floorMod(heavyMaintenanceCycle, 5);
			int mobSweepPhase = Math.floorMod(heavyMaintenanceCycle, 4);
			boolean maintainCasaBlanca = (maintenancePhase == 0);
			boolean maintainCasaJoseTorres = (maintenancePhase == 1);
			boolean maintainPalacioNacional = (maintenancePhase == 2);
			boolean maintainCisterna = (maintenancePhase == 3);
			boolean maintainIslaPenstein = (maintenancePhase == 4);

			int upgradedCasaBlancaChunksThisCycle = 0;
			int upgradedCasaJoseTorresChunksThisCycle = 0;
			int upgradedPalacioNacionalChunksThisCycle = 0;
			int upgradedCisternaChunksThisCycle = 0;
			int sanitizedIslaPensteinChunksThisCycle = 0;
			ServerWorld overworld = server.getOverworld();
			boolean hasOverworldPlayers = overworld != null && !overworld.getPlayers().isEmpty();
			IslaPensteinWorldState islaState = hasOverworldPlayers
					? IslaPensteinWorldState.get(overworld)
					: null;
			CasaBlancaStructure.WhiteHouseAnchor whiteHouseAnchor = hasOverworldPlayers
					? CasaBlancaStructure.getOrResolveUniqueAnchor(overworld)
					: null;
			CasaBlancaWorldState whiteHouseState = (hasOverworldPlayers && whiteHouseAnchor != null)
					? CasaBlancaWorldState.get(overworld)
					: null;
			CasaJoseTorresStructure.HouseAnchor joseAnchor = hasOverworldPlayers
					? CasaJoseTorresStructure.getOrResolveUniqueAnchor(overworld)
					: null;
			CasaJoseTorresWorldState joseState = (hasOverworldPlayers && joseAnchor != null)
					? CasaJoseTorresWorldState.get(overworld)
					: null;
			PalacioNacionalStructure.PalaceAnchor palacioAnchor = hasOverworldPlayers
					? PalacioNacionalStructure.getOrResolveUniqueAnchor(overworld)
					: null;
			PalacioNacionalWorldState palacioState = (hasOverworldPlayers && palacioAnchor != null)
					? PalacioNacionalWorldState.get(overworld)
					: null;
			CisternaStructure.CisternaAnchor cisternaAnchor = hasOverworldPlayers
					? CisternaStructure.getOrResolveUniqueAnchor(overworld)
					: null;
			CisternaWorldState cisternaState = (hasOverworldPlayers && cisternaAnchor != null)
					? CisternaWorldState.get(overworld)
					: null;

			boolean anyPlayerInCasaJoseTorres = false;
			boolean anyPlayerInCasaBlanca = false;
			boolean anyPlayerInPalacioNacional = false;
			boolean anyPlayerInCisterna = false;
			ServerPlayerEntity josePatrolPlayer = null;
			ServerPlayerEntity blancaPatrolPlayer = null;
			ServerPlayerEntity palacioPatrolPlayer = null;
			List<ServerPlayerEntity> cisternaPlayers = null;

			for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
				boolean hasJotwils = JotwilsScarletArmorItem.hasFullSet(player);
				boolean hasRefined = RefinedScarletArmorItem.hasFullSet(player);
				boolean hasSalario = SalarioImperialArmorItem.hasFullSet(player);
				boolean hasAnorita = AnoritaArmorItem.hasFullSet(player);
				boolean hasAstralita = AstralitaCromicaArmorItem.hasFullSet(player);

				if (hasRefined || hasSalario || hasAnorita || hasAstralita) {
					refreshPassiveEffect(player, StatusEffects.FIRE_RESISTANCE, 60, 0, true, 25);
					if (player.isOnFire()) {
						player.extinguish();
					}
				}
				if (hasJotwils) {
					if (player.getFrozenTicks() > 0) {
						player.setFrozenTicks(0);
					}
					player.getServerWorld().spawnParticles(
							JOTWILS_WARM_EMBER,
							player.getX(), player.getY() + 0.85D, player.getZ(),
							1, 0.35D, 0.45D, 0.35D, 0.01D
					);
				}
				if (hasAnorita) {
					boolean inDebaniBlackout = DamaDelAbismoEntity.isPlayerInPhase2Blackout(player.getServerWorld(), player);
					if (!inDebaniBlackout) {
						refreshPassiveEffect(player, StatusEffects.NIGHT_VISION, 260, 0, false, 225);
					} else {
						StatusEffectInstance nv = player.getStatusEffect(StatusEffects.NIGHT_VISION);
						if (nv != null && (nv.isAmbient() || nv.getDuration() <= 265)) {
							player.removeStatusEffect(StatusEffects.NIGHT_VISION);
						}
					}
					refreshPassiveEffect(player, StatusEffects.WATER_BREATHING, 60, 0, false, 25);
					if (player.isTouchingWater()) {
						refreshPassiveEffect(player, StatusEffects.DOLPHINS_GRACE, 60, 0, true, 25);
					}
					if (!inDebaniBlackout) {
						if (player.hasStatusEffect(StatusEffects.BLINDNESS)) {
							player.removeStatusEffect(StatusEffects.BLINDNESS);
						}
						if (player.hasStatusEffect(StatusEffects.DARKNESS)) {
							player.removeStatusEffect(StatusEffects.DARKNESS);
						}
					}
					if (player.hasStatusEffect(StatusEffects.NAUSEA)) {
						player.removeStatusEffect(StatusEffects.NAUSEA);
					}
					if (player.hasStatusEffect(StatusEffects.POISON)) {
						player.removeStatusEffect(StatusEffects.POISON);
					}
				}
				if (hasAstralita) {
					if (player.getFrozenTicks() > 0) {
						player.setFrozenTicks(0);
					}
				}
				ServerWorld world = player.getServerWorld();
				boolean insideIsland = IslaPensteinStructure.isPosOnIsland(world, player.getBlockPos());
				UUID playerId = player.getUuid();

				if (insideIsland) {
					if (world == overworld) {
						ChunkPos islandStart = IslaPensteinStructure.findIslandStartChunk(overworld.getSeed(), player.getChunkPos().x, player.getChunkPos().z);
						if (islandStart != null) {
							ensureDungeonWaystoneIfLoaded(
									overworld,
									new BlockPos(islandStart.getCenterX() + 44, IslaPensteinPiece.PLATEAU_Y + 1, islandStart.getCenterZ() - 59),
									Direction.EAST,
									"Isla Penstein - Entrada"
							);
						}
					}
					if (PLAYERS_IN_ISLA_PENSTEIN.add(playerId)) {
						player.networkHandler.sendPacket(new TitleFadeS2CPacket(15, 70, 20));
						player.networkHandler.sendPacket(
								new TitleS2CPacket(Text.literal("Isla Penstein").formatted(Formatting.GOLD))
						);
						player.networkHandler.sendPacket(
								new SubtitleS2CPacket(Text.literal("La Isla de Albert Penstein").formatted(Formatting.AQUA))
						);
						DungeonProgressionState.checkAndWarnOnDungeonEntry(player, DungeonProgressionState.DungeonStage.ISLA_PENSTEIN);
					}
				} else {
					PLAYERS_IN_ISLA_PENSTEIN.remove(playerId);
				}

				boolean insideCasaJoseTorres = CasaJoseTorresStructure.isPosInCasaJoseTorres(world, player.getBlockPos());
				if (insideCasaJoseTorres) {
					anyPlayerInCasaJoseTorres = true;
					if (PLAYERS_IN_CASA_JOSE_TORRES.add(playerId)) {
						player.networkHandler.sendPacket(new TitleFadeS2CPacket(15, 70, 20));
						player.networkHandler.sendPacket(
								new TitleS2CPacket(Text.literal("Casa de José Torres").formatted(Formatting.GOLD))
						);
						player.networkHandler.sendPacket(
								new SubtitleS2CPacket(Text.literal("La nueva casa de José Torres").formatted(Formatting.AQUA))
						);
						DungeonProgressionState.checkAndWarnOnDungeonEntry(player, DungeonProgressionState.DungeonStage.CASA_JOSE_TORRES);
					}
					if (josePatrolPlayer == null && world == overworld && joseAnchor != null && !player.isSpectator()) {
						josePatrolPlayer = player;
					}
				} else {
					PLAYERS_IN_CASA_JOSE_TORRES.remove(playerId);
				}

				boolean insideCasaBlanca = CasaBlancaStructure.isPosInCasaBlanca(world, player.getBlockPos());
				if (insideCasaBlanca) {
					anyPlayerInCasaBlanca = true;
					if (PLAYERS_IN_CASA_BLANCA.add(playerId)) {
						player.networkHandler.sendPacket(new TitleFadeS2CPacket(15, 70, 20));
						player.networkHandler.sendPacket(
								new TitleS2CPacket(Text.literal("La Casa Blanca").formatted(Formatting.BLUE))
						);
						player.networkHandler.sendPacket(
								new SubtitleS2CPacket(Text.literal("Sede Presidencial de Charlie Kirk").formatted(Formatting.WHITE))
						);
						DungeonProgressionState.checkAndWarnOnDungeonEntry(player, DungeonProgressionState.DungeonStage.CASA_BLANCA);
					}
					if (blancaPatrolPlayer == null && world == overworld && whiteHouseAnchor != null && !player.isSpectator()) {
						blancaPatrolPlayer = player;
					}
					if (world == overworld
							&& whiteHouseState != null
							&& !whiteHouseState.arePrisonsSpawned()
							&& DungeonProgressionState.get(server).isDungeonCompleted(DungeonProgressionState.DungeonStage.CASA_BLANCA)) {
						WhiteHousePrisonManager.ensurePrisonsSpawned(overworld);
					}
				} else {
					PLAYERS_IN_CASA_BLANCA.remove(playerId);
				}

				boolean insidePalacioNacional = PalacioNacionalStructure.isPosInPalacioNacional(world, player.getBlockPos());
				if (insidePalacioNacional) {
					anyPlayerInPalacioNacional = true;
					if (PLAYERS_IN_PALACIO_NACIONAL.add(playerId)) {
						player.networkHandler.sendPacket(new TitleFadeS2CPacket(15, 70, 20));
						player.networkHandler.sendPacket(
								new TitleS2CPacket(Text.literal("El Palacio Nacional").formatted(Formatting.DARK_GREEN))
						);
						player.networkHandler.sendPacket(
								new SubtitleS2CPacket(Text.literal("Plaza de la Constitución, México").formatted(Formatting.RED))
						);
						DungeonProgressionState.checkAndWarnOnDungeonEntry(player, DungeonProgressionState.DungeonStage.PALACIO_NACIONAL);
					}
					if (palacioPatrolPlayer == null && world == overworld && palacioAnchor != null && !player.isSpectator()) {
						palacioPatrolPlayer = player;
					}
				} else {
					PLAYERS_IN_PALACIO_NACIONAL.remove(playerId);
				}

				boolean insideCisterna = CisternaStructure.isPosInCisterna(world, player.getBlockPos());
				if (insideCisterna) {
					anyPlayerInCisterna = true;
					if (cisternaAnchor != null && !player.isSpectator() && player.getY() < world.getBottomY() - 8.0D) {
						if (cisternaState != null) {
							upgradeNearbyCisternaChunks(world, cisternaAnchor, cisternaState, player.getChunkPos().x, player.getChunkPos().z, 24);
						}
						BlockPos rescuePos = cisternaAnchor.frontEntranceTpPos();
						player.teleport(world, rescuePos.getX() + 0.5D, rescuePos.getY(), rescuePos.getZ() + 0.5D, Set.of(), 180.0F, 0.0F, true);
						player.setVelocity(0.0D, 0.0D, 0.0D);
						player.velocityModified = true;
						player.onLanding();
					}
					if (player.isAlive() && !player.isSpectator()) {
						if (cisternaPlayers == null) {
							cisternaPlayers = new ArrayList<>();
						}
						cisternaPlayers.add(player);
					}
					if (PLAYERS_IN_CISTERNA.add(playerId)) {
						player.networkHandler.sendPacket(new TitleFadeS2CPacket(15, 70, 20));
						player.networkHandler.sendPacket(
								new TitleS2CPacket(Text.literal("La Cisterna").formatted(Formatting.AQUA))
						);
						player.networkHandler.sendPacket(
								new SubtitleS2CPacket(Text.literal("Bosque con niebla").formatted(Formatting.GRAY))
						);
						DungeonProgressionState.checkAndWarnOnDungeonEntry(player, DungeonProgressionState.DungeonStage.CISTERNA);
					}
				} else {
					PLAYERS_IN_CISTERNA.remove(playerId);
				}

				if (maintainCasaBlanca
						&& world == overworld
						&& whiteHouseAnchor != null
						&& whiteHouseState != null
						&& upgradedCasaBlancaChunksThisCycle < 2) {
					double ddx = player.getX() - (whiteHouseAnchor.centerX() + 0.5D);
					double ddz = player.getZ() - (whiteHouseAnchor.centerZ() + 0.5D);
					if (ddx * ddx + ddz * ddz <= 260.0D * 260.0D) {
						int budget = 2 - upgradedCasaBlancaChunksThisCycle;
						upgradedCasaBlancaChunksThisCycle += upgradeNearbyCasaBlancaChunks(
								world,
								whiteHouseAnchor,
								whiteHouseState,
								player.getChunkPos().x,
								player.getChunkPos().z,
								budget
						);
					}
				}

				if (maintainCasaJoseTorres
						&& world == overworld
						&& joseAnchor != null
						&& joseState != null
						&& upgradedCasaJoseTorresChunksThisCycle < 3) {
					double ddx = player.getX() - (joseAnchor.centerX() + 0.5D);
					double ddz = player.getZ() - (joseAnchor.centerZ() + 0.5D);
					if (ddx * ddx + ddz * ddz <= 300.0D * 300.0D) {
						int budget = 3 - upgradedCasaJoseTorresChunksThisCycle;
						upgradedCasaJoseTorresChunksThisCycle += upgradeNearbyCasaJoseTorresChunks(
								world,
								joseAnchor,
								joseState,
								player.getChunkPos().x,
								player.getChunkPos().z,
								budget
						);
					}
				}

				if (maintainPalacioNacional
						&& world == overworld
						&& palacioAnchor != null
						&& palacioState != null
						&& upgradedPalacioNacionalChunksThisCycle < 2) {
					double ddx = player.getX() - (palacioAnchor.centerX() + 0.5D);
					double ddz = player.getZ() - (palacioAnchor.centerZ() + 0.5D);
					if (ddx * ddx + ddz * ddz <= 290.0D * 290.0D) {
						int budget = 2 - upgradedPalacioNacionalChunksThisCycle;
						upgradedPalacioNacionalChunksThisCycle += upgradeNearbyPalacioNacionalChunks(
								world,
								palacioAnchor,
								palacioState,
								player.getChunkPos().x,
								player.getChunkPos().z,
								budget
						);
					}
				}

				if (maintainCisterna
						&& world == overworld
						&& cisternaAnchor != null
						&& cisternaState != null
						&& upgradedCisternaChunksThisCycle < 2) {
					double ddx = player.getX() - (cisternaAnchor.centerX() + 0.5D);
					double ddz = player.getZ() - (cisternaAnchor.centerZ() + 0.5D);
					if (ddx * ddx + ddz * ddz <= 280.0D * 280.0D) {
						int budget = 2 - upgradedCisternaChunksThisCycle;
						upgradedCisternaChunksThisCycle += upgradeNearbyCisternaChunks(
								world,
								cisternaAnchor,
								cisternaState,
								player.getChunkPos().x,
								player.getChunkPos().z,
								budget
						);
					}
				}

				if (maintainIslaPenstein
						&& world == overworld
						&& islaState != null
						&& sanitizedIslaPensteinChunksThisCycle < 3) {
					ChunkPos nearIsland = IslaPensteinStructure.findIslandStartChunkWithin(
							overworld.getSeed(),
							player.getChunkPos().x,
							player.getChunkPos().z,
							IslaPensteinStructure.CHUNK_RADIUS + 4
					);
					if (nearIsland != null) {
						long islandKey = overworld.getSeed() ^ nearIsland.toLong();
						boolean validCenter;
						if (VALIDATED_ISLAND_CENTERS.contains(islandKey)) {
							validCenter = true;
						} else if (INVALID_ISLAND_CENTERS.contains(islandKey)) {
							validCenter = false;
						} else {
							validCenter = IslaPensteinStructure.isValidIslandCenter(
									overworld.getSeed(),
									overworld.getChunkManager().getChunkGenerator(),
									overworld.getChunkManager().getChunkGenerator().getBiomeSource(),
									overworld.getChunkManager().getNoiseConfig(),
									overworld,
									nearIsland
							);
							if (validCenter) {
								VALIDATED_ISLAND_CENTERS.add(islandKey);
							} else {
								INVALID_ISLAND_CENTERS.add(islandKey);
							}
						}
						if (validCenter) {
							int budget = 3 - sanitizedIslaPensteinChunksThisCycle;
							sanitizedIslaPensteinChunksThisCycle += sanitizeNearbyIslaPensteinChunks(
									overworld,
									nearIsland,
									islaState,
									player.getChunkPos().x,
									player.getChunkPos().z,
									budget,
									null
							);
						}
					}
				}
			}

			if (overworld != null) {
				int patrolPhase = Math.floorMod(heavyMaintenanceCycle, 3);
				if (patrolPhase == 0 && josePatrolPlayer != null && joseAnchor != null) {
					maintainCasaJoseTorresPatrols(overworld, josePatrolPlayer, joseAnchor);
				} else if (patrolPhase == 1 && blancaPatrolPlayer != null && whiteHouseAnchor != null) {
					maintainCasaBlancaSecurityPatrols(overworld, blancaPatrolPlayer, whiteHouseAnchor);
				} else if (patrolPhase == 2 && palacioPatrolPlayer != null && palacioAnchor != null) {
					maintainPalacioNacionalPatrols(overworld, palacioPatrolPlayer, palacioAnchor);
				}
			}

			if (overworld != null && cisternaAnchor != null && cisternaState != null) {
				if (cisternaPlayers != null && !cisternaPlayers.isEmpty()) {
					CisternaHordeManager.tick(server, cisternaAnchor, cisternaState, cisternaPlayers);
				} else {
					CisternaHordeManager.onNoPlayersInside();
				}
			}

			if (maintainIslaPenstein) {
				ensureAllLoadedDungeonWaystones(overworld, joseAnchor, whiteHouseAnchor, palacioAnchor, cisternaAnchor);
			}
			if (heavyMaintenanceCycle % 60 == 0) {
				long nowMs = System.currentTimeMillis();
				IslaPensteinCustomEdits.evictIdleVoxelCache(nowMs, 180_000L);
				pruebano1.modid.world.LobbyTowerCustomEdits.evictIdleVoxelCache(nowMs, 180_000L);
				pruebano1.modid.world.DrafteaCasinoCustomEdits.evictIdleVoxelCache(nowMs, 180_000L);
				CasaJoseTorresCustomEdits.evictIdleVoxelCache(nowMs, 180_000L);
				CasaBlancaCustomEdits.evictIdleVoxelCache(nowMs, 180_000L);
				PalacioNacionalCustomEdits.evictIdleVoxelCache(nowMs, 180_000L);
				CisternaCustomEdits.evictIdleVoxelCache(nowMs, 180_000L);
				pruebano1.modid.world.AntiLonTerryDungeonCustomEdits.evictIdleVoxelCache(nowMs, 180_000L);
				pruebano1.modid.world.ModernEstablishmentCustomEdits.evictIdleVoxelCache(nowMs, 180_000L);
			}

			if (mobSweepPhase == 0 && anyPlayerInCasaJoseTorres && overworld != null && joseAnchor != null) {
				Box sweepBox = new Box(new BlockPos(joseAnchor.centerX(), joseAnchor.baseY(), joseAnchor.centerZ()))
						.expand(CasaJoseTorresPiece.ESTATE_RADIUS + 8.0D, 96.0D, CasaJoseTorresPiece.ESTATE_RADIUS + 8.0D);
				for (MobEntity hostile : overworld.getEntitiesByClass(
						MobEntity.class,
						sweepBox,
						mob -> mob instanceof Monster && !isAllowedInCasaJoseTorres(mob) && mob.isAlive()
				)) {
					if (CasaJoseTorresStructure.isPosInCasaJoseTorres(overworld, hostile.getBlockPos())) {
						hostile.discard();
					}
				}
			}
			if (mobSweepPhase == 1 && anyPlayerInCasaBlanca && overworld != null && whiteHouseAnchor != null) {
				Box sweepBox = new Box(new BlockPos(whiteHouseAnchor.centerX(), whiteHouseAnchor.baseY(), whiteHouseAnchor.centerZ()))
						.expand(CasaBlancaPiece.ESTATE_RADIUS + 8.0D, 96.0D, CasaBlancaPiece.ESTATE_RADIUS + 8.0D);
				for (MobEntity hostile : overworld.getEntitiesByClass(
						MobEntity.class,
						sweepBox,
						mob -> mob instanceof Monster && !isAllowedInCasaBlanca(mob) && mob.isAlive()
				)) {
					if (CasaBlancaStructure.isPosInCasaBlanca(overworld, hostile.getBlockPos())) {
						hostile.discard();
					}
				}
			}
			if (mobSweepPhase == 2 && anyPlayerInPalacioNacional && overworld != null && palacioAnchor != null) {
				Box sweepBox = new Box(new BlockPos(palacioAnchor.centerX(), palacioAnchor.baseY(), palacioAnchor.centerZ()))
						.expand(PalacioNacionalPiece.ESTATE_RADIUS + 8.0D, 96.0D, PalacioNacionalPiece.ESTATE_RADIUS + 8.0D);
				for (MobEntity vanillaMob : overworld.getEntitiesByClass(
						MobEntity.class,
						sweepBox,
						mob -> !isAllowedInPalacioNacional(mob) && mob.isAlive()
				)) {
					if (PalacioNacionalStructure.isPosInPalacioNacional(overworld, vanillaMob.getBlockPos())) {
						vanillaMob.discard();
					}
				}
			}
			if (mobSweepPhase == 3 && anyPlayerInCisterna && overworld != null && cisternaAnchor != null) {
				Box sweepBox = new Box(new BlockPos(cisternaAnchor.centerX(), cisternaAnchor.baseY(), cisternaAnchor.centerZ()))
						.expand(CisternaPiece.ESTATE_RADIUS + 8.0D, 140.0D, CisternaPiece.ESTATE_RADIUS + 8.0D);
				for (MobEntity vanillaMob : overworld.getEntitiesByClass(
						MobEntity.class,
						sweepBox,
						mob -> !isAllowedInCisterna(mob) && mob.isAlive()
				)) {
					if (CisternaStructure.isPosInCisterna(overworld, vanillaMob.getBlockPos())) {
						vanillaMob.discard();
					}
				}
			}
		});

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			DailyMissionManager.registerCommands(dispatcher);
			StoryAdminTestManager.registerCommands(dispatcher);
			pruebano1.modid.world.ArmandoElOrdenManager.registerCommands(dispatcher);
			pruebano1.modid.world.NocheRedsManager.registerCommands(dispatcher);
			pruebano1.modid.world.DesarmandoElDesordenManager.registerCommands(dispatcher);
			pruebano1.modid.world.BlockConnectionUpdater.registerCommands(dispatcher);
			dispatcher.register(
					CommandManager.literal("casablanca")
							.requires(source -> source.hasPermissionLevel(2))
							.then(CommandManager.literal("guardar")
									.executes(ctx -> {
										ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
										int chunks = CasaBlancaCustomEdits.saveHouseFromPlayer(player, 8);
										if (chunks > 0) {
											player.sendMessage(
													Text.literal("Guardados " + chunks + " chunks de tus construcciones en La Casa Blanca")
															.formatted(Formatting.GREEN),
													false
											);
										}
										return chunks;
									})
									.then(CommandManager.argument("radio_chunks", IntegerArgumentType.integer(1, 16))
											.executes(ctx -> {
												ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
												int r = IntegerArgumentType.getInteger(ctx, "radio_chunks");
												int chunks = CasaBlancaCustomEdits.saveHouseFromPlayer(player, r);
												if (chunks > 0) {
													player.sendMessage(
															Text.literal("Guardados " + chunks + " chunks (radio " + r + ") de La Casa Blanca")
																	.formatted(Formatting.GREEN),
															false
													);
												}
												return chunks;
											})
									)
							)
							.then(CommandManager.literal("limpiar")
									.executes(ctx -> {
										CasaBlancaCustomEdits.clearAllSavedEdits();
										ctx.getSource().sendFeedback(
												() -> Text.literal("Se borraron los cambios personalizados; La Casa Blanca volverá a su diseño base.")
														.formatted(Formatting.YELLOW),
												true
										);
										return 1;
									})
							)
							.then(CommandManager.literal("tp")
									.executes(ctx -> {
										ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
										ServerWorld overworld = ctx.getSource().getServer().getOverworld();
										if (overworld == null) {
											return 0;
										}
										CasaBlancaStructure.WhiteHouseAnchor anchor = CasaBlancaStructure.getOrResolveUniqueAnchor(overworld);
										if (anchor == null) {
											return 0;
										}
										BlockPos tp = anchor.frontEntranceTpPos();
										player.teleport(overworld, tp.getX() + 0.5D, tp.getY(), tp.getZ() + 0.5D, Set.of(), 180.0F, 0.0F, true);
										CasaBlancaWorldState state = CasaBlancaWorldState.get(overworld);
										upgradeNearbyCasaBlancaChunks(overworld, anchor, state, anchor.startChunkX(), anchor.startChunkZ(), 36);
										upgradeNearbyCasaBlancaChunks(overworld, anchor, state, tp.getX() >> 4, tp.getZ() >> 4, 24);
										ensureCasaBlancaWaystone(overworld, anchor);
										player.sendMessage(
												Text.literal("Teletransportado a La Casa Blanca en (" + anchor.centerX() + ", " + anchor.baseY() + ", " + anchor.centerZ() + ").")
														.formatted(Formatting.BLUE),
												false
										);
										return 1;
									})
							)
							.then(CommandManager.literal("reparar")
									.executes(ctx -> {
										ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
										ServerWorld overworld = ctx.getSource().getServer().getOverworld();
										if (overworld == null) {
											return 0;
										}
										CasaBlancaStructure.WhiteHouseAnchor anchor = CasaBlancaStructure.getOrResolveUniqueAnchor(overworld);
										if (anchor == null) {
											return 0;
										}
										CasaBlancaWorldState state = CasaBlancaWorldState.get(overworld);
										state.resetUpgradedChunks();
										int repaired = upgradeNearbyCasaBlancaChunks(
												overworld,
												anchor,
												state,
												player.getChunkPos().x,
												player.getChunkPos().z,
												1024
										);
										ensureCasaBlancaWaystone(overworld, anchor);
										player.sendMessage(
												Text.literal("Reparados " + repaired + " chunks cargados de La Casa Blanca (iluminación, arquitectura, lianas y vegetación).")
														.formatted(Formatting.GREEN),
												false
										);
										return repaired;
									})
							)
							.then(CommandManager.literal("reiniciarhordas")
									.executes(ctx -> {
										ServerWorld overworld = ctx.getSource().getServer().getOverworld();
										if (overworld == null) {
											return 0;
										}
										pruebano1.modid.world.CasaBlancaHordeManager.resetHordes(overworld);
										ctx.getSource().sendFeedback(
												() -> Text.literal("Se han reiniciado las 4 hordas exteriores de La Casa Blanca.")
														.formatted(Formatting.GREEN),
												true
										);
										return 1;
									})
							)
			);
			dispatcher.register(
					CommandManager.literal("casajosetorres")
							.requires(source -> source.hasPermissionLevel(2))
							.then(CommandManager.literal("guardar")
									.executes(ctx -> {
										ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
										int chunks = CasaJoseTorresCustomEdits.saveHouseFromPlayer(player, 8);
										if (chunks > 0) {
											player.sendMessage(
													Text.literal("Guardados " + chunks + " chunks de tus construcciones en La Casa de José Torres")
															.formatted(Formatting.GREEN),
													false
											);
										}
										return chunks;
									})
									.then(CommandManager.argument("radio_chunks", IntegerArgumentType.integer(1, 16))
											.executes(ctx -> {
												ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
												int r = IntegerArgumentType.getInteger(ctx, "radio_chunks");
												int chunks = CasaJoseTorresCustomEdits.saveHouseFromPlayer(player, r);
												if (chunks > 0) {
													player.sendMessage(
															Text.literal("Guardados " + chunks + " chunks (radio " + r + ") de La Casa de José Torres")
																	.formatted(Formatting.GREEN),
															false
													);
												}
												return chunks;
											})
									)
							)
							.then(CommandManager.literal("limpiar")
									.executes(ctx -> {
										CasaJoseTorresCustomEdits.clearAllSavedEdits();
										ctx.getSource().sendFeedback(
												() -> Text.literal("Se borraron los cambios personalizados; La Casa de José Torres volverá a su diseño base.")
														.formatted(Formatting.YELLOW),
												true
										);
										return 1;
									})
							)
							.then(CommandManager.literal("tp")
									.executes(ctx -> {
										ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
										ServerWorld overworld = ctx.getSource().getServer().getOverworld();
										if (overworld == null) {
											return 0;
										}
										CasaJoseTorresStructure.HouseAnchor anchor = CasaJoseTorresStructure.getOrResolveUniqueAnchor(overworld);
										if (anchor == null) {
											return 0;
										}
										BlockPos tp = anchor.frontEntranceTpPos();
										player.teleport(overworld, tp.getX() + 0.5D, tp.getY(), tp.getZ() + 0.5D, Set.of(), 180.0F, 0.0F, true);
										player.setVelocity(0.0D, 0.0D, 0.0D);
										player.velocityModified = true;
										player.onLanding();
										CasaJoseTorresWorldState state = CasaJoseTorresWorldState.get(overworld);
										upgradeNearbyCasaJoseTorresChunks(overworld, anchor, state, anchor.startChunkX(), anchor.startChunkZ(), 36);
										upgradeNearbyCasaJoseTorresChunks(overworld, anchor, state, tp.getX() >> 4, tp.getZ() >> 4, 24);
										ensureCasaJoseWaystone(overworld, anchor);
										player.sendMessage(
												Text.literal("Teletransportado a La Casa de José Torres en (" + anchor.centerX() + ", " + anchor.baseY() + ", " + anchor.centerZ() + ").")
														.formatted(Formatting.GOLD),
												false
										);
										return 1;
									})
							)
							.then(CommandManager.literal("reparar")
									.executes(ctx -> {
										ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
										ServerWorld overworld = ctx.getSource().getServer().getOverworld();
										if (overworld == null) {
											return 0;
										}
										CasaJoseTorresStructure.HouseAnchor anchor = CasaJoseTorresStructure.getOrResolveUniqueAnchor(overworld);
										if (anchor == null) {
											return 0;
										}
										CasaJoseTorresWorldState state = CasaJoseTorresWorldState.get(overworld);
										state.resetUpgradedChunks();
										int repaired = upgradeNearbyCasaJoseTorresChunks(
												overworld,
												anchor,
												state,
												player.getChunkPos().x,
												player.getChunkPos().z,
												1024
										);
										ensureCasaJoseWaystone(overworld, anchor);
										player.sendMessage(
												Text.literal("Reparados " + repaired + " chunks cargados de La Casa de José Torres (terreno, transición y ríos).")
														.formatted(Formatting.GREEN),
												false
										);
										return repaired;
									})
							)
							.then(CommandManager.literal("reiniciarhordas")
									.executes(ctx -> {
										ServerWorld overworld = ctx.getSource().getServer().getOverworld();
										if (overworld == null) {
											return 0;
										}
										pruebano1.modid.world.CasaJoseTorresHordeManager.resetHordes(overworld);
										ctx.getSource().sendFeedback(
												() -> Text.literal("Se han reiniciado las 4 hordas de La Casa de José Torres.")
														.formatted(Formatting.GREEN),
												true
										);
										return 1;
									})
							)
			);
			dispatcher.register(
					CommandManager.literal("islapenstein")
							.requires(source -> source.hasPermissionLevel(2))
							.then(CommandManager.literal("guardar")
									.executes(ctx -> {
										ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
										int chunks = IslaPensteinCustomEdits.saveIslandFromPlayer(player, 8);
										if (chunks > 0) {
											player.sendMessage(
													Text.literal("Guardados " + chunks + " chunks de tus construcciones en la Isla Penstein. Ahora aparecerán así en cada nuevo spawneo de la dungeon.")
															.formatted(Formatting.GREEN),
													false
											);
										}
										return chunks;
									})
									.then(CommandManager.argument("radio_chunks", IntegerArgumentType.integer(1, 16))
											.executes(ctx -> {
												ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
												int r = IntegerArgumentType.getInteger(ctx, "radio_chunks");
												int chunks = IslaPensteinCustomEdits.saveIslandFromPlayer(player, r);
												if (chunks > 0) {
													player.sendMessage(
															Text.literal("Guardados " + chunks + " chunks (radio " + r + ") de la Isla Penstein")
																	.formatted(Formatting.GREEN),
															false
													);
												}
												return chunks;
											})
									)
							)
							.then(CommandManager.literal("limpiar")
									.executes(ctx -> {
										IslaPensteinCustomEdits.clearAllSavedEdits();
										ctx.getSource().sendFeedback(
												() -> Text.literal("Se borraron los cambios personalizados; la Isla Penstein volverá a su diseño base.")
														.formatted(Formatting.YELLOW),
												true
										);
										return 1;
									})
							)
							.then(CommandManager.literal("reparar")
									.executes(ctx -> {
										ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
										ServerWorld overworld = ctx.getSource().getServer().getOverworld();
										if (overworld == null || player.getServerWorld() != overworld) {
											player.sendMessage(
													Text.literal("Debes estar en el Overworld dentro de una Isla Penstein para repararla.")
															.formatted(Formatting.RED),
													false
											);
											return 0;
										}
										ChunkPos startChunk = IslaPensteinStructure.findIslandStartChunkWithin(
												overworld.getSeed(),
												player.getChunkPos().x,
												player.getChunkPos().z,
												IslaPensteinStructure.CHUNK_RADIUS + 4
										);
										if (startChunk == null || !IslaPensteinStructure.isValidIslandCenter(
												overworld.getSeed(),
												overworld.getChunkManager().getChunkGenerator(),
												overworld.getChunkManager().getChunkGenerator().getBiomeSource(),
												overworld.getChunkManager().getNoiseConfig(),
												overworld,
												startChunk
										)) {
											player.sendMessage(
													Text.literal("Debes estar dentro o cerca de una Isla Penstein para repararla.")
															.formatted(Formatting.RED),
													false
											);
											return 0;
										}
										IslaPensteinWorldState state = IslaPensteinWorldState.get(overworld);
										state.resetSanitizedChunks();
										int[] purgedEntities = new int[1];
										int repaired = sanitizeNearbyIslaPensteinChunks(
												overworld,
												startChunk,
												state,
												player.getChunkPos().x,
												player.getChunkPos().z,
												1024,
												purgedEntities
										);
										player.sendMessage(
												Text.literal("Reparados " + repaired + " chunks cargados de Isla Penstein y eliminadas " + purgedEntities[0] + " entidades de lag (arena cayendo / algas flotantes).")
														.formatted(Formatting.GREEN),
												false
										);
										return repaired;
									})
							)
							.then(CommandManager.literal("tp")
									.executes(ctx -> {
										ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
										return StoryAdminTestManager.teleportToNamedPlace(player, "isla_penstein") ? 1 : 0;
									})
							)
			);
			dispatcher.register(
					CommandManager.literal("palacionacional")
							.requires(source -> source.hasPermissionLevel(2))
							.then(CommandManager.literal("guardar")
									.executes(ctx -> {
										ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
										int chunks = PalacioNacionalCustomEdits.savePalacioFromPlayer(player, 8);
										if (chunks > 0) {
											player.sendMessage(
													Text.literal("Guardados " + chunks + " chunks de tus construcciones en El Palacio Nacional")
															.formatted(Formatting.GREEN),
													false
											);
										}
										return chunks;
									})
									.then(CommandManager.argument("radio_chunks", IntegerArgumentType.integer(1, 16))
											.executes(ctx -> {
												ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
												int r = IntegerArgumentType.getInteger(ctx, "radio_chunks");
												int chunks = PalacioNacionalCustomEdits.savePalacioFromPlayer(player, r);
												if (chunks > 0) {
													player.sendMessage(
															Text.literal("Guardados " + chunks + " chunks (radio " + r + ") de El Palacio Nacional")
																	.formatted(Formatting.GREEN),
															false
													);
												}
												return chunks;
											})
									)
							)
							.then(CommandManager.literal("limpiar")
									.executes(ctx -> {
										PalacioNacionalCustomEdits.clearAllSavedEdits();
										ctx.getSource().sendFeedback(
												() -> Text.literal("Se borraron los cambios personalizados; El Palacio Nacional volverá a su diseño base.")
														.formatted(Formatting.YELLOW),
												true
										);
										return 1;
									})
							)
							.then(CommandManager.literal("tp")
									.executes(ctx -> {
										ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
										ServerWorld overworld = ctx.getSource().getServer().getOverworld();
										if (overworld == null) {
											return 0;
										}
										PalacioNacionalStructure.PalaceAnchor anchor = PalacioNacionalStructure.getOrResolveUniqueAnchor(overworld);
										if (anchor == null) {
											return 0;
										}
										BlockPos tp = anchor.frontEntranceTpPos();
										player.teleport(overworld, tp.getX() + 0.5D, tp.getY(), tp.getZ() + 0.5D, Set.of(), 180.0F, 0.0F, true);
										PalacioNacionalWorldState state = PalacioNacionalWorldState.get(overworld);
										upgradeNearbyPalacioNacionalChunks(overworld, anchor, state, anchor.startChunkX(), anchor.startChunkZ(), 36);
										upgradeNearbyPalacioNacionalChunks(overworld, anchor, state, tp.getX() >> 4, tp.getZ() >> 4, 24);
										ensurePalacioWaystone(overworld, anchor);
										player.sendMessage(
												Text.literal("Teletransportado a El Palacio Nacional en (" + anchor.centerX() + ", " + anchor.baseY() + ", " + anchor.centerZ() + ").")
														.formatted(Formatting.GREEN),
												false
										);
										return 1;
									})
							)
							.then(CommandManager.literal("reparar")
									.executes(ctx -> {
										ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
										ServerWorld overworld = ctx.getSource().getServer().getOverworld();
										if (overworld == null) {
											return 0;
										}
										PalacioNacionalStructure.PalaceAnchor anchor = PalacioNacionalStructure.getOrResolveUniqueAnchor(overworld);
										if (anchor == null) {
											return 0;
										}
										PalacioNacionalWorldState state = PalacioNacionalWorldState.get(overworld);
										state.resetUpgradedChunks();
										int repaired = upgradeNearbyPalacioNacionalChunks(
												overworld,
												anchor,
												state,
												player.getChunkPos().x,
												player.getChunkPos().z,
												1024
										);
										ensurePalacioWaystone(overworld, anchor);
										player.sendMessage(
												Text.literal("Reparados " + repaired + " chunks cargados de El Palacio Nacional (Zócalo, fachada, salones y terreno).")
														.formatted(Formatting.GREEN),
												false
										);
										return repaired;
									})
							)
							.then(CommandManager.literal("reiniciarhordas")
									.executes(ctx -> {
										ServerWorld overworld = ctx.getSource().getServer().getOverworld();
										if (overworld == null) {
											return 0;
										}
										pruebano1.modid.world.PalacioNacionalHordeManager.resetHordes(overworld);
										ctx.getSource().sendFeedback(
												() -> Text.literal("Oleadas finales de El Palacio Nacional reiniciadas.")
														.formatted(Formatting.YELLOW),
												true
										);
										return 1;
									})
							)
			);
			dispatcher.register(
					CommandManager.literal("cisterna")
							.requires(source -> source.hasPermissionLevel(2))
							.then(CommandManager.literal("guardar")
									.executes(ctx -> {
										ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
										int chunks = CisternaCustomEdits.saveFullCisternaFromPlayer(player);
										if (chunks > 0) {
											player.sendMessage(
													Text.literal("Guardados " + chunks + " chunks de tus construcciones en La Cisterna")
															.formatted(Formatting.GREEN),
													false
											);
										}
										return chunks;
									})
									.then(CommandManager.argument("radio_chunks", IntegerArgumentType.integer(1, 16))
											.executes(ctx -> {
												ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
												int r = IntegerArgumentType.getInteger(ctx, "radio_chunks");
												int chunks = CisternaCustomEdits.saveCisternaFromPlayer(player, r);
												if (chunks > 0) {
													player.sendMessage(
															Text.literal("Guardados " + chunks + " chunks (radio " + r + ") de La Cisterna")
																	.formatted(Formatting.GREEN),
															false
													);
												}
												return chunks;
											})
									)
							)
							.then(CommandManager.literal("limpiar")
									.executes(ctx -> {
										CisternaCustomEdits.clearAllSavedEdits();
										ctx.getSource().sendFeedback(
												() -> Text.literal("Se borraron los cambios personalizados; La Cisterna volverá a su diseño base.")
														.formatted(Formatting.YELLOW),
												true
										);
										return 1;
									})
							)
							.then(CommandManager.literal("tp")
									.executes(ctx -> {
										ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
										ServerWorld overworld = ctx.getSource().getServer().getOverworld();
										if (overworld == null) {
											return 0;
										}
										CisternaStructure.CisternaAnchor anchor = CisternaStructure.getOrResolveUniqueAnchor(overworld);
										if (anchor == null) {
											return 0;
										}
										BlockPos tp = anchor.frontEntranceTpPos();
										player.teleport(overworld, tp.getX() + 0.5D, tp.getY(), tp.getZ() + 0.5D, Set.of(), 180.0F, 0.0F, true);
										CisternaWorldState state = CisternaWorldState.get(overworld);
										upgradeNearbyCisternaChunks(overworld, anchor, state, anchor.startChunkX(), anchor.startChunkZ(), 36);
										upgradeNearbyCisternaChunks(overworld, anchor, state, tp.getX() >> 4, tp.getZ() >> 4, 24);
										ensureCisternaWaystones(overworld, anchor);
										player.sendMessage(
												Text.literal("Teletransportado a La Cisterna en (" + anchor.centerX() + ", " + anchor.baseY() + ", " + anchor.centerZ() + ").")
														.formatted(Formatting.AQUA),
												false
										);
										return 1;
									})
							)
							.then(CommandManager.literal("reparar")
									.executes(ctx -> {
										ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
										ServerWorld overworld = ctx.getSource().getServer().getOverworld();
										if (overworld == null) {
											return 0;
										}
										CisternaStructure.CisternaAnchor anchor = CisternaStructure.getOrResolveUniqueAnchor(overworld);
										if (anchor == null) {
											return 0;
										}
										CisternaWorldState state = CisternaWorldState.get(overworld);
										state.resetUpgradedChunks();
										int repaired = upgradeNearbyCisternaChunks(
												overworld,
												anchor,
												state,
												player.getChunkPos().x,
												player.getChunkPos().z,
												1024
										);
										ensureCisternaWaystones(overworld, anchor);
										player.sendMessage(
												Text.literal("Reparados " + repaired + " chunks cargados de La Cisterna (cancha, espiral submarino y fondo).")
														.formatted(Formatting.AQUA),
												false
										);
										return repaired;
									})
							)
							.then(CommandManager.literal("reiniciarhordas")
									.executes(ctx -> {
										ServerWorld overworld = ctx.getSource().getServer().getOverworld();
										if (overworld == null) {
											return 0;
										}
										CisternaHordeManager.resetHordes(overworld);
										ctx.getSource().sendFeedback(
												() -> Text.literal("Se han reiniciado las hordas de La Cisterna.")
														.formatted(Formatting.GREEN),
												true
										);
										return 1;
									})
							)
			);
			dispatcher.register(
					CommandManager.literal("progresodungeons")
							.requires(source -> source.hasPermissionLevel(2))
							.then(CommandManager.literal("estado")
									.executes(ctx -> {
										DungeonProgressionState state = DungeonProgressionState.get(ctx.getSource().getServer());
										if (state == null) {
											return 0;
										}
										for (DungeonProgressionState.DungeonStage stage : DungeonProgressionState.DungeonStage.values()) {
											boolean done = state.isDungeonCompleted(stage);
											ctx.getSource().sendFeedback(
													() -> Text.literal((done ? "[OK] " : "[Pendiente] ") + stage.getDungeonDisplayName() + " (" + stage.getBossDisplayName() + ")")
															.formatted(done ? Formatting.GREEN : Formatting.RED),
													false
											);
										}
										return 1;
									})
							)
							.then(CommandManager.literal("completar")
									.then(CommandManager.argument("etapa", com.mojang.brigadier.arguments.StringArgumentType.word())
											.suggests((ctx, builder) -> {
												for (DungeonProgressionState.DungeonStage s : DungeonProgressionState.DungeonStage.values()) {
													builder.suggest(s.getId());
												}
												return builder.buildFuture();
											})
											.executes(ctx -> {
												String raw = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "etapa");
												DungeonProgressionState.DungeonStage stage = DungeonProgressionState.DungeonStage.byId(raw);
												if (stage == null) {
													ctx.getSource().sendError(Text.literal("Etapa desconocida: " + raw));
													return 0;
												}
												DungeonProgressionState state = DungeonProgressionState.get(ctx.getSource().getServer());
												if (state != null) {
													state.markCompleted(stage);
													DungeonProgressionState.broadcastToAll(ctx.getSource().getServer());
												}
												ctx.getSource().sendFeedback(
														() -> Text.literal("[OK] Marcada como derrotada: " + stage.getDungeonDisplayName() + " (" + stage.getBossDisplayName() + ")")
																.formatted(Formatting.GREEN),
														true
												);
												return 1;
											})
									)
							)
							.then(CommandManager.literal("encomendar")
									.then(CommandManager.argument("etapa", com.mojang.brigadier.arguments.StringArgumentType.word())
											.suggests((ctx, builder) -> {
												for (DungeonProgressionState.DungeonStage s : DungeonProgressionState.DungeonStage.values()) {
													builder.suggest(s.getId());
												}
												return builder.buildFuture();
											})
											.executes(ctx -> {
												String raw = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "etapa");
												DungeonProgressionState.DungeonStage stage = DungeonProgressionState.DungeonStage.byId(raw);
												if (stage == null) {
													ctx.getSource().sendError(Text.literal("Etapa desconocida: " + raw));
													return 0;
												}
												DungeonProgressionState state = DungeonProgressionState.get(ctx.getSource().getServer());
												if (state == null) {
													return 0;
												}
												boolean ok = DungeonProgressionState.assignCurrentOrStageMission(ctx.getSource().getServer(), stage);
												if (!ok) {
													ctx.getSource().sendFeedback(
															() -> Text.literal("La misión ya estaba activa o falta completar la etapa previa: " + stage.getDungeonDisplayName())
																	.formatted(Formatting.YELLOW),
															false
													);
													return 0;
												}
												return 1;
											})
									)
							)
							.then(CommandManager.literal("descubrir")
									.then(CommandManager.argument("entrada", com.mojang.brigadier.arguments.StringArgumentType.word())
											.suggests((ctx, builder) -> {
												builder.suggest("todos");
												for (String id : DungeonProgressionState.ALL_DISCOVERABLE_ENTRY_IDS) {
													builder.suggest(id);
												}
												return builder.buildFuture();
											})
											.executes(ctx -> {
												String raw = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "entrada");
												DungeonProgressionState state = DungeonProgressionState.get(ctx.getSource().getServer());
												if (state == null) {
													return 0;
												}
												ServerPlayerEntity executor = ctx.getSource().getPlayer();
												if ("todos".equalsIgnoreCase(raw)) {
													if (executor != null) {
														state.markEntitiesDiscoveredForPlayer(executor.getUuid(), DungeonProgressionState.ALL_DISCOVERABLE_ENTRY_IDS);
														DungeonProgressionState.syncToPlayer(executor);
													} else {
														state.forceMarkEntitiesDiscovered(DungeonProgressionState.ALL_DISCOVERABLE_ENTRY_IDS);
														DungeonProgressionState.broadcastToAll(ctx.getSource().getServer());
													}
													ctx.getSource().sendFeedback(
															() -> Text.literal("Se revelaron todas las entradas en la Enciclopedia.")
																	.formatted(Formatting.AQUA),
															false
													);
													return 1;
												}
												if (!DungeonProgressionState.ALL_DISCOVERABLE_ENTRY_SET.contains(raw)) {
													ctx.getSource().sendError(Text.literal("Entrada desconocida: " + raw));
													return 0;
												}
												if (executor != null) {
													state.markEntryDiscoveredForPlayer(executor.getUuid(), raw);
													DungeonProgressionState.syncToPlayer(executor);
												} else {
													state.forceMarkEntryDiscovered(raw);
													DungeonProgressionState.broadcastToAll(ctx.getSource().getServer());
												}
												ctx.getSource().sendFeedback(
														() -> Text.literal("Entrada revelada en la Enciclopedia: " + raw)
																.formatted(Formatting.AQUA),
														false
												);
												return 1;
											})
									)
							)
							.then(CommandManager.literal("reiniciar")
									.executes(ctx -> {
										DungeonProgressionState state = DungeonProgressionState.get(ctx.getSource().getServer());
										if (state != null) {
											state.resetAll();
											DungeonProgressionState.broadcastToAll(ctx.getSource().getServer());
										}
										ServerWorld overworld = ctx.getSource().getServer().getOverworld();
										if (overworld != null) {
											PalacioNacionalWorldState.get(overworld).setAmloSummoned(false);
											CisternaWorldState.get(overworld).setNinaSummoned(false);
											pruebano1.modid.world.CasaJoseTorresHordeManager.resetHordes(overworld);
											pruebano1.modid.world.CasaBlancaHordeManager.resetHordes(overworld);
											pruebano1.modid.world.PalacioNacionalHordeManager.resetHordes(overworld);
											CisternaHordeManager.resetHordes(overworld);
										}
										AntiLonTerryDungeonManager.resetFullDungeonEncounter(ctx.getSource().getServer());
										ctx.getSource().sendFeedback(
												() -> Text.literal("Se reinició el progreso global de dungeons derrotadas.")
														.formatted(Formatting.YELLOW),
												true
										);
										return 1;
									})
							)
			);

			dispatcher.register(
					CommandManager.literal("enciclopedia")
							.requires(source -> source.hasPermissionLevel(2))
							.then(CommandManager.literal("desbloquear")
									.executes(ctx -> {
										DungeonProgressionState state = DungeonProgressionState.get(ctx.getSource().getServer());
										if (state == null) {
											return 0;
										}
										ServerPlayerEntity executor = ctx.getSource().getPlayer();
										if (executor != null) {
											state.unlockEntireEncyclopediaForPlayer(executor.getUuid());
											DungeonProgressionState.syncToPlayer(executor);
											ctx.getSource().sendFeedback(
													() -> Text.literal("Se desbloqueó toda la Enciclopedia para " + executor.getName().getString() + ".")
															.formatted(Formatting.GREEN),
													false
											);
										} else {
											state.unlockEntireEncyclopediaForAll();
											DungeonProgressionState.broadcastToAll(ctx.getSource().getServer());
											ctx.getSource().sendFeedback(
													() -> Text.literal("Se desbloqueó toda la Enciclopedia para todos los jugadores.")
															.formatted(Formatting.GOLD),
													true
											);
										}
										return 1;
									})
									.then(CommandManager.literal("todos")
											.executes(ctx -> {
												DungeonProgressionState state = DungeonProgressionState.get(ctx.getSource().getServer());
												if (state == null) {
													return 0;
												}
												state.unlockEntireEncyclopediaForAll();
												DungeonProgressionState.broadcastToAll(ctx.getSource().getServer());
												ctx.getSource().sendFeedback(
														() -> Text.literal("Se desbloqueó toda la Enciclopedia para todo el equipo.")
																.formatted(Formatting.GOLD),
														true
												);
												return 1;
											})
									)
									.then(CommandManager.argument("jugador", net.minecraft.command.argument.EntityArgumentType.player())
											.executes(ctx -> {
												DungeonProgressionState state = DungeonProgressionState.get(ctx.getSource().getServer());
												if (state == null) {
													return 0;
												}
												ServerPlayerEntity target = net.minecraft.command.argument.EntityArgumentType.getPlayer(ctx, "jugador");
												state.unlockEntireEncyclopediaForPlayer(target.getUuid());
												DungeonProgressionState.syncToPlayer(target);
												ctx.getSource().sendFeedback(
														() -> Text.literal("Se desbloqueó toda la Enciclopedia para " + target.getName().getString() + ".")
																.formatted(Formatting.GREEN),
														true
												);
												return 1;
											})
									)
							)
			);
			dispatcher.register(
					CommandManager.literal("antiglitch")
							.requires(source -> source.hasPermissionLevel(2))
							.executes(ctx -> {
								ServerPlayerEntity executor = ctx.getSource().getPlayer();
								long currentDay = 10L;
								if (ctx.getSource().getServer().getOverworld() != null) {
									currentDay = Math.max(10L, (ctx.getSource().getServer().getOverworld().getTimeOfDay() / 24000L) + 1L);
								}
								if (executor != null) {
									AntiGlitchWaveManager.triggerManualForPlayer(executor, currentDay);
									ctx.getSource().sendFeedback(
											() -> Text.literal("Onda glitch de Anti-Lon Terry activada desde la dirección del Spawn.")
													.formatted(Formatting.AQUA),
											false
									);
									return 1;
								}
								int count = AntiGlitchWaveManager.triggerManual(ctx.getSource().getServer(), currentDay);
								ctx.getSource().sendFeedback(
										() -> Text.literal("Onda glitch enviada a " + count + " jugador(es) en el Overworld.")
												.formatted(Formatting.AQUA),
										false
								);
								return count;
							})
							.then(CommandManager.argument("dia", IntegerArgumentType.integer(10))
									.executes(ctx -> {
										int dia = IntegerArgumentType.getInteger(ctx, "dia");
										int count = AntiGlitchWaveManager.triggerManual(ctx.getSource().getServer(), dia);
										ctx.getSource().sendFeedback(
												() -> Text.literal("Onda glitch (Día " + dia + ") activada para " + count + " jugador(es).")
														.formatted(Formatting.AQUA),
												false
										);
										return count;
									})
							)
							.then(CommandManager.literal("ataque")
									.then(CommandManager.argument("tipo", com.mojang.brigadier.arguments.StringArgumentType.word())
											.suggests((ctx, builder) -> {
												for (pruebano1.modid.world.AntiGlitchOverworldAttackManager.OverworldAttackType t
														: pruebano1.modid.world.AntiGlitchOverworldAttackManager.OverworldAttackType.values()) {
													builder.suggest(t.getCommandKey());
												}
												return builder.buildFuture();
											})
											.executes(ctx -> {
												String raw = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "tipo");
												var type = pruebano1.modid.world.AntiGlitchOverworldAttackManager.OverworldAttackType.fromName(raw);
												if (type == null) {
													ctx.getSource().sendError(Text.literal(
															"Tipo inválido. Usa: enlace, puno, agarre, virus o laser."
													));
													return 0;
												}
												long currentDay = 10L;
												if (ctx.getSource().getServer().getOverworld() != null) {
													currentDay = Math.max(10L, (ctx.getSource().getServer().getOverworld().getTimeOfDay() / 24000L) + 1L);
												}
												ServerPlayerEntity executor = ctx.getSource().getPlayer();
												if (executor != null) {
													AntiGlitchWaveManager.triggerManualForPlayer(executor, currentDay, type);
													ctx.getSource().sendFeedback(
															() -> Text.literal("Onda glitch + ataque [" + type.getDisplayName() + "] activado.")
																	.formatted(Formatting.LIGHT_PURPLE),
															false
													);
													return 1;
												}
												ServerWorld ow = ctx.getSource().getServer().getOverworld();
												if (ow != null) {
													pruebano1.modid.world.AntiGlitchOverworldAttackManager.scheduleWaveAttacksForOverworld(
															ctx.getSource().getServer(), ow, currentDay,
															ow.getSpawnPos().getX() + 0.5D, ow.getSpawnPos().getZ() + 0.5D,
															true, type
													);
												}
												return 1;
											})
									)
							)
			);
			dispatcher.register(
					CommandManager.literal("antilonterry")
							.requires(source -> source.hasPermissionLevel(2))
							.then(CommandManager.literal("tp")
									.executes(ctx -> {
										ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
										ServerWorld endWorld = ctx.getSource().getServer().getWorld(World.END);
										if (endWorld == null) {
											ctx.getSource().sendError(Text.literal("No se encontró la dimensión del End."));
											return 0;
										}
										AntiLonTerryDungeonStructure.AntiArenaAnchor anchor =
												AntiLonTerryDungeonStructure.getOrResolveUniqueAnchor(endWorld);
										if (anchor == null) {
											return 0;
										}
										BlockPos tp = anchor.islandArrivalTpPos();
										AntiLonTerryDungeonManager.forceLoadAndUpgradeAround(endWorld, anchor, tp);
										double yawDx = (anchor.centerX() + 0.5D) - (tp.getX() + 0.5D);
										double yawDz = (anchor.centerZ() + 0.5D) - (tp.getZ() + 0.5D);
										float yaw = (float) (net.minecraft.util.math.MathHelper.atan2(yawDz, yawDx) * (180.0D / Math.PI)) - 90.0F;
										player.fallDistance = 0.0F;
										player.teleport(endWorld, tp.getX() + 0.5D, tp.getY(), tp.getZ() + 0.5D, Set.of(), yaw, 6.0F, true);
										player.setVelocity(0.0D, 0.0D, 0.0D);
										player.velocityModified = true;
										player.onLanding();
										AntiLonTerryDungeonManager.syncToPlayer(player);
										player.sendMessage(
												Text.literal("Teletransportado al Gran Puente de Zona Anti en ("
														+ tp.getX() + ", " + tp.getY() + ", " + tp.getZ() + ").")
														.formatted(Formatting.LIGHT_PURPLE),
												false
										);
										return 1;
									})
							)
							.then(CommandManager.literal("explanada")
									.executes(ctx -> {
										ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
										ServerWorld endWorld = ctx.getSource().getServer().getWorld(World.END);
										if (endWorld == null) {
											ctx.getSource().sendError(Text.literal("No se encontró la dimensión del End."));
											return 0;
										}
										AntiLonTerryDungeonStructure.AntiArenaAnchor anchor =
												AntiLonTerryDungeonStructure.getOrResolveUniqueAnchor(endWorld);
										if (anchor == null) {
											return 0;
										}
										BlockPos parkourEnd = anchor.parkourEndTpPos();
										AntiLonTerryDungeonManager.forceLoadAndUpgradeAround(endWorld, anchor, anchor.bossSpawnPos());
										AntiLonTerryDungeonManager.forceLoadAndUpgradeAround(endWorld, anchor, parkourEnd);
										double yawDx = (anchor.centerX() + 0.5D) - (parkourEnd.getX() + 0.5D);
										double yawDz = (anchor.centerZ() + 0.5D) - (parkourEnd.getZ() + 0.5D);
										float yaw = (float) (net.minecraft.util.math.MathHelper.atan2(yawDz, yawDx) * (180.0D / Math.PI)) - 90.0F;
										player.fallDistance = 0.0F;
										player.teleport(endWorld, parkourEnd.getX() + 0.5D, parkourEnd.getY(), parkourEnd.getZ() + 0.5D,
												Set.of(), yaw, 6.0F, true);
										player.setVelocity(0.0D, 0.0D, 0.0D);
										player.velocityModified = true;
										player.onLanding();
										AntiLonTerryDungeonManager.syncToPlayer(player);
										player.sendMessage(
												Text.literal("Teletransportado al final del parkour frente a la Explanada Principal ("
														+ anchor.centerX() + ", " + anchor.baseY() + ", " + anchor.centerZ() + ").")
														.formatted(Formatting.GOLD),
												false
										);
										return 1;
									})
							)
							.then(CommandManager.literal("reparar")
									.executes(ctx -> {
										ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
										ServerWorld endWorld = ctx.getSource().getServer().getWorld(World.END);
										if (endWorld == null) {
											return 0;
										}
										AntiLonTerryDungeonStructure.AntiArenaAnchor anchor =
												AntiLonTerryDungeonStructure.getOrResolveUniqueAnchor(endWorld);
										if (anchor == null) {
											return 0;
										}
										AntiLonTerryDungeonWorldState state = AntiLonTerryDungeonWorldState.get(endWorld);
										state.resetUpgradedChunks();
										int originCx = player.getServerWorld() == endWorld ? player.getChunkPos().x : anchor.startChunkX();
										int originCz = player.getServerWorld() == endWorld ? player.getChunkPos().z : anchor.startChunkZ();
										int repaired = AntiLonTerryDungeonManager.upgradeNearbyChunks(
												endWorld, anchor, state, originCx, originCz, 1024
										);
										player.sendMessage(
												Text.literal("Reparados " + repaired + " chunks cargados de Zona Anti (Explanada, Puente, Parkour y Cubos).")
														.formatted(Formatting.LIGHT_PURPLE),
												false
										);
										return repaired;
									})
							)
							.then(CommandManager.literal("reiniciar")
									.executes(ctx -> {
										AntiLonTerryDungeonManager.resetFullDungeonEncounter(ctx.getSource().getServer());
										ctx.getSource().sendFeedback(
												() -> Text.literal("Se reinició el encuentro de Anti Lon Terry, el campo de fuerza y la Explanada Principal.")
														.formatted(Formatting.YELLOW),
												true
										);
										return 1;
									})
							)
							.then(CommandManager.literal("guardar")
									.executes(ctx -> {
										ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
										int chunks = pruebano1.modid.world.AntiLonTerryDungeonCustomEdits.saveFromPlayer(player, 6);
										if (chunks > 0) {
											player.sendMessage(
													Text.literal("Guardados " + chunks + " chunks de tus construcciones en Zona Anti.")
															.formatted(Formatting.LIGHT_PURPLE),
													false
											);
										}
										return chunks;
									})
									.then(CommandManager.argument("radio_chunks", IntegerArgumentType.integer(1, AntiLonTerryDungeonStructure.CHUNK_RADIUS))
											.executes(ctx -> {
												ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
												int r = IntegerArgumentType.getInteger(ctx, "radio_chunks");
												int chunks = pruebano1.modid.world.AntiLonTerryDungeonCustomEdits.saveFromPlayer(player, r);
												if (chunks > 0) {
													player.sendMessage(
															Text.literal("Guardados " + chunks + " chunks (radio " + r + ") de Zona Anti.")
																	.formatted(Formatting.LIGHT_PURPLE),
															false
													);
												}
												return chunks;
											})
									)
							)
							.then(CommandManager.literal("limpiar")
									.executes(ctx -> {
										pruebano1.modid.world.AntiLonTerryDungeonCustomEdits.clearAllSavedEdits();
										ctx.getSource().sendFeedback(
												() -> Text.literal("Se borraron los cambios personalizados; Zona Anti volverá a su diseño base.")
														.formatted(Formatting.YELLOW),
												true
										);
										return 1;
									})
							)
			);
			registerEstablishmentCommand(dispatcher, "oxxo", 0);
			registerEstablishmentCommand(dispatcher, "taqueria", 1);
			registerMaziBaseCommand(dispatcher);
		});
	}

	private static void registerEstablishmentCommand(
			com.mojang.brigadier.CommandDispatcher<net.minecraft.server.command.ServerCommandSource> dispatcher,
			String literalName,
			int variant
	) {
		String label = pruebano1.modid.world.ModernEstablishmentCustomEdits.labelForVariant(variant);
		Identifier structId = Identifier.of(MOD_ID, variant == 1 ? "taqueria_urbana" : "oxxo_store");
		dispatcher.register(
				CommandManager.literal(literalName)
						.requires(source -> source.hasPermissionLevel(2))
						.then(CommandManager.literal("tp")
								.executes(ctx -> {
									ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
									ServerWorld overworld = ctx.getSource().getServer().getOverworld();
									if (overworld == null) {
										return 0;
									}
									BlockPos foundPos = locateStructureById(overworld, structId, player.getBlockPos(), 100);
									if (foundPos == null) {
										player.sendMessage(Text.literal("No se encontró ninguna " + label + " cercana en el Overworld.")
												.formatted(Formatting.YELLOW), false);
										return 0;
									}
									preloadStructureChunks(overworld, foundPos, 1);
									pruebano1.modid.world.ModernEstablishmentPiece piece =
											pruebano1.modid.world.ModernEstablishmentCustomEdits.findNearestPiece(overworld, foundPos, variant, 24);
									double tpX = piece != null ? piece.getCenterX() + 0.5D : foundPos.getX() + 0.5D;
									double tpZ = piece != null ? piece.getCenterZ() + (variant == 1 ? 8.5D : 7.5D) : foundPos.getZ() + 0.5D;
									int tpY = piece != null
											? piece.getBaseY() + 1
											: overworld.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, (int) tpX, (int) tpZ);
									player.teleport(overworld, tpX, tpY, tpZ, Set.of(), 180.0F, 0.0F, true);
									player.sendMessage(
											Text.literal("Teletransportado a " + label + " en (" + (int) tpX + ", " + tpY + ", " + (int) tpZ + ").")
													.formatted(Formatting.GREEN),
											false
									);
									return 1;
								})
						)
						.then(CommandManager.literal("guardar")
								.executes(ctx -> {
									ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
									int savedBlocks = pruebano1.modid.world.ModernEstablishmentCustomEdits.saveFromPlayer(player, variant);
									if (savedBlocks > 0) {
										player.sendMessage(
												Text.literal("Plantilla personalizada de " + label + " guardada (" + savedBlocks + " bloques).")
														.formatted(Formatting.GREEN),
												false
										);
										return 1;
									}
									return 0;
								})
						)
						.then(CommandManager.literal("reparar")
								.executes(ctx -> pruebano1.modid.world.ModernEstablishmentCustomEdits.repairNearest(
										ctx.getSource().getPlayerOrThrow(), variant) ? 1 : 0)
						)
						.then(CommandManager.literal("limpiar")
								.executes(ctx -> {
									pruebano1.modid.world.ModernEstablishmentCustomEdits.clearVariant(variant);
									ctx.getSource().sendFeedback(
											() -> Text.literal("Se borraron los cambios personalizados de " + label + ".")
													.formatted(Formatting.YELLOW),
											true
									);
									return 1;
								})
						)
		);
	}

	private static void registerMaziBaseCommand(
			com.mojang.brigadier.CommandDispatcher<net.minecraft.server.command.ServerCommandSource> dispatcher
	) {
		dispatcher.register(
				CommandManager.literal("basemazi")
						.requires(source -> source.hasPermissionLevel(2))
						.then(CommandManager.literal("tp")
								.executes(ctx -> teleportToMaziBase(ctx.getSource().getPlayerOrThrow(), null))
								.then(CommandManager.argument("variante", com.mojang.brigadier.arguments.StringArgumentType.word())
										.suggests((ctx, builder) -> {
											builder.suggest("clasica");
											builder.suggest("torre");
											builder.suggest("cuartel");
											builder.suggest("deposito");
											return builder.buildFuture();
										})
										.executes(ctx -> {
											String raw = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "variante");
											Integer v = maziVariantFromArg(raw);
											if (v == null) {
												ctx.getSource().sendError(Text.literal("Variante desconocida. Usa: clasica, torre, cuartel o deposito."));
												return 0;
											}
											return teleportToMaziBase(ctx.getSource().getPlayerOrThrow(), v);
										})
								)
						)
						.then(CommandManager.literal("guardar")
								.executes(ctx -> {
									ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
									int savedVariant = pruebano1.modid.world.MaziMilitaryBaseCustomEdits.saveFromPlayer(player);
									if (savedVariant >= 0) {
										String label = pruebano1.modid.world.MaziMilitaryBaseCustomEdits.labelForVariant(savedVariant);
										player.sendMessage(
												Text.literal("Plantilla personalizada guardada para: " + label + ".")
														.formatted(Formatting.GREEN),
												false
										);
										return 1;
									}
									return 0;
								})
						)
						.then(CommandManager.literal("reparar")
								.executes(ctx -> pruebano1.modid.world.MaziMilitaryBaseCustomEdits.repairNearest(
										ctx.getSource().getPlayerOrThrow()) ? 1 : 0)
						)
						.then(CommandManager.literal("limpiar")
								.executes(ctx -> {
									ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
									pruebano1.modid.world.MaziMilitaryBasePiece nearest =
											pruebano1.modid.world.MaziMilitaryBaseCustomEdits.findNearestPiece(
													player.getServerWorld(), player.getBlockPos(), null, 36);
									if (nearest != null) {
										int v = nearest.getVariant();
										pruebano1.modid.world.MaziMilitaryBaseCustomEdits.clearVariant(v);
										String label = pruebano1.modid.world.MaziMilitaryBaseCustomEdits.labelForVariant(v);
										ctx.getSource().sendFeedback(
												() -> Text.literal("Se borraron los cambios personalizados de " + label + ".")
														.formatted(Formatting.YELLOW),
												true
										);
									} else {
										pruebano1.modid.world.MaziMilitaryBaseCustomEdits.clearAllSavedEdits();
										ctx.getSource().sendFeedback(
												() -> Text.literal("Se borraron los cambios personalizados de todas las Bases Militares Mazis.")
														.formatted(Formatting.YELLOW),
												true
										);
									}
									return 1;
								})
								.then(CommandManager.argument("variante", com.mojang.brigadier.arguments.StringArgumentType.word())
										.suggests((ctx, builder) -> {
											builder.suggest("clasica");
											builder.suggest("torre");
											builder.suggest("cuartel");
											builder.suggest("deposito");
											builder.suggest("todas");
											return builder.buildFuture();
										})
										.executes(ctx -> {
											String raw = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "variante");
											if ("todas".equalsIgnoreCase(raw)) {
												pruebano1.modid.world.MaziMilitaryBaseCustomEdits.clearAllSavedEdits();
												ctx.getSource().sendFeedback(
														() -> Text.literal("Se borraron los cambios personalizados de todas las Bases Militares Mazis.")
																.formatted(Formatting.YELLOW),
														true
												);
												return 1;
											}
											Integer v = maziVariantFromArg(raw);
											if (v == null) {
												ctx.getSource().sendError(Text.literal("Variante desconocida. Usa: clasica, torre, cuartel, deposito o todas."));
												return 0;
											}
											pruebano1.modid.world.MaziMilitaryBaseCustomEdits.clearVariant(v);
											String label = pruebano1.modid.world.MaziMilitaryBaseCustomEdits.labelForVariant(v);
											ctx.getSource().sendFeedback(
													() -> Text.literal("Se borraron los cambios personalizados de " + label + ".")
															.formatted(Formatting.YELLOW),
													true
											);
											return 1;
										})
								)
						)
		);
	}

	@org.jetbrains.annotations.Nullable
	private static Integer maziVariantFromArg(String raw) {
		return switch (raw.toLowerCase(java.util.Locale.ROOT)) {
			case "clasica", "clásica", "classic" -> 0;
			case "torre", "watchtower" -> 1;
			case "cuartel", "barracks" -> 2;
			case "deposito", "depósito", "depot" -> 3;
			default -> null;
		};
	}

	private static int teleportToMaziBase(
			ServerPlayerEntity player,
			@org.jetbrains.annotations.Nullable Integer specificVariant
	) {
		if (player.getServer() == null) {
			return 0;
		}
		ServerWorld overworld = player.getServer().getOverworld();
		if (overworld == null) {
			return 0;
		}
		BlockPos foundPos;
		if (specificVariant == null) {
			foundPos = overworld.locateStructure(pruebano1.modid.world.ModTags.MAZI_MILITARY_BASES, player.getBlockPos(), 100, false);
		} else {
			Identifier id = switch (specificVariant) {
				case 1 -> Identifier.of(MOD_ID, "mazi_watchtower_base");
				case 2 -> Identifier.of(MOD_ID, "mazi_armored_barracks");
				case 3 -> Identifier.of(MOD_ID, "mazi_mercancia_depot");
				default -> Identifier.ofVanilla("pillager_outpost");
			};
			foundPos = locateStructureById(overworld, id, player.getBlockPos(), 100);
		}
		if (foundPos == null) {
			String desc = specificVariant == null
					? "ninguna Base Militar Mazi"
					: pruebano1.modid.world.MaziMilitaryBaseCustomEdits.labelForVariant(specificVariant);
			player.sendMessage(Text.literal("No se encontró " + desc + " cercana en el Overworld.")
					.formatted(Formatting.YELLOW), false);
			return 0;
		}
		preloadStructureChunks(overworld, foundPos, 2);
		pruebano1.modid.world.MaziMilitaryBasePiece piece =
				pruebano1.modid.world.MaziMilitaryBaseCustomEdits.findNearestPiece(overworld, foundPos, specificVariant, 36);
		double tpX = piece != null ? piece.getCenterX() + 0.5D : foundPos.getX() + 0.5D;
		double tpZ = piece != null ? piece.getCenterZ() + 16.5D : foundPos.getZ() + 0.5D;
		int tpY = piece != null
				? piece.getBaseY() + 1
				: overworld.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, (int) tpX, (int) tpZ);
		player.teleport(overworld, tpX, tpY, tpZ, Set.of(), 180.0F, 0.0F, true);
		String label = piece != null
				? pruebano1.modid.world.MaziMilitaryBaseCustomEdits.labelForVariant(piece.getVariant())
				: "Base Militar Mazi";
		player.sendMessage(
				Text.literal("Teletransportado a " + label + " en (" + (int) tpX + ", " + tpY + ", " + (int) tpZ + ").")
						.formatted(Formatting.GREEN),
				false
		);
		return 1;
	}

	@org.jetbrains.annotations.Nullable
	private static BlockPos locateStructureById(ServerWorld world, Identifier structureId, BlockPos origin, int radiusChunks) {
		net.minecraft.registry.Registry<net.minecraft.world.gen.structure.Structure> registry =
				world.getRegistryManager().getOrThrow(net.minecraft.registry.RegistryKeys.STRUCTURE);
		var entryOpt = registry.getEntry(structureId);
		if (entryOpt.isEmpty()) {
			return null;
		}
		var pair = world.getChunkManager().getChunkGenerator().locateStructure(
				world,
				net.minecraft.registry.entry.RegistryEntryList.of(entryOpt.get()),
				origin,
				radiusChunks,
				false
		);
		return pair != null ? pair.getFirst() : null;
	}

	private static void preloadStructureChunks(ServerWorld world, BlockPos center, int chunkRadius) {
		int cx0 = center.getX() >> 4;
		int cz0 = center.getZ() >> 4;
		for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
			for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
				world.getChunk(cx0 + dx, cz0 + dz);
			}
		}
	}

	private static int sanitizeNearbyIslaPensteinChunks(
			ServerWorld overworld,
			ChunkPos startChunk,
			IslaPensteinWorldState state,
			int originChunkX,
			int originChunkZ,
			int maxChunks,
			int[] purgedEntitiesOut
	) {
		int centerX = startChunk.getCenterX();
		int centerZ = startChunk.getCenterZ();
		return upgradeNearbyStructureChunks(
				overworld,
				startChunk.x,
				startChunk.z,
				IslaPensteinStructure.CHUNK_RADIUS,
				originChunkX,
				originChunkZ,
				maxChunks,
				state::isChunkSanitized,
				(cx, cz) -> {
					int purged = IslaPensteinPiece.sanitizeLegacyIslandChunk(overworld, cx, cz, centerX, centerZ);
					if (purgedEntitiesOut != null) {
						purgedEntitiesOut[0] += purged;
					}
					state.markChunkSanitized(cx, cz);
				}
		);
	}

	public static int upgradeNearbyPalacioNacionalChunks(
			ServerWorld overworld,
			PalacioNacionalStructure.PalaceAnchor anchor,
			PalacioNacionalWorldState state,
			int originChunkX,
			int originChunkZ,
			int maxChunks
	) {
		if (state.areAllRadiusChunksUpgraded(anchor.startChunkX(), anchor.startChunkZ(), PalacioNacionalStructure.CHUNK_RADIUS)) {
			return 0;
		}
		return upgradeNearbyStructureChunks(
				overworld,
				anchor.startChunkX(),
				anchor.startChunkZ(),
				PalacioNacionalStructure.CHUNK_RADIUS,
				originChunkX,
				originChunkZ,
				maxChunks,
				state::isChunkUpgraded,
				(cx, cz) -> {
					PalacioNacionalPiece.upgradeChunkInPlace(overworld, cx, cz, anchor);
					state.markChunkUpgraded(cx, cz);
				}
		);
	}

	public static int upgradeNearbyCisternaChunks(
			ServerWorld overworld,
			CisternaStructure.CisternaAnchor anchor,
			CisternaWorldState state,
			int originChunkX,
			int originChunkZ,
			int maxChunks
	) {
		if (state.areAllRadiusChunksUpgraded(anchor.startChunkX(), anchor.startChunkZ(), CisternaStructure.CHUNK_RADIUS)) {
			return 0;
		}
		return upgradeNearbyStructureChunks(
				overworld,
				anchor.startChunkX(),
				anchor.startChunkZ(),
				CisternaStructure.CHUNK_RADIUS,
				originChunkX,
				originChunkZ,
				maxChunks,
				state::isChunkUpgraded,
				(cx, cz) -> {
					CisternaPiece.upgradeChunkInPlace(overworld, cx, cz, anchor);
					state.markChunkUpgraded(cx, cz);
				}
		);
	}

	public static int upgradeNearbyCasaBlancaChunks(
			ServerWorld overworld,
			CasaBlancaStructure.WhiteHouseAnchor anchor,
			CasaBlancaWorldState state,
			int originChunkX,
			int originChunkZ,
			int maxChunks
	) {
		if (state.areAllRadiusChunksUpgraded(anchor.startChunkX(), anchor.startChunkZ(), CasaBlancaStructure.CHUNK_RADIUS)) {
			return 0;
		}
		return upgradeNearbyStructureChunks(
				overworld,
				anchor.startChunkX(),
				anchor.startChunkZ(),
				CasaBlancaStructure.CHUNK_RADIUS,
				originChunkX,
				originChunkZ,
				maxChunks,
				state::isChunkUpgraded,
				(cx, cz) -> {
					CasaBlancaPiece.upgradeChunkInPlace(overworld, cx, cz, anchor);
					state.markChunkUpgraded(cx, cz);
				}
		);
	}

	public static int upgradeNearbyCasaJoseTorresChunks(
			ServerWorld overworld,
			CasaJoseTorresStructure.HouseAnchor anchor,
			CasaJoseTorresWorldState state,
			int originChunkX,
			int originChunkZ,
			int maxChunks
	) {
		if (state.areAllRadiusChunksUpgraded(anchor.startChunkX(), anchor.startChunkZ(), CasaJoseTorresStructure.CHUNK_RADIUS)) {
			return 0;
		}
		return upgradeNearbyStructureChunks(
				overworld,
				anchor.startChunkX(),
				anchor.startChunkZ(),
				CasaJoseTorresStructure.CHUNK_RADIUS,
				originChunkX,
				originChunkZ,
				maxChunks,
				state::isChunkUpgraded,
				(cx, cz) -> {
					CasaJoseTorresPiece.upgradeChunkInPlace(overworld, cx, cz, anchor);
					state.markChunkUpgraded(cx, cz);
				}
		);
	}

	private static int upgradeNearbyStructureChunks(
			ServerWorld overworld,
			int startChunkX,
			int startChunkZ,
			int radius,
			int originChunkX,
			int originChunkZ,
			int maxChunks,
			BiPredicate<Integer, Integer> isUpgraded,
			BiConsumer<Integer, Integer> upgradeAction
	) {
		List<int[]> pending = null;
		for (int cx = startChunkX - radius; cx <= startChunkX + radius; cx++) {
			for (int cz = startChunkZ - radius; cz <= startChunkZ + radius; cz++) {
				if (!isUpgraded.test(cx, cz) && isWorldChunkReady(overworld, cx, cz)) {
					if (pending == null) {
						pending = new ArrayList<>();
					}
					int distSq = (cx - originChunkX) * (cx - originChunkX) + (cz - originChunkZ) * (cz - originChunkZ);
					pending.add(new int[]{cx, cz, distSq});
				}
			}
		}
		if (pending == null) {
			return 0;
		}
		pending.sort(Comparator.comparingInt(a -> a[2]));
		int limit = Math.min(maxChunks, pending.size());
		for (int i = 0; i < limit; i++) {
			int cx = pending.get(i)[0];
			int cz = pending.get(i)[1];
			upgradeAction.accept(cx, cz);
		}
		return limit;
	}

	private static void maintainCasaJoseTorresPatrols(
			ServerWorld world,
			ServerPlayerEntity player,
			CasaJoseTorresStructure.HouseAnchor anchor
	) {
		if (world.getDifficulty() == Difficulty.PEACEFUL
				|| pruebano1.modid.world.CasaJoseTorresHordeManager.isEncounterActive()) {
			return;
		}
		boolean joseInCinematic = ActiveBossTracker.hasServerBoss(
				world,
				JoseTorresEntity.class,
				new BlockPos(anchor.centerX(), anchor.baseY() + 2, anchor.centerZ()),
				240.0D,
				JoseTorresEntity::isInAnyCinematic
		);
		if (joseInCinematic) {
			return;
		}

		boolean joseBossAlive = ActiveBossTracker.hasServerBoss(
				world,
				JoseTorresEntity.class,
				anchor.backyardCassettePos(),
				48.0D,
				LivingEntity::isAlive
		);
		if (pruebano1.modid.world.CasaJoseTorresHordeManager.isEncounterActive()) {
			return;
		}
		boolean cjtHordesCompleted = CasaJoseTorresWorldState.get(world).areHordesCompleted();

		int mobsNear = world.getEntitiesByClass(
				CasaJoseTorresMobEntity.class,
				new Box(player.getBlockPos()).expand(110.0D),
				LivingEntity::isAlive
		).size();
		if (mobsNear >= 18) {
			return;
		}

		net.minecraft.util.math.random.Random rand = world.getRandom();
		int spawnedThisCycle = 0;
		for (int attempt = 0; attempt < 12 && spawnedThisCycle < 2 && mobsNear < 18; attempt++) {
			double angle = rand.nextDouble() * (Math.PI * 2.0D);
			double dist = 16.0D + rand.nextDouble() * 36.0D;
			int sx = (int) Math.floor(player.getX() + Math.cos(angle) * dist);
			int sz = (int) Math.floor(player.getZ() + Math.sin(angle) * dist);
			int dx = sx - anchor.centerX();
			int dz = sz - anchor.centerZ();

			if (Math.abs(dx) > 152 || Math.abs(dz) > 152) {
				continue;
			}
			if (joseBossAlive) {
				double cx = anchor.backyardCassettePos().getX() + 0.5D;
				double cz = anchor.backyardCassettePos().getZ() + 0.5D;
				if ((sx - cx) * (sx - cx) + (sz - cz) * (sz - cz) < 22.0D * 22.0D) {
					continue;
				}
			}

			boolean inBuilding = Math.abs(dx) <= 46 && dz >= -30 && dz <= 24;
			if (inBuilding && !cjtHordesCompleted) {
				continue;
			}
			int sy = anchor.baseY() + ((inBuilding && rand.nextBoolean()) ? 10 : 1);
			BlockPos candidate = new BlockPos(sx, sy, sz);

			if (!isWorldChunkReady(world, candidate.getX() >> 4, candidate.getZ() >> 4) || !CasaJoseTorresStructure.isPosInCasaJoseTorres(world, candidate)) {
				continue;
			}
			if (!world.getBlockState(candidate.down()).isSolidBlock(world, candidate.down())) {
				continue;
			}
			if (!world.getBlockState(candidate).getCollisionShape(world, candidate).isEmpty()
					|| !world.getFluidState(candidate).isEmpty()
					|| !world.getBlockState(candidate.up()).getCollisionShape(world, candidate.up()).isEmpty()
					|| !world.getFluidState(candidate.up()).isEmpty()) {
				continue;
			}

			if (world.getEntitiesByClass(CasaJoseTorresMobEntity.class, new Box(candidate).expand(8.0D), LivingEntity::isAlive).size() >= 2) {
				continue;
			}
			if (world.getEntitiesByClass(CasaJoseTorresMobEntity.class, new Box(candidate).expand(28.0D), LivingEntity::isAlive).size() >= 12) {
				continue;
			}
			boolean tooCloseToPlayer = false;
			for (ServerPlayerEntity p : world.getPlayers()) {
				if (!p.isSpectator() && p.squaredDistanceTo(sx + 0.5D, sy, sz + 0.5D) < 15.0D * 15.0D) {
					tooCloseToPlayer = true;
					break;
				}
			}
			if (tooCloseToPlayer) {
				continue;
			}

			int roll = rand.nextInt(100);
			EntityType<CasaJoseTorresMobEntity> mobType;
			if (roll < 28) {
				mobType = ModEntities.GUSGRI;
			} else if (roll < 54) {
				mobType = ModEntities.TIA_KARI;
			} else if (roll < 80) {
				mobType = ModEntities.CARLITA;
			} else {
				mobType = ModEntities.GRUPO_FIRME;
			}

			CasaJoseTorresMobEntity mob = mobType.create(world, SpawnReason.NATURAL);
			if (mob != null) {
				mob.refreshPositionAndAngles(sx + 0.5D, sy, sz + 0.5D, rand.nextFloat() * 360.0F, 0.0F);
				world.spawnEntity(mob);
				spawnedThisCycle++;
				mobsNear++;
			}
		}
	}

	private static boolean isAllowedInCasaJoseTorres(net.minecraft.entity.Entity entity) {
		return isProtectedModBoss(entity)
				|| entity instanceof PibbleEntity
				|| entity instanceof ValiiUwuEntity
				|| entity instanceof CasaJoseTorresMobEntity
				|| CharlieEpsteinSummonHelper.isEpsteinSummon(entity)
				|| entity.getCommandTags().contains(JoseTorresEntity.SUMMONED_ZOMBIE_TAG);
	}

	private static void maintainCasaBlancaSecurityPatrols(
			ServerWorld world,
			ServerPlayerEntity player,
			CasaBlancaStructure.WhiteHouseAnchor anchor
	) {
		if (world.getDifficulty() == Difficulty.PEACEFUL) {
			return;
		}
		if (pruebano1.modid.world.CasaBlancaHordeManager.isEncounterActive()) {
			return;
		}
		boolean charlieInCinematic = ActiveBossTracker.hasServerBoss(
				world,
				CharlieKirkEntity.class,
				new BlockPos(anchor.centerX(), anchor.baseY() + 2, anchor.centerZ()),
				240.0D,
				CharlieKirkEntity::isInAnyCinematic
		);
		if (charlieInCinematic) {
			return;
		}

		int guardsNear = world.getEntitiesByClass(
				WhiteHouseGuardEntity.class,
				new Box(player.getBlockPos()).expand(110.0D),
				e -> e.isAlive()
		).size();
		if (guardsNear >= 22) {
			return;
		}

		net.minecraft.util.math.random.Random rand = world.getRandom();
		int spawnedThisCycle = 0;
		for (int attempt = 0; attempt < 12 && spawnedThisCycle < 2 && guardsNear < 22; attempt++) {
			double angle = rand.nextDouble() * (Math.PI * 2.0D);
			double dist = 16.0D + rand.nextDouble() * 48.0D;
			int sx = (int) Math.floor(player.getX() + Math.cos(angle) * dist);
			int sz = (int) Math.floor(player.getZ() + Math.sin(angle) * dist);
			int dx = sx - anchor.centerX();
			int dz = sz - anchor.centerZ();

			if (Math.abs(dx) <= 38 && dz >= -28 && dz <= 20) {
				continue;
			}
			// Mantener dentro del perímetro interior utilizable de la propiedad
			if (Math.abs(dx) > 154 || Math.abs(dz) > 154) {
				continue;
			}

			boolean inBuilding = (Math.abs(dx) <= 52 && Math.abs(dz) <= 34)
					|| (Math.abs(dx) >= 53 && Math.abs(dx) <= 108 && Math.abs(dz) <= 24);
			int sy = anchor.baseY() + ((inBuilding && rand.nextBoolean()) ? 9 : 1);
			BlockPos candidate = new BlockPos(sx, sy, sz);

			if (!world.isChunkLoaded(candidate) || !CasaBlancaStructure.isPosInCasaBlanca(world, candidate)) {
				continue;
			}
			if (!world.getBlockState(candidate.down()).isSolidBlock(world, candidate.down())) {
				continue;
			}
			if (!world.getBlockState(candidate).getCollisionShape(world, candidate).isEmpty()
					|| !world.getFluidState(candidate).isEmpty()
					|| !world.getBlockState(candidate.up()).getCollisionShape(world, candidate.up()).isEmpty()
					|| !world.getFluidState(candidate.up()).isEmpty()) {
				continue;
			}

			if (world.getEntitiesByClass(WhiteHouseGuardEntity.class, new Box(candidate).expand(8.0D), e -> e.isAlive()).size() >= 2) {
				continue;
			}
			if (world.getEntitiesByClass(WhiteHouseGuardEntity.class, new Box(candidate).expand(28.0D), e -> e.isAlive()).size() >= 13) {
				continue;
			}
			boolean tooCloseToPlayer = false;
			for (ServerPlayerEntity p : world.getPlayers()) {
				if (!p.isSpectator() && p.squaredDistanceTo(sx + 0.5D, sy, sz + 0.5D) < 16.0D * 16.0D) {
					tooCloseToPlayer = true;
					break;
				}
			}
			if (tooCloseToPlayer) {
				continue;
			}

			int roll = rand.nextInt(100);
			EntityType<WhiteHouseGuardEntity> guardType;
			if (roll < 44) {
				guardType = ModEntities.WHITE_HOUSE_GUARD_PISTOL;
			} else if (roll < 84) {
				guardType = ModEntities.WHITE_HOUSE_GUARD_RIFLE;
			} else {
				guardType = ModEntities.WHITE_HOUSE_GUARD_BAZOOKA;
			}

			WhiteHouseGuardEntity guard = guardType.create(world, SpawnReason.NATURAL);
			if (guard != null) {
				guard.refreshPositionAndAngles(sx + 0.5D, sy, sz + 0.5D, rand.nextFloat() * 360.0F, 0.0F);
				world.spawnEntity(guard);
				spawnedThisCycle++;
				guardsNear++;
			}
		}
	}

	private static boolean isAllowedInCasaBlanca(net.minecraft.entity.Entity entity) {
		return isProtectedModBoss(entity)
				|| entity instanceof PibbleEntity
				|| entity instanceof ValiiUwuEntity
				|| entity instanceof WhiteHouseGuardEntity
				|| CharlieEpsteinSummonHelper.isEpsteinSummon(entity);
	}

	private static void maintainPalacioNacionalPatrols(
			ServerWorld world,
			ServerPlayerEntity player,
			PalacioNacionalStructure.PalaceAnchor anchor
	) {
		if (world.getDifficulty() == Difficulty.PEACEFUL
				|| ActiveBossTracker.isPlayerProtectedByBossCinematic(world, player.getBlockPos())
				|| pruebano1.modid.world.PalacioNacionalHordeManager.isEncounterActive()) {
			return;
		}

		int mobsNear = world.getEntitiesByClass(
				PalacioNacionalMobEntity.class,
				new Box(player.getBlockPos()).expand(115.0D),
				LivingEntity::isAlive
		).size();
		if (mobsNear >= 24) {
			return;
		}

		boolean amloActive = ActiveBossTracker.hasServerBoss(
				world,
				pruebano1.modid.entity.AmloEntity.class,
				new BlockPos(anchor.centerX(), anchor.baseY() + 1, anchor.centerZ() + PalacioNacionalPiece.MINI_BOSS_SPAWN_REL_Z),
				95.0D,
				pruebano1.modid.entity.AmloEntity::isAlive
		);

		net.minecraft.util.math.random.Random rand = world.getRandom();
		int spawnedThisCycle = 0;
		for (int attempt = 0; attempt < 14 && spawnedThisCycle < 2 && mobsNear < 24; attempt++) {
			double angle = rand.nextDouble() * (Math.PI * 2.0D);
			double dist = 16.0D + rand.nextDouble() * 50.0D;
			int sx = (int) Math.floor(player.getX() + Math.cos(angle) * dist);
			int sz = (int) Math.floor(player.getZ() + Math.sin(angle) * dist);
			int dx = sx - anchor.centerX();
			int dz = sz - anchor.centerZ();

			if (Math.abs(dx) > 168 || dz < -154 || dz > 168) {
				continue;
			}
			if (Math.abs(dx) <= 49 && dz >= -126 && dz <= -42) {
				continue;
			}
			int dStatZ = dz - PalacioNacionalPiece.MINI_BOSS_SPAWN_REL_Z;
			if (amloActive && (dx * dx + dStatZ * dStatZ) <= 28 * 28) {
				continue;
			}

			boolean inWingBuilding = Math.abs(dx) >= 51 && Math.abs(dx) <= 114 && dz >= -154 && dz <= -18;
			boolean inNorthSouthPalaceHall = Math.abs(dx) <= 50 && ((dz >= -154 && dz <= -127) || (dz >= -41 && dz <= -18));
			int targetRelY = 1;
			if (inWingBuilding) {
				int floorIdx = rand.nextInt(3);
				targetRelY = switch (floorIdx) {
					case 0 -> 1;
					case 1 -> 11;
					default -> 21;
				};
			} else if (inNorthSouthPalaceHall) {
				targetRelY = rand.nextBoolean() ? 11 : 1;
			}

			BlockPos candidate = null;
			for (int dy : new int[]{0, 1, -1}) {
				BlockPos test = new BlockPos(sx, anchor.baseY() + targetRelY + dy, sz);
				if (!world.isChunkLoaded(test) || !PalacioNacionalStructure.isPosInPalacioNacional(world, test)) {
					continue;
				}
				if (world.getBlockState(test.down()).isSolidBlock(world, test.down())
						&& world.getBlockState(test).getCollisionShape(world, test).isEmpty()
						&& world.getFluidState(test).isEmpty()
						&& world.getBlockState(test.up()).getCollisionShape(world, test.up()).isEmpty()
						&& world.getFluidState(test.up()).isEmpty()) {
					candidate = test;
					break;
				}
			}
			if (candidate == null) {
				continue;
			}

			if (world.getEntitiesByClass(PalacioNacionalMobEntity.class, new Box(candidate).expand(8.0D), LivingEntity::isAlive).size() >= 2) {
				continue;
			}
			if (world.getEntitiesByClass(PalacioNacionalMobEntity.class, new Box(candidate).expand(30.0D), LivingEntity::isAlive).size() >= 14) {
				continue;
			}
			boolean tooCloseToPlayer = false;
			for (ServerPlayerEntity p : world.getPlayers()) {
				if (!p.isSpectator() && p.squaredDistanceTo(sx + 0.5D, candidate.getY(), sz + 0.5D) < 16.0D * 16.0D) {
					tooCloseToPlayer = true;
					break;
				}
			}
			if (tooCloseToPlayer) {
				continue;
			}

			int roll = rand.nextInt(100);
			EntityType<PalacioNacionalMobEntity> mobType;
			if (roll < 32) {
				mobType = ModEntities.PALACIO_ABANDERADO;
			} else if (roll < 58) {
				mobType = ModEntities.PALACIO_SERVIDOR_NACION;
			} else if (roll < 80) {
				mobType = ModEntities.PALACIO_VOCERO_MANANERA;
			} else {
				mobType = ModEntities.PALACIO_GRANADERO;
			}

			PalacioNacionalMobEntity mob = mobType.create(world, SpawnReason.NATURAL);
			if (mob != null) {
				mob.refreshPositionAndAngles(sx + 0.5D, candidate.getY(), sz + 0.5D, rand.nextFloat() * 360.0F, 0.0F);
				world.spawnEntity(mob);
				spawnedThisCycle++;
				mobsNear++;
			}
		}
	}

	private static boolean isAllowedInPalacioNacional(net.minecraft.entity.Entity entity) {
		if (isProtectedModBoss(entity)
				|| entity instanceof PibbleEntity
				|| entity instanceof ValiiUwuEntity
				|| entity instanceof PalacioNacionalMobEntity
				|| CharlieEpsteinSummonHelper.isEpsteinSummon(entity)
				|| entity.getCommandTags().contains(pruebano1.modid.entity.ClaudiaSheinbaumEntity.CLAUDIA_SUMMON_TAG)) {
			return true;
		}
		if (entity.hasPassengers() || (entity instanceof TameableEntity tameable && tameable.isTamed())) {
			return true;
		}
		Identifier typeId = Registries.ENTITY_TYPE.getId(entity.getType());
		if (!MOD_ID.equals(typeId.getNamespace())) {
			return false;
		}
		// Evitar que guardias exclusivos de otras dungeons spawneen aquí por error
		return !(entity instanceof WhiteHouseGuardEntity);
	}

	private static void ensureAllLoadedDungeonWaystones(
			ServerWorld overworld,
			CasaJoseTorresStructure.HouseAnchor joseAnchor,
			CasaBlancaStructure.WhiteHouseAnchor whiteHouseAnchor,
			PalacioNacionalStructure.PalaceAnchor palacioAnchor,
			CisternaStructure.CisternaAnchor cisternaAnchor
	) {
		if (overworld == null) {
			return;
		}
		if (joseAnchor != null) {
			ensureCasaJoseWaystone(overworld, joseAnchor);
		}
		if (whiteHouseAnchor != null) {
			ensureCasaBlancaWaystone(overworld, whiteHouseAnchor);
		}
		if (palacioAnchor != null) {
			ensurePalacioWaystone(overworld, palacioAnchor);
		}
		if (cisternaAnchor != null) {
			ensureCisternaWaystones(overworld, cisternaAnchor);
		}
	}

	public static void ensureCasaJoseWaystone(ServerWorld overworld, CasaJoseTorresStructure.HouseAnchor anchor) {
		ensureDungeonWaystoneIfLoaded(
				overworld,
				new BlockPos(anchor.centerX() + 10, anchor.baseY() + 1, anchor.centerZ() + 150),
				Direction.SOUTH,
				"Casa de José Torres - Entrada"
		);
	}

	public static void ensureCasaBlancaWaystone(ServerWorld overworld, CasaBlancaStructure.WhiteHouseAnchor anchor) {
		ensureDungeonWaystoneIfLoaded(
				overworld,
				new BlockPos(anchor.centerX() - 10, anchor.baseY() + 1, anchor.centerZ() + 156),
				Direction.SOUTH,
				"La Casa Blanca - Entrada"
		);
	}

	public static void ensurePalacioWaystone(ServerWorld overworld, PalacioNacionalStructure.PalaceAnchor anchor) {
		ensureDungeonWaystoneIfLoaded(
				overworld,
				new BlockPos(anchor.centerX() + 10, anchor.baseY() + 1, anchor.centerZ() + 162),
				Direction.SOUTH,
				"Palacio Nacional - Entrada"
		);
	}

	public static void ensureCisternaWaystones(ServerWorld overworld, CisternaStructure.CisternaAnchor anchor) {
		ensureDungeonWaystoneIfLoaded(
				overworld,
				anchor.entranceWaystonePos(),
				Direction.EAST,
				"La Cisterna - Entrada"
		);
		ensureDungeonWaystoneIfLoaded(
				overworld,
				anchor.preWaterWaystonePos(),
				anchor.preWaterWaystoneFacing(),
				"La Cisterna - Antes del Agua"
		);
	}

	private static void ensureDungeonWaystoneIfLoaded(ServerWorld overworld, BlockPos pos, Direction facing, String name) {
		if (overworld == null || pos == null || !isWorldChunkReady(overworld, pos.getX() >> 4, pos.getZ() >> 4)) {
			return;
		}
		if (PLACED_DUNGEON_WAYSTONES.contains(pos)
				&& pruebano1.modid.compat.WaystonesIntegration.isWaystoneBlock(overworld.getBlockState(pos).getBlock())) {
			return;
		}
		if (pruebano1.modid.compat.WaystonesIntegration.ensureSafeZoneEntranceWaystone(overworld, pos, facing, name)) {
			PLACED_DUNGEON_WAYSTONES.add(pos);
		}
	}

	private static boolean isAllowedInCisterna(net.minecraft.entity.Entity entity) {
		if (isProtectedModBoss(entity)
				|| entity instanceof PibbleEntity
				|| entity instanceof ValiiUwuEntity
				|| entity instanceof CisternaHoodedEntity
				|| entity instanceof BetitoEntity
				|| CharlieEpsteinSummonHelper.isEpsteinSummon(entity)) {
			return true;
		}
		if (entity.hasPassengers() || (entity instanceof TameableEntity tameable && tameable.isTamed())) {
			return true;
		}
		Identifier typeId = Registries.ENTITY_TYPE.getId(entity.getType());
		if (!MOD_ID.equals(typeId.getNamespace())) {
			return false;
		}
		return !(entity instanceof WhiteHouseGuardEntity);
	}

	private static boolean isAllowedInAntiLonTerryDungeon(net.minecraft.entity.Entity entity) {
		return isProtectedModBoss(entity)
				|| entity instanceof PibbleEntity
				|| entity instanceof ValiiUwuEntity
				|| entity instanceof pruebano1.modid.entity.RoqueEntity
				|| entity instanceof pruebano1.modid.entity.ZioxEntity
				|| entity instanceof pruebano1.modid.entity.ChurrumaisEntity
				|| entity instanceof pruebano1.modid.entity.CharlieKirkAllyEntity
				|| entity instanceof pruebano1.modid.entity.AmloAllyEntity
				|| entity instanceof pruebano1.modid.entity.TonyFase3Entity
				|| entity instanceof pruebano1.modid.entity.ChapitoEntity
				|| entity instanceof pruebano1.modid.entity.WhiteHousePrisonerEntity
				|| entity instanceof pruebano1.modid.entity.EndWhaleEntity
				|| entity.hasPassengers()
				|| (entity instanceof TameableEntity tameable && tameable.isTamed());
	}

	private static boolean isProtectedModBoss(net.minecraft.entity.Entity entity) {
		return entity instanceof CharlieKirkEntity
				|| entity instanceof DonaldTrumpEntity
				|| entity instanceof JoseTorresEntity
				|| entity instanceof JefriPensteinEntity
				|| entity instanceof PiDidiEntity
				|| entity instanceof DamaDelAbismoEntity
				|| entity instanceof NinaFubolitaEntity
				|| entity instanceof pruebano1.modid.entity.AmloEntity
				|| entity instanceof pruebano1.modid.entity.ClaudiaSheinbaumEntity
				|| entity instanceof pruebano1.modid.entity.AntiLonTerryEntity;
	}

	private static boolean isIsraelitaVillageHouseChest(
			net.minecraft.registry.RegistryKey<net.minecraft.loot.LootTable> key
	) {
		return LootTables.VILLAGE_PLAINS_CHEST.equals(key)
				|| LootTables.VILLAGE_DESERT_HOUSE_CHEST.equals(key)
				|| LootTables.VILLAGE_SAVANNA_HOUSE_CHEST.equals(key)
				|| LootTables.VILLAGE_SNOWY_HOUSE_CHEST.equals(key)
				|| LootTables.VILLAGE_TAIGA_HOUSE_CHEST.equals(key);
	}

	private static void appendWorldChestTonyCoinPool(
			Identifier tableId,
			net.minecraft.loot.LootTable.Builder tableBuilder
	) {
		if (MOD_ID.equals(tableId.getNamespace())) {
			return;
		}
		String path = tableId.getPath();
		if (!path.startsWith("chests/")) {
			return;
		}
		if (path.endsWith("_dispenser")
				|| path.endsWith("_pot")
				|| path.equals("chests/trial_chambers/reward_common")
				|| path.equals("chests/trial_chambers/reward_rare")
				|| path.equals("chests/trial_chambers/reward_unique")
				|| path.equals("chests/trial_chambers/reward_ominous_common")
				|| path.equals("chests/trial_chambers/reward_ominous_rare")
				|| path.equals("chests/trial_chambers/reward_ominous_unique")) {
			return;
		}

		float chance;
		int minCount;
		int maxCount;
		if (path.startsWith("chests/village/")
				|| path.equals("chests/igloo_chest")
				|| path.equals("chests/spawn_bonus_chest")
				|| path.equals("chests/shipwreck_supply")
				|| path.equals("chests/shipwreck_map")
				|| path.equals("chests/trial_chambers/entrance")
				|| path.equals("chests/trial_chambers/supply")) {
			chance = 0.10F;
			minCount = 1;
			maxCount = 1;
		} else if (path.equals("chests/bastion_treasure")
				|| path.equals("chests/ancient_city")
				|| path.equals("chests/end_city_treasure")
				|| path.equals("chests/trial_chambers/reward_ominous")) {
			chance = 0.45F;
			minCount = 2;
			maxCount = 4;
		} else if (path.startsWith("chests/bastion_")
				|| path.equals("chests/nether_bridge")
				|| path.startsWith("chests/stronghold_")
				|| path.equals("chests/woodland_mansion")
				|| path.equals("chests/buried_treasure")
				|| path.equals("chests/ancient_city_ice_box")
				|| path.equals("chests/trial_chambers/reward")) {
			chance = 0.32F;
			minCount = 1;
			maxCount = 3;
		} else {
			chance = 0.20F;
			minCount = 1;
			maxCount = 2;
		}

		net.minecraft.loot.provider.number.LootNumberProvider countProvider = (minCount == maxCount)
				? ConstantLootNumberProvider.create(minCount)
				: UniformLootNumberProvider.create(minCount, maxCount);
		LootPool.Builder tonyCoinPool = LootPool.builder()
				.rolls(ConstantLootNumberProvider.create(1.0F))
				.conditionally(RandomChanceLootCondition.builder(chance))
				.with(ItemEntry.builder(ModItem.TONY_COIN)
						.apply(SetCountLootFunction.builder(countProvider)));
		tableBuilder.pool(tonyCoinPool);
	}

	private static void appendUndergroundChestStoneHeartPool(
			net.minecraft.registry.RegistryKey<net.minecraft.loot.LootTable> key,
			net.minecraft.loot.LootTable.Builder tableBuilder
	) {
		float chance;
		Identifier id = key.getValue();
		if (LootTables.SIMPLE_DUNGEON_CHEST.equals(key)) {
			chance = 0.28F;
		} else if (LootTables.ABANDONED_MINESHAFT_CHEST.equals(key)) {
			chance = 0.26F;
		} else if (LootTables.ANCIENT_CITY_CHEST.equals(key)
				|| LootTables.ANCIENT_CITY_ICE_BOX_CHEST.equals(key)) {
			chance = 0.25F;
		} else if (LootTables.BURIED_TREASURE_CHEST.equals(key)) {
			chance = 0.24F;
		} else if (LootTables.STRONGHOLD_CORRIDOR_CHEST.equals(key)
				|| LootTables.STRONGHOLD_CROSSING_CHEST.equals(key)
				|| LootTables.STRONGHOLD_LIBRARY_CHEST.equals(key)
				|| (MOD_ID.equals(id.getNamespace())
						&& ("chests/cisterna".equals(id.getPath()) || "chests/cisterna_abyss".equals(id.getPath())))) {
			chance = 0.22F;
		} else if (LootTables.IGLOO_CHEST_CHEST.equals(key)) {
			chance = 0.20F;
		} else if (LootTables.TRIAL_CHAMBERS_ENTRANCE_CHEST.equals(key)
				|| LootTables.TRIAL_CHAMBERS_CORRIDOR_CHEST.equals(key)
				|| LootTables.TRIAL_CHAMBERS_INTERSECTION_CHEST.equals(key)
				|| LootTables.TRIAL_CHAMBERS_INTERSECTION_BARREL_CHEST.equals(key)
				|| LootTables.TRIAL_CHAMBERS_SUPPLY_CHEST.equals(key)
				|| LootTables.TRIAL_CHAMBERS_REWARD_CHEST.equals(key)
				|| LootTables.TRIAL_CHAMBERS_REWARD_OMINOUS_CHEST.equals(key)) {
			chance = 0.18F;
		} else {
			return;
		}

		LootPool.Builder heartPool = LootPool.builder()
				.rolls(ConstantLootNumberProvider.create(1.0F))
				.conditionally(RandomChanceLootCondition.builder(chance))
				.with(ItemEntry.builder(ModItem.CORAZON_DE_PIEDRA)
						.apply(SetCountLootFunction.builder(ConstantLootNumberProvider.create(1.0F))));
		tableBuilder.pool(heartPool);
	}

	private static boolean hasVanillaLootTable(LootableContainerBlockEntity container) {
		return container.getLootTable() != null
				&& "minecraft".equals(container.getLootTable().getValue().getNamespace());
	}

	public static boolean isPosInAnyModDungeon(ServerWorld world, BlockPos pos) {
		if (world.getRegistryKey() != World.OVERWORLD) {
			return false;
		}
		return IslaPensteinStructure.isPosOnIsland(world, pos)
				|| CasaJoseTorresStructure.isPosInCasaJoseTorres(world, pos)
				|| CasaBlancaStructure.isPosInCasaBlanca(world, pos)
				|| PalacioNacionalStructure.isPosInPalacioNacional(world, pos)
				|| CisternaStructure.isPosInCisterna(world, pos)
				|| pruebano1.modid.world.DrafteaCasinoManager.isProtectedBlock(world, pos);
	}

	private static void clearVanillaLootContainer(ServerWorld world, BlockPos pos, LootableContainerBlockEntity container) {
		container.setLootTable(null, 0L);
		container.clear();
		world.setBlockState(pos, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.SKIP_DROPS);
	}

	private static boolean isWorldChunkReady(ServerWorld world, int chunkX, int chunkZ) {
		return world != null && world.getChunkManager().getWorldChunk(chunkX, chunkZ) != null;
	}

	private static void purgeVanillaLootContainersInDungeonChunk(ServerWorld world, WorldChunk chunk) {
		if (world.getRegistryKey() != World.OVERWORLD || chunk.getBlockEntities().isEmpty()) {
			return;
		}
		boolean hasVanillaLoot = false;
		boolean hasNullTableContainer = false;
		for (BlockEntity be : chunk.getBlockEntities().values()) {
			if (be instanceof LootableContainerBlockEntity container) {
				if (hasVanillaLootTable(container)) {
					hasVanillaLoot = true;
					break;
				}
				if ((container.getCachedState().isOf(Blocks.CHEST)
						|| container.getCachedState().isOf(Blocks.TRAPPED_CHEST)
						|| container.getCachedState().isOf(Blocks.BARREL))
						&& container.getLootTable() == null) {
					hasNullTableContainer = true;
				}
			}
		}
		if (!hasVanillaLoot && !hasNullTableContainer) {
			return;
		}
		ChunkPos chunkPos = chunk.getPos();
		if (!hasVanillaLoot) {
			long seed = world.getSeed();
			boolean nearDungeon = CasaJoseTorresStructure.mayChunkTouchDungeon(seed, chunkPos.x, chunkPos.z)
					|| CasaBlancaStructure.mayChunkTouchDungeon(seed, chunkPos.x, chunkPos.z)
					|| PalacioNacionalStructure.mayChunkTouchDungeon(seed, chunkPos.x, chunkPos.z)
					|| CisternaStructure.mayChunkTouchDungeon(seed, chunkPos.x, chunkPos.z);
			if (!nearDungeon) {
				return;
			}
		}
		long packed = chunkPos.toLong();
		if (QUEUED_OVERWORLD_CHUNK_LOOT_CHECKS.add(packed)) {
			PENDING_OVERWORLD_CHUNK_LOOT_CHECKS.offer(
					new PendingChunkLootCheck(chunkPos.x, chunkPos.z, new WeakReference<>(chunk))
			);
		}
	}

	private static void processPendingChunkLootChecks(MinecraftServer server) {
		if (PENDING_OVERWORLD_CHUNK_LOOT_CHECKS.isEmpty()) {
			return;
		}
		ServerWorld overworld = server.getOverworld();
		CasaJoseTorresStructure.HouseAnchor joseAnchor = null;
		CasaJoseTorresWorldState joseState = null;
		CasaBlancaStructure.WhiteHouseAnchor blancaAnchor = null;
		CasaBlancaWorldState blancaState = null;
		PalacioNacionalStructure.PalaceAnchor palacioAnchor = null;
		PalacioNacionalWorldState palacioState = null;
		CisternaStructure.CisternaAnchor cisternaAnchor = null;
		CisternaWorldState cisternaState = null;
		int processed = 0;
		while (processed < 3) {
			PendingChunkLootCheck entry = PENDING_OVERWORLD_CHUNK_LOOT_CHECKS.poll();
			if (entry == null) {
				break;
			}
			QUEUED_OVERWORLD_CHUNK_LOOT_CHECKS.remove(ChunkPos.toLong(entry.chunkX(), entry.chunkZ()));
			processed++;
			WorldChunk chunk = entry.chunkRef().get();
			if (overworld == null || chunk == null || !overworld.isChunkLoaded(entry.chunkX(), entry.chunkZ())) {
				continue;
			}
			var blockEntities = chunk.getBlockEntities();
			if (blockEntities.isEmpty()) {
				continue;
			}
			List<LootableContainerBlockEntity> candidates = null;
			for (BlockEntity be : blockEntities.values()) {
				if (be instanceof LootableContainerBlockEntity container) {
					if (candidates == null) {
						candidates = new ArrayList<>(4);
					}
					candidates.add(container);
				}
			}
			if (candidates == null) {
				continue;
			}
			boolean chunkReady = isWorldChunkReady(overworld, entry.chunkX(), entry.chunkZ());
			for (LootableContainerBlockEntity container : candidates) {
				{
					if (hasVanillaLootTable(container)) {
						BlockPos bePos = container.getPos().toImmutable();
						if (isPosInAnyModDungeon(overworld, bePos)) {
							if (chunkReady) {
								clearVanillaLootContainer(overworld, bePos, container);
							} else {
								container.setLootTable(null, 0L);
								container.clear();
								chunk.setBlockState(bePos, Blocks.AIR.getDefaultState(), false);
								chunk.removeBlockEntity(bePos);
								overworld.getChunkManager().markForUpdate(bePos);
							}
						}
					} else if ((container.getCachedState().isOf(Blocks.CHEST)
							|| container.getCachedState().isOf(Blocks.TRAPPED_CHEST)
							|| container.getCachedState().isOf(Blocks.BARREL))
							&& container.getLootTable() == null) {
						if (container.getCachedState().isOf(Blocks.CHEST)) {
							if (joseAnchor == null) {
								joseAnchor = CasaJoseTorresStructure.getOrResolveUniqueAnchor(overworld);
								if (joseAnchor != null) {
									joseState = CasaJoseTorresWorldState.get(overworld);
								}
							}
							if (joseAnchor != null
									&& joseState != null
									&& Math.abs(entry.chunkX() - joseAnchor.startChunkX()) <= CasaJoseTorresStructure.CHUNK_RADIUS
									&& Math.abs(entry.chunkZ() - joseAnchor.startChunkZ()) <= CasaJoseTorresStructure.CHUNK_RADIUS) {
								CasaJoseTorresCustomEdits.stockChestInLoadedChunkIfNeeded(
										overworld,
										chunk,
										joseAnchor,
										joseState,
										container.getPos(),
										container
								);
							}
						}
						if (blancaAnchor == null) {
							blancaAnchor = CasaBlancaStructure.getOrResolveUniqueAnchor(overworld);
							if (blancaAnchor != null) {
								blancaState = CasaBlancaWorldState.get(overworld);
							}
						}
						if (blancaAnchor != null
								&& blancaState != null
								&& Math.abs(entry.chunkX() - blancaAnchor.startChunkX()) <= CasaBlancaStructure.CHUNK_RADIUS
								&& Math.abs(entry.chunkZ() - blancaAnchor.startChunkZ()) <= CasaBlancaStructure.CHUNK_RADIUS) {
							CasaBlancaCustomEdits.stockChestInLoadedChunkIfNeeded(
									overworld,
									chunk,
									blancaAnchor,
									blancaState,
									container.getPos(),
									container
							);
						}
						if (palacioAnchor == null) {
							palacioAnchor = PalacioNacionalStructure.getOrResolveUniqueAnchor(overworld);
							if (palacioAnchor != null) {
								palacioState = PalacioNacionalWorldState.get(overworld);
							}
						}
						if (palacioAnchor != null
								&& palacioState != null
								&& Math.abs(entry.chunkX() - palacioAnchor.startChunkX()) <= PalacioNacionalStructure.CHUNK_RADIUS
								&& Math.abs(entry.chunkZ() - palacioAnchor.startChunkZ()) <= PalacioNacionalStructure.CHUNK_RADIUS) {
							PalacioNacionalCustomEdits.stockChestInLoadedChunkIfNeeded(
									overworld,
									chunk,
									palacioAnchor,
									palacioState,
									container.getPos(),
									container
							);
						}
						if (cisternaAnchor == null) {
							cisternaAnchor = CisternaStructure.getOrResolveUniqueAnchor(overworld);
							if (cisternaAnchor != null) {
								cisternaState = CisternaWorldState.get(overworld);
							}
						}
						if (cisternaAnchor != null
								&& cisternaState != null
								&& Math.abs(entry.chunkX() - cisternaAnchor.startChunkX()) <= CisternaStructure.CHUNK_RADIUS
								&& Math.abs(entry.chunkZ() - cisternaAnchor.startChunkZ()) <= CisternaStructure.CHUNK_RADIUS) {
							CisternaCustomEdits.stockChestInLoadedChunkIfNeeded(
									overworld,
									chunk,
									cisternaAnchor,
									cisternaState,
									container.getPos(),
									container
							);
						}
					}
				}
			}
		}
	}

	private static void clearAllServerCaches(net.minecraft.server.MinecraftServer server) {
		PENDING_OVERWORLD_CHUNK_LOOT_CHECKS.clear();
		QUEUED_OVERWORLD_CHUNK_LOOT_CHECKS.clear();
		PLAYERS_IN_ISLA_PENSTEIN.clear();
		PLAYERS_IN_CASA_JOSE_TORRES.clear();
		PLAYERS_IN_CASA_BLANCA.clear();
		PLAYERS_IN_PALACIO_NACIONAL.clear();
		PLAYERS_IN_CISTERNA.clear();
		PLACED_DUNGEON_WAYSTONES.clear();
		VALIDATED_ISLAND_CENTERS.clear();
		INVALID_ISLAND_CENTERS.clear();
		LAST_SALARIO_IMPERIAL_PULSE_TICK.clear();
		islandTitleCheckTimer = 0;
		heavyMaintenanceCycle = 0;
		pruebano1.modid.world.IslaPensteinStructure.clearCaches();
		pruebano1.modid.world.IslaPensteinWorldState.clearCache();
		pruebano1.modid.world.CasaJoseTorresStructure.clearCaches();
		pruebano1.modid.world.CasaBlancaStructure.clearCaches();
		pruebano1.modid.world.PalacioNacionalStructure.clearCaches();
		pruebano1.modid.world.CisternaStructure.clearCaches();
		pruebano1.modid.world.CisternaWorldState.clearCache();
		if (server != null) {
			pruebano1.modid.world.DrafteaCasinoManager.clearServerCaches(server);
			pruebano1.modid.world.LobbyTowerManager.clearServerCaches(server);
		}
		pruebano1.modid.world.CisternaHordeManager.clearServerCaches();
		pruebano1.modid.world.CisternaForestHordeManager.clearServerCaches();
		pruebano1.modid.world.CasaJoseTorresHordeManager.clearServerCaches();
		pruebano1.modid.world.CasaBlancaHordeManager.clearServerCaches();
		pruebano1.modid.world.PalacioNacionalHordeManager.clearServerCaches();
		pruebano1.modid.entity.TearGasProjectileEntity.clearServerCaches();
		pruebano1.modid.world.PibbleManager.clearServerCaches();
		pruebano1.modid.world.ValiiUwuManager.clearServerCaches();
		pruebano1.modid.world.DownedStateManager.clearServerCaches();
		pruebano1.modid.world.ElectrificationManager.clearServerCaches();
		pruebano1.modid.world.CasinoPrankManager.clearServerCaches();
		pruebano1.modid.world.MarijuanaFoodBoostManager.clearAll();
		pruebano1.modid.world.NpcAmbientTipsManager.clearAll();
		pruebano1.modid.world.DeathRespawnLockManager.clearAll();
		pruebano1.modid.entity.ActiveBossTracker.clearServer();
		pruebano1.modid.world.AntiGlitchWaveManager.reset();
		pruebano1.modid.world.AllyProgressionManager.clearServerCaches();
		pruebano1.modid.world.ModAdvancements.clearServerCaches();
		pruebano1.modid.world.EncyclopediaBuffManager.clearServerCaches();
		pruebano1.modid.world.ArmandoElOrdenManager.clearServerCaches();
		pruebano1.modid.world.NocheRedsManager.clearServerCaches();
		pruebano1.modid.world.DesarmandoElDesordenManager.clearServerCaches();
		pruebano1.modid.world.StoryActInterludeManager.clearServerCaches();
		AntiLonTerryDungeonManager.clearServerCaches();
		pruebano1.modid.entity.AntiLonTerryEntity.clearServerCaches();
		pruebano1.modid.world.VoidSkyRescueManager.clearAll();
		AstralitaSpikeChargeManager.clearServerCaches();
		DailyMissionManager.clearServerCaches();
		pruebano1.modid.world.DrafteaCasinoProtection.clearServerCaches();
		pruebano1.modid.world.WorldDayDifficultyManager.clearServerCaches();
		pruebano1.modid.entity.CisternaHoodedEntity.clearServerCaches();
		pruebano1.modid.item.AnoritaSwordItem.clearServerCaches();
		pruebano1.modid.item.AstralitaCromicaSwordItem.clearServerCaches();
		pruebano1.modid.item.AstralitaCromicaToolHelper.clearServerCaches();
		pruebano1.modid.item.AstralitaCromicaAxeItem.clearServerCaches();
		pruebano1.modid.item.CorazonDePiedraItem.clearServerCaches();
		pruebano1.modid.item.DungeonBowItem.clearServerCaches();
		pruebano1.modid.world.VillageEnhancementFeature.clearServerCaches();
		StoryDialogueManager.clearServerCaches();
		StoryNpcManager.clearServerCaches();
		pruebano1.modid.world.EndWhaleSpawnManager.clearServerCaches();
		pruebano1.modid.world.DungeonMobWorldSpawnManager.clearServerCaches();
		pruebano1.modid.world.BlockConnectionUpdater.clearServerCaches();
		pruebano1.modid.world.AnoritaCraftLockHelper.clearServerCaches();
		IslaPensteinCustomEdits.unloadMemoryCache();
		pruebano1.modid.world.LobbyTowerCustomEdits.unloadMemoryCache();
		pruebano1.modid.world.DrafteaCasinoCustomEdits.unloadMemoryCache();
		CasaJoseTorresCustomEdits.unloadMemoryCache();
		CasaBlancaCustomEdits.unloadMemoryCache();
		PalacioNacionalCustomEdits.unloadMemoryCache();
		CisternaCustomEdits.unloadMemoryCache();
		pruebano1.modid.world.AntiLonTerryDungeonCustomEdits.unloadMemoryCache();
		pruebano1.modid.world.ModernEstablishmentCustomEdits.unloadMemoryCache();
		pruebano1.modid.world.MaziMilitaryBaseCustomEdits.unloadMemoryCache();
	}

	private static void refreshPassiveEffect(
			ServerPlayerEntity player,
			RegistryEntry<StatusEffect> effect,
			int duration,
			int amplifier,
			boolean showIcon,
			int refreshBelowTicks
	) {
		StatusEffectInstance cur = player.getStatusEffect(effect);
		if (cur == null || cur.getAmplifier() < amplifier || cur.getDuration() <= refreshBelowTicks) {
			player.addStatusEffect(new StatusEffectInstance(effect, duration, amplifier, true, false, showIcon));
		}
	}

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}
}
