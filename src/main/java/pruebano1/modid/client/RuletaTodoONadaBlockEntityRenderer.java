package pruebano1.modid.client;

import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ModelTransformationMode;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import pruebano1.modid.Prueba_no1;
import pruebano1.modid.block.RuletaTodoONadaBlockEntity;

/**
 * Dibuja la rueda giratoria de la Ruleta de Todo o Nada encima del tablero
 * junto con la ficha/moneda apostada flotando en el centro.
 */
public class RuletaTodoONadaBlockEntityRenderer implements BlockEntityRenderer<RuletaTodoONadaBlockEntity> {

    private static final Identifier WHEEL_TEXTURE = Identifier.of(Prueba_no1.MOD_ID, "textures/block/ruleta_wheel.png");
    private static final double ACTIVE_RENDER_DISTANCE_SQ = 26.0D * 26.0D;
    private static final double IDLE_RENDER_DISTANCE_SQ = 16.0D * 16.0D;
    private static final ItemStack[] CURRENCY_STACKS = new ItemStack[3];
    private final ItemRenderer itemRenderer;
    private final Quaternionf wheelRotation = new Quaternionf();
    private final Quaternionf coinRotation = new Quaternionf();

    private static ItemStack getCurrencyStack(int index) {
        int idx = Math.floorMod(index, CURRENCY_STACKS.length);
        if (CURRENCY_STACKS[idx] == null) {
            CURRENCY_STACKS[idx] = new ItemStack(RuletaTodoONadaBlockEntity.getCurrencyItem(idx));
        }
        return CURRENCY_STACKS[idx];
    }

    public RuletaTodoONadaBlockEntityRenderer(BlockEntityRendererFactory.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public int getRenderDistance() {
        return 26;
    }

    @Override
    public boolean isInRenderDistance(RuletaTodoONadaBlockEntity entity, Vec3d cameraPos) {
        BlockPos pos = entity.getPos();
        double dx = cameraPos.x - (pos.getX() + 0.5D);
        double dy = cameraPos.y - (pos.getY() + 0.5D);
        double dz = cameraPos.z - (pos.getZ() + 0.5D);
        double distSq = dx * dx + dy * dy + dz * dz;
        if (entity.isSpinningOrMoving()) {
            return distSq <= ACTIVE_RENDER_DISTANCE_SQ && Math.abs(dy) <= 10.0D;
        }
        return distSq <= IDLE_RENDER_DISTANCE_SQ && Math.abs(dy) <= 5.5D;
    }

    @Override
    public void render(RuletaTodoONadaBlockEntity entity, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertexConsumers, int light, int overlay) {
        float angle = entity.getInterpolatedWheelAngle(tickDelta);

        matrices.push();
        matrices.translate(0.5D, 0.89D, 0.5D);

        // Disco giratorio de la ruleta
        matrices.push();
        matrices.multiply(wheelRotation.rotationY(angle * MathHelper.RADIANS_PER_DEGREE));
        MatrixStack.Entry entry = matrices.peek();
        Matrix4f mat = entry.getPositionMatrix();
        VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(WHEEL_TEXTURE));
        float r = 0.36F;
        vc.vertex(mat, -r, 0.0F, -r).color(255, 255, 255, 255).texture(0.0F, 0.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, 0.0F, 1.0F, 0.0F);
        vc.vertex(mat, -r, 0.0F, r).color(255, 255, 255, 255).texture(0.0F, 1.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, 0.0F, 1.0F, 0.0F);
        vc.vertex(mat, r, 0.0F, r).color(255, 255, 255, 255).texture(1.0F, 1.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, 0.0F, 1.0F, 0.0F);
        vc.vertex(mat, r, 0.0F, -r).color(255, 255, 255, 255).texture(1.0F, 0.0F)
                .overlay(OverlayTexture.DEFAULT_UV).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry, 0.0F, 1.0F, 0.0F);
        matrices.pop();

        // Pequeña ficha dorada / moneda seleccionada girando en el centro
        matrices.push();
        matrices.translate(0.0D, 0.14D, 0.0D);
        matrices.multiply(coinRotation.rotationY(-angle * 0.5F * MathHelper.RADIANS_PER_DEGREE));
        matrices.scale(0.28F, 0.28F, 0.28F);
        ItemStack iconStack = getCurrencyStack(entity.getCurrencyIndex());
        itemRenderer.renderItem(
                iconStack, ModelTransformationMode.FIXED,
                LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV,
                matrices, vertexConsumers, entity.getWorld(), 0
        );
        matrices.pop();

        matrices.pop();
    }
}
