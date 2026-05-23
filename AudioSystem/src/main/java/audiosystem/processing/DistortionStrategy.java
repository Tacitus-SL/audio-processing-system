package audiosystem.processing;

public class DistortionStrategy implements AudioProcessingStrategy {

    private volatile double gain;
    private volatile double threshold;
    private volatile boolean soft;

    public DistortionStrategy(double gain, double threshold, boolean soft) {
        this.gain = gain;
        this.threshold = threshold;
        this.soft = soft;
    }

    public void setGain(double gain) {
        this.gain = gain;
    }

    public void setThreshold(double threshold) {
        this.threshold = threshold;
    }

    public void setSoft(boolean soft) {
        this.soft = soft;
    }

    @Override
    public byte[] processAudio(byte[] inputData) {
        byte[] outputData = new byte[inputData.length];
        int length = inputData.length - (inputData.length % 2);
        int limit = (int) (Short.MAX_VALUE * threshold);

        for (int i = 0; i < length; i += 2) {
            short sample = (short) ((inputData[i] & 0xFF) | ((inputData[i + 1] & 0xFF) << 8));

            double amplified = sample * gain;

            int processed;
            if (soft) {
                if (limit == 0) {
                    processed = 0;
                } else {
                    processed = (int) (limit * (2.0 / Math.PI) * Math.atan(amplified / limit));
                }
            } else {
                if (amplified > limit) processed = limit;
                else if (amplified < -limit) processed = -limit;
                else processed = (int) amplified;
            }

            if (processed > Short.MAX_VALUE) processed = Short.MAX_VALUE;
            if (processed < Short.MIN_VALUE) processed = Short.MIN_VALUE;

            outputData[i]     = (byte) (processed & 0xFF);
            outputData[i + 1] = (byte) ((processed >> 8) & 0xFF);
        }

        if (inputData.length % 2 != 0) {
            outputData[inputData.length - 1] = inputData[inputData.length - 1];
        }

        return outputData;
    }
}