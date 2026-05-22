package audiosystem.processing;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ProcessorChain implements AudioProcessingStrategy {

    private final List<AudioProcessingStrategy> processors = new ArrayList<>();

    public ProcessorChain add(AudioProcessingStrategy processor) {
        if (processor == null) {
            throw new IllegalArgumentException("Processor must not be null");
        }
        processors.add(processor);
        return this;
    }

    @Override
    public byte[] processAudio(byte[] inputData) {
        byte[] data = inputData;
        for (AudioProcessingStrategy processor : processors) {
            data = processor.processAudio(data);
        }
        return data;
    }

    public List<AudioProcessingStrategy> getProcessors() {
        return Collections.unmodifiableList(processors);
    }

    public int size() {
        return processors.size();
    }
}
