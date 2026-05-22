package audiosystem.processing;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReverbStrategyTest {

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
    @DisplayName("Reverb should produce decaying signal after input ends")
    void testReverbDecay() {
        ReverbStrategy strategy = new ReverbStrategy(0.8, 1.0, 1000);
        
        byte[] impulse = createSample(10000);
        strategy.processAudio(impulse);
        
        byte[] silence = createSample(0);
        boolean foundSound = false;
        for (int i = 0; i < 100; i++) {
            byte[] output = strategy.processAudio(silence);
            if (readSample(output, 0) != 0) {
                foundSound = true;
                break;
            }
        }
        
        assertTrue(foundSound, "Reverb should produce sound after impulse even with silent input");
    }

    @Test
    @DisplayName("Reverb mix 0.0 should return dry signal")
    void testReverbDryMix() {
        ReverbStrategy strategy = new ReverbStrategy(0.5, 0.0, 44100);
        byte[] input = createSample(5000);
        byte[] output = strategy.processAudio(input);
        
        assertEquals(5000, readSample(output, 0), "Mix 0.0 should return original signal");
    }
    @Test
    @DisplayName("Reverb mix change in real-time")
    void testSetMix() {
        ReverbStrategy strategy = new ReverbStrategy(0.5, 1.0, 1000);
        byte[] input = createSample(1000);
        
        strategy.setMix(0.0);
        byte[] output = strategy.processAudio(input);
        assertEquals(1000, readSample(output, 0));
    }
}
