package pruebano1.modid.world;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlocks;
import pruebano1.modid.ModItem;
import pruebano1.modid.entity.CharlieKirkEntity;
import pruebano1.modid.entity.DonaldTrumpEntity;
import pruebano1.modid.entity.FerOvillaEntity;
import pruebano1.modid.entity.JefriPensteinEntity;
import pruebano1.modid.entity.JoseTorresEntity;
import pruebano1.modid.entity.PiDidiEntity;
import pruebano1.modid.entity.PibbleEntity;
import pruebano1.modid.entity.TonyFase1Entity;
import pruebano1.modid.entity.TonyFase2Entity;
import pruebano1.modid.entity.TonyFase3Entity;
import pruebano1.modid.entity.ValentinaPrietaEntity;
import pruebano1.modid.entity.VitorJugoEntity;
import pruebano1.modid.entity.WhiteHouseGuardEntity;
import pruebano1.modid.entity.YostinBiberEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Resuelve qué elemento del códice está apuntando o sosteniendo el jugador al usar la Lupa.
 */
public final class LupaAnalysisHelper {

    public record AnalysisTarget(String entryId, String displayName, Vec3d effectPos) {
    }

    private static Map<Item, AnalysisEntryMeta> itemTargets;

    private record AnalysisEntryMeta(String entryId, String displayName) {
    }

    private LupaAnalysisHelper() {
    }

    private static Map<Item, AnalysisEntryMeta> getItemTargets() {
        if (itemTargets != null) {
            return itemTargets;
        }
        Map<Item, AnalysisEntryMeta> map = new HashMap<>();
        register(map, ModItem.LUPA, "lupa", "Lupa");
        register(map, ModItem.SCARLET_INGOT, "scarlet_ingot", "Lingote de Escarlata");
        register(map, ModBlocks.SCARLET_ORE.asItem(), "scarlet_ore", "Mena de Escarlata");
        register(map, ModBlocks.DEEPSLATE_SCARLET_ORE.asItem(), "deepslate_scarlet_ore", "Mena de Escarlata de Pizarra");
        register(map, ModBlocks.SCARLET_BLOCK.asItem(), "scarlet_block", "Bloque de Escarlata");

        register(map, ModItem.SCARLET_SWORD, "scarlet_sword", "Espada de Escarlata");
        register(map, ModItem.SCARLET_PICKAXE, "scarlet_pickaxe", "Pico de Escarlata");
        register(map, ModItem.SCARLET_AXE, "scarlet_axe", "Hacha de Escarlata");
        register(map, ModItem.SCARLET_SHOVEL, "scarlet_shovel", "Pala de Escarlata");
        register(map, ModItem.SCARLET_HOE, "scarlet_hoe", "Azada de Escarlata");

        register(map, ModItem.SCARLET_HELMET, "scarlet_helmet", "Casco de Escarlata");
        register(map, ModItem.SCARLET_CHESTPLATE, "scarlet_chestplate", "Pechera de Escarlata");
        register(map, ModItem.SCARLET_LEGGINGS, "scarlet_leggings", "Pantalones de Escarlata");
        register(map, ModItem.SCARLET_BOOTS, "scarlet_boots", "Botas de Escarlata");
        register(map, ModItem.SCARTY, "scarty", "Scarty");

        register(map, ModItem.REFINED_SCARLET_INGOT, "refined_scarlet_ingot", "Lingote de Escarlata Refinada");
        register(map, ModBlocks.REFINED_SCARLET_BLOCK.asItem(), "refined_scarlet_block", "Bloque de Escarlata Refinada");
        register(map, ModItem.REFINED_SCARLET_UPGRADE_SMITHING_TEMPLATE, "refined_scarlet_upgrade_smithing_template", "Plantilla de Escarlata Refinada");
        register(map, ModItem.REFINED_SCARLET_SWORD, "refined_scarlet_sword", "Espada de Escarlata Refinada");
        register(map, ModItem.REFINED_SCARLET_PICKAXE, "refined_scarlet_pickaxe", "Pico de Escarlata Refinada");
        register(map, ModItem.REFINED_SCARLET_AXE, "refined_scarlet_axe", "Hacha de Escarlata Refinada");
        register(map, ModItem.REFINED_SCARLET_SHOVEL, "refined_scarlet_shovel", "Pala de Escarlata Refinada");
        register(map, ModItem.REFINED_SCARLET_HOE, "refined_scarlet_hoe", "Azada de Escarlata Refinada");
        register(map, ModItem.REFINED_SCARLET_HELMET, "refined_scarlet_helmet", "Casco de Escarlata Refinada");
        register(map, ModItem.REFINED_SCARLET_CHESTPLATE, "refined_scarlet_chestplate", "Pechera de Escarlata Refinada");
        register(map, ModItem.REFINED_SCARLET_LEGGINGS, "refined_scarlet_leggings", "Grebas de Escarlata Refinada");
        register(map, ModItem.REFINED_SCARLET_BOOTS, "refined_scarlet_boots", "Botas de Escarlata Refinada");

        register(map, ModItem.SCARLET_BRACELET, "scarlet_bracelet", "Brazalete de Escarlata");
        register(map, ModItem.GOLDEN_SCARLET_BRACELET, "golden_scarlet_bracelet", "Brazalete de Escarlata Dorado");
        register(map, ModItem.NAZITOTEM, "nazitotem", "Nazitotem");
        register(map, ModItem.ISRATOTEM, "isratotem", "Isratotem");
        register(map, ModItem.LONTOTEM, "lontotem", "Lontotem");

        register(map, ModBlocks.JEFRI_MAILBOX.asItem(), "jefri_mailbox", "Buzón de Jefri");
        register(map, ModBlocks.WHITE_HOUSE_MAILBOX.asItem(), "white_house_mailbox", "Buzón de la Casa Blanca");
        register(map, ModBlocks.PODCAST_CASSETTE.asItem(), "podcast_cassette", "Cassete de Podcast");
        register(map, ModBlocks.DRAFTEA.asItem(), "draftea", "Máquina Draftea");
        register(map, ModBlocks.DRAFTEA_LIGHT.asItem(), "draftea_light", "Luz Morada Draftea");
        register(map, ModBlocks.CASINO_LIGHT.asItem(), "casino_light", "Luz Animada de Casino");
        register(map, ModBlocks.CASINO_CHAIR.asItem(), "casino_chair", "Silla Negra de Casino");
        register(map, ModBlocks.MESA_DRAFTEA_DIAZ.asItem(), "draftea_tony_diaz", "Casino Draftea Tony Diaz");
        register(map, ModBlocks.RULETA_TODO_O_NADA.asItem(), "ruleta_todo_o_nada", "Ruleta de Todo o Nada");
        register(map, ModBlocks.DEATH_MURAL.asItem(), "death_mural", "Mural de Muertes");
        register(map, ModBlocks.DJ_TURNTABLE.asItem(), "draftea_tony_diaz", "Casino Draftea Tony Diaz");
        register(map, ModBlocks.DJ_MIXER.asItem(), "draftea_tony_diaz", "Casino Draftea Tony Diaz");
        register(map, ModBlocks.DJ_CONTROLLER.asItem(), "draftea_tony_diaz", "Casino Draftea Tony Diaz");
        for (Block decor : ModBlocks.CASINO_DECOR) {
            register(map, decor.asItem(), "draftea_tony_diaz", "Casino Draftea Tony Diaz");
        }

        register(map, ModItem.BANANA, "banana", "Banana");
        register(map, ModItem.MARIJUANA, "marijuana", "Marihuana");
        register(map, ModItem.SHOT_DE_YAKULT, "shot_de_yakult", "Shot de Yakult");
        register(map, ModItem.ANEXADOR, "anexador", "Anexador");
        register(map, ModItem.TOKEN_FORNAIT, "token_fornait", "Token Fornait");
        register(map, ModItem.MEGAFONO, "megafono", "Megáfono");
        register(map, ModItem.TOALLA_KOTEX, "toalla_kotex", "Toalla Kotex");
        register(map, ModItem.ARREST_WARRANT, "arrest_warrant", "Orden de Arresto");
        register(map, ModItem.TONY_COIN, "tony_coin", "Tony Coin");
        register(map, ModItem.JOSE_TORRES_ACCORDION, "jose_torres_accordion", "Acordeon de José Torres");
        register(map, ModItem.ICE_BALL, "ice_ball", "Bola de Hielo");
        register(map, ModItem.GUN_PERMIT, "gun_permit", "Permiso para portar armas");
        register(map, ModItem.GUARD_BULLET, "entity_white_house_guard_rifle", "Agente de Seguridad (Rifle de Asalto)");
        register(map, ModItem.GUARD_ROCKET, "entity_white_house_guard_bazooka", "Agente de Seguridad (Bazooka)");

        register(map, ModItem.PIBBLE_SPAWN_EGG, "entity_pibble", "Pibble");
        register(map, ModItem.JEFRI_PENSTEIN_SPAWN_EGG, "entity_jefri_penstein", "Jefri Penstein");
        register(map, ModItem.PI_DIDI_SPAWN_EGG, "entity_pi_didi", "Pi Didi");
        register(map, ModItem.YOSTIN_BIBER_SPAWN_EGG, "entity_yostin_biber", "Yostin Biber");
        register(map, ModItem.VITOR_JUGO_SPAWN_EGG, "entity_vitor_jugo", "Vitor Jugo");
        register(map, ModItem.FER_OVILLA_SPAWN_EGG, "entity_fer_ovilla", "Fer Ovilla");
        register(map, ModItem.VALENTINA_PRIETA_SPAWN_EGG, "entity_valentina_prieta", "Valentina Prieta");
        register(map, ModItem.JOSE_TORRES_SPAWN_EGG, "entity_jose_torres", "José Torres / Jhoseph towers");
        register(map, ModItem.CHARLIE_KIRK_SPAWN_EGG, "entity_charlie_kirk", "Charlie Kirk");
        register(map, ModItem.DONALD_TRUMP_SPAWN_EGG, "entity_donald_trump", "Donald Trump");
        register(map, ModItem.WHITE_HOUSE_GUARD_PISTOL_SPAWN_EGG, "entity_white_house_guard_pistol", "Agente de Seguridad (Pistola)");
        register(map, ModItem.WHITE_HOUSE_GUARD_RIFLE_SPAWN_EGG, "entity_white_house_guard_rifle", "Agente de Seguridad (Rifle de Asalto)");
        register(map, ModItem.WHITE_HOUSE_GUARD_BAZOOKA_SPAWN_EGG, "entity_white_house_guard_bazooka", "Agente de Seguridad (Bazooka)");
        register(map, ModItem.TONY_FASE1_SPAWN_EGG, "entity_tony_fase1", "Tony Fase 1");
        register(map, ModItem.TONY_FASE2_SPAWN_EGG, "entity_tony_fase2", "Tony Fase 2");
        register(map, ModItem.TONY_FASE3_SPAWN_EGG, "entity_tony_fase3", "Tony Fase 3");

        itemTargets = map;
        return itemTargets;
    }

    private static void register(Map<Item, AnalysisEntryMeta> map, Item item, String id, String name) {
        if (item != null) {
            map.put(item, new AnalysisEntryMeta(id, name));
        }
    }

    @Nullable
    public static AnalysisTarget resolveTarget(ServerWorld world, ServerPlayerEntity player) {
        double reach = 8.0D;
        Vec3d eyePos = player.getCameraPosVec(1.0F);
        Vec3d look = player.getRotationVec(1.0F);
        Vec3d maxEnd = eyePos.add(look.multiply(reach));

        BlockHitResult blockHit = world.raycast(new net.minecraft.world.RaycastContext(
                eyePos, maxEnd,
                net.minecraft.world.RaycastContext.ShapeType.OUTLINE,
                net.minecraft.world.RaycastContext.FluidHandling.NONE,
                player
        ));
        double blockDistSq = blockHit.getType() == HitResult.Type.BLOCK
                ? eyePos.squaredDistanceTo(blockHit.getPos())
                : (reach * reach);

        // 1. Buscar entidad viva, ítem en el suelo o cuadro en la línea de visión
        Box searchBox = player.getBoundingBox().stretch(look.multiply(reach)).expand(1.25D);
        Entity bestEntity = null;
        Vec3d bestHitPos = null;
        double bestDistSq = blockDistSq + 0.05D;

        for (Entity candidate : world.getOtherEntities(player, searchBox, e -> e.isAlive() && !e.isSpectator())) {
            Box box = candidate.getBoundingBox().expand(0.32D);
            Optional<Vec3d> hitOpt = box.raycast(eyePos, maxEnd);
            if (hitOpt.isPresent()) {
                double dSq = eyePos.squaredDistanceTo(hitOpt.get());
                if (dSq < bestDistSq && resolveEntityMeta(candidate) != null) {
                    bestDistSq = dSq;
                    bestEntity = candidate;
                    bestHitPos = hitOpt.get();
                }
            }
        }

        if (bestEntity != null) {
            AnalysisEntryMeta meta = resolveEntityMeta(bestEntity);
            if (meta != null) {
                return new AnalysisTarget(meta.entryId(), meta.displayName(), bestHitPos != null ? bestHitPos : bestEntity.getPos());
            }
        }

        // 2. Bloque apuntado (bloques del mod o terreno perteneciente a una estructura única)
        if (blockHit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = blockHit.getBlockPos();
            Block block = world.getBlockState(pos).getBlock();
            AnalysisEntryMeta blockMeta = resolveBlockMeta(block);
            if (blockMeta != null) {
                return new AnalysisTarget(blockMeta.entryId(), blockMeta.displayName(), blockHit.getPos());
            }
            AnalysisEntryMeta structureMeta = resolveStructureMeta(world, pos);
            if (structureMeta != null) {
                return new AnalysisTarget(structureMeta.entryId(), structureMeta.displayName(), blockHit.getPos());
            }
        }

        // 3. Ítem sostenido en la otra mano
        ItemStack otherHandStack = player.getMainHandStack().isOf(ModItem.LUPA)
                ? player.getOffHandStack()
                : player.getMainHandStack();
        AnalysisEntryMeta heldMeta = resolveItemStackMeta(otherHandStack);
        if (heldMeta != null) {
            Vec3d frontPos = eyePos.add(look.multiply(1.4D));
            return new AnalysisTarget(heldMeta.entryId(), heldMeta.displayName(), frontPos);
        }

        return null;
    }

    @Nullable
    private static AnalysisEntryMeta resolveEntityMeta(Entity entity) {
        if (entity instanceof PibbleEntity) {
            return new AnalysisEntryMeta("entity_pibble", "Pibble");
        }
        if (entity instanceof JefriPensteinEntity) {
            return new AnalysisEntryMeta("entity_jefri_penstein", "Jefri Penstein");
        }
        if (entity instanceof PiDidiEntity) {
            return new AnalysisEntryMeta("entity_pi_didi", "Pi Didi");
        }
        if (entity instanceof YostinBiberEntity) {
            return new AnalysisEntryMeta("entity_yostin_biber", "Yostin Biber");
        }
        if (entity instanceof VitorJugoEntity) {
            return new AnalysisEntryMeta("entity_vitor_jugo", "Vitor Jugo");
        }
        if (entity instanceof FerOvillaEntity) {
            return new AnalysisEntryMeta("entity_fer_ovilla", "Fer Ovilla");
        }
        if (entity instanceof ValentinaPrietaEntity) {
            return new AnalysisEntryMeta("entity_valentina_prieta", "Valentina Prieta");
        }
        if (entity instanceof JoseTorresEntity) {
            return new AnalysisEntryMeta("entity_jose_torres", "José Torres / Jhoseph towers");
        }
        if (entity instanceof CharlieKirkEntity) {
            return new AnalysisEntryMeta("entity_charlie_kirk", "Charlie Kirk");
        }
        if (entity instanceof DonaldTrumpEntity) {
            return new AnalysisEntryMeta("entity_donald_trump", "Donald Trump");
        }
        if (entity instanceof WhiteHouseGuardEntity guard) {
            return switch (guard.getWeaponStyle()) {
                case PISTOL -> new AnalysisEntryMeta("entity_white_house_guard_pistol", "Agente de Seguridad (Pistola)");
                case ASSAULT_RIFLE -> new AnalysisEntryMeta("entity_white_house_guard_rifle", "Agente de Seguridad (Rifle de Asalto)");
                case BAZOOKA -> new AnalysisEntryMeta("entity_white_house_guard_bazooka", "Agente de Seguridad (Bazooka)");
            };
        }
        if (entity instanceof TonyFase1Entity) {
            return new AnalysisEntryMeta("entity_tony_fase1", "Tony Fase 1");
        }
        if (entity instanceof TonyFase2Entity) {
            return new AnalysisEntryMeta("entity_tony_fase2", "Tony Fase 2");
        }
        if (entity instanceof TonyFase3Entity) {
            return new AnalysisEntryMeta("entity_tony_fase3", "Tony Fase 3");
        }
        if (entity instanceof ItemEntity itemEntity) {
            return resolveItemStackMeta(itemEntity.getStack());
        }
        if (entity instanceof ItemFrameEntity frame) {
            return resolveItemStackMeta(frame.getHeldItemStack());
        }
        return null;
    }

    @Nullable
    private static AnalysisEntryMeta resolveBlockMeta(Block block) {
        if (block == ModBlocks.JEFRI_MAILBOX) {
            return new AnalysisEntryMeta("jefri_mailbox", "Buzón de Jefri");
        }
        if (block == ModBlocks.WHITE_HOUSE_MAILBOX) {
            return new AnalysisEntryMeta("white_house_mailbox", "Buzón de la Casa Blanca");
        }
        if (block == ModBlocks.PODCAST_CASSETTE) {
            return new AnalysisEntryMeta("podcast_cassette", "Cassete de Podcast");
        }
        if (block == ModBlocks.DRAFTEA) {
            return new AnalysisEntryMeta("draftea", "Máquina Draftea");
        }
        if (block == ModBlocks.RULETA_TODO_O_NADA) {
            return new AnalysisEntryMeta("ruleta_todo_o_nada", "Ruleta de Todo o Nada");
        }
        if (block == ModBlocks.DEATH_MURAL) {
            return new AnalysisEntryMeta("death_mural", "Mural de Muertes");
        }
        return getItemTargets().get(block.asItem());
    }

    @Nullable
    private static AnalysisEntryMeta resolveItemStackMeta(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        return getItemTargets().get(stack.getItem());
    }

    @Nullable
    private static AnalysisEntryMeta resolveStructureMeta(ServerWorld world, BlockPos pos) {
        if (DrafteaCasinoManager.isInSafeZone(world, pos)) {
            return new AnalysisEntryMeta("draftea_tony_diaz", "Casino Draftea Tony Diaz");
        }
        if (IslaPensteinStructure.isPosOnIsland(world, pos)) {
            return new AnalysisEntryMeta("isla_penstein", "Isla Penstein");
        }
        if (CasaJoseTorresStructure.isPosInCasaJoseTorres(world, pos)) {
            return new AnalysisEntryMeta("casa_jose_torres", "Casa de José Torres");
        }
        if (CasaBlancaStructure.isPosInCasaBlanca(world, pos)) {
            return new AnalysisEntryMeta("casa_blanca", "La Casa Blanca");
        }
        if (PalacioNacionalStructure.isPosInPalacioNacional(world, pos)) {
            return new AnalysisEntryMeta("palacio_nacional", "El Palacio Nacional de México");
        }
        return null;
    }
}
