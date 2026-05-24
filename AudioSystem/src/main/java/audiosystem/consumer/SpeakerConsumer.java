package audiosystem.consumer;

import audiosystem.audiostream.AudioStream;

import javax.sound.sampled.*;
import java.io.IOException;

public class SpeakerConsumer implements AudioStream {

    private SourceDataLine speakers;
    private final AudioFormat format;
    private static final int BUFFER_SIZE = 2048;

    public SpeakerConsumer(AudioFormat format) throws LineUnavailableException {
        this.format = format;
        DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
        this.speakers = (SourceDataLine) AudioSystem.getLine(info);
        this.speakers.open(format, BUFFER_SIZE);
        this.speakers.start();
    }

    @Override
    public byte[] read() throws IOException {
        throw new UnsupportedOperationException("SpeakerConsumer does not support reading.");
    }

    @Override
    public void write(byte[] data) throws IOException {
        if (speakers != null && data.length > 0 && !Thread.currentThread().isInterrupted()) {
            speakers.write(data, 0, data.length);
        }
    }

    @Override
    public void close() throws IOException {
        if (speakers != null) {
            final SourceDataLine line = speakers;
            speakers = null;
            new Thread(() -> {
                line.stop();
                line.flush();
                line.close();
            }, "speaker-closer").start();
        }
    }
}