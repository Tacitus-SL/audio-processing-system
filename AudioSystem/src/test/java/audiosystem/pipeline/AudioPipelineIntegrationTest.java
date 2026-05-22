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

        AudioFormat format = new AudioFormat(44100, 16, 1, true, false);
        SineWaveSource source = new SineWaveSource(440, 0.1, 0.5); 
        FileWriterConsumer fileWriter = new FileWriterConsumer(outputFile, format);

        AudioPipeline pipeline = AudioPipeline.builder()
                .source(source)
                .format(format)
                .channel(inputChannel)
                .channel(outputChannel)
                .processor(new VolumeControlStrategy(2.0))
                .sink(fileWriter)
                .build();

        pipeline.start();

        Thread.sleep(500);
        pipeline.stop();

        assertTrue(outputFile.exists(), "Output file should be created");
        assertTrue(outputFile.length() > 44, "Output file should contain data (more than just header)");

        byte[] pcmData = audiosystem.util.WAVUtils.readPCMData(outputFile);
        assertNotNull(pcmData);
        assertTrue(pcmData.length > 0);
    }
}
