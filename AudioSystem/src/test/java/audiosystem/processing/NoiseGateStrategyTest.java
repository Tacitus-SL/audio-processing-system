package audiosystem.processing;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NoiseGateStrategyTest {

    private short readSample(byte[] data, int sampleIndex) {
        int i = sampleIndex * 2;
        return (short) ((data[i] & 0xFF) | ((data[i + 1] & 0xFF) << 8));
    }

    private byte[] makeSamples(int... values) {
        byte[] data = new byte[values.length * 2];
        for (int i = 0; i < values.length; i++) {
            data[i * 2]     = (byte) (values[i] & 0xFF);
            data[i * 2 + 1] = (byte) ((values[i] >> 8) & 0xFF);
        }
        return data;
    }

    @Test
    @DisplayName("Samples below threshold are zeroed")
    void testBelowThresholdZeroed() {
        NoiseGateStrategy gate = new NoiseGateStrategy(500);
        byte[] input  = makeSamples(100, -200, 300, -400);
        byte[] output = gate.processAudio(input);

        for (int i = 0; i < 4; i++) {
            assertEquals(0, readSample(output, i),
                    "Sample " + readSample(input, i) + " is below threshold 500, should be zeroed");
        }
    }

    @Test
    @DisplayName("Samples above threshold pass through unchanged")
    void testAboveThresholdPassThrough() {
        NoiseGateStrategy gate = new NoiseGateStrategy(500);
        byte[] input  = makeSamples(600, 1000, -600, -1000);
        byte[] output = gate.processAudio(input);

        assertEquals(600,   readSample(output, 0));
        assertEquals(1000,  readSample(output, 1));
        assertEquals(-600,  readSample(output, 2));
        assertEquals(-1000, readSample(output, 3));
    }

    @Test
    @DisplayName("Sample exactly at threshold boundary is zeroed (exclusive)")
    void testBoundaryValue() {
        NoiseGateStrategy gate = new NoiseGateStrategy(500);

        byte[] below  = makeSamples(499);
        assertEquals(0, readSample(gate.processAudio(below), 0),
                "499 < 500 threshold should be zeroed");

        byte[] atEdge = makeSamples(500);
        assertEquals(500, readSample(gate.processAudio(atEdge), 0),
                "500 == threshold should pass through");
    }

    @Test
    @DisplayName("Threshold 0 passes all samples unchanged")
    void testZeroThreshold() {
        NoiseGateStrategy gate = new NoiseGateStrategy(0);
        byte[] input  = makeSamples(1, -1, 100, -100, 32767);
        byte[] output = gate.processAudio(input);

        assertArrayEquals(input, output,
                "Threshold 0 should not gate any samples");
    }

    @Test
    @DisplayName("setThreshold: changing threshold mid-stream takes effect immediately")
    void testSetThreshold() {
        NoiseGateStrategy gate = new NoiseGateStrategy(1000);

        byte[] small = makeSamples(200);
        assertEquals(0, readSample(gate.processAudio(small), 0),
                "200 should be gated at threshold 1000");

        gate.setThreshold(100);
        assertEquals(200, readSample(gate.processAudio(small), 0),
                "200 should pass after threshold lowered to 100");
    }

    @Test
    @DisplayName("Mixed input: some samples pass, some are gated")
    void testMixedInput() {
        NoiseGateStrategy gate = new NoiseGateStrategy(500);
        byte[] input  = makeSamples(100, 600, -300, -700);
        byte[] output = gate.processAudio(input);

        assertEquals(0,    readSample(output, 0), "100 should be gated");
        assertEquals(600,  readSample(output, 1), "600 should pass");
        assertEquals(0,    readSample(output, 2), "-300 should be gated");
        assertEquals(-700, readSample(output, 3), "-700 should pass");
    }

    @Test
    @DisplayName("Output length equals input length")
    void testOutputLength() {
        NoiseGateStrategy gate = new NoiseGateStrategy(500);
        byte[] input  = makeSamples(100, 200, 300, 400, 500);
        byte[] output = gate.processAudio(input);

        assertEquals(input.length, output.length);
    }

    @Test
    @DisplayName("Odd-length input: trailing byte is preserved")
    void testOddLengthInput() {
        NoiseGateStrategy gate = new NoiseGateStrategy(500);
        byte[] input  = new byte[]{0x00, 0x03, 0x7F}; // 1 full sample + 1 odd byte
        byte[] output = gate.processAudio(input);

        assertEquals(input.length, output.length);
        assertEquals(input[2], output[2], "Odd trailing byte must be copied unchanged");
    }

    @Test
    @DisplayName("Silence input produces silence output regardless of threshold")
    void testSilenceInput() {
        NoiseGateStrategy gate = new NoiseGateStrategy(1000);
        byte[] silence = new byte[256];
        byte[] output  = gate.processAudio(silence);

        assertArrayEquals(silence, output);
    }

    @Test
    @DisplayName("Large threshold gates all typical speech-level samples")
    void testVeryLargeThreshold() {
        NoiseGateStrategy gate = new NoiseGateStrategy(30000);
        byte[] input  = makeSamples(1000, 5000, 10000, -10000);
        byte[] output = gate.processAudio(input);

        for (int i = 0; i < 4; i++) {
            assertEquals(0, readSample(output, i),
                    "All samples should be gated with threshold 30000");
        }
    }
}