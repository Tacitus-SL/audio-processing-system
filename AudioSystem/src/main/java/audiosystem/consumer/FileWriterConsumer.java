package audiosystem.consumer;

import audiosystem.audiostream.AudioStream;
import audiosystem.util.WAVUtils;
import audiosystem.util.SystemLogger;
import javax.sound.sampled.AudioFormat;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;

public class FileWriterConsumer implements AudioStream {

    private final File file;
    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private final AudioFormat format;

    public FileWriterConsumer(File file, AudioFormat format) {
        this.file = file;
        this.format = format;
    }

    @Override
    public byte[] read() throws IOException {
        throw new UnsupportedOperationException("FileWriterConsumer does not support reading.");
    }

    @Override
    public void close() throws IOException {
        try {
            int sampleRate = (int) format.getSampleRate();
            int channels = format.getChannels();
            int bitDepth = format.getSampleSizeInBits();
            WAVUtils.writeWAV(file, buffer.toByteArray(), sampleRate, channels, bitDepth);
            SystemLogger.logInfo("File saved: " + file.getAbsolutePath());
        } catch (Throwable t) {
            SystemLogger.logError("Failed to save WAV file", (Exception) t);
        }
    }

    @Override
    public void write(byte[] data) throws IOException {
        if (data.length > 0) {
            buffer.write(data);
        }
    }
}