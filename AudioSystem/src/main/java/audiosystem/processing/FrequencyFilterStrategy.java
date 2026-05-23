package audiosystem.processing;

public class FrequencyFilterStrategy implements AudioProcessingStrategy {

    public enum Mode {
        LOW_PASS,
        HIGH_PASS
    }

    private static final int SAMPLE_RATE = 44100;

    private volatile Mode mode;
    private volatile double cutoffHz;
    private volatile double alpha;

    private double prevOutput = 0.0;

    public FrequencyFilterStrategy(Mode mode, double cutoffHz) {
        this.mode = mode;
        setCutoff(cutoffHz);
    }

    public void setMode(Mode mode) {
        this.mode = mode;
        this.prevOutput = 0.0;
    }

    public void setCutoff(double cutoffHz) {
        this.cutoffHz = cutoffHz;
        double dt = 1.0 / SAMPLE_RATE;
        double rc = 1.0 / (2.0 * Math.PI * cutoffHz);
        this.alpha = dt / (rc + dt);
    }

    public double getCutoffHz() {
        return cutoffHz;
    }

    public Mode getMode() {
        return mode;
    }

    @Override
    public byte[] processAudio(byte[] inputData) {
        int length = inputData.length - (inputData.length % 2);
        byte[] outputData = new byte[inputData.length];

        double currentAlpha = this.alpha;
        Mode currentMode = this.mode;

        for (int i = 0; i < length; i += 2) {
            short sample = (short) ((inputData[i] & 0xFF) | ((inputData[i + 1] & 0xFF) << 8));

            double output;
            if (currentMode == Mode.LOW_PASS) {
                prevOutput = currentAlpha * sample + (1.0 - currentAlpha) * prevOutput;
                output = prevOutput;
            } else {
                double newOutput = (1.0 - currentAlpha) * (prevOutput + sample - getPrevInput());
                storePrevInput(sample);
                prevOutput = newOutput;
                output = newOutput;
            }

            int result = (int) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, output));

            outputData[i]     = (byte) (result & 0xFF);
            outputData[i + 1] = (byte) ((result >> 8) & 0xFF);
        }

        if (inputData.length % 2 != 0)
            outputData[inputData.length - 1] = inputData[inputData.length - 1];

        return outputData;
    }

    private double prevInput = 0.0;

    private double getPrevInput() {
        return prevInput;
    }

    private void storePrevInput(double sample) {
        this.prevInput = sample;
    }
}