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

public class AudioPipeline implements Pipeline {

    private final List<AudioStream> sources;
    private final List<AudioStream> sinks;
    private final List<Channel> channels;
    private final List<AudioProcessingStrategy> processors;
    private final AudioFormat format;

    private volatile boolean running = false;

    private ExecutorService executor;
    private volatile Runnable onFinished;

    public void setOnFinished(Runnable callback) {
        this.onFinished = callback;
    }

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
        if (running) throw new IllegalStateException("Pipeline is already running");
        running = true;

        SystemLogger.logInfo("Pipeline started with "
                + sources.size() + " source(s), "
                + processors.size() + " processor(s), "
                + sinks.size() + " sink(s)");

        int threadCount = sources.size() + sinks.size() + (channels.size() >= 2 ? 1 : 0);
        executor = Executors.newFixedThreadPool(Math.max(1, threadCount));

        for (int i = 0; i < sinks.size(); i++) {
            AudioStream sink = sinks.get(i);
            Channel inChannel = channels.get(channels.size() - sinks.size() + i);

            executor.submit(() -> {
                try {
                    while (!Thread.currentThread().isInterrupted()) {
                        byte[] data = inChannel.takeAudioData();
                        if (data.length == 0) break;
                        sink.write(data);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (IOException e) {
                    if (running) SystemLogger.logError("Sink failed", e);
                } finally {
                    try { sink.close(); }
                    catch (IOException e) { SystemLogger.logError("Failed to close sink", e); }
                    running = false;
                    if (onFinished != null) onFinished.run();
                }
            });
        }

        if (channels.size() >= 2) {
            executor.submit(() -> {
                Channel inChannel  = channels.get(0);
                try {
                    while (running && !Thread.currentThread().isInterrupted()) {
                        byte[] data = inChannel.takeAudioData();

                        if (data.length == 0) {
                            for (int i = 0; i < sinks.size(); i++) {
                                channels.get(channels.size() - sinks.size() + i).addAudioData(new byte[0]);
                            }
                            break;
                        }

                        byte[] processed = data;
                        for (AudioProcessingStrategy processor : processors) {
                            processed = processor.processAudio(processed);
                        }

                        for (int i = 0; i < sinks.size(); i++) {
                            channels.get(channels.size() - sinks.size() + i).addAudioData(processed);
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (Exception e) {
                    if (running) SystemLogger.logError("Processor chain failed", e);
                }
            });
        }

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
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (IOException e) {
                    if (running) SystemLogger.logError("Source failed", e);
                }
            });
        }
    }

    @Override
    public void stop() {
        if (!running) return;
        running = false;
        SystemLogger.logInfo("Pipeline stopping...");

        for (Channel channel : channels) {
            channel.forceSignal();
        }

        if (executor != null && !executor.isShutdown()) {
            executor.shutdownNow();
            try {
                if (!executor.awaitTermination(500, TimeUnit.MILLISECONDS)) {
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
            if (channels.size() < 1 + sinks.size()) {
                throw new IllegalStateException(
                    "Need at least " + (1 + sinks.size()) + " channels, got " + channels.size());
            }
            return new AudioPipeline(this);
        }
    }
}