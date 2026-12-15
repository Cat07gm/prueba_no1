package pruebano1.modid;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import pruebano1.modid.block.DeathMuralBlockEntity;
import pruebano1.modid.block.DrafteaBlockEntity;
import pruebano1.modid.block.OxxoContainerBlockEntity;
import pruebano1.modid.block.RuletaTodoONadaBlockEntity;
import pruebano1.modid.block.VillagePoleTopBlockEntity;

public class ModBlockEntities {

    public static final BlockEntityType<DrafteaBlockEntity> DRAFTEA = Registry.register(
            Registries.BLOCK_ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "draftea"),
            FabricBlockEntityTypeBuilder.create(DrafteaBlockEntity::new, ModBlocks.DRAFTEA).build()
    );

    public static final BlockEntityType<RuletaTodoONadaBlockEntity> RULETA_TODO_O_NADA = Registry.register(
            Registries.BLOCK_ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "ruleta_todo_o_nada"),
            FabricBlockEntityTypeBuilder.create(RuletaTodoONadaBlockEntity::new, ModBlocks.RULETA_TODO_O_NADA).build()
    );

    public static final BlockEntityType<DeathMuralBlockEntity> DEATH_MURAL = Registry.register(
            Registries.BLOCK_ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "death_mural"),
            FabricBlockEntityTypeBuilder.create(DeathMuralBlockEntity::new, ModBlocks.DEATH_MURAL).build()
    );

    public static final BlockEntityType<VillagePoleTopBlockEntity> VILLAGE_LIGHT_POLE_TOP = Registry.register(
            Registries.BLOCK_ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "village_light_pole_top"),
            FabricBlockEntityTypeBuilder.create(VillagePoleTopBlockEntity::new, ModBlocks.VILLAGE_LIGHT_POLE_TOP).build()
    );

    public static final BlockEntityType<OxxoContainerBlockEntity> OXXO_CONTAINER = Registry.register(
            Registries.BLOCK_ENTITY_TYPE,
            Identifier.of(Prueba_no1.MOD_ID, "oxxo_container"),
            FabricBlockEntityTypeBuilder.create(OxxoContainerBlockEntity::new,
                    ModBlocks.OXXO_FOOD_SHELF, ModBlocks.OXXO_COOLER).build()
    );

    public static void registerModBlockEntities() {
        Prueba_no1.LOGGER.info("Registrando entidades de bloque para " + Prueba_no1.MOD_ID);
    }
}
