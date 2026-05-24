package audiosystem.processing;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MonoToStereoStrategyTest {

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
    @DisplayName("Output length is exactly double the input length")
    void testOutputDoubleLength() {
        MonoToStereoStrategy strategy = new MonoToStereoStrategy();
        byte[] input  = makeSamples(100, 200, 300);
        byte[] output = strategy.processAudio(input);

        assertEquals(input.length * 2, output.length,
                "Stereo output must be twice the length of mono input");
    }

    @Test
    @DisplayName("Each mono sample is duplicated to left and right channel")
    void testEachSampleDuplicated() {
        MonoToStereoStrategy strategy = new MonoToStereoStrategy();
        byte[] input  = makeSamples(1000, 2000, 3000);
        byte[] output = strategy.processAudio(input);

        assertEquals(1000, readSample(output, 0), "Left  ch sample 0");
        assertEquals(1000, readSample(output, 1), "Right ch sample 0");
        assertEquals(2000, readSample(output, 2), "Left  ch sample 1");
        assertEquals(2000, readSample(output, 3), "Right ch sample 1");
        assertEquals(3000, readSample(output, 4), "Left  ch sample 2");
        assertEquals(3000, readSample(output, 5), "Right ch sample 2");
    }

    @Test
    @DisplayName("Negative samples are duplicated correctly")
    void testNegativeSamples() {
        MonoToStereoStrategy strategy = new MonoToStereoStrategy();
        byte[] input  = makeSamples(-500, -32768);
        byte[] output = strategy.processAudio(input);

        assertEquals(-500,          readSample(output, 0));
        assertEquals(-500,          readSample(output, 1));
        assertEquals((short)-32768, readSample(output, 2));
        assertEquals((short)-32768, readSample(output, 3));
    }

    @Test
    @DisplayName("Silence input produces silence output of double length")
    void testSilenceInput() {
        MonoToStereoStrategy strategy = new MonoToStereoStrategy();
        byte[] silence = new byte[128];
        byte[] output  = strategy.processAudio(silence);

        assertEquals(256, output.length);
        for (byte b : output) {
            assertEquals(0, b, "All output bytes should be zero for silent input");
        }
    }

    @Test
    @DisplayName("Single sample input produces two identical stereo samples")
    void testSingleSample() {
        MonoToStereoStrategy strategy = new MonoToStereoStrategy();
        byte[] input  = makeSamples(12345);
        byte[] output = strategy.processAudio(input);

        assertEquals(4, output.length);
        assertEquals(12345, readSample(output, 0), "Left channel");
        assertEquals(12345, readSample(output, 1), "Right channel");
    }

    @Test
    @DisplayName("Left and right channels are byte-identical for each sample")
    void testChannelsByteIdentical() {
        MonoToStereoStrategy strategy = new MonoToStereoStrategy();
        byte[] input  = makeSamples(111, 222, 333, 444, 555);
        byte[] output = strategy.processAudio(input);

        for (int frame = 0; frame < 5; frame++) {
            int base = frame * 4;
            assertEquals(output[base],     output[base + 2], "Low bytes must match in frame "  + frame);
            assertEquals(output[base + 1], output[base + 3], "High bytes must match in frame " + frame);
        }
    }

    @Test
    @DisplayName("Max and min 16-bit values are preserved in both channels")
    void testExtremeValues() {
        MonoToStereoStrategy strategy = new MonoToStereoStrategy();
        byte[] input  = makeSamples(Short.MAX_VALUE, Short.MIN_VALUE);
        byte[] output = strategy.processAudio(input);

        assertEquals(Short.MAX_VALUE,        readSample(output, 0));
        assertEquals(Short.MAX_VALUE,        readSample(output, 1));
        assertEquals((short) Short.MIN_VALUE, readSample(output, 2));
        assertEquals((short) Short.MIN_VALUE, readSample(output, 3));
    }

    @Test
    @DisplayName("Empty input produces empty output")
    void testEmptyInput() {
        MonoToStereoStrategy strategy = new MonoToStereoStrategy();
        byte[] output = strategy.processAudio(new byte[0]);
        assertEquals(0, output.length);
    }
}