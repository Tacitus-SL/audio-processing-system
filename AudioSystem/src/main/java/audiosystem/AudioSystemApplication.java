package audiosystem;

import audiosystem.config.ConfigManagerUI;
import audiosystem.channel.Channel;
import audiosystem.consumer.FileWriterConsumer;
import audiosystem.consumer.SpeakerConsumer;
import audiosystem.pipeline.AudioPipeline;
import audiosystem.pipeline.Pipeline;
import audiosystem.processing.DistortionStrategy;
import audiosystem.processing.EchoStrategy;
import audiosystem.processing.NoiseGateStrategy;
import audiosystem.processing.ProcessorChain;
import audiosystem.processing.VolumeControlStrategy;
import audiosystem.source.SineWaveSource;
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
        } else if (args.length > 0 && args[0].equals("--distortion")) {
            runDistortionDemo();
        } else {
            SystemLogger.logInfo("Starting ConfigManager UI...");
            ConfigManagerUI.launchUI(args);
        }
    }

    private static void runDistortionDemo() {
        SystemLogger.logInfo("=== Starting Distortion Demo ===");

        Channel ch1 = new Channel(10);
        Channel ch2 = new Channel(10);

        try {
            AudioFormat format = new AudioFormat(44100, 16, 1, true, false);
            SineWaveSource source = new SineWaveSource(220.0, 2.0, 0.8);
            SpeakerConsumer speaker = new SpeakerConsumer(format);

            ProcessorChain chain = new ProcessorChain()
                    .add(new DistortionStrategy(5.0, 0.5)); // Большой gain и низкий threshold для сочного дисторшна

            Pipeline pipeline = AudioPipeline.builder()
                    .source(source)
                    .format(format)
                    .channel(ch1)
                    .processor(chain)
                    .channel(ch2)
                    .sink(speaker)
                    .build();

            pipeline.start();
            Thread.sleep(3000);
            pipeline.stop();
        } catch (Exception e) {
            e.printStackTrace();
        }
        SystemLogger.logInfo("=== Distortion Demo Finished ===");
    }

    private static void runDemo() {
        SystemLogger.logInfo("=== Starting Advanced Audio Pipeline Demo (Problem 2) ===");

        // 1. Создаем трубы
        Channel channel1 = new Channel(20);
        Channel channel2 = new Channel(20);

        try {
            // 2. Создаем компоненты
            AudioFormat format = new AudioFormat(44100, 16, 1, true, false);
            SineWaveSource source = new SineWaveSource(440.0, 3.0, 0.5); 
            SpeakerConsumer speaker = new SpeakerConsumer(format);
            File outputFile = new File("processed_demo.wav");
            FileWriterConsumer fileWriter = new FileWriterConsumer(outputFile, format);

            // Создаем цепочку эффектов: Noise Gate -> Volume Control -> Echo
            ProcessorChain chain = new ProcessorChain()
                    .add(new NoiseGateStrategy(1000))       // Убираем совсем тихие шумы
                    .add(new VolumeControlStrategy(1.2))    // Чуть-чуть усиливаем
                    .add(new EchoStrategy(400, 0.6, 44100)); // Добавляем заметное эхо (400мс)

            // 3. Строим Конвейер через Builder
            Pipeline pipeline = AudioPipeline.builder()
                    .source(source)
                    .format(format)
                    .channel(channel1)
                    .processor(chain)
                    .channel(channel2)
                    .sink(speaker)
                    .sink(fileWriter)
                    .build();

            // 4. Запуск!
            pipeline.start();

            // Ждем завершения (3 сек звука + эхо + время на запись)
            Thread.sleep(6000);
            pipeline.stop();
        } catch (Exception e) {
            e.printStackTrace();
        }
        SystemLogger.logInfo("=== Demo Finished ===");
    }

    /**
     * Demonstrates the basic audio processing pipeline:
     * SineWaveSource -> ProcessorChain -> WAV file
     */
    private static void demo() {
        try {
            SystemLogger.logInfo("=== Audio Processing System Demo ===");

            AudioFormat format = new AudioFormat(44100, 16, 1, true, false);
            SineWaveSource source = new SineWaveSource(440.0, 2.0, 0.5);
            ProcessorChain chain = new ProcessorChain().add(new VolumeControlStrategy(1.5));
            FileWriterConsumer fileWriter = new FileWriterConsumer(new File("demo_output.wav"), format);

            Pipeline pipeline = AudioPipeline.builder()
                    .source(source)
                    .format(format)
                    .channel(new Channel(10))
                    .processor(chain)
                    .channel(new Channel(10))
                    .sink(fileWriter)
                    .build();

            pipeline.start();
            Thread.sleep(3000);
            pipeline.stop();

            SystemLogger.logInfo("=== Demo complete! ===");
        } catch (Exception e) {
            SystemLogger.logError("Demo failed", e);
        }
    }

    private static void demoPlayback() {
        try {
            System.out.println("=== Тест воспроизведения через Builder ===");

            File inputFile = new File("demo_output.wav");
            if (!inputFile.exists()) {
                System.out.println("Файл demo_output.wav не найден. Сначала запустите demo()");
                return;
            }

            WAVFileReader reader = new WAVFileReader(inputFile);
            AudioFormat format = reader.getFormat();
            
            ProcessorChain effects = new ProcessorChain()
                    .add(new VolumeControlStrategy(0.8)) // Немного убавим звук
                    .add(new EchoStrategy(300, 0.5, 44100)); // Добавим эхо
            
            SpeakerConsumer speaker = new SpeakerConsumer(format);

            Pipeline pipeline = AudioPipeline.builder()
                    .source(reader)
                    .format(format)
                    .channel(new Channel(20))
                    .processor(effects)
                    .channel(new Channel(20))
                    .sink(speaker)
                    .build();

            pipeline.start();
            Thread.sleep(4000);
            pipeline.stop();
            System.out.println("=== Воспроизведение завершено ===");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
