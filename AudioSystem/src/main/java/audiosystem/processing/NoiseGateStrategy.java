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
        int length = inputData.length - (inputData.length % 2);

        for (int i = 0; i < length; i += 2) {
            short sample = (short) ((inputData[i] & 0xFF) | ((inputData[i + 1] & 0xFF) << 8));

            if (sample < threshold && sample > -threshold) {
                sample = 0;
            }

            outputData[i]     = (byte) (sample & 0xFF);
            outputData[i + 1] = (byte) ((sample >> 8) & 0xFF);
        }

        if (inputData.length % 2 != 0) {
            outputData[inputData.length - 1] = inputData[inputData.length - 1];
        }

        return outputData;
    }
}