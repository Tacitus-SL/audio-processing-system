package audiosystem.processing;

public class GainStrategy implements AudioProcessingStrategy {

    private volatile double gain;

    public GainStrategy(double gain) {
        this.gain = gain;
    }

    public void setGain(double gain) {
        this.gain = gain;
    }

    public void setGainFactor(double gain) {
        this.gain = gain;
    }

    @Override
    public byte[] processAudio(byte[] inputData) {
        if (gain == 1.0) return inputData;

        int length = inputData.length - (inputData.length % 2);
        byte[] outputData = new byte[inputData.length];

        for (int i = 0; i < length; i += 2) {
            short sample = (short) ((inputData[i] & 0xFF) | ((inputData[i + 1] & 0xFF) << 8));

            int scaled = (int) (sample * gain);
            scaled = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, scaled));

            outputData[i]     = (byte) (scaled & 0xFF);
            outputData[i + 1] = (byte) ((scaled >> 8) & 0xFF);
        }

        if (inputData.length % 2 != 0)
            outputData[inputData.length - 1] = inputData[inputData.length - 1];

        return outputData;
    }
}