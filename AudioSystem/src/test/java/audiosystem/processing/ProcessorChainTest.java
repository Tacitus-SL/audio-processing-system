package audiosystem.processing;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ProcessorChainTest {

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
    @DisplayName("Empty chain passes data through unchanged")
    void testEmptyChain() {
        ProcessorChain chain = new ProcessorChain();
        byte[] input  = makeSamples(100, 200, 300);
        byte[] output = chain.processAudio(input);

        assertArrayEquals(input, output);
    }

    @Test
    @DisplayName("Single processor: chain delegates to it correctly")
    void testSingleProcessor() {
        ProcessorChain chain = new ProcessorChain();
        chain.add(new GainStrategy(2.0));

        byte[] input  = makeSamples(500, 1000);
        byte[] output = chain.processAudio(input);

        assertEquals(1000, readSample(output, 0));
        assertEquals(2000, readSample(output, 1));
    }

    @Test
    @DisplayName("Processors are applied in insertion order")
    void testOrderOfExecution() {
        ProcessorChain chain = new ProcessorChain();
        chain.add(new GainStrategy(2.0));
        chain.add(new NoiseGateStrategy(1500));

        byte[] input  = makeSamples(1000);
        byte[] output = chain.processAudio(input);

        assertEquals(2000, readSample(output, 0),
                "gain×2 then gate(1500): 1000→2000→passes, should be 2000");
    }

    @Test
    @DisplayName("Reversed order produces different result — proves order matters")
    void testOrderMatters() {
        ProcessorChain chain = new ProcessorChain();
        chain.add(new NoiseGateStrategy(1500));
        chain.add(new GainStrategy(2.0));

        byte[] input  = makeSamples(1000);
        byte[] output = chain.processAudio(input);

        assertEquals(0, readSample(output, 0),
                "gate(1500) then gain×2: 1000 gated to 0, then 0*2=0");
    }

    @Test
    @DisplayName("add() returns the chain itself for fluent chaining")
    void testFluentApi() {
        ProcessorChain chain = new ProcessorChain();
        ProcessorChain returned = chain.add(new GainStrategy(1.0));

        assertSame(chain, returned, "add() should return the same ProcessorChain instance");
    }

    @Test
    @DisplayName("size() reflects number of added processors")
    void testSize() {
        ProcessorChain chain = new ProcessorChain();
        assertEquals(0, chain.size());

        chain.add(new GainStrategy(1.0));
        assertEquals(1, chain.size());

        chain.add(new VolumeControlStrategy(0.5));
        chain.add(new NoiseGateStrategy(100));
        assertEquals(3, chain.size());
    }

    @Test
    @DisplayName("getProcessors() returns unmodifiable view")
    void testGetProcessorsUnmodifiable() {
        ProcessorChain chain = new ProcessorChain();
        chain.add(new GainStrategy(1.0));

        assertThrows(UnsupportedOperationException.class,
                () -> chain.getProcessors().add(new GainStrategy(2.0)),
                "getProcessors() should return an unmodifiable list");
    }

    @Test
    @DisplayName("getProcessors() contains the processors in insertion order")
    void testGetProcessorsOrder() {
        GainStrategy g = new GainStrategy(1.0);
        VolumeControlStrategy v = new VolumeControlStrategy(0.5);
        NoiseGateStrategy n = new NoiseGateStrategy(100);

        ProcessorChain chain = new ProcessorChain();
        chain.add(g).add(v).add(n);

        assertSame(g, chain.getProcessors().get(0));
        assertSame(v, chain.getProcessors().get(1));
        assertSame(n, chain.getProcessors().get(2));
    }

    @Test
    @DisplayName("add() throws for null processor")
    void testAddNullThrows() {
        ProcessorChain chain = new ProcessorChain();
        assertThrows(IllegalArgumentException.class,
                () -> chain.add(null),
                "Adding null processor should throw IllegalArgumentException");
    }

    @Test
    @DisplayName("All processors are called exactly once per processAudio call")
    void testEachProcessorCalledOnce() {
        AtomicInteger callCount = new AtomicInteger(0);

        AudioProcessingStrategy counter = data -> {
            callCount.incrementAndGet();
            return data;
        };

        ProcessorChain chain = new ProcessorChain();
        chain.add(counter);
        chain.add(counter);
        chain.add(counter);

        chain.processAudio(makeSamples(100, 200));

        assertEquals(3, callCount.get(),
                "Each processor should be called exactly once");
    }

    @Test
    @DisplayName("MonoToStereo in chain doubles output length")
    void testMonoToStereoInChain() {
        ProcessorChain chain = new ProcessorChain();
        chain.add(new GainStrategy(1.0));
        chain.add(new MonoToStereoStrategy());

        byte[] input  = makeSamples(100, 200, 300);
        byte[] output = chain.processAudio(input);

        assertEquals(input.length * 2, output.length,
                "MonoToStereo in chain should double the output length");
    }

    @Test
    @DisplayName("Chain with gain×0.5 and gain×2.0 approximates identity")
    void testChainApproximatesIdentity() {
        ProcessorChain chain = new ProcessorChain();
        chain.add(new VolumeControlStrategy(0.5));
        chain.add(new VolumeControlStrategy(2.0));

        byte[] input  = makeSamples(1000, 2000, 5000);
        byte[] output = chain.processAudio(input);

        for (int i = 0; i < 3; i++) {
            assertEquals(readSample(input, i), readSample(output, i), 1,
                    "Chain of 0.5×2.0 should be identity (within rounding)");
        }
    }
}