package audiosystem.processing;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MonoToStereoStrategyTest {

    private int readSample(byte[] data, int sampleIndex) {
        int i = sampleIndex * 2;
        return (data[i] & 0xFF) | (data[i + 1] << 8);
    }

    @Test
    @DisplayName("MonoToStereo should double the number of samples")
    void testOutputSize() {
        MonoToStereoStrategy strategy = new MonoToStereoStrategy();
        byte[] input = {0x01, 0x02, 0x03, 0x04}; // 2 samples
        byte[] output = strategy.processAudio(input);
        
        assertEquals(input.length * 2, output.length, "Output array should be twice as large as input");
    }

    @Test
    @DisplayName("MonoToStereo should duplicate each sample to L and R channels")
    void testSampleDuplication() {
        MonoToStereoStrategy strategy = new MonoToStereoStrategy();
        // Sample 1: 500, Sample 2: -1000
        byte[] input = {
            (byte) (500 & 0xFF), (byte) ((500 >> 8) & 0xFF),
            (byte) (-1000 & 0xFF), (byte) ((-1000 >> 8) & 0xFF)
        };

        byte[] output = strategy.processAudio(input);

        // First mono sample should be in output index 0 and 1 (L and R)
        assertEquals(500, readSample(output, 0), "Left channel of first sample should be 500");
        assertEquals(500, readSample(output, 1), "Right channel of first sample should be 500");

        // Second mono sample should be in output index 2 and 3 (L and R)
        assertEquals(-1000, readSample(output, 2), "Left channel of second sample should be -1000");
        assertEquals(-1000, readSample(output, 3), "Right channel of second sample should be -1000");
    }
}
