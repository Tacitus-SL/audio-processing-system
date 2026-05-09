package audiosystem.consumer;

import audiosystem.channel.Channel;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;

public class SpeakerConsumer {

    private final Channel channel;
    private final int sampleRate;

    public SpeakerConsumer(Channel channel) {
        this.channel = channel;
        this.sampleRate = 44100;
    }

    public void receiveAndPlay() {
        System.out.println("[SpeakerConsumer] Ожидаю данные для воспроизведения...");

        AudioFormat format = new AudioFormat(sampleRate, 16, 1, true, false);
        DataLine.Info info = new DataLine.Info(SourceDataLine.class, format);

        try (SourceDataLine speakers = (SourceDataLine) AudioSystem.getLine(info)) {
            speakers.open(format);
            speakers.start();

            while (true) {
                byte[] data = channel.takeAudioData();

                if (data.length == 0) {
                    break;
                }

                speakers.write(data, 0, data.length);
            }

            System.out.println("[SpeakerConsumer] Воспроизведение окончено.");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}