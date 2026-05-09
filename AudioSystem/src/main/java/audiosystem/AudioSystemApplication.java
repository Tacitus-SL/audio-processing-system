package audiosystem;

import audiosystem.channel.Channel;
import audiosystem.consumer.FileWriterConsumer;
import audiosystem.consumer.SpeakerConsumer;
import audiosystem.pipeline.AudioPipeline;
import audiosystem.pipeline.Pipeline;
import audiosystem.processing.EchoStrategy;
import audiosystem.processing.ProcessorChain;
import audiosystem.processing.VolumeControlStrategy;
import audiosystem.source.SineWaveGenerator;
import audiosystem.source.WAVFileReader;
import audiosystem.util.SystemLogger;
import audiosystem.util.WAVUtils;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import javax.sound.sampled.AudioFormat;
import java.io.File;

@SpringBootApplication
public class AudioSystemApplication {

    public static void main(String[] args) {
        // 1. Создаем трубы
        Channel channel1 = new Channel(20);
        Channel channel2 = new Channel(20);

        // 2. Создаем элементы
        SineWaveGenerator generator = new SineWaveGenerator(440.0, 3.0); // 3 секунды звука
        ProcessorChain chain = new ProcessorChain().add(new VolumeControlStrategy(0.5));
        SpeakerConsumer speaker = new SpeakerConsumer(channel2); // Колонки

        // 3. Строим Конвейер через крутой Builder
        Pipeline pipeline = AudioPipeline.builder()
                .source(() -> {
                    try {
                        // Для SineWaveGenerator передаем формат вручную
                        AudioFormat format = new AudioFormat(44100, 16, 1, true, false);
                        channel1.addSubchannelData("format", format);
                        
                        // Источник кидает звук и потом пустой массив (конец)
                        channel1.addAudioData(generator.generate());
                        channel1.addAudioData(new byte[0]);
                    } catch (InterruptedException e) {}
                })
                .channel(channel1)
                .processor(chain)
                .channel(channel2)
                .sink(speaker::receiveAndPlay)
                .build();

        // 4. Запуск!
        pipeline.start();

        // Ждем 4 секунды, чтобы дать звуку доиграть, затем корректно завершаем потоки
        try {
            Thread.sleep(4000);
        } catch (InterruptedException e) {}

        pipeline.stop();
    }

    /**
     * Demonstrates the basic audio processing pipeline:
     * SineWaveGenerator -> ProcessorChain -> WAV file
     */
    private static void demo() {
        try {
            SystemLogger.logInfo("=== Audio Processing System Demo ===");

            Channel sourceToProcessorChannel = new Channel(10);
            Channel processorToSinkChannel = new Channel(10);

            SineWaveGenerator generator = new SineWaveGenerator(440.0, 2.0, 0.5);
            ProcessorChain chain = new ProcessorChain().add(new VolumeControlStrategy(1.5));
            FileWriterConsumer fileWriter = new FileWriterConsumer(new File("demo_output.wav"), processorToSinkChannel);

            Thread sinkThread = new Thread(() -> {
                try {
                    fileWriter.receiveAndWrite();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });

            Thread processorThread = new Thread(() -> {
                try {
                    // Пересылаем метаданные из входного канала в выходной
                    AudioFormat format = (AudioFormat) sourceToProcessorChannel.takeSubchannelData("format");
                    processorToSinkChannel.addSubchannelData("format", format);

                    while (true) {
                        byte[] input = sourceToProcessorChannel.takeAudioData();

                        if (input.length == 0) {
                            processorToSinkChannel.addAudioData(new byte[0]);
                            break;
                        }

                        byte[] output = chain.processAudio(input);

                        processorToSinkChannel.addAudioData(output);
                    }
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            });

            Thread sourceThread = new Thread(() -> {
                try {
                    SystemLogger.logInfo("[Source] Генерирую звук...");
                    
                    // Передаем формат
                    AudioFormat format = new AudioFormat(44100, 16, 1, true, false);
                    sourceToProcessorChannel.addSubchannelData("format", format);

                    byte[] audioData = generator.generate();

                    sourceToProcessorChannel.addAudioData(audioData);
                    sourceToProcessorChannel.addAudioData(new byte[0]);

                    SystemLogger.logInfo("[Source] Данные отправлены в канал.");
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            });

            sinkThread.start();
            processorThread.start();
            sourceThread.start();

            sinkThread.join();

            SystemLogger.logInfo("=== Demo complete! ===");
        } catch (Exception e) {
            SystemLogger.logError("Demo failed", e);
        }
    }

    private static void demoPlayback() {
        try {
            System.out.println("=== Тест воспроизведения через Builder ===");

            File inputFile = new File("demo_output.wav");

            // 1. Создаем трубы
            Channel inChannel = new Channel(20);
            Channel outChannel = new Channel(20);

            // 2. Инициализируем объекты
            WAVFileReader reader = new WAVFileReader(inputFile, inChannel);
            ProcessorChain effects = new ProcessorChain()
                    .add(new VolumeControlStrategy(0.8)) // Немного убавим звук
                    .add(new EchoStrategy(300, 0.5, 44100)); // Добавим эхо
            SpeakerConsumer speaker = new SpeakerConsumer(outChannel);

            // 3. Собираем конвейер через BUILDER (Прямо как в задании на стр. 4!)
            Pipeline pipeline = AudioPipeline.builder()
                    .source(reader::readAndSend)    // Источник (теперь кидает формат)
                    .channel(inChannel)             // Труба до эффектов
                    .processor(effects)             // Эффекты (теперь пробрасывают формат)
                    .channel(outChannel)            // Труба после эффектов
                    .sink(speaker::receiveAndPlay)  // Динамики (теперь ждут формат)
                    .build();

            // 4. Запускаем конвейер!
            pipeline.start();

            // Просто ждем, пока музыка доиграет (например, 10 секунд), потом закрываем
            Thread.sleep(10000);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
