package audiosystem.processing;

public class AudioProcessingContext {
    private volatile AudioProcessingStrategy strategy;

    public void setStrategy(AudioProcessingStrategy strategy) {
        this.strategy = strategy;
    }

    public byte[] processAudio(byte[] inputData) {
        if (strategy == null) {
            throw new IllegalStateException("AudioProcessingStrategy has not been set.");
        }
        return strategy.processAudio(inputData);
    }
}
