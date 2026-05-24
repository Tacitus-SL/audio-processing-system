package audiosystem.processing;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FrequencyFilterStrategyTest {

    private short readSampleSigned(byte[] data, int sampleIndex) {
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

    private byte[] generateSine(double frequencyHz, int numSamples) {
        int sampleRate = 44100;
        byte[] data = new byte[numSamples * 2];
        for (int i = 0; i < numSamples; i++) {
            int sample = (int) (Math.sin(2.0 * Math.PI * frequencyHz * i / sampleRate) * 10000);
            data[i * 2]     = (byte) (sample & 0xFF);
            data[i * 2 + 1] = (byte) ((sample >> 8) & 0xFF);
        }
        return data;
    }

    private double rms(byte[] data) {
        int n = data.length / 2;
        double sum = 0;
        for (int i = 0; i < n; i++) {
            double s = readSampleSigned(data, i);
            sum += s * s;
        }
        return Math.sqrt(sum / n);
    }

    @Test
    @DisplayName("Low-pass: low frequency signal passes through with high amplitude")
    void testLowPassPassesBelowCutoff() {
        FrequencyFilterStrategy filter = new FrequencyFilterStrategy(
                FrequencyFilterStrategy.Mode.LOW_PASS, 2000);

        byte[] input = generateSine(200, 4410);
        byte[] output = filter.processAudio(input);

        double inRms  = rms(input);
        double outRms = rms(output);

        assertTrue(outRms > inRms * 0.7,
                "Low-pass should pass low frequency signal; inRms=" + inRms + " outRms=" + outRms);
    }

    @Test
    @DisplayName("Low-pass: high frequency signal is attenuated above cutoff")
    void testLowPassAttenuatesAboveCutoff() {
        FrequencyFilterStrategy filter = new FrequencyFilterStrategy(
                FrequencyFilterStrategy.Mode.LOW_PASS, 500);

        byte[] input  = generateSine(4000, 4410);
        byte[] output = filter.processAudio(input);

        double inRms  = rms(input);
        double outRms = rms(output);

        assertTrue(outRms < inRms * 0.3,
                "Low-pass should attenuate high frequency; inRms=" + inRms + " outRms=" + outRms);
    }

    @Test
    @DisplayName("Low-pass: DC signal (0 Hz) passes through unchanged")
    void testLowPassPassesDC() {
        FrequencyFilterStrategy filter = new FrequencyFilterStrategy(
                FrequencyFilterStrategy.Mode.LOW_PASS, 1000);

        byte[] input = makeSamples(1000, 1000, 1000, 1000, 1000, 1000, 1000, 1000);

        for (int i = 0; i < 100; i++) filter.processAudio(input);
        byte[] output = filter.processAudio(input);

        short lastOut = readSampleSigned(output, output.length / 2 - 1);
        assertTrue(Math.abs(lastOut - 1000) < 50,
                "Low-pass should pass DC; expected ~1000 got " + lastOut);
    }

    @Test
    @DisplayName("Low-pass: very high cutoff (20000Hz) passes signal almost unchanged")
    void testLowPassHighCutoffPassesAll() {
        FrequencyFilterStrategy filter = new FrequencyFilterStrategy(
                FrequencyFilterStrategy.Mode.LOW_PASS, 20000);

        byte[] input  = generateSine(1000, 4410);
        byte[] output = filter.processAudio(input);

        double inRms  = rms(input);
        double outRms = rms(output);

        assertTrue(outRms > inRms * 0.95,
                "Low-pass at 20kHz should barely affect 1kHz signal");
    }

    @Test
    @DisplayName("High-pass: high frequency signal passes through with high amplitude")
    void testHighPassPassesAboveCutoff() {
        FrequencyFilterStrategy filter = new FrequencyFilterStrategy(
                FrequencyFilterStrategy.Mode.HIGH_PASS, 500);

        byte[] input  = generateSine(4000, 4410);
        byte[] output = filter.processAudio(input);

        double inRms  = rms(input);
        double outRms = rms(output);

        assertTrue(outRms > inRms * 0.5,
                "High-pass should pass high frequency signal; inRms=" + inRms + " outRms=" + outRms);
    }

    @Test
    @DisplayName("High-pass: low frequency signal is attenuated below cutoff")
    void testHighPassAttenuatesBelowCutoff() {
        FrequencyFilterStrategy filter = new FrequencyFilterStrategy(
                FrequencyFilterStrategy.Mode.HIGH_PASS, 4000);

        byte[] input  = generateSine(100, 4410);
        byte[] output = filter.processAudio(input);

        double inRms  = rms(input);
        double outRms = rms(output);

        assertTrue(outRms < inRms * 0.3,
                "High-pass should attenuate low frequency; inRms=" + inRms + " outRms=" + outRms);
    }

    @Test
    @DisplayName("setMode: switching from low-pass to high-pass changes filtering behaviour")
    void testSetMode() {
        FrequencyFilterStrategy filter = new FrequencyFilterStrategy(
                FrequencyFilterStrategy.Mode.LOW_PASS, 500);

        byte[] lowFreq = generateSine(100, 4410);

        byte[] outLP = filter.processAudio(lowFreq);
        double rmsLP = rms(outLP);

        filter.setMode(FrequencyFilterStrategy.Mode.HIGH_PASS);
        byte[] outHP = filter.processAudio(generateSine(100, 4410));
        double rmsHP = rms(outHP);

        assertTrue(rmsLP > rmsHP,
                "After switching to high-pass, low frequency should be more attenuated");
    }

    @Test
    @DisplayName("setCutoff: raising cutoff in low-pass mode attenuates previously passing signal")
    void testSetCutoff() {
        FrequencyFilterStrategy filter = new FrequencyFilterStrategy(
                FrequencyFilterStrategy.Mode.LOW_PASS, 4000);

        byte[] input = generateSine(2000, 4410);

        byte[] outHighCutoff = filter.processAudio(input);
        double rmsHigh = rms(outHighCutoff);

        filter.setCutoff(200);
        filter.processAudio(new byte[input.length]);
        byte[] outLowCutoff = filter.processAudio(input);
        double rmsLow = rms(outLowCutoff);

        assertTrue(rmsHigh > rmsLow,
                "Lowering cutoff should attenuate 2kHz signal more; rmsHigh=" + rmsHigh + " rmsLow=" + rmsLow);
    }

    @Test
    @DisplayName("Output length should equal input length")
    void testOutputLength() {
        FrequencyFilterStrategy filter = new FrequencyFilterStrategy(
                FrequencyFilterStrategy.Mode.LOW_PASS, 1000);

        byte[] input = generateSine(440, 512);
        byte[] output = filter.processAudio(input);

        assertEquals(input.length, output.length,
                "Output must have the same length as input");
    }

    @Test
    @DisplayName("Odd-length input: last byte is passed through unchanged")
    void testOddLengthInput() {
        FrequencyFilterStrategy filter = new FrequencyFilterStrategy(
                FrequencyFilterStrategy.Mode.LOW_PASS, 1000);

        byte[] input = new byte[]{0x10, 0x20, 0x7F};
        byte[] output = filter.processAudio(input);

        assertEquals(input.length, output.length);
        assertEquals(input[2], output[2], "Odd trailing byte must be copied as-is");
    }

    @Test
    @DisplayName("Silent input should produce silent output")
    void testSilencePassThrough() {
        FrequencyFilterStrategy filter = new FrequencyFilterStrategy(
                FrequencyFilterStrategy.Mode.LOW_PASS, 1000);

        byte[] silence = new byte[1024];
        byte[] output  = filter.processAudio(silence);

        for (byte b : output) {
            assertEquals(0, b, "All output bytes should be zero for silent input");
        }
    }
}