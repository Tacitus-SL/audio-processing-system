package audiosystem.pipeline;

import audiosystem.channel.Channel;
import audiosystem.processing.AudioProcessingStrategy;
import audiosystem.util.SystemLogger;

import javax.sound.sampled.AudioFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * AudioPipeline — Builder-pattern implementation for composing audio pipelines.
 * Управляет запуском, остановкой и потоками всех компонентов системы.
 */
public class AudioPipeline implements Pipeline {

    private final List<Runnable> sourceRunnables;
    private final List<Runnable> sinkRunnables;
    private final List<Channel> channels;
    private final List<AudioProcessingStrategy> processors;

    private volatile boolean running = false;

    // Пул потоков для параллельной работы компонентов
    private ExecutorService executor;

    private AudioPipeline(Builder builder) {
        this.sourceRunnables = List.copyOf(builder.sourceRunnables);
        this.sinkRunnables = List.copyOf(builder.sinkRunnables);
        this.channels = List.copyOf(builder.channels);
        this.processors = List.copyOf(builder.processors);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public void start() {
        if (running) {
            throw new IllegalStateException("Pipeline is already running");
        }
        running = true;
        SystemLogger.logInfo("Pipeline started with "
                + sourceRunnables.size() + " source(s), "
                + processors.size() + " processor(s), "
                + sinkRunnables.size() + " sink(s)");

        // Считаем нужное количество потоков: источники + приемники + 1 поток для процессора (если есть эффекты)
        int threadCount = sourceRunnables.size() + sinkRunnables.size() + (!processors.isEmpty() ? 1 : 0);
        executor = Executors.newFixedThreadPool(Math.max(1, threadCount));

        // 1. Запускаем всех потребителей (Sinks), чтобы они начали ждать данные из трубы
        for (Runnable sink : sinkRunnables) {
            executor.submit(() -> {
                try {
                    sink.run();
                } catch (Exception e) {
                    SystemLogger.logError("Sink failed", e);
                }
            });
        }

        // 2. Если есть процессоры (эффекты) и как минимум 2 трубы, запускаем поток-обработчик
        if (!processors.isEmpty() && channels.size() >= 2) {
            executor.submit(() -> {
                Channel inChannel = channels.get(0); // Берем из первого канала
                Channel outChannel = channels.get(channels.size() - 1); // Кладем в последний канал

                try {
                    // Пересылаем метаданные формата
                    AudioFormat format = (AudioFormat) inChannel.takeSubchannelData("format");
                    outChannel.addSubchannelData("format", format);

                    while (running && !Thread.currentThread().isInterrupted()) {
                        byte[] data = inChannel.takeAudioData();

                        // Паттерн "Ядовитая таблетка" (конец потока)
                        if (data.length == 0) {
                            outChannel.addAudioData(new byte[0]); // Передаем сигнал конца дальше
                            break;
                        }

                        // Прогоняем звук через все добавленные эффекты
                        byte[] processedData = data;
                        for (AudioProcessingStrategy processor : processors) {
                            processedData = processor.processAudio(processedData);
                        }

                        // Отправляем готовый звук дальше по конвейеру
                        outChannel.addAudioData(processedData);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); // Восстанавливаем флаг прерывания
                    SystemLogger.logInfo("Processor thread was interrupted.");
                } catch (Exception e) {
                    SystemLogger.logError("Processor chain failed", e);
                }
            });
        }

        // 3. Запускаем источники (Sources), чтобы они начали генерировать/читать данные
        for (Runnable source : sourceRunnables) {
            executor.submit(() -> {
                try {
                    source.run();
                } catch (Exception e) {
                    SystemLogger.logError("Source failed", e);
                }
            });
        }
    }

    @Override
    public void stop() {
        if (!running) return;

        running = false;
        SystemLogger.logInfo("Pipeline stopping...");

        if (executor != null && !executor.isShutdown()) {
            // Посылаем сигнал прерывания (interrupt) всем потокам, чтобы они вышли из блокировок (take/put)
            executor.shutdownNow();
            try {
                // Ждем максимум 2 секунды до полного завершения потоков
                if (!executor.awaitTermination(2, TimeUnit.SECONDS)) {
                    SystemLogger.logInfo("Warning: Some threads did not terminate gracefully.");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        SystemLogger.logInfo("Pipeline stopped completely.");
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    // ====================================================================
    // Builder
    // ====================================================================

    public static class Builder {
        private final List<Runnable> sourceRunnables = new ArrayList<>();
        private final List<Runnable> sinkRunnables = new ArrayList<>();
        private final List<Channel> channels = new ArrayList<>();
        private final List<AudioProcessingStrategy> processors = new ArrayList<>();

        private Builder() {}

        public Builder source(Runnable sourceRunnable) {
            sourceRunnables.add(sourceRunnable);
            return this;
        }

        public Builder channel(Channel channel) {
            channels.add(channel);
            return this;
        }

        public Builder processor(AudioProcessingStrategy processor) {
            processors.add(processor);
            return this;
        }

        public Builder sink(Runnable sinkRunnable) {
            sinkRunnables.add(sinkRunnable);
            return this;
        }

        public AudioPipeline build() {
            if (sourceRunnables.isEmpty()) {
                throw new IllegalStateException("Pipeline must have at least one source");
            }
            if (sinkRunnables.isEmpty()) {
                throw new IllegalStateException("Pipeline must have at least one sink");
            }
            // Проверка логики конвейера: если есть эффекты, нужно минимум 2 трубы (до эффекта и после)
            if (!processors.isEmpty() && channels.size() < 2) {
                throw new IllegalStateException("Pipeline with processors must have at least an input and an output channel (2 channels)");
            }
            return new AudioPipeline(this);
        }
    }
}