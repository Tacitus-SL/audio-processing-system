package audiosystem.pin;

import audiosystem.channel.ObservableChannel;
import audiosystem.processing.AudioProcessingStrategy;

public class AudioProcessorPin implements DataPin {

    private final ObservableChannel channel;
    private final AudioProcessingStrategy strategy;
    private volatile byte[] lastProcessed;

    public AudioProcessorPin(ObservableChannel channel, AudioProcessingStrategy strategy) {
        this.channel = channel;
        this.strategy = strategy;
        this.channel.subscribe(this);
    }

    @Override
    public void notifyDataAvailable() {
        byte[] rawData = channel.getLastData();
        if (rawData == null || rawData.length == 0) return;
        lastProcessed = strategy.processAudio(rawData);
    }

    public byte[] getLastProcessed() {
        return lastProcessed;
    }

    public void unsubscribe() {
        channel.unsubscribe(this);
    }
}