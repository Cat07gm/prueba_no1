package pruebano1.modid.client;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderPhase;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.feature.ElytraFeatureRenderer;
import net.minecraft.client.render.entity.feature.EndermanBlockFeatureRenderer;
import net.minecraft.client.render.entity.feature.EnergySwirlOverlayFeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.HeadFeatureRenderer;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.feature.HorseArmorFeatureRenderer;
import net.minecraft.client.render.entity.feature.SaddleFeatureRenderer;
import net.minecraft.client.render.entity.feature.StuckObjectsFeatureRenderer;
import net.minecraft.client.render.entity.feature.VillagerHeldItemFeatureRenderer;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import pruebano1.modid.mixin.RenderLayerMultiPhaseAccessor;
import pruebano1.modid.mixin.RenderLayerMultiPhaseParametersAccessor;
import pruebano1.modid.mixin.RenderPhaseTextureBaseAccessor;

import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.Function;

/**
 * Reduce un 75% la opacidad (25% visible) de armaduras, armas/objetos equipados
 * y el aura de carga de los creepers durante las noches de "Desarmando el Desorden".
 */
public final class DesarmandoGhostRenderHelper {

    public static final float VISIBILITY_SCALE = 0.25F;

    private static final Function<Identifier, RenderLayer> ARMOR_TRANSLUCENT_CACHE =
            Util.memoize(RenderLayer::createArmorTranslucent);
    private static final Function<Identifier, RenderLayer> ENTITY_TRANSLUCENT_CACHE =
            Util.memoize(tex -> RenderLayer.getEntityTranslucent(tex, false));
    private static final WeakHashMap<RenderLayer, Boolean> ARMOR_LAYER_HINT_CACHE = new WeakHashMap<>();

    private static final VertexConsumer NOOP_VERTEX_CONSUMER = new VertexConsumer() {
        @Override public VertexConsumer vertex(float x, float y, float z) { return this; }
        @Override public VertexConsumer color(int red, int green, int blue, int alpha) { return this; }
        @Override public VertexConsumer texture(float u, float v) { return this; }
        @Override public VertexConsumer overlay(int u, int v) { return this; }
        @Override public VertexConsumer light(int u, int v) { return this; }
        @Override public VertexConsumer normal(float x, float y, float z) { return this; }
    };

    private DesarmandoGhostRenderHelper() {
    }

    public static boolean shouldDimFeature(FeatureRenderer<?, ?> feature) {
        return feature instanceof ArmorFeatureRenderer<?, ?, ?>
                || feature instanceof HeadFeatureRenderer<?, ?>
                || feature instanceof ElytraFeatureRenderer<?, ?>
                || feature instanceof HorseArmorFeatureRenderer
                || feature instanceof SaddleFeatureRenderer<?, ?>
                || feature instanceof HeldItemFeatureRenderer<?, ?>
                || feature instanceof VillagerHeldItemFeatureRenderer<?, ?>
                || feature instanceof EndermanBlockFeatureRenderer
                || feature instanceof EnergySwirlOverlayFeatureRenderer<?, ?>
                || feature instanceof StuckObjectsFeatureRenderer<?>;
    }

    public static VertexConsumerProvider wrap(VertexConsumerProvider delegate, FeatureRenderer<?, ?> feature) {
        return layer -> getWrappedBuffer(delegate, feature, layer);
    }

    private static VertexConsumer getWrappedBuffer(
            VertexConsumerProvider delegate,
            FeatureRenderer<?, ?> feature,
            RenderLayer layer
    ) {
        RenderPhase.Transparency transparency = null;
        Optional<Identifier> textureId = Optional.empty();
        if (layer instanceof RenderLayer.MultiPhase multiPhase) {
            RenderLayer.MultiPhaseParameters phases = ((RenderLayerMultiPhaseAccessor) (Object) multiPhase).pruebaNo1$getPhases();
            RenderLayerMultiPhaseParametersAccessor params = (RenderLayerMultiPhaseParametersAccessor) (Object) phases;
            transparency = params.pruebaNo1$getTransparency();
            RenderPhase.TextureBase textureBase = params.pruebaNo1$getTexture();
            if (textureBase != null) {
                textureId = ((RenderPhaseTextureBaseAccessor) (Object) textureBase).pruebaNo1$getId();
            }
        }

        if (transparency == RenderPhase.GLINT_TRANSPARENCY
                || layer == RenderLayer.getArmorEntityGlint()
                || layer == RenderLayer.getEntityGlint()
                || layer == RenderLayer.getGlint()
                || layer == RenderLayer.getGlintTranslucent()) {
            return NOOP_VERTEX_CONSUMER;
        }

        if (transparency == RenderPhase.ADDITIVE_TRANSPARENCY
                || transparency == RenderPhase.LIGHTNING_TRANSPARENCY) {
            return new GhostVertexConsumer(delegate.getBuffer(layer), true, false);
        }

        if (transparency == RenderPhase.TRANSLUCENT_TRANSPARENCY) {
            return new GhostVertexConsumer(delegate.getBuffer(layer), false, true);
        }

        if (transparency == RenderPhase.NO_TRANSPARENCY) {
            if (layer.getVertexFormat() == VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL
                    && textureId.isPresent()) {
                Identifier tex = textureId.get();
                RenderLayer remapped;
                if (feature instanceof ArmorFeatureRenderer<?, ?, ?>
                        || feature instanceof HorseArmorFeatureRenderer
                        || ARMOR_LAYER_HINT_CACHE.computeIfAbsent(layer, l -> l.toString().contains("armor"))) {
                    remapped = ARMOR_TRANSLUCENT_CACHE.apply(tex);
                } else if (SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE.equals(tex)) {
                    remapped = RenderLayer.getItemEntityTranslucentCull(tex);
                } else {
                    remapped = ENTITY_TRANSLUCENT_CACHE.apply(tex);
                }
                return new GhostVertexConsumer(delegate.getBuffer(remapped), false, true);
            }
            if (layer == RenderLayer.getSolid()
                    || layer == RenderLayer.getCutout()
                    || layer == RenderLayer.getCutoutMipped()) {
                return new GhostVertexConsumer(delegate.getBuffer(RenderLayer.getTranslucent()), false, true);
            }
        }

        return delegate.getBuffer(layer);
    }

    private static final class GhostVertexConsumer implements VertexConsumer {
        private final VertexConsumer delegate;
        private final boolean scaleRgb;
        private final boolean scaleAlpha;

        private GhostVertexConsumer(VertexConsumer delegate, boolean scaleRgb, boolean scaleAlpha) {
            this.delegate = delegate;
            this.scaleRgb = scaleRgb;
            this.scaleAlpha = scaleAlpha;
        }

        @Override
        public VertexConsumer vertex(float x, float y, float z) {
            this.delegate.vertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            int r = this.scaleRgb ? Math.round(red * VISIBILITY_SCALE) : red;
            int g = this.scaleRgb ? Math.round(green * VISIBILITY_SCALE) : green;
            int b = this.scaleRgb ? Math.round(blue * VISIBILITY_SCALE) : blue;
            int a = (this.scaleAlpha && alpha > 0) ? Math.max(1, Math.round(alpha * VISIBILITY_SCALE)) : alpha;
            this.delegate.color(r, g, b, a);
            return this;
        }

        @Override
        public VertexConsumer texture(float u, float v) {
            this.delegate.texture(u, v);
            return this;
        }

        @Override
        public VertexConsumer overlay(int u, int v) {
            this.delegate.overlay(u, v);
            return this;
        }

        @Override
        public VertexConsumer light(int u, int v) {
            this.delegate.light(u, v);
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            this.delegate.normal(x, y, z);
            return this;
        }
    }
}
