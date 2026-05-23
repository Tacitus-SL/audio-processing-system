package audiosystem.processing;

public class EchoStrategy implements AudioProcessingStrategy {

    private volatile double decayFactor;
    private short[] delayBuffer;
    private final int sampleRate;
    private int bufferIndex = 0;

    public EchoStrategy(int delayMs, double decayFactor, int sampleRate) {
        this.sampleRate = sampleRate;
        this.decayFactor = decayFactor;
        setDelayMs(delayMs);
    }

    public void setDecayFactor(double decayFactor) {
        this.decayFactor = decayFactor;
    }

    public synchronized void setDelayMs(int delayMs) {
        int delaySamples = Math.max(1, (delayMs * sampleRate) / 1000);
        if (delayBuffer == null || delayBuffer.length != delaySamples) {
            this.delayBuffer = new short[delaySamples];
            this.bufferIndex = 0;
        }
    }

    @Override
    public synchronized byte[] processAudio(byte[] inputData) {
        byte[] outputData = new byte[inputData.length];
        int length = inputData.length - (inputData.length % 2);

        for (int i = 0; i < length; i += 2) {
            short currentSample = (short) ((inputData[i] & 0xFF) | ((inputData[i + 1] & 0xFF) << 8));

            int delayedSample = delayBuffer[bufferIndex];

            int mixedSample = (int) (currentSample + (delayedSample * decayFactor));
            mixedSample = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, mixedSample));

            delayBuffer[bufferIndex] = (short) mixedSample;

            bufferIndex = (bufferIndex + 1) % delayBuffer.length;

            outputData[i]     = (byte) (mixedSample & 0xFF);
            outputData[i + 1] = (byte) ((mixedSample >> 8) & 0xFF);
        }

        if (inputData.length % 2 != 0) {
            outputData[inputData.length - 1] = inputData[inputData.length - 1];
        }

        return outputData;
    }
}