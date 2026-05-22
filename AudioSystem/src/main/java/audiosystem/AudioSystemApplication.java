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
                    .add(new DistortionStrategy(5.0, 0.5, false));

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

        Channel channel1 = new Channel(20);
        Channel channel2 = new Channel(20);

        try {
            AudioFormat format = new AudioFormat(44100, 16, 1, true, false);
            SineWaveSource source = new SineWaveSource(440.0, 3.0, 0.5); 
            SpeakerConsumer speaker = new SpeakerConsumer(format);
            File outputFile = new File("processed_demo.wav");
            FileWriterConsumer fileWriter = new FileWriterConsumer(outputFile, format);

            ProcessorChain chain = new ProcessorChain()
                    .add(new NoiseGateStrategy(1000))
                    .add(new VolumeControlStrategy(1.2))
                    .add(new EchoStrategy(400, 0.6, 44100));

            Pipeline pipeline = AudioPipeline.builder()
                    .source(source)
                    .format(format)
                    .channel(channel1)
                    .processor(chain)
                    .channel(channel2)
                    .sink(speaker)
                    .sink(fileWriter)
                    .build();

            pipeline.start();

            Thread.sleep(6000);
            pipeline.stop();
        } catch (Exception e) {
            e.printStackTrace();
        }
        SystemLogger.logInfo("=== Demo Finished ===");
    }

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
            System.out.println("=== Test through Builder ===");

            File inputFile = new File("demo_output.wav");
            if (!inputFile.exists()) {
                System.out.println("File demo_output.wav have not found. Firstly start demo()");
                return;
            }

            WAVFileReader reader = new WAVFileReader(inputFile);
            AudioFormat format = reader.getFormat();
            
            ProcessorChain effects = new ProcessorChain()
                    .add(new VolumeControlStrategy(0.8))
                    .add(new EchoStrategy(300, 0.5, 44100));
            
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
            System.out.println("=== Demo completed ===");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
