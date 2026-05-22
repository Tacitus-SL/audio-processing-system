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
        EchoStrategy strategy = new EchoStrategy(1, 0.5, 1000);
        
        byte[] input1 = createSample(1000);
        byte[] output1 = strategy.processAudio(input1);
        
        assertEquals(1000, readSample(output1, 0), "First sample should have no echo");

        byte[] input2 = createSample(2000);
        byte[] output2 = strategy.processAudio(input2);
        
        assertEquals(2500, readSample(output2, 0), "Second sample should be mixed with first sample echo");
    }

    @Test
    @DisplayName("Echo should handle clipping")
    void testEchoClipping() {
        EchoStrategy strategy = new EchoStrategy(1, 1.0, 1000);
        
        strategy.processAudio(createSample(25000));
        byte[] output = strategy.processAudio(createSample(25000));
        
        assertEquals(Short.MAX_VALUE, readSample(output, 0), "Output should be clipped to Short.MAX_VALUE");
    }

    @Test
    @DisplayName("Echo decay factor change in real-time")
    void testSetDecayFactor() {
        EchoStrategy strategy = new EchoStrategy(10, 0.5, 1000);
        strategy.processAudio(createSample(1000));
        
        for(int i=0; i<9; i++) strategy.processAudio(createSample(0));
        
        strategy.setDecayFactor(0.8);
        byte[] output = strategy.processAudio(createSample(1000));
        assertEquals(1800, readSample(output, 0));
    }
}
