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
        // roomSize 0.8, mix 1.0 (wet only)
        ReverbStrategy strategy = new ReverbStrategy(0.8, 1.0, 1000);
        
        // Push a loud impulse
        byte[] impulse = createSample(10000);
        strategy.processAudio(impulse);
        
        // After some time (more than 44ms which is the longest comb delay in our strategy)
        // the reverb should still be producing some output even if input is silence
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
}
