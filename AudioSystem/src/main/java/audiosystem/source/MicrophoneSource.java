package audiosystem.source;

import audiosystem.audiostream.AudioStream;

import javax.sound.sampled.*;
import java.io.IOException;

/**
 * MicrophoneSource
 * Captures audio from the system microphone and implements AudioStream interface.
 */
public class MicrophoneSource implements AudioStream {

    private TargetDataLine line;
    private final AudioFormat format;
    private final byte[] buffer = new byte[4096];

    public MicrophoneSource(AudioFormat format) throws LineUnavailableException {
        this.format = format;
        DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
        if (!AudioSystem.isLineSupported(info)) {
            throw new LineUnavailableException("Microphone with specified format is not supported");
        }
        this.line = (TargetDataLine) AudioSystem.getLine(info);
        this.line.open(format);
        this.line.start();
    }

    @Override
    public byte[] read() throws IOException {
        if (line == null) {
            return new byte[0];
        }
        int bytesRead = line.read(buffer, 0, buffer.length);
        if (bytesRead <= 0) {
            return new byte[0];
        }
        byte[] data = new byte[bytesRead];
        System.arraycopy(buffer, 0, data, 0, bytesRead);
        return data;
    }

    @Override
    public void write(byte[] data) throws IOException {
        throw new UnsupportedOperationException("MicrophoneSource does not support writing.");
    }

    @Override
    public void close() throws IOException {
        if (line != null) {
            line.stop();
            line.close();
            line = null;
        }
    }

    public AudioFormat getFormat() {
        return format;
    }
}
