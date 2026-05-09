package audiosystem.consumer;

import audiosystem.channel.Channel;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * FileWriter
 * Writes audio data received from a Channel to a file.
 */
public class FileWriter {

    private final File file;
    private final Channel channel;

    private final int sampleRate = 44100;
    private final int channels = 1;
    private final int bitDepth = 16;

    public FileWriter(File file, Channel channel) {
        this.file = file;
        this.channel = channel;
    }

    public void receiveAndWrite() throws IOException, InterruptedException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        System.out.println("[FileWriter] Ожидаю данные из канала...");

        while (true) {
            byte[] data = channel.takeAudioData();

            if (data.length == 0) {
                System.out.println("[FileWriter] Получен сигнал окончания. Сохраняю файл...");
                break;
            }

            buffer.write(data);
        }

        WAVUtils.writeWAV(file, buffer.toByteArray(), sampleRate, channels, bitDepth);
        System.out.println("[FileWriter] Файл успешно сохранен: " + file.getAbsolutePath());
    }
}