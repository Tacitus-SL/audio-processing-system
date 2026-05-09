package audiosystem.consumer;

import audiosystem.channel.Channel;
import audiosystem.util.WAVUtils;

import javax.sound.sampled.AudioFormat;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;

/**
 * FileWriterConsumer
 * Writes audio data received from a Channel to a file.
 */
public class FileWriterConsumer {

    private final File file;
    private final Channel channel;

    public FileWriterConsumer(File file, Channel channel) {
        this.file = file;
        this.channel = channel;
    }

    public void receiveAndWrite() throws IOException, InterruptedException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();

        System.out.println("[FileWriterConsumer] Ожидаю метаданные формата...");
        AudioFormat format = (AudioFormat) channel.takeSubchannelData("format");
        
        int sampleRate = (int) format.getSampleRate();
        int channels = format.getChannels();
        int bitDepth = format.getSampleSizeInBits();

        System.out.println("[FileWriterConsumer] Формат получен: " + sampleRate + "Hz, " + channels + "ch, " + bitDepth + "bit");
        System.out.println("[FileWriterConsumer] Ожидаю данные из канала...");

        while (true) {
            byte[] data = channel.takeAudioData();

            if (data.length == 0) {
                System.out.println("[FileWriterConsumer] Получен сигнал окончания. Сохраняю файл...");
                break;
            }

            buffer.write(data);
        }

        WAVUtils.writeWAV(file, buffer.toByteArray(), sampleRate, channels, bitDepth);
        System.out.println("[FileWriterConsumer] Файл успешно сохранен: " + file.getAbsolutePath());
    }
}