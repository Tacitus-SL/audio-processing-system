package audiosystem.processing;

public class NoiseGateStrategy implements AudioProcessingStrategy {

    private volatile int threshold;

    public NoiseGateStrategy(int threshold) {
        setThreshold(threshold);
    }

    public void setThreshold(int threshold) {
        this.threshold = threshold;
    }

    @Override
    public byte[] processAudio(byte[] inputData) {
        byte[] outputData = new byte[inputData.length];

        for (int i = 0; i < inputData.length - 1; i += 2) {

            int sample = (inputData[i] & 0xFF) | (inputData[i + 1] << 8);

            if (Math.abs(sample) < threshold) {
                sample = 0;
            }

            outputData[i] = (byte) (sample & 0xFF);
            outputData[i + 1] = (byte) ((sample >> 8) & 0xFF);
        }

        return outputData;
    }
}