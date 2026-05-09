package audiosystem.processing;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EchoStrategyTest {

    private int readSample(byte[] data, int sampleIndex) {
        int i = sampleIndex * 2;
        return (data[i] & 0xFF) | (data[i + 1] << 8);
    }

    private byte[] createSample(int sample) {
        return new byte[] {
            (byte) (sample & 0xFF),
            (byte) ((sample >> 8) & 0xFF)
        };
    }

    @Test
    @DisplayName("Echo should mix signal with delayed copy")
    void testEchoMixing() {
        // delay 1 sample (at 1000Hz sample rate, 1ms delay is 1 sample)
        EchoStrategy strategy = new EchoStrategy(1, 0.5, 1000);
        
        // Sample 1: 1000
        byte[] input1 = createSample(1000);
        byte[] output1 = strategy.processAudio(input1);
        
        // No echo yet because buffer is empty
        assertEquals(1000, readSample(output1, 0), "First sample should have no echo");

        // Sample 2: 2000
        byte[] input2 = createSample(2000);
        byte[] output2 = strategy.processAudio(input2);
        
        // Should be 2000 + 0.5 * 1000 = 2500
        assertEquals(2500, readSample(output2, 0), "Second sample should be mixed with first sample echo");
    }

    @Test
    @DisplayName("Echo should handle clipping")
    void testEchoClipping() {
        // delay 1 sample, decay 1.0 (full volume echo)
        EchoStrategy strategy = new EchoStrategy(1, 1.0, 1000);
        
        strategy.processAudio(createSample(25000));
        // Next sample: 25000. Sum 50000 exceeds Short.MAX_VALUE (32767)
        byte[] output = strategy.processAudio(createSample(25000));
        
        assertEquals(Short.MAX_VALUE, readSample(output, 0), "Output should be clipped to Short.MAX_VALUE");
    }
}
