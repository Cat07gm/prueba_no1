package pruebano1.modid.client;

import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.village.IsraelitaNames;
import pruebano1.modid.village.ModVillagers;

/**
 * Renderizador de aldeanos adaptados como Israelitas (y Netanyahu para Primer Ministro).
 */
public class IsraelitaVillagerRenderer extends BipedEntityRenderer<VillagerEntity, IsraelitaRenderState, IsraelitaHumanModel> {

    private static final Identifier NETANYAHU_TEXTURE = Identifier.of(
            Prueba_no1.MOD_ID, "textures/entity/villager/netanyahu.png");

    private static final Identifier[] ISRAELITA_TEXTURES = new Identifier[] {
            Identifier.of(Prueba_no1.MOD_ID, "textures/entity/villager/israelita_1.png"),
            Identifier.of(Prueba_no1.MOD_ID, "textures/entity/villager/israelita_2.png"),
            Identifier.of(Prueba_no1.MOD_ID, "textures/entity/villager/israelita_3.png"),
            Identifier.of(Prueba_no1.MOD_ID, "textures/entity/villager/israelita_4.png"),
            Identifier.of(Prueba_no1.MOD_ID, "textures/entity/villager/israelita_5.png"),
            Identifier.of(Prueba_no1.MOD_ID, "textures/entity/villager/israelita_6.png"),
            Identifier.of(Prueba_no1.MOD_ID, "textures/entity/villager/israelita_7.png"),
            Identifier.of(Prueba_no1.MOD_ID, "textures/entity/villager/israelita_8.png")
    };

    public IsraelitaVillagerRenderer(EntityRendererFactory.Context context) {
        super(
                context,
                IsraelitaHumanModel.createAdultModel(),
                IsraelitaHumanModel.createBabyModel(),
                0.5F
        );
    }

    @Override
    public IsraelitaRenderState createRenderState() {
        return new IsraelitaRenderState();
    }

    @Override
    public void updateRenderState(VillagerEntity entity, IsraelitaRenderState state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.headRollingTimeLeft = entity.getHeadRollingTimeLeft();
        boolean isPrimeMinister = entity.getVillagerData().getProfession() == ModVillagers.PRIMER_MINISTRO;
        boolean namedNetanyahu = entity.hasCustomName() && "Netanyahu".equals(entity.getCustomName().getString());
        state.isNetanyahu = isPrimeMinister || namedNetanyahu;
        state.skinVariant = IsraelitaNames.getSkinVariant(entity.getUuid());
    }

    @Override
    public Identifier getTexture(IsraelitaRenderState state) {
        if (state.isNetanyahu) {
            return NETANYAHU_TEXTURE;
        }
        int idx = Math.floorMod(state.skinVariant, ISRAELITA_TEXTURES.length);
        return ISRAELITA_TEXTURES[idx];
    }

    @Override
    protected float getShadowRadius(IsraelitaRenderState state) {
        float base = super.getShadowRadius(state);
        return state.baby ? base * 0.5F : base;
    }
}
