package audiosystem.processing;

/**
 * DistortionStrategy — эффект дисторшна (перегруза).
 * Работает путем "жесткого" или "мягкого" ограничения амплитуды сигнала (clipping).
 */
public class DistortionStrategy implements AudioProcessingStrategy {

    private volatile double gain;      // Коэффициент усиления входного сигнала
    private volatile double threshold; // Порог, выше которого сигнал ограничивается

    /**
     * @param gain Усиление входного сигнала (чем выше, тем сильнее искажение). Рекомендуется от 1.0 до 10.0.
     * @param threshold Порог ограничения (0.0 до 1.0, где 1.0 - это Short.MAX_VALUE).
     */
    public DistortionStrategy(double gain, double threshold) {
        this.gain = gain;
        this.threshold = threshold;
    }

    public void setGain(double gain) {
        this.gain = gain;
    }

    public void setThreshold(double threshold) {
        this.threshold = threshold;
    }

    @Override
    public byte[] processAudio(byte[] inputData) {
        byte[] outputData = new byte[inputData.length];
        int limit = (int) (Short.MAX_VALUE * threshold);

        for (int i = 0; i < inputData.length - 1; i += 2) {
            // Читаем 16-bit PCM
            int sample = (inputData[i] & 0xFF) | (inputData[i + 1] << 8);

            // Усиливаем
            double amplified = sample * gain;

            // Применяем Soft Clipping (тангенсоидальное ограничение) для более "музыкального" звука
            // Или Hard Clipping для классического дисторшна. Здесь используем Hard Clipping для простоты.
            int processed;
            if (amplified > limit) {
                processed = limit;
            } else if (amplified < -limit) {
                processed = -limit;
            } else {
                processed = (int) amplified;
            }

            // Записываем обратно
            outputData[i] = (byte) (processed & 0xFF);
            outputData[i + 1] = (byte) ((processed >> 8) & 0xFF);
        }

        return outputData;
    }
}
