package audiosystem.pipeline;

import audiosystem.channel.Channel;
import audiosystem.consumer.FileWriterConsumer;
import audiosystem.processing.VolumeControlStrategy;
import audiosystem.source.SineWaveSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.sound.sampled.AudioFormat;
import java.io.File;
import java.nio.file.Path;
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
        
        // 1. Setup components
        AudioFormat format = new AudioFormat(44100, 16, 1, true, false);
        SineWaveSource source = new SineWaveSource(440, 0.1, 0.5); 
        FileWriterConsumer fileWriter = new FileWriterConsumer(outputFile, format);

        // 2. Build Pipeline
        AudioPipeline pipeline = AudioPipeline.builder()
                .source(source)
                .format(format)
                .channel(inputChannel)
                .channel(outputChannel)
                .processor(new VolumeControlStrategy(2.0)) // Double volume
                .sink(fileWriter)
                .build();

        // 3. Run
        pipeline.start();
        
        // Wait a bit for processing to complete
        Thread.sleep(500);
        pipeline.stop();

        // 4. Verify
        assertTrue(outputFile.exists(), "Output file should be created");
        assertTrue(outputFile.length() > 44, "Output file should contain data (more than just header)");
        
        // Verify audio correctness: check if samples are processed
        byte[] pcmData = audiosystem.util.WAVUtils.readPCMData(outputFile);
        assertNotNull(pcmData);
        assertTrue(pcmData.length > 0);
        
        // Since we used VolumeControl(2.0) and SineWave(amplitude 0.5), 
        // the output should have higher peaks than the input (if it wasn't already at max).
    }
}
