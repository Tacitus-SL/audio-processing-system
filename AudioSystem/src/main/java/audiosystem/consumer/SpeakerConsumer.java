package audiosystem.consumer;

import audiosystem.audiostream.AudioStream;

import javax.sound.sampled.*;
import java.io.IOException;

/**
 * SpeakerConsumer
 * Plays audio data using the system speaker and implements AudioStream interface.
 */
public class SpeakerConsumer implements AudioStream {

    private SourceDataLine speakers;
    private final AudioFormat format;

    public SpeakerConsumer(AudioFormat format) throws LineUnavailableException {
        this.format = format;
        DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);
        this.speakers = (SourceDataLine) AudioSystem.getLine(info);
        this.speakers.open(format);
        this.speakers.start();
    }

    @Override
    public byte[] read() throws IOException {
        throw new UnsupportedOperationException("SpeakerConsumer does not support reading.");
    }

    @Override
    public void write(byte[] data) throws IOException {
        if (speakers != null && data.length > 0) {
            speakers.write(data, 0, data.length);
        }
    }

    @Override
    public void close() throws IOException {
        if (speakers != null) {
            speakers.drain();
            speakers.stop();
            speakers.close();
            speakers = null;
        }
    }
}