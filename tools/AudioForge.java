import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/**
 * Synthesises Vellum's eight UI sounds from scratch and writes 24-bit 48 kHz mono WAV stems.
 * A shell step encodes each stem to Ogg Vorbis with ffmpeg.
 *
 * <p>Run from vellum/: {@code java tools/AudioForge.java}</p>
 */
public final class AudioForge {
    private static final int SR = 48_000;
    private static final double TAU = Math.PI * 2;
    private static final Path OUT = Path.of("tools/out/audio");

    public static void main(String[] args) throws Exception {
        Files.createDirectories(OUT);
        write("page_turn", pageTurn());
        write("book_open", bookOpen());
        write("book_close", bookClose());
        write("discover", discover());
        write("seal", seal());
        write("hover", hover());
        write("click", click());
        write("bookmark", bookmark());
        System.out.println("all stems written to " + OUT.toAbsolutePath());
    }

    // ---------------------------------------------------------------- voices

    private static double[] pageTurn() {
        Random random = new Random(101);
        double[] buf = blank(0.38);
        noiseBurst(buf, 0.0, 0.16, 0.35, 3400, 0.9, random);
        paperRustle(buf, 0.02, 0.3, 0.42, random);
        noiseBurst(buf, 0.13, 0.14, 0.16, 1800, 0.8, random);
        return normalize(buf, 0.62);
    }

    private static double[] bookOpen() {
        Random random = new Random(102);
        double[] buf = blank(0.8);
        creak(buf, 0.0, 0.42, 260, 0.5, random);
        impact(buf, 0.0, 74, 0.35, 0.12, 0.24);
        paperRustle(buf, 0.2, 0.45, 0.34, random);
        noiseBurst(buf, 0.28, 0.3, 0.2, 2600, 1.1, random);
        reverb(buf, 0.18, 0.45);
        return normalize(buf, 0.7);
    }

    private static double[] bookClose() {
        Random random = new Random(103);
        double[] buf = blank(0.6);
        impact(buf, 0.0, 62, 0.55, 0.16, 0.3);
        noiseBurst(buf, 0.0, 0.12, 0.24, 900, 0.8, random);
        paperRustle(buf, 0.05, 0.3, 0.3, random);
        metalHit(buf, 0.01, 320, 0.1, 0.1, new double[]{1, 2.2, 4.1});
        return normalize(buf, 0.7);
    }

    private static double[] discover() {
        Random random = new Random(104);
        double[] buf = blank(1.0);
        chime(buf, 0.0, 1046.5, 0.42, 0.5, new double[]{1, 2.0, 3.01, 4.7}, new double[]{1, 0.5, 0.28, 0.12});
        chime(buf, 0.13, 1568.0, 0.36, 0.55, new double[]{1, 2.0, 3.0, 5.1}, new double[]{1, 0.45, 0.24, 0.1});
        shimmer(buf, 0.2, 0.6, 4200, 0.1);
        paperRustle(buf, 0.0, 0.18, 0.14, random);
        reverb(buf, 0.2, 0.55);
        return normalize(buf, 0.62);
    }

    private static double[] seal() {
        Random random = new Random(105);
        double[] buf = blank(0.34);
        impact(buf, 0.0, 82, 0.55, 0.1, 0.18);
        noiseBurst(buf, 0.0, 0.09, 0.3, 1300, 1.4, random);
        paperRustle(buf, 0.02, 0.16, 0.2, random);
        return normalize(buf, 0.6);
    }

    private static double[] hover() {
        Random random = new Random(106);
        double[] buf = blank(0.08);
        metalHit(buf, 0.0, 1500, 0.2, 0.035, new double[]{1, 2.7, 5.3});
        noiseBurst(buf, 0.0, 0.02, 0.08, 4200, 0.9, random);
        return normalize(buf, 0.22);
    }

    private static double[] click() {
        Random random = new Random(107);
        double[] buf = blank(0.12);
        noiseBurst(buf, 0.0, 0.025, 0.35, 2800, 1.0, random);
        metalHit(buf, 0.0, 980, 0.16, 0.045, new double[]{1, 2.4, 4.9});
        paperRustle(buf, 0.0, 0.06, 0.18, random);
        return normalize(buf, 0.42);
    }

    private static double[] bookmark() {
        Random random = new Random(108);
        double[] buf = blank(0.5);
        sweepNoise(buf, 0.0, 0.42, 900, 3600, 0.4, random);
        paperRustle(buf, 0.16, 0.22, 0.16, random);
        return normalize(buf, 0.5);
    }

    // ---------------------------------------------------------------- synthesis

    private static double[] blank(double seconds) {
        return new double[Math.max(1, (int) (SR * seconds))];
    }

    private static void chime(double[] buf, double start, double freq, double amp, double decay,
                              double[] ratios, double[] gains) {
        int off = (int) (start * SR);
        int length = Math.min(buf.length - off, (int) (SR * decay * 2.2));
        for (int i = 0; i < length; i++) {
            double t = i / (double) SR;
            double env = Math.exp(-t / (decay * 0.42)) * (1 - Math.exp(-t * 900));
            double sum = 0;
            for (int h = 0; h < ratios.length; h++) {
                sum += Math.sin(TAU * freq * ratios[h] * t) * gains[h];
            }
            buf[off + i] += sum * env * amp * 0.4;
        }
    }

    private static void metalHit(double[] buf, double start, double freq, double amp, double decay,
                                 double[] ratios) {
        int off = (int) (start * SR);
        int length = Math.min(buf.length - off, (int) (SR * decay * 1.4));
        Random random = new Random(1234);
        double[] phase = new double[ratios.length];
        for (int i = 0; i < length; i++) {
            double t = i / (double) SR;
            double env = Math.exp(-t / (decay * 0.28)) * (1 - Math.exp(-t * 2500));
            double sum = 0;
            for (int h = 0; h < ratios.length; h++) {
                sum += Math.sin(TAU * freq * ratios[h] * t + phase[h]) / (1 + h * 0.7);
            }
            double grit = (random.nextDouble() * 2 - 1) * 0.08 * env;
            buf[off + i] += (sum * 0.5 + grit) * env * amp;
        }
    }

    private static void impact(double[] buf, double start, double freq, double amp, double decay,
                               double tail) {
        int off = (int) (start * SR);
        int length = Math.min(buf.length - off, (int) (SR * (decay + tail)));
        double phase = 0;
        for (int i = 0; i < length; i++) {
            double t = i / (double) SR;
            double f = freq * (1 + 2.4 * Math.exp(-t * 18));
            phase += TAU * f / SR;
            double env = Math.exp(-t / (decay * 0.55)) * (1 - Math.exp(-t * 1200));
            buf[off + i] += Math.sin(phase) * env * amp;
        }
    }

    /** Filtered noise with a slow amplitude wobble: the sound of old leather flexing. */
    private static void creak(double[] buf, double start, double dur, double center, double amp,
                              Random random) {
        int off = (int) (start * SR);
        int length = Math.min(buf.length - off, (int) (SR * dur));
        double[] scratch = new double[length];
        for (int i = 0; i < length; i++) {
            scratch[i] = random.nextDouble() * 2 - 1;
        }
        bandpass(scratch, 0, length, center, 5.0);
        for (int i = 0; i < length; i++) {
            double t = i / (double) SR;
            double env = Math.sin(Math.PI * Math.min(1, t / dur)) * (0.55 + 0.45 * Math.sin(TAU * 7.3 * t));
            buf[off + i] += scratch[i] * env * amp * 2.2;
        }
    }

    /** Noise whose band-pass centre sweeps: a ribbon sliding off the page. */
    private static void sweepNoise(double[] buf, double start, double dur, double from, double to,
                                   double amp, Random random) {
        int off = (int) (start * SR);
        int length = Math.min(buf.length - off, (int) (SR * dur));
        int chunk = Math.max(64, length / 12);
        for (int c = 0; c + 1 < 13; c++) {
            int s = c * chunk;
            int e = Math.min(length, s + chunk);
            if (s >= e) break;
            double[] scratch = new double[e - s];
            for (int i = 0; i < scratch.length; i++) {
                scratch[i] = random.nextDouble() * 2 - 1;
            }
            bandpass(scratch, 0, scratch.length, from + (to - from) * (c / 12.0), 2.2);
            for (int i = 0; i < scratch.length; i++) {
                double t = (s + i) / (double) length;
                double env = Math.sin(Math.PI * Math.min(1, t)) * amp;
                buf[off + s + i] += scratch[i] * env;
            }
        }
    }

    private static void paperRustle(double[] buf, double start, double dur, double amp, Random random) {
        int off = (int) (start * SR);
        int length = Math.min(buf.length - off, (int) (SR * dur));
        for (int i = 0; i < length; i++) {
            double t = i / (double) SR;
            double env = Math.exp(-t / (dur * 0.3)) * Math.min(1, t / 0.01);
            double mod = 0.4 + 0.6 * Math.abs(Math.sin(TAU * 23 * t + random.nextDouble() * 0.2));
            buf[off + i] += (random.nextDouble() * 2 - 1) * env * mod * amp;
        }
        bandpass(buf, off, length, 2400, 1.2);
    }

    private static void noiseBurst(double[] buf, double start, double dur, double amp, double center,
                                   double q, Random random) {
        int off = (int) (start * SR);
        int length = Math.min(buf.length - off, (int) (SR * dur));
        for (int i = 0; i < length; i++) {
            double t = i / (double) SR;
            double env = Math.exp(-t / (dur * 0.35)) * Math.min(1, t / 0.004);
            buf[off + i] += (random.nextDouble() * 2 - 1) * env * amp;
        }
        bandpass(buf, off, length, center, Math.max(0.5, q));
    }

    private static void shimmer(double[] buf, double start, double dur, double freq, double amp) {
        int off = (int) (start * SR);
        int length = Math.min(buf.length - off, (int) (SR * dur));
        Random random = new Random(7);
        for (int i = 0; i < length; i++) {
            double t = i / (double) SR;
            double env = Math.exp(-t / (dur * 0.4));
            double f = freq * (0.98 + 0.04 * Math.sin(TAU * 6.2 * t));
            buf[off + i] += Math.sin(TAU * f * t + random.nextDouble() * 0.1) * env * amp;
        }
    }

    private static void bandpass(double[] buf, int off, int length, double center, double q) {
        center = Math.max(30, Math.min(SR / 2.2, center));
        double w0 = TAU * center / SR;
        double alpha = Math.sin(w0) / (2 * q);
        double b0 = alpha;
        double b2 = -alpha;
        double a0 = 1 + alpha;
        double a1 = -2 * Math.cos(w0);
        double a2 = 1 - alpha;
        double x1 = 0;
        double x2 = 0;
        double y1 = 0;
        double y2 = 0;
        for (int i = 0; i < length; i++) {
            int idx = off + i;
            double x0 = buf[idx];
            double y0 = (b0 * x0 + b2 * x2 - a1 * y1 - a2 * y2) / a0;
            buf[idx] = y0;
            x2 = x1;
            x1 = x0;
            y2 = y1;
            y1 = y0;
        }
    }

    private static void reverb(double[] buf, double mix, double decay) {
        int[] delays = {(int) (SR * 0.0297), (int) (SR * 0.0371), (int) (SR * 0.0411), (int) (SR * 0.0437)};
        double[] gains = {0.86, 0.83, 0.80, 0.87};
        double[] wet = new double[buf.length];
        for (int d = 0; d < delays.length; d++) {
            int delay = delays[d];
            for (int i = delay; i < buf.length; i++) {
                wet[i] += wet[i - delay] * gains[d] * decay + buf[i - delay] * 0.25;
            }
        }
        for (int i = 0; i < buf.length; i++) {
            buf[i] = buf[i] * (1 - mix) + wet[i] * mix;
        }
    }

    private static double[] normalize(double[] buf, double peak) {
        double max = 0;
        for (double v : buf) {
            max = Math.max(max, Math.abs(v));
        }
        if (max < 1e-9) {
            return buf;
        }
        double gain = peak / max;
        for (int i = 0; i < buf.length; i++) {
            buf[i] *= gain;
        }
        int fadeIn = Math.min(buf.length, (int) (SR * 0.004));
        int fadeOut = Math.min(buf.length, (int) (SR * 0.012));
        for (int i = 0; i < fadeIn; i++) {
            buf[i] *= i / (double) fadeIn;
        }
        for (int i = 0; i < fadeOut; i++) {
            buf[buf.length - 1 - i] *= i / (double) fadeOut;
        }
        return buf;
    }

    private static void write(String name, double[] mono) throws IOException {
        int frames = mono.length;
        int dataSize = frames * 3;
        ByteBuffer buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN);
        buffer.put("RIFF".getBytes());
        buffer.putInt(36 + dataSize);
        buffer.put("WAVE".getBytes());
        buffer.put("fmt ".getBytes());
        buffer.putInt(16);
        buffer.putShort((short) 1);
        buffer.putShort((short) 1);
        buffer.putInt(SR);
        buffer.putInt(SR * 3);
        buffer.putShort((short) 3);
        buffer.putShort((short) 24);
        buffer.put("data".getBytes());
        buffer.putInt(dataSize);
        for (int i = 0; i < frames; i++) {
            int sample = (int) Math.round(Math.max(-1.0, Math.min(1.0, mono[i])) * 8_388_607.0);
            buffer.put((byte) sample);
            buffer.put((byte) (sample >> 8));
            buffer.put((byte) (sample >> 16));
        }
        Path path = OUT.resolve(name + ".wav");
        Files.write(path, buffer.array());
        System.out.println("wrote " + path.getFileName() + " ("
                + String.format(java.util.Locale.ROOT, "%.2f", frames / (double) SR) + "s)");
    }
}
