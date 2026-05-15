package audiosystem.source;

import audiosystem.audiostream.AudioStream;

import javax.sound.sampled.*;
import java.io.File;
import java.io.IOException;

/**
 * WAVFileReader
 * Reads audio data from a WAV file and implements AudioStream interface.
 */
public class WAVFileReader implements AudioStream {

    private final File file;
    private AudioInputStream audioInputStream;
    private AudioFormat format;
    private final byte[] buffer = new byte[4096];

    public WAVFileReader(File file) throws UnsupportedAudioFileException, IOException {
        this.file = file;
        this.audioInputStream = AudioSystem.getAudioInputStream(file);
        this.format = audioInputStream.getFormat();
    }

    public AudioFormat getFormat() {
        return format;
    }

    @Override
    public byte[] read() throws IOException {
        if (audioInputStream == null) {
            return new byte[0];
        }
        int bytesRead = audioInputStream.read(buffer);
        if (bytesRead == -1) {
            return new byte[0];
        }
        byte[] data = new byte[bytesRead];
        System.arraycopy(buffer, 0, data, 0, bytesRead);
        return data;
    }

    @Override
    public void write(byte[] data) throws IOException {
        throw new UnsupportedOperationException("WAVFileReader does not support writing.");
    }

    @Override
    public void close() throws IOException {
        if (audioInputStream != null) {
            audioInputStream.close();
            audioInputStream = null;
        }
    }
}
