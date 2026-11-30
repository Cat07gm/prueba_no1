package pruebano1.modid.client;

import net.minecraft.client.sound.StaticSound;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.BufferUtils;
import pruebano1.modid.Prueba_no1;

import javax.sound.sampled.AudioFormat;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.concurrent.CompletableFuture;

/**
 * Sintetizador PCM en memoria para los sonidos digitales de glitch de Anti-Lon Terry
 * cuando no exista un archivo .ogg personalizado que los sobrescriba.
 */
public final class AntiGlitchAudioSynthesizer {

    private static final float SAMPLE_RATE = 44100.0F;
    private static final AudioFormat MONO_16BIT_PCM = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);

    private static final Identifier WAVE_SOUND_ID = Identifier.of(Prueba_no1.MOD_ID, "anti_glitch_wave");
    private static final Identifier IMPACT_SOUND_ID = Identifier.of(Prueba_no1.MOD_ID, "anti_glitch_impact");
    private static final Identifier GLITCH_1_SOUND_ID = Identifier.of(Prueba_no1.MOD_ID, "anti_lon_terry_glitch_1");
    private static final Identifier GLITCH_2_SOUND_ID = Identifier.of(Prueba_no1.MOD_ID, "anti_lon_terry_glitch_2");
    private static final Identifier GLITCH_3_SOUND_ID = Identifier.of(Prueba_no1.MOD_ID, "anti_lon_terry_glitch_3");
    private static final Identifier GLITCH_4_SOUND_ID = Identifier.of(Prueba_no1.MOD_ID, "anti_lon_terry_glitch_4");
    private static final Identifier CRUNCH_SOUND_ID = Identifier.of(Prueba_no1.MOD_ID, "anti_hand_crunch");

    private static final Identifier WAVE_SOUND_PATH = Identifier.of(Prueba_no1.MOD_ID, "sounds/anti_glitch_wave.ogg");
    private static final Identifier IMPACT_SOUND_PATH = Identifier.of(Prueba_no1.MOD_ID, "sounds/anti_glitch_impact.ogg");
    private static final Identifier GLITCH_1_SOUND_PATH = Identifier.of(Prueba_no1.MOD_ID, "sounds/anti_lon_terry_glitch_1.ogg");
    private static final Identifier GLITCH_2_SOUND_PATH = Identifier.of(Prueba_no1.MOD_ID, "sounds/anti_lon_terry_glitch_2.ogg");
    private static final Identifier GLITCH_3_SOUND_PATH = Identifier.of(Prueba_no1.MOD_ID, "sounds/anti_lon_terry_glitch_3.ogg");
    private static final Identifier GLITCH_4_SOUND_PATH = Identifier.of(Prueba_no1.MOD_ID, "sounds/anti_lon_terry_glitch_4.ogg");
    private static final Identifier CRUNCH_SOUND_PATH = Identifier.of(Prueba_no1.MOD_ID, "sounds/anti_hand_crunch.ogg");

    private AntiGlitchAudioSynthesizer() {
    }

    public static boolean isProceduralSoundId(Identifier id) {
        return WAVE_SOUND_ID.equals(id)
                || IMPACT_SOUND_ID.equals(id)
                || GLITCH_1_SOUND_ID.equals(id)
                || GLITCH_2_SOUND_ID.equals(id)
                || GLITCH_3_SOUND_ID.equals(id)
                || GLITCH_4_SOUND_ID.equals(id)
                || CRUNCH_SOUND_ID.equals(id);
    }

    public static boolean isProceduralSoundPath(Identifier path) {
        return WAVE_SOUND_PATH.equals(path)
                || IMPACT_SOUND_PATH.equals(path)
                || GLITCH_1_SOUND_PATH.equals(path)
                || GLITCH_2_SOUND_PATH.equals(path)
                || GLITCH_3_SOUND_PATH.equals(path)
                || GLITCH_4_SOUND_PATH.equals(path)
                || CRUNCH_SOUND_PATH.equals(path);
    }

    public static CompletableFuture<StaticSound> supplyStaticSoundAsync(Identifier path) {
        if (CRUNCH_SOUND_PATH.equals(path)) {
            return CompletableFuture.supplyAsync(
                    AntiGlitchAudioSynthesizer::createBoneCrunchSound,
                    Util.getDownloadWorkerExecutor()
            );
        }
        final int fastGlitchVariant;
        if (GLITCH_1_SOUND_PATH.equals(path)) {
            fastGlitchVariant = 1;
        } else if (GLITCH_2_SOUND_PATH.equals(path)) {
            fastGlitchVariant = 2;
        } else if (GLITCH_3_SOUND_PATH.equals(path)) {
            fastGlitchVariant = 3;
        } else if (GLITCH_4_SOUND_PATH.equals(path)) {
            fastGlitchVariant = 4;
        } else {
            fastGlitchVariant = 0;
        }
        boolean impact = IMPACT_SOUND_PATH.equals(path);
        return CompletableFuture.supplyAsync(
                () -> {
                    if (fastGlitchVariant > 0) {
                        return createFastGlitchSound(fastGlitchVariant);
                    }
                    return impact ? createImpactSound() : createWaveSound();
                },
                Util.getDownloadWorkerExecutor()
        );
    }

    private static StaticSound createWaveSound() {
        double durationSec = 2.65D;
        int totalSamples = (int) (SAMPLE_RATE * durationSec);
        ByteBuffer buffer = BufferUtils.createByteBuffer(totalSamples * 2);
        buffer.order(ByteOrder.LITTLE_ENDIAN);

        int lfsr = 0x5A39C1D7;
        double phaseCarrier = 0.0D;
        double phaseSub = 0.0D;
        double phaseMod = 0.0D;
        double heldSample = 0.0D;
        int holdCounter = 0;

        for (int i = 0; i < totalSamples; i++) {
            double t = i / (double) SAMPLE_RATE;
            double normT = i / (double) totalSamples;

            // Generador pseudoaleatorio rápido (LFSR) para estática digital
            int bit = ((lfsr >>> 0) ^ (lfsr >>> 2) ^ (lfsr >>> 3) ^ (lfsr >>> 5)) & 1;
            lfsr = (lfsr >>> 1) | (bit << 30);
            double white = ((lfsr & 0xFFFF) / 32768.0D) - 1.0D;

            // Segmentación temporal del evento de 2.65s
            int sliceIdx = (int) (t * 14.0D);
            double sliceHash = Math.sin(sliceIdx * 91.7D + 1.3D);

            double freqCarrier;
            if (t < 0.20D) {
                // Desgarro inicial de señal
                freqCarrier = 980.0D - (t / 0.20D) * 620.0D;
            } else if (t < 1.55D) {
                // Saltos corruptos de tono + modulación áspera
                double base = (sliceHash > 0.25D) ? 740.0D : (sliceHash < -0.25D ? 310.0D : 515.0D);
                freqCarrier = base + Math.sin(t * 78.0D) * 145.0D;
            } else {
                // Eco bitcrushed tipo error arpegiado
                int step = (int) ((t - 1.55D) * 11.0D) % 4;
                freqCarrier = switch (step) {
                    case 0 -> 660.0D;
                    case 1 -> 440.0D;
                    case 2 -> 880.0D;
                    default -> 290.0D;
                };
            }

            double subFreq = 64.0D - normT * 26.0D;
            double modFreq = 37.0D + (sliceIdx % 5) * 19.0D;

            phaseCarrier += (Math.PI * 2.0D * freqCarrier) / SAMPLE_RATE;
            phaseSub += (Math.PI * 2.0D * subFreq) / SAMPLE_RATE;
            phaseMod += (Math.PI * 2.0D * modFreq) / SAMPLE_RATE;

            double squareLike = Math.tanh(Math.sin(phaseCarrier + Math.sin(phaseMod) * 1.9D) * 3.0D);
            double sub = Math.sin(phaseSub);

            // Bitcrush ligero en etapas de error
            double raw = squareLike * 0.42D + sub * 0.34D + white * (t < 1.65D ? 0.32D : 0.16D);
            double quantStep = 1.0D / 18.0D;
            double crushed = Math.round(raw / quantStep) * quantStep;

            // Sample-and-hold irregular (efecto de búfer congelado)
            if (holdCounter <= 0) {
                boolean stutterWindow = (t > 0.16D && t < 1.85D) && (Math.abs(sliceHash) > 0.38D);
                holdCounter = stutterWindow ? (14 + ((lfsr >>> 8) & 63)) : 1;
                heldSample = crushed;
            } else {
                holdCounter--;
            }

            double out = (holdCounter > 1 ? heldSample : crushed);

            // Micro-cortes silenciosos para acentuar el tartamudeo digital
            if (t > 0.25D && t < 1.80D && ((i / 1320) % 11 == 4)) {
                out *= 0.12D;
            }

            double env = computeEnvelope(i, totalSamples, (int) (SAMPLE_RATE * 0.012D), (int) (SAMPLE_RATE * 0.38D));
            double limited = Math.tanh(out * 1.35D) * env * 0.68D;

            short pcm = (short) Math.max(-32767, Math.min(32767, Math.round(limited * 32767.0D)));
            buffer.putShort(pcm);
        }

        buffer.rewind();
        return new StaticSound(buffer, MONO_16BIT_PCM);
    }

    private static StaticSound createImpactSound() {
        double durationSec = 0.64D;
        int totalSamples = (int) (SAMPLE_RATE * durationSec);
        ByteBuffer buffer = BufferUtils.createByteBuffer(totalSamples * 2);
        buffer.order(ByteOrder.LITTLE_ENDIAN);

        int lfsr = 0x3C9E2B41;
        double phaseSub = 0.0D;
        double phaseTear = 0.0D;
        double held = 0.0D;
        int hold = 0;

        for (int i = 0; i < totalSamples; i++) {
            double t = i / (double) SAMPLE_RATE;
            double normT = i / (double) totalSamples;

            int bit = ((lfsr >>> 0) ^ (lfsr >>> 2) ^ (lfsr >>> 3) ^ (lfsr >>> 5)) & 1;
            lfsr = (lfsr >>> 1) | (bit << 30);
            double white = ((lfsr & 0xFFFF) / 32768.0D) - 1.0D;

            double subFreq = 135.0D * Math.pow(0.28D, normT);
            double tearFreq = 860.0D - normT * 580.0D + Math.sin(t * 140.0D) * 180.0D;

            phaseSub += (Math.PI * 2.0D * subFreq) / SAMPLE_RATE;
            phaseTear += (Math.PI * 2.0D * tearFreq) / SAMPLE_RATE;

            double raw = Math.sin(phaseSub) * 0.55D
                    + Math.tanh(Math.sin(phaseTear) * 2.8D) * 0.35D * (1.0D - normT * 0.6D)
                    + white * 0.30D * (1.0D - normT);

            if (hold <= 0) {
                hold = (normT > 0.12D && normT < 0.65D) ? (8 + ((lfsr >>> 6) & 31)) : 1;
                held = Math.round(raw * 16.0D) / 16.0D;
            } else {
                hold--;
            }

            double env = computeEnvelope(i, totalSamples, (int) (SAMPLE_RATE * 0.008D), (int) (SAMPLE_RATE * 0.24D));
            double limited = Math.tanh(held * 1.45D) * env * 0.66D;

            short pcm = (short) Math.max(-32767, Math.min(32767, Math.round(limited * 32767.0D)));
            buffer.putShort(pcm);
        }

        buffer.rewind();
        return new StaticSound(buffer, MONO_16BIT_PCM);
    }

    private static StaticSound createFastGlitchSound(int variant) {
        double durationSec = switch (variant) {
            case 1 -> 0.20D;
            case 2 -> 0.24D;
            case 3 -> 0.18D;
            default -> 0.26D;
        };
        int totalSamples = (int) (SAMPLE_RATE * durationSec);
        ByteBuffer buffer = BufferUtils.createByteBuffer(totalSamples * 2);
        buffer.order(ByteOrder.LITTLE_ENDIAN);

        int lfsr = switch (variant) {
            case 1 -> 0x4E91A2B7;
            case 2 -> 0x73D25F19;
            case 3 -> 0x2B8C9E4D;
            default -> 0x6A1F48D3;
        };

        double phaseCarrier = 0.0D;
        double phaseMod = 0.0D;
        double phaseAux = 0.0D;
        double heldSample = 0.0D;
        int holdCounter = 0;

        for (int i = 0; i < totalSamples; i++) {
            double t = i / (double) SAMPLE_RATE;
            double normT = i / (double) totalSamples;

            int bit = ((lfsr >>> 0) ^ (lfsr >>> 2) ^ (lfsr >>> 3) ^ (lfsr >>> 5)) & 1;
            lfsr = (lfsr >>> 1) | (bit << 30);
            double white = ((lfsr & 0xFFFF) / 32768.0D) - 1.0D;

            double raw;
            if (variant == 1) {
                // Variante 1 (0.20s): Desgarro FM rápido + bitcrush 4-bit + 3 micro-cortes tartamudos
                double freqCarrier = normT < 0.34D
                        ? 1480.0D - (normT / 0.34D) * 1090.0D
                        : (normT < 0.68D ? 390.0D + ((normT - 0.34D) / 0.34D) * 1570.0D : 1960.0D - (normT - 0.68D) * 1400.0D);
                double freqMod = 165.0D + Math.sin(t * 210.0D) * 90.0D;
                phaseCarrier += (Math.PI * 2.0D * freqCarrier) / SAMPLE_RATE;
                phaseMod += (Math.PI * 2.0D * freqMod) / SAMPLE_RATE;

                double fmSquare = Math.tanh(Math.sin(phaseCarrier + Math.sin(phaseMod) * 2.4D) * 3.4D);
                double mixed = fmSquare * 0.62D + white * 0.38D;
                double crushed = Math.round(mixed * 8.0D) / 8.0D; // 4-bit
                int slice = (int) (normT * 9.0D);
                double gate = (slice == 2 || slice == 5 || slice == 7) ? 0.14D : 1.0D;
                raw = crushed * gate;
            } else if (variant == 2) {
                // Variante 2 (0.24s): Datamosh con búfer congelado + clics de estática
                int step = (int) (normT * 6.0D);
                double freqCarrier = switch (step % 3) {
                    case 0 -> 680.0D;
                    case 1 -> 1360.0D;
                    default -> 290.0D;
                };
                phaseCarrier += (Math.PI * 2.0D * freqCarrier) / SAMPLE_RATE;
                phaseMod += (Math.PI * 2.0D * 95.0D) / SAMPLE_RATE;

                double tone = Math.tanh(Math.sin(phaseCarrier + Math.sin(phaseMod) * 1.6D) * 3.0D);
                double click = ((i % 410) < 34) ? white * 0.85D : white * 0.22D;
                double combined = tone * 0.54D + click * 0.46D;
                if (holdCounter <= 0) {
                    holdCounter = 10 + ((lfsr >>> 7) & 47);
                    heldSample = Math.round(combined * 12.0D) / 12.0D;
                } else {
                    holdCounter--;
                }
                raw = heldSample;
            } else if (variant == 3) {
                // Variante 3 (0.18s): Zap cromático dual con armónicos invertidos de fase
                double freqA = normT < 0.45D
                        ? 520.0D + (normT / 0.45D) * 1300.0D
                        : 1820.0D - ((normT - 0.45D) / 0.55D) * 1510.0D;
                double freqB = freqA * 1.498D;
                phaseCarrier += (Math.PI * 2.0D * freqA) / SAMPLE_RATE;
                phaseAux += (Math.PI * 2.0D * freqB) / SAMPLE_RATE;

                double sqA = Math.sin(phaseCarrier) >= 0.0D ? 1.0D : -1.0D;
                double sqB = Math.sin(phaseAux) >= 0.0D ? -1.0D : 1.0D;
                double dual = (sqA * 0.55D + sqB * 0.45D) * 0.64D + white * 0.28D;
                raw = Math.round(dual * 10.0D) / 10.0D;
            } else {
                // Variante 4 (0.26s): Arpegio corrupto de 5 pasos + ráfaga de estática + golpe 115 Hz
                int slice = Math.min(4, (int) (normT * 5.0D));
                double freqHop = switch (slice) {
                    case 0 -> 920.0D;
                    case 1 -> 460.0D;
                    case 2 -> 1580.0D;
                    case 3 -> 340.0D;
                    default -> 1180.0D;
                };
                phaseCarrier += (Math.PI * 2.0D * freqHop) / SAMPLE_RATE;
                phaseAux += (Math.PI * 2.0D * 115.0D) / SAMPLE_RATE;

                double arp = Math.tanh(Math.sin(phaseCarrier) * 3.2D);
                double thump = Math.sin(phaseAux) * Math.exp(-normT * 9.0D);
                double burstNoise = ((slice == 1 || slice == 3) ? 0.42D : 0.18D) * white;
                double mixed = arp * 0.48D + thump * 0.44D + burstNoise;
                if (holdCounter <= 0) {
                    holdCounter = (slice % 2 == 1) ? (6 + ((lfsr >>> 5) & 23)) : 1;
                    heldSample = Math.round(mixed * 12.0D) / 12.0D;
                } else {
                    holdCounter--;
                }
                raw = heldSample;
            }

            double env = computeEnvelope(i, totalSamples, (int) (SAMPLE_RATE * 0.004D), (int) (SAMPLE_RATE * 0.035D));
            double limited = Math.tanh(raw * 1.45D) * env * 0.64D;

            short pcm = (short) Math.max(-32767, Math.min(32767, Math.round(limited * 32767.0D)));
            buffer.putShort(pcm);
        }

        buffer.rewind();
        return new StaticSound(buffer, MONO_16BIT_PCM);
    }

    private static StaticSound createBoneCrunchSound() {
        double durationSec = 0.78D;
        int totalSamples = (int) (SAMPLE_RATE * durationSec);
        ByteBuffer buffer = BufferUtils.createByteBuffer(totalSamples * 2);
        buffer.order(ByteOrder.LITTLE_ENDIAN);

        int lfsr = 0x5D31A8C9;
        double phaseSnapA = 0.0D;
        double phaseSnapB = 0.0D;
        double phaseSub = 0.0D;

        double[] snapTimes = {0.015D, 0.062D, 0.115D, 0.168D, 0.218D, 0.272D, 0.325D, 0.372D, 0.420D};
        double[] snapFreqs = {1380.0D, 1850.0D, 1140.0D, 2320.0D, 1520.0D, 2750.0D, 1280.0D, 3150.0D, 960.0D};

        for (int i = 0; i < totalSamples; i++) {
            double t = i / (double) SAMPLE_RATE;

            int bit = ((lfsr >>> 0) ^ (lfsr >>> 2) ^ (lfsr >>> 3) ^ (lfsr >>> 5)) & 1;
            lfsr = (lfsr >>> 1) | (bit << 30);
            double white = ((lfsr & 0xFFFF) / 32768.0D) - 1.0D;

            double crackSignal = 0.0D;
            for (int k = 0; k < snapTimes.length; k++) {
                double dt = t - snapTimes[k];
                if (dt >= 0.0D && dt < 0.055D) {
                    double amp = Math.exp(-dt * 95.0D) * (0.45D + 0.08D * k);
                    double woodTone = Math.sin(2.0D * Math.PI * snapFreqs[k] * dt)
                            + 0.55D * Math.sin(2.0D * Math.PI * (snapFreqs[k] * 1.47D) * dt);
                    double dryCrack = Math.tanh((woodTone * 0.65D + white * 1.25D) * 2.8D);
                    crackSignal += dryCrack * amp;
                }
            }

            // Violent final crush & hydraulic sub-thump at t >= 0.42s
            double finalCrush = 0.0D;
            if (t >= 0.415D) {
                double dt = t - 0.415D;
                double subFreq = 58.0D * Math.exp(-dt * 2.1D) + 28.0D;
                phaseSub += (Math.PI * 2.0D * subFreq) / SAMPLE_RATE;
                phaseSnapA += (Math.PI * 2.0D * (740.0D - Math.min(480.0D, dt * 1300.0D))) / SAMPLE_RATE;
                phaseSnapB += (Math.PI * 2.0D * 1920.0D) / SAMPLE_RATE;

                double impactEnv = Math.exp(-dt * 7.8D);
                double boneBody = (Math.sin(phaseSnapA) * 0.52D + Math.sin(phaseSnapB) * 0.25D + white * 0.85D)
                        * Math.exp(-dt * 24.0D);
                double subBody = Math.sin(phaseSub) * 0.78D * impactEnv;
                finalCrush = Math.tanh((boneBody + subBody) * 2.1D);
            }

            double env = computeEnvelope(i, totalSamples, (int) (SAMPLE_RATE * 0.003D), (int) (SAMPLE_RATE * 0.14D));
            double mixed = Math.tanh((crackSignal * 0.85D + finalCrush * 1.15D) * 1.35D) * env * 0.78D;
            short pcm = (short) Math.max(-32767, Math.min(32767, Math.round(mixed * 32767.0D)));
            buffer.putShort(pcm);
        }

        buffer.rewind();
        return new StaticSound(buffer, MONO_16BIT_PCM);
    }

    private static double computeEnvelope(int idx, int total, int fadeInSamples, int fadeOutSamples) {
        double env = 1.0D;
        if (fadeInSamples > 0 && idx < fadeInSamples) {
            env *= idx / (double) fadeInSamples;
        }
        int rem = total - 1 - idx;
        if (fadeOutSamples > 0 && rem < fadeOutSamples) {
            double out = Math.max(0.0D, rem / (double) fadeOutSamples);
            env *= out * out;
        }
        return env;
    }
}
