package audiosystem.processing;

/**
 * Echo / Delay Effect (Non-trivial DSP algorithm).
 * Смешивает текущий сигнал с задержанной копией из кольцевого буфера.
 */
public class EchoStrategy implements AudioProcessingStrategy {

    private volatile double decayFactor; // Сила эха (например, 0.5 - в два раза тише)
    private short[] delayBuffer; // Буфер для хранения старых сэмплов
    private final int sampleRate;
    private int bufferIndex = 0;

    /**
     * @param delayMs Задержка эха в миллисекундах (например, 300)
     * @param decayFactor Насколько эхо тише оригинала (0.0 до 1.0)
     * @param sampleRate Частота дискретизации (обычно 44100)
     */
    public EchoStrategy(int delayMs, double decayFactor, int sampleRate) {
        this.sampleRate = sampleRate;
        this.decayFactor = decayFactor;
        setDelayMs(delayMs);
    }

    public void setDecayFactor(double decayFactor) {
        this.decayFactor = decayFactor;
    }

    public synchronized void setDelayMs(int delayMs) {
        int delaySamples = (delayMs * sampleRate) / 1000;
        if (delayBuffer == null || delayBuffer.length != delaySamples) {
            this.delayBuffer = new short[delaySamples];
            this.bufferIndex = 0;
        }
    }

    @Override
    public synchronized byte[] processAudio(byte[] inputData) {
        byte[] outputData = new byte[inputData.length];

        for (int i = 0; i < inputData.length - 1; i += 2) {
            // 1. Читаем текущий сэмпл
            int currentSample = (inputData[i] & 0xFF) | (inputData[i + 1] << 8);

            // 2. Достаем старый сэмпл из буфера (из прошлого)
            int delayedSample = delayBuffer[bufferIndex];

            // 3. Смешиваем текущий звук и эхо
            int mixedSample = (int) (currentSample + (delayedSample * decayFactor));

            // 4. Ограничиваем звук, чтобы не было хрипа (Clipping)
            mixedSample = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, mixedSample));

            // 5. Записываем текущий звук обратно в буфер, чтобы он стал эхом в будущем
            // Если сохранить 'mixedSample', эхо будет бесконечным (feedback loop)
            delayBuffer[bufferIndex] = (short) currentSample;

            // Двигаем индекс по кругу (кольцевой буфер)
            bufferIndex = (bufferIndex + 1) % delayBuffer.length;

            // 6. Пишем результат в байты (little-endian)
            outputData[i]     = (byte) (mixedSample & 0xFF);
            outputData[i + 1] = (byte) ((mixedSample >> 8) & 0xFF);
        }

        return outputData;
    }
}