package audiosystem.pipeline;

import audiosystem.audiostream.AudioStream;
import audiosystem.channel.Channel;
import audiosystem.processing.AudioProcessingStrategy;
import audiosystem.util.SystemLogger;

import javax.sound.sampled.AudioFormat;
import java.io.IOException;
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

    private final List<AudioStream> sources;
    private final List<AudioStream> sinks;
    private final List<Channel> channels;
    private final List<AudioProcessingStrategy> processors;
    private final AudioFormat format;

    private volatile boolean running = false;

    // Пул потоков для параллельной работы компонентов
    private ExecutorService executor;

    private AudioPipeline(Builder builder) {
        this.sources = List.copyOf(builder.sources);
        this.sinks = List.copyOf(builder.sinks);
        this.channels = List.copyOf(builder.channels);
        this.processors = List.copyOf(builder.processors);
        this.format = builder.format;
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
                + sources.size() + " source(s), "
                + processors.size() + " processor(s), "
                + sinks.size() + " sink(s)");

        // Считаем нужное количество потоков: источники + приемники + 1 поток для процессора (если есть эффекты)
        int threadCount = sources.size() + sinks.size() + (!processors.isEmpty() ? 1 : 0);
        executor = Executors.newFixedThreadPool(Math.max(1, threadCount));

        // Передаем формат через первый канал
        if (!channels.isEmpty() && format != null) {
            try {
                channels.get(0).addSubchannelData("format", format);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        // 1. Запускаем всех потребителей (Sinks)
        for (AudioStream sink : sinks) {
            executor.submit(() -> {
                Channel inChannel = channels.get(channels.size() - 1);
                try (sink) {
                    while (running && !Thread.currentThread().isInterrupted()) {
                        byte[] data = inChannel.takeAudioData();
                        if (data.length == 0) break;
                        sink.write(data);
                    }
                } catch (IOException | InterruptedException e) {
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
                    AudioFormat fmt = (AudioFormat) inChannel.takeSubchannelData("format");
                    outChannel.addSubchannelData("format", fmt);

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
                    Thread.currentThread().interrupt();
                    SystemLogger.logInfo("Processor thread was interrupted.");
                } catch (Exception e) {
                    SystemLogger.logError("Processor chain failed", e);
                }
            });
        }

        // 3. Запускаем источники (Sources)
        for (AudioStream source : sources) {
            executor.submit(() -> {
                Channel outChannel = channels.get(0);
                try (source) {
                    while (running && !Thread.currentThread().isInterrupted()) {
                        byte[] data = source.read();
                        if (data.length == 0) {
                            outChannel.addAudioData(new byte[0]);
                            break;
                        }
                        outChannel.addAudioData(data);
                    }
                } catch (IOException | InterruptedException e) {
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
            executor.shutdownNow();
            try {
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
        private final List<AudioStream> sources = new ArrayList<>();
        private final List<AudioStream> sinks = new ArrayList<>();
        private final List<Channel> channels = new ArrayList<>();
        private final List<AudioProcessingStrategy> processors = new ArrayList<>();
        private AudioFormat format;

        private Builder() {}

        public Builder source(AudioStream source) {
            sources.add(source);
            return this;
        }

        public Builder format(AudioFormat format) {
            this.format = format;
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

        public Builder sink(AudioStream sink) {
            sinks.add(sink);
            return this;
        }

        public AudioPipeline build() {
            if (sources.isEmpty()) {
                throw new IllegalStateException("Pipeline must have at least one source");
            }
            if (sinks.isEmpty()) {
                throw new IllegalStateException("Pipeline must have at least one sink");
            }
            if (!processors.isEmpty() && channels.size() < 2) {
                throw new IllegalStateException("Pipeline with processors must have at least an input and an output channel (2 channels)");
            }
            return new AudioPipeline(this);
        }
    }
}