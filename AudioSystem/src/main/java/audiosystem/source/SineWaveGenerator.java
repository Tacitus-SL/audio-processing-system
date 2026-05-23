package audiosystem.source;

public class SineWaveGenerator {

    public static final int SAMPLE_RATE = 44100;

    private volatile double frequency;
    private final double durationSeconds;
    private volatile double amplitude;

    private double phase = 0.0;

    public SineWaveGenerator(double frequency, double durationSeconds) {
        this(frequency, durationSeconds, 1.0);
    }

    public SineWaveGenerator(double frequency, double durationSeconds, double amplitude) {
        if (frequency <= 0) throw new IllegalArgumentException("Frequency must be positive");
        if (durationSeconds <= 0) throw new IllegalArgumentException("Duration must be positive");
        if (amplitude < 0 || amplitude > 1) throw new IllegalArgumentException("Amplitude must be 0.0 to 1.0");

        this.frequency = frequency;
        this.durationSeconds = durationSeconds;
        this.amplitude = amplitude;
    }

    public byte[] generate() {
        int totalSamples = (int) (SAMPLE_RATE * durationSeconds);
        byte[] data = new byte[totalSamples * 2];

        for (int i = 0; i < totalSamples; i++) {
            double t = (double) i / SAMPLE_RATE;
            double sineValue = Math.sin(2.0 * Math.PI * frequency * t);
            int sample = (int) (sineValue * Short.MAX_VALUE * amplitude);
            data[2 * i]     = (byte) (sample & 0xFF);
            data[2 * i + 1] = (byte) ((sample >> 8) & 0xFF);
        }

        return data;
    }

    public byte[] generateBuffer(int numSamples) {
        byte[] data = new byte[numSamples * 2];

        for (int i = 0; i < numSamples; i++) {
            double sineValue = Math.sin(phase);
            int sample = (int) (sineValue * Short.MAX_VALUE * amplitude);

            data[2 * i]     = (byte) (sample & 0xFF);
            data[2 * i + 1] = (byte) ((sample >> 8) & 0xFF);

            phase += 2.0 * Math.PI * frequency / SAMPLE_RATE;
            if (phase >= 2.0 * Math.PI) phase -= 2.0 * Math.PI;
        }

        return data;
    }

    public void setFrequency(double frequency) {
        if (frequency <= 0) throw new IllegalArgumentException("Frequency must be positive");
        this.frequency = frequency;
    }

    public void setAmplitude(double amplitude) {
        if (amplitude < 0 || amplitude > 1) throw new IllegalArgumentException("Amplitude must be 0.0 to 1.0");
        this.amplitude = amplitude;
    }

    public double getFrequency() { return frequency; }
    public double getAmplitude() { return amplitude; }
}