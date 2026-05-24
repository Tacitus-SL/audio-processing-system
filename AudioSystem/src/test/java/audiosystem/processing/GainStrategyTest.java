package audiosystem.processing;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GainStrategyTest {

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
    @DisplayName("Gain 1.0 returns the exact same array reference (no copy)")
    void testUnityGainReturnsSameArray() {
        GainStrategy strategy = new GainStrategy(1.0);
        byte[] input = makeSamples(100, 200, 300);

        byte[] output = strategy.processAudio(input);

        assertSame(input, output, "Gain 1.0 should return the input array unchanged");
    }

    @Test
    @DisplayName("Gain 2.0 doubles sample values")
    void testDoubleGain() {
        GainStrategy strategy = new GainStrategy(2.0);
        byte[] input  = makeSamples(100, 500, 1000);
        byte[] output = strategy.processAudio(input);

        assertEquals(200,  readSample(output, 0));
        assertEquals(1000, readSample(output, 1));
        assertEquals(2000, readSample(output, 2));
    }

    @Test
    @DisplayName("Gain 0.5 halves sample values")
    void testHalfGain() {
        GainStrategy strategy = new GainStrategy(0.5);
        byte[] input  = makeSamples(1000, 2000);
        byte[] output = strategy.processAudio(input);

        assertEquals(500,  readSample(output, 0));
        assertEquals(1000, readSample(output, 1));
    }

    @Test
    @DisplayName("Gain 0.0 produces silence")
    void testZeroGain() {
        GainStrategy strategy = new GainStrategy(0.0);
        byte[] input  = makeSamples(1000, -500, 300);
        byte[] output = strategy.processAudio(input);

        for (int i = 0; i < 3; i++) {
            assertEquals(0, readSample(output, i), "Sample " + i + " should be zero");
        }
    }

    @Test
    @DisplayName("Clipping: gain that would overflow is clamped to Short.MAX_VALUE")
    void testPositiveClipping() {
        GainStrategy strategy = new GainStrategy(10.0);
        byte[] input  = makeSample(Short.MAX_VALUE);
        byte[] output = strategy.processAudio(input);

        assertEquals(Short.MAX_VALUE, readSample(output, 0),
                "Positive overflow should be clamped to Short.MAX_VALUE");
    }

    @Test
    @DisplayName("Clipping: gain that would underflow is clamped to Short.MIN_VALUE")
    void testNegativeClipping() {
        GainStrategy strategy = new GainStrategy(10.0);
        byte[] input  = makeSample(Short.MIN_VALUE);
        byte[] output = strategy.processAudio(input);

        assertEquals(Short.MIN_VALUE, readSample(output, 0),
                "Negative overflow should be clamped to Short.MIN_VALUE");
    }

    @Test
    @DisplayName("Negative sample with positive gain flips sign correctly")
    void testNegativeSample() {
        GainStrategy strategy = new GainStrategy(2.0);
        byte[] input  = makeSample(-500);
        byte[] output = strategy.processAudio(input);

        assertEquals(-1000, readSample(output, 0));
    }

    @Test
    @DisplayName("setGain: gain change is applied on next processAudio call")
    void testSetGain() {
        GainStrategy strategy = new GainStrategy(1.0);
        byte[] input = makeSample(1000);

        strategy.setGain(3.0);
        byte[] output = strategy.processAudio(input);

        assertEquals(3000, readSample(output, 0));
    }

    @Test
    @DisplayName("setGainFactor: alias for setGain works identically")
    void testSetGainFactor() {
        GainStrategy strategy = new GainStrategy(1.0);
        byte[] input = makeSample(200);

        strategy.setGainFactor(4.0);
        byte[] output = strategy.processAudio(input);

        assertEquals(800, readSample(output, 0));
    }

    @Test
    @DisplayName("Output length equals input length")
    void testOutputLength() {
        GainStrategy strategy = new GainStrategy(2.0);
        byte[] input  = makeSamples(10, 20, 30, 40, 50);
        byte[] output = strategy.processAudio(input);

        assertEquals(input.length, output.length);
    }

    @Test
    @DisplayName("Odd-length input: trailing byte is preserved")
    void testOddLengthInput() {
        GainStrategy strategy = new GainStrategy(2.0);
        byte[] input  = new byte[]{0x10, 0x00, 0x7F};
        byte[] output = strategy.processAudio(input);

        assertEquals(input.length, output.length);
        assertEquals(input[2], output[2], "Odd trailing byte must be copied unchanged");
    }

    @Test
    @DisplayName("Empty input produces empty output")
    void testEmptyInput() {
        GainStrategy strategy = new GainStrategy(5.0);
        byte[] output = strategy.processAudio(new byte[0]);
        assertEquals(0, output.length);
    }
}