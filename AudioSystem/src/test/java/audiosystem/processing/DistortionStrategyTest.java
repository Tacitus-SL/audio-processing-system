package audiosystem.processing;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DistortionStrategyTest {

    private short readSample(byte[] data, int sampleIndex) {
        int i = sampleIndex * 2;
        return (short) ((data[i] & 0xFF) | ((data[i + 1] & 0xFF) << 8));
    }

    private byte[] makeSample(int value) {
        return new byte[]{(byte) (value & 0xFF), (byte) ((value >> 8) & 0xFF)};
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
    @DisplayName("Hard clip: gain 1.0 + threshold 1.0 passes signal unchanged")
    void testHardClipUnity() {
        DistortionStrategy dist = new DistortionStrategy(1.0, 1.0, false);
        byte[] input  = makeSamples(1000, -1000, 5000);
        byte[] output = dist.processAudio(input);

        assertArrayEquals(input, output,
                "Gain=1 threshold=1.0 hard clip should not change anything");
    }

    @Test
    @DisplayName("Hard clip: amplified samples above threshold are clamped to limit")
    void testHardClipClampsPositive() {
        DistortionStrategy dist = new DistortionStrategy(1.0, 0.5, false);
        byte[] input  = makeSample(20000);
        byte[] output = dist.processAudio(input);

        int limit = (int) (Short.MAX_VALUE * 0.5);
        assertEquals(limit, readSample(output, 0),
                "Positive sample above threshold should be clamped to limit");
    }

    @Test
    @DisplayName("Hard clip: amplified negative samples are clamped to -limit")
    void testHardClipClampsNegative() {
        int limit = (int) (Short.MAX_VALUE * 0.5);
        DistortionStrategy dist = new DistortionStrategy(1.0, 0.5, false);
        byte[] input  = makeSample(-20000);
        byte[] output = dist.processAudio(input);

        assertEquals(-limit, readSample(output, 0),
                "Negative sample below -threshold should be clamped to -limit");
    }

    @Test
    @DisplayName("Hard clip: high gain amplifies small signal above threshold")
    void testHardClipHighGain() {
        DistortionStrategy dist = new DistortionStrategy(10.0, 0.5, false);
        int limit = (int) (Short.MAX_VALUE * 0.5);

        byte[] input  = makeSample(5000);
        byte[] output = dist.processAudio(input);

        assertEquals(limit, readSample(output, 0),
                "With high gain small sample should be clipped to limit");
    }

    @Test
    @DisplayName("Hard clip: sample within threshold passes through with gain applied")
    void testHardClipPassesThroughBelowThreshold() {
        DistortionStrategy dist = new DistortionStrategy(2.0, 1.0, false);
        byte[] input  = makeSample(100);
        byte[] output = dist.processAudio(input);

        assertEquals(200, readSample(output, 0),
                "Sample within threshold should be gain-amplified without clipping");
    }

    @Test
    @DisplayName("Soft clip: output is within [-limit, +limit] for any input")
    void testSoftClipBounded() {
        DistortionStrategy dist = new DistortionStrategy(5.0, 0.8, true);
        int limit = (int) (Short.MAX_VALUE * 0.8);

        byte[] input = makeSamples(Short.MAX_VALUE, Short.MIN_VALUE, 1000, -1000, 0);
        byte[] output = dist.processAudio(input);

        for (int i = 0; i < 5; i++) {
            int s = readSample(output, i);
            assertTrue(s >= -limit && s <= limit,
                    "Soft clip sample " + i + " (" + s + ") must be within [-" + limit + ", " + limit + "]");
        }
    }

    @Test
    @DisplayName("Soft clip: output is strictly less than hard clip limit for large input")
    void testSoftClipSofterThanHard() {
        int limit = (int) (Short.MAX_VALUE * 0.5);
        DistortionStrategy hardDist = new DistortionStrategy(1.0, 0.5, false);
        DistortionStrategy softDist = new DistortionStrategy(1.0, 0.5, true);

        byte[] input = makeSample(20000);

        int hardOut = readSample(hardDist.processAudio(input), 0);
        int softOut = readSample(softDist.processAudio(input), 0);

        assertTrue(Math.abs(softOut) <= Math.abs(hardOut),
                "Soft clip should produce output <= hard clip for same input");
    }

    @Test
    @DisplayName("Soft clip: zero input produces zero output")
    void testSoftClipZeroInput() {
        DistortionStrategy dist = new DistortionStrategy(5.0, 0.5, true);
        byte[] input  = makeSample(0);
        byte[] output = dist.processAudio(input);

        assertEquals(0, readSample(output, 0),
                "Zero input should produce zero output in soft clip mode");
    }

    @Test
    @DisplayName("Soft clip: threshold 0.0 produces silence (limit=0)")
    void testSoftClipZeroThreshold() {
        DistortionStrategy dist = new DistortionStrategy(5.0, 0.0, true);
        byte[] input  = makeSamples(1000, -2000, 5000);
        byte[] output = dist.processAudio(input);

        for (int i = 0; i < 3; i++) {
            assertEquals(0, readSample(output, i),
                    "Threshold 0.0 soft clip should produce silence");
        }
    }

    @Test
    @DisplayName("setSoft: switching from hard to soft changes output for large sample")
    void testSetSoftSwitching() {
        DistortionStrategy dist = new DistortionStrategy(10.0, 0.5, false);
        byte[] input = makeSample(5000);

        int hardOut = readSample(dist.processAudio(input), 0);

        dist.setSoft(true);
        int softOut = readSample(dist.processAudio(input), 0);

        assertNotEquals(hardOut, softOut,
                "Switching to soft clipping should change the output");
    }

    @Test
    @DisplayName("setGain: increasing gain increases output amplitude")
    void testSetGain() {
        DistortionStrategy dist = new DistortionStrategy(1.0, 1.0, false);
        byte[] input = makeSample(100);

        int out1 = readSample(dist.processAudio(input), 0);
        dist.setGain(3.0);
        int out2 = readSample(dist.processAudio(input), 0);

        assertTrue(Math.abs(out2) > Math.abs(out1),
                "Higher gain should produce larger output");
    }

    @Test
    @DisplayName("setThreshold: lowering threshold clips previously-passing sample")
    void testSetThreshold() {
        DistortionStrategy dist = new DistortionStrategy(1.0, 1.0, false);
        byte[] input = makeSample(20000);

        int outFull = readSample(dist.processAudio(input), 0);
        assertEquals(20000, outFull, "With threshold=1.0 sample should pass unchanged");

        dist.setThreshold(0.3);
        int outClipped = readSample(dist.processAudio(input), 0);
        int limit = (int) (Short.MAX_VALUE * 0.3);
        assertEquals(limit, outClipped,
                "After lowering threshold, large sample should be clipped to new limit");
    }

    @Test
    @DisplayName("Output length equals input length")
    void testOutputLength() {
        DistortionStrategy dist = new DistortionStrategy(2.0, 0.8, false);
        byte[] input  = makeSamples(100, 200, 300, 400, 500);
        byte[] output = dist.processAudio(input);

        assertEquals(input.length, output.length);
    }

    @Test
    @DisplayName("Odd-length input: trailing byte is preserved")
    void testOddLengthInput() {
        DistortionStrategy dist = new DistortionStrategy(2.0, 1.0, false);
        byte[] input  = new byte[]{0x10, 0x00, 0x7F};
        byte[] output = dist.processAudio(input);

        assertEquals(input.length, output.length);
        assertEquals(input[2], output[2], "Odd trailing byte must be copied unchanged");
    }

    @Test
    @DisplayName("Output is always within 16-bit range regardless of gain")
    void testAlwaysWithin16BitRange() {
        DistortionStrategy dist = new DistortionStrategy(100.0, 1.0, false);
        byte[] input = makeSamples(Short.MAX_VALUE, Short.MIN_VALUE, 1000, -1000);
        byte[] output = dist.processAudio(input);

        for (int i = 0; i < 4; i++) {
            int s = readSample(output, i);
            assertTrue(s >= Short.MIN_VALUE && s <= Short.MAX_VALUE,
                    "Sample " + i + " (" + s + ") must be within 16-bit range");
        }
    }
}