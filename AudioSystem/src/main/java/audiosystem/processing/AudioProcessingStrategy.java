package audiosystem.processing;

public interface AudioProcessingStrategy {
    byte[] processAudio(byte[] inputData);
}
