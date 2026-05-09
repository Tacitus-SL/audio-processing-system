package audiosystem.pipeline;

import audiosystem.channel.Channel;
import audiosystem.consumer.FileWriterConsumer;
import audiosystem.processing.VolumeControlStrategy;
import audiosystem.source.SineWaveGenerator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.sound.sampled.AudioFormat;
import java.io.File;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class AudioPipelineIntegrationTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("Complete pipeline: SineGen -> Volume -> FileWriter")
    void testIntegrationPipeline() throws Exception {
        File outputFile = tempDir.resolve("test_output.wav").toFile();
        
        Channel inputChannel = new Channel(10);
        inputChannel.addSubchannel("format", 10);
        Channel outputChannel = new Channel(10);
        outputChannel.addSubchannel("format", 10);
        
        // 1. Setup Source
        SineWaveGenerator gen = new SineWaveGenerator(440, 0.1, 0.5); // 0.1 sec (shorter for faster test)
        AudioFormat format = new AudioFormat(44100, 16, 1, true, false);
        
        Runnable sourceAction = () -> {
            try {
                // IMPORTANT: format must be added before generating data or concurrently
                inputChannel.addSubchannelData("format", format);
                byte[] data = gen.generate();
                inputChannel.addAudioData(data);
                inputChannel.addAudioData(new byte[0]); // EOF
            } catch (Exception e) {
                e.printStackTrace();
            }
        };

        // 2. Setup Sink
        FileWriterConsumer fileWriter = new FileWriterConsumer(outputFile, outputChannel);
        CountDownLatch latch = new CountDownLatch(1);
        Runnable sinkAction = () -> {
            try {
                fileWriter.receiveAndWrite();
                latch.countDown();
            } catch (Exception e) {
                e.printStackTrace();
            }
        };

        // 3. Build Pipeline
        AudioPipeline pipeline = AudioPipeline.builder()
                .source(sourceAction)
                .channel(inputChannel)
                .channel(outputChannel)
                .processor(new VolumeControlStrategy(2.0)) // Double volume
                .sink(sinkAction)
                .build();

        // 4. Run
        pipeline.start();
        
        boolean finished = latch.await(5, TimeUnit.SECONDS);
        assertTrue(finished, "Pipeline did not finish in time");
        
        pipeline.stop();

        // 5. Verify
        assertTrue(outputFile.exists(), "Output file should be created");
        assertTrue(outputFile.length() > 44, "Output file should contain data (more than just header)");
        
        // In a more detailed test, we could read the file back and verify samples.
        // For now, existence and size is a good integration sanity check.
    }
}
