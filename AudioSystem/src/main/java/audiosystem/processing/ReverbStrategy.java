package audiosystem.processing;

public class ReverbStrategy implements AudioProcessingStrategy {

    private volatile double mix;
    private volatile double feedback;
    private final short[][] combBuffers;
    private final int[] combIndices;
    private final int[] combDelays;

    public ReverbStrategy(double roomSize, double mix, int sampleRate) {
        setMix(mix);
        setRoomSize(roomSize);

        double[] delaysMs = {29.7, 37.1, 41.1, 43.7};
        
        this.combDelays = new int[delaysMs.length];
        this.combBuffers = new short[delaysMs.length][];
        this.combIndices = new int[delaysMs.length];

        for (int i = 0; i < delaysMs.length; i++) {
            this.combDelays[i] = (int) (delaysMs[i] * sampleRate / 1000.0);
            this.combBuffers[i] = new short[this.combDelays[i]];
            this.combIndices[i] = 0;
        }
    }

    public void setMix(double mix) {
        this.mix = Math.max(0, Math.min(1.0, mix));
    }

    public void setRoomSize(double roomSize) {
        this.feedback = Math.max(0, Math.min(0.95, roomSize));
    }

    @Override
    public byte[] processAudio(byte[] inputData) {
        byte[] outputData = new byte[inputData.length];

        for (int i = 0; i < inputData.length - 1; i += 2) {
            int currentSample = (inputData[i] & 0xFF) | (inputData[i + 1] << 8);
            short sample = (short) currentSample;

            double reverbAcc = 0;
            
            for (int j = 0; j < combBuffers.length; j++) {
                short delayed = combBuffers[j][combIndices[j]];
                
                reverbAcc += delayed;
                
                int nextVal = (int) (sample + (delayed * feedback));
                combBuffers[j][combIndices[j]] = (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, nextVal));
                
                combIndices[j] = (combIndices[j] + 1) % combDelays[j];
            }

            double reverbOut = reverbAcc / combBuffers.length;

            int mixedSample = (int) ((sample * (1.0 - mix)) + (reverbOut * mix));

            mixedSample = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, mixedSample));

            outputData[i]     = (byte) (mixedSample & 0xFF);
            outputData[i + 1] = (byte) ((mixedSample >> 8) & 0xFF);
        }

        return outputData;
    }
}
