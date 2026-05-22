package audiosystem.pin;

import audiosystem.channel.ObservableChannel;
import audiosystem.processing.AudioProcessingStrategy;

public class AudioProcessorPin implements DataPin {

    private ObservableChannel channel;
    private AudioProcessingStrategy strategy;

    public AudioProcessorPin(ObservableChannel channel, AudioProcessingStrategy strategy) {
        this.channel = channel;
        this.strategy = strategy;
        this.channel.subscribe(this);
    }

    @Override
    public void notifyDataAvailable() {
        try {
            byte[] rawData = channel.takeAudioData();
            byte[] processedData = strategy.processAudio(rawData);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
