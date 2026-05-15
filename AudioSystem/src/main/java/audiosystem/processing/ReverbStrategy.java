package audiosystem.processing;

/**
 * ReverbStrategy — Реализация эффекта реверберации.
 * Простая модель реверберации на основе нескольких линий задержки (Comb filters).
 * Создает эффект нахождения в помещении за счет многократных отражений звука.
 */
public class ReverbStrategy implements AudioProcessingStrategy {

    private volatile double mix;       // Соотношение исходного и обработанного сигнала (0.0 - dry, 1.0 - wet)
    private volatile double feedback;  // Коэффициент затухания (размер комнаты)
    private final short[][] combBuffers;
    private final int[] combIndices;
    private final int[] combDelays;

    /**
     * @param roomSize Размер комнаты (0.0 - 1.0, влияет на длительность затухания)
     * @param mix Соотношение эффекта (0.0 - 1.0)
     * @param sampleRate Частота дискретизации
     */
    public ReverbStrategy(double roomSize, double mix, int sampleRate) {
        setMix(mix);
        setRoomSize(roomSize);

        // Наборы фиксированных задержек для Comb-фильтров (в миллисекундах)
        // Эти значения подобраны для минимизации резонансов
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
            // Читаем текущий сэмпл (16-bit Little-endian)
            int currentSample = (inputData[i] & 0xFF) | (inputData[i + 1] << 8);
            short sample = (short) currentSample;

            double reverbAcc = 0;
            
            // Пропускаем сигнал через параллельные Comb-фильтры
            for (int j = 0; j < combBuffers.length; j++) {
                short delayed = combBuffers[j][combIndices[j]];
                
                // Выход гребенчатого фильтра
                reverbAcc += delayed;
                
                // Обратная связь
                int nextVal = (int) (sample + (delayed * feedback));
                combBuffers[j][combIndices[j]] = (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, nextVal));
                
                // Инкремент индекса
                combIndices[j] = (combIndices[j] + 1) % combDelays[j];
            }

            // Усредняем выход фильтров
            double reverbOut = reverbAcc / combBuffers.length;

            // Смешиваем оригинальный сигнал и реверберацию
            int mixedSample = (int) ((sample * (1.0 - mix)) + (reverbOut * mix));

            // Clipping
            mixedSample = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, mixedSample));

            // Пишем результат
            outputData[i]     = (byte) (mixedSample & 0xFF);
            outputData[i + 1] = (byte) ((mixedSample >> 8) & 0xFF);
        }

        return outputData;
    }
}
