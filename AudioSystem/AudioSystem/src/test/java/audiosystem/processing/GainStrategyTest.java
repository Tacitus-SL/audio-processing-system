package audiosystem.processing;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GainStrategyTest {

    private int readSample(byte[] data, int sampleIndex) {
        int i = sampleIndex * 2;
        return (short)((data[i] & 0xFF) | (data[i + 1] << 8));
    }

    @Test
    @DisplayName("Gain 1.0 should not change audio")
    void testIdentity() {
        GainStrategy strategy = new GainStrategy(1.0);
        byte[] input = {0x12, 0x34, 0x56, 0x78};
        byte[] output = strategy.processAudio(input);
        assertArrayEquals(input, output);
    }

    @Test
    @DisplayName("Gain 2.0 should double the volume")
    void testDoubleGain() {
        GainStrategy strategy = new GainStrategy(2.0);
        // 1000 -> 2000
        byte[] input = {
            (byte) (1000 & 0xFF), (byte) ((1000 >> 8) & 0xFF)
        };
        byte[] output = strategy.processAudio(input);
        assertEquals(2000, readSample(output, 0));
    }

    @Test
    @DisplayName("Gain should clip at Short.MAX_VALUE")
    void testClippingPositive() {
        GainStrategy strategy = new GainStrategy(10.0);
        // 10000 * 10 = 100000 -> clips to 32767
        byte[] input = {
            (byte) (10000 & 0xFF), (byte) ((10000 >> 8) & 0xFF)
        };
        byte[] output = strategy.processAudio(input);
        assertEquals(Short.MAX_VALUE, readSample(output, 0));
    }

    @Test
    @DisplayName("Gain should clip at Short.MIN_VALUE")
    void testClippingNegative() {
        GainStrategy strategy = new GainStrategy(10.0);
        // -10000 * 10 = -100000 -> clips to -32768
        byte[] input = {
            (byte) ((-10000) & 0xFF), (byte) (((-10000) >> 8) & 0xFF)
        };
        byte[] output = strategy.processAudio(input);
        assertEquals(Short.MIN_VALUE, readSample(output, 0));
    }

    @Test
    @DisplayName("Gain 0.5 should halve the volume")
    void testHalfGain() {
        GainStrategy strategy = new GainStrategy(0.5);
        // 2000 -> 1000
        byte[] input = {
            (byte) (2000 & 0xFF), (byte) ((2000 >> 8) & 0xFF)
        };
        byte[] output = strategy.processAudio(input);
        assertEquals(1000, readSample(output, 0));
    }

    @Test
    @DisplayName("Gain change in real-time")
    void testSetGain() {
        GainStrategy strategy = new GainStrategy(1.0);
        byte[] input = {(byte) (100 & 0xFF), (byte) ((100 >> 8) & 0xFF)};
        
        strategy.setGain(2.0);
        byte[] output = strategy.processAudio(input);
        assertEquals(200, readSample(output, 0));
        
        strategy.setGain(0.5);
        output = strategy.processAudio(input);
        assertEquals(50, readSample(output, 0));
    }
}
