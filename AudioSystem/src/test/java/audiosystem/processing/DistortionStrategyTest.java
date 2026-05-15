package audiosystem.processing;

import audiosystem.source.SineWaveGenerator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DistortionStrategyTest {

    private int readSample(byte[] data, int sampleIndex) {
        int i = sampleIndex * 2;
        return (data[i] & 0xFF) | (data[i + 1] << 8);
    }

    @Test
    @DisplayName("Distortion should limit samples to threshold")
    void testClipping() {
        double threshold = 0.5;
        int limit = (int) (Short.MAX_VALUE * threshold);
        DistortionStrategy strategy = new DistortionStrategy(10.0, threshold);

        // Генерируем волну с полной амплитудой. При gain=10 она точно превысит порог 0.5.
        byte[] input = new SineWaveGenerator(440, 0.01, 1.0).generate();
        byte[] output = strategy.processAudio(input);

        for (int i = 0; i < output.length / 2; i++) {
            int sample = readSample(output, i);
            assertTrue(Math.abs(sample) <= limit, 
                "Sample " + i + " (" + sample + ") should not exceed limit " + limit);
        }
    }

    @Test
    @DisplayName("Distortion with gain 1.0 and threshold 1.0 should leave audio unchanged")
    void testIdentity() {
        DistortionStrategy strategy = new DistortionStrategy(1.0, 1.0);
        byte[] input = new SineWaveGenerator(440, 0.01, 0.5).generate();
        byte[] output = strategy.processAudio(input);

        assertArrayEquals(input, output, "Gain 1.0 and Threshold 1.0 should not modify samples");
    }

    @Test
    @DisplayName("Distortion should actually distort the signal shape")
    void testDistortionEffect() {
        double threshold = 0.1; // Очень низкий порог для сильного искажения
        DistortionStrategy strategy = new DistortionStrategy(1.0, threshold);

        // Синусоида 0.5 амплитуды
        byte[] input = new SineWaveGenerator(440, 0.01, 0.5).generate();
        byte[] output = strategy.processAudio(input);

        int clippedCount = 0;
        int limit = (int) (Short.MAX_VALUE * threshold);

        for (int i = 0; i < output.length / 2; i++) {
            int inSample = readSample(input, i);
            int outSample = readSample(output, i);

            if (Math.abs(inSample) > limit) {
                assertEquals(limit, Math.abs(outSample), "Sample should be clipped at limit");
                clippedCount++;
            } else {
                assertEquals(inSample, outSample, "Sample below threshold should be unchanged (with gain 1.0)");
            }
        }
        assertTrue(clippedCount > 0, "Some samples should have been clipped");
    }
}
