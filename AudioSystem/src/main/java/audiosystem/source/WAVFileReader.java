package audiosystem.source;

import audiosystem.audiostream.AudioStream;

import javax.sound.sampled.*;
import java.io.File;
import java.io.IOException;

public class WAVFileReader implements AudioStream {

    private final File file;
    private AudioInputStream audioInputStream;
    private AudioFormat format;
    private final byte[] buffer = new byte[4096];

    public WAVFileReader(File file) throws UnsupportedAudioFileException, IOException {
        this.file = file;
        AudioInputStream stream = AudioSystem.getAudioInputStream(file);
        AudioFormat baseFormat = stream.getFormat();
        
        if (baseFormat.getEncoding() != AudioFormat.Encoding.PCM_SIGNED) {
            AudioFormat targetFormat = new AudioFormat(
                AudioFormat.Encoding.PCM_SIGNED,
                baseFormat.getSampleRate(),
                16,
                baseFormat.getChannels(),
                baseFormat.getChannels() * 2,
                baseFormat.getSampleRate(),
                false
            );
            this.audioInputStream = AudioSystem.getAudioInputStream(targetFormat, stream);
            this.format = targetFormat;
        } else {
            this.audioInputStream = stream;
            this.format = baseFormat;
        }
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
