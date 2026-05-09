package audiosystem.processing;

/**
 * Mono To Stereo Conversion: Дублирует моно-сэмплы в левый и правый каналы.
 * На выходе массив байтов будет в 2 раза больше.
 */
public class MonoToStereoStrategy implements AudioProcessingStrategy {

    @Override
    public byte[] processAudio(byte[] inputData) {
        // Стерео-файл весит в 2 раза больше моно-файла
        byte[] outputData = new byte[inputData.length * 2];

        int outIndex = 0;

        // Шагаем по 2 байта (1 моно-сэмпл)
        for (int i = 0; i < inputData.length - 1; i += 2) {
            byte lowByte = inputData[i];
            byte highByte = inputData[i + 1];

            // Пишем в Левый канал
            outputData[outIndex++] = lowByte;
            outputData[outIndex++] = highByte;

            // Пишем в Правый канал
            outputData[outIndex++] = lowByte;
            outputData[outIndex++] = highByte;
        }

        return outputData;
    }
}