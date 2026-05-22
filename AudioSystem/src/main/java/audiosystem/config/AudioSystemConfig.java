package audiosystem.config;

import audiosystem.channel.Channel;
import audiosystem.channel.ObservableChannel;
import audiosystem.processing.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AudioSystemConfig {

    @Value("${audiosystem.channel.buffer-size:1000}")
    private int channelBufferSize;

    @Value("${audiosystem.audio.sample-rate:44100}")
    private int sampleRate;

    @Value("${audiosystem.audio.channels:1}")
    private int numChannels;

    @Value("${audiosystem.audio.bits-per-sample:16}")
    private int bitsPerSample;

    @Bean
    public Channel inputChannel() {
        return new Channel(channelBufferSize);
    }

    @Bean
    public ObservableChannel outputChannel() {
        return new ObservableChannel(channelBufferSize);
    }

    @Bean
    public AudioProcessingContext defaultProcessingContext() {
        AudioProcessingContext context = new AudioProcessingContext();
        context.setStrategy(new VolumeControlStrategy(1.0));
        return context;
    }

    @Bean
    public NoiseGateStrategy noiseGateStrategy() {
        return new NoiseGateStrategy(500);
    }

    @Bean
    public VolumeControlStrategy volumeControlStrategy() {
        return new VolumeControlStrategy(1.2);
    }

    @Bean
    public EchoStrategy echoStrategy() {
        return new EchoStrategy(300, 0.5, sampleRate);
    }

    @Bean
    public DistortionStrategy distortionStrategy() {
        return new DistortionStrategy(2.0, 0.8, false);
    }

    @Bean
    public GainStrategy gainStrategy() {
        return new GainStrategy(1.5);
    }

    @Bean
    public ReverbStrategy reverbStrategy() {
        return new ReverbStrategy(0.5, 0.5, sampleRate);
    }

    @Bean
    public MonoToStereoStrategy monoToStereoStrategy() {
        return new MonoToStereoStrategy();
    }

    @Bean
    public ProcessorChain defaultProcessorChain(
            NoiseGateStrategy noiseGate,
            VolumeControlStrategy volumeControl,
            EchoStrategy echo) {
        return new ProcessorChain()
                .add(noiseGate)
                .add(volumeControl)
                .add(echo);
    }
}
