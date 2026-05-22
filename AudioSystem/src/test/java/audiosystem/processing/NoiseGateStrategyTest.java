package audiosystem.processing;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NoiseGateStrategyTest {

    private int readSample(byte[] data, int sampleIndex) {
        int i = sampleIndex * 2;
        return (data[i] & 0xFF) | (data[i + 1] << 8);
    }

    @Test
    @DisplayName("NoiseGate should zero out samples below threshold")
    void testNoiseGateThreshold() {
        NoiseGateStrategy strategy = new NoiseGateStrategy(1000);
        
        byte[] input = {
            (byte) (500 & 0xFF), (byte) ((500 >> 8) & 0xFF),
            (byte) (1500 & 0xFF), (byte) ((1500 >> 8) & 0xFF)
        };

        byte[] output = strategy.processAudio(input);

        assertEquals(0, readSample(output, 0), "Sample below threshold should be zeroed");
        assertEquals(1500, readSample(output, 1), "Sample above threshold should be unchanged");
    }

    @Test
    @DisplayName("NoiseGate with zero threshold should leave audio unchanged")
    void testZeroThreshold() {
        NoiseGateStrategy strategy = new NoiseGateStrategy(0);
        byte[] input = {0x12, 0x34, 0x56, 0x78};
        byte[] output = strategy.processAudio(input);
        assertArrayEquals(input, output);
    }
    @Test
    @DisplayName("NoiseGate threshold change in real-time")
    void testSetThreshold() {
        NoiseGateStrategy strategy = new NoiseGateStrategy(0);
        byte[] input = {
            (byte) (500 & 0xFF), (byte) ((500 >> 8) & 0xFF)
        };
        
        strategy.setThreshold(1000);
        byte[] output = strategy.processAudio(input);
        assertEquals(0, readSample(output, 0));
        
        strategy.setThreshold(100);
        output = strategy.processAudio(input);
        assertEquals(500, readSample(output, 0));
    }
}
