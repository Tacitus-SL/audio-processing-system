package audiosystem;

import audiosystem.config.ConfigManagerUI;
import audiosystem.channel.Channel;
import audiosystem.consumer.FileWriterConsumer;
import audiosystem.consumer.SpeakerConsumer;
import audiosystem.pipeline.AudioPipeline;
import audiosystem.pipeline.Pipeline;
import audiosystem.processing.EchoStrategy;
import audiosystem.processing.NoiseGateStrategy;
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
        if (args.length > 0 && args[0].equals("--demo")) {
            runDemo();
        } else {
            SystemLogger.logInfo("Starting ConfigManager UI...");
            ConfigManagerUI.launchUI(args);
        }
    }

    private static void runDemo() {
        SystemLogger.logInfo("=== Starting Advanced Audio Pipeline Demo (Problem 2) ===");

        // 1. Создаем трубы
        Channel channel1 = new Channel(20);
        Channel channel2 = new Channel(20);

        // 2. Создаем компоненты
        // Генерируем 3 секунды звука (частота 440Гц - Ля)
        SineWaveGenerator generator = new SineWaveGenerator(440.0, 3.0, 0.5); 

        // Создаем цепочку эффектов: Noise Gate -> Volume Control -> Echo
        ProcessorChain chain = new ProcessorChain()
                .add(new NoiseGateStrategy(1000))       // Убираем совсем тихие шумы
                .add(new VolumeControlStrategy(1.2))    // Чуть-чуть усиливаем
                .add(new EchoStrategy(400, 0.6, 44100)); // Добавляем заметное эхо (400мс)

        SpeakerConsumer speaker = new SpeakerConsumer(channel2);
        
        // Создаем файл для записи параллельно с воспроизведением
        File outputFile = new File("processed_demo.wav");
        FileWriterConsumer fileWriter = new FileWriterConsumer(outputFile, channel2);

        // 3. Строим Конвейер через Builder
        Pipeline pipeline = AudioPipeline.builder()
                .source(() -> {
                    try {
                        SystemLogger.logInfo("[Source] Генерирую синусоиду...");
                        AudioFormat format = new AudioFormat(44100, 16, 1, true, false);
                        channel1.addSubchannelData("format", format);
                        
                        byte[] audioData = generator.generate();
                        channel1.addAudioData(audioData);
                        channel1.addAudioData(new byte[0]); // Сигнал конца
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                })
                .channel(channel1)
                .processor(chain)
                .channel(channel2)
                .sink(() -> {
                    try {
                        speaker.receiveAndPlay();
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                })  // Первый потребитель: колонки
                .sink(() -> {                    // Второй потребитель: файл
                    try {
                        fileWriter.receiveAndWrite();
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                })
                .build();

        // 4. Запуск!
        pipeline.start();

        // Ждем завершения (3 сек звука + эхо + время на запись)
        try {
            Thread.sleep(6000);
        } catch (InterruptedException e) {}

        pipeline.stop();
        SystemLogger.logInfo("=== Demo Finished. File saved to: " + outputFile.getAbsolutePath() + " ===");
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
                    .source(() -> {
                        try {
                            reader.readAndSend();
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    })    // Источник (теперь кидает формат)
                    .channel(inChannel)             // Труба до эффектов
                    .processor(effects)             // Эффекты (теперь пробрасывают формат)
                    .channel(outChannel)            // Труба после эффектов
                    .sink(() -> {
                        try {
                            speaker.receiveAndPlay();
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    })  // Динамики (теперь ждут формат)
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
