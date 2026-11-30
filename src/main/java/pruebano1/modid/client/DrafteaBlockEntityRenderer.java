package pruebano1.modid.client;

import net.minecraft.block.BlockState;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactory;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ModelTransformationMode;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import pruebano1.modid.block.DrafteaBlock;
import pruebano1.modid.block.DrafteaBlockEntity;

/**
 * Dibuja en la pantalla de la Draftea los ítems de los 3 rodillos
 * (los que van pasando mientras gira y, al final, el premio que salió).
 */
public class DrafteaBlockEntityRenderer implements BlockEntityRenderer<DrafteaBlockEntity> {

    /** Centro horizontal de cada rodillo en la cara del modelo (en píxeles de bloque, 0-16), de izquierda a derecha. */
    private static final float[] REEL_X = {12.0F, 8.0F, 4.0F};
    /** Altura del centro de los rodillos dentro de la mitad superior. */
    private static final float REEL_Y = 7.0F;
    /** La cara de la pantalla está en z = 3 del modelo; dibujamos un poquito por delante. */
    private static final float SCREEN_Z = 2.9F;
    private static final float ITEM_SCALE = 0.17F;
    private static final int RENDER_DISTANCE = 24;
    private static final double ACTIVE_RENDER_DISTANCE_SQ = RENDER_DISTANCE * RENDER_DISTANCE;
    private static final double IDLE_RENDER_DISTANCE_SQ = 13.5D * 13.5D;
    private static final double MAX_ACTIVE_DY = 8.5D;
    private static final double MAX_IDLE_DY = 4.5D;

    private static final Quaternionf FACING_NORTH_ROT = RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - Direction.NORTH.getPositiveHorizontalDegrees());
    private static final Quaternionf FACING_SOUTH_ROT = RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - Direction.SOUTH.getPositiveHorizontalDegrees());
    private static final Quaternionf FACING_WEST_ROT = RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - Direction.WEST.getPositiveHorizontalDegrees());
    private static final Quaternionf FACING_EAST_ROT = RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - Direction.EAST.getPositiveHorizontalDegrees());
    private static final Quaternionf ITEM_FLIP_Y_180 = RotationAxis.POSITIVE_Y.rotationDegrees(180.0F);

    private final ItemRenderer itemRenderer;

    public DrafteaBlockEntityRenderer(BlockEntityRendererFactory.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    private static Quaternionf getFacingRotation(Direction facing) {
        return switch (facing) {
            case SOUTH -> FACING_SOUTH_ROT;
            case WEST -> FACING_WEST_ROT;
            case EAST -> FACING_EAST_ROT;
            default -> FACING_NORTH_ROT;
        };
    }

    @Override
    public int getRenderDistance() {
        return RENDER_DISTANCE;
    }

    @Override
    public boolean isInRenderDistance(DrafteaBlockEntity entity, Vec3d cameraPos) {
        BlockState state = entity.getCachedState();
        if (!(state.getBlock() instanceof DrafteaBlock)
                || state.get(DrafteaBlock.HALF) != DoubleBlockHalf.UPPER
                || !entity.hasAnyReelItem()) {
            return false;
        }
        BlockPos pos = entity.getPos();
        double dx = cameraPos.x - (pos.getX() + 0.5D);
        double dy = cameraPos.y - (pos.getY() + 0.5D);
        double dz = cameraPos.z - (pos.getZ() + 0.5D);
        double distSq = dx * dx + dy * dy + dz * dz;
        Direction facing = state.get(DrafteaBlock.FACING);
        double frontDot = dx * facing.getOffsetX() + dz * facing.getOffsetZ();

        if (entity.isSpinning()) {
            return distSq <= ACTIVE_RENDER_DISTANCE_SQ && Math.abs(dy) <= MAX_ACTIVE_DY && frontDot > 0.0D;
        }
        return distSq <= IDLE_RENDER_DISTANCE_SQ && Math.abs(dy) <= MAX_IDLE_DY && frontDot > 0.15D;
    }

    @Override
    public void render(DrafteaBlockEntity entity, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertexConsumers, int light, int overlay) {
        BlockState state = entity.getCachedState();
        if (!(state.getBlock() instanceof DrafteaBlock)
                || state.get(DrafteaBlock.HALF) != DoubleBlockHalf.UPPER
                || !entity.hasAnyReelItem()) {
            return;
        }
        Direction facing = state.get(DrafteaBlock.FACING);

        matrices.push();
        // Girar todo según hacia dónde mira la máquina (el modelo base mira al norte)
        matrices.translate(0.5D, 0.0D, 0.5D);
        matrices.multiply(getFacingRotation(facing));
        matrices.translate(-0.5D, 0.0D, -0.5D);

        for (int i = 0; i < DrafteaBlockEntity.REELS; i++) {
            ItemStack reelStack = entity.getReelStack(i);
            if (reelStack.isEmpty()) {
                continue;
            }
            matrices.push();
            matrices.translate(REEL_X[i] / 16.0F, REEL_Y / 16.0F, SCREEN_Z / 16.0F);
            // Los ítems planos miran hacia +Z; los volteamos para que miren al frente de la máquina (-Z)
            matrices.multiply(ITEM_FLIP_Y_180);
            matrices.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
            // Brillo máximo: la pantalla está "encendida"
            itemRenderer.renderItem(reelStack, ModelTransformationMode.FIXED,
                    LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV,
                    matrices, vertexConsumers, entity.getWorld(), 0);
            matrices.pop();
        }
        matrices.pop();
    }
}
