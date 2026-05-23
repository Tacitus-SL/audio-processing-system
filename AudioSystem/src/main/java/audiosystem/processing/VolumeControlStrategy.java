package audiosystem.processing;

public class VolumeControlStrategy implements AudioProcessingStrategy {

    private volatile double volumeFactor;

    public VolumeControlStrategy(double volumeFactor) {
        setVolumeFactor(volumeFactor);
    }

    public void setVolumeFactor(double volumeFactor) {
        if (volumeFactor < 0) {
            throw new IllegalArgumentException("Volume factor must be non-negative, got: " + volumeFactor);
        }
        this.volumeFactor = volumeFactor;
    }

    @Override
    public byte[] processAudio(byte[] inputData) {
        int length = inputData.length - (inputData.length % 2);
        byte[] outputData = new byte[inputData.length];
        double currentFactor = this.volumeFactor;

        for (int i = 0; i < length; i += 2) {
            short sample = (short) ((inputData[i] & 0xFF) | ((inputData[i + 1] & 0xFF) << 8));

            int scaled = (int) (sample * currentFactor);
            scaled = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, scaled));

            outputData[i]     = (byte) (scaled & 0xFF);
            outputData[i + 1] = (byte) ((scaled >> 8) & 0xFF);
        }

        if (inputData.length % 2 != 0) {
            outputData[inputData.length - 1] = inputData[inputData.length - 1];
        }

        return outputData;
    }

    public double getVolumeFactor() {
        return volumeFactor;
    }
}