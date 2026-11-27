package pruebano1.modid.client;

import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.ArmorEntityModel;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Modelos 3D únicos estilo Vanilla+ para las etapas IV–VI:
 * - SALARIO_IMPERIAL (Etapa IV): Emperador Águila Mesoamericano — corona escalonada, penacho
 *   abanicado de 5 plumas de Quetzal, orejeras circulares aztecas, emblemas solares de jade
 *   luminoso al frente y espalda y hombreras limpias sin aros en muñecas.
 * - ANORITA (Etapa V): Armadura base 100% vanilla imponente con 8 tentáculos grandes articulados
 *   de pulpo en partes estratégicas (2 antenas curvas en casco, 2 largos en brazos, 2 extra-largos
 *   en espalda de pechera y 2 en botas) que descansan encorvados en espiral y se alinean en
 *   ondas natatorias suaves detrás del jugador al nadar.
 * - ASTRALITA_CROMICA (Etapa VI): Armadura Vanilla+ con cuernos curvos estáticos en cabeza,
 *   aurora craneal flotante con vaivén vertical lento, sigilo pectoral luminoso "MoMo", llamas
 *   curvas apuntando hacia arriba alrededor de cada hombro y 4 llamas curvas en la espalda
 *   (2 grandes superiores en arco y 2 pequeñas debajo), con brazos, grebas y botas limpios.
 *
 * Salario Imperial conserva sus 17 islas UV en y=32..58; Astralita Crómica usa islas UV
 * simplificadas de 3 zonas cromáticas en ambas hojas (humanoid y humanoid_leggings);
 * Anorita usa textura vanilla y=0..31 más las islas UV de tentáculos en y=34..40.
 */
public class Tier3DArmorModel<S extends BipedEntityRenderState> extends ArmorEntityModel<S> {

    public enum Tier {
        SALARIO_IMPERIAL,
        ANORITA,
        ASTRALITA_CROMICA
    }

    // Curvas en reposo (+Y local): los ángulos positivos de roll multiplicados por -sign abren hacia afuera
    private static final float[] HEAD_TENT_PITCH = {0.10F, 0.04F, -0.04F, -0.06F, -0.04F};
    private static final float[] HEAD_TENT_ROLL  = {2.48F, 0.54F, -0.50F, -0.88F, -0.92F};

    private static final float[] ARM_TENT_PITCH  = {0.40F, 0.52F, 0.66F, 0.76F, 0.80F, 0.74F};
    private static final float[] ARM_TENT_ROLL   = {0.26F, -0.32F, -0.44F, -0.50F, -0.46F, -0.38F};

    private static final float[] BACK_TENT_PITCH = {0.36F, 0.44F, 0.56F, 0.68F, 0.76F, 0.80F, 0.74F};
    private static final float[] BACK_TENT_ROLL  = {0.22F, -0.26F, -0.36F, -0.44F, -0.48F, -0.46F, -0.40F};

    private static final float[] BOOT_TENT_PITCH = {0.62F, 0.72F, 0.80F, 0.82F, 0.78F, 0.72F};
    private static final float[] BOOT_TENT_ROLL  = {0.20F, -0.28F, -0.40F, -0.46F, -0.44F, -0.38F};

    // Pesos de respiración para las 14 flamas de hombro (arriba, adelante, atrás y costados) de Astralita Crómica
    private static final float[] ASTRALITA_SHOULDER_PULSE_SCALES = {
            0.95F, 0.95F, // ast_sh_flame r/l
            1.05F, 1.05F, // ast_sh_front_0 r/l
            1.10F, 1.10F, // ast_sh_front_1 r/l
            1.05F, 1.05F, // ast_sh_back_0 r/l
            1.10F, 1.10F, // ast_sh_back_1 r/l
            1.08F, 1.08F, // ast_sh_side_0 r/l
            1.12F, 1.12F  // ast_sh_side_1 r/l
    };

    // Cinemática de los 2 pinchos grandes dorsales de Astralita: chicos pero visibles por defecto -> largos al frente por cada golpe
    private static final float[] AST_BACK_IDLE_PITCH   = {-0.38F, -0.18F,  0.02F,  0.12F,  0.10F};
    private static final float[] AST_BACK_IDLE_YAW     = { 0.00F,  0.00F,  0.00F,  0.00F,  0.00F};
    private static final float[] AST_BACK_IDLE_ROLL    = { 0.96F, -0.26F, -0.22F, -0.16F, -0.12F};
    private static final float[] AST_BACK_COMBAT_PITCH = {-0.34F,  0.14F,  0.88F,  0.70F,  0.30F};
    private static final float[] AST_BACK_COMBAT_YAW   = { 0.06F,  0.10F,  0.12F,  0.22F,  0.34F};
    private static final float[] AST_BACK_COMBAT_ROLL  = { 1.22F, -0.52F, -0.58F, -0.12F, -0.10F};

    private final Tier tier;
    private final boolean inner;
    @Nullable
    private final ModelPart[][] anoritaHeadTentacles;
    @Nullable
    private final ModelPart[][] anoritaArmTentacles;
    @Nullable
    private final ModelPart[][] anoritaBackTentacles;
    @Nullable
    private final ModelPart[][] anoritaBootTentacles;

    // Buffers reutilizables sin asignaciones por cuadro para alinear raíces de tentáculos al nadar
    private final Quaternionf tmpParentQ = new Quaternionf();
    private final Quaternionf tmpIdleQ = new Quaternionf();
    private final Quaternionf tmpSwimRootQ = new Quaternionf();
    private final Quaternionf tmpWorkQ = new Quaternionf();
    private final Vector3f tmpEuler = new Vector3f();

    // Partes en caché sin asignaciones por cuadro para la animación de Astralita Crómica
    @Nullable
    private final ModelPart astralitaHaloRing;
    private final float astralitaHaloBaseY;
    @Nullable
    private final ModelPart[] astralitaShoulderFlames;
    @Nullable
    private final float[] astralitaShoulderBaseRolls;
    @Nullable
    private final ModelPart[][] astralitaBigBackChains;
    @Nullable
    private final ModelPart[] astralitaLowBackFlames;
    @Nullable
    private final float[] astralitaLowBackBaseRolls;

    public Tier3DArmorModel(ModelPart root, Tier tier, boolean inner) {
        super(root);
        this.tier = tier;
        this.inner = inner;
        if (tier == Tier.ANORITA && !inner) {
            this.anoritaHeadTentacles = new ModelPart[][]{
                    captureChain(this.head, "ano_tent_head_r", 5),
                    captureChain(this.head, "ano_tent_head_l", 5)
            };
            this.anoritaArmTentacles = new ModelPart[][]{
                    captureChain(this.rightArm, "ano_tent_arm_r", 6),
                    captureChain(this.leftArm, "ano_tent_arm_l", 6)
            };
            this.anoritaBackTentacles = new ModelPart[][]{
                    captureChain(this.body, "ano_tent_back_r", 7),
                    captureChain(this.body, "ano_tent_back_l", 7)
            };
            this.anoritaBootTentacles = new ModelPart[][]{
                    captureChain(this.rightLeg, "ano_tent_boot_r", 6),
                    captureChain(this.leftLeg, "ano_tent_boot_l", 6)
            };
        } else {
            this.anoritaHeadTentacles = null;
            this.anoritaArmTentacles = null;
            this.anoritaBackTentacles = null;
            this.anoritaBootTentacles = null;
        }

        if (tier == Tier.ASTRALITA_CROMICA && !inner) {
            ModelPart halo = this.head.getChild("ast_halo_ring");
            this.astralitaHaloRing = halo;
            this.astralitaHaloBaseY = halo.pivotY;

            ModelPart[] shFlames = new ModelPart[]{
                    this.rightArm.getChild("ast_sh_flame_r"),
                    this.leftArm.getChild("ast_sh_flame_l"),
                    this.rightArm.getChild("ast_sh_front_0_r"),
                    this.leftArm.getChild("ast_sh_front_0_l"),
                    this.rightArm.getChild("ast_sh_front_1_r"),
                    this.leftArm.getChild("ast_sh_front_1_l"),
                    this.rightArm.getChild("ast_sh_back_0_r"),
                    this.leftArm.getChild("ast_sh_back_0_l"),
                    this.rightArm.getChild("ast_sh_back_1_r"),
                    this.leftArm.getChild("ast_sh_back_1_l"),
                    this.rightArm.getChild("ast_sh_side_0_r"),
                    this.leftArm.getChild("ast_sh_side_0_l"),
                    this.rightArm.getChild("ast_sh_side_1_r"),
                    this.leftArm.getChild("ast_sh_side_1_l")
            };
            this.astralitaShoulderFlames = shFlames;
            this.astralitaShoulderBaseRolls = captureBaseRolls(shFlames);

            this.astralitaBigBackChains = new ModelPart[][]{
                    captureChain(this.body, "ast_back_flame_big_r", 5),
                    captureChain(this.body, "ast_back_flame_big_l", 5)
            };
            ModelPart[] lowFlames = new ModelPart[]{
                    this.body.getChild("ast_back_flame_low_r"),
                    this.body.getChild("ast_back_flame_low_l")
            };
            this.astralitaLowBackFlames = lowFlames;
            this.astralitaLowBackBaseRolls = captureBaseRolls(lowFlames);
        } else {
            this.astralitaHaloRing = null;
            this.astralitaHaloBaseY = -12.05F;
            this.astralitaShoulderFlames = null;
            this.astralitaShoulderBaseRolls = null;
            this.astralitaBigBackChains = null;
            this.astralitaLowBackFlames = null;
            this.astralitaLowBackBaseRolls = null;
        }
    }

    private static float[] captureBaseRolls(ModelPart[] parts) {
        float[] rolls = new float[parts.length];
        for (int i = 0; i < parts.length; i++) {
            rolls[i] = parts[i].roll;
        }
        return rolls;
    }

    private static ModelPart[] captureChain(ModelPart parent, String rootName, int count) {
        ModelPart[] chain = new ModelPart[count];
        ModelPart cur = parent.getChild(rootName);
        chain[0] = cur;
        for (int i = 1; i < count; i++) {
            cur = cur.getChild("seg" + i);
            chain[i] = cur;
        }
        return chain;
    }

    public static <S extends BipedEntityRenderState> Tier3DArmorModel<S> createOuterModel(Tier tier, boolean baby) {
        return new Tier3DArmorModel<>(getTexturedModelData(tier, 1.0F, false, baby).createModel(), tier, false);
    }

    public static <S extends BipedEntityRenderState> Tier3DArmorModel<S> createInnerModel(Tier tier, boolean baby) {
        return new Tier3DArmorModel<>(getTexturedModelData(tier, 0.5F, true, baby).createModel(), tier, true);
    }

    /**
     * Anima las partes extras por nivel sin asignaciones por cuadro:
     * - ANORITA: 8 tentáculos curvos de pulpo con compensación exacta al nadar.
     * - ASTRALITA_CROMICA: vaivén vertical lento de la aurora flotante y pulsación sutil de
     *   tamaño en las llamas curvas (cuernos de cabeza 100% estáticos).
     */
    public void animateExtraParts(S state) {
        animateExtraParts(state, null);
    }

    public void animateExtraParts(S state, @Nullable EquipmentSlot slot) {
        if (this.tier == Tier.ANORITA) {
            animateAnoritaParts(state, slot);
        } else if (this.tier == Tier.ASTRALITA_CROMICA) {
            animateAstralitaParts(state, slot);
        }
    }

    private void animateAstralitaParts(S state, @Nullable EquipmentSlot slot) {
        if (this.inner) {
            return;
        }
        if ((slot == null || slot == EquipmentSlot.HEAD) && this.astralitaHaloRing != null) {
            this.astralitaHaloRing.pivotY = this.astralitaHaloBaseY + MathHelper.sin(state.age * 0.050F) * 0.60F;
        }
        if (slot == null || slot == EquipmentSlot.CHEST) {
            if (this.astralitaShoulderFlames != null && this.astralitaShoulderBaseRolls != null) {
                pulseFlameGroup(this.astralitaShoulderFlames, this.astralitaShoulderBaseRolls, ASTRALITA_SHOULDER_PULSE_SCALES, state.age);
            }
            if (this.astralitaBigBackChains != null && this.astralitaLowBackFlames != null && this.astralitaLowBackBaseRolls != null) {
                float rawCombat;
                if (state instanceof PlayerPoseRenderStateAccess poseAccess) {
                    rawCombat = poseAccess.pruebaNo1$getCombatBlend();
                } else {
                    rawCombat = (state.hurt || state.handSwingProgress > 0.01F || state.usingRiptide) ? 1.0F : 0.0F;
                }
                float c = MathHelper.clamp(rawCombat, 0.0F, 1.0F);

                // 2 pinchos grandes en espalda: pequeños pero visibles por defecto -> crecen progresivamente hasta pasar al lado del rostro
                for (int i = 0; i < 2; i++) {
                    float sign = (i == 0) ? -1.0F : 1.0F;
                    ModelPart[] chain = this.astralitaBigBackChains[i];
                    float phase = 3.2F + i * 0.55F;
                    float wave = state.age * 0.135F + phase;
                    float breath = MathHelper.sin(wave) * 0.085F + MathHelper.sin(wave * 2.1F + 0.6F) * 0.025F;
                    float sxz = MathHelper.lerp(c, 0.42F, 1.12F) * (1.0F + breath * 0.40F);
                    float sy  = MathHelper.lerp(c, 0.31F, 1.24F) * (1.0F + breath * 0.65F);
                    chain[0].xScale = sxz;
                    chain[0].yScale = sy;
                    chain[0].zScale = sxz;
                    float amp = 0.35F + 0.65F * c;
                    for (int k = 0; k < chain.length; k++) {
                        float p = MathHelper.lerp(c, AST_BACK_IDLE_PITCH[k], AST_BACK_COMBAT_PITCH[k]);
                        float y = sign * MathHelper.lerp(c, AST_BACK_IDLE_YAW[k], AST_BACK_COMBAT_YAW[k]);
                        float r = sign * MathHelper.lerp(c, AST_BACK_IDLE_ROLL[k], AST_BACK_COMBAT_ROLL[k]);
                        chain[k].pitch = p + breath * 0.09F * amp * (k == 0 ? 0.5F : 1.0F);
                        chain[k].yaw = y;
                        chain[k].roll = r + sign * breath * 0.12F * amp * (k == 0 ? 0.5F : 1.0F);
                    }
                }

                // 2 pinchos chicos debajo de los grandes: pequeños pero visibles por defecto -> desplegados gradualmente
                for (int i = 0; i < 2; i++) {
                    ModelPart part = this.astralitaLowBackFlames[i];
                    float sign = (i == 0) ? -1.0F : 1.0F;
                    float phase = 4.5F + i * 0.45F;
                    float wave = state.age * 0.135F + phase;
                    float breath = MathHelper.sin(wave) * 0.095F + MathHelper.sin(wave * 2.1F + 0.6F) * 0.028F;
                    float baseScale = MathHelper.lerp(c, 0.46F, 1.05F);
                    part.xScale = baseScale * (1.0F + breath * 0.75F);
                    part.yScale = baseScale * (1.0F + breath * 1.05F);
                    part.zScale = baseScale * (1.0F + breath * 0.75F);
                    part.roll = this.astralitaLowBackBaseRolls[i] + sign * breath * 0.18F * (0.45F + 0.55F * c);
                }
            }
        }
    }

    private static void pulseFlameGroup(ModelPart[] parts, float[] baseRolls, float[] pulseScales, float age) {
        for (int i = 0; i < parts.length; i++) {
            ModelPart part = parts[i];
            float sign = (i % 2 == 0) ? -1.0F : 1.0F;
            float phase = (i / 2) * 0.95F + (i % 2) * 0.45F;
            float wave = age * 0.135F + phase;
            float breath = (MathHelper.sin(wave) * 0.105F + MathHelper.sin(wave * 2.1F + 0.6F) * 0.030F) * pulseScales[i];
            part.xScale = 1.0F + breath * 0.85F;
            part.yScale = 1.0F + breath * 1.15F;
            part.zScale = 1.0F + breath * 0.85F;
            part.roll = baseRolls[i] + sign * breath * 0.22F;
        }
    }

    private void animateAnoritaParts(S state, @Nullable EquipmentSlot slot) {
        if (this.inner || slot == EquipmentSlot.LEGS
                || this.anoritaHeadTentacles == null
                || this.anoritaArmTentacles == null
                || this.anoritaBackTentacles == null
                || this.anoritaBootTentacles == null) {
            return;
        }

        // Usar leaningPitch continuo evita el salto instantáneo 0->1 antes de que el cuerpo se incline
        float swim = MathHelper.clamp(state.usingRiptide ? 1.0F : state.leaningPitch, 0.0F, 1.0F);
        boolean wet = state.touchingWater || swim > 0.02F;
        float idleFreq = wet ? 0.065F : 0.038F;
        float swimFreq = 0.175F;
        float moveDrag = MathHelper.clamp(state.limbAmplitudeMultiplier, 0.0F, 0.85F) * (1.0F - swim);

        // 1. Casco: 2 antenas/tentáculos curvos superiores en signo de interrogación en reposo
        if (slot == null || slot == EquipmentSlot.HEAD) {
            for (int i = 0; i < 2; i++) {
                float sign = i == 0 ? -1.0F : 1.0F;
                float phase = i * 1.55F;
                float idleWave = state.age * idleFreq + phase;
                float swimWave = state.age * swimFreq + phase;
                ModelPart[] chain = this.anoritaHeadTentacles[i];

                float pIdle0 = HEAD_TENT_PITCH[0] + MathHelper.sin(idleWave) * 0.035F + moveDrag * 0.14F;
                float rIdle0 = -sign * HEAD_TENT_ROLL[0] + MathHelper.cos(idleWave * 0.85F) * 0.045F;
                float pSwimRoot0 = 0.14F + MathHelper.sin(swimWave) * 0.10F;
                float rSwimRoot0 = -sign * 0.24F + MathHelper.cos(swimWave * 0.88F) * 0.065F;
                applyRootAlignedSeg0(this.head, chain[0], pIdle0, rIdle0, pSwimRoot0, 0.0F, rSwimRoot0, swim);

                for (int k = 1; k < chain.length; k++) {
                    float pIdle = HEAD_TENT_PITCH[k] + MathHelper.sin(idleWave - k * 0.55F) * 0.040F;
                    float rIdle = -sign * HEAD_TENT_ROLL[k] + MathHelper.cos(idleWave * 0.90F - k * 0.50F) * 0.045F;

                    float pSwim = MathHelper.sin(swimWave - k * 0.62F) * (0.055F + 0.026F * k);
                    float rSwim = -sign * -0.02F + MathHelper.cos(swimWave * 0.88F - k * 0.58F) * (0.040F + 0.020F * k);

                    chain[k].pitch = MathHelper.lerp(swim, pIdle, pSwim);
                    chain[k].yaw = 0.0F;
                    chain[k].roll = MathHelper.lerp(swim, rIdle, rSwim);
                }
            }
        }

        // 2. Brazos + 3. Espalda (pechera): 4 tentáculos largos alineados contra el sentido de nado
        if (slot == null || slot == EquipmentSlot.CHEST) {
            ModelPart[] arms = {this.rightArm, this.leftArm};
            for (int i = 0; i < 2; i++) {
                float sign = i == 0 ? -1.0F : 1.0F;
                float phase = 0.95F + i * 2.15F;
                float idleWave = state.age * idleFreq + phase;
                float swimWave = state.age * swimFreq + phase;
                ModelPart arm = arms[i];
                ModelPart[] chain = this.anoritaArmTentacles[i];

                float pIdle0 = ARM_TENT_PITCH[0] + MathHelper.sin(idleWave) * (wet ? 0.055F : 0.032F) + moveDrag * 0.10F;
                float rIdle0 = -sign * ARM_TENT_ROLL[0] + MathHelper.cos(idleWave * 0.88F) * 0.045F;
                float pSwimRoot0 = 0.16F + MathHelper.sin(swimWave) * 0.11F;
                float rSwimRoot0 = -sign * 0.18F + MathHelper.cos(swimWave * 0.88F) * 0.065F;
                applyRootAlignedSeg0(arm, chain[0], pIdle0, rIdle0, pSwimRoot0, 0.0F, rSwimRoot0, swim);

                for (int k = 1; k < chain.length; k++) {
                    float curlScale = 1.0F - moveDrag * 0.18F;
                    float pIdle = ARM_TENT_PITCH[k] * curlScale + MathHelper.sin(idleWave - k * 0.55F) * (wet ? 0.060F : 0.036F);
                    float rIdle = -sign * ARM_TENT_ROLL[k] + MathHelper.cos(idleWave * 0.88F - k * 0.50F) * 0.045F;

                    float pSwim = MathHelper.sin(swimWave - k * 0.62F) * (0.065F + 0.030F * k);
                    float rSwim = -sign * -0.02F + MathHelper.cos(swimWave * 0.88F - k * 0.58F) * (0.045F + 0.022F * k);

                    chain[k].pitch = MathHelper.lerp(swim, pIdle, pSwim);
                    chain[k].yaw = 0.0F;
                    chain[k].roll = MathHelper.lerp(swim, rIdle, rSwim);
                }
            }

            for (int i = 0; i < 2; i++) {
                float sign = i == 0 ? -1.0F : 1.0F;
                float phase = 1.70F + i * 2.75F;
                float idleWave = state.age * idleFreq + phase;
                float swimWave = state.age * swimFreq + phase;
                ModelPart[] chain = this.anoritaBackTentacles[i];
                float coilBias = i == 0 ? 1.03F : 0.96F;

                float pIdle0 = BACK_TENT_PITCH[0] * coilBias + moveDrag * 0.16F + MathHelper.sin(idleWave) * (wet ? 0.065F : 0.038F);
                float rIdle0 = -sign * BACK_TENT_ROLL[0] + MathHelper.cos(idleWave * 0.86F) * 0.045F;
                float pSwimRoot0 = 0.20F + MathHelper.sin(swimWave) * 0.115F;
                float rSwimRoot0 = -sign * 0.12F + MathHelper.cos(swimWave * 0.88F) * 0.060F;
                applyRootAlignedSeg0(this.body, chain[0], pIdle0, rIdle0, pSwimRoot0, 0.0F, rSwimRoot0, swim);

                for (int k = 1; k < chain.length; k++) {
                    float curlScale = 1.0F - moveDrag * 0.22F;
                    float pIdle = BACK_TENT_PITCH[k] * coilBias * curlScale
                            + MathHelper.sin(idleWave - k * 0.52F) * (wet ? 0.068F : 0.040F);
                    float rIdle = -sign * BACK_TENT_ROLL[k] + MathHelper.cos(idleWave * 0.86F - k * 0.48F) * 0.048F;

                    float pSwim = MathHelper.sin(swimWave - k * 0.60F) * (0.070F + 0.032F * k);
                    float rSwim = -sign * -0.015F + MathHelper.cos(swimWave * 0.88F - k * 0.56F) * (0.048F + 0.024F * k);

                    chain[k].pitch = MathHelper.lerp(swim, pIdle, pSwim);
                    chain[k].yaw = 0.0F;
                    chain[k].roll = MathHelper.lerp(swim, rIdle, rSwim);
                }
            }
        }

        // 4. Botas (piernas): 2 tentáculos en pantorrillas que se estiran atrás al nadar
        if (slot == null || slot == EquipmentSlot.FEET) {
            ModelPart[] legs = {this.rightLeg, this.leftLeg};
            for (int i = 0; i < 2; i++) {
                float sign = i == 0 ? -1.0F : 1.0F;
                float phase = 2.45F + i * 2.25F;
                float idleWave = state.age * idleFreq + phase;
                float swimWave = state.age * swimFreq + phase;
                ModelPart leg = legs[i];
                ModelPart[] chain = this.anoritaBootTentacles[i];

                float pIdle0 = BOOT_TENT_PITCH[0] + MathHelper.sin(idleWave) * (wet ? 0.055F : 0.032F) + moveDrag * 0.12F;
                float rIdle0 = -sign * BOOT_TENT_ROLL[0] + MathHelper.cos(idleWave * 0.88F) * 0.040F;
                float pSwimRoot0 = 0.18F + MathHelper.sin(swimWave) * 0.11F;
                float rSwimRoot0 = -sign * 0.14F + MathHelper.cos(swimWave * 0.88F) * 0.060F;
                applyRootAlignedSeg0(leg, chain[0], pIdle0, rIdle0, pSwimRoot0, 0.0F, rSwimRoot0, swim);

                for (int k = 1; k < chain.length; k++) {
                    float curlScale = 1.0F - moveDrag * 0.16F;
                    float pIdle = BOOT_TENT_PITCH[k] * curlScale + MathHelper.sin(idleWave - k * 0.54F) * (wet ? 0.058F : 0.034F);
                    float rIdle = -sign * BOOT_TENT_ROLL[k] + MathHelper.cos(idleWave * 0.88F - k * 0.50F) * 0.042F;

                    float pSwim = MathHelper.sin(swimWave - k * 0.62F) * (0.065F + 0.030F * k);
                    float rSwim = -sign * -0.02F + MathHelper.cos(swimWave * 0.88F - k * 0.58F) * (0.045F + 0.022F * k);

                    chain[k].pitch = MathHelper.lerp(swim, pIdle, pSwim);
                    chain[k].yaw = 0.0F;
                    chain[k].roll = MathHelper.lerp(swim, rIdle, rSwim);
                }
            }
        }
    }

    private void applyRootAlignedSeg0(
            ModelPart parent,
            ModelPart seg0,
            float pIdle,
            float rIdle,
            float pSwimRoot,
            float ySwimRoot,
            float rSwimRoot,
            float swim
    ) {
        if (swim <= 0.001F) {
            seg0.pitch = pIdle;
            seg0.yaw = 0.0F;
            seg0.roll = rIdle;
            return;
        }
        this.tmpParentQ.identity().rotationZYX(parent.roll, parent.yaw, parent.pitch);
        this.tmpIdleQ.identity().rotationZYX(rIdle, 0.0F, pIdle);
        this.tmpSwimRootQ.identity().rotationZYX(rSwimRoot, ySwimRoot, pSwimRoot);
        this.tmpWorkQ.set(this.tmpParentQ).mul(this.tmpIdleQ).slerp(this.tmpSwimRootQ, swim);
        this.tmpParentQ.conjugate().mul(this.tmpWorkQ).getEulerAnglesZYX(this.tmpEuler);
        seg0.pitch = this.tmpEuler.x;
        seg0.yaw = this.tmpEuler.y;
        seg0.roll = this.tmpEuler.z;
    }

    public static TexturedModelData getTexturedModelData(Tier tier, float dilation, boolean inner, boolean baby) {
        ModelData modelData = ArmorEntityModel.getModelData(new Dilation(dilation));
        ModelPartData root = modelData.getRoot();

        // Pecheras externas más ceñidas al cuerpo y brazos para evitar la silueta cuadrada/gorda
        if (!inner) {
            root.addChild("body",
                    ModelPartBuilder.create().uv(16, 16).cuboid(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F,
                            new Dilation(dilation * 0.58F)),
                    ModelTransform.pivot(0.0F, 0.0F, 0.0F));
            root.addChild("right_arm",
                    ModelPartBuilder.create().uv(40, 16).cuboid(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F,
                            new Dilation(dilation * 0.60F)),
                    ModelTransform.pivot(-5.0F, 2.0F, 0.0F));
            root.addChild("left_arm",
                    ModelPartBuilder.create().uv(40, 16).mirrored().cuboid(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F,
                            new Dilation(dilation * 0.60F)),
                    ModelTransform.pivot(5.0F, 2.0F, 0.0F));
        }

        switch (tier) {
            case SALARIO_IMPERIAL -> {
                if (inner) {
                    buildSalarioInner(root);
                } else {
                    buildSalarioOuter(root);
                }
            }
            case ANORITA -> {
                if (inner) {
                    buildAnoritaInner(root);
                } else {
                    buildAnoritaOuter(root);
                }
            }
            case ASTRALITA_CROMICA -> {
                if (inner) {
                    buildAstralitaInner(root);
                } else {
                    buildAstralitaOuter(root);
                }
            }
        }

        if (baby) {
            return TexturedModelData.of(modelData, 64, 64).transform(BipedEntityModel.BABY_TRANSFORMER);
        }
        return TexturedModelData.of(modelData, 64, 64);
    }

    // =========================================================================
    // ETAPA IV — SALARIO IMPERIAL (Emperador Águila: Corona, Plumas, Sol de Jade)
    // =========================================================================
    private static void buildSalarioOuter(ModelPartData root) {
        ModelPartData head = root.getChild("head");

        head.addChild("imp_brow_r",
                ModelPartBuilder.create().uv(38, 32).cuboid(-2.0F, -1.5F, -1.0F, 4, 3, 2,
                        new Dilation(-0.20F, -0.65F, -0.35F)),
                ModelTransform.of(-2.25F, -6.10F, -4.90F, 0.16F, 0.20F, -0.22F));
        head.addChild("imp_brow_l",
                ModelPartBuilder.create().uv(38, 32).cuboid(-2.0F, -1.5F, -1.0F, 4, 3, 2,
                        new Dilation(-0.20F, -0.65F, -0.35F)),
                ModelTransform.of(2.25F, -6.10F, -4.90F, 0.16F, -0.20F, 0.22F));
        head.addChild("imp_forehead_jade",
                ModelPartBuilder.create().uv(40, 41).cuboid(-1.0F, -1.0F, -1.0F, 2, 2, 2,
                        new Dilation(0.05F, 0.05F, -0.25F)),
                ModelTransform.of(0.0F, -7.25F, -5.05F, 0.0F, 0.0F, 0.0F));

        head.addChild("imp_crown_base",
                ModelPartBuilder.create().uv(22, 32).cuboid(-3.0F, -2.0F, -1.0F, 6, 4, 2,
                        new Dilation(0.85F, -0.95F, -0.25F)),
                ModelTransform.of(0.0F, -9.15F, -3.70F, -0.14F, 0.0F, 0.0F));
        head.addChild("imp_sun_crest_c",
                ModelPartBuilder.create().uv(0, 50).cuboid(-0.5F, -5.8F, -1.5F, 1, 6, 3,
                        new Dilation(-0.08F, 0.15F, -0.20F)),
                ModelTransform.of(0.0F, -9.05F, -0.80F, -0.34F, 0.0F, 0.0F));
        for (float sign : new float[]{-1.0F, 1.0F}) {
            String tag = sign < 0 ? "r" : "l";
            head.addChild("imp_sun_crest_1_" + tag,
                    ModelPartBuilder.create().uv(8, 50).cuboid(-0.5F, -4.0F, -1.5F, 1, 4, 3,
                            new Dilation(-0.10F, 0.35F, -0.30F)),
                    ModelTransform.of(sign * 1.45F, -8.85F, -0.60F, -0.36F, sign * 0.18F, sign * 0.26F));
            head.addChild("imp_sun_crest_2_" + tag,
                    ModelPartBuilder.create().uv(36, 41).cuboid(-0.5F, -3.4F, -0.5F, 1, 4, 1,
                            new Dilation(0.0F, 0.0F, 0.05F)),
                    ModelTransform.of(sign * 2.85F, -8.45F, -0.30F, -0.38F, sign * 0.24F, sign * 0.50F));
            head.addChild("imp_cheek_guard_" + tag,
                    ModelPartBuilder.create().uv(38, 32).cuboid(-2.0F, -1.5F, -1.0F, 4, 3, 2,
                            new Dilation(-0.85F, 0.45F, -0.05F)),
                    ModelTransform.of(sign * 4.55F, -3.20F, -3.55F, 0.10F, sign * 0.24F, sign * -0.14F));
            head.addChild("imp_ear_spool_" + tag,
                    ModelPartBuilder.create().uv(46, 50).cuboid(-0.5F, -1.5F, -1.5F, 1, 3, 3,
                            new Dilation(0.15F, 0.10F, 0.10F)),
                    ModelTransform.of(sign * 5.05F, -3.90F, 0.10F, 0.0F, 0.0F, 0.0F));
        }

        addImperialSweptHorn(head, "imp_horn_r", -1.0F);
        addImperialSweptHorn(head, "imp_horn_l", 1.0F);

        ModelPartData body = root.getChild("body");
        body.addChild("imp_back_sun_plate",
                ModelPartBuilder.create().uv(36, 50).cuboid(-2.0F, -2.0F, -0.5F, 4, 4, 1,
                        new Dilation(0.15F, 0.15F, 0.10F)),
                ModelTransform.of(0.0F, 4.10F, 2.43F, -0.04F, 0.0F, 0.0F));
        body.addChild("imp_back_jade_core",
                ModelPartBuilder.create().uv(48, 41).cuboid(-1.0F, -1.5F, -0.5F, 2, 3, 1,
                        new Dilation(-0.15F, -0.25F, 0.18F)),
                ModelTransform.of(0.0F, 4.10F, 2.70F, -0.04F, 0.0F, 0.0F));
        for (float sign : new float[]{-1.0F, 1.0F}) {
            String tag = sign < 0 ? "r" : "l";
            body.addChild("imp_back_clasp_" + tag,
                    ModelPartBuilder.create().uv(50, 32).cuboid(-1.0F, -1.0F, -1.0F, 2, 2, 2,
                            new Dilation(-0.30F, -0.20F, -0.35F)),
                    ModelTransform.of(sign * 2.20F, 2.05F, 2.28F, -0.10F, sign * -0.16F, sign * 0.22F));
        }

        for (float sign : new float[]{-1.0F, 1.0F}) {
            ModelPartData arm = root.getChild(sign < 0 ? "right_arm" : "left_arm");
            String tag = sign < 0 ? "r" : "l";
            ModelPartData pauldron = arm.addChild("imp_pauldron_" + tag,
                    ModelPartBuilder.create().uv(0, 32).cuboid(-2.5F, -1.5F, -3.0F, 5, 3, 6,
                            new Dilation(0.30F, 0.0F, -0.10F)),
                    ModelTransform.of(sign * 1.35F, -1.40F, 0.0F, 0.0F, 0.0F, sign * 0.24F));
            pauldron.addChild("imp_shoulder_orb_" + tag,
                    ModelPartBuilder.create().uv(40, 41).cuboid(-1.0F, -1.0F, -1.0F, 2, 2, 2,
                            new Dilation(-0.15F)),
                    ModelTransform.of(sign * 2.40F, -0.20F, 0.0F, 0.0F, 0.0F, 0.0F));
            pauldron.addChild("imp_shoulder_plume_" + tag,
                    ModelPartBuilder.create().uv(8, 50).cuboid(-0.5F, -4.0F, -1.5F, 1, 4, 3,
                            new Dilation(-0.15F, 0.15F, -0.20F)),
                    ModelTransform.of(sign * 1.65F, -1.65F, 0.0F, -0.18F, 0.0F, sign * 0.45F));
        }

        for (float sign : new float[]{-1.0F, 1.0F}) {
            ModelPartData leg = root.getChild(sign < 0 ? "right_leg" : "left_leg");
            String tag = sign < 0 ? "r" : "l";
            leg.addChild("imp_boot_spur_" + tag,
                    ModelPartBuilder.create().uv(8, 50).cuboid(-0.5F, -4.0F, -1.5F, 1, 4, 3,
                            new Dilation(-0.20F, -0.20F, -0.35F)),
                    ModelTransform.of(sign * 2.65F, 9.2F, 0.35F, -0.42F, 0.0F, sign * 0.25F));
        }
    }

    private static void buildSalarioInner(ModelPartData root) {
        ModelPartData body = root.getChild("body");
        body.addChild("imp_belt_orb",
                ModelPartBuilder.create().uv(40, 41).cuboid(-1.0F, -1.0F, -1.0F, 2, 2, 2,
                        new Dilation(-0.15F, -0.15F, -0.30F)),
                ModelTransform.of(0.0F, 10.2F, -2.75F, 0.05F, 0.0F, 0.0F));
        for (float sign : new float[]{-1.0F, 1.0F}) {
            ModelPartData leg = root.getChild(sign < 0 ? "right_leg" : "left_leg");
            String tag = sign < 0 ? "r" : "l";
            leg.addChild("imp_tasset_" + tag,
                    ModelPartBuilder.create().uv(24, 50).cuboid(-1.0F, -2.5F, -2.0F, 2, 5, 4,
                            new Dilation(-0.45F, 0.25F, 0.20F)),
                    ModelTransform.of(sign * 2.35F, 2.30F, 0.0F, 0.0F, 0.0F, sign * -0.18F));
        }
    }

    // =========================================================================
    // ETAPA V — ANORITA (Base Vanilla Pura + 8 Tentáculos Largos Articulados de Pulpo)
    // =========================================================================
    private static void buildAnoritaOuter(ModelPartData root) {
        // 1. Casco: 2 antenas/tentáculos grandes S-curvos (5 segmentos en +Y rotados en arco)
        ModelPartData head = root.getChild("head");
        addAnoritaHeadTentacle(head, "ano_tent_head_r", -1.0F);
        addAnoritaHeadTentacle(head, "ano_tent_head_l",  1.0F);

        // 2. Pechera (brazos): 2 tentáculos grandes encorvados en bíceps exteriores
        addAnoritaArmTentacle(root.getChild("right_arm"), "ano_tent_arm_r", -1.0F);
        addAnoritaArmTentacle(root.getChild("left_arm"),  "ano_tent_arm_l",  1.0F);

        // 3. Pechera (espalda): 2 tentáculos dorsales extra-largos (7 segmentos)
        ModelPartData body = root.getChild("body");
        addAnoritaBackTentacle(body, "ano_tent_back_r", -1.0F, -2.15F, 3.40F, 1.92F);
        addAnoritaBackTentacle(body, "ano_tent_back_l",  1.0F,  2.15F, 2.90F, 1.92F);

        // 4. Botas: 2 tentáculos curvos tras pantorrillas (6 segmentos)
        addAnoritaBootTentacle(root.getChild("right_leg"), "ano_tent_boot_r", -1.0F);
        addAnoritaBootTentacle(root.getChild("left_leg"),  "ano_tent_boot_l",  1.0F);
    }

    private static void buildAnoritaInner(ModelPartData root) {
        // Grebas: silueta 100% vanilla sin partes 3D extra
    }

    // =========================================================================
    // ETAPA VI — ASTRALITA CRÓMICA (Cuernos + Aurora Flotante + MoMo + Llamas Curvas)
    // =========================================================================
    private static void buildAstralitaOuter(ModelPartData root) {
        ModelPartData head = root.getChild("head");

        // Visor luminoso sutil y gema frontal baja al ras del yelmo
        head.addChild("ast_visor_light",
                ModelPartBuilder.create().uv(54, 41).cuboid(-2.0F, -0.5F, -0.5F, 4, 1, 1,
                        new Dilation(0.55F, -0.18F, -0.28F)),
                ModelTransform.of(0.0F, -5.45F, -4.90F, 0.0F, 0.0F, 0.0F));
        head.addChild("ast_crown_gem",
                ModelPartBuilder.create().uv(48, 41).cuboid(-1.0F, -1.5F, -0.5F, 2, 3, 1,
                        new Dilation(-0.20F, -0.55F, -0.10F)),
                ModelTransform.of(0.0F, -7.80F, -4.85F, -0.06F, 0.0F, 0.0F));

        // Cuernos curvos estáticos de cabeza (solo animan colores y brillo)
        addAstralitaStaticHeadHorn(head, "ast_head_horn_r", -1.0F);
        addAstralitaStaticHeadHorn(head, "ast_head_horn_l",  1.0F);

        // Aurora cósmica flotante directa y nivelada sobre cabeza (octágono regular horizontal con vaivén vertical)
        ModelPartData haloRing = head.addChild("ast_halo_ring",
                ModelPartBuilder.create(),
                ModelTransform.of(0.0F, -12.05F, 0.0F, -MathHelper.HALF_PI, 0.0F, 0.0F));
        haloRing.addChild("ast_halo_top",
                ModelPartBuilder.create().uv(54, 41).cuboid(-1.5F, -0.5F, -0.5F, 3, 1, 1,
                        new Dilation(0.16F, -0.12F, -0.12F)),
                ModelTransform.of(0.0F, -3.85F, 0.0F, 0.0F, 0.0F, 0.0F));
        haloRing.addChild("ast_halo_top_gem",
                ModelPartBuilder.create().uv(40, 41).cuboid(-1.0F, -1.0F, -1.0F, 2, 2, 2,
                        new Dilation(-0.30F, -0.30F, -0.42F)),
                ModelTransform.of(0.0F, -3.95F, 0.0F, 0.0F, 0.0F, 0.7853982F));
        haloRing.addChild("ast_halo_bot",
                ModelPartBuilder.create().uv(54, 41).cuboid(-1.5F, -0.5F, -0.5F, 3, 1, 1,
                        new Dilation(0.16F, -0.12F, -0.12F)),
                ModelTransform.of(0.0F, 3.85F, 0.0F, 0.0F, 0.0F, 0.0F));
        haloRing.addChild("ast_halo_bot_gem",
                ModelPartBuilder.create().uv(40, 41).cuboid(-1.0F, -1.0F, -1.0F, 2, 2, 2,
                        new Dilation(-0.30F, -0.30F, -0.42F)),
                ModelTransform.of(0.0F, 3.95F, 0.0F, 0.0F, 0.0F, 0.7853982F));
        for (float sign : new float[]{-1.0F, 1.0F}) {
            String tag = sign < 0 ? "r" : "l";
            haloRing.addChild("ast_halo_side_" + tag,
                    ModelPartBuilder.create().uv(54, 41).cuboid(-1.5F, -0.5F, -0.5F, 3, 1, 1,
                            new Dilation(0.16F, -0.12F, -0.12F)),
                    ModelTransform.of(sign * 3.85F, 0.0F, 0.0F, 0.0F, 0.0F, MathHelper.HALF_PI));
            haloRing.addChild("ast_halo_side_gem_" + tag,
                    ModelPartBuilder.create().uv(40, 41).cuboid(-1.0F, -1.0F, -1.0F, 2, 2, 2,
                            new Dilation(-0.30F, -0.30F, -0.42F)),
                    ModelTransform.of(sign * 3.95F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7853982F));
        }
        int arcIdx = 0;
        for (float sx : new float[]{-1.0F, 1.0F}) {
            for (float sy : new float[]{-1.0F, 1.0F}) {
                float roll = (sx * sy < 0) ? -0.7853982F : 0.7853982F;
                haloRing.addChild("ast_halo_arc_" + (arcIdx++),
                        ModelPartBuilder.create().uv(36, 41).cuboid(-0.5F, -1.5F, -0.5F, 1, 3, 1,
                                new Dilation(-0.12F, 0.16F, -0.12F)),
                        ModelTransform.of(sx * 2.722F, sy * 2.722F, 0.0F, 0.0F, 0.0F, roll));
            }
        }

        // Pecho: sigilo rúnico luminoso al ras con las letras "MoMo" (dentro del peto vanilla) y estrella dorsal
        ModelPartData body = root.getChild("body");
        ModelPartData momo = body.addChild("ast_momo_sigil",
                ModelPartBuilder.create(),
                ModelTransform.pivot(0.0F, 0.70F, -2.625F));
        // M superior (Zona A)
        addMomoStroke(momo, "m1_l",  54, 41, -1.60F, 2.25F, 0.21F, 0.95F,  0.00F);
        addMomoStroke(momo, "m1_r",  54, 41,  1.60F, 2.25F, 0.21F, 0.95F,  0.00F);
        addMomoStroke(momo, "m1_dl", 54, 41, -0.76F, 1.98F, 0.19F, 0.96F, -0.66F);
        addMomoStroke(momo, "m1_dr", 54, 41,  0.76F, 1.98F, 0.19F, 0.96F,  0.66F);
        // Primera 'o' (Zona B)
        addMomoStroke(momo, "o1_t",  40, 41,  0.00F, 3.85F, 0.78F, 0.19F,  0.00F);
        addMomoStroke(momo, "o1_b",  40, 41,  0.00F, 5.15F, 0.78F, 0.19F,  0.00F);
        addMomoStroke(momo, "o1_l",  40, 41, -0.72F, 4.50F, 0.19F, 0.55F,  0.00F);
        addMomoStroke(momo, "o1_r",  40, 41,  0.72F, 4.50F, 0.19F, 0.55F,  0.00F);
        // M inferior (Zona C)
        addMomoStroke(momo, "m2_l",  36, 41, -1.52F, 6.95F, 0.20F, 0.95F,  0.00F);
        addMomoStroke(momo, "m2_r",  36, 41,  1.52F, 6.95F, 0.20F, 0.95F,  0.00F);
        addMomoStroke(momo, "m2_dl", 36, 41, -0.72F, 6.68F, 0.18F, 0.94F, -0.65F);
        addMomoStroke(momo, "m2_dr", 36, 41,  0.72F, 6.68F, 0.18F, 0.94F,  0.65F);
        // Segunda 'o' (Zona A)
        addMomoStroke(momo, "o2_t",  54, 41,  0.00F, 8.55F, 0.74F, 0.18F,  0.00F);
        addMomoStroke(momo, "o2_b",  54, 41,  0.00F, 9.75F, 0.74F, 0.18F,  0.00F);
        addMomoStroke(momo, "o2_l",  54, 41, -0.68F, 9.15F, 0.18F, 0.50F,  0.00F);
        addMomoStroke(momo, "o2_r",  54, 41,  0.68F, 9.15F, 0.18F, 0.50F,  0.00F);

        body.addChild("ast_back_star_lamp",
                ModelPartBuilder.create().uv(40, 41).cuboid(-1.0F, -1.0F, -1.0F, 2, 2, 2,
                        new Dilation(-0.12F, -0.12F, -0.38F)),
                ModelTransform.of(0.0F, 5.85F, 2.38F, -0.04F, 0.0F, 0.785F));

        // Espalda: 2 pinchos grandes (chicos en reposo, largos hacia el frente al pelear) y 2 chicos debajo
        addAstralitaBigBackFlame(body, "ast_back_flame_big_r", -1.0F);
        addAstralitaBigBackFlame(body, "ast_back_flame_big_l",  1.0F);
        addAstralitaLowerBackFlame(body, "ast_back_flame_low_r", -1.0F);
        addAstralitaLowerBackFlame(body, "ast_back_flame_low_l",  1.0F);

        // Hombros (brazos limpios): hombreras estilizadas, llama principal + 4 flamas pequeñas arriba (adelante/atrás)
        for (float sign : new float[]{-1.0F, 1.0F}) {
            ModelPartData arm = root.getChild(sign < 0 ? "right_arm" : "left_arm");
            String tag = sign < 0 ? "r" : "l";
            arm.addChild("ast_pauldron_" + tag,
                    ModelPartBuilder.create().uv(0, 32).cuboid(-2.5F, -1.5F, -3.0F, 5, 3, 6,
                            new Dilation(0.12F, -0.22F, -0.25F)),
                    ModelTransform.of(sign * 0.90F, -1.32F, 0.0F, 0.0F, 0.0F, sign * 0.12F));
            addAstralitaShoulderFlame(arm, "ast_sh_flame_" + tag, sign);
            addAstralitaShoulderMiniFlame(arm, "ast_sh_front_0_" + tag, sign * 2.25F, -2.05F, -1.50F,  0.08F, sign, 0.26F, -0.34F, 0.64F);
            addAstralitaShoulderMiniFlame(arm, "ast_sh_front_1_" + tag, sign * 1.20F, -2.18F, -2.35F,  0.10F, sign, 0.18F, -0.24F, 0.50F);
            addAstralitaShoulderMiniFlame(arm, "ast_sh_back_0_"  + tag, sign * 2.25F, -2.05F,  1.50F, -0.08F, sign, 0.26F, -0.34F, 0.64F);
            addAstralitaShoulderMiniFlame(arm, "ast_sh_back_1_"  + tag, sign * 1.20F, -2.18F,  2.35F, -0.10F, sign, 0.18F, -0.24F, 0.50F);
            addAstralitaShoulderMiniFlame(arm, "ast_sh_side_0_"  + tag, sign * 3.42F, -0.85F, -0.45F,  0.05F, sign, 0.92F, -0.68F, 0.68F);
            addAstralitaShoulderMiniFlame(arm, "ast_sh_side_1_"  + tag, sign * 3.45F,  0.35F,  0.45F, -0.05F, sign, 0.98F, -0.72F, 0.58F);
        }
    }

    private static void buildAstralitaInner(ModelPartData root) {
        // Grebas: silueta vanilla limpia (sin picos ni llamas laterales en piernas)
    }

    private static void addAstralitaStaticHeadHorn(ModelPartData head, String name, float sign) {
        ModelPartData base = head.addChild(name,
                ModelPartBuilder.create().uv(54, 41).cuboid(-0.5F, -2.8F, -0.5F, 1, 3, 1,
                        new Dilation(0.24F, 0.05F, 0.24F)),
                ModelTransform.of(sign * 4.55F, -5.35F, -2.15F, 0.12F, sign * -0.12F, sign * 0.44F));
        ModelPartData mid = base.addChild("mid",
                ModelPartBuilder.create().uv(40, 41).cuboid(-1.0F, -2.6F, -1.0F, 2, 3, 2,
                        new Dilation(-0.42F, -0.15F, -0.42F)),
                ModelTransform.of(0.0F, -2.60F, 0.0F, 0.10F, 0.0F, sign * -0.58F));
        mid.addChild("tip",
                ModelPartBuilder.create().uv(36, 41).cuboid(-0.5F, -2.3F, -0.5F, 1, 3, 1,
                        new Dilation(-0.10F, -0.35F, -0.10F)),
                ModelTransform.of(0.0F, -2.20F, 0.0F, 0.08F, 0.0F, sign * -0.78F));
    }

    private static void addMomoStroke(
            ModelPartData parent,
            String name,
            int u,
            int v,
            float cx,
            float cy,
            float halfW,
            float halfH,
            float roll
    ) {
        parent.addChild(name,
                ModelPartBuilder.create().uv(u, v).cuboid(-0.5F, -0.5F, -0.5F, 1, 1, 1,
                        new Dilation(halfW - 0.5F, halfH - 0.5F, -0.46F)),
                ModelTransform.of(cx, cy, 0.0F, 0.0F, 0.0F, roll));
    }

    private static void addAstralitaShoulderFlame(ModelPartData arm, String name, float sign) {
        ModelPartData seg0 = arm.addChild(name,
                ModelPartBuilder.create().uv(54, 41).cuboid(-1.0F, -2.8F, -1.0F, 2, 3, 2,
                        new Dilation(-0.22F, 0.05F, -0.22F)),
                ModelTransform.of(sign * 2.05F, -2.02F, 0.0F, 0.0F, 0.0F, sign * 0.42F));
        ModelPartData seg1 = seg0.addChild("seg1",
                ModelPartBuilder.create().uv(40, 41).cuboid(-1.0F, -2.4F, -1.0F, 2, 3, 2,
                        new Dilation(-0.38F, -0.15F, -0.38F)),
                ModelTransform.of(0.0F, -2.55F, 0.0F, 0.04F, 0.0F, sign * -0.52F));
        seg1.addChild("seg2",
                ModelPartBuilder.create().uv(36, 41).cuboid(-0.5F, -2.0F, -0.5F, 1, 2, 1,
                        new Dilation(-0.12F, 0.05F, -0.12F)),
                ModelTransform.of(0.0F, -2.15F, 0.0F, 0.04F, 0.0F, sign * -0.48F));
    }

    private static void addAstralitaShoulderMiniFlame(
            ModelPartData arm,
            String name,
            float px,
            float py,
            float pz,
            float pitch,
            float sign,
            float outRoll,
            float curveBackRoll,
            float size
    ) {
        ModelPartData seg0 = arm.addChild(name,
                ModelPartBuilder.create().uv(54, 41).cuboid(-0.5F, -2.0F, -0.5F, 1, 2, 1,
                        new Dilation(0.12F * size, (1.15F * size) - 1.0F, 0.12F * size)),
                ModelTransform.of(px, py, pz, pitch, 0.0F, sign * outRoll));
        seg0.addChild("seg1",
                ModelPartBuilder.create().uv(36, 41).cuboid(-0.5F, -2.0F, -0.5F, 1, 2, 1,
                        new Dilation(-0.18F + 0.08F * size, (1.05F * size) - 1.0F, -0.18F + 0.08F * size)),
                ModelTransform.of(0.0F, -1.95F * size, 0.0F, pitch * 0.5F, 0.0F, sign * curveBackRoll));
    }

    private static void addAstralitaBigBackFlame(ModelPartData body, String name, float sign) {
        ModelPartData seg0 = body.addChild(name,
                ModelPartBuilder.create().uv(54, 41).cuboid(-1.0F, -4.5F, -1.0F, 2, 5, 2,
                        new Dilation(-0.24F, -0.10F, -0.28F)),
                ModelTransform.of(sign * 1.10F, 4.95F, 2.58F,
                        AST_BACK_IDLE_PITCH[0], sign * AST_BACK_IDLE_YAW[0], sign * AST_BACK_IDLE_ROLL[0]));
        ModelPartData seg1 = seg0.addChild("seg1",
                ModelPartBuilder.create().uv(54, 41).cuboid(-1.0F, -4.9F, -1.0F, 2, 5, 2,
                        new Dilation(-0.18F, -0.05F, -0.24F)),
                ModelTransform.of(0.0F, -4.20F, 0.0F,
                        AST_BACK_IDLE_PITCH[1], sign * AST_BACK_IDLE_YAW[1], sign * AST_BACK_IDLE_ROLL[1]));
        ModelPartData seg2 = seg1.addChild("seg2",
                ModelPartBuilder.create().uv(40, 41).cuboid(-1.0F, -5.0F, -1.0F, 2, 5, 2,
                        new Dilation(-0.24F, 0.05F, -0.28F)),
                ModelTransform.of(0.0F, -4.60F, 0.0F,
                        AST_BACK_IDLE_PITCH[2], sign * AST_BACK_IDLE_YAW[2], sign * AST_BACK_IDLE_ROLL[2]));
        ModelPartData seg3 = seg2.addChild("seg3",
                ModelPartBuilder.create().uv(40, 41).cuboid(-1.0F, -4.8F, -1.0F, 2, 5, 2,
                        new Dilation(-0.34F, 0.05F, -0.36F)),
                ModelTransform.of(0.0F, -4.80F, 0.0F,
                        AST_BACK_IDLE_PITCH[3], sign * AST_BACK_IDLE_YAW[3], sign * AST_BACK_IDLE_ROLL[3]));
        seg3.addChild("seg4",
                ModelPartBuilder.create().uv(36, 41).cuboid(-0.5F, -3.9F, -0.5F, 1, 4, 1,
                        new Dilation(-0.08F, 0.05F, -0.10F)),
                ModelTransform.of(0.0F, -4.60F, 0.0F,
                        AST_BACK_IDLE_PITCH[4], sign * AST_BACK_IDLE_YAW[4], sign * AST_BACK_IDLE_ROLL[4]));
    }

    private static void addAstralitaLowerBackFlame(ModelPartData body, String name, float sign) {
        ModelPartData seg0 = body.addChild(name,
                ModelPartBuilder.create().uv(54, 41).cuboid(-0.5F, -2.3F, -0.5F, 1, 2, 1,
                        new Dilation(0.18F, 0.20F, 0.14F)),
                ModelTransform.of(sign * 0.95F, 7.25F, 2.58F, -0.30F, 0.0F, sign * 1.56F));
        ModelPartData seg1 = seg0.addChild("seg1",
                ModelPartBuilder.create().uv(40, 41).cuboid(-0.5F, -2.2F, -0.5F, 1, 2, 1,
                        new Dilation(0.06F, 0.15F, 0.04F)),
                ModelTransform.of(0.0F, -2.15F, 0.0F, -0.06F, 0.0F, sign * -0.44F));
        seg1.addChild("seg2",
                ModelPartBuilder.create().uv(36, 41).cuboid(-0.5F, -2.0F, -0.5F, 1, 2, 1,
                        new Dilation(-0.14F, 0.05F, -0.14F)),
                ModelTransform.of(0.0F, -2.05F, 0.0F, 0.04F, 0.0F, sign * -0.54F));
    }

    // =========================================================================
    // CONSTRUCTORES REUTILIZABLES DE PARTES ARTICULADAS
    // =========================================================================
    private static void addImperialSweptHorn(ModelPartData head, String name, float sign) {
        ModelPartData base = head.addChild(name + "_base",
                ModelPartBuilder.create()
                        .uv(50, 32).cuboid(-1.0F, -1.5F, -1.0F, 2, 2, 2, new Dilation(-0.10F))
                        .uv(28, 41).cuboid(-1.0F, -3.5F, -1.0F, 2, 4, 2, new Dilation(-0.22F, -0.10F, -0.22F)),
                ModelTransform.of(sign * 4.85F, -5.80F, -0.45F, -0.18F, sign * 0.14F, sign * 0.86F));
        ModelPartData mid = base.addChild(name + "_mid",
                ModelPartBuilder.create()
                        .uv(28, 41).cuboid(-1.0F, -3.4F, -1.0F, 2, 4, 2, new Dilation(-0.36F, -0.20F, -0.36F)),
                ModelTransform.of(0.0F, -3.20F, 0.0F, 0.35F, 0.0F, sign * -0.62F));
        mid.addChild(name + "_tip",
                ModelPartBuilder.create()
                        .uv(36, 41).cuboid(-0.5F, -3.2F, -0.5F, 1, 4, 1, new Dilation(0.0F, -0.35F, 0.0F)),
                ModelTransform.of(0.0F, -3.10F, 0.0F, 0.28F, 0.0F, sign * -0.66F));
    }

    /** Antena tentacular grande S-curva en 5 segmentos sobre +Y sobre el casco de Anorita. */
    private static void addAnoritaHeadTentacle(ModelPartData head, String name, float sign) {
        ModelPartData seg0 = head.addChild(name,
                ModelPartBuilder.create().uv(10, 34).cuboid(-1.0F, 0.0F, -1.0F, 2, 3, 2,
                        new Dilation(0.10F, 0.05F, 0.10F)),
                ModelTransform.of(sign * 4.35F, -6.30F, -0.15F, HEAD_TENT_PITCH[0], 0.0F, -sign * HEAD_TENT_ROLL[0]));
        ModelPartData seg1 = seg0.addChild("seg1",
                ModelPartBuilder.create().uv(10, 34).cuboid(-1.0F, -0.25F, -1.0F, 2, 3, 2,
                        new Dilation(-0.04F, 0.05F, -0.04F)),
                ModelTransform.of(0.0F, 2.60F, 0.0F, HEAD_TENT_PITCH[1], 0.0F, -sign * HEAD_TENT_ROLL[1]));
        ModelPartData seg2 = seg1.addChild("seg2",
                ModelPartBuilder.create().uv(20, 34).cuboid(-1.0F, -0.25F, -1.0F, 2, 3, 2,
                        new Dilation(-0.18F, 0.02F, -0.18F)),
                ModelTransform.of(0.0F, 2.55F, 0.0F, HEAD_TENT_PITCH[2], 0.0F, -sign * HEAD_TENT_ROLL[2]));
        ModelPartData seg3 = seg2.addChild("seg3",
                ModelPartBuilder.create().uv(20, 34).cuboid(-1.0F, -0.25F, -1.0F, 2, 3, 2,
                        new Dilation(-0.32F, -0.02F, -0.32F)),
                ModelTransform.of(0.0F, 2.45F, 0.0F, HEAD_TENT_PITCH[3], 0.0F, -sign * HEAD_TENT_ROLL[3]));
        seg3.addChild("seg4",
                ModelPartBuilder.create().uv(36, 34).cuboid(-0.5F, -0.20F, -0.5F, 1, 3, 1,
                        new Dilation(0.02F, -0.10F, 0.02F)),
                ModelTransform.of(0.0F, 2.35F, 0.0F, HEAD_TENT_PITCH[4], 0.0F, -sign * HEAD_TENT_ROLL[4]));
    }

    private static void addAnoritaArmTentacle(ModelPartData arm, String name, float sign) {
        buildLongTaperedTentacle(arm, name, sign * 2.28F, 1.80F, 1.32F, sign, ARM_TENT_PITCH, ARM_TENT_ROLL, false, 0.08F, 1.02F);
    }

    private static void addAnoritaBackTentacle(ModelPartData body, String name, float sign, float px, float py, float pz) {
        buildLongTaperedTentacle(body, name, px, py, pz, sign, BACK_TENT_PITCH, BACK_TENT_ROLL, true, 0.22F, 1.12F);
    }

    private static void addAnoritaBootTentacle(ModelPartData leg, String name, float sign) {
        buildLongTaperedTentacle(leg, name, sign * 2.10F, 5.60F, 2.15F, sign, BOOT_TENT_PITCH, BOOT_TENT_ROLL, false, 0.00F, 0.90F);
    }

    /**
     * Construye un tentáculo largo y robusto de pulpo en 6 segmentos (brazos/botas) o 7 segmentos
     * (espalda) sobre +Y local, con pivotes superpuestos para curvarse sin grietas ni huecos.
     */
    private static void buildLongTaperedTentacle(
            ModelPartData parent,
            String name,
            float px,
            float py,
            float pz,
            float sign,
            float[] pitchCurve,
            float[] rollCurve,
            boolean sevenSegments,
            float widthBonus,
            float stepScale
    ) {
        ModelPartData cur = parent.addChild(name,
                ModelPartBuilder.create().uv(0, 34).cuboid(-1.0F, 0.0F, -1.0F, 2, 4, 2,
                        new Dilation(0.16F + widthBonus, 0.08F, 0.16F + widthBonus)),
                ModelTransform.of(px, py, pz, pitchCurve[0], 0.0F, -sign * rollCurve[0]));

        cur = cur.addChild("seg1",
                ModelPartBuilder.create().uv(10, 34).cuboid(-1.0F, -0.30F, -1.0F, 2, 3, 2,
                        new Dilation(0.02F + widthBonus * 0.85F, 0.28F * stepScale, 0.02F + widthBonus * 0.85F)),
                ModelTransform.of(0.0F, 3.50F * stepScale, 0.0F, pitchCurve[1], 0.0F, -sign * rollCurve[1]));

        cur = cur.addChild("seg2",
                ModelPartBuilder.create().uv(10, 34).cuboid(-1.0F, -0.30F, -1.0F, 2, 3, 2,
                        new Dilation(-0.12F + widthBonus * 0.70F, 0.24F * stepScale, -0.12F + widthBonus * 0.70F)),
                ModelTransform.of(0.0F, 3.05F * stepScale, 0.0F, pitchCurve[2], 0.0F, -sign * rollCurve[2]));

        int idx = 3;
        if (sevenSegments) {
            cur = cur.addChild("seg" + idx,
                    ModelPartBuilder.create().uv(20, 34).cuboid(-1.0F, -0.30F, -1.0F, 2, 3, 2,
                            new Dilation(-0.24F + widthBonus * 0.55F, 0.20F * stepScale, -0.24F + widthBonus * 0.55F)),
                    ModelTransform.of(0.0F, 2.90F * stepScale, 0.0F, pitchCurve[idx], 0.0F, -sign * rollCurve[idx]));
            idx++;
        }

        cur = cur.addChild("seg" + idx,
                ModelPartBuilder.create().uv(30, 34).cuboid(-0.5F, -0.25F, -0.5F, 1, 3, 1,
                        new Dilation(0.14F + widthBonus * 0.40F, 0.14F * stepScale, 0.14F + widthBonus * 0.40F)),
                ModelTransform.of(0.0F, (sevenSegments ? 2.80F : 2.90F) * stepScale, 0.0F,
                        pitchCurve[idx], 0.0F, -sign * rollCurve[idx]));
        idx++;

        cur = cur.addChild("seg" + idx,
                ModelPartBuilder.create().uv(30, 34).cuboid(-0.5F, -0.25F, -0.5F, 1, 3, 1,
                        new Dilation(0.04F + widthBonus * 0.25F, 0.06F * stepScale, 0.04F + widthBonus * 0.25F)),
                ModelTransform.of(0.0F, 2.70F * stepScale, 0.0F, pitchCurve[idx], 0.0F, -sign * rollCurve[idx]));
        idx++;

        cur.addChild("seg" + idx,
                ModelPartBuilder.create().uv(36, 34).cuboid(-0.5F, -0.20F, -0.5F, 1, 3, 1,
                        new Dilation(-0.04F + widthBonus * 0.15F, 0.02F * stepScale, -0.04F + widthBonus * 0.15F)),
                ModelTransform.of(0.0F, 2.55F * stepScale, 0.0F, pitchCurve[idx], 0.0F, -sign * rollCurve[idx]));
    }
}
