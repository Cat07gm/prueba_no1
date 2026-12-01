package pruebano1.modid.client;

import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.mob.EvokerEntity;
import net.minecraft.entity.mob.IllagerEntity;
import net.minecraft.entity.mob.PillagerEntity;
import net.minecraft.entity.mob.VindicatorEntity;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.entity.HiplerEntity;

/** Componente de renderizado en cliente. */
public class MaziIllagerRenderer<T extends IllagerEntity>
        extends BipedEntityRenderer<T, MaziRenderState, MaziHumanModel> {

    private static final Identifier[] MAZI_TEXTURES = new Identifier[] {
            Identifier.of(Prueba_no1.MOD_ID, "textures/entity/mazi/mazi_1.png"),
            Identifier.of(Prueba_no1.MOD_ID, "textures/entity/mazi/mazi_2.png"),
            Identifier.of(Prueba_no1.MOD_ID, "textures/entity/mazi/mazi_3.png"),
            Identifier.of(Prueba_no1.MOD_ID, "textures/entity/mazi/mazi_4.png")
    };

    private static final Identifier[] MAZISDOR_TEXTURES = new Identifier[] {
            Identifier.of(Prueba_no1.MOD_ID, "textures/entity/mazi/mazisdor_1.png"),
            Identifier.of(Prueba_no1.MOD_ID, "textures/entity/mazi/mazisdor_2.png")
    };

    private static final Identifier[] MAZI_INMORTAL_TEXTURES = new Identifier[] {
            Identifier.of(Prueba_no1.MOD_ID, "textures/entity/mazi/mazi_inmortal_1.png"),
            Identifier.of(Prueba_no1.MOD_ID, "textures/entity/mazi/mazi_inmortal_2.png")
    };

    private static final Identifier[] HIPLER_TEXTURES = new Identifier[] {
            Identifier.of(Prueba_no1.MOD_ID, "textures/entity/mazi/hipler.png")
    };

    private final Identifier[] textures;

    private MaziIllagerRenderer(EntityRendererFactory.Context context, Identifier[] textures) {
        super(
                context,
                MaziHumanModel.createAdultModel(),
                MaziHumanModel.createBabyModel(),
                0.5F
        );
        this.textures = textures;
    }

    public static MaziIllagerRenderer<PillagerEntity> forPillager(EntityRendererFactory.Context ctx) {
        return new MaziIllagerRenderer<>(ctx, MAZI_TEXTURES);
    }

    public static MaziIllagerRenderer<VindicatorEntity> forVindicator(EntityRendererFactory.Context ctx) {
        return new MaziIllagerRenderer<>(ctx, MAZISDOR_TEXTURES);
    }

    public static MaziIllagerRenderer<EvokerEntity> forEvoker(EntityRendererFactory.Context ctx) {
        return new MaziIllagerRenderer<>(ctx, MAZI_INMORTAL_TEXTURES);
    }

    public static MaziIllagerRenderer<HiplerEntity> forHipler(EntityRendererFactory.Context ctx) {
        return new MaziIllagerRenderer<>(ctx, HIPLER_TEXTURES);
    }

    @Override
    public MaziRenderState createRenderState() {
        return new MaziRenderState();
    }

    @Override
    protected BipedEntityModel.ArmPose getArmPose(T entity, Arm arm) {
        IllagerEntity.State s = entity.getState();
        if (arm == entity.getMainArm()) {
            if (s == IllagerEntity.State.CROSSBOW_HOLD) {
                return BipedEntityModel.ArmPose.CROSSBOW_HOLD;
            }
            if (s == IllagerEntity.State.CROSSBOW_CHARGE) {
                return BipedEntityModel.ArmPose.CROSSBOW_CHARGE;
            }
            if (s == IllagerEntity.State.BOW_AND_ARROW) {
                return BipedEntityModel.ArmPose.BOW_AND_ARROW;
            }
            if (!entity.getMainHandStack().isEmpty() && s != IllagerEntity.State.SPELLCASTING) {
                return BipedEntityModel.ArmPose.ITEM;
            }
        }
        return BipedEntityModel.ArmPose.EMPTY;
    }

    @Override
    public void updateRenderState(T entity, MaziRenderState state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
        state.illagerState = entity.getState();
        state.skinVariant = Math.floorMod(entity.getUuid().getLeastSignificantBits(), this.textures.length);
    }

    @Override
    public Identifier getTexture(MaziRenderState state) {
        int idx = Math.floorMod(state.skinVariant, this.textures.length);
        return this.textures[idx];
    }
}
