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

    private static final Identifier WAVE_SOUND_PATH = Identifier.of(Prueba_no1.MOD_ID, "sounds/anti_glitch_wave.ogg");
    private static final Identifier IMPACT_SOUND_PATH = Identifier.of(Prueba_no1.MOD_ID, "sounds/anti_glitch_impact.ogg");

    private AntiGlitchAudioSynthesizer() {
    }

    public static boolean isProceduralSoundId(Identifier id) {
        return WAVE_SOUND_ID.equals(id) || IMPACT_SOUND_ID.equals(id);
    }

    public static boolean isProceduralSoundPath(Identifier path) {
        return WAVE_SOUND_PATH.equals(path) || IMPACT_SOUND_PATH.equals(path);
    }

    public static CompletableFuture<StaticSound> supplyStaticSoundAsync(Identifier path) {
        boolean impact = IMPACT_SOUND_PATH.equals(path);
        return CompletableFuture.supplyAsync(
                () -> impact ? createImpactSound() : createWaveSound(),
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
