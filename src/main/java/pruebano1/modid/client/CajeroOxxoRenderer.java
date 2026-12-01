package pruebano1.modid.client;

import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.CajeroOxxoEntity;

/** Componente de renderizado en cliente. */
public class CajeroOxxoRenderer extends BipedEntityRenderer<CajeroOxxoEntity, BipedEntityRenderState, CajeroOxxoRenderer.CajeroModel> {

    private static final Identifier TEXTURE = Identifier.of(Prueba_no1.MOD_ID, "textures/entity/cajero_oxxo.png");

    public CajeroOxxoRenderer(EntityRendererFactory.Context context) {
        super(context, CajeroModel.create(), CajeroModel.create(), 0.5F);
    }

    @Override
    public BipedEntityRenderState createRenderState() {
        return new BipedEntityRenderState();
    }

    @Override
    public Identifier getTexture(BipedEntityRenderState state) {
        return TEXTURE;
    }

    public static final class CajeroModel extends BipedEntityModel<BipedEntityRenderState> {
        public CajeroModel(ModelPart root) {
            super(root, RenderLayer::getEntityCutoutNoCull);
        }

        public static CajeroModel create() {
            ModelData data = PlayerEntityModel.getTexturedModelData(Dilation.NONE, false);
            ModelPart root = TexturedModelData.of(data, 64, 64).createModel();
            return new CajeroModel(root);
        }
    }
}
