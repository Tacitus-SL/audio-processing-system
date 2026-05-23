package audiosystem.source;

import audiosystem.audiostream.AudioStream;

import javax.sound.sampled.AudioFormat;
import java.io.IOException;

public class SineWaveSource implements AudioStream {

    private final SineWaveGenerator generator;
    private final AudioFormat format;
    private static final int BUFFER_SIZE = 4096;

    public SineWaveSource(double frequency, double durationSeconds, double amplitude) {
        this.generator = new SineWaveGenerator(frequency, durationSeconds, amplitude);
        this.format = new AudioFormat(44100, 16, 1, true, false);
    }

    public void setFrequency(double frequency) {
        generator.setFrequency(frequency);
    }

    public AudioFormat getFormat() {
        return format;
    }

    @Override
    public byte[] read() throws IOException {
        return generator.generateBuffer(BUFFER_SIZE);
    }

    @Override
    public void write(byte[] data) throws IOException {
        throw new UnsupportedOperationException("SineWaveSource does not support writing.");
    }

    @Override
    public void close() throws IOException {
    }
}