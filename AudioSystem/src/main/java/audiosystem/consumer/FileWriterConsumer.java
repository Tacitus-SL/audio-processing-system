package audiosystem.consumer;

import audiosystem.audiostream.AudioStream;
import audiosystem.util.WAVUtils;
import audiosystem.util.SystemLogger;
import javax.sound.sampled.AudioFormat;
import java.io.RandomAccessFile;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;

public class FileWriterConsumer implements AudioStream {

    private final File file;
    private final AudioFormat format;
    private RandomAccessFile raf;
    private long totalBytesWritten = 0;

    private long startTimeNs = -1;

    public FileWriterConsumer(File file, AudioFormat format) throws IOException {
        this.file = file;
        this.format = format;
        if (file.exists()) file.delete();
        this.raf = new RandomAccessFile(file, "rw");
        raf.write(WAVUtils.createHeader(0,
            (int) format.getSampleRate(),
            format.getChannels(),
            format.getSampleSizeInBits()));
    }

    @Override
    public void write(byte[] data) throws IOException {
        if (data == null || data.length == 0) return;

        if (startTimeNs < 0) startTimeNs = System.nanoTime();

        long elapsedNs = System.nanoTime() - startTimeNs;
        int bytesPerSecond = (int)(format.getSampleRate()
            * format.getChannels()
            * format.getSampleSizeInBits() / 8);
        long expectedBytes = (long)(elapsedNs / 1_000_000_000.0 * bytesPerSecond);

        if (totalBytesWritten >= expectedBytes) {
            long excessBytes = totalBytesWritten - expectedBytes;
            long waitMs = (long)(excessBytes * 1000.0 / bytesPerSecond);
            if (waitMs > 0) {
                try {
                    Thread.sleep(waitMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }

        raf.write(data);
        totalBytesWritten += data.length;
    }

    @Override
    public void close() throws IOException {
        if (raf == null) return;
        try {
            raf.setLength(WAVUtils.HEADER_SIZE + totalBytesWritten);
            raf.seek(0);
            raf.write(WAVUtils.createHeader(
                (int) totalBytesWritten,
                (int) format.getSampleRate(),
                format.getChannels(),
                format.getSampleSizeInBits()));
            SystemLogger.logInfo("File saved: " + file.getAbsolutePath()
                + " (" + totalBytesWritten + " bytes, "
                + String.format("%.2f", totalBytesWritten / (format.getSampleRate()
                    * format.getChannels() * format.getSampleSizeInBits() / 8.0))
                + "s)");
        } finally {
            raf.close();
            raf = null;
        }
    }

    @Override
    public byte[] read() throws IOException {
        throw new UnsupportedOperationException("FileWriterConsumer does not support reading.");
    }
}