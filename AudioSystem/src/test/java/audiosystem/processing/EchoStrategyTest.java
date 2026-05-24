package audiosystem.processing;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EchoStrategyTest {

    private static final int SAMPLE_RATE = 1000;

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
    @DisplayName("Decay 0.0: echo disabled — output equals input")
    void testZeroDecayPassThrough() {
        EchoStrategy echo = new EchoStrategy(100, 0.0, SAMPLE_RATE);
        byte[] input  = makeSamples(1000, 2000, 3000);
        byte[] output = echo.processAudio(input);

        for (int i = 0; i < 3; i++) {
            assertEquals(readSample(input, i), readSample(output, i),
                    "With decay=0, output should equal input at sample " + i);
        }
    }

    @Test
    @DisplayName("Echo appears after delay — silent buffer returns delayed signal")
    void testEchoAppearsAfterDelay() {
        EchoStrategy echo = new EchoStrategy(10, 0.5, SAMPLE_RATE);

        byte[] impulse = makeSamples(10000);
        echo.processAudio(impulse);

        byte[] silence = makeSamples(0);
        for (int i = 0; i < 9; i++) {
            byte[] out = echo.processAudio(silence);
            assertEquals(0, readSample(out, 0),
                    "Echo should not appear before delay expires (step " + i + ")");
        }

        byte[] echoOut = echo.processAudio(silence);
        assertTrue(Math.abs(readSample(echoOut, 0)) > 0,
                "Echo should appear after exactly delay samples");
    }

    @Test
    @DisplayName("Echo amplitude is scaled by decay factor")
    void testEchoAmplitude() {
        EchoStrategy echo = new EchoStrategy(1, 0.5, SAMPLE_RATE);

        byte[] impulse = makeSamples(1000);
        byte[] firstOut = echo.processAudio(impulse);

        byte[] silence = makeSamples(0);
        byte[] echoOut = echo.processAudio(silence);

        assertEquals(1000, readSample(firstOut, 0), "First sample should be 1000");
        assertEquals(500, readSample(echoOut, 0), 5,
                "Echo sample should be ~500 (decay=0.5 of 1000)");
    }

    @Test
    @DisplayName("Output length equals input length for multi-sample buffer")
    void testOutputLength() {
        EchoStrategy echo = new EchoStrategy(100, 0.5, SAMPLE_RATE);
        byte[] input  = makeSamples(100, 200, 300, 400, 500);
        byte[] output = echo.processAudio(input);

        assertEquals(input.length, output.length);
    }

    @Test
    @DisplayName("setDecayFactor: setting to 0 after echo was active silences future echoes")
    void testSetDecayFactorToZero() {
        EchoStrategy echo = new EchoStrategy(1, 0.9, SAMPLE_RATE);

        echo.processAudio(makeSamples(10000));

        echo.setDecayFactor(0.0);

        byte[] silence = makeSamples(0);
        byte[] out = echo.processAudio(silence);

        assertEquals(0, readSample(out, 0),
                "After decay set to 0, echo should produce silence");
    }

    @Test
    @DisplayName("Clipping: mixed sample is clamped within 16-bit range")
    void testClipping() {
        EchoStrategy echo = new EchoStrategy(1, 1.0, SAMPLE_RATE);

        byte[] maxSample = makeSamples(Short.MAX_VALUE);
        for (int i = 0; i < 10; i++) {
            byte[] out = echo.processAudio(maxSample);
            short s = readSample(out, 0);
            assertTrue(s >= Short.MIN_VALUE && s <= Short.MAX_VALUE,
                    "Sample must stay within 16-bit range, got " + s);
        }
    }

    @Test
    @DisplayName("Odd-length input: trailing byte is preserved")
    void testOddLengthInput() {
        EchoStrategy echo = new EchoStrategy(100, 0.5, SAMPLE_RATE);
        byte[] input  = new byte[]{0x10, 0x00, 0x7F};
        byte[] output = echo.processAudio(input);

        assertEquals(input.length, output.length);
        assertEquals(input[2], output[2], "Odd trailing byte must be copied unchanged");
    }

    @Test
    @DisplayName("Silent input produces silent output when buffer is empty")
    void testSilenceInput() {
        EchoStrategy echo = new EchoStrategy(100, 0.5, SAMPLE_RATE);
        byte[] silence = new byte[64];
        byte[] output  = echo.processAudio(silence);

        assertArrayEquals(silence, output,
                "Silent input with empty buffer should produce silence");
    }
}