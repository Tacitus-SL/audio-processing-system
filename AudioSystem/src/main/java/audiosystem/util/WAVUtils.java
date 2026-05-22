package audiosystem.util;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class WAVUtils {

    public static final int HEADER_SIZE = 44;

    public static void writeWAV(File file, byte[] audioData,
                                int sampleRate, int numChannels, int bitsPerSample)
            throws IOException {
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(createHeader(audioData.length, sampleRate, numChannels, bitsPerSample));
            fos.write(audioData);
        }
    }

    public static byte[] createHeader(int dataSize, int sampleRate,
                                      int numChannels, int bitsPerSample) {
        int byteRate = sampleRate * numChannels * bitsPerSample / 8;
        int blockAlign = numChannels * bitsPerSample / 8;

        ByteBuffer header = ByteBuffer.allocate(HEADER_SIZE).order(ByteOrder.LITTLE_ENDIAN);

        header.put("RIFF".getBytes());
        header.putInt(dataSize + 36);
        header.put("WAVE".getBytes());

        header.put("fmt ".getBytes());
        header.putInt(16);
        header.putShort((short) 1);
        header.putShort((short) numChannels);
        header.putInt(sampleRate);
        header.putInt(byteRate);
        header.putShort((short) blockAlign);
        header.putShort((short) bitsPerSample);

        header.put("data".getBytes());
        header.putInt(dataSize);

        return header.array();
    }

    public static byte[] readPCMData(File file) throws IOException {
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] header = new byte[HEADER_SIZE];
            if (fis.read(header) < HEADER_SIZE) {
                throw new IOException("File too small to be a valid WAV file");
            }

            if (header[0] != 'R' || header[1] != 'I' || header[2] != 'F' || header[3] != 'F') {
                throw new IOException("Not a valid WAV file: missing RIFF marker");
            }

            int dataSize = ByteBuffer.wrap(header, 40, 4).order(ByteOrder.LITTLE_ENDIAN).getInt();

            byte[] audioData = new byte[dataSize];
            int totalRead = 0;
            while (totalRead < dataSize) {
                int read = fis.read(audioData, totalRead, dataSize - totalRead);
                if (read == -1) break;
                totalRead += read;
            }

            return audioData;
        }
    }

    public static int readSampleRate(File file) throws IOException {
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] header = new byte[HEADER_SIZE];
            if (fis.read(header) < HEADER_SIZE) {
                throw new IOException("File too small to be a valid WAV file");
            }
            return ByteBuffer.wrap(header, 24, 4).order(ByteOrder.LITTLE_ENDIAN).getInt();
        }
    }

    public static int readNumChannels(File file) throws IOException {
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] header = new byte[HEADER_SIZE];
            if (fis.read(header) < HEADER_SIZE) {
                throw new IOException("File too small to be a valid WAV file");
            }
            return ByteBuffer.wrap(header, 22, 2).order(ByteOrder.LITTLE_ENDIAN).getShort();
        }
    }

    public static int readBitsPerSample(File file) throws IOException {
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] header = new byte[HEADER_SIZE];
            if (fis.read(header) < HEADER_SIZE) {
                throw new IOException("File too small to be a valid WAV file");
            }
            return ByteBuffer.wrap(header, 34, 2).order(ByteOrder.LITTLE_ENDIAN).getShort();
        }
    }
}
