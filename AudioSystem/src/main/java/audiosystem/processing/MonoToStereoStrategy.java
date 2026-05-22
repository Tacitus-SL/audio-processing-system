package audiosystem.processing;

public class MonoToStereoStrategy implements AudioProcessingStrategy {

    @Override
    public byte[] processAudio(byte[] inputData) {
        byte[] outputData = new byte[inputData.length * 2];

        int outIndex = 0;

        for (int i = 0; i < inputData.length - 1; i += 2) {
            byte lowByte = inputData[i];
            byte highByte = inputData[i + 1];

            outputData[outIndex++] = lowByte;
            outputData[outIndex++] = highByte;

            outputData[outIndex++] = lowByte;
            outputData[outIndex++] = highByte;
        }

        return outputData;
    }
}